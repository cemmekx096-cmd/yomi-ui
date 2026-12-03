package id.yomi.app.ui.debug.testassets

import id.yomi.app.contract.PosterBadges
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesSummary
import id.yomi.app.contract.SourceId

/**
 * Mengubah judul uji (dari index.json) menjadi model kontrak [SeriesSummary].
 * Khusus APK UI. TODO(core): di aplikasi nyata, lencana dihitung engine dan datang lewat LibraryRepository.
 */
object TestSeriesMapper {
    const val DEMO_SOURCE = "demo"

    /** floor(ditonton / total x 100), sama dengan aturan lencana di kontrak. 0 bila total 0. */
    fun watchedPercent(watched: Int, total: Int): Int =
        if (total <= 0) 0 else (watched.coerceIn(0, total) * 100) / total

    /** Alamat poster di assets APK (untuk Coil), null bila posternya gagal diunduh. */
    fun coverUrl(poster: TestPoster?): String? {
        val path = poster?.assetPath ?: return null
        if (poster.status != AssetStatus.OK) return null
        return "file:///android_asset/${TestAssetsLoader.ROOT}/$path"
    }

    fun toSummary(series: TestSeries, poster: TestPoster?): SeriesSummary {
        val completed = series.episodeCount > 0 && series.watchedEpisodes >= series.episodeCount
        return SeriesSummary(
            id = SeriesId("$DEMO_SOURCE:${series.id}"),
            sourceId = SourceId(DEMO_SOURCE),
            title = series.title,
            coverUrl = coverUrl(poster),
            subtitle = series.languageLabel,
            genres = series.genres,
            badges = PosterBadges(
                isFavorite = series.isFavorite,
                // Aturan kontrak: angka episode baru hanya untuk anime yang disukai.
                newEpisodeCount = if (series.isFavorite) series.newEpisodeCount else 0,
                watchedPercent = watchedPercent(series.watchedEpisodes, series.episodeCount),
                isCompleted = completed,
                downloadedEpisodeCount = series.downloadedEpisodes,
            ),
        )
    }

    fun toSummaries(index: TestAssetIndex): List<SeriesSummary> =
        index.series.map { toSummary(it, index.posterOf(it)) }
}
