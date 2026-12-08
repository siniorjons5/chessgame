package com.example.bot.kotlin

import com.example.chess.BoardState
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square

/**
 * High-speed mutable board representation (`IntArray(64)`) with Zobrist hashing and Make/Unmake
 * designed for zero-allocation Negamax/Alpha-Beta tree search in Pure Kotlin.
 *
 * Piece encoding:
 *   0 = EMPTY
 *   White: 1=PAWN, 2=KNIGHT, 3=BISHOP, 4=ROOK, 5=QUEEN, 6=KING
 *   Black: 9=PAWN, 10=KNIGHT, 11=BISHOP, 12=ROOK, 13=QUEEN, 14=KING
 *   (bit 3 = 8 indicates BLACK; lower 3 bits = piece type 1..6)
 */
class FastBoard {
    val squares = IntArray(64)
    var whiteToMove: Boolean = true
    var castlingRights: Int = 0 // bit0=WK, bit1=WQ, bit2=BK, bit3=BQ
    var epSquare: Int = -1
    var halfMoveClock: Int = 0
    var whiteKingSq: Int = 60
    var blackKingSq: Int = 4
    var zobristHash: Long = 0L

    private val undoCaptured = IntArray(MAX_PLY)
    private val undoCastling = IntArray(MAX_PLY)
    private val undoEp = IntArray(MAX_PLY)
    private val undoHalfMove = IntArray(MAX_PLY)
    private val undoHash = LongArray(MAX_PLY)
    private val undoWhiteKing = IntArray(MAX_PLY)
    private val undoBlackKing = IntArray(MAX_PLY)
    var ply: Int = 0
        private set

    fun loadFromBoardState(state: BoardState) {
        squares.fill(EMPTY)
        for (idx in 0 until 64) {
            val p = state.board[idx] ?: continue
            val code = encodePiece(p.type, p.color)
            squares[idx] = code
            if (p.type == PieceType.KING) {
                if (p.color == PieceColor.WHITE) whiteKingSq = idx else blackKingSq = idx
            }
        }
        whiteToMove = state.turn == PieceColor.WHITE
        var cr = 0
        if (state.castlingRights.whiteKingSide) cr = cr or CASTLE_WK
        if (state.castlingRights.whiteQueenSide) cr = cr or CASTLE_WQ
        if (state.castlingRights.blackKingSide) cr = cr or CASTLE_BK
        if (state.castlingRights.blackQueenSide) cr = cr or CASTLE_BQ
        castlingRights = cr
        epSquare = state.enPassantTarget?.index ?: -1
        halfMoveClock = state.halfMoveClock
        ply = 0
        zobristHash = computeFullHash()
    }

    fun hasNonPawnMaterial(isWhite: Boolean): Boolean {
        val colorBit = if (isWhite) 0 else BLACK_BIT
        for (i in 0 until 64) {
            val p = squares[i]
            if (p != EMPTY && (p and BLACK_BIT) == colorBit) {
                val type = p and TYPE_MASK
                if (type in KNIGHT..QUEEN) return true
            }
        }
        return false
    }

    fun makeNullMove() {
        undoCaptured[ply] = EMPTY
        undoCastling[ply] = castlingRights
        undoEp[ply] = epSquare
        undoHalfMove[ply] = halfMoveClock
        undoHash[ply] = zobristHash
        undoWhiteKing[ply] = whiteKingSq
        undoBlackKing[ply] = blackKingSq
        ply++

        if (epSquare != -1) {
            zobristHash = zobristHash xor Zobrist.epFile[epSquare and 7]
            epSquare = -1
        }
        whiteToMove = !whiteToMove
        zobristHash = zobristHash xor Zobrist.sideToMove
    }

    fun unmakeNullMove() {
        ply--
        whiteToMove = !whiteToMove
        castlingRights = undoCastling[ply]
        epSquare = undoEp[ply]
        halfMoveClock = undoHalfMove[ply]
        zobristHash = undoHash[ply]
        whiteKingSq = undoWhiteKing[ply]
        blackKingSq = undoBlackKing[ply]
    }

