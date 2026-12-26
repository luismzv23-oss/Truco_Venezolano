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

/**
 * Dibuja la "pinta" clásica de la baraja española con doble filete y ornamentos de esquina:
 * Oros: 0 cortes (línea continua), Copas: 1 corte, Espadas: 2 cortes, Bastos: 3 cortes.
 */
@Composable
fun SpanishPintaBorder(
    suit: SpanishSuit,
    modifier: Modifier = Modifier
) {
    val outerColor = CardInk.copy(alpha = 0.72f)
    val innerColor = GoldDeep.copy(alpha = 0.42f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = (minOf(w, h) * 0.042f).coerceAtLeast(1.4f)
        val innerPad = pad + (minOf(w, h) * 0.026f).coerceAtLeast(1.0f)
        val strokeW = (minOf(w, h) * 0.017f).coerceAtLeast(0.75f)
        val thinW = (strokeW * 0.52f).coerceAtLeast(0.45f)

        val gaps = when (suit) {
            SpanishSuit.OROS -> 0
            SpanishSuit.COPAS -> 1
            SpanishSuit.ESPADAS -> 2
            SpanishSuit.BASTOS -> 3
        }

        // Side vertical double-fillets
        drawLine(outerColor, Offset(pad, pad), Offset(pad, h - pad), strokeWidth = strokeW)
        drawLine(outerColor, Offset(w - pad, pad), Offset(w - pad, h - pad), strokeWidth = strokeW)
        if (w >= 46f) {
            drawLine(innerColor, Offset(innerPad, innerPad), Offset(innerPad, h - innerPad), strokeWidth = thinW)
            drawLine(innerColor, Offset(w - innerPad, innerPad), Offset(w - innerPad, h - innerPad), strokeWidth = thinW)
        }

        // Top & bottom horizontal lines with authentic pinta gaps
        drawHorizontalPintaLine(pad, w - pad, pad, gaps, outerColor, strokeW)
        drawHorizontalPintaLine(pad, w - pad, h - pad, gaps, outerColor, strokeW)
        if (w >= 46f) {
            drawHorizontalPintaLine(innerPad, w - innerPad, innerPad, gaps, innerColor, thinW)
            drawHorizontalPintaLine(innerPad, w - innerPad, h - innerPad, gaps, innerColor, thinW)

            // Corner diamond rosettes (only on top-right & bottom-left so rank numbers stay clean)
            val dR = (minOf(w, h) * 0.022f).coerceAtLeast(1.4f)
            drawCornerDiamond(w - innerPad, innerPad, dR, innerColor)
            drawCornerDiamond(innerPad, h - innerPad, dR, innerColor)
        }
    }
}

private fun DrawScope.drawCornerDiamond(cx: Float, cy: Float, r: Float, color: Color) {
    val diamond = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + r, cy)
        lineTo(cx, cy + r)
        lineTo(cx - r, cy)
        close()
    }
    drawPath(diamond, color = color)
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
    val gapW = span * 0.085f
    val segCount = gaps + 1
    val segW = (span - gapW * gaps) / segCount
    var cursor = xStart
    repeat(segCount) {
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
            2 -> drawNumberPips(
                card.suit, w, h,
                listOf(
                    PipPos(0.50f, 0.27f, 0f),
                    PipPos(0.50f, 0.73f, if (card.suit == SpanishSuit.OROS) 0f else 180f)
                ),
                pipScale = 0.39f
            )
            3 -> drawNumberPips(
                card.suit, w, h,
                listOf(
                    PipPos(0.50f, 0.20f, 0f),
                    PipPos(0.50f, 0.50f, 0f),
                    PipPos(0.50f, 0.80f, if (card.suit == SpanishSuit.OROS) 0f else 180f)
                ),
                pipScale = 0.32f
            )
            4 -> drawFourToSevenLayout(card.suit, card.rank, w, h)
            5 -> drawFourToSevenLayout(card.suit, card.rank, w, h)
            6 -> drawFourToSevenLayout(card.suit, card.rank, w, h)
            7 -> drawFourToSevenLayout(card.suit, card.rank, w, h)
            10 -> drawArtisanSota(card.suit, w, h)
            11 -> drawArtisanCaballo(card.suit, w, h)
            12 -> drawArtisanRey(card.suit, w, h)
            else -> drawSuitPip(card.suit, cx, cy, minOf(w, h) * 0.45f)
        }
    }
}

