package id.pundi.app.ui

import android.app.Application
import android.net.Uri
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.pundi.app.data.PundiRepository
import id.pundi.app.data.SavedImage
import id.pundi.app.export.PdfReportExporter
import id.pundi.app.model.AppSettings
import id.pundi.app.model.Goal
import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.ReminderItem
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.SortDirection
import id.pundi.app.model.SortField
import id.pundi.app.model.SyncStatusUi
import id.pundi.app.model.ThemeMode
import id.pundi.app.model.TransactionType
import id.pundi.app.reminder.ReminderScheduler
import id.pundi.app.sync.DriveAuthOutcome
import id.pundi.app.sync.GoogleAuthHelper
import id.pundi.app.sync.SyncDecision
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val repository = PundiRepository(application)

    val goals: StateFlow<List<GoalWithStats>> = repository.goalsWithStats
    val transactions: StateFlow<List<SavingTransaction>> = repository.transactions
    val reminders: StateFlow<List<ReminderItem>> = repository.reminders
    val settings: StateFlow<AppSettings> = repository.settings

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _syncStatus = MutableStateFlow(SyncStatusUi())
    val syncStatus: StateFlow<SyncStatusUi> = _syncStatus.asStateFlow()

    private var debouncedSyncJob: Job? = null
    private var lastForegroundSyncCheckMs: Long = 0L

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val enabled = repository.getEnabledRemindersSync()
            ReminderScheduler(getApplication()).rescheduleAll(enabled)
        }
    }

    fun setThemeMode(mode: ThemeMode) = repository.setThemeMode(mode)

    fun setBiometricEnabled(enabled: Boolean) = repository.setBiometricEnabled(enabled)

    fun setSortField(field: SortField) {
        repository.setSort(field, settings.value.sortDirection)
    }

    fun setSortDirection(direction: SortDirection) {
        repository.setSort(settings.value.sortField, direction)
    }

    fun newId(): String = repository.newId()

    suspend fun importGoalImage(uri: Uri): SavedImage? = repository.saveGoalImageFromUri(uri)

    fun saveGoal(goal: Goal, onSaved: (Goal) -> Unit = {}) {
        viewModelScope.launch {
            repository.upsertGoal(goal).onSuccess { saved ->
                _toastEvents.tryEmit("Celengan \"${saved.name}\" disimpan.")
                onSaved(saved)
                scheduleDebouncedSync()
            }.onFailure { err ->
                _toastEvents.tryEmit(err.message ?: "Gagal menyimpan celengan.")
            }
        }
    }

    fun deleteGoal(goalId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteGoal(goalId).onSuccess {
                _toastEvents.tryEmit("Celengan dihapus.")
                onDeleted()
                scheduleDebouncedSync()
            }.onFailure { err ->
                _toastEvents.tryEmit(err.message ?: "Gagal menghapus celengan.")
            }
        }
    }

    fun setGoalCompletedManual(goalId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.setGoalCompletedManual(goalId, completed).onSuccess {
                _toastEvents.tryEmit(
                    if (completed) "Celengan dipindahkan ke Tercapai."
                    else "Celengan dipindahkan ke Berlangsung."
                )
                scheduleDebouncedSync()
            }
        }
    }

    fun saveTransaction(
        existingId: String?,
        goalId: String,
        type: TransactionType,
        amount: Long,
        note: String,
        epochDay: Long,
    ) {
        viewModelScope.launch {
            val tx = SavingTransaction(
                id = existingId ?: repository.newId(),
                goalId = goalId,
                type = type,
                amount = amount,
                note = note,
                dateEpochDay = epochDay,
                createdAt = System.currentTimeMillis(),
            )
            repository.upsertTransaction(tx).onSuccess {
                _toastEvents.tryEmit(
                    if (existingId != null) "Transaksi diperbarui."
                    else if (type == TransactionType.DEPOSIT) "Setoran dicatat."
                    else "Penarikan dicatat."
                )
                scheduleDebouncedSync()
            }.onFailure { err ->
                _toastEvents.tryEmit(err.message ?: "Gagal mencatat transaksi.")
            }
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            repository.deleteTransaction(txId).onSuccess {
                _toastEvents.tryEmit("Transaksi dihapus.")
                scheduleDebouncedSync()
            }.onFailure { err ->
                _toastEvents.tryEmit(err.message ?: "Gagal menghapus transaksi.")
            }
        }
    }

    fun saveReminder(
        existing: ReminderItem?,
        goalId: String?,
        title: String,
        message: String,
        hour: Int,
        minute: Int,
        repeatDays: Set<Int>,
    ) {
        viewModelScope.launch {
            val id = existing?.id ?: repository.newId()
            val reminder = ReminderItem(
                id = id,
                goalId = goalId,
                title = title,
                message = message,
                hour = hour,
                minute = minute,
                repeatDays = repeatDays,
                isEnabled = existing?.isEnabled ?: true,
                requestCode = existing?.requestCode ?: (id.hashCode() and 0x7FFFFFFF).coerceAtLeast(1),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            )
            repository.upsertReminder(reminder).onSuccess {
                _toastEvents.tryEmit("Pengingat disimpan.")
                scheduleDebouncedSync()
            }.onFailure { err ->
                _toastEvents.tryEmit(err.message ?: "Gagal menyimpan pengingat.")
            }
        }
    }

    fun toggleReminder(reminderId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleReminder(reminderId, enabled).onSuccess {
                scheduleDebouncedSync()
            }
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            repository.deleteReminder(reminderId).onSuccess {
                _toastEvents.tryEmit("Pengingat dihapus.")
                scheduleDebouncedSync()
            }
        }
    }

    fun exportPdf(uri: Uri, targetGoalId: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val allGoals = goals.value
            val selectedGoals = if (targetGoalId != null) {
                allGoals.filter { it.goal.id == targetGoalId }
            } else {
                allGoals
            }
            val title = if (targetGoalId != null && selectedGoals.isNotEmpty()) {
                "Laporan ${selectedGoals.first().goal.name}"
            } else {
                "Laporan Semua Celengan"
            }
            val result = PdfReportExporter.exportToUri(
                context = getApplication(),
                uri = uri,
                goals = selectedGoals,
                transactions = transactions.value,
                reportTitle = title,
            )
            result.onSuccess {
                _toastEvents.tryEmit("Laporan PDF berhasil disimpan.")
            }.onFailure { err ->
                _toastEvents.tryEmit("Gagal export PDF: ${err.message ?: "kesalahan tidak diketahui"}")
            }
        }
    }

    fun exportBackupJson(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = repository.exportBackupJson()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Tidak dapat menulis file backup.")
            }.onSuccess {
                _toastEvents.tryEmit("Backup JSON berhasil disimpan.")
            }.onFailure { err ->
                _toastEvents.tryEmit("Gagal backup JSON: ${err.message ?: "kesalahan"}")
            }
        }
    }

    fun restoreBackupJson(uri: Uri) {
        viewModelScope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Tidak dapat membaca file backup.")
                }
            }
            readResult.onSuccess { jsonText ->
                repository.restoreBackupJson(jsonText).onSuccess { count ->
                    _toastEvents.tryEmit("Restore berhasil ($count celengan dipulihkan).")
                    scheduleDebouncedSync()
                }.onFailure { err ->
                    _toastEvents.tryEmit("File backup tidak valid: ${err.message ?: "gagal"}")
                }
            }.onFailure { err ->
                _toastEvents.tryEmit(err.message ?: "Gagal membaca file backup.")
            }
        }
    }

    fun onAppForeground() {
        if (!settings.value.driveConnected || _syncStatus.value.isSyncing) return
        val now = System.currentTimeMillis()
        if (now - lastForegroundSyncCheckMs < 15_000L) return
        lastForegroundSyncCheckMs = now
        viewModelScope.launch {
            runSilentSync()
        }
    }

    fun requestManualDriveSync(onNeedsConsent: (IntentSenderRequest) -> Unit) {
        if (_syncStatus.value.isSyncing) return
        viewModelScope.launch {
            _syncStatus.value = SyncStatusUi(isSyncing = true, message = "Menghubungkan Google Drive...")
            when (val auth = GoogleAuthHelper.requestAccessToken(getApplication())) {
                is DriveAuthOutcome.Token -> {
                    executeSyncWithToken(auth.accessToken, showToast = true)
                }

                is DriveAuthOutcome.NeedsConsent -> {
                    _syncStatus.value = SyncStatusUi(isSyncing = false, message = "Menunggu izin Google Drive...")
                    onNeedsConsent(auth.intentSenderRequest)
                }

                is DriveAuthOutcome.Error -> {
                    _syncStatus.value = SyncStatusUi(isSyncing = false, message = auth.message, isError = true)
                    _toastEvents.tryEmit(auth.message)
                }
            }
        }
    }

    fun syncWithToken(accessToken: String, showToast: Boolean = true) {
        viewModelScope.launch {
            executeSyncWithToken(accessToken, showToast = showToast)
        }
    }

    fun disconnectDrive() {
        debouncedSyncJob?.cancel()
        repository.disconnectDrive()
        _syncStatus.value = SyncStatusUi(isSyncing = false, message = "Google Drive diputuskan.")
        _toastEvents.tryEmit("Sinkronisasi Google Drive dimatikan.")
    }

    fun notifyDriveError(message: String) {
        _syncStatus.value = SyncStatusUi(isSyncing = false, message = message, isError = true)
        _toastEvents.tryEmit(message)
    }

    private fun scheduleDebouncedSync() {
        if (!settings.value.driveConnected) return
        debouncedSyncJob?.cancel()
        debouncedSyncJob = viewModelScope.launch {
            delay(5_000L)
            runSilentSync()
        }
    }

    private suspend fun runSilentSync() {
        if (!settings.value.driveConnected || _syncStatus.value.isSyncing) return
        when (val auth = GoogleAuthHelper.requestAccessToken(getApplication())) {
            is DriveAuthOutcome.Token -> executeSyncWithToken(auth.accessToken, showToast = false)
            is DriveAuthOutcome.NeedsConsent -> {
                _syncStatus.value = SyncStatusUi(
                    isSyncing = false,
                    message = "Perlu otorisasi ulang di Pengaturan.",
                    isError = true,
                )
            }

            is DriveAuthOutcome.Error -> {
                // Silent failure when offline; dirty flag stays true for next online launch
                _syncStatus.value = SyncStatusUi(
                    isSyncing = false,
                    message = if (settings.value.isDirty) "Offline — menunggu koneksi untuk sinkron." else null,
                    isError = false,
                )
            }
        }
    }

    private suspend fun executeSyncWithToken(accessToken: String, showToast: Boolean) {
        _syncStatus.value = SyncStatusUi(isSyncing = true, message = "Memeriksa pembaruan Drive...")
        repository.syncWithDrive(accessToken).onSuccess { outcome ->
            val summary = when (outcome.decision) {
                SyncDecision.NO_OP -> {
                    if (outcome.downloadedCount > 0) {
                        "Foto target dilengkapi (${outcome.downloadedCount})."
                    } else {
                        "Sudah sinkron (tidak ada perubahan)."
                    }
                }

                SyncDecision.PULL_ONLY -> "Pembaruan dari Drive diterapkan."
                SyncDecision.PUSH_ONLY -> "Perubahan diunggah ke Drive."
                SyncDecision.MERGE_AND_PUSH -> "Data digabung & disinkronkan."
            }
            _syncStatus.value = SyncStatusUi(isSyncing = false, message = summary, isError = false)
            if (showToast) {
                _toastEvents.tryEmit(summary)
            }
        }.onFailure { err ->
            val msg = err.message ?: "Gagal sinkronisasi dengan Google Drive."
            _syncStatus.value = SyncStatusUi(isSyncing = false, message = msg, isError = true)
            if (showToast) {
                _toastEvents.tryEmit(msg)
            }
        }
    }
}
