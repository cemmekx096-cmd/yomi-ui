// path: app/src/main/java/id/yomi/app/ui/anime/EpisodeRow.kt
package id.yomi.app.ui.anime

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.yomi.app.R
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.Episode
import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.EpisodeListOptions
import id.yomi.app.contract.SeriesId
import id.yomi.app.ui.theme.YomiTheme

private val ThumbnailWidth = 96.dp
private const val WATCHED_ALPHA = 0.6f

/**
 * Satu baris episode. Episode yang sudah ditonton tampil redup; yang sedang dipilih diberi warna.
 * Ketuk membuka (atau memilih bila mode pilih aktif), tekan lama memilih. Latar baris sengaja opaque
 * supaya latar geser di belakangnya tidak tembus.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EpisodeRow(
    episode: Episode,
    options: EpisodeListOptions,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDownloadAction: (EpisodeDownloadAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val contentAlpha = if (episode.isWatched) WATCHED_ALPHA else 1f
    val rowColor = if (isSelected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.background
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowColor)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .semantics { selected = isSelected }
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (options.showThumbnail) {
            Thumbnail(url = episode.thumbnailUrl, modifier = Modifier.alpha(contentAlpha))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .alpha(contentAlpha),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            EpisodeTexts(episode = episode, options = options)
        }
        EpisodeDownloadIndicator(episode = episode, onAction = onDownloadAction)
    }
}

@Composable
private fun EpisodeTexts(episode: Episode, options: EpisodeListOptions) {
    val numberLabel = stringResource(R.string.anime_episode_number, formatEpisodeNumber(episode.number))
    val showTitle = showsEpisodeTitle(episode, options.displayMode)

    Row(verticalAlignment = Alignment.CenterVertically) {
        if (episode.isBookmarked) {
            Icon(
                imageVector = Icons.Filled.Bookmark,
                contentDescription = stringResource(R.string.anime_episode_bookmarked),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = if (showTitle) episode.title.orEmpty() else numberLabel,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (showTitle) {
        Text(
            text = numberLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val summary = episode.summary
    if (options.showSummary && !summary.isNullOrBlank()) {
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    val progress = episodeProgress(episode)
    if (progress != null) {
        val label = if (progress.duration != null) {
            stringResource(R.string.anime_episode_progress, progress.position, progress.duration)
        } else {
            stringResource(R.string.anime_episode_progress_no_total, progress.position)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun Thumbnail(url: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(ThumbnailWidth)
            .aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun previewEpisode(
    number: Int,
    watched: Boolean = false,
    bookmarked: Boolean = false,
    position: Long = 0L,
    state: EpisodeDownloadState = EpisodeDownloadState.NONE,
    percent: Int = 0,
    title: String? = "Pertemuan di balkon istana",
    summary: String? = "Ringkasan singkat episode untuk uji tampilan baris.",
) = Episode(
    id = EpisodeId("demo:sampel#$number"),
    seriesId = SeriesId("demo:sampel"),
    number = number.toFloat(),
    title = title,
    uploadedAtMillis = null,
    summary = summary,
    thumbnailUrl = null,
    isWatched = watched,
    isBookmarked = bookmarked,
    watchedPositionMs = position,
    durationMs = 3_614_000L,
    downloadState = state,
    downloadPercent = percent,
    localUri = null,
)

@Preview(showBackground = true, name = "Baris episode")
@Composable
private fun EpisodeRowPreview() {
    YomiTheme(display = DisplaySettings()) {
        Column {
            EpisodeRow(
                episode = previewEpisode(1, watched = true, state = EpisodeDownloadState.COMPLETED),
                options = EpisodeListOptions(),
                isSelected = false,
                onClick = {},
                onLongClick = {},
                onDownloadAction = {},
            )
            EpisodeRow(
                episode = previewEpisode(2, bookmarked = true, position = 1_455_000L, state = EpisodeDownloadState.DOWNLOADING, percent = 45),
                options = EpisodeListOptions(),
                isSelected = true,
                onClick = {},
                onLongClick = {},
                onDownloadAction = {},
            )
            EpisodeRow(
                episode = previewEpisode(3, title = null, summary = null, state = EpisodeDownloadState.PAUSED, percent = 60),
                options = EpisodeListOptions(showThumbnail = false, showSummary = false),
                isSelected = false,
                onClick = {},
                onLongClick = {},
                onDownloadAction = {},
            )
        }
    }
}
