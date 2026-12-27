package com.example.ml

import android.content.Context
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

/**
 * Three user-facing screening labels. Explicitly communicates uncertainty rather than binary truth claims.
 */
enum class ScreeningClassification(val label: String, val shortLabel: String) {
    POTENTIALLY_RELIABLE("Potentially Reliable", "Reliable"),
    NEEDS_VERIFICATION("Needs Verification", "Verify"),
    POTENTIALLY_MISLEADING("Potentially Misleading", "Misleading");

    companion object {
        fun fromLabel(value: String): ScreeningClassification =
            entries.firstOrNull { it.label == value || it.name == value } ?: NEEDS_VERIFICATION
    }
}

data class WeightedTerm(
    val term: String,
    val tfidfWeight: Double,
    val contribution: Double
) {
    val favorsMisleading: Boolean get() = contribution > 0.0
}

data class ModelPredictionSummary(
    val modelType: MlModelType,
    val misleadingProbability: Double,
    val classification: ScreeningClassification
)

data class MlAnalysisOutput(
    val headline: String,
    val content: String,
    val category: String,
    val selectedModel: MlModelType,
    val classification: ScreeningClassification,
    val modelConfidence: Double,
    val misleadingProbability: Double,
    val allModelPredictions: List<ModelPredictionSummary>,
    val indicators: List<LinguisticIndicator>,
    val importantTerms: List<WeightedTerm>,
    val explanation: String,
    val limitations: String
)

data class SampleArticle(
    val label: String,
    val headline: String,
    val body: String,
    val note: String
)

private data class DatasetRow(
    val headline: String,
    val text: String,
    val label: Int,
    val category: String
)

/**
 * Complete on-device NLP + ML engine managing dataset loading, stratified 80/20 splitting,
 * TF-IDF vectorization, model training/caching, held-out evaluation, and real inference.
 */
class NewsMlEngine(private val context: Context) {

    private var vectorizer: TfIdfVectorizer? = null
    private var classifiers: Map<MlModelType, BinaryTextClassifier> = emptyMap()
    var evaluations: List<ModelEvaluation> = emptyList()
        private set
    var datasetSummary: DatasetSummary? = null
        private set

    val isReady: Boolean get() = vectorizer != null && classifiers.isNotEmpty()

    private val cacheFile: File
        get() = File(context.filesDir, CACHE_FILE_NAME)

    suspend fun initialize(forceRetrain: Boolean = false) = withContext(Dispatchers.Default) {
        if (!forceRetrain && isReady) return@withContext
        if (!forceRetrain && loadFromCache()) return@withContext
        trainAndPersist()
    }

