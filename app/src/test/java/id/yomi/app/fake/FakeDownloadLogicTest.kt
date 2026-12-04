package id.yomi.app.fake

import id.yomi.app.contract.DownloadKind
import id.yomi.app.contract.DownloadStatus
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.TaskId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FakeDownloadLogicTest {

    private fun task(id: String, status: DownloadStatus, percent: Int = 0) = FakeTask(
        id = TaskId(id),
        episodeId = EpisodeId("demo:x#1"),
        seriesId = SeriesId("demo:x"),
        seriesTitle = "X",
        episodeLabel = "Episode 1",
        status = status,
        percent = percent,
        totalBytes = 100_000_000L,
        kind = DownloadKind.HLS,
    )

    @Test
    fun advance_antreanNaikBilaAdaSlot() {
        val result = FakeDownloadLogic.advance(
            listOf(task("a", DownloadStatus.QUEUED), task("b", DownloadStatus.QUEUED), task("c", DownloadStatus.QUEUED)),
            maxConcurrent = 2,
            nowMillis = 0L,
        )
        assertEquals(
            listOf(DownloadStatus.RUNNING, DownloadStatus.RUNNING, DownloadStatus.QUEUED),
            result.map { it.status },
        )
    }

    @Test
    fun advance_slotPenuhTidakMenaikkanAntrean() {
        val result = FakeDownloadLogic.advance(
            listOf(task("a", DownloadStatus.RUNNING, 10), task("b", DownloadStatus.QUEUED)),
            maxConcurrent = 1,
            nowMillis = 0L,
        )
        assertEquals(DownloadStatus.RUNNING, result[0].status)
        assertEquals(10 + FakeDownloadLogic.STEP_PERCENT, result[0].percent)
        assertEquals(DownloadStatus.QUEUED, result[1].status)
    }

    @Test
    fun advance_selesaiDiSeratusPersen() {
        val result = FakeDownloadLogic.advance(listOf(task("a", DownloadStatus.RUNNING, 98)), 2, nowMillis = 777L)
        assertEquals(DownloadStatus.COMPLETED, result[0].status)
        assertEquals(100, result[0].percent)
        assertEquals(777L, result[0].completedAtMillis)
    }

    @Test
    fun advance_jedaDanGagalTidakBergerak() {
        val result = FakeDownloadLogic.advance(
            listOf(task("a", DownloadStatus.PAUSED, 40), task("b", DownloadStatus.FAILED, 12)),
            maxConcurrent = 2,
            nowMillis = 0L,
        )
        assertEquals(listOf(40, 12), result.map { it.percent })
        assertEquals(listOf(DownloadStatus.PAUSED, DownloadStatus.FAILED), result.map { it.status })
    }

    @Test
    fun move_geserKeBawahDanKeAtas() {
        val tasks = listOf(task("a", DownloadStatus.RUNNING), task("b", DownloadStatus.QUEUED), task("c", DownloadStatus.PAUSED))
        val down = FakeDownloadLogic.move(tasks, TaskId("a"), up = false)
        assertEquals(listOf("b", "a", "c"), down.map { it.id.value })
        val up = FakeDownloadLogic.move(down, TaskId("c"), up = true)
        assertEquals(listOf("b", "c", "a"), up.map { it.id.value })
    }

    @Test
    fun move_diUjungTidakBerubah() {
        val tasks = listOf(task("a", DownloadStatus.RUNNING), task("b", DownloadStatus.QUEUED))
        assertEquals(tasks, FakeDownloadLogic.move(tasks, TaskId("a"), up = true))
        assertEquals(tasks, FakeDownloadLogic.move(tasks, TaskId("b"), up = false))
        assertEquals(tasks, FakeDownloadLogic.move(tasks, TaskId("tidak-ada"), up = true))
    }

    @Test
    fun move_yangSelesaiTidakIkutUrutan() {
        val tasks = listOf(task("a", DownloadStatus.RUNNING), task("done", DownloadStatus.COMPLETED, 100), task("b", DownloadStatus.QUEUED))
        val moved = FakeDownloadLogic.move(tasks, TaskId("a"), up = false)
        assertEquals(listOf("b", "done", "a"), moved.map { it.id.value })
        assertNull(moved.firstOrNull { it.id.value == "a" }?.completedAtMillis)
    }
}
