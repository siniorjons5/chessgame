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
    // Up to 120 decoded/tinted 192x288 sprites for smooth Settings browsing and gameplay
    private val cache = LruCache<String, ImageBitmap>(120)

    private fun cacheKey(setId: String, type: PieceType, colorCol: Int, customArgb: Long): String {
        return if (customArgb != 0L) {
            "$setId/${type.name.lowercase()}_argb_$customArgb"
        } else {
            "$setId/${type.name.lowercase()}_col_$colorCol"
        }
    }

    fun getCached(
        setId: String,
        type: PieceType,
        colorCol: Int,
        customArgb: Long = 0L
    ): ImageBitmap? {
        if (setId == ChessPieceSets.CLASSIC_ID) return null
        val key = cacheKey(setId, type, colorCol, customArgb)
        return synchronized(cache) { cache.get(key) }
    }

    fun loadSync(
        context: Context,
        setId: String,
        type: PieceType,
        colorCol: Int,
        customArgb: Long = 0L
    ): ImageBitmap? {
        if (setId == ChessPieceSets.CLASSIC_ID) return null
        val key = cacheKey(setId, type, colorCol, customArgb)
        synchronized(cache) {
            cache.get(key)?.let { return it }
        }
        val assetPath = ChessPieceSets.spriteAssetPath(setId, type)
        val decoded = runCatching {
            context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull() ?: return null

        val finalBitmap = when {
            customArgb != 0L -> {
                recolorBitmap(decoded, customArgb.toInt()).asImageBitmap()
            }
            colorCol == ChessPieceSets.DEFAULT_WHITE_COLOR_COL -> {
                // Preserve untouched artist-original carved stone/marble/turquoise texture
                decoded.asImageBitmap()
            }
            colorCol == ChessPieceSets.DEFAULT_BLACK_COLOR_COL -> {
                // Museum-contrast dark stone tint tailored to each Persian set
                val darkTint = ChessPieceSets.findById(setId).defaultDarkTintArgb.toInt()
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

        val tr = ((targetArgb ushr 16) and 0xFF) / 255f
        val tg = ((targetArgb ushr 8) and 0xFF) / 255f
        val tb = (targetArgb and 0xFF) / 255f
        val targetV = max(tr, max(tg, tb))
        val darkReliefBoost = if (targetV < 0.28f) (0.28f - targetV) * 0.45f else 0f
        val specCap = if (targetV < 0.30f) 0.56f else 1.0f

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a == 0) continue

            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f

            val outR: Float
            val outG: Float
            val outB: Float

            when {
                luma <= 0.18f -> {
                    val f = (luma / 0.18f) * 0.24f
                    outR = tr * f
                    outG = tg * f
                    outB = tb * f
                }

                luma <= 0.78f -> {
                    val t = (luma - 0.18f) / 0.60f
                    val f = 0.24f + t * 0.94f
                    val lift = darkReliefBoost * t * t
                    outR = tr * f + lift
                    outG = tg * f + lift
                    outB = tb * f + lift
                }

                else -> {
                    val spec = ((luma - 0.78f) / 0.22f).coerceIn(0f, 1f).pow(1.35f)
                    val baseR = (tr * 1.18f + darkReliefBoost).coerceAtMost(1f)
                    val baseG = (tg * 1.18f + darkReliefBoost).coerceAtMost(1f)
                    val baseB = (tb * 1.18f + darkReliefBoost).coerceAtMost(1f)
                    val highlightMix = spec * 0.62f * specCap
                    outR = baseR + (1f - baseR) * highlightMix
                    outG = baseG + (1f - baseG) * highlightMix
                    outB = baseB + (1f - baseB) * highlightMix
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
    customArgb: Long = 0L
): ImageBitmap? {
    if (setId == ChessPieceSets.CLASSIC_ID) return null
    val context = LocalContext.current
    val initial = PieceSpriteCache.getCached(setId, type, colorCol, customArgb)
    var lastValid by remember(setId, type) { mutableStateOf(initial) }
    val sprite by produceState(initialValue = initial ?: lastValid, setId, type, colorCol, customArgb) {
        val loaded = PieceSpriteCache.getCached(setId, type, colorCol, customArgb)
            ?: withContext(Dispatchers.IO) {
                PieceSpriteCache.loadSync(context, setId, type, colorCol, customArgb)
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
    setId: String,
    whiteColorCol: Int,
    blackColorCol: Int,
    whiteCustomArgb: Long = 0L,
    blackCustomArgb: Long = 0L
) {
    if (setId == ChessPieceSets.CLASSIC_ID) return
    val context = LocalContext.current
    LaunchedEffect(setId, whiteColorCol, blackColorCol, whiteCustomArgb, blackCustomArgb) {
        withContext(Dispatchers.IO) {
            PieceSpriteCache.preloadSet(
                context = context,
                setId = setId,
                whiteCol = whiteColorCol,
                blackCol = blackColorCol,
                whiteCustomArgb = whiteCustomArgb,
                blackCustomArgb = blackCustomArgb
            )
        }
    }
}
