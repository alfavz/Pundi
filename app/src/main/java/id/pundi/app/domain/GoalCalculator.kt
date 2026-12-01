package id.pundi.app.domain

import id.pundi.app.model.Goal
import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.PlanFrequency
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.SortDirection
import id.pundi.app.model.SortField
import id.pundi.app.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.ceil

object GoalCalculator {
    private val indonesianMonthsShort = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    private val indonesianMonthsLong = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    private val indonesianDaysLong = arrayOf(
        "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"
    )

    fun computeStats(
        goal: Goal,
        transactions: List<SavingTransaction>,
        activeReminderCount: Int,
        today: LocalDate = LocalDate.now(),
    ): GoalWithStats {
        var deposits = 0L
        var withdrawals = 0L
        for (tx in transactions) {
            if (tx.type == TransactionType.DEPOSIT) {
                deposits += tx.amount
            } else {
                withdrawals += tx.amount
            }
        }
        val collected = (deposits - withdrawals).coerceAtLeast(0L)
        val remaining = (goal.targetAmount - collected).coerceAtLeast(0L)
        val rawFraction = if (goal.targetAmount > 0L) {
            (collected.toDouble() / goal.targetAmount.toDouble()).toFloat().coerceIn(0f, 1f)
        } else {
            1f
        }
        val percent = if (goal.targetAmount > 0L) {
            ((collected * 100L) / goal.targetAmount).toInt().coerceIn(0, 100)
        } else {
            100
        }
        val estimatedDate = estimateTargetDate(
            remaining = remaining,
            planAmount = goal.planAmount,
            frequency = goal.planFrequency,
            today = today,
        )
        val estimatedLabel = if (goal.isArchivedCompleted || remaining == 0L) {
            "Target Tercapai"
        } else {
            estimateRemainingLabel(remaining, goal.planAmount, goal.planFrequency)
        }
        return GoalWithStats(
            goal = goal,
            collectedAmount = collected,
            remainingAmount = remaining,
            progressPercent = percent,
            progressFraction = rawFraction,
            estimatedLabel = estimatedLabel,
            estimatedCompletionEpochDay = estimatedDate?.toEpochDay(),
            transactionCount = transactions.size,
            activeReminderCount = activeReminderCount,
        )
    }

    fun estimatePeriodsRemaining(remaining: Long, planAmount: Long): Long? {
        if (remaining <= 0L) return 0L
        if (planAmount <= 0L) return null
        return ceil(remaining.toDouble() / planAmount.toDouble()).toLong()
    }

    fun estimateRemainingLabel(
        remaining: Long,
        planAmount: Long,
        frequency: PlanFrequency,
    ): String {
        if (remaining <= 0L) return "Target Tercapai"
        val periods = estimatePeriodsRemaining(remaining, planAmount)
            ?: return "Atur nominal pengisian"
        return "$periods ${frequency.unitLabel} Lagi"
    }

    fun estimateTargetDate(
        remaining: Long,
        planAmount: Long,
        frequency: PlanFrequency,
        today: LocalDate = LocalDate.now(),
    ): LocalDate? {
        if (remaining <= 0L) return today
        val periods = estimatePeriodsRemaining(remaining, planAmount) ?: return null
        val cappedPeriods = periods.coerceAtMost(36_500L)
        return when (frequency) {
            PlanFrequency.DAILY -> today.plusDays(cappedPeriods)
            PlanFrequency.WEEKLY -> today.plusWeeks(cappedPeriods)
            PlanFrequency.MONTHLY -> today.plusMonths(cappedPeriods)
        }
    }

    fun sortGoals(
        goals: List<GoalWithStats>,
        field: SortField,
        direction: SortDirection,
    ): List<GoalWithStats> {
        val comparator = Comparator<GoalWithStats> { a, b ->
            val primary = when (field) {
                SortField.NAME -> a.goal.name.lowercase(Locale("id", "ID"))
                    .compareTo(b.goal.name.lowercase(Locale("id", "ID")))
                SortField.TARGET -> a.goal.targetAmount.compareTo(b.goal.targetAmount)
                SortField.PLAN_AMOUNT -> a.goal.planAmount.compareTo(b.goal.planAmount)
                SortField.CREATED_AT -> a.goal.createdAt.compareTo(b.goal.createdAt)
                SortField.COLLECTED -> a.collectedAmount.compareTo(b.collectedAmount)
            }
            val ordered = if (direction == SortDirection.ASC) primary else -primary
            if (ordered != 0) ordered else a.goal.createdAt.compareTo(b.goal.createdAt)
        }
        return goals.sortedWith(comparator)
    }

    fun formatRupiah(amount: Long): String {
        val absText = formatThousands(kotlin.math.abs(amount))
        return if (amount < 0L) "-Rp$absText" else "Rp$absText"
    }

    private fun formatThousands(absValue: Long): String {
        val raw = absValue.toString()
        val len = raw.length
        if (len <= 3) return raw
        val sb = StringBuilder(len + (len - 1) / 3)
        var count = 0
        for (i in len - 1 downTo 0) {
            if (count == 3) {
                sb.append('.')
                count = 0
            }
            sb.append(raw[i])
            count++
        }
        return sb.reverse().toString()
    }

    fun formatIndonesianDate(epochDay: Long): String {
        val date = LocalDate.ofEpochDay(epochDay)
        val month = indonesianMonthsShort[date.monthValue - 1]
        return "${date.dayOfMonth} $month ${date.year}"
    }

    fun formatIndonesianDateLong(epochDay: Long): String {
        val date = LocalDate.ofEpochDay(epochDay)
        val dayName = indonesianDaysLong[date.dayOfWeek.value - 1]
        val month = indonesianMonthsLong[date.monthValue - 1]
        return "$dayName, ${date.dayOfMonth} $month ${date.year}"
    }

    fun formatIndonesianMonthYear(year: Int, monthValue: Int): String {
        val month = indonesianMonthsLong[(monthValue - 1).coerceIn(0, 11)]
        return "$month $year"
    }

    fun formatCreatedTimestamp(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return formatIndonesianDate(date.toEpochDay())
    }
}
