package com.eqsvsall.nexttube.ui

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eqsvsall.nexttube.R
import kotlinx.coroutines.delay
import kotlin.math.abs

/** Poppins, bundled in the app (no download at runtime). */
val AppFont = FontFamily(
    Font(R.font.poppins_light, FontWeight.Light),
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_bold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
    Font(R.font.poppins_italic, FontWeight.Normal, FontStyle.Italic),
)

/** Material "emphasized decelerate": fast start, long soft landing. Feels like something with weight settling. */
val EaseEmphasized = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
val EaseOutExpo = EaseEmphasized

/**
 * Card entrance: a short rise with a soft spring and a fast fade. It plays once per item (the flag survives the
 * lazy list recycling it), so scrolling back up never replays it.
 */
fun Modifier.cardEnter(index: Int = 0): Modifier = composed {
    var played by rememberSaveable { mutableStateOf(false) }
    val p = remember { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!played) {
            delay(index.coerceIn(0, 6) * 55L)
            p.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 170f))
            played = true
        }
    }
    graphicsLayer {
        val v = p.value
        alpha = (v / 0.55f).coerceIn(0f, 1f)
        translationY = (1f - v) * 22.dp.toPx()
    }
}

/** Press feedback: the surface gives under the finger and springs back with almost no bounce. */
fun Modifier.pressMotion(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed && enabled) 0.965f else 1f,
        spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "press",
    )
    graphicsLayer { scaleX = s; scaleY = s; alpha = 1f - (1f - s) * 2f }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

/** Long, soft glide after a flick (Lenis-like): momentum fades out gradually instead of stopping short. */
class LenisFling(private val spec: DecayAnimationSpec<Float>) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        if (abs(initialVelocity) < 1f) return initialVelocity
        var last = 0f
        var left = initialVelocity
        AnimationState(0f, initialVelocity).animateDecay(spec) {
            val delta = value - last
            val consumed = scrollBy(delta)
            last = value
            left = velocity
            if (abs(delta - consumed) > 0.5f) cancelAnimation()
        }
        return left
    }
}

@Composable
fun rememberLenisFling(): FlingBehavior = remember { LenisFling(exponentialDecay(frictionMultiplier = 0.6f)) }
