package com.example.bot.adaptive

import com.example.bot.core.ChessBotEngine
import com.example.bot.core.FenConverter
import com.example.chess.BoardState
import com.example.chess.ChessMove
import com.example.chess.GameStatus

data class MoveQualityAssessment(
    val score1To10: Int,
    val cpLoss: Int,
    val labelFa: String,
    val playedMoveUci: String,
    val bestMoveUci: String,
    val playedMoveNotation: String
)

/**
 * Evaluates a player's move independently of bot strength and assigns a calibrated 1..10 score.
 *
 * Uses deterministic zero-noise engine evaluation of the pre-move position vs. the player's
 * actual move, handling forced checkmates, mate blunders, and standard centipawn loss smoothly.
 */
object MoveQualityEvaluator {

    private const val MATE_THRESHOLD = 80_000

    suspend fun evaluatePlayerMove(
        engine: ChessBotEngine,
        stateBeforeMove: BoardState,
        stateAfterMove: BoardState,
        playedMove: ChessMove,
        playedNotation: String
    ): MoveQualityAssessment {
        val playedUci = FenConverter.moveToUci(playedMove)

        // Immediate checkmate by player is always a perfect 10/10!
        if (stateAfterMove.status is GameStatus.Checkmate) {
            return MoveQualityAssessment(
                score1To10 = 10,
                cpLoss = 0,
                labelFa = labelForScore(10),
                playedMoveUci = playedUci,
                bestMoveUci = playedUci,
                playedMoveNotation = playedNotation
            )
        }

        // Fast deterministic pre-move evaluation (returns ranked candidates from mover's perspective)
        val preEval = engine.evaluatePosition(
            boardState = stateBeforeMove,
            maxDepth = 3,
            maxTimeMs = 220L
        )

        if (preEval == null) {
            return MoveQualityAssessment(
                score1To10 = 6,
                cpLoss = 0,
                labelFa = labelForScore(6),
                playedMoveUci = playedUci,
                bestMoveUci = playedUci,
                playedMoveNotation = playedNotation
            )
        }

        // Single forced legal move -> neutral-excellent 8/10
        if (preEval.candidates.size <= 1) {
            return MoveQualityAssessment(
                score1To10 = 8,
                cpLoss = 0,
                labelFa = labelForScore(8),
                playedMoveUci = playedUci,
                bestMoveUci = preEval.bestMoveUci,
                playedMoveNotation = playedNotation
            )
        }

        val bestScore = preEval.bestEvalCp
        val bestUci = preEval.bestMoveUci

        // If player played the engine's exact #1 best move, award 10/10 immediately without a 2nd search
        if (playedUci == bestUci) {
            return MoveQualityAssessment(
                score1To10 = 10,
                cpLoss = 0,
                labelFa = labelForScore(10),
                playedMoveUci = playedUci,
                bestMoveUci = bestUci,
                playedMoveNotation = playedNotation
            )
        }

        // Always evaluate the post-move position directly to get an exact PV score (never a fail-low bound),
        // which also stays 100% compatible with Phase 2 Stockfish 17 (MultiPV = 1).
        val playedScore = if (stateAfterMove.status.isGameOver) {
            0 // Stalemate / draw by repetition / insufficient material / 50-move
        } else {
            val afterEval = engine.evaluatePosition(
                boardState = stateAfterMove,
                maxDepth = 3,
                maxTimeMs = 180L
            )
            if (afterEval != null) -afterEval.bestEvalCp else bestScore
        }

        val score = scoreFromEvaluations(
            bestEvalCp = bestScore,
            playedEvalCp = playedScore,
            playedIsBest = false
        )
        val cpLoss = computeClampedCpLoss(bestScore, playedScore)

        return MoveQualityAssessment(
            score1To10 = score,
            cpLoss = cpLoss,
            labelFa = labelForScore(score),
            playedMoveUci = playedUci,
            bestMoveUci = bestUci,
            playedMoveNotation = playedNotation
        )
    }

    /**
     * Pure deterministic mapping from pre/post centipawn evaluations to 1..10 score.
     * Exposed internally for unit testing.
     */
    fun scoreFromEvaluations(
        bestEvalCp: Int,
        playedEvalCp: Int,
        playedIsBest: Boolean
    ): Int {
        if (playedIsBest) return 10

        // Allowed forced mate when a non-losing move existed -> Blunder (1/10)
        if (playedEvalCp < -MATE_THRESHOLD && bestEvalCp > -MATE_THRESHOLD) {
            return 1
        }
        // Missed forced mate -> max 3/10 depending on whether still winning
        if (bestEvalCp > MATE_THRESHOLD && playedEvalCp < MATE_THRESHOLD) {
            return if (playedEvalCp >= 300) 4 else 2
        }

        val cpLoss = computeClampedCpLoss(bestEvalCp, playedEvalCp)
        return when {
            cpLoss <= 10 -> 10
            cpLoss <= 25 -> 9
            cpLoss <= 45 -> 8
            cpLoss <= 75 -> 7
            cpLoss <= 115 -> 6
            cpLoss <= 170 -> 5
            cpLoss <= 240 -> 4
            cpLoss <= 340 -> 3
            cpLoss <= 500 -> 2
            else -> 1
        }
    }

    fun computeClampedCpLoss(bestEvalCp: Int, playedEvalCp: Int): Int {
        val clampedBest = bestEvalCp.coerceIn(-2500, 2500)
        val clampedPlayed = playedEvalCp.coerceIn(-2500, 2500)
        return (clampedBest - clampedPlayed).coerceAtLeast(0)
    }

    fun labelForScore(score: Int): String = when (score.coerceIn(1, 10)) {
        10 -> "شاهکار"
        9 -> "عالی"
        8 -> "بسیار خوب"
        7 -> "خوب"
        6 -> "قابل قبول"
        5 -> "متوسط"
        4 -> "نادقیق"
        3 -> "اشتباه"
        2 -> "اشتباه بزرگ"
        else -> "بلاندر"
    }
}
