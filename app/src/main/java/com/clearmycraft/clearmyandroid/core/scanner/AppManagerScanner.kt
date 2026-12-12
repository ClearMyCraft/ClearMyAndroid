package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.InstalledAppEntry
import java.io.File

/**
 * Lists user-installed Android applications sorted by total accessible storage footprint
 * (base/split APK sizes + shared `Android/media/<package>` media size).
 */
class AppManagerScanner(
    private val installedPackagesProvider: InstalledPackagesProvider,
    private val selfPackagePrefixes: Set<String> = setOf("com.clearmycraft.clearmyandroid")
) {

    fun scan(storageRoot: File?): List<InstalledAppEntry> {
        val packages = installedPackagesProvider.installedPackages().values
        val entries = mutableListOf<InstalledAppEntry>()

        for (pkg in packages) {
            if (pkg.isSystemApp) continue
            if (selfPackagePrefixes.any { pkg.packageName.startsWith(it) }) continue

            val apkSize = pkg.apkPaths
                .map { File(it) }
                .filter { it.exists() && it.isFile }
                .sumOf { it.length() }

            val mediaDir = storageRoot?.let { File(it, "Android/media/${pkg.packageName}") }
            val sharedMediaBytes = if (mediaDir != null && mediaDir.isDirectory) {
                mediaDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            } else {
                0L
            }

            entries += InstalledAppEntry(
                packageName = pkg.packageName,
                label = pkg.appLabel.ifBlank { pkg.packageName },
                versionName = pkg.versionName.ifBlank { "1.0" },
                apkSizeBytes = apkSize,
                sharedMediaBytes = sharedMediaBytes,
                lastUpdatedEpochMs = pkg.lastUpdatedEpochMs,
                isSystemApp = false,
                daysSinceUsed = pkg.daysSinceLastUsed
            )
        }

        return entries.sortedByDescending { it.totalVisibleBytes }
    }
}
