package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ml.DatasetSummary
import com.example.ml.MlModelType
import com.example.ml.ModelEvaluation
import com.example.ui.AnalyticsSnapshot
import com.example.ui.components.ClassificationDonutChart
import com.example.ui.components.ConfusionMatrixGrid
import com.example.ui.components.DailyTrendBarChart
import com.example.ui.components.DonutSlice
import com.example.ui.components.EditorialCard
import com.example.ui.components.HorizontalBarDistribution
import com.example.ui.components.ModelComparisonBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.truthColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    analytics: AnalyticsSnapshot,
    evaluations: List<ModelEvaluation>,
    datasetSummary: DatasetSummary?,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.truthColors
    var selectedMatrixModel by remember { mutableStateOf(MlModelType.LOGISTIC_REGRESSION) }
    val activeEval = evaluations.firstOrNull { it.modelType == selectedMatrixModel } ?: evaluations.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analytics_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Analytics & Model Evaluation",
                subtitle = "100% real SQLite record stats and held-out stratified test-split metrics"
            )
        }

        // Classification Distribution Donut
        item {
            EditorialCard {
                Text(
                    text = "Classification Distribution",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                ClassificationDonutChart(
                    total = analytics.totalAnalyzed,
                    slices = listOf(
                        DonutSlice("Reliable", analytics.reliableCount, c.reliable),
                        DonutSlice("Needs Verification", analytics.verifyCount, c.verify),
                        DonutSlice("Misleading", analytics.misleadingCount, c.misleading)
                    )
                )
            }
        }

        // Daily Analysis Trends
        item {
            EditorialCard {
                Text(
                    text = "Daily Analysis Trends (Last 7 Days)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                DailyTrendBarChart(buckets = analytics.dailyTrends)
            }
        }

        // Category Distribution
        item {
            EditorialCard {
                Text(
                    text = "Category Distribution",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (analytics.categoryDistribution.isEmpty()) {
                    Text(
                        text = "Analyze articles to populate category analytics from your local database.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    HorizontalBarDistribution(
                        items = analytics.categoryDistribution,
                        barColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Model Performance Comparison
        item {
            EditorialCard {
                SectionHeader(
                    title = "Model Performance Comparison",
                    subtitle = datasetSummary?.let {
                        "Evaluated on ${it.testSamples} unseen test articles (${it.vocabularySize} TF-IDF features)"
                    } ?: "Loading evaluation..."
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (evaluations.isEmpty()) {
                    Text(
                        text = "Models are training on the labeled corpus...",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    ModelComparisonBarChart(evaluations = evaluations)
                }
            }
        }

        // Interactive Confusion Matrix
        if (activeEval != null) {
            item {
                EditorialCard {
                    Text(
                        text = "Confusion Matrix (Held-Out Test Split)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MlModelType.entries.forEach { m ->
                            FilterChip(
                                selected = selectedMatrixModel == m,
                                onClick = { selectedMatrixModel = m },
                                label = { Text(m.shortName) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    ConfusionMatrixGrid(evaluation = activeEval)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Acc ${Math.round(activeEval.accuracy * 1000) / 10.0}%",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "Prec ${Math.round(activeEval.precision * 1000) / 10.0}%",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "Rec ${Math.round(activeEval.recall * 1000) / 10.0}%",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "F1 ${Math.round(activeEval.f1Score * 1000) / 10.0}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Dataset Summary
        if (datasetSummary != null) {
            item {
                EditorialCard {
                    Text(
                        text = "Dataset & Training Summary",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Total labeled samples: ${datasetSummary.totalSamples} (${datasetSummary.reliableCount} reliable / ${datasetSummary.misleadingCount} misleading)", style = MaterialTheme.typography.bodySmall)
                    Text("Train / Test split: ${datasetSummary.trainSamples} / ${datasetSummary.testSamples} (stratified 80/20, seed=42)", style = MaterialTheme.typography.bodySmall)
                    Text("TF-IDF vocabulary size: ${datasetSummary.vocabularySize} unigrams + bigrams", style = MaterialTheme.typography.bodySmall)
                    Text("Loaded from cache: ${if (datasetSummary.loadedFromCache) "Yes (no retraining)" else "Freshly trained in ${datasetSummary.trainingDurationMs}ms"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
