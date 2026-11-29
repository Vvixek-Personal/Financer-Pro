package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StreakDay
import com.example.data.StreakDayStatus
import com.example.data.StreakEngine
import com.example.data.StreakSnapshot
import com.example.data.StreakTier
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

// =====================================================================================
//  Flame palette
// =====================================================================================

/** Colours for one flame: outer body, middle layer, white-hot core and the ambient glow. */
data class FlamePalette(val outer: Color, val mid: Color, val core: Color, val glow: Color)

/** Each tier gets its own flame colour so a long streak is visibly different from a new one. */
fun flamePaletteFor(tier: StreakTier, dormant: Boolean = false): FlamePalette {
    if (dormant) {
        return FlamePalette(
            outer = Color(0xFF94A3B8),
            mid = Color(0xFFCBD5E1),
            core = Color(0xFFF1F5F9),
            glow = Color(0xFF94A3B8)
        )
    }
    return when (tier) {
        StreakTier.SPARK -> FlamePalette(Color(0xFFFF7A00), Color(0xFFFFB300), Color(0xFFFFF4CC), Color(0xFFFF9E00))
        StreakTier.BRONZE -> FlamePalette(Color(0xFFFF4D1F), Color(0xFFFF9F1C), Color(0xFFFFF1B8), Color(0xFFFF6A00))
        StreakTier.SILVER -> FlamePalette(Color(0xFFEF4444), Color(0xFFFF7A1A), Color(0xFFFFE48A), Color(0xFFF97316))
        StreakTier.GOLD -> FlamePalette(Color(0xFFE11D48), Color(0xFFF59E0B), Color(0xFFFEF3C7), Color(0xFFF59E0B))
        StreakTier.PLATINUM -> FlamePalette(Color(0xFF7C3AED), Color(0xFFC026D3), Color(0xFFF5D0FE), Color(0xFFA855F7))
        StreakTier.DIAMOND -> FlamePalette(Color(0xFF1D4ED8), Color(0xFF38BDF8), Color(0xFFE0F2FE), Color(0xFF38BDF8))
        StreakTier.LEGEND -> FlamePalette(Color(0xFF047857), Color(0xFF34D399), Color(0xFFFEF9C3), Color(0xFF10B981))
    }
}

// =====================================================================================
//  Frame clock & procedural flame renderer
// =====================================================================================

/**
 * Seconds since first composition, advanced every frame. Reading it inside a draw lambda only
 * invalidates drawing (no recomposition). Frozen at 0 when animations are off.
 */
@Composable
fun rememberFrameClock(running: Boolean = LocalAnimationsEnabled.current): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    if (running) {
        LaunchedEffect(Unit) {
            val start = withFrameNanos { it }
            while (true) {
                withFrameNanos { now -> time.floatValue = (now - start) / 1_000_000_000f }
            }
        }
    }
    return time
}

/** One teardrop "tongue" of flame whose tip and waist sway with layered sine noise. */
private fun DrawScope.drawFlameTongue(
    path: Path,
    cx: Float,
    baseY: Float,
    w: Float,
    h: Float,
    t: Float,
    phase: Float,
    brush: Brush,
    alpha: Float = 1f
) {
    if (w <= 0f || h <= 0f) return
    val sway = sin(t * 3.1f + phase) * 0.55f + sin(t * 7.3f + phase * 1.7f) * 0.30f + sin(t * 13.7f + phase * 0.6f) * 0.15f
    val lick = 0.5f + 0.5f * sin(t * 5.2f + phase * 2.3f)
    val tipX = cx + sway * w * 0.18f
    val tipY = baseY - h * (0.88f + 0.12f * lick)
    val neck = sin(t * 4.4f + phase) * w * 0.06f
    val bellyR = 0.50f + 0.04f * sin(t * 2.6f + phase * 1.3f)
    val bellyL = 0.50f + 0.04f * sin(t * 2.9f + phase * 0.7f + 1.1f)

    path.reset()
    path.moveTo(tipX, tipY)
    path.cubicTo(cx + w * 0.07f + neck, baseY - h * 0.64f, cx + w * bellyR, baseY - h * 0.46f, cx + w * bellyR, baseY - h * 0.22f)
    path.cubicTo(cx + w * bellyR, baseY - h * 0.02f, cx + w * 0.26f, baseY + h * 0.06f, cx, baseY + h * 0.06f)
    path.cubicTo(cx - w * 0.26f, baseY + h * 0.06f, cx - w * bellyL, baseY - h * 0.02f, cx - w * bellyL, baseY - h * 0.22f)
    path.cubicTo(cx - w * bellyL, baseY - h * 0.46f, cx - w * 0.07f + neck, baseY - h * 0.64f, tipX, tipY)
    path.close()
    drawPath(path, brush, alpha = alpha)
}

