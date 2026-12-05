package com.maez.qubitexplorer.wear

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FilesTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun formatSize() {
        assertEquals("512 B", formatSize(512))
        assertEquals("1 KB", formatSize(1024))
        assertEquals("1.5 MB", formatSize(1536L * 1024))
    }

    @Test fun foldersFirstAndHiddenSkipped() {
        tmp.newFile("b.txt"); tmp.newFile("a.txt"); tmp.newFile(".hidden"); tmp.newFolder("zdir")
        val names = listDir(tmp.root, SortBy.NAME)!!.map { it.name }
        assertEquals(listOf("zdir", "a.txt", "b.txt"), names)
    }

    @Test fun unreadableReturnsNull() {
        assertNull(listDir(tmp.root.resolve("nope"), SortBy.NAME))
    }

    @Test fun textPreviewTruncates() {
        val f = tmp.newFile("big.txt").apply { writeText("x".repeat(100)) }
        val (text, cut) = readTextPreview(f, 10)
        assertEquals(10, text.length); assertTrue(cut)
        assertTrue(!readTextPreview(f, 200).second)
    }
}
