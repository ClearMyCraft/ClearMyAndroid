package com.clearmycraft.clearmyandroid.core.model

import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.scanner.StorageBugFinding
import com.clearmycraft.clearmyandroid.core.scanner.StorageTrendReport
import com.clearmycraft.clearmyandroid.core.scanner.SystemBucketExplanation
import com.clearmycraft.clearmyandroid.localization.AppStrings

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

enum class SpaceLensSubTab(val title: String) {
    FOLDER_TREE("Folder Tree"),
    OTHER_EXPLAINER("\"Other\" & Bugs"),
    TRENDS("What Grew")
}

enum class VaultSubTab(val title: String) {
    APPS("Apps"),
    TRASH("Trash"),
    HISTORY("History")
}

enum class AppsFilterMode(val title: String) {
    ALL("All Apps"),
    UNUSED_60_DAYS("Unused 60+ Days"),
    EXPERIMENTAL_CACHE("Auto-Clear Cache")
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
        subtitle = "Thumbnail caches, expired .trashed orphans, .log / .bak remnants & crash dumps",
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
    val safeDefaultCheck: Boolean,
    val safetyToken: String
) {
    SENT_COPIES("Sent Files", false, "sent"),
    HIDDEN_STATUSES("Hidden .Statuses Cache", true, "statuses"),
    STICKERS_GIFS("Stickers & GIFs", false, "sticker"),
    VOICE_NOTES("Voice Notes & Audio", false, "voice"),
    LARGE_CHAT_VIDEOS("Chat Videos", false, "video")
}

enum class MessagingTargetKind {
    SENT_IMAGES,
    SENT_VIDEOS,
    SENT_AUDIO,
    SENT_DOCUMENTS,
    SENT_IMAGES_LEGACY,
    SENT_VIDEOS_LEGACY,
    HIDDEN_STATUSES,
    HIDDEN_STATUSES_LEGACY,
    STICKERS_CACHE,
    ANIMATED_GIFS,
    STICKERS_LEGACY,
    VOICE_NOTES,
    VOICE_NOTES_LEGACY,
    AUDIO_VOICE_NOTES;

    fun localizedLabel(strings: AppStrings): String = when (this) {
        SENT_IMAGES -> strings.get(R.string.msg_target_sent_images, "msg_target_sent_images")
        SENT_VIDEOS -> strings.get(R.string.msg_target_sent_videos, "msg_target_sent_videos")
        SENT_AUDIO -> strings.get(R.string.msg_target_sent_audio, "msg_target_sent_audio")
        SENT_DOCUMENTS -> strings.get(R.string.msg_target_sent_documents, "msg_target_sent_documents")
        SENT_IMAGES_LEGACY -> strings.get(R.string.msg_target_sent_images_legacy, "msg_target_sent_images_legacy")
        SENT_VIDEOS_LEGACY -> strings.get(R.string.msg_target_sent_videos_legacy, "msg_target_sent_videos_legacy")
        HIDDEN_STATUSES -> strings.get(R.string.msg_target_hidden_statuses, "msg_target_hidden_statuses")
        HIDDEN_STATUSES_LEGACY -> strings.get(R.string.msg_target_hidden_statuses_legacy, "msg_target_hidden_statuses_legacy")
        STICKERS_CACHE -> strings.get(R.string.msg_target_stickers_cache, "msg_target_stickers_cache")
        ANIMATED_GIFS -> strings.get(R.string.msg_target_animated_gifs, "msg_target_animated_gifs")
        STICKERS_LEGACY -> strings.get(R.string.msg_target_stickers_legacy, "msg_target_stickers_legacy")
        VOICE_NOTES -> strings.get(R.string.msg_target_voice_notes, "msg_target_voice_notes")
        VOICE_NOTES_LEGACY -> strings.get(R.string.msg_target_voice_notes_legacy, "msg_target_voice_notes_legacy")
        AUDIO_VOICE_NOTES -> strings.get(R.string.msg_target_audio_voice_notes, "msg_target_audio_voice_notes")
    }
}

enum class JunkFileKind {
    CRASH_DUMP,
    LOG_FILE,
    BACKUP_REMNANT,
    TEMP_FILE;

