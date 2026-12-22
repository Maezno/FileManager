package com.maez.qubitexplorer.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class HomeModelsTest {
    private val zone = ZoneId.of("America/Santiago")

    private fun media(id: Long, date: String, folder: String = "/s/DCIM/Camera") = GalleryMedia(
        id = id,
        file = VfsItem(path = "$folder/$id.jpg", name = "$id.jpg", parentPath = folder, isDirectory = false, sizeBytes = 1),
        takenAt = LocalDateTime.parse(date).atZone(zone).toInstant().toEpochMilli()
    )

    @Test
    fun agrupaPorDiaEnLaZonaHorariaLocal() {
        val list = listOf(media(1, "2026-12-21T23:50:00"), media(2, "2026-12-21T00:10:00"), media(3, "2026-12-20T23:59:00"))
        val sections = list.toSections(byMonth = false, zone = zone)
        assertEquals(listOf(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 20)), sections.map { it.date })
        assertEquals(listOf(1L, 2L), sections.first().media.map { it.id })
    }

    @Test
    fun agrupaPorMes() {
        val list = listOf(media(1, "2026-12-21T10:00:00"), media(2, "2026-12-01T10:00:00"), media(3, "2026-11-30T10:00:00"))
        assertEquals(listOf(2, 1), list.toSections(byMonth = true, zone = zone).map { it.media.size })
    }

    @Test
    fun losAlbumesUsanLoMasNuevoDePortadaYVanPorCantidad() {
        val list = listOf(
            media(1, "2026-12-21T10:00:00", "/s/Pictures/Screenshots"),
            media(2, "2026-12-20T10:00:00"),
            media(3, "2026-12-19T10:00:00")
        )
        val albums = list.toAlbums()
        assertEquals(listOf("Camera", "Screenshots"), albums.map { it.name })
        assertEquals(2L, albums.first().cover.id)
    }

    @Test
    fun formateaDuraciones() {
        assertEquals("0:07", formatDuration(7_400))
        assertEquals("12:05", formatDuration(725_000))
        assertEquals("1:01:01", formatDuration(3_661_000))
    }

    @Test
    fun cadaAccesoDirectoTieneSuClave() {
        assertEquals("LOCAL_ROOT", shortcutKey(null))
        assertEquals("LOCAL_DCIM", shortcutKey("DCIM/Camera"))
        assertEquals("LOCAL_Download", FolderShortcut(ShortcutKind.DOWNLOADS, "Download", 0).key)
    }

    private fun shaped(vararg ratios: Float) =
        ratios.mapIndexed { i, ratio -> media(i.toLong(), "2026-12-21T10:00:00").copy(aspectRatio = ratio) }

    private fun rows(cells: List<JustifiedCell>): List<List<JustifiedCell>> {
        val rows = mutableListOf(mutableListOf<JustifiedCell>())
        cells.forEach { rows.last() += it; if (it.endsRow) rows += mutableListOf<JustifiedCell>() }
        return rows.dropLast(1)
    }

    @Test
    fun laProporcionTieneEnCuentaElGiro() {
        assertEquals(0.75f, displayAspectRatio(4000, 3000, 90), 0.001f)
        assertEquals(1.333f, displayAspectRatio(4000, 3000, 180), 0.001f)
        assertEquals(1f, displayAspectRatio(0, 0, 0), 0.001f)
    }

    @Test
    fun lasFilasLlenanElAnchoYRespetanLaProporcion() {
        val list = shaped(0.75f, 1.33f, 0.75f, 1.78f, 1.78f, 0.45f, 0.56f, 1.33f, 0.75f, 0.75f, 1f, 1.33f)
        val cells = list.toJustifiedCells(targetRatio = 2.4f, slots = 240)
        assertEquals(list, cells.map { it.media })
        rows(cells).dropLast(1).forEach { row ->
            assertEquals(240, row.sumOf { it.span })
            row.forEach { assertEquals(it.media.aspectRatio, it.span / 240f * it.rowRatio, 0.02f) }
        }
    }

    @Test
    fun lasApaisadasVanDeADosYLaUltimaFilaNoSeEstira() {
        val rows = rows(shaped(1.78f, 1.78f, 1.78f, 1.78f, 0.75f).toJustifiedCells(targetRatio = 2.4f, slots = 240))
        assertEquals(listOf(2, 2, 1), rows.map { it.size })
        assertEquals(75, rows.last().single().span)
    }
}
