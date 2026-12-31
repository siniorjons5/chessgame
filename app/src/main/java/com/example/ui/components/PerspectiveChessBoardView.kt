package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.material3.Text
import com.example.R
import com.example.chess.BoardState
import com.example.chess.ChessMove
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.ChessPieceSets
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPieceAppearance
import com.example.ui.theme.PieceSets25D
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val SelectedGreenFill25D = Color(0x6627C96F)
private val SelectedGreenBorder25D = Color(0xF02ECC71)
private val ThreatenedRedFill25D = Color(0x52E53935)
private val ThreatenedRedBorder25D = Color(0xF0E53935)
private val LastMoveGlowFill25D = Color(0x55E9B949)
private val LastMoveGlowBorder25D = Color(0xCCFFE082)
private val MoveArrowColor25D = Color(0xCCF5B83D)
private val MoveArrowOutline25D = Color(0x99382205)

@Composable
fun PerspectiveChessBoardView(
    boardState: BoardState,
    palette: BoardPalette,
    flipped: Boolean,
    selectedSquare: Square?,
    legalMoves: List<ChessMove>,
    threatenedSquares: Set<Square>,
    interactive: Boolean,
    onSquareClick: (Square) -> Unit,
    modifier: Modifier = Modifier,
    transparentOccludingPieces: Boolean = true,
    calibrationOverride: Board25DCalibration? = null
) {
    val geometry = remember(palette.id) { Board25DThemes.geometryFor(palette.id) }
    val calibration = calibrationOverride ?: geometry.calibration
    val boardDrawableRes = remember(palette.id) { board25DDrawableFor(palette.id) }
    val legalTargets = remember(legalMoves) { legalMoves.map { it.to }.toSet() }
    val lastMove = boardState.lastMove
    val appearance = LocalPieceAppearance.current
    val userPieceScale = appearance.pieceScaleFactor
        .coerceIn(ChessPieceSets.MIN_PIECE_SCALE, 1.18f)

    val density = LocalDensity.current
    val selectedMotion = rememberSelectedPieceMotion(selectedSquare)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .shadow(16.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(palette.frameOuter)
                .border(1.2.dp, AntiqueGold.copy(alpha = 0.36f), RoundedCornerShape(16.dp))
                .semantics { contentDescription = "صفحه شطرنج ۲.۵ بعدی" }
                .testTag("chess_board")
        ) {
            val containerW = constraints.maxWidth.toFloat()
            val containerH = constraints.maxHeight.toFloat()
            val imageRect = remember(containerW, containerH, geometry.imageWidth, geometry.imageHeight) {
                Board25DCalibration.computeFitRect(
                    containerWidth = containerW,
                    containerHeight = containerH,
                    imageWidth = geometry.imageWidth,
                    imageHeight = geometry.imageHeight
                )
            }

            // Locked 2.5D board container with exact inverse-perspective tap hit-testing
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(flipped, interactive, imageRect, calibration) {
                        if (!interactive) return@pointerInput
                        detectTapGestures { tapOffset ->
                            val hit = calibration.hitTestSquare(tapOffset, imageRect, flipped)
                            if (hit != null) {
                                onSquareClick(hit)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // 1. Background 2.5D board image (exact aspect ratio, non-scrolling)
                Image(
                    painter = painterResource(id = boardDrawableRes),
                    contentDescription = "تخته شطرنج ۲.۵ بعدی ${palette.titleFa}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                // 2. Flat perspective-projected highlights, legal move ellipses, drop shadows & move arrow
                if (imageRect.width > 0f && imageRect.height > 0f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Draw highlights per square in trapezoidal projection
                        for (visualRow in 0..7) {
                            val boardRow = if (flipped) 7 - visualRow else visualRow
                            for (visualCol in 0..7) {
                                val boardCol = if (flipped) 7 - visualCol else visualCol
                                val square = Square(boardRow, boardCol)
                                val isSelected = selectedSquare == square
                                val isLastMoveSq = lastMove?.from == square || lastMove?.to == square
                                val isKingCheck = boardState.kingInCheckSquare == square
                                val isThreatened = square in threatenedSquares && !isSelected
                                val isLegalTarget = square in legalTargets
                                val hasPiece = boardState.pieceAt(square) != null

                                if (!isSelected && !isLastMoveSq && !isKingCheck && !isThreatened && !isLegalTarget) {
                                    continue
                                }

                                val quad = calibration.squareQuadScreen(visualRow, visualCol, imageRect)
                                val path = quadToPath(quad)

                                if (isLastMoveSq) {
                                    drawPath(path, color = LastMoveGlowFill25D, style = Fill)
                                    drawPath(path, color = LastMoveGlowBorder25D, style = Stroke(width = 2.0f))
                                }

                                if (isSelected) {
                                    drawPath(path, color = SelectedGreenFill25D, style = Fill)
                                    drawPath(path, color = SelectedGreenBorder25D, style = Stroke(width = 3.2f, join = StrokeJoin.Round))
                                }

                                if (isThreatened && !isKingCheck) {
                                    drawPath(path, color = ThreatenedRedFill25D, style = Fill)
                                    drawPath(path, color = ThreatenedRedBorder25D, style = Stroke(width = 2.8f, join = StrokeJoin.Round))
                                }

                                if (isKingCheck) {
                                    val center = calibration.squareCenterScreen(visualRow, visualCol, imageRect)
                                    val localW = calibration.squareWidthScreen(visualRow, visualCol, imageRect)
                                    clipPath(path) {
                                        drawRect(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    palette.checkGlow,
                                                    palette.checkGlow.copy(alpha = 0.55f),
                                                    Color.Transparent
                                                ),
                                                center = center,
                                                radius = localW * 0.90f
                                            )
                                        )
                                    }
                                    drawPath(path, color = ThreatenedRedBorder25D, style = Stroke(width = 2.6f))
                                }

                                if (isLegalTarget) {
                                    drawPerspectiveMoveIndicator(
                                        calibration = calibration,
                                        visualRow = visualRow,
                                        visualCol = visualCol,
                                        imageRect = imageRect,
                                        isCapture = hasPiece
                                    )
                                }
                            }
                        }

                        // Last-move arrow following projected square centers
                        if (lastMove != null) {
                            drawPerspectiveLastMoveArrow(
                                move = lastMove,
                                flipped = flipped,
                                calibration = calibration,
                                imageRect = imageRect
                            )
                        }

                        // Soft elliptical contact drop shadows rendered strictly back-to-front under pieces
                        val frontTileW = calibration.frontTileWidthScreen(imageRect)
                        for (visualRow in 0..7) {
                            val boardRow = if (flipped) 7 - visualRow else visualRow
                            val rowDepthScale = calibration.pieceScaleForVisualRow(visualRow)
                            val shadowW = frontTileW * Board25DConfig.shadowWidthFactor * rowDepthScale * userPieceScale
                            val shadowH = frontTileW * Board25DConfig.shadowHeightFactor * rowDepthScale * userPieceScale

                            for (visualCol in 0..7) {
                                val boardCol = if (flipped) 7 - visualCol else visualCol
                                val piece = boardState.pieceAt(Square(boardRow, boardCol)) ?: continue
                                val baseAnchor = calibration.squareBaseAnchorScreen(visualRow, visualCol, imageRect)
                                val shadowCenter = Offset(
                                    x = baseAnchor.x,
                                    y = baseAnchor.y + shadowH * (Board25DConfig.shadowYOffsetFraction * 4f)
                                )
                                val isShadowSelected = selectedSquare == Square(boardRow, boardCol)
                                val shadowFactor = if (isShadowSelected) selectedMotion.shadowScale else 1f
                                drawPerspectiveDropShadow(
                                    center = shadowCenter,
                                    width = shadowW * shadowFactor,
                                    height = shadowH * shadowFactor,
                                    alpha = (Board25DConfig.shadowAlpha + if (piece.color == PieceColor.BLACK) 0.05f else 0f) *
                                        if (isShadowSelected) 0.72f else 1f
                                )
                            }
                        }
                    }

                    // 3. Depth-sorted pieces: Rank 8 (visualRow = 0) drawn FIRST, Rank 1 (visualRow = 7) LAST
                    // TopStart alignment ensures IntOffset(topLeftX, topLeftY) is relative to (0, 0).
                    val frontTileW = calibration.frontTileWidthScreen(imageRect)
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopStart
                    ) {
                        // Subtle coordinate hints only when board is flipped (since carved wood labels are A-H / 8-1)
                        if (flipped) {
                            for (i in 0..7) {
                                val rankAnchor = calibration.squareQuadScreen(i, 0, imageRect)[0]
                                val fileAnchor = calibration.squareQuadScreen(7, i, imageRect)[2]
                                Text(
                                    text = (i + 1).toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    color = Color(0xFFFFF3DC).copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (rankAnchor.x + 3f).roundToInt(),
                                                (rankAnchor.y + 1f).roundToInt()
                                            )
                                        }
                                )
                                Text(
                                    text = ('h'.code - i).toChar().toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    color = Color(0xFFFFF3DC).copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (fileAnchor.x - 14f).roundToInt(),
                                                (fileAnchor.y - 16f).roundToInt()
                                            )
                                        }
                                )
                            }
                        }

                        for (visualRow in 0..7) {
                            val boardRow = if (flipped) 7 - visualRow else visualRow
                            val rowScale = calibration.pieceScaleForVisualRow(visualRow)

                            for (visualCol in 0..7) {
                                val boardCol = if (flipped) 7 - visualCol else visualCol
                                val square = Square(boardRow, boardCol)
                                val piece = boardState.pieceAt(square) ?: continue

                                val isSelected = selectedSquare == square
                                val isKingCheck = boardState.kingInCheckSquare == square
                                val isThreatened = square in threatenedSquares && !isSelected
                                val visualState = when {
                                    isSelected -> PieceVisualState.SELECTED_GREEN
                                    isKingCheck || isThreatened -> PieceVisualState.THREATENED_RED
                                    else -> PieceVisualState.NORMAL
                                }

                                val pieceSetId = appearance.setIdFor(piece.color)
                                val piece25DSetId = PieceSets25D.normalizeId(appearance.pieceSet25DIdFor(piece.color))
                                val piece25DSetDef = PieceSets25D.findById(piece25DSetId)
                                val useStone25D = Board25DConfig.useStone25DPiecesByDefault &&
                                    pieceSetId == ChessPieceSets.CLASSIC_ID

                                val baseAnchor = calibration.squareBaseAnchorScreen(visualRow, visualCol, imageRect)
                                val drawWidthPx: Float
                                val drawHeightPx: Float
                                val baselineFraction: Float

                                if (useStone25D) {
                                    drawWidthPx = frontTileW * Board25DConfig.stone25DSpriteWidthToFrontTileWidth *
                                        rowScale * userPieceScale
                                    drawHeightPx = drawWidthPx * Board25DConfig.stone25DSpriteAspectHeightOverWidth
                                    baselineFraction = Board25DConfig.stone25DBaseBaselineFraction
                                } else {
                                    val sizePx = frontTileW * Board25DConfig.standardPieceSizeToFrontTileWidth *
                                        rowScale * userPieceScale
                                    drawWidthPx = sizePx
                                    drawHeightPx = sizePx
                                    baselineFraction = Board25DConfig.standardPieceBaseBaselineFraction
                                }

                                val liftPx = if (isSelected) drawHeightPx * selectedMotion.liftFraction else 0f

                                // If enabled, fade a foreground piece when it visually overlaps a piece
                                // sitting behind it (lower visualRow) in the same file so the behind piece stays visible.
                                val occludesBehindPiece = transparentOccludingPieces && !isSelected && (
                                    (visualRow >= 1 && boardState.pieceAt(
                                        Square(
                                            row = if (flipped) 7 - (visualRow - 1) else visualRow - 1,
                                            col = boardCol
                                        )
                                    ) != null) ||
                                        (useStone25D &&
                                            (piece.type == PieceType.KING || piece.type == PieceType.QUEEN || piece.type == PieceType.BISHOP) &&
                                            visualRow >= 2 &&
                                            boardState.pieceAt(
                                                Square(
                                                    row = if (flipped) 7 - (visualRow - 2) else visualRow - 2,
                                                    col = boardCol
                                                )
                                            ) != null)
                                    )
                                val pieceAlpha = if (occludesBehindPiece) {
                                    val behindSq1 = if (visualRow >= 1) Square(if (flipped) 7 - (visualRow - 1) else visualRow - 1, boardCol) else null
                                    val behindIsPriority = behindSq1 != null && (behindSq1 == selectedSquare || behindSq1 == boardState.kingInCheckSquare)
                                    if (behindIsPriority) 0.34f else 0.50f
                                } else {
                                    1f
                                }

                                val useSpriteAnim = isSelected && useStone25D &&
                                    piece25DSetDef.hasSpriteAnim(piece.color)
                                val animFrameBitmap = rememberSelected25DAnimFrame(
                                    setId = piece25DSetId,
                                    piece = piece,
                                    isSelected = useSpriteAnim
                                )
                                val showingSpriteAnim = animFrameBitmap != null

                                val renderWidthPx = if (showingSpriteAnim) {
                                    drawWidthPx * PieceSets25D.ANIM_WIDTH_RATIO_OVER_STATIC
                                } else {
                                    drawWidthPx
                                }
                                val topLeftX = (baseAnchor.x - renderWidthPx * 0.5f).roundToInt()
                                val topLeftY = (baseAnchor.y - drawHeightPx * baselineFraction -
                                    if (showingSpriteAnim) 0f else liftPx).roundToInt()
                                val widthDp = with(density) { renderWidthPx.toDp() }
                                val heightDp = with(density) { drawHeightPx.toDp() }

                                val zIndexValue = (visualRow * 10 + visualCol + if (isSelected) 5 else 0).toFloat()

                                Box(
                                    modifier = Modifier
                                        .zIndex(zIndexValue)
                                        .offset { IntOffset(topLeftX, topLeftY) }
                                        .size(width = widthDp, height = heightDp)
                                        .alpha(pieceAlpha)
                                        .then(
                                            if (isSelected && !showingSpriteAnim) {
                                                Modifier.graphicsLayer {
                                                    transformOrigin = TransformOrigin(0.5f, baselineFraction)
                                                    rotationZ = selectedMotion.rotationDeg
                                                    scaleX = selectedMotion.scaleX
                                                    scaleY = selectedMotion.scaleY
                                                }
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    if (isSelected && !showingSpriteAnim) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawSelectionMotionArcs(
                                                center = Offset(size.width * 0.5f, size.height * 0.42f),
                                                pieceWidth = size.width * 0.85f,
                                                pieceHeight = size.height * 0.82f,
                                                rotationDeg = 0f,
                                                alpha = selectedMotion.motionArcAlpha,
                                                color = Color(0xFFFFE082)
                                            )
                                        }
                                    }
                                    if (useStone25D) {
                                        Stone25DPieceSprite(
                                            setId = piece25DSetId,
                                            piece = piece,
                                            visualState = visualState,
                                            animFrameOverride = animFrameBitmap,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        ChessPieceIcon(
                                            piece = piece,
                                            size = widthDp,
                                            visualState = visualState
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Stone25DPieceSprite(
    setId: String,
    piece: ChessPiece,
    visualState: PieceVisualState,
    animFrameOverride: androidx.compose.ui.graphics.ImageBitmap? = null,
    modifier: Modifier = Modifier
) {
    val stateTint = when (visualState) {
        PieceVisualState.SELECTED_GREEN -> ColorFilter.tint(Color(0x342ECC71), BlendMode.SrcAtop)
        PieceVisualState.THREATENED_RED -> ColorFilter.tint(Color(0x48FF3B3B), BlendMode.SrcAtop)
        PieceVisualState.NORMAL -> null
    }
    val desc = "${pieceColorFa(piece.color)} ${pieceTypeFa(piece.type)}"
    if (animFrameOverride != null) {
        Image(
            bitmap = animFrameOverride,
            contentDescription = desc,
            contentScale = ContentScale.Fit,
            colorFilter = stateTint,
            modifier = modifier
        )
        return
    }
    val assetBitmap = rememberPiece25DStaticBitmap(setId = setId, piece = piece)
    if (assetBitmap != null) {
        Image(
            bitmap = assetBitmap,
            contentDescription = desc,
            contentScale = ContentScale.Fit,
            colorFilter = stateTint,
            modifier = modifier
        )
    } else {
        val resId = stone25DDrawableFor(piece)
        Image(
            painter = painterResource(id = resId),
            contentDescription = desc,
            contentScale = ContentScale.Fit,
            colorFilter = stateTint,
            modifier = modifier
        )
    }
}

@DrawableRes
internal fun stone25DDrawableFor(piece: ChessPiece): Int {
    return when (piece.color) {
        PieceColor.WHITE -> when (piece.type) {
            PieceType.KING -> R.drawable.piece_25d_white_king
            PieceType.QUEEN -> R.drawable.piece_25d_white_queen
            PieceType.BISHOP -> R.drawable.piece_25d_white_bishop
            PieceType.KNIGHT -> R.drawable.piece_25d_white_knight
            PieceType.ROOK -> R.drawable.piece_25d_white_rook
            PieceType.PAWN -> R.drawable.piece_25d_white_pawn
        }
        PieceColor.BLACK -> when (piece.type) {
            PieceType.KING -> R.drawable.piece_25d_black_king
            PieceType.QUEEN -> R.drawable.piece_25d_black_queen
            PieceType.BISHOP -> R.drawable.piece_25d_black_bishop
            PieceType.KNIGHT -> R.drawable.piece_25d_black_knight
            PieceType.ROOK -> R.drawable.piece_25d_black_rook
            PieceType.PAWN -> R.drawable.piece_25d_black_pawn
        }
    }
}

@DrawableRes
fun board25DDrawableFor(themeId: String): Int = when (themeId) {
    Board25DThemes.ID_WALNUT_PLUS -> R.drawable.chess_board_25d_walnut_plus
    Board25DThemes.ID_EMERALD_GOLD -> R.drawable.chess_board_25d_emerald_gold
    Board25DThemes.ID_STONE -> R.drawable.chess_board_25d_stone
    Board25DThemes.ID_CRIMSON -> R.drawable.chess_board_25d_crimson
    Board25DThemes.ID_SAPPHIRE -> R.drawable.chess_board_25d_sapphire
    else -> R.drawable.chess_board_25d
}

private fun quadToPath(quad: List<Offset>): Path {
    return Path().apply {
        moveTo(quad[0].x, quad[0].y)
        lineTo(quad[1].x, quad[1].y)
        lineTo(quad[2].x, quad[2].y)
        lineTo(quad[3].x, quad[3].y)
        close()
    }
}

private fun DrawScope.drawPerspectiveMoveIndicator(
    calibration: Board25DCalibration,
    visualRow: Int,
    visualCol: Int,
    imageRect: Rect,
    isCapture: Boolean
) {
    val center = calibration.squareCenterScreen(visualRow, visualCol, imageRect)
    val localW = calibration.squareWidthScreen(visualRow, visualCol, imageRect)
    val localH = calibration.squareHeightScreen(visualRow, visualCol, imageRect)
    val rx = if (isCapture) localW * 0.40f else localW * 0.17f
    val ry = if (isCapture) localH * 0.40f else localH * 0.19f
    val ovalRect = Rect(
        left = center.x - rx,
        top = center.y - ry,
        right = center.x + rx,
        bottom = center.y + ry
    )
    if (isCapture) {
        drawOval(
            color = SelectedGreenBorder25D.copy(alpha = 0.90f),
            topLeft = ovalRect.topLeft,
            size = ovalRect.size,
            style = Stroke(width = localW * 0.085f)
        )
    } else {
        drawOval(
            color = Color(0x66123320),
            topLeft = Rect(ovalRect.left, ovalRect.top + 2f, ovalRect.right, ovalRect.bottom + 2f).topLeft,
            size = ovalRect.size
        )
        drawOval(
            color = SelectedGreenBorder25D.copy(alpha = 0.88f),
            topLeft = ovalRect.topLeft,
            size = ovalRect.size
        )
    }
}

private fun DrawScope.drawPerspectiveDropShadow(
    center: Offset,
    width: Float,
    height: Float,
    alpha: Float
) {
    val halfW = width * 0.5f
    val halfH = height * 0.5f
    if (halfW <= 1f || halfH <= 1f) return
    val scaleY = halfH / halfW
    withTransform({
        translate(left = center.x, top = center.y)
        scale(scaleX = 1f, scaleY = scaleY, pivot = Offset.Zero)
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = alpha.coerceIn(0f, 0.85f)),
                    Color.Black.copy(alpha = (alpha * 0.55f).coerceIn(0f, 0.6f)),
                    Color.Transparent
                ),
                center = Offset.Zero,
                radius = halfW
            ),
            radius = halfW,
            center = Offset.Zero
        )
    }
}

private fun DrawScope.drawPerspectiveLastMoveArrow(
    move: ChessMove,
    flipped: Boolean,
    calibration: Board25DCalibration,
    imageRect: Rect
) {
    fun centerOf(sq: Square): Offset {
        val vRow = if (flipped) 7 - sq.row else sq.row
        val vCol = if (flipped) 7 - sq.col else sq.col
        return calibration.squareCenterScreen(vRow, vCol, imageRect)
    }

    val start = centerOf(move.from)
    val end = centerOf(move.to)
    val avgW = (
        calibration.squareWidthScreen(if (flipped) 7 - move.from.row else move.from.row, if (flipped) 7 - move.from.col else move.from.col, imageRect) +
            calibration.squareWidthScreen(if (flipped) 7 - move.to.row else move.to.row, if (flipped) 7 - move.to.col else move.to.col, imageRect)
        ) * 0.5f
    val strokeWidth = avgW * 0.135f
    val outlineWidth = strokeWidth + avgW * 0.05f
    val headLen = avgW * 0.34f
    val headSpread = PI / 5.5

    val dr = abs(move.to.row - move.from.row)
    val dc = abs(move.to.col - move.from.col)
    val isKnightMove = (dr == 2 && dc == 1) || (dr == 1 && dc == 2)

    if (isKnightMove) {
        val elbowSq = if (dr == 2) Square(move.to.row, move.from.col) else Square(move.from.row, move.to.col)
        val elbow = centerOf(elbowSq)
        val angle = atan2((end.y - elbow.y).toDouble(), (end.x - elbow.x).toDouble())
        val shaftEnd = Offset(
            x = end.x - (cos(angle) * headLen * 0.65).toFloat(),
            y = end.y - (sin(angle) * headLen * 0.65).toFloat()
        )
        val path = Path().apply {
            moveTo(start.x, start.y)
            lineTo(elbow.x, elbow.y)
            lineTo(shaftEnd.x, shaftEnd.y)
        }
        drawPath(path, MoveArrowOutline25D, style = Stroke(width = outlineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, MoveArrowColor25D, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPerspectiveArrowHead(end, angle, headLen, headSpread)
    } else {
        val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
        val shaftStart = Offset(
            x = start.x + (cos(angle) * avgW * 0.16).toFloat(),
            y = start.y + (sin(angle) * avgW * 0.16).toFloat()
        )
        val shaftEnd = Offset(
            x = end.x - (cos(angle) * headLen * 0.65).toFloat(),
            y = end.y - (sin(angle) * headLen * 0.65).toFloat()
        )
        drawLine(MoveArrowOutline25D, shaftStart, shaftEnd, strokeWidth = outlineWidth, cap = StrokeCap.Round)
        drawLine(MoveArrowColor25D, shaftStart, shaftEnd, strokeWidth = strokeWidth, cap = StrokeCap.Round)
        drawPerspectiveArrowHead(end, angle, headLen, headSpread)
    }

    drawCircle(MoveArrowOutline25D, radius = avgW * 0.12f, center = start)
    drawCircle(MoveArrowColor25D, radius = avgW * 0.088f, center = start)
}

private fun DrawScope.drawPerspectiveArrowHead(
    tip: Offset,
    angle: Double,
    headLen: Float,
    spread: Double
) {
    val p1 = Offset(
        x = tip.x - (cos(angle - spread) * headLen).toFloat(),
        y = tip.y - (sin(angle - spread) * headLen).toFloat()
    )
    val p2 = Offset(
        x = tip.x - (cos(angle + spread) * headLen).toFloat(),
        y = tip.y - (sin(angle + spread) * headLen).toFloat()
    )
    val headPath = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        close()
    }
    drawPath(headPath, color = MoveArrowOutline25D, style = Stroke(width = 3.0f, join = StrokeJoin.Round))
    drawPath(headPath, color = MoveArrowColor25D, style = Fill)
}
