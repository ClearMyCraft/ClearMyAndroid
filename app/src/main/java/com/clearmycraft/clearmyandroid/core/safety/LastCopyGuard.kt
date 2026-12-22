package com.clearmycraft.clearmyandroid.core.safety

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem

/**
 * Keeps one copy of every duplicate.
 *
 * The same file can be listed twice, for example as the kept original of a duplicate and as a large
 * video. Ticking the video while its copies are preselected would remove all of them.
 */
object LastCopyGuard {

    /** [selected] without the items that would take the last copy of a file in [all] with them. */
    fun keepLastCopies(selected: List<CleanupItem>, all: List<CleanupItem>): List<CleanupItem> {
        val selectedIds = selected.mapTo(hashSetOf()) { it.id }
        val kept = all
            .filter { it.category == CleanupCategory.EXACT_DUPLICATES && it.duplicateGroupId != null }
            .groupBy { it.duplicateGroupId }
            .values
            .filter { copies -> copies.size > 1 && copies.all { copy -> selected.any { it.takesAlong(copy) } } }
            .mapNotNull { copies -> copies.firstOrNull { !it.checkedByDefault } }
            // Ticking the kept original itself is a clear choice.
            .filter { it.id !in selectedIds }
        return selected.filterNot { item -> kept.any { item.takesAlong(it) } }
    }

    private fun CleanupItem.takesAlong(other: CleanupItem): Boolean =
        other.path == path || other.path.startsWith("$path/")
}
