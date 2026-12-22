package com.clearmycraft.clearmyandroid.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.automation.CacheAutomationCoordinator
import com.clearmycraft.clearmyandroid.core.automation.CacheAutomationSessionState
import com.clearmycraft.clearmyandroid.core.automation.LowStorageThreshold
import com.clearmycraft.clearmyandroid.core.automation.PreviewScheduleSnapshot
import com.clearmycraft.clearmyandroid.core.automation.PreviewScheduleStore
import com.clearmycraft.clearmyandroid.core.automation.ScanScheduleCadence
import com.clearmycraft.clearmyandroid.core.demo.DemoRepository
import com.clearmycraft.clearmyandroid.core.model.AppSection
import com.clearmycraft.clearmyandroid.core.model.AppsFilterMode
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.CleanupItemSpec
import com.clearmycraft.clearmyandroid.core.model.PushSiteAuditRecord
import com.clearmycraft.clearmyandroid.core.model.QuarantineEntry
import com.clearmycraft.clearmyandroid.core.model.ScanProgress
import com.clearmycraft.clearmyandroid.core.model.ScanSnapshot
import com.clearmycraft.clearmyandroid.core.model.ShieldSubTab
import com.clearmycraft.clearmyandroid.core.model.SpaceLensSubTab
import com.clearmycraft.clearmyandroid.core.model.VaultSubTab
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters
import com.clearmycraft.clearmyandroid.core.privacy.ClipboardSanitizer
import com.clearmycraft.clearmyandroid.core.privacy.PrivacyScrubber
import com.clearmycraft.clearmyandroid.core.safety.CleanedHistoryItem
import com.clearmycraft.clearmyandroid.core.safety.CleanupHistoryStore
import com.clearmycraft.clearmyandroid.core.safety.CleanupSessionRecord
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import com.clearmycraft.clearmyandroid.core.safety.LastCopyGuard
import com.clearmycraft.clearmyandroid.core.scanner.AppManagerScanner
import com.clearmycraft.clearmyandroid.core.scanner.CorpseScanner
import com.clearmycraft.clearmyandroid.core.scanner.MediaDeclutterScanner
import com.clearmycraft.clearmyandroid.core.scanner.SmartCareScanner
import com.clearmycraft.clearmyandroid.core.scanner.SpaceLensScanner
import com.clearmycraft.clearmyandroid.core.scanner.StorageTrendStore
import com.clearmycraft.clearmyandroid.core.scanner.SystemStorageExplainer
import com.clearmycraft.clearmyandroid.core.shield.PushActionBridge
import com.clearmycraft.clearmyandroid.core.shield.PushAuditStore
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.localization.AppLanguage
import com.clearmycraft.clearmyandroid.localization.AppStrings
import com.clearmycraft.clearmyandroid.localization.LocaleStore
import com.clearmycraft.clearmyandroid.service.ScanSchedulerJobService
import com.clearmycraft.clearmyandroid.widget.ClearMyAppWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class InspectedPhotoState(
    val sourceUri: Uri?,
    val displayName: String,
    val inspection: PrivacyScrubber.MetadataInspection,
    val localizedDetectedFields: List<String> = inspection.detectedFields,
    val lastActionSummary: String? = null,
    val isDemoSample: Boolean = false,
    val lastStrippedBytes: Int? = null,
    val lastRawStrippedFields: List<String>? = null
) {
    fun relocalize(strings: AppStrings): InspectedPhotoState {
        val localizedFields = inspection.detectedFields.map { strings.localizeExifField(it) }
        val localizedSummary = when {
            isDemoSample && lastActionSummary != null -> strings.get(
                R.string.exif_summary_demo_ready_format,
                "exif_summary_demo_ready_format",
                ByteFormatter.format(inspection.metadataBytes.toLong())
            )
            lastStrippedBytes != null -> AndroidPlatformAdapters.formatExifScrubSummary(
                strippedByteCount = lastStrippedBytes,
                rawStrippedFields = lastRawStrippedFields.orEmpty(),
                strings = strings
            )
            else -> lastActionSummary
        }
        return copy(
            localizedDetectedFields = localizedFields,
            lastActionSummary = localizedSummary
        )
    }
}

data class MediaSqueezeUiSummary(
    val fileName: String,
    val beforeBytes: Long,
    val afterBytes: Long,
    val savedPercent: Int,
    val quarantineId: String
)

data class ClearMyUiState(
    val activeSection: AppSection = AppSection.SMART_CARE,
    val activeShieldSubTab: ShieldSubTab = ShieldSubTab.PUSH_SHIELD,
    val activeSpaceLensSubTab: SpaceLensSubTab = SpaceLensSubTab.FOLDER_TREE,
    val activeVaultSubTab: VaultSubTab = VaultSubTab.APPS,
    val activeAppsFilter: AppsFilterMode = AppsFilterMode.ALL,
    val isDemoMode: Boolean = false,
    val hasFullStorageAccess: Boolean = false,
    val hasPartialMediaAccess: Boolean = false,
    val isNotificationShieldEnabled: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val isCacheAccessibilityEnabled: Boolean = false,
    val isShizukuInstalled: Boolean = false,
    val experimentalCacheOptIn: Boolean = false,
    val cacheAutomationSession: CacheAutomationSessionState? = null,
    val scheduleConfig: PreviewScheduleSnapshot = PreviewScheduleSnapshot(),
    val autoSilenceScareware: Boolean = true,
    val pushAuditRecords: List<PushSiteAuditRecord> = emptyList(),
    val cleanupHistorySessions: List<CleanupSessionRecord> = emptyList(),
    val inspectedPhoto: InspectedPhotoState? = null,
    val lastSqueezeSummary: MediaSqueezeUiSummary? = null,
    val clipboardPreviewResult: ClipboardSanitizer.SanitizeResult? = null,
    val isScanning: Boolean = false,
    val scanProgress: ScanProgress? = null,
    val snapshot: ScanSnapshot? = null,
    val checkedItemIds: Set<String> = emptySet(),
    val selectedCategoryFilter: CleanupCategory? = null,
    val searchQuery: String = "",
    val spaceLensCurrentPath: String = "/storage/emulated/0",
    val quarantineEntries: List<QuarantineEntry> = emptyList(),
    val excludedPaths: Set<String> = emptySet(),
    val excludedPackages: Set<String> = emptySet(),
    val selectedLanguage: AppLanguage = AppLanguage.SYSTEM,
    val showLanguageDialog: Boolean = false,
    val statusBannerMessage: String? = null,
    val showSettingsSheet: Boolean = false
)

class ClearMyViewModel(application: Application) : AndroidViewModel(application) {

    private val exclusionStore = ExclusionStore(AndroidPlatformAdapters.exclusionsFile(application))
    private val quarantineManager = AndroidPlatformAdapters.trashManager(application)
    private val pushAuditStore = PushAuditStore(AndroidPlatformAdapters.pushAuditFile(application))
    private val scheduleStore = PreviewScheduleStore(AndroidPlatformAdapters.scheduleConfigFile(application))
    private val historyStore = CleanupHistoryStore(AndroidPlatformAdapters.cleanupHistoryFile(application))
    private val trendStore = StorageTrendStore(AndroidPlatformAdapters.storageTrendsFile(application))
    private val localeStore = LocaleStore(AndroidPlatformAdapters.localeConfigFile(application))

