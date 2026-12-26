package com.example.ui.screens

import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.MultiplayerRoom
import com.example.data.PlayerHand
import com.example.data.TeamSignal
import com.example.domain.SpanishCard
import com.example.domain.TrucoEngine
import com.example.domain.TrucoRulesCatalog
import com.example.monetization.CosmeticCatalog
import com.example.monetization.TableSkinConfig
import com.example.ui.components.SpanishCardView
import com.example.ui.components.TableSeatData
import com.example.ui.components.TrucoTableView
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.GoldBright
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomTableScreen(
    room: MultiplayerRoom?,
    myHand: PlayerHand?,
    messages: List<ChatMessage>,
    teamSignals: List<TeamSignal> = emptyList(),
    currentUserId: String,
    soundEnabled: Boolean = true,
    tableSkin: TableSkinConfig = CosmeticCatalog.defaultTableSkin,
    equippedPhrases: List<String> = TrucoRulesCatalog.quickReactionChips,
    onToggleSound: () -> Unit = {},
    onTimerTick: () -> Unit = {},
    onDealHand: () -> Unit,
    onPlayCard: (String) -> Unit,
    onCallChant: (callKey: String, label: String) -> Unit,
    onRespondChant: (Boolean) -> Unit,
    onRaiseChant: (raiseKey: String, label: String) -> Unit = { _, _ -> },
    onRetryShowdown: () -> Unit = {},
    onFold: () -> Unit,
    onSendChat: (String, String) -> Unit,
    onSendQuickReaction: (String) -> Unit = {},
    onSendTeamSignal: (TrucoRulesCatalog.QuickSena) -> Unit = {},
    onTurnTimeout: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var showChat by remember { mutableStateOf(false) }
    var showSenasSheet by remember { mutableStateOf(false) }
    var draftMessage by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = room?.let { "Mesa ${it.roomCode}" } ?: "Sala en línea",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Salir de la sala")
                }
            },
            actions = {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("room_mute_button")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = if (soundEnabled) "Silenciar sonidos" else "Activar sonidos"
                    )
                }
                if (room != null) {
                    IconButton(
                        onClick = { shareRoomInvite(context, room, preferWhatsApp = false) },
                        modifier = Modifier.testTag("share_room_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Compartir código de sala"
                        )
                    }
                    if (room.maxPlayers >= 4) {
                        IconButton(
                            onClick = { showSenasSheet = true },
                            modifier = Modifier.testTag("senas_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = "Enviar seña privada al compañero",
                                tint = GoldBright
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { showChat = !showChat },
                    modifier = Modifier.testTag("toggle_room_chat")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = "Abrir o cerrar chat integrado",
                        tint = if (showChat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )

        if (room == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }

        val myIdx = room.playerUids.indexOf(currentUserId).coerceAtLeast(0)
        val myTeam = room.playerTeams.getOrElse(myIdx) { "A" }
        val isHost = room.hostUid == currentUserId
        val isFull = room.playerUids.size >= room.maxPlayers.toInt()
        val isWaitingRoom = room.status == "waiting" || !isFull
        val isResolvingShowdown = room.pendingCall.startsWith("resolve_")
        val isMyTurn = room.status == "playing" && !room.handFinished && !isResolvingShowdown && room.turnUid == currentUserId
        val vira = SpanishCard.fromCode(room.viraCode)

        // Monotonic 30-second countdown timer (immune to device/server clock skew)
        val durationSec = room.turnDurationSec.toInt().coerceIn(10, 60)
        val timerActive = room.status == "playing" && isFull && !room.handFinished && vira != null && !isResolvingShowdown
        val turnKey = "${room.handNumber}_${room.trickNumber}_${room.tableCards.size}_${room.turnUid}_${room.pendingCall}_${room.handFinished}"
        var remainingSec by remember(turnKey) { mutableIntStateOf(durationSec) }

        LaunchedEffect(timerActive, turnKey, currentUserId, isHost) {
            if (!timerActive) {
                remainingSec = durationSec
                return@LaunchedEffect
            }
            val startMonoMs = SystemClock.elapsedRealtime()
            var firedSelf = false
            var firedHostGrace = false
            while (true) {
                val elapsedSec = ((SystemClock.elapsedRealtime() - startMonoMs) / 1000L).toInt().coerceAtLeast(0)
                val nextRem = (durationSec - elapsedSec).coerceAtLeast(0)
                if (nextRem != remainingSec && nextRem in 1..5 && room.turnUid == currentUserId) {
                    onTimerTick()
                }
                remainingSec = nextRem
                if (elapsedSec >= durationSec && !firedSelf && room.turnUid == currentUserId) {
                    firedSelf = true
                    onTurnTimeout(false)
                }
                if (elapsedSec >= durationSec + 3 && !firedHostGrace && isHost && room.turnUid != currentUserId) {
                    firedHostGrace = true
                    onTurnTimeout(true)
                }
                delay(500L)
            }
        }

        // Track showdown stall so host can manually retry if network dropped
        var showRetryShowdown by remember(room.pendingCall, room.handNumber) { mutableStateOf(false) }
        LaunchedEffect(isResolvingShowdown, room.pendingCall, room.handNumber) {
            showRetryShowdown = false
            if (isResolvingShowdown) {
                delay(4000L)
                showRetryShowdown = true
            }
        }

        // Ephemeral private teammate signal bubble (ID-based, immune to clock skew)
        val latestSignal = teamSignals.firstOrNull()
        var initialSignalChecked by remember(room.id) { mutableStateOf(false) }
        var lastSeenSignalId by remember(room.id) { mutableStateOf<String?>(null) }
        var activeSignal by remember(room.id) { mutableStateOf<TeamSignal?>(null) }
        LaunchedEffect(latestSignal?.id) {
            val sig = latestSignal ?: run {
                initialSignalChecked = true
                return@LaunchedEffect
            }
            if (!initialSignalChecked) {
                initialSignalChecked = true
                lastSeenSignalId = sig.id
                return@LaunchedEffect
            }
            if (sig.id == lastSeenSignalId) return@LaunchedEffect
            lastSeenSignalId = sig.id
            activeSignal = sig
            delay(4200L)
            if (activeSignal?.id == sig.id) activeSignal = null
        }

        // Ephemeral quick criollo reaction bubble (change-based, immune to clock skew)
        val reactionKey = "${room.quickReactionUid}|${room.quickReactionText}|${room.quickReactionAt?.seconds ?: 0L}|${room.quickReactionAt?.nanoseconds ?: 0}"
        var initialReactionSeen by remember(room.id) { mutableStateOf(false) }
        var lastSeenReactionKey by remember(room.id) { mutableStateOf("") }
        var activeReaction by remember(room.id) { mutableStateOf<Pair<String, String>?>(null) }
        LaunchedEffect(reactionKey) {
            val rUid = room.quickReactionUid
            val rText = room.quickReactionText
            if (!initialReactionSeen) {
                initialReactionSeen = true
                lastSeenReactionKey = reactionKey
                return@LaunchedEffect
            }
            if (rUid.isBlank() || rText.isBlank() || reactionKey == lastSeenReactionKey) return@LaunchedEffect
            lastSeenReactionKey = reactionKey
            activeReaction = rUid to rText
            delay(4200L)
            if (activeReaction?.first == rUid && activeReaction?.second == rText) {
                activeReaction = null
            }
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            if (showChat) {
                RoomChatPanel(
                    room = room,
                    messages = messages,
                    currentUserId = currentUserId,
                    draftMessage = draftMessage,
                    onDraftChange = { draftMessage = it },
                    onSendChat = onSendChat
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isCompact = maxHeight < 650.dp
                    val handCardW = if (isCompact) 62.dp else 72.dp
                    val myCardsCount = myHand?.cards?.size ?: 0
                    val myCards = myHand?.cards?.mapNotNull { SpanishCard.fromCode(it) }.orEmpty()

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .align(Alignment.TopCenter),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)
                    ) {
                        // Active turn banner + 30s countdown bar
                        if (timerActive) {
                            item {
                                val urgent = remainingSec <= 8
                                val barColor = if (urgent) MaterialTheme.colorScheme.error else GoldBright
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(
                                        color = if (isMyTurn) barColor else EmeraldDeep,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("turn_timer_pill")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = if (isMyTurn) Icons.Rounded.NotificationsActive else Icons.Rounded.Timer,
                                                    contentDescription = null,
                                                    tint = if (isMyTurn && !urgent) EmeraldDeep else Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                val turnName = room.playerUids.indexOf(room.turnUid)
                                                    .takeIf { it >= 0 }
                                                    ?.let { room.playerNames.getOrElse(it) { "Jugador" } }
                                                    ?: "Jugador"
                                                Text(
                                                    text = when {
                                                        isMyTurn && room.pendingCall.isNotBlank() -> "¡Responde: ${room.pendingCall.uppercase()}!"
                                                        isMyTurn -> "¡Es tu turno!"
                                                        else -> "Turno de $turnName"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (isMyTurn && !urgent) EmeraldDeep else Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Surface(
                                                color = if (isMyTurn && !urgent) EmeraldDeep else barColor.copy(alpha = 0.25f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = "${remainingSec} s",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (urgent) Color.White else GoldBright,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { (remainingSec.toFloat() / durationSec.toFloat()).coerceIn(0f, 1f) },
                                        color = barColor,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier.fillMaxWidth().height(4.dp)
                                    )
                                }
                            }
                        }

                        // Resolving showdown indicator (with retry if stalled)
                        if (isResolvingShowdown) {
                            item {
                                Surface(
                                    color = GoldBright,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                color = EmeraldDeep,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Comparando cartas...",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = EmeraldDeep,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (showRetryShowdown && isHost) {
                                            OutlinedButton(
                                                onClick = onRetryShowdown,
                                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("retry_showdown_button")
                                            ) {
                                                Text("Reintentar comparación", color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Match finished banner
                        if (room.status == "finished") {
                            item {
                                val iWon = room.winnerTeam == myTeam
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = if (iWon) GoldBright else MaterialTheme.colorScheme.errorContainer),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = if (iWon) EmeraldDeep else MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Column {
                                            Text(
                                                text = if (iWon) "¡Ganaron la partida!" else "Partida finalizada",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (iWon) EmeraldDeep else MaterialTheme.colorScheme.onErrorContainer
                                            )
                                            Text(
                                                text = "Ganó Equipo ${room.winnerTeam} (${room.scoreA} - ${room.scoreB})",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (iWon) EmeraldDeep else MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Score strip
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = if (isCompact) 6.dp else 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Equipo A", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                                        Text("${room.scoreA}/${room.targetScore}", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "Mano #${room.handNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFD6EDE3)
                                        )
                                        Text(
                                            "${room.playerUids.size}/${room.maxPlayers} jug.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldBright
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Equipo B", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFB4AB))
                                        Text("${room.scoreB}/${room.targetScore}", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Waiting room OR live table
                        item {
                            if (isWaitingRoom || vira == null) {
                                WaitingRoomCard(
                                    room = room,
                                    currentUserId = currentUserId,
                                    onInviteWhatsApp = { shareRoomInvite(context, room, preferWhatsApp = true) },
                                    onCopyCode = {
                                        clipboard.setText(AnnotatedString(room.roomCode))
                                        Toast.makeText(context, "Código ${room.roomCode} copiado", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            } else {
                                val cardsByPlayer = remember(room.tableCards) {
                                    val map = linkedMapOf<String, MutableList<SpanishCard>>()
                                    room.tableCards.forEach { entry ->
                                        val parts = entry.split(":")
                                        val uid = parts.getOrNull(0)
                                        val c = parts.getOrNull(1)?.let { SpanishCard.fromCode(it) }
                                        if (!uid.isNullOrBlank() && c != null) {
                                            map.getOrPut(uid) { mutableListOf() }.add(c)
                                        }
                                    }
                                    map
                                }
                                val wonA = remember(room.trickWinners) {
                                    room.trickWinners.mapIndexedNotNull { idx, w -> if (w == "A") idx else null }.toSet()
                                }
                                val wonB = remember(room.trickWinners) {
                                    room.trickWinners.mapIndexedNotNull { idx, w -> if (w == "B") idx else null }.toSet()
                                }

                                fun seatForIndex(idx: Int?, fallbackTeam: String, fallbackName: String): TableSeatData {
                                    if (idx == null || idx !in room.playerUids.indices) {
                                        return TableSeatData(
                                            name = fallbackName,
                                            team = fallbackTeam,
                                            cardsRemaining = 0,
                                            playedCards = emptyList()
                                        )
                                    }
                                    val uid = room.playerUids[idx]
                                    val team = room.playerTeams.getOrElse(idx) { fallbackTeam }
                                    val played = cardsByPlayer[uid].orEmpty()
                                    val isMe = uid == currentUserId
                                    val remaining = if (isMe) myCardsCount else (3 - played.size).coerceAtLeast(0)

                                    val sig = activeSignal?.takeIf { it.senderUid == uid }
                                    val reactText = activeReaction?.takeIf { it.first == uid }?.second
                                    val bubble = sig?.let { "SEÑA: ${it.signalTitle} · ${it.gesture}" } ?: reactText

                                    return TableSeatData(
                                        name = if (isMe) "Tú" else room.playerNames.getOrElse(idx) { fallbackName },
                                        team = team,
                                        isYou = isMe,
                                        isTurn = room.status == "playing" && !room.handFinished && room.turnUid == uid,
                                        isMano = room.manoIndex.toInt() == idx,
                                        cardsRemaining = remaining,
                                        playedCards = played,
                                        wonTrickIndices = if (team == "A") wonA else wonB,
                                        floatingBubble = bubble,
                                        isSignalBubble = sig != null
                                    )
                                }

                                val isFour = room.maxPlayers >= 4
                                val bottomSeat = seatForIndex(myIdx, myTeam, "Tú")
                                val otherTeam = if (myTeam == "A") "B" else "A"

                                val (topIdx, rightIdx, leftIdx) = remember(room.playerUids, room.playerTeams, myIdx, isFour, myTeam) {
                                    if (!isFour) {
                                        val other = room.playerUids.indices.firstOrNull { it != myIdx }
                                        Triple(other, null, null)
                                    } else {
                                        val mate = room.playerUids.indices.firstOrNull {
                                            it != myIdx && room.playerTeams.getOrElse(it) { "" } == myTeam
                                        }
                                        val rivals = room.playerUids.indices.filter { it != myIdx && it != mate }
                                        Triple(mate, rivals.getOrNull(0), rivals.getOrNull(1))
                                    }
                                }

                                TrucoTableView(
                                    vira = vira,
                                    bottomSeat = bottomSeat,
                                    topSeat = seatForIndex(
                                        topIdx,
                                        if (isFour) myTeam else otherTeam,
                                        if (isFour) "Compañero..." else "Esperando..."
                                    ),
                                    leftSeat = if (isFour) seatForIndex(leftIdx, otherTeam, "Rival...") else null,
                                    rightSeat = if (isFour) seatForIndex(rightIdx, otherTeam, "Rival...") else null,
                                    myTeam = myTeam,
                                    trickWinners = room.trickWinners,
                                    statusText = room.lastEvent,
                                    scoreA = room.scoreA.toInt(),
                                    scoreB = room.scoreB.toInt(),
                                    targetScore = room.targetScore.toInt(),
                                    isCompact = isCompact,
                                    tableSkin = tableSkin
                                )
                            }
                        }

                        // Envido / Flor showdown card
                        if (room.showdownSummary.isNotBlank() || room.envidoReveals.isNotEmpty() || room.florReveals.isNotEmpty()) {
                            item {
                                ShowdownSummaryCard(
                                    summary = room.showdownSummary,
                                    envidoReveals = room.envidoReveals,
                                    florReveals = room.florReveals
                                )
                            }
                        }

                        // Host Deal control (strictly requires full real-player room)
                        val needsDeal = room.status != "finished" && (vira == null || room.handFinished || myHand?.cards.isNullOrEmpty())
                        if (needsDeal) {
                            item {
                                if (isHost) {
                                    Button(
                                        onClick = onDealHand,
                                        enabled = isFull,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("online_deal_button")
                                    ) {
                                        Text(
                                            when {
                                                !isFull -> "Esperando jugadores (${room.playerUids.size}/${room.maxPlayers})"
                                                room.handFinished -> "Repartir siguiente mano"
                                                else -> "Repartir nueva mano"
                                            }
                                        )
                                    }
                                } else if (isFull) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Esperando al anfitrión para repartir...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Pending Chant response (with counter-raise support)
                        if (room.pendingCall.isNotBlank() && !isResolvingShowdown && room.pendingFromTeam != myTeam && !room.handFinished) {
                            item {
                                val raiseOption: Pair<String, String>? = when (room.pendingCall) {
                                    "truco" -> "retruco" to "Retruco"
                                    "retruco" -> "vale9" to "Vale 9"
                                    "vale9" -> "partido" to "Vale Juego"
                                    "envido" -> "envido_doble" to "Envido +4"
                                    "envido_doble" -> "falta_envido" to "Falta Envido"
                                    else -> null
                                }
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = GoldBright),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            "Canto rival: ¡${room.pendingCall.uppercase()}!",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = EmeraldDeep,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = { onRespondChant(true) },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("¡Quiero!") }
                                            OutlinedButton(
                                                onClick = { onRespondChant(false) },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("No quiero", color = EmeraldDeep) }
                                        }
                                        if (raiseOption != null) {
                                            FilledTonalButton(
                                                onClick = { onRaiseChant(raiseOption.first, raiseOption.second) },
                                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("online_raise_chant_button")
                                            ) {
                                                Text("Subir apuesta: ¡${raiseOption.second}!", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Private Hand + Validated Chant Bar
                        if (myCards.isNotEmpty() && vira != null && room.status == "playing" && !isWaitingRoom) {
                            val env = TrucoEngine.evaluateEnvido(myCards, vira)
                            val fl = TrucoEngine.evaluateFlor(myCards, vira)
                            val canPlayCard = !room.handFinished && room.turnUid == currentUserId && room.pendingCall.isBlank()
                            val canChant = !room.handFinished && room.pendingCall.isBlank()

                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Tu mano privada", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            if (fl.hasFlor && room.withFlor) "${fl.type} (${fl.points})" else "Envido: ${env.points}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldFelt,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp, bottom = 2.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val handCount = myCards.size
                                        myCards.forEachIndexed { idx, card ->
                                            val fanRot = when (handCount) {
                                                3 -> listOf(-7f, 0f, 7f)[idx]
                                                2 -> listOf(-5f, 5f)[idx]
                                                else -> 0f
                                            }
                                            val arcLift = if (handCount == 3 && idx == 1) (-5).dp else 0.dp
                                            SpanishCardView(
                                                card = card,
                                                vira = vira,
                                                width = handCardW,
                                                onClick = if (canPlayCard) { { onPlayCard(card.code) } } else null,
                                                modifier = Modifier
                                                    .padding(horizontal = if (handCount == 3) 4.dp else 8.dp)
                                                    .offset(y = arcLift)
                                                    .graphicsLayer {
                                                        rotationZ = fanRot
                                                        alpha = if (canPlayCard) 1f else 0.72f
                                                    }
                                            )
                                        }
                                    }
                                }
                            }

                            // Chant bar (validated rules)
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val firstTrickFullHand = room.trickWinners.isEmpty() && myCards.size == 3
                                    if (room.withFlor && fl.hasFlor && room.florState.isBlank() && firstTrickFullHand) {
                                        item {
                                            Button(
                                                onClick = { onCallChant(if (fl.isReservada) "flor_reservada" else "flor", if (fl.isReservada) "Flor Reservada" else "Flor") },
                                                enabled = canChant,
                                                colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = EmeraldDeep),
                                                modifier = Modifier.height(48.dp)
                                            ) { Text(if (fl.isReservada) "¡Flor Res.!" else "¡Flor!") }
                                        }
                                    }
                                    if (room.envidoState.isBlank() && room.florState.isBlank() && firstTrickFullHand) {
                                        item {
                                            FilledTonalButton(
                                                onClick = { onCallChant("envido", "Envido") },
                                                enabled = canChant,
                                                modifier = Modifier.height(48.dp)
                                            ) { Text("Envido") }
                                        }
                                        item {
                                            FilledTonalButton(
                                                onClick = { onCallChant("envido_doble", "Envido y Envido") },
                                                enabled = canChant,
                                                modifier = Modifier.height(48.dp)
                                            ) { Text("Envido +4") }
                                        }
                                        item {
                                            FilledTonalButton(
                                                onClick = { onCallChant("falta_envido", "Falta Envido") },
                                                enabled = canChant,
                                                modifier = Modifier.height(48.dp)
                                            ) { Text("Falta Envido") }
                                        }
                                    }
                                    val nextCall = when (room.trucoLevel.toInt()) {
                                        0 -> "truco" to "Truco"
                                        1 -> "retruco" to "Retruco"
                                        2 -> "vale9" to "Vale 9"
                                        3 -> "partido" to "Vale Juego"
                                        else -> null
                                    }
                                    if (nextCall != null && room.trucoCallerTeam != myTeam) {
                                        item {
                                            Button(
                                                onClick = { onCallChant(nextCall.first, nextCall.second) },
                                                enabled = canChant,
                                                modifier = Modifier.height(48.dp)
                                            ) { Text("¡${nextCall.second}!") }
                                        }
                                    }
                                    if (!room.handFinished) {
                                        item {
                                            OutlinedButton(
                                                onClick = onFold,
                                                enabled = canChant,
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Al mazo")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Quick criollo reactions strip (always accessible in active room)
                        if (isFull && room.status == "playing") {
                            item {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (room.maxPlayers >= 4) {
                                        item {
                                            Surface(
                                                onClick = { showSenasSheet = true },
                                                color = EmeraldDeep,
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(1.dp, GoldBright),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .height(48.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Visibility,
                                                        contentDescription = null,
                                                        tint = GoldBright,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Señas",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = GoldBright
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    items(equippedPhrases) { phrase ->
                                        Surface(
                                            onClick = { onSendQuickReaction(phrase) },
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .height(48.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            ) {
                                                Text(
                                                    text = phrase,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Players list
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Jugadores en mesa", style = MaterialTheme.typography.titleSmall)
                                    room.playerUids.forEachIndexed { idx, pUid ->
                                        val name = room.playerNames.getOrElse(idx) { "Jugador" }
                                        val team = room.playerTeams.getOrElse(idx) { "A" }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("$name ${if (pUid == currentUserId) "(Tú)" else ""}", style = MaterialTheme.typography.bodyMedium)
                                            Text("Equipo $team", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSenasSheet && room != null && room.maxPlayers >= 4) {
        SenasBottomSheet(
            onSelectSena = { sena ->
                showSenasSheet = false
                onSendTeamSignal(sena)
            },
            onDismiss = { showSenasSheet = false }
        )
    }
}

@Composable
private fun RoomChatPanel(
    room: MultiplayerRoom,
    messages: List<ChatMessage>,
    currentUserId: String,
    draftMessage: String,
    onDraftChange: (String) -> Unit,
    onSendChat: (String, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Chat de la mesa (${room.playerNames.size}/${room.maxPlayers})", style = MaterialTheme.typography.titleMedium)

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(TrucoRulesCatalog.quickChatChips) { chipText ->
                FilledTonalButton(
                    onClick = { onSendChat(chipText, "chant") },
                    modifier = Modifier.height(48.dp)
                ) { Text(chipText) }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        "Aún no hay mensajes. ¡Saluda o canta tu jugada!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderUid == currentUserId
                    val bg = when {
                        msg.kind == "system" -> MaterialTheme.colorScheme.surfaceContainerHigh
                        msg.kind == "chant" -> GoldBright.copy(alpha = 0.25f)
                        isMine -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine && msg.kind != "system") Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.widthIn(max = 300.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                if (msg.kind != "system") {
                                    Text(
                                        msg.senderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draftMessage,
                onValueChange = onDraftChange,
                placeholder = { Text("Escribe en la mesa...") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("chat_input")
            )
            IconButton(
                onClick = {
                    if (draftMessage.isNotBlank()) {
                        onSendChat(draftMessage, "text")
                        onDraftChange("")
                    }
                },
                modifier = Modifier.testTag("chat_send_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.cd_send_message),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
