package com.example.bot.kotlin

import com.example.bot.core.FenConverter
import com.example.chess.BoardState
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import kotlin.random.Random

/**
 * Curated classical opening book keyed by 4-field position key (piece placement, turn, castling, ep).
 * Provides fast, natural, varied classical chess openings (Italian, Ruy Lopez, Sicilian, French,
 * Caro-Kann, Queen's Gambit, King's Indian, English, London).
 */
object OpeningBook {

    private val book: Map<String, List<Pair<String, Int>>> = mapOf(
        // Starting position
        "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq -" to listOf(
            "e2e4" to 40, "d2d4" to 35, "c2c4" to 15, "g1f3" to 10
        ),
        // After 1. e4
        "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq -" to listOf(
            "e7e5" to 35, "c7c5" to 35, "e7e6" to 15, "c7c6" to 15
        ),
        // After 1. e4 e5
        "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq -" to listOf(
            "g1f3" to 70, "f1c4" to 15, "b1c3" to 15
        ),
        // After 1. e4 e5 2. Nf3
        "rnbqkbnr/pppp1ppp/8/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq -" to listOf(
            "b8c6" to 75, "g8f6" to 25
        ),
        // After 1. e4 e5 2. Nf3 Nc6
        "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq -" to listOf(
            "f1b5" to 45, "f1c4" to 40, "d2d4" to 15
        ),
        // After 1. e4 e5 2. Nf3 Nc6 3. Bb5 (Ruy Lopez)
        "r1bqkbnr/pppp1ppp/2n5/1B2p3/4P3/5N2/PPPP1PPP/RNBQK2R b KQkq -" to listOf(
            "a7a6" to 65, "g8f6" to 35
        ),
        // After 1. e4 e5 2. Nf3 Nc6 3. Bc4 (Italian)
        "r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R b KQkq -" to listOf(
            "f8c5" to 55, "g8f6" to 45
        ),
        // After 1. e4 c5 (Sicilian)
        "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq -" to listOf(
            "g1f3" to 75, "b1c3" to 15, "c2c3" to 10
        ),
        // After 1. e4 c5 2. Nf3
        "rnbqkbnr/pp1ppppp/8/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq -" to listOf(
            "d7d6" to 40, "b8c6" to 35, "e7e6" to 25
        ),
        // After 1. e4 c5 2. Nf3 d6
        "rnbqkbnr/pp2pppp/3p4/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq -" to listOf(
            "d2d4" to 85, "f1b5" to 15
        ),
        // After 1. e4 e6 (French)
        "rnbqkbnr/pppp1ppp/4p3/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq -" to listOf(
            "d2d4" to 90, "d2d3" to 10
        ),
        // After 1. e4 e6 2. d4
        "rnbqkbnr/pppp1ppp/4p3/8/3PP3/8/PPP2PPP/RNBQKBNR b KQkq -" to listOf(
            "d7d5" to 100
        ),
        // After 1. e4 c6 (Caro-Kann)
        "rnbqkbnr/pp1ppppp/2p5/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq -" to listOf(
            "d2d4" to 85, "b1c3" to 15
        ),
        // After 1. e4 c6 2. d4
        "rnbqkbnr/pp1ppppp/2p5/8/3PP3/8/PPP2PPP/RNBQKBNR b KQkq -" to listOf(
            "d7d5" to 100
        ),
        // After 1. d4
        "rnbqkbnr/pppppppp/8/8/3P4/8/PPP1PPPP/RNBQKBNR b KQkq -" to listOf(
            "d7d5" to 45, "g8f6" to 45, "e7e6" to 10
        ),
        // After 1. d4 d5
        "rnbqkbnr/ppp1pppp/8/3p4/3P4/8/PPP1PPPP/RNBQKBNR w KQkq -" to listOf(
            "c2c4" to 65, "g1f3" to 20, "c1f4" to 15
        ),
        // After 1. d4 d5 2. c4 (Queen's Gambit)
        "rnbqkbnr/ppp1pppp/8/3p4/2PP4/8/PP2PPPP/RNBQKBNR b KQkq -" to listOf(
            "e7e6" to 50, "c7c6" to 35, "d5c4" to 15
        ),
        // After 1. d4 Nf6
        "rnbqkb1r/pppppppp/5n2/8/3P4/8/PPP1PPPP/RNBQKBNR w KQkq -" to listOf(
            "c2c4" to 65, "g1f3" to 20, "c1f4" to 15
        ),
        // After 1. d4 Nf6 2. c4
        "rnbqkb1r/pppppppp/5n2/8/2PP4/8/PP2PPPP/RNBQKBNR b KQkq -" to listOf(
            "e7e6" to 45, "g7g6" to 40, "c7c5" to 15
        ),
        // After 1. c4 (English)
        "rnbqkbnr/pppppppp/8/8/2P5/8/PP1PPPPP/RNBQKBNR b KQkq -" to listOf(
            "e7e5" to 45, "g8f6" to 35, "c7c5" to 20
        ),
        // After 1. Nf3
        "rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq -" to listOf(
            "d7d5" to 45, "g8f6" to 40, "c7c5" to 15
        )
    )

    fun pickMove(state: BoardState, random: Random = Random.Default): ChessMove? {
        val key = ChessEngine.positionKey(state)
        val entries = book[key] ?: return null
        val totalWeight = entries.sumOf { it.second }
        if (totalWeight <= 0) return null

        var roll = random.nextInt(totalWeight)
        for ((uci, weight) in entries) {
            roll -= weight
            if (roll < 0) {
                return FenConverter.uciToLegalMove(state, uci)
            }
        }
        return FenConverter.uciToLegalMove(state, entries.first().first)
    }
}
