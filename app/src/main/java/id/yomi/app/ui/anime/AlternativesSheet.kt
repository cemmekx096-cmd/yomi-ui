// path: app/src/main/java/id/yomi/app/ui/anime/AlternativesSheet.kt
package id.yomi.app.ui.anime

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.yomi.app.R
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.SeriesId
import id.yomi.app.ui.component.EmptyState
import id.yomi.app.ui.component.ErrorState
import id.yomi.app.ui.theme.YomiTheme

private val PosterWidth = 56.dp

/**
 * Lembar Alternatif: judul yang sama di sumber lain. Selama mencari tampil indikator, bila tidak ada hasil
 * tampil keterangan kosong, bila gagal tampil galat dengan "Coba lagi". Ketuk satu baris memilihnya.
 * Stateless; yang membuka dan menutup lembar adalah penyambung.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlternativesSheet(
    state: AlternativesState,
    onSelect: (SeriesId) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.anime_alternatives_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Text(
                text = stringResource(R.string.anime_alternatives_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp),
            )
            when (state) {
                AlternativesState.Loading -> LoadingBody()
                is AlternativesState.Failed -> ErrorState(
                    message = state.message,
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                )
                is AlternativesState.Loaded -> if (state.items.isEmpty()) {
                    EmptyState(
                        message = stringResource(R.string.anime_alternatives_empty),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        state.items.forEach { item -> AlternativeRow(item = item, onClick = { onSelect(item.id) }) }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp).navigationBarsPadding())
        }
    }
}

@Composable
private fun LoadingBody() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator(modifier = Modifier.width(28.dp).height(28.dp), strokeWidth = 3.dp)
        Text(
            text = stringResource(R.string.anime_alternatives_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AlternativeRow(item: AlternativeItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Poster(item = item)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.sourceName != null) {
                Text(
                    text = item.sourceName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (item.subtitle != null) {
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Poster kecil 2:3. Tanpa gambar, tampil huruf pertama judul di atas kotak netral. */
@Composable
private fun Poster(item: AlternativeItem) {
    Box(
        modifier = Modifier
            .width(PosterWidth)
            .aspectRatio(2f / 3f)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val cover = item.coverUrl
        if (cover != null) {
            // Dekoratif: judul sudah dibacakan oleh teks baris.
            AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = item.title.take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun previewItems() = listOf(
    AlternativeItem(SeriesId("demo:a"), "Perfect Crown", null, "Sumber Demo", "Drama, Romantis, Kerajaan"),
    AlternativeItem(SeriesId("demo:b"), "The Remarried Empress", null, "Sumber Cadangan", null),
)

@Preview(showBackground = true, name = "Alternatif terisi")
@Composable
private fun AlternativesSheetLoadedPreview() {
    YomiTheme(display = DisplaySettings()) {
        AlternativesSheet(state = AlternativesState.Loaded(previewItems()), onSelect = {}, onRetry = {}, onDismiss = {})
    }
}

@Preview(showBackground = true, name = "Alternatif memuat")
@Composable
private fun AlternativesSheetLoadingPreview() {
    YomiTheme(display = DisplaySettings()) {
        AlternativesSheet(state = AlternativesState.Loading, onSelect = {}, onRetry = {}, onDismiss = {})
    }
}

@Preview(showBackground = true, name = "Alternatif kosong dan gagal")
@Composable
private fun AlternativesSheetEmptyPreview() {
    YomiTheme(display = DisplaySettings()) {
        AlternativesSheet(state = AlternativesState.Loaded(emptyList()), onSelect = {}, onRetry = {}, onDismiss = {})
    }
}
