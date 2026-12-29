package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.monetization.CosmeticCatalog
import com.example.monetization.EconomyState
import com.example.monetization.StoreProduct
import com.example.ui.components.CardBackView
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldBurnished
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun VipMembershipTabContent(
    economy: EconomyState,
    billingCatalog: List<StoreProduct>,
    isBillingSandbox: Boolean,
    onClaimVipDailyBonus: () -> Unit,
    onPurchaseProduct: (sku: String) -> Unit
) {
    val vipProduct = remember(billingCatalog) {
        billingCatalog.firstOrNull { it.sku == "truco_vip_criollo_mensual" }
    }
    val flashBundle = remember(billingCatalog) {
        billingCatalog.firstOrNull { it.sku == "truco_combo_arranque" }
    }
    val canClaimDaily = economy.canClaimVipDailyBonus()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Royal VIP Hero Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    width = if (economy.vipActive) 2.dp else 1.4.dp,
                    brush = Brush.linearGradient(listOf(GoldBright, GoldBurnished, GoldBright))
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF3E2210),
                                    Color(0xFF1E3A2E),
                                    Color(0xFF0A241B)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(listOf(Color(0xFFFFF0B8), GoldBright, GoldBurnished))
                                        )
                                ) {
                                    Icon(
                                        Icons.Rounded.WorkspacePremium,
                                        contentDescription = "Club VIP Criollo",
                                        tint = EmeraldDeep,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Club VIP Criollo",
                                        fontFamily = FrauncesFontFamily,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFF6D6),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (economy.vipActive) "Membresía activa · Beneficios desbloqueados"
                                        else "Más oro, prestigio y mesa real exclusiva",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD6EDE3)
                                    )
                                }
                            }
                            Surface(
                                color = if (economy.vipActive) GoldBright else Color(0x33F6D365),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, GoldBright)
                            ) {
                                Text(
                                    text = if (economy.vipActive) "ACTIVO" else "CLUB",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (economy.vipActive) EmeraldDeep else GoldBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Preview of exclusive VIP felt + royal card back
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0x55061B14))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val vipFelt = CosmeticCatalog.itemById(CosmeticCatalog.VIP_FELT_ID)?.feltPalette
                            if (vipFelt != null) {
                                Canvas(modifier = Modifier.size(width = 74.dp, height = 50.dp)) {
                                    drawRoundRect(
                                        color = vipFelt.woodMid,
                                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                                    )
                                    drawRoundRect(
                                        brush = Brush.radialGradient(
                                            colors = listOf(vipFelt.feltCenter, vipFelt.feltMid, vipFelt.feltOuter)
                                        ),
                                        topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                                        size = Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx()),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )
                                    drawRoundRect(
                                        color = vipFelt.rimGlow,
                                        topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                                        size = Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx()),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                        style = Stroke(width = 1.2.dp.toPx())
                                    )
                                }
                            }
                            CardBackView(width = 36.dp, styleId = CosmeticCatalog.VIP_BACK_ID)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Exclusivos de Miembro",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBright
                                )
                                Text(
                                    text = "Paño Club Criollo VIP + Reverso Dorado Real + Insignia VIP en mesa.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE7F5EE)
                                )
                            }
                        }

                        // Perks list
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            VipPerkRow(Icons.Rounded.MonetizationOn, "+${CosmeticCatalog.VIP_DAILY_GOLD_BONUS} Oro cada día al entrar")
                            VipPerkRow(Icons.Rounded.Casino, "+1 giro extra diario en la Ruleta (3 en total)")
                            VipPerkRow(Icons.Rounded.TrendingUp, "+25% XP en misiones, partidas y torneos")
                            VipPerkRow(Icons.Rounded.Style, "Paño y reverso VIP + insignia dorada en mesa")
                            VipPerkRow(Icons.Rounded.Block, "Recompensas directas sin anuncios")
                        }

                        // Action CTA
                        if (economy.vipActive) {
                            Button(
                                onClick = onClaimVipDailyBonus,
                                enabled = canClaimDaily,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldBright,
                                    contentColor = EmeraldDeep,
                                    disabledContainerColor = Color(0x33FFFFFF),
                                    disabledContentColor = Color(0xCCD6EDE3)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("vip_claim_daily_button")
                            ) {
                                Icon(
                                    if (canClaimDaily) Icons.Rounded.AutoAwesome else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (canClaimDaily) "Reclamar +${CosmeticCatalog.VIP_DAILY_GOLD_BONUS} Oro VIP de hoy"
                                    else "Bono VIP de hoy cobrado",
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        } else if (vipProduct != null) {
                            Button(
                                onClick = { onPurchaseProduct(vipProduct.sku) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldBright,
                                    contentColor = EmeraldDeep
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("buy_vip_criollo_button")
                            ) {
                                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Activar VIP Criollo · ${vipProduct.priceDisplay}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                            }
                            Text(
                                text = "Incluye +${CosmeticCatalog.VIP_WELCOME_GOLD} Oro de bienvenida al instante.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFE59E)
                            )
                        }

                        if (isBillingSandbox) {
                            Surface(
                                color = Color(0x44000000),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Catálogo local de demostración · sin cobro real",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD6EDE3),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Flash bundle offer
        if (flashBundle != null && flashBundle.sku !in economy.purchasedBundleIds) {
            item {
                FlashOfferBanner(
                    product = flashBundle,
                    expiresAtMillis = economy.bundleExpiresAtMillis,
                    isBillingSandbox = isBillingSandbox,
                    onPurchase = { onPurchaseProduct(flashBundle.sku) }
                )
            }
        }
    }
}

@Composable
private fun VipPerkRow(icon: ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color(0x28F6D365))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GoldBright,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFF6FBF8)
        )
    }
}

@Composable
fun FlashOfferBanner(
    product: StoreProduct,
    expiresAtMillis: Long,
    isBillingSandbox: Boolean,
    onPurchase: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(expiresAtMillis) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val remainingSec = ((expiresAtMillis - nowMillis).coerceAtLeast(0L) / 1000L)
    val hours = remainingSec / 3600L
    val mins = (remainingSec % 3600L) / 60L
    val secs = remainingSec % 60L
    val timerText = "%02d:%02d:%02d".format(hours, mins, secs)

    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, Color(0xFFFFB74D)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF4F1D14)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF6B2318), Color(0xFF4A1811), Color(0xFF2D1609))
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    Icon(
                        Icons.Rounded.LocalOffer,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = product.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFF4D6),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (product.discountLabel != null) {
                    Surface(color = GoldBright, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = product.discountLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = EmeraldDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = product.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFF6E2D5)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = Color(0xFFFFCC80),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (remainingSec > 0L) timerText else "Por expirar",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFCC80)
                        )
                    }
                    if (isBillingSandbox) {
                        Text(
                            text = "Catálogo local · sin cobro",
                            fontSize = 10.sp,
                            color = Color(0xFFD5B5A6)
                        )
                    }
                }

                Button(
                    onClick = onPurchase,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = EmeraldDeep
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("buy_flash_bundle_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (product.originalPriceDisplay != null) {
                            Text(
                                text = product.originalPriceDisplay,
                                fontSize = 11.sp,
                                textDecoration = TextDecoration.LineThrough,
                                color = EmeraldDeep.copy(alpha = 0.65f)
                            )
                        }
                        Text(
                            text = product.priceDisplay,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
