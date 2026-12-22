package com.clearmycraft.clearmyandroid.core.demo

import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.model.AdwareSuspectEntry
import com.clearmycraft.clearmyandroid.core.model.ApkInstallStatus
import com.clearmycraft.clearmyandroid.core.model.AppSection
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.CleanupItemSpec
import com.clearmycraft.clearmyandroid.core.model.ForegroundPopupEvent
import com.clearmycraft.clearmyandroid.core.model.InstalledAppEntry
import com.clearmycraft.clearmyandroid.core.model.JunkFileKind
import com.clearmycraft.clearmyandroid.core.model.MessagingMediaBucket
import com.clearmycraft.clearmyandroid.core.model.MessagingTargetKind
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
import com.clearmycraft.clearmyandroid.localization.AppStrings

/**
 * Synthetic showcase dataset modeling a 256 GB Android phone so users and CI reviewers
 * can explore Smart Care, Scam Push & Pop-Up Shield, CorpseFinder, Deep Messaging Cleaner,
 * Perceptual Photo Declutter, "Other" Storage Explainer, Storage Trends, Unused Apps (60+ days),
 * Cleanup History, Media Squeezer, and Trash safely with zero real disk writes.
 */
object DemoRepository {

    private const val MB = 1024L * 1024L
    private const val GB = 1024L * MB