    private val demoQuarantine = mutableListOf<QuarantineEntry>()
    private val demoPushRecords = mutableListOf<PushSiteAuditRecord>()
    private val demoHistorySessions = mutableListOf<CleanupSessionRecord>()
    private var activeBannerBuilder: ((AppStrings) -> String)? = null

    private val _uiState = MutableStateFlow(ClearMyUiState())
    val uiState: StateFlow<ClearMyUiState> = _uiState.asStateFlow()

    init {
        refreshPermissionsAndStores()
        viewModelScope.launch {
            PushActionBridge.revision.collect {
                if (!_uiState.value.isDemoMode) {
                    refreshPushRecordsOnly()
                }
            }
        }
        viewModelScope.launch {
            CacheAutomationCoordinator.session.collect { sess ->
                _uiState.update { it.copy(cacheAutomationSession = sess) }
            }
        }
    }

    private fun activeStrings(language: AppLanguage = _uiState.value.selectedLanguage): AppStrings {
        return AppStrings.fromContext(getApplication(), language)
    }

    private fun buildBanner(builder: (AppStrings) -> String): String {
        activeBannerBuilder = builder
        return builder(activeStrings())
    }

    private fun clearBanner(): String? {
        activeBannerBuilder = null
        return null
    }

    fun applyLaunchIntent(forceDemo: Boolean) {
        refreshPermissionsAndStores()
        if (forceDemo) {
            setDemoMode(true)
        } else if (_uiState.value.hasFullStorageAccess || _uiState.value.hasPartialMediaAccess) {
            if (_uiState.value.snapshot == null && !_uiState.value.isScanning) {
                runScan()
            }
        }
    }

    fun refreshPermissionsAndStores() {
        val ctx = getApplication<Application>()
        val persistedLanguage = localeStore.read()
        val strings = activeStrings(persistedLanguage)

        val full = AndroidPlatformAdapters.hasFullStorageAccess(ctx)
        val partial = AndroidPlatformAdapters.hasPartialMediaAccess(ctx)
        val notifEnabled = AndroidPlatformAdapters.isNotificationListenerEnabled(ctx)
        val usageEnabled = AndroidPlatformAdapters.hasUsageStatsAccess(ctx)
        val a11yEnabled = AndroidPlatformAdapters.isCacheAccessibilityServiceEnabled(ctx)
        val shizuku = AndroidPlatformAdapters.isShizukuInstalled(ctx)

        val isDemo = _uiState.value.isDemoMode
        if (isDemo) {
            for (i in demoQuarantine.indices) {
                demoQuarantine[i] = demoQuarantine[i].relocalize(strings)
            }
            for (i in demoPushRecords.indices) {
                demoPushRecords[i] = demoPushRecords[i].relocalize(strings)
            }
            for (i in demoHistorySessions.indices) {
                demoHistorySessions[i] = demoHistorySessions[i].relocalize(strings)
            }
        }

        val trashEntries = if (isDemo) demoQuarantine.toList() else quarantineManager.listEntries(strings)
        val pushEntries = if (isDemo) {
            demoPushRecords.toList()
        } else {
            pushAuditStore.listRecords(PushActionBridge.availableUnsubscribeIds(), strings)
        }
        val historyEntries = if (isDemo) {
            demoHistorySessions.toList()
        } else {
            historyStore.listSessions(strings)
        }
        val autoSilence = if (isDemo) {
            _uiState.value.autoSilenceScareware
        } else {
            pushAuditStore.isAutoSilenceScarewareEnabled()
        }
        val sched = if (isDemo) {
            _uiState.value.scheduleConfig
        } else {
            scheduleStore.read()
        }

        _uiState.update { state ->
            state.copy(
                hasFullStorageAccess = full,
                hasPartialMediaAccess = partial,
                isNotificationShieldEnabled = notifEnabled,
                hasUsageStatsAccess = usageEnabled,
                isCacheAccessibilityEnabled = a11yEnabled,
                isShizukuInstalled = shizuku,
                scheduleConfig = sched,
                autoSilenceScareware = autoSilence,
                pushAuditRecords = pushEntries,
                cleanupHistorySessions = historyEntries,
                quarantineEntries = trashEntries,
                excludedPaths = exclusionStore.excludedPaths(),
                excludedPackages = exclusionStore.excludedPackages(),
                selectedLanguage = persistedLanguage,
                snapshot = state.snapshot?.let { relocalizeSnapshot(it, strings) },
                inspectedPhoto = state.inspectedPhoto?.relocalize(strings),
                scanProgress = state.scanProgress?.let { relocalizeScanProgress(it, strings) },
                statusBannerMessage = activeBannerBuilder?.invoke(strings) ?: state.statusBannerMessage
            )
        }
    }

    private fun refreshPushRecordsOnly() {
        val strings = activeStrings()
        _uiState.update { state ->
            state.copy(
                pushAuditRecords = pushAuditStore.listRecords(PushActionBridge.availableUnsubscribeIds(), strings),
                autoSilenceScareware = pushAuditStore.isAutoSilenceScarewareEnabled()
            )
        }
    }

    fun selectSection(section: AppSection) {
        _uiState.update { state ->
            state.copy(
                activeSection = section,
                selectedCategoryFilter = null,
                searchQuery = "",
                statusBannerMessage = clearBanner()
            )
        }
    }

    fun openTrashDirectly() {
        _uiState.update { state ->
            state.copy(
                activeSection = AppSection.VAULT,
                activeVaultSubTab = VaultSubTab.TRASH,
                searchQuery = "",
                statusBannerMessage = clearBanner()
            )
        }
    }

    fun selectShieldSubTab(subTab: ShieldSubTab) {
        _uiState.update { it.copy(activeShieldSubTab = subTab, statusBannerMessage = clearBanner()) }
    }

    fun selectSpaceLensSubTab(subTab: SpaceLensSubTab) {
        _uiState.update { it.copy(activeSpaceLensSubTab = subTab, statusBannerMessage = clearBanner()) }
    }

    fun selectVaultSubTab(subTab: VaultSubTab) {
        _uiState.update { it.copy(activeVaultSubTab = subTab, searchQuery = "", statusBannerMessage = clearBanner()) }
    }

    fun selectAppsFilter(filter: AppsFilterMode) {
        _uiState.update { it.copy(activeAppsFilter = filter) }
    }

    fun setExperimentalCacheOptIn(enabled: Boolean) {
        if (!enabled) {
            CacheAutomationCoordinator.cancelSession()
        }
        _uiState.update { it.copy(experimentalCacheOptIn = enabled) }
    }

    fun startExperimentalCacheSweep(onLaunchFirstSettingsIntent: (Intent) -> Unit) {
        val state = _uiState.value
        val topPackages = state.snapshot?.installedApps
            ?.take(5)
            ?.map { it.packageName }
            .orEmpty()
        if (topPackages.isEmpty()) return

        if (state.isDemoMode) {
            val count = topPackages.size
            val msg = buildBanner { s ->
                s.get(R.string.banner_demo_cache_sweep_format, "banner_demo_cache_sweep_format", count)
            }
            _uiState.update { it.copy(statusBannerMessage = msg) }
            return
        }

        val firstPkg = CacheAutomationCoordinator.startSession(topPackages) ?: return
        onLaunchFirstSettingsIntent(AndroidPlatformAdapters.appDetailsSettingsIntent(firstPkg))
    }

