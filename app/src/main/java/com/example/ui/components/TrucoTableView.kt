package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SpanishCard
import com.example.monetization.CosmeticCatalog
import com.example.monetization.StonePalette
import com.example.monetization.TableSkinConfig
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
    val isVip: Boolean = false,
    val cardsRemaining: Int = 0,
    val playedCards: List<SpanishCard> = emptyList(),
    val wonTrickIndices: Set<Int> = emptySet(),
    val floatingBubble: String? = null,
    val isSignalBubble: Boolean = false
)

private val WoodLight = Color(0xFF7A4522)
private val WoodMid = Color(0xFF532B14)
private val WoodDark = Color(0xFF2D1609)
private val FeltCenter = Color(0xFF1A845A)
private val FeltOuter = Color(0xFF0A4A32)
private val StoneMalaLit = Color(0xFFE07A3A)
private val StoneMalaShade = Color(0xFF8C3B14)
private val StoneBuenaLit = Color(0xFFF6D365)
private val StoneBuenaShade = Color(0xFFA67910)
private val StoneEmpty = Color(0x45041E14)
private val RivalCoral = Color(0xFFFFB4AB)

/**
 * Mesa cenital auténtica de Truco Venezolano:
 * - Borde de madera caoba biselada con tachuelas de bronce
 * - Paño verde esmeralda sin recuadros oscuros alrededor de los jugadores
 * - Cartas boca abajo en abanico y cartas jugadas tiradas directamente sobre el paño con ligera inclinación
 * - Mazo en el centro con La Vira asomada de costado debajo del mazo
 * - Piedras físicas (Malas y Buenas) sobre el paño para llevar el tanteo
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
    scoreA: Int = 0,
    scoreB: Int = 0,
    targetScore: Int = 24,
    isCompact: Boolean = false,
    tableSkin: TableSkinConfig = CosmeticCatalog.defaultTableSkin,
    modifier: Modifier = Modifier
) {
    val isFourPlayers = leftSeat != null && rightSeat != null
    val ourScore = if (myTeam == "A") scoreA else scoreB
    val rivalScore = if (myTeam == "A") scoreB else scoreA

    val outerCorner = if (isFourPlayers) 54.dp else 44.dp
    val innerCorner = if (isFourPlayers) 46.dp else 36.dp

    val tableCardW = when {
        isFourPlayers && isCompact -> 34.dp
        isFourPlayers -> 38.dp
        isCompact -> 46.dp
        else -> 54.dp
    }
    val viraW = when {
        isFourPlayers && isCompact -> 32.dp
        isFourPlayers -> 36.dp
        isCompact -> 40.dp
        else -> 46.dp
    }
    val backW = when {
        isFourPlayers && isCompact -> 17.dp
        isFourPlayers -> 19.dp
        isCompact -> 20.dp
        else -> 24.dp
    }

    // Outer beveled mahogany wood frame
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(outerCorner))
            .clip(RoundedCornerShape(outerCorner))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        tableSkin.felt.woodLight,
                        tableSkin.felt.woodMid,
                        tableSkin.felt.woodDark,
                        tableSkin.felt.woodMid,
                        tableSkin.felt.woodLight
                    )
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    listOf(tableSkin.felt.rimGlow.copy(alpha = 0.65f), GoldBurnished.copy(alpha = 0.35f), tableSkin.felt.rimGlow.copy(alpha = 0.55f))
                ),
                shape = RoundedCornerShape(outerCorner)
            )
            .padding(if (isCompact) 7.dp else 9.dp)
    ) {
        // Organic mahogany wood grain & beveled brass studs along the wood frame
        Canvas(modifier = Modifier.matchParentSize()) {
            // Organic horizontal mahogany grain strokes
            val grainCount = 14
            for (i in 0 until grainCount) {
                val yBase = size.height * (i / grainCount.toFloat())
                val path = Path().apply {
                    moveTo(0f, yBase)
                    cubicTo(
                        size.width * 0.28f, yBase + if (i % 2 == 0) 6f else -5f,
                        size.width * 0.72f, yBase + if (i % 2 == 0) -6f else 5f,
                        size.width, yBase + 1.5f
                    )
                }
                drawPath(
                    path = path,
                    color = if (i % 3 == 0) Color(0x1CFFE0B2) else Color(0x22100602),
                    style = Stroke(width = if (i % 4 == 0) 2.dp.toPx() else 1.dp.toPx())
                )
            }

            // Warm top-bevel highlight line along outer wood rail
            drawRoundRect(
                color = Color(0x2EFFEAC2),
                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                cornerRadius = CornerRadius(outerCorner.toPx(), outerCorner.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )

            val pad = 4.dp.toPx()
            val studOffsets = listOf(
                Offset(size.width * 0.22f, pad),
                Offset(size.width * 0.50f, pad),
                Offset(size.width * 0.78f, pad),
                Offset(size.width * 0.22f, size.height - pad),
                Offset(size.width * 0.50f, size.height - pad),
                Offset(size.width * 0.78f, size.height - pad),
                Offset(pad, size.height * 0.5f),
                Offset(size.width - pad, size.height * 0.5f)
            )
            studOffsets.forEach { center ->
                drawCircle(Color(0x75000000), radius = 2.9.dp.toPx(), center = center + Offset(0.5f, 0.8f))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFF1BD), GoldBright, GoldBurnished),
                        center = center - Offset(0.7f, 0.7f),
                        radius = 3.2.dp.toPx()
                    ),
                    radius = 2.3.dp.toPx(),
                    center = center
                )
            }
        }

        // Inner baize felt surface (dynamically themed by equipped felt skin)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(innerCorner))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            tableSkin.felt.feltCenter,
                            tableSkin.felt.feltMid,
                            tableSkin.felt.feltOuter
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    color = tableSkin.felt.rimGlow.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(innerCorner)
                )
        ) {
            // Felt texture, warm overhead cantina lamp, dashed stitched gold oval & center medallion
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 9.dp.toPx()
                val cr = (innerCorner - 8.dp).toPx().coerceAtLeast(16.dp.toPx())
                val center = Offset(size.width / 2f, size.height / 2f)

                // Warm overhead cantina lamp pool on the center of the felt
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x28FFF3C4),
                            Color(0x0EFFE299),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.44f),
                        radius = maxOf(size.width, size.height) * 0.62f
                    ),
                    radius = maxOf(size.width, size.height) * 0.62f,
                    center = Offset(size.width * 0.5f, size.height * 0.44f)
                )

                // Inner rim depth shadow from wood rail
                drawRoundRect(
                    color = Color(0x66000000),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(innerCorner.toPx(), innerCorner.toPx()),
                    style = Stroke(width = 9.dp.toPx())
                )

                // Dashed stitched gold table track line
                drawRoundRect(
                    color = GoldBright.copy(alpha = 0.24f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius(cr, cr),
                    style = Stroke(
                        width = 1.1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )

                // Cross-woven diagonal baize felt fibers
                val step = 16.dp.toPx()
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = Color(0x0AFFFFFF),
                        start = Offset(x, 0f),
                        end = Offset(x + size.height, size.height),
                        strokeWidth = 0.7.dp.toPx()
                    )
                    drawLine(
                        color = Color(0x07000000),
                        start = Offset(x + size.height, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 0.6.dp.toPx()
                    )
                    x += step
                }

                // Soft central compass medallion rings underneath the deck
                val medR = minOf(size.width, size.height) * 0.23f
                drawCircle(
                    color = GoldBright.copy(alpha = 0.14f),
                    radius = medR,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawCircle(
                    color = GoldBright.copy(alpha = 0.08f),
                    radius = medR * 0.76f,
                    center = center,
                    style = Stroke(
                        width = 0.9.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                )
            }

            // Corner physical stone clusters (piedras) directly on the emerald felt
            if (targetScore > 0) {
                TableStonesCluster(
                    score = rivalScore,
                    targetScore = targetScore,
                    isOurTeam = false,
                    stonePalette = tableSkin.stones,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = if (isFourPlayers) 10.dp else 8.dp, end = if (isFourPlayers) 16.dp else 14.dp)
                )
                TableStonesCluster(
                    score = ourScore,
                    targetScore = targetScore,
                    isOurTeam = true,
                    stonePalette = tableSkin.stones,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = if (isFourPlayers) 10.dp else 8.dp, start = if (isFourPlayers) 16.dp else 14.dp)
                )
            }

            // Direct-on-felt layout (no dark rectangular seat cards!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isFourPlayers) 8.dp else 14.dp,
                        vertical = if (isCompact) 7.dp else 10.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 7.dp)
            ) {
                // TOP SEAT (Rival in 1v1, Teammate across in 2v2)
                BoxlessHorizontalSeat(
                    seat = topSeat,
                    vira = vira,
                    isAlly = topSeat.team == myTeam,
                    cardWidth = tableCardW,
                    backWidth = backW,
                    cardBackStyleId = tableSkin.cardBackId,
                    isTop = true,
                    compact = isCompact,
                    showBackCards = true
                )

                // MIDDLE: [Left Seat | Deck + La Vira | Right Seat] (2v2) or [Deck + La Vira | Status] (1v1)
                if (isFourPlayers) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BoxlessSideSeat(
                            seat = leftSeat!!,
                            vira = vira,
                            isAlly = leftSeat.team == myTeam,
                            cardWidth = tableCardW,
                            backWidth = backW,
                            cardBackStyleId = tableSkin.cardBackId,
                            isLeft = true,
                            modifier = Modifier.weight(1f)
                        )
                        DeckWithViraCenter(
                            vira = vira,
                            myTeam = myTeam,
                            trickWinners = trickWinners,
                            statusText = statusText,
                            viraWidth = viraW,
                            cardBackStyleId = tableSkin.cardBackId,
                            isFourPlayers = true,
                            modifier = Modifier.padding(horizontal = 3.dp)
                        )
                        BoxlessSideSeat(
                            seat = rightSeat!!,
                            vira = vira,
                            isAlly = rightSeat.team == myTeam,
                            cardWidth = tableCardW,
                            backWidth = backW,
                            cardBackStyleId = tableSkin.cardBackId,
                            isLeft = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    DeckWithViraCenter(
                        vira = vira,
                        myTeam = myTeam,
                        trickWinners = trickWinners,
                        statusText = statusText,
                        viraWidth = viraW,
                        cardBackStyleId = tableSkin.cardBackId,
                        isFourPlayers = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (isCompact) 1.dp else 3.dp)
                    )
                }

                // BOTTOM SEAT (Always YOU)
                BoxlessHorizontalSeat(
                    seat = bottomSeat,
                    vira = vira,
                    isAlly = true,
                    cardWidth = tableCardW,
                    backWidth = backW,
                    cardBackStyleId = tableSkin.cardBackId,
                    isTop = false,
                    compact = isCompact,
                    showBackCards = false
                )
            }
        }
    }
}

@Composable
private fun BoxlessHorizontalSeat(
    seat: TableSeatData,
    vira: SpanishCard?,
    isAlly: Boolean,
    cardWidth: Dp,
    backWidth: Dp,
    cardBackStyleId: String,
    isTop: Boolean,
    compact: Boolean,
    showBackCards: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isTop) {
            SeatFloatingBubble(
                text = seat.floatingBubble,
                isSignal = seat.isSignalBubble,
                compact = compact
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SeatPillBadge(
                    seat = seat,
                    isAlly = isAlly,
                    maxNameChars = 14
                )
                if (showBackCards && seat.cardsRemaining > 0) {
                    FannedCardBacks(
                        count = seat.cardsRemaining,
                        cardWidth = backWidth,
                        cardBackStyleId = cardBackStyleId,
                        fanDirection = FanDirection.DOWN
                    )
                }
            }
            TossedPlayedCards(
                cards = seat.playedCards,
                vira = vira,
                wonTrickIndices = seat.wonTrickIndices,
                cardWidth = cardWidth,
                seatSeed = if (isAlly) 2 else 1,
                compact = compact,
                emptyHint = ""
            )
        } else {
            TossedPlayedCards(
                cards = seat.playedCards,
                vira = vira,
                wonTrickIndices = seat.wonTrickIndices,
                cardWidth = cardWidth,
                seatSeed = 0,
                compact = compact,
                emptyHint = "Tira tu carta aquí"
            )
            SeatFloatingBubble(
                text = seat.floatingBubble,
                isSignal = seat.isSignalBubble,
                compact = compact
            )
            SeatPillBadge(
                seat = seat,
                isAlly = isAlly,
                maxNameChars = 14,
                trailingLabel = "Eq. ${seat.team}"
            )
        }
    }
}

@Composable
private fun BoxlessSideSeat(
    seat: TableSeatData,
    vira: SpanishCard?,
    isAlly: Boolean,
    cardWidth: Dp,
    backWidth: Dp,
    cardBackStyleId: String,
    isLeft: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (isLeft) Alignment.Start else Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SeatFloatingBubble(
            text = seat.floatingBubble,
            isSignal = seat.isSignalBubble,
            compact = true
        )
        SeatPillBadge(
            seat = seat,
            isAlly = isAlly,
            maxNameChars = 9,
            compact = true
        )
        if (seat.cardsRemaining > 0) {
            FannedCardBacks(
                count = seat.cardsRemaining,
                cardWidth = backWidth,
                cardBackStyleId = cardBackStyleId,
                fanDirection = if (isLeft) FanDirection.RIGHT else FanDirection.LEFT,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        TossedPlayedCards(
            cards = seat.playedCards,
            vira = vira,
            wonTrickIndices = seat.wonTrickIndices,
            cardWidth = cardWidth,
            seatSeed = if (isLeft) 3 else 1,
            compact = true,
            overlapTight = true,
            emptyHint = ""
        )
    }
}

private enum class FanDirection { DOWN, LEFT, RIGHT }

/**
 * Cartas boca abajo superpuestas en abanico natural como en una mesa real.
 */
