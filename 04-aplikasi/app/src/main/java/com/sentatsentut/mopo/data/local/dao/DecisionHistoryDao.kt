package com.sentatsentut.mopo.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.sentatsentut.mopo.data.local.entity.DecisionHistoryEntity
import com.sentatsentut.mopo.domain.model.DecisionMode
import com.sentatsentut.mopo.domain.model.FoodCategory
import kotlinx.coroutines.flow.Flow

data class DecisionHistoryItemProjection(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "mode") val mode: DecisionMode,
    @ColumnInfo(name = "restaurant_id") val restaurantId: String?,
    @ColumnInfo(name = "restaurant_name_snapshot") val restaurantNameSnapshot: String,
    @ColumnInfo(name = "category_snapshot") val categorySnapshot: FoodCategory,
    @ColumnInfo(name = "area_snapshot") val areaSnapshot: String,
    @ColumnInfo(name = "estimated_price_idr") val estimatedPriceIdr: Long?,
    @ColumnInfo(name = "group_session_id") val groupSessionId: Long?,
    @ColumnInfo(name = "member_count") val memberCount: Int?,
    @ColumnInfo(name = "decided_at") val decidedAt: Long,
    @ColumnInfo(name = "image_asset_name") val imageAssetName: String?,
    @ColumnInfo(name = "is_expense_logged") val isExpenseLogged: Boolean
)

@Dao
interface DecisionHistoryDao {

    @Query(
        "SELECT id FROM decision_history WHERE group_session_id = :sessionId ORDER BY id DESC LIMIT 1"
    )
    fun observeIdByGroupSession(sessionId: Long): Flow<Long?>

    @Query(
        """
        SELECT
            dh.id,
            dh.mode,
            dh.restaurant_id,
            dh.restaurant_name_snapshot,
            dh.category_snapshot,
            dh.area_snapshot,
            dh.estimated_price_idr,
            dh.group_session_id,
            dh.member_count,
            dh.decided_at,
            (SELECT r.image_asset_name FROM restaurants r WHERE r.id = dh.restaurant_id LIMIT 1) AS image_asset_name,
            EXISTS(SELECT 1 FROM food_expenses fe WHERE fe.decision_history_id = dh.id) AS is_expense_logged
        FROM decision_history dh
        WHERE dh.account_id = :accountId
        ORDER BY dh.decided_at DESC, dh.id DESC
        """
    )
    fun observeAllWithExpenseFlag(accountId: String): Flow<List<DecisionHistoryItemProjection>>

    @Query(
        """
        SELECT
            dh.id,
            dh.mode,
            dh.restaurant_id,
            dh.restaurant_name_snapshot,
            dh.category_snapshot,
            dh.area_snapshot,
            dh.estimated_price_idr,
            dh.group_session_id,
            dh.member_count,
            dh.decided_at,
            (SELECT r.image_asset_name FROM restaurants r WHERE r.id = dh.restaurant_id LIMIT 1) AS image_asset_name,
            EXISTS(SELECT 1 FROM food_expenses fe WHERE fe.decision_history_id = dh.id) AS is_expense_logged
        FROM decision_history dh
        WHERE dh.account_id = :accountId AND dh.mode = :mode
        ORDER BY dh.decided_at DESC, dh.id DESC
        """
    )
    fun observeByModeWithExpenseFlag(
        accountId: String,
        mode: DecisionMode
    ): Flow<List<DecisionHistoryItemProjection>>

    @Query("SELECT COUNT(*) FROM decision_history WHERE account_id = :accountId")
    fun observeHistoryCount(accountId: String): Flow<Int>

    @Query("SELECT * FROM decision_history WHERE account_id = :accountId ORDER BY decided_at DESC, id DESC")
    suspend fun getAllByAccountOnce(accountId: String): List<DecisionHistoryEntity>

    @Query(
        """
        SELECT DISTINCT restaurant_id
        FROM decision_history
        WHERE account_id = :accountId
          AND restaurant_id IS NOT NULL
          AND decided_at >= :startOfDayMillis
        """
    )
    suspend fun getRestaurantIdsDecidedSince(
        accountId: String,
        startOfDayMillis: Long
    ): List<String>

    @Insert
    suspend fun insert(entry: DecisionHistoryEntity): Long

    @Query("DELETE FROM decision_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM decision_history WHERE account_id = :accountId")
    suspend fun deleteAllByAccount(accountId: String)
}
