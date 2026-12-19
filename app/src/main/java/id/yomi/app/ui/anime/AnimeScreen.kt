// path: app/src/main/java/id/yomi/app/ui/anime/AnimeScreen.kt
package id.yomi.app.ui.anime

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.Episode
import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.ResumeLabel
import id.yomi.app.contract.ResumeTarget
import id.yomi.app.contract.Series
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SeriesOrigin
import id.yomi.app.contract.SeriesStatus
import id.yomi.app.contract.SourceId
import id.yomi.app.ui.component.EmptyState
import id.yomi.app.ui.theme.YomiTheme

private val TopBarHeight = 56.dp

/** Jarak gulir sampai bilah atas berubah dari transparan menjadi solid. */
private val TopBarFadeDistance = 160.dp

/** Ruang kosong di bawah daftar supaya baris terakhir tidak tertutup tombol Mulai/Lanjut atau bilah aksi. */
private val BottomClearance = 88.dp
private const val TITLE_VISIBLE_ALPHA = 0.95f

/**
 * Halaman anime: bilah atas transparan di atas latar poster (menjadi solid dan menampilkan judul saat
 * tergulir), header, lalu daftar episode. Tombol Mulai/Lanjut/Tonton ulang melayang di kanan bawah dan
 * mengecil menjadi ikon saat digulir. Tekan lama sebuah episode masuk mode pilih: bilah atas dan bilah
 * aksi bawah menggantikan tampilan biasa, dan tombol Kembali keluar dari mode pilih lebih dulu.
 * Stateless; dialog genre dan poster penuh adalah keadaan sementara layar.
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
    val fadeDistancePx = with(LocalDensity.current) { TopBarFadeDistance.toPx() }
    val barAlpha by remember(fadeDistancePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / fadeDistancePx).coerceIn(0f, 1f)
            }
        }
    }
    val series = state.series
    val resume = state.resume
    val selectionActive = state.selected.isNotEmpty()
    val selection = remember(state.episodes, state.selected) { selectionInfo(state.episodes, state.selected) }
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Tombol Kembali sistem menutup mode pilih dulu, baru meninggalkan halaman.
    BackHandler(enabled = selectionActive) { actions.onClearSelection() }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                series == null -> EmptyState(
                    message = stringResource(R.string.anime_not_found),
                    modifier = Modifier.align(Alignment.Center),
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomInset + BottomClearance),
                ) {
                    item(key = "header") {
                        AnimeHeader(
                            series = series,
                            episodeCount = state.totalEpisodeCount,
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
                    episodeItems(state = state, actions = actions)
                }
            }

            // Bilah atas melayang di atas isi. Indikator muat ulang menempel tepat di bawahnya.
            Column(modifier = Modifier.align(Alignment.TopCenter)) {
                if (selectionActive) {
                    EpisodeSelectionTopBar(
                        count = selection.count,
                        onClose = actions::onClearSelection,
                        onSelectAll = actions::onSelectAll,
                        onInvert = actions::onInvertSelection,
                    )
                } else {
                    AnimeTopBar(
                        title = if (barAlpha > TITLE_VISIBLE_ALPHA) series?.title else null,
                        backgroundAlpha = barAlpha,
                        actions = actions,
                    )
                }
                if (state.isRefreshing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            if (series != null && selectionActive) {
                EpisodeSelectionActionBar(
                    info = selection,
                    actions = actions,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            // Hanya tampil di luar mode pilih dan bila ada episode yang bisa diputar.
            // Mengecil jadi ikon saat bilah atas sudah solid (daftar tergulir).
            if (series != null && !selectionActive && resume?.episodeId != null) {
                ResumeButton(
                    label = resume.label,
                    expanded = barAlpha <= TITLE_VISIBLE_ALPHA,
                    onClick = actions::onResume,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(16.dp),
                )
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
private fun ResumeButton(
    label: ResumeLabel,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = stringResource(resumeLabelRes(label))
    ExtendedFloatingActionButton(
        onClick = onClick,
        expanded = expanded,
        // Saat mengecil hanya ikon yang terlihat, jadi ikon perlu deskripsi untuk pembaca layar.
        icon = { Icon(Icons.Filled.PlayArrow, contentDescription = if (expanded) null else text) },
        text = { Text(text) },
        modifier = modifier,
    )
}

@StringRes
private fun resumeLabelRes(label: ResumeLabel): Int = when (label) {
    ResumeLabel.START -> R.string.anime_resume_start
    ResumeLabel.CONTINUE -> R.string.anime_resume_continue
    ResumeLabel.REWATCH -> R.string.anime_resume_rewatch
}

/** Bilah atas: transparan di atas poster, lalu solid (dengan judul) setelah tergulir. */
@Composable
private fun AnimeTopBar(
    title: String?,
    backgroundAlpha: Float,
    actions: AnimeActions,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = backgroundAlpha))
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(TopBarHeight)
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
    totalEpisodes = 7,
    isFavorite = true,
    folderName = null,
)

