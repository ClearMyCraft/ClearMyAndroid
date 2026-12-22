package com.clearmycraft.clearmyandroid.core.safety

import com.clearmycraft.clearmyandroid.core.util.MiniJson
import java.io.File

/**
 * Persistent path and package exclusion store so users can protect specific directories,
 * files, or app packages from Smart Care, CorpseFinder, and Declutter scans.
 */
class ExclusionStore(private val backingFile: File) {

    private val lock = Any()
    private val paths = linkedSetOf<String>()
    private val packages = linkedSetOf<String>()

    init {
        load()
    }

    fun excludedPaths(): Set<String> = synchronized(lock) { paths.toSet() }

    fun excludedPackages(): Set<String> = synchronized(lock) { packages.toSet() }

    fun addPath(path: String) {
        val normalized = normalizePath(path)
        if (normalized.isBlank()) return
        synchronized(lock) {
            if (paths.add(normalized)) {
                persist()
            }
        }
    }

    fun removePath(path: String) {
        val normalized = normalizePath(path)
        synchronized(lock) {
            if (paths.remove(normalized)) {
                persist()
            }
        }
    }

    fun addPackage(packageName: String) {
        val clean = packageName.trim().lowercase()
        if (clean.isBlank()) return
        synchronized(lock) {
            if (packages.add(clean)) {
                persist()
            }
        }
    }

    fun removePackage(packageName: String) {
        val clean = packageName.trim().lowercase()
        synchronized(lock) {
            if (packages.remove(clean)) {
                persist()
            }
        }
    }

    fun clearAll() {
        synchronized(lock) {
            paths.clear()
            packages.clear()
            persist()
        }
    }

    fun isExcluded(path: String, packageName: String? = null): Boolean {
        val normalized = normalizePath(path)
        synchronized(lock) {
            if (!packageName.isNullOrBlank() && packages.contains(packageName.trim().lowercase())) {
                return true
            }
            for (excluded in paths) {
                if (normalized.equals(excluded, ignoreCase = true) ||
                    normalized.startsWith("$excluded/", ignoreCase = true)
                ) {
                    return true
                }
            }
            return false
        }
    }

    /**
     * True when removing [path] would also remove something the person excluded. Use this for items
     * that are offered or removed, and [isExcluded] for folders that are only walked through.
     */
    fun protects(path: String, packageName: String? = null): Boolean {
        if (isExcluded(path, packageName)) return true
        val folder = normalizePath(path) + "/"
        return synchronized(lock) { paths.any { it.startsWith(folder, ignoreCase = true) } }
    }

    private fun load() {
        synchronized(lock) {
            paths.clear()
            packages.clear()
            if (!backingFile.exists()) return
            runCatching {
                val records = MiniJson.decodeObjectList(backingFile.readText(Charsets.UTF_8))
                for (record in records) {
                    when (record["kind"]) {
                        "path" -> record["value"]?.takeIf { it.isNotBlank() }?.let { paths.add(normalizePath(it)) }
                        "package" -> record["value"]?.takeIf { it.isNotBlank() }?.let { packages.add(it.trim().lowercase()) }
                    }
                }
            }
        }
    }

    private fun persist() {
        backingFile.parentFile?.mkdirs()
        val records = buildList {
            for (p in paths) {
                add(mapOf("kind" to "path", "value" to p))
            }
            for (pkg in packages) {
                add(mapOf("kind" to "package", "value" to pkg))
            }
        }
        val tmp = File(backingFile.parentFile, "${backingFile.name}.tmp")
        tmp.writeText(MiniJson.encodeObjectList(records), Charsets.UTF_8)
        if (!tmp.renameTo(backingFile)) {
            backingFile.writeText(MiniJson.encodeObjectList(records), Charsets.UTF_8)
            tmp.delete()
        }
    }

    companion object {
        fun normalizePath(raw: String): String {
            return raw.trim().replace('\\', '/').trimEnd('/').ifEmpty { "/" }
        }
    }
}
