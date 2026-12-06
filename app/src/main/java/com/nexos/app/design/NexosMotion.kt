package com.nexos.app.design

import androidx.compose.animation.*
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.FastOutSlowInEasing

/**
 * NEXOS Motion System — smooth but not slow.
 * All animations are compositor-friendly and respect reduced-motion settings.
 */
object NexosMotion {

    // Duration tokens
    val DurationInstant = 0L
    val DurationFast = 120L
    val DurationNormal = 240L
    val DurationSlow = 380L

    // Easing curves
    val EaseStandard = FastOutSlowInEasing
    val EaseExpressive = LinearOutSlowInEasing

    // Spring specs for physical-feeling transitions
    val SpringGentle = spring(
        dampingRatio = Spring.DampingRatioMediumLowBouncy,
        stiffness = Spring.StiffnessLow,
    )

    val SpringCrisp = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    // Standard tween specs
    val TweenFast = tween(durationMillis = DurationFast, easing = EaseStandard)
    val TweenNormal = tween(durationMillis = DurationNormal, easing = EaseStandard)
    val TweenSlow = tween(durationMillis = DurationSlow, easing = EaseExpressive)

    // Screen transition specs
    val SlideIn = TweenNormal
    val FadeIn = TweenFast
    val CardReveal = TweenFast

    // Graph animation specs
    val GraphDraw = TweenSlow

    // Overlay expansion specs
    val OverlayExpand = TweenNormal

    // Pulse animation (repeating)
    val PulseRepeat = infiniteRepeatable(
        animation = tween(
            durationMillis = 2000,
            easing = EaseStandard,
        ),
        repeatMode = RepeatMode.Reverse,
    )
}
