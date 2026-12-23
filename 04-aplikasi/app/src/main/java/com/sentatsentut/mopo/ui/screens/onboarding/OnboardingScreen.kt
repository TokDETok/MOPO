package com.sentatsentut.mopo.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.ui.components.OfflineBadge
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onComplete: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lang = LocalMopoStrings.current.language

    OnboardingScreenContent(
        uiState = state,
        onLanguageSelected = viewModel::setLanguage,
        onNameChanged = viewModel::onNameChanged,
        onDailyBudgetChanged = viewModel::onDailyBudgetChanged,
        onMonthlyBudgetChanged = viewModel::onMonthlyBudgetChanged,
        onSelectDailyPreset = viewModel::selectDailyPreset,
        onAreaSelected = viewModel::onAreaSelected,
        onSaveAndContinue = { viewModel.saveAndContinue(lang, onComplete) },
        onSkip = { viewModel.skipOnboarding(lang, onComplete) }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingScreenContent(
    uiState: OnboardingUiState,
    onLanguageSelected: (AppLanguage) -> Unit,
    onNameChanged: (String) -> Unit,
    onDailyBudgetChanged: (String) -> Unit,
    onMonthlyBudgetChanged: (String) -> Unit,
    onSelectDailyPreset: (Long) -> Unit,
    onAreaSelected: (String) -> Unit,
    onSaveAndContinue: () -> Unit,
    onSkip: () -> Unit
) {
    val strings = LocalMopoStrings.current
    val lang = strings.language

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        OfflineBadge()
                    }
                },
                actions = {
                    TextButton(onClick = onSkip) {
                        Text(strings.actionSkip)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Brand Hero
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = strings.appName,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = strings.onboardingTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.onboardingSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Language Switcher (Instant Bilingual)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.onboardingChooseLang,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = lang == AppLanguage.INDONESIAN,
                        onClick = { onLanguageSelected(AppLanguage.INDONESIAN) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Bahasa Indonesia")
                    }
                    SegmentedButton(
                        selected = lang == AppLanguage.ENGLISH,
                        onClick = { onLanguageSelected(AppLanguage.ENGLISH) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("English")
                    }
                }
            }

            // Local Profile Section
            Text(
                text = strings.onboardingProfileSection,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = uiState.displayName,
                onValueChange = onNameChanged,
                label = { Text(strings.onboardingNameLabel) },
                placeholder = { Text(strings.onboardingNamePlaceholder) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Daily Budget + Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val budgetError = uiState.validationError?.takeIf {
                    it == ValidationError.BudgetTooLow || it == ValidationError.BudgetTooHigh
                }
                OutlinedTextField(
                    value = uiState.dailyBudgetText,
                    onValueChange = onDailyBudgetChanged,
                    label = { Text(strings.onboardingDailyBudgetLabel) },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = budgetError != null,
                    supportingText = if (budgetError != null) {
                        { Text(strings.validationMessage(budgetError)) }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(30_000L, 50_000L, 75_000L).forEach { preset ->
                        FilterChip(
                            selected = uiState.dailyBudgetText == preset.toString(),
                            onClick = { onSelectDailyPreset(preset) },
                            label = { Text(Formatters.formatRupiahShort(preset, lang)) }
                        )
                    }
                }
            }

            // Monthly Budget
            OutlinedTextField(
                value = uiState.monthlyBudgetText,
                onValueChange = onMonthlyBudgetChanged,
                label = { Text(strings.onboardingMonthlyBudgetLabel) },
                prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = uiState.validationError == ValidationError.MonthlyLessThanDaily,
                supportingText = if (uiState.validationError == ValidationError.MonthlyLessThanDaily) {
                    { Text(strings.validationMessage(ValidationError.MonthlyLessThanDaily)) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Default Jogja Area
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.onboardingAreaLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedAreaCode == JogjaArea.ALL_DIY_CODE,
                        onClick = { onAreaSelected(JogjaArea.ALL_DIY_CODE) },
                        label = { Text(strings.areaAllDiy) }
                    )
                    JogjaArea.entries.forEach { area ->
                        FilterChip(
                            selected = uiState.selectedAreaCode == area.name,
                            onClick = { onAreaSelected(area.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(area.displayName) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onSaveAndContinue,
                enabled = !uiState.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = strings.onboardingCtaStart,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Text(
                text = strings.onboardingPrivacyNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )
        }
    }
}
