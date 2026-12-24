// path: app/src/test/java/id/yomi/app/ui/history/HistoryLogicTest.kt
package id.yomi.app.ui.history

import id.yomi.app.contract.DatedGroup
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesSummary
import id.yomi.app.contract.SourceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryLogicTest {

    private fun series(id: String, title: String = "Judul $id") =
        SeriesSummary(id = SeriesId(id), sourceId = SourceId("src"), title = title, coverUrl = null)

    private fun ids(vararg values: String) = values.map { SeriesId(it) }.toSet()

    private val groups = listOf(
        DatedGroup(dayStartMillis = 2_000L, items = listOf(series("a"), series("b"))),
        DatedGroup(dayStartMillis = 1_000L, items = listOf(series("b"), series("c"))),
    )

    @Test
    fun historyContinueTarget_judul_terbaru() {
        assertEquals(SeriesId("a"), historyContinueTarget(groups))
    }

    @Test
    fun historyContinueTarget_melewati_kelompok_kosong_dan_null_bila_kosong() {
        val withEmptyFirst = listOf(DatedGroup<SeriesSummary>(3_000L, emptyList())) + groups
        assertEquals(SeriesId("a"), historyContinueTarget(withEmptyFirst))
        assertNull(historyContinueTarget(emptyList()))
        assertNull(historyContinueTarget(listOf(DatedGroup<SeriesSummary>(1L, emptyList()))))
    }

    @Test
    fun allHistoryIds_tanpa_duplikat_dan_urut_tampil() {
        assertEquals(listOf("a", "b", "c"), allHistoryIds(groups).map { it.value })
    }

    @Test
    fun toggleHistorySelection_tambah_dan_buang() {
        val once = toggleHistorySelection(emptySet(), SeriesId("a"))
        assertEquals(ids("a"), once)
        assertTrue(toggleHistorySelection(once, SeriesId("a")).isEmpty())
    }

    @Test
    fun invertedHistorySelection_membalik_dari_seluruh_judul() {
        assertEquals(ids("b", "c"), invertedHistorySelection(groups, ids("a")))
        assertTrue(invertedHistorySelection(groups, ids("a", "b", "c")).isEmpty())
    }

    @Test
    fun visibleHistorySelection_membuang_judul_yang_sudah_hilang() {
        assertEquals(ids("a"), visibleHistorySelection(ids("a", "sudah-dihapus"), groups))
        assertTrue(visibleHistorySelection(emptySet(), groups).isEmpty())
    }

    @Test
    fun historyShareText_satu_judul_per_baris_tanpa_ganda() {
        val text = historyShareText(groups, ids("b", "c"))
        assertEquals("Judul b\nJudul c", text)
    }

    @Test
    fun historyShareText_kosong_bila_tidak_ada_pilihan() {
        assertEquals("", historyShareText(groups, emptySet()))
    }
}
