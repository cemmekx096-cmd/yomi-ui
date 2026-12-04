package id.yomi.app.fake

import id.yomi.app.contract.DownloadKind
import id.yomi.app.contract.DownloadStatus
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.TaskId

/** Satu unduhan palsu (bentuk internal FakeDownloadManager). */
data class FakeTask(
    val id: TaskId,
    val episodeId: EpisodeId,
    val seriesId: SeriesId,
    val seriesTitle: String,
    val episodeLabel: String,
    val status: DownloadStatus,
    val percent: Int,
    val totalBytes: Long,
    val kind: DownloadKind,
    val error: String? = null,
    val completedAtMillis: Long? = null,
)

/** Aturan antrean unduhan palsu. Murni, supaya bisa dites tanpa coroutine. */
object FakeDownloadLogic {
    const val STEP_PERCENT = 4

    /**
     * Satu "detak" simulasi: antrean (QUEUED) naik jadi RUNNING selama masih ada slot
     * ([maxConcurrent]), lalu tiap RUNNING maju [STEP_PERCENT] persen dan selesai di 100.
     */
    fun advance(tasks: List<FakeTask>, maxConcurrent: Int, nowMillis: Long): List<FakeTask> {
        var running = tasks.count { it.status == DownloadStatus.RUNNING || it.status == DownloadStatus.MERGING }
        val promoted = tasks.map { task ->
            if (task.status == DownloadStatus.QUEUED && running < maxConcurrent) {
                running++
                task.copy(status = DownloadStatus.RUNNING)
            } else {
                task
            }
        }
        return promoted.map { task ->
            if (task.status != DownloadStatus.RUNNING) {
                task
            } else {
                val next = (task.percent + STEP_PERCENT).coerceAtMost(100)
                if (next >= 100) {
                    task.copy(percent = 100, status = DownloadStatus.COMPLETED, completedAtMillis = nowMillis)
                } else {
                    task.copy(percent = next)
                }
            }
        }
    }

    /** Menggeser satu unduhan aktif ke atas atau ke bawah. Yang sudah selesai tidak ikut urutan. */
    fun move(tasks: List<FakeTask>, id: TaskId, up: Boolean): List<FakeTask> {
        val active = tasks.filter { it.status != DownloadStatus.COMPLETED }
        val from = active.indexOfFirst { it.id == id }
        val to = if (up) from - 1 else from + 1
        if (from < 0 || to !in active.indices) return tasks
        val swapped = active.toMutableList()
        java.util.Collections.swap(swapped, from, to)
        var cursor = 0
        return tasks.map { if (it.status != DownloadStatus.COMPLETED) swapped[cursor++] else it }
    }
}
