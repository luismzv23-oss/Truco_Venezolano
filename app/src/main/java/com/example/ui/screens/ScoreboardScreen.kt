package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.components.PiedrasBoard
import com.example.ui.theme.CrimsonSuit
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.GoldBright
import com.example.viewmodel.ScoreCategory
import com.example.viewmodel.ScoreboardState

@Composable
fun ScoreboardScreen(
    state: ScoreboardState,
    hapticsEnabled: Boolean,
    onAddPoints: (team: String, points: Int, category: ScoreCategory, label: String) -> Unit,
    onAddFaltaEnvido: (team: String) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onSaveMatch: () -> Unit,
    onUpdateConfig: (Int, Int, Boolean, String, String, List<String>, List<String>) -> Unit,
    onOpenRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showConfigDialog by remember { mutableStateOf(false) }

    fun tapHaptic() {
        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_table_1798222061864)
    } else null

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2.2f)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_table_1798222061864,
                        contentDescription = "Mesa venezolana de truco con cartas y piedras",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x33082419), Color(0xCC061E15))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = Color(0x99082419),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            IconButton(
                                onClick = onOpenRules,
                                modifier = Modifier.testTag("open_rules_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = stringResource(R.string.cd_rules_button),
                                    tint = GoldBright
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Truco Criollo",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFFAF5EA)
                        )
                        Text(
                            text = "${state.playerCount} jugadores · Meta ${state.targetScore} piedras${if (state.withFlor) " · Con Flor" else " · Sin Flor"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldBright
                        )
                    }
                }
            }

            // Quick Actions Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { showConfigDialog = true },
                        modifier = Modifier.weight(1f).testTag("edit_table_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mesa", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            tapHaptic()
                            onUndo()
                        },
                        enabled = state.events.isNotEmpty(),
                        modifier = Modifier.weight(1f).testTag("undo_score_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Deshacer", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            tapHaptic()
                            onReset()
                        },
                        modifier = Modifier.testTag("reset_score_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.cd_reset_button), modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Winner Banner
            item {
                AnimatedVisibility(visible = state.winnerTeam != null) {
                    val winName = if (state.winnerTeam == "A") state.teamAName else state.teamBName
                    Card(
                        colors = CardDefaults.cardColors(containerColor = GoldBright),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(28.dp))
                                Column {
                                    Text(
                                        text = "¡Victoria de $winName!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${state.scoreA} – ${state.scoreB} piedras",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldDeep.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Button(
                                onClick = onSaveMatch,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                                modifier = Modifier.testTag("save_winner_match_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.savedMatchId != null) "Guardada" else "Guardar")
                            }
                        }
                    }
                }
            }

            // Team A Score Card
            item {
                TeamScoreCard(
                    teamName = state.teamAName,
                    players = state.teamAPlayers,
                    score = state.scoreA,
                    targetScore = state.targetScore,
                    accentColor = EmeraldFelt,
                    withFlor = state.withFlor,
                    trucoPts = state.trucoPointsA,
                    envidoPts = state.envidoPointsA,
                    florPts = state.florPointsA,
                    onAdjust = { delta ->
                        tapHaptic()
                        onAddPoints("A", delta, ScoreCategory.MANUAL, if (delta > 0) "+1 piedra" else "-1 piedra")
                    },
                    onChant = { pts, cat, lbl ->
                        tapHaptic()
                        onAddPoints("A", pts, cat, lbl)
                    },
                    onFaltaEnvido = {
                        tapHaptic()
                        onAddFaltaEnvido("A")
                    },
                    tagPrefix = "team_a"
                )
            }

            // Team B Score Card
            item {
                TeamScoreCard(
                    teamName = state.teamBName,
                    players = state.teamBPlayers,
                    score = state.scoreB,
                    targetScore = state.targetScore,
                    accentColor = CrimsonSuit,
                    withFlor = state.withFlor,
                    trucoPts = state.trucoPointsB,
                    envidoPts = state.envidoPointsB,
                    florPts = state.florPointsB,
                    onAdjust = { delta ->
                        tapHaptic()
                        onAddPoints("B", delta, ScoreCategory.MANUAL, if (delta > 0) "+1 piedra" else "-1 piedra")
                    },
                    onChant = { pts, cat, lbl ->
                        tapHaptic()
                        onAddPoints("B", pts, cat, lbl)
                    },
                    onFaltaEnvido = {
                        tapHaptic()
                        onAddFaltaEnvido("B")
                    },
                    tagPrefix = "team_b"
                )
            }

            // Save button even mid-match
            if (state.winnerTeam == null && (state.scoreA > 0 || state.scoreB > 0)) {
                item {
                    Button(
                        onClick = onSaveMatch,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_match_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Guardar partida en historial")
                    }
                }
            }

            // Hand log
            if (state.events.isNotEmpty()) {
                item {
                    Text(
                        text = "Registro de la partida (${state.events.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(state.events.reversed().take(12)) { ev ->
                    val teamLabel = if (ev.team == "A") state.teamAName else state.teamBName
                    val badgeColor = if (ev.team == "A") EmeraldFelt else CrimsonSuit
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(badgeColor)
                                )
                                Text(
                                    text = "$teamLabel · ${ev.label}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Text(
                                text = if (ev.points > 0) "+${ev.points}" else ev.points.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showConfigDialog) {
        TableConfigDialog(
            state = state,
            onDismiss = { showConfigDialog = false },
            onSave = { count, target, flor, nA, nB, pA, pB ->
                onUpdateConfig(count, target, flor, nA, nB, pA, pB)
                showConfigDialog = false
            }
        )
    }
}

@Composable
private fun TeamScoreCard(
    teamName: String,
    players: List<String>,
    score: Int,
    targetScore: Int,
    accentColor: Color,
    withFlor: Boolean,
    trucoPts: Int,
    envidoPts: Int,
    florPts: Int,
    onAdjust: (Int) -> Unit,
    onChant: (Int, ScoreCategory, String) -> Unit,
    onFaltaEnvido: () -> Unit,
    tagPrefix: String
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = teamName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = players.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onAdjust(-1) },
                        modifier = Modifier.testTag("${tagPrefix}_minus")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Restar 1 piedra a $teamName")
                    }
                    Text(
                        text = "$score",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    IconButton(
                        onClick = { onAdjust(1) },
                        modifier = Modifier.testTag("${tagPrefix}_plus")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Sumar 1 piedra a $teamName", tint = accentColor)
                    }
                }
            }

            PiedrasBoard(
                score = score,
                targetScore = targetScore,
                accentColor = accentColor
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Truco: $trucoPts",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Envido: $envidoPts",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (withFlor) {
                    Text(
                        text = "Flor: $florPts",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Quick Truco Venezuelan Chant Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChantScoreButton("Truco +3", Modifier.weight(1f).testTag("${tagPrefix}_truco")) {
                    onChant(3, ScoreCategory.TRUCO, "Truco (+3)")
                }
                ChantScoreButton("Retruco +6", Modifier.weight(1f).testTag("${tagPrefix}_retruco")) {
                    onChant(6, ScoreCategory.TRUCO, "Retruco (+6)")
                }
                ChantScoreButton("Vale 9", Modifier.weight(1f).testTag("${tagPrefix}_vale9")) {
                    onChant(9, ScoreCategory.TRUCO, "Vale Nueve (+9)")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChantScoreButton("Envido +2", Modifier.weight(1f).testTag("${tagPrefix}_envido")) {
                    onChant(2, ScoreCategory.ENVIDO, "Envido (+2)")
                }
                ChantScoreButton("Envido +4", Modifier.weight(1f).testTag("${tagPrefix}_envido_doble")) {
                    onChant(4, ScoreCategory.ENVIDO, "Envido y Envido (+4)")
                }
                ChantScoreButton("Falta", Modifier.weight(1f).testTag("${tagPrefix}_falta")) {
                    onFaltaEnvido()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (withFlor) {
                    ChantScoreButton("Flor +3", Modifier.weight(1f).testTag("${tagPrefix}_flor")) {
                        onChant(3, ScoreCategory.FLOR, "Flor (+3)")
                    }
                    ChantScoreButton("Reserv. +5", Modifier.weight(1f).testTag("${tagPrefix}_flor_reservada")) {
                        onChant(5, ScoreCategory.FLOR, "Flor Reservada (+5)")
                    }
                }
                ChantScoreButton("Vale Juego", Modifier.weight(1f).testTag("${tagPrefix}_vale_juego")) {
                    val needed = (targetScore - score).coerceAtLeast(1)
                    onChant(needed, ScoreCategory.TRUCO, "Vale Juego (+$needed)")
                }
            }
        }
    }
}

@Composable
private fun ChantScoreButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        modifier = modifier.height(48.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TableConfigDialog(
    state: ScoreboardState,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Boolean, String, String, List<String>, List<String>) -> Unit
) {
    var playerCount by remember { mutableIntStateOf(state.playerCount) }
    var targetScore by remember { mutableIntStateOf(state.targetScore) }
    var withFlor by remember { mutableStateOf(state.withFlor) }
    var teamA by remember { mutableStateOf(state.teamAName) }
    var teamB by remember { mutableStateOf(state.teamBName) }
    var pA1 by remember { mutableStateOf(state.teamAPlayers.getOrElse(0) { "Jugador 1" }) }
    var pA2 by remember { mutableStateOf(state.teamAPlayers.getOrElse(1) { "Jugador 2" }) }
    var pB1 by remember { mutableStateOf(state.teamBPlayers.getOrElse(0) { "Rival 1" }) }
    var pB2 by remember { mutableStateOf(state.teamBPlayers.getOrElse(1) { "Rival 2" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar mesa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Modalidad", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = playerCount == 2,
                        onClick = { playerCount = 2 },
                        label = { Text("2 jugadores") }
                    )
                    FilterChip(
                        selected = playerCount == 4,
                        onClick = { playerCount = 4 },
                        label = { Text("4 (parejas)") }
                    )
                }
                Text("Meta de piedras", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = targetScore == 24,
                        onClick = { targetScore = 24 },
                        label = { Text("24 (Malas/Buenas)") }
                    )
                    FilterChip(
                        selected = targetScore == 12,
                        onClick = { targetScore = 12 },
                        label = { Text("12 piedras") }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Jugar con Flor")
                    Switch(checked = withFlor, onCheckedChange = { withFlor = it })
                }
                OutlinedTextField(value = teamA, onValueChange = { teamA = it }, label = { Text("Equipo A") }, singleLine = true)
                OutlinedTextField(value = pA1, onValueChange = { pA1 = it }, label = { Text("Jugador A1") }, singleLine = true)
                if (playerCount == 4) {
                    OutlinedTextField(value = pA2, onValueChange = { pA2 = it }, label = { Text("Jugador A2") }, singleLine = true)
                }
                OutlinedTextField(value = teamB, onValueChange = { teamB = it }, label = { Text("Equipo B") }, singleLine = true)
                OutlinedTextField(value = pB1, onValueChange = { pB1 = it }, label = { Text("Jugador B1") }, singleLine = true)
                if (playerCount == 4) {
                    OutlinedTextField(value = pB2, onValueChange = { pB2 = it }, label = { Text("Jugador B2") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val listA = if (playerCount == 2) listOf(pA1) else listOf(pA1, pA2)
                    val listB = if (playerCount == 2) listOf(pB1) else listOf(pB1, pB2)
                    onSave(playerCount, targetScore, withFlor, teamA, teamB, listA, listB)
                },
                modifier = Modifier.testTag("confirm_table_config")
            ) { Text("Aplicar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
