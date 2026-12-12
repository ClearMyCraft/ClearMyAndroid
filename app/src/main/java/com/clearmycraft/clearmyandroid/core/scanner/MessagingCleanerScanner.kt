package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.MessagingMediaBucket
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import java.io.File

/**
 * Messaging Media Deep Cleaner for WhatsApp, WhatsApp Business, Telegram, and Signal.
 * Cleanly separates redundant `Sent` copies, hidden `.Statuses` caches, stickers/GIFs,
 * voice notes, and large chat videos while NEVER touching received personal photos.
 */
class MessagingCleanerScanner(
    private val exclusionStore: ExclusionStore? = null,
    private val minLargeChatVideoBytes: Long = 15L * 1024L * 1024L
) {

    private data class BucketTarget(
        val appName: String,
        val bucket: MessagingMediaBucket,
        val title: String,
        val relativePath: String
    )

    fun scan(storageRoot: File): List<CleanupItem> {
        if (!storageRoot.exists() || !storageRoot.isDirectory) return emptyList()
        val results = mutableListOf<CleanupItem>()
        val seenPaths = hashSetOf<String>()

        // 1. Structured folder buckets (Sent copies, Hidden .Statuses, Stickers/GIFs, Voice Notes)
        for (target in BUCKET_TARGETS) {
            val dir = File(storageRoot, target.relativePath)
            if (!dir.isDirectory || isExcluded(dir.absolutePath)) continue
            if (!seenPaths.add(dir.absolutePath)) continue

            val mediaFiles = dir.walkTopDown()
                .filter { it.isFile && !it.name.equals(".nomedia", ignoreCase = true) }
                .toList()
            val totalBytes = mediaFiles.sumOf { it.length() }
            if (mediaFiles.isEmpty() || totalBytes <= 0L) continue

            val rel = ByteFormatter.shortenPath(dir.absolutePath, storageRoot.absolutePath)
            results += CleanupItem(
                id = "msg-bucket:${dir.absolutePath}",
                path = dir.absolutePath,
                title = "${target.appName} · ${target.title}",
                subtitle = "$rel · ${mediaFiles.size} files",
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = totalBytes,
                lastModifiedEpochMs = dir.lastModified(),
                isDirectory = true,
                checkedByDefault = target.bucket.safeDefaultCheck,
                badge = target.bucket.label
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
                results += CleanupItem(
                    id = "msg-vid:${child.absolutePath}",
                    path = child.absolutePath,
                    title = child.name,
                    subtitle = "$rel · $appName video",
                    category = CleanupCategory.MESSAGING_MEDIA,
                    sizeBytes = child.length(),
                    lastModifiedEpochMs = child.lastModified(),
                    isDirectory = false,
                    checkedByDefault = MessagingMediaBucket.LARGE_CHAT_VIDEOS.safeDefaultCheck,
                    badge = "$appName · ${MessagingMediaBucket.LARGE_CHAT_VIDEOS.label}"
                )
            }
        }

        return results.sortedByDescending { it.sizeBytes }
    }

    private fun isExcluded(path: String): Boolean = exclusionStore?.isExcluded(path) == true

    companion object {
        private val BUCKET_TARGETS = listOf(
            // WhatsApp Sent duplicate copies (safe default checked = true)
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, "Sent Images", "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent"),
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, "Sent Videos", "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent"),
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, "Sent Audio", "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Audio/Sent"),
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, "Sent Documents", "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Documents/Sent"),
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, "Sent Images (Legacy)", "WhatsApp/Media/WhatsApp Images/Sent"),
            BucketTarget("WhatsApp", MessagingMediaBucket.SENT_COPIES, "Sent Videos (Legacy)", "WhatsApp/Media/WhatsApp Video/Sent"),

            // WhatsApp Business Sent duplicate copies
            BucketTarget("WhatsApp Business", MessagingMediaBucket.SENT_COPIES, "Sent Images", "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Images/Sent"),
            BucketTarget("WhatsApp Business", MessagingMediaBucket.SENT_COPIES, "Sent Videos", "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Video/Sent"),

            // Hidden .Statuses 24h story caches (safe default checked = true)
            BucketTarget("WhatsApp", MessagingMediaBucket.HIDDEN_STATUSES, "Hidden .Statuses Cache", "Android/media/com.whatsapp/WhatsApp/Media/.Statuses"),
            BucketTarget("WhatsApp", MessagingMediaBucket.HIDDEN_STATUSES, "Hidden .Statuses (Legacy)", "WhatsApp/Media/.Statuses"),
            BucketTarget("WhatsApp Business", MessagingMediaBucket.HIDDEN_STATUSES, "Hidden .Statuses Cache", "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses"),

            // Stickers & Animated GIFs
            BucketTarget("WhatsApp", MessagingMediaBucket.STICKERS_GIFS, "Stickers Cache", "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Stickers"),
            BucketTarget("WhatsApp", MessagingMediaBucket.STICKERS_GIFS, "Animated GIFs", "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Animated Gifs"),
            BucketTarget("WhatsApp", MessagingMediaBucket.STICKERS_GIFS, "Stickers (Legacy)", "WhatsApp/Media/WhatsApp Stickers"),

            // Voice Notes (opt-in review, checkedByDefault = false)
            BucketTarget("WhatsApp", MessagingMediaBucket.VOICE_NOTES, "Voice Notes", "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes"),
            BucketTarget("WhatsApp", MessagingMediaBucket.VOICE_NOTES, "Voice Notes (Legacy)", "WhatsApp/Media/WhatsApp Voice Notes"),
            BucketTarget("Telegram", MessagingMediaBucket.VOICE_NOTES, "Audio & Voice Notes", "Android/media/org.telegram.messenger/Telegram/Telegram Audio")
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
