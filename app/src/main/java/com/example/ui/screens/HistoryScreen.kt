package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MatchRecord
import com.example.data.UiState
import com.example.ui.theme.CrimsonSuit
import com.example.ui.theme.EmeraldFelt
import java.text.SimpleDateFormat
import java.util.Locale

private fun modeLabel(mode: String): String = when (mode) {
    "2P_SCOREKEEPER" -> "2P Anotador"
    "4P_SCOREKEEPER" -> "4P Parejas"
    "2P_ONLINE" -> "2P Online"
    "4P_ONLINE" -> "4P Online"
    "2P_BOT" -> "Vs Bot Criollo"
    else -> mode
}

@Composable
fun HistoryScreen(
    matchesState: UiState<List<MatchRecord>>,
    onDeleteMatch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("ALL") }
    var selectedMatch by remember { mutableStateOf<MatchRecord?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.forLanguageTag("es-VE")) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Historial de partidas", style = MaterialTheme.typography.headlineMedium)

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val options = listOf(
                    "ALL" to "Todas",
                    "4P_SCOREKEEPER" to "4P Parejas",
                    "2P_SCOREKEEPER" to "2P Anotador",
                    "2P_BOT" to "Vs Bot",
                    "ONLINE" to "En línea"
                )
                items(options) { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) }
                    )
                }
            }

            when (matchesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(matchesState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val filtered = matchesState.data.filter { m ->
                        when (filter) {
                            "ALL" -> true
                            "ONLINE" -> m.mode.contains("ONLINE")
                            else -> m.mode == filter
                        }
                    }
                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    "Aún no hay partidas guardadas",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "Guarda una partida desde el Anotador o juega contra el Bot Criollo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(filtered, key = { it.id }) { match ->
                                val wonA = match.winnerTeam == "A"
                                val dateText = match.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Reciente"
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedMatch = match }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    modeLabel(match.mode),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            Text(dateText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    match.teamAName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = if (wonA) EmeraldFelt else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = if (wonA) FontWeight.Bold else FontWeight.Medium
                                                )
                                                Text(
                                                    match.teamAPlayers.joinToString(" · "),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                "${match.scoreA} – ${match.scoreB}",
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                                Text(
                                                    match.teamBName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = if (!wonA) CrimsonSuit else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = if (!wonA) FontWeight.Bold else FontWeight.Medium
                                                )
                                                Text(
                                                    match.teamBPlayers.joinToString(" · "),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = EmeraldFelt, modifier = Modifier.size(16.dp))
                                                Text(
                                                    "Ganó ${if (wonA) match.teamAName else match.teamBName} · Meta ${match.targetScore}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onDeleteMatch(match.id) }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Eliminar partida",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
        }
    }

    selectedMatch?.let { m ->
        AlertDialog(
            onDismissRequest = { selectedMatch = null },
            title = { Text("${m.teamAName} vs ${m.teamBName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Marcador final: ${m.scoreA} – ${m.scoreB} (meta ${m.targetScore} piedras)")
                    Text("Modalidad: ${modeLabel(m.mode)}")
                    Text("Manos jugadas: ${m.handsCount}")
                    Text("Duración: ${m.durationSeconds / 60} min ${m.durationSeconds % 60} s")
                    Spacer(Modifier.height(6.dp))
                    Text("Desglose de puntos", fontWeight = FontWeight.Bold)
                    Text("Truco: ${m.trucoPointsA} vs ${m.trucoPointsB}")
                    Text("Envido: ${m.envidoPointsA} vs ${m.envidoPointsB}")
                    Text("Flor: ${m.florPointsA} vs ${m.florPointsB}")
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMatch = null }) { Text("Cerrar") }
            }
        )
    }
}
