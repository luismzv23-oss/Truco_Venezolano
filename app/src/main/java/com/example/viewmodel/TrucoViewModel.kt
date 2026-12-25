package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.ChatMessage
import com.example.data.GuestLocalStore
import com.example.data.MatchRecord
import com.example.data.MultiplayerRoom
import com.example.data.PlayerHand
import com.example.data.PlayerStat
import com.example.data.SettingsStore
import com.example.data.TrucoRepository
import com.example.data.UiState
import com.example.data.UserProfile
import kotlinx.coroutines.flow.flowOf
import com.example.domain.SpanishCard
import com.example.domain.TrucoEngine
import com.example.notifications.TurnNotifier
import com.example.ui.theme.ThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ScoreCategory(val label: String) {
    TRUCO("Truco"),
    ENVIDO("Envido"),
    FLOR("Flor"),
    MANUAL("Ajuste")
}

data class ScoreEvent(
    val team: String, // "A" or "B"
    val points: Int,
    val category: ScoreCategory,
    val label: String
)

data class ScoreboardState(
    val playerCount: Int = 4, // 2 or 4
    val targetScore: Int = 24, // 12 or 24
    val withFlor: Boolean = true,
    val teamAName: String = "Nosotros",
    val teamBName: String = "Ellos",
    val teamAPlayers: List<String> = listOf("Jugador 1", "Jugador 2"),
    val teamBPlayers: List<String> = listOf("Rival 1", "Rival 2"),
    val scoreA: Int = 0,
    val scoreB: Int = 0,
    val trucoPointsA: Int = 0,
    val trucoPointsB: Int = 0,
    val envidoPointsA: Int = 0,
    val envidoPointsB: Int = 0,
    val florPointsA: Int = 0,
    val florPointsB: Int = 0,
    val events: List<ScoreEvent> = emptyList(),
    val startedAtMillis: Long = System.currentTimeMillis(),
    val savedMatchId: String? = null
) {
    val winnerTeam: String?
        get() = when {
            scoreA >= targetScore -> "A"
            scoreB >= targetScore -> "B"
            else -> null
        }

    val handsCount: Int
        get() = events.count { it.category == ScoreCategory.TRUCO || it.category == ScoreCategory.MANUAL && it.points > 0 }
}

data class BotGameState(
    val playerCount: Int = 2, // 2 = Solo (1 vs 1), 4 = Parejas (2 vs 2)
    val targetScore: Int = 24,
    val withFlor: Boolean = true,
    val scoreA: Int = 0,
    val scoreB: Int = 0,
    val trucoPointsA: Int = 0,
    val trucoPointsB: Int = 0,
    val envidoPointsA: Int = 0,
    val envidoPointsB: Int = 0,
    val florPointsA: Int = 0,
    val florPointsB: Int = 0,
    val handNumber: Int = 1,
    val isUserMano: Boolean = true,
    val isUserTurn: Boolean = true,
    val manoSeat: Int = 0,
    val turnSeat: Int = 0,
    val vira: SpanishCard = SpanishCard.fullDeck().first(),
    val userHand: List<SpanishCard> = emptyList(),
    val botHand: List<SpanishCard> = emptyList(),
    val hands: List<List<SpanishCard>> = emptyList(),
    val playedBySeat: List<List<SpanishCard>> = List(4) { emptyList() },
    val currentTrickPlayed: List<Pair<Int, SpanishCard>> = emptyList(),
    val userPlayedCard: SpanishCard? = null,
    val botPlayedCard: SpanishCard? = null,
    val playedTricks: List<Pair<SpanishCard?, SpanishCard?>> = emptyList(),
    val trickWinners: List<String> = emptyList(),
    val trucoLevel: Int = 0, // 0=none(1), 1=truco(3), 2=retruco(6), 3=vale9(9), 4=partido
    val trucoOwner: String = "", // "A" or "B"
    val envidoDone: Boolean = false,
    val florDone: Boolean = false,
    val pendingCall: String = "", // "", "truco", "retruco", "vale9", "partido", "envido", "envido_doble", "falta_envido", "flor"
    val pendingFrom: String = "", // "A" or "B"
    val pendingCallerName: String = "Bot Criollo",
    val log: List<String> = emptyList(),
    val handFinished: Boolean = false,
    val winnerTeam: String? = null,
    val savedToCloud: Boolean = false,
    val startedAtMillis: Long = System.currentTimeMillis()
)

