package com.rj.finance.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rj.finance.data.CategoryEntity
import com.rj.finance.data.Expense
import com.rj.finance.data.FallbackCategory
import com.rj.finance.ui.ExpenseViewModel
import com.rj.finance.util.dayLabel
import com.rj.finance.util.formatMoney
import com.rj.finance.util.localDateOf
import com.rj.finance.util.monthLabel
import com.rj.finance.util.yearMonthOf
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

/** A category resolved for display, with a graceful fallback for deleted ones. */
private data class ResolvedCategory(val label: String, val emoji: String, val color: Color)

/**
 * Weekly spending snapshot. Weeks start on Sunday. The comparison is this week's
 * spend so far against last week's spend through the same weekday — comparing a
 * partial week against a full one would always look like a drop early in the week.
 */
private data class WeekStats(
    val thisWeekTotal: Long,
    val lastWeekToDateTotal: Long,
    val avgDailyCents: Long,
    val hasLastWeekBaseline: Boolean
)

private fun computeWeekStats(expenses: List<Expense>, today: LocalDate): WeekStats {
    // DayOfWeek is Mon=1..Sun=7; value % 7 gives days elapsed since the most recent Sunday.
    val daysSinceSunday = (today.dayOfWeek.value % 7).toLong()
    val thisWeekStart = today.minusDays(daysSinceSunday)
    val lastWeekStart = thisWeekStart.minusWeeks(1)
    val lastWeekToDateEnd = today.minusWeeks(1)
    val avgWindowStart = today.minusDays(29) // trailing 30 days, inclusive of today

    var thisWeek = 0L
    var lastWeekToDate = 0L
    var last30 = 0L
    for (e in expenses) {
        val d = localDateOf(e.timestamp)
        if (!d.isBefore(thisWeekStart) && !d.isAfter(today)) thisWeek += e.amountCents
        if (!d.isBefore(lastWeekStart) && !d.isAfter(lastWeekToDateEnd)) lastWeekToDate += e.amountCents
        if (!d.isBefore(avgWindowStart) && !d.isAfter(today)) last30 += e.amountCents
    }
    return WeekStats(
        thisWeekTotal = thisWeek,
        lastWeekToDateTotal = lastWeekToDate,
        avgDailyCents = last30 / 30,
        hasLastWeekBaseline = lastWeekToDate > 0
    )
}

private fun resolve(categoryId: Long, map: Map<Long, CategoryEntity>): ResolvedCategory {
    val c = map[categoryId]
    return if (c != null) ResolvedCategory(c.label, c.emoji, c.color)
    else ResolvedCategory(FallbackCategory.LABEL, FallbackCategory.EMOJI, Color(FallbackCategory.COLOR_ARGB))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: ExpenseViewModel,
    onManageCategories: () -> Unit
) {
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val pickerCategories by viewModel.pickerCategories.collectAsStateWithLifecycle()
    val subcategorySuggestions by viewModel.subcategorySuggestions.collectAsStateWithLifecycle()

    var showSheet by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Expense?>(null) }

    val currentMonth = remember { YearMonth.now() }
    var selectedMonth by remember { mutableStateOf(currentMonth) }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val today = remember { LocalDate.now() }

    val monthExpenses = remember(expenses, selectedMonth) {
        expenses.filter { yearMonthOf(it.timestamp) == selectedMonth }
    }
    val monthTotal = remember(monthExpenses) { monthExpenses.sumOf { it.amountCents } }
    val byCategory = remember(monthExpenses, categoryMap) {
        monthExpenses.groupBy { it.categoryId }
            .map { (id, list) -> resolve(id, categoryMap) to list.sumOf { it.amountCents } }
            .sortedByDescending { it.second }
    }
    val weekStats = remember(expenses, today) { computeWeekStats(expenses, today) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Spend", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = onManageCategories) { Text("Categories") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showSheet = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "summary") {
                MonthSummary(
                    month = selectedMonth,
                    currentYear = today.year,
                    canGoNext = selectedMonth < currentMonth,
                    onPrev = { selectedMonth = selectedMonth.minusMonths(1) },
                    onNext = { if (selectedMonth < currentMonth) selectedMonth = selectedMonth.plusMonths(1) },
                    total = monthTotal,
                    breakdown = byCategory
                )
                Spacer(Modifier.height(8.dp))
            }

            if (expenses.isNotEmpty()) {
                item(key = "week") {
                    WeekSummary(weekStats)
                    Spacer(Modifier.height(8.dp))
                }
            }

            if (monthExpenses.isEmpty()) {
                item(key = "empty") {
                    MonthEmptyHint(monthLabel(selectedMonth, today.year))
                }
            } else {
                val grouped = monthExpenses.groupBy { localDateOf(it.timestamp) }
                grouped.forEach { (date, dayExpenses) ->
                    val dayTotal = dayExpenses.sumOf { it.amountCents }
                    item(key = "header-$date") {
                        DayHeader(label = dayLabel(date, today), total = dayTotal)
                    }
                    items(dayExpenses, key = { it.id }) { expense ->
                        SwipeableExpenseRow(
                            expense = expense,
                            resolved = resolve(expense.categoryId, categoryMap),
                            onClick = { editing = expense; showSheet = true },
                            onDelete = { viewModel.deleteExpense(expense) }
                        )
                    }
                }
            }
        }
    }

    if (showSheet) {
        AddExpenseSheet(
            editing = editing,
            categories = pickerCategories,
            subcategorySuggestions = { id -> subcategorySuggestions[id].orEmpty() },
            onDismiss = { showSheet = false },
            onSave = { cents, categoryId, subcategory, note, timestamp ->
                val current = editing
                if (current == null) {
                    viewModel.addExpense(cents, categoryId, subcategory, note, timestamp)
                } else {
                    viewModel.updateExpense(
                        current.copy(
                            amountCents = cents,
                            categoryId = categoryId,
                            subcategory = subcategory,
                            note = note,
                            timestamp = timestamp
                        )
                    )
                }
                showSheet = false
            },
            onDelete = editing?.let { exp -> { viewModel.deleteExpense(exp); showSheet = false } }
        )
    }
}