    fun makeMove(move: Int): Boolean {
        val from = moveFrom(move)
        val to = moveTo(move)
        val promo = movePromo(move)
        val flag = moveFlag(move)
        val movingPiece = squares[from]
        val capturedPiece = if (flag == FLAG_EN_PASSANT) {
            val capSq = if (whiteToMove) to + 8 else to - 8
            squares[capSq]
        } else {
            squares[to]
        }

        undoCaptured[ply] = capturedPiece
        undoCastling[ply] = castlingRights
        undoEp[ply] = epSquare
        undoHalfMove[ply] = halfMoveClock
        undoHash[ply] = zobristHash
        undoWhiteKing[ply] = whiteKingSq
        undoBlackKing[ply] = blackKingSq
        ply++

        var h = zobristHash
        if (epSquare != -1) {
            h = h xor Zobrist.epFile[epSquare and 7]
        }
        h = h xor Zobrist.castling[castlingRights]

        // Remove moving piece from origin
        squares[from] = EMPTY
        h = h xor Zobrist.pieceSq[pieceZobristIdx(movingPiece)][from]

        // Remove captured piece
        if (flag == FLAG_EN_PASSANT) {
            val capSq = if (whiteToMove) to + 8 else to - 8
            squares[capSq] = EMPTY
            h = h xor Zobrist.pieceSq[pieceZobristIdx(capturedPiece)][capSq]
        } else if (capturedPiece != EMPTY) {
            h = h xor Zobrist.pieceSq[pieceZobristIdx(capturedPiece)][to]
        }

        // Place moved or promoted piece
        val placed = if (promo != 0) {
            if (whiteToMove) promo else (promo or BLACK_BIT)
        } else {
            movingPiece
        }
        squares[to] = placed
        h = h xor Zobrist.pieceSq[pieceZobristIdx(placed)][to]

        val pieceType = movingPiece and TYPE_MASK
        if (pieceType == KING) {
            if (whiteToMove) whiteKingSq = to else blackKingSq = to
        }

        // Handle Castling rook shift
        if (flag == FLAG_CASTLE_KS) {
            val rookFrom = from + 3
            val rookTo = from + 1
            val rook = squares[rookFrom]
            squares[rookFrom] = EMPTY
            squares[rookTo] = rook
            h = h xor Zobrist.pieceSq[pieceZobristIdx(rook)][rookFrom]
            h = h xor Zobrist.pieceSq[pieceZobristIdx(rook)][rookTo]
        } else if (flag == FLAG_CASTLE_QS) {
            val rookFrom = from - 4
            val rookTo = from - 1
            val rook = squares[rookFrom]
            squares[rookFrom] = EMPTY
            squares[rookTo] = rook
            h = h xor Zobrist.pieceSq[pieceZobristIdx(rook)][rookFrom]
            h = h xor Zobrist.pieceSq[pieceZobristIdx(rook)][rookTo]
        }

        // Update castling rights
        castlingRights = castlingRights and CASTLE_MASK[from] and CASTLE_MASK[to]
        h = h xor Zobrist.castling[castlingRights]

        // Update en passant square
        epSquare = if (pieceType == PAWN && kotlin.math.abs(to - from) == 16) {
            (from + to) ushr 1
        } else {
            -1
        }
        if (epSquare != -1) {
            h = h xor Zobrist.epFile[epSquare and 7]
        }

        halfMoveClock = if (pieceType == PAWN || capturedPiece != EMPTY) 0 else halfMoveClock + 1

        val moverWasWhite = whiteToMove
        whiteToMove = !whiteToMove
        h = h xor Zobrist.sideToMove
        zobristHash = h

        // Verify mover's own king is not left in check
        val myKingSq = if (moverWasWhite) whiteKingSq else blackKingSq
        if (isSquareAttacked(myKingSq, byWhite = !moverWasWhite)) {
            unmakeMove(move)
            return false
        }
        return true
    }

