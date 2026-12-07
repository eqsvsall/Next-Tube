package com.eqsvsall.nexttube.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.eqsvsall.nexttube.Prefs
import com.eqsvsall.nexttube.Sfx
import com.eqsvsall.nexttube.Store
import com.eqsvsall.nexttube.fmtDur
import com.eqsvsall.nexttube.fmtViews
import com.eqsvsall.nexttube.thumb
import com.eqsvsall.nexttube.ui.theme.LocalPalette
import org.schabi.newpipe.extractor.stream.StreamInfoItem

@Composable
fun VideoCard(v: StreamInfoItem, index: Int = 0) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .cardEnter(index)
            .pressMotion { Store.openVideo(v.url, v.name ?: "") },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(22.dp))
                .background(p.overlay(0.08f)),
        ) {
            AsyncImage(
                model = v.thumb(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (v.duration != 0L) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .background(Color.Black.copy(alpha = 0.68f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) { Text(fmtDur(v.duration), style = tx(11, Color.White, FontWeight.Medium)) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            v.name ?: "",
            style = tx(15, p.ink, FontWeight.Medium),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(2.dp))
        val views = if (v.viewCount >= 0) " • ${fmtViews(v.viewCount)} ditonton" else ""
        Text(
            (v.uploaderName ?: "") + views,
            style = tx(12, p.muted),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
fun ErrorCard(msg: String, onRetry: () -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier.fillMaxWidth().thinGlass(RoundedCornerShape(22.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Gagal memuat", style = tx(16, p.ink, FontWeight.SemiBold))
        Text(msg, style = tx(13, p.muted))
        GlassButton("Coba lagi", onClick = onRetry)
    }
}

@Composable
fun HomeScreen(top: Dp, bottom: Dp) {
    LazyColumn(
        Modifier.fillMaxSize(),
        flingBehavior = rememberLenisFling(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top, bottom = bottom),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                itemsIndexed(Store.categories) { i, c ->
                    GlassChip(c.first, Store.homeCat == i) { Store.pickCategory(i) }
                }
            }
        }
        if (Store.homeLoading) {
            item { Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) { Dots() } }
        }
        val err = Store.homeError
        if (err != null && !Store.homeLoading) {
            item { ErrorCard(err) { Store.loadHome() } }
        }
        itemsIndexed(Store.home, key = { i, v -> "$i-${v.url}" }) { i, v -> VideoCard(v, i) }
    }
}

@Composable
fun SearchScreen(top: Dp, bottom: Dp) {
    val p = LocalPalette.current
    val focus = LocalFocusManager.current
    LazyColumn(
        Modifier.fillMaxSize(),
        flingBehavior = rememberLenisFling(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top, bottom = bottom),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicTextField(
                    value = Store.query,
                    onValueChange = { Store.query = it },
                    singleLine = true,
                    textStyle = tx(16, p.ink),
                    cursorBrush = SolidColor(p.ink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        focus.clearFocus()
                        Store.runSearch()
                    }),
                    modifier = Modifier
                        .weight(1f)
                        .thinGlass(RoundedCornerShape(50))
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    decorationBox = { inner ->
                        if (Store.query.isEmpty()) Text("Cari video", style = tx(16, p.muted))
                        inner()
                    },
                )
                GlassButton("Cari") {
                    focus.clearFocus()
                    Store.runSearch()
                }
            }
        }
        if (Store.searching) {
            item { Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) { Dots() } }
        }
        val err = Store.searchError
        if (err != null && !Store.searching) {
            item { ErrorCard(err) { Store.runSearch() } }
        }
        if (Store.searched && !Store.searching && err == null && Store.results.isEmpty()) {
            item { Text("Tidak ada hasil.", style = tx(15, p.muted)) }
        }
        itemsIndexed(Store.results, key = { i, v -> "$i-${v.url}" }) { i, v -> VideoCard(v, i) }
    }
}

/** Kartu pengaturan gaya iOS: judul kecil di atas, isi di dalam kaca tipis. */
@Composable
private fun Group(title: String, index: Int, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.cardEnter(index), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = tx(12, p.muted, FontWeight.Medium), modifier = Modifier.padding(start = 8.dp))
        Column(
            Modifier.fillMaxWidth().thinGlass(RoundedCornerShape(24.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
    }
}

@Composable
fun SettingsScreen(top: Dp, bottom: Dp) {
    val p = LocalPalette.current
    LazyColumn(
        Modifier.fillMaxSize(),
        flingBehavior = rememberLenisFling(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top, bottom = bottom),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Group("Tampilan", 0) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Gelap", Prefs.theme == "dark") { Prefs.theme = "dark"; Prefs.save() }
                    GlassChip("Terang", Prefs.theme == "light") { Prefs.theme = "light"; Prefs.save() }
                    GlassChip("Ikuti sistem", Prefs.theme == "system") { Prefs.theme = "system"; Prefs.save() }
                }
                Text("Kaca cair (blur) pada header dan navigasi", style = tx(13, p.muted))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Nyala", Prefs.liquid) { Prefs.liquid = true; Prefs.save() }
                    GlassChip("Mati", !Prefs.liquid) { Prefs.liquid = false; Prefs.save() }
                }
            }
        }
        item {
            Group("Kualitas video", 1) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(360, 480, 720, 1080).forEach { q ->
                        GlassChip("${q}p", Prefs.quality == q) { Prefs.quality = q; Prefs.save() }
                    }
                }
                Text("Dipakai saat video berikutnya dibuka.", style = tx(13, p.muted))
            }
        }
        item {
            Group("Suara tombol", 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Nyala", Prefs.sound) { Prefs.sound = true; Prefs.save(); Sfx.play("ok") }
                    GlassChip("Mati", !Prefs.sound) { Prefs.sound = false; Prefs.save() }
                }
            }
        }
        item {
            Group("Tentang", 3) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Logo(44.dp)
                    Column {
                        Text("NextTube", style = tx(18, p.ink, FontWeight.Bold))
                        Text("Versi 1.0.0", style = tx(12, p.muted))
                    }
                }
                Text("Dikembangkan oleh EQSVSALL", style = tx(14, p.ink, FontWeight.Medium))
                Text("Source Code From SANN404 FORUM GROUP", style = tx(13, p.muted))
                Text("Data video lewat NewPipe Extractor (GPL-3.0).", style = tx(12, p.muted))
            }
        }
    }
}
