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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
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
private const val SEARCH = "search"
private const val SETTINGS = "settings"

private fun routeOrder(r: String): Int = when (r) { HOME -> 0; SEARCH -> 1; else -> 2 }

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
    var route by rememberSaveable { mutableStateOf(HOME) }
    LaunchedEffect(route) { tabScroll.expand() }

    val tabs = listOf(
        VyoraTab(HOME, "Beranda", Icons.Rounded.Home),
        VyoraTab(SEARCH, "Cari", Icons.Rounded.Search),
        VyoraTab(SETTINGS, "Pengaturan", Icons.Rounded.Settings),
    )
    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 80.dp
    val bottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 92.dp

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
                        SEARCH -> SearchScreen(topPad, bottomPad)
                        SETTINGS -> SettingsScreen(topPad, bottomPad)
                        else -> HomeScreen(topPad, bottomPad)
                    }
                }
            }

            GlassHeader(
                title = when (route) {
                    SEARCH -> "Cari"
                    SETTINGS -> "Pengaturan"
                    else -> ""
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            VyoraFloatingNavBar(
                tabs = tabs,
                standalone = null,
                currentRoute = route,
                onNavigate = { tab -> route = tab.route },
                scrollConnection = tabScroll,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )

            Store.watch?.let { w -> key(w) { WatchScreen(w) } }
        }
    }
}

/** Header kaca (lensa + blur seperti navbar); di bawah Android 12 jadi kaca tipis. */
@Composable
private fun GlassHeader(title: String, modifier: Modifier = Modifier) {
    val cfg = LocalGlassEffectConfig.current
    val shape = RoundedCornerShape(28.dp)
    val glass = if (Prefs.liquid && isGlassAllowed()) {
        Modifier.liquidGlass(config = cfg, shape = shape, highlightAlpha = 0.45f, backdropScale = 0.5f)
    } else {
        Modifier.thinGlass(shape)
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .then(glass)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Logo(26.dp)
        Text(
            "NextTube",
            style = tx(18, NextTubeInk, FontWeight.Bold),
            modifier = Modifier.padding(start = 10.dp).weight(1f),
        )
        if (title.isNotEmpty()) Text(title, style = tx(13, NextTubeMuted, FontWeight.Medium))
    }
}
