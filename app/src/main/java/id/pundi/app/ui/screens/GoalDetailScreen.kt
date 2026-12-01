package id.pundi.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.pundi.app.data.ImageStorage
import id.pundi.app.domain.GoalCalculator
import id.pundi.app.domain.ReminderScheduleCalculator
import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.ReminderItem
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.TransactionType
import id.pundi.app.ui.components.CircularProgressRing
import id.pundi.app.ui.components.GoalBannerVisual
import id.pundi.app.ui.components.ReminderEditorDialog
import id.pundi.app.ui.components.TransactionEditorDialog
import id.pundi.app.ui.icons.PundiIcons
import id.pundi.app.ui.theme.LocalPundiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(
    goalStats: GoalWithStats,
    allGoals: List<GoalWithStats>,
    transactions: List<SavingTransaction>,
    reminders: List<ReminderItem>,
    imageStorage: ImageStorage,
    onBack: () -> Unit,
    onEditGoal: () -> Unit,
    onDeleteGoal: () -> Unit,
    onExportPdf: () -> Unit,
    onToggleCompletedManual: (Boolean) -> Unit,
    onSaveTransaction: (existingId: String?, type: TransactionType, amount: Long, note: String, epochDay: Long) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onSaveReminder: (existing: ReminderItem?, goalId: String?, title: String, message: String, hour: Int, minute: Int, repeatDays: Set<Int>) -> Unit,
    onToggleReminder: (String, Boolean) -> Unit,
    onDeleteReminder: (String) -> Unit,
) {
    val goal = goalStats.goal
    val pundiColors = LocalPundiColors.current

    var showDeleteGoalConfirm by remember { mutableStateOf(false) }
    var txDialogType by remember { mutableStateOf<TransactionType?>(null) }
    var editingTx by remember { mutableStateOf<SavingTransaction?>(null) }
    var deletingTx by remember { mutableStateOf<SavingTransaction?>(null) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderItem?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Detail Celengan", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(PundiIcons.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = onExportPdf) {
                        Icon(PundiIcons.PdfDoc, contentDescription = "Export PDF")
                    }
                    IconButton(onClick = onEditGoal) {
                        Icon(PundiIcons.Edit, contentDescription = "Edit Celengan")
                    }
                    IconButton(onClick = { showDeleteGoalConfirm = true }) {
                        Icon(
                            PundiIcons.Trash,
                            contentDescription = "Hapus Celengan",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, pundiColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        GoalBannerVisual(
                            imagePath = goal.imagePath,
                            presetIcon = goal.presetIcon,
                            presetTint = goal.presetTint,
                            imageStorage = imageStorage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            iconSize = 60.dp,
                        )
                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = goal.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Dibuat ${GoalCalculator.formatCreatedTimestamp(goal.createdAt)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            CircularProgressRing(
                                progress = goalStats.progressFraction,
                                percent = goalStats.progressPercent,
                                size = 62.dp,
                                strokeWidth = 6.dp,
                                animateOnChange = true,
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        val barAnim = remember { Animatable(goalStats.progressFraction.coerceIn(0f, 1f)) }
                        LaunchedEffect(goalStats.progressFraction) {
                            val target = goalStats.progressFraction.coerceIn(0f, 1f)
                            if (barAnim.value != target) {
                                barAnim.animateTo(
                                    targetValue = target,
                                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                )
                            }
                        }
                        val barFillColor = MaterialTheme.colorScheme.primary
                        val barTrackColor = pundiColors.softTrack
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                        ) {
                            val radius = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                color = barTrackColor,
                                cornerRadius = radius,
                            )
                            val fillWidth = size.width * barAnim.value
                            if (fillWidth > 0f) {
                                drawRoundRect(
                                    color = barFillColor,
                                    size = Size(fillWidth, size.height),
                                    cornerRadius = radius,
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = goal.isArchivedCompleted,
                            enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                            exit = fadeOut(tween(150)) + shrinkVertically(tween(150)),
                        ) {
                            Column {
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            PundiIcons.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Selamat! Target celengan ini sudah tercapai.",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2x2 Bento Stats
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatMiniCard(
                            label = "Terkumpul",
                            value = GoalCalculator.formatRupiah(goalStats.collectedAmount),
                            valueColor = pundiColors.deposit,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniCard(
                            label = "Kurang",
                            value = GoalCalculator.formatRupiah(goalStats.remainingAmount),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatMiniCard(
                            label = "Target",
                            value = GoalCalculator.formatRupiah(goal.targetAmount),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniCard(
                            label = "Estimasi",
                            value = goalStats.estimatedLabel,
                            valueColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    val planSummary = if (goal.planAmount > 0L) {
                        val estDate = goalStats.estimatedCompletionEpochDay?.let {
                            " • Perkiraan selesai ${GoalCalculator.formatIndonesianDate(it)}"
                        }.orEmpty()
                        "Rencana: ${GoalCalculator.formatRupiah(goal.planAmount)} ${goal.planFrequency.label}$estDate"
                    } else {
                        "Rencana pengisian rutin belum diatur"
                    }
                    Text(
                        text = planSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            // Setor & Tarik buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            editingTx = null
                            txDialogType = TransactionType.DEPOSIT
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = pundiColors.deposit),
                    ) {
                        Icon(PundiIcons.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Setor")
                    }

                    OutlinedButton(
                        onClick = {
                            editingTx = null
                            txDialogType = TransactionType.WITHDRAW
                        },
                        enabled = goalStats.collectedAmount > 0L,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, pundiColors.withdraw),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = pundiColors.withdraw),
                    ) {
                        Icon(PundiIcons.Minus, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tarik")
                    }
                }
            }

            // Manual archive / reopen action
            item {
                OutlinedButton(
                    onClick = { onToggleCompletedManual(!goal.isArchivedCompleted) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = if (goal.isArchivedCompleted) {
                            "Pindahkan Kembali ke Berlangsung"
                        } else {
                            "Tandai Sudah Tercapai"
                        },
                    )
                }
            }

            // Linked reminders card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, pundiColors.cardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Pengingat Celengan Ini (${reminders.size})",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    editingReminder = null
                                    showReminderDialog = true
                                },
                            ) {
                                Text("+ Tambah")
                            }
                        }

                        if (reminders.isEmpty()) {
                            Text(
                                text = "Belum ada pengingat khusus untuk celengan ini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            reminders.forEach { rem ->
                                HorizontalDivider(color = pundiColors.cardBorder)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            editingReminder = rem
                                            showReminderDialog = true
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ReminderScheduleCalculator.formatTime(rem.hour, rem.minute),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "${rem.title} • ${ReminderScheduleCalculator.formatRepeatDays(rem.repeatDays)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = rem.isEnabled,
                                        onCheckedChange = { onToggleReminder(rem.id, it) },
                                    )
                                    IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                        Icon(
                                            PundiIcons.Trash,
                                            contentDescription = "Hapus Pengingat",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Transaction history header
            item {
                Text(
                    text = "Riwayat Transaksi (${transactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (transactions.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, pundiColors.cardBorder),
                    ) {
                        Text(
                            text = "Belum ada setoran atau penarikan. Tap tombol Setor di atas untuk mulai mencatat.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        )
                    }
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    val isDeposit = tx.type == TransactionType.DEPOSIT
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, pundiColors.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (if (isDeposit) "+" else "-") + GoalCalculator.formatRupiah(tx.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDeposit) pundiColors.deposit else pundiColors.withdraw,
                                )
                                Text(
                                    text = GoalCalculator.formatIndonesianDateLong(tx.dateEpochDay),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (tx.note.isNotBlank()) {
                                    Text(
                                        text = tx.note,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    editingTx = tx
                                    txDialogType = tx.type
                                },
                            ) {
                                Icon(
                                    PundiIcons.Edit,
                                    contentDescription = "Edit Transaksi",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(onClick = { deletingTx = tx }) {
                                Icon(
                                    PundiIcons.Trash,
                                    contentDescription = "Hapus Transaksi",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    val activeTxType = txDialogType
    if (activeTxType != null) {
        val currentTx = editingTx
        val maxWithdraw = if (currentTx != null) {
            val baseWithoutTx = goalStats.collectedAmount -
                if (currentTx.type == TransactionType.DEPOSIT) currentTx.amount else -currentTx.amount
            baseWithoutTx.coerceAtLeast(0L)
        } else {
            goalStats.collectedAmount
        }
        TransactionEditorDialog(
            initialType = activeTxType,
            existingTx = currentTx,
            planAmount = goal.planAmount,
            remainingAmount = goalStats.remainingAmount,
            maxWithdrawableAmount = maxWithdraw,
            onDismiss = {
                txDialogType = null
                editingTx = null
            },
            onConfirm = { type, amount, note, epochDay ->
                onSaveTransaction(currentTx?.id, type, amount, note, epochDay)
                txDialogType = null
                editingTx = null
            },
        )
    }

    if (showReminderDialog) {
        ReminderEditorDialog(
            existing = editingReminder,
            defaultGoalId = goal.id,
            goals = allGoals,
            onDismiss = {
                showReminderDialog = false
                editingReminder = null
            },
            onSave = { goalId, title, msg, hour, minute, days ->
                onSaveReminder(editingReminder, goalId, title, msg, hour, minute, days)
                showReminderDialog = false
                editingReminder = null
            },
        )
    }

    if (showDeleteGoalConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteGoalConfirm = false },
            title = { Text("Hapus Celengan?") },
            text = {
                Text("Celengan \"${goal.name}\" beserta seluruh riwayat transaksi dan pengingatnya akan dihapus permanen.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteGoalConfirm = false
                        onDeleteGoal()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteGoalConfirm = false }) {
                    Text("Batal")
                }
            },
        )
    }

    val txToDelete = deletingTx
    if (txToDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingTx = null },
            title = { Text("Hapus Transaksi?") },
            text = {
                Text("Transaksi sebesar ${GoalCalculator.formatRupiah(txToDelete.amount)} akan dihapus dan saldo celengan dihitung ulang.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        deletingTx = null
                        onDeleteTransaction(txToDelete.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTx = null }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val pundiColors = LocalPundiColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, pundiColors.cardBorder),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = valueColor,
            )
        }
    }
}
