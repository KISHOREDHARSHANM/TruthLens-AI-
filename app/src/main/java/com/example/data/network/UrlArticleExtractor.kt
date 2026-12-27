package com.example.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class ExtractedArticle(
    val sourceUrl: String,
    val finalUrl: String,
    val headline: String,
    val publisherName: String?,
    val author: String?,
    val publishedDate: String?,
    val bodyText: String,
    val referenceLinks: List<String>,
    val wordCount: Int
)

sealed interface UrlExtractionResult {
    data class Success(val article: ExtractedArticle) : UrlExtractionResult
    data class Failure(val reason: String, val detail: String) : UrlExtractionResult
}

/**
 * Hardened URL content extractor using OkHttp with strict SSRF protection,
 * redirect-hop validation, content-type checks, timeouts, and response byte caps.
 */
class UrlArticleExtractor {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun extract(rawUrl: String): UrlExtractionResult = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return@withContext UrlExtractionResult.Failure(
                reason = "Empty URL",
                detail = "Please enter a publicly accessible http:// or https:// article URL."
            )
        }

        val initialUrl = validateAndParseUrl(trimmed)
            ?: return@withContext UrlExtractionResult.Failure(
                reason = "Invalid URL format",
                detail = "Only valid public http:// or https:// URLs without embedded credentials are permitted."
            )

        var currentUrl = initialUrl
        var redirects = 0

        try {
            while (redirects <= MAX_REDIRECTS) {
                val safetyError = verifyPublicHost(currentUrl.host)
                if (safetyError != null) {
                    return@withContext UrlExtractionResult.Failure(
                        reason = "Blocked unsafe address",
                        detail = safetyError
                    )
                }

                val request = Request.Builder()
                    .url(currentUrl)
                    .header("User-Agent", "TruthLensAI/1.0 (+NewsScreeningReader)")
                    .header("Accept", "text/html,application/xhtml+xml,text/plain;q=0.9")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.code in listOf(301, 302, 303, 307, 308)) {
                        val location = response.header("Location")
                            ?: return@withContext UrlExtractionResult.Failure(
                                reason = "Invalid redirect",
                                detail = "The server returned a redirect without a destination URL."
                            )
                        val nextUrl = currentUrl.resolve(location)
                            ?: return@withContext UrlExtractionResult.Failure(
                                reason = "Unsafe redirect target",
                                detail = "The redirect destination could not be validated."
                            )
                        if (nextUrl.scheme !in ALLOWED_SCHEMES ||
                            nextUrl.username.isNotEmpty() ||
                            nextUrl.password.isNotEmpty()
                        ) {
                            return@withContext UrlExtractionResult.Failure(
                                reason = "Blocked redirect scheme",
                                detail = "Redirect to non-HTTP(S) or credentialed URL was blocked."
                            )
                        }
                        currentUrl = nextUrl
                        redirects++
                        return@use
                    }

                    if (!response.isSuccessful) {
                        return@withContext UrlExtractionResult.Failure(
                            reason = "HTTP ${response.code}",
                            detail = when (response.code) {
                                401, 403 -> "The site denied automated access (HTTP ${response.code}). Paste the article text manually instead."
                                404 -> "Article page was not found (HTTP 404). Verify the URL and try again."
                                429 -> "The publisher rate-limited requests (HTTP 429). Please retry later."
                                in 500..599 -> "The publisher server reported an error (HTTP ${response.code})."
                                else -> "Unable to retrieve article content (HTTP ${response.code})."
                            }
                        )
                    }

                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    if (contentType.isNotEmpty() &&
                        !contentType.contains("text/html") &&
                        !contentType.contains("text/plain") &&
                        !contentType.contains("application/xhtml")
                    ) {
                        return@withContext UrlExtractionResult.Failure(
                            reason = "Unsupported content type",
                            detail = "Expected HTML or plain text article, but received '$contentType'."
                        )
                    }

                    val body = response.body
                        ?: return@withContext UrlExtractionResult.Failure(
                            reason = "Empty response",
                            detail = "The server returned no readable content."
                        )

                    val html = readCappedUtf8(body.byteStream(), MAX_BODY_BYTES)
                    if (html.isBlank()) {
                        return@withContext UrlExtractionResult.Failure(
                            reason = "Empty page content",
                            detail = "The retrieved page did not contain readable text."
                        )
                    }

                    val parsed = if (contentType.contains("text/plain")) {
                        parsePlainText(trimmed, currentUrl, html)
                    } else {
                        parseHtml(trimmed, currentUrl, html)
                    }

                    if (parsed.wordCount < 12) {
                        return@withContext UrlExtractionResult.Failure(
                            reason = "Insufficient article text",
                            detail = "The page may require JavaScript or a subscription/paywall. Copy and paste the article text into News Analyzer instead."
                        )
                    }

                    return@withContext UrlExtractionResult.Success(parsed)
                }
            }

            UrlExtractionResult.Failure(
                reason = "Too many redirects",
                detail = "The URL redirected more than $MAX_REDIRECTS times and was stopped."
            )
        } catch (_: SocketTimeoutException) {
            UrlExtractionResult.Failure(
                reason = "Request timed out",
                detail = "The publisher server took too long to respond. Try again or paste the article text directly."
            )
        } catch (_: UnknownHostException) {
            UrlExtractionResult.Failure(
                reason = "Domain not reachable",
                detail = "Could not resolve the domain name. Check the spelling or your network connection."
            )
        } catch (e: Exception) {
            UrlExtractionResult.Failure(
                reason = "Extraction failed",
                detail = e.localizedMessage ?: "Network error prevented retrieving the article."
            )
        }
    }

    internal fun validateAndParseUrl(raw: String): HttpUrl? {
        val candidate = raw.trim()
        if (candidate.length > 2048) return null
        val parsed = candidate.toHttpUrlOrNull() ?: return null
        if (parsed.scheme.lowercase() !in ALLOWED_SCHEMES) return null
        if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) return null
        if (parsed.host.isBlank()) return null
        return parsed
    }

    private fun verifyPublicHost(host: String): String? {
        val normalizedHost = host.lowercase().trimEnd('.')
        if (normalizedHost == "localhost" || normalizedHost.endsWith(".localhost") || normalizedHost.endsWith(".local")) {
            return "Local and loopback hostnames are blocked for security."
        }
        val addresses = try {
            InetAddress.getAllByName(normalizedHost)
        } catch (_: UnknownHostException) {
            return "Could not resolve host '$host'."
        }
        if (addresses.isEmpty()) return "Host '$host' did not resolve to any address."

        for (addr in addresses) {
            if (isBlockedAddress(addr)) {
                return "Private, loopback, link-local, or reserved network addresses are blocked."
            }
        }
        return null
    }

    internal fun isBlockedAddress(addr: InetAddress): Boolean {
        if (addr.isLoopbackAddress ||
            addr.isAnyLocalAddress ||
            addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress ||
            addr.isMulticastAddress
        ) {
            return true
        }
        if (addr is Inet4Address) {
            val b = addr.address.map { it.toInt() and 0xFF }
            // 0.0.0.0/8, 10/8, 100.64/10 (CGNAT), 127/8, 169.254/16, 172.16/12, 192.168/16
            if (b[0] == 0) return true
            if (b[0] == 10) return true
            if (b[0] == 100 && b[1] in 64..127) return true
            if (b[0] == 127) return true
            if (b[0] == 169 && b[1] == 254) return true
            if (b[0] == 172 && b[1] in 16..31) return true
            if (b[0] == 192 && b[1] == 168) return true
            if (b[0] >= 224) return true
        } else if (addr is Inet6Address) {
            val bytes = addr.address
            val first = bytes[0].toInt() and 0xFF
            // Unique local IPv6 fc00::/7
            if ((first and 0xFE) == 0xFC) return true
            // Embedded IPv4-mapped ::ffff:0:0/96
            val isV4Mapped = (0..9).all { bytes[it].toInt() == 0 } &&
                (bytes[10].toInt() and 0xFF) == 0xFF &&
                (bytes[11].toInt() and 0xFF) == 0xFF
            if (isV4Mapped) {
                val ipv4 = InetAddress.getByAddress(bytes.copyOfRange(12, 16))
                return isBlockedAddress(ipv4)
            }
        }
        return false
    }

    private fun readCappedUtf8(stream: java.io.InputStream, maxBytes: Int): String {
        val buffer = ByteArray(8192)
        val output = ByteArrayOutputStream()
        var total = 0
        while (total < maxBytes) {
            val read = stream.read(buffer, 0, minOf(buffer.size, maxBytes - total))
            if (read == -1) break
            output.write(buffer, 0, read)
            total += read
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private fun parsePlainText(sourceUrl: String, finalUrl: HttpUrl, raw: String): ExtractedArticle {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        val headline = cleaned.take(100).substringBefore(". ")
        val wordCount = cleaned.split(Regex("\\s+")).count { it.isNotBlank() }
        return ExtractedArticle(
            sourceUrl = sourceUrl,
            finalUrl = finalUrl.toString(),
            headline = headline.ifBlank { finalUrl.host },
            publisherName = finalUrl.host.removePrefix("www."),
            author = null,
            publishedDate = null,
            bodyText = cleaned.take(MAX_EXTRACTED_CHARS),
            referenceLinks = emptyList(),
            wordCount = wordCount
        )
    }

    private fun parseHtml(sourceUrl: String, finalUrl: HttpUrl, html: String): ExtractedArticle {
        // Strip script/style/noscript/svg blocks first to avoid extracting code/CSS
        val cleanedHtml = html
            .replace(Regex("""<(script|style|noscript|svg|nav|footer|header)[^>]*>[\s\S]*?</\1>""", RegexOption.IGNORE_CASE), " ")

        val jsonLdMeta = extractJsonLdMetadata(html)

        val ogTitle = extractMetaContent(html, "og:title")
        val titleTag = Regex("""<title[^>]*>([\s\S]*?)</title>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
        val h1Tag = Regex("""<h1[^>]*>([\s\S]*?)</h1>""", RegexOption.IGNORE_CASE)
            .find(cleanedHtml)?.groupValues?.getOrNull(1)
        val headline = listOfNotNull(
            jsonLdMeta.headline,
            ogTitle,
            h1Tag?.let { stripTags(it) },
            titleTag?.let { stripTags(it) }
        ).firstOrNull { it.isNotBlank() }?.let { decodeHtmlEntities(it).trim() }
            ?: finalUrl.host.removePrefix("www.")

        val publisher = listOfNotNull(
            jsonLdMeta.publisher,
            extractMetaContent(html, "og:site_name"),
            finalUrl.host.removePrefix("www.")
        ).firstOrNull { it.isNotBlank() }?.let { decodeHtmlEntities(it).trim() }

        val author = listOfNotNull(
            jsonLdMeta.author,
            extractMetaContent(html, "author"),
            extractMetaContent(html, "article:author"),
            extractMetaContent(html, "parsely-author")
        ).firstOrNull { it.isNotBlank() && !it.startsWith("http", ignoreCase = true) }
            ?.let { decodeHtmlEntities(it).trim() }

        val publishedDate = listOfNotNull(
            jsonLdMeta.datePublished,
            extractMetaContent(html, "article:published_time"),
            extractMetaContent(html, "pubdate"),
            extractMetaContent(html, "datePublished"),
            Regex("""<time[^>]*datetime=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)
        ).firstOrNull { it.isNotBlank() }?.take(25)?.trim()

        val articleBlock = Regex("""<article[^>]*>([\s\S]*?)</article>""", RegexOption.IGNORE_CASE)
            .find(cleanedHtml)?.groupValues?.getOrNull(1) ?: cleanedHtml

        val paragraphRegex = Regex("""<p[^>]*>([\s\S]*?)</p>""", RegexOption.IGNORE_CASE)
        val paragraphs = paragraphRegex.findAll(articleBlock)
            .map { decodeHtmlEntities(stripTags(it.groupValues[1])).replace(Regex("\\s+"), " ").trim() }
            .filter { it.length >= 35 }
            .toList()

        val bodyText = if (paragraphs.isNotEmpty()) {
            paragraphs.joinToString("\n\n").take(MAX_EXTRACTED_CHARS)
        } else {
            val metaDesc = extractMetaContent(html, "description")
                ?: extractMetaContent(html, "og:description")
            listOfNotNull(metaDesc, decodeHtmlEntities(stripTags(articleBlock)).replace(Regex("\\s+"), " ").trim())
                .joinToString("\n\n")
                .take(MAX_EXTRACTED_CHARS)
        }

        val referenceLinks = Regex("""href=["'](https?://[^"'#\s]+)["']""", RegexOption.IGNORE_CASE)
            .findAll(articleBlock)
            .map { it.groupValues[1] }
            .filter { link ->
                val parsed = link.toHttpUrlOrNull()
                parsed != null &&
                    parsed.host != finalUrl.host &&
                    !link.contains("facebook.com/sharer") &&
                    !link.contains("twitter.com/intent") &&
                    !link.contains("linkedin.com/share")
            }
            .distinct()
            .take(8)
            .toList()

        val wordCount = bodyText.split(Regex("\\s+")).count { it.isNotBlank() }
        return ExtractedArticle(
            sourceUrl = sourceUrl,
            finalUrl = finalUrl.toString(),
            headline = headline.take(220),
            publisherName = publisher?.take(120),
            author = author?.take(120),
            publishedDate = publishedDate,
            bodyText = bodyText,
            referenceLinks = referenceLinks,
            wordCount = wordCount
        )
    }

    private data class JsonLdMeta(
        val headline: String? = null,
        val author: String? = null,
        val publisher: String? = null,
        val datePublished: String? = null
    )

    private fun extractJsonLdMetadata(html: String): JsonLdMeta {
        val ldRegex = Regex(
            """<script[^>]*type=["']application/ld\+json["'][^>]*>([\s\S]*?)</script>""",
            RegexOption.IGNORE_CASE
        )
        for (match in ldRegex.findAll(html)) {
            runCatching {
                val raw = match.groupValues[1].trim()
                val obj = if (raw.startsWith("{")) JSONObject(raw) else return@runCatching null
                val headline = obj.optString("headline").takeIf { it.isNotBlank() }
                val date = obj.optString("datePublished").takeIf { it.isNotBlank() }
                val pub = obj.optJSONObject("publisher")?.optString("name")?.takeIf { it.isNotBlank() }
                val auth = when (val a = obj.opt("author")) {
                    is JSONObject -> a.optString("name").takeIf { it.isNotBlank() }
                    is String -> a.takeIf { it.isNotBlank() }
                    else -> null
                }
                if (headline != null || pub != null || auth != null || date != null) {
                    return JsonLdMeta(headline, auth, pub, date)
                }
            }
        }
        return JsonLdMeta()
    }

    private fun extractMetaContent(html: String, key: String): String? {
        val escaped = Regex.escape(key)
        val p1 = Regex(
            """<meta[^>]+(?:property|name)=["']$escaped["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        val p2 = Regex(
            """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']$escaped["']""",
            RegexOption.IGNORE_CASE
        )
        return p1.find(html)?.groupValues?.getOrNull(1)
            ?: p2.find(html)?.groupValues?.getOrNull(1)
    }

    private fun stripTags(input: String): String =
        input.replace(Regex("""<[^>]+>"""), " ")

    private fun decodeHtmlEntities(input: String): String = input
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")
        .replace("&#x27;", "'")
        .replace("&#8217;", "'")
        .replace("&#8216;", "'")
        .replace("&#8220;", "\"")
        .replace("&#8221;", "\"")
        .replace("&#8211;", "-")
        .replace("&#8212;", "—")

    companion object {
        private val ALLOWED_SCHEMES = setOf("http", "https")
        private const val MAX_REDIRECTS = 5
        private const val MAX_BODY_BYTES = 1_500_000
        private const val MAX_EXTRACTED_CHARS = 12_000
    }
}
