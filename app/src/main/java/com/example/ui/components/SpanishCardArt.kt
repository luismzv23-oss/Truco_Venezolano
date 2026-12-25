package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.domain.SpanishCard
import com.example.domain.SpanishSuit
import kotlin.math.cos
import kotlin.math.sin

private val InkDark = Color(0xFF261B12)
private val GoldLight = Color(0xFFFFE58A)
private val GoldMid = Color(0xFFD89F1F)
private val GoldDark = Color(0xFF8C5D08)
private val RubyLight = Color(0xFFE03E3A)
private val RubyMid = Color(0xFFB52126)
private val RubyDark = Color(0xFF751215)
private val SteelLight = Color(0xFFBBD3EA)
private val SteelMid = Color(0xFF3E6E99)
private val SteelDark = Color(0xFF1A3A59)
private val WoodLight = Color(0xFFA96B3A)
private val WoodMid = Color(0xFF6B3F1D)
private val WoodDark = Color(0xFF3E220D)
private val LeafLight = Color(0xFF53B87A)
private val LeafDark = Color(0xFF246B43)
private val SkinTone = Color(0xFFF0C79E)
private val RoyalBlue = Color(0xFF1E4F86)
private val RoyalGreen = Color(0xFF1D6B4A)
private val CreamHorse = Color(0xFFF3E9D7)
private val BayHorse = Color(0xFF7C4A28)

/**
 * Dibuja la "pinta" clásica de la baraja española:
 * Oros: 0 cortes (línea continua), Copas: 1 corte, Espadas: 2 cortes, Bastos: 3 cortes.
 */
@Composable
fun SpanishPintaBorder(
    suit: SpanishSuit,
    modifier: Modifier = Modifier
) {
    val lineColor = InkDark.copy(alpha = 0.62f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = (minOf(w, h) * 0.045f).coerceAtLeast(1.5f)
        val strokeW = (minOf(w, h) * 0.018f).coerceAtLeast(0.8f)

        val gaps = when (suit) {
            SpanishSuit.OROS -> 0
            SpanishSuit.COPAS -> 1
            SpanishSuit.ESPADAS -> 2
            SpanishSuit.BASTOS -> 3
        }

        // Side vertical lines (continuous)
        drawLine(lineColor, Offset(pad, pad), Offset(pad, h - pad), strokeWidth = strokeW)
        drawLine(lineColor, Offset(w - pad, pad), Offset(w - pad, h - pad), strokeWidth = strokeW)

        // Top & Bottom horizontal lines with authentic pinta gaps
        drawHorizontalPintaLine(pad, w - pad, pad, gaps, lineColor, strokeW)
        drawHorizontalPintaLine(pad, w - pad, h - pad, gaps, lineColor, strokeW)
    }
}

private fun DrawScope.drawHorizontalPintaLine(
    xStart: Float,
    xEnd: Float,
    y: Float,
    gaps: Int,
    color: Color,
    strokeW: Float
) {
    if (gaps == 0) {
        drawLine(color, Offset(xStart, y), Offset(xEnd, y), strokeWidth = strokeW)
        return
    }
    val span = xEnd - xStart
    val gapW = span * 0.09f
    val segCount = gaps + 1
    val segW = (span - gapW * gaps) / segCount
    var cursor = xStart
    repeat(segCount) { i ->
        drawLine(color, Offset(cursor, y), Offset(cursor + segW, y), strokeWidth = strokeW)
        cursor += segW + gapW
    }
}

/**
 * Dibuja la cara ilustrada completa de una carta española (1–7, Sota 10, Caballo 11, Rey 12).
 */
