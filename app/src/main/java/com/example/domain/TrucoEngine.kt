package com.example.domain

/**
 * Motor completo del Truco Venezolano (Baraja española de 40 cartas, sin 8 ni 9).
 * Implementa: Vira, Perico, Perica (incluyendo reemplazo por Rey cuando la Vira es Caballo o Sota),
 * jerarquía oficial de 16 niveles, cálculo de Envido, detección de Flor / Flor con Pieza / Flor Reservada,
 * puntajes de Truco/Retruco/Vale 9/Partido, y reglamento + señas oficiales.
 */
enum class SpanishSuit(val code: Char, val displayName: String, val shortName: String) {
    OROS('O', "Oros", "Oro"),
    COPAS('C', "Copas", "Copa"),
    ESPADAS('E', "Espadas", "Esp"),
    BASTOS('B', "Bastos", "Bas");

    companion object {
        fun fromCode(code: Char): SpanishSuit =
            entries.firstOrNull { it.code == code.uppercaseChar() } ?: OROS
    }
}

data class SpanishCard(
    val suit: SpanishSuit,
    val rank: Int // 1..7, 10 (Sota), 11 (Caballo), 12 (Rey)
) {
    val code: String get() = "${suit.code}$rank"

    val rankLabel: String
        get() = when (rank) {
            1 -> "As"
            10 -> "Sota"
            11 -> "Caballo"
            12 -> "Rey"
            else -> rank.toString()
        }

    val displayName: String get() = "$rankLabel de ${suit.displayName}"

    val shortRank: String get() = rank.toString()

    val envidoBaseValue: Int get() = if (rank >= 10) 0 else rank

    companion object {
        val VALID_RANKS = listOf(1, 2, 3, 4, 5, 6, 7, 10, 11, 12)

        fun fromCode(code: String): SpanishCard? {
            if (code.length < 2) return null
            val suit = SpanishSuit.entries.firstOrNull { it.code == code[0].uppercaseChar() } ?: return null
            val rank = code.substring(1).toIntOrNull() ?: return null
            if (rank !in VALID_RANKS) return null
            return SpanishCard(suit, rank)
        }

        fun fullDeck(): List<SpanishCard> = buildList {
            for (suit in SpanishSuit.entries) {
                for (rank in VALID_RANKS) {
                    add(SpanishCard(suit, rank))
                }
            }
        }
    }
}

enum class PieceType(val label: String) {
    NONE(""),
    PERICO("Perico"),
    PERICA("Perica")
}

data class FlorResult(
    val hasFlor: Boolean,
    val type: String, // "", "Flor", "Flor con Pieza", "Flor Reservada"
    val points: Int,
    val isReservada: Boolean = false,
    val stoneValue: Int = if (hasFlor) (if (isReservada) 5 else 3) else 0
)

data class EnvidoResult(
    val points: Int,
    val explanation: String
)

object TrucoEngine {

    fun pericoRankFor(vira: SpanishCard): Int =
        if (vira.rank == 11) 12 else 11

    fun pericaRankFor(vira: SpanishCard): Int =
        if (vira.rank == 10) 12 else 10

    fun pieceType(card: SpanishCard, vira: SpanishCard): PieceType {
        if (card.suit != vira.suit) return PieceType.NONE
        return when {
            card.rank == pericoRankFor(vira) -> PieceType.PERICO
            card.rank == pericaRankFor(vira) -> PieceType.PERICA
            else -> PieceType.NONE
        }
    }

    fun pericoCard(vira: SpanishCard): SpanishCard =
        SpanishCard(vira.suit, pericoRankFor(vira))

    fun pericaCard(vira: SpanishCard): SpanishCard =
        SpanishCard(vira.suit, pericaRankFor(vira))

