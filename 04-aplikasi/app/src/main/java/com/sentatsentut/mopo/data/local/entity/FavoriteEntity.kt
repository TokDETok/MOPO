package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "favorites",
    primaryKeys = ["account_id", "restaurant_id"],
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
            name = "idx_favorites_created_at",
            value = ["created_at"]
        ),
        Index(
            name = "idx_favorites_account",
            value = ["account_id"]
        ),
        Index(
            name = "idx_favorites_restaurant",
            value = ["restaurant_id"]
        )
    ]
)
data class FavoriteEntity(
    @ColumnInfo(name = "account_id", defaultValue = "'local_default'")
    val accountId: String = UserAccountEntity.LEGACY_DEFAULT_ACCOUNT_ID,

    @ColumnInfo(name = "restaurant_id")
    val restaurantId: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
