package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.theme.ChessPieceSets
import com.example.ui.theme.LocalPieceAppearance
import com.example.ui.theme.PieceAppearanceConfig

enum class PieceVisualState {
    NORMAL,
    SELECTED_GREEN,
    THREATENED_RED
}

@Composable
fun ChessPieceIcon(
    piece: ChessPiece,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    visualState: PieceVisualState = PieceVisualState.NORMAL,
    appearanceOverride: PieceAppearanceConfig? = null,
    fillBounds: Boolean = false,
    broken: Boolean = false
) {
    val pieceLabel = "${pieceColorFa(piece.color)} ${pieceTypeFa(piece.type)}"
    val appearance = appearanceOverride ?: LocalPieceAppearance.current
    val customArgb = appearance.customArgbFor(piece.color)
    val customColor = appearance.customColorFor(piece.color)

    val activeSetId = appearance.setIdFor(piece.color)
    val spriteBitmap = if (activeSetId != ChessPieceSets.CLASSIC_ID) {
        rememberPieceSprite(
            setId = activeSetId,
            type = piece.type,
            colorCol = appearance.colorColumnFor(piece.color),
            customArgb = customArgb,
            broken = broken
        )
    } else {
        null
    }

    val sizedModifier = if (fillBounds) {
        modifier.fillMaxSize()
    } else {
        modifier.size(size)
    }

    if (spriteBitmap != null) {
        val stateTint = when (visualState) {
            PieceVisualState.SELECTED_GREEN -> ColorFilter.tint(Color(0x302ECC71), BlendMode.SrcAtop)
            PieceVisualState.THREATENED_RED -> ColorFilter.tint(Color(0x42FF3B3B), BlendMode.SrcAtop)
            PieceVisualState.NORMAL -> null
        }
        val stateScale = if (visualState == PieceVisualState.SELECTED_GREEN) 1.07f else 1f
        Box(
            modifier = sizedModifier
                .semantics { contentDescription = pieceLabel }
        ) {
            Image(
                bitmap = spriteBitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                colorFilter = stateTint,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(stateScale)
            )
        }
    } else {
        Canvas(
            modifier = sizedModifier
                .semantics { contentDescription = pieceLabel }
        ) {
            drawChessPiece(piece, visualState, customColor)
        }
    }
}

fun pieceTypeFa(type: PieceType): String = when (type) {
    PieceType.KING -> "شاه"
    PieceType.QUEEN -> "وزیر"
    PieceType.ROOK -> "رخ"
    PieceType.BISHOP -> "فیل"
    PieceType.KNIGHT -> "اسب"
    PieceType.PAWN -> "سرباز"
}

fun pieceColorFa(color: PieceColor): String = when (color) {
    PieceColor.WHITE -> "سفید"
    PieceColor.BLACK -> "سیاه"
}