/**
 * Draws a living, five-layer flame filling the current draw area.
 *
 * @param intensity 0..1 height multiplier (used for the ignition grow-in and the dormant state).
 */
fun DrawScope.drawLivingFlame(
    path: Path,
    t: Float,
    palette: FlamePalette,
    intensity: Float = 1f,
    glow: Boolean = true,
    glowStrength: Float = 1f
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val baseY = h * 0.94f
    val fh = h * 0.88f * intensity.coerceIn(0f, 1.2f)
    val fw = w * 0.64f * (0.6f + 0.4f * intensity.coerceIn(0f, 1f))
    if (fh <= 1f) return

    if (glow) {
        val breathe = 0.85f + 0.15f * sin(t * 2.2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.glow.copy(alpha = 0.42f * glowStrength * breathe), Color.Transparent),
                center = Offset(cx, baseY - fh * 0.42f),
                radius = max(w, h) * 0.62f
            ),
            radius = max(w, h) * 0.62f,
            center = Offset(cx, baseY - fh * 0.42f)
        )
    }

    val top = baseY - fh
    val outerBrush = Brush.verticalGradient(listOf(palette.mid, palette.outer, darken(palette.outer, 0.18f)), startY = top, endY = baseY)
    val midBrush = Brush.verticalGradient(listOf(palette.core, palette.mid, palette.outer), startY = top + fh * 0.25f, endY = baseY)
    val coreBrush = Brush.verticalGradient(listOf(Color.White, palette.core, palette.mid), startY = top + fh * 0.55f, endY = baseY)

    // Side tongues give the flame a lively three-pronged silhouette.
    drawFlameTongue(path, cx - fw * 0.27f, baseY - fh * 0.03f, fw * 0.50f, fh * 0.56f, t * 1.15f, 1.3f, outerBrush, 0.92f)
    drawFlameTongue(path, cx + fw * 0.27f, baseY - fh * 0.03f, fw * 0.50f, fh * 0.62f, t * 1.08f, 2.9f, outerBrush, 0.92f)
    drawFlameTongue(path, cx, baseY, fw, fh, t, 0f, outerBrush)
    drawFlameTongue(path, cx, baseY, fw * 0.70f, fh * 0.70f, t * 1.25f, 0.8f, midBrush)
    drawFlameTongue(path, cx, baseY - fh * 0.02f, fw * 0.40f, fh * 0.42f, t * 1.5f, 1.9f, coreBrush)
}

/** Stateless rising embers: each particle's position is a pure function of time and its index. */
fun DrawScope.drawEmbers(
    t: Float,
    count: Int,
    origin: Offset,
    spread: Float,
    rise: Float,
    palette: FlamePalette,
    dotPx: Float,
    alpha: Float = 1f
) {
    if (alpha <= 0f) return
    for (i in 0 until count) {
        val seed = (i * 0.618034f) % 1f
        val seed2 = (i * 0.414214f + 0.3f) % 1f
        val life = 1.4f + seed2 * 1.3f
        val p = ((t / life) + seed) % 1f
        val x = origin.x + (seed - 0.5f) * spread + sin(t * 2.2f + i * 1.7f) * spread * 0.14f * p
        val y = origin.y - p * rise
        val a = (sin(p * PI.toFloat()) * (1f - p * 0.35f) * alpha).coerceIn(0f, 1f)
        val r = dotPx * (0.7f + seed2 * 1.1f) * (1f - p * 0.55f)
        drawCircle(color = if (i % 3 == 0) palette.core else palette.mid, radius = r, center = Offset(x, y), alpha = a)
    }
}

private fun darken(c: Color, amount: Float) = Color(
    red = c.red * (1f - amount),
    green = c.green * (1f - amount),
    blue = c.blue * (1f - amount),
    alpha = c.alpha
)

