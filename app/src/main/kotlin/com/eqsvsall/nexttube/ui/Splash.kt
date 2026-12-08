package com.eqsvsall.nexttube.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eqsvsall.nexttube.Sfx
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SplashBg = Color(0xFF050505)
private val SplashInk = Color(0xFFF4F4F2)
private const val WORD = "NextTube"

/**
 * Animasi pembuka: garis tepi layar logo digambar, terisi, segitiga play muncul memantul,
 * alas menyapu keluar, kilau lewat, lalu nama muncul huruf demi huruf dan semuanya memudar halus.
 */
@Composable
fun Splash(onDone: () -> Unit) {
    val draw = remember { Animatable(0f) }
    val fill = remember { Animatable(0f) }
    val play = remember { Animatable(0f) }
    val base = remember { Animatable(0f) }
    val sweep = remember { Animatable(0f) }
    val word = remember { Animatable(0f) }
    val out = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { draw.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
            launch { delay(400); fill.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
            launch { delay(560); play.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 320f)) }
            launch { delay(700); base.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
            launch {
                delay(900)
                Sfx.play("ok", 0.6f)
                sweep.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
            }
            launch { delay(950); word.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
        }
        delay(400)
        out.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        onDone()
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = 1f - out.value
                val s = 1f + out.value * 0.06f
                scaleX = s
                scaleY = s
            }
            .background(SplashBg),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val a = 0.10f * draw.value
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = a), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.6f,
                ),
                radius = size.minDimension * 0.6f,
                center = center,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(
                Modifier
                    .size(176.dp)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
            ) {
                val w = size.width
                val h = size.height
                val top = h * 0.10f
                val bodyH = h * 0.72f
                val r = w * 0.24f

                // 1) garis tepi digambar
                val outline = Path().apply {
                    addRoundRect(RoundRect(0f, top, w, top + bodyH, CornerRadius(r)))
                }
                val pm = PathMeasure()
                pm.setPath(outline, true)
                val seg = Path()
                pm.getSegment(0f, pm.length * draw.value, seg, true)
                drawPath(
                    seg,
                    SplashInk,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                )

                // 2) badan terisi
                if (fill.value > 0f) {
                    drawRoundRect(
                        SplashInk.copy(alpha = fill.value),
                        Offset(0f, top),
                        Size(w, bodyH),
                        CornerRadius(r),
                    )
                }

                // 3) segitiga play (lubang) muncul memantul
                val pv = play.value
                if (pv > 0f && fill.value > 0f) {
                    val tri = Path().apply {
                        moveTo(w * 0.40f, h * 0.30f)
                        lineTo(w * 0.40f, h * 0.62f)
                        lineTo(w * 0.68f, h * 0.46f)
                        close()
                    }
                    withTransform({ scale(pv, pv, Offset(w * 0.49f, h * 0.46f)) }) {
                        drawPath(tri, Color.Black, blendMode = BlendMode.Clear)
                    }
                }

                // 4) alas menyapu keluar dari tengah
                val bv = base.value
                if (bv > 0f) {
                    val bw = w * 0.48f * bv
                    drawRoundRect(
                        SplashInk,
                        Offset(w * 0.5f - bw / 2f, h * 0.90f),
                        Size(bw, h * 0.08f),
                        CornerRadius(h * 0.04f),
                    )
                }

                // 5) kilau lewat
                val sv = sweep.value
                if (sv > 0.001f && sv < 0.999f) {
                    val x = -w * 0.6f + w * 2.2f * sv
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.9f), Color.Transparent),
                            start = Offset(x - w * 0.22f, 0f),
                            end = Offset(x + w * 0.22f, h * 0.45f),
                        ),
                        blendMode = BlendMode.SrcAtop,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Row {
                WORD.forEachIndexed { i, ch ->
                    Text(
                        ch.toString(),
                        style = tx(32, SplashInk, FontWeight.Bold),
                        modifier = Modifier.graphicsLayer {
                            val t = ((word.value - i * 0.07f) / 0.4f).coerceIn(0f, 1f)
                            val e = FastOutSlowInEasing.transform(t)
                            alpha = e
                            translationY = (1f - e) * 26f
                        },
                    )
                }
            }
        }
    }
}
