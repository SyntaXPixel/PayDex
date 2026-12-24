package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.text.DecimalFormat
import kotlin.math.roundToInt

/**
 * Shared PayDex motion language powered by Material 3 Expressive spring physics
 * and Emphasized easing curves for crisp, lightweight transitions.
 */
object PayDexMotion {
    val EmphasizedDecel = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val AccelerateExit = CubicBezierEasing(0.3f, 0.0f, 1.0f, 1.0f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    const val DURATION_QUICK = 150
    const val DURATION_CARD = 240
    const val DURATION_SCREEN = 260
    const val DURATION_MODAL = 260

    // Material 3 Spatial (physical movement, scale, position) springs
    val SpatialSpring = spring<Float>(
        dampingRatio = 0.76f,
        stiffness = 440f
    )

    // Material 3 Effects (alpha, color, subtle state changes - zero overshoot)
    val EffectsSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 600f
    )

    val PressSpring = spring<Float>(
        dampingRatio = 0.7f,
        stiffness = 500f
    )

    val LayoutSpring = spring<Float>(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * Staggered slide-up + fade entrance capped inside the 400ms choreography budget.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    stepDelayMs: Long = 28L,
    distanceDp: Dp = 14.dp
): Modifier = composed {
    val density = LocalDensity.current
    val initialOffsetPx = with(density) { distanceDp.toPx() }
    val alphaAnim = remember { Animatable(0f) }
    val translateAnim = remember { Animatable(initialOffsetPx) }

    LaunchedEffect(Unit) {
        val clampedDelay = (index * stepDelayMs).coerceAtMost(180L)
        if (clampedDelay > 0L) delay(clampedDelay)
        alphaAnim.animateTo(
            targetValue = 1f,
            animationSpec = PayDexMotion.EffectsSpring
        )
    }

    LaunchedEffect(Unit) {
        val clampedDelay = (index * stepDelayMs).coerceAtMost(180L)
        if (clampedDelay > 0L) delay(clampedDelay)
        translateAnim.animateTo(
            targetValue = 0f,
            animationSpec = PayDexMotion.SpatialSpring
        )
    }

    this.graphicsLayer {
        alpha = alphaAnim.value
        translationY = translateAnim.value
    }
}

/**
 * Tactile spring-based press scale for M3 Surface/Button components that already own ripple feedback.
 */
fun Modifier.m3PressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    scaleDown: Float = 0.96f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }

    LaunchedEffect(isPressed, enabled) {
        scale.animateTo(
            targetValue = if (isPressed && enabled) scaleDown else 1f,
            animationSpec = PayDexMotion.PressSpring
        )
    }

    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * Tactile spring-based press scale + haptic click for bento cards and primary CTAs.
 */
fun Modifier.bentoClickable(
    enabled: Boolean = true,
    scaleDown: Float = 0.96f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    val hapticsAllowed = com.example.ui.theme.LocalHapticsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }

    LaunchedEffect(isPressed) {
        scale.animateTo(
            targetValue = if (isPressed && enabled) scaleDown else 1f,
            animationSpec = PayDexMotion.PressSpring
        )
    }

    this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (haptic && hapticsAllowed) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

/**
 * Subtle ambient pop-in for hero dialog / empty state icons.
 */
fun Modifier.popEntrance(delayMs: Long = 0L): Modifier = composed {
    val scaleAnim = remember { Animatable(0.86f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (delayMs > 0L) delay(delayMs)
        alphaAnim.animateTo(1f, tween(220, easing = PayDexMotion.EmphasizedDecel))
    }
    LaunchedEffect(Unit) {
        if (delayMs > 0L) delay(delayMs)
        scaleAnim.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 360f))
    }

    this.graphicsLayer {
        scaleX = scaleAnim.value
        scaleY = scaleAnim.value
        alpha = alphaAnim.value
    }
}

/**
 * Animated integer rupee counter for bento stats and totals.
 */
@Composable
fun AnimatedRupeeText(
    amount: Double,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    prefix: String = "₹",
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    val df = remember { DecimalFormat("#,##0") }
    val animatedVal by animateIntAsState(
        targetValue = amount.roundToInt(),
        animationSpec = tween(durationMillis = 480, easing = PayDexMotion.EmphasizedDecel),
        label = "rupee_counter"
    )
    Text(
        text = "$prefix${df.format(animatedVal)}",
        style = style,
        color = color,
        maxLines = maxLines,
        softWrap = false,
        overflow = overflow,
        modifier = modifier
    )
}

/**
 * Animated integer count display.
 */
@Composable
fun AnimatedCountText(
    count: Int,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    suffix: String = ""
) {
    val animatedVal by animateIntAsState(
        targetValue = count,
        animationSpec = tween(durationMillis = 380, easing = PayDexMotion.EmphasizedDecel),
        label = "count_anim"
    )
    Text(
        text = "$animatedVal$suffix",
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
    )
}

/**
 * Ambient breathing pulse dot for live alerts and active recording.
 */
@Composable
fun PulsingDot(
    color: Color,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "pulse_dot")
    val pulseScale by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier
            .size(size)
            .scale(pulseScale)
            .alpha(pulseAlpha)
            .clip(CircleShape)
            .background(color)
    )
}
