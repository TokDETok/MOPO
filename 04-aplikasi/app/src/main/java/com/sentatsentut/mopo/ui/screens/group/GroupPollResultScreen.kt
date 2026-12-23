package com.sentatsentut.mopo.ui.screens.group

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentatsentut.mopo.data.repository.GroupPollSessionView
import com.sentatsentut.mopo.domain.model.ExpensePrefill
import com.sentatsentut.mopo.domain.model.ExpenseSource
import com.sentatsentut.mopo.domain.model.GroupSessionStatus
import com.sentatsentut.mopo.domain.model.WinnerResolutionMethod
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.ui.components.LocalFoodImage
import com.sentatsentut.mopo.ui.components.RealPriceBadge
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings
import com.sentatsentut.mopo.ui.theme.LocalMopoColors
import kotlinx.coroutines.launch

@Composable
fun GroupPollResultScreen(
    sessionId: Long,
    viewModel: GroupPollViewModel,
    onDone: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onLogExpensePrefill: (ExpensePrefill) -> Unit
) {
    LaunchedEffect(sessionId) {
        viewModel.bindSession(sessionId)
    }

    val sessionView by viewModel.activeSessionView.collectAsStateWithLifecycle()
    val strings = LocalMopoStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    GroupPollResultScreenContent(
        uiState = sessionView,
        snackbarHostState = snackbarHostState,
        onDone = onDone,
        onOpenDetail = onOpenDetail,
        onLogExpensePrefill = onLogExpensePrefill,
        onSpinTieBreaker = {
            viewModel.spinFairTieBreaker(sessionId) {
                scope.launch {
                    snackbarHostState.showSnackbar(strings.snackTieWinnerPicked)
                }
            }
        },
        onPickTieManual = { restaurantId ->
            viewModel.pickTieWinnerManually(sessionId, restaurantId) {
                scope.launch {
                    snackbarHostState.showSnackbar(strings.snackTieWinnerPicked)
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GroupPollResultScreenContent(
    uiState: GroupPollSessionView?,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onDone: () -> Unit = {},
    onOpenDetail: (String) -> Unit = {},
    onLogExpensePrefill: (ExpensePrefill) -> Unit = {},
    onSpinTieBreaker: () -> Unit = {},
    onPickTieManual: (String) -> Unit = {}
) {
    val strings = LocalMopoStrings.current
    val lang = strings.language
    val extended = LocalMopoColors.current

    val view = uiState
    if (view == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val session = view.session
    val isTied = session.status == GroupSessionStatus.TIE_PENDING && view.tiedCandidateIds.size > 1
    val winner = view.winner
    val maxVotes = (view.tallies.maxOfOrNull { it.voteCount } ?: 1).coerceAtLeast(1)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.groupWinnerTitle) },
                actions = {
                    TextButton(onClick = onDone) {
                        Text(strings.actionDone)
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
            item {
                Text(
                    text = "${session.sessionName} • ${session.memberCount} ${strings.groupPeopleUnit} • ${Formatters.formatDurationMmSs(session.durationSeconds)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isTied) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extended.budgetWarnBg,
                        contentColor = extended.budgetWarnFg,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.groupTieTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = strings.groupTieDesc,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            val tiedTallies = view.tallies.filter { it.restaurantId in view.tiedCandidateIds }
                            tiedTallies.forEach { item ->
                                Surface(
                                    onClick = { onPickTieManual(item.restaurantId) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        LocalFoodImage(
                                            assetName = item.imageAssetName,
                                            contentDescription = item.restaurantName,
                                            category = item.category,
                                            modifier = Modifier.size(44.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            fallbackIconSize = 20.dp
                                        )
                                        Text(
                                            text = item.restaurantName,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${item.voteCount} ${strings.groupVotesUnit}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = onSpinTieBreaker,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.Casino, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.groupTieSpinBtn)
                            }
                        }
                    }
                }
            } else if (winner != null) {
                item {
                    val winVotes = view.tallies.firstOrNull { it.restaurantId == winner.id }?.voteCount ?: 0
                    val pct = if (session.memberCount > 0) {
                        ((winVotes.toFloat() / session.memberCount.toFloat()) * 100f).toInt().coerceAtMost(100)
                    } else 0

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LocalFoodImage(
                                assetName = winner.imageAssetName,
                                contentDescription = winner.name,
                                category = winner.primaryCategory,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                                shape = RoundedCornerShape(14.dp),
                                fallbackIconSize = 48.dp
                            )
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = strings.groupWinnerBanner,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = winner.name,
                                style = MaterialTheme.typography.headlineMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${strings.categoryLabel(winner.primaryCategory)} • ${winner.area.displayName} • ${Formatters.formatRupiah(winner.minPriceIdr, lang)}–${Formatters.formatRupiah(winner.maxPriceIdr, lang)}",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            RealPriceBadge()
                            Text(
                                text = "$winVotes/${session.memberCount} ${strings.groupWinnerAgreedSuffix} ($pct%)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            when (session.resolutionMethod) {
                                WinnerResolutionMethod.TIE_RANDOM -> Text(
                                    text = strings.groupTieResolvedRandom,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                WinnerResolutionMethod.TIE_HOST_PICK -> Text(
                                    text = strings.groupTieResolvedHost,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                else -> Unit
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = strings.groupWinnerSavedNote,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            // Vote Breakdown Bar Chart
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.groupVoteBreakdown,
                            style = MaterialTheme.typography.titleMedium
                        )
                        view.tallies.forEachIndexed { idx, row ->
                            val isWin = row.restaurantId == session.winnerRestaurantId
                            val frac = (row.voteCount.toFloat() / maxVotes.toFloat()).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${row.restaurantName}",
                                        style = if (isWin) {
                                            MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        } else {
                                            MaterialTheme.typography.bodyMedium
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${row.voteCount} ${strings.groupVotesUnit}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (isWin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { frac },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (isWin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            if (winner != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                onLogExpensePrefill(
                                    ExpensePrefill(
                                        foodName = winner.signatureMenuName,
                                        restaurantId = winner.id,
                                        restaurantName = winner.name,
                                        amountIdr = winner.signatureMenuPriceIdr,
                                        category = winner.primaryCategory,
                                        source = ExpenseSource.GROUP,
                                        decisionHistoryId = view.decisionHistoryId
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.AccountBalanceWallet, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.groupCtaLogMyExpense)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenDetail(winner.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(strings.btnViewDetail)
                            }
                            FilledTonalButton(
                                onClick = onDone,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(strings.groupCtaNewPoll)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
