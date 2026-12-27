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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ml.MlModelType
import com.example.ui.UrlVerificationState
import com.example.ui.UrlVerificationStep
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.truthColors

@Composable
fun UrlVerificationScreen(
    state: UrlVerificationState,
    defaultModel: MlModelType,
    onUrlChange: (String) -> Unit,
    onVerifyUrl: () -> Unit,
    onClear: () -> Unit,
    onAnalyzeExtracted: () -> Unit,
    onOpenUrlExternal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.truthColors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("url_verification_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "URL Verification",
                subtitle = "Safely retrieve public article content, publisher metadata, and outbound references"
            )
        }

        item {
            EditorialCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Protected Fetch Pipeline",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Only public http:// and https:// URLs are allowed. Localhost, private network IPs, non-text responses, and excessive redirects are blocked automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.urlInput,
                    onValueChange = onUrlChange,
                    label = { Text("Article URL") },
                    placeholder = { Text("https://apnews.com/article/...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("url_verify_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onVerifyUrl,
                        enabled = state.step != UrlVerificationStep.VALIDATING && state.step != UrlVerificationStep.FETCHING,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("url_fetch_button")
                    ) {
                        if (state.step == UrlVerificationStep.VALIDATING || state.step == UrlVerificationStep.FETCHING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Fetching...")
                        } else {
                            Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Fetch & Inspect")
                        }
                    }
                    OutlinedButton(
                        onClick = onClear,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("url_clear_button")
                    ) {
                        Text("Clear")
                    }
                }
            }
        }

        // Extraction Status Card
        if (state.step != UrlVerificationStep.IDLE) {
            item {
                EditorialCard {
                    Text(
                        text = "Extraction Pipeline Status",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PipelineStepRow("Validate URL scheme & host safety", done = state.step != UrlVerificationStep.VALIDATING && state.step != UrlVerificationStep.FAILED, failed = state.step == UrlVerificationStep.FAILED && state.errorTitle?.contains("URL", true) == true)
                    PipelineStepRow("Block private/loopback network ranges", done = state.step == UrlVerificationStep.READY, failed = state.step == UrlVerificationStep.FAILED && state.errorTitle?.contains("address", true) == true)
                    PipelineStepRow("Extract headline, metadata & paragraphs", done = state.step == UrlVerificationStep.READY, failed = state.step == UrlVerificationStep.FAILED)
                }
            }
        }

        // Explicit Failure Banner (Never pretends a URL was analyzed)
        if (state.step == UrlVerificationStep.FAILED) {
            item {
                EditorialCard {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c.misleadingContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = c.misleading, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = state.errorTitle ?: "Unable to retrieve URL",
                                style = MaterialTheme.typography.titleSmall,
                                color = c.misleading
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = state.errorDetail ?: "Content could not be retrieved. No analysis was recorded.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Extracted Article Preview
        val article = state.extractedArticle
        if (article != null && state.step == UrlVerificationStep.READY) {
            item {
                EditorialCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = c.reliable, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Content Retrieved Successfully",
                            style = MaterialTheme.typography.titleSmall,
                            color = c.reliable
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = article.headline,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MetadataRow("Publisher", article.publisherName ?: "Not reported")
                    MetadataRow("Author", article.author ?: "Not reported")
                    MetadataRow("Published Date", article.publishedDate ?: "Not reported")
                    MetadataRow("Extracted Volume", "${article.wordCount} words")
                    MetadataRow("Final URL", article.finalUrl)

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Body Preview",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = article.bodyText.take(650) + if (article.bodyText.length > 650) "..." else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (article.referenceLinks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Outbound Links Found (${article.referenceLinks.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        article.referenceLinks.take(4).forEach { link ->
                            OutlinedButton(
                                onClick = { onOpenUrlExternal(link) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = link,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onAnalyzeExtracted,
                        enabled = !state.isAnalyzing,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("analyze_extracted_button")
                    ) {
                        if (state.isAnalyzing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analyzing...")
                        } else {
                            Text("Run ${defaultModel.shortName} Screening", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            DisclaimerBanner(
                title = "Metadata Retrieval vs. Fact Verification",
                message = "Successfully fetching a page confirms availability and extracts text metadata — it does not verify that the publisher's claims are factually accurate."
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PipelineStepRow(label: String, done: Boolean, failed: Boolean) {
    val c = MaterialTheme.truthColors
    val color = when {
        done -> c.reliable
        failed -> c.misleading
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (failed) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
