package com.example.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.chess.PieceColor
import com.example.chess.PieceType

enum class PieceTeamColor(
    val colIndex: Int,
    val titleFa: String,
    val swatchColor: Color
) {
    RED(0, "قرمز", Color(0xFFD64545)),
    BLUE(1, "آبی", Color(0xFF3E7EC7)),
    GREEN(2, "سبز", Color(0xFF389B5E)),
    GOLD(3, "طلایی", Color(0xFFE7B944)),
    PURPLE(4, "بنفش", Color(0xFF834DBB)),
    ORANGE(5, "نارنجی", Color(0xFFE17E36));

    companion object {
        fun fromColIndex(index: Int): PieceTeamColor {
            return entries.firstOrNull { it.colIndex == index } ?: GOLD
        }
    }
}

data class PieceAppearanceConfig(
    val setId: String = ChessPieceSets.CLASSIC_ID,
    val whiteColorCol: Int = ChessPieceSets.DEFAULT_WHITE_COLOR_COL,
    val blackColorCol: Int = ChessPieceSets.DEFAULT_BLACK_COLOR_COL,
    val pieceScaleFactor: Float = ChessPieceSets.DEFAULT_PIECE_SCALE,
    val whiteCustomArgb: Long = 0L,
    val blackCustomArgb: Long = 0L,
    val pieceSet25DId: String = PieceSets25D.DEFAULT_ID
) {
    fun colorColumnFor(color: PieceColor): Int {
        return when (color) {
            PieceColor.WHITE -> whiteColorCol.coerceIn(0, 5)
            PieceColor.BLACK -> blackColorCol.coerceIn(0, 5)
        }
    }

    fun customArgbFor(color: PieceColor): Long {
        return when (color) {
            PieceColor.WHITE -> whiteCustomArgb
            PieceColor.BLACK -> blackCustomArgb
        }
    }

    fun customColorFor(color: PieceColor): Color? {
        val argb = customArgbFor(color)
        return if (argb != 0L) Color(argb.toInt()) else null
    }
}

val LocalPieceAppearance = compositionLocalOf { PieceAppearanceConfig() }

data class ChessPieceSetDefinition(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val isVectorClassic: Boolean = false,
    val previewPieces: List<PieceType> = listOf(PieceType.KING, PieceType.QUEEN, PieceType.KNIGHT, PieceType.PAWN)
)

object ChessPieceSets {
    const val CLASSIC_ID = "classic"
    const val DEFAULT_WHITE_COLOR_COL = 3 // Gold
    const val DEFAULT_BLACK_COLOR_COL = 4 // Purple
    const val DEFAULT_PIECE_SCALE = 1.0f
    const val MIN_PIECE_SCALE = 0.70f
    const val MAX_PIECE_SCALE = 1.15f

    val allSets: List<ChessPieceSetDefinition> = listOf(
        ChessPieceSetDefinition(
            id = CLASSIC_ID,
            titleFa = "کلاسیک وکتور",
            subtitleFa = "طراحی دوبعدی استاندارد",
            isVectorClassic = true
        ),
        ChessPieceSetDefinition(
            id = "heroic_lion",
            titleFa = "شیر و شوالیه",
            subtitleFa = "پادشاه شیر، جادوگر و سرباز",
            previewPieces = listOf(PieceType.KING, PieceType.KNIGHT, PieceType.BISHOP, PieceType.PAWN)
        ),
        ChessPieceSetDefinition(
            id = "medieval",
            titleFa = "سلطنتی قرون‌وسطا",
            subtitleFa = "شخصیت‌های اشرافی و شوالیه"
        ),
        ChessPieceSetDefinition(
            id = "gothic",
            titleFa = "گوتیک تاریک",
            subtitleFa = "فانتزی تاریک با رگه نوری"
        ),
        ChessPieceSetDefinition(
            id = "cyberpunk",
            titleFa = "سایبرپانک نئونی",
            subtitleFa = "طراحی آینده‌نگر با خطوط نئون"
        ),
        ChessPieceSetDefinition(
            id = "crystal",
            titleFa = "کریستال درخشان",
            subtitleFa = "مهره‌های بلوری چندوجهی"
        ),
        ChessPieceSetDefinition(
            id = "clay",
            titleFa = "خمیری فانتزی",
            subtitleFa = "کاراکترهای نرم و خمیری سه‌بعدی"
        ),
        ChessPieceSetDefinition(
            id = "metallic",
            titleFa = "فلزی سلطنتی",
            subtitleFa = "حکاکی طلاکاری‌شده براق"
        ),
        ChessPieceSetDefinition(
            id = "jeweled_marble",
            titleFa = "مرمر جواهرنشان",
            subtitleFa = "سنگ مرمر با نگین‌های درخشان",
            previewPieces = listOf(PieceType.KING, PieceType.KNIGHT, PieceType.BISHOP, PieceType.PAWN)
        ),
        ChessPieceSetDefinition(
            id = "royal_cartoon",
            titleFa = "پادشاهی فانتزی",
            subtitleFa = "کاراکترهای کارتونی با خط دور"
        ),
        ChessPieceSetDefinition(
            id = "stone",
            titleFa = "مجسمه سنگی",
            subtitleFa = "تندیس‌های تراش‌خورده سنگی"
        ),
        ChessPieceSetDefinition(
            id = "carved_wood_hero",
            titleFa = "چوب‌تراش قهرمانان",
            subtitleFa = "مهره‌های چوبی با ردا و سپر",
            previewPieces = listOf(PieceType.KING, PieceType.KNIGHT, PieceType.BISHOP, PieceType.PAWN)
        ),
        ChessPieceSetDefinition(
            id = "wooden",
            titleFa = "چوبی کلاسیک",
            subtitleFa = "رگه‌های طبیعی چوب خراطی‌شده"
        ),
        ChessPieceSetDefinition(
            id = "staunton_gloss",
            titleFa = "استانتون براق",
            subtitleFa = "کلاسیک تورنمنتی با پایه طلایی"
        ),
        ChessPieceSetDefinition(
            id = "matte_staunton",
            titleFa = "استانتون مات",
            subtitleFa = "مدرن یکدست با سایه‌پردازی نرم",
            previewPieces = listOf(PieceType.KING, PieceType.KNIGHT, PieceType.BISHOP, PieceType.PAWN)
        ),
        ChessPieceSetDefinition(
            id = "comic",
            titleFa = "کارتونی براق",
            subtitleFa = "سبک فانتزی رنگارنگ و شاد"
        )
    )

    fun findById(id: String): ChessPieceSetDefinition {
        return allSets.firstOrNull { it.id == id } ?: allSets.first()
    }

    fun normalizeSetId(id: String): String {
        return findById(id).id
    }

    fun spriteAssetPath(setId: String, type: PieceType, colorCol: Int): String {
        val safeCol = colorCol.coerceIn(0, 5)
        return "piece_sets/$setId/${type.name.lowercase()}_$safeCol.webp"
    }
}