@Composable
private fun FannedCardBacks(
    count: Int,
    cardWidth: Dp,
    cardBackStyleId: String,
    fanDirection: FanDirection,
    modifier: Modifier = Modifier
) {
    val safeCount = count.coerceIn(0, 3)
    if (safeCount == 0) return

    val angles = when (safeCount) {
        1 -> listOf(0f)
        2 -> listOf(-11f, 11f)
        else -> listOf(-18f, 0f, 18f)
    }
    val baseRot = when (fanDirection) {
        FanDirection.DOWN -> 0f
        FanDirection.RIGHT -> 82f
        FanDirection.LEFT -> -82f
    }
    val xSpacing = cardWidth * 0.44f
    val arcDrop = (cardWidth * 0.14f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .width(cardWidth + xSpacing * (safeCount - 1) + 12.dp)
            .height(cardWidth * 1.62f + 4.dp)
            .graphicsLayer { rotationZ = baseRot }
    ) {
        for (i in 0 until safeCount) {
            val centered = i - (safeCount - 1) / 2f
            val yOffset = if (safeCount == 3 && i == 1) (-arcDrop) else 0.dp
            CardBackView(
                width = cardWidth,
                styleId = cardBackStyleId,
                modifier = Modifier
                    .offset(x = xSpacing * centered, y = yOffset)
                    .graphicsLayer {
                        rotationZ = angles[i]
                        shadowElevation = 4f
                    }
            )
        }
    }
}

