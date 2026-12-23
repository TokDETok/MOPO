package com.sentatsentut.mopo.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.sentatsentut.mopo.data.local.entity.FoodExpenseEntity
import com.sentatsentut.mopo.domain.model.FoodCategory
import kotlinx.coroutines.flow.Flow

data class CategorySpendingProjection(
    @ColumnInfo(name = "category") val category: FoodCategory,
    @ColumnInfo(name = "total_idr") val totalIdr: Long,
    @ColumnInfo(name = "tx_count") val txCount: Int
)

@Dao
interface FoodExpenseDao {

    @Query(
        """
        SELECT * FROM food_expenses
        WHERE account_id = :accountId
          AND eaten_at BETWEEN :startMillis AND :endMillis
        ORDER BY eaten_at DESC, id DESC
        """
    )
    fun observeExpensesInRange(
        accountId: String,
        startMillis: Long,
        endMillis: Long
    ): Flow<List<FoodExpenseEntity>>

    @Query(
        """
        SELECT COALESCE(SUM(amount_idr), 0)
        FROM food_expenses
        WHERE account_id = :accountId
          AND eaten_at BETWEEN :startMillis AND :endMillis
        """
    )
    fun observeTotalInRange(
        accountId: String,
        startMillis: Long,
        endMillis: Long
    ): Flow<Long>

    @Query(
        """
        SELECT category, COALESCE(SUM(amount_idr), 0) AS total_idr, COUNT(*) AS tx_count
        FROM food_expenses
        WHERE account_id = :accountId
          AND eaten_at BETWEEN :startMillis AND :endMillis
        GROUP BY category
        ORDER BY total_idr DESC
        """
    )
    fun observeCategoryBreakdownInRange(
        accountId: String,
        startMillis: Long,
        endMillis: Long
    ): Flow<List<CategorySpendingProjection>>

    @Query("SELECT * FROM food_expenses WHERE account_id = :accountId ORDER BY eaten_at DESC, id DESC")
    suspend fun getAllByAccountOnce(accountId: String): List<FoodExpenseEntity>

    @Query("SELECT * FROM food_expenses WHERE id = :expenseId LIMIT 1")
    suspend fun getById(expenseId: Long): FoodExpenseEntity?

    @Insert
    suspend fun insert(expense: FoodExpenseEntity): Long

    @Update
    suspend fun update(expense: FoodExpenseEntity)

    @Query("DELETE FROM food_expenses WHERE id = :expenseId")
    suspend fun deleteById(expenseId: Long)
}
