package id.pundi.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.pundi.app.data.ImageStorage
import id.pundi.app.domain.GamificationCalculator
import id.pundi.app.domain.GoalCalculator
import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.SortDirection
import id.pundi.app.model.SortField
import id.pundi.app.ui.components.CircularProgressRing
import id.pundi.app.ui.components.GoalBannerVisual
import id.pundi.app.ui.icons.PundiIcons
import id.pundi.app.ui.theme.LocalPundiColors
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    goals: List<GoalWithStats>,
    transactions: List<SavingTransaction>,
    sortField: SortField,
    sortDirection: SortDirection,
    imageStorage: ImageStorage,
    onSelectSortField: (SortField) -> Unit,
    onSelectSortDirection: (SortDirection) -> Unit,
    onOpenGoal: (String) -> Unit,
    onQuickDeposit: (GoalWithStats) -> Unit,
    onCreateGoal: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()
    val selectedTab = pagerState.currentPage
    var sortFieldMenuOpen by remember { mutableStateOf(false) }
    var sortDirMenuOpen by remember { mutableStateOf(false) }

    val ongoingGoals = remember(goals, sortField, sortDirection) {
        GoalCalculator.sortGoals(
            goals.filter { !it.goal.isArchivedCompleted },
            sortField,
            sortDirection,
        )
    }
    val completedGoals = remember(goals, sortField, sortDirection) {
        GoalCalculator.sortGoals(
            goals.filter { it.goal.isArchivedCompleted },
            sortField,
            sortDirection,
        )
    }
    val totalCollected = remember(goals) { goals.sumOf { it.collectedAmount } }
    val pundiColors = LocalPundiColors.current
    val gamification = remember(goals, transactions) {
        GamificationCalculator.compute(goals, transactions, LocalDate.now().toEpochDay())
    }
    var badgesExpanded by remember { mutableStateOf(false) }

    val ongoingListState = rememberLazyListState()
    val completedListState = rememberLazyListState()
    val isFabExpanded by remember {
        derivedStateOf {
            val activeState = if (pagerState.currentPage == 0) ongoingListState else completedListState
            activeState.firstVisibleItemIndex == 0 && activeState.firstVisibleItemScrollOffset < 60
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateGoal,
                expanded = isFabExpanded,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                icon = {
                    Icon(PundiIcons.Plus, contentDescription = null, modifier = Modifier.size(20.dp))
                },
                text = { Text("Tambah Celengan", fontWeight = FontWeight.SemiBold) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pundi",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Catatan celengan offline",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, pundiColors.cardBorder),
                ) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = PundiIcons.Settings,
                            contentDescription = "Pengaturan",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Editorial summary strip
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = pundiColors.sageBannerBg,
                border = BorderStroke(1.dp, pundiColors.cardBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TOTAL TABUNGAN TERKUMPUL",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = GoalCalculator.formatRupiah(totalCollected),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${ongoingGoals.size} Berlangsung",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${completedGoals.size} Tercapai",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Compact Warm Gold gamification strip (tap to expand badges)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { badgesExpanded = !badgesExpanded },
                shape = RoundedCornerShape(14.dp),
                color = pundiColors.warmGoldSoft,
                border = BorderStroke(1.dp, pundiColors.warmGold.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lv.${gamification.level} · ${gamification.levelTitle}",
                                style = MaterialTheme.typography.labelLarge,
                                color = pundiColors.warmGold,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${gamification.streakDays} Hari Beruntun · ${gamification.xp} XP",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, pundiColors.warmGold.copy(alpha = 0.4f)),
                        ) {
                            val unlocked = gamification.badges.count { it.unlocked }
                            Text(
                                text = "$unlocked/${gamification.badges.size} Lencana",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = pundiColors.warmGold,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { gamification.levelProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = pundiColors.warmGold,
                        trackColor = pundiColors.warmGold.copy(alpha = 0.2f),
                    )
                    AnimatedVisibility(visible = badgesExpanded) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            gamification.badges.forEach { badge ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (badge.unlocked) {
                                        pundiColors.warmGold.copy(alpha = 0.18f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (badge.unlocked) pundiColors.warmGold else pundiColors.cardBorder,
                                    ),
                                ) {
                                    Text(
                                        text = badge.title,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (badge.unlocked) {
                                            pundiColors.warmGold
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = if (badge.unlocked) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Tabs: Berlangsung | Tercapai
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        height = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                divider = {
                    HorizontalDivider(color = pundiColors.cardBorder)
                },
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                    text = {
                        Text(
                            text = "Berlangsung (${ongoingGoals.size})",
                            fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                    text = {
                        Text(
                            text = "Tercapai (${completedGoals.size})",
                            fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    },
                )
            }

            // 2 Filter buttons: SortField dropdown + SortDirection dropdown
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.weight(1.35f)) {
                    FilterDropdownButton(
                        icon = PundiIcons.Sort,
                        label = sortField.label,
                        onClick = { sortFieldMenuOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DropdownMenu(
                        expanded = sortFieldMenuOpen,
                        onDismissRequest = { sortFieldMenuOpen = false },
                    ) {
                        SortField.entries.forEach { field ->
                            DropdownMenuItem(
                                text = { Text(field.label) },
                                trailingIcon = {
                                    if (field == sortField) {
                                        Icon(
                                            PundiIcons.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                },
                                onClick = {
                                    onSelectSortField(field)
                                    sortFieldMenuOpen = false
                                },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    FilterDropdownButton(
                        icon = if (sortDirection == SortDirection.ASC) PundiIcons.ArrowUp else PundiIcons.ArrowDown,
                        label = sortDirection.label,
                        onClick = { sortDirMenuOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DropdownMenu(
                        expanded = sortDirMenuOpen,
                        onDismissRequest = { sortDirMenuOpen = false },
                    ) {
                        SortDirection.entries.forEach { dir ->
                            DropdownMenuItem(
                                text = { Text(dir.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (dir == SortDirection.ASC) PundiIcons.ArrowUp else PundiIcons.ArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                trailingIcon = {
                                    if (dir == sortDirection) {
                                        Icon(
                                            PundiIcons.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                },
                                onClick = {
                                    onSelectSortDirection(dir)
                                    sortDirMenuOpen = false
                                },
                            )
                        }
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { tab ->
                val tabGoals = if (tab == 0) ongoingGoals else completedGoals
                val activeListState = if (tab == 0) ongoingListState else completedListState
                if (tabGoals.isEmpty()) {
                    EmptyGoalsState(
                        isCompletedTab = tab == 1,
                        onCreateGoal = onCreateGoal,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LazyColumn(
                        state = activeListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(tabGoals, key = { it.goal.id }) { item ->
                            GoalCard(
                                item = item,
                                imageStorage = imageStorage,
                                onClick = { onOpenGoal(item.goal.id) },
                                onQuickDeposit = { onQuickDeposit(item) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterDropdownButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pundiColors = LocalPundiColors.current
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, pundiColors.cardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = PundiIcons.ChevronDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun GoalCard(
    item: GoalWithStats,
    imageStorage: ImageStorage,
    onClick: () -> Unit,
    onQuickDeposit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pundiColors = LocalPundiColors.current
    val goal = item.goal

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, pundiColors.cardBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = goal.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (item.activeReminderCount > 0) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = PundiIcons.Bell,
                                contentDescription = "Pengingat aktif",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            if (item.activeReminderCount > 1) {
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "${item.activeReminderCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            GoalBannerVisual(
                imagePath = goal.imagePath,
                presetIcon = goal.presetIcon,
                presetTint = goal.presetTint,
                imageStorage = imageStorage,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                iconSize = 52.dp,
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = GoalCalculator.formatRupiah(goal.targetAmount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Terkumpul ${GoalCalculator.formatRupiah(item.collectedAmount)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = if (goal.planAmount > 0L) {
                            "${GoalCalculator.formatRupiah(goal.planAmount)} ${goal.planFrequency.label}"
                        } else {
                            "Tanpa target setoran rutin"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.width(12.dp))

                CircularProgressRing(
                    progress = item.progressFraction,
                    percent = item.progressPercent,
                    size = 58.dp,
                    strokeWidth = 5.5.dp,
                    activeColor = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = pundiColors.cardBorder)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.estimatedLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (!goal.isArchivedCompleted) {
                    Surface(
                        onClick = onQuickDeposit,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = PundiIcons.Plus,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Setor",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyGoalsState(
    isCompletedTab: Boolean,
    onCreateGoal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pundiColors = LocalPundiColors.current
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, pundiColors.cardBorder),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = PundiIcons.Piggy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (isCompletedTab) {
                        "Belum ada celengan yang tercapai"
                    } else {
                        "Mulai celengan pertamamu"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isCompletedTab) {
                        "Target yang sudah 100% penuh otomatis pindah ke sini."
                    } else {
                        "Catat target impian, atur rencana setor, dan pantau progresnya tiap hari."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!isCompletedTab) {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onCreateGoal),
                    ) {
                        Text(
                            text = "+ Tambah Celengan",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}
