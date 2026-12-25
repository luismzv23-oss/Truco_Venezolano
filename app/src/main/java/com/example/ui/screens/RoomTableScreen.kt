package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.MultiplayerRoom
import com.example.data.PlayerHand
import com.example.domain.SpanishCard
import com.example.domain.TrucoEngine
import com.example.domain.TrucoRulesCatalog
import com.example.ui.components.SpanishCardView
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.GoldBright

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomTableScreen(
    room: MultiplayerRoom?,
    myHand: PlayerHand?,
    messages: List<ChatMessage>,
    currentUserId: String,
    onDealHand: () -> Unit,
    onPlayCard: (String) -> Unit,
    onCallChant: (callKey: String, label: String) -> Unit,
    onRespondChant: (Boolean) -> Unit,
    onFold: () -> Unit,
    onSendChat: (String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var showChat by remember { mutableStateOf(false) }
    var draftMessage by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(room?.let { "Mesa ${it.roomCode}" } ?: "Sala en línea")
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Salir de la sala")
                }
            },
            actions = {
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
        val isMyTurn = room.status == "playing" && room.turnUid == currentUserId
        val isHost = room.hostUid == currentUserId
        val vira = SpanishCard.fromCode(room.viraCode)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            if (showChat) {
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
                            onValueChange = { draftMessage = it },
                            placeholder = { Text("Escribe en la mesa...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("chat_input")
                        )
                        IconButton(
                            onClick = {
                                if (draftMessage.isNotBlank()) {
                                    onSendChat(draftMessage, "text")
                                    draftMessage = ""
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
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Turn alert chip
                    if (isMyTurn) {
                        item {
                            Surface(color = GoldBright, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = EmeraldDeep)
                                    Text(
                                        if (room.pendingCall.isNotBlank()) "¡Responde el canto de ${room.pendingCall.uppercase()}!"
                                        else "¡Es tu turno de jugar!",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.Bold
                                    )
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
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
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

                    // Felt table
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.radialGradient(listOf(EmeraldFelt, EmeraldDeep)))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    room.lastEvent,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldBright
                                )
                                if (vira != null) {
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
                                    val otherPlayerIndices = room.playerUids.indices.filter { room.playerUids[it] != currentUserId }

                                    // Other players' zones (works for 2 and 4 players)
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        otherPlayerIndices.forEach { pIdx ->
                                            val pUid = room.playerUids[pIdx]
                                            val pName = room.playerNames.getOrElse(pIdx) { "Jugador" }
                                            val pTeam = room.playerTeams.getOrElse(pIdx) { "B" }
                                            val pCards = cardsByPlayer[pUid].orEmpty()
                                            val isTurnNow = room.turnUid == pUid && room.status == "playing"
                                            Surface(
                                                color = Color(0x22000000),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            "$pName (Eq. $pTeam)",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (pTeam == "A") GoldBright else Color(0xFFFFB4AB),
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        if (isTurnNow) {
                                                            Text(
                                                                "Su turno",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = GoldBright
                                                            )
                                                        }
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        if (pCards.isEmpty()) {
                                                            Text(
                                                                "Sin cartas jugadas",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = Color(0x99D6EDE3)
                                                            )
                                                        } else {
                                                            pCards.forEachIndexed { cIdx, c ->
                                                                val won = room.trickWinners.getOrNull(cIdx) == pTeam
                                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                                    SpanishCardView(card = c, vira = vira, width = 44.dp)
                                                                    Text(
                                                                        "${cIdx + 1}ª${if (won) " ✓" else ""}",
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

                                    // Center strip: La Vira + Baza results
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            SpanishCardView(card = vira, isVira = true, width = 44.dp)
                                            Text("La Vira", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                "Perico: ${TrucoEngine.pericoCard(vira).rankLabel} · Perica: ${TrucoEngine.pericaCard(vira).rankLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFD6EDE3)
                                            )
                                            if (room.trickWinners.isNotEmpty()) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    room.trickWinners.forEachIndexed { idx, w ->
                                                        val label = when (w) {
                                                            "A" -> "B${idx + 1}: Eq. A"
                                                            "B" -> "B${idx + 1}: Eq. B"
                                                            else -> "B${idx + 1}: P"
                                                        }
                                                        Surface(color = Color(0x33FFFFFF), shape = RoundedCornerShape(999.dp)) {
                                                            Text(
                                                                label,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color.White,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Local player's own played-cards zone
                                    val myPlayedCards = cardsByPlayer[currentUserId].orEmpty()
                                    Surface(
                                        color = Color(0x22000000),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                "Tus cartas en mesa (Eq. $myTeam)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldBright,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (myPlayedCards.isEmpty()) {
                                                    Text(
                                                        "Tus cartas volteadas aparecerán aquí",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color(0x99D6EDE3)
                                                    )
                                                } else {
                                                    myPlayedCards.forEachIndexed { cIdx, c ->
                                                        val won = room.trickWinners.getOrNull(cIdx) == myTeam
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            SpanishCardView(card = c, vira = vira, width = 44.dp)
                                                            Text(
                                                                "${cIdx + 1}ª${if (won) " ✓" else ""}",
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
                                } else {
                                    Text(
                                        if (room.playerUids.size < 2) "Esperando a otro jugador para comenzar..."
                                        else "Pulsa Repartir Mano para iniciar.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(vertical = 24.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Host Deal control
                    if (room.status != "finished" && room.playerUids.size >= 2 && (vira == null || myHand?.cards.isNullOrEmpty())) {
                        if (isHost) {
                            item {
                                Button(
                                    onClick = onDealHand,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("online_deal_button")
                                ) { Text("Repartir nueva mano") }
                            }
                        }
                    }

                    // Pending Chant response
                    if (room.pendingCall.isNotBlank() && room.pendingFromTeam != myTeam) {
                        item {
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
                                }
                            }
                        }
                    }

                    // Private Hand
                    val myCards = myHand?.cards?.mapNotNull { SpanishCard.fromCode(it) } ?: emptyList()
                    if (myCards.isNotEmpty() && vira != null && room.status == "playing") {
                        item {
                            val env = TrucoEngine.evaluateEnvido(myCards, vira)
                            val fl = TrucoEngine.evaluateFlor(myCards, vira)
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
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    myCards.forEach { card ->
                                        SpanishCardView(
                                            card = card,
                                            vira = vira,
                                            width = 70.dp,
                                            onClick = { onPlayCard(card.code) }
                                        )
                                    }
                                }
                            }
                        }

                        // Chant bar
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (room.withFlor && room.florState.isBlank()) {
                                    item {
                                        Button(
                                            onClick = { onCallChant("flor", "Flor") },
                                            colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = EmeraldDeep),
                                            modifier = Modifier.height(48.dp)
                                        ) { Text("¡Flor!") }
                                    }
                                }
                                if (room.envidoState.isBlank()) {
                                    item {
                                        FilledTonalButton(onClick = { onCallChant("envido", "Envido") }, modifier = Modifier.height(48.dp)) { Text("Envido") }
                                    }
                                    item {
                                        FilledTonalButton(onClick = { onCallChant("envido_doble", "Envido y Envido") }, modifier = Modifier.height(48.dp)) { Text("Envido +4") }
                                    }
                                    item {
                                        FilledTonalButton(onClick = { onCallChant("falta_envido", "Falta Envido") }, modifier = Modifier.height(48.dp)) { Text("Falta Envido") }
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
                                            modifier = Modifier.height(48.dp)
                                        ) { Text("¡${nextCall.second}!") }
                                    }
                                }
                                item {
                                    OutlinedButton(onClick = onFold, modifier = Modifier.height(48.dp)) {
                                        Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Al mazo")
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
