package com.example.bot.stockfish

import android.app.ActivityManager
import android.content.Context
import com.example.bot.core.BotEngineId
import com.example.bot.core.BotMoveRequest
import com.example.bot.core.BotMoveResult
import com.example.bot.core.ChessBotEngine
import com.example.bot.core.FenConverter
import com.example.bot.core.NativeEngineOptions
import com.example.bot.core.PositionEvaluationResult
import com.example.bot.core.ScoredCandidateMove
import com.example.chess.BoardState
import com.example.chess.ChessEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.exp
import kotlin.random.Random

/**
 * Official Stockfish 17 Native UCI Engine (`libstockfish_jni.so` + official NNUE networks).
 *
 * Implements [ChessBotEngine] cleanly for Phase 2 with:
 * - Real, complete UCI protocol (`uci`, `setoption`, `isready`, `position fen`, `go`, `stop`, `quit`)
 * - `UCI_LimitStrength` OFF by default (only enabled if explicitly requested in [NativeEngineOptions])
 * - Dynamic management of `Threads`, `Hash` (RAM-clamped), `MultiPV`, and think time
 * - Clean search cancellation (`stop`) and hard timeout watchdog
 * - Safe failure marking so [com.example.bot.core.BotEngineRegistry] / ViewModel falls back to Kotlin engine
 */
