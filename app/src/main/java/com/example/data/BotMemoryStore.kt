package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.botMemoryDataStore by preferencesDataStore(name = "truco_bot_memory")

/**
 * Memoria estadística local sobre el estilo del usuario entre partidas.
 * Permite que los bots aprendan cuánto faroleas, cuánto aceptas y cuándo te arrugas.
 */
data class BotProfileMemory(
    val handsPlayed: Int = 0,
    val userTrucoCalls: Int = 0,
    val userTrucoBluffs: Int = 0,
    val userEnvidoCalls: Int = 0,
    val userEnvidoBluffs: Int = 0,
    val botTrucoCalls: Int = 0,
    val userTrucoAccepts: Int = 0,
    val userTrucoDeclines: Int = 0,
    val botEnvidoCalls: Int = 0,
    val userEnvidoAccepts: Int = 0,
    val userEnvidoDeclines: Int = 0,
    val userFolds: Int = 0,
    val userSignalsSent: Int = 0
) {
    /** Probabilidad estimada (suavizada) de que el usuario esté faroleando un canto. */
    val trucoBluffRate: Float
        get() = ((userTrucoBluffs + 1.2f) / (userTrucoCalls + 4f)).coerceIn(0.10f, 0.80f)

    /** Probabilidad estimada de que el usuario farolee el Envido. */
    val envidoBluffRate: Float
        get() = ((userEnvidoBluffs + 1.0f) / (userEnvidoCalls + 4f)).coerceIn(0.10f, 0.78f)

    /** Qué tan cauteloso es el usuario (dice No quiero o se va al mazo). */
    val cautionRate: Float
        get() {
            val totalChallenges = botTrucoCalls + botEnvidoCalls + userFolds
            val backsDown = userTrucoDeclines + userEnvidoDeclines + userFolds
            return ((backsDown + 1.6f) / (totalChallenges + 5f)).coerceIn(0.12f, 0.82f)
        }

    /** Qué tan agresivo es el usuario al cantar Truco o Envido. */
    val aggressionRate: Float
        get() {
            val calls = userTrucoCalls + userEnvidoCalls
            return ((calls + 1.5f) / (handsPlayed + 5f)).coerceIn(0.10f, 0.90f)
        }

    val styleLabel: String
        get() = when {
            handsPlayed < 4 -> "Aún estudiándote"
            trucoBluffRate >= 0.45f -> "Zorro farolero"
            cautionRate >= 0.55f -> "Prudente al aguantar"
            aggressionRate >= 0.55f && trucoBluffRate < 0.30f -> "Bravo y directo"
            else -> "Pícaro equilibrado"
        }
}

class BotMemoryStore(private val context: Context) {

    private object Keys {
        val HANDS_PLAYED = intPreferencesKey("hands_played")
        val USER_TRUCO_CALLS = intPreferencesKey("user_truco_calls")
        val USER_TRUCO_BLUFFS = intPreferencesKey("user_truco_bluffs")
        val USER_ENVIDO_CALLS = intPreferencesKey("user_envido_calls")
        val USER_ENVIDO_BLUFFS = intPreferencesKey("user_envido_bluffs")
        val BOT_TRUCO_CALLS = intPreferencesKey("bot_truco_calls")
        val USER_TRUCO_ACCEPTS = intPreferencesKey("user_truco_accepts")
        val USER_TRUCO_DECLINES = intPreferencesKey("user_truco_declines")
        val BOT_ENVIDO_CALLS = intPreferencesKey("bot_envido_calls")
        val USER_ENVIDO_ACCEPTS = intPreferencesKey("user_envido_accepts")
        val USER_ENVIDO_DECLINES = intPreferencesKey("user_envido_declines")
        val USER_FOLDS = intPreferencesKey("user_folds")
        val USER_SIGNALS_SENT = intPreferencesKey("user_signals_sent")
    }

