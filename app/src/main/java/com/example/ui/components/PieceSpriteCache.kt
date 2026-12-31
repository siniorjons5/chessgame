package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.example.chess.PieceType
import com.example.ui.theme.ChessPieceSets
import com.example.ui.theme.PieceTeamColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.pow

object PieceSpriteCache {
    // Up to 160 decoded/tinted 192x288 intact + broken sprites for smooth Settings browsing and gameplay
    private val cache = LruCache<String, ImageBitmap>(160)

    private fun cacheKey(
        setId: String,
        type: PieceType,
        colorCol: Int,
        customArgb: Long,
        broken: Boolean = false
    ): String {
        val stateSuffix = if (broken) "_broken" else ""
        return if (customArgb != 0L) {
            "$setId/${type.name.lowercase()}${stateSuffix}_argb_$customArgb"
        } else {
            "$setId/${type.name.lowercase()}${stateSuffix}_col_$colorCol"
        }
    }

    fun getCached(
        setId: String,
        type: PieceType,
        colorCol: Int,
        customArgb: Long = 0L,
        broken: Boolean = false
    ): ImageBitmap? {
        if (setId == ChessPieceSets.CLASSIC_ID) return null
        val key = cacheKey(setId, type, colorCol, customArgb, broken)
        return synchronized(cache) { cache.get(key) }
    }

    fun loadSync(
        context: Context,
        setId: String,
        type: PieceType,
        colorCol: Int,
        customArgb: Long = 0L,
        broken: Boolean = false
    ): ImageBitmap? {
        if (setId == ChessPieceSets.CLASSIC_ID) return null
        val key = cacheKey(setId, type, colorCol, customArgb, broken)
        synchronized(cache) {
            cache.get(key)?.let { return it }
        }
        val setDef = ChessPieceSets.findById(setId)
        val assetPath = if (broken) {
            ChessPieceSets.brokenSpriteAssetPath(setId, type)
        } else {
            ChessPieceSets.spriteAssetPath(setId, type)
        }
        val decodedRaw = runCatching {
            context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull() ?: return null
        val decoded = trimTransparentBounds(decodedRaw, paddingPx = 2)

        val finalBitmap = when {
            customArgb != 0L -> {
                recolorBitmap(decoded, customArgb.toInt()).asImageBitmap()
            }
            colorCol == ChessPieceSets.DEFAULT_WHITE_COLOR_COL -> {
                // If using shared broken base sprite for a recolored Persian stone (e.g. Turquoise),
                // tint the broken sculpture to match that set's natural light palette.
                if (broken && setDef.brokenSourceSetId != setDef.id) {
                    recolorBitmap(decoded, setDef.defaultLightSwatchArgb.toInt()).asImageBitmap()
                } else {
                    decoded.asImageBitmap()
                }
            }
            colorCol == ChessPieceSets.DEFAULT_BLACK_COLOR_COL -> {
                val darkTint = setDef.defaultDarkTintArgb.toInt()
                recolorBitmap(decoded, darkTint).asImageBitmap()
            }
            else -> {
                val swatchArgb = PieceTeamColor.fromColIndex(colorCol).swatchColor.toArgb()
                recolorBitmap(decoded, swatchArgb).asImageBitmap()
            }
        }

        synchronized(cache) {
            cache.put(key, finalBitmap)
        }
        return finalBitmap
    }

    /**
     * Crops empty transparent borders around a piece sprite while preserving a small margin
     * so slender tall figurines render boldly instead of shrinking inside wide empty canvases.
     */
    internal fun trimTransparentBounds(src: Bitmap, paddingPx: Int = 2): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return src
        val softSrc = if (src.config == Bitmap.Config.ARGB_8888) {
            src
        } else {
            src.copy(Bitmap.Config.ARGB_8888, false) ?: return src
        }
        val pixels = IntArray(w * h)
        softSrc.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
                if (alpha > 12) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < minX || maxY < minY) return src

