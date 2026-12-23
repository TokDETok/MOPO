package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.FoodCategory

@Entity(
    tableName = "food_expenses",
    foreignKeys = [
        ForeignKey(
            entity = RestaurantEntity::class,
            parentColumns = ["id"],
            childColumns = ["restaurant_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = DecisionHistoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["decision_history_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(
            name = "idx_food_expenses_eaten_at",
            value = ["eaten_at"]
        ),
        Index(
            name = "idx_food_expenses_category_eaten",
            value = ["category", "eaten_at"]
        ),
        Index(
            name = "idx_food_expenses_restaurant",
            value = ["restaurant_id"]
        ),
        Index(
            name = "idx_food_expenses_decision",
            value = ["decision_history_id"]
        ),
        Index(
            name = "idx_food_expenses_account",
            value = ["account_id"]
        ),
        Index(
            name = "idx_food_expenses_account_eaten",
            value = ["account_id", "eaten_at"]
        )
    ]
)
data class FoodExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "account_id", defaultValue = "'local_default'")
    val accountId: String = UserAccountEntity.LEGACY_DEFAULT_ACCOUNT_ID,

    @ColumnInfo(name = "amount_idr")
    val amountIdr: Long,

    @ColumnInfo(name = "food_name")
    val foodName: String,

    @ColumnInfo(name = "restaurant_id")
    val restaurantId: String? = null,

    @ColumnInfo(name = "restaurant_name")
    val restaurantName: String? = null,

    @ColumnInfo(name = "category")
    val category: FoodCategory,

    @ColumnInfo(name = "source", defaultValue = "'MANUAL'")
    val source: ExpenseSource = ExpenseSource.MANUAL,

    @ColumnInfo(name = "decision_history_id")
    val decisionHistoryId: Long? = null,

    @ColumnInfo(name = "notes")
    val notes: String? = null,

    @ColumnInfo(name = "eaten_at")
    val eatenAt: Long,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
