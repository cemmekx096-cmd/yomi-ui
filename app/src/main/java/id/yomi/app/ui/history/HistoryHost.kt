// path: app/src/main/java/id/yomi/app/ui/history/HistoryHost.kt
package id.yomi.app.ui.history

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.YomiServices
import id.yomi.app.ui.LocalYomiServices
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel tipis untuk Riwayat: memetakan `library.history()`, pilihan, dan pengaturan tanggal ke
 * [HistoryUiState]. Menghapus dari riwayat dan mengosongkan riwayat diteruskan ke LibraryRepository.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(private val services: YomiServices) : ViewModel() {
    private val selection = MutableStateFlow<Set<SeriesId>>(emptySet())
    private val error = MutableStateFlow<String?>(null)

    /** Naik setiap kali pengguna menekan "Coba lagi" setelah muat gagal. */
    private val reload = MutableStateFlow(0)

    val uiState: StateFlow<HistoryUiState> = reload
        .flatMapLatest {
            combine(services.library.history(), selection, error, services.settings.settings) { groups, chosen, message, settings ->
                HistoryUiState(
                    groups = groups,
                    // Pilihan yang judulnya sudah hilang dari Riwayat dibuang otomatis.
                    selected = visibleHistorySelection(chosen, groups),
                    continueTarget = historyContinueTarget(groups),
                    error = message,
                    relativeDates = settings.display.relativeTimestamps,
                    datePattern = settings.display.dateFormat,
                )
            }
                .catch { failure -> emit(HistoryUiState(error = failure.message ?: LOAD_ERROR)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HistoryUiState(isLoading = true))

    fun toggleSelect(id: SeriesId) {
        selection.update { current -> toggleHistorySelection(current, id) }
    }

    fun selectAll() {
        selection.value = allHistoryIds(uiState.value.groups)
    }

    fun invertSelection() {
        val state = uiState.value
        selection.value = invertedHistorySelection(state.groups, state.selected)
    }

    fun clearSelection() {
        selection.value = emptySet()
    }

    /** Menghapus judul terpilih dari Riwayat (anime dan unduhannya tidak disentuh). */
    fun deleteSelected() {
        val ids = uiState.value.selected
        if (ids.isEmpty()) return
        selection.value = emptySet()
        runAction { services.library.removeFromHistory(ids) }
    }

    fun clearAll() {
        selection.value = emptySet()
        runAction { services.library.clearHistory() }
    }

    fun retry() {
        error.value = null
        reload.update { it + 1 }
    }

    private fun runAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            error.value = null
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = e.message ?: ACTION_ERROR
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val LOAD_ERROR = "Gagal memuat riwayat"
        const val ACTION_ERROR = "Aksi gagal dijalankan"
    }
}

class HistoryViewModelFactory(private val services: YomiServices) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = HistoryViewModel(services) as T
}

/**
 * Penyambung Riwayat ke layanan. Ketuk judul membuka halaman anime lewat [onOpenSeries]. Tombol Lanjut
 * membuka judul terakhir ditonton (halaman anime, karena pemutar belum ada). Tombol Kembali sistem menutup
 * mode pilih lebih dulu.
 */
@Composable
fun HistoryHost(
    onOpenSeries: (SeriesId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val services = LocalYomiServices.current
    val viewModel: HistoryViewModel = viewModel(factory = HistoryViewModelFactory(services))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    BackHandler(enabled = state.isSelecting) { viewModel.clearSelection() }

    HistoryScreen(
        state = state,
        actions = object : HistoryActions {
            override fun onSeries(id: SeriesId) = onOpenSeries(id)
            override fun onToggleSelect(id: SeriesId) = viewModel.toggleSelect(id)
            override fun onClearSelection() = viewModel.clearSelection()
            override fun onDeleteSelected() = viewModel.deleteSelected()
            override fun onSelectAll() = viewModel.selectAll()
            override fun onInvertSelection() = viewModel.invertSelection()
            override fun onClearAll() = viewModel.clearAll()
            override fun onRetry() = viewModel.retry()

            override fun onContinue() {
                val target = state.continueTarget ?: return
                onOpenSeries(target)
            }

            override fun onShareSelected() {
                val text = historyShareText(state.groups, state.selected)
                if (text.isBlank()) return
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                try {
                    context.startActivity(Intent.createChooser(send, null))
                } catch (e: ActivityNotFoundException) {
                    // Tidak ada aplikasi yang bisa menerima teks; tidak ada yang perlu dilakukan.
                }
            }
        },
        modifier = modifier,
    )
}
