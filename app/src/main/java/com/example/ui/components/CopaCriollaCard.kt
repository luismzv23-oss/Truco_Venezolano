package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.monetization.CosmeticCatalog
import com.example.monetization.TournamentState
import com.example.monetization.TournamentTier
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldBurnished

/**
 * Tarjeta compacta y desplegable de la Copa Criolla (torneos eliminatorios de 3 rondas
 * con entrada y pozo en Oro Criollo).
 */
@Composable
fun CopaCriollaCard(
    gold: Int,
    tournamentsWon: Int,
    activeTournament: TournamentState?,
    onStartTournament: (TournamentTier) -> Unit,
    onDismissTournament: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(activeTournament?.status) {
        mutableStateOf(activeTournament != null)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(listOf(GoldBright.copy(alpha = 0.7f), GoldBurnished.copy(alpha = 0.45f)))
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact clickable header (always >= 48.dp touch height)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("copa_criolla_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(listOf(Color(0xFFFFF0B8), GoldBright, GoldBurnished))
                        )
                ) {
                    Icon(
                        Icons.Rounded.EmojiEvents,
                        contentDescription = "Copa Criolla",
                        tint = EmeraldDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = activeTournament?.tierName ?: "Copa Criolla · Torneos de Oro",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (tournamentsWon > 0) {
                            Surface(color = GoldBright.copy(alpha = 0.25f), shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    text = "$tournamentsWon 🏆",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = when (activeTournament?.status) {
                            "active" -> "Ronda ${activeTournament.currentRound}/3 vs ${activeTournament.currentOpponentName} · Pozo ${activeTournament.prizeGold} Oro"
                            "won" -> "¡Campeón! Ganaste ${activeTournament.prizeGold} Oro"
                            "lost" -> "Eliminado en ronda ${activeTournament.currentRound} · ¿Revancha?"
                            else -> "3 rondas vs bots · Premios de 120 a 700 Oro"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Contraer Copa Criolla" else "Expandir Copa Criolla"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeTournament != null) {
                        // Visual 3-round bracket indicator
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (round in 1..3) {
                                val done = activeTournament.status == "won" || round < activeTournament.currentRound
                                val current = activeTournament.isActive && round == activeTournament.currentRound
                                val lostHere = activeTournament.status == "lost" && round == activeTournament.currentRound
                                val label = when (round) {
                                    1 -> "Ronda 1"
                                    2 -> "Semifinal"
                                    else -> "Final"
                                }
                                val bg = when {
                                    done -> GoldBright
                                    current -> EmeraldDeep
                                    lostHere -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                }
                                val fg = when {
                                    done -> EmeraldDeep
                                    current -> GoldBright
                                    lostHere -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    color = bg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = if (done) "$label ✓" else label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = fg,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = activeTournament.opponents.getOrElse(round - 1) { "Rival" },
                                            fontSize = 9.sp,
                                            color = fg.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (activeTournament.status) {
                                    "active" -> "Gana esta partida contra el Bot para avanzar."
                                    "won" -> "¡Trofeo sumado! +${activeTournament.prizeGold} Oro acreditado."
                                    else -> "Puedes inscribirte en una nueva copa cuando gustes."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            if (activeTournament.status != "active") {
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = onDismissTournament,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp).testTag("copa_dismiss_button")
                                ) {
                                    Text("Otra copa", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                IconButton(
                                    onClick = onDismissTournament,
                                    modifier = Modifier.testTag("copa_abandon_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Salir del torneo"
                                    )
                                }
                            }
                        }
                    } else {
                        // 3 Tournament tiers
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CosmeticCatalog.tournamentTiers.forEach { tier ->
                                val canAfford = gold >= tier.entryGold
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, tier.badgeColor.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(tier.badgeColor)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tier.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${tier.subtitle} · Pozo ${tier.prizeGold} Oro",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Button(
                                            onClick = { onStartTournament(tier) },
                                            enabled = canAfford,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldDeep,
                                                contentColor = GoldBright
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("start_tournament_${tier.id}")
                                        ) {
                                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text("${tier.entryGold}", fontWeight = FontWeight.ExtraBold)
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
