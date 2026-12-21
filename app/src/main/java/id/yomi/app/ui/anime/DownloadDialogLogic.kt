// path: app/src/main/java/id/yomi/app/ui/anime/DownloadDialogLogic.kt
package id.yomi.app.ui.anime

import id.yomi.app.contract.DownloadOptions
import id.yomi.app.contract.DownloadRequest
import id.yomi.app.contract.Episode
import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.FileFormat
import id.yomi.app.contract.QualityPreference
import java.net.URLDecoder

/** Episode yang masih bisa diunduh: belum pernah, atau pernah gagal. Yang antre, berjalan, dijeda, atau selesai dilewati. */
fun isDownloadable(episode: Episode): Boolean =
    episode.downloadState == EpisodeDownloadState.NONE || episode.downloadState == EpisodeDownloadState.FAILED

/** Semua episode yang masih bisa diunduh, urut nomor naik. Cakupan "Seluruh anime". */
fun downloadableEpisodes(all: List<Episode>): List<Episode> =
    all.filter(::isDownloadable).sortedBy { it.number }

/**
 * Cakupan "Per N episode": mulai dari episode pertama yang belum ditonton, lalu ambil N episode berikutnya
 * yang masih bisa diunduh. [asumsi] dari rangkuman proyek: "dihitung dari episode pertama yang belum
 * ditonton atau belum diunduh". Kosong bila semua sudah ditonton.
 */
fun nextEpisodesToDownload(all: List<Episode>, count: Int): List<Episode> {
    if (count <= 0) return emptyList()
    val ordered = all.sortedBy { it.number }
    val start = ordered.indexOfFirst { !it.isWatched }
    if (start < 0) return emptyList()
    return ordered.drop(start).filter(::isDownloadable).take(count)
}

/** Episode yang benar-benar diunduh untuk satu cakupan, urut nomor naik. */
fun episodesForScope(
    scope: DownloadScope,
    all: List<Episode>,
    targets: Set<EpisodeId>,
    batchSize: Int,
): List<Episode> = when (scope) {
    DownloadScope.ALL -> downloadableEpisodes(all)
    DownloadScope.NEXT_N -> nextEpisodesToDownload(all, batchSize)
    DownloadScope.SELECTED -> all.filter { it.id in targets && isDownloadable(it) }.sortedBy { it.number }
}

/** Episode yang dipilih lewat pintu masuknya: tidak ada untuk bilah atas, yang terpilih untuk mode pilih, satu untuk ikon baris. */
fun targetIdsFor(entry: DownloadEntry, selected: Set<EpisodeId>): Set<EpisodeId> = when (entry) {
    DownloadEntry.Library -> emptySet()
    DownloadEntry.Selection -> selected
    is DownloadEntry.Single -> setOf(entry.id)
}

private fun preferredScope(entry: DownloadEntry): DownloadScope = when (entry) {
    DownloadEntry.Library -> DownloadScope.NEXT_N
    DownloadEntry.Selection, is DownloadEntry.Single -> DownloadScope.SELECTED
}

/**
 * Menyusun keadaan awal dialog dari daftar episode lengkap. Cakupan awal adalah yang sesuai pintu masuk;
 * bila kosong, jatuh ke cakupan lain yang masih punya episode (Per N, lalu Seluruh anime).
 */
fun buildDownloadDialogState(
    entry: DownloadEntry,
    all: List<Episode>,
    targets: Set<EpisodeId>,
    batchSize: Int,
    defaultFormat: FileFormat,
    qualityPreference: QualityPreference,
    rootUri: String?,
): DownloadDialogState {
    val next = nextEpisodesToDownload(all, batchSize)
    val allCount = downloadableEpisodes(all).size
    val selectedCount = episodesForScope(DownloadScope.SELECTED, all, targets, batchSize).size
    val counts = mapOf(
        DownloadScope.ALL to allCount,
        DownloadScope.NEXT_N to next.size,
        DownloadScope.SELECTED to selectedCount,
    )
    val preferred = preferredScope(entry)
    val order = listOf(preferred, DownloadScope.NEXT_N, DownloadScope.ALL).distinct()
    val initial = order.firstOrNull { (counts[it] ?: 0) > 0 } ?: preferred
    return DownloadDialogState(
        initialScope = initial,
        allCount = allCount,
        nextCount = next.size,
        nextStartNumber = next.firstOrNull()?.number,
        selectedCount = selectedCount,
        selectedTotal = targets.size,
        batchSize = batchSize,
        defaultFormat = defaultFormat,
        qualityPreference = qualityPreference,
        rootUri = rootUri,
    )
}

/** Satu episode contoh untuk menanyakan pilihan kualitas dan audio ke DownloadManager. */
fun representativeEpisode(
    scope: DownloadScope,
    all: List<Episode>,
    targets: Set<EpisodeId>,
    batchSize: Int,
): Episode? = episodesForScope(scope, all, targets, batchSize).firstOrNull() ?: downloadableEpisodes(all).firstOrNull()

/** Satu permintaan unduh per episode, dengan pilihan dialog yang sama untuk semuanya. */
fun toDownloadRequests(choice: DownloadChoice, episodes: List<Episode>): List<DownloadRequest> =
    episodes.map { episode ->
        DownloadRequest(
            episodeId = episode.id,
            videoVariantId = choice.videoVariantId,
            audioIds = choice.audioIds,
            format = choice.format,
            destinationUri = choice.destinationUri,
            startImmediately = choice.startNow,
        )
    }

/**
 * Kualitas yang terpilih di awal menurut pengaturan. Null = pilihan pertama ("Otomatis" atau "Tertinggi").
 * Hanya "Terendah" memilih varian tertentu. "Terakhir dipakai" belum diingat siapa pun, jadi sementara sama
 * dengan bawaan. TODO(core): ingat kualitas terakhir.
 */
fun initialQualityId(preference: QualityPreference, options: DownloadOptions?): String? {
    if (options == null || preference != QualityPreference.LOWEST) return null
    return options.qualities
        .filter { it.height != null }
        .minByOrNull { it.height ?: Int.MAX_VALUE }
        ?.id
}

/**
 * Nama folder yang enak dibaca dari alamat SAF, mis. ".../tree/primary%3AMovies%2FYomi" menjadi
 * "Penyimpanan internal/Movies/Yomi". Null bila alamat kosong.
 */
fun destinationLabel(uri: String?): String? {
    if (uri.isNullOrBlank()) return null
    val tail = uri.substringAfterLast("/tree/", missingDelimiterValue = uri.substringAfterLast('/'))
    val decoded = try {
        URLDecoder.decode(tail, "UTF-8")
    } catch (e: IllegalArgumentException) {
        tail
    }
    return decoded.replace("primary:", "Penyimpanan internal/").trimEnd('/').ifBlank { null }
}
