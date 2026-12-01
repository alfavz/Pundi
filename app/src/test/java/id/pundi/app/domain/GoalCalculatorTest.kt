package id.pundi.app.domain

import id.pundi.app.model.Goal
import id.pundi.app.model.PlanFrequency
import id.pundi.app.model.PresetIcon
import id.pundi.app.model.PresetTint
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.SortDirection
import id.pundi.app.model.SortField
import id.pundi.app.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class GoalCalculatorTest {
    private fun sampleGoal(
        id: String,
        name: String,
        target: Long,
        plan: Long,
        freq: PlanFrequency = PlanFrequency.DAILY,
        createdAt: Long = 1000L,
        completed: Boolean = false,
    ) = Goal(
        id = id,
        name = name,
        targetAmount = target,
        planAmount = plan,
        planFrequency = freq,
        imagePath = null,
        presetIcon = PresetIcon.PIGGY,
        presetTint = PresetTint.SAGE,
        createdAt = createdAt,
        completedAt = if (completed) createdAt + 100 else null,
        isArchivedCompleted = completed,
    )

    @Test
    fun computeStats_calculatesDepositMinusWithdrawAndEstimate() {
        val goal = sampleGoal(id = "g1", name = "Kamera", target = 2_000_000L, plan = 10_000L)
        val txs = listOf(
            SavingTransaction("t1", "g1", TransactionType.DEPOSIT, 250_000L, "awal", 20000L, 1L),
            SavingTransaction("t2", "g1", TransactionType.WITHDRAW, 50_000L, "darurat", 20001L, 2L),
        )

        val stats = GoalCalculator.computeStats(
            goal = goal,
            transactions = txs,
            activeReminderCount = 2,
            today = LocalDate.of(2026, 11, 29),
        )

        assertEquals(200_000L, stats.collectedAmount)
        assertEquals(1_800_000L, stats.remainingAmount)
        assertEquals(10, stats.progressPercent)
        assertEquals("180 Hari Lagi", stats.estimatedLabel)
        assertEquals(2, stats.activeReminderCount)
        assertEquals(LocalDate.of(2026, 11, 29).plusDays(180).toEpochDay(), stats.estimatedCompletionEpochDay)
    }

    @Test
    fun estimateTargetDate_handlesZeroPlanAndCompletedGoal() {
        assertNull(GoalCalculator.estimateTargetDate(500_000L, 0L, PlanFrequency.WEEKLY))
        assertEquals("Atur nominal pengisian", GoalCalculator.estimateRemainingLabel(500_000L, 0L, PlanFrequency.WEEKLY))
        assertEquals("Target Tercapai", GoalCalculator.estimateRemainingLabel(0L, 10_000L, PlanFrequency.DAILY))
    }

    @Test
    fun sortGoals_supportsAllFiveFieldsAscAndDesc() {
        val today = LocalDate.of(2026, 11, 29)
        val gAlpha = GoalCalculator.computeStats(
            sampleGoal("1", "Alpha", target = 500_000L, plan = 20_000L, createdAt = 300L),
            listOf(SavingTransaction("a", "1", TransactionType.DEPOSIT, 300_000L, "", 1L, 1L)),
            0,
            today,
        )
        val gBeta = GoalCalculator.computeStats(
            sampleGoal("2", "beta", target = 2_000_000L, plan = 5_000L, createdAt = 100L),
            listOf(SavingTransaction("b", "2", TransactionType.DEPOSIT, 100_000L, "", 1L, 1L)),
            0,
            today,
        )
        val gGamma = GoalCalculator.computeStats(
            sampleGoal("3", "Gamma", target = 1_000_000L, plan = 50_000L, createdAt = 200L),
            listOf(SavingTransaction("c", "3", TransactionType.DEPOSIT, 800_000L, "", 1L, 1L)),
            0,
            today,
        )
        val list = listOf(gBeta, gGamma, gAlpha)

        assertEquals(
            listOf("1", "2", "3"),
            GoalCalculator.sortGoals(list, SortField.NAME, SortDirection.ASC).map { it.goal.id },
        )
        assertEquals(
            listOf("2", "3", "1"),
            GoalCalculator.sortGoals(list, SortField.TARGET, SortDirection.DESC).map { it.goal.id },
        )
        assertEquals(
            listOf("2", "1", "3"),
            GoalCalculator.sortGoals(list, SortField.PLAN_AMOUNT, SortDirection.ASC).map { it.goal.id },
        )
        assertEquals(
            listOf("1", "3", "2"),
            GoalCalculator.sortGoals(list, SortField.CREATED_AT, SortDirection.DESC).map { it.goal.id },
        )
        assertEquals(
            listOf("3", "1", "2"),
            GoalCalculator.sortGoals(list, SortField.COLLECTED, SortDirection.DESC).map { it.goal.id },
        )
    }

    @Test
    fun formatRupiah_formatsIndonesianThousandsCorrectly() {
        assertEquals("Rp0", GoalCalculator.formatRupiah(0L))
        assertEquals("Rp2.000.000", GoalCalculator.formatRupiah(2_000_000L))
        assertEquals("-Rp15.500", GoalCalculator.formatRupiah(-15_500L))
    }
}
