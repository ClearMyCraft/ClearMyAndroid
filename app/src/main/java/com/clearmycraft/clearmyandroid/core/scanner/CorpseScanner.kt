package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.CleanupItemSpec
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.File

/**
 * CorpseFinder — Uninstalled App Leftovers engine.
 * Cross-references shared storage directories (`Android/media/<pkg>`, `Download/<App>`,
 * `Pictures/<App>`, `Movies/<App>`, `Documents/<App>`, and top-level vendor directories)
 * against currently installed package names and a strict system/OS allowlist.
 *
 * Nothing found here is selected by default. The app is gone, but its folder may hold photos,
 * recordings or chat backups that exist nowhere else.
 */
class CorpseScanner(
    private val installedPackagesProvider: InstalledPackagesProvider,
    private val exclusionStore: ExclusionStore? = null,
    private val strings: AppStrings = AppStrings.DefaultEnglish
) {

    data class KnownAppSignature(
        val displayName: String,
        val candidatePackages: Set<String>
    )

    fun scan(storageRoot: File): List<CleanupItem> {
        if (!storageRoot.exists() || !storageRoot.isDirectory) return emptyList()
        val installedLower = installedPackagesProvider.installedPackages().keys.map { it.lowercase() }.toSet()
        // Every phone has apps. An empty list means Android did not answer, and then every folder
        // would look like it belongs to an app that is gone.
        if (installedLower.isEmpty()) return emptyList()
        val corpses = mutableListOf<CleanupItem>()
        val seenPaths = hashSetOf<String>()

        // 1. Direct reverse-domain package folders inside Android/media/<pkg>
        val androidMediaDir = File(storageRoot, "Android/media")
        if (androidMediaDir.isDirectory) {
            androidMediaDir.listFiles()?.forEach { pkgDir ->
                if (!pkgDir.isDirectory) return@forEach
                val pkgName = pkgDir.name.trim()
                val pkgLower = pkgName.lowercase()
                if (!PACKAGE_NAME_REGEX.matches(pkgLower)) return@forEach
                if (isSystemAllowlistedPackage(pkgLower)) return@forEach
                if (pkgLower in installedLower) return@forEach
                if (exclusionStore?.protects(pkgDir.absolutePath, pkgLower) == true) return@forEach

                val size = computeDirBytes(pkgDir)
                val count = countFiles(pkgDir)
                if (size > 0L && seenPaths.add(pkgDir.absolutePath)) {
                    val label = KNOWN_PACKAGE_LABELS[pkgLower] ?: humanizePackage(pkgName)
                    val rel = ByteFormatter.shortenPath(pkgDir.absolutePath, storageRoot.absolutePath)
                    corpses += CleanupItem.fromSpec(
                        id = "corpse:${pkgDir.absolutePath}",
                        path = pkgDir.absolutePath,
                        category = CleanupCategory.APP_CORPSES,
                        sizeBytes = size,
                        lastModifiedEpochMs = pkgDir.lastModified(),
                        spec = CleanupItemSpec.MediaCorpse(
                            appLabel = label,
                            relPath = rel,
                            fileCount = count,
                            packageName = pkgName
                        ),
                        strings = strings,
                        isDirectory = true,
                        checkedByDefault = false,
                        associatedPackage = pkgLower
                    )
                }
            }
        }

        // 2. Shared media & vendor folders in Download/<App>, Pictures/<App>, Movies/<App>, Documents/<App>, and top-level
        val sharedContainers = listOf(
            storageRoot,
            File(storageRoot, "Download"),
            File(storageRoot, "Pictures"),
            File(storageRoot, "Movies"),
            File(storageRoot, "Documents")
        )

        for (container in sharedContainers) {
            if (!container.isDirectory) continue
            val isTopLevel = container.absolutePath == storageRoot.absolutePath
            container.listFiles()?.forEach { candidateDir ->
                if (!candidateDir.isDirectory) return@forEach
                val folderName = candidateDir.name
                if (isTopLevel && folderName in SYSTEM_TOP_LEVEL_ALLOWLIST) return@forEach
                if (folderName.startsWith(".")) return@forEach

                val folderLower = folderName.lowercase()
                val matchedSig = FOLDER_SIGNATURES[folderLower]
                val isReverseDomainFolder = PACKAGE_NAME_REGEX.matches(folderLower)

                val candidatePackages: Set<String>? = when {
                    matchedSig != null -> matchedSig.candidatePackages
                    isReverseDomainFolder && !isSystemAllowlistedPackage(folderLower) -> setOf(folderLower)
                    else -> null
                }

                if (candidatePackages != null) {
                    val isAnyInstalled = candidatePackages.any { it.lowercase() in installedLower }
                    val primaryPkg = candidatePackages.first()
                    if (!isAnyInstalled && exclusionStore?.protects(candidateDir.absolutePath, primaryPkg) != true) {
                        val size = computeDirBytes(candidateDir)
                        val count = countFiles(candidateDir)
                        if (size > 0L && seenPaths.add(candidateDir.absolutePath)) {
                            val display = matchedSig?.displayName ?: humanizePackage(folderName)
                            val rel = ByteFormatter.shortenPath(candidateDir.absolutePath, storageRoot.absolutePath)
                            corpses += CleanupItem.fromSpec(
                                id = "corpse:${candidateDir.absolutePath}",
                                path = candidateDir.absolutePath,
                                category = CleanupCategory.APP_CORPSES,
                                sizeBytes = size,
                                lastModifiedEpochMs = candidateDir.lastModified(),
                                spec = CleanupItemSpec.VendorFolderCorpse(
                                    displayLabel = display,
                                    relPath = rel,
                                    fileCount = count,
                                    primaryPkg = primaryPkg,
                                    isVerifiedReverseDomain = isReverseDomainFolder
                                ),
                                strings = strings,
                                isDirectory = true,
                                checkedByDefault = false,
                                associatedPackage = primaryPkg
                            )
                        }
                    }
                }
            }
        }

        return corpses.sortedByDescending { it.sizeBytes }
    }

    private fun isSystemAllowlistedPackage(pkgLower: String): Boolean {
        return SYSTEM_PACKAGE_PREFIXES.any { pkgLower == it.trimEnd('.') || pkgLower.startsWith(it) }
    }

    private fun computeDirBytes(dir: File): Long {
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun countFiles(dir: File): Int {
        return dir.walkTopDown().count { it.isFile }
    }

    private fun humanizePackage(pkg: String): String {
        val tail = pkg.substringAfterLast('.')
        return tail.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    companion object {
        private val PACKAGE_NAME_REGEX = Regex("^[a-z][a-z0-9_]*(\\.[a-z0-9_]+){2,}$")

        val SYSTEM_TOP_LEVEL_ALLOWLIST = setOf(
            "Android",
            "DCIM",
            "Download",
            "Downloads",
            "Pictures",
            "Movies",
            "Music",
            "Documents",
            "Alarms",
            "Audiobooks",
            "Notifications",
            "Podcasts",
            "Recordings",
            "Ringtones",
            "Backup",
            "Screenshots",
            ".ClearMyTrash"
        )

        val SYSTEM_PACKAGE_PREFIXES = listOf(
            "android.",
            "com.android.",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.google.android.providers.",
            "com.sec.android.",
            "com.samsung.android.",
            "com.qualcomm.",
            "com.clearmycraft.clearmyandroid"
        )

        val FOLDER_SIGNATURES: Map<String, KnownAppSignature> = mapOf(
            "whatsapp" to KnownAppSignature("WhatsApp", setOf("com.whatsapp", "com.whatsapp.w4b")),
            "telegram" to KnownAppSignature("Telegram", setOf("org.telegram.messenger", "org.telegram.messenger.web")),
            "tiktok" to KnownAppSignature("TikTok", setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")),
            "capcut" to KnownAppSignature("CapCut", setOf("com.lemon.lvoverseas")),
            "instagram" to KnownAppSignature("Instagram", setOf("com.instagram.android")),
            "snapchat" to KnownAppSignature("Snapchat", setOf("com.snapchat.android")),
            "viber" to KnownAppSignature("Viber", setOf("com.viber.voip")),
            "wechat" to KnownAppSignature("WeChat", setOf("com.tencent.mm")),
            "tencent" to KnownAppSignature("Tencent / PUBG", setOf("com.tencent.mm", "com.tencent.ig")),
            "signal" to KnownAppSignature("Signal", setOf("org.thoughtcrime.securesms")),
            "discord" to KnownAppSignature("Discord", setOf("com.discord")),
            "reddit" to KnownAppSignature("Reddit", setOf("com.reddit.frontpage")),
            "camscanner" to KnownAppSignature("CamScanner", setOf("com.intsig.camscanner")),
            "picsart" to KnownAppSignature("PicsArt", setOf("com.picsart.studio")),
            "snapseed" to KnownAppSignature("Snapseed", setOf("com.niksoftware.snapseed")),
            "inshot" to KnownAppSignature("InShot", setOf("com.camerasideas.instashot")),
            "genshinimpact" to KnownAppSignature("Genshin Impact", setOf("com.mihoyo.genshinimpact")),
            "callofduty" to KnownAppSignature("Call of Duty Mobile", setOf("com.activision.callofduty.shooter"))
        )

        val KNOWN_PACKAGE_LABELS: Map<String, String> = mapOf(
            "com.whatsapp" to "WhatsApp",
            "com.whatsapp.w4b" to "WhatsApp Business",
            "org.telegram.messenger" to "Telegram",
            "com.zhiliaoapp.musically" to "TikTok",
            "com.ss.android.ugc.trill" to "TikTok",
            "com.lemon.lvoverseas" to "CapCut",
            "com.instagram.android" to "Instagram",
            "com.snapchat.android" to "Snapchat",
            "com.activision.callofduty.shooter" to "Call of Duty Mobile",
            "com.tencent.ig" to "PUBG Mobile",
            "com.mihoyo.genshinimpact" to "Genshin Impact",
            "com.discord" to "Discord"
        )
    }
}
