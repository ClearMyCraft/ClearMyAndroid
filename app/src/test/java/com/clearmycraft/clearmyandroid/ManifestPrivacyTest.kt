package com.clearmycraft.clearmyandroid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ManifestPrivacyTest {

    private fun locateManifest(): File {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate src/main/AndroidManifest.xml from ${File(".").absolutePath}")
    }

    @Test
    fun `manifest declares zero INTERNET or network state permissions`() {
        val manifestFile = locateManifest()
        val rawXml = manifestFile.readText(Charsets.UTF_8)

        assertFalse(
            "AndroidManifest.xml must NEVER reference android.permission.INTERNET",
            rawXml.contains("android.permission.INTERNET")
        )
        assertFalse(
            "AndroidManifest.xml must NEVER reference android.permission.ACCESS_NETWORK_STATE",
            rawXml.contains("android.permission.ACCESS_NETWORK_STATE")
        )
        assertFalse(
            "AndroidManifest.xml must NEVER reference android.permission.ACCESS_WIFI_STATE",
            rawXml.contains("android.permission.ACCESS_WIFI_STATE")
        )

        val dbf = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val doc = dbf.newDocumentBuilder().parse(manifestFile)
        val nodes = doc.getElementsByTagName("uses-permission")
        val declaredPermissions = mutableListOf<String>()
        for (i in 0 until nodes.length) {
            val attr = nodes.item(i).attributes.getNamedItemNS(
                "http://schemas.android.com/apk/res/android",
                "name"
            )
            if (attr != null) {
                declaredPermissions += attr.nodeValue
            }
        }

        val forbidden = setOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.ACCESS_WIFI_STATE",
            "android.permission.CHANGE_NETWORK_STATE"
        )
        assertTrue(
            "Forbidden network permissions found: ${declaredPermissions.intersect(forbidden)}",
            declaredPermissions.intersect(forbidden).isEmpty()
        )
    }

    @Test
    fun `nothing is copied off the phone by backups or transfers`() {
        val manifest = locateManifest()
        val rawXml = manifest.readText(Charsets.UTF_8)
        assertTrue(rawXml.contains("android:allowBackup=\"false\""))
        assertTrue(rawXml.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""))

        val rules = File(manifest.parentFile, "res/xml/data_extraction_rules.xml").readText(Charsets.UTF_8)
        for (domain in listOf("root", "file", "database", "sharedpref", "external")) {
            val excluded = Regex("<exclude domain=\"$domain\" path=\"\\.\" />").findAll(rules).count()
            assertEquals("$domain must be left out of cloud backups and transfers", 2, excluded)
        }
    }

    @Test
    fun `manifest declares offline storage shield listener and share clean targets`() {
        val manifestFile = locateManifest()
        val rawXml = manifestFile.readText(Charsets.UTF_8)
        val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val doc = dbf.newDocumentBuilder().parse(manifestFile)
        val nodes = doc.getElementsByTagName("uses-permission")

        val permissions = mutableMapOf<String, String?>()
        for (i in 0 until nodes.length) {
            val attrs = nodes.item(i).attributes
            val name = attrs.getNamedItemNS("http://schemas.android.com/apk/res/android", "name")?.nodeValue
            val maxSdk = attrs.getNamedItemNS("http://schemas.android.com/apk/res/android", "maxSdkVersion")?.nodeValue
            if (name != null) {
                permissions[name] = maxSdk
            }
        }

        assertTrue(permissions.containsKey("android.permission.MANAGE_EXTERNAL_STORAGE"))
        assertTrue(permissions.containsKey("android.permission.READ_MEDIA_IMAGES"))
        assertTrue(permissions.containsKey("android.permission.READ_MEDIA_VIDEO"))
        assertTrue(permissions.containsKey("android.permission.READ_MEDIA_AUDIO"))
        assertTrue(permissions.containsKey("android.permission.QUERY_ALL_PACKAGES"))
        assertTrue(permissions.containsKey("android.permission.REQUEST_DELETE_PACKAGES"))
        assertTrue(permissions.containsKey("android.permission.PACKAGE_USAGE_STATS"))
        assertEquals("32", permissions["android.permission.READ_EXTERNAL_STORAGE"])

        assertTrue(rawXml.contains(".service.PushShieldService"))
        assertTrue(rawXml.contains("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"))
        assertTrue(rawXml.contains(".service.ScanSchedulerJobService"))
        assertTrue(rawXml.contains("android.permission.BIND_JOB_SERVICE"))
        assertTrue(rawXml.contains(".service.CacheAutomationAccessibilityService"))
        assertTrue(rawXml.contains("android.permission.BIND_ACCESSIBILITY_SERVICE"))
        assertTrue(rawXml.contains(".widget.ClearMyAppWidgetProvider"))
        assertTrue(rawXml.contains(".ShareCleanActivity"))
        assertTrue(rawXml.contains("androidx.core.content.FileProvider"))
    }
}