    fun localizedBadge(strings: AppStrings): String = when (this) {
        CRASH_DUMP -> strings.get(R.string.badge_crash_dump, "badge_crash_dump")
        LOG_FILE -> strings.get(R.string.badge_log_file, "badge_log_file")
        BACKUP_REMNANT -> strings.get(R.string.badge_backup_remnant, "badge_backup_remnant")
        TEMP_FILE -> strings.get(R.string.badge_temp_file, "badge_temp_file")
    }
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

sealed interface CleanupItemSpec {

    data class RenderedFields(
        val title: String,
        val subtitle: String,
        val badge: String?,
        val safetyReason: String
    )

    fun render(strings: AppStrings): RenderedFields

    data class ApkInstaller(
        val displayLabel: String,
        val versionNote: String,
        val relPath: String,
        val status: ApkInstallStatus
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            val statusText = strings.apkStatusLabel(status)
            val checked = status != ApkInstallStatus.STANDALONE_APK
            return RenderedFields(
                title = "$displayLabel ($versionNote)",
                subtitle = strings.get(R.string.item_sub_apk_status_format, "item_sub_apk_status_format", relPath, statusText),
                badge = statusText,
                safetyReason = strings.safetyReason(CleanupCategory.ORPHANED_APKS, status.name, checked)
            )
        }
    }

