package com.eqsvsall.xalltube

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import org.schabi.newpipe.extractor.stream.StreamInfoItem

@Composable
fun VideoCard(v: StreamInfoItem) {
    val p = pal()
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val sc by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 600f),
        label = "card",
    )
    Column(
        Modifier
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .clickable(interactionSource = src, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                Store.openVideo(v.url, v.name ?: "")
            },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .neo(p.paper, p.line, p.shadow, 20.dp, 5.dp, 3.dp)
                .padding(3.dp)
                .clip(RoundedCornerShape(17.dp)),
        ) {
            AsyncImage(
                model = v.thumb(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().background(p.bg),
            )
            if (v.duration != 0L) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .neo(Yellow, Ink, Ink, 10.dp, 0.dp, 2.dp)
                        .padding(horizontal = 9.dp, vertical = 2.dp),
                ) { Text(fmtDur(v.duration), style = t(15, Ink)) }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(v.name ?: "", style = t(22, p.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        val views = if (v.viewCount >= 0) " • ${fmtViews(v.viewCount)} ditonton" else ""
        Text(
            (v.uploaderName ?: "") + views,
            style = t(17, p.dim),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ErrorCard(msg: String, onRetry: () -> Unit) {
    val p = pal()
    Column(
        Modifier.fillMaxWidth().neo(Color(0xFFFFB4A8), p.line, p.shadow, 22.dp, 5.dp, 3.dp).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Gagal memuat", style = t(26, Ink))
        Text(msg, style = t(18, Ink))
        NeoButton("Coba lagi", Mint, onClick = onRetry)
    }
}

@Composable
fun HomeScreen(top: Dp, bottom: Dp) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 22.dp, top = top + 8.dp, bottom = bottom + 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 8.dp),
            ) {
                itemsIndexed(Store.categories) { i, c ->
                    NeoChip(c.first, Store.homeCat == i, if (i % 2 == 0) Lilac else Mint) { Store.pickCategory(i) }
                }
            }
        }
        if (Store.homeLoading) {
            item { Box(Modifier.fillMaxWidth().padding(vertical = 50.dp), contentAlignment = Alignment.Center) { Dots() } }
        }
        val err = Store.homeError
        if (err != null && !Store.homeLoading) {
            item { ErrorCard(err) { Store.loadHome() } }
        }
        itemsIndexed(Store.home, key = { i, v -> "$i-${v.url}" }) { i, v ->
            Rise(i) { VideoCard(v) }
        }
    }
}

@Composable
fun SearchScreen(top: Dp, bottom: Dp) {
    val p = pal()
    val focus = LocalFocusManager.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 22.dp, top = top + 8.dp, bottom = bottom + 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BasicTextField(
                    value = Store.query,
                    onValueChange = { Store.query = it },
                    singleLine = true,
                    textStyle = t(23, p.text),
                    cursorBrush = SolidColor(Hot),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        focus.clearFocus()
                        Store.runSearch()
                    }),
                    modifier = Modifier
                        .weight(1f)
                        .neo(p.paper, p.line, p.shadow, 24.dp, 4.dp, 3.dp)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    decorationBox = { inner ->
                        if (Store.query.isEmpty()) Text("Cari video", style = t(23, p.dim))
                        inner()
                    },
                )
                NeoButton("Cari", Pink) {
                    focus.clearFocus()
                    Store.runSearch()
                }
            }
        }
        if (Store.searching) {
            item { Box(Modifier.fillMaxWidth().padding(vertical = 50.dp), contentAlignment = Alignment.Center) { Dots() } }
        }
        val err = Store.searchError
        if (err != null && !Store.searching) {
            item { ErrorCard(err) { Store.runSearch() } }
        }
        if (Store.searched && !Store.searching && err == null && Store.results.isEmpty()) {
            item { Text("Tidak ada hasil.", style = t(22, p.dim)) }
        }
        itemsIndexed(Store.results, key = { i, v -> "$i-${v.url}" }) { i, v ->
            Rise(i) { VideoCard(v) }
        }
    }
}

