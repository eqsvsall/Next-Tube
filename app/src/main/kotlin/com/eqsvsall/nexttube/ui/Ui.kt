package com.eqsvsall.nexttube.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eqsvsall.nexttube.Sfx
import com.eqsvsall.nexttube.ui.theme.LocalPalette
import com.eqsvsall.nexttube.ui.theme.NextTubeBg
import com.eqsvsall.nexttube.ui.theme.NextTubeInk
import com.eqsvsall.nexttube.ui.theme.NextTubeMuted
import kotlinx.coroutines.delay

fun tx(size: Int, color: Color, w: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = AppFont, fontSize = size.sp, color = color, fontWeight = w)

/** Logo: kotak membulat dengan segitiga play (satu warna, ikut tema). */
@Composable
fun Logo(size: Dp, color: Color = NextTubeInk, hole: Color = NextTubeBg) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color,
            topLeft = Offset(0f, h * 0.10f),
            size = Size(w, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.24f),
        )
        val p = Path().apply {
            moveTo(w * 0.40f, h * 0.30f)
            lineTo(w * 0.40f, h * 0.62f)
            lineTo(w * 0.68f, h * 0.46f)
            close()
        }
        drawPath(p, hole)
        drawRoundRect(
            color,
            topLeft = Offset(w * 0.26f, h * 0.90f),
            size = Size(w * 0.48f, h * 0.08f),
            cornerRadius = CornerRadius(h * 0.04f),
        )
    }
}

/** Chip kategori / pilihan dalam kaca tipis. Terpilih = terisi warna teks. */
@Composable
fun GlassChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .then(if (selected) Modifier.background(p.ink, shape) else Modifier.thinGlass(shape))
            .clip(shape)
            .pressMotion {
                Sfx.play("nav", 0.4f)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = tx(13, if (selected) p.bg else p.ink, FontWeight.Medium))
    }
}

/** Tombol utama: terisi warna teks (hitam di tema terang, putih di tema gelap). */
@Composable
fun GlassButton(text: String, modifier: Modifier = Modifier, filled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .then(if (filled) Modifier.background(p.ink, shape) else Modifier.thinGlass(shape))
            .clip(shape)
            .pressMotion {
                Sfx.play("tap")
                onClick()
            }
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = tx(14, if (filled) p.bg else p.ink, FontWeight.SemiBold))
    }
}

/** Tombol ikon bulat (header, sidebar). */
@Composable
fun IconBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, tint: Color = NextTubeInk, size: Dp = 36.dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).pressMotion {
            Sfx.play("nav", 0.35f)
            onClick()
        },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(size * 0.6f))
    }
}

/** Tiga titik yang berdenyut saat memuat. */
@Composable
fun Dots() {
    val t = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { i ->
            val a = t.animateFloat(
                0.25f, 1f,
                infiniteRepeatable(tween(600, delayMillis = i * 150, easing = LinearEasing), RepeatMode.Reverse),
                label = "d$i",
            )
            Box(
                Modifier
                    .size(9.dp)
                    .graphicsLayer { alpha = a.value; scaleX = 0.7f + 0.3f * a.value; scaleY = 0.7f + 0.3f * a.value }
                    .background(NextTubeMuted, CircleShape),
            )
        }
    }
}

/** Pembuka: logo muncul dari kecil, garis cahaya lewat, lalu memudar ke aplikasi. */
@Composable
fun Splash(onDone: () -> Unit) {
    val appear = remember { Animatable(0f) }
    val sweep = remember { Animatable(0f) }
    val out = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(650, easing = EaseEmphasized))
        sweep.animateTo(1f, tween(700, easing = LinearEasing))
        delay(120)
        out.animateTo(1f, tween(380))
        onDone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - out.value }
            .background(Color(0xFF050505)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.graphicsLayer {
                alpha = appear.value
                val s = 0.82f + 0.18f * appear.value
                scaleX = s
                scaleY = s
            },
            contentAlignment = Alignment.Center,
        ) {
            Logo(96.dp, Color(0xFFF4F4F2), Color(0xFF050505))
        }
        Canvas(Modifier.fillMaxSize()) {
            val x = size.width * (-0.3f + 1.6f * sweep.value)
            if (sweep.value in 0.01f..0.99f) {
                drawRect(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent),
                        startX = x - 120f, endX = x + 120f,
                    ),
                    topLeft = Offset(x - 120f, size.height * 0.40f),
                    size = Size(240f, size.height * 0.20f),
                )
            }
        }
    }
}
