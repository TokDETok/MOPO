package com.sentatsentut.mopo.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.sentatsentut.mopo.data.local.entity.ReviewLinkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewLinkDao {

    @Query(
        """
        SELECT * FROM review_links
        WHERE restaurant_id = :restaurantId
        ORDER BY platform ASC, id ASC
        """
    )
    fun observeByRestaurantId(restaurantId: String): Flow<List<ReviewLinkEntity>>

    @Query("SELECT * FROM review_links WHERE restaurant_id = :restaurantId ORDER BY id ASC")
    suspend fun getByRestaurantIdOnce(restaurantId: String): List<ReviewLinkEntity>

    @Upsert
    suspend fun upsertAll(links: List<ReviewLinkEntity>)

    @Query("DELETE FROM review_links WHERE restaurant_id IN (:restaurantIds) AND id NOT IN (:keepReviewIds)")
    suspend fun deleteObsoleteReviews(restaurantIds: List<String>, keepReviewIds: List<String>)
}
