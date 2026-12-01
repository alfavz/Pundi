package id.pundi.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import id.pundi.app.reminder.ReminderScheduler
import id.pundi.app.security.BiometricHelper
import id.pundi.app.sync.GoogleAuthHelper
import id.pundi.app.ui.MainViewModel
import id.pundi.app.ui.PundiApp
import java.time.LocalDate

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    private var notificationAllowed by mutableStateOf(true)
    private var exactAlarmAllowed by mutableStateOf(true)
    private var biometricAvailableMsg by mutableStateOf<String?>(null)
    private var isLocked by mutableStateOf(false)
    private var deepLinkGoalId by mutableStateOf<String?>(null)
    private var pendingRestoreUri by mutableStateOf<Uri?>(null)

    private var pendingPdfGoalId: String? = null
    private var wentToBackground = false
    private var suppressNextLock = false
    private var askedNotifPermissionOnce = false

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            refreshPermissions()
            if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) &&
                askedNotifPermissionOnce
            ) {
                openNotificationSettings()
            }
            askedNotifPermissionOnce = true
        }

    private val createPdfLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
            if (uri != null) {
                viewModel.exportPdf(uri, pendingPdfGoalId)
            }
            pendingPdfGoalId = null
        }

    private val createBackupJsonLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                viewModel.exportBackupJson(uri)
            }
        }

    private val openRestoreJsonLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                pendingRestoreUri = uri
            }
        }

    private val driveConsentLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            GoogleAuthHelper.extractTokenFromResult(this, result.resultCode, result.data)
                .onSuccess { token ->
                    viewModel.syncWithToken(token, showToast = true)
                }
                .onFailure { err ->
                    viewModel.notifyDriveError(err.message ?: "Izin Google Drive dibatalkan.")
                }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        deepLinkGoalId = intent?.getStringExtra(ReminderScheduler.EXTRA_GOAL_ID)
        refreshPermissions()

        if (viewModel.settings.value.biometricEnabled && BiometricHelper.canAuthenticate(this)) {
            isLocked = true
        }

        setContent {
            PundiApp(
                viewModel = viewModel,
                deepLinkGoalId = deepLinkGoalId,
                onConsumeDeepLink = { deepLinkGoalId = null },
                isLocked = isLocked,
                biometricAvailableMessage = biometricAvailableMsg,
                notificationAllowed = notificationAllowed,
                exactAlarmAllowed = exactAlarmAllowed,
                onUnlockWithBiometric = { promptBiometricUnlock() },
                onRequestNotificationPermission = { handleNotificationPermissionClick() },
                onRequestExactAlarmPermission = { handleExactAlarmPermissionClick() },
                onConnectOrSyncDrive = {
                    viewModel.requestManualDriveSync { intentSenderRequest ->
                        suppressNextLock = true
                        driveConsentLauncher.launch(intentSenderRequest)
                    }
                },
                onDisconnectDrive = { viewModel.disconnectDrive() },
                onExportPdf = { goalId, suggestedName ->
                    pendingPdfGoalId = goalId
                    suppressNextLock = true
                    createPdfLauncher.launch(suggestedName)
                },
                onBackupJson = {
                    suppressNextLock = true
                    val dateTag = LocalDate.now().toString()
                    createBackupJsonLauncher.launch("pundi-backup-$dateTag.json")
                },
                onRequestRestoreJson = {
                    suppressNextLock = true
                    openRestoreJsonLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onSuppressNextLock = { suppressNextLock = true },
            )

            val restoreUri = pendingRestoreUri
            if (restoreUri != null) {
                AlertDialog(
                    onDismissRequest = { pendingRestoreUri = null },
                    title = { Text("Pulihkan Data Backup?") },
                    text = {
                        Text("Data celengan, transaksi, dan pengingat saat ini akan diganti dengan isi file backup JSON ini.")
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                pendingRestoreUri = null
                                viewModel.restoreBackupJson(restoreUri)
                            },
                        ) {
                            Text("Pulihkan")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingRestoreUri = null }) {
                            Text("Batal")
                        }
                    },
                )
            }
        }

        if (isLocked) {
            promptBiometricUnlock()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        deepLinkGoalId = intent.getStringExtra(ReminderScheduler.EXTRA_GOAL_ID)
    }

    override fun onStart() {
        super.onStart()
        if (wentToBackground) {
            wentToBackground = false
            if (suppressNextLock) {
                suppressNextLock = false
            } else if (viewModel.settings.value.biometricEnabled && BiometricHelper.canAuthenticate(this)) {
                isLocked = true
                promptBiometricUnlock()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
        viewModel.onAppForeground()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            wentToBackground = true
        }
    }

    private fun refreshPermissions() {
        notificationAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        exactAlarmAllowed = ReminderScheduler(this).canScheduleExact()
        biometricAvailableMsg = BiometricHelper.availabilityMessage(this)
    }

    private fun handleNotificationPermissionClick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationAllowed) {
            if (askedNotifPermissionOnce && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                openNotificationSettings()
            } else {
                suppressNextLock = true
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            openNotificationSettings()
        }
    }

    private fun openNotificationSettings() {
        suppressNextLock = true
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        startActivity(intent)
    }

    private fun handleExactAlarmPermissionClick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            suppressNextLock = true
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            runCatching { startActivity(intent) }.onFailure {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(fallback)
            }
        } else {
            Toast.makeText(this, "Izin alarm sudah otomatis aktif di versi Android ini.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun promptBiometricUnlock() {
        if (!BiometricHelper.canAuthenticate(this)) {
            isLocked = false
            return
        }
        BiometricHelper.authenticate(
            activity = this,
            onSuccess = {
                isLocked = false
            },
            onError = { _ ->
                // User stays on lock screen and can tap "Buka Sekarang"
            },
        )
    }
}
