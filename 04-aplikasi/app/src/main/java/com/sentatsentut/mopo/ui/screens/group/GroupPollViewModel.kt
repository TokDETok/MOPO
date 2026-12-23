package com.sentatsentut.mopo.ui.screens.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sentatsentut.mopo.data.local.entity.GroupSessionEntity
import com.sentatsentut.mopo.data.local.entity.RestaurantEntity
import com.sentatsentut.mopo.data.repository.GroupPollRepository
import com.sentatsentut.mopo.data.repository.GroupPollSessionView
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.ValidationError
import com.sentatsentut.mopo.domain.model.WinnerResolutionMethod
import com.sentatsentut.mopo.domain.util.InputValidators
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GroupSetupUiState(
    val sessionName: String = "",
    val members: List<String> = listOf("Andi", "Bela", "Candra", "Dina"),
    val memberDraft: String = "",
    val maxBudgetIdr: Long? = 25_000L,
    val selectedArea: JogjaArea? = null,
    val selectedCategories: Set<FoodCategory> = FoodCategory.coreCategories.toSet(),
    val eligibleRestaurants: List<RestaurantEntity> = emptyList(),
    val selectedCandidateIds: List<String> = emptyList(),
    val validationError: ValidationError? = null,
    val maxCandidatesWarning: Boolean = false,
    val ongoingSessionId: Long? = null
)

enum class VotingTurnPhase {
    HANDOFF,
    VOTE
}

