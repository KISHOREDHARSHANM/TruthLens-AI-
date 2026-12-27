package com.example.ml

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Sparse TF-IDF vector representation: map of vocabulary index -> L2-normalized TF-IDF weight.
 */
typealias SparseVector = Map<Int, Double>

/**
 * Real TF-IDF vectorizer with sublinear term-frequency scaling, smoothed IDF,
 * minimum document-frequency filtering, and L2 normalization.
 */
class TfIdfVectorizer(
    private val minDf: Int = 1,
    private val maxFeatures: Int = 2500
) {
    var vocabulary: Map<String, Int> = emptyMap()
        private set
    var idf: DoubleArray = DoubleArray(0)
        private set
    var reverseVocabulary: List<String> = emptyList()
        private set

    fun fit(tokenizedDocs: List<List<String>>): TfIdfVectorizer {
        val docFreq = HashMap<String, Int>()
        val termFreqGlobal = HashMap<String, Int>()

        for (tokens in tokenizedDocs) {
            val seen = HashSet<String>()
            for (token in tokens) {
                termFreqGlobal[token] = (termFreqGlobal[token] ?: 0) + 1
                if (seen.add(token)) {
                    docFreq[token] = (docFreq[token] ?: 0) + 1
                }
            }
        }

        val selectedTerms = docFreq.entries
            .filter { it.value >= minDf }
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenByDescending { termFreqGlobal[it.key] ?: 0 }
                    .thenBy { it.key }
            )
            .take(maxFeatures)
            .map { it.key }

        val vocab = LinkedHashMap<String, Int>(selectedTerms.size)
        val idfArray = DoubleArray(selectedTerms.size)
        val n = tokenizedDocs.size.toDouble()

        selectedTerms.forEachIndexed { idx, term ->
            vocab[term] = idx
            val df = (docFreq[term] ?: 0).toDouble()
            // Scikit-learn smooth_idf=True formula: ln((1 + n) / (1 + df)) + 1
            idfArray[idx] = ln((1.0 + n) / (1.0 + df)) + 1.0
        }

        vocabulary = vocab
        idf = idfArray
        reverseVocabulary = selectedTerms
        return this
    }

    fun transformDocument(tokens: List<String>): SparseVector {
        if (vocabulary.isEmpty() || tokens.isEmpty()) return emptyMap()
        val counts = HashMap<Int, Int>()
        for (token in tokens) {
            val idx = vocabulary[token] ?: continue
            counts[idx] = (counts[idx] ?: 0) + 1
        }
        if (counts.isEmpty()) return emptyMap()

        val weights = HashMap<Int, Double>(counts.size)
        var normSq = 0.0
        for ((idx, count) in counts) {
            // Sublinear TF scaling: 1 + ln(tf)
            val tf = 1.0 + ln(count.toDouble())
            val w = tf * idf[idx]
            weights[idx] = w
            normSq += w * w
        }
        val norm = sqrt(normSq)
        if (norm > 1e-12) {
            val normalized = HashMap<Int, Double>(weights.size)
            for ((idx, w) in weights) {
                normalized[idx] = w / norm
            }
            return normalized
        }
        return weights
    }

    fun fitTransform(tokenizedDocs: List<List<String>>): List<SparseVector> {
        fit(tokenizedDocs)
        return tokenizedDocs.map { transformDocument(it) }
    }

    fun transform(tokenizedDocs: List<List<String>>): List<SparseVector> =
        tokenizedDocs.map { transformDocument(it) }

    fun toJson(): JSONObject {
        val termsArray = JSONArray()
        val idfArray = JSONArray()
        reverseVocabulary.forEachIndexed { idx, term ->
            termsArray.put(term)
            idfArray.put(idf[idx])
        }
        return JSONObject()
            .put("terms", termsArray)
            .put("idf", idfArray)
    }

    companion object {
        fun fromJson(json: JSONObject): TfIdfVectorizer {
            val termsArray = json.getJSONArray("terms")
            val idfArray = json.getJSONArray("idf")
            val terms = ArrayList<String>(termsArray.length())
            val vocab = LinkedHashMap<String, Int>(termsArray.length())
            val idfs = DoubleArray(idfArray.length())
            for (i in 0 until termsArray.length()) {
                val term = termsArray.getString(i)
                terms.add(term)
                vocab[term] = i
                idfs[i] = idfArray.getDouble(i)
            }
            return TfIdfVectorizer().apply {
                this.vocabulary = vocab
                this.idf = idfs
                this.reverseVocabulary = terms
            }
        }
    }
}
