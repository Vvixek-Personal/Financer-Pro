package com.example.ui

import com.example.ui.theme.*
import android.provider.Settings
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Indication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import androidx.compose.animation.core.CubicBezierEasing

/** High-end professional easing curves (Apple & Material 3 Motion Specs) */
val AppleDecelerateEasing: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
val EmphasizedDecelerateEasing: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
val EmphasizedAccelerateEasing: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
val SmoothStandardEasing: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

/** True only when the in-app switch is ON and Android's animator scale is not 0. */
val LocalAnimationsEnabled = compositionLocalOf { true }

/**
 * True when the user has haptics enabled in Settings > Appearance. Provided once at the app root
 * so every tappable tile can honour it instead of only a handful of screens checking
 * viewModel.hapticsEnabled individually (which left most of the app buzzing while the switch was
 * off).
 */
val LocalHapticsEnabled = compositionLocalOf { true }

/** True when the user turned on "Reduce motion" style compact layout (Appearance > Compact). */
val LocalCompactLayout = compositionLocalOf { false }

/**
 * True when "Glow effects" is on in Settings > Appearance. Decorative glows (streak flame aura and
 * light rays, the active dock tab halo, the savings-goal celebration glow) check this so the
 * switch has a visible effect everywhere glow is drawn.
 */
val LocalGlowEffectsEnabled = compositionLocalOf { true }

@Composable
fun systemAnimationsAllowed(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
}

fun <T> appSpring(
    enabled: Boolean,
    dampingRatio: Float = Spring.DampingRatioNoBouncy,
    stiffness: Float = Spring.StiffnessMedium
): FiniteAnimationSpec<T> =
    if (enabled) spring(dampingRatio, stiffness) else snap()

fun <T> appTween(
    enabled: Boolean,
    durationMs: Int,
    easing: Easing = AppleDecelerateEasing
): FiniteAnimationSpec<T> =
    if (enabled) tween(durationMs, easing = easing) else snap()

@Composable
fun <T> appTween(durationMs: Int, easing: Easing = AppleDecelerateEasing): FiniteAnimationSpec<T> =
    if (LocalAnimationsEnabled.current) tween(durationMs, easing = easing) else snap()

@Composable
fun <T> appSpring(
    dampingRatio: Float = Spring.DampingRatioNoBouncy,
    stiffness: Float = Spring.StiffnessMedium
): FiniteAnimationSpec<T> =
    if (LocalAnimationsEnabled.current) spring(dampingRatio, stiffness) else snap()

/** Looping float that holds [rest] (no animation, no frame work) when animations are off. */
@Composable
fun rememberLoopFloat(
    initial: Float,
    target: Float,
    durationMs: Int,
    label: String,
    easing: Easing = LinearEasing,
    reverse: Boolean = false,
    rest: Float = initial
): Float {
    if (!LocalAnimationsEnabled.current) return rest
    val transition = rememberInfiniteTransition(label = label)
    val value by transition.animateFloat(
        initialValue = initial,
        targetValue = target,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMs, easing = easing),
            repeatMode = if (reverse) RepeatMode.Reverse else RepeatMode.Restart
        ),
        label = label
    )
    return value
}

/**
 * Spring press scale modifier for Cards and custom surfaces.
 */
fun Modifier.bouncyPress(scaleDown: Float = 0.975f): Modifier = composed {
    val animationsEnabled = LocalAnimationsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animationsEnabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "professional_press_scale"
    )
    this.scale(scale)
}

/**
 * Adds high-fidelity tactile depth, elevation drop-shadow, and subtle spring press physics to Buttons and interactive components.
 */
fun Modifier.tactileDepth(
    elevation: Dp = 2.dp,
    shape: Shape = RoundedCornerShape(12.dp),
    scaleDown: Float = 0.98f
): Modifier = composed {
    val animationsEnabled = LocalAnimationsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedElevation by animateDpAsState(
        targetValue = if (isPressed && animationsEnabled) 0.5.dp else elevation,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactile_elevation"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animationsEnabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactile_scale"
    )
    this
        .scale(scale)
        .shadow(elevation = animatedElevation, shape = shape, clip = false)
}

/**
 * Smooth numeric count-up animation for balances, stats, and scores.
 */
@Composable
fun animateAmountFloat(
    targetValue: Float,
    durationMs: Int = 750
): Float {
    val animationsEnabled = LocalAnimationsEnabled.current
    if (!animationsEnabled) return targetValue
    val animVal by animateFloatAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "amount_count_up"
    )
    return animVal
}

/**
 * High-precision spring press effect for interactive chips, cards, and icons.
 */
fun Modifier.springPressEffect(
    scaleDown: Float = 0.975f,
    stiffness: Float = Spring.StiffnessMedium
): Modifier = composed {
    val animationsEnabled = LocalAnimationsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animationsEnabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = stiffness
        ),
        label = "professional_spring_press_scale"
    )
    this.scale(scale)
}

