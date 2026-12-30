package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.chess.Square
import com.example.ui.components.Board25DCalibration
import com.example.ui.components.Board25DConfig
import com.example.ui.components.Board25DThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class Board25DCalibrationTest {

    private val cal = Board25DConfig.defaultCalibration
    private val squareRect = Rect(0f, 0f, 1024f, 1024f)

    @Test
    fun fourGridCornersMatchConfiguredPositionsExactly() {
        val tl = cal.project(0f, 0f)
        val tr = cal.project(1f, 0f)
        val bl = cal.project(0f, 1f)
        val br = cal.project(1f, 1f)

        assertEquals(Board25DConfig.topLeft.x, tl.x, 1e-4f)
        assertEquals(Board25DConfig.topLeft.y, tl.y, 1e-4f)
        assertEquals(Board25DConfig.topRight.x, tr.x, 1e-4f)
        assertEquals(Board25DConfig.topRight.y, tr.y, 1e-4f)
        assertEquals(Board25DConfig.bottomLeft.x, bl.x, 1e-4f)
        assertEquals(Board25DConfig.bottomLeft.y, bl.y, 1e-4f)
        assertEquals(Board25DConfig.bottomRight.x, br.x, 1e-4f)
        assertEquals(Board25DConfig.bottomRight.y, br.y, 1e-4f)
    }

    @Test
    fun projectUnprojectRoundTripIsAccurateForAll64Squares() {
        for (row in 0..7) {
            for (col in 0..7) {
                val u = (col + 0.5f) / 8f
                val v = (row + 0.5f) / 8f
                val img = cal.project(u, v)
                val back = cal.unproject(img.x, img.y)
                assertNotNull("Expected valid inverse for ($row,$col)", back)
                assertEquals(u, back!!.x, 1e-4f)
                assertEquals(v, back.y, 1e-4f)
            }
        }
    }

    @Test
    fun perspectiveForeshorteningShrinksBackRowsAndPieceScalesMonotonically() {
        val backW = cal.squareWidthScreen(0, 3, squareRect)
        val frontW = cal.squareWidthScreen(7, 3, squareRect)
        assertTrue("Back row width ($backW) should be < front row width ($frontW)", backW < frontW)

        val backH = cal.squareHeightScreen(0, 3, squareRect)
        val frontH = cal.squareHeightScreen(7, 3, squareRect)
        assertTrue("Back row height ($backH) should be < front row height ($frontH)", backH < frontH)

        var prevScale = cal.pieceScaleForVisualRow(0)
        assertEquals(Board25DConfig.backRowPieceScale, prevScale, 1e-4f)
        assertTrue("Back row scale should be within ~75%-80%", prevScale in 0.74f..0.81f)

        for (r in 1..7) {
            val cur = cal.pieceScaleForVisualRow(r)
            assertTrue("Expected scale($r)=$cur > scale(${r - 1})=$prevScale", cur > prevScale)
            prevScale = cur
        }
        assertEquals(Board25DConfig.frontRowPieceScale, prevScale, 1e-4f)
    }

    @Test
    fun hitTestMapsEverySquareCenterAccuratelyNormalAndFlipped() {
        val fitted = Board25DCalibration.computeFitRect(containerWidth = 1080f, containerHeight = 1600f)

        for (flipped in listOf(false, true)) {
            for (vRow in 0..7) {
                for (vCol in 0..7) {
                    val expectedRow = if (flipped) 7 - vRow else vRow
                    val expectedCol = if (flipped) 7 - vCol else vCol
                    val center = cal.squareCenterScreen(vRow, vCol, fitted)
                    val hit = cal.hitTestSquare(center, fitted, flipped)
                    assertEquals(Square(expectedRow, expectedCol), hit)
                }
            }
        }
    }

    @Test
    fun hitTestRejectsTapsOutsidePlayableGrid() {
        val fitted = Board25DCalibration.computeFitRect(containerWidth = 1000f, containerHeight = 1000f)
        // Left wooden side tray, right wooden side tray, above top frame, below bottom frame
        val outsidePoints = listOf(
            Offset(50f, 500f),
            Offset(950f, 500f),
            Offset(500f, 150f),
            Offset(500f, 920f)
        )
        for (pt in outsidePoints) {
            assertNull("Expected null hit for outside point $pt", cal.hitTestSquare(pt, fitted, flipped = false))
        }
    }

    @Test
    fun computeFitRectCentersAndPreservesAspectRatio() {
        val portrait = Board25DCalibration.computeFitRect(1080f, 1920f, 856f, 712f)
        val expectedPortraitH = 1080f * (712f / 856f)
        assertTrue(abs(portrait.width - 1080f) < 1e-2f)
        assertTrue(abs(portrait.height - expectedPortraitH) < 1e-2f)
        assertTrue(abs(portrait.top - (1920f - expectedPortraitH) / 2f) < 1e-2f)
        assertEquals(0f, portrait.left, 1e-2f)

        val landscape = Board25DCalibration.computeFitRect(1920f, 1080f, 856f, 712f)
        val expectedLandscapeW = 1080f * (856f / 712f)
        assertTrue(abs(landscape.width - expectedLandscapeW) < 1e-2f)
        assertTrue(abs(landscape.height - 1080f) < 1e-2f)
        assertTrue(abs(landscape.left - (1920f - expectedLandscapeW) / 2f) < 1e-2f)
        assertEquals(0f, landscape.top, 1e-2f)
    }

    @Test
    fun allRegistered25DBoardsHaveValidHomographiesAndBounds() {
        assertEquals(6, Board25DThemes.all.size)
        for (geom in Board25DThemes.all) {
            assertEquals(geom.id, Board25DThemes.geometryFor(geom.id).id)
            assertTrue("Positive dimensions for ${geom.id}", geom.imageWidth > 0f && geom.imageHeight > 0f)
            val c = geom.calibration
            val fitted = Board25DCalibration.computeFitRect(1080f, 1600f, geom.imageWidth, geom.imageHeight)
            assertTrue("Valid fit rect for ${geom.id}", fitted.width > 0f && fitted.height > 0f)

            val backScale = c.pieceScaleForVisualRow(0)
            val frontScale = c.pieceScaleForVisualRow(7)
            assertTrue("Back scale < front scale for ${geom.id}", backScale < frontScale)
            assertTrue("Back scale in range for ${geom.id}: $backScale", backScale in 0.72f..0.88f)

            for (row in 0..7) {
                for (col in 0..7) {
                    val imgPt = c.squareCenterNorm(row, col)
                    assertTrue(
                        "Square ($row,$col) inside normalized image for ${geom.id}: $imgPt",
                        imgPt.x in 0.05f..0.95f && imgPt.y in 0.05f..0.95f
                    )
                    val screenPt = c.squareCenterScreen(row, col, fitted)
                    assertEquals(
                        "Hit test mismatch for ${geom.id} ($row,$col)",
                        Square(row, col),
                        c.hitTestSquare(screenPt, fitted, flipped = false)
                    )
                }
            }
        }
    }
}