/**
 * Cartas boca arriba tiradas directamente sobre el paño con ligera rotación natural
 * y borde dorado sutil para la baza ganada.
 */
@Composable
private fun TossedPlayedCards(
    cards: List<SpanishCard>,
    vira: SpanishCard?,
    wonTrickIndices: Set<Int>,
    cardWidth: Dp,
    seatSeed: Int,
    compact: Boolean,
    overlapTight: Boolean = false,
    emptyHint: String = ""
) {
    if (cards.isEmpty()) {
        if (emptyHint.isNotBlank()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(cardWidth * 1.15f)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = emptyHint,
                    fontSize = 10.sp,
                    color = Color(0x88D6EDE3),
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            Spacer(modifier = Modifier.height(if (compact) 30.dp else 44.dp))
        }
        return
    }

    val angleBank = when (seatSeed % 4) {
        0 -> listOf(-7f, 4f, -3f)
        1 -> listOf(8f, -5f, 4f)
        2 -> listOf(6f, -6f, 2f)
        else -> listOf(-8f, 6f, -2f)
    }
    val yJitter = listOf(1.dp, (-2).dp, 2.dp)
    val spacing = when {
        overlapTight && cards.size >= 3 -> (-13).dp
        overlapTight && cards.size == 2 -> (-6).dp
        compact -> 6.dp
        else -> 10.dp
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        cards.forEachIndexed { idx, card ->
            val won = idx in wonTrickIndices
            val rot = angleBank.getOrElse(idx) { 0f }
            val dy = yJitter.getOrElse(idx) { 0.dp }
            val enterProgress = remember(card.code) { Animatable(0f) }
            LaunchedEffect(card.code) {
                enterProgress.snapTo(0f)
                enterProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            val startY = if (seatSeed == 0) 48f else -42f
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(y = dy)
                    .graphicsLayer {
                        val p = enterProgress.value
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (1f - p) * startY
                        scaleX = 0.82f + 0.18f * p
                        scaleY = 0.82f + 0.18f * p
                        rotationZ = rot + (1f - p) * if (seatSeed % 2 == 0) -14f else 14f
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (won) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(horizontal = 0.dp, vertical = 0.dp)
                                .shadow(10.dp, RoundedCornerShape(10.dp), ambientColor = GoldBright, spotColor = GoldBright)
                        )
                    }
                    SpanishCardView(
                        card = card,
                        vira = vira,
                        selected = won,
                        width = cardWidth
                    )
                }
                Surface(
                    color = if (won) GoldBright else Color(0x88031C13),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = "${idx + 1}ª${if (won) "✓" else ""}",
                        fontSize = if (overlapTight) 7.5.sp else 8.5.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (won) EmeraldDeep else Color(0xFFE7F5EE),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                    )
                }
            }
        }
    }
}

