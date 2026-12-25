package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SpanishCard
import com.example.ui.theme.CrimsonSuit
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldBurnished

data class TableSeatData(
    val name: String,
    val team: String, // "A" or "B"
    val isYou: Boolean = false,
    val isTurn: Boolean = false,
    val isMano: Boolean = false,
    val cardsRemaining: Int = 0,
    val playedCards: List<SpanishCard> = emptyList(),
    val wonTrickIndices: Set<Int> = emptySet()
)

private val WoodLight = Color(0xFF6B3D20)
private val WoodDark = Color(0xFF3A1F10)
private val FeltHighlight = Color(0xFF157A54)

/**
 * Mesa visual realista de Truco Venezolano con borde de madera caoba,
 * filete dorado y paño verde esmeralda.
 * Soporta asientos para 2 jugadores (Solo 1 vs 1) y 4 jugadores (Parejas 2 vs 2 cruzados).
 */
@Composable
fun TrucoTableView(
    vira: SpanishCard?,
    bottomSeat: TableSeatData,
    topSeat: TableSeatData,
    leftSeat: TableSeatData? = null,
    rightSeat: TableSeatData? = null,
    myTeam: String = "A",
    trickWinners: List<String> = emptyList(),
    statusText: String = "",
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isFourPlayers = leftSeat != null && rightSeat != null
    val tableCardW = when {
        isFourPlayers && isCompact -> 34.dp
        isFourPlayers -> 38.dp
        isCompact -> 44.dp
        else -> 52.dp
    }
    val viraW = when {
        isFourPlayers && isCompact -> 38.dp
        isFourPlayers -> 44.dp
        isCompact -> 44.dp
        else -> 52.dp
    }
    val backW = if (isFourPlayers) 12.dp else 15.dp

    // Outer mahogany wood rail
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(if (isFourPlayers) 34.dp else 28.dp))
            .clip(RoundedCornerShape(if (isFourPlayers) 34.dp else 28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(WoodLight, WoodDark, Color(0xFF553018), WoodDark)
                )
            )
            .border(
                width = 1.dp,
                color = GoldBurnished.copy(alpha = 0.55f),
                shape = RoundedCornerShape(if (isFourPlayers) 34.dp else 28.dp)
            )
            .padding(7.dp)
    ) {
        // Inner emerald baize felt surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(if (isFourPlayers) 28.dp else 22.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(FeltHighlight, EmeraldFelt, EmeraldDeep)
                    )
                )
                .border(
                    width = 1.5.dp,
                    color = GoldBright.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(if (isFourPlayers) 28.dp else 22.dp)
                )
        ) {
            // Subtle table inlay lines (like a classic felt gaming table)
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 12.dp.toPx()
                drawRoundRect(
                    color = GoldBright.copy(alpha = 0.14f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                // Center circular medallion ring
                drawCircle(
                    color = GoldBright.copy(alpha = 0.12f),
                    radius = minOf(size.width, size.height) * 0.22f,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isFourPlayers) 8.dp else 10.dp,
                        vertical = if (isCompact) 7.dp else 10.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp)
            ) {
                // TOP SEAT (Rival in 1v1, Teammate across in 2v2)
                HorizontalPlayerSeat(
                    seat = topSeat,
                    vira = vira,
                    isAlly = topSeat.team == myTeam,
                    cardWidth = tableCardW,
                    backWidth = backW,
                    compact = isCompact
                )

                // MIDDLE AREA: either [Left | Center Vira | Right] (2v2) or [Center Vira + Status] (1v1)
                if (isFourPlayers) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SidePlayerSeat(
                            seat = leftSeat!!,
                            vira = vira,
                            isAlly = leftSeat.team == myTeam,
                            cardWidth = tableCardW,
                            backWidth = backW,
                            modifier = Modifier.weight(1f)
                        )
                        CenterTableMedallion(
                            vira = vira,
                            myTeam = myTeam,
                            trickWinners = trickWinners,
                            statusText = statusText,
                            viraWidth = viraW,
                            isFourPlayers = true,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        SidePlayerSeat(
                            seat = rightSeat!!,
                            vira = vira,
                            isAlly = rightSeat.team == myTeam,
                            cardWidth = tableCardW,
                            backWidth = backW,
                            alignEnd = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    CenterTableMedallion(
                        vira = vira,
                        myTeam = myTeam,
                        trickWinners = trickWinners,
                        statusText = statusText,
                        viraWidth = viraW,
                        isFourPlayers = false,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    )
                }

                // BOTTOM SEAT (Always YOU)
                HorizontalPlayerSeat(
                    seat = bottomSeat,
                    vira = vira,
                    isAlly = true,
                    cardWidth = tableCardW,
                    backWidth = backW,
                    compact = isCompact,
                    showBackCards = false
                )
            }
        }
    }
}

