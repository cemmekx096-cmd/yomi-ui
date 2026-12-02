package id.yomi.app.ui.theme

import id.yomi.app.contract.ColorSchemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YomiPalettesTest {

    private val schemes = ColorSchemeId.entries.filter { it != ColorSchemeId.DYNAMIC }

    private fun assertContrast(name: String, foreground: Int, background: Int, minimum: Double) {
        val ratio = ColorMath.contrastRatio(foreground, background)
        assertTrue("$name: kontras $ratio di bawah $minimum", ratio >= minimum)
    }

    @Test
    fun semuaSkema_pasanganTeksMemenuhiKontras() {
        for (scheme in schemes) {
            for (dark in listOf(false, true)) {
                val t = YomiPalettes.tonesFor(scheme, dark)
                val tag = "$scheme dark=$dark"
                assertContrast("$tag onPrimary", t.onPrimary, t.primary, 4.5)
                assertContrast("$tag onPrimaryContainer", t.onPrimaryContainer, t.primaryContainer, 4.5)
                assertContrast("$tag onSecondary", t.onSecondary, t.secondary, 4.5)
                assertContrast("$tag onSecondaryContainer", t.onSecondaryContainer, t.secondaryContainer, 4.5)
                assertContrast("$tag onTertiary", t.onTertiary, t.tertiary, 4.5)
                assertContrast("$tag onTertiaryContainer", t.onTertiaryContainer, t.tertiaryContainer, 4.5)
                assertContrast("$tag onBackground", t.onBackground, t.background, 4.5)
                assertContrast("$tag onSurface", t.onSurface, t.surface, 4.5)
                assertContrast("$tag onSurfaceVariant", t.onSurfaceVariant, t.surfaceVariant, 4.5)
                assertContrast("$tag inverse", t.inverseOnSurface, t.inverseSurface, 4.5)
                assertContrast("$tag onSurface di kartu", t.onSurface, t.surfaceContainerHighest, 4.5)
                assertContrast("$tag outline", t.outline, t.background, 3.0)
            }
        }
    }

    @Test
    fun gelapHitamPekat_latarHitamDanKartuTetapTerbaca() {
        for (scheme in schemes) {
            val t = YomiPalettes.tonesFor(scheme, dark = true, pureBlack = true)
            assertEquals(0xFF000000.toInt(), t.background)
            assertEquals(0xFF000000.toInt(), t.surface)
            assertNotEquals(t.background, t.surfaceContainerHigh)
            assertContrast("$scheme onSurface hitam pekat", t.onSurface, t.surfaceContainerHighest, 4.5)
        }
    }

    @Test
    fun hitamPekat_tidakBerlakuDiModeTerang() {
        val normal = YomiPalettes.tonesFor(ColorSchemeId.YOMI, dark = false)
        val flagged = YomiPalettes.tonesFor(ColorSchemeId.YOMI, dark = false, pureBlack = true)
        assertEquals(normal, flagged)
    }

    @Test
    fun monokrom_semuaWarnaAbuAbu() {
        for (dark in listOf(false, true)) {
            val t = YomiPalettes.tonesFor(ColorSchemeId.MONOCHROME, dark)
            for (color in listOf(t.primary, t.secondary, t.tertiary, t.background, t.surfaceVariant)) {
                val r = (color shr 16) and 0xFF
                val g = (color shr 8) and 0xFF
                val b = color and 0xFF
                assertTrue("monokrom harus abu-abu: $r,$g,$b", r == g && g == b)
            }
        }
    }

    @Test
    fun skemaBerbedaMenghasilkanWarnaUtamaBerbeda() {
        val primaries = schemes.map { YomiPalettes.tonesFor(it, dark = false).primary }.toSet()
        assertEquals(schemes.size, primaries.size)
    }

    @Test
    fun dynamicMemakaiBahanYomiSebagaiCadangan() {
        assertEquals(
            YomiPalettes.tonesFor(ColorSchemeId.YOMI, dark = true),
            YomiPalettes.tonesFor(ColorSchemeId.DYNAMIC, dark = true),
        )
    }
}
