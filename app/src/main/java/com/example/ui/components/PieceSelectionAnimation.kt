package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.chess.Square
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Immutable
data class SelectedPieceMotion(
    val rotationDeg: Float,
    val scaleX: Float,
    val scaleY: Float,
    val liftFraction: Float,
    val motionArcAlpha: Float,
    val shadowScale: Float
) {
    companion object {
        val Idle = SelectedPieceMotion(
            rotationDeg = 0f,
            scaleX = 1f,
            scaleY = 1f,
            liftFraction = 0f,
            motionArcAlpha = 0f,
            shadowScale = 1f
        )
    }
}

/**
 * Produces a lively 60fps pickup & wobble animation whenever a chess piece is selected:
 * - Immediate squash-and-stretch spring when tapped
 * - Smooth base-pivoted left/right tilt rocking (Frame 1→4 feel)
 * - Gentle hover bob synced with each tilt peak
 * - Zero animation overhead when no piece is selected
 */
@Composable
fun rememberSelectedPieceMotion(selectedSquare: Square?): SelectedPieceMotion {
    if (selectedSquare == null) {
        return SelectedPieceMotion.Idle
    }

    // One-shot springy pickup squash & stretch triggered on each newly selected square
    val pickup = remember(selectedSquare) { Animatable(0f) }
    LaunchedEffect(selectedSquare) {
        pickup.animateTo(
            targetValue = -0.14f,
            animationSpec = tween(durationMillis = 60, easing = LinearEasing)
        )
        pickup.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "selected_piece_wobble")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "selected_piece_phase"
    )

    val p = pickup.value
    val wave = sin(phase)
    val doubleBeat = abs(wave)

    val squashScaleX = if (p < 0f) {
        1f + (-p) * 0.65f // Quick widen on anticipation press
    } else {
        1.045f - (1f - p).coerceAtLeast(0f) * 0.08f
    }
    val squashScaleY = if (p < 0f) {
        1f + p * 0.75f // Quick compress down on anticipation press
    } else {
        1.075f + (p - 1f) * 0.09f + doubleBeat * 0.025f
    }

    val settleFactor = p.coerceIn(0f, 1.2f)
    val rotationDeg = wave * 9.5f * settleFactor
    val liftFraction = (0.045f + doubleBeat * 0.065f) * p.coerceAtLeast(0f)
    val motionArcAlpha = (0.32f + doubleBeat * 0.56f) * p.coerceIn(0f, 1f)
    val shadowScale = (1f + doubleBeat * 0.14f) * (1f + p.coerceAtLeast(0f) * 0.08f)

    return SelectedPieceMotion(
        rotationDeg = rotationDeg,
        scaleX = squashScaleX,
        scaleY = squashScaleY,
        liftFraction = liftFraction,
        motionArcAlpha = motionArcAlpha,
        shadowScale = shadowScale
    )
}

/**
 * Draws crisp illustrated curved wobble arcs on both sides of the selected piece,
 * matching the lively energy cues from the reference animation sheets.
 */
fun DrawScope.drawSelectionMotionArcs(
    center: Offset,
    pieceWidth: Float,
    pieceHeight: Float,
    rotationDeg: Float,
    alpha: Float,
    color: Color
) {
    if (alpha <= 0.05f || pieceWidth <= 1f || pieceHeight <= 1f) return
    val strokeW = (pieceWidth * 0.042f).coerceIn(1.6f, 4.2f)
    val arcW = pieceWidth * 0.34f
    val arcH = pieceHeight * 0.28f
    val sideOffset = pieceWidth * 0.48f
    val verticalShift = -pieceHeight * 0.08f

    withTransform({
        rotate(degrees = rotationDeg * 0.6f, pivot = Offset(center.x, center.y + pieceHeight * 0.35f))
    }) {
        // Left outer & inner curved motion lines
        drawArc(
            color = color.copy(alpha = alpha * 0.85f),
            startAngle = 148f,
            sweepAngle = 58f,
            useCenter = false,
            topLeft = Offset(center.x - sideOffset - arcW * 0.65f, center.y - arcH * 0.55f + verticalShift),
            size = Size(arcW, arcH),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        drawArc(
            color = color.copy(alpha = alpha * 0.5f),
            startAngle = 152f,
            sweepAngle = 48f,
            useCenter = false,
            topLeft = Offset(center.x - sideOffset - arcW * 0.96f, center.y - arcH * 0.46f + verticalShift),
            size = Size(arcW * 1.15f, arcH * 0.85f),
            style = Stroke(width = strokeW * 0.78f, cap = StrokeCap.Round)
        )

        // Right outer & inner curved motion lines
        drawArc(
            color = color.copy(alpha = alpha * 0.85f),
            startAngle = -26f,
            sweepAngle = 58f,
            useCenter = false,
            topLeft = Offset(center.x + sideOffset - arcW * 0.35f, center.y - arcH * 0.55f + verticalShift),
            size = Size(arcW, arcH),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        drawArc(
            color = color.copy(alpha = alpha * 0.5f),
            startAngle = -20f,
            sweepAngle = 48f,
            useCenter = false,
            topLeft = Offset(center.x + sideOffset - arcW * 0.19f, center.y - arcH * 0.46f + verticalShift),
            size = Size(arcW * 1.15f, arcH * 0.85f),
            style = Stroke(width = strokeW * 0.78f, cap = StrokeCap.Round)
        )
    }
}
