package com.example.ui.components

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
import com.example.domain.SpanishSuit

internal val CardInk = Color(0xFF23160E)
internal val GoldHighlight = Color(0xFFFFF0A8)
internal val GoldBrightCard = Color(0xFFE7AE26)
internal val GoldDeep = Color(0xFF8A5908)
internal val RubyBright = Color(0xFFE23D36)
internal val RubyRich = Color(0xFFB31D22)
internal val RubyDeep = Color(0xFF6B0F13)
internal val SteelBright = Color(0xFFE3EEF8)
internal val SteelMidTone = Color(0xFF5A87B0)
internal val SteelShadow = Color(0xFF1A3A5B)
internal val WoodHighlight = Color(0xFFC8874E)
internal val WoodRich = Color(0xFF7B4620)
internal val WoodShadow = Color(0xFF3A1E0A)
internal val LeafBright = Color(0xFF5AC27F)
internal val LeafDeep = Color(0xFF1E5E38)

private val SkinLight = Color(0xFFF6D5B0)
private val SkinShadow = Color(0xFFD5A072)
private val CheekBlush = Color(0xFFD97C6C)
private val HairBrown = Color(0xFF472C1A)
private val BeardGrey = Color(0xFF5A402E)
private val LinenWhite = Color(0xFFFFFCF3)
private val LinenShade = Color(0xFFE5DAC4)
private val LeatherBoot = Color(0xFF3E2616)
private val HorseCreamLight = Color(0xFFFBF5E8)
private val HorseCreamShade = Color(0xFFCDBEA3)
private val HorseBayLight = Color(0xFFA05F35)
private val HorseBayShade = Color(0xFF562C14)

private fun liveryPrimary(suit: SpanishSuit): Color = when (suit) {
    SpanishSuit.OROS -> RubyRich
    SpanishSuit.COPAS -> Color(0xFF1D4E89)
    SpanishSuit.ESPADAS -> Color(0xFF1B6544)
    SpanishSuit.BASTOS -> Color(0xFFA84C14)
}

private fun liveryLight(suit: SpanishSuit): Color = when (suit) {
    SpanishSuit.OROS -> Color(0xFFDC3F3A)
    SpanishSuit.COPAS -> Color(0xFF3774BA)
    SpanishSuit.ESPADAS -> Color(0xFF2D8F63)
    SpanishSuit.BASTOS -> Color(0xFFD9732B)
}

private fun liverySecondary(suit: SpanishSuit): Color = when (suit) {
    SpanishSuit.OROS -> Color(0xFF1F5D40)
    SpanishSuit.COPAS -> RubyRich
    SpanishSuit.ESPADAS -> RubyRich
    SpanishSuit.BASTOS -> Color(0xFF1D4E89)
}

private fun DrawScope.drawCourtBackdropAndPlinth(
    suit: SpanishSuit,
    w: Float,
    h: Float,
    withSunburst: Boolean
) {
    val cx = w * 0.50f
    val primary = liveryPrimary(suit)
    // Subtle arched Renaissance niche behind figure
    val arch = Path().apply {
        moveTo(w * 0.08f, h * 0.84f)
        lineTo(w * 0.08f, h * 0.34f)
        cubicTo(w * 0.08f, h * 0.08f, w * 0.92f, h * 0.08f, w * 0.92f, h * 0.34f)
        lineTo(w * 0.92f, h * 0.84f)
        close()
    }
    drawPath(
        arch,
        brush = Brush.verticalGradient(
            colors = listOf(primary.copy(alpha = 0.09f), GoldHighlight.copy(alpha = 0.14f), Color.Transparent),
            startY = h * 0.06f,
            endY = h * 0.86f
        )
    )
    drawPath(
        arch,
        color = GoldDeep.copy(alpha = 0.25f),
        style = Stroke(width = (w * 0.014f).coerceAtLeast(0.5f))
    )

    if (withSunburst) {
        val sunCenter = Offset(cx, h * 0.27f)
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0)
            val ex = sunCenter.x + (kotlin.math.cos(a) * w * 0.40f).toFloat()
            val ey = sunCenter.y + (kotlin.math.sin(a) * w * 0.40f).toFloat()
            drawLine(
                color = GoldBrightCard.copy(alpha = 0.20f),
                start = sunCenter,
                end = Offset(ex, ey),
                strokeWidth = (w * 0.014f).coerceAtLeast(0.5f)
            )
        }
    }

    // Checkered terrace plinth
    val floorTop = h * 0.81f
    val floorH = h * 0.085f
    val left = w * 0.08f
    val floorW = w * 0.84f
    val tiles = 6
    val tileW = floorW / tiles
    for (i in 0 until tiles) {
        drawRect(
            color = if (i % 2 == 0) Color(0xFF4A7E56).copy(alpha = 0.65f) else Color(0xFFC8A565).copy(alpha = 0.50f),
            topLeft = Offset(left + i * tileW, floorTop),
            size = Size(tileW, floorH)
        )
    }
    drawLine(
        color = CardInk.copy(alpha = 0.60f),
        start = Offset(left, floorTop),
        end = Offset(left + floorW, floorTop),
        strokeWidth = (w * 0.016f).coerceAtLeast(0.6f)
    )
    drawLine(
        color = CardInk.copy(alpha = 0.45f),
        start = Offset(left, floorTop + floorH),
        end = Offset(left + floorW, floorTop + floorH),
        strokeWidth = (w * 0.013f).coerceAtLeast(0.5f)
    )
    // Soft ground contact shadow
    drawOval(
        color = CardInk.copy(alpha = 0.22f),
        topLeft = Offset(w * 0.20f, floorTop + floorH * 0.14f),
        size = Size(w * 0.60f, floorH * 0.68f)
    )
}

