package com.clearmycraft.clearmyandroid.localization

import com.clearmycraft.clearmyandroid.core.demo.DemoRepository
import com.clearmycraft.clearmyandroid.core.model.ScanProgress
import com.clearmycraft.clearmyandroid.core.privacy.PrivacyScrubber
import com.clearmycraft.clearmyandroid.core.safety.CleanupHistoryStore
import com.clearmycraft.clearmyandroid.ui.ClearMyViewModel
import com.clearmycraft.clearmyandroid.ui.InspectedPhotoState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

class LocalizationParityAndStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun locateMainDir(): File {
        val candidates = listOf(
            File("src/main"),
            File("app/src/main")
        )
        return candidates.firstOrNull { File(it, "AndroidManifest.xml").exists() }
            ?: error("Could not locate src/main from ${File(".").absolutePath}")
    }

    private fun parseStringsMap(stringsXml: File): Map<String, String> {
        assertTrue("Expected strings file to exist: ${stringsXml.path}", stringsXml.exists())
        val dbf = DocumentBuilderFactory.newInstance()
        val doc = dbf.newDocumentBuilder().parse(stringsXml)
        val nodes = doc.getElementsByTagName("string")
        val result = linkedMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            val key = node.attributes?.getNamedItem("name")?.nodeValue
                ?: error("Missing name attribute in ${stringsXml.path}")
            assertFalse("Duplicate string key '$key' in ${stringsXml.path}", result.containsKey(key))
            result[key] = node.textContent ?: ""
        }
        return result
    }

    @Test
    fun `all 6 language strings xml files maintain 100 percent non-blank key and format parity`() {
        val resDir = File(locateMainDir(), "res")
        val baseStrings = parseStringsMap(File(resDir, "values/strings.xml"))
        assertTrue(
            "Expected comprehensive whole-app localized string table (>= 450 keys), got ${baseStrings.size}",
            baseStrings.size >= 450
        )

        baseStrings.forEach { (key, value) ->
            assertTrue("Base English string '$key' must not be blank", value.trim().isNotEmpty())
        }

        val placeholderRegex = Regex("%(\\d+\\$)?[sd]")
        val translatedDirs = listOf(
            "values-es",
            "values-de",
            "values-fr",
            "values-ja",
            "values-zh-rCN"
        )

        for (dirName in translatedDirs) {
            val localizedFile = File(resDir, "$dirName/strings.xml")
            val localizedMap = parseStringsMap(localizedFile)

            val missingKeys = baseStrings.keys - localizedMap.keys
            val extraKeys = localizedMap.keys - baseStrings.keys
            assertTrue(
                "Missing keys in $dirName/strings.xml: $missingKeys",
                missingKeys.isEmpty()
            )
            assertTrue(
                "Unexpected extra keys in $dirName/strings.xml: $extraKeys",
                extraKeys.isEmpty()
            )

            for ((key, baseValue) in baseStrings) {
                val translatedValue = localizedMap[key].orEmpty()
                assertTrue(
                    "Translated key '$key' in $dirName/strings.xml must be non-blank",
                    translatedValue.trim().isNotEmpty()
                )

                val expectedTokens = placeholderRegex.findAll(baseValue).map { it.value }.toSet()
                val actualTokens = placeholderRegex.findAll(translatedValue).map { it.value }.toSet()
                assertEquals(
                    "Format specifier mismatch for '$key' in $dirName/strings.xml",
                    expectedTokens,
                    actualTokens
                )
            }
        }
    }

    @Test
    fun `live snapshot and ViewModel state relocalize cleanly across all 6 languages without rescanning`() {
        val resDir = File(locateMainDir(), "res")
        val enStrings = AppStrings.fromStringMap(parseStringsMap(File(resDir, "values/strings.xml")), Locale.ENGLISH)

        val fixedNow = 1_780_000_000_000L
        val baseSnapshot = DemoRepository.buildSnapshot(nowMs = fixedNow, strings = enStrings)
        val basePush = DemoRepository.initialPushAuditRecords(nowMs = fixedNow, strings = enStrings)
        val baseQuarantine = DemoRepository.initialQuarantineEntries(nowMs = fixedNow, strings = enStrings)
        val baseHistory = DemoRepository.initialCleanupHistorySessions(nowMs = fixedNow, strings = enStrings)
        val basePhoto = InspectedPhotoState(
            sourceUri = null,
            displayName = "PXL_Sample.jpg",
            inspection = PrivacyScrubber.MetadataInspection(
                format = PrivacyScrubber.ImageContainerFormat.JPEG,
                hasExif = true,
                hasGps = true,
                hasXmpOrIptc = true,
                metadataBytes = 38_420,
                detectedFields = listOf("GPS Coordinates", "Device Make & Model", "XMP Container Metadata")
            ),
            lastActionSummary = "ready",
            isDemoSample = true
        ).relocalize(enStrings)
        val baseProgress = ScanProgress(
            stageTitle = "Preparing offline scanners",
            currentPath = "/storage/emulated/0",
            fraction = 0.1f,
            stageKey = "scan_stage_preparing"
        )

        val targetLanguages = listOf(
            "values-es" to Locale.forLanguageTag("es"),
            "values-de" to Locale.GERMAN,
            "values-fr" to Locale.FRENCH,
            "values-ja" to Locale.JAPANESE,
            "values-zh-rCN" to Locale.SIMPLIFIED_CHINESE
        )

        val historyStore = CleanupHistoryStore(File(tempFolder.root, "hist_loc.json"))

        for ((dirName, locale) in targetLanguages) {
            val langMap = parseStringsMap(File(resDir, "$dirName/strings.xml"))
            val targetStrings = AppStrings.fromStringMap(langMap, locale)

            val relocalized = ClearMyViewModel.relocalizeSnapshot(baseSnapshot, targetStrings)

            // Every item badge and "Why safe" safetyReason must translate into the active language
            assertEquals(baseSnapshot.allCleanupItems.size, relocalized.allCleanupItems.size)
            relocalized.allCleanupItems.zip(baseSnapshot.allCleanupItems).forEach { (locItem, enItem) ->
                assertNotEquals(
                    "Expected safetyReason for ${locItem.id} to translate in $dirName",
                    enItem.safetyReason,
                    locItem.safetyReason
                )
                assertNotEquals(
                    "Expected badge for ${locItem.id} to translate in $dirName",
                    enItem.badge,
                    locItem.badge
                )
            }

            // Space Lens root, SystemStorageExplainer buckets, and Storage Bugs translate
            assertEquals(langMap["lens_root_internal_storage"], relocalized.spaceRoot.name)
            relocalized.systemBuckets.zip(baseSnapshot.systemBuckets).forEach { (locBucket, enBucket) ->
                assertNotEquals("Bucket title '${enBucket.id}' must translate in $dirName", enBucket.title, locBucket.title)
                assertNotEquals("Bucket advice '${enBucket.id}' must translate in $dirName", enBucket.safeActionAdvice, locBucket.safeActionAdvice)
            }
            relocalized.storageBugs.zip(baseSnapshot.storageBugs).forEach { (locBug, enBug) ->
                assertNotEquals("Bug title '${enBug.id}' must translate in $dirName", enBug.title, locBug.title)
                assertNotEquals("Bug action '${enBug.id}' must translate in $dirName", enBug.recommendedAction, locBug.recommendedAction)
            }

            // Adware Detective, Popup Timeline, WebAPK & Push Shield reasons translate
            assertNotEquals(
                baseSnapshot.adwareSuspects.first().displayLabel,
                relocalized.adwareSuspects.first().displayLabel
            )
            assertNotEquals(
                baseSnapshot.adwareSuspects.first().riskReasons,
                relocalized.adwareSuspects.first().riskReasons
            )
            assertNotEquals(
                baseSnapshot.recentPopupTimeline.first().riskBadges,
                relocalized.recentPopupTimeline.first().riskBadges
            )
            assertNotEquals(
                baseSnapshot.webApks.first().riskReasons,
                relocalized.webApks.first().riskReasons
            )

            val locPush = basePush.map { it.relocalize(targetStrings) }
            assertNotEquals(basePush.first().reasons, locPush.first().reasons)
            assertNotEquals(basePush.first().lastTitle, locPush.first().lastTitle)

            // Quarantine, History, EXIF fields, ScanProgress & Export Log translate
            val locQuarantine = baseQuarantine.map { it.relocalize(targetStrings) }
            assertNotEquals(baseQuarantine.first().categoryName, locQuarantine.first().categoryName)

            val locHistory = baseHistory.map { it.relocalize(targetStrings) }
            val exportedTxt = historyStore.formatPlainTextLog(
                sessions = locHistory,
                activeQuarantineIds = setOf("demo-trash-01"),
                strings = targetStrings
            )
            val expectedHeader = langMap.getValue("log_export_header_title").replace("\\'", "'")
            assertTrue(exportedTxt.contains(expectedHeader))

            val locPhoto = basePhoto.relocalize(targetStrings)
            assertNotEquals(basePhoto.localizedDetectedFields, locPhoto.localizedDetectedFields)

            val locProgress = ClearMyViewModel.relocalizeScanProgress(baseProgress, targetStrings)
            assertEquals(langMap["scan_stage_preparing"], locProgress.stageTitle)

            // Round-trip back to English restores exact English strings!
            val roundTripEn = ClearMyViewModel.relocalizeSnapshot(relocalized, enStrings)
            assertEquals(baseSnapshot.allCleanupItems.map { it.safetyReason }, roundTripEn.allCleanupItems.map { it.safetyReason })
            assertEquals(baseSnapshot.systemBuckets.map { it.title }, roundTripEn.systemBuckets.map { it.title })
        }
    }

    @Test
    fun `locales_config xml lists all 6 locales and AndroidManifest wires android localeConfig`() {
        val mainDir = locateMainDir()
        val localesConfigFile = File(mainDir, "res/xml/locales_config.xml")
        assertTrue("res/xml/locales_config.xml must exist", localesConfigFile.exists())

        val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val doc = dbf.newDocumentBuilder().parse(localesConfigFile)
        val localeNodes = doc.getElementsByTagName("locale")
        val configuredLocales = mutableSetOf<String>()
        for (i in 0 until localeNodes.length) {
            val nameAttr = localeNodes.item(i).attributes.getNamedItemNS(
                "http://schemas.android.com/apk/res/android",
                "name"
            )
            if (nameAttr != null) {
                configuredLocales += nameAttr.nodeValue
            }
        }

        val expectedSixLocales = setOf("en", "es", "de", "fr", "ja", "zh-CN")
        assertEquals(
            "locales_config.xml must declare all 6 supported locales",
            expectedSixLocales,
            configuredLocales
        )

        val manifestXml = File(mainDir, "AndroidManifest.xml").readText(Charsets.UTF_8)
        assertTrue(
            "AndroidManifest.xml <application> must wire android:localeConfig=\"@xml/locales_config\"",
            manifestXml.contains("android:localeConfig=\"@xml/locales_config\"")
        )
    }

    @Test
    fun `LocaleStore persists and AppLocalizer resolves all 6 languages plus system default`() {
        val backingFile = File(tempFolder.root, "locale_config.json")
        val store = LocaleStore(backingFile)

        // Default before any write is SYSTEM
        assertEquals(AppLanguage.SYSTEM, store.read())

        for (lang in AppLanguage.entries) {
            store.write(lang)
            assertEquals(lang, LocaleStore(backingFile).read())
        }

        // Tag normalization coverage
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCodeOrTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCodeOrTag("system"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCodeOrTag("en-US"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromCodeOrTag("es-MX"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.fromCodeOrTag("de-DE"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromCodeOrTag("fr-FR"))
        assertEquals(AppLanguage.JAPANESE, AppLanguage.fromCodeOrTag("ja-JP"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.fromCodeOrTag("zh-rCN"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.fromCodeOrTag("zh_CN"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.fromCodeOrTag("zh-CN"))

        // Locale resolution coverage
        assertEquals("es", AppLocalizer.resolveLocale(AppLanguage.SPANISH, Locale.US).language)
        assertEquals("de", AppLocalizer.resolveLocale(AppLanguage.GERMAN, Locale.US).language)
        assertEquals("fr", AppLocalizer.resolveLocale(AppLanguage.FRENCH, Locale.US).language)
        assertEquals("ja", AppLocalizer.resolveLocale(AppLanguage.JAPANESE, Locale.US).language)
        val zhLocale = AppLocalizer.resolveLocale(AppLanguage.CHINESE_SIMPLIFIED, Locale.US)
        assertEquals("zh", zhLocale.language)
        assertEquals("CN", zhLocale.country)
        assertEquals(Locale.JAPAN, AppLocalizer.resolveLocale(AppLanguage.SYSTEM, Locale.JAPAN))
    }
}
