// path: app/src/main/java/id/yomi/app/ui/debug/themelab/ThemeLabScreen.kt
package id.yomi.app.ui.debug.themelab

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.ColorSchemeId
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.ThemeMode
import id.yomi.app.ui.component.SettingsItem
import id.yomi.app.ui.component.SettingsSectionHeader
import id.yomi.app.ui.component.SettingsSwitchItem
import id.yomi.app.ui.theme.LocalYomiExtras
import id.yomi.app.ui.theme.YomiColorSchemes
import id.yomi.app.ui.theme.YomiTheme

/**
 * Layar sementara untuk menguji tema, cangkang, dan komponen: pilih mode dan skema warna,
 * atur lencana, lihat contoh item pengaturan, dan buka layar debug lain.
 * Akan diganti layar Home di tahap T4.
 */
@Composable
fun ThemeLabScreen(
    state: ThemeLabUiState,
    actions: ThemeLabActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.lab_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        ThemeSection(state = state, actions = actions)
        SettingsDemoSection(state = state, actions = actions)
        ShellSection(state = state, actions = actions)
        PreviewSection()
        ScreensSection(actions = actions)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@StringRes
private fun modeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_mode_system
    ThemeMode.LIGHT -> R.string.theme_mode_light
    ThemeMode.DARK -> R.string.theme_mode_dark
}

@Composable
private fun schemeLabel(scheme: ColorSchemeId): String = when (scheme) {
    ColorSchemeId.DYNAMIC -> stringResource(R.string.scheme_dynamic)
    ColorSchemeId.YOMI -> stringResource(R.string.scheme_yomi)
    ColorSchemeId.MONOCHROME -> stringResource(R.string.scheme_monochrome)
    else -> YomiColorSchemes.displayName(scheme)
}

@Composable
private fun ThemeSection(state: ThemeLabUiState, actions: ThemeLabActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(R.string.lab_theme_title))

        Text(
            text = stringResource(R.string.lab_mode_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.display.themeMode == mode,
                    onClick = { actions.onThemeMode(mode) },
                    label = { Text(stringResource(modeLabel(mode))) },
                )
            }
        }

        Text(
            text = stringResource(R.string.lab_scheme_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ColorSchemeId.entries.forEach { scheme ->
                FilterChip(
                    selected = state.display.colorScheme == scheme,
                    onClick = { actions.onColorScheme(scheme) },
                    enabled = scheme != ColorSchemeId.DYNAMIC || state.dynamicAvailable,
                    label = { Text(schemeLabel(scheme)) },
                )
            }
        }
        if (!state.dynamicAvailable) {
            Text(
                text = stringResource(R.string.lab_dynamic_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Contoh gaya layar Pengaturan: ikon di samping setiap judul, sakelar di kanan. */
@Composable
private fun SettingsDemoSection(state: ThemeLabUiState, actions: ThemeLabActions) {
    val mode = state.display.themeMode
    val nextMode = ThemeMode.entries[(mode.ordinal + 1) % ThemeMode.entries.size]
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionLabel(stringResource(R.string.lab_settings_demo_title))
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
        ) {
            Column {
                SettingsSectionHeader(stringResource(R.string.setting_section_display))
                SettingsItem(
                    icon = Icons.Outlined.Contrast,
                    title = stringResource(R.string.setting_theme_title),
                    subtitle = stringResource(modeLabel(mode)),
                    onClick = { actions.onThemeMode(nextMode) },
                )
                SettingsSwitchItem(
                    icon = Icons.Outlined.DarkMode,
                    title = stringResource(R.string.setting_pure_black_title),
                    subtitle = stringResource(R.string.setting_pure_black_sub),
                    checked = state.display.pureBlackDark,
                    onCheckedChange = actions::onPureBlack,
                )
                SettingsItem(
                    icon = Icons.Outlined.Translate,
                    title = stringResource(R.string.setting_language_title),
                    subtitle = stringResource(R.string.setting_follow_system),
                    onClick = {},
                )
                SettingsItem(
                    icon = Icons.AutoMirrored.Outlined.ViewList,
                    title = stringResource(R.string.setting_list_mode_title),
                    subtitle = stringResource(R.string.setting_list_mode_value),
                    onClick = {},
                )
                SettingsItem(
                    icon = Icons.Outlined.GridView,
                    title = stringResource(R.string.setting_grid_size_title),
                    subtitle = stringResource(R.string.setting_grid_size_value),
                    onClick = {},
                )
                SettingsSwitchItem(
                    icon = Icons.Outlined.VisibilityOff,
                    title = stringResource(R.string.setting_incognito_title),
                    subtitle = stringResource(R.string.setting_incognito_sub),
                    checked = state.incognito,
                    onCheckedChange = actions::onIncognito,
                )
            }
        }
    }
}

@Composable
private fun ShellSection(state: ThemeLabUiState, actions: ThemeLabActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(R.string.lab_shell_title))
        CounterRow(
            label = stringResource(R.string.lab_queue_count),
            value = state.queueCount,
            onChange = actions::onQueueCount,
        )
        CounterRow(
            label = stringResource(R.string.lab_new_count),
            value = state.newEpisodeCount,
            onChange = actions::onNewEpisodeCount,
        )
    }
}

