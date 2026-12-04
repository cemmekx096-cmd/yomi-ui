package id.yomi.app.fake

import id.yomi.app.contract.EpisodeListOptions
import id.yomi.app.contract.ResumeLabel
import id.yomi.app.contract.SeriesId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeLibraryRepositoryTest {
    private val satu = SeriesId("demo:sampel-satu")
    private val dua = SeriesId("demo:sampel-dua")
    private val tiga = SeriesId("demo:sampel-tiga")

    private fun newLibrary(settings: FakeSettingsRepository = FakeSettingsRepository()) = FakeLibraryRepository(
        seed = FakeTestHelpers.fallbackSeed(),
        settings = settings,
        clock = { FakeTestHelpers.NOW },
        latencyMs = 0L,
    )

    private fun titles(list: List<id.yomi.app.contract.SeriesSummary>) = list.map { it.title }.toSet()

    @Test
    fun home_disukaiTerunduhDanLokal() = runBlocking {
        val library = newLibrary()
        assertEquals(setOf("Judul Sampel Satu", "Judul Sampel Tiga"), titles(library.favorites().first()))
        assertEquals(setOf("Judul Sampel Satu", "Judul Sampel Dua"), titles(library.downloadedSeries().first()))
        assertEquals(setOf("Video Pribadi", "Rekaman Kuliah"), titles(library.localSeries().first()))
    }

    @Test
    fun home_pencarianTeks() = runBlocking {
        val library = newLibrary()
        val result = library.favorites(id.yomi.app.contract.LibraryQuery(text = "tiga")).first()
        assertEquals(setOf("Judul Sampel Tiga"), titles(result))
    }

    @Test
    fun lencana_dihitungDariKeadaanEpisode() = runBlocking {
        val library = newLibrary()
        val summary = library.favorites().first().first { it.id == satu }
        assertTrue(summary.badges.isFavorite)
        assertEquals(2, summary.badges.newEpisodeCount)
        assertEquals(41, summary.badges.watchedPercent)
        assertEquals(3, summary.badges.downloadedEpisodeCount)
        val selesai = library.favorites().first().first { it.id == tiga }
        assertTrue(selesai.badges.isCompleted)
    }

    @Test
    fun diperbarui_hanyaYangDisukaiDanAdaEpisodeBaru() = runBlocking {
        val items = newLibrary().updates().first().flatMap { it.items }
        assertEquals(listOf("Judul Sampel Satu"), items.map { it.title })
    }

    @Test
    fun setFavorite_mengubahDaftarDisukai() = runBlocking {
        val library = newLibrary()
        library.setFavorite(dua, true)
        assertTrue("Judul Sampel Dua" in titles(library.favorites().first()))
        library.setFavorite(dua, false)
        assertFalse("Judul Sampel Dua" in titles(library.favorites().first()))
    }

    @Test
    fun markWatched_menandaiEpisode() = runBlocking {
        val library = newLibrary()
        val episode = FakeSeed.episodeId(dua, 1)
        library.markWatched(setOf(episode), true)
        assertTrue(library.observeEpisodes(dua).first().first { it.id == episode }.isWatched)
        library.markWatched(setOf(episode), false)
        assertFalse(library.observeEpisodes(dua).first().first { it.id == episode }.isWatched)
    }

    @Test
    fun modePenyamaran_tidakMenandaiDitonton() = runBlocking {
        val settings = FakeSettingsRepository()
        settings.update { it.copy(incognito = true) }
        val library = newLibrary(settings)
        val episode = FakeSeed.episodeId(dua, 1)
        library.markWatched(setOf(episode), true)
        library.markPreviousWatched(FakeSeed.episodeId(dua, 4))
        val episodes = library.observeEpisodes(dua).first()
        assertFalse(episodes.first { it.id == episode }.isWatched)
        assertEquals(0, episodes.count { it.isWatched })
    }

    @Test
    fun markPreviousDanFollowing() = runBlocking {
        val library = newLibrary()
        library.markPreviousWatched(FakeSeed.episodeId(dua, 3))
        assertEquals(listOf(true, true, false), library.observeEpisodes(dua).first().take(3).map { it.isWatched })
        library.markFollowingWatched(FakeSeed.episodeId(dua, 5))
        assertEquals(listOf(false, true, true), library.observeEpisodes(dua).first().drop(4).map { it.isWatched })
    }

    @Test
    fun savePosition_melewatiAmbangMenandaiDitonton() = runBlocking {
        val library = newLibrary()
        val duration = 24L * 60 * 1000
        val a = FakeSeed.episodeId(dua, 1)
        val b = FakeSeed.episodeId(dua, 2)
        library.savePosition(a, positionMs = 20L * 60 * 1000, durationMs = duration)
        library.savePosition(b, positionMs = 5L * 60 * 1000, durationMs = duration)
        val episodes = library.observeEpisodes(dua).first()
        assertTrue(episodes.first { it.id == a }.isWatched)
        assertFalse(episodes.first { it.id == b }.isWatched)
        assertEquals(5L * 60 * 1000, episodes.first { it.id == b }.watchedPositionMs)
    }

    @Test
    fun savePosition_modePenyamaranTidakMenyimpan() = runBlocking {
        val settings = FakeSettingsRepository()
        settings.update { it.copy(incognito = true) }
        val library = newLibrary(settings)
        val episode = FakeSeed.episodeId(dua, 2)
        library.savePosition(episode, positionMs = 5L * 60 * 1000, durationMs = 24L * 60 * 1000)
        assertEquals(0L, library.observeEpisodes(dua).first().first { it.id == episode }.watchedPositionMs)
    }

    @Test
    fun riwayat_modePenyamaranTidakMencatat() = runBlocking {
        val settings = FakeSettingsRepository()
        val library = newLibrary(settings)
        assertFalse("Judul Sampel Dua" in titles(library.history().first().flatMap { it.items }))
        settings.update { it.copy(incognito = true) }
        library.markWatched(setOf(FakeSeed.episodeId(dua, 1)), true)
        assertFalse("Judul Sampel Dua" in titles(library.history().first().flatMap { it.items }))
        settings.update { it.copy(incognito = false) }
        library.markWatched(setOf(FakeSeed.episodeId(dua, 1)), true)
        assertTrue("Judul Sampel Dua" in titles(library.history().first().flatMap { it.items }))
    }

    @Test
    fun riwayat_hapusSatuDanSemua() = runBlocking {
        val library = newLibrary()
        library.removeFromHistory(setOf(satu))
        assertFalse("Judul Sampel Satu" in titles(library.history().first().flatMap { it.items }))
        library.clearHistory()
        assertTrue(library.history().first().isEmpty())
    }

    @Test
    fun resumeTarget_sesuaiKeadaan() = runBlocking {
        val library = newLibrary()
        val lanjut = library.resumeTarget(satu)
        assertEquals(ResumeLabel.CONTINUE, lanjut.label)
        assertEquals(FakeSeed.episodeId(satu, 6), lanjut.episodeId)
        assertEquals(540_000L, lanjut.positionMs)
        assertEquals(ResumeLabel.START, library.resumeTarget(dua).label)
        assertEquals(ResumeLabel.REWATCH, library.resumeTarget(tiga).label)
    }

    @Test
    fun observeEpisodes_filterBelumDitonton() = runBlocking {
        val library = newLibrary()
        val result = library.observeEpisodes(satu, EpisodeListOptions(filterUnwatched = true)).first()
        assertEquals(7, result.size)
        assertTrue(result.none { it.isWatched })
    }

    @Test
    fun observeSeries_idTidakAdaNull() = runBlocking {
        val library = newLibrary()
        assertEquals(null, library.observeSeries(SeriesId("demo:tidak-ada")).first())
        assertEquals(12, library.observeSeries(satu).first()?.totalEpisodes)
    }
}
