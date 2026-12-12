package com.clearmycraft.clearmyandroid.core.demo

import com.clearmycraft.clearmyandroid.core.model.AdwareSuspectEntry
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.ForegroundPopupEvent
import com.clearmycraft.clearmyandroid.core.model.InstalledAppEntry
import com.clearmycraft.clearmyandroid.core.model.MessagingMediaBucket
import com.clearmycraft.clearmyandroid.core.model.PushRiskSeverity
import com.clearmycraft.clearmyandroid.core.model.PushSiteAuditRecord
import com.clearmycraft.clearmyandroid.core.model.QuarantineEntry
import com.clearmycraft.clearmyandroid.core.model.ScanSnapshot
import com.clearmycraft.clearmyandroid.core.model.SpaceNode
import com.clearmycraft.clearmyandroid.core.model.StorageOverview
import com.clearmycraft.clearmyandroid.core.model.WebApkEntry
import com.clearmycraft.clearmyandroid.core.safety.CleanedHistoryItem
import com.clearmycraft.clearmyandroid.core.safety.CleanupSessionRecord
import com.clearmycraft.clearmyandroid.core.scanner.FolderGrowthDelta
import com.clearmycraft.clearmyandroid.core.scanner.StorageBugFinding
import com.clearmycraft.clearmyandroid.core.scanner.StorageTrendReport
import com.clearmycraft.clearmyandroid.core.scanner.SystemStorageExplainer

/**
 * Synthetic showcase dataset modeling a 256 GB Android phone so users and CI reviewers
 * can explore Smart Care, Scam Push & Pop-Up Shield, CorpseFinder, Deep Messaging Cleaner,
 * Perceptual Photo Declutter, "Other" Storage Explainer, Storage Trends, Unused Apps (60+ days),
 * Cleanup History, Media Squeezer, and Trash safely with zero real disk writes.
 */
object DemoRepository {

    private const val MB = 1024L * 1024L
    private const val GB = 1024L * MB

