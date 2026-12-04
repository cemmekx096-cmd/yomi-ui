package id.yomi.app.fake

import id.yomi.app.contract.Episode
import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesOrigin
import id.yomi.app.contract.SeriesStatus
import id.yomi.app.contract.SourceId
import id.yomi.app.ui.debug.testassets.TestAssetIndex
import id.yomi.app.ui.debug.testassets.TestSeries
import id.yomi.app.ui.debug.testassets.TestSeriesMapper
import id.yomi.app.ui.debug.testassets.TestVideoKind
import id.yomi.app.ui.debug.testassets.episodeVideoIndex

/** Satu judul dengan seluruh data awalnya (sebelum diubah pengguna lewat UI). */
data class FakeEntry(
    val id: SeriesId,
    val origin: SeriesOrigin,
    val sourceId: SourceId?,
    val sourceName: String?,
    val title: String,
    val coverUrl: String?,
    val description: String?,
    val genres: List<String>,
    val status: SeriesStatus,
    val languageTag: String?,
    val languageLabel: String?,
    val favoriteInitially: Boolean,
    val newEpisodeCount: Int,
    val folderName: String?,
    val episodes: List<Episode>,
)

data class FakeVideo(val url: String, val isHls: Boolean, val label: String)

/**
 * Bahan data palsu untuk FakeServices. Dibuat dari index.json aset uji (judul, poster, video),
 * ditambah dua anime lokal. Tanpa index, dipakai tiga judul bawaan tanpa poster.
 */
