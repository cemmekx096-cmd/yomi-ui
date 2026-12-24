// path: app/src/main/java/id/yomi/app/ui/YomiUiRoot.kt
package id.yomi.app.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.annotation.StringRes
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import id.yomi.app.BuildConfig
import id.yomi.app.R
import id.yomi.app.contract.ColorSchemeId
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SourceId
import id.yomi.app.contract.ThemeMode
import id.yomi.app.fake.FakeSeed
import id.yomi.app.fake.FakeServices
import id.yomi.app.ui.anime.AnimeHost
import id.yomi.app.ui.anime.AnimeNavigation
import id.yomi.app.ui.anime.AnimeNotice
import id.yomi.app.ui.debug.BuildInfoScreen
import id.yomi.app.ui.debug.BuildInfoUiState
import id.yomi.app.ui.debug.postergrid.PosterGridDemoActions
import id.yomi.app.ui.debug.postergrid.PosterGridDemoScreen
import id.yomi.app.ui.debug.postergrid.PosterGridDemoUiState
import id.yomi.app.ui.debug.services.ServicesDemoHost
import id.yomi.app.ui.debug.testassets.TestAssetsActions
import id.yomi.app.ui.debug.testassets.TestAssetsLoader
import id.yomi.app.ui.debug.testassets.TestAssetsScreen
import id.yomi.app.ui.debug.testassets.TestAssetsUiState
import id.yomi.app.ui.debug.testassets.TestSeriesMapper
import id.yomi.app.ui.debug.themelab.ThemeLabActions
import id.yomi.app.ui.debug.themelab.ThemeLabScreen
import id.yomi.app.ui.debug.themelab.ThemeLabUiState
import id.yomi.app.ui.downloads.DownloadsHost
import id.yomi.app.ui.history.HistoryHost
import id.yomi.app.ui.home.HomeHost
import id.yomi.app.ui.shell.MainShell
import id.yomi.app.ui.shell.MainTab
import id.yomi.app.ui.shell.ShellActions
import id.yomi.app.ui.shell.ShellUiState
import id.yomi.app.ui.shell.TabPlaceholder
import id.yomi.app.ui.shell.rememberShellBadgeCounts
import id.yomi.app.ui.theme.YomiTheme
import id.yomi.app.ui.updates.UpdatesHost
import id.yomi.app.ui.theme.isDynamicColorAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class DebugPage { SHELL, ANIME, THEME_LAB, BUILD_INFO, TEST_ASSETS, POSTER_GRID, SERVICES_DEMO }

/**
 * Akar UI. Batch 7: menyimpan keadaan sementara (tema, tab, lencana, Mode penyamaran, opsi uji grid) di sini.
 * TODO(core): nanti DisplaySettings dan incognito datang dari SettingsRepository.settings,
 * dan jumlah lencana dari DownloadManager dan LibraryRepository (lewat ViewModel).
 */