    fun unmakeMove(move: Int) {
        ply--
        whiteToMove = !whiteToMove
        val from = moveFrom(move)
        val to = moveTo(move)
        val promo = movePromo(move)
        val flag = moveFlag(move)

        val captured = undoCaptured[ply]
        castlingRights = undoCastling[ply]
        epSquare = undoEp[ply]
        halfMoveClock = undoHalfMove[ply]
        zobristHash = undoHash[ply]
        whiteKingSq = undoWhiteKing[ply]
        blackKingSq = undoBlackKing[ply]

        val movedPiece = if (promo != 0) {
            if (whiteToMove) PAWN else (PAWN or BLACK_BIT)
        } else {
            squares[to]
        }

        squares[from] = movedPiece

        if (flag == FLAG_EN_PASSANT) {
            squares[to] = EMPTY
            val capSq = if (whiteToMove) to + 8 else to - 8
            squares[capSq] = captured
        } else {
            squares[to] = captured
        }

        if (flag == FLAG_CASTLE_KS) {
            val rookFrom = from + 3
            val rookTo = from + 1
            squares[rookFrom] = squares[rookTo]
            squares[rookTo] = EMPTY
        } else if (flag == FLAG_CASTLE_QS) {
            val rookFrom = from - 4
            val rookTo = from - 1
            squares[rookFrom] = squares[rookTo]
            squares[rookTo] = EMPTY
        }
    }

    fun isInCheck(isWhite: Boolean): Boolean {
        val kingSq = if (isWhite) whiteKingSq else blackKingSq
        return isSquareAttacked(kingSq, byWhite = !isWhite)
    }

    fun isSquareAttacked(sq: Int, byWhite: Boolean): Boolean {
        val r = sq ushr 3
        val c = sq and 7
        val enemyBit = if (byWhite) 0 else BLACK_BIT

        // Pawn attacks
        val pawnRow = if (byWhite) r + 1 else r - 1
        if (pawnRow in 0..7) {
            val enemyPawn = PAWN or enemyBit
            if (c > 0 && squares[(pawnRow shl 3) or (c - 1)] == enemyPawn) return true
            if (c < 7 && squares[(pawnRow shl 3) or (c + 1)] == enemyPawn) return true
        }

        // Knight attacks
        val enemyKnight = KNIGHT or enemyBit
        for (i in 0 until 8) {
            val nr = r + KNIGHT_DR[i]
            val nc = c + KNIGHT_DC[i]
            if (nr in 0..7 && nc in 0..7 && squares[(nr shl 3) or nc] == enemyKnight) return true
        }

        // King attacks
        val enemyKing = KING or enemyBit
        for (i in 0 until 8) {
            val kr = r + KING_DR[i]
            val kc = c + KING_DC[i]
            if (kr in 0..7 && kc in 0..7 && squares[(kr shl 3) or kc] == enemyKing) return true
        }

        // Diagonal sliders (Bishop / Queen)
        val enemyBishop = BISHOP or enemyBit
        val enemyQueen = QUEEN or enemyBit
        for (d in 0 until 4) {
            var nr = r + BISHOP_DR[d]
            var nc = c + BISHOP_DC[d]
            while (nr in 0..7 && nc in 0..7) {
                val p = squares[(nr shl 3) or nc]
                if (p != EMPTY) {
                    if (p == enemyBishop || p == enemyQueen) return true
                    break
                }
                nr += BISHOP_DR[d]
                nc += BISHOP_DC[d]
            }
        }

        // Orthogonal sliders (Rook / Queen)
        val enemyRook = ROOK or enemyBit
        for (d in 0 until 4) {
            var nr = r + ROOK_DR[d]
            var nc = c + ROOK_DC[d]
            while (nr in 0..7 && nc in 0..7) {
                val p = squares[(nr shl 3) or nc]
                if (p != EMPTY) {
                    if (p == enemyRook || p == enemyQueen) return true
                    break
                }
                nr += ROOK_DR[d]
                nc += ROOK_DC[d]
            }
        }

        return false
    }