@Composable
fun SpanishCardFaceArt(
    card: SpanishCard,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when (card.rank) {
            1 -> drawAceArtwork(card.suit, w, h)
            2 -> drawNumberPips(card.suit, w, h, listOf(
                PipPos(0.5f, 0.27f, 0f),
                PipPos(0.5f, 0.73f, if (card.suit == SpanishSuit.OROS) 0f else 180f)
            ), pipScale = 0.36f)
            3 -> drawNumberPips(card.suit, w, h, listOf(
                PipPos(0.5f, 0.20f, 0f),
                PipPos(0.5f, 0.50f, 0f),
                PipPos(0.5f, 0.80f, if (card.suit == SpanishSuit.OROS) 0f else 180f)
            ), pipScale = 0.31f)
            4 -> drawNumberPips(card.suit, w, h, listOf(
                PipPos(0.30f, 0.27f, 0f), PipPos(0.70f, 0.27f, 0f),
                PipPos(0.30f, 0.73f, if (card.suit == SpanishSuit.OROS) 0f else 180f),
                PipPos(0.70f, 0.73f, if (card.suit == SpanishSuit.OROS) 0f else 180f)
            ), pipScale = 0.30f)
            5 -> drawNumberPips(card.suit, w, h, listOf(
                PipPos(0.28f, 0.24f, 0f), PipPos(0.72f, 0.24f, 0f),
                PipPos(0.50f, 0.50f, 0f),
                PipPos(0.28f, 0.76f, if (card.suit == SpanishSuit.OROS) 0f else 180f),
                PipPos(0.72f, 0.76f, if (card.suit == SpanishSuit.OROS) 0f else 180f)
            ), pipScale = 0.27f)
            6 -> drawNumberPips(card.suit, w, h, listOf(
                PipPos(0.29f, 0.20f, 0f), PipPos(0.71f, 0.20f, 0f),
                PipPos(0.29f, 0.50f, 0f), PipPos(0.71f, 0.50f, 0f),
                PipPos(0.29f, 0.80f, if (card.suit == SpanishSuit.OROS) 0f else 180f),
                PipPos(0.71f, 0.80f, if (card.suit == SpanishSuit.OROS) 0f else 180f)
            ), pipScale = 0.25f)
            7 -> drawNumberPips(card.suit, w, h, listOf(
                PipPos(0.28f, 0.20f, 0f), PipPos(0.72f, 0.20f, 0f),
                PipPos(0.28f, 0.50f, 0f), PipPos(0.72f, 0.50f, 0f),
                PipPos(0.50f, 0.36f, 0f),
                PipPos(0.28f, 0.80f, if (card.suit == SpanishSuit.OROS) 0f else 180f),
                PipPos(0.72f, 0.80f, if (card.suit == SpanishSuit.OROS) 0f else 180f)
            ), pipScale = 0.24f)
            10 -> drawSotaFigure(card.suit, w, h)
            11 -> drawCaballoFigure(card.suit, w, h)
            12 -> drawReyFigure(card.suit, w, h)
            else -> drawSuitPip(card.suit, cx, cy, minOf(w, h) * 0.45f)
        }
    }
}

private data class PipPos(val fx: Float, val fy: Float, val rotation: Float)

private fun DrawScope.drawNumberPips(
    suit: SpanishSuit,
    w: Float,
    h: Float,
    positions: List<PipPos>,
    pipScale: Float
) {
    val pipSize = minOf(w, h) * pipScale * if (suit == SpanishSuit.OROS) 1.0f else 1.24f
    positions.forEach { p ->
        val px = w * p.fx
        val py = h * p.fy
        rotate(degrees = p.rotation, pivot = Offset(px, py)) {
            drawSuitPip(suit, px, py, pipSize)
        }
    }
}

