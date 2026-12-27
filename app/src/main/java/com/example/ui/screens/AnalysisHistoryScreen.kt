package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AnalysisRecord
import com.example.ml.ScreeningClassification
import com.example.ui.HistorySort
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.truthColors

@Composable
fun AnalysisHistoryScreen(
    records: List<AnalysisRecord>,
    query: String,
    activeFilter: ScreeningClassification?,
    activeSort: HistorySort,
    onQueryChange: (String) -> Unit,
    onFilterChange: (ScreeningClassification?) -> Unit,
    onSortChange: (HistorySort) -> Unit,
    onOpenRecord: (AnalysisRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onExportCsv: (List<AnalysisRecord>) -> Unit,
    modifier: Modifier = Modifier
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<AnalysisRecord?>(null) }
    val previewEmpty = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_analysis) else null

    val filteredRecords = remember(records, query, activeFilter, activeSort) {
        val step1 = if (activeFilter == null) records else records.filter { it.classificationEnum() == activeFilter }
        val step2 = if (query.isBlank()) step1 else step1.filter {
            it.headline.contains(query, ignoreCase = true) ||
                it.content.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true) ||
                (it.publisherName?.contains(query, ignoreCase = true) == true)
        }
        when (activeSort) {
            HistorySort.NEWEST -> step2.sortedByDescending { it.analyzedAt }
            HistorySort.OLDEST -> step2.sortedBy { it.analyzedAt }
            HistorySort.HIGHEST_CONFIDENCE -> step2.sortedByDescending { it.modelConfidence }
            HistorySort.HIGHEST_RISK -> step2.sortedByDescending { it.misleadingProbability }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analysis_history_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Analysis History",
                subtitle = "${filteredRecords.size} of ${records.size} persistent SQLite record(s)",
                action = {
                    if (filteredRecords.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onExportCsv(filteredRecords) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("history_export_csv_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CSV")
                        }
                    }
                }
            )
        }

        // Search Bar & Sort Dropdown
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    placeholder = { Text("Search headlines, text, category...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_search_input")
                )
                Box {
                    IconButton(
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier.testTag("history_sort_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = "Sort records"
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        HistorySort.entries.forEach { sort ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = sort.label,
                                        color = if (sort == activeSort) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    onSortChange(sort)
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Classification Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeFilter == null,
                    onClick = { onFilterChange(null) },
                    label = { Text("All (${records.size})") }
                )
                ScreeningClassification.entries.forEach { cls ->
                    val count = records.count { it.classificationEnum() == cls }
                    FilterChip(
                        selected = activeFilter == cls,
                        onClick = { onFilterChange(if (activeFilter == cls) null else cls) },
                        label = { Text("${cls.shortLabel} ($count)") }
                    )
                }
            }
        }

        if (filteredRecords.isEmpty()) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_analysis,
                            contentDescription = "No matching history records",
                            placeholder = previewEmpty,
                            error = previewEmpty,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .width(170.dp)
                                .height(128.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (records.isEmpty()) "No saved analyses yet" else "No matching records",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (records.isEmpty()) {
                                "Analyses persist automatically in SQLite across app restarts."
                            } else {
                                "Try clearing your search term or switching the classification filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredRecords, key = { it.id }) { record ->
                EditorialCard(
                    onClick = { onOpenRecord(record) },
                    padding = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_item_${record.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClassificationBadge(record.classificationEnum(), compact = true)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${Math.round(record.modelConfidence * 100)}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { pendingDelete = record },
                                modifier = Modifier.testTag("delete_history_${record.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete record",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = record.headline,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${record.modelEnum().shortName} • ${record.category} • ${record.inputType} • ${formatTimestamp(record.analyzedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.truthColors.textTertiary
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete analysis record?") },
            text = {
                Text("Remove \"${target.headline.take(80)}\" permanently from your local SQLite history?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRecord(target.id)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
