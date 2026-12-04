package id.yomi.app.fake

import id.yomi.app.contract.AspectMode
import id.yomi.app.contract.ExternalTrackSource
import id.yomi.app.contract.PlaybackRequest
import id.yomi.app.contract.PlaybackStats
import id.yomi.app.contract.PlayerController
import id.yomi.app.contract.PlayerPhase
import id.yomi.app.contract.PlayerState
import id.yomi.app.contract.SubtitleStyle
import id.yomi.app.contract.TrackLists
import id.yomi.app.contract.TrackOption
import id.yomi.app.contract.VideoFilters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Pemutar palsu: hanya menyimpan keadaan (tidak memutar video). Player sungguhan dengan Media3
 * dibuat di tahap T8. TODO(core): diganti PlayerController nyata dari engine.
 */
class FakePlayerController : PlayerController {
    private val mutableState = MutableStateFlow(PlayerState())
    private val mutableStats = MutableStateFlow(
        PlaybackStats(
            videoInfo = "1920x1080 H.264 30 fps (palsu)",
            audioInfo = "AAC stereo 48 kHz (palsu)",
            decoderName = "OMX.palsu.decoder",
            bandwidthBps = 6_000_000L,
        ),
    )
    private var externalCounter = 0

    override val state: StateFlow<PlayerState> = mutableState.asStateFlow()
    override val stats: StateFlow<PlaybackStats> = mutableStats.asStateFlow()

    private fun edit(transform: (PlayerState) -> PlayerState) = mutableState.update(transform)

    override fun attachSurface(surface: Any?) = Unit

    override suspend fun load(request: PlaybackRequest) {
        val number = FakeSeed.episodeNumber(request.episodeId) ?: 1
        mutableState.value = PlayerState(
            phase = PlayerPhase.READY,
            positionMs = request.startPositionMs ?: 0L,
            durationMs = FakeSeed.EPISODE_DURATION_MS,
            title = FakeSeed.seriesIdOf(request.episodeId).value,
            episodeLabel = "Episode $number",
            tracks = sampleTracks(),
            hasPrevious = number > 1,
            hasNext = true,
        )
    }

    private fun sampleTracks() = TrackLists(
        video = listOf(TrackOption("1080", "1080p"), TrackOption("720", "720p")),
        audio = listOf(TrackOption("ja", "Jepang", "ja"), TrackOption("id", "Indonesia", "id")),
        subtitles = listOf(TrackOption("id", "Indonesia", "id")),
        selectedVideoId = null,
        selectedAudioId = "ja",
        selectedSubtitleId = "id",
        isAdaptive = true,
    )

    override fun play() = edit { it.copy(isPlaying = true) }

    override fun pause() = edit { it.copy(isPlaying = false) }

    override fun seekTo(positionMs: Long) = edit { it.copy(positionMs = positionMs.coerceIn(0L, it.durationMs)) }

    override fun seekBy(deltaMs: Long) = edit { it.copy(positionMs = (it.positionMs + deltaMs).coerceIn(0L, it.durationMs)) }

    override fun setSpeed(speed: Float) = edit { it.copy(speed = speed) }

    override fun next() = Unit

    override fun previous() = Unit

    override fun selectVideo(id: String?) = edit { it.copy(tracks = it.tracks.copy(selectedVideoId = id)) }

    override fun selectAudio(id: String?) = edit { it.copy(tracks = it.tracks.copy(selectedAudioId = id)) }

    override fun selectSubtitle(id: String?) = edit { it.copy(tracks = it.tracks.copy(selectedSubtitleId = id)) }

    private fun labelOf(source: ExternalTrackSource): String = when (source) {
        is ExternalTrackSource.File -> source.uri.substringAfterLast('/')
        is ExternalTrackSource.Link -> source.url.substringAfterLast('/')
    }

    override suspend fun addExternalSubtitle(source: ExternalTrackSource): Result<TrackOption> {
        val option = TrackOption("ext-sub-${++externalCounter}", "Eksternal: ${labelOf(source)}", isExternal = true)
        edit {
            it.copy(tracks = it.tracks.copy(subtitles = it.tracks.subtitles + option, selectedSubtitleId = option.id))
        }
        return Result.success(option)
    }

    override suspend fun addExternalAudio(source: ExternalTrackSource): Result<TrackOption> {
        val option = TrackOption("ext-audio-${++externalCounter}", "Eksternal: ${labelOf(source)}", isExternal = true)
        edit {
            it.copy(tracks = it.tracks.copy(audio = it.tracks.audio + option, selectedAudioId = option.id))
        }
        return Result.success(option)
    }

    override fun removeExternalTrack(id: String) = edit { current ->
        val tracks = current.tracks
        current.copy(
            tracks = tracks.copy(
                audio = tracks.audio.filterNot { it.id == id },
                subtitles = tracks.subtitles.filterNot { it.id == id },
                selectedAudioId = if (tracks.selectedAudioId == id) null else tracks.selectedAudioId,
                selectedSubtitleId = if (tracks.selectedSubtitleId == id) null else tracks.selectedSubtitleId,
            ),
        )
    }

    override fun setSubtitleDelay(ms: Long) = edit { it.copy(subtitleDelayMs = ms) }

    override fun setAudioDelay(ms: Long) = edit { it.copy(audioDelayMs = ms) }

    override fun setAspect(mode: AspectMode) = edit { it.copy(aspect = mode) }

    override fun setSubtitleStyle(style: SubtitleStyle) = Unit

    override fun setVideoFilters(filters: VideoFilters) = Unit

    override fun setSleepTimer(minutes: Int?) = Unit

    override fun enterPictureInPicture() = Unit

    override fun release() = Unit
}
