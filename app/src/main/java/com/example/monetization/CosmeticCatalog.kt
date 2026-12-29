package com.example.monetization

import androidx.compose.ui.graphics.Color

enum class CosmeticCategory(val label: String) {
    FELT("Paños"),
    CARD_BACK("Reversos"),
    STONES("Piedras"),
    PHRASES("Frases")
}

enum class CosmeticRarity(val label: String, val badgeColor: Color) {
    CRIOLLO("Criollo", Color(0xFF4F8A6B)),
    FINO("Fino", Color(0xFFD4A024)),
    LEYENDA("Leyenda", Color(0xFFE06D3B))
}

data class FeltPalette(
    val woodLight: Color,
    val woodMid: Color,
    val woodDark: Color,
    val feltCenter: Color,
    val feltMid: Color,
    val feltOuter: Color,
    val rimGlow: Color
)

data class StonePalette(
    val malaLit: Color,
    val malaShade: Color,
    val buenaLit: Color,
    val buenaShade: Color
)

data class CosmeticItem(
    val id: String,
    val category: CosmeticCategory,
    val name: String,
    val description: String,
    val rarity: CosmeticRarity,
    val priceGold: Int, // 0 = default free OR pass-exclusive
    val passLevelRequired: Int? = null,
    val passPremiumOnly: Boolean = false,
    val vipExclusive: Boolean = false,
    val feltPalette: FeltPalette? = null,
    val stonePalette: StonePalette? = null,
    val previewPrimary: Color = Color(0xFF1A845A),
    val previewSecondary: Color = Color(0xFFF6D365),
    val phrasePack: List<String> = emptyList()
)

data class TableSkinConfig(
    val felt: FeltPalette,
    val cardBackId: String,
    val stones: StonePalette
)

data class WheelSlice(
    val label: String,
    val goldReward: Int = 0,
    val xpReward: Int = 0,
    val color: Color,
    val textColor: Color
)

data class PassLevelReward(
    val level: Int,
    val freeLabel: String,
    val freeGold: Int = 0,
    val freeItemId: String? = null,
    val premiumLabel: String,
    val premiumGold: Int = 0,
    val premiumItemId: String? = null
)

data class DailyMissionTemplate(
    val id: String,
    val title: String,
    val target: Int,
    val goldReward: Int,
    val xpReward: Int
)

object CosmeticCatalog {

    const val DEFAULT_FELT_ID = "felt_emerald"
    const val DEFAULT_BACK_ID = "back_classic"
    const val DEFAULT_STONES_ID = "stones_river"
    const val DEFAULT_PHRASES_ID = "phrases_classic"

    const val VIP_FELT_ID = "felt_vip_club"
    const val VIP_BACK_ID = "back_vip_royal"
    const val VIP_DAILY_GOLD_BONUS = 50
    const val VIP_WELCOME_GOLD = 100

    const val XP_PER_LEVEL = 100
    const val MAX_PASS_LEVEL = 12

