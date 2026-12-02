package id.yomi.app.contract

enum class StreamKind { HLS, PROGRESSIVE }

/** Satu pilihan kualitas video. */
data class VideoVariant(
    val id: String,
    /** Contoh "1080p". */
    val label: String,
    val height: Int?,
    val bitrateBps: Long?,
    val url: String,
    val kind: StreamKind,
)

data class AudioVariant(
    val id: String,
    val label: String,
    val languageTag: String?,
    /** Null bila audio sudah menyatu di dalam video. */
    val url: String?,
)

data class SubtitleVariant(
    val id: String,
    val label: String,
    val languageTag: String?,
    val url: String,
    val mimeType: String?,
)

/**
 * Hasil memetakan satu episode ke link yang bisa diputar atau diunduh.
 * Dipakai sisi engine (Player dan Downloader), bukan langsung oleh UI.
 */
data class MediaResolution(
    val episodeId: EpisodeId,
    val variants: List<VideoVariant>,
    /** True bila ada opsi "Otomatis" (master HLS adaptif). */
    val isAdaptive: Boolean,
    val audios: List<AudioVariant>,
    val subtitles: List<SubtitleVariant>,
    /** Header yang wajib dikirim (Referer, User-Agent, token). */
    val headers: Map<String, String>,
    /** Kapan link kedaluwarsa (null bila tidak diketahui). */
    val expiresAtMillis: Long?,
)
