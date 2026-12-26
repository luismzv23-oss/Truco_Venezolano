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

    fun observeTeamSignals(roomId: String, userId: String): Flow<List<TeamSignal>> = flow {
        val path = "rooms/$roomId/signals"
        emitAll(
            db.collection("rooms").document(roomId).collection("signals")
                .whereArrayContains("partnerUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamSignal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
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
                "pendingReturnTurnUid" to "",
                "handFinished" to false,
                "turnStartedAt" to FieldValue.serverTimestamp(),
                "turnDurationSec" to 30L,
                "viraCode" to "",
                "tableCards" to emptyList<String>(),
                "trickWinners" to emptyList<String>(),
                "trucoLevel" to 0L,
                "trucoCallerTeam" to "",
                "envidoState" to "",
                "envidoStake" to 0L,
                "envidoCallerTeam" to "",
                "envidoReveals" to emptyList<String>(),
                "florState" to "",
                "florCallerTeam" to "",
                "florReveals" to emptyList<String>(),
                "showdownSummary" to "",
                "pendingCall" to "",
                "pendingFromTeam" to "",
                "pendingFromUid" to "",
                "quickReactionUid" to "",
                "quickReactionText" to "",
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

    suspend fun findWaitingRoomByCode(rawCode: String): Result<MultiplayerRoom?> {
        val code = rawCode.trim().uppercase(Locale.ROOT).replace(" ", "")
        if (code.length < 4) return Result.success(null)
        val path = "rooms"
        return try {
            requireUserId()
            // Query status == waiting to satisfy firestore.rules list constraint
            val snap = db.collection("rooms")
                .whereEqualTo("status", "waiting")
                .whereEqualTo("roomCode", code)
                .limit(5)
                .get()
                .await()
            val room = snap.toObjects(
                MultiplayerRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).firstOrNull()
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(room: MultiplayerRoom): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val userName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Jugador").take(40)
            val roomRef = db.collection("rooms").document(room.id)
            val joinedUids = db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) throw IllegalStateException("La sala ya no existe.")
                val status = snap.getString("status") ?: "waiting"
                val maxP = (snap.getLong("maxPlayers") ?: 2L).toInt().coerceAtLeast(2)
                val currentUids = (snap.get("playerUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val currentNames = (snap.get("playerNames") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val currentTeams = (snap.get("playerTeams") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()

                if (uid in currentUids) return@runTransaction null
                if (status != "waiting") throw IllegalStateException("Esta partida ya comenzó.")
                if (currentUids.size >= maxP) throw IllegalStateException("La mesa ya está llena.")

                val newUids = currentUids + uid
                val newNames = currentNames + userName
                val nextTeam = if (newUids.size % 2 == 0) "B" else "A"
                val newTeams = currentTeams + nextTeam
                val isFull = newUids.size >= maxP
                tx.update(
                    roomRef,
                    mapOf(
                        "playerUids" to newUids,
                        "playerNames" to newNames,
                        "playerTeams" to newTeams,
                        "status" to if (isFull) "playing" else "waiting",
                        "turnStartedAt" to FieldValue.serverTimestamp(),
                        "lastEvent" to "$userName entró a la mesa (${newUids.size}/$maxP)",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                newUids
            }.await()

            if (joinedUids != null) {
                sendRoomMessageInternal(room.id, joinedUids, "$userName se unió a la partida", "system")
            }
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
            requireUserId()
            if (room.playerUids.size < room.maxPlayers.toInt()) {
                return Result.failure(
                    IllegalStateException("Esperando a los ${room.maxPlayers} jugadores reales (${room.playerUids.size}/${room.maxPlayers}).")
                )
            }
            val n = room.playerUids.size.coerceAtLeast(1)
            val nextHandNumber = room.handNumber + 1L
            val nextManoIdx = (room.handNumber.toInt() % n).coerceIn(0, n - 1)
            val (hands, vira) = TrucoEngine.deal(n)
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
                    "pendingReturnTurnUid" to "",
                    "handFinished" to false,
                    "turnStartedAt" to FieldValue.serverTimestamp(),
                    "turnDurationSec" to 30L,
                    "viraCode" to vira.code,
                    "tableCards" to emptyList<String>(),
                    "trickWinners" to emptyList<String>(),
                    "trucoLevel" to 0L,
                    "trucoCallerTeam" to "",
                    "envidoState" to "",
                    "envidoStake" to 0L,
                    "envidoCallerTeam" to "",
                    "envidoReveals" to emptyList<String>(),
                    "florState" to "",
                    "florCallerTeam" to "",
                    "florReveals" to emptyList<String>(),
                    "showdownSummary" to "",
                    "pendingCall" to "",
                    "pendingFromTeam" to "",
                    "pendingFromUid" to "",
                    "lastEvent" to "Mano #$nextHandNumber · Vira: ${vira.displayName}",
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
            if (room.handFinished) {
                return Result.failure(IllegalStateException("La mano terminó. Reparte la siguiente."))
            }
            if (room.turnUid != uid) {
                return Result.failure(IllegalStateException("Aún no es tu turno."))
            }
            if (room.pendingCall.isNotBlank()) {
                return Result.failure(IllegalStateException("Primero responde el canto pendiente."))
            }
            executeCardPlay(room = room, actorUid = uid, actorCards = myHand.cards, cardCode = cardCode, isTimeout = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun playCardForTimeout(room: MultiplayerRoom, targetUid: String): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val myUid = requireUserId()
            if (room.status != "playing" || room.handFinished || room.pendingCall.isNotBlank()) {
                return Result.success(Unit)
            }
            if (room.turnUid != targetUid) return Result.success(Unit)
            if (myUid != targetUid && myUid != room.hostUid) return Result.success(Unit)

            val vira = com.example.domain.SpanishCard.fromCode(room.viraCode) ?: return Result.success(Unit)
            val handSnap = db.collection("rooms").document(room.id).collection("hands").document(targetUid).get().await()
            val hand = handSnap.toObject(PlayerHand::class.java) ?: return Result.success(Unit)
            if (hand.cards.isEmpty()) return Result.success(Unit)

            val lowestCard = hand.cards
                .mapNotNull { code -> com.example.domain.SpanishCard.fromCode(code)?.let { code to it } }
                .minByOrNull { TrucoEngine.trucoPower(it.second, vira) }
                ?.first ?: hand.cards.first()

            executeCardPlay(room = room, actorUid = targetUid, actorCards = hand.cards, cardCode = lowestCard, isTimeout = true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun executeCardPlay(
        room: MultiplayerRoom,
        actorUid: String,
        actorCards: List<String>,
        cardCode: String,
        isTimeout: Boolean
    ): Result<Unit> {
        val vira = com.example.domain.SpanishCard.fromCode(room.viraCode)
            ?: return Result.failure(IllegalStateException("La mano aún no tiene Vira."))
        val cardObj = com.example.domain.SpanishCard.fromCode(cardCode)
            ?: return Result.failure(IllegalStateException("Carta inválida."))

        val remainingCards = actorCards.toMutableList().apply { remove(cardCode) }
        val newTableCards = (room.tableCards + "$actorUid:$cardCode").take(12)
        val actorIdx = room.playerUids.indexOf(actorUid).coerceAtLeast(0)
        val actorName = room.playerNames.getOrElse(actorIdx) { "Jugador" }
        val teamMap = room.playerUids.indices.associate { idx ->
            room.playerUids[idx] to room.playerTeams.getOrElse(idx) { "A" }
        }

        val batch = db.batch()
        batch.update(
            db.collection("rooms").document(room.id).collection("hands").document(actorUid),
            mapOf(
                "cards" to remainingCards,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        var nextTrick = room.trickNumber.toInt()
        val nextWinners = room.trickWinners.toMutableList()
        var nextTurnUid = room.playerUids[(actorIdx + 1) % room.playerUids.size]
        var nextScoreA = room.scoreA.toInt()
        var nextScoreB = room.scoreB.toInt()
        var nextStatus = room.status
        var nextWinnerTeam = room.winnerTeam
        var nextHandFinished = false
        var summaryText = room.showdownSummary
        val timeoutTag = if (isTimeout) " (auto 30s)" else ""
        var eventText = "$actorName jugó ${cardObj.displayName}$timeoutTag"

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
                val labelTeam = if (handWinner == "A") "Eq. A" else "Eq. B"
                nextHandFinished = true
                summaryText = "Mano para $labelTeam (+$stake piedra${if (stake > 1) "s" else ""})"
                eventText = "$actorName cerró la mano$timeoutTag · +$stake para $labelTeam"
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
                val wText = if (trickWinner == "P") "Baza parda" else "Baza para Eq. $trickWinner"
                eventText = "$actorName jugó ${cardObj.displayName}$timeoutTag · $wText"
            }
        }

        batch.update(
            db.collection("rooms").document(room.id),
            mapOf(
                "tableCards" to newTableCards,
                "trickWinners" to nextWinners,
                "trickNumber" to nextTrick.toLong(),
                "turnUid" to nextTurnUid,
                "pendingReturnTurnUid" to "",
                "handFinished" to nextHandFinished,
                "turnStartedAt" to FieldValue.serverTimestamp(),
                "turnDurationSec" to 30L,
                "scoreA" to nextScoreA.toLong(),
                "scoreB" to nextScoreB.toLong(),
                "status" to nextStatus,
                "winnerTeam" to nextWinnerTeam,
                "showdownSummary" to summaryText.take(200),
                "lastEvent" to eventText.take(180),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        return Result.success(Unit)
    }

    suspend fun sendRoomChant(room: MultiplayerRoom, callKey: String, displayLabel: String): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            if (room.handFinished) {
                return Result.failure(IllegalStateException("La mano ya terminó."))
            }
            if (room.pendingCall.isNotBlank()) {
                return Result.failure(IllegalStateException("Hay un canto pendiente por responder."))
            }
            if (callKey in listOf("envido", "envido_doble", "falta_envido")) {
                if (room.trickWinners.isNotEmpty()) {
                    return Result.failure(IllegalStateException("El Envido solo se canta en la primera baza."))
                }
                if (room.florState.isNotBlank()) {
                    return Result.failure(IllegalStateException("Ya se cantó Flor en esta mano."))
                }
            }
            val myIdx = room.playerUids.indexOf(uid).coerceAtLeast(0)
            val myTeam = room.playerTeams.getOrElse(myIdx) { "A" }
            val myName = room.playerNames.getOrElse(myIdx) { "Jugador" }
            val rivalUid = room.playerUids.firstOrNull { id ->
                val idx = room.playerUids.indexOf(id)
                room.playerTeams.getOrElse(idx) { "A" } != myTeam
            } ?: room.turnUid
            val returnTurn = room.pendingReturnTurnUid.ifBlank { room.turnUid }

            db.collection("rooms").document(room.id).update(
                mapOf(
                    "pendingCall" to callKey,
                    "pendingFromTeam" to myTeam,
                    "pendingFromUid" to uid,
                    "pendingReturnTurnUid" to returnTurn,
                    "turnUid" to rivalUid,
                    "turnStartedAt" to FieldValue.serverTimestamp(),
                    "turnDurationSec" to 30L,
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

    suspend fun raiseRoomChant(room: MultiplayerRoom, raiseKey: String, displayLabel: String): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val pending = room.pendingCall
            if (room.handFinished || pending.isBlank() || pending.startsWith("resolve_")) {
                return Result.failure(IllegalStateException("No hay canto activo para subir."))
            }
            val myIdx = room.playerUids.indexOf(uid).coerceAtLeast(0)
            val myTeam = room.playerTeams.getOrElse(myIdx) { "A" }
            if (room.pendingFromTeam == myTeam) {
                return Result.failure(IllegalStateException("Tu equipo ya cantó esta apuesta."))
            }
            val myName = room.playerNames.getOrElse(myIdx) { "Jugador" }
            val rivalUid = room.pendingFromUid.takeIf { it.isNotBlank() }
                ?: room.playerUids.firstOrNull { id ->
                    val idx = room.playerUids.indexOf(id)
                    room.playerTeams.getOrElse(idx) { "A" } != myTeam
                } ?: room.turnUid
            val returnTurn = room.pendingReturnTurnUid.ifBlank { room.turnUid }

            val updates = mutableMapOf<String, Any>(
                "pendingCall" to raiseKey,
                "pendingFromTeam" to myTeam,
                "pendingFromUid" to uid,
                "pendingReturnTurnUid" to returnTurn,
                "turnUid" to rivalUid,
                "turnStartedAt" to FieldValue.serverTimestamp(),
                "turnDurationSec" to 30L,
                "lastEvent" to "$myName subió la apuesta: ¡$displayLabel!",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            // When raising the Truco ladder, lock in the previous accepted tier owned by the rival team
            if (pending in listOf("truco", "retruco", "vale9")) {
                val prevLevel = when (pending) {
                    "truco" -> 1L
                    "retruco" -> 2L
                    else -> 3L
                }
                updates["trucoLevel"] = prevLevel
                updates["trucoCallerTeam"] = room.pendingFromTeam.ifBlank { "A" }
            }
            db.collection("rooms").document(room.id).update(updates).await()
            sendRoomMessageInternal(room.id, room.playerUids, "$myName retruca: ¡$displayLabel!", "chant")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondRoomChant(room: MultiplayerRoom, accepted: Boolean, isTimeout: Boolean = false): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val myIdx = room.playerUids.indexOf(uid).coerceAtLeast(0)
            val myName = if (isTimeout) "Tiempo agotado" else room.playerNames.getOrElse(myIdx) { "Jugador" }
            val call = room.pendingCall
            if (call.isBlank() || call.startsWith("resolve_")) return Result.success(Unit)

            val callerTeam = room.pendingFromTeam.ifBlank { "A" }
            val restoreTurn = room.pendingReturnTurnUid.ifBlank { room.pendingFromUid.ifBlank { uid } }
            var scoreA = room.scoreA.toInt()
            var scoreB = room.scoreB.toInt()
            var trucoLevel = room.trucoLevel.toInt()
            var trucoCallerTeam = room.trucoCallerTeam
            var envidoState = room.envidoState
            var envidoStake = room.envidoStake.toInt()
            var envidoCallerTeam = room.envidoCallerTeam
            var florState = room.florState
            var florCallerTeam = room.florCallerTeam
            var status = room.status
            var winnerTeam = room.winnerTeam
            var handFinished = false
            var nextTurnUid = restoreTurn
            var nextPendingCall = ""
            var nextPendingReturn = ""
            var summary = room.showdownSummary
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
                        summary = "En juego: ${TrucoEngine.trucoCallLabel(newLvl)}"
                    } else {
                        val pts = TrucoEngine.trucoDeclinePoints(newLvl)
                        if (callerTeam == "A") scoreA += pts else scoreB += pts
                        handFinished = true
                        nextTurnUid = room.hostUid
                        msg = "$myName no quiso. +$pts piedra${if (pts > 1) "s" else ""} para Eq. $callerTeam"
                        summary = "No quiero · +$pts piedra${if (pts > 1) "s" else ""} para Eq. $callerTeam"
                    }
                }
                "envido", "envido_doble", "falta_envido" -> {
                    val pts = TrucoEngine.envidoAcceptPoints(call, scoreA, scoreB, target)
                    val declinePts = TrucoEngine.envidoDeclinePoints(call)
                    if (accepted) {
                        if (uid == room.hostUid) {
                            return resolveShowdownInternal(
                                room = room,
                                kind = "envido",
                                callKey = call,
                                stake = pts,
                                callerTeam = callerTeam,
                                restoreTurnUid = restoreTurn
                            )
                        } else {
                            envidoState = "comparando"
                            envidoStake = pts
                            envidoCallerTeam = callerTeam
                            nextPendingCall = "resolve_envido"
                            nextPendingReturn = restoreTurn
                            nextTurnUid = room.hostUid
                            msg = "$myName quiso el Envido · Comparando cartas reales..."
                            summary = "Comparando puntos de Envido..."
                        }
                    } else {
                        if (callerTeam == "A") scoreA += declinePts else scoreB += declinePts
                        envidoState = "resuelto"
                        envidoCallerTeam = callerTeam
                        msg = "$myName no quiso el Envido. +$declinePts piedra${if (declinePts > 1) "s" else ""} para Eq. $callerTeam"
                        summary = "Envido no querido · +$declinePts para Eq. $callerTeam"
                    }
                }
                "flor", "flor_reservada", "contraflor", "contraflor_resto" -> {
                    val pts = when (call) {
                        "flor_reservada" -> 5
                        "contraflor" -> 6
                        "contraflor_resto" -> TrucoEngine.faltaEnvidoPoints(scoreA, scoreB, target)
                        else -> 3
                    }
                    if (accepted) {
                        if (uid == room.hostUid) {
                            return resolveShowdownInternal(
                                room = room,
                                kind = "flor",
                                callKey = call,
                                stake = pts,
                                callerTeam = callerTeam,
                                restoreTurnUid = restoreTurn
                            )
                        } else {
                            florState = "comparando"
                            florCallerTeam = callerTeam
                            envidoStake = pts
                            nextPendingCall = "resolve_flor"
                            nextPendingReturn = restoreTurn
                            nextTurnUid = room.hostUid
                            msg = "$myName respondió a la Flor · Comparando manos..."
                            summary = "Comparando Flor..."
                        }
                    } else {
                        val declinePts = if (call == "flor_reservada") 5 else 3
                        if (callerTeam == "A") scoreA += declinePts else scoreB += declinePts
                        florState = "resuelta"
                        florCallerTeam = callerTeam
                        envidoState = "resuelto"
                        msg = "$myName reconoció la Flor · +$declinePts para Eq. $callerTeam"
                        summary = "Flor · +$declinePts piedras para Eq. $callerTeam"
                    }
                }
                else -> msg = "$myName respondió."
            }

            if (scoreA >= target || scoreB >= target) {
                status = "finished"
                winnerTeam = if (scoreA >= target) "A" else "B"
                handFinished = true
            }

            db.collection("rooms").document(room.id).update(
                mapOf(
                    "scoreA" to scoreA.toLong(),
                    "scoreB" to scoreB.toLong(),
                    "trucoLevel" to trucoLevel.toLong(),
                    "trucoCallerTeam" to trucoCallerTeam,
                    "envidoState" to envidoState,
                    "envidoStake" to envidoStake.toLong(),
                    "envidoCallerTeam" to envidoCallerTeam,
                    "florState" to florState,
                    "florCallerTeam" to florCallerTeam,
                    "pendingCall" to nextPendingCall,
                    "pendingFromTeam" to if (nextPendingCall.isNotBlank()) callerTeam else "",
                    "pendingFromUid" to if (nextPendingCall.isNotBlank()) room.pendingFromUid else "",
                    "pendingReturnTurnUid" to nextPendingReturn,
                    "handFinished" to handFinished,
                    "turnUid" to nextTurnUid,
                    "turnStartedAt" to FieldValue.serverTimestamp(),
                    "turnDurationSec" to 30L,
                    "status" to status,
                    "winnerTeam" to winnerTeam,
                    "showdownSummary" to summary.take(200),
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

    suspend fun resolvePendingShowdown(room: MultiplayerRoom): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            if (uid != room.hostUid) return Result.success(Unit)
            val pending = room.pendingCall
            if (pending != "resolve_envido" && pending != "resolve_flor") return Result.success(Unit)
            val kind = if (pending == "resolve_envido") "envido" else "flor"
            val restoreTurn = room.pendingReturnTurnUid.ifBlank { room.pendingFromUid.ifBlank { uid } }
            val stake = room.envidoStake.toInt().coerceAtLeast(if (kind == "flor") 3 else 2)
            resolveShowdownInternal(
                room = room,
                kind = kind,
                callKey = kind,
                stake = stake,
                callerTeam = room.pendingFromTeam.ifBlank { "A" },
                restoreTurnUid = restoreTurn
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun resolveShowdownInternal(
        room: MultiplayerRoom,
        kind: String,
        callKey: String,
        stake: Int,
        callerTeam: String,
        restoreTurnUid: String
    ): Result<Unit> {
        val vira = com.example.domain.SpanishCard.fromCode(room.viraCode)
            ?: return Result.failure(IllegalStateException("Falta La Vira para comparar puntos."))
        val handsSnap = db.collection("rooms").document(room.id).collection("hands").get().await()
        val handsMap = handsSnap.toObjects(PlayerHand::class.java).associateBy { it.ownerUid }

        val n = room.playerUids.size.coerceAtLeast(1)
        val manoIdx = room.manoIndex.toInt().coerceIn(0, n - 1)
        var scoreA = room.scoreA.toInt()
        var scoreB = room.scoreB.toInt()
        val target = room.targetScore.toInt()

        val reveals = mutableListOf<String>()
        var bestPts = -1
        var bestManoOrder = Int.MAX_VALUE
        var winnerTeam = callerTeam
        var winnerName = "Eq. $callerTeam"
        var hasAnyFlor = false

        room.playerUids.forEachIndexed { idx, pUid ->
            val pName = room.playerNames.getOrElse(idx) { "Jug." }.replace(":", "")
            val pTeam = room.playerTeams.getOrElse(idx) { "A" }
            val cards = handsMap[pUid]?.cards?.mapNotNull { com.example.domain.SpanishCard.fromCode(it) }.orEmpty()
            val manoOrder = (idx - manoIdx + n) % n

            if (kind == "envido") {
                val res = TrucoEngine.evaluateEnvido(cards, vira)
                reveals.add("$pUid:$pName:${res.points}:$pTeam")
                if (res.points > bestPts || (res.points == bestPts && manoOrder < bestManoOrder)) {
                    bestPts = res.points
                    bestManoOrder = manoOrder
                    winnerTeam = pTeam
                    winnerName = pName
                }
            } else {
                val fl = TrucoEngine.evaluateFlor(cards, vira)
                if (fl.hasFlor) {
                    hasAnyFlor = true
                    val typeTag = if (fl.isReservada) "Flor Reservada" else "Flor"
                    reveals.add("$pUid:$pName:${fl.points}:$typeTag")
                    val effective = fl.points + if (fl.isReservada) 100 else 0
                    if (effective > bestPts || (effective == bestPts && manoOrder < bestManoOrder)) {
                        bestPts = effective
                        bestManoOrder = manoOrder
                        winnerTeam = pTeam
                        winnerName = pName
                    }
                }
            }
        }

        val awardedPts = when {
            kind == "flor" && callKey == "flor_reservada" -> 5
            kind == "flor" && hasAnyFlor -> stake.coerceAtLeast(3)
            kind == "envido" -> stake
            else -> 3
        }
        if (winnerTeam == "A") scoreA += awardedPts else scoreB += awardedPts

        val displayPts = if (kind == "flor" && bestPts >= 100) bestPts - 100 else bestPts.coerceAtLeast(0)
        val summary = if (kind == "envido") {
            "Envido: $winnerName ($displayPts) gana · +$awardedPts para Eq. $winnerTeam"
        } else {
            "Flor: $winnerName ($displayPts) gana · +$awardedPts para Eq. $winnerTeam"
        }
        var status = room.status
        var winnerGame = room.winnerTeam
        var handFinished = false
        if (scoreA >= target || scoreB >= target) {
            status = "finished"
            winnerGame = if (scoreA >= target) "A" else "B"
            handFinished = true
        }

        val updates = mutableMapOf<String, Any>(
            "scoreA" to scoreA.toLong(),
            "scoreB" to scoreB.toLong(),
            "pendingCall" to "",
            "pendingFromTeam" to "",
            "pendingFromUid" to "",
            "pendingReturnTurnUid" to "",
            "handFinished" to handFinished,
            "turnUid" to if (handFinished) room.hostUid else restoreTurnUid,
            "turnStartedAt" to FieldValue.serverTimestamp(),
            "turnDurationSec" to 30L,
            "status" to status,
            "winnerTeam" to winnerGame,
            "showdownSummary" to summary.take(200),
            "lastEvent" to summary.take(180),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (kind == "envido") {
            updates["envidoState"] = "resuelto"
            updates["envidoStake"] = awardedPts.toLong()
            updates["envidoReveals"] = reveals.take(4)
        } else {
            updates["florState"] = "resuelta"
            updates["envidoState"] = "resuelto"
            updates["florReveals"] = reveals.take(4)
        }
        db.collection("rooms").document(room.id).update(updates).await()
        sendRoomMessageInternal(room.id, room.playerUids, summary, "chant")
        return Result.success(Unit)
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
                    "pendingReturnTurnUid" to "",
                    "handFinished" to true,
                    "status" to if (finished) "finished" else "playing",
                    "winnerTeam" to if (finished) otherTeam else "",
                    "turnUid" to room.hostUid,
                    "turnStartedAt" to FieldValue.serverTimestamp(),
                    "showdownSummary" to "$myName se fue al mazo · +$pts para Eq. $otherTeam",
                    "lastEvent" to "$myName se fue al mazo. +$pts piedra${if (pts > 1) "s" else ""} para Eq. $otherTeam",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendRoomMessageInternal(room.id, room.playerUids, "$myName se fue al mazo (+$pts para Eq. $otherTeam)", "chant")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendQuickReaction(room: MultiplayerRoom, text: String): Result<Unit> {
        val clean = text.trim().take(60)
        if (clean.isBlank()) return Result.success(Unit)
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "quickReactionUid" to uid,
                    "quickReactionText" to clean,
                    "quickReactionAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendTeamSignal(
        room: MultiplayerRoom,
        signalCode: String,
        signalTitle: String,
        gesture: String
    ): Result<Unit> {
        val path = "rooms/${room.id}/signals"
        return try {
            val uid = requireUserId()
            val myIdx = room.playerUids.indexOf(uid)
            if (myIdx < 0) return Result.failure(IllegalStateException("No estás en esta mesa."))
            val myTeam = room.playerTeams.getOrElse(myIdx) { "A" }
            val myName = room.playerNames.getOrElse(myIdx) { "Jugador" }.take(50)
            val partnerUids = room.playerUids.indices
                .filter { room.playerTeams.getOrElse(it) { "" } == myTeam }
                .map { room.playerUids[it] }
                .take(2)
            db.collection("rooms").document(room.id).collection("signals").document().set(
                mapOf(
                    "senderUid" to uid,
                    "senderName" to myName,
                    "team" to myTeam,
                    "partnerUids" to partnerUids,
                    "signalCode" to signalCode.take(32),
                    "signalTitle" to signalTitle.take(60),
                    "gesture" to gesture.take(100),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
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
