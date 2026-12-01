package id.pundi.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.pundi.app.data.ImageStorage
import id.pundi.app.data.SavedImage
import id.pundi.app.domain.GoalCalculator
import id.pundi.app.model.Goal
import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.PlanFrequency
import id.pundi.app.model.PresetIcon
import id.pundi.app.model.PresetTint
import id.pundi.app.ui.components.GoalBannerVisual
import id.pundi.app.ui.components.RupiahVisualTransformation
import id.pundi.app.ui.components.sanitizeRupiahInput
import id.pundi.app.ui.icons.PundiIcons
import id.pundi.app.ui.theme.LocalPundiColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalFormScreen(
    existingGoal: GoalWithStats?,
    imageStorage: ImageStorage,
    onBeforePhotoPicker: () -> Unit,
    onImportImage: suspend (android.net.Uri) -> SavedImage?,
    onSave: (Goal) -> Unit,
    onBack: () -> Unit,
    newGoalId: () -> String,
) {
    val scope = rememberCoroutineScope()
    val pundiColors = LocalPundiColors.current

    var name by remember { mutableStateOf(existingGoal?.goal?.name ?: "") }
    var targetDigits by remember {
        mutableStateOf(existingGoal?.goal?.targetAmount?.toString() ?: "")
    }
    var planDigits by remember {
        mutableStateOf(existingGoal?.goal?.planAmount?.takeIf { it > 0L }?.toString() ?: "")
    }
    var planFrequency by remember {
        mutableStateOf(existingGoal?.goal?.planFrequency ?: PlanFrequency.DAILY)
    }
    var imagePath by remember { mutableStateOf(existingGoal?.goal?.imagePath) }
    var imageHash by remember { mutableStateOf(existingGoal?.goal?.imageHash) }
    var presetIcon by remember {
        mutableStateOf(existingGoal?.goal?.presetIcon ?: PresetIcon.PIGGY)
    }
    var presetTint by remember {
        mutableStateOf(existingGoal?.goal?.presetTint ?: PresetTint.SAGE)
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onImportImage(uri)
                if (saved != null) {
                    imagePath = saved.path
                    imageHash = saved.hash
                }
            }
        }
    }

    val parsedTarget = targetDigits.toLongOrNull() ?: 0L
    val parsedPlan = planDigits.toLongOrNull() ?: 0L
    val currentCollected = existingGoal?.collectedAmount ?: 0L
    val previewRemaining = (parsedTarget - currentCollected).coerceAtLeast(0L)
    val previewEstimate = GoalCalculator.estimateRemainingLabel(
        remaining = previewRemaining,
        planAmount = parsedPlan,
        frequency = planFrequency,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingGoal == null) "Tambah Celengan" else "Edit Celengan",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Visual preview & image picker
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, pundiColors.cardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GoalBannerVisual(
                        imagePath = imagePath,
                        presetIcon = presetIcon,
                        presetTint = presetTint,
                        imageStorage = imageStorage,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        iconSize = 56.dp,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                onBeforePhotoPicker()
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(
                                PundiIcons.ImagePicker,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (imagePath == null) "Pilih Foto" else "Ganti Foto")
                        }
                        if (imagePath != null) {
                            TextButton(
                                onClick = {
                                    imagePath = null
                                    imageHash = null
                                },
                            ) {
                                Text("Pakai Ikon")
                            }
                        }
                    }

                    if (imagePath == null) {
                        Text(
                            text = "Ikon & Nuansa Warna",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PresetIcon.entries.forEach { iconOption ->
                                val selected = presetIcon == iconOption
                                Surface(
                                    onClick = { presetIcon = iconOption },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else pundiColors.cardBorder,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = PundiIcons.forPreset(iconOption),
                                        contentDescription = iconOption.label,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .size(22.dp),
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PresetTint.entries.forEach { tint ->
                                val selected = presetTint == tint
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(pundiColors.presetContainerColor(tint))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else pundiColors.cardBorder,
                                            shape = CircleShape,
                                        )
                                        .clickable { presetTint = tint },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            PundiIcons.Check,
                                            contentDescription = tint.label,
                                            tint = pundiColors.presetContentColor(tint),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Form fields
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, pundiColors.cardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it.take(60)
                            errorMessage = null
                        },
                        label = { Text("Nama Tabungan") },
                        placeholder = { Text("Misal: Kamera Canon EOS / Dana Darurat") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = targetDigits,
                        onValueChange = { raw ->
                            targetDigits = sanitizeRupiahInput(raw)
                            errorMessage = null
                        },
                        label = { Text("Target Tabungan (Rp)") },
                        prefix = { Text("Rp") },
                        singleLine = true,
                        visualTransformation = RupiahVisualTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        text = "Rencana Pengisian",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlanFrequency.entries.forEach { freq ->
                            FilterChip(
                                selected = planFrequency == freq,
                                onClick = { planFrequency = freq },
                                label = { Text(freq.label) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = planDigits,
                        onValueChange = { raw ->
                            planDigits = sanitizeRupiahInput(raw)
                        },
                        label = { Text("Nominal Pengisian (${planFrequency.label})") },
                        prefix = { Text("Rp") },
                        singleLine = true,
                        visualTransformation = RupiahVisualTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (parsedTarget > 0L) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = pundiColors.sageBannerBg,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = "Estimasi Tercapai: $previewEstimate",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                val estDate = GoalCalculator.estimateTargetDate(
                                    remaining = previewRemaining,
                                    planAmount = parsedPlan,
                                    frequency = planFrequency,
                                )
                                if (estDate != null && previewRemaining > 0L) {
                                    Text(
                                        text = "Perkiraan selesai pada ${GoalCalculator.formatIndonesianDateLong(estDate.toEpochDay())}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        errorMessage = "Nama tabungan tidak boleh kosong."
                        return@Button
                    }
                    if (parsedTarget <= 0L) {
                        errorMessage = "Target tabungan harus lebih dari Rp0."
                        return@Button
                    }
                    val goal = Goal(
                        id = existingGoal?.goal?.id ?: newGoalId(),
                        name = trimmed,
                        targetAmount = parsedTarget,
                        planAmount = parsedPlan,
                        planFrequency = planFrequency,
                        imagePath = imagePath,
                        imageHash = imageHash,
                        presetIcon = presetIcon,
                        presetTint = presetTint,
                        createdAt = existingGoal?.goal?.createdAt ?: System.currentTimeMillis(),
                        completedAt = existingGoal?.goal?.completedAt,
                        isArchivedCompleted = existingGoal?.goal?.isArchivedCompleted ?: false,
                    )
                    onSave(goal)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = if (existingGoal == null) "Simpan Celengan" else "Simpan Perubahan",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}
