package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AnalysisRecord
import com.example.data.sources.SourceDirectory
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.truthColors

@Composable
fun SourceExplorerScreen(
    records: List<AnalysisRecord>,
    onOpenRecord: (AnalysisRecord) -> Unit,
    onOpenUrlExternal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    val urlRecords = remember(records) { records.filter { !it.sourceUrl.isNullOrBlank() } }
    val filteredDirectory = remember(search) {
        if (search.isBlank()) SourceDirectory.publicSources
        else SourceDirectory.publicSources.filter {
            it.name.contains(search, ignoreCase = true) ||
                it.focus.contains(search, ignoreCase = true) ||
                it.type.contains(search, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("source_explorer_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Source Explorer",
                subtitle = "Distinguishing ML text screening, external evidence verification, and source credibility"
            )
        }

        // Three-pillar distinction legend
        item {
            EditorialCard {
                Text(
                    text = "Three Verification Dimensions",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                PillarRow(
                    icon = Icons.Outlined.Psychology,
                    title = "1. ML Text Classification",
                    detail = "Statistical style screening by on-device Naive Bayes, Logistic Regression, or Linear SVM. Does not prove truth."
                )
                Spacer(modifier = Modifier.height(8.dp))
                PillarRow(
                    icon = Icons.Outlined.FactCheck,
                    title = "2. External Evidence Verification",
                    detail = "Requires checking claims directly against official records, peer-reviewed papers, or IFCN fact-check reports."
                )
                Spacer(modifier = Modifier.height(8.dp))
                PillarRow(
                    icon = Icons.Outlined.Policy,
                    title = "3. Source Credibility Indicators",
                    detail = "Retrieved publisher, author, publication date, and outbound links provide transparency for human review."
                )
            }
        }

        // Analyzed URL Sources from Room SQLite
        item {
            SectionHeader(
                title = "Retrieved Article Sources",
                subtitle = if (urlRecords.isEmpty()) "No URL articles analyzed yet" else "${urlRecords.size} source URL(s) saved locally"
            )
        }

        if (urlRecords.isEmpty()) {
            item {
                EditorialCard {
                    Text(
                        text = "Use URL Verification or the URL tab in News Analyzer to fetch article metadata. Retrieved publishers, authors, publication dates, and references will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(urlRecords, key = { it.id }) { record ->
                EditorialCard(onClick = { onOpenRecord(record) }, padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = record.publisherName ?: "Unknown Publisher",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        ClassificationBadge(record.classificationEnum(), compact = true)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = record.headline,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append("Author: ${record.author ?: "Unavailable"}")
                            append(" • Date: ${record.publishedDate ?: "Unavailable"}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = record.verificationStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.truthColors.verify
                    )
                    if (!record.sourceUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = { onOpenUrlExternal(record.sourceUrl) },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open Original Source", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Public Reference Directory
        item {
            SectionHeader(
                title = "Public Fact-Checking & Primary Sources",
                subtitle = "Independent reference links for manual verification — TruthLens never fabricates citations"
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text("Filter reference sources...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("source_directory_search")
            )
        }

        items(filteredDirectory, key = { it.url }) { src ->
            EditorialCard(
                onClick = { onOpenUrlExternal(src.url) },
                padding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = src.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = src.type,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = src.focus,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = src.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.truthColors.textTertiary
                )
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PillarRow(icon: ImageVector, title: String, detail: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(text = detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