    /**
     * Jerarquía oficial de bazas en el Truco Venezolano (mayor = gana).
     */
    fun trucoPower(card: SpanishCard, vira: SpanishCard): Int {
        return when (pieceType(card, vira)) {
            PieceType.PERICO -> 100
            PieceType.PERICA -> 95
            PieceType.NONE -> when {
                card.suit == SpanishSuit.ESPADAS && card.rank == 1 -> 90 // Espadilla
                card.suit == SpanishSuit.BASTOS && card.rank == 1 -> 85  // Bastillo
                card.suit == SpanishSuit.ESPADAS && card.rank == 7 -> 80 // 7 de Espadas
                card.suit == SpanishSuit.OROS && card.rank == 7 -> 75    // 7 de Oros
                card.rank == 3 -> 70
                card.rank == 2 -> 65
                card.rank == 1 -> 60 // Ases falsos (Copas y Oros)
                card.rank == 12 -> 55
                card.rank == 11 -> 50
                card.rank == 10 -> 45
                card.rank == 7 -> 40 // 7 falsos (Copas y Bastos)
                card.rank == 6 -> 35
                card.rank == 5 -> 30
                card.rank == 4 -> 25
                else -> 0
            }
        }
    }

    fun specialCardNickname(card: SpanishCard, vira: SpanishCard): String? {
        return when (pieceType(card, vira)) {
            PieceType.PERICO -> "Perico"
            PieceType.PERICA -> "Perica"
            PieceType.NONE -> when {
                card.suit == SpanishSuit.ESPADAS && card.rank == 1 -> "Espadilla"
                card.suit == SpanishSuit.BASTOS && card.rank == 1 -> "Bastillo"
                card.suit == SpanishSuit.ESPADAS && card.rank == 7 -> "Siete de Espadas"
                card.suit == SpanishSuit.OROS && card.rank == 7 -> "Siete de Oros"
                else -> null
            }
        }
    }

    /**
     * Evalúa Flor Venezolana:
     * 1. Flor Reservada: Perico + Perica juntos (imbatible, permite también cantar envido).
     * 2. Flor con Pieza: 1 pieza (Perico o Perica) + 2 cartas del mismo palo (o 2 piezas).
     * 3. Flor regular: 3 cartas del mismo palo.
     */
    fun evaluateFlor(hand: List<SpanishCard>, vira: SpanishCard): FlorResult {
        if (hand.size < 3) return FlorResult(false, "", 0)
        val pieces = hand.filter { pieceType(it, vira) != PieceType.NONE }
        val nonPieces = hand.filter { pieceType(it, vira) == PieceType.NONE }

        if (pieces.size >= 2) {
            val bestRest = nonPieces.maxOfOrNull { it.envidoBaseValue } ?: 0
            return FlorResult(
                hasFlor = true,
                type = "Flor Reservada",
                points = 39 + bestRest,
                isReservada = true
            )
        }

        if (pieces.size == 1 && nonPieces.size == 2 && nonPieces[0].suit == nonPieces[1].suit) {
            val pieceVal = if (pieceType(pieces[0], vira) == PieceType.PERICO) 30 else 29
            val sumRest = nonPieces.sumOf { it.envidoBaseValue }
            return FlorResult(
                hasFlor = true,
                type = "Flor con ${pieces[0].let { pieceType(it, vira).label }}",
                points = pieceVal + sumRest
            )
        }

        val allSameSuit = hand.all { it.suit == hand[0].suit }
        if (allSameSuit) {
            return FlorResult(
                hasFlor = true,
                type = "Flor",
                points = 20 + hand.sumOf { it.envidoBaseValue }
            )
        }

        return FlorResult(false, "", 0)
    }

