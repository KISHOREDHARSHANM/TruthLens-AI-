package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AnalysisRecord
import com.example.ml.DatasetSummary
import com.example.ml.ModelEvaluation
import com.example.ui.AnalyticsSnapshot
import com.example.ui.AppDestination
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.DailyTrendBarChart
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EditorialCard
import com.example.ui.components.HorizontalBarDistribution
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.truthColors

@Composable
fun DashboardScreen(
    records: List<AnalysisRecord>,
    analytics: AnalyticsSnapshot,
    evaluations: List<ModelEvaluation>,
    datasetSummary: DatasetSummary?,
    showFirstTimeGuide: Boolean,
    isCloudAiEnabled: Boolean,
    onDismissGuide: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onOpenRecord: (AnalysisRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.truthColors
    val bestModel = evaluations.maxByOrNull { it.f1Score }
    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_truthlens_hero) else null
    val previewEmpty = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_analysis) else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp)),
                color = DeepNavy
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_truthlens_hero,
                        contentDescription = "TruthLens editorial screening visual",
                        placeholder = previewHero,
                        error = previewHero,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(188.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(188.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        DeepNavy.copy(alpha = 0.94f),
                                        DeepNavy.copy(alpha = 0.74f),
                                        DeepNavy.copy(alpha = 0.28f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(TealPrimary.copy(alpha = 0.22f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = Color(0xFF5EEAD4),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "On-Device NLP • 3 ML Models",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCCFBF1)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "See Beyond Headlines.\nDiscover the Truth.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Screen articles with TF-IDF classifiers, linguistic risk cues, and safe URL verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onNavigate(AppDestination.ANALYZER) },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("hero_analyze_button")
                            ) {
                                Text("Analyze Article", style = MaterialTheme.typography.labelLarge)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = { onNavigate(AppDestination.URL_VERIFY) },
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.testTag("hero_verify_url_button")
                            ) {
                                Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Verify URL")
                            }
                        }
                    }
                }
            }
        }

        // First-time User Guidance Banner
        if (showFirstTimeGuide) {
            item {
                EditorialCard(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quick Start Guide",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "1. Paste an article or fetch a public URL in News Analyzer.\n" +
                                    "2. Compare Naive Bayes, Logistic Regression & Linear SVM scores.\n" +
                                    "3. Cross-check claims independently in Source Explorer & export CSV reports.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onDismissGuide,
                            modifier = Modifier.testTag("dismiss_guide_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Dismiss quick start guide",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // KPI Grid (100% real database & held-out evaluation values)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricCard(
                        label = "Articles Analyzed",
                        value = analytics.totalAnalyzed.toString(),
                        caption = "Stored in SQLite",
                        icon = Icons.Outlined.Article,
                        accentColor = MaterialTheme.colorScheme.primary,
                        accentContainer = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Needs Verification",
                        value = analytics.verifyCount.toString(),
                        caption = "In uncertainty band",
                        icon = Icons.Outlined.HelpOutline,
                        accentColor = c.verify,
                        accentContainer = c.verifyContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricCard(
                        label = "Flagged Misleading",
                        value = analytics.misleadingCount.toString(),
                        caption = "Risk-pattern matches",
                        icon = Icons.Outlined.WarningAmber,
                        accentColor = c.misleading,
                        accentContainer = c.misleadingContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Top Model F1",
                        value = if (bestModel != null) "${Math.round(bestModel.f1Score * 1000) / 10.0}%" else "—",
                        caption = bestModel?.modelType?.shortName ?: "Training...",
                        icon = Icons.Outlined.Memory,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        accentContainer = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Evaluation Context Card
        if (datasetSummary != null && bestModel != null) {
            item {
                EditorialCard {
                    SectionHeader(
                        title = "Active ML Engine",
                        subtitle = "Held-out 80/20 test split (${datasetSummary.testSamples} test / ${datasetSummary.trainSamples} train)",
                        action = {
                            TextButton(onClick = { onNavigate(AppDestination.ANALYTICS) }) {
                                Text("Metrics")
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        evaluations.forEach { ev ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = ev.modelType.shortName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${Math.round(ev.accuracy * 1000) / 10.0}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "F1 ${Math.round(ev.f1Score * 100)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Analysis Trends (Real 7-day SQLite bucket counts)
        item {
            EditorialCard {
                SectionHeader(
                    title = "7-Day Analysis Activity",
                    subtitle = "Actual SQLite submissions per day",
                    action = {
                        Icon(
                            imageVector = Icons.Outlined.Analytics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                DailyTrendBarChart(buckets = analytics.dailyTrends)
            }
        }

        // Category Distribution
        item {
            EditorialCard {
                SectionHeader(
                    title = "News Category Distribution",
                    subtitle = "Inferred from analyzed articles in your history"
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (analytics.categoryDistribution.isEmpty()) {
                    Text(
                        text = "No analyzed articles yet. Category breakdown populates automatically once you run your first screening.",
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

        // Recent Activity
        item {
            SectionHeader(
                title = "Recent Analysis Activity",
                subtitle = if (records.isEmpty()) "No history records yet" else "Latest ${minOf(5, records.size)} of ${records.size} records",
                action = if (records.isNotEmpty()) {
                    {
                        TextButton(onClick = { onNavigate(AppDestination.HISTORY) }) {
                            Text("View All")
                        }
                    }
                } else null
            )
        }

        if (records.isEmpty()) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_analysis,
                            contentDescription = "No analyzed articles yet",
                            placeholder = previewEmpty,
                            error = previewEmpty,
                            modifier = Modifier
                                .width(180.dp)
                                .height(135.dp),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Start your first news screening",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "All dashboard metrics update strictly from real SQLite records — zero fabricated stats.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onNavigate(AppDestination.ANALYZER) },
                            modifier = Modifier.testTag("empty_start_analyze_button")
                        ) {
                            Text("Open News Analyzer")
                        }
                    }
                }
            }
        } else {
            items(records.take(5), key = { it.id }) { record ->
                EditorialCard(
                    onClick = { onOpenRecord(record) },
                    padding = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClassificationBadge(record.classificationEnum(), compact = true)
                        Text(
                            text = "${Math.round(record.modelConfidence * 100)}% conf • ${record.modelEnum().shortName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = record.headline,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${record.category} • ${formatTimestamp(record.analyzedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.truthColors.textTertiary
                    )
                }
            }
        }

        // Cloud AI / Tool Disclaimer
        item {
            DisclaimerBanner(
                title = if (isCloudAiEnabled) "Screening Disclaimer" else "Local Mode • Screening Disclaimer",
                message = if (isCloudAiEnabled) {
                    "TruthLens AI is a misinformation-screening assistant, not an authoritative fact-checker. Confirm claims with primary sources."
                } else {
                    "All NLP models, URL extraction, and SQLite records run locally without Firebase. Cloud AI deep explanations require enabling Firebase AI Logic. Verify facts independently."
                }
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
