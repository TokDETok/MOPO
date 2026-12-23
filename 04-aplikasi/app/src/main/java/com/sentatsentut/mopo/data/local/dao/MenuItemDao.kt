package com.sentatsentut.mopo.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.sentatsentut.mopo.data.local.entity.MenuItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MenuItemDao {

    @Query(
        """
        SELECT * FROM menu_items
        WHERE restaurant_id = :restaurantId
        ORDER BY is_signature DESC, sort_order ASC, price_idr ASC
        """
    )
    fun observeByRestaurantId(restaurantId: String): Flow<List<MenuItemEntity>>

    @Upsert
    suspend fun upsertAll(items: List<MenuItemEntity>)

    @Query("DELETE FROM menu_items WHERE restaurant_id IN (:restaurantIds) AND id NOT IN (:keepMenuIds)")
    suspend fun deleteObsoleteMenus(restaurantIds: List<String>, keepMenuIds: List<String>)
}