private fun DrawScope.drawAceArtwork(suit: SpanishSuit, w: Float, h: Float) {
    val cx = w / 2f
    val cy = h / 2f
    val base = minOf(w, h)

    when (suit) {
        SpanishSuit.OROS -> {
            // Ornate As de Oros sun-medallion wreath
            val rays = 12
            for (i in 0 until rays) {
                val angle = (i * 360f / rays)
                rotate(angle, pivot = Offset(cx, cy)) {
                    val petal = Path().apply {
                        moveTo(cx - base * 0.06f, cy - base * 0.28f)
                        lineTo(cx, cy - base * 0.48f)
                        lineTo(cx + base * 0.06f, cy - base * 0.28f)
                        close()
                    }
                    drawPath(petal, color = if (i % 2 == 0) RubyMid else RoyalGreen)
                    drawPath(petal, color = InkDark.copy(alpha = 0.5f), style = Stroke(width = (base * 0.012f).coerceAtLeast(0.5f)))
                }
            }
            // Big golden central medallion
            drawOroPip(cx, cy, base * 0.68f, ornate = true)
            // Tiny crown accent at top
            drawCrown(cx, cy - base * 0.46f, base * 0.34f, base * 0.16f)
        }
        SpanishSuit.COPAS -> {
            // Ornate baroque goblet with decorative golden flourishes
            val flourish = Path().apply {
                moveTo(cx - base * 0.34f, cy + base * 0.12f)
                cubicTo(cx - base * 0.42f, cy - base * 0.18f, cx - base * 0.22f, cy - base * 0.32f, cx - base * 0.08f, cy - base * 0.36f)
                moveTo(cx + base * 0.34f, cy + base * 0.12f)
                cubicTo(cx + base * 0.42f, cy - base * 0.18f, cx + base * 0.22f, cy - base * 0.32f, cx + base * 0.08f, cy - base * 0.36f)
            }
            drawPath(flourish, color = GoldMid, style = Stroke(width = (base * 0.04f).coerceAtLeast(1f), cap = StrokeCap.Round))
            drawCopaPip(cx, cy + base * 0.03f, base * 0.86f)
            // Baroque lid finial
            drawCircle(color = GoldLight, radius = base * 0.06f, center = Offset(cx, cy - base * 0.38f))
            drawCircle(color = InkDark, radius = base * 0.06f, center = Offset(cx, cy - base * 0.38f), style = Stroke(width = (base * 0.015f).coerceAtLeast(0.5f)))
        }
        SpanishSuit.ESPADAS -> {
            // Majestic Espadilla broadsword with heraldic ribbon
            val ribbon = Path().apply {
                moveTo(cx - base * 0.32f, cy - base * 0.20f)
                quadraticTo(cx, cy - base * 0.02f, cx + base * 0.32f, cy - base * 0.20f)
                lineTo(cx + base * 0.26f, cy - base * 0.06f)
                quadraticTo(cx, cy + base * 0.12f, cx - base * 0.26f, cy - base * 0.06f)
                close()
            }
            drawPath(ribbon, color = RubyMid.copy(alpha = 0.85f))
            drawEspadaPip(cx, cy, h * 0.86f)
        }
        SpanishSuit.BASTOS -> {
            // Majestic Bastillo club with red ribbon and sprouting green twigs
            val ribbon = Path().apply {
                moveTo(cx - base * 0.34f, cy - base * 0.06f)
                quadraticTo(cx, cy + base * 0.10f, cx + base * 0.34f, cy - base * 0.06f)
                lineTo(cx + base * 0.30f, cy + base * 0.06f)
                quadraticTo(cx, cy + base * 0.20f, cx - base * 0.30f, cy + base * 0.06f)
                close()
            }
            drawPath(ribbon, color = RubyMid)
            drawBastoPip(cx, cy, h * 0.86f, ornate = true)
        }
    }
}

private fun DrawScope.drawSuitPip(suit: SpanishSuit, cx: Float, cy: Float, s: Float) {
    when (suit) {
        SpanishSuit.OROS -> drawOroPip(cx, cy, s, ornate = false)
        SpanishSuit.COPAS -> drawCopaPip(cx, cy, s)
        SpanishSuit.ESPADAS -> drawEspadaPip(cx, cy, s)
        SpanishSuit.BASTOS -> drawBastoPip(cx, cy, s, ornate = false)
    }
}