private data class PipPos(val fx: Float, val fy: Float, val rotation: Float)

private fun DrawScope.drawFourToSevenLayout(suit: SpanishSuit, rank: Int, w: Float, h: Float) {
    val flipBottom = if (suit == SpanishSuit.OROS) 0f else 180f
    // Slight classic Fournier arch for Espadas & Bastos outer columns
    val bowDeg = if (suit == SpanishSuit.ESPADAS || suit == SpanishSuit.BASTOS) 8f else 0f
    val positions = when (rank) {
        4 -> listOf(
            PipPos(0.29f, 0.27f, bowDeg), PipPos(0.71f, 0.27f, -bowDeg),
            PipPos(0.29f, 0.73f, flipBottom - bowDeg), PipPos(0.71f, 0.73f, flipBottom + bowDeg)
        )
        5 -> listOf(
            PipPos(0.27f, 0.23f, bowDeg), PipPos(0.73f, 0.23f, -bowDeg),
            PipPos(0.50f, 0.50f, 0f),
            PipPos(0.27f, 0.77f, flipBottom - bowDeg), PipPos(0.73f, 0.77f, flipBottom + bowDeg)
        )
        6 -> listOf(
            PipPos(0.27f, 0.20f, bowDeg), PipPos(0.73f, 0.20f, -bowDeg),
            PipPos(0.27f, 0.50f, 0f), PipPos(0.73f, 0.50f, 0f),
            PipPos(0.27f, 0.80f, flipBottom - bowDeg), PipPos(0.73f, 0.80f, flipBottom + bowDeg)
        )
        else -> listOf(
            PipPos(0.26f, 0.20f, bowDeg), PipPos(0.74f, 0.20f, -bowDeg),
            PipPos(0.26f, 0.50f, 0f), PipPos(0.74f, 0.50f, 0f),
            PipPos(0.50f, 0.35f, 0f),
            PipPos(0.26f, 0.80f, flipBottom - bowDeg), PipPos(0.74f, 0.80f, flipBottom + bowDeg)
        )
    }
    val pipScale = when (rank) {
        4 -> 0.32f
        5 -> 0.285f
        6 -> 0.26f
        else -> 0.245f
    }
    drawNumberPips(suit, w, h, positions, pipScale)
}

