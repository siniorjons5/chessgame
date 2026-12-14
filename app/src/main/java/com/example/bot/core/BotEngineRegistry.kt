package com.example.bot.core

import android.content.Context
import com.example.bot.kotlin.KotlinSearchEngine

data class ResolvedEngine(
    val engine: ChessBotEngine,
    val fellBackToDefault: Boolean
)

/**
 * Central modular engine registry isolating ViewModel/UI from concrete Kotlin engine implementations.
 * Supports registering multiple Pure Kotlin engine generations (e.g. Gen 1 vs future Kotlin NNUE Gen 2)
 * with safe fallback to [defaultKotlinEngine] if a saved or requested ID is unavailable.
 */
class BotEngineRegistry(
    private val engines: Map<BotEngineId, ChessBotEngine> = mapOf(
        BotEngineId.KOTLIN_CUSTOM to KotlinSearchEngine()
    ),
    private val defaultEngineId: BotEngineId = BotEngineId.KOTLIN_CUSTOM
) {
    val defaultKotlinEngine: ChessBotEngine
        get() = engines[defaultEngineId]
            ?: engines.values.firstOrNull()
            ?: KotlinSearchEngine()

    fun registeredEngines(): List<ChessBotEngine> = engines.values.toList()

    fun availableEngineIds(): List<BotEngineId> =
        engines.filterValues { it.isAvailable() }.keys.toList()

    fun isEngineAvailable(engineId: BotEngineId): Boolean =
        engines[engineId]?.isAvailable() == true

    fun resolveEngine(requested: BotEngineId): ResolvedEngine {
        val target = engines[requested]
        return if (target != null && target.isAvailable()) {
            ResolvedEngine(engine = target, fellBackToDefault = false)
        } else {
            ResolvedEngine(engine = defaultKotlinEngine, fellBackToDefault = true)
        }
    }

    fun resolveEngineByIdName(engineIdName: String?): ResolvedEngine {
        val parsed = BotEngineId.entries.firstOrNull { it.name == engineIdName }
        return if (parsed != null) {
            resolveEngine(parsed)
        } else {
            ResolvedEngine(engine = defaultKotlinEngine, fellBackToDefault = true)
        }
    }

    fun cancelAll() {
        engines.values.forEach { it.cancelCurrentSearch() }
    }

    fun releaseAll() {
        engines.values.forEach { it.release() }
    }

    companion object {
        fun createForAndroid(@Suppress("UNUSED_PARAMETER") context: Context): BotEngineRegistry {
            return BotEngineRegistry(
                engines = mapOf(
                    BotEngineId.KOTLIN_CUSTOM to KotlinSearchEngine()
                )
            )
        }
    }
}
