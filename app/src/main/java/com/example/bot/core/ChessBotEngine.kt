package com.example.bot.core

import com.example.chess.BoardState
import com.example.chess.ChessMove

enum class BotEngineId(val displayNameFa: String) {
    KOTLIN_CUSTOM("موتور اختصاصی Kotlin"),
    STOCKFISH_JNI("Stockfish 17 بومی (فاز ۲)")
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
 * Forward-compatible UCI/native configuration block reserved for Phase 2 (Official Stockfish 17 JNI).
 * Phase 1 Kotlin engine reads resourceProfile/maxThinkTimeMs cleanly while Stockfish 17 will use
 * threads/hashMb/multiPv/limitStrength/uciElo directly with zero interface rewrite.
 */
data class NativeEngineOptions(
    val resourceProfile: EngineResourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
    val limitStrength: Boolean = false,
    val uciElo: Int? = null,
    val threads: Int = 2,
    val hashMb: Int = 64,
    val multiPv: Int = 1
)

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
    val profile: BotResponseProfile,
    val nativeOptions: NativeEngineOptions = NativeEngineOptions(resourceProfile = profile.resourceProfile)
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
 * Shared engine interface designed for Dual-Engine Pluggable Architecture:
 * - Phase 1: KotlinSearchEngine (Pure Kotlin, zero native dependencies)
 * - Phase 2: StockfishJniEngine (Official Stockfish 17 JNI shared library `libstockfish_jni.so`
 *   with real UCI protocol, NNUE assets, Maximum/Efficient Strength profiles, and automatic fallback).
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
