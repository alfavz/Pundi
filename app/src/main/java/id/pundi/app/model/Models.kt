package id.pundi.app.model

enum class PlanFrequency(val label: String, val unitLabel: String) {
    DAILY("Perhari", "Hari"),
    WEEKLY("Perminggu", "Minggu"),
    MONTHLY("Perbulan", "Bulan");

    companion object {
        fun fromName(value: String?): PlanFrequency =
            entries.firstOrNull { it.name == value } ?: DAILY
    }
}

enum class TransactionType(val label: String) {
    DEPOSIT("Setor"),
    WITHDRAW("Tarik");

    companion object {
        fun fromName(value: String?): TransactionType =
            entries.firstOrNull { it.name == value } ?: DEPOSIT
    }
}

enum class ThemeMode(val label: String, val description: String) {
    SYSTEM("Mengikuti Sistem", "Otomatis ikut tema Terang/Gelap HP"),
    LIGHT("Terang", "Kertas hangat & hijau sage yang cerah"),
    DARK("Gelap", "Arang hangat yang nyaman di malam hari");

    companion object {
        fun fromName(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class SortField(val label: String) {
    NAME("Nama Tabungan"),
    TARGET("Target Tabungan"),
    PLAN_AMOUNT("Nominal Pengisian"),
    CREATED_AT("Tanggal Dibuat"),
    COLLECTED("Nominal Terkumpul");

    companion object {
        fun fromName(value: String?): SortField =
            entries.firstOrNull { it.name == value } ?: CREATED_AT
    }
}

enum class SortDirection(val label: String) {
    ASC("Meningkat"),
    DESC("Menurun");

    companion object {
        fun fromName(value: String?): SortDirection =
            entries.firstOrNull { it.name == value } ?: DESC
    }
}

enum class PresetIcon(val label: String) {
    PIGGY("Celengan"),
    CAMERA("Kamera"),
    PHONE("HP"),
    LAPTOP("Laptop"),
    TRAVEL("Liburan"),
    HOME("Rumah"),
    VEHICLE("Kendaraan"),
    EDUCATION("Pendidikan"),
    EMERGENCY("Darurat"),
    GIFT("Hadiah");

    companion object {
        fun fromName(value: String?): PresetIcon =
            entries.firstOrNull { it.name == value } ?: PIGGY
    }
}

enum class PresetTint(val label: String) {
    SAGE("Sage"),
    TERRACOTTA("Terakota"),
    SAND("Pasir"),
    OLIVE("Zaitun"),
    SLATE("Batu"),
    CLAY("Tanah");

    companion object {
        fun fromName(value: String?): PresetTint =
            entries.firstOrNull { it.name == value } ?: SAGE
    }
}

data class Goal(
    val id: String,
    val name: String,
    val targetAmount: Long,
    val planAmount: Long,
    val planFrequency: PlanFrequency,
    val imagePath: String?,
    val imageHash: String? = null,
    val presetIcon: PresetIcon,
    val presetTint: PresetTint,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val completedAt: Long?,
    val isArchivedCompleted: Boolean,
)

data class GoalWithStats(
    val goal: Goal,
    val collectedAmount: Long,
    val remainingAmount: Long,
    val progressPercent: Int,
    val progressFraction: Float,
    val estimatedLabel: String,
    val estimatedCompletionEpochDay: Long?,
    val transactionCount: Int,
    val activeReminderCount: Int,
)

data class SavingTransaction(
    val id: String,
    val goalId: String,
    val type: TransactionType,
    val amount: Long,
    val note: String,
    val dateEpochDay: Long,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
)

data class ReminderItem(
    val id: String,
    val goalId: String?,
    val title: String,
    val message: String,
    val hour: Int,
    val minute: Int,
    /** ISO day-of-week values 1 (Senin) .. 7 (Minggu). Empty means every day. */
    val repeatDays: Set<Int>,
    val isEnabled: Boolean,
    val requestCode: Int,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val biometricEnabled: Boolean = false,
    val sortField: SortField = SortField.CREATED_AT,
    val sortDirection: SortDirection = SortDirection.DESC,
    val driveConnected: Boolean = false,
    val lastSyncedAt: Long? = null,
    val lastSyncedHash: String? = null,
    val lastRemoteHash: String? = null,
    val isDirty: Boolean = false,
    val driveFileId: String? = null,
)

data class SyncStatusUi(
    val isSyncing: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
)
