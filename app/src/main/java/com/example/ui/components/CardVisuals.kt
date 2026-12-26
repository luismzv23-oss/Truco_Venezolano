package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.PieceType
import com.example.domain.SpanishCard
import com.example.domain.SpanishSuit
import com.example.domain.TrucoEngine
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldBurnished
import com.example.ui.theme.SuitBastos
import com.example.ui.theme.SuitCopas
import com.example.ui.theme.SuitEspadas
import com.example.ui.theme.SuitOros

fun suitColor(suit: SpanishSuit): Color = when (suit) {
    SpanishSuit.OROS -> SuitOros
    SpanishSuit.COPAS -> SuitCopas
    SpanishSuit.ESPADAS -> SuitEspadas
    SpanishSuit.BASTOS -> SuitBastos
}

@Composable
fun SuitGlyph(
    suit: SpanishSuit,
    modifier: Modifier = Modifier,
    tint: Color = suitColor(suit)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        when (suit) {
            SpanishSuit.OROS -> {
                drawCircle(color = tint, radius = minOf(w, h) * 0.44f, center = Offset(cx, cy))
                drawCircle(
                    color = Color(0xFFFFF4D2),
                    radius = minOf(w, h) * 0.28f,
                    center = Offset(cx, cy),
                    style = Stroke(width = minOf(w, h) * 0.08f)
                )
                drawCircle(color = Color(0xFFFFF4D2), radius = minOf(w, h) * 0.09f, center = Offset(cx, cy))
            }
            SpanishSuit.COPAS -> {
                val bowl = Path().apply {
                    moveTo(w * 0.18f, h * 0.16f)
                    lineTo(w * 0.82f, h * 0.16f)
                    cubicTo(w * 0.84f, h * 0.56f, w * 0.62f, h * 0.60f, cx, h * 0.60f)
                    cubicTo(w * 0.38f, h * 0.60f, w * 0.16f, h * 0.56f, w * 0.18f, h * 0.16f)
                    close()
                }
                drawPath(bowl, color = tint)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - w * 0.08f, h * 0.56f),
                    size = Size(w * 0.16f, h * 0.24f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.24f, h * 0.78f),
                    size = Size(w * 0.52f, h * 0.12f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawLine(
                    color = Color(0xFFFFE5A8),
                    start = Offset(w * 0.24f, h * 0.26f),
                    end = Offset(w * 0.76f, h * 0.26f),
                    strokeWidth = h * 0.07f
                )
            }
            SpanishSuit.ESPADAS -> {
                val blade = Path().apply {
                    moveTo(cx, h * 0.08f)
                    lineTo(w * 0.61f, h * 0.28f)
                    lineTo(w * 0.56f, h * 0.68f)
                    lineTo(w * 0.44f, h * 0.68f)
                    lineTo(w * 0.39f, h * 0.28f)
                    close()
                }
                drawPath(blade, color = tint)
                drawRoundRect(
                    color = GoldBurnished,
                    topLeft = Offset(w * 0.22f, h * 0.65f),
                    size = Size(w * 0.56f, h * 0.09f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - w * 0.07f, h * 0.73f),
                    size = Size(w * 0.14f, h * 0.16f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawCircle(color = GoldBurnished, radius = w * 0.09f, center = Offset(cx, h * 0.90f))
            }
            SpanishSuit.BASTOS -> {
                val club = Path().apply {
                    moveTo(w * 0.42f, h * 0.90f)
                    lineTo(w * 0.58f, h * 0.90f)
                    lineTo(w * 0.66f, h * 0.24f)
                    cubicTo(w * 0.68f, h * 0.06f, w * 0.32f, h * 0.06f, w * 0.34f, h * 0.24f)
                    close()
                }
                drawPath(club, color = tint)
                drawOval(
                    color = Color(0xFF74C69D),
                    topLeft = Offset(w * 0.22f, h * 0.38f),
                    size = Size(w * 0.20f, h * 0.12f)
                )
                drawOval(
                    color = Color(0xFF74C69D),
                    topLeft = Offset(w * 0.58f, h * 0.50f),
                    size = Size(w * 0.20f, h * 0.12f)
                )
            }
        }
    }
}

@Composable
fun SpanishCardView(
    card: SpanishCard,
    modifier: Modifier = Modifier,
    vira: SpanishCard? = null,
    isVira: Boolean = false,
    selected: Boolean = false,
    width: Dp = 84.dp,
    onClick: (() -> Unit)? = null
) {
    val piece = vira?.let { TrucoEngine.pieceType(card, it) } ?: PieceType.NONE
    val borderColor = when {
        selected -> GoldBright
        isVira -> GoldBurnished
        piece != PieceType.NONE -> GoldBright
        else -> Color(0xFFB59F7E)
    }
    val borderWidth = if (selected || isVira || piece != PieceType.NONE) 2.2.dp else 1.2.dp
    val accent = suitColor(card.suit)
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    val cornerRadius = (width.value * 0.125f).coerceIn(6f, 12f).dp
    val innerPad = (width.value * 0.048f).coerceIn(2f, 4.5f).dp
    val isTiny = width < 48.dp
    val showCornerMiniPip = width >= 56.dp

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = Color(0xFFFCF7E6),
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (selected) 8.dp else 3.5.dp,
        modifier = modifier
            .width(width)
            .aspectRatio(0.66f)
            .then(clickMod)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFFDF4),
                            Color(0xFFFAF2DC),
                            Color(0xFFF1E3C3)
                        )
                    )
                )
                .padding(innerPad)
        ) {
            // Authentic Spanish deck double-fillet pinta border (0/1/2/3 cuts)
            SpanishPintaBorder(
                suit = card.suit,
                modifier = Modifier.fillMaxSize()
            )

            // Full illustrated Spanish card artwork inside the pinta frame
            SpanishCardFaceArt(
                card = card,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isTiny) 2.dp else 5.5.dp,
                        vertical = if (isTiny) 4.dp else 8.5.dp
                    )
            )

            // Top-left classic serif rank + subtle mini suit emblem
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = if (isTiny) 0.5.dp else 1.5.dp, top = if (isTiny) 0.dp else 1.dp)
                    .background(Color(0xECFCF7E8), RoundedCornerShape(4.dp))
                    .padding(horizontal = if (isTiny) 1.5.dp else 2.5.dp, vertical = 0.5.dp)
            ) {
                Text(
                    text = card.shortRank,
                    fontFamily = FrauncesFontFamily,
                    fontSize = (width.value * 0.19f).coerceAtLeast(8.5f).sp,
                    lineHeight = (width.value * 0.195f).coerceAtLeast(9f).sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                if (showCornerMiniPip) {
                    SuitGlyph(
                        suit = card.suit,
                        modifier = Modifier.size((width.value * 0.115f).coerceIn(7f, 11f).dp)
                    )
                }
            }

            // Bottom-right mirrored 180° rank + mini suit emblem (authentic playing-card index)
            if (!isTiny) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 1.5.dp, bottom = 1.dp)
                        .graphicsLayer { rotationZ = 180f }
                        .background(Color(0xECFCF7E8), RoundedCornerShape(4.dp))
                        .padding(horizontal = 2.5.dp, vertical = 0.5.dp)
                ) {
                    Text(
                        text = card.shortRank,
                        fontFamily = FrauncesFontFamily,
                        fontSize = (width.value * 0.165f).coerceAtLeast(8f).sp,
                        lineHeight = (width.value * 0.17f).coerceAtLeast(8.5f).sp,
                        fontWeight = FontWeight.Bold,
                        color = accent.copy(alpha = 0.92f)
                    )
                    if (showCornerMiniPip) {
                        SuitGlyph(
                            suit = card.suit,
                            modifier = Modifier.size((width.value * 0.098f).coerceIn(6f, 9.5f).dp)
                        )
                    }
                }
            }

            // Subtle corner badge for Vira / Perico / Perica
            if (isVira || piece != PieceType.NONE) {
                val badgeText = when {
                    isVira -> "VIRA"
                    piece == PieceType.PERICO -> "PERICO"
                    else -> "PERICA"
                }
                val badgeBg = when {
                    isVira -> EmeraldFelt
                    piece == PieceType.PERICO -> GoldBright
                    else -> Color(0xFFD97706)
                }
                val badgeFg = if (isVira) Color.White else EspressoInk
                Surface(
                    color = badgeBg,
                    border = BorderStroke(0.8.dp, Color(0x88FFFFFF)),
                    shape = RoundedCornerShape(999.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(1.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = (width.value * 0.082f).coerceAtLeast(6.2f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.3.sp,
                        color = badgeFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 0.5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CardBackView(
    modifier: Modifier = Modifier,
    width: Dp = 32.dp,
    styleId: String = "back_classic"
) {
    val cornerRadius = (width.value * 0.13f).coerceIn(3f, 10f).dp
    val borderCol = if (styleId == "back_ebony_gold") Color(0xFFD4AF37) else Color(0xFFC4B091)
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = if (styleId == "back_ebony_gold") Color(0xFF141416) else Color(0xFFFCF7E8),
        border = BorderStroke(1.dp, borderCol),
        shadowElevation = 2.5.dp,
        modifier = modifier
            .width(width)
            .aspectRatio(0.66f)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding((width.value * 0.068f).coerceAtLeast(1.4f).dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val cr = CornerRadius(w * 0.08f, w * 0.08f)
            val frameStroke = (w * 0.036f).coerceAtLeast(0.65f)

            when (styleId) {
                "back_tricolor" -> {
                    drawRoundRect(color = Color(0xFFC6162A), size = size, cornerRadius = cr)
                    drawRect(color = Color(0xFFF6C90E), topLeft = Offset.Zero, size = Size(w, h * 0.34f))
                    drawRect(color = Color(0xFF00247D), topLeft = Offset(0f, h * 0.34f), size = Size(w, h * 0.33f))
                    val arcR = (w * 0.29f).coerceAtLeast(3f)
                    for (i in 0 until 8) {
                        val angle = Math.toRadians(205.0 + i * (130.0 / 7.0))
                        val sx = cx + (kotlin.math.cos(angle) * arcR).toFloat()
                        val sy = cy + (kotlin.math.sin(angle) * arcR * 0.7f).toFloat() + h * 0.04f
                        drawCircle(color = Color.White, radius = (w * 0.045f).coerceAtLeast(0.8f), center = Offset(sx, sy))
                    }
                    drawRoundRect(
                        color = GoldHighlight,
                        topLeft = Offset(w * 0.06f, h * 0.04f),
                        size = Size(w * 0.88f, h * 0.92f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                        style = Stroke(width = frameStroke)
                    )
                    drawRoundRect(
                        color = Color(0x88FFF6CC),
                        topLeft = Offset(w * 0.12f, h * 0.08f),
                        size = Size(w * 0.76f, h * 0.84f),
                        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
                        style = Stroke(width = (frameStroke * 0.55f).coerceAtLeast(0.4f))
                    )
                }
                "back_cuatro" -> {
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color(0xFF178058), Color(0xFF053623))),
                        size = size,
                        cornerRadius = cr
                    )
                    for (i in 0 until 16) {
                        val angle = Math.toRadians(i * 22.5)
                        val ex = cx + (kotlin.math.cos(angle) * w * 0.45f).toFloat()
                        val ey = cy + (kotlin.math.sin(angle) * w * 0.45f).toFloat()
                        drawLine(
                            GoldHighlight.copy(alpha = 0.34f),
                            Offset(cx, cy),
                            Offset(ex, ey),
                            strokeWidth = (w * 0.025f).coerceAtLeast(0.5f),
                            cap = StrokeCap.Round
                        )
                    }
                    drawRoundRect(
                        color = GoldHighlight.copy(alpha = 0.85f),
                        topLeft = Offset(w * 0.07f, h * 0.05f),
                        size = Size(w * 0.86f, h * 0.90f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                        style = Stroke(width = frameStroke)
                    )
                    drawCircle(color = Color(0xFF0A4730), radius = w * 0.25f, center = Offset(cx, cy))
                    drawCircle(color = GoldHighlight, radius = w * 0.25f, center = Offset(cx, cy), style = Stroke(width = frameStroke))
                    drawCompassStar(cx, cy, w * 0.20f, w * 0.08f, GoldHighlight)
                }
                "back_ebony_gold" -> {
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color(0xFF2B2B30), Color(0xFF0D0D0F))),
                        size = size,
                        cornerRadius = cr
                    )
                    drawBackLattice(w, h, Color(0x40FFE082), (w * 0.022f).coerceAtLeast(0.45f))
                    drawRoundRect(
                        color = Color(0xFFFFE082),
                        topLeft = Offset(w * 0.07f, h * 0.05f),
                        size = Size(w * 0.86f, h * 0.90f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                        style = Stroke(width = frameStroke)
                    )
                    drawCircle(color = Color(0xFF141416), radius = w * 0.23f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFFFFE082), radius = w * 0.23f, center = Offset(cx, cy), style = Stroke(width = frameStroke))
                    drawCompassStar(cx, cy, w * 0.19f, w * 0.07f, Color(0xFFFFE082))
                }
                else -> {
                    // Authentic ornate crimson-burgundy Spanish deck card back
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFAA1E26), Color(0xFF771219), Color(0xFF530B10)),
                            center = Offset(cx, cy),
                            radius = h * 0.7f
                        ),
                        size = size,
                        cornerRadius = cr
                    )
                    drawBackLattice(w, h, GoldHighlight.copy(alpha = 0.30f), (w * 0.022f).coerceAtLeast(0.45f))
                    // Outer & inner gilt frames
                    drawRoundRect(
                        color = GoldHighlight.copy(alpha = 0.90f),
                        topLeft = Offset(w * 0.07f, h * 0.05f),
                        size = Size(w * 0.86f, h * 0.90f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                        style = Stroke(width = frameStroke)
                    )
                    drawRoundRect(
                        color = GoldBrightCard.copy(alpha = 0.65f),
                        topLeft = Offset(w * 0.13f, h * 0.09f),
                        size = Size(w * 0.74f, h * 0.82f),
                        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
                        style = Stroke(width = (frameStroke * 0.55f).coerceAtLeast(0.4f))
                    )
                    // Corner gilt rosettes
                    val roR = (w * 0.048f).coerceAtLeast(0.9f)
                    for (rx in listOf(w * 0.21f, w * 0.79f)) {
                        for (ry in listOf(h * 0.15f, h * 0.85f)) {
                            drawCircle(GoldHighlight.copy(alpha = 0.90f), radius = roR, center = Offset(rx, ry))
                            drawCircle(Color(0xFF771219), radius = roR * 0.48f, center = Offset(rx, ry))
                        }
                    }
                    // Central filigree medallion with 8-point star
                    drawCircle(color = Color(0xFF5D0D13), radius = w * 0.25f, center = Offset(cx, cy))
                    drawCircle(color = GoldHighlight, radius = w * 0.25f, center = Offset(cx, cy), style = Stroke(width = frameStroke))
                    drawCompassStar(cx, cy, w * 0.21f, w * 0.08f, GoldHighlight)
                    drawCircle(color = RubyBright, radius = w * 0.06f, center = Offset(cx, cy))
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBackLattice(
    w: Float,
    h: Float,
    color: Color,
    strokeW: Float
) {
    val step = (w / 4.2f).coerceAtLeast(3f)
    var offset = -h
    while (offset < w + h) {
        drawLine(color, Offset(offset, 0f), Offset(offset + h, h), strokeWidth = strokeW)
        drawLine(color, Offset(offset + h, 0f), Offset(offset, h), strokeWidth = strokeW)
        offset += step
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCompassStar(
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float,
    color: Color
) {
    val star = Path()
    for (i in 0 until 16) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = Math.toRadians(i * 22.5 - 90.0)
        val px = cx + (kotlin.math.cos(angle) * r).toFloat()
        val py = cy + (kotlin.math.sin(angle) * r).toFloat()
        if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
    }
    star.close()
    drawPath(star, color = color)
}

/**
 * Tablero visual de piedras (24 piedras = 12 Malas + 12 Buenas; o 12 piedras).
 * Representa las piedras tradicionales venezolanas agrupadas visualmente.
 */
@Composable
fun PiedrasBoard(
    score: Int,
    targetScore: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val malasMax = if (targetScore == 24) 12 else targetScore
    val inBuenas = targetScore == 24 && score >= 12
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (targetScore == 24) "Malas (1–12)" else "Piedras (1–$targetScore)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (targetScore == 24) {
                Surface(
                    color = if (inBuenas) accentColor.copy(alpha = 0.18f) else Color.Transparent,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (inBuenas) "EN BUENAS" else "EN MALAS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (inBuenas) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        PiedraRow(
            count = score.coerceAtMost(malasMax),
            total = malasMax,
            filledColor = accentColor
        )
        if (targetScore == 24) {
            Text(
                text = "Buenas (13–24)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PiedraRow(
                count = (score - 12).coerceIn(0, 12),
                total = 12,
                filledColor = GoldBright
            )
        }
    }
}

@Composable
private fun PiedraRow(count: Int, total: Int, filledColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..total) {
            val lit = i <= count
            val bg by animateColorAsState(
                targetValue = if (lit) filledColor else MaterialTheme.colorScheme.surfaceContainerHighest,
                animationSpec = spring(),
                label = "piedra_$i"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .shadow(if (lit) 2.dp else 0.dp, CircleShape)
                    .clip(CircleShape)
                    .background(bg)
            )
            if (i == 6 && total == 12) {
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}
