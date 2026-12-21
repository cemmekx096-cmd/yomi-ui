// path: app/src/main/java/id/yomi/app/ui/anime/DownloadDialogSections.kt
package id.yomi.app.ui.anime

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.yomi.app.R
import id.yomi.app.contract.AudioVariant
import id.yomi.app.contract.FileFormat
import id.yomi.app.contract.VideoVariant

private const val DISABLED_ALPHA = 0.38f

/** Judul satu bagian dialog. */
@Composable
fun DialogSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { heading() },
    )
}

/** Cakupan unduhan: Seluruh anime, Per N episode, dan (bila ada pilihan) yang dipilih. */
@Composable
fun ScopeSection(
    state: DownloadDialogState,
    selectedScope: DownloadScope,
    onScopeChange: (DownloadScope) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (state.selectedTotal > 0) {
            RadioRow(
                selected = selectedScope == DownloadScope.SELECTED,
                enabled = state.selectedCount > 0,
                label = stringResource(R.string.anime_dl_scope_selected, state.selectedCount),
                supporting = if (state.selectedCount == 0) stringResource(R.string.anime_dl_scope_selected_none) else null,
                onClick = { onScopeChange(DownloadScope.SELECTED) },
            )
        }
        RadioRow(
            selected = selectedScope == DownloadScope.NEXT_N,
            enabled = state.nextCount > 0,
            label = stringResource(R.string.anime_dl_scope_next, state.batchSize),
            supporting = nextSupporting(state),
            onClick = { onScopeChange(DownloadScope.NEXT_N) },
        )
        RadioRow(
            selected = selectedScope == DownloadScope.ALL,
            enabled = state.allCount > 0,
            label = stringResource(R.string.anime_dl_scope_all, state.allCount),
            supporting = if (state.allCount == 0) stringResource(R.string.anime_dl_scope_all_none) else null,
            onClick = { onScopeChange(DownloadScope.ALL) },
        )
        if (selectedScope != DownloadScope.SELECTED) {
            Text(
                text = stringResource(R.string.anime_dl_long_press_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun nextSupporting(state: DownloadDialogState): String {
    val start = state.nextStartNumber ?: return stringResource(R.string.anime_dl_scope_next_none)
    return stringResource(R.string.anime_dl_scope_next_hint, formatEpisodeNumber(start), state.nextCount)
}

/**
 * Kualitas video. Pilihan pertama (null) adalah "Otomatis" untuk HLS adaptif atau "Tertinggi" untuk lainnya.
 * Disembunyikan bila hanya ada satu kualitas dan bukan adaptif, karena tidak ada yang bisa dipilih.
 */
@Composable
fun QualitySection(
    qualities: List<VideoVariant>,
    isAdaptive: Boolean,
    selectedId: String?,
    onSelect: (String?) -> Unit,
) {
    if (qualities.size <= 1 && !isAdaptive) return
    DialogSectionTitle(stringResource(R.string.anime_dl_section_quality))
    RadioRow(
        selected = selectedId == null,
        label = stringResource(if (isAdaptive) R.string.anime_dl_quality_auto else R.string.anime_dl_quality_highest),
        onClick = { onSelect(null) },
    )
    qualities.forEach { variant ->
        RadioRow(
            selected = selectedId == variant.id,
            label = variant.label,
            onClick = { onSelect(variant.id) },
        )
    }
}

/** Audio: boleh lebih dari satu (HLS multi-audio). Disembunyikan bila hanya ada satu atau tidak ada. */
@Composable
fun AudioSection(
    audios: List<AudioVariant>,
    selectedIds: Set<String>,
    onToggle: (String, Boolean) -> Unit,
) {
    if (audios.size <= 1) return
    DialogSectionTitle(stringResource(R.string.anime_dl_section_audio))
    audios.forEach { audio ->
        CheckboxRow(
            checked = audio.id in selectedIds,
            label = audio.label,
            onCheckedChange = { onToggle(audio.id, it) },
        )
    }
    Text(
        text = stringResource(R.string.anime_dl_audio_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

/** Format berkas. MKV diberi catatan karena baru berfungsi bila engine punya modul ffmpeg. */
@Composable
fun FormatSection(
    formats: List<FileFormat>,
    selected: FileFormat,
    onSelect: (FileFormat) -> Unit,
) {
    DialogSectionTitle(stringResource(R.string.anime_dl_section_format))
    formats.forEach { format ->
        RadioRow(
            selected = selected == format,
            label = stringResource(formatLabel(format)),
            supporting = if (format == FileFormat.MKV) stringResource(R.string.anime_dl_format_mkv_hint) else null,
            onClick = { onSelect(format) },
        )
    }
}

private fun formatLabel(format: FileFormat): Int = when (format) {
    FileFormat.AUTO -> R.string.anime_dl_format_auto
    FileFormat.MP4 -> R.string.anime_dl_format_mp4
    FileFormat.MKV -> R.string.anime_dl_format_mkv
}

/** Direktori tujuan: nama folder sekarang dan tombol Ubah yang membuka pemilih folder sistem. */
@Composable
fun DestinationRow(
    label: String,
    onChange: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(R.string.anime_dl_section_destination), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onChange) { Text(stringResource(R.string.anime_dl_dest_change)) }
    }
}

/** Sakelar "Mulai unduh": mati berarti unduhan hanya masuk antrean dalam keadaan dijeda. */
@Composable
fun StartNowRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(R.string.anime_dl_start_now), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.anime_dl_start_now_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun RadioRow(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    supporting: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CheckboxRow(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
