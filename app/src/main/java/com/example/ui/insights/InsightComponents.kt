package com.example.ui.insights

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppIcons
import com.example.ui.LocalAnimationsEnabled
import com.example.ui.LocalCompactLayout
import com.example.ui.LocalHapticsEnabled
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/** Accent colour used for a severity's icon, chip and progress bar. */
fun severityAccent(severity: InsightSeverity): Color = when (severity) {
    InsightSeverity.ALERT -> ExpenseRed
    InsightSeverity.WARNING -> WarningOrange
    InsightSeverity.POSITIVE -> IncomeGreen
    InsightSeverity.INFO -> SleekPrimary
}

fun severityLabel(severity: InsightSeverity): String = when (severity) {
    InsightSeverity.ALERT -> "Needs attention"
    InsightSeverity.WARNING -> "Heads up"
    InsightSeverity.POSITIVE -> "Good news"
    InsightSeverity.INFO -> "Tip"
}

fun insightIcon(kind: InsightKind): ImageVector = when (kind) {
    InsightKind.GETTING_STARTED -> AppIcons.Lightbulb
    InsightKind.BUDGET_PACE -> AppIcons.Speed
    InsightKind.CATEGORY_BUDGET -> AppIcons.PieChart
    InsightKind.CATEGORY_SPIKE -> AppIcons.TrendingUp
    InsightKind.SPENDING_TREND -> AppIcons.TrendingDown
    InsightKind.LARGE_TRANSACTION -> AppIcons.NotificationsActive
    InsightKind.RECURRING_PAYMENTS -> AppIcons.Repeat
    InsightKind.SAVINGS_RATE -> AppIcons.Savings
    InsightKind.WEEKEND_PATTERN -> AppIcons.Event
    InsightKind.NO_SPEND_DAYS -> AppIcons.CheckCircle
    InsightKind.TOP_CATEGORY -> AppIcons.Category
    InsightKind.LOGGING_GAP -> AppIcons.Schedule
}

/**
 * Dashboard card that pages through the on-device insights, most important first.
 *
 * Swipe to browse, tap the action to jump to the relevant screen, or dismiss an insight for the
 * rest of the day. Shows nothing when there is nothing worth saying.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MoneyInsightsCard(
    insights: List<MoneyInsight>,
    onAction: (InsightAction) -> Unit,
    onDismiss: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = insights.isNotEmpty(),
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(160)) + shrinkVertically(tween(220)),
        modifier = modifier
    ) {
        // Keep the last non-empty list so the exit animation has content to fade out.
        var lastNonEmpty by remember { mutableStateOf(insights) }
        SideEffect { if (insights.isNotEmpty()) lastNonEmpty = insights }
        val shown = if (insights.isNotEmpty()) insights else lastNonEmpty
        if (shown.isEmpty()) return@AnimatedVisibility

        val compact = LocalCompactLayout.current
        val pagerState = rememberPagerState(pageCount = { shown.size })
        val scope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current
        val hapticsOn = LocalHapticsEnabled.current
        val animate = LocalAnimationsEnabled.current

        // When the list shrinks (after a dismissal) make sure the pager isn't left past the end.
        LaunchedEffect(shown.size) {
            if (pagerState.currentPage > shown.lastIndex && shown.isNotEmpty()) {
                pagerState.scrollToPage(shown.lastIndex)
            }
        }

        val current = shown.getOrNull(pagerState.currentPage) ?: shown.first()
        val accent by animateColorAsState(severityAccent(current.severity), tween(if (animate) 300 else 0), label = "insight_accent")

        Surface(
            shape = SleekShapes.card,
            color = SleekSurface,
            border = BorderStroke(1.dp, SleekBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = if (compact) 10.dp else 14.dp)) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 16.dp, end = 4.dp)
                ) {
                    Icon(AppIcons.AutoAwesome, contentDescription = null, tint = tintedChipFg(SleekPrimary), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Money insights",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SleekTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (shown.size > 1) {
                        Text(
                            text = "${pagerState.currentPage + 1} of ${shown.size}",
                            fontSize = 11.sp,
                            color = SleekTextSecondary
                        )
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                        Icon(AppIcons.Tune, contentDescription = "Insight settings", tint = SleekTextSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 12.dp,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                    key = { index -> shown.getOrNull(index)?.id ?: index },
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val insight = shown.getOrNull(page) ?: return@HorizontalPager
                    // Neighbouring pages shrink and fade slightly for a sense of depth.
                    val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                    InsightPage(
                        insight = insight,
                        onAction = {
                            if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAction(insight.action)
                        },
                        onDismiss = {
                            if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDismiss(insight.id)
                        },
                        modifier = Modifier.graphicsLayer {
                            val s = 1f - 0.05f * offset
                            scaleX = s; scaleY = s
                            alpha = 1f - 0.35f * offset
                        }
                    )
                }

                if (shown.size > 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        shown.forEachIndexed { index, item ->
                            val selected = index == pagerState.currentPage
                            val w by animateDpAsState(if (selected) 18.dp else 6.dp, tween(if (animate) 220 else 0), label = "insight_dot")
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(w)
                                    .clip(CircleShape)
                                    .background(if (selected) accent else severityAccent(item.severity).copy(alpha = 0.30f))
                                    .clickable { scope.launch { if (animate) pagerState.animateScrollToPage(index) else pagerState.scrollToPage(index) } }
                                    .semantics { contentDescription = "Insight ${index + 1}" }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightPage(
    insight: MoneyInsight,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = severityAccent(insight.severity)
    val animate = LocalAnimationsEnabled.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SleekInputBg,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isDarkModeActive) 0.35f else 0.22f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Severity rail, as tall as the content beside it.
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Column(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tintedChipBg(accent)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(insightIcon(insight.kind), contentDescription = null, tint = tintedChipFg(accent), modifier = Modifier.size(17.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = severityLabel(insight.severity).uppercase(),
                            fontSize = 9.5.sp,
                            letterSpacing = 0.7.sp,
                            fontWeight = FontWeight.Bold,
                            color = tintedChipFg(accent)
                        )
                        Text(
                            text = insight.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = SleekTextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (insight.metric != null) {
                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 6.dp)) {
                            Text(
                                text = insight.metric,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = tintedChipFg(accent),
                                maxLines = 1
                            )
                            if (insight.metricLabel != null) {
                                Text(insight.metricLabel, fontSize = 10.sp, color = SleekTextSecondary, maxLines = 1)
                            }
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(AppIcons.Close, contentDescription = "Hide this insight for today", tint = SleekTextSecondary, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = insight.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = SleekTextSecondary,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(end = 8.dp)
                )

                insight.progress?.let { target ->
                    Spacer(modifier = Modifier.height(8.dp))
                    var started by remember(insight.id) { mutableStateOf(!animate) }
                    LaunchedEffect(insight.id) { started = true }
                    val p by animateFloatAsState(
                        targetValue = if (started) target.coerceIn(0f, 1f) else 0f,
                        animationSpec = tween(if (animate) 700 else 0),
                        label = "insight_progress"
                    )
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(SleekNeutralLight)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(p)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(accent)
                        )
                    }
                }

                if (insight.action != InsightAction.NONE && insight.actionLabel != null) {
                    TextButton(
                        onClick = onAction,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(insight.actionLabel, color = tintedChipFg(accent), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(AppIcons.ArrowForward, contentDescription = null, tint = tintedChipFg(accent), modifier = Modifier.size(14.dp))
                    }
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}
