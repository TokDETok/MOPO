package com.sentatsentut.mopo.data.local.seed

import android.content.Context
import androidx.room.withTransaction
import com.sentatsentut.mopo.data.local.MopoDatabase
import com.sentatsentut.mopo.data.local.prefs.MopoPreferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Transactional local catalog synchronizer.
 *
 * Uses @Upsert + soft-archive (is_active = 0) so replacing or updating
 * assets/seed/mopo_catalog_jogja.json NEVER deletes user food_expenses,
 * favorites, user_profile, decision_history, or group_votes.
 */
class CatalogSeedManager(
    private val context: Context,
    private val database: MopoDatabase,
    private val preferences: MopoPreferencesDataStore
) {
    private val syncMutex = Mutex()

    suspend fun syncCatalogIfNeeded(): Boolean = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val payload = CatalogSeedLoader.loadFromAssets(context, now) ?: return@withContext false

            val currentVersion = preferences.getSnapshot().catalogSeedVersion
            val activeCount = database.restaurantDao().countActive()
            if (payload.seedVersion <= currentVersion && activeCount > 0) {
                return@withContext true
            }

            database.withTransaction {
                val restaurantDao = database.restaurantDao()
                val menuDao = database.menuItemDao()
                val reviewDao = database.reviewLinkDao()

                // 1. Safe @Upsert (never DELETE+INSERT like REPLACE, so FK CASCADE on favorites is never triggered)
                restaurantDao.upsertAll(payload.restaurants)
                menuDao.upsertAll(payload.menuItems)
                reviewDao.upsertAll(payload.reviewLinks)

                // 2. Clean up obsolete catalog rows safely on FULL_SWAP
                if (payload.replaceMode.equals("FULL_SWAP", ignoreCase = true)) {
                    val incomingRestaurantIds = payload.restaurants.map { it.id }
                    val incomingMenuIds = payload.menuItems.map { it.id }
                    val incomingReviewIds = payload.reviewLinks.map { it.id }

                    if (incomingRestaurantIds.isNotEmpty() && incomingMenuIds.isNotEmpty()) {
                        menuDao.deleteObsoleteMenus(incomingRestaurantIds, incomingMenuIds)
                    }
                    if (incomingRestaurantIds.isNotEmpty() && incomingReviewIds.isNotEmpty()) {
                        reviewDao.deleteObsoleteReviews(incomingRestaurantIds, incomingReviewIds)
                    }

                    val obsoleteIds = restaurantDao.getActiveIdsNotIn(incomingRestaurantIds)
                    if (obsoleteIds.isNotEmpty()) {
                        // Delete only entries not referenced by favorites or group_votes
                        restaurantDao.deleteUnreferencedByIds(obsoleteIds)
                        // Soft-archive any remaining referenced entries to keep user data intact
                        restaurantDao.archiveByIds(obsoleteIds, now)
                    }
                }
            }

            preferences.setCatalogSeedVersion(payload.seedVersion)
            true
        }
    }
}