class FakeSeed(
    val entries: List<FakeEntry>,
    val videos: List<FakeVideo>,
) {
    private val byId = entries.associateBy { it.id }

    val sourceEntries: List<FakeEntry>
        get() = entries.filter { it.origin == SeriesOrigin.SOURCE }

    val localEntries: List<FakeEntry>
        get() = entries.filter { it.origin == SeriesOrigin.LOCAL }

    fun entry(id: SeriesId): FakeEntry? = byId[id]

    fun entryOfEpisode(id: EpisodeId): FakeEntry? = byId[seriesIdOf(id)]

    /** Video untuk sebuah episode: episode n memakai video ke ((n-1) mod jumlah video). */
    fun videoFor(episodeId: EpisodeId): FakeVideo? {
        val number = episodeNumber(episodeId) ?: return null
        val position = episodeVideoIndex(number, videos.size)
        return if (position < 0) null else videos[position]
    }

    companion object {
        const val DEMO_SOURCE = "demo"
        const val SOURCE_NAME = "Sumber Demo"
        const val EPISODE_DURATION_MS = 24L * 60 * 1000
        private const val WEEK_MS = 7L * 24 * 3_600_000

        fun episodeId(seriesId: SeriesId, number: Int): EpisodeId = EpisodeId("${seriesId.value}#$number")

        fun episodeNumber(id: EpisodeId): Int? = id.value.substringAfterLast('#', "").toIntOrNull()

        fun seriesIdOf(id: EpisodeId): SeriesId = SeriesId(id.value.substringBeforeLast('#'))

        fun fromIndex(index: TestAssetIndex?, nowMillis: Long = System.currentTimeMillis()): FakeSeed {
            val series = index?.series?.takeIf { it.isNotEmpty() } ?: fallbackSeries()
            val source = series.map { item ->
                val id = SeriesId("$DEMO_SOURCE:${item.id}")
                FakeEntry(
                    id = id,
                    origin = SeriesOrigin.SOURCE,
                    sourceId = SourceId(DEMO_SOURCE),
                    sourceName = SOURCE_NAME,
                    title = item.title,
                    coverUrl = index?.let { TestSeriesMapper.coverUrl(it.posterOf(item)) },
                    description = item.description,
                    genres = item.genres,
                    status = parseStatus(item.status),
                    languageTag = item.languageTag,
                    languageLabel = item.languageLabel,
                    favoriteInitially = item.isFavorite,
                    newEpisodeCount = item.newEpisodeCount,
                    folderName = item.title,
                    episodes = buildEpisodes(id, item.episodeCount, item.watchedEpisodes, item.downloadedEpisodes, nowMillis, null),
                )
            }
            val local = LOCAL_SERIES.map { (name, count) ->
                val id = SeriesId("local:$name")
                FakeEntry(
                    id = id,
                    origin = SeriesOrigin.LOCAL,
                    sourceId = null,
                    sourceName = null,
                    title = name,
                    coverUrl = null,
                    description = null,
                    genres = emptyList(),
                    status = SeriesStatus.UNKNOWN,
                    languageTag = null,
                    languageLabel = null,
                    favoriteInitially = false,
                    newEpisodeCount = 0,
                    folderName = name,
                    episodes = buildEpisodes(id, count, 1, count, nowMillis, "content://fake/localanime/$name"),
                )
            }
            val videos = index?.videos.orEmpty().map {
                FakeVideo(url = it.url, isHls = it.kind == TestVideoKind.HLS, label = it.label)
            }
            return FakeSeed(source + local, videos)
        }

        private val LOCAL_SERIES = listOf("Video Pribadi" to 3, "Rekaman Kuliah" to 5)

        private fun parseStatus(value: String): SeriesStatus =
            runCatching { SeriesStatus.valueOf(value) }.getOrDefault(SeriesStatus.UNKNOWN)

        /**
         * Episode 1..count. Yang ditonton: n <= watched (episode berikutnya ditonton sebagian).
         * Yang terunduh: n <= downloaded; dua episode sesudahnya sedang diunduh dan antre,
         * supaya ikon unduh di halaman anime bisa diuji. [localBase] != null berarti anime lokal.
         */
        private fun buildEpisodes(
            seriesId: SeriesId,
            count: Int,
            watched: Int,
            downloaded: Int,
            nowMillis: Long,
            localBase: String?,
        ): List<Episode> = (1..count).map { n ->
            val isWatched = n <= watched
            val state = when {
                n <= downloaded -> EpisodeDownloadState.COMPLETED
                localBase == null && downloaded > 0 && n == downloaded + 1 -> EpisodeDownloadState.DOWNLOADING
                localBase == null && downloaded > 0 && n == downloaded + 2 -> EpisodeDownloadState.QUEUED
                else -> EpisodeDownloadState.NONE
            }
            Episode(
                id = episodeId(seriesId, n),
                seriesId = seriesId,
                number = n.toFloat(),
                title = "Episode $n",
                uploadedAtMillis = nowMillis - (count - n) * WEEK_MS,
                summary = "Ringkasan palsu untuk episode $n, dipakai menguji tampilan.",
                thumbnailUrl = null,
                isWatched = isWatched,
                isBookmarked = n == 3 && count >= 3,
                watchedPositionMs = if (!isWatched && watched > 0 && n == watched + 1) 9L * 60 * 1000 else 0L,
                durationMs = EPISODE_DURATION_MS,
                downloadState = state,
                downloadPercent = when (state) {
                    EpisodeDownloadState.COMPLETED -> 100
                    EpisodeDownloadState.DOWNLOADING -> 42
                    else -> 0
                },
                localUri = if (state == EpisodeDownloadState.COMPLETED) {
                    (localBase ?: "file:///fake/download/${seriesId.value}") + "/E$n.mp4"
                } else {
                    null
                },
            )
        }

        private fun fallbackSeries(): List<TestSeries> = listOf(
            fallback("sampel-satu", "Judul Sampel Satu", listOf("Drama", "Romantis"), "ONGOING", 12, true, 5, 2, 3),
            fallback("sampel-dua", "Judul Sampel Dua", listOf("Aksi", "Fantasi"), "COMPLETED", 7, false, 0, 0, 2),
            fallback("sampel-tiga", "Judul Sampel Tiga", listOf("Komedi"), "ON_HIATUS", 10, true, 10, 0, 0),
        )

        @Suppress("LongParameterList")
        private fun fallback(
            id: String,
            title: String,
            genres: List<String>,
            status: String,
            episodes: Int,
            favorite: Boolean,
            watched: Int,
            newEpisodes: Int,
            downloaded: Int,
        ) = TestSeries(
            id = id,
            title = title,
            posterId = "",
            description = "Sinopsis palsu bawaan, dipakai bila aset uji belum diunduh.",
            genres = genres,
            status = status,
            languageTag = "id",
            languageLabel = "Indonesia",
            episodeCount = episodes,
            isFavorite = favorite,
            watchedEpisodes = watched,
            newEpisodeCount = newEpisodes,
            downloadedEpisodes = downloaded,
        )
    }
}
