package com.maez.qubitexplorer.wear

import com.maez.qubitexplorer.wearlink.WearProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.util.Locale

class FilesTest {

    @Test fun formatSize() {
        assertEquals("512 B", formatSize(512, Locale.US))
        assertEquals("1 KB", formatSize(1024, Locale.US))
        assertEquals("1.5 MB", formatSize(1536L * 1024, Locale.US))
        assertEquals("1,5 MB", formatSize(1536L * 1024, Locale.forLanguageTag("es-AR")))
    }

    @Test fun frameRoundTrip() {
        val out = ByteArrayOutputStream()
        WearProtocol.writeFrame(out, """{"op":"list","path":"/sdcard/Música"}""")
        WearProtocol.writeFrame(out, "segunda")
        val input = ByteArrayInputStream(out.toByteArray())
        assertEquals("""{"op":"list","path":"/sdcard/Música"}""", WearProtocol.readFrame(input))
        assertEquals("segunda", WearProtocol.readFrame(input))
    }

    @Test fun copyExactCountLeavesRest() {
        val data = ByteArray(200_000) { it.toByte() }
        val input = ByteArrayInputStream(data + byteArrayOf(9, 9))
        val out = ByteArrayOutputStream()
        var progress = 0L
        assertEquals(200_000L, WearProtocol.copy(input, out, 200_000, onProgress = { progress += it }))
        assertArrayEquals(data, out.toByteArray())
        assertEquals(200_000L, progress)
        assertEquals(2, input.available())
    }

    @Test(expected = EOFException::class)
    fun copyFailsOnShortStream() {
        WearProtocol.copy(ByteArrayInputStream(ByteArray(10)), ByteArrayOutputStream(), 20)
    }

    @Test fun join() {
        assertEquals("/a", WearProtocol.join("/", "a"))
        assertEquals("/storage/emulated/0/a", WearProtocol.join("/storage/emulated/0/", "a"))
    }
}
