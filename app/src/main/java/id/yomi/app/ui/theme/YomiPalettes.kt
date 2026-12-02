package id.yomi.app.ui.theme

import id.yomi.app.contract.ColorSchemeId

/** Bahan satu skema warna: warna utama, sekunder, tersier, dan saturasi permukaan. */
data class PaletteSpec(
    val hue: Float,
    val saturation: Float,
    val secondaryHue: Float,
    val secondarySaturation: Float,
    val tertiaryHue: Float,
    val tertiarySaturation: Float,
    /** Saturasi latar dan kartu. 0 = abu murni. */
    val surfaceSaturation: Float,
)

/** Hasil olah palet: semua warna ARGB Int, belum terikat Compose. */
data class ToneSet(
    val primary: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val secondary: Int,
    val onSecondary: Int,
    val secondaryContainer: Int,
    val onSecondaryContainer: Int,
    val tertiary: Int,
    val onTertiary: Int,
    val tertiaryContainer: Int,
    val onTertiaryContainer: Int,
    val background: Int,
    val onBackground: Int,
    val surface: Int,
    val onSurface: Int,
    val surfaceVariant: Int,
    val onSurfaceVariant: Int,
    val outline: Int,
    val outlineVariant: Int,
    val surfaceContainerLowest: Int,
    val surfaceContainerLow: Int,
    val surfaceContainer: Int,
    val surfaceContainerHigh: Int,
    val surfaceContainerHighest: Int,
    val inverseSurface: Int,
    val inverseOnSurface: Int,
    val inversePrimary: Int,
)

/**
 * Membuat palet dari satu warna dasar dengan rumus HSL sederhana, lalu menyetel kecerahan
 * otomatis sampai kontras teks terhadap latarnya aman (minimal 4,5 untuk pasangan utama).
 * Ini preset awal: boleh diganti pemilik proyek tanpa menyentuh layar mana pun.
 */
object YomiPalettes {
    private const val WHITE = -0x1
    private const val BLACK = -0x1000000

    private val YOMI = PaletteSpec(228f, 0.75f, 232f, 0.25f, 272f, 0.60f, 0.14f)
    private val GREEN = PaletteSpec(140f, 0.55f, 150f, 0.20f, 180f, 0.40f, 0.12f)
    private val ORANGE = PaletteSpec(22f, 0.85f, 28f, 0.25f, 45f, 0.60f, 0.14f)
    private val PINK = PaletteSpec(330f, 0.65f, 335f, 0.25f, 290f, 0.45f, 0.14f)
    private val TEAL = PaletteSpec(180f, 0.70f, 185f, 0.25f, 215f, 0.45f, 0.12f)
    private val MONOCHROME = PaletteSpec(0f, 0f, 0f, 0f, 0f, 0f, 0f)

    /** DYNAMIC tidak punya bahan sendiri (warnanya dari wallpaper), jatuh ke Yomi sebagai cadangan. */
    fun specFor(id: ColorSchemeId): PaletteSpec = when (id) {
        ColorSchemeId.DYNAMIC, ColorSchemeId.YOMI -> YOMI
        ColorSchemeId.GREEN -> GREEN
        ColorSchemeId.ORANGE -> ORANGE
        ColorSchemeId.PINK -> PINK
        ColorSchemeId.TEAL -> TEAL
        ColorSchemeId.MONOCHROME -> MONOCHROME
    }

    fun tonesFor(id: ColorSchemeId, dark: Boolean, pureBlack: Boolean = false): ToneSet =
        tones(specFor(id), dark, pureBlack)

    fun tones(spec: PaletteSpec, dark: Boolean, pureBlack: Boolean = false): ToneSet {
        val set = if (dark) darkTones(spec) else lightTones(spec)
        return if (dark && pureBlack) blackened(set) else set
    }

    private class Accent(val main: Int, val onMain: Int, val container: Int, val onContainer: Int)

    private fun hsl(h: Float, s: Float, l: Float): Int = ColorMath.hslToArgb(h, s, l)

    /** Menggeser kecerahan [startLightness] selangkah demi selangkah sampai kontras terhadap [foreground] cukup. */
    private fun adjustedTone(
        hue: Float,
        saturation: Float,
        startLightness: Float,
        step: Float,
        foreground: Int,
        minRatio: Double,
        limit: Float,
    ): Int {
        var lightness = startLightness
        while (ColorMath.contrastRatio(foreground, hsl(hue, saturation, lightness)) < minRatio) {
            val next = lightness + step
            val beyond = if (step < 0f) next < limit else next > limit
            if (beyond) break
            lightness = next
        }
        return hsl(hue, saturation, lightness)
    }

