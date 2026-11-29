package com.example.ui.insights

import com.example.data.Budget
import com.example.data.Expense
import com.example.data.Money
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

enum class InsightSeverity { ALERT, WARNING, POSITIVE, INFO }

/** Where tapping an insight should take the user. */
enum class InsightAction { NONE, ADD_TRANSACTION, OPEN_BUDGETS, OPEN_GOALS, OPEN_ANALYTICS, OPEN_BILLS, OPEN_CATEGORIES }

enum class InsightKind {
    GETTING_STARTED,
    BUDGET_PACE,
    CATEGORY_BUDGET,
    CATEGORY_SPIKE,
    SPENDING_TREND,
    LARGE_TRANSACTION,
    RECURRING_PAYMENTS,
    SAVINGS_RATE,
    WEEKEND_PATTERN,
    NO_SPEND_DAYS,
    TOP_CATEGORY,
    LOGGING_GAP
}

/** How eager the engine is to flag unusual spending. Persisted as [name]. */
enum class InsightSensitivity(val label: String, val description: String, val spikeRatio: Double, val largeTxMultiplier: Double) {
    LOW("Calm", "Only flags big changes", 1.6, 4.0),
    NORMAL("Balanced", "Flags clear changes", 1.35, 3.0),
    HIGH("Watchful", "Flags small changes too", 1.2, 2.2);

    companion object {
        fun fromString(value: String?): InsightSensitivity =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NORMAL
    }
}

data class MoneyInsight(
    val id: String,
    val kind: InsightKind,
    val severity: InsightSeverity,
    val title: String,
    val message: String,
    val metric: String? = null,
    val metricLabel: String? = null,
    val action: InsightAction = InsightAction.NONE,
    val actionLabel: String? = null,
    /** Ranking within the same severity — higher is shown first. */
    val score: Int = 0,
    /** Optional 0..1 value the UI can render as a progress bar. */
    val progress: Float? = null
)

data class InsightInput(
    val expenses: List<Expense>,
    val currencyCode: String,
    val monthlyBudget: Double,
    val categoryBudgets: List<Budget> = emptyList(),
    val now: Long = System.currentTimeMillis(),
    val sensitivity: InsightSensitivity = InsightSensitivity.NORMAL,
    val timeZone: TimeZone = TimeZone.getDefault(),
    val formatAmount: (Double) -> String = { String.format(Locale.getDefault(), "%,.0f", it) }
)

/**
 * On-device rule engine that turns raw transactions into short, actionable observations.
 *
 * Every rule works only from the user's own records, never invents numbers, and stays silent
 * when there is not enough history to say something meaningful.
 */
object InsightEngine {

    private const val DAY_MS = 86_400_000L
    private val excludedSpendKinds = setOf("TRANSFER_OUT", "TRANSFER_IN", "SAVINGS_LOCK", "SAVINGS_RELEASE")
    private val excludedSpendCategories = setOf("Locked Savings", "Transfer")
    private val excludedIncomeCategories = setOf("Goal Withdrawal", "Transfer")

    private data class Tx(val date: Long, val day: Long, val amount: Double, val category: String, val note: String)

