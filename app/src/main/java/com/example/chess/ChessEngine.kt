package com.example.chess

import kotlin.math.abs

object ChessEngine {

    private val KNIGHT_OFFSETS = listOf(
        -2 to -1, -2 to 1, -1 to -2, -1 to 2,
        1 to -2, 1 to 2, 2 to -1, 2 to 1
    )

    private val BISHOP_DIRECTIONS = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
    private val ROOK_DIRECTIONS = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
    private val KING_OFFSETS = listOf(
        -1 to -1, -1 to 0, -1 to 1,
        0 to -1,           0 to 1,
        1 to -1,  1 to 0,  1 to 1
    )

    fun initialState(): BoardState {
        val board = MutableList<ChessPiece?>(64) { null }
        val backRank = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        )
        for (col in 0..7) {
            board[0 * 8 + col] = ChessPiece(backRank[col], PieceColor.BLACK)
            board[1 * 8 + col] = ChessPiece(PieceType.PAWN, PieceColor.BLACK)
            board[6 * 8 + col] = ChessPiece(PieceType.PAWN, PieceColor.WHITE)
            board[7 * 8 + col] = ChessPiece(backRank[col], PieceColor.WHITE)
        }
        val initial = BoardState(board = board)
        val key = positionKey(initial)
        return initial.copy(positionCounts = mapOf(key to 1))
    }

    /**
     * Full FIDE repetition key including:
     * 1) Piece placement across all 64 squares
     * 2) Side to move
     * 3) Castling rights (KQkq)
     * 4) Effective en passant square (only if a legal en passant capture actually exists)
     */
    fun positionKey(state: BoardState): String {
        val sb = StringBuilder(80)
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
                    val base = when (p.type) {
                        PieceType.PAWN -> 'p'
                        PieceType.KNIGHT -> 'n'
                        PieceType.BISHOP -> 'b'
                        PieceType.ROOK -> 'r'
                        PieceType.QUEEN -> 'q'
                        PieceType.KING -> 'k'
                    }
                    sb.append(if (p.color == PieceColor.WHITE) base.uppercaseChar() else base)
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
        val effectiveEp = effectiveEnPassantSquare(state)
        sb.append(effectiveEp?.toAlgebraic() ?: "-")
        return sb.toString()
    }

    private fun effectiveEnPassantSquare(state: BoardState): Square? {
        val ep = state.enPassantTarget ?: return null
        val mover = state.turn
        val pawnRow = if (mover == PieceColor.WHITE) ep.row + 1 else ep.row - 1
        if (pawnRow !in 0..7) return null
        for (dc in listOf(-1, 1)) {
            val c = ep.col + dc
            if (c !in 0..7) continue
            val candidateSq = Square(pawnRow, c)
            val p = state.pieceAt(candidateSq)
            if (p != null && p.color == mover && p.type == PieceType.PAWN) {
                val epMove = ChessMove(from = candidateSq, to = ep, isEnPassant = true)
                val nextBoard = simulateBoardAfterMove(state.board, epMove, p)
                if (!isKingInCheck(nextBoard, mover)) {
                    return ep
                }
            }
        }
        return null
    }

    fun legalMovesForSquare(state: BoardState, square: Square): List<ChessMove> {
        if (state.status.isGameOver) return emptyList()
        val piece = state.pieceAt(square) ?: return emptyList()
        if (piece.color != state.turn) return emptyList()

        return pseudoLegalMovesForSquare(state, square, piece).filter { move ->
            val nextBoard = simulateBoardAfterMove(state.board, move, piece)
            !isKingInCheck(nextBoard, piece.color)
        }
    }

    fun allLegalMoves(state: BoardState): List<ChessMove> {
        if (state.status.isGameOver) return emptyList()
        val result = mutableListOf<ChessMove>()
        for (idx in 0 until 64) {
            val piece = state.board[idx]
            if (piece != null && piece.color == state.turn) {
                val sq = Square.fromIndex(idx)
                result.addAll(legalMovesForSquare(state, sq))
            }
        }
        return result
    }

    fun needsPromotion(state: BoardState, from: Square, to: Square): Boolean {
        val piece = state.pieceAt(from) ?: return false
        if (piece.type != PieceType.PAWN) return false
        val promotionRow = if (piece.color == PieceColor.WHITE) 0 else 7
        if (to.row != promotionRow) return false
        return legalMovesForSquare(state, from).any { it.to == to }
    }

    fun applyMove(
        state: BoardState,
        from: Square,
        to: Square,
        promotion: PieceType? = null
    ): BoardState? {
        if (state.status.isGameOver) return null
        val piece = state.pieceAt(from) ?: return null
        if (piece.color != state.turn) return null

        val legalMoves = legalMovesForSquare(state, from)
        val matchedMove = legalMoves.firstOrNull { candidate ->
            candidate.to == to && (candidate.promotion == null || candidate.promotion == (promotion ?: PieceType.QUEEN))
        } ?: return null

        val actualMove = if (matchedMove.promotion != null && promotion != null) {
            matchedMove.copy(promotion = promotion)
        } else {
            matchedMove
        }

        val capturedPiece = if (actualMove.isEnPassant) {
            val capturedRow = if (piece.color == PieceColor.WHITE) to.row + 1 else to.row - 1
            state.pieceAt(capturedRow, to.col)
        } else {
            state.pieceAt(to)
        }

        val nextBoard = simulateBoardAfterMove(state.board, actualMove, piece)
        val nextCastling = updateCastlingRights(state.castlingRights, piece, actualMove, capturedPiece)
        val nextEnPassant = if (piece.type == PieceType.PAWN && abs(to.row - from.row) == 2) {
            Square((from.row + to.row) / 2, from.col)
        } else {
            null
        }

        val nextHalfMoveClock = if (piece.type == PieceType.PAWN || capturedPiece != null) {
            0
        } else {
            state.halfMoveClock + 1
        }
        val nextFullMoveNumber = if (piece.color == PieceColor.BLACK) {
            state.fullMoveNumber + 1
        } else {
            state.fullMoveNumber
        }

        val nextTurn = state.turn.opposite
        val capturedByWhite = if (capturedPiece != null && piece.color == PieceColor.WHITE) {
            (state.capturedByWhite + capturedPiece.type).sortedByDescending { it.materialValue }
        } else {
            state.capturedByWhite
        }
        val capturedByBlack = if (capturedPiece != null && piece.color == PieceColor.BLACK) {
            (state.capturedByBlack + capturedPiece.type).sortedByDescending { it.materialValue }
        } else {
            state.capturedByBlack
        }

        val tentativeState = BoardState(
            board = nextBoard,
            turn = nextTurn,
            castlingRights = nextCastling,
            enPassantTarget = nextEnPassant,
            halfMoveClock = nextHalfMoveClock,
            fullMoveNumber = nextFullMoveNumber,
            status = GameStatus.Active,
            lastMove = actualMove,
            capturedByWhite = capturedByWhite,
            capturedByBlack = capturedByBlack,
            previousState = state
        )

        val nextPositionKey = positionKey(tentativeState)
        val baseCounts = if (state.positionCounts.isEmpty()) {
            mapOf(positionKey(state) to 1)
        } else {
            state.positionCounts
        }
        val nextCount = (baseCounts[nextPositionKey] ?: 0) + 1
        val updatedPositionCounts = baseCounts + (nextPositionKey to nextCount)

        val opponentInCheck = isKingInCheck(nextBoard, nextTurn)
        val opponentHasMoves = hasAnyLegalMove(tentativeState)
        val finalStatus: GameStatus = when {
            opponentInCheck && !opponentHasMoves -> GameStatus.Checkmate(winner = piece.color)
            !opponentInCheck && !opponentHasMoves -> GameStatus.Stalemate
            isInsufficientMaterial(nextBoard) -> GameStatus.DrawInsufficientMaterial
            nextCount >= 3 -> GameStatus.DrawThreefoldRepetition
            nextHalfMoveClock >= 100 -> GameStatus.DrawFiftyMove
            opponentInCheck -> GameStatus.Check
            else -> GameStatus.Active
        }

        val kingCheckSq = if (finalStatus is GameStatus.Check || finalStatus is GameStatus.Checkmate) {
            findKing(nextBoard, nextTurn)
        } else {
            null
        }

        val notation = buildAlgebraicNotation(
            prevState = state,
            move = actualMove,
            piece = piece,
            capturedPiece = capturedPiece,
            resultingStatus = finalStatus
        )
        val record = MoveRecord(
            move = actualMove,
            movedPiece = piece,
            capturedPiece = capturedPiece,
            notation = notation,
            moveNumber = state.fullMoveNumber
        )

        return tentativeState.copy(
            status = finalStatus,
            history = state.history + record,
            kingInCheckSquare = kingCheckSq,
            positionCounts = updatedPositionCounts
        )
    }

    private fun hasAnyLegalMove(state: BoardState): Boolean {
        for (idx in 0 until 64) {
            val piece = state.board[idx]
            if (piece != null && piece.color == state.turn) {
                if (legalMovesForSquare(state, Square.fromIndex(idx)).isNotEmpty()) {
                    return true
                }
            }
        }
        return false
    }

    private fun pseudoLegalMovesForSquare(
        state: BoardState,
        from: Square,
        piece: ChessPiece
    ): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        when (piece.type) {
            PieceType.PAWN -> addPawnMoves(state, from, piece.color, moves)
            PieceType.KNIGHT -> addJumpMoves(state, from, piece.color, KNIGHT_OFFSETS, moves)
            PieceType.BISHOP -> addSlidingMoves(state, from, piece.color, BISHOP_DIRECTIONS, moves)
            PieceType.ROOK -> addSlidingMoves(state, from, piece.color, ROOK_DIRECTIONS, moves)
            PieceType.QUEEN -> {
                addSlidingMoves(state, from, piece.color, BISHOP_DIRECTIONS, moves)
                addSlidingMoves(state, from, piece.color, ROOK_DIRECTIONS, moves)
            }
            PieceType.KING -> {
                addJumpMoves(state, from, piece.color, KING_OFFSETS, moves)
                addCastlingMoves(state, from, piece.color, moves)
            }
        }
        return moves
    }

    private fun addPawnMoves(
        state: BoardState,
        from: Square,
        color: PieceColor,
        out: MutableList<ChessMove>
    ) {
        val dir = if (color == PieceColor.WHITE) -1 else 1
        val startRow = if (color == PieceColor.WHITE) 6 else 1
        val promoRow = if (color == PieceColor.WHITE) 0 else 7

        val oneStep = Square(from.row + dir, from.col)
        if (oneStep.isValid && state.pieceAt(oneStep) == null) {
            addPawnDestination(from, oneStep, promoRow, out)
            val twoStep = Square(from.row + dir * 2, from.col)
            if (from.row == startRow && state.pieceAt(twoStep) == null) {
                out.add(ChessMove(from, twoStep))
            }
        }

        for (dc in listOf(-1, 1)) {
            val diag = Square(from.row + dir, from.col + dc)
            if (!diag.isValid) continue
            val targetPiece = state.pieceAt(diag)
            if (targetPiece != null && targetPiece.color != color) {
                addPawnDestination(from, diag, promoRow, out)
            } else if (state.enPassantTarget == diag) {
                out.add(ChessMove(from, diag, isEnPassant = true))
            }
        }
    }

    private fun addPawnDestination(
        from: Square,
        to: Square,
        promoRow: Int,
        out: MutableList<ChessMove>
    ) {
        if (to.row == promoRow) {
            for (promo in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                out.add(ChessMove(from, to, promotion = promo))
            }
        } else {
            out.add(ChessMove(from, to))
        }
    }

    private fun addJumpMoves(
        state: BoardState,
        from: Square,
        color: PieceColor,
        offsets: List<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        for ((dr, dc) in offsets) {
            val to = Square(from.row + dr, from.col + dc)
            if (!to.isValid) continue
            val target = state.pieceAt(to)
            if (target == null || target.color != color) {
                out.add(ChessMove(from, to))
            }
        }
    }

    private fun addSlidingMoves(
        state: BoardState,
        from: Square,
        color: PieceColor,
        directions: List<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        for ((dr, dc) in directions) {
            var r = from.row + dr
            var c = from.col + dc
            while (r in 0..7 && c in 0..7) {
                val to = Square(r, c)
                val target = state.pieceAt(to)
                if (target == null) {
                    out.add(ChessMove(from, to))
                } else {
                    if (target.color != color) {
                        out.add(ChessMove(from, to))
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
    }

    private fun addCastlingMoves(
        state: BoardState,
        from: Square,
        color: PieceColor,
        out: MutableList<ChessMove>
    ) {
        val homeRow = if (color == PieceColor.WHITE) 7 else 0
        if (from != Square(homeRow, 4)) return
        if (isSquareAttacked(state.board, from, color.opposite)) return

        val canKingSide = if (color == PieceColor.WHITE) {
            state.castlingRights.whiteKingSide
        } else {
            state.castlingRights.blackKingSide
        }
        if (canKingSide) {
            val rook = state.pieceAt(homeRow, 7)
            val fSq = Square(homeRow, 5)
            val gSq = Square(homeRow, 6)
            if (rook?.type == PieceType.ROOK && rook.color == color &&
                state.pieceAt(fSq) == null && state.pieceAt(gSq) == null &&
                !isSquareAttacked(state.board, fSq, color.opposite) &&
                !isSquareAttacked(state.board, gSq, color.opposite)
            ) {
                out.add(ChessMove(from, gSq, isCastleKingSide = true))
            }
        }

        val canQueenSide = if (color == PieceColor.WHITE) {
            state.castlingRights.whiteQueenSide
        } else {
            state.castlingRights.blackQueenSide
        }
        if (canQueenSide) {
            val rook = state.pieceAt(homeRow, 0)
            val bSq = Square(homeRow, 1)
            val cSq = Square(homeRow, 2)
            val dSq = Square(homeRow, 3)
            if (rook?.type == PieceType.ROOK && rook.color == color &&
                state.pieceAt(bSq) == null && state.pieceAt(cSq) == null && state.pieceAt(dSq) == null &&
                !isSquareAttacked(state.board, dSq, color.opposite) &&
                !isSquareAttacked(state.board, cSq, color.opposite)
            ) {
                out.add(ChessMove(from, cSq, isCastleQueenSide = true))
            }
        }
    }

    private fun simulateBoardAfterMove(
        board: List<ChessPiece?>,
        move: ChessMove,
        piece: ChessPiece
    ): List<ChessPiece?> {
        val next = board.toMutableList()
        next[move.from.index] = null

        if (move.isEnPassant) {
            val capturedRow = if (piece.color == PieceColor.WHITE) move.to.row + 1 else move.to.row - 1
            next[capturedRow * 8 + move.to.col] = null
        }

        val placedPiece = if (move.promotion != null) {
            ChessPiece(move.promotion, piece.color)
        } else {
            piece
        }
        next[move.to.index] = placedPiece

        if (move.isCastleKingSide) {
            val row = move.from.row
            next[row * 8 + 5] = next[row * 8 + 7]
            next[row * 8 + 7] = null
        } else if (move.isCastleQueenSide) {
            val row = move.from.row
            next[row * 8 + 3] = next[row * 8 + 0]
            next[row * 8 + 0] = null
        }

        return next
    }

    private fun updateCastlingRights(
        rights: CastlingRights,
        piece: ChessPiece,
        move: ChessMove,
        captured: ChessPiece?
    ): CastlingRights {
        var wk = rights.whiteKingSide
        var wq = rights.whiteQueenSide
        var bk = rights.blackKingSide
        var bq = rights.blackQueenSide

        if (piece.type == PieceType.KING) {
            if (piece.color == PieceColor.WHITE) {
                wk = false; wq = false
            } else {
                bk = false; bq = false
            }
        }
        if (piece.type == PieceType.ROOK) {
            if (move.from == Square(7, 7)) wk = false
            if (move.from == Square(7, 0)) wq = false
            if (move.from == Square(0, 7)) bk = false
            if (move.from == Square(0, 0)) bq = false
        }
        if (captured?.type == PieceType.ROOK) {
            if (move.to == Square(7, 7)) wk = false
            if (move.to == Square(7, 0)) wq = false
            if (move.to == Square(0, 7)) bk = false
            if (move.to == Square(0, 0)) bq = false
        }
        return CastlingRights(wk, wq, bk, bq)
    }

    fun findKing(board: List<ChessPiece?>, color: PieceColor): Square? {
        for (idx in 0 until 64) {
            val p = board[idx]
            if (p != null && p.type == PieceType.KING && p.color == color) {
                return Square.fromIndex(idx)
            }
        }
        return null
    }

    fun isKingInCheck(board: List<ChessPiece?>, color: PieceColor): Boolean {
        val kingSq = findKing(board, color) ?: return false
        return isSquareAttacked(board, kingSq, color.opposite)
    }

    /**
     * Returns all squares occupied by [color] that are currently attacked by the opponent.
     */
    fun threatenedSquares(state: BoardState, color: PieceColor): Set<Square> {
        val threatened = mutableSetOf<Square>()
        val attacker = color.opposite
        for (idx in 0 until 64) {
            val piece = state.board[idx]
            if (piece != null && piece.color == color) {
                val sq = Square.fromIndex(idx)
                if (isSquareAttacked(state.board, sq, attacker)) {
                    threatened.add(sq)
                }
            }
        }
        return threatened
    }

    fun isSquareAttacked(board: List<ChessPiece?>, target: Square, byColor: PieceColor): Boolean {
        // Pawn attacks
        val pawnSourceRow = if (byColor == PieceColor.WHITE) target.row + 1 else target.row - 1
        if (pawnSourceRow in 0..7) {
            for (dc in listOf(-1, 1)) {
                val c = target.col + dc
                if (c in 0..7) {
                    val p = board[pawnSourceRow * 8 + c]
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        for ((dr, dc) in KNIGHT_OFFSETS) {
            val r = target.row + dr
            val c = target.col + dc
            if (r in 0..7 && c in 0..7) {
                val p = board[r * 8 + c]
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for ((dr, dc) in KING_OFFSETS) {
            val r = target.row + dr
            val c = target.col + dc
            if (r in 0..7 && c in 0..7) {
                val p = board[r * 8 + c]
                if (p != null && p.color == byColor && p.type == PieceType.KING) return true
            }
        }

        // Diagonal sliders (Bishop / Queen)
        for ((dr, dc) in BISHOP_DIRECTIONS) {
            var r = target.row + dr
            var c = target.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r * 8 + c]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }

        // Orthogonal sliders (Rook / Queen)
        for ((dr, dc) in ROOK_DIRECTIONS) {
            var r = target.row + dr
            var c = target.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r * 8 + c]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }

        return false
    }

    private fun isInsufficientMaterial(board: List<ChessPiece?>): Boolean {
        val nonKings = mutableListOf<Pair<Square, ChessPiece>>()
        for (idx in 0 until 64) {
            val p = board[idx]
            if (p != null && p.type != PieceType.KING) {
                nonKings.add(Square.fromIndex(idx) to p)
            }
        }
        if (nonKings.isEmpty()) return true // K vs K
        if (nonKings.size == 1) {
            val type = nonKings[0].second.type
            return type == PieceType.KNIGHT || type == PieceType.BISHOP // K+N vs K or K+B vs K
        }
        if (nonKings.size == 2) {
            val (sq1, p1) = nonKings[0]
            val (sq2, p2) = nonKings[1]
            // K+B vs K+B on same color squares
            if (p1.type == PieceType.BISHOP && p2.type == PieceType.BISHOP && p1.color != p2.color) {
                val sq1Color = (sq1.row + sq1.col) % 2
                val sq2Color = (sq2.row + sq2.col) % 2
                return sq1Color == sq2Color
            }
        }
        return false
    }

    private fun buildAlgebraicNotation(
        prevState: BoardState,
        move: ChessMove,
        piece: ChessPiece,
        capturedPiece: ChessPiece?,
        resultingStatus: GameStatus
    ): String {
        val suffix = when (resultingStatus) {
            is GameStatus.Checkmate -> "#"
            is GameStatus.Check -> "+"
            else -> ""
        }
        if (move.isCastleKingSide) return "O-O$suffix"
        if (move.isCastleQueenSide) return "O-O-O$suffix"

        val sb = StringBuilder()
        val isCapture = capturedPiece != null || move.isEnPassant

        if (piece.type == PieceType.PAWN) {
            if (isCapture) {
                sb.append(('a'.code + move.from.col).toChar())
                sb.append('x')
            }
            sb.append(move.to.toAlgebraic())
            if (move.promotion != null) {
                sb.append('=').append(move.promotion.algebraicLetter)
            }
        } else {
            sb.append(piece.type.algebraicLetter)
            // Disambiguation if another identical piece can reach move.to
            val others = mutableListOf<Square>()
            for (idx in 0 until 64) {
                val sq = Square.fromIndex(idx)
                if (sq == move.from) continue
                val otherPiece = prevState.board[idx]
                if (otherPiece == piece) {
                    if (legalMovesForSquare(prevState, sq).any { it.to == move.to }) {
                        others.add(sq)
                    }
                }
            }
            if (others.isNotEmpty()) {
                val sameFile = others.any { it.col == move.from.col }
                val sameRank = others.any { it.row == move.from.row }
                if (!sameFile) {
                    sb.append(('a'.code + move.from.col).toChar())
                } else if (!sameRank) {
                    sb.append(8 - move.from.row)
                } else {
                    sb.append(move.from.toAlgebraic())
                }
            }
            if (isCapture) sb.append('x')
            sb.append(move.to.toAlgebraic())
        }

        sb.append(suffix)
        return sb.toString()
    }
}
