// path: app/src/main/java/id/yomi/app/ui/history/HistoryScreen.kt
package id.yomi.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.DatedGroup
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.PosterBadges
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesSummary
import id.yomi.app.contract.SourceId
import id.yomi.app.ui.component.EmptyState
import id.yomi.app.ui.component.ErrorState
import id.yomi.app.ui.component.LoadingPosterGrid
import id.yomi.app.ui.theme.YomiTheme

/** Ruang di bawah grid supaya baris poster terakhir tidak tertutup tombol Lanjut. */
private val GridBottomClearance = 88.dp

/**
 * Layar Riwayat: judul yang pernah ditonton per tanggal, tombol Lanjut melayang, dan mode pilih (tekan lama).
 * Di luar mode pilih, titik tiga berisi "Hapus semua riwayat"; di mode pilih, bilah atas berisi tutup,
 * jumlah, bagikan, hapus, dan titik tiga (pilih semua, balik pilihan). Menghapus selalu meminta konfirmasi.
 * Stateless selain status dialog konfirmasi. Padding dari cangkang dipasang pemanggil lewat [modifier].
 */
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    actions: HistoryActions,
    modifier: Modifier = Modifier,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var confirmClearAll by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (state.isSelecting) {
                SelectionBar(
                    count = state.selected.size,
                    actions = actions,
                    onDelete = { confirmDelete = true },
                )
            } else {
                TitleBar(canClear = !state.isEmpty, onClearAll = { confirmClearAll = true })
            }
            Box(modifier = Modifier.weight(1f)) {
                HistoryContent(state = state, actions = actions)
            }
        }
        if (!state.isSelecting && state.continueTarget != null) {
            ExtendedFloatingActionButton(
                onClick = actions::onContinue,
                icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                text = { Text(stringResource(R.string.history_continue)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_delete_body, state.selected.size)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    actions.onDeleteSelected()
                }) { Text(stringResource(R.string.history_delete_yes)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.history_cancel)) }
            },
        )
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text(stringResource(R.string.history_clear_title)) },
            text = { Text(stringResource(R.string.history_clear_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearAll = false
                    actions.onClearAll()
                }) { Text(stringResource(R.string.history_clear_yes)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) { Text(stringResource(R.string.history_cancel)) }
            },
        )
    }
}

@Composable
private fun HistoryContent(state: HistoryUiState, actions: HistoryActions) {
    val error = state.error
    when {
        state.isLoading -> LoadingPosterGrid(modifier = Modifier.fillMaxSize())
        error != null && state.isEmpty -> ErrorState(message = error, onRetry = actions::onRetry)
        state.isEmpty -> EmptyState(message = stringResource(R.string.history_empty))
        else -> Column(modifier = Modifier.fillMaxSize()) {
            if (error != null) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            HistoryGrid(
                groups = state.groups,
                selected = state.selected,
                onOpen = actions::onSeries,
                onToggleSelect = actions::onToggleSelect,
                modifier = Modifier.weight(1f),
                relativeDates = state.relativeDates,
                datePattern = state.datePattern,
                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = GridBottomClearance),
            )
        }
    }
}

/** Bilah judul di luar mode pilih; titik tiga berisi "Hapus semua riwayat". */
@Composable
private fun TitleBar(canClear: Boolean, onClearAll: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.tab_history),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.history_menu))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.history_menu_clear_all)) },
                    enabled = canClear,
                    onClick = {
                        menuOpen = false
                        onClearAll()
                    },
                )
            }
        }
    }
}

/** Bilah mode pilih: tutup (X), jumlah terpilih, bagikan, hapus, dan titik tiga. */
@Composable
private fun SelectionBar(count: Int, actions: HistoryActions, onDelete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions::onClearSelection) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.history_selection_close))
        }
        Text(
            text = stringResource(R.string.history_selected_count, count),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = actions::onShareSelected) {
            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.history_share))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.history_delete))
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.history_menu))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.history_select_all)) },
                    onClick = {
                        menuOpen = false
                        actions.onSelectAll()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.history_invert)) },
                    onClick = {
                        menuOpen = false
                        actions.onInvertSelection()
                    },
                )
            }
        }
    }
}

private val previewActions = object : HistoryActions {
    override fun onSeries(id: SeriesId) = Unit
    override fun onToggleSelect(id: SeriesId) = Unit
    override fun onClearSelection() = Unit
    override fun onDeleteSelected() = Unit
    override fun onShareSelected() = Unit
    override fun onContinue() = Unit
}

private fun sample(index: Int) = SeriesSummary(
    id = SeriesId("demo:$index"),
    sourceId = SourceId("demo"),
    title = "Judul uji nomor $index",
    coverUrl = null,
    badges = PosterBadges(isFavorite = index % 2 == 0),
)

private fun previewGroups() = listOf(
    DatedGroup(System.currentTimeMillis(), (1..4).map { sample(it) }),
    DatedGroup(System.currentTimeMillis() - 86_400_000L, (5..8).map { sample(it) }),
)

@Preview(showBackground = true, name = "Riwayat")
@Composable
private fun HistoryScreenPreview() {
    YomiTheme(display = DisplaySettings()) {
        HistoryScreen(
            state = HistoryUiState(groups = previewGroups(), continueTarget = SeriesId("demo:1")),
            actions = previewActions,
        )
    }
}

@Preview(showBackground = true, name = "Riwayat mode pilih")
@Composable
private fun HistoryScreenSelectingPreview() {
    YomiTheme(display = DisplaySettings()) {
        HistoryScreen(
            state = HistoryUiState(
                groups = previewGroups(),
                selected = setOf(SeriesId("demo:2"), SeriesId("demo:6")),
                continueTarget = SeriesId("demo:1"),
            ),
            actions = previewActions,
        )
    }
}

@Preview(showBackground = true, name = "Riwayat kosong")
@Composable
private fun HistoryScreenEmptyPreview() {
    YomiTheme(display = DisplaySettings()) {
        HistoryScreen(state = HistoryUiState(), actions = previewActions)
    }
}
