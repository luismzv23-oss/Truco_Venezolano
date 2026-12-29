package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.monetization.CosmeticCatalog
import com.example.monetization.EconomyState
import com.example.monetization.PassLevelReward
import com.example.monetization.ProductKind
import com.example.monetization.StoreProduct
import com.example.monetization.WheelSlice
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.GoldBright
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

@Composable
fun RouletteTabContent(
    economy: EconomyState,
    isAdLoading: Boolean,
    onSpin: (useExtraAd: Boolean, onResult: (Int, WheelSlice) -> Unit) -> Unit,
    onClaimBonusChest: () -> Unit,
    onSectorTick: () -> Unit,
    onWinSound: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val slices = CosmeticCatalog.wheelSlices
    val sliceAngle = 360f / slices.size
    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var lastWon by remember { mutableStateOf<WheelSlice?>(null) }
    var lastSector by remember { mutableIntStateOf(-1) }

    val hasFree = economy.hasFreeSpinToday()
    val extraLeft = economy.extraSpinsRemainingToday()
    val chestsLeft = economy.bonusChestsRemainingToday()

    // Trigger subtle tick sound when wheel crosses a sector boundary during spin
    LaunchedEffect(rotation.value, isSpinning) {
        if (!isSpinning) return@LaunchedEffect
        val sector = floor((rotation.value % 360f) / sliceAngle).toInt()
        if (sector != lastSector) {
            lastSector = sector
            onSectorTick()
        }
    }

    fun startSpin(useExtraAd: Boolean) {
        if (isSpinning || isAdLoading) return
        onSpin(useExtraAd) { targetIndex, slice ->
            isSpinning = true
            lastWon = null
            scope.launch {
                val curMod = ((rotation.value % 360f) + 360f) % 360f
                // Pointer sits at top (270 degrees in Canvas coordinates)
                val targetAngle = (270f - (targetIndex * sliceAngle + sliceAngle / 2f) + 360f) % 360f
                val delta = ((targetAngle - curMod) + 360f) % 360f
                val finalDeg = rotation.value + 360f * 5f + delta
                rotation.animateTo(
                    targetValue = finalDeg,
                    animationSpec = tween(durationMillis = 3600, easing = FastOutSlowInEasing)
                )
                isSpinning = false
                lastWon = slice
                onWinSound()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Ruleta de la Vira",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "1 giro gratis cada día. Sin apuestas con dinero real: solo Oro Criollo y XP para tus mesas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        item {
            Box(
                modifier = Modifier.size(296.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(280.dp)) {
                    val diameter = size.minDimension
                    val radius = diameter / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Outer mahogany ring
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF7A4522), Color(0xFF3E1E0D)),
                            center = center,
                            radius = radius
                        ),
                        radius = radius
                    )
                    drawCircle(
                        color = GoldBright,
                        radius = radius - 3.dp.toPx(),
                        style = Stroke(width = 3.dp.toPx())
                    )

                    val wheelInset = 12.dp.toPx()
                    val wheelSize = Size(diameter - wheelInset * 2, diameter - wheelInset * 2)
                    val wheelTopLeft = Offset(wheelInset, wheelInset)
                    val wheelRadius = wheelSize.minDimension / 2f

                    rotate(degrees = rotation.value, pivot = center) {
                        slices.forEachIndexed { idx, slice ->
                            val start = idx * sliceAngle
                            drawArc(
                                color = slice.color,
                                startAngle = start,
                                sweepAngle = sliceAngle,
                                useCenter = true,
                                topLeft = wheelTopLeft,
                                size = wheelSize
                            )
                            drawArc(
                                color = GoldBright.copy(alpha = 0.65f),
                                startAngle = start,
                                sweepAngle = sliceAngle,
                                useCenter = true,
                                topLeft = wheelTopLeft,
                                size = wheelSize,
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                            // Rim golden stud
                            val studRad = Math.toRadians(start.toDouble())
                            val studX = center.x + (wheelRadius + 5.dp.toPx()) * cos(studRad).toFloat()
                            val studY = center.y + (wheelRadius + 5.dp.toPx()) * sin(studRad).toFloat()
                            drawCircle(
                                color = GoldBright,
                                radius = 3.dp.toPx(),
                                center = Offset(studX, studY)
                            )
                        }
                        // Inner golden cap
                        drawCircle(
                            color = EmeraldDeep,
                            radius = 28.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = GoldBright,
                            radius = 28.dp.toPx(),
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }

                    // Pointer triangle at top (270°)
                    val pointerPath = Path().apply {
                        moveTo(center.x, 26.dp.toPx())
                        lineTo(center.x - 13.dp.toPx(), 2.dp.toPx())
                        lineTo(center.x + 13.dp.toPx(), 2.dp.toPx())
                        close()
                    }
                    drawPath(pointerPath, color = GoldBright)
                    drawPath(pointerPath, color = EmeraldDeep, style = Stroke(width = 2.dp.toPx()))
                }

                // Crisp Compose label overlay rotating with the wheel center
                Box(modifier = Modifier.size(280.dp)) {
                    val labelRadiusDp = 82f
                    slices.forEachIndexed { idx, slice ->
                        val midAngleDeg = (rotation.value + idx * sliceAngle + sliceAngle / 2f) % 360f
                        val rad = midAngleDeg * PI / 180.0
                        val xOff = (cos(rad) * labelRadiusDp).toFloat()
                        val yOff = (sin(rad) * labelRadiusDp).toFloat()
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(
                                    start = if (xOff > 0) (xOff * 2).dp else 0.dp,
                                    end = if (xOff < 0) (-xOff * 2).dp else 0.dp,
                                    top = if (yOff > 0) (yOff * 2).dp else 0.dp,
                                    bottom = if (yOff < 0) (-yOff * 2).dp else 0.dp
                                )
                        ) {
                            Text(
                                text = slice.label.replace("\n", " "),
                                color = slice.textColor,
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Center badge
                    Surface(
                        shape = CircleShape,
                        color = EmeraldDeep,
                        border = BorderStroke(2.dp, GoldBright),
                        modifier = Modifier.size(52.dp).align(Alignment.Center)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Casino,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }

        if (lastWon != null) {
            item {
                val prize = lastWon!!
                Surface(
                    color = GoldBright,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = EmeraldDeep)
                        Text(
                            text = if (prize.goldReward > 0) {
                                "¡Ganaste +${prize.goldReward} Oro Criollo!"
                            } else {
                                "¡Ganaste +${prize.xpReward} XP del Pase!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldDeep
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { startSpin(useExtraAd = false) },
                    enabled = hasFree && !isSpinning && !isAdLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = EmeraldDeep),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("spin_free_button")
                ) {
                    Icon(Icons.Rounded.Casino, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            isSpinning -> "Girando..."
                            hasFree -> "Girar gratis ahora"
                            else -> "Giro gratis ya usado hoy"
                        },
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                FilledTonalButton(
                    onClick = { startSpin(useExtraAd = true) },
                    enabled = extraLeft > 0 && !isSpinning && !isAdLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("spin_ad_button")
                ) {
                    if (isAdLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Cargando recompensa...")
                    } else {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (economy.adsRemoved) "Giro extra directo ($extraLeft/2)"
                            else "Giro extra · anuncio opcional ($extraLeft/2)"
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = GoldBright.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = EmeraldFelt)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Cofre rápido +30 Oro", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            if (economy.adsRemoved) "Sin anuncios activo · $chestsLeft disponibles hoy"
                            else "Recompensa opcional · $chestsLeft/3 hoy (vista previa local)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onClaimBonusChest,
                        enabled = chestsLeft > 0 && !isAdLoading,
                        modifier = Modifier.height(48.dp).testTag("bonus_chest_button")
                    ) {
                        Text("Abrir")
                    }
                }
            }
        }
    }
}

@Composable
fun MissionsTabContent(
    economy: EconomyState,
    isAdLoading: Boolean,
    onClaimStreak: () -> Unit,
    onClaimMission: (missionId: String, doubleWithAd: Boolean) -> Unit
) {
    val canStreak = economy.canClaimStreakToday()
    val currentDay = economy.streakDay

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 7-day streak card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Racha Criolla (7 días)", style = MaterialTheme.typography.titleMedium, color = GoldBright, fontWeight = FontWeight.Bold)
                            Text("Entra cada día y suma Oro + 25 XP", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD6EDE3))
                        }
                        Text("Día $currentDay/7", style = MaterialTheme.typography.labelLarge, color = GoldBright, fontWeight = FontWeight.ExtraBold)
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items((1..7).toList()) { day ->
                            val reward = CosmeticCatalog.streakRewards.getOrElse(day - 1) { 25 }
                            val isToday = day == currentDay
                            val isPast = day < currentDay
                            Surface(
                                color = when {
                                    isToday && canStreak -> GoldBright
                                    isPast -> EmeraldFelt
                                    else -> Color(0xFF0E4933)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = if (isToday) BorderStroke(1.5.dp, GoldBright) else null
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "D$day",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isToday && canStreak) EmeraldDeep else Color(0xFFD6EDE3),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "+$reward",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isToday && canStreak) EmeraldDeep else GoldBright,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onClaimStreak,
                        enabled = canStreak,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = EmeraldDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("claim_streak_button")
                    ) {
                        Text(
                            if (canStreak) "Reclamar cofre del Día $currentDay (+${CosmeticCatalog.streakRewards.getOrElse(currentDay - 1) { 25 }} Oro)"
                            else "Racha de hoy ya cobrada",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Misiones de hoy",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(economy.dailyMissions, key = { it.id }) { mission ->
            val pct = (mission.progress.toFloat() / mission.target.toFloat()).coerceIn(0f, 1f)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mission.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "+${mission.goldReward} Oro · +${mission.xpReward} XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldFelt,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (mission.claimed) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Misión cobrada", tint = EmeraldFelt)
                        } else {
                            Text(
                                "${mission.progress}/${mission.target}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { pct },
                        color = if (mission.isComplete) GoldBright else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
                    )

                    if (mission.isComplete && !mission.claimed) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onClaimMission(mission.id, false) },
                                enabled = !isAdLoading,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Reclamar")
                            }
                            FilledTonalButton(
                                onClick = { onClaimMission(mission.id, true) },
                                enabled = !isAdLoading,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (economy.adsRemoved) "Cobrar ×2" else "×2 anuncio", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SeasonPassTabContent(
    economy: EconomyState,
    billingCatalog: List<StoreProduct>,
    isBillingSandbox: Boolean,
    onClaimPassReward: (level: Int, premiumTrack: Boolean) -> Unit,
    onPurchaseProduct: (sku: String) -> Unit
) {
    val level = economy.passLevel
    val xpPct = (economy.xpInCurrentLevel.toFloat() / CosmeticCatalog.XP_PER_LEVEL.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Season progress header
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = GoldBright, modifier = Modifier.size(28.dp))
                            Column {
                                Text("Pase Criollo · Temp. 1", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(
                                    if (economy.seasonPassPremium) "Carril Premium activo" else "Carril Gratis activo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldBright
                                )
                            }
                        }
                        Surface(color = GoldBright, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                "Nivel $level/${CosmeticCatalog.MAX_PASS_LEVEL}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldDeep,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { xpPct },
                        color = GoldBright,
                        trackColor = Color(0xFF0C402C),
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
                    )
                    Text(
                        "${economy.xpInCurrentLevel} / ${CosmeticCatalog.XP_PER_LEVEL} XP para el siguiente nivel",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD6EDE3)
                    )
                }
            }
        }

        // Billing catalog (transparent local mode badge)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Paquetes de Tienda", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                if (isBillingSandbox) {
                    Surface(color = GoldBright.copy(alpha = 0.25f), shape = RoundedCornerShape(999.dp)) {
                        Text(
                            "Catálogo local · sin cobro real",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        items(billingCatalog, key = { it.sku }) { product ->
            val owned = when (product.kind) {
                ProductKind.VIP_MEMBERSHIP -> economy.vipActive
                ProductKind.FLASH_BUNDLE -> product.sku in economy.purchasedBundleIds
                ProductKind.SEASON_PASS_PREMIUM -> economy.seasonPassPremium
                ProductKind.REMOVE_ADS -> economy.adsRemoved
                ProductKind.GOLD_PACK -> false
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = if (product.highlightBadge != null) BorderStroke(1.5.dp, GoldBright) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(product.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val badge = product.discountLabel ?: product.highlightBadge
                            if (badge != null) {
                                Surface(color = GoldBright, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            product.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { onPurchaseProduct(product.sku) },
                        enabled = !owned,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("buy_${product.sku}")
                    ) {
                        Text(if (owned) "Activo" else product.priceDisplay, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 12-level track
        item {
            Text(
                "Recompensas del Pase (Gratis y Premium)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(CosmeticCatalog.passLevels, key = { it.level }) { reward ->
            PassLevelRow(
                reward = reward,
                currentLevel = level,
                isPremiumUnlocked = economy.seasonPassPremium,
                freeClaimed = reward.level in economy.claimedFreeLevels,
                premiumClaimed = reward.level in economy.claimedPremiumLevels,
                onClaim = onClaimPassReward
            )
        }
    }
}

@Composable
private fun PassLevelRow(
    reward: PassLevelReward,
    currentLevel: Int,
    isPremiumUnlocked: Boolean,
    freeClaimed: Boolean,
    premiumClaimed: Boolean,
    onClaim: (level: Int, premiumTrack: Boolean) -> Unit
) {
    val reached = reward.level <= currentLevel
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (reached) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (reached) GoldBright else MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "${reward.level}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (reached) EmeraldDeep else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            PassRewardTile(
                trackLabel = "Gratis",
                rewardLabel = reward.freeLabel,
                unlocked = reached,
                claimed = freeClaimed,
                isPremium = false,
                onClick = { onClaim(reward.level, false) },
                modifier = Modifier.weight(1f)
            )

            PassRewardTile(
                trackLabel = "Premium",
                rewardLabel = reward.premiumLabel,
                unlocked = reached && isPremiumUnlocked,
                claimed = premiumClaimed,
                isPremium = true,
                onClick = { onClaim(reward.level, true) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PassRewardTile(
    trackLabel: String,
    rewardLabel: String,
    unlocked: Boolean,
    claimed: Boolean,
    isPremium: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        claimed -> MaterialTheme.colorScheme.surfaceContainerHighest
        isPremium && unlocked -> GoldBright.copy(alpha = 0.25f)
        unlocked -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    Surface(
        onClick = onClick,
        enabled = unlocked && !claimed,
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = if (isPremium) BorderStroke(1.dp, GoldBright.copy(alpha = 0.7f)) else null,
        modifier = modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(trackLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    rewardLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when {
                claimed -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Cobrado", tint = EmeraldFelt, modifier = Modifier.size(18.dp))
                unlocked -> Icon(Icons.Rounded.MonetizationOn, contentDescription = "Cobrar", tint = EmeraldFelt, modifier = Modifier.size(18.dp))
                else -> Icon(Icons.Rounded.Lock, contentDescription = "Bloqueado", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(16.dp))
            }
        }
    }
}
