package com.sentatsentut.mopo.ui.screens.detail

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.ExpensePrefill
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.util.ExternalLinkHelper
import com.sentatsentut.mopo.domain.util.ExternalLinkResult
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.ui.components.CategoryBadge
import com.sentatsentut.mopo.ui.components.LocalFoodImage
import com.sentatsentut.mopo.ui.components.RealPriceBadge
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings
import com.sentatsentut.mopo.ui.theme.FavoriteHeartColor
import com.sentatsentut.mopo.ui.theme.LocalMopoColors
import kotlinx.coroutines.launch

@Composable
fun RestaurantDetailScreen(
    viewModel: RestaurantDetailViewModel,
    onBack: () -> Unit,
    onLogExpensePrefill: (ExpensePrefill) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalMopoStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    RestaurantDetailScreenContent(
        uiState = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onToggleFavorite = {
            viewModel.toggleFavorite { added ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (added) strings.snackFavAdded else strings.snackFavRemoved
                    )
                }
            }
        },
        onToggleMenuSelection = viewModel::toggleMenuSelection,
        onOpenReviewUrl = { url ->
            val res = ExternalLinkHelper.openHttpsLink(context, url)
            if (res != ExternalLinkResult.OPENED) {
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (res == ExternalLinkResult.NO_BROWSER) strings.snackNoBrowser else strings.snackLinkInvalid
                    )
                }
            }
        },
        onPickOnly = {
            val restaurant = state.detail?.restaurant ?: return@RestaurantDetailScreenContent
            viewModel.recordDecision { historyId ->
                scope.launch {
                    val res = snackbarHostState.showSnackbar(
                        message = strings.snackDecisionSaved,
                        actionLabel = strings.fabAddExpense,
                        duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        val amount = if (state.selectedTotalIdr > 0L) {
                            state.selectedTotalIdr
                        } else {
                            restaurant.signatureMenuPriceIdr
                        }
                        onLogExpensePrefill(
                            ExpensePrefill(
                                foodName = state.selectedMenuSummary,
                                restaurantId = restaurant.id,
                                restaurantName = restaurant.name,
                                amountIdr = amount,
                                category = restaurant.primaryCategory,
                                source = ExpenseSource.SOLO,
                                decisionHistoryId = historyId
                            )
                        )
                    }
                }
            }
        },
        onPickAndLog = {
            val restaurant = state.detail?.restaurant ?: return@RestaurantDetailScreenContent
            viewModel.recordDecision { historyId ->
                val amount = if (state.selectedTotalIdr > 0L) {
                    state.selectedTotalIdr
                } else {
                    restaurant.signatureMenuPriceIdr
                }
                onLogExpensePrefill(
                    ExpensePrefill(
                        foodName = state.selectedMenuSummary,
                        restaurantId = restaurant.id,
                        restaurantName = restaurant.name,
                        amountIdr = amount,
                        category = restaurant.primaryCategory,
                        source = ExpenseSource.SOLO,
                        decisionHistoryId = historyId
                    )
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun RestaurantDetailScreenContent(
    uiState: RestaurantDetailUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onToggleMenuSelection: (String) -> Unit = {},
    onOpenReviewUrl: (String) -> Unit = {},
    onPickOnly: () -> Unit = {},
    onPickAndLog: () -> Unit = {}
) {
    val strings = LocalMopoStrings.current
    val lang = strings.language
    val extended = LocalMopoColors.current

    val detail = uiState.detail
    val restaurant = detail?.restaurant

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
                title = { Text(strings.detailTitle) },
                actions = {
                    if (restaurant != null) {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (restaurant.isFavorite) {
                                    Icons.Rounded.Favorite
                                } else {
                                    Icons.Rounded.FavoriteBorder
                                },
                                contentDescription = strings.tabFavorites,
                                tint = if (restaurant.isFavorite) {
                                    FavoriteHeartColor
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (restaurant != null) {
                Surface(
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickOnly,
                            modifier = Modifier
                                .weight(0.95f)
                                .height(48.dp)
                        ) {
                            Text(strings.btnPickPlace, maxLines = 1)
                        }

                        Button(
                            onClick = onPickAndLog,
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                        ) {
                            val label = if (uiState.selectedTotalIdr > 0L) {
                                "${strings.fabAddExpense} (${Formatters.formatRupiah(uiState.selectedTotalIdr, lang)})"
                            } else {
                                strings.btnPickAndLog
                            }
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (detail == null || restaurant == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Local Food Image
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        LocalFoodImage(
                            assetName = restaurant.imageAssetName,
                            contentDescription = restaurant.name,
                            category = restaurant.primaryCategory,
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(18.dp),
                            fallbackIconSize = 56.dp
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.25f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.65f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(18.dp)
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CategoryBadge(category = restaurant.primaryCategory)
                            RealPriceBadge()
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = restaurant.area.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = Formatters.formatDistanceKm(restaurant.distanceKm, lang),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }

                // Restaurant Summary Info
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = restaurant.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val desc = if (lang == AppLanguage.INDONESIAN) detail.descriptionId else detail.descriptionEn
                        if (!desc.isNullOrBlank()) {
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${restaurant.address} (${restaurant.area.displayName})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${strings.detailOpenHoursPrefix}: ${restaurant.openingHours}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${strings.detailPriceRangePrefix}: ${Formatters.formatRupiah(restaurant.minPriceIdr, lang)} – ${Formatters.formatRupiah(restaurant.maxPriceIdr, lang)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Menu Choice Cards Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.detailMenuSection,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.detailMenuHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (detail.menus.isEmpty()) {
                    item {
                        Text(
                            text = strings.emptyDetailMenu,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(detail.menus, key = { it.id }) { menu ->
                        val isSelected = menu.id in uiState.selectedMenuIds
                        Surface(
                            onClick = { onToggleMenuSelection(menu.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(11.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LocalFoodImage(
                                    assetName = menu.imageAssetName.ifBlank { restaurant.imageAssetName },
                                    contentDescription = menu.name,
                                    category = menu.category,
                                    modifier = Modifier.size(64.dp),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = menu.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        )
                                        Text(
                                            text = Formatters.formatRupiah(menu.priceIdr, lang),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                    }
                                    val menuDesc = if (lang == AppLanguage.INDONESIAN) {
                                        menu.descriptionId
                                    } else {
                                        menu.descriptionEn
                                    }
                                    if (menuDesc.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = menuDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (menu.isSignature) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = strings.detailMenuSignature,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Surface(
                                                color = extended.budgetSafeBg,
                                                contentColor = extended.budgetSafeFg,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = strings.detailMenuSelected,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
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

                // TikTok Reviews Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.detailReviewSection,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.detailReviewHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (detail.reviews.isEmpty()) {
                    item {
                        Text(
                            text = strings.emptyDetailReview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(detail.reviews, key = { it.id }) { review ->
                        val title = if (lang == AppLanguage.INDONESIAN) review.titleId else review.titleEn
                        ElevatedCard(
                            onClick = { onOpenReviewUrl(review.url) },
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = extended.tiktokBg,
                                            contentColor = extended.tiktokFg,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "TikTok",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                        Text(
                                            text = review.creatorHandle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = "\"$title\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = strings.detailOpenOnTikTok,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
