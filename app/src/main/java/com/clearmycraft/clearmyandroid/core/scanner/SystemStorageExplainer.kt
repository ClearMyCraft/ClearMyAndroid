package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.CleanupItemSpec
import com.clearmycraft.clearmyandroid.core.model.StorageOverview
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.File

data class SystemBucketExplanation(
    val id: String,
    val title: String,
    val estimatedBytes: Long,
    val plainExplanation: String,
    val safeActionAdvice: String,
    val isActionable: Boolean,
    /** Android does not tell apps this size. It is our split of what is left over, not a measurement. */
    val isGuess: Boolean = false
)

data class StorageBugFinding(
    val id: String,
    val title: String,
    val affectedBytes: Long,
    val affectedCount: Int,
    val explanation: String,
    val recommendedAction: String,
    val ageDays: Int? = null,
    val isDemoAction: Boolean = false
) {
    fun relocalize(strings: AppStrings): StorageBugFinding {
        return when (id) {
            "bug-mediastore-trashed" -> copy(
                title = if (ageDays != null) {
                    strings.get(R.string.bug_trashed_aged_title_format, "bug_trashed_aged_title_format", ageDays)
                } else {
                    strings.get(R.string.bug_trashed_title, "bug_trashed_title")
                },
                explanation = strings.get(R.string.bug_trashed_desc, "bug_trashed_desc"),
                recommendedAction = if (isDemoAction) {
                    strings.get(R.string.bug_trashed_demo_action, "bug_trashed_demo_action")
                } else {
                    strings.get(R.string.bug_trashed_action, "bug_trashed_action")
                }
            )
            "bug-oversized-thumbnails" -> copy(
                title = strings.get(R.string.bug_thumbnails_title, "bug_thumbnails_title"),
                explanation = strings.get(
                    R.string.bug_thumbnails_desc_format,
                    "bug_thumbnails_desc_format",
                    ByteFormatter.format(affectedBytes)
                ),
                recommendedAction = strings.get(R.string.bug_thumbnails_action, "bug_thumbnails_action")
            )
            "bug-unindexed-messaging" -> copy(
                title = strings.get(R.string.bug_nomedia_title, "bug_nomedia_title"),
                explanation = strings.get(
                    R.string.bug_nomedia_desc_format,
                    "bug_nomedia_desc_format",
                    ByteFormatter.format(affectedBytes)
                ),
                recommendedAction = strings.get(R.string.bug_nomedia_action, "bug_nomedia_action")
            )
            else -> this
        }
    }
}

/**
 * Plain-Language "Other / System" Storage Explainer & Known Android Storage-Bug Detector.
 * Demystifies the opaque unmapped storage gap on Android phones and detects lingering
 * `.trashed-*` MediaStore expiry orphans (30+ days), oversized `.thumbnails` indexes,
 * and hidden `.nomedia` messaging caches.
 */
