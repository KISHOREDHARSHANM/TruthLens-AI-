package com.example.ml

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.random.Random

/**
 * Supported on-device text classification algorithms trained on the TF-IDF feature space.
 */
enum class MlModelType(val displayName: String, val shortName: String, val description: String) {
    NAIVE_BAYES(
        displayName = "Multinomial Naive Bayes",
        shortName = "Naive Bayes",
        description = "Probabilistic generative baseline with Laplace smoothing; fast and effective on word-frequency cues."
    ),
    LOGISTIC_REGRESSION(
        displayName = "Logistic Regression",
        shortName = "Logistic Reg.",
        description = "L2-regularized linear probabilistic classifier producing well-calibrated probability estimates."
    ),
    LINEAR_SVM(
        displayName = "Linear Support Vector Machine",
        shortName = "Linear SVM",
        description = "Maximum-margin hyperplane classifier trained with L2-regularized hinge loss via SGD."
    );

    companion object {
        fun fromName(name: String?): MlModelType =
            entries.firstOrNull { it.name == name || it.displayName == name } ?: LOGISTIC_REGRESSION
    }
}

interface BinaryTextClassifier {
    val type: MlModelType
    fun predictMisleadingProbability(vector: SparseVector): Double
    fun predictLabel(vector: SparseVector): Int = if (predictMisleadingProbability(vector) >= 0.5) 1 else 0
    /**
     * Positive score pushes toward label 1 (Misleading); negative pushes toward label 0 (Reliable).
     */
    fun featureContribution(featureIndex: Int, value: Double): Double
    fun toJson(): JSONObject
}

/**
 * Multinomial Naive Bayes operating over TF-IDF weighted feature vectors with Laplace smoothing.
 */
class MultinomialNaiveBayes(
    private val vocabSize: Int,
    private val alpha: Double = 1.0
) : BinaryTextClassifier {
    override val type: MlModelType = MlModelType.NAIVE_BAYES

    private var logPrior0: Double = ln(0.5)
    private var logPrior1: Double = ln(0.5)
    private var logLik0: DoubleArray = DoubleArray(vocabSize)
    private var logLik1: DoubleArray = DoubleArray(vocabSize)

    fun fit(vectors: List<SparseVector>, labels: List<Int>) {
        var count0 = 0
        var count1 = 0
        val featSum0 = DoubleArray(vocabSize)
        val featSum1 = DoubleArray(vocabSize)
        var total0 = 0.0
        var total1 = 0.0

        for (i in vectors.indices) {
            val vec = vectors[i]
            if (labels[i] == 1) {
                count1++
                for ((idx, v) in vec) {
                    featSum1[idx] += v
                    total1 += v
                }
            } else {
                count0++
                for ((idx, v) in vec) {
                    featSum0[idx] += v
                    total0 += v
                }
            }
        }

        val totalDocs = (count0 + count1).coerceAtLeast(1).toDouble()
        logPrior0 = ln((count0 + 1e-6) / totalDocs)
        logPrior1 = ln((count1 + 1e-6) / totalDocs)

        val denom0 = total0 + alpha * vocabSize
        val denom1 = total1 + alpha * vocabSize
        logLik0 = DoubleArray(vocabSize) { idx -> ln((featSum0[idx] + alpha) / denom0) }
        logLik1 = DoubleArray(vocabSize) { idx -> ln((featSum1[idx] + alpha) / denom1) }
    }

    override fun predictMisleadingProbability(vector: SparseVector): Double {
        var score0 = logPrior0
        var score1 = logPrior1
        for ((idx, value) in vector) {
            if (idx < vocabSize) {
                score0 += value * logLik0[idx]
                score1 += value * logLik1[idx]
            }
        }
        // Numerically stable softmax for binary class
        val maxScore = max(score0, score1)
        val exp0 = exp(score0 - maxScore)
        val exp1 = exp(score1 - maxScore)
        return (exp1 / (exp0 + exp1)).coerceIn(0.01, 0.99)
    }

    override fun featureContribution(featureIndex: Int, value: Double): Double {
        if (featureIndex >= vocabSize) return 0.0
        return value * (logLik1[featureIndex] - logLik0[featureIndex])
    }

    override fun toJson(): JSONObject = JSONObject()
        .put("vocabSize", vocabSize)
        .put("alpha", alpha)
        .put("logPrior0", logPrior0)
        .put("logPrior1", logPrior1)
        .put("logLik0", doubleArrayToJson(logLik0))
        .put("logLik1", doubleArrayToJson(logLik1))

    companion object {
        fun fromJson(json: JSONObject): MultinomialNaiveBayes {
            val size = json.getInt("vocabSize")
            return MultinomialNaiveBayes(size, json.optDouble("alpha", 1.0)).apply {
                logPrior0 = json.getDouble("logPrior0")
                logPrior1 = json.getDouble("logPrior1")
                logLik0 = jsonToDoubleArray(json.getJSONArray("logLik0"))
                logLik1 = jsonToDoubleArray(json.getJSONArray("logLik1"))
            }
        }
    }
}

/**
 * L2-regularized Logistic Regression trained with stochastic gradient descent.
 */
