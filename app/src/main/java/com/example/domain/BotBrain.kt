package com.example.domain

import com.example.data.BotProfileMemory
import kotlin.random.Random

enum class BotPhraseEvent {
    PERICO,
    PERICA,
    TRUCO_STRONG,
    TRUCO_BLUFF,
    RETRUCO,
    ENVIDO,
    ENVIDO_BLUFF,
    FLOR,
    WANT,
    NO_WANT,
    USER_FOLD,
    WIN_TRICK,
    LOSE_TRICK,
    PARDA,
    CAUGHT_BLUFF,
    SIGNAL_ACK_STRONG,
    SIGNAL_ACK_WEAK,
    SIGNAL_ACK_FLOR,
    REACTION_REPLY,
    RIVAL_TAUNT,
    WIN_MATCH,
    LOSE_MATCH
}

sealed interface BotChantDecision {
    data object Accept : BotChantDecision
    data object Decline : BotChantDecision
    data class Raise(val callKey: String, val label: String, val isBluff: Boolean) : BotChantDecision
}

data class BotProactiveCall(
    val callKey: String,
    val label: String,
    val isBluff: Boolean
)

/**
 * Cerebro pícaro y audaz de los bots de Truco Venezolano.
 * Combina fuerza real de la mano, urgencia del marcador, memoria estadística del usuario
 * y coordinación de señas en pareja (2 vs 2).
 */
object BotBrain {

    private val rng = Random(System.currentTimeMillis())

    fun evaluateHandStrength(hand: List<SpanishCard>, vira: SpanishCard): Int {
        if (hand.isEmpty()) return 0
        val powers = hand.map { TrucoEngine.trucoPower(it, vira) }.sortedDescending()
        val top = powers[0]
        val second = powers.getOrElse(1) { top / 2 }
        return (top * 0.70 + second * 0.30).toInt()
    }

    /**
     * Decide cómo responden los bots rivales a un canto del usuario.
     * Incluye contracantos (Retruco, Vale Nueve, Vale Juego, Envido +4, Falta Envido)
     * y lectura del índice de farol del usuario.
     */
    fun decideTrucoResponse(
        callKey: String,
        rivalCards: List<SpanishCard>,
        vira: SpanishCard,
        scoreA: Int,
        scoreB: Int,
        targetScore: Int,
        tricksWonByB: Int,
        tricksWonByA: Int,
        memory: BotProfileMemory
    ): BotChantDecision {
        val strength = evaluateHandStrength(rivalCards, vira)
        val bestPower = rivalCards.maxOfOrNull { TrucoEngine.trucoPower(it, vira) } ?: 0
        val newLvl = when (callKey) {
            "truco" -> 1
            "retruco" -> 2
            "vale9" -> 3
            else -> 4
        }

        val behind = (scoreA - scoreB) >= 3
        val userNearWin = (targetScore - scoreA) <= 4
        val bluffSuspicionBonus = (memory.trucoBluffRate * 26f).toInt()
        val trickBonus = (tricksWonByB - tricksWonByA) * 15
        val urgencyBonus = (if (behind) 12 else 0) + (if (userNearWin) 10 else 0)

        val effectiveScore = maxOf(strength, bestPower) + trickBonus + bluffSuspicionBonus + urgencyBonus + rng.nextInt(-6, 16)

        val acceptThreshold = when (newLvl) {
            1 -> 54
            2 -> 68
            3 -> 80
            else -> 90
        }
        val raiseThreshold = when (newLvl) {
            1 -> 82
            2 -> 94
            3 -> 106
            else -> Int.MAX_VALUE
        }

        val nextRaise = when (newLvl) {
            1 -> "retruco" to "¡Retruco!"
            2 -> "vale9" to "¡Vale Nueve!"
            3 -> "partido" to "¡Vale Juego!"
            else -> null
        }

        // Bold counter-raise bluff when the user bluffs frequently or backs down often!
        val bluffRaiseChance = (0.16f + (memory.trucoBluffRate * 0.28f) + (memory.cautionRate * 0.30f)).coerceIn(0.16f, 0.52f)
        if (nextRaise != null && effectiveScore >= raiseThreshold) {
            return BotChantDecision.Raise(nextRaise.first, nextRaise.second, isBluff = bestPower < 78)
        }
        if (nextRaise != null && tricksWonByA <= 1 && rng.nextFloat() < bluffRaiseChance && newLvl <= 2) {
            return BotChantDecision.Raise(nextRaise.first, nextRaise.second, isBluff = true)
        }
        if (effectiveScore >= acceptThreshold) {
            return BotChantDecision.Accept
        }
        // Daring "hero call" when user is a known bluffer or early in the hand
        if (newLvl == 1 && rng.nextFloat() < (0.20f + memory.trucoBluffRate * 0.35f)) {
            return BotChantDecision.Accept
        }
        return BotChantDecision.Decline
    }

