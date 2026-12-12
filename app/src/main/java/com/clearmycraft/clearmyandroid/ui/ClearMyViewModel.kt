package com.clearmycraft.clearmyandroid.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.clearmycraft.clearmyandroid.core.demo.DemoRepository
import com.clearmycraft.clearmyandroid.core.model.AppSection
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.QuarantineEntry
import com.clearmycraft.clearmyandroid.core.model.ScanProgress
import com.clearmycraft.clearmyandroid.core.model.ScanSnapshot
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import com.clearmycraft.clearmyandroid.core.safety.TrashQuarantineManager
import com.clearmycraft.clearmyandroid.core.scanner.AppManagerScanner
import com.clearmycraft.clearmyandroid.core.scanner.CorpseScanner
import com.clearmycraft.clearmyandroid.core.scanner.MediaDeclutterScanner
import com.clearmycraft.clearmyandroid.core.scanner.SmartCareScanner
import com.clearmycraft.clearmyandroid.core.scanner.SpaceLensScanner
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

data class ClearMyUiState(
    val activeSection: AppSection = AppSection.SMART_CARE,
    val isDemoMode: Boolean = false,
    val hasFullStorageAccess: Boolean = false,
    val hasPartialMediaAccess: Boolean = false,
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
    private val demoQuarantine = mutableListOf<QuarantineEntry>()
    private val demoRestoredItems = mutableListOf<CleanupItem>()

    private val _uiState = MutableStateFlow(ClearMyUiState())
    val uiState: StateFlow<ClearMyUiState> = _uiState.asStateFlow()

    init {
        refreshPermissionsAndStores()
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
        val trashEntries = if (_uiState.value.isDemoMode) {
            demoQuarantine.toList()
        } else {
            quarantineManager.listEntries()
        }
        _uiState.update { state ->
            state.copy(
                hasFullStorageAccess = full,
                hasPartialMediaAccess = partial,
                quarantineEntries = trashEntries,
                excludedPaths = exclusionStore.excludedPaths(),
                excludedPackages = exclusionStore.excludedPackages()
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

    fun setDemoMode(enabled: Boolean) {
        if (enabled) {
            demoQuarantine.clear()
            demoQuarantine.addAll(DemoRepository.initialQuarantineEntries())
            demoRestoredItems.clear()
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
                    spaceLensCurrentPath = demoSnap.spaceRoot.path,
                    quarantineEntries = demoQuarantine.toList(),
                    statusBannerMessage = "Demo Mode active — synthetic Pixel / Galaxy storage loaded (zero disk writes)."
                )
            }
        } else {
            _uiState.update { state ->
                state.copy(
                    isDemoMode = false,
                    snapshot = null,
                    checkedItemIds = emptySet(),
                    quarantineEntries = quarantineManager.listEntries(),
                    statusBannerMessage = "Switched to live device storage mode."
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
                    ScanProgress("Smart Care · Sweeping APK installers & logs", "Download/", 0.24f),
                    ScanProgress("CorpseFinder · Cross-checking Android/media", "Android/media/", 0.52f),
                    ScanProgress("Declutter · 3-stage SHA-256 deduplication", "DCIM/Camera/", 0.78f),
                    ScanProgress("Space Lens · Mapping folder hierarchy", "/storage/emulated/0", 0.95f)
                )
                _uiState.update { it.copy(isScanning = true, statusBannerMessage = null) }
                for (stage in stages) {
                    _uiState.update { it.copy(scanProgress = stage) }
                    delay(180L)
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
                    it.copy(scanProgress = ScanProgress("Smart Care · APKs, logs & empty folders", root.absolutePath, 0.22f))
                }
                val smartScanner = SmartCareScanner(apkReader, pkgProvider, exclusionStore)
                val baseSmartItems = smartScanner.scan(root)

                _uiState.update {
                    it.copy(scanProgress = ScanProgress("CorpseFinder · Uninstalled app leftovers", "Android/media", 0.45f))
                }
                val corpseItems = CorpseScanner(pkgProvider, exclusionStore).scan(root)

                _uiState.update {
                    it.copy(scanProgress = ScanProgress("Declutter · 3-stage SHA-256 duplicates & media", "DCIM & Pictures", 0.68f))
                }
                val declutterItems = MediaDeclutterScanner(exclusionStore = exclusionStore).scan(root)

                _uiState.update {
                    it.copy(scanProgress = ScanProgress("Space Lens & Apps · Sizing storage tree", root.absolutePath, 0.88f))
                }
                val spaceTree = SpaceLensScanner().scan(root, "Internal Storage")
                val apps = AppManagerScanner(pkgProvider).scan(root)
                val overview = AndroidPlatformAdapters.readStorageOverview(root)

                ScanSnapshot(
                    smartCareItems = (corpseItems + baseSmartItems).sortedByDescending { it.sizeBytes },
                    declutterItems = declutterItems,
                    spaceRoot = spaceTree,
                    installedApps = apps,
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
                    quarantineEntries = quarantineManager.listEntries()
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
