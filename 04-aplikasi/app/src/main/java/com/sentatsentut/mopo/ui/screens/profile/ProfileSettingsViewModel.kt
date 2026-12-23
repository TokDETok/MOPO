package com.sentatsentut.mopo.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sentatsentut.mopo.data.local.prefs.MopoPreferences
import com.sentatsentut.mopo.data.repository.AuthRepository
import com.sentatsentut.mopo.data.repository.SyncStatus
import com.sentatsentut.mopo.data.repository.UserRepository
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.BackendSyncStatus
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.ThemeMode
import com.sentatsentut.mopo.domain.model.UserHabitsSummary
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.util.InputValidators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileDraftState(
    val boundAccountId: String = "",
    val displayName: String = "Pengguna MOPO",
    val selectedAreaCode: String = JogjaArea.ALL_DIY_CODE,
    val dailyBudgetText: String = "50000",
    val monthlyBudgetText: String = "1500000",
    val validationError: ValidationError? = null
)

data class BackendUrlDraftState(
    val initialized: Boolean = false,
    val urlText: String = MopoPreferences.DEFAULT_BACKEND_BASE_URL,
    val urlError: ValidationError? = null
)

data class ProfileSettingsUiState(
    val activeAccountId: String = "",
    val username: String = "",
    val email: String? = null,
    val savedName: String = "Pengguna MOPO",
    val savedAreaCode: String = JogjaArea.ALL_DIY_CODE,
    val savedDailyBudgetIdr: Long = 50_000L,
    val savedMonthlyBudgetIdr: Long = 1_500_000L,
    val favoriteCount: Int = 0,
    val historyCount: Int = 0,
    val language: AppLanguage = AppLanguage.INDONESIAN,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val useLocalGps: Boolean = true,
    val habits: UserHabitsSummary = UserHabitsSummary(),
    val backendStatus: BackendSyncStatus = BackendSyncStatus.OFFLINE_LOCAL,
    val backendUrlText: String = MopoPreferences.DEFAULT_BACKEND_BASE_URL,
    val backendUrlError: ValidationError? = null,
    val lastSyncAt: Long = 0L,
    val draft: ProfileDraftState = ProfileDraftState()
)