    data class MediaCorpse(
        val appLabel: String,
        val relPath: String,
        val fileCount: Int,
        val packageName: String?,
        val isRenderCacheDemo: Boolean = false
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            val subtitle = when {
                isRenderCacheDemo -> strings.get(
                    R.string.item_sub_corpse_render_caches_format,
                    "item_sub_corpse_render_caches_format",
                    relPath,
                    fileCount
                )
                !packageName.isNullOrBlank() -> strings.get(
                    R.string.item_sub_corpse_pkg_uninstalled_format,
                    "item_sub_corpse_pkg_uninstalled_format",
                    relPath,
                    fileCount,
                    packageName
                )
                else -> strings.get(
                    R.string.item_sub_corpse_uninstalled_short_format,
                    "item_sub_corpse_uninstalled_short_format",
                    relPath,
                    fileCount
                )
            }
            return RenderedFields(
                title = strings.get(R.string.item_title_leftover_media_format, "item_title_leftover_media_format", appLabel),
                subtitle = subtitle,
                badge = strings.get(R.string.badge_verified_corpse, "badge_verified_corpse"),
                safetyReason = strings.safetyReason(CleanupCategory.APP_CORPSES, "corpse", false)
            )
        }
    }

    data class VendorFolderCorpse(
        val displayLabel: String,
        val relPath: String,
        val fileCount: Int,
        val primaryPkg: String,
        val isVerifiedReverseDomain: Boolean
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            val badge = if (isVerifiedReverseDomain) {
                strings.get(R.string.badge_verified_corpse, "badge_verified_corpse")
            } else {
                strings.get(R.string.badge_uninstalled_app_folder, "badge_uninstalled_app_folder")
            }
            return RenderedFields(
                title = strings.get(R.string.item_title_leftovers_format, "item_title_leftovers_format", displayLabel),
                subtitle = strings.get(
                    R.string.item_sub_vendor_not_installed_format,
                    "item_sub_vendor_not_installed_format",
                    relPath,
                    fileCount,
                    primaryPkg
                ),
                badge = badge,
                safetyReason = strings.safetyReason(CleanupCategory.APP_CORPSES, "corpse", false)
            )
        }
    }

    data class ThumbnailCache(
        val parentName: String?,
        val relPath: String,
        val fileCount: Int
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            val parent = parentName?.takeIf { it.isNotBlank() }
                ?: strings.get(R.string.item_title_media_fallback, "item_title_media_fallback")
            return RenderedFields(
                title = strings.get(R.string.item_title_thumbnail_cache_format, "item_title_thumbnail_cache_format", parent),
                subtitle = strings.get(R.string.item_sub_thumbnails_count_format, "item_sub_thumbnails_count_format", relPath, fileCount),
                badge = strings.get(R.string.badge_thumbnail_cache, "badge_thumbnail_cache"),
                safetyReason = strings.safetyReason(CleanupCategory.EXPENDABLE_JUNK, "thumbnail", true)
            )
        }
    }

    data class TrashedOrphan(
        val fileName: String,
        val relPath: String,
        val ageDays: Int? = null
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            val subtitle = if (ageDays != null) {
                strings.get(R.string.item_sub_trashed_days_ago_format, "item_sub_trashed_days_ago_format", relPath, ageDays)
            } else {
                strings.get(R.string.item_sub_trashed_orphan_format, "item_sub_trashed_orphan_format", relPath)
            }
            return RenderedFields(
                title = fileName,
                subtitle = subtitle,
                badge = strings.get(R.string.badge_expired_trashed_bug, "badge_expired_trashed_bug"),
                safetyReason = strings.safetyReason(CleanupCategory.EXPENDABLE_JUNK, "trashed", true)
            )
        }
    }

    data class JunkFile(
        val fileName: String,
        val relPath: String,
        val kind: JunkFileKind
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            return RenderedFields(
                title = fileName,
                subtitle = relPath,
                badge = kind.localizedBadge(strings),
                safetyReason = strings.safetyReason(
                    CleanupCategory.EXPENDABLE_JUNK,
                    if (kind == JunkFileKind.BACKUP_REMNANT) "backup" else "log",
                    kind != JunkFileKind.BACKUP_REMNANT
                )
            )
        }
    }

    data class EmptyFolder(
        val dirName: String,
        val relPath: String,
        val nestedCount: Int
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            val subtitle = if (nestedCount > 1) {
                strings.get(R.string.item_sub_empty_nested_format, "item_sub_empty_nested_format", relPath, nestedCount)
            } else {
                strings.get(R.string.item_sub_empty_single_format, "item_sub_empty_single_format", relPath)
            }
            val badge = if (nestedCount > 1) {
                strings.get(R.string.badge_empty_dirs_count_format, "badge_empty_dirs_count_format", nestedCount)
            } else {
                strings.get(R.string.badge_empty_folder_single, "badge_empty_folder_single")
            }
            return RenderedFields(
                title = dirName,
                subtitle = subtitle,
                badge = badge,
                safetyReason = strings.safetyReason(CleanupCategory.EMPTY_FOLDERS, null, true)
            )
        }
    }

    data class ExactDuplicateOriginal(
        val fileName: String,
        val relPath: String,
        val shortHash: String
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            return RenderedFields(
                title = fileName,
                subtitle = strings.get(R.string.item_sub_dup_original_format, "item_sub_dup_original_format", relPath, shortHash),
                badge = strings.get(R.string.badge_original_kept, "badge_original_kept"),
                safetyReason = strings.safetyReason(CleanupCategory.EXACT_DUPLICATES, "original", false)
            )
        }
    }

    data class ExactDuplicateCopy(
        val fileName: String,
        val relPath: String,
        val originalFileName: String? = null
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            val subtitle = if (!originalFileName.isNullOrBlank()) {
                strings.get(R.string.item_sub_dup_match_with_format, "item_sub_dup_match_with_format", relPath, originalFileName)
            } else {
                strings.get(R.string.item_sub_dup_match_short_format, "item_sub_dup_match_short_format", relPath)
            }
            return RenderedFields(
                title = fileName,
                subtitle = subtitle,
                badge = strings.get(R.string.badge_exact_duplicate, "badge_exact_duplicate"),
                safetyReason = strings.safetyReason(CleanupCategory.EXACT_DUPLICATES, "duplicate", true)
            )
        }
    }

    data class SimilarBurstBest(
        val fileName: String,
        val relPath: String,
        val hashHex: String,
        val sharpnessScore: Int
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            return RenderedFields(
                title = fileName,
                subtitle = strings.get(R.string.item_sub_burst_best_format, "item_sub_burst_best_format", relPath, hashHex, sharpnessScore),
                badge = strings.get(R.string.badge_best_shot_kept, "badge_best_shot_kept"),
                safetyReason = strings.safetyReason(CleanupCategory.SIMILAR_BURSTS, "best", false)
            )
        }
    }

    data class SimilarBurstAlternative(
        val fileName: String,
        val relPath: String,
        val bestFileName: String,
        val hammingDelta: Int,
        val sharpnessScore: Int
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            return RenderedFields(
                title = fileName,
                subtitle = strings.get(
                    R.string.item_sub_burst_similar_format,
                    "item_sub_burst_similar_format",
                    relPath,
                    bestFileName,
                    hammingDelta,
                    sharpnessScore
                ),
                badge = strings.get(R.string.badge_similar_burst, "badge_similar_burst"),
                safetyReason = strings.safetyReason(CleanupCategory.SIMILAR_BURSTS, "burst", true)
            )
        }
    }

    data class BlurryPhoto(
        val fileName: String,
        val relPath: String,
        val scoreFormatted: String
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            return RenderedFields(
                title = fileName,
                subtitle = strings.get(R.string.item_sub_blurry_score_format, "item_sub_blurry_score_format", relPath, scoreFormatted),
                badge = strings.get(R.string.badge_blurry_photo, "badge_blurry_photo"),
                safetyReason = strings.safetyReason(CleanupCategory.BLURRY_PHOTOS, "blurry", false)
            )
        }
    }

    data class MessagingFolderBucket(
        val appName: String,
        val targetKind: MessagingTargetKind,
        val bucket: MessagingMediaBucket,
        val relPath: String,
        val fileCount: Int
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            return RenderedFields(
                title = "$appName · ${targetKind.localizedLabel(strings)}",
                subtitle = strings.get(R.string.item_sub_msg_files_count_format, "item_sub_msg_files_count_format", relPath, fileCount),
                badge = strings.messagingBucketBadge(bucket),
                safetyReason = strings.safetyReason(CleanupCategory.MESSAGING_MEDIA, bucket.safetyToken, bucket.safeDefaultCheck)
            )
        }
    }

    data class MessagingChatVideo(
        val fileName: String,
        val appName: String,
        val relPath: String
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            return RenderedFields(
                title = fileName,
                subtitle = strings.get(R.string.item_sub_msg_app_video_format, "item_sub_msg_app_video_format", relPath, appName),
                badge = strings.messagingBucketBadge(MessagingMediaBucket.LARGE_CHAT_VIDEOS, appName),
                safetyReason = strings.safetyReason(CleanupCategory.MESSAGING_MEDIA, "video", false)
            )
        }
    }

    data class LargeVideo(
        val fileName: String,
        val relPath: String,
        val formattedSize: String
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            return RenderedFields(
                title = fileName,
                subtitle = strings.get(R.string.item_sub_large_video_size_format, "item_sub_large_video_size_format", relPath, formattedSize),
                badge = strings.get(R.string.badge_large_video, "badge_large_video"),
                safetyReason = strings.safetyReason(CleanupCategory.LARGE_VIDEOS, null, false)
            )
        }
    }

    data class ScreenCapture(
        val fileName: String,
        val relPath: String,
        val isRecording: Boolean
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            val badge = if (isRecording) {
                strings.get(R.string.badge_screen_recording, "badge_screen_recording")
            } else {
                strings.get(R.string.badge_old_screenshot, "badge_old_screenshot")
            }
            return RenderedFields(
                title = fileName,
                subtitle = relPath,
                badge = badge,
                safetyReason = strings.safetyReason(CleanupCategory.SCREENSHOTS, null, false)
            )
        }
    }

    data class PreSqueezeOriginal(
        val fileName: String,
        val fullPath: String
    ) : CleanupItemSpec {
        override fun render(strings: AppStrings): RenderedFields {
            return RenderedFields(
                title = strings.get(R.string.squeezer_original_title_format, "squeezer_original_title_format", fileName),
                subtitle = fullPath,
                badge = null,
                safetyReason = strings.safetyReason(CleanupCategory.SIMILAR_BURSTS, "burst", true)
            )
        }
    }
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
    val hasNativeUnsubscribe: Boolean = false,
    val canonicalReasons: List<String> = reasons,
    val demoTitleIndex: Int? = null
) {
    fun relocalize(strings: AppStrings): PushSiteAuditRecord {
        val localizedTitle = when (demoTitleIndex) {
            1 -> strings.get(R.string.demo_push_title_1, "demo_push_title_1")
            2 -> strings.get(R.string.demo_push_title_2, "demo_push_title_2")
            3 -> strings.get(R.string.demo_push_title_3, "demo_push_title_3")
            else -> lastTitle
        }
        return copy(
            reasons = canonicalReasons.map { strings.localizePushReason(it) },
            lastTitle = localizedTitle
        )
    }
}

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
    val riskReasons: List<String>,
    val canonicalReasons: List<String> = riskReasons,
    val isDemoEntry: Boolean = false
) {
    fun relocalize(strings: AppStrings): WebApkEntry {
        return copy(
            label = if (isDemoEntry) strings.get(R.string.demo_webapk_label, "demo_webapk_label") else label,
            riskReasons = canonicalReasons.map { strings.localizePushReason(it) }
        )
    }
}

