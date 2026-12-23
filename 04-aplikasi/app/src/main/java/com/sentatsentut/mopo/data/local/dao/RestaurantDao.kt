package com.sentatsentut.mopo.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.sentatsentut.mopo.data.local.entity.RestaurantEntity
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.JogjaArea
import kotlinx.coroutines.flow.Flow

data class RestaurantCardProjection(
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
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean,
    @ColumnInfo(name = "review_count") val reviewCount: Int,
    @ColumnInfo(name = "first_review_url") val firstReviewUrl: String?,
    @ColumnInfo(name = "first_review_handle") val firstReviewHandle: String?,
    @ColumnInfo(name = "first_review_title_id") val firstReviewTitleId: String?,
    @ColumnInfo(name = "first_review_title_en") val firstReviewTitleEn: String?
)

data class RestaurantSuggestionProjection(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "primary_category") val primaryCategory: FoodCategory,
    @ColumnInfo(name = "area") val area: JogjaArea,
    @ColumnInfo(name = "signature_menu_price_idr") val signatureMenuPriceIdr: Long
)

@Dao
interface RestaurantDao {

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
            EXISTS(SELECT 1 FROM favorites f WHERE f.account_id = :accountId AND f.restaurant_id = r.id) AS is_favorite,
            (SELECT COUNT(*) FROM review_links rl WHERE rl.restaurant_id = r.id) AS review_count,
            (SELECT rl.url FROM review_links rl WHERE rl.restaurant_id = r.id ORDER BY rl.id ASC LIMIT 1) AS first_review_url,
            (SELECT rl.creator_handle FROM review_links rl WHERE rl.restaurant_id = r.id ORDER BY rl.id ASC LIMIT 1) AS first_review_handle,
            (SELECT rl.title_id FROM review_links rl WHERE rl.restaurant_id = r.id ORDER BY rl.id ASC LIMIT 1) AS first_review_title_id,
            (SELECT rl.title_en FROM review_links rl WHERE rl.restaurant_id = r.id ORDER BY rl.id ASC LIMIT 1) AS first_review_title_en
        FROM restaurants r
        WHERE r.is_active = 1
          AND (:category IS NULL OR r.primary_category = :category OR EXISTS(
                SELECT 1 FROM menu_items m WHERE m.restaurant_id = r.id AND m.category = :category
          ))
          AND (:area IS NULL OR r.area = :area)
          AND (:maxBudgetIdr IS NULL OR r.min_price_idr <= :maxBudgetIdr)
        ORDER BY
            CASE WHEN :sortByCheapest = 1 THEN r.min_price_idr ELSE 0 END ASC,
            r.name ASC
        """
    )
    fun observeFilteredRestaurants(
        accountId: String,
        category: FoodCategory?,
        area: JogjaArea?,
        maxBudgetIdr: Long?,
        sortByCheapest: Boolean
    ): Flow<List<RestaurantCardProjection>>

    @Query("SELECT * FROM restaurants WHERE id = :restaurantId LIMIT 1")
    fun observeRestaurantById(restaurantId: String): Flow<RestaurantEntity?>

    @Query("SELECT * FROM restaurants WHERE id = :restaurantId LIMIT 1")
    suspend fun getRestaurantById(restaurantId: String): RestaurantEntity?

    @Query("SELECT * FROM restaurants WHERE id IN (:ids)")
    suspend fun getRestaurantsByIds(ids: List<String>): List<RestaurantEntity>

    @Query("SELECT * FROM restaurants WHERE is_active = 1 ORDER BY min_price_idr ASC, name ASC")
    fun observeAllActiveRestaurants(): Flow<List<RestaurantEntity>>

    @Query("SELECT * FROM restaurants WHERE is_active = 1")
    suspend fun getAllActiveOnce(): List<RestaurantEntity>

    @Query(
        """
        SELECT * FROM restaurants
        WHERE is_active = 1
          AND primary_category IN (:categories)
          AND (:area IS NULL OR area = :area)
          AND (:maxBudgetIdr IS NULL OR min_price_idr <= :maxBudgetIdr)
        ORDER BY min_price_idr ASC, name ASC
        """
    )
    suspend fun getGroupPollCandidates(
        categories: List<FoodCategory>,
        area: JogjaArea?,
        maxBudgetIdr: Long?
    ): List<RestaurantEntity>

    @Query(
        """
        SELECT id, name, primary_category, area, signature_menu_price_idr
        FROM restaurants
        WHERE is_active = 1
          AND (name LIKE '%' || :query || '%' OR signature_menu_name LIKE '%' || :query || '%')
        ORDER BY name ASC
        LIMIT :limit
        """
    )
    fun searchActiveRestaurantNames(
        query: String,
        limit: Int = 8
    ): Flow<List<RestaurantSuggestionProjection>>

    @Upsert
    suspend fun upsertAll(restaurants: List<RestaurantEntity>)

    @Query("SELECT COUNT(*) FROM restaurants WHERE is_active = 1")
    suspend fun countActive(): Int

    @Query("SELECT id FROM restaurants WHERE is_active = 1 AND id NOT IN (:keepIds)")
    suspend fun getActiveIdsNotIn(keepIds: List<String>): List<String>

    @Query("UPDATE restaurants SET is_active = 0, updated_at = :updatedAt WHERE id IN (:ids)")
    suspend fun archiveByIds(ids: List<String>, updatedAt: Long)

    @Query(
        """
        DELETE FROM restaurants
        WHERE id IN (:ids)
          AND id NOT IN (SELECT restaurant_id FROM favorites)
          AND id NOT IN (SELECT restaurant_id FROM group_votes)
        """
    )
    suspend fun deleteUnreferencedByIds(ids: List<String>)
}
