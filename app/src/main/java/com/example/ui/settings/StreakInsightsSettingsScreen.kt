package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.StreakEngine
import com.example.ui.insights.InsightSensitivity
import com.example.ui.insights.insightIcon
import com.example.ui.insights.severityAccent
import com.example.ui.insights.severityLabel
import com.example.ui.theme.*

/**
 * Settings > Streak & Insights.
 *
 * Controls what counts towards the daily streak, how it is celebrated and protected, and how the
 * on-device money insights behave. Also shows the full list of current insights.
 */
@Composable
fun StreakInsightsSettingsScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val snapshot by viewModel.streakSnapshot.collectAsStateWithLifecycle()
    val streakRule by viewModel.streakRule.collectAsStateWithLifecycle()
    val celebration by viewModel.streakCelebration.collectAsStateWithLifecycle()
    val freezesEnabled by viewModel.streakFreezesEnabled.collectAsStateWithLifecycle()
    val showOnDashboard by viewModel.showDashboardStreak.collectAsStateWithLifecycle()
    val insightsOnDashboard by viewModel.insightsOnDashboard.collectAsStateWithLifecycle()
    val sensitivity by viewModel.insightSensitivity.collectAsStateWithLifecycle()
    val insights by viewModel.moneyInsights.collectAsStateWithLifecycle()

    // Transient UI state only: whether the preview dialog is open.
    var previewCelebration by remember { mutableStateOf(false) }
    if (previewCelebration) {
        DailyStreakCelebrationDialog(
            snapshot = snapshot,
            streakRule = streakRule,
            onDismiss = { previewCelebration = false }
        )
    }

    val compact = LocalCompactLayout.current

    Scaffold(
        topBar = {
            SettingsHeaderTitle(title = "Streak & Insights", onBack = onBack, subtitle = "Daily habit and smart money tips")
        },
        containerColor = SleekBg
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp)
        ) {
            StreakSummaryCard(snapshot = snapshot, onClick = { previewCelebration = true })

            // ---------------------------------------------------------------- Streak
            SettingsSectionCard(
                sectionIcon = AppIcons.LocalFireDepartment,
                sectionIconBg = Color(0xFFFFEDD5),
                sectionIconTint = Color(0xFFEA580C),
                title = "Daily streak",
                subtitle = "Best: ${snapshot.best} days · ${snapshot.totalActiveDays} active days in total"
            ) {
                SettingsGroupLabel("What counts as a day")
                SettingsRadioRow(
                    title = "Opening the app",
                    subtitle = "Any visit keeps the flame alive. Logging a transaction also counts.",
                    selected = streakRule != "LOG_TRANSACTION",
                    onSelect = { viewModel.updateStreakRule("OPEN_APP") }
                )
                SettingsRadioRow(
                    title = "Logging a transaction",
                    subtitle = "Only days with at least one recorded transaction count.",
                    selected = streakRule == "LOG_TRANSACTION",
                    onSelect = { viewModel.updateStreakRule("LOG_TRANSACTION") }
                )

                HorizontalDivider(color = SleekBorder.copy(alpha = 0.6f), modifier = Modifier.padding(top = 8.dp))

                SettingsGroupLabel("Celebration")
                SettingsRadioRow(
                    title = "Every day",
                    subtitle = "Show the flame animation the first time each day counts.",
                    selected = celebration != "MILESTONES" && celebration != "OFF",
                    onSelect = { viewModel.updateStreakCelebration("EVERY_DAY") }
                )
                SettingsRadioRow(
                    title = "Milestones only",
                    subtitle = "Only on day 1 and at ${StreakEngine.MILESTONES.take(5).joinToString(", ")}… days.",
                    selected = celebration == "MILESTONES",
                    onSelect = { viewModel.updateStreakCelebration("MILESTONES") }
                )
                SettingsRadioRow(
                    title = "Off",
                    subtitle = "Never open it automatically. Tap the flame to see it any time.",
                    selected = celebration == "OFF",
                    onSelect = { viewModel.updateStreakCelebration("OFF") }
                )

                HorizontalDivider(color = SleekBorder.copy(alpha = 0.6f), modifier = Modifier.padding(top = 8.dp))

                SettingsSwitchRow(
                    icon = AppIcons.AcUnit,
                    iconBg = Color(0xFFE0F2FE),
                    iconTint = Color(0xFF0284C7),
                    title = "Streak freezes",
                    subtitle = "Earn a freeze every ${StreakEngine.FREEZE_EVERY_DAYS} days in a row (up to ${StreakEngine.MAX_FREEZES}). " +
                        "A freeze covers one missed day automatically.",
                    checked = freezesEnabled,
                    onCheckedChange = { viewModel.toggleStreakFreezes(it) }
                )
                HorizontalDivider(color = SleekBorder.copy(alpha = 0.6f))
                SettingsSwitchRow(
                    icon = AppIcons.Dashboard,
                    iconBg = Color(0xFFFFF7ED),
                    iconTint = Color(0xFFF97316),
                    title = "Show flame on Home",
                    subtitle = "The live flame badge next to your profile picture.",
                    checked = showOnDashboard,
                    onCheckedChange = { viewModel.toggleShowDashboardStreak(it) }
                )
                HorizontalDivider(color = SleekBorder.copy(alpha = 0.6f))
                SettingsItemRow(
                    icon = AppIcons.PlayArrow,
                    iconBg = Color(0xFFFEF3C7),
                    iconTint = Color(0xFFD97706),
                    title = "Preview celebration",
                    subtitle = "See today's streak animation again.",
                    valueText = "",
                    onClick = { previewCelebration = true }
                )
            }

            // ---------------------------------------------------------------- Insights
            SettingsSectionCard(
                sectionIcon = AppIcons.AutoAwesome,
                sectionIconBg = Color(0xFFEDE9FE),
                sectionIconTint = Color(0xFF7C3AED),
                title = "Money insights",
                subtitle = "Worked out on your phone from your own transactions"
            ) {
                SettingsSwitchRow(
                    icon = AppIcons.Lightbulb,
                    iconBg = Color(0xFFF5F3FF),
                    iconTint = Color(0xFF7C3AED),
                    title = "Show insights on Home",
                    subtitle = "A swipeable card with the most useful observations first.",
                    checked = insightsOnDashboard,
                    onCheckedChange = { viewModel.toggleInsightsOnDashboard(it) }
                )
                HorizontalDivider(color = SleekBorder.copy(alpha = 0.6f))

                SettingsGroupLabel("How closely to watch spending")
                InsightSensitivity.values().forEach { level ->
                    SettingsRadioRow(
                        title = level.label,
                        subtitle = level.description,
                        selected = sensitivity == level,
                        onSelect = { viewModel.updateInsightSensitivity(level) }
                    )
                }

                HorizontalDivider(color = SleekBorder.copy(alpha = 0.6f), modifier = Modifier.padding(top = 8.dp))
                SettingsItemRow(
                    icon = AppIcons.Visibility,
                    iconBg = Color(0xFFF1F5F9),
                    iconTint = Color(0xFF475569),
                    title = "Show hidden insights",
                    subtitle = "Bring back insights you dismissed today.",
                    valueText = "",
                    onClick = { viewModel.restoreDismissedInsights() }
                )
            }

            // ---------------------------------------------------------------- Live list
            Text(
                text = if (insights.isEmpty()) "Nothing to report right now" else "What the app noticed (${insights.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SleekTextPrimary,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
            if (insights.isEmpty()) {
                Text(
                    text = "Insights appear once there is enough activity to compare — usually after a week or two of transactions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SleekTextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            insights.forEach { insight ->
                val accent = severityAccent(insight.severity)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SleekSurface,
                    border = BorderStroke(1.dp, SleekBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tintedChipBg(accent)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(insightIcon(insight.kind), contentDescription = null, tint = tintedChipFg(accent), modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = severityLabel(insight.severity).uppercase(),
                                fontSize = 9.5.sp,
                                letterSpacing = 0.7.sp,
                                fontWeight = FontWeight.Bold,
                                color = tintedChipFg(accent)
                            )
                            Text(insight.title, fontWeight = FontWeight.Bold, color = SleekTextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(insight.message, style = MaterialTheme.typography.bodySmall, color = SleekTextSecondary)
                        }
                        if (insight.metric != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(insight.metric, fontWeight = FontWeight.ExtraBold, color = tintedChipFg(accent), fontSize = 14.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
