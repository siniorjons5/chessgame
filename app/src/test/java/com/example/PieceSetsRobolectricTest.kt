package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.chess.PieceType
import com.example.ui.components.PieceSpriteCache
import com.example.ui.theme.ChessPieceSets
import com.example.ui.theme.PieceTeamColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PieceSetsRobolectricTest {

    @Test
    fun allTenSetsAreRegisteredAndLoadIntactAndBrokenWithDefaultContrast() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(10, ChessPieceSets.allSets.size)

        // Legacy deleted 2D IDs normalize cleanly to DEFAULT_PERSIAN_ID, while CLASSIC_ID sentinel is preserved for 2.5D mode
        assertEquals(ChessPieceSets.CLASSIC_ID, ChessPieceSets.normalizeSetId(ChessPieceSets.CLASSIC_ID))
        assertEquals(ChessPieceSets.DEFAULT_PERSIAN_ID, ChessPieceSets.normalizeSetId("cyberpunk"))

        for (setDef in ChessPieceSets.allSets) {
            for (pieceType in PieceType.entries) {
                for (broken in listOf(false, true)) {
                    val assetPath = if (broken) {
                        ChessPieceSets.brokenSpriteAssetPath(setDef.id, pieceType)
                    } else {
                        ChessPieceSets.spriteAssetPath(setDef.id, pieceType)
                    }
                    context.assets.open(assetPath).use { stream ->
                        val header = ByteArray(12)
                        val read = stream.read(header)
                        assertTrue("Empty or truncated asset: $assetPath", read == 12)
                        assertEquals("R", header[0].toInt().toChar().toString())
                        assertEquals("I", header[1].toInt().toChar().toString())
                        assertEquals("F", header[2].toInt().toChar().toString())
                        assertEquals("F", header[3].toInt().toChar().toString())
                        assertEquals("W", header[8].toInt().toChar().toString())
                        assertEquals("E", header[9].toInt().toChar().toString())
                        assertEquals("B", header[10].toInt().toChar().toString())
                        assertEquals("P", header[11].toInt().toChar().toString())
                    }
                    val whiteBitmap = PieceSpriteCache.loadSync(
                        context = context,
                        setId = setDef.id,
                        type = pieceType,
                        colorCol = ChessPieceSets.DEFAULT_WHITE_COLOR_COL,
                        broken = broken
                    )
                    assertNotNull("Failed to decode default light bitmap for $assetPath (broken=$broken)", whiteBitmap)
                    assertTrue(whiteBitmap!!.width > 0)
                    assertTrue(whiteBitmap.height > 0)

                    val blackBitmap = PieceSpriteCache.loadSync(
                        context = context,
                        setId = setDef.id,
                        type = pieceType,
                        colorCol = ChessPieceSets.DEFAULT_BLACK_COLOR_COL,
                        broken = broken
                    )
                    assertNotNull("Failed to decode default dark bitmap for $assetPath (broken=$broken)", blackBitmap)
                    assertEquals(whiteBitmap.width, blackBitmap!!.width)
                    assertEquals(whiteBitmap.height, blackBitmap.height)
                }
            }
        }
    }

    @Test
    fun customColorRecoloringAndPresetColorsWorkCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val firstPersianSet = ChessPieceSets.allSets.first()
        val customCyan = 0xFF00BCD4L

        val customLoaded = PieceSpriteCache.loadSync(
            context = context,
            setId = firstPersianSet.id,
            type = PieceType.QUEEN,
            colorCol = ChessPieceSets.DEFAULT_WHITE_COLOR_COL,
            customArgb = customCyan
        )
        assertNotNull(customLoaded)
        assertTrue(customLoaded!!.width > 0)

        val presetRed = PieceSpriteCache.loadSync(
            context = context,
            setId = firstPersianSet.id,
            type = PieceType.KING,
            colorCol = PieceTeamColor.RED.colIndex
        )
        assertNotNull(presetRed)
        assertTrue(presetRed!!.width > 0)

        val src = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        src.setPixel(0, 0, AndroidColor.TRANSPARENT)
        src.setPixel(1, 1, AndroidColor.rgb(25, 20, 15))
        src.setPixel(2, 2, AndroidColor.rgb(210, 175, 70))

        val recolored = PieceSpriteCache.recolorBitmap(src, customCyan.toInt())
        assertEquals(0, AndroidColor.alpha(recolored.getPixel(0, 0)))

        val darkPx = recolored.getPixel(1, 1)
        assertEquals(255, AndroidColor.alpha(darkPx))
        assertTrue(AndroidColor.red(darkPx) < 40)

        val midPx = recolored.getPixel(2, 2)
        assertEquals(255, AndroidColor.alpha(midPx))
        assertTrue(
            "Expected blue/cyan channel to dominate red after cyan recolor",
            AndroidColor.blue(midPx) > AndroidColor.red(midPx) + 80
        )

        // Verify transparent margin trimming removes wasted border space while preserving padding
        val padded = Bitmap.createBitmap(100, 120, Bitmap.Config.ARGB_8888)
        for (y in 40 until 90) {
            for (x in 35 until 65) {
                padded.setPixel(x, y, AndroidColor.rgb(200, 180, 150))
            }
        }
        val trimmed = PieceSpriteCache.trimTransparentBounds(padded, paddingPx = 2)
        assertEquals(34, trimmed.width)
        assertEquals(54, trimmed.height)
    }

    @Test
    fun independentWhiteAndBlackPieceSetsResolveWithoutCrossOverwriting() {
        val mixed = com.example.ui.theme.PieceAppearanceConfig(
            setId = "viking",
            whiteSetId = "viking",
            blackSetId = "egyptian",
            pieceSet25DId = "wood_25d",
            whitePieceSet25DId = "wood_25d",
            blackPieceSet25DId = "minimal_25d"
        )
        assertEquals("viking", mixed.setIdFor(com.example.chess.PieceColor.WHITE))
        assertEquals("egyptian", mixed.setIdFor(com.example.chess.PieceColor.BLACK))
        assertEquals("wood_25d", mixed.pieceSet25DIdFor(com.example.chess.PieceColor.WHITE))
        assertEquals("minimal_25d", mixed.pieceSet25DIdFor(com.example.chess.PieceColor.BLACK))
    }
}
