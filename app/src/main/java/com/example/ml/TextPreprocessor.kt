package com.example.ml

import kotlin.math.abs

/**
 * Indicators of potentially sensational, unverified, or manipulative news framing.
 * Surfaced transparently as explainable linguistic signals — never as proof of falsehood.
 */
data class LinguisticIndicator(
    val title: String,
    val detail: String,
    val severity: IndicatorSeverity,
    val matchCount: Int,
    val matchedExamples: List<String> = emptyList()
)

enum class IndicatorSeverity { HIGH, MEDIUM, POSITIVE }

object TextPreprocessor {

    private val urlRegex = Regex("""https?://\S+|www\.\S+""", RegexOption.IGNORE_CASE)
    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val nonAlphaRegex = Regex("""[^a-z\s]""")
    private val whitespaceRegex = Regex("""\s+""")

    // Standard English stop-word list (inspired by NLTK English corpus)
    val stopWords: Set<String> = setOf(
        "a", "about", "above", "after", "again", "against", "all", "am", "an", "and", "any",
        "are", "aren", "as", "at", "be", "because", "been", "before", "being", "below",
        "between", "both", "but", "by", "can", "could", "did", "do", "does", "doing", "down",
        "during", "each", "few", "for", "from", "further", "had", "has", "have", "having",
        "he", "her", "here", "hers", "herself", "him", "himself", "his", "how", "i", "if",
        "in", "into", "is", "it", "its", "itself", "just", "me", "more", "most", "my",
        "myself", "no", "nor", "not", "now", "of", "off", "on", "once", "only", "or", "other",
        "our", "ours", "ourselves", "out", "over", "own", "same", "she", "should", "so",
        "some", "such", "than", "that", "the", "their", "theirs", "them", "themselves",
        "then", "there", "these", "they", "this", "those", "through", "to", "too", "under",
        "until", "up", "very", "was", "we", "were", "what", "when", "where", "which", "while",
        "who", "whom", "why", "will", "with", "would", "you", "your", "yours", "yourself",
        "yourselves", "also", "get", "got", "one", "two", "new", "may", "said"
    )

    private val sensationalPhrases = listOf(
        "shocking", "bombshell", "breaking", "exposed", "urgent", "wake up",
        "secret", "miracle", "overnight", "guaranteed", "banned", "forbidden",
        "cover-up", "cover up", "big pharma", "share before", "share this",
        "forward this", "before they delete", "doctors hate", "mainstream media",
        "unbelievable", "terrifying", "explosive", "outrageous", "panic", "scam",
        "instant", "100 percent", "zero risk", "censored", "mind-blowing",
        "mindblowing", "elites", "shadowy", "conspiracy"
    )

    private val hedgingAndAttributionTerms = listOf(
        "according to", "peer-reviewed", "published in", "journal", "researchers",
        "study", "clinical trial", "data", "report", "officials", "commission",
        "spokesperson", "cautioned", "estimated", "preliminary", "survey",
        "university", "statistics", "analysts", "evidence", "audit", "committee",
        "noted", "emphasized", "confirmed", "archives", "scientists"
    )

    private val urgencyPhrases = listOf(
        "act now", "right now", "before midnight", "before it is too late",
        "immediately", "hurry", "click fast", "limited-time", "stop everything",
        "spread the alarm", "alert", "emergency warning"
    )

    private val anonymousSourcePhrases = listOf(
        "anonymous insider", "unnamed source", "unnamed whistleblower",
        "nobody can verify", "unverified", "unconfirmed", "rumors", "whispers",
        "mysterious blog", "anonymous source", "supposedly", "allegedly"
    )

    fun cleanText(raw: String): String {
        val noHtml = htmlTagRegex.replace(raw, " ")
        val noUrls = urlRegex.replace(noHtml, " ")
        val lower = noUrls.lowercase()
        val alphaOnly = nonAlphaRegex.replace(lower, " ")
        return whitespaceRegex.replace(alphaOnly, " ").trim()
    }

    /**
     * Tokenizes text, removes stop words and 1-char tokens, and appends bigrams
     * to capture phrases such as "peer reviewed" or "big pharma".
     */
    fun tokenize(raw: String, includeBigrams: Boolean = true): List<String> {
        val cleaned = cleanText(raw)
        if (cleaned.isEmpty()) return emptyList()
        val unigrams = cleaned
            .split(' ')
            .filter { it.length >= 2 && it !in stopWords }
        if (!includeBigrams || unigrams.size < 2) return unigrams
        val bigrams = ArrayList<String>(unigrams.size - 1)
        for (i in 0 until unigrams.size - 1) {
            bigrams.add("${unigrams[i]}_${unigrams[i + 1]}")
        }
        return unigrams + bigrams
    }

