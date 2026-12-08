package com.example.bot.kotlin

import com.example.bot.core.BotEngineId
import com.example.bot.core.BotMoveRequest
import com.example.bot.core.BotMoveResult
import com.example.bot.core.ChessBotEngine
import com.example.bot.core.FenConverter
import com.example.bot.core.PositionEvaluationResult
import com.example.bot.core.ScoredCandidateMove
import com.example.chess.BoardState
import com.example.chess.ChessEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.exp
import kotlin.random.Random

/**
 * High-speed Pure Kotlin Chess Engine implementing:
 * - Iterative Deepening
 * - Principal Variation Search (PVS / Negamax Alpha-Beta)
 * - Quiescence Search (captures & queen promotions)
 * - Transposition Table with Zobrist hashing
 * - Null-Move Pruning & Late Move Reductions (LMR)
 * - MVV-LVA + Killer Moves + History Heuristic move ordering
 * - Repetition avoidance seeded from BoardState history
 */
class KotlinSearchEngine(
    private val random: Random = Random.Default
) : ChessBotEngine {

    companion object {
        private const val INF = 100_000
        private const val MATE_SCORE = 90_000
        private const val MATE_THRESHOLD = 85_000

        private const val TT_BITS = 16
        private const val TT_SIZE = 1 shl TT_BITS
        private const val TT_MASK = TT_SIZE - 1

        private const val TT_EXACT = 1
        private const val TT_ALPHA = 2
        private const val TT_BETA = 3

        private val MVV_VALUES = intArrayOf(0, 100, 320, 330, 500, 900, 20000)
    }

    override val engineId: BotEngineId = BotEngineId.KOTLIN_CUSTOM
    override val displayNameFa: String = engineId.displayNameFa

    private val cancelFlag = AtomicBoolean(false)

    // Transposition table (parallel primitive arrays for zero GC overhead)
    private val ttKeys = LongArray(TT_SIZE)
    private val ttScores = IntArray(TT_SIZE)
    private val ttMoves = IntArray(TT_SIZE)
    private val ttDepths = ByteArray(TT_SIZE)
    private val ttFlags = ByteArray(TT_SIZE)

    // Search heuristics
    private val killer1 = IntArray(FastBoard.MAX_PLY)
    private val killer2 = IntArray(FastBoard.MAX_PLY)
    private val historyScores = IntArray(64 * 64)

    // Pre-allocated move buffers per ply to eliminate allocations in hot recursion
    private val moveBuffers = Array(FastBoard.MAX_PLY) { IntArray(256) }
    private val scoreBuffers = Array(FastBoard.MAX_PLY) { IntArray(256) }

    // Search path hashes for repetition detection inside the tree
    private val searchHashStack = LongArray(FastBoard.MAX_PLY + 16)
    private val rootHistoryHashes = HashSet<Long>()

    private var nodesVisited: Long = 0L
    private var deadlineMs: Long = 0L
    private var timeUp: Boolean = false
    private var useQuiescenceFlag: Boolean = true

    override fun isAvailable(): Boolean = true

    override fun cancelCurrentSearch() {
        cancelFlag.set(true)
    }

    override fun release() {
        cancelFlag.set(true)
    }

    override suspend fun findBestMove(request: BotMoveRequest): BotMoveResult? = withContext(Dispatchers.Default) {
        val state = request.boardState
        if (state.status.isGameOver) return@withContext null

        val legalMoves = ChessEngine.allLegalMoves(state)
        if (legalMoves.isEmpty()) return@withContext null

        val startMs = System.currentTimeMillis()
        val profile = request.profile

        // Single forced legal move: return immediately without wasting CPU
        if (legalMoves.size == 1) {
            val onlyMove = legalMoves[0]
            return@withContext BotMoveResult(
                selectedMove = onlyMove,
                selectedMoveUci = FenConverter.moveToUci(onlyMove),
                evalCp = 0,
                depthReached = 1,
                nodesSearched = 1L,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            )
        }

        // Classical opening book for natural varied openings
        if (profile.useOpeningBook && state.history.size < 12) {
            val bookMove = OpeningBook.pickMove(state, random)
            if (bookMove != null) {
                return@withContext BotMoveResult(
                    selectedMove = bookMove,
                    selectedMoveUci = FenConverter.moveToUci(bookMove),
                    evalCp = 0,
                    depthReached = 1,
                    nodesSearched = 1L,
                    elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
                    fromOpeningBook = true
                )
            }
        }

        val searchResult = runRootSearch(
            state = state,
            maxDepth = profile.maxDepth.coerceIn(1, 10),
            maxTimeMs = profile.maxThinkTimeMs.coerceAtLeast(40L),
            enableQuiescence = profile.useQuiescence,
            candidateWindowCp = if (profile.candidatePoolSize > 1) {
                (profile.evalNoiseCp * 2 + 240).coerceAtMost(700)
            } else {
                0
            }
        ) ?: return@withContext null

        val candidates = searchResult.candidates
        if (candidates.isEmpty()) return@withContext null

        // Select move according to profile (tier 9-10 -> zero noise best move; lower tiers -> controlled pool)
        val chosen = chooseCandidateForProfile(candidates, profile.candidatePoolSize, profile.evalNoiseCp)
        val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)

        BotMoveResult(
            selectedMove = chosen.move,
            selectedMoveUci = chosen.uci,
            evalCp = chosen.scoreCp,
            depthReached = searchResult.depthReached,
            nodesSearched = searchResult.nodesSearched,
            elapsedMs = elapsed,
            fromOpeningBook = false
        )
    }

    override suspend fun evaluatePosition(
        boardState: BoardState,
        maxDepth: Int,
        maxTimeMs: Long
    ): PositionEvaluationResult? = withContext(Dispatchers.Default) {
        if (boardState.status.isGameOver) return@withContext null
        runRootSearch(
            state = boardState,
            maxDepth = maxDepth.coerceIn(1, 8),
            maxTimeMs = maxTimeMs.coerceAtLeast(50L),
            enableQuiescence = true,
            candidateWindowCp = 0
        )
    }

    @Synchronized
    private fun runRootSearch(
        state: BoardState,
        maxDepth: Int,
        maxTimeMs: Long,
        enableQuiescence: Boolean,
        candidateWindowCp: Int = 0
    ): PositionEvaluationResult? {
        cancelFlag.set(false)
        timeUp = false
        nodesVisited = 0L
        useQuiescenceFlag = enableQuiescence
        deadlineMs = System.currentTimeMillis() + maxTimeMs

        // Decay history scores gently between searches instead of wiping TT
        for (i in historyScores.indices) historyScores[i] = historyScores[i] ushr 2
        killer1.fill(0)
        killer2.fill(0)

        val board = FastBoard().apply { loadFromBoardState(state) }
        seedRepetitionHistory(state)

        val rootMoves = IntArray(256)
        val pseudoCount = board.generatePseudoLegalMoves(rootMoves, capturesOnly = false)
        val legalPacked = mutableListOf<Int>()
        for (i in 0 until pseudoCount) {
            val m = rootMoves[i]
            if (board.makeMove(m)) {
                legalPacked.add(m)
                board.unmakeMove(m)
            }
        }
        if (legalPacked.isEmpty()) return null

        val rootScores = IntArray(legalPacked.size)
        var bestDepth = 1
        var completedAnyDepth = false

        // Iterative Deepening
        for (depth in 1..maxDepth) {
            if (depth > 1 && isStopped()) break

            // Order root moves by previous iteration's scores
            if (depth > 1) {
                for (i in 1 until legalPacked.size) {
                    val mKey = legalPacked[i]
                    val sKey = rootScores[i]
                    var j = i - 1
                    while (j >= 0 && rootScores[j] < sKey) {
                        legalPacked[j + 1] = legalPacked[j]
                        rootScores[j + 1] = rootScores[j]
                        j--
                    }
                    legalPacked[j + 1] = mKey
                    rootScores[j + 1] = sKey
                }
            }

            val iterScores = IntArray(legalPacked.size)
            var alpha = -INF
            val beta = INF
            var depthInterrupted = false

            searchHashStack[0] = board.zobristHash

            for (i in legalPacked.indices) {
                if (depth > 1 && isStopped()) {
                    depthInterrupted = true
                    break
                }
                val move = legalPacked[i]
                if (!board.makeMove(move)) continue

                searchHashStack[1] = board.zobristHash
                val score = if (i == 0) {
                    -negamax(board, depth - 1, -beta, -alpha, ply = 1, allowNull = true)
                } else if (candidateWindowCp > 0) {
                    // Wide window around alpha so top candidate moves receive exact scores
                    // and blunders are separated by at least candidateWindowCp below alpha.
                    val windowLow = (alpha - candidateWindowCp).coerceAtLeast(-INF)
                    -negamax(board, depth - 1, -beta, -windowLow, ply = 1, allowNull = true)
                } else {
                    // Standard Principal Variation Search (PVS) for max-strength / exact best-move eval
                    val probe = -negamax(board, depth - 1, -(alpha + 1), -alpha, ply = 1, allowNull = true)
                    if (probe > alpha && probe < beta && !isStopped()) {
                        -negamax(board, depth - 1, -beta, -alpha, ply = 1, allowNull = true)
                    } else {
                        // Ensure failed-low upper-bound scores never tie with the true best move
                        minOf(probe, alpha - 1)
                    }
                }
                board.unmakeMove(move)

                if (depth > 1 && isStopped()) {
                    depthInterrupted = true
                    break
                }

                iterScores[i] = score
                if (score > alpha) {
                    alpha = score
                }
            }

            if (!depthInterrupted) {
                for (i in legalPacked.indices) rootScores[i] = iterScores[i]
                bestDepth = depth
                completedAnyDepth = true
                // Stop early if forced mate found
                if (alpha > MATE_THRESHOLD) break
            } else {
                break
            }
        }

        if (!completedAnyDepth) {
            // Emergency 1-ply static eval fallback if timeout was extremely tiny
            for (i in legalPacked.indices) {
                val move = legalPacked[i]
                if (board.makeMove(move)) {
                    rootScores[i] = -PositionEvaluator.evaluate(board)
                    board.unmakeMove(move)
                }
            }
        }

        val scored = mutableListOf<ScoredCandidateMove>()
        for (i in legalPacked.indices) {
            val chessMove = FastBoard.toChessMove(legalPacked[i], state) ?: continue
            scored.add(
                ScoredCandidateMove(
                    move = chessMove,
                    uci = FenConverter.moveToUci(chessMove),
                    scoreCp = rootScores[i]
                )
            )
        }
        scored.sortByDescending { it.scoreCp }
        val top = scored.firstOrNull() ?: return null

        return PositionEvaluationResult(
            bestMove = top.move,
            bestMoveUci = top.uci,
            bestEvalCp = top.scoreCp,
            candidates = scored,
            depthReached = bestDepth,
            nodesSearched = nodesVisited
        )
    }

    private fun negamax(
        board: FastBoard,
        depthInput: Int,
        alphaInit: Int,
        beta: Int,
        ply: Int,
        allowNull: Boolean
    ): Int {
        if ((nodesVisited and 2047L) == 0L && isStopped()) {
            return 0
        }
        nodesVisited++

        if (ply >= FastBoard.MAX_PLY - 2) {
            return PositionEvaluator.evaluate(board)
        }

        // Draw checks (50-move, insufficient material, repetition)
        if (board.halfMoveClock >= 100 || board.isInsufficientMaterial() || isRepetition(board.zobristHash, ply)) {
            return 0
        }

        val inCheck = board.isInCheck(board.whiteToMove)
        val depth = if (inCheck) depthInput + 1 else depthInput

        if (depth <= 0) {
            return if (useQuiescenceFlag) {
                quiescence(board, alphaInit, beta, ply)
            } else {
                PositionEvaluator.evaluate(board)
            }
        }

        var alpha = alphaInit
        val origAlpha = alphaInit
        val hash = board.zobristHash
        val ttIdx = (hash.toInt()) and TT_MASK
        var ttBestMove = 0

        if (ttKeys[ttIdx] == hash && ttFlags[ttIdx].toInt() != 0) {
            ttBestMove = ttMoves[ttIdx]
            if (ttDepths[ttIdx].toInt() >= depth) {
                val ttScore = fromTtScore(ttScores[ttIdx], ply)
                when (ttFlags[ttIdx].toInt()) {
                    TT_EXACT -> return ttScore
                    TT_ALPHA -> if (ttScore <= alpha) return alpha
                    TT_BETA -> if (ttScore >= beta) return beta
                }
            }
        }

        // Null-Move Pruning
        if (allowNull && !inCheck && depth >= 3 && board.hasNonPawnMaterial(board.whiteToMove)) {
            board.makeNullMove()
            searchHashStack[ply + 1] = board.zobristHash
            val r = if (depth >= 6) 3 else 2
            val nullScore = -negamax(board, depth - 1 - r, -beta, -beta + 1, ply + 1, allowNull = false)
            board.unmakeNullMove()
            if (timeUp || cancelFlag.get()) return 0
            if (nullScore >= beta && nullScore < MATE_THRESHOLD) {
                return beta
            }
        }

        val moves = moveBuffers[ply]
        val scores = scoreBuffers[ply]
        val count = board.generatePseudoLegalMoves(moves, capturesOnly = false)
        scoreMoves(board, moves, scores, count, ttBestMove, ply)

        var legalCount = 0
        var bestMove = 0
        var bestScore = -INF

        for (i in 0 until count) {
            pickBestMove(moves, scores, i, count)
            val move = moves[i]
            val isCapture = board.squares[FastBoard.moveTo(move)] != FastBoard.EMPTY ||
                FastBoard.moveFlag(move) == FastBoard.FLAG_EN_PASSANT ||
                FastBoard.movePromo(move) != 0

            if (!board.makeMove(move)) continue
            legalCount++
            searchHashStack[ply + 1] = board.zobristHash

            var score: Int
            if (legalCount == 1) {
                score = -negamax(board, depth - 1, -beta, -alpha, ply + 1, allowNull = true)
            } else {
                // Late Move Reduction (LMR) for quiet late moves
                val doLmr = depth >= 3 && legalCount >= 4 && !inCheck && !isCapture
                if (doLmr) {
                    val reduction = if (depth >= 5 && legalCount >= 10) 2 else 1
                    score = -negamax(board, depth - 1 - reduction, -alpha - 1, -alpha, ply + 1, allowNull = true)
                } else {
                    score = alpha + 1 // Force PVS search
                }

                if (score > alpha) {
                    // PVS zero-window search
                    score = -negamax(board, depth - 1, -alpha - 1, -alpha, ply + 1, allowNull = true)
                    if (score > alpha && score < beta) {
                        // Full re-search
                        score = -negamax(board, depth - 1, -beta, -alpha, ply + 1, allowNull = true)
                    }
                }
            }

            board.unmakeMove(move)
            if (timeUp || cancelFlag.get()) return 0

            if (score > bestScore) {
                bestScore = score
                bestMove = move
                if (score > alpha) {
                    alpha = score
                    if (alpha >= beta) {
                        if (!isCapture) {
                            if (killer1[ply] != move) {
                                killer2[ply] = killer1[ply]
                                killer1[ply] = move
                            }
                            val hIdx = (FastBoard.moveFrom(move) shl 6) or FastBoard.moveTo(move)
                            historyScores[hIdx] = (historyScores[hIdx] + depth * depth).coerceAtMost(1_000_000)
                        }
                        break
                    }
                }
            }
        }

        if (legalCount == 0) {
            return if (inCheck) -MATE_SCORE + ply else 0
        }

        // Store in Transposition Table
        val flag = when {
            bestScore <= origAlpha -> TT_ALPHA
            bestScore >= beta -> TT_BETA
            else -> TT_EXACT
        }
        ttKeys[ttIdx] = hash
        ttScores[ttIdx] = toTtScore(bestScore, ply)
        ttMoves[ttIdx] = bestMove
        ttDepths[ttIdx] = depth.coerceAtMost(120).toByte()
        ttFlags[ttIdx] = flag.toByte()

        return bestScore
    }

    private fun quiescence(board: FastBoard, alphaInit: Int, beta: Int, ply: Int): Int {
        if ((nodesVisited and 2047L) == 0L && isStopped()) return 0
        nodesVisited++

        val standPat = PositionEvaluator.evaluate(board)
        if (standPat >= beta) return beta
        if (ply >= FastBoard.MAX_PLY - 2) return standPat

        var alpha = if (standPat > alphaInit) standPat else alphaInit

        val moves = moveBuffers[ply]
        val scores = scoreBuffers[ply]
        val count = board.generatePseudoLegalMoves(moves, capturesOnly = true)
        scoreMoves(board, moves, scores, count, ttMove = 0, ply = ply)

        for (i in 0 until count) {
            pickBestMove(moves, scores, i, count)
            val move = moves[i]
            if (!board.makeMove(move)) continue
            val score = -quiescence(board, -beta, -alpha, ply + 1)
            board.unmakeMove(move)
            if (timeUp || cancelFlag.get()) return 0

            if (score >= beta) return beta
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun scoreMoves(
        board: FastBoard,
        moves: IntArray,
        scores: IntArray,
        count: Int,
        ttMove: Int,
        ply: Int
    ) {
        val k1 = killer1[ply]
        val k2 = killer2[ply]
        for (i in 0 until count) {
            val m = moves[i]
            if (m == ttMove && ttMove != 0) {
                scores[i] = 2_000_000
                continue
            }
            val to = FastBoard.moveTo(m)
            val from = FastBoard.moveFrom(m)
            val victim = board.squares[to]
            val promo = FastBoard.movePromo(m)
            if (victim != FastBoard.EMPTY) {
                val attacker = board.squares[from] and FastBoard.TYPE_MASK
                val victimType = victim and FastBoard.TYPE_MASK
                scores[i] = 1_000_000 + MVV_VALUES[victimType] * 10 - MVV_VALUES[attacker]
            } else if (FastBoard.moveFlag(m) == FastBoard.FLAG_EN_PASSANT) {
                scores[i] = 1_000_900
            } else if (promo != 0) {
                scores[i] = 950_000 + MVV_VALUES[promo]
            } else if (m == k1) {
                scores[i] = 900_000
            } else if (m == k2) {
                scores[i] = 890_000
            } else {
                scores[i] = historyScores[(from shl 6) or to]
            }
        }
    }

    private fun pickBestMove(moves: IntArray, scores: IntArray, startIdx: Int, count: Int) {
        var bestIdx = startIdx
        var bestScore = scores[startIdx]
        for (j in (startIdx + 1) until count) {
            if (scores[j] > bestScore) {
                bestScore = scores[j]
                bestIdx = j
            }
        }
        if (bestIdx != startIdx) {
            val tmpM = moves[startIdx]
            moves[startIdx] = moves[bestIdx]
            moves[bestIdx] = tmpM
            val tmpS = scores[startIdx]
            scores[startIdx] = scores[bestIdx]
            scores[bestIdx] = tmpS
        }
    }

    private fun chooseCandidateForProfile(
        sorted: List<ScoredCandidateMove>,
        poolSize: Int,
        noiseCp: Int
    ): ScoredCandidateMove {
        if (sorted.size == 1 || (poolSize <= 1 && noiseCp <= 0)) {
            return sorted.first()
        }
        // Always play forced mate-in-1/2 at high tiers
        val topScore = sorted.first().scoreCp
        if (topScore > MATE_THRESHOLD && noiseCp < 120) {
            return sorted.first()
        }

        val cappedPool = sorted.take(poolSize.coerceIn(1, sorted.size))
        if (noiseCp <= 0) return cappedPool.first()

        // Add bounded Gaussian-like noise to simulate human/tier inaccuracy smoothly
        val temperature = (noiseCp * 0.75).coerceAtLeast(15.0)
        val weights = DoubleArray(cappedPool.size)
        var sum = 0.0
        for (i in cappedPool.indices) {
            val diff = (cappedPool[i].scoreCp - topScore).coerceIn(-600, 0).toDouble()
            val w = exp(diff / temperature)
            weights[i] = w
            sum += w
        }

        if (sum <= 0.0) return cappedPool.first()
        var r = random.nextDouble() * sum
        for (i in cappedPool.indices) {
            r -= weights[i]
            if (r <= 0.0) return cappedPool[i]
        }
        return cappedPool.first()
    }

    private fun seedRepetitionHistory(state: BoardState) {
        rootHistoryHashes.clear()
        var cursor: BoardState? = state.previousState
        val temp = FastBoard()
        var steps = 0
        while (cursor != null && steps < 40) {
            temp.loadFromBoardState(cursor)
            rootHistoryHashes.add(temp.zobristHash)
            cursor = cursor.previousState
            steps++
        }
    }

    private fun isRepetition(hash: Long, ply: Int): Boolean {
        if (hash in rootHistoryHashes) return true
        for (i in (ply - 2) downTo 0 step 2) {
            if (searchHashStack[i] == hash) return true
        }
        return false
    }

    private fun isStopped(): Boolean {
        if (cancelFlag.get()) return true
        if (System.currentTimeMillis() >= deadlineMs) {
            timeUp = true
            return true
        }
        return false
    }

    private fun toTtScore(score: Int, ply: Int): Int = when {
        score > MATE_THRESHOLD -> score + ply
        score < -MATE_THRESHOLD -> score - ply
        else -> score
    }

    private fun fromTtScore(score: Int, ply: Int): Int = when {
        score > MATE_THRESHOLD -> score - ply
        score < -MATE_THRESHOLD -> score + ply
        else -> score
    }
}
