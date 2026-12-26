package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val gamesPlayed: Long = 0L,
    val gamesWon: Long = 0L,
    val pointsTotal: Long = 0L,
    val floresCount: Long = 0L,
    val trucosWon: Long = 0L,
    val envidosWon: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "4P_SCOREKEEPER",
    val teamAName: String = "Nosotros",
    val teamBName: String = "Ellos",
    val teamAPlayers: List<String> = emptyList(),
    val teamBPlayers: List<String> = emptyList(),
    val scoreA: Long = 0L,
    val scoreB: Long = 0L,
    val targetScore: Long = 24L,
    val winnerTeam: String = "A",
    val trucoPointsA: Long = 0L,
    val trucoPointsB: Long = 0L,
    val envidoPointsA: Long = 0L,
    val envidoPointsB: Long = 0L,
    val florPointsA: Long = 0L,
    val florPointsB: Long = 0L,
    val handsCount: Long = 0L,
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerStat(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val gamesPlayed: Long = 0L,
    val gamesWon: Long = 0L,
    val pointsScored: Long = 0L,
    val trucosWon: Long = 0L,
    val envidosWon: Long = 0L,
    val floresCount: Long = 0L,
    val pericoCount: Long = 0L,
    val streakCurrent: Long = 0L,
    val streakBest: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val winRatePercent: Int
        get() = if (gamesPlayed > 0L) ((gamesWon.toDouble() / gamesPlayed.toDouble()) * 100.0).toInt() else 0
}

@Keep
@IgnoreExtraProperties
data class MultiplayerRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val roomCode: String = "",
    val status: String = "waiting", // waiting | playing | finished
    val maxPlayers: Long = 2L,
    val targetScore: Long = 24L,
    val withFlor: Boolean = true,
    val playerUids: List<String> = emptyList(),
    val playerNames: List<String> = emptyList(),
    val playerTeams: List<String> = emptyList(),
    val scoreA: Long = 0L,
    val scoreB: Long = 0L,
    val handNumber: Long = 0L,
    val trickNumber: Long = 1L,
    val manoIndex: Long = 0L,
    val turnUid: String = "",
    val pendingReturnTurnUid: String = "",
    val handFinished: Boolean = false,
    val turnStartedAt: Timestamp? = null,
    val turnDurationSec: Long = 30L,
    val viraCode: String = "",
    val tableCards: List<String> = emptyList(),
    val trickWinners: List<String> = emptyList(),
    val trucoLevel: Long = 0L,
    val trucoCallerTeam: String = "",
    val envidoState: String = "",
    val envidoStake: Long = 0L,
    val envidoCallerTeam: String = "",
    val envidoReveals: List<String> = emptyList(),
    val florState: String = "",
    val florCallerTeam: String = "",
    val florReveals: List<String> = emptyList(),
    val showdownSummary: String = "",
    val pendingCall: String = "",
    val pendingFromTeam: String = "",
    val pendingFromUid: String = "",
    val quickReactionUid: String = "",
    val quickReactionText: String = "",
    val quickReactionAt: Timestamp? = null,
    val lastEvent: String = "",
    val winnerTeam: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerHand(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val cards: List<String> = emptyList(),
    val handNumber: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    val kind: String = "text", // text | chant | system
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeamSignal(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val team: String = "A",
    val partnerUids: List<String> = emptyList(),
    val signalCode: String = "",
    val signalTitle: String = "",
    val gesture: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
