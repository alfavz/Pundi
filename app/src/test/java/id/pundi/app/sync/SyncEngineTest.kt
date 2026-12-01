package id.pundi.app.sync

import id.pundi.app.model.Goal
import id.pundi.app.model.PlanFrequency
import id.pundi.app.model.PresetIcon
import id.pundi.app.model.PresetTint
import id.pundi.app.model.ReminderItem
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncEngineTest {
    private fun goal(
        id: String,
        name: String,
        updatedAt: Long = 1000L,
        deletedAt: Long? = null,
        imageHash: String? = null,
    ) = Goal(
        id = id,
        name = name,
        targetAmount = 1_000_000L,
        planAmount = 20_000L,
        planFrequency = PlanFrequency.DAILY,
        imagePath = null,
        imageHash = imageHash,
        presetIcon = PresetIcon.PIGGY,
        presetTint = PresetTint.SAGE,
        createdAt = 1000L,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
        completedAt = null,
        isArchivedCompleted = false,
    )

    private fun tx(
        id: String,
        goalId: String,
        amount: Long,
        updatedAt: Long = 1000L,
        deletedAt: Long? = null,
    ) = SavingTransaction(
        id = id,
        goalId = goalId,
        type = TransactionType.DEPOSIT,
        amount = amount,
        note = "",
        dateEpochDay = 20500L,
        createdAt = 1000L,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
    )

    @Test
    fun decideSyncAction_returnsNoOpWhenNotDirtyAndHashesMatch() {
        val snap = SyncSnapshot(
            goals = listOf(goal("g1", "Kamera")),
            transactions = listOf(tx("t1", "g1", 50_000L)),
            reminders = emptyList(),
        )
        val hash = SyncEngine.sha256Hex(SyncEngine.canonicalJson(snap))

        val decision = SyncEngine.decideSyncAction(
            localHash = hash,
            lastLocalHash = hash,
            lastRemoteHash = hash,
            remoteHash = hash,
            isDirty = false,
        )
        assertEquals(SyncDecision.NO_OP, decision)
    }

    @Test
    fun decideSyncAction_picksPullPushOrMergeAccurately() {
        assertEquals(
            SyncDecision.PUSH_ONLY,
            SyncEngine.decideSyncAction("h1", null, null, null, isDirty = false),
        )
        assertEquals(
            SyncDecision.PULL_ONLY,
            SyncEngine.decideSyncAction("h1", "h1", "r1", "r2", isDirty = false),
        )
        assertEquals(
            SyncDecision.PUSH_ONLY,
            SyncEngine.decideSyncAction("h2", "h1", "r1", "r1", isDirty = true),
        )
        assertEquals(
            SyncDecision.MERGE_AND_PUSH,
            SyncEngine.decideSyncAction("h2", "h1", "r1", "r2", isDirty = true),
        )
        assertEquals(
            SyncDecision.NO_OP,
            SyncEngine.decideSyncAction("android_hash", "android_hash", "win_hash", "win_hash", isDirty = false),
        )
    }

    @Test
    fun merge_combinesOfflineEditsAndPropagatesTombstones() {
        val local = SyncSnapshot(
            goals = listOf(
                goal("g1", "Kamera Lama", updatedAt = 1000L),
                goal("g2", "Laptop HP", updatedAt = 2000L),
                goal("g3", "Dihapus HP", updatedAt = 3000L, deletedAt = 3000L),
            ),
            transactions = listOf(
                tx("t1", "g1", 50_000L, updatedAt = 1500L),
                tx("t2", "g2", 100_000L, updatedAt = 2100L),
            ),
            reminders = listOf(
                ReminderItem("r1", "g1", "Nabung", "Ayo", 19, 0, emptySet(), true, 1, 1000L, 1000L, null),
            ),
        )
        val remote = SyncSnapshot(
            goals = listOf(
                goal("g1", "Kamera Baru PC", updatedAt = 2500L),
                goal("g3", "Masih Ada di PC", updatedAt = 1200L, deletedAt = null),
                goal("g4", "Liburan PC", updatedAt = 2200L),
            ),
            transactions = listOf(
                tx("t1", "g1", 50_000L, updatedAt = 1500L),
                tx("t3", "g4", 75_000L, updatedAt = 2300L),
            ),
            reminders = emptyList(),
        )

        val result = SyncEngine.merge(local, remote)
        assertTrue(result.changedLocal)

        val byId = result.snapshot.goals.associateBy { it.id }
        assertEquals("Kamera Baru PC", byId["g1"]?.name)
        assertEquals("Laptop HP", byId["g2"]?.name)
        assertNotNull(byId["g3"]?.deletedAt)
        assertEquals("Liburan PC", byId["g4"]?.name)
        assertEquals(setOf("t1", "t2", "t3"), result.snapshot.transactions.map { it.id }.toSet())
        assertFalse(result.snapshot.reminders.isEmpty())
    }

    @Test
    fun diffImages_transfersOnlyMissingHashesForActiveGoals() {
        val hashA = "a".repeat(64)
        val hashB = "b".repeat(64)
        val hashDeleted = "c".repeat(64)

        val goals = listOf(
            goal("g1", "A", imageHash = hashA),
            goal("g2", "B", imageHash = hashB),
            goal("g3", "C", deletedAt = 5000L, imageHash = hashDeleted),
        )

        val diff = SyncEngine.diffImages(
            goals = goals,
            localImageHashes = setOf(hashA, hashDeleted),
            remoteImageHashes = setOf(hashB),
        )
        assertEquals(setOf(hashA), diff.toUpload)
        assertEquals(setOf(hashB), diff.toDownload)
    }
}
