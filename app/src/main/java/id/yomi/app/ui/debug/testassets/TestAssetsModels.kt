package id.yomi.app.ui.debug.testassets

import java.util.Locale

/** Status satu aset menurut index.json yang ditulis scripts/fetch_test_assets.py. */
enum class AssetStatus {
    OK,
    FAILED,
    STREAM_ONLY;

    companion object {
        fun fromIndex(value: String?): AssetStatus = when (value) {
            "ok" -> OK
            "stream" -> STREAM_ONLY
            else -> FAILED
        }
    }
}

enum class TestVideoKind {
    MP4,
    HLS;

    companion object {
        fun fromIndex(value: String?): TestVideoKind =
            if (value.equals("hls", ignoreCase = true)) HLS else MP4
    }
}

data class TestPoster(
    val id: String,
    val title: String,
    /** Path relatif terhadap folder testassets, null bila gagal diunduh. */
    val assetPath: String?,
    val sizeBytes: Long,
    val status: AssetStatus,
    val note: String? = null,
)

data class TestVideo(
    val id: String,
    val label: String,
    val kind: TestVideoKind,
    val url: String,
    /** Path relatif terhadap folder testassets. Null untuk stream atau yang gagal. */
    val assetPath: String?,
    val sizeBytes: Long,
    val status: AssetStatus,
    val note: String? = null,
) {
    /** True bila berkasnya ikut di dalam APK dan bisa diputar sebagai file lokal. */
    val isBundled: Boolean
        get() = status == AssetStatus.OK && assetPath != null
}

/** Judul palsu untuk menguji tampilan. Status memakai nama yang sama dengan SeriesStatus di kontrak. */
data class TestSeries(
    val id: String,
    val title: String,
    val posterId: String,
    val description: String,
    val genres: List<String>,
    val status: String,
    val languageTag: String?,
    val languageLabel: String?,
    val episodeCount: Int,
    val isFavorite: Boolean,
    val watchedEpisodes: Int,
    val newEpisodeCount: Int,
    val downloadedEpisodes: Int,
)

data class TestAssetIndex(
    val generatedAt: String,
    val posters: List<TestPoster>,
    val videos: List<TestVideo>,
    val series: List<TestSeries>,
) {
    val postersOk: Int
        get() = posters.count { it.status == AssetStatus.OK }

    val videosBundled: Int
        get() = videos.count { it.isBundled }

    val videosStream: Int
        get() = videos.count { it.status == AssetStatus.STREAM_ONLY }

    val videosFailed: Int
        get() = videos.count { it.status == AssetStatus.FAILED }

    /** Total byte aset yang benar-benar ikut di dalam APK. */
    val bundledBytes: Long
        get() = posters.filter { it.status == AssetStatus.OK }.sumOf { it.sizeBytes } +
            videos.filter { it.isBundled }.sumOf { it.sizeBytes }

    val totalEpisodes: Int
        get() = series.sumOf { it.episodeCount }

    fun posterOf(series: TestSeries): TestPoster? = posters.firstOrNull { it.id == series.posterId }

    /** Video untuk episode ke-[episodeNumber] (mulai dari 1). Null bila tidak ada video. */
    fun videoForEpisode(episodeNumber: Int): TestVideo? {
        val position = episodeVideoIndex(episodeNumber, videos.size)
        return if (position < 0) null else videos[position]
    }
}

/**
 * Aturan pemetaan episode ke video: episode 1 memakai video pertama, episode 2 video kedua, dan
 * seterusnya, lalu berulang dari awal. Mengembalikan -1 bila masukan tidak valid.
 */
fun episodeVideoIndex(episodeNumber: Int, videoCount: Int): Int =
    if (episodeNumber < 1 || videoCount < 1) -1 else (episodeNumber - 1) % videoCount

/** Format ukuran untuk tampilan debug, contoh "1.5 KB". Memakai Locale.US agar hasil tetap sama. */
fun formatBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0)
    if (safe < 1024) return "$safe B"
    val kb = safe / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

sealed interface TestAssetsError {
    /** index.json belum ada: aset belum diunduh. */
    data object NotDownloaded : TestAssetsError

    data class Unreadable(val detail: String) : TestAssetsError
}

data class TestAssetsUiState(
    val index: TestAssetIndex? = null,
    val isLoading: Boolean = false,
    val error: TestAssetsError? = null,
)

interface TestAssetsActions {
    fun onBack()
}