    val items: List<CosmeticItem> = listOf(
        // --- PAÑOS DE MESA ---
        CosmeticItem(
            id = DEFAULT_FELT_ID,
            category = CosmeticCategory.FELT,
            name = "Esmeralda Clásico",
            description = "Paño verde de bar tradicional con caoba.",
            rarity = CosmeticRarity.CRIOLLO,
            priceGold = 0,
            feltPalette = FeltPalette(
                woodLight = Color(0xFF7A4522),
                woodMid = Color(0xFF532B14),
                woodDark = Color(0xFF2D1609),
                feltCenter = Color(0xFF1A845A),
                feltMid = Color(0xFF106544),
                feltOuter = Color(0xFF062C1E),
                rimGlow = Color(0xFFF6D365)
            ),
            previewPrimary = Color(0xFF1A845A),
            previewSecondary = Color(0xFF7A4522)
        ),
        CosmeticItem(
            id = "felt_gran_sabana",
            category = CosmeticCategory.FELT,
            name = "Gran Sabana",
            description = "Verde tepuy profundo con borde oro viejo.",
            rarity = CosmeticRarity.FINO,
            priceGold = 180,
            feltPalette = FeltPalette(
                woodLight = Color(0xFF6B4F2B),
                woodMid = Color(0xFF473319),
                woodDark = Color(0xFF261B0C),
                feltCenter = Color(0xFF2E7D5E),
                feltMid = Color(0xFF1B5742),
                feltOuter = Color(0xFF0B2E22),
                rimGlow = Color(0xFFFFE18A)
            ),
            previewPrimary = Color(0xFF2E7D5E),
            previewSecondary = Color(0xFFFFE18A)
        ),
        CosmeticItem(
            id = "felt_avila",
            category = CosmeticCategory.FELT,
            name = "Nocturno Ávila",
            description = "Azul montaña de noche con luz dorada.",
            rarity = CosmeticRarity.FINO,
            priceGold = 240,
            passLevelRequired = 4,
            passPremiumOnly = false,
            feltPalette = FeltPalette(
                woodLight = Color(0xFF514357),
                woodMid = Color(0xFF33283A),
                woodDark = Color(0xFF191220),
                feltCenter = Color(0xFF244C7A),
                feltMid = Color(0xFF163254),
                feltOuter = Color(0xFF09182B),
                rimGlow = Color(0xFFF6D365)
            ),
            previewPrimary = Color(0xFF244C7A),
            previewSecondary = Color(0xFFF6D365)
        ),
        CosmeticItem(
            id = "felt_lara",
            category = CosmeticCategory.FELT,
            name = "Atardecer Larense",
            description = "Vino tinto crepuscular de Barquisimeto.",
            rarity = CosmeticRarity.LEYENDA,
            priceGold = 380,
            passLevelRequired = 7,
            passPremiumOnly = true,
            feltPalette = FeltPalette(
                woodLight = Color(0xFF8C4A2F),
                woodMid = Color(0xFF5C2C1A),
                woodDark = Color(0xFF2F140B),
                feltCenter = Color(0xFF7D2434),
                feltMid = Color(0xFF571622),
                feltOuter = Color(0xFF2B0910),
                rimGlow = Color(0xFFFFB74D)
            ),
            previewPrimary = Color(0xFF7D2434),
            previewSecondary = Color(0xFFFFB74D)
        ),
        CosmeticItem(
            id = "felt_guayana",
            category = CosmeticCategory.FELT,
            name = "Oro de Guayana",
            description = "Ébano y esmeralda con filos dorados.",
            rarity = CosmeticRarity.LEYENDA,
            priceGold = 450,
            passLevelRequired = 12,
            passPremiumOnly = true,
            feltPalette = FeltPalette(
                woodLight = Color(0xFFB58A29),
                woodMid = Color(0xFF6B4F11),
                woodDark = Color(0xFF2E2105),
                feltCenter = Color(0xFF174D43),
                feltMid = Color(0xFF0E302A),
                feltOuter = Color(0xFF061714),
                rimGlow = Color(0xFFFFE57F)
            ),
            previewPrimary = Color(0xFF174D43),
            previewSecondary = Color(0xFFFFE57F)
        ),
        CosmeticItem(
            id = VIP_FELT_ID,
            category = CosmeticCategory.FELT,
            name = "Club Criollo VIP",
            description = "Caoba imperial, terciopelo verde real y ribetes de oro.",
            rarity = CosmeticRarity.LEYENDA,
            priceGold = 0,
            vipExclusive = true,
            feltPalette = FeltPalette(
                woodLight = Color(0xFF9C662C),
                woodMid = Color(0xFF5A3114),
                woodDark = Color(0xFF2B1407),
                feltCenter = Color(0xFF1C6B4E),
                feltMid = Color(0xFF0E4531),
                feltOuter = Color(0xFF041D14),
                rimGlow = Color(0xFFFFDF73)
            ),
            previewPrimary = Color(0xFF1C6B4E),
            previewSecondary = Color(0xFFFFDF73)
        ),

        // --- REVERSOS DE CARTA ---
        CosmeticItem(
            id = DEFAULT_BACK_ID,
            category = CosmeticCategory.CARD_BACK,
            name = "Dorso Carmesí",
            description = "El clásico enrejado dorado de baraja española.",
            rarity = CosmeticRarity.CRIOLLO,
            priceGold = 0,
            previewPrimary = Color(0xFF9E1B22),
            previewSecondary = Color(0xFFF6D365)
        ),
        CosmeticItem(
            id = "back_tricolor",
            category = CosmeticCategory.CARD_BACK,
            name = "Tricolor 8 Estrellas",
            description = "Amarillo, azul y rojo con arco de 8 estrellas.",
            rarity = CosmeticRarity.FINO,
            priceGold = 160,
            previewPrimary = Color(0xFF003893),
            previewSecondary = Color(0xFFFFCC00)
        ),
        CosmeticItem(
            id = "back_cuatro",
            category = CosmeticCategory.CARD_BACK,
            name = "Verde Cuatro y Sol",
            description = "Esmeralda real con rosetón solar venezolano.",
            rarity = CosmeticRarity.FINO,
            priceGold = 210,
            passLevelRequired = 3,
            passPremiumOnly = true,
            previewPrimary = Color(0xFF0D5C3C),
            previewSecondary = Color(0xFFFFD54F)
        ),
        CosmeticItem(
            id = "back_ebony_gold",
            category = CosmeticCategory.CARD_BACK,
            name = "Ébano y Oro",
            description = "Reverso de gala en negro mate con filigrana.",
            rarity = CosmeticRarity.LEYENDA,
            priceGold = 340,
            passLevelRequired = 10,
            passPremiumOnly = true,
            previewPrimary = Color(0xFF1B1B1E),
            previewSecondary = Color(0xFFFFE082)
        ),
        CosmeticItem(
            id = VIP_BACK_ID,
            category = CosmeticCategory.CARD_BACK,
            name = "Dorado Real VIP",
            description = "Reverso exclusivo de terciopelo esmeralda y corona de oro.",
            rarity = CosmeticRarity.LEYENDA,
            priceGold = 0,
            vipExclusive = true,
            previewPrimary = Color(0xFF0E4F38),
            previewSecondary = Color(0xFFFFDF73)
        ),

        // --- PIEDRAS (MALAS Y BUENAS) ---
        CosmeticItem(
            id = DEFAULT_STONES_ID,
            category = CosmeticCategory.STONES,
            name = "Río y Oro",
            description = "Terracota en Malas y dorado en Buenas.",
            rarity = CosmeticRarity.CRIOLLO,
            priceGold = 0,
            stonePalette = StonePalette(
                malaLit = Color(0xFFE07A3A),
                malaShade = Color(0xFF8C3B14),
                buenaLit = Color(0xFFF6D365),
                buenaShade = Color(0xFFA67910)
            ),
            previewPrimary = Color(0xFFE07A3A),
            previewSecondary = Color(0xFFF6D365)
        ),
        CosmeticItem(
            id = "stones_jade",
            category = CosmeticCategory.STONES,
            name = "Jade del Orinoco",
            description = "Piedras turquesa y esmeralda brillante.",
            rarity = CosmeticRarity.FINO,
            priceGold = 140,
            stonePalette = StonePalette(
                malaLit = Color(0xFF4CC9B0),
                malaShade = Color(0xFF156E5E),
                buenaLit = Color(0xFFA8F9D4),
                buenaShade = Color(0xFF2FA376)
            ),
            previewPrimary = Color(0xFF4CC9B0),
            previewSecondary = Color(0xFFA8F9D4)
        ),
        CosmeticItem(
            id = "stones_amber",
            category = CosmeticCategory.STONES,
            name = "Ámbar y Rubí",
            description = "Carmesí intenso en Malas y miel en Buenas.",
            rarity = CosmeticRarity.FINO,
            priceGold = 190,
            passLevelRequired = 5,
            passPremiumOnly = true,
            stonePalette = StonePalette(
                malaLit = Color(0xFFEF5350),
                malaShade = Color(0xFF8E1418),
                buenaLit = Color(0xFFFFCA28),
                buenaShade = Color(0xFFB26A00)
            ),
            previewPrimary = Color(0xFFEF5350),
            previewSecondary = Color(0xFFFFCA28)
        ),
        CosmeticItem(
            id = "stones_pearl",
            category = CosmeticCategory.STONES,
            name = "Perlas del Caribe",
            description = "Nácar perlado y azul celeste luminoso.",
            rarity = CosmeticRarity.LEYENDA,
            priceGold = 280,
            passLevelRequired = 9,
            passPremiumOnly = true,
            stonePalette = StonePalette(
                malaLit = Color(0xFF80DEEA),
                malaShade = Color(0xFF006064),
                buenaLit = Color(0xFFFFF8E1),
                buenaShade = Color(0xFFB0BEC5)
            ),
            previewPrimary = Color(0xFF80DEEA),
            previewSecondary = Color(0xFFFFF8E1)
        ),

        // --- PACKS DE FRASES CRIOLLAS ---
        CosmeticItem(
            id = DEFAULT_PHRASES_ID,
            category = CosmeticCategory.PHRASES,
            name = "Criollo Clásico",
            description = "Las frases infaltables de toda mesa.",
            rarity = CosmeticRarity.CRIOLLO,
            priceGold = 0,
            previewPrimary = Color(0xFF106544),
            previewSecondary = Color(0xFFF6D365),
            phrasePack = listOf(
                "¡Tira duro!", "¡Miedo no hay!", "¡Te cacé!", "¡Buena esa!",
                "¡Vamos!", "¡Cuidado Perico!", "¡Epa!", "¡Mala mía!", "¡A cobrar!"
            )
        ),
        CosmeticItem(
            id = "phrases_zuliano",
            category = CosmeticCategory.PHRASES,
            name = "Gaitero Zuliano",
            description = "Sabor maracucho pa' picar la mesa.",
            rarity = CosmeticRarity.FINO,
            priceGold = 150,
            previewPrimary = Color(0xFF1565C0),
            previewSecondary = Color(0xFFFFCA28),
            phrasePack = listOf(
                "¡Qué molleja!", "¡Vos sabéis!", "¡Págame pues!", "¡Vergación!",
                "¡Tirala primo!", "¡Con la Chinita!", "¡Anotala vos!", "¡Buen palo!"
            )
        ),
        CosmeticItem(
            id = "phrases_llanero",
            category = CosmeticCategory.PHRASES,
            name = "Llanero Bravo",
            description = "Dichos del llano pa' cantar sin miedo.",
            rarity = CosmeticRarity.FINO,
            priceGold = 175,
            passLevelRequired = 6,
            passPremiumOnly = true,
            previewPrimary = Color(0xFF795548),
            previewSecondary = Color(0xFFFFCC80),
            phrasePack = listOf(
                "¡Cójalo, pariente!", "¡Sabana adentro!", "¡Puro cuero!",
                "¡No se amilane!", "¡Ah mundo!", "¡Arpa y palo!", "¡Esa es ley!"
            )
        ),
        CosmeticItem(
            id = "phrases_oriental",
            category = CosmeticCategory.PHRASES,
            name = "Chispa Oriental",
            description = "Alegría margariteña pa' las partidas.",
            rarity = CosmeticRarity.LEYENDA,
            priceGold = 230,
            passLevelRequired = 8,
            passPremiumOnly = true,
            previewPrimary = Color(0xFF00838F),
            previewSecondary = Color(0xFFFFE082),
            phrasePack = listOf(
                "¡Hijo 'e diablo!", "¡Echate esa!", "¡Pa' la olla!",
                "¡Ayy mi madre!", "¡Qué frescura!", "¡Súbela, compa!", "¡Vamo' allá!"
            )
        )
    )

