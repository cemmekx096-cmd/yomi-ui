// path: app/src/main/java/id/yomi/app/fake/FakeDownloadManager.kt
package id.yomi.app.fake

import id.yomi.app.contract.AudioVariant
import id.yomi.app.contract.CompletedDownload
import id.yomi.app.contract.ConnectionInfo
import id.yomi.app.contract.DatedGroup
import id.yomi.app.contract.DownloadKind
import id.yomi.app.contract.DownloadManager
import id.yomi.app.contract.DownloadOptions
import id.yomi.app.contract.DownloadRequest
import id.yomi.app.contract.DownloadStatus
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.FileFormat
import id.yomi.app.contract.PartStateKind
import id.yomi.app.contract.SegmentProgress
import id.yomi.app.contract.SegmentSummary
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.SettingsRepository
import id.yomi.app.contract.StreamKind
import id.yomi.app.contract.SubtitleVariant
import id.yomi.app.contract.TaskDetail
import id.yomi.app.contract.TaskId
import id.yomi.app.contract.TaskState
import id.yomi.app.contract.VideoVariant
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Pengelola unduhan palsu. Bila [scope] diberikan, kemajuan unduhan disimulasikan tiap 700 ms
 * (bar progres bergerak). Tanpa [scope], kemajuan hanya terjadi lewat [tick] (untuk tes).
 * Mode penyamaran: unduhan yang selesai tidak dicatat di daftar Selesai.
 */