private fun DrawScope.drawOroPip(cx: Float, cy: Float, s: Float, ornate: Boolean) {
    val r = s * 0.44f
    val strokeW = (s * 0.035f).coerceAtLeast(0.7f)

    // Metallic radial gold coin
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GoldLight, GoldMid, GoldDark),
            center = Offset(cx - r * 0.22f, cy - r * 0.22f),
            radius = r * 1.4f
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    drawCircle(color = InkDark, radius = r, center = Offset(cx, cy), style = Stroke(width = strokeW))

    // Inner coin rim
    drawCircle(
        color = Color(0xFFFFF5CC).copy(alpha = 0.85f),
        radius = r * 0.72f,
        center = Offset(cx, cy),
        style = Stroke(width = (s * 0.04f).coerceAtLeast(0.7f))
    )

    // 8 radiating diamond sun rays
    val rayCount = if (ornate) 12 else 8
    for (i in 0 until rayCount) {
        val rad = Math.toRadians((i * 360.0 / rayCount))
        val innerR = r * 0.30f
        val outerR = r * 0.64f
        drawLine(
            color = if (ornate) RubyDark else GoldDark,
            start = Offset(cx + (cos(rad) * innerR).toFloat(), cy + (sin(rad) * innerR).toFloat()),
            end = Offset(cx + (cos(rad) * outerR).toFloat(), cy + (sin(rad) * outerR).toFloat()),
            strokeWidth = (s * 0.038f).coerceAtLeast(0.6f),
            cap = StrokeCap.Round
        )
    }
    // Inner face star medallion
    drawCircle(color = RubyMid.copy(alpha = 0.82f), radius = r * 0.28f, center = Offset(cx, cy))
    drawCircle(color = GoldLight, radius = r * 0.16f, center = Offset(cx, cy))
}

