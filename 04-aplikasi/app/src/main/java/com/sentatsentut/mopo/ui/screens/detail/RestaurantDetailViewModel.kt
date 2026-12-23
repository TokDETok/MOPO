package com.sentatsentut.mopo.ui.screens.detail

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sentatsentut.mopo.data.repository.CatalogRepository
import com.sentatsentut.mopo.data.repository.UserRepository
import com.sentatsentut.mopo.domain.model.RestaurantDetailModel
import com.sentatsentut.mopo.domain.util.LocationHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RestaurantDetailUiState(
    val detail: RestaurantDetailModel? = null,
    val selectedMenuIds: Set<String> = emptySet(),
    val isLoading: Boolean = true
) {
    val selectedTotalIdr: Long
        get() {
            val menus = detail?.menus ?: return 0L
            return menus.filter { it.id in selectedMenuIds }.sumOf { it.priceIdr }
        }

    val selectedMenuSummary: String
        get() {
            val d = detail ?: return ""
            val chosen = d.menus.filter { it.id in selectedMenuIds }
            return if (chosen.isNotEmpty()) {
                chosen.joinToString(" + ") { it.name }
            } else {
                d.restaurant.signatureMenuName
            }
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RestaurantDetailViewModel(
    private val restaurantId: String,
    private val appContext: Context,
    private val catalogRepository: CatalogRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _selectedMenuIds = MutableStateFlow<Set<String>>(emptySet())

    private val detailFlow = combine(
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
        catalogRepository.observeRestaurantDetail(restaurantId, refCoord)
    }

    val uiState: StateFlow<RestaurantDetailUiState> = combine(
        detailFlow,
        _selectedMenuIds
    ) { detail, selectedIds ->
        RestaurantDetailUiState(
            detail = detail,
            selectedMenuIds = selectedIds,
            isLoading = detail == null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RestaurantDetailUiState()
    )

    fun toggleMenuSelection(menuId: String) {
        _selectedMenuIds.update { current ->
            if (menuId in current) current - menuId else current + menuId
        }
    }

    fun toggleFavorite(onToggled: (Boolean) -> Unit) {
        viewModelScope.launch {
            val added = catalogRepository.toggleFavorite(restaurantId)
            onToggled(added)
        }
    }

    fun recordDecision(onRecorded: (Long) -> Unit) {
        val state = uiState.value
        val restaurant = state.detail?.restaurant ?: return
        val amount = if (state.selectedTotalIdr > 0L) {
            state.selectedTotalIdr
        } else {
            restaurant.signatureMenuPriceIdr
        }
        viewModelScope.launch {
            val historyId = userRepository.recordSoloDecision(
                restaurantId = restaurant.id,
                restaurantName = restaurant.name,
                category = restaurant.primaryCategory,
                areaCode = restaurant.area.name,
                estimatedPriceIdr = amount
            )
            onRecorded(historyId)
        }
    }

    class Factory(
        private val restaurantId: String,
        private val appContext: Context,
        private val catalogRepository: CatalogRepository,
        private val userRepository: UserRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RestaurantDetailViewModel(
                restaurantId = restaurantId,
                appContext = appContext,
                catalogRepository = catalogRepository,
                userRepository = userRepository
            ) as T
        }
    }
}
