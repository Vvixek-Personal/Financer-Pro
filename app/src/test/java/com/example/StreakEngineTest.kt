package com.example

import com.example.data.StreakDayStatus
import com.example.data.StreakEngine
import com.example.data.StreakTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class StreakEngineTest {

    private val today = 20_000L

    private fun days(vararg ranges: LongRange): Set<Long> = ranges.flatMap { it.toList() }.toSet()

    @Test
    fun emptyHistoryHasNoStreakAndTodayPending() {
        val s = StreakEngine.compute(emptySet(), today, freezesEnabled = true)
        assertEquals(0, s.current)
        assertEquals(0, s.best)
        assertFalse(s.todayComplete)
        assertFalse(s.atRisk)
        assertEquals(7, s.recentDays.size)
        assertEquals(StreakDayStatus.PENDING_TODAY, s.recentDays.last().status)
    }

    @Test
    fun consecutiveDaysIncludingTodayCount() {
        val s = StreakEngine.compute(days((today - 4)..today), today, freezesEnabled = false)
        assertEquals(5, s.current)
        assertEquals(5, s.best)
        assertTrue(s.todayComplete)
        assertEquals(5, s.totalActiveDays)
    }

    @Test
    fun todayNotYetDoneKeepsStreakButMarksAtRisk() {
        val s = StreakEngine.compute(days((today - 4)..(today - 1)), today, freezesEnabled = false)
        assertEquals(4, s.current)
        assertTrue(s.atRisk)
        assertEquals(StreakDayStatus.PENDING_TODAY, s.recentDays.last().status)
    }

    @Test
    fun missedDayWithoutFreezeResetsButBestIsKept() {
        val s = StreakEngine.compute(days((today - 10)..(today - 6), (today - 2)..today), today, freezesEnabled = false)
        assertEquals(3, s.current)
        assertEquals(5, s.best)
    }

    @Test
    fun earnedFreezeCoversOneMissedDay() {
        // Seven days in a row earns a freeze; the miss at today-2 spends it.
        val active = days((today - 9)..(today - 3), (today - 1)..today)
        val withFreeze = StreakEngine.compute(active, today, freezesEnabled = true)
        assertEquals(9, withFreeze.current)
        assertEquals(1, withFreeze.freezesUsed)
        assertEquals(0, withFreeze.freezesAvailable)
        assertTrue(withFreeze.recentDays.any { it.status == StreakDayStatus.FROZEN })

        val withoutFreeze = StreakEngine.compute(active, today, freezesEnabled = false)
        assertEquals(2, withoutFreeze.current)
        assertEquals(7, withoutFreeze.best)
    }

    @Test
    fun freezesAreCappedAtMaximum() {
        val s = StreakEngine.compute(days((today - 40)..today), today, freezesEnabled = true)
        assertEquals(StreakEngine.MAX_FREEZES, s.freezesAvailable)
    }

    @Test
    fun futureDaysAreIgnored() {
        val s = StreakEngine.compute(days((today - 1)..(today + 5)), today, freezesEnabled = false)
        assertEquals(2, s.current)
        assertEquals(2, s.totalActiveDays)
    }

    @Test
    fun milestoneAndTierAreReported() {
        val s = StreakEngine.compute(days((today - 6)..today), today, freezesEnabled = false)
        assertEquals(7, s.current)
        assertTrue(s.isMilestoneDay)
        assertEquals(7, s.previousMilestone)
        assertEquals(14, s.nextMilestone)
        assertEquals(StreakTier.SILVER, s.tier)
        assertEquals(7, s.daysToNextMilestone)
        assertEquals(1f, s.milestoneProgress, 0.0001f)
    }

    @Test
    fun progressBetweenMilestones() {
        val s = StreakEngine.compute(days((today - 9)..today), today, freezesEnabled = false)
        assertEquals(10, s.current)
        assertEquals(3f / 7f, s.milestoneProgress, 0.0001f)
    }

    @Test
    fun milestonesBeyondTheListKeepGrowing() {
        assertEquals(2000, StreakEngine.nextMilestone(1000))
        assertEquals(StreakTier.LEGEND, StreakEngine.tierFor(400))
        assertEquals(StreakTier.SPARK, StreakEngine.tierFor(0))
    }

    @Test
    fun legacySeedRebuildsTrailingDays() {
        assertEquals(setOf(98L, 99L, 100L), StreakEngine.legacySeed(100L, 3))
        assertTrue(StreakEngine.legacySeed(100L, 0).isEmpty())
        assertEquals(1000, StreakEngine.legacySeed(5000L, 99_999).size)
    }

    @Test
    fun epochDayUsesLocalCalendarDay() {
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        val utc = TimeZone.getTimeZone("UTC")
        // 2026-01-01 20:00 UTC is already 2026-01-02 01:30 in India.
        val cal = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.JANUARY, 1, 20, 0, 0)
        }
        val millis = cal.timeInMillis
        assertEquals(StreakEngine.epochDay(millis, utc) + 1, StreakEngine.epochDay(millis, ist))
    }
}
