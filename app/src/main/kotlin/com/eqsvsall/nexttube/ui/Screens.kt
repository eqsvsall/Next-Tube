package com.eqsvsall.nexttube.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.eqsvsall.nexttube.Chan
import com.eqsvsall.nexttube.Lib
import com.eqsvsall.nexttube.Prefs
import com.eqsvsall.nexttube.Vid
import com.eqsvsall.nexttube.Sfx
import com.eqsvsall.nexttube.Store
import com.eqsvsall.nexttube.fmtDur
import com.eqsvsall.nexttube.fmtViews
import com.eqsvsall.nexttube.ui.theme.LocalPalette
import androidx.compose.foundation.shape.CircleShape

@Composable
fun VideoCard(v: Vid, index: Int = 0) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .cardEnter(index)
            .pressMotion { Store.openVideo(v.url, v.title, v.thumb) },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(22.dp))
                .background(p.overlay(0.08f)),
        ) {
            AsyncImage(
                model = v.thumb,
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
            v.title,
            style = tx(15, p.ink, FontWeight.Medium),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(2.dp))
        val views = if (v.views >= 0) " • ${fmtViews(v.views)} ditonton" else ""
        Text(
            v.uploader + views,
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
    val state = rememberLazyListState()
    LoadMore(state) { Store.loadMoreHome() }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = state,
        flingBehavior = rememberLenisFling(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top, bottom = bottom),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                val topic = Store.topicLabel
                if (topic != null) item { GlassChip(topic, true) { Store.pickCategory(0) } }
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
        if (Store.homeMore) {
            item { Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) { Dots() } }
        }
    }
}

/** Daftar video dengan status muat / galat / kosong (dipakai Trending, Langganan, Riwayat, dll). */
@Composable
private fun VideoFeed(
    top: Dp,
    bottom: Dp,
    items: List<Vid>,
    loading: Boolean,
    error: String?,
    empty: String?,
    onRetry: () -> Unit,
    hasHeader: Boolean = false,
    header: @Composable () -> Unit = {},
    more: (() -> Unit)? = null,
    moreLoading: Boolean = false,
) {
    val p = LocalPalette.current
    val state = rememberLazyListState()
    if (more != null) LoadMore(state) { more() }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = state,
        flingBehavior = rememberLenisFling(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top, bottom = bottom),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        if (hasHeader) item { header() }
        if (loading) {
            item { Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) { Dots() } }
        }
        if (error != null && !loading) item { ErrorCard(error, onRetry) }
        if (!loading && error == null && items.isEmpty() && empty != null) {
            item { Text(empty, style = tx(15, p.muted), modifier = Modifier.padding(horizontal = 4.dp)) }
        }
        itemsIndexed(items, key = { i, v -> "$i-${v.url}" }) { i, v -> VideoCard(v, i) }
        if (moreLoading) {
            item { Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) { Dots() } }
        }
    }
}

@Composable
fun TrendingScreen(top: Dp, bottom: Dp) {
    VideoFeed(
        top, bottom, Store.trending, Store.trendLoading, Store.trendError, null,
        onRetry = { Store.loadTrending() },
        more = { Store.loadMoreTrending() },
        moreLoading = Store.trendMore,
    )
}

@Composable
fun SubsScreen(top: Dp, bottom: Dp) {
    val p = LocalPalette.current
    VideoFeed(
        top, bottom, Store.subsFeed, Store.subsLoading, Store.subsError,
        if (Lib.subs.isEmpty()) "Belum ada langganan. Buka sebuah video lalu tekan Berlangganan." else null,
        onRetry = { Store.loadSubs() },
        hasHeader = Lib.subs.isNotEmpty(),
        header = {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                itemsIndexed(Lib.subs.toList()) { _, c -> ChannelBubble(c) }
            }
        },
    )
}

@Composable
private fun ChannelBubble(c: Chan) {
    val p = LocalPalette.current
    Column(Modifier.width(64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AsyncImage(
            model = c.avatar,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(52.dp).clip(CircleShape).background(p.overlay(0.10f)),
        )
        Text(c.name, style = tx(11, p.soft), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun LibraryScreen(title: String, items: List<Vid>, empty: String, top: Dp, bottom: Dp, onClear: (() -> Unit)? = null) {
    val p = LocalPalette.current
    VideoFeed(
        top, bottom, items.toList(), false, null, empty, onRetry = {},
        hasHeader = true,
        header = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = tx(22, p.ink, FontWeight.Bold), modifier = Modifier.weight(1f).padding(start = 4.dp))
                if (onClear != null && items.isNotEmpty()) GlassChip("Hapus semua", false) { onClear() }
            }
        },
    )
}

@Composable
fun SearchScreen(top: Dp, bottom: Dp) {
    val p = LocalPalette.current
    val focus = LocalFocusManager.current
    val state = rememberLazyListState()
    LoadMore(state) { Store.loadMoreSearch() }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = state,
        flingBehavior = rememberLenisFling(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top, bottom = bottom),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.weight(1f).thinGlass(RoundedCornerShape(50)).padding(start = 18.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = Store.query,
                        onValueChange = { Store.onQuery(it) },
                        singleLine = true,
                        textStyle = tx(16, p.ink),
                        cursorBrush = SolidColor(p.ink),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            focus.clearFocus()
                            Store.runSearch()
                        }),
                        modifier = Modifier.weight(1f).padding(vertical = 13.dp),
                        decorationBox = { inner ->
                            if (Store.query.isEmpty()) Text("Cari video", style = tx(16, p.muted))
                            inner()
                        },
                    )
                    if (Store.query.isNotEmpty()) {
                        IconBtn(Icons.Rounded.Close, "Hapus teks", tint = p.muted, size = 36.dp) { Store.clearQuery() }
                    }
                }
                GlassButton("Cari") {
                    focus.clearFocus()
                    Store.runSearch()
                }
            }
        }
        if (Store.suggestions.isNotEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().thinGlass(RoundedCornerShape(24.dp)).padding(vertical = 6.dp)) {
                    Store.suggestions.take(8).forEach { s ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focus.clearFocus()
                                    Store.pickSuggestion(s)
                                }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = p.muted, modifier = Modifier.size(18.dp))
                            Text(s, style = tx(15, p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        }
                    }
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
        if (Store.searchMore) {
            item { Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) { Dots() } }
        }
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
            Group("Lewati sponsor (SponsorBlock)", 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Nyala", Prefs.sponsor) { Prefs.sponsor = true; Prefs.save() }
                    GlassChip("Mati", !Prefs.sponsor) { Prefs.sponsor = false; Prefs.save() }
                }
                Text("Otomatis melewati bagian sponsor, promosi, intro, dan outro. Berlaku di video berikutnya.", style = tx(13, p.muted))
            }
        }
        item {
            Group("Suara tombol", 3) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Nyala", Prefs.sound) { Prefs.sound = true; Prefs.save(); Sfx.play("ok") }
                    GlassChip("Mati", !Prefs.sound) { Prefs.sound = false; Prefs.save() }
                }
            }
        }
        item {
            Group("Tentang", 4) {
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
