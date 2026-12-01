package id.pundi.app.sync

import id.pundi.app.data.BackupJsonCodec
import id.pundi.app.model.Goal
import id.pundi.app.model.ReminderItem
import id.pundi.app.model.SavingTransaction
import org.json.JSONObject
import java.security.MessageDigest

data class SyncSnapshot(
    val goals: List<Goal>,
    val transactions: List<SavingTransaction>,
    val reminders: List<ReminderItem>,
)

enum class SyncDecision {
    NO_OP,
    PULL_ONLY,
    PUSH_ONLY,
    MERGE_AND_PUSH,
}

data class MergeResult(
    val snapshot: SyncSnapshot,
    val changedLocal: Boolean,
)

data class ImageSyncDiff(
    val toUpload: Set<String>,
    val toDownload: Set<String>,
)

object SyncEngine {
    fun canonicalJson(snapshot: SyncSnapshot): String {
        val root = JSONObject()
        root.put("schemaVersion", BackupJsonCodec.CURRENT_SCHEMA_VERSION)
        BackupJsonCodec.fillSnapshotArrays(
            root = root,
            goals = snapshot.goals,
            transactions = snapshot.transactions,
            reminders = snapshot.reminders,
        )
        return root.toString()
    }

    fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun decideSyncAction(
        localHash: String,
        lastLocalHash: String?,
        lastRemoteHash: String?,
        remoteHash: String?,
        isDirty: Boolean,
    ): SyncDecision {
        if (remoteHash == null) {
            return SyncDecision.PUSH_ONLY
        }
        if (!isDirty && localHash == lastLocalHash && remoteHash == lastRemoteHash) {
            return SyncDecision.NO_OP
        }
        if (!isDirty && localHash == lastLocalHash && remoteHash != lastRemoteHash) {
            return SyncDecision.PULL_ONLY
        }
        if (isDirty && remoteHash == lastRemoteHash) {
            return SyncDecision.PUSH_ONLY
        }
        return if (localHash == remoteHash) {
            SyncDecision.NO_OP
        } else {
            SyncDecision.MERGE_AND_PUSH
        }
    }

    fun merge(local: SyncSnapshot, remote: SyncSnapshot): MergeResult {
        val mergedGoalsMap = LinkedHashMap<String, Goal>()
        for (g in local.goals) mergedGoalsMap[g.id] = g
        for (rg in remote.goals) {
            val lg = mergedGoalsMap[rg.id]
            if (lg == null) {
                mergedGoalsMap[rg.id] = rg
            } else {
                mergedGoalsMap[rg.id] = pickNewerGoal(lg, rg)
            }
        }
        val mergedGoals = mergedGoalsMap.values.sortedBy { it.id }
        val validGoalIds = mergedGoals.map { it.id }.toSet()

        val mergedTxMap = LinkedHashMap<String, SavingTransaction>()
        for (t in local.transactions) {
            if (t.goalId in validGoalIds) mergedTxMap[t.id] = t
        }
        for (rt in remote.transactions) {
            if (rt.goalId !in validGoalIds) continue
            val lt = mergedTxMap[rt.id]
            if (lt == null || isRemoteNewer(lt.updatedAt, lt.deletedAt, rt.updatedAt, rt.deletedAt)) {
                mergedTxMap[rt.id] = rt
            }
        }
        val mergedTxs = mergedTxMap.values.sortedBy { it.id }

        val mergedRemMap = LinkedHashMap<String, ReminderItem>()
        for (r in local.reminders) {
            if (r.goalId == null || r.goalId in validGoalIds) mergedRemMap[r.id] = r
        }
        for (rr in remote.reminders) {
            if (rr.goalId != null && rr.goalId !in validGoalIds) continue
            val lr = mergedRemMap[rr.id]
            if (lr == null || isRemoteNewer(lr.updatedAt, lr.deletedAt, rr.updatedAt, rr.deletedAt)) {
                mergedRemMap[rr.id] = rr
            }
        }
        val mergedReminders = mergedRemMap.values.sortedBy { it.id }

        val merged = SyncSnapshot(
            goals = mergedGoals,
            transactions = mergedTxs,
            reminders = mergedReminders,
        )
        val localCanon = canonicalJson(local)
        val mergedCanon = canonicalJson(merged)
        return MergeResult(
            snapshot = merged,
            changedLocal = localCanon != mergedCanon,
        )
    }

    fun diffImages(
        goals: List<Goal>,
        localImageHashes: Set<String>,
        remoteImageHashes: Set<String>,
    ): ImageSyncDiff {
        val activeHashes = goals
            .filter { it.deletedAt == null }
            .mapNotNull { it.imageHash }
            .filter { it.isNotBlank() }
            .toSet()

        val toUpload = activeHashes.filter { it in localImageHashes && it !in remoteImageHashes }.toSet()
        val toDownload = activeHashes.filter { it !in localImageHashes && it in remoteImageHashes }.toSet()
        return ImageSyncDiff(toUpload = toUpload, toDownload = toDownload)
    }

    private fun pickNewerGoal(local: Goal, remote: Goal): Goal {
        return if (isRemoteNewer(local.updatedAt, local.deletedAt, remote.updatedAt, remote.deletedAt)) {
            if (remote.imageHash == local.imageHash) {
                remote.copy(imagePath = local.imagePath)
            } else {
                remote
            }
        } else {
            local
        }
    }

    private fun isRemoteNewer(
        localUpdatedAt: Long,
        localDeletedAt: Long?,
        remoteUpdatedAt: Long,
        remoteDeletedAt: Long?,
    ): Boolean {
        if (remoteUpdatedAt != localUpdatedAt) {
            return remoteUpdatedAt > localUpdatedAt
        }
        // Deterministic tie-breaker: tombstone wins over active at exact same millisecond
        return remoteDeletedAt != null && localDeletedAt == null
    }
}
