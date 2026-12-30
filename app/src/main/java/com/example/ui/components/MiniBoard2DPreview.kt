package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.chess.BoardState
import com.example.chess.Square
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.ChessPieceSets
import com.example.ui.theme.PieceAppearanceConfig

private val MiniSelectedBorder = Color(0xEE2ECC71)
private val MiniLastMoveLight = Color(0xFFE3CA82)
private val MiniLastMoveDark = Color(0xFFA67C3E)

/**
 * Compact flat 2D radar preview of the live chess position.
 * Always displays all 64 squares clearly using crisp classic vector pieces,
 * regardless of the main 2.5D board's zoom level or pan offset.
 */
@Composable
fun MiniBoard2DPreview(
    boardState: BoardState,
    palette: BoardPalette,
    flipped: Boolean,
    selectedSquare: Square?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val classicAppearance = PieceAppearanceConfig(setId = ChessPieceSets.CLASSIC_ID)
    val lastMove = boardState.lastMove

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.frameOuter)
                .border(1.2.dp, AntiqueGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .then(
                    if (onClick != null) {
                        Modifier.clickable(onClick = onClick)
                    } else {
                        Modifier
                    }
                )
                .padding(2.dp)
                .clip(RoundedCornerShape(7.dp))
                .semantics { contentDescription = "نمای کوچک دوبعدی بازی" }
                .testTag("mini_board_2d")
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val cellSize = maxWidth / 8f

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
                                val isLastMove = lastMove?.from == square || lastMove?.to == square
                                val isCheck = boardState.kingInCheckSquare == square

                                val sqColor = when {
                                    isLastMove && isLight -> MiniLastMoveLight
                                    isLastMove && !isLight -> MiniLastMoveDark
                                    isLight -> palette.lightSquare
                                    else -> palette.darkSquare
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(sqColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCheck) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawRect(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        Color(0xFFE03838),
                                                        Color.Transparent
                                                    ),
                                                    center = Offset(size.width / 2f, size.height / 2f),
                                                    radius = size.maxDimension * 0.8f
                                                )
                                            )
                                        }
                                    }

                                    if (isSelected) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawRect(
                                                color = MiniSelectedBorder,
                                                style = Stroke(width = 2.2f)
                                            )
                                        }
                                    }

                                    if (piece != null) {
                                        ChessPieceIcon(
                                            piece = piece,
                                            size = cellSize * 0.92f,
                                            appearanceOverride = classicAppearance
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