    fun stopExperimentalCacheSweep() {
        CacheAutomationCoordinator.cancelSession()
        val msg = buildBanner { s ->
            s.get(R.string.banner_stopped_cache_sweep, "banner_stopped_cache_sweep")
        }
        _uiState.update { it.copy(statusBannerMessage = msg) }
    }

    fun updatePreviewSchedule(cadence: ScanScheduleCadence, threshold: LowStorageThreshold) {
        val ctx = getApplication<Application>()
        if (_uiState.value.isDemoMode) {
            val msg = buildBanner { s ->
                s.get(
                    R.string.banner_schedule_demo_format,
                    "banner_schedule_demo_format",
                    s.cadenceLabel(cadence),
                    s.thresholdLabel(threshold)
                )
            }
            _uiState.update {
                it.copy(
                    scheduleConfig = it.scheduleConfig.copy(
                        cadence = cadence,
                        lowStorageThreshold = threshold
                    ),
                    statusBannerMessage = msg
                )
            }
            return
        }

        val updated = scheduleStore.updatePreferences(cadence, threshold)
        runCatching { ScanSchedulerJobService.syncSchedule(ctx, cadence) }
        ClearMyAppWidgetProvider.updateAllWidgets(ctx)
        val msg = buildBanner { s ->
            if (cadence == ScanScheduleCadence.OFF) {
                s.get(R.string.banner_schedule_off, "banner_schedule_off")
            } else {
                s.get(
                    R.string.banner_schedule_on_format,
                    "banner_schedule_on_format",
                    s.cadenceLabel(cadence),
                    s.thresholdLabel(threshold)
                )
            }
        }
        _uiState.update {
            it.copy(
                scheduleConfig = updated,
                statusBannerMessage = msg
            )
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleCategoryFilter(category: CleanupCategory?) {
        _uiState.update { state ->
            val next = if (state.selectedCategoryFilter == category) null else category
            state.copy(selectedCategoryFilter = next)
        }
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = visible) }
    }

