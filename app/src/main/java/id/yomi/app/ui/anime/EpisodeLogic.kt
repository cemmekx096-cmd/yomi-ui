// path: app/src/main/java/id/yomi/app/ui/anime/EpisodeLogic.kt
package id.yomi.app.ui.anime

import id.yomi.app.contract.Episode
import id.yomi.app.contract.EpisodeDisplay
import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.EpisodeId
import java.util.Locale

/** Nomor episode tanpa ".0" bila bulat: 5.0 jadi "5", 5.5 tetap "5.5". */
fun formatEpisodeNumber(number: Float): String =
    if (number % 1f == 0f) number.toInt().toString() else number.toString()

/** Jam penonton: "24:15" di bawah satu jam, "1:00:14" bila lebih. Nilai negatif dianggap 0. */
fun formatClock(millis: Long): String {
    val totalSeconds = millis.coerceAtLeast(0L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

/** Posisi tonton dan (bila diketahui) durasi total, sudah diformat untuk label "Progres". */
data class EpisodeProgress(val position: String, val duration: String?)

/** Label progres hanya untuk episode yang belum selesai ditonton tetapi sudah pernah dimulai. */
fun episodeProgress(episode: Episode): EpisodeProgress? {
    if (episode.isWatched || episode.watchedPositionMs <= 0L) return null
    val duration = episode.durationMs?.takeIf { it > 0L }
    return EpisodeProgress(
        position = formatClock(episode.watchedPositionMs),
        duration = duration?.let(::formatClock),
    )
}

/** Judul dipakai bila mode Tampilan = Judul dan episode memang punya judul. */
fun showsEpisodeTitle(episode: Episode, display: EpisodeDisplay): Boolean =
    display == EpisodeDisplay.TITLE && !episode.title.isNullOrBlank()

/** Bentuk ikon unduh di ujung kanan baris episode. */
enum class DownloadIndicator { START, SPINNER, RING, RING_PAUSED, DONE, FAILED }

fun downloadIndicator(state: EpisodeDownloadState): DownloadIndicator = when (state) {
    EpisodeDownloadState.NONE -> DownloadIndicator.START
    EpisodeDownloadState.QUEUED -> DownloadIndicator.SPINNER
    EpisodeDownloadState.DOWNLOADING -> DownloadIndicator.RING
    EpisodeDownloadState.PAUSED -> DownloadIndicator.RING_PAUSED
    EpisodeDownloadState.MERGING -> DownloadIndicator.SPINNER
    EpisodeDownloadState.COMPLETED -> DownloadIndicator.DONE
    EpisodeDownloadState.FAILED -> DownloadIndicator.FAILED
}

/** Isi menu ikon unduh menurut keadaan. NONE hanya punya START dan langsung dijalankan tanpa menu. */
fun downloadActionsFor(state: EpisodeDownloadState): List<EpisodeDownloadAction> = when (state) {
    EpisodeDownloadState.NONE -> listOf(EpisodeDownloadAction.START)
    EpisodeDownloadState.QUEUED -> listOf(EpisodeDownloadAction.CANCEL)
    EpisodeDownloadState.DOWNLOADING -> listOf(EpisodeDownloadAction.PAUSE, EpisodeDownloadAction.CANCEL)
    EpisodeDownloadState.PAUSED -> listOf(EpisodeDownloadAction.RESUME, EpisodeDownloadAction.CANCEL)
    EpisodeDownloadState.MERGING -> listOf(EpisodeDownloadAction.CANCEL)
    EpisodeDownloadState.COMPLETED -> listOf(EpisodeDownloadAction.DELETE)
    EpisodeDownloadState.FAILED -> listOf(EpisodeDownloadAction.RETRY, EpisodeDownloadAction.CANCEL)
}

/** Persen unduhan sebagai 0f..1f untuk cincin progres. */
fun downloadFraction(episode: Episode): Float = episode.downloadPercent.coerceIn(0, 100) / 100f

/** Ringkasan pilihan di mode pilih; menentukan ikon dan tombol di bilah aksi bawah. */
data class SelectionInfo(
    val count: Int,
    /** Semua yang dipilih sudah ditandai: tombol menjadi "hapus tanda". */
    val allBookmarked: Boolean,
    /** Semua yang dipilih sudah ditonton: tombol menjadi "tandai belum ditonton". */
    val allWatched: Boolean,
    /** Terisi hanya bila tepat satu episode dipilih (tombol tandai sebelumnya dan sesudahnya). */
    val singleId: EpisodeId?,
)

fun selectionInfo(episodes: List<Episode>, selected: Set<EpisodeId>): SelectionInfo {
    val chosen = episodes.filter { it.id in selected }
    return SelectionInfo(
        count = chosen.size,
        allBookmarked = chosen.isNotEmpty() && chosen.all { it.isBookmarked },
        allWatched = chosen.isNotEmpty() && chosen.all { it.isWatched },
        singleId = chosen.singleOrNull()?.id,
    )
}

fun toggleSelection(selected: Set<EpisodeId>, id: EpisodeId): Set<EpisodeId> =
    if (id in selected) selected - id else selected + id

fun selectionOfAll(episodes: List<Episode>): Set<EpisodeId> =
    episodes.mapTo(LinkedHashSet()) { it.id }

fun invertedSelection(episodes: List<Episode>, selected: Set<EpisodeId>): Set<EpisodeId> =
    episodes.filter { it.id !in selected }.mapTo(LinkedHashSet()) { it.id }

/** Buang pilihan yang episodenya sudah tidak tampil (misalnya tersaring). */
fun visibleSelection(selected: Set<EpisodeId>, episodes: List<Episode>): Set<EpisodeId> {
    if (selected.isEmpty()) return selected
    val visible = episodes.mapTo(HashSet()) { it.id }
    return selected.filterTo(LinkedHashSet()) { it in visible }
}
