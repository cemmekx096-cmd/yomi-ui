// path: app/src/main/java/id/yomi/app/ui/history/HistoryModels.kt
package id.yomi.app.ui.history

import id.yomi.app.contract.DatedGroup
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesSummary

/**
 * Keadaan layar Riwayat. [selected] tidak kosong berarti mode pilih aktif. [continueTarget] adalah tujuan
 * tombol Lanjut (anime yang terakhir ditonton). Tanggal tampil sesuai pengaturan tampilan.
 */
data class HistoryUiState(
    val groups: List<DatedGroup<SeriesSummary>> = emptyList(),
    val selected: Set<SeriesId> = emptySet(),
    val continueTarget: SeriesId? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val relativeDates: Boolean = true,
    val datePattern: String? = null,
) {
    val isSelecting: Boolean get() = selected.isNotEmpty()
    val isEmpty: Boolean get() = groups.none { it.items.isNotEmpty() }
}

/**
 * Aksi layar Riwayat. Tekan lama masuk mode pilih, setelah itu ketuk = toggle pilihan. Bagian atas
 * adalah kontrak dari dokumen serah terima; sisanya punya isi bawaan kosong.
 */
interface HistoryActions {
    fun onSeries(id: SeriesId)
    fun onToggleSelect(id: SeriesId)
    fun onClearSelection()
    fun onDeleteSelected()
    fun onShareSelected()
    fun onContinue()

    fun onSelectAll() {}
    fun onInvertSelection() {}

    /** Hapus seluruh riwayat (menu titik tiga di luar mode pilih). */
    fun onClearAll() {}
    fun onRetry() {}
}
