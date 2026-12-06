package com.nexos.app.design

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * NEXOS Motion System — smooth but not slow.
 * All animations are compositor-friendly and respect reduced-motion settings.
 */
object NexosMotion {

    // Duration tokens (milliseconds)
    const val DurationInstant = 0
    const val DurationFast = 120
    const val DurationNormal = 240
    const val DurationSlow = 380

    // Easing curves
    val EaseStandard = FastOutSlowInEasing
    val EaseExpressive = LinearOutSlowInEasing

    // Spring specs for physical-feeling transitions
    val SpringGentle: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumLowBouncy,
        stiffness = Spring.StiffnessLow,
    )

    val SpringCrisp: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    // Standard tween specs
    val TweenFast: FiniteAnimationSpec<Float> = tween(durationMillis = DurationFast, easing = EaseStandard)
    val TweenNormal: FiniteAnimationSpec<Float> = tween(durationMillis = DurationNormal, easing = EaseStandard)
    val TweenSlow: FiniteAnimationSpec<Float> = tween(durationMillis = DurationSlow, easing = EaseExpressive)

    // Screen transition specs
    val SlideIn = TweenNormal
    val FadeIn = TweenFast
    val CardReveal = TweenFast

    // Graph animation specs
    val GraphDraw = TweenSlow

    // Overlay expansion specs
    val OverlayExpand = TweenNormal

    // Pulse animation (repeating)
    val PulseRepeat: androidx.compose.animation.core.InfiniteRepeatableSpec<Float> = infiniteRepeatable(
        animation = tween(
            durationMillis = 2000,
            easing = EaseStandard,
        ),
        repeatMode = RepeatMode.Reverse,
    )
}