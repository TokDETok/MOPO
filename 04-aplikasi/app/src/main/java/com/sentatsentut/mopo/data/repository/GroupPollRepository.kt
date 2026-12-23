package com.sentatsentut.mopo.data.repository

import androidx.room.withTransaction
import com.sentatsentut.mopo.data.local.MopoDatabase
import com.sentatsentut.mopo.data.local.dao.DecisionHistoryDao
import com.sentatsentut.mopo.data.local.dao.GroupPollDao
import com.sentatsentut.mopo.data.local.dao.RestaurantDao
import com.sentatsentut.mopo.data.local.entity.DecisionHistoryEntity
import com.sentatsentut.mopo.data.local.entity.GroupSessionEntity
import com.sentatsentut.mopo.data.local.entity.GroupVoteEntity
import com.sentatsentut.mopo.data.local.entity.RestaurantEntity
import com.sentatsentut.mopo.data.local.entity.UserAccountEntity
import com.sentatsentut.mopo.data.local.prefs.MopoPreferencesDataStore
import com.sentatsentut.mopo.domain.model.DecisionMode
import com.sentatsentut.mopo.domain.model.FoodCategory
import com.sentatsentut.mopo.domain.model.GroupSessionStatus
import com.sentatsentut.mopo.domain.model.HabitEventType
import com.sentatsentut.mopo.domain.model.JogjaArea
import com.sentatsentut.mopo.domain.model.VoteTallyModel
import com.sentatsentut.mopo.domain.model.WinnerResolutionMethod
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