    /**
     * Generates pseudo-legal moves into [out] starting at index 0. Returns move count.
     * When [capturesOnly] is true, emits only captures and queen promotions (for Quiescence search).
     */
    fun generatePseudoLegalMoves(out: IntArray, capturesOnly: Boolean = false): Int {
        var count = 0
        val myBit = if (whiteToMove) 0 else BLACK_BIT

        for (sq in 0 until 64) {
            val p = squares[sq]
            if (p == EMPTY || (p and BLACK_BIT) != myBit) continue

            val r = sq ushr 3
            val c = sq and 7
            when (p and TYPE_MASK) {
                PAWN -> {
                    val dir = if (whiteToMove) -1 else 1
                    val startRow = if (whiteToMove) 6 else 1
                    val promoRow = if (whiteToMove) 0 else 7
                    val nr = r + dir
                    if (nr in 0..7) {
                        val oneSq = (nr shl 3) or c
                        if (squares[oneSq] == EMPTY) {
                            if (nr == promoRow) {
                                out[count++] = packMove(sq, oneSq, QUEEN, 0)
                                if (!capturesOnly) {
                                    out[count++] = packMove(sq, oneSq, ROOK, 0)
                                    out[count++] = packMove(sq, oneSq, BISHOP, 0)
                                    out[count++] = packMove(sq, oneSq, KNIGHT, 0)
                                }
                            } else if (!capturesOnly) {
                                out[count++] = packMove(sq, oneSq, 0, 0)
                                if (r == startRow) {
                                    val twoSq = ((r + dir * 2) shl 3) or c
                                    if (squares[twoSq] == EMPTY) {
                                        out[count++] = packMove(sq, twoSq, 0, 0)
                                    }
                                }
                            }
                        }

                        // Diagonal captures & en passant
                        for (dc in -1..1 step 2) {
                            val nc = c + dc
                            if (nc !in 0..7) continue
                            val diagSq = (nr shl 3) or nc
                            val target = squares[diagSq]
                            if (target != EMPTY && (target and BLACK_BIT) != myBit) {
                                if (nr == promoRow) {
                                    out[count++] = packMove(sq, diagSq, QUEEN, 0)
                                    if (!capturesOnly) {
                                        out[count++] = packMove(sq, diagSq, ROOK, 0)
                                        out[count++] = packMove(sq, diagSq, BISHOP, 0)
                                        out[count++] = packMove(sq, diagSq, KNIGHT, 0)
                                    }
                                } else {
                                    out[count++] = packMove(sq, diagSq, 0, 0)
                                }
                            } else if (diagSq == epSquare) {
                                out[count++] = packMove(sq, diagSq, 0, FLAG_EN_PASSANT)
                            }
                        }
                    }
                }

                KNIGHT -> {
                    for (i in 0 until 8) {
                        val nr = r + KNIGHT_DR[i]
                        val nc = c + KNIGHT_DC[i]
                        if (nr !in 0..7 || nc !in 0..7) continue
                        val to = (nr shl 3) or nc
                        val target = squares[to]
                        if (target == EMPTY) {
                            if (!capturesOnly) out[count++] = packMove(sq, to, 0, 0)
                        } else if ((target and BLACK_BIT) != myBit) {
                            out[count++] = packMove(sq, to, 0, 0)
                        }
                    }
                }

                BISHOP -> {
                    count = addSliders(sq, r, c, myBit, BISHOP_DR, BISHOP_DC, capturesOnly, out, count)
                }

                ROOK -> {
                    count = addSliders(sq, r, c, myBit, ROOK_DR, ROOK_DC, capturesOnly, out, count)
                }

                QUEEN -> {
                    count = addSliders(sq, r, c, myBit, BISHOP_DR, BISHOP_DC, capturesOnly, out, count)
                    count = addSliders(sq, r, c, myBit, ROOK_DR, ROOK_DC, capturesOnly, out, count)
                }

                KING -> {
                    for (i in 0 until 8) {
                        val nr = r + KING_DR[i]
                        val nc = c + KING_DC[i]
                        if (nr !in 0..7 || nc !in 0..7) continue
                        val to = (nr shl 3) or nc
                        val target = squares[to]
                        if (target == EMPTY) {
                            if (!capturesOnly) out[count++] = packMove(sq, to, 0, 0)
                        } else if ((target and BLACK_BIT) != myBit) {
                            out[count++] = packMove(sq, to, 0, 0)
                        }
                    }

                    if (!capturesOnly) {
                        if (whiteToMove && sq == 60 && !isSquareAttacked(60, byWhite = false)) {
                            if ((castlingRights and CASTLE_WK) != 0 &&
                                squares[61] == EMPTY && squares[62] == EMPTY &&
                                squares[63] == ROOK &&
                                !isSquareAttacked(61, byWhite = false) &&
                                !isSquareAttacked(62, byWhite = false)
                            ) {
                                out[count++] = packMove(60, 62, 0, FLAG_CASTLE_KS)
                            }
                            if ((castlingRights and CASTLE_WQ) != 0 &&
                                squares[59] == EMPTY && squares[58] == EMPTY && squares[57] == EMPTY &&
                                squares[56] == ROOK &&
                                !isSquareAttacked(59, byWhite = false) &&
                                !isSquareAttacked(58, byWhite = false)
                            ) {
                                out[count++] = packMove(60, 58, 0, FLAG_CASTLE_QS)
                            }
                        } else if (!whiteToMove && sq == 4 && !isSquareAttacked(4, byWhite = true)) {
                            val blackRook = ROOK or BLACK_BIT
                            if ((castlingRights and CASTLE_BK) != 0 &&
                                squares[5] == EMPTY && squares[6] == EMPTY &&
                                squares[7] == blackRook &&
                                !isSquareAttacked(5, byWhite = true) &&
                                !isSquareAttacked(6, byWhite = true)
                            ) {
                                out[count++] = packMove(4, 6, 0, FLAG_CASTLE_KS)
                            }
                            if ((castlingRights and CASTLE_BQ) != 0 &&
                                squares[3] == EMPTY && squares[2] == EMPTY && squares[1] == EMPTY &&
                                squares[0] == blackRook &&
                                !isSquareAttacked(3, byWhite = true) &&
                                !isSquareAttacked(2, byWhite = true)
                            ) {
                                out[count++] = packMove(4, 2, 0, FLAG_CASTLE_QS)
                            }
                        }
                    }
                }
            }
        }
        return count
    }

