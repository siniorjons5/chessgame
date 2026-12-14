package com.example.bot.arena

import com.example.bot.adaptive.AdaptiveMoveResponsePolicy
import com.example.bot.core.BotEngineId
import com.example.bot.core.BotResponseProfile
import com.example.bot.core.EngineResourceProfile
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
    val thinkTimeMs: Long = 0L // 0L = automatic by tier & resource profile
) {
    fun clamped(): ArenaBotConfig {
        return copy(
            strengthTier = strengthTier.coerceIn(1, 10),
            thinkTimeMs = thinkTimeMs.coerceIn(0L, 10_000L)
        )
    }

    fun withResourceProfile(profile: EngineResourceProfile): ArenaBotConfig {
        return copy(resourceProfile = profile)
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

    fun displayLabel(): String {
        val enginePrefix = if (engineId.generation <= 1) "Kotlin" else engineId.shortLabelFa
        return "$enginePrefix · سطح $strengthTier"
    }
}

enum class ArenaMatchPreset(val titleFa: String) {
    BALANCED("هم‌سطح"),
    EFFICIENT_VS_MAX("بهینه مقابل حداکثر"),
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

    fun defaultWhiteConfig(): ArenaBotConfig {
        return ArenaBotConfig(
            engineId = BotEngineId.KOTLIN_CUSTOM,
            strengthTier = 6,
            resourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
            thinkTimeMs = 0L
        )
    }

    fun defaultBlackConfig(): ArenaBotConfig {
        return ArenaBotConfig(
            engineId = BotEngineId.KOTLIN_CUSTOM,
            strengthTier = 8,
            resourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
            thinkTimeMs = 0L
        )
    }

    fun applyPreset(preset: ArenaMatchPreset): Pair<ArenaBotConfig, ArenaBotConfig> {
        return when (preset) {
            ArenaMatchPreset.BALANCED -> {
                val cfg = ArenaBotConfig(
                    engineId = BotEngineId.KOTLIN_CUSTOM,
                    strengthTier = 6,
                    resourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
                    thinkTimeMs = 500L
                )
                cfg to cfg
            }

            ArenaMatchPreset.EFFICIENT_VS_MAX -> {
                val white = ArenaBotConfig(
                    engineId = BotEngineId.KOTLIN_CUSTOM,
                    strengthTier = 7,
                    resourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
                    thinkTimeMs = 800L
                )
                val black = ArenaBotConfig(
                    engineId = BotEngineId.KOTLIN_CUSTOM,
                    strengthTier = 9,
                    resourceProfile = EngineResourceProfile.MAXIMUM_STRENGTH,
                    thinkTimeMs = 1200L
                )
                white to black
            }

            ArenaMatchPreset.BEGINNER_VS_MASTER -> {
                val white = ArenaBotConfig(
                    engineId = BotEngineId.KOTLIN_CUSTOM,
                    strengthTier = 2,
                    resourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
                    thinkTimeMs = 300L
                )
                val black = ArenaBotConfig(
                    engineId = BotEngineId.KOTLIN_CUSTOM,
                    strengthTier = 10,
                    resourceProfile = EngineResourceProfile.MAXIMUM_STRENGTH,
                    thinkTimeMs = 1500L
                )
                white to black
            }

            ArenaMatchPreset.MAX_POWER -> {
                val cfg = ArenaBotConfig(
                    engineId = BotEngineId.KOTLIN_CUSTOM,
                    strengthTier = 10,
                    resourceProfile = EngineResourceProfile.MAXIMUM_STRENGTH,
                    thinkTimeMs = 2000L
                )
                cfg to cfg
            }
        }
    }
}