class StockfishJniEngine(
    private val context: Context? = null,
    private val transport: StockfishProcessTransport = StockfishNativeBridge,
    private val nnueDirProvider: () -> File? = { context?.let { StockfishNnueManager.ensureExtractedAndVerified(it) } },
    private val assetAvailabilityChecker: () -> Boolean = { context?.let { StockfishNnueManager.hasBundledAssets(it) } ?: true },
    private val maxSafeHashMbProvider: () -> Int = { computeSafeMaxHashMb(context) },
    private val random: Random = Random.Default
) : ChessBotEngine {

    override val engineId: BotEngineId = BotEngineId.STOCKFISH_JNI
    override val displayNameFa: String = engineId.displayNameFa

    private val uciMutex = Mutex()
    private val cancelRequested = AtomicBoolean(false)
    private val healthy = AtomicBoolean(true)

    @Volatile
    private var initialized = false

    @Volatile
    var detectedEngineName: String = StockfishNnueManager.STOCKFISH_VERSION_LABEL
        private set

    @Volatile
    private var runtimeFailureReason: String? = null

    // Track applied UCI options so we only send changed values + isready when needed
    private var appliedThreads: Int? = null
    private var appliedHashMb: Int? = null
    private var appliedMultiPv: Int? = null
    private var appliedLimitStrength: Boolean? = null
    private var appliedUciElo: Int? = null

    override fun isAvailable(): Boolean {
        return healthy.get() && transport.isNativeLibraryLoaded() && assetAvailabilityChecker()
    }

    fun diagnosticReason(): String? {
        if (!transport.isNativeLibraryLoaded()) {
            return "خطای لود کتابخانه بومی (libstockfish_jni.so): ${transport.lastLoadError() ?: "UnsatisfiedLinkError"}"
        }
        val assetError = context?.let { StockfishNnueManager.diagnoseBundledAssets(it) }
        if (assetError != null) return assetError
        if (!assetAvailabilityChecker()) {
            return "فایل‌های رسمی NNUE در بسته برنامه موجود نیستند"
        }
        if (!healthy.get()) {
            return runtimeFailureReason ?: "موتور Stockfish 17 در زمان اجرا متوقف شد"
        }
        return null
    }

    override fun cancelCurrentSearch() {
        cancelRequested.set(true)
        if (transport.isRunning()) {
            transport.sendCommand("stop")
        }
    }

    override fun release() {
        cancelRequested.set(true)
        initialized = false
        resetAppliedOptions()
        transport.shutdown()
    }

    override suspend fun findBestMove(request: BotMoveRequest): BotMoveResult? = withContext(Dispatchers.IO) {
        val state = request.boardState
        if (state.status.isGameOver || !isAvailable()) return@withContext null

        val allLegal = ChessEngine.allLegalMoves(state)
        if (allLegal.isEmpty()) return@withContext null
        if (allLegal.size == 1) {
            val only = allLegal[0]
            return@withContext BotMoveResult(
                selectedMove = only,
                selectedMoveUci = FenConverter.moveToUci(only),
                evalCp = 0,
                depthReached = 1,
                nodesSearched = 1L,
                elapsedMs = 1L
            )
        }

        uciMutex.withLock {
            cancelRequested.set(false)
            val startMs = System.currentTimeMillis()
            if (!ensureInitializedLocked()) return@withContext null

            val profile = request.profile
            val nativeOpts = request.nativeOptions

            // Honor user requirement:
            // - UCI_LimitStrength is OFF by default and UCI_Elo is NOT used unless explicitly enabled.
            // - For tiers 9-10 (or explicit limitStrength=true), use requested MultiPV (default 1) and full strength.
            // - For controlled lower tiers (1..8) without UCI_LimitStrength, use MultiPV candidate pool sampling
            //   so Stockfish 17 still evaluates with real NNUE while responding accurately to the requested tier.
            val useControlledMultiPvPool = !nativeOpts.limitStrength && profile.candidatePoolSize > 1 && profile.strengthTier <= 8
            val effectiveMultiPv = if (useControlledMultiPvPool) {
                profile.candidatePoolSize.coerceIn(2, 6).coerceAtMost(allLegal.size)
            } else {
                nativeOpts.multiPv.coerceIn(1, 5).coerceAtMost(allLegal.size)
            }

            if (!applyOptionsLocked(nativeOpts, effectiveMultiPv)) return@withContext null

            val fen = FenConverter.toFen(state)
            if (!transport.sendCommand("position fen $fen")) {
                markUnhealthyLocked()
                return@withContext null
            }

            val movetimeMs = profile.maxThinkTimeMs.coerceIn(80L, 15_000L)
            val goCommand = if (useControlledMultiPvPool) {
                // Keep lower adaptive/fixed tiers crisp while evaluating MultiPV lines accurately
                val targetDepth = (profile.maxDepth + 2).coerceIn(2, 12)
                "go depth $targetDepth movetime $movetimeMs"
            } else {
                // Full unrestricted NNUE search within movetime budget (no artificial depth cap!)
                "go movetime $movetimeMs"
            }

            val searchOutput = executeGoSearchLocked(
                goCommand = goCommand,
                hardTimeoutMs = movetimeMs + 2800L
            ) ?: return@withContext null

            val rankedCandidates = buildRankedCandidates(state, searchOutput.latestByMultiPv)
            val chosen = if (useControlledMultiPvPool && rankedCandidates.isNotEmpty()) {
                chooseFromMultiPvPool(rankedCandidates, profile.evalNoiseCp)
            } else {
                val bestUci = searchOutput.bestMove.bestMoveUci
                val bestMove = FenConverter.uciToLegalMove(state, bestUci)
                    ?: rankedCandidates.firstOrNull()?.move
                    ?: return@withContext null
                val bestInfo = searchOutput.latestByMultiPv[1]
                ScoredCandidateMove(
                    move = bestMove,
                    uci = FenConverter.moveToUci(bestMove),
                    scoreCp = bestInfo?.scoreCp ?: 0
                )
            }

            val topInfo = searchOutput.latestByMultiPv[1]
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)

            BotMoveResult(
                selectedMove = chosen.move,
                selectedMoveUci = chosen.uci,
                evalCp = chosen.scoreCp,
                depthReached = topInfo?.depth ?: searchOutput.maxDepthSeen,
                nodesSearched = topInfo?.nodes ?: searchOutput.maxNodesSeen,
                elapsedMs = elapsed,
                fromOpeningBook = false
            )
        }
    }

    override suspend fun evaluatePosition(
        boardState: BoardState,
        maxDepth: Int,
        maxTimeMs: Long
    ): PositionEvaluationResult? = withContext(Dispatchers.IO) {
        if (boardState.status.isGameOver || !isAvailable()) return@withContext null

        uciMutex.withLock {
            cancelRequested.set(false)
            if (!ensureInitializedLocked()) return@withContext null

            // Deterministic zero-noise evaluation: MultiPV = 1, UCI_LimitStrength = false
            val evalOptions = NativeEngineOptions(
                limitStrength = false,
                uciElo = null,
                threads = (appliedThreads ?: 2).coerceIn(1, 2),
                hashMb = (appliedHashMb ?: 32).coerceIn(16, 64),
                multiPv = 1
            )
            if (!applyOptionsLocked(evalOptions, effectiveMultiPv = 1)) return@withContext null

            val fen = FenConverter.toFen(boardState)
            if (!transport.sendCommand("position fen $fen")) {
                markUnhealthyLocked()
                return@withContext null
            }

            // Stockfish 17 easily reaches depth 8-12 in 150-240ms with full NNUE accuracy
            val sfEvalDepth = (maxDepth + 6).coerceIn(6, 14)
            val sfEvalTimeMs = maxTimeMs.coerceIn(80L, 1200L)
            val searchOutput = executeGoSearchLocked(
                goCommand = "go depth $sfEvalDepth movetime $sfEvalTimeMs",
                hardTimeoutMs = sfEvalTimeMs + 2000L
            ) ?: return@withContext null

            val bestUci = searchOutput.bestMove.bestMoveUci
            val bestMove = FenConverter.uciToLegalMove(boardState, bestUci) ?: return@withContext null
            val topInfo = searchOutput.latestByMultiPv[1]
            val evalCp = topInfo?.scoreCp ?: 0
            val candidate = ScoredCandidateMove(bestMove, FenConverter.moveToUci(bestMove), evalCp)

            PositionEvaluationResult(
                bestMove = bestMove,
                bestMoveUci = candidate.uci,
                bestEvalCp = evalCp,
                candidates = listOf(candidate),
                depthReached = topInfo?.depth ?: searchOutput.maxDepthSeen,
                nodesSearched = topInfo?.nodes ?: searchOutput.maxNodesSeen
            )
        }
    }

    private fun ensureInitializedLocked(): Boolean {
        if (initialized && transport.isRunning()) return true

        val nnueDir = nnueDirProvider()
        if (nnueDir == null || !nnueDir.exists()) {
            runtimeFailureReason = "استخراج یا تأیید SHA-256 فایل‌های NNUE ناموفق بود (فضای آزاد دستگاه را بررسی کنید)"
            healthy.set(false)
            return false
        }

        if (!transport.start(nnueDir.absolutePath)) {
            runtimeFailureReason = "راه‌اندازی رشته بومی Stockfish ناموفق بود: ${transport.lastLoadError() ?: ""}".trim()
            healthy.set(false)
            return false
        }

        if (!transport.sendCommand("uci")) {
            runtimeFailureReason = "ارسال دستور UCI به موتور ناموفق بود"
            markUnhealthyLocked()
            return false
        }

        if (!awaitTokenLocked(expectedToken = "uciok", timeoutMs = 4500L, captureIdName = true)) {
            runtimeFailureReason = "پاسخ uciok از Stockfish 17 دریافت نشد"
            markUnhealthyLocked()
            return false
        }

        // Explicitly confirm both official Stockfish 17 NNUE network names and wait for readyok
        transport.sendCommand("setoption name EvalFile value ${StockfishNnueManager.BIG_NET_NAME}")
        transport.sendCommand("setoption name EvalFileSmall value ${StockfishNnueManager.SMALL_NET_NAME}")
        transport.sendCommand("setoption name UCI_LimitStrength value false")
        appliedLimitStrength = false
        appliedUciElo = null

        if (!waitReadyLocked(timeoutMs = 6000L)) {
            runtimeFailureReason = "بارگذاری شبکه‌های NNUE یا پاسخ readyok با خطا مواجه شد"
            markUnhealthyLocked()
            return false
        }

        initialized = true
        return true
    }

    private fun applyOptionsLocked(options: NativeEngineOptions, effectiveMultiPv: Int): Boolean {
        val availableCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val safeThreads = options.threads.coerceIn(1, (availableCores - 1).coerceAtLeast(1).coerceAtMost(8))
        val safeHash = options.hashMb.coerceIn(16, maxSafeHashMbProvider().coerceAtLeast(16))
        val safeMultiPv = effectiveMultiPv.coerceIn(1, 6)
        val safeLimitStrength = options.limitStrength && options.uciElo != null
        val safeUciElo = if (safeLimitStrength) options.uciElo!!.coerceIn(1320, 3190) else null

        var changed = false

        if (appliedThreads != safeThreads) {
            if (!transport.sendCommand("setoption name Threads value $safeThreads")) {
                markUnhealthyLocked()
                return false
            }
            appliedThreads = safeThreads
            changed = true
        }

        if (appliedHashMb != safeHash) {
            if (!transport.sendCommand("setoption name Hash value $safeHash")) {
                markUnhealthyLocked()
                return false
            }
            appliedHashMb = safeHash
            changed = true
        }

        if (appliedMultiPv != safeMultiPv) {
            if (!transport.sendCommand("setoption name MultiPV value $safeMultiPv")) {
                markUnhealthyLocked()
                return false
            }
            appliedMultiPv = safeMultiPv
            changed = true
        }

        if (appliedLimitStrength != safeLimitStrength) {
            if (!transport.sendCommand("setoption name UCI_LimitStrength value $safeLimitStrength")) {
                markUnhealthyLocked()
                return false
            }
            appliedLimitStrength = safeLimitStrength
            changed = true
        }

        if (safeLimitStrength && appliedUciElo != safeUciElo) {
            if (!transport.sendCommand("setoption name UCI_Elo value $safeUciElo")) {
                markUnhealthyLocked()
                return false
            }
            appliedUciElo = safeUciElo
            changed = true
        } else if (!safeLimitStrength) {
            appliedUciElo = null
        }

        if (changed && !waitReadyLocked(timeoutMs = 5000L)) {
            markUnhealthyLocked()
            return false
        }
        return true
    }

    private data class GoSearchOutput(
        val bestMove: UciBestMove,
        val latestByMultiPv: Map<Int, UciInfoLine>,
        val maxDepthSeen: Int,
        val maxNodesSeen: Long
    )

    private fun executeGoSearchLocked(
        goCommand: String,
        hardTimeoutMs: Long
    ): GoSearchOutput? {
        if (!transport.sendCommand(goCommand)) {
            markUnhealthyLocked()
            return null
        }

        val deadline = System.currentTimeMillis() + hardTimeoutMs
        var stopSent = false
        val latestByMultiPv = LinkedHashMap<Int, UciInfoLine>()
        var maxDepth = 1
        var maxNodes = 0L

        while (true) {
            val now = System.currentTimeMillis()
            val remaining = deadline - now

            if ((cancelRequested.get() || remaining <= 0L) && !stopSent) {
                transport.sendCommand("stop")
                stopSent = true
            }

            val pollTimeout = if (stopSent) 1500L else remaining.coerceIn(50L, 400L)
            val line = transport.readLine(pollTimeout)

            if (line == null) {
                if (stopSent) {
                    // Engine did not return bestmove within grace period after stop -> reset cleanly
                    markUnhealthyLocked()
                    return null
                }
                continue
            }

            val best = UciProtocolParser.parseBestMove(line)
            if (best != null) {
                if (cancelRequested.get()) return null
                return GoSearchOutput(
                    bestMove = best,
                    latestByMultiPv = latestByMultiPv,
                    maxDepthSeen = maxDepth,
                    maxNodesSeen = maxNodes
                )
            }

            val info = UciProtocolParser.parseInfoLine(line)
            if (info != null) {
                if (info.depth > maxDepth) maxDepth = info.depth
                if (info.nodes > maxNodes) maxNodes = info.nodes
                val prev = latestByMultiPv[info.multiPv]
                if (prev == null || info.depth >= prev.depth || !info.isBound) {
                    latestByMultiPv[info.multiPv] = info
                }
            }
        }
    }

    private fun waitReadyLocked(timeoutMs: Long): Boolean {
        if (!transport.sendCommand("isready")) return false
        return awaitTokenLocked(expectedToken = "readyok", timeoutMs = timeoutMs, captureIdName = false)
    }

    private fun awaitTokenLocked(
        expectedToken: String,
        timeoutMs: Long,
        captureIdName: Boolean
    ): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            val remaining = deadline - System.currentTimeMillis()
            if (remaining <= 0L) return false
            val line = transport.readLine(remaining.coerceAtMost(500L)) ?: continue
            val trimmed = line.trim()
            if (captureIdName) {
                UciProtocolParser.parseIdName(trimmed)?.let { detectedEngineName = it }
            }
            if (trimmed == expectedToken) return true
        }
    }

    private fun buildRankedCandidates(
        state: BoardState,
        latestByMultiPv: Map<Int, UciInfoLine>
    ): List<ScoredCandidateMove> {
        val result = mutableListOf<ScoredCandidateMove>()
        val seenUci = HashSet<String>()
        latestByMultiPv.entries.sortedBy { it.key }.forEach { (_, info) ->
            val uci = info.pvMoves.firstOrNull() ?: return@forEach
            if (!seenUci.add(uci)) return@forEach
            val move = FenConverter.uciToLegalMove(state, uci) ?: return@forEach
            result.add(ScoredCandidateMove(move, FenConverter.moveToUci(move), info.scoreCp))
        }
        return result.sortedByDescending { it.scoreCp }
    }

    private fun chooseFromMultiPvPool(
        candidates: List<ScoredCandidateMove>,
        evalNoiseCp: Int
    ): ScoredCandidateMove {
        if (candidates.size == 1 || evalNoiseCp <= 0) return candidates.first()
        val bestScore = candidates.first().scoreCp
        // Never miss a forced mate-in-N by selecting a random line if mate is found at tier >= 5
        if (bestScore > 85_000 && evalNoiseCp <= 110) return candidates.first()

        val temp = evalNoiseCp.coerceAtLeast(18).toDouble()
        val weights = DoubleArray(candidates.size)
        var total = 0.0
        for (i in candidates.indices) {
            val diff = (candidates[i].scoreCp - bestScore).coerceAtLeast(-1200)
            val w = exp(diff / temp)
            weights[i] = w
            total += w
        }
        var roll = random.nextDouble() * total
        for (i in candidates.indices) {
            roll -= weights[i]
            if (roll <= 0.0) return candidates[i]
        }
        return candidates.first()
    }

    private fun markUnhealthyLocked() {
        healthy.set(false)
        initialized = false
        resetAppliedOptions()
        transport.shutdown()
    }

    private fun resetAppliedOptions() {
        appliedThreads = null
        appliedHashMb = null
        appliedMultiPv = null
        appliedLimitStrength = null
        appliedUciElo = null
    }

    companion object {
        fun computeSafeMaxHashMb(context: Context?): Int {
            if (context == null) return 128
            return try {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                    ?: return 128
                val info = ActivityManager.MemoryInfo()
                am.getMemoryInfo(info)
                val availMb = (info.availMem / (1024L * 1024L)).toInt()
                // Reserve RAM for Android UI + 75MB NNUE networks; never exceed 1/6 of available RAM or 256MB
                (availMb / 6).coerceIn(16, 256)
            } catch (_: Throwable) {
                128
            }
        }
    }
}