class SystemStorageExplainer(
    private val oversizedThumbnailsThresholdBytes: Long = 200L * 1024L * 1024L,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val strings: AppStrings = AppStrings.DefaultEnglish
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
                title = strings.get(R.string.bucket_private_caches_title, "bucket_private_caches_title"),
                estimatedBytes = estimatedPrivateAppCaches,
                isGuess = true,
                plainExplanation = strings.get(R.string.bucket_private_caches_desc, "bucket_private_caches_desc"),
                safeActionAdvice = strings.get(R.string.bucket_private_caches_advice, "bucket_private_caches_advice"),
                isActionable = true
            ),
            SystemBucketExplanation(
                id = "messaging-databases",
                title = strings.get(R.string.bucket_messaging_title, "bucket_messaging_title"),
                estimatedBytes = messagingBytes,
                plainExplanation = strings.get(R.string.bucket_messaging_desc, "bucket_messaging_desc"),
                safeActionAdvice = strings.get(R.string.bucket_messaging_advice, "bucket_messaging_advice"),
                isActionable = messagingBytes > 0L
            ),
            SystemBucketExplanation(
                id = "uninstalled-corpses",
                title = strings.get(R.string.bucket_corpses_title, "bucket_corpses_title"),
                estimatedBytes = corpseBytes,
                plainExplanation = strings.get(R.string.bucket_corpses_desc, "bucket_corpses_desc"),
                safeActionAdvice = strings.get(R.string.bucket_corpses_advice, "bucket_corpses_advice"),
                isActionable = corpseBytes > 0L
            ),
            SystemBucketExplanation(
                id = "mediastore-indexes",
                title = strings.get(R.string.bucket_mediastore_title, "bucket_mediastore_title"),
                estimatedBytes = thumbnailAndTrashedBytes,
                plainExplanation = strings.get(R.string.bucket_mediastore_desc, "bucket_mediastore_desc"),
                safeActionAdvice = strings.get(R.string.bucket_mediastore_advice, "bucket_mediastore_advice"),
                isActionable = thumbnailAndTrashedBytes > 0L
            ),
            SystemBucketExplanation(
                id = "ota-ab-slots",
                title = strings.get(R.string.bucket_ota_title, "bucket_ota_title"),
                estimatedBytes = estimatedOtaAndAbSlots,
                isGuess = true,
                plainExplanation = strings.get(R.string.bucket_ota_desc, "bucket_ota_desc"),
                safeActionAdvice = strings.get(R.string.bucket_ota_advice, "bucket_ota_advice"),
                isActionable = false
            ),
            SystemBucketExplanation(
                id = "core-os",
                title = strings.get(R.string.bucket_core_os_title, "bucket_core_os_title"),
                estimatedBytes = estimatedCoreOs,
                isGuess = true,
                plainExplanation = strings.get(R.string.bucket_core_os_desc, "bucket_core_os_desc"),
                safeActionAdvice = strings.get(R.string.bucket_core_os_advice, "bucket_core_os_advice"),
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

        // 1. Lingering .trashed-* MediaStore orphan bug (Android 12–15)
        val lingeringTrashed = mutableListOf<File>()
        walkShared(storageRoot, maxDepth = 5) { file ->
            if (file.isFile && file.name.startsWith(".trashed-", ignoreCase = true)) {
                // The expiry date is in the name. The file date is when the photo was taken, so a
                // photo moved to the Trash yesterday can look years old.
                val expirySeconds = file.name.split('-').getOrNull(1)?.toLongOrNull()
                if (expirySeconds != null && expirySeconds * 1000L < now - EXPIRY_GRACE_MS) {
                    lingeringTrashed += file
                }
            }
        }

        if (lingeringTrashed.isNotEmpty()) {
            val bytes = lingeringTrashed.sumOf { it.length() }
            findings += StorageBugFinding(
                id = "bug-mediastore-trashed",
                title = strings.get(R.string.bug_trashed_title, "bug_trashed_title"),
                affectedBytes = bytes,
                affectedCount = lingeringTrashed.size,
                explanation = strings.get(R.string.bug_trashed_desc, "bug_trashed_desc"),
                recommendedAction = strings.get(R.string.bug_trashed_action, "bug_trashed_action")
            )
            for (orphan in lingeringTrashed) {
                val rel = ByteFormatter.shortenPath(orphan.absolutePath, storageRoot.absolutePath)
                cleanupItems += CleanupItem.fromSpec(
                    id = "trashed-orphan:${orphan.absolutePath}",
                    path = orphan.absolutePath,
                    category = CleanupCategory.EXPENDABLE_JUNK,
                    sizeBytes = orphan.length(),
                    lastModifiedEpochMs = orphan.lastModified(),
                    spec = CleanupItemSpec.TrashedOrphan(
                        fileName = orphan.name,
                        relPath = rel
                    ),
                    strings = strings,
                    isDirectory = false,
                    checkedByDefault = true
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
                title = strings.get(R.string.bug_thumbnails_title, "bug_thumbnails_title"),
                affectedBytes = thumbBytes,
                affectedCount = thumbFiles.size,
                explanation = strings.get(
                    R.string.bug_thumbnails_desc_format,
                    "bug_thumbnails_desc_format",
                    ByteFormatter.format(thumbBytes)
                ),
                recommendedAction = strings.get(R.string.bug_thumbnails_action, "bug_thumbnails_action")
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
                title = strings.get(R.string.bug_nomedia_title, "bug_nomedia_title"),
                affectedBytes = hiddenMsgBytes,
                affectedCount = hiddenMsgFiles.size,
                explanation = strings.get(
                    R.string.bug_nomedia_desc_format,
                    "bug_nomedia_desc_format",
                    ByteFormatter.format(hiddenMsgBytes)
                ),
                recommendedAction = strings.get(R.string.bug_nomedia_action, "bug_nomedia_action")
            )
        }

        return findings to cleanupItems
    }

    companion object {
        /** Android empties its Trash in a daily job, so give it a week before calling a file stuck. */
        const val EXPIRY_GRACE_MS = 7L * 24L * 3_600_000L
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
