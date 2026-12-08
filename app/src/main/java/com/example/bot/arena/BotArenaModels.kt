package com.example.bot.arena

import com.example.bot.adaptive.AdaptiveMoveResponsePolicy
import com.example.bot.core.BotEngineId
import com.example.bot.core.BotResponseProfile
import com.example.bot.core.EngineResourceProfile
import com.example.bot.core.NativeEngineOptions
import com.example.chess.PieceColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Independent configuration for either the White or Black bot in Bot vs Bot Arena mode.
 */
data class ArenaBotConfig(
    val engineId: BotEngineId = BotEngineId.KOTLIN_CUSTOM,
    val strengthTier: Int = 6,
    val resourceProfile: EngineResourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
    val thinkTimeMs: Long = 0L, // 0L = automatic by tier & resource profile
    val threads: Int = AdaptiveMoveResponsePolicy.nativeOptionsFor(EngineResourceProfile.EFFICIENT_STRENGTH).threads,
    val hashMb: Int = AdaptiveMoveResponsePolicy.nativeOptionsFor(EngineResourceProfile.EFFICIENT_STRENGTH).hashMb,
    val multiPv: Int = 1,
    val limitStrength: Boolean = false,
    val uciElo: Int = 1800
) {
    fun clamped(maxSafeThreads: Int): ArenaBotConfig {
        val safeThreads = maxSafeThreads.coerceAtLeast(1)
        return copy(
            strengthTier = strengthTier.coerceIn(1, 10),
            thinkTimeMs = thinkTimeMs.coerceIn(0L, 10_000L),
            threads = threads.coerceIn(1, safeThreads),
            hashMb = hashMb.coerceIn(16, 256),
            multiPv = multiPv.coerceIn(1, 4),
            uciElo = uciElo.coerceIn(1320, 3190)
        )
    }

    fun withResourceProfile(
        profile: EngineResourceProfile,
        maxSafeThreads: Int
    ): ArenaBotConfig {
        val recommended = AdaptiveMoveResponsePolicy.nativeOptionsFor(profile)
        return copy(
            resourceProfile = profile,
            threads = recommended.threads.coerceIn(1, maxSafeThreads.coerceAtLeast(1)),
            hashMb = recommended.hashMb
        )
    }

    fun toResponseProfile(): BotResponseProfile {
        val base = AdaptiveMoveResponsePolicy.profileForTier(
            tier = strengthTier.coerceIn(1, 10),
            resourceProfile = resourceProfile
        )
        return if (thinkTimeMs > 0L) {
            base.copy(maxThinkTimeMs = thinkTimeMs.coerceIn(100L, 10_000L))
        } else {
            base
        }
    }

    fun toNativeOptions(): NativeEngineOptions {
        return NativeEngineOptions(
            resourceProfile = resourceProfile,
            limitStrength = limitStrength,
            uciElo = if (limitStrength) uciElo.coerceIn(1320, 3190) else null,
            threads = threads.coerceAtLeast(1),
            hashMb = hashMb.coerceIn(16, 256),
            multiPv = multiPv.coerceIn(1, 4)
        )
    }

    fun displayLabel(stockfishAvailable: Boolean): String {
        val usingStockfish = engineId == BotEngineId.STOCKFISH_JNI && stockfishAvailable
        return if (usingStockfish) {
            if (limitStrength) {
                "Stockfish 17 · $uciElo"
            } else {
                "Stockfish 17 · سطح $strengthTier"
            }
        } else {
            "Kotlin · سطح $strengthTier"
        }
    }
}

enum class ArenaMatchPreset(val titleFa: String) {
    BALANCED("هم‌سطح"),
    KOTLIN_VS_STOCKFISH("Kotlin مقابل SF17"),
    BEGINNER_VS_MASTER("مبتدی مقابل استاد"),
    MAX_POWER("حداکثر قدرت")
}

/**
 * Live telemetry emitted after each ply in a Bot vs Bot match.
 * [whiteEvalCp] is always normalized to White's perspective (+ favors White, - favors Black).
 */
data class BotVsBotTelemetry(
    val moverColor: PieceColor,
    val engineLabel: String,
    val moveNotation: String,
    val whiteEvalCp: Int,
    val depthReached: Int,
    val nodesSearched: Long,
    val elapsedMs: Long,
    val fromOpeningBook: Boolean
) {
    fun whiteAdvantageFraction(): Float {
        if (abs(whiteEvalCp) >= 25_000) {
            return if (whiteEvalCp > 0) 0.96f else 0.04f
        }
        val normalized = tanh(whiteEvalCp / 450.0)
        return (0.5 + 0.45 * normalized).toFloat().coerceIn(0.05f, 0.95f)
    }

    fun formattedScore(): String {
        return when {
            whiteEvalCp >= 25_000 -> "+M"
            whiteEvalCp <= -25_000 -> "-M"
            abs(whiteEvalCp) < 15 -> "0.0"
            else -> {
                val pawns = whiteEvalCp / 100.0
                val sign = if (pawns > 0) "+" else ""
                String.format(Locale.US, "%s%.1f", sign, pawns)
            }
        }
    }
}

object BotArenaPolicy {