private fun DrawScope.drawNumberPips(
    suit: SpanishSuit,
    w: Float,
    h: Float,
    positions: List<PipPos>,
    pipScale: Float
) {
    val pipSize = minOf(w, h) * pipScale * if (suit == SpanishSuit.OROS) 1.04f else 1.28f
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
            // Classic As de Oros imperial eagle-inspired sunburst laurel wreath + crown
            val rays = 16
            for (i in 0 until rays) {
                val angle = i * (360f / rays)
                rotate(angle, pivot = Offset(cx, cy + base * 0.03f)) {
                    val petal = Path().apply {
                        moveTo(cx - base * 0.055f, cy - base * 0.26f)
                        lineTo(cx, cy - base * 0.49f)
                        lineTo(cx + base * 0.055f, cy - base * 0.26f)
                        close()
                    }
                    val fill = when (i % 3) {
                        0 -> RubyRich
                        1 -> Color(0xFF1E6B47)
                        else -> GoldBrightCard
                    }
                    drawPath(petal, color = fill)
                    drawPath(petal, color = CardInk.copy(alpha = 0.55f), style = Stroke(width = (base * 0.011f).coerceAtLeast(0.45f)))
                }
            }
            // Delicate outer bead circle
            drawCircle(
                color = GoldDeep.copy(alpha = 0.45f),
                radius = base * 0.41f,
                center = Offset(cx, cy + base * 0.03f),
                style = Stroke(width = (base * 0.014f).coerceAtLeast(0.6f))
            )
            drawOroPip(cx, cy + base * 0.03f, base * 0.69f, ornate = true)
            drawRoyalCrown(cx, cy - base * 0.54f, base * 0.38f, base * 0.19f, ornate = true)
        }
        SpanishSuit.COPAS -> {
            // Baroque golden scroll handles & royal finial lid
            val sw = (base * 0.032f).coerceAtLeast(0.9f)
            val leftScroll = Path().apply {
                moveTo(cx - base * 0.26f, cy - base * 0.18f)
                cubicTo(cx - base * 0.48f, cy - base * 0.26f, cx - base * 0.46f, cy + base * 0.08f, cx - base * 0.20f, cy + base * 0.08f)
            }
            val rightScroll = Path().apply {
                moveTo(cx + base * 0.26f, cy - base * 0.18f)
                cubicTo(cx + base * 0.48f, cy - base * 0.26f, cx + base * 0.46f, cy + base * 0.08f, cx + base * 0.20f, cy + base * 0.08f)
            }
            drawPath(leftScroll, color = CardInk, style = Stroke(width = sw + 1.1f, cap = StrokeCap.Round))
            drawPath(rightScroll, color = CardInk, style = Stroke(width = sw + 1.1f, cap = StrokeCap.Round))
            drawPath(leftScroll, color = GoldBrightCard, style = Stroke(width = sw, cap = StrokeCap.Round))
            drawPath(rightScroll, color = GoldBrightCard, style = Stroke(width = sw, cap = StrokeCap.Round))

            // Ornate domed lid behind rim
            val lid = Path().apply {
                moveTo(cx - base * 0.28f, cy - base * 0.31f)
                cubicTo(cx - base * 0.22f, cy - base * 0.49f, cx + base * 0.22f, cy - base * 0.49f, cx + base * 0.28f, cy - base * 0.31f)
                close()
            }
            drawPath(lid, brush = Brush.horizontalGradient(listOf(GoldDeep, GoldHighlight, GoldBrightCard, GoldDeep)))
            drawPath(lid, color = CardInk, style = Stroke(width = (base * 0.022f).coerceAtLeast(0.6f)))
            drawCircle(RubyBright, radius = base * 0.065f, center = Offset(cx, cy - base * 0.50f))
            drawCircle(CardInk, radius = base * 0.065f, center = Offset(cx, cy - base * 0.50f), style = Stroke(width = (base * 0.014f).coerceAtLeast(0.5f)))

            drawCopaPip(cx, cy + base * 0.06f, base * 0.90f, ornate = true)
        }
        SpanishSuit.ESPADAS -> {
            // Heraldic crimson & gold banner behind majestic Toledo sword
            drawAceRibbon(cx, cy - base * 0.14f, base * 0.78f, base * 0.16f)
            // Laurel twigs flanking the crossguard
            drawBotanicalLeaf(cx - base * 0.14f, cy + base * 0.20f, base * 0.22f, base * 0.08f, -148f)
            drawBotanicalLeaf(cx + base * 0.14f, cy + base * 0.20f, base * 0.22f, base * 0.08f, -32f)
            drawEspadaPip(cx, cy, h * 0.90f, ornate = true)
        }
        SpanishSuit.BASTOS -> {
            // Ceremonial olivewood club with fluttering ribbon & flowering twigs
            drawAceRibbon(cx, cy + base * 0.04f, base * 0.80f, base * 0.16f)
            drawBastoPip(cx, cy, h * 0.89f, ornate = true)
        }
    }
}