    fun decideEnvidoResponse(
        callKey: String,
        rivalEnvidoPoints: Int,
        scoreA: Int,
        scoreB: Int,
        targetScore: Int,
        memory: BotProfileMemory
    ): BotChantDecision {
        val behind = (scoreA - scoreB) >= 3
        val bluffBonus = (memory.envidoBluffRate * 7f).toInt()
        val effective = rivalEnvidoPoints + bluffBonus + (if (behind) 2 else 0) + rng.nextInt(-2, 5)

        if (callKey == "envido" && effective >= 30 && rng.nextFloat() < 0.78f) {
            return BotChantDecision.Raise("envido_doble", "¡Envido y Envido!", isBluff = rivalEnvidoPoints < 27)
        }
        if ((callKey == "envido" || callKey == "envido_doble") && rivalEnvidoPoints >= 31 && rng.nextFloat() < 0.55f) {
            return BotChantDecision.Raise("falta_envido", "¡Falta Envido!", isBluff = false)
        }
        // Cheeky counter-bluff Envido +4 if user backs down often
        if (callKey == "envido" && rivalEnvidoPoints < 25 && rng.nextFloat() < (0.14f + memory.cautionRate * 0.25f)) {
            return BotChantDecision.Raise("envido_doble", "¡Envido y Envido!", isBluff = true)
        }

        val threshold = when (callKey) {
            "envido" -> 21
            "envido_doble" -> 25
            "falta_envido" -> if (targetScore - scoreA <= 5) 23 else 27
            else -> 23
        }
        return if (effective >= threshold) BotChantDecision.Accept else BotChantDecision.Decline
    }

