package com.example.data

import java.util.TimeZone

/** How a single calendar day contributed to the streak. */
enum class StreakDayStatus {
    /** The user was active on this day. */
    ACTIVE,

    /** The user missed this day but a streak freeze protected the streak. */
    FROZEN,

    /** The user missed this day and the streak broke (or there was no streak to protect). */
    MISSED,

    /** Today, not yet completed — the streak is still alive until midnight. */
    PENDING_TODAY,

    /** Before the user's first ever active day. */
    BEFORE_START
}

data class StreakDay(val epochDay: Long, val status: StreakDayStatus)

/** Visual / reward tier for a streak length. */
enum class StreakTier(val label: String, val minDays: Int) {
    SPARK("Spark", 0),
    BRONZE("Bronze", 3),
    SILVER("Silver", 7),
    GOLD("Gold", 14),
    PLATINUM("Platinum", 30),
    DIAMOND("Diamond", 100),
    LEGEND("Legend", 365)
}

/**
 * Everything the UI needs to know about the user's streak, computed in one pass from the raw list
 * of active days. Nothing here is stored — it is always re-derived, so it can never drift out of
 * sync with the records it is based on.
 */
data class StreakSnapshot(
    val current: Int = 0,
    val best: Int = 0,
    val todayComplete: Boolean = false,
    val freezesAvailable: Int = 0,
    val freezesUsed: Int = 0,
    val totalActiveDays: Int = 0,
    val recentDays: List<StreakDay> = emptyList(),
    val nextMilestone: Int = StreakEngine.MILESTONES.first(),
    val previousMilestone: Int = 0,
    val tier: StreakTier = StreakTier.SPARK
) {
    /** Streak is alive but today has not been completed yet. */
    val atRisk: Boolean get() = current > 0 && !todayComplete

    /** True when [current] lands exactly on a milestone. */
    val isMilestoneDay: Boolean get() = current in StreakEngine.MILESTONES

    /** 0..1 progress from the previous milestone to the next one (1 on a milestone day). */
    val milestoneProgress: Float
        get() {
            // On the day a milestone is reached the ring is shown full, not reset to zero.
            if (isMilestoneDay) return 1f
            val span = (nextMilestone - previousMilestone).coerceAtLeast(1)
            return ((current - previousMilestone).toFloat() / span).coerceIn(0f, 1f)
        }

    val daysToNextMilestone: Int get() = (nextMilestone - current).coerceAtLeast(0)
}

/**
 * Pure streak calculator.
 *
 * Rules:
 *  - A day counts when it is in the active-day set.
 *  - Today never breaks a streak: until midnight it is [StreakDayStatus.PENDING_TODAY].
 *  - With freezes enabled, every [FREEZE_EVERY_DAYS] consecutive active days earns one freeze
 *    (up to [MAX_FREEZES] banked). A missed day while a streak is running spends a freeze instead
 *    of resetting the streak. Frozen days keep the streak alive but do not add to its length.
 */
object StreakEngine {
    val MILESTONES = listOf(3, 7, 14, 30, 50, 100, 200, 365, 500, 1000)
    const val MAX_FREEZES = 2
    const val FREEZE_EVERY_DAYS = 7
    private const val DAY_MS = 86_400_000L

    /** Local calendar day number for a timestamp (days since 1970-01-01 in [timeZone]). */
    fun epochDay(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long =
        Math.floorDiv(millis + timeZone.getOffset(millis), DAY_MS)

    fun nextMilestone(current: Int): Int =
        MILESTONES.firstOrNull { it > current } ?: ((current / 1000) + 1) * 1000

    fun previousMilestone(current: Int): Int =
        MILESTONES.lastOrNull { it <= current } ?: 0

    fun tierFor(days: Int): StreakTier =
        StreakTier.values().last { days >= it.minDays }

    fun compute(
        activeDays: Set<Long>,
        today: Long,
        freezesEnabled: Boolean,
        recentWindow: Int = 7
    ): StreakSnapshot {
        val valid = activeDays.filter { it <= today }.toHashSet()
        val window = recentWindow.coerceAtLeast(1)

        if (valid.isEmpty()) {
            val recent = ((today - window + 1)..today).map { day ->
                StreakDay(day, if (day == today) StreakDayStatus.PENDING_TODAY else StreakDayStatus.BEFORE_START)
            }
            return StreakSnapshot(recentDays = recent)
        }

        val start = valid.min()
        val windowStart = today - window + 1
        val recentStatus = HashMap<Long, StreakDayStatus>(window * 2)

        var streak = 0
        var best = 0
        var freezes = 0
        var freezesUsed = 0

        var day = start
        while (day <= today) {
            val status = when {
                day in valid -> {
                    streak++
                    if (streak > best) best = streak
                    if (freezesEnabled && streak % FREEZE_EVERY_DAYS == 0 && freezes < MAX_FREEZES) freezes++
                    StreakDayStatus.ACTIVE
                }
                day == today -> StreakDayStatus.PENDING_TODAY
                freezesEnabled && streak > 0 && freezes > 0 -> {
                    freezes--
                    freezesUsed++
                    StreakDayStatus.FROZEN
                }
                else -> {
                    streak = 0
                    StreakDayStatus.MISSED
                }
            }
            if (day >= windowStart) recentStatus[day] = status
            day++
        }

        val recent = (windowStart..today).map { d ->
            StreakDay(d, recentStatus[d] ?: if (d < start) StreakDayStatus.BEFORE_START else StreakDayStatus.MISSED)
        }

        return StreakSnapshot(
            current = streak,
            best = best,
            todayComplete = today in valid,
            freezesAvailable = freezes,
            freezesUsed = freezesUsed,
            totalActiveDays = valid.size,
            recentDays = recent,
            nextMilestone = nextMilestone(streak),
            previousMilestone = previousMilestone(streak),
            tier = tierFor(streak)
        )
    }

    /**
     * Rebuilds a day set for installs that only stored a running counter (`current_streak`) and the
     * date it was last bumped. Lets an existing streak survive the switch to day-based tracking.
     */
    fun legacySeed(lastDay: Long, count: Int, maxDays: Int = 1000): Set<Long> {
        if (count <= 0) return emptySet()
        val n = count.coerceAtMost(maxDays)
        return ((lastDay - n + 1)..lastDay).toSet()
    }
}
