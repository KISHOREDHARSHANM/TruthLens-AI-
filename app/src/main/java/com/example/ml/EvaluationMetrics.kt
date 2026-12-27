package com.example.ml

import org.json.JSONObject

/**
 * Actual evaluation metrics computed on the held-out stratified test split.
 * Positive class (1) = Potentially Misleading; Negative class (0) = Potentially Reliable.
 */
data class ModelEvaluation(
    val modelType: MlModelType,
    val accuracy: Double,
    val precision: Double,
    val recall: Double,
    val f1Score: Double,
    val truePositive: Int,
    val falsePositive: Int,
    val trueNegative: Int,
    val falseNegative: Int,
    val testSampleCount: Int
) {
    fun toJson(): JSONObject = JSONObject()
        .put("model", modelType.name)
        .put("accuracy", accuracy)
        .put("precision", precision)
        .put("recall", recall)
        .put("f1Score", f1Score)
        .put("tp", truePositive)
        .put("fp", falsePositive)
        .put("tn", trueNegative)
        .put("fn", falseNegative)
        .put("testSampleCount", testSampleCount)

    companion object {
        fun compute(
            model: BinaryTextClassifier,
            testVectors: List<SparseVector>,
            testLabels: List<Int>
        ): ModelEvaluation {
            var tp = 0
            var fp = 0
            var tn = 0
            var fn = 0
            for (i in testVectors.indices) {
                val predicted = model.predictLabel(testVectors[i])
                val actual = testLabels[i]
                when {
                    predicted == 1 && actual == 1 -> tp++
                    predicted == 1 && actual == 0 -> fp++
                    predicted == 0 && actual == 0 -> tn++
                    else -> fn++
                }
            }
            val total = (tp + fp + tn + fn).coerceAtLeast(1).toDouble()
            val accuracy = (tp + tn) / total
            val precision = if (tp + fp == 0) 0.0 else tp.toDouble() / (tp + fp)
            val recall = if (tp + fn == 0) 0.0 else tp.toDouble() / (tp + fn)
            val f1 = if (precision + recall == 0.0) 0.0 else 2.0 * precision * recall / (precision + recall)
            return ModelEvaluation(
                modelType = model.type,
                accuracy = accuracy,
                precision = precision,
                recall = recall,
                f1Score = f1,
                truePositive = tp,
                falsePositive = fp,
                trueNegative = tn,
                falseNegative = fn,
                testSampleCount = testVectors.size
            )
        }

        fun fromJson(json: JSONObject): ModelEvaluation = ModelEvaluation(
            modelType = MlModelType.fromName(json.getString("model")),
            accuracy = json.getDouble("accuracy"),
            precision = json.getDouble("precision"),
            recall = json.getDouble("recall"),
            f1Score = json.getDouble("f1Score"),
            truePositive = json.getInt("tp"),
            falsePositive = json.getInt("fp"),
            trueNegative = json.getInt("tn"),
            falseNegative = json.getInt("fn"),
            testSampleCount = json.getInt("testSampleCount")
        )
    }
}

data class DatasetSummary(
    val totalSamples: Int,
    val trainSamples: Int,
    val testSamples: Int,
    val reliableCount: Int,
    val misleadingCount: Int,
    val vocabularySize: Int,
    val trainedAtMillis: Long,
    val trainingDurationMs: Long,
    val loadedFromCache: Boolean
) {
    fun toJson(): JSONObject = JSONObject()
        .put("totalSamples", totalSamples)
        .put("trainSamples", trainSamples)
        .put("testSamples", testSamples)
        .put("reliableCount", reliableCount)
        .put("misleadingCount", misleadingCount)
        .put("vocabularySize", vocabularySize)
        .put("trainedAtMillis", trainedAtMillis)
        .put("trainingDurationMs", trainingDurationMs)

    companion object {
        fun fromJson(json: JSONObject): DatasetSummary = DatasetSummary(
            totalSamples = json.getInt("totalSamples"),
            trainSamples = json.getInt("trainSamples"),
            testSamples = json.getInt("testSamples"),
            reliableCount = json.getInt("reliableCount"),
            misleadingCount = json.getInt("misleadingCount"),
            vocabularySize = json.getInt("vocabularySize"),
            trainedAtMillis = json.getLong("trainedAtMillis"),
            trainingDurationMs = json.getLong("trainingDurationMs"),
            loadedFromCache = true
        )
    }
}
