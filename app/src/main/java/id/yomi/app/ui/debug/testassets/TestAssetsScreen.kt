package id.yomi.app.ui.debug.testassets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.yomi.app.R

/** Layar debug: menampilkan hasil unduhan aset uji dan judul palsu. Stateless. */
@Composable
fun TestAssetsScreen(
    state: TestAssetsUiState,
    actions: TestAssetsActions,
    modifier: Modifier = Modifier,
) {
    val index = state.index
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
                    text = stringResource(R.string.assets_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            when {
                state.isLoading -> Message(stringResource(R.string.assets_loading))
                error != null -> Message(errorText(error))
                index != null -> AssetsContent(index)
            }
        }
    }
}

@Composable
private fun errorText(error: TestAssetsError): String = when (error) {
    TestAssetsError.NotDownloaded -> stringResource(R.string.assets_not_downloaded)
    is TestAssetsError.Unreadable -> stringResource(R.string.assets_unreadable, error.detail)
}

@Composable
private fun Message(text: String) {
    Box(modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun AssetsContent(index: TestAssetIndex) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SummaryCard(index) }

        item { SectionTitle(stringResource(R.string.assets_series_title)) }
        items(index.series, key = { AssetRowKeys.series(it.id) }) { series ->
            SeriesRow(series = series, poster = index.posterOf(series))
        }

        item { SectionTitle(stringResource(R.string.assets_videos_title)) }
        items(index.videos, key = { AssetRowKeys.video(it.id) }) { video -> VideoRow(video) }

        item { SectionTitle(stringResource(R.string.assets_posters_title)) }
        items(index.posters, key = { AssetRowKeys.poster(it.id) }) { poster -> PosterRow(poster) }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SummaryCard(index: TestAssetIndex) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.assets_summary_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(stringResource(R.string.assets_summary_posters, index.postersOk, index.posters.size))
            Text(
                stringResource(
                    R.string.assets_summary_videos,
                    index.videosBundled,
                    index.videosStream,
                    index.videosFailed,
                ),
            )
            Text(stringResource(R.string.assets_summary_size, formatBytes(index.bundledBytes)))
            Text(stringResource(R.string.assets_summary_episodes, index.totalEpisodes))
            Text(
                text = stringResource(R.string.assets_summary_generated, index.generatedAt),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun SeriesRow(series: TestSeries, poster: TestPoster?) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PosterThumb(poster = poster, description = series.title)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = series.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = series.genres.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    R.string.assets_series_meta,
                    series.episodeCount,
                    series.status,
                    series.languageLabel ?: "-",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val favorite = if (series.isFavorite) stringResource(R.string.assets_favorite) else null
            val demo = stringResource(
                R.string.assets_series_demo,
                series.watchedEpisodes,
                series.newEpisodeCount,
                series.downloadedEpisodes,
            )
            Text(
                text = listOfNotNull(favorite, demo).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PosterThumb(poster: TestPoster?, description: String?) {
    val boxModifier = Modifier
        .size(width = 72.dp, height = 108.dp)
        .clip(RoundedCornerShape(8.dp))
    if (poster != null && poster.assetPath != null && poster.status == AssetStatus.OK) {
        AsyncImage(
            model = "file:///android_asset/${TestAssetsLoader.ROOT}/${poster.assetPath}",
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = boxModifier,
        )
    } else {
        Box(
            modifier = boxModifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "?", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun statusLabel(status: AssetStatus): String = when (status) {
    AssetStatus.OK -> stringResource(R.string.assets_status_ok)
    AssetStatus.FAILED -> stringResource(R.string.assets_status_failed)
    AssetStatus.STREAM_ONLY -> stringResource(R.string.assets_status_stream)
}

private fun sizeLabel(bytes: Long): String = if (bytes <= 0) "-" else formatBytes(bytes)

@Composable
private fun VideoRow(video: TestVideo) {
    val kind = when (video.kind) {
        TestVideoKind.MP4 -> stringResource(R.string.assets_kind_mp4)
        TestVideoKind.HLS -> stringResource(R.string.assets_kind_hls)
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = video.label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(
                R.string.assets_video_meta,
                kind,
                statusLabel(video.status),
                sizeLabel(video.sizeBytes),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (video.status == AssetStatus.FAILED && video.note != null) {
            Text(
                text = video.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun PosterRow(poster: TestPoster) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = poster.title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(
                R.string.assets_poster_meta,
                statusLabel(poster.status),
                sizeLabel(poster.sizeBytes),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (poster.note != null) {
            Text(
                text = poster.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

// ---- Preview ----

private val previewIndex = TestAssetIndex(
    generatedAt = "2026-12-02T10:30Z",
    posters = listOf(
        TestPoster("remarried-empress", "The Remarried Empress", "posters/remarried-empress.jpg", 180_000, AssetStatus.OK),
        TestPoster(
            "shrouding-the-heavens",
            "Shrouding The Heavens",
            null,
            0,
            AssetStatus.FAILED,
            "server membalas HTTP 400",
        ),
    ),
    videos = listOf(
        TestVideo("bbb-30mb", "Big Buck Bunny 360p (30 MB)", TestVideoKind.MP4, "https://example.com/a.mp4", null, 0, AssetStatus.STREAM_ONLY),
        TestVideo("w3schools-bbb", "W3Schools Big Buck Bunny", TestVideoKind.MP4, "https://example.com/b.mp4", "videos/w3schools-bbb.mp4", 788_000, AssetStatus.OK),
        TestVideo("apple-hls", "Apple BipBop (HLS)", TestVideoKind.HLS, "https://example.com/c.m3u8", null, 0, AssetStatus.STREAM_ONLY),
    ),
    series = listOf(
        TestSeries(
            id = "remarried-empress",
            title = "The Remarried Empress",
            posterId = "remarried-empress",
            description = "Sinopsis palsu.",
            genres = listOf("Drama", "Romantis", "Fantasi"),
            status = "ONGOING",
            languageTag = "ko",
            languageLabel = "Korea",
            episodeCount = 12,
            isFavorite = true,
            watchedEpisodes = 5,
            newEpisodeCount = 2,
            downloadedEpisodes = 3,
        ),
    ),
)

@Preview(showBackground = true, name = "Berisi")
@Composable
private fun TestAssetsScreenPreview() {
    MaterialTheme {
        TestAssetsScreen(
            state = TestAssetsUiState(index = previewIndex),
            actions = object : TestAssetsActions {
                override fun onBack() = Unit
            },
        )
    }
}

@Preview(showBackground = true, name = "Belum diunduh")
@Composable
private fun TestAssetsScreenEmptyPreview() {
    MaterialTheme {
        TestAssetsScreen(
            state = TestAssetsUiState(error = TestAssetsError.NotDownloaded),
            actions = object : TestAssetsActions {
                override fun onBack() = Unit
            },
        )
    }
}
