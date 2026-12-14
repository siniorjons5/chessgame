package com.example

import com.example.bot.arena.ArenaBotConfig
import com.example.bot.arena.ArenaMatchPreset
import com.example.bot.arena.BotArenaPolicy
import com.example.bot.arena.BotVsBotTelemetry
import com.example.bot.core.BotEngineId
import com.example.bot.core.BotMoveRequest
import com.example.bot.core.EngineResourceProfile
import com.example.bot.kotlin.KotlinSearchEngine
import com.example.chess.ChessEngine
import com.example.chess.PieceColor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BotVsBotArenaTest {

    @Test
    fun arenaBotConfig_respectsCustomThinkTimeAndClamping() {
        val config = ArenaBotConfig(
            engineId = BotEngineId.KOTLIN_CUSTOM,
            strengthTier = 9,
            resourceProfile = EngineResourceProfile.MAXIMUM_STRENGTH,
            thinkTimeMs = 2500L
        )
        assertEquals(2500L, config.toResponseProfile().maxThinkTimeMs)
        assertEquals("Kotlin · سطح 9", config.displayLabel())

        val clamped = config.copy(strengthTier = 99, thinkTimeMs = -50L).clamped()
        assertEquals(10, clamped.strengthTier)
        assertEquals(0L, clamped.thinkTimeMs)
    }

    @Test
    fun arenaTelemetry_normalizesWhitePerspectiveEvalCorrectly() {
        assertEquals(150, BotArenaPolicy.normalizeWhiteEvalCp(PieceColor.WHITE, 150))
        assertEquals(-220, BotArenaPolicy.normalizeWhiteEvalCp(PieceColor.BLACK, 220))

        val whiteAdvantage = BotVsBotTelemetry(
            moverColor = PieceColor.WHITE,
            engineLabel = "Kotlin · سطح 7",
            moveNotation = "e4",
            whiteEvalCp = 140,
            depthReached = 4,
            nodesSearched = 1200L,
            elapsedMs = 45L,
            fromOpeningBook = false
        )
        assertEquals("+1.4", whiteAdvantage.formattedScore())
        assertTrue(whiteAdvantage.whiteAdvantageFraction() > 0.6f)

        val blackMate = whiteAdvantage.copy(whiteEvalCp = -30_000)
        assertEquals("-M", blackMate.formattedScore())
        assertTrue(blackMate.whiteAdvantageFraction() < 0.1f)
    }

    @Test
    fun arenaPresets_configureDistinctSidesForKotlinArena() {
        val (whiteEffMax, blackEffMax) = BotArenaPolicy.applyPreset(ArenaMatchPreset.EFFICIENT_VS_MAX)
        assertEquals(BotEngineId.KOTLIN_CUSTOM, whiteEffMax.engineId)
        assertEquals(BotEngineId.KOTLIN_CUSTOM, blackEffMax.engineId)
        assertEquals(EngineResourceProfile.EFFICIENT_STRENGTH, whiteEffMax.resourceProfile)
        assertEquals(EngineResourceProfile.MAXIMUM_STRENGTH, blackEffMax.resourceProfile)

        val (whiteBeg, blackMaster) = BotArenaPolicy.applyPreset(ArenaMatchPreset.BEGINNER_VS_MASTER)
        assertTrue(whiteBeg.strengthTier < blackMaster.strengthTier)
        assertEquals(BotEngineId.KOTLIN_CUSTOM, blackMaster.engineId)

        val (whiteMax, blackMax) = BotArenaPolicy.applyPreset(ArenaMatchPreset.MAX_POWER)
        assertEquals(10, whiteMax.strengthTier)
        assertEquals(10, blackMax.strengthTier)
    }

    @Test
    fun kotlinVsKotlinArena_playsMultipleLegalPliesWithDifferentConfigs() = runBlocking {
        val engine = KotlinSearchEngine()
        val whiteConfig = ArenaBotConfig(
            engineId = BotEngineId.KOTLIN_CUSTOM,
            strengthTier = 2,
            thinkTimeMs = 150L
        )
        val blackConfig = ArenaBotConfig(
            engineId = BotEngineId.KOTLIN_CUSTOM,
            strengthTier = 6,
            thinkTimeMs = 250L
        )

        var state = ChessEngine.initialState()
        repeat(4) { ply ->
            val cfg = if (state.turn == PieceColor.WHITE) whiteConfig else blackConfig
            val result = engine.findBestMove(
                BotMoveRequest(
                    boardState = state,
                    profile = cfg.toResponseProfile()
                )
            )
            assertNotNull("Expected move on ply $ply", result)
            val chosen = result!!.selectedMove
            val next = ChessEngine.applyMove(state, chosen.from, chosen.to, chosen.promotion)
            assertNotNull("Chosen move must be legal on ply $ply", next)
            state = next!!
        }

        assertEquals(4, state.history.size)
        assertEquals(PieceColor.WHITE, state.turn)
    }
}