class ProfileSettingsViewModel(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _draft = MutableStateFlow(ProfileDraftState())
    private val _urlDraft = MutableStateFlow(BackendUrlDraftState())

    private val accountSnapshotFlow = combine(
        authRepository.activeAccountFlow,
        userRepository.observeProfile(),
        authRepository.activeHabitsFlow,
        authRepository.backendStatus
    ) { account, profile, habits, syncStatus ->
        AccountQuad(account, profile, habits, syncStatus)
    }

    private val countsAndPrefsFlow = combine(
        userRepository.preferencesFlow,
        userRepository.observeFavoriteCount(),
        userRepository.observeHistoryCount()
    ) { prefs, favCount, histCount ->
        Triple(prefs, favCount, histCount)
    }

    val uiState: StateFlow<ProfileSettingsUiState> = combine(
        accountSnapshotFlow,
        countsAndPrefsFlow,
        _draft,
        _urlDraft
    ) { (account, profile, habits, syncStatus), (prefs, favCount, histCount), draft, urlDraft ->
        val activeId = prefs.activeAccountId
        val resolvedDraft = if (draft.boundAccountId != activeId && profile != null) {
            ProfileDraftState(
                boundAccountId = activeId,
                displayName = profile.displayName,
                selectedAreaCode = profile.defaultArea,
                dailyBudgetText = profile.dailyBudgetIdr.toString(),
                monthlyBudgetText = profile.monthlyBudgetIdr.toString()
            )
        } else {
            draft
        }

        val resolvedUrl = if (!urlDraft.initialized) prefs.backendBaseUrl else urlDraft.urlText

        ProfileSettingsUiState(
            activeAccountId = activeId,
            username = account?.username ?: prefs.activeUsername,
            email = account?.email,
            savedName = account?.displayName ?: profile?.displayName ?: "Pengguna MOPO",
            savedAreaCode = profile?.defaultArea ?: JogjaArea.ALL_DIY_CODE,
            savedDailyBudgetIdr = profile?.dailyBudgetIdr ?: 50_000L,
            savedMonthlyBudgetIdr = profile?.monthlyBudgetIdr ?: 1_500_000L,
            favoriteCount = favCount,
            historyCount = histCount,
            language = prefs.language,
            themeMode = prefs.themeMode,
            useLocalGps = prefs.useLocalGps,
            habits = habits,
            backendStatus = syncStatus,
            backendUrlText = resolvedUrl,
            backendUrlError = urlDraft.urlError,
            lastSyncAt = prefs.lastSyncAt,
            draft = resolvedDraft
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileSettingsUiState()
    )

    init {
        viewModelScope.launch {
            authRepository.checkBackendHealth()
            val activeId = authRepository.getActiveAccountIdOrLegacy()
            authRepository.recomputeHabitsLocal(activeId)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { userRepository.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { userRepository.setThemeMode(mode) }
    }

    fun setUseLocalGps(enabled: Boolean) {
        viewModelScope.launch { userRepository.setUseLocalGps(enabled) }
    }

    fun onNameChanged(name: String) {
        val currentId = uiState.value.activeAccountId
        _draft.update {
            uiState.value.draft.copy(
                boundAccountId = currentId,
                displayName = name.take(InputValidators.MAX_PROFILE_NAME_LEN),
                validationError = null
            )
        }
    }

    fun onDailyBudgetChanged(raw: String) {
        val currentId = uiState.value.activeAccountId
        _draft.update {
            uiState.value.draft.copy(
                boundAccountId = currentId,
                dailyBudgetText = raw.filter { c -> c.isDigit() }.take(10),
                validationError = null
            )
        }
    }

    fun onMonthlyBudgetChanged(raw: String) {
        val currentId = uiState.value.activeAccountId
        _draft.update {
            uiState.value.draft.copy(
                boundAccountId = currentId,
                monthlyBudgetText = raw.filter { c -> c.isDigit() }.take(11),
                validationError = null
            )
        }
    }

    fun onAreaSelected(areaCode: String) {
        val currentId = uiState.value.activeAccountId
        _draft.update {
            uiState.value.draft.copy(
                boundAccountId = currentId,
                selectedAreaCode = areaCode,
                validationError = null
            )
        }
    }

    fun onBackendUrlChanged(value: String) {
        _urlDraft.value = BackendUrlDraftState(
            initialized = true,
            urlText = value.take(120),
            urlError = null
        )
    }

    fun saveBackendUrl(onSaved: () -> Unit) {
        val raw = uiState.value.backendUrlText
        viewModelScope.launch {
            val err = authRepository.updateBackendBaseUrl(raw)
            if (err != null) {
                _urlDraft.update { it.copy(initialized = true, urlError = err) }
            } else {
                _urlDraft.update { it.copy(initialized = false, urlError = null) }
                onSaved()
            }
        }
    }

    fun syncNow(onComplete: (status: SyncStatus) -> Unit) {
        viewModelScope.launch {
            val result = authRepository.syncNow()
            onComplete(result.status)
        }
    }

    fun saveProfile(onSaved: () -> Unit) {
        val current = uiState.value.draft
        val daily = InputValidators.parsePositiveRupiah(current.dailyBudgetText)
        val monthly = InputValidators.parsePositiveRupiah(current.monthlyBudgetText)
        val err = InputValidators.validateProfile(current.displayName, daily, monthly)
        if (err != null) {
            _draft.value = current.copy(
                boundAccountId = uiState.value.activeAccountId,
                validationError = err
            )
            return
        }

        viewModelScope.launch {
            val saveErr = userRepository.saveProfile(
                displayName = current.displayName,
                defaultAreaCode = current.selectedAreaCode,
                dailyBudgetIdr = daily,
                monthlyBudgetIdr = monthly,
                markOnboardingDone = true
            )
            _draft.value = current.copy(
                boundAccountId = uiState.value.activeAccountId,
                validationError = saveErr
            )
            if (saveErr == null) {
                onSaved()
            }
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            _draft.value = ProfileDraftState()
            onLoggedOut()
        }
    }

    private data class AccountQuad(
        val account: com.sentatsentut.mopo.data.local.entity.UserAccountEntity?,
        val profile: com.sentatsentut.mopo.data.local.entity.UserProfileEntity?,
        val habits: UserHabitsSummary,
        val status: BackendSyncStatus
    )

    class Factory(
        private val userRepository: UserRepository,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileSettingsViewModel(userRepository, authRepository) as T
        }
    }
}
