package com.eqsvsall.xalltube

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.delay

@Composable
fun App() {
    val p = pal()
    val hz = remember { HazeState() }

    val view = LocalView.current
    SideEffect {
        val w = (view.context as Activity).window
        val c = WindowCompat.getInsetsController(w, view)
        c.isAppearanceLightStatusBars = !p.dark
        c.isAppearanceLightNavigationBars = !p.dark
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val botInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val headH = topInset + 70.dp
    val navH = botInset + 84.dp

    Box(Modifier.fillMaxSize().background(p.bg)) {
        // lapisan isi: dikaburkan oleh bar kaca di atasnya
        Box(Modifier.fillMaxSize().haze(state = hz)) {
            Box(Modifier.fillMaxSize().background(p.bg)) {
                DotGrid(p)
                Crossfade(targetState = Store.tab, animationSpec = tween(320), label = "tab") { tab ->
                    when (tab) {
                        0 -> HomeScreen(headH, navH)
                        1 -> SearchScreen(headH, navH)
                        else -> SettingsScreen(headH, navH)
                    }
                }
            }
        }
        Header(Modifier.align(Alignment.TopCenter), hz, p, topInset)
        BottomNav(Modifier.align(Alignment.BottomCenter), hz, p, botInset)

        Store.watch?.let { w -> key(w) { WatchScreen(w) } }
        Splash()
    }
}

@Composable
fun DotGrid(p: Pal) {
    Canvas(Modifier.fillMaxSize()) {
        val gap = 22.dp.toPx()
        val r = 1.1.dp.toPx()
        val c = p.text.copy(alpha = if (p.dark) 0.10f else 0.20f)
        var y = gap / 2
        while (y < size.height) {
            var x = gap / 2
            while (x < size.width) {
                drawCircle(c, r, Offset(x, y))
                x += gap
            }
            y += gap
        }
    }
}

/** Kaca: blur isi di belakang (Android 12+), ditambah warna tipis dan garis tepi. */
fun Modifier.glass(hz: HazeState, shape: Shape, p: Pal): Modifier =
    this
        .clip(shape)
        .hazeChild(
            state = hz,
            shape = shape,
            style = HazeStyle(
                tint = if (p.dark) Color(0x99211D2C) else Color(0x99FFFFFF),
                blurRadius = 24.dp,
            ),
        )
        .border(1.5.dp, p.line.copy(alpha = 0.55f), shape)

@Composable
fun Header(modifier: Modifier, hz: HazeState, p: Pal, top: Dp) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(top = top + 8.dp)
            .height(56.dp)
            .glass(hz, RoundedCornerShape(28.dp), p),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(34.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = p.text)) { append("Xall") }
                    withStyle(SpanStyle(color = Hot)) { append("Tube") }
                },
                style = t(29, p.text),
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(38.dp)
                    .neo(Lilac, p.line, p.shadow, 999.dp, 2.dp, 2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        Sfx.play("nav", 0.45f)
                        Store.tab = 1
                    },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Search, null, tint = Ink, modifier = Modifier.size(22.dp)) }
        }
    }
}

@Composable
fun BottomNav(modifier: Modifier, hz: HazeState, p: Pal, bot: Dp) {
    Box(
        modifier
            .padding(horizontal = 28.dp)
            .padding(bottom = bot + 14.dp)
            .glass(hz, RoundedCornerShape(32.dp), p),
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem(Store.tab == 0, "Beranda", Icons.Filled.Home, p) { Store.tab = 0 }
            NavItem(Store.tab == 1, "Cari", Icons.Filled.Search, p) { Store.tab = 1 }
            NavItem(Store.tab == 2, "Atur", Icons.Filled.Settings, p) { Store.tab = 2 }
        }
    }
}

@Composable
private fun NavItem(sel: Boolean, label: String, icon: ImageVector, p: Pal, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val sc by animateFloatAsState(
        targetValue = if (sel) 1f else 0.92f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "nav",
    )
    Row(
        Modifier
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .then(if (sel) Modifier.neo(Lilac, p.line, p.shadow, 22.dp, 3.dp, 2.dp) else Modifier)
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                Sfx.play("nav", 0.5f)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (sel) Ink else p.text, modifier = Modifier.size(24.dp))
        if (sel) {
            Spacer(Modifier.width(6.dp))
            Text(label, style = t(19, Ink))
        }
    }
}

/** Animasi pembuka: logo membal, huruf muncul berurutan, bar muat. */
@Composable
fun Splash() {
    val p = pal()
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(80)
        go = true
        Sfx.play("open")
        delay(1700)
        Store.splash = false
        Sfx.play("win", 0.4f)
    }
    val sc by animateFloatAsState(
        targetValue = if (go) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 260f),
        label = "logo",
    )
    val prog by animateFloatAsState(
        targetValue = if (go) 1f else 0f,
        animationSpec = tween(1500, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)),
        label = "prog",
    )
    AnimatedVisibility(
        visible = Store.splash,
        exit = fadeOut(tween(380)) + scaleOut(tween(380), targetScale = 1.1f),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(p.bg)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.graphicsLayer { scaleX = sc; scaleY = sc; rotationZ = (1f - sc) * -30f }) { Logo(150.dp) }
                Spacer(Modifier.height(18.dp))
                Row {
                    "XallTube".forEachIndexed { i, ch ->
                        val a by animateFloatAsState(
                            targetValue = if (go) 1f else 0f,
                            animationSpec = tween(520, delayMillis = 260 + i * 70, easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)),
                            label = "ch$i",
                        )
                        Text(
                            ch.toString(),
                            style = t(52, if (i >= 4) Hot else p.text),
                            modifier = Modifier.graphicsLayer {
                                alpha = a.coerceIn(0f, 1f)
                                translationY = (1f - a) * 60f
                            },
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                Box(Modifier.width(220.dp).height(22.dp).neo(p.paper, p.line, p.shadow, 999.dp, 4.dp, 3.dp).padding(5.dp)) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(999.dp))
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = prog
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                                }
                                .background(Hot)
                        )
                    }
                }
            }
        }
    }
}
