package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sentatsentut.mopo.domain.model.DecisionMode
import com.sentatsentut.mopo.domain.model.FoodCategory

@Entity(
    tableName = "decision_history",
    foreignKeys = [
        ForeignKey(
            entity = RestaurantEntity::class,
            parentColumns = ["id"],
            childColumns = ["restaurant_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = GroupSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["group_session_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(
            name = "idx_decision_history_decided_at",
            value = ["decided_at"]
        ),
        Index(
            name = "idx_decision_history_mode_decided",
            value = ["mode", "decided_at"]
        ),
        Index(
            name = "idx_decision_history_restaurant",
            value = ["restaurant_id"]
        ),
        Index(
            name = "idx_decision_history_group_session",
            value = ["group_session_id"]
        ),
        Index(
            name = "idx_decision_history_account",
            value = ["account_id"]
        ),
        Index(
            name = "idx_decision_history_account_decided",
            value = ["account_id", "decided_at"]
        )
    ]
)
data class DecisionHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "account_id", defaultValue = "'local_default'")
    val accountId: String = UserAccountEntity.LEGACY_DEFAULT_ACCOUNT_ID,

    @ColumnInfo(name = "mode")
    val mode: DecisionMode,

    @ColumnInfo(name = "restaurant_id")
    val restaurantId: String? = null,

    @ColumnInfo(name = "restaurant_name_snapshot")
    val restaurantNameSnapshot: String,

    @ColumnInfo(name = "category_snapshot")
    val categorySnapshot: FoodCategory,

    @ColumnInfo(name = "area_snapshot")
    val areaSnapshot: String,

    @ColumnInfo(name = "estimated_price_idr")
    val estimatedPriceIdr: Long? = null,

    @ColumnInfo(name = "group_session_id")
    val groupSessionId: Long? = null,

    @ColumnInfo(name = "member_count")
    val memberCount: Int? = null,

    @ColumnInfo(name = "decided_at")
    val decidedAt: Long
)
