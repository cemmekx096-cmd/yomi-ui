// path: app/src/test/java/id/yomi/app/ui/downloads/DownloadInfoLogicTest.kt
package id.yomi.app.ui.downloads

import id.yomi.app.contract.ConnectionInfo
import id.yomi.app.contract.DownloadKind
import id.yomi.app.contract.DownloadStatus
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.PartStateKind
import id.yomi.app.contract.SegmentProgress
import id.yomi.app.contract.SegmentSummary
import id.yomi.app.contract.SeriesId
import id.yomi.app.contract.TaskDetail
import id.yomi.app.contract.TaskId
import id.yomi.app.contract.TaskState
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadInfoLogicTest {

    private fun task(status: DownloadStatus = DownloadStatus.RUNNING, percent: Int = 8, bytesDone: Long = 6_267_000L) = TaskState(
        id = TaskId("t"),
        episodeId = EpisodeId("e"),
        seriesId = SeriesId("s"),
        seriesTitle = "Judul",
        episodeLabel = "Episode 1",
        status = status,
        percent = percent,
        bytesDone = bytesDone,
        bytesTotal = 71_680_000L,
        speedBytesPerSec = 1_070_000L,
        etaSeconds = 61L,
        queuePosition = 1,
    )

    private fun httpDetail() = TaskDetail(
        task = task(),
        fileName = "a.mp4",
        kind = DownloadKind.HTTP_RANGE,
        supportsResume = true,
        connections = listOf(
            ConnectionInfo(0, PartStateKind.RUNNING, 292, 1000),
            ConnectionInfo(1, PartStateKind.RUNNING, 500, 1000),
            ConnectionInfo(2, PartStateKind.DONE, 1000, 1000),
            ConnectionInfo(3, PartStateKind.PENDING, 0, 1000),
        ),
        segments = null,
    )

    private fun hlsDetail() = TaskDetail(
        task = task(),
        fileName = "b.mp4",
        kind = DownloadKind.HLS,
        supportsResume = true,
        connections = emptyList(),
        segments = SegmentSummary(
            total = 120,
            done = 42,
            running = 4,
            failed = 0,
            map = List(120) { index ->
                when {
                    index < 42 -> PartStateKind.DONE
                    index < 46 -> PartStateKind.RUNNING
                    else -> PartStateKind.PENDING
                }
            },
            active = listOf(SegmentProgress(42, 10), SegmentProgress(43, 55), SegmentProgress(44, 70), SegmentProgress(45, 99)),
        ),
    )

    // ---- aksi utama ----

    @Test
    fun infoPrimaryAction_sesuaiStatus() {
        assertEquals(InfoAction.PAUSE, infoPrimaryAction(DownloadStatus.RUNNING))
        assertEquals(InfoAction.PAUSE, infoPrimaryAction(DownloadStatus.QUEUED))
        assertEquals(InfoAction.RESUME, infoPrimaryAction(DownloadStatus.PAUSED))
        assertEquals(InfoAction.RETRY, infoPrimaryAction(DownloadStatus.FAILED))
        assertNull(infoPrimaryAction(DownloadStatus.MERGING))
        assertNull(infoPrimaryAction(DownloadStatus.COMPLETED))
    }

    // ---- ringkasan ----

    @Test
    fun percentOf_batas() {
        assertEquals(25, percentOf(50, 200))
        assertEquals(0, percentOf(5, 0))
        assertEquals(100, percentOf(500, 200))
        assertEquals(0, percentOf(-5, 200))
    }

    @Test
    fun downloadedSummary_byteDanPersen() {
        assertEquals("5.98 MiB (8%)", downloadedSummary(task(), Locale.US))
    }

    // ---- koneksi (file utuh) ----

    @Test
    fun partRows_koneksiHanyaYangAktifBilaTidakTunjukkanSemua() {
        val rows = partRows(httpDetail(), showAll = false)
        assertEquals(listOf("01", "02"), rows.map { it.label })
        assertTrue(rows.all { it.state == PartStateKind.RUNNING })
    }

    @Test
    fun partRows_koneksiSemuaBilaDitunjukkan() {
        val rows = partRows(httpDetail(), showAll = true)
        assertEquals(listOf("01", "02", "03", "04"), rows.map { it.label })
        assertEquals(listOf(29, 50, 100, 0), rows.map { it.percent })
        assertEquals(292L, rows[0].bytesDone)
        assertEquals(1000L, rows[0].bytesTotal)
    }

    @Test
    fun hitungan_koneksi() {
        val detail = httpDetail()
        assertEquals(4, partCount(detail))
        assertEquals(2, activePartCount(detail))
        assertEquals(
            listOf(PartStateKind.RUNNING, PartStateKind.RUNNING, PartStateKind.DONE, PartStateKind.PENDING),
            stripStates(detail),
        )
    }

    // ---- segmen (HLS) ----

    @Test
    fun partRows_segmenAktifSaja() {
        val rows = partRows(hlsDetail(), showAll = false)
        assertEquals(listOf("043", "044", "045", "046"), rows.map { it.label })
        assertEquals(listOf(10, 55, 70, 99), rows.map { it.percent })
        assertNull(rows[0].bytesDone)
    }

    @Test
    fun partRows_semuaSegmen() {
        val rows = partRows(hlsDetail(), showAll = true)
        assertEquals(120, rows.size)
        assertEquals("001", rows.first().label)
        assertEquals("120", rows.last().label)
        assertEquals(100, rows[0].percent)
        assertEquals(PartStateKind.RUNNING, rows[42].state)
        assertEquals(10, rows[42].percent)
        assertEquals(0, rows.last().percent)
    }

    @Test
    fun partRows_segmenBerjalanTanpaLaporanPersenDianggapNol() {
        val detail = hlsDetail().let { it.copy(segments = it.segments!!.copy(active = emptyList())) }
        assertEquals(listOf(0, 0, 0, 0), partRows(detail, showAll = false).map { it.percent })
    }

    @Test
    fun hitungan_segmen() {
        val detail = hlsDetail()
        assertEquals(120, partCount(detail))
        assertEquals(4, activePartCount(detail))
        assertEquals(120, stripStates(detail).size)
    }

    @Test
    fun tidakAdaYangAktif_daftarKosong() {
        val idle = httpDetail().copy(connections = httpDetail().connections.map { it.copy(state = PartStateKind.PENDING) })
        assertTrue(partRows(idle, showAll = false).isEmpty())
        assertEquals(4, partRows(idle, showAll = true).size)
    }
}