    private fun addSliders(
        from: Int,
        r: Int,
        c: Int,
        myBit: Int,
        drArr: IntArray,
        dcArr: IntArray,
        capturesOnly: Boolean,
        out: IntArray,
        startCount: Int
    ): Int {
        var count = startCount
        for (d in 0 until 4) {
            var nr = r + drArr[d]
            var nc = c + dcArr[d]
            while (nr in 0..7 && nc in 0..7) {
                val to = (nr shl 3) or nc
                val target = squares[to]
                if (target == EMPTY) {
                    if (!capturesOnly) out[count++] = packMove(from, to, 0, 0)
                } else {
                    if ((target and BLACK_BIT) != myBit) {
                        out[count++] = packMove(from, to, 0, 0)
                    }
                    break
                }
                nr += drArr[d]
                nc += dcArr[d]
            }
        }
        return count
    }

    fun isInsufficientMaterial(): Boolean {
        var minorCount = 0
        var lastBishopSq = -1
        var lastBishopWhite = false
        for (i in 0 until 64) {
            val p = squares[i]
            if (p == EMPTY) continue
            val type = p and TYPE_MASK
            if (type == KING) continue
            if (type == PAWN || type == ROOK || type == QUEEN) return false
            minorCount++
            if (minorCount > 2) return false
            if (type == BISHOP) {
                val isW = (p and BLACK_BIT) == 0
                if (minorCount == 2) {
                    if (lastBishopSq != -1 && lastBishopWhite != isW) {
                        val c1 = ((lastBishopSq ushr 3) + (lastBishopSq and 7)) and 1
                        val c2 = ((i ushr 3) + (i and 7)) and 1
                        return c1 == c2
                    }
                    return false
                }
                lastBishopSq = i
                lastBishopWhite = isW
            } else if (minorCount == 2) {
                return false
            }
        }
        return true
    }

    private fun computeFullHash(): Long {
        var h = 0L
        for (sq in 0 until 64) {
            val p = squares[sq]
            if (p != EMPTY) {
                h = h xor Zobrist.pieceSq[pieceZobristIdx(p)][sq]
            }
        }
        h = h xor Zobrist.castling[castlingRights]
        if (epSquare != -1) {
            h = h xor Zobrist.epFile[epSquare and 7]
        }
        if (!whiteToMove) {
            h = h xor Zobrist.sideToMove
        }
        return h
    }