    /**
     * Evalúa el Envido en el Truco Venezolano:
     * - Perico aporta 30 puntos y combina con cualquier palo.
     * - Perica aporta 29 puntos y combina con cualquier palo.
     * - Dos cartas del mismo palo: valorA + valorB + 20 (figuras 10/11/12 valen 0).
     * - Sin pareja ni pieza: vale la carta más alta (0..7).
     */
    fun evaluateEnvido(hand: List<SpanishCard>, vira: SpanishCard): EnvidoResult {
        if (hand.isEmpty()) return EnvidoResult(0, "Sin cartas")
        val perico = hand.firstOrNull { pieceType(it, vira) == PieceType.PERICO }
        val perica = hand.firstOrNull { pieceType(it, vira) == PieceType.PERICA }

        if (perico != null && perica != null) {
            val other = hand.firstOrNull { it != perico && it != perica }
            val total = 39 + (other?.envidoBaseValue ?: 0)
            return EnvidoResult(total, "Flor Reservada (Perico + Perica = 39 + ${other?.envidoBaseValue ?: 0})")
        }

        if (perico != null) {
            val others = hand.filter { it != perico }
            val best = others.maxOfOrNull { it.envidoBaseValue } ?: 0
            return EnvidoResult(30 + best, "Perico (30) + carta más alta ($best)")
        }

        if (perica != null) {
            val others = hand.filter { it != perica }
            val best = others.maxOfOrNull { it.envidoBaseValue } ?: 0
            return EnvidoResult(29 + best, "Perica (29) + carta más alta ($best)")
        }

        val bySuit = hand.groupBy { it.suit }
        var bestPair = -1
        var bestExplain = ""
        for ((suit, cards) in bySuit) {
            if (cards.size >= 2) {
                val top2 = cards.sortedByDescending { it.envidoBaseValue }.take(2)
                val pts = 20 + top2[0].envidoBaseValue + top2[1].envidoBaseValue
                if (pts > bestPair) {
                    bestPair = pts
                    bestExplain = "2 de ${suit.displayName}: 20 + ${top2[0].envidoBaseValue} + ${top2[1].envidoBaseValue}"
                }
            }
        }
        if (bestPair >= 0) return EnvidoResult(bestPair, bestExplain)

        val highest = hand.maxBy { it.envidoBaseValue }
        return EnvidoResult(
            highest.envidoBaseValue,
            "Sin ligue: carta más alta (${highest.displayName} = ${highest.envidoBaseValue})"
        )
    }

    fun trucoPoints(level: Int, targetScore: Int): Int = when (level) {
        0 -> 1
        1 -> 3  // Truco
        2 -> 6  // Retruco
        3 -> 9  // Vale Nueve
        else -> targetScore // Vale el Juego / Partido
    }

    fun trucoDeclinePoints(level: Int): Int = when (level) {
        1 -> 1  // Truco no quiero
        2 -> 3  // Retruco no quiero
        3 -> 6  // Vale Nueve no quiero
        4 -> 9  // Vale Partido no quiero
        else -> 1
    }

    fun trucoCallLabel(level: Int): String = when (level) {
        1 -> "Truco (3)"
        2 -> "Retruco (6)"
        3 -> "Vale Nueve (9)"
        4 -> "Vale Juego"
        else -> "Mano simple (1)"
    }

    fun envidoAcceptPoints(callKey: String, scoreA: Int, scoreB: Int, targetScore: Int): Int = when (callKey) {
        "envido_doble" -> 4
        "falta_envido" -> faltaEnvidoPoints(scoreA, scoreB, targetScore)
        else -> 2
    }

    fun envidoDeclinePoints(callKey: String): Int = when (callKey) {
        "envido_doble" -> 2
        else -> 1
    }

    fun faltaEnvidoPoints(scoreA: Int, scoreB: Int, targetScore: Int): Int {
        val leader = maxOf(scoreA, scoreB)
        return (targetScore - leader).coerceAtLeast(1)
    }

    fun deal(playerCount: Int): Pair<List<List<SpanishCard>>, SpanishCard> {
        val deck = SpanishCard.fullDeck().shuffled()
        val hands = mutableListOf<List<SpanishCard>>()
        var cursor = 0
        repeat(playerCount) {
            hands.add(deck.subList(cursor, cursor + 3).toList())
            cursor += 3
        }
        val vira = deck[cursor]
        return hands to vira
    }

    fun resolveTrickWinner(
        played: List<Pair<String, SpanishCard>>,
        playerTeams: Map<String, String>,
        vira: SpanishCard
    ): String {
        if (played.isEmpty()) return "P"
        var maxPower = -1
        var winners = mutableSetOf<String>()
        for ((uid, card) in played) {
            val p = trucoPower(card, vira)
            val team = playerTeams[uid] ?: "A"
            if (p > maxPower) {
                maxPower = p
                winners = mutableSetOf(team)
            } else if (p == maxPower) {
                winners.add(team)
            }
        }
        return if (winners.size == 1) winners.first() else "P" // Parda
    }