    /**
     * Converts a side-to-move evaluation score into a consistent White-perspective score.
     */
    fun normalizeWhiteEvalCp(moverColor: PieceColor, moverEvalCp: Int): Int {
        return if (moverColor == PieceColor.WHITE) moverEvalCp else -moverEvalCp
    }

    fun defaultWhiteConfig(
        stockfishAvailable: Boolean,
        maxSafeThreads: Int
    ): ArenaBotConfig {
        val recommended = AdaptiveMoveResponsePolicy.nativeOptionsFor(EngineResourceProfile.EFFICIENT_STRENGTH)
        return ArenaBotConfig(
            engineId = BotEngineId.KOTLIN_CUSTOM,
            strengthTier = 6,
            resourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
            thinkTimeMs = 0L,
            threads = recommended.threads.coerceIn(1, maxSafeThreads.coerceAtLeast(1)),
            hashMb = recommended.hashMb,
            multiPv = 1,
            limitStrength = false,
            uciElo = 1800
        )
    }

    fun defaultBlackConfig(
        stockfishAvailable: Boolean,
        maxSafeThreads: Int
    ): ArenaBotConfig {
        val recommended = AdaptiveMoveResponsePolicy.nativeOptionsFor(EngineResourceProfile.EFFICIENT_STRENGTH)
        return ArenaBotConfig(
            engineId = if (stockfishAvailable) BotEngineId.STOCKFISH_JNI else BotEngineId.KOTLIN_CUSTOM,
            strengthTier = 8,
            resourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
            thinkTimeMs = 0L,
            threads = recommended.threads.coerceIn(1, maxSafeThreads.coerceAtLeast(1)),
            hashMb = recommended.hashMb,
            multiPv = 1,
            limitStrength = false,
            uciElo = 1800
        )
    }

    fun applyPreset(
        preset: ArenaMatchPreset,
        stockfishAvailable: Boolean,
        maxSafeThreads: Int
    ): Pair<ArenaBotConfig, ArenaBotConfig> {
        val eff = AdaptiveMoveResponsePolicy.nativeOptionsFor(EngineResourceProfile.EFFICIENT_STRENGTH)
        val max = AdaptiveMoveResponsePolicy.nativeOptionsFor(EngineResourceProfile.MAXIMUM_STRENGTH)
        val safeThreads = maxSafeThreads.coerceAtLeast(1)

        return when (preset) {
            ArenaMatchPreset.BALANCED -> {
                val cfg = ArenaBotConfig(
                    engineId = BotEngineId.KOTLIN_CUSTOM,
                    strengthTier = 6,
                    resourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
                    thinkTimeMs = 500L,
                    threads = eff.threads.coerceIn(1, safeThreads),
                    hashMb = eff.hashMb
                )
                cfg to cfg
            }

            ArenaMatchPreset.KOTLIN_VS_STOCKFISH -> {
                val white = ArenaBotConfig(
                    engineId = BotEngineId.KOTLIN_CUSTOM,
                    strengthTier = 9,
                    resourceProfile = EngineResourceProfile.MAXIMUM_STRENGTH,
                    thinkTimeMs = 1000L,
                    threads = max.threads.coerceIn(1, safeThreads),
                    hashMb = max.hashMb
                )
                val black = ArenaBotConfig(
                    engineId = if (stockfishAvailable) BotEngineId.STOCKFISH_JNI else BotEngineId.KOTLIN_CUSTOM,
                    strengthTier = 8,
                    resourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
                    thinkTimeMs = 1000L,
                    threads = eff.threads.coerceIn(1, safeThreads),
                    hashMb = eff.hashMb,
                    limitStrength = false,
                    uciElo = 2000
                )
                white to black
            }

            ArenaMatchPreset.BEGINNER_VS_MASTER -> {
                val white = ArenaBotConfig(
                    engineId = BotEngineId.KOTLIN_CUSTOM,
                    strengthTier = 2,
                    resourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
                    thinkTimeMs = 300L,
                    threads = eff.threads.coerceIn(1, safeThreads),
                    hashMb = 32
                )
                val black = ArenaBotConfig(
                    engineId = if (stockfishAvailable) BotEngineId.STOCKFISH_JNI else BotEngineId.KOTLIN_CUSTOM,
                    strengthTier = 10,
                    resourceProfile = EngineResourceProfile.MAXIMUM_STRENGTH,
                    thinkTimeMs = 1000L,
                    threads = max.threads.coerceIn(1, safeThreads),
                    hashMb = max.hashMb,
                    limitStrength = false
                )
                white to black
            }

            ArenaMatchPreset.MAX_POWER -> {
                val engine = if (stockfishAvailable) BotEngineId.STOCKFISH_JNI else BotEngineId.KOTLIN_CUSTOM
                val cfg = ArenaBotConfig(
                    engineId = engine,
                    strengthTier = 10,
                    resourceProfile = EngineResourceProfile.MAXIMUM_STRENGTH,
                    thinkTimeMs = 2000L,
                    threads = max.threads.coerceIn(1, safeThreads),
                    hashMb = max.hashMb,
                    multiPv = 1,
                    limitStrength = false
                )
                cfg to cfg
            }
        }
    }
}