    fun analyzeIndicators(headline: String, body: String): List<LinguisticIndicator> {
        val combined = "$headline $body"
        val lower = combined.lowercase()
        val indicators = mutableListOf<LinguisticIndicator>()

        val foundSensational = sensationalPhrases.filter { it in lower }
        if (foundSensational.isNotEmpty()) {
            indicators.add(
                LinguisticIndicator(
                    title = "Sensational or Emotionally Charged Language",
                    detail = "Contains high-arousal words frequently used to provoke clicks or outrage rather than inform.",
                    severity = if (foundSensational.size >= 3) IndicatorSeverity.HIGH else IndicatorSeverity.MEDIUM,
                    matchCount = foundSensational.size,
                    matchedExamples = foundSensational.take(6)
                )
            )
        }

        val foundUrgency = urgencyPhrases.filter { it in lower }
        if (foundUrgency.isNotEmpty()) {
            indicators.add(
                LinguisticIndicator(
                    title = "Urgency & Sharing Pressure",
                    detail = "Uses time-pressure wording asking readers to react or share before checking primary sources.",
                    severity = IndicatorSeverity.HIGH,
                    matchCount = foundUrgency.size,
                    matchedExamples = foundUrgency.take(4)
                )
            )
        }

        val foundAnonymous = anonymousSourcePhrases.filter { it in lower }
        if (foundAnonymous.isNotEmpty()) {
            indicators.add(
                LinguisticIndicator(
                    title = "Unverified or Anonymous Claims",
                    detail = "References unconfirmed rumors, unnamed insiders, or unverifiable sources without citations.",
                    severity = IndicatorSeverity.HIGH,
                    matchCount = foundAnonymous.size,
                    matchedExamples = foundAnonymous.take(4)
                )
            )
        }

        val exclamationCount = combined.count { it == '!' }
        if (exclamationCount >= 2) {
            indicators.add(
                LinguisticIndicator(
                    title = "Excessive Exclamation Punctuation",
                    detail = "Detected $exclamationCount exclamation marks. Objective news reporting typically minimizes emphatic punctuation.",
                    severity = if (exclamationCount >= 4) IndicatorSeverity.HIGH else IndicatorSeverity.MEDIUM,
                    matchCount = exclamationCount,
                    matchedExamples = listOf("$exclamationCount '!' marks")
                )
            )
        }

        val words = combined.split(whitespaceRegex).filter { it.isNotBlank() }
        val allCapsWords = words.filter { w ->
            val letters = w.filter { it.isLetter() }
            letters.length >= 4 && letters.all { it.isUpperCase() }
        }
        val capsRatio = if (words.isNotEmpty()) allCapsWords.size.toDouble() / words.size else 0.0
        if (allCapsWords.size >= 2 || capsRatio > 0.12) {
            indicators.add(
                LinguisticIndicator(
                    title = "Elevated All-Caps Usage",
                    detail = "Found ${allCapsWords.size} fully capitalized words, a stylistic pattern common in clickbait headlines.",
                    severity = if (allCapsWords.size >= 4) IndicatorSeverity.HIGH else IndicatorSeverity.MEDIUM,
                    matchCount = allCapsWords.size,
                    matchedExamples = allCapsWords.distinct().take(5)
                )
            )
        }

        val foundAttribution = hedgingAndAttributionTerms.filter { it in lower }
        if (foundAttribution.isNotEmpty()) {
            indicators.add(
                LinguisticIndicator(
                    title = "Attribution & Measured Framing",
                    detail = "Uses journalistic attribution or cautious scientific/reporting language (still verify the actual source).",
                    severity = IndicatorSeverity.POSITIVE,
                    matchCount = foundAttribution.size,
                    matchedExamples = foundAttribution.take(6)
                )
            )
        } else if (words.size >= 15) {
            indicators.add(
                LinguisticIndicator(
                    title = "No Explicit Source Attribution",
                    detail = "No references to published studies, official statements, named institutions, or verifiable records were detected.",
                    severity = IndicatorSeverity.MEDIUM,
                    matchCount = 1
                )
            )
        }

        return indicators
    }

    fun inferCategory(headline: String, body: String): String {
        val text = cleanText("$headline $body")
        val scores = mapOf(
            "Science" to countMatches(text, listOf("nasa", "telescope", "planet", "space", "research", "quantum", "fossil", "physics", "chemistry", "gravity", "volcano", "geologist", "galaxy", "solar", "atom", "science", "experiment", "dinosaur")),
            "Health" to countMatches(text, listOf("health", "hospital", "vaccine", "clinical", "trial", "doctor", "medical", "disease", "patient", "therapy", "diet", "cancer", "pharma", "medicine", "sleep", "dental", "virus", "cure", "allergy")),
            "Politics" to countMatches(text, listOf("council", "government", "committee", "lawmaker", "senate", "court", "election", "voter", "tax", "treaty", "policy", "regulation", "mayor", "parliament", "agency", "ballot", "city", "authority")),
            "Finance" to countMatches(text, listOf("bank", "interest", "rate", "inflation", "market", "stock", "bond", "credit", "loan", "economy", "price", "debt", "investment", "currency", "crypto", "profit", "trade", "earnings", "tax", "fund", "money")),
            "Technology" to countMatches(text, listOf("software", "chip", "cybersecurity", "router", "battery", "robot", "browser", "cloud", "smartphone", "wifi", "bluetooth", "encryption", "algorithm", "internet", "satellite", "update", "data", "tech", "sensor", "compiler")),
            "Environment" to countMatches(text, listOf("climate", "ice", "coral", "forest", "water", "rain", "aquifer", "wind", "solar", "carbon", "ecosystem", "ocean", "weather", "drought", "glacier", "wetland", "wildlife", "pollution", "emissions", "tree"))
        )
        val best = scores.maxByOrNull { it.value }
        return if (best != null && best.value > 0) best.key else "General"
    }

    private fun countMatches(text: String, keywords: List<String>): Int {
        val tokens = text.split(' ').toSet()
        return keywords.count { kw -> kw in tokens || text.contains(kw) }
    }

    fun formatDurationMs(ms: Long): String {
        return if (ms < 1000L) "${ms}ms" else String.format("%.2fs", abs(ms) / 1000.0)
    }
}
