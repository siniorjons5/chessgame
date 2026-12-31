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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.ChessPieceSets
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.PieceSet25DDefinition
import com.example.ui.theme.PieceSets25D
import com.example.ui.theme.PieceTeamEditTarget
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutSurface
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryMuted

/**
 * Shared 3-way target bar ("فقط سفید" / "فقط سیاه" / "هر دو") so users can customize
 * White and Black piece types independently or together without accidental cross-changes.
 */
@Composable
fun PieceTeamTargetSelector(
    editTarget: PieceTeamEditTarget,
    onSelectTarget: (PieceTeamEditTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val options = listOf(
                Triple(PieceTeamEditTarget.WHITE, "فقط سفید", Color(0xFFF3E2C5)),
                Triple(PieceTeamEditTarget.BLACK, "فقط سیاه", Color(0xFF1F1915)),
                Triple(PieceTeamEditTarget.BOTH, "هر دو", AntiqueGold)
            )
            options.forEach { (target, label, dotColor) ->
                val isSelected = editTarget == target
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) WalnutContainer else WalnutElevated)
                        .border(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) AntiqueGold else WalnutOutline.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectTarget(target) }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("piece_target_${target.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (target == PieceTeamEditTarget.BOTH) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFFF3E2C5), Color(0xFF231C18))
                                    )
                                )
                                .border(1.dp, AntiqueGold, CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(
                                    width = 1.2.dp,
                                    color = if (target == PieceTeamEditTarget.WHITE) AntiqueGold else WarmIvoryMuted,
                                    shape = CircleShape
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) AntiqueGoldLight else WarmIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Text(
            text = when (editTarget) {
                PieceTeamEditTarget.WHITE -> "با انتخاب هر طرح، فقط مهره‌های سفید تغییر می‌کنند"
                PieceTeamEditTarget.BLACK -> "با انتخاب هر طرح، فقط مهره‌های سیاه تغییر می‌کنند"
                PieceTeamEditTarget.BOTH -> "با انتخاب هر طرح، هر دو تیم سفید و سیاه تغییر می‌کنند"
            },
            style = MaterialTheme.typography.labelSmall,
            color = AntiqueGoldLight.copy(alpha = 0.9f)
        )
    }
}

/**
 * 2x2 selector card displaying all 4 uploaded 2.5D chess piece sets with live
 * White/Black previews (King, Queen/Knight, Pawn). Selecting any card applies
 * to White, Black, or Both depending on [editTarget].
 */
@Composable
fun PieceSets25DPickerCard(
    selectedWhite25DSetId: String,
    selectedBlack25DSetId: String,
    activeWhite2DSetId: String,
    activeBlack2DSetId: String,
    palette: BoardPalette,
    editTarget: PieceTeamEditTarget,
    onChangeEditTarget: (PieceTeamEditTarget) -> Unit,
    onSelect25DSet: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val normWhite25D = PieceSets25D.normalizeId(selectedWhite25DSetId)
    val normBlack25D = PieceSets25D.normalizeId(selectedBlack25DSetId)
    val whiteUses25D = activeWhite2DSetId == ChessPieceSets.CLASSIC_ID
    val blackUses25D = activeBlack2DSetId == ChessPieceSets.CLASSIC_ID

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
                        text = "۴ مجموعه کامل ۲.۵ بعدی با قابلیت انتخاب جداگانه برای سفید و سیاه",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmIvoryMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            PieceTeamTargetSelector(
                editTarget = editTarget,
                onSelectTarget = onChangeEditTarget
            )

            Spacer(modifier = Modifier.height(12.dp))

            val rows = remember { PieceSets25D.allSets.chunked(2) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { setDef ->
                            val isWhiteSelected = whiteUses25D && setDef.id == normWhite25D
                            val isBlackSelected = blackUses25D && setDef.id == normBlack25D
                            PieceSet25DCard(
                                setDef = setDef,
                                selectedForWhite = isWhiteSelected,
                                selectedForBlack = isBlackSelected,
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
    selectedForWhite: Boolean,
    selectedForBlack: Boolean,
    palette: BoardPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedAny = selectedForWhite || selectedForBlack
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
            .background(if (selectedAny) WalnutContainer else WalnutElevated)
            .border(
                width = if (selectedAny) 1.6.dp else 1.dp,
                color = if (selectedAny) AntiqueGold else WalnutOutline.copy(alpha = 0.55f),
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
            if (selectedForWhite && selectedForBlack) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "انتخاب شده برای هر دو",
                    tint = AntiqueGoldLight,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(16.dp)
                )
            } else if (selectedAny) {
                val badgeText = if (selectedForWhite) "سفید" else "سیاه"
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selectedForWhite) Color(0xFFF3E2C5) else Color(0xFF1A1512))
                        .border(1.dp, AntiqueGold, RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedForWhite) OnGoldDark else AntiqueGoldLight
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = setDef.titleFa,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selectedAny) AntiqueGoldLight else WarmIvory,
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