    companion object {
        const val MAX_PLY = 128
        const val EMPTY = 0
        const val PAWN = 1
        const val KNIGHT = 2
        const val BISHOP = 3
        const val ROOK = 4
        const val QUEEN = 5
        const val KING = 6
        const val BLACK_BIT = 8
        const val TYPE_MASK = 7

        const val CASTLE_WK = 1
        const val CASTLE_WQ = 2
        const val CASTLE_BK = 4
        const val CASTLE_BQ = 8

        const val FLAG_EN_PASSANT = 1
        const val FLAG_CASTLE_KS = 2
        const val FLAG_CASTLE_QS = 3

        private val KNIGHT_DR = intArrayOf(-2, -2, -1, -1, 1, 1, 2, 2)
        private val KNIGHT_DC = intArrayOf(-1, 1, -2, 2, -2, 2, -1, 1)
        private val KING_DR = intArrayOf(-1, -1, -1, 0, 0, 1, 1, 1)
        private val KING_DC = intArrayOf(-1, 0, 1, -1, 1, -1, 0, 1)
        private val BISHOP_DR = intArrayOf(-1, -1, 1, 1)
        private val BISHOP_DC = intArrayOf(-1, 1, -1, 1)
        private val ROOK_DR = intArrayOf(-1, 1, 0, 0)
        private val ROOK_DC = intArrayOf(0, 0, -1, 1)

        private val CASTLE_MASK = IntArray(64) { 15 }.apply {
            this[0] = this[0] and CASTLE_BQ.inv()
            this[4] = this[4] and (CASTLE_BK or CASTLE_BQ).inv()
            this[7] = this[7] and CASTLE_BK.inv()
            this[56] = this[56] and CASTLE_WQ.inv()
            this[60] = this[60] and (CASTLE_WK or CASTLE_WQ).inv()
            this[63] = this[63] and CASTLE_WK.inv()
        }

        fun packMove(from: Int, to: Int, promo: Int, flag: Int): Int {
            return (from and 63) or ((to and 63) shl 6) or ((promo and 7) shl 12) or ((flag and 3) shl 15)
        }

        fun moveFrom(move: Int): Int = move and 63
        fun moveTo(move: Int): Int = (move ushr 6) and 63
        fun movePromo(move: Int): Int = (move ushr 12) and 7
        fun moveFlag(move: Int): Int = (move ushr 15) and 3

        fun encodePiece(type: PieceType, color: PieceColor): Int {
            val base = when (type) {
                PieceType.PAWN -> PAWN
                PieceType.KNIGHT -> KNIGHT
                PieceType.BISHOP -> BISHOP
                PieceType.ROOK -> ROOK
                PieceType.QUEEN -> QUEEN
                PieceType.KING -> KING
            }
            return if (color == PieceColor.WHITE) base else (base or BLACK_BIT)
        }

        fun pieceZobristIdx(code: Int): Int {
            val type = (code and TYPE_MASK) - 1 // 0..5
            return if ((code and BLACK_BIT) == 0) type else type + 6
        }

        fun toChessMove(packedMove: Int, state: BoardState): ChessMove? {
            val from = Square.fromIndex(moveFrom(packedMove))
            val to = Square.fromIndex(moveTo(packedMove))
            val promo = when (movePromo(packedMove)) {
                QUEEN -> PieceType.QUEEN
                ROOK -> PieceType.ROOK
                BISHOP -> PieceType.BISHOP
                KNIGHT -> PieceType.KNIGHT
                else -> null
            }
            return ChessEngine.legalMovesForSquare(state, from).firstOrNull { candidate ->
                candidate.to == to && (candidate.promotion == null || candidate.promotion == (promo ?: PieceType.QUEEN))
            }
        }
    }
}

internal object Zobrist {
    val pieceSq: Array<LongArray> = Array(12) { LongArray(64) }
    val castling: LongArray = LongArray(16)
    val epFile: LongArray = LongArray(8)
    val sideToMove: Long

    init {
        var seed = 0x5A17C93E81B2D40FL
        fun nextLong(): Long {
            seed += 0x9E3779B97F4A7C15UL.toLong()
            var z = seed
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }
        for (p in 0 until 12) {
            for (sq in 0 until 64) {
                pieceSq[p][sq] = nextLong()
            }
        }
        for (i in 0 until 16) castling[i] = nextLong()
        for (i in 0 until 8) epFile[i] = nextLong()
        sideToMove = nextLong()
    }
}