@Composable
private fun MonthSummary(
    month: YearMonth,
    currentYear: Int,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    total: Long,
    breakdown: List<Pair<ResolvedCategory, Long>>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(start = 24.dp, end = 12.dp, top = 16.dp, bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Spent",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrev) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = monthLabel(month, currentYear),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                IconButton(onClick = onNext, enabled = canGoNext) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = if (canGoNext) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.3f)
                    )
                }
            }
        }
        Text(
            text = formatMoney(total),
            fontSize = 44.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        if (breakdown.isNotEmpty() && total > 0) {
            Spacer(Modifier.height(16.dp))
            ProportionBar(breakdown = breakdown)
            Spacer(Modifier.height(12.dp))
            breakdown.take(5).forEach { (cat, amount) ->
                CategoryLegendRow(cat, amount, total)
            }
        }
    }
}

@Composable
private fun WeekSummary(stats: WeekStats) {
    val changePct: Int? = if (stats.hasLastWeekBaseline) {
        ((stats.thisWeekTotal - stats.lastWeekToDateTotal) * 100 / stats.lastWeekToDateTotal).toInt()
    } else null
    val up = changePct != null && changePct > 0
    val down = changePct != null && changePct < 0
    val deltaColor = when {
        up -> MaterialTheme.colorScheme.error
        down -> Color(0xFF2E7D32)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "This week",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatMoney(stats.thisWeekTotal),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (changePct != null) {
                val arrow = when { up -> "↑"; down -> "↓"; else -> "→" }
                "$arrow ${abs(changePct)}% vs last week"
            } else {
                "No spending by this point last week"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = deltaColor
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily avg · last 30 days",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatMoney(stats.avgDailyCents),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ProportionBar(breakdown: List<Pair<ResolvedCategory, Long>>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
    ) {
        breakdown.forEach { (cat, amount) ->
            Box(
                modifier = Modifier
                    .weight(amount.toFloat().coerceAtLeast(0.001f))
                    .fillMaxSize()
                    .background(cat.color)
            )
        }
    }
}

@Composable
private fun CategoryLegendRow(cat: ResolvedCategory, amount: Long, total: Long) {
    val pct = if (total > 0) (amount * 100 / total) else 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(cat.color)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = cat.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$pct%",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = formatMoney(amount),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun DayHeader(label: String, total: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = formatMoney(total),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableExpenseRow(
    expense: Expense,
    resolved: ResolvedCategory,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showConfirm by remember { mutableStateOf(false) }
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                showConfirm = true
            }
            // Never auto-dismiss: wait for the confirmation dialog instead.
            false
        }
    )

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Delete expense?") },
            text = { Text("This expense will be permanently removed.") },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("Cancel") }
            }
        )
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.error)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) {
        ExpenseRow(expense, resolved, onClick)
    }
}

@Composable
private fun ExpenseRow(expense: Expense, resolved: ResolvedCategory, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(resolved.color.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = resolved.emoji, fontSize = 20.sp)
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            val sub = expense.subcategory?.takeIf { it.isNotBlank() }
            Text(
                text = if (sub != null) "${resolved.label} · $sub" else resolved.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (expense.note.isNotBlank()) {
                Text(
                    text = expense.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = formatMoney(expense.amountCents),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MonthEmptyHint(monthName: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "💸", fontSize = 48.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Nothing logged in $monthName",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tap Add to log an expense.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
