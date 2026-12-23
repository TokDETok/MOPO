package com.sentatsentut.mopo.ui.screens.solo

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sentatsentut.mopo.data.repository.CatalogRepository
import com.sentatsentut.mopo.data.repository.ExpenseRepository
import com.sentatsentut.mopo.data.repository.UserRepository
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.RestaurantCardModel
import com.sentatsentut.mopo.domain.model.ReviewLinkModel
import com.sentatsentut.mopo.domain.model.SoloSortMode
import com.sentatsentut.mopo.domain.util.LocationHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SoloFilterState(
    val category: FoodCategory? = null,
    val area: JogjaArea? = null,
    val maxBudgetIdr: Long? = null,
    val sortMode: SoloSortMode = SoloSortMode.NEAREST
)

data class ReviewDialogState(
    val restaurantName: String,
    val imageAssetName: String,
    val category: FoodCategory,
    val reviews: List<ReviewLinkModel>
)

data class SoloHomeUiState(
    val userName: String = "Pengguna MOPO",
    val dailyBudgetIdr: Long = 50_000L,
    val spentTodayIdr: Long = 0L,
    val favoriteCount: Int = 0,
    val filter: SoloFilterState = SoloFilterState(),
    val restaurants: List<RestaurantCardModel> = emptyList(),
    val quickPickResult: RestaurantCardModel? = null,
    val reviewDialog: ReviewDialogState? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class SoloHomeViewModel(
    private val appContext: Context,
    private val catalogRepository: CatalogRepository,
    private val expenseRepository: ExpenseRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(SoloFilterState())
    private val _quickPick = MutableStateFlow<RestaurantCardModel?>(null)
    private val _reviewDialog = MutableStateFlow<ReviewDialogState?>(null)
    private var lastQuickPickId: String? = null

    private val filteredRestaurantsFlow = combine(
        _filter,
        userRepository.observeProfile(),
        userRepository.preferencesFlow
    ) { filter, profile, prefs ->
        val refCoord = when {
            filter.area != null -> LocationHelper.referenceCoordinateForArea(filter.area.name)
            prefs.useLocalGps -> LocationHelper.getEphemeralDeviceCoordinateOrNull(appContext)
                ?: LocationHelper.referenceCoordinateForArea(profile?.defaultArea)
            else -> LocationHelper.referenceCoordinateForArea(profile?.defaultArea)
        }
        filter to refCoord
    }.flatMapLatest { (filter, refCoord) ->
        catalogRepository.observeFilteredRestaurants(
            category = filter.category,
            area = filter.area,
            maxBudgetIdr = filter.maxBudgetIdr,
            sortMode = filter.sortMode,
            referenceCoordinate = refCoord
        )
    }

    private val headerDataFlow = combine(
        userRepository.observeProfile(),
        expenseRepository.observeTodayTotal(),
        userRepository.observeFavoriteCount()
    ) { profile, spentToday, favCount ->
        Triple(profile, spentToday, favCount)
    }

    val uiState: StateFlow<SoloHomeUiState> = combine(
        headerDataFlow,
        _filter,
        filteredRestaurantsFlow,
        _quickPick,
        _reviewDialog
    ) { (profile, spentToday, favCount), filter, restaurants, quickPick, reviewDialog ->
        SoloHomeUiState(
            userName = profile?.displayName ?: "Pengguna MOPO",
            dailyBudgetIdr = profile?.dailyBudgetIdr ?: 50_000L,
            spentTodayIdr = spentToday,
            favoriteCount = favCount,
            filter = filter,
            restaurants = restaurants,
            quickPickResult = quickPick,
            reviewDialog = reviewDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SoloHomeUiState()
    )

    fun selectCategory(category: FoodCategory?) {
        _filter.update { it.copy(category = category) }
    }

    fun selectArea(area: JogjaArea?) {
        _filter.update { it.copy(area = area) }
        viewModelScope.launch {
            userRepository.setLastSelectedArea(area?.name ?: JogjaArea.ALL_DIY_CODE)
        }
    }

    fun setMaxBudget(maxBudgetIdr: Long?) {
        _filter.update { it.copy(maxBudgetIdr = maxBudgetIdr) }
    }

    fun setSortMode(sortMode: SoloSortMode) {
        _filter.update { it.copy(sortMode = sortMode) }
    }

    fun resetFilters() {
        _filter.value = SoloFilterState()
    }

    fun increaseBudgetByTenK() {
        _filter.update { current ->
            val curr = current.maxBudgetIdr ?: return@update current
            val next = curr + 10_000L
            current.copy(maxBudgetIdr = if (next >= 40_000L) null else next)
        }
    }

    fun triggerQuickPick() {
        val currentList = uiState.value.restaurants
        if (currentList.isEmpty()) return
        viewModelScope.launch {
            val picked = catalogRepository.getSmartRandomPick(
                candidates = currentList,
                excludeLastPickedId = lastQuickPickId
            )
            lastQuickPickId = picked?.id
            _quickPick.value = picked
        }
    }

    fun dismissQuickPick() {
        _quickPick.value = null
    }

    fun toggleFavorite(restaurantId: String, onToggled: (Boolean) -> Unit) {
        viewModelScope.launch {
            val added = catalogRepository.toggleFavorite(restaurantId)
            onToggled(added)
        }
    }

    fun openReviewsDialog(restaurant: RestaurantCardModel) {
        viewModelScope.launch {
            val links = catalogRepository.getReviewLinksOnce(restaurant.id)
            if (links.isNotEmpty()) {
                _reviewDialog.value = ReviewDialogState(
                    restaurantName = restaurant.name,
                    imageAssetName = restaurant.imageAssetName,
                    category = restaurant.primaryCategory,
                    reviews = links
                )
            }
        }
    }

    fun dismissReviewsDialog() {
        _reviewDialog.value = null
    }

    fun recordSoloPick(restaurant: RestaurantCardModel, onRecorded: (Long) -> Unit) {
        viewModelScope.launch {
            val historyId = userRepository.recordSoloDecision(
                restaurantId = restaurant.id,
                restaurantName = restaurant.name,
                category = restaurant.primaryCategory,
                areaCode = restaurant.area.name,
                estimatedPriceIdr = restaurant.signatureMenuPriceIdr
            )
            _quickPick.value = null
            onRecorded(historyId)
        }
    }

    class Factory(
        private val appContext: Context,
        private val catalogRepository: CatalogRepository,
        private val expenseRepository: ExpenseRepository,
        private val userRepository: UserRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SoloHomeViewModel(
                appContext = appContext,
                catalogRepository = catalogRepository,
                expenseRepository = expenseRepository,
                userRepository = userRepository
            ) as T
        }
    }
}
