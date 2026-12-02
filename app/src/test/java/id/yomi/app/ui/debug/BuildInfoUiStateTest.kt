package id.yomi.app.ui.debug

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildInfoUiStateTest {

    private fun state(sha: String) = BuildInfoUiState(
        stage = "T0",
        versionName = "0.1.0",
        applicationId = "id.yomi.app.ui",
        gitSha = sha,
        buildTime = "2026-12-02T10:30Z",
    )

    @Test
    fun shortSha_memotongSampaiTujuhKarakter() {
        assertEquals("a1b2c3d", state("a1b2c3d4e5f6").shortSha)
    }

    @Test
    fun shortSha_tidakMemotongYangSudahPendek() {
        assertEquals("abc", state("abc").shortSha)
    }

    @Test
    fun isLocalBuild_benarUntukNilaiLokal() {
        assertTrue(state(BuildInfoUiState.LOCAL).isLocalBuild)
    }

    @Test
    fun isLocalBuild_salahUntukCommitNyata() {
        assertFalse(state("a1b2c3d").isLocalBuild)
    }
}