data class ForegroundPopupEvent(
    val packageName: String,
    val appLabel: String,
    val className: String?,
    val timestampEpochMs: Long,
    val riskScore: Int,
    val riskBadges: List<String>,
    val hasBlankOrInvisibleLabel: Boolean = false,
    val canonicalBadges: List<String> = riskBadges
) {
    fun relocalize(strings: AppStrings): ForegroundPopupEvent {
        val label = if (hasBlankOrInvisibleLabel) {
            strings.get(R.string.adware_unnamed_apk_format, "adware_unnamed_apk_format", packageName)
        } else {
            appLabel
        }
        return copy(
            appLabel = label,
            riskBadges = canonicalBadges.map { strings.localizeAdwareReason(it) }
        )
    }
}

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
    val apkSizeBytes: Long,
    val hasOverlayPermissionGranted: Boolean = canDrawOverlays,
    val canonicalReasons: List<String> = riskReasons
) {
    fun relocalize(strings: AppStrings): AdwareSuspectEntry {
        val localizedLabel = if (hasBlankOrInvisibleLabel) {
            strings.get(R.string.adware_unnamed_apk_format, "adware_unnamed_apk_format", packageName)
        } else {
            displayLabel
        }
        val rebuiltReasons = if (canonicalReasons.isNotEmpty()) {
            canonicalReasons.map { strings.localizeAdwareReason(it) }
        } else {
            buildList {
                if (hasBlankOrInvisibleLabel) {
                    add(strings.get(R.string.adware_reason_blank_label, "adware_reason_blank_label"))
                }
                if (!hasLauncherIcon) {
                    add(strings.get(R.string.adware_reason_no_launcher, "adware_reason_no_launcher"))
                }
                if (canDrawOverlays) {
                    if (hasOverlayPermissionGranted) {
                        add(strings.get(R.string.adware_reason_overlay_active, "adware_reason_overlay_active"))
                    } else {
                        add(strings.get(R.string.adware_reason_overlay_requested, "adware_reason_overlay_requested"))
                    }
                }
                if (usesFullScreenIntent) {
                    add(strings.get(R.string.adware_reason_fullscreen_intent, "adware_reason_fullscreen_intent"))
                }
                if (isDeviceAdmin) {
                    add(strings.get(R.string.adware_reason_device_admin, "adware_reason_device_admin"))
                }
                if (isSideloaded) {
                    add(strings.get(R.string.adware_reason_sideloaded, "adware_reason_sideloaded"))
                }
            }
        }
        return copy(
            displayLabel = localizedLabel,
            riskReasons = rebuiltReasons
        )
    }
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
    val isSystemApp: Boolean = false,
    val daysSinceLastUsed: Int? = null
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
    val sha256Hex: String? = null,
    val safetyReason: String = defaultSafetyReason(category, badge, checkedByDefault),
    val localizationSpec: CleanupItemSpec? = null
) {
    fun relocalize(strings: AppStrings): CleanupItem {
        val spec = localizationSpec
        if (spec != null) {
            val rendered = spec.render(strings)
            return copy(
                title = rendered.title,
                subtitle = rendered.subtitle,
                badge = rendered.badge,
                safetyReason = rendered.safetyReason
            )
        }
        return copy(
            safetyReason = strings.safetyReason(category, badge, checkedByDefault)
        )
    }

    companion object {
        fun fromSpec(
            id: String,
            path: String,
            category: CleanupCategory,
            sizeBytes: Long,
            lastModifiedEpochMs: Long,
            spec: CleanupItemSpec,
            strings: AppStrings = AppStrings.DefaultEnglish,
            isDirectory: Boolean = false,
            checkedByDefault: Boolean = true,
            duplicateGroupId: String? = null,
            associatedPackage: String? = null,
            sha256Hex: String? = null
        ): CleanupItem {
            val rendered = spec.render(strings)
            return CleanupItem(
                id = id,
                path = path,
                title = rendered.title,
                subtitle = rendered.subtitle,
                category = category,
                sizeBytes = sizeBytes,
                lastModifiedEpochMs = lastModifiedEpochMs,
                isDirectory = isDirectory,
                checkedByDefault = checkedByDefault,
                badge = rendered.badge,
                duplicateGroupId = duplicateGroupId,
                associatedPackage = associatedPackage,
                sha256Hex = sha256Hex,
                safetyReason = rendered.safetyReason,
                localizationSpec = spec
            )
        }

        fun defaultSafetyReason(
            category: CleanupCategory,
            badge: String?,
            checkedByDefault: Boolean,
            strings: AppStrings = AppStrings.DefaultEnglish
        ): String {
            return strings.safetyReason(category, badge, checkedByDefault)
        }
    }
}

