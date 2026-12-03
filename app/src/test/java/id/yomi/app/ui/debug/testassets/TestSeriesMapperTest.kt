package id.yomi.app.ui.debug.testassets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TestSeriesMapperTest {

    private fun series(
        id: String = "s1",
        favorite: Boolean = true,
        watched: Int = 0,
        episodes: Int = 10,
        newEpisodes: Int = 0,
        downloaded: Int = 0,
    ) = TestSeries(
        id = id,
        title = "Judul $id",
        posterId = "p1",
        description = "",
        genres = listOf("Drama"),
        status = "ONGOING",
        languageTag = "ko",
        languageLabel = "Korea",
        episodeCount = episodes,
        isFavorite = favorite,
        watchedEpisodes = watched,
        newEpisodeCount = newEpisodes,
        downloadedEpisodes = downloaded,
    )

    private fun poster(status: AssetStatus = AssetStatus.OK) = TestPoster(
        id = "p1",
        title = "P1",
        assetPath = if (status == AssetStatus.OK) "posters/p1.jpg" else null,
        sizeBytes = 100,
        status = status,
    )

    @Test
    fun watchedPercent_dibulatkanKeBawah() {
        assertEquals(50, TestSeriesMapper.watchedPercent(38, 75))
        assertEquals(35, TestSeriesMapper.watchedPercent(7, 20))
        assertEquals(0, TestSeriesMapper.watchedPercent(0, 10))
        assertEquals(100, TestSeriesMapper.watchedPercent(10, 10))
    }

    @Test
    fun watchedPercent_masukanTidakWajar() {
        assertEquals(0, TestSeriesMapper.watchedPercent(5, 0))
        assertEquals(100, TestSeriesMapper.watchedPercent(50, 10))
        assertEquals(0, TestSeriesMapper.watchedPercent(-3, 10))
    }

    @Test
    fun coverUrl_hanyaBilaPosterOk() {
        assertEquals("file:///android_asset/testassets/posters/p1.jpg", TestSeriesMapper.coverUrl(poster()))
        assertNull(TestSeriesMapper.coverUrl(poster(AssetStatus.FAILED)))
        assertNull(TestSeriesMapper.coverUrl(null))
    }

    @Test
    fun toSummary_idDanLencana() {
        val summary = TestSeriesMapper.toSummary(series(watched = 5, newEpisodes = 2, downloaded = 3), poster())
        assertEquals("demo:s1", summary.id.value)
        assertEquals("demo", summary.sourceId?.value)
        assertTrue(summary.badges.isFavorite)
        assertEquals(2, summary.badges.newEpisodeCount)
        assertEquals(50, summary.badges.watchedPercent)
        assertFalse(summary.badges.isCompleted)
        assertEquals(3, summary.badges.downloadedEpisodeCount)
    }

    @Test
    fun toSummary_angkaBaruHanyaUntukYangDisukai() {
        val summary = TestSeriesMapper.toSummary(series(favorite = false, newEpisodes = 4), poster())
        assertEquals(0, summary.badges.newEpisodeCount)
    }

    @Test
    fun toSummary_selesaiBilaSemuaDitonton() {
        val summary = TestSeriesMapper.toSummary(series(watched = 10, episodes = 10), poster())
        assertTrue(summary.badges.isCompleted)
        assertEquals(100, summary.badges.watchedPercent)
    }

    @Test
    fun toSummaries_jumlahSamaDenganJudul() {
        val index = TestAssetIndex(
            generatedAt = "x",
            posters = listOf(poster()),
            videos = emptyList(),
            series = listOf(series("a"), series("b")),
        )
        assertEquals(listOf("demo:a", "demo:b"), TestSeriesMapper.toSummaries(index).map { it.id.value })
    }
}
