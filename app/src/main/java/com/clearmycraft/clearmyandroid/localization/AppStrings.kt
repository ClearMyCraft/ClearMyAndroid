package com.clearmycraft.clearmyandroid.localization

import android.content.Context
import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.automation.LowStorageThreshold
import com.clearmycraft.clearmyandroid.core.automation.ScanScheduleCadence
import com.clearmycraft.clearmyandroid.core.model.ApkInstallStatus
import com.clearmycraft.clearmyandroid.core.model.AppSection
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.MessagingMediaBucket
import com.clearmycraft.clearmyandroid.core.model.PushRiskSeverity
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters
import java.util.Locale

/**
 * Unified offline string resolver backed by active localized Android [Context] resources in
 * production, with deterministic pure-JVM fallbacks for unit tests and live state re-localization.
 */
class AppStrings private constructor(
    private val locale: Locale,
    private val resolver: (resId: Int, key: String, args: Array<out Any>) -> String
) {

    fun get(resId: Int, key: String, vararg args: Any): String {
        return resolver(resId, key, args)
    }

    fun sectionTitle(section: AppSection): String = when (section) {
        AppSection.SMART_CARE -> get(R.string.nav_care, "nav_care")
        AppSection.SHIELD -> get(R.string.nav_shield, "nav_shield")
        AppSection.DECLUTTER -> get(R.string.nav_declutter, "nav_declutter")
        AppSection.SPACE_LENS -> get(R.string.nav_lens, "nav_lens")
        AppSection.VAULT -> get(R.string.nav_vault, "nav_vault")
    }

    fun sectionHistoryTitle(section: AppSection): String = when (section) {
        AppSection.SMART_CARE -> get(R.string.section_smart_care_full, "section_smart_care_full")
        else -> sectionTitle(section)
    }

    fun localizePersistedSectionTitle(rawTitle: String, sectionKey: String? = null): String {
        val key = (sectionKey ?: rawTitle).trim()
        val matchedEnum = AppSection.entries.firstOrNull {
            it.name.equals(key, ignoreCase = true) || it.title.equals(key, ignoreCase = true)
        }
        if (matchedEnum != null) {
            return sectionHistoryTitle(matchedEnum)
        }
        if (key.equals("Smart Care", ignoreCase = true) || key.equals("Care", ignoreCase = true)) {
            return get(R.string.section_smart_care_full, "section_smart_care_full")
        }
        return rawTitle
    }

    fun categoryTitle(category: CleanupCategory): String = when (category) {
        CleanupCategory.ORPHANED_APKS -> get(R.string.cat_orphaned_apks, "cat_orphaned_apks")
        CleanupCategory.EXPENDABLE_JUNK -> get(R.string.cat_expendable_junk, "cat_expendable_junk")
        CleanupCategory.APP_CORPSES -> get(R.string.cat_app_corpses, "cat_app_corpses")
        CleanupCategory.EMPTY_FOLDERS -> get(R.string.cat_empty_folders, "cat_empty_folders")
        CleanupCategory.EXACT_DUPLICATES -> get(R.string.cat_exact_duplicates, "cat_exact_duplicates")
        CleanupCategory.SIMILAR_BURSTS -> get(R.string.cat_similar_bursts, "cat_similar_bursts")
        CleanupCategory.BLURRY_PHOTOS -> get(R.string.cat_blurry_photos, "cat_blurry_photos")
        CleanupCategory.MESSAGING_MEDIA -> get(R.string.cat_messaging_media, "cat_messaging_media")
        CleanupCategory.SCREENSHOTS -> get(R.string.cat_screenshots, "cat_screenshots")
        CleanupCategory.LARGE_VIDEOS -> get(R.string.cat_large_videos, "cat_large_videos")
    }

    fun localizePersistedCategoryName(rawCategoryName: String, categoryKey: String? = null): String {
        val token = (categoryKey ?: rawCategoryName).trim()
        if (token.equals("SQUEEZER_ORIGINAL", ignoreCase = true) ||
            token.equals("Media Squeezer Original", ignoreCase = true)
        ) {
            return get(R.string.quarantine_cat_squeezer_original, "quarantine_cat_squeezer_original")
        }
        if (token.equals("QUARANTINED", ignoreCase = true) ||
            token.equals("Quarantined", ignoreCase = true)
        ) {
            return get(R.string.quarantine_cat_generic, "quarantine_cat_generic")
        }
        if (token.equals("RECOVERED", ignoreCase = true)) {
            return get(R.string.quarantine_cat_recovered, "quarantine_cat_recovered")
        }
        val matched = CleanupCategory.entries.firstOrNull {
            it.name.equals(token, ignoreCase = true) || it.title.equals(token, ignoreCase = true)
        }
        return if (matched != null) categoryTitle(matched) else rawCategoryName
    }

    fun apkStatusLabel(status: ApkInstallStatus): String = when (status) {
        ApkInstallStatus.ALREADY_INSTALLED -> get(R.string.badge_apk_already_installed, "badge_apk_already_installed")
        ApkInstallStatus.OUTDATED_VERSION -> get(R.string.badge_apk_outdated, "badge_apk_outdated")
        ApkInstallStatus.STANDALONE_APK -> get(R.string.badge_apk_standalone, "badge_apk_standalone")
    }

    fun messagingBucketBadge(bucket: MessagingMediaBucket, appName: String? = null): String = when (bucket) {
        MessagingMediaBucket.SENT_COPIES -> get(R.string.badge_msg_sent_copy, "badge_msg_sent_copy")
        MessagingMediaBucket.HIDDEN_STATUSES -> get(R.string.badge_msg_hidden_statuses, "badge_msg_hidden_statuses")
        MessagingMediaBucket.STICKERS_GIFS -> get(R.string.badge_msg_stickers_gifs, "badge_msg_stickers_gifs")
        MessagingMediaBucket.VOICE_NOTES -> get(R.string.badge_msg_voice_notes, "badge_msg_voice_notes")
        MessagingMediaBucket.LARGE_CHAT_VIDEOS -> if (!appName.isNullOrBlank()) {
            get(R.string.badge_msg_app_chat_videos_format, "badge_msg_app_chat_videos_format", appName)
        } else {
            get(R.string.badge_msg_chat_videos, "badge_msg_chat_videos")
        }
    }

    fun pushSeverityLabel(severity: PushRiskSeverity): String = when (severity) {
        PushRiskSeverity.CRITICAL_SCAREWARE -> get(R.string.push_severity_critical, "push_severity_critical")
        PushRiskSeverity.SUSPICIOUS_SPAM -> get(R.string.push_severity_suspicious, "push_severity_suspicious")
        PushRiskSeverity.NORMAL_SITE -> get(R.string.push_severity_normal, "push_severity_normal")
    }

    fun cadenceLabel(cadence: ScanScheduleCadence): String = when (cadence) {
        ScanScheduleCadence.OFF -> get(R.string.settings_schedule_off, "settings_schedule_off")
        ScanScheduleCadence.DAILY -> get(R.string.settings_schedule_daily, "settings_schedule_daily")
        ScanScheduleCadence.WEEKLY -> get(R.string.settings_schedule_weekly, "settings_schedule_weekly")
    }

    fun thresholdLabel(threshold: LowStorageThreshold): String = when (threshold) {
        LowStorageThreshold.GB_5 -> get(R.string.threshold_5gb, "threshold_5gb")
        LowStorageThreshold.GB_10 -> get(R.string.threshold_10gb, "threshold_10gb")
        LowStorageThreshold.GB_20 -> get(R.string.threshold_20gb, "threshold_20gb")
    }

    fun localizeExifField(rawField: String): String {
        val clean = rawField.trim()
        return when {
            clean.equals("GPS Coordinates", ignoreCase = true) ->
                get(R.string.exif_field_gps, "exif_field_gps")
            clean.equals("Device Make & Model", ignoreCase = true) ->
                get(R.string.exif_field_device_model, "exif_field_device_model")
            clean.equals("Camera Serial / Lens Info", ignoreCase = true) ->
                get(R.string.exif_field_camera_serial, "exif_field_camera_serial")
            clean.equals("Capture Timestamp", ignoreCase = true) ->
                get(R.string.exif_field_timestamp, "exif_field_timestamp")
            clean.equals("Capture Software", ignoreCase = true) ->
                get(R.string.exif_field_software, "exif_field_software")
            clean.equals("Author / Owner", ignoreCase = true) ->
                get(R.string.exif_field_author, "exif_field_author")
            clean.equals("EXIF Camera SubIFD", ignoreCase = true) ->
                get(R.string.exif_field_subifd, "exif_field_subifd")
            clean.equals("EXIF Header", ignoreCase = true) ->
                get(R.string.exif_field_exif_header, "exif_field_exif_header")
            clean.equals("XMP Container Metadata", ignoreCase = true) ||
                clean.equals("Adobe XMP Metadata", ignoreCase = true) ->
                get(R.string.exif_field_xmp, "exif_field_xmp")
            clean.equals("APP1 Metadata", ignoreCase = true) ->
                get(R.string.exif_field_app1, "exif_field_app1")
            clean.equals("APP12 Device Info", ignoreCase = true) ->
                get(R.string.exif_field_app12, "exif_field_app12")
            clean.equals("IPTC Author & Location", ignoreCase = true) ->
                get(R.string.exif_field_iptc, "exif_field_iptc")
            clean.equals("JPEG Text Comment", ignoreCase = true) ->
                get(R.string.exif_field_jpeg_comment, "exif_field_jpeg_comment")
            clean.equals("PNG eXIf Chunk", ignoreCase = true) ->
                get(R.string.exif_field_png_exif, "exif_field_png_exif")
            clean.startsWith("PNG XMP Metadata (", ignoreCase = true) && clean.endsWith(")") -> {
                val chunk = clean.substringAfter("(").substringBeforeLast(")")
                get(R.string.exif_field_png_xmp_format, "exif_field_png_xmp_format", chunk)
            }
            clean.startsWith("PNG Text Metadata (", ignoreCase = true) && clean.endsWith(")") -> {
                val chunk = clean.substringAfter("(").substringBeforeLast(")")
                get(R.string.exif_field_png_text_format, "exif_field_png_text_format", chunk)
            }
            clean.equals("Timestamp Chunk (tIME)", ignoreCase = true) ->
                get(R.string.exif_field_png_time, "exif_field_png_time")
            clean.equals("WebP EXIF Chunk", ignoreCase = true) ->
                get(R.string.exif_field_webp_exif, "exif_field_webp_exif")
            clean.equals("WebP XMP Chunk", ignoreCase = true) ->
                get(R.string.exif_field_webp_xmp, "exif_field_webp_xmp")
            else -> rawField
        }
    }

    fun localizeAdwareReason(rawReason: String): String {
        val clean = rawReason.trim()
        return when {
            clean.equals("Blank or invisible app name", ignoreCase = true) ->
                get(R.string.adware_reason_blank_label, "adware_reason_blank_label")
            clean.equals("Hidden from app drawer (no launcher icon)", ignoreCase = true) ||
                clean.equals("Hidden from app drawer", ignoreCase = true) ->
                get(R.string.adware_reason_no_launcher, "adware_reason_no_launcher")
            clean.equals("Active Draw-Over-Apps pop-up permission", ignoreCase = true) ->
                get(R.string.adware_reason_overlay_active, "adware_reason_overlay_active")
            clean.equals("Requests Draw-Over-Apps overlay (SYSTEM_ALERT_WINDOW)", ignoreCase = true) ->
                get(R.string.adware_reason_overlay_requested, "adware_reason_overlay_requested")
            clean.equals("Full-screen lock-screen pop-up intent", ignoreCase = true) ->
                get(R.string.adware_reason_fullscreen_intent, "adware_reason_fullscreen_intent")
            clean.equals("Device Admin privilege (can block uninstall)", ignoreCase = true) ->
                get(R.string.adware_reason_device_admin, "adware_reason_device_admin")
            clean.equals("Sideloaded outside verified app stores", ignoreCase = true) ->
                get(R.string.adware_reason_sideloaded, "adware_reason_sideloaded")
            else -> rawReason
        }
    }

    fun localizePushReason(rawReason: String): String {
        val clean = rawReason.trim()
        PUSH_SCAREWARE_REGEX.matchEntire(clean)?.let { m ->
            return get(R.string.push_reason_scareware_format, "push_reason_scareware_format", m.groupValues[1])
        }
        PUSH_FAKE_STORAGE_REGEX.matchEntire(clean)?.let { m ->
            return get(R.string.push_reason_fake_storage_format, "push_reason_fake_storage_format", m.groupValues[1])
        }
        PUSH_PHISHING_REGEX.matchEntire(clean)?.let { m ->
            return get(R.string.push_reason_phishing_prize_format, "push_reason_phishing_prize_format", m.groupValues[1])
        }
        PUSH_TLD_REGEX.matchEntire(clean)?.let { m ->
            return get(R.string.push_reason_high_abuse_tld_format, "push_reason_high_abuse_tld_format", m.groupValues[1])
        }
        PUSH_DOMAIN_PATTERN_REGEX.matchEntire(clean)?.let { m ->
            return get(R.string.push_reason_deceptive_domain_format, "push_reason_deceptive_domain_format", m.groupValues[1])
        }
        PUSH_AGGRESSIVE_REGEX.matchEntire(clean)?.let { m ->
            val count = m.groupValues[1].toIntOrNull() ?: 10
            return get(R.string.push_reason_aggressive_spam_format, "push_reason_aggressive_spam_format", count)
        }
        PUSH_HIGH_FREQ_REGEX.matchEntire(clean)?.let { m ->
            val count = m.groupValues[1].toIntOrNull() ?: 5
            return get(R.string.push_reason_high_frequency_format, "push_reason_high_frequency_format", count)
        }
        if (clean.equals("Standard website push channel", ignoreCase = true)) {
            return get(R.string.push_reason_standard_channel, "push_reason_standard_channel")
        }
        return rawReason
    }

    fun safetyReason(
        category: CleanupCategory,
        badgeKeyOrLabel: String?,
        checkedByDefault: Boolean
    ): String {
        val b = badgeKeyOrLabel.orEmpty().lowercase(Locale.ROOT)
        return when (category) {
            CleanupCategory.ORPHANED_APKS -> if (checkedByDefault) {
                get(R.string.why_safe_apk_installed, "why_safe_apk_installed")
            } else {
                get(R.string.why_safe_apk_standalone, "why_safe_apk_standalone")
            }
            CleanupCategory.EXPENDABLE_JUNK -> when {
                b.contains("trashed") -> get(R.string.why_safe_junk_trashed, "why_safe_junk_trashed")
                b.contains("thumbnail") -> get(R.string.why_safe_junk_thumbnail, "why_safe_junk_thumbnail")
                b.contains("backup") -> get(R.string.why_safe_junk_backup, "why_safe_junk_backup")
                else -> get(R.string.why_safe_junk_log, "why_safe_junk_log")
            }
            CleanupCategory.APP_CORPSES ->
                get(R.string.why_safe_app_corpse, "why_safe_app_corpse")
            CleanupCategory.EMPTY_FOLDERS ->
                get(R.string.why_safe_empty_folder, "why_safe_empty_folder")
            CleanupCategory.EXACT_DUPLICATES -> if (!checkedByDefault) {
                get(R.string.why_safe_dup_original, "why_safe_dup_original")
            } else {
                get(R.string.why_safe_dup_copy, "why_safe_dup_copy")
            }
            CleanupCategory.SIMILAR_BURSTS -> if (!checkedByDefault) {
                get(R.string.why_safe_burst_best, "why_safe_burst_best")
            } else {
                get(R.string.why_safe_burst_alt, "why_safe_burst_alt")
            }
            CleanupCategory.BLURRY_PHOTOS ->
                get(R.string.why_safe_blurry, "why_safe_blurry")
            CleanupCategory.MESSAGING_MEDIA -> when {
                b.contains("sent") -> get(R.string.why_safe_msg_sent, "why_safe_msg_sent")
                b.contains("statuses") -> get(R.string.why_safe_msg_statuses, "why_safe_msg_statuses")
                b.contains("sticker") -> get(R.string.why_safe_msg_stickers, "why_safe_msg_stickers")
                else -> get(R.string.why_safe_msg_opt_in, "why_safe_msg_opt_in")
            }
            CleanupCategory.SCREENSHOTS ->
                get(R.string.why_safe_screenshot, "why_safe_screenshot")
            CleanupCategory.LARGE_VIDEOS ->
                get(R.string.why_safe_large_video, "why_safe_large_video")
        }
    }

    companion object {
        private val PUSH_SCAREWARE_REGEX = Regex("""^Scareware threat lure \("(.+)"\)$""", RegexOption.IGNORE_CASE)
        private val PUSH_FAKE_STORAGE_REGEX = Regex("""^Fake storage/system lure \("(.+)"\)$""", RegexOption.IGNORE_CASE)
        private val PUSH_PHISHING_REGEX = Regex("""^Phishing, prize, or captcha-trap lure \("(.+)"\)$""", RegexOption.IGNORE_CASE)
        private val PUSH_TLD_REGEX = Regex("""^High-abuse push domain TLD \(\.([a-z0-9-]+)\)$""", RegexOption.IGNORE_CASE)
        private val PUSH_DOMAIN_PATTERN_REGEX = Regex("""^Deceptive notification domain pattern \((.+)\)$""", RegexOption.IGNORE_CASE)
        private val PUSH_AGGRESSIVE_REGEX = Regex("""^Aggressive push spam \((\d+) notifications\)$""", RegexOption.IGNORE_CASE)
        private val PUSH_HIGH_FREQ_REGEX = Regex("""^High push frequency \((\d+) notifications\)$""", RegexOption.IGNORE_CASE)

        fun fromContext(
            context: Context,
            language: AppLanguage = LocaleStore(AndroidPlatformAdapters.localeConfigFile(context)).read()
        ): AppStrings {
            val (localizedCtx, localizedCfg) = runCatching {
                AppLocalizer.wrapContext(context, language)
            }.getOrElse {
                context to context.resources.configuration
            }
            val activeLocale = runCatching {
                val list = localizedCfg.locales
                if (!list.isEmpty) list.get(0) else AppLocalizer.resolveLocale(language)
            }.getOrElse { AppLocalizer.resolveLocale(language) }

            return AppStrings(activeLocale) { resId, key, args ->
                runCatching {
                    if (args.isEmpty()) {
                        localizedCtx.getString(resId)
                    } else {
                        localizedCtx.getString(resId, *args)
                    }
                }.getOrElse {
                    formatFromMap(DEFAULT_ENGLISH_MAP, Locale.US, key, args)
                }
            }
        }

        fun fromStringMap(
            stringsMap: Map<String, String>,
            locale: Locale = Locale.US
        ): AppStrings {
            return AppStrings(locale) { _, key, args ->
                val raw = stringsMap[key] ?: DEFAULT_ENGLISH_MAP[key] ?: key
                val unescaped = unescapeXmlStringValue(raw)
                if (args.isEmpty()) unescaped else String.format(locale, unescaped, *args)
            }
        }

        val DefaultEnglish: AppStrings by lazy {
            fromStringMap(DEFAULT_ENGLISH_MAP, Locale.US)
        }

        private fun formatFromMap(
            map: Map<String, String>,
            locale: Locale,
            key: String,
            args: Array<out Any>
        ): String {
            val template = unescapeXmlStringValue(map[key] ?: key)
            return if (args.isEmpty()) template else String.format(locale, template, *args)
        }

        private fun unescapeXmlStringValue(value: String): String {
            return value
                .replace("\\'", "'")
                .replace("\\\"", "\"")
                .replace("\\n", "\n")
        }

        private val DEFAULT_ENGLISH_MAP: Map<String, String> = mapOf(
            "nav_care" to "Care",
            "nav_shield" to "Shield",
            "nav_declutter" to "Declutter",
            "nav_lens" to "Lens",
            "nav_vault" to "Vault",
            "section_smart_care_full" to "Smart Care",
            "cat_orphaned_apks" to "Orphaned APK Installers",
            "cat_expendable_junk" to "Expendable Junk & Logs",
            "cat_app_corpses" to "Uninstalled App Leftovers",
            "cat_empty_folders" to "Empty Folders",
            "cat_exact_duplicates" to "Exact Duplicates",
            "cat_similar_bursts" to "Similar & Burst Photos",
            "cat_blurry_photos" to "Blurry Photos",
            "cat_messaging_media" to "Messaging Deep Cleaner",
            "cat_screenshots" to "Screenshots & Recordings",
            "cat_large_videos" to "Oversized Videos (100 MB+)",
            "settings_schedule_off" to "Off",
            "settings_schedule_daily" to "Daily",
            "settings_schedule_weekly" to "Weekly",
            "threshold_5gb" to "5 GB",
            "threshold_10gb" to "10 GB",
            "threshold_20gb" to "20 GB",
            "share_clean_no_image" to "No image found to scrub.",
            "share_clean_unsupported_format" to "Unsupported image format",
            "share_clean_error_format" to "Could not strip metadata: %1\$s",
            "error_unable_read_image" to "Unable to read selected image",
            "chooser_share_clean_photo" to "Share Clean Photo (EXIF Removed)",
            "chooser_export_cleanup_log" to "Export ClearMyAndroid Cleanup Log (.txt)",
            "clip_label_clean_url" to "Clean URL",
            "clip_label_cleaned_image" to "Cleaned Image",
            "clip_label_cleanup_log" to "Cleanup Log",
            "quarantine_cat_squeezer_original" to "Media Squeezer Original",
            "quarantine_cat_generic" to "Quarantined",
            "quarantine_cat_recovered" to "Recovered",
            "squeezer_original_title_format" to "%1\$s (Pre-Squeeze Original)",
            "squeezer_err_missing_format" to "Photo does not exist: %1\$s",
            "squeezer_err_empty" to "Source photo is empty",
            "squeezer_err_decode" to "Could not decode photo for compression",
            "squeezer_err_already_compressed_format" to "Photo is already well-compressed (savings below %1\$d%%)",
            "squeezer_err_save" to "The smaller photo could not be saved. Your original is back in place.",
            "squeezer_err_no_original" to "ClearMyAndroid cannot reach the original of this photo, so nothing was changed. Allow access to all files, or pick a photo stored on this phone.",
            "push_severity_critical" to "Scareware Threat",
            "push_severity_suspicious" to "Suspicious Spam",
            "push_severity_normal" to "Allowed Site",
            "push_reason_scareware_format" to "Scareware threat lure (\"%1\$s\")",
            "push_reason_fake_storage_format" to "Fake storage/system lure (\"%1\$s\")",
            "push_reason_phishing_prize_format" to "Phishing, prize, or captcha-trap lure (\"%1\$s\")",
            "push_reason_high_abuse_tld_format" to "High-abuse push domain TLD (.%1\$s)",
            "push_reason_deceptive_domain_format" to "Deceptive notification domain pattern (%1\$s)",
            "push_reason_aggressive_spam_format" to "Aggressive push spam (%1\$d notifications)",
            "push_reason_high_frequency_format" to "High push frequency (%1\$d notifications)",
            "push_reason_standard_channel" to "Standard website push channel",
            "adware_unnamed_apk_format" to "[Unnamed APK · %1\$s]",
            "adware_reason_blank_label" to "Blank or invisible app name",
            "adware_reason_no_launcher" to "Hidden from app drawer (no launcher icon)",
            "adware_reason_overlay_active" to "Active Draw-Over-Apps pop-up permission",
            "adware_reason_overlay_requested" to "Requests Draw-Over-Apps overlay (SYSTEM_ALERT_WINDOW)",
            "adware_reason_fullscreen_intent" to "Full-screen lock-screen pop-up intent",
            "adware_reason_device_admin" to "Device Admin privilege (can block uninstall)",
            "adware_reason_sideloaded" to "Sideloaded outside verified app stores",
            "exif_summary_stripped_format" to "Stripped %1\$s of metadata (%2\$s)",
            "exif_summary_verified_clean" to "Verified clean — zero EXIF or GPS metadata present",
            "exif_summary_demo_ready_format" to "Stripped %1\$s of EXIF/GPS metadata — clean lossless copy ready.",
            "exif_field_gps" to "GPS Coordinates",
            "exif_field_device_model" to "Device Make & Model",
            "exif_field_camera_serial" to "Camera Serial / Lens Info",
            "exif_field_timestamp" to "Capture Timestamp",
            "exif_field_software" to "Capture Software",
            "exif_field_author" to "Author / Owner",
            "exif_field_subifd" to "EXIF Camera SubIFD",
            "exif_field_exif_header" to "EXIF Header",
            "exif_field_xmp" to "XMP Container Metadata",
            "exif_field_app1" to "APP1 Metadata",
            "exif_field_app12" to "APP12 Device Info",
            "exif_field_iptc" to "IPTC Author & Location",
            "exif_field_jpeg_comment" to "JPEG Text Comment",
            "exif_field_png_exif" to "PNG eXIf Chunk",
            "exif_field_png_xmp_format" to "PNG XMP Metadata (%1\$s)",
            "exif_field_png_text_format" to "PNG Text Metadata (%1\$s)",
            "exif_field_png_time" to "Timestamp Chunk (tIME)",
            "exif_field_webp_exif" to "WebP EXIF Chunk",
            "exif_field_webp_xmp" to "WebP XMP Chunk",
            "lens_root_internal_storage" to "Internal Storage",
            "lens_smaller_items_format" to "%1\$d smaller items",
            "lens_demo_music_podcasts" to "Music & Podcasts",
            "bucket_private_caches_title" to "Private App Caches & Sandboxes (/data/data)",
            "bucket_private_caches_desc" to "Browser webviews, streaming buffers, and social feed caches stored inside each app's private sandbox.",
            "bucket_private_caches_advice" to "Safe to clear via Vault → Apps → Clear Cache (or Opt-In Auto-Clear) without losing accounts or logins.",
            "bucket_messaging_title" to "Chat Media, Sent Files & .Statuses",
            "bucket_messaging_desc" to "Hidden chat folders that your gallery does not show: files you sent and 24-hour status stories.",
            "bucket_messaging_advice" to "Status stories are safe to remove. Check sent files yourself in Declutter → Messaging Deep Cleaner.",
            "bucket_corpses_title" to "Uninstalled App Corpses",
            "bucket_corpses_desc" to "Orphaned Android/media and vendor folders left behind after apps or games were uninstalled.",
            "bucket_corpses_advice" to "Move verified corpses to .ClearMyTrash in Care → Uninstalled App Leftovers.",
            "bucket_mediastore_title" to "MediaStore .trashed Orphans & Thumbnail Blobs",
            "bucket_mediastore_desc" to "Gallery thumbnail cache indexes and expired .trashed-* files that failed MediaStore background expiry.",
            "bucket_mediastore_advice" to "Safe to quarantine — Android rebuilds active thumbnails automatically.",
            "bucket_ota_title" to "Pending System Updates & Virtual A/B Snapshots",
            "bucket_ota_desc" to "Temporary Copy-on-Write snapshots and staged OTA update blocks reserved by Android's seamless update engine.",
            "bucket_ota_advice" to "Restart your phone after installing an Android system update so the OS merges and frees snapshot blocks.",
            "bucket_core_os_title" to "Core Android OS, Firmware & ART Runtime",
            "bucket_core_os_desc" to "Read-only Android OS partitions, vendor drivers, and precompiled app bytecode.",
            "bucket_core_os_advice" to "Required by your phone — never attempt to modify or delete OS partitions.",
            "bug_trashed_title" to "Lingering .trashed-* MediaStore Orphans",
            "bug_trashed_aged_title_format" to "Lingering .trashed-* MediaStore Orphans (%1\$d Days Old)",
            "bug_trashed_desc" to "Android's MediaStore trash sometimes fails to purge expired .trashed-* files after 30 days, leaving hidden orphan media on disk.",
            "bug_trashed_action" to "Safe to move to ClearMyAndroid Trash Quarantine to reclaim hidden space.",
            "bug_trashed_demo_action" to "Checked in Care → Expendable Junk & Logs for safe quarantine.",
            "bug_thumbnails_title" to "Oversized .thumbnails Index Bloat",
            "bug_thumbnails_desc_format" to "Gallery thumbnail indexes (%1\$s) have grown disproportionately large from deleted photos and videos.",
            "bug_thumbnails_action" to "Clean .thumbnails in Care — active photo thumbnails regenerate on demand.",
            "bug_nomedia_title" to "Hidden .nomedia Messaging Cache",
            "bug_nomedia_desc_format" to "Hidden .nomedia markers hide %1\$s of Sent copies and .Statuses from your Gallery, inflating \"Other\" storage.",
            "bug_nomedia_action" to "Review Declutter → Messaging Deep Cleaner.",
            "badge_apk_already_installed" to "Already Installed",
            "badge_apk_outdated" to "Outdated Version",
            "badge_apk_standalone" to "Standalone APK",
            "badge_verified_corpse" to "Verified Corpse",
            "badge_uninstalled_app_folder" to "Uninstalled App Folder",
            "badge_thumbnail_cache" to "Thumbnail Cache",
            "badge_expired_trashed_bug" to "Expired .trashed Bug",
            "badge_crash_dump" to "Crash Dump",
            "badge_log_file" to "Log File",
            "badge_backup_remnant" to "Backup Remnant",
            "badge_temp_file" to "Temp File",
            "badge_empty_folder_single" to "Empty Folder",
            "badge_empty_dirs_count_format" to "%1\$d Empty Dirs",
            "badge_original_kept" to "Original (Kept)",
            "badge_exact_duplicate" to "Exact Duplicate",
            "badge_best_shot_kept" to "Best Shot (Kept)",
            "badge_similar_burst" to "Similar Burst",
            "badge_blurry_photo" to "Blurry Photo",
            "badge_msg_sent_copy" to "Sent Files",
            "badge_msg_hidden_statuses" to "Hidden .Statuses Cache",
            "badge_msg_stickers_gifs" to "Stickers & GIFs",
            "badge_msg_voice_notes" to "Voice Notes & Audio",
            "badge_msg_chat_videos" to "Chat Videos",
            "badge_msg_app_chat_videos_format" to "%1\$s · Chat Videos",
            "badge_large_video" to "100 MB+ Video",
            "badge_screen_recording" to "Screen Recording",
            "badge_old_screenshot" to "Old Screenshot",
            "item_title_leftover_media_format" to "%1\$s Leftover Media",
            "item_title_leftovers_format" to "%1\$s Leftovers",
            "item_title_thumbnail_cache_format" to "%1\$s Thumbnail Cache",
            "item_title_media_fallback" to "Media",
            "msg_target_sent_images" to "Sent Images",
            "msg_target_sent_videos" to "Sent Videos",
            "msg_target_sent_audio" to "Sent Audio",
            "msg_target_sent_documents" to "Sent Documents",
            "msg_target_sent_images_legacy" to "Sent Images (Legacy)",
            "msg_target_sent_videos_legacy" to "Sent Videos (Legacy)",
            "msg_target_hidden_statuses" to "Hidden .Statuses Cache",
            "msg_target_hidden_statuses_legacy" to "Hidden .Statuses (Legacy)",
            "msg_target_stickers_cache" to "Stickers Cache",
            "msg_target_animated_gifs" to "Animated GIFs",
            "msg_target_stickers_legacy" to "Stickers (Legacy)",
            "msg_target_voice_notes" to "Voice Notes",
            "msg_target_voice_notes_legacy" to "Voice Notes (Legacy)",
            "msg_target_audio_voice_notes" to "Audio & Voice Notes",
            "item_sub_apk_status_format" to "%1\$s · %2\$s",
            "item_sub_corpse_pkg_uninstalled_format" to "%1\$s · %2\$d orphaned files (%3\$s uninstalled)",
            "item_sub_corpse_uninstalled_short_format" to "%1\$s · %2\$d orphaned files (uninstalled)",
            "item_sub_corpse_render_caches_format" to "%1\$s · %2\$d orphaned render caches (uninstalled)",
            "item_sub_vendor_not_installed_format" to "%1\$s · %2\$d leftover files (%3\$s not installed)",
            "item_sub_thumbnails_count_format" to "%1\$s · %2\$d cached thumbnails",
            "item_sub_trashed_orphan_format" to "%1\$s · Expired MediaStore .trashed orphan",
            "item_sub_trashed_days_ago_format" to "%1\$s · Expired %2\$d days ago (MediaStore .trashed bug)",
            "item_sub_empty_single_format" to "%1\$s · Empty directory",
            "item_sub_empty_nested_format" to "%1\$s · %2\$d nested empty folders",
            "item_sub_dup_original_format" to "%1\$s · SHA-256 %2\$s (Oldest original preserved)",
            "item_sub_dup_match_with_format" to "%1\$s · Exact SHA-256 match with %2\$s",
            "item_sub_dup_match_short_format" to "%1\$s · Exact SHA-256 match",
            "item_sub_burst_best_format" to "%1\$s · dHash %2\$s · Sharpness %3\$d (Best shot preserved)",
            "item_sub_burst_similar_format" to "%1\$s · Similar to %2\$s (dHash Δ%3\$d · Sharpness %4\$d)",
            "item_sub_blurry_score_format" to "%1\$s · Low Laplacian sharpness (%2\$s)",
            "item_sub_msg_files_count_format" to "%1\$s · %2\$d files",
            "item_sub_msg_app_video_format" to "%1\$s · %2\$s video",
            "item_sub_large_video_size_format" to "%1\$s · %2\$s video",
            "why_safe_apk_installed" to "App is already installed; trashing the downloaded installer file will not affect the installed app.",
            "why_safe_apk_standalone" to "Standalone uninstalled package — kept unchecked so you can verify before trashing.",
            "why_safe_junk_trashed" to "Expired MediaStore .trashed orphan (>30 days) that failed automatic OS cleanup.",
            "why_safe_junk_thumbnail" to "Gallery thumbnail cache — Android regenerates active thumbnails automatically.",
            "why_safe_junk_log" to "Temporary log or crash dump not required for normal app data or logins.",
            "why_safe_junk_backup" to "A backup file. It may be the only copy, so it is not selected for you.",
            "why_safe_app_corpse" to "This app is no longer installed. Look inside first: the folder may hold photos or recordings you want to keep.",
            "why_safe_empty_folder" to "Contains zero files across all nested subdirectories and lies outside protected system roots.",
            "why_safe_dup_original" to "Oldest original file — kept unchecked automatically so at least one copy always remains.",
            "why_safe_dup_copy" to "Bit-for-bit full SHA-256 duplicate of your preserved original file.",
            "why_safe_burst_best" to "Sharpest photo in this camera burst — kept unchecked automatically.",
            "why_safe_burst_alt" to "Softer burst frame; the sharpest shot in this cluster remains untouched.",
            "why_safe_blurry" to "Low 2D Laplacian focus score — kept unchecked so you can review before quarantining.",
            "why_safe_msg_sent" to "Files you sent. A photo taken inside the chat app exists only here, so nothing is selected for you.",
            "why_safe_msg_statuses" to "Ephemeral 24-hour .Statuses story cache; never touches personal received photos.",
            "why_safe_msg_stickers" to "Stickers and GIFs from your chats. Some cannot be downloaded again, so nothing is selected for you.",
            "why_safe_msg_opt_in" to "Opt-in chat media — kept unchecked so you can review voice notes or videos first.",
            "why_safe_screenshot" to "Opt-in aged capture or screen recording — kept unchecked for manual review.",
            "why_safe_large_video" to "Opt-in 100 MB+ video — kept unchecked and moves to .ClearMyTrash if selected.",
            "demo_webapk_label" to "System Security Alert",
            "demo_push_title_1" to "CRITICAL: 3 Virus Threats Detected!",
            "demo_push_title_2" to "Security Alert: Device Protection Expired",
            "demo_push_title_3" to "Verify Human: Unclaimed Gift Card Waiting",
            "scan_stage_preparing" to "Preparing offline scanners",
            "scan_stage_smart_care" to "Smart Care · APKs, logs & empty folders",
            "scan_stage_corpse_bugs" to "CorpseFinder & MediaStore Bug Detector",
            "scan_stage_shield" to "Shield · Auditing WebAPKs & pop-up adware",
            "scan_stage_declutter" to "Declutter · SHA-256, dHash bursts & messaging",
            "scan_stage_space_lens" to "Space Lens, Apps & Storage Trends",
            "scan_stage_demo_care" to "Smart Care · Sweeping APKs, corpses & .trashed orphans",
            "scan_stage_demo_shield" to "Shield · Auditing WebAPKs & overlay adware",
            "scan_stage_demo_declutter" to "Declutter · SHA-256, 64-bit dHash & chat media",
            "scan_stage_demo_lens" to "Space Lens · Explaining \"Other\" & folder trends",
            "banner_demo_cache_sweep_format" to "Demo Mode: Simulated opt-in Clear Cache sweep across %1\$d apps (CacheLabelSafetyGuard verified).",
            "banner_stopped_cache_sweep" to "Stopped opt-in cache clearing session.",
            "banner_schedule_demo_format" to "Scheduled read-only preview scan: %1\$s (alert < %2\$s free).",
            "banner_schedule_off" to "Scheduled preview scans turned off.",
            "banner_schedule_on_format" to "Scheduled %1\$s read-only preview scans (low-storage alert < %2\$s).",
            "banner_auto_silence_on" to "Scareware Auto-Silence armed — critical scam pushes will be cancelled instantly.",
            "banner_auto_silence_off" to "Scareware Auto-Silence paused — browser pushes will still be logged.",
            "banner_site_muted_format" to "Auto-muting all future pushes from %1\$s.",
            "banner_site_unmuted_format" to "Unmuted %1\$s.",
            "banner_unsub_demo_format" to "Invoked native browser Unsubscribe for %1\$s.",
            "banner_unsub_sent_format" to "Sent native browser Unsubscribe intent for %1\$s.",
            "banner_unsub_expired_format" to "Cached Unsubscribe expired — tap Kill Channel to block %1\$s permanently.",
            "banner_inspect_photo_failed_format" to "Could not inspect photo: %1\$s",
            "banner_demo_exif_scrub" to "Demo EXIF Scrub: Removed GPS coordinates & camera serial losslessly.",
            "banner_exif_scrub_failed_format" to "Metadata scrub failed: %1\$s",
            "banner_squeezed_photo_format" to "Squeezed %1\$s: %2\$s → %3\$s (-%4\$d%%, original saved in Trash).",
            "banner_squeezer_error_format" to "Media Squeezer: %1\$s",
            "banner_demo_squeezed" to "Squeezed 48 MP Panorama: 12.2 MB → 2.1 MB (-83%) · Original backed up to Trash.",
            "banner_clipboard_sanitized_format" to "Cleaned clipboard URL — stripped %1\$s.",
            "banner_clipboard_empty" to "Clipboard is currently empty.",
            "banner_clipboard_already_clean" to "Clipboard link is already clean — zero tracking parameters found.",
            "banner_clipboard_wiped" to "Clipboard wiped clean.",
            "banner_clipboard_unavailable" to "Unable to access clipboard.",
            "banner_export_failed_format" to "Export failed: %1\$s",
            "banner_session_already_restored" to "Items from this session were already restored or emptied.",
            "banner_session_restored_format" to "Restored %1\$d items from %2\$s session.",
            "banner_demo_mode_active" to "Demo Mode active — synthetic storage, shield, trends & history loaded.",
            "banner_live_mode_active" to "Switched to live device mode.",
            "banner_excluded_item_format" to "Excluded %1\$s from future scans.",
            "banner_moved_to_trash_history_format" to "Moved %1\$d items (%2\$s) to Trash & recorded in History.",
            "banner_moved_to_trash_format" to "Moved %1\$d items (%2\$s) to Trash Quarantine.",
            "banner_move_failed_permission" to "Could not move selected items — grant All Files Access in Settings.",
            "banner_restored_item_format" to "Restored %1\$s to %2\$s.",
            "banner_restore_failed_format" to "Restore failed: %1\$s",
            "banner_deleted_item_size_format" to "Permanently removed %1\$s (%2\$s).",
            "banner_deleted_item_format" to "Permanently deleted %1\$s.",
            "banner_emptied_trash_format" to "Emptied Trash Quarantine — %1\$s permanently reclaimed.",
            "notif_channel_preview_name" to "Storage Preview & Low-Space Alerts",
            "notif_channel_preview_desc" to "Read-only scheduled scan summaries and low free-space warnings",
            "notif_low_storage_title_format" to "Low Phone Storage: %1\$s free",
            "notif_low_storage_body_format" to "Preview scan found %1\$s ready to review safely (nothing deleted automatically).",
            "notif_preview_title_format" to "Storage Preview: %1\$s reclaimable",
            "notif_preview_body_format" to "%1\$s free on device · Tap to inspect exact file paths.",
            "notif_healthy_title" to "Storage Healthy",
            "notif_healthy_body_format" to "%1\$s free.",
            "log_export_header_title" to "ClearMyAndroid — Offline Cleanup Audit Log",
            "log_export_network_policy" to "Network Policy: ZERO android.permission.INTERNET (100% On-Device)",
            "log_export_sessions_count_format" to "Sessions Recorded: %1\$d",
            "log_export_empty" to "No cleanup sessions recorded yet.",
            "log_export_session_line_format" to "[%1\$s] %2\$s · %3\$d items (%4\$s) · %5\$d currently in .ClearMyTrash"
        )
    }
}
