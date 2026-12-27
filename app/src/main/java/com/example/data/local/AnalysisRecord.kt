package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ml.IndicatorSeverity
import com.example.ml.LinguisticIndicator
import com.example.ml.MlAnalysisOutput
import com.example.ml.MlModelType
import com.example.ml.ModelPredictionSummary
import com.example.ml.ScreeningClassification
import com.example.ml.WeightedTerm
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent SQLite record representing one completed article or URL analysis.
 */
@Entity(tableName = "analysis_records")
data class AnalysisRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val headline: String,
    val content: String,
    val sourceUrl: String? = null,
    val publisherName: String? = null,
    val author: String? = null,
    val publishedDate: String? = null,
    val referenceLinksJson: String = "[]",
    val category: String,
    val selectedModel: String,
    val classification: String,
    val modelConfidence: Double,
    val misleadingProbability: Double,
    val allModelPredictionsJson: String,
    val indicatorsJson: String,
    val importantTermsJson: String,
    val explanation: String,
    val limitations: String,
    val aiDeepAnalysis: String? = null,
    val aiIsPlaceholder: Boolean = true,
    val inputType: String = INPUT_TEXT,
    val verificationStatus: String = VERIFY_NO_URL,
    val analyzedAt: Long = System.currentTimeMillis()
) {
    fun classificationEnum(): ScreeningClassification = ScreeningClassification.fromLabel(classification)
    fun modelEnum(): MlModelType = MlModelType.fromName(selectedModel)

    fun parseIndicators(): List<LinguisticIndicator> = runCatching {
        val arr = JSONArray(indicatorsJson)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val exArr = obj.optJSONArray("examples") ?: JSONArray()
            LinguisticIndicator(
                title = obj.getString("title"),
                detail = obj.getString("detail"),
                severity = runCatching { IndicatorSeverity.valueOf(obj.getString("severity")) }
                    .getOrDefault(IndicatorSeverity.MEDIUM),
                matchCount = obj.optInt("count", 1),
                matchedExamples = (0 until exArr.length()).map { exArr.getString(it) }
            )
        }
    }.getOrDefault(emptyList())

    fun parseImportantTerms(): List<WeightedTerm> = runCatching {
        val arr = JSONArray(importantTermsJson)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            WeightedTerm(
                term = obj.getString("term"),
                tfidfWeight = obj.getDouble("tfidf"),
                contribution = obj.getDouble("contribution")
            )
        }
    }.getOrDefault(emptyList())

    fun parseAllModelPredictions(): List<ModelPredictionSummary> = runCatching {
        val arr = JSONArray(allModelPredictionsJson)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            ModelPredictionSummary(
                modelType = MlModelType.fromName(obj.getString("model")),
                misleadingProbability = obj.getDouble("probability"),
                classification = ScreeningClassification.fromLabel(obj.getString("classification"))
            )
        }
    }.getOrDefault(emptyList())

    fun parseReferenceLinks(): List<String> = runCatching {
        val arr = JSONArray(referenceLinksJson)
        (0 until arr.length()).map { arr.getString(it) }
    }.getOrDefault(emptyList())

    companion object {
        const val INPUT_TEXT = "TEXT"
        const val INPUT_URL = "URL"
        const val VERIFY_NO_URL = "No URL provided — text screening only"
        const val VERIFY_METADATA_FETCHED = "Page metadata & content retrieved (independent check required)"
        const val VERIFY_EXTERNAL_UNVERIFIED = "URL provided — external claims unverified"

        fun fromAnalysisOutput(
            output: MlAnalysisOutput,
            sourceUrl: String? = null,
            publisherName: String? = null,
            author: String? = null,
            publishedDate: String? = null,
            referenceLinks: List<String> = emptyList(),
            aiDeepAnalysis: String? = null,
            aiIsPlaceholder: Boolean = true,
            inputType: String = if (sourceUrl.isNullOrBlank()) INPUT_TEXT else INPUT_URL,
            verificationStatus: String = if (sourceUrl.isNullOrBlank()) VERIFY_NO_URL else VERIFY_METADATA_FETCHED
        ): AnalysisRecord {
            val indicatorsArr = JSONArray().apply {
                output.indicators.forEach { ind ->
                    put(
                        JSONObject()
                            .put("title", ind.title)
                            .put("detail", ind.detail)
                            .put("severity", ind.severity.name)
                            .put("count", ind.matchCount)
                            .put("examples", JSONArray(ind.matchedExamples))
                    )
                }
            }
            val termsArr = JSONArray().apply {
                output.importantTerms.forEach { term ->
                    put(
                        JSONObject()
                            .put("term", term.term)
                            .put("tfidf", term.tfidfWeight)
                            .put("contribution", term.contribution)
                    )
                }
            }
            val allPredsArr = JSONArray().apply {
                output.allModelPredictions.forEach { pred ->
                    put(
                        JSONObject()
                            .put("model", pred.modelType.name)
                            .put("probability", pred.misleadingProbability)
                            .put("classification", pred.classification.label)
                    )
                }
            }
            return AnalysisRecord(
                headline = output.headline,
                content = output.content,
                sourceUrl = sourceUrl?.takeIf { it.isNotBlank() },
                publisherName = publisherName?.takeIf { it.isNotBlank() },
                author = author?.takeIf { it.isNotBlank() },
                publishedDate = publishedDate?.takeIf { it.isNotBlank() },
                referenceLinksJson = JSONArray(referenceLinks).toString(),
                category = output.category,
                selectedModel = output.selectedModel.name,
                classification = output.classification.label,
                modelConfidence = output.modelConfidence,
                misleadingProbability = output.misleadingProbability,
                allModelPredictionsJson = allPredsArr.toString(),
                indicatorsJson = indicatorsArr.toString(),
                importantTermsJson = termsArr.toString(),
                explanation = output.explanation,
                limitations = output.limitations,
                aiDeepAnalysis = aiDeepAnalysis,
                aiIsPlaceholder = aiIsPlaceholder,
                inputType = inputType,
                verificationStatus = verificationStatus,
                analyzedAt = System.currentTimeMillis()
            )
        }
    }
}
