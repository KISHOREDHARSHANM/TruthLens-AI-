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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemePreference
import com.example.data.local.UserSettings
import com.example.ml.DatasetSummary
import com.example.ml.MlModelType
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.truthColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    datasetSummary: DatasetSummary?,
    isTraining: Boolean,
    recordCount: Int,
    onSaveProfile: (String, String) -> Unit,
    onSelectDefaultModel: (MlModelType) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onToggleGuide: (Boolean) -> Unit,
    onVerifyBandChange: (Double) -> Unit,
    onRetrainModels: () -> Unit,
    onClearAllHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf(settings.analystName) }
    var role by remember { mutableStateOf(settings.analystRole) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(settings.analystName, settings.analystRole) {
        name = settings.analystName
        role = settings.analystRole
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Settings & Privacy",
                subtitle = "Configure local analyst profile, ML defaults, theme, and data controls"
            )
        }

        // Analyst Profile
        item {
            EditorialCard {
                Text("Analyst Profile (Local)", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Role / Team") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onSaveProfile(name, role) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("save_profile_button")
                ) {
                    Text("Save Profile")
                }
            }
        }

        // Default ML Model & Uncertainty Band
        item {
            EditorialCard {
                Text("Default Classification Model", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MlModelType.entries.forEach { m ->
                        FilterChip(
                            selected = settings.defaultModel == m,
                            onClick = { onSelectDefaultModel(m) },
                            label = { Text(m.shortName) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                val lowPct = Math.round((0.5 - settings.verifyBandHalfWidth) * 100)
                val highPct = Math.round((0.5 + settings.verifyBandHalfWidth) * 100)
                Text(
                    text = "Verification Uncertainty Band: $lowPct% – $highPct%",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = "Scores inside this range are labeled 'Needs Verification' instead of forcing a binary guess.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = settings.verifyBandHalfWidth.toFloat(),
                    onValueChange = { onVerifyBandChange(it.toDouble()) },
                    valueRange = 0.05f..0.25f
                )
            }
        }

        // Appearance & Guidance
        item {
            EditorialCard {
                Text("Appearance", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemePreference.entries.forEach { pref ->
                        FilterChip(
                            selected = settings.themePreference == pref,
                            onClick = { onSelectTheme(pref) },
                            label = { Text(pref.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show Quick Start Guide", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "Display first-time workflow tips on Dashboard",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.showFirstTimeGuide,
                        onCheckedChange = onToggleGuide
                    )
                }
            }
        }

        // ML Engine Maintenance
        item {
            EditorialCard {
                Text("ML Pipeline Status", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                if (datasetSummary != null) {
                    Text(
                        text = "Last trained: ${formatTimestamp(datasetSummary.trainedAtMillis)} • ${datasetSummary.totalSamples} samples • ${datasetSummary.vocabularySize} features",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRetrainModels,
                    enabled = !isTraining,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("retrain_models_button")
                ) {
                    if (isTraining) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retraining Classifiers...")
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retrain Models Now")
                    }
                }
            }
        }

        // Cloud AI Status Notice
        item {
            EditorialCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.truthColors.verify, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cloud AI Integration Status", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Gemini deep semantic explanations require Firebase AI Logic, which is currently declined/disabled. Core NLP classification, linguistic indicators, URL extraction, analytics, and SQLite history all run genuinely without Firebase or API keys.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Data & Privacy Notice
        item {
            EditorialCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Privacy Notice", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "All pasted article text, analysis results, and settings are stored strictly locally inside your device's SQLite database and DataStore preferences. Outbound network calls occur only when you explicitly verify a public URL.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { confirmClear = true },
                    enabled = recordCount > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_all_history_button")
                ) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear All SQLite History ($recordCount)")
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all analysis history?") },
            text = { Text("This permanently deletes all $recordCount record(s) stored locally in SQLite. Export a CSV first if you want a backup.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearAllHistory()
                }) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}
