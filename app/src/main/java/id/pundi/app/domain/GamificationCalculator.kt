package id.pundi.app.domain

import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.TransactionType

data class GamificationBadge(
    val id: String,
    val title: String,
    val unlocked: Boolean,
)

data class GamificationSummary(
    val streakDays: Int,
    val xp: Int,
    val level: Int,
    val levelTitle: String,
    val nextLevelXp: Int,
    val levelProgress: Float,
    val depositCount: Int,
    val badges: List<GamificationBadge>,
)

object GamificationCalculator {
    fun compute(
        goals: List<GoalWithStats>,
        transactions: List<SavingTransaction>,
        todayEpochDay: Long,
    ): GamificationSummary {
        val activeDeposits = transactions.filter {
            it.type == TransactionType.DEPOSIT && it.deletedAt == null
        }
        val depositDaySet = activeDeposits.mapTo(HashSet()) { it.dateEpochDay }

        var streakDays = 0
        var cursor = when {
            todayEpochDay in depositDaySet -> todayEpochDay
            (todayEpochDay - 1L) in depositDaySet -> todayEpochDay - 1L
            else -> null
        }
        while (cursor != null && cursor in depositDaySet) {
            streakDays++
            cursor--
        }

        val completedCount = goals.count { it.goal.isArchivedCompleted }
        val depositCount = activeDeposits.size
        val xp = depositCount * 25 + completedCount * 100 + streakDays * 15

        val (level, levelTitle, levelMin, nextLevelXp) = when {
            xp >= 1000 -> Quad(5, "Master Pundi", 1000, 1500)
            xp >= 600 -> Quad(4, "Ahli Celengan", 600, 1000)
            xp >= 300 -> Quad(3, "Penabung Disiplin", 300, 600)
            xp >= 100 -> Quad(2, "Penabung Rutin", 100, 300)
            else -> Quad(1, "Penabung Pemula", 0, 100)
        }

        val span = (nextLevelXp - levelMin).coerceAtLeast(1)
        val levelProgress = ((xp - levelMin).toFloat() / span.toFloat()).coerceIn(0f, 1f)

        val badges = listOf(
            GamificationBadge("first", "Setoran Pertama", depositCount >= 1),
            GamificationBadge("streak3", "3 Hari Beruntun", streakDays >= 3),
            GamificationBadge("half", "Separuh Jalan", goals.any { it.progressPercent >= 50 }),
            GamificationBadge("done", "Target Tercapai", completedCount >= 1),
            GamificationBadge("collector", "Kolektor Aktif", goals.size >= 3 || depositCount >= 5),
        )

        return GamificationSummary(
            streakDays = streakDays,
            xp = xp,
            level = level,
            levelTitle = levelTitle,
            nextLevelXp = nextLevelXp,
            levelProgress = levelProgress,
            depositCount = depositCount,
            badges = badges,
        )
    }

    private data class Quad(
        val level: Int,
        val title: String,
        val min: Int,
        val next: Int,
    )
}