    val defaultTableSkin: TableSkinConfig
        get() = resolveTableSkin(DEFAULT_FELT_ID, DEFAULT_BACK_ID, DEFAULT_STONES_ID)

    fun itemById(id: String): CosmeticItem? = items.firstOrNull { it.id == id }

    fun itemsByCategory(category: CosmeticCategory): List<CosmeticItem> =
        items.filter { it.category == category }

    fun resolveTableSkin(feltId: String, backId: String, stonesId: String): TableSkinConfig {
        val felt = itemById(feltId)?.feltPalette
            ?: itemById(DEFAULT_FELT_ID)!!.feltPalette!!
        val stones = itemById(stonesId)?.stonePalette
            ?: itemById(DEFAULT_STONES_ID)!!.stonePalette!!
        val back = if (itemById(backId) != null) backId else DEFAULT_BACK_ID
        return TableSkinConfig(felt = felt, cardBackId = back, stones = stones)
    }

    fun resolvePhrases(phrasePackId: String): List<String> =
        itemById(phrasePackId)?.phrasePack?.takeIf { it.isNotEmpty() }
            ?: itemById(DEFAULT_PHRASES_ID)!!.phrasePack

    val wheelSlices: List<WheelSlice> = listOf(
        WheelSlice("+20", goldReward = 20, color = Color(0xFF0E5A3C), textColor = Color(0xFFFFF8DC)),
        WheelSlice("+60 XP", xpReward = 60, color = Color(0xFF1E3F66), textColor = Color(0xFFFFF8DC)),
        WheelSlice("+50", goldReward = 50, color = Color(0xFF7A1C22), textColor = Color(0xFFFFEBA0)),
        WheelSlice("+35", goldReward = 35, color = Color(0xFF532B14), textColor = Color(0xFFFFF8DC)),
        WheelSlice("Perico\n+200", goldReward = 200, color = Color(0xFFD9A426), textColor = Color(0xFF062C1E)),
        WheelSlice("+80", goldReward = 80, color = Color(0xFF106544), textColor = Color(0xFFFFEBA0)),
        WheelSlice("+100 XP", xpReward = 100, color = Color(0xFF284D7A), textColor = Color(0xFFFFF8DC)),
        WheelSlice("+120", goldReward = 120, color = Color(0xFF8C3B14), textColor = Color(0xFFFFF8DC))
    )

