package id.pundi.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.pundi.app.model.SyncStatusUi
import id.pundi.app.model.ThemeMode
import id.pundi.app.ui.icons.PundiIcons
import id.pundi.app.ui.theme.LocalPundiColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    biometricEnabled: Boolean,
    biometricAvailableMessage: String?,
    notificationAllowed: Boolean,
    exactAlarmAllowed: Boolean,
    driveConnected: Boolean,
    lastSyncedAt: Long?,
    isDirty: Boolean,
    syncStatus: SyncStatusUi,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onClickNotificationPermission: () -> Unit,
    onClickExactAlarmPermission: () -> Unit,
    onConnectOrSyncDrive: () -> Unit,
    onDisconnectDrive: () -> Unit,
    onExportPdfAll: () -> Unit,
    onBackupJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onBack: () -> Unit,
) {
    val pundiColors = LocalPundiColors.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(PundiIcons.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Group 1: Tampilan, Keamanan & Izin
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, pundiColors.cardBorder),
            ) {
                Column {
                    SettingsRowItem(
                        icon = PundiIcons.ThemePalette,
                        title = "Tema",
                        subtitle = themeMode.label,
                        onClick = { showThemeDialog = true },
                    )
                    HorizontalDivider(color = pundiColors.cardBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (biometricAvailableMessage == null || biometricEnabled) {
                                    onToggleBiometric(!biometricEnabled)
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = PundiIcons.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Otentikasi Biometrik",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = biometricAvailableMessage
                                    ?: "Otentikasi dengan sidik jari, wajah, atau kunci layar sebelum membuka aplikasi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = biometricEnabled,
                            enabled = biometricAvailableMessage == null || biometricEnabled,
                            onCheckedChange = onToggleBiometric,
                        )
                    }
                    HorizontalDivider(color = pundiColors.cardBorder)
                    SettingsRowItem(
                        icon = PundiIcons.Bell,
                        title = "Izin Notifikasi",
                        subtitle = if (notificationAllowed) "Diizinkan" else "Belum Diizinkan • Tap untuk izinkan",
                        subtitleHighlight = !notificationAllowed,
                        onClick = onClickNotificationPermission,
                    )
                    HorizontalDivider(color = pundiColors.cardBorder)
                    SettingsRowItem(
                        icon = PundiIcons.Alarm,
                        title = "Izin Mengatur Alarm",
                        subtitle = if (exactAlarmAllowed) "Diizinkan" else "Belum Diizinkan • Tap untuk atur",
                        subtitleHighlight = !exactAlarmAllowed,
                        onClick = onClickExactAlarmPermission,
                    )
                }
            }

            // Group 2: Sinkronisasi Google Drive (appDataFolder)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, pundiColors.cardBorder),
            ) {
                Column {
                    val syncSubtitle = when {
                        syncStatus.isSyncing -> syncStatus.message ?: "Sedang menyinkronkan..."
                        !driveConnected -> "Terhubung ke appDataFolder tersembunyi • 0 upload jika tidak ada perubahan"
                        syncStatus.message != null -> syncStatus.message
                        isDirty -> "Ada perubahan lokal belum disinkronkan"
                        lastSyncedAt != null -> {
                            val formatted = Instant.ofEpochMilli(lastSyncedAt)
                                .atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"))
                            "Terhubung • Sinkron terakhir $formatted"
                        }
                        else -> "Terhubung • Siap disinkronkan"
                    }
                    SettingsRowItem(
                        icon = PundiIcons.CloudSync,
                        title = if (driveConnected) "Sinkronkan Google Drive" else "Hubungkan Google Drive",
                        subtitle = syncSubtitle,
                        subtitleHighlight = syncStatus.isError || isDirty,
                        onClick = {
                            if (!syncStatus.isSyncing) onConnectOrSyncDrive()
                        },
                    )
                    if (driveConnected) {
                        HorizontalDivider(color = pundiColors.cardBorder)
                        SettingsRowItem(
                            icon = PundiIcons.Close,
                            title = "Putuskan Google Drive",
                            subtitle = "Kembali ke mode lokal penuh tanpa sinkronisasi otomatis",
                            onClick = onDisconnectDrive,
                        )
                    }
                }
            }

            // Group 3: Laporan & Backup
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, pundiColors.cardBorder),
            ) {
                Column {
                    SettingsRowItem(
                        icon = PundiIcons.PdfDoc,
                        title = "Export Laporan PDF",
                        subtitle = "Simpan laporan seluruh celengan & riwayat transaksi",
                        onClick = onExportPdfAll,
                    )
                    HorizontalDivider(color = pundiColors.cardBorder)
                    SettingsRowItem(
                        icon = PundiIcons.Backup,
                        title = "Backup Data (JSON)",
                        subtitle = "Simpan cadangan data offline ke penyimpanan HP",
                        onClick = onBackupJson,
                    )
                    HorizontalDivider(color = pundiColors.cardBorder)
                    SettingsRowItem(
                        icon = PundiIcons.Restore,
                        title = "Restore Data (JSON)",
                        subtitle = "Pulihkan celengan, transaksi, dan pengingat dari file JSON",
                        onClick = onRestoreJson,
                    )
                }
            }

            // Group 3: Tentang & Lisensi Open Source
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, pundiColors.cardBorder),
            ) {
                Column {
                    SettingsRowItem(
                        icon = PundiIcons.Info,
                        title = "Lisensi Open Source",
                        subtitle = "Pundi v1.0.0 • Daftar pustaka sumber terbuka",
                        onClick = { showLicensesDialog = true },
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Pilih Tema") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectThemeMode(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = themeMode == mode,
                                onClick = {
                                    onSelectThemeMode(mode)
                                    showThemeDialog = false
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Tutup")
                }
            },
        )
    }

    if (showLicensesDialog) {
        val notices = listOf(
            "Kotlin Standard Library & Coroutines" to "Apache License 2.0 — JetBrains s.r.o.",
            "AndroidX Core, Activity, Fragment, Lifecycle" to "Apache License 2.0 — The Android Open Source Project",
            "Jetpack Compose & Material 3" to "Apache License 2.0 — The Android Open Source Project",
            "AndroidX Biometric" to "Apache License 2.0 — The Android Open Source Project",
        )
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Lisensi Open Source") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Pundi dibangun 100% offline tanpa pelacak atau iklan, menggunakan pustaka sumber terbuka berikut:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    notices.forEach { (lib, license) ->
                        Column {
                            Text(
                                text = lib,
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(
                                text = license,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text("Tutup")
                }
            },
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    subtitleHighlight: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (subtitleHighlight) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
