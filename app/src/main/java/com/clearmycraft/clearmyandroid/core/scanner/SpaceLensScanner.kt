package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.model.SpaceNode
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.File

/**
 * Space Lens hierarchical disk tree builder for Android internal shared storage (`/storage/emulated/0`).
 */
class SpaceLensScanner(
    private val maxDepth: Int = 5,
    private val maxVisibleChildrenPerDir: Int = 24,
    private val strings: AppStrings = AppStrings.DefaultEnglish
) {

    fun scan(
        root: File,
        rootDisplayName: String = strings.get(R.string.lens_root_internal_storage, "lens_root_internal_storage")
    ): SpaceNode {
        if (!root.exists()) {
            return SpaceNode(
                name = rootDisplayName,
                path = root.absolutePath,
                sizeBytes = 0L,
                isDirectory = true,
                itemCount = 0,
                children = emptyList(),
                isStorageRoot = true
            )
        }
        return buildNode(root, depth = 0, overrideName = rootDisplayName, isRoot = true)
    }

    private fun buildNode(
        file: File,
        depth: Int,
        overrideName: String? = null,
        isRoot: Boolean = false
    ): SpaceNode {
        val displayName = overrideName ?: file.name.ifBlank { file.absolutePath }
        if (!file.isDirectory) {
            return SpaceNode(
                name = displayName,
                path = file.absolutePath,
                sizeBytes = file.length(),
                isDirectory = false,
                itemCount = 1,
                children = emptyList(),
                isStorageRoot = isRoot
            )
        }

        val rawChildren = file.listFiles()?.filter { it.name != ".ClearMyTrash" }.orEmpty()
        if (depth >= maxDepth) {
            var leafBytes = 0L
            var leafCount = 0
            file.walkTopDown().forEach { f ->
                if (f.isFile) {
                    leafBytes += f.length()
                    leafCount += 1
                }
            }
            return SpaceNode(
                name = displayName,
                path = file.absolutePath,
                sizeBytes = leafBytes,
                isDirectory = true,
                itemCount = leafCount,
                children = emptyList(),
                isStorageRoot = isRoot
            )
        }

        val builtChildren = rawChildren
            .map { buildNode(it, depth + 1) }
            .filter { it.sizeBytes > 0L || it.isDirectory }
            .sortedByDescending { it.sizeBytes }

        val totalSize = builtChildren.sumOf { it.sizeBytes }
        val totalItems = builtChildren.sumOf { it.itemCount.coerceAtLeast(if (it.isDirectory) 0 else 1) }

        val cappedChildren = if (builtChildren.size <= maxVisibleChildrenPerDir) {
            builtChildren
        } else {
            val head = builtChildren.take(maxVisibleChildrenPerDir - 1)
            val tail = builtChildren.drop(maxVisibleChildrenPerDir - 1)
            val tailBytes = tail.sumOf { it.sizeBytes }
            val tailItems = tail.sumOf { it.itemCount }
            head + SpaceNode(
                name = strings.get(R.string.lens_smaller_items_format, "lens_smaller_items_format", tail.size),
                path = "${file.absolutePath}/__aggregated__",
                sizeBytes = tailBytes,
                isDirectory = false,
                itemCount = tailItems,
                children = emptyList(),
                aggregatedTailCount = tail.size
            )
        }

        return SpaceNode(
            name = displayName,
            path = file.absolutePath,
            sizeBytes = totalSize,
            isDirectory = true,
            itemCount = totalItems,
            children = cappedChildren,
            isStorageRoot = isRoot
        )
    }

    companion object {
        fun findNode(root: SpaceNode, targetPath: String): SpaceNode? {
            if (root.path == targetPath) return root
            for (child in root.children) {
                val found = findNode(child, targetPath)
                if (found != null) return found
            }
            return null
        }

        fun breadcrumbs(root: SpaceNode, targetPath: String): List<SpaceNode> {
            val trail = mutableListOf<SpaceNode>()
            fun dfs(node: SpaceNode): Boolean {
                trail.add(node)
                if (node.path == targetPath) return true
                for (child in node.children) {
                    if (child.isDirectory && dfs(child)) return true
                }
                trail.removeAt(trail.lastIndex)
                return false
            }
            return if (dfs(root)) trail else listOf(root)
        }
    }
}
