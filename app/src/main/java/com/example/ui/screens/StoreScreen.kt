package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.monetization.CosmeticCatalog
import com.example.monetization.CosmeticCategory
import com.example.monetization.CosmeticItem
import com.example.monetization.EconomyState
import com.example.monetization.StoreProduct
import com.example.monetization.WheelSlice
import com.example.ui.components.CardBackView
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.GoldBright

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreScreen(
    economy: EconomyState,
    billingCatalog: List<StoreProduct>,
    isBillingSandbox: Boolean,
    isAdLoading: Boolean,
    onBuyOrEquip: (CosmeticItem) -> Unit,
    onSpinRoulette: (useExtraAd: Boolean, onResult: (Int, WheelSlice) -> Unit) -> Unit,
    onClaimBonusChest: () -> Unit,
    onClaimStreak: () -> Unit,
    onClaimMission: (missionId: String, doubleWithAd: Boolean) -> Unit,
    onClaimPassReward: (level: Int, premiumTrack: Boolean) -> Unit,
    onClaimVipDailyBonus: () -> Unit = {},
    onPurchaseProduct: (sku: String) -> Unit,
    onSectorTick: () -> Unit,
    onWinSound: () -> Unit,
    onBack: () -> Unit,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) } // 0=Tienda, 1=VIP, 2=Ruleta, 3=Retos, 4=Pase
    val vipBadge = economy.canClaimVipDailyBonus()
    val missionBadge = economy.canClaimStreakToday() || economy.dailyMissions.any { it.isComplete && !it.claimed }
    val passBadge = CosmeticCatalog.passLevels.any { r ->
        r.level <= economy.passLevel && (
            r.level !in economy.claimedFreeLevels || (economy.seasonPassPremium && r.level !in economy.claimedPremiumLevels)
            )
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text("Tienda Criolla", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("store_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            actions = {
                Surface(
                    color = GoldBright,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.padding(end = 12.dp).testTag("store_gold_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${economy.gold}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldDeep
                        )
                    }
                }
            }
        )

        val tabs = listOf(
            "Tienda" to false,
            "VIP" to vipBadge,
            "Ruleta" to economy.hasFreeSpinToday(),
            "Retos" to missionBadge,
            "Pase" to passBadge
        )
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, (label, showDot) ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.testTag("store_tab_$idx"),
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (showDot) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(GoldBright)
                                )
                            }
                        }
                    }
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Box(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)) {
                when (selectedTab) {
                    0 -> CosmeticsShopTabContent(
                        economy = economy,
                        billingCatalog = billingCatalog,
                        isBillingSandbox = isBillingSandbox,
                        onBuyOrEquip = onBuyOrEquip,
                        onPurchaseProduct = onPurchaseProduct,
                        onOpenVipTab = { selectedTab = 1 }
                    )
                    1 -> VipMembershipTabContent(
                        economy = economy,
                        billingCatalog = billingCatalog,
                        isBillingSandbox = isBillingSandbox,
                        onClaimVipDailyBonus = onClaimVipDailyBonus,
                        onPurchaseProduct = onPurchaseProduct
                    )
                    2 -> RouletteTabContent(
                        economy = economy,
                        isAdLoading = isAdLoading,
                        onSpin = onSpinRoulette,
                        onClaimBonusChest = onClaimBonusChest,
                        onSectorTick = onSectorTick,
                        onWinSound = onWinSound
                    )
                    3 -> MissionsTabContent(
                        economy = economy,
                        isAdLoading = isAdLoading,
                        onClaimStreak = onClaimStreak,
                        onClaimMission = onClaimMission
                    )
                    else -> SeasonPassTabContent(
                        economy = economy,
                        billingCatalog = billingCatalog,
                        isBillingSandbox = isBillingSandbox,
                        onClaimPassReward = onClaimPassReward,
                        onPurchaseProduct = onPurchaseProduct
                    )
                }
            }
        }
    }
}