    fun buildSnapshot(nowMs: Long = System.currentTimeMillis()): ScanSnapshot {
        val smartCareItems = listOf(
            // Orphaned APK Installers
            CleanupItem(
                id = "demo-apk-1",
                path = "/storage/emulated/0/Download/org.telegram.messenger_11.5.2_arm64.apk",
                title = "Telegram (v11.5.2)",
                subtitle = "Download/org.telegram.messenger_11.5.2_arm64.apk · Outdated Version",
                category = CleanupCategory.ORPHANED_APKS,
                sizeBytes = 84L * MB,
                lastModifiedEpochMs = nowMs - 18L * 86_400_000L,
                checkedByDefault = true,
                badge = "Outdated Version",
                associatedPackage = "org.telegram.messenger"
            ),
            CleanupItem(
                id = "demo-apk-2",
                path = "/storage/emulated/0/Download/org.videolan.vlc_3.6.3.apk",
                title = "VLC for Android (v3.6.3)",
                subtitle = "Download/org.videolan.vlc_3.6.3.apk · Already Installed",
                category = CleanupCategory.ORPHANED_APKS,
                sizeBytes = 46L * MB,
                lastModifiedEpochMs = nowMs - 9L * 86_400_000L,
                checkedByDefault = true,
                badge = "Already Installed",
                associatedPackage = "org.videolan.vlc"
            ),
            CleanupItem(
                id = "demo-apk-3",
                path = "/storage/emulated/0/Apk/OpenWorld_AssetBundle_v5.1.xapk",
                title = "OpenWorld_AssetBundle_v5.1.xapk (XAPK)",
                subtitle = "Apk/OpenWorld_AssetBundle_v5.1.xapk · Standalone APK",
                category = CleanupCategory.ORPHANED_APKS,
                sizeBytes = 612L * MB,
                lastModifiedEpochMs = nowMs - 45L * 86_400_000L,
                checkedByDefault = false,
                badge = "Standalone APK"
            ),

            // CorpseFinder — Uninstalled App Leftovers
            CleanupItem(
                id = "demo-corpse-1",
                path = "/storage/emulated/0/Android/media/com.activision.callofduty.shooter",
                title = "Call of Duty Mobile Leftover Media",
                subtitle = "Android/media/com.activision.callofduty.shooter · 342 orphaned files (uninstalled)",
                category = CleanupCategory.APP_CORPSES,
                sizeBytes = 2_866L * MB,
                lastModifiedEpochMs = nowMs - 62L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = true,
                badge = "Verified Corpse",
                associatedPackage = "com.activision.callofduty.shooter"
            ),
            CleanupItem(
                id = "demo-corpse-2",
                path = "/storage/emulated/0/Android/media/com.lemon.lvoverseas",
                title = "CapCut Leftover Media",
                subtitle = "Android/media/com.lemon.lvoverseas · 94 orphaned render caches (uninstalled)",
                category = CleanupCategory.APP_CORPSES,
                sizeBytes = 1_420L * MB,
                lastModifiedEpochMs = nowMs - 31L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = true,
                badge = "Verified Corpse",
                associatedPackage = "com.lemon.lvoverseas"
            ),
            CleanupItem(
                id = "demo-corpse-3",
                path = "/storage/emulated/0/Movies/TikTok",
                title = "TikTok Leftovers",
                subtitle = "Movies/TikTok · 47 leftover drafts (com.zhiliaoapp.musically not installed)",
                category = CleanupCategory.APP_CORPSES,
                sizeBytes = 690L * MB,
                lastModifiedEpochMs = nowMs - 25L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = false,
                badge = "Uninstalled App Folder",
                associatedPackage = "com.zhiliaoapp.musically"
            ),

            // Expendable Junk, Logs & Expired .trashed-* MediaStore Bug Orphans
            CleanupItem(
                id = "demo-junk-1",
                path = "/storage/emulated/0/DCIM/.thumbnails",
                title = "DCIM Thumbnail Cache",
                subtitle = "DCIM/.thumbnails · 4,812 cached thumbnails",
                category = CleanupCategory.EXPENDABLE_JUNK,
                sizeBytes = 1_120L * MB,
                lastModifiedEpochMs = nowMs - 2L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = true,
                badge = "Thumbnail Cache"
            ),
            CleanupItem(
                id = "demo-junk-trashed",
                path = "/storage/emulated/0/DCIM/Camera/.trashed-1721004000-PXL_RawClip.mp4",
                title = ".trashed-1721004000-PXL_RawClip.mp4",
                subtitle = "DCIM/Camera · Expired 68 days ago (MediaStore .trashed bug)",
                category = CleanupCategory.EXPENDABLE_JUNK,
                sizeBytes = 418L * MB,
                lastModifiedEpochMs = nowMs - 68L * 86_400_000L,
                checkedByDefault = true,
                badge = "Expired .trashed Bug"
            ),
            CleanupItem(
                id = "demo-junk-2",
                path = "/storage/emulated/0/Pictures/.thumbnails",
                title = "Pictures Thumbnail Cache",
                subtitle = "Pictures/.thumbnails · 1,640 cached thumbnails",
                category = CleanupCategory.EXPENDABLE_JUNK,
                sizeBytes = 384L * MB,
                lastModifiedEpochMs = nowMs - 4L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = true,
                badge = "Thumbnail Cache"
            ),
            CleanupItem(
                id = "demo-junk-3",
                path = "/storage/emulated/0/Download/crash_dump_renderer_2026.hprof",
                title = "crash_dump_renderer_2026.hprof",
                subtitle = "Download/crash_dump_renderer_2026.hprof",
                category = CleanupCategory.EXPENDABLE_JUNK,
                sizeBytes = 236L * MB,
                lastModifiedEpochMs = nowMs - 14L * 86_400_000L,
                checkedByDefault = true,
                badge = "Crash Dump"
            ),

            // Empty Folders
            CleanupItem(
                id = "demo-empty-1",
                path = "/storage/emulated/0/Download/ExportedArchives_2024",
                title = "ExportedArchives_2024",
                subtitle = "Download/ExportedArchives_2024 · 7 nested empty folders",
                category = CleanupCategory.EMPTY_FOLDERS,
                sizeBytes = 28_672L,
                lastModifiedEpochMs = nowMs - 90L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = true,
                badge = "7 Empty Dirs"
            ),
            CleanupItem(
                id = "demo-empty-2",
                path = "/storage/emulated/0/Documents/OldScannerTemp",
                title = "OldScannerTemp",
                subtitle = "Documents/OldScannerTemp · 3 nested empty folders",
                category = CleanupCategory.EMPTY_FOLDERS,
                sizeBytes = 12_288L,
                lastModifiedEpochMs = nowMs - 55L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = true,
                badge = "3 Empty Dirs"
            )
        )

        val declutterItems = listOf(
            CleanupItem(
                id = "demo-dup-orig-1",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20260814_Sunset_4K.mp4",
                title = "PXL_20260814_Sunset_4K.mp4",
                subtitle = "DCIM/Camera/PXL_20260814_Sunset_4K.mp4 · SHA-256 9f4c2a1e (Oldest original preserved)",
                category = CleanupCategory.EXACT_DUPLICATES,
                sizeBytes = 428L * MB,
                lastModifiedEpochMs = nowMs - 40L * 86_400_000L,
                checkedByDefault = false,
                badge = "Original (Kept)",
                duplicateGroupId = "dup-9f4c2a1e",
                sha256Hex = "9f4c2a1e84b019c3d41e78a91b2201ff8821cc42771a0e55d99124ab881c4401"
            ),
            CleanupItem(
                id = "demo-dup-copy-1a",
                path = "/storage/emulated/0/Download/PXL_20260814_Sunset_4K (1).mp4",
                title = "PXL_20260814_Sunset_4K (1).mp4",
                subtitle = "Download/PXL_20260814_Sunset_4K (1).mp4 · Exact SHA-256 match",
                category = CleanupCategory.EXACT_DUPLICATES,
                sizeBytes = 428L * MB,
                lastModifiedEpochMs = nowMs - 38L * 86_400_000L,
                checkedByDefault = true,
                badge = "Exact Duplicate",
                duplicateGroupId = "dup-9f4c2a1e",
                sha256Hex = "9f4c2a1e84b019c3d41e78a91b2201ff8821cc42771a0e55d99124ab881c4401"
            ),
            CleanupItem(
                id = "demo-dup-copy-1b",
                path = "/storage/emulated/0/Movies/PXL_20260814_Sunset_4K_copy.mp4",
                title = "PXL_20260814_Sunset_4K_copy.mp4",
                subtitle = "Movies/PXL_20260814_Sunset_4K_copy.mp4 · Exact SHA-256 match",
                category = CleanupCategory.EXACT_DUPLICATES,
                sizeBytes = 428L * MB,
                lastModifiedEpochMs = nowMs - 20L * 86_400_000L,
                checkedByDefault = true,
                badge = "Exact Duplicate",
                duplicateGroupId = "dup-9f4c2a1e",
                sha256Hex = "9f4c2a1e84b019c3d41e78a91b2201ff8821cc42771a0e55d99124ab881c4401"
            ),

            CleanupItem(
                id = "demo-burst-best-1",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20261103_Portrait_02.jpg",
                title = "PXL_20261103_Portrait_02.jpg",
                subtitle = "DCIM/Camera · dHash a47c19e2 · Sharpness 218 (Best shot preserved)",
                category = CleanupCategory.SIMILAR_BURSTS,
                sizeBytes = 9L * MB,
                lastModifiedEpochMs = nowMs - 6L * 86_400_000L,
                checkedByDefault = false,
                badge = "Best Shot (Kept)",
                duplicateGroupId = "burst-a47c19e2"
            ),
            CleanupItem(
                id = "demo-burst-alt-1a",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20261103_Portrait_01.jpg",
                title = "PXL_20261103_Portrait_01.jpg",
                subtitle = "DCIM/Camera · Similar to Portrait_02.jpg (dHash Δ3 · Sharpness 94)",
                category = CleanupCategory.SIMILAR_BURSTS,
                sizeBytes = 8L * MB,
                lastModifiedEpochMs = nowMs - 6L * 86_400_000L,
                checkedByDefault = true,
                badge = "Similar Burst",
                duplicateGroupId = "burst-a47c19e2"
            ),
            CleanupItem(
                id = "demo-burst-alt-1b",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20261103_Portrait_03.jpg",
                title = "PXL_20261103_Portrait_03.jpg",
                subtitle = "DCIM/Camera · Similar to Portrait_02.jpg (dHash Δ5 · Sharpness 62)",
                category = CleanupCategory.SIMILAR_BURSTS,
                sizeBytes = 8L * MB,
                lastModifiedEpochMs = nowMs - 6L * 86_400_000L,
                checkedByDefault = true,
                badge = "Similar Burst",
                duplicateGroupId = "burst-a47c19e2"
            ),

            CleanupItem(
                id = "demo-blur-1",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20261029_NightStreet_Blur.jpg",
                title = "PXL_20261029_NightStreet_Blur.jpg",
                subtitle = "DCIM/Camera · Low Laplacian sharpness (14.2)",
                category = CleanupCategory.BLURRY_PHOTOS,
                sizeBytes = 11L * MB,
                lastModifiedEpochMs = nowMs - 10L * 86_400_000L,
                checkedByDefault = false,
                badge = "Blurry Photo"
            ),

            CleanupItem(
                id = "demo-msg-sent-vid",
                path = "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent",
                title = "WhatsApp · Sent Videos",
                subtitle = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent · 96 files",
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = 1_140L * MB,
                lastModifiedEpochMs = nowMs - 2L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = true,
                badge = MessagingMediaBucket.SENT_COPIES.label
            ),
            CleanupItem(
                id = "demo-msg-statuses",
                path = "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
                title = "WhatsApp · Hidden .Statuses Cache",
                subtitle = "Android/media/com.whatsapp/WhatsApp/Media/.Statuses · 184 files",
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = 368L * MB,
                lastModifiedEpochMs = nowMs - 1L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = true,
                badge = MessagingMediaBucket.HIDDEN_STATUSES.label
            ),
            CleanupItem(
                id = "demo-msg-sent-img",
                path = "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent",
                title = "WhatsApp · Sent Images",
                subtitle = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent · 412 files",
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = 294L * MB,
                lastModifiedEpochMs = nowMs - 3L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = true,
                badge = MessagingMediaBucket.SENT_COPIES.label
            ),
            CleanupItem(
                id = "demo-msg-voice",
                path = "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Audio",
                title = "Telegram · Audio & Voice Notes",
                subtitle = "Android/media/org.telegram.messenger/Telegram/Telegram Audio · 230 files",
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = 418L * MB,
                lastModifiedEpochMs = nowMs - 4L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = false,
                badge = MessagingMediaBucket.VOICE_NOTES.label
            ),

            CleanupItem(
                id = "demo-vid-1",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20261002_Concert_4K60.mp4",
                title = "PXL_20261002_Concert_4K60.mp4",
                subtitle = "DCIM/Camera/PXL_20261002_Concert_4K60.mp4 · 2.45 GB video",
                category = CleanupCategory.LARGE_VIDEOS,
                sizeBytes = 2_510L * MB,
                lastModifiedEpochMs = nowMs - 28L * 86_400_000L,
                checkedByDefault = false,
                badge = "100 MB+ Video"
            ),

            CleanupItem(
                id = "demo-shot-rec",
                path = "/storage/emulated/0/Movies/Screen recordings/Screen_recording_20261015_Demo.mp4",
                title = "Screen_recording_20261015_Demo.mp4",
                subtitle = "Movies/Screen recordings/Screen_recording_20261015_Demo.mp4",
                category = CleanupCategory.SCREENSHOTS,
                sizeBytes = 312L * MB,
                lastModifiedEpochMs = nowMs - 22L * 86_400_000L,
                checkedByDefault = false,
                badge = "Screen Recording"
            ),
            CleanupItem(
                id = "demo-shot-1",
                path = "/storage/emulated/0/Pictures/Screenshots/Screenshot_20260711-BoardingPass.png",
                title = "Screenshot_20260711-BoardingPass.png",
                subtitle = "Pictures/Screenshots/Screenshot_20260711-BoardingPass.png",
                category = CleanupCategory.SCREENSHOTS,
                sizeBytes = 8L * MB,
                lastModifiedEpochMs = nowMs - 75L * 86_400_000L,
                checkedByDefault = false,
                badge = "Old Screenshot"
            )
        )

        val spaceRoot = SpaceNode(
            name = "Internal Storage",
            path = "/storage/emulated/0",
            sizeBytes = 114_800L * MB,
            isDirectory = true,
            itemCount = 19_480,
            children = listOf(
                SpaceNode(
                    name = "DCIM",
                    path = "/storage/emulated/0/DCIM",
                    sizeBytes = 52_400L * MB,
                    isDirectory = true,
                    itemCount = 8_920,
                    children = listOf(
                        SpaceNode("Camera", "/storage/emulated/0/DCIM/Camera", 49_800L * MB, true, 4_012),
                        SpaceNode("Restored", "/storage/emulated/0/DCIM/Restored", 1_480L * MB, true, 96),
                        SpaceNode(".thumbnails", "/storage/emulated/0/DCIM/.thumbnails", 1_120L * MB, true, 4_812)
                    )
                ),
                SpaceNode(
                    name = "Android",
                    path = "/storage/emulated/0/Android",
                    sizeBytes = 24_600L * MB,
                    isDirectory = true,
                    itemCount = 6_410,
                    children = listOf(
                        SpaceNode(
                            name = "media",
                            path = "/storage/emulated/0/Android/media",
                            sizeBytes = 24_600L * MB,
                            isDirectory = true,
                            itemCount = 6_410,
                            children = listOf(
                                SpaceNode("org.telegram.messenger", "/storage/emulated/0/Android/media/org.telegram.messenger", 8_420L * MB, true, 2_190),
                                SpaceNode("com.whatsapp", "/storage/emulated/0/Android/media/com.whatsapp", 7_110L * MB, true, 3_420),
                                SpaceNode("com.activision.callofduty.shooter", "/storage/emulated/0/Android/media/com.activision.callofduty.shooter", 2_866L * MB, true, 342),
                                SpaceNode("com.instagram.android", "/storage/emulated/0/Android/media/com.instagram.android", 1_890L * MB, true, 210),
                                SpaceNode("com.lemon.lvoverseas", "/storage/emulated/0/Android/media/com.lemon.lvoverseas", 1_420L * MB, true, 94)
                            )
                        )
                    )
                ),
                SpaceNode(
                    name = "Movies",
                    path = "/storage/emulated/0/Movies",
                    sizeBytes = 18_900L * MB,
                    isDirectory = true,
                    itemCount = 148,
                    children = listOf(
                        SpaceNode("OfflineCinema", "/storage/emulated/0/Movies/OfflineCinema", 11_400L * MB, true, 14),
                        SpaceNode("Screen recordings", "/storage/emulated/0/Movies/Screen recordings", 5_180L * MB, true, 39),
                        SpaceNode("TikTok", "/storage/emulated/0/Movies/TikTok", 690L * MB, true, 47)
                    )
                ),
                SpaceNode(
                    name = "Download",
                    path = "/storage/emulated/0/Download",
                    sizeBytes = 10_300L * MB,
                    isDirectory = true,
                    itemCount = 612,
                    children = listOf(
                        SpaceNode("OfflineMaps_Europe.mbtiles", "/storage/emulated/0/Download/OfflineMaps_Europe.mbtiles", 3_840L * MB, false, 1),
                        SpaceNode("ArchiveBackups", "/storage/emulated/0/Download/ArchiveBackups", 2_920L * MB, true, 44),
                        SpaceNode("OpenWorld_AssetBundle_v5.1.xapk", "/storage/emulated/0/Download/OpenWorld_AssetBundle_v5.1.xapk", 612L * MB, false, 1),
                        SpaceNode("PXL_20260814_Sunset_4K (1).mp4", "/storage/emulated/0/Download/PXL_20260814_Sunset_4K (1).mp4", 428L * MB, false, 1)
                    )
                ),
                SpaceNode(
                    name = "Pictures",
                    path = "/storage/emulated/0/Pictures",
                    sizeBytes = 5_400L * MB,
                    isDirectory = true,
                    itemCount = 2_490,
                    children = listOf(
                        SpaceNode("Screenshots", "/storage/emulated/0/Pictures/Screenshots", 2_640L * MB, true, 648),
                        SpaceNode("EditedRAW", "/storage/emulated/0/Pictures/EditedRAW", 2_376L * MB, true, 202),
                        SpaceNode(".thumbnails", "/storage/emulated/0/Pictures/.thumbnails", 384L * MB, true, 1_640)
                    )
                ),
                SpaceNode(
                    name = "Music & Podcasts",
                    path = "/storage/emulated/0/Music",
                    sizeBytes = 3_200L * MB,
                    isDirectory = true,
                    itemCount = 900
                )
            )
        )

        val installedApps = listOf(
            InstalledAppEntry(
                packageName = "org.telegram.messenger",
                label = "Telegram",
                versionName = "11.6.1",
                apkSizeBytes = 92L * MB,
                sharedMediaBytes = 8_420L * MB,
                lastUpdatedEpochMs = nowMs - 3L * 86_400_000L,
                daysSinceUsed = 0
            ),
            InstalledAppEntry(
                packageName = "com.whatsapp",
                label = "WhatsApp Messenger",
                versionName = "2.25.4.76",
                apkSizeBytes = 114L * MB,
                sharedMediaBytes = 7_110L * MB,
                lastUpdatedEpochMs = nowMs - 2L * 86_400_000L,
                daysSinceUsed = 1
            ),
            InstalledAppEntry(
                packageName = "com.instagram.android",
                label = "Instagram",
                versionName = "364.0.0.42",
                apkSizeBytes = 148L * MB,
                sharedMediaBytes = 1_890L * MB,
                lastUpdatedEpochMs = nowMs - 5L * 86_400_000L,
                daysSinceUsed = 2
            ),
            InstalledAppEntry(
                packageName = "com.spotify.music",
                label = "Spotify",
                versionName = "9.0.14",
                apkSizeBytes = 136L * MB,
                sharedMediaBytes = 1_240L * MB,
                lastUpdatedEpochMs = nowMs - 6L * 86_400_000L,
                daysSinceUsed = 4
            ),
            InstalledAppEntry(
                packageName = "com.discord",
                label = "Discord",
                versionName = "265.14",
                apkSizeBytes = 162L * MB,
                sharedMediaBytes = 420L * MB,
                lastUpdatedEpochMs = nowMs - 8L * 86_400_000L,
                daysSinceUsed = 68
            ),
            InstalledAppEntry(
                packageName = "org.mozilla.firefox",
                label = "Firefox Browser",
                versionName = "135.0.1",
                apkSizeBytes = 128L * MB,
                sharedMediaBytes = 42L * MB,
                lastUpdatedEpochMs = nowMs - 4L * 86_400_000L,
                daysSinceUsed = 94
            ),
            InstalledAppEntry(
                packageName = "org.videolan.vlc",
                label = "VLC for Android",
                versionName = "3.6.3",
                apkSizeBytes = 48L * MB,
                sharedMediaBytes = 18L * MB,
                lastUpdatedEpochMs = nowMs - 19L * 86_400_000L,
                daysSinceUsed = 142
            )
        )

        val overview = StorageOverview(
            totalBytes = 256L * GB,
            usedBytes = 184L * GB + 600L * MB,
            freeBytes = 71L * GB + 400L * MB
        )

        val systemBuckets = SystemStorageExplainer().explainOtherAndSystem(
            storageOverview = overview,
            mappedSharedStorageBytes = spaceRoot.sizeBytes,
            installedAppsApkBytes = installedApps.sumOf { it.apkSizeBytes },
            corpseBytes = smartCareItems.filter { it.category == CleanupCategory.APP_CORPSES }.sumOf { it.sizeBytes },
            messagingBytes = declutterItems.filter { it.category == CleanupCategory.MESSAGING_MEDIA }.sumOf { it.sizeBytes },
            thumbnailAndTrashedBytes = 1_922L * MB
        )

        val storageBugs = listOf(
            StorageBugFinding(
                id = "bug-mediastore-trashed",
                title = "Lingering .trashed-* MediaStore Orphans (68 Days Old)",
                affectedBytes = 418L * MB,
                affectedCount = 1,
                explanation = "Android MediaStore trash sometimes fails to purge expired .trashed-* files after 30 days, leaving hidden orphan media on disk.",
                recommendedAction = "Checked in Care → Expendable Junk & Logs for safe quarantine."
            ),
            StorageBugFinding(
                id = "bug-oversized-thumbnails",
                title = "Oversized .thumbnails Index Bloat",
                affectedBytes = 1_504L * MB,
                affectedCount = 6_452,
                explanation = "Gallery thumbnail indexes have grown to 1.47 GB from previously deleted photos and videos.",
                recommendedAction = "Clean .thumbnails in Care — active photo thumbnails regenerate on demand."
            ),
            StorageBugFinding(
                id = "bug-unindexed-messaging",
                title = "Hidden .nomedia Messaging Cache",
                affectedBytes = 1_802L * MB,
                affectedCount = 692,
                explanation = "Hidden .nomedia markers hide Sent duplicate copies and .Statuses from your Gallery, inflating \"Other\" storage.",
                recommendedAction = "Review Declutter → Messaging Deep Cleaner."
            )
        )

        val storageTrend = StorageTrendReport(
            previousScanEpochMs = nowMs - 7L * 86_400_000L,
            currentScanEpochMs = nowMs,
            totalUsedDeltaBytes = 1_268L * MB,
            fastestGrowingBuckets = listOf(
                FolderGrowthDelta("Android", 23_780L * MB, 24_600L * MB, 820L * MB),
                FolderGrowthDelta("DCIM", 52_040L * MB, 52_400L * MB, 360L * MB),
                FolderGrowthDelta("Download", 10_212L * MB, 10_300L * MB, 88L * MB),
                FolderGrowthDelta("Movies", 18_900L * MB, 18_900L * MB, 0L)
            )
        )

        val webApks = listOf(
            WebApkEntry(
                packageName = "org.chromium.webapk.a91f4c0283d1",
                label = "System Security Alert",
                boundOriginUrl = "https://device-protection-renew.top/pwa-alert",
                originDomain = "device-protection-renew.top",
                hostBrowserPackage = "com.android.chrome",
                apkSizeBytes = 480L * 1024L,
                installedAtEpochMs = nowMs - 4L * 86_400_000L,
                riskScore = 94,
                severity = PushRiskSeverity.CRITICAL_SCAREWARE,
                riskReasons = listOf(
                    "Scareware threat lure (\"security alert\")",
                    "High-abuse push domain TLD (.top)"
                )
            )
        )

        val adwareSuspects = listOf(
            AdwareSuspectEntry(
                packageName = "com.flash.torch.overlay.helper",
                displayLabel = "[Unnamed APK · com.flash.torch.overlay.helper]",
                hasBlankOrInvisibleLabel = true,
                hasLauncherIcon = false,
                canDrawOverlays = true,
                usesFullScreenIntent = true,
                isDeviceAdmin = false,
                isSideloaded = true,
                installerPackage = null,
                riskScore = 100,
                riskReasons = listOf(
                    "Blank or invisible app name",
                    "Hidden from app drawer (no launcher icon)",
                    "Active Draw-Over-Apps pop-up permission",
                    "Full-screen lock-screen pop-up intent",
                    "Sideloaded outside verified app stores"
                ),
                apkSizeBytes = 19L * MB
            ),
            AdwareSuspectEntry(
                packageName = "com.quickdoc.floating.toolbar",
                displayLabel = "QuickDoc Floating Bar",
                hasBlankOrInvisibleLabel = false,
                hasLauncherIcon = true,
                canDrawOverlays = true,
                usesFullScreenIntent = false,
                isDeviceAdmin = false,
                isSideloaded = true,
                installerPackage = "com.android.packageinstaller",
                riskScore = 50,
                riskReasons = listOf(
                    "Active Draw-Over-Apps pop-up permission",
                    "Sideloaded outside verified app stores"
                ),
                apkSizeBytes = 34L * MB
            )
        )

        val recentPopupTimeline = listOf(
            ForegroundPopupEvent(
                packageName = "com.flash.torch.overlay.helper",
                appLabel = "[Unnamed APK · com.flash.torch.overlay.helper]",
                className = "com.adsdk.interstitial.FullScreenAdActivity",
                timestampEpochMs = nowMs - 95_000L,
                riskScore = 100,
                riskBadges = listOf("Blank or invisible app name", "Hidden from app drawer")
            ),
            ForegroundPopupEvent(
                packageName = "com.quickdoc.floating.toolbar",
                appLabel = "QuickDoc Floating Bar",
                className = "com.quickdoc.overlay.PopupPromptActivity",
                timestampEpochMs = nowMs - 11L * 60_000L,
                riskScore = 50,
                riskBadges = listOf("Active Draw-Over-Apps pop-up permission")
            )
        )

        return ScanSnapshot(
            smartCareItems = smartCareItems,
            declutterItems = declutterItems,
            spaceRoot = spaceRoot,
            installedApps = installedApps,
            webApks = webApks,
            adwareSuspects = adwareSuspects,
            recentPopupTimeline = recentPopupTimeline,
            systemBuckets = systemBuckets,
            storageBugs = storageBugs,
            storageTrend = storageTrend,
            storageOverview = overview,
            scannedAtEpochMs = nowMs,
            isDemoMode = true
        )
    }

