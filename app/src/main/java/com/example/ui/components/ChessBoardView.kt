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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.BoardState
import com.example.chess.ChessMove
import com.example.chess.Square
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ChessBoardView(
    boardState: BoardState,
    palette: BoardPalette,
    flipped: Boolean,
    selectedSquare: Square?,
    legalMoves: List<ChessMove>,
    interactive: Boolean,
    onSquareClick: (Square) -> Unit,
    modifier: Modifier = Modifier
) {
    val legalTargets = remember(legalMoves) { legalMoves.map { it.to }.toSet() }
    val lastMove = boardState.lastMove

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
                .clip(RoundedCornerShape(8.dp))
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
                                    // Selected square tint
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(palette.selectedHighlight)
                                        )
                                    }

                                    // King in check radial glow
                                    if (isKingCheck) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawRect(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        palette.checkGlow,
                                                        palette.checkGlow.copy(alpha = 0.45f),
                                                        Color.Transparent
                                                    ),
                                                    center = Offset(size.width / 2f, size.height / 2f),
                                                    radius = size.maxDimension * 0.72f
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

                                    // Chess Piece
                                    if (piece != null) {
                                        ChessPieceIcon(
                                            piece = piece,
                                            size = squareSize * 0.86f
                                        )
                                    }

                                    // Legal Move Indicator
                                    if (isLegalTarget) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val center = Offset(size.width / 2f, size.height / 2f)
                                            if (piece != null) {
                                                // Capture ring around enemy piece
                                                drawCircle(
                                                    color = palette.legalDot,
                                                    radius = size.minDimension * 0.44f,
                                                    center = center,
                                                    style = Stroke(width = size.minDimension * 0.095f)
                                                )
                                            } else {
                                                // Quiet move center dot
                                                drawCircle(
                                                    color = palette.legalDot,
                                                    radius = size.minDimension * 0.165f,
                                                    center = center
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
    }
}