/**
 * Centro auténtico de mesa: mazo de cartas apiladas con La Vira colocada
 * boca arriba y de costado (90°) asomada debajo del mazo.
 */
@Composable
private fun DeckWithViraCenter(
    vira: SpanishCard?,
    myTeam: String,
    trickWinners: List<String>,
    statusText: String,
    viraWidth: Dp,
    cardBackStyleId: String,
    isFourPlayers: Boolean,
    modifier: Modifier = Modifier
) {
    if (isFourPlayers) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            DeckAndViraStack(vira = vira, cardWidth = viraWidth, cardBackStyleId = cardBackStyleId)
            if (trickWinners.isNotEmpty()) {
                BazaDotsRow(trickWinners = trickWinners, myTeam = myTeam, compact = true)
            }
            if (statusText.isNotBlank()) {
                Surface(
                    color = Color(0x70031C13),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = statusText,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF3F9F5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DeckAndViraStack(vira = vira, cardWidth = viraWidth, cardBackStyleId = cardBackStyleId)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.Start
            ) {
                if (statusText.isNotBlank()) {
                    Surface(
                        color = Color(0x66031C13),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF5FAF7),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (trickWinners.isNotEmpty()) {
                    BazaDotsRow(trickWinners = trickWinners, myTeam = myTeam, compact = false)
                }
            }
        }
    }
}

