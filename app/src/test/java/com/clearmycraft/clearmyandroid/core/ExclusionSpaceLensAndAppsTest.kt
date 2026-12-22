package com.clearmycraft.clearmyandroid.core

import com.clearmycraft.clearmyandroid.core.demo.DemoRepository
import com.clearmycraft.clearmyandroid.core.model.InstalledPackageMeta
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import com.clearmycraft.clearmyandroid.core.scanner.AppManagerScanner
import com.clearmycraft.clearmyandroid.core.scanner.InstalledPackagesProvider
import com.clearmycraft.clearmyandroid.core.scanner.SpaceLensScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ExclusionSpaceLensAndAppsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `ExclusionStore persists ancestor path prefixes and package exclusions across reloads`() {
        val backing = File(tempFolder.root, "exclusions.json")
        val store = ExclusionStore(backing)
        store.addPath("/storage/emulated/0/WorkProjects/")
        store.addPackage("ORG.Telegram.Messenger")

        val reloaded = ExclusionStore(backing)
        assertTrue(reloaded.isExcluded("/storage/emulated/0/WorkProjects/spec.log"))
        assertTrue(reloaded.isExcluded("/storage/emulated/0/WorkProjects"))
        assertFalse(reloaded.isExcluded("/storage/emulated/0/WorkProjectsBackup/spec.log"))
        assertTrue(reloaded.isExcluded("/storage/emulated/0/Download/any.apk", "org.telegram.messenger"))

        reloaded.removePath("/storage/emulated/0/WorkProjects")
        assertFalse(reloaded.isExcluded("/storage/emulated/0/WorkProjects/spec.log"))
    }

    @Test
    fun `SpaceLensScanner computes hierarchical folder totals and breadcrumbs`() {
        val root = tempFolder.newFolder("internal_storage")
        File(root, "DCIM/Camera").apply {
            mkdirs()
            File(this, "a.mp4").writeBytes(ByteArray(6000))
            File(this, "b.jpg").writeBytes(ByteArray(2000))
        }
        File(root, "Download").apply {
            mkdirs()
            File(this, "archive.zip").writeBytes(ByteArray(3000))
        }
        // .ClearMyTrash must be excluded from Space Lens tree
        File(root, ".ClearMyTrash").apply {
            mkdirs()
            File(this, "payload.bin").writeBytes(ByteArray(9000))
        }

        val tree = SpaceLensScanner().scan(root, "Internal Storage")
        assertEquals(11_000L, tree.sizeBytes)
        assertEquals("DCIM", tree.children.first().name)
        assertEquals(8_000L, tree.children.first().sizeBytes)

        val cameraPath = File(root, "DCIM/Camera").absolutePath
        val crumbs = SpaceLensScanner.breadcrumbs(tree, cameraPath)
        assertEquals(listOf("Internal Storage", "DCIM", "Camera"), crumbs.map { it.name })
    }

    @Test
    fun `AppManagerScanner sums APK and shared media sizes while filtering system and self apps`() {
        val root = tempFolder.newFolder("apps_storage")
        val apkA = tempFolder.newFile("chat.apk").apply { writeBytes(ByteArray(3_000)) }
        val apkB = tempFolder.newFile("player.apk").apply { writeBytes(ByteArray(5_000)) }

        File(root, "Android/media/com.chat.app").apply {
            mkdirs()
            File(this, "video.mp4").writeBytes(ByteArray(10_000))
        }

        val provider = InstalledPackagesProvider {
            mapOf(
                "com.chat.app" to InstalledPackageMeta(
                    packageName = "com.chat.app",
                    appLabel = "Chat",
                    versionCode = 10L,
                    versionName = "1.0",
                    apkPaths = listOf(apkA.absolutePath),
                    isSystemApp = false
                ),
                "org.player.app" to InstalledPackageMeta(
                    packageName = "org.player.app",
                    appLabel = "Player",
                    versionCode = 20L,
                    versionName = "2.0",
                    apkPaths = listOf(apkB.absolutePath),
                    isSystemApp = false
                ),
                "com.android.systemui" to InstalledPackageMeta(
                    packageName = "com.android.systemui",
                    appLabel = "System UI",
                    versionCode = 35L,
                    versionName = "15",
                    isSystemApp = true
                ),
                "com.clearmycraft.clearmyandroid.debug" to InstalledPackageMeta(
                    packageName = "com.clearmycraft.clearmyandroid.debug",
                    appLabel = "ClearMyAndroid",
                    versionCode = 1L,
                    versionName = "0.1.0",
                    isSystemApp = false
                )
            )
        }

        val apps = AppManagerScanner(provider).scan(root)
        assertEquals(2, apps.size)
        assertEquals("com.chat.app", apps[0].packageName)
        assertEquals(13_000L, apps[0].totalVisibleBytes)
        assertEquals("org.player.app", apps[1].packageName)
        assertEquals(5_000L, apps[1].totalVisibleBytes)
    }

    @Test
    fun `DemoRepository provides rich synthetic snapshot with preserved duplicate originals`() {
        val snap = DemoRepository.buildSnapshot(nowMs = 1_760_000_000_000L)
        assertTrue(snap.isDemoMode)
        assertTrue(snap.smartCareItems.isNotEmpty())
        assertTrue(snap.declutterItems.isNotEmpty())
        assertTrue(snap.installedApps.size >= 6)
        assertTrue(snap.webApks.isNotEmpty())
        assertTrue(snap.adwareSuspects.isNotEmpty())
        assertTrue(snap.recentPopupTimeline.isNotEmpty())
        assertTrue(DemoRepository.initialPushAuditRecords().isNotEmpty())
        assertTrue(snap.spaceRoot.children.isNotEmpty())

        val dupOriginals = snap.declutterItems.filter { it.badge == "Original (Kept)" || it.badge == "Best Shot (Kept)" }
        assertFalse(dupOriginals.isEmpty())
        assertTrue(dupOriginals.all { !it.checkedByDefault })
    }

    @Test
    fun `an excluded folder also protects the folders around it`() {
        val store = ExclusionStore(File(tempFolder.root, "protects.json")).apply { addPath("/s/Music/Mixes") }

        assertTrue(store.protects("/s/Music/Mixes/a.mp3"))
        assertTrue(store.protects("/s/music"))
        assertFalse(store.protects("/s/Music/Mix"))
        assertFalse("Scans still look inside the parent folder", store.isExcluded("/s/Music"))
    }
}