    private fun loadFromCache(): Boolean {
        return try {
            val file = cacheFile
            if (!file.exists()) return false
            val root = JSONObject(file.readText())
            if (root.optInt("version", 0) != MODEL_SCHEMA_VERSION) return false

            val vec = TfIdfVectorizer.fromJson(root.getJSONObject("vectorizer"))
            val modelsJson = root.getJSONObject("models")
            val loadedModels = linkedMapOf<MlModelType, BinaryTextClassifier>(
                MlModelType.NAIVE_BAYES to MultinomialNaiveBayes.fromJson(modelsJson.getJSONObject(MlModelType.NAIVE_BAYES.name)),
                MlModelType.LOGISTIC_REGRESSION to LogisticRegressionClassifier.fromJson(modelsJson.getJSONObject(MlModelType.LOGISTIC_REGRESSION.name)),
                MlModelType.LINEAR_SVM to LinearSvmClassifier.fromJson(modelsJson.getJSONObject(MlModelType.LINEAR_SVM.name))
            )
            val evalArr = root.getJSONArray("evaluations")
            val evals = (0 until evalArr.length()).map { ModelEvaluation.fromJson(evalArr.getJSONObject(it)) }
            val summary = DatasetSummary.fromJson(root.getJSONObject("summary"))

            vectorizer = vec
            classifiers = loadedModels
            evaluations = evals
            datasetSummary = summary
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun trainAndPersist() {
        val startMs = System.currentTimeMillis()
        val rows = loadDatasetRows()

        // Stratified 80/20 split with deterministic seed so evaluations are reproducible
        val rng = Random(42L)
        val reliableRows = rows.filter { it.label == 0 }.shuffled(rng)
        val misleadingRows = rows.filter { it.label == 1 }.shuffled(rng)

        val relSplit = (reliableRows.size * 0.8).toInt().coerceIn(1, reliableRows.size - 1)
        val misSplit = (misleadingRows.size * 0.8).toInt().coerceIn(1, misleadingRows.size - 1)

        val trainRows = (reliableRows.take(relSplit) + misleadingRows.take(misSplit)).shuffled(rng)
        val testRows = (reliableRows.drop(relSplit) + misleadingRows.drop(misSplit)).shuffled(rng)

        val trainTokens = trainRows.map { TextPreprocessor.tokenize("${it.headline} ${it.text}") }
        val testTokens = testRows.map { TextPreprocessor.tokenize("${it.headline} ${it.text}") }
        val trainLabels = trainRows.map { it.label }
        val testLabels = testRows.map { it.label }

        val vec = TfIdfVectorizer(minDf = 1, maxFeatures = 2500)
        val trainVectors = vec.fitTransform(trainTokens)
        val testVectors = vec.transform(testTokens)
        val vocabSize = vec.reverseVocabulary.size

        val nb = MultinomialNaiveBayes(vocabSize = vocabSize, alpha = 1.0).apply {
            fit(trainVectors, trainLabels)
        }
        val lr = LogisticRegressionClassifier(vocabSize = vocabSize).apply {
            fit(trainVectors, trainLabels, seed = 42L)
        }
        val svm = LinearSvmClassifier(vocabSize = vocabSize).apply {
            fit(trainVectors, trainLabels, seed = 101L)
        }

        val trainedModels = linkedMapOf<MlModelType, BinaryTextClassifier>(
            MlModelType.NAIVE_BAYES to nb,
            MlModelType.LOGISTIC_REGRESSION to lr,
            MlModelType.LINEAR_SVM to svm
        )

        val evals = trainedModels.values.map { model ->
            ModelEvaluation.compute(model, testVectors, testLabels)
        }

        val elapsedMs = System.currentTimeMillis() - startMs
        val summary = DatasetSummary(
            totalSamples = rows.size,
            trainSamples = trainRows.size,
            testSamples = testRows.size,
            reliableCount = reliableRows.size,
            misleadingCount = misleadingRows.size,
            vocabularySize = vocabSize,
            trainedAtMillis = System.currentTimeMillis(),
            trainingDurationMs = elapsedMs,
            loadedFromCache = false
        )

        vectorizer = vec
        classifiers = trainedModels
        evaluations = evals
        datasetSummary = summary

        // Persist trained vectorizer, model weights, and evaluation metrics to app storage
        try {
            val modelsJson = JSONObject()
            trainedModels.forEach { (type, model) -> modelsJson.put(type.name, model.toJson()) }
            val evalArray = JSONArray().apply { evals.forEach { put(it.toJson()) } }
            val root = JSONObject()
                .put("version", MODEL_SCHEMA_VERSION)
                .put("vectorizer", vec.toJson())
                .put("models", modelsJson)
                .put("evaluations", evalArray)
                .put("summary", summary.toJson())
            cacheFile.writeText(root.toString())
        } catch (_: Exception) {
            // In-memory models remain usable even if cache write fails
        }
    }

    private fun loadDatasetRows(): List<DatasetRow> {
        val raw = context.resources.openRawResource(R.raw.news_dataset).bufferedReader().use { it.readText() }
        val jsonArray = JSONArray(raw)
        return (0 until jsonArray.length()).map { i ->
            val obj = jsonArray.getJSONObject(i)
            DatasetRow(
                headline = obj.getString("headline"),
                text = obj.getString("text"),
                label = obj.getInt("label"),
                category = obj.optString("category", "General")
            )
        }
    }

    suspend fun analyze(
        headline: String,
        body: String,
        selectedModel: MlModelType,
        verifyBandHalfWidth: Double = 0.15
    ): MlAnalysisOutput = withContext(Dispatchers.Default) {
        if (!isReady) initialize()
        val vec = checkNotNull(vectorizer) { "ML vectorizer failed to initialize." }
        val activeModel = checkNotNull(classifiers[selectedModel]) { "Selected ML model unavailable." }

        val trimmedHeadline = headline.trim()
        val trimmedBody = body.trim()
        val tokens = TextPreprocessor.tokenize("$trimmedHeadline $trimmedBody")
        val sparseVector = vec.transformDocument(tokens)

        val lowThreshold = (0.5 - verifyBandHalfWidth).coerceIn(0.2, 0.45)
        val highThreshold = (0.5 + verifyBandHalfWidth).coerceIn(0.55, 0.8)

        val allPreds = MlModelType.entries.mapNotNull { type ->
            val model = classifiers[type] ?: return@mapNotNull null
            val pMis = model.predictMisleadingProbability(sparseVector)
            ModelPredictionSummary(
                modelType = type,
                misleadingProbability = pMis,
                classification = probabilityToLabel(pMis, lowThreshold, highThreshold)
            )
        }

        val pMisleading = activeModel.predictMisleadingProbability(sparseVector)
        val classification = probabilityToLabel(pMisleading, lowThreshold, highThreshold)
        // Confidence measures how far the classifier sits from the uncertain 0.5 boundary
        val confidence = max(pMisleading, 1.0 - pMisleading)

        val importantTerms = sparseVector.entries
            .map { (idx, tfidfWeight) ->
                val contrib = activeModel.featureContribution(idx, tfidfWeight)
                WeightedTerm(
                    term = vec.reverseVocabulary[idx].replace('_', ' '),
                    tfidfWeight = tfidfWeight,
                    contribution = contrib
                )
            }
            .sortedByDescending { abs(it.contribution) }
            .take(10)

        val indicators = TextPreprocessor.analyzeIndicators(trimmedHeadline, trimmedBody)
        val category = TextPreprocessor.inferCategory(trimmedHeadline, trimmedBody)

        val explanation = buildExplanation(
            classification = classification,
            model = selectedModel,
            pMisleading = pMisleading,
            tokenCount = tokens.size,
            indicators = indicators,
            importantTerms = importantTerms,
            allPreds = allPreds
        )

        val limitations = "This result is produced by an on-device statistical text classifier trained on a compact, " +
            "labeled English news corpus (${datasetSummary?.totalSamples ?: 120} samples). " +
            "A high confidence score reflects linguistic pattern alignment — never factual proof. " +
            "Satire, novel breaking events, subtle numerical distortions, and well-written fabrications " +
            "require independent verification against primary records and established fact-checking outlets."

        MlAnalysisOutput(
            headline = trimmedHeadline.ifBlank { trimmedBody.take(90) + if (trimmedBody.length > 90) "..." else "" },
            content = trimmedBody,
            category = category,
            selectedModel = selectedModel,
            classification = classification,
            modelConfidence = confidence,
            misleadingProbability = pMisleading,
            allModelPredictions = allPreds,
            indicators = indicators,
            importantTerms = importantTerms,
            explanation = explanation,
            limitations = limitations
        )
    }

    private fun probabilityToLabel(
        misleadingProb: Double,
        lowThreshold: Double,
        highThreshold: Double
    ): ScreeningClassification = when {
        misleadingProb >= highThreshold -> ScreeningClassification.POTENTIALLY_MISLEADING
        misleadingProb <= lowThreshold -> ScreeningClassification.POTENTIALLY_RELIABLE
        else -> ScreeningClassification.NEEDS_VERIFICATION
    }

    private fun buildExplanation(
        classification: ScreeningClassification,
        model: MlModelType,
        pMisleading: Double,
        tokenCount: Int,
        indicators: List<LinguisticIndicator>,
        importantTerms: List<WeightedTerm>,
        allPreds: List<ModelPredictionSummary>
    ): String {
        val percentMis = Math.round(pMisleading * 100)
        val agreeCount = allPreds.count { it.classification == classification }
        val highFlags = indicators.count { it.severity == IndicatorSeverity.HIGH }
        val positiveFlags = indicators.count { it.severity == IndicatorSeverity.POSITIVE }

        val topMisTerms = importantTerms.filter { it.favorsMisleading }.take(3).joinToString(", ") { "'${it.term}'" }
        val topRelTerms = importantTerms.filter { !it.favorsMisleading }.take(3).joinToString(", ") { "'${it.term}'" }

        return buildString {
            append("${model.displayName} estimated a $percentMis% misleading-pattern score across $tokenCount extracted terms/bigrams. ")
            when (classification) {
                ScreeningClassification.POTENTIALLY_MISLEADING ->
                    append("The text aligns closely with sensational or unverified framing seen in misleading training samples")
                ScreeningClassification.POTENTIALLY_RELIABLE ->
                    append("The phrasing aligns more closely with neutral, attributed reporting patterns in the training corpus")
                ScreeningClassification.NEEDS_VERIFICATION ->
                    append("Signals fall inside the uncertainty band, so the classifier refrains from a strong directional label")
            }
            append(". ")
            append("$agreeCount of ${allPreds.size} trained models reached this same screening category. ")
            if (highFlags > 0) append("Detected $highFlags high-priority linguistic risk indicator(s). ")
            if (positiveFlags > 0) append("Detected $positiveFlags attribution or measured-language cue(s). ")
            if (topMisTerms.isNotEmpty() && classification != ScreeningClassification.POTENTIALLY_RELIABLE) {
                append("Key risk-weighted patterns: $topMisTerms. ")
            }
            if (topRelTerms.isNotEmpty() && classification != ScreeningClassification.POTENTIALLY_MISLEADING) {
                append("Key reliability-weighted patterns: $topRelTerms.")
            }
        }.trim()
    }

    companion object {
        private const val CACHE_FILE_NAME = "truthlens_models_v1.json"
        private const val MODEL_SCHEMA_VERSION = 1

        val sampleArticles: List<SampleArticle> = listOf(
            SampleArticle(
                label = "Sample: Measured Science Report",
                headline = "European researchers validate improved atmospheric methane tracking sensors",
                body = "An international consortium of climate physicists announced Wednesday that calibrated satellite spectrometers detected regional methane plumes with higher spatial resolution during a twelve-month field test. Findings published in a peer-reviewed journal detail error margins verified against aircraft measurements, while researchers noted that cloud cover still restricts continuous monitoring in tropical regions.",
                note = "Example neutral, attributed reporting"
            ),
            SampleArticle(
                label = "Sample: Sensational Viral Claim",
                headline = "SHOCKING LEAK: Secret scientists admit cell towers pause rainfall overnight!",
                body = "BREAKING BOMBSHELL! An anonymous insider nobody can verify claims shadowy elites rigged every wireless tower to block rainstorms starting tonight! Mainstream media refuses to cover this outrageous conspiracy. Share this urgent warning immediately before censors delete everything!",
                note = "Example high-sensationalism claim"
            ),
            SampleArticle(
                label = "Sample: Ambiguous / Needs Context",
                headline = "New local report sparks debate over downtown transit schedule changes",
                body = "Several commuters online expressed surprise after hearing talk about upcoming route adjustments across downtown bus lines. Some claim evening trips might expand, while others worry about delays near station corridors. No official schedule document was attached to the thread.",
                note = "Example short claim lacking attribution"
            )
        )
    }
}
