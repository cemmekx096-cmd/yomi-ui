// path: app/src/test/java/id/yomi/app/ui/anime/DownloadDialogLogicTest.kt
package id.yomi.app.ui.anime

import id.yomi.app.contract.DownloadOptions
import id.yomi.app.contract.Episode
import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.FileFormat
import id.yomi.app.contract.QualityPreference
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.StreamKind
import id.yomi.app.contract.VideoVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadDialogLogicTest {

    private fun episode(
        number: Int,
        watched: Boolean = false,
        state: EpisodeDownloadState = EpisodeDownloadState.NONE,
    ) = Episode(
        id = EpisodeId("e$number"),
        seriesId = SeriesId("s"),
        number = number.toFloat(),
        title = null,
        uploadedAtMillis = null,
        summary = null,
        thumbnailUrl = null,
        isWatched = watched,
        isBookmarked = false,
        watchedPositionMs = 0L,
        durationMs = null,
        downloadState = state,
        downloadPercent = 0,
        localUri = null,
    )

    private fun ids(episodes: List<Episode>) = episodes.map { it.id.value }

    private fun variant(id: String, height: Int?) = VideoVariant(id, "${height}p", height, null, "https://x/$id", StreamKind.HLS)

    private fun options(vararg variants: VideoVariant) = DownloadOptions(
        qualities = variants.toList(),
        audios = emptyList(),
        subtitles = emptyList(),
        formats = listOf(FileFormat.AUTO),
        isAdaptive = true,
    )

    @Test
    fun isDownloadable_hanya_belum_atau_gagal() {
        assertTrue(isDownloadable(episode(1, state = EpisodeDownloadState.NONE)))
        assertTrue(isDownloadable(episode(1, state = EpisodeDownloadState.FAILED)))
        listOf(
            EpisodeDownloadState.QUEUED,
            EpisodeDownloadState.DOWNLOADING,
            EpisodeDownloadState.PAUSED,
            EpisodeDownloadState.MERGING,
            EpisodeDownloadState.COMPLETED,
        ).forEach { assertFalse(isDownloadable(episode(1, state = it))) }
    }

    @Test
    fun downloadableEpisodes_urut_naik_dan_melewati_yang_sudah_ditangani() {
        val all = listOf(
            episode(3),
            episode(1, state = EpisodeDownloadState.COMPLETED),
            episode(2, state = EpisodeDownloadState.QUEUED),
            episode(4, state = EpisodeDownloadState.FAILED),
        )
        assertEquals(listOf("e3", "e4"), ids(downloadableEpisodes(all)))
    }

    @Test
    fun nextEpisodesToDownload_mulai_dari_yang_pertama_belum_ditonton() {
        val all = (1..8).map { episode(it, watched = it <= 3) }
        assertEquals(listOf("e4", "e5", "e6"), ids(nextEpisodesToDownload(all, 3)))
    }

    @Test
    fun nextEpisodesToDownload_melewati_yang_sudah_terunduh_tanpa_mengurangi_jumlah() {
        val all = listOf(
            episode(1, watched = true),
            episode(2, state = EpisodeDownloadState.COMPLETED),
            episode(3),
            episode(4, state = EpisodeDownloadState.QUEUED),
            episode(5),
            episode(6),
        )
        assertEquals(listOf("e3", "e5", "e6"), ids(nextEpisodesToDownload(all, 3)))
    }

    @Test
    fun nextEpisodesToDownload_kosong_bila_semua_ditonton_atau_jumlah_nol() {
        val watched = (1..3).map { episode(it, watched = true) }
        assertTrue(nextEpisodesToDownload(watched, 5).isEmpty())
        assertTrue(nextEpisodesToDownload(listOf(episode(1)), 0).isEmpty())
        assertTrue(nextEpisodesToDownload(emptyList(), 5).isEmpty())
    }

    @Test
    fun episodesForScope_selected_hanya_yang_dipilih_dan_masih_bisa_diunduh() {
        val all = listOf(
            episode(1),
            episode(2, state = EpisodeDownloadState.COMPLETED),
            episode(3),
        )
        val targets = setOf(EpisodeId("e3"), EpisodeId("e2"), EpisodeId("hilang"))
        assertEquals(listOf("e3"), ids(episodesForScope(DownloadScope.SELECTED, all, targets, 5)))
    }

    @Test
    fun targetIdsFor_menurut_pintu_masuk() {
        val selected = setOf(EpisodeId("a"), EpisodeId("b"))
        assertEquals(emptySet<EpisodeId>(), targetIdsFor(DownloadEntry.Library, selected))
        assertEquals(selected, targetIdsFor(DownloadEntry.Selection, selected))
        assertEquals(setOf(EpisodeId("z")), targetIdsFor(DownloadEntry.Single(EpisodeId("z")), selected))
    }

    private fun build(entry: DownloadEntry, all: List<Episode>, targets: Set<EpisodeId> = emptySet(), batch: Int = 5) =
        buildDownloadDialogState(entry, all, targets, batch, FileFormat.AUTO, QualityPreference.HIGHEST, null)

    @Test
    fun buildDownloadDialogState_bilah_atas_mulai_dari_per_n() {
        val all = (1..10).map { episode(it) }
        val state = build(DownloadEntry.Library, all)
        assertEquals(DownloadScope.NEXT_N, state.initialScope)
        assertEquals(10, state.allCount)
        assertEquals(5, state.nextCount)
        assertEquals(1f, state.nextStartNumber)
        assertEquals(0, state.selectedTotal)
    }

    @Test
    fun buildDownloadDialogState_mode_pilih_dan_ikon_baris_mulai_dari_yang_dipilih() {
        val all = (1..4).map { episode(it) }
        val chosen = build(DownloadEntry.Selection, all, setOf(EpisodeId("e2"), EpisodeId("e3")))
        assertEquals(DownloadScope.SELECTED, chosen.initialScope)
        assertEquals(2, chosen.selectedCount)
        assertEquals(2, chosen.selectedTotal)
        val single = build(DownloadEntry.Single(EpisodeId("e4")), all, setOf(EpisodeId("e4")))
        assertEquals(DownloadScope.SELECTED, single.initialScope)
        assertEquals(1, single.selectedCount)
    }

    @Test
    fun buildDownloadDialogState_jatuh_ke_cakupan_lain_bila_yang_utama_kosong() {
        val all = listOf(episode(1, state = EpisodeDownloadState.COMPLETED), episode(2))
        // Yang dipilih sudah terunduh: Per N dipakai.
        val selectedAlreadyDone = build(DownloadEntry.Selection, all, setOf(EpisodeId("e1")))
        assertEquals(DownloadScope.NEXT_N, selectedAlreadyDone.initialScope)
        assertEquals(1, selectedAlreadyDone.selectedTotal)
        assertEquals(0, selectedAlreadyDone.selectedCount)
        // Semua ditonton: Per N kosong, Seluruh anime dipakai.
        val allWatched = listOf(episode(1, watched = true), episode(2, watched = true))
        assertEquals(DownloadScope.ALL, build(DownloadEntry.Library, allWatched).initialScope)
    }

    @Test
    fun buildDownloadDialogState_semua_sudah_terunduh_tidak_ada_pilihan() {
        val done = (1..3).map { episode(it, state = EpisodeDownloadState.COMPLETED) }
        val state = build(DownloadEntry.Library, done)
        assertEquals(0, state.allCount)
        assertEquals(0, state.nextCount)
        assertNull(state.nextStartNumber)
    }

    @Test
    fun representativeEpisode_dari_cakupan_awal_lalu_episode_apa_pun_yang_bisa_diunduh() {
        val all = listOf(episode(1, watched = true), episode(2), episode(3))
        assertEquals("e2", representativeEpisode(DownloadScope.NEXT_N, all, emptySet(), 5)?.id?.value)
        val allDone = listOf(episode(1, state = EpisodeDownloadState.COMPLETED))
        assertNull(representativeEpisode(DownloadScope.ALL, allDone, emptySet(), 5))
    }

    @Test
    fun toDownloadRequests_membawa_pilihan_dialog_ke_tiap_episode() {
        val choice = DownloadChoice(
            scope = DownloadScope.ALL,
            videoVariantId = "720",
            audioIds = listOf("ja", "id"),
            format = FileFormat.MKV,
            destinationUri = "content://tree/x",
            startNow = false,
        )
        val requests = toDownloadRequests(choice, listOf(episode(1), episode(2)))
        assertEquals(listOf("e1", "e2"), requests.map { it.episodeId.value })
        requests.forEach { request ->
            assertEquals("720", request.videoVariantId)
            assertEquals(listOf("ja", "id"), request.audioIds)
            assertEquals(FileFormat.MKV, request.format)
            assertEquals("content://tree/x", request.destinationUri)
            assertFalse(request.startImmediately)
        }
    }

    @Test
    fun initialQualityId_hanya_terendah_memilih_varian() {
        val options = options(variant("1080", 1080), variant("360", 360), variant("720", 720))
        assertNull(initialQualityId(QualityPreference.AUTO, options))
        assertNull(initialQualityId(QualityPreference.HIGHEST, options))
        assertNull(initialQualityId(QualityPreference.LAST_USED, options))
        assertEquals("360", initialQualityId(QualityPreference.LOWEST, options))
        assertNull(initialQualityId(QualityPreference.LOWEST, null))
        assertNull(initialQualityId(QualityPreference.LOWEST, options(variant("x", null))))
    }

    @Test
    fun destinationLabel_dari_alamat_saf() {
        assertEquals(
            "Penyimpanan internal/Movies/Yomi",
            destinationLabel("content://com.android.externalstorage.documents/tree/primary%3AMovies%2FYomi"),
        )
        assertEquals(
            "Penyimpanan internal",
            destinationLabel("content://com.android.externalstorage.documents/tree/primary%3A"),
        )
        assertEquals(
            "1234-5678:Anime",
            destinationLabel("content://com.android.externalstorage.documents/tree/1234-5678%3AAnime"),
        )
        assertNull(destinationLabel(null))
        assertNull(destinationLabel("  "))
    }
}
