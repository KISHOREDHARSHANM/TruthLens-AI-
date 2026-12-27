package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AnalysisRecord
import com.example.ml.DatasetSummary
import com.example.ml.ModelEvaluation
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatShortDate

@Composable
fun ReportsScreen(
    records: List<AnalysisRecord>,
    evaluations: List<ModelEvaluation>,
    datasetSummary: DatasetSummary?,
    onShareCsv: (List<AnalysisRecord>) -> Unit,
    onSaveCsvFile: (List<AnalysisRecord>) -> Unit,
    onCopyCsv: (List<AnalysisRecord>) -> Unit,
    onOpenRecord: (AnalysisRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reports_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Reports & Export",
                subtitle = "Generate RFC-4180 CSV reports from your persistent SQLite records"
            )
        }

        // Export Actions Card
        item {
            EditorialCard {
                Text(
                    text = "Full Screening History Report",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${records.size} record(s) ready for export. CSV cells are safely escaped against spreadsheet formula injection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { onSaveCsvFile(records) },
                    enabled = records.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reports_save_csv_button")
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save CSV File")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onShareCsv(records) },
                        enabled = records.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reports_share_csv_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share CSV")
                    }
                    OutlinedButton(
                        onClick = { onCopyCsv(records) },
                        enabled = records.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reports_copy_csv_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy CSV")
                    }
                }
            }
        }

        // Model Benchmark Card
        if (datasetSummary != null && evaluations.isNotEmpty()) {
            item {
                EditorialCard {
                    Text(
                        text = "Model Evaluation Summary",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Corpus: ${datasetSummary.totalSamples} labeled news samples • Test split: ${datasetSummary.testSamples} unseen records",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    evaluations.forEach { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(ev.modelType.shortName, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "Acc ${Math.round(ev.accuracy * 100)}% • P ${Math.round(ev.precision * 100)}% • R ${Math.round(ev.recall * 100)}% • F1 ${Math.round(ev.f1Score * 100)}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Report Preview Rows
        item {
            SectionHeader(
                title = "Report Row Preview",
                subtitle = if (records.isEmpty()) "No rows available" else "Tap any row to open the detailed report"
            )
        }

        if (records.isEmpty()) {
            item {
                EditorialCard {
                    Text(
                        text = "Run at least one article or URL analysis in News Analyzer to populate downloadable reports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(records.take(15), key = { it.id }) { record ->
                EditorialCard(onClick = { onOpenRecord(record) }, padding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.headline,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatShortDate(record.analyzedAt)} • ${record.category} • ${record.modelEnum().shortName} • ${Math.round(record.modelConfidence * 100)}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ClassificationBadge(record.classificationEnum(), compact = true)
                    }
                }
            }
        }

        item {
            DisclaimerBanner(
                title = "Export Privacy",
                message = "Exports remain completely on your device until you explicitly choose an app via the Android share sheet or file picker."
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
