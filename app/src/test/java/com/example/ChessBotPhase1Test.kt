package com.example

import com.example.bot.adaptive.AdaptiveMoveResponsePolicy
import com.example.bot.adaptive.BotDifficultyMode
import com.example.bot.adaptive.MoveQualityEvaluator
import com.example.bot.core.BotEngineId
import com.example.bot.core.BotEngineRegistry
import com.example.bot.core.BotMoveRequest
import com.example.bot.core.EngineResourceProfile
import com.example.bot.core.FenConverter
import com.example.bot.kotlin.FastBoard
import com.example.bot.kotlin.KotlinSearchEngine
import com.example.chess.ChessEngine
import com.example.chess.GameStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChessBotPhase1Test {

    private fun countFastBoardLegalMoves(board: FastBoard): Int {
        val buf = IntArray(256)
        val count = board.generatePseudoLegalMoves(buf, capturesOnly = false)
        var legal = 0
        for (i in 0 until count) {
            if (board.makeMove(buf[i])) {
                legal++
                board.unmakeMove(buf[i])
            }
        }
        return legal
    }

    @Test
    fun fastBoardLegalMoveCountMatchesChessEngineAcrossPositions() {
        val fens = listOf(
            // Starting position -> 20 legal moves
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1" to 20,
            // Kiwipete stress position (castling, pins, captures, promotions) -> 48 legal moves
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1" to 48,
            // En passant + check evasion position
            "rnbqkbnr/ppp1p1pp/8/3pPp2/8/8/PPPP1PPP/RNBQKBNR w KQkq f6 0 3" to 31
        )
        val fastBoard = FastBoard()
        for ((fen, expected) in fens) {
            val state = FenConverter.fromFen(fen)
            val engineMoves = ChessEngine.allLegalMoves(state).size
            fastBoard.loadFromBoardState(state)
            val fastMoves = countFastBoardLegalMoves(fastBoard)
            assertEquals("ChessEngine count mismatch for $fen", expected, engineMoves)
            assertEquals("FastBoard count mismatch for $fen", expected, fastMoves)
        }
    }

    @Test
    fun fastBoardMakeAndUnmakeRestoresExactSquaresAndZobristHash() {
        val kiwipete = FenConverter.fromFen(
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"
        )
        val board = FastBoard()
        board.loadFromBoardState(kiwipete)

        val initialSquares = board.squares.copyOf()
        val initialHash = board.zobristHash
        val initialCastling = board.castlingRights
        val initialEp = board.epSquare
        val initialTurn = board.whiteToMove

        val moves = IntArray(256)
        val count = board.generatePseudoLegalMoves(moves, capturesOnly = false)
        for (i in 0 until count) {
            val move = moves[i]
            if (board.makeMove(move)) {
                board.unmakeMove(move)
            }
            assertArrayEquals("Board squares corrupted after move $i", initialSquares, board.squares)
            assertEquals("Zobrist hash corrupted after move $i", initialHash, board.zobristHash)
            assertEquals("Castling rights corrupted after move $i", initialCastling, board.castlingRights)
            assertEquals("EP square corrupted after move $i", initialEp, board.epSquare)
            assertEquals("Turn corrupted after move $i", initialTurn, board.whiteToMove)
        }
    }

    @Test
    fun kotlinEngineFindsMateInOne() = runBlocking {
        val state = FenConverter.fromFen("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1")
        val engine = KotlinSearchEngine(Random(42))
        val profile = AdaptiveMoveResponsePolicy.profileForTier(10, EngineResourceProfile.EFFICIENT_STRENGTH)
        val result = engine.findBestMove(BotMoveRequest(state, profile))
        assertNotNull(result)
        assertEquals("d1d8", result!!.selectedMoveUci)
        val after = ChessEngine.applyMove(state, result.selectedMove.from, result.selectedMove.to, result.selectedMove.promotion)!!
        assertTrue(after.status is GameStatus.Checkmate)
    }

    @Test
    fun kotlinEngineFindsForcedMateInTwo() = runBlocking {
        // 1. Ra8 Rxa8 2. Re8#
        val state = FenConverter.fromFen("r5k1/5ppp/8/8/8/8/5PPP/R3R1K1 w - - 0 1")
        val engine = KotlinSearchEngine(Random(42))
        val profile = AdaptiveMoveResponsePolicy.profileForTier(10, EngineResourceProfile.MAXIMUM_STRENGTH)
        val result = engine.findBestMove(BotMoveRequest(state, profile))
        assertNotNull(result)
        assertEquals("a1a8", result!!.selectedMoveUci)
    }

    @Test
    fun kotlinEngineCapturesUndefendedQueen() = runBlocking {
        val state = FenConverter.fromFen("4k3/8/8/3q4/8/8/3R4/4K3 w - - 0 1")
        val engine = KotlinSearchEngine(Random(42))
        val profile = AdaptiveMoveResponsePolicy.profileForTier(9, EngineResourceProfile.EFFICIENT_STRENGTH)
        val result = engine.findBestMove(BotMoveRequest(state, profile))
        assertNotNull(result)
        assertEquals("d2d5", result!!.selectedMoveUci)
    }

    @Test
    fun kotlinEngineUsesOpeningBookAndRespectsTimeBudget() = runBlocking {
        val startState = ChessEngine.initialState()
        val engine = KotlinSearchEngine(Random(7))
        val bookProfile = AdaptiveMoveResponsePolicy.profileForTier(8, EngineResourceProfile.EFFICIENT_STRENGTH)
        val bookResult = engine.findBestMove(BotMoveRequest(startState, bookProfile))
        assertNotNull(bookResult)
        assertTrue(bookResult!!.fromOpeningBook)

        // Non-book midgame position search completes cleanly with searched nodes
        val midgame = FenConverter.fromFen(
            "r2q1rk1/ppp2ppp/2npbn2/2b1p3/2B1P3/2NP1N2/PPP2PPP/R1BQ1RK1 w - - 2 8"
        )
        val searchProfile = AdaptiveMoveResponsePolicy.profileForTier(7, EngineResourceProfile.EFFICIENT_STRENGTH)
            .copy(useOpeningBook = false, maxThinkTimeMs = 450L)
        val searchResult = engine.findBestMove(BotMoveRequest(midgame, searchProfile))
        assertNotNull(searchResult)
        assertFalse(searchResult!!.fromOpeningBook)
        assertTrue(searchResult.nodesSearched > 0L)
        assertTrue("Search exceeded reasonable budget: ${searchResult.elapsedMs}ms", searchResult.elapsedMs < 1500L)
    }

    @Test
    fun moveQualityEvaluatorScoresMovesAccuratelyFrom1To10() = runBlocking {
        // Pure deterministic thresholds
        assertEquals(10, MoveQualityEvaluator.scoreFromEvaluations(120, 120, playedIsBest = true))
        assertEquals(9, MoveQualityEvaluator.scoreFromEvaluations(120, 100, playedIsBest = false))
        assertEquals(6, MoveQualityEvaluator.scoreFromEvaluations(120, 20, playedIsBest = false))
        assertEquals(3, MoveQualityEvaluator.scoreFromEvaluations(120, -180, playedIsBest = false))
        assertEquals(1, MoveQualityEvaluator.scoreFromEvaluations(120, -500, playedIsBest = false))
        assertEquals(1, MoveQualityEvaluator.scoreFromEvaluations(50, -89_000, playedIsBest = false))

        // Live checkmate move -> 10/10
        val mateState = FenConverter.fromFen("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1")
        val mateMove = FenConverter.uciToLegalMove(mateState, "d1d8")!!
        val afterMate = ChessEngine.applyMove(mateState, mateMove.from, mateMove.to, mateMove.promotion)!!
        val engine = KotlinSearchEngine(Random(1))
        val mateAssessment = MoveQualityEvaluator.evaluatePlayerMove(
            engine = engine,
            stateBeforeMove = mateState,
            stateAfterMove = afterMate,
            playedMove = mateMove,
            playedNotation = "Rd8#"
        )
        assertEquals(10, mateAssessment.score1To10)

        // Hanging queen blunder -> <= 2/10
        val queenState = FenConverter.fromFen("4k3/8/3p4/8/4Q3/8/8/4K3 w - - 0 1")
        val blunderMove = FenConverter.uciToLegalMove(queenState, "e4e5")!! // e5 is captured by d6 pawn
        val afterBlunder = ChessEngine.applyMove(queenState, blunderMove.from, blunderMove.to, blunderMove.promotion)!!
        val blunderAssessment = MoveQualityEvaluator.evaluatePlayerMove(
            engine = engine,
            stateBeforeMove = queenState,
            stateAfterMove = afterBlunder,
            playedMove = blunderMove,
            playedNotation = "Qe5"
        )
        assertTrue("Expected blunder score <= 2, got ${blunderAssessment.score1To10}", blunderAssessment.score1To10 <= 2)
    }

    @Test
    fun adaptivePolicyMirrorsLastPlayerMoveAndScalesResourceProfiles() {
        // Adaptive mode mirrors ONLY last player move score (1..10), defaults to 5 on null
        assertEquals(5, AdaptiveMoveResponsePolicy.resolveTierForNextReply(BotDifficultyMode.ADAPTIVE, fixedTier = 9, lastPlayerMoveScore = null))
        for (score in 1..10) {
            assertEquals(
                score,
                AdaptiveMoveResponsePolicy.resolveTierForNextReply(BotDifficultyMode.ADAPTIVE, fixedTier = 1, lastPlayerMoveScore = score)
            )
        }
        // Fixed mode ignores lastPlayerMoveScore
        assertEquals(8, AdaptiveMoveResponsePolicy.resolveTierForNextReply(BotDifficultyMode.FIXED, fixedTier = 8, lastPlayerMoveScore = 2))

        // Efficient vs Maximum Strength profile scaling
        val eff10 = AdaptiveMoveResponsePolicy.profileForTier(10, EngineResourceProfile.EFFICIENT_STRENGTH)
        val max10 = AdaptiveMoveResponsePolicy.profileForTier(10, EngineResourceProfile.MAXIMUM_STRENGTH)
        assertTrue(max10.maxDepth > eff10.maxDepth)
        assertTrue(max10.maxThinkTimeMs > eff10.maxThinkTimeMs)
        assertEquals(0, eff10.evalNoiseCp)
        assertEquals(0, max10.evalNoiseCp)

        // Forward-compatible Stockfish 17 NativeEngineOptions
        val effNative = AdaptiveMoveResponsePolicy.nativeOptionsFor(EngineResourceProfile.EFFICIENT_STRENGTH, availableCores = 8)
        val maxNative = AdaptiveMoveResponsePolicy.nativeOptionsFor(EngineResourceProfile.MAXIMUM_STRENGTH, availableCores = 8)
        assertFalse(effNative.limitStrength)
        assertFalse(maxNative.limitStrength)
        assertNull(effNative.uciElo)
        assertNull(maxNative.uciElo)
        assertTrue(maxNative.threads > effNative.threads)
        assertTrue(maxNative.hashMb > effNative.hashMb)

        // Elo delta behavior
        val winDelta = AdaptiveMoveResponsePolicy.calculateEloDelta(1200, 1400, actualScore = 1.0, gamesPlayed = 5)
        val lossDelta = AdaptiveMoveResponsePolicy.calculateEloDelta(1200, 1200, actualScore = 0.0, gamesPlayed = 5)
        assertTrue(winDelta > 0)
        assertTrue(lossDelta < 0)
    }

    @Test
    fun engineRegistryProvidesKotlinAndFallsBackFromStockfishInPhase1() {
        val registry = BotEngineRegistry()
        assertTrue(registry.isEngineAvailable(BotEngineId.KOTLIN_CUSTOM))
        assertFalse(registry.isEngineAvailable(BotEngineId.STOCKFISH_JNI))

        val kotlinResolved = registry.resolveEngine(BotEngineId.KOTLIN_CUSTOM)
        assertFalse(kotlinResolved.fellBackToKotlin)
        assertEquals(BotEngineId.KOTLIN_CUSTOM, kotlinResolved.engine.engineId)

        val sfFallback = registry.resolveEngine(BotEngineId.STOCKFISH_JNI)
        assertTrue(sfFallback.fellBackToKotlin)
        assertEquals(BotEngineId.KOTLIN_CUSTOM, sfFallback.engine.engineId)
    }
}
