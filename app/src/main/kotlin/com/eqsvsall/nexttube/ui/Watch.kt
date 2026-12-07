@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.eqsvsall.nexttube.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import com.eqsvsall.nexttube.Chan
import com.eqsvsall.nexttube.Cmt
import com.eqsvsall.nexttube.Hub
import com.eqsvsall.nexttube.Lib
import com.eqsvsall.nexttube.Store
import com.eqsvsall.nexttube.Vid
import com.eqsvsall.nexttube.WatchState
import com.eqsvsall.nexttube.Yt
import com.eqsvsall.nexttube.bestUrl
import com.eqsvsall.nexttube.fmtViews
import com.eqsvsall.nexttube.toVid
import com.eqsvsall.nexttube.ui.theme.LocalPalette
import androidx.media3.ui.PlayerView
import org.schabi.newpipe.extractor.stream.StreamInfoItem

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

/** Layar pemutar: memakai pemutar utama (Hub) supaya video tetap jalan saat diperkecil. */
@Composable
private fun VideoSurface(full: Boolean, onFull: (Boolean) -> Unit, modifier: Modifier) {
    Box(modifier.background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                PlayerView(c).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    player = Hub.player
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    setFullscreenButtonClickListener { onFull(!full) }
                }
            },
            update = { it.player = Hub.player },
            onRelease = { it.player = null },
        )
    }
}

