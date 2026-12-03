package id.yomi.app.ui.debug.postergrid

import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesSummary
import id.yomi.app.ui.debug.testassets.TestAssetsError

/** Data layar uji grid poster (sementara, sampai Home dibuat di T4). */
data class PosterGridDemoUiState(
    val items: List<SeriesSummary> = emptyList(),
    val isLoading: Boolean = false,
    val error: TestAssetsError? = null,
    /** Meniru layar sumber: hati tampil. */
    val showHeart: Boolean = false,
    val showNewBadge: Boolean = true,
    /** Meniru Home > Unduhan: teks "N ep" tampil. */
    val showDownloadedCount: Boolean = false,
    val selectedTitle: String? = null,
)

interface PosterGridDemoActions {
    fun onBack()
    fun onShowHeart(enabled: Boolean)
    fun onShowNewBadge(enabled: Boolean)
    fun onShowDownloadedCount(enabled: Boolean)
    fun onSeries(id: SeriesId)
}
