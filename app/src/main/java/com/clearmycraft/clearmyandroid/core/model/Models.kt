package com.clearmycraft.clearmyandroid.core.model

enum class AppSection(val title: String) {
    SMART_CARE("Care"),
    SHIELD("Shield"),
    DECLUTTER("Declutter"),
    SPACE_LENS("Lens"),
    VAULT("Vault")
}

enum class ShieldSubTab(val title: String) {
    PUSH_SHIELD("Push & WebAPKs"),
    POPUP_DETECTIVE("Pop-Up Detective"),
    PRIVACY_LAB("Privacy Lab")
}

enum class VaultSubTab(val title: String) {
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
    SIMILAR_BURSTS(
        title = "Similar & Burst Photos",
        subtitle = "64-bit dHash perceptual photo clusters (sharpest best shot preserved)",
        section = AppSection.DECLUTTER
    ),
    BLURRY_PHOTOS(
        title = "Blurry Photos",
        subtitle = "Out-of-focus captures detected via 2D Laplacian sharpness variance",
        section = AppSection.DECLUTTER
    ),
    MESSAGING_MEDIA(
        title = "Messaging Deep Cleaner",
        subtitle = "Sent duplicates, hidden .Statuses caches, voice notes, stickers & videos",
        section = AppSection.DECLUTTER
    ),
    SCREENSHOTS(
        title = "Screenshots & Recordings",
        subtitle = "Aged screenshots and screen recordings in Pictures, DCIM & Movies",
        section = AppSection.DECLUTTER
    ),
    LARGE_VIDEOS(
        title = "Oversized Videos (100 MB+)",
        subtitle = "High-bitrate 4K clips and heavy video downloads",
        section = AppSection.DECLUTTER
    )
}

enum class MessagingMediaBucket(
    val label: String,
    val safeDefaultCheck: Boolean
) {
    SENT_COPIES("Sent Duplicate Copy", true),
    HIDDEN_STATUSES("Hidden .Statuses Cache", true),
    STICKERS_GIFS("Stickers & GIF Cache", true),
    VOICE_NOTES("Voice Notes & Audio", false),
    LARGE_CHAT_VIDEOS("Chat Videos", false)
}

enum class ApkInstallStatus(val label: String) {
    ALREADY_INSTALLED("Already Installed"),
    OUTDATED_VERSION("Outdated Version"),
    STANDALONE_APK("Standalone APK")
}

enum class PushRiskSeverity(val label: String) {
    CRITICAL_SCAREWARE("Scareware Threat"),
    SUSPICIOUS_SPAM("Suspicious Spam"),
    NORMAL_SITE("Allowed Site")
}

data class PushSiteAuditRecord(
    val id: String,
    val domain: String,
    val browserPackage: String,
    val browserName: String,
    val channelId: String?,
    val pushCount: Int,
    val blockedCount: Int,
    val riskScore: Int,
    val severity: PushRiskSeverity,
    val reasons: List<String>,
    val lastTitle: String,
    val lastBody: String,
    val lastSeenEpochMs: Long,
    val isAutoMuted: Boolean,
    val hasNativeUnsubscribe: Boolean = false
)

data class WebApkEntry(
    val packageName: String,
    val label: String,
    val boundOriginUrl: String,
    val originDomain: String,
    val hostBrowserPackage: String?,
    val apkSizeBytes: Long,
    val installedAtEpochMs: Long,
    val riskScore: Int,
    val severity: PushRiskSeverity,
    val riskReasons: List<String>
)

data class ForegroundPopupEvent(
    val packageName: String,
    val appLabel: String,
    val className: String?,
    val timestampEpochMs: Long,
    val riskScore: Int,
    val riskBadges: List<String>
)

data class AdwareSuspectEntry(
    val packageName: String,
    val displayLabel: String,
    val hasBlankOrInvisibleLabel: Boolean,
    val hasLauncherIcon: Boolean,
    val canDrawOverlays: Boolean,
    val usesFullScreenIntent: Boolean,
    val isDeviceAdmin: Boolean,
    val isSideloaded: Boolean,
    val installerPackage: String?,
    val riskScore: Int,
    val riskReasons: List<String>,
    val apkSizeBytes: Long
)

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
    val webApks: List<WebApkEntry> = emptyList(),
    val adwareSuspects: List<AdwareSuspectEntry> = emptyList(),
    val recentPopupTimeline: List<ForegroundPopupEvent> = emptyList(),
    val storageOverview: StorageOverview,
    val scannedAtEpochMs: Long,
    val isDemoMode: Boolean
) {
    val allCleanupItems: List<CleanupItem>
        get() = smartCareItems + declutterItems
}
