package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.drawBehind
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
    interactionSource: MutableInteractionSource? = null,
    onClick: (() -> Unit)? = null
) {
    val piece = vira?.let { TrucoEngine.pieceType(card, it) } ?: PieceType.NONE
    val isSpecialCard = isVira || piece != PieceType.NONE
    val borderColor = when {
        selected -> GoldBright
        isVira -> GoldBurnished
        piece != PieceType.NONE -> GoldBright
        else -> Color(0xFFB59F7E)
    }
    val borderWidth = if (selected || isSpecialCard) 2.2.dp else 1.2.dp
    val accent = suitColor(card.suit)
    val clickMod = if (onClick != null) {
        if (interactionSource != null) {
            Modifier.clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
        } else {
            Modifier.clickable(onClick = onClick)
        }
    } else Modifier
    val cornerRadius = (width.value * 0.125f).coerceIn(6f, 12f).dp
    val innerPad = (width.value * 0.048f).coerceIn(2f, 4.5f).dp
    val isTiny = width < 48.dp
    val showCornerMiniPip = width >= 56.dp

    val shimmerOffset = if (isSpecialCard) {
        val infiniteTransition = rememberInfiniteTransition(label = "card_shimmer")
        val progress by infiniteTransition.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_x"
        )
        progress
    } else {
        -2f
    }

    val edgeDepth = if (isTiny) 1.4.dp else 2.2.dp

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = Color(0xFFFCF7E6),
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (selected) 9.dp else if (isSpecialCard) 5.5.dp else 3.5.dp,
        modifier = modifier
            .width(width)
            .aspectRatio(0.66f)
            .drawBehind {
                // Cardstock physical thickness bevel along bottom-right rim
                val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                drawRoundRect(
                    color = Color(0xFFB8A382),
                    topLeft = Offset(edgeDepth.toPx() * 0.55f, edgeDepth.toPx()),
                    size = size,
                    cornerRadius = cr
                )
            }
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
            // Subtle embossed linen-paper grain + top-left satin sheen
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = (size.width / 11f).coerceAtLeast(3.5f)
                var pos = -size.height
                while (pos < size.width + size.height) {
                    drawLine(
                        color = Color(0x0A6F522B),
                        start = Offset(pos, 0f),
                        end = Offset(pos + size.height * 0.65f, size.height),
                        strokeWidth = 0.6.dp.toPx()
                    )
                    pos += step
                }
                // Satin top-left specular highlight
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0x28FFFFFF), Color.Transparent),
                        start = Offset.Zero,
                        end = Offset(size.width * 0.65f, size.height * 0.45f)
                    ),
                    size = size
                )
                // Gilded sheen sweep on Vira / Perico / Perica
                if (isSpecialCard && shimmerOffset > -1.2f) {
                    val bandCenter = size.width * shimmerOffset
                    val bandW = size.width * 0.46f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0x38FFE89E),
                                Color(0x52FFF9DC),
                                Color(0x38FFE89E),
                                Color.Transparent
                            ),
                            start = Offset(bandCenter - bandW, 0f),
                            end = Offset(bandCenter + bandW, size.height)
                        ),
                        size = size
                    )
                }
            }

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
    val isRoyalBack = styleId == "back_vip_royal" || styleId == "back_ebony_gold"
    val borderCol = when (styleId) {
        "back_vip_royal" -> Color(0xFFF3CF65)
        "back_ebony_gold" -> Color(0xFFD4AF37)
        else -> Color(0xFFC4B091)
    }
    val edgeCol = if (isRoyalBack) Color(0xFF8C6B1D) else Color(0xFFA6906F)
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = if (isRoyalBack) Color(0xFF141816) else Color(0xFFFCF7E8),
        border = BorderStroke(if (isRoyalBack) 1.3.dp else 1.dp, borderCol),
        shadowElevation = if (isRoyalBack) 4.dp else 2.5.dp,
        modifier = modifier
            .width(width)
            .aspectRatio(0.66f)
            .drawBehind {
                val depth = if (width < 30.dp) 1.dp.toPx() else 1.8.dp.toPx()
                drawRoundRect(
                    color = edgeCol,
                    topLeft = Offset(depth * 0.5f, depth),
                    size = size,
                    cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                )
            }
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
                "back_vip_royal" -> {
                    // Royal Club Criollo VIP card back: deep emerald-mahogany velvet & gold crown filigree
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF185A41), Color(0xFF0B2E22), Color(0xFF1E130B)),
                            center = Offset(cx, cy),
                            radius = h * 0.72f
                        ),
                        size = size,
                        cornerRadius = cr
                    )
                    drawBackLattice(w, h, Color(0x4AF6D365), (w * 0.022f).coerceAtLeast(0.45f))
                    // Outer double gilt border
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFFFEAA0), Color(0xFFD4AF37), Color(0xFFFFEAA0))
                        ),
                        topLeft = Offset(w * 0.06f, h * 0.045f),
                        size = Size(w * 0.88f, h * 0.91f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                        style = Stroke(width = frameStroke * 1.15f)
                    )
                    drawRoundRect(
                        color = Color(0xCCF6D365),
                        topLeft = Offset(w * 0.12f, h * 0.085f),
                        size = Size(w * 0.76f, h * 0.83f),
                        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
                        style = Stroke(width = (frameStroke * 0.55f).coerceAtLeast(0.4f))
                    )
                    // Corner royal rosettes
                    val roR = (w * 0.055f).coerceAtLeast(0.9f)
                    for (rx in listOf(w * 0.21f, w * 0.79f)) {
                        for (ry in listOf(h * 0.15f, h * 0.85f)) {
                            drawCircle(Color(0xFFFFE594), radius = roR, center = Offset(rx, ry))
                            drawCircle(Color(0xFF0E3B2B), radius = roR * 0.5f, center = Offset(rx, ry))
                        }
                    }
                    // Central royal medallion with golden star + crown
                    drawCircle(color = Color(0xFF1F120A), radius = w * 0.27f, center = Offset(cx, cy))
                    drawCircle(
                        brush = Brush.linearGradient(listOf(Color(0xFFFFF0B8), Color(0xFFC99824))),
                        radius = w * 0.27f,
                        center = Offset(cx, cy),
                        style = Stroke(width = frameStroke * 1.15f)
                    )
                    drawCompassStar(cx, cy, w * 0.21f, w * 0.08f, Color(0xFFF6D365))
                    // Tiny royal crown emblem centered
                    val crown = Path().apply {
                        val cw = w * 0.18f
                        val ch = w * 0.12f
                        moveTo(cx - cw, cy + ch * 0.55f)
                        lineTo(cx - cw * 1.1f, cy - ch * 0.35f)
                        lineTo(cx - cw * 0.42f, cy + ch * 0.08f)
                        lineTo(cx, cy - ch * 0.65f)
                        lineTo(cx + cw * 0.42f, cy + ch * 0.08f)
                        lineTo(cx + cw * 1.1f, cy - ch * 0.35f)
                        lineTo(cx + cw, cy + ch * 0.55f)
                        close()
                    }
                    drawPath(crown, color = Color(0xFFFFF3C4))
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
                    .height(11.dp)
                    .shadow(if (lit) 3.dp else 0.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        if (lit) {
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x88FFFFFF),
                                    bg,
                                    bg.copy(alpha = 0.85f)
                                )
                            )
                        } else {
                            Brush.verticalGradient(listOf(bg.copy(alpha = 0.65f), bg))
                        }
                    )
                    .border(
                        width = if (lit) 0.7.dp else 0.5.dp,
                        color = if (lit) Color(0x66FFF4CC) else Color(0x28000000),
                        shape = CircleShape
                    )
            )
            if (i == 6 && total == 12) {
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}