    val memoryFlow: Flow<BotProfileMemory> = context.botMemoryDataStore.data.map { p ->
        BotProfileMemory(
            handsPlayed = p[Keys.HANDS_PLAYED] ?: 0,
            userTrucoCalls = p[Keys.USER_TRUCO_CALLS] ?: 0,
            userTrucoBluffs = p[Keys.USER_TRUCO_BLUFFS] ?: 0,
            userEnvidoCalls = p[Keys.USER_ENVIDO_CALLS] ?: 0,
            userEnvidoBluffs = p[Keys.USER_ENVIDO_BLUFFS] ?: 0,
            botTrucoCalls = p[Keys.BOT_TRUCO_CALLS] ?: 0,
            userTrucoAccepts = p[Keys.USER_TRUCO_ACCEPTS] ?: 0,
            userTrucoDeclines = p[Keys.USER_TRUCO_DECLINES] ?: 0,
            botEnvidoCalls = p[Keys.BOT_ENVIDO_CALLS] ?: 0,
            userEnvidoAccepts = p[Keys.USER_ENVIDO_ACCEPTS] ?: 0,
            userEnvidoDeclines = p[Keys.USER_ENVIDO_DECLINES] ?: 0,
            userFolds = p[Keys.USER_FOLDS] ?: 0,
            userSignalsSent = p[Keys.USER_SIGNALS_SENT] ?: 0
        )
    }

    suspend fun recordHandCompleted() {
        context.botMemoryDataStore.edit { p ->
            p[Keys.HANDS_PLAYED] = (p[Keys.HANDS_PLAYED] ?: 0) + 1
        }
    }

    suspend fun recordUserTrucoCall(wasBluff: Boolean) {
        context.botMemoryDataStore.edit { p ->
            p[Keys.USER_TRUCO_CALLS] = (p[Keys.USER_TRUCO_CALLS] ?: 0) + 1
            if (wasBluff) p[Keys.USER_TRUCO_BLUFFS] = (p[Keys.USER_TRUCO_BLUFFS] ?: 0) + 1
        }
    }

    suspend fun recordUserEnvidoCall(wasBluff: Boolean) {
        context.botMemoryDataStore.edit { p ->
            p[Keys.USER_ENVIDO_CALLS] = (p[Keys.USER_ENVIDO_CALLS] ?: 0) + 1
            if (wasBluff) p[Keys.USER_ENVIDO_BLUFFS] = (p[Keys.USER_ENVIDO_BLUFFS] ?: 0) + 1
        }
    }

    suspend fun recordUserResponseToBotTruco(accepted: Boolean) {
        context.botMemoryDataStore.edit { p ->
            p[Keys.BOT_TRUCO_CALLS] = (p[Keys.BOT_TRUCO_CALLS] ?: 0) + 1
            if (accepted) p[Keys.USER_TRUCO_ACCEPTS] = (p[Keys.USER_TRUCO_ACCEPTS] ?: 0) + 1
            else p[Keys.USER_TRUCO_DECLINES] = (p[Keys.USER_TRUCO_DECLINES] ?: 0) + 1
        }
    }

    suspend fun recordUserResponseToBotEnvido(accepted: Boolean) {
        context.botMemoryDataStore.edit { p ->
            p[Keys.BOT_ENVIDO_CALLS] = (p[Keys.BOT_ENVIDO_CALLS] ?: 0) + 1
            if (accepted) p[Keys.USER_ENVIDO_ACCEPTS] = (p[Keys.USER_ENVIDO_ACCEPTS] ?: 0) + 1
            else p[Keys.USER_ENVIDO_DECLINES] = (p[Keys.USER_ENVIDO_DECLINES] ?: 0) + 1
        }
    }

    suspend fun recordUserFold() {
        context.botMemoryDataStore.edit { p ->
            p[Keys.USER_FOLDS] = (p[Keys.USER_FOLDS] ?: 0) + 1
        }
    }

    suspend fun recordUserSignal() {
        context.botMemoryDataStore.edit { p ->
            p[Keys.USER_SIGNALS_SENT] = (p[Keys.USER_SIGNALS_SENT] ?: 0) + 1
        }
    }

    suspend fun reset() {
        context.botMemoryDataStore.edit { it.clear() }
    }
}
