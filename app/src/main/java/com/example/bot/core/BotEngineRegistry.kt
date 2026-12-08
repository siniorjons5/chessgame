package com.example.bot.core

import com.example.bot.kotlin.KotlinSearchEngine

data class ResolvedEngine(
    val engine: ChessBotEngine,
    val fellBackToKotlin: Boolean
)

/**
 * Central dual-engine registry isolating ViewModel/UI from concrete engine implementations.
 * Phase 1 provides [KotlinSearchEngine].
 * Phase 2 will register official Stockfish 17 JNI engine here with zero ViewModel/UI rewrite.
 */
class BotEngineRegistry(
    private val kotlinEngine: ChessBotEngine = KotlinSearchEngine(),
    private val stockfishEngine: ChessBotEngine? = null
) {
    fun isEngineAvailable(engineId: BotEngineId): Boolean = when (engineId) {
        BotEngineId.KOTLIN_CUSTOM -> kotlinEngine.isAvailable()
        BotEngineId.STOCKFISH_JNI -> stockfishEngine?.isAvailable() == true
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
}
