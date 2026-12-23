package com.sentatsentut.mopo.ui.screens.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sentatsentut.mopo.data.local.dao.RestaurantSuggestionProjection
import com.sentatsentut.mopo.data.local.entity.FoodExpenseEntity
import com.sentatsentut.mopo.data.repository.CatalogRepository
import com.sentatsentut.mopo.data.repository.ExpenseRepository
import com.sentatsentut.mopo.data.repository.UserRepository
import com.sentatsentut.mopo.domain.model.CategorySpendingModel
import com.sentatsentut.mopo.domain.model.ExpensePeriod
import com.sentatsentut.mopo.domain.model.ExpensePrefill
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.util.Formatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class ExpenseTrackerUiState(
    val period: ExpensePeriod = ExpensePeriod.DAILY,
    val anchorDate: LocalDate = LocalDate.now(),
    val dailyBudgetIdr: Long = 50_000L,
    val monthlyBudgetIdr: Long = 1_500_000L,
    val totalSpentIdr: Long = 0L,
    val categoryBreakdown: List<CategorySpendingModel> = emptyList(),
    val expenses: List<FoodExpenseEntity> = emptyList(),
    val activeFormPrefill: ExpensePrefill? = null,
    val placeSuggestions: List<RestaurantSuggestionProjection> = emptyList()
) {
    val activeBudgetLimitIdr: Long
        get() = when (period) {
            ExpensePeriod.DAILY -> dailyBudgetIdr
            ExpensePeriod.WEEKLY -> dailyBudgetIdr * 7L
            ExpensePeriod.MONTHLY -> monthlyBudgetIdr
        }

    val canNavigateForward: Boolean
        get() {
            val today = LocalDate.now()
            return when (period) {
                ExpensePeriod.DAILY -> anchorDate.isBefore(today)
                ExpensePeriod.WEEKLY -> mondayOf(anchorDate).isBefore(mondayOf(today))
                ExpensePeriod.MONTHLY -> anchorDate.withDayOfMonth(1).isBefore(today.withDayOfMonth(1))
            }
        }
}

private fun mondayOf(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseViewModel(
    private val expenseRepository: ExpenseRepository,
    private val userRepository: UserRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _period = MutableStateFlow(ExpensePeriod.DAILY)
    private val _anchorDate = MutableStateFlow(LocalDate.now())
    private val _activeFormPrefill = MutableStateFlow<ExpensePrefill?>(null)
    private val _placeQuery = MutableStateFlow("")

    private val rangeFlow = combine(_period, _anchorDate) { period, date ->
        Triple(period, date, Formatters.periodRangeMillis(period, date))
    }

    private val expensesDataFlow = rangeFlow.flatMapLatest { (period, date, range) ->
        combine(
            expenseRepository.observeTotalInRange(range.first, range.second),
            expenseRepository.observeCategoryBreakdownInRange(range.first, range.second),
            expenseRepository.observeExpensesInRange(range.first, range.second)
        ) { total, breakdown, list ->
            ExpenseRangeSnapshot(period, date, total, breakdown, list)
        }
    }

    private val suggestionsFlow = _placeQuery.flatMapLatest { query ->
        if (query.trim().length < 2) {
            flowOf(emptyList())
        } else {
            catalogRepository.searchSuggestions(query)
        }
    }

    val uiState: StateFlow<ExpenseTrackerUiState> = combine(
        expensesDataFlow,
        userRepository.observeProfile(),
        _activeFormPrefill,
        suggestionsFlow
    ) { snap, profile, formPrefill, suggestions ->
        ExpenseTrackerUiState(
            period = snap.period,
            anchorDate = snap.date,
            dailyBudgetIdr = profile?.dailyBudgetIdr ?: 50_000L,
            monthlyBudgetIdr = profile?.monthlyBudgetIdr ?: 1_500_000L,
            totalSpentIdr = snap.total,
            categoryBreakdown = snap.breakdown,
            expenses = snap.list,
            activeFormPrefill = formPrefill,
            placeSuggestions = suggestions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpenseTrackerUiState()
    )

    fun selectPeriod(period: ExpensePeriod) {
        _period.value = period
        _anchorDate.value = LocalDate.now()
    }

    fun navigatePeriod(step: Int) {
        val current = _anchorDate.value
        val next = when (_period.value) {
            ExpensePeriod.DAILY -> current.plusDays(step.toLong())
            ExpensePeriod.WEEKLY -> current.plusWeeks(step.toLong())
            ExpensePeriod.MONTHLY -> current.plusMonths(step.toLong())
        }
        val today = LocalDate.now()
        _anchorDate.value = if (next.isAfter(today)) today else next
    }

    fun openAddForm(prefill: ExpensePrefill = ExpensePrefill()) {
        _placeQuery.value = ""
        _activeFormPrefill.value = prefill
    }

    fun openEditForm(entity: FoodExpenseEntity) {
        _placeQuery.value = ""
        _activeFormPrefill.value = ExpensePrefill(
            editId = entity.id,
            foodName = entity.foodName,
            restaurantId = entity.restaurantId,
            restaurantName = entity.restaurantName,
            amountIdr = entity.amountIdr,
            category = entity.category,
            source = entity.source,
            decisionHistoryId = entity.decisionHistoryId,
            notes = entity.notes ?: "",
            eatenAt = entity.eatenAt
        )
    }

    fun dismissForm() {
        _activeFormPrefill.value = null
        _placeQuery.value = ""
    }

    fun onPlaceQueryChanged(query: String) {
        _placeQuery.value = query
    }

    fun saveExpense(
        editId: Long?,
        amountIdr: Long?,
        foodName: String,
        restaurantId: String?,
        restaurantName: String?,
        category: FoodCategory,
        source: ExpenseSource,
        decisionHistoryId: Long?,
        notes: String?,
        eatenAt: Long,
        onResult: (Boolean, ValidationError?) -> Unit
    ) {
        viewModelScope.launch {
            val err = expenseRepository.saveExpense(
                editId = editId,
                amountIdr = amountIdr,
                foodName = foodName,
                restaurantId = restaurantId,
                restaurantName = restaurantName,
                category = category,
                source = source,
                decisionHistoryId = decisionHistoryId,
                notes = notes,
                eatenAt = eatenAt
            )
            if (err == null) {
                _activeFormPrefill.value = null
                _placeQuery.value = ""
                onResult(editId != null && editId > 0L, null)
            } else {
                onResult(false, err)
            }
        }
    }

    fun deleteExpense(expenseId: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            expenseRepository.deleteExpense(expenseId)
            if (_activeFormPrefill.value?.editId == expenseId) {
                _activeFormPrefill.value = null
            }
            onDeleted()
        }
    }

    fun updateBudgets(
        dailyBudgetIdr: Long?,
        monthlyBudgetIdr: Long?,
        onResult: (ValidationError?) -> Unit
    ) {
        viewModelScope.launch {
            val err = userRepository.updateBudgets(dailyBudgetIdr, monthlyBudgetIdr)
            onResult(err)
        }
    }

    private data class ExpenseRangeSnapshot(
        val period: ExpensePeriod,
        val date: LocalDate,
        val total: Long,
        val breakdown: List<CategorySpendingModel>,
        val list: List<FoodExpenseEntity>
    )

    class Factory(
        private val expenseRepository: ExpenseRepository,
        private val userRepository: UserRepository,
        private val catalogRepository: CatalogRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExpenseViewModel(
                expenseRepository = expenseRepository,
                userRepository = userRepository,
                catalogRepository = catalogRepository
            ) as T
        }
    }
}
