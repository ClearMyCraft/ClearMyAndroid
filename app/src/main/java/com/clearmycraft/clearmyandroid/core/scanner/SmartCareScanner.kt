package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.ApkArchiveMeta
import com.clearmycraft.clearmyandroid.core.model.ApkInstallStatus
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.CleanupItemSpec
import com.clearmycraft.clearmyandroid.core.model.InstalledPackageMeta
import com.clearmycraft.clearmyandroid.core.model.JunkFileKind
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.File

fun interface ApkMetadataReader {
    fun readArchive(apkFile: File): ApkArchiveMeta?
}

fun interface InstalledPackagesProvider {
    fun installedPackages(): Map<String, InstalledPackageMeta>
}

class SmartCareScanner(
    private val apkMetadataReader: ApkMetadataReader = ApkMetadataReader { null },
    private val installedPackagesProvider: InstalledPackagesProvider = InstalledPackagesProvider { emptyMap() },
    private val exclusionStore: ExclusionStore? = null,
    private val strings: AppStrings = AppStrings.DefaultEnglish,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {

    /**
     * @param seesAllFiles false when the app only has access to photos and videos. Android then hides
     * other files, so a folder full of documents would look empty.
     */
    fun scan(storageRoot: File, seesAllFiles: Boolean = true): List<CleanupItem> {
        if (!storageRoot.exists() || !storageRoot.isDirectory) return emptyList()
        val installed = installedPackagesProvider.installedPackages()
        val results = mutableListOf<CleanupItem>()

        results += scanApkInstallers(storageRoot, installed)
        results += scanExpendableJunk(storageRoot)
        if (seesAllFiles) results += scanEmptyDirectories(storageRoot)

        return results.sortedByDescending { it.sizeBytes }
    }

    fun classifyApk(
        apkFile: File,
        archiveMeta: ApkArchiveMeta?,
        installed: Map<String, InstalledPackageMeta>
    ): ApkInstallStatus {
        val pkg = archiveMeta?.packageName?.lowercase() ?: return ApkInstallStatus.STANDALONE_APK
        val installedMeta = installed[pkg] ?: installed.entries.firstOrNull { it.key.equals(pkg, ignoreCase = true) }?.value
            ?: return ApkInstallStatus.STANDALONE_APK

        return when {
            archiveMeta.versionCode < installedMeta.versionCode -> ApkInstallStatus.OUTDATED_VERSION
            archiveMeta.versionCode == installedMeta.versionCode -> ApkInstallStatus.ALREADY_INSTALLED
            else -> ApkInstallStatus.STANDALONE_APK
        }
    }

    fun scanApkInstallers(
        storageRoot: File,
        installed: Map<String, InstalledPackageMeta> = installedPackagesProvider.installedPackages()
    ): List<CleanupItem> {
        val items = mutableListOf<CleanupItem>()
        val seenPaths = hashSetOf<String>()

        walkAccessibleFiles(storageRoot, maxDepth = 5) { file ->
            if (!file.isFile) return@walkAccessibleFiles
            val ext = file.extension.lowercase()
            if (ext !in APK_EXTENSIONS) return@walkAccessibleFiles
            if (!seenPaths.add(file.absolutePath)) return@walkAccessibleFiles

            val archiveMeta = if (ext == "apk") apkMetadataReader.readArchive(file) else null
            if (exclusionStore?.isExcluded(file.absolutePath, archiveMeta?.packageName) == true) {
                return@walkAccessibleFiles
            }

            val status = classifyApk(file, archiveMeta, installed)
            val checkedByDefault = status != ApkInstallStatus.STANDALONE_APK
            val displayLabel = archiveMeta?.appLabel?.takeIf { it.isNotBlank() } ?: file.name
            val versionNote = archiveMeta?.versionName?.let { "v$it" } ?: ext.uppercase()
            val relPath = ByteFormatter.shortenPath(file.absolutePath, storageRoot.absolutePath)

            items += CleanupItem.fromSpec(
                id = "apk:${file.absolutePath}",
                path = file.absolutePath,
                category = CleanupCategory.ORPHANED_APKS,
                sizeBytes = file.length(),
                lastModifiedEpochMs = file.lastModified(),
                spec = CleanupItemSpec.ApkInstaller(
                    displayLabel = displayLabel,
                    versionNote = versionNote,
                    relPath = relPath,
                    status = status
                ),
                strings = strings,
                isDirectory = false,
                checkedByDefault = checkedByDefault,
                associatedPackage = archiveMeta?.packageName
            )
        }
        return items.sortedByDescending { it.sizeBytes }
    }

    fun scanExpendableJunk(storageRoot: File): List<CleanupItem> {
        val items = mutableListOf<CleanupItem>()

        // 1. Thumbnail cache directories (.thumbnails)
        val thumbnailCandidates = listOf(
            File(storageRoot, "DCIM/.thumbnails"),
            File(storageRoot, "Pictures/.thumbnails"),
            File(storageRoot, "Movies/.thumbnails")
        )
        for (thumbDir in thumbnailCandidates) {
            if (thumbDir.isDirectory && exclusionStore?.protects(thumbDir.absolutePath) != true) {
                val files = thumbDir.listFiles()?.filter { it.isFile }.orEmpty()
                val totalBytes = files.sumOf { it.length() }
                if (totalBytes > 0L) {
                    val rel = ByteFormatter.shortenPath(thumbDir.absolutePath, storageRoot.absolutePath)
                    items += CleanupItem.fromSpec(
                        id = "junk-dir:${thumbDir.absolutePath}",
                        path = thumbDir.absolutePath,
                        category = CleanupCategory.EXPENDABLE_JUNK,
                        sizeBytes = totalBytes,
                        lastModifiedEpochMs = thumbDir.lastModified(),
                        spec = CleanupItemSpec.ThumbnailCache(
                            parentName = thumbDir.parentFile?.name,
                            relPath = rel,
                            fileCount = files.size
                        ),
                        strings = strings,
                        isDirectory = true,
                        checkedByDefault = true
                    )
                }
            }
        }

        // 2. Expendable files (.tmp, .temp, .log, .bak, .old, crash dumps)
        walkAccessibleFiles(storageRoot, maxDepth = 5) { file ->
            if (!file.isFile) return@walkAccessibleFiles
            if (file.absolutePath.contains("/.thumbnails/")) return@walkAccessibleFiles
            if (isExcluded(file.absolutePath)) return@walkAccessibleFiles

            val nameLower = file.name.lowercase()
            val ext = file.extension.lowercase()
            // The name alone proves little: "crash_course_notes.pdf" is not a crash dump.
            val isCrashDump = nameLower.startsWith("hs_err_pid") ||
                ext in DUMP_EXTENSIONS ||
                (nameLower.startsWith("crash_") && ext == "log")
            val isJunkExt = ext in JUNK_EXTENSIONS

            if ((isJunkExt || isCrashDump) && file.length() > 0L) {
                val rel = ByteFormatter.shortenPath(file.absolutePath, storageRoot.absolutePath)
                val kind = when {
                    isCrashDump -> JunkFileKind.CRASH_DUMP
                    ext == "log" -> JunkFileKind.LOG_FILE
                    ext == "bak" || ext == "old" -> JunkFileKind.BACKUP_REMNANT
                    else -> JunkFileKind.TEMP_FILE
                }
                items += CleanupItem.fromSpec(
                    id = "junk:${file.absolutePath}",
                    path = file.absolutePath,
                    category = CleanupCategory.EXPENDABLE_JUNK,
                    sizeBytes = file.length(),
                    lastModifiedEpochMs = file.lastModified(),
                    spec = CleanupItemSpec.JunkFile(
                        fileName = file.name,
                        relPath = rel,
                        kind = kind
                    ),
                    strings = strings,
                    isDirectory = false,
                    checkedByDefault = isRebuildable(storageRoot, file, kind)
                )
            }
        }
        return items.sortedByDescending { it.sizeBytes }
    }

    /**
     * Logs, temporary files and crash dumps are written again when needed. Backups may be the only
     * copy, a fresh file may still be in use, and what lies in Documents was put there by a person.
     */
    private fun isRebuildable(storageRoot: File, file: File, kind: JunkFileKind): Boolean {
        val inDocuments = file.absolutePath.startsWith("${storageRoot.absolutePath}/Documents/", ignoreCase = true)
        return kind != JunkFileKind.BACKUP_REMNANT &&
            !inDocuments &&
            clockMs() - file.lastModified() >= MIN_JUNK_AGE_MS
    }

    /**
     * Bottom-up empty directory pruner.
     * Skips protected system roots (`Android/data`, `Android/obb`, `DCIM/Camera`, `.ClearMyTrash`)
     * and standard top-level Android directories themselves, surfacing the top-most completely
     * empty directory subtrees.
     */
    fun scanEmptyDirectories(storageRoot: File): List<CleanupItem> {
        if (!storageRoot.exists() || !storageRoot.isDirectory) return emptyList()
        val emptyRoots = mutableListOf<Pair<File, Int>>()

        fun evaluateBottomUp(dir: File, depth: Int): Pair<Boolean, Int> {
            if (depth > 6) return false to 0
            if (isProtectedDirectory(storageRoot, dir) || isExcluded(dir.absolutePath)) {
                return false to 0
            }
            val children = dir.listFiles() ?: return false to 0
            var allChildrenEmpty = true
            var nestedCount = 0
            val childEmptyCandidates = mutableListOf<Pair<File, Int>>()

            for (child in children) {
                if (!child.isDirectory) {
                    allChildrenEmpty = false
                } else {
                    val (childEmpty, childNested) = evaluateBottomUp(child, depth + 1)
                    if (childEmpty) {
                        nestedCount += 1 + childNested
                        if (!isStandardTopLevelDirectory(storageRoot, child)) {
                            childEmptyCandidates += child to (1 + childNested)
                        }
                    } else {
                        allChildrenEmpty = false
                    }
                }
            }

            return if (allChildrenEmpty && depth > 0 && !isStandardTopLevelDirectory(storageRoot, dir)) {
                true to nestedCount
            } else {
                emptyRoots += childEmptyCandidates
                false to 0
            }
        }

        evaluateBottomUp(storageRoot, depth = 0)

        return emptyRoots
            .distinctBy { it.first.absolutePath }
            .map { (dir, count) ->
                val rel = ByteFormatter.shortenPath(dir.absolutePath, storageRoot.absolutePath)
                CleanupItem.fromSpec(
                    id = "empty:${dir.absolutePath}",
                    path = dir.absolutePath,
                    category = CleanupCategory.EMPTY_FOLDERS,
                    sizeBytes = 4096L * count.coerceAtLeast(1),
                    lastModifiedEpochMs = dir.lastModified(),
                    spec = CleanupItemSpec.EmptyFolder(
                        dirName = dir.name,
                        relPath = rel,
                        nestedCount = count
                    ),
                    strings = strings,
                    isDirectory = true,
                    checkedByDefault = true
                )
            }
            .sortedBy { it.path }
    }

    private fun walkAccessibleFiles(root: File, maxDepth: Int, onFile: (File) -> Unit) {
        fun visit(dir: File, depth: Int) {
            if (depth > maxDepth) return
            if (isProtectedScanSkip(root, dir) || isExcluded(dir.absolutePath)) return
            val children = dir.listFiles() ?: return
            for (child in children) {
                if (child.name == ".ClearMyTrash") continue
                if (child.isFile) {
                    onFile(child)
                } else if (child.isDirectory) {
                    visit(child, depth + 1)
                }
            }
        }
        visit(root, 0)
    }

    private fun isExcluded(path: String): Boolean = exclusionStore?.isExcluded(path) == true

    private fun isProtectedScanSkip(root: File, dir: File): Boolean {
        val rel = dir.absolutePath.removePrefix(root.absolutePath).trimStart('/').replace('\\', '/')
        return rel == "Android/data" ||
            rel.startsWith("Android/data/") ||
            rel == "Android/obb" ||
            rel.startsWith("Android/obb/") ||
            dir.name == ".ClearMyTrash"
    }

    private fun isProtectedDirectory(root: File, dir: File): Boolean {
        if (isProtectedScanSkip(root, dir)) return true
        val rel = dir.absolutePath.removePrefix(root.absolutePath).trimStart('/').replace('\\', '/')
        return rel == "DCIM/Camera" ||
            rel.startsWith("DCIM/Camera/") ||
            rel == "Android" ||
            rel == "Android/media"
    }

    private fun isStandardTopLevelDirectory(root: File, dir: File): Boolean {
        if (dir.parentFile?.absolutePath != root.absolutePath) return false
        return dir.name in STANDARD_TOP_LEVEL_DIRS
    }

    companion object {
        val APK_EXTENSIONS = setOf("apk", "apks", "xapk")
        val JUNK_EXTENSIONS = setOf("tmp", "temp", "log", "bak", "old")
        val DUMP_EXTENSIONS = setOf("dmp", "hprof")
        const val MIN_JUNK_AGE_MS = 24L * 3_600_000L
        val STANDARD_TOP_LEVEL_DIRS = setOf(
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
            "Ringtones"
        )
    }
}
