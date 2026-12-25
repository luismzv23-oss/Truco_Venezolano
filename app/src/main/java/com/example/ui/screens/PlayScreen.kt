package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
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
import com.example.ui.components.CardBackView
import com.example.ui.components.SpanishCardView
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
    onPlayCard: (SpanishCard) -> Unit,
    onCallChant: (String) -> Unit,
    onRespondBotCall: (Boolean) -> Unit,
    onFoldBotHand: () -> Unit,
    onNextBotHand: () -> Unit,
    onNewBotMatch: () -> Unit,
    onSaveBotMatch: () -> Unit,
    onCreateRoom: (maxPlayers: Int, targetScore: Int, withFlor: Boolean) -> Unit,
    onJoinRoom: (MultiplayerRoom) -> Unit,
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
                IconButton(onClick = onOpenRules) {
                    Icon(
                        Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = stringResource(R.string.cd_rules_button)
                    )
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
                        onOpenRoom = onOpenRoom
                    )
                }
            } else {
                BotTableContent(
                    state = botGame,
                    onPlayCard = onPlayCard,
                    onCallChant = onCallChant,
                    onRespondBotCall = onRespondBotCall,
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
    onOpenRoom: (String) -> Unit
) {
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
    onPlayCard: (SpanishCard) -> Unit,
    onCallChant: (String) -> Unit,
    onRespondBotCall: (Boolean) -> Unit,
    onFoldBotHand: () -> Unit,
    onNextBotHand: () -> Unit,
    onNewBotMatch: () -> Unit,
    onSaveBotMatch: () -> Unit
) {
    val envidoRes = remember(state.userHand, state.vira) {
        TrucoEngine.evaluateEnvido(state.userHand, state.vira)
    }
    val florRes = remember(state.userHand, state.vira) {
        TrucoEngine.evaluateFlor(state.userHand, state.vira)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxHeight < 610.dp
        val isVeryCompact = maxHeight < 520.dp
        val tableCardW = when {
            isVeryCompact -> 40.dp
            isCompact -> 45.dp
            else -> 54.dp
        }
        val viraCardW = when {
            isVeryCompact -> 38.dp
            isCompact -> 43.dp
            else -> 52.dp
        }
        val handCardW = when {
            isVeryCompact -> 58.dp
            isCompact -> 66.dp
            else -> 78.dp
        }
        val backCardW = if (isCompact) 16.dp else 20.dp
        val sectionGap = if (isCompact) 6.dp else 10.dp
        val feltPadV = if (isCompact) 8.dp else 12.dp
        val zonePadV = if (isCompact) 6.dp else 8.dp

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
                            .padding(horizontal = 12.dp, vertical = if (isCompact) 6.dp else 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Tú", style = MaterialTheme.typography.labelSmall, color = GoldBright)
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
                            Text("Bot Criollo", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFB4AB))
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

            // Card Table Area
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(EmeraldFelt, EmeraldDeep)
                            )
                        )
                        .padding(horizontal = 10.dp, vertical = feltPadV)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)
                    ) {
                        val botPlayedCards = state.playedTricks.mapNotNull { it.second } + listOfNotNull(state.botPlayedCard)
                        val userPlayedCards = state.playedTricks.mapNotNull { it.first } + listOfNotNull(state.userPlayedCard)

                        // Bot zone: remaining face-down hand + Bot's own face-up played cards
                        Surface(
                            color = Color(0x22000000),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = zonePadV),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Bot Criollo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFFB4AB),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        state.botHand.forEach { _ ->
                                            CardBackView(width = backCardW)
                                        }
                                        if (state.botHand.isEmpty()) {
                                            Text(
                                                "0 en mano",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFD6EDE3)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (botPlayedCards.isEmpty()) {
                                        Text(
                                            "Sin cartas jugadas",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0x99D6EDE3),
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    } else {
                                        botPlayedCards.forEachIndexed { idx, card ->
                                            val won = state.trickWinners.getOrNull(idx) == "B"
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                SpanishCardView(card = card, vira = state.vira, width = tableCardW)
                                                Text(
                                                    "${idx + 1}ª${if (won) " ✓" else ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (won) GoldBright else Color(0xFFD6EDE3),
                                                    fontWeight = if (won) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Center strip: La Vira + Turn & Baza summary
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                SpanishCardView(card = state.vira, isVira = true, width = viraCardW)
                                Text("Vira", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    color = Color(0x2EFFFFFF),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = when {
                                            state.handFinished -> "Mano finalizada"
                                            state.isUserTurn -> "Tu turno — toca una carta"
                                            else -> "Turno del Bot..."
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (state.trickWinners.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        state.trickWinners.forEachIndexed { idx, w ->
                                            val txt = when (w) {
                                                "A" -> "B${idx + 1}: Tú"
                                                "B" -> "B${idx + 1}: Bot"
                                                else -> "B${idx + 1}: P"
                                            }
                                            Surface(color = Color(0x33FFFFFF), shape = RoundedCornerShape(999.dp)) {
                                                Text(
                                                    txt,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (w == "A") GoldBright else Color.White,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // User zone: User's own face-up played cards
                        Surface(
                            color = Color(0x22000000),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = zonePadV),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "Tus cartas en mesa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (userPlayedCards.isEmpty()) {
                                        Text(
                                            "Tus cartas volteadas aparecerán aquí",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0x99D6EDE3),
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    } else {
                                        userPlayedCards.forEachIndexed { idx, card ->
                                            val won = state.trickWinners.getOrNull(idx) == "A"
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                SpanishCardView(card = card, vira = state.vira, width = tableCardW)
                                                Text(
                                                    "${idx + 1}ª${if (won) " ✓" else ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (won) GoldBright else Color(0xFFD6EDE3),
                                                    fontWeight = if (won) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pending Bot Chant Response
            if (state.pendingCall.isNotBlank() && state.pendingFrom == "B") {
                item {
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
                                "Bot Criollo cantó: ¡${state.pendingCall.uppercase()}!",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onRespondBotCall(true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("¡Quiero!") }
                                OutlinedButton(
                                    onClick = { onRespondBotCall(false) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("No quiero", color = EmeraldDeep) }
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
                                if (state.winnerTeam == "A") "¡Ganaste la partida!" else "Bot Criollo ganó la partida",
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            state.userHand.forEach { card ->
                                SpanishCardView(
                                    card = card,
                                    vira = state.vira,
                                    width = handCardW,
                                    onClick = { onPlayCard(card) }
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
        }

            // Event log
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Últimas jugadas", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        state.log.take(4).forEach { line ->
                            Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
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
