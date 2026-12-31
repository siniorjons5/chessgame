package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.theme.PieceSets25D
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Fast in-memory LRU cache for 2.5D piece sprites and 4-frame selection animation assets
 * stored under `assets/piece_sets_25d/`.
 */
object Piece25DSpriteCache {
    private const val MAX_CACHE_ENTRIES = 160
    private val cache = LruCache<String, ImageBitmap>(MAX_CACHE_ENTRIES)

    fun getCached(path: String): ImageBitmap? = synchronized(cache) { cache.get(path) }

    fun loadSync(context: Context, path: String): ImageBitmap? {
        getCached(path)?.let { return it }
        val bmp = runCatching {
            context.assets.open(path).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull() ?: return null
        synchronized(cache) { cache.put(path, bmp) }
        return bmp
    }

    suspend fun load(context: Context, path: String): ImageBitmap? {
        getCached(path)?.let { return it }
        return withContext(Dispatchers.IO) {
            loadSync(context.applicationContext, path)
        }
    }

    suspend fun preloadSet(context: Context, setId: String) {
        val def = PieceSets25D.findById(setId)
        if (def.usesBundledDrawables) return
        withContext(Dispatchers.IO) {
            for (color in PieceColor.entries) {
                for (type in PieceType.entries) {
                    loadSync(context.applicationContext, PieceSets25D.staticAssetPath(def.id, color, type))
                }
            }
        }
    }
}

@Composable
fun PreloadActive25DPieceSetEffect(
    whiteSetId: String,
    blackSetId: String = whiteSetId
) {
    val context = LocalContext.current
    LaunchedEffect(whiteSetId, blackSetId) {
        Piece25DSpriteCache.preloadSet(context, whiteSetId)
        if (blackSetId != whiteSetId) {
            Piece25DSpriteCache.preloadSet(context, blackSetId)
        }
    }
}

@Composable
fun rememberPiece25DStaticBitmap(setId: String, piece: ChessPiece): ImageBitmap? {
    val def = PieceSets25D.findById(setId)
    if (def.usesBundledDrawables) return null
    val context = LocalContext.current
    val path = remember(def.id, piece.color, piece.type) {
        PieceSets25D.staticAssetPath(def.id, piece.color, piece.type)
    }
    var bitmap by remember(path) { mutableStateOf(Piece25DSpriteCache.getCached(path)) }
    LaunchedEffect(path) {
        if (bitmap == null) {
            bitmap = Piece25DSpriteCache.load(context, path)
        }
    }
    return bitmap
}

/**
 * Loads the 4 uploaded animation frames for the currently selected 2.5D piece and
 * cycles smoothly back-and-forth (`0 -> 1 -> 2 -> 3 -> 2 -> 1 -> 0`) while selected.
 * Returns `null` when the set/color does not have uploaded sprite animation frames.
 */
@Composable
fun rememberSelected25DAnimFrame(
    setId: String,
    piece: ChessPiece,
    isSelected: Boolean
): ImageBitmap? {
    val def = PieceSets25D.findById(setId)
    if (!isSelected || !def.hasSpriteAnim(piece.color)) return null

    val context = LocalContext.current
    val paths = remember(def.id, piece.color, piece.type) {
        List(PieceSets25D.ANIM_FRAME_COUNT) { idx ->
            PieceSets25D.animFrameAssetPath(def.id, piece.color, piece.type, idx)
        }
    }

    var frames by remember(paths) {
        val cached = paths.map { Piece25DSpriteCache.getCached(it) }
        mutableStateOf(if (cached.all { it != null }) cached.filterNotNull() else emptyList())
    }

    LaunchedEffect(paths) {
        if (frames.size < PieceSets25D.ANIM_FRAME_COUNT) {
            val loaded = paths.mapNotNull { Piece25DSpriteCache.load(context, it) }
            if (loaded.size == PieceSets25D.ANIM_FRAME_COUNT) {
                frames = loaded
            }
        }
    }

    var stepIndex by remember(paths) { mutableIntStateOf(0) }
    val pingPongOrder = remember { intArrayOf(0, 1, 2, 3, 2, 1) }

    LaunchedEffect(paths, frames.size) {
        if (frames.size < PieceSets25D.ANIM_FRAME_COUNT) return@LaunchedEffect
        stepIndex = 0
        while (true) {
            delay(130L)
            stepIndex = (stepIndex + 1) % pingPongOrder.size
        }
    }

    return if (frames.size == PieceSets25D.ANIM_FRAME_COUNT) {
        frames[pingPongOrder[stepIndex]]
    } else {
        null
    }
}
