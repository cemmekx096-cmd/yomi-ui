package id.yomi.app.ui.shell

import org.junit.Assert.assertEquals
import org.junit.Test

class ShellModelsTest {

    @Test
    fun badgeText_angkaBiasa() {
        assertEquals("1", badgeText(1))
        assertEquals("99", badgeText(99))
    }

    @Test
    fun badgeText_lebihDariSembilanPuluhSembilan() {
        assertEquals("99+", badgeText(100))
        assertEquals("99+", badgeText(1234))
    }

    @Test
    fun mainTab_limaTabDenganUrutanSesuaiSerahTerima() {
        assertEquals(
            listOf(MainTab.HOME, MainTab.BROWSE, MainTab.UPDATES, MainTab.DOWNLOADS, MainTab.HISTORY),
            MainTab.entries.toList(),
        )
    }
}
