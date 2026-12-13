package com.clearmycraft.clearmyandroid.core.shield

import com.clearmycraft.clearmyandroid.core.model.WebApkEntry
import com.clearmycraft.clearmyandroid.localization.AppStrings

/**
 * Sneaky WebAPK / Fake PWA Scam Scanner.
 * Audits installed packages immediately (even before a notification arrives!) for
 * `org.chromium.webapk.*`, `com.sec.android.app.sbrowser.webapk.*`, or packages carrying
 * `org.chromium.webapk.shell_apk.*` manifest metadata, surfacing their bound origin URL
 * and scam risk score for 1-tap `ACTION_DELETE` uninstallation.
 */
class WebApkScanner(
    private val strings: AppStrings = AppStrings.DefaultEnglish
) {

    data class RawWebApkCandidate(
        val packageName: String,
        val appLabel: String,
        val metadata: Map<String, String>,
        val apkSizeBytes: Long,
        val installedAtEpochMs: Long
    )

    fun scanCandidates(candidates: List<RawWebApkCandidate>): List<WebApkEntry> {
        val entries = mutableListOf<WebApkEntry>()
        for (candidate in candidates) {
            val pkgLower = candidate.packageName.lowercase()
            val hasShellMeta = candidate.metadata.keys.any { key ->
                key.startsWith(CHROMIUM_WEBAPK_META_PREFIX, ignoreCase = true) ||
                    key.startsWith(SAMSUNG_WEBAPK_META_PREFIX, ignoreCase = true)
            }
            val isWebApkPkg = pkgLower.startsWith(CHROMIUM_WEBAPK_PKG_PREFIX) ||
                pkgLower.startsWith(SAMSUNG_WEBAPK_PKG_PREFIX)

            if (!isWebApkPkg && !hasShellMeta) continue

            val startUrl = candidate.metadata["${CHROMIUM_WEBAPK_META_PREFIX}startUrl"]
                ?: candidate.metadata["${CHROMIUM_WEBAPK_META_PREFIX}scope"]
                ?: candidate.metadata["${SAMSUNG_WEBAPK_META_PREFIX}startUrl"]
                ?: candidate.metadata["${SAMSUNG_WEBAPK_META_PREFIX}scope"]
                ?: "https://unknown-webapk-origin.local"

            val hostBrowser = candidate.metadata["${CHROMIUM_WEBAPK_META_PREFIX}runtimeHost"]
                ?: candidate.metadata["${SAMSUNG_WEBAPK_META_PREFIX}runtimeHost"]
                ?: if (pkgLower.startsWith(SAMSUNG_WEBAPK_PKG_PREFIX)) "com.sec.android.app.sbrowser" else "com.android.chrome"

            val domain = BrowserPushScanner.normalizeHost(startUrl) ?: startUrl
            val verdict = BrowserPushScanner.scoreDomainAndContent(
                browserPackage = hostBrowser,
                domain = domain,
                title = candidate.appLabel,
                bodyText = startUrl,
                totalPushCount = 1,
                strings = strings
            )

            entries += WebApkEntry(
                packageName = candidate.packageName,
                label = candidate.appLabel.ifBlank { domain },
                boundOriginUrl = startUrl,
                originDomain = domain,
                hostBrowserPackage = hostBrowser,
                apkSizeBytes = candidate.apkSizeBytes,
                installedAtEpochMs = candidate.installedAtEpochMs,
                riskScore = verdict.riskScore,
                severity = verdict.severity,
                riskReasons = verdict.reasons,
                canonicalReasons = verdict.canonicalReasons
            )
        }

        return entries.sortedWith(
            compareByDescending<WebApkEntry> { it.riskScore }
                .thenByDescending { it.installedAtEpochMs }
        )
    }

    companion object {
        const val CHROMIUM_WEBAPK_PKG_PREFIX = "org.chromium.webapk."
        const val SAMSUNG_WEBAPK_PKG_PREFIX = "com.sec.android.app.sbrowser.webapk."
        const val CHROMIUM_WEBAPK_META_PREFIX = "org.chromium.webapk.shell_apk."
        const val SAMSUNG_WEBAPK_META_PREFIX = "com.sec.android.app.sbrowser.webapk.shell_apk."
    }
}