private fun DrawScope.drawAceRibbon(cx: Float, cy: Float, rw: Float, rh: Float) {
    val ribbon = Path().apply {
        moveTo(cx - rw * 0.50f, cy - rh * 0.45f)
        quadraticTo(cx, cy + rh * 0.45f, cx + rw * 0.50f, cy - rh * 0.45f)
        lineTo(cx + rw * 0.42f, cy + rh * 0.05f)
        lineTo(cx + rw * 0.48f, cy + rh * 0.45f)
        quadraticTo(cx, cy + rh * 1.10f, cx - rw * 0.48f, cy + rh * 0.45f)
        lineTo(cx - rw * 0.42f, cy + rh * 0.05f)
        close()
    }
    drawPath(ribbon, brush = Brush.horizontalGradient(listOf(RubyDeep, RubyBright, RubyRich, RubyDeep)))
    drawPath(ribbon, color = GoldHighlight, style = Stroke(width = (rw * 0.025f).coerceAtLeast(0.6f)))
    drawPath(ribbon, color = CardInk.copy(alpha = 0.72f), style = Stroke(width = (rw * 0.014f).coerceAtLeast(0.45f)))
}

internal fun DrawScope.drawSuitPip(suit: SpanishSuit, cx: Float, cy: Float, s: Float) {
    when (suit) {
        SpanishSuit.OROS -> drawOroPip(cx, cy, s, ornate = false)
        SpanishSuit.COPAS -> drawCopaPip(cx, cy, s, ornate = false)
        SpanishSuit.ESPADAS -> drawEspadaPip(cx, cy, s, ornate = false)
        SpanishSuit.BASTOS -> drawBastoPip(cx, cy, s, ornate = false)
    }
}

private fun DrawScope.drawOroPip(cx: Float, cy: Float, s: Float, ornate: Boolean) {
    val r = s * 0.44f
    val strokeW = (s * 0.032f).coerceAtLeast(0.65f)

    // Subtle warm drop shadow on parchment
    drawCircle(color = CardInk.copy(alpha = 0.18f), radius = r, center = Offset(cx + r * 0.07f, cy + r * 0.09f))

    // Rich embossed metallic coin
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GoldHighlight, GoldBrightCard, GoldDeep, Color(0xFF5D3A03)),
            center = Offset(cx - r * 0.28f, cy - r * 0.28f),
            radius = r * 1.48f
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    drawCircle(color = CardInk, radius = r, center = Offset(cx, cy), style = Stroke(width = strokeW))

    // Milled coin edge ring
    drawCircle(
        color = GoldHighlight.copy(alpha = 0.85f),
        radius = r * 0.80f,
        center = Offset(cx, cy),
        style = Stroke(width = (s * 0.024f).coerceAtLeast(0.55f))
    )
    drawCircle(
        color = GoldDeep.copy(alpha = 0.82f),
        radius = r * 0.67f,
        center = Offset(cx, cy),
        style = Stroke(width = (s * 0.024f).coerceAtLeast(0.5f))
    )

    // Alternating sun rays
    val rayCount = if (ornate) 12 else 8
    for (i in 0 until rayCount) {
        val rad = Math.toRadians(i * (360.0 / rayCount))
        val innerR = r * 0.28f
        val outerR = r * if (i % 2 == 0) 0.65f else 0.56f
        drawLine(
            color = if (ornate && i % 2 == 0) RubyDeep else GoldDeep,
            start = Offset(cx + (cos(rad) * innerR).toFloat(), cy + (sin(rad) * innerR).toFloat()),
            end = Offset(cx + (cos(rad) * outerR).toFloat(), cy + (sin(rad) * outerR).toFloat()),
            strokeWidth = (s * 0.036f).coerceAtLeast(0.55f),
            cap = StrokeCap.Round
        )
    }

    // Center heraldic rose / medallion
    drawCircle(color = RubyRich, radius = r * 0.29f, center = Offset(cx, cy))
    drawCircle(color = GoldHighlight, radius = r * 0.17f, center = Offset(cx, cy))
    if (ornate) {
        drawCircle(color = Color(0xFF1F6A47), radius = r * 0.085f, center = Offset(cx, cy))
    }
    drawCircle(color = CardInk.copy(alpha = 0.65f), radius = r * 0.29f, center = Offset(cx, cy), style = Stroke(width = (s * 0.018f).coerceAtLeast(0.4f)))
}

