package com.example.bot.core

import com.example.chess.BoardState
import com.example.chess.CastlingRights
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.ChessPiece
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square

object FenConverter {

    fun toFen(state: BoardState): String {
        val sb = StringBuilder(90)
        for (row in 0..7) {
            var empty = 0
            for (col in 0..7) {
                val p = state.board[row * 8 + col]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    val c = when (p.type) {
                        PieceType.PAWN -> 'p'
                        PieceType.KNIGHT -> 'n'
                        PieceType.BISHOP -> 'b'
                        PieceType.ROOK -> 'r'
                        PieceType.QUEEN -> 'q'
                        PieceType.KING -> 'k'
                    }
                    sb.append(if (p.color == PieceColor.WHITE) c.uppercaseChar() else c)
                }
            }
            if (empty > 0) sb.append(empty)
            if (row < 7) sb.append('/')
        }

        sb.append(' ').append(if (state.turn == PieceColor.WHITE) 'w' else 'b').append(' ')

        val cr = state.castlingRights
        val castlingStart = sb.length
        if (cr.whiteKingSide) sb.append('K')
        if (cr.whiteQueenSide) sb.append('Q')
        if (cr.blackKingSide) sb.append('k')
        if (cr.blackQueenSide) sb.append('q')
        if (sb.length == castlingStart) sb.append('-')

        sb.append(' ')
        sb.append(state.enPassantTarget?.toAlgebraic() ?: "-")
        sb.append(' ').append(state.halfMoveClock)
        sb.append(' ').append(state.fullMoveNumber)
        return sb.toString()
    }

    fun fromFen(fen: String): BoardState {
        val parts = fen.trim().split(Regex("\\s+"))
        require(parts.size >= 4) { "Invalid FEN: $fen" }

        val ranks = parts[0].split('/')
        require(ranks.size == 8) { "Invalid FEN ranks: $fen" }

        val board = MutableList<ChessPiece?>(64) { null }
        for (row in 0..7) {
            var col = 0
            for (ch in ranks[row]) {
                if (ch.isDigit()) {
                    col += ch.digitToInt()
                } else {
                    val color = if (ch.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                    val type = when (ch.lowercaseChar()) {
                        'p' -> PieceType.PAWN
                        'n' -> PieceType.KNIGHT
                        'b' -> PieceType.BISHOP
                        'r' -> PieceType.ROOK
                        'q' -> PieceType.QUEEN
                        'k' -> PieceType.KING
                        else -> error("Invalid FEN piece char: $ch")
                    }
                    require(col in 0..7) { "FEN rank overflow at row $row" }
                    board[row * 8 + col] = ChessPiece(type, color)
                    col++
                }
            }
            require(col == 8) { "FEN rank underflow at row $row" }
        }

        val turn = if (parts[1] == "b") PieceColor.BLACK else PieceColor.WHITE
        val castlingPart = parts[2]
        val castling = CastlingRights(
            whiteKingSide = 'K' in castlingPart,
            whiteQueenSide = 'Q' in castlingPart,
            blackKingSide = 'k' in castlingPart,
            blackQueenSide = 'q' in castlingPart
        )
        val epTarget = parseSquare(parts[3])
        val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
        val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1

        val baseState = BoardState(
            board = board,
            turn = turn,
            castlingRights = castling,
            enPassantTarget = epTarget,
            halfMoveClock = halfMove,
            fullMoveNumber = fullMove
        )
        val inCheck = ChessEngine.isKingInCheck(board, turn)
        val hasMoves = ChessEngine.allLegalMoves(baseState).isNotEmpty()
        val status = when {
            inCheck && !hasMoves -> GameStatus.Checkmate(turn.opposite)
            !inCheck && !hasMoves -> GameStatus.Stalemate
            inCheck -> GameStatus.Check
            else -> GameStatus.Active
        }
        val key = ChessEngine.positionKey(baseState)
        return baseState.copy(
            status = status,
            kingInCheckSquare = if (inCheck) ChessEngine.findKing(board, turn) else null,
            positionCounts = mapOf(key to 1)
        )
    }

    fun moveToUci(move: ChessMove): String {
        val promo = when (move.promotion) {
            PieceType.QUEEN -> "q"
            PieceType.ROOK -> "r"
            PieceType.BISHOP -> "b"
            PieceType.KNIGHT -> "n"
            else -> ""
        }
        return move.from.toAlgebraic() + move.to.toAlgebraic() + promo
    }

    fun uciToLegalMove(state: BoardState, uci: String): ChessMove? {
        val clean = uci.trim().lowercase()
        if (clean.length < 4) return null
        val from = parseSquare(clean.substring(0, 2)) ?: return null
        val to = parseSquare(clean.substring(2, 4)) ?: return null
        val promo = if (clean.length >= 5) {
            when (clean[4]) {
                'q' -> PieceType.QUEEN
                'r' -> PieceType.ROOK
                'b' -> PieceType.BISHOP
                'n' -> PieceType.KNIGHT
                else -> null
            }
        } else null

        return ChessEngine.legalMovesForSquare(state, from).firstOrNull { candidate ->
            candidate.to == to && (candidate.promotion == null || candidate.promotion == (promo ?: PieceType.QUEEN))
        }
    }

    fun parseSquare(algebraic: String): Square? {
        if (algebraic == "-" || algebraic.length != 2) return null
        val col = algebraic[0] - 'a'
        val rank = algebraic[1].digitToIntOrNull() ?: return null
        val row = 8 - rank
        val sq = Square(row, col)
        return if (sq.isValid) sq else null
    }
}
