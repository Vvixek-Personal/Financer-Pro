package com.example

import com.example.data.Expense
import com.example.ui.insights.InsightEngine
import com.example.ui.insights.InsightInput
import com.example.ui.insights.InsightKind
import com.example.ui.insights.InsightSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class InsightEngineTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    /** 2026-11-20 12:00 UTC: day 20 of a 30-day month. */
    private val now = at(2026, Calendar.NOVEMBER, 20)

    private fun at(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month, day, hour, 0, 0)
        }.timeInMillis

    private fun spend(amount: Double, category: String, date: Long, note: String? = null, kind: String = "REGULAR") =
        Expense(amount = amount, amountMinor = Math.round(amount * 100), category = category, date = date, note = note, kind = kind)

    private fun income(amount: Double, date: Long) =
        Expense(amount = amount, amountMinor = Math.round(amount * 100), category = "Salary", date = date, type = "INCOME")

    private fun run(expenses: List<Expense>, budget: Double = 0.0) = InsightEngine.generate(
        InsightInput(
            expenses = expenses,
            currencyCode = "INR",
            monthlyBudget = budget,
            now = now,
            timeZone = utc,
            formatAmount = { "₹" + Math.round(it) }
        )
    )

    @Test
    fun fewTransactionsGiveOnlyGettingStarted() {
        val result = run(listOf(spend(100.0, "Food", now)))
        assertEquals(1, result.size)
        assertEquals(InsightKind.GETTING_STARTED, result.first().kind)
    }

    @Test
    fun exceededBudgetIsTheTopAlert() {
        val txs = (1..6).map { spend(2000.0, "Shopping", at(2026, Calendar.NOVEMBER, it + 10)) }
        val result = run(txs, budget = 5000.0)
        val first = result.first()
        assertEquals(InsightKind.BUDGET_PACE, first.kind)
        assertEquals(InsightSeverity.ALERT, first.severity)
    }

    @Test
    fun transfersAndSavingsDoNotCountAsSpending() {
        val txs = (1..6).map { spend(5000.0, "Transfer", at(2026, Calendar.NOVEMBER, it + 10), kind = "TRANSFER_OUT") } +
            (15..19).map { spend(100.0, "Food", at(2026, Calendar.NOVEMBER, it)) }
        val result = run(txs, budget = 5000.0)
        val pace = result.first { it.kind == InsightKind.BUDGET_PACE }
        assertEquals(InsightSeverity.POSITIVE, pace.severity)
    }

    @Test
    fun resultsAreOrderedBySeverity() {
        val txs = (1..8).map { spend(1500.0, "Shopping", at(2026, Calendar.NOVEMBER, it + 10)) } +
            listOf(income(4000.0, at(2026, Calendar.NOVEMBER, 1)))
        val result = run(txs, budget = 5000.0)
        val ordinals = result.map { it.severity.ordinal }
        assertEquals(ordinals.sorted(), ordinals)
    }

    @Test
    fun categorySpikeAgainstOwnBaselineIsFlagged() {
        val lastMonth = (1..10).map { spend(300.0, "Food", at(2026, Calendar.OCTOBER, it * 2)) } // 3000 in October
        val thisMonth = (1..10).map { spend(500.0, "Food", at(2026, Calendar.NOVEMBER, it + 5)) } // 5000 by the 20th
        val result = run(lastMonth + thisMonth)
        val spike = result.firstOrNull { it.kind == InsightKind.CATEGORY_SPIKE }
        assertNotNull(spike)
        assertTrue(spike!!.title.contains("Food"))
    }

    @Test
    fun repeatingPaymentsAreDetectedWithCleanNames() {
        val subs = listOf(
            at(2026, Calendar.AUGUST, 25),
            at(2026, Calendar.SEPTEMBER, 24),
            at(2026, Calendar.OCTOBER, 24),
            at(2026, Calendar.NOVEMBER, 18)
        ).map { spend(649.0, "Entertainment", it, note = "Netflix [UPI]") }
        val other = listOf(spend(120.0, "Food", at(2026, Calendar.NOVEMBER, 19)), spend(80.0, "Transport", at(2026, Calendar.NOVEMBER, 17)))
        val result = run(subs + other)
        val recurring = result.firstOrNull { it.kind == InsightKind.RECURRING_PAYMENTS }
        assertNotNull(recurring)
        assertTrue(recurring!!.message.contains("Netflix"))
        assertFalse(recurring.message.contains("[UPI]"))
    }

    @Test
    fun irregularPaymentsAreNotCalledRecurring() {
        val txs = listOf(
            at(2026, Calendar.SEPTEMBER, 1),
            at(2026, Calendar.SEPTEMBER, 15),
            at(2026, Calendar.OCTOBER, 30),
            at(2026, Calendar.NOVEMBER, 2),
            at(2026, Calendar.NOVEMBER, 19)
        ).map { spend(300.0, "Food", it, note = "Cafe") }
        val result = run(txs)
        assertTrue(result.none { it.kind == InsightKind.RECURRING_PAYMENTS })
    }

    @Test
    fun loggingGapIsReported() {
        val txs = (1..6).map { spend(100.0, "Food", at(2026, Calendar.NOVEMBER, it)) }
        val gap = run(txs).firstOrNull { it.kind == InsightKind.LOGGING_GAP }
        assertNotNull(gap)
        assertTrue(gap!!.title.contains("14"))
    }

    @Test
    fun insightIdsAreUnique() {
        val txs = (1..30).map { spend(100.0 + it, if (it % 2 == 0) "Food" else "Transport", at(2026, Calendar.NOVEMBER, (it % 19) + 1)) } +
            listOf(income(50_000.0, at(2026, Calendar.NOVEMBER, 1)))
        val result = run(txs, budget = 10_000.0)
        assertEquals(result.size, result.map { it.id }.distinct().size)
    }
}
