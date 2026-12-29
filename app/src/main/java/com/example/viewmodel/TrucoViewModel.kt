package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.TrucoSoundEffect
import com.example.audio.TrucoSoundEngine
import com.example.data.AppSettings
import com.example.data.BotMemoryStore
import com.example.data.BotProfileMemory
import com.example.data.ChatMessage
import com.example.data.GuestLocalStore
import com.example.data.MatchRecord
import com.example.data.MultiplayerRoom
import com.example.data.PlayerHand
import com.example.data.PlayerStat
import com.example.data.SettingsStore
import com.example.data.TeamSignal
import com.example.data.TrucoRepository
import com.example.data.UiState
import com.example.data.UserProfile
import kotlinx.coroutines.flow.flowOf
import com.example.domain.BotBrain
import com.example.domain.BotChantDecision
import com.example.domain.BotPhraseEvent
import com.example.domain.PieceType
import com.example.domain.SpanishCard
import com.example.domain.TrucoEngine
import com.example.domain.TrucoRulesCatalog
import com.example.monetization.AdRewardOutcome
import com.example.monetization.BillingGateway
import com.example.monetization.CosmeticCatalog
import com.example.monetization.CosmeticItem
import com.example.monetization.EconomyState
import com.example.monetization.EconomyStore
import com.example.monetization.LocalCatalogBillingGateway
import com.example.monetization.LocalPreviewRewardedAdGateway
import com.example.monetization.ProductKind
import com.example.monetization.PurchaseOutcome
import com.example.monetization.RewardedAdGateway
import com.example.monetization.RewardedAdPlacement
import com.example.monetization.StoreProduct
import com.example.monetization.TournamentTier
import com.example.monetization.WheelSlice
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

