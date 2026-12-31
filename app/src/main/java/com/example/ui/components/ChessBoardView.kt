package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.BoardState
import com.example.chess.ChessMove
import com.example.chess.ChessPiece
import com.example.chess.GameStatus
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.ChessPieceSets
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPieceAppearance
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val SelectedGreenFill = Color(0x6627C96F)
private val SelectedGreenBorder = Color(0xEE2ECC71)
private val ThreatenedRedFill = Color(0x52E53935)
private val ThreatenedRedBorder = Color(0xEEE53935)
private val MoveArrowColor = Color(0xCCF5B83D)
private val MoveArrowOutline = Color(0x99382205)

@Composable
fun ChessBoardView(
    boardState: BoardState,
    palette: BoardPalette,
    flipped: Boolean,
    selectedSquare: Square?,
    legalMoves: List<ChessMove>,
    threatenedSquares: Set<Square>,
    interactive: Boolean,
    onSquareClick: (Square) -> Unit,
    modifier: Modifier = Modifier,
    transparentOccludingPieces: Boolean = true
) {
    if (palette.isPerspective25D) {
        val boardAspect = remember(palette.id) {
            Board25DThemes.geometryFor(palette.id).aspectRatio
        }
        PerspectiveChessBoardView(
            boardState = boardState,
            palette = palette,
            flipped = flipped,
            selectedSquare = selectedSquare,
            legalMoves = legalMoves,
            threatenedSquares = threatenedSquares,
            interactive = interactive,
            onSquareClick = onSquareClick,
            transparentOccludingPieces = transparentOccludingPieces,
            modifier = modifier.aspectRatio(boardAspect)
        )
        return
    }

    val legalTargets = remember(legalMoves) { legalMoves.map { it.to }.toSet() }
    val lastMove = boardState.lastMove
    val pieceScale = LocalPieceAppearance.current.pieceScaleFactor
        .coerceIn(ChessPieceSets.MIN_PIECE_SCALE, ChessPieceSets.MAX_PIECE_SCALE)
    val selectedMotion = rememberSelectedPieceMotion(selectedSquare)
    val defeatedKingColor = (boardState.status as? GameStatus.Checkmate)?.winner?.opposite

    var prevHistorySize by remember { mutableIntStateOf(boardState.history.size) }
    var shatterPiece by remember { mutableStateOf<ChessPiece?>(null) }
    var shatterSquare by remember { mutableStateOf<Square?>(null) }
    val shatterProgress = remember { Animatable(1f) }

    LaunchedEffect(boardState.history.size) {
        val currentSize = boardState.history.size
        val lastRecord = boardState.history.lastOrNull()
        if (currentSize > prevHistorySize && lastRecord?.capturedPiece != null) {
            val capturedSq = if (lastRecord.move.isEnPassant) {
                Square(lastRecord.move.from.row, lastRecord.move.to.col)
            } else {
                lastRecord.move.to
            }
            shatterPiece = lastRecord.capturedPiece
            shatterSquare = capturedSq
            shatterProgress.snapTo(0f)
            shatterProgress.animateTo(1f, animationSpec = tween(durationMillis = 480))
            shatterPiece = null
            shatterSquare = null
        } else if (currentSize < prevHistorySize) {
            shatterPiece = null
            shatterSquare = null
            shatterProgress.snapTo(1f)
        }
        prevHistorySize = currentSize
    }

    // Chessboard coordinates always follow international LTR file ordering (a..h)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .aspectRatio(1f)
                .shadow(14.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(palette.frameOuter)
                .border(1.5.dp, AntiqueGold.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                .padding(6.dp)
                .border(1.dp, palette.frameInner, RoundedCornerShape(8.dp))
                .testTag("chess_board")
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val squareSize = maxWidth / 8f

                Column(modifier = Modifier.fillMaxSize()) {
                    for (visualRow in 0..7) {
                        val boardRow = if (flipped) 7 - visualRow else visualRow
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            for (visualCol in 0..7) {
                                val boardCol = if (flipped) 7 - visualCol else visualCol
                                val square = Square(boardRow, boardCol)
                                val piece = boardState.pieceAt(square)
                                val isLight = (boardRow + boardCol) % 2 == 0
                                val isSelected = selectedSquare == square
                                val isLegalTarget = square in legalTargets
                                val isLastMoveSq = lastMove?.from == square || lastMove?.to == square
                                val isKingCheck = boardState.kingInCheckSquare == square
                                val isThreatened = square in threatenedSquares && !isSelected

                                val baseColor = when {
                                    isLastMoveSq && isLight -> palette.lastMoveLight
                                    isLastMoveSq && !isLight -> palette.lastMoveDark
                                    isLight -> palette.lightSquare
                                    else -> palette.darkSquare
                                }

                                val coordColor = if (isLight) {
                                    palette.darkSquare.copy(alpha = 0.85f)
                                } else {
                                    palette.lightSquare.copy(alpha = 0.85f)
                                }

                                val pieceVisualState = when {
                                    isSelected -> PieceVisualState.SELECTED_GREEN
                                    isKingCheck || isThreatened -> PieceVisualState.THREATENED_RED
                                    else -> PieceVisualState.NORMAL
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(baseColor)
                                        .testTag("square_${square.toAlgebraic()}")
                                        .clickable(
                                            enabled = interactive,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            onSquareClick(square)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Selected square vivid green highlight & frame
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(SelectedGreenFill)
                                                .border(2.2.dp, SelectedGreenBorder)
                                        )
                                    }

                                    // Threatened piece crimson danger aura & border
                                    if (isThreatened && !isKingCheck) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(ThreatenedRedFill)
                                                .border(2.dp, ThreatenedRedBorder)
                                        )
                                    }

                                    // King in check radial glow
                                    if (isKingCheck) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawRect(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        palette.checkGlow,
                                                        palette.checkGlow.copy(alpha = 0.50f),
                                                        Color.Transparent
                                                    ),
                                                    center = Offset(size.width / 2f, size.height / 2f),
                                                    radius = size.maxDimension * 0.78f
                                                )
                                            )
                                        }
                                    }

                                    // Rank coordinate on leftmost column
                                    if (visualCol == 0) {
                                        Text(
                                            text = (8 - boardRow).toString(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = coordColor,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(start = 2.dp, top = 1.dp)
                                        )
                                    }

                                    // File coordinate on bottommost row
                                    if (visualRow == 7) {
                                        Text(
                                            text = ('a'.code + boardCol).toChar().toString(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = coordColor,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 2.dp, bottom = 1.dp)
                                        )
                                    }

                                    // Legal Move Dot for empty squares (capture rings render over pieces below)
                                    if (isLegalTarget && piece == null) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawCircle(
                                                color = SelectedGreenBorder.copy(alpha = 0.84f),
                                                radius = size.minDimension * 0.165f,
                                                center = Offset(size.width / 2f, size.height / 2f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Last Move Path Arrow Overlay (drawn cleanly under tall piece silhouettes)
                if (lastMove != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLastMovePath(
                            move = lastMove,
                            flipped = flipped
                        )
                    }
                }

                // Dedicated non-clipping 2D Piece Layer in top-to-bottom painter's order
                // Allows Persian statues to fill squares boldly and rise gracefully at higher scale values.
                val pieceLayerBaseYOffset = 0.94f
                for (visualRow in 0..7) {
                    val boardRow = if (flipped) 7 - visualRow else visualRow
                    for (visualCol in 0..7) {
                        val boardCol = if (flipped) 7 - visualCol else visualCol
                        val square = Square(boardRow, boardCol)
                        val piece = boardState.pieceAt(square) ?: continue
                        val isSelected = selectedSquare == square
                        val isLegalCapture = square in legalTargets
                        val isKingCheck = boardState.kingInCheckSquare == square
                        val isThreatened = square in threatenedSquares && !isSelected
                        val pieceVisualState = when {
                            isSelected -> PieceVisualState.SELECTED_GREEN
                            isKingCheck || isThreatened -> PieceVisualState.THREATENED_RED
                            else -> PieceVisualState.NORMAL
                        }
                        val pieceHeightFraction = when (piece.type) {
                            PieceType.KING -> 1.00f
                            PieceType.QUEEN -> 0.96f
                            PieceType.BISHOP -> 0.92f
                            PieceType.KNIGHT -> 0.89f
                            PieceType.ROOK -> 0.86f
                            PieceType.PAWN -> 0.80f
                        }
                        val isVectorClassic = LocalPieceAppearance.current.setIdFor(piece.color) == ChessPieceSets.CLASSIC_ID
                        val boxSize = if (isVectorClassic) {
                            squareSize * (0.86f * pieceScale).coerceIn(0.55f, 1.04f)
                        } else {
                            squareSize * (0.98f * pieceScale * pieceHeightFraction).coerceIn(0.56f, 1.38f)
                        }
                        val centerX = squareSize * (visualCol + 0.5f)
                        val baseY = squareSize * (visualRow + pieceLayerBaseYOffset)

                        if (isSelected) {
                            Canvas(
                                modifier = Modifier
                                    .offset(
                                        x = squareSize * visualCol,
                                        y = squareSize * visualRow
                                    )
                                    .requiredSize(squareSize)
                            ) {
                                drawSelectionMotionArcs(
                                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                                    pieceWidth = size.width * 0.78f,
                                    pieceHeight = size.height * 0.82f,
                                    rotationDeg = 0f,
                                    alpha = selectedMotion.motionArcAlpha,
                                    color = Color(0xFFFFE082)
                                )
                            }
                        }

                        // Grounded pedestal shadow under each piece
                        if (!isVectorClassic) {
                            Canvas(
                                modifier = Modifier
                                    .offset(
                                        x = centerX - squareSize * 0.30f,
                                        y = baseY - squareSize * 0.11f
                                    )
                                    .requiredSize(
                                        width = squareSize * 0.60f,
                                        height = squareSize * 0.16f
                                    )
                            ) {
                                drawOval(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0x52000000),
                                            Color(0x1E000000),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = size.width * 0.5f
                                    )
                                )
                            }
                        }

                        val isDefeatedKing = piece.type == PieceType.KING && piece.color == defeatedKingColor

                        ChessPieceIcon(
                            piece = piece,
                            size = boxSize,
                            visualState = pieceVisualState,
                            broken = isDefeatedKing,
                            modifier = Modifier
                                .offset(
                                    x = centerX - boxSize / 2f,
                                    y = if (isVectorClassic) {
                                        squareSize * (visualRow + 0.5f) - boxSize / 2f
                                    } else {
                                        baseY - boxSize
                                    }
                                )
                                .requiredSize(boxSize)
                                .then(
                                    if (isSelected) {
                                        Modifier.graphicsLayer {
                                            transformOrigin = TransformOrigin(0.5f, 0.90f)
                                            rotationZ = selectedMotion.rotationDeg
                                            scaleX = selectedMotion.scaleX
                                            scaleY = selectedMotion.scaleY
                                            translationY = -size.height * selectedMotion.liftFraction * 0.6f
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                        )

                        // Capture ring drawn cleanly around occupied legal targets
                        if (isLegalCapture) {
                            Canvas(
                                modifier = Modifier
                                    .offset(
                                        x = squareSize * visualCol,
                                        y = squareSize * visualRow
                                    )
                                    .requiredSize(squareSize)
                            ) {
                                drawCircle(
                                    color = SelectedGreenBorder.copy(alpha = 0.88f),
                                    radius = size.minDimension * 0.44f,
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    style = Stroke(width = size.minDimension * 0.095f)
                                )
                            }
                        }
                    }
                }

                // Shattered capture crumble animation overlay
                val activeShatterPiece = shatterPiece
                val activeShatterSquare = shatterSquare
                val t = shatterProgress.value
                if (activeShatterPiece != null && activeShatterSquare != null && t < 1f) {
                    val vRow = if (flipped) 7 - activeShatterSquare.row else activeShatterSquare.row
                    val vCol = if (flipped) 7 - activeShatterSquare.col else activeShatterSquare.col
                    val isVectorClassic = LocalPieceAppearance.current.setIdFor(activeShatterPiece.color) == ChessPieceSets.CLASSIC_ID
                    val capHeightFraction = when (activeShatterPiece.type) {
                        PieceType.KING -> 1.00f
                        PieceType.QUEEN -> 0.96f
                        PieceType.BISHOP -> 0.92f
                        PieceType.KNIGHT -> 0.89f
                        PieceType.ROOK -> 0.86f
                        PieceType.PAWN -> 0.80f
                    }
                    val shatterBoxSize = if (isVectorClassic) {
                        squareSize * (0.86f * pieceScale).coerceIn(0.55f, 1.04f)
                    } else {
                        squareSize * (0.98f * pieceScale * capHeightFraction).coerceIn(0.56f, 1.38f)
                    }
                    val cx = squareSize * (vCol + 0.5f)
                    val baseY = squareSize * (vRow + pieceLayerBaseYOffset)
                    val fadeAlpha = (1f - t * t).coerceIn(0f, 1f)

                    Canvas(
                        modifier = Modifier
                            .offset(
                                x = squareSize * vCol,
                                y = squareSize * vRow
                            )
                            .requiredSize(squareSize)
                    ) {
                        val ringRadius = size.minDimension * (0.22f + 0.34f * t)
                        drawCircle(
                            color = AntiqueGold.copy(alpha = fadeAlpha * 0.65f),
                            radius = ringRadius,
                            center = Offset(size.width / 2f, size.height * 0.55f),
                            style = Stroke(width = size.minDimension * 0.06f * (1f - t * 0.6f))
                        )
                    }

                    ChessPieceIcon(
                        piece = activeShatterPiece,
                        size = shatterBoxSize,
                        broken = true,
                        modifier = Modifier
                            .offset(
                                x = cx - shatterBoxSize / 2f,
                                y = if (isVectorClassic) {
                                    squareSize * (vRow + 0.5f) - shatterBoxSize / 2f
                                } else {
                                    baseY - shatterBoxSize
                                }
                            )
                            .requiredSize(shatterBoxSize)
                            .graphicsLayer {
                                alpha = fadeAlpha
                                transformOrigin = TransformOrigin(0.5f, 0.92f)
                                scaleX = 1f + 0.08f * (1f - t)
                                scaleY = 1f - 0.14f * t
                                translationY = size.height * 0.12f * t
                                rotationZ = if (vCol % 2 == 0) -8f * t else 8f * t
                            }
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawLastMovePath(
    move: ChessMove,
    flipped: Boolean
) {
    val cellW = size.width / 8f
    val cellH = size.height / 8f

    fun squareCenter(sq: Square): Offset {
        val vRow = if (flipped) 7 - sq.row else sq.row
        val vCol = if (flipped) 7 - sq.col else sq.col
        return Offset(
            x = (vCol + 0.5f) * cellW,
            y = (vRow + 0.5f) * cellH
        )
    }

    val start = squareCenter(move.from)
    val end = squareCenter(move.to)
    val strokeWidth = cellW * 0.14f
    val outlineWidth = strokeWidth + cellW * 0.055f

    val dr = abs(move.to.row - move.from.row)
    val dc = abs(move.to.col - move.from.col)
    val isKnightMove = (dr == 2 && dc == 1) || (dr == 1 && dc == 2)

    val headLen = cellW * 0.34f
    val headSpread = PI / 5.5

    if (isKnightMove) {
        // Draw crisp L-shaped knight trajectory path
        val elbow = if (dr == 2) {
            Offset(start.x, end.y)
        } else {
            Offset(end.x, start.y)
        }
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
        drawPath(
            path = path,
            color = MoveArrowOutline,
            style = Stroke(width = outlineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = MoveArrowColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawArrowHead(end, angle, headLen, headSpread)
    } else {
        // Direct line path with origin ring & arrowhead
        val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
        val shaftStart = Offset(
            x = start.x + (cos(angle) * cellW * 0.18).toFloat(),
            y = start.y + (sin(angle) * cellW * 0.18).toFloat()
        )
        val shaftEnd = Offset(
            x = end.x - (cos(angle) * headLen * 0.65).toFloat(),
            y = end.y - (sin(angle) * headLen * 0.65).toFloat()
        )
        drawLine(
            color = MoveArrowOutline,
            start = shaftStart,
            end = shaftEnd,
            strokeWidth = outlineWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = MoveArrowColor,
            start = shaftStart,
            end = shaftEnd,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawArrowHead(end, angle, headLen, headSpread)
    }

    // Subtle origin anchor dot
    drawCircle(
        color = MoveArrowOutline,
        radius = cellW * 0.13f,
        center = start
    )
    drawCircle(
        color = MoveArrowColor,
        radius = cellW * 0.095f,
        center = start
    )
}

private fun DrawScope.drawArrowHead(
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
    drawPath(headPath, color = MoveArrowOutline, style = Stroke(width = 3.5f, join = StrokeJoin.Round))
    drawPath(headPath, color = MoveArrowColor, style = Fill)
}
