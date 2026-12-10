// path: app/src/main/java/id/yomi/app/ui/downloads/DownloadInfoLogic.kt
package id.yomi.app.ui.downloads

import id.yomi.app.contract.DownloadStatus
import id.yomi.app.contract.PartStateKind
import id.yomi.app.contract.TaskDetail
import id.yomi.app.contract.TaskState
import java.util.Locale

/** Aksi utama di lembar Info: Jeda, Lanjut, atau Coba lagi. Null bila tidak ada yang berlaku. */
enum class InfoAction { PAUSE, RESUME, RETRY }

fun infoPrimaryAction(status: DownloadStatus): InfoAction? = when (status) {
    DownloadStatus.RUNNING, DownloadStatus.QUEUED -> InfoAction.PAUSE
    DownloadStatus.PAUSED -> InfoAction.RESUME
    DownloadStatus.FAILED -> InfoAction.RETRY
    DownloadStatus.MERGING, DownloadStatus.COMPLETED -> null
}

/** Satu baris koneksi (unduhan file utuh) atau segmen (HLS) di lembar Info. */
data class PartRow(
    /** "01" untuk koneksi, "043" untuk segmen (lebar mengikuti jumlah segmen). */
    val label: String,
    val state: PartStateKind,
    val percent: Int,
    /** Terisi untuk koneksi. Null untuk segmen (ukuran segmen tidak dilaporkan). */
    val bytesDone: Long?,
    val bytesTotal: Long?,
)

fun percentOf(done: Long, total: Long): Int =
    if (total <= 0L) 0 else (done * 100 / total).coerceIn(0L, 100L).toInt()

/** "5,98 MiB (8%)": byte terunduh dan persennya. */
fun downloadedSummary(task: TaskState, locale: Locale = Locale.getDefault()): String =
    "${formatFileSize(task.bytesDone, locale)} (${task.percent}%)"

/** Jumlah seluruh bagian: segmen (HLS) atau koneksi. */
fun partCount(detail: TaskDetail): Int = detail.segments?.total ?: detail.connections.size

/** Jumlah bagian yang sedang diunduh bersamaan. */
fun activePartCount(detail: TaskDetail): Int =
    detail.segments?.running ?: detail.connections.count { it.state == PartStateKind.RUNNING }

/** Warna per bagian untuk garis kecil di bawah bar: peta segmen (HLS) atau status tiap koneksi. */
fun stripStates(detail: TaskDetail): List<PartStateKind> =
    detail.segments?.map ?: detail.connections.map { it.state }

/**
 * Daftar baris di lembar Info. Bila [showAll] mati hanya bagian yang sedang diunduh; bila hidup semuanya.
 * Segmen yang selesai dihitung 100%, yang menunggu 0%, dan yang berjalan memakai persen dari engine.
 */
fun partRows(detail: TaskDetail, showAll: Boolean): List<PartRow> {
    val segments = detail.segments
    val rows = if (segments != null) {
        val width = segments.total.toString().length.coerceAtLeast(2)
        List(segments.total) { index ->
            val state = segments.map.getOrElse(index) { PartStateKind.PENDING }
            val percent = when (state) {
                PartStateKind.DONE -> 100
                PartStateKind.RUNNING -> segments.active.firstOrNull { it.index == index }?.percent ?: 0
                else -> 0
            }
            PartRow((index + 1).toString().padStart(width, '0'), state, percent.coerceIn(0, 100), null, null)
        }
    } else {
        detail.connections.map { connection ->
            PartRow(
                label = (connection.index + 1).toString().padStart(2, '0'),
                state = connection.state,
                percent = percentOf(connection.bytesDone, connection.bytesTotal),
                bytesDone = connection.bytesDone,
                bytesTotal = connection.bytesTotal,
            )
        }
    }
    return if (showAll) rows else rows.filter { it.state == PartStateKind.RUNNING }
}
