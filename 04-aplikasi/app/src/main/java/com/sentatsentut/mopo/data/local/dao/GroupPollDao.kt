package com.sentatsentut.mopo.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.sentatsentut.mopo.data.local.entity.GroupSessionEntity
import com.sentatsentut.mopo.data.local.entity.GroupVoteEntity
import com.sentatsentut.mopo.domain.model.WinnerResolutionMethod
import kotlinx.coroutines.flow.Flow

data class VoteTallyProjection(
    @ColumnInfo(name = "restaurant_id") val restaurantId: String,
    @ColumnInfo(name = "vote_count") val voteCount: Int
)

@Dao
interface GroupPollDao {

    @Insert
    suspend fun insertSession(session: GroupSessionEntity): Long

    @Query("SELECT * FROM group_sessions WHERE id = :sessionId LIMIT 1")
    fun observeSessionById(sessionId: Long): Flow<GroupSessionEntity?>

    @Query("SELECT * FROM group_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionByIdOnce(sessionId: Long): GroupSessionEntity?

    @Query(
        """
        SELECT * FROM group_sessions
        WHERE account_id = :accountId AND status IN ('ONGOING', 'TIE_PENDING')
        ORDER BY created_at DESC
        LIMIT 1
        """
    )
    suspend fun getOngoingSession(accountId: String): GroupSessionEntity?

    @Query(
        """
        SELECT * FROM group_sessions
        WHERE account_id = :accountId AND status = 'COMPLETED'
        ORDER BY completed_at DESC, created_at DESC
        LIMIT :limit
        """
    )
    fun observeRecentCompletedSessions(
        accountId: String,
        limit: Int = 5
    ): Flow<List<GroupSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVotes(votes: List<GroupVoteEntity>)

    @Query("UPDATE group_sessions SET current_voter_index = :nextIndex WHERE id = :sessionId")
    suspend fun updateCurrentVoterIndex(sessionId: Long, nextIndex: Int)

    @Transaction
    suspend fun submitVoterTurnTransaction(
        sessionId: Long,
        votes: List<GroupVoteEntity>,
        nextIndex: Int
    ) {
        insertVotes(votes)
        updateCurrentVoterIndex(sessionId, nextIndex)
    }

    @Query(
        """
        SELECT restaurant_id, COUNT(*) AS vote_count
        FROM group_votes
        WHERE session_id = :sessionId
        GROUP BY restaurant_id
        ORDER BY vote_count DESC
        """
    )
    fun observeVoteTally(sessionId: Long): Flow<List<VoteTallyProjection>>

    @Query(
        """
        SELECT restaurant_id, COUNT(*) AS vote_count
        FROM group_votes
        WHERE session_id = :sessionId
        GROUP BY restaurant_id
        ORDER BY vote_count DESC
        """
    )
    suspend fun getVoteTallyOnce(sessionId: Long): List<VoteTallyProjection>

    @Query(
        """
        UPDATE group_sessions
        SET status = 'TIE_PENDING', duration_seconds = :durationSeconds
        WHERE id = :sessionId
        """
    )
    suspend fun markSessionTiePending(sessionId: Long, durationSeconds: Int)

    @Query(
        """
        UPDATE group_sessions
        SET status = 'COMPLETED',
            winner_restaurant_id = :winnerId,
            winner_restaurant_name_snapshot = :winnerName,
            resolution_method = :method,
            duration_seconds = :durationSeconds,
            completed_at = :completedAt
        WHERE id = :sessionId
        """
    )
    suspend fun completeSession(
        sessionId: Long,
        winnerId: String,
        winnerName: String,
        method: WinnerResolutionMethod,
        durationSeconds: Int,
        completedAt: Long
    )

    @Query(
        """
        DELETE FROM group_sessions
        WHERE id = :sessionId AND status IN ('ONGOING', 'TIE_PENDING')
        """
    )
    suspend fun cancelAndDeleteOngoingSession(sessionId: Long)
}
