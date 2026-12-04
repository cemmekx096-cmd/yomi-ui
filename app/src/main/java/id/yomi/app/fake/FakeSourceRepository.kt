package id.yomi.app.fake

import id.yomi.app.contract.BrowseQuery
import id.yomi.app.contract.FilterOption
import id.yomi.app.contract.MediaResolution
import id.yomi.app.contract.PageResult
import id.yomi.app.contract.RemoteEpisode
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesInfo
import id.yomi.app.contract.SeriesOrigin
import id.yomi.app.contract.SeriesStatus
import id.yomi.app.contract.SeriesSummary
import id.yomi.app.contract.SortOption
import id.yomi.app.contract.SourceCapabilities
import id.yomi.app.contract.SourceId
import id.yomi.app.contract.SourceInfo
import id.yomi.app.contract.SourceRepository
import id.yomi.app.contract.SourceSettingSupport
import id.yomi.app.contract.SourceSettings
import id.yomi.app.contract.StreamKind
import id.yomi.app.contract.VideoVariant
import id.yomi.app.contract.EpisodeId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Sumber palsu: satu sumber "Sumber Demo" berisi judul uji. Halaman dihitung mulai 1
 * (halaman 0 diperlakukan sebagai halaman 1). TODO(core): numbering halaman mengikuti engine nyata.
 */