private fun DrawScope.drawCopaPip(cx: Float, cy: Float, s: Float) {
    val strokeW = (s * 0.03f).coerceAtLeast(0.7f)
    val left = cx - s * 0.30f
    val right = cx + s * 0.30f
    val top = cy - s * 0.40f
    val bowlBottom = cy + s * 0.05f

    // Chalice bowl (ruby & gold Renaissance style)
    val bowl = Path().apply {
        moveTo(left, top)
        lineTo(right, top)
        cubicTo(right + s * 0.06f, cy - s * 0.04f, cx + s * 0.16f, bowlBottom, cx, bowlBottom)
        cubicTo(cx - s * 0.16f, bowlBottom, left - s * 0.06f, cy - s * 0.04f, left, top)
        close()
    }
    drawPath(
        bowl,
        brush = Brush.horizontalGradient(
            colors = listOf(RubyDark, RubyLight, RubyMid, RubyDark),
            startX = left,
            endX = right
        )
    )
    drawPath(bowl, color = InkDark, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // Gold lip band at rim
    drawRoundRect(
        color = GoldLight,
        topLeft = Offset(left - s * 0.03f, top - s * 0.04f),
        size = Size(s * 0.66f, s * 0.10f),
        cornerRadius = CornerRadius(s * 0.04f, s * 0.04f)
    )
    drawRoundRect(
        color = InkDark,
        topLeft = Offset(left - s * 0.03f, top - s * 0.04f),
        size = Size(s * 0.66f, s * 0.10f),
        cornerRadius = CornerRadius(s * 0.04f, s * 0.04f),
        style = Stroke(width = strokeW)
    )

    // Stem & decorative golden knop
    drawRect(
        color = GoldMid,
        topLeft = Offset(cx - s * 0.07f, bowlBottom - s * 0.02f),
        size = Size(s * 0.14f, s * 0.25f)
    )
    drawOval(
        color = GoldLight,
        topLeft = Offset(cx - s * 0.12f, cy + s * 0.08f),
        size = Size(s * 0.24f, s * 0.11f)
    )
    drawOval(
        color = InkDark,
        topLeft = Offset(cx - s * 0.12f, cy + s * 0.08f),
        size = Size(s * 0.24f, s * 0.11f),
        style = Stroke(width = strokeW * 0.85f)
    )

    // Flared base
    val basePath = Path().apply {
        moveTo(cx - s * 0.08f, cy + s * 0.26f)
        lineTo(cx + s * 0.08f, cy + s * 0.26f)
        lineTo(cx + s * 0.28f, cy + s * 0.41f)
        lineTo(cx - s * 0.28f, cy + s * 0.41f)
        close()
    }
    drawPath(
        basePath,
        brush = Brush.horizontalGradient(listOf(RubyDark, GoldLight, RubyMid))
    )
    drawPath(basePath, color = InkDark, style = Stroke(width = strokeW, join = StrokeJoin.Round))
}

private fun DrawScope.drawEspadaPip(cx: Float, cy: Float, s: Float) {
    val strokeW = (s * 0.028f).coerceAtLeast(0.65f)
    val tipY = cy - s * 0.45f
    val guardY = cy + s * 0.20f
    val pommelY = cy + s * 0.41f

    // Toledo blue-steel blade
    val blade = Path().apply {
        moveTo(cx, tipY)
        cubicTo(cx + s * 0.09f, cy - s * 0.28f, cx + s * 0.08f, cy, cx + s * 0.06f, guardY)
        lineTo(cx - s * 0.06f, guardY)
        cubicTo(cx - s * 0.08f, cy, cx - s * 0.09f, cy - s * 0.28f, cx, tipY)
        close()
    }
    drawPath(
        blade,
        brush = Brush.horizontalGradient(
            colors = listOf(SteelDark, SteelLight, SteelMid, SteelDark),
            startX = cx - s * 0.09f,
            endX = cx + s * 0.09f
        )
    )
    drawPath(blade, color = InkDark, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // Center steel fuller line
    drawLine(
        color = SteelLight.copy(alpha = 0.85f),
        start = Offset(cx, tipY + s * 0.07f),
        end = Offset(cx, guardY - s * 0.04f),
        strokeWidth = (s * 0.018f).coerceAtLeast(0.5f)
    )

    // Ornate curved golden crossguard
    val guard = Path().apply {
        moveTo(cx - s * 0.22f, guardY - s * 0.05f)
        quadraticTo(cx, guardY + s * 0.04f, cx + s * 0.22f, guardY - s * 0.05f)
        lineTo(cx + s * 0.22f, guardY + s * 0.03f)
        quadraticTo(cx, guardY + s * 0.11f, cx - s * 0.22f, guardY + s * 0.03f)
        close()
    }
    drawPath(guard, color = GoldMid)
    drawPath(guard, color = InkDark, style = Stroke(width = strokeW))

    // Leather-wrapped grip
    drawRoundRect(
        color = RubyDark,
        topLeft = Offset(cx - s * 0.045f, guardY + s * 0.04f),
        size = Size(s * 0.09f, s * 0.14f),
        cornerRadius = CornerRadius(s * 0.02f, s * 0.02f)
    )
    // Golden pommel
    drawCircle(color = GoldLight, radius = s * 0.055f, center = Offset(cx, pommelY))
    drawCircle(color = InkDark, radius = s * 0.055f, center = Offset(cx, pommelY), style = Stroke(width = strokeW))
}

private fun DrawScope.drawBastoPip(cx: Float, cy: Float, s: Float, ornate: Boolean) {
    val strokeW = (s * 0.028f).coerceAtLeast(0.65f)
    val topY = cy - s * 0.44f
    val bottomY = cy + s * 0.43f

    // Green sprouting leaves (traditional Spanish basto feature!)
    drawLeaf(cx - s * 0.10f, cy - s * 0.12f, s * 0.18f, s * 0.09f, -38f)
    drawLeaf(cx + s * 0.10f, cy + s * 0.04f, s * 0.19f, s * 0.09f, 36f)
    if (ornate) {
        drawLeaf(cx - s * 0.11f, cy + s * 0.20f, s * 0.17f, s * 0.08f, -142f)
        drawLeaf(cx + s * 0.10f, cy - s * 0.26f, s * 0.16f, s * 0.08f, -20f)
    }

    // Knobby wooden cudgel body
    val club = Path().apply {
        moveTo(cx - s * 0.06f, bottomY)
        lineTo(cx + s * 0.06f, bottomY)
        cubicTo(cx + s * 0.09f, cy + s * 0.15f, cx + s * 0.14f, cy - s * 0.12f, cx + s * 0.14f, topY + s * 0.14f)
        cubicTo(cx + s * 0.14f, topY - s * 0.02f, cx - s * 0.14f, topY - s * 0.02f, cx - s * 0.14f, topY + s * 0.14f)
        cubicTo(cx - s * 0.14f, cy - s * 0.12f, cx - s * 0.09f, cy + s * 0.15f, cx - s * 0.06f, bottomY)
        close()
    }
    drawPath(
        club,
        brush = Brush.horizontalGradient(
            colors = listOf(WoodDark, WoodLight, WoodMid, WoodDark),
            startX = cx - s * 0.14f,
            endX = cx + s * 0.14f
        )
    )
    drawPath(club, color = InkDark, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // Bark knots
    drawOval(color = WoodDark.copy(alpha = 0.75f), topLeft = Offset(cx - s * 0.05f, cy - s * 0.22f), size = Size(s * 0.09f, s * 0.05f))
    drawOval(color = WoodDark.copy(alpha = 0.75f), topLeft = Offset(cx - s * 0.02f, cy + s * 0.14f), size = Size(s * 0.08f, s * 0.045f))

    // Crimson/Gold collar ring near grip
    drawRoundRect(
        color = RubyMid,
        topLeft = Offset(cx - s * 0.095f, cy + s * 0.22f),
        size = Size(s * 0.19f, s * 0.07f),
        cornerRadius = CornerRadius(s * 0.02f, s * 0.02f)
    )
}

private fun DrawScope.drawLeaf(cx: Float, cy: Float, length: Float, width: Float, angle: Float) {
    rotate(angle, pivot = Offset(cx, cy)) {
        val leaf = Path().apply {
            moveTo(cx - length * 0.1f, cy)
            quadraticTo(cx + length * 0.45f, cy - width, cx + length, cy)
            quadraticTo(cx + length * 0.45f, cy + width, cx - length * 0.1f, cy)
            close()
        }
        drawPath(leaf, brush = Brush.linearGradient(listOf(LeafLight, LeafDark), Offset(cx, cy - width), Offset(cx + length, cy + width)))
        drawPath(leaf, color = InkDark.copy(alpha = 0.65f), style = Stroke(width = (width * 0.18f).coerceAtLeast(0.5f)))
    }
}

private fun DrawScope.drawCrown(cx: Float, topY: Float, cw: Float, ch: Float) {
    val crown = Path().apply {
        moveTo(cx - cw * 0.48f, topY + ch)
        lineTo(cx - cw * 0.50f, topY + ch * 0.22f)
        lineTo(cx - cw * 0.20f, topY + ch * 0.55f)
        lineTo(cx, topY)
        lineTo(cx + cw * 0.20f, topY + ch * 0.55f)
        lineTo(cx + cw * 0.50f, topY + ch * 0.22f)
        lineTo(cx + cw * 0.48f, topY + ch)
        close()
    }
    drawPath(crown, brush = Brush.verticalGradient(listOf(GoldLight, GoldMid)))
    drawPath(crown, color = InkDark, style = Stroke(width = (cw * 0.045f).coerceAtLeast(0.6f), join = StrokeJoin.Round))
    drawCircle(color = RubyLight, radius = ch * 0.13f, center = Offset(cx, topY + ch * 0.72f))
}

private fun tunicColorFor(suit: SpanishSuit): Color = when (suit) {
    SpanishSuit.OROS -> RubyMid
    SpanishSuit.COPAS -> RoyalBlue
    SpanishSuit.ESPADAS -> RoyalGreen
    SpanishSuit.BASTOS -> Color(0xFFB55D1C)
}

/**
 * Sota (10): figura de pie en perfil con boina emplumada y emblema del palo.
 */
private fun DrawScope.drawSotaFigure(suit: SpanishSuit, w: Float, h: Float) {
    val cx = w * 0.56f
    val strokeW = (minOf(w, h) * 0.022f).coerceAtLeast(0.65f)
    val tunic = tunicColorFor(suit)

    // Pedestal floor line
    drawRoundRect(
        color = Color(0xFF4F8E5B).copy(alpha = 0.55f),
        topLeft = Offset(w * 0.12f, h * 0.80f),
        size = Size(w * 0.76f, h * 0.07f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Boots & stockings
    drawLine(InkDark, Offset(cx - w * 0.08f, h * 0.64f), Offset(cx - w * 0.12f, h * 0.82f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    drawLine(Color(0xFFE7CE87), Offset(cx + w * 0.08f, h * 0.64f), Offset(cx + w * 0.10f, h * 0.82f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)

    // Flared Spanish doublet / tunic
    val body = Path().apply {
        moveTo(cx - w * 0.14f, h * 0.34f)
        lineTo(cx + w * 0.14f, h * 0.34f)
        lineTo(cx + w * 0.24f, h * 0.68f)
        lineTo(cx - w * 0.24f, h * 0.68f)
        close()
    }
    drawPath(body, color = tunic)
    drawPath(body, color = InkDark, style = Stroke(width = strokeW))
    // Golden sash belt
    drawRect(color = GoldLight, topLeft = Offset(cx - w * 0.18f, h * 0.50f), size = Size(w * 0.36f, h * 0.06f))

    // White collar ruffle
    drawOval(color = Color(0xFFFFFDF7), topLeft = Offset(cx - w * 0.13f, h * 0.32f), size = Size(w * 0.26f, h * 0.07f))

    // Head
    drawCircle(color = SkinTone, radius = w * 0.12f, center = Offset(cx, h * 0.25f))
    drawCircle(color = InkDark, radius = w * 0.12f, center = Offset(cx, h * 0.25f), style = Stroke(width = strokeW))
    // Plumed velvet beret
    val cap = Path().apply {
        moveTo(cx - w * 0.16f, h * 0.20f)
        cubicTo(cx - w * 0.12f, h * 0.08f, cx + w * 0.22f, h * 0.09f, cx + w * 0.16f, h * 0.22f)
        close()
    }
    drawPath(cap, color = tunic)
    drawPath(cap, color = InkDark, style = Stroke(width = strokeW))
    drawLeaf(cx + w * 0.10f, h * 0.13f, w * 0.18f, h * 0.04f, -25f)

    // Raised suit emblem held on the left
    drawSuitPip(suit, w * 0.25f, h * 0.42f, minOf(w, h) * 0.40f)
}

/**
 * Caballo (11): jinete montado en corcel encabritado portando el palo.
 */
private fun DrawScope.drawCaballoFigure(suit: SpanishSuit, w: Float, h: Float) {
    val strokeW = (minOf(w, h) * 0.022f).coerceAtLeast(0.65f)
    val tunic = tunicColorFor(suit)
    val horseColor = if (suit == SpanishSuit.ESPADAS || suit == SpanishSuit.OROS) CreamHorse else BayHorse

    // Ground grass band
    drawRoundRect(
        color = Color(0xFF4F8E5B).copy(alpha = 0.55f),
        topLeft = Offset(w * 0.10f, h * 0.80f),
        size = Size(w * 0.80f, h * 0.07f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Rearing horse body + neck
    val horseBody = Path().apply {
        moveTo(w * 0.22f, h * 0.64f)
        cubicTo(w * 0.22f, h * 0.48f, w * 0.66f, h * 0.46f, w * 0.72f, h * 0.60f)
        cubicTo(w * 0.74f, h * 0.70f, w * 0.30f, h * 0.72f, w * 0.22f, h * 0.64f)
        close()
    }
    drawPath(horseBody, color = horseColor)
    drawPath(horseBody, color = InkDark, style = Stroke(width = strokeW))

    // Horse neck & head (left facing)
    val neck = Path().apply {
        moveTo(w * 0.34f, h * 0.54f)
        lineTo(w * 0.20f, h * 0.34f)
        lineTo(w * 0.10f, h * 0.42f)
        lineTo(w * 0.26f, h * 0.58f)
        close()
    }
    drawPath(neck, color = horseColor)
    drawPath(neck, color = InkDark, style = Stroke(width = strokeW, join = StrokeJoin.Round))

    // Horse legs
    drawLine(horseColor, Offset(w * 0.28f, h * 0.65f), Offset(w * 0.16f, h * 0.78f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    drawLine(horseColor, Offset(w * 0.38f, h * 0.66f), Offset(w * 0.34f, h * 0.82f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    drawLine(horseColor, Offset(w * 0.60f, h * 0.66f), Offset(w * 0.64f, h * 0.82f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    drawLine(horseColor, Offset(w * 0.68f, h * 0.64f), Offset(w * 0.76f, h * 0.81f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)

    // Decorative saddle blanket
    drawRoundRect(
        color = tunic,
        topLeft = Offset(w * 0.40f, h * 0.50f),
        size = Size(w * 0.24f, h * 0.15f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = GoldLight,
        topLeft = Offset(w * 0.40f, h * 0.50f),
        size = Size(w * 0.24f, h * 0.15f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = strokeW)
    )

    // Rider torso & plumed helm
    drawRoundRect(
        color = tunic,
        topLeft = Offset(w * 0.44f, h * 0.28f),
        size = Size(w * 0.22f, h * 0.24f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawCircle(color = SkinTone, radius = w * 0.095f, center = Offset(w * 0.55f, h * 0.22f))
    drawCircle(color = InkDark, radius = w * 0.095f, center = Offset(w * 0.55f, h * 0.22f), style = Stroke(width = strokeW))
    // Helmet crest
    drawArc(
        color = GoldMid,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(w * 0.45f, h * 0.11f),
        size = Size(w * 0.20f, h * 0.16f)
    )

    // Raised suit emblem on the right side
    drawSuitPip(suit, w * 0.77f, h * 0.32f, minOf(w, h) * 0.38f)
}

/**
 * Rey (12): monarca barbado con corona de oro, manto real y emblema del palo.
 */
private fun DrawScope.drawReyFigure(suit: SpanishSuit, w: Float, h: Float) {
    val cx = w * 0.54f
    val strokeW = (minOf(w, h) * 0.022f).coerceAtLeast(0.65f)
    val tunic = tunicColorFor(suit)

    // Royal floor plinth
    drawRoundRect(
        color = GoldDark.copy(alpha = 0.40f),
        topLeft = Offset(w * 0.12f, h * 0.80f),
        size = Size(w * 0.76f, h * 0.07f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Full royal robe & cape
    val robe = Path().apply {
        moveTo(cx - w * 0.18f, h * 0.34f)
        lineTo(cx + w * 0.18f, h * 0.34f)
        lineTo(cx + w * 0.32f, h * 0.82f)
        lineTo(cx - w * 0.30f, h * 0.82f)
        close()
    }
    drawPath(robe, brush = Brush.verticalGradient(listOf(tunic, tunic.copy(alpha = 0.85f), InkDark.copy(alpha = 0.75f))))
    drawPath(robe, color = InkDark, style = Stroke(width = strokeW))

    // Gold central brocade panel
    drawRect(
        color = GoldLight.copy(alpha = 0.90f),
        topLeft = Offset(cx - w * 0.07f, h * 0.36f),
        size = Size(w * 0.14f, h * 0.45f)
    )
    // Ermine fur collar trim
    drawRoundRect(
        color = Color(0xFFFFFDF7),
        topLeft = Offset(cx - w * 0.21f, h * 0.33f),
        size = Size(w * 0.42f, h * 0.08f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Head & regal beard
    drawCircle(color = SkinTone, radius = w * 0.13f, center = Offset(cx, h * 0.25f))
    drawOval(
        color = Color(0xFF4A3525),
        topLeft = Offset(cx - w * 0.11f, h * 0.27f),
        size = Size(w * 0.22f, h * 0.12f)
    )
    drawCircle(color = InkDark, radius = w * 0.13f, center = Offset(cx, h * 0.25f), style = Stroke(width = strokeW))

    // Golden 3-point royal crown
    drawCrown(cx, h * 0.07f, w * 0.34f, h * 0.14f)

    // Suit emblem held proudly on the left
    drawSuitPip(suit, w * 0.24f, h * 0.44f, minOf(w, h) * 0.42f)
}
