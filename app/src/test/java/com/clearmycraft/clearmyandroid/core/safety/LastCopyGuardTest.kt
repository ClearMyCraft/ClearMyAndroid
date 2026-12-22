package com.clearmycraft.clearmyandroid.core.safety

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import org.junit.Assert.assertEquals
import org.junit.Test

class LastCopyGuardTest {

    private val original = item("original", "/s/DCIM/clip.mp4", CleanupCategory.EXACT_DUPLICATES, group = "g")
    private val copy = item("copy", "/s/Download/clip.mp4", CleanupCategory.EXACT_DUPLICATES, group = "g", checked = true)
    private val sameVideo = item("video", "/s/DCIM/clip.mp4", CleanupCategory.LARGE_VIDEOS)
    private val folder = item("folder", "/s/DCIM", CleanupCategory.APP_CORPSES)
    private val all = listOf(original, copy, sameVideo, folder)

    @Test
    fun `preselected copies go and the original stays`() {
        assertEquals(listOf(copy), LastCopyGuard.keepLastCopies(listOf(copy), all))
    }

    @Test
    fun `the original stays when it is only reached through another list`() {
        assertEquals(listOf(copy), LastCopyGuard.keepLastCopies(listOf(copy, sameVideo), all))
        assertEquals(listOf(copy), LastCopyGuard.keepLastCopies(listOf(copy, folder), all))
    }

    @Test
    fun `a large video may go while a copy stays`() {
        assertEquals(listOf(sameVideo), LastCopyGuard.keepLastCopies(listOf(sameVideo), all))
    }

    @Test
    fun `ticking the original and every copy is respected`() {
        assertEquals(listOf(original, copy), LastCopyGuard.keepLastCopies(listOf(original, copy), all))
    }

    private fun item(
        id: String,
        path: String,
        category: CleanupCategory,
        group: String? = null,
        checked: Boolean = false
    ) = CleanupItem(
        id = id,
        path = path,
        title = id,
        subtitle = "",
        category = category,
        sizeBytes = 1L,
        lastModifiedEpochMs = 0L,
        checkedByDefault = checked,
        duplicateGroupId = group
    )
}
