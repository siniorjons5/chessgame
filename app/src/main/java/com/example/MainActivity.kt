package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.PreloadActive25DPieceSetEffect
import com.example.ui.components.PreloadActivePieceSetEffect
import com.example.ui.screens.BotSetupScreen
import com.example.ui.screens.BotVsBotSetupScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HostWifiScreen
import com.example.ui.screens.JoinWifiScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalPieceAppearance
import com.example.ui.theme.WifiChessTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.ChessViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            WifiChessApp()
        }
    }
}

@Composable
fun WifiChessApp(
    viewModel: ChessViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    PreloadActivePieceSetEffect(
        whiteSetId = uiState.whitePieceSetId,
        blackSetId = uiState.blackPieceSetId,
        whiteColorCol = uiState.whitePieceColorCol,
        blackColorCol = uiState.blackPieceColorCol,
        whiteCustomArgb = uiState.whitePieceCustomArgb,
        blackCustomArgb = uiState.blackPieceCustomArgb
    )
    PreloadActive25DPieceSetEffect(
        whiteSetId = uiState.whitePieceSet25DId,
        blackSetId = uiState.blackPieceSet25DId
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalPieceAppearance provides uiState.pieceAppearance
    ) {
        WifiChessTheme {
            when (uiState.screen) {
                AppScreen.LOBBY -> LobbyScreen(
                    uiState = uiState,
                    onUpdateName = viewModel::updatePlayerName,
                    onSelectBoardTheme = viewModel::selectBoardTheme,
                    onOpenSettings = viewModel::openSettingsScreen,
                    onRefreshNetwork = viewModel::refreshNetworkStatus,
                    onBotSetupClick = viewModel::openBotSetupScreen,
                    onBotVsBotClick = viewModel::openBotVsBotSetupScreen,
                    onHostWifiClick = viewModel::openHostWifiScreen,
                    onJoinWifiClick = viewModel::openJoinWifiScreen,
                    onLocalPassPlayClick = viewModel::startLocalPassAndPlay
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    uiState = uiState,
                    onUpdateName = viewModel::updatePlayerName,
                    onSelectPieceSet = viewModel::selectPieceSet,
                    onSelectWhitePieceSet = viewModel::selectWhitePieceSet,
                    onSelectBlackPieceSet = viewModel::selectBlackPieceSet,
                    onSelectPieceSet25D = viewModel::selectPieceSet25D,
                    onSelectWhitePieceSet25D = viewModel::selectWhitePieceSet25D,
                    onSelectBlackPieceSet25D = viewModel::selectBlackPieceSet25D,
                    onUpdatePieceScale = viewModel::updatePieceScale,
                    onUpdateWhiteCustomColor = viewModel::updateWhiteCustomColor,
                    onUpdateBlackCustomColor = viewModel::updateBlackCustomColor,
                    onSelectBoardTheme = viewModel::selectBoardTheme,
                    onToggleSound = viewModel::toggleSound,
                    onToggleThreatHighlights = viewModel::toggleThreatHighlights,
                    onToggleTransparentOccluding = viewModel::toggleTransparentOccludingPieces,
                    onBack = viewModel::navigateBackToLobby
                )

                AppScreen.HOST_WIFI -> HostWifiScreen(
                    uiState = uiState,
                    onSelectColor = viewModel::updateColorPreference,
                    onSelectTime = viewModel::updateTimeControl,
                    onStartHosting = viewModel::startHostingRoom,
                    onCancelHosting = viewModel::cancelHosting,
                    onBack = viewModel::navigateBackToLobby
                )

                AppScreen.JOIN_WIFI -> JoinWifiScreen(
                    uiState = uiState,
                    onRescan = viewModel::rescanRooms,
                    onJoinRoom = viewModel::connectToDiscoveredRoom,
                    onConnectManually = viewModel::connectManually,
                    onBack = viewModel::navigateBackToLobby
                )

                AppScreen.BOT_SETUP -> BotSetupScreen(
                    uiState = uiState,
                    onSelectEngine = viewModel::selectEngineId,
                    onSelectDifficultyMode = viewModel::selectBotDifficultyMode,
                    onSelectFixedTier = viewModel::selectFixedBotTier,
                    onSelectResourceProfile = viewModel::selectEngineResourceProfile,
                    onSelectColor = viewModel::updateColorPreference,
                    onSelectTime = viewModel::updateTimeControl,
                    onStartBotGame = viewModel::startBotGame,
                    onBack = viewModel::navigateBackToLobby
                )

                AppScreen.BOT_VS_BOT_SETUP -> BotVsBotSetupScreen(
                    uiState = uiState,
                    onUpdateWhiteConfig = viewModel::updateWhiteBotConfig,
                    onUpdateBlackConfig = viewModel::updateBlackBotConfig,
                    onSwapConfigs = viewModel::swapArenaBotConfigs,
                    onApplyPreset = viewModel::applyArenaPreset,
                    onUpdatePacingMs = viewModel::updateBotMatchPacingMs,
                    onSelectTimeControl = viewModel::updateTimeControl,
                    onStartMatch = viewModel::startBotVsBotMatch,
                    onBack = viewModel::navigateBackToLobby
                )

                AppScreen.GAME -> GameScreen(
                    uiState = uiState,
                    onSquareTapped = viewModel::onSquareTapped,
                    onPromotionSelected = viewModel::onPromotionSelected,
                    onCancelPromotion = viewModel::cancelPromotion,
                    onUndo = viewModel::requestUndo,
                    onOfferDraw = viewModel::offerDraw,
                    onResign = viewModel::resignGame,
                    onFlipBoard = viewModel::flipBoard,
                    onSelectBoardTheme = viewModel::selectBoardTheme,
                    onSelectPieceSet = viewModel::selectPieceSet,
                    onSelectWhitePieceSet = viewModel::selectWhitePieceSet,
                    onSelectBlackPieceSet = viewModel::selectBlackPieceSet,
                    onSelectPieceSet25D = viewModel::selectPieceSet25D,
                    onSelectWhitePieceSet25D = viewModel::selectWhitePieceSet25D,
                    onSelectBlackPieceSet25D = viewModel::selectBlackPieceSet25D,
                    onUpdatePieceScale = viewModel::updatePieceScale,
                    onUpdateWhiteCustomColor = viewModel::updateWhiteCustomColor,
                    onUpdateBlackCustomColor = viewModel::updateBlackCustomColor,
                    onToggleSound = viewModel::toggleSound,
                    onToggleThreatHighlights = viewModel::toggleThreatHighlights,
                    onToggleTransparentOccluding = viewModel::toggleTransparentOccludingPieces,
                    onRematch = viewModel::requestRematch,
                    onRespondOffer = viewModel::respondToIncomingOffer,
                    onSendChatMessage = viewModel::sendChatMessage,
                    onSendSticker = viewModel::sendSticker,
                    onMarkChatRead = viewModel::markChatRead,
                    onToggleBotVsBotPause = viewModel::toggleBotVsBotPause,
                    onStepBotVsBotMove = viewModel::stepBotVsBotSingleMove,
                    onUpdateArenaWhiteConfig = viewModel::updateWhiteBotConfig,
                    onUpdateArenaBlackConfig = viewModel::updateBlackBotConfig,
                    onSwapArenaConfigs = viewModel::swapArenaBotConfigs,
                    onUpdateArenaPacingMs = viewModel::updateBotMatchPacingMs,
                    onExitToLobby = viewModel::navigateBackToLobby
                )
            }
        }
    }
}
