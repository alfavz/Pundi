package id.pundi.app.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.pundi.app.data.ImageStorage
import id.pundi.app.domain.GoalCalculator
import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.PresetIcon
import id.pundi.app.model.PresetTint
import id.pundi.app.model.ReminderItem
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.TransactionType
import id.pundi.app.ui.icons.PundiIcons
import id.pundi.app.ui.theme.LocalPundiColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun CircularProgressRing(
    progress: Float,
    percent: Int,
    size: Dp = 56.dp,
    strokeWidth: Dp = 5.dp,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = LocalPundiColors.current.softTrack,
    animateOnChange: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val target = progress.coerceIn(0f, 1f)
    val animatedSweep = if (animateOnChange) {
        val anim = remember { Animatable(target) }
        LaunchedEffect(target) {
            if (anim.value != target) {
                anim.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                )
            }
        }
        anim
    } else {
        null
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            val fraction = animatedSweep?.value ?: target
            val sweep = fraction * 360f
            if (sweep > 0f) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun GoalBannerVisual(
    imagePath: String?,
    presetIcon: PresetIcon,
    presetTint: PresetTint,
    imageStorage: ImageStorage,
    modifier: Modifier = Modifier,
    iconSize: Dp = 44.dp,
) {
    val pundiColors = LocalPundiColors.current
    val initialBitmap = remember(imagePath) { imageStorage.getCachedBitmap(imagePath) }
    val bitmap by produceState(initialValue = initialBitmap, imagePath) {
        if (value == null && !imagePath.isNullOrBlank()) {
            value = withContext(Dispatchers.IO) { imageStorage.loadBitmap(imagePath) }
        }
    }
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }

    val containerColor = pundiColors.presetContainerColor(presetTint)
    val contentColor = pundiColors.presetContentColor(presetTint)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = presetIcon.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = PundiIcons.forPreset(presetIcon),
                contentDescription = presetIcon.label,
                tint = contentColor,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

fun sanitizeRupiahInput(raw: String): String =
    raw.filter { it.isDigit() }.trimStart('0').take(13)

object RupiahVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val len = raw.length
        if (len <= 3) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val firstGroupLen = ((len - 1) % 3) + 1
        val formatted = buildString(len + (len - 1) / 3) {
            for (i in 0 until len) {
                if (i >= firstGroupLen && (i - firstGroupLen) % 3 == 0) {
                    append('.')
                }
                append(raw[i])
            }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, len)
                if (clamped <= firstGroupLen) return clamped
                return clamped + (clamped - firstGroupLen - 1) / 3 + 1
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                if (clamped <= firstGroupLen) return clamped
                return clamped - (1 + (clamped - firstGroupLen - 1) / 4)
            }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorDialog(
    initialType: TransactionType,
    existingTx: SavingTransaction?,
    planAmount: Long,
    remainingAmount: Long,
    maxWithdrawableAmount: Long,
    onDismiss: () -> Unit,
    onConfirm: (type: TransactionType, amount: Long, note: String, epochDay: Long) -> Unit,
) {
    var txType by remember { mutableStateOf(existingTx?.type ?: initialType) }
    var amountDigits by remember { mutableStateOf(existingTx?.amount?.toString() ?: "") }
    var note by remember { mutableStateOf(existingTx?.note ?: "") }
    var epochDay by remember {
        mutableLongStateOf(existingTx?.dateEpochDay ?: LocalDate.now().toEpochDay())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val quickAmounts = remember(planAmount, remainingAmount, txType) {
        buildList {
            if (txType == TransactionType.DEPOSIT && planAmount > 0L) add(planAmount)
            addAll(listOf(10_000L, 20_000L, 50_000L, 100_000L))
            if (txType == TransactionType.DEPOSIT && remainingAmount > 0L) add(remainingAmount)
        }.distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when {
                    existingTx != null -> "Edit Transaksi"
                    txType == TransactionType.DEPOSIT -> "Setor ke Celengan"
                    else -> "Tarik dari Celengan"
                },
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TransactionType.entries.forEach { option ->
                        val selected = txType == option
                        FilterChip(
                            selected = selected,
                            onClick = {
                                txType = option
                                errorText = null
                            },
                            label = { Text(option.label) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                OutlinedTextField(
                    value = amountDigits,
                    onValueChange = { raw ->
                        amountDigits = sanitizeRupiahInput(raw)
                        errorText = null
                    },
                    label = { Text("Nominal (Rp)") },
                    prefix = { Text("Rp") },
                    singleLine = true,
                    visualTransformation = RupiahVisualTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickAmounts.forEach { preset ->
                        val label = if (txType == TransactionType.DEPOSIT && preset == remainingAmount) {
                            "Lunasi (${GoalCalculator.formatRupiah(preset)})"
                        } else {
                            GoalCalculator.formatRupiah(preset)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.clickable {
                                amountDigits = preset.toString()
                                errorText = null
                            },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(
                        imageVector = PundiIcons.Calendar,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Tanggal: ${GoalCalculator.formatIndonesianDateLong(epochDay)}")
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(120) },
                    label = { Text("Catatan (opsional)") },
                    placeholder = { Text("Misal: Uang kembalian jajan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            val colors = LocalPundiColors.current
            Button(
                onClick = {
                    val parsed = amountDigits.toLongOrNull() ?: 0L
                    if (parsed <= 0L) {
                        errorText = "Masukkan nominal lebih dari Rp0."
                        return@Button
                    }
                    if (txType == TransactionType.WITHDRAW && parsed > maxWithdrawableAmount) {
                        errorText = "Maksimal tarik ${GoalCalculator.formatRupiah(maxWithdrawableAmount)}."
                        return@Button
                    }
                    onConfirm(txType, parsed, note.trim(), epochDay)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (txType == TransactionType.DEPOSIT) colors.deposit else colors.withdraw,
                ),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )

    if (showDatePicker) {
        val initialMillis = LocalDate.ofEpochDay(epochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val dateState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = dateState.selectedDateMillis
                        if (selected != null) {
                            epochDay = Instant.ofEpochMilli(selected)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal")
                }
            },
        ) {
            DatePicker(state = dateState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderEditorDialog(
    existing: ReminderItem?,
    defaultGoalId: String?,
    goals: List<GoalWithStats>,
    onDismiss: () -> Unit,
    onSave: (
        goalId: String?,
        title: String,
        message: String,
        hour: Int,
        minute: Int,
        repeatDays: Set<Int>,
    ) -> Unit,
) {
    var selectedGoalId by remember { mutableStateOf(existing?.goalId ?: defaultGoalId) }
    var goalMenuExpanded by remember { mutableStateOf(false) }

    val initialGoalName = goals.firstOrNull { it.goal.id == selectedGoalId }?.goal?.name
    var title by remember {
        mutableStateOf(
            existing?.title ?: if (initialGoalName != null) {
                "Waktunya Nabung: $initialGoalName"
            } else {
                "Waktunya Sisihkan Tabungan"
            }
        )
    }
    var message by remember {
        mutableStateOf(
            existing?.message ?: "Jangan lupa catat setoran celenganmu hari ini di Pundi."
        )
    }
    var repeatDays by remember {
        mutableStateOf(
            if (existing == null || existing.repeatDays.isEmpty()) {
                setOf(1, 2, 3, 4, 5, 6, 7)
            } else {
                existing.repeatDays
            }
        )
    }
    val timeState = rememberTimePickerState(
        initialHour = existing?.hour ?: 19,
        initialMinute = existing?.minute ?: 0,
        is24Hour = true,
    )

    val dayChips = listOf(
        1 to "Sen",
        2 to "Sel",
        3 to "Rab",
        4 to "Kam",
        5 to "Jum",
        6 to "Sab",
        7 to "Min",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Tambah Pengingat" else "Edit Pengingat",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timeState)
                }

                Box {
                    val goalLabel = goals.firstOrNull { it.goal.id == selectedGoalId }?.goal?.name
                        ?: "Umum (Semua Celengan)"
                    OutlinedButton(
                        onClick = { goalMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "Target: $goalLabel",
                            modifier = Modifier.weight(1f),
                        )
                        Icon(PundiIcons.ChevronDown, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = goalMenuExpanded,
                        onDismissRequest = { goalMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Umum (Semua Celengan)") },
                            onClick = {
                                selectedGoalId = null
                                goalMenuExpanded = false
                            },
                        )
                        goals.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.goal.name) },
                                onClick = {
                                    selectedGoalId = item.goal.id
                                    if (existing == null) {
                                        title = "Waktunya Nabung: ${item.goal.name}"
                                    }
                                    goalMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                Text(
                    text = "Ulangi pada hari",
                    style = MaterialTheme.typography.labelLarge,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    dayChips.forEach { (dayNum, label) ->
                        val active = dayNum in repeatDays
                        FilterChip(
                            selected = active,
                            onClick = {
                                repeatDays = if (active && repeatDays.size > 1) {
                                    repeatDays - dayNum
                                } else {
                                    repeatDays + dayNum
                                }
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Judul Notifikasi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(140) },
                    label = { Text("Pesan Notifikasi") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim().ifEmpty { "Waktunya Menabung" }
                    val cleanMsg = message.trim().ifEmpty { "Catat setoranmu hari ini di Pundi." }
                    val normalizedDays = if (repeatDays.size == 7) emptySet() else repeatDays
                    onSave(
                        selectedGoalId,
                        cleanTitle,
                        cleanMsg,
                        timeState.hour,
                        timeState.minute,
                        normalizedDays,
                    )
                },
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}
