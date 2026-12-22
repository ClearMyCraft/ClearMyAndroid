package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.InstalledPackageMeta
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CorpseScannerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `flags uninstalled Android media corpses while preserving installed apps and OS allowlist`() {
        val root = tempFolder.newFolder("storage")

        // Installed app media folder -> MUST NOT be flagged
        File(root, "Android/media/org.telegram.messenger").apply {
            mkdirs()
            File(this, "voice.ogg").writeBytes(ByteArray(2048))
        }

        // Uninstalled app media folder -> MUST be flagged as Verified Corpse
        val uninstalledCorpse = File(root, "Android/media/com.activision.callofduty.shooter").apply {
            mkdirs()
            File(this, "shader_pack.bin").writeBytes(ByteArray(8192))
        }

        // System allowlisted package -> MUST NOT be flagged
        File(root, "Android/media/com.google.android.gms").apply {
            mkdirs()
            File(this, "cache.dat").writeBytes(ByteArray(1024))
        }

        // Standard OS folders -> MUST NOT be flagged
        File(root, "DCIM/Camera").apply {
            mkdirs()
            File(this, "photo.jpg").writeBytes(ByteArray(4096))
        }

        val provider = InstalledPackagesProvider {
            mapOf(
                "org.telegram.messenger" to InstalledPackageMeta(
                    packageName = "org.telegram.messenger",
                    appLabel = "Telegram",
                    versionCode = 1106L,
                    versionName = "11.6"
                )
            )
        }

        val corpses = CorpseScanner(provider).scan(root)
        assertEquals(1, corpses.size)
        assertEquals(uninstalledCorpse.absolutePath, corpses.first().path)
        assertEquals("Verified Corpse", corpses.first().badge)
        assertFalse("A leftover folder may hold the only copy of a photo", corpses.first().checkedByDefault)
    }

    @Test
    fun `detects shared vendor folder leftovers and respects ExclusionStore`() {
        val root = tempFolder.newFolder("storage_vendor")
        val tiktokDir = File(root, "Movies/TikTok").apply {
            mkdirs()
            File(this, "draft1.mp4").writeBytes(ByteArray(4096))
        }
        val capcutDir = File(root, "Download/CapCut").apply {
            mkdirs()
            File(this, "export.mp4").writeBytes(ByteArray(4096))
        }

        val exclusions = ExclusionStore(File(tempFolder.root, "exclusions.json")).apply {
            addPackage("com.lemon.lvoverseas") // Exclude CapCut package
        }

        val corpses = CorpseScanner(
            installedPackagesProvider = InstalledPackagesProvider { oneInstalledApp },
            exclusionStore = exclusions
        ).scan(root)

        assertEquals(1, corpses.size)
        assertEquals(tiktokDir.absolutePath, corpses.first().path)
        assertFalse(corpses.any { it.path == capcutDir.absolutePath })
        assertFalse(corpses.any { it.checkedByDefault })
    }

    @Test
    fun `finds nothing when Android does not answer which apps are installed`() {
        val root = tempFolder.newFolder("storage_no_answer")
        File(root, "Android/media/org.telegram.messenger").apply {
            mkdirs()
            File(this, "voice.ogg").writeBytes(ByteArray(2048))
        }

        assertTrue(CorpseScanner(InstalledPackagesProvider { emptyMap() }).scan(root).isEmpty())
    }

    @Test
    fun `leaves out a leftover folder that holds something excluded`() {
        val root = tempFolder.newFolder("storage_nested_exclusion")
        val keep = File(root, "Android/media/com.old.game/recordings").apply {
            mkdirs()
            File(this, "take1.mp4").writeBytes(ByteArray(2048))
        }
        val exclusions = ExclusionStore(File(tempFolder.root, "nested.json")).apply { addPath(keep.absolutePath) }

        val corpses = CorpseScanner(
            installedPackagesProvider = InstalledPackagesProvider { oneInstalledApp },
            exclusionStore = exclusions
        ).scan(root)

        assertTrue(corpses.isEmpty())
    }

    private val oneInstalledApp = mapOf(
        "org.fdroid.fdroid" to InstalledPackageMeta("org.fdroid.fdroid", "F-Droid", 1L, "1.0")
    )
}
