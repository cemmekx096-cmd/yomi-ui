package id.yomi.app.fake

import id.yomi.app.contract.AspectMode
import id.yomi.app.contract.BrowseQuery
import id.yomi.app.contract.ExternalTrackSource
import id.yomi.app.contract.FilterOption
import id.yomi.app.contract.PlaybackRequest
import id.yomi.app.contract.PlayerPhase
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SourceId
import id.yomi.app.contract.StreamKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class FakeSourceAndServicesTest {
    private val demo = SourceId(FakeSeed.DEMO_SOURCE)

    private fun newSource(): FakeSourceRepository {
        val seed = FakeSeed.fromIndex(FakeTestHelpers.sixSeriesIndex(), FakeTestHelpers.NOW)
        val library = FakeLibraryRepository(seed, FakeSettingsRepository(), { FakeTestHelpers.NOW }, 0L)
        return FakeSourceRepository(seed, library, latencyMs = 0L)
    }

    @Test
    fun browse_halamanDanHasMore() = runBlocking {
        val source = newSource()
        val first = source.browse(demo, BrowseQuery(), 1)
        assertEquals(4, first.items.size)
        assertTrue(first.hasMore)
        assertEquals(1, first.page)
        val second = source.browse(demo, BrowseQuery(), 2)
        assertEquals(2, second.items.size)
        assertFalse(second.hasMore)
        assertEquals(2, second.page)
    }

    @Test
    fun browse_filterTeksGenreDanUrutan() = runBlocking {
        val source = newSource()
        assertEquals(listOf("Judul 5"), source.browse(demo, BrowseQuery(text = "Judul 5"), 1).items.map { it.title })
        assertEquals(3, source.browse(demo, BrowseQuery(includeGenreIds = setOf("Aksi")), 1).items.size)
        assertEquals(3, source.browse(demo, BrowseQuery(excludeGenreIds = setOf("Drama")), 1).items.size)
        assertEquals("Judul 1", source.browse(demo, BrowseQuery(sortId = FakeSourceRepository.SORT_TITLE), 1).items.first().title)
    }

    @Test
    fun capabilities_genreUnikDanTerurut() = runBlocking {
        val capabilities = newSource().capabilities(demo)
        assertEquals(listOf(FilterOption("Aksi", "Aksi"), FilterOption("Drama", "Drama")), capabilities.genres)
        assertTrue(capabilities.supportsExcludeGenres)
        assertTrue(capabilities.settings.cookies)
    }

    @Test
    fun resolveMedia_hlsAdaptifDanMp4Biasa() = runBlocking {
        val source = newSource()
        val hls = source.resolveMedia(FakeSeed.episodeId(SeriesId("demo:s1"), 1))
        assertTrue(hls.isAdaptive)
        assertEquals(StreamKind.HLS, hls.variants.single().kind)
        val mp4 = source.resolveMedia(FakeSeed.episodeId(SeriesId("demo:s1"), 2))
        assertFalse(mp4.isAdaptive)
        assertEquals(StreamKind.PROGRESSIVE, mp4.variants.single().kind)
    }

    @Test
    fun seriesInfoDanEpisodeSumber() = runBlocking {
        val source = newSource()
        assertEquals(6, source.seriesInfo(SeriesId("demo:s1")).totalEpisodes)
        assertEquals(6, source.remoteEpisodes(SeriesId("demo:s1")).size)
        try {
            source.seriesInfo(SeriesId("demo:tidak-ada"))
            fail("seharusnya melempar NoSuchElementException")
        } catch (expected: NoSuchElementException) {
            assertTrue(expected.message.orEmpty().contains("tidak-ada"))
        }
    }

    @Test
    fun alternatif_tidakMemuatJudulSendiri() = runBlocking {
        val alternatives = newSource().alternatives(SeriesId("demo:s1"))
        assertTrue(alternatives.none { it.id.value == "demo:s1" })
        assertTrue(alternatives.isNotEmpty())
    }

    @Test
    fun services_semuaInterfaceTersedia() = runBlocking {
        val services = FakeServices(FakeTestHelpers.fallbackSeed())
        assertEquals(1, services.sources.sources().size)
        assertEquals(2, services.library.favorites().first().size)
        assertEquals(2, services.library.localSeries().first().size)
        val stats = services.stats.stats().first()
        assertEquals(2, stats.librarySize)
        assertEquals(2, stats.localSeries)
        assertEquals(2, stats.completedDownloads)
        assertEquals(1, stats.failedDownloads)
        assertNotNull(services.backup.lastAutoBackup())
        assertTrue(services.settings.settings.value.display.relativeTimestamps)
    }

    @Test
    fun player_memuatDanMengubahKeadaan() = runBlocking {
        val player = FakeServices(FakeTestHelpers.fallbackSeed()).createPlayer()
        player.load(PlaybackRequest(FakeSeed.episodeId(SeriesId("demo:sampel-satu"), 3), startPositionMs = 1_000L))
        assertEquals(PlayerPhase.READY, player.state.value.phase)
        assertEquals(1_000L, player.state.value.positionMs)
        assertEquals("Episode 3", player.state.value.episodeLabel)
        assertTrue(player.state.value.hasPrevious)

        player.seekTo(Long.MAX_VALUE)
        assertEquals(player.state.value.durationMs, player.state.value.positionMs)
        player.seekTo(-5L)
        assertEquals(0L, player.state.value.positionMs)

        player.play()
        assertTrue(player.state.value.isPlaying)
        player.pause()
        assertFalse(player.state.value.isPlaying)
        player.setAspect(AspectMode.CROP)
        assertEquals(AspectMode.CROP, player.state.value.aspect)
        player.selectAudio("id")
        assertEquals("id", player.state.value.tracks.selectedAudioId)
    }

    @Test
    fun player_subtitleEksternalDitambahDanDihapus() = runBlocking {
        val player = FakeServices(FakeTestHelpers.fallbackSeed()).createPlayer()
        player.load(PlaybackRequest(FakeSeed.episodeId(SeriesId("demo:sampel-satu"), 1)))
        val option = player.addExternalSubtitle(ExternalTrackSource.Link("https://contoh.id/sub.srt")).getOrThrow()
        assertTrue(option.isExternal)
        assertTrue(option.id.startsWith("ext-sub-"))
        assertEquals(2, player.state.value.tracks.subtitles.size)
        assertEquals(option.id, player.state.value.tracks.selectedSubtitleId)
        player.removeExternalTrack(option.id)
        assertEquals(1, player.state.value.tracks.subtitles.size)
        assertEquals(null, player.state.value.tracks.selectedSubtitleId)
    }
}