@Composable
private fun SettingCard(title: String, content: @Composable () -> Unit) {
    val p = pal()
    Column(
        Modifier.fillMaxWidth().neo(p.paper, p.line, p.shadow, 24.dp, 5.dp, 3.dp).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = t(26, p.text))
        content()
    }
}

private val bgPresets = listOf(
    "Lilac" to 0xFFE4DCFF,
    "Mint" to 0xFFD3F7E3,
    "Peach" to 0xFFFFE1CC,
    "Pink" to 0xFFFFD9EC,
    "Biru" to 0xFFD6E8FF,
    "Putih" to 0xFFF7F5F2,
    "Kuning" to 0xFFFFF0B8,
)

@Composable
fun SettingsScreen(top: Dp, bottom: Dp) {
    val p = pal()
    var hex by remember { mutableStateOf("") }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 22.dp, top = top + 8.dp, bottom = bottom + 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            Rise(0) {
                SettingCard("Tema") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeoChip("Terang", !Prefs.dark, Yellow) { Prefs.dark = false; Prefs.save() }
                        NeoChip("Gelap", Prefs.dark, Lilac) { Prefs.dark = true; Prefs.save() }
                    }
                }
            }
        }
        item {
            Rise(1) {
                SettingCard("Warna latar") {
                    Text("Berlaku di tema terang.", style = t(17, p.dim))
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        bgPresets.forEach { (name, c) ->
                            val col = c.toInt()
                            val sel = Prefs.bg == col
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .neo(Color(col), if (sel) Hot else p.line, p.shadow, 999.dp, if (sel) 4.dp else 2.dp, if (sel) 4.dp else 3.dp)
                                    .clip(CircleShape)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                        Sfx.play("nav", 0.45f)
                                        Prefs.bg = col
                                        Prefs.save()
                                    },
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BasicTextField(
                            value = hex,
                            onValueChange = { v ->
                                hex = v.take(7)
                                val m = Regex("^#?([0-9a-fA-F]{6})$").find(v.trim())
                                if (m != null) {
                                    Prefs.bg = (0xFF000000L or m.groupValues[1].toLong(16)).toInt()
                                    Prefs.save()
                                }
                            },
                            singleLine = true,
                            textStyle = t(21, p.text),
                            cursorBrush = SolidColor(Hot),
                            modifier = Modifier
                                .width(160.dp)
                                .neo(p.bg, p.line, p.shadow, 18.dp, 3.dp, 3.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            decorationBox = { inner ->
                                if (hex.isEmpty()) Text("#RRGGBB", style = t(21, p.dim))
                                inner()
                            },
                        )
                        NeoChip("Reset", false) { Prefs.bg = Prefs.DEFAULT_BG; Prefs.save(); hex = "" }
                    }
                }
            }
        }
        item {
            Rise(2) {
                SettingCard("Kualitas video") {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(360, 480, 720, 1080).forEach { q ->
                            NeoChip("${q}p", Prefs.quality == q, Mint) { Prefs.quality = q; Prefs.save() }
                        }
                    }
                    Text("Dipakai saat video berikutnya dibuka.", style = t(17, p.dim))
                }
            }
        }
        item {
            Rise(3) {
                SettingCard("Suara tombol") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeoChip("Nyala", Prefs.sound, Pink) { Prefs.sound = true; Prefs.save(); Sfx.play("ok") }
                        NeoChip("Mati", !Prefs.sound, Peach) { Prefs.sound = false; Prefs.save() }
                    }
                }
            }
        }
        item {
            Rise(0) {
                SettingCard("Tentang") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Logo(64.dp)
                        Column {
                            Text("XallTube", style = t(28, p.text))
                            Text("Versi 1.0 (Kotlin, tanpa WebView)", style = t(16, p.dim))
                        }
                    }
                    Text("Dikembangkan oleh EQSVSALL", style = t(20, p.text))
                    Text("Source Code From SANN404 FORUM GROUP", style = t(18, p.dim))
                    Text("Data video lewat NewPipe Extractor (GPL-3.0).", style = t(16, p.dim))
                }
            }
        }
    }
}
