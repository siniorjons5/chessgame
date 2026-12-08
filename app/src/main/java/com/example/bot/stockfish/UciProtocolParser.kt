package com.example.bot.stockfish

import kotlin.math.abs

data class UciInfoLine(
    val depth: Int,
    val multiPv: Int,
    val scoreCp: Int,
    val isMate: Boolean,
    val mateInMoves: Int?,
    val nodes: Long,
    val timeMs: Long,
    val pvMoves: List<String>,
    val isBound: Boolean
)

data class UciBestMove(
    val bestMoveUci: String,
    val ponderMoveUci: String?
)

/**
 * Pure UCI protocol line parser for official Stockfish 17 output.
 */
object UciProtocolParser {

    private const val MATE_SCORE_BASE = 90_000

    fun parseIdName(line: String): String? {
        val trimmed = line.trim()
        return if (trimmed.startsWith("id name ")) {
            trimmed.removePrefix("id name ").trim()
        } else {
            null
        }
    }

    fun parseBestMove(line: String): UciBestMove? {
        val trimmed = line.trim()
        if (!trimmed.startsWith("bestmove ")) return null
        val tokens = trimmed.split(Regex("\\s+"))
        val best = tokens.getOrNull(1)?.lowercase() ?: return null
        if (best == "(none)" || best == "none" || best.length < 4) return null
        val ponderIdx = tokens.indexOf("ponder")
        val ponder = if (ponderIdx >= 0) tokens.getOrNull(ponderIdx + 1)?.lowercase() else null
        return UciBestMove(bestMoveUci = best, ponderMoveUci = ponder)
    }

    fun parseInfoLine(line: String): UciInfoLine? {
        val trimmed = line.trim()
        if (!trimmed.startsWith("info ")) return null
        val tokens = trimmed.split(Regex("\\s+"))
        if (tokens.size < 4) return null

        var depth = 0
        var multiPv = 1
        var hasScore = false
        var scoreCp = 0
        var isMate = false
        var mateInMoves: Int? = null
        var isBound = false
        var nodes = 0L
        var timeMs = 0L
        val pvMoves = mutableListOf<String>()

        var i = 1
        while (i < tokens.size) {
            when (tokens[i]) {
                "string" -> return null // Informational log line, not search stats
                "depth" -> {
                    depth = tokens.getOrNull(i + 1)?.toIntOrNull() ?: depth
                    i += 2
                }
                "multipv" -> {
                    multiPv = tokens.getOrNull(i + 1)?.toIntOrNull() ?: 1
                    i += 2
                }
                "nodes" -> {
                    nodes = tokens.getOrNull(i + 1)?.toLongOrNull() ?: nodes
                    i += 2
                }
                "time" -> {
                    timeMs = tokens.getOrNull(i + 1)?.toLongOrNull() ?: timeMs
                    i += 2
                }
                "score" -> {
                    val kind = tokens.getOrNull(i + 1)
                    val value = tokens.getOrNull(i + 2)?.toIntOrNull()
                    if (kind == "cp" && value != null) {
                        scoreCp = value
                        hasScore = true
                        isMate = false
                        mateInMoves = null
                        i += 3
                    } else if (kind == "mate" && value != null) {
                        isMate = true
                        mateInMoves = value
                        hasScore = true
                        val sign = if (value >= 0) 1 else -1
                        scoreCp = sign * (MATE_SCORE_BASE - abs(value).coerceAtMost(200) * 100)
                        i += 3
                    } else {
                        i += 1
                    }
                    val nextTok = tokens.getOrNull(i)
                    if (nextTok == "lowerbound" || nextTok == "upperbound") {
                        isBound = true
                        i += 1
                    }
                }
                "pv" -> {
                    i += 1
                    while (i < tokens.size) {
                        pvMoves.add(tokens[i].lowercase())
                        i += 1
                    }
                }
                else -> i += 1
            }
        }

        if (!hasScore || pvMoves.isEmpty()) return null

        return UciInfoLine(
            depth = depth,
            multiPv = multiPv.coerceAtLeast(1),
            scoreCp = scoreCp,
            isMate = isMate,
            mateInMoves = mateInMoves,
            nodes = nodes,
            timeMs = timeMs,
            pvMoves = pvMoves,
            isBound = isBound
        )
    }
}
