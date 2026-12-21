// path: app/src/main/java/id/yomi/app/ui/anime/DownloadDialog.kt
package id.yomi.app.ui.anime

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.AudioVariant
import id.yomi.app.contract.DisplaySettings
import id.yomi.app.contract.DownloadOptions
import id.yomi.app.contract.FileFormat
import id.yomi.app.contract.QualityPreference
import id.yomi.app.contract.StreamKind
import id.yomi.app.contract.VideoVariant
import id.yomi.app.ui.theme.YomiTheme

/** Format yang ditawarkan selagi pilihan dari engine belum datang atau gagal dimuat. */
private val FALLBACK_FORMATS = listOf(FileFormat.AUTO, FileFormat.MP4, FileFormat.MKV)

/**
 * Dialog Unduh, tampil sebagai lembar bawah. Isi: cakupan (Seluruh anime, Per N episode, yang dipilih),
 * Kualitas dan Audio (hanya bila sumber menawarkan lebih dari satu), Format, Direktori tujuan, dan sakelar
 * Mulai unduh. Pilihan disimpan di sini selama dialog terbuka; yang dikirim ke penyambung hanya satu
 * [DownloadChoice] saat tombol Unduh ditekan. Memilih folder memakai pemilih folder sistem, dan izin
 * jangka panjang atas folder itu urusan engine (TODO(core)).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadDialog(
    state: DownloadDialogState,
    onConfirm: (DownloadChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var scope by rememberSaveable { mutableStateOf(state.initialScope) }
    var format by rememberSaveable { mutableStateOf(state.defaultFormat) }
    var destinationUri by rememberSaveable { mutableStateOf<String?>(null) }
    var startNow by rememberSaveable { mutableStateOf(true) }
    // Kualitas dan audio bergantung pada pilihan engine, jadi diatur ulang begitu pilihan itu datang.
    var qualityId by remember(state.options) {
        mutableStateOf(initialQualityId(state.qualityPreference, state.options))
    }
    var audioIds by remember(state.options) { mutableStateOf(emptySet<String>()) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) destinationUri = uri.toString()
    }

    val options = state.options
    val formats = options?.formats?.takeIf { it.isNotEmpty() } ?: FALLBACK_FORMATS
    val effectiveFormat = if (format in formats) format else formats.first()
    val chosenCount = when (scope) {
        DownloadScope.ALL -> state.allCount
        DownloadScope.NEXT_N -> state.nextCount
        DownloadScope.SELECTED -> state.selectedCount
    }
    val destination = destinationLabel(destinationUri ?: state.rootUri)
        ?: stringResource(R.string.anime_dl_dest_default)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.anime_dl_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            OptionsStatus(state)

            ScopeSection(state = state, selectedScope = scope, onScopeChange = { scope = it })
            if (options != null) {
                QualitySection(
                    qualities = options.qualities,
                    isAdaptive = options.isAdaptive,
                    selectedId = qualityId,
                    onSelect = { qualityId = it },
                )
                AudioSection(
                    audios = options.audios,
                    selectedIds = audioIds,
                    onToggle = { id, checked -> audioIds = if (checked) audioIds + id else audioIds - id },
                )
            }
            FormatSection(formats = formats, selected = effectiveFormat, onSelect = { format = it })
            DestinationRow(label = destination, onChange = { folderPicker.launch(null) })
            StartNowRow(checked = startNow, onCheckedChange = { startNow = it })

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.anime_dl_cancel)) }
                Button(
                    enabled = chosenCount > 0,
                    onClick = {
                        onConfirm(
                            DownloadChoice(
                                scope = scope,
                                videoVariantId = qualityId,
                                audioIds = audioIds.toList(),
                                format = effectiveFormat,
                                destinationUri = destinationUri,
                                startNow = startNow,
                            ),
                        )
                    },
                ) {
                    Text(stringResource(if (startNow) R.string.anime_dl_confirm else R.string.anime_dl_confirm_queue))
                }
            }
            Spacer(modifier = Modifier.height(8.dp).navigationBarsPadding())
        }
    }
}

/** Keterangan di bawah judul: sedang memuat pilihan kualitas, atau gagal dimuat. */
@Composable
private fun OptionsStatus(state: DownloadDialogState) {
    when {
        state.optionsLoading -> {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Text(
                text = stringResource(R.string.anime_dl_options_loading),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        state.optionsFailed -> Text(
            text = stringResource(R.string.anime_dl_options_failed),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
    }
}

private fun previewState(options: DownloadOptions? = previewOptions()) = DownloadDialogState(
    initialScope = DownloadScope.NEXT_N,
    allCount = 12,
    nextCount = 5,
    nextStartNumber = 6f,
    selectedCount = 0,
    selectedTotal = 0,
    batchSize = 5,
    defaultFormat = FileFormat.AUTO,
    qualityPreference = QualityPreference.HIGHEST,
    rootUri = null,
    options = options,
    optionsLoading = options == null,
)

private fun previewOptions() = DownloadOptions(
    qualities = listOf(
        VideoVariant("1080", "1080p", 1080, 4_500_000L, "https://example.com/a.m3u8", StreamKind.HLS),
        VideoVariant("720", "720p", 720, 2_500_000L, "https://example.com/b.m3u8", StreamKind.HLS),
    ),
    audios = listOf(
        AudioVariant("ja", "Jepang", "ja", "https://example.com/ja.m3u8"),
        AudioVariant("id", "Indonesia", "id", "https://example.com/id.m3u8"),
    ),
    subtitles = emptyList(),
    formats = listOf(FileFormat.AUTO, FileFormat.MP4, FileFormat.MKV),
    isAdaptive = true,
)

@Preview(showBackground = true, name = "Dialog Unduh")
@Composable
private fun DownloadDialogPreview() {
    YomiTheme(display = DisplaySettings()) {
        DownloadDialog(state = previewState(), onConfirm = {}, onDismiss = {})
    }
}

@Preview(showBackground = true, name = "Dialog Unduh memuat")
@Composable
private fun DownloadDialogLoadingPreview() {
    YomiTheme(display = DisplaySettings()) {
        DownloadDialog(state = previewState(options = null), onConfirm = {}, onDismiss = {})
    }
}
