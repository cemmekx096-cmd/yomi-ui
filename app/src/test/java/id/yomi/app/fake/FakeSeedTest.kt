package id.yomi.app.fake

import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesOrigin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeSeedTest {

    @Test
    fun idEpisode_bolakBalik() {
        val id = FakeSeed.episodeId(SeriesId("demo:sampel-satu"), 3)
        assertEquals("demo:sampel-satu#3", id.value)
        assertEquals(3, FakeSeed.episodeNumber(id))
        assertEquals(SeriesId("demo:sampel-satu"), FakeSeed.seriesIdOf(id))
        assertNull(FakeSeed.episodeNumber(EpisodeId("tanpa-nomor")))
    }

    @Test
    fun benihBawaan_tigaJudulSumberDanDuaLokal() {
        val seed = FakeTestHelpers.fallbackSeed()
        assertEquals(3, seed.sourceEntries.size)
        assertEquals(2, seed.localEntries.size)
        assertTrue(seed.localEntries.all { it.origin == SeriesOrigin.LOCAL && it.id.value.startsWith("local:") })
        assertNotNull(seed.entry(SeriesId("demo:sampel-satu")))
    }

    @Test
    fun episode_statusTonton() {
        val entry = FakeTestHelpers.fallbackSeed().entry(SeriesId("demo:sampel-satu"))!!
        assertEquals(12, entry.episodes.size)
        assertEquals(5, entry.episodes.count { it.isWatched })
        assertEquals(540_000L, entry.episodes[5].watchedPositionMs)
        assertTrue(entry.episodes[2].isBookmarked)
    }

    @Test
    fun episode_statusUnduh() {
        val episodes = FakeTestHelpers.fallbackSeed().entry(SeriesId("demo:sampel-satu"))!!.episodes
        assertEquals(EpisodeDownloadState.COMPLETED, episodes[2].downloadState)
        assertNotNull(episodes[2].localUri)
        assertEquals(EpisodeDownloadState.DOWNLOADING, episodes[3].downloadState)
        assertEquals(42, episodes[3].downloadPercent)
        assertEquals(EpisodeDownloadState.QUEUED, episodes[4].downloadState)
        assertEquals(EpisodeDownloadState.NONE, episodes[5].downloadState)
    }

    @Test
    fun animeLokal_semuaTerputarDariBerkasLokal() {
        for (entry in FakeTestHelpers.fallbackSeed().localEntries) {
            assertTrue(entry.episodes.all { it.downloadState == EpisodeDownloadState.COMPLETED })
            assertTrue(entry.episodes.all { it.localUri?.startsWith("content://") == true })
        }
    }

    @Test
    fun videoFor_tanpaVideoNull() {
        val seed = FakeTestHelpers.fallbackSeed()
        assertNull(seed.videoFor(FakeSeed.episodeId(SeriesId("demo:sampel-satu"), 1)))
    }

    @Test
    fun videoFor_episodeMemakaiVideoBerurutan() {
        val seed = FakeSeed.fromIndex(FakeTestHelpers.sixSeriesIndex(), FakeTestHelpers.NOW)
        val series = SeriesId("demo:s1")
        assertEquals("https://example.com/a.m3u8", seed.videoFor(FakeSeed.episodeId(series, 1))?.url)
        assertEquals("https://example.com/b.mp4", seed.videoFor(FakeSeed.episodeId(series, 2))?.url)
        assertEquals("https://example.com/a.m3u8", seed.videoFor(FakeSeed.episodeId(series, 3))?.url)
        assertEquals(true, seed.videoFor(FakeSeed.episodeId(series, 1))?.isHls)
    }
}
