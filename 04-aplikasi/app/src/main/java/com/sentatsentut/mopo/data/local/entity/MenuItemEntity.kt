package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sentatsentut.mopo.domain.model.FoodCategory

@Entity(
    tableName = "menu_items",
    foreignKeys = [
        ForeignKey(
            entity = RestaurantEntity::class,
            parentColumns = ["id"],
            childColumns = ["restaurant_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(
            name = "idx_menu_items_restaurant_order",
            value = ["restaurant_id", "is_signature", "sort_order"]
        ),
        Index(
            name = "idx_menu_items_category_price",
            value = ["category", "price_idr"]
        )
    ]
)
data class MenuItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "restaurant_id")
    val restaurantId: String,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "category")
    val category: FoodCategory,

    @ColumnInfo(name = "price_idr")
    val priceIdr: Long,

    @ColumnInfo(name = "description_id", defaultValue = "''")
    val descriptionId: String = "",

    @ColumnInfo(name = "description_en", defaultValue = "''")
    val descriptionEn: String = "",

    @ColumnInfo(name = "image_asset_name", defaultValue = "''")
    val imageAssetName: String = "",

    @ColumnInfo(name = "is_signature", defaultValue = "0")
    val isSignature: Boolean = false,

    @ColumnInfo(name = "sort_order", defaultValue = "0")
    val sortOrder: Int = 0,

    @ColumnInfo(name = "is_dummy", defaultValue = "0")
    val isDummy: Boolean = false,

    @ColumnInfo(name = "data_source", defaultValue = "'JOGJA_CURATED_V1'")
    val dataSource: String = "JOGJA_CURATED_V1"
)