// =====================================================================================
//  Rolling odometer number
// =====================================================================================

/** A number whose digits roll vertically, like an odometer, whenever the value changes. */
@Composable
fun RollingNumber(value: Int, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val digits = value.coerceAtLeast(0).toString()
    val animate = LocalAnimationsEnabled.current
    Row(modifier = modifier) {
        digits.forEachIndexed { index, ch ->
            // Key by position from the right so units stay units when the number gains a digit.
            key(digits.length - index) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        if (!animate) {
                            (fadeIn(tween(0)) togetherWith fadeOut(tween(0))).using(SizeTransform(clip = true))
                        } else if (targetState > initialState) {
                            val enter = slideInVertically(tween(260, easing = EmphasizedDecelerateEasing)) { it } + fadeIn(tween(180))
                            val exit = slideOutVertically(tween(220)) { -it } + fadeOut(tween(160))
                            (enter togetherWith exit).using(SizeTransform(clip = true))
                        } else {
                            val enter = slideInVertically(tween(260, easing = EmphasizedDecelerateEasing)) { -it } + fadeIn(tween(180))
                            val exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160))
                            (enter togetherWith exit).using(SizeTransform(clip = true))
                        }
                    },
                    label = "rolling_digit"
                ) { c ->
                    Text(text = c.toString(), style = style, color = color)
                }
            }
        }
    }
}

// =====================================================================================
//  Dashboard badge
// =====================================================================================

/**
 * Compact streak badge for the dashboard header: a living flame over the day count.
 *
 * When the streak is at risk (not yet completed today) the flame cools to slate and a small amber
 * dot pulses in the corner, so the user can see at a glance that today still needs doing.
 */
@Composable
fun StreakFlameLogo(
    streakCount: Int,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    atRisk: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val hapticsOn = LocalHapticsEnabled.current
    val glowOn = LocalGlowEffectsEnabled.current
    val clock = rememberFrameClock()
    val path = remember { Path() }
    val dormant = atRisk || streakCount <= 0
    val palette = flamePaletteFor(StreakEngine.tierFor(streakCount), dormant)

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = appSpring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "streak_badge_press"
    )
    val riskPulse = rememberLoopFloat(0.55f, 1f, 900, "streak_risk_pulse", FastOutSlowInEasing, reverse = true, rest = 1f)

    val tileW = size * 0.88f
    val shape = RoundedCornerShape(size * 0.30f)
    val description = when {
        streakCount <= 0 -> "No streak yet. Open streak details"
        atRisk -> "$streakCount day streak, not yet extended today. Open streak details"
        else -> "$streakCount day streak. Open streak details"
    }

    Box(
        modifier = modifier
            .size(width = tileW.coerceAtLeast(48.dp), height = size.coerceAtLeast(48.dp))
            .scale(pressScale)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = onClick != null,
                role = Role.Button
            ) {
                if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick?.invoke()
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = shape,
            color = if (isDarkModeActive) Color(0xFF14121C) else SleekSurface,
            border = BorderStroke(
                1.dp,
                Brush.verticalGradient(
                    listOf(palette.glow.copy(alpha = if (dormant) 0.35f else 0.70f), SleekBorder)
                )
            ),
            shadowElevation = 3.dp,
            modifier = Modifier.size(width = tileW, height = size)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize().padding(top = 3.dp, bottom = 2.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                ) {
                    drawLivingFlame(
                        path = path,
                        t = clock.value * if (dormant) 0.55f else 1f,
                        palette = palette,
                        intensity = if (dormant) 0.78f else 1f,
                        glow = glowOn && !dormant
                    )
                }
                RollingNumber(
                    value = streakCount,
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 12.sp),
                    color = if (dormant) SleekTextSecondary else SleekTextPrimary
                )
            }
        }
        if (atRisk && streakCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-1).dp, y = 1.dp)
                    .size(10.dp)
                    .graphicsLayer { alpha = riskPulse; scaleX = 0.85f + 0.15f * riskPulse; scaleY = 0.85f + 0.15f * riskPulse }
                    .clip(CircleShape)
                    .background(WarningOrange)
                    .border(1.5.dp, SleekSurface, CircleShape)
            )
        }
    }
}

// =====================================================================================
//  7-day strip
// =====================================================================================

