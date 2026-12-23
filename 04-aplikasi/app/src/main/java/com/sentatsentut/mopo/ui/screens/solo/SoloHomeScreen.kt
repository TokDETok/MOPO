package com.sentatsentut.mopo.ui.screens.solo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentatsentut.mopo.domain.model.ExpensePrefill
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.RestaurantCardModel
import com.sentatsentut.mopo.domain.model.SoloSortMode
import com.sentatsentut.mopo.domain.util.ExternalLinkHelper
import com.sentatsentut.mopo.domain.util.ExternalLinkResult
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.ui.components.CategoryBadge
import com.sentatsentut.mopo.ui.components.EmptyStateBox
import com.sentatsentut.mopo.ui.components.LocalFoodImage
import com.sentatsentut.mopo.ui.components.RealPriceBadge
import com.sentatsentut.mopo.ui.components.RestaurantCardItem
import com.sentatsentut.mopo.ui.components.TikTokReviewsDialog
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings
import com.sentatsentut.mopo.ui.theme.FavoriteHeartColor
import com.sentatsentut.mopo.ui.theme.LocalMopoColors
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

@Composable
fun SoloHomeScreen(
    viewModel: SoloHomeViewModel,
    onOpenDetail: (String) -> Unit,
    onOpenExpensesTab: () -> Unit,
    onOpenFavoritesHistory: (Int) -> Unit,
    onLogExpensePrefill: (ExpensePrefill) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalMopoStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    SoloHomeScreenContent(
        uiState = state,
        snackbarHostState = snackbarHostState,
        onOpenDetail = onOpenDetail,
        onOpenExpensesTab = onOpenExpensesTab,
        onOpenFavoritesHistory = onOpenFavoritesHistory,
        onTriggerQuickPick = viewModel::triggerQuickPick,
        onDismissQuickPick = viewModel::dismissQuickPick,
        onPickQuickPickAndLog = { quickPick ->
            viewModel.recordSoloPick(quickPick) { historyId ->
                onLogExpensePrefill(
                    ExpensePrefill(
                        foodName = quickPick.signatureMenuName,
                        restaurantId = quickPick.id,
                        restaurantName = quickPick.name,
                        amountIdr = quickPick.signatureMenuPriceIdr,
                        category = quickPick.primaryCategory,
                        source = ExpenseSource.SOLO,
                        decisionHistoryId = historyId
                    )
                )
            }
        },
        onSelectCategory = viewModel::selectCategory,
        onSetMaxBudget = viewModel::setMaxBudget,
        onSetSortMode = viewModel::setSortMode,
        onSelectArea = viewModel::selectArea,
        onResetFilters = viewModel::resetFilters,
        onIncreaseBudget = viewModel::increaseBudgetByTenK,
        onToggleFavorite = { eateryId ->
            viewModel.toggleFavorite(eateryId) { added ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (added) strings.snackFavAdded else strings.snackFavRemoved
                    )
                }
            }
        },
        onOpenReviewsDialog = viewModel::openReviewsDialog,
        onDismissReviewsDialog = viewModel::dismissReviewsDialog,
        onOpenExternalUrl = { url ->
            val result = ExternalLinkHelper.openHttpsLink(context, url)
            if (result != ExternalLinkResult.OPENED) {
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (result == ExternalLinkResult.NO_BROWSER) strings.snackNoBrowser else strings.snackLinkInvalid
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SoloHomeScreenContent(
    uiState: SoloHomeUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onOpenDetail: (String) -> Unit = {},
    onOpenExpensesTab: () -> Unit = {},
    onOpenFavoritesHistory: (Int) -> Unit = {},
    onTriggerQuickPick: () -> Unit = {},
    onDismissQuickPick: () -> Unit = {},
    onPickQuickPickAndLog: (RestaurantCardModel) -> Unit = {},
    onSelectCategory: (FoodCategory?) -> Unit = {},
    onSetMaxBudget: (Long?) -> Unit = {},
    onSetSortMode: (SoloSortMode) -> Unit = {},
    onSelectArea: (JogjaArea?) -> Unit = {},
    onResetFilters: () -> Unit = {},
    onIncreaseBudget: () -> Unit = {},
    onToggleFavorite: (String) -> Unit = {},
    onOpenReviewsDialog: (RestaurantCardModel) -> Unit = {},
    onDismissReviewsDialog: () -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {}
) {
    val strings = LocalMopoStrings.current
    val lang = strings.language
    val extended = LocalMopoColors.current

    val budgetDiff = uiState.dailyBudgetIdr - uiState.spentTodayIdr
    val budgetRatio = if (uiState.dailyBudgetIdr > 0L) {
        uiState.spentTodayIdr.toFloat() / uiState.dailyBudgetIdr.toFloat()
    } else 0f
    val (stripBg, stripFg) = when {
        budgetRatio >= 1f -> extended.budgetOverBg to extended.budgetOverFg
        budgetRatio >= 0.75f -> extended.budgetWarnBg to extended.budgetWarnFg
        else -> extended.budgetSafeBg to extended.budgetSafeFg
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "${strings.homeGreetingPrefix}, ${uiState.userName}!",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    IconButton(onClick = { onOpenFavoritesHistory(0) }) {
                        Icon(
                            imageVector = if (uiState.favoriteCount > 0) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = strings.tabFavorites,
                            tint = if (uiState.favoriteCount > 0) FavoriteHeartColor else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { onOpenFavoritesHistory(1) }) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = strings.tabHistory
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Daily Budget Summary Strip
            item {
                Surface(
                    onClick = onOpenExpensesTab,
                    color = stripBg,
                    contentColor = stripFg,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val text = if (budgetDiff >= 0L) {
                            "${strings.homeBudgetRemainingLabel}: ${Formatters.formatRupiah(budgetDiff, lang)} / ${Formatters.formatRupiah(uiState.dailyBudgetIdr, lang)}"
                        } else {
                            "${strings.homeBudgetExceededLabel} ${Formatters.formatRupiah(-budgetDiff, lang)}"
                        }
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null
                        )
                    }
                }
            }

            // Hero CTA: Pick For Me (< 60s)
            item {
                Surface(
                    onClick = onTriggerQuickPick,
                    enabled = uiState.restaurants.isNotEmpty(),
                    color = if (uiState.restaurants.isNotEmpty()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (uiState.restaurants.isNotEmpty()) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.btnQuickPick,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = strings.btnQuickPickSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = strings.btnQuickPick,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            // Filter 1: Food Category
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.filterCategoryTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.filter.category == null,
                                onClick = { onSelectCategory(null) },
                                label = { Text(strings.catAll) }
                            )
                        }
                        items(FoodCategory.coreCategories) { cat ->
                            FilterChip(
                                selected = uiState.filter.category == cat,
                                onClick = { onSelectCategory(cat) },
                                label = { Text(strings.categoryLabel(cat)) }
                            )
                        }
                    }
                }
            }

            // Filter 2: Precision Budget Chips + Real-time Slider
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
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.filterBudgetTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = uiState.filter.maxBudgetIdr?.let {
                                        "≤ ${Formatters.formatRupiah(it, lang)}"
                                    } ?: strings.filterBudgetAll,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        val presets = listOf<Long?>(null, 15_000L, 20_000L, 25_000L, 35_000L)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presets) { preset ->
                                FilterChip(
                                    selected = uiState.filter.maxBudgetIdr == preset,
                                    onClick = { onSetMaxBudget(preset) },
                                    label = {
                                        Text(
                                            preset?.let { "≤ ${Formatters.formatRupiahShort(it, lang)}" }
                                                ?: strings.filterBudgetAll
                                        )
                                    }
                                )
                            }
                        }

                        val sliderValue = (uiState.filter.maxBudgetIdr ?: 40_000L).coerceIn(10_000L, 40_000L).toFloat()
                        Slider(
                            value = sliderValue,
                            onValueChange = { value ->
                                val rounded = ((value / 1000f).roundToLong() * 1000L).coerceIn(10_000L, 40_000L)
                                onSetMaxBudget(if (rounded >= 40_000L) null else rounded)
                            },
                            valueRange = 10_000f..40_000f,
                            steps = 29
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = Formatters.formatRupiahShort(10_000L, lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatRupiahShort(25_000L, lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = strings.filterBudgetAll,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Filter 3: 7 DIY Areas & Sort
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.filterAreaTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = uiState.filter.sortMode == SoloSortMode.NEAREST,
                                onClick = { onSetSortMode(SoloSortMode.NEAREST) },
                                label = { Text(strings.sortNearest) }
                            )
                            FilterChip(
                                selected = uiState.filter.sortMode == SoloSortMode.CHEAPEST,
                                onClick = { onSetSortMode(SoloSortMode.CHEAPEST) },
                                label = { Text(strings.sortCheapest) }
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.filter.area == null,
                                onClick = { onSelectArea(null) },
                                label = { Text(strings.areaAllDiy) }
                            )
                        }
                        items(JogjaArea.entries) { area ->
                            FilterChip(
                                selected = uiState.filter.area == area,
                                onClick = { onSelectArea(area) },
                                label = { Text(area.displayName) }
                            )
                        }
                    }
                }
            }

            // Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.homeResultCountPrefix} (${uiState.restaurants.size} ${strings.spotsUnit})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = strings.badgeCatalogJogja,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Eatery List or Empty State
            if (uiState.restaurants.isEmpty()) {
                item {
                    EmptyStateBox(
                        icon = Icons.Rounded.Restaurant,
                        title = strings.emptyHomeTitle,
                        description = strings.emptyHomeDesc,
                        primaryActionLabel = strings.actionResetFilter,
                        onPrimaryAction = onResetFilters,
                        secondaryActionLabel = if (uiState.filter.maxBudgetIdr != null) {
                            strings.btnIncreaseBudget
                        } else null,
                        onSecondaryAction = if (uiState.filter.maxBudgetIdr != null) {
                            onIncreaseBudget
                        } else null
                    )
                }
            } else {
                items(uiState.restaurants, key = { it.id }) { eatery ->
                    RestaurantCardItem(
                        restaurant = eatery,
                        onClick = { onOpenDetail(eatery.id) },
                        onToggleFavorite = { onToggleFavorite(eatery.id) },
                        onTikTokClick = { onOpenReviewsDialog(eatery) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Quick Pick Recommendation Bottom Sheet
    val quickPick = uiState.quickPickResult
    if (quickPick != null) {
        QuickPickModalSheet(
            eatery = quickPick,
            onReroll = onTriggerQuickPick,
            onViewDetail = {
                onDismissQuickPick()
                onOpenDetail(quickPick.id)
            },
            onPickAndLog = { onPickQuickPickAndLog(quickPick) },
            onDismiss = onDismissQuickPick
        )
    }

    // TikTok Review Quick Preview Dialog
    val reviewDialog = uiState.reviewDialog
    if (reviewDialog != null) {
        TikTokReviewsDialog(
            restaurantName = reviewDialog.restaurantName,
            imageAssetName = reviewDialog.imageAssetName,
            category = reviewDialog.category,
            reviews = reviewDialog.reviews,
            onOpenUrl = onOpenExternalUrl,
            onDismiss = onDismissReviewsDialog
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickPickModalSheet(
    eatery: RestaurantCardModel,
    onReroll: () -> Unit,
    onViewDetail: () -> Unit,
    onPickAndLog: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalMopoStrings.current
    val lang = strings.language
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.quickPickSheetTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LocalFoodImage(
                        assetName = eatery.imageAssetName,
                        contentDescription = eatery.name,
                        category = eatery.primaryCategory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                        fallbackIconSize = 48.dp
                    )
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = eatery.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryBadge(category = eatery.primaryCategory)
                            Text(
                                text = "• ${eatery.area.displayName} (${Formatters.formatDistanceKm(eatery.distanceKm, lang)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${eatery.signatureMenuName} — ${Formatters.formatRupiah(eatery.signatureMenuPriceIdr, lang)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${strings.detailPriceRangePrefix}: ${Formatters.formatRupiah(eatery.minPriceIdr, lang)} – ${Formatters.formatRupiah(eatery.maxPriceIdr, lang)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        RealPriceBadge()
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReroll,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.btnReroll)
                }
                OutlinedButton(
                    onClick = onViewDetail,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(strings.btnViewDetail)
                }
            }

            Button(
                onClick = onPickAndLog,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(strings.btnPickAndLog)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