    fun buildSnapshot(
        nowMs: Long = System.currentTimeMillis(),
        strings: AppStrings = AppStrings.DefaultEnglish
    ): ScanSnapshot {
        val smartCareItems = listOf(
            // Orphaned APK Installers
            CleanupItem.fromSpec(
                id = "demo-apk-1",
                path = "/storage/emulated/0/Download/org.telegram.messenger_11.5.2_arm64.apk",
                category = CleanupCategory.ORPHANED_APKS,
                sizeBytes = 84L * MB,
                lastModifiedEpochMs = nowMs - 18L * 86_400_000L,
                spec = CleanupItemSpec.ApkInstaller(
                    displayLabel = "Telegram",
                    versionNote = "v11.5.2",
                    relPath = "Download/org.telegram.messenger_11.5.2_arm64.apk",
                    status = ApkInstallStatus.OUTDATED_VERSION
                ),
                strings = strings,
                checkedByDefault = true,
                associatedPackage = "org.telegram.messenger"
            ),
            CleanupItem.fromSpec(
                id = "demo-apk-2",
                path = "/storage/emulated/0/Download/org.videolan.vlc_3.6.3.apk",
                category = CleanupCategory.ORPHANED_APKS,
                sizeBytes = 46L * MB,
                lastModifiedEpochMs = nowMs - 9L * 86_400_000L,
                spec = CleanupItemSpec.ApkInstaller(
                    displayLabel = "VLC for Android",
                    versionNote = "v3.6.3",
                    relPath = "Download/org.videolan.vlc_3.6.3.apk",
                    status = ApkInstallStatus.ALREADY_INSTALLED
                ),
                strings = strings,
                checkedByDefault = true,
                associatedPackage = "org.videolan.vlc"
            ),
            CleanupItem.fromSpec(
                id = "demo-apk-3",
                path = "/storage/emulated/0/Apk/OpenWorld_AssetBundle_v5.1.xapk",
                category = CleanupCategory.ORPHANED_APKS,
                sizeBytes = 612L * MB,
                lastModifiedEpochMs = nowMs - 45L * 86_400_000L,
                spec = CleanupItemSpec.ApkInstaller(
                    displayLabel = "OpenWorld_AssetBundle_v5.1.xapk",
                    versionNote = "XAPK",
                    relPath = "Apk/OpenWorld_AssetBundle_v5.1.xapk",
                    status = ApkInstallStatus.STANDALONE_APK
                ),
                strings = strings,
                checkedByDefault = false
            ),

            // CorpseFinder — Uninstalled App Leftovers
            CleanupItem.fromSpec(
                id = "demo-corpse-1",
                path = "/storage/emulated/0/Android/media/com.activision.callofduty.shooter",
                category = CleanupCategory.APP_CORPSES,
                sizeBytes = 2_866L * MB,
                lastModifiedEpochMs = nowMs - 62L * 86_400_000L,
                spec = CleanupItemSpec.MediaCorpse(
                    appLabel = "Call of Duty Mobile",
                    relPath = "Android/media/com.activision.callofduty.shooter",
                    fileCount = 342,
                    packageName = null
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = false,
                associatedPackage = "com.activision.callofduty.shooter"
            ),
            CleanupItem.fromSpec(
                id = "demo-corpse-2",
                path = "/storage/emulated/0/Android/media/com.lemon.lvoverseas",
                category = CleanupCategory.APP_CORPSES,
                sizeBytes = 1_420L * MB,
                lastModifiedEpochMs = nowMs - 31L * 86_400_000L,
                spec = CleanupItemSpec.MediaCorpse(
                    appLabel = "CapCut",
                    relPath = "Android/media/com.lemon.lvoverseas",
                    fileCount = 94,
                    packageName = null,
                    isRenderCacheDemo = true
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = false,
                associatedPackage = "com.lemon.lvoverseas"
            ),
            CleanupItem.fromSpec(
                id = "demo-corpse-3",
                path = "/storage/emulated/0/Movies/TikTok",
                category = CleanupCategory.APP_CORPSES,
                sizeBytes = 690L * MB,
                lastModifiedEpochMs = nowMs - 25L * 86_400_000L,
                spec = CleanupItemSpec.VendorFolderCorpse(
                    displayLabel = "TikTok",
                    relPath = "Movies/TikTok",
                    fileCount = 47,
                    primaryPkg = "com.zhiliaoapp.musically",
                    isVerifiedReverseDomain = false
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = false,
                associatedPackage = "com.zhiliaoapp.musically"
            ),

            // Expendable Junk, Logs & Expired .trashed-* MediaStore Bug Orphans
            CleanupItem.fromSpec(
                id = "demo-junk-1",
                path = "/storage/emulated/0/DCIM/.thumbnails",
                category = CleanupCategory.EXPENDABLE_JUNK,
                sizeBytes = 1_120L * MB,
                lastModifiedEpochMs = nowMs - 2L * 86_400_000L,
                spec = CleanupItemSpec.ThumbnailCache(
                    parentName = "DCIM",
                    relPath = "DCIM/.thumbnails",
                    fileCount = 4_812
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = true
            ),
            CleanupItem.fromSpec(
                id = "demo-junk-trashed",
                path = "/storage/emulated/0/DCIM/Camera/.trashed-1721004000-PXL_RawClip.mp4",
                category = CleanupCategory.EXPENDABLE_JUNK,
                sizeBytes = 418L * MB,
                lastModifiedEpochMs = nowMs - 68L * 86_400_000L,
                spec = CleanupItemSpec.TrashedOrphan(
                    fileName = ".trashed-1721004000-PXL_RawClip.mp4",
                    relPath = "DCIM/Camera",
                    ageDays = 68
                ),
                strings = strings,
                checkedByDefault = true
            ),
            CleanupItem.fromSpec(
                id = "demo-junk-2",
                path = "/storage/emulated/0/Pictures/.thumbnails",
                category = CleanupCategory.EXPENDABLE_JUNK,
                sizeBytes = 384L * MB,
                lastModifiedEpochMs = nowMs - 4L * 86_400_000L,
                spec = CleanupItemSpec.ThumbnailCache(
                    parentName = "Pictures",
                    relPath = "Pictures/.thumbnails",
                    fileCount = 1_640
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = true
            ),
            CleanupItem.fromSpec(
                id = "demo-junk-3",
                path = "/storage/emulated/0/Download/crash_dump_renderer_2026.hprof",
                category = CleanupCategory.EXPENDABLE_JUNK,
                sizeBytes = 236L * MB,
                lastModifiedEpochMs = nowMs - 14L * 86_400_000L,
                spec = CleanupItemSpec.JunkFile(
                    fileName = "crash_dump_renderer_2026.hprof",
                    relPath = "Download/crash_dump_renderer_2026.hprof",
                    kind = JunkFileKind.CRASH_DUMP
                ),
                strings = strings,
                checkedByDefault = true
            ),

            // Empty Folders
            CleanupItem.fromSpec(
                id = "demo-empty-1",
                path = "/storage/emulated/0/Download/ExportedArchives_2024",
                category = CleanupCategory.EMPTY_FOLDERS,
                sizeBytes = 28_672L,
                lastModifiedEpochMs = nowMs - 90L * 86_400_000L,
                spec = CleanupItemSpec.EmptyFolder(
                    dirName = "ExportedArchives_2024",
                    relPath = "Download/ExportedArchives_2024",
                    nestedCount = 7
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = true
            ),
            CleanupItem.fromSpec(
                id = "demo-empty-2",
                path = "/storage/emulated/0/Documents/OldScannerTemp",
                category = CleanupCategory.EMPTY_FOLDERS,
                sizeBytes = 12_288L,
                lastModifiedEpochMs = nowMs - 55L * 86_400_000L,
                spec = CleanupItemSpec.EmptyFolder(
                    dirName = "OldScannerTemp",
                    relPath = "Documents/OldScannerTemp",
                    nestedCount = 3
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = true
            )
        )

        val declutterItems = listOf(
            CleanupItem.fromSpec(
                id = "demo-dup-orig-1",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20260814_Sunset_4K.mp4",
                category = CleanupCategory.EXACT_DUPLICATES,
                sizeBytes = 428L * MB,
                lastModifiedEpochMs = nowMs - 40L * 86_400_000L,
                spec = CleanupItemSpec.ExactDuplicateOriginal(
                    fileName = "PXL_20260814_Sunset_4K.mp4",
                    relPath = "DCIM/Camera/PXL_20260814_Sunset_4K.mp4",
                    shortHash = "9f4c2a1e"
                ),
                strings = strings,
                checkedByDefault = false,
                duplicateGroupId = "dup-9f4c2a1e",
                sha256Hex = "9f4c2a1e84b019c3d41e78a91b2201ff8821cc42771a0e55d99124ab881c4401"
            ),
            CleanupItem.fromSpec(
                id = "demo-dup-copy-1a",
                path = "/storage/emulated/0/Download/PXL_20260814_Sunset_4K (1).mp4",
                category = CleanupCategory.EXACT_DUPLICATES,
                sizeBytes = 428L * MB,
                lastModifiedEpochMs = nowMs - 38L * 86_400_000L,
                spec = CleanupItemSpec.ExactDuplicateCopy(
                    fileName = "PXL_20260814_Sunset_4K (1).mp4",
                    relPath = "Download/PXL_20260814_Sunset_4K (1).mp4"
                ),
                strings = strings,
                checkedByDefault = true,
                duplicateGroupId = "dup-9f4c2a1e",
                sha256Hex = "9f4c2a1e84b019c3d41e78a91b2201ff8821cc42771a0e55d99124ab881c4401"
            ),
            CleanupItem.fromSpec(
                id = "demo-dup-copy-1b",
                path = "/storage/emulated/0/Movies/PXL_20260814_Sunset_4K_copy.mp4",
                category = CleanupCategory.EXACT_DUPLICATES,
                sizeBytes = 428L * MB,
                lastModifiedEpochMs = nowMs - 20L * 86_400_000L,
                spec = CleanupItemSpec.ExactDuplicateCopy(
                    fileName = "PXL_20260814_Sunset_4K_copy.mp4",
                    relPath = "Movies/PXL_20260814_Sunset_4K_copy.mp4"
                ),
                strings = strings,
                checkedByDefault = true,
                duplicateGroupId = "dup-9f4c2a1e",
                sha256Hex = "9f4c2a1e84b019c3d41e78a91b2201ff8821cc42771a0e55d99124ab881c4401"
            ),

            CleanupItem.fromSpec(
                id = "demo-burst-best-1",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20261103_Portrait_02.jpg",
                category = CleanupCategory.SIMILAR_BURSTS,
                sizeBytes = 9L * MB,
                lastModifiedEpochMs = nowMs - 6L * 86_400_000L,
                spec = CleanupItemSpec.SimilarBurstBest(
                    fileName = "PXL_20261103_Portrait_02.jpg",
                    relPath = "DCIM/Camera",
                    hashHex = "a47c19e2",
                    sharpnessScore = 218
                ),
                strings = strings,
                checkedByDefault = false,
                duplicateGroupId = "burst-a47c19e2"
            ),
            CleanupItem.fromSpec(
                id = "demo-burst-alt-1a",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20261103_Portrait_01.jpg",
                category = CleanupCategory.SIMILAR_BURSTS,
                sizeBytes = 8L * MB,
                lastModifiedEpochMs = nowMs - 6L * 86_400_000L,
                spec = CleanupItemSpec.SimilarBurstAlternative(
                    fileName = "PXL_20261103_Portrait_01.jpg",
                    relPath = "DCIM/Camera",
                    bestFileName = "Portrait_02.jpg",
                    hammingDelta = 3,
                    sharpnessScore = 94
                ),
                strings = strings,
                checkedByDefault = true,
                duplicateGroupId = "burst-a47c19e2"
            ),
            CleanupItem.fromSpec(
                id = "demo-burst-alt-1b",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20261103_Portrait_03.jpg",
                category = CleanupCategory.SIMILAR_BURSTS,
                sizeBytes = 8L * MB,
                lastModifiedEpochMs = nowMs - 6L * 86_400_000L,
                spec = CleanupItemSpec.SimilarBurstAlternative(
                    fileName = "PXL_20261103_Portrait_03.jpg",
                    relPath = "DCIM/Camera",
                    bestFileName = "Portrait_02.jpg",
                    hammingDelta = 5,
                    sharpnessScore = 62
                ),
                strings = strings,
                checkedByDefault = true,
                duplicateGroupId = "burst-a47c19e2"
            ),

            CleanupItem.fromSpec(
                id = "demo-blur-1",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20261029_NightStreet_Blur.jpg",
                category = CleanupCategory.BLURRY_PHOTOS,
                sizeBytes = 11L * MB,
                lastModifiedEpochMs = nowMs - 10L * 86_400_000L,
                spec = CleanupItemSpec.BlurryPhoto(
                    fileName = "PXL_20261029_NightStreet_Blur.jpg",
                    relPath = "DCIM/Camera",
                    scoreFormatted = "14.2"
                ),
                strings = strings,
                checkedByDefault = false
            ),

            CleanupItem.fromSpec(
                id = "demo-msg-sent-vid",
                path = "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent",
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = 1_140L * MB,
                lastModifiedEpochMs = nowMs - 2L * 86_400_000L,
                spec = CleanupItemSpec.MessagingFolderBucket(
                    appName = "WhatsApp",
                    targetKind = MessagingTargetKind.SENT_VIDEOS,
                    bucket = MessagingMediaBucket.SENT_COPIES,
                    relPath = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent",
                    fileCount = 96
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = false
            ),
            CleanupItem.fromSpec(
                id = "demo-msg-statuses",
                path = "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = 368L * MB,
                lastModifiedEpochMs = nowMs - 1L * 86_400_000L,
                spec = CleanupItemSpec.MessagingFolderBucket(
                    appName = "WhatsApp",
                    targetKind = MessagingTargetKind.HIDDEN_STATUSES,
                    bucket = MessagingMediaBucket.HIDDEN_STATUSES,
                    relPath = "Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
                    fileCount = 184
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = true
            ),
            CleanupItem.fromSpec(
                id = "demo-msg-sent-img",
                path = "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent",
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = 294L * MB,
                lastModifiedEpochMs = nowMs - 3L * 86_400_000L,
                spec = CleanupItemSpec.MessagingFolderBucket(
                    appName = "WhatsApp",
                    targetKind = MessagingTargetKind.SENT_IMAGES,
                    bucket = MessagingMediaBucket.SENT_COPIES,
                    relPath = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent",
                    fileCount = 412
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = false
            ),
            CleanupItem.fromSpec(
                id = "demo-msg-voice",
                path = "/storage/emulated/0/Android/media/org.telegram.messenger/Telegram/Telegram Audio",
                category = CleanupCategory.MESSAGING_MEDIA,
                sizeBytes = 418L * MB,
                lastModifiedEpochMs = nowMs - 4L * 86_400_000L,
                spec = CleanupItemSpec.MessagingFolderBucket(
                    appName = "Telegram",
                    targetKind = MessagingTargetKind.AUDIO_VOICE_NOTES,
                    bucket = MessagingMediaBucket.VOICE_NOTES,
                    relPath = "Android/media/org.telegram.messenger/Telegram/Telegram Audio",
                    fileCount = 230
                ),
                strings = strings,
                isDirectory = true,
                checkedByDefault = false
            ),

            CleanupItem.fromSpec(
                id = "demo-vid-1",
                path = "/storage/emulated/0/DCIM/Camera/PXL_20261002_Concert_4K60.mp4",
                category = CleanupCategory.LARGE_VIDEOS,
                sizeBytes = 2_510L * MB,
                lastModifiedEpochMs = nowMs - 28L * 86_400_000L,
                spec = CleanupItemSpec.LargeVideo(
                    fileName = "PXL_20261002_Concert_4K60.mp4",
                    relPath = "DCIM/Camera/PXL_20261002_Concert_4K60.mp4",
                    formattedSize = "2.45 GB"
                ),
                strings = strings,
                checkedByDefault = false
            ),

            CleanupItem.fromSpec(
                id = "demo-shot-rec",
                path = "/storage/emulated/0/Movies/Screen recordings/Screen_recording_20261015_Demo.mp4",
                category = CleanupCategory.SCREENSHOTS,
                sizeBytes = 312L * MB,
                lastModifiedEpochMs = nowMs - 22L * 86_400_000L,
                spec = CleanupItemSpec.ScreenCapture(
                    fileName = "Screen_recording_20261015_Demo.mp4",
                    relPath = "Movies/Screen recordings/Screen_recording_20261015_Demo.mp4",
                    isRecording = true
                ),
                strings = strings,
                checkedByDefault = false
            ),
            CleanupItem.fromSpec(
                id = "demo-shot-1",
                path = "/storage/emulated/0/Pictures/Screenshots/Screenshot_20260711-BoardingPass.png",
                category = CleanupCategory.SCREENSHOTS,
                sizeBytes = 8L * MB,
                lastModifiedEpochMs = nowMs - 75L * 86_400_000L,
                spec = CleanupItemSpec.ScreenCapture(
                    fileName = "Screenshot_20260711-BoardingPass.png",
                    relPath = "Pictures/Screenshots/Screenshot_20260711-BoardingPass.png",
                    isRecording = false
                ),
                strings = strings,
                checkedByDefault = false
            )
        )

        val spaceRoot = SpaceNode(
            name = strings.get(R.string.lens_root_internal_storage, "lens_root_internal_storage"),
            path = "/storage/emulated/0",
            sizeBytes = 114_800L * MB,
            isDirectory = true,
            itemCount = 19_480,
            isStorageRoot = true,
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
                    name = strings.get(R.string.lens_demo_music_podcasts, "lens_demo_music_podcasts"),
                    path = "/storage/emulated/0/Music",
                    sizeBytes = 3_200L * MB,
                    isDirectory = true,
                    itemCount = 900,
                    isDemoMusicNode = true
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

        val systemBuckets = SystemStorageExplainer(strings = strings).explainOtherAndSystem(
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
                title = "",
                affectedBytes = 418L * MB,
                affectedCount = 1,
                explanation = "",
                recommendedAction = "",
                ageDays = 68,
                isDemoAction = true
            ).relocalize(strings),
            StorageBugFinding(
                id = "bug-oversized-thumbnails",
                title = "",
                affectedBytes = 1_504L * MB,
                affectedCount = 6_452,
                explanation = "",
                recommendedAction = ""
            ).relocalize(strings),
            StorageBugFinding(
                id = "bug-unindexed-messaging",
                title = "",
                affectedBytes = 1_802L * MB,
                affectedCount = 692,
                explanation = "",
                recommendedAction = ""
            ).relocalize(strings)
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

        val webApkCanonicalReasons = listOf(
            "Scareware threat lure (\"security alert\")",
            "High-abuse push domain TLD (.top)"
        )
        val webApks = listOf(
            WebApkEntry(
                packageName = "org.chromium.webapk.a91f4c0283d1",
                label = strings.get(R.string.demo_webapk_label, "demo_webapk_label"),
                boundOriginUrl = "https://device-protection-renew.top/pwa-alert",
                originDomain = "device-protection-renew.top",
                hostBrowserPackage = "com.android.chrome",
                apkSizeBytes = 480L * 1024L,
                installedAtEpochMs = nowMs - 4L * 86_400_000L,
                riskScore = 94,
                severity = PushRiskSeverity.CRITICAL_SCAREWARE,
                riskReasons = webApkCanonicalReasons.map { strings.localizePushReason(it) },
                canonicalReasons = webApkCanonicalReasons,
                isDemoEntry = true
            )
        )

        val suspect1Canonical = listOf(
            "Blank or invisible app name",
            "Hidden from app drawer (no launcher icon)",
            "Active Draw-Over-Apps pop-up permission",
            "Full-screen lock-screen pop-up intent",
            "Sideloaded outside verified app stores"
        )
        val suspect2Canonical = listOf(
            "Active Draw-Over-Apps pop-up permission",
            "Sideloaded outside verified app stores"
        )

        val adwareSuspects = listOf(
            AdwareSuspectEntry(
                packageName = "com.flash.torch.overlay.helper",
                displayLabel = strings.get(
                    R.string.adware_unnamed_apk_format,
                    "adware_unnamed_apk_format",
                    "com.flash.torch.overlay.helper"
                ),
                hasBlankOrInvisibleLabel = true,
                hasLauncherIcon = false,
                canDrawOverlays = true,
                usesFullScreenIntent = true,
                isDeviceAdmin = false,
                isSideloaded = true,
                installerPackage = null,
                riskScore = 100,
                riskReasons = suspect1Canonical.map { strings.localizeAdwareReason(it) },
                apkSizeBytes = 19L * MB,
                hasOverlayPermissionGranted = true,
                canonicalReasons = suspect1Canonical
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
                riskReasons = suspect2Canonical.map { strings.localizeAdwareReason(it) },
                apkSizeBytes = 34L * MB,
                hasOverlayPermissionGranted = true,
                canonicalReasons = suspect2Canonical
            )
        )

        val popup1Badges = listOf(
            "Blank or invisible app name",
            "Hidden from app drawer (no launcher icon)"
        )
        val popup2Badges = listOf("Active Draw-Over-Apps pop-up permission")

        val recentPopupTimeline = listOf(
            ForegroundPopupEvent(
                packageName = "com.flash.torch.overlay.helper",
                appLabel = strings.get(
                    R.string.adware_unnamed_apk_format,
                    "adware_unnamed_apk_format",
                    "com.flash.torch.overlay.helper"
                ),
                className = "com.adsdk.interstitial.FullScreenAdActivity",
                timestampEpochMs = nowMs - 95_000L,
                riskScore = 100,
                riskBadges = popup1Badges.map { strings.localizeAdwareReason(it) },
                hasBlankOrInvisibleLabel = true,
                canonicalBadges = popup1Badges
            ),
            ForegroundPopupEvent(
                packageName = "com.quickdoc.floating.toolbar",
                appLabel = "QuickDoc Floating Bar",
                className = "com.quickdoc.overlay.PopupPromptActivity",
                timestampEpochMs = nowMs - 11L * 60_000L,
                riskScore = 50,
                riskBadges = popup2Badges.map { strings.localizeAdwareReason(it) },
                hasBlankOrInvisibleLabel = false,
                canonicalBadges = popup2Badges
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

    fun initialPushAuditRecords(
        nowMs: Long = System.currentTimeMillis(),
        strings: AppStrings = AppStrings.DefaultEnglish
    ): List<PushSiteAuditRecord> {
        val reasons1 = listOf(
            "Scareware threat lure (\"virus\")",
            "High-abuse push domain TLD (.xyz)",
            "Aggressive push spam (14 notifications)"
        )
        val reasons2 = listOf(
            "Scareware threat lure (\"device protection\")",
            "High-abuse push domain TLD (.top)",
            "High push frequency (9 notifications)"
        )
        val reasons3 = listOf(
            "Phishing, prize, or captcha-trap lure (\"verify human\")",
            "High-abuse push domain TLD (.click)"
        )

        return listOf(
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
                reasons = reasons1.map { strings.localizePushReason(it) },
                lastTitle = strings.get(R.string.demo_push_title_1, "demo_push_title_1"),
                lastBody = "System warning: tap immediately to activate device protection.",
                lastSeenEpochMs = nowMs - 4L * 60_000L,
                isAutoMuted = true,
                hasNativeUnsubscribe = true,
                canonicalReasons = reasons1,
                demoTitleIndex = 1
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
                reasons = reasons2.map { strings.localizePushReason(it) },
                lastTitle = strings.get(R.string.demo_push_title_2, "demo_push_title_2"),
                lastBody = "Your phone storage & security shield requires urgent action.",
                lastSeenEpochMs = nowMs - 22L * 60_000L,
                isAutoMuted = true,
                hasNativeUnsubscribe = false,
                canonicalReasons = reasons2,
                demoTitleIndex = 2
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
                reasons = reasons3.map { strings.localizePushReason(it) },
                lastTitle = strings.get(R.string.demo_push_title_3, "demo_push_title_3"),
                lastBody = "Complete 1-step robot check before midnight.",
                lastSeenEpochMs = nowMs - 2L * 3_600_000L,
                isAutoMuted = false,
                hasNativeUnsubscribe = true,
                canonicalReasons = reasons3,
                demoTitleIndex = 3
            )
        )
    }

    fun initialQuarantineEntries(
        nowMs: Long = System.currentTimeMillis(),
        strings: AppStrings = AppStrings.DefaultEnglish
    ): List<QuarantineEntry> = listOf(
        QuarantineEntry(
            id = "demo-trash-01",
            quarantinedFileName = "demo-trash-01_com.snapchat.android",
            originalPath = "/storage/emulated/0/Android/media/com.snapchat.android",
            title = strings.get(R.string.item_title_leftover_media_format, "item_title_leftover_media_format", "Snapchat"),
            categoryName = strings.categoryTitle(CleanupCategory.APP_CORPSES),
            sizeBytes = 512L * MB,
            quarantinedAtEpochMs = nowMs - 3_600_000L * 5,
            isDirectory = true,
            categoryKey = CleanupCategory.APP_CORPSES.name,
            leftoverAppLabel = "Snapchat"
        ),
        QuarantineEntry(
            id = "demo-trash-02",
            quarantinedFileName = "demo-trash-02_discord_258.apk",
            originalPath = "/storage/emulated/0/Download/discord_258_old.apk",
            title = "Discord (v258.9)",
            categoryName = strings.categoryTitle(CleanupCategory.ORPHANED_APKS),
            sizeBytes = 154L * MB,
            quarantinedAtEpochMs = nowMs - 3_600_000L * 18,
            isDirectory = false,
            categoryKey = CleanupCategory.ORPHANED_APKS.name
        )
    )

    fun initialCleanupHistorySessions(
        nowMs: Long = System.currentTimeMillis(),
        strings: AppStrings = AppStrings.DefaultEnglish
    ): List<CleanupSessionRecord> = listOf(
        CleanupSessionRecord(
            sessionId = "demo-hist-1",
            timestampEpochMs = nowMs - 3_600_000L * 5,
            sectionTitle = strings.sectionHistoryTitle(AppSection.SMART_CARE),
            totalBytes = 666L * MB,
            sectionKey = AppSection.SMART_CARE.name,
            items = listOf(
                CleanedHistoryItem(
                    quarantineId = "demo-trash-01",
                    originalPath = "/storage/emulated/0/Android/media/com.snapchat.android",
                    title = strings.get(R.string.item_title_leftover_media_format, "item_title_leftover_media_format", "Snapchat"),
                    sizeBytes = 512L * MB,
                    leftoverAppLabel = "Snapchat"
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