private val dayLabelFormat: SimpleDateFormat
    get() = SimpleDateFormat("EEE", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") }

/** Row of the last seven days, each popping in with a stagger; today gets a fill-ring flourish. */
@Composable
fun StreakWeekStrip(
    days: List<StreakDay>,
    palette: FlamePalette,
    startDelayMs: Long = 0L,
    modifier: Modifier = Modifier
) {
    val labels = remember(days) {
        val f = dayLabelFormat
        days.map { f.format(java.util.Date(it.epochDay * 86_400_000L)) }
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        days.forEachIndexed { index, day ->
            key(day.epochDay) {
                StreakDayBubble(
                    label = labels.getOrElse(index) { "" },
                    status = day.status,
                    isToday = index == days.lastIndex,
                    palette = palette,
                    delayMs = startDelayMs + index * 70L
                )
            }
        }
    }
}

@Composable
private fun StreakDayBubble(
    label: String,
    status: StreakDayStatus,
    isToday: Boolean,
    palette: FlamePalette,
    delayMs: Long
) {
    val animate = LocalAnimationsEnabled.current
    val pop = remember { Animatable(if (animate) 0f else 1f) }
    val ring = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(status) {
        if (!animate) {
            pop.snapTo(1f); ring.snapTo(1f)
            return@LaunchedEffect
        }
        delay(delayMs)
        pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
        if (isToday && status == StreakDayStatus.ACTIVE) {
            ring.snapTo(0f)
            ring.animateTo(1f, tween(520, easing = EmphasizedDecelerateEasing))
        } else {
            ring.snapTo(1f)
        }
    }
    val pendingPulse = rememberLoopFloat(0f, 1f, 1400, "pending_ring_$label", LinearEasing, rest = 0f)

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(40.dp)) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            color = if (isToday) SleekTextPrimary else SleekTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = pop.value.coerceIn(0f, 1f) }
        ) {
            val trackColor = SleekBorder
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 2.5.dp.toPx()
                val r = size.minDimension / 2f - stroke
                when (status) {
                    StreakDayStatus.ACTIVE -> {
                        drawCircle(
                            brush = Brush.linearGradient(listOf(palette.mid, palette.outer)),
                            radius = r + stroke / 2f
                        )
                        if (isToday && ring.value < 1f) {
                            drawArc(
                                color = Color.White.copy(alpha = 0.85f),
                                startAngle = -90f,
                                sweepAngle = 360f * ring.value,
                                useCenter = false,
                                topLeft = Offset(stroke, stroke),
                                size = Size(size.width - stroke * 2, size.height - stroke * 2),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                    StreakDayStatus.FROZEN -> {
                        drawCircle(color = Color(0xFF38BDF8).copy(alpha = 0.22f), radius = r + stroke / 2f)
                        drawCircle(color = Color(0xFF38BDF8), radius = r, style = Stroke(stroke))
                    }
                    StreakDayStatus.PENDING_TODAY -> {
                        drawCircle(
                            color = palette.glow.copy(alpha = 0.9f),
                            radius = r,
                            style = Stroke(
                                width = stroke,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), phase = pendingPulse * 24f)
                            )
                        )
                    }
                    StreakDayStatus.MISSED -> drawCircle(color = trackColor, radius = r, style = Stroke(stroke))
                    StreakDayStatus.BEFORE_START -> drawCircle(color = trackColor.copy(alpha = 0.45f), radius = r, style = Stroke(stroke * 0.6f))
                }
            }
            when (status) {
                StreakDayStatus.ACTIVE -> Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            val s = if (isToday) ring.value else 1f
                            scaleX = s; scaleY = s
                        }
                )
                StreakDayStatus.FROZEN -> Icon(AppIcons.AcUnit, contentDescription = null, tint = Color(0xFF0EA5E9), modifier = Modifier.size(16.dp))
                StreakDayStatus.PENDING_TODAY -> Box(
                    modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.glow)
                )
                else -> Unit
            }
        }
    }
}

// =====================================================================================
//  Confetti physics
// =====================================================================================

private class ConfettiPiece(
    val vx: Float,
    val vy: Float,
    val color: Color,
    val w: Float,
    val h: Float,
    val spin: Float,
    val flutter: Float,
    val round: Boolean
)

