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
    fun allSixPersianSetsAreRegisteredAndLoadWithDefaultContrast() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(6, ChessPieceSets.allSets.size)

        // Legacy deleted 2D IDs normalize cleanly to DEFAULT_PERSIAN_ID, while CLASSIC_ID sentinel is preserved for 2.5D mode
        assertEquals(ChessPieceSets.CLASSIC_ID, ChessPieceSets.normalizeSetId(ChessPieceSets.CLASSIC_ID))
        assertEquals(ChessPieceSets.DEFAULT_PERSIAN_ID, ChessPieceSets.normalizeSetId("cyberpunk"))

        for (setDef in ChessPieceSets.allSets) {
            for (pieceType in PieceType.entries) {
                val assetPath = ChessPieceSets.spriteAssetPath(setDef.id, pieceType)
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
                    context,
                    setDef.id,
                    pieceType,
                    ChessPieceSets.DEFAULT_WHITE_COLOR_COL
                )
                assertNotNull("Failed to decode default light bitmap for $assetPath", whiteBitmap)
                assertTrue(whiteBitmap!!.width > 0)
                assertTrue(whiteBitmap.height > 0)

                val blackBitmap = PieceSpriteCache.loadSync(
                    context,
                    setDef.id,
                    pieceType,
                    ChessPieceSets.DEFAULT_BLACK_COLOR_COL
                )
                assertNotNull("Failed to decode default dark bitmap for $assetPath", blackBitmap)
                assertEquals(whiteBitmap.width, blackBitmap!!.width)
                assertEquals(whiteBitmap.height, blackBitmap.height)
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
    }
}
