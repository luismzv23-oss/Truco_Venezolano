package com.example.monetization

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val Context.economyDataStore by preferencesDataStore(name = "truco_criollo_economy")

data class DailyMissionProgress(
    val id: String,
    val title: String,
    val progress: Int,
    val target: Int,
    val goldReward: Int,
    val xpReward: Int,
    val claimed: Boolean,
    val doubled: Boolean = false
) {
    val isComplete: Boolean get() = progress >= target
}

data class EconomyState(
    val gold: Int = 120, // Bienvenida criolla para explorar la tienda desde el día 1
    val unlockedIds: Set<String> = setOf(
        CosmeticCatalog.DEFAULT_FELT_ID,
        CosmeticCatalog.DEFAULT_BACK_ID,
        CosmeticCatalog.DEFAULT_STONES_ID,
        CosmeticCatalog.DEFAULT_PHRASES_ID
    ),
    val equippedFeltId: String = CosmeticCatalog.DEFAULT_FELT_ID,
    val equippedBackId: String = CosmeticCatalog.DEFAULT_BACK_ID,
    val equippedStonesId: String = CosmeticCatalog.DEFAULT_STONES_ID,
    val equippedPhrasesId: String = CosmeticCatalog.DEFAULT_PHRASES_ID,
    val seasonXp: Int = 0,
    val seasonPassPremium: Boolean = false,
    val adsRemoved: Boolean = false,
    val claimedFreeLevels: Set<Int> = emptySet(),
    val claimedPremiumLevels: Set<Int> = emptySet(),
    val streakDay: Int = 1,
    val lastStreakClaimDate: String = "",
    val lastFreeSpinDate: String = "",
    val extraSpinsDate: String = "",
    val extraSpinsUsedToday: Int = 0,
    val bonusChestDate: String = "",
    val bonusChestsUsedToday: Int = 0,
    val missionsDate: String = "",
    val dailyMissions: List<DailyMissionProgress> = emptyList()
) {
    val passLevel: Int
        get() = ((seasonXp / CosmeticCatalog.XP_PER_LEVEL) + 1).coerceIn(1, CosmeticCatalog.MAX_PASS_LEVEL)

    val xpInCurrentLevel: Int
        get() = if (passLevel >= CosmeticCatalog.MAX_PASS_LEVEL) CosmeticCatalog.XP_PER_LEVEL
        else seasonXp % CosmeticCatalog.XP_PER_LEVEL

    val tableSkin: TableSkinConfig
        get() = CosmeticCatalog.resolveTableSkin(equippedFeltId, equippedBackId, equippedStonesId)

    val equippedPhrases: List<String>
        get() = CosmeticCatalog.resolvePhrases(equippedPhrasesId)

    fun hasFreeSpinToday(today: String = EconomyStore.todayKey()): Boolean =
        lastFreeSpinDate != today

    fun extraSpinsRemainingToday(today: String = EconomyStore.todayKey()): Int =
        if (extraSpinsDate != today) 2 else (2 - extraSpinsUsedToday).coerceAtLeast(0)

    fun bonusChestsRemainingToday(today: String = EconomyStore.todayKey()): Int =
        if (bonusChestDate != today) 3 else (3 - bonusChestsUsedToday).coerceAtLeast(0)

    fun canClaimStreakToday(today: String = EconomyStore.todayKey()): Boolean =
        lastStreakClaimDate != today

    val hasClaimableReward: Boolean
        get() {
            val today = EconomyStore.todayKey()
            val missionReady = dailyMissions.any { it.isComplete && !it.claimed }
            val passReady = CosmeticCatalog.passLevels.any { reward ->
                reward.level <= passLevel && (
                    reward.level !in claimedFreeLevels ||
                        (seasonPassPremium && reward.level !in claimedPremiumLevels)
                    )
            }
            return hasFreeSpinToday(today) || canClaimStreakToday(today) || missionReady || passReady
        }
}

class EconomyStore(private val context: Context) {

