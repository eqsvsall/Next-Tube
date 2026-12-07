@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.eqsvsall.nexttube

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

fun buildSource(src: Src, meta: MediaMetadata? = null): MediaSource {
    val http = DefaultHttpDataSource.Factory().setUserAgent(Yt.UA).setAllowCrossProtocolRedirects(true)
    fun item(url: String, withMeta: Boolean): MediaItem {
        val b = MediaItem.Builder().setUri(url)
        if (withMeta && meta != null) b.setMediaMetadata(meta)
        return b.build()
    }
    return if (src.hls) {
        HlsMediaSource.Factory(http).createMediaSource(item(src.video, true))
    } else {
        val f = ProgressiveMediaSource.Factory(http)
        val v = f.createMediaSource(item(src.video, true))
        if (src.audio != null) MergingMediaSource(v, f.createMediaSource(item(src.audio, false))) else v
    }
}

/** Satu pemutar utama untuk seluruh aplikasi, supaya video tetap jalan saat layar tonton diperkecil atau aplikasi di latar belakang. */
object Hub {
    var player: ExoPlayer? = null
        private set
    var isPlaying by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    /** Segmen SponsorBlock [mulai, akhir] dalam milidetik. */
    var segments: List<LongArray> = emptyList()
    var skipNote by mutableStateOf<String?>(null)

    private val main = Handler(Looper.getMainLooper())
    private var controller: Any? = null

    private val tick = object : Runnable {
        override fun run() {
            val p = player
            if (p != null && Prefs.sponsor && p.isPlaying && segments.isNotEmpty()) {
                val pos = p.currentPosition
                val seg = segments.firstOrNull { pos >= it[0] && pos < it[1] - 300 }
                if (seg != null) {
                    p.seekTo(seg[1])
                    skipNote = "Bagian sponsor dilewati"
                    main.postDelayed({ skipNote = null }, 2500)
                }
            }
            main.postDelayed(this, 400)
        }
    }

    fun init(c: Context) {
        if (player != null) return
        val app = c.applicationContext
        val p = ExoPlayer.Builder(app)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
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
        main.postDelayed(tick, 400)
    }

    /** Hubungkan ke layanan pemutaran supaya muncul notifikasi dan audio lanjut di latar belakang. */
    fun connectService(c: Context) {
        if (controller != null) return
        val app = c.applicationContext
        try {
            val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
            controller = MediaController.Builder(app, token).buildAsync()
        } catch (_: Throwable) {
        }
    }

    fun play(src: Src, title: String, artist: String, art: String?) {
        val p = player ?: return
        error = null
        segments = emptyList()
        val meta = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .apply { if (!art.isNullOrBlank()) setArtworkUri(Uri.parse(art)) }
            .build()
        p.setMediaSource(buildSource(src, meta))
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
        segments = emptyList()
        player?.run {
            stop()
            clearMediaItems()
        }
        isPlaying = false
    }
}
