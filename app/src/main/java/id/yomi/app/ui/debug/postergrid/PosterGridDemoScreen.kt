package id.yomi.app.ui.debug.postergrid

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.PosterBadges
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesSummary
import id.yomi.app.contract.SourceId
import id.yomi.app.ui.component.EmptyState
import id.yomi.app.ui.component.LoadingPosterGrid
import id.yomi.app.ui.component.PosterGrid
import id.yomi.app.ui.debug.testassets.TestAssetsError
import id.yomi.app.ui.theme.YomiTheme

/** Layar uji grid poster: memeriksa kartu poster, lencana, dan keadaan memuat atau kosong. */
@Composable
fun PosterGridDemoScreen(
    state: PosterGridDemoUiState,
    actions: PosterGridDemoActions,
    modifier: Modifier = Modifier,
) {
    val error = state.error
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = actions::onBack) {
                    Text(stringResource(R.string.assets_back))
                }
                Text(
                    text = stringResource(R.string.grid_demo_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.showHeart,
                    onClick = { actions.onShowHeart(!state.showHeart) },
                    label = { Text(stringResource(R.string.grid_demo_heart)) },
                )
                FilterChip(
                    selected = state.showNewBadge,
                    onClick = { actions.onShowNewBadge(!state.showNewBadge) },
                    label = { Text(stringResource(R.string.grid_demo_new)) },
                )
                FilterChip(
                    selected = state.showDownloadedCount,
                    onClick = { actions.onShowDownloadedCount(!state.showDownloadedCount) },
                    label = { Text(stringResource(R.string.grid_demo_downloaded)) },
                )
            }
            val selected = state.selectedTitle
            if (selected != null) {
                Text(
                    text = stringResource(R.string.grid_demo_selected, selected),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            when {
                state.isLoading -> LoadingPosterGrid(modifier = Modifier.weight(1f))
                error != null -> EmptyState(message = errorMessage(error))
                state.items.isEmpty() -> EmptyState(message = stringResource(R.string.grid_demo_empty))
                else -> PosterGrid(
                    items = state.items,
                    onSeries = actions::onSeries,
                    showHeart = state.showHeart,
                    showNewEpisodeBadge = state.showNewBadge,
                    showDownloadedCount = state.showDownloadedCount,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun errorMessage(error: TestAssetsError): String = when (error) {
    TestAssetsError.NotDownloaded -> stringResource(R.string.assets_not_downloaded)
    is TestAssetsError.Unreadable -> stringResource(R.string.assets_unreadable, error.detail)
}

private val previewActions = object : PosterGridDemoActions {
    override fun onBack() = Unit
    override fun onShowHeart(enabled: Boolean) = Unit
    override fun onShowNewBadge(enabled: Boolean) = Unit
    override fun onShowDownloadedCount(enabled: Boolean) = Unit
    override fun onSeries(id: SeriesId) = Unit
}

private fun previewItem(index: Int, badges: PosterBadges) = SeriesSummary(
    id = SeriesId("demo:$index"),
    sourceId = SourceId("demo"),
    title = "Judul uji nomor $index yang agak panjang",
    coverUrl = null,
    badges = badges,
)

@Preview(showBackground = true, name = "Berisi")
@Composable
private fun PosterGridDemoPreview() {
    YomiTheme(display = DisplaySettings()) {
        PosterGridDemoScreen(
            state = PosterGridDemoUiState(
                items = listOf(
                    previewItem(1, PosterBadges(isFavorite = true, newEpisodeCount = 2, watchedPercent = 41)),
                    previewItem(2, PosterBadges(isCompleted = true, watchedPercent = 100)),
                    previewItem(3, PosterBadges()),
                    previewItem(4, PosterBadges(downloadedEpisodeCount = 3)),
                ),
                showHeart = true,
            ),
            actions = previewActions,
        )
    }
}

@Preview(showBackground = true, name = "Memuat")
@Composable
private fun PosterGridDemoLoadingPreview() {
    YomiTheme(display = DisplaySettings()) {
        PosterGridDemoScreen(state = PosterGridDemoUiState(isLoading = true), actions = previewActions)
    }
}
