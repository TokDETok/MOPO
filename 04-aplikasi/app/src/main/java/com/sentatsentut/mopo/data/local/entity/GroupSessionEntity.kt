package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.GroupSessionStatus
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.WinnerResolutionMethod

@Entity(
    tableName = "group_sessions",
    foreignKeys = [
        ForeignKey(
            entity = RestaurantEntity::class,
            parentColumns = ["id"],
            childColumns = ["winner_restaurant_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(
            name = "idx_group_sessions_status_created",
            value = ["status", "created_at"]
        ),
        Index(
            name = "idx_group_sessions_winner",
            value = ["winner_restaurant_id"]
        ),
        Index(
            name = "idx_group_sessions_account",
            value = ["account_id"]
        ),
        Index(
            name = "idx_group_sessions_account_status_created",
            value = ["account_id", "status", "created_at"]
        )
    ]
)
data class GroupSessionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "account_id", defaultValue = "'local_default'")
    val accountId: String = UserAccountEntity.LEGACY_DEFAULT_ACCOUNT_ID,

    @ColumnInfo(name = "session_name")
    val sessionName: String,

    @ColumnInfo(name = "member_names")
    val memberNames: List<String>,

    @ColumnInfo(name = "member_count")
    val memberCount: Int,

    @ColumnInfo(name = "max_budget_idr")
    val maxBudgetIdr: Long? = null,

    @ColumnInfo(name = "selected_area", defaultValue = "'ALL_DIY'")
    val selectedArea: String = JogjaArea.ALL_DIY_CODE,

    @ColumnInfo(name = "selected_categories")
    val selectedCategories: List<FoodCategory>,

    @ColumnInfo(name = "candidate_restaurant_ids")
    val candidateRestaurantIds: List<String>,

    @ColumnInfo(name = "status", defaultValue = "'ONGOING'")
    val status: GroupSessionStatus = GroupSessionStatus.ONGOING,

    @ColumnInfo(name = "current_voter_index", defaultValue = "0")
    val currentVoterIndex: Int = 0,

    @ColumnInfo(name = "winner_restaurant_id")
    val winnerRestaurantId: String? = null,

    @ColumnInfo(name = "winner_restaurant_name_snapshot")
    val winnerRestaurantNameSnapshot: String? = null,

    @ColumnInfo(name = "resolution_method")
    val resolutionMethod: WinnerResolutionMethod? = null,

    @ColumnInfo(name = "duration_seconds", defaultValue = "0")
    val durationSeconds: Int = 0,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "completed_at")
    val completedAt: Long? = null
)
