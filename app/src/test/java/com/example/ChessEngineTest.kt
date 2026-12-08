package com.example

import com.example.chess.BoardState
import com.example.chess.ChessEngine
import com.example.chess.ChessPiece
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

    @Test
    fun initialPositionHasTwentyLegalMoves() {
        val state = ChessEngine.initialState()
        assertEquals(20, ChessEngine.allLegalMoves(state).size)
        assertEquals(PieceColor.WHITE, state.turn)
    }

    @Test
    fun foolsMateEndsInCheckmateForBlack() {
        var state = ChessEngine.initialState()
        // 1. f3 e5 2. g4 Qh4#
        state = ChessEngine.applyMove(state, Square(6, 5), Square(5, 5))!! // f3
        state = ChessEngine.applyMove(state, Square(1, 4), Square(3, 4))!! // e5
        state = ChessEngine.applyMove(state, Square(6, 6), Square(4, 6))!! // g4
        state = ChessEngine.applyMove(state, Square(0, 3), Square(4, 7))!! // Qh4#

        assertEquals(GameStatus.Checkmate(PieceColor.BLACK), state.status)
        assertEquals("Qh4#", state.history.last().notation)
    }

    @Test
    fun enPassantCaptureWorksCorrectly() {
        var state = ChessEngine.initialState()
        state = ChessEngine.applyMove(state, Square(6, 4), Square(4, 4))!! // e4
        state = ChessEngine.applyMove(state, Square(1, 0), Square(2, 0))!! // a6
        state = ChessEngine.applyMove(state, Square(4, 4), Square(3, 4))!! // e5
        state = ChessEngine.applyMove(state, Square(1, 3), Square(3, 3))!! // d5
        assertEquals(Square(2, 3), state.enPassantTarget)

        state = ChessEngine.applyMove(state, Square(3, 4), Square(2, 3))!! // exd6 e.p.
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), state.pieceAt(2, 3))
        assertNull(state.pieceAt(3, 3)) // captured black pawn removed
    }

    @Test
    fun kingsideCastlingMovesKingAndRook() {
        var state = ChessEngine.initialState()
        state = ChessEngine.applyMove(state, Square(6, 4), Square(4, 4))!! // e4
        state = ChessEngine.applyMove(state, Square(1, 4), Square(3, 4))!! // e5
        state = ChessEngine.applyMove(state, Square(7, 6), Square(5, 5))!! // Nf3
        state = ChessEngine.applyMove(state, Square(0, 1), Square(2, 2))!! // Nc6
        state = ChessEngine.applyMove(state, Square(7, 5), Square(4, 2))!! // Bc4
        state = ChessEngine.applyMove(state, Square(0, 6), Square(2, 5))!! // Nf6
        state = ChessEngine.applyMove(state, Square(7, 4), Square(7, 6))!! // O-O

        assertEquals(ChessPiece(PieceType.KING, PieceColor.WHITE), state.pieceAt(7, 6))
        assertEquals(ChessPiece(PieceType.ROOK, PieceColor.WHITE), state.pieceAt(7, 5))
        assertNull(state.pieceAt(7, 7))
        assertEquals("O-O", state.history.last().notation)
    }

    @Test
    fun pawnPromotionToQueenWorks() {
        val board = MutableList<ChessPiece?>(64) { null }
        board[0 * 8 + 7] = ChessPiece(PieceType.KING, PieceColor.BLACK)
        board[7 * 8 + 4] = ChessPiece(PieceType.KING, PieceColor.WHITE)
        board[1 * 8 + 0] = ChessPiece(PieceType.PAWN, PieceColor.WHITE)

        val state = BoardState(board = board, turn = PieceColor.WHITE)
        assertTrue(ChessEngine.needsPromotion(state, Square(1, 0), Square(0, 0)))

        val next = ChessEngine.applyMove(state, Square(1, 0), Square(0, 0), PieceType.QUEEN)
        assertNotNull(next)
        assertEquals(ChessPiece(PieceType.QUEEN, PieceColor.WHITE), next!!.pieceAt(0, 0))
    }

    @Test
    fun stalemateDetectedCorrectly() {
        val board = MutableList<ChessPiece?>(64) { null }
        board[0 * 8 + 7] = ChessPiece(PieceType.KING, PieceColor.BLACK) // h8
        board[1 * 8 + 5] = ChessPiece(PieceType.QUEEN, PieceColor.WHITE) // f7
        board[2 * 8 + 6] = ChessPiece(PieceType.KING, PieceColor.WHITE) // g6
        // White moves Queen from f7 to g6? No, g6 has white king. Move queen f7->f6 or start with Black to move where h8 is stalemated!
        // Let's put Queen on f7 (7,5? no 1,5) and White King on g6 (2,6): wait, f7 attacks g8, g7, h7, f8 -> h8 IS in check? No, f7 is (1,5), h8 is (0,7), not same diag/rank/file!
        // Wait: (1,5) attacks (0,6) g8, (1,6) g7, (1,7) h7! So Black King on h8 (0,7) has NO legal move (g8, g7, h7 all attacked) and is NOT in check!
        // Let's move Queen from e7 (1,4) to f7 (1,5) to trigger stalemate check!
        board[1 * 8 + 5] = null
        board[1 * 8 + 4] = ChessPiece(PieceType.QUEEN, PieceColor.WHITE)

        val state = BoardState(board = board, turn = PieceColor.WHITE)
        val next = ChessEngine.applyMove(state, Square(1, 4), Square(1, 5))!!
        assertEquals(GameStatus.Stalemate, next.status)
    }

    @Test
    fun threatenedSquaresDetectsAttackedPieces() {
        var state = ChessEngine.initialState()
        // 1. e4 d5 -> White pawn on e4 (4,4) is attacked by Black pawn on d5 (3,3)
        state = ChessEngine.applyMove(state, Square(6, 4), Square(4, 4))!!
        state = ChessEngine.applyMove(state, Square(1, 3), Square(3, 3))!!

        val whiteThreats = ChessEngine.threatenedSquares(state, PieceColor.WHITE)
        assertTrue(Square(4, 4) in whiteThreats)

        val blackThreats = ChessEngine.threatenedSquares(state, PieceColor.BLACK)
        assertTrue(Square(3, 3) in blackThreats)
    }
}