data class ActiveVotingUiState(
    val phase: VotingTurnPhase = VotingTurnPhase.HANDOFF,
    val selectedPicks: List<String> = emptyList(),
    val wasRandomPick: Boolean = false,
    val voteError: ValidationError? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class GroupPollViewModel(
    private val groupPollRepository: GroupPollRepository
) : ViewModel() {

    private val _setupState = MutableStateFlow(GroupSetupUiState())
    val setupState: StateFlow<GroupSetupUiState> = _setupState.asStateFlow()

    private val _votingState = MutableStateFlow(ActiveVotingUiState())
    val votingState: StateFlow<ActiveVotingUiState> = _votingState.asStateFlow()

    private val _activeSessionId = MutableStateFlow<Long?>(null)

    val recentCompletedSessions: StateFlow<List<GroupSessionEntity>> =
        groupPollRepository.observeRecentCompletedSessions(5).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val activeSessionView: StateFlow<GroupPollSessionView?> = _activeSessionId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else groupPollRepository.observeSessionView(id)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    init {
        refreshCandidatesAndOngoing()
    }

    fun refreshCandidatesAndOngoing() {
        viewModelScope.launch {
            val s = _setupState.value
            val eligible = groupPollRepository.getCandidatesForFilter(
                categories = s.selectedCategories.toList(),
                area = s.selectedArea,
                maxBudgetIdr = s.maxBudgetIdr
            )
            val ongoing = groupPollRepository.getOngoingSession()
            _setupState.update { current ->
                val kept = current.selectedCandidateIds.filter { id -> eligible.any { it.id == id } }
                val autoFilled = if (kept.size >= 3) {
                    kept
                } else {
                    val merged = kept.toMutableList()
                    for (cand in eligible) {
                        if (cand.id !in merged && merged.size < 4) {
                            merged += cand.id
                        }
                    }
                    merged
                }
                current.copy(
                    eligibleRestaurants = eligible,
                    selectedCandidateIds = autoFilled,
                    ongoingSessionId = ongoing?.id
                )
            }
        }
    }

    fun onSessionNameChanged(name: String) {
        _setupState.update { it.copy(sessionName = name.take(50)) }
    }

    fun onMemberDraftChanged(draft: String) {
        _setupState.update { it.copy(memberDraft = draft.take(25), validationError = null) }
    }

    fun addMember() {
        val current = _setupState.value
        val name = current.memberDraft.trim()
        if (name.isEmpty()) return
        val err = InputValidators.validateMemberAddition(current.members, name)
        if (err != null) {
            _setupState.update { it.copy(validationError = err) }
            return
        }
        _setupState.update {
            it.copy(
                members = it.members + name,
                memberDraft = "",
                validationError = null
            )
        }
    }

    fun removeMember(index: Int) {
        _setupState.update { current ->
            val updated = current.members.toMutableList().apply {
                if (index in indices) removeAt(index)
            }
            current.copy(members = updated, validationError = null)
        }
    }

    fun quickSetMembers(count: Int) {
        val presets = listOf("Andi", "Bela", "Candra", "Dina", "Eko", "Fira")
        _setupState.update {
            it.copy(
                members = presets.take(count),
                validationError = null
            )
        }
    }

    fun setGroupBudget(maxBudgetIdr: Long?) {
        _setupState.update { it.copy(maxBudgetIdr = maxBudgetIdr, validationError = null) }
        refreshCandidatesAndOngoing()
    }

    fun setGroupArea(area: JogjaArea?) {
        _setupState.update { it.copy(selectedArea = area, validationError = null) }
        refreshCandidatesAndOngoing()
    }

    fun toggleGroupCategory(category: FoodCategory) {
        _setupState.update { current ->
            val next = current.selectedCategories.toMutableSet()
            if (category in next && next.size > 1) {
                next.remove(category)
            } else {
                next.add(category)
            }
            current.copy(selectedCategories = next, validationError = null)
        }
        refreshCandidatesAndOngoing()
    }

    fun toggleCandidate(restaurantId: String) {
        _setupState.update { current ->
            val list = current.selectedCandidateIds.toMutableList()
            if (restaurantId in list) {
                list.remove(restaurantId)
                current.copy(
                    selectedCandidateIds = list,
                    validationError = null,
                    maxCandidatesWarning = false
                )
            } else {
                if (list.size >= 5) {
                    current.copy(maxCandidatesWarning = true)
                } else {
                    list.add(restaurantId)
                    current.copy(
                        selectedCandidateIds = list,
                        validationError = null,
                        maxCandidatesWarning = false
                    )
                }
            }
        }
    }

    fun clearMaxCandidateWarning() {
        _setupState.update { it.copy(maxCandidatesWarning = false) }
    }

    fun startNewPoll(defaultSessionName: String, onSessionCreated: (Long) -> Unit) {
        val s = _setupState.value
        val memberErr = InputValidators.validateGroupMembers(s.members)
        if (memberErr != null) {
            _setupState.update { it.copy(validationError = memberErr) }
            return
        }
        val candErr = InputValidators.validateGroupCandidates(s.selectedCandidateIds)
        if (candErr != null) {
            _setupState.update { it.copy(validationError = candErr) }
            return
        }

        viewModelScope.launch {
            val id = groupPollRepository.createSession(
                sessionName = s.sessionName.trim().ifEmpty { defaultSessionName },
                memberNames = s.members,
                maxBudgetIdr = s.maxBudgetIdr,
                selectedAreaCode = s.selectedArea?.name ?: JogjaArea.ALL_DIY_CODE,
                selectedCategories = s.selectedCategories.toList(),
                candidateIds = s.selectedCandidateIds
            )
            _activeSessionId.value = id
            _votingState.value = ActiveVotingUiState(phase = VotingTurnPhase.HANDOFF)
            onSessionCreated(id)
        }
    }

    fun bindSession(sessionId: Long) {
        if (_activeSessionId.value != sessionId) {
            _activeSessionId.value = sessionId
            _votingState.value = ActiveVotingUiState(phase = VotingTurnPhase.HANDOFF)
        }
    }

    fun beginVoterPickPhase() {
        _votingState.update {
            it.copy(
                phase = VotingTurnPhase.VOTE,
                selectedPicks = emptyList(),
                wasRandomPick = false,
                voteError = null
            )
        }
    }

    fun toggleVoterPick(restaurantId: String) {
        _votingState.update { current ->
            val list = current.selectedPicks.toMutableList()
            if (restaurantId in list) {
                list.remove(restaurantId)
                current.copy(selectedPicks = list, wasRandomPick = false, voteError = null)
            } else {
                if (list.size >= 2) {
                    current.copy(voteError = ValidationError.GroupMaxVotePick)
                } else {
                    list.add(restaurantId)
                    current.copy(selectedPicks = list, wasRandomPick = false, voteError = null)
                }
            }
        }
    }

    fun pickRandomForActiveVoter() {
        val candidates = activeSessionView.value?.candidates ?: return
        if (candidates.isEmpty()) return
        val picked = candidates.random()
        _votingState.update {
            it.copy(
                selectedPicks = listOf(picked.id),
                wasRandomPick = true,
                voteError = null
            )
        }
    }

    fun submitActiveVoterTurn(onPollCompleted: (Long) -> Unit) {
        val view = activeSessionView.value ?: return
        val vState = _votingState.value
        val err = InputValidators.validateVoterPicks(vState.selectedPicks)
        if (err != null) {
            _votingState.update { it.copy(voteError = err) }
            return
        }

        val session = view.session
        val voterIdx = session.currentVoterIndex
        val voterName = session.memberNames.getOrNull(voterIdx) ?: "Member ${voterIdx + 1}"

        viewModelScope.launch {
            val finished = groupPollRepository.submitMemberTurn(
                sessionId = session.id,
                voterIndex = voterIdx,
                voterName = voterName,
                pickedRestaurantIds = vState.selectedPicks,
                isRandomPick = vState.wasRandomPick
            )
            _votingState.value = ActiveVotingUiState(phase = VotingTurnPhase.HANDOFF)
            if (finished) {
                refreshCandidatesAndOngoing()
                onPollCompleted(session.id)
            }
        }
    }

    fun cancelActivePoll(sessionId: Long, onCancelled: () -> Unit) {
        viewModelScope.launch {
            groupPollRepository.cancelSession(sessionId)
            _activeSessionId.value = null
            _votingState.value = ActiveVotingUiState()
            refreshCandidatesAndOngoing()
            onCancelled()
        }
    }

    fun spinFairTieBreaker(sessionId: Long, onResolved: () -> Unit) {
        val tied = activeSessionView.value?.tiedCandidateIds ?: return
        if (tied.isEmpty()) return
        val winnerId = tied.random()
        viewModelScope.launch {
            groupPollRepository.resolveTie(
                sessionId = sessionId,
                winnerRestaurantId = winnerId,
                method = WinnerResolutionMethod.TIE_RANDOM
            )
            refreshCandidatesAndOngoing()
            onResolved()
        }
    }

    fun pickTieWinnerManually(sessionId: Long, restaurantId: String, onResolved: () -> Unit) {
        viewModelScope.launch {
            groupPollRepository.resolveTie(
                sessionId = sessionId,
                winnerRestaurantId = restaurantId,
                method = WinnerResolutionMethod.TIE_HOST_PICK
            )
            refreshCandidatesAndOngoing()
            onResolved()
        }
    }

    fun resetForAccountChange() {
        _activeSessionId.value = null
        _votingState.value = ActiveVotingUiState()
        _setupState.value = GroupSetupUiState()
    }

    class Factory(private val groupPollRepository: GroupPollRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GroupPollViewModel(groupPollRepository) as T
        }
    }
}
