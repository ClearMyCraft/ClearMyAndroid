package com.clearmycraft.clearmyandroid.core.model

enum class AppSection(val title: String) {
    SMART_CARE("Smart Care"),
    DECLUTTER("Declutter"),
    SPACE_LENS("Space Lens"),
    APPS("Apps"),
    TRASH("Trash")
}

enum class CleanupCategory(
    val title: String,
    val subtitle: String,
    val section: AppSection
) {
    ORPHANED_APKS(
        title = "Orphaned APK Installers",
        subtitle = "Already-installed, outdated, and standalone .apk / .apks / .xapk packages",
        section = AppSection.SMART_CARE
    ),
    EXPENDABLE_JUNK(
        title = "Expendable Junk & Logs",
        subtitle = "Thumbnail caches, temporary files, .log / .bak remnants, and crash dumps",
        section = AppSection.SMART_CARE
    ),
    APP_CORPSES(
        title = "Uninstalled App Leftovers",
        subtitle = "CorpseFinder folders in Android/media, Download, and shared storage",
        section = AppSection.SMART_CARE
    ),
    EMPTY_FOLDERS(
        title = "Empty Folders",
        subtitle = "Abandoned zero-file directory trees outside protected system roots",
        section = AppSection.SMART_CARE
    ),
    EXACT_DUPLICATES(
        title = "Exact Duplicates",
        subtitle = "3-stage byte + partial + full SHA-256 matches (oldest original kept)",
        section = AppSection.DECLUTTER
    ),
    LARGE_VIDEOS(
        title = "Oversized Videos (100 MB+)",
        subtitle = "High-bitrate 4K clips and forgotten screen recordings",
        section = AppSection.DECLUTTER
    ),
    SCREENSHOTS(
        title = "Old Screenshots",
        subtitle = "Accumulated captures in Pictures/Screenshots and DCIM/Screenshots",
        section = AppSection.DECLUTTER
    ),
    MESSAGING_MEDIA(
        title = "Messaging Media Clutter",
        subtitle = "Forwarded videos, voice notes, and cached media in WhatsApp & Telegram",
        section = AppSection.DECLUTTER
    )
}

enum class ApkInstallStatus(val label: String) {
    ALREADY_INSTALLED("Already Installed"),
    OUTDATED_VERSION("Outdated Version"),
    STANDALONE_APK("Standalone APK")
}

data class ApkArchiveMeta(
    val packageName: String,
    val appLabel: String?,
    val versionCode: Long,
    val versionName: String?
)

data class InstalledPackageMeta(
    val packageName: String,
    val appLabel: String,
    val versionCode: Long,
    val versionName: String,
    val apkPaths: List<String> = emptyList(),
    val lastUpdatedEpochMs: Long = 0L,
    val isSystemApp: Boolean = false
)

data class CleanupItem(
    val id: String,
    val path: String,
    val title: String,
    val subtitle: String,
    val category: CleanupCategory,
    val sizeBytes: Long,
    val lastModifiedEpochMs: Long,
    val isDirectory: Boolean = false,
    val checkedByDefault: Boolean = true,
    val badge: String? = null,
    val duplicateGroupId: String? = null,
    val associatedPackage: String? = null,
    val sha256Hex: String? = null
)

data class SpaceNode(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val isDirectory: Boolean,
    val itemCount: Int,
    val children: List<SpaceNode> = emptyList()
)

data class InstalledAppEntry(
    val packageName: String,
    val label: String,
    val versionName: String,
    val apkSizeBytes: Long,
    val sharedMediaBytes: Long,
    val lastUpdatedEpochMs: Long,
    val isSystemApp: Boolean = false
) {
    val totalVisibleBytes: Long
        get() = apkSizeBytes + sharedMediaBytes
}

data class QuarantineEntry(
    val id: String,
    val quarantinedFileName: String,
    val originalPath: String,
    val title: String,
    val categoryName: String,
    val sizeBytes: Long,
    val quarantinedAtEpochMs: Long,
    val isDirectory: Boolean
)

data class StorageOverview(
    val totalBytes: Long,
    val usedBytes: Long,
    val freeBytes: Long
) {
    val usedFraction: Float
        get() = if (totalBytes <= 0L) 0f else (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
}

data class ScanProgress(
    val stageTitle: String,
    val currentPath: String,
    val fraction: Float
)

data class ScanSnapshot(
    val smartCareItems: List<CleanupItem>,
    val declutterItems: List<CleanupItem>,
    val spaceRoot: SpaceNode,
    val installedApps: List<InstalledAppEntry>,
    val storageOverview: StorageOverview,
    val scannedAtEpochMs: Long,
    val isDemoMode: Boolean
) {
    val allCleanupItems: List<CleanupItem>
        get() = smartCareItems + declutterItems
}
