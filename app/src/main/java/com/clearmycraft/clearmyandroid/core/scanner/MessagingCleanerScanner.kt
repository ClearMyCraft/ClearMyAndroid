package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.CleanupItemSpec
import com.clearmycraft.clearmyandroid.core.model.MessagingMediaBucket
import com.clearmycraft.clearmyandroid.core.model.MessagingTargetKind
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.File

/**
 * Messaging Media Deep Cleaner for WhatsApp, WhatsApp Business, Telegram, and Signal.
 * Cleanly separates `Sent` files, hidden `.Statuses` caches, stickers/GIFs,
 * voice notes, and large chat videos while NEVER touching received personal photos.
 */
class MessagingCleanerScanner(
    private val exclusionStore: ExclusionStore? = null,
    private val minLargeChatVideoBytes: Long = 15L * 1024L * 1024L,
    private val strings: AppStrings = AppStrings.DefaultEnglish
) {

    private data class BucketTarget(
        val appName: String,
        val bucket: MessagingMediaBucket,
        val targetKind: MessagingTargetKind,
        val relativePath: String
    )

    fun scan(storageRoot: File): List<CleanupItem> {
        if (!storageRoot.exists() || !storageRoot.isDirectory) return emptyList()
        val results = mutableListOf<CleanupItem>()
        val seenPaths = hashSetOf<String>()

        // 1. Structured folder buckets (Sent copies, Hidden .Statuses, Stickers/GIFs, Voice Notes)
        for (target in BUCKET_TARGETS) {
            val dir = File(storageRoot, target.relativePath)
            if (!dir.isDirectory || exclusionStore?.protects(dir.absolutePath) == true) continue
            if (!seenPaths.add(dir.absolutePath)) continue

            val mediaFiles = dir.walkTopDown()
                .filter { it.isFile && !it.name.equals(".nomedia", ignoreCase = true) }
                .toList()
            val totalBytes = mediaFiles.sumOf { it.length() }
            if (mediaFiles.isEmpty() || totalBytes <= 0L) continue

            val rel = ByteFormatter.shortenPath(dir.absolutePath, storageRoot.absolutePath)
            results += CleanupItem.fromSpec(
                id = "msg-bucket:${dir.absolutePath}",
                path = dir.absolutePath,
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = totalBytes,
                lastModifiedEpochMs = dir.lastModified(),
                spec = CleanupItemSpec.MessagingFolderBucket(
                    appName = target.appName,
                    targetKind = target.targetKind,
                    bucket = target.bucket,
                    relPath = rel,
                    fileCount = mediaFiles.size
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = target.bucket.safeDefaultCheck
            )
        }

        // 2. Large received/forwarded chat videos (excluding Sent/ subfolders so never double-counted,
        //    and strictly skipping received photo directories)
        for ((appName, relVideoDir) in CHAT_VIDEO_ROOTS) {
            val videoRoot = File(storageRoot, relVideoDir)
            if (!videoRoot.isDirectory || isExcluded(videoRoot.absolutePath)) continue

            videoRoot.listFiles()?.forEach { child ->
                if (!child.isFile) return@forEach // skips Sent/ and Private/ subdirectories
                val ext = child.extension.lowercase()
                if (ext !in MediaDeclutterScanner.VIDEO_EXTENSIONS) return@forEach
                if (child.length() < minLargeChatVideoBytes) return@forEach
                if (isExcluded(child.absolutePath) || !seenPaths.add(child.absolutePath)) return@forEach

                val rel = ByteFormatter.shortenPath(child.absolutePath, storageRoot.absolutePath)
                results += CleanupItem.fromSpec(
                    id = "msg-vid:${child.absolutePath}",
                    path = child.absolutePath,
                    category = CleanupCategory.MESSAGING_MEDIA,
                    sizeBytes = child.length(),
                    lastModifiedEpochMs = child.lastModified(),
                    spec = CleanupItemSpec.MessagingChatVideo(
                        fileName = child.name,
                        appName = appName,
                        relPath = rel
                    ),
                    strings = strings,
                    isDirectory = false,
                    checkedByDefault = MessagingMediaBucket.LARGE_CHAT_VIDEOS.safeDefaultCheck
                )
            }
        }

        return results.sortedByDescending { it.sizeBytes }
    }

    private fun isExcluded(path: String): Boolean = exclusionStore?.isExcluded(path) == true

    companion object {
        private val BUCKET_TARGETS = listOf(
            // Sent files. A photo taken inside the chat app exists only here, so never selected.
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, MessagingTargetKind.SENT_IMAGES, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent"),
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, MessagingTargetKind.SENT_VIDEOS, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent"),
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, MessagingTargetKind.SENT_AUDIO, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Audio/Sent"),
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, MessagingTargetKind.SENT_DOCUMENTS, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Documents/Sent"),
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, MessagingTargetKind.SENT_IMAGES_LEGACY, "WhatsApp/Media/WhatsApp Images/Sent"),
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, MessagingTargetKind.SENT_VIDEOS_LEGACY, "WhatsApp/Media/WhatsApp Video/Sent"),

            // WhatsApp Business Sent files
            BucketTarget("WhatsApp Business", MessagingMediaBucket.SENT_COPIES, MessagingTargetKind.SENT_IMAGES, "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Images/Sent"),
            BucketTarget("WhatsApp Business", MessagingMediaBucket.SENT_COPIES, MessagingTargetKind.SENT_VIDEOS, "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Video/Sent"),

            // Hidden .Statuses 24h story caches (safe default checked = true)
            BucketTarget("WhatsApp", MessagingMediaBucket.HIDDEN_STATUSES, MessagingTargetKind.HIDDEN_STATUSES, "Android/media/com.whatsapp/WhatsApp/Media/.Statuses"),
            BucketTarget("WhatsApp", MessagingMediaBucket.HIDDEN_STATUSES, MessagingTargetKind.HIDDEN_STATUSES_LEGACY, "WhatsApp/Media/.Statuses"),
            BucketTarget("WhatsApp Business", MessagingMediaBucket.HIDDEN_STATUSES, MessagingTargetKind.HIDDEN_STATUSES, "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses"),

            // Stickers and animated GIFs, which the app cannot always download again
            BucketTarget("WhatsApp", MessagingMediaBucket.STICKERS_GIFS, MessagingTargetKind.STICKERS_CACHE, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Stickers"),
            BucketTarget("WhatsApp", MessagingMediaBucket.STICKERS_GIFS, MessagingTargetKind.ANIMATED_GIFS, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Animated Gifs"),
            BucketTarget("WhatsApp", MessagingMediaBucket.STICKERS_GIFS, MessagingTargetKind.STICKERS_LEGACY, "WhatsApp/Media/WhatsApp Stickers"),

            // Voice Notes (opt-in review, checkedByDefault = false)
            BucketTarget("WhatsApp", MessagingMediaBucket.VOICE_NOTES, MessagingTargetKind.VOICE_NOTES, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes"),
            BucketTarget("WhatsApp", MessagingMediaBucket.VOICE_NOTES, MessagingTargetKind.VOICE_NOTES_LEGACY, "WhatsApp/Media/WhatsApp Voice Notes"),
            BucketTarget("Telegram", MessagingMediaBucket.VOICE_NOTES, MessagingTargetKind.AUDIO_VOICE_NOTES, "Android/media/org.telegram.messenger/Telegram/Telegram Audio")
        )

        private val CHAT_VIDEO_ROOTS = listOf(
            "WhatsApp" to "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video",
            "WhatsApp" to "WhatsApp/Media/WhatsApp Video",
            "WhatsApp Business" to "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Video",
            "Telegram" to "Android/media/org.telegram.messenger/Telegram/Telegram Video",
            "Telegram" to "Movies/Telegram",
            "Signal" to "Movies/Signal"
        )
    }
}
