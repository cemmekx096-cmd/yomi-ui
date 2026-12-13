// path: app/src/main/java/id/yomi/app/ui/anime/AnimeScreen.kt
package id.yomi.app.ui.anime

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.Series
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesOrigin
import id.yomi.app.contract.SeriesStatus
import id.yomi.app.contract.SourceId
import id.yomi.app.ui.component.EmptyState
import id.yomi.app.ui.theme.YomiTheme

/**
 * Halaman anime: bilah atas (kembali, unduh, filter, titik tiga), header, lalu daftar episode.
 * Judul pindah ke bilah atas saat header tergulir. Stateless; dialog genre dan poster penuh adalah
 * keadaan sementara layar.
 */
@Composable
fun AnimeScreen(
    state: AnimeUiState,
    actions: AnimeActions,
    modifier: Modifier = Modifier,
) {
    var coverOpen by remember { mutableStateOf(false) }
    var genreChoice by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val titleOnBar by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val series = state.series

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            AnimeTopBar(title = if (titleOnBar) series?.title else null, actions = actions)
            // Tinggi tetap supaya isi tidak bergeser saat indikator muncul.
            Box(modifier = Modifier.height(4.dp)) {
                if (state.isRefreshing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Box(modifier = Modifier.weight(1f)) {
                when {
                    state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    series == null -> EmptyState(message = stringResource(R.string.anime_not_found))
                    else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                        item(key = "header") {
                            AnimeHeader(
                                series = series,
                                episodeCount = state.episodes.size,
                                onCover = { coverOpen = true },
                                onToggleFavorite = actions::onToggleFavorite,
                                onOpenSource = actions::onOpenSource,
                                onGenre = { genreChoice = it },
                            )
                        }
                        val error = state.error
                        if (error != null) {
                            item(key = "error") {
                                Text(
                                    text = error,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                )
                            }
                        }
                        // TODO(Batch 8): ganti dengan daftar episode (geser, mode pilih, ikon unduh, tombol play).
                        item(key = "episodes") {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.anime_episodes_header, state.episodes.size),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(R.string.anime_episodes_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (coverOpen && series != null) {
        CoverViewer(
            coverUrl = series.coverUrl,
            title = series.title,
            onClose = { coverOpen = false },
            onSave = actions::onSaveCover,
        )
    }

    genreChoice?.let { genre ->
        AlertDialog(
            onDismissRequest = { genreChoice = null },
            title = { Text(stringResource(R.string.anime_genre_dialog_title, genre)) },
            text = {
                Column {
                    TextButton(onClick = {
                        genreChoice = null
                        actions.onGenre(genre, true)
                    }) { Text(stringResource(R.string.anime_genre_in_library)) }
                    TextButton(onClick = {
                        genreChoice = null
                        actions.onGenre(genre, false)
                    }) { Text(stringResource(R.string.anime_genre_in_source)) }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { genreChoice = null }) { Text(stringResource(R.string.anime_dialog_cancel)) }
            },
        )
    }
}

@Composable
private fun AnimeTopBar(title: String?, actions: AnimeActions) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions::onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.anime_back))
        }
        Text(
            text = title.orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = actions::onOpenDownloadDialog) {
            Icon(Icons.Filled.Download, contentDescription = stringResource(R.string.anime_download))
        }
        IconButton(onClick = actions::onOpenFilter) {
            Icon(Icons.Filled.FilterList, contentDescription = stringResource(R.string.anime_filter))
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.anime_more))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.anime_menu_refresh)) },
                    onClick = {
                        menuOpen = false
                        actions.onRefresh()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.anime_menu_alternatives)) },
                    onClick = {
                        menuOpen = false
                        actions.onAlternatives()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.anime_menu_settings)) },
                    onClick = {
                        menuOpen = false
                        actions.onOpenSettings()
                    },
                )
            }
        }
    }
}

private val previewActions = object : AnimeActions {
    override fun onBack() = Unit
    override fun onRefresh() = Unit
    override fun onToggleFavorite() = Unit
    override fun onOpenSource() = Unit
    override fun onGenre(genre: String, inLibrary: Boolean) = Unit
    override fun onAlternatives() = Unit
    override fun onSaveCover() = Unit
    override fun onOpenDownloadDialog() = Unit
    override fun onOpenFilter() = Unit
    override fun onOpenSettings() = Unit
}

private fun previewSeries() = Series(
    id = SeriesId("demo:sampel"),
    origin = SeriesOrigin.SOURCE,
    sourceId = SourceId("demo"),
    sourceName = "Sumber Demo",
    title = "The Remarried Empress",
    coverUrl = null,
    description = "Seorang permaisuri yang tersisih dari istana diam-diam menyusun rencana untuk merebut kembali kehormatannya.",
    genres = listOf("Drama", "Romantis", "Fantasi"),
    status = SeriesStatus.ONGOING,
    languageTag = "ko",
    languageLabel = "Korea",
    totalEpisodes = 12,
    isFavorite = true,
    folderName = null,
)

@Preview(showBackground = true, name = "Halaman anime")
@Composable
private fun AnimeScreenPreview() {
    YomiTheme(display = DisplaySettings()) {
        AnimeScreen(state = AnimeUiState(series = previewSeries()), actions = previewActions)
    }
}

@Preview(showBackground = true, name = "Tidak ditemukan")
@Composable
private fun AnimeScreenNotFoundPreview() {
    YomiTheme(display = DisplaySettings()) {
        AnimeScreen(state = AnimeUiState(), actions = previewActions)
    }
}