@Composable
private fun CounterRow(label: String, value: Int, onChange: (Int) -> Unit) {
    val decrease = stringResource(R.string.lab_decrease)
    val increase = stringResource(R.string.lab_increase)
    val buttonSize = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(
            onClick = { onChange((value - 1).coerceAtLeast(0)) },
            modifier = buttonSize.semantics { contentDescription = decrease },
            contentPadding = PaddingValues(0.dp),
        ) {
            Text("-")
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        OutlinedButton(
            onClick = { onChange(value + 1) },
            modifier = buttonSize.semantics { contentDescription = increase },
            contentPadding = PaddingValues(0.dp),
        ) {
            Text("+")
        }
    }
}

@Composable
private fun PreviewSection() {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel(stringResource(R.string.lab_preview_title))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Swatch(stringResource(R.string.lab_swatch_primary), colors.primary, colors.onPrimary)
            Swatch(stringResource(R.string.lab_swatch_container), colors.primaryContainer, colors.onPrimaryContainer)
            Swatch(stringResource(R.string.lab_swatch_secondary), colors.secondaryContainer, colors.onSecondaryContainer)
            Swatch(stringResource(R.string.lab_swatch_tertiary), colors.tertiaryContainer, colors.onTertiaryContainer)
            Swatch(stringResource(R.string.lab_swatch_surface), colors.surfaceContainerHigh, colors.onSurface)
            Swatch(stringResource(R.string.lab_swatch_error), colors.errorContainer, colors.onErrorContainer)
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = {}) { Text(stringResource(R.string.lab_button_primary)) }
            FilledTonalButton(onClick = {}) { Text(stringResource(R.string.lab_button_tonal)) }
            OutlinedButton(onClick = {}) { Text(stringResource(R.string.lab_button_outlined)) }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.lab_card_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.lab_card_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        val extras = LocalYomiExtras.current
        StatusBar(
            label = stringResource(R.string.lab_bar_downloading),
            fraction = 0.6f,
            brush = Brush.horizontalGradient(listOf(extras.gradientStart, extras.gradientEnd)),
        )
        StatusBar(stringResource(R.string.lab_bar_done), 1f, SolidColor(extras.success))
        StatusBar(stringResource(R.string.lab_bar_paused), 0.4f, SolidColor(extras.warning))
        StatusBar(stringResource(R.string.lab_bar_queued), 0.2f, SolidColor(extras.queued))
        StatusBar(stringResource(R.string.lab_bar_failed), 0.3f, SolidColor(colors.error))
    }
}

@Composable
private fun Swatch(label: String, container: Color, content: Color) {
    Surface(
        color = container,
        contentColor = content,
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun StatusBar(label: String, fraction: Float, brush: Brush) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(brush),
            )
        }
    }
}

@Composable
private fun ScreensSection(actions: ThemeLabActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(R.string.lab_screens_title))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = actions::onOpenServicesDemo) {
                Text(stringResource(R.string.lab_open_services))
            }
            OutlinedButton(onClick = actions::onOpenPosterGrid) {
                Text(stringResource(R.string.lab_open_grid))
            }
            OutlinedButton(onClick = actions::onOpenAssets) {
                Text(stringResource(R.string.lab_open_assets))
            }
            OutlinedButton(onClick = actions::onOpenBuildInfo) {
                Text(stringResource(R.string.lab_open_build_info))
            }
        }
    }
}

private val previewActions = object : ThemeLabActions {
    override fun onThemeMode(mode: ThemeMode) = Unit
    override fun onColorScheme(scheme: ColorSchemeId) = Unit
    override fun onPureBlack(enabled: Boolean) = Unit
    override fun onIncognito(enabled: Boolean) = Unit
    override fun onQueueCount(count: Int) = Unit
    override fun onNewEpisodeCount(count: Int) = Unit
    override fun onOpenBuildInfo() = Unit
    override fun onOpenAssets() = Unit
    override fun onOpenPosterGrid() = Unit
    override fun onOpenServicesDemo() = Unit
}

private fun previewState(display: DisplaySettings) = ThemeLabUiState(
    display = display,
    incognito = false,
    queueCount = 2,
    newEpisodeCount = 3,
    dynamicAvailable = true,
)

@Preview(showBackground = true, name = "Terang")
@Composable
private fun ThemeLabLightPreview() {
    val display = DisplaySettings(themeMode = ThemeMode.LIGHT)
    YomiTheme(display = display) {
        ThemeLabScreen(state = previewState(display), actions = previewActions)
    }
}

@Preview(showBackground = true, name = "Gelap hitam pekat")
@Composable
private fun ThemeLabPureBlackPreview() {
    val display = DisplaySettings(themeMode = ThemeMode.DARK, pureBlackDark = true)
    YomiTheme(display = display) {
        ThemeLabScreen(state = previewState(display), actions = previewActions)
    }
}
