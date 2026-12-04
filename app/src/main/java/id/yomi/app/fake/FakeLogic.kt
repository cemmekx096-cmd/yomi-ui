package id.yomi.app.fake

import id.yomi.app.contract.DatedGroup
import id.yomi.app.contract.Episode
import id.yomi.app.contract.EpisodeDownloadState
import id.yomi.app.contract.EpisodeId
import id.yomi.app.contract.EpisodeListOptions
import id.yomi.app.contract.EpisodeSort
import id.yomi.app.contract.LibraryQuery
import id.yomi.app.contract.PosterBadges
import id.yomi.app.contract.ResumeLabel
import id.yomi.app.contract.ResumeTarget
import java.util.TimeZone

/**
 * Logika murni untuk data palsu (tanpa Android, tanpa coroutine) supaya bisa dites di JVM.
 * Aturannya meniru yang nanti dikerjakan engine, sesuai dokumen serah terima.
 */
object FakeLogic {
    private const val DAY_MS = 86_400_000L

    /** Selisih zona waktu perangkat pada waktu [millis]. */
    fun zoneOffsetAt(millis: Long): Long = TimeZone.getDefault().getOffset(millis).toLong()

    /** Awal hari lokal (epoch millis) yang memuat [millis]. */
    fun dayStart(millis: Long, zoneOffsetMillis: Long): Long =
        millis - Math.floorMod(millis + zoneOffsetMillis, DAY_MS)

    /** Mengelompokkan item per hari, hari terbaru di atas dan item terbaru di atas dalam hari. */
    fun <T> groupByDay(items: List<Pair<Long, T>>, zoneOffsetMillis: Long): List<DatedGroup<T>> =
        items.groupBy { dayStart(it.first, zoneOffsetMillis) }
            .entries
            .sortedByDescending { it.key }
            .map { entry ->
                DatedGroup(
                    dayStartMillis = entry.key,
                    items = entry.value.sortedByDescending { it.first }.map { it.second },
                )
            }

    /** Filter, urutan, dan arah dari sheet Filter halaman anime. */
    fun applyEpisodeOptions(episodes: List<Episode>, options: EpisodeListOptions): List<Episode> {
        var list = episodes
        if (options.filterDownloaded) list = list.filter { it.downloadState == EpisodeDownloadState.COMPLETED }
        if (options.filterUnwatched) list = list.filter { !it.isWatched }
        if (options.filterBookmarked) list = list.filter { it.isBookmarked }
        val sorted = when (options.sortBy) {
            EpisodeSort.SOURCE -> list
            EpisodeSort.NUMBER -> list.sortedBy { it.number }
            EpisodeSort.UPLOAD_DATE -> list.sortedBy { it.uploadedAtMillis ?: Long.MIN_VALUE }
            EpisodeSort.ALPHABETICAL -> list.sortedBy { (it.title ?: "").lowercase() }
        }
        return if (options.descending) sorted.reversed() else sorted
    }

    /**
     * Tombol play melayang: "Mulai" bila belum ada progres, "Lanjut" ke episode pertama yang belum
     * selesai (dengan menit terakhir), "Tonton ulang" bila semua sudah ditonton.
     */
    fun resumeTarget(episodes: List<Episode>): ResumeTarget {
        val ordered = episodes.sortedBy { it.number }
        if (ordered.isEmpty()) return ResumeTarget(episodeId = null, label = ResumeLabel.START, positionMs = 0L)
        val next = ordered.firstOrNull { !it.isWatched }
            ?: return ResumeTarget(ordered.first().id, ResumeLabel.REWATCH, 0L)
        val anyProgress = ordered.any { it.isWatched || it.watchedPositionMs > 0 }
        return if (anyProgress) {
            ResumeTarget(next.id, ResumeLabel.CONTINUE, next.watchedPositionMs)
        } else {
            ResumeTarget(next.id, ResumeLabel.START, 0L)
        }
    }

    /** Tombol "tandai sebelumnya" ([before] = true) atau "tandai sesudahnya" untuk satu episode. */
    fun markAround(episodes: List<Episode>, targetId: EpisodeId, before: Boolean): List<Episode> {
        val target = episodes.firstOrNull { it.id == targetId } ?: return episodes
        return episodes.map { episode ->
            val hit = if (before) episode.number < target.number else episode.number > target.number
            if (hit) episode.copy(isWatched = true, watchedPositionMs = 0L) else episode
        }
    }

    /** Lencana poster: persentase dibulatkan ke bawah, angka baru hanya untuk yang disukai. */
    fun badgesFor(
        favorite: Boolean,
        episodes: List<Episode>,
        newEpisodeCount: Int,
        showNewEpisodeBadge: Boolean,
    ): PosterBadges {
        val total = episodes.size
        val watched = episodes.count { it.isWatched }
        return PosterBadges(
            isFavorite = favorite,
            newEpisodeCount = if (favorite && showNewEpisodeBadge) newEpisodeCount else 0,
            watchedPercent = if (total <= 0) 0 else watched * 100 / total,
            isCompleted = total > 0 && watched == total,
            downloadedEpisodeCount = episodes.count { it.downloadState == EpisodeDownloadState.COMPLETED },
        )
    }

    /** Pencarian teks (judul) dan klik genre di tab Home. */
    fun matchesQuery(title: String, genres: List<String>, query: LibraryQuery): Boolean {
        val text = query.text?.trim().orEmpty()
        val genre = query.genre?.trim().orEmpty()
        val textOk = text.isEmpty() || title.contains(text, ignoreCase = true)
        val genreOk = genre.isEmpty() || genres.any { it.equals(genre, ignoreCase = true) }
        return textOk && genreOk
    }
}
