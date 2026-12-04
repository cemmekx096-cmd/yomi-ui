package id.yomi.app.fake

import id.yomi.app.contract.DatedGroup
import id.yomi.app.contract.Episode
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.EpisodeListOptions
import id.yomi.app.contract.LibraryQuery
import id.yomi.app.contract.LibraryRepository
import id.yomi.app.contract.ResumeTarget
import id.yomi.app.contract.Series
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesOrigin
import id.yomi.app.contract.SeriesSummary
import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Potret satu judul (untuk statistik): data awal, status disukai, dan episode saat ini. */
data class FakeSnapshot(
    val entry: FakeEntry,
    val favorite: Boolean,
    val episodes: List<Episode>,
)

/**
 * Pustaka palsu di memori. Mode penyamaran ditangani di sini (bukan di UI), sesuai kontrak:
 * saat aktif tidak ada Riwayat, posisi tonton, atau tanda ditonton yang tersimpan.
 */
class FakeLibraryRepository(
    private val seed: FakeSeed,
    private val settings: SettingsRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val latencyMs: Long = 500L,
) : LibraryRepository {

    private data class SeriesState(
        val favorite: Boolean,
        val episodes: List<Episode>,
        val lastWatchedAtMillis: Long?,
    )

    private val states = MutableStateFlow(initialStates())

    private val incognito: Boolean
        get() = settings.settings.value.incognito

    private fun initialStates(): Map<SeriesId, SeriesState> {
        val now = clock()
        return seed.entries.withIndex().associate { (index, entry) ->
            val touched = entry.episodes.any { it.isWatched || it.watchedPositionMs > 0 }
            entry.id to SeriesState(
                favorite = entry.favoriteInitially,
                episodes = entry.episodes,
                lastWatchedAtMillis = if (touched) now - (index + 1) * 20L * 3_600_000L else null,
            )
        }
    }

    private fun summaryOf(entry: FakeEntry, state: SeriesState): SeriesSummary = SeriesSummary(
        id = entry.id,
        sourceId = entry.sourceId,
        title = entry.title,
        coverUrl = entry.coverUrl,
        subtitle = entry.languageLabel,
        genres = entry.genres,
        badges = FakeLogic.badgesFor(
            favorite = state.favorite,
            episodes = state.episodes,
            newEpisodeCount = entry.newEpisodeCount,
            showNewEpisodeBadge = settings.settings.value.home.showNewEpisodeBadge,
        ),
    )

    private fun seriesOf(entry: FakeEntry, state: SeriesState) = Series(
        id = entry.id,
        origin = entry.origin,
        sourceId = entry.sourceId,
        sourceName = entry.sourceName,
        title = entry.title,
        coverUrl = entry.coverUrl,
        description = entry.description,
        genres = entry.genres,
        status = entry.status,
        languageTag = entry.languageTag,
        languageLabel = entry.languageLabel,
        totalEpisodes = state.episodes.size,
        isFavorite = state.favorite,
        folderName = entry.folderName,
    )

    // --- Untuk repository palsu lain (sumber dan statistik) ---

    /** Ringkasan semua judul asal [origin] pada saat ini, lengkap dengan lencana. */
    fun summaries(origin: SeriesOrigin): List<SeriesSummary> {
        val current = states.value
        return seed.entries.filter { it.origin == origin }.map { summaryOf(it, current.getValue(it.id)) }
    }

    fun observeSnapshots(): Flow<List<FakeSnapshot>> = states.map { current ->
        seed.entries.map { FakeSnapshot(it, current.getValue(it.id).favorite, current.getValue(it.id).episodes) }
    }

    // --- Home ---

    override fun favorites(query: LibraryQuery): Flow<List<SeriesSummary>> = states.map { current ->
        seed.sourceEntries
            .filter { current.getValue(it.id).favorite && FakeLogic.matchesQuery(it.title, it.genres, query) }
            .map { summaryOf(it, current.getValue(it.id)) }
    }

    override fun localSeries(query: LibraryQuery): Flow<List<SeriesSummary>> = states.map { current ->
        seed.localEntries
            .filter { FakeLogic.matchesQuery(it.title, it.genres, query) }
            .map { summaryOf(it, current.getValue(it.id)) }
    }

    override fun downloadedSeries(query: LibraryQuery): Flow<List<SeriesSummary>> = states.map { current ->
        seed.sourceEntries
            .filter { entry ->
                current.getValue(entry.id).episodes.any { it.downloadState == EpisodeDownloadState.COMPLETED } &&
                    FakeLogic.matchesQuery(entry.title, entry.genres, query)
            }
            .map { summaryOf(it, current.getValue(it.id)) }
    }

    // --- Diperbarui dan Riwayat ---

    override fun updates(): Flow<List<DatedGroup<SeriesSummary>>> = states.map { current ->
        val items = seed.sourceEntries
            .filter { current.getValue(it.id).favorite && it.newEpisodeCount > 0 }
            .map { entry ->
                val latest = entry.episodes.maxOfOrNull { it.uploadedAtMillis ?: 0L } ?: 0L
                latest to summaryOf(entry, current.getValue(entry.id))
            }
        FakeLogic.groupByDay(items, FakeLogic.zoneOffsetAt(clock()))
    }

    override suspend fun checkUpdates() {
        delay(latencyMs)
    }

    override fun history(): Flow<List<DatedGroup<SeriesSummary>>> = states.map { current ->
        val items = seed.entries.mapNotNull { entry ->
            val state = current.getValue(entry.id)
            state.lastWatchedAtMillis?.let { it to summaryOf(entry, state) }
        }
        FakeLogic.groupByDay(items, FakeLogic.zoneOffsetAt(clock()))
    }

    override suspend fun removeFromHistory(ids: Set<SeriesId>) {
        states.update { current ->
            current.mapValues { (id, state) -> if (id in ids) state.copy(lastWatchedAtMillis = null) else state }
        }
    }

    override suspend fun clearHistory() {
        states.update { current -> current.mapValues { (_, state) -> state.copy(lastWatchedAtMillis = null) } }
    }

    // --- Halaman anime ---

    override fun observeSeries(id: SeriesId): Flow<Series?> = states.map { current ->
        val entry = seed.entry(id)
        val state = current[id]
        if (entry == null || state == null) null else seriesOf(entry, state)
    }

    override fun observeEpisodes(id: SeriesId, options: EpisodeListOptions): Flow<List<Episode>> =
        states.map { current -> FakeLogic.applyEpisodeOptions(current[id]?.episodes.orEmpty(), options) }

    override suspend fun refresh(id: SeriesId) {
        delay(latencyMs)
    }

    override suspend fun setFavorite(id: SeriesId, favorite: Boolean) {
        states.update { current ->
            val state = current[id] ?: return@update current
            current + (id to state.copy(favorite = favorite))
        }
    }

    /** Mengubah episode di semua judul. [touchHistory] true mencatat waktu tonton judul yang berubah. */
    private fun editEpisodes(touchHistory: Boolean, edit: (Episode) -> Episode) {
        val now = clock()
        states.update { current ->
            current.mapValues { (_, state) ->
                val edited = state.episodes.map(edit)
                if (edited == state.episodes) {
                    state
                } else {
                    state.copy(
                        episodes = edited,
                        lastWatchedAtMillis = if (touchHistory) now else state.lastWatchedAtMillis,
                    )
                }
            }
        }
    }

    override suspend fun markWatched(episodeIds: Set<EpisodeId>, watched: Boolean) {
        if (incognito) return
        editEpisodes(touchHistory = watched) { episode ->
            if (episode.id in episodeIds) {
                episode.copy(
                    isWatched = watched,
                    watchedPositionMs = if (watched) 0L else episode.watchedPositionMs,
                )
            } else {
                episode
            }
        }
    }

    private fun markAround(episodeId: EpisodeId, before: Boolean) {
        val seriesId = FakeSeed.seriesIdOf(episodeId)
        states.update { current ->
            val state = current[seriesId] ?: return@update current
            current + (seriesId to state.copy(episodes = FakeLogic.markAround(state.episodes, episodeId, before)))
        }
    }

    override suspend fun markPreviousWatched(episodeId: EpisodeId) {
        if (incognito) return
        markAround(episodeId, before = true)
    }

    override suspend fun markFollowingWatched(episodeId: EpisodeId) {
        if (incognito) return
        markAround(episodeId, before = false)
    }

    override suspend fun setBookmarked(episodeIds: Set<EpisodeId>, bookmarked: Boolean) {
        editEpisodes(touchHistory = false) { episode ->
            if (episode.id in episodeIds) episode.copy(isBookmarked = bookmarked) else episode
        }
    }

    override suspend fun resumeTarget(seriesId: SeriesId): ResumeTarget =
        FakeLogic.resumeTarget(states.value[seriesId]?.episodes.orEmpty())

    // --- Pemutaran ---

    override suspend fun savePosition(episodeId: EpisodeId, positionMs: Long, durationMs: Long) {
        val playerSettings = settings.settings.value.player
        if (incognito || !playerSettings.saveWatchPosition) return
        val threshold = playerSettings.markWatchedAtPercent
        editEpisodes(touchHistory = true) { episode ->
            if (episode.id != episodeId) {
                episode
            } else {
                val done = durationMs > 0 && positionMs * 100 / durationMs >= threshold
                episode.copy(
                    durationMs = durationMs,
                    isWatched = episode.isWatched || done,
                    watchedPositionMs = if (done) 0L else positionMs,
                )
            }
        }
    }
}
