// path: app/src/main/java/id/yomi/app/ui/anime/EpisodeList.kt
package id.yomi.app.ui.anime

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.Episode
import id.yomi.app.contract.EpisodeListOptions
import id.yomi.app.ui.component.EmptyState

/**
 * Bagian daftar episode di halaman anime: judul "Episode (n)", lalu baris-barisnya, atau keadaan kosong.
 * Dipanggil di dalam LazyColumn milik AnimeScreen. Tanpa state sendiri: semua dari [state] dan [actions].
 */
fun LazyListScope.episodeItems(state: AnimeUiState, actions: AnimeActions) {
    item(key = "episodes-header", contentType = "episodes-header") {
        EpisodeListHeader(shown = state.episodes.size, total = state.totalEpisodeCount)
    }
    when {
        state.totalEpisodeCount == 0 && state.episodes.isEmpty() -> item(key = "episodes-empty") {
            EmptyState(message = stringResource(R.string.anime_episodes_empty))
        }
        state.episodes.isEmpty() -> item(key = "episodes-filtered-empty") {
            EmptyState(message = stringResource(R.string.anime_episodes_filtered_empty))
        }
        else -> {
            val selectionActive = state.selected.isNotEmpty()
            items(
                items = state.episodes,
                key = { episode -> episode.id.value },
                contentType = { "episode" },
            ) { episode ->
                EpisodeListItem(
                    episode = episode,
                    options = state.options,
                    isSelected = episode.id in state.selected,
                    selectionActive = selectionActive,
                    actions = actions,
                )
            }
        }
    }
}

@Composable
private fun EpisodeListHeader(shown: Int, total: Int) {
    Text(
        text = if (shown == total) {
            stringResource(R.string.anime_episodes_header, total)
        } else {
            stringResource(R.string.anime_episodes_header_filtered, shown, total)
        },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { heading() },
    )
}

@Composable
private fun EpisodeListItem(
    episode: Episode,
    options: EpisodeListOptions,
    isSelected: Boolean,
    selectionActive: Boolean,
    actions: AnimeActions,
) {
    EpisodeSwipeRow(
        episode = episode,
        enabled = !selectionActive,
        onBookmark = { actions.onSwipeBookmark(episode.id) },
        onWatched = { actions.onSwipeWatched(episode.id) },
    ) {
        EpisodeRow(
            episode = episode,
            options = options,
            isSelected = isSelected,
            // Saat mode pilih aktif, ketuk berarti memilih; selain itu membuka episode.
            onClick = {
                if (selectionActive) actions.onToggleSelect(episode.id) else actions.onEpisode(episode.id)
            },
            onLongClick = { actions.onToggleSelect(episode.id) },
            onDownloadAction = { action -> actions.onEpisodeDownload(episode.id, action) },
        )
    }
}
