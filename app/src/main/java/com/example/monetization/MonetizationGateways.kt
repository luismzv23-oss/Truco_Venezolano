package com.example.monetization

import kotlinx.coroutines.delay

enum class ProductKind {
    VIP_MEMBERSHIP,
    FLASH_BUNDLE,
    SEASON_PASS_PREMIUM,
    REMOVE_ADS,
    GOLD_PACK
}

data class StoreProduct(
    val sku: String,
    val title: String,
    val subtitle: String,
    val priceDisplay: String,
    val kind: ProductKind,
    val goldAmount: Int = 0,
    val highlightBadge: String? = null,
    val discountLabel: String? = null,
    val originalPriceDisplay: String? = null,
    val bundleItemIds: List<String> = emptyList()
)

sealed interface PurchaseOutcome {
    data class Unlocked(val product: StoreProduct, val sandboxMode: Boolean) : PurchaseOutcome
    data class Error(val message: String) : PurchaseOutcome
}

interface BillingGateway {
    val isSandboxCatalog: Boolean
    val catalog: List<StoreProduct>
    suspend fun purchase(sku: String): PurchaseOutcome
}

/**
 * Catálogo local listo para conectar Google Play Billing (`BillingClient`).
 * Mientras no se configuren los IDs reales en Play Console, opera de forma explícita
 * en modo de prueba/catálogo local (sin cargos reales).
 */
class LocalCatalogBillingGateway : BillingGateway {
    override val isSandboxCatalog: Boolean = true

    override val catalog: List<StoreProduct> = listOf(
        StoreProduct(
            sku = "truco_vip_criollo_mensual",
            title = "VIP Criollo · Membresía",
            subtitle = "+50 Oro diario, +1 giro extra, +25% XP, Sin Anuncios, paño y reverso VIP + 100 Oro hoy.",
            priceDisplay = "$4.99/mes",
            kind = ProductKind.VIP_MEMBERSHIP,
            goldAmount = CosmeticCatalog.VIP_WELCOME_GOLD,
            highlightBadge = "VIP",
            bundleItemIds = listOf(CosmeticCatalog.VIP_FELT_ID, CosmeticCatalog.VIP_BACK_ID)
        ),
        StoreProduct(
            sku = "truco_combo_arranque",
            title = "Combo Arranque Criollo",
            subtitle = "600 Oro + Paño Gran Sabana + Piedras Jade del Orinoco.",
            priceDisplay = "$1.49",
            originalPriceDisplay = "$4.29",
            discountLabel = "-65%",
            kind = ProductKind.FLASH_BUNDLE,
            goldAmount = 600,
            highlightBadge = "Oferta",
            bundleItemIds = listOf("felt_gran_sabana", "stones_jade")
        ),
        StoreProduct(
            sku = "truco_pase_criollo_s1",
            title = "Pase Criollo · Temporada 1",
            subtitle = "Desbloquea el carril Premium (paños, reversos, piedras y frases).",
            priceDisplay = "$2.99",
            kind = ProductKind.SEASON_PASS_PREMIUM,
            highlightBadge = "Popular"
        ),
        StoreProduct(
            sku = "truco_sin_anuncios",
            title = "Sin Anuncios + 200 Oro",
            subtitle = "Cobra recompensas opcionales directo sin publicidad.",
            priceDisplay = "$1.99",
            kind = ProductKind.REMOVE_ADS,
            goldAmount = 200
        ),
        StoreProduct(
            sku = "truco_oro_500",
            title = "Bolsa de 500 Oro Criollo",
            subtitle = "Ideal para paños finos y packs de frases.",
            priceDisplay = "$0.99",
            kind = ProductKind.GOLD_PACK,
            goldAmount = 500
        ),
        StoreProduct(
            sku = "truco_oro_1500",
            title = "Cofre de 1.500 Oro Criollo",
            subtitle = "El mejor valor para coleccionar toda la mesa.",
            priceDisplay = "$2.49",
            kind = ProductKind.GOLD_PACK,
            goldAmount = 1500,
            highlightBadge = "Mejor valor"
        )
    )

    override suspend fun purchase(sku: String): PurchaseOutcome {
        val product = catalog.firstOrNull { it.sku == sku }
            ?: return PurchaseOutcome.Error("Producto no encontrado en el catálogo.")
        delay(450L)
        return PurchaseOutcome.Unlocked(product = product, sandboxMode = true)
    }
}

enum class RewardedAdPlacement(val label: String, val adUnitKey: String) {
    EXTRA_ROULETTE_SPIN("Giro extra en Ruleta", "ADMOB_UNIT_EXTRA_SPIN"),
    DOUBLE_MISSION("Duplicar misión diaria", "ADMOB_UNIT_DOUBLE_MISSION"),
    BONUS_GOLD_CHEST("Cofre +30 Oro", "ADMOB_UNIT_BONUS_CHEST")
}

sealed interface AdRewardOutcome {
    data class Earned(val placement: RewardedAdPlacement, val sandboxMode: Boolean) : AdRewardOutcome
    data class Unavailable(val message: String) : AdRewardOutcome
}

interface RewardedAdGateway {
    val isSandboxMode: Boolean
    suspend fun showRewardedAd(placement: RewardedAdPlacement, adsRemoved: Boolean): AdRewardOutcome
}

/**
 * Pasarela de anuncios recompensados lista para AdMob.
 * Si el usuario adquirió «Sin Anuncios», otorga la recompensa directa; si no,
 * simula de forma explícita la vista previa local hasta configurar el App ID real.
 */
class LocalPreviewRewardedAdGateway : RewardedAdGateway {
    override val isSandboxMode: Boolean = true

    override suspend fun showRewardedAd(
        placement: RewardedAdPlacement,
        adsRemoved: Boolean
    ): AdRewardOutcome {
        if (!adsRemoved) {
            delay(850L)
        }
        return AdRewardOutcome.Earned(placement = placement, sandboxMode = !adsRemoved)
    }
}
