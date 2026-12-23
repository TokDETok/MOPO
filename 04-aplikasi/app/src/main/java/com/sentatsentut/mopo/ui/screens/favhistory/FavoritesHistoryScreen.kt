package com.sentatsentut.mopo.ui.screens.favhistory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentatsentut.mopo.data.local.dao.DecisionHistoryItemProjection
import com.sentatsentut.mopo.domain.model.DecisionMode
import com.sentatsentut.mopo.domain.model.ExpensePrefill
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.util.ExternalLinkHelper
import com.sentatsentut.mopo.domain.util.ExternalLinkResult
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.ui.components.EmptyStateBox
import com.sentatsentut.mopo.ui.components.LocalFoodImage
import com.sentatsentut.mopo.ui.components.MopoConfirmDialog
import com.sentatsentut.mopo.ui.components.RestaurantCardItem
import com.sentatsentut.mopo.ui.components.TikTokReviewsDialog
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings
import com.sentatsentut.mopo.ui.theme.LocalMopoColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesHistoryScreen(
    initialTab: Int,
    viewModel: FavoritesHistoryViewModel,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onExploreSolo: () -> Unit,
    onLogExpensePrefill: (ExpensePrefill) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalMopoStrings.current
    val lang = strings.language
    val extended = LocalMopoColors.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var pendingDeleteHistory by remember { mutableStateOf<DecisionHistoryItemProjection?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.actionClose
                        )
                    }
                },
                title = { Text(strings.favHistTitle) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("${strings.tabFavorites} (${state.favorites.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("${strings.tabHistory} (${state.history.size})") }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.favorites.isEmpty()) {
                        item {
                            EmptyStateBox(
                                icon = Icons.Rounded.FavoriteBorder,
                                title = strings.emptyFavTitle,
                                description = strings.emptyFavDesc,
                                primaryActionLabel = strings.exploreEateriesCta,
                                onPrimaryAction = onExploreSolo
                            )
                        }
                    } else {
                        items(state.favorites, key = { it.id }) { eatery ->
                            RestaurantCardItem(
                                restaurant = eatery,
                                onClick = { onOpenDetail(eatery.id) },
                                onToggleFavorite = {
                                    viewModel.removeFavorite(eatery.id) {
                                        scope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = strings.snackFavRemoved,
                                                actionLabel = strings.actionUndo,
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                viewModel.restoreFavorite(eatery.id)
                                            }
                                        }
                                    }
                                },
                                onTikTokClick = { viewModel.openReviewsDialog(eatery) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = state.historyModeFilter == null,
                                    onClick = { viewModel.setHistoryModeFilter(null) },
                                    label = { Text(strings.filterAllModes) }
                                )
                                FilterChip(
                                    selected = state.historyModeFilter == DecisionMode.SOLO,
                                    onClick = { viewModel.setHistoryModeFilter(DecisionMode.SOLO) },
                                    label = { Text(strings.sourceSolo) }
                                )
                                FilterChip(
                                    selected = state.historyModeFilter == DecisionMode.GROUP,
                                    onClick = { viewModel.setHistoryModeFilter(DecisionMode.GROUP) },
                                    label = { Text(strings.sourceGroup) }
                                )
                            }
                            if (state.history.isNotEmpty()) {
                                TextButton(onClick = { showClearAllDialog = true }) {
                                    Text(
                                        text = strings.clearAll,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    if (state.history.isEmpty()) {
                        item {
                            EmptyStateBox(
                                icon = Icons.Rounded.History,
                                title = strings.emptyHistTitle,
                                description = strings.emptyHistDesc,
                                primaryActionLabel = strings.exploreEateriesCta,
                                onPrimaryAction = onExploreSolo
                            )
                        }
                    } else {
                        items(state.history, key = { it.id }) { item ->
                            val areaLabel = JogjaArea.fromCodeOrNull(item.areaSnapshot)?.displayName
                                ?: strings.areaAllDiy
                            ElevatedCard(
                                onClick = {
                                    item.restaurantId?.let { onOpenDetail(it) }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    LocalFoodImage(
                                        assetName = item.imageAssetName ?: "",
                                        contentDescription = item.restaurantNameSnapshot,
                                        category = item.categorySnapshot,
                                        modifier = Modifier.size(62.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        color = if (item.mode == DecisionMode.GROUP) {
                                                            MaterialTheme.colorScheme.primaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.secondaryContainer
                                                        },
                                                        contentColor = if (item.mode == DecisionMode.GROUP) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSecondaryContainer
                                                        },
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = if (item.mode == DecisionMode.GROUP) {
                                                                strings.sourceGroup
                                                            } else {
                                                                strings.sourceSolo
                                                            },
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = Formatters.formatDateTimeShort(item.decidedAt, lang),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = item.restaurantNameSnapshot,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                val meta = buildString {
                                                    append(strings.categoryLabel(item.categorySnapshot))
                                                    append(" • ")
                                                    append(areaLabel)
                                                    item.memberCount?.let {
                                                        append(" • $it ${strings.groupPeopleUnit}")
                                                    }
                                                }
                                                Text(
                                                    text = meta,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { pendingDeleteHistory = item },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = strings.actionDelete,
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        if (item.isExpenseLogged) {
                                            Surface(
                                                color = extended.budgetSafeBg,
                                                contentColor = extended.budgetSafeFg,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = strings.loggedBadge,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                            }
                                        } else {
                                            FilledTonalButton(
                                                onClick = {
                                                    onLogExpensePrefill(
                                                        ExpensePrefill(
                                                            foodName = item.restaurantNameSnapshot,
                                                            restaurantId = item.restaurantId,
                                                            restaurantName = item.restaurantNameSnapshot,
                                                            amountIdr = item.estimatedPriceIdr,
                                                            category = item.categorySnapshot,
                                                            source = if (item.mode == DecisionMode.GROUP) {
                                                                ExpenseSource.GROUP
                                                            } else {
                                                                ExpenseSource.SOLO
                                                            },
                                                            decisionHistoryId = item.id
                                                        )
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = strings.logFromHistoryCta,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val deleteTarget = pendingDeleteHistory
    if (deleteTarget != null) {
        MopoConfirmDialog(
            title = strings.dialogDeleteHistoryTitle,
            message = strings.dialogDeleteHistoryMsg,
            confirmLabel = strings.actionDelete,
            dismissLabel = strings.actionCancel,
            isDanger = true,
            onConfirm = {
                pendingDeleteHistory = null
                viewModel.deleteHistoryItem(deleteTarget.id) {
                    scope.launch { snackbarHostState.showSnackbar(strings.snackHistoryDeleted) }
                }
            },
            onDismiss = { pendingDeleteHistory = null }
        )
    }

    if (showClearAllDialog) {
        MopoConfirmDialog(
            title = strings.dialogClearHistoryTitle,
            message = strings.dialogClearHistoryMsg,
            confirmLabel = strings.clearAll,
            dismissLabel = strings.actionCancel,
            isDanger = true,
            onConfirm = {
                showClearAllDialog = false
                viewModel.clearAllHistory {
                    scope.launch { snackbarHostState.showSnackbar(strings.snackHistoryCleared) }
                }
            },
            onDismiss = { showClearAllDialog = false }
        )
    }

    val reviewDialog = state.reviewDialog
    if (reviewDialog != null) {
        TikTokReviewsDialog(
            restaurantName = reviewDialog.restaurantName,
            imageAssetName = reviewDialog.imageAssetName,
            category = reviewDialog.category,
            reviews = reviewDialog.reviews,
            onOpenUrl = { url ->
                val result = ExternalLinkHelper.openHttpsLink(context, url)
                if (result != ExternalLinkResult.OPENED) {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (result == ExternalLinkResult.NO_BROWSER) strings.snackNoBrowser else strings.snackLinkInvalid
                        )
                    }
                }
            },
            onDismiss = viewModel::dismissReviewsDialog
        )
    }
}
