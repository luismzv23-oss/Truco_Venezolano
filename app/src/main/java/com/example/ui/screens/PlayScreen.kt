package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MultiplayerRoom
import com.example.data.UiState
import com.example.domain.SpanishCard
import com.example.domain.TrucoEngine
import com.example.domain.TrucoRulesCatalog
import com.example.monetization.CosmeticCatalog
import com.example.monetization.TableSkinConfig
import com.example.monetization.TournamentState
import com.example.monetization.TournamentTier
import com.example.ui.components.CopaCriollaCard
import com.example.ui.components.SpanishCardView
import com.example.ui.components.TableSeatData
import com.example.ui.components.TrucoTableView
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.GoldBright
import com.example.viewmodel.BotGameState

@Composable
fun PlayScreen(
    botGame: BotGameState,
    waitingRoomsState: UiState<List<MultiplayerRoom>>,
    myRoomsState: UiState<List<MultiplayerRoom>>,
    currentUserId: String,
    isGuest: Boolean,
    defaultPlayerCount: Int,
    defaultTargetScore: Int,
    defaultWithFlor: Boolean,
    soundEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    goldBalance: Int = 120,
    hasStoreReward: Boolean = false,
    isVip: Boolean = false,
    tournamentsWon: Int = 0,
    activeTournament: TournamentState? = null,
    tableSkin: TableSkinConfig = CosmeticCatalog.defaultTableSkin,
    equippedPhrases: List<String> = TrucoRulesCatalog.quickReactionChips,
    onOpenStore: () -> Unit = {},
    onOpenVip: () -> Unit = {},
    onStartTournament: (TournamentTier) -> Unit = {},
    onDismissTournament: () -> Unit = {},
    onToggleSound: () -> Unit = {},
    onPlayCard: (SpanishCard) -> Unit,
    onCallChant: (String) -> Unit,
    onRespondBotCall: (Boolean) -> Unit,
    onRaiseBotCall: (String) -> Unit = {},
    onSendBotSignal: (TrucoRulesCatalog.QuickSena) -> Unit = {},
    onSendBotReaction: (String) -> Unit = {},
    onFoldBotHand: () -> Unit,
    onNextBotHand: () -> Unit,
    onNewBotMatch: () -> Unit,
    onSaveBotMatch: () -> Unit,
    onCreateRoom: (maxPlayers: Int, targetScore: Int, withFlor: Boolean) -> Unit,
    onJoinRoom: (MultiplayerRoom) -> Unit,
    onJoinByCode: (String) -> Unit = {},
    onOpenRoom: (String) -> Unit,
    onRequestGoogleSignIn: () -> Unit,
    onOpenRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    var modeTab by remember(isGuest) { mutableIntStateOf(if (isGuest) 1 else 0) } // 0 = Online, 1 = Vs Bot
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mesa de Juego", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isVip) {
                        Surface(
                            onClick = onOpenVip,
                            color = Color(0xFF3E2210),
                            border = BorderStroke(1.dp, GoldBright),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(48.dp)
                                .padding(vertical = 8.dp)
                                .testTag("play_vip_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = "VIP Criollo activo",
                                    tint = GoldBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "VIP",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = GoldBright
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onOpenStore,
                        color = GoldBright,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .padding(vertical = 7.dp)
                            .testTag("play_store_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = "Abrir Tienda Criolla",
                                tint = EmeraldDeep,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$goldBalance",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldDeep
                            )
                            if (hasStoreReward) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFB71C1C))
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("play_mute_button")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = if (soundEnabled) "Silenciar sonidos" else "Activar sonidos"
                        )
                    }
                    IconButton(onClick = onOpenRules) {
                        Icon(
                            Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = stringResource(R.string.cd_rules_button)
                        )
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = modeTab == 0,
                    onClick = { modeTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_online_multiplayer")
                ) {
                    Text("Multijugador")
                }
                SegmentedButton(
                    selected = modeTab == 1,
                    onClick = { modeTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_vs_bot")
                ) {
                    Text("Vs Bot Criollo")
                }
            }

            if (modeTab == 0) {
                if (isGuest) {
                    GuestOnlineNoticeCard(
                        onSignInClick = onRequestGoogleSignIn,
                        onPlayBotClick = { modeTab = 1 }
                    )
                } else {
                    OnlineLobbyContent(
                        waitingRoomsState = waitingRoomsState,
                        myRoomsState = myRoomsState,
                        currentUserId = currentUserId,
                        onCreateClick = { showCreateDialog = true },
                        onJoinRoom = onJoinRoom,
                        onJoinByCode = onJoinByCode,
                        onOpenRoom = onOpenRoom
                    )
                }
            } else {
                BotTableContent(
                    state = botGame,
                    tableSkin = tableSkin,
                    equippedPhrases = equippedPhrases,
                    isVip = isVip,
                    hapticsEnabled = hapticsEnabled,
                    goldBalance = goldBalance,
                    tournamentsWon = tournamentsWon,
                    activeTournament = activeTournament,
                    onStartTournament = onStartTournament,
                    onDismissTournament = onDismissTournament,
                    onPlayCard = onPlayCard,
                    onCallChant = onCallChant,
                    onRespondBotCall = onRespondBotCall,
                    onRaiseBotCall = onRaiseBotCall,
                    onSendBotSignal = onSendBotSignal,
                    onSendBotReaction = onSendBotReaction,
                    onFoldBotHand = onFoldBotHand,
                    onNextBotHand = onNextBotHand,
                    onNewBotMatch = onNewBotMatch,
                    onSaveBotMatch = onSaveBotMatch
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateRoomDialog(
            defaultPlayers = defaultPlayerCount,
            defaultTarget = defaultTargetScore,
            defaultFlor = defaultWithFlor,
            onDismiss = { showCreateDialog = false },
            onCreate = { maxP, target, flor ->
                showCreateDialog = false
                onCreateRoom(maxP, target, flor)
            }
        )
    }
}

@Composable
private fun GuestOnlineNoticeCard(
    onSignInClick: () -> Unit,
    onPlayBotClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Rounded.Groups,
                contentDescription = null,
                tint = GoldBright,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = "Multijugador en línea",
                style = MaterialTheme.typography.titleLarge,
                color = Color(0xFFFAF5EA)
            )
            Text(
                text = "Estás jugando como invitado. Para crear o unirte a salas de 2 y 4 jugadores con chat en vivo y avisos de turno, inicia sesión con Google.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD6EDE3)
            )
            Button(
                onClick = onSignInClick,
                colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = EmeraldDeep),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("guest_online_sign_in_button")
            ) {
                Text("Iniciar sesión con Google", fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onPlayBotClick) {
                Text("Seguir jugando contra el Bot Criollo", color = GoldBright)
            }
        }
    }
}

