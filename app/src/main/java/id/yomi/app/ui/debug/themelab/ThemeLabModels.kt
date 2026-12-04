package id.yomi.app.ui.debug.themelab

import id.yomi.app.contract.ColorSchemeId
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.ThemeMode

/** Data layar Lab tema (sementara, dipakai menguji tema dan cangkang sebelum layar Pengaturan ada). */
data class ThemeLabUiState(
    val display: DisplaySettings,
    val incognito: Boolean,
    val queueCount: Int,
    val newEpisodeCount: Int,
    /** False di bawah Android 12: pilihan Dinamis dimatikan. */
    val dynamicAvailable: Boolean,
)

interface ThemeLabActions {
    fun onThemeMode(mode: ThemeMode)
    fun onColorScheme(scheme: ColorSchemeId)
    fun onPureBlack(enabled: Boolean)
    fun onIncognito(enabled: Boolean)
    fun onQueueCount(count: Int)
    fun onNewEpisodeCount(count: Int)
    fun onOpenBuildInfo()
    fun onOpenAssets()
    fun onOpenPosterGrid()
    fun onOpenServicesDemo()
}
