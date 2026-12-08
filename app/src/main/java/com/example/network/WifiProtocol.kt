package com.example.network

import com.example.chess.PieceColor
import com.example.chess.PieceType
import org.json.JSONObject

sealed interface WifiMessage {
    data class Hello(val playerName: String) : WifiMessage

    data class GameStart(
        val hostName: String,
        val guestName: String,
        val hostColor: PieceColor,
        val timeControlSeconds: Int
    ) : WifiMessage

    data class Move(
        val fromRow: Int,
        val fromCol: Int,
        val toRow: Int,
        val toCol: Int,
        val promotion: PieceType?,
        val whiteTimeMs: Long,
        val blackTimeMs: Long
    ) : WifiMessage

    data object Resign : WifiMessage
    data object DrawOffer : WifiMessage
    data class DrawResponse(val accepted: Boolean) : WifiMessage
    data object UndoOffer : WifiMessage
    data class UndoResponse(val accepted: Boolean) : WifiMessage
    data object RematchOffer : WifiMessage
    data class RematchResponse(val accepted: Boolean) : WifiMessage
    data class QuickChat(val text: String) : WifiMessage
    data class Sticker(val stickerId: String) : WifiMessage
    data object Ping : WifiMessage
    data object Pong : WifiMessage
}

object WifiProtocol {

    fun encode(message: WifiMessage): String {
        val json = JSONObject()
        when (message) {
            is WifiMessage.Hello -> {
                json.put("type", "HELLO")
                json.put("name", message.playerName)
            }
            is WifiMessage.GameStart -> {
                json.put("type", "GAME_START")
                json.put("hostName", message.hostName)
                json.put("guestName", message.guestName)
                json.put("hostColor", message.hostColor.name)
                json.put("timeSec", message.timeControlSeconds)
            }
            is WifiMessage.Move -> {
                json.put("type", "MOVE")
                json.put("fr", message.fromRow)
                json.put("fc", message.fromCol)
                json.put("tr", message.toRow)
                json.put("tc", message.toCol)
                if (message.promotion != null) {
                    json.put("promo", message.promotion.name)
                }
                json.put("wt", message.whiteTimeMs)
                json.put("bt", message.blackTimeMs)
            }
            WifiMessage.Resign -> json.put("type", "RESIGN")
            WifiMessage.DrawOffer -> json.put("type", "DRAW_OFFER")
            is WifiMessage.DrawResponse -> {
                json.put("type", "DRAW_RESPONSE")
                json.put("accepted", message.accepted)
            }
            WifiMessage.UndoOffer -> json.put("type", "UNDO_OFFER")
            is WifiMessage.UndoResponse -> {
                json.put("type", "UNDO_RESPONSE")
                json.put("accepted", message.accepted)
            }
            WifiMessage.RematchOffer -> json.put("type", "REMATCH_OFFER")
            is WifiMessage.RematchResponse -> {
                json.put("type", "REMATCH_RESPONSE")
                json.put("accepted", message.accepted)
            }
            is WifiMessage.QuickChat -> {
                json.put("type", "CHAT")
                json.put("text", message.text)
            }
            is WifiMessage.Sticker -> {
                json.put("type", "STICKER")
                json.put("id", message.stickerId)
            }
            WifiMessage.Ping -> json.put("type", "PING")
            WifiMessage.Pong -> json.put("type", "PONG")
        }
        return json.toString()
    }

    fun decode(rawLine: String): WifiMessage? {
        return try {
            val json = JSONObject(rawLine)
            when (json.optString("type")) {
                "HELLO" -> WifiMessage.Hello(
                    playerName = json.optString("name", "بازیکن").take(24)
                )
                "GAME_START" -> WifiMessage.GameStart(
                    hostName = json.optString("hostName", "میزبان").take(24),
                    guestName = json.optString("guestName", "مهمان").take(24),
                    hostColor = runCatching { PieceColor.valueOf(json.optString("hostColor")) }
                        .getOrDefault(PieceColor.WHITE),
                    timeControlSeconds = json.optInt("timeSec", 600).coerceIn(0, 7200)
                )
                "MOVE" -> {
                    val promoName = json.optString("promo", "")
                    val promo = if (promoName.isNotEmpty()) {
                        runCatching { PieceType.valueOf(promoName) }.getOrNull()
                    } else null
                    WifiMessage.Move(
                        fromRow = json.getInt("fr"),
                        fromCol = json.getInt("fc"),
                        toRow = json.getInt("tr"),
                        toCol = json.getInt("tc"),
                        promotion = promo,
                        whiteTimeMs = json.optLong("wt", 0L),
                        blackTimeMs = json.optLong("bt", 0L)
                    )
                }
                "RESIGN" -> WifiMessage.Resign
                "DRAW_OFFER" -> WifiMessage.DrawOffer
                "DRAW_RESPONSE" -> WifiMessage.DrawResponse(json.optBoolean("accepted", false))
                "UNDO_OFFER" -> WifiMessage.UndoOffer
                "UNDO_RESPONSE" -> WifiMessage.UndoResponse(json.optBoolean("accepted", false))
                "REMATCH_OFFER" -> WifiMessage.RematchOffer
                "REMATCH_RESPONSE" -> WifiMessage.RematchResponse(json.optBoolean("accepted", false))
                "CHAT" -> WifiMessage.QuickChat(json.optString("text", "").take(160))
                "STICKER" -> WifiMessage.Sticker(json.optString("id", "").take(24))
                "PING" -> WifiMessage.Ping
                "PONG" -> WifiMessage.Pong
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }
}
