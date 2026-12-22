package com.clearmycraft.clearmyandroid.core.shield

import com.clearmycraft.clearmyandroid.core.model.PushRiskSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ShieldPushAndWebApkTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `BrowserPushScanner extracts origin domain from Chromium web channel IDs tags and subText`() {
        // 1. Chromium web: channel ID
        assertEquals(
            "captcha-security-check.xyz",
            BrowserPushScanner.extractOriginDomain(
                channelId = "web:https://captcha-security-check.xyz:443;1728400100",
                notificationTag = null,
                subText = null,
                title = "System Alert",
                bodyText = "Tap here"
            )
        )

        // 2. Chromium persistent notification tag p#<origin>#...
        assertEquals(
            "device-protection-renew.top",
            BrowserPushScanner.extractOriginDomain(
                channelId = "sites",
                notificationTag = "p#https://device-protection-renew.top:443#0#812",
                subText = null,
                title = "Security Alert",
                bodyText = "Renew protection"
            )
        )

        // 3. Chromium n#<origin>#... tag
        assertEquals(
            "prize-spin-winner.click",
            BrowserPushScanner.extractOriginDomain(
                channelId = null,
                notificationTag = "n#https://prize-spin-winner.click#1",
                subText = null,
                title = "You won!",
                bodyText = null
            )
        )

        // 4. Firefox / DuckDuckGo subText
        assertEquals(
            "push-notify-hub.buzz",
            BrowserPushScanner.extractOriginDomain(
                channelId = "org.mozilla.firefox.push",
                notificationTag = null,
                subText = "via push-notify-hub.buzz",
                title = "Breaking update",
                bodyText = null
            )
        )

        // 5. Internal browser download notification must return null
        assertNull(
            BrowserPushScanner.extractOriginDomain(
                channelId = "downloads",
                notificationTag = null,
                subText = null,
                title = "report_2026.pdf",
                bodyText = "Download complete"
            )
        )
    }

    @Test
    fun `BrowserPushScanner scores scareware lures high while keeping legitimate sites normal`() {
        val scamVerdict = BrowserPushScanner.analyzeNotification(
            browserPackage = "com.android.chrome",
            channelId = "web:https://captcha-security-check.xyz:443;1728400100",
            notificationTag = null,
            subText = null,
            title = "Security Alert: 3 Virus Threats Detected!",
            bodyText = "Storage full — verify human to clean your phone",
            priorPushCountForDomain = 6
        )!!

        assertEquals(PushRiskSeverity.CRITICAL_SCAREWARE, scamVerdict.severity)
        assertTrue(scamVerdict.riskScore >= 85)
        assertEquals("Chrome", scamVerdict.browserName)

        val legitVerdict = BrowserPushScanner.analyzeNotification(
            browserPackage = "org.mozilla.firefox",
            channelId = "site_https://developer.android.com",
            notificationTag = null,
            subText = "developer.android.com",
            title = "Jetpack Compose release notes",
            bodyText = "Read the latest UI architecture guide",
            priorPushCountForDomain = 0
        )!!

        assertEquals(PushRiskSeverity.NORMAL_SITE, legitVerdict.severity)
        assertTrue(legitVerdict.riskScore < 30)
    }

    @Test
    fun `PushAuditStore persists domain counts auto-silence decisions and mute rules`() {
        val auditFile = File(tempFolder.root, "push_audit.json")
        val store = PushAuditStore(auditFile, clockMs = { 1_770_000_000_000L })
        store.setAutoSilenceScarewareEnabled(true)

        val (firstRec, shouldSilenceFirst) = store.recordNotification(
            browserPackage = "com.sec.android.app.sbrowser",
            channelId = "web:https://virus-alert-portal.top;17111",
            notificationTag = null,
            subText = null,
            title = "CRITICAL: Trojan virus detected!",
            bodyText = "Tap immediately",
            hasNativeUnsubscribe = true
        )!!

        assertTrue(shouldSilenceFirst)
        assertEquals(1, firstRec.pushCount)
        assertEquals(1, firstRec.blockedCount)
        assertTrue(firstRec.hasNativeUnsubscribe)

        val reloaded = PushAuditStore(auditFile)
        val persisted = reloaded.listRecords().single()
        assertEquals("virus-alert-portal.top", persisted.domain)
        assertEquals("Samsung Internet", persisted.browserName)
        assertTrue(persisted.isAutoMuted)

        reloaded.setSiteAutoMuted(persisted.id, false)
        assertFalse(reloaded.listRecords().single().isAutoMuted)
    }

    @Test
    fun `WebApkScanner detects Chromium and Samsung WebAPK packages and bound scam origins`() {
        val candidates = listOf(
            WebApkScanner.RawWebApkCandidate(
                packageName = "org.chromium.webapk.a91f4c02",
                appLabel = "System Security Alert",
                metadata = mapOf(
                    "org.chromium.webapk.shell_apk.startUrl" to "https://device-protection-renew.top/pwa",
                    "org.chromium.webapk.shell_apk.runtimeHost" to "com.android.chrome"
                ),
                apkSizeBytes = 420_000L,
                installedAtEpochMs = 1_760_000_000_000L
            ),
            WebApkScanner.RawWebApkCandidate(
                packageName = "org.videolan.vlc",
                appLabel = "VLC",
                metadata = emptyMap(),
                apkSizeBytes = 48_000_000L,
                installedAtEpochMs = 1_750_000_000_000L
            )
        )

        val found = WebApkScanner().scanCandidates(candidates)
        assertEquals(1, found.size)
        assertEquals("device-protection-renew.top", found.first().originDomain)
        assertEquals(PushRiskSeverity.CRITICAL_SCAREWARE, found.first().severity)
    }

    @Test
    fun `recognizes the unsubscribe button in all six languages and nothing else`() {
        listOf("Unsubscribe", "Cancelar suscripción", "Abmelden", "Se désabonner", "登録解除", "退订").forEach {
            assertTrue(it, BrowserPushScanner.isUnsubscribeLabel(it))
        }
        listOf(null, "", "Open", "Block now for free", "Settings").forEach {
            assertFalse(it.toString(), BrowserPushScanner.isUnsubscribeLabel(it))
        }
    }
}