private fun previewEpisode(
    number: Int,
    watched: Boolean = false,
    bookmarked: Boolean = false,
    position: Long = 0L,
    state: EpisodeDownloadState = EpisodeDownloadState.NONE,
    percent: Int = 0,
) = Episode(
    id = EpisodeId("demo:sampel#$number"),
    seriesId = SeriesId("demo:sampel"),
    number = number.toFloat(),
    title = if (number % 2 == 0) "Pertemuan di balkon istana" else null,
    uploadedAtMillis = null,
    summary = if (number == 1) "Ringkasan singkat episode pertama." else null,
    thumbnailUrl = null,
    isWatched = watched,
    isBookmarked = bookmarked,
    watchedPositionMs = position,
    durationMs = 3_614_000L,
    downloadState = state,
    downloadPercent = percent,
    localUri = null,
)

private fun previewEpisodes() = listOf(
    previewEpisode(1, watched = true, state = EpisodeDownloadState.COMPLETED),
    previewEpisode(2, bookmarked = true, state = EpisodeDownloadState.DOWNLOADING, percent = 45),
    previewEpisode(3, position = 1_455_000L),
    previewEpisode(4, state = EpisodeDownloadState.PAUSED, percent = 60),
    previewEpisode(5, state = EpisodeDownloadState.FAILED),
    previewEpisode(6, state = EpisodeDownloadState.QUEUED),
    previewEpisode(7),
)

@Preview(showBackground = true, name = "Halaman anime")
@Composable
private fun AnimeScreenPreview() {
    YomiTheme(display = DisplaySettings()) {
        AnimeScreen(
            state = AnimeUiState(
                series = previewSeries(),
                episodes = previewEpisodes(),
                totalEpisodeCount = 7,
                resume = ResumeTarget(EpisodeId("demo:sampel#3"), ResumeLabel.CONTINUE, 1_455_000L),
            ),
            actions = previewActions,
        )
    }
}

@Preview(showBackground = true, name = "Mode pilih")
@Composable
private fun AnimeScreenSelectionPreview() {
    val episodes = previewEpisodes()
    YomiTheme(display = DisplaySettings()) {
        AnimeScreen(
            state = AnimeUiState(
                series = previewSeries(),
                episodes = episodes,
                totalEpisodeCount = 7,
                selected = setOf(episodes[1].id),
                resume = ResumeTarget(EpisodeId("demo:sampel#3"), ResumeLabel.CONTINUE, 1_455_000L),
            ),
            actions = previewActions,
        )
    }
}

@Preview(showBackground = true, name = "Tanpa episode")
@Composable
private fun AnimeScreenNoEpisodesPreview() {
    YomiTheme(display = DisplaySettings()) {
        AnimeScreen(
            state = AnimeUiState(series = previewSeries()),
            actions = previewActions,
        )
    }
}

@Preview(showBackground = true, name = "Tidak ditemukan")
@Composable
private fun AnimeScreenNotFoundPreview() {
    YomiTheme(display = DisplaySettings()) {
        AnimeScreen(state = AnimeUiState(), actions = previewActions)
    }
}
