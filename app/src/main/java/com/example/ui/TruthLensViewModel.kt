package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.AnalysisRecord
import com.example.data.local.AnalysisRepository
import com.example.data.local.SettingsDataStore
import com.example.data.local.ThemePreference
import com.example.data.local.TruthLensDatabase
import com.example.data.local.UserSettings
import com.example.data.network.ExtractedArticle
import com.example.data.network.UrlArticleExtractor
import com.example.data.network.UrlExtractionResult
import com.example.ml.DatasetSummary
import com.example.ml.MlModelType
import com.example.ml.ModelEvaluation
import com.example.ml.NewsMlEngine
import com.example.ml.SampleArticle
import com.example.ml.ScreeningClassification
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class AppDestination(val label: String, val shortLabel: String) {
    DASHBOARD("Dashboard", "Home"),
    ANALYZER("News Analyzer", "Analyze"),
    URL_VERIFY("URL Verification", "URL"),
    SOURCE_EXPLORER("Source Explorer", "Sources"),
    HISTORY("Analysis History", "History"),
    ANALYTICS("Analytics", "Analytics"),
    REPORTS("Reports", "Reports"),
    SETTINGS("Settings", "Settings"),
    RESULT_DETAIL("Analysis Result", "Result")
}

enum class HistorySort(val label: String) {
    NEWEST("Newest First"),
    OLDEST("Oldest First"),
    HIGHEST_CONFIDENCE("Highest Confidence"),
    HIGHEST_RISK("Highest Risk Score")
}

enum class UrlVerificationStep {
    IDLE, VALIDATING, FETCHING, READY, FAILED
}

data class UrlVerificationState(
    val urlInput: String = "",
    val step: UrlVerificationStep = UrlVerificationStep.IDLE,
    val errorTitle: String? = null,
    val errorDetail: String? = null,
    val extractedArticle: ExtractedArticle? = null,
    val isAnalyzing: Boolean = false
)

data class AnalyzerFormState(
    val headline: String = "",
    val bodyText: String = "",
    val urlInput: String = "",
    val useUrlMode: Boolean = false,
    val selectedModel: MlModelType = MlModelType.LOGISTIC_REGRESSION,
    val isAnalyzing: Boolean = false,
    val validationError: String? = null,
    val extractionError: String? = null
)

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val timestamp: Long,
    val isWarning: Boolean = false
)

data class AnalyticsSnapshot(
    val totalAnalyzed: Int,
    val reliableCount: Int,
    val verifyCount: Int,
    val misleadingCount: Int,
    val categoryDistribution: List<Pair<String, Int>>,
    val dailyTrends: List<Pair<String, Int>>
)

class TruthLensViewModel(application: Application) : AndroidViewModel(application) {

    private val database = TruthLensDatabase.getInstance(application)
    private val repository = AnalysisRepository(database.analysisDao())
    private val settingsStore = SettingsDataStore(application)
    private val mlEngine = NewsMlEngine(application)
    private val urlExtractor = UrlArticleExtractor()
    private val aiRepository: AiRepository = PlaceholderAiRepository()

    val isCloudAiEnabled: Boolean get() = aiRepository.isCloudAiEnabled

    private val _currentDestination = MutableStateFlow(AppDestination.DASHBOARD)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val backStack = ArrayDeque<AppDestination>()

    private val _selectedRecord = MutableStateFlow<AnalysisRecord?>(null)
    val selectedRecord: StateFlow<AnalysisRecord?> = _selectedRecord.asStateFlow()

    private val _analyzerState = MutableStateFlow(AnalyzerFormState())
    val analyzerState: StateFlow<AnalyzerFormState> = _analyzerState.asStateFlow()

    private val _urlState = MutableStateFlow(UrlVerificationState())
    val urlState: StateFlow<UrlVerificationState> = _urlState.asStateFlow()

    private val _mlReady = MutableStateFlow(false)
    val mlReady: StateFlow<Boolean> = _mlReady.asStateFlow()

    private val _isTraining = MutableStateFlow(false)
    val isTraining: StateFlow<Boolean> = _isTraining.asStateFlow()

    private val _evaluations = MutableStateFlow<List<ModelEvaluation>>(emptyList())
    val evaluations: StateFlow<List<ModelEvaluation>> = _evaluations.asStateFlow()

    private val _datasetSummary = MutableStateFlow<DatasetSummary?>(null)
    val datasetSummary: StateFlow<DatasetSummary?> = _datasetSummary.asStateFlow()