data class GroupPollSessionView(
    val session: GroupSessionEntity,
    val candidates: List<RestaurantEntity>,
    val tallies: List<VoteTallyModel>,
    val tiedCandidateIds: List<String>,
    val winner: RestaurantEntity?,
    val decisionHistoryId: Long? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class GroupPollRepository(
    private val database: MopoDatabase,
    private val groupPollDao: GroupPollDao,
    private val restaurantDao: RestaurantDao,
    private val decisionHistoryDao: DecisionHistoryDao,
    private val preferences: MopoPreferencesDataStore,
    private val authRepository: AuthRepository
) {

    fun observeRecentCompletedSessions(limit: Int = 5): Flow<List<GroupSessionEntity>> {
        return preferences.activeAccountIdFlow
            .map { it.ifBlank { UserAccountEntity.LEGACY_DEFAULT_ACCOUNT_ID } }
            .flatMapLatest { accountId ->
                groupPollDao.observeRecentCompletedSessions(accountId, limit)
            }
    }

    suspend fun getCandidatesForFilter(
        categories: List<FoodCategory>,
        area: JogjaArea?,
        maxBudgetIdr: Long?
    ): List<RestaurantEntity> {
        val effectiveCategories = categories.ifEmpty { FoodCategory.coreCategories }
        return restaurantDao.getGroupPollCandidates(
            categories = effectiveCategories,
            area = area,
            maxBudgetIdr = maxBudgetIdr
        )
    }

    suspend fun getRestaurantsByIds(ids: List<String>): List<RestaurantEntity> {
        if (ids.isEmpty()) return emptyList()
        val map = restaurantDao.getRestaurantsByIds(ids).associateBy { it.id }
        return ids.mapNotNull { map[it] }
    }

    suspend fun getOngoingSession(): GroupSessionEntity? {
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        return groupPollDao.getOngoingSession(accountId)
    }

    suspend fun createSession(
        sessionName: String,
        memberNames: List<String>,
        maxBudgetIdr: Long?,
        selectedAreaCode: String,
        selectedCategories: List<FoodCategory>,
        candidateIds: List<String>
    ): Long {
        val now = System.currentTimeMillis()
        val accountId = authRepository.getActiveAccountIdOrLegacy()
        val session = GroupSessionEntity(
            accountId = accountId,
            sessionName = sessionName.trim(),
            memberNames = memberNames,
            memberCount = memberNames.size,
            maxBudgetIdr = maxBudgetIdr,
            selectedArea = selectedAreaCode,
            selectedCategories = selectedCategories,
            candidateRestaurantIds = candidateIds,
            status = GroupSessionStatus.ONGOING,
            currentVoterIndex = 0,
            createdAt = now
        )
        return groupPollDao.insertSession(session)
    }

    /**
     * Submits 1-2 votes for the active member atomically.
     * Returns true when all members have voted and session transitions to result screen.
     */
    suspend fun submitMemberTurn(
        sessionId: Long,
        voterIndex: Int,
        voterName: String,
        pickedRestaurantIds: List<String>,
        isRandomPick: Boolean
    ): Boolean {
        val now = System.currentTimeMillis()
        val session = groupPollDao.getSessionByIdOnce(sessionId) ?: return false

        val votes = pickedRestaurantIds.distinct().take(2).map { rid ->
            GroupVoteEntity(
                sessionId = sessionId,
                voterIndex = voterIndex,
                voterName = voterName,
                restaurantId = rid,
                isRandomPick = isRandomPick,
                votedAt = now
            )
        }

        val nextIndex = voterIndex + 1
        groupPollDao.submitVoterTurnTransaction(
            sessionId = sessionId,
            votes = votes,
            nextIndex = nextIndex
        )

        if (nextIndex < session.memberCount) {
            return false
        }

        val durationSec = ((now - session.createdAt) / 1000L).toInt().coerceAtLeast(1)
        val rawTally = groupPollDao.getVoteTallyOnce(sessionId).associate { it.restaurantId to it.voteCount }
        val counts = session.candidateRestaurantIds.associateWith { rawTally[it] ?: 0 }
        val maxVotes = counts.values.maxOrNull() ?: 0
        val leaders = counts.filterValues { it == maxVotes }.keys.toList()

        if (leaders.size == 1) {
            val winnerId = leaders.first()
            finalizeWinnerInternal(
                session = session,
                winnerId = winnerId,
                method = WinnerResolutionMethod.MAJORITY,
                durationSeconds = durationSec,
                completedAt = now
            )
        } else {
            groupPollDao.markSessionTiePending(
                sessionId = sessionId,
                durationSeconds = durationSec
            )
        }
        return true
    }

    suspend fun resolveTie(
        sessionId: Long,
        winnerRestaurantId: String,
        method: WinnerResolutionMethod
    ) {
        val session = groupPollDao.getSessionByIdOnce(sessionId) ?: return
        val now = System.currentTimeMillis()
        val durationSec = if (session.durationSeconds > 0) {
            session.durationSeconds
        } else {
            ((now - session.createdAt) / 1000L).toInt().coerceAtLeast(1)
        }
        finalizeWinnerInternal(
            session = session,
            winnerId = winnerRestaurantId,
            method = method,
            durationSeconds = durationSec,
            completedAt = now
        )
    }

    private suspend fun finalizeWinnerInternal(
        session: GroupSessionEntity,
        winnerId: String,
        method: WinnerResolutionMethod,
        durationSeconds: Int,
        completedAt: Long
    ) {
        val winner = restaurantDao.getRestaurantById(winnerId) ?: return
        val accountId = session.accountId.ifBlank { authRepository.getActiveAccountIdOrLegacy() }
        database.withTransaction {
            groupPollDao.completeSession(
                sessionId = session.id,
                winnerId = winner.id,
                winnerName = winner.name,
                method = method,
                durationSeconds = durationSeconds,
                completedAt = completedAt
            )
            decisionHistoryDao.insert(
                DecisionHistoryEntity(
                    accountId = accountId,
                    mode = DecisionMode.GROUP,
                    restaurantId = winner.id,
                    restaurantNameSnapshot = winner.name,
                    categorySnapshot = winner.primaryCategory,
                    areaSnapshot = winner.area.name,
                    estimatedPriceIdr = winner.signatureMenuPriceIdr,
                    groupSessionId = session.id,
                    memberCount = session.memberCount,
                    decidedAt = completedAt
                )
            )
        }
        authRepository.recomputeHabitsAndPostEventAsync(
            accountId = accountId,
            eventType = HabitEventType.GROUP_DECISION,
            category = winner.primaryCategory.name,
            area = winner.area.name,
            restaurantId = winner.id,
            restaurantName = winner.name,
            amountIdr = winner.signatureMenuPriceIdr,
            occurredAt = completedAt
        )
    }

    suspend fun cancelSession(sessionId: Long) {
        groupPollDao.cancelAndDeleteOngoingSession(sessionId)
    }

    fun observeSessionView(sessionId: Long): Flow<GroupPollSessionView?> {
        return combine(
            groupPollDao.observeSessionById(sessionId),
            groupPollDao.observeVoteTally(sessionId),
            restaurantDao.observeAllActiveRestaurants(),
            decisionHistoryDao.observeIdByGroupSession(sessionId)
        ) { session, tallyRows, allActive, historyId ->
            if (session == null) return@combine null
            val activeMap = allActive.associateBy { it.id }
            val candidates = session.candidateRestaurantIds.mapNotNull { activeMap[it] }
            val tallyMap = tallyRows.associate { it.restaurantId to it.voteCount }

            val tallies = candidates.map { r ->
                VoteTallyModel(
                    restaurantId = r.id,
                    restaurantName = r.name,
                    category = r.primaryCategory,
                    area = r.area,
                    imageAssetName = r.imageAssetName,
                    minPriceIdr = r.minPriceIdr,
                    maxPriceIdr = r.maxPriceIdr,
                    voteCount = tallyMap[r.id] ?: 0
                )
            }.sortedWith(
                compareByDescending<VoteTallyModel> { it.voteCount }.thenBy { it.restaurantName }
            )

            val maxVotes = tallies.maxOfOrNull { it.voteCount } ?: 0
            val tiedIds = if (session.status == GroupSessionStatus.TIE_PENDING) {
                tallies.filter { it.voteCount == maxVotes }.map { it.restaurantId }
            } else {
                emptyList()
            }
            val winner = session.winnerRestaurantId?.let { activeMap[it] }

            GroupPollSessionView(
                session = session,
                candidates = candidates,
                tallies = tallies,
                tiedCandidateIds = tiedIds,
                winner = winner,
                decisionHistoryId = historyId
            )
        }
    }
}
