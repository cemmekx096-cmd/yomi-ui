package id.yomi.app.fake

import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.EpisodeListOptions
import id.yomi.app.contract.EpisodeSort
import id.yomi.app.contract.LibraryQuery
import id.yomi.app.contract.PosterBadges
import id.yomi.app.contract.ResumeLabel
import id.yomi.app.fake.FakeTestHelpers.episode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeLogicTest {
    private val hour = 3_600_000L
    private val day = 24 * hour

    @Test
    fun dayStart_zonaUtc() {
        assertEquals(2 * day, FakeLogic.dayStart(2 * day + 5 * hour, 0L))
    }

    @Test
    fun dayStart_zonaPlusTujuhJam() {
        // 20:00 UTC = 03:00 hari berikutnya di UTC+7, jadi awal hari lokalnya 17:00 UTC hari yang sama.
        assertEquals(2 * day + 17 * hour, FakeLogic.dayStart(2 * day + 20 * hour, 7 * hour))
    }

    @Test
    fun groupByDay_terbaruDiAtas() {
        val items = listOf(
            (1 * day + 2 * hour) to "lama",
            (3 * day + 1 * hour) to "baruA",
            (3 * day + 9 * hour) to "baruB",
        )
        val groups = FakeLogic.groupByDay(items, 0L)
        assertEquals(listOf(3 * day, 1 * day), groups.map { it.dayStartMillis })
        assertEquals(listOf("baruB", "baruA"), groups[0].items)
        assertEquals(listOf("lama"), groups[1].items)
    }

    @Test
    fun groupByDay_kosong() {
        assertTrue(FakeLogic.groupByDay(emptyList<Pair<Long, String>>(), 0L).isEmpty())
    }

    @Test
    fun applyEpisodeOptions_filter() {
        val list = listOf(
            episode(1, watched = true, state = EpisodeDownloadState.COMPLETED),
            episode(2, bookmarked = true),
            episode(3),
        )
        assertEquals(listOf(1), FakeLogic.applyEpisodeOptions(list, EpisodeListOptions(filterDownloaded = true)).map { it.number.toInt() })
        assertEquals(listOf(2, 3), FakeLogic.applyEpisodeOptions(list, EpisodeListOptions(filterUnwatched = true)).map { it.number.toInt() })
        assertEquals(listOf(2), FakeLogic.applyEpisodeOptions(list, EpisodeListOptions(filterBookmarked = true)).map { it.number.toInt() })
    }

    @Test
    fun applyEpisodeOptions_urutanDanArah() {
        val list = listOf(episode(2, title = "B"), episode(3, title = "A"), episode(1, title = "C"))
        val byNumber = FakeLogic.applyEpisodeOptions(list, EpisodeListOptions(sortBy = EpisodeSort.NUMBER))
        assertEquals(listOf(1, 2, 3), byNumber.map { it.number.toInt() })
        val descending = FakeLogic.applyEpisodeOptions(list, EpisodeListOptions(sortBy = EpisodeSort.NUMBER, descending = true))
        assertEquals(listOf(3, 2, 1), descending.map { it.number.toInt() })
        val alphabetical = FakeLogic.applyEpisodeOptions(list, EpisodeListOptions(sortBy = EpisodeSort.ALPHABETICAL))
        assertEquals(listOf("A", "B", "C"), alphabetical.map { it.title })
        val source = FakeLogic.applyEpisodeOptions(list, EpisodeListOptions(sortBy = EpisodeSort.SOURCE))
        assertEquals(listOf(2, 3, 1), source.map { it.number.toInt() })
    }

    @Test
    fun resumeTarget_tanpaEpisode() {
        val target = FakeLogic.resumeTarget(emptyList())
        assertNull(target.episodeId)
        assertEquals(ResumeLabel.START, target.label)
    }

    @Test
    fun resumeTarget_belumAdaProgres() {
        val target = FakeLogic.resumeTarget(listOf(episode(2), episode(1)))
        assertEquals(ResumeLabel.START, target.label)
        assertEquals(1, FakeSeed.episodeNumber(target.episodeId!!))
        assertEquals(0L, target.positionMs)
    }

    @Test
    fun resumeTarget_lanjutKeMenitTerakhir() {
        val target = FakeLogic.resumeTarget(listOf(episode(1, watched = true), episode(2, positionMs = 540_000L), episode(3)))
        assertEquals(ResumeLabel.CONTINUE, target.label)
        assertEquals(2, FakeSeed.episodeNumber(target.episodeId!!))
        assertEquals(540_000L, target.positionMs)
    }

    @Test
    fun resumeTarget_semuaDitontonUntukTontonUlang() {
        val target = FakeLogic.resumeTarget(listOf(episode(1, watched = true), episode(2, watched = true)))
        assertEquals(ResumeLabel.REWATCH, target.label)
        assertEquals(1, FakeSeed.episodeNumber(target.episodeId!!))
    }

    @Test
    fun markAround_sebelumDanSesudah() {
        val list = listOf(episode(1), episode(2), episode(3), episode(4))
        val target = FakeSeed.episodeId(id.yomi.app.contract.SeriesId("demo:x"), 3)
        val before = FakeLogic.markAround(list, target, before = true)
        assertEquals(listOf(true, true, false, false), before.map { it.isWatched })
        val after = FakeLogic.markAround(list, target, before = false)
        assertEquals(listOf(false, false, false, true), after.map { it.isWatched })
    }

    @Test
    fun badgesFor_persenDibulatkanKeBawah() {
        val episodes = (1..75).map { episode(it, watched = it <= 38) }
        val badges = FakeLogic.badgesFor(favorite = true, episodes = episodes, newEpisodeCount = 2, showNewEpisodeBadge = true)
        assertEquals(50, badges.watchedPercent)
        assertFalse(badges.isCompleted)
        assertEquals(2, badges.newEpisodeCount)
    }

    @Test
    fun badgesFor_angkaBaruHanyaUntukYangDisukaiDanBilaDiaktifkan() {
        val episodes = listOf(episode(1))
        assertEquals(0, FakeLogic.badgesFor(false, episodes, 5, true).newEpisodeCount)
        assertEquals(0, FakeLogic.badgesFor(true, episodes, 5, false).newEpisodeCount)
    }

    @Test
    fun badgesFor_selesaiDanTerunduh() {
        val episodes = listOf(
            episode(1, watched = true, state = EpisodeDownloadState.COMPLETED),
            episode(2, watched = true),
        )
        val badges: PosterBadges = FakeLogic.badgesFor(true, episodes, 0, true)
        assertTrue(badges.isCompleted)
        assertEquals(100, badges.watchedPercent)
        assertEquals(1, badges.downloadedEpisodeCount)
        assertEquals(0, FakeLogic.badgesFor(true, emptyList(), 0, true).watchedPercent)
    }

    @Test
    fun matchesQuery_teksDanGenre() {
        val genres = listOf("Drama", "Aksi")
        assertTrue(FakeLogic.matchesQuery("Judul Satu", genres, LibraryQuery()))
        assertTrue(FakeLogic.matchesQuery("Judul Satu", genres, LibraryQuery(text = "satu")))
        assertFalse(FakeLogic.matchesQuery("Judul Satu", genres, LibraryQuery(text = "dua")))
        assertTrue(FakeLogic.matchesQuery("Judul Satu", genres, LibraryQuery(genre = "aksi")))
        assertFalse(FakeLogic.matchesQuery("Judul Satu", genres, LibraryQuery(genre = "Komedi")))
    }
}
