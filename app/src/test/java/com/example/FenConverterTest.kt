package com.example

import com.example.bot.core.FenConverter
import com.example.chess.ChessEngine
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FenConverterTest {

    @Test
    fun initialStateProducesStandardStartingFen() {
        val state = ChessEngine.initialState()
        assertEquals(
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
            FenConverter.toFen(state)
        )
    }

    @Test
    fun fenRoundtripPreservesPiecesTurnCastlingEnPassantAndClocks() {
        val originalFen = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 3 12"
        val parsed = FenConverter.fromFen(originalFen)
        assertEquals(originalFen, FenConverter.toFen(parsed))
        assertEquals(PieceColor.WHITE, parsed.turn)
        assertTrue(parsed.castlingRights.whiteKingSide)
        assertTrue(parsed.castlingRights.whiteQueenSide)
        assertTrue(parsed.castlingRights.blackKingSide)
        assertTrue(parsed.castlingRights.blackQueenSide)
        assertEquals(3, parsed.halfMoveClock)
        assertEquals(12, parsed.fullMoveNumber)
    }

    @Test
    fun fenRoundtripPreservesEnPassantSquare() {
        val fen = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1"
        val parsed = FenConverter.fromFen(fen)
        assertEquals(fen, FenConverter.toFen(parsed))
        assertEquals(Square(5, 4), parsed.enPassantTarget)
    }

    @Test
    fun uciConversionSupportsStandardCastlingAndPromotionMoves() {
        val start = ChessEngine.initialState()
        val e2e4 = FenConverter.uciToLegalMove(start, "e2e4")
        assertNotNull(e2e4)
        assertEquals("e2e4", FenConverter.moveToUci(e2e4!!))

        val castlingState = FenConverter.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val castleKingSide = FenConverter.uciToLegalMove(castlingState, "e1g1")
        assertNotNull(castleKingSide)
        assertTrue(castleKingSide!!.isCastleKingSide)
        assertEquals("e1g1", FenConverter.moveToUci(castleKingSide))

        val promoState = FenConverter.fromFen("7k/4P3/8/8/8/8/8/4K3 w - - 0 1")
        val promoKnight = FenConverter.uciToLegalMove(promoState, "e7e8n")
        assertNotNull(promoKnight)
        assertEquals(PieceType.KNIGHT, promoKnight!!.promotion)
        assertEquals("e7e8n", FenConverter.moveToUci(promoKnight))
    }

    @Test
    fun threefoldRepetitionTriggersDraw() {
        var state = ChessEngine.initialState()
        val sequence = listOf(
            "g1f3", "g8f6",
            "f3g1", "f6g8",
            "g1f3", "g8f6",
            "f3g1", "f6g8"
        )
        for (uci in sequence) {
            val move = FenConverter.uciToLegalMove(state, uci)
            assertNotNull("Expected legal move $uci", move)
            state = ChessEngine.applyMove(state, move!!.from, move.to, move.promotion)!!
        }
        assertEquals(GameStatus.DrawThreefoldRepetition, state.status)
    }
}
