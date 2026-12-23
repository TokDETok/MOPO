package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_habits",
    foreignKeys = [
        ForeignKey(
            entity = UserAccountEntity::class,
            parentColumns = ["account_id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class UserHabitsEntity(
    @PrimaryKey
    @ColumnInfo(name = "account_id")
    val accountId: String,

    @ColumnInfo(name = "top_category")
    val topCategory: String? = null,

    @ColumnInfo(name = "favorite_area")
    val favoriteArea: String? = null,

    @ColumnInfo(name = "avg_meal_spend_idr", defaultValue = "0")
    val avgMealSpendIdr: Long = 0L,

    @ColumnInfo(name = "total_solo_decisions", defaultValue = "0")
    val totalSoloDecisions: Int = 0,

    @ColumnInfo(name = "total_group_decisions", defaultValue = "0")
    val totalGroupDecisions: Int = 0,

    @ColumnInfo(name = "total_expenses_count", defaultValue = "0")
    val totalExpensesCount: Int = 0,

    @ColumnInfo(name = "peak_meal_slot")
    val peakMealSlot: String? = null,

    @ColumnInfo(name = "category_counts_json", defaultValue = "'{}'")
    val categoryCountsJson: String = "{}",

    @ColumnInfo(name = "top_restaurant_id")
    val topRestaurantId: String? = null,

    @ColumnInfo(name = "top_restaurant_name")
    val topRestaurantName: String? = null,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
