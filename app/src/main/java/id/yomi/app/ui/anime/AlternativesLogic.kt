// path: app/src/main/java/id/yomi/app/ui/anime/AlternativesLogic.kt
package id.yomi.app.ui.anime

import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesSummary
import id.yomi.app.contract.SourceId

/** Paling banyak tiga genre pada baris keterangan bila sumber tidak memberi keterangan sendiri. */
private const val MAX_GENRES_IN_SUBTITLE = 3

/**
 * Mengubah hasil `alternatives(...)` menjadi baris lembar Alternatif. Anime yang sedang dibuka tidak ikut
 * ditampilkan sebagai alternatif dirinya sendiri, dan judul yang sama persis di sumber yang sama hanya
 * dihitung sekali. Keterangan memakai teks dari sumber; bila kosong, diganti beberapa genre pertama.
 */
fun toAlternativeItems(
    summaries: List<SeriesSummary>,
    sourceNames: Map<SourceId, String>,
    currentId: SeriesId,
): List<AlternativeItem> = summaries
    .filter { it.id != currentId }
    .distinctBy { it.id }
    .map { summary ->
        AlternativeItem(
            id = summary.id,
            title = summary.title,
            coverUrl = summary.coverUrl,
            sourceName = summary.sourceId?.let { sourceNames[it] },
            subtitle = summary.subtitle?.takeIf { it.isNotBlank() }
                ?: summary.genres.take(MAX_GENRES_IN_SUBTITLE).joinToString(", ").ifBlank { null },
        )
    }