@Composable
private fun OnlineLobbyContent(
    waitingRoomsState: UiState<List<MultiplayerRoom>>,
    myRoomsState: UiState<List<MultiplayerRoom>>,
    currentUserId: String,
    onCreateClick: () -> Unit,
    onJoinRoom: (MultiplayerRoom) -> Unit,
    onJoinByCode: (String) -> Unit,
    onOpenRoom: (String) -> Unit
) {
    var joinCode by remember { mutableStateOf("") }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_lobby_cards_1798222062219)
    } else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_lobby_cards_1798222062219,
                        contentDescription = "Cuatro cartas españolas en mesa verde",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Salas en línea",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFFFAF5EA)
                        )
                        Text(
                            text = "2 o 4 jugadores con chat integrado y avisos cuando sea tu turno.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6EDE3)
                        )
                        Button(
                            onClick = onCreateClick,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = EmeraldDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp).testTag("create_room_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Crear sala", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Join by WhatsApp / room code bar
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().take(10) },
                        label = { Text("Código de mesa (ej: TR1234)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("join_code_input")
                    )
                    Button(
                        onClick = {
                            if (joinCode.isNotBlank()) {
                                onJoinByCode(joinCode)
                            }
                        },
                        enabled = joinCode.trim().length >= 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(52.dp).testTag("join_code_button")
                    ) {
                        Text("Entrar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // My Active Rooms
        item {
            Text("Mis salas activas", style = MaterialTheme.typography.titleMedium)
        }
        when (myRoomsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
            is UiState.Error -> item {
                Text(myRoomsState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            is UiState.Success -> {
                val active = myRoomsState.data.filter { it.status != "finished" }
                if (active.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Aún no tienes partidas en curso. Crea una sala o únete a una abierta.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(active, key = { it.id }) { room ->
                        RoomListCard(
                            room = room,
                            isMember = true,
                            isMyTurn = room.status == "playing" && room.turnUid == currentUserId,
                            onAction = { onOpenRoom(room.id) }
                        )
                    }
                }
            }
        }

        // Waiting Lobby
        item {
            Text("Salas abiertas", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
        }
        when (waitingRoomsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
            is UiState.Error -> item {
                Text(waitingRoomsState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            is UiState.Success -> {
                val open = waitingRoomsState.data.filter { currentUserId !in it.playerUids }
                if (open.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "No hay salas esperando rivales ahora mismo. ¡Crea la tuya o practica contra el Bot Criollo!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(open, key = { "open_${it.id}" }) { room ->
                        RoomListCard(
                            room = room,
                            isMember = false,
                            isMyTurn = false,
                            onAction = { onJoinRoom(room) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomListCard(
    room: MultiplayerRoom,
    isMember: Boolean,
    isMyTurn: Boolean,
    onAction: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Mesa ${room.roomCode}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (isMyTurn) {
                        Surface(color = GoldBright, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                "TU TURNO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    "${room.playerUids.size}/${room.maxPlayers} jugadores · Meta ${room.targetScore}${if (room.withFlor) " · Con Flor" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    room.lastEvent,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldFelt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isMember) "Entrar" else "Unirse")
            }
        }
    }
}

@Composable
private fun BotTableContent(
    state: BotGameState,
    tableSkin: TableSkinConfig,
    equippedPhrases: List<String>,
    isVip: Boolean,
    hapticsEnabled: Boolean,
    goldBalance: Int,
    tournamentsWon: Int,
    activeTournament: TournamentState?,
    onStartTournament: (TournamentTier) -> Unit,
    onDismissTournament: () -> Unit,
    onPlayCard: (SpanishCard) -> Unit,
    onCallChant: (String) -> Unit,
    onRespondBotCall: (Boolean) -> Unit,
    onRaiseBotCall: (String) -> Unit,
    onSendBotSignal: (TrucoRulesCatalog.QuickSena) -> Unit,
    onSendBotReaction: (String) -> Unit,
    onFoldBotHand: () -> Unit,
    onNextBotHand: () -> Unit,
    onNewBotMatch: () -> Unit,
    onSaveBotMatch: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val envidoRes = remember(state.userHand, state.vira) {
        TrucoEngine.evaluateEnvido(state.userHand, state.vira)
    }
    val florRes = remember(state.userHand, state.vira) {
        TrucoEngine.evaluateFlor(state.userHand, state.vira)
    }
    val isPairs = state.playerCount == 4
    val botDisplayName = if (activeTournament?.isActive == true && !isPairs) {
        activeTournament.currentOpponentName
    } else {
        "Bot Criollo"
    }
    var showSenasSheet by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxHeight < 650.dp
        val isVeryCompact = maxHeight < 540.dp
        val handCardW = when {
            isVeryCompact -> 54.dp
            isPairs && isCompact -> 58.dp
            isCompact -> 64.dp
            else -> 74.dp
        }
        val sectionGap = if (isCompact) 5.dp else 8.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(sectionGap),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            // Compact Scoreboard strip
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = if (isCompact) 5.dp else 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                if (isPairs) "Nosotros (Eq. A)" else "Tú",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright
                            )
                            Text(
                                "${state.scoreA} / ${state.targetScore}",
                                style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Mano #${state.handNumber}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD6EDE3))
                            Text(
                                TrucoEngine.trucoCallLabel(state.trucoLevel),
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                if (isPairs) "Ellos (Eq. B)" else "Bot Criollo",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFB4AB)
                            )
                            Text(
                                "${state.scoreB} / ${state.targetScore}",
                                style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Realistic Truco Table (Wood rail + emerald baize felt + 2P or 4P cross-seated)
            item {
                val wonA = remember(state.trickWinners) {
                    state.trickWinners.mapIndexedNotNull { idx, w -> if (w == "A") idx else null }.toSet()
                }
                val wonB = remember(state.trickWinners) {
                    state.trickWinners.mapIndexedNotNull { idx, w -> if (w == "B") idx else null }.toSet()
                }
                val seatPlayed: (Int) -> List<SpanishCard> = { seat ->
                    state.playedBySeat.getOrNull(seat).orEmpty()
                }
                val seatRemaining: (Int) -> Int = { seat ->
                    state.hands.getOrNull(seat)?.size ?: 0
                }

                val bubbleFor: (Int) -> com.example.viewmodel.SeatBubble? = { seat ->
                    state.seatBubbles[seat]
                }

                val bottomSeat = TableSeatData(
                    name = "Tú",
                    team = "A",
                    isYou = true,
                    isTurn = !state.handFinished && state.turnSeat == 0 && state.pendingCall.isBlank(),
                    isMano = state.manoSeat == 0,
                    isVip = isVip,
                    cardsRemaining = state.userHand.size,
                    playedCards = seatPlayed(0),
                    wonTrickIndices = wonA,
                    floatingBubble = bubbleFor(0)?.text,
                    isSignalBubble = bubbleFor(0)?.isSignal == true
                )
                val topSeat = if (isPairs) {
                    TableSeatData(
                        name = "Compa Criollo",
                        team = "A",
                        isTurn = !state.handFinished && state.turnSeat == 2 && state.pendingCall.isBlank(),
                        isMano = state.manoSeat == 2,
                        cardsRemaining = seatRemaining(2),
                        playedCards = seatPlayed(2),
                        wonTrickIndices = wonA,
                        floatingBubble = bubbleFor(2)?.text,
                        isSignalBubble = bubbleFor(2)?.isSignal == true
                    )
                } else {
                    TableSeatData(
                        name = botDisplayName,
                        team = "B",
                        isTurn = !state.handFinished && state.turnSeat == 1 && state.pendingCall.isBlank(),
                        isMano = state.manoSeat == 1,
                        cardsRemaining = seatRemaining(1),
                        playedCards = seatPlayed(1),
                        wonTrickIndices = wonB,
                        floatingBubble = bubbleFor(1)?.text,
                        isSignalBubble = bubbleFor(1)?.isSignal == true
                    )
                }
                val rightSeat = if (isPairs) {
                    TableSeatData(
                        name = "Rival Der",
                        team = "B",
                        isTurn = !state.handFinished && state.turnSeat == 1 && state.pendingCall.isBlank(),
                        isMano = state.manoSeat == 1,
                        cardsRemaining = seatRemaining(1),
                        playedCards = seatPlayed(1),
                        wonTrickIndices = wonB,
                        floatingBubble = bubbleFor(1)?.text,
                        isSignalBubble = bubbleFor(1)?.isSignal == true
                    )
                } else null
                val leftSeat = if (isPairs) {
                    TableSeatData(
                        name = "Rival Izq",
                        team = "B",
                        isTurn = !state.handFinished && state.turnSeat == 3 && state.pendingCall.isBlank(),
                        isMano = state.manoSeat == 3,
                        cardsRemaining = seatRemaining(3),
                        playedCards = seatPlayed(3),
                        wonTrickIndices = wonB,
                        floatingBubble = bubbleFor(3)?.text,
                        isSignalBubble = bubbleFor(3)?.isSignal == true
                    )
                } else null

                val statusText = when {
                    state.handFinished -> "Mano lista"
                    state.pendingCall.isNotBlank() -> "¡${state.pendingCall.uppercase()}!"
                    state.turnSeat == 0 -> if (isPairs) "Tu turno" else "Tu turno — toca una carta"
                    isPairs -> when (state.turnSeat) {
                        1 -> "Rival Der..."
                        2 -> "Compa..."
                        else -> "Rival Izq..."
                    }
                    else -> "Turno del Bot..."
                }

                TrucoTableView(
                    vira = state.vira,
                    bottomSeat = bottomSeat,
                    topSeat = topSeat,
                    leftSeat = leftSeat,
                    rightSeat = rightSeat,
                    myTeam = "A",
                    trickWinners = state.trickWinners,
                    statusText = statusText,
                    scoreA = state.scoreA,
                    scoreB = state.scoreB,
                    targetScore = state.targetScore,
                    isCompact = isCompact,
                    tableSkin = tableSkin
                )
            }

            // Pending Bot Chant Response (supports Quiero, No quiero & Counter-raise!)
            if (state.pendingCall.isNotBlank() && state.pendingFrom == "B") {
                item {
                    val raiseOption: Pair<String, String>? = when (state.pendingCall) {
                        "truco" -> "retruco" to "¡Retruco!"
                        "retruco" -> "vale9" to "¡Vale 9!"
                        "vale9" -> "partido" to "¡Vale Juego!"
                        "envido" -> "envido_doble" to "Envido +4"
                        "envido_doble" -> "falta_envido" to "Falta Envido"
                        else -> null
                    }
                    val callTitle = when (state.pendingCall) {
                        "envido_doble" -> "ENVIDO Y ENVIDO"
                        "falta_envido" -> "FALTA ENVIDO"
                        "vale9" -> "VALE NUEVE"
                        "partido" -> "VALE JUEGO"
                        else -> state.pendingCall.uppercase()
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = GoldBright),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "${state.pendingCallerName.ifBlank { "Rival" }} cantó: ¡$callTitle!",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (state.pendingCall == "flor") {
                                    if (florRes.hasFlor) {
                                        Button(
                                            onClick = { onRespondBotCall(true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) { Text("¡Contraflor!") }
                                    }
                                    OutlinedButton(
                                        onClick = { onRespondBotCall(false) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Anotar Flor", color = EmeraldDeep) }
                                } else {
                                    Button(
                                        onClick = { onRespondBotCall(true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("¡Quiero!", maxLines = 1) }
                                    OutlinedButton(
                                        onClick = { onRespondBotCall(false) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("No quiero", color = EmeraldDeep, maxLines = 1) }
                                }
                            }
                            if (raiseOption != null) {
                                FilledTonalButton(
                                    onClick = { onRaiseBotCall(raiseOption.first) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Subir apuesta: ${raiseOption.second}", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Hand finished or Winner
            if (state.winnerTeam != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = GoldBright),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                when {
                                    state.winnerTeam == "A" && isPairs -> "¡Su pareja ganó la partida!"
                                    state.winnerTeam == "A" -> "¡Ganaste la partida!"
                                    isPairs -> "La pareja rival ganó la partida"
                                    else -> "Bot Criollo ganó la partida"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onSaveBotMatch,
                                    enabled = !state.savedToCloud,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (state.savedToCloud) "Guardada" else "Guardar")
                                }
                                OutlinedButton(
                                    onClick = onNewBotMatch,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Revancha", color = EmeraldDeep)
                                }
                            }
                        }
                    }
                }
            } else if (state.handFinished) {
                item {
                    Button(
                        onClick = onNextBotHand,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("next_bot_hand_button")
                    ) {
                        Text("Repartir siguiente mano")
                    }
                }
            } else {
                // User hand & helper readout
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tus cartas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            val infoText = if (florRes.hasFlor && state.withFlor) {
                                "${florRes.type} (${florRes.points})"
                            } else {
                                "Envido: ${envidoRes.points}"
                            }
                            Surface(
                                color = if (florRes.hasFlor) GoldBright.copy(alpha = 0.25f) else MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    infoText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val handCount = state.userHand.size
                            state.userHand.forEachIndexed { idx, card ->
                                val fanRot = when (handCount) {
                                    3 -> listOf(-7f, 0f, 7f)[idx]
                                    2 -> listOf(-5f, 5f)[idx]
                                    else -> 0f
                                }
                                val arcLift = if (handCount == 3 && idx == 1) (-5).dp else 0.dp
                                val dealProgress = remember(state.handNumber, card.code) { Animatable(0f) }
                                LaunchedEffect(state.handNumber, card.code) {
                                    dealProgress.snapTo(0f)
                                    kotlinx.coroutines.delay(idx * 55L)
                                    dealProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                                val interactionSource = remember(card.code) { MutableInteractionSource() }
                                val isPressed by interactionSource.collectIsPressedAsState()
                                val liftOffset by animateDpAsState(
                                    targetValue = if (isPressed) (-10).dp else 0.dp,
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                    label = "card_lift_${card.code}"
                                )
                                SpanishCardView(
                                    card = card,
                                    vira = state.vira,
                                    selected = isPressed,
                                    width = handCardW,
                                    interactionSource = interactionSource,
                                    onClick = {
                                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPlayCard(card)
                                    },
                                    modifier = Modifier
                                        .padding(horizontal = if (handCount == 3) 4.dp else 8.dp)
                                        .offset(y = arcLift + liftOffset)
                                        .graphicsLayer {
                                            val p = dealProgress.value
                                            alpha = p.coerceIn(0f, 1f)
                                            translationY = (1f - p) * 56f
                                            scaleX = 0.85f + 0.15f * p + if (isPressed) 0.04f else 0f
                                            scaleY = 0.85f + 0.15f * p + if (isPressed) 0.04f else 0f
                                            rotationZ = fanRot * p
                                        }
                                )
                            }
                        }
                    }
                }

            // Chant Buttons
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.withFlor && florRes.hasFlor && !state.florDone) {
                        item {
                            Button(
                                onClick = { onCallChant("flor") },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = EmeraldDeep),
                                modifier = Modifier.height(48.dp)
                            ) { Text("¡Flor!", fontWeight = FontWeight.Bold) }
                        }
                    }
                    if (!state.envidoDone && !state.florDone && state.trickWinners.isEmpty() && state.userHand.size == 3) {
                        item {
                            FilledTonalButton(onClick = { onCallChant("envido") }, modifier = Modifier.height(48.dp)) { Text("Envido") }
                        }
                        item {
                            FilledTonalButton(onClick = { onCallChant("envido_doble") }, modifier = Modifier.height(48.dp)) { Text("Envido +4") }
                        }
                        item {
                            FilledTonalButton(onClick = { onCallChant("falta_envido") }, modifier = Modifier.height(48.dp)) { Text("Falta Envido") }
                        }
                    }
                    val nextTrucoKey = when (state.trucoLevel) {
                        0 -> "truco" to "Truco"
                        1 -> "retruco" to "Retruco"
                        2 -> "vale9" to "Vale 9"
                        3 -> "partido" to "Vale Juego"
                        else -> null
                    }
                    if (nextTrucoKey != null && state.trucoOwner != "A") {
                        item {
                            Button(
                                onClick = { onCallChant(nextTrucoKey.first) },
                                modifier = Modifier.height(48.dp)
                            ) { Text("¡${nextTrucoKey.second}!") }
                        }
                    }
                    item {
                        OutlinedButton(onClick = onFoldBotHand, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Al mazo")
                        }
                    }
                }
            }

            // Señas privadas (2 vs 2) + reacciones criollas rápidas con los bots
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isPairs) {
                        item {
                            Surface(
                                onClick = { showSenasSheet = true },
                                color = EmeraldDeep,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, GoldBright),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(48.dp)
                                    .testTag("bot_senas_button")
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
                            onClick = { onSendBotReaction(phrase) },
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

            // Collapsible Copa Criolla tournament card (kept below controls so it never blocks the table)
            item {
                Spacer(Modifier.height(4.dp))
                CopaCriollaCard(
                    gold = goldBalance,
                    tournamentsWon = tournamentsWon,
                    activeTournament = activeTournament,
                    onStartTournament = onStartTournament,
                    onDismissTournament = onDismissTournament
                )
            }
        }
    }

    if (showSenasSheet && isPairs) {
        SenasBottomSheet(
            onSelectSena = { sena ->
                showSenasSheet = false
                onSendBotSignal(sena)
            },
            onDismiss = { showSenasSheet = false }
        )
    }
}

@Composable
private fun CreateRoomDialog(
    defaultPlayers: Int,
    defaultTarget: Int,
    defaultFlor: Boolean,
    onDismiss: () -> Unit,
    onCreate: (Int, Int, Boolean) -> Unit
) {
    var maxPlayers by remember { mutableIntStateOf(defaultPlayers) }
    var target by remember { mutableIntStateOf(defaultTarget) }
    var withFlor by remember { mutableStateOf(defaultFlor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear sala en línea") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Número de jugadores", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = maxPlayers == 2, onClick = { maxPlayers = 2 }, label = { Text("2 jugadores") })
                    FilterChip(selected = maxPlayers == 4, onClick = { maxPlayers = 4 }, label = { Text("4 (parejas)") })
                }
                Text("Meta de piedras", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = target == 24, onClick = { target = 24 }, label = { Text("24 piedras") })
                    FilterChip(selected = target == 12, onClick = { target = 12 }, label = { Text("12 piedras") })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Regla con Flor")
                    Switch(checked = withFlor, onCheckedChange = { withFlor = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(maxPlayers, target, withFlor) },
                modifier = Modifier.testTag("confirm_create_room")
            ) { Text("Crear sala") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
