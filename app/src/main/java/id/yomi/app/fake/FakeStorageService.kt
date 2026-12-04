package id.yomi.app.fake

import id.yomi.app.contract.ReindexResult
import id.yomi.app.contract.StorageService
import id.yomi.app.contract.StorageUsage
import id.yomi.app.contract.EpisodeDownloadState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Penyimpanan palsu: angka tetap, tidak menyentuh berkas apa pun. */
class FakeStorageService(
    private val seed: FakeSeed,
    private val latencyMs: Long = 400L,
) : StorageService {
    private val root = MutableStateFlow<String?>("content://fake/Yomi")

    override val rootUri: Flow<String?> = root

    override suspend fun setRoot(uri: String): Result<Unit> {
        delay(latencyMs)
        root.value = uri
        return Result.success(Unit)
    }

    override suspend fun usage(): StorageUsage = StorageUsage(
        rootLabel = "Penyimpanan internal/Yomi",
        freeBytes = 48L * GIB,
        totalBytes = 128L * GIB,
        appBytes = 3L * GIB + 200L * MIB,
    )

    override suspend fun clearCache(): Long {
        delay(latencyMs)
        return 52L * MIB
    }

    override suspend fun reindexDownloads(): ReindexResult {
        delay(latencyMs)
        val downloaded = seed.sourceEntries.filter { entry ->
            entry.episodes.any { it.downloadState == EpisodeDownloadState.COMPLETED }
        }
        return ReindexResult(
            seriesFound = downloaded.size,
            episodesFound = downloaded.sumOf { entry ->
                entry.episodes.count { it.downloadState == EpisodeDownloadState.COMPLETED }
            },
        )
    }

    override suspend fun scanLocal(): Int {
        delay(latencyMs)
        return seed.localEntries.size
    }

    private companion object {
        const val MIB = 1024L * 1024L
        const val GIB = 1024L * MIB
    }
}
