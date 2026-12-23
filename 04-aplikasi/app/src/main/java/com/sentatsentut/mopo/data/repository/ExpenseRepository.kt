package com.sentatsentut.mopo.data.repository

import com.sentatsentut.mopo.data.local.dao.FoodExpenseDao
import com.sentatsentut.mopo.data.local.dao.RestaurantDao
import com.sentatsentut.mopo.data.local.entity.FoodExpenseEntity
import com.sentatsentut.mopo.data.local.entity.UserAccountEntity
import com.sentatsentut.mopo.data.local.prefs.MopoPreferencesDataStore
import com.sentatsentut.mopo.domain.model.CategorySpendingModel
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.HabitEventType
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.domain.util.InputValidators
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseRepository(
    private val foodExpenseDao: FoodExpenseDao,
    private val restaurantDao: RestaurantDao,
    private val preferences: MopoPreferencesDataStore,
    private val authRepository: AuthRepository
) {

    private fun activeAccountIdFlow(): Flow<String> =
        preferences.activeAccountIdFlow.map { it.ifBlank { UserAccountEntity.LEGACY_DEFAULT_ACCOUNT_ID } }

    fun observeExpensesInRange(startMillis: Long, endMillis: Long): Flow<List<FoodExpenseEntity>> {
        return activeAccountIdFlow().flatMapLatest { accountId ->
            foodExpenseDao.observeExpensesInRange(accountId, startMillis, endMillis)
        }
    }

    fun observeTotalInRange(startMillis: Long, endMillis: Long): Flow<Long> {
        return activeAccountIdFlow().flatMapLatest { accountId ->
            foodExpenseDao.observeTotalInRange(accountId, startMillis, endMillis)
        }
    }

    /** Batas hari dihitung ulang tiap lewat tengah malam agar strip bujet hari ini selalu akurat. */
    private fun todayRangeTicker(): Flow<Pair<Long, Long>> = flow {
        while (true) {
            val start = Formatters.startOfTodayMillis()
            val end = Formatters.endOfTodayMillis()
            emit(start to end)
            delay((end - System.currentTimeMillis() + 1_000L).coerceAtLeast(1_000L))
        }
    }

    fun observeTodayTotal(): Flow<Long> {
        return todayRangeTicker().flatMapLatest { (start, end) ->
            observeTotalInRange(startMillis = start, endMillis = end)
        }
    }

    fun observeCategoryBreakdownInRange(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<CategorySpendingModel>> {
        return activeAccountIdFlow().flatMapLatest { accountId ->
            foodExpenseDao.observeCategoryBreakdownInRange(accountId, startMillis, endMillis)
        }.map { rows ->
            rows.map {
                CategorySpendingModel(
                    category = it.category,
                    totalIdr = it.totalIdr,
                    txCount = it.txCount
                )
            }
        }
    }

    suspend fun getById(expenseId: Long): FoodExpenseEntity? = foodExpenseDao.getById(expenseId)

    suspend fun saveExpense(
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
    ): ValidationError? {
        val error = InputValidators.validateExpense(amountIdr, foodName)
        if (error != null) return error

        val now = System.currentTimeMillis()
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        val safeFood = foodName.trim().take(InputValidators.MAX_FOOD_NAME_LEN)
        val safeRestaurant = restaurantName?.trim()?.take(InputValidators.MAX_RESTAURANT_NAME_LEN)
            ?.ifBlank { null }
        val safeNotes = notes?.trim()?.take(InputValidators.MAX_NOTES_LEN)?.ifBlank { null }
        val validAmount = amountIdr!!

        if (editId != null && editId > 0L) {
            val existing = foodExpenseDao.getById(editId)
            if (existing != null) {
                foodExpenseDao.update(
                    existing.copy(
                        amountIdr = validAmount,
                        foodName = safeFood,
                        restaurantId = restaurantId ?: existing.restaurantId,
                        restaurantName = safeRestaurant,
                        category = category,
                        notes = safeNotes,
                        eatenAt = eatenAt,
                        updatedAt = now
                    )
                )
                authRepository.recomputeHabitsLocal(existing.accountId, now)
                return null
            }
        }

        foodExpenseDao.insert(
            FoodExpenseEntity(
                accountId = accountId,
                amountIdr = validAmount,
                foodName = safeFood,
                restaurantId = restaurantId,
                restaurantName = safeRestaurant,
                category = category,
                source = source,
                decisionHistoryId = decisionHistoryId,
                notes = safeNotes,
                eatenAt = eatenAt,
                createdAt = now,
                updatedAt = now
            )
        )

        val areaCode = restaurantId?.let { restaurantDao.getRestaurantById(it)?.area?.name }
        authRepository.recomputeHabitsAndPostEventAsync(
            accountId = accountId,
            eventType = HabitEventType.EXPENSE_LOGGED,
            category = category.name,
            area = areaCode,
            restaurantId = restaurantId,
            restaurantName = safeRestaurant,
            amountIdr = validAmount,
            occurredAt = eatenAt
        )
        return null
    }

    suspend fun deleteExpense(expenseId: Long) {
        val existing = foodExpenseDao.getById(expenseId)
        foodExpenseDao.deleteById(expenseId)
        val accountId = existing?.accountId ?: authRepository.getActiveAccountIdOrLegacy()
        authRepository.recomputeHabitsLocal(accountId)
    }
}