    private object Keys {
        val GOLD = intPreferencesKey("gold")
        val UNLOCKED_IDS = stringSetPreferencesKey("unlocked_ids")
        val EQUIPPED_FELT = stringPreferencesKey("equipped_felt")
        val EQUIPPED_BACK = stringPreferencesKey("equipped_back")
        val EQUIPPED_STONES = stringPreferencesKey("equipped_stones")
        val EQUIPPED_PHRASES = stringPreferencesKey("equipped_phrases")
        val SEASON_XP = intPreferencesKey("season_xp")
        val PASS_PREMIUM = booleanPreferencesKey("season_pass_premium")
        val ADS_REMOVED = booleanPreferencesKey("ads_removed")
        val CLAIMED_FREE_LVLS = stringSetPreferencesKey("claimed_free_lvls")
        val CLAIMED_PREM_LVLS = stringSetPreferencesKey("claimed_prem_lvls")
        val STREAK_DAY = intPreferencesKey("streak_day")
        val LAST_STREAK_DATE = stringPreferencesKey("last_streak_date")
        val LAST_FREE_SPIN_DATE = stringPreferencesKey("last_free_spin_date")
        val EXTRA_SPINS_DATE = stringPreferencesKey("extra_spins_date")
        val EXTRA_SPINS_USED = intPreferencesKey("extra_spins_used")
        val BONUS_CHEST_DATE = stringPreferencesKey("bonus_chest_date")
        val BONUS_CHESTS_USED = intPreferencesKey("bonus_chests_used")
        val MISSIONS_DATE = stringPreferencesKey("missions_date")
        val MISSIONS_RAW = stringPreferencesKey("missions_raw")
    }

