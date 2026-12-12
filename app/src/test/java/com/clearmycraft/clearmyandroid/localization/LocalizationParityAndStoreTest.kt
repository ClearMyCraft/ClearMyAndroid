package com.clearmycraft.clearmyandroid.localization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
            "Expected comprehensive localized string table (> 100 keys), got ${baseStrings.size}",
            baseStrings.size >= 100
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
