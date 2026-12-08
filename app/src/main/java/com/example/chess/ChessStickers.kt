package com.example.chess

data class ChessSticker(
    val id: String,
    val emoji: String,
    val labelFa: String
)

object ChessStickers {
    val all: List<ChessSticker> = listOf(
        ChessSticker("crown", "👑", "شاهانه!"),
        ChessSticker("fire", "🔥", "حرکت آتشی"),
        ChessSticker("think", "🤔", "بذار فکر کنم"),
        ChessSticker("shock", "😱", "اوه نه!"),
        ChessSticker("clap", "👏", "آفرین"),
        ChessSticker("laugh", "😂", "خنده"),
        ChessSticker("swords", "⚔️", "حمله!"),
        ChessSticker("shield", "🛡️", "دفاع محکم"),
        ChessSticker("hourglass", "⏳", "عجله کن!"),
        ChessSticker("handshake", "🤝", "دمت گرم"),
        ChessSticker("trophy", "🏆", "قهرمان"),
        ChessSticker("cool", "😎", "حرفه‌ای")
    )

    fun findById(id: String): ChessSticker? = all.firstOrNull { it.id == id }
}
