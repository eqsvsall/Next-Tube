package com.eqsvsall.nexttube.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eqsvsall.nexttube.Lib
import com.eqsvsall.nexttube.Store
import com.eqsvsall.nexttube.ui.theme.LocalPalette

@Composable
private fun SideItem(icon: ImageVector, label: String, selected: Boolean, count: Int? = null, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) p.overlay(0.10f) else Color.Transparent, shape)
            .pressMotion { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (selected) p.ink else p.soft, modifier = Modifier.size(21.dp))
        Text(
            label,
            style = tx(14, if (selected) p.ink else p.soft, if (selected) FontWeight.SemiBold else FontWeight.Medium),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 14.dp).weight(1f),
        )
        if (count != null && count > 0) Text("$count", style = tx(12, p.muted))
    }
}

@Composable
private fun SideTitle(text: String) {
    val p = LocalPalette.current
    Text(text, style = tx(12, p.muted, FontWeight.Medium), modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 4.dp))
}

private val topics = listOf(
    Triple("Trending Viral", Icons.Rounded.LocalFireDepartment, "trending viral indonesia"),
    Triple("Coding & Tech", Icons.Rounded.Lightbulb, "coding programming tutorial"),
    Triple("Next.js & React", Icons.Rounded.Videocam, "Next.js React tutorial"),
    Triple("AI & Machine Learning", Icons.Rounded.Memory, "artificial intelligence machine learning"),
    Triple("Web Development", Icons.Rounded.Explore, "web development tutorial"),
)

/** Sidebar geser dari kiri, isinya sama dengan sidebar Next-Tube asli. */
@Composable
fun Sidebar() {
    val p = LocalPalette.current
    val shown = Store.sidebar
    val r = Store.route
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(shown, enter = fadeIn(tween(220)), exit = fadeOut(tween(180))) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .pointerInput(Unit) { detectTapGestures { Store.sidebar = false } },
            )
        }
        AnimatedVisibility(
            shown,
            enter = slideInHorizontally(tween(340, easing = EaseEmphasized)) { -it } + fadeIn(tween(200)),
            exit = slideOutHorizontally(tween(240)) { -it } + fadeOut(tween(160)),
        ) {
            val shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
            Column(
                Modifier
                    .fillMaxHeight()
                    .width(304.dp)
                    .background(p.bg, shape)
                    .border(0.8.dp, p.overlay(0.12f), shape)
                    .pointerInput(Unit) {}
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Row(Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Logo(26.dp)
                    Text("NextTube", style = tx(18, p.ink, FontWeight.Bold), modifier = Modifier.padding(start = 10.dp).weight(1f))
                    IconBtn(Icons.Rounded.Close, "Tutup", p.soft) { Store.sidebar = false }
                }
                SideItem(Icons.Rounded.Home, "Beranda", r == "home") { Store.go("home") }
                SideItem(Icons.Rounded.SmartDisplay, "Shorts", r == "shorts") { Store.go("shorts") }
                SideItem(Icons.Rounded.Subscriptions, "Langganan", r == "subs", Lib.subs.size) { Store.go("subs") }
                SideItem(Icons.Rounded.LocalFireDepartment, "Trending", r == "trending") { Store.go("trending") }
                SideItem(Icons.Rounded.Settings, "Pengaturan", r == "settings") { Store.go("settings") }

                SideTitle("Tersimpan & riwayat")
                SideItem(Icons.Rounded.History, "Riwayat", r == "history", Lib.history.size) { Store.go("history") }
                SideItem(Icons.Rounded.WatchLater, "Tonton nanti", r == "later", Lib.later.size) { Store.go("later") }
                SideItem(Icons.Rounded.ThumbUp, "Video disukai", r == "liked", Lib.liked.size) { Store.go("liked") }

                SideTitle("Jelajahi topik")
                topics.forEach { (label, icon, q) ->
                    SideItem(icon, label, false) { Store.openTopic(label, q) }
                }

                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier.fillMaxWidth().thinGlass(RoundedCornerShape(18.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Code, null, tint = p.muted, modifier = Modifier.size(15.dp))
                        Text("Developer", style = tx(11, p.muted, FontWeight.Medium), modifier = Modifier.padding(start = 6.dp))
                    }
                    Text("EQSVSALL", style = tx(15, p.ink, FontWeight.Bold))
                    Text("Source Code From SANN404 FORUM GROUP", style = tx(11, p.muted))
                }
                Spacer(Modifier.height(14.dp))
                Text("Terms • Privacy • Safety • NextTube", style = tx(11, p.muted), modifier = Modifier.padding(horizontal = 6.dp))
                Text("© 2026 EQSVSALL", style = tx(11, p.muted), modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 8.dp))
            }
        }
    }
}