    fun setLanguageDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showLanguageDialog = visible) }
    }

    fun setLanguage(language: AppLanguage) {
        val ctx = getApplication<Application>()
        localeStore.write(language)
        val strings = activeStrings(language)

        val isDemo = _uiState.value.isDemoMode
        if (isDemo) {
            for (i in demoQuarantine.indices) {
                demoQuarantine[i] = demoQuarantine[i].relocalize(strings)
            }
            for (i in demoPushRecords.indices) {
                demoPushRecords[i] = demoPushRecords[i].relocalize(strings)
            }
            for (i in demoHistorySessions.indices) {
                demoHistorySessions[i] = demoHistorySessions[i].relocalize(strings)
            }
        }

        val updatedQuarantine = if (isDemo) {
            demoQuarantine.toList()
        } else {
            quarantineManager.listEntries(strings)
        }
        val updatedPushRecords = if (isDemo) {
            demoPushRecords.toList()
        } else {
            pushAuditStore.listRecords(PushActionBridge.availableUnsubscribeIds(), strings)
        }
        val updatedHistory = if (isDemo) {
            demoHistorySessions.toList()
        } else {
            historyStore.listSessions(strings)
        }

        _uiState.update { cur ->
            cur.copy(
                selectedLanguage = language,
                showLanguageDialog = false,
                snapshot = cur.snapshot?.let { relocalizeSnapshot(it, strings) },
                quarantineEntries = updatedQuarantine,
                pushAuditRecords = updatedPushRecords,
                cleanupHistorySessions = updatedHistory,
                inspectedPhoto = cur.inspectedPhoto?.relocalize(strings),
                scanProgress = cur.scanProgress?.let { relocalizeScanProgress(it, strings) },
                statusBannerMessage = activeBannerBuilder?.invoke(strings)
            )
        }
        ClearMyAppWidgetProvider.updateAllWidgets(ctx)
    }

    fun dismissBannerMessage() {
        _uiState.update { it.copy(statusBannerMessage = clearBanner()) }
    }

    fun navigateSpaceLens(path: String) {
        _uiState.update { it.copy(spaceLensCurrentPath = path) }
    }

    fun setAutoSilenceScareware(enabled: Boolean) {
        if (!_uiState.value.isDemoMode) {
            pushAuditStore.setAutoSilenceScarewareEnabled(enabled)
        }
        val msg = buildBanner { s ->
            if (enabled) {
                s.get(R.string.banner_auto_silence_on, "banner_auto_silence_on")
            } else {
                s.get(R.string.banner_auto_silence_off, "banner_auto_silence_off")
            }
        }
        _uiState.update {
            it.copy(
                autoSilenceScareware = enabled,
                statusBannerMessage = msg
            )
        }
    }

    fun togglePushSiteMute(record: PushSiteAuditRecord, muted: Boolean) {
        val domain = record.domain
        val msg = buildBanner { s ->
            if (muted) {
                s.get(R.string.banner_site_muted_format, "banner_site_muted_format", domain)
            } else {
                s.get(R.string.banner_site_unmuted_format, "banner_site_unmuted_format", domain)
            }
        }
        if (_uiState.value.isDemoMode) {
            val idx = demoPushRecords.indexOfFirst { it.id == record.id }
            if (idx >= 0) {
                demoPushRecords[idx] = demoPushRecords[idx].copy(isAutoMuted = muted)
            }
            _uiState.update {
                it.copy(
                    pushAuditRecords = demoPushRecords.toList(),
                    statusBannerMessage = msg
                )
            }
        } else {
            pushAuditStore.setSiteAutoMuted(record.id, muted)
            refreshPushRecordsOnly()
            _uiState.update { it.copy(statusBannerMessage = msg) }
        }
    }

    fun invokeNativeUnsubscribe(record: PushSiteAuditRecord) {
        val domain = record.domain
        if (_uiState.value.isDemoMode) {
            demoPushRecords.removeAll { it.id == record.id }
            val msg = buildBanner { s ->
                s.get(R.string.banner_unsub_demo_format, "banner_unsub_demo_format", domain)
            }
            _uiState.update {
                it.copy(
                    pushAuditRecords = demoPushRecords.toList(),
                    statusBannerMessage = msg
                )
            }
            return
        }

        val triggered = PushActionBridge.triggerUnsubscribe(record.id)
        if (triggered) {
            pushAuditStore.setSiteAutoMuted(record.id, true)
            refreshPushRecordsOnly()
            val msg = buildBanner { s ->
                s.get(R.string.banner_unsub_sent_format, "banner_unsub_sent_format", domain)
            }
            _uiState.update { it.copy(statusBannerMessage = msg) }
        } else {
            val msg = buildBanner { s ->
                s.get(R.string.banner_unsub_expired_format, "banner_unsub_expired_format", domain)
            }
            _uiState.update { it.copy(statusBannerMessage = msg) }
        }
    }

    fun inspectSelectedPhoto(uri: Uri) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val strings = activeStrings()
            val outcome = withContext(Dispatchers.IO) {
                AndroidPlatformAdapters.inspectImageUriMetadata(ctx, uri, strings)
            }
            outcome.fold(
                onSuccess = { (name, inspection) ->
                    _uiState.update {
                        it.copy(
                            inspectedPhoto = InspectedPhotoState(
                                sourceUri = uri,
                                displayName = name,
                                inspection = inspection,
                                localizedDetectedFields = inspection.detectedFields.map { f ->
                                    strings.localizeExifField(f)
                                }
                            )
                        )
                    }
                },
                onFailure = { err ->
                    val detail = err.message.orEmpty()
                    val msg = buildBanner { s ->
                        s.get(R.string.banner_inspect_photo_failed_format, "banner_inspect_photo_failed_format", detail)
                    }
                    _uiState.update { it.copy(statusBannerMessage = msg) }
                }
            )
        }
    }

    fun simulateDemoPhotoScrub() {
        val strings = activeStrings()
        val rawFields = listOf(
            "GPS Coordinates",
            "Device Make & Model",
            "Camera Serial / Lens Info",
            "Capture Timestamp",
            "XMP Container Metadata"
        )
        val metadataBytes = 38_420
        val inspection = PrivacyScrubber.MetadataInspection(
            format = PrivacyScrubber.ImageContainerFormat.JPEG,
            hasExif = true,
            hasGps = true,
            hasXmpOrIptc = true,
            metadataBytes = metadataBytes,
            detectedFields = rawFields
        )
        val msg = buildBanner { s ->
            s.get(R.string.banner_demo_exif_scrub, "banner_demo_exif_scrub")
        }
        _uiState.update {
            it.copy(
                inspectedPhoto = InspectedPhotoState(
                    sourceUri = null,
                    displayName = "PXL_20261108_HomeLocation.jpg",
                    inspection = inspection,
                    localizedDetectedFields = rawFields.map { f -> strings.localizeExifField(f) },
                    lastActionSummary = strings.get(
                        R.string.exif_summary_demo_ready_format,
                        "exif_summary_demo_ready_format",
                        ByteFormatter.format(metadataBytes.toLong())
                    ),
                    isDemoSample = true
                ),
                statusBannerMessage = msg
            )
        }
    }

    fun scrubInspectedPhotoAndBuildChooser(onChooserReady: (Intent) -> Unit) {
        val current = _uiState.value.inspectedPhoto ?: return
        val uri = current.sourceUri
        if (uri == null) {
            simulateDemoPhotoScrub()
            return
        }
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val strings = activeStrings()
            val outcome = withContext(Dispatchers.IO) {
                AndroidPlatformAdapters.scrubImageUriToShareOutcome(ctx, uri, strings)
            }
            outcome.fold(
                onSuccess = { res ->
                    val msg = buildBanner { s ->
                        AndroidPlatformAdapters.formatExifScrubSummary(
                            strippedByteCount = res.strippedByteCount,
                            rawStrippedFields = res.rawStrippedFields,
                            strings = s
                        )
                    }
                    _uiState.update {
                        it.copy(
                            inspectedPhoto = current.copy(
                                lastActionSummary = res.summary,
                                lastStrippedBytes = res.strippedByteCount,
                                lastRawStrippedFields = res.rawStrippedFields
                            ).relocalize(activeStrings()),
                            statusBannerMessage = msg
                        )
                    }
                    onChooserReady(res.chooserIntent)
                },
                onFailure = { err ->
                    val detail = err.message.orEmpty()
                    val msg = buildBanner { s ->
                        s.get(R.string.banner_exif_scrub_failed_format, "banner_exif_scrub_failed_format", detail)
                    }
                    _uiState.update { it.copy(statusBannerMessage = msg) }
                }
            )
        }
    }

    fun squeezeSelectedPhoto(uri: Uri) {
        // Demo mode never touches a real photo.
        if (_uiState.value.isDemoMode) {
            simulateDemoPhotoSqueeze()
            return
        }
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val strings = activeStrings()
            val res = withContext(Dispatchers.IO) {
                AndroidPlatformAdapters.squeezePhotoFromUri(
                    context = ctx,
                    sourceUri = uri,
                    quarantineManager = quarantineManager,
                    preferWebp = true,
                    strings = strings
                )
            }
            res.fold(
                onSuccess = { sq ->
                    val name = sq.outputFile.name
                    val beforeTxt = ByteFormatter.format(sq.beforeBytes)
                    val afterTxt = ByteFormatter.format(sq.afterBytes)
                    val pct = sq.savedPercent
                    val msg = buildBanner { s ->
                        s.get(
                            R.string.banner_squeezed_photo_format,
                            "banner_squeezed_photo_format",
                            name,
                            beforeTxt,
                            afterTxt,
                            pct
                        )
                    }
                    _uiState.update { cur ->
                        cur.copy(
                            lastSqueezeSummary = MediaSqueezeUiSummary(
                                fileName = name,
                                beforeBytes = sq.beforeBytes,
                                afterBytes = sq.afterBytes,
                                savedPercent = pct,
                                quarantineId = sq.quarantineEntryId
                            ),
                            quarantineEntries = quarantineManager.listEntries(activeStrings()),
                            statusBannerMessage = msg
                        )
                    }
                },
                onFailure = { err ->
                    val detail = err.message.orEmpty()
                    val msg = buildBanner { s ->
                        s.get(R.string.banner_squeezer_error_format, "banner_squeezer_error_format", detail)
                    }
                    _uiState.update { it.copy(statusBannerMessage = msg) }
                }
            )
        }
    }

    fun simulateDemoPhotoSqueeze() {
        val strings = activeStrings()
        val before = 12_800_000L
        val after = 2_180_000L
        val origName = "PXL_20261110_Panorama_48MP.jpg"
        val qId = "demo-squeeze-${UUID.randomUUID().toString().take(6)}"
        val qEntry = QuarantineEntry(
            id = qId,
            quarantinedFileName = "${qId}_$origName",
            originalPath = "/storage/emulated/0/DCIM/Camera/$origName",
            title = strings.get(R.string.squeezer_original_title_format, "squeezer_original_title_format", origName),
            categoryName = strings.get(R.string.quarantine_cat_squeezer_original, "quarantine_cat_squeezer_original"),
            sizeBytes = before,
            quarantinedAtEpochMs = System.currentTimeMillis(),
            isDirectory = false,
            categoryKey = "SQUEEZER_ORIGINAL",
            squeezeOriginalFileName = origName
        )
        demoQuarantine.add(0, qEntry)
        val msg = buildBanner { s ->
            s.get(R.string.banner_demo_squeezed, "banner_demo_squeezed")
        }
        _uiState.update {
            it.copy(
                lastSqueezeSummary = MediaSqueezeUiSummary(
                    fileName = "PXL_20261110_Panorama_48MP.webp",
                    beforeBytes = before,
                    afterBytes = after,
                    savedPercent = 83,
                    quarantineId = qId
                ),
                quarantineEntries = demoQuarantine.toList(),
                statusBannerMessage = msg
            )
        }
    }

    fun sanitizeSystemClipboard() {
        val ctx = getApplication<Application>()
        if (_uiState.value.isDemoMode) {
            val sample = "https://example.org/deals/phone-case?id=482&utm_source=newsletter&utm_campaign=fall_promo&fbclid=IwAR9x812abc&igshid=MzRlODBi#specs"
            val res = ClipboardSanitizer.sanitizeText(sample)
            val stripped = res.removedParameters.joinToString(", ")
            val msg = buildBanner { s ->
                s.get(R.string.banner_clipboard_sanitized_format, "banner_clipboard_sanitized_format", stripped)
            }
            _uiState.update {
                it.copy(
                    clipboardPreviewResult = res,
                    statusBannerMessage = msg
                )
            }
            return
        }

        val res = AndroidPlatformAdapters.sanitizeClipboard(ctx, activeStrings())
        if (res == null) {
            val msg = buildBanner { s ->
                s.get(R.string.banner_clipboard_empty, "banner_clipboard_empty")
            }
            _uiState.update { it.copy(statusBannerMessage = msg) }
        } else if (!res.wasModified) {
            val msg = buildBanner { s ->
                s.get(R.string.banner_clipboard_already_clean, "banner_clipboard_already_clean")
            }
            _uiState.update {
                it.copy(
                    clipboardPreviewResult = res,
                    statusBannerMessage = msg
                )
            }
        } else {
            val stripped = res.removedParameters.joinToString(", ")
            val msg = buildBanner { s ->
                s.get(R.string.banner_clipboard_sanitized_format, "banner_clipboard_sanitized_format", stripped)
            }
            _uiState.update {
                it.copy(
                    clipboardPreviewResult = res,
                    statusBannerMessage = msg
                )
            }
        }
    }

    fun sanitizeCustomText(input: String) {
        val res = ClipboardSanitizer.sanitizeText(input)
        _uiState.update { it.copy(clipboardPreviewResult = res) }
    }

    fun wipeSystemClipboard() {
        val ctx = getApplication<Application>()
        val ok = if (_uiState.value.isDemoMode) true else AndroidPlatformAdapters.wipeClipboard(ctx)
        val msg = buildBanner { s ->
            if (ok) {
                s.get(R.string.banner_clipboard_wiped, "banner_clipboard_wiped")
            } else {
                s.get(R.string.banner_clipboard_unavailable, "banner_clipboard_unavailable")
            }
        }
        _uiState.update {
            it.copy(
                clipboardPreviewResult = null,
                statusBannerMessage = msg
            )
        }
    }

    fun exportCleanupHistoryLog(onChooserReady: (Intent) -> Unit) {
        val ctx = getApplication<Application>()
        val strings = activeStrings()
        val state = _uiState.value
        val activeIds = state.quarantineEntries.map { it.id }.toSet()
        val textLog = historyStore.formatPlainTextLog(
            sessions = state.cleanupHistorySessions,
            activeQuarantineIds = activeIds,
            strings = strings
        )
        AndroidPlatformAdapters.exportCleanupLogShareIntent(ctx, textLog, strings).fold(
            onSuccess = { chooser -> onChooserReady(chooser) },
            onFailure = { err ->
                val detail = err.message.orEmpty()
                val msg = buildBanner { s ->
                    s.get(R.string.banner_export_failed_format, "banner_export_failed_format", detail)
                }
                _uiState.update { it.copy(statusBannerMessage = msg) }
            }
        )
    }

    fun restoreHistorySession(session: CleanupSessionRecord) {
        val state = _uiState.value
        val activeMap = state.quarantineEntries.associateBy { it.id }
        val restorableEntries = session.items.mapNotNull { activeMap[it.quarantineId] }
        if (restorableEntries.isEmpty()) {
            val msg = buildBanner { s ->
                s.get(R.string.banner_session_already_restored, "banner_session_already_restored")
            }
            _uiState.update { it.copy(statusBannerMessage = msg) }
            return
        }

        if (state.isDemoMode) {
            val restoreIds = restorableEntries.map { it.id }.toSet()
            demoQuarantine.removeAll { it.id in restoreIds }
            val count = restorableEntries.size
            val msg = buildBanner { s ->
                s.get(
                    R.string.banner_session_restored_format,
                    "banner_session_restored_format",
                    count,
                    s.localizePersistedSectionTitle(session.sectionTitle, session.sectionKey)
                )
            }
            _uiState.update {
                it.copy(
                    quarantineEntries = demoQuarantine.toList(),
                    statusBannerMessage = msg
                )
            }
            return
        }

        viewModelScope.launch {
            var restoredCount = 0
            withContext(Dispatchers.IO) {
                for (entry in restorableEntries) {
                    if (quarantineManager.restore(entry.id).isSuccess) {
                        restoredCount++
                    }
                }
            }
            val msg = buildBanner { s ->
                s.get(
                    R.string.banner_session_restored_format,
                    "banner_session_restored_format",
                    restoredCount,
                    s.localizePersistedSectionTitle(session.sectionTitle, session.sectionKey)
                )
            }
            _uiState.update {
                it.copy(
                    quarantineEntries = quarantineManager.listEntries(activeStrings()),
                    statusBannerMessage = msg
                )
            }
        }
    }

    fun setDemoMode(enabled: Boolean) {
        val strings = activeStrings()
        if (enabled) {
            demoQuarantine.clear()
            demoQuarantine.addAll(DemoRepository.initialQuarantineEntries(strings = strings))
            demoPushRecords.clear()
            demoPushRecords.addAll(DemoRepository.initialPushAuditRecords(strings = strings))
            demoHistorySessions.clear()
            demoHistorySessions.addAll(DemoRepository.initialCleanupHistorySessions(strings = strings))
            val demoSnap = DemoRepository.buildSnapshot(strings = strings)
            val defaults = demoSnap.allCleanupItems
                .filter { it.checkedByDefault }
                .map { it.id }
                .toSet()
            val msg = buildBanner { s ->
                s.get(R.string.banner_demo_mode_active, "banner_demo_mode_active")
            }
            _uiState.update { state ->
                state.copy(
                    isDemoMode = true,
                    isScanning = false,
                    scanProgress = null,
                    snapshot = demoSnap,
                    checkedItemIds = defaults,
                    scheduleConfig = PreviewScheduleSnapshot(
                        cadence = ScanScheduleCadence.DAILY,
                        lowStorageThreshold = LowStorageThreshold.GB_10,
                        lastPreviewReclaimableBytes = defaults.sumOf { id ->
                            demoSnap.allCleanupItems.firstOrNull { it.id == id }?.sizeBytes ?: 0L
                        },
                        lastFreeBytes = demoSnap.storageOverview.freeBytes,
                        lastTotalBytes = demoSnap.storageOverview.totalBytes,
                        lastRunEpochMs = System.currentTimeMillis() - 3_600_000L * 4
                    ),
                    pushAuditRecords = demoPushRecords.toList(),
                    cleanupHistorySessions = demoHistorySessions.toList(),
                    spaceLensCurrentPath = demoSnap.spaceRoot.path,
                    quarantineEntries = demoQuarantine.toList(),
                    statusBannerMessage = msg
                )
            }
        } else {
            val msg = buildBanner { s ->
                s.get(R.string.banner_live_mode_active, "banner_live_mode_active")
            }
            _uiState.update { state ->
                state.copy(
                    isDemoMode = false,
                    snapshot = null,
                    checkedItemIds = emptySet(),
                    inspectedPhoto = null,
                    lastSqueezeSummary = null,
                    clipboardPreviewResult = null,
                    scheduleConfig = scheduleStore.read(),
                    quarantineEntries = quarantineManager.listEntries(strings),
                    cleanupHistorySessions = historyStore.listSessions(strings),
                    pushAuditRecords = pushAuditStore.listRecords(PushActionBridge.availableUnsubscribeIds(), strings),
                    statusBannerMessage = msg
                )
            }
            refreshPermissionsAndStores()
            if (_uiState.value.hasFullStorageAccess || _uiState.value.hasPartialMediaAccess) {
                runScan()
            }
        }
    }

    fun runScan() {
        if (_uiState.value.isScanning) return

        if (_uiState.value.isDemoMode) {
            viewModelScope.launch {
                val stageSpecs = listOf(
                    Triple("scan_stage_demo_care", "Download/", 0.22f),
                    Triple("scan_stage_demo_shield", "PackageManager", 0.48f),
                    Triple("scan_stage_demo_declutter", "DCIM & Android/media", 0.76f),
                    Triple("scan_stage_demo_lens", "/storage/emulated/0", 0.94f)
                )
                _uiState.update { it.copy(isScanning = true, statusBannerMessage = clearBanner()) }
                for ((key, path, frac) in stageSpecs) {
                    val s = activeStrings()
                    _uiState.update {
                        it.copy(scanProgress = buildStageProgress(key, path, frac, s))
                    }
                    delay(150L)
                }
                val s = activeStrings()
                val snap = DemoRepository.buildSnapshot(strings = s)
                val defaults = snap.allCleanupItems.filter { it.checkedByDefault }.map { it.id }.toSet()
                _uiState.update { state ->
                    state.copy(
                        isScanning = false,
                        scanProgress = null,
                        snapshot = snap,
                        checkedItemIds = defaults,
                        spaceLensCurrentPath = snap.spaceRoot.path,
                        quarantineEntries = demoQuarantine.map { q -> q.relocalize(s) }
                    )
                }
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanning = true,
                    scanProgress = buildStageProgress("scan_stage_preparing", "/storage/emulated/0", 0.08f, activeStrings()),
                    statusBannerMessage = clearBanner()
                )
            }

            val snapshot = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val strings = activeStrings()
                val root = AndroidPlatformAdapters.sharedStorageRoot()
                val apkReader = AndroidPlatformAdapters.apkMetadataReader(ctx)
                val pkgProvider = AndroidPlatformAdapters.installedPackagesProvider(ctx)

                _uiState.update {
                    it.copy(scanProgress = buildStageProgress("scan_stage_smart_care", root.absolutePath, 0.18f, activeStrings()))
                }
                val smartScanner = SmartCareScanner(apkReader, pkgProvider, exclusionStore, strings)
                val baseSmartItems = smartScanner.scan(
                    root,
                    seesAllFiles = AndroidPlatformAdapters.hasFullStorageAccess(getApplication())
                )

                _uiState.update {
                    it.copy(scanProgress = buildStageProgress("scan_stage_corpse_bugs", "Android/media", 0.38f, activeStrings()))
                }
                val corpseItems = CorpseScanner(pkgProvider, exclusionStore, strings).scan(root)
                val explainer = SystemStorageExplainer(strings = strings)
                val (bugFindings, trashedOrphanItems) = explainer.detectKnownStorageBugs(root)

                _uiState.update {
                    it.copy(scanProgress = buildStageProgress("scan_stage_shield", "PackageManager", 0.56f, activeStrings()))
                }
                val webApks = AndroidPlatformAdapters.scanInstalledWebApks(ctx, strings)
                val (adwareSuspects, popupTimeline) = AndroidPlatformAdapters.scanAdwareAndPopupTimeline(
                    context = ctx,
                    strings = strings
                )

                _uiState.update {
                    it.copy(scanProgress = buildStageProgress("scan_stage_declutter", "DCIM & Media", 0.76f, activeStrings()))
                }
                val declutterItems = MediaDeclutterScanner(
                    exclusionStore = exclusionStore,
                    strings = strings
                ).scan(root)

                _uiState.update {
                    it.copy(scanProgress = buildStageProgress("scan_stage_space_lens", root.absolutePath, 0.92f, activeStrings()))
                }
                val spaceTree = SpaceLensScanner(strings = strings).scan(root)
                val apps = AppManagerScanner(pkgProvider).scan(root)
                val overview = AndroidPlatformAdapters.readStorageOverview(root)
                val trendReport = trendStore.recordAndComputeTrend(overview.usedBytes, spaceTree)

                val mergedSmart = (corpseItems + baseSmartItems + trashedOrphanItems)
                    .distinctBy { it.path }
                    .sortedByDescending { it.sizeBytes }

                val systemBuckets = explainer.explainOtherAndSystem(
                    storageOverview = overview,
                    mappedSharedStorageBytes = spaceTree.sizeBytes,
                    installedAppsApkBytes = apps.sumOf { it.apkSizeBytes },
                    corpseBytes = corpseItems.sumOf { it.sizeBytes },
                    messagingBytes = declutterItems.filter { it.category == CleanupCategory.MESSAGING_MEDIA }.sumOf { it.sizeBytes },
                    thumbnailAndTrashedBytes = mergedSmart.filter { it.category == CleanupCategory.EXPENDABLE_JUNK }.sumOf { it.sizeBytes }
                )

                val previewReclaimable = (mergedSmart + declutterItems)
                    .filter { it.checkedByDefault }
                    .sumOf { it.sizeBytes }
                scheduleStore.recordPreviewResult(
                    reclaimableBytes = previewReclaimable,
                    freeBytes = overview.freeBytes,
                    totalBytes = overview.totalBytes
                )
                ClearMyAppWidgetProvider.updateAllWidgets(ctx)

                val latestStrings = activeStrings()
                relocalizeSnapshot(
                    ScanSnapshot(
                        smartCareItems = mergedSmart,
                        declutterItems = declutterItems,
                        spaceRoot = spaceTree,
                        installedApps = apps,
                        webApks = webApks,
                        adwareSuspects = adwareSuspects,
                        recentPopupTimeline = popupTimeline,
                        systemBuckets = systemBuckets,
                        storageBugs = bugFindings,
                        storageTrend = trendReport,
                        storageOverview = overview,
                        scannedAtEpochMs = System.currentTimeMillis(),
                        isDemoMode = false
                    ),
                    latestStrings
                )
            }

            val defaultChecked = snapshot.allCleanupItems
                .filter { it.checkedByDefault }
                .map { it.id }
                .toSet()

            val currentStrings = activeStrings()
            _uiState.update { state ->
                state.copy(
                    isScanning = false,
                    scanProgress = null,
                    snapshot = snapshot,
                    checkedItemIds = defaultChecked,
                    scheduleConfig = scheduleStore.read(),
                    spaceLensCurrentPath = snapshot.spaceRoot.path,
                    quarantineEntries = quarantineManager.listEntries(currentStrings),
                    cleanupHistorySessions = historyStore.listSessions(currentStrings),
                    pushAuditRecords = pushAuditStore.listRecords(PushActionBridge.availableUnsubscribeIds(), currentStrings)
                )
            }
        }
    }

    fun toggleItemChecked(itemId: String) {
        _uiState.update { state ->
            val updated = state.checkedItemIds.toMutableSet()
            if (!updated.add(itemId)) {
                updated.remove(itemId)
            }
            state.copy(checkedItemIds = updated)
        }
    }

    fun excludeItem(item: CleanupItem) {
        if (!_uiState.value.isDemoMode) {
            exclusionStore.addPath(item.path)
            item.associatedPackage?.let { exclusionStore.addPackage(it) }
        }
        val msg = buildBanner { s ->
            val localizedTitle = item.relocalize(s).title
            s.get(R.string.banner_excluded_item_format, "banner_excluded_item_format", localizedTitle)
        }
        _uiState.update { state ->
            val snap = state.snapshot
            val updatedSnap = snap?.copy(
                smartCareItems = snap.smartCareItems.filterNot { it.id == item.id },
                declutterItems = snap.declutterItems.filterNot { it.id == item.id }
            )
            state.copy(
                snapshot = updatedSnap,
                checkedItemIds = state.checkedItemIds - item.id,
                excludedPaths = if (state.isDemoMode) state.excludedPaths + item.path else exclusionStore.excludedPaths(),
                excludedPackages = if (state.isDemoMode) {
                    state.excludedPackages + setOfNotNull(item.associatedPackage)
                } else {
                    exclusionStore.excludedPackages()
                },
                statusBannerMessage = msg
            )
        }
    }

    fun addManualPathExclusion(path: String) {
        val clean = path.trim()
        if (clean.isBlank()) return
        if (_uiState.value.isDemoMode) {
            _uiState.update { it.copy(excludedPaths = it.excludedPaths + clean) }
            return
        }
        exclusionStore.addPath(clean)
        _uiState.update {
            it.copy(excludedPaths = exclusionStore.excludedPaths())
        }
    }

    fun removePathExclusion(path: String) {
        if (!_uiState.value.isDemoMode) exclusionStore.removePath(path)
        _uiState.update { it.copy(excludedPaths = it.excludedPaths - path) }
    }

    fun removePackageExclusion(pkg: String) {
        if (!_uiState.value.isDemoMode) exclusionStore.removePackage(pkg)
        _uiState.update { it.copy(excludedPackages = it.excludedPackages - pkg) }
    }

    fun quarantineSelectedForSection(section: AppSection) {
        val state = _uiState.value
        val snap = state.snapshot ?: return
        val candidates = when (section) {
            AppSection.SMART_CARE -> snap.smartCareItems
            AppSection.DECLUTTER -> snap.declutterItems
            else -> emptyList()
        }.filter { it.id in state.checkedItemIds }
            .let { selected -> LastCopyGuard.keepLastCopies(selected, snap.allCleanupItems) }
            .filterNot { !state.isDemoMode && exclusionStore.protects(it.path, it.associatedPackage) }

        if (candidates.isEmpty()) return

        val strings = activeStrings()

        if (state.isDemoMode) {
            val now = System.currentTimeMillis()
            val addedEntries = candidates.map { item ->
                val mediaCorpseLabel = (item.localizationSpec as? CleanupItemSpec.MediaCorpse)?.appLabel
                QuarantineEntry(
                    id = "demo-q-${UUID.randomUUID().toString().take(8)}",
                    quarantinedFileName = item.title,
                    originalPath = item.path,
                    title = item.title,
                    categoryName = strings.categoryTitle(item.category),
                    sizeBytes = item.sizeBytes,
                    quarantinedAtEpochMs = now,
                    isDirectory = item.isDirectory,
                    categoryKey = item.category.name,
                    leftoverAppLabel = mediaCorpseLabel
                )
            }
            demoQuarantine.addAll(0, addedEntries)
            val freedBytes = candidates.sumOf { it.sizeBytes }
            val sessionRec = CleanupSessionRecord(
                sessionId = "demo-sess-${UUID.randomUUID().toString().take(6)}",
                timestampEpochMs = now,
                sectionTitle = strings.sectionHistoryTitle(section),
                totalBytes = freedBytes,
                sectionKey = section.name,
                items = addedEntries.map { qe ->
                    CleanedHistoryItem(qe.id, qe.originalPath, qe.title, qe.sizeBytes, qe.leftoverAppLabel)
                }
            )
            demoHistorySessions.add(0, sessionRec)
            val removedIds = candidates.map { it.id }.toSet()
            val count = candidates.size
            val formattedBytes = ByteFormatter.format(freedBytes)
            val msg = buildBanner { s ->
                s.get(
                    R.string.banner_moved_to_trash_history_format,
                    "banner_moved_to_trash_history_format",
                    count,
                    formattedBytes
                )
            }
            _uiState.update { cur ->
                cur.copy(
                    snapshot = snap.copy(
                        smartCareItems = snap.smartCareItems.filterNot { it.id in removedIds },
                        declutterItems = snap.declutterItems.filterNot { it.id in removedIds }
                    ),
                    checkedItemIds = cur.checkedItemIds - removedIds,
                    quarantineEntries = demoQuarantine.toList(),
                    cleanupHistorySessions = demoHistorySessions.toList(),
                    statusBannerMessage = msg
                )
            }
            return
        }

        viewModelScope.launch {
            val movedIds = mutableSetOf<String>()
            val historyItems = mutableListOf<CleanedHistoryItem>()
            var movedBytes = 0L
            withContext(Dispatchers.IO) {
                val bgStrings = activeStrings()
                for (item in candidates) {
                    val result = quarantineManager.quarantine(item, strings = bgStrings)
                    val entry = result.getOrNull()
                    if (entry != null) {
                        movedIds += item.id
                        movedBytes += item.sizeBytes
                        historyItems += CleanedHistoryItem(
                            quarantineId = entry.id,
                            originalPath = entry.originalPath,
                            title = entry.title,
                            sizeBytes = entry.sizeBytes
                        )
                    }
                }
                if (historyItems.isNotEmpty()) {
                    historyStore.recordSession(
                        CleanupSessionRecord(
                            sessionId = UUID.randomUUID().toString().take(10),
                            timestampEpochMs = System.currentTimeMillis(),
                            sectionTitle = bgStrings.sectionHistoryTitle(section),
                            totalBytes = movedBytes,
                            items = historyItems,
                            sectionKey = section.name
                        )
                    )
                }
            }
            val currentStrings = activeStrings()
            val count = movedIds.size
            val formattedBytes = ByteFormatter.format(movedBytes)
            val msg = buildBanner { s ->
                if (count > 0) {
                    s.get(R.string.banner_moved_to_trash_format, "banner_moved_to_trash_format", count, formattedBytes)
                } else {
                    s.get(R.string.banner_move_failed_permission, "banner_move_failed_permission")
                }
            }
            _uiState.update { cur ->
                val currentSnap = cur.snapshot
                cur.copy(
                    snapshot = currentSnap?.copy(
                        smartCareItems = currentSnap.smartCareItems.filterNot { it.id in movedIds },
                        declutterItems = currentSnap.declutterItems.filterNot { it.id in movedIds }
                    ),
                    checkedItemIds = cur.checkedItemIds - movedIds,
                    quarantineEntries = quarantineManager.listEntries(currentStrings),
                    cleanupHistorySessions = historyStore.listSessions(currentStrings),
                    statusBannerMessage = msg
                )
            }
        }
    }

    fun restoreFromTrash(entry: QuarantineEntry) {
        if (_uiState.value.isDemoMode) {
            demoQuarantine.removeAll { it.id == entry.id }
            val shortDest = ByteFormatter.shortenPath(entry.originalPath)
            val msg = buildBanner { s ->
                s.get(
                    R.string.banner_restored_item_format,
                    "banner_restored_item_format",
                    entry.relocalize(s).title,
                    shortDest
                )
            }
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = demoQuarantine.toList(),
                    statusBannerMessage = msg
                )
            }
            return
        }

        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { quarantineManager.restore(entry.id) }
            val msg = buildBanner { s ->
                res.fold(
                    onSuccess = { restoredFile ->
                        s.get(
                            R.string.banner_restored_item_format,
                            "banner_restored_item_format",
                            entry.relocalize(s).title,
                            ByteFormatter.shortenPath(restoredFile.absolutePath)
                        )
                    },
                    onFailure = { err ->
                        s.get(
                            R.string.banner_restore_failed_format,
                            "banner_restore_failed_format",
                            err.message.orEmpty()
                        )
                    }
                )
            }
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = quarantineManager.listEntries(activeStrings()),
                    statusBannerMessage = msg
                )
            }
        }
    }

    fun deleteQuarantineEntryPermanently(entry: QuarantineEntry) {
        if (_uiState.value.isDemoMode) {
            demoQuarantine.removeAll { it.id == entry.id }
            val formattedBytes = ByteFormatter.format(entry.sizeBytes)
            val msg = buildBanner { s ->
                s.get(
                    R.string.banner_deleted_item_size_format,
                    "banner_deleted_item_size_format",
                    entry.relocalize(s).title,
                    formattedBytes
                )
            }
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = demoQuarantine.toList(),
                    statusBannerMessage = msg
                )
            }
            return
        }

        viewModelScope.launch {
            withContext(Dispatchers.IO) { quarantineManager.deletePermanently(entry.id) }
            val msg = buildBanner { s ->
                s.get(
                    R.string.banner_deleted_item_format,
                    "banner_deleted_item_format",
                    entry.relocalize(s).title
                )
            }
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = quarantineManager.listEntries(activeStrings()),
                    statusBannerMessage = msg
                )
            }
        }
    }

    fun emptyTrash() {
        if (_uiState.value.isDemoMode) {
            val freed = demoQuarantine.sumOf { it.sizeBytes }
            demoQuarantine.clear()
            val formattedFreed = ByteFormatter.format(freed)
            val msg = buildBanner { s ->
                s.get(R.string.banner_emptied_trash_format, "banner_emptied_trash_format", formattedFreed)
            }
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = emptyList(),
                    statusBannerMessage = msg
                )
            }
            return
        }

        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) { quarantineManager.emptyTrash() }
            val formattedFreed = ByteFormatter.format(freed)
            val msg = buildBanner { s ->
                s.get(R.string.banner_emptied_trash_format, "banner_emptied_trash_format", formattedFreed)
            }
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = quarantineManager.listEntries(activeStrings()),
                    statusBannerMessage = msg
                )
            }
        }
    }

    companion object {
        private fun buildStageProgress(
            stageKey: String,
            currentPath: String,
            fraction: Float,
            strings: AppStrings
        ): ScanProgress {
            return ScanProgress(
                stageTitle = resolveStageTitle(stageKey, strings),
                currentPath = currentPath,
                fraction = fraction,
                stageKey = stageKey
            )
        }

        fun relocalizeScanProgress(progress: ScanProgress, strings: AppStrings): ScanProgress {
            val key = progress.stageKey ?: return progress
            return progress.copy(stageTitle = resolveStageTitle(key, strings))
        }

        private fun resolveStageTitle(stageKey: String, strings: AppStrings): String = when (stageKey) {
            "scan_stage_preparing" -> strings.get(R.string.scan_stage_preparing, "scan_stage_preparing")
            "scan_stage_smart_care" -> strings.get(R.string.scan_stage_smart_care, "scan_stage_smart_care")
            "scan_stage_corpse_bugs" -> strings.get(R.string.scan_stage_corpse_bugs, "scan_stage_corpse_bugs")
            "scan_stage_shield" -> strings.get(R.string.scan_stage_shield, "scan_stage_shield")
            "scan_stage_declutter" -> strings.get(R.string.scan_stage_declutter, "scan_stage_declutter")
            "scan_stage_space_lens" -> strings.get(R.string.scan_stage_space_lens, "scan_stage_space_lens")
            "scan_stage_demo_care" -> strings.get(R.string.scan_stage_demo_care, "scan_stage_demo_care")
            "scan_stage_demo_shield" -> strings.get(R.string.scan_stage_demo_shield, "scan_stage_demo_shield")
            "scan_stage_demo_declutter" -> strings.get(R.string.scan_stage_demo_declutter, "scan_stage_demo_declutter")
            "scan_stage_demo_lens" -> strings.get(R.string.scan_stage_demo_lens, "scan_stage_demo_lens")
            else -> progressFallback(stageKey, strings)
        }

        private fun progressFallback(key: String, strings: AppStrings): String {
            return strings.get(R.string.scanning_storage_default, "scanning_storage_default")
        }

        /**
         * Re-localizes an entire [ScanSnapshot] in memory across any [AppStrings] language
         * without requiring disk I/O or resetting user selection state.
         */
        fun relocalizeSnapshot(snapshot: ScanSnapshot, strings: AppStrings): ScanSnapshot {
            val smart = snapshot.smartCareItems.map { it.relocalize(strings) }
            val declutter = snapshot.declutterItems.map { it.relocalize(strings) }
            val spaceRoot = snapshot.spaceRoot.relocalize(strings)
            val webApks = snapshot.webApks.map { it.relocalize(strings) }
            val suspects = snapshot.adwareSuspects.map { it.relocalize(strings) }
            val timeline = snapshot.recentPopupTimeline.map { it.relocalize(strings) }
            val bugs = snapshot.storageBugs.map { it.relocalize(strings) }

            val previousBucketBytes = snapshot.systemBuckets.associateBy({ it.id }, { it.estimatedBytes })
            val freshExplainerBuckets = SystemStorageExplainer(strings = strings).explainOtherAndSystem(
                storageOverview = snapshot.storageOverview,
                mappedSharedStorageBytes = spaceRoot.sizeBytes,
                installedAppsApkBytes = snapshot.installedApps.sumOf { it.apkSizeBytes },
                corpseBytes = previousBucketBytes["uninstalled-corpses"]
                    ?: smart.filter { it.category == CleanupCategory.APP_CORPSES }.sumOf { it.sizeBytes },
                messagingBytes = previousBucketBytes["messaging-databases"]
                    ?: declutter.filter { it.category == CleanupCategory.MESSAGING_MEDIA }.sumOf { it.sizeBytes },
                thumbnailAndTrashedBytes = previousBucketBytes["mediastore-indexes"]
                    ?: smart.filter { it.category == CleanupCategory.EXPENDABLE_JUNK }.sumOf { it.sizeBytes }
            )

            return snapshot.copy(
                smartCareItems = smart,
                declutterItems = declutter,
                spaceRoot = spaceRoot,
                webApks = webApks,
                adwareSuspects = suspects,
                recentPopupTimeline = timeline,
                systemBuckets = freshExplainerBuckets,
                storageBugs = bugs
            )
        }
    }
}