    /**
     * Decide si un bot rival canta de forma proactiva (Flor, Envido o Truco legítimo/faroleado).
     */
    fun decideProactiveChant(
        seatHand: List<SpanishCard>,
        teamCards: List<SpanishCard>,
        vira: SpanishCard,
        withFlor: Boolean,
        florDone: Boolean,
        envidoDone: Boolean,
        trucoLevel: Int,
        trucoOwner: String,
        trickWinners: List<String>,
        isFirstTrickLead: Boolean,
        scoreA: Int,
        scoreB: Int,
        targetScore: Int,
        memory: BotProfileMemory
    ): BotProactiveCall? {
        if (seatHand.isEmpty()) return null
        val flor = TrucoEngine.evaluateFlor(seatHand, vira)
        if (withFlor && !florDone && flor.hasFlor && trickWinners.isEmpty() && seatHand.size == 3) {
            return BotProactiveCall("flor", if (flor.isReservada) "¡Flor Reservada!" else "¡Flor!", isBluff = false)
        }

        // Proactive Envido on first trick
        if (!envidoDone && !florDone && trickWinners.isEmpty() && seatHand.size == 3) {
            val env = TrucoEngine.evaluateEnvido(seatHand, vira)
            val behind = (scoreA - scoreB) >= 3
            if (env.points >= 30 && rng.nextFloat() < 0.85f) {
                val key = if (rng.nextFloat() < 0.50f) "envido_doble" else "envido"
                val label = if (key == "envido_doble") "¡Envido y Envido!" else "¡Envido!"
                return BotProactiveCall(key, label, isBluff = false)
            }
            if (env.points >= 26 && rng.nextFloat() < 0.62f) {
                return BotProactiveCall("envido", "¡Envido!", isBluff = false)
            }
            if (behind && env.points >= 28 && (targetScore - scoreA) <= 6 && rng.nextFloat() < 0.52f) {
                return BotProactiveCall("falta_envido", "¡Falta Envido!", isBluff = false)
            }
            // Audacious Envido bluff!
            val envBluffChance = (0.24f + memory.cautionRate * 0.26f).coerceAtMost(0.48f)
            if (rng.nextFloat() < envBluffChance) {
                return BotProactiveCall("envido", "¡Envido!", isBluff = true)
            }
        }

        // Proactive Truco / Retruco / Vale 9
        if (trucoOwner != "B" && trucoLevel < 3) {
            val strength = evaluateHandStrength(teamCards, vira)
            val bestPower = seatHand.maxOfOrNull { TrucoEngine.trucoPower(it, vira) } ?: 0
            val tricksWonByB = trickWinners.count { it == "B" }
            val next = when (trucoLevel) {
                0 -> "truco" to "¡Truco!"
                1 -> "retruco" to "¡Retruco!"
                else -> "vale9" to "¡Vale Nueve!"
            }

            // Strong legit call
            val strongEnough = (trucoLevel == 0 && (bestPower >= 76 || strength >= 66 || (tricksWonByB >= 1 && bestPower >= 60))) ||
                (trucoLevel == 1 && (bestPower >= 86 || (tricksWonByB >= 1 && bestPower >= 72))) ||
                (trucoLevel == 2 && bestPower >= 92)

            if (strongEnough && rng.nextFloat() < 0.78f) {
                return BotProactiveCall(next.first, next.second, isBluff = false)
            }

            // Cheeky Truco bluff (especially on lead or after reading user caution!)
            val bluffChance = if (isFirstTrickLead || trickWinners.isNotEmpty()) {
                (0.28f + memory.cautionRate * 0.30f + if (scoreB < scoreA) 0.10f else 0f).coerceAtMost(0.56f)
            } else {
                0.18f
            }
            if (trucoLevel == 0 && rng.nextFloat() < bluffChance) {
                return BotProactiveCall("truco", "¡Truco!", isBluff = true)
            }
            if (trucoLevel == 1 && rng.nextFloat() < bluffChance * 0.55f) {
                return BotProactiveCall("retruco", "¡Retruco!", isBluff = true)
            }
        }
        return null
    }

    /**
     * Elección de carta inteligente considerando mesa actual y seña del compañero (en 2 vs 2).
     */
    fun chooseCard(
        hand: List<SpanishCard>,
        vira: SpanishCard,
        myTeam: String,
        currentTrick: List<Pair<Int, SpanishCard>>,
        seatTeamFn: (Int) -> String,
        partnerSignalCode: String?
    ): SpanishCard {
        val sortedAsc = hand.sortedBy { TrucoEngine.trucoPower(it, vira) }
        val sortedDesc = sortedAsc.reversed()

        if (currentTrick.isEmpty()) {
            // If partner signaled a top piece (Perico/Perica/Espadilla), lead low to bait rivals!
            if (myTeam == "A" && partnerSignalCode in setOf("perico", "perica", "espadilla") && hand.size >= 2) {
                return sortedAsc.first()
            }
            // Cheeky slow-play: sometimes lead medium instead of top card to trap the rival
            if (hand.size == 3 && TrucoEngine.trucoPower(sortedDesc[0], vira) >= 90 && rng.nextFloat() < 0.35f) {
                return sortedDesc[1]
            }
            return sortedDesc.first()
        }

        val winningEntry = currentTrick.maxBy { TrucoEngine.trucoPower(it.second, vira) }
        val winningPower = TrucoEngine.trucoPower(winningEntry.second, vira)
        val winningTeam = seatTeamFn(winningEntry.first)

        if (winningTeam == myTeam) {
            return sortedAsc.first()
        }

        // If user teammate has yet to play and signaled Perico/Espadilla/Perica, don't waste a high card
        val partnerHasBigPiece = myTeam == "A" && partnerSignalCode in setOf("perico", "perica", "espadilla")
        val cheapestWinner = sortedAsc.firstOrNull { TrucoEngine.trucoPower(it, vira) > winningPower }

        if (partnerHasBigPiece && cheapestWinner != null && TrucoEngine.trucoPower(cheapestWinner, vira) >= 85 && winningPower < 85) {
            return sortedAsc.first()
        }

        return cheapestWinner ?: sortedAsc.first()
    }

