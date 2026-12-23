package com.sentatsentut.mopo.data.repository

import com.sentatsentut.mopo.data.local.dao.AccountDao
import com.sentatsentut.mopo.data.local.dao.DecisionHistoryDao
import com.sentatsentut.mopo.data.local.dao.DecisionHistoryItemProjection
import com.sentatsentut.mopo.data.local.dao.FavoriteDao
import com.sentatsentut.mopo.data.local.dao.FavoriteRestaurantProjection
import com.sentatsentut.mopo.data.local.dao.UserProfileDao
import com.sentatsentut.mopo.data.local.entity.AccountSettingsEntity
import com.sentatsentut.mopo.data.local.entity.DecisionHistoryEntity
import com.sentatsentut.mopo.data.local.entity.FavoriteEntity
import com.sentatsentut.mopo.data.local.entity.UserAccountEntity
import com.sentatsentut.mopo.data.local.entity.UserProfileEntity
import com.sentatsentut.mopo.data.local.prefs.MopoPreferences
import com.sentatsentut.mopo.data.local.prefs.MopoPreferencesDataStore
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.DecisionMode
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.HabitEventType
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.RestaurantCardModel
import com.sentatsentut.mopo.domain.model.ThemeMode
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.util.InputValidators
import com.sentatsentut.mopo.domain.util.LocalCoordinate
import com.sentatsentut.mopo.domain.util.LocationHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class UserRepository(
    private val userProfileDao: UserProfileDao,
    private val accountDao: AccountDao,
    private val favoriteDao: FavoriteDao,
    private val decisionHistoryDao: DecisionHistoryDao,
    private val preferences: MopoPreferencesDataStore,
    private val authRepository: AuthRepository
) {

    val preferencesFlow: Flow<MopoPreferences> = preferences.preferencesFlow

    private fun activeAccountIdFlow(): Flow<String> =
        preferences.activeAccountIdFlow.map { it.ifBlank { UserAccountEntity.LEGACY_DEFAULT_ACCOUNT_ID } }

    /**
     * Observes active account profile & budget settings cleanly mapped to UserProfileEntity
     * so all screens automatically react when switching accounts.
     */
    fun observeProfile(): Flow<UserProfileEntity?> {
        // Saat tidak ada sesi aktif (logout), jangan memancarkan cache singleton user_profile akun lama.
        return preferences.activeAccountIdFlow.flatMapLatest { accountId ->
            if (accountId.isBlank()) {
                flowOf(null)
            } else {
                combine(
                    accountDao.observeAccountById(accountId),
                    accountDao.observeSettings(accountId)
                ) { account, settings ->
                    if (account != null && settings != null) {
                        UserProfileEntity(
                            id = UserProfileEntity.SINGLETON_ID,
                            displayName = account.displayName,
                            defaultArea = settings.defaultArea,
                            dailyBudgetIdr = settings.dailyBudgetIdr,
                            monthlyBudgetIdr = settings.monthlyBudgetIdr,
                            createdAt = account.createdAt,
                            updatedAt = settings.updatedAt
                        )
                    } else {
                        null
                    }
                }
            }
        }
    }

    suspend fun getProfileOnce(): UserProfileEntity? {
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        val account = accountDao.getAccountById(accountId)
        val settings = accountDao.getSettingsOnce(accountId)
        return if (account != null && settings != null) {
            UserProfileEntity(
                id = UserProfileEntity.SINGLETON_ID,
                displayName = account.displayName,
                defaultArea = settings.defaultArea,
                dailyBudgetIdr = settings.dailyBudgetIdr,
                monthlyBudgetIdr = settings.monthlyBudgetIdr,
                createdAt = account.createdAt,
                updatedAt = settings.updatedAt
            )
        } else {
            userProfileDao.getProfileOnce()
        }
    }

    suspend fun saveProfile(
        displayName: String,
        defaultAreaCode: String,
        dailyBudgetIdr: Long?,
        monthlyBudgetIdr: Long?,
        markOnboardingDone: Boolean = false
    ): ValidationError? {
        val error = InputValidators.validateProfile(displayName, dailyBudgetIdr, monthlyBudgetIdr)
        if (error != null) return error

        val now = System.currentTimeMillis()
        val cleanName = displayName.trim().take(InputValidators.MAX_PROFILE_NAME_LEN)
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        val prefsSnap = preferences.getSnapshot()

        val existingLegacy = userProfileDao.getProfileOnce()
        userProfileDao.upsert(
            UserProfileEntity(
                id = UserProfileEntity.SINGLETON_ID,
                displayName = cleanName,
                defaultArea = defaultAreaCode,
                dailyBudgetIdr = dailyBudgetIdr!!,
                monthlyBudgetIdr = monthlyBudgetIdr!!,
                createdAt = existingLegacy?.createdAt ?: now,
                updatedAt = now
            )
        )

        if (accountDao.getAccountById(accountId) != null) {
            accountDao.updateDisplayName(accountId, cleanName)
            val prevSettings = accountDao.getSettingsOnce(accountId)
            val updatedSettings = (prevSettings ?: AccountSettingsEntity(
                accountId = accountId,
                languageCode = prefsSnap.language.code,
                themeMode = prefsSnap.themeMode.code,
                useGps = prefsSnap.useLocalGps,
                updatedAt = now
            )).copy(
                defaultArea = defaultAreaCode,
                dailyBudgetIdr = dailyBudgetIdr,
                monthlyBudgetIdr = monthlyBudgetIdr,
                onboardingCompleted = if (markOnboardingDone) true else (prevSettings?.onboardingCompleted ?: false),
                updatedAt = now
            )
            accountDao.upsertSettings(updatedSettings)
            authRepository.pushSettingsAsync(accountId, cleanName, updatedSettings)
        }

        if (markOnboardingDone) {
            preferences.setOnboardingCompleted(true)
        }
        return null
    }

    suspend fun skipOnboardingWithDefaults(language: AppLanguage) {
        val now = System.currentTimeMillis()
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        val account = accountDao.getAccountById(accountId)
        val defaultName = account?.displayName
            ?: if (language == AppLanguage.INDONESIAN) "Pengguna MOPO" else "MOPO User"
        val existingSettings = accountDao.getSettingsOnce(accountId)
        val daily = existingSettings?.dailyBudgetIdr ?: 50_000L
        val monthly = existingSettings?.monthlyBudgetIdr ?: 1_500_000L
        val area = existingSettings?.defaultArea ?: JogjaArea.ALL_DIY_CODE

        saveProfile(
            displayName = defaultName,
            defaultAreaCode = area,
            dailyBudgetIdr = daily,
            monthlyBudgetIdr = monthly,
            markOnboardingDone = true
        )
    }

    suspend fun updateBudgets(
        dailyBudgetIdr: Long?,
        monthlyBudgetIdr: Long?
    ): ValidationError? {
        val error = InputValidators.validateBudgets(dailyBudgetIdr, monthlyBudgetIdr)
        if (error != null) return error

        val now = System.currentTimeMillis()
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        val existingLegacy = userProfileDao.getProfileOnce()
        if (existingLegacy == null) {
            userProfileDao.upsert(
                UserProfileEntity(
                    id = UserProfileEntity.SINGLETON_ID,
                    displayName = "Pengguna MOPO",
                    defaultArea = JogjaArea.ALL_DIY_CODE,
                    dailyBudgetIdr = dailyBudgetIdr!!,
                    monthlyBudgetIdr = monthlyBudgetIdr!!,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            userProfileDao.updateBudgets(
                dailyBudgetIdr = dailyBudgetIdr!!,
                monthlyBudgetIdr = monthlyBudgetIdr!!,
                updatedAt = now
            )
        }

        if (accountDao.getAccountById(accountId) != null) {
            val prev = accountDao.getSettingsOnce(accountId)
            if (prev != null) {
                val updated = prev.copy(
                    dailyBudgetIdr = dailyBudgetIdr!!,
                    monthlyBudgetIdr = monthlyBudgetIdr!!,
                    updatedAt = now
                )
                accountDao.upsertSettings(updated)
                authRepository.pushSettingsAsync(accountId, null, updated)
            } else {
                accountDao.updateBudgets(accountId, dailyBudgetIdr!!, monthlyBudgetIdr!!, now)
            }
        }
        return null
    }

    suspend fun setLanguage(language: AppLanguage) {
        preferences.setLanguage(language)
        updateAccountSettingField { it.copy(languageCode = language.code, updatedAt = System.currentTimeMillis()) }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        preferences.setThemeMode(themeMode)
        updateAccountSettingField { it.copy(themeMode = themeMode.code, updatedAt = System.currentTimeMillis()) }
    }

    suspend fun setUseLocalGps(enabled: Boolean) {
        preferences.setUseLocalGps(enabled)
        updateAccountSettingField { it.copy(useGps = enabled, updatedAt = System.currentTimeMillis()) }
    }

    suspend fun setLastSelectedArea(areaCode: String) = preferences.setLastSelectedArea(areaCode)

    private suspend fun updateAccountSettingField(
        transform: (AccountSettingsEntity) -> AccountSettingsEntity
    ) {
        val accountId = preferences.getSnapshot().activeAccountId
        if (accountId.isBlank()) return
        val existing = accountDao.getSettingsOnce(accountId) ?: return
        val updated = transform(existing)
        accountDao.upsertSettings(updated)
        authRepository.pushSettingsAsync(accountId, null, updated)
    }

    fun observeFavoriteCount(): Flow<Int> =
        activeAccountIdFlow().flatMapLatest { favoriteDao.observeFavoriteCount(it) }

    fun observeHistoryCount(): Flow<Int> =
        activeAccountIdFlow().flatMapLatest { decisionHistoryDao.observeHistoryCount(it) }

    fun observeFavorites(referenceCoordinate: LocalCoordinate): Flow<List<RestaurantCardModel>> {
        return activeAccountIdFlow().flatMapLatest { accountId ->
            favoriteDao.observeFavoriteRestaurants(accountId)
        }.map { rows ->
            rows.map { it.toCardModel(referenceCoordinate) }
        }
    }

    suspend fun removeFavorite(restaurantId: String) {
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        favoriteDao.deleteByAccountAndRestaurant(accountId, restaurantId)
    }

    suspend fun addFavorite(restaurantId: String) {
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        favoriteDao.upsert(
            FavoriteEntity(
                accountId = accountId,
                restaurantId = restaurantId,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    fun observeDecisionHistory(modeFilter: DecisionMode? = null): Flow<List<DecisionHistoryItemProjection>> {
        return activeAccountIdFlow().flatMapLatest { accountId ->
            if (modeFilter == null) {
                decisionHistoryDao.observeAllWithExpenseFlag(accountId)
            } else {
                decisionHistoryDao.observeByModeWithExpenseFlag(accountId, modeFilter)
            }
        }
    }

    suspend fun recordSoloDecision(
        restaurantId: String,
        restaurantName: String,
        category: FoodCategory,
        areaCode: String,
        estimatedPriceIdr: Long?
    ): Long {
        val now = System.currentTimeMillis()
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        val id = decisionHistoryDao.insert(
            DecisionHistoryEntity(
                accountId = accountId,
                mode = DecisionMode.SOLO,
                restaurantId = restaurantId,
                restaurantNameSnapshot = restaurantName,
                categorySnapshot = category,
                areaSnapshot = areaCode,
                estimatedPriceIdr = estimatedPriceIdr,
                groupSessionId = null,
                memberCount = null,
                decidedAt = now
            )
        )
        authRepository.recomputeHabitsAndPostEventAsync(
            accountId = accountId,
            eventType = HabitEventType.SOLO_DECISION,
            category = category.name,
            area = areaCode,
            restaurantId = restaurantId,
            restaurantName = restaurantName,
            amountIdr = estimatedPriceIdr,
            occurredAt = now
        )
        return id
    }

    suspend fun deleteDecisionHistoryItem(id: Long) {
        decisionHistoryDao.deleteById(id)
        authRepository.recomputeHabitsLocal(authRepository.getActiveAccountIdOrLegacy())
    }

    suspend fun clearAllDecisionHistory() {
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        decisionHistoryDao.deleteAllByAccount(accountId)
        authRepository.recomputeHabitsLocal(accountId)
    }

    private fun FavoriteRestaurantProjection.toCardModel(ref: LocalCoordinate): RestaurantCardModel {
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
            isFavorite = true,
            reviewCount = reviewCount,
            firstReviewUrl = firstReviewUrl,
            firstReviewHandle = firstReviewHandle,
            firstReviewTitleId = firstReviewTitleId,
            firstReviewTitleEn = firstReviewTitleEn,
            distanceKm = LocationHelper.haversineKm(ref.latitude, ref.longitude, latitude, longitude)
        )
    }
}
