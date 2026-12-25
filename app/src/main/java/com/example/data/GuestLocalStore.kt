package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Almacenamiento local en JSON para usuarios en Modo Invitado.
 * Permite anotar partidas, ver historial, estadísticas y gráficos sin cuenta ni llamadas a Firestore.
 */
class GuestLocalStore(private val context: Context) {
    private val matchesFile: File get() = File(context.filesDir, "guest_matches.json")
    private val playersFile: File get() = File(context.filesDir, "guest_players.json")

    private val _matches = MutableStateFlow<List<MatchRecord>>(emptyList())
    val matches: Flow<List<MatchRecord>> = _matches.asStateFlow()

    private val _players = MutableStateFlow<List<PlayerStat>>(emptyList())
    val players: Flow<List<PlayerStat>> = _players.asStateFlow()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: Flow<UserProfile?> = _profile.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) {
        val loadedMatches = readMatches()
        val loadedPlayers = readPlayers()
        _matches.value = loadedMatches
        _players.value = loadedPlayers
        _profile.value = computeProfile(loadedMatches)
    }

    suspend fun saveMatchAndStats(
        mode: String,
        teamAName: String,
        teamBName: String,
        teamAPlayers: List<String>,
        teamBPlayers: List<String>,
        scoreA: Int,
        scoreB: Int,
        targetScore: Int,
        winnerTeam: String,
        trucoPointsA: Int,
        trucoPointsB: Int,
        envidoPointsA: Int,
        envidoPointsB: Int,
        florPointsA: Int,
        florPointsB: Int,
        handsCount: Int,
        durationSeconds: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val nowTs = Timestamp(Date())
            val id = "guest_${UUID.randomUUID().toString().take(12)}"
            val cleanA = teamAPlayers.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(2)
                .ifEmpty { listOf(teamAName.ifBlank { "Nosotros" }) }
            val cleanB = teamBPlayers.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(2)
                .ifEmpty { listOf(teamBName.ifBlank { "Ellos" }) }

            val record = MatchRecord(
                id = id,
                userId = "guest",
                mode = mode,
                teamAName = teamAName.trim().ifBlank { "Nosotros" }.take(40),
                teamBName = teamBName.trim().ifBlank { "Ellos" }.take(40),
                teamAPlayers = cleanA,
                teamBPlayers = cleanB,
                scoreA = scoreA.coerceIn(0, 100).toLong(),
                scoreB = scoreB.coerceIn(0, 100).toLong(),
                targetScore = if (targetScore == 12) 12L else 24L,
                winnerTeam = if (winnerTeam == "B") "B" else "A",
                trucoPointsA = trucoPointsA.coerceIn(0, 100).toLong(),
                trucoPointsB = trucoPointsB.coerceIn(0, 100).toLong(),
                envidoPointsA = envidoPointsA.coerceIn(0, 100).toLong(),
                envidoPointsB = envidoPointsB.coerceIn(0, 100).toLong(),
                florPointsA = florPointsA.coerceIn(0, 100).toLong(),
                florPointsB = florPointsB.coerceIn(0, 100).toLong(),
                handsCount = handsCount.coerceIn(0, 200).toLong(),
                durationSeconds = durationSeconds.coerceIn(0, 86400).toLong(),
                createdAt = nowTs,
                updatedAt = nowTs
            )

            val updatedMatches = listOf(record) + _matches.value
            writeMatches(updatedMatches)
            _matches.value = updatedMatches

            val playerMap = _players.value.associateBy { it.id }.toMutableMap()
            fun upsert(name: String, won: Boolean, pts: Int, trucoPts: Int, envidoPts: Int, florPts: Int) {
                val pid = "p_" + name.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_\\-]"), "_").trim('_').take(40)
                    .ifBlank { "player" }
                val existing = playerMap[pid]
                val nextCurStreak = if (won) (existing?.streakCurrent ?: 0L) + 1L else 0L
                val nextBestStreak = maxOf(existing?.streakBest ?: 0L, nextCurStreak)
                playerMap[pid] = PlayerStat(
                    id = pid,
                    userId = "guest",
                    name = name.take(40),
                    gamesPlayed = (existing?.gamesPlayed ?: 0L) + 1L,
                    gamesWon = (existing?.gamesWon ?: 0L) + (if (won) 1L else 0L),
                    pointsScored = (existing?.pointsScored ?: 0L) + pts.coerceAtLeast(0).toLong(),
                    trucosWon = (existing?.trucosWon ?: 0L) + (trucoPts / 3).coerceAtLeast(0).toLong(),
                    envidosWon = (existing?.envidosWon ?: 0L) + (envidoPts / 2).coerceAtLeast(0).toLong(),
                    floresCount = (existing?.floresCount ?: 0L) + (florPts / 3).coerceAtLeast(0).toLong(),
                    pericoCount = existing?.pericoCount ?: 0L,
                    streakCurrent = nextCurStreak,
                    streakBest = nextBestStreak,
                    createdAt = existing?.createdAt ?: nowTs,
                    updatedAt = nowTs
                )
            }

            cleanA.forEach { upsert(it, record.winnerTeam == "A", scoreA, trucoPointsA, envidoPointsA, florPointsA) }
            cleanB.forEach { upsert(it, record.winnerTeam == "B", scoreB, trucoPointsB, envidoPointsB, florPointsB) }

            val sortedPlayers = playerMap.values.sortedWith(
                compareByDescending<PlayerStat> { it.gamesWon }.thenByDescending { it.pointsScored }
            )
            writePlayers(sortedPlayers)
            _players.value = sortedPlayers
            _profile.value = computeProfile(updatedMatches)
            id
        }
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val updated = _matches.value.filterNot { it.id == matchId }
            writeMatches(updated)
            _matches.value = updated
            _profile.value = computeProfile(updated)
        }
    }

    private fun computeProfile(matches: List<MatchRecord>): UserProfile {
        val wins = matches.count { it.winnerTeam == "A" }.toLong()
        return UserProfile(
            id = "guest",
            userId = "guest",
            displayName = "Invitado Criollo",
            email = "",
            gamesPlayed = matches.size.toLong(),
            gamesWon = wins,
            pointsTotal = matches.sumOf { it.scoreA },
            floresCount = matches.sumOf { it.florPointsA / 3L },
            trucosWon = matches.sumOf { it.trucoPointsA / 3L },
            envidosWon = matches.sumOf { it.envidoPointsA / 2L }
        )
    }

    private fun readMatches(): List<MatchRecord> {
        if (!matchesFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(matchesFile.readText())
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val ts = Timestamp(Date(o.optLong("createdAtMs", System.currentTimeMillis())))
                MatchRecord(
                    id = o.optString("id"),
                    userId = "guest",
                    mode = o.optString("mode", "4P_SCOREKEEPER"),
                    teamAName = o.optString("teamAName", "Nosotros"),
                    teamBName = o.optString("teamBName", "Ellos"),
                    teamAPlayers = o.optJSONArray("teamAPlayers")?.toStringList() ?: emptyList(),
                    teamBPlayers = o.optJSONArray("teamBPlayers")?.toStringList() ?: emptyList(),
                    scoreA = o.optLong("scoreA"),
                    scoreB = o.optLong("scoreB"),
                    targetScore = o.optLong("targetScore", 24L),
                    winnerTeam = o.optString("winnerTeam", "A"),
                    trucoPointsA = o.optLong("trucoPointsA"),
                    trucoPointsB = o.optLong("trucoPointsB"),
                    envidoPointsA = o.optLong("envidoPointsA"),
                    envidoPointsB = o.optLong("envidoPointsB"),
                    florPointsA = o.optLong("florPointsA"),
                    florPointsB = o.optLong("florPointsB"),
                    handsCount = o.optLong("handsCount"),
                    durationSeconds = o.optLong("durationSeconds"),
                    createdAt = ts,
                    updatedAt = ts
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeMatches(list: List<MatchRecord>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("mode", m.mode)
                    put("teamAName", m.teamAName)
                    put("teamBName", m.teamBName)
                    put("teamAPlayers", JSONArray(m.teamAPlayers))
                    put("teamBPlayers", JSONArray(m.teamBPlayers))
                    put("scoreA", m.scoreA)
                    put("scoreB", m.scoreB)
                    put("targetScore", m.targetScore)
                    put("winnerTeam", m.winnerTeam)
                    put("trucoPointsA", m.trucoPointsA)
                    put("trucoPointsB", m.trucoPointsB)
                    put("envidoPointsA", m.envidoPointsA)
                    put("envidoPointsB", m.envidoPointsB)
                    put("florPointsA", m.florPointsA)
                    put("florPointsB", m.florPointsB)
                    put("handsCount", m.handsCount)
                    put("durationSeconds", m.durationSeconds)
                    put("createdAtMs", m.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                }
            )
        }
        matchesFile.writeText(arr.toString())
    }

    private fun readPlayers(): List<PlayerStat> {
        if (!playersFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(playersFile.readText())
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                PlayerStat(
                    id = o.optString("id"),
                    userId = "guest",
                    name = o.optString("name"),
                    gamesPlayed = o.optLong("gamesPlayed"),
                    gamesWon = o.optLong("gamesWon"),
                    pointsScored = o.optLong("pointsScored"),
                    trucosWon = o.optLong("trucosWon"),
                    envidosWon = o.optLong("envidosWon"),
                    floresCount = o.optLong("floresCount"),
                    pericoCount = o.optLong("pericoCount"),
                    streakCurrent = o.optLong("streakCurrent"),
                    streakBest = o.optLong("streakBest")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writePlayers(list: List<PlayerStat>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("gamesPlayed", p.gamesPlayed)
                    put("gamesWon", p.gamesWon)
                    put("pointsScored", p.pointsScored)
                    put("trucosWon", p.trucosWon)
                    put("envidosWon", p.envidosWon)
                    put("floresCount", p.floresCount)
                    put("pericoCount", p.pericoCount)
                    put("streakCurrent", p.streakCurrent)
                    put("streakBest", p.streakBest)
                }
            )
        }
        playersFile.writeText(arr.toString())
    }

    private fun JSONArray.toStringList(): List<String> =
        List(length()) { optString(it) }
}
