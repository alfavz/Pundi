package id.pundi.app.data

import id.pundi.app.model.Goal
import id.pundi.app.model.PlanFrequency
import id.pundi.app.model.PresetIcon
import id.pundi.app.model.PresetTint
import id.pundi.app.model.ReminderItem
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.TransactionType
import org.json.JSONArray
import org.json.JSONObject

data class PundiBackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val goals: List<Goal>,
    val transactions: List<SavingTransaction>,
    val reminders: List<ReminderItem>,
)

object BackupJsonCodec {
    const val CURRENT_SCHEMA_VERSION = 2

    fun encode(
        goals: List<Goal>,
        transactions: List<SavingTransaction>,
        reminders: List<ReminderItem>,
        exportedAt: Long = System.currentTimeMillis(),
        includeDeleted: Boolean = false,
    ): String {
        val visibleGoals = if (includeDeleted) goals else goals.filter { it.deletedAt == null }
        val visibleGoalIds = visibleGoals.map { it.id }.toSet()
        val visibleTxs = if (includeDeleted) {
            transactions.filter { it.goalId in visibleGoalIds }
        } else {
            transactions.filter { it.deletedAt == null && it.goalId in visibleGoalIds }
        }
        val visibleReminders = if (includeDeleted) {
            reminders.filter { it.goalId == null || it.goalId in visibleGoalIds }
        } else {
            reminders.filter { it.deletedAt == null && (it.goalId == null || it.goalId in visibleGoalIds) }
        }

        val root = JSONObject()
        root.put("app", "Pundi")
        root.put("schemaVersion", CURRENT_SCHEMA_VERSION)
        root.put("exportedAt", exportedAt)
        fillSnapshotArrays(root, visibleGoals, visibleTxs, visibleReminders)
        return root.toString(2)
    }

    fun fillSnapshotArrays(
        root: JSONObject,
        goals: List<Goal>,
        transactions: List<SavingTransaction>,
        reminders: List<ReminderItem>,
    ) {
        val goalsArr = JSONArray()
        for (goal in goals.sortedBy { it.id }) {
            val obj = JSONObject()
            obj.put("id", goal.id)
            obj.put("name", goal.name)
            obj.put("targetAmount", goal.targetAmount)
            obj.put("planAmount", goal.planAmount)
            obj.put("planFrequency", goal.planFrequency.name)
            obj.put("imageHash", goal.imageHash ?: JSONObject.NULL)
            obj.put("presetIcon", goal.presetIcon.name)
            obj.put("presetTint", goal.presetTint.name)
            obj.put("createdAt", goal.createdAt)
            obj.put("updatedAt", goal.updatedAt)
            obj.put("deletedAt", goal.deletedAt ?: JSONObject.NULL)
            obj.put("completedAt", goal.completedAt ?: JSONObject.NULL)
            obj.put("isArchivedCompleted", goal.isArchivedCompleted)
            goalsArr.put(obj)
        }
        root.put("goals", goalsArr)

        val txArr = JSONArray()
        for (tx in transactions.sortedBy { it.id }) {
            val obj = JSONObject()
            obj.put("id", tx.id)
            obj.put("goalId", tx.goalId)
            obj.put("type", tx.type.name)
            obj.put("amount", tx.amount)
            obj.put("note", tx.note)
            obj.put("dateEpochDay", tx.dateEpochDay)
            obj.put("createdAt", tx.createdAt)
            obj.put("updatedAt", tx.updatedAt)
            obj.put("deletedAt", tx.deletedAt ?: JSONObject.NULL)
            txArr.put(obj)
        }
        root.put("transactions", txArr)

        val remArr = JSONArray()
        for (rem in reminders.sortedBy { it.id }) {
            val obj = JSONObject()
            obj.put("id", rem.id)
            obj.put("goalId", rem.goalId ?: JSONObject.NULL)
            obj.put("title", rem.title)
            obj.put("message", rem.message)
            obj.put("hour", rem.hour)
            obj.put("minute", rem.minute)
            val daysArr = JSONArray()
            rem.repeatDays.sorted().forEach { daysArr.put(it) }
            obj.put("repeatDays", daysArr)
            obj.put("isEnabled", rem.isEnabled)
            obj.put("requestCode", rem.requestCode)
            obj.put("createdAt", rem.createdAt)
            obj.put("updatedAt", rem.updatedAt)
            obj.put("deletedAt", rem.deletedAt ?: JSONObject.NULL)
            remArr.put(obj)
        }
        root.put("reminders", remArr)
    }

