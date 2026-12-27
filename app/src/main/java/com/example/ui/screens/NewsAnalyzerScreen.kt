package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ml.MlModelType
import com.example.ml.NewsMlEngine
import com.example.ui.AnalyzerFormState
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.truthColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsAnalyzerScreen(
    state: AnalyzerFormState,
    onHeadlineChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onModeChange: (Boolean) -> Unit,
    onModelSelect: (MlModelType) -> Unit,
    onLoadSample: (com.example.ml.SampleArticle) -> Unit,
    onClear: () -> Unit,
    onAnalyze: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sampleIndex by remember { mutableStateOf(0) }
    val charCount = state.headline.length + state.bodyText.length
    val wordCount = remember(state.headline, state.bodyText) {
        "${state.headline} ${state.bodyText}".trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("news_analyzer_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "News Analyzer",
                subtitle = "Screen headlines, pasted article text, or public URLs with real TF-IDF ML classifiers"
            )
        }

        // Input mode switcher
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !state.useUrlMode,
                    onClick = { onModeChange(false) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("analyzer_mode_text")
                ) {
                    Text("Paste Text")
                }
                SegmentedButton(
                    selected = state.useUrlMode,
                    onClick = { onModeChange(true) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("analyzer_mode_url")
                ) {
                    Text("Article URL")
                }
            }
        }

        // Input Form Card
        item {
            EditorialCard {
                if (!state.useUrlMode) {
                    OutlinedTextField(
                        value = state.headline,
                        onValueChange = onHeadlineChange,
                        label = { Text("Article Headline") },
                        placeholder = { Text("Enter the news headline...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("headline_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = state.bodyText,
                        onValueChange = onBodyChange,
                        label = { Text("Article Body Text") },
                        placeholder = { Text("Paste the full article paragraphs or claim text here...") },
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("article_body_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$wordCount words • $charCount characters",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Min 20 chars",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (charCount >= 20) MaterialTheme.truthColors.reliable else MaterialTheme.truthColors.textTertiary
                        )
                    }
                } else {
                    Text(
                        text = "Public Article URL",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Fetched safely via HTTPS/HTTP with private-IP blocking, strict timeouts, and HTML metadata parsing. If a page blocks bots or requires JavaScript, no analysis will be fabricated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = state.urlInput,
                        onValueChange = onUrlChange,
                        label = { Text("https://example.com/news/article") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("analyzer_url_input")
                    )
                }

                // Inline Validation / Extraction Error
                val errorText = state.validationError ?: state.extractionError
                if (!errorText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("analyzer_error_text")
                        )
                    }
                }
            }
        }

        // Model Selector
        item {
            EditorialCard {
                Text(
                    text = "Select Classification Model",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MlModelType.entries.forEach { model ->
                        FilterChip(
                            selected = state.selectedModel == model,
                            onClick = { onModelSelect(model) },
                            label = { Text(model.shortName) },
                            modifier = Modifier.testTag("model_chip_${model.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.selectedModel.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Action Buttons (Analyze / Sample / Clear)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAnalyze,
                    enabled = !state.isAnalyzing,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("analyze_submit_button")
                ) {
                    if (state.isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(if (state.useUrlMode) "Fetching & Analyzing..." else "Running NLP Pipeline...")
                    } else {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.useUrlMode) "Fetch & Analyze URL" else "Analyze Article",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val samples = NewsMlEngine.sampleArticles
                            onLoadSample(samples[sampleIndex % samples.size])
                            sampleIndex++
                        },
                        enabled = !state.isAnalyzing,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sample_article_button")
                    ) {
                        Text("Load Sample (${(sampleIndex % 3) + 1}/3)")
                    }
                    OutlinedButton(
                        onClick = onClear,
                        enabled = !state.isAnalyzing,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clear_analyzer_button")
                    ) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear")
                    }
                }
            }
        }

        // Honest Methodology Disclaimer
        item {
            DisclaimerBanner(
                title = "Statistical Screening — Not Fact-Checking Proof",
                message = "High model confidence reflects how strongly phrasing matches training patterns, not factual certainty. Always verify claims independently against primary documents and reputable outlets."
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