data class SpaceNode(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val isDirectory: Boolean,
    val itemCount: Int,
    val children: List<SpaceNode> = emptyList(),
    val isStorageRoot: Boolean = false,
    val aggregatedTailCount: Int? = null,
    val isDemoMusicNode: Boolean = false
) {
    fun relocalize(strings: AppStrings): SpaceNode {
        val updatedName = when {
            isStorageRoot -> strings.get(R.string.lens_root_internal_storage, "lens_root_internal_storage")
            aggregatedTailCount != null -> strings.get(
                R.string.lens_smaller_items_format,
                "lens_smaller_items_format",
                aggregatedTailCount
            )
            isDemoMusicNode -> strings.get(R.string.lens_demo_music_podcasts, "lens_demo_music_podcasts")
            else -> name
        }
        return copy(
            name = updatedName,
            children = children.map { it.relocalize(strings) }
        )
    }
}

data class InstalledAppEntry(
    val packageName: String,
    val label: String,
    val versionName: String,
    val apkSizeBytes: Long,
    val sharedMediaBytes: Long,
    val lastUpdatedEpochMs: Long,
    val isSystemApp: Boolean = false,
    val daysSinceUsed: Int? = null
) {
    val totalVisibleBytes: Long
        get() = apkSizeBytes + sharedMediaBytes

    val isUnusedOver60Days: Boolean
        get() = (daysSinceUsed ?: 0) >= 60
}

