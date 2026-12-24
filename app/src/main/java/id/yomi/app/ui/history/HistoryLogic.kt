// path: app/src/main/java/id/yomi/app/ui/history/HistoryLogic.kt
package id.yomi.app.ui.history

import id.yomi.app.contract.DatedGroup
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesSummary

/**
 * Tujuan tombol Lanjut: judul terbaru di Riwayat, yaitu item pertama pada kelompok pertama yang berisi.
 * [asumsi] kelompok dan itemnya sudah urut dari yang terbaru, seperti yang diberikan LibraryRepository.
 */
fun historyContinueTarget(groups: List<DatedGroup<SeriesSummary>>): SeriesId? =
    groups.firstOrNull { it.items.isNotEmpty() }?.items?.first()?.id

/** Semua id judul di Riwayat, tanpa duplikat (satu judul bisa muncul di dua hari). */
fun allHistoryIds(groups: List<DatedGroup<SeriesSummary>>): Set<SeriesId> =
    groups.flatMap { it.items }.mapTo(LinkedHashSet()) { it.id }

fun toggleHistorySelection(selected: Set<SeriesId>, id: SeriesId): Set<SeriesId> =
    if (id in selected) selected - id else selected + id

fun invertedHistorySelection(groups: List<DatedGroup<SeriesSummary>>, selected: Set<SeriesId>): Set<SeriesId> =
    allHistoryIds(groups) - selected

/** Buang pilihan yang judulnya sudah tidak ada di Riwayat (misalnya baru dihapus). */
fun visibleHistorySelection(selected: Set<SeriesId>, groups: List<DatedGroup<SeriesSummary>>): Set<SeriesId> {
    if (selected.isEmpty()) return selected
    val present = allHistoryIds(groups)
    return selected.filterTo(LinkedHashSet()) { it in present }
}

/**
 * Teks untuk tombol Bagikan: satu judul per baris, urut seperti di layar, tanpa judul ganda. Anime belum
 * punya alamat web di kontrak, jadi yang dibagikan hanya judulnya.
 */
fun historyShareText(groups: List<DatedGroup<SeriesSummary>>, selected: Set<SeriesId>): String {
    val seen = HashSet<SeriesId>()
    return groups
        .flatMap { it.items }
        .filter { it.id in selected && seen.add(it.id) }
        .joinToString(separator = "\n") { it.title }
}