private fun buildConfetti(count: Int, palette: FlamePalette, densityPx: Float): List<ConfettiPiece> {
    val rnd = kotlin.random.Random(count * 31 + palette.outer.hashCode())
    val colors = listOf(palette.outer, palette.mid, palette.core, Color(0xFF38BDF8), Color(0xFF10B981), Color(0xFFF472B6), Color(0xFFFACC15))
    return List(count) {
        val angle = (-PI / 2 + (rnd.nextFloat() - 0.5f) * PI * 1.25).toFloat()
        val speed = (520f + rnd.nextFloat() * 820f) * densityPx / 2.75f
        ConfettiPiece(
            vx = cos(angle) * speed,
            vy = sin(angle) * speed,
            color = colors[rnd.nextInt(colors.size)],
            w = (5f + rnd.nextFloat() * 5f) * densityPx / 2.75f * 2f,
            h = (8f + rnd.nextFloat() * 8f) * densityPx / 2.75f * 2f,
            spin = (rnd.nextFloat() - 0.5f) * 3f,
            flutter = rnd.nextFloat() * 6.28f,
            round = rnd.nextInt(4) == 0
        )
    }
}

/**
 * Closed-form projectile motion with linear drag (v' = g - k·v), so drawing frame N needs no state
 * from frame N-1 and dropped frames never desync the burst.
 */
private fun DrawScope.drawConfetti(pieces: List<ConfettiPiece>, origin: Offset, t: Float, gravity: Float) {
    if (t < 0f || t > 3.4f) return
    val k = 1.9f
    val e = 1f - exp(-k * t)
    val fade = (1f - ((t - 2.2f) / 1.2f)).coerceIn(0f, 1f)
    pieces.forEach { p ->
        val x = origin.x + p.vx / k * e + sin(t * 5f + p.flutter) * p.w * 1.2f * t
        val y = origin.y + (gravity / k) * t + (p.vy - gravity / k) * e / k
        val flip = abs(cos(t * 7f + p.flutter))
        rotate(degrees = p.spin * t * 220f, pivot = Offset(x, y)) {
            if (p.round) {
                drawCircle(color = p.color, radius = p.w * 0.45f, center = Offset(x, y), alpha = fade)
            } else {
                drawRect(
                    color = p.color,
                    topLeft = Offset(x - p.w / 2f, y - p.h * flip / 2f),
                    size = Size(p.w, (p.h * flip).coerceAtLeast(1f)),
                    alpha = fade
                )
            }
        }
    }
}

// =====================================================================================
//  Celebration dialog
// =====================================================================================

/**
 * Full-screen streak experience.
 *
 * Sequence (≈1.6 s): scrim fades in → a spark ignites with two shockwave rings → the flame grows
 * on a bouncy spring → the day count rolls up like an odometer → the card rises → the week strip
 * pops in day by day and today's ring fills → the milestone arc sweeps. Milestones and the first
 * day add a physics confetti burst. Embers rise for as long as the dialog is open. With animations
 * off, everything is shown in its final state immediately.
 */