private fun DrawScope.drawCopaPip(cx: Float, cy: Float, s: Float, ornate: Boolean) {
    val sw = (s * 0.028f).coerceAtLeast(0.6f)
    val left = cx - s * 0.30f
    val right = cx + s * 0.30f
    val top = cy - s * 0.39f
    val bowlBottom = cy + s * 0.05f

    // Soft contact shadow under chalice base
    drawOval(
        color = CardInk.copy(alpha = 0.16f),
        topLeft = Offset(cx - s * 0.29f, cy + s * 0.37f),
        size = Size(s * 0.60f, s * 0.10f)
    )

    // Renaissance ruby-enameled chalice bowl
    val bowl = Path().apply {
        moveTo(left, top)
        lineTo(right, top)
        cubicTo(right + s * 0.08f, cy - s * 0.04f, cx + s * 0.17f, bowlBottom, cx, bowlBottom)
        cubicTo(cx - s * 0.17f, bowlBottom, left - s * 0.08f, cy - s * 0.04f, left, top)
        close()
    }
    drawPath(
        bowl,
        brush = Brush.horizontalGradient(
            colors = listOf(RubyDeep, RubyBright, RubyRich, Color(0xFF8C1418), RubyDeep),
            startX = left,
            endX = right
        )
    )
    // Specular enamel highlight on bowl
    drawLine(
        color = Color(0x66FFFFFF),
        start = Offset(cx - s * 0.15f, top + s * 0.10f),
        end = Offset(cx - s * 0.09f, bowlBottom - s * 0.09f),
        strokeWidth = (s * 0.045f).coerceAtLeast(0.7f),
        cap = StrokeCap.Round
    )
    drawPath(bowl, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))

    // Embossed golden rim lip band
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(GoldDeep, GoldHighlight, GoldBrightCard, GoldDeep), left, right),
        topLeft = Offset(left - s * 0.03f, top - s * 0.045f),
        size = Size(s * 0.66f, s * 0.105f),
        cornerRadius = CornerRadius(s * 0.04f, s * 0.04f)
    )
    drawRoundRect(
        color = CardInk,
        topLeft = Offset(left - s * 0.03f, top - s * 0.045f),
        size = Size(s * 0.66f, s * 0.105f),
        cornerRadius = CornerRadius(s * 0.04f, s * 0.04f),
        style = Stroke(width = sw)
    )

    // Scalloped golden jewel band on bowl belly
    drawArc(
        color = GoldHighlight,
        startAngle = 12f,
        sweepAngle = 156f,
        useCenter = false,
        topLeft = Offset(left + s * 0.02f, top + s * 0.08f),
        size = Size(s * 0.56f, s * 0.28f),
        style = Stroke(width = (s * 0.024f).coerceAtLeast(0.55f))
    )
    if (ornate) {
        drawCircle(GoldHighlight, radius = s * 0.04f, center = Offset(cx, cy - s * 0.11f))
        drawCircle(Color(0xFF1F6A47), radius = s * 0.024f, center = Offset(cx, cy - s * 0.11f))
    }

    // Faceted baluster stem + pearl knop
    drawRect(
        brush = Brush.horizontalGradient(listOf(GoldDeep, GoldHighlight, GoldDeep), cx - s * 0.07f, cx + s * 0.07f),
        topLeft = Offset(cx - s * 0.068f, bowlBottom - s * 0.02f),
        size = Size(s * 0.136f, s * 0.26f)
    )
    drawOval(
        brush = Brush.horizontalGradient(listOf(GoldDeep, GoldHighlight, GoldBrightCard), cx - s * 0.13f, cx + s * 0.13f),
        topLeft = Offset(cx - s * 0.128f, cy + s * 0.085f),
        size = Size(s * 0.256f, s * 0.115f)
    )
    drawOval(
        color = CardInk,
        topLeft = Offset(cx - s * 0.128f, cy + s * 0.085f),
        size = Size(s * 0.256f, s * 0.115f),
        style = Stroke(width = sw * 0.85f)
    )

    // Flared arched base
    val basePath = Path().apply {
        moveTo(cx - s * 0.075f, cy + s * 0.26f)
        lineTo(cx + s * 0.075f, cy + s * 0.26f)
        cubicTo(cx + s * 0.14f, cy + s * 0.34f, cx + s * 0.26f, cy + s * 0.36f, cx + s * 0.28f, cy + s * 0.42f)
        lineTo(cx - s * 0.28f, cy + s * 0.42f)
        cubicTo(cx - s * 0.26f, cy + s * 0.36f, cx - s * 0.14f, cy + s * 0.34f, cx - s * 0.075f, cy + s * 0.26f)
        close()
    }
    drawPath(
        basePath,
        brush = Brush.horizontalGradient(listOf(GoldDeep, RubyBright, GoldHighlight, RubyRich, GoldDeep), cx - s * 0.28f, cx + s * 0.28f)
    )
    drawPath(basePath, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))
}