class TrucoViewModel(
    private val repository: TrucoRepository?,
    private val guestStore: GuestLocalStore,
    private val settingsStore: SettingsStore,
    private val appContext: Context,
    val currentUserId: String,
    val currentUserName: String,
    val isGuest: Boolean = false
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val profileState: StateFlow<UiState<UserProfile?>> = (
        if (isGuest || repository == null) guestStore.profile
        else repository.observeProfile(currentUserId)
    )
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { emitError("profile", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val matchesState: StateFlow<UiState<List<MatchRecord>>> = (
        if (isGuest || repository == null) guestStore.matches
        else repository.observeMatches(currentUserId)
    )
        .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
        .catch { emitError("matches", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val playersState: StateFlow<UiState<List<PlayerStat>>> = (
        if (isGuest || repository == null) guestStore.players
        else repository.observePlayers(currentUserId)
    )
        .map<List<PlayerStat>, UiState<List<PlayerStat>>> { UiState.Success(it) }
        .catch { emitError("players", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val waitingRoomsState: StateFlow<UiState<List<MultiplayerRoom>>> = (
        if (isGuest || repository == null) flowOf(emptyList())
        else repository.observeWaitingRooms(currentUserId)
    )
        .map<List<MultiplayerRoom>, UiState<List<MultiplayerRoom>>> { UiState.Success(it) }
        .catch { emitError("waitingRooms", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val myRoomsState: StateFlow<UiState<List<MultiplayerRoom>>> = (
        if (isGuest || repository == null) flowOf(emptyList())
        else repository.observeMyRooms(currentUserId)
    )
        .map<List<MultiplayerRoom>, UiState<List<MultiplayerRoom>>> { UiState.Success(it) }
        .catch { emitError("myRooms", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _scoreboard = MutableStateFlow(
        ScoreboardState(
            teamAPlayers = listOf(currentUserName.ifBlank { "Tú" }, "Compañero")
        )
    )
    val scoreboard: StateFlow<ScoreboardState> = _scoreboard.asStateFlow()

    private val _botGame = MutableStateFlow(BotGameState())
    val botGame: StateFlow<BotGameState> = _botGame.asStateFlow()

    // Active online room observation
    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _activeRoom = MutableStateFlow<MultiplayerRoom?>(null)
    val activeRoom: StateFlow<MultiplayerRoom?> = _activeRoom.asStateFlow()

    private val _myOnlineHand = MutableStateFlow<PlayerHand?>(null)
    val myOnlineHand: StateFlow<PlayerHand?> = _myOnlineHand.asStateFlow()

    private val _roomMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val roomMessages: StateFlow<List<ChatMessage>> = _roomMessages.asStateFlow()

    private var roomJob: Job? = null
    private var handJob: Job? = null
    private var messagesJob: Job? = null
    private var botLoopJob: Job? = null
    private var lastNotifiedKey: String = ""

    init {
        viewModelScope.launch {
            if (isGuest || repository == null) {
                guestStore.load()
            } else {
                repository.ensureUserProfile()
            }
        }
        startNewBotMatch()
        viewModelScope.launch {
            val cfg = settingsStore.settingsFlow.first()
            val cur = _botGame.value
            val untouched = cur.handNumber == 1 &&
                cur.scoreA == 0 &&
                cur.scoreB == 0 &&
                cur.playedBySeat.all { it.isEmpty() } &&
                cur.pendingCall.isBlank() &&
                !cur.handFinished
            if (untouched && (cur.playerCount != cfg.defaultPlayerCount || cur.targetScore != cfg.defaultTargetScore || cur.withFlor != cfg.withFlor)) {
                startNewBotMatch(
                    playerCount = cfg.defaultPlayerCount,
                    targetScore = cfg.defaultTargetScore,
                    withFlor = cfg.withFlor
                )
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // --- Settings ---
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsStore.setThemeMode(mode) }
    fun setDefaultTargetScore(target: Int) = viewModelScope.launch {
        settingsStore.setDefaultTargetScore(target)
        _scoreboard.update { if (it.events.isEmpty()) it.copy(targetScore = target) else it }
        _botGame.update { if (it.scoreA == 0 && it.scoreB == 0) it.copy(targetScore = target) else it }
    }
    fun setDefaultPlayerCount(count: Int) = viewModelScope.launch {
        settingsStore.setDefaultPlayerCount(count)
        _scoreboard.update { if (it.events.isEmpty()) it.copy(playerCount = count) else it }
        setBotPlayerCount(count)
    }
    fun setWithFlor(enabled: Boolean) = viewModelScope.launch {
        settingsStore.setWithFlor(enabled)
        _scoreboard.update { it.copy(withFlor = enabled) }
        _botGame.update { if (it.handNumber == 1 && !it.florDone && !it.envidoDone) it.copy(withFlor = enabled) else it }
    }
    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsStore.setNotificationsEnabled(enabled)
    }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsStore.setHapticsEnabled(enabled)
    }

    // --- Scoreboard (Anotador) ---
    fun updateScoreboardConfig(
        playerCount: Int,
        targetScore: Int,
        withFlor: Boolean,
        teamAName: String,
        teamBName: String,
        teamAPlayers: List<String>,
        teamBPlayers: List<String>
    ) {
        _scoreboard.update {
            it.copy(
                playerCount = if (playerCount == 2) 2 else 4,
                targetScore = if (targetScore == 12) 12 else 24,
                withFlor = withFlor,
                teamAName = teamAName.trim().ifBlank { "Nosotros" }.take(40),
                teamBName = teamBName.trim().ifBlank { "Ellos" }.take(40),
                teamAPlayers = teamAPlayers.map { p -> p.trim().take(40) }.filter { p -> p.isNotBlank() }.take(2)
                    .ifEmpty { listOf("Jugador 1") },
                teamBPlayers = teamBPlayers.map { p -> p.trim().take(40) }.filter { p -> p.isNotBlank() }.take(2)
                    .ifEmpty { listOf("Rival 1") }
            )
        }
    }

    fun addPoints(team: String, points: Int, category: ScoreCategory, label: String) {
        _scoreboard.update { cur ->
            val newA = if (team == "A") (cur.scoreA + points).coerceIn(0, 100) else cur.scoreA
            val newB = if (team == "B") (cur.scoreB + points).coerceIn(0, 100) else cur.scoreB
            val event = ScoreEvent(team, points, category, label)
            cur.copy(
                scoreA = newA,
                scoreB = newB,
                trucoPointsA = cur.trucoPointsA + if (team == "A" && category == ScoreCategory.TRUCO) points.coerceAtLeast(0) else 0,
                trucoPointsB = cur.trucoPointsB + if (team == "B" && category == ScoreCategory.TRUCO) points.coerceAtLeast(0) else 0,
                envidoPointsA = cur.envidoPointsA + if (team == "A" && category == ScoreCategory.ENVIDO) points.coerceAtLeast(0) else 0,
                envidoPointsB = cur.envidoPointsB + if (team == "B" && category == ScoreCategory.ENVIDO) points.coerceAtLeast(0) else 0,
                florPointsA = cur.florPointsA + if (team == "A" && category == ScoreCategory.FLOR) points.coerceAtLeast(0) else 0,
                florPointsB = cur.florPointsB + if (team == "B" && category == ScoreCategory.FLOR) points.coerceAtLeast(0) else 0,
                events = cur.events + event
            )
        }
    }

    fun addFaltaEnvido(team: String) {
        val cur = _scoreboard.value
        val pts = TrucoEngine.faltaEnvidoPoints(cur.scoreA, cur.scoreB, cur.targetScore)
        addPoints(team, pts, ScoreCategory.ENVIDO, "Falta Envido (+$pts)")
    }

    fun undoLastScore() {
        _scoreboard.update { cur ->
            val last = cur.events.lastOrNull() ?: return@update cur
            val newA = if (last.team == "A") (cur.scoreA - last.points).coerceAtLeast(0) else cur.scoreA
            val newB = if (last.team == "B") (cur.scoreB - last.points).coerceAtLeast(0) else cur.scoreB
            cur.copy(
                scoreA = newA,
                scoreB = newB,
                trucoPointsA = (cur.trucoPointsA - if (last.team == "A" && last.category == ScoreCategory.TRUCO) last.points.coerceAtLeast(0) else 0).coerceAtLeast(0),
                trucoPointsB = (cur.trucoPointsB - if (last.team == "B" && last.category == ScoreCategory.TRUCO) last.points.coerceAtLeast(0) else 0).coerceAtLeast(0),
                envidoPointsA = (cur.envidoPointsA - if (last.team == "A" && last.category == ScoreCategory.ENVIDO) last.points.coerceAtLeast(0) else 0).coerceAtLeast(0),
                envidoPointsB = (cur.envidoPointsB - if (last.team == "B" && last.category == ScoreCategory.ENVIDO) last.points.coerceAtLeast(0) else 0).coerceAtLeast(0),
                florPointsA = (cur.florPointsA - if (last.team == "A" && last.category == ScoreCategory.FLOR) last.points.coerceAtLeast(0) else 0).coerceAtLeast(0),
                florPointsB = (cur.florPointsB - if (last.team == "B" && last.category == ScoreCategory.FLOR) last.points.coerceAtLeast(0) else 0).coerceAtLeast(0),
                events = cur.events.dropLast(1),
                savedMatchId = null
            )
        }
    }

    fun resetScoreboard() {
        val cfg = settings.value
        _scoreboard.update { cur ->
            cur.copy(
                scoreA = 0,
                scoreB = 0,
                trucoPointsA = 0,
                trucoPointsB = 0,
                envidoPointsA = 0,
                envidoPointsB = 0,
                florPointsA = 0,
                florPointsB = 0,
                events = emptyList(),
                startedAtMillis = System.currentTimeMillis(),
                savedMatchId = null,
                targetScore = cfg.defaultTargetScore,
                playerCount = cfg.defaultPlayerCount,
                withFlor = cfg.withFlor
            )
        }
    }

    fun saveCurrentScoreboardMatch() {
        val cur = _scoreboard.value
        if (cur.scoreA == 0 && cur.scoreB == 0) {
            showToast("Anota al menos un punto antes de guardar la partida.")
            return
        }
        val winner = cur.winnerTeam ?: if (cur.scoreA >= cur.scoreB) "A" else "B"
        val duration = ((System.currentTimeMillis() - cur.startedAtMillis) / 1000L).toInt().coerceIn(1, 86400)
        val mode = if (cur.playerCount == 2) "2P_SCOREKEEPER" else "4P_SCOREKEEPER"
        viewModelScope.launch {
            val res = if (isGuest || repository == null) {
                guestStore.saveMatchAndStats(
                    mode = mode,
                    teamAName = cur.teamAName,
                    teamBName = cur.teamBName,
                    teamAPlayers = cur.teamAPlayers,
                    teamBPlayers = cur.teamBPlayers,
                    scoreA = cur.scoreA,
                    scoreB = cur.scoreB,
                    targetScore = cur.targetScore,
                    winnerTeam = winner,
                    trucoPointsA = cur.trucoPointsA,
                    trucoPointsB = cur.trucoPointsB,
                    envidoPointsA = cur.envidoPointsA,
                    envidoPointsB = cur.envidoPointsB,
                    florPointsA = cur.florPointsA,
                    florPointsB = cur.florPointsB,
                    handsCount = cur.handsCount.coerceAtLeast(1),
                    durationSeconds = duration
                )
            } else {
                repository.saveMatchAndStats(
                    mode = mode,
                    teamAName = cur.teamAName,
                    teamBName = cur.teamBName,
                    teamAPlayers = cur.teamAPlayers,
                    teamBPlayers = cur.teamBPlayers,
                    scoreA = cur.scoreA,
                    scoreB = cur.scoreB,
                    targetScore = cur.targetScore,
                    winnerTeam = winner,
                    trucoPointsA = cur.trucoPointsA,
                    trucoPointsB = cur.trucoPointsB,
                    envidoPointsA = cur.envidoPointsA,
                    envidoPointsB = cur.envidoPointsB,
                    florPointsA = cur.florPointsA,
                    florPointsB = cur.florPointsB,
                    handsCount = cur.handsCount.coerceAtLeast(1),
                    durationSeconds = duration
                )
            }
            res.onSuccess { id ->
                _scoreboard.update { it.copy(savedMatchId = id) }
                showToast(
                    if (isGuest) "Partida guardada en este dispositivo."
                    else "Partida y estadísticas guardadas en tu historial."
                )
            }.onFailure {
                showToast("No se pudo guardar: ${it.localizedMessage ?: "Error"}")
            }
        }
    }

    fun deleteMatch(matchId: String) {
        viewModelScope.launch {
            val res = if (isGuest || repository == null) {
                guestStore.deleteMatch(matchId)
            } else {
                repository.deleteMatch(matchId)
            }
            res.onSuccess { showToast("Partida eliminada del historial.") }
                .onFailure { showToast("Error al eliminar la partida.") }
        }
    }

    // --- Playable Solo (1v1) & Parejas (2v2) vs Bots Criollos (Venezuelan Truco Engine) ---
    private fun seatTeam(seat: Int, playerCount: Int): String =
        if (playerCount == 4) {
            if (seat == 0 || seat == 2) "A" else "B"
        } else {
            if (seat == 0) "A" else "B"
        }

    private fun seatName(seat: Int, playerCount: Int): String =
        if (playerCount == 4) {
            when (seat) {
                0 -> "Tú"
                1 -> "Rival Der"
                2 -> "Compa Criollo"
                else -> "Rival Izq"
            }
        } else {
            if (seat == 0) "Tú" else "Bot Criollo"
        }

    private fun nextSeat(seat: Int, playerCount: Int): Int = (seat + 1) % playerCount

    fun setBotPlayerCount(count: Int) {
        val target = if (count == 4) 4 else 2
        if (_botGame.value.playerCount == target && _botGame.value.hands.isNotEmpty()) return
        startNewBotMatch(target)
    }

    fun startNewBotMatch(
        playerCount: Int = settings.value.defaultPlayerCount,
        targetScore: Int = settings.value.defaultTargetScore,
        withFlor: Boolean = settings.value.withFlor
    ) {
        botLoopJob?.cancel()
        val count = if (playerCount == 4) 4 else 2
        val (hands, vira) = TrucoEngine.deal(count)
        val modeLabel = if (count == 4) "Parejas (2 vs 2)" else "Solo (1 vs 1)"
        _botGame.value = BotGameState(
            playerCount = count,
            targetScore = targetScore,
            withFlor = withFlor,
            scoreA = 0,
            scoreB = 0,
            handNumber = 1,
            isUserMano = true,
            isUserTurn = true,
            manoSeat = 0,
            turnSeat = 0,
            vira = vira,
            userHand = hands[0],
            botHand = hands[1],
            hands = hands,
            playedBySeat = List(4) { emptyList() },
            currentTrickPlayed = emptyList(),
            log = listOf("Mano #1 ($modeLabel) — Vira: ${vira.displayName} (Perico: ${TrucoEngine.pericoCard(vira).rankLabel}, Perica: ${TrucoEngine.pericaCard(vira).rankLabel})"),
            startedAtMillis = System.currentTimeMillis()
        )
    }

    fun dealNextBotHand() {
        val cur = _botGame.value
        if (cur.winnerTeam != null) {
            startNewBotMatch(cur.playerCount)
            return
        }
        botLoopJob?.cancel()
        val count = cur.playerCount
        val (hands, vira) = TrucoEngine.deal(count)
        val nextManoSeat = nextSeat(cur.manoSeat, count)
        val nextHandNum = cur.handNumber + 1
        _botGame.value = cur.copy(
            handNumber = nextHandNum,
            isUserMano = nextManoSeat == 0,
            isUserTurn = nextManoSeat == 0,
            manoSeat = nextManoSeat,
            turnSeat = nextManoSeat,
            vira = vira,
            userHand = hands[0],
            botHand = hands[1],
            hands = hands,
            playedBySeat = List(4) { emptyList() },
            currentTrickPlayed = emptyList(),
            userPlayedCard = null,
            botPlayedCard = null,
            playedTricks = emptyList(),
            trickWinners = emptyList(),
            trucoLevel = 0,
            trucoOwner = "",
            envidoDone = false,
            florDone = false,
            pendingCall = "",
            pendingFrom = "",
            pendingCallerName = "",
            handFinished = false,
            log = listOf("Mano #$nextHandNum — Mano: ${seatName(nextManoSeat, count)} · Vira: ${vira.displayName}") + cur.log.take(12)
        )
        if (nextManoSeat != 0) {
            scheduleBotTurns()
        }
    }

    fun userPlayCard(card: SpanishCard) {
        val cur = _botGame.value
        if (cur.handFinished || cur.turnSeat != 0 || cur.pendingCall.isNotBlank() || cur.winnerTeam != null) return
        if (card !in cur.userHand) return
        val count = cur.playerCount
        val updatedUserHand = cur.userHand.toMutableList().apply { remove(card) }
        val updatedHands = cur.hands.mapIndexed { idx, h -> if (idx == 0) updatedUserHand else h }
        val updatedPlayedBySeat = cur.playedBySeat.mapIndexed { idx, list ->
            if (idx == 0) list + card else list
        }
        val updatedTrick = cur.currentTrickPlayed + (0 to card)
        val trickComplete = updatedTrick.size >= count
        val upcomingSeat = nextSeat(0, count)

        _botGame.value = cur.copy(
            userHand = updatedUserHand,
            hands = updatedHands,
            playedBySeat = updatedPlayedBySeat,
            currentTrickPlayed = updatedTrick,
            userPlayedCard = card,
            isUserTurn = false,
            turnSeat = upcomingSeat,
            log = listOf("Tú jugaste ${card.displayName}") + cur.log.take(12)
        )

        botLoopJob?.cancel()
        val expectedHand = cur.handNumber
        botLoopJob = viewModelScope.launch {
            delay(500L)
            val now = _botGame.value
            if (now.handNumber != expectedHand || now.playerCount != count || now.handFinished) return@launch
            if (trickComplete) {
                resolveBotTrick()
            } else {
                runBotTurnLoop(expectedHand, count)
            }
        }
    }

    fun userCallChant(callKey: String) {
        val cur = _botGame.value
        if (cur.handFinished || cur.pendingCall.isNotBlank() || cur.winnerTeam != null) return
        val label = when (callKey) {
            "truco" -> "¡Truco!"
            "retruco" -> "¡Retruco!"
            "vale9" -> "¡Vale Nueve!"
            "partido" -> "¡Vale Juego!"
            "envido" -> "¡Envido!"
            "envido_doble" -> "¡Envido y Envido!"
            "falta_envido" -> "¡Falta Envido!"
            "flor" -> "¡Flor!"
            else -> callKey
        }
        val expectedHand = cur.handNumber
        val expectedCount = cur.playerCount
        _botGame.update { it.copy(log = listOf("Tú cantaste $label") + it.log.take(12)) }

        viewModelScope.launch {
            delay(500L)
            val state = _botGame.value
            if (state.handNumber != expectedHand || state.playerCount != expectedCount || state.handFinished) return@launch
            val teamASeats = if (state.playerCount == 4) listOf(0, 2) else listOf(0)
            val teamBSeats = if (state.playerCount == 4) listOf(1, 3) else listOf(1)
            val oppLabel = if (state.playerCount == 4) "Ellos" else "Bot Criollo"

            when (callKey) {
                "flor" -> {
                    val userFlor = TrucoEngine.evaluateFlor(state.userHand, state.vira)
                    if (!userFlor.hasFlor) {
                        showToast("No tienes Flor en esta mano.")
                        return@launch
                    }
                    val bestTeamBFlor = teamBSeats
                        .mapNotNull { seat -> state.hands.getOrNull(seat)?.let { TrucoEngine.evaluateFlor(it, state.vira) } }
                        .filter { it.hasFlor }
                        .maxByOrNull { (if (it.isReservada) 1000 else 0) + it.points }

                    if (bestTeamBFlor != null) {
                        val userWins = userFlor.isReservada || (!bestTeamBFlor.isReservada && userFlor.points >= bestTeamBFlor.points)
                        val pts = 6
                        applyBotPoints(
                            team = if (userWins) "A" else "B",
                            pts = pts,
                            category = ScoreCategory.FLOR,
                            message = if (userWins) "¡Contraflor! Ganaron (+6) — ${userFlor.points} vs ${bestTeamBFlor.points}"
                            else "$oppLabel tenían Flor más alta (+6) — ${bestTeamBFlor.points} vs ${userFlor.points}",
                            florDone = true
                        )
                    } else {
                        val pts = userFlor.stoneValue.coerceAtLeast(3)
                        val labelFlor = if (userFlor.isReservada) "¡Flor Reservada ganada! (+$pts piedras)"
                        else "¡Flor ganada! (+$pts piedras, anula el envido)"
                        applyBotPoints("A", pts, ScoreCategory.FLOR, labelFlor, florDone = true)
                    }
                }
                "envido", "envido_doble", "falta_envido" -> {
                    val bestTeamAEnv = teamASeats
                        .mapNotNull { seat -> state.hands.getOrNull(seat)?.let { seat to TrucoEngine.evaluateEnvido(it, state.vira) } }
                        .maxByOrNull { it.second.points } ?: (0 to TrucoEngine.evaluateEnvido(state.userHand, state.vira))
                    val bestTeamBEnv = teamBSeats
                        .mapNotNull { seat -> state.hands.getOrNull(seat)?.let { seat to TrucoEngine.evaluateEnvido(it, state.vira) } }
                        .maxByOrNull { it.second.points } ?: (1 to TrucoEngine.evaluateEnvido(state.botHand, state.vira))

                    val userFlor = TrucoEngine.evaluateFlor(state.userHand, state.vira)
                    val bestTeamBFlor = teamBSeats
                        .mapNotNull { seat -> state.hands.getOrNull(seat)?.let { TrucoEngine.evaluateFlor(it, state.vira) } }
                        .firstOrNull { it.hasFlor }

                    // Ley del Truco: si el equipo rival tiene Flor (y tú no tienes Flor Reservada), la Flor anula el Envido.
                    if (state.withFlor && !state.florDone && bestTeamBFlor != null && !userFlor.isReservada) {
                        val pts = bestTeamBFlor.stoneValue.coerceAtLeast(3)
                        applyBotPoints(
                            team = "B",
                            pts = pts,
                            category = ScoreCategory.FLOR,
                            message = "$oppLabel cantaron ¡Con Flor! (anula el Envido, +$pts piedras)",
                            florDone = true,
                            envidoDone = true
                        )
                        return@launch
                    }

                    val pts = TrucoEngine.envidoAcceptPoints(callKey, state.scoreA, state.scoreB, state.targetScore)
                    val declinePts = TrucoEngine.envidoDeclinePoints(callKey)
                    val rivalPts = bestTeamBEnv.second.points
                    val ourPts = bestTeamAEnv.second.points
                    val botAccepts = rivalPts >= 25 || (callKey == "envido" && rivalPts >= 20) || (callKey == "envido_doble" && rivalPts >= 26)
                    if (!botAccepts) {
                        applyBotPoints("A", declinePts, ScoreCategory.ENVIDO, "$oppLabel dijeron: No quiero el envido (+$declinePts)", envidoDone = true)
                    } else {
                        val manoTeam = seatTeam(state.manoSeat, state.playerCount)
                        val teamAWins = ourPts > rivalPts || (ourPts == rivalPts && manoTeam == "A")
                        applyBotPoints(
                            team = if (teamAWins) "A" else "B",
                            pts = pts,
                            category = ScoreCategory.ENVIDO,
                            message = if (teamAWins) "Ganaron el envido (+$pts): $ourPts vs $rivalPts"
                            else "$oppLabel ganaron el envido (+$pts): $rivalPts vs $ourPts",
                            envidoDone = true
                        )
                    }
                }
                "truco", "retruco", "vale9", "partido" -> {
                    val newLvl = when (callKey) { "truco" -> 1; "retruco" -> 2; "vale9" -> 3; else -> 4 }
                    val bestRivalPower = teamBSeats
                        .flatMap { seat -> state.hands.getOrNull(seat).orEmpty() }
                        .maxOfOrNull { TrucoEngine.trucoPower(it, state.vira) } ?: 0
                    val accepts = bestRivalPower >= when (newLvl) { 1 -> 55; 2 -> 70; 3 -> 80; else -> 90 }
                    if (accepts) {
                        _botGame.update {
                            it.copy(
                                trucoLevel = newLvl,
                                trucoOwner = "A",
                                log = listOf("$oppLabel dijeron: ¡Quiero! (${TrucoEngine.trucoCallLabel(newLvl)})") + it.log.take(12)
                            )
                        }
                    } else {
                        val pts = TrucoEngine.trucoDeclinePoints(newLvl)
                        applyBotPoints("A", pts, ScoreCategory.TRUCO, "$oppLabel no quisieron. +$pts para tu equipo.", finishHand = true)
                    }
                }
            }
        }
    }

    fun userFoldBotHand() {
        val cur = _botGame.value
        if (cur.handFinished || cur.winnerTeam != null) return
        botLoopJob?.cancel()
        val pts = TrucoEngine.trucoPoints(cur.trucoLevel, cur.targetScore)
        val oppLabel = if (cur.playerCount == 4) "Ellos" else "Bot Criollo"
        applyBotPoints("B", pts, ScoreCategory.TRUCO, "Te fuiste al mazo (+$pts para $oppLabel).", finishHand = true)
    }

    fun userRespondBotCall(accept: Boolean) {
        val cur = _botGame.value
        val call = cur.pendingCall
        if (call.isBlank()) return
        val caller = cur.pendingCallerName.ifBlank { if (cur.playerCount == 4) "Ellos" else "Bot" }
        when (call) {
            "truco", "retruco", "vale9", "partido" -> {
                val lvl = when (call) { "truco" -> 1; "retruco" -> 2; "vale9" -> 3; else -> 4 }
                if (accept) {
                    _botGame.update {
                        it.copy(
                            trucoLevel = lvl,
                            trucoOwner = "B",
                            pendingCall = "",
                            pendingFrom = "",
                            pendingCallerName = "",
                            isUserTurn = it.turnSeat == 0,
                            log = listOf("Dijiste ¡Quiero! (${TrucoEngine.trucoCallLabel(lvl)})") + it.log.take(12)
                        )
                    }
                    if (_botGame.value.turnSeat != 0 && !_botGame.value.handFinished) {
                        scheduleBotTurns()
                    }
                } else {
                    botLoopJob?.cancel()
                    val pts = TrucoEngine.trucoDeclinePoints(lvl)
                    applyBotPoints("B", pts, ScoreCategory.TRUCO, "No quisiste ante $caller. +$pts para rivales.", finishHand = true)
                }
            }
        }
    }

    private fun scheduleBotTurns() {
        botLoopJob?.cancel()
        val cur = _botGame.value
        val expectedHand = cur.handNumber
        val expectedCount = cur.playerCount
        botLoopJob = viewModelScope.launch {
            runBotTurnLoop(expectedHand, expectedCount)
        }
    }

    private suspend fun runBotTurnLoop(expectedHand: Int, expectedCount: Int) {
        while (true) {
            delay(540L)
            val cur = _botGame.value
            if (cur.handNumber != expectedHand || cur.playerCount != expectedCount) return
            if (cur.handFinished || cur.winnerTeam != null || cur.pendingCall.isNotBlank()) return
            if (cur.currentTrickPlayed.size >= cur.playerCount) {
                resolveBotTrick()
                return
            }
            val seat = cur.turnSeat
            if (seat == 0) return // Wait for user
            val hand = cur.hands.getOrNull(seat).orEmpty()
            if (hand.isEmpty()) return

            val myTeam = seatTeam(seat, cur.playerCount)
            val myName = seatName(seat, cur.playerCount)

            // Rival bots may chant Truco on their first strong lead
            val bestCard = hand.maxBy { TrucoEngine.trucoPower(it, cur.vira) }
            if (
                myTeam == "B" &&
                cur.trucoLevel == 0 &&
                cur.currentTrickPlayed.isEmpty() &&
                TrucoEngine.trucoPower(bestCard, cur.vira) >= 85
            ) {
                _botGame.update {
                    it.copy(
                        pendingCall = "truco",
                        pendingFrom = "B",
                        pendingCallerName = myName,
                        log = listOf("$myName canta: ¡TRUCO!") + it.log.take(12)
                    )
                }
                return
            }

            // Smart card selection with teammate awareness in 4P
            val chosen = if (cur.currentTrickPlayed.isEmpty()) {
                bestCard
            } else {
                val winningEntry = cur.currentTrickPlayed.maxBy { TrucoEngine.trucoPower(it.second, cur.vira) }
                val winningPower = TrucoEngine.trucoPower(winningEntry.second, cur.vira)
                val winningTeam = seatTeam(winningEntry.first, cur.playerCount)
                if (winningTeam == myTeam) {
                    // Teammate is currently leading the trick: save high cards!
                    hand.minBy { TrucoEngine.trucoPower(it, cur.vira) }
                } else {
                    hand.filter { TrucoEngine.trucoPower(it, cur.vira) > winningPower }
                        .minByOrNull { TrucoEngine.trucoPower(it, cur.vira) }
                        ?: hand.minBy { TrucoEngine.trucoPower(it, cur.vira) }
                }
            }

            val updatedSeatHand = hand.toMutableList().apply { remove(chosen) }
            val updatedHands = cur.hands.mapIndexed { idx, h -> if (idx == seat) updatedSeatHand else h }
            val updatedPlayedBySeat = cur.playedBySeat.mapIndexed { idx, list ->
                if (idx == seat) list + chosen else list
            }
            val updatedTrick = cur.currentTrickPlayed + (seat to chosen)
            val trickComplete = updatedTrick.size >= cur.playerCount
            val upcomingSeat = nextSeat(seat, cur.playerCount)

            _botGame.update {
                it.copy(
                    hands = updatedHands,
                    botHand = if (seat == 1) updatedSeatHand else it.botHand,
                    playedBySeat = updatedPlayedBySeat,
                    currentTrickPlayed = updatedTrick,
                    botPlayedCard = if (seat == 1) chosen else it.botPlayedCard,
                    turnSeat = upcomingSeat,
                    isUserTurn = !trickComplete && upcomingSeat == 0,
                    log = listOf("$myName jugó ${chosen.displayName}") + it.log.take(12)
                )
            }

            if (trickComplete) {
                delay(620L)
                val after = _botGame.value
                if (after.handNumber != expectedHand || after.playerCount != expectedCount || after.handFinished) return
                resolveBotTrick()
                return
            }
        }
    }

    private fun resolveBotTrick() {
        val cur = _botGame.value
        val count = cur.playerCount
        if (cur.currentTrickPlayed.size < count) return

        val teamMap = cur.currentTrickPlayed.associate { (seat, _) ->
            seat.toString() to seatTeam(seat, count)
        }
        val trickEntries = cur.currentTrickPlayed.map { (seat, card) -> seat.toString() to card }
        val trickWinner = TrucoEngine.resolveTrickWinner(trickEntries, teamMap, cur.vira)

        val winningSeat = if (trickWinner == "P") {
            cur.manoSeat
        } else {
            cur.currentTrickPlayed
                .filter { seatTeam(it.first, count) == trickWinner }
                .maxByOrNull { TrucoEngine.trucoPower(it.second, cur.vira) }
                ?.first ?: cur.manoSeat
        }

        val uCard = cur.currentTrickPlayed.firstOrNull { it.first == 0 }?.second
        val bCard = cur.currentTrickPlayed.firstOrNull { it.first == 1 }?.second
        val newWinners = cur.trickWinners + trickWinner
        val updatedTricks = cur.playedTricks + (uCard to bCard)
        val manoTeam = seatTeam(cur.manoSeat, count)
        val handWinner = TrucoEngine.resolveHandWinner(newWinners, manoTeam)

        if (handWinner != null) {
            val stake = TrucoEngine.trucoPoints(cur.trucoLevel, cur.targetScore)
            val label = if (handWinner == "A") {
                if (count == 4) "¡Tu pareja ganó la mano! (+$stake piedras)" else "¡Ganaste la mano! (+$stake piedras)"
            } else {
                if (count == 4) "Los rivales ganaron la mano (+$stake piedras)" else "Bot ganó la mano (+$stake piedras)"
            }
            _botGame.update {
                it.copy(
                    playedTricks = updatedTricks,
                    trickWinners = newWinners,
                    currentTrickPlayed = emptyList(),
                    userPlayedCard = null,
                    botPlayedCard = null
                )
            }
            applyBotPoints(handWinner, stake, ScoreCategory.TRUCO, label, finishHand = true)
        } else {
            val msg = when (trickWinner) {
                "A" -> if (count == 4) "Baza para Nosotros (${seatName(winningSeat, count)})." else "Ganaste la baza."
                "B" -> if (count == 4) "Baza para Ellos (${seatName(winningSeat, count)})." else "Bot ganó la baza."
                else -> "Baza parda (empate)."
            }
            _botGame.update {
                it.copy(
                    playedTricks = updatedTricks,
                    trickWinners = newWinners,
                    currentTrickPlayed = emptyList(),
                    userPlayedCard = null,
                    botPlayedCard = null,
                    turnSeat = winningSeat,
                    isUserTurn = winningSeat == 0,
                    log = listOf(msg) + it.log.take(12)
                )
            }
            if (winningSeat != 0) {
                scheduleBotTurns()
            }
        }
    }

    private fun applyBotPoints(
        team: String,
        pts: Int,
        category: ScoreCategory,
        message: String,
        finishHand: Boolean = false,
        envidoDone: Boolean = false,
        florDone: Boolean = false
    ) {
        _botGame.update { cur ->
            val newA = cur.scoreA + if (team == "A") pts else 0
            val newB = cur.scoreB + if (team == "B") pts else 0
            val winner = when {
                newA >= cur.targetScore -> "A"
                newB >= cur.targetScore -> "B"
                else -> null
            }
            cur.copy(
                scoreA = newA,
                scoreB = newB,
                trucoPointsA = cur.trucoPointsA + if (team == "A" && category == ScoreCategory.TRUCO) pts else 0,
                trucoPointsB = cur.trucoPointsB + if (team == "B" && category == ScoreCategory.TRUCO) pts else 0,
                envidoPointsA = cur.envidoPointsA + if (team == "A" && category == ScoreCategory.ENVIDO) pts else 0,
                envidoPointsB = cur.envidoPointsB + if (team == "B" && category == ScoreCategory.ENVIDO) pts else 0,
                florPointsA = cur.florPointsA + if (team == "A" && category == ScoreCategory.FLOR) pts else 0,
                florPointsB = cur.florPointsB + if (team == "B" && category == ScoreCategory.FLOR) pts else 0,
                pendingCall = "",
                pendingFrom = "",
                pendingCallerName = "",
                envidoDone = cur.envidoDone || envidoDone || florDone,
                florDone = cur.florDone || florDone,
                handFinished = finishHand || winner != null,
                winnerTeam = winner,
                log = listOf(message) + cur.log.take(12)
            )
        }
    }

    fun saveBotMatch() {
        val cur = _botGame.value
        val winner = cur.winnerTeam ?: return
        if (cur.savedToCloud) return
        val duration = ((System.currentTimeMillis() - cur.startedAtMillis) / 1000L).toInt().coerceIn(1, 86400)
        val isPairs = cur.playerCount == 4
        val teamAName = if (isPairs) "Nosotros" else "Tú"
        val teamBName = if (isPairs) "Ellos" else "Bot Criollo"
        val teamAPlayers = if (isPairs) listOf(currentUserName.ifBlank { if (isGuest) "Invitado" else "Tú" }, "Compa Criollo")
        else listOf(currentUserName.ifBlank { if (isGuest) "Invitado" else "Tú" })
        val teamBPlayers = if (isPairs) listOf("Rival Der", "Rival Izq") else listOf("Bot Criollo")

        viewModelScope.launch {
            // Keep mode = "2P_BOT" so deployed Firestore rules remain valid
            val res = if (isGuest || repository == null) {
                guestStore.saveMatchAndStats(
                    mode = "2P_BOT",
                    teamAName = teamAName,
                    teamBName = teamBName,
                    teamAPlayers = teamAPlayers,
                    teamBPlayers = teamBPlayers,
                    scoreA = cur.scoreA,
                    scoreB = cur.scoreB,
                    targetScore = cur.targetScore,
                    winnerTeam = winner,
                    trucoPointsA = cur.trucoPointsA,
                    trucoPointsB = cur.trucoPointsB,
                    envidoPointsA = cur.envidoPointsA,
                    envidoPointsB = cur.envidoPointsB,
                    florPointsA = cur.florPointsA,
                    florPointsB = cur.florPointsB,
                    handsCount = cur.handNumber,
                    durationSeconds = duration
                )
            } else {
                repository.saveMatchAndStats(
                    mode = "2P_BOT",
                    teamAName = teamAName,
                    teamBName = teamBName,
                    teamAPlayers = teamAPlayers,
                    teamBPlayers = teamBPlayers,
                    scoreA = cur.scoreA,
                    scoreB = cur.scoreB,
                    targetScore = cur.targetScore,
                    winnerTeam = winner,
                    trucoPointsA = cur.trucoPointsA,
                    trucoPointsB = cur.trucoPointsB,
                    envidoPointsA = cur.envidoPointsA,
                    envidoPointsB = cur.envidoPointsB,
                    florPointsA = cur.florPointsA,
                    florPointsB = cur.florPointsB,
                    handsCount = cur.handNumber,
                    durationSeconds = duration
                )
            }
            res.onSuccess {
                _botGame.update { it.copy(savedToCloud = true) }
                showToast(
                    if (isGuest) "Partida guardada localmente."
                    else "Partida guardada en tu historial."
                )
            }.onFailure {
                showToast("No se pudo guardar la partida.")
            }
        }
    }

    // --- Online Multiplayer ---
    fun createOnlineRoom(maxPlayers: Int, targetScore: Int, withFlor: Boolean, onCreated: (String) -> Unit) {
        val repo = repository ?: run {
            showToast("Inicia sesión con Google para crear salas en línea.")
            return
        }
        viewModelScope.launch {
            repo.createRoom(maxPlayers, targetScore, withFlor)
                .onSuccess { roomId ->
                    openRoom(roomId)
                    onCreated(roomId)
                }
                .onFailure {
                    showToast("No se pudo crear la sala: ${it.localizedMessage ?: "Error"}")
                }
        }
    }

    fun joinOnlineRoom(room: MultiplayerRoom, onJoined: (String) -> Unit) {
        val repo = repository ?: run {
            showToast("Inicia sesión con Google para unirte a salas en línea.")
            return
        }
        viewModelScope.launch {
            repo.joinRoom(room)
                .onSuccess {
                    openRoom(room.id)
                    onJoined(room.id)
                }
                .onFailure {
                    showToast(it.localizedMessage ?: "No se pudo unir a la sala.")
                }
        }
    }

    fun openRoom(roomId: String) {
        val repo = repository ?: return
        if (_activeRoomId.value == roomId && roomJob?.isActive == true) return
        closeRoom()
        _activeRoomId.value = roomId

        roomJob = viewModelScope.launch {
            repo.observeRoom(roomId, currentUserId)
                .catch { error ->
                    val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs == null && error is CancellationException) throw error
                    Log.w(TAG, "Room stream error", fs ?: error)
                }
                .collect { room ->
                    _activeRoom.value = room
                    if (room != null && room.status == "playing" && settings.value.notificationsEnabled) {
                        val isMyTurn = room.turnUid == currentUserId
                        val notifKey = "${room.id}_${room.handNumber}_${room.trickNumber}_${room.tableCards.size}_${room.pendingCall}_${room.turnUid}"
                        if (isMyTurn && notifKey != lastNotifiedKey) {
                            lastNotifiedKey = notifKey
                            val body = if (room.pendingCall.isNotBlank()) {
                                "Canto pendiente: ${room.pendingCall.uppercase()}. ¡Responde en la mesa!"
                            } else {
                                "Es tu turno de jugar en la mesa ${room.roomCode}."
                            }
                            TurnNotifier.notifyTurn(
                                context = appContext,
                                roomCode = room.roomCode,
                                title = "Tu turno — Truco Criollo",
                                message = body
                            )
                        }
                    }
                }
        }

        handJob = viewModelScope.launch {
            repo.observeMyHand(roomId, currentUserId)
                .catch { error ->
                    val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs == null && error is CancellationException) throw error
                }
                .collect { hand -> _myOnlineHand.value = hand }
        }

        messagesJob = viewModelScope.launch {
            repo.observeRoomMessages(roomId, currentUserId)
                .catch { error ->
                    val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs == null && error is CancellationException) throw error
                }
                .collect { msgs -> _roomMessages.value = msgs }
        }
    }

    fun closeRoom() {
        roomJob?.cancel()
        handJob?.cancel()
        messagesJob?.cancel()
        roomJob = null
        handJob = null
        messagesJob = null
        _activeRoomId.value = null
        _activeRoom.value = null
        _myOnlineHand.value = null
        _roomMessages.value = emptyList()
    }

    fun dealOnlineHand() {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repo.dealNewOnlineHand(room)
                .onFailure { showToast(it.localizedMessage ?: "No se pudo repartir.") }
        }
    }

    fun playOnlineCard(cardCode: String) {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        val hand = _myOnlineHand.value ?: return
        viewModelScope.launch {
            repo.playOnlineCard(room, hand, cardCode)
                .onFailure { showToast(it.localizedMessage ?: "Error al jugar carta.") }
        }
    }

    fun sendOnlineChant(callKey: String, label: String) {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repo.sendRoomChant(room, callKey, label)
                .onFailure { showToast(it.localizedMessage ?: "Error al cantar.") }
        }
    }

    fun respondOnlineChant(accept: Boolean) {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repo.respondRoomChant(room, accept)
                .onFailure { showToast(it.localizedMessage ?: "Error al responder.") }
        }
    }

    fun foldOnlineHand() {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repo.foldHand(room)
                .onFailure { showToast(it.localizedMessage ?: "Error al irse al mazo.") }
        }
    }

    fun sendChat(text: String, kind: String = "text") {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repo.sendChatMessage(room, text, kind)
                .onFailure { showToast("No se pudo enviar el mensaje.") }
        }
    }

    override fun onCleared() {
        closeRoom()
        super.onCleared()
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<UiState<T>>.emitError(
        stream: String,
        error: Throwable
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $stream", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Error al cargar $stream"))
    }

    private companion object {
        const val TAG = "TrucoVM"
    }
}
