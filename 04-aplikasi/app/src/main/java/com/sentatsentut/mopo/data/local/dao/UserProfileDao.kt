package com.sentatsentut.mopo.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.sentatsentut.mopo.data.local.entity.UserProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Upsert
    suspend fun upsert(profile: UserProfileEntity)

    @Query(
        """
        UPDATE user_profile
        SET daily_budget_idr = :dailyBudgetIdr,
            monthly_budget_idr = :monthlyBudgetIdr,
            updated_at = :updatedAt
        WHERE id = 1
        """
    )
    suspend fun updateBudgets(
        dailyBudgetIdr: Long,
        monthlyBudgetIdr: Long,
        updatedAt: Long
    )
}
