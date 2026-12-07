package com.eqsvsall.nexttube.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.activity.compose.BackHandler
import com.eqsvsall.nexttube.Hub
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eqsvsall.nexttube.Prefs
import com.eqsvsall.nexttube.Lib
import com.eqsvsall.nexttube.Store
import com.eqsvsall.nexttube.ui.glass.GlassEffectConfig
import com.eqsvsall.nexttube.ui.glass.LocalAppBackdrop
import com.eqsvsall.nexttube.ui.glass.LocalGlassEffectConfig
import com.eqsvsall.nexttube.ui.glass.VyoraFloatingNavBar
import com.eqsvsall.nexttube.ui.glass.VyoraTab
import com.eqsvsall.nexttube.ui.glass.backdrop.backdrops.layerBackdrop
import com.eqsvsall.nexttube.ui.glass.backdrop.backdrops.rememberLayerBackdrop
import com.eqsvsall.nexttube.ui.glass.floatingtabbar.rememberFloatingTabBarScrollConnection
import com.eqsvsall.nexttube.ui.glass.isGlassAllowed
import com.eqsvsall.nexttube.ui.glass.liquidGlass
import com.eqsvsall.nexttube.ui.theme.LocalPalette
import com.eqsvsall.nexttube.ui.theme.NextTubeBg
import com.eqsvsall.nexttube.ui.theme.NextTubeInk
import com.eqsvsall.nexttube.ui.theme.NextTubeMuted
import com.eqsvsall.nexttube.ui.theme.overlay

private const val HOME = "home"
private const val SHORTS = "shorts"
private const val SUBS = "subs"
private const val TRENDING = "trending"

private fun routeOrder(r: String): Int = when (r) { HOME -> 0; SHORTS -> 1; SUBS -> 2; TRENDING -> 3; else -> 4 }

@Composable
fun AppRoot() {
    var splashGone by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color(0xFF050505))) {
        MainShell()
        if (!splashGone) Splash { splashGone = true }
    }
}

@Composable
private fun MainShell() {
    val backdrop = rememberLayerBackdrop()
    val dark = LocalPalette.current.dark
    val glassConfig = remember(Prefs.liquid, dark) {
        GlassEffectConfig(
            globalEnabled = Prefs.liquid,
            surfaceTintColor = if (dark) Color(0xFF1A1A1A) else Color(0xFFF6F6F9),
            surfaceOpacity = if (dark) 0.5f else 0.55f,
        )
    }
    val glowA = overlay(0.07f)
    val glowB = overlay(0.05f)
    val tabScroll = rememberFloatingTabBarScrollConnection()
    val route = Store.route

    LaunchedEffect(route) {
        tabScroll.expand()
        when (route) {
            SHORTS -> if (Store.shorts.isEmpty() && !Store.shortsLoading) Store.loadShorts()
            TRENDING -> if (Store.trending.isEmpty() && !Store.trendLoading) Store.loadTrending()
            SUBS -> Store.loadSubs()
        }
    }

    BackHandler(enabled = Store.sidebar || (route != HOME && !Store.watchOpen)) {
        if (Store.sidebar) Store.sidebar = false else Store.route = HOME
    }

    val tabs = listOf(
        VyoraTab(HOME, "Beranda", Icons.Rounded.Home),
        VyoraTab(SHORTS, "Shorts", Icons.Rounded.SmartDisplay),
        VyoraTab(SUBS, "Langganan", Icons.Rounded.Subscriptions),
        VyoraTab(TRENDING, "Trending", Icons.Rounded.LocalFireDepartment),
    )
    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 66.dp
    val bottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 92.dp
    val mini = Store.watch != null && !Store.watchOpen

    CompositionLocalProvider(
        LocalAppBackdrop provides backdrop,
        LocalGlassEffectConfig provides glassConfig,
    ) {
        Box(Modifier.fillMaxSize().background(NextTubeBg)) {
            // semua yang bisa ditembus kaca
            Box(
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
                    .background(NextTubeBg)
                    .drawBehind {
                        drawRect(
                            Brush.radialGradient(
                                listOf(glowA, Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.05f),
                                radius = size.width * 0.9f,
                            ),
                        )
                        drawRect(
                            Brush.radialGradient(
                                listOf(glowB, Color.Transparent),
                                center = Offset(size.width * 0.05f, size.height * 0.75f),
                                radius = size.width * 0.8f,
                            ),
                        )
                    }
                    .nestedScroll(tabScroll),
            ) {
                AnimatedContent(
                    targetState = route,
                    transitionSpec = {
                        val dir = if (routeOrder(targetState) >= routeOrder(initialState)) 1 else -1
                        (fadeIn(tween(420, delayMillis = 90, easing = EaseEmphasized)) +
                            slideInHorizontally(tween(520, easing = EaseEmphasized)) { (it * 0.07f).toInt() * dir })
                            .togetherWith(
                                fadeOut(tween(150)) +
                                    slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -(it * 0.04f).toInt() * dir },
                            )
                    },
                    label = "tabs",
                ) { r ->
                    when (r) {
                        "shorts" -> ShortsScreen(topPad, bottomPad)
                        "subs" -> SubsScreen(topPad, bottomPad)
                        "trending" -> TrendingScreen(topPad, bottomPad)
                        "search" -> SearchScreen(topPad, bottomPad)
                        "settings" -> SettingsScreen(topPad, bottomPad)
                        "history" -> LibraryScreen("Riwayat", Lib.history, "Belum ada riwayat tontonan.", topPad, bottomPad, onClear = { Lib.clearHistory() })
                        "later" -> LibraryScreen("Tonton nanti", Lib.later, "Belum ada video yang disimpan untuk ditonton nanti.", topPad, bottomPad)
                        "liked" -> LibraryScreen("Video disukai", Lib.liked, "Belum ada video yang kamu sukai.", topPad, bottomPad)
                        else -> HomeScreen(topPad, bottomPad)
                    }
                }
            }

            GlassHeader(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            VyoraFloatingNavBar(
                tabs = tabs,
                standalone = null,
                currentRoute = route,
                onNavigate = { tab -> Store.route = tab.route },
                scrollConnection = tabScroll,
                accessory = if (mini) {
                    { isInline, contentColor, accessoryModifier ->
                        MiniVideo(isInline, contentColor, accessoryModifier)
                    }
                } else null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )

            Sidebar()

            Store.watch?.let { w -> if (Store.watchOpen) key(w) { WatchScreen(w) } }
        }
    }
}

/** Header kaca: menu di kiri, nama di tengah, cari dan pengaturan di kanan. */
@Composable
private fun GlassHeader(modifier: Modifier = Modifier) {
    val cfg = LocalGlassEffectConfig.current
    val shape = RoundedCornerShape(26.dp)
    val glass = if (Prefs.liquid && isGlassAllowed()) {
        Modifier.liquidGlass(config = cfg, shape = shape, highlightAlpha = 0.45f, backdropScale = 0.5f)
    } else {
        Modifier.thinGlass(shape)
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .then(glass),
    ) {
        Box(Modifier.align(Alignment.CenterStart).padding(start = 4.dp)) {
            IconBtn(Icons.Rounded.Menu, "Menu", size = 40.dp) { Store.sidebar = true }
        }
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            Logo(22.dp)
            Text("NextTube", style = tx(16, NextTubeInk, FontWeight.Bold), modifier = Modifier.padding(start = 8.dp))
        }
        Row(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icons.Rounded.Search, "Cari", size = 40.dp) { Store.route = "search" }
            IconBtn(Icons.Rounded.Settings, "Pengaturan", size = 40.dp) { Store.route = "settings" }
        }
    }
}
