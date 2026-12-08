package com.example

import com.example.bot.adaptive.AdaptiveMoveResponsePolicy
import com.example.bot.core.BotEngineId
import com.example.bot.core.BotEngineRegistry
import com.example.bot.core.BotMoveRequest
import com.example.bot.core.EngineResourceProfile
import com.example.bot.core.FenConverter
import com.example.bot.core.NativeEngineOptions
import com.example.bot.stockfish.StockfishJniEngine
import com.example.bot.stockfish.StockfishNnueManager
import com.example.bot.stockfish.StockfishProcessTransport
import com.example.bot.stockfish.UciProtocolParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class StockfishPhase2Test {

    private class FakeStockfishTransport(
        private val libraryLoaded: Boolean = true,
        private val scriptedBestMove: String = "d1d8",
        private val scriptedScoreCp: Int = 450,
        private val scriptedMultiPvLines: List<String> = emptyList()
    ) : StockfishProcessTransport {

        val sentCommands = mutableListOf<String>()
        private val outQueue = LinkedBlockingQueue<String>()
        private var running = false

        override fun isNativeLibraryLoaded(): Boolean = libraryLoaded

        override fun start(workingDir: String): Boolean {
            if (!libraryLoaded) return false
            running = true
            return true
        }

        override fun sendCommand(command: String): Boolean {
            if (!running) return false
            sentCommands.add(command)
            when {
                command == "uci" -> {
                    outQueue.offer("id name Stockfish 17")
                    outQueue.offer("id author the Stockfish developers")
                    outQueue.offer("uciok")
                }
                command == "isready" -> {
                    outQueue.offer("readyok")
                }
                command.startsWith("go ") -> {
                    if (scriptedMultiPvLines.isNotEmpty()) {
                        scriptedMultiPvLines.forEach { outQueue.offer(it) }
                    } else {
                        outQueue.offer("info depth 16 multipv 1 score cp $scriptedScoreCp nodes 124000 time 180 pv $scriptedBestMove")
                    }
                    outQueue.offer("bestmove $scriptedBestMove")
                }
                command == "stop" -> {
                    // Recorded in sentCommands for verification
                }
                command == "quit" -> {
                    running = false
                }
            }
            return true
        }

        override fun readLine(timeoutMs: Long): String? {
            return outQueue.poll(timeoutMs, TimeUnit.MILLISECONDS)
        }

        override fun isRunning(): Boolean = running

        override fun shutdown() {
            running = false
            outQueue.clear()
        }
    }

    @Test
    fun uciProtocolParserParsesInfoMateBestMoveAndId() {
        assertEquals("Stockfish 17", UciProtocolParser.parseIdName("id name Stockfish 17"))

        val cpInfo = UciProtocolParser.parseInfoLine(
            "info depth 19 seldepth 26 multipv 1 score cp 48 nodes 310000 nps 1500000 time 206 pv e2e4 e7e5 g1f3"
        )
        assertNotNull(cpInfo)
        assertEquals(19, cpInfo!!.depth)
        assertEquals(1, cpInfo.multiPv)
        assertEquals(48, cpInfo.scoreCp)
        assertFalse(cpInfo.isMate)
        assertEquals(310000L, cpInfo.nodes)
        assertEquals(listOf("e2e4", "e7e5", "g1f3"), cpInfo.pvMoves)

        val mateWin = UciProtocolParser.parseInfoLine(
            "info depth 12 multipv 1 score mate 2 nodes 4000 pv a1a8 a8a8 e1e8"
        )
        assertNotNull(mateWin)
        assertTrue(mateWin!!.isMate)
        assertEquals(2, mateWin.mateInMoves)
        assertTrue(mateWin.scoreCp > 85_000)

        val mateLoss = UciProtocolParser.parseInfoLine(
            "info depth 10 multipv 1 score mate -3 nodes 2000 pv e1f1"
        )
        assertNotNull(mateLoss)
        assertTrue(mateLoss!!.scoreCp < -85_000)

        val best = UciProtocolParser.parseBestMove("bestmove d1d8 ponder a8d8")
        assertNotNull(best)
        assertEquals("d1d8", best!!.bestMoveUci)
        assertEquals("a8d8", best.ponderMoveUci)

        assertNull(UciProtocolParser.parseBestMove("bestmove (none)"))
    }

    @Test
    fun stockfishJniEngineExecutesRealUciProtocolWithLimitStrengthDisabledByDefault() = runBlocking {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "sf17_test_dir").apply { mkdirs() }
        val transport = FakeStockfishTransport(scriptedBestMove = "d1d8", scriptedScoreCp = 950)
        val engine = StockfishJniEngine(
            transport = transport,
            nnueDirProvider = { tempDir },
            assetAvailabilityChecker = { true },
            maxSafeHashMbProvider = { 64 }
        )

        val mateState = FenConverter.fromFen("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1")
        val profile = AdaptiveMoveResponsePolicy.profileForTier(10, EngineResourceProfile.MAXIMUM_STRENGTH)
        val options = NativeEngineOptions(
            resourceProfile = EngineResourceProfile.MAXIMUM_STRENGTH,
            limitStrength = false,
            uciElo = null,
            threads = 4,
            hashMb = 128, // Should clamp safely to 64MB via maxSafeHashMbProvider
            multiPv = 1
        )

        val result = engine.findBestMove(BotMoveRequest(mateState, profile, options))
        assertNotNull(result)
        assertEquals("d1d8", result!!.selectedMoveUci)
        assertEquals(16, result.depthReached)
        assertEquals(124000L, result.nodesSearched)
        assertEquals("Stockfish 17", engine.detectedEngineName)

        // Verify exact official UCI protocol & default disabled UCI_LimitStrength
        assertTrue(transport.sentCommands.contains("uci"))
        assertTrue(transport.sentCommands.contains("setoption name EvalFile value ${StockfishNnueManager.BIG_NET_NAME}"))
        assertTrue(transport.sentCommands.contains("setoption name EvalFileSmall value ${StockfishNnueManager.SMALL_NET_NAME}"))
        assertTrue(transport.sentCommands.contains("setoption name UCI_LimitStrength value false"))
        assertFalse(
            "UCI_Elo must NOT be sent unless user explicitly enables UCI_LimitStrength",
            transport.sentCommands.any { it.startsWith("setoption name UCI_Elo") }
        )
        assertTrue(transport.sentCommands.contains("setoption name Hash value 64"))
        assertTrue(transport.sentCommands.any { it.startsWith("position fen 6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1") })
        assertTrue(transport.sentCommands.any { it.startsWith("go movetime ") })

        // Verify explicit user-enabled UCI_LimitStrength sends UCI_Elo
        val limitedOptions = options.copy(limitStrength = true, uciElo = 1950)
        val limitedResult = engine.findBestMove(BotMoveRequest(mateState, profile, limitedOptions))
        assertNotNull(limitedResult)
        assertTrue(transport.sentCommands.contains("setoption name UCI_LimitStrength value true"))
        assertTrue(transport.sentCommands.contains("setoption name UCI_Elo value 1950"))

        // Verify cancel sends stop immediately
        engine.cancelCurrentSearch()
        assertTrue(transport.sentCommands.contains("stop"))

        engine.release()
        assertFalse(transport.isRunning())
    }

    @Test
    fun registryAutomaticallyFallsBackToKotlinWhenStockfishNativeLibraryMissing() {
        val unavailableTransport = FakeStockfishTransport(libraryLoaded = false)
        val sfEngine = StockfishJniEngine(
            transport = unavailableTransport,
            nnueDirProvider = { null },
            assetAvailabilityChecker = { false }
        )
        val registry = BotEngineRegistry(stockfishEngine = sfEngine)
        assertFalse(registry.isEngineAvailable(BotEngineId.STOCKFISH_JNI))
        val resolved = registry.resolveEngine(BotEngineId.STOCKFISH_JNI)
        assertTrue(resolved.fellBackToKotlin)
        assertEquals(BotEngineId.KOTLIN_CUSTOM, resolved.engine.engineId)
    }
}
