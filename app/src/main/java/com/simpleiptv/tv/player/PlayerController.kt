package com.simpleiptv.tv.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlayerUiState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = true,
    val isLive: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val audioNormalized: Boolean = true,
    val decoderLabel: String = "HW",
    val errorMessage: String? = null
)

@OptIn(UnstableApi::class)
class PlayerController(
    context: Context,
    initialAudioNorm: Boolean
) {
    private val normalizationProcessor = AudioNormalizationProcessor(initialEnabled = initialAudioNorm)

    private val _uiState = MutableStateFlow(PlayerUiState(audioNormalized = initialAudioNorm))
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    val player: ExoPlayer

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val isBuffering = playbackState == Player.STATE_BUFFERING
            _uiState.update {
                it.copy(
                    isBuffering = isBuffering,
                    isLive = player.isCurrentMediaItemLive,
                    durationMs = player.duration.coerceAtLeast(0L),
                    errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _uiState.update {
                it.copy(
                    isBuffering = false,
                    errorMessage = "Error de reproducción (${error.errorCodeName})"
                )
            }
        }
    }

    init {
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(false) // PCM 16-bit estable en ARMv7 y compatible con AGC
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(normalizationProcessor))
                    .build()
            }
        }.apply {
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
            // Prioriza decodificación HW del TV (MediaCodec) con fallback automático a SW
            setEnableDecoderFallback(true)
        }

        // Buffers moderados para TVs ARMv7 con memoria limitada (1–2 GB RAM)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // minBufferMs
                45_000, // maxBufferMs
                2_000,  // bufferForPlaybackMs
                4_000   // bufferForPlaybackAfterRebufferMs
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        player = ExoPlayer.Builder(context, renderersFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                addListener(listener)
                playWhenReady = true
            }
    }

    fun playUrl(url: String, startPositionMs: Long = 0L) {
        _uiState.update { it.copy(isBuffering = true, errorMessage = null) }
        val mediaItem = MediaItem.fromUri(url)
        player.setMediaItem(mediaItem)
        if (startPositionMs > 0L) {
            player.seekTo(startPositionMs)
        }
        player.prepare()
        player.play()
    }

    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun setAudioNormalization(enabled: Boolean) {
        normalizationProcessor.setEnabled(enabled)
        _uiState.update { it.copy(audioNormalized = enabled) }
    }

    fun syncProgress() {
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration.coerceAtLeast(0L)
        _uiState.update {
            it.copy(
                positionMs = pos,
                durationMs = dur,
                isLive = player.isCurrentMediaItemLive
            )
        }
    }

    fun currentPositionMs(): Long = player.currentPosition.coerceAtLeast(0L)

    fun release() {
        player.removeListener(listener)
        player.release()
    }
}