@Composable
private fun DeckAndViraStack(
    vira: SpanishCard?,
    cardWidth: Dp,
    cardBackStyleId: String
) {
    val cardHeight = cardWidth / 0.66f
    // Sideways La Vira peeking out from underneath the stacked deck
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .width(cardWidth + cardHeight * 0.62f)
            .height(cardHeight + 6.dp)
    ) {
        if (vira != null) {
            SpanishCardView(
                card = vira,
                isVira = true,
                width = cardWidth,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = (-cardWidth * 0.14f))
                    .graphicsLayer { rotationZ = 90f }
            )
        }
        // Stacked deck (4 cards deep for tactile thick cardstock edge on the felt)
        Box(modifier = Modifier.align(Alignment.CenterStart)) {
            CardBackView(
                width = cardWidth,
                styleId = cardBackStyleId,
                modifier = Modifier
                    .offset(x = 4.5.dp, y = 4.5.dp)
                    .graphicsLayer { rotationZ = -5f }
            )
            CardBackView(
                width = cardWidth,
                styleId = cardBackStyleId,
                modifier = Modifier
                    .offset(x = 3.dp, y = 3.dp)
                    .graphicsLayer { rotationZ = -3f }
            )
            CardBackView(
                width = cardWidth,
                styleId = cardBackStyleId,
                modifier = Modifier
                    .offset(x = 1.5.dp, y = 1.5.dp)
                    .graphicsLayer { rotationZ = -1f }
            )
            CardBackView(
                width = cardWidth,
                styleId = cardBackStyleId,
                modifier = Modifier.graphicsLayer { rotationZ = 1.2f }
            )
        }
    }
}

