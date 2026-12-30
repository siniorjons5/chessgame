package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutSurface
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryMuted
import java.util.Locale

object BoardZoomDefaults {
    const val MIN_ZOOM = 1.0f
    const val DEFAULT_ZOOM = 1.5f
    const val MAX_ZOOM = 2.5f
    const val ZOOM_STEP = 0.25f

    /**
     * Clamps a translation offset so the zoomed board never pulls away from viewport edges
     * into empty background space.
     */
    fun clampPanOffset(offset: Offset, zoomScale: Float, viewportSize: IntSize): Offset {
        val safeZoom = zoomScale.coerceIn(MIN_ZOOM, MAX_ZOOM)
        if (safeZoom <= MIN_ZOOM + 0.001f || viewportSize.width <= 0 || viewportSize.height <= 0) {
            return Offset.Zero
        }
        val maxX = (viewportSize.width * (safeZoom - 1f)) * 0.5f
        val maxY = (viewportSize.height * (safeZoom - 1f)) * 0.5f
        return Offset(
            x = offset.x.coerceIn(-maxX, maxX),
            y = offset.y.coerceIn(-maxY, maxY)
        )
    }
}

/**
 * Wraps the chess board inside a clipped viewport that supports smooth zooming (via slider
 * or pinch gesture) and clamped panning when zoomed in.
 *
 * Because `graphicsLayer` transforms both rendering and Compose pointer hit-testing uniformly,
 * both the 2.5D homography board and flat 2D boards maintain pixel-exact square selection at
 * every zoom level and pan offset.
 */
@Composable
fun ZoomableBoardViewport(
    zoomScale: Float,
    panOffset: Offset,
    onTransformChange: (newZoom: Float, newPan: Offset) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val clampedZoom = zoomScale.coerceIn(BoardZoomDefaults.MIN_ZOOM, BoardZoomDefaults.MAX_ZOOM)
    val clampedPan = BoardZoomDefaults.clampPanOffset(panOffset, clampedZoom, viewportSize)

    val latestZoom by rememberUpdatedState(clampedZoom)
    val latestPan by rememberUpdatedState(clampedPan)
    val latestViewportSize by rememberUpdatedState(viewportSize)
    val latestOnTransformChange by rememberUpdatedState(onTransformChange)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clipToBounds()
            .onSizeChanged { newSize ->
                viewportSize = newSize
                val adjusted = BoardZoomDefaults.clampPanOffset(latestPan, latestZoom, newSize)
                if (adjusted != latestPan) {
                    latestOnTransformChange(latestZoom, adjusted)
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val currentZoom = latestZoom
                    val currentPan = latestPan
                    val currentSize = latestViewportSize
                    if (zoom == 1f && currentZoom <= BoardZoomDefaults.MIN_ZOOM + 0.001f) {
                        return@detectTransformGestures
                    }
                    val nextZoom = (currentZoom * zoom).coerceIn(
                        BoardZoomDefaults.MIN_ZOOM,
                        BoardZoomDefaults.MAX_ZOOM
                    )
                    val rawPan = if (nextZoom <= BoardZoomDefaults.MIN_ZOOM + 0.001f) {
                        Offset.Zero
                    } else if (zoom != 1f && currentSize.width > 0 && currentSize.height > 0) {
                        val center = Offset(currentSize.width * 0.5f, currentSize.height * 0.5f)
                        val zoomRatio = nextZoom / currentZoom
                        (currentPan + (center - centroid)) * zoomRatio + (centroid - center) + pan
                    } else {
                        currentPan + pan
                    }
                    val nextPan = BoardZoomDefaults.clampPanOffset(rawPan, nextZoom, currentSize)
                    latestOnTransformChange(nextZoom, nextPan)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = clampedZoom
                    scaleY = clampedZoom
                    translationX = clampedPan.x
                    translationY = clampedPan.y
                },
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/**
 * Compact Royal Walnut & Antique Gold zoom slider bar allowing smooth 1.0x–2.5x zooming,
 * step buttons, and one-tap reset back to 1.0x.
 */
@Composable
fun BoardZoomControlBar(
    zoomScale: Float,
    onZoomChange: (Float) -> Unit,
    onResetZoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeZoom = zoomScale.coerceIn(BoardZoomDefaults.MIN_ZOOM, BoardZoomDefaults.MAX_ZOOM)
    val isZoomed = safeZoom > BoardZoomDefaults.MIN_ZOOM + 0.01f
    val formattedZoom = remember(safeZoom) {
        String.format(Locale.US, "%.1f×", safeZoom)
    }

    // Keep zoom slider oriented LTR (left = zoom out, right = zoom in) for intuitive control
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            color = WalnutSurface,
            shape = RoundedCornerShape(14.dp),
            modifier = modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = if (isZoomed) AntiqueGold.copy(alpha = 0.55f) else WalnutOutline.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = {
                        val next = (safeZoom - BoardZoomDefaults.ZOOM_STEP)
                            .coerceIn(BoardZoomDefaults.MIN_ZOOM, BoardZoomDefaults.MAX_ZOOM)
                        onZoomChange(next)
                    },
                    enabled = safeZoom > BoardZoomDefaults.MIN_ZOOM + 0.001f,
                    modifier = Modifier.testTag("board_zoom_out_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomOut,
                        contentDescription = "کوچک‌نمایی صفحه",
                        tint = if (safeZoom > BoardZoomDefaults.MIN_ZOOM + 0.001f) AntiqueGoldLight else WarmIvoryMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Slider(
                    value = safeZoom,
                    onValueChange = { onZoomChange(it.coerceIn(BoardZoomDefaults.MIN_ZOOM, BoardZoomDefaults.MAX_ZOOM)) },
                    valueRange = BoardZoomDefaults.MIN_ZOOM..BoardZoomDefaults.MAX_ZOOM,
                    colors = SliderDefaults.colors(
                        thumbColor = AntiqueGoldLight,
                        activeTrackColor = AntiqueGold,
                        inactiveTrackColor = WalnutContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = "اسلایدر بزرگ‌نمایی صفحه شطرنج" }
                        .testTag("board_zoom_slider")
                )

                IconButton(
                    onClick = {
                        val next = (safeZoom + BoardZoomDefaults.ZOOM_STEP)
                            .coerceIn(BoardZoomDefaults.MIN_ZOOM, BoardZoomDefaults.MAX_ZOOM)
                        onZoomChange(next)
                    },
                    enabled = safeZoom < BoardZoomDefaults.MAX_ZOOM - 0.001f,
                    modifier = Modifier.testTag("board_zoom_in_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "بزرگ‌نمایی صفحه",
                        tint = if (safeZoom < BoardZoomDefaults.MAX_ZOOM - 0.001f) AntiqueGoldLight else WarmIvoryMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isZoomed) WalnutContainer else WalnutSurface)
                        .border(
                            width = 1.dp,
                            color = if (isZoomed) AntiqueGold.copy(alpha = 0.65f) else WalnutOutline.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable(enabled = isZoomed, onClick = onResetZoom)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .semantics { contentDescription = "بازنشانی بزرگ‌نمایی صفحه" }
                        .testTag("board_zoom_reset_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formattedZoom,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (isZoomed) AntiqueGoldLight else WarmIvory
                    )
                }
            }
        }
    }
}
