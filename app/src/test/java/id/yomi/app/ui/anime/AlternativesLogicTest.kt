// path: app/src/test/java/id/yomi/app/ui/anime/AlternativesLogicTest.kt
package id.yomi.app.ui.anime

import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesSummary
import id.yomi.app.contract.SourceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlternativesLogicTest {

    private fun summary(
        id: String,
        title: String = "Judul $id",
        source: String? = "src",
        subtitle: String? = null,
        genres: List<String> = emptyList(),
        cover: String? = null,
    ) = SeriesSummary(
        id = SeriesId(id),
        sourceId = source?.let { SourceId(it) },
        title = title,
        coverUrl = cover,
        subtitle = subtitle,
        genres = genres,
    )

    private val names = mapOf(SourceId("src") to "Sumber Demo", SourceId("lain") to "Sumber Lain")
    private val current = SeriesId("sekarang")

    @Test
    fun anime_yang_sedang_dibuka_tidak_jadi_alternatif_dirinya_sendiri() {
        val items = toAlternativeItems(listOf(summary("sekarang"), summary("a")), names, current)
        assertEquals(listOf("a"), items.map { it.id.value })
    }

    @Test
    fun id_yang_sama_hanya_dihitung_sekali() {
        val items = toAlternativeItems(listOf(summary("a"), summary("a"), summary("b")), names, current)
        assertEquals(listOf("a", "b"), items.map { it.id.value })
    }

    @Test
    fun nama_sumber_dicari_dari_id_sumber_dan_kosong_bila_lokal_atau_tak_dikenal() {
        val items = toAlternativeItems(
            listOf(
                summary("a", source = "lain"),
                summary("b", source = null),
                summary("c", source = "tidak-ada"),
            ),
            names,
            current,
        )
        assertEquals("Sumber Lain", items[0].sourceName)
        assertNull(items[1].sourceName)
        assertNull(items[2].sourceName)
    }

    @Test
    fun keterangan_memakai_teks_sumber_lalu_tiga_genre_pertama() {
        val items = toAlternativeItems(
            listOf(
                summary("a", subtitle = "Studio Bagus", genres = listOf("Drama")),
                summary("b", subtitle = "  ", genres = listOf("Drama", "Romantis", "Fantasi", "Kerajaan")),
                summary("c", subtitle = null, genres = emptyList()),
            ),
            names,
            current,
        )
        assertEquals("Studio Bagus", items[0].subtitle)
        assertEquals("Drama, Romantis, Fantasi", items[1].subtitle)
        assertNull(items[2].subtitle)
    }

    @Test
    fun judul_dan_poster_dibawa_apa_adanya_dan_daftar_kosong_tetap_kosong() {
        val items = toAlternativeItems(listOf(summary("a", title = "Perfect Crown", cover = "https://x/c.jpg")), names, current)
        assertEquals("Perfect Crown", items.single().title)
        assertEquals("https://x/c.jpg", items.single().coverUrl)
        assertTrue(toAlternativeItems(emptyList(), names, current).isEmpty())
    }
}
