package com.sentatsentut.mopo.data.repository

import com.sentatsentut.mopo.data.local.dao.DecisionHistoryDao
import com.sentatsentut.mopo.data.local.dao.FavoriteDao
import com.sentatsentut.mopo.data.local.dao.MenuItemDao
import com.sentatsentut.mopo.data.local.dao.RestaurantCardProjection
import com.sentatsentut.mopo.data.local.dao.RestaurantDao
import com.sentatsentut.mopo.data.local.dao.RestaurantSuggestionProjection
import com.sentatsentut.mopo.data.local.dao.ReviewLinkDao
import com.sentatsentut.mopo.data.local.entity.FavoriteEntity
import com.sentatsentut.mopo.data.local.entity.MenuItemEntity
import com.sentatsentut.mopo.data.local.entity.RestaurantEntity
import com.sentatsentut.mopo.data.local.entity.ReviewLinkEntity
import com.sentatsentut.mopo.data.local.entity.UserAccountEntity
import com.sentatsentut.mopo.data.local.prefs.MopoPreferencesDataStore
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.HabitEventType
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.MenuItemModel
import com.sentatsentut.mopo.domain.model.RestaurantCardModel
import com.sentatsentut.mopo.domain.model.RestaurantDetailModel
import com.sentatsentut.mopo.domain.model.ReviewLinkModel
import com.sentatsentut.mopo.domain.model.SoloSortMode
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.domain.util.LocalCoordinate
import com.sentatsentut.mopo.domain.util.LocationHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogRepository(
    private val restaurantDao: RestaurantDao,
    private val menuItemDao: MenuItemDao,
    private val reviewLinkDao: ReviewLinkDao,
    private val favoriteDao: FavoriteDao,
    private val decisionHistoryDao: DecisionHistoryDao,
    private val preferences: MopoPreferencesDataStore,
    private val authRepository: AuthRepository
) {

    private fun activeAccountIdFlow(): Flow<String> =
        preferences.activeAccountIdFlow.map { it.ifBlank { UserAccountEntity.LEGACY_DEFAULT_ACCOUNT_ID } }

    fun observeFilteredRestaurants(
        category: FoodCategory?,
        area: JogjaArea?,
        maxBudgetIdr: Long?,
        sortMode: SoloSortMode,
        referenceCoordinate: LocalCoordinate
    ): Flow<List<RestaurantCardModel>> {
        return activeAccountIdFlow().flatMapLatest { accountId ->
            restaurantDao.observeFilteredRestaurants(
                accountId = accountId,
                category = category,
                area = area,
                maxBudgetIdr = maxBudgetIdr,
                sortByCheapest = sortMode == SoloSortMode.CHEAPEST
            )
        }.map { list ->
            val mapped = list.map { it.toDomain(referenceCoordinate) }
            when (sortMode) {
                SoloSortMode.NEAREST -> mapped.sortedWith(
                    compareBy<RestaurantCardModel> { it.distanceKm }.thenBy { it.minPriceIdr }
                )
                SoloSortMode.CHEAPEST -> mapped.sortedWith(
                    compareBy<RestaurantCardModel> { it.signatureMenuPriceIdr }.thenBy { it.minPriceIdr }
                )
            }
        }
    }

    fun observeRestaurantDetail(
        restaurantId: String,
        referenceCoordinate: LocalCoordinate
    ): Flow<RestaurantDetailModel?> {
        val isFavFlow = activeAccountIdFlow().flatMapLatest { accountId ->
            favoriteDao.observeIsFavorite(accountId, restaurantId)
        }
        return combine(
            restaurantDao.observeRestaurantById(restaurantId),
            menuItemDao.observeByRestaurantId(restaurantId),
            reviewLinkDao.observeByRestaurantId(restaurantId),
            isFavFlow
        ) { entity, menus, reviews, isFav ->
            entity?.let {
                val card = it.toCardModel(
                    isFavorite = isFav,
                    reviews = reviews,
                    referenceCoordinate = referenceCoordinate
                )
                RestaurantDetailModel(
                    restaurant = card,
                    descriptionId = it.descriptionId,
                    descriptionEn = it.descriptionEn,
                    menus = menus.map { m -> m.toDomain() },
                    reviews = reviews.map { r -> r.toDomain() }
                )
            }
        }
    }

    suspend fun getSmartRandomPick(
        candidates: List<RestaurantCardModel>,
        excludeLastPickedId: String?
    ): RestaurantCardModel? {
        if (candidates.isEmpty()) return null
        if (candidates.size == 1) return candidates.first()

        val accountId = authRepository.getActiveAccountIdOrLegacy()
        val decidedToday = decisionHistoryDao
            .getRestaurantIdsDecidedSince(accountId, Formatters.startOfTodayMillis())
            .toSet()

        val freshPool = candidates.filter {
            it.id !in decidedToday && it.id != excludeLastPickedId
        }
        if (freshPool.isNotEmpty()) return freshPool.random()

        val notSameAsLast = candidates.filter { it.id != excludeLastPickedId }
        return if (notSameAsLast.isNotEmpty()) notSameAsLast.random() else candidates.random()
    }

    suspend fun getReviewLinksOnce(restaurantId: String): List<ReviewLinkModel> {
        return reviewLinkDao.getByRestaurantIdOnce(restaurantId).map { it.toDomain() }
    }

    suspend fun getRestaurantById(restaurantId: String): RestaurantEntity? {
        return restaurantDao.getRestaurantById(restaurantId)
    }

    fun observeAllActiveRestaurants(): Flow<List<RestaurantEntity>> {
        return restaurantDao.observeAllActiveRestaurants()
    }

    fun searchSuggestions(query: String): Flow<List<RestaurantSuggestionProjection>> {
        return restaurantDao.searchActiveRestaurantNames(query.trim())
    }

    suspend fun toggleFavorite(restaurantId: String): Boolean {
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        val currentlyFav = favoriteDao.isFavoriteOnce(accountId, restaurantId)
        return if (currentlyFav) {
            favoriteDao.deleteByAccountAndRestaurant(accountId, restaurantId)
            false
        } else {
            val now = System.currentTimeMillis()
            favoriteDao.upsert(
                FavoriteEntity(
                    accountId = accountId,
                    restaurantId = restaurantId,
                    createdAt = now
                )
            )
            val rest = restaurantDao.getRestaurantById(restaurantId)
            authRepository.recomputeHabitsAndPostEventAsync(
                accountId = accountId,
                eventType = HabitEventType.FAVORITE_ADDED,
                category = rest?.primaryCategory?.name,
                area = rest?.area?.name,
                restaurantId = restaurantId,
                restaurantName = rest?.name,
                amountIdr = null,
                occurredAt = now
            )
            true
        }
    }

    suspend fun restoreFavorite(restaurantId: String) {
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        favoriteDao.upsert(
            FavoriteEntity(
                accountId = accountId,
                restaurantId = restaurantId,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    private fun RestaurantCardProjection.toDomain(ref: LocalCoordinate): RestaurantCardModel {
        return RestaurantCardModel(
            id = id,
            name = name,
            primaryCategory = primaryCategory,
            area = area,
            address = address,
            latitude = latitude,
            longitude = longitude,
            minPriceIdr = minPriceIdr,
            maxPriceIdr = maxPriceIdr,
            openingHours = openingHours,
            signatureMenuName = signatureMenuName,
            signatureMenuPriceIdr = signatureMenuPriceIdr,
            imageAssetName = imageAssetName,
            hasRealPriceBadge = hasRealPriceBadge,
            isFavorite = isFavorite,
            reviewCount = reviewCount,
            firstReviewUrl = firstReviewUrl,
            firstReviewHandle = firstReviewHandle,
            firstReviewTitleId = firstReviewTitleId,
            firstReviewTitleEn = firstReviewTitleEn,
            distanceKm = LocationHelper.haversineKm(ref.latitude, ref.longitude, latitude, longitude)
        )
    }

    private fun RestaurantEntity.toCardModel(
        isFavorite: Boolean,
        reviews: List<ReviewLinkEntity>,
        referenceCoordinate: LocalCoordinate
    ): RestaurantCardModel {
        val firstRev = reviews.firstOrNull()
        return RestaurantCardModel(
            id = id,
            name = name,
            primaryCategory = primaryCategory,
            area = area,
            address = address,
            latitude = latitude,
            longitude = longitude,
            minPriceIdr = minPriceIdr,
            maxPriceIdr = maxPriceIdr,
            openingHours = openingHours,
            signatureMenuName = signatureMenuName,
            signatureMenuPriceIdr = signatureMenuPriceIdr,
            imageAssetName = imageAssetName,
            hasRealPriceBadge = hasRealPriceBadge,
            isFavorite = isFavorite,
            reviewCount = reviews.size,
            firstReviewUrl = firstRev?.url,
            firstReviewHandle = firstRev?.creatorHandle,
            firstReviewTitleId = firstRev?.titleId,
            firstReviewTitleEn = firstRev?.titleEn,
            distanceKm = LocationHelper.haversineKm(
                referenceCoordinate.latitude,
                referenceCoordinate.longitude,
                latitude,
                longitude
            )
        )
    }

    private fun MenuItemEntity.toDomain(): MenuItemModel = MenuItemModel(
        id = id,
        restaurantId = restaurantId,
        name = name,
        category = category,
        priceIdr = priceIdr,
        descriptionId = descriptionId,
        descriptionEn = descriptionEn,
        imageAssetName = imageAssetName,
        isSignature = isSignature,
        sortOrder = sortOrder
    )

    private fun ReviewLinkEntity.toDomain(): ReviewLinkModel = ReviewLinkModel(
        id = id,
        restaurantId = restaurantId,
        platform = platform,
        creatorHandle = creatorHandle,
        titleId = titleId,
        titleEn = titleEn,
        url = url
    )
}