    val stateFlow: Flow<EconomyState> = context.economyDataStore.data.map { p ->
        val today = todayKey()
        val defaults = setOf(
            CosmeticCatalog.DEFAULT_FELT_ID,
            CosmeticCatalog.DEFAULT_BACK_ID,
            CosmeticCatalog.DEFAULT_STONES_ID,
            CosmeticCatalog.DEFAULT_PHRASES_ID
        )
        val savedDate = p[Keys.MISSIONS_DATE] ?: ""
        val missions = if (savedDate == today) {
            decodeMissions(p[Keys.MISSIONS_RAW].orEmpty()).ifEmpty { pickDailyMissions(today) }
        } else {
            pickDailyMissions(today)
        }
        EconomyState(
            gold = p[Keys.GOLD] ?: 120,
            unlockedIds = (p[Keys.UNLOCKED_IDS] ?: emptySet()) + defaults,
            equippedFeltId = p[Keys.EQUIPPED_FELT] ?: CosmeticCatalog.DEFAULT_FELT_ID,
            equippedBackId = p[Keys.EQUIPPED_BACK] ?: CosmeticCatalog.DEFAULT_BACK_ID,
            equippedStonesId = p[Keys.EQUIPPED_STONES] ?: CosmeticCatalog.DEFAULT_STONES_ID,
            equippedPhrasesId = p[Keys.EQUIPPED_PHRASES] ?: CosmeticCatalog.DEFAULT_PHRASES_ID,
            seasonXp = p[Keys.SEASON_XP] ?: 0,
            seasonPassPremium = p[Keys.PASS_PREMIUM] ?: false,
            adsRemoved = p[Keys.ADS_REMOVED] ?: false,
            claimedFreeLevels = p[Keys.CLAIMED_FREE_LVLS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet(),
            claimedPremiumLevels = p[Keys.CLAIMED_PREM_LVLS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet(),
            streakDay = (p[Keys.STREAK_DAY] ?: 1).coerceIn(1, 7),
            lastStreakClaimDate = p[Keys.LAST_STREAK_DATE].orEmpty(),
            lastFreeSpinDate = p[Keys.LAST_FREE_SPIN_DATE].orEmpty(),
            extraSpinsDate = p[Keys.EXTRA_SPINS_DATE].orEmpty(),
            extraSpinsUsedToday = p[Keys.EXTRA_SPINS_USED] ?: 0,
            bonusChestDate = p[Keys.BONUS_CHEST_DATE].orEmpty(),
            bonusChestsUsedToday = p[Keys.BONUS_CHESTS_USED] ?: 0,
            missionsDate = today,
            dailyMissions = missions
        )
    }

    suspend fun addGoldAndXp(goldDelta: Int, xpDelta: Int) {
        context.economyDataStore.edit { p ->
            p[Keys.GOLD] = ((p[Keys.GOLD] ?: 120) + goldDelta).coerceAtLeast(0)
            p[Keys.SEASON_XP] = ((p[Keys.SEASON_XP] ?: 0) + xpDelta).coerceAtLeast(0)
        }
    }

    suspend fun purchaseCosmetic(item: CosmeticItem): Boolean {
        var success = false
        context.economyDataStore.edit { p ->
            val currentGold = p[Keys.GOLD] ?: 120
            val unlocked = (p[Keys.UNLOCKED_IDS] ?: emptySet()).toMutableSet()
            if (item.id in unlocked) {
                success = true
                return@edit
            }
            if (currentGold >= item.priceGold && item.priceGold > 0) {
                p[Keys.GOLD] = currentGold - item.priceGold
                unlocked.add(item.id)
                p[Keys.UNLOCKED_IDS] = unlocked
                applyEquip(p, item)
                success = true
            }
        }
        return success
    }

    suspend fun equipCosmetic(item: CosmeticItem) {
        context.economyDataStore.edit { p ->
            applyEquip(p, item)
        }
    }

    private fun applyEquip(p: androidx.datastore.preferences.core.MutablePreferences, item: CosmeticItem) {
        when (item.category) {
            CosmeticCategory.FELT -> p[Keys.EQUIPPED_FELT] = item.id
            CosmeticCategory.CARD_BACK -> p[Keys.EQUIPPED_BACK] = item.id
            CosmeticCategory.STONES -> p[Keys.EQUIPPED_STONES] = item.id
            CosmeticCategory.PHRASES -> p[Keys.EQUIPPED_PHRASES] = item.id
        }
    }

    suspend fun recordSpinResult(slice: WheelSlice, isFreeSpin: Boolean) {
        val today = todayKey()
        context.economyDataStore.edit { p ->
            p[Keys.GOLD] = (p[Keys.GOLD] ?: 120) + slice.goldReward
            p[Keys.SEASON_XP] = (p[Keys.SEASON_XP] ?: 0) + slice.xpReward
            if (isFreeSpin) {
                p[Keys.LAST_FREE_SPIN_DATE] = today
            } else {
                val used = if (p[Keys.EXTRA_SPINS_DATE] == today) p[Keys.EXTRA_SPINS_USED] ?: 0 else 0
                p[Keys.EXTRA_SPINS_DATE] = today
                p[Keys.EXTRA_SPINS_USED] = used + 1
            }
        }
    }

    suspend fun claimBonusChest(goldAmount: Int): Boolean {
        val today = todayKey()
        var granted = false
        context.economyDataStore.edit { p ->
            val used = if (p[Keys.BONUS_CHEST_DATE] == today) p[Keys.BONUS_CHESTS_USED] ?: 0 else 0
            if (used < 3) {
                p[Keys.BONUS_CHEST_DATE] = today
                p[Keys.BONUS_CHESTS_USED] = used + 1
                p[Keys.GOLD] = (p[Keys.GOLD] ?: 120) + goldAmount
                granted = true
            }
        }
        return granted
    }

    suspend fun claimDailyStreak(): Int? {
        val today = todayKey()
        var earned: Int? = null
        context.economyDataStore.edit { p ->
            if (p[Keys.LAST_STREAK_DATE] == today) return@edit
            val day = (p[Keys.STREAK_DAY] ?: 1).coerceIn(1, 7)
            val reward = CosmeticCatalog.streakRewards.getOrElse(day - 1) { 25 }
            p[Keys.GOLD] = (p[Keys.GOLD] ?: 120) + reward
            p[Keys.SEASON_XP] = (p[Keys.SEASON_XP] ?: 0) + 25
            p[Keys.LAST_STREAK_DATE] = today
            p[Keys.STREAK_DAY] = if (day >= 7) 1 else day + 1
            earned = reward
        }
        return earned
    }

    suspend fun advanceMission(missionId: String, amount: Int = 1) {
        val today = todayKey()
        context.economyDataStore.edit { p ->
            val list = if (p[Keys.MISSIONS_DATE] == today) {
                decodeMissions(p[Keys.MISSIONS_RAW].orEmpty()).ifEmpty { pickDailyMissions(today) }
            } else {
                pickDailyMissions(today)
            }
            val updated = list.map { m ->
                if (m.id == missionId && !m.claimed) {
                    m.copy(progress = (m.progress + amount).coerceAtMost(m.target))
                } else m
            }
            p[Keys.MISSIONS_DATE] = today
            p[Keys.MISSIONS_RAW] = encodeMissions(updated)
        }
    }

    suspend fun claimMission(missionId: String, doubledByAd: Boolean): Pair<Int, Int>? {
        val today = todayKey()
        var result: Pair<Int, Int>? = null
        context.economyDataStore.edit { p ->
            val list = if (p[Keys.MISSIONS_DATE] == today) {
                decodeMissions(p[Keys.MISSIONS_RAW].orEmpty()).ifEmpty { pickDailyMissions(today) }
            } else {
                pickDailyMissions(today)
            }
            val updated = list.map { m ->
                if (m.id == missionId && m.isComplete && !m.claimed) {
                    val mult = if (doubledByAd) 2 else 1
                    val g = m.goldReward * mult
                    val x = m.xpReward * mult
                    result = g to x
                    p[Keys.GOLD] = (p[Keys.GOLD] ?: 120) + g
                    p[Keys.SEASON_XP] = (p[Keys.SEASON_XP] ?: 0) + x
                    m.copy(claimed = true, doubled = doubledByAd)
                } else m
            }
            p[Keys.MISSIONS_DATE] = today
            p[Keys.MISSIONS_RAW] = encodeMissions(updated)
        }
        return result
    }

    suspend fun claimPassReward(level: Int, premiumTrack: Boolean): Boolean {
        val reward = CosmeticCatalog.passLevels.firstOrNull { it.level == level } ?: return false
        var claimed = false
        context.economyDataStore.edit { p ->
            val currentLvl = (((p[Keys.SEASON_XP] ?: 0) / CosmeticCatalog.XP_PER_LEVEL) + 1)
                .coerceIn(1, CosmeticCatalog.MAX_PASS_LEVEL)
            if (level > currentLvl) return@edit
            if (premiumTrack && p[Keys.PASS_PREMIUM] != true) return@edit

            val key = if (premiumTrack) Keys.CLAIMED_PREM_LVLS else Keys.CLAIMED_FREE_LVLS
            val set = (p[key] ?: emptySet()).toMutableSet()
            if (level.toString() in set) return@edit
            set.add(level.toString())
            p[key] = set

            val gold = if (premiumTrack) reward.premiumGold else reward.freeGold
            val itemId = if (premiumTrack) reward.premiumItemId else reward.freeItemId
            if (gold > 0) p[Keys.GOLD] = (p[Keys.GOLD] ?: 120) + gold
            if (!itemId.isNullOrBlank()) {
                val unlocked = (p[Keys.UNLOCKED_IDS] ?: emptySet()).toMutableSet()
                unlocked.add(itemId)
                p[Keys.UNLOCKED_IDS] = unlocked
            }
            claimed = true
        }
        return claimed
    }

    suspend fun applyStoreProduct(product: StoreProduct) {
        context.economyDataStore.edit { p ->
            when (product.kind) {
                ProductKind.SEASON_PASS_PREMIUM -> p[Keys.PASS_PREMIUM] = true
                ProductKind.REMOVE_ADS -> {
                    p[Keys.ADS_REMOVED] = true
                    if (product.goldAmount > 0) {
                        p[Keys.GOLD] = (p[Keys.GOLD] ?: 120) + product.goldAmount
                    }
                }
                ProductKind.GOLD_PACK -> {
                    p[Keys.GOLD] = (p[Keys.GOLD] ?: 120) + product.goldAmount
                }
            }
        }
    }

    companion object {
        fun todayKey(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return sdf.format(Calendar.getInstance().time)
        }

        private fun pickDailyMissions(today: String): List<DailyMissionProgress> {
            val pool = CosmeticCatalog.dailyMissionPool
            val seed = today.hashCode().let { if (it < 0) -it else it }
            val start = seed % pool.size
            return (0 until 3).map { offset ->
                val t = pool[(start + offset * 2) % pool.size]
                DailyMissionProgress(
                    id = t.id,
                    title = t.title,
                    progress = 0,
                    target = t.target,
                    goldReward = t.goldReward,
                    xpReward = t.xpReward,
                    claimed = false
                )
            }
        }

        private fun encodeMissions(list: List<DailyMissionProgress>): String =
            list.joinToString(";") { m ->
                "${m.id}|${m.progress}|${if (m.claimed) 1 else 0}|${if (m.doubled) 1 else 0}"
            }

        private fun decodeMissions(raw: String): List<DailyMissionProgress> {
            if (raw.isBlank()) return emptyList()
            val byId = CosmeticCatalog.dailyMissionPool.associateBy { it.id }
            return raw.split(";").mapNotNull { entry ->
                val parts = entry.split("|")
                val id = parts.getOrNull(0) ?: return@mapNotNull null
                val tpl = byId[id] ?: return@mapNotNull null
                DailyMissionProgress(
                    id = id,
                    title = tpl.title,
                    progress = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, tpl.target),
                    target = tpl.target,
                    goldReward = tpl.goldReward,
                    xpReward = tpl.xpReward,
                    claimed = parts.getOrNull(2) == "1",
                    doubled = parts.getOrNull(3) == "1"
                )
            }
        }
    }
}
