package id.pundi.app.data

import android.content.Context
import android.content.SharedPreferences
import id.pundi.app.model.AppSettings
import id.pundi.app.model.SortDirection
import id.pundi.app.model.SortField
import id.pundi.app.model.ThemeMode

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("pundi_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        themeMode = ThemeMode.fromName(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)),
        biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC, false),
        sortField = SortField.fromName(prefs.getString(KEY_SORT_FIELD, SortField.CREATED_AT.name)),
        sortDirection = SortDirection.fromName(prefs.getString(KEY_SORT_DIR, SortDirection.DESC.name)),
        driveConnected = prefs.getBoolean(KEY_DRIVE_CONNECTED, false),
        lastSyncedAt = prefs.getLong(KEY_LAST_SYNCED_AT, -1L).takeIf { it > 0L },
        lastSyncedHash = prefs.getString(KEY_LAST_SYNCED_HASH, null),
        lastRemoteHash = prefs.getString(KEY_LAST_REMOTE_HASH, null),
        isDirty = prefs.getBoolean(KEY_IS_DIRTY, false),
        driveFileId = prefs.getString(KEY_DRIVE_FILE_ID, null),
    )

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC, enabled).apply()
    }

    fun setSort(field: SortField, direction: SortDirection) {
        prefs.edit()
            .putString(KEY_SORT_FIELD, field.name)
            .putString(KEY_SORT_DIR, direction.name)
            .apply()
    }

    fun setDriveConnected(connected: Boolean) {
        prefs.edit().putBoolean(KEY_DRIVE_CONNECTED, connected).apply()
    }

    fun setDirty(dirty: Boolean) {
        prefs.edit().putBoolean(KEY_IS_DIRTY, dirty).apply()
    }

    fun updateSyncMetadata(
        lastSyncedAt: Long?,
        lastSyncedHash: String?,
        lastRemoteHash: String?,
        driveFileId: String?,
        isDirty: Boolean,
    ) {
        prefs.edit().apply {
            if (lastSyncedAt != null) putLong(KEY_LAST_SYNCED_AT, lastSyncedAt) else remove(KEY_LAST_SYNCED_AT)
            if (lastSyncedHash != null) putString(KEY_LAST_SYNCED_HASH, lastSyncedHash) else remove(KEY_LAST_SYNCED_HASH)
            if (lastRemoteHash != null) putString(KEY_LAST_REMOTE_HASH, lastRemoteHash) else remove(KEY_LAST_REMOTE_HASH)
            if (driveFileId != null) putString(KEY_DRIVE_FILE_ID, driveFileId) else remove(KEY_DRIVE_FILE_ID)
            putBoolean(KEY_IS_DIRTY, isDirty)
        }.apply()
    }

    fun clearSyncMetadata() {
        prefs.edit()
            .putBoolean(KEY_DRIVE_CONNECTED, false)
            .putBoolean(KEY_IS_DIRTY, false)
            .remove(KEY_LAST_SYNCED_AT)
            .remove(KEY_LAST_SYNCED_HASH)
            .remove(KEY_LAST_REMOTE_HASH)
            .remove(KEY_DRIVE_FILE_ID)
            .apply()
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_BIOMETRIC = "biometric_enabled"
        private const val KEY_SORT_FIELD = "sort_field"
        private const val KEY_SORT_DIR = "sort_direction"
        private const val KEY_DRIVE_CONNECTED = "drive_connected"
        private const val KEY_LAST_SYNCED_AT = "last_synced_at"
        private const val KEY_LAST_SYNCED_HASH = "last_synced_hash"
        private const val KEY_LAST_REMOTE_HASH = "last_remote_hash"
        private const val KEY_IS_DIRTY = "sync_is_dirty"
        private const val KEY_DRIVE_FILE_ID = "drive_file_id"
    }
}
