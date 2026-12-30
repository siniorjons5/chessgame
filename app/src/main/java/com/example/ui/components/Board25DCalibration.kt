package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.chess.Square
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

/**
 * Single centralized calibration & tuning block for the 2.5D illustrated chess board
 * (`res/drawable-nodpi/chess_board_25d.jpg`, 856x712).
 *
 * All corner coordinates are normalized (0.0..1.0) relative to the rendered board image bounds
 * (NOT the outer screen container). Adjust the values in this object to fine-tune alignment
 * without touching any rendering or hit-testing code.
 */
object Board25DConfig {
    // ── Source board image natural dimensions (used for ContentScale.Fit rect) ──
    const val BOARD_IMAGE_WIDTH = 856f
    const val BOARD_IMAGE_HEIGHT = 712f

    // ── 4 outer corners of the playable 8x8 inner grid (normalized 0.0..1.0) ──
    // Measured directly from the inner bevel grooves of chess_board_25d.jpg (shatranj1_1d024a28, 856x712):
    //   topLeft     (A8 outer corner): px (175.7, 136.5)
    //   topRight    (H8 outer corner): px (677.7, 136.5)
    //   bottomLeft  (A1 outer corner): px (101.2, 584.5)
    //   bottomRight (H1 outer corner): px (750.7, 584.5)
    val topLeft = Offset(0.20526f, 0.19171f)
    val topRight = Offset(0.79171f, 0.19171f)
    val bottomLeft = Offset(0.11822f, 0.82093f)
    val bottomRight = Offset(0.87699f, 0.82093f)

    // ── Piece perspective scaling (back row Rank 8 vs front row Rank 1) ──
    // Back row sits at ~77.3% of front row width naturally (62.75px / 81.19px).
    const val backRowPieceScale = 0.773f
    const val frontRowPieceScale = 1.000f

    // ── Piece anchoring relative to each trapezoidal square ──
    // Shifts the piece's elliptical base slightly below square center along the board's Y depth
    // (fraction of square height, positive = toward the bottom/front edge of the tile).
    const val pieceBaseYOffsetFraction = 0.16f

    // Sprite baseline inside the piece_25d_*_*(192x383) canvas (0=top, 1=bottom).
    // Exact measured elliptical base equator sits near y=348..352 (bottom rim touches y=378/383≈0.987).
    const val stone25DBaseBaselineFraction = 0.918f
    // Baseline for standard square piece sets (192x192 WebP / classic vector).
    const val standardPieceBaseBaselineFraction = 0.900f

    // Front-row reference piece draw width relative to a front-row tile's local width.
    // For piece_25d_* (192x383, base width ~134px inside 192px), 1.05f makes the base fill ~73%
    // of the tile width while giving the King a rich ~2.09x tile-width tabletop height.
    const val stone25DSpriteWidthToFrontTileWidth = 1.05f
    const val stone25DSpriteAspectHeightOverWidth = 383f / 192f
    const val standardPieceSizeToFrontTileWidth = 0.92f

    // Whether to automatically use the matching uploaded 2.5D medieval stone pieces
    // when the 2.5D board is active and the user has left piece set on default ("classic").
    const val useStone25DPiecesByDefault = true

    // ── Soft elliptical drop shadow under each piece's base ──
    const val shadowWidthFactor = 0.72f
    const val shadowHeightFactor = 0.30f
    const val shadowAlpha = 0.46f
    const val shadowYOffsetFraction = 0.045f

    /** Active immutable calibration snapshot derived from the constants above. */
    val defaultCalibration: Board25DCalibration
        get() = Board25DCalibration(
            topLeft = topLeft,
            topRight = topRight,
            bottomLeft = bottomLeft,
            bottomRight = bottomRight,
            backRowPieceScale = backRowPieceScale,
            frontRowPieceScale = frontRowPieceScale,
            pieceBaseYOffsetFraction = pieceBaseYOffsetFraction
        )
}

/** Pure-Kotlin image size + calibrated homography pair for a single 2.5D board theme. */
data class Board25DGeometry(
    val id: String,
    val imageWidth: Float,
    val imageHeight: Float,
    val calibration: Board25DCalibration
) {
    val aspectRatio: Float get() = imageWidth / imageHeight
}

