package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.TrucoEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.random.Random

class TrucoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Debes iniciar sesión con Google para sincronizar datos.")
        }
        return uid
    }

    private fun sanitizeId(raw: String): String {
        val clean = raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .trim('_')
            .take(48)
        return if (clean.isBlank()) "player_${System.currentTimeMillis()}" else clean
    }

    // --- Profile ---
    suspend fun ensureUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("No autenticado"))
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            val cleanName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Jugador Criollo").take(60)
            if (!snap.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", user.uid)
                    put("displayName", cleanName)
                    user.email?.takeIf { it.isNotBlank() }?.let { put("email", it.take(120)) }
                    put("gamesPlayed", 0L)
                    put("gamesWon", 0L)
                    put("pointsTotal", 0L)
                    put("floresCount", 0L)
                    put("trucosWon", 0L)
                    put("envidosWon", 0L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updateMap = buildMap<String, Any> {
                    put("displayName", cleanName)
                    user.email?.takeIf { it.isNotBlank() }?.let { put("email", it.take(120)) }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    // --- Matches ---
    fun observeMatches(userId: String): Flow<List<MatchRecord>> = flow {
        val path = "users/$userId/matches"
        emitAll(
            db.collection("users").document(userId).collection("matches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observePlayers(userId: String): Flow<List<PlayerStat>> = flow {
        val path = "users/$userId/players"
        emitAll(
            db.collection("users").document(userId).collection("players")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlayerStat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<PlayerStat> { it.gamesWon }.thenByDescending { it.pointsScored })
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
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
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matches"
        return try {
            val uid = requireUserId()
            val cleanTeamA = teamAName.trim().ifBlank { "Nosotros" }.take(40)
            val cleanTeamB = teamBName.trim().ifBlank { "Ellos" }.take(40)
            val cleanPlayersA = teamAPlayers.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(2)
                .ifEmpty { listOf(cleanTeamA) }
            val cleanPlayersB = teamBPlayers.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(2)
                .ifEmpty { listOf(cleanTeamB) }
            val validTarget = if (targetScore == 12) 12L else 24L
            val validWinner = if (winnerTeam == "B") "B" else "A"
            val matchRef = db.collection("users").document(uid).collection("matches").document()
            path = matchRef.path

            val matchPayload = mapOf(
                "userId" to uid,
                "mode" to mode,
                "teamAName" to cleanTeamA,
                "teamBName" to cleanTeamB,
                "teamAPlayers" to cleanPlayersA,
                "teamBPlayers" to cleanPlayersB,
                "scoreA" to scoreA.coerceIn(0, 100).toLong(),
                "scoreB" to scoreB.coerceIn(0, 100).toLong(),
                "targetScore" to validTarget,
                "winnerTeam" to validWinner,
                "trucoPointsA" to trucoPointsA.coerceIn(0, 100).toLong(),
                "trucoPointsB" to trucoPointsB.coerceIn(0, 100).toLong(),
                "envidoPointsA" to envidoPointsA.coerceIn(0, 100).toLong(),
                "envidoPointsB" to envidoPointsB.coerceIn(0, 100).toLong(),
                "florPointsA" to florPointsA.coerceIn(0, 100).toLong(),
                "florPointsB" to florPointsB.coerceIn(0, 100).toLong(),
                "handsCount" to handsCount.coerceIn(0, 200).toLong(),
                "durationSeconds" to durationSeconds.coerceIn(0, 86400).toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            matchRef.set(matchPayload).await()

            // Update user profile aggregate
            val userRef = db.collection("users").document(uid)
            val userWon = validWinner == "A"
            userRef.update(
                mapOf(
                    "gamesPlayed" to FieldValue.increment(1L),
                    "gamesWon" to FieldValue.increment(if (userWon) 1L else 0L),
                    "pointsTotal" to FieldValue.increment(scoreA.coerceIn(0, 100).toLong()),
                    "floresCount" to FieldValue.increment((florPointsA / 3).coerceAtLeast(0).toLong()),
                    "trucosWon" to FieldValue.increment((trucoPointsA / 3).coerceAtLeast(0).toLong()),
                    "envidosWon" to FieldValue.increment((envidoPointsA / 2).coerceAtLeast(0).toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Update individual player stats
            suspend fun upsertPlayer(
                name: String,
                won: Boolean,
                points: Int,
                trucosPts: Int,
                envidosPts: Int,
                florPts: Int
            ) {
                val pid = "p_${sanitizeId(name)}"
                val pRef = db.collection("users").document(uid).collection("players").document(pid)
                val snap = pRef.get().await()
                if (!snap.exists()) {
                    pRef.set(
                        mapOf(
                            "userId" to uid,
                            "name" to name.take(40),
                            "gamesPlayed" to 1L,
                            "gamesWon" to if (won) 1L else 0L,
                            "pointsScored" to points.coerceAtLeast(0).toLong(),
                            "trucosWon" to (trucosPts / 3).coerceAtLeast(0).toLong(),
                            "envidosWon" to (envidosPts / 2).coerceAtLeast(0).toLong(),
                            "floresCount" to (florPts / 3).coerceAtLeast(0).toLong(),
                            "pericoCount" to 0L,
                            "streakCurrent" to if (won) 1L else 0L,
                            "streakBest" to if (won) 1L else 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val prevGames = snap.getLong("gamesPlayed") ?: 0L
                    val prevWins = snap.getLong("gamesWon") ?: 0L
                    val prevPts = snap.getLong("pointsScored") ?: 0L
                    val prevTrucos = snap.getLong("trucosWon") ?: 0L
                    val prevEnvidos = snap.getLong("envidosWon") ?: 0L
                    val prevFlores = snap.getLong("floresCount") ?: 0L
                    val prevCurStreak = snap.getLong("streakCurrent") ?: 0L
                    val prevBestStreak = snap.getLong("streakBest") ?: 0L
                    val newCurStreak = if (won) prevCurStreak + 1L else 0L
                    val newBestStreak = maxOf(prevBestStreak, newCurStreak)
                    pRef.update(
                        mapOf(
                            "name" to name.take(40),
                            "gamesPlayed" to prevGames + 1L,
                            "gamesWon" to prevWins + (if (won) 1L else 0L),
                            "pointsScored" to prevPts + points.coerceAtLeast(0).toLong(),
                            "trucosWon" to prevTrucos + (trucosPts / 3).coerceAtLeast(0).toLong(),
                            "envidosWon" to prevEnvidos + (envidosPts / 2).coerceAtLeast(0).toLong(),
                            "floresCount" to prevFlores + (florPts / 3).coerceAtLeast(0).toLong(),
                            "streakCurrent" to newCurStreak,
                            "streakBest" to newBestStreak,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            cleanPlayersA.forEach { upsertPlayer(it, validWinner == "A", scoreA, trucoPointsA, envidoPointsA, florPointsA) }
            cleanPlayersB.forEach { upsertPlayer(it, validWinner == "B", scoreB, trucoPointsB, envidoPointsB, florPointsB) }

            Result.success(matchRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matches/$matchId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("matches").document(matchId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Multiplayer Rooms ---
    fun observeWaitingRooms(userId: String): Flow<List<MultiplayerRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("status", "waiting")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMyRooms(userId: String): Flow<List<MultiplayerRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereArrayContains("playerUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeRoom(roomId: String, userId: String): Flow<MultiplayerRoom?> = flow {
        val path = "rooms/$roomId"
        emitAll(
            db.collection("rooms").document(roomId)
                .snapshots()
                .map { snap -> snap.toObject(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeMyHand(roomId: String, userId: String): Flow<PlayerHand?> = flow {
        val path = "rooms/$roomId/hands/$userId"
        emitAll(
            db.collection("rooms").document(roomId).collection("hands").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(PlayerHand::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeRoomMessages(roomId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val path = "rooms/$roomId/messages"
        emitAll(
            db.collection("rooms").document(roomId).collection("messages")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createRoom(
        maxPlayers: Int,
        targetScore: Int,
        withFlor: Boolean
    ): Result<String> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            val userName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Anfitrión").take(40)
            val code = "TR" + (1000 + Random.nextInt(9000))
            val docId = "room_${code.lowercase(Locale.ROOT)}_${Random.nextInt(100, 999)}"
            val docRef = db.collection("rooms").document(docId)
            path = docRef.path
            val validMax = if (maxPlayers == 4) 4L else 2L
            val validTarget = if (targetScore == 12) 12L else 24L
            val payload = mapOf(
                "hostUid" to uid,
                "roomCode" to code,
                "status" to "waiting",
                "maxPlayers" to validMax,
                "targetScore" to validTarget,
                "withFlor" to withFlor,
                "playerUids" to listOf(uid),
                "playerNames" to listOf(userName),
                "playerTeams" to listOf("A"),
                "scoreA" to 0L,
                "scoreB" to 0L,
                "handNumber" to 0L,
                "trickNumber" to 1L,
                "manoIndex" to 0L,
                "turnUid" to uid,
                "viraCode" to "",
                "tableCards" to emptyList<String>(),
                "trickWinners" to emptyList<String>(),
                "trucoLevel" to 0L,
                "trucoCallerTeam" to "",
                "envidoState" to "",
                "envidoStake" to 0L,
                "envidoCallerTeam" to "",
                "florState" to "",
                "florCallerTeam" to "",
                "pendingCall" to "",
                "pendingFromTeam" to "",
                "pendingFromUid" to "",
                "lastEvent" to "$userName creó la mesa $code",
                "winnerTeam" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(room: MultiplayerRoom): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            if (uid in room.playerUids) return Result.success(Unit)
            if (room.playerUids.size >= room.maxPlayers.toInt()) {
                return Result.failure(IllegalStateException("La mesa ya está llena."))
            }
            val userName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Jugador").take(40)
            val newUids = room.playerUids + uid
            val newNames = room.playerNames + userName
            val nextTeam = if (newUids.size % 2 == 0) "B" else "A"
            val newTeams = room.playerTeams + nextTeam
            val isFull = newUids.size >= room.maxPlayers.toInt()
            val updateMap = mapOf(
                "playerUids" to newUids,
                "playerNames" to newNames,
                "playerTeams" to newTeams,
                "status" to if (isFull) "playing" else "waiting",
                "lastEvent" to "$userName entró a la mesa (${newUids.size}/${room.maxPlayers})",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(room.id).update(updateMap).await()
            sendRoomMessageInternal(room.id, newUids, "$userName se unió a la partida", "system")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun dealNewOnlineHand(room: MultiplayerRoom): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            if (room.playerUids.size < 2) {
                return Result.failure(IllegalStateException("Se necesitan al menos 2 jugadores para repartir."))
            }
            val nextHandNumber = room.handNumber + 1L
            val nextManoIdx = ((room.handNumber).toInt()) % room.playerUids.size
            val (hands, vira) = TrucoEngine.deal(room.playerUids.size)
            val turnUid = room.playerUids[nextManoIdx]

            val batch = db.batch()
            room.playerUids.forEachIndexed { idx, pUid ->
                val handRef = db.collection("rooms").document(room.id).collection("hands").document(pUid)
                batch.set(
                    handRef,
                    mapOf(
                        "hostUid" to room.hostUid,
                        "ownerUid" to pUid,
                        "memberUids" to room.playerUids,
                        "cards" to hands[idx].map { it.code },
                        "handNumber" to nextHandNumber,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val roomRef = db.collection("rooms").document(room.id)
            batch.update(
                roomRef,
                mapOf(
                    "status" to "playing",
                    "handNumber" to nextHandNumber,
                    "trickNumber" to 1L,
                    "manoIndex" to nextManoIdx.toLong(),
                    "turnUid" to turnUid,
                    "viraCode" to vira.code,
                    "tableCards" to emptyList<String>(),
                    "trickWinners" to emptyList<String>(),
                    "trucoLevel" to 0L,
                    "trucoCallerTeam" to "",
                    "envidoState" to "",
                    "envidoStake" to 0L,
                    "envidoCallerTeam" to "",
                    "florState" to "",
                    "florCallerTeam" to "",
                    "pendingCall" to "",
                    "pendingFromTeam" to "",
                    "pendingFromUid" to "",
                    "lastEvent" to "Mano #$nextHandNumber repartida. Vira: ${vira.displayName}",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            sendRoomMessageInternal(
                room.id,
                room.playerUids,
                "Mano #$nextHandNumber — Vira: ${vira.displayName} (Perico: ${TrucoEngine.pericoCard(vira).rankLabel}, Perica: ${TrucoEngine.pericaCard(vira).rankLabel})",
                "system"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun playOnlineCard(
        room: MultiplayerRoom,
        myHand: PlayerHand,
        cardCode: String
    ): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            if (room.turnUid != uid) {
                return Result.failure(IllegalStateException("Aún no es tu turno."))
            }
            if (room.pendingCall.isNotBlank()) {
                return Result.failure(IllegalStateException("Primero responde el canto pendiente."))
            }
            val vira = com.example.domain.SpanishCard.fromCode(room.viraCode)
                ?: return Result.failure(IllegalStateException("La mano aún no tiene Vira."))
            val cardObj = com.example.domain.SpanishCard.fromCode(cardCode)
                ?: return Result.failure(IllegalStateException("Carta inválida."))

            val remainingCards = myHand.cards.toMutableList().apply { remove(cardCode) }
            val newTableCards = (room.tableCards + "$uid:$cardCode").take(12)
            val myIdx = room.playerUids.indexOf(uid).coerceAtLeast(0)
            val myName = room.playerNames.getOrElse(myIdx) { "Jugador" }
            val teamMap = room.playerUids.indices.associate { idx ->
                room.playerUids[idx] to room.playerTeams.getOrElse(idx) { "A" }
            }

            val batch = db.batch()
            batch.update(
                db.collection("rooms").document(room.id).collection("hands").document(uid),
                mapOf(
                    "cards" to remainingCards,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            var nextTrick = room.trickNumber.toInt()
            val nextTable = newTableCards
            val nextWinners = room.trickWinners.toMutableList()
            var nextTurnUid = room.playerUids[(myIdx + 1) % room.playerUids.size]
            var nextScoreA = room.scoreA.toInt()
            var nextScoreB = room.scoreB.toInt()
            var nextStatus = room.status
            var nextWinnerTeam = room.winnerTeam
            var eventText = "$myName jugó ${cardObj.displayName}"

            val trickStartIdx = (room.trickNumber.toInt() - 1).coerceAtLeast(0) * room.playerUids.size
            val currentTrickCards = newTableCards.drop(trickStartIdx)

            if (currentTrickCards.size >= room.playerUids.size) {
                val parsed = currentTrickCards.mapNotNull { entry ->
                    val parts = entry.split(":")
                    if (parts.size == 2) {
                        val c = com.example.domain.SpanishCard.fromCode(parts[1])
                        if (c != null) parts[0] to c else null
                    } else null
                }
                val trickWinner = TrucoEngine.resolveTrickWinner(parsed, teamMap, vira)
                nextWinners.add(trickWinner)
                val manoTeam = room.playerTeams.getOrElse(room.manoIndex.toInt()) { "A" }
                val handWinner = TrucoEngine.resolveHandWinner(nextWinners, manoTeam)

                if (handWinner != null) {
                    val stake = TrucoEngine.trucoPoints(room.trucoLevel.toInt(), room.targetScore.toInt())
                    if (handWinner == "A") nextScoreA += stake else nextScoreB += stake
                    val labelTeam = if (handWinner == "A") "Equipo A" else "Equipo B"
                    eventText = "$myName cerró la mano. ¡+$stake piedras para $labelTeam!"
                    if (nextScoreA >= room.targetScore.toInt() || nextScoreB >= room.targetScore.toInt()) {
                        nextStatus = "finished"
                        nextWinnerTeam = if (nextScoreA >= room.targetScore.toInt()) "A" else "B"
                        eventText = "¡Partida terminada! Ganó ${if (nextWinnerTeam == "A") "Equipo A" else "Equipo B"}"
                    } else {
                        nextTurnUid = room.hostUid
                    }
                } else {
                    nextTrick = (nextTrick + 1).coerceAtMost(3)
                    val winnerEntry = parsed.maxByOrNull { TrucoEngine.trucoPower(it.second, vira) }?.first
                    nextTurnUid = if (trickWinner == "P" || winnerEntry == null) {
                        room.playerUids[room.manoIndex.toInt() % room.playerUids.size]
                    } else winnerEntry
                    val wText = if (trickWinner == "P") "Baza parda (empate)" else "Baza para Equipo $trickWinner"
                    eventText = "$myName jugó ${cardObj.displayName}. $wText."
                }
            }

            batch.update(
                db.collection("rooms").document(room.id),
                mapOf(
                    "tableCards" to nextTable,
                    "trickWinners" to nextWinners,
                    "trickNumber" to nextTrick.toLong(),
                    "turnUid" to nextTurnUid,
                    "scoreA" to nextScoreA.toLong(),
                    "scoreB" to nextScoreB.toLong(),
                    "status" to nextStatus,
                    "winnerTeam" to nextWinnerTeam,
                    "lastEvent" to eventText.take(180),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomChant(room: MultiplayerRoom, callKey: String, displayLabel: String): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val myIdx = room.playerUids.indexOf(uid).coerceAtLeast(0)
            val myTeam = room.playerTeams.getOrElse(myIdx) { "A" }
            val myName = room.playerNames.getOrElse(myIdx) { "Jugador" }
            val rivalUid = room.playerUids.firstOrNull { id ->
                val idx = room.playerUids.indexOf(id)
                room.playerTeams.getOrElse(idx) { "A" } != myTeam
            } ?: room.turnUid

            db.collection("rooms").document(room.id).update(
                mapOf(
                    "pendingCall" to callKey,
                    "pendingFromTeam" to myTeam,
                    "pendingFromUid" to uid,
                    "turnUid" to rivalUid,
                    "lastEvent" to "$myName cantó $displayLabel",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendRoomMessageInternal(room.id, room.playerUids, "¡$displayLabel!", "chant")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondRoomChant(room: MultiplayerRoom, accepted: Boolean): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val myIdx = room.playerUids.indexOf(uid).coerceAtLeast(0)
            val myName = room.playerNames.getOrElse(myIdx) { "Jugador" }
            val call = room.pendingCall
            val callerTeam = room.pendingFromTeam.ifBlank { "A" }
            var scoreA = room.scoreA.toInt()
            var scoreB = room.scoreB.toInt()
            var trucoLevel = room.trucoLevel.toInt()
            var trucoCallerTeam = room.trucoCallerTeam
            var envidoState = room.envidoState
            var envidoStake = room.envidoStake.toInt()
            var florState = room.florState
            var status = room.status
            var winnerTeam = room.winnerTeam
            val target = room.targetScore.toInt()

            val msg: String
            when (call) {
                "truco", "retruco", "vale9", "partido" -> {
                    val newLvl = when (call) {
                        "truco" -> 1
                        "retruco" -> 2
                        "vale9" -> 3
                        else -> 4
                    }
                    if (accepted) {
                        trucoLevel = newLvl
                        trucoCallerTeam = callerTeam
                        msg = "$myName dijo: ¡Quiero! (${TrucoEngine.trucoCallLabel(newLvl)})"
                    } else {
                        val pts = TrucoEngine.trucoDeclinePoints(newLvl)
                        if (callerTeam == "A") scoreA += pts else scoreB += pts
                        msg = "$myName no quiso. +$pts piedras para Equipo $callerTeam"
                    }
                }
                "envido", "envido_doble", "falta_envido" -> {
                    val pts = TrucoEngine.envidoAcceptPoints(call, scoreA, scoreB, target)
                    val declinePts = TrucoEngine.envidoDeclinePoints(call)
                    if (accepted) {
                        if (callerTeam == "A") scoreA += pts else scoreB += pts
                        envidoState = "resuelto"
                        envidoStake = pts
                        msg = "$myName quiso el envido. +$pts piedras asignadas a Equipo $callerTeam."
                    } else {
                        if (callerTeam == "A") scoreA += declinePts else scoreB += declinePts
                        envidoState = "resuelto"
                        msg = "$myName no quiso el envido. +$declinePts piedra${if (declinePts > 1) "s" else ""} para Equipo $callerTeam."
                    }
                }
                "flor", "flor_reservada", "contraflor", "contraflor_resto" -> {
                    val pts = when (call) {
                        "flor_reservada" -> 5
                        "contraflor" -> 6
                        "contraflor_resto" -> TrucoEngine.faltaEnvidoPoints(scoreA, scoreB, target)
                        else -> 3
                    }
                    if (callerTeam == "A") scoreA += pts else scoreB += pts
                    florState = "resuelta"
                    msg = if (accepted) "$myName aceptó la Flor (+$pts piedras)." else "$myName se achicó (+3 piedras)."
                }
                else -> msg = "$myName respondió."
            }

            if (scoreA >= target || scoreB >= target) {
                status = "finished"
                winnerTeam = if (scoreA >= target) "A" else "B"
            }

            db.collection("rooms").document(room.id).update(
                mapOf(
                    "scoreA" to scoreA.toLong(),
                    "scoreB" to scoreB.toLong(),
                    "trucoLevel" to trucoLevel.toLong(),
                    "trucoCallerTeam" to trucoCallerTeam,
                    "envidoState" to envidoState,
                    "envidoStake" to envidoStake.toLong(),
                    "florState" to florState,
                    "pendingCall" to "",
                    "pendingFromTeam" to "",
                    "pendingFromUid" to "",
                    "turnUid" to room.pendingFromUid.ifBlank { uid },
                    "status" to status,
                    "winnerTeam" to winnerTeam,
                    "lastEvent" to msg.take(180),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendRoomMessageInternal(room.id, room.playerUids, msg, "chant")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun foldHand(room: MultiplayerRoom): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val myIdx = room.playerUids.indexOf(uid).coerceAtLeast(0)
            val myName = room.playerNames.getOrElse(myIdx) { "Jugador" }
            val myTeam = room.playerTeams.getOrElse(myIdx) { "A" }
            val otherTeam = if (myTeam == "A") "B" else "A"
            val pts = TrucoEngine.trucoPoints(room.trucoLevel.toInt(), room.targetScore.toInt()).coerceAtLeast(1)
            val scoreA = room.scoreA.toInt() + if (otherTeam == "A") pts else 0
            val scoreB = room.scoreB.toInt() + if (otherTeam == "B") pts else 0
            val target = room.targetScore.toInt()
            val finished = scoreA >= target || scoreB >= target

            db.collection("rooms").document(room.id).update(
                mapOf(
                    "scoreA" to scoreA.toLong(),
                    "scoreB" to scoreB.toLong(),
                    "pendingCall" to "",
                    "pendingFromTeam" to "",
                    "pendingFromUid" to "",
                    "status" to if (finished) "finished" else "playing",
                    "winnerTeam" to if (finished) otherTeam else "",
                    "turnUid" to room.hostUid,
                    "lastEvent" to "$myName se fue al mazo. +$pts piedras para Equipo $otherTeam",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendRoomMessageInternal(room.id, room.playerUids, "$myName se fue al mazo (+$pts para Equipo $otherTeam)", "chant")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(room: MultiplayerRoom, text: String, kind: String = "text"): Result<Unit> {
        val clean = text.trim().take(300)
        if (clean.isBlank()) return Result.success(Unit)
        val path = "rooms/${room.id}/messages"
        return try {
            sendRoomMessageInternal(room.id, room.playerUids, clean, kind)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun sendRoomMessageInternal(
        roomId: String,
        memberUids: List<String>,
        text: String,
        kind: String
    ) {
        val uid = requireUserId()
        val name = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Jugador").take(50)
        db.collection("rooms").document(roomId).collection("messages").document().set(
            mapOf(
                "senderUid" to uid,
                "senderName" to name,
                "text" to text.take(300),
                "memberUids" to memberUids.take(4),
                "kind" to kind,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val ex = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, op, path)
        }
    }
}
