package com.example.bot.core

import android.content.Context
import com.example.bot.kotlin.KotlinSearchEngine
import com.example.bot.stockfish.StockfishJniEngine

data class ResolvedEngine(
    val engine: ChessBotEngine,
    val fellBackToKotlin: Boolean
)

/**
 * Central dual-engine registry isolating ViewModel/UI from concrete engine implementations.
 * - [BotEngineId.KOTLIN_CUSTOM]: Pure Kotlin search engine (always available offline).
 * - [BotEngineId.STOCKFISH_JNI]: Official Stockfish 17 native JNI engine with automatic fallback
 *   to [kotlinEngine] whenever native library or NNUE files are unavailable or unhealthy.
 */
class BotEngineRegistry(
    private val kotlinEngine: ChessBotEngine = KotlinSearchEngine(),
    private val stockfishEngine: ChessBotEngine? = null
) {
    val fallbackKotlinEngine: ChessBotEngine
        get() = kotlinEngine

    fun isEngineAvailable(engineId: BotEngineId): Boolean = when (engineId) {
        BotEngineId.KOTLIN_CUSTOM -> kotlinEngine.isAvailable()
        BotEngineId.STOCKFISH_JNI -> stockfishEngine?.isAvailable() == true
    }

    fun stockfishDiagnosticReason(): String? {
        val sf = stockfishEngine ?: return "موتور Stockfish در رجیستری ثبت نشده است"
        return if (sf is StockfishJniEngine) sf.diagnosticReason() else null
    }

    fun resolveEngine(requested: BotEngineId): ResolvedEngine {
        return when (requested) {
            BotEngineId.KOTLIN_CUSTOM -> ResolvedEngine(kotlinEngine, fellBackToKotlin = false)
            BotEngineId.STOCKFISH_JNI -> {
                if (stockfishEngine != null && stockfishEngine.isAvailable()) {
                    ResolvedEngine(stockfishEngine, fellBackToKotlin = false)
                } else {
                    ResolvedEngine(kotlinEngine, fellBackToKotlin = true)
                }
            }
        }
    }

    fun cancelAll() {
        kotlinEngine.cancelCurrentSearch()
        stockfishEngine?.cancelCurrentSearch()
    }

    fun releaseAll() {
        kotlinEngine.release()
        stockfishEngine?.release()
    }

    companion object {
        fun createForAndroid(context: Context): BotEngineRegistry {
            val appCtx = context.applicationContext
            return BotEngineRegistry(
                kotlinEngine = KotlinSearchEngine(),
                stockfishEngine = StockfishJniEngine(context = appCtx)
            )
        }
    }
}
