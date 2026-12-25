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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import com.example.data.PlayerStat
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.CategoryBarChart
import com.example.ui.components.PointsTrendLineChart
import com.example.ui.components.WinRateDonutChart
import com.example.ui.theme.CrimsonSuit
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.GoldBright

@Composable
fun StatsScreen(
    profileState: UiState<UserProfile?>,
    matchesState: UiState<List<MatchRecord>>,
    playersState: UiState<List<PlayerStat>>,
    modifier: Modifier = Modifier
) {
    var selectedPlayer by remember { mutableStateOf<PlayerStat?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Estadísticas y gráficos", style = MaterialTheme.typography.headlineMedium)
            }

            // Summary Donut Card
            item {
                val matches = (matchesState as? UiState.Success)?.data ?: emptyList()
                val profile = (profileState as? UiState.Success)?.data
                val totalGames = profile?.gamesPlayed?.toInt() ?: matches.size
                val wins = profile?.gamesWon?.toInt() ?: matches.count { it.winnerTeam == "A" }
                val winRate = if (totalGames > 0) ((wins.toFloat() / totalGames.toFloat()) * 100f).toInt() else 0

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        WinRateDonutChart(
                            winRatePercent = winRate,
                            primaryColor = EmeraldFelt,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatRow("Partidas jugadas", "$totalGames")
                            StatRow("Victorias", "$wins")
                            StatRow("Piedras totales", "${profile?.pointsTotal ?: matches.sumOf { it.scoreA }}")
                            StatRow("Flores cantadas", "${profile?.floresCount ?: 0}")
                        }
                    }
                }
            }

            // Trend Chart
            item {
                val matches = (matchesState as? UiState.Success)?.data ?: emptyList()
                val trend = matches.take(10).reversed().map { it.scoreA.toFloat() }
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Rendimiento reciente (Piedras por partida)", style = MaterialTheme.typography.titleMedium)
                        PointsTrendLineChart(
                            values = trend,
                            lineColor = EmeraldFelt,
                            gridColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }

            // Category Breakdown Bar Chart
            item {
                val matches = (matchesState as? UiState.Success)?.data ?: emptyList()
                val trucoPts = matches.sumOf { it.trucoPointsA.toInt() }
                val envidoPts = matches.sumOf { it.envidoPointsA.toInt() }
                val florPts = matches.sumOf { it.florPointsA.toInt() }
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Puntos por jugada (Equipo A)", style = MaterialTheme.typography.titleMedium)
                        CategoryBarChart(
                            trucoPoints = trucoPts,
                            envidoPoints = envidoPts,
                            florPoints = florPts,
                            trucoColor = EmeraldFelt,
                            envidoColor = GoldBright,
                            florColor = CrimsonSuit
                        )
                    }
                }
            }

            // Player Leaderboard
            item {
                Text("Ranking por jugador", style = MaterialTheme.typography.titleLarge)
            }
            when (playersState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    Text(playersState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (playersState.data.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Sin estadísticas de jugadores aún", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Cada partida guardada actualiza automáticamente el ranking de cada jugador.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(playersState.data, key = { _, p -> p.id }) { index, player ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPlayer = player }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            color = if (index == 0) GoldBright else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                "#${index + 1}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (index == 0) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                        Column {
                                            Text(player.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${player.gamesWon}/${player.gamesPlayed} ganadas · Racha ${player.streakCurrent}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${player.winRatePercent}%", style = MaterialTheme.typography.titleMedium, color = EmeraldFelt, fontWeight = FontWeight.Bold)
                                        Text("${player.pointsScored} pts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    selectedPlayer?.let { p ->
        AlertDialog(
            onDismissRequest = { selectedPlayer = null },
            title = { Text(p.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatRow("Partidas jugadas", "${p.gamesPlayed}")
                    StatRow("Victorias", "${p.gamesWon} (${p.winRatePercent}%)")
                    StatRow("Piedras anotadas", "${p.pointsScored}")
                    StatRow("Trucos ganados", "${p.trucosWon}")
                    StatRow("Envidos ganados", "${p.envidosWon}")
                    StatRow("Flores cantadas", "${p.floresCount}")
                    StatRow("Racha actual", "${p.streakCurrent}")
                    StatRow("Mejor racha", "${p.streakBest}")
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPlayer = null }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}