class LogisticRegressionClassifier(
    private val vocabSize: Int,
    private val learningRate: Double = 0.6,
    private val l2Lambda: Double = 0.002,
    private val epochs: Int = 80
) : BinaryTextClassifier {
    override val type: MlModelType = MlModelType.LOGISTIC_REGRESSION

    private var weights: DoubleArray = DoubleArray(vocabSize)
    private var bias: Double = 0.0

    fun fit(vectors: List<SparseVector>, labels: List<Int>, seed: Long = 42L) {
        weights = DoubleArray(vocabSize)
        bias = 0.0
        val rng = Random(seed)
        val indices = vectors.indices.toMutableList()
        val n = vectors.size.coerceAtLeast(1).toDouble()

        for (epoch in 0 until epochs) {
            indices.shuffle(rng)
            val lr = learningRate / (1.0 + 0.015 * epoch)
            for (i in indices) {
                val vec = vectors[i]
                val y = labels[i].toDouble()
                val z = dot(vec) + bias
                val pred = sigmoid(z)
                val err = pred - y

                // L2 weight decay applied efficiently per step
                val decay = 1.0 - lr * l2Lambda / n
                for ((idx, v) in vec) {
                    weights[idx] = weights[idx] * decay - lr * err * v
                }
                bias -= lr * err
            }
        }
    }

    private fun dot(vector: SparseVector): Double {
        var sum = 0.0
        for ((idx, value) in vector) {
            if (idx < vocabSize) sum += weights[idx] * value
        }
        return sum
    }

    override fun predictMisleadingProbability(vector: SparseVector): Double =
        sigmoid(dot(vector) + bias).coerceIn(0.01, 0.99)

    override fun featureContribution(featureIndex: Int, value: Double): Double =
        if (featureIndex < vocabSize) weights[featureIndex] * value else 0.0

    override fun toJson(): JSONObject = JSONObject()
        .put("vocabSize", vocabSize)
        .put("bias", bias)
        .put("weights", doubleArrayToJson(weights))

    companion object {
        fun fromJson(json: JSONObject): LogisticRegressionClassifier {
            val size = json.getInt("vocabSize")
            return LogisticRegressionClassifier(size).apply {
                bias = json.getDouble("bias")
                weights = jsonToDoubleArray(json.getJSONArray("weights"))
            }
        }
    }
}

/**
 * Linear Support Vector Machine (SVM) minimizing L2-regularized hinge loss via SGD.
 * Uses Platt-style sigmoid scaling over margin distance for interpretable probability display.
 */
class LinearSvmClassifier(
    private val vocabSize: Int,
    private val cParam: Double = 1.8,
    private val epochs: Int = 90
) : BinaryTextClassifier {
    override val type: MlModelType = MlModelType.LINEAR_SVM

    private var weights: DoubleArray = DoubleArray(vocabSize)
    private var bias: Double = 0.0

    fun fit(vectors: List<SparseVector>, labels: List<Int>, seed: Long = 101L) {
        weights = DoubleArray(vocabSize)
        bias = 0.0
        val rng = Random(seed)
        val indices = vectors.indices.toMutableList()
        val n = vectors.size.coerceAtLeast(1).toDouble()
        val lambda = 1.0 / (cParam * n)
        var step = 1.0

        for (epoch in 0 until epochs) {
            indices.shuffle(rng)
            for (i in indices) {
                val lr = (1.0 / (lambda * step)).coerceAtMost(0.5)
                step += 1.0
                val vec = vectors[i]
                val ySigned = if (labels[i] == 1) 1.0 else -1.0
                val margin = ySigned * (dot(vec) + bias)

                val shrink = (1.0 - lr * lambda).coerceIn(0.0, 1.0)
                if (margin < 1.0) {
                    for ((idx, v) in vec) {
                        weights[idx] = weights[idx] * shrink + lr * ySigned * v
                    }
                    bias += lr * ySigned * 0.5
                } else {
                    for ((idx, _) in vec) {
                        weights[idx] *= shrink
                    }
                }
            }
        }
    }

    private fun dot(vector: SparseVector): Double {
        var sum = 0.0
        for ((idx, value) in vector) {
            if (idx < vocabSize) sum += weights[idx] * value
        }
        return sum
    }

    override fun predictMisleadingProbability(vector: SparseVector): Double {
        val rawMargin = dot(vector) + bias
        // Scaled sigmoid calibration maps hinge margin cleanly into (0, 1)
        return sigmoid(rawMargin * 2.2).coerceIn(0.01, 0.99)
    }

    override fun featureContribution(featureIndex: Int, value: Double): Double =
        if (featureIndex < vocabSize) weights[featureIndex] * value else 0.0

    override fun toJson(): JSONObject = JSONObject()
        .put("vocabSize", vocabSize)
        .put("bias", bias)
        .put("weights", doubleArrayToJson(weights))

    companion object {
        fun fromJson(json: JSONObject): LinearSvmClassifier {
            val size = json.getInt("vocabSize")
            return LinearSvmClassifier(size).apply {
                bias = json.getDouble("bias")
                weights = jsonToDoubleArray(json.getJSONArray("weights"))
            }
        }
    }
}

private fun sigmoid(z: Double): Double {
    val clamped = z.coerceIn(-30.0, 30.0)
    return 1.0 / (1.0 + exp(-clamped))
}

private fun doubleArrayToJson(arr: DoubleArray): JSONArray {
    val json = JSONArray()
    for (d in arr) {
        // Round slightly for compact cache storage without impacting inference precision
        json.put(Math.round(d * 100000.0) / 100000.0)
    }
    return json
}

private fun jsonToDoubleArray(arr: JSONArray): DoubleArray =
    DoubleArray(arr.length()) { i -> arr.getDouble(i) }
