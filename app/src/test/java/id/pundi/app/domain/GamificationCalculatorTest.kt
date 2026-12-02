package id.pundi.app.domain

import id.pundi.app.model.Goal
import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.PlanFrequency
import id.pundi.app.model.PresetIcon
import id.pundi.app.model.PresetTint
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GamificationCalculatorTest {
    private fun goalStats(
        id: String,
        percent: Int,
        completed: Boolean = false,
    ) = GoalWithStats(
        goal = Goal(
            id = id,
            name = "Goal $id",
            targetAmount = 1_000_000L,
            planAmount = 50_000L,
            planFrequency = PlanFrequency.DAILY,
            imagePath = null,
            presetIcon = PresetIcon.PIGGY,
            presetTint = PresetTint.SAGE,
            createdAt = 1000L,
            completedAt = if (completed) 2000L else null,
            isArchivedCompleted = completed,
        ),
        collectedAmount = percent * 10_000L,
        remainingAmount = (100 - percent) * 10_000L,
        progressPercent = percent,
        progressFraction = percent / 100f,
        estimatedLabel = "Estimasi",
        estimatedCompletionEpochDay = null,
        transactionCount = 1,
        activeReminderCount = 0,
    )

    private fun deposit(id: String, day: Long) = SavingTransaction(
        id = id,
        goalId = "g1",
        type = TransactionType.DEPOSIT,
        amount = 50_000L,
        note = "",
        dateEpochDay = day,
        createdAt = 1000L,
    )

    @Test
    fun compute_countsYesterdayGraceStreakAndUnlocksBadges() {
        val today = 20_500L
        val txs = listOf(
            deposit("d1", today - 1),
            deposit("d2", today - 2),
            deposit("d3", today - 3),
            deposit("d_old", today - 6), // gap breaks streak before d3
        )
        val goals = listOf(
            goalStats("g1", percent = 60, completed = false),
            goalStats("g2", percent = 100, completed = true),
        )

        val summary = GamificationCalculator.compute(goals, txs, today)
        assertEquals(3, summary.streakDays)
        assertEquals(4, summary.depositCount)
        assertEquals(245, summary.xp) // 4*25 + 1*100 + 3*15
        assertEquals(2, summary.level)
        assertEquals("Penabung Rutin", summary.levelTitle)

        val unlockedIds = summary.badges.filter { it.unlocked }.map { it.id }.toSet()
        assertEquals(setOf("first", "streak3", "half", "done"), unlockedIds)
        assertFalse(summary.badges.first { it.id == "collector" }.unlocked)
    }

    @Test
    fun compute_returnsZeroStreakWhenNoRecentDeposits() {
        val today = 20_500L
        val summary = GamificationCalculator.compute(
            goals = emptyList(),
            transactions = listOf(deposit("d1", today - 2)),
            todayEpochDay = today,
        )
        assertEquals(0, summary.streakDays)
        assertEquals(1, summary.level)
        assertTrue(summary.badges.first { it.id == "first" }.unlocked)
    }
}