private fun DrawScope.drawCourtFace(
    cx: Float,
    cy: Float,
    r: Float,
    strokeW: Float,
    facingLeft: Boolean = true,
    hasBeard: Boolean = false
) {
    val dir = if (facingLeft) -1f else 1f
    // Warm shaded face oval
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(SkinLight, SkinLight, SkinShadow),
            center = Offset(cx + dir * r * 0.15f, cy - r * 0.18f),
            radius = r * 1.35f
        ),
        topLeft = Offset(cx - r * 0.90f, cy - r * 1.04f),
        size = Size(r * 1.80f, r * 2.08f)
    )
    // Nose bridge contour
    val nose = Path().apply {
        moveTo(cx + dir * r * 0.15f, cy - r * 0.24f)
        lineTo(cx + dir * r * 0.42f, cy + r * 0.08f)
        lineTo(cx + dir * r * 0.20f, cy + r * 0.16f)
    }
    drawPath(nose, color = SkinShadow.copy(alpha = 0.85f), style = Stroke(width = strokeW * 0.72f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Cheek blush
    drawCircle(color = CheekBlush.copy(alpha = 0.34f), radius = r * 0.22f, center = Offset(cx - dir * r * 0.12f, cy + r * 0.22f))

    // Eye & brow
    val eyeX = cx + dir * r * 0.32f
    val eyeY = cy - r * 0.14f
    drawLine(
        color = CardInk,
        start = Offset(eyeX - r * 0.18f, eyeY - r * 0.22f),
        end = Offset(eyeX + r * 0.18f, eyeY - r * 0.18f),
        strokeWidth = (strokeW * 0.72f).coerceAtLeast(0.45f),
        cap = StrokeCap.Round
    )
    drawCircle(color = CardInk, radius = (r * 0.11f).coerceAtLeast(0.7f), center = Offset(eyeX, eyeY))

    if (hasBeard) {
        // Regal mustache + forked Spanish royal beard
        val beard = Path().apply {
            moveTo(cx - r * 0.82f, cy + r * 0.12f)
            quadraticTo(cx - r * 0.90f, cy + r * 0.96f, cx - r * 0.20f, cy + r * 1.48f)
            quadraticTo(cx, cy + r * 1.15f, cx + r * 0.20f, cy + r * 1.48f)
            quadraticTo(cx + r * 0.90f, cy + r * 0.96f, cx + r * 0.82f, cy + r * 0.12f)
            quadraticTo(cx + r * 0.42f, cy + r * 0.60f, cx, cy + r * 0.46f)
            quadraticTo(cx - r * 0.42f, cy + r * 0.60f, cx - r * 0.82f, cy + r * 0.12f)
            close()
        }
        drawPath(
            beard,
            brush = Brush.verticalGradient(listOf(HairBrown, BeardGrey), startY = cy, endY = cy + r * 1.48f)
        )
        drawPath(beard, color = CardInk, style = Stroke(width = strokeW * 0.80f, join = StrokeJoin.Round))
        // Mustache curve
        val mustache = Path().apply {
            moveTo(cx - r * 0.42f, cy + r * 0.34f)
            quadraticTo(cx + dir * r * 0.16f, cy + r * 0.18f, cx + dir * r * 0.62f, cy + r * 0.42f)
        }
        drawPath(mustache, color = HairBrown, style = Stroke(width = (r * 0.20f).coerceAtLeast(0.9f), cap = StrokeCap.Round))
    } else {
        // Subtle smile line
        drawLine(
            color = RubyDeep.copy(alpha = 0.72f),
            start = Offset(cx + dir * r * 0.08f, cy + r * 0.42f),
            end = Offset(cx + dir * r * 0.36f, cy + r * 0.38f),
            strokeWidth = (strokeW * 0.70f).coerceAtLeast(0.45f),
            cap = StrokeCap.Round
        )
    }

    // Head outline
    drawOval(
        color = CardInk,
        topLeft = Offset(cx - r * 0.90f, cy - r * 1.04f),
        size = Size(r * 1.80f, r * 2.08f),
        style = Stroke(width = strokeW * 0.90f)
    )
}

private fun DrawScope.drawRuffCollar(cx: Float, cy: Float, rw: Float, rh: Float, strokeW: Float) {
    val pleats = 7
    val step = rw / pleats
    for (i in 0 until pleats) {
        val px = cx - rw / 2f + i * step
        drawOval(
            color = if (i % 2 == 0) LinenWhite else LinenShade,
            topLeft = Offset(px - step * 0.1f, cy - rh / 2f),
            size = Size(step * 1.15f, rh)
        )
    }
    drawOval(
        color = CardInk,
        topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
        size = Size(rw, rh),
        style = Stroke(width = strokeW * 0.75f)
    )
}

/**
 * Sota (10): paje cortesano en perfil tres cuartos, boina emplumada, jubón acuchillado
 * y calzas abombadas, sosteniendo el emblema del palo.
 */
internal fun DrawScope.drawArtisanSota(suit: SpanishSuit, w: Float, h: Float) {
    val cx = w * 0.56f
    val primary = liveryPrimary(suit)
    val light = liveryLight(suit)
    val secondary = liverySecondary(suit)
    val sw = (minOf(w, h) * 0.020f).coerceAtLeast(0.6f)

    drawCourtBackdropAndPlinth(suit, w, h, withSunburst = false)

    // Flowing short cloak behind shoulder
    val cloak = Path().apply {
        moveTo(cx + w * 0.05f, h * 0.34f)
        cubicTo(cx + w * 0.28f, h * 0.40f, cx + w * 0.32f, h * 0.62f, cx + w * 0.24f, h * 0.72f)
        lineTo(cx + w * 0.04f, h * 0.62f)
        close()
    }
    drawPath(cloak, color = secondary)
    drawPath(cloak, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))

    // Articulated legs + stockings + turned-down leather boots
    // Back leg
    drawLine(Color(0xFFE7CC80), Offset(cx + w * 0.08f, h * 0.63f), Offset(cx + w * 0.14f, h * 0.76f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
    drawLine(LeatherBoot, Offset(cx + w * 0.14f, h * 0.74f), Offset(cx + w * 0.15f, h * 0.83f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    drawOval(LeatherBoot, topLeft = Offset(cx + w * 0.05f, h * 0.80f), size = Size(w * 0.16f, h * 0.055f))
    // Front leg
    drawLine(secondary, Offset(cx - w * 0.09f, h * 0.63f), Offset(cx - w * 0.14f, h * 0.76f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
    drawLine(LeatherBoot, Offset(cx - w * 0.14f, h * 0.74f), Offset(cx - w * 0.16f, h * 0.83f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
    drawOval(LeatherBoot, topLeft = Offset(cx - w * 0.26f, h * 0.80f), size = Size(w * 0.16f, h * 0.055f))
    // Boot gold cuffs
    drawLine(GoldBrightCard, Offset(cx - w * 0.19f, h * 0.74f), Offset(cx - w * 0.09f, h * 0.74f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)
    drawLine(GoldBrightCard, Offset(cx + w * 0.09f, h * 0.74f), Offset(cx + w * 0.19f, h * 0.74f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)

    // Puffed trunk hose (gregüescos)
    val hose = Path().apply {
        moveTo(cx - w * 0.16f, h * 0.54f)
        lineTo(cx + w * 0.16f, h * 0.54f)
        cubicTo(cx + w * 0.23f, h * 0.63f, cx + w * 0.19f, h * 0.68f, cx + w * 0.02f, h * 0.67f)
        lineTo(cx - w * 0.02f, h * 0.67f)
        cubicTo(cx - w * 0.19f, h * 0.68f, cx - w * 0.23f, h * 0.63f, cx - w * 0.16f, h * 0.54f)
        close()
    }
    drawPath(hose, brush = Brush.horizontalGradient(listOf(primary, light, primary)))
    // Gold vertical slashes on trunk hose
    for (fx in listOf(-0.10f, -0.02f, 0.06f, 0.12f)) {
        drawLine(GoldHighlight, Offset(cx + w * fx, h * 0.56f), Offset(cx + w * fx * 1.15f, h * 0.65f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
    }
    drawPath(hose, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))

    // Slashed Renaissance doublet (jubón)
    val doublet = Path().apply {
        moveTo(cx - w * 0.15f, h * 0.34f)
        lineTo(cx + w * 0.15f, h * 0.34f)
        lineTo(cx + w * 0.19f, h * 0.56f)
        lineTo(cx - w * 0.19f, h * 0.56f)
        close()
    }
    drawPath(doublet, brush = Brush.horizontalGradient(listOf(primary.copy(alpha = 0.95f), light, primary)))
    // Central gold brocade placket
    drawRect(GoldBrightCard, topLeft = Offset(cx - w * 0.04f, h * 0.34f), size = Size(w * 0.08f, h * 0.22f))
    // Diagonal baldrick sash
    drawLine(GoldHighlight, Offset(cx - w * 0.14f, h * 0.36f), Offset(cx + w * 0.17f, h * 0.54f), strokeWidth = w * 0.04f)
    drawLine(CardInk, Offset(cx - w * 0.14f, h * 0.36f), Offset(cx + w * 0.17f, h * 0.54f), strokeWidth = sw * 0.6f)
    // Gold belt
    drawRoundRect(GoldDeep, topLeft = Offset(cx - w * 0.19f, h * 0.51f), size = Size(w * 0.38f, h * 0.05f), cornerRadius = CornerRadius(3f, 3f))
    drawRoundRect(GoldHighlight, topLeft = Offset(cx - w * 0.05f, h * 0.505f), size = Size(w * 0.10f, h * 0.06f), cornerRadius = CornerRadius(2f, 2f))
    drawPath(doublet, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))

    // Left arm raising the suit emblem
    drawLine(primary, Offset(cx - w * 0.14f, h * 0.37f), Offset(cx - w * 0.28f, h * 0.45f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
    drawLine(CardInk, Offset(cx - w * 0.14f, h * 0.37f), Offset(cx - w * 0.28f, h * 0.45f), strokeWidth = sw * 0.6f, cap = StrokeCap.Round)
    // Right arm akimbo
    drawLine(light, Offset(cx + w * 0.14f, h * 0.37f), Offset(cx + w * 0.25f, h * 0.46f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
    drawLine(primary, Offset(cx + w * 0.25f, h * 0.46f), Offset(cx + w * 0.16f, h * 0.53f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
    drawCircle(SkinLight, radius = w * 0.042f, center = Offset(cx + w * 0.15f, h * 0.53f))

    // Pleated linen ruff collar
    drawRuffCollar(cx, h * 0.335f, w * 0.32f, h * 0.065f, sw)

    // Curled pageboy hair under beret
    val hair = Path().apply {
        moveTo(cx + w * 0.02f, h * 0.19f)
        cubicTo(cx + w * 0.18f, h * 0.20f, cx + w * 0.20f, h * 0.31f, cx + w * 0.10f, h * 0.33f)
        lineTo(cx - w * 0.02f, h * 0.28f)
        close()
    }
    drawPath(hair, color = HairBrown)
    drawPath(hair, color = CardInk, style = Stroke(width = sw * 0.7f))

    // Expressive face
    drawCourtFace(cx, h * 0.245f, w * 0.115f, sw, facingLeft = true, hasBeard = false)

    // Sweeping white/gold ostrich plume
    val plume = Path().apply {
        moveTo(cx + w * 0.06f, h * 0.14f)
        cubicTo(cx + w * 0.18f, h * 0.03f, cx + w * 0.36f, h * 0.07f, cx + w * 0.32f, h * 0.22f)
        cubicTo(cx + w * 0.24f, h * 0.15f, cx + w * 0.14f, h * 0.14f, cx + w * 0.06f, h * 0.18f)
        close()
    }
    drawPath(plume, brush = Brush.linearGradient(listOf(LinenWhite, GoldHighlight), Offset(cx, h * 0.05f), Offset(cx + w * 0.34f, h * 0.22f)))
    drawPath(plume, color = CardInk, style = Stroke(width = sw * 0.7f, join = StrokeJoin.Round))

    // Velvet beret with gold brooch
    val beret = Path().apply {
        moveTo(cx - w * 0.16f, h * 0.20f)
        cubicTo(cx - w * 0.20f, h * 0.09f, cx + w * 0.22f, h * 0.06f, cx + w * 0.18f, h * 0.20f)
        quadraticTo(cx, h * 0.16f, cx - w * 0.16f, h * 0.20f)
        close()
    }
    drawPath(beret, brush = Brush.verticalGradient(listOf(light, primary)))
    drawPath(beret, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))
    drawCircle(GoldHighlight, radius = w * 0.034f, center = Offset(cx + w * 0.04f, h * 0.14f))
    drawCircle(RubyBright, radius = w * 0.017f, center = Offset(cx + w * 0.04f, h * 0.14f))

    // Raised large crisp suit emblem held by the hand
    val emblemSize = when (suit) {
        SpanishSuit.OROS -> minOf(w, h) * 0.38f
        SpanishSuit.COPAS -> minOf(w, h) * 0.44f
        SpanishSuit.ESPADAS -> h * 0.56f
        SpanishSuit.BASTOS -> h * 0.54f
    }
    drawSuitPip(suit, w * 0.24f, h * 0.44f, emblemSize)
    // Hand gripping front of emblem base
    drawCircle(SkinLight, radius = w * 0.046f, center = Offset(w * 0.27f, h * 0.46f))
    drawCircle(CardInk, radius = w * 0.046f, center = Offset(w * 0.27f, h * 0.46f), style = Stroke(width = sw * 0.7f))
}

/**
 * Caballo (11): corcel andaluz encabritado con patas articuladas, crines ondulantes,
 * gualdrapa bordada y caballero emplumado sosteniendo el palo.
 */
internal fun DrawScope.drawArtisanCaballo(suit: SpanishSuit, w: Float, h: Float) {
    val primary = liveryPrimary(suit)
    val light = liveryLight(suit)
    val secondary = liverySecondary(suit)
    val isLightHorse = suit == SpanishSuit.ESPADAS || suit == SpanishSuit.OROS
    val horseLight = if (isLightHorse) HorseCreamLight else HorseBayLight
    val horseShade = if (isLightHorse) HorseCreamShade else HorseBayShade
    val maneColor = if (isLightHorse) Color(0xFFA99577) else Color(0xFF28160C)
    val sw = (minOf(w, h) * 0.019f).coerceAtLeast(0.55f)

    drawCourtBackdropAndPlinth(suit, w, h, withSunburst = false)

    // Flowing tail behind hindquarters
    val tail = Path().apply {
        moveTo(w * 0.72f, h * 0.58f)
        cubicTo(w * 0.88f, h * 0.56f, w * 0.90f, h * 0.74f, w * 0.80f, h * 0.82f)
        cubicTo(w * 0.79f, h * 0.72f, w * 0.74f, h * 0.68f, w * 0.68f, h * 0.64f)
        close()
    }
    drawPath(tail, color = maneColor)
    drawPath(tail, color = CardInk, style = Stroke(width = sw * 0.85f, join = StrokeJoin.Round))

    // Back articulated legs
    drawHorseLeg(w * 0.66f, h * 0.64f, w * 0.73f, h * 0.72f, w * 0.74f, h * 0.83f, horseShade, sw)
    drawHorseLeg(w * 0.58f, h * 0.65f, w * 0.63f, h * 0.73f, w * 0.60f, h * 0.83f, horseLight, sw)
    // Raised front articulated legs (rearing!)
    drawHorseLeg(w * 0.36f, h * 0.63f, w * 0.25f, h * 0.70f, w * 0.30f, h * 0.80f, horseShade, sw)
    drawHorseLeg(w * 0.28f, h * 0.60f, w * 0.14f, h * 0.62f, w * 0.18f, h * 0.72f, horseLight, sw)

    // Sculpted horse barrel / chest / haunches
    val body = Path().apply {
        moveTo(w * 0.22f, h * 0.56f)
        cubicTo(w * 0.20f, h * 0.48f, w * 0.42f, h * 0.46f, w * 0.56f, h * 0.49f)
        cubicTo(w * 0.72f, h * 0.47f, w * 0.78f, h * 0.58f, w * 0.70f, h * 0.67f)
        cubicTo(w * 0.56f, h * 0.72f, w * 0.36f, h * 0.70f, w * 0.24f, h * 0.63f)
        close()
    }
    drawPath(body, brush = Brush.verticalGradient(listOf(horseLight, horseShade), startY = h * 0.46f, endY = h * 0.72f))
    drawPath(body, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))

    // Flowing wavy mane along arched neck
    val mane = Path().apply {
        moveTo(w * 0.28f, h * 0.33f)
        cubicTo(w * 0.40f, h * 0.36f, w * 0.42f, h * 0.48f, w * 0.37f, h * 0.54f)
        lineTo(w * 0.30f, h * 0.50f)
        close()
    }
    drawPath(mane, color = maneColor)
    drawPath(mane, color = CardInk, style = Stroke(width = sw * 0.7f))

    // Arched Andalusian neck + proud sculpted head
    val neckHead = Path().apply {
        moveTo(w * 0.22f, h * 0.56f)
        cubicTo(w * 0.22f, h * 0.44f, w * 0.16f, h * 0.38f, w * 0.20f, h * 0.33f)
        // Ears
        lineTo(w * 0.21f, h * 0.28f)
        lineTo(w * 0.25f, h * 0.32f)
        // Forehead & arched muzzle facing left
        cubicTo(w * 0.16f, h * 0.34f, w * 0.08f, h * 0.39f, w * 0.08f, h * 0.44f)
        cubicTo(w * 0.10f, h * 0.47f, w * 0.17f, h * 0.45f, w * 0.21f, h * 0.43f)
        cubicTo(w * 0.28f, h * 0.47f, w * 0.32f, h * 0.52f, w * 0.35f, h * 0.57f)
        close()
    }
    drawPath(neckHead, brush = Brush.linearGradient(listOf(horseLight, horseShade), Offset(w * 0.10f, h * 0.30f), Offset(w * 0.35f, h * 0.57f)))
    drawPath(neckHead, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))
    // Horse eye & nostril
    drawCircle(CardInk, radius = (w * 0.015f).coerceAtLeast(0.7f), center = Offset(w * 0.185f, h * 0.365f))
    drawCircle(CardInk, radius = (w * 0.011f).coerceAtLeast(0.55f), center = Offset(w * 0.105f, h * 0.435f))
    // Bridle & crimson reins
    drawLine(RubyRich, Offset(w * 0.12f, h * 0.445f), Offset(w * 0.42f, h * 0.455f), strokeWidth = sw * 1.1f)
    drawCircle(GoldBrightCard, radius = (w * 0.017f).coerceAtLeast(0.8f), center = Offset(w * 0.125f, h * 0.445f))

    // Gold-fringed royal caparison (saddle blanket)
    val blanket = Path().apply {
        moveTo(w * 0.38f, h * 0.48f)
        lineTo(w * 0.67f, h * 0.48f)
        lineTo(w * 0.70f, h * 0.65f)
        lineTo(w * 0.36f, h * 0.65f)
        close()
    }
    drawPath(blanket, brush = Brush.verticalGradient(listOf(light, primary)))
    drawPath(blanket, color = GoldHighlight, style = Stroke(width = sw * 1.6f))
    drawPath(blanket, color = CardInk, style = Stroke(width = sw * 0.8f))
    // Corner gold tassels on blanket
    drawCircle(GoldBrightCard, radius = w * 0.022f, center = Offset(w * 0.37f, h * 0.66f))
    drawCircle(GoldBrightCard, radius = w * 0.022f, center = Offset(w * 0.69f, h * 0.66f))

    // Rider fluttering cape
    val cape = Path().apply {
        moveTo(w * 0.56f, h * 0.32f)
        cubicTo(w * 0.72f, h * 0.33f, w * 0.78f, h * 0.44f, w * 0.75f, h * 0.51f)
        lineTo(w * 0.56f, h * 0.48f)
        close()
    }
    drawPath(cape, color = secondary)
    drawPath(cape, color = CardInk, style = Stroke(width = sw * 0.75f))

    // Rider armored/velvet torso & boot in stirrup
    val torso = Path().apply {
        moveTo(w * 0.42f, h * 0.30f)
        lineTo(w * 0.60f, h * 0.30f)
        lineTo(w * 0.63f, h * 0.50f)
        lineTo(w * 0.40f, h * 0.50f)
        close()
    }
    drawPath(torso, brush = Brush.horizontalGradient(listOf(primary, light, primary)))
    drawPath(torso, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))
    drawRect(GoldBrightCard, topLeft = Offset(w * 0.41f, h * 0.44f), size = Size(w * 0.21f, h * 0.04f))
    drawLine(LeatherBoot, Offset(w * 0.49f, h * 0.50f), Offset(w * 0.45f, h * 0.64f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    drawLine(GoldBrightCard, Offset(w * 0.41f, h * 0.65f), Offset(w * 0.49f, h * 0.65f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)

    // Rider face + plumed morión helmet
    drawRuffCollar(w * 0.51f, h * 0.295f, w * 0.24f, h * 0.052f, sw)
    drawCourtFace(w * 0.51f, h * 0.225f, w * 0.092f, sw, facingLeft = true, hasBeard = false)

    // Plume behind helmet
    val helmPlume = Path().apply {
        moveTo(w * 0.58f, h * 0.14f)
        cubicTo(w * 0.68f, h * 0.05f, w * 0.78f, h * 0.10f, w * 0.74f, h * 0.22f)
        cubicTo(w * 0.68f, h * 0.17f, w * 0.62f, h * 0.16f, w * 0.58f, h * 0.18f)
        close()
    }
    drawPath(helmPlume, color = RubyBright)
    drawPath(helmPlume, color = CardInk, style = Stroke(width = sw * 0.7f))

    val helmet = Path().apply {
        moveTo(w * 0.40f, h * 0.18f)
        cubicTo(w * 0.42f, h * 0.07f, w * 0.60f, h * 0.07f, w * 0.62f, h * 0.18f)
        quadraticTo(w * 0.51f, h * 0.15f, w * 0.40f, h * 0.18f)
        close()
    }
    drawPath(helmet, brush = Brush.horizontalGradient(listOf(SteelShadow, SteelBright, SteelMidTone)))
    drawPath(helmet, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))
    // Helmet golden rim & crest
    drawLine(GoldHighlight, Offset(w * 0.40f, h * 0.18f), Offset(w * 0.62f, h * 0.18f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)

    // Rider raised right arm holding the suit emblem on the right
    val emblemSize = when (suit) {
        SpanishSuit.OROS -> minOf(w, h) * 0.34f
        SpanishSuit.COPAS -> minOf(w, h) * 0.38f
        SpanishSuit.ESPADAS -> h * 0.48f
        SpanishSuit.BASTOS -> h * 0.46f
    }
    drawSuitPip(suit, w * 0.77f, h * 0.34f, emblemSize)
    drawCircle(SkinLight, radius = w * 0.036f, center = Offset(w * 0.73f, h * 0.39f))
    drawCircle(CardInk, radius = w * 0.036f, center = Offset(w * 0.73f, h * 0.39f), style = Stroke(width = sw * 0.65f))
}

private fun DrawScope.drawHorseLeg(
    hipX: Float, hipY: Float,
    kneeX: Float, kneeY: Float,
    hoofX: Float, hoofY: Float,
    color: Color,
    sw: Float
) {
    val lw = (size.width * 0.056f).coerceAtLeast(1.8f)
    drawLine(CardInk, Offset(hipX, hipY), Offset(kneeX, kneeY), strokeWidth = lw + sw * 1.3f, cap = StrokeCap.Round)
    drawLine(CardInk, Offset(kneeX, kneeY), Offset(hoofX, hoofY), strokeWidth = lw * 0.85f + sw * 1.3f, cap = StrokeCap.Round)
    drawLine(color, Offset(hipX, hipY), Offset(kneeX, kneeY), strokeWidth = lw, cap = StrokeCap.Round)
    drawLine(color, Offset(kneeX, kneeY), Offset(hoofX, hoofY), strokeWidth = lw * 0.85f, cap = StrokeCap.Round)
    drawOval(CardInk, topLeft = Offset(hoofX - lw * 0.75f, hoofY - lw * 0.3f), size = Size(lw * 1.35f, lw * 0.8f))
}

/**
 * Rey (12): monarca barbado con corona de 5 puntas y joyas, manto de armiño,
 * brocado dorado y cadena real, portando majestuosamente el emblema del palo.
 */
internal fun DrawScope.drawArtisanRey(suit: SpanishSuit, w: Float, h: Float) {
    val cx = w * 0.56f
    val primary = liveryPrimary(suit)
    val light = liveryLight(suit)
    val secondary = liverySecondary(suit)
    val sw = (minOf(w, h) * 0.020f).coerceAtLeast(0.6f)

    drawCourtBackdropAndPlinth(suit, w, h, withSunburst = true)

    // Wide royal crimson/livery outer mantle
    val mantle = Path().apply {
        moveTo(cx - w * 0.22f, h * 0.34f)
        lineTo(cx + w * 0.22f, h * 0.34f)
        cubicTo(cx + w * 0.34f, h * 0.48f, cx + w * 0.36f, h * 0.70f, cx + w * 0.34f, h * 0.82f)
        lineTo(cx - w * 0.30f, h * 0.82f)
        cubicTo(cx - w * 0.32f, h * 0.70f, cx - w * 0.28f, h * 0.48f, cx - w * 0.22f, h * 0.34f)
        close()
    }
    drawPath(mantle, brush = Brush.verticalGradient(listOf(primary, primary, secondary), startY = h * 0.34f, endY = h * 0.82f))
    drawPath(mantle, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))

    // Gold-brocaded front tunic panel
    val brocade = Path().apply {
        moveTo(cx - w * 0.13f, h * 0.36f)
        lineTo(cx + w * 0.13f, h * 0.36f)
        lineTo(cx + w * 0.19f, h * 0.81f)
        lineTo(cx - w * 0.19f, h * 0.81f)
        close()
    }
    drawPath(brocade, brush = Brush.horizontalGradient(listOf(GoldDeep, GoldHighlight, GoldBrightCard, GoldDeep)))
    // Subtle diamond heraldic embroidery down front panel
    for (row in 0 until 4) {
        val ry = h * (0.45f + row * 0.09f)
        val d = Path().apply {
            moveTo(cx, ry - h * 0.025f)
            lineTo(cx + w * 0.055f, ry)
            lineTo(cx, ry + h * 0.025f)
            lineTo(cx - w * 0.055f, ry)
            close()
        }
        drawPath(d, color = primary.copy(alpha = 0.72f))
    }
    drawPath(brocade, color = CardInk, style = Stroke(width = sw * 0.85f))

    // Gold hem border with rubies
    drawRect(GoldBrightCard, topLeft = Offset(cx - w * 0.29f, h * 0.785f), size = Size(w * 0.62f, h * 0.036f))
    drawRect(CardInk, topLeft = Offset(cx - w * 0.29f, h * 0.785f), size = Size(w * 0.62f, h * 0.036f), style = Stroke(width = sw * 0.65f))

    // Ermine fur cape collar with authentic black spots
    val ermine = Path().apply {
        moveTo(cx - w * 0.23f, h * 0.34f)
        cubicTo(cx - w * 0.18f, h * 0.44f, cx + w * 0.18f, h * 0.44f, cx + w * 0.23f, h * 0.34f)
        cubicTo(cx + w * 0.14f, h * 0.30f, cx - w * 0.14f, h * 0.30f, cx - w * 0.23f, h * 0.34f)
        close()
    }
    drawPath(ermine, brush = Brush.verticalGradient(listOf(LinenWhite, LinenShade)))
    drawPath(ermine, color = CardInk, style = Stroke(width = sw * 0.85f, join = StrokeJoin.Round))
    for (fx in listOf(-0.14f, -0.07f, 0f, 0.07f, 0.14f)) {
        drawOval(CardInk, topLeft = Offset(cx + w * fx - 1.3f, h * 0.365f), size = Size(2.6f, (h * 0.024f).coerceAtLeast(2.2f)))
    }

    // Golden royal chain + pectoral medallion
    drawArc(
        color = GoldBrightCard,
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - w * 0.15f, h * 0.35f),
        size = Size(w * 0.30f, h * 0.16f),
        style = Stroke(width = (w * 0.028f).coerceAtLeast(1f))
    )
    drawCircle(GoldHighlight, radius = w * 0.036f, center = Offset(cx, h * 0.51f))
    drawCircle(RubyBright, radius = w * 0.018f, center = Offset(cx, h * 0.51f))

    // Regal velvet belt with buckle
    drawRect(light, topLeft = Offset(cx - w * 0.16f, h * 0.55f), size = Size(w * 0.32f, h * 0.052f))
    drawRect(CardInk, topLeft = Offset(cx - w * 0.16f, h * 0.55f), size = Size(w * 0.32f, h * 0.052f), style = Stroke(width = sw * 0.7f))
    drawRoundRect(GoldHighlight, topLeft = Offset(cx - w * 0.05f, h * 0.542f), size = Size(w * 0.10f, h * 0.068f), cornerRadius = CornerRadius(2f, 2f))

    // Shoulder-length royal hair framing the face
    val backHair = Path().apply {
        moveTo(cx - w * 0.14f, h * 0.21f)
        cubicTo(cx - w * 0.22f, h * 0.26f, cx - w * 0.20f, h * 0.34f, cx - w * 0.10f, h * 0.36f)
        lineTo(cx + w * 0.14f, h * 0.36f)
        cubicTo(cx + w * 0.22f, h * 0.33f, cx + w * 0.22f, h * 0.25f, cx + w * 0.14f, h * 0.20f)
        close()
    }
    drawPath(backHair, color = HairBrown)
    drawPath(backHair, color = CardInk, style = Stroke(width = sw * 0.75f))

    // Bearded monarch face
    drawCourtFace(cx, h * 0.235f, w * 0.12f, sw, facingLeft = true, hasBeard = true)

    // Jeweled 5-point Spanish crown with crimson velvet cap
    drawRoyalCrown(cx, h * 0.065f, w * 0.34f, h * 0.135f, ornate = true)

    // Grand suit emblem held on the left
    val emblemSize = when (suit) {
        SpanishSuit.OROS -> minOf(w, h) * 0.40f
        SpanishSuit.COPAS -> minOf(w, h) * 0.45f
        SpanishSuit.ESPADAS -> h * 0.58f
        SpanishSuit.BASTOS -> h * 0.56f
    }
    drawSuitPip(suit, w * 0.23f, h * 0.45f, emblemSize)
    // King's hand clasping emblem
    drawCircle(SkinLight, radius = w * 0.048f, center = Offset(w * 0.27f, h * 0.48f))
    drawCircle(CardInk, radius = w * 0.048f, center = Offset(w * 0.27f, h * 0.48f), style = Stroke(width = sw * 0.7f))
}

internal fun DrawScope.drawRoyalCrown(cx: Float, topY: Float, cw: Float, ch: Float, ornate: Boolean) {
    val sw = (cw * 0.040f).coerceAtLeast(0.55f)
    if (ornate) {
        // Crimson velvet dome inside crown
        drawOval(
            color = RubyRich,
            topLeft = Offset(cx - cw * 0.40f, topY + ch * 0.18f),
            size = Size(cw * 0.80f, ch * 0.65f)
        )
    }
    val crown = Path().apply {
        moveTo(cx - cw * 0.46f, topY + ch)
        lineTo(cx - cw * 0.52f, topY + ch * 0.24f)
        lineTo(cx - cw * 0.26f, topY + ch * 0.56f)
        lineTo(cx - cw * 0.16f, topY + ch * 0.18f)
        lineTo(cx, topY + ch * 0.42f)
        lineTo(cx, topY)
        lineTo(cx + cw * 0.16f, topY + ch * 0.18f)
        lineTo(cx + cw * 0.26f, topY + ch * 0.56f)
        lineTo(cx + cw * 0.52f, topY + ch * 0.24f)
        lineTo(cx + cw * 0.46f, topY + ch)
        close()
    }
    drawPath(crown, brush = Brush.verticalGradient(listOf(GoldHighlight, GoldBrightCard, GoldDeep), startY = topY, endY = topY + ch))
    drawPath(crown, color = CardInk, style = Stroke(width = sw, join = StrokeJoin.Round))

    // Crown pearl finials
    val pearlR = (cw * 0.046f).coerceAtLeast(0.9f)
    drawCircle(LinenWhite, radius = pearlR, center = Offset(cx, topY))
    drawCircle(LinenWhite, radius = pearlR * 0.85f, center = Offset(cx - cw * 0.50f, topY + ch * 0.22f))
    drawCircle(LinenWhite, radius = pearlR * 0.85f, center = Offset(cx + cw * 0.50f, topY + ch * 0.22f))

    // Jeweled headband
    drawRoundRect(
        color = GoldDeep,
        topLeft = Offset(cx - cw * 0.46f, topY + ch * 0.72f),
        size = Size(cw * 0.92f, ch * 0.28f),
        cornerRadius = CornerRadius(2f, 2f)
    )
    drawCircle(RubyBright, radius = (ch * 0.11f).coerceAtLeast(0.9f), center = Offset(cx, topY + ch * 0.86f))
    drawCircle(Color(0xFF288B5D), radius = (ch * 0.085f).coerceAtLeast(0.7f), center = Offset(cx - cw * 0.26f, topY + ch * 0.86f))
    drawCircle(Color(0xFF288B5D), radius = (ch * 0.085f).coerceAtLeast(0.7f), center = Offset(cx + cw * 0.26f, topY + ch * 0.86f))
}