    val passLevels: List<PassLevelReward> = listOf(
        PassLevelReward(1, "+40 Oro", freeGold = 40, premiumLabel = "+120 Oro", premiumGold = 120),
        PassLevelReward(2, "+50 Oro", freeGold = 50, premiumLabel = "+100 Oro", premiumGold = 100),
        PassLevelReward(3, "+60 Oro", freeGold = 60, premiumLabel = "Verde Cuatro", premiumItemId = "back_cuatro"),
        PassLevelReward(4, "Nocturno Ávila", freeItemId = "felt_avila", premiumLabel = "+150 Oro", premiumGold = 150),
        PassLevelReward(5, "+60 Oro", freeGold = 60, premiumLabel = "Ámbar y Rubí", premiumItemId = "stones_amber"),
        PassLevelReward(6, "+70 Oro", freeGold = 70, premiumLabel = "Llanero Bravo", premiumItemId = "phrases_llanero"),
        PassLevelReward(7, "+80 Oro", freeGold = 80, premiumLabel = "Atardecer Larense", premiumItemId = "felt_lara"),
        PassLevelReward(8, "+80 Oro", freeGold = 80, premiumLabel = "Chispa Oriental", premiumItemId = "phrases_oriental"),
        PassLevelReward(9, "+90 Oro", freeGold = 90, premiumLabel = "Perlas Caribe", premiumItemId = "stones_pearl"),
        PassLevelReward(10, "+100 Oro", freeGold = 100, premiumLabel = "Ébano y Oro", premiumItemId = "back_ebony_gold"),
        PassLevelReward(11, "+120 Oro", freeGold = 120, premiumLabel = "+250 Oro", premiumGold = 250),
        PassLevelReward(12, "+200 Oro", freeGold = 200, premiumLabel = "Oro de Guayana", premiumItemId = "felt_guayana")
    )

