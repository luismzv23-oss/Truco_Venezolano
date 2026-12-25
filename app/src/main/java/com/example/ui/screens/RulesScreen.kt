package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.SpanishCard
import com.example.domain.SpanishSuit
import com.example.domain.TrucoEngine
import com.example.domain.TrucoRulesCatalog
import com.example.ui.components.SpanishCardView
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.GoldBright

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var viraSuit by remember { mutableStateOf(SpanishSuit.OROS) }
    var viraRank by remember { mutableIntStateOf(4) }
    val vira = remember(viraSuit, viraRank) { SpanishCard(viraSuit, viraRank) }

    // Interactive Envido/Flor calculator state
    var calcHand by remember {
        mutableStateOf(
            listOf(
                SpanishCard(SpanishSuit.OROS, 11),
                SpanishCard(SpanishSuit.ESPADAS, 7),
                SpanishCard(SpanishSuit.COPAS, 5)
            )
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Reglamento Venezolano") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            }
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf("Reglas", "Jerarquía", "Calculadora", "Señas")
            items(tabs.size) { i ->
                FilterChip(
                    selected = selectedTab == i,
                    onClick = { selectedTab = i },
                    label = { Text(tabs[i]) }
                )
            }
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            RuleCard(
                                title = "1. Objetivo, Baraja y las Piedras",
                                body = "Se juega con baraja española de 40 cartas (sin 8 ni 9), en parejas (4 jugadores) o mano a mano (2 jugadores). Se reparten 3 cartas en sentido antihorario; el 'mano' es quien está a la derecha del repartidor.\n• Partida estándar: 24 piedras en Malas (1–12) y Buenas (13–24).\n• Partida corta: 12 piedras en Malas (1–6) y Buenas (7–12)."
                            )
                        }
                        item {
                            RuleCard(
                                title = "2. La Vira, el Perico y la Perica",
                                body = "Tras repartir 3 cartas a cada jugador, se voltea la siguiente carta boca arriba: la Vira. Ella define el palo de las Piezas:\n• Perico: Caballo (11) del palo de la Vira. Si la Vira es Caballo, sube al Rey (12). Vale 30 en el Envido.\n• Perica: Sota (10) del palo de la Vira. Si la Vira es Sota, sube al Rey (12). Vale 29 en el Envido."
                            )
                        }
                        item {
                            RuleCard(
                                title = "3. La Ley del Truco (Orden de Cantos)",
                                body = "En la primera baza se respeta este orden estricto:\n1° Flor\n2° Envido\n3° Truco\n\nFlor y Envido deben cantarse antes de jugar la primera carta. Si un jugador posee Flor, el Envido queda anulado (salvo que ambos equipos tengan Flor o haya Flor Reservada)."
                            )
                        }
                        item {
                            RuleCard(
                                title = "4. Escalera del Truco",
                                body = "• Mano simple: 1 piedra\n• Truco: 3 piedras (No quiero = 1)\n• Retruco: 6 piedras (No quiero = 3)\n• Vale Nueve: 9 piedras (No quiero = 6)\n• Vale Juego / Partido: define la partida completa (No quiero = 9)"
                            )
                        }
                        item {
                            RuleCard(
                                title = "5. Envido (Reglamento Venezolano)",
                                body = "• Cálculo: 2 cartas del mismo palo + 20 (figuras 10/11/12 valen 0). Con Perico (30) o Perica (29) se suma la carta más alta (máximo 37 con Perico + 7). Sin ligue vale la carta más alta (0–7).\n• Envido: 2 piedras (No quiero = 1).\n• Envido y Envido (Quiero y dos más): 4 piedras (No quiero = 2). En el truco venezolano no existe el \"Real Envido\".\n• Falta Envido / Al resto: las piedras que le faltan al líder para llegar a la meta (24 o 12).\n• Empate en Envido: gana el equipo que sea 'mano'."
                            )
                        }
                        item {
                            RuleCard(
                                title = "6. Flor, Flor Reservada y Contraflor",
                                body = "• Se forma con 3 cartas del mismo palo (20 + las 3, máx. 38) o 1 pieza + 2 cartas del mismo palo (Perico=30 / Perica=29 + las 2, máx. 43).\n• Flor común: 3 piedras.\n• Flor Reservada (Perico + Perica juntos): imbatible; vale 5 piedras (o 3 piedras más derecho a Envido según acuerdo de mesa).\n• Si ambos equipos tienen Flor: Con flor quiero / Con flor me achico (+3), Contraflor (+6) o Contraflor al Resto."
                            )
                        }
                        item {
                            RuleCard(
                                title = "7. Bazas y Pardas (Empates)",
                                body = "Cada mano consta de 3 bazas; gana el mejor de 2. Cuando dos cartas rivales empatan en poder es 'parda':\n• 1ª parda → define quien gane la 2ª baza.\n• 2ª parda → gana quien ganó la 1ª baza.\n• 3ª parda → gana quien ganó la 1ª baza.\n• Triple parda → gana el jugador/equipo 'mano'."
                            )
                        }
                    }
                    1 -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Selecciona la Vira para ver sus Piezas", style = MaterialTheme.typography.titleMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SpanishSuit.entries.forEach { s ->
                                            FilterChip(
                                                selected = viraSuit == s,
                                                onClick = { viraSuit = s },
                                                label = { Text(s.shortName) }
                                            )
                                        }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(listOf(1, 4, 7, 10, 11, 12)) { r ->
                                            FilterChip(
                                                selected = viraRank == r,
                                                onClick = { viraRank = r },
                                                label = { Text(if (r == 10) "Sota" else if (r == 11) "Caballo" else if (r == 12) "Rey" else "$r") }
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SpanishCardView(card = vira, isVira = true, width = 76.dp)
                                        SpanishCardView(card = TrucoEngine.pericoCard(vira), vira = vira, width = 76.dp)
                                        SpanishCardView(card = TrucoEngine.pericaCard(vira), vira = vira, width = 76.dp)
                                    }
                                    Text(
                                        text = "Perico = ${TrucoEngine.pericoCard(vira).displayName} · Perica = ${TrucoEngine.pericaCard(vira).displayName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        item {
                            val hierarchy = listOf(
                                "1. Perico (${TrucoEngine.pericoCard(vira).displayName})" to "100 pts",
                                "2. Perica (${TrucoEngine.pericaCard(vira).displayName})" to "95 pts",
                                "3. As de Espadas (Espadilla)" to "90 pts",
                                "4. As de Bastos (Bastillo)" to "85 pts",
                                "5. Siete de Espadas" to "80 pts",
                                "6. Siete de Oros" to "75 pts",
                                "7. Todos los Treses (3)" to "70 pts",
                                "8. Todos los Doses (2)" to "65 pts",
                                "9. Ases falsos (Copas y Oros)" to "60 pts",
                                "10. Reyes (12)" to "55 pts",
                                "11. Caballos (11, salvo Perico)" to "50 pts",
                                "12. Sotas (10, salvo Perica)" to "45 pts",
                                "13. Sietes falsos (Copas y Bastos)" to "40 pts",
                                "14. Seises (6)" to "35 pts",
                                "15. Cincos (5)" to "30 pts",
                                "16. Cuatros (4)" to "25 pts"
                            )
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Orden de poder (de mayor a menor)", style = MaterialTheme.typography.titleMedium)
                                    hierarchy.forEach { (title, score) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(title, style = MaterialTheme.typography.bodyMedium)
                                            Text(score, style = MaterialTheme.typography.labelSmall, color = EmeraldFelt, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        val envidoRes = TrucoEngine.evaluateEnvido(calcHand, vira)
                        val florRes = TrucoEngine.evaluateFlor(calcHand, vira)
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Calculadora de Envido y Flor", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Vira activa: ${vira.displayName} (usa los botones abajo para probar manos)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        calcHand.forEach { c ->
                                            SpanishCardView(card = c, vira = vira, width = 82.dp)
                                        }
                                    }
                                    Surface(
                                        color = if (florRes.hasFlor) GoldBright.copy(alpha = 0.25f) else EmeraldFelt.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            if (florRes.hasFlor) {
                                                Text("¡${florRes.type}! (${florRes.points} puntos)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(
                                                    if (florRes.isReservada) "Flor imbatible (Perico + Perica): vale ${florRes.stoneValue} piedras o 3 + derecho a Envido."
                                                    else "Vale ${florRes.stoneValue} piedras y anula el envido rival salvo que también tengan Flor.",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            } else {
                                                Text("Envido: ${envidoRes.points} puntos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(envidoRes.explanation, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                    Text("Cambia la Vira o prueba combinaciones:", style = MaterialTheme.typography.labelMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SpanishSuit.entries.forEach { s ->
                                            FilterChip(
                                                selected = viraSuit == s,
                                                onClick = { viraSuit = s },
                                                label = { Text(s.shortName) }
                                            )
                                        }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    calcHand = listOf(
                                                        TrucoEngine.pericoCard(vira),
                                                        TrucoEngine.pericaCard(vira),
                                                        SpanishCard(SpanishSuit.COPAS, 7)
                                                    )
                                                },
                                                label = { Text("Flor Reservada") }
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    calcHand = listOf(
                                                        TrucoEngine.pericoCard(vira),
                                                        SpanishCard(SpanishSuit.ESPADAS, 7),
                                                        SpanishCard(SpanishSuit.ESPADAS, 6)
                                                    )
                                                },
                                                label = { Text("Flor con Perico") }
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    calcHand = TrucoEngine.deal(1).first.first()
                                                },
                                                label = { Text("Repartir al azar") }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    3 -> {
                        items(TrucoRulesCatalog.officialSenas) { sena ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(sena.cardTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.width(8.dp))
                                        Text(sena.powerNote, style = MaterialTheme.typography.labelSmall, color = EmeraldFelt)
                                    }
                                    Text(sena.gesture, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun RuleCard(title: String, body: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
