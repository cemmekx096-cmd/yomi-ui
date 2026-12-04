package id.yomi.app.fake

import id.yomi.app.contract.AppStats
import id.yomi.app.contract.DownloadStatus
import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.SeriesOrigin
import id.yomi.app.contract.SeriesStatus
import id.yomi.app.contract.StatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Statistik palsu yang dihitung dari pustaka dan unduhan palsu, jadi ikut berubah saat UI mengubahnya. */
class FakeStatsRepository(
    private val library: FakeLibraryRepository,
    private val downloads: FakeDownloadManager,
) : StatsRepository {

    override fun stats(): Flow<AppStats> = combine(library.observeSnapshots(), downloads.observeTasks()) { snapshots, tasks ->
        val source = snapshots.filter { it.entry.origin == SeriesOrigin.SOURCE }
        val allEpisodes = snapshots.flatMap { it.episodes }
        val completed = tasks.filter { it.status == DownloadStatus.COMPLETED }
        AppStats(
            librarySize = source.count { it.favorite },
            watchedDurationMs = allEpisodes.filter { it.isWatched }.sumOf { it.durationMs ?: 0L },
            completedSeries = snapshots.count { it.episodes.isNotEmpty() && it.episodes.all { episode -> episode.isWatched } },
            inGlobalUpdate = source.count { it.favorite && it.entry.status == SeriesStatus.ONGOING },
            startedSeries = snapshots.count { snapshot -> snapshot.episodes.any { it.isWatched || it.watchedPositionMs > 0 } },
            localSeries = snapshots.count { it.entry.origin == SeriesOrigin.LOCAL },
            totalEpisodes = allEpisodes.size,
            watchedEpisodes = allEpisodes.count { it.isWatched },
            downloadedEpisodes = allEpisodes.count { it.downloadState == EpisodeDownloadState.COMPLETED },
            downloadedBytes = completed.sumOf { it.totalBytes },
            completedDownloads = completed.size,
            failedDownloads = tasks.count { it.status == DownloadStatus.FAILED },
            averageSpeedBytesPerSec = 2_400_000L,
        )
    }
}