    fun generate(input: InsightInput): List<MoneyInsight> {
        val cur = input.currencyCode
        val fmt = input.formatAmount
        val tz = input.timeZone

        fun amountOf(e: Expense): Double {
            val minor = if (e.amountMinor != 0L) e.amountMinor else Money.fromDouble(e.amount, e.currencyCode)
            return Money.toDouble(Money.convertWithFallback(minor, e.currencyCode, cur), cur)
        }
        fun dayOf(ts: Long): Long = Math.floorDiv(ts + tz.getOffset(ts), DAY_MS)

        val spend = input.expenses
            .filter { it.type != "INCOME" && it.kind !in excludedSpendKinds && it.category !in excludedSpendCategories && it.date <= input.now }
            .map { Tx(it.date, dayOf(it.date), amountOf(it), it.category, it.note.orEmpty()) }
            .filter { it.amount > 0.0 }
        val income = input.expenses
            .filter { it.type == "INCOME" && it.kind != "TRANSFER_IN" && it.category !in excludedIncomeCategories && it.date <= input.now }
            .map { Tx(it.date, dayOf(it.date), amountOf(it), it.category, it.note.orEmpty()) }

        if (spend.size + income.size < 5) {
            return listOf(
                MoneyInsight(
                    id = "getting_started",
                    kind = InsightKind.GETTING_STARTED,
                    severity = InsightSeverity.INFO,
                    title = "Your insights are warming up",
                    message = "Log a few more transactions and patterns, budget pace and unusual spending will start appearing here.",
                    action = InsightAction.ADD_TRANSACTION,
                    actionLabel = "Add transaction",
                    progress = ((spend.size + income.size) / 5f).coerceIn(0f, 1f)
                )
            )
        }

        // ---- Calendar frame -------------------------------------------------------------------
        val cal = Calendar.getInstance(tz).apply { timeInMillis = input.now }
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val daysLeft = (daysInMonth - dayOfMonth + 1).coerceAtLeast(1)
        val monthStart = (cal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val prevMonthStarts = (1..3).map { back ->
            (cal.clone() as Calendar).apply {
                timeInMillis = monthStart
                add(Calendar.MONTH, -back)
            }.timeInMillis
        }
        val today = dayOf(input.now)
        val monthFraction = dayOfMonth.toDouble() / daysInMonth

        val monthSpend = spend.filter { it.date >= monthStart }
        val monthSpendTotal = monthSpend.sumOf { it.amount }
        val monthIncomeTotal = income.filter { it.date >= monthStart }.sumOf { it.amount }

        // Previous full months: index 0 = last month.
        val prevMonths = prevMonthStarts.mapIndexed { i, start ->
            val end = if (i == 0) monthStart else prevMonthStarts[i - 1]
            spend.filter { it.date >= start && it.date < end }
        }
        val prevWithData = prevMonths.filter { it.isNotEmpty() }

        val out = mutableListOf<MoneyInsight>()

        // ---- 1. Overall budget pace -----------------------------------------------------------
        if (input.monthlyBudget > 0.0) {
            val budget = input.monthlyBudget
            val projected = if (dayOfMonth >= 3) monthSpendTotal / dayOfMonth * daysInMonth else monthSpendTotal
            val remaining = budget - monthSpendTotal
            val dailyAllowance = (remaining / daysLeft).coerceAtLeast(0.0)
            val used = (monthSpendTotal / budget).toFloat()
            out += when {
                remaining < 0 -> MoneyInsight(
                    id = "budget_pace", kind = InsightKind.BUDGET_PACE, severity = InsightSeverity.ALERT,
                    title = "Monthly budget exceeded",
                    message = "You are ${fmt(-remaining)} over your ${fmt(budget)} budget with $daysLeft day${plural(daysLeft)} still to go.",
                    metric = "${(used * 100).roundToInt()}%", metricLabel = "of budget used",
                    action = InsightAction.OPEN_BUDGETS, actionLabel = "Review budget",
                    score = 100, progress = used.coerceIn(0f, 1f)
                )
                projected > budget * 1.05 -> MoneyInsight(
                    id = "budget_pace", kind = InsightKind.BUDGET_PACE, severity = InsightSeverity.WARNING,
                    title = "On pace to overspend",
                    message = "At this pace you'll spend about ${fmt(projected)} this month, ${fmt(projected - budget)} over budget. Keeping daily spending under ${fmt(dailyAllowance)} gets you back on track.",
                    metric = fmt(dailyAllowance), metricLabel = "safe per day",
                    action = InsightAction.OPEN_BUDGETS, actionLabel = "Adjust budget",
                    score = 90, progress = used.coerceIn(0f, 1f)
                )
                else -> MoneyInsight(
                    id = "budget_pace", kind = InsightKind.BUDGET_PACE, severity = InsightSeverity.POSITIVE,
                    title = "Spending is on track",
                    message = "You've used ${(used * 100).roundToInt()}% of your budget with ${(monthFraction * 100).roundToInt()}% of the month gone. You can spend ${fmt(dailyAllowance)} a day and still finish under budget.",
                    metric = fmt(dailyAllowance), metricLabel = "safe per day",
                    action = InsightAction.OPEN_BUDGETS, actionLabel = "View budget",
                    score = 60, progress = used.coerceIn(0f, 1f)
                )
            }
        }

        // ---- 2. Category budgets --------------------------------------------------------------
        val latestBudgets = input.categoryBudgets
            .groupBy { it.category.lowercase(Locale.ROOT) }
            .mapNotNull { (_, list) -> list.maxByOrNull { it.id } }
        latestBudgets.mapNotNull { b ->
            val limit = if (b.amountLimitMinor != 0L) {
                Money.toDouble(Money.convertWithFallback(b.amountLimitMinor, b.currencyCode, cur), cur)
            } else b.amountLimit
            if (limit <= 0.0) return@mapNotNull null
            val spent = monthSpend.filter { it.category.equals(b.category, ignoreCase = true) }.sumOf { it.amount }
            val ratio = spent / limit
            when {
                ratio >= 1.0 -> MoneyInsight(
                    id = "cat_budget_${b.category.lowercase(Locale.ROOT)}", kind = InsightKind.CATEGORY_BUDGET,
                    severity = InsightSeverity.ALERT,
                    title = "${b.category} budget used up",
                    message = "You've spent ${fmt(spent)} on ${b.category} against a ${fmt(limit)} limit.",
                    metric = "${(ratio * 100).roundToInt()}%", metricLabel = "of limit",
                    action = InsightAction.OPEN_BUDGETS, actionLabel = "Open budgets",
                    score = 80 + (ratio * 10).roundToInt().coerceAtMost(15), progress = 1f
                )
                ratio >= 0.8 -> MoneyInsight(
                    id = "cat_budget_${b.category.lowercase(Locale.ROOT)}", kind = InsightKind.CATEGORY_BUDGET,
                    severity = InsightSeverity.WARNING,
                    title = "${b.category} budget nearly used",
                    message = "${fmt(limit - spent)} left for ${b.category} this month.",
                    metric = "${(ratio * 100).roundToInt()}%", metricLabel = "of limit",
                    action = InsightAction.OPEN_BUDGETS, actionLabel = "Open budgets",
                    score = 70 + (ratio * 10).roundToInt(), progress = ratio.toFloat()
                )
                else -> null
            }
        }.sortedByDescending { it.score }.take(2).let { out += it }

        // ---- 3. Category running hot vs. the user's own baseline ------------------------------
        if (prevWithData.isNotEmpty() && dayOfMonth >= 5) {
            val baselineTotalMonthly = prevWithData.sumOf { m -> m.sumOf { it.amount } } / prevWithData.size
            val floor = (baselineTotalMonthly * 0.04).coerceAtLeast(1.0)
            monthSpend.groupBy { it.category }.mapNotNull { (category, txs) ->
                val current = txs.sumOf { it.amount }
                val avgMonthly = prevWithData.sumOf { m -> m.filter { it.category == category }.sumOf { it.amount } } / prevWithData.size
                if (avgMonthly <= 0.0) return@mapNotNull null
                val expectedSoFar = avgMonthly * monthFraction
                val ratio = current / expectedSoFar
                if (ratio >= input.sensitivity.spikeRatio && current - expectedSoFar >= floor) {
                    val pct = ((ratio - 1) * 100).roundToInt()
                    MoneyInsight(
                        id = "spike_${category.lowercase(Locale.ROOT)}", kind = InsightKind.CATEGORY_SPIKE,
                        severity = InsightSeverity.WARNING,
                        title = "$category is running hot",
                        message = "You've spent ${fmt(current)} on $category so far — $pct% above your usual pace for this point in the month.",
                        metric = "+$pct%", metricLabel = "vs usual",
                        action = InsightAction.OPEN_ANALYTICS, actionLabel = "See breakdown",
                        score = 50 + pct.coerceAtMost(40)
                    )
                } else null
            }.sortedByDescending { it.score }.take(2).let { out += it }

            // ---- 4. Overall trend (positive when spending is clearly lower) -------------------
            val expectedTotal = baselineTotalMonthly * monthFraction
            if (expectedTotal > 0.0) {
                val change = (monthSpendTotal - expectedTotal) / expectedTotal
                if (change <= -0.15) {
                    val pct = (-change * 100).roundToInt()
                    out += MoneyInsight(
                        id = "trend_down", kind = InsightKind.SPENDING_TREND, severity = InsightSeverity.POSITIVE,
                        title = "Spending is down $pct%",
                        message = "You've spent ${fmt(monthSpendTotal)} so far, compared with about ${fmt(expectedTotal)} at this point in a typical month.",
                        metric = "-$pct%", metricLabel = "vs usual",
                        action = InsightAction.OPEN_ANALYTICS, actionLabel = "Open analytics",
                        score = 40 + pct.coerceAtMost(40)
                    )
                } else if (change >= 0.25 && input.monthlyBudget <= 0.0) {
                    val pct = (change * 100).roundToInt()
                    out += MoneyInsight(
                        id = "trend_up", kind = InsightKind.SPENDING_TREND, severity = InsightSeverity.WARNING,
                        title = "Spending is up $pct%",
                        message = "You've spent ${fmt(monthSpendTotal)} so far versus about ${fmt(expectedTotal)} normally. Setting a monthly budget lets the app warn you earlier.",
                        metric = "+$pct%", metricLabel = "vs usual",
                        action = InsightAction.OPEN_BUDGETS, actionLabel = "Set a budget",
                        score = 45 + pct.coerceAtMost(40)
                    )
                }
            }
        }

        // ---- 5. Unusually large recent payment -----------------------------------------------
        val last90 = spend.filter { it.day > today - 90 }
        if (last90.size >= 10) {
            val sorted = last90.map { it.amount }.sorted()
            val median = sorted[sorted.size / 2]
            val big = spend.filter { it.day > today - 7 && it.amount >= median * input.sensitivity.largeTxMultiplier && median > 0 }
                .maxByOrNull { it.amount }
            if (big != null) {
                val times = (big.amount / median).roundToInt()
                val label = big.note.takeIf { it.isNotBlank() && !it.equals(big.category, true) }?.let { cleanNote(it) }
                out += MoneyInsight(
                    id = "large_${big.date}", kind = InsightKind.LARGE_TRANSACTION, severity = InsightSeverity.INFO,
                    title = "Unusually large payment",
                    message = "${fmt(big.amount)} on ${big.category}${if (label.isNullOrBlank()) "" else " ($label)"} is about ${times}× your typical transaction of ${fmt(median)}.",
                    metric = "${times}×", metricLabel = "typical",
                    action = InsightAction.OPEN_ANALYTICS, actionLabel = "Review",
                    score = 30 + times.coerceAtMost(20)
                )
            }
        }

        // ---- 6. Recurring payments that could be tracked as bills -----------------------------
        val recurring = detectRecurring(spend.filter { it.day > today - 120 })
        if (recurring.isNotEmpty()) {
            val monthlyCost = recurring.sumOf { it.second }
            val names = recurring.take(3).joinToString(", ") { it.first }
            out += MoneyInsight(
                id = "recurring", kind = InsightKind.RECURRING_PAYMENTS, severity = InsightSeverity.INFO,
                title = "${recurring.size} repeating payment${plural(recurring.size)} spotted",
                message = "$names ${if (recurring.size == 1) "repeats" else "repeat"} on a regular schedule, costing about ${fmt(monthlyCost)} a month. Add them as bills to get reminders before they're due.",
                metric = fmt(monthlyCost), metricLabel = "per month",
                action = InsightAction.OPEN_BILLS, actionLabel = "Manage bills",
                score = 35
            )
        }

        // ---- 7. Savings rate -----------------------------------------------------------------
        if (monthIncomeTotal > 0.0) {
            val rate = (monthIncomeTotal - monthSpendTotal) / monthIncomeTotal
            val pct = (rate * 100).roundToInt()
            out += when {
                rate < 0 -> MoneyInsight(
                    id = "savings_rate", kind = InsightKind.SAVINGS_RATE, severity = InsightSeverity.ALERT,
                    title = "Spending more than you earned",
                    message = "This month you've spent ${fmt(monthSpendTotal - monthIncomeTotal)} more than your recorded income of ${fmt(monthIncomeTotal)}.",
                    metric = "$pct%", metricLabel = "savings rate",
                    action = InsightAction.OPEN_ANALYTICS, actionLabel = "Find savings",
                    score = 85
                )
                rate < 0.10 -> MoneyInsight(
                    id = "savings_rate", kind = InsightKind.SAVINGS_RATE, severity = InsightSeverity.WARNING,
                    title = "Thin savings margin",
                    message = "You're keeping $pct% of this month's income. Many people aim for at least 20% — even 5% more makes a difference over a year.",
                    metric = "$pct%", metricLabel = "savings rate",
                    action = InsightAction.OPEN_GOALS, actionLabel = "Set a goal",
                    score = 55, progress = (rate / 0.2).toFloat().coerceIn(0f, 1f)
                )
                rate >= 0.20 -> MoneyInsight(
                    id = "savings_rate", kind = InsightKind.SAVINGS_RATE, severity = InsightSeverity.POSITIVE,
                    title = "Saving $pct% of your income",
                    message = "You've kept ${fmt(monthIncomeTotal - monthSpendTotal)} of ${fmt(monthIncomeTotal)} this month. Moving part of it into a goal makes it harder to spend.",
                    metric = "$pct%", metricLabel = "savings rate",
                    action = InsightAction.OPEN_GOALS, actionLabel = "Fund a goal",
                    score = 55, progress = 1f
                )
                else -> MoneyInsight(
                    id = "savings_rate", kind = InsightKind.SAVINGS_RATE, severity = InsightSeverity.INFO,
                    title = "Saving $pct% of your income",
                    message = "You're keeping ${fmt(monthIncomeTotal - monthSpendTotal)} this month. Reaching 20% would mean saving ${fmt(monthIncomeTotal * 0.2)}.",
                    metric = "$pct%", metricLabel = "savings rate",
                    action = InsightAction.OPEN_GOALS, actionLabel = "Set a goal",
                    score = 30, progress = (rate / 0.2).toFloat().coerceIn(0f, 1f)
                )
            }
        }

        // ---- 8. Weekend vs weekday -------------------------------------------------------------
        val last60 = spend.filter { it.day > today - 60 }
        if (last60.size >= 20) {
            val weekendDays = ((today - 59)..today).count { isWeekend(it) }.coerceAtLeast(1)
            val weekdayDays = (60 - weekendDays).coerceAtLeast(1)
            val weekendAvg = last60.filter { isWeekend(it.day) }.sumOf { it.amount } / weekendDays
            val weekdayAvg = last60.filter { !isWeekend(it.day) }.sumOf { it.amount } / weekdayDays
            if (weekdayAvg > 0 && weekendAvg / weekdayAvg >= 1.5) {
                val x = String.format(Locale.US, "%.1f", weekendAvg / weekdayAvg)
                out += MoneyInsight(
                    id = "weekend", kind = InsightKind.WEEKEND_PATTERN, severity = InsightSeverity.INFO,
                    title = "Weekends cost you more",
                    message = "Over the last 60 days you spent about ${fmt(weekendAvg)} per weekend day versus ${fmt(weekdayAvg)} on weekdays.",
                    metric = "${x}×", metricLabel = "weekend vs weekday",
                    action = InsightAction.OPEN_ANALYTICS, actionLabel = "See patterns",
                    score = 25
                )
            }
        }

        // ---- 9. No-spend days ------------------------------------------------------------------
        if (dayOfMonth >= 4) {
            val firstDay = dayOf(monthStart)
            val spendDays = monthSpend.map { it.day }.toHashSet()
            val elapsed = (firstDay until today) // exclude today, it isn't over yet
            val noSpend = elapsed.count { it !in spendDays }
            if (noSpend >= 3) {
                out += MoneyInsight(
                    id = "no_spend", kind = InsightKind.NO_SPEND_DAYS, severity = InsightSeverity.POSITIVE,
                    title = "$noSpend no-spend days this month",
                    message = "Days without spending add up quickly. Try to beat this before the month ends.",
                    metric = "$noSpend", metricLabel = "days",
                    score = 20 + noSpend
                )
            }
        }

        // ---- 10. Biggest category ----------------------------------------------------------------
        if (monthSpendTotal > 0.0) {
            val top = monthSpend.groupBy { it.category }.mapValues { e -> e.value.sumOf { it.amount } }.maxByOrNull { it.value }
            if (top != null) {
                val share = top.value / monthSpendTotal
                out += MoneyInsight(
                    id = "top_category", kind = InsightKind.TOP_CATEGORY, severity = InsightSeverity.INFO,
                    title = "${top.key} leads your spending",
                    message = "${fmt(top.value)} so far this month — ${(share * 100).roundToInt()}% of everything you've spent.",
                    metric = "${(share * 100).roundToInt()}%", metricLabel = "of spending",
                    action = InsightAction.OPEN_ANALYTICS, actionLabel = "Open analytics",
                    score = 15, progress = share.toFloat()
                )
            }
        }

        // ---- 11. Logging gap -------------------------------------------------------------------
        val lastLogged = (spend + income).maxOfOrNull { it.day }
        if (lastLogged != null && today - lastLogged >= 3) {
            val gap = (today - lastLogged).toInt()
            out += MoneyInsight(
                id = "logging_gap", kind = InsightKind.LOGGING_GAP, severity = InsightSeverity.INFO,
                title = "Nothing logged for $gap days",
                message = "Catching up now keeps your budget, streak and insights accurate.",
                action = InsightAction.ADD_TRANSACTION, actionLabel = "Add transaction",
                score = 40
            )
        }

        return out.sortedWith(compareBy<MoneyInsight> { it.severity.ordinal }.thenByDescending { it.score })
    }

    /**
     * Returns (display name, approximate monthly cost) for payment groups that repeat on a weekly
     * or monthly rhythm with a stable amount.
     */
    private fun detectRecurring(txs: List<Tx>): List<Pair<String, Double>> {
        return txs
            .filter { it.note.isNotBlank() }
            .groupBy { normaliseKey(it.note) }
            .filterKeys { it.length >= 3 }
            .mapNotNull { (_, group) ->
                if (group.size < 3) return@mapNotNull null
                val ordered = group.sortedBy { it.day }
                val gaps = ordered.zipWithNext { a, b -> (b.day - a.day).toInt() }
                val monthly = gaps.all { it in 25..35 }
                val weekly = gaps.all { it in 6..8 }
                if (!monthly && !weekly) return@mapNotNull null
                val amounts = ordered.map { it.amount }.sorted()
                val median = amounts[amounts.size / 2]
                if (median <= 0 || amounts.any { abs(it - median) / median > 0.15 }) return@mapNotNull null
                val perMonth = if (weekly) median * 52.0 / 12.0 else median
                cleanNote(ordered.last().note) to perMonth
            }
            .sortedByDescending { it.second }
    }

    private fun normaliseKey(note: String): String =
        cleanNote(note).lowercase(Locale.ROOT).replace(Regex("[^a-z ]"), "").replace(Regex("\\s+"), " ").trim()

    /** Strips the payment-mode tag ("[UPI]") the add sheet appends to notes. */
    private fun cleanNote(note: String): String =
        note.replace(Regex("\\[[^\\]]*\\]"), "").trim().take(28)

    private fun isWeekend(epochDay: Long): Boolean {
        // 1970-01-01 was a Thursday; 0 = Thursday … 2 = Saturday, 3 = Sunday.
        val dow = Math.floorMod(epochDay, 7L)
        return dow == 2L || dow == 3L
    }

    private fun plural(n: Int) = if (n == 1) "" else "s"
}
