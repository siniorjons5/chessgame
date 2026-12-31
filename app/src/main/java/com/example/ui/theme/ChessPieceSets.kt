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
    val whiteSetId: String = setId,
    val blackSetId: String = setId,
    val whiteColorCol: Int = ChessPieceSets.DEFAULT_WHITE_COLOR_COL,
    val blackColorCol: Int = ChessPieceSets.DEFAULT_BLACK_COLOR_COL,
    val pieceScaleFactor: Float = ChessPieceSets.DEFAULT_PIECE_SCALE,
    val whiteCustomArgb: Long = 0L,
    val blackCustomArgb: Long = 0L,
    val pieceSet25DId: String = PieceSets25D.DEFAULT_ID,
    val whitePieceSet25DId: String = pieceSet25DId,
    val blackPieceSet25DId: String = pieceSet25DId
) {
    fun setIdFor(color: PieceColor): String = when (color) {
        PieceColor.WHITE -> whiteSetId
        PieceColor.BLACK -> blackSetId
    }

    fun pieceSet25DIdFor(color: PieceColor): String = when (color) {
        PieceColor.WHITE -> whitePieceSet25DId
        PieceColor.BLACK -> blackPieceSet25DId
    }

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

enum class PieceTeamEditTarget {
    WHITE,
    BLACK,
    BOTH
}

val LocalPieceAppearance = compositionLocalOf { PieceAppearanceConfig() }

data class ChessPieceSetDefinition(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val defaultLightSwatchArgb: Long = 0xFFEAE0CCL,
    val defaultDarkTintArgb: Long = 0xFF3E3024L,
    val brokenSourceSetId: String = id,
    val isVectorClassic: Boolean = false,
    val previewPieces: List<PieceType> = listOf(PieceType.KING, PieceType.QUEEN, PieceType.KNIGHT, PieceType.PAWN)
)

object ChessPieceSets {
    /** Sentinel ID kept so 2.5D boards use PieceSets25D and mini-board radar renders crisp vector glyphs. */
    const val CLASSIC_ID = "classic"
    const val DEFAULT_PERSIAN_ID = "persian_turquoise"
    const val DEFAULT_WHITE_COLOR_COL = 3
    const val DEFAULT_BLACK_COLOR_COL = 4
    const val DEFAULT_PIECE_SCALE = 1.0f
    const val MIN_PIECE_SCALE = 0.70f
    const val MAX_PIECE_SCALE = 1.35f

    val allSets: List<ChessPieceSetDefinition> = listOf(
        ChessPieceSetDefinition(
            id = "persian_turquoise",
            titleFa = "فیروزه هخامنشی",
            subtitleFa = "سنگ فیروزه با رگه‌های طلا",
            defaultLightSwatchArgb = 0xFF5CA2A6L,
            defaultDarkTintArgb = 0xFF216268L,
            brokenSourceSetId = "persian_limestone"
        ),
        ChessPieceSetDefinition(
            id = "persian_limestone",
            titleFa = "سنگ تخت‌جمشید",
            subtitleFa = "سنگ آهک تراش‌خورده",
            defaultLightSwatchArgb = 0xFFD9C7ADL,
            defaultDarkTintArgb = 0xFF6B523CL
        ),
        ChessPieceSetDefinition(
            id = "persian_terracotta",
            titleFa = "سفال هخامنشی",
            subtitleFa = "تراکوتای باستانی",
            defaultLightSwatchArgb = 0xFFD28162L,
            defaultDarkTintArgb = 0xFF7A3526L,
            brokenSourceSetId = "persian_limestone"
        ),
        ChessPieceSetDefinition(
            id = "persian_ivory",
            titleFa = "عاج سلطنتی",
            subtitleFa = "تندیس عاج گرم",
            defaultLightSwatchArgb = 0xFFE9DBC0L,
            defaultDarkTintArgb = 0xFF5A4535L,
            brokenSourceSetId = "persian_limestone"
        ),
        ChessPieceSetDefinition(
            id = "persian_marble",
            titleFa = "مرمر سفید",
            subtitleFa = "سنگ مرمر رگه‌دار",
            defaultLightSwatchArgb = 0xFFE4E6E8L,
            defaultDarkTintArgb = 0xFF4F5966L,
            brokenSourceSetId = "persian_limestone"
        ),
        ChessPieceSetDefinition(
            id = "persian_vector",
            titleFa = "وکتور هخامنشی",
            subtitleFa = "طراحی مینیمال دوبعدی",
            defaultLightSwatchArgb = 0xFFE3D1B2L,
            defaultDarkTintArgb = 0xFF4B4743L,
            brokenSourceSetId = "persian_limestone"
        ),
        ChessPieceSetDefinition(
            id = "viking",
            titleFa = "اسطوره وایکینگ",
            subtitleFa = "جنگجویان شمالی با خط رونی",
            defaultLightSwatchArgb = 0xFFD4C9B6L,
            defaultDarkTintArgb = 0xFF4F5660L
        ),
        ChessPieceSetDefinition(
            id = "elven",
            titleFa = "الف‌های جنگل",
            subtitleFa = "تندیس‌های افسانه‌ای طبیعت",
            defaultLightSwatchArgb = 0xFFD8D4C4L,
            defaultDarkTintArgb = 0xFF3E5547L
        ),
        ChessPieceSetDefinition(
            id = "egyptian",
            titleFa = "مصر باستان",
            subtitleFa = "فرعون، آنوبیس و ابلیسک",
            defaultLightSwatchArgb = 0xFFDCD6C4L,
            defaultDarkTintArgb = 0xFF54473AL
        ),
        ChessPieceSetDefinition(
            id = "sultanate",
            titleFa = "سلاطین شرق",
            subtitleFa = "عمامه سلطنتی و دژ باستانی",
            defaultLightSwatchArgb = 0xFFD9C7A7L,
            defaultDarkTintArgb = 0xFF5B4332L
        )
    )

    fun findById(id: String): ChessPieceSetDefinition {
        return allSets.firstOrNull { it.id == id } ?: allSets.first()
    }

    fun normalizeSetId(id: String): String {
        if (id == CLASSIC_ID) return CLASSIC_ID
        return allSets.firstOrNull { it.id == id }?.id ?: DEFAULT_PERSIAN_ID
    }

    fun spriteAssetPath(setId: String, type: PieceType): String {
        val safeId = allSets.firstOrNull { it.id == setId }?.id ?: DEFAULT_PERSIAN_ID
        return "piece_sets/$safeId/${type.name.lowercase()}.webp"
    }

    fun brokenSpriteAssetPath(setId: String, type: PieceType): String {
        val setDef = allSets.firstOrNull { it.id == setId } ?: findById(DEFAULT_PERSIAN_ID)
        return "piece_sets/${setDef.brokenSourceSetId}/${type.name.lowercase()}_broken.webp"
    }

    @Suppress("UNUSED_PARAMETER")
    fun spriteAssetPath(setId: String, type: PieceType, colorCol: Int): String {
        return spriteAssetPath(setId, type)
    }
}
