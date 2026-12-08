package com.example.bot.adaptive

import com.example.bot.core.BotResponseProfile
import com.example.bot.core.EngineResourceProfile
import com.example.bot.core.NativeEngineOptions
import kotlin.math.pow
import kotlin.math.roundToInt

enum class BotDifficultyMode(val displayNameFa: String, val subtitleFa: String) {
    ADAPTIVE(
        displayNameFa = "تطبیقی هوشمند",
        subtitleFa = "قدرت پاسخ ربات دقیقاً بر اساس امتیاز ۱ تا ۱۰ آخرین حرکت شما تنظیم می‌شود"
    ),
    FIXED(
        displayNameFa = "سطح ثابت",
        subtitleFa = "انتخاب دستی سطح قدرت ربات از ۱ (مبتدی) تا ۱۰ (حداکثر قدرت)"
    )
}

/**
 * Translates a strength tier (1..10) + EngineResourceProfile (Efficient vs Maximum Strength)
 * into concrete execution parameters for both Phase 1 Kotlin engine and Phase 2 Stockfish 17.
 */
object AdaptiveMoveResponsePolicy {

    const val DEFAULT_OPENING_TIER = 5

    /**
     * In Adaptive mode, the bot's reply strength tier mirrors ONLY the player's last move score (1..10).
     * When the bot plays the very first move of the game (as White), uses neutral tier 5.
     */
    fun resolveTierForNextReply(
        mode: BotDifficultyMode,
        fixedTier: Int,
        lastPlayerMoveScore: Int?
    ): Int {
        return when (mode) {
            BotDifficultyMode.ADAPTIVE -> (lastPlayerMoveScore ?: DEFAULT_OPENING_TIER).coerceIn(1, 10)
            BotDifficultyMode.FIXED -> fixedTier.coerceIn(1, 10)
        }
    }

    fun profileForTier(
        tier: Int,
        resourceProfile: EngineResourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH
    ): BotResponseProfile {
        val clamped = tier.coerceIn(1, 10)
        val isMax = resourceProfile == EngineResourceProfile.MAXIMUM_STRENGTH

        val base = when (clamped) {
            1 -> BotResponseProfile(1, maxDepth = 1, maxThinkTimeMs = 120L, evalNoiseCp = 420, candidatePoolSize = 9, useOpeningBook = false, useQuiescence = false)
            2 -> BotResponseProfile(2, maxDepth = 1, maxThinkTimeMs = 150L, evalNoiseCp = 300, candidatePoolSize = 7, useOpeningBook = false, useQuiescence = false)
            3 -> BotResponseProfile(3, maxDepth = 2, maxThinkTimeMs = 200L, evalNoiseCp = 210, candidatePoolSize = 6, useOpeningBook = false, useQuiescence = true)
            4 -> BotResponseProfile(4, maxDepth = 2, maxThinkTimeMs = 260L, evalNoiseCp = 145, candidatePoolSize = 5, useOpeningBook = true, useQuiescence = true)
            5 -> BotResponseProfile(5, maxDepth = 3, maxThinkTimeMs = 350L, evalNoiseCp = 95, candidatePoolSize = 4, useOpeningBook = true, useQuiescence = true)
            6 -> BotResponseProfile(6, maxDepth = 3, maxThinkTimeMs = 480L, evalNoiseCp = 60, candidatePoolSize = 3, useOpeningBook = true, useQuiescence = true)
            7 -> BotResponseProfile(7, maxDepth = 4, maxThinkTimeMs = 650L, evalNoiseCp = 35, candidatePoolSize = 3, useOpeningBook = true, useQuiescence = true)
            8 -> BotResponseProfile(8, maxDepth = 4, maxThinkTimeMs = 850L, evalNoiseCp = 16, candidatePoolSize = 2, useOpeningBook = true, useQuiescence = true)
            9 -> BotResponseProfile(9, maxDepth = 5, maxThinkTimeMs = 1200L, evalNoiseCp = 0, candidatePoolSize = 1, useOpeningBook = true, useQuiescence = true)
            else -> BotResponseProfile(10, maxDepth = 6, maxThinkTimeMs = 1600L, evalNoiseCp = 0, candidatePoolSize = 1, useOpeningBook = true, useQuiescence = true)
        }

        // Apply Maximum Strength vs Efficient Strength resource scaling cleanly
        return if (isMax && clamped >= 7) {
            base.copy(
                maxDepth = (base.maxDepth + 1).coerceAtMost(8),
                maxThinkTimeMs = (base.maxThinkTimeMs * 1.65).toLong().coerceAtMost(3200L),
                resourceProfile = resourceProfile
            )
        } else {
            base.copy(resourceProfile = resourceProfile)
        }
    }

    /**
     * Builds forward-compatible NativeEngineOptions for Phase 2 Stockfish 17:
     * - Efficient Strength: balanced threads & hash for low battery/heat
     * - Maximum Strength: high usable threads (leaving 1 core for Android UI) & larger hash,
     *   with UCI_LimitStrength disabled by default unless user explicitly selects a limited tier.
     */
    fun nativeOptionsFor(
        resourceProfile: EngineResourceProfile,
        availableCores: Int = Runtime.getRuntime().availableProcessors()
    ): NativeEngineOptions {
        val safeCores = availableCores.coerceAtLeast(1)
        return when (resourceProfile) {
            EngineResourceProfile.EFFICIENT_STRENGTH -> NativeEngineOptions(
                resourceProfile = resourceProfile,
                limitStrength = false,
                uciElo = null,
                threads = (safeCores / 2).coerceIn(1, 2),
                hashMb = 32,
                multiPv = 1
            )
            EngineResourceProfile.MAXIMUM_STRENGTH -> NativeEngineOptions(
                resourceProfile = resourceProfile,
                limitStrength = false,
                uciElo = null,
                threads = (safeCores - 1).coerceIn(1, 6),
                hashMb = 128,
                multiPv = 1
            )
        }
    }

    fun tierTitleFa(tier: Int): String = when (tier.coerceIn(1, 10)) {
        1 -> "تازه‌کار (۱)"
        2 -> "مبتدی (۲)"
        3 -> "آماتور (۳)"
        4 -> "علاقه‌مند (۴)"
        5 -> "متوسط (۵)"
        6 -> "باشگاهی (۶)"
        7 -> "جدی (۷)"
        8 -> "پیشرفته (۸)"
        9 -> "استادانه (۹)"
        else -> "حداکثر (۱۰)"
    }

    fun approximateEloForTier(tier: Int): Int = when (tier.coerceIn(1, 10)) {
        1 -> 600
        2 -> 750
        3 -> 900
        4 -> 1050
        5 -> 1200
        6 -> 1380
        7 -> 1550
        8 -> 1720
        9 -> 1900
        else -> 2050
    }

    /**
     * Standard Elo rating delta after a completed bot match (score: 1.0 win, 0.5 draw, 0.0 loss).
     */
    fun calculateEloDelta(
        playerElo: Int,
        opponentElo: Int,
        actualScore: Double,
        gamesPlayed: Int
    ): Int {
        val kFactor = if (gamesPlayed < 15) 32.0 else 20.0
        val expected = 1.0 / (1.0 + 10.0.pow((opponentElo - playerElo) / 400.0))
        return (kFactor * (actualScore - expected)).roundToInt()
    }
}
