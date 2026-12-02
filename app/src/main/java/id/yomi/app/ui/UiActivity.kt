package id.yomi.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import id.yomi.app.BuildConfig
import id.yomi.app.ui.debug.BuildInfoScreen
import id.yomi.app.ui.debug.BuildInfoUiState
import id.yomi.app.ui.debug.testassets.TestAssetsActions
import id.yomi.app.ui.debug.testassets.TestAssetsLoader
import id.yomi.app.ui.debug.testassets.TestAssetsScreen
import id.yomi.app.ui.debug.testassets.TestAssetsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class DebugPage { BUILD_INFO, TEST_ASSETS }

/**
 * Pintu masuk APK UI. T0 dan T1: layar debug (info build dan aset uji).
 * Tema Material 3 yang sebenarnya (tujuh skema warna) dibuat di tahap T2.
 */
class UiActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colors) {
                var page by rememberSaveable { mutableStateOf(DebugPage.BUILD_INFO) }
                val context = LocalContext.current

                BackHandler(enabled = page == DebugPage.TEST_ASSETS) {
                    page = DebugPage.BUILD_INFO
                }

                when (page) {
                    DebugPage.BUILD_INFO -> BuildInfoScreen(
                        state = buildInfoFromBuildConfig(),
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
                                    page = DebugPage.BUILD_INFO
                                }
                            }
                        }
                        TestAssetsScreen(state = assetsState, actions = actions)
                    }
                }
            }
        }
    }

    private fun buildInfoFromBuildConfig() = BuildInfoUiState(
        stage = BuildConfig.STAGE,
        versionName = BuildConfig.VERSION_NAME,
        applicationId = BuildConfig.APPLICATION_ID,
        gitSha = BuildConfig.GIT_SHA,
        buildTime = BuildConfig.BUILD_TIME,
    )
}