    fun initialPushAuditRecords(nowMs: Long = System.currentTimeMillis()): List<PushSiteAuditRecord> = listOf(
        PushSiteAuditRecord(
            id = "com.android.chrome|captcha-security-check.xyz",
            domain = "captcha-security-check.xyz",
            browserPackage = "com.android.chrome",
            browserName = "Chrome",
            channelId = "web:https://captcha-security-check.xyz:443;1728400100",
            pushCount = 14,
            blockedCount = 13,
            riskScore = 100,
            severity = PushRiskSeverity.CRITICAL_SCAREWARE,
            reasons = listOf(
                "Scareware threat lure (\"virus\")",
                "High-abuse push domain TLD (.xyz)",
                "Aggressive push spam (14 notifications)"
            ),
            lastTitle = "CRITICAL: 3 Virus Threats Detected!",
            lastBody = "System warning: tap immediately to activate device protection.",
            lastSeenEpochMs = nowMs - 4L * 60_000L,
            isAutoMuted = true,
            hasNativeUnsubscribe = true
        ),
        PushSiteAuditRecord(
            id = "com.sec.android.app.sbrowser|device-protection-renew.top",
            domain = "device-protection-renew.top",
            browserPackage = "com.sec.android.app.sbrowser",
            browserName = "Samsung Internet",
            channelId = "web:https://device-protection-renew.top:443;1728391000",
            pushCount = 9,
            blockedCount = 9,
            riskScore = 94,
            severity = PushRiskSeverity.CRITICAL_SCAREWARE,
            reasons = listOf(
                "Scareware threat lure (\"device protection\")",
                "High-abuse push domain TLD (.top)",
                "High push frequency (9 notifications)"
            ),
            lastTitle = "Security Alert: Device Protection Expired",
            lastBody = "Your phone storage & security shield requires urgent action.",
            lastSeenEpochMs = nowMs - 22L * 60_000L,
            isAutoMuted = true,
            hasNativeUnsubscribe = false
        ),
        PushSiteAuditRecord(
            id = "com.android.chrome|prize-spin-winner.click",
            domain = "prize-spin-winner.click",
            browserPackage = "com.android.chrome",
            browserName = "Chrome",
            channelId = "web:https://prize-spin-winner.click:443;1728350000",
            pushCount = 6,
            blockedCount = 0,
            riskScore = 84,
            severity = PushRiskSeverity.CRITICAL_SCAREWARE,
            reasons = listOf(
                "Phishing, prize, or captcha-trap lure (\"verify human\")",
                "High-abuse push domain TLD (.click)"
            ),
            lastTitle = "Verify Human: Unclaimed Gift Card Waiting",
            lastBody = "Complete 1-step robot check before midnight.",
            lastSeenEpochMs = nowMs - 2L * 3_600_000L,
            isAutoMuted = false,
            hasNativeUnsubscribe = true
        )
    )

