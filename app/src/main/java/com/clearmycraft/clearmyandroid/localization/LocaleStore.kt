package com.clearmycraft.clearmyandroid.localization

import com.clearmycraft.clearmyandroid.core.util.MiniJson
import java.io.File

/**
 * Supported offline application languages across Android 8.0–16+.
 */
enum class AppLanguage(
    val storageCode: String,
    val bcp47Tag: String?,
    val nativeLabel: String,
    val shortBadge: String
) {
    SYSTEM(
        storageCode = "system",
        bcp47Tag = null,
        nativeLabel = "System Default",
        shortBadge = "AUTO"
    ),
    ENGLISH(
        storageCode = "en",
        bcp47Tag = "en",
        nativeLabel = "English",
        shortBadge = "EN"
    ),
    SPANISH(
        storageCode = "es",
        bcp47Tag = "es",
        nativeLabel = "Español",
        shortBadge = "ES"
    ),
    GERMAN(
        storageCode = "de",
        bcp47Tag = "de",
        nativeLabel = "Deutsch",
        shortBadge = "DE"
    ),
    FRENCH(
        storageCode = "fr",
        bcp47Tag = "fr",
        nativeLabel = "Français",
        shortBadge = "FR"
    ),
    JAPANESE(
        storageCode = "ja",
        bcp47Tag = "ja",
        nativeLabel = "日本語",
        shortBadge = "JA"
    ),
    CHINESE_SIMPLIFIED(
        storageCode = "zh-CN",
        bcp47Tag = "zh-CN",
        nativeLabel = "简体中文",
        shortBadge = "中文"
    );

    companion object {
        val explicitLocales: List<AppLanguage> = entries.filter { it != SYSTEM }

        fun fromCodeOrTag(raw: String?): AppLanguage {
            val cleaned = raw
                ?.trim()
                ?.replace('_', '-')
                ?.lowercase()
                .orEmpty()

            return when {
                cleaned.isEmpty() || cleaned == "system" || cleaned == "auto" || cleaned == "default" -> SYSTEM
                cleaned == "en" || cleaned.startsWith("en-") -> ENGLISH
                cleaned == "es" || cleaned.startsWith("es-") -> SPANISH
                cleaned == "de" || cleaned.startsWith("de-") -> GERMAN
                cleaned == "fr" || cleaned.startsWith("fr-") -> FRENCH
                cleaned == "ja" || cleaned.startsWith("ja-") -> JAPANESE
                cleaned == "zh-cn" || cleaned == "zh-rcn" || cleaned == "zh-hans" ||
                    cleaned == "zh" || cleaned.startsWith("zh-") -> CHINESE_SIMPLIFIED
                else -> SYSTEM
            }
        }
    }
}

/**
 * Local zero-dependency JSON persistence store for the user's in-app language selection.
 */
class LocaleStore(private val backingFile: File) {

    private val lock = Any()

    fun read(): AppLanguage = synchronized(lock) {
        if (!backingFile.exists()) return@synchronized AppLanguage.SYSTEM
        runCatching {
            val obj = MiniJson.decodeObjectList(backingFile.readText(Charsets.UTF_8)).firstOrNull()
                ?: return@runCatching AppLanguage.SYSTEM
            AppLanguage.fromCodeOrTag(obj["language"])
        }.getOrDefault(AppLanguage.SYSTEM)
    }

    fun write(language: AppLanguage): AppLanguage = synchronized(lock) {
        backingFile.parentFile?.mkdirs()
        val encoded = MiniJson.encodeObjectList(
            listOf(
                linkedMapOf(
                    "language" to language.storageCode
                )
            )
        )
        backingFile.writeText(encoded, Charsets.UTF_8)
        language
    }
}