@Composable
private fun HorizontalPlayerSeat(
    seat: TableSeatData,
    vira: SpanishCard?,
    isAlly: Boolean,
    cardWidth: Dp,
    backWidth: Dp,
    compact: Boolean,
    showBackCards: Boolean = true
) {
    val accent = if (seat.isYou || isAlly) GoldBright else Color(0xFFFFB4AB)
    val bgTint = when {
        seat.isTurn -> GoldBright.copy(alpha = 0.16f)
        else -> Color(0x2A000000)
    }
    Surface(
        color = bgTint,
        shape = RoundedCornerShape(14.dp),
        border = if (seat.isTurn) BorderStroke(1.2.dp, GoldBright.copy(alpha = 0.85f)) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = if (compact) 4.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SeatAvatarBadge(
                        name = seat.name,
                        accent = if (isAlly) EmeraldFelt else CrimsonSuit,
                        isTurn = seat.isTurn
                    )
                    Text(
                        text = buildString {
                            append(seat.name)
                            if (seat.isMano) append(" · Mano")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (seat.isTurn) {
                        Surface(color = GoldBright, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                "Turno",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldDeep,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                if (showBackCards) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(seat.cardsRemaining.coerceIn(0, 3)) {
                            CardBackView(width = backWidth)
                        }
                    }
                } else {
                    Text(
                        text = "Eq. ${seat.team}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD6EDE3)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (seat.playedCards.isEmpty()) {
                    Text(
                        text = if (seat.isYou) "Tus cartas volteadas quedarán aquí" else "Sin cartas en mesa",
                        fontSize = 11.sp,
                        color = Color(0x99D6EDE3),
                        modifier = Modifier.padding(vertical = if (compact) 4.dp else 8.dp)
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        seat.playedCards.forEachIndexed { idx, card ->
                            val won = idx in seat.wonTrickIndices
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                SpanishCardView(
                                    card = card,
                                    vira = vira,
                                    selected = won,
                                    width = cardWidth
                                )
                                Text(
                                    "${idx + 1}ª${if (won) " ✓" else ""}",
                                    fontSize = 10.sp,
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

@Composable
private fun SidePlayerSeat(
    seat: TableSeatData,
    vira: SpanishCard?,
    isAlly: Boolean,
    cardWidth: Dp,
    backWidth: Dp,
    alignEnd: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = if (isAlly) GoldBright else Color(0xFFFFB4AB)
    val bgTint = if (seat.isTurn) GoldBright.copy(alpha = 0.16f) else Color(0x2A000000)

    Surface(
        color = bgTint,
        shape = RoundedCornerShape(12.dp),
        border = if (seat.isTurn) BorderStroke(1.2.dp, GoldBright.copy(alpha = 0.85f)) else null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp),
            horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SeatAvatarBadge(
                    name = seat.name,
                    accent = if (isAlly) EmeraldFelt else CrimsonSuit,
                    isTurn = seat.isTurn,
                    size = 18.dp
                )
                Text(
                    text = buildString {
                        append(seat.name.take(8))
                        if (seat.isMano) append(" ·M")
                    },
                    fontSize = 10.sp,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(seat.cardsRemaining.coerceIn(0, 3)) {
                    CardBackView(width = backWidth)
                }
                if (seat.cardsRemaining == 0) {
                    Text("0", fontSize = 9.sp, color = Color(0x99D6EDE3))
                }
            }
            if (seat.playedCards.isEmpty()) {
                Text(
                    "—",
                    fontSize = 11.sp,
                    color = Color(0x88D6EDE3),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                // Up to 3 face-up cards fanned tightly when 3 are present so top-left ranks stay legible with zero clipping
                Row(
                    horizontalArrangement = Arrangement.spacedBy(
                        if (seat.playedCards.size >= 3) (-10).dp else 3.dp
                    )
                ) {
                    seat.playedCards.forEachIndexed { idx, card ->
                        val won = idx in seat.wonTrickIndices
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            SpanishCardView(
                                card = card,
                                vira = vira,
                                selected = won,
                                width = cardWidth
                            )
                            Text(
                                "${idx + 1}ª${if (won) "✓" else ""}",
                                fontSize = 9.sp,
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

@Composable
private fun CenterTableMedallion(
    vira: SpanishCard?,
    myTeam: String,
    trickWinners: List<String>,
    statusText: String,
    viraWidth: Dp,
    isFourPlayers: Boolean,
    modifier: Modifier = Modifier
) {
    if (isFourPlayers) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (vira != null) {
                Box(contentAlignment = Alignment.Center) {
                    // Subtle deck under La Vira like on a real table
                    CardBackView(
                        width = viraWidth * 0.9f,
                        modifier = Modifier.padding(end = 10.dp, top = 6.dp)
                    )
                    SpanishCardView(
                        card = vira,
                        isVira = true,
                        width = viraWidth
                    )
                }
                Text("Vira", fontSize = 9.sp, color = GoldBright, fontWeight = FontWeight.Bold)
            }
            if (trickWinners.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    trickWinners.forEachIndexed { idx, w ->
                        val bg = when (w) {
                            myTeam -> GoldBright
                            "P" -> Color(0x99FFFFFF)
                            else -> Color(0xFFFFB4AB)
                        }
                        Surface(color = bg, shape = CircleShape) {
                            Text(
                                text = when (w) {
                                    "P" -> "P"
                                    myTeam -> "${idx + 1}"
                                    else -> "R"
                                },
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldDeep,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
            if (statusText.isNotBlank()) {
                Surface(
                    color = Color(0x40000000),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        statusText,
                        fontSize = 9.sp,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (vira != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        CardBackView(
                            width = viraWidth * 0.9f,
                            modifier = Modifier.padding(end = 10.dp, top = 5.dp)
                        )
                        SpanishCardView(
                            card = vira,
                            isVira = true,
                            width = viraWidth
                        )
                    }
                    Text("La Vira", fontSize = 10.sp, color = GoldBright, fontWeight = FontWeight.Bold)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (statusText.isNotBlank()) {
                    Surface(
                        color = Color(0x30000000),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
                if (trickWinners.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        trickWinners.forEachIndexed { idx, w ->
                            val lbl = when (w) {
                                myTeam -> "B${idx + 1}: Tú"
                                "P" -> "B${idx + 1}: Parda"
                                else -> "B${idx + 1}: Rival"
                            }
                            Surface(
                                color = if (w == myTeam) GoldBright.copy(alpha = 0.25f) else Color(0x33FFFFFF),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    lbl,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (w == myTeam) GoldBright else Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeatAvatarBadge(
    name: String,
    accent: Color,
    isTurn: Boolean,
    size: Dp = 20.dp
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(accent)
            .border(
                width = if (isTurn) 1.5.dp else 0.8.dp,
                color = if (isTurn) GoldBright else Color.White.copy(alpha = 0.7f),
                shape = CircleShape
            )
    ) {
        Text(
            text = name.firstOrNull()?.uppercaseChar()?.toString() ?: "J",
            fontSize = (size.value * 0.52f).sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
    }
}
