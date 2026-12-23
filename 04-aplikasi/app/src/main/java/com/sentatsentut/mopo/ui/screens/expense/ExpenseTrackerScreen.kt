package com.sentatsentut.mopo.ui.screens.expense

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentatsentut.mopo.data.local.entity.FoodExpenseEntity
import com.sentatsentut.mopo.domain.model.ExpensePeriod
import com.sentatsentut.mopo.domain.model.ExpensePrefill
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.domain.util.InputValidators
import com.sentatsentut.mopo.ui.components.CategoryBadge
import com.sentatsentut.mopo.ui.components.EmptyStateBox
import com.sentatsentut.mopo.ui.components.ExpenseFormSheet
import com.sentatsentut.mopo.ui.components.MopoConfirmDialog
import com.sentatsentut.mopo.ui.components.foodCategoryIcon
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings
import com.sentatsentut.mopo.ui.theme.LocalMopoColors
import kotlinx.coroutines.launch

@Composable
fun ExpenseTrackerScreen(
    viewModel: ExpenseViewModel,
    pendingPrefill: ExpensePrefill?,
    onPrefillConsumed: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalMopoStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pendingPrefill) {
        if (pendingPrefill != null) {
            viewModel.openAddForm(pendingPrefill)
            onPrefillConsumed()
        }
    }

    ExpenseTrackerScreenContent(
        uiState = state,
        snackbarHostState = snackbarHostState,
        onSelectPeriod = viewModel::selectPeriod,
        onNavigatePeriod = viewModel::navigatePeriod,
        onOpenAddForm = { viewModel.openAddForm() },
        onOpenEditForm = viewModel::openEditForm,
        onDismissForm = viewModel::dismissForm,
        onPlaceQueryChanged = viewModel::onPlaceQueryChanged,
        onSaveExpense = { editId, amountIdr, foodName, restaurantId, restaurantName, category, source, historyId, notes, eatenAt ->
            viewModel.saveExpense(
                editId = editId,
                amountIdr = amountIdr,
                foodName = foodName,
                restaurantId = restaurantId,
                restaurantName = restaurantName,
                category = category,
                source = source,
                decisionHistoryId = historyId,
                notes = notes,
                eatenAt = eatenAt
            ) { wasEdit, err ->
                if (err == null) {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (wasEdit) strings.snackExpenseUpdated else strings.snackExpenseSaved
                        )
                    }
                }
            }
        },
        onDeleteExpense = { expenseId ->
            viewModel.deleteExpense(expenseId) {
                scope.launch {
                    snackbarHostState.showSnackbar(strings.snackExpenseDeleted)
                }
            }
        },
        onUpdateBudgets = { daily, monthly, onResult ->
            viewModel.updateBudgets(daily, monthly) { err ->
                onResult(err)
                if (err == null) {
                    scope.launch {
                        snackbarHostState.showSnackbar(strings.snackProfileSaved)
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExpenseTrackerScreenContent(
    uiState: ExpenseTrackerUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onSelectPeriod: (ExpensePeriod) -> Unit = {},
    onNavigatePeriod: (Int) -> Unit = {},
    onOpenAddForm: () -> Unit = {},
    onOpenEditForm: (FoodExpenseEntity) -> Unit = {},
    onDismissForm: () -> Unit = {},
    onPlaceQueryChanged: (String) -> Unit = {},
    onSaveExpense: (
        editId: Long?,
        amountIdr: Long?,
        foodName: String,
        restaurantId: String?,
        restaurantName: String?,
        category: FoodCategory,
        source: ExpenseSource,
        decisionHistoryId: Long?,
        notes: String?,
        eatenAt: Long
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onDeleteExpense: (Long) -> Unit = {},
    onUpdateBudgets: (Long?, Long?, (ValidationError?) -> Unit) -> Unit = { _, _, cb -> cb(null) }
) {
    val strings = LocalMopoStrings.current
    val lang = strings.language
    val extended = LocalMopoColors.current

    var pendingDeleteExpense by remember { mutableStateOf<FoodExpenseEntity?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }

    val limit = uiState.activeBudgetLimitIdr
    val total = uiState.totalSpentIdr
    val ratio = if (limit > 0L) total.toFloat() / limit.toFloat() else 0f
    val pctInt = (ratio * 100f).toInt().coerceAtLeast(0)
    val progressBarFraction = ratio.coerceIn(0f, 1f)

    val (statusBg, statusFg, statusIcon, statusMessage) = when {
        ratio >= 1f -> Quad(
            extended.budgetOverBg,
            extended.budgetOverFg,
            Icons.Rounded.ErrorOutline,
            "${strings.statusOverPrefix} ${Formatters.formatRupiah(total - limit, lang)}"
        )
        ratio >= 0.75f -> Quad(
            extended.budgetWarnBg,
            extended.budgetWarnFg,
            Icons.Rounded.WarningAmber,
            strings.statusWarning
        )
        else -> Quad(
            extended.budgetSafeBg,
            extended.budgetSafeFg,
            Icons.Rounded.CheckCircle,
            strings.statusSafe
        )
    }

    val totalLabel = when (uiState.period) {
        ExpensePeriod.DAILY -> strings.totalDailyLabel
        ExpensePeriod.WEEKLY -> strings.totalWeeklyLabel
        ExpensePeriod.MONTHLY -> strings.totalMonthlyLabel
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.expenseTitle) },
                actions = {
                    TextButton(onClick = { showBudgetDialog = true }) {
                        Text(strings.expenseEditBudget)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenAddForm,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(strings.fabAddExpense) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Segmented Period Selector
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val options = listOf(
                        ExpensePeriod.DAILY to strings.periodDaily,
                        ExpensePeriod.WEEKLY to strings.periodWeekly,
                        ExpensePeriod.MONTHLY to strings.periodMonthly
                    )
                    options.forEachIndexed { idx, (period, label) ->
                        SegmentedButton(
                            selected = uiState.period == period,
                            onClick = { onSelectPeriod(period) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = options.size)
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            // Date Range Navigator
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onNavigatePeriod(-1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous")
                    }
                    Text(
                        text = Formatters.formatPeriodLabel(uiState.period, uiState.anchorDate, lang),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { onNavigatePeriod(1) },
                        enabled = uiState.canNavigateForward
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next")
                    }
                }
            }

            // Budget Summary Card with Adaptive Progress Bar
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = totalLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = statusBg,
                                contentColor = statusFg,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "$pctInt%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = Formatters.formatRupiah(total, lang),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        LinearProgressIndicator(
                            progress = { progressBarFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = statusFg,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${strings.limitLabel}: ${Formatters.formatRupiah(limit, lang)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val remText = if (total <= limit) {
                                "${strings.leftLabel}: ${Formatters.formatRupiah(limit - total, lang)}"
                            } else {
                                "-${Formatters.formatRupiah(total - limit, lang)}"
                            }
                            Text(
                                text = remText,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (total <= limit) MaterialTheme.colorScheme.onSurfaceVariant else statusFg
                            )
                        }

                        Surface(
                            color = statusBg,
                            contentColor = statusFg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = statusMessage,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Category Breakdown Card
            if (uiState.categoryBreakdown.isNotEmpty()) {
                item {
                    ElevatedCard(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.categoryBreakdownTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            uiState.categoryBreakdown.forEach { catRow ->
                                val frac = if (total > 0L) {
                                    (catRow.totalIdr.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                val pct = (frac * 100f).toInt()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryBadge(category = catRow.category)
                                        Text(
                                            text = "${Formatters.formatRupiah(catRow.totalIdr, lang)} (${catRow.txCount}x • $pct%)",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Transaction List Header
            item {
                Text(
                    text = "${strings.expenseListTitle} (${uiState.expenses.size} ${strings.entriesUnit})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (uiState.expenses.isEmpty()) {
                item {
                    EmptyStateBox(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = strings.emptyExpenseTitle,
                        description = strings.emptyExpenseDesc,
                        primaryActionLabel = strings.emptyExpenseCta,
                        onPrimaryAction = onOpenAddForm
                    )
                }
            } else {
                items(uiState.expenses, key = { it.id }) { expense ->
                    val (catBg, catFg) = extended.categoryColors(expense.category)
                    ElevatedCard(
                        onClick = { onOpenEditForm(expense) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(catBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = foodCategoryIcon(expense.category),
                                    contentDescription = null,
                                    tint = catFg,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = expense.foodName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    )
                                    Text(
                                        text = Formatters.formatRupiah(expense.amountIdr, lang),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                expense.restaurantName?.takeIf { it.isNotBlank() }?.let { place ->
                                    Text(
                                        text = place,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.height(5.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = strings.sourceLabel(expense.source),
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = Formatters.formatDateTimeShort(expense.eatenAt, lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(
                                        onClick = { pendingDeleteExpense = expense },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.actionDelete,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                expense.notes?.takeIf { it.isNotBlank() }?.let { note ->
                                    Text(
                                        text = "\"$note\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Expense Modal Sheet
    val formPrefill = uiState.activeFormPrefill
    if (formPrefill != null) {
        ExpenseFormSheet(
            prefill = formPrefill,
            suggestions = uiState.placeSuggestions,
            onPlaceQueryChanged = onPlaceQueryChanged,
            onSave = onSaveExpense,
            onDelete = onDeleteExpense,
            onDismiss = onDismissForm
        )
    }

    // Delete Expense Confirmation Dialog
    val toDelete = pendingDeleteExpense
    if (toDelete != null) {
        MopoConfirmDialog(
            title = strings.dialogDeleteExpenseTitle,
            message = "\"${toDelete.foodName}\" (${Formatters.formatRupiah(toDelete.amountIdr, lang)}) — ${strings.dialogDeleteExpenseMsg}",
            confirmLabel = strings.actionDelete,
            dismissLabel = strings.actionCancel,
            isDanger = true,
            onConfirm = {
                pendingDeleteExpense = null
                onDeleteExpense(toDelete.id)
            },
            onDismiss = { pendingDeleteExpense = null }
        )
    }

    // Quick Edit Budget Dialog
    if (showBudgetDialog) {
        QuickBudgetDialog(
            initialDaily = uiState.dailyBudgetIdr,
            initialMonthly = uiState.monthlyBudgetIdr,
            onSave = { daily, monthly, onError ->
                onUpdateBudgets(daily, monthly) { err ->
                    if (err != null) {
                        onError(err)
                    } else {
                        showBudgetDialog = false
                    }
                }
            },
            onDismiss = { showBudgetDialog = false }
        )
    }
}

@Composable
private fun QuickBudgetDialog(
    initialDaily: Long,
    initialMonthly: Long,
    onSave: (Long?, Long?, (ValidationError) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalMopoStrings.current
    var dailyText by remember { mutableStateOf(initialDaily.toString()) }
    var monthlyText by remember { mutableStateOf(initialMonthly.toString()) }
    var error by remember { mutableStateOf<ValidationError?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.dialogEditBudgetTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dailyText,
                    onValueChange = {
                        dailyText = it.filter { c -> c.isDigit() }.take(10)
                        error = null
                    },
                    label = { Text(strings.onboardingDailyBudgetLabel) },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = monthlyText,
                    onValueChange = {
                        monthlyText = it.filter { c -> c.isDigit() }.take(11)
                        error = null
                    },
                    label = { Text(strings.onboardingMonthlyBudgetLabel) },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { err ->
                    Text(
                        text = strings.validationMessage(err),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val d = InputValidators.parsePositiveRupiah(dailyText)
                    val m = InputValidators.parsePositiveRupiah(monthlyText)
                    onSave(d, m) { error = it }
                }
            ) {
                Text(strings.actionSave)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.actionCancel)
            }
        }
    )
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
