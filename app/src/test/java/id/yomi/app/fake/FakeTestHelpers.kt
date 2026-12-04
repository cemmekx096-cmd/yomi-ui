package id.yomi.app.fake

import id.yomi.app.contract.Episode
import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.SeriesId
import id.yomi.app.ui.debug.testassets.AssetStatus
import id.yomi.app.ui.debug.testassets.TestAssetIndex
import id.yomi.app.ui.debug.testassets.TestSeries
import id.yomi.app.ui.debug.testassets.TestVideo
import id.yomi.app.ui.debug.testassets.TestVideoKind

/** Bantuan bersama untuk tes data palsu. */
internal object FakeTestHelpers {
    const val NOW = 1_700_000_000_000L

    fun episode(
        number: Int,
        watched: Boolean = false,
        positionMs: Long = 0L,
        state: EpisodeDownloadState = EpisodeDownloadState.NONE,
        bookmarked: Boolean = false,
        title: String? = "Episode $number",
        uploadedAt: Long? = null,
    ) = Episode(
        id = FakeSeed.episodeId(SeriesId("demo:x"), number),
        seriesId = SeriesId("demo:x"),
        number = number.toFloat(),
        title = title,
        uploadedAtMillis = uploadedAt,
        summary = null,
        thumbnailUrl = null,
        isWatched = watched,
        isBookmarked = bookmarked,
        watchedPositionMs = positionMs,
        durationMs = 24L * 60 * 1000,
        downloadState = state,
        downloadPercent = 0,
        localUri = null,
    )

    /** Benih bawaan (tiga judul sumber dan dua anime lokal), tanpa aset uji. */
    fun fallbackSeed(): FakeSeed = FakeSeed.fromIndex(null, NOW)

    fun testSeries(number: Int, genre: String) = TestSeries(
        id = "s$number",
        title = "Judul $number",
        posterId = "",
        description = "Sinopsis $number",
        genres = listOf(genre),
        status = "ONGOING",
        languageTag = "ko",
        languageLabel = "Korea",
        episodeCount = 6,
        isFavorite = false,
        watchedEpisodes = 0,
        newEpisodeCount = 0,
        downloadedEpisodes = 0,
    )

    /** Enam judul (Drama untuk 1-3, Aksi untuk 4-6) dan dua video (HLS lalu MP4). */
    fun sixSeriesIndex() = TestAssetIndex(
        generatedAt = "x",
        posters = emptyList(),
        videos = listOf(
            TestVideo("v-hls", "HLS", TestVideoKind.HLS, "https://example.com/a.m3u8", null, 0, AssetStatus.STREAM_ONLY),
            TestVideo("v-mp4", "MP4", TestVideoKind.MP4, "https://example.com/b.mp4", null, 0, AssetStatus.STREAM_ONLY),
        ),
        series = (1..6).map { testSeries(it, if (it <= 3) "Drama" else "Aksi") },
    )
}
