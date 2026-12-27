package com.example.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AnalysisRepository(private val dao: AnalysisDao) {
    val allRecords: Flow<List<AnalysisRecord>> = dao.observeAll()

    suspend fun save(record: AnalysisRecord): Long = dao.insert(record)

    suspend fun getById(id: Long): AnalysisRecord? = dao.getById(id)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun deleteAll() = dao.deleteAll()

    /**
     * Generates a standards-compliant RFC-4180 CSV report from actual database records,
     * neutralizing potential spreadsheet formula injection prefixes (=, +, -, @).
     */
    fun generateCsv(records: List<AnalysisRecord>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val header = listOf(
            "ID",
            "Analyzed At",
            "Headline",
            "Classification",
            "Model Confidence (%)",
            "Misleading Score (%)",
            "Selected Model",
            "Category",
            "Input Type",
            "Source URL",
            "Publisher",
            "Author",
            "Published Date",
            "Verification Status",
            "Explanation"
        ).joinToString(",") { csvCell(it) }

        val rows = records.joinToString("\n") { r ->
            listOf(
                r.id.toString(),
                dateFormat.format(Date(r.analyzedAt)),
                r.headline,
                r.classification,
                String.format(Locale.US, "%.1f", r.modelConfidence * 100.0),
                String.format(Locale.US, "%.1f", r.misleadingProbability * 100.0),
                r.modelEnum().displayName,
                r.category,
                r.inputType,
                r.sourceUrl.orEmpty(),
                r.publisherName.orEmpty(),
                r.author.orEmpty(),
                r.publishedDate.orEmpty(),
                r.verificationStatus,
                r.explanation
            ).joinToString(",") { csvCell(it) }
        }
        return if (rows.isEmpty()) "$header\n" else "$header\n$rows\n"
    }

    suspend fun writeCsvToCache(context: Context, records: List<AnalysisRecord>): File =
        withContext(Dispatchers.IO) {
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(reportsDir, "truthlens_report_$stamp.csv").canonicalFile
            // Verify path stays strictly inside reportsDir
            val baseCanonical = reportsDir.canonicalPath + File.separator
            require(outFile.path.startsWith(baseCanonical)) { "Invalid export path." }
            outFile.writeText(generateCsv(records), Charsets.UTF_8)
            outFile
        }

    private fun csvCell(raw: String): String {
        val sanitized = raw.replace("\r", " ").replace("\n", " ").trim()
        val formulaSafe = if (
            sanitized.isNotEmpty() &&
            (sanitized[0] == '=' || sanitized[0] == '+' || sanitized[0] == '-' || sanitized[0] == '@')
        ) {
            "'$sanitized"
        } else {
            sanitized
        }
        val escaped = formulaSafe.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