    /**
     * Seña privada que Compa Criollo le manda al usuario al iniciar la mano (o primera baza).
     */
    fun pickSignalForHand(hand: List<SpanishCard>, vira: SpanishCard, withFlor: Boolean): TrucoRulesCatalog.QuickSena? {
        if (hand.isEmpty()) return null
        val flor = TrucoEngine.evaluateFlor(hand, vira)
        if (withFlor && flor.hasFlor) {
            return TrucoRulesCatalog.quickSenas.firstOrNull { it.code == "flor" }
        }
        val bestCard = hand.maxBy { TrucoEngine.trucoPower(it, vira) }
        val targetCode = when (TrucoEngine.pieceType(bestCard, vira)) {
            PieceType.PERICO -> "perico"
            PieceType.PERICA -> "perica"
            PieceType.NONE -> when {
                bestCard.suit == SpanishSuit.ESPADAS && bestCard.rank == 1 -> "espadilla"
                bestCard.suit == SpanishSuit.BASTOS && bestCard.rank == 1 -> "bastillo"
                bestCard.suit == SpanishSuit.ESPADAS && bestCard.rank == 7 -> "7_espadas"
                bestCard.suit == SpanishSuit.OROS && bestCard.rank == 7 -> "7_oros"
                bestCard.rank == 3 -> "tres"
                bestCard.rank == 2 -> "dos"
                TrucoEngine.trucoPower(bestCard, vira) <= 40 -> "nada"
                else -> null
            }
        }
        return targetCode?.let { code -> TrucoRulesCatalog.quickSenas.firstOrNull { it.code == code } }
    }

    fun pickPhrase(event: BotPhraseEvent): String {
        val list = phrases[event].orEmpty()
        return if (list.isEmpty()) "¡Épale!" else list[rng.nextInt(list.size)]
    }

