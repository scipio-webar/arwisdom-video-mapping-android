package com.arwisdom.videomapping.audio

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory

/**
 * Show soundtrack audio player backed by Media3 ExoPlayer.
 * Natively supports MP3, WAV (PCM), M4A/AAC, OGG, and FLAC files synced to the mapping stage transport.
 */
class ShowAudioPlayer(
    private val context: Context,
    private val onError: (String) -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var currentUri: String? = null

    @OptIn(UnstableApi::class)
    fun sync(uriString: String?, playing: Boolean, volume: Float, muted: Boolean, speed: Float = 1f) {
        mainHandler.post {
            if (uriString.isNullOrBlank()) {
                currentUri = null
                player?.stop()
                player?.clearMediaItems()
                return@post
            }

            val p = player ?: createPlayer().also { player = it }
            if (currentUri != uriString) {
                currentUri = uriString
                p.setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
                p.prepare()
            }
            p.volume = if (muted) 0f else volume.coerceIn(0f, 1f)
            p.playbackParameters = PlaybackParameters(speed.coerceIn(0.25f, 2.0f))
            p.playWhenReady = playing
        }
    }

    @OptIn(UnstableApi::class)
    private fun createPlayer(): ExoPlayer {
        // DefaultExtractorsFactory natively includes Mp3Extractor & WavExtractor
        val extractorsFactory = DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)
        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context, extractorsFactory))
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ALL
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        onError(error.message ?: "Unsupported MP3/WAV audio format")
                    }
                })
            }
    }

    fun release() {
        val p = player
        player = null
        currentUri = null
        mainHandler.post { p?.release() }
    }
}
