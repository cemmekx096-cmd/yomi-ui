// path: app/src/main/java/id/yomi/app/ui/anime/AnimeHost.kt
package id.yomi.app.ui.anime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import id.yomi.app.contract.Episode
import id.yomi.app.contract.EpisodeListOptions
import id.yomi.app.contract.ResumeTarget
import id.yomi.app.contract.Series
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.YomiServices
import id.yomi.app.ui.LocalYomiServices
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel tipis untuk satu halaman anime: memetakan `library.observeSeries`, `observeEpisodes`
 * (sesuai [EpisodeListOptions] pilihan pengguna), dan `resumeTarget` ke [AnimeUiState].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AnimeViewModel(
    private val services: YomiServices,
    private val seriesId: SeriesId,
) : ViewModel() {
    private val refreshing = MutableStateFlow(false)
    private val refreshError = MutableStateFlow<String?>(null)
    private val options = MutableStateFlow(EpisodeListOptions())

    /** Hal yang dihitung dari daftar episode LENGKAP (tanpa filter). */
    private data class Overall(val totalEpisodes: Int, val resume: ResumeTarget?)

    private data class Content(
        val series: Series?,
        val episodes: List<Episode>,
        val options: EpisodeListOptions,
        val overall: Overall,
    )

    // Daftar episode mengikuti opsi Filter, Urutkan, dan Tampilan.
    private val episodes: Flow<List<Episode>> =
        options.flatMapLatest { current -> services.library.observeEpisodes(seriesId, current) }

    // Jumlah episode dan tombol play dihitung dari daftar lengkap, supaya "Episode 16" dan "Lanjut"
    // tidak berubah hanya karena pengguna memasang filter.
    private val overall: Flow<Overall> = services.library.observeEpisodes(seriesId)
        .map { all -> Overall(totalEpisodes = all.size, resume = loadResume()) }

    private val content: Flow<Content> = combine(
        services.library.observeSeries(seriesId),
        episodes,
        options,
        overall,
    ) { series, list, current, whole ->
        Content(series = series, episodes = list, options = current, overall = whole)
    }

    val uiState: StateFlow<AnimeUiState> = combine(content, refreshing, refreshError) { data, isRefreshing, error ->
        AnimeUiState(
            series = data.series,
            episodes = data.episodes,
            totalEpisodeCount = data.overall.totalEpisodes,
            options = data.options,
            resume = data.overall.resume,
            isRefreshing = isRefreshing,
            error = error,
        )
    }
        .catch { error -> emit(AnimeUiState(error = error.message ?: LOAD_ERROR)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AnimeUiState(isLoading = true))

    /** Mengambil ulang detail dan daftar episode dari sumber. Diabaikan bila masih berjalan. */
    fun refresh() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            refreshError.value = null
            try {
                services.library.refresh(seriesId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                refreshError.value = e.message ?: REFRESH_ERROR
            } finally {
                refreshing.value = false
            }
        }
    }

    fun toggleFavorite() {
        viewModelScope.launch {
            val current = uiState.value.series ?: return@launch
            services.library.setFavorite(seriesId, !current.isFavorite)
        }
    }

    /** Dipakai sheet Filter, Urutkan, dan Tampilan (H1-B3). */
    fun setOptions(newOptions: EpisodeListOptions) {
        options.value = newOptions
    }

    private suspend fun loadResume(): ResumeTarget? = try {
        services.library.resumeTarget(seriesId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val LOAD_ERROR = "Gagal memuat halaman anime"
        const val REFRESH_ERROR = "Gagal memperbarui anime"
    }
}

class AnimeViewModelFactory(
    private val services: YomiServices,
    private val seriesId: SeriesId,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = AnimeViewModel(services, seriesId) as T
}

/**
 * Penyambung halaman anime ke layanan. Perpindahan keluar lewat [navigation]. Kunci ViewModel memuat
 * id anime supaya tiap anime punya ViewModel sendiri.
 */
@Composable
fun AnimeHost(
    seriesId: SeriesId,
    navigation: AnimeNavigation,
    modifier: Modifier = Modifier,
) {
    val services = LocalYomiServices.current
    val viewModel: AnimeViewModel = viewModel(
        key = "anime:${seriesId.value}",
        factory = AnimeViewModelFactory(services, seriesId),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AnimeScreen(
        state = state,
        actions = object : AnimeActions {
            override fun onBack() = navigation.back()
            override fun onRefresh() = viewModel.refresh()
            override fun onToggleFavorite() = viewModel.toggleFavorite()
            override fun onOpenSource() {
                val sourceId = state.series?.sourceId ?: return
                navigation.openSource(sourceId)
            }

            override fun onGenre(genre: String, inLibrary: Boolean) = navigation.searchGenre(genre, inLibrary)
            override fun onAlternatives() = navigation.alternatives()
            override fun onSaveCover() = navigation.saveCover()
            override fun onOpenDownloadDialog() = navigation.downloadDialog()
            override fun onOpenFilter() = navigation.filter()
            override fun onOpenSettings() = navigation.settings()

            // Tombol Mulai / Lanjut / Tonton ulang.
            override fun onResume() {
                val episodeId = state.resume?.episodeId ?: return
                navigation.play(episodeId)
            }

            override fun onOptions(options: EpisodeListOptions) = viewModel.setOptions(options)
        },
        modifier = modifier,
    )
}
