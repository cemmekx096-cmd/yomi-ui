// path: app/src/main/java/id/yomi/app/ui/anime/AnimeHeader.kt
package id.yomi.app.ui.anime

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.yomi.app.R
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.Series
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesOrigin
import id.yomi.app.contract.SeriesStatus
import id.yomi.app.contract.SourceId
import id.yomi.app.ui.theme.YomiTheme

/**
 * Header halaman anime: poster (ketuk memperbesar), judul, tombol Disukai, kolom info
 * (Sumber, Terjemahan, Status, Episode), deskripsi yang bisa dibuka-tutup, dan tag genre.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimeHeader(
    series: Series,
    episodeCount: Int,
    onCover: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenSource: () -> Unit,
    onGenre: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Cover(series = series, onClick = onCover)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = series.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                FavoriteButton(favorite = series.isFavorite, onClick = onToggleFavorite)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            visibleInfoKinds(series).forEach { kind ->
                when (kind) {
                    AnimeInfoKind.SOURCE -> InfoColumn(
                        label = stringResource(R.string.anime_info_source),
                        value = series.sourceName ?: stringResource(R.string.anime_source_local),
                        onClick = if (canOpenSource(series)) onOpenSource else null,
                        modifier = Modifier.weight(1f),
                    )
                    AnimeInfoKind.TRANSLATION -> InfoColumn(
                        label = stringResource(R.string.anime_info_translation),
                        value = series.languageLabel.orEmpty(),
                        modifier = Modifier.weight(1f),
                    )
                    AnimeInfoKind.STATUS -> InfoColumn(
                        label = stringResource(R.string.anime_info_status),
                        value = statusLabel(series.status),
                        modifier = Modifier.weight(1f),
                    )
                    AnimeInfoKind.EPISODES -> InfoColumn(
                        label = stringResource(R.string.anime_info_episodes),
                        value = episodeCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Description(series = series)

        if (series.genres.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                series.genres.forEach { genre ->
                    SuggestionChip(onClick = { onGenre(genre) }, label = { Text(genre) })
                }
            }
        }
    }
}

@Composable
private fun Cover(series: Series, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(120.dp)
            .aspectRatio(2f / 3f)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClickLabel = stringResource(R.string.anime_cover_open), onClick = onClick),
    ) {
        val cover = series.coverUrl
        if (cover != null) {
            AsyncImage(
                model = cover,
                contentDescription = series.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = series.title.take(1).uppercase(),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun FavoriteButton(favorite: Boolean, onClick: () -> Unit) {
    if (favorite) {
        FilledTonalButton(onClick = onClick) {
            Icon(Icons.Filled.Favorite, contentDescription = null)
            Text(stringResource(R.string.anime_favorite_on), modifier = Modifier.padding(start = 8.dp))
        }
    } else {
        OutlinedButton(onClick = onClick) {
            Icon(Icons.Filled.FavoriteBorder, contentDescription = null)
            Text(stringResource(R.string.anime_favorite_add), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun InfoColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val clickable = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(
        modifier = modifier
            .then(clickable)
            .heightIn(min = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Description(series: Series) {
    val description = series.description?.trim().orEmpty()
    var expanded by rememberSaveable(series.id.value) { mutableStateOf(false) }
    if (description.isEmpty()) {
        Text(
            text = stringResource(R.string.anime_description_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis,
            )
            if (descriptionNeedsToggle(description)) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(stringResource(if (expanded) R.string.anime_description_less else R.string.anime_description_more))
                }
            }
        }
    }
}

@Composable
private fun statusLabel(status: SeriesStatus): String = when (status) {
    SeriesStatus.ONGOING -> stringResource(R.string.anime_status_ongoing)
    SeriesStatus.COMPLETED -> stringResource(R.string.anime_status_completed)
    SeriesStatus.ON_HIATUS -> stringResource(R.string.anime_status_hiatus)
    SeriesStatus.UNKNOWN -> ""
}

private fun sampleSeries(favorite: Boolean) = Series(
    id = SeriesId("demo:sampel"),
    origin = SeriesOrigin.SOURCE,
    sourceId = SourceId("demo"),
    sourceName = "Sumber Demo",
    title = "The Remarried Empress",
    coverUrl = null,
    description = "Seorang permaisuri yang tersisih dari istana diam-diam menyusun rencana untuk merebut kembali kehormatannya. " +
        "Intrik kerajaan, kontrak rahasia, dan seorang pangeran yang sulit ditebak membuat setiap episode penuh kejutan.",
    genres = listOf("Drama", "Romantis", "Fantasi", "Intrik Istana"),
    status = SeriesStatus.ONGOING,
    languageTag = "ko",
    languageLabel = "Korea",
    totalEpisodes = 12,
    isFavorite = favorite,
    folderName = null,
)

@Preview(showBackground = true, name = "Header")
@Composable
private fun AnimeHeaderPreview() {
    YomiTheme(display = DisplaySettings()) {
        AnimeHeader(
            series = sampleSeries(favorite = true),
            episodeCount = 12,
            onCover = {},
            onToggleFavorite = {},
            onOpenSource = {},
            onGenre = {},
        )
    }
}

@Preview(showBackground = true, name = "Header belum disukai")
@Composable
private fun AnimeHeaderNotFavoritePreview() {
    YomiTheme(display = DisplaySettings()) {
        AnimeHeader(
            series = sampleSeries(favorite = false),
            episodeCount = 12,
            onCover = {},
            onToggleFavorite = {},
            onOpenSource = {},
            onGenre = {},
        )
    }
}
