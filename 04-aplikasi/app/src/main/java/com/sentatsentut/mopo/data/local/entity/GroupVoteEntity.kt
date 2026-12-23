package com.sentatsentut.mopo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "group_votes",
    foreignKeys = [
        ForeignKey(
            entity = GroupSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RestaurantEntity::class,
            parentColumns = ["id"],
            childColumns = ["restaurant_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(
            name = "idx_group_votes_unique_pick",
            value = ["session_id", "voter_index", "restaurant_id"],
            unique = true
        ),
        Index(
            name = "idx_group_votes_session_restaurant",
            value = ["session_id", "restaurant_id"]
        ),
        Index(
            name = "idx_group_votes_restaurant",
            value = ["restaurant_id"]
        )
    ]
)
data class GroupVoteEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "session_id")
    val sessionId: Long,

    @ColumnInfo(name = "voter_index")
    val voterIndex: Int,

    @ColumnInfo(name = "voter_name")
    val voterName: String,

    @ColumnInfo(name = "restaurant_id")
    val restaurantId: String,

    @ColumnInfo(name = "is_random_pick", defaultValue = "0")
    val isRandomPick: Boolean = false,

    @ColumnInfo(name = "voted_at")
    val votedAt: Long
)
