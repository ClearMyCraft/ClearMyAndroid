package com.clearmycraft.clearmyandroid.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.clearmycraft.clearmyandroid.core.demo.DemoRepository
import com.clearmycraft.clearmyandroid.core.model.AppSection
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.PushSiteAuditRecord
import com.clearmycraft.clearmyandroid.core.model.QuarantineEntry
import com.clearmycraft.clearmyandroid.core.model.ScanProgress
import com.clearmycraft.clearmyandroid.core.model.ScanSnapshot
import com.clearmycraft.clearmyandroid.core.model.ShieldSubTab
import com.clearmycraft.clearmyandroid.core.model.VaultSubTab
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters
import com.clearmycraft.clearmyandroid.core.privacy.ClipboardSanitizer
import com.clearmycraft.clearmyandroid.core.privacy.PrivacyScrubber
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import com.clearmycraft.clearmyandroid.core.safety.TrashQuarantineManager
import com.clearmycraft.clearmyandroid.core.scanner.AppManagerScanner
import com.clearmycraft.clearmyandroid.core.scanner.CorpseScanner
import com.clearmycraft.clearmyandroid.core.scanner.MediaDeclutterScanner
import com.clearmycraft.clearmyandroid.core.scanner.SmartCareScanner
import com.clearmycraft.clearmyandroid.core.scanner.SpaceLensScanner
import com.clearmycraft.clearmyandroid.core.shield.PushActionBridge
import com.clearmycraft.clearmyandroid.core.shield.PushAuditStore
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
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
    val lastActionSummary: String? = null
)

data class ClearMyUiState(
    val activeSection: AppSection = AppSection.SMART_CARE,
    val activeShieldSubTab: ShieldSubTab = ShieldSubTab.PUSH_SHIELD,
    val activeVaultSubTab: VaultSubTab = VaultSubTab.APPS,
    val isDemoMode: Boolean = false,
    val hasFullStorageAccess: Boolean = false,
    val hasPartialMediaAccess: Boolean = false,
    val isNotificationShieldEnabled: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val autoSilenceScareware: Boolean = true,
    val pushAuditRecords: List<PushSiteAuditRecord> = emptyList(),
    val inspectedPhoto: InspectedPhotoState? = null,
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
    val statusBannerMessage: String? = null,
    val showSettingsSheet: Boolean = false
)

class ClearMyViewModel(application: Application) : AndroidViewModel(application) {

    private val exclusionStore = ExclusionStore(AndroidPlatformAdapters.exclusionsFile(application))
    private val quarantineManager = TrashQuarantineManager(AndroidPlatformAdapters.quarantineDirectory(application))
    private val pushAuditStore = PushAuditStore(AndroidPlatformAdapters.pushAuditFile(application))

    private val demoQuarantine = mutableListOf<QuarantineEntry>()
    private val demoPushRecords = mutableListOf<PushSiteAuditRecord>()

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
        val full = AndroidPlatformAdapters.hasFullStorageAccess(ctx)
        val partial = AndroidPlatformAdapters.hasPartialMediaAccess(ctx)
        val notifEnabled = AndroidPlatformAdapters.isNotificationListenerEnabled(ctx)
        val usageEnabled = AndroidPlatformAdapters.hasUsageStatsAccess(ctx)

        val isDemo = _uiState.value.isDemoMode
        val trashEntries = if (isDemo) demoQuarantine.toList() else quarantineManager.listEntries()
        val pushEntries = if (isDemo) {
            demoPushRecords.toList()
        } else {
            pushAuditStore.listRecords(PushActionBridge.availableUnsubscribeIds())
        }
        val autoSilence = if (isDemo) {
            _uiState.value.autoSilenceScareware
        } else {
            pushAuditStore.isAutoSilenceScarewareEnabled()
        }

