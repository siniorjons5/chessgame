package com.example.bot.core

import com.example.chess.BoardState
import com.example.chess.ChessMove

enum class BotEngineId(
    val displayNameFa: String,
    val shortLabelFa: String,
    val subtitleFa: String,
    val generation: Int
) {
    KOTLIN_CUSTOM(
        displayNameFa = "موتور اختصاصی Kotlin (نسل ۱)",
        shortLabelFa = "Kotlin Gen 1",
        subtitleFa = "آفلاین، سریع و آماده ارتقا به نسل‌های بعدی",
        generation = 1
    )
    // Future Kotlin engine generations (e.g., KOTLIN_NNUE_GEN2) can be added here
    // and registered in BotEngineRegistry without changing UI or Arena contracts.
}

enum class EngineResourceProfile(val displayNameFa: String, val descriptionFa: String) {
    EFFICIENT_STRENGTH(
        displayNameFa = "قدرت بهینه",
        descriptionFa = "قدرت بالا با مصرف کمتر باتری و گرما"
    ),
    MAXIMUM_STRENGTH(
        displayNameFa = "حداکثر قدرت",
        descriptionFa = "حداکثر قدرت قابل‌استفاده با مدیریت هوشمند منابع"
    )
}

/**
 * Execution parameters for a single bot reply.
 * Controlled either by a fixed tier (1..10) OR by AdaptiveMoveResponsePolicy
 * (which uses the player's last move quality score 1..10).
 */
data class BotResponseProfile(
    val strengthTier: Int, // 1..10
    val maxDepth: Int,
    val maxThinkTimeMs: Long,
    val evalNoiseCp: Int,
    val candidatePoolSize: Int,
    val useOpeningBook: Boolean,
    val useQuiescence: Boolean,
    val resourceProfile: EngineResourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH
)

data class BotMoveRequest(
    val boardState: BoardState,
    val profile: BotResponseProfile
)

data class ScoredCandidateMove(
    val move: ChessMove,
    val uci: String,
    val scoreCp: Int
)

data class BotMoveResult(
    val selectedMove: ChessMove,
    val selectedMoveUci: String,
    val evalCp: Int,
    val depthReached: Int,
    val nodesSearched: Long,
    val elapsedMs: Long,
    val fromOpeningBook: Boolean = false
)

data class PositionEvaluationResult(
    val bestMove: ChessMove,
    val bestMoveUci: String,
    val bestEvalCp: Int,
    val candidates: List<ScoredCandidateMove>,
    val depthReached: Int,
    val nodesSearched: Long
)

/**
 * Shared modular engine interface supporting Pure Kotlin engines and future Kotlin generations
 * (e.g., Kotlin Gen 1 vs Kotlin Gen 2 NNUE) with zero native/C++ dependencies.
 */
interface ChessBotEngine {
    val engineId: BotEngineId
    val displayNameFa: String

    fun isAvailable(): Boolean

    suspend fun findBestMove(request: BotMoveRequest): BotMoveResult?

    /**
     * Evaluates a position cleanly from the side-to-move's perspective (zero noise, deterministic)
     * so MoveQualityEvaluator can score a player's move from 1 to 10 independently of bot strength.
     */
    suspend fun evaluatePosition(
        boardState: BoardState,
        maxDepth: Int = 3,
        maxTimeMs: Long = 240L
    ): PositionEvaluationResult?

    fun cancelCurrentSearch()
    fun release()
}
