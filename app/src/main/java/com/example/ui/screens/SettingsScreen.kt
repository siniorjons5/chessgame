package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.PieceSets25DPickerCard
import com.example.ui.components.PieceTeamTargetSelector
import com.example.ui.components.board25DDrawableFor
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.BoardThemes
import com.example.ui.theme.ChessPieceSetDefinition
import com.example.ui.theme.ChessPieceSets
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.PieceAppearanceConfig
import com.example.ui.theme.PieceSets25D
import com.example.ui.theme.PieceTeamColor
import com.example.ui.theme.PieceTeamEditTarget
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutSurface
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryMuted
import com.example.viewmodel.ChessUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: ChessUiState,
    onUpdateName: (String) -> Unit,
    onSelectPieceSet: (String) -> Unit,
    onSelectWhitePieceSet: (String) -> Unit = onSelectPieceSet,
    onSelectBlackPieceSet: (String) -> Unit = onSelectPieceSet,
    onSelectPieceSet25D: (String) -> Unit = {},
    onSelectWhitePieceSet25D: (String) -> Unit = onSelectPieceSet25D,
    onSelectBlackPieceSet25D: (String) -> Unit = onSelectPieceSet25D,
    onUpdatePieceScale: (Float) -> Unit,
    onUpdateWhiteCustomColor: (Long) -> Unit,
    onUpdateBlackCustomColor: (Long) -> Unit,
    onSelectBoardTheme: (Int) -> Unit,
    onToggleSound: () -> Unit,
    onToggleThreatHighlights: () -> Unit,
    onToggleTransparentOccluding: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var showNameDialog by remember { mutableStateOf(false) }
    var pieceEditTarget by remember { mutableStateOf(PieceTeamEditTarget.WHITE) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = stringResource(R.string.back_action),
                            tint = WarmIvory
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = WarmIvory,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "سفارشی‌سازی کاراکتر، اندازه، رنگ دلخواه و طرح صفحه",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmIvoryMuted
                        )
                    }
                }

                // Live Preview Board Strip (reflects piece set, custom colors, size, and board theme)
                LivePieceSetPreviewCard(
                    palette = uiState.activeBoardPalette,
                    appearance = uiState.pieceAppearance
                )

                // Piece Size Slider & Presets
                PieceSizeSelectorCard(
                    pieceScaleFactor = uiState.pieceScaleFactor,
                    onUpdatePieceScale = onUpdatePieceScale
                )

                // 2.5D Piece Sets (4 complete uploaded packs with independent White/Black selection)
                PieceSets25DPickerCard(
                    selectedWhite25DSetId = uiState.whitePieceSet25DId,
                    selectedBlack25DSetId = uiState.blackPieceSet25DId,
                    activeWhite2DSetId = uiState.whitePieceSetId,
                    activeBlack2DSetId = uiState.blackPieceSetId,
                    palette = uiState.activeBoardPalette,
                    editTarget = pieceEditTarget,
                    onChangeEditTarget = { pieceEditTarget = it },
                    onSelect25DSet = { setId ->
                        when (pieceEditTarget) {
                            PieceTeamEditTarget.WHITE -> onSelectWhitePieceSet25D(setId)
                            PieceTeamEditTarget.BLACK -> onSelectBlackPieceSet25D(setId)
                            PieceTeamEditTarget.BOTH -> onSelectPieceSet25D(setId)
                        }
                    }
                )

                // Full Custom HSV Color Picker + 10 Ancient Character Sets (independent per side)
                ChessPieceCharacterPickerSection(
                    selectedWhiteSetId = uiState.whitePieceSetId,
                    selectedBlackSetId = uiState.blackPieceSetId,
                    whiteColorCol = uiState.whitePieceColorCol,
                    blackColorCol = uiState.blackPieceColorCol,
                    whiteCustomArgb = uiState.whitePieceCustomArgb,
                    blackCustomArgb = uiState.blackPieceCustomArgb,
                    palette = uiState.activeBoardPalette,
                    editTarget = pieceEditTarget,
                    onChangeEditTarget = { pieceEditTarget = it },
                    onSelectPieceSet = { setId ->
                        when (pieceEditTarget) {
                            PieceTeamEditTarget.WHITE -> onSelectWhitePieceSet(setId)
                            PieceTeamEditTarget.BLACK -> onSelectBlackPieceSet(setId)
                            PieceTeamEditTarget.BOTH -> onSelectPieceSet(setId)
                        }
                    },
                    onUpdateWhiteCustomColor = onUpdateWhiteCustomColor,
                    onUpdateBlackCustomColor = onUpdateBlackCustomColor
                )

                // Board Theme Selector
                BoardThemeSelectorCard(
                    selectedIndex = uiState.boardThemeIndex,
                    onSelectTheme = onSelectBoardTheme
                )

                // General Gameplay & Profile Settings
                Surface(
                    color = WalnutSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "تنظیمات عمومی",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory,
                            fontWeight = FontWeight.Bold
                        )

                        // Player Name Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WalnutElevated)
                                .border(1.dp, WalnutOutline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .clickable { showNameDialog = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("settings_edit_name_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.your_name),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = WarmIvoryMuted
                                    )
                                    Text(
                                        text = uiState.playerName.ifBlank { stringResource(R.string.default_player_name) },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = WarmIvory,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                text = "ویرایش",
                                style = MaterialTheme.typography.labelMedium,
                                color = AntiqueGoldLight
                            )
                        }

                        // Sound Switch
                        SettingsToggleRow(
                            icon = if (uiState.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            title = "صدای حرکات و ضربه‌ها",
                            subtitle = "پخش افکت صوتی هنگام جابه‌جایی مهره و کیش",
                            checked = uiState.soundEnabled,
                            iconTint = if (uiState.soundEnabled) AntiqueGold else WarmIvoryMuted,
                            testTag = "settings_sound_switch",
                            onToggle = onToggleSound
                        )

                        // Threat Highlight Switch
                        SettingsToggleRow(
                            icon = Icons.Default.GppGood,
                            title = "هشدار مهره‌های در خطر",
                            subtitle = "نمایش کادر قرمز روی مهره‌های تحت تهدید حریف",
                            checked = uiState.showThreatHighlights,
                            iconTint = if (uiState.showThreatHighlights) JadeEmerald else WarmIvoryMuted,
                            testTag = "settings_threat_switch",
                            onToggle = onToggleThreatHighlights
                        )

                        // Occlusion Transparency Switch
                        SettingsToggleRow(
                            icon = Icons.Default.Visibility,
                            title = "شفاف‌سازی مهره جلویی",
                            subtitle = "وقتی مهره‌ای جلوی مهره دیگر است، شفاف‌تر می‌شود تا مهره پشتی دیده شود",
                            checked = uiState.transparentOccludingPieces,
                            iconTint = if (uiState.transparentOccludingPieces) AntiqueGoldLight else WarmIvoryMuted,
                            testTag = "settings_occlusion_alpha_switch",
                            onToggle = onToggleTransparentOccluding
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showNameDialog) {
        var draftName by remember(uiState.playerName) { mutableStateOf(uiState.playerName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = WalnutElevated,
            title = { Text(stringResource(R.string.your_name), color = WarmIvory) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it.take(20) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.default_player_name)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = WalnutOutline,
                        focusedTextColor = WarmIvory,
                        unfocusedTextColor = WarmIvory
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_player_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateName(draftName.trim().ifBlank { "بازیکن" })
                        showNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                    modifier = Modifier.testTag("settings_save_name_button")
                ) {
                    Text("ذخیره", color = OnGoldDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("انصراف", color = WarmIvoryMuted)
                }
            }
        )
    }
}

@Composable
fun LivePieceSetPreviewCard(
    palette: BoardPalette,
    appearance: PieceAppearanceConfig
) {
    val activeSetTitle = remember(
        appearance.whiteSetId,
        appearance.blackSetId,
        appearance.whitePieceSet25DId,
        appearance.blackPieceSet25DId
    ) {
        fun labelFor(setId: String, set25DId: String): String {
            return if (setId == ChessPieceSets.CLASSIC_ID) {
                "۲.۵ بعدی (${PieceSets25D.findById(set25DId).titleFa})"
            } else {
                ChessPieceSets.findById(setId).titleFa
            }
        }
        val whiteLabel = labelFor(appearance.whiteSetId, appearance.whitePieceSet25DId)
        val blackLabel = labelFor(appearance.blackSetId, appearance.blackPieceSet25DId)
        if (whiteLabel == blackLabel) {
            "پیش‌نمایش زنده: $whiteLabel"
        } else {
            "سفید: $whiteLabel · سیاه: $blackLabel"
        }
    }
    val blackRow = listOf(PieceType.KING, PieceType.QUEEN, PieceType.BISHOP, PieceType.KNIGHT)
    val whiteRow = listOf(PieceType.ROOK, PieceType.QUEEN, PieceType.KING, PieceType.PAWN)
    val previewPieceSize = (48f * appearance.pieceScaleFactor
        .coerceIn(ChessPieceSets.MIN_PIECE_SCALE, ChessPieceSets.MAX_PIECE_SCALE)).dp

    Surface(
        color = WalnutSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AntiqueGold.copy(alpha = 0.42f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Style,
                        contentDescription = null,
                        tint = AntiqueGoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = activeSetTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = WarmIvory,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${(appearance.pieceScaleFactor * 100f).roundToInt()}٪ · ${palette.titleFa}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AntiqueGoldLight
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.frameOuter)
                        .border(1.dp, palette.frameInner, RoundedCornerShape(14.dp))
                        .padding(5.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().height(58.dp)) {
                        blackRow.forEachIndexed { col, type ->
                            val isLight = col % 2 == 0
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(if (isLight) palette.lightSquare else palette.darkSquare),
                                contentAlignment = Alignment.Center
                            ) {
                                ChessPieceIcon(
                                    piece = ChessPiece(type, PieceColor.BLACK),
                                    size = previewPieceSize,
                                    appearanceOverride = appearance
                                )
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth().height(58.dp)) {
                        whiteRow.forEachIndexed { col, type ->
                            val isLight = (1 + col) % 2 == 0
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(if (isLight) palette.lightSquare else palette.darkSquare),
                                contentAlignment = Alignment.Center
                            ) {
                                ChessPieceIcon(
                                    piece = ChessPiece(type, PieceColor.WHITE),
                                    size = previewPieceSize,
                                    appearanceOverride = appearance
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PieceSizeSelectorCard(
    pieceScaleFactor: Float,
    onUpdatePieceScale: (Float) -> Unit
) {
    val clamped = pieceScaleFactor.coerceIn(ChessPieceSets.MIN_PIECE_SCALE, ChessPieceSets.MAX_PIECE_SCALE)
    val percent = (clamped * 100f).roundToInt()

    Surface(
        color = WalnutSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FormatSize,
                        contentDescription = null,
                        tint = AntiqueGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.piece_size_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.piece_size_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmIvoryMuted
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(AntiqueGold.copy(alpha = 0.16f))
                        .border(1.dp, AntiqueGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "$percent%",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = AntiqueGoldLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("piece_size_percent_label")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Slider(
                    value = clamped,
                    onValueChange = onUpdatePieceScale,
                    valueRange = ChessPieceSets.MIN_PIECE_SCALE..ChessPieceSets.MAX_PIECE_SCALE,
                    colors = SliderDefaults.colors(
                        thumbColor = AntiqueGoldLight,
                        activeTrackColor = AntiqueGold,
                        inactiveTrackColor = WalnutContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("piece_size_slider")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    "کوچک" to 0.78f,
                    "استاندارد" to 1.00f,
                    "بزرگ" to 1.30f
                )
                presets.forEach { (label, value) ->
                    val isNear = kotlin.math.abs(clamped - value) < 0.03f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isNear) WalnutContainer else WalnutElevated)
                            .border(
                                width = if (isNear) 1.5.dp else 1.dp,
                                color = if (isNear) AntiqueGold else WalnutOutline.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onUpdatePieceScale(value) }
                            .padding(vertical = 8.dp)
                            .testTag("piece_size_preset_${(value * 100).roundToInt()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isNear) AntiqueGoldLight else WarmIvoryMuted,
                            fontWeight = if (isNear) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChessPieceCharacterPickerSection(
    selectedWhiteSetId: String,
    selectedBlackSetId: String,
    whiteColorCol: Int,
    blackColorCol: Int,
    whiteCustomArgb: Long,
    blackCustomArgb: Long,
    palette: BoardPalette,
    editTarget: PieceTeamEditTarget,
    onChangeEditTarget: (PieceTeamEditTarget) -> Unit,
    onSelectPieceSet: (String) -> Unit,
    onUpdateWhiteCustomColor: (Long) -> Unit,
    onUpdateBlackCustomColor: (Long) -> Unit
) {
    val activeTeamForSwatch = when (editTarget) {
        PieceTeamEditTarget.BLACK -> selectedBlackSetId
        PieceTeamEditTarget.WHITE, PieceTeamEditTarget.BOTH -> selectedWhiteSetId
    }

    Surface(
        color = WalnutSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.piece_character_title),
                style = MaterialTheme.typography.titleMedium,
                color = WarmIvory,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.piece_character_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = WarmIvoryMuted
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Full Free-Spectrum HSV Color Picker for White and Black Pieces
            TeamCustomColorPickerPanel(
                selectedSetId = activeTeamForSwatch,
                editTarget = editTarget,
                onChangeEditTarget = onChangeEditTarget,
                whiteColorCol = whiteColorCol,
                blackColorCol = blackColorCol,
                whiteCustomArgb = whiteCustomArgb,
                blackCustomArgb = blackCustomArgb,
                onUpdateWhiteCustomColor = onUpdateWhiteCustomColor,
                onUpdateBlackCustomColor = onUpdateBlackCustomColor
            )

            Spacer(modifier = Modifier.height(14.dp))

            PieceTeamTargetSelector(
                editTarget = editTarget,
                onSelectTarget = onChangeEditTarget
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2-column grid of the 10 Ancient sets
            val rows = remember { ChessPieceSets.allSets.chunked(2) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { setDef ->
                            PieceSetGridCard(
                                setDef = setDef,
                                selectedForWhite = setDef.id == selectedWhiteSetId,
                                selectedForBlack = setDef.id == selectedBlackSetId,
                                whiteColorCol = whiteColorCol,
                                blackColorCol = blackColorCol,
                                whiteCustomArgb = whiteCustomArgb,
                                blackCustomArgb = blackCustomArgb,
                                palette = palette,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectPieceSet(setDef.id) }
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
private fun TeamCustomColorPickerPanel(
    selectedSetId: String,
    editTarget: PieceTeamEditTarget,
    onChangeEditTarget: (PieceTeamEditTarget) -> Unit,
    whiteColorCol: Int,
    blackColorCol: Int,
    whiteCustomArgb: Long,
    blackCustomArgb: Long,
    onUpdateWhiteCustomColor: (Long) -> Unit,
    onUpdateBlackCustomColor: (Long) -> Unit
) {
    var editingTeam by remember { mutableStateOf(PieceColor.WHITE) }

    LaunchedEffect(editTarget) {
        when (editTarget) {
            PieceTeamEditTarget.WHITE -> editingTeam = PieceColor.WHITE
            PieceTeamEditTarget.BLACK -> editingTeam = PieceColor.BLACK
            PieceTeamEditTarget.BOTH -> Unit
        }
    }

    val defaultSwatchForTeam: (PieceColor) -> Color = { team ->
        if (selectedSetId == ChessPieceSets.CLASSIC_ID) {
            if (team == PieceColor.WHITE) Color(0xFFF3E2C5) else Color(0xFF3A312B)
        } else {
            val setDef = ChessPieceSets.findById(selectedSetId)
            val col = if (team == PieceColor.WHITE) whiteColorCol else blackColorCol
            when {
                team == PieceColor.WHITE && col == ChessPieceSets.DEFAULT_WHITE_COLOR_COL -> {
                    Color(setDef.defaultLightSwatchArgb.toInt())
                }
                team == PieceColor.BLACK && col == ChessPieceSets.DEFAULT_BLACK_COLOR_COL -> {
                    Color(setDef.defaultDarkTintArgb.toInt())
                }
                else -> PieceTeamColor.fromColIndex(col).swatchColor
            }
        }
    }

    val activeCustomArgb = if (editingTeam == PieceColor.WHITE) whiteCustomArgb else blackCustomArgb
    val effectiveActiveColor = if (activeCustomArgb != 0L) {
        Color(activeCustomArgb.toInt())
    } else {
        defaultSwatchForTeam(editingTeam)
    }

    var hue by remember { mutableFloatStateOf(42f) }
    var saturation by remember { mutableFloatStateOf(0.75f) }
    var brightness by remember { mutableFloatStateOf(0.92f) }
    var lastEmittedArgb by remember { mutableStateOf<Long?>(null) }

    // Sync HSV sliders when switching teams or resetting to default, without snapping hue during drag
    LaunchedEffect(editingTeam, activeCustomArgb, selectedSetId) {
        if (activeCustomArgb == 0L || activeCustomArgb != lastEmittedArgb) {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(effectiveActiveColor.toArgb(), hsv)
            hue = hsv[0]
            saturation = hsv[1]
            brightness = hsv[2]
        }
    }

    fun emitHsvChange(newH: Float, newS: Float, newV: Float) {
        hue = newH.coerceIn(0f, 360f)
        saturation = newS.coerceIn(0f, 1f)
        brightness = newV.coerceIn(0f, 1f)
        val argbInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness))
        val argbLong = argbInt.toLong() and 0xFFFFFFFFL
        lastEmittedArgb = argbLong
        if (editingTeam == PieceColor.WHITE) {
            onUpdateWhiteCustomColor(argbLong)
        } else {
            onUpdateBlackCustomColor(argbLong)
        }
    }

    var hexDraft by remember(activeCustomArgb, editingTeam) {
        mutableStateOf(
            String.format("%06X", effectiveActiveColor.toArgb() and 0xFFFFFF)
        )
    }

    Surface(
        color = WalnutElevated,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, WalnutOutline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.custom_color_picker_title),
                style = MaterialTheme.typography.titleSmall,
                color = WarmIvory,
                fontWeight = FontWeight.Bold
            )

            // Team Selector Tabs (White Team vs Black Team)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(PieceColor.WHITE, PieceColor.BLACK).forEach { team ->
                    val isTabSelected = editingTeam == team
                    val teamArgb = if (team == PieceColor.WHITE) whiteCustomArgb else blackCustomArgb
                    val teamSwatch = if (teamArgb != 0L) Color(teamArgb.toInt()) else defaultSwatchForTeam(team)
                    val title = if (team == PieceColor.WHITE) {
                        stringResource(R.string.white_team_color)
                    } else {
                        stringResource(R.string.black_team_color)
                    }
                    val subtitle = if (teamArgb != 0L) {
                        "#${String.format("%06X", teamArgb.toInt() and 0xFFFFFF)}"
                    } else {
                        "پیش‌فرض"
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isTabSelected) WalnutContainer else WalnutSurface)
                            .border(
                                width = if (isTabSelected) 1.5.dp else 1.dp,
                                color = if (isTabSelected) AntiqueGold else WalnutOutline.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                editingTeam = team
                                if (editTarget != PieceTeamEditTarget.BOTH) {
                                    onChangeEditTarget(
                                        if (team == PieceColor.WHITE) PieceTeamEditTarget.WHITE else PieceTeamEditTarget.BLACK
                                    )
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("color_tab_${team.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(teamSwatch)
                                .border(1.5.dp, WarmIvory.copy(alpha = 0.85f), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isTabSelected) AntiqueGoldLight else WarmIvory,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = subtitle,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmIvoryMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Full 2D Saturation x Value Color Spectrum + Hue Rainbow Bar (LTR coordinates)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SaturationValuePad(
                        hue = hue,
                        saturation = saturation,
                        brightness = brightness,
                        onSatValChange = { newS, newV ->
                            emitHsvChange(hue, newS, newV)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(146.dp)
                            .testTag("hsv_saturation_value_pad")
                    )

                    HueSpectrumBar(
                        hue = hue,
                        onHueChange = { newH ->
                            emitHsvChange(newH, saturation, brightness)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .testTag("hsv_hue_bar")
                    )
                }
            }

            // Hex Input & Reset to Default Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(effectiveActiveColor)
                        .border(1.5.dp, WarmIvory.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = hexDraft,
                        onValueChange = { raw ->
                            val clean = raw.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
                            hexDraft = clean
                            if (clean.length == 6) {
                                val parsed = clean.toIntOrNull(16)
                                if (parsed != null) {
                                    val fullArgb = 0xFF000000L or parsed.toLong()
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(fullArgb.toInt(), hsv)
                                    hue = hsv[0]
                                    saturation = hsv[1]
                                    brightness = hsv[2]
                                    lastEmittedArgb = fullArgb
                                    if (editingTeam == PieceColor.WHITE) {
                                        onUpdateWhiteCustomColor(fullArgb)
                                    } else {
                                        onUpdateBlackCustomColor(fullArgb)
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        prefix = { Text("#", fontFamily = JetBrainsMonoFontFamily, color = AntiqueGoldLight) },
                        textStyle = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = WarmIvory
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AntiqueGold,
                            unfocusedBorderColor = WalnutOutline,
                            focusedTextColor = WarmIvory,
                            unfocusedTextColor = WarmIvory
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hex_color_input")
                    )
                }

                OutlinedButton(
                    onClick = {
                        lastEmittedArgb = null
                        if (editingTeam == PieceColor.WHITE) {
                            onUpdateWhiteCustomColor(0L)
                        } else {
                            onUpdateBlackCustomColor(0L)
                        }
                    },
                    enabled = activeCustomArgb != 0L,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reset_team_color_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        tint = if (activeCustomArgb != 0L) AntiqueGoldLight else WarmIvoryMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.reset_default_color),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (activeCustomArgb != 0L) WarmIvory else WarmIvoryMuted.copy(alpha = 0.45f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SaturationValuePad(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onSatValChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val pureHueColor = remember(hue) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), 1f, 1f)))
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, WalnutOutline, RoundedCornerShape(14.dp))
            .pointerInput(hue) {
                detectTapGestures { offset ->
                    val s = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val v = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                    onSatValChange(s, v)
                }
            }
            .pointerInput(hue) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val s = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val v = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                    onSatValChange(s, v)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, pureHueColor)
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black)
                )
            )

            val cx = saturation.coerceIn(0f, 1f) * size.width
            val cy = (1f - brightness.coerceIn(0f, 1f)) * size.height
            drawCircle(
                color = Color.Black.copy(alpha = 0.65f),
                radius = 11.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = Color.White,
                radius = 9.5.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 2.2.dp.toPx())
            )
        }
    }
}

@Composable
private fun HueSpectrumBar(
    hue: Float,
    onHueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val spectrumColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, WalnutOutline, RoundedCornerShape(50))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val h = ((offset.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                    onHueChange(h)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val h = ((change.position.x / size.width.toFloat()).coerceIn(0f, 1f)) * 360f
                    onHueChange(h)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = Brush.horizontalGradient(colors = spectrumColors))
            val thumbX = ((hue.coerceIn(0f, 360f) / 360f) * size.width)
                .coerceIn(size.height * 0.4f, size.width - size.height * 0.4f)
            val center = Offset(thumbX, size.height / 2f)
            val activeHueColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), 1f, 1f)))
            drawCircle(
                color = Color.Black.copy(alpha = 0.55f),
                radius = size.height * 0.44f,
                center = center
            )
            drawCircle(
                color = activeHueColor,
                radius = size.height * 0.36f,
                center = center
            )
            drawCircle(
                color = Color.White,
                radius = size.height * 0.38f,
                center = center,
                style = Stroke(width = 2.2.dp.toPx())
            )
        }
    }
}

@Composable
private fun PieceSetGridCard(
    setDef: ChessPieceSetDefinition,
    selectedForWhite: Boolean,
    selectedForBlack: Boolean,
    whiteColorCol: Int,
    blackColorCol: Int,
    whiteCustomArgb: Long,
    blackCustomArgb: Long,
    palette: BoardPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val selectedAny = selectedForWhite || selectedForBlack
    val cardAppearance = remember(setDef.id, whiteColorCol, blackColorCol, whiteCustomArgb, blackCustomArgb) {
        PieceAppearanceConfig(
            setId = setDef.id,
            whiteColorCol = whiteColorCol,
            blackColorCol = blackColorCol,
            whiteCustomArgb = whiteCustomArgb,
            blackCustomArgb = blackCustomArgb
        )
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selectedAny) WalnutContainer else WalnutElevated)
            .border(
                width = if (selectedAny) 2.dp else 1.dp,
                color = if (selectedAny) AntiqueGold else WalnutOutline.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("piece_set_${setDef.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, palette.frameInner, RoundedCornerShape(10.dp))
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(palette.darkSquare),
                        contentAlignment = Alignment.Center
                    ) {
                        ChessPieceIcon(
                            piece = ChessPiece(setDef.previewPieces[0], PieceColor.WHITE),
                            size = 52.dp,
                            appearanceOverride = cardAppearance
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(palette.lightSquare),
                        contentAlignment = Alignment.Center
                    ) {
                        val secondaryPiece = setDef.previewPieces.getOrElse(2) { PieceType.KNIGHT }
                        ChessPieceIcon(
                            piece = ChessPiece(secondaryPiece, PieceColor.BLACK),
                            size = 52.dp,
                            appearanceOverride = cardAppearance
                        )
                    }
                }

                if (selectedForWhite && selectedForBlack) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(AntiqueGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "انتخاب شده برای هر دو",
                            tint = OnGoldDark,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                } else if (selectedAny) {
                    val badgeLabel = if (selectedForWhite) "سفید" else "سیاه"
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selectedForWhite) Color(0xFFF3E2C5) else Color(0xFF1A1512))
                            .border(1.dp, AntiqueGold, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedForWhite) OnGoldDark else AntiqueGoldLight
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = setDef.titleFa,
            style = MaterialTheme.typography.titleSmall,
            color = if (selectedAny) AntiqueGoldLight else WarmIvory,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = setDef.subtitleFa,
            style = MaterialTheme.typography.labelSmall,
            color = WarmIvoryMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun BoardThemeSelectorCard(
    selectedIndex: Int,
    onSelectTheme: (Int) -> Unit
) {
    Surface(
        color = WalnutSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.board_theme),
                    style = MaterialTheme.typography.titleMedium,
                    color = WarmIvory,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val displayThemes = remember {
                    BoardThemes.withIndex().sortedByDescending { it.value.isPerspective25D }
                }
                displayThemes.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (idx, theme) ->
                            val selected = idx == selectedIndex
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) WalnutContainer else WalnutElevated)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) AntiqueGold else WalnutOutline.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectTheme(idx) }
                                    .padding(vertical = 10.dp, horizontal = 10.dp)
                                    .testTag("settings_board_theme_$idx"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (theme.isPerspective25D) {
                                    Image(
                                        painter = painterResource(id = board25DDrawableFor(theme.id)),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(1.dp, AntiqueGold.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(1.dp, theme.frameInner, RoundedCornerShape(6.dp))
                                    ) {
                                        Row(modifier = Modifier.weight(1f)) {
                                            Box(modifier = Modifier.weight(1f).fillMaxSize().background(theme.lightSquare))
                                            Box(modifier = Modifier.weight(1f).fillMaxSize().background(theme.darkSquare))
                                        }
                                        Row(modifier = Modifier.weight(1f)) {
                                            Box(modifier = Modifier.weight(1f).fillMaxSize().background(theme.darkSquare))
                                            Box(modifier = Modifier.weight(1f).fillMaxSize().background(theme.lightSquare))
                                        }
                                    }
                                }
                                Text(
                                    text = theme.titleFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) AntiqueGoldLight else WarmIvoryMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    iconTint: Color,
    testTag: String,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(WalnutElevated)
            .border(1.dp, WalnutOutline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmIvory,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = WarmIvoryMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnGoldDark,
                checkedTrackColor = AntiqueGold,
                uncheckedThumbColor = WarmIvoryMuted,
                uncheckedTrackColor = WalnutContainer
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun InGameAppearanceDialog(
    uiState: ChessUiState,
    onSelectPieceSet: (String) -> Unit,
    onSelectWhitePieceSet: (String) -> Unit = onSelectPieceSet,
    onSelectBlackPieceSet: (String) -> Unit = onSelectPieceSet,
    onSelectPieceSet25D: (String) -> Unit = {},
    onSelectWhitePieceSet25D: (String) -> Unit = onSelectPieceSet25D,
    onSelectBlackPieceSet25D: (String) -> Unit = onSelectPieceSet25D,
    onUpdatePieceScale: (Float) -> Unit,
    onUpdateWhiteCustomColor: (Long) -> Unit,
    onUpdateBlackCustomColor: (Long) -> Unit,
    onSelectBoardTheme: (Int) -> Unit,
    onToggleTransparentOccluding: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var pieceEditTarget by remember { mutableStateOf(PieceTeamEditTarget.WHITE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WalnutElevated,
        title = {
            Text(
                text = stringResource(R.string.piece_character_title),
                color = WarmIvory,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PieceSizeSelectorCard(
                    pieceScaleFactor = uiState.pieceScaleFactor,
                    onUpdatePieceScale = onUpdatePieceScale
                )
                if (uiState.activeBoardPalette.isPerspective25D) {
                    PieceSets25DPickerCard(
                        selectedWhite25DSetId = uiState.whitePieceSet25DId,
                        selectedBlack25DSetId = uiState.blackPieceSet25DId,
                        activeWhite2DSetId = uiState.whitePieceSetId,
                        activeBlack2DSetId = uiState.blackPieceSetId,
                        palette = uiState.activeBoardPalette,
                        editTarget = pieceEditTarget,
                        onChangeEditTarget = { pieceEditTarget = it },
                        onSelect25DSet = { setId ->
                            when (pieceEditTarget) {
                                PieceTeamEditTarget.WHITE -> onSelectWhitePieceSet25D(setId)
                                PieceTeamEditTarget.BLACK -> onSelectBlackPieceSet25D(setId)
                                PieceTeamEditTarget.BOTH -> onSelectPieceSet25D(setId)
                            }
                        }
                    )
                }
                ChessPieceCharacterPickerSection(
                    selectedWhiteSetId = uiState.whitePieceSetId,
                    selectedBlackSetId = uiState.blackPieceSetId,
                    whiteColorCol = uiState.whitePieceColorCol,
                    blackColorCol = uiState.blackPieceColorCol,
                    whiteCustomArgb = uiState.whitePieceCustomArgb,
                    blackCustomArgb = uiState.blackPieceCustomArgb,
                    palette = uiState.activeBoardPalette,
                    editTarget = pieceEditTarget,
                    onChangeEditTarget = { pieceEditTarget = it },
                    onSelectPieceSet = { setId ->
                        when (pieceEditTarget) {
                            PieceTeamEditTarget.WHITE -> onSelectWhitePieceSet(setId)
                            PieceTeamEditTarget.BLACK -> onSelectBlackPieceSet(setId)
                            PieceTeamEditTarget.BOTH -> onSelectPieceSet(setId)
                        }
                    },
                    onUpdateWhiteCustomColor = onUpdateWhiteCustomColor,
                    onUpdateBlackCustomColor = onUpdateBlackCustomColor
                )
                BoardThemeSelectorCard(
                    selectedIndex = uiState.boardThemeIndex,
                    onSelectTheme = onSelectBoardTheme
                )
                if (uiState.activeBoardPalette.isPerspective25D) {
                    Surface(
                        color = WalnutSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            SettingsToggleRow(
                                icon = Icons.Default.Visibility,
                                title = "شفاف‌سازی مهره جلویی",
                                subtitle = "وقتی مهره‌ای جلوی مهره دیگر است، شفاف‌تر می‌شود تا مهره پشتی دیده شود",
                                checked = uiState.transparentOccludingPieces,
                                iconTint = if (uiState.transparentOccludingPieces) AntiqueGoldLight else WarmIvoryMuted,
                                testTag = "ingame_occlusion_alpha_switch",
                                onToggle = onToggleTransparentOccluding
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                modifier = Modifier.testTag("close_ingame_appearance_button")
            ) {
                Text("تایید", color = OnGoldDark, fontWeight = FontWeight.Bold)
            }
        }
    )
}
