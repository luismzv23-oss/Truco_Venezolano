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
    val vira: SpanishCard = SpanishCard.fullDeck().first(),
    val userHand: List<SpanishCard> = emptyList(),
    val botHand: List<SpanishCard> = emptyList(),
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
    }
    fun setDefaultPlayerCount(count: Int) = viewModelScope.launch {
        settingsStore.setDefaultPlayerCount(count)
        _scoreboard.update { if (it.events.isEmpty()) it.copy(playerCount = count) else it }
    }
    fun setWithFlor(enabled: Boolean) = viewModelScope.launch {
        settingsStore.setWithFlor(enabled)
        _scoreboard.update { it.copy(withFlor = enabled) }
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

    // --- Playable Solo vs Bot Criollo (Venezuelan Truco Engine) ---
    fun startNewBotMatch() {
        val cfg = settings.value
        val (hands, vira) = TrucoEngine.deal(2)
        _botGame.value = BotGameState(
            targetScore = cfg.defaultTargetScore,
            withFlor = cfg.withFlor,
            scoreA = 0,
            scoreB = 0,
            handNumber = 1,
            isUserMano = true,
            isUserTurn = true,
            vira = vira,
            userHand = hands[0],
            botHand = hands[1],
            log = listOf("Mano #1 — Vira: ${vira.displayName} (Perico: ${TrucoEngine.pericoCard(vira).rankLabel}, Perica: ${TrucoEngine.pericaCard(vira).rankLabel})"),
            startedAtMillis = System.currentTimeMillis()
        )
    }

    fun dealNextBotHand() {
        val cur = _botGame.value
        if (cur.winnerTeam != null) {
            startNewBotMatch()
            return
        }
        val (hands, vira) = TrucoEngine.deal(2)
        val nextMano = !cur.isUserMano
        val newState = cur.copy(
            handNumber = cur.handNumber + 1,
            isUserMano = nextMano,
            isUserTurn = nextMano,
            vira = vira,
            userHand = hands[0],
            botHand = hands[1],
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
            handFinished = false,
            log = listOf("Mano #${cur.handNumber + 1} — Vira: ${vira.displayName}") + cur.log.take(12)
        )
        _botGame.value = newState
        if (!nextMano) {
            viewModelScope.launch {
                delay(700L)
                botTakeTurn()
            }
        }
    }

    fun userPlayCard(card: SpanishCard) {
        val cur = _botGame.value
        if (cur.handFinished || !cur.isUserTurn || cur.pendingCall.isNotBlank() || cur.winnerTeam != null) return
        val updatedHand = cur.userHand.toMutableList().apply { remove(card) }
        val newState = cur.copy(
            userHand = updatedHand,
            userPlayedCard = card,
            isUserTurn = false,
            log = listOf("Tú jugaste ${card.displayName}") + cur.log.take(12)
        )
        _botGame.value = newState
        viewModelScope.launch {
            delay(500L)
            if (_botGame.value.botPlayedCard != null) {
                resolveBotTrick()
            } else {
                botTakeTurn()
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
        _botGame.update { it.copy(log = listOf("Tú cantaste $label") + it.log.take(12)) }

        viewModelScope.launch {
            delay(550L)
            val state = _botGame.value
            when (callKey) {
                "flor" -> {
                    val userFlor = TrucoEngine.evaluateFlor(state.userHand, state.vira)
                    val botFlor = TrucoEngine.evaluateFlor(state.botHand, state.vira)
                    if (!userFlor.hasFlor) {
                        showToast("No tienes Flor en esta mano.")
                        return@launch
                    }
                    if (botFlor.hasFlor) {
                        val userWins = userFlor.isReservada || (!botFlor.isReservada && userFlor.points >= botFlor.points)
                        val pts = 6
                        applyBotPoints(
                            team = if (userWins) "A" else "B",
                            pts = pts,
                            category = ScoreCategory.FLOR,
                            message = if (userWins) "¡Contraflor! Ganaste (+6) — ${userFlor.points} vs ${botFlor.points}"
                            else "Bot tenía Flor más alta (+6) — ${botFlor.points} vs ${userFlor.points}",
                            florDone = true
                        )
                    } else {
                        val pts = userFlor.stoneValue.coerceAtLeast(3)
                        val labelFlor = if (userFlor.isReservada) "¡Flor Reservada ganada! (+$pts piedras)" else "¡Flor ganada! (+$pts piedras, anula el envido)"
                        applyBotPoints("A", pts, ScoreCategory.FLOR, labelFlor, florDone = true)
                    }
                }
                "envido", "envido_doble", "falta_envido" -> {
                    val userEnv = TrucoEngine.evaluateEnvido(state.userHand, state.vira)
                    val botEnv = TrucoEngine.evaluateEnvido(state.botHand, state.vira)
                    val userFlor = TrucoEngine.evaluateFlor(state.userHand, state.vira)
                    val botFlor = TrucoEngine.evaluateFlor(state.botHand, state.vira)

                    // Ley del Truco: si el bot tiene Flor (y el usuario no tiene Flor Reservada), la Flor anula el Envido.
                    if (state.withFlor && !state.florDone && botFlor.hasFlor && !userFlor.isReservada) {
                        val pts = botFlor.stoneValue.coerceAtLeast(3)
                        applyBotPoints(
                            team = "B",
                            pts = pts,
                            category = ScoreCategory.FLOR,
                            message = "Bot cantó ¡Con Flor! (anula el Envido, +$pts piedras)",
                            florDone = true,
                            envidoDone = true
                        )
                        return@launch
                    }

                    val pts = TrucoEngine.envidoAcceptPoints(callKey, state.scoreA, state.scoreB, state.targetScore)
                    val declinePts = TrucoEngine.envidoDeclinePoints(callKey)
                    val botAccepts = botEnv.points >= 25 || (callKey == "envido" && botEnv.points >= 20) || (callKey == "envido_doble" && botEnv.points >= 26)
                    if (!botAccepts) {
                        applyBotPoints("A", declinePts, ScoreCategory.ENVIDO, "Bot dijo: No quiero el envido (+$declinePts)", envidoDone = true)
                    } else {
                        val userWins = userEnv.points > botEnv.points || (userEnv.points == botEnv.points && state.isUserMano)
                        applyBotPoints(
                            team = if (userWins) "A" else "B",
                            pts = pts,
                            category = ScoreCategory.ENVIDO,
                            message = if (userWins) "Ganaste el envido (+$pts): ${userEnv.points} vs ${botEnv.points}"
                            else "Bot ganó el envido (+$pts): ${botEnv.points} vs ${userEnv.points}",
                            envidoDone = true
                        )
                    }
                }
                "truco", "retruco", "vale9", "partido" -> {
                    val newLvl = when (callKey) { "truco" -> 1; "retruco" -> 2; "vale9" -> 3; else -> 4 }
                    val botPower = state.botHand.maxOfOrNull { TrucoEngine.trucoPower(it, state.vira) } ?: 0
                    val accepts = botPower >= when (newLvl) { 1 -> 55; 2 -> 70; 3 -> 80; else -> 90 }
                    if (accepts) {
                        _botGame.update {
                            it.copy(
                                trucoLevel = newLvl,
                                trucoOwner = "A",
                                log = listOf("Bot dijo: ¡Quiero! (${TrucoEngine.trucoCallLabel(newLvl)})") + it.log.take(12)
                            )
                        }
                    } else {
                        val pts = TrucoEngine.trucoDeclinePoints(newLvl)
                        applyBotPoints("A", pts, ScoreCategory.TRUCO, "Bot no quiso. +$pts para ti.", finishHand = true)
                    }
                }
            }
        }
    }

    fun userFoldBotHand() {
        val cur = _botGame.value
        if (cur.handFinished || cur.winnerTeam != null) return
        val pts = TrucoEngine.trucoPoints(cur.trucoLevel, cur.targetScore)
        applyBotPoints("B", pts, ScoreCategory.TRUCO, "Te fuiste al mazo (+$pts para Bot Criollo).", finishHand = true)
    }

    fun userRespondBotCall(accept: Boolean) {
        val cur = _botGame.value
        val call = cur.pendingCall
        if (call.isBlank()) return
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
                            isUserTurn = it.userPlayedCard == null,
                            log = listOf("Dijiste ¡Quiero! (${TrucoEngine.trucoCallLabel(lvl)})") + it.log.take(12)
                        )
                    }
                } else {
                    val pts = TrucoEngine.trucoDeclinePoints(lvl)
                    applyBotPoints("B", pts, ScoreCategory.TRUCO, "No quisiste. +$pts para Bot.", finishHand = true)
                }
            }
        }
    }

    private fun botTakeTurn() {
        val cur = _botGame.value
        if (cur.handFinished || cur.botHand.isEmpty() || cur.winnerTeam != null) return

        // Bot sometimes calls Truco if holding strong card
        val bestCard = cur.botHand.maxByOrNull { TrucoEngine.trucoPower(it, cur.vira) } ?: cur.botHand.first()
        if (cur.trucoLevel == 0 && TrucoEngine.trucoPower(bestCard, cur.vira) >= 85 && cur.pendingCall.isBlank() && cur.userPlayedCard == null) {
            _botGame.update {
                it.copy(
                    pendingCall = "truco",
                    pendingFrom = "B",
                    log = listOf("Bot Criollo canta: ¡TRUCO!") + it.log.take(12)
                )
            }
            return
        }

        // Simple smart card choice: beat user's card with lowest winning card, else play lowest
        val chosen = if (cur.userPlayedCard != null) {
            val targetPower = TrucoEngine.trucoPower(cur.userPlayedCard, cur.vira)
            cur.botHand
                .filter { TrucoEngine.trucoPower(it, cur.vira) > targetPower }
                .minByOrNull { TrucoEngine.trucoPower(it, cur.vira) }
                ?: cur.botHand.minBy { TrucoEngine.trucoPower(it, cur.vira) }
        } else {
            cur.botHand.maxBy { TrucoEngine.trucoPower(it, cur.vira) }
        }

        val updatedBotHand = cur.botHand.toMutableList().apply { remove(chosen) }
        _botGame.update {
            it.copy(
                botHand = updatedBotHand,
                botPlayedCard = chosen,
                isUserTurn = it.userPlayedCard == null,
                log = listOf("Bot jugó ${chosen.displayName}") + it.log.take(12)
            )
        }
        if (_botGame.value.userPlayedCard != null) {
            viewModelScope.launch {
                delay(650L)
                resolveBotTrick()
            }
        }
    }

    private fun resolveBotTrick() {
        val cur = _botGame.value
        val uCard = cur.userPlayedCard ?: return
        val bCard = cur.botPlayedCard ?: return
        val trickWinner = TrucoEngine.resolveTrickWinner(
            listOf("A" to uCard, "B" to bCard),
            mapOf("A" to "A", "B" to "B"),
            cur.vira
        )
        val newWinners = cur.trickWinners + trickWinner
        val updatedTricks = cur.playedTricks + (uCard to bCard)
        val manoTeam = if (cur.isUserMano) "A" else "B"
        val handWinner = TrucoEngine.resolveHandWinner(newWinners, manoTeam)

        if (handWinner != null) {
            val stake = TrucoEngine.trucoPoints(cur.trucoLevel, cur.targetScore)
            val label = if (handWinner == "A") "¡Ganaste la mano! (+$stake piedras)" else "Bot ganó la mano (+$stake piedras)"
            _botGame.update {
                it.copy(
                    playedTricks = updatedTricks,
                    trickWinners = newWinners,
                    userPlayedCard = null,
                    botPlayedCard = null
                )
            }
            applyBotPoints(handWinner, stake, ScoreCategory.TRUCO, label, finishHand = true)
        } else {
            val userLeadsNext = when (trickWinner) {
                "A" -> true
                "B" -> false
                else -> cur.isUserMano
            }
            val msg = when (trickWinner) {
                "A" -> "Ganaste la baza."
                "B" -> "Bot ganó la baza."
                else -> "Baza parda (empate)."
            }
            _botGame.update {
                it.copy(
                    playedTricks = updatedTricks,
                    trickWinners = newWinners,
                    userPlayedCard = null,
                    botPlayedCard = null,
                    isUserTurn = userLeadsNext,
                    log = listOf(msg) + it.log.take(12)
                )
            }
            if (!userLeadsNext) {
                viewModelScope.launch {
                    delay(650L)
                    botTakeTurn()
                }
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
        viewModelScope.launch {
            val res = if (isGuest || repository == null) {
                guestStore.saveMatchAndStats(
                    mode = "2P_BOT",
                    teamAName = "Tú",
                    teamBName = "Bot Criollo",
                    teamAPlayers = listOf(currentUserName.ifBlank { "Invitado" }),
                    teamBPlayers = listOf("Bot Criollo"),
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
                    teamAName = "Tú",
                    teamBName = "Bot Criollo",
                    teamAPlayers = listOf(currentUserName.ifBlank { "Tú" }),
                    teamBPlayers = listOf("Bot Criollo"),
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
                    else "Partida contra Bot guardada en tu historial."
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
