package com.clearmycraft.clearmyandroid.core.automation

import java.util.Locale

/**
 * Hard-coded multi-language safety guard (`en`, `es`, `de`, `fr`, `ja`, `zh-CN`) for
 * Opt-In Experimental Accessibility Cache Clearing.
 *
 * Guarantees that ClearMyAndroid can ONLY ever tap an unambiguous "Clear cache" control and is
 * mathematically blocked from tapping "Clear data", "Clear storage", "Manage space",
 * "Uninstall", "Force stop", or "Reset" across all 6 supported languages and Android OEM skins.
 */
object CacheLabelSafetyGuard {

    private val FORBIDDEN_DESTRUCTIVE_TOKENS = listOf(
        // English (en)
        "data",
        "storage",
        "manage",
        "space",
        "uninstall",
        "remove",
        "delete",
        "archive",
        "reset",
        "force",
        "stop",
        "disable",
        "permission",
        "default",
        "battery",
        "notification",
        "restore",
        "account",
        "wipe",
        "all",
        // Spanish (es)
        "datos",
        "almacenamiento",
        "administrar",
        "gestionar",
        "espacio",
        "desinstalar",
        "eliminar",
        "archivar",
        "restablecer",
        "reiniciar",
        "forzar",
        "detener",
        "detención",
        "detencion",
        "inhabilitar",
        "desactivar",
        "permiso",
        "predeterminad",
        "batería",
        "bateria",
        "notificación",
        "notificacion",
        "cuenta",
        "todo",
        "toda",
        // German (de)
        "daten",
        "speicher",
        "verwalten",
        "platz",
        "deinstallieren",
        "löschen",
        "loschen",
        "entfernen",
        "archivieren",
        "zurücksetzen",
        "zurucksetzen",
        "erzwingen",
        "beenden",
        "deaktivieren",
        "berechtigung",
        "standard",
        "akku",
        "batterie",
        "benachrichtigung",
        "konto",
        "alle",
        // French (fr)
        "données",
        "donnees",
        "stockage",
        "gérer",
        "gerer",
        "espace",
        "désinstaller",
        "desinstaller",
        "supprimer",
        "archiver",
        "réinitialiser",
        "reinitialiser",
        "forcer",
        "arrêt",
        "arret",
        "désactiver",
        "desactiver",
        "autorisation",
        "défaut",
        "defaut",
        "compte",
        "toutes",
        "tous",
        // Japanese (ja)
        "データ",
        "ストレージ",
        "管理",
        "容量",
        "スペース",
        "アンインストール",
        "アーカイブ",
        "リセット",
        "初期設定",
        "強制",
        "停止",
        "無効",
        "権限",
        "通知",
        "バッテリー",
        "電池",
        "デフォルト",
        "アカウント",
        "すべて",
        "全て",
        // Simplified Chinese (zh-CN)
        "数据",
        "存储",
        "空间",
        "卸载",
        "删除",
        "移除",
        "归档",
        "重置",
        "强行",
        "强制",
        "结束",
        "停用",
        "禁用",
        "权限",
        "默认",
        "电池",
        "电量",
        "账号",
        "帐户",
        "账户",
        "全部",
        "所有"
    )

    private val ALLOWED_EXACT_CLEAR_CACHE_LABELS = setOf(
        // English
        "clear cache",
        // Spanish
        "borrar caché",
        "borrar cache",
        "borrar la caché",
        "borrar la cache",
        "vaciar caché",
        "vaciar cache",
        "limpiar caché",
        "limpiar cache",
        // German
        "cache leeren",
        // French
        "vider le cache",
        "effacer le cache",
        // Japanese
        "キャッシュを削除",
        "キャッシュを消去",
        // Simplified Chinese
        "清除缓存",
        "清理缓存"
    )

    private val FORBIDDEN_SUBMENU_ACTION_TOKENS = listOf(
        "clear", "data", "manage", "delete", "reset", "uninstall", "force", "wipe",
        "borrar", "eliminar", "limpiar", "vaciar", "datos", "administrar", "gestionar", "desinstalar",
        "leeren", "löschen", "loschen", "daten", "verwalten", "deinstallieren",
        "vider", "effacer", "supprimer", "données", "donnees", "gérer", "gerer", "désinstaller",
        "削除", "消去", "データ", "管理", "アンインストール",
        "清除", "清理", "删除", "数据", "卸载"
    )

    private val ALLOWED_STORAGE_SUBMENU_ROWS = setOf(
        // English
        "storage & cache",
        "storage and cache",
        "storage",
        "storage usage",
        // Spanish
        "almacenamiento y caché",
        "almacenamiento y cache",
        "almacenamiento",
        "uso de almacenamiento",
        // German
        "speicher & cache",
        "speicher und cache",
        "speicher",
        "speichernutzung",
        // French
        "espace de stockage et cache",
        "stockage et cache",
        "stockage",
        "espace de stockage",
        // Japanese
        "ストレージとキャッシュ",
        "ストレージ",
        "ストレージ使用状況",
        // Simplified Chinese
        "存储和缓存",
        "存储空间和缓存",
        "存储",
        "存储空间",
        "存储占用"
    )

    /**
     * Returns true ONLY when the node text or contentDescription unambiguously represents
     * "Clear cache" in one of the 6 supported languages and contains ZERO destructive tokens.
     */
    fun isSafeClearCacheAction(
        nodeText: CharSequence?,
        contentDescription: CharSequence? = null
    ): Boolean {
        val primary = normalize(nodeText)
        val secondary = normalize(contentDescription)

        if (primary.isEmpty() && secondary.isEmpty()) return false

        // Both text AND contentDescription (when present) must pass the hard-coded denylist!
        if (containsForbiddenToken(primary) || containsForbiddenToken(secondary)) {
            return false
        }

        // Every non-empty label field must match the exact "Clear cache" allowlist.
        if (primary.isNotEmpty() && primary !in ALLOWED_EXACT_CLEAR_CACHE_LABELS) {
            return false
        }
        if (secondary.isNotEmpty() && secondary !in ALLOWED_EXACT_CLEAR_CACHE_LABELS) {
            return false
        }

        return true
    }

    /**
     * True when everything written on a control says "Clear cache". A label is sometimes not clickable
     * itself, and the row around it may also hold "Clear data".
     */
    fun isSafeClickTarget(labels: List<CharSequence?>): Boolean {
        val written = labels.filter { normalize(it).isNotEmpty() }
        return written.isNotEmpty() && written.all { isSafeClearCacheAction(it) }
    }

    /**
     * Returns true ONLY for navigating from the top-level App Info page into the
     * "Storage & cache" / "Storage" sub-page (never matches any "Clear ..." button).
     */
    fun isSafeStorageSubmenuRow(nodeText: CharSequence?): Boolean {
        val clean = normalize(nodeText)
        if (clean.isEmpty()) return false
        if (FORBIDDEN_SUBMENU_ACTION_TOKENS.any { clean.contains(it) }) {
            return false
        }
        return clean in ALLOWED_STORAGE_SUBMENU_ROWS
    }

    private fun containsForbiddenToken(normalizedText: String): Boolean {
        if (normalizedText.isEmpty()) return false
        return FORBIDDEN_DESTRUCTIVE_TOKENS.any { token ->
            normalizedText.contains(token)
        }
    }

    private fun normalize(raw: CharSequence?): String {
        if (raw == null) return ""
        return raw.toString()
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
