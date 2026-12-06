package com.eqsvsall.xalltube

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Kotak brutalism: isi, garis tebal, dan bayangan keras. */
fun Modifier.neo(
    fill: Color,
    line: Color,
    shadow: Color,
    radius: Dp = 20.dp,
    sh: Dp = 4.dp,
    bw: Dp = 3.dp,
): Modifier = this.drawBehind {
    val r = CornerRadius(radius.toPx())
    val s = sh.toPx().coerceAtLeast(0f)
    val half = bw.toPx() / 2f
    if (s > 0f) drawRoundRect(shadow, topLeft = Offset(s, s), size = size, cornerRadius = r)
    drawRoundRect(fill, cornerRadius = r)
    drawRoundRect(
        line,
        topLeft = Offset(half, half),
        size = Size(size.width - half * 2, size.height - half * 2),
        cornerRadius = CornerRadius((radius.toPx() - half).coerceAtLeast(0f)),
        style = Stroke(bw.toPx()),
    )
}

/** Logo XallTube: layar lilac, tombol play oranye, dua antena. */
@Composable
fun Logo(size: Dp) {
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 512f
        val ink = Ink
        val rr = CornerRadius(64f * k)
        drawRoundRect(ink, Offset(92f * k, 130f * k), Size(368f * k, 288f * k), rr)
        drawRoundRect(Lilac, Offset(72f * k, 110f * k), Size(368f * k, 288f * k), rr)
        drawRoundRect(ink, Offset(72f * k, 110f * k), Size(368f * k, 288f * k), rr, style = Stroke(22f * k))
        val tri = Path().apply {
            moveTo(222f * k, 190f * k)
            lineTo(222f * k, 318f * k)
            lineTo(334f * k, 254f * k)
            close()
        }
        drawPath(tri, Hot)
        drawPath(tri, ink, style = Stroke(14f * k, join = StrokeJoin.Round))
        drawLine(ink, Offset(190f * k, 100f * k), Offset(156f * k, 52f * k), 22f * k, StrokeCap.Round)
        drawLine(ink, Offset(322f * k, 100f * k), Offset(356f * k, 52f * k), 22f * k, StrokeCap.Round)
    }
}

/** Tombol brutalism: menekan menggeser tombol ke bayangannya, ada bunyi dan getar. */
@Composable
fun NeoButton(text: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = pal()
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val off by animateDpAsState(
        targetValue = if (pressed) 4.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "press",
    )
    val haptic = LocalHapticFeedback.current
    Box(
        modifier
            .offset(off, off)
            .neo(color, p.line, p.shadow, 22.dp, 4.dp - off, 3.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = src, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                Sfx.play("tap")
                onClick()
            }
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = t(21, Ink))
    }
}

/** Chip kategori / pilihan. */
@Composable
fun NeoChip(text: String, selected: Boolean, color: Color = Lilac, onClick: () -> Unit) {
    val p = pal()
    val src = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val sc by animateFloatAsState(
        targetValue = if (selected) 1f else 0.95f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "chip",
    )
    Box(
        Modifier
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .neo(if (selected) color else p.paper, p.line, p.shadow, 999.dp, if (selected) 3.dp else 2.dp, 2.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(interactionSource = src, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                Sfx.play("nav", 0.45f)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 7.dp),
    ) {
        Text(text, style = t(18, if (selected) Ink else p.text))
    }
}

/** Kartu masuk dari bawah, bergantian, saat pertama tampil di layar. */
@Composable
fun Rise(index: Int, content: @Composable () -> Unit) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index % 4) * 60L)
        go = true
    }
    val a by animateFloatAsState(
        targetValue = if (go) 1f else 0f,
        animationSpec = tween(650, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "rise",
    )
    Box(
        Modifier.graphicsLayer {
            alpha = a.coerceIn(0f, 1f)
            translationY = (1f - a) * 90f
            val s = 0.95f + 0.05f * a
            scaleX = s
            scaleY = s
        }
    ) { content() }
}

/** Tiga titik melompat saat memuat. */
@Composable
fun Dots() {
    val tr = rememberInfiniteTransition(label = "dots")
    val cols = listOf(Lilac, Mint, Pink)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        cols.forEachIndexed { i, c ->
            val y by tr.animateFloat(
                initialValue = 0f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    keyframes {
                        durationMillis = 900
                        0f at (i * 120)
                        -16f at (i * 120 + 250)
                        0f at (i * 120 + 500)
                    }
                ),
                label = "d$i",
            )
            Box(
                Modifier
                    .offset(y = y.dp)
                    .size(18.dp)
                    .neo(c, Ink, Ink, 999.dp, 0.dp, 3.dp)
            )
        }
    }
}