    val dailyMissionPool: List<DailyMissionTemplate> = listOf(
        DailyMissionTemplate("play_hands", "Juega 3 manos contra el Bot", target = 3, goldReward = 45, xpReward = 45),
        DailyMissionTemplate("call_chants", "Canta Truco o Envido 3 veces", target = 3, goldReward = 40, xpReward = 40),
        DailyMissionTemplate("win_hand", "Gana 2 manos en la mesa", target = 2, goldReward = 55, xpReward = 55),
        DailyMissionTemplate("send_signal", "Envía una seña o frase rápida", target = 2, goldReward = 35, xpReward = 35),
        DailyMissionTemplate("score_match", "Anota puntos en el Anotador", target = 1, goldReward = 35, xpReward = 30),
        DailyMissionTemplate("online_play", "Juega o crea 1 sala online", target = 1, goldReward = 65, xpReward = 70)
    )

    val streakRewards: List<Int> = listOf(20, 30, 40, 50, 65, 85, 150)

    val tournamentTiers: List<TournamentTier> = listOf(
        TournamentTier(
            id = "copa_popular",
            name = "Mesa Popular",
            subtitle = "3 rondas · rival accesible",
            entryGold = 50,
            prizeGold = 120,
            xpReward = 90,
            badgeColor = Color(0xFF2E7D5E),
            opponents = listOf("Don Paco", "La Negra Rosa", "Taita Julián")
        ),
        TournamentTier(
            id = "copa_fina",
            name = "Salón Fino",
            subtitle = "3 rondas · bots pícaros",
            entryGold = 120,
            prizeGold = 300,
            xpReward = 150,
            badgeColor = Color(0xFFC6932C),
            opponents = listOf("El Catire", "Zuliano Vivo", "El Llano Bravo")
        ),
        TournamentTier(
            id = "gran_copa",
            name = "Gran Copa",
            subtitle = "3 rondas · pozo máximo",
            entryGold = 250,
            prizeGold = 700,
            xpReward = 240,
            badgeColor = Color(0xFF9E1B22),
            opponents = listOf("Maestra Carmen", "Rey del Envido", "Leyenda Criolla")
        )
    )

    fun tournamentTierById(id: String): TournamentTier? = tournamentTiers.firstOrNull { it.id == id }
}

data class TournamentTier(
    val id: String,
    val name: String,
    val subtitle: String,
    val entryGold: Int,
    val prizeGold: Int,
    val xpReward: Int,
    val badgeColor: Color,
    val opponents: List<String>
)
