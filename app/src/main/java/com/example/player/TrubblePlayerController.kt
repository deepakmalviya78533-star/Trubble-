package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.EqualizerPreset
import com.example.data.model.LyricLine
import com.example.data.model.PlayerUiState
import com.example.data.model.RepeatMode
import com.example.data.model.SavedPlaybackState
import com.example.data.model.Track
import com.example.data.provider.ResolvedFullAudio
import com.example.util.AppLogger
import com.google.common.util.concurrent.ListenableFuture
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Unified 100% Audio-Only Production Playback Controller:
 * - Plays offline downloads, local device audio, and resolved full-length HTTPS streams via
 *   Media3 ExoPlayer (with lock-screen MediaSession, native Android Equalizer/BassBoost/Virtualizer/
 *   PresetReverb, smooth crossfade & gapless playback, speed/pitch, Slowed+Reverb, 10s sleep fade-out,
 *   and continuous persistent playback state restoration).
 */
class TrubblePlayerController(
    private val context: Context,
    private val onTrackStarted: (Track) -> Unit,
    private val onQueueEndedForAutoplay: (Track) -> Unit = {},
    private val onPersistPlaybackState: (SavedPlaybackState) -> Unit = {},
    private val onResolveFullAudio: suspend (Track, String?, Boolean) -> ResolvedFullAudio = { _, _, _ -> ResolvedFullAudio(null, null) }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val hiddenYoutubeBridge = HiddenYoutubeAudioBridge()
    private val audioEffectsManager = TrubbleAudioEffectsManager()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    // Isolated high-frequency position flow so 300ms progress ticks NEVER recompose full screens or lists
    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var pendingExoPlay: Triple<Track, Int, Long>? = null
    private var activeQueue: MutableList<Track> = mutableListOf()
    private var offlinePaths: Map<String, String> = emptyMap()
    private var crossfadeSec: Int = 2
    private var gaplessEnabled: Boolean = true
    private var autoplayRadioEnabled: Boolean = true
    private var usingHiddenYoutubeBackend: Boolean = false
    private var hasPendingRestoredResume: Boolean = false

    // Persisted AudioFX configuration re-applied automatically whenever audio starts
    private var configuredEqEnabled: Boolean = true
    private var configuredEqPreset: EqualizerPreset = EqualizerPreset.FLAT
    private var configuredCustomBands: List<Int> = List(5) { 0 }
    private var configuredBassBoost: Float = 0.25f
    private var configuredVirtualizer: Float = 0.0f
    private var configuredReverbMix: Float = 0.45f

    private var sleepTimerJob: Job? = null
    private var tickerJob: Job? = null
    private var resolveJob: Job? = null
    private var sleepFadeMultiplier: Float = 1f
    private var lastPeriodicPersistMs: Long = 0L

    private val retryCountsByTrackId = ConcurrentHashMap<String, Int>()
    private val candidateStreamUrlsByTrackId = ConcurrentHashMap<String, List<String>>()
    private val streamUrlIndexByTrackId = ConcurrentHashMap<String, Int>()
    private val candidateVideoIdsByTrackId = ConcurrentHashMap<String, List<String>>()
    private val candidateIndexByTrackId = ConcurrentHashMap<String, Int>()

    private val youtubeListener = object : HiddenYoutubeAudioBridge.Listener {
        override fun onYoutubeStateChanged(isPlaying: Boolean, isBuffering: Boolean, isEnded: Boolean) {
            if (!usingHiddenYoutubeBackend) return
            if (isEnded) {
                handleCurrentTrackEnded()
                return
            }
            val wasPlaying = _state.value.isPlaying
            _state.update {
                it.copy(
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    playbackError = if (isPlaying) null else it.playbackError
                )
            }
            if (wasPlaying && !isPlaying) {
                emitPersistSnapshot()
            }
        }

        override fun onYoutubeProgress(positionMs: Long, durationMs: Long) {
            if (!usingHiddenYoutubeBackend) return
            val dur = durationMs.takeIf { it > 0L } ?: _state.value.currentTrack?.durationMs ?: 0L
            _positionMs.value = positionMs
            if (_state.value.durationMs != dur) {
                _state.update { it.copy(durationMs = dur) }
            }
            maybePersistPeriodically()
        }

        override fun onYoutubeError(errorCode: Int) {
            if (!usingHiddenYoutubeBackend) return
            val track = _state.value.currentTrack ?: return
            AppLogger.w("TrubblePlayer", "Hidden audio backend error=$errorCode for '${track.title}'")

            val candidates = candidateVideoIdsByTrackId[track.id].orEmpty()
            val nextIdx = (candidateIndexByTrackId[track.id] ?: 0) + 1
            if (nextIdx in candidates.indices) {
                candidateIndexByTrackId[track.id] = nextIdx
                val nextVid = candidates[nextIdx]
                val updated = track.copy(youtubeVideoId = nextVid)
                val qIdx = _state.value.currentIndex
                if (qIdx in activeQueue.indices) activeQueue[qIdx] = updated
                startHiddenYoutubePlayback(updated, resumePosMs = _state.value.positionMs)
                return
            }

            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    playbackError = "Couldn't play this song. Tap retry."
                )
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (usingHiddenYoutubeBackend) return
            if (isPlaying) {
                _state.value.currentTrack?.id?.let { retryCountsByTrackId.remove(it) }
                reapplyAudioEffects()
            } else {
                emitPersistSnapshot()
            }
            _state.update { it.copy(isPlaying = isPlaying, playbackError = if (isPlaying) null else it.playbackError) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (usingHiddenYoutubeBackend) return
            val controller = mediaController ?: return
            val dur = controller.duration.takeIf { it > 0 }
                ?: _state.value.currentTrack?.durationMs
                ?: 0L
            if (playbackState == Player.STATE_ENDED) {
                handleCurrentTrackEnded()
                return
            }
            if (playbackState == Player.STATE_READY) {
                reapplyAudioEffects()
            }
            val isResolving = resolveJob?.isActive == true
            _state.update {
                it.copy(
                    isBuffering = when (playbackState) {
                        Player.STATE_BUFFERING -> true
                        Player.STATE_READY -> false
                        Player.STATE_IDLE -> isResolving
                        else -> false
                    },
                    durationMs = dur,
                    isPlaying = controller.isPlaying,
                    playbackError = if (playbackState == Player.STATE_READY) null else it.playbackError
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (usingHiddenYoutubeBackend) return
            val currentTrack = _state.value.currentTrack ?: return
            val currentIdx = _state.value.currentIndex
            AppLogger.e(
                "TrubblePlayer",
                "ExoPlayer playback error for '${currentTrack.title}' [url=${currentTrack.streamUrl}]: " +
                    "code=${error.errorCodeName}(${error.errorCode}), msg=${error.message}",
                error
            )

            // 1) Automatically fall back to next lower bitrate HTTPS stream (320 -> 160 -> 96 -> 48)
            val streamCandidates = candidateStreamUrlsByTrackId[currentTrack.id].orEmpty()
            val nextStreamIdx = (streamUrlIndexByTrackId[currentTrack.id] ?: 0) + 1
            if (nextStreamIdx in streamCandidates.indices) {
                streamUrlIndexByTrackId[currentTrack.id] = nextStreamIdx
                val fallbackUrl = normalizeRemoteHttpsUrl(streamCandidates[nextStreamIdx])
                val updated = currentTrack.copy(streamUrl = fallbackUrl)
                if (currentIdx in activeQueue.indices) activeQueue[currentIdx] = updated
                playWithExoPlayer(updated, currentIdx, resumePosMs = _state.value.positionMs)
                return
            }

            // 2) Fall back to hidden YouTube audio backend if a videoId is available
            if (!currentTrack.youtubeVideoId.isNullOrBlank()) {
                startHiddenYoutubePlayback(currentTrack, resumePosMs = _state.value.positionMs)
                return
            }

            // 3) Re-resolve fresh stream once (bypassing cache and excluding failedUrl)
            if (!currentTrack.isLocalFile) {
                val attempts = retryCountsByTrackId[currentTrack.id] ?: 0
                if (attempts < 1) {
                    retryCountsByTrackId[currentTrack.id] = attempts + 1
                    resolveAndStartTrack(
                        track = currentTrack.copy(streamUrl = null),
                        index = currentIdx,
                        failedUrl = currentTrack.streamUrl,
                        forceRefresh = true,
                        resumePosMs = _state.value.positionMs
                    )
                    return
                }
            }

            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    playbackError = "Couldn't play this song. Tap retry."
                )
            }
        }
    }

    init {
        hiddenYoutubeBridge.setListener(youtubeListener)
        connectToService()
        startPositionTicker()
    }

    private fun connectToService() {
        val token = SessionToken(
            context.applicationContext,
            ComponentName(context.applicationContext, TrubblePlaybackService::class.java)
        )
        val future = MediaController.Builder(context.applicationContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    applyCurrentPlaybackParameters()
                    reapplyAudioEffects()
                    pendingExoPlay?.let { (track, index, resumePosMs) ->
                        pendingExoPlay = null
                        if (_state.value.currentTrack?.id == track.id && !usingHiddenYoutubeBackend) {
                            playWithExoPlayer(track, index, resumePosMs)
                        }
                    }
                } catch (e: Exception) {
                    AppLogger.e("TrubblePlayer", "MediaController connection error: ${e.message}", e)
                    pendingExoPlay = null
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            playbackError = "Couldn't play this song. Tap retry."
                        )
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    /**
     * Restores the last persisted song, queue, repeat/shuffle, and exact timestamp in a PAUSED
     * state on app launch. Never auto-plays unexpectedly; tapping Play resumes from the exact ms.
     */
    fun restoreSavedPlaybackState(saved: SavedPlaybackState) {
        if (_state.value.currentTrack != null) return
        activeQueue = saved.queue.toMutableList()
        val safeIdx = saved.currentIndex.coerceIn(0, activeQueue.lastIndex.coerceAtLeast(0))
        val target = activeQueue.getOrNull(safeIdx) ?: saved.currentTrack
        hasPendingRestoredResume = true
        val clampedPos = saved.positionMs.coerceIn(0L, saved.durationMs.coerceAtLeast(1L))
        _positionMs.value = clampedPos
        _state.update {
            it.copy(
                currentTrack = target,
                playingFromLabel = saved.playingFromLabel,
                queue = activeQueue.toList(),
                currentIndex = safeIdx,
                isPlaying = false,
                isBuffering = false,
                positionMs = clampedPos,
                durationMs = saved.durationMs.coerceAtLeast(target.durationMs),
                repeatMode = saved.repeatMode,
                shuffleEnabled = saved.shuffleEnabled,
                playbackError = null
            )
        }
    }

    fun buildPlaybackSnapshot(): SavedPlaybackState? {
        val st = _state.value
        val track = st.currentTrack ?: return null
        val queueSnapshot = if (activeQueue.isNotEmpty()) activeQueue.toList() else listOf(track)
        val livePos = if (!usingHiddenYoutubeBackend && !hasPendingRestoredResume) {
            mediaController?.currentPosition?.takeIf { it >= 0L } ?: _positionMs.value
        } else {
            _positionMs.value
        }
        val dur = st.durationMs.coerceAtLeast(track.durationMs)
        return SavedPlaybackState(
            currentTrack = track,
            queue = queueSnapshot,
            currentIndex = st.currentIndex.coerceIn(0, queueSnapshot.lastIndex),
            playingFromLabel = st.playingFromLabel,
            positionMs = livePos.coerceIn(0L, dur.coerceAtLeast(1L)),
            durationMs = dur,
            repeatMode = st.repeatMode,
            shuffleEnabled = st.shuffleEnabled,
            savedAtMs = System.currentTimeMillis()
        )
    }

    private fun emitPersistSnapshot() {
        val snapshot = buildPlaybackSnapshot() ?: return
        lastPeriodicPersistMs = System.currentTimeMillis()
        onPersistPlaybackState(snapshot)
    }

    private fun maybePersistPeriodically() {
        if (!_state.value.isPlaying) return
        val now = System.currentTimeMillis()
        if (now - lastPeriodicPersistMs >= 5_000L) {
            emitPersistSnapshot()
        }
    }

    fun updateOfflinePaths(paths: Map<String, String>) {
        offlinePaths = paths
    }

    fun setCrossfadeSeconds(seconds: Int) {
        crossfadeSec = seconds.coerceIn(0, 12)
    }

    fun setGaplessPlayback(enabled: Boolean) {
        gaplessEnabled = enabled
    }

    fun setAutoplayRadio(enabled: Boolean) {
        autoplayRadioEnabled = enabled
    }

    fun setLyricsLoadingState(loading: Boolean, isSynced: Boolean? = null, error: String? = null) {
        _state.update {
            it.copy(
                isLoadingLyrics = loading,
                lyricsIsSynced = isSynced ?: it.lyricsIsSynced,
                lyricsError = error
            )
        }
    }

    fun updateCurrentTrackLyrics(trackId: String, lines: List<LyricLine>, isSynced: Boolean, sourceLabel: String) {
        val current = _state.value.currentTrack ?: return
        if (current.id != trackId) return
        val updated = current.copy(lyrics = lines, lyricsSource = sourceLabel)
        val idx = _state.value.currentIndex
        if (idx in activeQueue.indices) {
            activeQueue[idx] = updated
        }
        _state.update {
            it.copy(
                currentTrack = updated,
                queue = activeQueue.toList(),
                isLoadingLyrics = false,
                lyricsIsSynced = isSynced,
                lyricsError = if (lines.isEmpty()) "Lyrics not available for this track" else null
            )
        }
    }

    fun playTrack(
        track: Track,
        contextQueue: List<Track> = listOf(track),
        playingFrom: String = "Trubble"
    ) {
        val list = if (contextQueue.any { it.id == track.id }) contextQueue else listOf(track) + contextQueue
        val startIndex = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playQueue(list, startIndex, shuffle = false, playingFrom = playingFrom)
    }

    fun playQueue(
        tracks: List<Track>,
        startIndex: Int = 0,
        shuffle: Boolean = false,
        playingFrom: String = "Trubble"
    ) {
        if (tracks.isEmpty()) return
        val ordered = if (shuffle) tracks.shuffled() else tracks
        val safeIdx = startIndex.coerceIn(0, ordered.lastIndex)
        activeQueue = ordered.toMutableList()
        val target = ordered[safeIdx]
        hasPendingRestoredResume = false
        retryCountsByTrackId.remove(target.id)
        streamUrlIndexByTrackId[target.id] = 0
        candidateIndexByTrackId[target.id] = 0

        _state.update {
            it.copy(
                currentTrack = target,
                playingFromLabel = playingFrom,
                queue = activeQueue.toList(),
                currentIndex = safeIdx,
                shuffleEnabled = shuffle,
                durationMs = target.durationMs,
                positionMs = 0L,
                isBuffering = true,
                isPlaying = false,
                isVideoMode = false,
                playbackSpeed = 1.0f,
                playbackPitch = 1.0f,
                slowedReverbEnabled = false,
                lyricsIsSynced = false,
                lyricsError = null,
                playbackError = null
            )
        }
        emitPersistSnapshot()
        onTrackStarted(target)
        startTrackAtIndex(safeIdx)
    }

    private fun stopAllBackends() {
        pendingExoPlay = null
        usingHiddenYoutubeBackend = false
        hiddenYoutubeBridge.stop()
        mediaController?.let { controller ->
            controller.stop()
            controller.clearMediaItems()
            controller.setPlaybackParameters(PlaybackParameters(1.0f, 1.0f))
        }
    }

    private fun startTrackAtIndex(index: Int, resumePosMs: Long = 0L) {
        val track = activeQueue.getOrNull(index) ?: return
        resolveJob?.cancel()
        hasPendingRestoredResume = false
        sleepFadeMultiplier = 1f
        // Strictly enforce 1.0x speed & 1.0x pitch whenever a new song starts (no random fast playback)
        _state.update {
            it.copy(
                playbackSpeed = 1.0f,
                playbackPitch = 1.0f,
                slowedReverbEnabled = false
            )
        }
        stopAllBackends()

        // 1) Offline downloaded file or local device file or raw resource -> play immediately via ExoPlayer
        val offlineFile = offlinePaths[track.id]?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        if (offlineFile != null || track.isLocalFile || track.rawAudioRes != null) {
            playWithExoPlayer(track, index, resumePosMs)
            return
        }

        // 2) Already resolved direct full-length audio stream -> play via ExoPlayer
        if (!track.streamUrl.isNullOrBlank()) {
            val existingCandidates = candidateStreamUrlsByTrackId[track.id]
            if (existingCandidates.isNullOrEmpty()) {
                val expanded = buildBitrateFallbackUrls(track.streamUrl)
                if (expanded.isNotEmpty()) {
                    candidateStreamUrlsByTrackId[track.id] = expanded
                    streamUrlIndexByTrackId[track.id] = 0
                }
            }
            playWithExoPlayer(track, index, resumePosMs)
            return
        }

        // 3) Online track -> resolve direct full-length HTTPS audio (YouTube Music InnerTube / Piped / Invidious) with IFrame fallback
        resolveAndStartTrack(track, index, failedUrl = null, forceRefresh = false, resumePosMs = resumePosMs)
    }

    private fun resolveAndStartTrack(
        track: Track,
        index: Int,
        failedUrl: String?,
        forceRefresh: Boolean,
        resumePosMs: Long
    ) {
        resolveJob?.cancel()
        stopAllBackends()

        _state.update { it.copy(isBuffering = true, isPlaying = false, playbackError = null) }
        resolveJob = scope.launch {
            val resolved = try {
                onResolveFullAudio(track, failedUrl, forceRefresh)
            } catch (e: Exception) {
                AppLogger.e("TrubblePlayer", "Audio resolution threw exception for '${track.title}': ${e.message}", e)
                ResolvedFullAudio(null, null)
            }
            if (_state.value.currentTrack?.id != track.id) return@launch

            val normalizedDirectUrls = resolved.directAudioUrls
                .map { normalizeRemoteHttpsUrl(it) }
                .filter { it.startsWith("https://") }
                .distinct()

            if (normalizedDirectUrls.isNotEmpty()) {
                candidateStreamUrlsByTrackId[track.id] = normalizedDirectUrls
                streamUrlIndexByTrackId[track.id] = 0
            } else {
                candidateStreamUrlsByTrackId.remove(track.id)
                streamUrlIndexByTrackId.remove(track.id)
            }

            if (resolved.candidateVideoIds.isNotEmpty()) {
                candidateVideoIdsByTrackId[track.id] = resolved.candidateVideoIds
                candidateIndexByTrackId[track.id] = 0
            }

            val primaryDirectUrl = normalizedDirectUrls.firstOrNull()
                ?: resolved.directAudioUrl?.let { normalizeRemoteHttpsUrl(it) }?.takeIf { it.startsWith("https://") }

            val updated = track.copy(
                streamUrl = primaryDirectUrl,
                youtubeVideoId = resolved.videoId ?: track.youtubeVideoId
            )
            if (index in activeQueue.indices) {
                activeQueue[index] = updated
            }
            _state.update { it.copy(currentTrack = updated, queue = activeQueue.toList()) }
            emitPersistSnapshot()

            when {
                !primaryDirectUrl.isNullOrBlank() -> {
                    playWithExoPlayer(updated, index, resumePosMs)
                }
                !updated.youtubeVideoId.isNullOrBlank() -> {
                    startHiddenYoutubePlayback(updated, resumePosMs)
                }
                else -> {
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            playbackError = "Couldn't play this song. Tap retry."
                        )
                    }
                }
            }
        }
    }

    private fun playWithExoPlayer(track: Track, index: Int, resumePosMs: Long) {
        val controller = mediaController
        val item = buildMediaItem(track)
        if (controller == null) {
            if (item != null) {
                pendingExoPlay = Triple(track, index, resumePosMs)
                return
            }
            if (!track.youtubeVideoId.isNullOrBlank()) {
                startHiddenYoutubePlayback(track, resumePosMs)
            } else {
                _state.update {
                    it.copy(isPlaying = false, isBuffering = false, playbackError = "Couldn't play this song. Tap retry.")
                }
            }
            return
        }
        if (item == null) {
            if (!track.youtubeVideoId.isNullOrBlank()) {
                startHiddenYoutubePlayback(track, resumePosMs)
            } else {
                _state.update {
                    it.copy(isPlaying = false, isBuffering = false, playbackError = "Couldn't play this song. Tap retry.")
                }
            }
            return
        }

        usingHiddenYoutubeBackend = false
        hiddenYoutubeBridge.stop()

        controller.stop()
        controller.clearMediaItems()
        controller.volume = if (crossfadeSec > 0 && resumePosMs == 0L) 0.35f else 1f
        applyCurrentPlaybackParameters()
        controller.setMediaItem(item, resumePosMs.coerceAtLeast(0L))
        controller.prepare()
        controller.playWhenReady = true
        controller.play()
        reapplyAudioEffects()

        _state.update {
            it.copy(
                currentTrack = track,
                currentIndex = index,
                durationMs = track.durationMs,
                positionMs = resumePosMs.coerceAtLeast(0L),
                isBuffering = true,
                playbackError = null
            )
        }
    }

    private fun startHiddenYoutubePlayback(track: Track, resumePosMs: Long) {
        val vid = track.youtubeVideoId ?: return
        pendingExoPlay = null
        mediaController?.let { controller ->
            controller.stop()
            controller.clearMediaItems()
        }
        usingHiddenYoutubeBackend = true
        hiddenYoutubeBridge.loadAndPlay(
            videoId = vid,
            startSeconds = (resumePosMs.coerceAtLeast(0L)) / 1000.0,
            speed = _state.value.playbackSpeed
        )
        _state.update {
            it.copy(
                currentTrack = track,
                isBuffering = true,
                playbackError = null
            )
        }
    }

    private fun handleCurrentTrackEnded() {
        val st = _state.value
        if (st.sleepTimerEndOfTrack) {
            sleepFadeMultiplier = 1f
            mediaController?.volume = 1f
            _state.update {
                it.copy(isPlaying = false, sleepTimerEndOfTrack = false, sleepTimerRemainingMs = 0L)
            }
            emitPersistSnapshot()
            return
        }

        when (st.repeatMode) {
            RepeatMode.ONE -> {
                startTrackAtIndex(st.currentIndex, resumePosMs = 0L)
            }
            RepeatMode.ALL -> {
                val nextIdx = if (activeQueue.isEmpty()) 0 else (st.currentIndex + 1) % activeQueue.size
                jumpToIndex(nextIdx)
            }
            RepeatMode.OFF -> {
                if (st.currentIndex + 1 < activeQueue.size) {
                    jumpToIndex(st.currentIndex + 1)
                } else if (autoplayRadioEnabled && st.currentTrack != null) {
                    onQueueEndedForAutoplay(st.currentTrack)
                } else {
                    _state.update { it.copy(isPlaying = false, isBuffering = false) }
                    emitPersistSnapshot()
                }
            }
        }
    }

    private fun jumpToIndex(index: Int) {
        val target = activeQueue.getOrNull(index) ?: return
        hasPendingRestoredResume = false
        retryCountsByTrackId.remove(target.id)
        streamUrlIndexByTrackId[target.id] = 0
        candidateIndexByTrackId[target.id] = 0
        _state.update {
            it.copy(
                currentTrack = target,
                currentIndex = index,
                durationMs = target.durationMs,
                positionMs = 0L,
                isBuffering = true,
                isPlaying = false,
                playbackSpeed = 1.0f,
                playbackPitch = 1.0f,
                slowedReverbEnabled = false,
                lyricsIsSynced = false,
                lyricsError = null,
                playbackError = null
            )
        }
        emitPersistSnapshot()
        onTrackStarted(target)
        startTrackAtIndex(index)
    }

    fun addToQueue(track: Track) {
        if (activeQueue.isEmpty()) {
            playTrack(track)
            return
        }
        activeQueue.add(track)
        _state.update { it.copy(queue = activeQueue.toList()) }
        emitPersistSnapshot()
    }

    fun playNext(track: Track) {
        if (activeQueue.isEmpty()) {
            playTrack(track)
            return
        }
        val insertIdx = (_state.value.currentIndex + 1).coerceIn(0, activeQueue.size)
        activeQueue.add(insertIdx, track)
        _state.update { it.copy(queue = activeQueue.toList()) }
        emitPersistSnapshot()
    }

    fun removeFromQueue(index: Int) {
        if (index !in activeQueue.indices || activeQueue.size <= 1) return
        val cur = _state.value.currentIndex
        if (index == cur) return
        activeQueue.removeAt(index)
        val newCur = if (index < cur) (cur - 1).coerceAtLeast(0) else cur
        _state.update { it.copy(queue = activeQueue.toList(), currentIndex = newCur) }
        emitPersistSnapshot()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in activeQueue.indices || toIndex !in activeQueue.indices || fromIndex == toIndex) return
        val curTrackId = _state.value.currentTrack?.id
        val item = activeQueue.removeAt(fromIndex)
        activeQueue.add(toIndex, item)
        val newCur = activeQueue.indexOfFirst { it.id == curTrackId }.coerceAtLeast(0)
        _state.update { it.copy(queue = activeQueue.toList(), currentIndex = newCur) }
        emitPersistSnapshot()
    }

    fun skipToQueueIndex(index: Int) {
        if (index !in activeQueue.indices) return
        jumpToIndex(index)
    }

    fun togglePlayPause() {
        val st = _state.value
        val currentTrack = st.currentTrack ?: return

        // Resume restored track cleanly from its exact saved timestamp with 1 tap!
        if (hasPendingRestoredResume) {
            val savedPos = _positionMs.value.coerceAtLeast(0L)
            val idx = st.currentIndex.coerceIn(0, activeQueue.lastIndex.coerceAtLeast(0))
            hasPendingRestoredResume = false
            onTrackStarted(currentTrack)
            startTrackAtIndex(idx, resumePosMs = savedPos)
            return
        }

        if (usingHiddenYoutubeBackend) {
            if (st.isPlaying) {
                hiddenYoutubeBridge.pause()
                _state.update { it.copy(isPlaying = false) }
                emitPersistSnapshot()
            } else {
                sleepFadeMultiplier = 1f
                hiddenYoutubeBridge.setVolume(100)
                hiddenYoutubeBridge.play()
                _state.update { it.copy(isPlaying = true) }
            }
            return
        }

        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
            emitPersistSnapshot()
        } else {
            if (controller.mediaItemCount == 0) {
                val idx = st.currentIndex.coerceIn(0, activeQueue.lastIndex.coerceAtLeast(0))
                startTrackAtIndex(idx, resumePosMs = _positionMs.value)
                return
            }
            if (controller.playbackState == Player.STATE_IDLE || controller.playbackState == Player.STATE_ENDED) {
                controller.prepare()
            }
            sleepFadeMultiplier = 1f
            controller.volume = 1f
            controller.play()
            reapplyAudioEffects()
        }
    }

    fun pausePlayback() {
        if (usingHiddenYoutubeBackend) {
            hiddenYoutubeBridge.pause()
        } else {
            mediaController?.pause()
        }
        _state.update { it.copy(isPlaying = false) }
        emitPersistSnapshot()
    }

    fun nextTrack() {
        if (activeQueue.isEmpty()) return
        val cur = _state.value.currentIndex
        val nextIdx = if (_state.value.shuffleEnabled && activeQueue.size > 1) {
            activeQueue.indices.filter { it != cur }.random()
        } else {
            (cur + 1) % activeQueue.size
        }
        jumpToIndex(nextIdx)
    }

    fun previousTrack() {
        if (activeQueue.isEmpty()) return
        if (_positionMs.value > 3000L) {
            seekTo(0L)
            return
        }
        val cur = _state.value.currentIndex
        val prevIdx = if (cur - 1 >= 0) cur - 1 else activeQueue.lastIndex
        jumpToIndex(prevIdx)
    }

    fun seekTo(positionMs: Long) {
        val maxDur = _state.value.durationMs.coerceAtLeast(1L)
        val safe = positionMs.coerceIn(0L, maxDur)
        _positionMs.value = safe
        if (hasPendingRestoredResume) {
            _state.update { it.copy(positionMs = safe) }
            emitPersistSnapshot()
            return
        }
        if (usingHiddenYoutubeBackend) {
            hiddenYoutubeBridge.seekTo(safe)
        } else {
            mediaController?.seekTo(safe)
        }
        emitPersistSnapshot()
    }

    fun seekRelative(deltaMs: Long) {
        seekTo(_positionMs.value + deltaMs)
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        _state.update { it.copy(shuffleEnabled = next) }
        emitPersistSnapshot()
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.update { it.copy(repeatMode = next) }
        emitPersistSnapshot()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _state.update {
            it.copy(
                playbackSpeed = clamped,
                slowedReverbEnabled = if (clamped == 1.0f && it.playbackPitch == 1.0f) false else it.slowedReverbEnabled
            )
        }
        applyCurrentPlaybackParameters()
        reapplyAudioEffects()
    }

    fun setPlaybackPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.75f, 1.25f)
        _state.update {
            it.copy(
                playbackPitch = clamped,
                slowedReverbEnabled = if (clamped == 1.0f && it.playbackSpeed == 1.0f) false else it.slowedReverbEnabled
            )
        }
        applyCurrentPlaybackParameters()
        reapplyAudioEffects()
    }

    /**
     * 1-Tap "Slowed + Reverb": sets 0.85x speed + 0.88x pitch drop + native Android PresetReverb
     * on ExoPlayer's audioSessionId. Cleanly resets to 1.0x speed, 1.0x pitch, and reverb OFF when disabled.
     */
    fun setSlowedReverbForCurrentTrack(enabled: Boolean) {
        val targetSpeed = if (enabled) 0.85f else 1.0f
        val targetPitch = if (enabled) 0.88f else 1.0f
        _state.update {
            it.copy(
                slowedReverbEnabled = enabled,
                playbackSpeed = targetSpeed,
                playbackPitch = targetPitch
            )
        }
        applyCurrentPlaybackParameters()
        reapplyAudioEffects()
    }

    fun resetSpeedAndPitch() {
        _state.update {
            it.copy(
                playbackSpeed = 1.0f,
                playbackPitch = 1.0f,
                slowedReverbEnabled = false
            )
        }
        applyCurrentPlaybackParameters()
        reapplyAudioEffects()
    }

    fun applySpatialAndBassFx(
        reverbMix: Float,
        bassBoost: Float,
        virtualizer: Float = configuredVirtualizer
    ) {
        configuredReverbMix = reverbMix.coerceIn(0f, 1f)
        configuredBassBoost = bassBoost.coerceIn(0f, 1f)
        configuredVirtualizer = virtualizer.coerceIn(0f, 1f)
        _state.update {
            it.copy(
                reverbMix = configuredReverbMix,
                bassBoostLevel = configuredBassBoost,
                virtualizerLevel = configuredVirtualizer
            )
        }
        reapplyAudioEffects()
    }

    fun applyEqualizerSettings(
        eqEnabled: Boolean,
        preset: EqualizerPreset,
        customBands: List<Int>,
        bassBoost: Float,
        virtualizer: Float
    ) {
        configuredEqEnabled = eqEnabled
        configuredEqPreset = preset
        configuredCustomBands = if (customBands.size == 5) customBands else List(5) { 0 }
        configuredBassBoost = bassBoost.coerceIn(0f, 1f)
        configuredVirtualizer = virtualizer.coerceIn(0f, 1f)
        _state.update {
            it.copy(
                eqEnabled = eqEnabled,
                bassBoostLevel = configuredBassBoost,
                virtualizerLevel = configuredVirtualizer
            )
        }
        reapplyAudioEffects()
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    private fun reapplyAudioEffects() {
        val sessionId = TrubblePlaybackService.activeExoPlayer?.audioSessionId ?: 0
        if (sessionId <= 0) return
        val st = _state.value
        audioEffectsManager.applyAll(
            audioSessionId = sessionId,
            eqEnabled = configuredEqEnabled,
            preset = configuredEqPreset,
            customBands = configuredCustomBands,
            bassBoostLevel = configuredBassBoost,
            virtualizerLevel = configuredVirtualizer,
            slowedReverbEnabled = st.slowedReverbEnabled,
            reverbMix = configuredReverbMix
        )
    }

    private fun applyCurrentPlaybackParameters() {
        val st = _state.value
        val speed = st.playbackSpeed.coerceIn(0.5f, 2.0f)
        val pitch = st.playbackPitch.coerceIn(0.75f, 1.25f)
        mediaController?.setPlaybackParameters(PlaybackParameters(speed, pitch))
        if (usingHiddenYoutubeBackend) {
            hiddenYoutubeBridge.setPlaybackRate(speed)
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        setSleepTimerDurationMs(minutes * 60_000L)
    }

    fun extendSleepTimerMinutes(extraMinutes: Int) {
        val current = _state.value.sleepTimerRemainingMs
        val addedMs = extraMinutes.coerceAtLeast(1) * 60_000L
        setSleepTimerDurationMs(current + addedMs)
    }

    /**
     * Sleep Timer with smooth 10-second linear volume fade-out before pausing cleanly.
     */
    fun setSleepTimerDurationMs(totalMs: Long) {
        sleepTimerJob?.cancel()
        sleepFadeMultiplier = 1f
        if (totalMs <= 0L) {
            cancelSleepTimer()
            return
        }
        val fadeDurationMs = 10_000L
        _state.update { it.copy(sleepTimerRemainingMs = totalMs, sleepTimerEndOfTrack = false) }
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0L && isActive) {
                delay(250L)
                remaining = (remaining - 250L).coerceAtLeast(0L)
                if (remaining in 1L..fadeDurationMs) {
                    sleepFadeMultiplier = (remaining.toFloat() / fadeDurationMs.toFloat()).coerceIn(0.02f, 1f)
                    if (usingHiddenYoutubeBackend) {
                        hiddenYoutubeBridge.setVolume((sleepFadeMultiplier * 100f).toInt())
                    } else {
                        mediaController?.volume = sleepFadeMultiplier
                    }
                } else if (remaining > fadeDurationMs && sleepFadeMultiplier < 1f) {
                    sleepFadeMultiplier = 1f
                    if (usingHiddenYoutubeBackend) {
                        hiddenYoutubeBridge.setVolume(100)
                    } else {
                        mediaController?.volume = 1f
                    }
                }
                _state.update { it.copy(sleepTimerRemainingMs = remaining) }
            }
            if (isActive) {
                if (usingHiddenYoutubeBackend) hiddenYoutubeBridge.pause() else mediaController?.pause()
                sleepFadeMultiplier = 1f
                mediaController?.volume = 1f
                hiddenYoutubeBridge.setVolume(100)
                _state.update { it.copy(isPlaying = false, sleepTimerRemainingMs = 0L) }
                emitPersistSnapshot()
            }
        }
    }

    fun setSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        sleepFadeMultiplier = 1f
        mediaController?.volume = 1f
        hiddenYoutubeBridge.setVolume(100)
        _state.update { it.copy(sleepTimerRemainingMs = 0L, sleepTimerEndOfTrack = true) }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepFadeMultiplier = 1f
        mediaController?.volume = 1f
        hiddenYoutubeBridge.setVolume(100)
        _state.update { it.copy(sleepTimerRemainingMs = 0L, sleepTimerEndOfTrack = false) }
    }

    fun retryPlayback() {
        val current = _state.value.currentTrack ?: return
        hasPendingRestoredResume = false
        retryCountsByTrackId.remove(current.id)
        candidateStreamUrlsByTrackId.remove(current.id)
        streamUrlIndexByTrackId.remove(current.id)
        candidateVideoIdsByTrackId.remove(current.id)
        candidateIndexByTrackId.remove(current.id)

        _state.update {
            it.copy(
                playbackSpeed = 1.0f,
                playbackPitch = 1.0f,
                slowedReverbEnabled = false,
                playbackError = null
            )
        }

        val resumePos = if (_state.value.positionMs > 1500L) _state.value.positionMs else 0L
        resolveAndStartTrack(
            track = current.copy(streamUrl = null, youtubeVideoId = null),
            index = _state.value.currentIndex.coerceAtLeast(0),
            failedUrl = current.streamUrl,
            forceRefresh = true,
            resumePosMs = resumePos
        )
    }

    private fun buildBitrateFallbackUrls(rawUrl: String): List<String> {
        val normalized = normalizeRemoteHttpsUrl(rawUrl)
        if (!normalized.startsWith("https://")) return emptyList()
        val match = Regex("_(320|160|96|48)\\.(mp4|m4a)", RegexOption.IGNORE_CASE).find(normalized)
            ?: return listOf(normalized)
        val ext = match.groupValues[2]
        val out = LinkedHashSet<String>()
        out.add(normalized)
        listOf("320", "160", "96", "48").forEach { kbps ->
            out.add(normalized.replaceRange(match.range, "_${kbps}.$ext"))
        }
        return out.toList()
    }

    private fun normalizeRemoteHttpsUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        return when {
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
            trimmed.startsWith("//") -> "https:$trimmed"
            else -> trimmed
        }
    }

    private fun buildMediaItem(track: Track): MediaItem? {
        val offlineFile = offlinePaths[track.id]?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        val uri: Uri = when {
            offlineFile != null -> Uri.fromFile(offlineFile)
            !track.streamUrl.isNullOrBlank() -> Uri.parse(normalizeRemoteHttpsUrl(track.streamUrl))
            track.rawAudioRes != null -> Uri.parse("android.resource://${context.packageName}/${track.rawAudioRes}")
            else -> return null
        }

        val cleanArtist = track.artistName.trim().ifBlank { "Unknown Artist" }
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(cleanArtist)
            .setAlbumTitle(track.albumTitle)
            .setGenre(track.genre)
            .apply {
                track.artworkUrl?.takeIf { it.startsWith("http") || it.startsWith("content://") }
                    ?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun startPositionTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (!usingHiddenYoutubeBackend && !hasPendingRestoredResume && controller != null && _state.value.currentTrack != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0 }
                        ?: _state.value.currentTrack?.durationMs
                        ?: 0L

                    // Smooth volume modulation for 10s sleep fade-out & crossfade edges
                    var targetVol = sleepFadeMultiplier
                    if (crossfadeSec > 0 && controller.isPlaying && dur > crossfadeSec * 2500L) {
                        val fadeWindow = crossfadeSec * 1000L
                        val remaining = dur - pos
                        val cfVol = when {
                            pos < fadeWindow / 2 -> (pos.toFloat() / (fadeWindow / 2f)).coerceIn(0.35f, 1f)
                            remaining in 1..fadeWindow -> (remaining.toFloat() / fadeWindow.toFloat()).coerceIn(0.18f, 1f)
                            else -> 1f
                        }
                        targetVol *= cfVol
                    }

                    val clampedVol = targetVol.coerceIn(0.02f, 1f)
                    if (kotlin.math.abs(controller.volume - clampedVol) > 0.02f) {
                        controller.volume = clampedVol
                    }

                    // Emit to isolated position flow ONLY (never triggers full screen recomposition!)
                    _positionMs.value = pos

                    // Only update main state when duration or playing flag actually changes
                    val playingNow = controller.isPlaying
                    val cur = _state.value
                    if (cur.durationMs != dur || cur.isPlaying != playingNow) {
                        _state.update {
                            it.copy(
                                durationMs = dur,
                                isPlaying = playingNow
                            )
                        }
                    }
                    maybePersistPeriodically()
                }
                delay(300L)
            }
        }
    }

    fun release() {
        emitPersistSnapshot()
        resolveJob?.cancel()
        tickerJob?.cancel()
        sleepTimerJob?.cancel()
        hiddenYoutubeBridge.setListener(null)
        hiddenYoutubeBridge.stop()
        audioEffectsManager.release()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        scope.cancel()
    }
}
