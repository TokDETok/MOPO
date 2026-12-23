package com.sentatsentut.mopo.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sentatsentut.mopo.data.repository.UserRepository
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.util.InputValidators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val displayName: String = "",
    val selectedAreaCode: String = JogjaArea.UGM_POGUNG.name,
    val dailyBudgetText: String = "50000",
    val monthlyBudgetText: String = "1500000",
    val validationError: ValidationError? = null,
    val isSaving: Boolean = false
)

class OnboardingViewModel(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = userRepository.getProfileOnce()
            if (existing != null) {
                _uiState.update {
                    it.copy(
                        displayName = existing.displayName,
                        selectedAreaCode = existing.defaultArea,
                        dailyBudgetText = existing.dailyBudgetIdr.toString(),
                        monthlyBudgetText = existing.monthlyBudgetIdr.toString()
                    )
                }
            }
        }
    }

    fun onNameChanged(value: String) {
        _uiState.update {
            it.copy(
                displayName = value.take(InputValidators.MAX_PROFILE_NAME_LEN),
                validationError = null
            )
        }
    }

    fun onAreaSelected(areaCode: String) {
        _uiState.update { it.copy(selectedAreaCode = areaCode) }
    }

    fun onDailyBudgetChanged(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(10)
        _uiState.update { it.copy(dailyBudgetText = digits, validationError = null) }
    }

    fun onMonthlyBudgetChanged(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(11)
        _uiState.update { it.copy(monthlyBudgetText = digits, validationError = null) }
    }

    fun selectDailyPreset(amountIdr: Long) {
        _uiState.update {
            it.copy(
                dailyBudgetText = amountIdr.toString(),
                monthlyBudgetText = (amountIdr * 30L).coerceAtMost(InputValidators.MAX_MONTHLY_BUDGET_IDR).toString(),
                validationError = null
            )
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            userRepository.setLanguage(language)
        }
    }

    fun saveAndContinue(language: AppLanguage, onComplete: () -> Unit) {
        val current = _uiState.value
        val nameToSave = current.displayName.trim().ifEmpty {
            if (language == AppLanguage.INDONESIAN) "Pengguna MOPO" else "MOPO User"
        }
        val daily = InputValidators.parsePositiveRupiah(current.dailyBudgetText)
        val monthly = InputValidators.parsePositiveRupiah(current.monthlyBudgetText)
            ?: daily?.times(30L)?.coerceAtMost(InputValidators.MAX_MONTHLY_BUDGET_IDR)

        val err = InputValidators.validateProfile(nameToSave, daily, monthly)
        if (err != null) {
            _uiState.update { it.copy(validationError = err) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val saveErr = userRepository.saveProfile(
                displayName = nameToSave,
                defaultAreaCode = current.selectedAreaCode,
                dailyBudgetIdr = daily,
                monthlyBudgetIdr = monthly,
                markOnboardingDone = true
            )
            _uiState.update { it.copy(isSaving = false, validationError = saveErr) }
            if (saveErr == null) {
                onComplete()
            }
        }
    }

    fun skipOnboarding(language: AppLanguage, onComplete: () -> Unit) {
        viewModelScope.launch {
            userRepository.skipOnboardingWithDefaults(language)
            onComplete()
        }
    }

    class Factory(private val userRepository: UserRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OnboardingViewModel(userRepository) as T
        }
    }
}