class FakeSourceRepository(
    private val seed: FakeSeed,
    private val library: FakeLibraryRepository,
    private val latencyMs: Long = 300L,
) : SourceRepository {

    private val demoId = SourceId(FakeSeed.DEMO_SOURCE)
    private val defaultQueries = MutableStateFlow(BrowseQuery(sortId = SORT_LATEST))
    private val sourceSettings = MutableStateFlow(SourceSettings())

    override suspend fun sources(): List<SourceInfo> = listOf(
        SourceInfo(id = demoId, name = FakeSeed.SOURCE_NAME, iconUrl = null, languageTag = "id", isEnabled = sourceSettings.value.enabled),
    )

    override suspend fun capabilities(sourceId: SourceId): SourceCapabilities = SourceCapabilities(
        sortOptions = listOf(
            SortOption(SORT_LATEST, "Terbaru"),
            SortOption(SORT_POPULAR, "Terpopuler"),
            SortOption(SORT_TITLE, "Judul A-Z"),
        ),
        languages = seed.sourceEntries
            .mapNotNull { entry -> entry.languageTag?.let { it to (entry.languageLabel ?: it) } }
            .distinct()
            .map { FilterOption(it.first, it.second) },
        genres = seed.sourceEntries.flatMap { it.genres }.distinct().sorted().map { FilterOption(it, it) },
        supportsExcludeGenres = true,
        types = listOf(FilterOption("series", "Seri"), FilterOption("movie", "Film")),
        statuses = listOf(FilterOption("ongoing", "Berjalan"), FilterOption("completed", "Selesai")),
        supportsSearch = true,
        supportsRandom = true,
        supportsAlternatives = true,
        settings = SourceSettingSupport(domain = true, userAgent = true, cookies = true),
    )

    override suspend fun browse(sourceId: SourceId, query: BrowseQuery, page: Int): PageResult<SeriesSummary> {
        delay(latencyMs)
        val summaries = library.summaries(SeriesOrigin.SOURCE).associateBy { it.id }
        var entries = seed.sourceEntries.filter { entry ->
            val textOk = query.text.isNullOrBlank() || entry.title.contains(query.text.orEmpty(), ignoreCase = true)
            val languageOk = query.languageId == null || entry.languageTag == query.languageId
            val includeOk = entry.genres.containsAll(query.includeGenreIds)
            val excludeOk = entry.genres.none { it in query.excludeGenreIds }
            val statusOk = query.statusIds.isEmpty() || query.statusIds.any { statusOf(it) == entry.status }
            textOk && languageOk && includeOk && excludeOk && statusOk
        }
        entries = when (query.sortId) {
            SORT_TITLE -> entries.sortedBy { it.title.lowercase() }
            SORT_POPULAR -> entries.sortedByDescending { summaries[it.id]?.badges?.watchedPercent ?: 0 }
            else -> entries.reversed()
        }
        val pages = entries.chunked(PAGE_SIZE)
        val index = (page - 1).coerceAtLeast(0)
        val items = pages.getOrNull(index).orEmpty().mapNotNull { summaries[it.id] }
        return PageResult(items = items, page = index + 1, hasMore = index + 1 < pages.size)
    }

    private fun statusOf(id: String): SeriesStatus? = when (id) {
        "ongoing" -> SeriesStatus.ONGOING
        "completed" -> SeriesStatus.COMPLETED
        else -> null
    }

    override suspend fun random(sourceId: SourceId): SeriesId? = seed.sourceEntries.randomOrNull()?.id

    override suspend fun alternatives(seriesId: SeriesId): List<SeriesSummary> {
        val genres = seed.entry(seriesId)?.genres.orEmpty()
        val summaries = library.summaries(SeriesOrigin.SOURCE)
        return summaries.filter { it.id != seriesId && it.genres.any { genre -> genre in genres } }.take(3)
    }

    override fun defaultQuery(sourceId: SourceId): Flow<BrowseQuery> = defaultQueries

    override suspend fun saveDefaultQuery(sourceId: SourceId, query: BrowseQuery) {
        defaultQueries.value = query
    }

    override fun settings(sourceId: SourceId): Flow<SourceSettings> = sourceSettings

    override suspend fun updateSettings(sourceId: SourceId, settings: SourceSettings) {
        sourceSettings.update { settings }
    }

    override suspend fun clearCookies(sourceId: SourceId) {
        delay(latencyMs)
    }

    override suspend fun seriesInfo(seriesId: SeriesId): SeriesInfo {
        val entry = seed.entry(seriesId) ?: throw NoSuchElementException("Judul tidak ada: ${seriesId.value}")
        return SeriesInfo(
            id = entry.id,
            sourceId = entry.sourceId ?: demoId,
            title = entry.title,
            coverUrl = entry.coverUrl,
            description = entry.description,
            genres = entry.genres,
            status = entry.status,
            languageTag = entry.languageTag,
            languageLabel = entry.languageLabel,
            totalEpisodes = entry.episodes.size,
        )
    }

    override suspend fun remoteEpisodes(seriesId: SeriesId): List<RemoteEpisode> =
        seed.entry(seriesId)?.episodes.orEmpty().map {
            RemoteEpisode(
                id = it.id,
                seriesId = it.seriesId,
                number = it.number,
                title = it.title,
                uploadedAtMillis = it.uploadedAtMillis,
                summary = it.summary,
                thumbnailUrl = it.thumbnailUrl,
            )
        }

    override suspend fun resolveMedia(episodeId: EpisodeId): MediaResolution {
        val video = seed.videoFor(episodeId)
        val url = video?.url ?: FALLBACK_VIDEO_URL
        val hls = video?.isHls ?: false
        return MediaResolution(
            episodeId = episodeId,
            variants = listOf(
                VideoVariant(
                    id = if (hls) "auto" else "default",
                    label = if (hls) "Otomatis" else "Asli",
                    height = null,
                    bitrateBps = null,
                    url = url,
                    kind = if (hls) StreamKind.HLS else StreamKind.PROGRESSIVE,
                ),
            ),
            isAdaptive = hls,
            audios = emptyList(),
            subtitles = emptyList(),
            headers = emptyMap(),
            expiresAtMillis = null,
        )
    }

    companion object {
        const val PAGE_SIZE = 4
        const val SORT_LATEST = "latest"
        const val SORT_POPULAR = "popular"
        const val SORT_TITLE = "title"
        private const val FALLBACK_VIDEO_URL = "https://www.w3schools.com/html/mov_bbb.mp4"
    }
}
