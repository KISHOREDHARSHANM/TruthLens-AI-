package com.example

import com.example.data.network.UrlArticleExtractor
import com.example.ml.IndicatorSeverity
import com.example.ml.LinearSvmClassifier
import com.example.ml.LogisticRegressionClassifier
import com.example.ml.ModelEvaluation
import com.example.ml.MultinomialNaiveBayes
import com.example.ml.TextPreprocessor
import com.example.ml.TfIdfVectorizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.net.InetAddress

@RunWith(RobolectricTestRunner::class)
class TruthLensMlAndSecurityTest {

    @Test
    fun preprocessor_stripsHtmlUrlsStopWordsAndGeneratesBigrams() {
        val raw = "<b>BREAKING:</b> Check https://example.com for the SECRET miracle cure!"
        val tokens = TextPreprocessor.tokenize(raw)
        assertFalse("Stop word 'the' should be removed", "the" in tokens)
        assertFalse("URL host should be stripped", "example" in tokens)
        assertTrue("Expected unigram 'secret'", "secret" in tokens)
        assertTrue("Expected bigram 'miracle_cure'", "miracle_cure" in tokens)
    }

    @Test
    fun indicatorDetector_flagsSensationalAndCreditsAttribution() {
        val sensational = TextPreprocessor.analyzeIndicators(
            headline = "SHOCKING BOMBSHELL: Secret cure EXPOSED!!",
            body = "An anonymous insider says share this RIGHT NOW before Big Pharma deletes it!!!"
        )
        assertTrue(sensational.any { it.severity == IndicatorSeverity.HIGH })

        val measured = TextPreprocessor.analyzeIndicators(
            headline = "University researchers publish solar battery trial",
            body = "According to the peer-reviewed journal report, officials noted modest gains in clinical survey data."
        )
        assertTrue(measured.any { it.severity == IndicatorSeverity.POSITIVE })
    }

    @Test
    fun tfidfAndAllThreeClassifiers_trainPredictAndSerialize() {
        val docs = listOf(
            "peer reviewed study published journal researchers measured clinical trial data",
            "central bank committee reported inflation statistics labor figures analysts noted",
            "nasa telescope spectrometer data verified water vapor exoplanet nature",
            "municipal audit confirmed transit budget competitive bidding engineering report",
            "shocking bombshell secret anonymous insider leaked share immediately censors",
            "doctors hate miracle overnight cure big pharma banned guaranteed 100 percent",
            "urgent alert shadowy elites cover up mainstream media silent wake up",
            "unbelievable loophole guaranteed instant profit zero risk click fast secret"
        )
        val labels = listOf(0, 0, 0, 0, 1, 1, 1, 1)
        val tokenized = docs.map { TextPreprocessor.tokenize(it) }

        val vec = TfIdfVectorizer().apply { fit(tokenized) }
        val vectors = vec.transform(tokenized)
        val vocabSize = vec.reverseVocabulary.size

        val nb = MultinomialNaiveBayes(vocabSize).apply { fit(vectors, labels) }
        val lr = LogisticRegressionClassifier(vocabSize).apply { fit(vectors, labels) }
        val svm = LinearSvmClassifier(vocabSize).apply { fit(vectors, labels) }

        val reliableTest = vec.transformDocument(TextPreprocessor.tokenize("researchers published peer reviewed journal data"))
        val misleadingTest = vec.transformDocument(TextPreprocessor.tokenize("shocking secret miracle cure share immediately"))

        listOf(nb, lr, svm).forEach { model ->
            val pRel = model.predictMisleadingProbability(reliableTest)
            val pMis = model.predictMisleadingProbability(misleadingTest)
            assertTrue("${model.type} should score reliable lower than misleading ($pRel vs $pMis)", pRel < pMis)
            val eval = ModelEvaluation.compute(model, vectors, labels)
            assertEquals(8, eval.truePositive + eval.trueNegative + eval.falsePositive + eval.falseNegative)
            assertTrue("Expected non-trivial accuracy for ${model.type}", eval.accuracy >= 0.75)
        }

        // Verify JSON serialization round-trip preserves vectorizer vocabulary
        val vecRoundTrip = TfIdfVectorizer.fromJson(vec.toJson())
        assertEquals(vec.reverseVocabulary, vecRoundTrip.reverseVocabulary)
    }

    @Test
    fun urlExtractor_blocksUnsafeSchemesCredentialsAndPrivateIps() {
        val extractor = UrlArticleExtractor()

        assertNull(extractor.validateAndParseUrl("file:///etc/passwd"))
        assertNull(extractor.validateAndParseUrl("javascript:alert(1)"))
        assertNull(extractor.validateAndParseUrl("ftp://example.com/file"))
        assertNull(extractor.validateAndParseUrl("https://user:pass@example.com/news"))
        assertNotNull(extractor.validateAndParseUrl("https://apnews.com/article/sample"))

        assertTrue(extractor.isBlockedAddress(InetAddress.getByName("127.0.0.1")))
        assertTrue(extractor.isBlockedAddress(InetAddress.getByName("169.254.169.254")))
        assertTrue(extractor.isBlockedAddress(InetAddress.getByName("10.0.0.5")))
        assertTrue(extractor.isBlockedAddress(InetAddress.getByName("172.16.10.2")))
        assertTrue(extractor.isBlockedAddress(InetAddress.getByName("192.168.1.100")))
        assertTrue(extractor.isBlockedAddress(InetAddress.getByName("100.64.0.1")))
        assertFalse(extractor.isBlockedAddress(InetAddress.getByName("93.184.216.34")))
    }

    @Test
    fun categoryInference_mapsExpectedDomains() {
        assertEquals("Health", TextPreprocessor.inferCategory("Hospital expands vaccine trial", "Clinical study monitors patients."))
        assertEquals("Finance", TextPreprocessor.inferCategory("Central bank rate update", "Inflation and bond markets adjust."))
        assertEquals("Technology", TextPreprocessor.inferCategory("Router cybersecurity patch", "Software encryption firmware update."))
    }
}