/**
 * Calibrated geometry specs for all selectable 2.5D illustrated chess boards.
 * Kept pure Kotlin (no `R.drawable` imports) so JVM unit tests validate every board directly.
 */
object Board25DThemes {
    const val ID_CLASSIC = "board_25d"
    const val ID_WALNUT_PLUS = "board_25d_walnut_plus"
    const val ID_EMERALD_GOLD = "board_25d_emerald_gold"
    const val ID_STONE = "board_25d_stone"
    const val ID_CRIMSON = "board_25d_crimson"
    const val ID_SAPPHIRE = "board_25d_sapphire"

    val all: List<Board25DGeometry> = listOf(
        Board25DGeometry(
            id = ID_CLASSIC,
            imageWidth = Board25DConfig.BOARD_IMAGE_WIDTH,
            imageHeight = Board25DConfig.BOARD_IMAGE_HEIGHT,
            calibration = Board25DConfig.defaultCalibration
        ),
        // shatranj6_e9ef2426.jpg (874x703) — Classic Walnut & Maple Wood
        Board25DGeometry(
            id = ID_WALNUT_PLUS,
            imageWidth = 874f,
            imageHeight = 703f,
            calibration = Board25DCalibration(
                topLeft = Offset(0.20538f, 0.22688f),
                topRight = Offset(0.79233f, 0.22688f),
                bottomLeft = Offset(0.10961f, 0.85092f),
                bottomRight = Offset(0.88959f, 0.85092f),
                backRowPieceScale = 0.780f
            )
        ),
        // shatranj5_33691bd6.jpg (841x673) — Emerald Kintsugi Marble
        Board25DGeometry(
            id = ID_EMERALD_GOLD,
            imageWidth = 841f,
            imageHeight = 673f,
            calibration = Board25DCalibration(
                topLeft = Offset(0.21700f, 0.26523f),
                topRight = Offset(0.77883f, 0.26412f),
                bottomLeft = Offset(0.13139f, 0.81204f),
                bottomRight = Offset(0.86474f, 0.81315f),
                backRowPieceScale = 0.792f
            )
        ),
        // shatranj4_e6783c9c.jpg (870x697) — Ancient Carved Stone
        Board25DGeometry(
            id = ID_STONE,
            imageWidth = 870f,
            imageHeight = 697f,
            calibration = Board25DCalibration(
                topLeft = Offset(0.20115f, 0.23314f),
                topRight = Offset(0.79713f, 0.23314f),
                bottomLeft = Offset(0.12126f, 0.84075f),
                bottomRight = Offset(0.87644f, 0.84075f),
                backRowPieceScale = 0.813f
            )
        ),
        // shatranj3_e6cf2fb2.jpg (880x673) — Crimson Wood & Gold Filigree
        Board25DGeometry(
            id = ID_CRIMSON,
            imageWidth = 880f,
            imageHeight = 673f,
            calibration = Board25DCalibration(
                topLeft = Offset(0.19091f, 0.25111f),
                topRight = Offset(0.79886f, 0.25111f),
                bottomLeft = Offset(0.11364f, 0.84621f),
                bottomRight = Offset(0.88466f, 0.84844f),
                backRowPieceScale = 0.812f
            )
        ),
        // shatranj_7944181e.jpg (792x638) — Royal Navy Blue Marble & Silver
        Board25DGeometry(
            id = ID_SAPPHIRE,
            imageWidth = 792f,
            imageHeight = 638f,
            calibration = Board25DCalibration(
                topLeft = Offset(0.17045f, 0.19749f),
                topRight = Offset(0.81439f, 0.19749f),
                bottomLeft = Offset(0.09722f, 0.85110f),
                bottomRight = Offset(0.88258f, 0.85110f),
                backRowPieceScale = 0.841f
            )
        )
    )

    private val byId: Map<String, Board25DGeometry> = all.associateBy { it.id }

    fun geometryFor(themeId: String): Board25DGeometry = byId[themeId] ?: all.first()
}

