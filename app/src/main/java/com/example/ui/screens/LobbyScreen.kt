package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.board25DDrawableFor
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.BoardThemes
import com.example.ui.theme.ChessPieceSets
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RubyCrimson
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutSurface
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryMuted
import com.example.viewmodel.ChessUiState

@Composable
fun LobbyScreen(
    uiState: ChessUiState,
    onUpdateName: (String) -> Unit,
    onSelectBoardTheme: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshNetwork: () -> Unit,
    onBotSetupClick: () -> Unit,
    onBotVsBotClick: () -> Unit,
    onHostWifiClick: () -> Unit,
    onJoinWifiClick: () -> Unit,
    onLocalPassPlayClick: () -> Unit
) {
    var showNameDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoBg)
    ) {
        // Atmospheric radial brass & emerald backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(AntiqueGold.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.14f),
                    radius = size.maxDimension * 0.55f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(JadeEmerald.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.78f),
                    radius = size.maxDimension * 0.45f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 540.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Wi-Fi status bar + Player name chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = WalnutElevated,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(1.dp, WalnutOutline, RoundedCornerShape(50))
                            .clickable { showNameDialog = true }
                            .heightIn(min = 48.dp)
                            .testTag("edit_player_name_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.your_name),
                                tint = AntiqueGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = uiState.playerName.ifBlank { stringResource(R.string.default_player_name) },
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WifiStatusChip(
                            ipAddress = uiState.localIpAddress,
                            isAvailable = uiState.isLocalNetworkAvailable,
                            onRefresh = onRefreshNetwork
                        )
                        Surface(
                            color = WalnutElevated,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(1.dp, AntiqueGold.copy(alpha = 0.55f), CircleShape)
                                .clickable(onClick = onOpenSettings)
                                .testTag("open_settings_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = stringResource(R.string.settings_title),
                                    tint = AntiqueGoldLight,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Hero Emblem & Title
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(WalnutContainer, WalnutSurface)
                            )
                        )
                        .border(1.5.dp, AntiqueGold.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ChessPieceIcon(
                        piece = ChessPiece(PieceType.KNIGHT, PieceColor.WHITE),
                        size = 64.dp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = WarmIvory
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = WarmIvoryMuted
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Primary Mode Cards
                LobbyActionCard(
                    title = stringResource(R.string.play_vs_bot),
                    subtitle = stringResource(R.string.play_vs_bot_subtitle),
                    icon = Icons.Default.SmartToy,
                    accentColor = AntiqueGoldLight,
                    containerBrush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF2B2219), Color(0xFF1D2620))
                    ),
                    badgeText = "Elo ${uiState.playerElo}",
                    testTag = "play_vs_bot_button",
                    onClick = onBotSetupClick
                )

                Spacer(modifier = Modifier.height(14.dp))

                LobbyActionCard(
                    title = stringResource(R.string.bot_vs_bot_title),
                    subtitle = stringResource(R.string.bot_vs_bot_subtitle),
                    icon = Icons.Default.CompareArrows,
                    accentColor = JadeEmerald,
                    containerBrush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF1A2923), Color(0xFF2C2218))
                    ),
                    badgeText = "آرنا ربات‌ها",
                    testTag = "bot_vs_bot_button",
                    onClick = onBotVsBotClick
                )

                Spacer(modifier = Modifier.height(14.dp))

                LobbyActionCard(
                    title = stringResource(R.string.host_wifi_game),
                    subtitle = stringResource(R.string.host_wifi_subtitle),
                    icon = Icons.Default.WifiTethering,
                    accentColor = AntiqueGold,
                    containerBrush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF332517), WalnutElevated)
                    ),
                    badgeText = "میزبان LAN",
                    testTag = "host_wifi_button",
                    onClick = onHostWifiClick
                )

                Spacer(modifier = Modifier.height(14.dp))

                LobbyActionCard(
                    title = stringResource(R.string.join_wifi_game),
                    subtitle = stringResource(R.string.join_wifi_subtitle),
                    icon = Icons.Default.Radar,
                    accentColor = JadeEmerald,
                    containerBrush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF132D22), WalnutElevated)
                    ),
                    badgeText = "کشف خودکار",
                    testTag = "join_wifi_button",
                    onClick = onJoinWifiClick
                )

                Spacer(modifier = Modifier.height(14.dp))

                LobbyActionCard(
                    title = stringResource(R.string.local_pass_play),
                    subtitle = stringResource(R.string.local_pass_play_subtitle),
                    icon = Icons.Default.Groups,
                    accentColor = AntiqueGoldLight,
                    containerBrush = Brush.horizontalGradient(
                        colors = listOf(WalnutElevated, WalnutSurface)
                    ),
                    badgeText = "آفلاین",
                    testTag = "local_game_button",
                    onClick = onLocalPassPlayClick
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Board Theme Selector
                Surface(
                    color = WalnutSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, WalnutOutline.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.board_theme),
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory
                        )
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
                                        val selected = idx == uiState.boardThemeIndex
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
                                                .clickable { onSelectBoardTheme(idx) }
                                                .padding(vertical = 10.dp, horizontal = 10.dp)
                                                .testTag("board_theme_$idx"),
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

                        Spacer(modifier = Modifier.height(14.dp))

                        // Quick link to Settings -> Chess Piece Character Selector
                        val activePieceSummary = remember(
                            uiState.whitePieceSetId,
                            uiState.blackPieceSetId,
                            uiState.whitePieceSet25DId,
                            uiState.blackPieceSet25DId
                        ) {
                            fun titleFor(setId: String, set25DId: String): String =
                                if (setId == ChessPieceSets.CLASSIC_ID) {
                                    com.example.ui.theme.PieceSets25D.findById(set25DId).titleFa
                                } else {
                                    ChessPieceSets.findById(setId).titleFa
                                }
                            val whiteTitle = titleFor(uiState.whitePieceSetId, uiState.whitePieceSet25DId)
                            val blackTitle = titleFor(uiState.blackPieceSetId, uiState.blackPieceSet25DId)
                            if (whiteTitle == blackTitle) {
                                "طرح فعلی: $whiteTitle"
                            } else {
                                "سفید: $whiteTitle · سیاه: $blackTitle"
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WalnutElevated)
                                .border(1.dp, AntiqueGold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenSettings)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("lobby_piece_set_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(uiState.activeBoardPalette.darkSquare)
                                    .border(1.dp, uiState.activeBoardPalette.frameInner, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                ChessPieceIcon(
                                    piece = ChessPiece(PieceType.KING, PieceColor.WHITE),
                                    size = 36.dp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.piece_character_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WarmIvory,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = activePieceSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGoldLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.settings_title),
                                tint = AntiqueGoldLight,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Quick LAN Tip Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WalnutSurface.copy(alpha = 0.85f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = null,
                        tint = JadeEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.room_ready_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmIvoryMuted
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showNameDialog) {
        var draftName by remember(uiState.playerName) { mutableStateOf(uiState.playerName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = WalnutElevated,
            title = {
                Text(
                    text = stringResource(R.string.your_name),
                    color = WarmIvory
                )
            },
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
                        .testTag("player_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateName(draftName.trim().ifBlank { "بازیکن" })
                        showNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                    modifier = Modifier.testTag("save_player_name_button")
                ) {
                    Text("ذخیره", color = EspressoBg, fontWeight = FontWeight.Bold)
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
private fun WifiStatusChip(
    ipAddress: String?,
    isAvailable: Boolean,
    onRefresh: () -> Unit
) {
    val active = isAvailable && ipAddress != null
    Surface(
        color = if (active) JadeContainer else Color(0xFF331B1B),
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .border(
                1.dp,
                if (active) JadeEmerald.copy(alpha = 0.55f) else RubyCrimson.copy(alpha = 0.5f),
                RoundedCornerShape(50)
            )
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (active) Icons.Default.Wifi else Icons.Default.WifiOff,
                contentDescription = "وضعیت وای‌فای",
                tint = if (active) JadeEmerald else RubyCrimson,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = ipAddress ?: "آفلاین",
                fontFamily = if (ipAddress != null) JetBrainsMonoFontFamily else MaterialTheme.typography.labelMedium.fontFamily,
                fontSize = 11.sp,
                color = WarmIvory,
                maxLines = 1
            )
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("refresh_wifi_status_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "به‌روزرسانی وضعیت شبکه",
                    tint = WarmIvoryMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun LobbyActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerBrush: Brush,
    badgeText: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(containerBrush)
            .border(1.dp, accentColor.copy(alpha = 0.38f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = WarmIvory
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accentColor.copy(alpha = 0.18f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmIvoryMuted
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = WarmIvoryMuted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
