package com.sentatsentut.mopo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sentatsentut.mopo.data.local.dao.RestaurantSuggestionProjection
import com.sentatsentut.mopo.domain.model.ExpensePrefill
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.domain.util.InputValidators
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseFormSheet(
    prefill: ExpensePrefill,
    suggestions: List<RestaurantSuggestionProjection>,
    onPlaceQueryChanged: (String) -> Unit,
    onSave: (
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
    ) -> Unit,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalMopoStrings.current
    val lang = strings.language
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var amountText by remember(prefill) {
        mutableStateOf(prefill.amountIdr?.takeIf { it > 0L }?.toString() ?: "")
    }
    var foodName by remember(prefill) { mutableStateOf(prefill.foodName) }
    var restaurantId by remember(prefill) { mutableStateOf(prefill.restaurantId) }
    var restaurantName by remember(prefill) { mutableStateOf(prefill.restaurantName ?: "") }
    var category by remember(prefill) { mutableStateOf(prefill.category) }
    var notes by remember(prefill) { mutableStateOf(prefill.notes) }
    var eatenAtMillis by remember(prefill) { mutableLongStateOf(prefill.eatenAt) }
    var validationError by remember(prefill) { mutableStateOf<ValidationError?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val isEditMode = prefill.editId != null && prefill.editId > 0L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditMode) strings.formEditTitle else strings.formAddTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isEditMode && onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.actionDelete,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (prefill.source != ExpenseSource.MANUAL && !isEditMode) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        val placeHint = prefill.restaurantName?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                        Text(
                            text = "${strings.formFromDecisionPrefix} ${strings.sourceLabel(prefill.source)}$placeHint",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Amount Field (Long Rupiah)
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    amountText = raw.filter { it.isDigit() }.take(10)
                    validationError = null
                },
                label = { Text(strings.formAmountLabel) },
                prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = validationError == ValidationError.AmountNotPositive ||
                    validationError == ValidationError.AmountTooLarge,
                supportingText = if (
                    validationError == ValidationError.AmountNotPositive ||
                    validationError == ValidationError.AmountTooLarge
                ) {
                    { Text(strings.validationMessage(validationError!!)) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Quick Add Chips
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.formQuickAddLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(5_000L, 10_000L, 15_000L, 20_000L).forEach { addVal ->
                        AssistChip(
                            onClick = {
                                val current = InputValidators.parsePositiveRupiah(amountText) ?: 0L
                                val next = (current + addVal).coerceAtMost(InputValidators.MAX_EXPENSE_IDR)
                                amountText = next.toString()
                                validationError = null
                            },
                            label = { Text("+${Formatters.formatRupiahShort(addVal, lang)}") }
                        )
                    }
                }
            }

            // Food Name
            OutlinedTextField(
                value = foodName,
                onValueChange = {
                    foodName = it.take(InputValidators.MAX_FOOD_NAME_LEN)
                    validationError = null
                },
                label = { Text(strings.formFoodLabel) },
                placeholder = { Text(strings.formFoodPlaceholder) },
                singleLine = true,
                isError = validationError == ValidationError.FoodNameEmpty,
                supportingText = if (validationError == ValidationError.FoodNameEmpty) {
                    { Text(strings.validationMessage(ValidationError.FoodNameEmpty)) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Eatery Name (Optional + Local Room Suggestions)
            OutlinedTextField(
                value = restaurantName,
                onValueChange = {
                    restaurantName = it.take(InputValidators.MAX_RESTAURANT_NAME_LEN)
                    restaurantId = null
                    onPlaceQueryChanged(restaurantName)
                },
                label = { Text(strings.formPlaceLabel) },
                placeholder = { Text(strings.formPlacePlaceholder) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            if (restaurantName.isNotBlank() && restaurantId == null && suggestions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    suggestions.take(4).forEach { sug ->
                        AssistChip(
                            onClick = {
                                restaurantName = sug.name
                                restaurantId = sug.id
                                category = sug.primaryCategory
                                if (amountText.isBlank()) {
                                    amountText = sug.signatureMenuPriceIdr.toString()
                                }
                            },
                            label = { Text(sug.name) }
                        )
                    }
                }
            }

            // Food Category
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.formCategoryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FoodCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(strings.categoryLabel(cat)) }
                        )
                    }
                }
            }

            // Date & Time Picker Row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.formDateTimeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(Formatters.formatDateOnly(eatenAtMillis, lang))
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(Formatters.formatTimeOnly(eatenAtMillis))
                    }
                }
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(InputValidators.MAX_NOTES_LEN) },
                label = { Text(strings.formNotesLabel) },
                placeholder = { Text(strings.formNotesPlaceholder) },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val parsed = InputValidators.parsePositiveRupiah(amountText)
                    val err = InputValidators.validateExpense(parsed, foodName)
                    if (err != null) {
                        validationError = err
                        return@Button
                    }
                    onSave(
                        prefill.editId,
                        parsed,
                        foodName,
                        restaurantId,
                        restaurantName.ifBlank { null },
                        category,
                        prefill.source,
                        prefill.decisionHistoryId,
                        notes.ifBlank { null },
                        eatenAtMillis
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = if (isEditMode) strings.formSaveChanges else strings.formSaveNew,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val zone = ZoneId.systemDefault()
        val currentLocal = Instant.ofEpochMilli(eatenAtMillis).atZone(zone)
        val utcInitial = currentLocal.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = utcInitial)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { selectedUtc ->
                            val pickedDate = Instant.ofEpochMilli(selectedUtc)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            val combined = LocalDateTime.of(pickedDate, currentLocal.toLocalTime())
                                .atZone(zone)
                                .toInstant()
                                .toEpochMilli()
                            eatenAtMillis = combined
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.actionSave)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.actionCancel)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val zone = ZoneId.systemDefault()
        val currentLocal = Instant.ofEpochMilli(eatenAtMillis).atZone(zone)
        val timeState = rememberTimePickerState(
            initialHour = currentLocal.hour,
            initialMinute = currentLocal.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(strings.formDateTimeLabel) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val combined = LocalDateTime.of(
                            currentLocal.toLocalDate(),
                            LocalTime.of(timeState.hour, timeState.minute)
                        ).atZone(zone).toInstant().toEpochMilli()
                        eatenAtMillis = combined
                        showTimePicker = false
                    }
                ) {
                    Text(strings.actionSave)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(strings.actionCancel)
                }
            }
        )
    }

    if (showDeleteConfirm && isEditMode && onDelete != null) {
        MopoConfirmDialog(
            title = strings.dialogDeleteExpenseTitle,
            message = strings.dialogDeleteExpenseMsg,
            confirmLabel = strings.actionDelete,
            dismissLabel = strings.actionCancel,
            isDanger = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete(prefill.editId!!)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