    private val _historyQuery = MutableStateFlow("")
    val historyQuery: StateFlow<String> = _historyQuery.asStateFlow()

    private val _historyFilter = MutableStateFlow<ScreeningClassification?>(null)
    val historyFilter: StateFlow<ScreeningClassification?> = _historyFilter.asStateFlow()

    private val _historySort = MutableStateFlow(HistorySort.NEWEST)
    val historySort: StateFlow<HistorySort> = _historySort.asStateFlow()

    private val _globalSearchQuery = MutableStateFlow("")
    val globalSearchQuery: StateFlow<String> = _globalSearchQuery.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val allRecords: StateFlow<List<AnalysisRecord>> = repository.allRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            settings.collect { pref ->
                if (!_analyzerState.value.isAnalyzing) {
                    // Only sync default model on initial load / change from Settings
                }
                _analyzerState.value = _analyzerState.value.copy(selectedModel = pref.defaultModel)
            }
        }
        initializeMlEngine(forceRetrain = false)
        viewModelScope.launch {
            allRecords.collect { records ->
                refreshNotifications(records)
            }
        }
    }

    private fun initializeMlEngine(forceRetrain: Boolean) {
        viewModelScope.launch {
            _isTraining.value = true
            try {
                mlEngine.initialize(forceRetrain = forceRetrain)
                _evaluations.value = mlEngine.evaluations
                _datasetSummary.value = mlEngine.datasetSummary
                _mlReady.value = true
                refreshNotifications(allRecords.value)
                if (forceRetrain) {
                    val dur = mlEngine.datasetSummary?.trainingDurationMs ?: 0L
                    _snackbarEvents.emit("Models retrained in ${dur}ms on held-out 80/20 split.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarEvents.emit("Failed to initialize ML engine: ${e.localizedMessage ?: "unknown error"}")
            } finally {
                _isTraining.value = false
            }
        }
    }

    private fun refreshNotifications(records: List<AnalysisRecord>) {
        val list = mutableListOf<AppNotification>()
        val summary = _datasetSummary.value
        if (summary != null) {
            list.add(
                AppNotification(
                    id = "ml_ready",
                    title = if (summary.loadedFromCache) "ML Models Loaded from Cache" else "ML Models Trained",
                    message = "3 classifiers ready (${summary.vocabularySize} TF-IDF features, ${summary.totalSamples} labeled records).",
                    timestamp = summary.trainedAtMillis,
                    isWarning = false
                )
            )
        }
        val flagged = records.count { it.classificationEnum() == ScreeningClassification.POTENTIALLY_MISLEADING }
        if (flagged > 0) {
            list.add(
                AppNotification(
                    id = "flagged_count",
                    title = "$flagged Potentially Misleading Record(s)",
                    message = "Review flagged entries in Analysis History and verify claims independently.",
                    timestamp = records.firstOrNull { it.classificationEnum() == ScreeningClassification.POTENTIALLY_MISLEADING }?.analyzedAt
                        ?: System.currentTimeMillis(),
                    isWarning = true
                )
            )
        }
        val verifyCount = records.count { it.classificationEnum() == ScreeningClassification.NEEDS_VERIFICATION }
        if (verifyCount > 0) {
            list.add(
                AppNotification(
                    id = "verify_count",
                    title = "$verifyCount Record(s) Need Verification",
                    message = "Signals fell inside the uncertainty band; external source checks are recommended.",
                    timestamp = records.firstOrNull { it.classificationEnum() == ScreeningClassification.NEEDS_VERIFICATION }?.analyzedAt
                        ?: System.currentTimeMillis(),
                    isWarning = true
                )
            )
        }
        list.add(
            AppNotification(
                id = "ai_notice",
                title = "Cloud AI Inactive (Local Mode)",
                message = "On-device NLP screening and SQLite history work offline. Gemini deep explanations require enabling Firebase.",
                timestamp = System.currentTimeMillis(),
                isWarning = false
            )
        )
        _notifications.value = list
    }

    fun navigateTo(destination: AppDestination, addToBackStack: Boolean = true) {
        val current = _currentDestination.value
        if (current == destination) return
        if (addToBackStack) {
            backStack.addLast(current)
            if (backStack.size > 20) backStack.removeFirst()
        } else {
            backStack.clear()
        }
        _currentDestination.value = destination
    }

    fun navigateBack(): Boolean {
        val prev = backStack.removeLastOrNull() ?: if (_currentDestination.value != AppDestination.DASHBOARD) {
            AppDestination.DASHBOARD
        } else {
            return false
        }
        _currentDestination.value = prev
        return true
    }

    fun openRecordDetail(record: AnalysisRecord) {
        _selectedRecord.value = record
        navigateTo(AppDestination.RESULT_DETAIL)
    }

    // --- News Analyzer ---

    fun updateHeadline(value: String) {
        _analyzerState.value = _analyzerState.value.copy(headline = value, validationError = null)
    }

    fun updateBodyText(value: String) {
        _analyzerState.value = _analyzerState.value.copy(bodyText = value, validationError = null)
    }

    fun updateAnalyzerUrl(value: String) {
        _analyzerState.value = _analyzerState.value.copy(urlInput = value, validationError = null, extractionError = null)
    }

    fun setAnalyzerUrlMode(useUrl: Boolean) {
        _analyzerState.value = _analyzerState.value.copy(useUrlMode = useUrl, validationError = null, extractionError = null)
    }

    fun selectAnalyzerModel(model: MlModelType) {
        _analyzerState.value = _analyzerState.value.copy(selectedModel = model)
    }

    fun applySampleArticle(sample: SampleArticle) {
        _analyzerState.value = _analyzerState.value.copy(
            headline = sample.headline,
            bodyText = sample.body,
            useUrlMode = false,
            validationError = null,
            extractionError = null
        )
    }

    fun clearAnalyzerForm() {
        _analyzerState.value = AnalyzerFormState(selectedModel = settings.value.defaultModel)
    }

    fun submitArticleAnalysis() {
        val form = _analyzerState.value
        if (form.isAnalyzing) return

        if (form.useUrlMode) {
            analyzeFromUrlInput(form.urlInput, form.selectedModel)
            return
        }

        val cleanHeadline = form.headline.trim()
        val cleanBody = form.bodyText.trim()
        val combinedLen = cleanHeadline.length + cleanBody.length
        if (cleanBody.isEmpty() && cleanHeadline.isEmpty()) {
            _analyzerState.value = form.copy(validationError = "Enter a headline or paste article text before analyzing.")
            return
        }
        if (combinedLen < 20) {
            _analyzerState.value = form.copy(validationError = "Provide at least 20 characters of text for meaningful NLP screening.")
            return
        }

        viewModelScope.launch {
            _analyzerState.value = _analyzerState.value.copy(isAnalyzing = true, validationError = null)
            try {
                val output = mlEngine.analyze(
                    headline = cleanHeadline,
                    body = cleanBody,
                    selectedModel = form.selectedModel,
                    verifyBandHalfWidth = settings.value.verifyBandHalfWidth
                )
                val aiInsight = aiRepository.generateDeepExplanation(output)
                val record = AnalysisRecord.fromAnalysisOutput(
                    output = output,
                    aiDeepAnalysis = aiInsight.summary,
                    aiIsPlaceholder = aiInsight.isPlaceholder,
                    inputType = AnalysisRecord.INPUT_TEXT,
                    verificationStatus = AnalysisRecord.VERIFY_NO_URL
                )
                val newId = repository.save(record)
                val saved = record.copy(id = newId)
                _selectedRecord.value = saved
                _analyzerState.value = _analyzerState.value.copy(isAnalyzing = false)
                _snackbarEvents.emit("Analysis complete & saved to SQLite history.")
                navigateTo(AppDestination.RESULT_DETAIL)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _analyzerState.value = _analyzerState.value.copy(
                    isAnalyzing = false,
                    validationError = e.localizedMessage ?: "Analysis failed. Please retry."
                )
            }
        }
    }

    private fun analyzeFromUrlInput(rawUrl: String, model: MlModelType) {
        if (rawUrl.trim().isEmpty()) {
            _analyzerState.value = _analyzerState.value.copy(validationError = "Enter a publicly accessible http:// or https:// URL.")
            return
        }
        viewModelScope.launch {
            _analyzerState.value = _analyzerState.value.copy(isAnalyzing = true, validationError = null, extractionError = null)
            when (val result = urlExtractor.extract(rawUrl)) {
                is UrlExtractionResult.Failure -> {
                    _analyzerState.value = _analyzerState.value.copy(
                        isAnalyzing = false,
                        extractionError = "${result.reason}: ${result.detail}"
                    )
                }
                is UrlExtractionResult.Success -> {
                    val art = result.article
                    val output = mlEngine.analyze(
                        headline = art.headline,
                        body = art.bodyText,
                        selectedModel = model,
                        verifyBandHalfWidth = settings.value.verifyBandHalfWidth
                    )
                    val aiInsight = aiRepository.generateDeepExplanation(output)
                    val record = AnalysisRecord.fromAnalysisOutput(
                        output = output,
                        sourceUrl = art.finalUrl,
                        publisherName = art.publisherName,
                        author = art.author,
                        publishedDate = art.publishedDate,
                        referenceLinks = art.referenceLinks,
                        aiDeepAnalysis = aiInsight.summary,
                        aiIsPlaceholder = aiInsight.isPlaceholder,
                        inputType = AnalysisRecord.INPUT_URL,
                        verificationStatus = AnalysisRecord.VERIFY_METADATA_FETCHED
                    )
                    val newId = repository.save(record)
                    _selectedRecord.value = record.copy(id = newId)
                    _analyzerState.value = _analyzerState.value.copy(isAnalyzing = false)
                    _snackbarEvents.emit("URL retrieved & analyzed successfully.")
                    navigateTo(AppDestination.RESULT_DETAIL)
                }
            }
        }
    }

    // --- URL Verification Screen ---

    fun updateUrlVerificationInput(url: String) {
        _urlState.value = _urlState.value.copy(urlInput = url, errorTitle = null, errorDetail = null)
    }

    fun clearUrlVerification() {
        _urlState.value = UrlVerificationState()
    }

    fun fetchAndVerifyUrl() {
        val raw = _urlState.value.urlInput.trim()
        if (raw.isEmpty()) {
            _urlState.value = _urlState.value.copy(
                step = UrlVerificationStep.FAILED,
                errorTitle = "Empty URL",
                errorDetail = "Enter a valid public article URL starting with https:// or http://."
            )
            return
        }
        viewModelScope.launch {
            _urlState.value = _urlState.value.copy(
                step = UrlVerificationStep.VALIDATING,
                errorTitle = null,
                errorDetail = null,
                extractedArticle = null
            )
            _urlState.value = _urlState.value.copy(step = UrlVerificationStep.FETCHING)
            when (val res = urlExtractor.extract(raw)) {
                is UrlExtractionResult.Success -> {
                    _urlState.value = _urlState.value.copy(
                        step = UrlVerificationStep.READY,
                        extractedArticle = res.article
                    )
                    _snackbarEvents.emit("Extracted ${res.article.wordCount} words from ${res.article.publisherName ?: "page"}.")
                }
                is UrlExtractionResult.Failure -> {
                    _urlState.value = _urlState.value.copy(
                        step = UrlVerificationStep.FAILED,
                        errorTitle = res.reason,
                        errorDetail = res.detail,
                        extractedArticle = null
                    )
                }
            }
        }
    }

    fun analyzeExtractedArticle(model: MlModelType = settings.value.defaultModel) {
        val art = _urlState.value.extractedArticle ?: return
        viewModelScope.launch {
            _urlState.value = _urlState.value.copy(isAnalyzing = true)
            try {
                val output = mlEngine.analyze(
                    headline = art.headline,
                    body = art.bodyText,
                    selectedModel = model,
                    verifyBandHalfWidth = settings.value.verifyBandHalfWidth
                )
                val aiInsight = aiRepository.generateDeepExplanation(output)
                val record = AnalysisRecord.fromAnalysisOutput(
                    output = output,
                    sourceUrl = art.finalUrl,
                    publisherName = art.publisherName,
                    author = art.author,
                    publishedDate = art.publishedDate,
                    referenceLinks = art.referenceLinks,
                    aiDeepAnalysis = aiInsight.summary,
                    aiIsPlaceholder = aiInsight.isPlaceholder,
                    inputType = AnalysisRecord.INPUT_URL,
                    verificationStatus = AnalysisRecord.VERIFY_METADATA_FETCHED
                )
                val newId = repository.save(record)
                _selectedRecord.value = record.copy(id = newId)
                _urlState.value = _urlState.value.copy(isAnalyzing = false)
                _snackbarEvents.emit("Article screened & saved to SQLite history.")
                navigateTo(AppDestination.RESULT_DETAIL)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _urlState.value = _urlState.value.copy(
                    isAnalyzing = false,
                    step = UrlVerificationStep.FAILED,
                    errorTitle = "Analysis error",
                    errorDetail = e.localizedMessage ?: "Failed to analyze extracted text."
                )
            }
        }
    }

    // --- History & Search ---

    fun updateHistoryQuery(q: String) { _historyQuery.value = q }
    fun updateHistoryFilter(filter: ScreeningClassification?) { _historyFilter.value = filter }
    fun updateHistorySort(sort: HistorySort) { _historySort.value = sort }
    fun updateGlobalSearchQuery(q: String) { _globalSearchQuery.value = q }

    fun deleteRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteById(id)
            if (_selectedRecord.value?.id == id) {
                _selectedRecord.value = null
                if (_currentDestination.value == AppDestination.RESULT_DETAIL) {
                    navigateBack()
                }
            }
            _snackbarEvents.emit("Record removed from SQLite history.")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.deleteAll()
            _selectedRecord.value = null
            _snackbarEvents.emit("All analysis history cleared.")
        }
    }

    // --- Analytics Computation (100% from real Room records) ---

    fun computeAnalytics(records: List<AnalysisRecord>): AnalyticsSnapshot {
        val reliable = records.count { it.classificationEnum() == ScreeningClassification.POTENTIALLY_RELIABLE }
        val verify = records.count { it.classificationEnum() == ScreeningClassification.NEEDS_VERIFICATION }
        val misleading = records.count { it.classificationEnum() == ScreeningClassification.POTENTIALLY_MISLEADING }

        val categories = records.groupingBy { it.category }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        // Build last 7 calendar days trend buckets from actual analyzedAt timestamps
        val fmt = SimpleDateFormat("EEE", Locale.US)
        val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val countsByDay = records.groupingBy { dayKeyFmt.format(it.analyzedAt) }.eachCount()
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        val trends = (0..6).map {
            val date = cal.time
            val key = dayKeyFmt.format(date)
            val label = fmt.format(date)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            label to (countsByDay[key] ?: 0)
        }

        return AnalyticsSnapshot(
            totalAnalyzed = records.size,
            reliableCount = reliable,
            verifyCount = verify,
            misleadingCount = misleading,
            categoryDistribution = categories,
            dailyTrends = trends
        )
    }

    // --- Reports CSV Export ---

    fun buildCsvText(records: List<AnalysisRecord>): String = repository.generateCsv(records)

    suspend fun exportCsvShareIntent(records: List<AnalysisRecord>): Intent? {
        return try {
            val ctx = getApplication<Application>()
            val file = repository.writeCsvToCache(ctx, records)
            val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "TruthLens AI Analysis Report (${records.size} records)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (e: Exception) {
            _snackbarEvents.emit("CSV export failed: ${e.localizedMessage ?: "error"}")
            null
        }
    }

    suspend fun writeCsvToUri(uri: Uri, records: List<AnalysisRecord>): Boolean = withContext(Dispatchers.IO) {
        try {
            val csv = repository.generateCsv(records)
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return@withContext false
            _snackbarEvents.emit("Saved CSV report (${records.size} records).")
            true
        } catch (e: Exception) {
            _snackbarEvents.emit("Unable to save CSV: ${e.localizedMessage ?: "error"}")
            false
        }
    }

    // --- Settings ---

    fun saveProfile(name: String, role: String) {
        viewModelScope.launch {
            settingsStore.updateProfile(name, role)
            _snackbarEvents.emit("Profile updated.")
        }
    }

    fun setDefaultModel(model: MlModelType) {
        viewModelScope.launch {
            settingsStore.updateDefaultModel(model)
            _analyzerState.value = _analyzerState.value.copy(selectedModel = model)
            _snackbarEvents.emit("Default classifier set to ${model.shortName}.")
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { settingsStore.updateTheme(theme) }
    }

    fun setShowFirstTimeGuide(show: Boolean) {
        viewModelScope.launch { settingsStore.updateShowGuide(show) }
    }

    fun setVerifyBand(halfWidth: Double) {
        viewModelScope.launch { settingsStore.updateVerifyBand(halfWidth) }
    }

    fun retrainModels() {
        if (_isTraining.value) return
        initializeMlEngine(forceRetrain = true)
    }

    fun notifyMessage(msg: String) {
        viewModelScope.launch { _snackbarEvents.emit(msg) }
    }
}