    private val phrases: Map<BotPhraseEvent, List<String>> = mapOf(
        BotPhraseEvent.PERICO to listOf(
            "¡Llegó el jefe, Perico!",
            "¡Pasa pa' atrás que bajó el Perico!",
            "¡Con este Perico no juega nadie!",
            "¡Toma pa' que respetes!"
        ),
        BotPhraseEvent.PERICA to listOf(
            "¡Aquí manda la Perica!",
            "¡Cuidado que viene la Perica brava!",
            "¡Ojito con la dama!"
        ),
        BotPhraseEvent.TRUCO_STRONG to listOf(
            "¡Truco, compadre! ¿Aguantas?",
            "¡Truco parejo, sin miedo!",
            "¡Échale pichón: ¡TRUCO!",
            "¡Sube la parada: ¡TRUCO!"
        ),
        BotPhraseEvent.TRUCO_BLUFF to listOf(
            "¡Truco! Tiembla la mesa…",
            "¡Truco! A ver si te atreves.",
            "¡Truco, vale! ¿O te arrugas?",
            "¡Sin verlas mucho: ¡TRUCO!"
        ),
        BotPhraseEvent.RETRUCO to listOf(
            "¡Qué va! ¡Retruco!",
            "¡A mí no me asustas: ¡RETRUCO!",
            "¡Doblamos la apuesta, ¡Retruco!",
            "¡Eso huele a cuento: ¡Retruco!"
        ),
        BotPhraseEvent.ENVIDO to listOf(
            "¡Envido, maestro!",
            "¡Vamos a medir ligue: ¡ENVIDO!",
            "¡Envido primero, que la mano manda!"
        ),
        BotPhraseEvent.ENVIDO_BLUFF to listOf(
            "¡Envido! ¿Tienes pa' pagar?",
            "¡Envido de pura picardía!",
            "¡Adivina cuánto tengo… ¡Envido!"
        ),
        BotPhraseEvent.FLOR to listOf(
            "¡Con Flor en mano, se calla el envido!",
            "¡Mira qué ramo: ¡FLOR!",
            "¡Épale! ¡Flor pa' la mesa!"
        ),
        BotPhraseEvent.WANT to listOf(
            "¡Quiero, papá!",
            "¡Dale pues, ¡QUIERO!",
            "¡Échale bola, ¡quiero!",
            "¡Sin miedo: ¡QUIERO!"
        ),
        BotPhraseEvent.NO_WANT to listOf(
            "No quiero… ¡te la doy por esta!",
            "Me guardo pa' la próxima.",
            "No quiero, compadre. ¡Bien jugada!"
        ),
        BotPhraseEvent.USER_FOLD to listOf(
            "¡Corriste rápido al mazo!",
            "¡Pa'l mazo, pues! Gracias.",
            "¡Cobramos sin sudar!"
        ),
        BotPhraseEvent.WIN_TRICK to listOf(
            "¡Esa es mía!",
            "¡Baza pa' la casa!",
            "¡Así se juega en el barrio!",
            "¡Sólida esa baza!"
        ),
        BotPhraseEvent.LOSE_TRICK to listOf(
            "¡Epa, te la llevaste!",
            "¡Buena carta, chamo!",
            "Tranquilo, que todavía falta."
        ),
        BotPhraseEvent.PARDA to listOf(
            "¡Parda la cosa!",
            "¡Empate! La próxima define.",
            "¡Tabla! Se puso bueno."
        ),
        BotPhraseEvent.CAUGHT_BLUFF to listOf(
            "¡Te cacé el farol, chamo!",
            "¡Sabía que venías con cuento!",
            "¡Con esa no engañas al bot criollo!"
        ),
        BotPhraseEvent.SIGNAL_ACK_STRONG to listOf(
            "¡Copy, compa! Te la guardo baja.",
            "¡Epa, qué pieza! Dale sin miedo.",
            "¡Buen dato! Haz tú el estrago."
        ),
        BotPhraseEvent.SIGNAL_ACK_WEAK to listOf(
            "Entendido, yo defiendo esta mano.",
            "Tranquilo compa, aquí voy yo.",
            "Bueno, vamos aguantando suave."
        ),
        BotPhraseEvent.SIGNAL_ACK_FLOR to listOf(
            "¡Qué ramo tienes, compa! ¡Cántala!",
            "¡Esa Flor vale oro! ¡Pídela!"
        ),
        BotPhraseEvent.REACTION_REPLY to listOf(
            "¡Ajá, así me gusta la salsa!",
            "¡Purita picardía en la mesa!",
            "¡Veremos dijo el ciego!",
            "¡Tú sigue hablando que yo juego!"
        ),
        BotPhraseEvent.RIVAL_TAUNT to listOf(
            "¡Ojo que te estoy leyendo!",
            "¡Aquí no se regalan piedras!",
            "¡Vamos a ver de qué estás hecho!"
        ),
        BotPhraseEvent.WIN_MATCH to listOf(
            "¡Partido cerrado! ¿Revancha?",
            "¡Que suene el cuatro: ganamos!",
            "¡Hoy el bot criollo mandó!"
        ),
        BotPhraseEvent.LOSE_MATCH to listOf(
            "¡Nos pelaron! Buena partida.",
            "¡Mis respetos, compadre! Revancha.",
            "¡Hoy te luciste en la mesa!"
        )
    )
}
