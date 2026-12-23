package com.sentatsentut.mopo.ui.screens.group

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentatsentut.mopo.data.local.entity.GroupSessionEntity
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.ui.components.LocalFoodImage
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings

@Composable
fun GroupPollSetupScreen(
    viewModel: GroupPollViewModel,
    onStartVoting: (Long) -> Unit,
    onOpenPastResult: (Long) -> Unit
) {
    val state by viewModel.setupState.collectAsStateWithLifecycle()
    val recentSessions by viewModel.recentCompletedSessions.collectAsStateWithLifecycle()
    val strings = LocalMopoStrings.current
    val lang = strings.language
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.refreshCandidatesAndOngoing()
    }

    LaunchedEffect(state.maxCandidatesWarning) {
        if (state.maxCandidatesWarning) {
            snackbarHostState.showSnackbar(strings.errGroupMaxCandidates)
            viewModel.clearMaxCandidateWarning()
        }
    }

    val defaultName = if (lang == AppLanguage.INDONESIAN) "Makan Bareng MOPO" else "MOPO Group Meal"

    GroupPollSetupScreenContent(
        uiState = state,
        recentSessions = recentSessions,
        snackbarHostState = snackbarHostState,
        onResumeOngoing = onStartVoting,
        onOpenPastResult = onOpenPastResult,
        onSessionNameChanged = viewModel::onSessionNameChanged,
        onMemberDraftChanged = viewModel::onMemberDraftChanged,
        onAddMember = viewModel::addMember,
        onRemoveMember = viewModel::removeMember,
        onQuickSetMembers = viewModel::quickSetMembers,
        onSetGroupBudget = viewModel::setGroupBudget,
        onSetGroupArea = viewModel::setGroupArea,
        onToggleGroupCategory = viewModel::toggleGroupCategory,
        onToggleCandidate = viewModel::toggleCandidate,
        onStartNewPoll = { viewModel.startNewPoll(defaultName, onStartVoting) }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun GroupPollSetupScreenContent(
    uiState: GroupSetupUiState,
    recentSessions: List<GroupSessionEntity> = emptyList(),
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onResumeOngoing: (Long) -> Unit = {},
    onOpenPastResult: (Long) -> Unit = {},
    onSessionNameChanged: (String) -> Unit = {},
    onMemberDraftChanged: (String) -> Unit = {},
    onAddMember: () -> Unit = {},
    onRemoveMember: (Int) -> Unit = {},
    onQuickSetMembers: (Int) -> Unit = {},
    onSetGroupBudget: (Long?) -> Unit = {},
    onSetGroupArea: (JogjaArea?) -> Unit = {},
    onToggleGroupCategory: (FoodCategory) -> Unit = {},
    onToggleCandidate: (String) -> Unit = {},
    onStartNewPoll: () -> Unit = {}
) {
    val strings = LocalMopoStrings.current
    val lang = strings.language

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.groupSetupTitle) },
                actions = {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "< 3m",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Offline Pass-the-Phone Info Banner
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = strings.groupOfflineInfo,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Resume Ongoing Session shortcut if any
            val ongoingId = uiState.ongoingSessionId
            if (ongoingId != null) {
                item {
                    FilledTonalButton(
                        onClick = { onResumeOngoing(ongoingId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.groupResumeOngoing)
                    }
                }
            }

            // Recent Group Poll Sessions
            if (recentSessions.isNotEmpty()) {
                item {
                    Text(
                        text = strings.groupRecentSessions,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(recentSessions.take(3), key = { it.id }) { past ->
                    ElevatedCard(
                        onClick = { onOpenPastResult(past.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = past.sessionName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${Formatters.formatDateTimeShort(past.completedAt ?: past.createdAt, lang)} • ${past.memberCount} ${strings.groupPeopleUnit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                past.winnerRestaurantNameSnapshot?.let { winName ->
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = winName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
            }

            // Create New Session Form Card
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = strings.groupNewTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Session Name
                        OutlinedTextField(
                            value = uiState.sessionName,
                            onValueChange = onSessionNameChanged,
                            label = { Text(strings.groupSessionNameLabel) },
                            placeholder = { Text(strings.groupSessionPlaceholder) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Members
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${strings.groupMembersLabel} — ${uiState.members.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = uiState.memberDraft,
                                    onValueChange = onMemberDraftChanged,
                                    placeholder = { Text(strings.groupMemberPlaceholder) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { onAddMember() }),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                FilledTonalButton(
                                    onClick = onAddMember,
                                    modifier = Modifier.height(52.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(strings.groupBtnAddMember)
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                uiState.members.forEachIndexed { idx, name ->
                                    InputChip(
                                        selected = false,
                                        onClick = { onRemoveMember(idx) },
                                        label = { Text(name) },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = strings.actionDelete,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.groupQuickCountLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                listOf(2, 4, 6).forEach { cnt ->
                                    AssistChip(
                                        onClick = { onQuickSetMembers(cnt) },
                                        label = { Text("$cnt ${strings.groupPeopleUnit}") }
                                    )
                                }
                            }
                        }

                        // Group Budget
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.groupBudgetLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val budgets = listOf<Long?>(15_000L, 20_000L, 25_000L, 35_000L, null)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(budgets) { b ->
                                    FilterChip(
                                        selected = uiState.maxBudgetIdr == b,
                                        onClick = { onSetGroupBudget(b) },
                                        label = {
                                            Text(
                                                b?.let { "≤ ${Formatters.formatRupiahShort(it, lang)}" }
                                                    ?: strings.filterBudgetAll
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        // Group Area
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.groupAreaLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = uiState.selectedArea == null,
                                        onClick = { onSetGroupArea(null) },
                                        label = { Text(strings.areaAllDiy) }
                                    )
                                }
                                items(JogjaArea.entries) { area ->
                                    FilterChip(
                                        selected = uiState.selectedArea == area,
                                        onClick = { onSetGroupArea(area) },
                                        label = { Text(area.displayName) }
                                    )
                                }
                            }
                        }

                        // Categories
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.groupCategoryLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FoodCategory.coreCategories.forEach { cat ->
                                    val selected = cat in uiState.selectedCategories
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onToggleGroupCategory(cat) },
                                        leadingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        label = { Text(strings.categoryLabel(cat)) }
                                    )
                                }
                            }
                        }

                        // Candidate Eateries Selector (3-5)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.groupCandidatesLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${uiState.selectedCandidateIds.size}/5",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (uiState.eligibleRestaurants.size < 2) {
                                Text(
                                    text = strings.errGroupMinCandidates,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    uiState.eligibleRestaurants.take(10).forEach { cand ->
                                        val isPicked = cand.id in uiState.selectedCandidateIds
                                        Surface(
                                            onClick = { onToggleCandidate(cand.id) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isPicked) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                            border = BorderStroke(
                                                width = if (isPicked) 2.dp else 1.dp,
                                                color = if (isPicked) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                }
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                LocalFoodImage(
                                                    assetName = cand.imageAssetName,
                                                    contentDescription = cand.name,
                                                    category = cand.primaryCategory,
                                                    modifier = Modifier.size(48.dp),
                                                    shape = RoundedCornerShape(10.dp),
                                                    fallbackIconSize = 22.dp
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = cand.name,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isPicked) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${strings.categoryLabel(cand.primaryCategory)} • ${cand.area.displayName} • ${Formatters.formatRupiah(cand.minPriceIdr, lang)}–${Formatters.formatRupiah(cand.maxPriceIdr, lang)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (isPicked) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (isPicked) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Error banner
                        uiState.validationError?.let { err ->
                            Text(
                                text = strings.validationMessage(err),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = onStartNewPoll,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${strings.groupBtnStart} (${uiState.members.size})")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
