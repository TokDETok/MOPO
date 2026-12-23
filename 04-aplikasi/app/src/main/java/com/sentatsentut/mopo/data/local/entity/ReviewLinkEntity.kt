package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sentatsentut.mopo.domain.model.ReviewPlatform

@Entity(
    tableName = "review_links",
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
            name = "idx_review_links_restaurant",
            value = ["restaurant_id"]
        )
    ]
)
data class ReviewLinkEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "restaurant_id")
    val restaurantId: String,

    @ColumnInfo(name = "platform")
    val platform: ReviewPlatform,

    @ColumnInfo(name = "creator_handle", defaultValue = "''")
    val creatorHandle: String = "",

    @ColumnInfo(name = "title_id")
    val titleId: String,

    @ColumnInfo(name = "title_en")
    val titleEn: String,

    @ColumnInfo(name = "url")
    val url: String,

    @ColumnInfo(name = "is_dummy", defaultValue = "0")
    val isDummy: Boolean = false,

    @ColumnInfo(name = "data_source", defaultValue = "'JOGJA_CURATED_V1'")
    val dataSource: String = "JOGJA_CURATED_V1"
)
