package id.pundi.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import id.pundi.app.domain.GoalCalculator
import id.pundi.app.model.AppSettings
import id.pundi.app.model.Goal
import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.PlanFrequency
import id.pundi.app.model.PresetIcon
import id.pundi.app.model.PresetTint
import id.pundi.app.model.ReminderItem
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.SortDirection
import id.pundi.app.model.SortField
import id.pundi.app.model.ThemeMode
import id.pundi.app.model.TransactionType
import id.pundi.app.reminder.ReminderScheduler
import id.pundi.app.sync.GoogleDriveSyncClient
import id.pundi.app.sync.SyncDecision
import id.pundi.app.sync.SyncEngine
import id.pundi.app.sync.SyncSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

data class DriveSyncOutcome(
    val decision: SyncDecision,
    val uploadedCount: Int,
    val downloadedCount: Int,
)

class PundiRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dbHelper = PundiDatabaseHelper(appContext)
    private val settingsStore = SettingsStore(appContext)
    val imageStorage = ImageStorage(appContext)
    private val reminderScheduler = ReminderScheduler(appContext)
    private val driveClient = GoogleDriveSyncClient()
    private val syncMutex = Mutex()

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _goalsWithStats = MutableStateFlow<List<GoalWithStats>>(emptyList())
    val goalsWithStats: StateFlow<List<GoalWithStats>> = _goalsWithStats.asStateFlow()

    private val _transactions = MutableStateFlow<List<SavingTransaction>>(emptyList())
    val transactions: StateFlow<List<SavingTransaction>> = _transactions.asStateFlow()

    private val _reminders = MutableStateFlow<List<ReminderItem>>(emptyList())
    val reminders: StateFlow<List<ReminderItem>> = _reminders.asStateFlow()

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        ioScope.launch {
            reloadAllSync()
        }
    }

    suspend fun reload() = withContext(Dispatchers.IO) {
        reloadAllSync()
    }

    private fun reloadAllSync() {
        val db = dbHelper.readableDatabase
        val goals = queryActiveGoals(db)
        val txs = queryActiveTransactions(db)
        val rems = queryActiveReminders(db)

        val txByGoal = txs.groupBy { it.goalId }
        val activeReminderCountByGoal = rems
            .filter { it.isEnabled && it.goalId != null }
            .groupingBy { it.goalId!! }
            .eachCount()

        val computed = goals.map { goal ->
            GoalCalculator.computeStats(
                goal = goal,
                transactions = txByGoal[goal.id].orEmpty(),
                activeReminderCount = activeReminderCountByGoal[goal.id] ?: 0,
            )
        }

        _goalsWithStats.value = computed
        _transactions.value = txs
        _reminders.value = rems
    }

    suspend fun saveGoalImageFromUri(uri: Uri): SavedImage? = withContext(Dispatchers.IO) {
        imageStorage.saveFromUri(uri)
    }

    suspend fun upsertGoal(goal: Goal): Result<Goal> = withContext(Dispatchers.IO) {
        runCatching {
            val db = dbHelper.writableDatabase
            val netCollected = computeNetCollected(db, goal.id)
            val now = System.currentTimeMillis()
            val shouldComplete = netCollected >= goal.targetAmount
            val resolvedImageHash = if (goal.imagePath != null) goal.imageHash else null
            val finalGoal = goal.copy(
                imageHash = resolvedImageHash,
                updatedAt = now,
                deletedAt = null,
                isArchivedCompleted = shouldComplete,
                completedAt = if (shouldComplete) (goal.completedAt ?: now) else null,
            )

            db.insertWithOnConflict("goals", null, goalToContentValues(finalGoal), SQLiteDatabase.CONFLICT_REPLACE)
            pruneUnusedImagesFromDb(db)
            markDirty()
            reloadAllSync()
            finalGoal
        }
    }

    suspend fun setGoalCompletedManual(goalId: String, completed: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                val now = System.currentTimeMillis()
                val values = ContentValues().apply {
                    put("is_archived_completed", if (completed) 1 else 0)
                    put("updated_at", now)
                    if (completed) {
                        put("completed_at", now)
                    } else {
                        putNull("completed_at")
                    }
                }
                db.update("goals", values, "id = ?", arrayOf(goalId))
                markDirty()
                reloadAllSync()
            }
        }

    suspend fun deleteGoal(goalId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val db = dbHelper.writableDatabase
            val now = System.currentTimeMillis()
            val linkedReminders = queryActiveReminders(db).filter { it.goalId == goalId }
            linkedReminders.forEach { reminderScheduler.cancel(it.requestCode) }

            db.beginTransaction()
            try {
                val goalPatch = ContentValues().apply {
                    put("deleted_at", now)
                    put("updated_at", now)
                    putNull("image_path")
                    putNull("image_hash")
                }
                db.update("goals", goalPatch, "id = ?", arrayOf(goalId))

                val childPatch = ContentValues().apply {
                    put("deleted_at", now)
                    put("updated_at", now)
                }
                db.update("transactions", childPatch, "goal_id = ? AND deleted_at IS NULL", arrayOf(goalId))
                db.update("reminders", childPatch, "goal_id = ? AND deleted_at IS NULL", arrayOf(goalId))
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            pruneUnusedImagesFromDb(db)
            markDirty()
            reloadAllSync()
        }
    }

    suspend fun upsertTransaction(tx: SavingTransaction): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(tx.amount > 0L) { "Nominal harus lebih dari 0." }
            val db = dbHelper.writableDatabase
            val now = System.currentTimeMillis()
            db.beginTransaction()
            try {
                val goal = queryGoalById(db, tx.goalId)
                    ?.takeIf { it.deletedAt == null }
                    ?: error("Celengan tidak ditemukan.")

                val currentTxs = queryActiveTransactionsForGoal(db, tx.goalId)
                    .filter { it.id != tx.id }
                val finalTx = tx.copy(updatedAt = now, deletedAt = null)
                val projectedList = currentTxs + finalTx
                val projectedNet = projectedList.sumOf {
                    if (it.type == TransactionType.DEPOSIT) it.amount else -it.amount
                }
                require(projectedNet >= 0L) {
                    "Nominal penarikan melebihi saldo terkumpul saat ini."
                }

                db.insertWithOnConflict("transactions", null, txToContentValues(finalTx), SQLiteDatabase.CONFLICT_REPLACE)
                syncGoalCompletionState(db, goal, projectedNet, now)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            markDirty()
            reloadAllSync()
        }
    }

    suspend fun deleteTransaction(txId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val db = dbHelper.writableDatabase
            val now = System.currentTimeMillis()
            db.beginTransaction()
            try {
                val tx = queryTransactionById(db, txId)
                    ?.takeIf { it.deletedAt == null }
                    ?: error("Transaksi tidak ditemukan.")
                val patch = ContentValues().apply {
                    put("deleted_at", now)
                    put("updated_at", now)
                }
                db.update("transactions", patch, "id = ?", arrayOf(txId))
                val goal = queryGoalById(db, tx.goalId)?.takeIf { it.deletedAt == null }
                if (goal != null) {
                    val net = computeNetCollected(db, goal.id)
                    syncGoalCompletionState(db, goal, net, now)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            markDirty()
            reloadAllSync()
        }
    }

    suspend fun upsertReminder(reminder: ReminderItem): Result<ReminderItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                val now = System.currentTimeMillis()
                val resolvedCode = if (reminder.requestCode > 0) {
                    reminder.requestCode
                } else {
                    (reminder.id.hashCode() and 0x7FFFFFFF).coerceAtLeast(1)
                }
                val finalReminder = reminder.copy(
                    requestCode = resolvedCode,
                    updatedAt = now,
                    deletedAt = null,
                )
                db.insertWithOnConflict(
                    "reminders",
                    null,
                    reminderToContentValues(finalReminder),
                    SQLiteDatabase.CONFLICT_REPLACE,
                )
                if (finalReminder.isEnabled) {
                    reminderScheduler.schedule(finalReminder)
                } else {
                    reminderScheduler.cancel(finalReminder.requestCode)
                }
                markDirty()
                reloadAllSync()
                finalReminder
            }
        }

    suspend fun toggleReminder(reminderId: String, enabled: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                val now = System.currentTimeMillis()
                val existing = queryActiveReminders(db).firstOrNull { it.id == reminderId }
                    ?: error("Pengingat tidak ditemukan.")
                val updated = existing.copy(isEnabled = enabled, updatedAt = now)
                db.insertWithOnConflict(
                    "reminders",
                    null,
                    reminderToContentValues(updated),
                    SQLiteDatabase.CONFLICT_REPLACE,
                )
                if (enabled) {
                    reminderScheduler.schedule(updated)
                } else {
                    reminderScheduler.cancel(updated.requestCode)
                }
                markDirty()
                reloadAllSync()
            }
        }

    suspend fun deleteReminder(reminderId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val db = dbHelper.writableDatabase
            val now = System.currentTimeMillis()
            val existing = queryActiveReminders(db).firstOrNull { it.id == reminderId }
            if (existing != null) {
                reminderScheduler.cancel(existing.requestCode)
            }
            val patch = ContentValues().apply {
                put("deleted_at", now)
                put("updated_at", now)
            }
            db.update("reminders", patch, "id = ?", arrayOf(reminderId))
            markDirty()
            reloadAllSync()
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val goals = queryActiveGoals(db)
        val txs = queryActiveTransactions(db)
        val rems = queryActiveReminders(db)
        BackupJsonCodec.encode(goals, txs, rems)
    }

    suspend fun restoreBackupJson(jsonText: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = BackupJsonCodec.decode(jsonText).getOrThrow()
            val db = dbHelper.writableDatabase

            val oldReminders = queryAllReminders(db)
            oldReminders.forEach { reminderScheduler.cancel(it.requestCode) }

            val snapshot = SyncSnapshot(
                goals = payload.goals.map { g ->
                    val cachedPath = g.imageHash?.let { imageStorage.pathForHash(it) }
                    g.copy(imagePath = cachedPath)
                },
                transactions = payload.transactions,
                reminders = payload.reminders,
            )
            applySnapshotToDb(db, snapshot)
            markDirty()
            reloadAllSync()
            snapshot.goals.count { it.deletedAt == null }
        }
    }

    suspend fun syncWithDrive(accessToken: String): Result<DriveSyncOutcome> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                val db = dbHelper.writableDatabase
                val localSnapshot = readFullSnapshot(db)
                val localCanon = SyncEngine.canonicalJson(localSnapshot)
                val localHash = SyncEngine.sha256Hex(localCanon)
                val currentSettings = _settings.value

                val remoteMeta = driveClient.fetchSyncFileMeta(accessToken).getOrThrow()
                val decision = SyncEngine.decideSyncAction(
                    localHash = localHash,
                    lastLocalHash = currentSettings.lastSyncedHash,
                    lastRemoteHash = currentSettings.lastRemoteHash,
                    remoteHash = remoteMeta?.sha256,
                    isDirty = currentSettings.isDirty,
                )

                var activeSnapshot = localSnapshot
                var finalHash = localHash
                var finalRemoteHash = remoteMeta?.sha256
                var finalFileId = remoteMeta?.id ?: currentSettings.driveFileId
                var uploadedCount = 0
                var downloadedCount = 0

                if (decision == SyncDecision.PULL_ONLY || decision == SyncDecision.MERGE_AND_PUSH) {
                    val fileId = remoteMeta?.id ?: error("File sinkronisasi Drive tidak ditemukan.")
                    val remoteBytes = driveClient.downloadBytes(accessToken, fileId).getOrThrow()
                    val payload = BackupJsonCodec.decode(remoteBytes.toString(Charsets.UTF_8)).getOrThrow()
                    val remoteSnapshot = SyncSnapshot(
                        goals = payload.goals,
                        transactions = payload.transactions,
                        reminders = payload.reminders,
                    )
                    downloadedCount++

                    if (decision == SyncDecision.PULL_ONLY) {
                        val merged = SyncEngine.merge(localSnapshot, remoteSnapshot)
                        activeSnapshot = merged.snapshot
                        applySnapshotToDb(db, activeSnapshot)
                        finalHash = SyncEngine.sha256Hex(SyncEngine.canonicalJson(activeSnapshot))
                    } else {
                        val merged = SyncEngine.merge(localSnapshot, remoteSnapshot)
                        activeSnapshot = merged.snapshot
                        if (merged.changedLocal) {
                            applySnapshotToDb(db, activeSnapshot)
                        }
                        val mergedCanon = SyncEngine.canonicalJson(activeSnapshot)
                        finalHash = SyncEngine.sha256Hex(mergedCanon)
                    }
                }

                // Check image sync if pushing or if any active goal misses a cached photo locally
                val needsMissingLocalImage = activeSnapshot.goals.any {
                    it.deletedAt == null && it.imageHash != null && imageStorage.pathForHash(it.imageHash) == null
                }
                val needsImageSync = decision != SyncDecision.NO_OP || needsMissingLocalImage
                if (needsImageSync) {
                    val localHashes = imageStorage.listImageHashes()
                    val remoteImages = driveClient.listImageFiles(accessToken).getOrThrow()
                    val imageDiff = SyncEngine.diffImages(
                        goals = activeSnapshot.goals,
                        localImageHashes = localHashes,
                        remoteImageHashes = remoteImages.keys,
                    )

                    for (hash in imageDiff.toDownload) {
                        val meta = remoteImages[hash] ?: continue
                        val imgBytes = driveClient.downloadBytes(accessToken, meta.id).getOrNull() ?: continue
                        val savedPath = imageStorage.saveImageBytes(hash, imgBytes)
                        if (savedPath != null) {
                            downloadedCount++
                        }
                    }

                    if (decision == SyncDecision.PUSH_ONLY || decision == SyncDecision.MERGE_AND_PUSH) {
                        for (hash in imageDiff.toUpload) {
                            val localPath = imageStorage.pathForHash(hash) ?: continue
                            val imgBytes = imageStorage.readImageBytes(localPath) ?: continue
                            driveClient.uploadImage(accessToken, hash, imgBytes).getOrThrow()
                            uploadedCount++
                        }
                    }

                    // Ensure all goals have resolved imagePath for cached imageHashes
                    reconcileGoalImagePaths(db, activeSnapshot.goals)
                }

                if (decision == SyncDecision.PUSH_ONLY || decision == SyncDecision.MERGE_AND_PUSH) {
                    val payloadText = BackupJsonCodec.encode(
                        goals = activeSnapshot.goals,
                        transactions = activeSnapshot.transactions,
                        reminders = activeSnapshot.reminders,
                        includeDeleted = true,
                    )
                    val uploaded = driveClient.uploadSyncJson(
                        accessToken = accessToken,
                        existingFileId = finalFileId,
                        jsonBytes = payloadText.toByteArray(Charsets.UTF_8),
                        sha256 = finalHash,
                    ).getOrThrow()
                    finalFileId = uploaded.id
                    finalRemoteHash = uploaded.sha256 ?: finalHash
                    uploadedCount++
                }

                val now = System.currentTimeMillis()
                val updatedAt = if (decision != SyncDecision.NO_OP || currentSettings.lastSyncedAt == null) {
                    now
                } else {
                    currentSettings.lastSyncedAt
                }
                settingsStore.setDriveConnected(true)
                settingsStore.updateSyncMetadata(
                    lastSyncedAt = updatedAt,
                    lastSyncedHash = finalHash,
                    lastRemoteHash = finalRemoteHash,
                    driveFileId = finalFileId,
                    isDirty = false,
                )
                _settings.value = settingsStore.load()

                if (decision == SyncDecision.PULL_ONLY || decision == SyncDecision.MERGE_AND_PUSH || needsMissingLocalImage) {
                    reloadAllSync()
                }

                DriveSyncOutcome(
                    decision = decision,
                    uploadedCount = uploadedCount,
                    downloadedCount = downloadedCount,
                )
            }
        }
    }

    fun disconnectDrive() {
        settingsStore.clearSyncMetadata()
        _settings.value = settingsStore.load()
    }

    fun getEnabledRemindersSync(): List<ReminderItem> {
        val db = dbHelper.readableDatabase
        return queryActiveReminders(db).filter { it.isEnabled }
    }

    fun getReminderByIdSync(id: String): ReminderItem? {
        val db = dbHelper.readableDatabase
        return queryActiveReminders(db).firstOrNull { it.id == id }
    }

    fun setThemeMode(mode: ThemeMode) {
        settingsStore.setThemeMode(mode)
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        settingsStore.setBiometricEnabled(enabled)
        _settings.value = _settings.value.copy(biometricEnabled = enabled)
    }

    fun setSort(field: SortField, direction: SortDirection) {
        settingsStore.setSort(field, direction)
        _settings.value = _settings.value.copy(sortField = field, sortDirection = direction)
    }

    fun newId(): String = UUID.randomUUID().toString()

    private fun markDirty() {
        if (!_settings.value.isDirty) {
            settingsStore.setDirty(true)
            _settings.value = _settings.value.copy(isDirty = true)
        }
    }

    private fun readFullSnapshot(db: SQLiteDatabase): SyncSnapshot = SyncSnapshot(
        goals = queryAllGoals(db),
        transactions = queryAllTransactions(db),
        reminders = queryAllReminders(db),
    )

    private fun applySnapshotToDb(db: SQLiteDatabase, snapshot: SyncSnapshot) {
        val oldReminders = queryAllReminders(db)
        oldReminders.forEach { reminderScheduler.cancel(it.requestCode) }

        db.beginTransaction()
        try {
            db.delete("reminders", null, null)
            db.delete("transactions", null, null)
            db.delete("goals", null, null)

            for (goal in snapshot.goals) {
                val resolvedPath = goal.imageHash?.let { imageStorage.pathForHash(it) } ?: goal.imagePath
                db.insertOrThrow("goals", null, goalToContentValues(goal.copy(imagePath = resolvedPath)))
            }
            for (tx in snapshot.transactions) {
                db.insertOrThrow("transactions", null, txToContentValues(tx))
            }
            for (rem in snapshot.reminders) {
                db.insertOrThrow("reminders", null, reminderToContentValues(rem))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }

        pruneUnusedImagesFromDb(db)
        snapshot.reminders
            .filter { it.deletedAt == null && it.isEnabled }
            .forEach { reminderScheduler.schedule(it) }
    }

    private fun reconcileGoalImagePaths(db: SQLiteDatabase, goals: List<Goal>) {
        for (goal in goals) {
            if (goal.deletedAt != null) continue
            val hash = goal.imageHash ?: continue
            val path = imageStorage.pathForHash(hash)
            if (path != null && path != goal.imagePath) {
                val patch = ContentValues().apply { put("image_path", path) }
                db.update("goals", patch, "id = ?", arrayOf(goal.id))
            }
        }
    }

    private fun pruneUnusedImagesFromDb(db: SQLiteDatabase) {
        val activeHashes = queryActiveGoals(db).mapNotNull { it.imageHash }.toSet()
        imageStorage.pruneUnusedImages(activeHashes)
    }

    private fun syncGoalCompletionState(db: SQLiteDatabase, goal: Goal, netCollected: Long, now: Long) {
        val completed = netCollected >= goal.targetAmount
        if (completed != goal.isArchivedCompleted) {
            val values = ContentValues().apply {
                put("is_archived_completed", if (completed) 1 else 0)
                put("updated_at", now)
                if (completed) {
                    put("completed_at", now)
                } else {
                    putNull("completed_at")
                }
            }
            db.update("goals", values, "id = ?", arrayOf(goal.id))
        }
    }

    private fun computeNetCollected(db: SQLiteDatabase, goalId: String): Long {
        return queryActiveTransactionsForGoal(db, goalId).sumOf {
            if (it.type == TransactionType.DEPOSIT) it.amount else -it.amount
        }.coerceAtLeast(0L)
    }

    private fun queryActiveGoals(db: SQLiteDatabase): List<Goal> =
        queryGoalsWhere(db, "WHERE deleted_at IS NULL")

    private fun queryAllGoals(db: SQLiteDatabase): List<Goal> =
        queryGoalsWhere(db, "")

    private fun queryGoalsWhere(db: SQLiteDatabase, whereClause: String): List<Goal> {
        val list = mutableListOf<Goal>()
        db.rawQuery("SELECT * FROM goals $whereClause ORDER BY created_at DESC", null).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(readGoal(cursor))
            }
        }
        return list
    }

    private fun queryGoalById(db: SQLiteDatabase, id: String): Goal? {
        db.rawQuery("SELECT * FROM goals WHERE id = ? LIMIT 1", arrayOf(id)).use { cursor ->
            return if (cursor.moveToFirst()) readGoal(cursor) else null
        }
    }

    private fun queryActiveTransactions(db: SQLiteDatabase): List<SavingTransaction> =
        queryTransactionsWhere(db, "WHERE deleted_at IS NULL")

    private fun queryAllTransactions(db: SQLiteDatabase): List<SavingTransaction> =
        queryTransactionsWhere(db, "")

    private fun queryTransactionsWhere(db: SQLiteDatabase, whereClause: String): List<SavingTransaction> {
        val list = mutableListOf<SavingTransaction>()
        db.rawQuery(
            "SELECT * FROM transactions $whereClause ORDER BY date_epoch_day DESC, created_at DESC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(readTx(cursor))
            }
        }
        return list
    }

    private fun queryActiveTransactionsForGoal(db: SQLiteDatabase, goalId: String): List<SavingTransaction> {
        val list = mutableListOf<SavingTransaction>()
        db.rawQuery(
            "SELECT * FROM transactions WHERE goal_id = ? AND deleted_at IS NULL ORDER BY date_epoch_day DESC, created_at DESC",
            arrayOf(goalId),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(readTx(cursor))
            }
        }
        return list
    }

    private fun queryTransactionById(db: SQLiteDatabase, txId: String): SavingTransaction? {
        db.rawQuery("SELECT * FROM transactions WHERE id = ? LIMIT 1", arrayOf(txId)).use { cursor ->
            return if (cursor.moveToFirst()) readTx(cursor) else null
        }
    }

    private fun queryActiveReminders(db: SQLiteDatabase): List<ReminderItem> =
        queryRemindersWhere(db, "WHERE deleted_at IS NULL")

    private fun queryAllReminders(db: SQLiteDatabase): List<ReminderItem> =
        queryRemindersWhere(db, "")

    private fun queryRemindersWhere(db: SQLiteDatabase, whereClause: String): List<ReminderItem> {
        val list = mutableListOf<ReminderItem>()
        db.rawQuery("SELECT * FROM reminders $whereClause ORDER BY hour ASC, minute ASC, created_at ASC", null)
            .use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(readReminder(cursor))
                }
            }
        return list
    }

    private fun readGoal(cursor: android.database.Cursor): Goal {
        val completedIdx = cursor.getColumnIndexOrThrow("completed_at")
        val imageIdx = cursor.getColumnIndexOrThrow("image_path")
        val imageHashIdx = cursor.getColumnIndexOrThrow("image_hash")
        val deletedIdx = cursor.getColumnIndexOrThrow("deleted_at")
        return Goal(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
            targetAmount = cursor.getLong(cursor.getColumnIndexOrThrow("target_amount")),
            planAmount = cursor.getLong(cursor.getColumnIndexOrThrow("plan_amount")),
            planFrequency = PlanFrequency.fromName(
                cursor.getString(cursor.getColumnIndexOrThrow("plan_frequency"))
            ),
            imagePath = if (cursor.isNull(imageIdx)) null else cursor.getString(imageIdx),
            imageHash = if (cursor.isNull(imageHashIdx)) null else cursor.getString(imageHashIdx),
            presetIcon = PresetIcon.fromName(
                cursor.getString(cursor.getColumnIndexOrThrow("preset_icon"))
            ),
            presetTint = PresetTint.fromName(
                cursor.getString(cursor.getColumnIndexOrThrow("preset_tint"))
            ),
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at")),
            updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at")),
            deletedAt = if (cursor.isNull(deletedIdx)) null else cursor.getLong(deletedIdx),
            completedAt = if (cursor.isNull(completedIdx)) null else cursor.getLong(completedIdx),
            isArchivedCompleted = cursor.getInt(cursor.getColumnIndexOrThrow("is_archived_completed")) == 1,
        )
    }

    private fun readTx(cursor: android.database.Cursor): SavingTransaction {
        val deletedIdx = cursor.getColumnIndexOrThrow("deleted_at")
        return SavingTransaction(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            goalId = cursor.getString(cursor.getColumnIndexOrThrow("goal_id")),
            type = TransactionType.fromName(cursor.getString(cursor.getColumnIndexOrThrow("type"))),
            amount = cursor.getLong(cursor.getColumnIndexOrThrow("amount")),
            note = cursor.getString(cursor.getColumnIndexOrThrow("note")),
            dateEpochDay = cursor.getLong(cursor.getColumnIndexOrThrow("date_epoch_day")),
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at")),
            updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at")),
            deletedAt = if (cursor.isNull(deletedIdx)) null else cursor.getLong(deletedIdx),
        )
    }

    private fun readReminder(cursor: android.database.Cursor): ReminderItem {
        val goalIdx = cursor.getColumnIndexOrThrow("goal_id")
        val deletedIdx = cursor.getColumnIndexOrThrow("deleted_at")
        val daysRaw = cursor.getString(cursor.getColumnIndexOrThrow("repeat_days"))
        val days = daysRaw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
        return ReminderItem(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            goalId = if (cursor.isNull(goalIdx)) null else cursor.getString(goalIdx),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            message = cursor.getString(cursor.getColumnIndexOrThrow("message")),
            hour = cursor.getInt(cursor.getColumnIndexOrThrow("hour")),
            minute = cursor.getInt(cursor.getColumnIndexOrThrow("minute")),
            repeatDays = days,
            isEnabled = cursor.getInt(cursor.getColumnIndexOrThrow("is_enabled")) == 1,
            requestCode = cursor.getInt(cursor.getColumnIndexOrThrow("request_code")),
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at")),
            updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at")),
            deletedAt = if (cursor.isNull(deletedIdx)) null else cursor.getLong(deletedIdx),
        )
    }

    private fun goalToContentValues(goal: Goal): ContentValues = ContentValues().apply {
        put("id", goal.id)
        put("name", goal.name)
        put("target_amount", goal.targetAmount)
        put("plan_amount", goal.planAmount)
        put("plan_frequency", goal.planFrequency.name)
        if (goal.imagePath != null) put("image_path", goal.imagePath) else putNull("image_path")
        if (goal.imageHash != null) put("image_hash", goal.imageHash) else putNull("image_hash")
        put("preset_icon", goal.presetIcon.name)
        put("preset_tint", goal.presetTint.name)
        put("created_at", goal.createdAt)
        put("updated_at", goal.updatedAt)
        if (goal.deletedAt != null) put("deleted_at", goal.deletedAt) else putNull("deleted_at")
        if (goal.completedAt != null) put("completed_at", goal.completedAt) else putNull("completed_at")
        put("is_archived_completed", if (goal.isArchivedCompleted) 1 else 0)
    }

    private fun txToContentValues(tx: SavingTransaction): ContentValues = ContentValues().apply {
        put("id", tx.id)
        put("goal_id", tx.goalId)
        put("type", tx.type.name)
        put("amount", tx.amount)
        put("note", tx.note)
        put("date_epoch_day", tx.dateEpochDay)
        put("created_at", tx.createdAt)
        put("updated_at", tx.updatedAt)
        if (tx.deletedAt != null) put("deleted_at", tx.deletedAt) else putNull("deleted_at")
    }

    private fun reminderToContentValues(rem: ReminderItem): ContentValues = ContentValues().apply {
        put("id", rem.id)
        if (rem.goalId != null) put("goal_id", rem.goalId) else putNull("goal_id")
        put("title", rem.title)
        put("message", rem.message)
        put("hour", rem.hour)
        put("minute", rem.minute)
        put("repeat_days", rem.repeatDays.filter { it in 1..7 }.sorted().joinToString(","))
        put("is_enabled", if (rem.isEnabled) 1 else 0)
        put("request_code", rem.requestCode)
        put("created_at", rem.createdAt)
        put("updated_at", rem.updatedAt)
        if (rem.deletedAt != null) put("deleted_at", rem.deletedAt) else putNull("deleted_at")
    }
}