    fun initialQuarantineEntries(nowMs: Long = System.currentTimeMillis()): List<QuarantineEntry> = listOf(
        QuarantineEntry(
            id = "demo-trash-01",
            quarantinedFileName = "demo-trash-01_com.snapchat.android",
            originalPath = "/storage/emulated/0/Android/media/com.snapchat.android",
            title = "Snapchat Leftover Media",
            categoryName = "Uninstalled App Leftovers",
            sizeBytes = 512L * MB,
            quarantinedAtEpochMs = nowMs - 3_600_000L * 5,
            isDirectory = true
        ),
        QuarantineEntry(
            id = "demo-trash-02",
            quarantinedFileName = "demo-trash-02_discord_258.apk",
            originalPath = "/storage/emulated/0/Download/discord_258_old.apk",
            title = "Discord (v258.9)",
            categoryName = "Orphaned APK Installers",
            sizeBytes = 154L * MB,
            quarantinedAtEpochMs = nowMs - 3_600_000L * 18,
            isDirectory = false
        )
    )

    fun initialCleanupHistorySessions(nowMs: Long = System.currentTimeMillis()): List<CleanupSessionRecord> = listOf(
        CleanupSessionRecord(
            sessionId = "demo-hist-1",
            timestampEpochMs = nowMs - 3_600_000L * 5,
            sectionTitle = "Smart Care",
            totalBytes = 666L * MB,
            items = listOf(
                CleanedHistoryItem(
                    quarantineId = "demo-trash-01",
                    originalPath = "/storage/emulated/0/Android/media/com.snapchat.android",
                    title = "Snapchat Leftover Media",
                    sizeBytes = 512L * MB
                ),
                CleanedHistoryItem(
                    quarantineId = "demo-trash-02",
                    originalPath = "/storage/emulated/0/Download/discord_258_old.apk",
                    title = "Discord (v258.9)",
                    sizeBytes = 154L * MB
                )
            )
        )
    )
}
