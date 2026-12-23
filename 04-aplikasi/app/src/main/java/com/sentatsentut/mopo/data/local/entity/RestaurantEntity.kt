package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.JogjaArea

@Entity(
    tableName = "restaurants",
    indices = [
        Index(
            name = "idx_restaurants_active_cat_price",
            value = ["is_active", "primary_category", "min_price_idr"]
        ),
        Index(
            name = "idx_restaurants_active_area_price",
            value = ["is_active", "area", "min_price_idr"]
        ),
        Index(
            name = "idx_restaurants_dummy_source",
            value = ["is_dummy", "data_source"]
        )
    ]
)
data class RestaurantEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "primary_category")
    val primaryCategory: FoodCategory,

    @ColumnInfo(name = "area")
    val area: JogjaArea,

    @ColumnInfo(name = "address")
    val address: String,

    @ColumnInfo(name = "latitude")
    val latitude: Double,

    @ColumnInfo(name = "longitude")
    val longitude: Double,

    @ColumnInfo(name = "min_price_idr")
    val minPriceIdr: Long,

    @ColumnInfo(name = "max_price_idr")
    val maxPriceIdr: Long,

    @ColumnInfo(name = "opening_hours")
    val openingHours: String,

    @ColumnInfo(name = "has_real_price_badge", defaultValue = "1")
    val hasRealPriceBadge: Boolean = true,

    @ColumnInfo(name = "signature_menu_name")
    val signatureMenuName: String,

    @ColumnInfo(name = "signature_menu_price_idr")
    val signatureMenuPriceIdr: Long,

    @ColumnInfo(name = "image_asset_name", defaultValue = "''")
    val imageAssetName: String = "",

    @ColumnInfo(name = "description_id")
    val descriptionId: String? = null,

    @ColumnInfo(name = "description_en")
    val descriptionEn: String? = null,

    @ColumnInfo(name = "is_dummy", defaultValue = "0")
    val isDummy: Boolean = false,

    @ColumnInfo(name = "data_source", defaultValue = "'JOGJA_CURATED_V1'")
    val dataSource: String = "JOGJA_CURATED_V1",

    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