@Composable
fun DailyStreakCelebrationDialog(
    snapshot: StreakSnapshot,
    streakRule: String,
    onDismiss: () -> Unit,
    onOpenSettings: (() -> Unit)? = null
) {
    val animate = LocalAnimationsEnabled.current
    val hapticsOn = LocalHapticsEnabled.current
    val glowOn = LocalGlowEffectsEnabled.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density

    val current = snapshot.current
    val celebrating = snapshot.todayComplete && current > 0
    val dormant = !celebrating
    val palette = flamePaletteFor(snapshot.tier, dormant)
    val burst = celebrating && animate && (snapshot.isMilestoneDay || current == 1)

    val scrim = remember { Animatable(if (animate) 0f else 1f) }
    val ignite = remember { Animatable(if (animate) 0f else 1f) }
    val flame = remember { Animatable(if (animate) 0f else 1f) }
    val card = remember { Animatable(if (animate) 0f else 1f) }
    val arc = remember { Animatable(if (animate) 0f else 1f) }
    val initialCount = remember {
        when {
            !animate || !celebrating -> current
            snapshot.isMilestoneDay || current == 1 -> 0
            else -> (current - 1).coerceAtLeast(0)
        }
    }
    var shownCount by remember { mutableStateOf(initialCount) }
    var burstAt by remember { mutableStateOf(-1f) }
    var dismissible by remember { mutableStateOf(!animate) }
    val clock = rememberFrameClock(animate)

    LaunchedEffect(Unit) {
        if (!animate) return@LaunchedEffect
        launch { scrim.animateTo(1f, tween(260)) }
        delay(120)
        if (hapticsOn && celebrating) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        launch { ignite.animateTo(1f, tween(700, easing = EmphasizedDecelerateEasing)) }
        delay(160)
        launch { flame.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessLow)) }
        if (burst) burstAt = clock.value
        delay(220)
        launch { card.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)) }
        delay(180)
        shownCount = current
        delay(380)
        if (hapticsOn && celebrating) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        dismissible = true
        arc.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }

    // Count-up from 0 on milestones looks better as a fast odometer run than a single jump; a
    // normal +1 day relies on the digit roll alone.
    val countDuration = if (current - initialCount > 1) 900 else 0
    val animatedCount by animateIntAsState(
        targetValue = shownCount,
        animationSpec = tween(durationMillis = countDuration, easing = EmphasizedDecelerateEasing),
        label = "streak_count"
    )

    val confetti = remember(burst) { if (burst) buildConfetti(110, palette, density) else emptyList() }
    val path = remember { Path() }

    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = scrim.value }
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF2050409), Color(0xE60B0A12), Color(0xF2050409))
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { if (dismissible) onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            // Confetti layer spans the whole screen so pieces can fly past the card.
            if (confetti.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (burstAt >= 0f) {
                        drawConfetti(
                            pieces = confetti,
                            origin = Offset(size.width / 2f, size.height * 0.30f),
                            t = clock.value - burstAt,
                            gravity = 1500f * density / 2.75f
                        )
                    }
                }
            }

            // Wrap-content height inside the centred scrim: short content is centred, tall content
            // (small phones, landscape, large text) scrolls instead of being clipped.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                // ------------------------------------------------ Emblem
                Box(modifier = Modifier.size(250.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val t = clock.value
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f

                        // Soft rotating light rays.
                        if (glowOn && !dormant) {
                            val rayCount = 14
                            val sweep = 360f / rayCount * 0.42f
                            for (i in 0 until rayCount) {
                                drawArc(
                                    brush = Brush.radialGradient(
                                        colors = listOf(palette.glow.copy(alpha = 0.20f * flame.value), Color.Transparent),
                                        center = c,
                                        radius = maxR
                                    ),
                                    startAngle = i * (360f / rayCount) + t * 9f,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = Offset(c.x - maxR, c.y - maxR),
                                    size = Size(maxR * 2, maxR * 2)
                                )
                            }
                        }

                        // Ignition: a white-hot spark plus two expanding shockwave rings.
                        val ig = ignite.value
                        if (animate && ig in 0.001f..0.999f) {
                            val sparkR = maxR * 0.16f * sin(ig * PI.toFloat())
                            drawCircle(
                                brush = Brush.radialGradient(listOf(Color.White, palette.core.copy(alpha = 0f)), center = c, radius = sparkR.coerceAtLeast(1f) * 2.2f),
                                radius = sparkR.coerceAtLeast(1f) * 2.2f,
                                center = c
                            )
                            listOf(0f, 0.22f).forEach { lag ->
                                val p = ((ig - lag) / (1f - lag)).coerceIn(0f, 1f)
                                if (p > 0f && p < 1f) {
                                    drawCircle(
                                        color = palette.glow,
                                        radius = maxR * (0.18f + 0.80f * p),
                                        center = c,
                                        alpha = (1f - p) * 0.75f,
                                        style = Stroke(width = (7.dp.toPx() * (1f - p)).coerceAtLeast(1f))
                                    )
                                }
                            }
                        }

                        // Milestone progress arc around the flame.
                        val ringR = maxR * 0.80f
                        val ringStroke = 6.dp.toPx()
                        drawCircle(color = Color.White.copy(alpha = 0.08f), radius = ringR, center = c, style = Stroke(ringStroke))
                        val prog = (if (celebrating) snapshot.milestoneProgress else 0f) * arc.value
                        if (prog > 0f) {
                            drawArc(
                                brush = Brush.sweepGradient(listOf(palette.mid, palette.outer, palette.mid), center = c),
                                startAngle = -90f,
                                sweepAngle = 360f * prog,
                                useCenter = false,
                                topLeft = Offset(c.x - ringR, c.y - ringR),
                                size = Size(ringR * 2, ringR * 2),
                                style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                            )
                        }

                        // Embers rising from the flame.
                        drawEmbers(
                            t = t,
                            count = if (dormant) 6 else 22,
                            origin = Offset(c.x, c.y + maxR * 0.30f),
                            spread = maxR * 0.70f,
                            rise = maxR * 1.05f,
                            palette = palette,
                            dotPx = 2.2.dp.toPx(),
                            alpha = flame.value.coerceIn(0f, 1f) * if (dormant) 0.5f else 1f
                        )
                    }

                    // The flame itself, floating gently.
                    val floatY = rememberLoopFloat(-5f, 5f, 2000, "celebration_float", FastOutSlowInEasing, reverse = true, rest = 0f)
                    Canvas(
                        modifier = Modifier
                            .size(width = 120.dp, height = 150.dp)
                            .offset(y = (floatY - 8f).dp)
                            .graphicsLayer {
                                val s = flame.value
                                scaleX = s.coerceAtLeast(0f)
                                scaleY = s.coerceAtLeast(0f)
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.92f)
                            }
                    ) {
                        drawLivingFlame(
                            path = path,
                            t = clock.value * if (dormant) 0.5f else 1f,
                            palette = palette,
                            intensity = if (dormant) 0.72f else 1f,
                            glow = glowOn,
                            glowStrength = if (dormant) 0.4f else 1f
                        )
                    }
                }

                // ------------------------------------------------ Count
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.graphicsLayer { alpha = flame.value.coerceIn(0f, 1f) }
                ) {
                    RollingNumber(
                        value = animatedCount,
                        style = TextStyle(fontSize = 64.sp, fontWeight = FontWeight.Black, lineHeight = 66.sp),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (current == 1) "day" else "days",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // ------------------------------------------------ Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SleekSurface,
                    border = BorderStroke(1.dp, Brush.verticalGradient(listOf(palette.glow.copy(alpha = 0.55f), SleekBorder))),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = card.value.coerceIn(0f, 1f)
                            translationY = (1f - card.value) * 60.dp.toPx()
                        }
                        // Taps on the card should not fall through to the dismiss scrim.
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        TierRibbon(snapshot = snapshot, palette = palette, dormant = dormant)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = celebrationTitle(snapshot),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = SleekTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = celebrationMessage(snapshot, streakRule),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = SleekTextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                        StreakWeekStrip(days = snapshot.recentDays, palette = flamePaletteFor(snapshot.tier), startDelayMs = 520L)
                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StreakStatChip("Best", "${snapshot.best}", AppIcons.EmojiEvents, Color(0xFFF59E0B), Modifier.weight(1f))
                            StreakStatChip("Freezes", "${snapshot.freezesAvailable}/${StreakEngine.MAX_FREEZES}", AppIcons.AcUnit, Color(0xFF0EA5E9), Modifier.weight(1f))
                            StreakStatChip("Active days", "${snapshot.totalActiveDays}", AppIcons.CalendarMonth, SleekPrimary, Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        MilestoneBar(snapshot = snapshot, palette = flamePaletteFor(snapshot.tier), progress = arc.value)

                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.outer, contentColor = textColorFor(palette.outer)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(if (celebrating) "Keep it burning" else "Got it", fontWeight = FontWeight.Bold)
                        }
                        if (onOpenSettings != null) {
                            TextButton(onClick = onOpenSettings) {
                                Icon(AppIcons.Tune, contentDescription = null, tint = SleekTextSecondary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Streak settings", color = SleekTextSecondary, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun celebrationTitle(s: StreakSnapshot): String = when {
    s.todayComplete && s.current == 1 -> "Streak started!"
    s.todayComplete && s.isMilestoneDay -> "${s.current}-day milestone!"
    s.todayComplete -> "${s.current}-day streak!"
    s.current > 0 -> "Keep your ${s.current}-day streak alive"
    s.best > 0 -> "Relight your flame"
    else -> "Light your first flame"
}

private fun celebrationMessage(s: StreakSnapshot, rule: String): String {
    val action = if (rule == "LOG_TRANSACTION") "Log a transaction" else "Open the app or log a transaction"
    return when {
        s.todayComplete && s.current == 1 && s.best > 1 -> "A fresh start. Your best is ${s.best} days — come back tomorrow to start climbing again."
        s.todayComplete && s.current == 1 -> "Day one done. Come back tomorrow to build the habit."
        s.todayComplete && s.freezesUsed > 0 && s.recentDays.any { it.status == StreakDayStatus.FROZEN } ->
            "A streak freeze covered a missed day, so your streak survived. Nice recovery."
        s.todayComplete && s.current >= s.best && s.current > 1 -> "That's your longest streak ever. Every day from here is a new record."
        s.todayComplete -> "You've shown up ${s.current} days in a row. ${s.best - s.current} more to beat your record of ${s.best}."
        s.current > 0 -> "$action before midnight to extend it to ${s.current + 1} days."
        s.best > 0 -> "Your best was ${s.best} days. $action today to start a new streak."
        else -> "$action today to start a streak. Every ${StreakEngine.FREEZE_EVERY_DAYS} days in a row earns a freeze that protects a missed day."
    }
}

@Composable
private fun TierRibbon(snapshot: StreakSnapshot, palette: FlamePalette, dormant: Boolean) {
    val accent = if (dormant) SleekTextSecondary else palette.outer
    val chipText = tintedChipFg(accent)
    Surface(
        shape = RoundedCornerShape(50),
        color = tintedChipBg(accent),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.40f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Icon(AppIcons.LocalFireDepartment, contentDescription = null, tint = chipText, modifier = Modifier.size(14.dp))
            Text(
                text = "${snapshot.tier.label.uppercase(Locale.getDefault())} TIER",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = chipText
            )
        }
    }
}

@Composable
private fun StreakStatChip(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SleekInputBg,
        border = BorderStroke(1.dp, SleekBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tintedChipFg(accent), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = SleekTextPrimary, maxLines = 1)
            Text(label, fontSize = 10.5.sp, color = SleekTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MilestoneBar(snapshot: StreakSnapshot, palette: FlamePalette, progress: Float) {
    val target = snapshot.nextMilestone
    val fraction = snapshot.milestoneProgress * progress
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (snapshot.isMilestoneDay) "Milestone reached" else "Next milestone",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = SleekTextSecondary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (snapshot.isMilestoneDay) "${snapshot.current} days" else "${snapshot.current} / $target days",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SleekTextPrimary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(SleekNeutralLight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.horizontalGradient(listOf(palette.mid, palette.outer)))
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        val left = snapshot.daysToNextMilestone
        Text(
            text = if (snapshot.isMilestoneDay) "${snapshot.current}-day milestone reached — next stop $target days"
            else "$left day${if (left == 1) "" else "s"} to the $target-day badge",
            fontSize = 11.5.sp,
            color = SleekTextSecondary,
            modifier = Modifier.align(Alignment.End)
        )
    }
}

// =====================================================================================
//  Inline streak card (used on the Streak settings screen)
// =====================================================================================

/** A non-modal summary of the streak with a live flame, for screens that aren't the dialog. */
@Composable
fun StreakSummaryCard(snapshot: StreakSnapshot, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val clock = rememberFrameClock()
    val path = remember { Path() }
    val dormant = !snapshot.todayComplete
    val palette = flamePaletteFor(snapshot.tier, dormant)
    val glowOn = LocalGlowEffectsEnabled.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SleekSurface,
        border = BorderStroke(1.dp, Brush.verticalGradient(listOf(palette.glow.copy(alpha = 0.45f), SleekBorder))),
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(modifier = Modifier.size(width = 64.dp, height = 80.dp)) {
                    drawLivingFlame(path, clock.value * if (dormant) 0.5f else 1f, palette, if (dormant) 0.75f else 1f, glow = glowOn)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        RollingNumber(
                            value = snapshot.current,
                            style = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Black, lineHeight = 36.sp),
                            color = SleekTextPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "day streak",
                            fontSize = 13.sp,
                            color = SleekTextSecondary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Text(
                        text = when {
                            snapshot.todayComplete -> "Today is done — ${snapshot.tier.label} tier"
                            snapshot.current > 0 -> "Not extended yet today"
                            else -> "No active streak"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (snapshot.atRisk) WarningOrange else SleekTextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            StreakWeekStrip(days = snapshot.recentDays, palette = flamePaletteFor(snapshot.tier))
        }
    }
}
