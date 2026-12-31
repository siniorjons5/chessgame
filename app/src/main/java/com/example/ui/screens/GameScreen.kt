package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ScreenRotationAlt
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.bot.arena.ArenaBotConfig
import com.example.chess.ChessPiece
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.components.BotVsBotLiveControlsDialog
import com.example.ui.components.BoardZoomControlBar
import com.example.ui.components.BoardZoomDefaults
import com.example.ui.components.ChatAndStickersDialog
import com.example.ui.components.ChessBoardView
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.MiniBoard2DPreview
import com.example.ui.components.ZoomableBoardViewport
import com.example.ui.components.pieceTypeFa
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.JadeContainer
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RubyContainer
import com.example.ui.theme.RubyCrimson
import com.example.ui.theme.WalnutContainer
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutSurface
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryMuted
import com.example.viewmodel.ChessUiState
import com.example.viewmodel.IncomingOffer
import com.example.viewmodel.PendingPromotion
import java.util.Locale

@Composable
fun GameScreen(
    uiState: ChessUiState,
    onSquareTapped: (Square) -> Unit,
    onPromotionSelected: (PieceType) -> Unit,
    onCancelPromotion: () -> Unit,
    onUndo: () -> Unit,
    onOfferDraw: () -> Unit,
    onResign: () -> Unit,
    onFlipBoard: () -> Unit,
    onSelectBoardTheme: (Int) -> Unit,
    onSelectPieceSet: (String) -> Unit,
    onSelectWhitePieceSet: (String) -> Unit = onSelectPieceSet,
    onSelectBlackPieceSet: (String) -> Unit = onSelectPieceSet,
    onSelectPieceSet25D: (String) -> Unit = {},
    onSelectWhitePieceSet25D: (String) -> Unit = onSelectPieceSet25D,
    onSelectBlackPieceSet25D: (String) -> Unit = onSelectPieceSet25D,
    onUpdatePieceScale: (Float) -> Unit,
    onUpdateWhiteCustomColor: (Long) -> Unit,
    onUpdateBlackCustomColor: (Long) -> Unit,
    onToggleSound: () -> Unit,
    onToggleThreatHighlights: () -> Unit,
    onToggleTransparentOccluding: () -> Unit = {},
    onRematch: () -> Unit,
    onRespondOffer: (Boolean) -> Unit,
    onSendChatMessage: (String) -> Unit,
    onSendSticker: (String) -> Unit,
    onMarkChatRead: () -> Unit,
    onToggleBotVsBotPause: () -> Unit = {},
    onStepBotVsBotMove: () -> Unit = {},
    onUpdateArenaWhiteConfig: ((ArenaBotConfig) -> ArenaBotConfig) -> Unit = {},
    onUpdateArenaBlackConfig: ((ArenaBotConfig) -> ArenaBotConfig) -> Unit = {},
    onSwapArenaConfigs: () -> Unit = {},
    onUpdateArenaPacingMs: (Long) -> Unit = {},
    onExitToLobby: () -> Unit
) {
    var showResignConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showChatDialog by remember { mutableStateOf(false) }
    var showLiveArenaSettings by remember { mutableStateOf(false) }
    var showAppearanceDialog by remember { mutableStateOf(false) }
    var showZoomPanel by remember { mutableStateOf(false) }
    var boardZoomScale by remember { mutableFloatStateOf(BoardZoomDefaults.DEFAULT_ZOOM) }
    var boardPanOffset by remember { mutableStateOf(Offset.Zero) }
    val is25DBoard = uiState.activeBoardPalette.isPerspective25D

    LaunchedEffect(is25DBoard) {
        if (!is25DBoard) {
            showZoomPanel = false
        }
    }

    val updateZoomScale: (Float) -> Unit = { newZoom ->
        val oldZoom = boardZoomScale
        val clamped = newZoom.coerceIn(BoardZoomDefaults.MIN_ZOOM, BoardZoomDefaults.MAX_ZOOM)
        boardZoomScale = clamped
        boardPanOffset = if (clamped <= BoardZoomDefaults.MIN_ZOOM + 0.001f || oldZoom <= BoardZoomDefaults.MIN_ZOOM + 0.001f) {
            Offset.Zero
        } else {
            val factor = ((clamped - BoardZoomDefaults.MIN_ZOOM) / (oldZoom - BoardZoomDefaults.MIN_ZOOM))
                .coerceIn(0f, 1.5f)
            boardPanOffset * factor
        }
    }
    val resetZoom: () -> Unit = {
        boardZoomScale = BoardZoomDefaults.MIN_ZOOM
        boardPanOffset = Offset.Zero
    }

    val handleExitRequest = {
        if (!uiState.boardState.status.isGameOver && !uiState.opponentDisconnected) {
            showExitConfirm = true
        } else {
            onExitToLobby()
        }
    }

    BackHandler { handleExitRequest() }

    val topColor = if (uiState.boardFlipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite

    val whitePlayerName = when {
        uiState.isBotVsBotGame -> uiState.arenaWhiteName
        uiState.isBotGame && uiState.localPlayerColor == PieceColor.WHITE -> uiState.playerName.ifBlank { "بازیکن" }
        uiState.isBotGame -> "ربات"
        !uiState.isWifiGame -> uiState.playerName.ifBlank { "بازیکن سفید" }
        uiState.localPlayerColor == PieceColor.WHITE -> uiState.playerName.ifBlank { "شما" }
        else -> uiState.opponentName
    }
    val blackPlayerName = when {
        uiState.isBotVsBotGame -> uiState.arenaBlackName
        uiState.isBotGame && uiState.localPlayerColor == PieceColor.BLACK -> uiState.playerName.ifBlank { "بازیکن" }
        uiState.isBotGame -> "ربات"
        !uiState.isWifiGame -> uiState.opponentName.ifBlank { "بازیکن سیاه" }
        uiState.localPlayerColor == PieceColor.BLACK -> uiState.playerName.ifBlank { "شما" }
        else -> uiState.opponentName
    }

    val topName = if (topColor == PieceColor.WHITE) whitePlayerName else blackPlayerName
    val bottomName = if (bottomColor == PieceColor.WHITE) whitePlayerName else blackPlayerName

    val materialBalance = uiState.boardState.materialBalance()
    val threatenedSquares = uiState.threatenedSquares
    val showcaseState = remember(
        uiState.selectedSquare,
        uiState.boardState,
        uiState.isBotGame,
        uiState.isWifiGame,
        uiState.localPlayerColor
    ) {
        val selPiece = uiState.selectedSquare?.let { uiState.boardState.pieceAt(it) }
        if (selPiece != null) {
            ShowcasePieceState(
                piece = selPiece,
                badgeLabel = "انتخاب شما",
                isOpponentMove = false
            )
        } else {
            val lastMove = uiState.boardState.lastMove
            val movedPiece = lastMove?.let { uiState.boardState.pieceAt(it.to) }
            if (movedPiece != null) {
                val isOpponent = (uiState.isBotGame || uiState.isWifiGame) &&
                    movedPiece.color != uiState.localPlayerColor
                val label = when {
                    uiState.isBotGame && isOpponent -> "حرکت ربات"
                    uiState.isWifiGame && isOpponent -> "حرکت حریف"
                    else -> "حرکت آخر"
                }
                ShowcasePieceState(
                    piece = movedPiece,
                    badgeLabel = label,
                    isOpponentMove = isOpponent
                )
            } else {
                ShowcasePieceState(
                    piece = null,
                    badgeLabel = null,
                    isOpponentMove = false
                )
            }
        }
    }
    val hasCriticalAlert = uiState.boardState.status is GameStatus.Check || uiState.opponentDisconnected

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoBg)
            .statusBarsPadding()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideLandscape = maxWidth >= 680.dp && maxWidth > maxHeight

            if (isWideLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (is25DBoard) {
                            ZoomableBoardViewport(
                                zoomScale = boardZoomScale,
                                panOffset = boardPanOffset,
                                onTransformChange = { newZoom, newPan ->
                                    boardZoomScale = newZoom
                                    boardPanOffset = newPan
                                },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                ChessBoardView(
                                    boardState = uiState.boardState,
                                    palette = uiState.activeBoardPalette,
                                    flipped = uiState.boardFlipped,
                                    selectedSquare = uiState.selectedSquare,
                                    legalMoves = uiState.legalMovesForSelected,
                                    threatenedSquares = threatenedSquares,
                                    interactive = uiState.canLocalPlayerMoveNow,
                                    transparentOccludingPieces = uiState.transparentOccludingPieces,
                                    onSquareClick = onSquareTapped,
                                    modifier = Modifier.fillMaxHeight(0.96f)
                                )
                            }
                        } else {
                            ChessBoardView(
                                boardState = uiState.boardState,
                                palette = uiState.activeBoardPalette,
                                flipped = uiState.boardFlipped,
                                selectedSquare = uiState.selectedSquare,
                                legalMoves = uiState.legalMovesForSelected,
                                threatenedSquares = threatenedSquares,
                                interactive = uiState.canLocalPlayerMoveNow,
                                transparentOccludingPieces = false,
                                onSquareClick = onSquareTapped,
                                modifier = Modifier.fillMaxHeight(0.96f)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        GameHeaderBar(
                            uiState = uiState,
                            threatCount = threatenedSquares.size,
                            is25DBoard = is25DBoard,
                            zoomScale = boardZoomScale,
                            isZoomPanelOpen = showZoomPanel,
                            onToggleZoomPanel = { showZoomPanel = !showZoomPanel },
                            onToggleSound = onToggleSound,
                            onUndo = onUndo,
                            onToggleThreatHighlights = onToggleThreatHighlights,
                            onOpenAppearance = { showAppearanceDialog = true },
                            onBackClick = handleExitRequest
                        )

                        if (is25DBoard) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (hasCriticalAlert) {
                                    GameTurnStatusPill(
                                        uiState = uiState,
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    )
                                }
                                TopGameOverviewPanel(
                                    uiState = uiState,
                                    topName = topName,
                                    topColor = topColor,
                                    bottomName = bottomName,
                                    bottomColor = bottomColor,
                                    materialBalance = materialBalance,
                                    miniBoardSize = 132.dp,
                                    onMiniBoardClick = {
                                        if (boardZoomScale > BoardZoomDefaults.MIN_ZOOM + 0.01f) {
                                            resetZoom()
                                        } else {
                                            updateZoomScale(BoardZoomDefaults.DEFAULT_ZOOM)
                                        }
                                    }
                                )
                                if (uiState.isBotVsBotGame) {
                                    BotVsBotTelemetryStrip(uiState = uiState)
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (hasCriticalAlert) {
                                    GameTurnStatusPill(
                                        uiState = uiState,
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    )
                                }
                                Top2DGameOverviewPanel(
                                    uiState = uiState,
                                    topName = topName,
                                    topColor = topColor,
                                    bottomName = bottomName,
                                    bottomColor = bottomColor,
                                    showcaseState = showcaseState,
                                    materialBalance = materialBalance,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(228.dp)
                                )
                                if (uiState.isBotVsBotGame) {
                                    BotVsBotTelemetryStrip(uiState = uiState)
                                }
                            }
                        }

                        if (uiState.boardState.status.isGameOver || uiState.opponentDisconnected) {
                            GameOverBanner(
                                status = uiState.boardState.status,
                                opponentDisconnected = uiState.opponentDisconnected,
                                onRematch = onRematch,
                                onExit = onExitToLobby
                            )
                        } else if (uiState.isBotVsBotGame) {
                            BotVsBotActionBar(
                                uiState = uiState,
                                onTogglePause = onToggleBotVsBotPause,
                                onStepMove = onStepBotVsBotMove,
                                onOpenLiveSettings = { showLiveArenaSettings = true },
                                onFlipBoard = onFlipBoard,
                                onRestartMatch = onRematch
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (is25DBoard) 12.dp else 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Top
                    ) {
                        GameHeaderBar(
                            uiState = uiState,
                            threatCount = threatenedSquares.size,
                            is25DBoard = is25DBoard,
                            zoomScale = boardZoomScale,
                            isZoomPanelOpen = showZoomPanel,
                            onToggleZoomPanel = { showZoomPanel = !showZoomPanel },
                            onToggleSound = onToggleSound,
                            onUndo = onUndo,
                            onToggleThreatHighlights = onToggleThreatHighlights,
                            onOpenAppearance = { showAppearanceDialog = true },
                            onBackClick = handleExitRequest
                        )

                        if (hasCriticalAlert) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                GameTurnStatusPill(uiState = uiState)
                            }
                        }

                        if (uiState.isBotVsBotGame) {
                            BotVsBotTelemetryStrip(uiState = uiState)
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        if (is25DBoard) {
                            TopGameOverviewPanel(
                                uiState = uiState,
                                topName = topName,
                                topColor = topColor,
                                bottomName = bottomName,
                                bottomColor = bottomColor,
                                materialBalance = materialBalance,
                                miniBoardSize = 168.dp,
                                onMiniBoardClick = {
                                    if (boardZoomScale > BoardZoomDefaults.MIN_ZOOM + 0.01f) {
                                        resetZoom()
                                    } else {
                                        updateZoomScale(BoardZoomDefaults.DEFAULT_ZOOM)
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            ZoomableBoardViewport(
                                zoomScale = boardZoomScale,
                                panOffset = boardPanOffset,
                                onTransformChange = { newZoom, newPan ->
                                    boardZoomScale = newZoom
                                    boardPanOffset = newPan
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                ChessBoardView(
                                    boardState = uiState.boardState,
                                    palette = uiState.activeBoardPalette,
                                    flipped = uiState.boardFlipped,
                                    selectedSquare = uiState.selectedSquare,
                                    legalMoves = uiState.legalMovesForSelected,
                                    threatenedSquares = threatenedSquares,
                                    interactive = uiState.canLocalPlayerMoveNow,
                                    transparentOccludingPieces = uiState.transparentOccludingPieces,
                                    onSquareClick = onSquareTapped,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            // Zero-gap 2D layout: giant Selected/Last-Move Piece Showcase Card on left + compact Name/Timer cards on right, board anchored cleanly at bottom
                            Top2DGameOverviewPanel(
                                uiState = uiState,
                                topName = topName,
                                topColor = topColor,
                                bottomName = bottomName,
                                bottomColor = bottomColor,
                                showcaseState = showcaseState,
                                materialBalance = materialBalance,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 2.dp, vertical = 4.dp)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            ChessBoardView(
                                boardState = uiState.boardState,
                                palette = uiState.activeBoardPalette,
                                flipped = uiState.boardFlipped,
                                selectedSquare = uiState.selectedSquare,
                                legalMoves = uiState.legalMovesForSelected,
                                threatenedSquares = threatenedSquares,
                                interactive = uiState.canLocalPlayerMoveNow,
                                transparentOccludingPieces = false,
                                onSquareClick = onSquareTapped,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (uiState.boardState.status.isGameOver || uiState.opponentDisconnected || uiState.isBotVsBotGame) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Box(
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(bottom = if (is25DBoard) 10.dp else 8.dp)
                        ) {
                            if (uiState.boardState.status.isGameOver || uiState.opponentDisconnected) {
                                GameOverBanner(
                                    status = uiState.boardState.status,
                                    opponentDisconnected = uiState.opponentDisconnected,
                                    onRematch = onRematch,
                                    onExit = onExitToLobby
                                )
                            } else if (uiState.isBotVsBotGame) {
                                BotVsBotActionBar(
                                    uiState = uiState,
                                    onTogglePause = onToggleBotVsBotPause,
                                    onStepMove = onStepBotVsBotMove,
                                    onOpenLiveSettings = { showLiveArenaSettings = true },
                                    onFlipBoard = onFlipBoard,
                                    onRestartMatch = onRematch
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Zoom Slider Popover (2.5D mode only, triggered by top header zoom icon)
        AnimatedVisibility(
            visible = is25DBoard && showZoomPanel,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 14.dp, end = 14.dp)
        ) {
            Surface(
                color = WalnutElevated.copy(alpha = 0.98f),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .border(1.dp, AntiqueGold.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                    .testTag("zoom_popover_panel")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BoardZoomControlBar(
                        zoomScale = boardZoomScale,
                        onZoomChange = updateZoomScale,
                        onResetZoom = resetZoom
                    )
                    Text(
                        text = "با دو انگشت زوم و با یک یا دو انگشت صفحه را جابه‌جا کنید",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmIvoryMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Animated Sticker Pop-up Overlay
        AnimatedVisibility(
            visible = uiState.latestSticker != null,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
        ) {
            uiState.latestSticker?.let { overlay ->
                Surface(
                    color = WalnutContainer.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 14.dp,
                    modifier = Modifier.border(2.dp, AntiqueGold, RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 26.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = overlay.sticker.emoji, fontSize = 54.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = overlay.sticker.labelFa,
                            style = MaterialTheme.typography.titleMedium,
                            color = AntiqueGoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = overlay.senderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmIvoryMuted
                        )
                    }
                }
            }
        }

        // Floating Chat Bubble or Status Toast
        val overlayText = uiState.latestChat?.let { "${it.senderName}: ${it.text}" } ?: uiState.statusToast
        AnimatedVisibility(
            visible = overlayText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 62.dp, start = 20.dp, end = 20.dp)
        ) {
            overlayText?.let { msg ->
                Surface(
                    color = WalnutContainer,
                    shape = RoundedCornerShape(50),
                    shadowElevation = 8.dp,
                    modifier = Modifier.border(1.dp, AntiqueGold.copy(alpha = 0.65f), RoundedCornerShape(50))
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmIvory,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    // Pawn Promotion Picker Dialog
    uiState.pendingPromotion?.let { promo ->
        PromotionDialog(
            promotion = promo,
            onSelect = onPromotionSelected,
            onDismiss = onCancelPromotion
        )
    }

    // Incoming Wi-Fi Offer Dialog
    uiState.incomingOffer?.let { offer ->
        val (title, body) = when (offer) {
            IncomingOffer.DRAW -> stringResource(R.string.draw_offer_received_title) to stringResource(R.string.draw_offer_received_body)
            IncomingOffer.UNDO -> stringResource(R.string.undo_offer_received_title) to stringResource(R.string.undo_offer_received_body)
            IncomingOffer.REMATCH -> stringResource(R.string.rematch_offer_received_title) to stringResource(R.string.rematch_offer_received_body)
        }
        AlertDialog(
            onDismissRequest = { onRespondOffer(false) },
            containerColor = WalnutElevated,
            title = { Text(title, color = WarmIvory) },
            text = { Text(body, color = WarmIvoryMuted) },
            confirmButton = {
                Button(
                    onClick = { onRespondOffer(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = JadeEmerald),
                    modifier = Modifier.testTag("accept_offer_button")
                ) {
                    Text(stringResource(R.string.accept_action), color = EspressoBg, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onRespondOffer(false) },
                    modifier = Modifier.testTag("decline_offer_button")
                ) {
                    Text(stringResource(R.string.decline_action), color = RubyCrimson)
                }
            }
        )
    }

    // Resign Confirmation Dialog
    if (showResignConfirm) {
        AlertDialog(
            onDismissRequest = { showResignConfirm = false },
            containerColor = WalnutElevated,
            title = { Text(stringResource(R.string.confirm_resign_title), color = WarmIvory) },
            text = { Text(stringResource(R.string.confirm_resign_body), color = WarmIvoryMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showResignConfirm = false
                        onResign()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RubyCrimson),
                    modifier = Modifier.testTag("confirm_resign_button")
                ) {
                    Text(stringResource(R.string.resign_game), color = WarmIvory)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResignConfirm = false }) {
                    Text("انصراف", color = WarmIvoryMuted)
                }
            }
        )
    }

    // Exit Confirmation Dialog
    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = WalnutElevated,
            title = { Text("خروج از بازی؟", color = WarmIvory) },
            text = {
                Text(
                    text = if (uiState.isWifiGame) "با خروج از این صفحه، اتصال وای‌فای با حریف قطع می‌شود."
                    else "بازی فعلی هنوز به پایان نرسیده است. خارج می‌شوید؟",
                    color = WarmIvoryMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        onExitToLobby()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RubyCrimson),
                    modifier = Modifier.testTag("confirm_exit_game_button")
                ) {
                    Text(stringResource(R.string.exit_to_lobby), color = WarmIvory)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("ادامه بازی", color = AntiqueGoldLight)
                }
            }
        )
    }

    // Chat Input & Stickers Dialog
    if (showChatDialog) {
        ChatAndStickersDialog(
            messages = uiState.chatMessages,
            isWifiGame = uiState.isWifiGame,
            onSendMessage = onSendChatMessage,
            onSendSticker = onSendSticker,
            onDismiss = {
                onMarkChatRead()
                showChatDialog = false
            }
        )
    }

    // Live Bot vs Bot Mid-Match Tuning Dialog
    if (showLiveArenaSettings && uiState.isBotVsBotGame) {
        BotVsBotLiveControlsDialog(
            uiState = uiState,
            onUpdateWhiteConfig = onUpdateArenaWhiteConfig,
            onUpdateBlackConfig = onUpdateArenaBlackConfig,
            onSwapConfigs = onSwapArenaConfigs,
            onUpdatePacingMs = onUpdateArenaPacingMs,
            onDismiss = { showLiveArenaSettings = false }
        )
    }

    if (showAppearanceDialog) {
        InGameAppearanceDialog(
            uiState = uiState,
            onSelectPieceSet = onSelectPieceSet,
            onSelectWhitePieceSet = onSelectWhitePieceSet,
            onSelectBlackPieceSet = onSelectBlackPieceSet,
            onSelectPieceSet25D = onSelectPieceSet25D,
            onSelectWhitePieceSet25D = onSelectWhitePieceSet25D,
            onSelectBlackPieceSet25D = onSelectBlackPieceSet25D,
            onUpdatePieceScale = onUpdatePieceScale,
            onUpdateWhiteCustomColor = onUpdateWhiteCustomColor,
            onUpdateBlackCustomColor = onUpdateBlackCustomColor,
            onSelectBoardTheme = onSelectBoardTheme,
            onToggleTransparentOccluding = onToggleTransparentOccluding,
            onDismiss = { showAppearanceDialog = false }
        )
    }
}

@Composable
private fun GameTurnStatusPill(
    uiState: ChessUiState,
    modifier: Modifier = Modifier
) {
    val isWifi = uiState.isWifiGame
    val pillBg = when {
        uiState.opponentDisconnected -> RubyContainer
        uiState.boardState.status is GameStatus.Check -> RubyContainer
        isWifi -> JadeContainer
        else -> WalnutElevated
    }
    val pillBorder = when {
        uiState.opponentDisconnected || uiState.boardState.status is GameStatus.Check -> RubyCrimson
        isWifi -> JadeEmerald
        else -> AntiqueGold.copy(alpha = 0.55f)
    }
    val turnHeadline = when {
        uiState.opponentDisconnected -> "اتصال قطع شد"
        uiState.boardState.status is GameStatus.Check -> stringResource(R.string.check_status)
        uiState.boardState.status.isGameOver -> "پایان بازی"
        uiState.isBotVsBotGame && uiState.isBotMatchPaused -> "مسابقه متوقف"
        uiState.isBotVsBotGame && uiState.isBotThinking -> {
            if (uiState.boardState.turn == PieceColor.WHITE) "سفید در حال تفکر…" else "سیاه در حال تفکر…"
        }
        uiState.isBotThinking -> "ربات در حال تفکر…"
        uiState.isBotGame && uiState.boardState.turn == uiState.localPlayerColor -> stringResource(R.string.your_turn)
        isWifi && uiState.boardState.turn == uiState.localPlayerColor -> stringResource(R.string.your_turn)
        isWifi -> stringResource(R.string.opponent_turn)
        uiState.boardState.turn == PieceColor.WHITE -> stringResource(R.string.white_turn)
        else -> stringResource(R.string.black_turn)
    }

    Surface(
        color = pillBg,
        shape = RoundedCornerShape(50),
        modifier = modifier.border(1.dp, pillBorder.copy(alpha = 0.7f), RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (uiState.isBotThinking) {
                CircularProgressIndicator(
                    color = AntiqueGoldLight,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            } else if (isWifi) {
                Icon(
                    imageVector = if (uiState.opponentDisconnected) Icons.Default.WifiOff else Icons.Default.Wifi,
                    contentDescription = null,
                    tint = if (uiState.opponentDisconnected) RubyCrimson else JadeEmerald,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = turnHeadline,
                style = MaterialTheme.typography.labelLarge,
                color = WarmIvory,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GameHeaderBar(
    uiState: ChessUiState,
    threatCount: Int,
    is25DBoard: Boolean,
    zoomScale: Float,
    isZoomPanelOpen: Boolean,
    onToggleZoomPanel: () -> Unit,
    onToggleSound: () -> Unit,
    onUndo: () -> Unit,
    onToggleThreatHighlights: () -> Unit,
    onOpenAppearance: () -> Unit,
    onBackClick: () -> Unit
) {
    val formattedZoom = remember(zoomScale) {
        String.format(Locale.US, "%.1f×", zoomScale.coerceIn(BoardZoomDefaults.MIN_ZOOM, BoardZoomDefaults.MAX_ZOOM))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .size(48.dp)
                .testTag("game_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.exit_to_lobby),
                tint = WarmIvory
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Quick Toggles: Threat Warning, Zoom (2.5D only), Bot Undo (bot games only), Sound, Board Theme
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleThreatHighlights,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("toggle_threat_highlight_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val hasDanger = uiState.showThreatHighlights && threatCount > 0
                    Icon(
                        imageVector = if (hasDanger) Icons.Default.GppMaybe else Icons.Default.GppGood,
                        contentDescription = "نمایش مهره‌های در خطر",
                        tint = when {
                            hasDanger -> RubyCrimson
                            uiState.showThreatHighlights -> JadeEmerald
                            else -> WarmIvoryMuted.copy(alpha = 0.45f)
                        }
                    )
                }
            }

            if (is25DBoard) {
                val isZoomed = zoomScale > BoardZoomDefaults.MIN_ZOOM + 0.01f
                IconButton(
                    onClick = onToggleZoomPanel,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_zoom_toggle_button")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ZoomIn,
                            contentDescription = "تنظیم بزرگ‌نمایی صفحه",
                            tint = if (isZoomPanelOpen || isZoomed) AntiqueGoldLight else WarmIvoryMuted,
                            modifier = Modifier.size(21.dp)
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = formattedZoom,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isZoomPanelOpen || isZoomed) AntiqueGoldLight else WarmIvoryMuted
                            )
                        }
                    }
                }
            }

            if (uiState.isBotGame) {
                val canUndo = uiState.canUndoLastPlayerMove &&
                    !uiState.boardState.status.isGameOver &&
                    uiState.boardState.previousState != null
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_undo_last_move_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "بازگشت آخرین حرکت من",
                        tint = if (canUndo) AntiqueGoldLight else WarmIvoryMuted.copy(alpha = 0.3f)
                    )
                }
            }

            IconButton(
                onClick = onToggleSound,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("toggle_sound_button")
            ) {
                Icon(
                    imageVector = if (uiState.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = "صدای حرکات",
                    tint = if (uiState.soundEnabled) AntiqueGold else WarmIvoryMuted.copy(alpha = 0.45f)
                )
            }

            IconButton(
                onClick = onOpenAppearance,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("cycle_board_theme_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = stringResource(R.string.piece_character_title),
                    tint = AntiqueGoldLight
                )
            }
        }
    }
}

private data class ShowcasePieceState(
    val piece: ChessPiece?,
    val badgeLabel: String?,
    val isOpponentMove: Boolean
)

@Composable
private fun Top2DGameOverviewPanel(
    uiState: ChessUiState,
    topName: String,
    topColor: PieceColor,
    bottomName: String,
    bottomColor: PieceColor,
    showcaseState: ShowcasePieceState,
    materialBalance: Int,
    modifier: Modifier = Modifier
) {
    val topIsThinking = uiState.isBotThinking && uiState.boardState.turn == topColor
    val bottomIsThinking = uiState.isBotThinking && uiState.boardState.turn == bottomColor
    val topCaptured = if (topColor == PieceColor.WHITE) uiState.boardState.capturedByWhite else uiState.boardState.capturedByBlack
    val bottomCaptured = if (bottomColor == PieceColor.WHITE) uiState.boardState.capturedByWhite else uiState.boardState.capturedByBlack

    Row(
        modifier = modifier
            .heightIn(min = 152.dp)
            .testTag("top_2d_game_overview_panel"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // RIGHT side (first child in RTL): compact stacked Opponent (ربات) & Player Name/Timer cards
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompactStackedClockCard(
                name = topName,
                color = topColor,
                isActiveTurn = uiState.boardState.turn == topColor && !uiState.boardState.status.isGameOver,
                isThinking = topIsThinking,
                timeMs = if (topColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs,
                showClock = uiState.timeControlSeconds > 0,
                advantage = if (topColor == PieceColor.WHITE) materialBalance.coerceAtLeast(0) else (-materialBalance).coerceAtLeast(0),
                capturedPieces = topCaptured,
                testTag = "top_opponent_clock_card",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            CompactStackedClockCard(
                name = bottomName,
                color = bottomColor,
                isActiveTurn = uiState.boardState.turn == bottomColor && !uiState.boardState.status.isGameOver,
                isThinking = bottomIsThinking,
                timeMs = if (bottomColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs,
                showClock = uiState.timeControlSeconds > 0,
                advantage = if (bottomColor == PieceColor.WHITE) materialBalance.coerceAtLeast(0) else (-materialBalance).coerceAtLeast(0),
                capturedPieces = bottomCaptured,
                testTag = "top_player_clock_card",
                modifier = Modifier.fillMaxWidth()
            )
        }

        // LEFT side (second child in RTL): generous towering Showcase Card for Selected or Opponent's Last Moved Piece
        SelectedPieceShowcaseCard(
            showcaseState = showcaseState,
            turnColor = uiState.boardState.turn,
            modifier = Modifier
                .weight(1.38f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun CompactStackedClockCard(
    name: String,
    color: PieceColor,
    isActiveTurn: Boolean,
    isThinking: Boolean,
    timeMs: Long,
    showClock: Boolean,
    advantage: Int,
    capturedPieces: List<PieceType>,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isLowTime = showClock && timeMs in 1..29_999L
    Surface(
        color = if (isActiveTurn) WalnutContainer else WalnutSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .border(
                width = if (isActiveTurn) 1.5.dp else 1.dp,
                color = if (isActiveTurn) AntiqueGold else WalnutOutline.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (color == PieceColor.WHITE) Color(0xFFF3E2C5) else Color(0xFF1A1512))
                        .border(
                            width = 1.2.dp,
                            color = if (isActiveTurn) AntiqueGold else WalnutOutline,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    ChessPieceIcon(
                        piece = ChessPiece(PieceType.KING, color),
                        size = 17.dp
                    )
                }

                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (isThinking) {
                    CircularProgressIndicator(
                        color = AntiqueGoldLight,
                        strokeWidth = 1.8.dp,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (showClock) {
                    Surface(
                        color = when {
                            isLowTime -> RubyContainer
                            isActiveTurn -> AntiqueGold
                            else -> WalnutElevated
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.border(
                            1.dp,
                            if (isLowTime) RubyCrimson else Color.Transparent,
                            RoundedCornerShape(8.dp)
                        )
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = formatClock(timeMs),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = when {
                                    isLowTime -> RubyCrimson
                                    isActiveTurn -> OnGoldDark
                                    else -> WarmIvoryMuted
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (isActiveTurn) "نوبت" else "آماده",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActiveTurn) AntiqueGoldLight else WarmIvoryMuted
                    )
                }

                if (advantage > 0) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "+$advantage",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = JadeEmerald
                        )
                    }
                }
            }

            if (capturedPieces.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    capturedPieces.take(6).forEach { capType ->
                        ChessPieceIcon(
                            piece = ChessPiece(capType, color.opposite),
                            size = 16.dp,
                            broken = true
                        )
                    }
                    if (capturedPieces.size > 6) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "+${capturedPieces.size - 6}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarmIvoryMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedPieceShowcaseCard(
    showcaseState: ShowcasePieceState,
    turnColor: PieceColor,
    modifier: Modifier = Modifier
) {
    val piece = showcaseState.piece
    val isActive = piece != null
    val borderColor = when {
        showcaseState.isOpponentMove -> RubyCrimson.copy(alpha = 0.85f)
        isActive -> AntiqueGold
        else -> WalnutOutline.copy(alpha = 0.6f)
    }
    val pillBg = if (showcaseState.isOpponentMove) {
        RubyContainer.copy(alpha = 0.9f)
    } else {
        AntiqueGold.copy(alpha = 0.18f)
    }
    val pillBorder = if (showcaseState.isOpponentMove) {
        RubyCrimson.copy(alpha = 0.65f)
    } else {
        AntiqueGold.copy(alpha = 0.55f)
    }
    val pillTextColor = if (showcaseState.isOpponentMove) WarmIvory else AntiqueGoldLight
    val bgBrush = when {
        piece == null -> Brush.verticalGradient(
            colors = listOf(WalnutSurface, EspressoBg.copy(alpha = 0.92f))
        )
        piece.color == PieceColor.BLACK -> Brush.radialGradient(
            colors = listOf(Color(0xFFCBB593), Color(0xFF7B654B), WalnutElevated)
        )
        else -> Brush.radialGradient(
            colors = listOf(Color(0xFF47372B), WalnutContainer, WalnutSurface)
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bgBrush)
            .border(
                width = if (isActive) 1.6.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("selected_piece_showcase_card"),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = showcaseState,
            transitionSpec = {
                (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                    scaleIn(initialScale = 0.88f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)))
                    .togetherWith(fadeOut(spring(stiffness = Spring.StiffnessMedium)))
            },
            label = "selected_piece_showcase"
        ) { state ->
            val displayPiece = state.piece
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (displayPiece != null) {
                    // Subtle top origin badge showing whether this is player's selection or opponent/bot's last move
                    Surface(
                        color = WalnutSurface.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.padding(top = 1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (displayPiece.color == PieceColor.WHITE) Color(0xFFF3E2C5)
                                        else Color(0xFF1F1916)
                                    )
                                    .border(0.8.dp, AntiqueGold.copy(alpha = 0.7f), CircleShape)
                            )
                            Text(
                                text = state.badgeLabel.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.isOpponentMove) RubyCrimson.copy(alpha = 0.95f) else WarmIvory,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("showcase_piece_origin_label")
                            )
                        }
                    }

                    // Towering full-height showcase of the carved chess figurine
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ChessPieceIcon(
                            piece = displayPiece,
                            fillBounds = true
                        )
                    }

                    Surface(
                        color = pillBg,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(
                            width = 0.9.dp,
                            color = pillBorder,
                            shape = RoundedCornerShape(50)
                        )
                    ) {
                        Text(
                            text = pieceTypeFa(displayPiece.type),
                            style = MaterialTheme.typography.titleSmall,
                            color = pillTextColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 3.dp)
                                .testTag("selected_piece_name_label")
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ChessPieceIcon(
                            piece = ChessPiece(PieceType.KNIGHT, turnColor),
                            fillBounds = true,
                            modifier = Modifier.alpha(0.22f)
                        )
                    }
                    Text(
                        text = "انتخاب مهره",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmIvoryMuted.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("selected_piece_name_label")
                    )
                }
            }
        }
    }
}

@Composable
private fun TopGameOverviewPanel(
    uiState: ChessUiState,
    topName: String,
    topColor: PieceColor,
    bottomName: String,
    bottomColor: PieceColor,
    materialBalance: Int,
    miniBoardSize: Dp = 168.dp,
    onMiniBoardClick: () -> Unit
) {
    val stackSpacing = 8.dp
    val cardHeight = (miniBoardSize - stackSpacing) / 2f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("top_game_overview_panel"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Enlarged live 2D mini-board overview (tapping toggles between 1.0x and 1.5x zoom)
        MiniBoard2DPreview(
            boardState = uiState.boardState,
            palette = uiState.activeBoardPalette,
            flipped = uiState.boardFlipped,
            selectedSquare = uiState.selectedSquare,
            onClick = onMiniBoardClick,
            modifier = Modifier.size(miniBoardSize)
        )

        // Vertically stacked Bot & Player clock cards matching the mini-board height
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(stackSpacing)
        ) {
            CompactPlayerClockCard(
                name = topName,
                color = topColor,
                isActiveTurn = uiState.boardState.turn == topColor && !uiState.boardState.status.isGameOver,
                isThinking = uiState.isBotThinking && uiState.boardState.turn == topColor,
                timeMs = if (topColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs,
                showClock = uiState.timeControlSeconds > 0,
                advantage = if (topColor == PieceColor.WHITE) materialBalance.coerceAtLeast(0) else (-materialBalance).coerceAtLeast(0),
                cardHeight = cardHeight,
                testTag = "top_opponent_clock_card",
                modifier = Modifier.fillMaxWidth()
            )

            CompactPlayerClockCard(
                name = bottomName,
                color = bottomColor,
                isActiveTurn = uiState.boardState.turn == bottomColor && !uiState.boardState.status.isGameOver,
                isThinking = uiState.isBotThinking && uiState.boardState.turn == bottomColor,
                timeMs = if (bottomColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs,
                showClock = uiState.timeControlSeconds > 0,
                advantage = if (bottomColor == PieceColor.WHITE) materialBalance.coerceAtLeast(0) else (-materialBalance).coerceAtLeast(0),
                cardHeight = cardHeight,
                testTag = "top_player_clock_card",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CompactPlayerClockCard(
    name: String,
    color: PieceColor,
    isActiveTurn: Boolean,
    timeMs: Long,
    showClock: Boolean,
    advantage: Int,
    cardHeight: Dp,
    testTag: String,
    modifier: Modifier = Modifier,
    isThinking: Boolean = false
) {
    val isLowTime = showClock && timeMs in 1..29_999L
    val isCompactCard = cardHeight < 70.dp
    Surface(
        color = if (isActiveTurn) WalnutContainer else WalnutSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(cardHeight)
            .border(
                width = if (isActiveTurn) 1.5.dp else 1.dp,
                color = if (isActiveTurn) AntiqueGold else WalnutOutline.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag(testTag)
    ) {
        if (isCompactCard) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (color == PieceColor.WHITE) Color(0xFFF3E2C5) else Color(0xFF1A1512))
                        .border(
                            width = 1.3.dp,
                            color = if (isActiveTurn) AntiqueGold else WalnutOutline,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    ChessPieceIcon(
                        piece = ChessPiece(PieceType.KING, color),
                        size = 20.dp
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = WarmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isThinking) {
                            CircularProgressIndicator(
                                color = AntiqueGoldLight,
                                strokeWidth = 1.8.dp,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    if (advantage > 0) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "+$advantage",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = JadeEmerald
                            )
                        }
                    }
                }

                if (showClock) {
                    Surface(
                        color = when {
                            isLowTime -> RubyContainer
                            isActiveTurn -> AntiqueGold
                            else -> WalnutElevated
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(
                            1.dp,
                            if (isLowTime) RubyCrimson else Color.Transparent,
                            RoundedCornerShape(10.dp)
                        )
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = formatClock(timeMs),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = when {
                                    isLowTime -> RubyCrimson
                                    isActiveTurn -> OnGoldDark
                                    else -> WarmIvoryMuted
                                },
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (isActiveTurn) "نوبت" else "آماده",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActiveTurn) AntiqueGoldLight else WarmIvoryMuted
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (color == PieceColor.WHITE) Color(0xFFF3E2C5) else Color(0xFF1A1512))
                            .border(
                                width = 1.4.dp,
                                color = if (isActiveTurn) AntiqueGold else WalnutOutline,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        ChessPieceIcon(
                            piece = ChessPiece(PieceType.KING, color),
                            size = 20.dp
                        )
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = WarmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isThinking) {
                            CircularProgressIndicator(
                                color = AntiqueGoldLight,
                                strokeWidth = 1.8.dp,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    if (advantage > 0) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "+$advantage",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = JadeEmerald
                            )
                        }
                    }
                }

                if (showClock) {
                    Surface(
                        color = when {
                            isLowTime -> RubyContainer
                            isActiveTurn -> AntiqueGold
                            else -> WalnutElevated
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isLowTime) RubyCrimson else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = formatClock(timeMs),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                textAlign = TextAlign.Center,
                                color = when {
                                    isLowTime -> RubyCrimson
                                    isActiveTurn -> OnGoldDark
                                    else -> WarmIvoryMuted
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (isActiveTurn) "نوبت شما" else "آماده",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isActiveTurn) AntiqueGoldLight else WarmIvoryMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun BotVsBotTelemetryStrip(uiState: ChessUiState) {
    val telemetry = uiState.botMatchTelemetry
    val whiteFraction = telemetry?.whiteAdvantageFraction() ?: 0.5f

    Surface(
        color = WalnutElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AntiqueGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .testTag("bot_vs_bot_telemetry_strip")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (telemetry != null) {
                    val moverText = if (telemetry.moverColor == PieceColor.WHITE) "سفید" else "سیاه"
                    val depthText = if (telemetry.fromOpeningBook) {
                        "کتاب گشایش"
                    } else {
                        "عمق ${telemetry.depthReached} • ${telemetry.elapsedMs}ms"
                    }
                    Text(
                        text = "$moverText: ${telemetry.moveNotation} ($depthText)",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        val scoreColor = when {
                            telemetry.whiteEvalCp >= 80 -> AntiqueGoldLight
                            telemetry.whiteEvalCp <= -80 -> JadeEmerald
                            else -> WarmIvoryMuted
                        }
                        Text(
                            text = "Eval ${telemetry.formattedScore()}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = scoreColor
                        )
                    }
                } else {
                    Text(
                        text = "آرنا مسابقه دو ربات آماده است",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmIvoryMuted
                    )
                    Text(
                        text = if (uiState.isBotMatchPaused) "متوقف" else "در حال اجرا",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.isBotMatchPaused) AntiqueGoldLight else JadeEmerald,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Mini White vs Black evaluation advantage bar (LTR: White left, Black right)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF1A1512))
                        .border(0.5.dp, WalnutOutline, RoundedCornerShape(50))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(whiteFraction.coerceIn(0.05f, 0.95f))
                            .background(Color(0xFFF3E2C5))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight((1f - whiteFraction).coerceIn(0.05f, 0.95f))
                            .background(Color(0xFF231D1A))
                    )
                }
            }
        }
    }
}

@Composable
private fun BotVsBotActionBar(
    uiState: ChessUiState,
    onTogglePause: () -> Unit,
    onStepMove: () -> Unit,
    onOpenLiveSettings: () -> Unit,
    onFlipBoard: () -> Unit,
    onRestartMatch: () -> Unit
) {
    Surface(
        color = WalnutSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AntiqueGold.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameControlButton(
                icon = if (uiState.isBotMatchPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                label = if (uiState.isBotMatchPaused) "ادامه" else "توقف",
                enabled = true,
                tint = if (uiState.isBotMatchPaused) JadeEmerald else AntiqueGoldLight,
                testTag = "arena_pause_resume_button",
                onClick = onTogglePause
            )

            GameControlButton(
                icon = Icons.Default.SkipNext,
                label = "یک حرکت",
                enabled = !uiState.isBotThinking,
                tint = WarmIvory,
                testTag = "arena_step_move_button",
                onClick = onStepMove
            )

            GameControlButton(
                icon = Icons.Default.Tune,
                label = "تنظیمات",
                enabled = true,
                tint = AntiqueGold,
                testTag = "arena_live_settings_button",
                onClick = onOpenLiveSettings
            )

            GameControlButton(
                icon = Icons.Default.ScreenRotationAlt,
                label = "چرخش",
                enabled = true,
                tint = WarmIvoryMuted,
                testTag = "action_flip_button",
                onClick = onFlipBoard
            )

            GameControlButton(
                icon = Icons.Default.Replay,
                label = "از نو",
                enabled = true,
                tint = JadeEmerald,
                testTag = "arena_restart_button",
                onClick = onRestartMatch
            )
        }
    }
}

@Composable
private fun GameControlButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color = WarmIvory,
    badgeCount: Int = 0,
    testTag: String,
    onClick: () -> Unit
) {
    val effectiveTint = if (enabled) tint else WarmIvoryMuted.copy(alpha = 0.35f)
    Column(
        modifier = Modifier
            .heightIn(min = 50.dp)
            .widthIn(min = 58.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = effectiveTint,
                modifier = Modifier.size(20.dp)
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .offset(x = 6.dp, y = (-5).dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(RubyCrimson),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.coerceAtMost(9).toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarmIvory
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = effectiveTint
        )
    }
}

@Composable
private fun GameOverBanner(
    status: GameStatus,
    opponentDisconnected: Boolean,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    val headline = when {
        opponentDisconnected -> stringResource(R.string.opponent_disconnected)
        status is GameStatus.Checkmate && status.winner == PieceColor.WHITE -> stringResource(R.string.checkmate_white_wins)
        status is GameStatus.Checkmate && status.winner == PieceColor.BLACK -> stringResource(R.string.checkmate_black_wins)
        status is GameStatus.Stalemate -> stringResource(R.string.stalemate_draw)
        status is GameStatus.DrawInsufficientMaterial -> stringResource(R.string.insufficient_material_draw)
        status is GameStatus.DrawFiftyMove -> stringResource(R.string.fifty_move_draw)
        status is GameStatus.DrawThreefoldRepetition -> stringResource(R.string.threefold_repetition_draw)
        status is GameStatus.DrawByAgreement -> stringResource(R.string.agreed_draw)
        status is GameStatus.Resigned && status.winner == PieceColor.BLACK -> stringResource(R.string.white_resigned)
        status is GameStatus.Resigned && status.winner == PieceColor.WHITE -> stringResource(R.string.black_resigned)
        status is GameStatus.Timeout && status.winner == PieceColor.BLACK -> stringResource(R.string.white_timeout)
        status is GameStatus.Timeout && status.winner == PieceColor.WHITE -> stringResource(R.string.black_timeout)
        else -> "پایان بازی"
    }

    Surface(
        color = WalnutContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, AntiqueGold, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.titleMedium,
                color = AntiqueGoldLight,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!opponentDisconnected) {
                    Button(
                        onClick = onRematch,
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("rematch_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = null,
                            tint = OnGoldDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.rematch_action),
                            color = OnGoldDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                OutlinedButton(
                    onClick = onExit,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("gameover_exit_button")
                ) {
                    Text(
                        text = stringResource(R.string.exit_to_lobby),
                        color = WarmIvory
                    )
                }
            }
        }
    }
}

@Composable
private fun PromotionDialog(
    promotion: PendingPromotion,
    onSelect: (PieceType) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WalnutElevated,
        title = {
            Text(
                text = stringResource(R.string.promote_pawn_title),
                color = WarmIvory,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                options.forEach { type ->
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(WalnutContainer)
                            .border(1.dp, AntiqueGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .clickable { onSelect(type) }
                            .padding(10.dp)
                            .testTag("promote_${type.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ChessPieceIcon(
                            piece = ChessPiece(type, promotion.color),
                            size = 44.dp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = pieceTypeFa(type),
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmIvory
                        )
                    }
                }
            }
        },
        confirmButton = {}
    )
}

private fun formatClock(timeMs: Long): String {
    val totalSeconds = ((timeMs + 999L) / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
