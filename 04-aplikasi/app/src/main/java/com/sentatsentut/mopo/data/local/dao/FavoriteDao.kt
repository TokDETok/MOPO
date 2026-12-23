package com.sentatsentut.mopo.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.sentatsentut.mopo.data.local.entity.FavoriteEntity
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.JogjaArea
import kotlinx.coroutines.flow.Flow

data class FavoriteRestaurantProjection(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "primary_category") val primaryCategory: FoodCategory,
    @ColumnInfo(name = "area") val area: JogjaArea,
    @ColumnInfo(name = "address") val address: String,
    @ColumnInfo(name = "latitude") val latitude: Double,
    @ColumnInfo(name = "longitude") val longitude: Double,
    @ColumnInfo(name = "min_price_idr") val minPriceIdr: Long,
    @ColumnInfo(name = "max_price_idr") val maxPriceIdr: Long,
    @ColumnInfo(name = "opening_hours") val openingHours: String,
    @ColumnInfo(name = "signature_menu_name") val signatureMenuName: String,
    @ColumnInfo(name = "signature_menu_price_idr") val signatureMenuPriceIdr: Long,
    @ColumnInfo(name = "image_asset_name") val imageAssetName: String,
    @ColumnInfo(name = "has_real_price_badge") val hasRealPriceBadge: Boolean,
    @ColumnInfo(name = "favorited_at") val favoritedAt: Long,
    @ColumnInfo(name = "review_count") val reviewCount: Int,
    @ColumnInfo(name = "first_review_url") val firstReviewUrl: String?,
    @ColumnInfo(name = "first_review_handle") val firstReviewHandle: String?,
    @ColumnInfo(name = "first_review_title_id") val firstReviewTitleId: String?,
    @ColumnInfo(name = "first_review_title_en") val firstReviewTitleEn: String?
)

@Dao
interface FavoriteDao {

    @Query(
        """
        SELECT
            r.id,
            r.name,
            r.primary_category,
            r.area,
            r.address,
            r.latitude,
            r.longitude,
            r.min_price_idr,
            r.max_price_idr,
            r.opening_hours,
            r.signature_menu_name,
            r.signature_menu_price_idr,
            r.image_asset_name,
            r.has_real_price_badge,
            f.created_at AS favorited_at,
            (SELECT COUNT(*) FROM review_links rl WHERE rl.restaurant_id = r.id) AS review_count,
            (SELECT rl.url FROM review_links rl WHERE rl.restaurant_id = r.id ORDER BY rl.id ASC LIMIT 1) AS first_review_url,
            (SELECT rl.creator_handle FROM review_links rl WHERE rl.restaurant_id = r.id ORDER BY rl.id ASC LIMIT 1) AS first_review_handle,
            (SELECT rl.title_id FROM review_links rl WHERE rl.restaurant_id = r.id ORDER BY rl.id ASC LIMIT 1) AS first_review_title_id,
            (SELECT rl.title_en FROM review_links rl WHERE rl.restaurant_id = r.id ORDER BY rl.id ASC LIMIT 1) AS first_review_title_en
        FROM favorites f
        INNER JOIN restaurants r ON f.restaurant_id = r.id
        WHERE f.account_id = :accountId
        ORDER BY f.created_at DESC
        """
    )
    fun observeFavoriteRestaurants(accountId: String): Flow<List<FavoriteRestaurantProjection>>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM favorites
            WHERE account_id = :accountId AND restaurant_id = :restaurantId
        )
        """
    )
    fun observeIsFavorite(accountId: String, restaurantId: String): Flow<Boolean>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM favorites
            WHERE account_id = :accountId AND restaurant_id = :restaurantId
        )
        """
    )
    suspend fun isFavoriteOnce(accountId: String, restaurantId: String): Boolean

    @Query("SELECT COUNT(*) FROM favorites WHERE account_id = :accountId")
    fun observeFavoriteCount(accountId: String): Flow<Int>

    @Upsert
    suspend fun upsert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE account_id = :accountId AND restaurant_id = :restaurantId")
    suspend fun deleteByAccountAndRestaurant(accountId: String, restaurantId: String)
}
