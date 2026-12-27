package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Source
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.AnalysisRecord
import com.example.ui.components.formatTimestamp
import com.example.ui.screens.AnalysisHistoryScreen
import com.example.ui.screens.AnalysisResultScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NewsAnalyzerScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SourceExplorerScreen
import com.example.ui.screens.UrlVerificationScreen
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.truthColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val sidebarDestinations = listOf(
    AppDestination.DASHBOARD to Icons.Outlined.Dashboard,
    AppDestination.ANALYZER to Icons.Outlined.Article,
    AppDestination.URL_VERIFY to Icons.Outlined.Link,
    AppDestination.SOURCE_EXPLORER to Icons.Outlined.Source,
    AppDestination.HISTORY to Icons.Outlined.History,
    AppDestination.ANALYTICS to Icons.Outlined.Analytics,
    AppDestination.REPORTS to Icons.Outlined.Description,
    AppDestination.SETTINGS to Icons.Outlined.Settings
)

private val bottomBarDestinations = listOf(
    AppDestination.DASHBOARD to Icons.Outlined.Dashboard,
    AppDestination.ANALYZER to Icons.Outlined.Article,
    AppDestination.URL_VERIFY to Icons.Outlined.Link,
    AppDestination.HISTORY to Icons.Outlined.History,
    AppDestination.ANALYTICS to Icons.Outlined.Analytics
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TruthLensApp(viewModel: TruthLensViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val currentDest by viewModel.currentDestination.collectAsStateWithLifecycle()
    val selectedRecord by viewModel.selectedRecord.collectAsStateWithLifecycle()
    val allRecords by viewModel.allRecords.collectAsStateWithLifecycle()
    val analyzerState by viewModel.analyzerState.collectAsStateWithLifecycle()
    val urlState by viewModel.urlState.collectAsStateWithLifecycle()
    val evaluations by viewModel.evaluations.collectAsStateWithLifecycle()
    val datasetSummary by viewModel.datasetSummary.collectAsStateWithLifecycle()
    val isTraining by viewModel.isTraining.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val historyQuery by viewModel.historyQuery.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val historySort by viewModel.historySort.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    val analytics = remember(allRecords) { viewModel.computeAnalytics(allRecords) }

    var showSearchDialog by remember { mutableStateOf(false) }
    var searchDraft by remember { mutableStateOf("") }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var pendingCsvRecords by remember { mutableStateOf<List<AnalysisRecord>>(emptyList()) }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null && pendingCsvRecords.isNotEmpty()) {
            scope.launch { viewModel.writeCsvToUri(uri, pendingCsvRecords) }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = currentDest != AppDestination.DASHBOARD) {
        viewModel.navigateBack()
    }

    fun openExternalUrl(rawUrl: String) {
        val parsed = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull()
        val scheme = parsed?.scheme?.lowercase()
        if (parsed == null || (scheme != "https" && scheme != "http")) {
            viewModel.notifyMessage("Blocked unsafe URL scheme.")
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, parsed).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            viewModel.notifyMessage("No browser available to open link.")
        }
    }

    fun shareCsv(records: List<AnalysisRecord>) {
        scope.launch {
            val intent = viewModel.exportCsvShareIntent(records) ?: return@launch
            runCatching {
                context.startActivity(Intent.createChooser(intent, "Share TruthLens CSV Report"))
            }.onFailure {
                viewModel.notifyMessage("No app available to share CSV.")
            }
        }
    }

    fun saveCsv(records: List<AnalysisRecord>) {
        pendingCsvRecords = records
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        createCsvLauncher.launch("truthlens_report_$stamp.csv")
    }

    fun copyCsv(records: List<AnalysisRecord>) {
        val csv = viewModel.buildCsvText(records)
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("TruthLens CSV Report", csv))
        viewModel.notifyMessage("CSV (${records.size} rows) copied to clipboard.")
    }

    fun shareSummary(record: AnalysisRecord) {
        val summary = buildString {
            appendLine("TruthLens AI Screening Report")
            appendLine("Headline: ${record.headline}")
            appendLine("Classification: ${record.classification}")
            appendLine("Model Confidence: ${Math.round(record.modelConfidence * 100)}% (${record.modelEnum().displayName})")
            appendLine("Category: ${record.category}")
            if (!record.sourceUrl.isNullOrBlank()) appendLine("Source: ${record.sourceUrl}")
            appendLine("Summary: ${record.explanation}")
            appendLine("\nNote: Informational screening only — not factual proof.")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "TruthLens Report: ${record.headline.take(60)}")
            putExtra(Intent.EXTRA_TEXT, summary)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share Screening Report"))
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        val mainContent: @Composable () -> Unit = {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        navigationIcon = {
                            if (!isExpanded) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("drawer_menu_button")
                                ) {
                                    Icon(Icons.Outlined.Menu, contentDescription = "Open navigation menu")
                                }
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { viewModel.navigateTo(AppDestination.DASHBOARD, addToBackStack = false) }
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_truthlens_mark),
                                    contentDescription = "TruthLens AI logo",
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "TRUTHLENS AI",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = currentDest.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    searchDraft = historyQuery
                                    showSearchDialog = true
                                },
                                modifier = Modifier.testTag("top_search_button")
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = "Search analyses")
                            }
                            IconButton(
                                onClick = { showNotificationsDialog = true },
                                modifier = Modifier.testTag("top_notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        val warnCount = notifications.count { it.isWarning }
                                        if (warnCount > 0) {
                                            Badge { Text(warnCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                                }
                            }
                            IconButton(
                                onClick = { viewModel.navigateTo(AppDestination.SETTINGS) },
                                modifier = Modifier.testTag("top_profile_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = "Analyst profile and settings",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isExpanded && currentDest != AppDestination.RESULT_DETAIL) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            bottomBarDestinations.forEach { (dest, icon) ->
                                val selected = currentDest == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(dest, addToBackStack = false) },
                                    icon = { Icon(icon, contentDescription = dest.label) },
                                    label = {
                                        Text(
                                            text = dest.shortLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val screenModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 960.dp)

                    when (currentDest) {
                        AppDestination.DASHBOARD -> DashboardScreen(
                            records = allRecords,
                            analytics = analytics,
                            evaluations = evaluations,
                            datasetSummary = datasetSummary,
                            showFirstTimeGuide = settings.showFirstTimeGuide,
                            isCloudAiEnabled = viewModel.isCloudAiEnabled,
                            onDismissGuide = { viewModel.setShowFirstTimeGuide(false) },
                            onNavigate = { viewModel.navigateTo(it) },
                            onOpenRecord = { viewModel.openRecordDetail(it) },
                            modifier = screenModifier
                        )
                        AppDestination.ANALYZER -> NewsAnalyzerScreen(
                            state = analyzerState,
                            onHeadlineChange = viewModel::updateHeadline,
                            onBodyChange = viewModel::updateBodyText,
                            onUrlChange = viewModel::updateAnalyzerUrl,
                            onModeChange = viewModel::setAnalyzerUrlMode,
                            onModelSelect = viewModel::selectAnalyzerModel,
                            onLoadSample = viewModel::applySampleArticle,
                            onClear = viewModel::clearAnalyzerForm,
                            onAnalyze = viewModel::submitArticleAnalysis,
                            modifier = screenModifier
                        )
                        AppDestination.URL_VERIFY -> UrlVerificationScreen(
                            state = urlState,
                            defaultModel = settings.defaultModel,
                            onUrlChange = viewModel::updateUrlVerificationInput,
                            onVerifyUrl = viewModel::fetchAndVerifyUrl,
                            onClear = viewModel::clearUrlVerification,
                            onAnalyzeExtracted = { viewModel.analyzeExtractedArticle(settings.defaultModel) },
                            onOpenUrlExternal = ::openExternalUrl,
                            modifier = screenModifier
                        )
                        AppDestination.SOURCE_EXPLORER -> SourceExplorerScreen(
                            records = allRecords,
                            onOpenRecord = viewModel::openRecordDetail,
                            onOpenUrlExternal = ::openExternalUrl,
                            modifier = screenModifier
                        )
                        AppDestination.HISTORY -> AnalysisHistoryScreen(
                            records = allRecords,
                            query = historyQuery,
                            activeFilter = historyFilter,
                            activeSort = historySort,
                            onQueryChange = viewModel::updateHistoryQuery,
                            onFilterChange = viewModel::updateHistoryFilter,
                            onSortChange = viewModel::updateHistorySort,
                            onOpenRecord = viewModel::openRecordDetail,
                            onDeleteRecord = viewModel::deleteRecord,
                            onExportCsv = ::shareCsv,
                            modifier = screenModifier
                        )
                        AppDestination.ANALYTICS -> AnalyticsScreen(
                            analytics = analytics,
                            evaluations = evaluations,
                            datasetSummary = datasetSummary,
                            modifier = screenModifier
                        )
                        AppDestination.REPORTS -> ReportsScreen(
                            records = allRecords,
                            evaluations = evaluations,
                            datasetSummary = datasetSummary,
                            onShareCsv = ::shareCsv,
                            onSaveCsvFile = ::saveCsv,
                            onCopyCsv = ::copyCsv,
                            onOpenRecord = viewModel::openRecordDetail,
                            modifier = screenModifier
                        )
                        AppDestination.SETTINGS -> SettingsScreen(
                            settings = settings,
                            datasetSummary = datasetSummary,
                            isTraining = isTraining,
                            recordCount = allRecords.size,
                            onSaveProfile = viewModel::saveProfile,
                            onSelectDefaultModel = viewModel::setDefaultModel,
                            onSelectTheme = viewModel::setThemePreference,
                            onToggleGuide = viewModel::setShowFirstTimeGuide,
                            onVerifyBandChange = viewModel::setVerifyBand,
                            onRetrainModels = viewModel::retrainModels,
                            onClearAllHistory = viewModel::clearAllHistory,
                            modifier = screenModifier
                        )
                        AppDestination.RESULT_DETAIL -> {
                            val record = selectedRecord
                            if (record != null) {
                                AnalysisResultScreen(
                                    record = record,
                                    onBack = { viewModel.navigateBack() },
                                    onExportSingleCsv = { shareCsv(listOf(it)) },
                                    onShareSummary = ::shareSummary,
                                    onDelete = viewModel::deleteRecord,
                                    onOpenUrlExternal = ::openExternalUrl,
                                    modifier = screenModifier
                                )
                            } else {
                                viewModel.navigateTo(AppDestination.DASHBOARD, addToBackStack = false)
                            }
                        }
                    }
                }
            }
        }

        if (isExpanded) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        drawerContainerColor = MaterialTheme.truthColors.navBackground,
                        drawerContentColor = MaterialTheme.truthColors.navContent,
                        modifier = Modifier.width(256.dp)
                    ) {
                        SidebarContent(
                            currentDest = currentDest,
                            analystName = settings.analystName,
                            analystRole = settings.analystRole,
                            onSelect = { viewModel.navigateTo(it, addToBackStack = false) }
                        )
                    }
                },
                content = mainContent
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.truthColors.navBackground,
                        drawerContentColor = MaterialTheme.truthColors.navContent,
                        modifier = Modifier.width(276.dp)
                    ) {
                        SidebarContent(
                            currentDest = currentDest,
                            analystName = settings.analystName,
                            analystRole = settings.analystRole,
                            onSelect = { dest ->
                                viewModel.navigateTo(dest, addToBackStack = false)
                                scope.launch { drawerState.close() }
                            }
                        )
                    }
                },
                content = mainContent
            )
        }
    }

    // Global Search Dialog
    if (showSearchDialog) {
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text("Search Analysis History") },
            text = {
                OutlinedTextField(
                    value = searchDraft,
                    onValueChange = { searchDraft = it },
                    placeholder = { Text("Headline, keyword, category...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateHistoryQuery(searchDraft)
                    showSearchDialog = false
                    viewModel.navigateTo(AppDestination.HISTORY)
                }) { Text("Search") }
            },
            dismissButton = {
                TextButton(onClick = { showSearchDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Notifications Dialog
    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = { Text("System Notifications") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    notifications.forEach { n ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (n.isWarning) {
                                MaterialTheme.truthColors.verifyContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                if (n.isWarning) {
                                    Icon(
                                        Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.truthColors.verify,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Column {
                                    Text(n.title, style = MaterialTheme.typography.labelLarge)
                                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatTimestamp(n.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.truthColors.textTertiary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SidebarContent(
    currentDest: AppDestination,
    analystName: String,
    analystRole: String,
    onSelect: (AppDestination) -> Unit
) {
    val navColors = MaterialTheme.truthColors
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            Image(
                painter = painterResource(R.drawable.ic_truthlens_mark),
                contentDescription = "TruthLens AI",
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "TRUTHLENS AI",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "See Beyond Headlines",
                    style = MaterialTheme.typography.labelSmall,
                    color = navColors.navMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Spacer(modifier = Modifier.height(12.dp))

        sidebarDestinations.forEach { (dest, icon) ->
            val selected = currentDest == dest || (currentDest == AppDestination.RESULT_DETAIL && dest == AppDestination.HISTORY)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) TealPrimary.copy(alpha = 0.24f) else Color.Transparent)
                    .clickable { onSelect(dest) }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("drawer_item_${dest.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = dest.label,
                    tint = if (selected) Color(0xFF5EEAD4) else navColors.navMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = dest.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else navColors.navMuted,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(18.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .clickable { onSelect(AppDestination.SETTINGS) }
                .padding(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(TealPrimary.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = analystName,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = analystRole,
                    style = MaterialTheme.typography.labelSmall,
                    color = navColors.navMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