    fun decode(jsonText: String): Result<PundiBackupPayload> = runCatching {
        val root = JSONObject(jsonText)
        val schemaVersion = root.optInt("schemaVersion", -1)
        require(schemaVersion == 1 || schemaVersion == CURRENT_SCHEMA_VERSION) {
            "Versi backup tidak dikenali (schemaVersion=$schemaVersion)."
        }
        val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())

        val goalsArr = root.getJSONArray("goals")
        val goals = buildList {
            for (i in 0 until goalsArr.length()) {
                val obj = goalsArr.getJSONObject(i)
                val id = obj.getString("id")
                val name = obj.getString("name").trim()
                require(id.isNotBlank() && name.isNotBlank()) { "Data celengan tidak valid." }
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                val updatedAt = obj.optLong("updatedAt", createdAt)
                val deletedAt = if (obj.isNull("deletedAt")) null else obj.getLong("deletedAt")
                val completedAt = if (obj.isNull("completedAt")) null else obj.getLong("completedAt")
                val imageHash = if (obj.isNull("imageHash")) null else obj.optString("imageHash").takeIf { it.isNotBlank() }
                add(
                    Goal(
                        id = id,
                        name = name,
                        targetAmount = obj.getLong("targetAmount").coerceAtLeast(1L),
                        planAmount = obj.optLong("planAmount", 0L).coerceAtLeast(0L),
                        planFrequency = PlanFrequency.fromName(obj.optString("planFrequency")),
                        imagePath = null,
                        imageHash = imageHash,
                        presetIcon = PresetIcon.fromName(obj.optString("presetIcon")),
                        presetTint = PresetTint.fromName(obj.optString("presetTint")),
                        createdAt = createdAt,
                        updatedAt = updatedAt,
                        deletedAt = deletedAt,
                        completedAt = completedAt,
                        isArchivedCompleted = obj.optBoolean("isArchivedCompleted", false),
                    )
                )
            }
        }
        val goalIds = goals.map { it.id }.toSet()

        val txArr = root.getJSONArray("transactions")
        val transactions = buildList {
            for (i in 0 until txArr.length()) {
                val obj = txArr.getJSONObject(i)
                val goalId = obj.getString("goalId")
                require(goalId in goalIds) { "Transaksi merujuk celengan yang tidak ada ($goalId)." }
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                val updatedAt = obj.optLong("updatedAt", createdAt)
                val deletedAt = if (obj.isNull("deletedAt")) null else obj.getLong("deletedAt")
                add(
                    SavingTransaction(
                        id = obj.getString("id"),
                        goalId = goalId,
                        type = TransactionType.fromName(obj.optString("type")),
                        amount = obj.getLong("amount").coerceAtLeast(1L),
                        note = obj.optString("note", ""),
                        dateEpochDay = obj.getLong("dateEpochDay"),
                        createdAt = createdAt,
                        updatedAt = updatedAt,
                        deletedAt = deletedAt,
                    )
                )
            }
        }

        val remArr = root.optJSONArray("reminders") ?: JSONArray()
        val reminders = buildList {
            for (i in 0 until remArr.length()) {
                val obj = remArr.getJSONObject(i)
                val rawGoalId = if (obj.isNull("goalId")) null else obj.optString("goalId")
                val validGoalId = if (rawGoalId != null && rawGoalId in goalIds) rawGoalId else null
                val daysArr = obj.optJSONArray("repeatDays") ?: JSONArray()
                val days = buildSet {
                    for (d in 0 until daysArr.length()) {
                        val day = daysArr.optInt(d, -1)
                        if (day in 1..7) add(day)
                    }
                }
                val id = obj.getString("id")
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                val updatedAt = obj.optLong("updatedAt", createdAt)
                val deletedAt = if (obj.isNull("deletedAt")) null else obj.getLong("deletedAt")
                add(
                    ReminderItem(
                        id = id,
                        goalId = validGoalId,
                        title = obj.optString("title", "Waktunya Nabung"),
                        message = obj.optString("message", "Sisihkan tabunganmu hari ini di Pundi."),
                        hour = obj.optInt("hour", 8).coerceIn(0, 23),
                        minute = obj.optInt("minute", 0).coerceIn(0, 59),
                        repeatDays = days,
                        isEnabled = obj.optBoolean("isEnabled", true),
                        requestCode = obj.optInt("requestCode", (id.hashCode() and 0x7FFFFFFF).coerceAtLeast(1)),
                        createdAt = createdAt,
                        updatedAt = updatedAt,
                        deletedAt = deletedAt,
                    )
                )
            }
        }

        PundiBackupPayload(
            schemaVersion = schemaVersion,
            exportedAt = exportedAt,
            goals = goals,
            transactions = transactions,
            reminders = reminders,
        )
    }
}