fun DrawScope.drawChessPiece(
    piece: ChessPiece,
    visualState: PieceVisualState = PieceVisualState.NORMAL,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val isWhite = piece.color == PieceColor.WHITE

    val fillBrush = when (visualState) {
        PieceVisualState.SELECTED_GREEN -> if (isWhite) {
            Brush.linearGradient(
                colors = listOf(Color(0xFFE7FFF0), Color(0xFF9DF0BE), Color(0xFF39B972)),
                start = Offset(w * 0.2f, h * 0.1f),
                end = Offset(w * 0.85f, h * 0.92f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFF28734A), Color(0xFF15472C), Color(0xFF0A2416)),
                start = Offset(w * 0.2f, h * 0.1f),
                end = Offset(w * 0.85f, h * 0.92f)
            )
        }

        PieceVisualState.THREATENED_RED -> if (isWhite) {
            Brush.linearGradient(
                colors = listOf(Color(0xFFFFE5E5), Color(0xFFFF9B9B), Color(0xFFDC3F45)),
                start = Offset(w * 0.2f, h * 0.1f),
                end = Offset(w * 0.85f, h * 0.92f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFF8C252A), Color(0xFF521114), Color(0xFF290608)),
                start = Offset(w * 0.2f, h * 0.1f),
                end = Offset(w * 0.85f, h * 0.92f)
            )
        }

        PieceVisualState.NORMAL -> if (customColor != null) {
            Brush.linearGradient(
                colors = listOf(
                    lerp(customColor, Color.White, 0.42f),
                    customColor,
                    lerp(customColor, Color.Black, 0.44f)
                ),
                start = Offset(w * 0.2f, h * 0.1f),
                end = Offset(w * 0.85f, h * 0.92f)
            )
        } else if (isWhite) {
            Brush.linearGradient(
                colors = listOf(Color(0xFFFFFBF2), Color(0xFFF3E2C5), Color(0xFFD6B98C)),
                start = Offset(w * 0.2f, h * 0.1f),
                end = Offset(w * 0.85f, h * 0.92f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFF473E38), Color(0xFF231D19), Color(0xFF0E0B09)),
                start = Offset(w * 0.2f, h * 0.1f),
                end = Offset(w * 0.85f, h * 0.92f)
            )
        }
    }

    val customIsBright = customColor != null && customColor.luminance() > 0.36f
    val strokeColor = when (visualState) {
        PieceVisualState.SELECTED_GREEN -> if (isWhite) Color(0xFF0D5930) else Color(0xFF5BF29F)
        PieceVisualState.THREATENED_RED -> if (isWhite) Color(0xFF7D0E14) else Color(0xFFFF7A80)
        PieceVisualState.NORMAL -> when {
            customColor != null && customIsBright -> lerp(customColor, Color.Black, 0.72f)
            customColor != null -> lerp(customColor, Color.White, 0.68f)
            isWhite -> Color(0xFF3E2918)
            else -> Color(0xFFE0B870)
        }
    }

    val accentColor = when (visualState) {
        PieceVisualState.SELECTED_GREEN -> Color(0xFF2ECC71)
        PieceVisualState.THREATENED_RED -> Color(0xFFFF5252)
        PieceVisualState.NORMAL -> when {
            customColor != null && customIsBright -> lerp(customColor, Color.Black, 0.35f)
            customColor != null -> lerp(customColor, Color.White, 0.48f)
            isWhite -> Color(0xFF9C7244)
            else -> Color(0xFFE7C582)
        }
    }

    val strokeWidth = (w * 0.044f).coerceIn(1.3f, 3.4f)
    val strokeStyle = Stroke(
        width = strokeWidth,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )

    // Subtle ground contact shadow
    drawOval(
        color = Color(0x4A000000),
        topLeft = Offset(w * 0.18f, h * 0.84f),
        size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.11f)
    )

    when (piece.type) {
        PieceType.PAWN -> drawPawn(w, h, fillBrush, strokeColor, accentColor, strokeStyle)
        PieceType.ROOK -> drawRook(w, h, fillBrush, strokeColor, accentColor, strokeStyle)
        PieceType.KNIGHT -> drawKnight(w, h, fillBrush, strokeColor, accentColor, strokeStyle)
        PieceType.BISHOP -> drawBishop(w, h, fillBrush, strokeColor, accentColor, strokeStyle)
        PieceType.QUEEN -> drawQueen(w, h, fillBrush, strokeColor, accentColor, strokeStyle)
        PieceType.KING -> drawKing(w, h, fillBrush, strokeColor, accentColor, strokeStyle)
    }
}

