package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AnalysisRecord
import com.example.ml.IndicatorSeverity
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.ConfidenceRingGauge
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EditorialCard
import com.example.ui.components.classificationStyle
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.truthColors
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalysisResultScreen(
    record: AnalysisRecord,
    onBack: () -> Unit,
    onExportSingleCsv: (AnalysisRecord) -> Unit,
    onShareSummary: (AnalysisRecord) -> Unit,
    onDelete: (Long) -> Unit,
    onOpenUrlExternal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val c = MaterialTheme.truthColors
    val classification = record.classificationEnum()
    val (accent, accentBg, _) = classificationStyle(classification)

    val indicators = remember(record.id, record.indicatorsJson) { record.parseIndicators() }
    val terms = remember(record.id, record.importantTermsJson) { record.parseImportantTerms() }
    val allPreds = remember(record.id, record.allModelPredictionsJson) { record.parseAllModelPredictions() }
    val links = remember(record.id, record.referenceLinksJson) { record.parseReferenceLinks() }
    val maxContrib = remember(terms) { terms.maxOfOrNull { abs(it.contribution) }?.coerceAtLeast(1e-6) ?: 1.0 }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analysis_result_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack, modifier = Modifier.testTag("result_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back")
                }
                Row {
                    TextButton(onClick = { onShareSummary(record) }) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share")
                    }
                    TextButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Primary Verdict Card
        item {
            EditorialCard {
                ClassificationBadge(classification)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = record.headline,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${formatTimestamp(record.analyzedAt)} • ${record.category} • ${record.modelEnum().displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    ConfidenceRingGauge(
                        confidence = record.modelConfidence,
                        color = accent,
                        trackColor = accentBg,
                        size = 108.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Model Score Breakdown",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Misleading pattern probability: ${Math.round(record.misleadingProbability * 100)}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Note: Model confidence measures statistical alignment with training phrasing — not factual certainty.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textTertiary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { onExportSingleCsv(record) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export Report as CSV")
                }
            }
        }

        // Cross-Model Consensus Comparison
        if (allPreds.isNotEmpty()) {
            item {
                EditorialCard {
                    Text(
                        text = "Cross-Model Comparison",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    allPreds.forEachIndexed { idx, pred ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pred.modelType.displayName + if (pred.modelType == record.modelEnum()) " (Selected)" else "",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Misleading score: ${Math.round(pred.misleadingProbability * 100)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ClassificationBadge(pred.classification, compact = true)
                        }
                        if (idx < allPreds.lastIndex) {
                            HorizontalDivider(color = c.border)
                        }
                    }
                }
            }
        }

        // Explanation Card
        item {
            EditorialCard {
                Text(
                    text = "Explanation of Result",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = record.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Optional Cloud AI Notice (Placeholder when Firebase declined)
        if (!record.aiDeepAnalysis.isNullOrBlank()) {
            item {
                EditorialCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = c.verify,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (record.aiIsPlaceholder) "Cloud AI Explanation (Placeholder)" else "Cloud AI Deep Analysis",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = record.aiDeepAnalysis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Suspicious Language Indicators
        item {
            EditorialCard {
                Text(
                    text = "Linguistic Indicators (${indicators.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (indicators.isEmpty()) {
                    Text(
                        text = "No prominent sensationalism or attribution triggers detected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        indicators.forEach { ind ->
                            val (fg, bg) = when (ind.severity) {
                                IndicatorSeverity.HIGH -> c.misleading to c.misleadingContainer
                                IndicatorSeverity.MEDIUM -> c.verify to c.verifyContainer
                                IndicatorSeverity.POSITIVE -> c.reliable to c.reliableContainer
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg.copy(alpha = 0.4f))
                                    .border(1.dp, fg.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ind.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = fg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = ind.severity.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = fg
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = ind.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (ind.matchedExamples.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ind.matchedExamples.forEach { ex ->
                                            Text(
                                                text = ex,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Important TF-IDF Text Patterns
        if (terms.isNotEmpty()) {
            item {
                EditorialCard {
                    Text(
                        text = "Important TF-IDF Text Patterns",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Red pushes toward Potentially Misleading; green pushes toward Potentially Reliable.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        terms.forEach { term ->
                            val frac = (abs(term.contribution) / maxContrib).toFloat().coerceIn(0.06f, 1f)
                            val barColor = if (term.favorsMisleading) c.misleading else c.reliable
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = term.term,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(120.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(barColor)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (term.favorsMisleading) "+risk" else "-risk",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = barColor,
                                    modifier = Modifier.width(36.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Source Metadata (when retrieved from URL)
        if (!record.sourceUrl.isNullOrBlank()) {
            item {
                EditorialCard {
                    Text(
                        text = "Retrieved Source Metadata",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Publisher: ${record.publisherName ?: "Not available"}", style = MaterialTheme.typography.bodySmall)
                    Text("Author: ${record.author ?: "Not available"}", style = MaterialTheme.typography.bodySmall)
                    Text("Published: ${record.publishedDate ?: "Not available"}", style = MaterialTheme.typography.bodySmall)
                    Text("Status: ${record.verificationStatus}", style = MaterialTheme.typography.labelSmall, color = c.verify)
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = { onOpenUrlExternal(record.sourceUrl) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Source URL")
                    }
                    if (links.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Outbound Links (${links.size}): ${links.take(3).joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Limitations Card
        item {
            DisclaimerBanner(
                title = "Classification Limitations & Independent Verification",
                message = record.limitations
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this report?") },
            text = { Text("This permanently removes the analysis record from SQLite.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(record.id)
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}
