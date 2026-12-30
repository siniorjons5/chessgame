package com.example.ui.theme

import com.example.chess.PieceColor
import com.example.chess.PieceType

data class PieceSet25DDefinition(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val usesBundledDrawables: Boolean = false,
    val hasWhiteSpriteAnim: Boolean = true,
    val hasBlackSpriteAnim: Boolean = true
) {
    fun hasSpriteAnim(color: PieceColor): Boolean = when (color) {
        PieceColor.WHITE -> hasWhiteSpriteAnim
        PieceColor.BLACK -> hasBlackSpriteAnim
    }
}

/**
 * Registry for the 4 uploaded 2.5D chess piece sets and their 4-frame selection animation sheets.
 * Assets live under `app/src/main/assets/piece_sets_25d/<id>/`.
 *
 * Kept separate from [ChessPieceSets] so the 6 Ancient Persian 2D sets remain independent.
 */
object PieceSets25D {
    const val ID_MEDIEVAL = "medieval_25d"
    const val ID_WOOD = "wood_25d"
    const val ID_CARTOON = "cartoon_25d"
    const val ID_MINIMAL = "minimal_25d"
    const val DEFAULT_ID = ID_MEDIEVAL

    const val ANIM_FRAME_COUNT = 4
    // Static sprites are 192x383; animated sprites are 192x288 (0.75x of 256x384) to give shake lines headroom.
    const val ANIM_WIDTH_RATIO_OVER_STATIC = 256f / 192f

    val allSets: List<PieceSet25DDefinition> = listOf(
        PieceSet25DDefinition(
            id = ID_MEDIEVAL,
            titleFa = "شوالیه سنگی",
            subtitleFa = "پیکره‌های قرون‌وسطایی",
            usesBundledDrawables = true,
            hasWhiteSpriteAnim = true,
            hasBlackSpriteAnim = false
        ),
        PieceSet25DDefinition(
            id = ID_WOOD,
            titleFa = "چوب کلاسیک",
            subtitleFa = "خراطی‌شده با انیمیشن",
            hasWhiteSpriteAnim = true,
            hasBlackSpriteAnim = true
        ),
        PieceSet25DDefinition(
            id = ID_CARTOON,
            titleFa = "کارتونی برجسته",
            subtitleFa = "خط دور ضخیم و خوانا",
            hasWhiteSpriteAnim = true,
            hasBlackSpriteAnim = true
        ),
        PieceSet25DDefinition(
            id = ID_MINIMAL,
            titleFa = "مینیمال یخی",
            subtitleFa = "یخی و ابسیدین براق",
            hasWhiteSpriteAnim = true,
            hasBlackSpriteAnim = true
        )
    )

    fun findById(id: String): PieceSet25DDefinition {
        return allSets.firstOrNull { it.id == id } ?: allSets.first()
    }

    fun normalizeId(id: String): String = findById(id).id

    fun staticAssetPath(setId: String, color: PieceColor, type: PieceType): String {
        return "piece_sets_25d/${normalizeId(setId)}/${color.name.lowercase()}_${type.name.lowercase()}.webp"
    }

    fun animFrameAssetPath(
        setId: String,
        color: PieceColor,
        type: PieceType,
        frameIndex: Int
    ): String {
        val safeFrame = frameIndex.coerceIn(0, ANIM_FRAME_COUNT - 1)
        return "piece_sets_25d/${normalizeId(setId)}/anim_${color.name.lowercase()}_${type.name.lowercase()}_$safeFrame.webp"
    }
}