@Composable
fun YomiUiRoot() {
    var page by rememberSaveable { mutableStateOf(DebugPage.SHELL) }
    var tab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var themeMode by rememberSaveable { mutableStateOf(ThemeMode.SYSTEM) }
    var colorScheme by rememberSaveable { mutableStateOf(ColorSchemeId.YOMI) }
    var pureBlack by rememberSaveable { mutableStateOf(false) }
    var incognito by rememberSaveable { mutableStateOf(false) }
    var queueCount by rememberSaveable { mutableStateOf(0) }
    var newEpisodeCount by rememberSaveable { mutableStateOf(0) }
    var gridShowHeart by rememberSaveable { mutableStateOf(false) }
    var gridShowNew by rememberSaveable { mutableStateOf(true) }
    var gridShowDownloaded by rememberSaveable { mutableStateOf(false) }
    var gridSelected by rememberSaveable { mutableStateOf<String?>(null) }
    var animeId by rememberSaveable { mutableStateOf<String?>(null) }
    var notice by rememberSaveable { mutableStateOf<AnimeNotice?>(null) }
    val openSeries = { id: SeriesId ->
        animeId = id.value
        page = DebugPage.ANIME
    }

    val display = DisplaySettings(
        themeMode = themeMode,
        colorScheme = colorScheme,
        pureBlackDark = pureBlack,
    )
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Data palsu dibuat sekali setelah aset uji terbaca. TODO(core): di APK Yomi, services = implementasi nyata.
    val seedLoad by produceState<TestAssetsUiState?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) { TestAssetsLoader.load(context) }
    }
    val services = remember(seedLoad) {
        seedLoad?.let { FakeServices(FakeSeed.fromIndex(it.index), scope) }
    }

    YomiTheme(display = display) {
        val readyServices = services
        if (readyServices == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            )
            return@YomiTheme
        }

        BackHandler(enabled = page != DebugPage.SHELL) {
            page = DebugPage.SHELL
        }

        CompositionLocalProvider(LocalYomiServices provides readyServices) {
            // Angka asli dari layanan; angka di Lab tema menambah di atasnya (untuk menguji "99+").
            val badges = rememberShellBadgeCounts(readyServices)
            val showSeries: (SeriesId) -> Unit = openSeries
            val animeNavigation = remember {
                object : AnimeNavigation {
                    override fun back() {
                        page = DebugPage.SHELL
                    }

                    override fun openSource(id: SourceId) {
                        notice = AnimeNotice.SOURCE
                    }

                    override fun searchGenre(genre: String, inLibrary: Boolean) {
                        notice = AnimeNotice.GENRE
                    }

                    override fun alternatives() {
                        notice = AnimeNotice.ALTERNATIVES
                    }

                    override fun saveCover() {
                        notice = AnimeNotice.SAVE_COVER
                    }

                    override fun downloadDialog() {
                        notice = AnimeNotice.DOWNLOAD
                    }

                    override fun filter() {
                        notice = AnimeNotice.FILTER
                    }

                    override fun settings() {
                        notice = AnimeNotice.SETTINGS
                    }

                    override fun play(episodeId: EpisodeId) {
                        notice = AnimeNotice.PLAYER
                    }

                    // Dipakai menu Alternatif: membuka halaman anime lain.
                    override fun openSeries(seriesId: SeriesId): Boolean {
                        showSeries(seriesId)
                        return true
                    }
                }
            }
            when (page) {
                DebugPage.SHELL -> MainShell(
                    state = ShellUiState(
                        tab = tab,
                        queueCount = badges.queue + queueCount,
                        newEpisodeCount = badges.newEpisodes + newEpisodeCount,
                        incognito = incognito,
                    ),
                    actions = ShellActions { selected -> tab = selected },
                ) { padding ->
                    when (tab) {
                        MainTab.HOME -> HomeHost(
                            onOpenSeries = openSeries,
                            onOpenSettings = { page = DebugPage.THEME_LAB },
                            modifier = Modifier.padding(padding),
                        )

                        MainTab.BROWSE -> TabPlaceholder(
                            title = stringResource(R.string.tab_browse),
                            stageLabel = "Batch 5",
                            modifier = Modifier.padding(padding),
                        )

                        MainTab.UPDATES -> UpdatesHost(
                            onOpenSeries = openSeries,
                            modifier = Modifier.padding(padding),
                        )

                        MainTab.DOWNLOADS -> DownloadsHost(
                            openSeries = openSeries,
                            playEpisode = { id -> openSeries(SeriesId(FakeSeed.seriesIdOf(id).value)) },
                            modifier = Modifier.padding(padding),
                        )

                        MainTab.HISTORY -> HistoryHost(
                            onOpenSeries = openSeries,
                            modifier = Modifier.padding(padding),
                        )
                    }
                }

                DebugPage.THEME_LAB -> Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                        TextButton(onClick = { page = DebugPage.SHELL }) {
                            Text(stringResource(R.string.assets_back))
                        }
                            ThemeLabScreen(
                                state = ThemeLabUiState(
                                    display = display,
                                    incognito = incognito,
                                    queueCount = queueCount,
                                    newEpisodeCount = newEpisodeCount,
                                    dynamicAvailable = isDynamicColorAvailable(Build.VERSION.SDK_INT),
                                ),
                                actions = object : ThemeLabActions {
                                    override fun onThemeMode(mode: ThemeMode) {
                                        themeMode = mode
                                    }

                                    override fun onColorScheme(scheme: ColorSchemeId) {
                                        colorScheme = scheme
                                    }

                                    override fun onPureBlack(enabled: Boolean) {
                                        pureBlack = enabled
                                    }

                                    override fun onIncognito(enabled: Boolean) {
                                        incognito = enabled
                                    }

                                    override fun onQueueCount(count: Int) {
                                        queueCount = count
                                    }

                                    override fun onNewEpisodeCount(count: Int) {
                                        newEpisodeCount = count
                                    }

                                    override fun onOpenBuildInfo() {
                                        page = DebugPage.BUILD_INFO
                                    }

                                    override fun onOpenAssets() {
                                        page = DebugPage.TEST_ASSETS
                                    }

                                    override fun onOpenPosterGrid() {
                                        page = DebugPage.POSTER_GRID
                                    }

                                    override fun onOpenServicesDemo() {
                                        page = DebugPage.SERVICES_DEMO
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                    }
                }

                DebugPage.ANIME -> {
                    val currentAnime = animeId
                    if (currentAnime != null) {
                        AnimeHost(seriesId = SeriesId(currentAnime), navigation = animeNavigation)
                    }
                }

                DebugPage.BUILD_INFO -> BuildInfoScreen(
                    state = BuildInfoUiState(
                        stage = BuildConfig.STAGE,
                        versionName = BuildConfig.VERSION_NAME,
                        applicationId = BuildConfig.APPLICATION_ID,
                        gitSha = BuildConfig.GIT_SHA,
                        buildTime = BuildConfig.BUILD_TIME,
                    ),
                    onOpenAssets = { page = DebugPage.TEST_ASSETS },
                )

                DebugPage.TEST_ASSETS -> {
                    val assetsState by produceState(
                        initialValue = TestAssetsUiState(isLoading = true),
                        context,
                    ) {
                        value = withContext(Dispatchers.IO) { TestAssetsLoader.load(context) }
                    }
                    val actions = remember {
                        object : TestAssetsActions {
                            override fun onBack() {
                                page = DebugPage.SHELL
                            }
                        }
                    }
                    TestAssetsScreen(state = assetsState, actions = actions)
                }

                DebugPage.SERVICES_DEMO -> ServicesDemoHost(onClose = { page = DebugPage.SHELL })

                DebugPage.POSTER_GRID -> {
                    val loaded by produceState(
                        initialValue = TestAssetsUiState(isLoading = true),
                        context,
                    ) {
                        value = withContext(Dispatchers.IO) { TestAssetsLoader.load(context) }
                    }
                    val items = remember(loaded) {
                        loaded.index?.let { TestSeriesMapper.toSummaries(it) } ?: emptyList()
                    }
                    val selectedTitle = items.firstOrNull { it.id.value == gridSelected }?.title
                    PosterGridDemoScreen(
                        state = PosterGridDemoUiState(
                            items = items,
                            isLoading = loaded.isLoading,
                            error = loaded.error,
                            showHeart = gridShowHeart,
                            showNewBadge = gridShowNew,
                            showDownloadedCount = gridShowDownloaded,
                            selectedTitle = selectedTitle,
                        ),
                        actions = object : PosterGridDemoActions {
                            override fun onBack() {
                                page = DebugPage.SHELL
                            }

                            override fun onShowHeart(enabled: Boolean) {
                                gridShowHeart = enabled
                            }

                            override fun onShowNewBadge(enabled: Boolean) {
                                gridShowNew = enabled
                            }

                            override fun onShowDownloadedCount(enabled: Boolean) {
                                gridShowDownloaded = enabled
                            }

                            override fun onSeries(id: SeriesId) {
                                gridSelected = id.value
                            }
                        },
                    )
                }
            }
            val shownNotice = notice
            if (shownNotice != null) {
                AlertDialog(
                    onDismissRequest = { notice = null },
                    confirmButton = {
                        TextButton(onClick = { notice = null }) {
                            Text(stringResource(R.string.dialog_ok))
                        }
                    },
                    title = { Text(stringResource(R.string.notice_title)) },
                    text = { Text(stringResource(noticeMessage(shownNotice))) },
                )
            }
        }
    }
}

@StringRes
private fun noticeMessage(notice: AnimeNotice): Int = when (notice) {
    AnimeNotice.SOURCE -> R.string.notice_source
    AnimeNotice.GENRE -> R.string.notice_genre
    AnimeNotice.ALTERNATIVES -> R.string.notice_alternatives
    AnimeNotice.SAVE_COVER -> R.string.notice_save_cover
    AnimeNotice.DOWNLOAD -> R.string.notice_download
    AnimeNotice.FILTER -> R.string.notice_filter
    AnimeNotice.SETTINGS -> R.string.notice_settings
    AnimeNotice.PLAYER -> R.string.notice_player
}
