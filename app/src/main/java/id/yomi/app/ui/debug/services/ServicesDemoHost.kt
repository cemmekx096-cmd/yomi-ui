package id.yomi.app.ui.debug.services

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import id.yomi.app.contract.BrowseQuery
import id.yomi.app.contract.CompletedDownload
import id.yomi.app.contract.DatedGroup
import id.yomi.app.contract.DownloadRequest
import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.SeriesSummary
import id.yomi.app.contract.SourceId
import id.yomi.app.contract.TaskState
import id.yomi.app.contract.YomiServices
import id.yomi.app.ui.LocalYomiServices
import id.yomi.app.ui.debug.testassets.TestSeriesMapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Penyambung layar uji ke [YomiServices]: mengumpulkan Flow dan mengubahnya menjadi UiState,
 * serta meneruskan aksi. Ini contoh pola ViewModel tipis yang nanti dipakai tiap layar.
 */
@Composable
fun ServicesDemoHost(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val services = LocalYomiServices.current
    val scope = rememberCoroutineScope()

    val sourceCount by produceState(initialValue = 0, services) { value = services.sources.sources().size }
    val favorites by rememberFlowState(emptyList<SeriesSummary>(), services) { services.library.favorites() }
    val downloaded by rememberFlowState(emptyList<SeriesSummary>(), services) { services.library.downloadedSeries() }
    val local by rememberFlowState(emptyList<SeriesSummary>(), services) { services.library.localSeries() }
    val updates by rememberFlowState(emptyList<DatedGroup<SeriesSummary>>(), services) { services.library.updates() }
    val history by rememberFlowState(emptyList<DatedGroup<SeriesSummary>>(), services) { services.library.history() }
    val queue by rememberFlowState(emptyList<TaskState>(), services) { services.downloads.observeQueue() }
    val stats by produceState<id.yomi.app.contract.AppStats?>(initialValue = null, services) {
        services.stats.stats().collect { value = it }
    }
    val settings by services.settings.settings.collectAsState()

    val actions = remember(services) { DemoActions(services, scope, onClose) }

    ServicesDemoScreen(
        state = ServicesDemoUiState(
            sourceCount = sourceCount,
            favorites = favorites.size,
            downloadedSeries = downloaded.size,
            localSeries = local.size,
            updateGroups = updates.size,
            historyGroups = history.size,
            queue = queue,
            stats = stats,
            incognito = settings.incognito,
        ),
        actions = actions,
        modifier = modifier,
    )
}

@Composable
private fun <T> rememberFlowState(initial: T, key: Any, flow: () -> Flow<T>): State<T> {
    val source = remember(key) { flow() }
    return source.collectAsState(initial = initial)
}

private class DemoActions(
    private val services: YomiServices,
    private val scope: CoroutineScope,
    private val onClose: () -> Unit,
) : ServicesDemoActions {

    private suspend fun firstSeries(): SeriesSummary? =
        services.sources.browse(SourceId(TestSeriesMapper.DEMO_SOURCE), BrowseQuery(), 1).items.firstOrNull()

    override fun onBack() = onClose()

    override fun onToggleFavorite() {
        scope.launch {
            val series = firstSeries() ?: return@launch
            services.library.setFavorite(series.id, !series.badges.isFavorite)
        }
    }

    override fun onEnqueueSample() {
        scope.launch {
            val series = firstSeries() ?: return@launch
            val episodes = services.library.observeEpisodes(series.id).first()
            val target = episodes.firstOrNull { it.downloadState == EpisodeDownloadState.NONE } ?: episodes.firstOrNull()
                ?: return@launch
            services.downloads.enqueue(listOf(DownloadRequest(episodeId = target.id)))
        }
    }

    override fun onPauseAll() {
        scope.launch { services.downloads.pauseAll() }
    }

    override fun onResumeAll() {
        scope.launch { services.downloads.resumeAll() }
    }

    override fun onMarkWatched() {
        scope.launch {
            val series = firstSeries() ?: return@launch
            val target = services.library.observeEpisodes(series.id).first().firstOrNull { !it.isWatched }
                ?: return@launch
            services.library.markWatched(setOf(target.id), true)
        }
    }

    override fun onToggleIncognito() {
        scope.launch { services.settings.update { it.copy(incognito = !it.incognito) } }
    }
}
