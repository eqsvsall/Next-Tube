package com.eqsvsall.nexttube.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import com.eqsvsall.nexttube.ui.theme.LocalPalette
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Lightweight glass for every bordered element inside the page (cards, platform tiles, pills).
 * Same edge as the header and the navbar: a dark half-transparent tint and a thin (0.8dp) bright
 * line that is strongest at the top-left, fades out along the sides and glints again at the
 * bottom-right. No inner bands or shadows.
 *
 * It only draws a fill and one gradient stroke (no RenderEffect, no blur, no shader), so dozens of
 * them stay smooth. The real lens + blur (Vyora's backdrop glass) is used for the header and navbar.
 */
@Composable
fun Modifier.thinGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    strength: Float = 1f,
): Modifier {
    val dark = LocalPalette.current.dark
    return this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply {
        when (outline) {
            is Outline.Rectangle -> addRect(outline.rect)
            is Outline.Rounded -> addRoundRect(outline.roundRect)
            is Outline.Generic -> addPath(outline.path)
        }
    }
    val w = size.width
    val h = size.height
    val rimPx = 0.8.dp.toPx()
    val s = strength.coerceIn(0f, 1.5f)

    val tint = if (dark) Color(0xFF1A1A1A).copy(alpha = 0.50f) else Color.White.copy(alpha = 0.62f)
    val rim = if (dark) {
        Brush.linearGradient(
            0f to Color.White.copy(alpha = (0.55f * s).coerceAtMost(1f)),
            0.30f to Color.White.copy(alpha = 0.10f * s),
            0.70f to Color.White.copy(alpha = 0.08f * s),
            1f to Color.White.copy(alpha = 0.42f * s),
            start = Offset.Zero,
            end = Offset(w, h),
        )
    } else {
        Brush.linearGradient(
            0f to Color.White.copy(alpha = (1f * s).coerceAtMost(1f)),
            0.30f to Color.Black.copy(alpha = 0.06f * s),
            0.70f to Color.Black.copy(alpha = 0.06f * s),
            1f to Color.Black.copy(alpha = 0.20f * s),
            start = Offset.Zero,
            end = Offset(w, h),
        )
    }

    onDrawBehind {
        drawPath(path, tint)
        drawPath(path, rim, style = Stroke(width = rimPx))
    }
}
}
