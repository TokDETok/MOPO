package com.sentatsentut.mopo.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.sentatsentut.mopo.data.local.dao.AccountDao
import com.sentatsentut.mopo.data.local.dao.DecisionHistoryDao
import com.sentatsentut.mopo.data.local.dao.FavoriteDao
import com.sentatsentut.mopo.data.local.dao.FoodExpenseDao
import com.sentatsentut.mopo.data.local.dao.GroupPollDao
import com.sentatsentut.mopo.data.local.dao.MenuItemDao
import com.sentatsentut.mopo.data.local.dao.RestaurantDao
import com.sentatsentut.mopo.data.local.dao.ReviewLinkDao
import com.sentatsentut.mopo.data.local.dao.UserProfileDao
import com.sentatsentut.mopo.data.local.entity.AccountSettingsEntity
import com.sentatsentut.mopo.data.local.entity.DecisionHistoryEntity
import com.sentatsentut.mopo.data.local.entity.FavoriteEntity
import com.sentatsentut.mopo.data.local.entity.FoodExpenseEntity
import com.sentatsentut.mopo.data.local.entity.GroupSessionEntity
import com.sentatsentut.mopo.data.local.entity.GroupVoteEntity
import com.sentatsentut.mopo.data.local.entity.MenuItemEntity
import com.sentatsentut.mopo.data.local.entity.RestaurantEntity
import com.sentatsentut.mopo.data.local.entity.ReviewLinkEntity
import com.sentatsentut.mopo.data.local.entity.UserAccountEntity
import com.sentatsentut.mopo.data.local.entity.UserHabitsEntity
import com.sentatsentut.mopo.data.local.entity.UserProfileEntity

@Database(
    entities = [
        RestaurantEntity::class,
        MenuItemEntity::class,
        ReviewLinkEntity::class,
        GroupSessionEntity::class,
        GroupVoteEntity::class,
        FoodExpenseEntity::class,
        UserProfileEntity::class,
        FavoriteEntity::class,
        DecisionHistoryEntity::class,
        UserAccountEntity::class,
        AccountSettingsEntity::class,
        UserHabitsEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(MopoTypeConverters::class)
abstract class MopoDatabase : RoomDatabase() {

    abstract fun restaurantDao(): RestaurantDao
    abstract fun menuItemDao(): MenuItemDao
    abstract fun reviewLinkDao(): ReviewLinkDao
    abstract fun groupPollDao(): GroupPollDao
    abstract fun foodExpenseDao(): FoodExpenseDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun decisionHistoryDao(): DecisionHistoryDao
    abstract fun accountDao(): AccountDao

    companion object {
        const val DATABASE_NAME = "mopo_local.db"

        fun build(context: Context): MopoDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                MopoDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(*MopoMigrations.ALL_MIGRATIONS)
                .build()
        }
    }
}
