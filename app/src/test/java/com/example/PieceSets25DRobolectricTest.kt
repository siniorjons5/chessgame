package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.components.Piece25DSpriteCache
import com.example.ui.theme.PieceSets25D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PieceSets25DRobolectricTest {

    @Test
    fun allFour25DPieceSetsAndUploadedAnimFramesLoadCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(4, PieceSets25D.allSets.size)

        for (setDef in PieceSets25D.allSets) {
            if (!setDef.usesBundledDrawables) {
                for (color in PieceColor.entries) {
                    for (type in PieceType.entries) {
                        val path = PieceSets25D.staticAssetPath(setDef.id, color, type)
                        assertValidWebpAsset(context, path)
                        val bmp = Piece25DSpriteCache.loadSync(context, path)
                        assertNotNull("Failed to decode $path", bmp)
                        assertTrue(bmp!!.width > 0 && bmp.height > 0)
                    }
                }
            }
            for (color in PieceColor.entries) {
                if (!setDef.hasSpriteAnim(color)) continue
                for (type in PieceType.entries) {
                    for (frame in 0 until PieceSets25D.ANIM_FRAME_COUNT) {
                        val path = PieceSets25D.animFrameAssetPath(setDef.id, color, type, frame)
                        assertValidWebpAsset(context, path)
                        val bmp = Piece25DSpriteCache.loadSync(context, path)
                        assertNotNull("Failed to decode anim frame $path", bmp)
                        assertTrue(bmp!!.width > 0 && bmp.height > 0)
                    }
                }
            }
        }
    }

    private fun assertValidWebpAsset(context: Context, path: String) {
        context.assets.open(path).use { stream ->
            val header = ByteArray(12)
            assertEquals("Truncated WebP header: $path", 12, stream.read(header))
            assertEquals("RIFF", String(header, 0, 4))
            assertEquals("WEBP", String(header, 8, 4))
        }
    }
}
