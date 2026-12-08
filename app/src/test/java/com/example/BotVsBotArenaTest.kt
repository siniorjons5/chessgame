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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BotVsBotArenaTest {

    @Test
    fun arenaBotConfig_respectsCustomThinkTimeAndUciOptions() {
        val unlimited = ArenaBotConfig(
            engineId = BotEngineId.STOCKFISH_JNI,
            strengthTier = 9,
            resourceProfile = EngineResourceProfile.MAXIMUM_STRENGTH,
            thinkTimeMs = 2500L,
            threads = 4,
            hashMb = 128,
            multiPv = 2,
            limitStrength = false,
            uciElo = 1900
        )
        assertEquals(2500L, unlimited.toResponseProfile().maxThinkTimeMs)
        val nativeOpt = unlimited.toNativeOptions()
        assertFalse(nativeOpt.limitStrength)
        assertNull(nativeOpt.uciElo)
        assertEquals(4, nativeOpt.threads)
        assertEquals(128, nativeOpt.hashMb)
        assertEquals(2, nativeOpt.multiPv)
        assertEquals("Stockfish 17 · سطح 9", unlimited.displayLabel(stockfishAvailable = true))
        assertEquals("Kotlin · سطح 9", unlimited.displayLabel(stockfishAvailable = false))

        val limited = unlimited.copy(limitStrength = true, uciElo = 2150)
        assertTrue(limited.toNativeOptions().limitStrength)
        assertEquals(2150, limited.toNativeOptions().uciElo)
        assertEquals("Stockfish 17 · 2150", limited.displayLabel(stockfishAvailable = true))
    }

    @Test
    fun arenaTelemetry_normalizesWhitePerspectiveEvalCorrectly() {
        // White ahead by +150 cp on White's turn -> +150
        assertEquals(150, BotArenaPolicy.normalizeWhiteEvalCp(PieceColor.WHITE, 150))
        // Black ahead by +220 cp on Black's turn -> -220 from White's perspective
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
    fun arenaPresets_configureDistinctSides() {
        val (whiteKvSf, blackKvSf) = BotArenaPolicy.applyPreset(
            preset = ArenaMatchPreset.KOTLIN_VS_STOCKFISH,
            stockfishAvailable = true,
            maxSafeThreads = 4
        )
        assertEquals(BotEngineId.KOTLIN_CUSTOM, whiteKvSf.engineId)
        assertEquals(BotEngineId.STOCKFISH_JNI, blackKvSf.engineId)
        assertFalse(blackKvSf.limitStrength)

        val (whiteBeg, blackMaster) = BotArenaPolicy.applyPreset(
            preset = ArenaMatchPreset.BEGINNER_VS_MASTER,
            stockfishAvailable = false,
            maxSafeThreads = 4
        )
        assertTrue(whiteBeg.strengthTier < blackMaster.strengthTier)
        assertEquals(BotEngineId.KOTLIN_CUSTOM, blackMaster.engineId)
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
                    profile = cfg.toResponseProfile(),
                    nativeOptions = cfg.toNativeOptions()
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
