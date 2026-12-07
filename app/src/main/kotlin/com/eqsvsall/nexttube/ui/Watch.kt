@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.eqsvsall.nexttube.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.LifecycleOwner
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import com.eqsvsall.nexttube.Prefs
import com.eqsvsall.nexttube.Src
import com.eqsvsall.nexttube.Store
import com.eqsvsall.nexttube.Sfx
import com.eqsvsall.nexttube.WatchState
import com.eqsvsall.nexttube.Yt
import com.eqsvsall.nexttube.fmtViews
import com.eqsvsall.nexttube.ui.theme.LocalPalette
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

private fun buildSource(src: Src): MediaSource {
    val http = DefaultHttpDataSource.Factory().setUserAgent(Yt.UA).setAllowCrossProtocolRedirects(true)
    return if (src.hls) {
        HlsMediaSource.Factory(http).createMediaSource(MediaItem.fromUri(src.video))
    } else {
        val f = ProgressiveMediaSource.Factory(http)
        val v = f.createMediaSource(MediaItem.fromUri(src.video))
        if (src.audio != null) MergingMediaSource(v, f.createMediaSource(MediaItem.fromUri(src.audio))) else v
    }
}

private fun setFullscreen(activity: Activity?, on: Boolean) {
    activity ?: return
    val w = activity.window
    val c = WindowInsetsControllerCompat(w, w.decorView)
    if (on) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        c.show(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun Player(src: Src, full: Boolean, onFull: (Boolean) -> Unit, modifier: Modifier) {
    val ctx = LocalContext.current
    val owner = ctx as LifecycleOwner
    val player = remember(src) {
        ExoPlayer.Builder(ctx).build().apply {
            setMediaSource(buildSource(src))
            playWhenReady = true
            prepare()
        }
    }
    var err by remember(src) { mutableStateOf<String?>(null) }
    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                err = "Video tidak bisa diputar (${error.errorCodeName})"
                Sfx.play("err")
            }
        }
        player.addListener(l)
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) player.pause() }
        owner.lifecycle.addObserver(obs)
        onDispose {
            owner.lifecycle.removeObserver(obs)
            player.removeListener(l)
            player.release()
        }
    }
    Box(modifier.background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                PlayerView(c).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    this.player = player
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    setFullscreenButtonClickListener { onFull(!full) }
                }
            },
            update = { it.player = player },
        )
        err?.let {
            Text(it, style = tx(18, Color.White), modifier = Modifier.align(Alignment.Center).padding(20.dp))
        }
    }
}

@Composable
fun WatchScreen(w: WatchState) {
    val p = LocalPalette.current
    val activity = LocalContext.current as? Activity
    var full by remember { mutableStateOf(false) }
    var showDesc by remember { mutableStateOf(false) }
    val info: StreamInfo? = w.info
    val src = remember(info) { info?.let { Yt.pick(it, Prefs.quality) } }

    fun close() {
        setFullscreen(activity, false)
        Store.closeVideo()
    }
    BackHandler {
        if (full) {
            full = false
            setFullscreen(activity, false)
        } else close()
    }
    DisposableEffect(Unit) { onDispose { setFullscreen(activity, false) } }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize().background(p.bg).pointerInput(Unit) {}) {
        if (full && src != null) {
            Player(src, true, { on -> full = on; setFullscreen(activity, on) }, Modifier.fillMaxSize())
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = top, bottom = bottom + 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black), contentAlignment = Alignment.Center) {
                        when {
                            src != null -> Player(src, false, { on -> full = on; setFullscreen(activity, on) }, Modifier.fillMaxSize())
                            w.error != null -> Text(w.error ?: "", style = tx(18, Color.White), modifier = Modifier.padding(20.dp))
                            info != null -> Text("Tidak ada stream yang bisa diputar", style = tx(18, Color.White))
                            else -> Dots()
                        }
                    }
                }
                item {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(info?.name ?: w.title, style = tx(27, p.text))
                        if (info != null) {
                            val views = if (info.viewCount >= 0) "${fmtViews(info.viewCount)} ditonton" else ""
                            Text(info.uploaderName.orEmpty() + (if (views.isNotEmpty()) " • $views" else ""), style = tx(18, p.muted))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (src != null) GlassChip(src.label, false) {}
                                if (info.likeCount >= 0) GlassChip("${fmtViews(info.likeCount)} suka", false) {}
                            }
                            val desc = info.description?.content.orEmpty()
                            if (desc.isNotBlank()) {
                                GlassChip(if (showDesc) "Sembunyikan deskripsi" else "Deskripsi", showDesc) { showDesc = !showDesc }
                                if (showDesc) Text(desc.take(1500), style = tx(17, p.text))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton("Tutup") { close() }
                            if (w.error != null) GlassButton("Ulangi", filled = false) {
                                val u = w.url; val ti = w.title
                                Store.closeVideo(); Store.openVideo(u, ti)
                            }
                        }
                    }
                }
                val related = info?.relatedItems?.filterIsInstance<StreamInfoItem>().orEmpty()
                if (related.isNotEmpty()) {
                    item { Text("Video terkait", style = tx(26, p.text), modifier = Modifier.padding(horizontal = 20.dp)) }
                    itemsIndexed(related, key = { i, v -> "$i-${v.url}" }) { i, v ->
                        Box(Modifier.padding(horizontal = 16.dp)) { VideoCard(v, i) }
                    }
                }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}
