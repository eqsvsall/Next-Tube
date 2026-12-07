@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.eqsvsall.nexttube

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource

fun buildSource(src: Src): MediaSource {
    val http = DefaultHttpDataSource.Factory().setUserAgent(Yt.UA).setAllowCrossProtocolRedirects(true)
    return if (src.hls) {
        HlsMediaSource.Factory(http).createMediaSource(MediaItem.fromUri(src.video))
    } else {
        val f = ProgressiveMediaSource.Factory(http)
        val v = f.createMediaSource(MediaItem.fromUri(src.video))
        if (src.audio != null) MergingMediaSource(v, f.createMediaSource(MediaItem.fromUri(src.audio))) else v
    }
}

/** Satu pemutar utama untuk seluruh aplikasi, supaya video tetap jalan saat layar tonton diperkecil ke navigasi. */
object Hub {
    var player: ExoPlayer? = null
        private set
    var isPlaying by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun init(c: Context) {
        if (player != null) return
        val p = ExoPlayer.Builder(c.applicationContext).build()
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                this@Hub.isPlaying = isPlaying
            }

            override fun onPlayerError(error: PlaybackException) {
                this@Hub.error = "Video tidak bisa diputar (${error.errorCodeName})"
                Sfx.play("err")
            }
        })
        player = p
    }

    fun play(src: Src) {
        val p = player ?: return
        error = null
        p.setMediaSource(buildSource(src))
        p.playWhenReady = true
        p.prepare()
    }

    fun toggle() {
        val p = player ?: return
        if (p.isPlaying) p.pause() else p.play()
    }

    fun pause() {
        player?.pause()
    }

    fun stop() {
        error = null
        player?.run {
            stop()
            clearMediaItems()
        }
        isPlaying = false
    }
}
