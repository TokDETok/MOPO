package com.sentatsentut.mopo.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentatsentut.mopo.data.repository.SyncStatus
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.BackendSyncStatus
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.ThemeMode
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.ui.components.CategoryBadge
import com.sentatsentut.mopo.ui.components.MopoConfirmDialog
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings
import com.sentatsentut.mopo.ui.theme.LocalMopoColors
import kotlinx.coroutines.launch

@Composable
fun ProfileSettingsScreen(
    viewModel: ProfileSettingsViewModel,
    onOpenFavoritesHistory: (Int) -> Unit,
    onReopenOnboarding: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalMopoStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    ProfileSettingsScreenContent(
        uiState = state,
        snackbarHostState = snackbarHostState,
        onOpenFavoritesHistory = onOpenFavoritesHistory,
        onSetLanguage = viewModel::setLanguage,
        onSetThemeMode = viewModel::setThemeMode,
        onSetUseLocalGps = viewModel::setUseLocalGps,
        onNameChanged = viewModel::onNameChanged,
        onDailyBudgetChanged = viewModel::onDailyBudgetChanged,
        onMonthlyBudgetChanged = viewModel::onMonthlyBudgetChanged,
        onAreaSelected = viewModel::onAreaSelected,
        onBackendUrlChanged = viewModel::onBackendUrlChanged,
        onSaveBackendUrl = {
            viewModel.saveBackendUrl {
                scope.launch { snackbarHostState.showSnackbar(strings.snackBackendUrlSaved) }
            }
        },
        onSyncNow = {
            viewModel.syncNow { status ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        when (status) {
                            SyncStatus.SYNCED -> strings.snackSyncSuccess
                            SyncStatus.AUTH_REQUIRED -> strings.syncAuthRequired
                            SyncStatus.OFFLINE -> strings.syncOffline
                            SyncStatus.FAILED -> strings.syncFailed
                        }
                    )
                }
            }
        },
        onSaveProfile = {
            viewModel.saveProfile {
                scope.launch { snackbarHostState.showSnackbar(strings.snackProfileSaved) }
            }
        },
        onLogout = { viewModel.logout(onLoggedOut) },
        onReopenOnboarding = onReopenOnboarding
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ProfileSettingsScreenContent(
    uiState: ProfileSettingsUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onOpenFavoritesHistory: (Int) -> Unit = {},
    onSetLanguage: (AppLanguage) -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onSetUseLocalGps: (Boolean) -> Unit = {},
    onNameChanged: (String) -> Unit = {},
    onDailyBudgetChanged: (String) -> Unit = {},
    onMonthlyBudgetChanged: (String) -> Unit = {},
    onAreaSelected: (String) -> Unit = {},
    onBackendUrlChanged: (String) -> Unit = {},
    onSaveBackendUrl: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onSaveProfile: () -> Unit = {},
    onLogout: () -> Unit = {},
    onReopenOnboarding: () -> Unit = {}
) {
    val strings = LocalMopoStrings.current
    val lang = strings.language
    val extended = LocalMopoColors.current
    var showLogoutDialog by remember { mutableStateOf(false) }

    val savedAreaDisplay = JogjaArea.fromCodeOrNull(uiState.savedAreaCode)?.displayName
        ?: strings.areaAllDiy

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.profileTitle) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active Account Identity Card + Logout Action
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = uiState.savedName.firstOrNull()?.uppercase() ?: "M",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uiState.savedName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (uiState.username.isNotBlank()) {
                                    Text(
                                        text = buildString {
                                            append("@${uiState.username}")
                                            uiState.email?.takeIf { it.isNotBlank() }?.let {
                                                append(" • $it")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "$savedAreaDisplay • ${Formatters.formatRupiahShort(uiState.savedDailyBudgetIdr, lang)}${strings.profilePerDaySuffix}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (uiState.backendStatus == BackendSyncStatus.CONNECTED) {
                                            Icons.Rounded.CloudDone
                                        } else {
                                            Icons.Rounded.CloudOff
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = strings.profileOfflineBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { showLogoutDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.profileLogoutBtn,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // My Eating Habits Card (Per-Account)
            item {
                val habits = uiState.habits
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Insights,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.habitsCardTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (!habits.hasActivity) {
                            Text(
                                text = strings.habitsEmptyHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            // Activity Counters Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HabitStatTile(
                                    label = strings.habitsSoloLabel,
                                    value = habits.totalSoloDecisions.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                                HabitStatTile(
                                    label = strings.habitsGroupLabel,
                                    value = habits.totalGroupDecisions.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                                HabitStatTile(
                                    label = strings.habitsTxLabel,
                                    value = habits.totalExpensesCount.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Average Spend & Top Category
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = strings.habitsAvgSpendLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = Formatters.formatRupiah(habits.avgMealSpendIdr, lang),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                habits.topCategory?.let { topCat ->
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = strings.habitsTopCategoryLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        CategoryBadge(category = topCat)
                                    }
                                }
                            }

                            // Favorite Area & Peak Meal Time
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                habits.favoriteArea?.let { area ->
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.habitsFavoriteAreaLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = area.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                habits.peakMealSlot?.let { slot ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = if (habits.favoriteArea != null) Alignment.End else Alignment.Start
                                    ) {
                                        Text(
                                            text = strings.habitsPeakSlotLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = strings.mealSlotLabel(slot),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            // Most Frequent Eatery
                            habits.topRestaurantName?.takeIf { it.isNotBlank() }?.let { place ->
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Restaurant,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = strings.habitsTopPlaceLabel,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                            Text(
                                                text = place,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Local Backend Sync Card
            item {
                val isConnected = uiState.backendStatus == BackendSyncStatus.CONNECTED
                val isSyncing = uiState.backendStatus == BackendSyncStatus.SYNCING
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.syncCardTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Surface(
                                color = if (isConnected) extended.budgetSafeBg else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isConnected) extended.budgetSafeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = strings.syncStatusLabel(uiState.backendStatus),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = uiState.backendUrlText,
                            onValueChange = onBackendUrlChanged,
                            label = { Text(strings.syncUrlLabel) },
                            singleLine = true,
                            isError = uiState.backendUrlError != null,
                            supportingText = uiState.backendUrlError?.let { err ->
                                { Text(strings.validationMessage(err)) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        val syncTimeText = if (uiState.lastSyncAt > 0L) {
                            "${strings.syncLastSyncLabel}: ${Formatters.formatDateTimeShort(uiState.lastSyncAt, lang)}"
                        } else {
                            strings.syncNeverLabel
                        }
                        Text(
                            text = syncTimeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSaveBackendUrl,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.syncSaveUrlBtn, maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = onSyncNow,
                                enabled = !isSyncing,
                                modifier = Modifier.weight(1.2f)
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.syncNowBtn, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Shortcut to SCR-08 (Favorites & Decision History)
            item {
                ElevatedCard(
                    onClick = { onOpenFavoritesHistory(0) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column {
                                Text(
                                    text = strings.profileShortcutTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${uiState.favoriteCount} ${strings.tabFavorites} • ${uiState.historyCount} ${strings.tabHistory}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Real-time Language Switcher (ID / EN)
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.profileLangTitle,
                            style = MaterialTheme.typography.titleSmall
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = uiState.language == AppLanguage.INDONESIAN,
                                onClick = { onSetLanguage(AppLanguage.INDONESIAN) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                            ) {
                                Text("Bahasa Indonesia")
                            }
                            SegmentedButton(
                                selected = uiState.language == AppLanguage.ENGLISH,
                                onClick = { onSetLanguage(AppLanguage.ENGLISH) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                            ) {
                                Text("English")
                            }
                        }
                    }
                }
            }

            // Real-time Theme Switcher (Light / Dark / System)
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.profileThemeTitle,
                            style = MaterialTheme.typography.titleSmall
                        )
                        val themes = listOf(
                            Triple(ThemeMode.LIGHT, strings.themeLight, Icons.Rounded.LightMode),
                            Triple(ThemeMode.DARK, strings.themeDark, Icons.Rounded.DarkMode),
                            Triple(ThemeMode.SYSTEM, strings.themeSystem, Icons.Rounded.BrightnessAuto)
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            themes.forEachIndexed { idx, (mode, label, icon) ->
                                SegmentedButton(
                                    selected = uiState.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = themes.size),
                                    icon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                ) {
                                    Text(label, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Local GPS Privacy Toggle
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = strings.profileGpsToggleLabel,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = strings.profileGpsToggleSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.useLocalGps,
                            onCheckedChange = onSetUseLocalGps
                        )
                    }
                }
            }

            // Edit Profile & Budgets Form
            item {
                val draft = uiState.draft
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.profileEditSectionTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )

                        OutlinedTextField(
                            value = draft.displayName,
                            onValueChange = onNameChanged,
                            label = { Text(strings.onboardingNameLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = draft.dailyBudgetText,
                            onValueChange = onDailyBudgetChanged,
                            label = { Text(strings.onboardingDailyBudgetLabel) },
                            prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = draft.monthlyBudgetText,
                            onValueChange = onMonthlyBudgetChanged,
                            label = { Text(strings.onboardingMonthlyBudgetLabel) },
                            prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.onboardingAreaLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = draft.selectedAreaCode == JogjaArea.ALL_DIY_CODE,
                                    onClick = { onAreaSelected(JogjaArea.ALL_DIY_CODE) },
                                    label = { Text(strings.areaAllDiy) }
                                )
                                JogjaArea.entries.forEach { area ->
                                    FilterChip(
                                        selected = draft.selectedAreaCode == area.name,
                                        onClick = { onAreaSelected(area.name) },
                                        label = { Text(area.displayName) }
                                    )
                                }
                            }
                        }

                        draft.validationError?.let { err ->
                            Text(
                                text = strings.validationMessage(err),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = onSaveProfile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(strings.profileSaveBtn)
                        }
                    }
                }
            }

            // Reopen Onboarding + Clean Footer Info
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(onClick = onReopenOnboarding) {
                        Text(strings.profileReopenOnboarding)
                    }
                    Text(
                        text = strings.footerAppInfo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showLogoutDialog) {
        MopoConfirmDialog(
            title = strings.dialogLogoutTitle,
            message = strings.dialogLogoutMsg,
            confirmLabel = strings.dialogLogoutConfirm,
            dismissLabel = strings.actionCancel,
            isDanger = true,
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

@Composable
private fun HabitStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
