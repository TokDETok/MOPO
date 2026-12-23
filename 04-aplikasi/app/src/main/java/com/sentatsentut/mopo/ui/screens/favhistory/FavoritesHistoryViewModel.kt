package com.sentatsentut.mopo.ui.screens.favhistory

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sentatsentut.mopo.data.local.dao.DecisionHistoryItemProjection
import com.sentatsentut.mopo.data.repository.CatalogRepository
import com.sentatsentut.mopo.data.repository.UserRepository
import com.sentatsentut.mopo.domain.model.DecisionMode
import com.sentatsentut.mopo.domain.model.RestaurantCardModel
import com.sentatsentut.mopo.domain.util.LocationHelper
import com.sentatsentut.mopo.ui.screens.solo.ReviewDialogState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FavoritesHistoryUiState(
    val favorites: List<RestaurantCardModel> = emptyList(),
    val history: List<DecisionHistoryItemProjection> = emptyList(),
    val historyModeFilter: DecisionMode? = null,
    val reviewDialog: ReviewDialogState? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesHistoryViewModel(
    private val appContext: Context,
    private val userRepository: UserRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _historyModeFilter = MutableStateFlow<DecisionMode?>(null)
    private val _reviewDialog = MutableStateFlow<ReviewDialogState?>(null)

    private val favoritesFlow = combine(
        userRepository.observeProfile(),
        userRepository.preferencesFlow
    ) { profile, prefs ->
        if (prefs.useLocalGps) {
            LocationHelper.getEphemeralDeviceCoordinateOrNull(appContext)
                ?: LocationHelper.referenceCoordinateForArea(profile?.defaultArea)
        } else {
            LocationHelper.referenceCoordinateForArea(profile?.defaultArea)
        }
    }.flatMapLatest { refCoord ->
        userRepository.observeFavorites(refCoord)
    }

    private val historyFlow = _historyModeFilter.flatMapLatest { filter ->
        userRepository.observeDecisionHistory(filter)
    }

    val uiState: StateFlow<FavoritesHistoryUiState> = combine(
        favoritesFlow,
        historyFlow,
        _historyModeFilter,
        _reviewDialog
    ) { favs, hist, modeFilter, reviewDialog ->
        FavoritesHistoryUiState(
            favorites = favs,
            history = hist,
            historyModeFilter = modeFilter,
            reviewDialog = reviewDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesHistoryUiState()
    )

    fun setHistoryModeFilter(mode: DecisionMode?) {
        _historyModeFilter.value = mode
    }

    fun removeFavorite(restaurantId: String, onRemoved: () -> Unit) {
        viewModelScope.launch {
            userRepository.removeFavorite(restaurantId)
            onRemoved()
        }
    }

    fun restoreFavorite(restaurantId: String) {
        viewModelScope.launch {
            userRepository.addFavorite(restaurantId)
        }
    }

    fun deleteHistoryItem(id: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            userRepository.deleteDecisionHistoryItem(id)
            onDeleted()
        }
    }

    fun clearAllHistory(onCleared: () -> Unit) {
        viewModelScope.launch {
            userRepository.clearAllDecisionHistory()
            onCleared()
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

    class Factory(
        private val appContext: Context,
        private val userRepository: UserRepository,
        private val catalogRepository: CatalogRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FavoritesHistoryViewModel(
                appContext = appContext,
                userRepository = userRepository,
                catalogRepository = catalogRepository
            ) as T
        }
    }
}