private fun DrawScope.drawEspadaPip(cx: Float, cy: Float, s: Float, ornate: Boolean) {
    val sw = (s * 0.025f).coerceAtLeast(0.6f)
    val tipY = cy - s * 0.46f
    val guardY = cy + s * 0.19f
    val pommelY = cy + s * 0.42f
    val halfW = s * if (ornate) 0.088f else 0.076f

    // Crisp Toledo split-facet blued-steel blade (bright left / dark gunmetal right)
    val leftFacet = Path().apply {
        moveTo(cx, tipY)
        cubicTo(cx - halfW * 1.15f, cy - s * 0.26f, cx - halfW * 1.05f, cy, cx - halfW * 0.78f, guardY)
        lineTo(cx, guardY)
        close()
    }
    val rightFacet = Path().apply {
        moveTo(cx, tipY)
        cubicTo(cx + halfW * 1.15f, cy - s * 0.26f, cx + halfW * 1.05f, cy, cx + halfW * 0.78f, guardY)
        lineTo(cx, guardY)
        close()
    }
    drawPath(leftFacet, brush = Brush.verticalGradient(listOf(SteelBright, Color(0xFFA9C8E4), SteelMidTone)))
    drawPath(rightFacet, brush = Brush.verticalGradient(listOf(SteelMidTone, Color(0xFF284F78), SteelShadow)))
    // Razor center ridge line
    drawLine(SteelBright.copy(alpha = 0.85f), Offset(cx, tipY + s * 0.04f), Offset(cx, guardY - s * 0.02f), strokeWidth = (s * 0.015f).coerceAtLeast(0.45f))
    // Outer blade outline
    val fullBlade = Path().apply {
        moveTo(cx, tipY)
        cubicTo(cx + halfW * 1.15f, cy - s * 0.26f, cx + halfW * 1.05f, cy, cx + halfW * 0.78f, guardY)
        lineTo(cx - halfW * 0.78f, guardY)
        cubicTo(cx - halfW * 1.05f, cy, cx - halfW * 1.15f, cy - s * 0.26f, cx, tipY)
        close()
    }
    drawPath(fullBlade, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))

    // Ornate S-curved golden quillons crossguard
    val guard = Path().apply {
        moveTo(cx - s * 0.24f, guardY - s * 0.055f)
        cubicTo(cx - s * 0.14f, guardY + s * 0.02f, cx + s * 0.14f, guardY + s * 0.02f, cx + s * 0.24f, guardY - s * 0.055f)
        lineTo(cx + s * 0.25f, guardY + s * 0.025f)
        cubicTo(cx + s * 0.14f, guardY + s * 0.10f, cx - s * 0.14f, guardY + s * 0.10f, cx - s * 0.25f, guardY + s * 0.025f)
        close()
    }
    drawPath(guard, brush = Brush.horizontalGradient(listOf(GoldDeep, GoldHighlight, GoldBrightCard, GoldDeep)))
    drawPath(guard, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))
    drawCircle(GoldHighlight, radius = s * 0.036f, center = Offset(cx - s * 0.24f, guardY - s * 0.02f))
    drawCircle(GoldHighlight, radius = s * 0.036f, center = Offset(cx + s * 0.24f, guardY - s * 0.02f))

    // Crimson wire-wrapped grip with diagonal gold bands
    val gripTop = guardY + s * 0.05f
    val gripH = s * 0.15f
    drawRoundRect(
        color = RubyDeep,
        topLeft = Offset(cx - s * 0.048f, gripTop),
        size = Size(s * 0.096f, gripH),
        cornerRadius = CornerRadius(s * 0.02f, s * 0.02f)
    )
    for (i in 0..2) {
        val ly = gripTop + gripH * (0.24f + i * 0.26f)
        drawLine(GoldBrightCard, Offset(cx - s * 0.044f, ly), Offset(cx + s * 0.044f, ly + gripH * 0.08f), strokeWidth = (s * 0.015f).coerceAtLeast(0.45f))
    }
    drawRoundRect(
        color = CardInk,
        topLeft = Offset(cx - s * 0.048f, gripTop),
        size = Size(s * 0.096f, gripH),
        cornerRadius = CornerRadius(s * 0.02f, s * 0.02f),
        style = Stroke(width = sw * 0.85f)
    )

    // Sculpted golden pommel
    drawCircle(
        brush = Brush.radialGradient(listOf(GoldHighlight, GoldBrightCard, GoldDeep), Offset(cx - s * 0.02f, pommelY - s * 0.02f), s * 0.09f),
        radius = s * 0.062f,
        center = Offset(cx, pommelY)
    )
    drawCircle(color = CardInk, radius = s * 0.062f, center = Offset(cx, pommelY), style = Stroke(width = sw))
}