    private fun accent(hue: Float, saturation: Float, dark: Boolean): Accent =
        if (!dark) {
            val main = adjustedTone(hue, saturation, 0.40f, -0.01f, WHITE, 4.8, 0.20f)
            Accent(main, WHITE, hsl(hue, saturation, 0.90f), hsl(hue, saturation, 0.14f))
        } else {
            val onMain = hsl(hue, saturation, 0.15f)
            val main = adjustedTone(hue, saturation, 0.80f, 0.01f, onMain, 4.8, 0.95f)
            val onContainer = hsl(hue, saturation, 0.90f)
            val container = adjustedTone(hue, saturation, 0.30f, -0.01f, onContainer, 5.0, 0.12f)
            Accent(main, onMain, container, onContainer)
        }

    private fun lightTones(spec: PaletteSpec): ToneSet {
        val h = spec.hue
        val ss = spec.surfaceSaturation
        val p = accent(spec.hue, spec.saturation, false)
        val s = accent(spec.secondaryHue, spec.secondarySaturation, false)
        val t = accent(spec.tertiaryHue, spec.tertiarySaturation, false)
        val background = hsl(h, ss, 0.98f)
        val onBackground = hsl(h, ss * 0.7f, 0.10f)
        return ToneSet(
            primary = p.main,
            onPrimary = p.onMain,
            primaryContainer = p.container,
            onPrimaryContainer = p.onContainer,
            secondary = s.main,
            onSecondary = s.onMain,
            secondaryContainer = s.container,
            onSecondaryContainer = s.onContainer,
            tertiary = t.main,
            onTertiary = t.onMain,
            tertiaryContainer = t.container,
            onTertiaryContainer = t.onContainer,
            background = background,
            onBackground = onBackground,
            surface = background,
            onSurface = onBackground,
            surfaceVariant = hsl(h, ss, 0.90f),
            onSurfaceVariant = hsl(h, ss * 0.6f, 0.30f),
            outline = hsl(h, ss * 0.4f, 0.48f),
            outlineVariant = hsl(h, ss * 0.5f, 0.80f),
            surfaceContainerLowest = hsl(h, ss, 1.00f),
            surfaceContainerLow = hsl(h, ss, 0.96f),
            surfaceContainer = hsl(h, ss, 0.94f),
            surfaceContainerHigh = hsl(h, ss, 0.92f),
            surfaceContainerHighest = hsl(h, ss, 0.90f),
            inverseSurface = hsl(h, ss * 0.7f, 0.20f),
            inverseOnSurface = hsl(h, ss * 0.3f, 0.95f),
            inversePrimary = hsl(spec.hue, spec.saturation, 0.80f),
        )
    }

    private fun darkTones(spec: PaletteSpec): ToneSet {
        val h = spec.hue
        val ss = spec.surfaceSaturation
        val p = accent(spec.hue, spec.saturation, true)
        val s = accent(spec.secondaryHue, spec.secondarySaturation, true)
        val t = accent(spec.tertiaryHue, spec.tertiarySaturation, true)
        val background = hsl(h, ss * 0.8f, 0.08f)
        val onBackground = hsl(h, ss * 0.3f, 0.90f)
        return ToneSet(
            primary = p.main,
            onPrimary = p.onMain,
            primaryContainer = p.container,
            onPrimaryContainer = p.onContainer,
            secondary = s.main,
            onSecondary = s.onMain,
            secondaryContainer = s.container,
            onSecondaryContainer = s.onContainer,
            tertiary = t.main,
            onTertiary = t.onMain,
            tertiaryContainer = t.container,
            onTertiaryContainer = t.onContainer,
            background = background,
            onBackground = onBackground,
            surface = background,
            onSurface = onBackground,
            surfaceVariant = hsl(h, ss * 0.7f, 0.25f),
            onSurfaceVariant = hsl(h, ss * 0.3f, 0.78f),
            outline = hsl(h, ss * 0.4f, 0.60f),
            outlineVariant = hsl(h, ss * 0.7f, 0.30f),
            surfaceContainerLowest = hsl(h, ss * 0.8f, 0.06f),
            surfaceContainerLow = hsl(h, ss * 0.8f, 0.10f),
            surfaceContainer = hsl(h, ss * 0.8f, 0.12f),
            surfaceContainerHigh = hsl(h, ss * 0.8f, 0.17f),
            surfaceContainerHighest = hsl(h, ss * 0.8f, 0.22f),
            inverseSurface = hsl(h, ss * 0.3f, 0.90f),
            inverseOnSurface = hsl(h, ss * 0.5f, 0.15f),
            inversePrimary = hsl(spec.hue, spec.saturation, 0.40f),
        )
    }

    /** Mode gelap hitam pekat: latar hitam murni, kartu sedikit lebih terang agar tetap terbaca. */
    private fun blackened(set: ToneSet): ToneSet = set.copy(
        background = BLACK,
        surface = BLACK,
        surfaceContainerLowest = BLACK,
        surfaceContainerLow = hsl(0f, 0f, 0.05f),
        surfaceContainer = hsl(0f, 0f, 0.08f),
        surfaceContainerHigh = hsl(0f, 0f, 0.11f),
        surfaceContainerHighest = hsl(0f, 0f, 0.14f),
    )
}
