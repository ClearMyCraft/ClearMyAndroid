package com.clearmycraft.clearmyandroid.core.demo

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.InstalledAppEntry
import com.clearmycraft.clearmyandroid.core.model.QuarantineEntry
import com.clearmycraft.clearmyandroid.core.model.ScanSnapshot
import com.clearmycraft.clearmyandroid.core.model.SpaceNode
import com.clearmycraft.clearmyandroid.core.model.StorageOverview

/**
 * Synthetic showcase dataset modeling a 256 GB Pixel / Galaxy phone so users and CI reviewers
 * can explore every Smart Care, CorpseFinder, Declutter, Space Lens, Apps, and Trash workflow
 * safely with zero real disk reads or writes.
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
                path = "/storage/emulated/0/Apk/GenshinImpact_Bundle_v5.1.xapk",
                title = "GenshinImpact_Bundle_v5.1.xapk (XAPK)",
                subtitle = "Apk/GenshinImpact_Bundle_v5.1.xapk · Standalone APK",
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
                sizeBytes = 3_284L * MB,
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

            // Expendable Junk & Logs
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
            // Exact SHA-256 Duplicates (Original unchecked, copies checked!)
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

            // Large Videos (100 MB+)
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
                id = "demo-vid-2",
                path = "/storage/emulated/0/Movies/ScreenRecorder_Gameplay_1440p.mp4",
                title = "ScreenRecorder_Gameplay_1440p.mp4",
                subtitle = "Movies/ScreenRecorder_Gameplay_1440p.mp4 · 1.18 GB video",
                category = CleanupCategory.LARGE_VIDEOS,
                sizeBytes = 1_208L * MB,
                lastModifiedEpochMs = nowMs - 15L * 86_400_000L,
                checkedByDefault = false,
                badge = "100 MB+ Video"
            ),

            // Old Screenshots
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
            ),
            CleanupItem(
                id = "demo-shot-2",
                path = "/storage/emulated/0/Pictures/Screenshots/Screenshot_20260819-ReceiptOrder.png",
                title = "Screenshot_20260819-ReceiptOrder.png",
                subtitle = "Pictures/Screenshots/Screenshot_20260819-ReceiptOrder.png",
                category = CleanupCategory.SCREENSHOTS,
                sizeBytes = 6L * MB,
                lastModifiedEpochMs = nowMs - 48L * 86_400_000L,
                checkedByDefault = false,
                badge = "Old Screenshot"
            ),

            // Messaging Media Clutter
            CleanupItem(
                id = "demo-msg-1",
                path = "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Video",
                title = "Telegram Video Cache",
                subtitle = "Android/media/org.telegram.messenger/Telegram/Telegram Video · 318 media files",
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = 3_180L * MB,
                lastModifiedEpochMs = nowMs - 1L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = false,
                badge = "Telegram"
            ),
            CleanupItem(
                id = "demo-msg-2",
                path = "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video",
                title = "WhatsApp Video",
                subtitle = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video · 264 media files",
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = 1_940L * MB,
                lastModifiedEpochMs = nowMs - 2L * 86_400_000L,
                isDirectory = true,
                checkedByDefault = false,
                badge = "WhatsApp"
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
                                SpaceNode("com.activision.callofduty.shooter", "/storage/emulated/0/Android/media/com.activision.callofduty.shooter", 2_840L * MB, true, 342),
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
                        SpaceNode("ScreenRecorder", "/storage/emulated/0/Movies/ScreenRecorder", 5_180L * MB, true, 39),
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
                        SpaceNode("GenshinImpact_Bundle_v5.1.xapk", "/storage/emulated/0/Download/GenshinImpact_Bundle_v5.1.xapk", 612L * MB, false, 1),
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
                        SpaceNode("Lightroom", "/storage/emulated/0/Pictures/Lightroom", 2_376L * MB, true, 202),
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
                lastUpdatedEpochMs = nowMs - 3L * 86_400_000L
            ),
            InstalledAppEntry(
                packageName = "com.whatsapp",
                label = "WhatsApp Messenger",
                versionName = "2.25.4.76",
                apkSizeBytes = 114L * MB,
                sharedMediaBytes = 7_110L * MB,
                lastUpdatedEpochMs = nowMs - 2L * 86_400_000L
            ),
            InstalledAppEntry(
                packageName = "com.instagram.android",
                label = "Instagram",
                versionName = "364.0.0.42",
                apkSizeBytes = 148L * MB,
                sharedMediaBytes = 1_890L * MB,
                lastUpdatedEpochMs = nowMs - 5L * 86_400_000L
            ),
            InstalledAppEntry(
                packageName = "com.spotify.music",
                label = "Spotify",
                versionName = "9.0.14",
                apkSizeBytes = 136L * MB,
                sharedMediaBytes = 1_240L * MB,
                lastUpdatedEpochMs = nowMs - 6L * 86_400_000L
            ),
            InstalledAppEntry(
                packageName = "com.discord",
                label = "Discord",
                versionName = "265.14",
                apkSizeBytes = 162L * MB,
                sharedMediaBytes = 420L * MB,
                lastUpdatedEpochMs = nowMs - 8L * 86_400_000L
            ),
            InstalledAppEntry(
                packageName = "com.adobe.lrmobile",
                label = "Adobe Lightroom",
                versionName = "10.1.2",
                apkSizeBytes = 218L * MB,
                sharedMediaBytes = 310L * MB,
                lastUpdatedEpochMs = nowMs - 11L * 86_400_000L
            ),
            InstalledAppEntry(
                packageName = "org.mozilla.firefox",
                label = "Firefox Browser",
                versionName = "135.0.1",
                apkSizeBytes = 128L * MB,
                sharedMediaBytes = 42L * MB,
                lastUpdatedEpochMs = nowMs - 4L * 86_400_000L
            ),
            InstalledAppEntry(
                packageName = "org.videolan.vlc",
                label = "VLC for Android",
                versionName = "3.6.3",
                apkSizeBytes = 48L * MB,
                sharedMediaBytes = 18L * MB,
                lastUpdatedEpochMs = nowMs - 19L * 86_400_000L
            )
        )

        return ScanSnapshot(
            smartCareItems = smartCareItems,
            declutterItems = declutterItems,
            spaceRoot = spaceRoot,
            installedApps = installedApps,
            storageOverview = StorageOverview(
                totalBytes = 256L * GB,
                usedBytes = 184L * GB + 600L * MB,
                freeBytes = 71L * GB + 400L * MB
            ),
            scannedAtEpochMs = nowMs,
            isDemoMode = true
        )
    }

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
}
