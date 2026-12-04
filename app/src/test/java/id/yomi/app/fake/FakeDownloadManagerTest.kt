package id.yomi.app.fake

import id.yomi.app.contract.DownloadRequest
import id.yomi.app.contract.DownloadStatus
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.TaskId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeDownloadManagerTest {

    private fun newManager(settings: FakeSettingsRepository = FakeSettingsRepository()) = FakeDownloadManager(
        seed = FakeTestHelpers.fallbackSeed(),
        settings = settings,
        scope = null,
        clock = { FakeTestHelpers.NOW },
    )

    private suspend fun FakeDownloadManager.queue() = observeQueue().first()

    private suspend fun FakeDownloadManager.completedCount() = observeCompleted().first().sumOf { it.items.size }

    @Test
    fun awal_empatAktifDanDuaSelesai() = runBlocking {
        val manager = newManager()
        val queue = manager.queue()
        assertEquals(
            listOf(DownloadStatus.RUNNING, DownloadStatus.QUEUED, DownloadStatus.PAUSED, DownloadStatus.FAILED),
            queue.map { it.status },
        )
        assertEquals(listOf(1, 2, 3, 4), queue.map { it.queuePosition })
        assertEquals(2, manager.completedCount())
        assertNotNull(queue.first { it.status == DownloadStatus.FAILED }.error)
    }

    @Test
    fun jedaLanjutDanCoba() = runBlocking {
        val manager = newManager()
        manager.pause(TaskId("task-101"))
        assertEquals(DownloadStatus.PAUSED, manager.queue().first { it.id.value == "task-101" }.status)
        manager.resume(TaskId("task-101"))
        assertEquals(DownloadStatus.QUEUED, manager.queue().first { it.id.value == "task-101" }.status)
        manager.retry(TaskId("task-104"))
        val retried = manager.queue().first { it.id.value == "task-104" }
        assertEquals(DownloadStatus.QUEUED, retried.status)
        assertNull(retried.error)
    }

    @Test
    fun batalMenghapusDariAntrean() = runBlocking {
        val manager = newManager()
        manager.cancel(TaskId("task-102"))
        assertEquals(3, manager.queue().size)
        manager.cancelAllForSeries(SeriesId("demo:sampel-satu"))
        assertEquals(listOf("task-103"), manager.queue().map { it.id.value })
        assertEquals(2, manager.completedCount())
    }

    @Test
    fun jedaSemuaDanLanjutkanSemua() = runBlocking {
        val manager = newManager()
        manager.pauseAll()
        assertEquals(
            listOf(DownloadStatus.PAUSED, DownloadStatus.PAUSED, DownloadStatus.PAUSED, DownloadStatus.FAILED),
            manager.queue().map { it.status },
        )
        manager.resumeAll()
        assertEquals(
            listOf(DownloadStatus.QUEUED, DownloadStatus.QUEUED, DownloadStatus.QUEUED, DownloadStatus.FAILED),
            manager.queue().map { it.status },
        )
    }

    @Test
    fun pindahkanUrutan() = runBlocking {
        val manager = newManager()
        manager.moveDown(TaskId("task-101"))
        assertEquals(listOf("task-102", "task-101"), manager.queue().take(2).map { it.id.value })
        manager.moveUp(TaskId("task-101"))
        assertEquals(listOf("task-101", "task-102"), manager.queue().take(2).map { it.id.value })
    }

    @Test
    fun enqueue_menambahAntrean() = runBlocking {
        val manager = newManager()
        val ids = manager.enqueue(
            listOf(
                DownloadRequest(FakeSeed.episodeId(SeriesId("demo:sampel-dua"), 5)),
                DownloadRequest(FakeSeed.episodeId(SeriesId("demo:sampel-dua"), 6), startImmediately = false),
            ),
        )
        assertEquals(2, ids.size)
        val queue = manager.queue()
        assertEquals(6, queue.size)
        assertEquals(DownloadStatus.QUEUED, queue[4].status)
        assertEquals(DownloadStatus.PAUSED, queue[5].status)
        assertEquals("Judul Sampel Dua", queue[4].seriesTitle)
    }

    @Test
    fun tick_antreanNaikDanBergerak() = runBlocking {
        val manager = newManager()
        manager.tick()
        val queue = manager.queue()
        assertEquals(
            listOf(DownloadStatus.RUNNING, DownloadStatus.RUNNING, DownloadStatus.PAUSED, DownloadStatus.FAILED),
            queue.map { it.status },
        )
        assertEquals(listOf(39, 4, 60, 12), queue.map { it.percent })
    }

    @Test
    fun tick_selesaiMasukDaftarSelesai() = runBlocking {
        val manager = newManager()
        repeat(17) { manager.tick() }
        assertEquals(3, manager.completedCount())
        assertTrue(manager.queue().none { it.id.value == "task-101" })
    }

    @Test
    fun modePenyamaran_unduhanSelesaiTidakDicatat() = runBlocking {
        val settings = FakeSettingsRepository()
        settings.update { it.copy(incognito = true) }
        val manager = newManager(settings)
        repeat(40) { manager.tick() }
        assertEquals(listOf("task-103", "task-104"), manager.queue().map { it.id.value })
        assertEquals(2, manager.completedCount())
    }

    @Test
    fun daftarSelesai_hapusSatuDanSemua() = runBlocking {
        val manager = newManager()
        val first = manager.observeCompleted().first().flatMap { it.items }.first()
        manager.removeFromCompleted(setOf(first.taskId))
        assertEquals(1, manager.completedCount())
        manager.clearCompleted()
        assertEquals(0, manager.completedCount())
    }

    @Test
    fun detail_hlsMemilikiSegmenDanHttpMemilikiKoneksi() = runBlocking {
        val manager = newManager()
        val hls = manager.observeDetail(TaskId("task-101")).first()!!
        assertEquals(120, hls.segments?.total)
        assertEquals(120, hls.segments?.map?.size)
        assertEquals(42, hls.segments?.done)
        assertTrue(hls.connections.isEmpty())
        val http = manager.observeDetail(TaskId("task-104")).first()!!
        assertNull(http.segments)
        assertEquals(4, http.connections.size)
        assertNull(manager.observeDetail(TaskId("task-999")).first())
    }

    @Test
    fun opsi_dialogUnduh() = runBlocking {
        val options = newManager().options(FakeSeed.episodeId(SeriesId("demo:sampel-satu"), 1))
        assertEquals(3, options.qualities.size)
        assertEquals(2, options.audios.size)
        assertTrue(options.isAdaptive)
    }
}
