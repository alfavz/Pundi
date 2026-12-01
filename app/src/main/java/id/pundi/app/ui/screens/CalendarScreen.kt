package id.pundi.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.pundi.app.domain.GoalCalculator
import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.TransactionType
import id.pundi.app.ui.icons.PundiIcons
import id.pundi.app.ui.theme.LocalPundiColors
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    goals: List<GoalWithStats>,
    transactions: List<SavingTransaction>,
    onOpenGoal: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pundiColors = LocalPundiColors.current
    val today = remember { LocalDate.now() }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedEpochDay by remember { mutableLongStateOf(today.toEpochDay()) }

    val goalNames = remember(goals) { goals.associate { it.goal.id to it.goal.name } }

    val txByEpochDay = remember(transactions) {
        transactions.groupBy { it.dateEpochDay }
    }

    val monthTransactions = remember(transactions, currentMonth) {
        val start = currentMonth.atDay(1).toEpochDay()
        val end = currentMonth.atEndOfMonth().toEpochDay()
        transactions.filter { it.dateEpochDay in start..end }
    }
    val monthDepositTotal = remember(monthTransactions) {
        monthTransactions.filter { it.type == TransactionType.DEPOSIT }.sumOf { it.amount }
    }
    val monthWithdrawTotal = remember(monthTransactions) {
        monthTransactions.filter { it.type == TransactionType.WITHDRAW }.sumOf { it.amount }
    }
    val activeSavingDays = remember(monthTransactions) {
        monthTransactions.map { it.dateEpochDay }.distinct().size
    }

    val dayHeaders = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Kalender Tabungan",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Jejak harian setor & tarik celengan",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = {
                    currentMonth = YearMonth.from(today)
                    selectedEpochDay = today.toEpochDay()
                },
            ) {
                Text("Hari Ini")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Month summary strip
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = pundiColors.sageBannerBg,
                    border = BorderStroke(1.dp, pundiColors.cardBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "Setor Bulan Ini",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = GoalCalculator.formatRupiah(monthDepositTotal),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = pundiColors.deposit,
                            )
                        }
                        Column {
                            Text(
                                text = "Tarik",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = GoalCalculator.formatRupiah(monthWithdrawTotal),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = pundiColors.withdraw,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Hari Aktif",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "$activeSavingDays hari",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Calendar card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, pundiColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                                Icon(PundiIcons.ChevronLeft, contentDescription = "Bulan sebelumnya")
                            }
                            Text(
                                text = GoalCalculator.formatIndonesianMonthYear(
                                    currentMonth.year,
                                    currentMonth.monthValue,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                                Icon(PundiIcons.ChevronRight, contentDescription = "Bulan berikutnya")
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            dayHeaders.forEach { day ->
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        val firstDay = currentMonth.atDay(1)
                        val leading = firstDay.dayOfWeek.value - 1
                        val daysCount = currentMonth.lengthOfMonth()
                        val cellsCount = ((leading + daysCount + 6) / 7) * 7

                        Column {
                            for (weekStart in 0 until cellsCount step 7) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    for (col in 0 until 7) {
                                        val cellIndex = weekStart + col
                                        val dayNumber = cellIndex - leading + 1
                                        if (dayNumber in 1..daysCount) {
                                            val date = currentMonth.atDay(dayNumber)
                                            val epochDay = date.toEpochDay()
                                            val dayTxs = txByEpochDay[epochDay].orEmpty()
                                            val hasDeposit = dayTxs.any { it.type == TransactionType.DEPOSIT }
                                            val hasWithdraw = dayTxs.any { it.type == TransactionType.WITHDRAW }
                                            val isSelected = epochDay == selectedEpochDay
                                            val isToday = epochDay == today.toEpochDay()

                                            val cellBg = when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                isToday -> MaterialTheme.colorScheme.primaryContainer
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                            val cellTextColor = when {
                                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                                isToday -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(cellBg)
                                                    .clickable { selectedEpochDay = epochDay },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = "$dayNumber",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                        color = cellTextColor,
                                                    )
                                                    if (hasDeposit || hasWithdraw) {
                                                        Spacer(Modifier.height(2.dp))
                                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                            if (hasDeposit) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (isSelected) MaterialTheme.colorScheme.onPrimary else pundiColors.deposit
                                                                        ),
                                                                )
                                                            }
                                                            if (hasWithdraw) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (isSelected) MaterialTheme.colorScheme.onPrimary else pundiColors.withdraw
                                                                        ),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Spacer(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f),
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }

            // Selected date transactions header + list
            item {
                Text(
                    text = GoalCalculator.formatIndonesianDateLong(selectedEpochDay),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            val dayTxs = txByEpochDay[selectedEpochDay].orEmpty()
            if (dayTxs.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, pundiColors.cardBorder),
                    ) {
                        Text(
                            text = "Tidak ada aktivitas menabung pada tanggal ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        )
                    }
                }
            } else {
                items(dayTxs, key = { it.id }) { tx ->
                    val isDeposit = tx.type == TransactionType.DEPOSIT
                    Surface(
                        onClick = { onOpenGoal(tx.goalId) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, pundiColors.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = goalNames[tx.goalId] ?: "Celengan",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (tx.note.isNotBlank()) {
                                    Text(
                                        text = tx.note,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = (if (isDeposit) "+" else "-") + GoalCalculator.formatRupiah(tx.amount),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = if (isDeposit) pundiColors.deposit else pundiColors.withdraw,
                            )
                        }
                    }
                }
            }
        }
    }
}
