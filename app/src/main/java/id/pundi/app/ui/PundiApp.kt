package id.pundi.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.TransactionType
import id.pundi.app.ui.components.PundiMotion
import id.pundi.app.ui.components.TransactionEditorDialog
import id.pundi.app.ui.icons.PundiIcons
import id.pundi.app.ui.screens.CalendarScreen
import id.pundi.app.ui.screens.GoalDetailScreen
import id.pundi.app.ui.screens.GoalFormScreen
import id.pundi.app.ui.screens.HomeScreen
import id.pundi.app.ui.screens.RemindersScreen
import id.pundi.app.ui.screens.SettingsScreen
import id.pundi.app.ui.theme.LocalPundiColors
import id.pundi.app.ui.theme.PundiTheme

enum class BottomTab(val label: String) {
    HOME("Beranda"),
    CALENDAR("Kalender"),
    REMINDERS("Pengingat"),
}

@Composable
fun PundiApp(
    viewModel: MainViewModel,
    deepLinkGoalId: String?,
    onConsumeDeepLink: () -> Unit,
    isLocked: Boolean,
    biometricAvailableMessage: String?,
    notificationAllowed: Boolean,
    exactAlarmAllowed: Boolean,
    onUnlockWithBiometric: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onConnectOrSyncDrive: () -> Unit,
    onDisconnectDrive: () -> Unit,
    onExportPdf: (targetGoalId: String?, suggestedFileName: String) -> Unit,
    onBackupJson: () -> Unit,
    onRequestRestoreJson: () -> Unit,
    onSuppressNextLock: () -> Unit,
) {
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(BottomTab.HOME) }
    var activeDetailGoalId by remember { mutableStateOf<String?>(null) }
    var lastDetailStats by remember { mutableStateOf<GoalWithStats?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var formVisible by remember { mutableStateOf(false) }
    var formEditGoalId by remember { mutableStateOf<String?>(null) }
    var quickDepositGoal by remember { mutableStateOf<GoalWithStats?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(deepLinkGoalId, goals) {
        if (deepLinkGoalId != null && goals.any { it.goal.id == deepLinkGoalId }) {
            formVisible = false
            showSettings = false
            activeDetailGoalId = deepLinkGoalId
            onConsumeDeepLink()
        }
    }

    val liveDetailStats = activeDetailGoalId?.let { id -> goals.firstOrNull { it.goal.id == id } }
    if (liveDetailStats != null) {
        lastDetailStats = liveDetailStats
    } else if (activeDetailGoalId != null && goals.isNotEmpty()) {
        LaunchedEffect(activeDetailGoalId, goals) {
            activeDetailGoalId = null
        }
    }

    PundiTheme(themeMode = settings.themeMode) {
        Crossfade(
            targetState = isLocked,
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            label = "lockCrossfade",
        ) { locked ->
            if (locked) {
                BiometricLockScreen(
                    onUnlockClick = onUnlockWithBiometric,
                )
            } else {
                val pundiColors = LocalPundiColors.current

                BackHandler(enabled = formVisible || activeDetailGoalId != null || showSettings) {
                    when {
                        formVisible -> formVisible = false
                        activeDetailGoalId != null -> activeDetailGoalId = null
                        showSettings -> showSettings = false
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    // Layer 0: Always mounted MainTabs so HomeScreen is never destroyed/recreated
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.systemBars,
                        bottomBar = {
                            Column {
                                HorizontalDivider(color = pundiColors.cardBorder)
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp,
                                ) {
                                    BottomTab.entries.forEach { tab ->
                                        val icon = when (tab) {
                                            BottomTab.HOME -> PundiIcons.Home
                                            BottomTab.CALENDAR -> PundiIcons.Calendar
                                            BottomTab.REMINDERS -> PundiIcons.Bell
                                        }
                                        val selected = currentTab == tab
                                        val iconScale by animateFloatAsState(
                                            targetValue = if (selected) 1.12f else 1f,
                                            animationSpec = tween(durationMillis = 180),
                                            label = "bottomTabScale",
                                        )
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    icon,
                                                    contentDescription = tab.label,
                                                    modifier = Modifier.graphicsLayer(
                                                        scaleX = iconScale,
                                                        scaleY = iconScale,
                                                    ),
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                        )
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            Crossfade(
                                targetState = currentTab,
                                animationSpec = tween(durationMillis = 180),
                                label = "mainTabCrossfade",
                            ) { tab ->
                                when (tab) {
                                    BottomTab.HOME -> HomeScreen(
                                        goals = goals,
                                        transactions = transactions,
                                        sortField = settings.sortField,
                                        sortDirection = settings.sortDirection,
                                        imageStorage = viewModel.repository.imageStorage,
                                        onSelectSortField = viewModel::setSortField,
                                        onSelectSortDirection = viewModel::setSortDirection,
                                        onOpenGoal = { goalId ->
                                            activeDetailGoalId = goalId
                                        },
                                        onQuickDeposit = { item ->
                                            quickDepositGoal = item
                                        },
                                        onCreateGoal = {
                                            formEditGoalId = null
                                            formVisible = true
                                        },
                                        onOpenSettings = {
                                            showSettings = true
                                        },
                                    )

                                    BottomTab.CALENDAR -> CalendarScreen(
                                        goals = goals,
                                        transactions = transactions,
                                        onOpenGoal = { goalId ->
                                            activeDetailGoalId = goalId
                                        },
                                    )

                                    BottomTab.REMINDERS -> RemindersScreen(
                                        reminders = reminders,
                                        goals = goals,
                                        notificationAllowed = notificationAllowed,
                                        exactAlarmAllowed = exactAlarmAllowed,
                                        onRequestNotificationPermission = onRequestNotificationPermission,
                                        onRequestExactAlarmPermission = onRequestExactAlarmPermission,
                                        onSaveReminder = viewModel::saveReminder,
                                        onToggleReminder = viewModel::toggleReminder,
                                        onDeleteReminder = viewModel::deleteReminder,
                                    )
                                }
                            }
                        }
                    }

                    // Layer 1A: Goal Detail overlay
                    AnimatedVisibility(
                        visible = activeDetailGoalId != null && lastDetailStats != null,
                        enter = slideInHorizontally(PundiMotion.PageEnterTween) { it / 4 } +
                            fadeIn(PundiMotion.PageFadeIn),
                        exit = slideOutHorizontally(PundiMotion.PageExitTween) { it / 4 } +
                            fadeOut(PundiMotion.PageFadeOut),
                    ) {
                        val detailStats = liveDetailStats ?: lastDetailStats
                        if (detailStats != null) {
                            val goalId = detailStats.goal.id
                            val goalTxs = remember(transactions, goalId) {
                                transactions.filter { it.goalId == goalId }
                            }
                            val goalReminders = remember(reminders, goalId) {
                                reminders.filter { it.goalId == goalId }
                            }
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.background,
                            ) {
                                GoalDetailScreen(
                                    goalStats = detailStats,
                                    allGoals = goals,
                                    transactions = goalTxs,
                                    reminders = goalReminders,
                                    imageStorage = viewModel.repository.imageStorage,
                                    onBack = { activeDetailGoalId = null },
                                    onEditGoal = {
                                        formEditGoalId = goalId
                                        formVisible = true
                                    },
                                    onDeleteGoal = {
                                        viewModel.deleteGoal(goalId) {
                                            activeDetailGoalId = null
                                        }
                                    },
                                    onExportPdf = {
                                        val safeName = detailStats.goal.name
                                            .replace(Regex("[^A-Za-z0-9_-]+"), "-")
                                            .trim('-')
                                            .ifEmpty { "Celengan" }
                                        onExportPdf(goalId, "Pundi-$safeName.pdf")
                                    },
                                    onToggleCompletedManual = { completed ->
                                        viewModel.setGoalCompletedManual(goalId, completed)
                                    },
                                    onSaveTransaction = { existingId, type, amount, note, epochDay ->
                                        viewModel.saveTransaction(
                                            existingId = existingId,
                                            goalId = goalId,
                                            type = type,
                                            amount = amount,
                                            note = note,
                                            epochDay = epochDay,
                                        )
                                    },
                                    onDeleteTransaction = viewModel::deleteTransaction,
                                    onSaveReminder = viewModel::saveReminder,
                                    onToggleReminder = viewModel::toggleReminder,
                                    onDeleteReminder = viewModel::deleteReminder,
                                )
                            }
                        }
                    }

                    // Layer 1B: Settings overlay
                    AnimatedVisibility(
                        visible = showSettings,
                        enter = slideInHorizontally(PundiMotion.PageEnterTween) { it / 4 } +
                            fadeIn(PundiMotion.PageFadeIn),
                        exit = slideOutHorizontally(PundiMotion.PageExitTween) { it / 4 } +
                            fadeOut(PundiMotion.PageFadeOut),
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            SettingsScreen(
                                themeMode = settings.themeMode,
                                biometricEnabled = settings.biometricEnabled,
                                biometricAvailableMessage = biometricAvailableMessage,
                                notificationAllowed = notificationAllowed,
                                exactAlarmAllowed = exactAlarmAllowed,
                                driveConnected = settings.driveConnected,
                                lastSyncedAt = settings.lastSyncedAt,
                                isDirty = settings.isDirty,
                                syncStatus = syncStatus,
                                onSelectThemeMode = viewModel::setThemeMode,
                                onToggleBiometric = { enabled ->
                                    viewModel.setBiometricEnabled(enabled)
                                },
                                onClickNotificationPermission = onRequestNotificationPermission,
                                onClickExactAlarmPermission = onRequestExactAlarmPermission,
                                onConnectOrSyncDrive = onConnectOrSyncDrive,
                                onDisconnectDrive = onDisconnectDrive,
                                onExportPdfAll = { onExportPdf(null, "Pundi-Laporan-Tabungan.pdf") },
                                onBackupJson = onBackupJson,
                                onRestoreJson = onRequestRestoreJson,
                                onBack = { showSettings = false },
                            )
                        }
                    }

                    // Layer 2: Create / Edit Goal Form overlay
                    AnimatedVisibility(
                        visible = formVisible,
                        enter = slideInHorizontally(PundiMotion.PageEnterTween) { it / 4 } +
                            fadeIn(PundiMotion.PageFadeIn),
                        exit = slideOutHorizontally(PundiMotion.PageExitTween) { it / 4 } +
                            fadeOut(PundiMotion.PageFadeOut),
                    ) {
                        val existing = formEditGoalId?.let { id ->
                            goals.firstOrNull { it.goal.id == id }
                        }
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            GoalFormScreen(
                                existingGoal = existing,
                                imageStorage = viewModel.repository.imageStorage,
                                onBeforePhotoPicker = onSuppressNextLock,
                                onImportImage = viewModel::importGoalImage,
                                onSave = { savedGoal ->
                                    viewModel.saveGoal(savedGoal) {
                                        formVisible = false
                                    }
                                },
                                onBack = { formVisible = false },
                                newGoalId = viewModel::newId,
                            )
                        }
                    }

                    // Floating SnackbarHost above bottomBar or keyboard
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(
                                bottom = if (activeDetailGoalId == null && !showSettings && !formVisible) {
                                    84.dp
                                } else {
                                    12.dp
                                },
                            ),
                    )
                }
            }
        }

        val quickGoal = quickDepositGoal
        if (quickGoal != null) {
            TransactionEditorDialog(
                initialType = TransactionType.DEPOSIT,
                existingTx = null,
                planAmount = quickGoal.goal.planAmount,
                remainingAmount = quickGoal.remainingAmount,
                maxWithdrawableAmount = quickGoal.collectedAmount,
                onDismiss = { quickDepositGoal = null },
                onConfirm = { type, amount, note, epochDay ->
                    viewModel.saveTransaction(
                        existingId = null,
                        goalId = quickGoal.goal.id,
                        type = type,
                        amount = amount,
                        note = note,
                        epochDay = epochDay,
                    )
                    quickDepositGoal = null
                },
            )
        }
    }
}

@Composable
private fun BiometricLockScreen(
    onUnlockClick: () -> Unit,
) {
    val pundiColors = LocalPundiColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, pundiColors.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(
                        imageVector = PundiIcons.Fingerprint,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(18.dp)
                            .size(44.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Pundi Terkunci",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Verifikasi sidik jari, wajah, atau kunci layar HP untuk membuka catatan tabunganmu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onUnlockClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("Buka Sekarang")
                }
            }
        }
    }
}
