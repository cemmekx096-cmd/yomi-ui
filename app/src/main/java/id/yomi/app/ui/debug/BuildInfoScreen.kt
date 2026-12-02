package id.yomi.app.ui.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R

/** Layar info build. Stateless: semua data datang dari [state], navigasi lewat [onOpenAssets]. */
@Composable
fun BuildInfoScreen(
    state: BuildInfoUiState,
    onOpenAssets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.build_info_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            InfoRow(stringResource(R.string.build_info_stage), state.stage)
            InfoRow(stringResource(R.string.build_info_version), state.versionName)
            InfoRow(stringResource(R.string.build_info_app_id), state.applicationId)
            InfoRow(
                label = stringResource(R.string.build_info_commit),
                value = if (state.isLocalBuild) {
                    stringResource(R.string.build_info_local_build)
                } else {
                    state.shortSha
                },
            )
            InfoRow(stringResource(R.string.build_info_time), state.buildTime)

            Text(
                text = stringResource(R.string.build_info_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(onClick = onOpenAssets, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.assets_open))
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

private val previewState = BuildInfoUiState(
    stage = "T1",
    versionName = "0.1.0",
    applicationId = "id.yomi.app.ui",
    gitSha = "a1b2c3d4e5f6",
    buildTime = "2026-12-02T10:30Z",
)

@Preview(showBackground = true, name = "Terang")
@Composable
private fun BuildInfoScreenPreview() {
    MaterialTheme { BuildInfoScreen(state = previewState, onOpenAssets = {}) }
}

@Preview(showBackground = true, name = "Build lokal")
@Composable
private fun BuildInfoScreenLocalPreview() {
    MaterialTheme {
        BuildInfoScreen(
            state = previewState.copy(gitSha = BuildInfoUiState.LOCAL, buildTime = "lokal"),
            onOpenAssets = {},
        )
    }
}
