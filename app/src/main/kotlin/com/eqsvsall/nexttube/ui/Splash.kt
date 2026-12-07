package com.eqsvsall.nexttube.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eqsvsall.nexttube.Sfx
import kotlin.math.hypot
import kotlin.random.Random
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val GRID = 7
private val SplashBg = Color(0xFF050505)
private val SplashInk = Color(0xFFF4F4F2)

private class Shard(val c: Int, val r: Int, val dx: Float, val dy: Float, val rot: Float, val delay: Float)

private fun makeShards(): List<Shard> {
    val rnd = Random(7)
    val out = ArrayList<Shard>()
    for (r in 0 until GRID) for (c in 0 until GRID) {
        // pecahan yang jauh dari tengah mulai lebih awal dan terlempar lebih jauh
        val nx = (c + 0.5f) / GRID - 0.5f
        val ny = (r + 0.5f) / GRID - 0.5f
        val dist = hypot(nx, ny)
        val ang = rnd.nextFloat() * 6.2831f
        val far = 0.9f + rnd.nextFloat() * 1.1f
        out.add(
            Shard(
                c, r,
                dx = kotlin.math.cos(ang) * far + nx * 1.5f,
                dy = kotlin.math.sin(ang) * far + ny * 1.5f,
                rot = (rnd.nextFloat() - 0.5f) * 140f,
                delay = (0.55f - dist) * 0.55f + rnd.nextFloat() * 0.12f,
            ),
        )
    }
    val minD = out.minOf { it.delay }
    return out.map { Shard(it.c, it.r, it.dx, it.dy, it.rot, it.delay - minD) }
}

/** Tanda logo (kotak membulat, segitiga play dilubangi, alas). */
private fun DrawScope.drawMark(w: Float, h: Float, alpha: Float) {
    val ink = SplashInk.copy(alpha = alpha)
    drawRoundRect(ink, Offset(0f, h * 0.10f), Size(w, h * 0.72f), CornerRadius(w * 0.24f))
    val tri = Path().apply {
        moveTo(w * 0.40f, h * 0.30f)
        lineTo(w * 0.40f, h * 0.62f)
        lineTo(w * 0.68f, h * 0.46f)
        close()
    }
    drawPath(tri, Color.Black, blendMode = BlendMode.Clear)
    drawRoundRect(ink, Offset(w * 0.26f, h * 0.90f), Size(w * 0.48f, h * 0.08f), CornerRadius(h * 0.04f))
}

/**
 * Animasi pembuka: logo pecah jadi kepingan, melayang kembali menyatu pelan-pelan,
 * kilau cahaya lewat di atasnya, nama muncul, lalu memudar mulus ke halaman utama.
 */
@Composable
fun Splash(onDone: () -> Unit) {
    val shards = remember { makeShards() }
    val maxDelay = remember(shards) { shards.maxOf { it.delay } }
    val assemble = remember { Animatable(0f) }
    val sweep = remember { Animatable(0f) }
    val word = remember { Animatable(0f) }
    val out = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        assemble.animateTo(1f, tween(1900, easing = LinearEasing))
        Sfx.play("ok", 0.6f)
        coroutineScope {
            launch { sweep.animateTo(1f, tween(950, easing = FastOutSlowInEasing)) }
            launch {
                delay(250)
                word.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
            }
        }
        delay(350)
        out.animateTo(1f, tween(500))
        onDone()
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - out.value }
            .background(SplashBg),
        contentAlignment = Alignment.Center,
    ) {
        // cahaya lembut di belakang logo
        Canvas(Modifier.fillMaxSize()) {
            val a = 0.10f * assemble.value
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = a), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.62f,
                ),
                radius = size.minDimension * 0.62f,
                center = center,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(
                Modifier
                    .size(200.dp)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
            ) {
                val w = size.width
                val h = size.height
                val cw = w / GRID
                val ch = h / GRID
                val span = (1f - maxDelay).coerceAtLeast(0.2f)
                shards.forEach { s ->
                    val t = ((assemble.value - s.delay) / span).coerceIn(0f, 1f)
                    if (t > 0f) {
                        val e = FastOutSlowInEasing.transform(t)
                        val inv = 1f - e
                        withTransform({
                            translate(s.dx * w * inv, s.dy * h * inv)
                            rotate(s.rot * inv, Offset((s.c + 0.5f) * cw, (s.r + 0.5f) * ch))
                        }) {
                            clipRect(s.c * cw, s.r * ch, (s.c + 1) * cw + 0.6f, (s.r + 1) * ch + 0.6f) {
                                drawMark(w, h, e)
                            }
                        }
                    }
                }
                val sv = sweep.value
                if (sv > 0.001f && sv < 0.999f) {
                    val x = -w * 0.6f + w * 2.2f * sv
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.95f), Color.Transparent),
                            start = Offset(x - w * 0.22f, 0f),
                            end = Offset(x + w * 0.22f, h * 0.45f),
                        ),
                        blendMode = BlendMode.SrcAtop,
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            Text(
                "NextTube",
                style = tx(30, SplashInk, FontWeight.Bold),
                modifier = Modifier.graphicsLayer {
                    alpha = word.value
                    translationY = (1f - word.value) * 18f
                },
            )
        }
    }
}