        _uiState.update { state ->
            state.copy(
                hasFullStorageAccess = full,
                hasPartialMediaAccess = partial,
                isNotificationShieldEnabled = notifEnabled,
                hasUsageStatsAccess = usageEnabled,
                autoSilenceScareware = autoSilence,
                pushAuditRecords = pushEntries,
                quarantineEntries = trashEntries,
                excludedPaths = exclusionStore.excludedPaths(),
                excludedPackages = exclusionStore.excludedPackages()
            )
        }
    }

    private fun refreshPushRecordsOnly() {
        _uiState.update { state ->
            state.copy(
                pushAuditRecords = pushAuditStore.listRecords(PushActionBridge.availableUnsubscribeIds()),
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
                statusBannerMessage = null
            )
        }
    }

    fun openTrashDirectly() {
        _uiState.update { state ->
            state.copy(
                activeSection = AppSection.VAULT,
                activeVaultSubTab = VaultSubTab.TRASH,
                searchQuery = "",
                statusBannerMessage = null
            )
        }
    }

    fun selectShieldSubTab(subTab: ShieldSubTab) {
        _uiState.update { it.copy(activeShieldSubTab = subTab, statusBannerMessage = null) }
    }

    fun selectVaultSubTab(subTab: VaultSubTab) {
        _uiState.update { it.copy(activeVaultSubTab = subTab, searchQuery = "", statusBannerMessage = null) }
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

    fun dismissBannerMessage() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun navigateSpaceLens(path: String) {
        _uiState.update { it.copy(spaceLensCurrentPath = path) }
    }

    fun setAutoSilenceScareware(enabled: Boolean) {
        if (!_uiState.value.isDemoMode) {
            pushAuditStore.setAutoSilenceScarewareEnabled(enabled)
        }
        _uiState.update {
            it.copy(
                autoSilenceScareware = enabled,
                statusBannerMessage = if (enabled) {
                    "Scareware Auto-Silence armed — critical scam pushes will be cancelled instantly."
                } else {
                    "Scareware Auto-Silence paused — browser pushes will still be logged."
                }
            )
        }
    }

    fun togglePushSiteMute(record: PushSiteAuditRecord, muted: Boolean) {
        if (_uiState.value.isDemoMode) {
            val idx = demoPushRecords.indexOfFirst { it.id == record.id }
            if (idx >= 0) {
                demoPushRecords[idx] = demoPushRecords[idx].copy(isAutoMuted = muted)
            }
            _uiState.update {
                it.copy(
                    pushAuditRecords = demoPushRecords.toList(),
                    statusBannerMessage = if (muted) {
                        "Auto-muting all future pushes from ${record.domain}."
                    } else {
                        "Unmuted ${record.domain}."
                    }
                )
            }
        } else {
            pushAuditStore.setSiteAutoMuted(record.id, muted)
            refreshPushRecordsOnly()
        }
    }

    fun invokeNativeUnsubscribe(record: PushSiteAuditRecord) {
        if (_uiState.value.isDemoMode) {
            demoPushRecords.removeAll { it.id == record.id }
            _uiState.update {
                it.copy(
                    pushAuditRecords = demoPushRecords.toList(),
                    statusBannerMessage = "Invoked native browser Unsubscribe for ${record.domain}."
                )
            }
            return
        }

        val triggered = PushActionBridge.triggerUnsubscribe(record.id)
        if (triggered) {
            pushAuditStore.setSiteAutoMuted(record.id, true)
            refreshPushRecordsOnly()
            _uiState.update {
                it.copy(statusBannerMessage = "Sent native browser Unsubscribe intent for ${record.domain}.")
            }
        } else {
            _uiState.update {
                it.copy(statusBannerMessage = "Cached Unsubscribe expired — tap Channel Settings to block ${record.domain} permanently.")
            }
        }
    }

    fun clearPushAuditLog() {
        if (_uiState.value.isDemoMode) {
            demoPushRecords.clear()
            _uiState.update { it.copy(pushAuditRecords = emptyList(), statusBannerMessage = "Cleared demo push audit log.") }
        } else {
            pushAuditStore.clearAll()
            refreshPushRecordsOnly()
        }
    }

    fun inspectSelectedPhoto(uri: Uri) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val outcome = withContext(Dispatchers.IO) {
                AndroidPlatformAdapters.inspectImageUriMetadata(ctx, uri)
            }
            outcome.fold(
                onSuccess = { (name, inspection) ->
                    _uiState.update {
                        it.copy(
                            inspectedPhoto = InspectedPhotoState(
                                sourceUri = uri,
                                displayName = name,
                                inspection = inspection
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(statusBannerMessage = "Could not inspect photo: ${err.message}")
                    }
                }
            )
        }
    }

    fun simulateDemoPhotoScrub() {
        _uiState.update {
            it.copy(
                inspectedPhoto = InspectedPhotoState(
                    sourceUri = null,
                    displayName = "PXL_20261108_HomeLocation.jpg",
                    inspection = PrivacyScrubber.MetadataInspection(
                        format = PrivacyScrubber.ImageContainerFormat.JPEG,
                        hasExif = true,
                        hasGps = true,
                        hasXmpOrIptc = true,
                        metadataBytes = 38_420,
                        detectedFields = listOf(
                            "GPS Coordinates",
                            "Device Make & Model",
                            "Camera Serial / Lens Info",
                            "Capture Timestamp",
                            "Adobe XMP Metadata"
                        )
                    ),
                    lastActionSummary = "Stripped 37.5 KB of EXIF/GPS metadata — clean lossless copy ready."
                ),
                statusBannerMessage = "Demo EXIF Scrub: Removed GPS coordinates & camera serial losslessly."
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
            val outcome = withContext(Dispatchers.IO) {
                AndroidPlatformAdapters.scrubImageUriToShareIntent(ctx, uri)
            }
            outcome.fold(
                onSuccess = { (chooser, summary) ->
                    _uiState.update {
                        it.copy(
                            inspectedPhoto = current.copy(lastActionSummary = summary),
                            statusBannerMessage = summary
                        )
                    }
                    onChooserReady(chooser)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(statusBannerMessage = "Metadata scrub failed: ${err.message}")
                    }
                }
            )
        }
    }

    fun sanitizeSystemClipboard() {
        val ctx = getApplication<Application>()
        if (_uiState.value.isDemoMode) {
            val sample = "https://example.org/deals/phone-case?id=482&utm_source=newsletter&utm_campaign=fall_promo&fbclid=IwAR9x812abc&igshid=MzRlODBi#specs"
            val res = ClipboardSanitizer.sanitizeText(sample)
            _uiState.update {
                it.copy(
                    clipboardPreviewResult = res,
                    statusBannerMessage = "Sanitized link — stripped ${res.removedParameters.joinToString(", ")}."
                )
            }
            return
        }

        val res = AndroidPlatformAdapters.sanitizeClipboard(ctx)
        if (res == null) {
            _uiState.update { it.copy(statusBannerMessage = "Clipboard is currently empty.") }
        } else if (!res.wasModified) {
            _uiState.update {
                it.copy(
                    clipboardPreviewResult = res,
                    statusBannerMessage = "Clipboard link is already clean — zero tracking parameters found."
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    clipboardPreviewResult = res,
                    statusBannerMessage = "Cleaned clipboard URL — stripped ${res.removedParameters.joinToString(", ")}."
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
        _uiState.update {
            it.copy(
                clipboardPreviewResult = null,
                statusBannerMessage = if (ok) "Clipboard wiped clean." else "Unable to access clipboard."
            )
        }
    }

    fun setDemoMode(enabled: Boolean) {
        if (enabled) {
            demoQuarantine.clear()
            demoQuarantine.addAll(DemoRepository.initialQuarantineEntries())
            demoPushRecords.clear()
            demoPushRecords.addAll(DemoRepository.initialPushAuditRecords())
            val demoSnap = DemoRepository.buildSnapshot()
            val defaults = demoSnap.allCleanupItems
                .filter { it.checkedByDefault }
                .map { it.id }
                .toSet()
            _uiState.update { state ->
                state.copy(
                    isDemoMode = true,
                    isScanning = false,
                    scanProgress = null,
                    snapshot = demoSnap,
                    checkedItemIds = defaults,
                    pushAuditRecords = demoPushRecords.toList(),
                    spaceLensCurrentPath = demoSnap.spaceRoot.path,
                    quarantineEntries = demoQuarantine.toList(),
                    statusBannerMessage = "Demo Mode active — synthetic storage, scam push shield & adware timeline loaded."
                )
            }
        } else {
            _uiState.update { state ->
                state.copy(
                    isDemoMode = false,
                    snapshot = null,
                    checkedItemIds = emptySet(),
                    inspectedPhoto = null,
                    clipboardPreviewResult = null,
                    quarantineEntries = quarantineManager.listEntries(),
                    pushAuditRecords = pushAuditStore.listRecords(PushActionBridge.availableUnsubscribeIds()),
                    statusBannerMessage = "Switched to live device mode."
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
                val stages = listOf(
                    ScanProgress("Smart Care · Sweeping APK installers & corpses", "Download/", 0.22f),
                    ScanProgress("Shield · Auditing WebAPKs & overlay adware", "PackageManager", 0.48f),
                    ScanProgress("Declutter · SHA-256, 64-bit dHash & chat media", "DCIM & Android/media", 0.76f),
                    ScanProgress("Space Lens · Mapping folder hierarchy", "/storage/emulated/0", 0.94f)
                )
                _uiState.update { it.copy(isScanning = true, statusBannerMessage = null) }
                for (stage in stages) {
                    _uiState.update { it.copy(scanProgress = stage) }
                    delay(160L)
                }
                val snap = DemoRepository.buildSnapshot()
                val defaults = snap.allCleanupItems.filter { it.checkedByDefault }.map { it.id }.toSet()
                _uiState.update { state ->
                    state.copy(
                        isScanning = false,
                        scanProgress = null,
                        snapshot = snap,
                        checkedItemIds = defaults,
                        spaceLensCurrentPath = snap.spaceRoot.path,
                        quarantineEntries = demoQuarantine.toList()
                    )
                }
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanning = true,
                    scanProgress = ScanProgress("Preparing offline scanners", "/storage/emulated/0", 0.08f),
                    statusBannerMessage = null
                )
            }

            val snapshot = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val root = AndroidPlatformAdapters.sharedStorageRoot()
                val apkReader = AndroidPlatformAdapters.apkMetadataReader(ctx)
                val pkgProvider = AndroidPlatformAdapters.installedPackagesProvider(ctx)

                _uiState.update {
                    it.copy(scanProgress = ScanProgress("Smart Care · APKs, logs & empty folders", root.absolutePath, 0.20f))
                }
                val smartScanner = SmartCareScanner(apkReader, pkgProvider, exclusionStore)
                val baseSmartItems = smartScanner.scan(root)

                _uiState.update {
                    it.copy(scanProgress = ScanProgress("CorpseFinder · Uninstalled app leftovers", "Android/media", 0.40f))
                }
                val corpseItems = CorpseScanner(pkgProvider, exclusionStore).scan(root)

                _uiState.update {
                    it.copy(scanProgress = ScanProgress("Shield · Auditing WebAPKs & pop-up adware", "PackageManager", 0.58f))
                }
                val webApks = AndroidPlatformAdapters.scanInstalledWebApks(ctx)
                val (adwareSuspects, popupTimeline) = AndroidPlatformAdapters.scanAdwareAndPopupTimeline(ctx)

                _uiState.update {
                    it.copy(scanProgress = ScanProgress("Declutter · SHA-256, dHash bursts & messaging", "DCIM & Media", 0.78f))
                }
                val declutterItems = MediaDeclutterScanner(exclusionStore = exclusionStore).scan(root)

                _uiState.update {
                    it.copy(scanProgress = ScanProgress("Space Lens & Apps · Sizing storage tree", root.absolutePath, 0.92f))
                }
                val spaceTree = SpaceLensScanner().scan(root, "Internal Storage")
                val apps = AppManagerScanner(pkgProvider).scan(root)
                val overview = AndroidPlatformAdapters.readStorageOverview(root)

                ScanSnapshot(
                    smartCareItems = (corpseItems + baseSmartItems).sortedByDescending { it.sizeBytes },
                    declutterItems = declutterItems,
                    spaceRoot = spaceTree,
                    installedApps = apps,
                    webApks = webApks,
                    adwareSuspects = adwareSuspects,
                    recentPopupTimeline = popupTimeline,
                    storageOverview = overview,
                    scannedAtEpochMs = System.currentTimeMillis(),
                    isDemoMode = false
                )
            }

            val defaultChecked = snapshot.allCleanupItems
                .filter { it.checkedByDefault }
                .map { it.id }
                .toSet()

            _uiState.update { state ->
                state.copy(
                    isScanning = false,
                    scanProgress = null,
                    snapshot = snapshot,
                    checkedItemIds = defaultChecked,
                    spaceLensCurrentPath = snapshot.spaceRoot.path,
                    quarantineEntries = quarantineManager.listEntries(),
                    pushAuditRecords = pushAuditStore.listRecords(PushActionBridge.availableUnsubscribeIds())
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
                statusBannerMessage = "Excluded ${item.title} from future scans."
            )
        }
    }

    fun addManualPathExclusion(path: String) {
        val clean = path.trim()
        if (clean.isBlank()) return
        exclusionStore.addPath(clean)
        _uiState.update {
            it.copy(excludedPaths = exclusionStore.excludedPaths())
        }
    }

    fun removePathExclusion(path: String) {
        exclusionStore.removePath(path)
        _uiState.update {
            it.copy(excludedPaths = exclusionStore.excludedPaths() - path)
        }
    }

    fun removePackageExclusion(pkg: String) {
        exclusionStore.removePackage(pkg)
        _uiState.update {
            it.copy(excludedPackages = exclusionStore.excludedPackages() - pkg)
        }
    }

    fun quarantineSelectedForSection(section: AppSection) {
        val state = _uiState.value
        val snap = state.snapshot ?: return
        val candidates = when (section) {
            AppSection.SMART_CARE -> snap.smartCareItems
            AppSection.DECLUTTER -> snap.declutterItems
            else -> emptyList()
        }.filter { it.id in state.checkedItemIds }

        if (candidates.isEmpty()) return

        if (state.isDemoMode) {
            val now = System.currentTimeMillis()
            val addedEntries = candidates.map { item ->
                QuarantineEntry(
                    id = "demo-q-${UUID.randomUUID().toString().take(8)}",
                    quarantinedFileName = item.title,
                    originalPath = item.path,
                    title = item.title,
                    categoryName = item.category.title,
                    sizeBytes = item.sizeBytes,
                    quarantinedAtEpochMs = now,
                    isDirectory = item.isDirectory
                )
            }
            demoQuarantine.addAll(0, addedEntries)
            val removedIds = candidates.map { it.id }.toSet()
            val freedBytes = candidates.sumOf { it.sizeBytes }
            _uiState.update { cur ->
                cur.copy(
                    snapshot = snap.copy(
                        smartCareItems = snap.smartCareItems.filterNot { it.id in removedIds },
                        declutterItems = snap.declutterItems.filterNot { it.id in removedIds }
                    ),
                    checkedItemIds = cur.checkedItemIds - removedIds,
                    quarantineEntries = demoQuarantine.toList(),
                    statusBannerMessage = "Moved ${candidates.size} items (${ByteFormatter.format(freedBytes)}) to Trash Quarantine."
                )
            }
            return
        }

        viewModelScope.launch {
            val movedIds = mutableSetOf<String>()
            var movedBytes = 0L
            withContext(Dispatchers.IO) {
                for (item in candidates) {
                    val result = quarantineManager.quarantine(item)
                    if (result.isSuccess) {
                        movedIds += item.id
                        movedBytes += item.sizeBytes
                    }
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
                    quarantineEntries = quarantineManager.listEntries(),
                    statusBannerMessage = if (movedIds.isNotEmpty()) {
                        "Moved ${movedIds.size} items (${ByteFormatter.format(movedBytes)}) to Trash Quarantine."
                    } else {
                        "Could not move selected items — grant All Files Access in Settings."
                    }
                )
            }
        }
    }

    fun restoreFromTrash(entry: QuarantineEntry) {
        if (_uiState.value.isDemoMode) {
            demoQuarantine.removeAll { it.id == entry.id }
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = demoQuarantine.toList(),
                    statusBannerMessage = "Restored ${entry.title} to ${ByteFormatter.shortenPath(entry.originalPath)}."
                )
            }
            return
        }

        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { quarantineManager.restore(entry.id) }
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = quarantineManager.listEntries(),
                    statusBannerMessage = res.fold(
                        onSuccess = { restoredFile ->
                            "Restored ${entry.title} to ${ByteFormatter.shortenPath(restoredFile.absolutePath)}."
                        },
                        onFailure = { err ->
                            "Restore failed: ${err.message}"
                        }
                    )
                )
            }
        }
    }

    fun deleteQuarantineEntryPermanently(entry: QuarantineEntry) {
        if (_uiState.value.isDemoMode) {
            demoQuarantine.removeAll { it.id == entry.id }
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = demoQuarantine.toList(),
                    statusBannerMessage = "Permanently removed ${entry.title} (${ByteFormatter.format(entry.sizeBytes)})."
                )
            }
            return
        }

        viewModelScope.launch {
            withContext(Dispatchers.IO) { quarantineManager.deletePermanently(entry.id) }
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = quarantineManager.listEntries(),
                    statusBannerMessage = "Permanently deleted ${entry.title}."
                )
            }
        }
    }

    fun emptyTrash() {
        if (_uiState.value.isDemoMode) {
            val freed = demoQuarantine.sumOf { it.sizeBytes }
            demoQuarantine.clear()
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = emptyList(),
                    statusBannerMessage = "Emptied Trash Quarantine — ${ByteFormatter.format(freed)} permanently reclaimed."
                )
            }
            return
        }

        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) { quarantineManager.emptyTrash() }
            _uiState.update { cur ->
                cur.copy(
                    quarantineEntries = quarantineManager.listEntries(),
                    statusBannerMessage = "Emptied Trash Quarantine — ${ByteFormatter.format(freed)} permanently reclaimed."
                )
            }
        }
    }
}
