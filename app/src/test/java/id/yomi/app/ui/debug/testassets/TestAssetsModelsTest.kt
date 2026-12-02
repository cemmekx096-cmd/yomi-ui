package id.yomi.app.ui.debug.testassets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TestAssetsModelsTest {

    private fun video(
        id: String,
        status: AssetStatus = AssetStatus.OK,
        size: Long = 1000,
        path: String? = "videos/$id.mp4",
    ) = TestVideo(
        id = id,
        label = id,
        kind = TestVideoKind.MP4,
        url = "https://example.com/$id.mp4",
        assetPath = path,
        sizeBytes = size,
        status = status,
    )

    private fun poster(id: String, status: AssetStatus = AssetStatus.OK, size: Long = 500) = TestPoster(
        id = id,
        title = id,
        assetPath = if (status == AssetStatus.OK) "posters/$id.jpg" else null,
        sizeBytes = size,
        status = status,
    )

    private fun series(id: String, posterId: String, episodes: Int) = TestSeries(
        id = id,
        title = id,
        posterId = posterId,
        description = "",
        genres = emptyList(),
        status = "ONGOING",
        languageTag = null,
        languageLabel = null,
        episodeCount = episodes,
        isFavorite = false,
        watchedEpisodes = 0,
        newEpisodeCount = 0,
        downloadedEpisodes = 0,
    )

    private fun index(
        posters: List<TestPoster> = emptyList(),
        videos: List<TestVideo> = emptyList(),
        series: List<TestSeries> = emptyList(),
    ) = TestAssetIndex("2026-12-02T10:30Z", posters, videos, series)

    @Test
    fun episodeVideoIndex_episodeSatuSampaiTujuhMemetakanVideoSatuSampaiTujuh() {
        for (episode in 1..7) {
            assertEquals(episode - 1, episodeVideoIndex(episode, 7))
        }
    }

    @Test
    fun episodeVideoIndex_berulangSetelahVideoHabis() {
        assertEquals(0, episodeVideoIndex(8, 7))
        assertEquals(6, episodeVideoIndex(14, 7))
        assertEquals(2, episodeVideoIndex(24, 7))
    }

    @Test
    fun episodeVideoIndex_masukanTidakValidMengembalikanMinusSatu() {
        assertEquals(-1, episodeVideoIndex(0, 7))
        assertEquals(-1, episodeVideoIndex(-3, 7))
        assertEquals(-1, episodeVideoIndex(3, 0))
    }

    @Test
    fun videoForEpisode_memilihVideoSesuaiUrutan() {
        val data = index(videos = listOf(video("a"), video("b"), video("c")))
        assertEquals("a", data.videoForEpisode(1)?.id)
        assertEquals("c", data.videoForEpisode(3)?.id)
        assertEquals("a", data.videoForEpisode(4)?.id)
    }

    @Test
    fun videoForEpisode_nullBilaTidakAdaVideo() {
        assertNull(index().videoForEpisode(1))
    }

    @Test
    fun bundledBytes_hanyaMenghitungYangIkutDiApk() {
        val data = index(
            posters = listOf(poster("p1", size = 500), poster("p2", AssetStatus.FAILED, size = 999)),
            videos = listOf(
                video("v1", size = 1000),
                video("v2", AssetStatus.STREAM_ONLY, size = 0, path = null),
                video("v3", AssetStatus.FAILED, size = 777, path = null),
            ),
        )
        assertEquals(1500L, data.bundledBytes)
    }

    @Test
    fun hitungan_posterDanVideo() {
        val data = index(
            posters = listOf(poster("p1"), poster("p2", AssetStatus.FAILED)),
            videos = listOf(
                video("v1"),
                video("v2", AssetStatus.STREAM_ONLY, path = null),
                video("v3", AssetStatus.FAILED, path = null),
            ),
        )
        assertEquals(1, data.postersOk)
        assertEquals(1, data.videosBundled)
        assertEquals(1, data.videosStream)
        assertEquals(1, data.videosFailed)
    }

    @Test
    fun totalEpisodes_menjumlahSemuaJudul() {
        val data = index(series = listOf(series("s1", "p1", 12), series("s2", "p2", 7)))
        assertEquals(19, data.totalEpisodes)
    }

    @Test
    fun posterOf_mencocokkanPosterId() {
        val data = index(posters = listOf(poster("p1"), poster("p2")), series = listOf(series("s1", "p2", 3)))
        assertNotNull(data.posterOf(data.series.first()))
        assertEquals("p2", data.posterOf(data.series.first())?.id)
        assertNull(data.posterOf(series("x", "tidak-ada", 1)))
    }

    @Test
    fun isBundled_butuhStatusOkDanPath() {
        assertTrue(video("a").isBundled)
        assertFalse(video("a", AssetStatus.STREAM_ONLY, path = null).isBundled)
        assertFalse(video("a", AssetStatus.OK, path = null).isBundled)
    }

    @Test
    fun formatBytes_satuanDanPembulatan() {
        assertEquals("0 B", formatBytes(0))
        assertEquals("512 B", formatBytes(512))
        assertEquals("1.5 KB", formatBytes(1536))
        assertEquals("1.0 MB", formatBytes(1_048_576))
        assertEquals("30.0 MB", formatBytes(30L * 1_048_576))
        assertEquals("0 B", formatBytes(-5))
    }

    @Test
    fun assetStatus_fromIndex() {
        assertEquals(AssetStatus.OK, AssetStatus.fromIndex("ok"))
        assertEquals(AssetStatus.STREAM_ONLY, AssetStatus.fromIndex("stream"))
        assertEquals(AssetStatus.FAILED, AssetStatus.fromIndex("gagal"))
        assertEquals(AssetStatus.FAILED, AssetStatus.fromIndex(null))
    }
}
