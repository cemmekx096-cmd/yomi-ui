package id.yomi.app.ui.debug.services

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.TaskState

/** Layar uji FakeServices: menampilkan isi layanan palsu dan tombol untuk mengubahnya. Stateless. */
@Composable
fun ServicesDemoScreen(
    state: ServicesDemoUiState,
    actions: ServicesDemoActions,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = actions::onBack) { Text(stringResource(R.string.assets_back)) }
                    Text(
                        text = stringResource(R.string.services_demo_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
            item { Summary(state) }
            item { Buttons(actions) }
            item {
                Text(
                    text = stringResource(R.string.services_demo_queue_title, state.queue.size),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (state.queue.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.services_demo_queue_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(state.queue, key = { it.id.value }) { task -> TaskRow(task) }
            }
        }
    }
}

@Composable
private fun Summary(state: ServicesDemoUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(
                R.string.services_demo_summary,
                state.sourceCount,
                state.favorites,
                state.downloadedSeries,
                state.localSeries,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            stringResource(R.string.services_demo_groups, state.updateGroups, state.historyGroups),
            color = MaterialTheme.colorScheme.onBackground,
        )
        val stats = state.stats
        Text(
            text = if (stats == null) {
                stringResource(R.string.services_demo_stats_loading)
            } else {
                stringResource(
                    R.string.services_demo_stats,
                    stats.watchedEpisodes,
                    stats.totalEpisodes,
                    stats.downloadedEpisodes,
                    stats.completedDownloads,
                )
            },
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(
                if (state.incognito) R.string.services_demo_incognito_on else R.string.services_demo_incognito_off,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun Buttons(actions: ServicesDemoActions) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(onClick = actions::onToggleFavorite) { Text(stringResource(R.string.services_demo_btn_favorite)) }
        OutlinedButton(onClick = actions::onEnqueueSample) { Text(stringResource(R.string.services_demo_btn_enqueue)) }
        OutlinedButton(onClick = actions::onPauseAll) { Text(stringResource(R.string.services_demo_btn_pause_all)) }
        OutlinedButton(onClick = actions::onResumeAll) { Text(stringResource(R.string.services_demo_btn_resume_all)) }
        OutlinedButton(onClick = actions::onMarkWatched) { Text(stringResource(R.string.services_demo_btn_watched)) }
        OutlinedButton(onClick = actions::onToggleIncognito) { Text(stringResource(R.string.services_demo_btn_incognito)) }
    }
}

@Composable
private fun TaskRow(task: TaskState) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "${task.seriesTitle} · ${task.episodeLabel}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.services_demo_task_line, task.queuePosition, task.status.name, task.percent),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinearProgressIndicator(progress = { task.percent / 100f }, modifier = Modifier.fillMaxWidth())
    }
}