data class SeatBubble(
    val id: Long = System.nanoTime(),
    val text: String,
    val isSignal: Boolean = false
)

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
    val pendingCallerSeat: Int = -1,
    val pendingCallIsBluff: Boolean = false,
    val seatBubbles: Map<Int, SeatBubble> = emptyMap(),
    val lastUserSignalCode: String? = null,
    val lastCompaSignal: TrucoRulesCatalog.QuickSena? = null,
    val userCalledTrucoThisHand: Boolean = false,
    val userBestPowerAtTrucoCall: Int = 0,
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

    private val soundEngine = TrucoSoundEngine(appContext)
    private val botMemoryStore = BotMemoryStore(appContext)
    private val economyStore = EconomyStore(appContext)
    private val billingGateway: BillingGateway = LocalCatalogBillingGateway()
    private val rewardedAdGateway: RewardedAdGateway = LocalPreviewRewardedAdGateway()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val botMemory: StateFlow<BotProfileMemory> = botMemoryStore.memoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), BotProfileMemory())

    val economy: StateFlow<EconomyState> = economyStore.stateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), EconomyState())

    val billingCatalog: List<StoreProduct> = billingGateway.catalog
    val isBillingSandbox: Boolean = billingGateway.isSandboxCatalog

    private val _isAdPreviewLoading = MutableStateFlow(false)
    val isAdPreviewLoading: StateFlow<Boolean> = _isAdPreviewLoading.asStateFlow()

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

    private val _teamSignals = MutableStateFlow<List<TeamSignal>>(emptyList())
    val teamSignals: StateFlow<List<TeamSignal>> = _teamSignals.asStateFlow()

    private var roomJob: Job? = null
    private var handJob: Job? = null
    private var messagesJob: Job? = null
    private var signalsJob: Job? = null
    private var botLoopJob: Job? = null
    private var botGeneration: Long = 0L
    private var lastNotifiedKey: String = ""
    private var lastResolveKey: String = ""
    private var lastTimeoutKey: String = ""
    private var lastOnlineSignalId: String = ""
    private var prevObservedRoom: MultiplayerRoom? = null

    init {
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { cfg ->
                soundEngine.enabled = cfg.soundEnabled
                soundEngine.ambienceEnabled = cfg.ambienceEnabled
            }
        }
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
            soundEngine.enabled = cfg.soundEnabled
            soundEngine.ambienceEnabled = cfg.ambienceEnabled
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
    fun setSoundEnabled(enabled: Boolean) {
        soundEngine.enabled = enabled
        viewModelScope.launch {
            settingsStore.setSoundEnabled(enabled)
            if (enabled) soundEngine.play(TrucoSoundEffect.REACTION_POP)
        }
    }
    fun setAmbienceEnabled(enabled: Boolean) {
        soundEngine.ambienceEnabled = enabled
        viewModelScope.launch {
            settingsStore.setAmbienceEnabled(enabled)
        }
    }
    fun updateAmbiencePlaying(shouldPlay: Boolean) {
        soundEngine.updateAmbienceState(shouldPlay)
    }

    fun testSound() {
        val hasVolume = soundEngine.playTestSequence()
        if (!hasVolume) {
            showToast("El volumen multimedia está en 0. Súbelo para escuchar los efectos.")
        } else {
            showToast("Reproduciendo prueba de cartas (reparto, golpe en paño y mesa)...")
        }
    }
    fun toggleSound() {
        setSoundEnabled(!settings.value.soundEnabled)
    }
    fun playSound(effect: TrucoSoundEffect) {
        soundEngine.play(effect)
    }
    fun resetBotMemory() {
        viewModelScope.launch {
            botMemoryStore.reset()
            showToast("Memoria de los bots reiniciada.")
        }
    }

    // --- Tienda Criolla, Ruleta de la Vira, Misiones & Pase ---
    fun buyOrEquipCosmetic(item: CosmeticItem) {
        viewModelScope.launch {
            val current = economy.value
            if (item.id in current.unlockedIds) {
                economyStore.equipCosmetic(item)
                soundEngine.play(TrucoSoundEffect.STONE_SCORE)
                showToast("Equipado: ${item.name}")
                return@launch
            }
            if (item.priceGold <= 0) {
                showToast(
                    if (item.vipExclusive) "Exclusivo del Club VIP Criollo."
                    else "Se desbloquea en el Pase Criollo."
                )
                return@launch
            }
            val bought = economyStore.purchaseCosmetic(item)
            if (bought) {
                soundEngine.play(TrucoSoundEffect.CHANT_WANT)
                showToast("¡${item.name} desbloqueado y equipado!")
            } else {
                showToast("Necesitas ${item.priceGold} Oro Criollo para desbloquear ${item.name}.")
            }
        }
    }

    fun spinRoulette(useExtraAd: Boolean, onResult: (Int, WheelSlice) -> Unit) {
        if (_isAdPreviewLoading.value) return
        val eco = economy.value
        val hasFree = eco.hasFreeSpinToday()
        if (!useExtraAd && !hasFree) {
            showToast("Ya usaste tu giro gratis de hoy. Puedes obtener un giro extra.")
            return
        }
        if (useExtraAd && eco.extraSpinsRemainingToday() <= 0) {
            showToast("Ya usaste todos los giros extra de hoy. ¡Vuelve mañana!")
            return
        }
        viewModelScope.launch {
            if (useExtraAd) {
                _isAdPreviewLoading.value = true
                val adResult = rewardedAdGateway.showRewardedAd(
                    placement = RewardedAdPlacement.EXTRA_ROULETTE_SPIN,
                    adsRemoved = eco.effectiveAdsRemoved
                )
                _isAdPreviewLoading.value = false
                if (adResult !is AdRewardOutcome.Earned) {
                    showToast("Anuncio no disponible en este momento.")
                    return@launch
                }
            }
            val slices = CosmeticCatalog.wheelSlices
            val idx = slices.indices.random()
            val slice = slices[idx]
            economyStore.recordSpinResult(slice, isFreeSpin = !useExtraAd)
            onResult(idx, slice)
        }
    }

    fun claimBonusGoldChest() {
        if (_isAdPreviewLoading.value) return
        val eco = economy.value
        if (eco.bonusChestsRemainingToday() <= 0) {
            showToast("Ya abriste los 3 cofres extra de hoy.")
            return
        }
        viewModelScope.launch {
            _isAdPreviewLoading.value = true
            val adResult = rewardedAdGateway.showRewardedAd(
                placement = RewardedAdPlacement.BONUS_GOLD_CHEST,
                adsRemoved = eco.effectiveAdsRemoved
            )
            _isAdPreviewLoading.value = false
            if (adResult is AdRewardOutcome.Earned) {
                val ok = economyStore.claimBonusChest(30)
                if (ok) {
                    soundEngine.play(TrucoSoundEffect.CHANT_WANT)
                    val suffix = if (adResult.sandboxMode) " (vista previa local)" else ""
                    showToast("¡+30 Oro Criollo del cofre!$suffix")
                }
            } else {
                showToast("Anuncio no disponible por ahora.")
            }
        }
    }

    fun claimDailyStreak() {
        viewModelScope.launch {
            val earned = economyStore.claimDailyStreak()
            if (earned != null) {
                soundEngine.play(TrucoSoundEffect.MATCH_WIN)
                showToast("¡Racha Criolla! +$earned Oro y +25 XP.")
            } else {
                showToast("Ya cobraste tu racha diaria de hoy.")
            }
        }
    }

    fun claimMission(missionId: String, doubleWithAd: Boolean) {
        if (_isAdPreviewLoading.value) return
        val eco = economy.value
        viewModelScope.launch {
            var sandboxAd = false
            if (doubleWithAd) {
                _isAdPreviewLoading.value = true
                val adRes = rewardedAdGateway.showRewardedAd(
                    placement = RewardedAdPlacement.DOUBLE_MISSION,
                    adsRemoved = eco.effectiveAdsRemoved
                )
                _isAdPreviewLoading.value = false
                if (adRes !is AdRewardOutcome.Earned) {
                    showToast("No se pudo duplicar la misión ahora.")
                    return@launch
                }
                sandboxAd = adRes.sandboxMode
            }
            val result = economyStore.claimMission(missionId, doubledByAd = doubleWithAd)
            if (result != null) {
                soundEngine.play(TrucoSoundEffect.CHANT_WANT)
                val tag = if (sandboxAd) " (vista previa local)" else ""
                showToast("¡Misión cobrada! +${result.first} Oro y +${result.second} XP$tag")
            }
        }
    }

    fun claimPassReward(level: Int, premiumTrack: Boolean) {
        viewModelScope.launch {
            val ok = economyStore.claimPassReward(level, premiumTrack)
            if (ok) {
                soundEngine.play(TrucoSoundEffect.CHANT_WANT)
                showToast("¡Recompensa de Nivel $level cobrada!")
            } else {
                showToast("Aún no tienes desbloqueada esta recompensa.")
            }
        }
    }

    fun claimVipDailyBonus() {
        viewModelScope.launch {
            val bonus = economyStore.claimVipDailyBonus()
            if (bonus != null) {
                soundEngine.play(TrucoSoundEffect.MATCH_WIN)
                showToast("¡Bono VIP Criollo! +$bonus Oro y +30 XP.")
            } else {
                showToast("Ya cobraste tu bono VIP diario de hoy.")
            }
        }
    }

    fun startTournament(tier: TournamentTier) {
        viewModelScope.launch {
            val ok = economyStore.startTournament(tier)
            if (ok) {
                soundEngine.play(TrucoSoundEffect.CARD_DEAL)
                startNewBotMatch(playerCount = 2, targetScore = 24, withFlor = settings.value.withFlor)
                showToast("¡${tier.name} iniciada! Ronda 1 vs ${tier.opponents.first()}.")
            } else {
                showToast("Necesitas ${tier.entryGold} Oro Criollo para entrar a ${tier.name}.")
            }
        }
    }

    fun dismissTournament() {
        viewModelScope.launch {
            economyStore.clearActiveTournament()
        }
    }

    fun purchaseStoreProduct(sku: String) {
        viewModelScope.launch {
            when (val outcome = billingGateway.purchase(sku)) {
                is PurchaseOutcome.Unlocked -> {
                    economyStore.applyStoreProduct(outcome.product)
                    soundEngine.play(TrucoSoundEffect.MATCH_WIN)
                    val modeNote = if (outcome.sandboxMode) " (modo catálogo local — sin cobro real)" else ""
                    val msg = when (outcome.product.kind) {
                        ProductKind.VIP_MEMBERSHIP -> "¡Bienvenido al Club VIP Criollo! +${outcome.product.goldAmount} Oro y exclusivos equipados.$modeNote"
                        ProductKind.FLASH_BUNDLE -> "¡Combo Arranque activado! +${outcome.product.goldAmount} Oro y cosméticos desbloqueados.$modeNote"
                        else -> "¡${outcome.product.title} activado!$modeNote"
                    }
                    showToast(msg)
                }
                is PurchaseOutcome.Error -> showToast(outcome.message)
            }
        }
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
        if (points > 0) {
            soundEngine.play(TrucoSoundEffect.STONE_SCORE)
            viewModelScope.launch { economyStore.advanceMission("score_match", 1) }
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

    private fun cancelBotLoop(): Long {
        botLoopJob?.cancel()
        botLoopJob = null
        botGeneration += 1L
        return botGeneration
    }

    fun setBotPlayerCount(count: Int) {
        val target = if (count == 4) 4 else 2
        if (_botGame.value.playerCount == target && _botGame.value.hands.isNotEmpty()) return
        startNewBotMatch(
            playerCount = target,
            targetScore = _botGame.value.targetScore,
            withFlor = _botGame.value.withFlor
        )
    }

    private fun showSeatBubble(seat: Int, text: String, isSignal: Boolean = false, durationMs: Long = 3800L) {
        val bubble = SeatBubble(text = text, isSignal = isSignal)
        _botGame.update { cur ->
            cur.copy(seatBubbles = cur.seatBubbles + (seat to bubble))
        }
        viewModelScope.launch {
            delay(durationMs)
            _botGame.update { cur ->
                if (cur.seatBubbles[seat]?.id == bubble.id) {
                    cur.copy(seatBubbles = cur.seatBubbles - seat)
                } else cur
            }
        }
    }

    private fun scheduleCompaAutoSignal(expectedHand: Int, hand: List<SpanishCard>, vira: SpanishCard, withFlor: Boolean) {
        val sena = BotBrain.pickSignalForHand(hand, vira, withFlor) ?: return
        viewModelScope.launch {
            delay(950L)
            val now = _botGame.value
            if (now.handNumber != expectedHand || now.playerCount != 4 || now.handFinished) return@launch
            _botGame.update { it.copy(lastCompaSignal = sena) }
            showSeatBubble(
                seat = 2,
                text = "SEÑA: ${sena.title} · ${sena.shortGesture}",
                isSignal = true,
                durationMs = 4600L
            )
            soundEngine.play(TrucoSoundEffect.SIGNAL_WINK)
        }
    }

    fun userSendBotSignal(sena: TrucoRulesCatalog.QuickSena) {
        val cur = _botGame.value
        if (cur.playerCount != 4 || cur.handFinished) return
        _botGame.update { it.copy(lastUserSignalCode = sena.code) }
        showSeatBubble(0, "SEÑA: ${sena.title} · ${sena.shortGesture}", isSignal = true, durationMs = 3600L)
        soundEngine.play(TrucoSoundEffect.SIGNAL_WINK)
        viewModelScope.launch {
            botMemoryStore.recordUserSignal()
            economyStore.advanceMission("send_signal", 1)
            delay(850L)
            val now = _botGame.value
            if (now.handNumber != cur.handNumber || now.handFinished) return@launch
            val ackEvent = when (sena.code) {
                "flor" -> BotPhraseEvent.SIGNAL_ACK_FLOR
                "nada", "dos" -> BotPhraseEvent.SIGNAL_ACK_WEAK
                else -> BotPhraseEvent.SIGNAL_ACK_STRONG
            }
            showSeatBubble(2, BotBrain.pickPhrase(ackEvent), isSignal = false, durationMs = 3400L)
            soundEngine.play(TrucoSoundEffect.REACTION_POP)
        }
    }

    fun userSendBotReaction(phrase: String) {
        val cur = _botGame.value
        showSeatBubble(0, phrase, isSignal = false, durationMs = 3200L)
        soundEngine.play(TrucoSoundEffect.REACTION_POP)
        val expectedHand = cur.handNumber
        viewModelScope.launch {
            economyStore.advanceMission("send_signal", 1)
            delay(900L)
            val now = _botGame.value
            if (now.handNumber != expectedHand) return@launch
            val responderSeat = if (now.playerCount == 4) {
                listOf(1, 2, 3).random()
            } else 1
            val reply = if (phrase.contains("cace", ignoreCase = true) || phrase.contains("cacé", ignoreCase = true)) {
                BotBrain.pickPhrase(BotPhraseEvent.RIVAL_TAUNT)
            } else {
                BotBrain.pickPhrase(BotPhraseEvent.REACTION_REPLY)
            }
            showSeatBubble(responderSeat, reply, isSignal = false, durationMs = 3300L)
            soundEngine.play(TrucoSoundEffect.REACTION_POP)
        }
    }

    fun startNewBotMatch(
        playerCount: Int = settings.value.defaultPlayerCount,
        targetScore: Int = settings.value.defaultTargetScore,
        withFlor: Boolean = settings.value.withFlor
    ) {
        cancelBotLoop()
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
            seatBubbles = emptyMap(),
            lastUserSignalCode = null,
            lastCompaSignal = null,
            log = listOf("Mano #1 ($modeLabel) — Vira: ${vira.displayName} (Perico: ${TrucoEngine.pericoCard(vira).rankLabel}, Perica: ${TrucoEngine.pericaCard(vira).rankLabel})"),
            startedAtMillis = System.currentTimeMillis()
        )
        soundEngine.play(TrucoSoundEffect.CARD_DEAL)
        if (count == 4) {
            scheduleCompaAutoSignal(1, hands[2], vira, withFlor)
        }
    }

    fun dealNextBotHand() {
        val cur = _botGame.value
        if (cur.winnerTeam != null) {
            startNewBotMatch(cur.playerCount)
            return
        }
        cancelBotLoop()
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
            pendingCallerSeat = -1,
            pendingCallIsBluff = false,
            seatBubbles = emptyMap(),
            lastUserSignalCode = null,
            lastCompaSignal = null,
            userCalledTrucoThisHand = false,
            userBestPowerAtTrucoCall = 0,
            handFinished = false,
            log = listOf("Mano #$nextHandNum — Mano: ${seatName(nextManoSeat, count)} · Vira: ${vira.displayName}") + cur.log.take(12)
        )
        soundEngine.play(TrucoSoundEffect.CARD_DEAL)
        if (count == 4) {
            scheduleCompaAutoSignal(nextHandNum, hands[2], vira, cur.withFlor)
        }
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

        soundEngine.play(TrucoSoundEffect.CARD_PLAY)
        val piece = TrucoEngine.pieceType(card, cur.vira)
        if (piece == PieceType.PERICO) {
            showSeatBubble(1, "¡Epa, bajaste el Perico!", isSignal = false, durationMs = 2800L)
        } else if (piece == PieceType.PERICA) {
            showSeatBubble(1, "¡Cuidado con la Perica!", isSignal = false, durationMs = 2600L)
        }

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

        val gen = cancelBotLoop()
        val expectedHand = cur.handNumber
        botLoopJob = viewModelScope.launch {
            delay(480L)
            if (gen != botGeneration) return@launch
            val now = _botGame.value
            if (now.handNumber != expectedHand || now.playerCount != count || now.handFinished) return@launch
            if (trickComplete) {
                resolveBotTrick()
            } else {
                runBotTurnLoop(expectedHand, count, gen)
            }
        }
    }

    fun userCallChant(callKey: String) {
        val cur = _botGame.value
        if (cur.handFinished || cur.pendingCall.isNotBlank() || cur.winnerTeam != null) return
        val label = chantLabel(callKey)
        val expectedHand = cur.handNumber
        val expectedCount = cur.playerCount
        val userBestPower = (cur.userHand + cur.playedBySeat.getOrElse(0) { emptyList() })
            .maxOfOrNull { TrucoEngine.trucoPower(it, cur.vira) } ?: 0
        val isTrucoFamily = callKey in setOf("truco", "retruco", "vale9", "partido")
        val isEnvidoFamily = callKey in setOf("envido", "envido_doble", "falta_envido")

        soundEngine.play(TrucoSoundEffect.CHANT_CALL)
        _botGame.update {
            it.copy(
                userCalledTrucoThisHand = it.userCalledTrucoThisHand || isTrucoFamily,
                userBestPowerAtTrucoCall = if (isTrucoFamily) maxOf(it.userBestPowerAtTrucoCall, userBestPower) else it.userBestPowerAtTrucoCall,
                log = listOf("Tú cantaste $label") + it.log.take(12)
            )
        }
        showSeatBubble(0, label, isSignal = false, durationMs = 2600L)

        val gen = cancelBotLoop()
        botLoopJob = viewModelScope.launch {
            economyStore.advanceMission("call_chants", 1)
            val memory = botMemory.value
            if (isEnvidoFamily) {
                val envPts = TrucoEngine.evaluateEnvido(cur.userHand, cur.vira).points
                botMemoryStore.recordUserEnvidoCall(wasBluff = envPts < 25)
            }
            delay(620L)
            if (gen != botGeneration) return@launch
            val state = _botGame.value
            if (state.handNumber != expectedHand || state.playerCount != expectedCount || state.handFinished) return@launch
            val teamASeats = if (state.playerCount == 4) listOf(0, 2) else listOf(0)
            val teamBSeats = if (state.playerCount == 4) listOf(1, 3) else listOf(1)
            val oppLabel = if (state.playerCount == 4) "Ellos" else "Bot Criollo"
            val speakerSeat = if (state.playerCount == 4) listOf(1, 3).random() else 1
            val speakerName = seatName(speakerSeat, state.playerCount)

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
                        showSeatBubble(speakerSeat, "¡Contraflor! Yo también tengo.", isSignal = false)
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
                        showSeatBubble(speakerSeat, "¡Ahí te vas con tu Flor!", isSignal = false)
                        val labelFlor = if (userFlor.isReservada) "¡Flor Reservada ganada! (+$pts piedras)"
                        else "¡Flor ganada! (+$pts piedras, anula el envido)"
                        applyBotPoints("A", pts, ScoreCategory.FLOR, labelFlor, florDone = true)
                    }
                    if (_botGame.value.turnSeat != 0 && !_botGame.value.handFinished) scheduleBotTurns()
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

                    if (state.withFlor && !state.florDone && bestTeamBFlor != null && !userFlor.isReservada) {
                        val pts = bestTeamBFlor.stoneValue.coerceAtLeast(3)
                        showSeatBubble(speakerSeat, BotBrain.pickPhrase(BotPhraseEvent.FLOR), isSignal = false)
                        soundEngine.play(TrucoSoundEffect.CHANT_CALL)
                        applyBotPoints(
                            team = "B",
                            pts = pts,
                            category = ScoreCategory.FLOR,
                            message = "$oppLabel cantaron ¡Con Flor! (anula el Envido, +$pts piedras)",
                            florDone = true,
                            envidoDone = true
                        )
                        if (_botGame.value.turnSeat != 0 && !_botGame.value.handFinished) scheduleBotTurns()
                        return@launch
                    }

                    val rivalPts = bestTeamBEnv.second.points
                    val ourPts = bestTeamAEnv.second.points
                    val decision = BotBrain.decideEnvidoResponse(
                        callKey = callKey,
                        rivalEnvidoPoints = rivalPts,
                        scoreA = state.scoreA,
                        scoreB = state.scoreB,
                        targetScore = state.targetScore,
                        memory = memory
                    )
                    when (decision) {
                        BotChantDecision.Decline -> {
                            val declinePts = TrucoEngine.envidoDeclinePoints(callKey)
                            showSeatBubble(speakerSeat, BotBrain.pickPhrase(BotPhraseEvent.NO_WANT), isSignal = false)
                            soundEngine.play(TrucoSoundEffect.CHANT_NO_WANT)
                            applyBotPoints("A", declinePts, ScoreCategory.ENVIDO, "$oppLabel dijeron: No quiero el envido (+$declinePts)", envidoDone = true)
                            if (_botGame.value.turnSeat != 0 && !_botGame.value.handFinished) scheduleBotTurns()
                        }
                        BotChantDecision.Accept -> {
                            val pts = TrucoEngine.envidoAcceptPoints(callKey, state.scoreA, state.scoreB, state.targetScore)
                            val manoTeam = seatTeam(state.manoSeat, state.playerCount)
                            val teamAWins = ourPts > rivalPts || (ourPts == rivalPts && manoTeam == "A")
                            val reaction = when {
                                !teamAWins && ourPts < 25 -> BotBrain.pickPhrase(BotPhraseEvent.CAUGHT_BLUFF)
                                teamAWins -> BotBrain.pickPhrase(BotPhraseEvent.LOSE_TRICK)
                                else -> BotBrain.pickPhrase(BotPhraseEvent.WIN_TRICK)
                            }
                            showSeatBubble(speakerSeat, reaction, isSignal = false)
                            soundEngine.play(TrucoSoundEffect.CHANT_WANT)
                            applyBotPoints(
                                team = if (teamAWins) "A" else "B",
                                pts = pts,
                                category = ScoreCategory.ENVIDO,
                                message = if (teamAWins) "Ganaron el envido (+$pts): $ourPts vs $rivalPts"
                                else "$oppLabel ganaron el envido (+$pts): $rivalPts vs $ourPts",
                                envidoDone = true
                            )
                            if (_botGame.value.turnSeat != 0 && !_botGame.value.handFinished) scheduleBotTurns()
                        }
                        is BotChantDecision.Raise -> {
                            showSeatBubble(
                                speakerSeat,
                                if (decision.isBluff) BotBrain.pickPhrase(BotPhraseEvent.ENVIDO_BLUFF) else decision.label,
                                isSignal = false
                            )
                            soundEngine.play(TrucoSoundEffect.CHANT_CALL)
                            _botGame.update {
                                it.copy(
                                    pendingCall = decision.callKey,
                                    pendingFrom = "B",
                                    pendingCallerName = speakerName,
                                    pendingCallerSeat = speakerSeat,
                                    pendingCallIsBluff = decision.isBluff,
                                    log = listOf("$speakerName retruca: ${decision.label}") + it.log.take(12)
                                )
                            }
                        }
                    }
                }
                "truco", "retruco", "vale9", "partido" -> {
                    val newLvl = trucoLevelFor(callKey)
                    val rivalCards = teamBSeats.flatMap { seat -> state.hands.getOrNull(seat).orEmpty() }
                    val tricksWonByB = state.trickWinners.count { it == "B" }
                    val tricksWonByA = state.trickWinners.count { it == "A" }
                    val decision = BotBrain.decideTrucoResponse(
                        callKey = callKey,
                        rivalCards = rivalCards,
                        vira = state.vira,
                        scoreA = state.scoreA,
                        scoreB = state.scoreB,
                        targetScore = state.targetScore,
                        tricksWonByB = tricksWonByB,
                        tricksWonByA = tricksWonByA,
                        memory = memory
                    )
                    when (decision) {
                        BotChantDecision.Accept -> {
                            showSeatBubble(speakerSeat, BotBrain.pickPhrase(BotPhraseEvent.WANT), isSignal = false)
                            soundEngine.play(TrucoSoundEffect.CHANT_WANT)
                            _botGame.update {
                                it.copy(
                                    trucoLevel = newLvl,
                                    trucoOwner = "A",
                                    isUserTurn = it.turnSeat == 0,
                                    log = listOf("$speakerName dijo: ¡Quiero! (${TrucoEngine.trucoCallLabel(newLvl)})") + it.log.take(12)
                                )
                            }
                            if (_botGame.value.turnSeat != 0 && !_botGame.value.handFinished) scheduleBotTurns()
                        }
                        BotChantDecision.Decline -> {
                            showSeatBubble(speakerSeat, BotBrain.pickPhrase(BotPhraseEvent.NO_WANT), isSignal = false)
                            soundEngine.play(TrucoSoundEffect.CHANT_NO_WANT)
                            val pts = TrucoEngine.trucoDeclinePoints(newLvl)
                            applyBotPoints("A", pts, ScoreCategory.TRUCO, "$oppLabel no quisieron. +$pts para tu equipo.", finishHand = true)
                        }
                        is BotChantDecision.Raise -> {
                            showSeatBubble(
                                speakerSeat,
                                if (decision.isBluff) BotBrain.pickPhrase(BotPhraseEvent.RETRUCO) else "${decision.label} ¡Súbela!",
                                isSignal = false
                            )
                            soundEngine.play(TrucoSoundEffect.CHANT_CALL)
                            _botGame.update {
                                it.copy(
                                    trucoLevel = newLvl,
                                    trucoOwner = "A",
                                    pendingCall = decision.callKey,
                                    pendingFrom = "B",
                                    pendingCallerName = speakerName,
                                    pendingCallerSeat = speakerSeat,
                                    pendingCallIsBluff = decision.isBluff,
                                    log = listOf("$speakerName canta: ${decision.label}") + it.log.take(12)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun userFoldBotHand() {
        val cur = _botGame.value
        if (cur.handFinished || cur.winnerTeam != null) return
        cancelBotLoop()
        val pts = TrucoEngine.trucoPoints(cur.trucoLevel, cur.targetScore)
        val oppLabel = if (cur.playerCount == 4) "Ellos" else "Bot Criollo"
        showSeatBubble(1, BotBrain.pickPhrase(BotPhraseEvent.USER_FOLD), isSignal = false)
        soundEngine.play(TrucoSoundEffect.CHANT_NO_WANT)
        viewModelScope.launch { botMemoryStore.recordUserFold() }
        applyBotPoints("B", pts, ScoreCategory.TRUCO, "Te fuiste al mazo (+$pts para $oppLabel).", finishHand = true)
    }

    fun userRespondBotCall(accept: Boolean) {
        val cur = _botGame.value
        val call = cur.pendingCall
        if (call.isBlank()) return
        val caller = cur.pendingCallerName.ifBlank { if (cur.playerCount == 4) "Ellos" else "Bot" }
        val callerSeat = cur.pendingCallerSeat.takeIf { it >= 0 } ?: 1
        val isEnvido = call in setOf("envido", "envido_doble", "falta_envido")
        val isFlor = call == "flor"

        if (isFlor) {
            val userFlor = TrucoEngine.evaluateFlor(cur.userHand, cur.vira)
            val teamBSeats = if (cur.playerCount == 4) listOf(1, 3) else listOf(1)
            val rivalFlor = teamBSeats
                .mapNotNull { s -> cur.hands.getOrNull(s)?.let { TrucoEngine.evaluateFlor(it, cur.vira) } }
                .filter { it.hasFlor }
                .maxByOrNull { (if (it.isReservada) 1000 else 0) + it.points }
            if (accept && userFlor.hasFlor && rivalFlor != null) {
                val userWins = userFlor.isReservada || (!rivalFlor.isReservada && userFlor.points >= rivalFlor.points)
                soundEngine.play(TrucoSoundEffect.CHANT_WANT)
                applyBotPoints(
                    team = if (userWins) "A" else "B",
                    pts = 6,
                    category = ScoreCategory.FLOR,
                    message = if (userWins) "¡Contraflor ganada! (+6): ${userFlor.points} vs ${rivalFlor.points}"
                    else "$caller ganó la Contraflor (+6): ${rivalFlor.points} vs ${userFlor.points}",
                    florDone = true
                )
            } else {
                val pts = rivalFlor?.stoneValue?.coerceAtLeast(3) ?: 3
                soundEngine.play(TrucoSoundEffect.STONE_SCORE)
                applyBotPoints("B", pts, ScoreCategory.FLOR, "$caller cobró la Flor (+$pts piedras).", florDone = true, envidoDone = true)
            }
            if (_botGame.value.turnSeat != 0 && !_botGame.value.handFinished) scheduleBotTurns()
            return
        }

        if (isEnvido) {
            viewModelScope.launch { botMemoryStore.recordUserResponseToBotEnvido(accept) }
            if (!accept) {
                val pts = TrucoEngine.envidoDeclinePoints(call)
                showSeatBubble(
                    callerSeat,
                    if (cur.pendingCallIsBluff) "¡Jajaja, era cuento! Gracias." else BotBrain.pickPhrase(BotPhraseEvent.USER_FOLD),
                    isSignal = false
                )
                soundEngine.play(TrucoSoundEffect.CHANT_NO_WANT)
                applyBotPoints("B", pts, ScoreCategory.ENVIDO, "No quisiste el envido de $caller (+$pts).", envidoDone = true)
            } else {
                val teamASeats = if (cur.playerCount == 4) listOf(0, 2) else listOf(0)
                val teamBSeats = if (cur.playerCount == 4) listOf(1, 3) else listOf(1)
                val ourPts = teamASeats.mapNotNull { cur.hands.getOrNull(it) }.maxOfOrNull { TrucoEngine.evaluateEnvido(it, cur.vira).points } ?: 0
                val rivalPts = teamBSeats.mapNotNull { cur.hands.getOrNull(it) }.maxOfOrNull { TrucoEngine.evaluateEnvido(it, cur.vira).points } ?: 0
                val manoTeam = seatTeam(cur.manoSeat, cur.playerCount)
                val userWins = ourPts > rivalPts || (ourPts == rivalPts && manoTeam == "A")
                val pts = TrucoEngine.envidoAcceptPoints(call, cur.scoreA, cur.scoreB, cur.targetScore)
                showSeatBubble(
                    callerSeat,
                    if (userWins) BotBrain.pickPhrase(BotPhraseEvent.LOSE_TRICK) else "¡Te cobré el envido!",
                    isSignal = false
                )
                soundEngine.play(TrucoSoundEffect.CHANT_WANT)
                applyBotPoints(
                    team = if (userWins) "A" else "B",
                    pts = pts,
                    category = ScoreCategory.ENVIDO,
                    message = if (userWins) "Ganaste el envido (+$pts): $ourPts vs $rivalPts"
                    else "$caller ganó el envido (+$pts): $rivalPts vs $ourPts",
                    envidoDone = true
                )
            }
            if (_botGame.value.turnSeat != 0 && !_botGame.value.handFinished) scheduleBotTurns()
            return
        }

        // Truco ladder
        viewModelScope.launch { botMemoryStore.recordUserResponseToBotTruco(accept) }
        val lvl = trucoLevelFor(call)
        if (accept) {
            soundEngine.play(TrucoSoundEffect.CHANT_WANT)
            showSeatBubble(
                callerSeat,
                if (cur.pendingCallIsBluff) "¡Uy, me la agarraste!" else "¡A ver qué traes!",
                isSignal = false
            )
            _botGame.update {
                it.copy(
                    trucoLevel = lvl,
                    trucoOwner = "B",
                    pendingCall = "",
                    pendingFrom = "",
                    pendingCallerName = "",
                    pendingCallerSeat = -1,
                    pendingCallIsBluff = false,
                    isUserTurn = it.turnSeat == 0,
                    log = listOf("Dijiste ¡Quiero! (${TrucoEngine.trucoCallLabel(lvl)})") + it.log.take(12)
                )
            }
            if (_botGame.value.turnSeat != 0 && !_botGame.value.handFinished) {
                scheduleBotTurns()
            }
        } else {
            cancelBotLoop()
            val pts = TrucoEngine.trucoDeclinePoints(lvl)
            showSeatBubble(
                callerSeat,
                if (cur.pendingCallIsBluff) "¡Jajaja, te comiste el amague!" else BotBrain.pickPhrase(BotPhraseEvent.USER_FOLD),
                isSignal = false
            )
            soundEngine.play(TrucoSoundEffect.CHANT_NO_WANT)
            applyBotPoints("B", pts, ScoreCategory.TRUCO, "No quisiste ante $caller. +$pts para rivales.", finishHand = true)
        }
    }

    /**
     * Permite al usuario retrucar o subir la apuesta cuando un bot canta Truco o Envido.
     */
    fun userRaiseBotCall(raiseKey: String) {
        val cur = _botGame.value
        if (cur.pendingCall.isBlank() || cur.pendingFrom != "B") return
        val baseLvl = if (cur.pendingCall in setOf("truco", "retruco", "vale9", "partido")) trucoLevelFor(cur.pendingCall) else cur.trucoLevel
        _botGame.update {
            it.copy(
                trucoLevel = baseLvl,
                trucoOwner = "B",
                pendingCall = "",
                pendingFrom = "",
                pendingCallerName = "",
                pendingCallerSeat = -1,
                pendingCallIsBluff = false
            )
        }
        userCallChant(raiseKey)
    }

    private fun chantLabel(callKey: String): String = when (callKey) {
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

    private fun trucoLevelFor(callKey: String): Int = when (callKey) {
        "truco" -> 1
        "retruco" -> 2
        "vale9" -> 3
        else -> 4
    }

    private fun scheduleBotTurns() {
        val gen = cancelBotLoop()
        val cur = _botGame.value
        val expectedHand = cur.handNumber
        val expectedCount = cur.playerCount
        botLoopJob = viewModelScope.launch {
            runBotTurnLoop(expectedHand, expectedCount, gen)
        }
    }

    private suspend fun runBotTurnLoop(expectedHand: Int, expectedCount: Int, gen: Long) {
        while (true) {
            delay(620L)
            if (gen != botGeneration) return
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

            // Rival bots proactively chant Flor, Envido or cunning Truco/bluff!
            if (myTeam == "B") {
                val teamBCards = if (cur.playerCount == 4) {
                    (cur.hands.getOrNull(1).orEmpty() + cur.hands.getOrNull(3).orEmpty())
                } else hand
                val proactive = BotBrain.decideProactiveChant(
                    seatHand = hand,
                    teamCards = teamBCards,
                    vira = cur.vira,
                    withFlor = cur.withFlor,
                    florDone = cur.florDone,
                    envidoDone = cur.envidoDone,
                    trucoLevel = cur.trucoLevel,
                    trucoOwner = cur.trucoOwner,
                    trickWinners = cur.trickWinners,
                    isFirstTrickLead = cur.currentTrickPlayed.isEmpty(),
                    scoreA = cur.scoreA,
                    scoreB = cur.scoreB,
                    targetScore = cur.targetScore,
                    memory = botMemory.value
                )
                if (proactive != null) {
                    val phrase = when (proactive.callKey) {
                        "flor" -> BotBrain.pickPhrase(BotPhraseEvent.FLOR)
                        "envido", "envido_doble", "falta_envido" ->
                            BotBrain.pickPhrase(if (proactive.isBluff) BotPhraseEvent.ENVIDO_BLUFF else BotPhraseEvent.ENVIDO)
                        "retruco", "vale9" -> BotBrain.pickPhrase(BotPhraseEvent.RETRUCO)
                        else -> BotBrain.pickPhrase(if (proactive.isBluff) BotPhraseEvent.TRUCO_BLUFF else BotPhraseEvent.TRUCO_STRONG)
                    }
                    showSeatBubble(seat, phrase, isSignal = false, durationMs = 3400L)
                    soundEngine.play(TrucoSoundEffect.CHANT_CALL)
                    _botGame.update {
                        it.copy(
                            pendingCall = proactive.callKey,
                            pendingFrom = "B",
                            pendingCallerName = myName,
                            pendingCallerSeat = seat,
                            pendingCallIsBluff = proactive.isBluff,
                            log = listOf("$myName canta: ${proactive.label}") + it.log.take(12)
                        )
                    }
                    return
                }
            }

            // Smart card play aware of teammate signals in 2v2
            val chosen = BotBrain.chooseCard(
                hand = hand,
                vira = cur.vira,
                myTeam = myTeam,
                currentTrick = cur.currentTrickPlayed,
                seatTeamFn = { s -> seatTeam(s, cur.playerCount) },
                partnerSignalCode = if (myTeam == "A") cur.lastUserSignalCode else null
            )

            val updatedSeatHand = hand.toMutableList().apply { remove(chosen) }
            val updatedHands = cur.hands.mapIndexed { idx, h -> if (idx == seat) updatedSeatHand else h }
            val updatedPlayedBySeat = cur.playedBySeat.mapIndexed { idx, list ->
                if (idx == seat) list + chosen else list
            }
            val updatedTrick = cur.currentTrickPlayed + (seat to chosen)
            val trickComplete = updatedTrick.size >= cur.playerCount
            val upcomingSeat = nextSeat(seat, cur.playerCount)

            soundEngine.play(TrucoSoundEffect.CARD_PLAY)
            val piece = TrucoEngine.pieceType(chosen, cur.vira)
            if (piece == PieceType.PERICO) {
                showSeatBubble(seat, BotBrain.pickPhrase(BotPhraseEvent.PERICO), isSignal = false, durationMs = 3200L)
            } else if (piece == PieceType.PERICA) {
                showSeatBubble(seat, BotBrain.pickPhrase(BotPhraseEvent.PERICA), isSignal = false, durationMs = 3000L)
            }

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
                delay(650L)
                if (gen != botGeneration) return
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
            val reactSeat = if (handWinner == "A" && count == 4) 2 else 1
            val phrase = if (handWinner == "A") {
                BotBrain.pickPhrase(if (count == 4) BotPhraseEvent.WIN_TRICK else BotPhraseEvent.LOSE_TRICK)
            } else {
                if (cur.userCalledTrucoThisHand && cur.userBestPowerAtTrucoCall < 70) {
                    BotBrain.pickPhrase(BotPhraseEvent.CAUGHT_BLUFF)
                } else {
                    BotBrain.pickPhrase(BotPhraseEvent.WIN_TRICK)
                }
            }
            showSeatBubble(reactSeat, phrase, isSignal = false, durationMs = 3400L)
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
                "A" -> {
                    soundEngine.play(TrucoSoundEffect.TRICK_WIN)
                    if (count == 4) {
                        showSeatBubble(2, BotBrain.pickPhrase(BotPhraseEvent.WIN_TRICK), isSignal = false, durationMs = 2600L)
                        "Baza para Nosotros (${seatName(winningSeat, count)})."
                    } else {
                        showSeatBubble(1, BotBrain.pickPhrase(BotPhraseEvent.LOSE_TRICK), isSignal = false, durationMs = 2600L)
                        "Ganaste la baza."
                    }
                }
                "B" -> {
                    soundEngine.play(TrucoSoundEffect.TRICK_LOSE)
                    showSeatBubble(winningSeat, BotBrain.pickPhrase(BotPhraseEvent.WIN_TRICK), isSignal = false, durationMs = 2600L)
                    if (count == 4) "Baza para Ellos (${seatName(winningSeat, count)})." else "Bot ganó la baza."
                }
                else -> {
                    soundEngine.play(TrucoSoundEffect.PARDA)
                    showSeatBubble(if (count == 4) listOf(1, 3).random() else 1, BotBrain.pickPhrase(BotPhraseEvent.PARDA), isSignal = false, durationMs = 2600L)
                    "Baza parda (empate)."
                }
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
        val prev = _botGame.value
        val newA = prev.scoreA + if (team == "A") pts else 0
        val newB = prev.scoreB + if (team == "B") pts else 0
        val winner = when {
            newA >= prev.targetScore -> "A"
            newB >= prev.targetScore -> "B"
            else -> null
        }

        if (finishHand || winner != null) {
            val wasTrucoCall = prev.userCalledTrucoThisHand
            val wasBluff = wasTrucoCall && prev.userBestPowerAtTrucoCall < 70
            val wonHand = team == "A"
            val matchWon = winner == "A"
            val goldEarn = (if (wonHand) 15 else 8) + (if (matchWon) 35 else 0)
            val xpEarn = (if (wonHand) 20 else 10) + (if (matchWon) 40 else 0)
            viewModelScope.launch {
                botMemoryStore.recordHandCompleted()
                if (wasTrucoCall) botMemoryStore.recordUserTrucoCall(wasBluff = wasBluff)
                economyStore.addGoldAndXp(goldEarn, xpEarn)
                economyStore.advanceMission("play_hands", 1)
                if (wonHand) economyStore.advanceMission("win_hand", 1)
            }
        }

        if (winner != null) {
            soundEngine.play(if (winner == "A") TrucoSoundEffect.MATCH_WIN else TrucoSoundEffect.MATCH_LOSE)
            showSeatBubble(1, BotBrain.pickPhrase(if (winner == "A") BotPhraseEvent.LOSE_MATCH else BotPhraseEvent.WIN_MATCH), isSignal = false, durationMs = 4500L)
            val activeT = economy.value.activeTournament
            if (activeT != null && activeT.isActive) {
                val wonMatch = winner == "A"
                viewModelScope.launch {
                    val payout = economyStore.recordTournamentMatchResult(wonMatch)
                    when {
                        wonMatch && payout != null && payout.first > 0 ->
                            showToast("¡Campeón de ${activeT.tierName}! +${payout.first} Oro y +${payout.second} XP.")
                        wonMatch && payout != null ->
                            showToast("¡Avanzas a Ronda ${activeT.currentRound + 1}/3 de ${activeT.tierName}! +${payout.second} XP.")
                        !wonMatch ->
                            showToast("Eliminado de ${activeT.tierName} en ronda ${activeT.currentRound}.")
                    }
                }
            }
        } else if (pts > 0) {
            soundEngine.play(TrucoSoundEffect.STONE_SCORE)
        }

        _botGame.update { cur ->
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
                pendingCallerSeat = -1,
                pendingCallIsBluff = false,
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
                    economyStore.advanceMission("online_play", 1)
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
                    economyStore.advanceMission("online_play", 1)
                    openRoom(roomId = room.id)
                    onJoined(room.id)
                }
                .onFailure {
                    showToast(it.localizedMessage ?: "No se pudo unir a la sala.")
                }
        }
    }

    fun joinOnlineRoomByCode(rawCode: String, onJoined: (String) -> Unit) {
        val repo = repository ?: run {
            showToast("Inicia sesión con Google para entrar a una sala por código.")
            return
        }
        val normalized = rawCode.trim().uppercase().replace(" ", "")
        if (normalized.length < 4) {
            showToast("Escribe un código válido (ej: TR1234).")
            return
        }
        viewModelScope.launch {
            repo.findWaitingRoomByCode(normalized)
                .onSuccess { room ->
                    if (room == null) {
                        showToast("No se encontró ninguna sala esperando con código $normalized.")
                    } else {
                        joinOnlineRoom(room, onJoined)
                    }
                }
                .onFailure {
                    showToast(it.localizedMessage ?: "No se pudo buscar la sala.")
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
                    val prev = prevObservedRoom
                    if (prev != null && room != null && prev.id == room.id) {
                        val myTeam = room.playerUids.indexOf(currentUserId)
                            .takeIf { it >= 0 }
                            ?.let { room.playerTeams.getOrElse(it) { "A" } } ?: "A"
                        when {
                            room.status == "finished" && prev.status != "finished" -> {
                                soundEngine.play(if (room.winnerTeam == myTeam) TrucoSoundEffect.MATCH_WIN else TrucoSoundEffect.MATCH_LOSE)
                            }
                            room.handNumber > prev.handNumber -> soundEngine.play(TrucoSoundEffect.CARD_DEAL)
                            room.tableCards.size > prev.tableCards.size -> soundEngine.play(TrucoSoundEffect.CARD_PLAY)
                            room.pendingCall.isNotBlank() && room.pendingCall != prev.pendingCall && !room.pendingCall.startsWith("resolve_") -> {
                                soundEngine.play(TrucoSoundEffect.CHANT_CALL)
                            }
                            room.scoreA > prev.scoreA || room.scoreB > prev.scoreB -> soundEngine.play(TrucoSoundEffect.STONE_SCORE)
                            room.quickReactionAt != prev.quickReactionAt && room.quickReactionText.isNotBlank() -> {
                                soundEngine.play(TrucoSoundEffect.REACTION_POP)
                            }
                        }
                    }
                    prevObservedRoom = room
                    _activeRoom.value = room
                    if (room != null && room.status == "playing") {
                        // Host automatically evaluates real Envido / Flor hands when a guest accepts
                        if (room.hostUid == currentUserId &&
                            (room.pendingCall == "resolve_envido" || room.pendingCall == "resolve_flor")
                        ) {
                            val rKey = "${room.id}_${room.handNumber}_${room.pendingCall}_${room.updatedAt?.seconds ?: 0L}"
                            if (rKey != lastResolveKey) {
                                lastResolveKey = rKey
                                viewModelScope.launch {
                                    repo.resolvePendingShowdown(room)
                                        .onFailure {
                                            lastResolveKey = ""
                                            Log.w(TAG, "Showdown resolve error", it)
                                        }
                                }
                            }
                        }

                        if (settings.value.notificationsEnabled) {
                            val isMyTurn = room.turnUid == currentUserId && !room.handFinished && !room.pendingCall.startsWith("resolve_")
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

        signalsJob = viewModelScope.launch {
            repo.observeTeamSignals(roomId, currentUserId)
                .catch { error ->
                    val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs == null && error is CancellationException) throw error
                }
                .collect { sigs ->
                    val top = sigs.firstOrNull()
                    if (top != null && top.id != lastOnlineSignalId) {
                        if (lastOnlineSignalId.isNotEmpty() || sigs.size == 1) {
                            soundEngine.play(TrucoSoundEffect.SIGNAL_WINK)
                        }
                        lastOnlineSignalId = top.id
                    }
                    _teamSignals.value = sigs
                }
        }
    }

    fun closeRoom() {
        roomJob?.cancel()
        handJob?.cancel()
        messagesJob?.cancel()
        signalsJob?.cancel()
        roomJob = null
        handJob = null
        messagesJob = null
        signalsJob = null
        lastResolveKey = ""
        lastTimeoutKey = ""
        lastOnlineSignalId = ""
        prevObservedRoom = null
        _activeRoomId.value = null
        _activeRoom.value = null
        _myOnlineHand.value = null
        _roomMessages.value = emptyList()
        _teamSignals.value = emptyList()
    }

    fun dealOnlineHand() {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repo.dealNewOnlineHand(room)
                .onSuccess {
                    economyStore.advanceMission("online_play", 1)
                    economyStore.addGoldAndXp(10, 15)
                }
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

    fun raiseOnlineChant(raiseKey: String, label: String) {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repo.raiseRoomChant(room, raiseKey, label)
                .onFailure { showToast(it.localizedMessage ?: "Error al subir la apuesta.") }
        }
    }

    fun retryOnlineShowdown() {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        lastResolveKey = ""
        viewModelScope.launch {
            repo.resolvePendingShowdown(room)
                .onFailure { showToast("No se pudo comparar aún: ${it.localizedMessage ?: "Reintenta"}") }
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

    fun sendQuickReaction(text: String) {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repo.sendQuickReaction(room, text)
                .onSuccess { economyStore.advanceMission("send_signal", 1) }
                .onFailure { showToast("No se pudo enviar la reacción.") }
        }
    }

    fun sendTeamSignal(sena: TrucoRulesCatalog.QuickSena) {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repo.sendTeamSignal(room, sena.code, sena.title, sena.shortGesture)
                .onSuccess {
                    economyStore.advanceMission("send_signal", 1)
                    showToast("Seña enviada a tu compañero: ${sena.title}")
                }
                .onFailure { showToast(it.localizedMessage ?: "No se pudo enviar la seña.") }
        }
    }

    fun handleOnlineTurnTimeout(isGraceFallback: Boolean) {
        val repo = repository ?: return
        val room = _activeRoom.value ?: return
        if (room.status != "playing" || room.handFinished || room.viraCode.isBlank()) return
        if (room.pendingCall.startsWith("resolve_")) return

        val key = "${room.id}_${room.handNumber}_${room.trickNumber}_${room.tableCards.size}_${room.pendingCall}_${room.turnUid}"
        if (key == lastTimeoutKey) return
        lastTimeoutKey = key

        viewModelScope.launch {
            if (room.pendingCall.isNotBlank()) {
                val canAct = room.turnUid == currentUserId || (isGraceFallback && room.hostUid == currentUserId)
                if (canAct) {
                    repo.respondRoomChant(room, accepted = false, isTimeout = true)
                        .onFailure { Log.w(TAG, "Timeout decline error", it) }
                }
            } else {
                val targetUid = room.turnUid
                if (targetUid == currentUserId || (isGraceFallback && room.hostUid == currentUserId)) {
                    repo.playCardForTimeout(room, targetUid)
                        .onFailure { Log.w(TAG, "Timeout card play error", it) }
                }
            }
        }
    }

    override fun onCleared() {
        cancelBotLoop()
        closeRoom()
        soundEngine.release()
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
