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
import androidx.compose.ui.graphics.drawscope.Stroke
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
        else -> Color(0xFFCBBBA0)
    }
    val borderWidth = if (selected || isVira || piece != PieceType.NONE) 2.2.dp else 1.1.dp
    val accent = suitColor(card.suit)
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    val cornerRadius = (width.value * 0.13f).coerceIn(6f, 12f).dp
    val innerPad = (width.value * 0.055f).coerceIn(2f, 5f).dp
    val isTiny = width < 48.dp

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = Color(0xFFFCF7E8),
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (selected) 7.dp else 3.dp,
        modifier = modifier
            .width(width)
            .aspectRatio(0.66f)
            .then(clickMod)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(innerPad)) {
            // Authentic Spanish deck pinta border (0/1/2/3 gaps)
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
                        horizontal = if (isTiny) 2.dp else 5.dp,
                        vertical = if (isTiny) 4.dp else 8.dp
                    )
            )

            // Top-left rank with subtle ivory backing for readability
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 1.dp, top = 0.dp)
                    .background(Color(0xEEFCF7E8), RoundedCornerShape(4.dp))
                    .padding(horizontal = if (isTiny) 1.5.dp else 3.dp)
            ) {
                Text(
                    text = card.shortRank,
                    fontSize = (width.value * 0.20f).coerceAtLeast(8.5f).sp,
                    lineHeight = (width.value * 0.21f).coerceAtLeast(9.5f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }

            // Bottom-right rank (mirrored reference)
            if (!isTiny) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 1.dp, bottom = 0.dp)
                        .background(Color(0xEEFCF7E8), RoundedCornerShape(4.dp))
                        .padding(horizontal = 3.dp)
                ) {
                    Text(
                        text = card.shortRank,
                        fontSize = (width.value * 0.16f).coerceAtLeast(8f).sp,
                        lineHeight = (width.value * 0.17f).coerceAtLeast(9f).sp,
                        fontWeight = FontWeight.Bold,
                        color = accent.copy(alpha = 0.90f)
                    )
                }
            }

            // Badge for Vira / Perico / Perica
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
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(1.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = (width.value * 0.088f).coerceAtLeast(6.5f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp)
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
    val cornerRadius = (width.value * 0.14f).coerceIn(3f, 10f).dp
    val borderCol = if (styleId == "back_ebony_gold") Color(0xFFD4AF37) else Color(0xFFCBBBA0)
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = if (styleId == "back_ebony_gold") Color(0xFF151517) else Color(0xFFFAF4E6),
        border = BorderStroke(1.dp, borderCol),
        shadowElevation = 2.dp,
        modifier = modifier
            .width(width)
            .aspectRatio(0.66f)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding((width.value * 0.07f).coerceAtLeast(1.5f).dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val cr = CornerRadius(w * 0.08f, w * 0.08f)

            when (styleId) {
                "back_tricolor" -> {
                    // Venezuelan tricolor stripes + arc of 8 white stars
                    drawRoundRect(color = Color(0xFFCF142B), size = size, cornerRadius = cr)
                    drawRect(color = Color(0xFFFFCC00), topLeft = Offset.Zero, size = Size(w, h * 0.34f))
                    drawRect(color = Color(0xFF00247D), topLeft = Offset(0f, h * 0.34f), size = Size(w, h * 0.33f))
                    val arcR = (w * 0.28f).coerceAtLeast(3f)
                    for (i in 0 until 8) {
                        val angle = Math.toRadians(205.0 + i * (130.0 / 7.0))
                        val sx = cx + (kotlin.math.cos(angle) * arcR).toFloat()
                        val sy = cy + (kotlin.math.sin(angle) * arcR * 0.7f).toFloat() + h * 0.06f
                        drawCircle(color = Color.White, radius = (w * 0.045f).coerceAtLeast(0.8f), center = Offset(sx, sy))
                    }
                    drawRoundRect(
                        color = GoldBright.copy(alpha = 0.85f),
                        topLeft = Offset(w * 0.06f, h * 0.04f),
                        size = Size(w * 0.88f, h * 0.92f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                        style = Stroke(width = (w * 0.04f).coerceAtLeast(0.7f))
                    )
                }
                "back_cuatro" -> {
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color(0xFF147A53), Color(0xFF063B27))),
                        size = size,
                        cornerRadius = cr
                    )
                    // Sunburst rays
                    for (i in 0 until 12) {
                        val angle = Math.toRadians(i * 30.0)
                        val ex = cx + (kotlin.math.cos(angle) * w * 0.42f).toFloat()
                        val ey = cy + (kotlin.math.sin(angle) * w * 0.42f).toFloat()
                        drawLine(GoldBright.copy(alpha = 0.35f), Offset(cx, cy), Offset(ex, ey), strokeWidth = (w * 0.03f).coerceAtLeast(0.6f))
                    }
                    drawCircle(color = Color(0xFF0B4D34), radius = w * 0.24f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFFFFD54F), radius = w * 0.24f, center = Offset(cx, cy), style = Stroke(width = (w * 0.045f).coerceAtLeast(0.7f)))
                    drawCircle(color = Color(0xFFFFD54F), radius = w * 0.10f, center = Offset(cx, cy))
                }
                "back_ebony_gold" -> {
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color(0xFF28282C), Color(0xFF0E0E10))),
                        size = size,
                        cornerRadius = cr
                    )
                    val step = (w / 3.5f).coerceAtLeast(3f)
                    val strokeW = (w * 0.025f).coerceAtLeast(0.5f)
                    var offset = -h
                    while (offset < w + h) {
                        drawLine(Color(0x44FFE082), Offset(offset, 0f), Offset(offset + h, h), strokeWidth = strokeW)
                        drawLine(Color(0x44FFE082), Offset(offset + h, 0f), Offset(offset, h), strokeWidth = strokeW)
                        offset += step
                    }
                    drawRoundRect(
                        color = Color(0xFFFFE082),
                        topLeft = Offset(w * 0.07f, h * 0.05f),
                        size = Size(w * 0.86f, h * 0.90f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                        style = Stroke(width = (w * 0.045f).coerceAtLeast(0.7f))
                    )
                    drawCircle(color = Color(0xFFFFE082), radius = w * 0.18f, center = Offset(cx, cy), style = Stroke(width = (w * 0.045f).coerceAtLeast(0.7f)))
                    drawCircle(color = Color(0xFFFFE082), radius = w * 0.07f, center = Offset(cx, cy))
                }
                else -> {
                    // Classic Spanish deck crimson-burgundy back
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color(0xFF9E1B22), Color(0xFF6B1016))),
                        size = size,
                        cornerRadius = cr
                    )
                    val step = (w / 4f).coerceAtLeast(3f)
                    val latticeColor = GoldBright.copy(alpha = 0.34f)
                    val strokeW = (w * 0.025f).coerceAtLeast(0.5f)
                    var offset = -h
                    while (offset < w + h) {
                        drawLine(latticeColor, Offset(offset, 0f), Offset(offset + h, h), strokeWidth = strokeW)
                        drawLine(latticeColor, Offset(offset + h, 0f), Offset(offset, h), strokeWidth = strokeW)
                        offset += step
                    }
                    drawRoundRect(
                        color = GoldBright.copy(alpha = 0.85f),
                        topLeft = Offset(w * 0.08f, h * 0.06f),
                        size = Size(w * 0.84f, h * 0.88f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                        style = Stroke(width = (w * 0.045f).coerceAtLeast(0.7f))
                    )
                    drawCircle(color = Color(0xFF6B1016), radius = w * 0.22f, center = Offset(cx, cy))
                    drawCircle(color = GoldBright, radius = w * 0.22f, center = Offset(cx, cy), style = Stroke(width = (w * 0.045f).coerceAtLeast(0.7f)))
                    drawCircle(color = GoldBright.copy(alpha = 0.85f), radius = w * 0.09f, center = Offset(cx, cy))
                }
            }
        }
    }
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