private fun DrawScope.drawBastoPip(cx: Float, cy: Float, s: Float, ornate: Boolean) {
    val sw = (s * 0.025f).coerceAtLeast(0.6f)
    val topY = cy - s * 0.44f
    val bottomY = cy + s * 0.43f

    // Multi-veined sprouting olive leaves
    drawBotanicalLeaf(cx - s * 0.09f, cy - s * 0.14f, s * 0.21f, s * 0.09f, -142f)
    drawBotanicalLeaf(cx + s * 0.09f, cy + s * 0.03f, s * 0.22f, s * 0.095f, -30f)
    if (ornate) {
        drawBotanicalLeaf(cx - s * 0.10f, cy + s * 0.19f, s * 0.20f, s * 0.085f, 152f)
        drawBotanicalLeaf(cx + s * 0.08f, cy - s * 0.27f, s * 0.19f, s * 0.08f, -18f)
        // Tiny red olive blossoms
        drawCircle(RubyBright, radius = s * 0.028f, center = Offset(cx - s * 0.18f, cy - s * 0.26f))
        drawCircle(RubyBright, radius = s * 0.028f, center = Offset(cx + s * 0.19f, cy - s * 0.09f))
    }

    // Organic gnarled olivewood cudgel silhouette
    val club = Path().apply {
        moveTo(cx - s * 0.06f, bottomY)
        lineTo(cx + s * 0.06f, bottomY)
        cubicTo(cx + s * 0.10f, cy + s * 0.14f, cx + s * 0.155f, cy - s * 0.10f, cx + s * 0.14f, topY + s * 0.14f)
        cubicTo(cx + s * 0.135f, topY - s * 0.02f, cx - s * 0.135f, topY - s * 0.02f, cx - s * 0.14f, topY + s * 0.14f)
        cubicTo(cx - s * 0.155f, cy - s * 0.10f, cx - s * 0.10f, cy + s * 0.14f, cx - s * 0.06f, bottomY)
        close()
    }
    drawPath(
        club,
        brush = Brush.horizontalGradient(
            colors = listOf(WoodShadow, WoodHighlight, WoodRich, WoodShadow),
            startX = cx - s * 0.15f,
            endX = cx + s * 0.15f
        )
    )
    // Bark knots with lighter inner ring
    drawOval(WoodShadow.copy(alpha = 0.78f), topLeft = Offset(cx - s * 0.06f, cy - s * 0.25f), size = Size(s * 0.10f, s * 0.055f))
    drawOval(WoodHighlight.copy(alpha = 0.45f), topLeft = Offset(cx - s * 0.04f, cy - s * 0.238f), size = Size(s * 0.055f, s * 0.028f))
    drawOval(WoodShadow.copy(alpha = 0.78f), topLeft = Offset(cx - s * 0.015f, cy + s * 0.09f), size = Size(s * 0.09f, s * 0.05f))
    // Subtle wood-grain lines
    drawLine(WoodShadow.copy(alpha = 0.50f), Offset(cx - s * 0.04f, cy - s * 0.34f), Offset(cx - s * 0.02f, cy - s * 0.04f), strokeWidth = (s * 0.014f).coerceAtLeast(0.4f))
    drawLine(WoodShadow.copy(alpha = 0.50f), Offset(cx + s * 0.05f, cy - s * 0.18f), Offset(cx + s * 0.025f, cy + s * 0.20f), strokeWidth = (s * 0.014f).coerceAtLeast(0.4f))
    drawPath(club, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))

    // Crimson & gold leather collar ring near grip
    drawRoundRect(
        color = RubyRich,
        topLeft = Offset(cx - s * 0.10f, cy + s * 0.22f),
        size = Size(s * 0.20f, s * 0.075f),
        cornerRadius = CornerRadius(s * 0.02f, s * 0.02f)
    )
    drawLine(GoldHighlight, Offset(cx - s * 0.09f, cy + s * 0.258f), Offset(cx + s * 0.09f, cy + s * 0.258f), strokeWidth = (s * 0.018f).coerceAtLeast(0.5f))
    drawRoundRect(
        color = CardInk,
        topLeft = Offset(cx - s * 0.10f, cy + s * 0.22f),
        size = Size(s * 0.20f, s * 0.075f),
        cornerRadius = CornerRadius(s * 0.02f, s * 0.02f),
        style = Stroke(width = sw * 0.85f)
    )
}