        val left = (minX - paddingPx).coerceAtLeast(0)
        val top = (minY - paddingPx).coerceAtLeast(0)
        val right = (maxX + paddingPx + 1).coerceAtMost(w)
        val bottom = (maxY + paddingPx + 1).coerceAtMost(h)
        val cropW = right - left
        val cropH = bottom - top
        if (cropW >= w && cropH >= h) return src
        return Bitmap.createBitmap(softSrc, left, top, cropW, cropH)
    }

    fun preloadSet(
        context: Context,
        setId: String,
        whiteCol: Int,
        blackCol: Int,
        whiteCustomArgb: Long = 0L,
        blackCustomArgb: Long = 0L
    ) {
        if (setId == ChessPieceSets.CLASSIC_ID) return
        val targets = listOf(
            whiteCol.coerceIn(0, 5) to whiteCustomArgb,
            blackCol.coerceIn(0, 5) to blackCustomArgb
        ).distinct()
        for ((col, customArgb) in targets) {
            for (type in PieceType.entries) {
                loadSync(context, setId, type, col, customArgb)
            }
        }
    }

    /**
     * Recolors a 3D shaded piece sprite to any target ARGB color while preserving
     * transparency, dark outlines, sculpted midtone shading, and glossy specular highlights.
     */
    internal fun recolorBitmap(src: Bitmap, targetArgb: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return src

        val softSrc = if (src.config == Bitmap.Config.ARGB_8888) {
            src
        } else {
            src.copy(Bitmap.Config.ARGB_8888, false) ?: return src
        }

        val pixels = IntArray(w * h)
        softSrc.getPixels(pixels, 0, w, 0, 0, w, h)

        // Measure actual foreground luma range so darker source textures (turquoise/terracotta)
        // still retain full sculpted midtone separation and specular highlights when recolored.
        val hist = IntArray(256)
        var opaqueCount = 0
        for (px in pixels) {
            val a = (px ushr 24) and 0xFF
            if (a < 24) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val bin = ((0.299f * r + 0.587f * g + 0.114f * b).toInt()).coerceIn(0, 255)
            hist[bin]++
            opaqueCount++
        }

        var lowLuma = 0.04f
        var highLuma = 0.94f
        if (opaqueCount >= 64) {
            val lowTarget = (opaqueCount * 0.03f).toInt()
            val highTarget = (opaqueCount * 0.97f).toInt()
            var cum = 0
            var lowFound = false
            for (b in 0..255) {
                cum += hist[b]
                if (!lowFound && cum >= lowTarget) {
                    lowLuma = b / 255f
                    lowFound = true
                }
                if (cum >= highTarget) {
                    highLuma = b / 255f
                    break
                }
            }
        }
        val lumaSpan = (highLuma - lowLuma).coerceAtLeast(0.32f)

        val tr = ((targetArgb ushr 16) and 0xFF) / 255f
        val tg = ((targetArgb ushr 8) and 0xFF) / 255f
        val tb = (targetArgb and 0xFF) / 255f
        val targetV = max(tr, max(tg, tb))
        val darkReliefBoost = if (targetV < 0.48f) (0.48f - targetV) * 0.34f else 0f
        val specCap = if (targetV < 0.40f) 0.68f else 1.0f

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a == 0) continue

            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val rawLuma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            val luma = if (opaqueCount >= 64) {
                ((rawLuma - lowLuma) / lumaSpan).coerceIn(0f, 1f)
            } else {
                rawLuma
            }

            val outR: Float
            val outG: Float
            val outB: Float

            when {
                luma <= 0.16f -> {
                    val f = (luma / 0.16f) * 0.20f
                    outR = tr * f
                    outG = tg * f
                    outB = tb * f
                }

                luma <= 0.74f -> {
                    val t = (luma - 0.16f) / 0.58f
                    val f = 0.20f + t * 0.96f
                    val lift = darkReliefBoost * t.pow(1.2f)
                    outR = tr * f + lift
                    outG = tg * f + lift
                    outB = tb * f + lift
                }

                else -> {
                    val spec = ((luma - 0.74f) / 0.26f).coerceIn(0f, 1f).pow(1.25f)
                    val baseR = (tr * 1.16f + darkReliefBoost).coerceAtMost(1f)
                    val baseG = (tg * 1.16f + darkReliefBoost).coerceAtMost(1f)
                    val baseB = (tb * 1.16f + darkReliefBoost).coerceAtMost(1f)
                    val highlightMix = spec * 0.62f * specCap
                    outR = baseR + (0.98f - baseR) * highlightMix
                    outG = baseG + (0.96f - baseG) * highlightMix
                    outB = baseB + (0.90f - baseB) * highlightMix
                }
            }

            val ir = (outR * 255f + 0.5f).toInt().coerceIn(0, 255)
            val ig = (outG * 255f + 0.5f).toInt().coerceIn(0, 255)
            val ib = (outB * 255f + 0.5f).toInt().coerceIn(0, 255)
            pixels[i] = (a shl 24) or (ir shl 16) or (ig shl 8) or ib
        }

        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }
}

@Composable
fun rememberPieceSprite(
    setId: String,
    type: PieceType,
    colorCol: Int,
    customArgb: Long = 0L,
    broken: Boolean = false
): ImageBitmap? {
    if (setId == ChessPieceSets.CLASSIC_ID) return null
    val context = LocalContext.current
    val initial = PieceSpriteCache.getCached(setId, type, colorCol, customArgb, broken)
    var lastValid by remember(setId, type, broken) { mutableStateOf(initial) }
    val sprite by produceState(initialValue = initial ?: lastValid, setId, type, colorCol, customArgb, broken) {
        val loaded = PieceSpriteCache.getCached(setId, type, colorCol, customArgb, broken)
            ?: withContext(Dispatchers.IO) {
                PieceSpriteCache.loadSync(context, setId, type, colorCol, customArgb, broken)
            }
        if (loaded != null) {
            lastValid = loaded
            value = loaded
        }
    }
    return sprite
}

@Composable
fun PreloadActivePieceSetEffect(
    whiteSetId: String,
    blackSetId: String = whiteSetId,
    whiteColorCol: Int,
    blackColorCol: Int,
    whiteCustomArgb: Long = 0L,
    blackCustomArgb: Long = 0L
) {
    if (whiteSetId == ChessPieceSets.CLASSIC_ID && blackSetId == ChessPieceSets.CLASSIC_ID) return
    val context = LocalContext.current
    LaunchedEffect(whiteSetId, blackSetId, whiteColorCol, blackColorCol, whiteCustomArgb, blackCustomArgb) {
        withContext(Dispatchers.IO) {
            if (whiteSetId != ChessPieceSets.CLASSIC_ID) {
                for (type in PieceType.entries) {
                    PieceSpriteCache.loadSync(
                        context = context,
                        setId = whiteSetId,
                        type = type,
                        colorCol = whiteColorCol.coerceIn(0, 5),
                        customArgb = whiteCustomArgb
                    )
                }
            }
            if (blackSetId != ChessPieceSets.CLASSIC_ID) {
                for (type in PieceType.entries) {
                    PieceSpriteCache.loadSync(
                        context = context,
                        setId = blackSetId,
                        type = type,
                        colorCol = blackColorCol.coerceIn(0, 5),
                        customArgb = blackCustomArgb
                    )
                }
            }
        }
    }
}