data class QuarantineEntry(
    val id: String,
    val quarantinedFileName: String,
    val originalPath: String,
    val title: String,
    val categoryName: String,
    val sizeBytes: Long,
    val quarantinedAtEpochMs: Long,
    val isDirectory: Boolean,
    val categoryKey: String? = null,
    val squeezeOriginalFileName: String? = null,
    val leftoverAppLabel: String? = null
) {
    fun relocalize(strings: AppStrings): QuarantineEntry {
        val localizedTitle = when {
            !squeezeOriginalFileName.isNullOrBlank() ->
                strings.get(R.string.squeezer_original_title_format, "squeezer_original_title_format", squeezeOriginalFileName)
            !leftoverAppLabel.isNullOrBlank() ->
                strings.get(R.string.item_title_leftover_media_format, "item_title_leftover_media_format", leftoverAppLabel)
            else -> title
        }
        return copy(
            title = localizedTitle,
            categoryName = strings.localizePersistedCategoryName(categoryName, categoryKey)
        )
    }
}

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
    val fraction: Float,
    val stageKey: String? = null
)

data class ScanSnapshot(
    val smartCareItems: List<CleanupItem>,
    val declutterItems: List<CleanupItem>,
    val spaceRoot: SpaceNode,
    val installedApps: List<InstalledAppEntry>,
    val webApks: List<WebApkEntry> = emptyList(),
    val adwareSuspects: List<AdwareSuspectEntry> = emptyList(),
    val recentPopupTimeline: List<ForegroundPopupEvent> = emptyList(),
    val systemBuckets: List<SystemBucketExplanation> = emptyList(),
    val storageBugs: List<StorageBugFinding> = emptyList(),
    val storageTrend: StorageTrendReport? = null,
    val storageOverview: StorageOverview,
    val scannedAtEpochMs: Long,
    val isDemoMode: Boolean
) {
    val allCleanupItems: List<CleanupItem>
        get() = smartCareItems + declutterItems
}