private fun DrawScope.drawPawn(
    w: Float,
    h: Float,
    fill: Brush,
    stroke: Color,
    accent: Color,
    strokeStyle: Stroke
) {
    val body = Path().apply {
        moveTo(w * 0.25f, h * 0.86f)
        lineTo(w * 0.75f, h * 0.86f)
        cubicTo(w * 0.74f, h * 0.76f, w * 0.64f, h * 0.70f, w * 0.59f, h * 0.58f)
        lineTo(w * 0.57f, h * 0.45f)
        lineTo(w * 0.43f, h * 0.45f)
        lineTo(w * 0.41f, h * 0.58f)
        cubicTo(w * 0.36f, h * 0.70f, w * 0.26f, h * 0.76f, w * 0.25f, h * 0.86f)
        close()
    }
    drawPath(body, brush = fill, style = Fill)
    drawPath(body, color = stroke, style = strokeStyle)

    // Collar ring
    val collar = Path().apply {
        moveTo(w * 0.36f, h * 0.45f)
        lineTo(w * 0.64f, h * 0.45f)
        lineTo(w * 0.61f, h * 0.50f)
        lineTo(w * 0.39f, h * 0.50f)
        close()
    }
    drawPath(collar, brush = fill, style = Fill)
    drawPath(collar, color = stroke, style = strokeStyle)

    // Head sphere
    drawCircle(
        brush = fill,
        radius = w * 0.145f,
        center = Offset(w * 0.5f, h * 0.31f)
    )
    drawCircle(
        color = stroke,
        radius = w * 0.145f,
        center = Offset(w * 0.5f, h * 0.31f),
        style = strokeStyle
    )

    // Base highlight line
    drawLine(
        color = accent,
        start = Offset(w * 0.31f, h * 0.80f),
        end = Offset(w * 0.69f, h * 0.80f),
        strokeWidth = strokeStyle.width * 0.7f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRook(
    w: Float,
    h: Float,
    fill: Brush,
    stroke: Color,
    accent: Color,
    strokeStyle: Stroke
) {
    val path = Path().apply {
        moveTo(w * 0.22f, h * 0.86f)
        lineTo(w * 0.78f, h * 0.86f)
        lineTo(w * 0.74f, h * 0.75f)
        lineTo(w * 0.66f, h * 0.70f)
        lineTo(w * 0.64f, h * 0.38f)
        lineTo(w * 0.72f, h * 0.31f)
        lineTo(w * 0.72f, h * 0.17f)
        lineTo(w * 0.61f, h * 0.17f)
        lineTo(w * 0.61f, h * 0.24f)
        lineTo(w * 0.55f, h * 0.24f)
        lineTo(w * 0.55f, h * 0.17f)
        lineTo(w * 0.45f, h * 0.17f)
        lineTo(w * 0.45f, h * 0.24f)
        lineTo(w * 0.39f, h * 0.24f)
        lineTo(w * 0.39f, h * 0.17f)
        lineTo(w * 0.28f, h * 0.17f)
        lineTo(w * 0.28f, h * 0.31f)
        lineTo(w * 0.36f, h * 0.38f)
        lineTo(w * 0.34f, h * 0.70f)
        lineTo(w * 0.26f, h * 0.75f)
        close()
    }
    drawPath(path, brush = fill, style = Fill)
    drawPath(path, color = stroke, style = strokeStyle)

    drawLine(
        color = accent,
        start = Offset(w * 0.36f, h * 0.38f),
        end = Offset(w * 0.64f, h * 0.38f),
        strokeWidth = strokeStyle.width * 0.8f
    )
    drawLine(
        color = accent,
        start = Offset(w * 0.30f, h * 0.76f),
        end = Offset(w * 0.70f, h * 0.76f),
        strokeWidth = strokeStyle.width * 0.8f
    )
}

private fun DrawScope.drawKnight(
    w: Float,
    h: Float,
    fill: Brush,
    stroke: Color,
    accent: Color,
    strokeStyle: Stroke
) {
    val path = Path().apply {
        moveTo(w * 0.23f, h * 0.86f)
        lineTo(w * 0.78f, h * 0.86f)
        lineTo(w * 0.75f, h * 0.75f)
        // Back mane curve
        cubicTo(w * 0.78f, h * 0.54f, w * 0.74f, h * 0.26f, w * 0.54f, h * 0.18f)
        // Ear tip
        lineTo(w * 0.48f, h * 0.11f)
        lineTo(w * 0.43f, h * 0.19f)
        // Forehead to muzzle
        cubicTo(w * 0.33f, h * 0.25f, w * 0.23f, h * 0.38f, w * 0.21f, h * 0.47f)
        cubicTo(w * 0.20f, h * 0.53f, w * 0.27f, h * 0.56f, w * 0.33f, h * 0.53f)
        lineTo(w * 0.44f, h * 0.46f)
        // Throat & chest
        cubicTo(w * 0.43f, h * 0.58f, w * 0.33f, h * 0.66f, w * 0.26f, h * 0.75f)
        close()
    }
    drawPath(path, brush = fill, style = Fill)
    drawPath(path, color = stroke, style = strokeStyle)

    // Eye
    drawCircle(
        color = stroke,
        radius = w * 0.032f,
        center = Offset(w * 0.41f, h * 0.31f)
    )
    // Mane detail arc
    val mane = Path().apply {
        moveTo(w * 0.57f, h * 0.28f)
        cubicTo(w * 0.66f, h * 0.39f, w * 0.66f, h * 0.56f, w * 0.59f, h * 0.70f)
    }
    drawPath(
        mane,
        color = accent,
        style = Stroke(width = strokeStyle.width * 0.75f, cap = StrokeCap.Round)
    )
    // Base band
    drawLine(
        color = accent,
        start = Offset(w * 0.29f, h * 0.79f),
        end = Offset(w * 0.72f, h * 0.79f),
        strokeWidth = strokeStyle.width * 0.75f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawBishop(
    w: Float,
    h: Float,
    fill: Brush,
    stroke: Color,
    accent: Color,
    strokeStyle: Stroke
) {
    val path = Path().apply {
        moveTo(w * 0.22f, h * 0.86f)
        lineTo(w * 0.78f, h * 0.86f)
        cubicTo(w * 0.74f, h * 0.76f, w * 0.65f, h * 0.72f, w * 0.60f, h * 0.62f)
        cubicTo(w * 0.68f, h * 0.49f, w * 0.67f, h * 0.32f, w * 0.50f, h * 0.20f)
        cubicTo(w * 0.33f, h * 0.32f, w * 0.32f, h * 0.49f, w * 0.40f, h * 0.62f)
        cubicTo(w * 0.35f, h * 0.72f, w * 0.26f, h * 0.76f, w * 0.22f, h * 0.86f)
        close()
    }
    drawPath(path, brush = fill, style = Fill)
    drawPath(path, color = stroke, style = strokeStyle)

    // Top finial orb
    drawCircle(brush = fill, radius = w * 0.055f, center = Offset(w * 0.5f, h * 0.145f))
    drawCircle(color = stroke, radius = w * 0.055f, center = Offset(w * 0.5f, h * 0.145f), style = strokeStyle)

    // Miter diagonal slit
    drawLine(
        color = accent,
        start = Offset(w * 0.44f, h * 0.36f),
        end = Offset(w * 0.57f, h * 0.47f),
        strokeWidth = strokeStyle.width * 0.9f,
        cap = StrokeCap.Round
    )
    // Collar & base lines
    drawLine(
        color = accent,
        start = Offset(w * 0.38f, h * 0.63f),
        end = Offset(w * 0.62f, h * 0.63f),
        strokeWidth = strokeStyle.width * 0.8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = accent,
        start = Offset(w * 0.29f, h * 0.80f),
        end = Offset(w * 0.71f, h * 0.80f),
        strokeWidth = strokeStyle.width * 0.75f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawQueen(
    w: Float,
    h: Float,
    fill: Brush,
    stroke: Color,
    accent: Color,
    strokeStyle: Stroke
) {
    val path = Path().apply {
        moveTo(w * 0.21f, h * 0.86f)
        lineTo(w * 0.79f, h * 0.86f)
        lineTo(w * 0.75f, h * 0.74f)
        lineTo(w * 0.84f, h * 0.29f)
        lineTo(w * 0.66f, h * 0.50f)
        lineTo(w * 0.63f, h * 0.22f)
        lineTo(w * 0.50f, h * 0.46f)
        lineTo(w * 0.37f, h * 0.22f)
        lineTo(w * 0.34f, h * 0.50f)
        lineTo(w * 0.16f, h * 0.29f)
        lineTo(w * 0.25f, h * 0.74f)
        close()
    }
    drawPath(path, brush = fill, style = Fill)
    drawPath(path, color = stroke, style = strokeStyle)

    // Crown jewels
    val pearls = listOf(
        Offset(w * 0.16f, h * 0.25f),
        Offset(w * 0.37f, h * 0.18f),
        Offset(w * 0.50f, h * 0.15f),
        Offset(w * 0.63f, h * 0.18f),
        Offset(w * 0.84f, h * 0.25f)
    )
    // Center crown spire
    val centerTip = Path().apply {
        moveTo(w * 0.45f, h * 0.42f)
        lineTo(w * 0.50f, h * 0.19f)
        lineTo(w * 0.55f, h * 0.42f)
        close()
    }
    drawPath(centerTip, brush = fill, style = Fill)
    drawPath(centerTip, color = stroke, style = strokeStyle)

    for (p in pearls) {
        drawCircle(brush = fill, radius = w * 0.044f, center = p)
        drawCircle(color = stroke, radius = w * 0.044f, center = p, style = strokeStyle)
    }

    drawLine(
        color = accent,
        start = Offset(w * 0.26f, h * 0.74f),
        end = Offset(w * 0.74f, h * 0.74f),
        strokeWidth = strokeStyle.width * 0.85f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawKing(
    w: Float,
    h: Float,
    fill: Brush,
    stroke: Color,
    accent: Color,
    strokeStyle: Stroke
) {
    // Royal Cross on top
    drawLine(
        color = stroke,
        start = Offset(w * 0.50f, h * 0.09f),
        end = Offset(w * 0.50f, h * 0.26f),
        strokeWidth = strokeStyle.width * 1.45f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = stroke,
        start = Offset(w * 0.41f, h * 0.155f),
        end = Offset(w * 0.59f, h * 0.155f),
        strokeWidth = strokeStyle.width * 1.45f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = accent,
        start = Offset(w * 0.50f, h * 0.105f),
        end = Offset(w * 0.50f, h * 0.24f),
        strokeWidth = strokeStyle.width * 0.55f,
        cap = StrokeCap.Round
    )

    val path = Path().apply {
        moveTo(w * 0.22f, h * 0.86f)
        lineTo(w * 0.78f, h * 0.86f)
        lineTo(w * 0.74f, h * 0.73f)
        cubicTo(w * 0.86f, h * 0.53f, w * 0.83f, h * 0.30f, w * 0.65f, h * 0.30f)
        cubicTo(w * 0.57f, h * 0.30f, w * 0.53f, h * 0.35f, w * 0.50f, h * 0.38f)
        cubicTo(w * 0.47f, h * 0.35f, w * 0.43f, h * 0.30f, w * 0.35f, h * 0.30f)
        cubicTo(w * 0.17f, h * 0.30f, w * 0.14f, h * 0.53f, w * 0.26f, h * 0.73f)
        close()
    }
    drawPath(path, brush = fill, style = Fill)
    drawPath(path, color = stroke, style = strokeStyle)

    // Center dome ridge
    val centerCrown = Path().apply {
        moveTo(w * 0.50f, h * 0.25f)
        cubicTo(w * 0.40f, h * 0.36f, w * 0.41f, h * 0.58f, w * 0.44f, h * 0.73f)
        lineTo(w * 0.56f, h * 0.73f)
        cubicTo(w * 0.59f, h * 0.58f, w * 0.60f, h * 0.36f, w * 0.50f, h * 0.25f)
        close()
    }
    drawPath(centerCrown, brush = fill, style = Fill)
    drawPath(centerCrown, color = stroke, style = Stroke(width = strokeStyle.width * 0.8f))

    drawLine(
        color = accent,
        start = Offset(w * 0.27f, h * 0.75f),
        end = Offset(w * 0.73f, h * 0.75f),
        strokeWidth = strokeStyle.width * 0.9f,
        cap = StrokeCap.Round
    )
}
