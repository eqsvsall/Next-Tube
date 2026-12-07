@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.eqsvsall.nexttube.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.eqsvsall.nexttube.Hub
import com.eqsvsall.nexttube.Lib
import com.eqsvsall.nexttube.Store
import com.eqsvsall.nexttube.Yt
import com.eqsvsall.nexttube.buildSource

/** Shorts: gulir vertikal, video di halaman aktif diputar otomatis dan diulang. */
@Composable
fun ShortsScreen(top: Dp, bottom: Dp) {
    val list = Store.shorts
    val ctx = LocalContext.current
    when {
        list.isEmpty() && Store.shortsLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Dots() }
        list.isEmpty() -> Box(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            ErrorCard(Store.shortsError ?: "Tidak ada Shorts.") { Store.loadShorts() }
        }
        else -> {
            val pager = rememberPagerState { list.size }
            val exo = remember {
                ExoPlayer.Builder(ctx.applicationContext).build().apply { repeatMode = Player.REPEAT_MODE_ONE }
            }
            var ready by remember { mutableStateOf(false) }
            var status by remember { mutableStateOf<String?>(null) }
            var paused by remember { mutableStateOf(false) }
            val owner = ctx as LifecycleOwner

            DisposableEffect(exo) {
                Hub.pause()
                val l = object : Player.Listener {
                    override fun onRenderedFirstFrame() {
                        ready = true
                    }
                }
                exo.addListener(l)
                val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) exo.pause() }
                owner.lifecycle.addObserver(obs)
                onDispose {
                    owner.lifecycle.removeObserver(obs)
                    exo.removeListener(l)
                    exo.release()
                }
            }
            // halaman berganti: muat video baru
            LaunchedEffect(pager.currentPage, list) {
                val v = list.getOrNull(pager.currentPage) ?: return@LaunchedEffect
                ready = false
                status = null
                paused = false
                exo.stop()
                try {
                    val info = Yt.info(v.url)
                    val src = Yt.pick(info, 720)
                    if (src == null) {
                        status = "Video tidak bisa diputar."
                    } else {
                        exo.setMediaSource(buildSource(src))
                        exo.prepare()
                        exo.playWhenReady = !Store.watchOpen
                    }
                } catch (e: Throwable) {
                    status = Yt.message(e)
                }
            }
            // layar tonton terbuka: jeda Shorts
            LaunchedEffect(Store.watchOpen) { if (Store.watchOpen) exo.pause() }

            VerticalPager(
                state = pager,
                modifier = Modifier.fillMaxSize().background(Color.Black),
                beyondViewportPageCount = 0,
            ) { page ->
                val v = list[page]
                val active = page == pager.currentPage
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (active) {
                                paused = !paused
                                if (paused) exo.pause() else exo.play()
                            }
                        },
                ) {
                    if (!(active && ready)) {
                        AsyncImage(
                            model = v.thumb,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (active) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { c ->
                                PlayerView(c).apply {
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                                    player = exo
                                }
                            },
                            update = { it.player = exo },
                        )
                        if (!ready && status == null) Box(Modifier.align(Alignment.Center)) { Dots() }
                        status?.let {
                            Text(it, style = tx(14, Color.White), modifier = Modifier.align(Alignment.Center).padding(24.dp))
                        }
                    }
                    // judul dan aksi di atas navigasi
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(0.78f)
                            .padding(start = 18.dp, bottom = bottom + 8.dp),
                    ) {
                        Text(v.uploader, style = tx(14, Color.White, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(v.title, style = tx(13, Color.White.copy(alpha = 0.85f)), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    val liked = Lib.isLiked(v.url)
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = bottom + 8.dp),
                    ) {
                        IconBtn(
                            Icons.Rounded.ThumbUp, "Suka",
                            tint = if (liked) Color.White else Color.White.copy(alpha = 0.6f),
                            size = 48.dp,
                        ) { Lib.toggleLiked(v) }
                    }
                }
            }
        }
    }
}