    /**
     * Evalúa si una mano de 3 bazas ya tiene equipo ganador según reglas oficiales de pardas.
     */
    fun resolveHandWinner(trickWinners: List<String>, manoTeam: String): String? {
        if (trickWinners.isEmpty()) return null
        val aWins = trickWinners.count { it == "A" }
        val bWins = trickWinners.count { it == "B" }
        if (aWins >= 2) return "A"
        if (bWins >= 2) return "B"
        if (trickWinners.size == 2) {
            if (trickWinners[0] == "P" && trickWinners[1] != "P") return trickWinners[1]
            if (trickWinners[0] != "P" && trickWinners[1] == "P") return trickWinners[0]
        }
        if (trickWinners.size == 3) {
            return when {
                trickWinners[2] != "P" -> trickWinners[2]
                trickWinners[0] != "P" -> trickWinners[0]
                else -> manoTeam // Triple parda: gana el mano
            }
        }
        return null
    }
}

data class SenaItem(
    val cardTitle: String,
    val gesture: String,
    val powerNote: String
)

object TrucoRulesCatalog {
    val officialSenas = listOf(
        SenaItem("Perico (Caballo de la Vira)", "Levantar ambas cejas o mirar brevemente hacia arriba", "Carta #1 más alta · 30 en Envido"),
        SenaItem("Perica (Sota de la Vira)", "Guiñar un ojo o levantar la comisura del labio", "Carta #2 más alta · 29 en Envido"),
        SenaItem("As de Espadas (Espadilla)", "Mover la lengua hacia la derecha (boca cerrada)", "Carta #3 más alta"),
        SenaItem("As de Bastos (Bastillo)", "Mover la lengua hacia la izquierda (boca cerrada)", "Carta #4 más alta"),
        SenaItem("7 de Espadas", "Sacar la punta de la lengua hacia la derecha", "Carta #5"),
        SenaItem("7 de Oros", "Sacar la punta de la lengua hacia la izquierda", "Carta #6"),
        SenaItem("Treses (3)", "Morderse levemente el labio inferior", "Empatan entre sí"),
        SenaItem("Doses (2)", "Fruncir los labios o soplar suavemente", "Empatan entre sí"),
        SenaItem("Flor o Flor Reservada", "Inflar los cachetes o arrugar la nariz", "Aviso táctico para el compañero"),
        SenaItem("Ciego / Sin nada", "Cerrar ambos ojos un instante", "Irse al mazo o defender")
    )

    val quickChatChips = listOf(
        "¡Truco!",
        "¡Retruco!",
        "¡Vale Nueve!",
        "¡Vale Juego!",
        "¡Con flor!",
        "¡Envido!",
        "¡Envido y Envido!",
        "¡Falta Envido!",
        "¡Quiero!",
        "¡No quiero!",
        "¡Buena mano!"
    )

    val quickReactionChips = listOf(
        "¡Tira duro!",
        "¡Miedo no hay!",
        "¡Te cacé!",
        "¡Buena esa!",
        "¡Vamos!",
        "¡Cuidado Perico!",
        "¡Epa!",
        "¡Mala mía!",
        "¡A cobrar!",
        "¡Qué mano!"
    )

    data class QuickSena(
        val code: String,
        val title: String,
        val shortGesture: String,
        val iconTag: String
    )

    val quickSenas = listOf(
        QuickSena("perico", "Perico", "Levantó las cejas", "CEJAS"),
        QuickSena("perica", "Perica", "Guiñó un ojo", "GUIÑO"),
        QuickSena("espadilla", "As Espadas", "Lengua derecha", "E1"),
        QuickSena("bastillo", "As Bastos", "Lengua izquierda", "B1"),
        QuickSena("7_espadas", "7 Espadas", "Punta derecha", "E7"),
        QuickSena("7_oros", "7 Oros", "Punta izquierda", "O7"),
        QuickSena("tres", "Tengo 3", "Mordió el labio", "3"),
        QuickSena("dos", "Tengo 2", "Frunció labios", "2"),
        QuickSena("flor", "Con Flor", "Infló cachetes", "FLOR"),
        QuickSena("nada", "Sin nada", "Cerró los ojos", "CERO")
    )
}