class FakeDownloadManager(
    private val seed: FakeSeed,
    private val settings: SettingsRepository,
    scope: CoroutineScope? = null,
    private val clock: () -> Long = { System.currentTimeMillis() },
) : DownloadManager {

    private val counter = AtomicInteger(100)
    private val tasks = MutableStateFlow(initialTasks())

    init {
        scope?.launch {
            while (isActive) {
                delay(TICK_MS)
                tick()
            }
        }
    }

    /** Untuk FakeStatsRepository. */
    fun observeTasks(): Flow<List<FakeTask>> = tasks

    /** Satu detak simulasi kemajuan unduhan. */
    fun tick() {
        val incognito = settings.settings.value.incognito
        val maxConcurrent = settings.settings.value.downloads.maxConcurrentTasks
        tasks.update { current ->
            val completedBefore = current.filter { it.status == DownloadStatus.COMPLETED }.map { it.id }.toSet()
            val next = FakeDownloadLogic.advance(current, maxConcurrent, clock())
            if (incognito) {
                next.filterNot { it.status == DownloadStatus.COMPLETED && it.id !in completedBefore }
            } else {
                next
            }
        }
    }

    private fun newTaskId(): TaskId = TaskId("task-${counter.incrementAndGet()}")

    private fun taskFor(
        episodeId: EpisodeId,
        status: DownloadStatus,
        percent: Int,
        completedAt: Long? = null,
        error: String? = null,
    ): FakeTask {
        val number = FakeSeed.episodeNumber(episodeId) ?: 1
        val entry = seed.entryOfEpisode(episodeId)
        return FakeTask(
            id = newTaskId(),
            episodeId = episodeId,
            seriesId = FakeSeed.seriesIdOf(episodeId),
            seriesTitle = entry?.title ?: "Judul tidak dikenal",
            episodeLabel = "Episode $number",
            status = status,
            percent = percent,
            totalBytes = 150_000_000L + number * 12_000_000L,
            kind = if (number % 2 == 0) DownloadKind.HLS else DownloadKind.HTTP_RANGE,
            error = error,
            completedAtMillis = completedAt,
        )
    }

    private fun initialTasks(): List<FakeTask> {
        val entries = seed.sourceEntries
        if (entries.isEmpty()) return emptyList()
        val now = clock()
        fun episode(index: Int, number: Int) = FakeSeed.episodeId(entries[index % entries.size].id, number)
        return listOf(
            taskFor(episode(0, 6), DownloadStatus.RUNNING, 35),
            taskFor(episode(1, 2), DownloadStatus.QUEUED, 0),
            taskFor(episode(2, 4), DownloadStatus.PAUSED, 60),
            taskFor(episode(3, 3), DownloadStatus.FAILED, 12, error = "Server menolak (HTTP 403)"),
            taskFor(episode(0, 1), DownloadStatus.COMPLETED, 100, completedAt = now - 3_600_000L),
            taskFor(episode(1, 1), DownloadStatus.COMPLETED, 100, completedAt = now - 30L * 3_600_000L),
        )
    }

    // --- Opsi dan antrean ---

    override suspend fun options(episodeId: EpisodeId): DownloadOptions {
        val video = seed.videoFor(episodeId)
        val url = video?.url ?: "https://example.com/video.m3u8"
        return DownloadOptions(
            qualities = listOf(
                VideoVariant("1080", "1080p", 1080, 4_500_000L, url, StreamKind.HLS),
                VideoVariant("720", "720p", 720, 2_500_000L, url, StreamKind.HLS),
                VideoVariant("360", "360p", 360, 800_000L, url, StreamKind.HLS),
            ),
            audios = listOf(
                AudioVariant("ja", "Jepang", "ja", "https://example.com/audio-ja.m3u8"),
                AudioVariant("id", "Indonesia", "id", "https://example.com/audio-id.m3u8"),
            ),
            subtitles = listOf(SubtitleVariant("sub-id", "Indonesia", "id", "https://example.com/id.vtt", "text/vtt")),
            formats = listOf(FileFormat.AUTO, FileFormat.MP4, FileFormat.MKV),
            isAdaptive = true,
        )
    }

    override suspend fun enqueue(requests: List<DownloadRequest>): List<TaskId> {
        val created = requests.map { request ->
            taskFor(
                episodeId = request.episodeId,
                status = if (request.startImmediately) DownloadStatus.QUEUED else DownloadStatus.PAUSED,
                percent = 0,
            )
        }
        tasks.update { it + created }
        return created.map { it.id }
    }

    private fun edit(transform: (FakeTask) -> FakeTask?) {
        tasks.update { current -> current.mapNotNull(transform) }
    }

    private fun editOne(id: TaskId, transform: (FakeTask) -> FakeTask?) = edit { task ->
        if (task.id == id) transform(task) else task
    }

    override suspend fun pause(id: TaskId) = editOne(id) { task ->
        if (task.status == DownloadStatus.RUNNING || task.status == DownloadStatus.QUEUED) {
            task.copy(status = DownloadStatus.PAUSED)
        } else {
            task
        }
    }

    override suspend fun resume(id: TaskId) = editOne(id) { task ->
        if (task.status == DownloadStatus.PAUSED) task.copy(status = DownloadStatus.QUEUED) else task
    }

    override suspend fun retry(id: TaskId) = editOne(id) { task ->
        if (task.status == DownloadStatus.FAILED) task.copy(status = DownloadStatus.QUEUED, error = null) else task
    }

    /** Menghentikan dan menghapus file yang sudah terunduh, lalu mengeluarkan dari antrean. */
    override suspend fun cancel(id: TaskId) = editOne(id) { task ->
        if (task.status == DownloadStatus.COMPLETED) task else null
    }

    override suspend fun cancelAllForSeries(seriesId: SeriesId) = edit { task ->
        if (task.seriesId == seriesId && task.status != DownloadStatus.COMPLETED) null else task
    }

    override suspend fun moveUp(id: TaskId) {
        tasks.update { FakeDownloadLogic.move(it, id, up = true) }
    }

    override suspend fun moveDown(id: TaskId) {
        tasks.update { FakeDownloadLogic.move(it, id, up = false) }
    }

    override suspend fun pauseAll() = edit { task ->
        if (task.status == DownloadStatus.RUNNING || task.status == DownloadStatus.QUEUED) {
            task.copy(status = DownloadStatus.PAUSED)
        } else {
            task
        }
    }

    override suspend fun resumeAll() = edit { task ->
        if (task.status == DownloadStatus.PAUSED) task.copy(status = DownloadStatus.QUEUED) else task
    }

    override suspend fun cancelAll() = edit { task ->
        if (task.status == DownloadStatus.COMPLETED) task else null
    }

    // --- Pengamatan ---

    private fun stateOf(task: FakeTask, position: Int): TaskState {
        val done = task.totalBytes * task.percent / 100
        val speed = if (task.status == DownloadStatus.RUNNING) SPEED_BYTES_PER_SEC else 0L
        return TaskState(
            id = task.id,
            episodeId = task.episodeId,
            seriesId = task.seriesId,
            seriesTitle = task.seriesTitle,
            episodeLabel = task.episodeLabel,
            status = task.status,
            percent = task.percent,
            bytesDone = done,
            bytesTotal = task.totalBytes,
            speedBytesPerSec = speed,
            etaSeconds = if (speed > 0) (task.totalBytes - done) / speed else null,
            queuePosition = position,
            error = task.error,
        )
    }

    override fun observeQueue(): Flow<List<TaskState>> = tasks.map { current ->
        current.filter { it.status != DownloadStatus.COMPLETED }.mapIndexed { index, task -> stateOf(task, index + 1) }
    }

    override fun observeCompleted(): Flow<List<DatedGroup<CompletedDownload>>> = tasks.map { current ->
        val items = current.filter { it.status == DownloadStatus.COMPLETED }.map { task ->
            val completedAt = task.completedAtMillis ?: clock()
            completedAt to CompletedDownload(
                taskId = task.id,
                episodeId = task.episodeId,
                seriesId = task.seriesId,
                seriesTitle = task.seriesTitle,
                episodeLabel = task.episodeLabel,
                sizeBytes = task.totalBytes,
                format = "mp4",
                sourceName = FakeSeed.SOURCE_NAME,
                completedAtMillis = completedAt,
                fileExists = true,
                fileUri = "file:///fake/download/${task.seriesId.value}/${task.episodeLabel}.mp4",
            )
        }
        FakeLogic.groupByDay(items, FakeLogic.zoneOffsetAt(clock()))
    }

    override fun observeDetail(id: TaskId): Flow<TaskDetail?> = tasks.map { current ->
        val task = current.firstOrNull { it.id == id } ?: return@map null
        val active = current.filter { it.status != DownloadStatus.COMPLETED }
        val position = active.indexOfFirst { it.id == id } + 1
        detailOf(task, position)
    }

    private fun detailOf(task: FakeTask, position: Int): TaskDetail {
        val hls = task.kind == DownloadKind.HLS
        val isRunning = task.status == DownloadStatus.RUNNING
        val segments = if (hls) {
            val total = SEGMENT_COUNT
            val done = total * task.percent / 100
            val parallel = if (isRunning) minOf(settings.settings.value.downloads.hlsParallelSegments, total - done) else 0
            SegmentSummary(
                total = total,
                done = done,
                running = parallel,
                active = List(parallel) { offset ->
                    SegmentProgress(index = done + offset, percent = ((task.percent * 7 + offset * 23 + 11) % 90) + 5)
                },
                failed = if (task.status == DownloadStatus.FAILED) 1 else 0,
                map = List(total) { index ->
                    when {
                        index < done -> PartStateKind.DONE
                        index < done + parallel -> PartStateKind.RUNNING
                        else -> PartStateKind.PENDING
                    }
                },
            )
        } else {
            null
        }
        val connections = if (hls) {
            emptyList()
        } else {
            val count = settings.settings.value.downloads.connectionsPerFile.coerceAtLeast(1)
            val each = task.totalBytes / count
            List(count) { index ->
                ConnectionInfo(
                    index = index,
                    state = when {
                        task.percent >= 100 -> PartStateKind.DONE
                        task.status == DownloadStatus.RUNNING -> PartStateKind.RUNNING
                        else -> PartStateKind.PENDING
                    },
                    bytesDone = each * (task.percent + (index - 1) * 6).coerceIn(0, 100) / 100,
                    bytesTotal = each,
                )
            }
        }
        return TaskDetail(
            task = stateOf(task, position),
            fileName = "${task.seriesTitle} - ${task.episodeLabel}.mp4",
            kind = task.kind,
            supportsResume = true,
            connections = connections,
            segments = segments,
        )
    }

    // --- Daftar Selesai ---

    override suspend fun removeFromCompleted(ids: Set<TaskId>) = edit { task ->
        if (task.id in ids && task.status == DownloadStatus.COMPLETED) null else task
    }

    override suspend fun deleteFiles(ids: Set<TaskId>) = edit { task ->
        if (task.id in ids && task.status == DownloadStatus.COMPLETED) null else task
    }

    override suspend fun clearCompleted() = edit { task ->
        if (task.status == DownloadStatus.COMPLETED) null else task
    }

    override suspend fun deleteEpisodeDownload(episodeId: EpisodeId) = edit { task ->
        if (task.episodeId == episodeId && task.status == DownloadStatus.COMPLETED) null else task
    }

    companion object {
        const val TICK_MS = 700L
        private const val SPEED_BYTES_PER_SEC = 2_400_000L
        private const val SEGMENT_COUNT = 120
        private const val CONNECTIONS = 4
    }
}