@Composable
private fun CosmeticsShopTabContent(
    economy: EconomyState,
    billingCatalog: List<StoreProduct>,
    isBillingSandbox: Boolean,
    onBuyOrEquip: (CosmeticItem) -> Unit,
    onPurchaseProduct: (String) -> Unit,
    onOpenVipTab: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(CosmeticCategory.FELT) }
    val items = remember(selectedCategory) { CosmeticCatalog.itemsByCategory(selectedCategory) }
    val flashBundle = remember(billingCatalog) {
        billingCatalog.firstOrNull { it.sku == "truco_combo_arranque" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CosmeticCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.height(48.dp).testTag("shop_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }

        items(items, key = { it.id }) { item ->
            val unlocked = item.id in economy.unlockedIds
            val equipped = when (item.category) {
                CosmeticCategory.FELT -> economy.equippedFeltId == item.id
                CosmeticCategory.CARD_BACK -> economy.equippedBackId == item.id
                CosmeticCategory.STONES -> economy.equippedStonesId == item.id
                CosmeticCategory.PHRASES -> economy.equippedPhrasesId == item.id
            }
            CosmeticItemCard(
                item = item,
                unlocked = unlocked,
                equipped = equipped,
                canAfford = economy.gold >= item.priceGold,
                onAction = {
                    if (item.vipExclusive && !unlocked) onOpenVipTab() else onBuyOrEquip(item)
                }
            )
        }
    }
}

@Composable
private fun CosmeticItemCard(
    item: CosmeticItem,
    unlocked: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onAction: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = if (equipped) BorderStroke(2.dp, GoldBright) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live miniature preview using actual game styles
            when (item.category) {
                CosmeticCategory.FELT -> {
                    val fp = item.feltPalette!!
                    Canvas(modifier = Modifier.size(width = 76.dp, height = 56.dp)) {
                        drawRoundRect(
                            color = fp.woodMid,
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        )
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(fp.feltCenter, fp.feltMid, fp.feltOuter),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.width * 0.65f
                            ),
                            topLeft = Offset(5.dp.toPx(), 5.dp.toPx()),
                            size = Size(size.width - 10.dp.toPx(), size.height - 10.dp.toPx()),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                        drawRoundRect(
                            color = fp.rimGlow.copy(alpha = 0.7f),
                            topLeft = Offset(5.dp.toPx(), 5.dp.toPx()),
                            size = Size(size.width - 10.dp.toPx(), size.height - 10.dp.toPx()),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
                CosmeticCategory.CARD_BACK -> {
                    Box(modifier = Modifier.width(64.dp), contentAlignment = Alignment.Center) {
                        CardBackView(width = 46.dp, styleId = item.id)
                    }
                }
                CosmeticCategory.STONES -> {
                    val sp = item.stonePalette!!
                    Canvas(modifier = Modifier.size(width = 72.dp, height = 52.dp)) {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(sp.malaLit, sp.malaShade)),
                            radius = 12.dp.toPx(),
                            center = Offset(22.dp.toPx(), 26.dp.toPx())
                        )
                        drawCircle(
                            brush = Brush.radialGradient(listOf(sp.buenaLit, sp.buenaShade)),
                            radius = 12.dp.toPx(),
                            center = Offset(50.dp.toPx(), 26.dp.toPx())
                        )
                    }
                }
                CosmeticCategory.PHRASES -> {
                    Surface(
                        color = item.previewPrimary,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, item.previewSecondary),
                        modifier = Modifier.size(width = 74.dp, height = 54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                            Text(
                                text = item.phrasePack.firstOrNull().orEmpty(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Surface(color = item.rarity.badgeColor, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            item.rarity.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                if (item.category == CosmeticCategory.PHRASES && item.phrasePack.isNotEmpty()) {
                    Text(
                        item.phrasePack.take(3).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldFelt,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when {
                equipped -> {
                    Surface(color = GoldBright, shape = RoundedCornerShape(12.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(16.dp))
                            Text("En uso", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = EmeraldDeep)
                        }
                    }
                }
                unlocked -> {
                    OutlinedButton(
                        onClick = onAction,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("equip_${item.id}")
                    ) {
                        Text("Equipar")
                    }
                }
                item.vipExclusive -> {
                    Button(
                        onClick = onAction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = EmeraldDeep
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("vip_cosmetic_${item.id}")
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("VIP", fontWeight = FontWeight.Black)
                    }
                }
                item.passLevelRequired != null && item.priceGold <= 0 -> {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(12.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text("Nv. ${item.passLevelRequired}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                else -> {
                    Button(
                        onClick = onAction,
                        enabled = true,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAfford) EmeraldDeep else MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = if (canAfford) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("buy_cosmetic_${item.id}")
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${item.priceGold}", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