private fun DrawScope.drawBotanicalLeaf(cx: Float, cy: Float, length: Float, width: Float, angle: Float) {
    rotate(angle, pivot = Offset(cx, cy)) {
        val leaf = Path().apply {
            moveTo(cx - length * 0.08f, cy)
            cubicTo(cx + length * 0.25f, cy - width * 1.15f, cx + length * 0.72f, cy - width * 0.90f, cx + length, cy)
            cubicTo(cx + length * 0.72f, cy + width * 0.90f, cx + length * 0.25f, cy + width * 1.15f, cx - length * 0.08f, cy)
            close()
        }
        drawPath(
            leaf,
            brush = Brush.linearGradient(
                listOf(LeafBright, LeafDeep),
                Offset(cx, cy - width),
                Offset(cx + length, cy + width)
            )
        )
        // Midrib vein
        drawLine(
            color = Color(0xFFBFF0CE).copy(alpha = 0.75f),
            start = Offset(cx, cy),
            end = Offset(cx + length * 0.86f, cy),
            strokeWidth = (width * 0.14f).coerceAtLeast(0.45f)
        )
        drawPath(leaf, color = CardInk.copy(alpha = 0.72f), style = Stroke(width = (width * 0.18f).coerceAtLeast(0.5f)))
    }
}
