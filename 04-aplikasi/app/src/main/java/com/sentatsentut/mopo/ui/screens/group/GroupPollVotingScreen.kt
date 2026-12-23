package com.sentatsentut.mopo.ui.screens.group

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentatsentut.mopo.domain.model.GroupSessionStatus
import com.sentatsentut.mopo.domain.util.Formatters
import com.sentatsentut.mopo.ui.components.LocalFoodImage
import com.sentatsentut.mopo.ui.components.MopoConfirmDialog
import com.sentatsentut.mopo.ui.i18n.LocalMopoStrings
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupPollVotingScreen(
    sessionId: Long,
    viewModel: GroupPollViewModel,
    onPollFinished: (Long) -> Unit,
    onCancelled: () -> Unit
) {
    LaunchedEffect(sessionId) {
        viewModel.bindSession(sessionId)
    }

    val sessionView by viewModel.activeSessionView.collectAsStateWithLifecycle()
    val votingState by viewModel.votingState.collectAsStateWithLifecycle()
    val strings = LocalMopoStrings.current
    val lang = strings.language

    var showCancelDialog by remember { mutableStateOf(false) }
    var elapsedSeconds by remember(sessionId) { mutableIntStateOf(0) }

    LaunchedEffect(sessionView?.session?.createdAt) {
        val createdAt = sessionView?.session?.createdAt ?: return@LaunchedEffect
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - createdAt) / 1000L).toInt().coerceAtLeast(0)
            delay(1_000L)
        }
    }

    // If session already completed or tie pending (e.g. resumed), jump straight to SCR-06
    LaunchedEffect(sessionView?.session?.status) {
        val status = sessionView?.session?.status
        if (status == GroupSessionStatus.COMPLETED || status == GroupSessionStatus.TIE_PENDING) {
            onPollFinished(sessionId)
        }
    }

    BackHandler {
        showCancelDialog = true
    }

    val view = sessionView
    if (view == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val session = view.session
    val currentIdx = session.currentVoterIndex.coerceIn(0, (session.memberCount - 1).coerceAtLeast(0))
    val voterName = session.memberNames.getOrNull(currentIdx) ?: "Member ${currentIdx + 1}"
    val nextVoterName = session.memberNames.getOrNull(currentIdx + 1)
    val progress = ((currentIdx + if (votingState.phase == VotingTurnPhase.VOTE) 0.5f else 0f) /
        session.memberCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { showCancelDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.actionCancel
                            )
                        }
                    },
                    title = {
                        Text(
                            text = "${session.sessionName} • ${currentIdx + 1} ${strings.groupTurnOf} ${session.memberCount}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                    },
                    actions = {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Text(
                                text = if (votingState.phase == VotingTurnPhase.VOTE) {
                                    "${votingState.selectedPicks.size}/2 • ${Formatters.formatDurationMmSs(elapsedSeconds)}"
                                } else {
                                    Formatters.formatDurationMmSs(elapsedSeconds)
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                )
            }
        },
        bottomBar = {
            if (votingState.phase == VotingTurnPhase.VOTE) {
                Surface(tonalElevation = 4.dp, shadowElevation = 6.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { viewModel.submitActiveVoterTurn(onPollFinished) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            val ctaText = if (nextVoterName != null) {
                                "${strings.groupVoteSubmitNextPrefix} $nextVoterName"
                            } else {
                                strings.groupVoteSubmitFinish
                            }
                            Text(ctaText)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (votingState.phase == VotingTurnPhase.HANDOFF) {
            // Sub-state 5A: Privacy Hand-off Screen
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = voterName.firstOrNull()?.uppercase() ?: "M",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = strings.groupHandoffInstruction,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = voterName,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.groupHandoffPrivacy,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))
                Button(
                    onClick = viewModel::beginVoterPickPhase,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text("${strings.groupHandoffReadyPrefix} $voterName")
                }
            }
        } else {
            // Sub-state 5B: Active Voter Selection
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "$voterName — ${strings.groupVoteInstruction}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        votingState.voteError?.let { err ->
                            Text(
                                text = strings.validationMessage(err),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                items(view.candidates, key = { it.id }) { cand ->
                    val isSelected = cand.id in votingState.selectedPicks
                    Surface(
                        onClick = { viewModel.toggleVoterPick(cand.id) },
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
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LocalFoodImage(
                                assetName = cand.imageAssetName,
                                contentDescription = cand.name,
                                category = cand.primaryCategory,
                                modifier = Modifier.size(66.dp),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cand.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = "${strings.categoryLabel(cand.primaryCategory)} • ${cand.area.displayName} • ${Formatters.formatRupiah(cand.minPriceIdr, lang)}–${Formatters.formatRupiah(cand.maxPriceIdr, lang)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${cand.signatureMenuName} (${Formatters.formatRupiah(cand.signatureMenuPriceIdr, lang)})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                            Icon(
                                imageVector = if (isSelected) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.RadioButtonUnchecked
                                },
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = viewModel::pickRandomForActiveVoter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.groupVoteSurprise)
                    }
                }
            }
        }
    }

    if (showCancelDialog) {
        MopoConfirmDialog(
            title = strings.dialogCancelPollTitle,
            message = strings.dialogCancelPollMsg,
            confirmLabel = strings.dialogCancelPollConfirm,
            dismissLabel = strings.dialogCancelPollDismiss,
            isDanger = true,
            onConfirm = {
                showCancelDialog = false
                viewModel.cancelActivePoll(sessionId, onCancelled)
            },
            onDismiss = { showCancelDialog = false }
        )
    }
}
