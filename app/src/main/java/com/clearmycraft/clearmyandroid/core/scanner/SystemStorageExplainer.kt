package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.StorageOverview
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import java.io.File

data class SystemBucketExplanation(
    val id: String,
    val title: String,
    val estimatedBytes: Long,
    val plainExplanation: String,
    val safeActionAdvice: String,
    val isActionable: Boolean
)

data class StorageBugFinding(
    val id: String,
    val title: String,
    val affectedBytes: Long,
    val affectedCount: Int,
    val explanation: String,
    val recommendedAction: String
)

/**
 * Plain-Language "Other / System" Storage Explainer & Known Android Storage-Bug Detector.
 * Demystifies the opaque unmapped storage gap on Android phones and detects lingering
 * `.trashed-*` MediaStore expiry orphans (30+ days), oversized `.thumbnails` indexes,
 * and hidden `.nomedia` messaging caches.
 */
class SystemStorageExplainer(
    private val trashedOrphanMinAgeMs: Long = 30L * 24L * 3_600_000L,
    private val oversizedThumbnailsThresholdBytes: Long = 200L * 1024L * 1024L,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {

    fun explainOtherAndSystem(
        storageOverview: StorageOverview,
        mappedSharedStorageBytes: Long,
        installedAppsApkBytes: Long,
        corpseBytes: Long,
        messagingBytes: Long,
        thumbnailAndTrashedBytes: Long
    ): List<SystemBucketExplanation> {
        val unaccountedSystemAndPrivate = (
            storageOverview.usedBytes - mappedSharedStorageBytes - installedAppsApkBytes
            ).coerceAtLeast(0L)

        // Realistic partition split of Android's unmapped internal /data + /system usage:
        // Core Android OS + APEX/ART typically occupies ~14–18 GB (or ~52% of unaccounted),
        // Virtual A/B OTA slots & system logs ~16%, and sandboxed /data/data app caches ~32%.
        val estimatedCoreOs = (unaccountedSystemAndPrivate * 0.54).toLong()
        val estimatedPrivateAppCaches = (unaccountedSystemAndPrivate * 0.31).toLong()
        val estimatedOtaAndAbSlots = (unaccountedSystemAndPrivate - estimatedCoreOs - estimatedPrivateAppCaches)
            .coerceAtLeast(0L)

        return listOf(
            SystemBucketExplanation(
                id = "private-caches",
                title = "Private App Caches & Sandboxes (/data/data)",
                estimatedBytes = estimatedPrivateAppCaches,
                plainExplanation = "Browser webviews, streaming buffers, and social feed caches stored inside each app's private sandbox.",
                safeActionAdvice = "Safe to clear via Vault → Apps → Clear Cache (or Opt-In Auto-Clear) without losing accounts or logins.",
                isActionable = true
            ),
            SystemBucketExplanation(
                id = "messaging-databases",
                title = "Messaging Media, Sent Copies & .Statuses",
                estimatedBytes = messagingBytes,
                plainExplanation = "Hidden .nomedia chat folders, Sent duplicate copies, and 24-hour .Statuses story caches excluded from your Gallery.",
                safeActionAdvice = "Clean Sent duplicates and .Statuses safely in Declutter → Messaging Deep Cleaner.",
                isActionable = messagingBytes > 0L
            ),
            SystemBucketExplanation(
                id = "uninstalled-corpses",
                title = "Uninstalled App Corpses",
                estimatedBytes = corpseBytes,
                plainExplanation = "Orphaned Android/media and vendor folders left behind after apps or games were uninstalled.",
                safeActionAdvice = "Move verified corpses to .ClearMyTrash in Care → Uninstalled App Leftovers.",
                isActionable = corpseBytes > 0L
            ),
            SystemBucketExplanation(
                id = "mediastore-indexes",
                title = "MediaStore .trashed Orphans & Thumbnail Blobs",
                estimatedBytes = thumbnailAndTrashedBytes,
                plainExplanation = "Gallery thumbnail cache indexes and expired .trashed-* files that failed MediaStore background expiry.",
                safeActionAdvice = "Safe to quarantine — Android rebuilds active thumbnails automatically.",
                isActionable = thumbnailAndTrashedBytes > 0L
            ),
            SystemBucketExplanation(
                id = "ota-ab-slots",
                title = "Pending System Updates & Virtual A/B Snapshots",
                estimatedBytes = estimatedOtaAndAbSlots,
                plainExplanation = "Temporary Copy-on-Write snapshots and staged OTA update blocks reserved by Android's seamless update engine.",
                safeActionAdvice = "Restart your phone after installing an Android system update so the OS merges and frees snapshot blocks.",
                isActionable = false
            ),
            SystemBucketExplanation(
                id = "core-os",
                title = "Core Android OS, Firmware & ART Runtime",
                estimatedBytes = estimatedCoreOs,
                plainExplanation = "Read-only Android OS partitions, vendor drivers, and precompiled app bytecode.",
                safeActionAdvice = "Required by your phone — never attempt to modify or delete OS partitions.",
                isActionable = false
            )
        ).sortedByDescending { it.estimatedBytes }
    }

    fun detectKnownStorageBugs(storageRoot: File): Pair<List<StorageBugFinding>, List<CleanupItem>> {
        if (!storageRoot.exists() || !storageRoot.isDirectory) {
            return emptyList<StorageBugFinding>() to emptyList()
        }

        val findings = mutableListOf<StorageBugFinding>()
        val cleanupItems = mutableListOf<CleanupItem>()
        val now = clockMs()
        val trashedCutoff = now - trashedOrphanMinAgeMs

        // 1. Lingering .trashed-* MediaStore orphan bug (Android 12–15)
        val lingeringTrashed = mutableListOf<File>()
        walkShared(storageRoot, maxDepth = 5) { file ->
            if (file.isFile && file.name.startsWith(".trashed-", ignoreCase = true)) {
                val expiredByMtime = file.lastModified() <= trashedCutoff
                val embeddedExpirySec = file.name.split('-').getOrNull(1)?.toLongOrNull()
                val expiredByToken = embeddedExpirySec != null &&
                    (embeddedExpirySec * 1000L) < (now - 7L * 24L * 3_600_000L)
                if (expiredByMtime || expiredByToken) {
                    lingeringTrashed += file
                }
            }
        }

        if (lingeringTrashed.isNotEmpty()) {
            val bytes = lingeringTrashed.sumOf { it.length() }
            findings += StorageBugFinding(
                id = "bug-mediastore-trashed",
                title = "Lingering .trashed-* MediaStore Orphans",
                affectedBytes = bytes,
                affectedCount = lingeringTrashed.size,
                explanation = "Android's MediaStore trash sometimes fails to purge expired .trashed-* files after 30 days, leaving hidden orphan media on disk.",
                recommendedAction = "Safe to move to ClearMyAndroid Trash Quarantine to reclaim hidden space."
            )
            for (orphan in lingeringTrashed) {
                val rel = ByteFormatter.shortenPath(orphan.absolutePath, storageRoot.absolutePath)
                cleanupItems += CleanupItem(
                    id = "trashed-orphan:${orphan.absolutePath}",
                    path = orphan.absolutePath,
                    title = orphan.name,
                    subtitle = "$rel · Expired MediaStore .trashed orphan",
                    category = CleanupCategory.EXPENDABLE_JUNK,
                    sizeBytes = orphan.length(),
                    lastModifiedEpochMs = orphan.lastModified(),
                    isDirectory = false,
                    checkedByDefault = true,
                    badge = "Expired .trashed Bug"
                )
            }
        }

        // 2. Oversized .thumbnails index bug
        val thumbDirs = listOf(
            File(storageRoot, "DCIM/.thumbnails"),
            File(storageRoot, "Pictures/.thumbnails"),
            File(storageRoot, "Movies/.thumbnails")
        ).filter { it.isDirectory }
        val thumbFiles = thumbDirs.flatMap { dir -> dir.listFiles()?.filter { it.isFile }.orEmpty() }
        val thumbBytes = thumbFiles.sumOf { it.length() }
        if (thumbBytes >= oversizedThumbnailsThresholdBytes) {
            findings += StorageBugFinding(
                id = "bug-oversized-thumbnails",
                title = "Oversized .thumbnails Index Bloat",
                affectedBytes = thumbBytes,
                affectedCount = thumbFiles.size,
                explanation = "Gallery thumbnail indexes (${ByteFormatter.format(thumbBytes)}) have grown disproportionately large from deleted photos and videos.",
                recommendedAction = "Clean .thumbnails in Care — active photo thumbnails regenerate on demand."
            )
        }

        // 3. Unindexed .nomedia messaging cache bloat
        val hiddenMessagingDirs = listOf(
            File(storageRoot, "Android/media/com.whatsapp/WhatsApp/Media/.Statuses"),
            File(storageRoot, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent"),
            File(storageRoot, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent")
        ).filter { it.isDirectory }
        val hiddenMsgFiles = hiddenMessagingDirs.flatMap { d ->
            d.walkTopDown().filter { it.isFile && it.name != ".nomedia" }.toList()
        }
        val hiddenMsgBytes = hiddenMsgFiles.sumOf { it.length() }
        if (hiddenMsgBytes > 0L) {
            findings += StorageBugFinding(
                id = "bug-unindexed-messaging",
                title = "Hidden .nomedia Messaging Cache",
                affectedBytes = hiddenMsgBytes,
                affectedCount = hiddenMsgFiles.size,
                explanation = "Hidden .nomedia markers hide ${ByteFormatter.format(hiddenMsgBytes)} of Sent copies and .Statuses from your Gallery, inflating \"Other\" storage.",
                recommendedAction = "Review Declutter → Messaging Deep Cleaner."
            )
        }

        return findings to cleanupItems
    }

    private fun walkShared(root: File, maxDepth: Int, onFile: (File) -> Unit) {
        fun visit(dir: File, depth: Int) {
            if (depth > maxDepth || dir.name == ".ClearMyTrash") return
            val rel = dir.absolutePath.removePrefix(root.absolutePath).trimStart('/').replace('\\', '/')
            if (rel == "Android/data" || rel.startsWith("Android/data/") ||
                rel == "Android/obb" || rel.startsWith("Android/obb/")
            ) return
            dir.listFiles()?.forEach { child ->
                if (child.isFile) onFile(child) else if (child.isDirectory) visit(child, depth + 1)
            }
        }
        visit(root, 0)
    }
}