/**
 * Exact 3x3 projective homography calibration mapping between normalized 8x8 board space
 * `(u, v) in [0..1] x [0..1]` and normalized image bounds `(x, y) in [0..1] x [0..1]`.
 *
 * Pure Kotlin math (no Android Canvas/Matrix dependency) so it runs identically in production
 * and in fast JVM unit tests.
 */
class Board25DCalibration(
    val topLeft: Offset,
    val topRight: Offset,
    val bottomLeft: Offset,
    val bottomRight: Offset,
    val backRowPieceScale: Float = Board25DConfig.backRowPieceScale,
    val frontRowPieceScale: Float = Board25DConfig.frontRowPieceScale,
    val pieceBaseYOffsetFraction: Float = Board25DConfig.pieceBaseYOffsetFraction
) {
    // 3x3 row-major homography matrix H: unit square (u, v) -> image-normalized (x, y)
    private val forwardH: DoubleArray = solveUnitSquareToQuad(
        tl = topLeft,
        tr = topRight,
        br = bottomRight,
        bl = bottomLeft
    )

    // Exact inverse 3x3 homography matrix H^-1: image-normalized (x, y) -> unit square (u, v)
    private val inverseH: DoubleArray = invert3x3(forwardH)

    // Cached projective horizontal scale factor at row 0 (back) and row 7 (front) centers
    private val backRowProjScale: Float = projectedRowWidthNorm(0)
    private val frontRowProjScale: Float = projectedRowWidthNorm(7)

    /** Maps board-normalized `(u, v)` in `[0..1]x[0..1]` to image-normalized `(x, y)`. */
    fun project(u: Float, v: Float): Offset {
        val x = forwardH[0] * u + forwardH[1] * v + forwardH[2]
        val y = forwardH[3] * u + forwardH[4] * v + forwardH[5]
        val w = forwardH[6] * u + forwardH[7] * v + forwardH[8]
        if (abs(w) < 1e-9) return Offset.Zero
        return Offset((x / w).toFloat(), (y / w).toFloat())
    }

    /**
     * Inverse perspective mapping from image-normalized `(imgX, imgY)` to board-normalized `(u, v)`.
     * Returns `null` if the point lies behind the horizon or outside the playable `[0..1]x[0..1]` grid.
     */
    fun unproject(imgX: Float, imgY: Float, clampTolerance: Float = 0f): Offset? {
        val uNum = inverseH[0] * imgX + inverseH[1] * imgY + inverseH[2]
        val vNum = inverseH[3] * imgX + inverseH[4] * imgY + inverseH[5]
        val w = inverseH[6] * imgX + inverseH[7] * imgY + inverseH[8]
        if (abs(w) < 1e-9) return null
        val u = (uNum / w).toFloat()
        val v = (vNum / w).toFloat()
        if (u < -clampTolerance || u > 1f + clampTolerance ||
            v < -clampTolerance || v > 1f + clampTolerance
        ) {
            return null
        }
        return Offset(u.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
    }

    /** Returns the 4 image-normalized corners `[TL, TR, BR, BL]` of a visual square `(0..7, 0..7)`. */
    fun squareQuadNorm(visualRow: Int, visualCol: Int): List<Offset> {
        val u0 = visualCol / 8f
        val u1 = (visualCol + 1) / 8f
        val v0 = visualRow / 8f
        val v1 = (visualRow + 1) / 8f
        return listOf(
            project(u0, v0),
            project(u1, v0),
            project(u1, v1),
            project(u0, v1)
        )
    }

    /** Returns the 4 rendered screen-pixel corners `[TL, TR, BR, BL]` of a visual square. */
    fun squareQuadScreen(visualRow: Int, visualCol: Int, imageRect: Rect): List<Offset> {
        return squareQuadNorm(visualRow, visualCol).map { toScreenOffset(it, imageRect) }
    }

    /** Exact projected center of square `(visualRow, visualCol)` in image-normalized space. */
    fun squareCenterNorm(visualRow: Int, visualCol: Int): Offset {
        return project((visualCol + 0.5f) / 8f, (visualRow + 0.5f) / 8f)
    }

    /** Exact projected center of square `(visualRow, visualCol)` in rendered screen pixels. */
    fun squareCenterScreen(visualRow: Int, visualCol: Int, imageRect: Rect): Offset {
        return toScreenOffset(squareCenterNorm(visualRow, visualCol), imageRect)
    }

    /**
     * Bottom-center elliptical base anchor for a piece on `(visualRow, visualCol)`.
     * Centered horizontally inside the trapezoid and shifted slightly below square center
     * along perspective depth (`v`).
     */
    fun squareBaseAnchorScreen(visualRow: Int, visualCol: Int, imageRect: Rect): Offset {
        val u = (visualCol + 0.5f) / 8f
        val v = (visualRow + 0.5f + pieceBaseYOffsetFraction) / 8f
        return toScreenOffset(project(u, v), imageRect)
    }

    /** Projected horizontal width (in screen pixels) of the square along its midpoint row. */
    fun squareWidthScreen(visualRow: Int, visualCol: Int, imageRect: Rect): Float {
        val vMid = (visualRow + 0.5f) / 8f
        val left = toScreenOffset(project(visualCol / 8f, vMid), imageRect)
        val right = toScreenOffset(project((visualCol + 1) / 8f, vMid), imageRect)
        return hypot(right.x - left.x, right.y - left.y)
    }

    /** Projected vertical height (in screen pixels) of the square along its center file. */
    fun squareHeightScreen(visualRow: Int, visualCol: Int, imageRect: Rect): Float {
        val uMid = (visualCol + 0.5f) / 8f
        val top = toScreenOffset(project(uMid, visualRow / 8f), imageRect)
        val bottom = toScreenOffset(project(uMid, (visualRow + 1) / 8f), imageRect)
        return hypot(bottom.x - top.x, bottom.y - top.y)
    }

    /**
     * Reference width of a single front-row tile (visualRow = 7) in rendered screen pixels.
     */
    fun frontTileWidthScreen(imageRect: Rect): Float {
        return frontRowProjScale * imageRect.width
    }

    /**
     * Dynamic piece scale factor based on perspective row depth (`visualRow = 0` back Rank 8,
     * `visualRow = 7` front Rank 1). Uses the homography's true projected row width ratio so
     * piece sizes track the exact foreshortening of the board trapezoid.
     */
    fun pieceScaleForVisualRow(visualRow: Int): Float {
        val row = visualRow.coerceIn(0, 7)
        val denom = frontRowProjScale - backRowProjScale
        val t = if (abs(denom) > 1e-6f) {
            ((projectedRowWidthNorm(row) - backRowProjScale) / denom).coerceIn(0f, 1f)
        } else {
            row / 7f
        }
        return backRowPieceScale + t * (frontRowPieceScale - backRowPieceScale)
    }

    /**
     * Exact inverse-perspective hit-testing from a tap/click coordinate inside the container.
     * Returns `null` when tapping outside the playable 8x8 grid (e.g., wooden trays or table).
     */
    fun hitTestSquare(tapOffset: Offset, imageRect: Rect, flipped: Boolean): Square? {
        if (imageRect.width <= 0f || imageRect.height <= 0f) return null
        val imgNorm = toImageNormalized(tapOffset, imageRect)
        val uv = unproject(imgNorm.x, imgNorm.y) ?: return null
        val visualCol = (uv.x * 8f).toInt().coerceIn(0, 7)
        val visualRow = (uv.y * 8f).toInt().coerceIn(0, 7)
        val boardRow = if (flipped) 7 - visualRow else visualRow
        val boardCol = if (flipped) 7 - visualCol else visualCol
        return Square(boardRow, boardCol)
    }

    /** Returns the normalized center width of one tile in `visualRow`. */
    private fun projectedRowWidthNorm(visualRow: Int): Float {
        val vMid = (visualRow + 0.5f) / 8f
        val left = project(0f, vMid)
        val right = project(1f, vMid)
        return (right.x - left.x) / 8f
    }

    companion object {
        /** Computes the exact rendered [Rect] for `ContentScale.Fit` inside a container. */
        fun computeFitRect(
            containerWidth: Float,
            containerHeight: Float,
            imageWidth: Float = Board25DConfig.BOARD_IMAGE_WIDTH,
            imageHeight: Float = Board25DConfig.BOARD_IMAGE_HEIGHT
        ): Rect {
            if (containerWidth <= 0f || containerHeight <= 0f || imageWidth <= 0f || imageHeight <= 0f) {
                return Rect.Zero
            }
            val scale = min(containerWidth / imageWidth, containerHeight / imageHeight)
            val drawnW = imageWidth * scale
            val drawnH = imageHeight * scale
            val left = (containerWidth - drawnW) * 0.5f
            val top = (containerHeight - drawnH) * 0.5f
            return Rect(left, top, left + drawnW, top + drawnH)
        }

        fun toScreenOffset(imgNorm: Offset, imageRect: Rect): Offset {
            return Offset(
                x = imageRect.left + imgNorm.x * imageRect.width,
                y = imageRect.top + imgNorm.y * imageRect.height
            )
        }

        fun toImageNormalized(screenPx: Offset, imageRect: Rect): Offset {
            return Offset(
                x = (screenPx.x - imageRect.left) / imageRect.width,
                y = (screenPx.y - imageRect.top) / imageRect.height
            )
        }

        private fun solveUnitSquareToQuad(
            tl: Offset,
            tr: Offset,
            br: Offset,
            bl: Offset
        ): DoubleArray {
            val correspondences = arrayOf(
                Triple(0.0, 0.0, tl),
                Triple(1.0, 0.0, tr),
                Triple(1.0, 1.0, br),
                Triple(0.0, 1.0, bl)
            )
            val a = Array(8) { DoubleArray(8) }
            val b = DoubleArray(8)
            var r = 0
            for ((u, v, pt) in correspondences) {
                val x = pt.x.toDouble()
                val y = pt.y.toDouble()
                a[r][0] = u
                a[r][1] = v
                a[r][2] = 1.0
                a[r][6] = -u * x
                a[r][7] = -v * x
                b[r] = x
                r++
                a[r][3] = u
                a[r][4] = v
                a[r][5] = 1.0
                a[r][6] = -u * y
                a[r][7] = -v * y
                b[r] = y
                r++
            }
            val h = solveLinearSystem(a, b)
            return doubleArrayOf(h[0], h[1], h[2], h[3], h[4], h[5], h[6], h[7], 1.0)
        }

        private fun solveLinearSystem(a: Array<DoubleArray>, b: DoubleArray): DoubleArray {
            val n = b.size
            val m = Array(n) { i ->
                DoubleArray(n + 1) { j -> if (j < n) a[i][j] else b[i] }
            }
            for (col in 0 until n) {
                var pivot = col
                var best = abs(m[col][col])
                for (row in col + 1 until n) {
                    val value = abs(m[row][col])
                    if (value > best) {
                        best = value
                        pivot = row
                    }
                }
                if (pivot != col) {
                    val tmp = m[col]
                    m[col] = m[pivot]
                    m[pivot] = tmp
                }
                val div = m[col][col]
                for (j in col..n) {
                    m[col][j] /= div
                }
                for (row in 0 until n) {
                    if (row != col) {
                        val factor = m[row][col]
                        for (j in col..n) {
                            m[row][j] -= factor * m[col][j]
                        }
                    }
                }
            }
            return DoubleArray(n) { i -> m[i][n] }
        }

        private fun invert3x3(m: DoubleArray): DoubleArray {
            val a = m[0]; val b = m[1]; val c = m[2]
            val d = m[3]; val e = m[4]; val f = m[5]
            val g = m[6]; val h = m[7]; val i = m[8]

            val c00 = e * i - f * h
            val c01 = -(d * i - f * g)
            val c02 = d * h - e * g
            val c10 = -(b * i - c * h)
            val c11 = a * i - c * g
            val c12 = -(a * h - b * g)
            val c20 = b * f - c * e
            val c21 = -(a * f - c * d)
            val c22 = a * e - b * d

            val det = a * c00 + b * c01 + c * c02
            require(abs(det) > 1e-12) { "Degenerate homography matrix; check Board25DConfig corners." }
            val invDet = 1.0 / det
            return doubleArrayOf(
                c00 * invDet, c10 * invDet, c20 * invDet,
                c01 * invDet, c11 * invDet, c21 * invDet,
                c02 * invDet, c12 * invDet, c22 * invDet
            )
        }
    }
}