@Composable
private fun CommentRow(c: Cmt, w: WatchState, depth: Int = 0) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AsyncImage(
                model = c.avatar,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(if (depth == 0) 34.dp else 26.dp).clip(CircleShape).background(p.overlay(0.10f)),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    (if (c.pinned) "Disematkan • " else "") + c.author + (if (c.date.isNotEmpty()) " • ${c.date}" else ""),
                    style = tx(12, p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(c.text, style = tx(14, p.ink))
                if (c.likes > 0) Text("${fmtViews(c.likes.toLong())} suka", style = tx(12, p.muted))
            }
        }
        if (depth == 0 && c.replyCount > 0) {
            val k = c.key
            val loaded = w.replies[k]
            Column(Modifier.padding(start = 46.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                loaded?.forEach { CommentRow(it, w, 1) }
                if (w.repliesLoading[k] == true) {
                    Dots()
                } else if (loaded == null) {
                    Text(
                        "Lihat ${c.replyCount} balasan",
                        style = tx(13, p.soft, FontWeight.Medium),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).pressMotion { Store.loadReplies(w, c) }.padding(vertical = 4.dp),
                    )
                } else if (w.repliesNext[k] != null) {
                    Text(
                        "Balasan lainnya",
                        style = tx(13, p.soft, FontWeight.Medium),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).pressMotion { Store.loadReplies(w, c) }.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun WatchScreen(w: WatchState) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val activity = ctx as? Activity
    var full by remember { mutableStateOf(false) }
    var showDesc by remember { mutableStateOf(false) }
    val info = w.info

    fun leaveFull() {
        full = false
        setFullscreen(activity, false)
    }
    BackHandler {
        if (full) leaveFull() else Store.minimizeVideo()
    }
    DisposableEffect(Unit) { onDispose { setFullscreen(activity, false) } }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val onFull: (Boolean) -> Unit = { on -> full = on; setFullscreen(activity, on) }

    Box(Modifier.fillMaxSize().background(p.bg).pointerInput(Unit) {}) {
        if (full && w.src != null) {
            VideoSurface(true, onFull, Modifier.fillMaxSize())
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                flingBehavior = rememberLenisFling(),
                contentPadding = PaddingValues(top = top, bottom = bottom + 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black), contentAlignment = Alignment.Center) {
                        val err = w.error ?: Hub.error
                        when {
                            w.src != null -> VideoSurface(false, onFull, Modifier.fillMaxSize())
                            err != null -> Column(
                                Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(err, style = tx(14, Color.White))
                                GlassButton("Ulangi", filled = false) { Store.retryWatch() }
                            }
                            else -> Dots()
                        }
                        if (w.src != null && Hub.error != null) {
                            Column(
                                Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(Hub.error ?: "", style = tx(14, Color.White))
                                GlassButton("Ulangi", filled = false) { Store.retryWatch() }
                            }
                        }
                        Hub.skipNote?.let { note ->
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 44.dp)
                                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(50))
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) { Text(note, style = tx(12, Color.White, FontWeight.Medium)) }
                        }
                        Box(
                            Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                        ) { IconBtn(Icons.Rounded.KeyboardArrowDown, "Perkecil", Color.White, 38.dp) { Store.minimizeVideo() } }
                    }
                }
                item {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(info?.name ?: w.title.ifBlank { "Memuat video" }, style = tx(19, p.ink, FontWeight.SemiBold))
                        if (info != null) {
                            val views = if (info.viewCount >= 0) "${fmtViews(info.viewCount)} ditonton" else ""
                            val date = info.textualUploadDate.orEmpty()
                            Text(listOf(views, date).filter { it.isNotEmpty() }.joinToString(" • "), style = tx(12, p.muted))

                            // kanal + berlangganan
                            val chan = Chan(info.uploaderUrl.orEmpty(), info.uploaderName.orEmpty(), info.uploaderAvatars.bestUrl())
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AsyncImage(
                                    model = chan.avatar,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(40.dp).clip(CircleShape).background(p.overlay(0.10f)),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(chan.name, style = tx(14, p.ink, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (info.uploaderSubscriberCount >= 0) {
                                        Text("${fmtViews(info.uploaderSubscriberCount)} pelanggan", style = tx(12, p.muted))
                                    }
                                }
                                if (chan.url.isNotEmpty()) {
                                    val sub = Lib.isSub(chan.url)
                                    GlassButton(if (sub) "Dilanggan" else "Berlangganan", filled = !sub) { Lib.toggleSub(chan) }
                                }
                            }

                            // aksi
                            val vid = Vid(w.url, info.name.orEmpty(), info.uploaderName.orEmpty(), info.thumbnails.bestUrl() ?: w.thumb, info.duration, info.viewCount)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassChip(
                                    if (info.likeCount >= 0) "Suka ${fmtViews(info.likeCount)}" else "Suka",
                                    Lib.isLiked(w.url),
                                ) { Lib.toggleLiked(vid) }
                                GlassChip(if (Lib.isLater(w.url)) "Tersimpan" else "Tonton nanti", Lib.isLater(w.url)) { Lib.toggleLater(vid) }
                                GlassChip("Bagikan", false) {
                                    val i = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, w.url)
                                    }
                                    ctx.startActivity(Intent.createChooser(i, null))
                                }
                                w.src?.let { GlassChip(it.label, false) {} }
                                GlassChip("Tutup video", false) { Store.closeVideo() }
                            }

                            val desc = Yt.description(info)
                            if (desc.isNotBlank()) {
                                Column(
                                    Modifier.fillMaxWidth().thinGlass(RoundedCornerShape(18.dp)).pressMotion { showDesc = !showDesc }.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text("Deskripsi", style = tx(12, p.muted, FontWeight.Medium))
                                    Text(
                                        if (showDesc) desc.take(2500) else desc,
                                        style = tx(13, p.soft),
                                        maxLines = if (showDesc) Int.MAX_VALUE else 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // komentar
                item {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        val n = if (w.comments.isNotEmpty()) " (${w.comments.size}+)" else ""
                        Text("Komentar$n", style = tx(16, p.ink, FontWeight.SemiBold))
                        when {
                            w.commentsLoading -> Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) { Dots() }
                            w.commentsDisabled -> Text("Komentar dimatikan untuk video ini.", style = tx(13, p.muted))
                            w.commentsError != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Komentar gagal dimuat: ${w.commentsError}", style = tx(13, p.muted))
                                GlassChip("Coba lagi", false) { Store.loadComments(w) }
                            }
                            w.comments.isEmpty() -> Text("Belum ada komentar.", style = tx(13, p.muted))
                            else -> {
                                w.comments.forEach { CommentRow(it, w) }
                                if (w.commentsMoreLoading) {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) { Dots() }
                                } else if (w.commentsNext != null) {
                                    GlassChip("Komentar lainnya", false) { Store.loadMoreComments(w) }
                                }
                            }
                        }
                    }
                }

                // video terkait
                val related = info?.relatedItems?.filterIsInstance<StreamInfoItem>()?.map { it.toVid() }.orEmpty()
                if (related.isNotEmpty()) {
                    item { Text("Video terkait", style = tx(16, p.ink, FontWeight.SemiBold), modifier = Modifier.padding(horizontal = 16.dp)) }
                    itemsIndexed(related, key = { i, v -> "$i-${v.url}" }) { i, v ->
                        Box(Modifier.padding(horizontal = 16.dp)) { VideoCard(v, i) }
                    }
                }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}
