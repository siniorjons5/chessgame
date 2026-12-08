package com.example.chess

enum class PieceColor {
    WHITE,
    BLACK;

    val opposite: PieceColor
        get() = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val materialValue: Int, val algebraicLetter: String) {
    PAWN(1, ""),
    KNIGHT(3, "N"),
    BISHOP(3, "B"),
    ROOK(5, "R"),
    QUEEN(9, "Q"),
    KING(0, "K")
}

data class ChessPiece(
    val type: PieceType,
    val color: PieceColor
)

/**
 * Row 0 = Rank 8 (Black back rank), Row 7 = Rank 1 (White back rank).
 * Col 0 = File a, Col 7 = File h.
 */
data class Square(val row: Int, val col: Int) {
    val isValid: Boolean
        get() = row in 0..7 && col in 0..7

    val index: Int
        get() = row * 8 + col

    fun toAlgebraic(): String {
        val fileChar = ('a'.code + col).toChar()
        val rankNum = 8 - row
        return "$fileChar$rankNum"
    }

    companion object {
        fun fromIndex(index: Int): Square = Square(index / 8, index % 8)
    }
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false
)

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
)

data class MoveRecord(
    val move: ChessMove,
    val movedPiece: ChessPiece,
    val capturedPiece: ChessPiece?,
    val notation: String,
    val moveNumber: Int
)

sealed class GameStatus {
    data object Active : GameStatus()
    data object Check : GameStatus()
    data class Checkmate(val winner: PieceColor) : GameStatus()
    data object Stalemate : GameStatus()
    data object DrawInsufficientMaterial : GameStatus()
    data object DrawFiftyMove : GameStatus()
    data object DrawThreefoldRepetition : GameStatus()
    data object DrawByAgreement : GameStatus()
    data class Resigned(val winner: PieceColor) : GameStatus()
    data class Timeout(val winner: PieceColor) : GameStatus()

    val isGameOver: Boolean
        get() = this !is Active && this !is Check
}

data class BoardState(
    val board: List<ChessPiece?>,
    val turn: PieceColor = PieceColor.WHITE,
    val castlingRights: CastlingRights = CastlingRights(),
    val enPassantTarget: Square? = null,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1,
    val status: GameStatus = GameStatus.Active,
    val lastMove: ChessMove? = null,
    val history: List<MoveRecord> = emptyList(),
    val capturedByWhite: List<PieceType> = emptyList(),
    val capturedByBlack: List<PieceType> = emptyList(),
    val kingInCheckSquare: Square? = null,
    val previousState: BoardState? = null,
    val positionCounts: Map<String, Int> = emptyMap()
) {
    fun pieceAt(square: Square): ChessPiece? =
        if (square.isValid) board[square.index] else null

    fun pieceAt(row: Int, col: Int): ChessPiece? =
        if (row in 0..7 && col in 0..7) board[row * 8 + col] else null

    /**
     * Positive means White is ahead in material; negative means Black is ahead.
     */
    fun materialBalance(): Int {
        var score = 0
        for (piece in board) {
            if (piece != null) {
                score += if (piece.color == PieceColor.WHITE) piece.type.materialValue else -piece.type.materialValue
            }
        }
        return score
    }
}
