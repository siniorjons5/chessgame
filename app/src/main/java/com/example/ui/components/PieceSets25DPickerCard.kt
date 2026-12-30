package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.ChessPieceSets
import com.example.ui.theme.PieceSet25DDefinition
import com.example.ui.theme.PieceSets25D
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutSurface
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryMuted

/**
 * 2x2 selector card displaying all 4 uploaded 2.5D chess piece sets with live
 * White/Black previews (King, Queen/Knight, Pawn). Selecting any card activates
 * that 2.5D set on all 2.5D boards immediately.
 */
@Composable
fun PieceSets25DPickerCard(
    selected25DSetId: String,
    active2DSetId: String,
    palette: BoardPalette,
    onSelect25DSet: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val normalizedSelected = PieceSets25D.normalizeId(selected25DSetId)
    val isUsing25DSet = active2DSetId == ChessPieceSets.CLASSIC_ID

    Surface(
        color = WalnutSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, AntiqueGold.copy(alpha = 0.40f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Animation,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مهره‌های ۲.۵ بعدی و انیمیشن انتخاب",
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmIvory,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "۴ مجموعه کامل ۲.۵ بعدی با فریم‌های انیمیشن واقعی هنگام لمس مهره",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmIvoryMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val rows = remember { PieceSets25D.allSets.chunked(2) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { setDef ->
                            PieceSet25DCard(
                                setDef = setDef,
                                selected = isUsing25DSet && setDef.id == normalizedSelected,
                                palette = palette,
                                onClick = { onSelect25DSet(setDef.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PieceSet25DCard(
    setDef: PieceSet25DDefinition,
    selected: Boolean,
    palette: BoardPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPieces = remember {
        listOf(
            ChessPiece(PieceType.KING, PieceColor.WHITE),
            ChessPiece(PieceType.KNIGHT, PieceColor.WHITE),
            ChessPiece(PieceType.KING, PieceColor.BLACK),
            ChessPiece(PieceType.PAWN, PieceColor.BLACK)
        )
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) WalnutContainer else WalnutElevated)
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) AntiqueGold else WalnutOutline.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("piece_set_25d_${setDef.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.darkSquare.copy(alpha = 0.55f),
                            palette.lightSquare.copy(alpha = 0.35f)
                        )
                    )
                )
                .border(1.dp, WalnutOutline.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                previewPieces.forEach { piece ->
                    Piece25DPreviewGlyph(
                        setDef = setDef,
                        piece = piece,
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "انتخاب شده",
                    tint = AntiqueGoldLight,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = setDef.titleFa,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) AntiqueGoldLight else WarmIvory,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = setDef.subtitleFa,
            style = MaterialTheme.typography.bodySmall,
            color = WarmIvoryMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun Piece25DPreviewGlyph(
    setDef: PieceSet25DDefinition,
    piece: ChessPiece,
    modifier: Modifier = Modifier
) {
    if (setDef.usesBundledDrawables) {
        Image(
            painter = painterResource(id = stone25DDrawableFor(piece)),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        val bmp = rememberPiece25DStaticBitmap(setId = setDef.id, piece = piece)
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier
            )
        } else {
            Spacer(modifier = modifier)
        }
    }
}