@Composable
private fun BazaDotsRow(
    trickWinners: List<String>,
    myTeam: String,
    compact: Boolean
) {
    Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp)) {
        trickWinners.forEachIndexed { idx, w ->
            val bg = when (w) {
                myTeam -> GoldBright
                "P" -> Color(0xFFDDE7E1)
                else -> RivalCoral
            }
            Surface(color = bg, shape = CircleShape) {
                Text(
                    text = if (compact) {
                        when (w) {
                            "P" -> "P"
                            myTeam -> "${idx + 1}"
                            else -> "R"
                        }
                    } else {
                        when (w) {
                            myTeam -> "B${idx + 1}: Tú"
                            "P" -> "B${idx + 1}: Parda"
                            else -> "B${idx + 1}: Rival"
                        }
                    },
                    fontSize = if (compact) 8.sp else 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldDeep,
                    modifier = Modifier.padding(horizontal = if (compact) 4.dp else 7.dp, vertical = 1.dp)
                )
            }
        }
    }
}

/**
 * Etiqueta flotante mínima (sin cajas rectangulares alrededor de las cartas).
 */
@Composable
private fun SeatPillBadge(
    seat: TableSeatData,
    isAlly: Boolean,
    maxNameChars: Int,
    compact: Boolean = false,
    trailingLabel: String? = null
) {
    val ringColor = when {
        seat.isTurn -> GoldBright
        isAlly -> GoldBright.copy(alpha = 0.35f)
        else -> RivalCoral.copy(alpha = 0.35f)
    }
    val pillBg = if (seat.isTurn) Color(0xCC063322) else Color(0x7A031B12)
    val textColor = when {
        seat.isTurn -> GoldBright
        seat.isYou || isAlly -> Color(0xFFFFF3C4)
        else -> RivalCoral
    }
    val displayName = seat.name.take(maxNameChars)

    Surface(
        color = pillBg,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier
            .shadow(if (seat.isTurn) 6.dp else 1.dp, RoundedCornerShape(999.dp))
            .border(
                width = if (seat.isTurn) 1.4.dp else 0.7.dp,
                color = ringColor,
                shape = RoundedCornerShape(999.dp)
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 5.dp else 7.dp,
                vertical = if (compact) 2.dp else 3.dp
            )
        ) {
            // Avatar dot
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (compact) 14.dp else 16.dp)
                    .clip(CircleShape)
                    .background(if (isAlly) EmeraldFelt else CrimsonSuit)
                    .border(
                        width = if (seat.isTurn) 1.2.dp else 0.6.dp,
                        color = if (seat.isTurn) GoldBright else Color.White.copy(alpha = 0.7f),
                        shape = CircleShape
                    )
            ) {
                Text(
                    text = seat.name.firstOrNull()?.uppercaseChar()?.toString() ?: "J",
                    fontSize = if (compact) 8.sp else 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
            Text(
                text = displayName,
                fontSize = if (compact) 9.5.sp else 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (seat.isVip) {
                Surface(
                    color = GoldBright,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "VIP",
                        fontSize = if (compact) 6.5.sp else 7.2.sp,
                        lineHeight = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = EmeraldDeep,
                        modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 1.dp)
                    )
                }
            }
            if (seat.isMano) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (compact) 12.dp else 14.dp)
                        .clip(CircleShape)
                        .background(GoldBright)
                ) {
                    Text(
                        text = "M",
                        fontSize = if (compact) 7.sp else 8.sp,
                        fontWeight = FontWeight.Black,
                        color = EmeraldDeep
                    )
                }
            } else if (!trailingLabel.isNullOrBlank()) {
                Text(
                    text = "· $trailingLabel",
                    fontSize = 9.sp,
                    color = Color(0xCCDFEFE6)
                )
            }
        }
    }
}

/**
 * Globo efímero flotante sobre el asiento:
 * - Ámbar/dorado brillante para seña privada al compañero
 * - Marfil suave para reacción/frase criolla rápida
 */
