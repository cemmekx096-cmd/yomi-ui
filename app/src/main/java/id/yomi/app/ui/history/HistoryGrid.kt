// path: app/src/main/java/id/yomi/app/ui/history/HistoryGrid.kt
package id.yomi.app.ui.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.DatedGroup
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.PosterBadges
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesSummary
import id.yomi.app.contract.SourceId
import id.yomi.app.ui.component.PosterCard
import id.yomi.app.ui.component.dateLabel
import id.yomi.app.ui.component.formatDay
import id.yomi.app.ui.theme.YomiTheme
import java.util.TimeZone

private const val SELECTED_SCRIM_ALPHA = 0.28f

/**
 * Grid poster Riwayat per tanggal, sama seperti Diperbarui tetapi dengan mode pilih. Ketuk = buka
 * (atau pilih bila mode pilih aktif), tekan lama = pilih. [contentPadding] bawah dibesarkan pemanggil
 * supaya baris terakhir tidak tertutup tombol Lanjut.
 */
@Composable
fun HistoryGrid(
    groups: List<DatedGroup<SeriesSummary>>,
    selected: Set<SeriesId>,
    onOpen: (SeriesId) -> Unit,
    onToggleSelect: (SeriesId) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 4,
    relativeDates: Boolean = true,
    datePattern: String? = null,
    contentPadding: PaddingValues = PaddingValues(12.dp),
) {
    val todayText = stringResource(R.string.date_today)
    val yesterdayText = stringResource(R.string.date_yesterday)
    val now = remember(groups) { System.currentTimeMillis() }
    val zoneOffset = remember(now) { TimeZone.getDefault().getOffset(now).toLong() }
    val selecting = selected.isNotEmpty()

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        groups.filter { it.items.isNotEmpty() }.forEach { group ->
            item(key = "header:${group.dayStartMillis}", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = dateLabel(
                        dayStartMillis = group.dayStartMillis,
                        nowMillis = now,
                        zoneOffsetMillis = zoneOffset,
                        relative = relativeDates,
                        todayText = todayText,
                        yesterdayText = yesterdayText,
                        format = { formatDay(it, datePattern) },
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                )
            }
            items(group.items, key = { "${group.dayStartMillis}:${it.id.value}" }) { series ->
                HistoryPoster(
                    series = series,
                    isSelected = series.id in selected,
                    onClick = { if (selecting) onToggleSelect(series.id) else onOpen(series.id) },
                    onLongClick = { onToggleSelect(series.id) },
                )
            }
        }
    }
}

/**
 * Poster dengan penutup yang menangani ketuk dan tekan lama. Poster di bawahnya hanya untuk tampilan
 * (kartu yang sama dengan layar lain), jadi ketukannya tidak dipakai. Yang terpilih diberi warna dan tanda centang.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryPoster(
    series: SeriesSummary,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val shape = MaterialTheme.shapes.medium
    Box {
        PosterCard(series = series, onClick = {}, showNewEpisodeBadge = false)
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = SELECTED_SCRIM_ALPHA) else Color.Transparent,
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    },
                )
                .semantics { selected = isSelected },
        )
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                // Dekoratif: status dipilih sudah dibacakan lewat semantik penutup.
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private fun sample(index: Int) = SeriesSummary(
    id = SeriesId("demo:$index"),
    sourceId = SourceId("demo"),
    title = "Judul uji nomor $index",
    coverUrl = null,
    badges = PosterBadges(isFavorite = index % 2 == 0),
)

@Preview(showBackground = true, name = "Riwayat, ada yang dipilih")
@Composable
private fun HistoryGridPreview() {
    val groups = listOf(
        DatedGroup(System.currentTimeMillis(), (1..4).map { sample(it) }),
        DatedGroup(System.currentTimeMillis() - 86_400_000L, (5..7).map { sample(it) }),
    )
    YomiTheme(display = DisplaySettings()) {
        HistoryGrid(
            groups = groups,
            selected = setOf(SeriesId("demo:2"), SeriesId("demo:6")),
            onOpen = {},
            onToggleSelect = {},
        )
    }
}
