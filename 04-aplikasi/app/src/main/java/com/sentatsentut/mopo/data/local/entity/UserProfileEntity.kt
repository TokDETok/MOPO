package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sentatsentut.mopo.domain.model.JogjaArea

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    @ColumnInfo(name = "id", defaultValue = "1")
    val id: Int = SINGLETON_ID,

    @ColumnInfo(name = "display_name", defaultValue = "'Pengguna MOPO'")
    val displayName: String = "Pengguna MOPO",

    @ColumnInfo(name = "default_area", defaultValue = "'ALL_DIY'")
    val defaultArea: String = JogjaArea.ALL_DIY_CODE,

    @ColumnInfo(name = "daily_budget_idr", defaultValue = "50000")
    val dailyBudgetIdr: Long = 50_000L,

    @ColumnInfo(name = "monthly_budget_idr", defaultValue = "1500000")
    val monthlyBudgetIdr: Long = 1_500_000L,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