@Composable
private fun SeatFloatingBubble(
    text: String?,
    isSignal: Boolean,
    compact: Boolean
) {
    AnimatedVisibility(
        visible = !text.isNullOrBlank(),
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 0.85f)
    ) {
        val bgColor = if (isSignal) Color(0xF53B2804) else Color(0xF5FFFDF5)
        val borderColor = if (isSignal) GoldBright else GoldBurnished.copy(alpha = 0.65f)
        val textColor = if (isSignal) Color(0xFFFFF0A8) else EmeraldDeep
        Surface(
            color = bgColor,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .shadow(if (isSignal) 8.dp else 4.dp, RoundedCornerShape(999.dp))
                .border(
                    width = if (isSignal) 1.5.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(999.dp)
                )
        ) {
            Text(
                text = text.orEmpty(),
                fontSize = if (compact) 8.5.sp else 9.5.sp,
                lineHeight = if (compact) 11.sp else 12.sp,
                fontWeight = if (isSignal) FontWeight.ExtraBold else FontWeight.Bold,
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(
                    horizontal = if (compact) 7.dp else 9.dp,
                    vertical = if (compact) 2.dp else 3.dp
                )
            )
        }
    }
}

/**
 * Piedras físicas (Malas y Buenas) colocadas sobre el paño cerca de los bordes.
 * Muestra un grupo compacto de 12 piedritas brillantes (terracota en Malas, dorado en Buenas).
 */
@Composable
private fun TableStonesCluster(
    score: Int,
    targetScore: Int,
    isOurTeam: Boolean,
    stonePalette: StonePalette,
    modifier: Modifier = Modifier
) {
    val isTwentyFour = targetScore >= 24
    val inBuenas = isTwentyFour && score >= 12
    val phaseCount = when {
        inBuenas -> (score - 12).coerceIn(0, 12)
        isTwentyFour -> score.coerceIn(0, 12)
        else -> score.coerceIn(0, targetScore.coerceAtLeast(1))
    }
    val totalSlots = if (isTwentyFour) 12 else targetScore.coerceIn(1, 12)
    val litTop = if (inBuenas) stonePalette.buenaLit else stonePalette.malaLit
    val litShade = if (inBuenas) stonePalette.buenaShade else stonePalette.malaShade
    val tag = when {
        inBuenas -> "B:$phaseCount"
        isTwentyFour -> "M:$phaseCount"
        else -> "$score"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
    ) {
        if (!isOurTeam) {
            Text(
                text = tag,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (inBuenas) GoldBright else Color(0xFFEBD7C2)
            )
        }
        // Two rows of 6 glossy river stones drawn on Canvas
        val cols = 6
        val rows = if (totalSlots > 6) 2 else 1
        Canvas(
            modifier = Modifier
                .width((cols * 6.4f).dp)
                .height((rows * 6.4f).dp)
        ) {
            val cellW = size.width / cols
            val cellH = size.height / rows
            val rx = minOf(cellW, cellH) * 0.42f
            val ry = minOf(cellW, cellH) * 0.34f
            for (i in 0 until totalSlots) {
                val r = i / cols
                val c = i % cols
                val cx = c * cellW + cellW / 2f
                val cy = r * cellH + cellH / 2f
                val lit = i < phaseCount
                if (lit) {
                    // Ground drop shadow on felt
                    drawOval(
                        color = Color(0x78000000),
                        topLeft = Offset(cx - rx + 0.7f, cy - ry + 1.2f),
                        size = Size(rx * 2f, ry * 2f)
                    )
                    // Glossy stone body
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFF8DF), litTop, litShade),
                            center = Offset(cx - rx * 0.3f, cy - ry * 0.35f),
                            radius = rx * 1.55f
                        ),
                        topLeft = Offset(cx - rx, cy - ry),
                        size = Size(rx * 2f, ry * 2f)
                    )
                    // Crisp specular glint dot
                    drawCircle(
                        color = Color(0xCCFFFFFF),
                        radius = (rx * 0.24f).coerceAtLeast(0.8f),
                        center = Offset(cx - rx * 0.30f, cy - ry * 0.28f)
                    )
                } else {
                    drawOval(
                        color = StoneEmpty,
                        topLeft = Offset(cx - rx * 0.80f, cy - ry * 0.80f),
                        size = Size(rx * 1.60f, ry * 1.60f)
                    )
                    drawOval(
                        color = Color(0x3CD6EDE3),
                        topLeft = Offset(cx - rx * 0.80f, cy - ry * 0.80f),
                        size = Size(rx * 1.60f, ry * 1.60f),
                        style = Stroke(width = 0.65.dp.toPx())
                    )
                }
            }
        }
        if (isOurTeam) {
            Text(
                text = tag,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (inBuenas) GoldBright else Color(0xFFEBD7C2)
            )
        }
    }
}
