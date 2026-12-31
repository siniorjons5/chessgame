package com.example.viewmodel

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ChessSoundPlayer
import com.example.bot.adaptive.AdaptiveMoveResponsePolicy
import com.example.bot.adaptive.BotDifficultyMode
import com.example.bot.adaptive.MoveQualityAssessment
import com.example.bot.adaptive.MoveQualityEvaluator
import com.example.bot.arena.ArenaBotConfig
import com.example.bot.arena.ArenaMatchPreset
import com.example.bot.arena.BotArenaPolicy
import com.example.bot.arena.BotVsBotTelemetry
import com.example.bot.core.BotEngineId
import com.example.bot.core.BotEngineRegistry
import com.example.bot.core.BotMoveRequest
import com.example.bot.core.EngineResourceProfile
import com.example.chess.BoardState
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.ChessSticker
import com.example.chess.ChessStickers
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.data.local.BotGameRecordEntity
import com.example.data.local.ChessLocalDatabase
import com.example.data.local.ChessLocalRepository
import com.example.data.local.PendingMoveLog
import com.example.network.DiscoveredRoom
import com.example.network.WifiChessManager
import com.example.network.WifiConnectionState
import com.example.network.WifiMessage
import com.example.network.WifiNetworkUtils
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.BoardThemes
import com.example.ui.theme.ChessPieceSets
import com.example.ui.theme.PieceAppearanceConfig
import com.example.ui.theme.PieceSets25D
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppScreen {
    LOBBY,
    HOST_WIFI,
    JOIN_WIFI,
    BOT_SETUP,
    BOT_VS_BOT_SETUP,
    SETTINGS,
    GAME
}

enum class GameMode {
    WIFI_HOST,
    WIFI_GUEST,
    LOCAL_PASS_AND_PLAY,
    VS_BOT,
    BOT_VS_BOT
}

enum class ColorPreference {
    WHITE,
    BLACK,
    RANDOM
}

data class PendingPromotion(
    val from: Square,
    val to: Square,
    val color: PieceColor
)

enum class IncomingOffer {
    DRAW,
    UNDO,
    REMATCH
}

data class ChatMessageItem(
    val id: Long,
    val senderName: String,
    val isFromMe: Boolean,
    val text: String? = null,
    val sticker: ChessSticker? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class QuickChatBubble(
    val senderName: String,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class StickerOverlay(
    val senderName: String,
    val sticker: ChessSticker,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ChessUiState(
    val screen: AppScreen = AppScreen.LOBBY,
    val playerName: String = defaultDeviceDisplayName(),
    val opponentName: String = "حریف",
    val colorPreference: ColorPreference = ColorPreference.WHITE,
    val timeControlSeconds: Int = 600,
    val gameMode: GameMode = GameMode.LOCAL_PASS_AND_PLAY,
    val localPlayerColor: PieceColor = PieceColor.WHITE,
    val boardFlipped: Boolean = false,
    val boardThemeIndex: Int = 0,
    val pieceSetId: String = ChessPieceSets.CLASSIC_ID,
    val whitePieceSetId: String = pieceSetId,
    val blackPieceSetId: String = pieceSetId,
    val whitePieceColorCol: Int = ChessPieceSets.DEFAULT_WHITE_COLOR_COL,
    val blackPieceColorCol: Int = ChessPieceSets.DEFAULT_BLACK_COLOR_COL,
    val pieceScaleFactor: Float = ChessPieceSets.DEFAULT_PIECE_SCALE,
    val whitePieceCustomArgb: Long = 0L,
    val blackPieceCustomArgb: Long = 0L,
    val pieceSet25DId: String = PieceSets25D.DEFAULT_ID,
    val whitePieceSet25DId: String = pieceSet25DId,
    val blackPieceSet25DId: String = pieceSet25DId,
    val soundEnabled: Boolean = true,
    val showThreatHighlights: Boolean = true,
    val transparentOccludingPieces: Boolean = true,
    val canUndoLastPlayerMove: Boolean = false,
    val boardState: BoardState = ChessEngine.initialState(),
    val selectedSquare: Square? = null,
    val legalMovesForSelected: List<ChessMove> = emptyList(),
    val pendingPromotion: PendingPromotion? = null,
    val whiteTimeMs: Long = 600_000L,
    val blackTimeMs: Long = 600_000L,
    val connectionState: WifiConnectionState = WifiConnectionState.Idle,
    val discoveredRooms: List<DiscoveredRoom> = emptyList(),
    val localIpAddress: String? = null,
    val isLocalNetworkAvailable: Boolean = true,
    val incomingOffer: IncomingOffer? = null,
    val statusToast: String? = null,
    val chatMessages: List<ChatMessageItem> = emptyList(),
    val unreadChatCount: Int = 0,
    val latestChat: QuickChatBubble? = null,
    val latestSticker: StickerOverlay? = null,
    val opponentDisconnected: Boolean = false,
    val waitingForOfferResponse: Boolean = false,
    // Bot & Room Profile State
    val selectedEngineId: BotEngineId = BotEngineId.KOTLIN_CUSTOM,
    val botDifficultyMode: BotDifficultyMode = BotDifficultyMode.ADAPTIVE,
    val fixedBotTier: Int = 5,
    val engineResourceProfile: EngineResourceProfile = EngineResourceProfile.EFFICIENT_STRENGTH,
    val currentBotTier: Int = AdaptiveMoveResponsePolicy.DEFAULT_OPENING_TIER,
    val isBotThinking: Boolean = false,
    val lastMoveAssessment: MoveQualityAssessment? = null,
    val playerElo: Int = 1200,
    val botWins: Int = 0,
    val botDraws: Int = 0,
    val botLosses: Int = 0,
    val averageMoveQuality: Float = 0f,
    val recentBotGames: List<BotGameRecordEntity> = emptyList(),
    // Bot vs Bot Arena State
    val whiteBotConfig: ArenaBotConfig = BotArenaPolicy.defaultWhiteConfig(),
    val blackBotConfig: ArenaBotConfig = BotArenaPolicy.defaultBlackConfig(),
    val botMatchPacingMs: Long = 500L,
    val isBotMatchPaused: Boolean = false,
    val botMatchTelemetry: BotVsBotTelemetry? = null,
    val arenaWhiteName: String = BotArenaPolicy.defaultWhiteConfig().displayLabel(),
    val arenaBlackName: String = BotArenaPolicy.defaultBlackConfig().displayLabel()
) {
    val activeBoardPalette: BoardPalette
        get() = BoardThemes[boardThemeIndex.coerceIn(0, BoardThemes.lastIndex)]

    val pieceAppearance: PieceAppearanceConfig
        get() {
            val normWhiteSet = ChessPieceSets.normalizeSetId(whitePieceSetId)
            val normBlackSet = ChessPieceSets.normalizeSetId(blackPieceSetId)
            val normWhite25D = PieceSets25D.normalizeId(whitePieceSet25DId)
            val normBlack25D = PieceSets25D.normalizeId(blackPieceSet25DId)
            return PieceAppearanceConfig(
                setId = normWhiteSet,
                whiteSetId = normWhiteSet,
                blackSetId = normBlackSet,
                whiteColorCol = whitePieceColorCol.coerceIn(0, 5),
                blackColorCol = blackPieceColorCol.coerceIn(0, 5),
                pieceScaleFactor = pieceScaleFactor.coerceIn(
                    ChessPieceSets.MIN_PIECE_SCALE,
                    ChessPieceSets.MAX_PIECE_SCALE
                ),
                whiteCustomArgb = whitePieceCustomArgb,
                blackCustomArgb = blackPieceCustomArgb,
                pieceSet25DId = normWhite25D,
                whitePieceSet25DId = normWhite25D,
                blackPieceSet25DId = normBlack25D
            )
        }

    val isWifiGame: Boolean
        get() = gameMode == GameMode.WIFI_HOST || gameMode == GameMode.WIFI_GUEST

    val isBotGame: Boolean
        get() = gameMode == GameMode.VS_BOT

    val isBotVsBotGame: Boolean
        get() = gameMode == GameMode.BOT_VS_BOT

    val canLocalPlayerMoveNow: Boolean
        get() = !boardState.status.isGameOver &&
            !opponentDisconnected &&
            !isBotThinking &&
            !isBotVsBotGame &&
            (gameMode == GameMode.LOCAL_PASS_AND_PLAY || boardState.turn == localPlayerColor)

    val threatenedSquares: Set<Square>
        get() {
            if (!showThreatHighlights || boardState.status.isGameOver) return emptySet()
            val watchedColor = if (isWifiGame || isBotGame) localPlayerColor else boardState.turn
            return ChessEngine.threatenedSquares(boardState, watchedColor)
        }
}

private fun defaultDeviceDisplayName(): String {
    val model = Build.MODEL?.trim().orEmpty()
    return if (model.isNotEmpty() && model.length <= 16) model else "بازیکن"
}

class ChessViewModel(application: Application) : AndroidViewModel(application) {

    private val uiPrefs = application.applicationContext.getSharedPreferences("chess_ui_prefs", android.content.Context.MODE_PRIVATE)
    private val wifiManager = WifiChessManager(application.applicationContext)
    private val soundPlayer = ChessSoundPlayer()
    private val engineRegistry = BotEngineRegistry.createForAndroid(application.applicationContext)
    private val localRepository: ChessLocalRepository by lazy {
        val db = ChessLocalDatabase.getInstance(application.applicationContext)
        ChessLocalRepository(db.playerProfileDao(), db.botGameHistoryDao())
    }

    private val initialWhiteArena = BotArenaPolicy.defaultWhiteConfig()
    private val initialBlackArena = BotArenaPolicy.defaultBlackConfig()

    private val initialShared25DSetId = PieceSets25D.normalizeId(
        uiPrefs.getString(KEY_PIECE_SET_25D, PieceSets25D.DEFAULT_ID) ?: PieceSets25D.DEFAULT_ID
    )
    private val initialWhite25DSetId = PieceSets25D.normalizeId(
        uiPrefs.getString(KEY_WHITE_PIECE_SET_25D, initialShared25DSetId) ?: initialShared25DSetId
    )
    private val initialBlack25DSetId = PieceSets25D.normalizeId(
        uiPrefs.getString(KEY_BLACK_PIECE_SET_25D, initialShared25DSetId) ?: initialShared25DSetId
    )
    private val initialWhiteSetId = uiPrefs.getString(KEY_WHITE_PIECE_SET, null)
        ?.let { ChessPieceSets.normalizeSetId(it) } ?: ChessPieceSets.CLASSIC_ID
    private val initialBlackSetId = uiPrefs.getString(KEY_BLACK_PIECE_SET, null)
        ?.let { ChessPieceSets.normalizeSetId(it) } ?: ChessPieceSets.CLASSIC_ID

    private val _uiState = MutableStateFlow(
        ChessUiState(
            whiteBotConfig = initialWhiteArena,
            blackBotConfig = initialBlackArena,
            arenaWhiteName = initialWhiteArena.displayLabel(),
            arenaBlackName = initialBlackArena.displayLabel(),
            transparentOccludingPieces = uiPrefs.getBoolean(KEY_TRANSPARENT_OCCLUDING, true),
            pieceSetId = initialWhiteSetId,
            whitePieceSetId = initialWhiteSetId,
            blackPieceSetId = initialBlackSetId,
            pieceSet25DId = initialWhite25DSetId,
            whitePieceSet25DId = initialWhite25DSetId,
            blackPieceSet25DId = initialBlack25DSetId
        )
    )
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    private var clockJob: Job? = null
    private var botThinkingJob: Job? = null
    private var chatDismissJob: Job? = null
    private var stickerDismissJob: Job? = null
    private var toastDismissJob: Job? = null
    private var persistAppearanceJob: Job? = null
    private var nextChatId = 1L

    private val currentBotMoveLogs = mutableListOf<PendingMoveLog>()
    private var currentBotGameRecorded = false

    init {
        refreshNetworkStatus()
        initializeLocalPersistence()

        viewModelScope.launch {
            wifiManager.connectionState.collect { connState ->
                _uiState.update { it.copy(connectionState = connState) }
                if (connState is WifiConnectionState.Connected && !connState.isHost) {
                    wifiManager.sendMessage(
                        WifiMessage.Hello(playerName = _uiState.value.playerName.ifBlank { "مهمان" })
                    )
                }
            }
        }

        viewModelScope.launch {
            wifiManager.discoveredRooms.collect { rooms ->
                _uiState.update { it.copy(discoveredRooms = rooms) }
            }
        }

        viewModelScope.launch {
            wifiManager.incomingMessages.collect { msg ->
                handleIncomingWifiMessage(msg)
            }
        }

        viewModelScope.launch {
            wifiManager.disconnectedEvents.collect { reason ->
                if (_uiState.value.screen == AppScreen.GAME && _uiState.value.isWifiGame) {
                    stopClock()
                    _uiState.update {
                        it.copy(
                            opponentDisconnected = true,
                            incomingOffer = null,
                            waitingForOfferResponse = false
                        )
                    }
                    showToast(reason)
                }
            }
        }
    }

    private fun initializeLocalPersistence() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { localRepository.ensureInitialProfile(defaultDeviceDisplayName()) }
        }
        viewModelScope.launch {
            localRepository.profileFlow.collect { profile ->
                val engineId = engineRegistry.resolveEngineByIdName(profile.preferredEngineId).engine.engineId
                val botMode = runCatching { BotDifficultyMode.valueOf(profile.preferredBotMode) }
                    .getOrDefault(BotDifficultyMode.ADAPTIVE)
                val resProfile = runCatching { EngineResourceProfile.valueOf(profile.preferredResourceProfile) }
                    .getOrDefault(EngineResourceProfile.EFFICIENT_STRENGTH)

                val profileSetId = ChessPieceSets.normalizeSetId(profile.preferredPieceSetId)
                val resolvedWhiteSet = uiPrefs.getString(KEY_WHITE_PIECE_SET, null)
                    ?.let { ChessPieceSets.normalizeSetId(it) } ?: profileSetId
                val resolvedBlackSet = uiPrefs.getString(KEY_BLACK_PIECE_SET, null)
                    ?.let { ChessPieceSets.normalizeSetId(it) } ?: profileSetId

                _uiState.update {
                    it.copy(
                        playerName = profile.playerName,
                        playerElo = profile.estimatedElo,
                        botWins = profile.wins,
                        botDraws = profile.draws,
                        botLosses = profile.losses,
                        averageMoveQuality = profile.averageMoveQuality,
                        selectedEngineId = engineId,
                        botDifficultyMode = botMode,
                        fixedBotTier = profile.preferredFixedTier.coerceIn(1, 10),
                        engineResourceProfile = resProfile,
                        boardThemeIndex = profile.preferredBoardTheme.coerceIn(0, BoardThemes.lastIndex),
                        pieceSetId = resolvedWhiteSet,
                        whitePieceSetId = resolvedWhiteSet,
                        blackPieceSetId = resolvedBlackSet,
                        whitePieceColorCol = profile.preferredWhitePieceColor.coerceIn(0, 5),
                        blackPieceColorCol = profile.preferredBlackPieceColor.coerceIn(0, 5),
                        pieceScaleFactor = profile.preferredPieceScale.coerceIn(
                            ChessPieceSets.MIN_PIECE_SCALE,
                            ChessPieceSets.MAX_PIECE_SCALE
                        ),
                        whitePieceCustomArgb = profile.preferredWhitePieceArgb,
                        blackPieceCustomArgb = profile.preferredBlackPieceArgb,
                        soundEnabled = profile.soundEnabled,
                        showThreatHighlights = profile.showThreatHighlights
                    )
                }
            }
        }
        viewModelScope.launch {
            localRepository.recentGamesFlow.collect { games ->
                _uiState.update { it.copy(recentBotGames = games) }
            }
        }
    }

    fun refreshNetworkStatus() {
        val ctx = getApplication<Application>().applicationContext
        val ip = WifiNetworkUtils.getLocalWifiIpAddress()
        val available = WifiNetworkUtils.isLocalNetworkAvailable(ctx)
        _uiState.update {
            it.copy(
                localIpAddress = ip,
                isLocalNetworkAvailable = available
            )
        }
    }

    fun updatePlayerName(name: String) {
        val trimmed = name.take(20)
        _uiState.update { it.copy(playerName = trimmed) }
        persistProfile { it.copy(playerName = trimmed) }
    }

    fun updateColorPreference(pref: ColorPreference) {
        _uiState.update { it.copy(colorPreference = pref) }
    }

    fun updateTimeControl(seconds: Int) {
        _uiState.update { it.copy(timeControlSeconds = seconds) }
    }

    fun selectEngineId(engineId: BotEngineId) {
        val resolved = engineRegistry.resolveEngine(engineId)
        val effectiveId = resolved.engine.engineId
        if (resolved.fellBackToDefault) {
            showToast("موتور انتخابی در دسترس نیست؛ موتور اختصاصی Kotlin فعال شد")
        }
        _uiState.update { it.copy(selectedEngineId = effectiveId) }
        persistProfile { it.copy(preferredEngineId = effectiveId.name) }
    }

    fun selectBotDifficultyMode(mode: BotDifficultyMode) {
        _uiState.update { it.copy(botDifficultyMode = mode) }
        persistProfile { it.copy(preferredBotMode = mode.name) }
    }

    fun selectFixedBotTier(tier: Int) {
        val clamped = tier.coerceIn(1, 10)
        _uiState.update { it.copy(fixedBotTier = clamped) }
        persistProfile { it.copy(preferredFixedTier = clamped) }
    }

    fun selectEngineResourceProfile(profile: EngineResourceProfile) {
        _uiState.update { it.copy(engineResourceProfile = profile) }
        persistProfile { it.copy(preferredResourceProfile = profile.name) }
    }

    fun cycleBoardTheme() {
        val next = (_uiState.value.boardThemeIndex + 1) % BoardThemes.size
        selectBoardTheme(next)
    }

    fun selectBoardTheme(index: Int) {
        val clamped = index.coerceIn(0, BoardThemes.lastIndex)
        _uiState.update { it.copy(boardThemeIndex = clamped) }
        persistProfile { it.copy(preferredBoardTheme = clamped) }
    }

    fun selectPieceSet(setId: String) {
        val normalized = ChessPieceSets.normalizeSetId(setId)
        uiPrefs.edit()
            .putString(KEY_WHITE_PIECE_SET, normalized)
            .putString(KEY_BLACK_PIECE_SET, normalized)
            .apply()
        _uiState.update {
            it.copy(
                pieceSetId = normalized,
                whitePieceSetId = normalized,
                blackPieceSetId = normalized
            )
        }
        persistProfile { it.copy(preferredPieceSetId = normalized) }
    }

    fun selectWhitePieceSet(setId: String) {
        val normalized = ChessPieceSets.normalizeSetId(setId)
        val preservedBlack = ChessPieceSets.normalizeSetId(_uiState.value.blackPieceSetId)
        uiPrefs.edit()
            .putString(KEY_WHITE_PIECE_SET, normalized)
            .putString(KEY_BLACK_PIECE_SET, preservedBlack)
            .apply()
        _uiState.update {
            it.copy(
                pieceSetId = normalized,
                whitePieceSetId = normalized
            )
        }
        persistProfile { it.copy(preferredPieceSetId = normalized) }
    }

    fun selectBlackPieceSet(setId: String) {
        val normalized = ChessPieceSets.normalizeSetId(setId)
        val preservedWhite = ChessPieceSets.normalizeSetId(_uiState.value.whitePieceSetId)
        uiPrefs.edit()
            .putString(KEY_WHITE_PIECE_SET, preservedWhite)
            .putString(KEY_BLACK_PIECE_SET, normalized)
            .apply()
        _uiState.update {
            it.copy(blackPieceSetId = normalized)
        }
    }

    fun selectPieceSet25D(setId: String) {
        val normalized = PieceSets25D.normalizeId(setId)
        uiPrefs.edit()
            .putString(KEY_PIECE_SET_25D, normalized)
            .putString(KEY_WHITE_PIECE_SET_25D, normalized)
            .putString(KEY_BLACK_PIECE_SET_25D, normalized)
            .putString(KEY_WHITE_PIECE_SET, ChessPieceSets.CLASSIC_ID)
            .putString(KEY_BLACK_PIECE_SET, ChessPieceSets.CLASSIC_ID)
            .apply()
        _uiState.update {
            it.copy(
                pieceSet25DId = normalized,
                whitePieceSet25DId = normalized,
                blackPieceSet25DId = normalized,
                // Switch away from any 2D override so the selected 2.5D set appears immediately on 2.5D boards
                pieceSetId = ChessPieceSets.CLASSIC_ID,
                whitePieceSetId = ChessPieceSets.CLASSIC_ID,
                blackPieceSetId = ChessPieceSets.CLASSIC_ID
            )
        }
        persistProfile { it.copy(preferredPieceSetId = ChessPieceSets.CLASSIC_ID) }
    }

    fun selectWhitePieceSet25D(setId: String) {
        val normalized = PieceSets25D.normalizeId(setId)
        val preservedBlack25D = PieceSets25D.normalizeId(_uiState.value.blackPieceSet25DId)
        val preservedBlackSet = ChessPieceSets.normalizeSetId(_uiState.value.blackPieceSetId)
        uiPrefs.edit()
            .putString(KEY_PIECE_SET_25D, normalized)
            .putString(KEY_WHITE_PIECE_SET_25D, normalized)
            .putString(KEY_BLACK_PIECE_SET_25D, preservedBlack25D)
            .putString(KEY_WHITE_PIECE_SET, ChessPieceSets.CLASSIC_ID)
            .putString(KEY_BLACK_PIECE_SET, preservedBlackSet)
            .apply()
        _uiState.update {
            it.copy(
                pieceSet25DId = normalized,
                whitePieceSet25DId = normalized,
                pieceSetId = ChessPieceSets.CLASSIC_ID,
                whitePieceSetId = ChessPieceSets.CLASSIC_ID
            )
        }
        persistProfile { it.copy(preferredPieceSetId = ChessPieceSets.CLASSIC_ID) }
    }

    fun selectBlackPieceSet25D(setId: String) {
        val normalized = PieceSets25D.normalizeId(setId)
        val preservedWhite25D = PieceSets25D.normalizeId(_uiState.value.whitePieceSet25DId)
        val preservedWhiteSet = ChessPieceSets.normalizeSetId(_uiState.value.whitePieceSetId)
        uiPrefs.edit()
            .putString(KEY_WHITE_PIECE_SET_25D, preservedWhite25D)
            .putString(KEY_BLACK_PIECE_SET_25D, normalized)
            .putString(KEY_WHITE_PIECE_SET, preservedWhiteSet)
            .putString(KEY_BLACK_PIECE_SET, ChessPieceSets.CLASSIC_ID)
            .apply()
        _uiState.update {
            it.copy(
                blackPieceSet25DId = normalized,
                blackPieceSetId = ChessPieceSets.CLASSIC_ID
            )
        }
    }

    fun selectWhitePieceColor(colIndex: Int) {
        val clamped = colIndex.coerceIn(0, 5)
        val current = _uiState.value
        val newBlack = if (clamped == current.blackPieceColorCol) current.whitePieceColorCol else current.blackPieceColorCol
        _uiState.update {
            it.copy(
                whitePieceColorCol = clamped,
                blackPieceColorCol = newBlack
            )
        }
        persistProfile {
            it.copy(
                preferredWhitePieceColor = clamped,
                preferredBlackPieceColor = newBlack
            )
        }
    }

    fun selectBlackPieceColor(colIndex: Int) {
        val clamped = colIndex.coerceIn(0, 5)
        val current = _uiState.value
        val newWhite = if (clamped == current.whitePieceColorCol) current.blackPieceColorCol else current.whitePieceColorCol
        _uiState.update {
            it.copy(
                whitePieceColorCol = newWhite,
                blackPieceColorCol = clamped
            )
        }
        persistProfile {
            it.copy(
                preferredWhitePieceColor = newWhite,
                preferredBlackPieceColor = clamped
            )
        }
    }

    fun updatePieceScale(scale: Float) {
        val clamped = scale.coerceIn(ChessPieceSets.MIN_PIECE_SCALE, ChessPieceSets.MAX_PIECE_SCALE)
        _uiState.update { it.copy(pieceScaleFactor = clamped) }
        scheduleAppearancePersistence()
    }

    fun updateWhiteCustomColor(argb: Long) {
        _uiState.update { it.copy(whitePieceCustomArgb = argb) }
        scheduleAppearancePersistence()
    }

    fun updateBlackCustomColor(argb: Long) {
        _uiState.update { it.copy(blackPieceCustomArgb = argb) }
        scheduleAppearancePersistence()
    }

    private fun scheduleAppearancePersistence() {
        persistAppearanceJob?.cancel()
        persistAppearanceJob = viewModelScope.launch(Dispatchers.IO) {
            delay(150L)
            val snapshot = _uiState.value
            runCatching {
                localRepository.updateProfile {
                    it.copy(
                        preferredPieceScale = snapshot.pieceScaleFactor,
                        preferredWhitePieceArgb = snapshot.whitePieceCustomArgb,
                        preferredBlackPieceArgb = snapshot.blackPieceCustomArgb
                    )
                }
            }
        }
    }

    fun openSettingsScreen() {
        _uiState.update { it.copy(screen = AppScreen.SETTINGS) }
    }

    fun toggleSound() {
        val nextEnabled = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = nextEnabled) }
        persistProfile { it.copy(soundEnabled = nextEnabled) }
        if (nextEnabled) soundPlayer.playMove()
        showToast(if (nextEnabled) "صدای حرکات فعال شد" else "صدای حرکات قطع شد")
    }

    fun toggleThreatHighlights() {
        val nextEnabled = !_uiState.value.showThreatHighlights
        _uiState.update { it.copy(showThreatHighlights = nextEnabled) }
        persistProfile { it.copy(showThreatHighlights = nextEnabled) }
        showToast(if (nextEnabled) "نمایش مهره‌های در خطر فعال شد" else "نمایش مهره‌های در خطر خاموش شد")
    }

    fun toggleTransparentOccludingPieces() {
        val nextEnabled = !_uiState.value.transparentOccludingPieces
        uiPrefs.edit().putBoolean(KEY_TRANSPARENT_OCCLUDING, nextEnabled).apply()
        _uiState.update { it.copy(transparentOccludingPieces = nextEnabled) }
        showToast(if (nextEnabled) "شفاف‌سازی مهره جلویی فعال شد" else "شفاف‌سازی مهره جلویی خاموش شد")
    }

    fun openHostWifiScreen() {
        cancelBotThinking()
        refreshNetworkStatus()
        wifiManager.stopAll(emitDisconnect = false)
        _uiState.update { it.copy(screen = AppScreen.HOST_WIFI, opponentDisconnected = false) }
    }

    fun startHostingRoom() {
        refreshNetworkStatus()
        val state = _uiState.value
        val hostName = state.playerName.ifBlank { "میزبان" }
        wifiManager.startHosting(hostName = hostName, timeControlSeconds = state.timeControlSeconds)
    }

    fun cancelHosting() {
        wifiManager.stopAll(emitDisconnect = false)
    }

    fun openJoinWifiScreen() {
        cancelBotThinking()
        refreshNetworkStatus()
        _uiState.update { it.copy(screen = AppScreen.JOIN_WIFI, opponentDisconnected = false) }
        wifiManager.startDiscovery()
    }

    fun openBotSetupScreen() {
        cancelBotThinking()
        wifiManager.stopAll(emitDisconnect = false)
        _uiState.update {
            it.copy(
                screen = AppScreen.BOT_SETUP,
                opponentDisconnected = false,
                isBotMatchPaused = false
            )
        }
    }

    fun openBotVsBotSetupScreen() {
        cancelBotThinking()
        stopClock()
        wifiManager.stopAll(emitDisconnect = false)
        _uiState.update {
            it.copy(
                screen = AppScreen.BOT_VS_BOT_SETUP,
                opponentDisconnected = false,
                isBotMatchPaused = false,
                arenaWhiteName = it.whiteBotConfig.displayLabel(),
                arenaBlackName = it.blackBotConfig.displayLabel()
            )
        }
    }

    fun updateWhiteBotConfig(transform: (ArenaBotConfig) -> ArenaBotConfig) {
        val current = _uiState.value
        val updated = transform(current.whiteBotConfig).clamped()
        _uiState.update {
            it.copy(
                whiteBotConfig = updated,
                arenaWhiteName = updated.displayLabel()
            )
        }
    }

    fun updateBlackBotConfig(transform: (ArenaBotConfig) -> ArenaBotConfig) {
        val current = _uiState.value
        val updated = transform(current.blackBotConfig).clamped()
        _uiState.update {
            it.copy(
                blackBotConfig = updated,
                arenaBlackName = updated.displayLabel()
            )
        }
    }

    fun swapArenaBotConfigs() {
        _uiState.update { state ->
            val newWhite = state.blackBotConfig
            val newBlack = state.whiteBotConfig
            state.copy(
                whiteBotConfig = newWhite,
                blackBotConfig = newBlack,
                arenaWhiteName = newWhite.displayLabel(),
                arenaBlackName = newBlack.displayLabel()
            )
        }
        showToast("تنظیمات ربات سفید و سیاه جابه‌جا شد")
    }

    fun applyArenaPreset(preset: ArenaMatchPreset) {
        val (whiteCfg, blackCfg) = BotArenaPolicy.applyPreset(preset)
        _uiState.update {
            it.copy(
                whiteBotConfig = whiteCfg,
                blackBotConfig = blackCfg,
                arenaWhiteName = whiteCfg.displayLabel(),
                arenaBlackName = blackCfg.displayLabel()
            )
        }
        showToast("پیش‌تنظیم «${preset.titleFa}» اعمال شد")
    }

    fun updateBotMatchPacingMs(ms: Long) {
        _uiState.update { it.copy(botMatchPacingMs = ms.coerceIn(100L, 3000L)) }
    }

    fun startBotVsBotMatch() {
        cancelBotThinking()
        stopClock()
        wifiManager.stopAll(emitDisconnect = false)

        val state = _uiState.value
        val timeMs = state.timeControlSeconds * 1000L
        val whiteLabel = state.whiteBotConfig.displayLabel()
        val blackLabel = state.blackBotConfig.displayLabel()

        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameMode = GameMode.BOT_VS_BOT,
                localPlayerColor = PieceColor.WHITE,
                boardFlipped = false,
                boardState = ChessEngine.initialState(),
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                whiteTimeMs = timeMs,
                blackTimeMs = timeMs,
                incomingOffer = null,
                opponentDisconnected = false,
                chatMessages = emptyList(),
                unreadChatCount = 0,
                latestChat = null,
                latestSticker = null,
                waitingForOfferResponse = false,
                isBotThinking = false,
                isBotMatchPaused = false,
                lastMoveAssessment = null,
                botMatchTelemetry = null,
                arenaWhiteName = whiteLabel,
                arenaBlackName = blackLabel
            )
        }

        startClockIfNeeded()
        launchBotVsBotLoop(singleStep = false)
    }

    fun toggleBotVsBotPause() {
        val state = _uiState.value
        if (!state.isBotVsBotGame || state.boardState.status.isGameOver) return

        if (state.isBotMatchPaused) {
            _uiState.update { it.copy(isBotMatchPaused = false) }
            launchBotVsBotLoop(singleStep = false)
        } else {
            _uiState.update { it.copy(isBotMatchPaused = true) }
            cancelBotThinking()
            showToast("مسابقه دو ربات متوقف موقت شد")
        }
    }

    fun stepBotVsBotSingleMove() {
        val state = _uiState.value
        if (!state.isBotVsBotGame || state.boardState.status.isGameOver) return
        if (!state.isBotMatchPaused) {
            _uiState.update { it.copy(isBotMatchPaused = true) }
        }
        launchBotVsBotLoop(singleStep = true)
    }

    fun rescanRooms() {
        refreshNetworkStatus()
        wifiManager.startDiscovery()
    }

    fun connectToDiscoveredRoom(room: DiscoveredRoom) {
        wifiManager.connectToRoom(
            hostIp = room.hostIp,
            port = room.port,
            targetLabel = room.displayHostName
        )
    }

    fun connectManually(ip: String, portText: String) {
        val cleanIp = ip.trim()
        val port = portText.trim().toIntOrNull()
        if (cleanIp.isEmpty() || port == null || port !in 1..65535) {
            showToast("لطفاً آدرس IP و شماره پورت معتبر وارد کنید")
            return
        }
        wifiManager.connectToRoom(hostIp = cleanIp, port = port, targetLabel = "$cleanIp:$port")
    }

    fun startBotGame() {
        cancelBotThinking()
        wifiManager.stopAll(emitDisconnect = false)
        currentBotMoveLogs.clear()
        currentBotGameRecorded = false

        val state = _uiState.value
        val resolvedPlayerColor = when (state.colorPreference) {
            ColorPreference.WHITE -> PieceColor.WHITE
            ColorPreference.BLACK -> PieceColor.BLACK
            ColorPreference.RANDOM -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
        }
        val initialTier = AdaptiveMoveResponsePolicy.resolveTierForNextReply(
            mode = state.botDifficultyMode,
            fixedTier = state.fixedBotTier,
            lastPlayerMoveScore = null
        )
        val resolvedEngine = engineRegistry.resolveEngine(state.selectedEngineId)
        val botDisplayTitle = if (state.botDifficultyMode == BotDifficultyMode.ADAPTIVE) {
            "ربات تطبیقی (${resolvedEngine.engine.engineId.displayNameFa.take(14)})"
        } else {
            "ربات ${AdaptiveMoveResponsePolicy.tierTitleFa(state.fixedBotTier)}"
        }
        val timeMs = state.timeControlSeconds * 1000L

        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameMode = GameMode.VS_BOT,
                localPlayerColor = resolvedPlayerColor,
                opponentName = botDisplayTitle,
                boardFlipped = resolvedPlayerColor == PieceColor.BLACK,
                boardState = ChessEngine.initialState(),
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                whiteTimeMs = timeMs,
                blackTimeMs = timeMs,
                incomingOffer = null,
                opponentDisconnected = false,
                chatMessages = emptyList(),
                unreadChatCount = 0,
                latestChat = null,
                latestSticker = null,
                waitingForOfferResponse = false,
                currentBotTier = initialTier,
                isBotThinking = false,
                lastMoveAssessment = null,
                canUndoLastPlayerMove = false
            )
        }

        if (resolvedEngine.fellBackToDefault) {
            showToast("موتور پیش‌فرض اختصاصی Kotlin انتخاب شد")
        }

        startClockIfNeeded()

        // If player chose Black, bot plays the opening move immediately
        if (resolvedPlayerColor == PieceColor.BLACK) {
            launchBotReply(
                stateBeforePlayerMove = null,
                playedMove = null,
                playedNotation = null,
                currentBoardAfterPlayer = _uiState.value.boardState
            )
        }
    }

    fun startLocalPassAndPlay() {
        cancelBotThinking()
        wifiManager.stopAll(emitDisconnect = false)
        val timeMs = _uiState.value.timeControlSeconds * 1000L
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameMode = GameMode.LOCAL_PASS_AND_PLAY,
                localPlayerColor = PieceColor.WHITE,
                opponentName = "بازیکن دوم",
                boardFlipped = false,
                boardState = ChessEngine.initialState(),
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                whiteTimeMs = timeMs,
                blackTimeMs = timeMs,
                incomingOffer = null,
                opponentDisconnected = false,
                chatMessages = emptyList(),
                unreadChatCount = 0,
                latestChat = null,
                latestSticker = null,
                waitingForOfferResponse = false,
                isBotThinking = false,
                lastMoveAssessment = null
            )
        }
        startClockIfNeeded()
    }

    fun navigateBackToLobby() {
        cancelBotThinking()
        stopClock()
        wifiManager.stopAll(emitDisconnect = false)
        refreshNetworkStatus()
        _uiState.update {
            it.copy(
                screen = AppScreen.LOBBY,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                incomingOffer = null,
                opponentDisconnected = false,
                waitingForOfferResponse = false,
                chatMessages = emptyList(),
                unreadChatCount = 0,
                latestChat = null,
                latestSticker = null,
                isBotThinking = false,
                isBotMatchPaused = false,
                lastMoveAssessment = null,
                botMatchTelemetry = null
            )
        }
    }

    fun flipBoard() {
        _uiState.update { it.copy(boardFlipped = !it.boardFlipped) }
    }

    fun onSquareTapped(square: Square) {
        val state = _uiState.value
        if (!state.canLocalPlayerMoveNow) return
        if (state.pendingPromotion != null) return

        val board = state.boardState
        val selected = state.selectedSquare

        if (selected != null && state.legalMovesForSelected.any { it.to == square }) {
            if (ChessEngine.needsPromotion(board, selected, square)) {
                _uiState.update {
                    it.copy(
                        pendingPromotion = PendingPromotion(
                            from = selected,
                            to = square,
                            color = board.turn
                        )
                    )
                }
            } else {
                executeLocalMove(selected, square, null)
            }
            return
        }

        val tappedPiece = board.pieceAt(square)
        if (tappedPiece != null && tappedPiece.color == board.turn) {
            if (selected == square) {
                _uiState.update { it.copy(selectedSquare = null, legalMovesForSelected = emptyList()) }
            } else {
                val legal = ChessEngine.legalMovesForSquare(board, square)
                _uiState.update { it.copy(selectedSquare = square, legalMovesForSelected = legal) }
            }
        } else {
            _uiState.update { it.copy(selectedSquare = null, legalMovesForSelected = emptyList()) }
        }
    }

    fun onPromotionSelected(pieceType: PieceType) {
        val promo = _uiState.value.pendingPromotion ?: return
        _uiState.update { it.copy(pendingPromotion = null) }
        executeLocalMove(promo.from, promo.to, pieceType)
    }

    fun cancelPromotion() {
        _uiState.update { it.copy(pendingPromotion = null) }
    }

    private fun executeLocalMove(from: Square, to: Square, promotion: PieceType?) {
        val current = _uiState.value
        val stateBefore = current.boardState
        val nextBoard = ChessEngine.applyMove(stateBefore, from, to, promotion) ?: return

        playMoveSoundForBoard(nextBoard)

        _uiState.update {
            it.copy(
                boardState = nextBoard,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                canUndoLastPlayerMove = if (current.isBotGame && stateBefore.turn == current.localPlayerColor) {
                    true
                } else {
                    it.canUndoLastPlayerMove
                }
            )
        }

        if (current.isWifiGame) {
            wifiManager.sendMessage(
                WifiMessage.Move(
                    fromRow = from.row,
                    fromCol = from.col,
                    toRow = to.row,
                    toCol = to.col,
                    promotion = promotion,
                    whiteTimeMs = _uiState.value.whiteTimeMs,
                    blackTimeMs = _uiState.value.blackTimeMs
                )
            )
        }

        if (nextBoard.status.isGameOver) {
            stopClock()
            if (current.isBotGame) {
                val lastRecord = nextBoard.history.lastOrNull()
                if (lastRecord != null) {
                    evaluateTerminalPlayerMoveAndRecord(stateBefore, nextBoard, lastRecord.move, lastRecord.notation)
                } else {
                    finalizeBotGameIfNeeded(nextBoard.status)
                }
            }
            return
        }

        if (current.isBotGame && nextBoard.turn != current.localPlayerColor) {
            val lastRecord = nextBoard.history.lastOrNull()
            launchBotReply(
                stateBeforePlayerMove = stateBefore,
                playedMove = lastRecord?.move,
                playedNotation = lastRecord?.notation,
                currentBoardAfterPlayer = nextBoard
            )
        }
    }

    private fun evaluateTerminalPlayerMoveAndRecord(
        stateBefore: BoardState,
        stateAfter: BoardState,
        move: ChessMove,
        notation: String
    ) {
        val resolved = engineRegistry.resolveEngine(_uiState.value.selectedEngineId).engine
        viewModelScope.launch(Dispatchers.Default) {
            val assessment = MoveQualityEvaluator.evaluatePlayerMove(
                engine = resolved,
                stateBeforeMove = stateBefore,
                stateAfterMove = stateAfter,
                playedMove = move,
                playedNotation = notation
            )
            currentBotMoveLogs.add(
                PendingMoveLog(
                    moveNumber = stateBefore.fullMoveNumber,
                    assessment = assessment,
                    botResponseTier = _uiState.value.currentBotTier
                )
            )
            _uiState.update { it.copy(lastMoveAssessment = assessment) }
            finalizeBotGameIfNeeded(stateAfter.status)
        }
    }

    private fun launchBotReply(
        stateBeforePlayerMove: BoardState?,
        playedMove: ChessMove?,
        playedNotation: String?,
        currentBoardAfterPlayer: BoardState
    ) {
        cancelBotThinking()
        _uiState.update { it.copy(isBotThinking = true) }

        val snapshot = _uiState.value
        val activeEngine = engineRegistry.resolveEngine(snapshot.selectedEngineId).engine

        botThinkingJob = viewModelScope.launch(Dispatchers.Default) {
            val startTime = System.currentTimeMillis()

            // 1) Score the player's move 1..10 (if player just moved)
            var assessment: MoveQualityAssessment? = null
            if (stateBeforePlayerMove != null && playedMove != null && playedNotation != null) {
                assessment = MoveQualityEvaluator.evaluatePlayerMove(
                    engine = activeEngine,
                    stateBeforeMove = stateBeforePlayerMove,
                    stateAfterMove = currentBoardAfterPlayer,
                    playedMove = playedMove,
                    playedNotation = playedNotation
                )
            }
            if (!isActive) return@launch

            // 2) Resolve bot reply strength tier via AdaptiveMoveResponsePolicy
            val replyTier = AdaptiveMoveResponsePolicy.resolveTierForNextReply(
                mode = snapshot.botDifficultyMode,
                fixedTier = snapshot.fixedBotTier,
                lastPlayerMoveScore = assessment?.score1To10
            )
            val responseProfile = AdaptiveMoveResponsePolicy.profileForTier(
                tier = replyTier,
                resourceProfile = snapshot.engineResourceProfile
            )

            if (assessment != null) {
                currentBotMoveLogs.add(
                    PendingMoveLog(
                        moveNumber = stateBeforePlayerMove!!.fullMoveNumber,
                        assessment = assessment,
                        botResponseTier = replyTier
                    )
                )
                _uiState.update {
                    it.copy(
                        lastMoveAssessment = assessment,
                        currentBotTier = replyTier
                    )
                }
            } else {
                _uiState.update { it.copy(currentBotTier = replyTier) }
            }

            // 3) Run Pure Kotlin engine search on Dispatchers.Default
            val moveRequest = BotMoveRequest(
                boardState = currentBoardAfterPlayer,
                profile = responseProfile
            )
            val result = activeEngine.findBestMove(moveRequest)
                ?: engineRegistry.defaultKotlinEngine.findBestMove(moveRequest)
            if (!isActive) return@launch

            // 4) Natural pacing delay so bot replies never feel jarring
            val elapsed = System.currentTimeMillis() - startTime
            val minDelay = 340L
            if (elapsed < minDelay) {
                delay(minDelay - elapsed)
            }
            if (!isActive) return@launch

            // 5) Apply bot's chosen move onto the board
            val chosen = result?.selectedMove ?: ChessEngine.allLegalMoves(currentBoardAfterPlayer).firstOrNull()
            if (chosen == null) {
                _uiState.update { it.copy(isBotThinking = false) }
                return@launch
            }

            val latest = _uiState.value
            if (!latest.isBotGame || latest.screen != AppScreen.GAME || latest.boardState != currentBoardAfterPlayer) {
                _uiState.update { it.copy(isBotThinking = false) }
                return@launch
            }

            val nextBoard = ChessEngine.applyMove(
                state = currentBoardAfterPlayer,
                from = chosen.from,
                to = chosen.to,
                promotion = chosen.promotion
            )
            if (nextBoard == null) {
                _uiState.update { it.copy(isBotThinking = false) }
                return@launch
            }

            playMoveSoundForBoard(nextBoard)
            _uiState.update {
                it.copy(
                    boardState = nextBoard,
                    isBotThinking = false,
                    selectedSquare = null,
                    legalMovesForSelected = emptyList()
                )
            }

            if (nextBoard.status.isGameOver) {
                stopClock()
                finalizeBotGameIfNeeded(nextBoard.status)
            }
        }
    }

    private fun launchBotVsBotLoop(singleStep: Boolean) {
        cancelBotThinking()
        botThinkingJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                val snapshot = _uiState.value
                if (!snapshot.isBotVsBotGame ||
                    snapshot.screen != AppScreen.GAME ||
                    snapshot.boardState.status.isGameOver ||
                    (!singleStep && snapshot.isBotMatchPaused)
                ) {
                    _uiState.update { it.copy(isBotThinking = false) }
                    break
                }

                val currentBoard = snapshot.boardState
                val moverColor = currentBoard.turn
                val activeConfig = if (moverColor == PieceColor.WHITE) {
                    snapshot.whiteBotConfig
                } else {
                    snapshot.blackBotConfig
                }

                _uiState.update { it.copy(isBotThinking = true) }

                val resolved = engineRegistry.resolveEngine(activeConfig.engineId)
                val activeEngine = resolved.engine
                val moveRequest = BotMoveRequest(
                    boardState = currentBoard,
                    profile = activeConfig.toResponseProfile()
                )

                val turnStartMs = System.currentTimeMillis()
                val result = activeEngine.findBestMove(moveRequest)

                if (!isActive) {
                    _uiState.update { it.copy(isBotThinking = false) }
                    break
                }

                val latest = _uiState.value
                if (!latest.isBotVsBotGame ||
                    latest.screen != AppScreen.GAME ||
                    latest.boardState != currentBoard ||
                    (!singleStep && latest.isBotMatchPaused)
                ) {
                    _uiState.update { it.copy(isBotThinking = false) }
                    break
                }

                val chosenMove = result?.selectedMove ?: ChessEngine.allLegalMoves(currentBoard).firstOrNull()
                if (chosenMove == null) {
                    _uiState.update { it.copy(isBotThinking = false) }
                    break
                }

                val nextBoard = ChessEngine.applyMove(
                    state = currentBoard,
                    from = chosenMove.from,
                    to = chosenMove.to,
                    promotion = chosenMove.promotion
                )
                if (nextBoard == null) {
                    _uiState.update { it.copy(isBotThinking = false) }
                    break
                }

                val elapsedMs = result?.elapsedMs ?: (System.currentTimeMillis() - turnStartMs).coerceAtLeast(1L)
                val notation = nextBoard.history.lastOrNull()?.notation ?: "${chosenMove.from.toAlgebraic()}${chosenMove.to.toAlgebraic()}"
                val whiteEvalCp = BotArenaPolicy.normalizeWhiteEvalCp(moverColor, result?.evalCp ?: 0)
                val telemetry = BotVsBotTelemetry(
                    moverColor = moverColor,
                    engineLabel = activeConfig.displayLabel(),
                    moveNotation = notation,
                    whiteEvalCp = whiteEvalCp,
                    depthReached = result?.depthReached ?: 0,
                    nodesSearched = result?.nodesSearched ?: 0L,
                    elapsedMs = elapsedMs,
                    fromOpeningBook = result?.fromOpeningBook ?: false
                )

                playMoveSoundForBoard(nextBoard)
                _uiState.update {
                    it.copy(
                        boardState = nextBoard,
                        isBotThinking = false,
                        botMatchTelemetry = telemetry,
                        selectedSquare = null,
                        legalMovesForSelected = emptyList()
                    )
                }

                if (nextBoard.status.isGameOver) {
                    stopClock()
                    _uiState.update { it.copy(isBotMatchPaused = false, isBotThinking = false) }
                    break
                }

                if (singleStep) {
                    _uiState.update { it.copy(isBotMatchPaused = true, isBotThinking = false) }
                    break
                }

                val pacingDelay = _uiState.value.botMatchPacingMs.coerceIn(100L, 3000L)
                delay(pacingDelay)
            }
        }
    }

    private fun finalizeBotGameIfNeeded(status: GameStatus) {
        val state = _uiState.value
        if (!state.isBotGame || currentBotGameRecorded || !status.isGameOver) return
        currentBotGameRecorded = true

        val playerColor = state.localPlayerColor
        val (resultCode, endReason) = when (status) {
            is GameStatus.Checkmate -> (if (status.winner == playerColor) "WIN" else "LOSS") to "CHECKMATE"
            is GameStatus.Resigned -> (if (status.winner == playerColor) "WIN" else "LOSS") to "RESIGNED"
            is GameStatus.Timeout -> (if (status.winner == playerColor) "WIN" else "LOSS") to "TIMEOUT"
            GameStatus.Stalemate -> "DRAW" to "STALEMATE"
            GameStatus.DrawInsufficientMaterial -> "DRAW" to "INSUFFICIENT_MATERIAL"
            GameStatus.DrawFiftyMove -> "DRAW" to "FIFTY_MOVE"
            GameStatus.DrawThreefoldRepetition -> "DRAW" to "THREEFOLD_REPETITION"
            GameStatus.DrawByAgreement -> "DRAW" to "AGREED_DRAW"
            GameStatus.Active, GameStatus.Check -> return
        }

        val logsCopy = currentBotMoveLogs.toList()
        val movesCount = state.boardState.history.size

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val saved = localRepository.recordCompletedBotGame(
                    engineId = state.selectedEngineId.name,
                    difficultyMode = state.botDifficultyMode.name,
                    resourceProfile = state.engineResourceProfile.name,
                    playerColor = playerColor.name,
                    result = resultCode,
                    endReason = endReason,
                    movesCount = movesCount,
                    moveLogs = logsCopy,
                    fallbackBotTier = state.currentBotTier
                )
                val deltaSign = if (saved.eloDelta >= 0) "+${saved.eloDelta}" else "${saved.eloDelta}"
                showToast("نتیجه ذخیره شد ($deltaSign Elo)")
            }
        }
    }

    private fun cancelBotThinking() {
        engineRegistry.cancelAll()
        botThinkingJob?.cancel()
        botThinkingJob = null
        _uiState.update { it.copy(isBotThinking = false) }
    }

    private fun playMoveSoundForBoard(nextBoard: BoardState) {
        if (!_uiState.value.soundEnabled) return
        val lastRecord = nextBoard.history.lastOrNull()
        when {
            nextBoard.status.isGameOver -> soundPlayer.playGameOver()
            nextBoard.status is GameStatus.Check -> soundPlayer.playCheck()
            lastRecord?.move?.isCastleKingSide == true || lastRecord?.move?.isCastleQueenSide == true -> soundPlayer.playCastle()
            lastRecord?.capturedPiece != null -> soundPlayer.playCapture()
            else -> soundPlayer.playMove()
        }
    }

    fun resignGame() {
        val state = _uiState.value
        if (state.boardState.status.isGameOver) return

        cancelBotThinking()
        val resigningColor = if (state.isWifiGame || state.isBotGame) state.localPlayerColor else state.boardState.turn
        val winner = resigningColor.opposite
        val newStatus = GameStatus.Resigned(winner)
        stopClock()
        if (state.soundEnabled) soundPlayer.playGameOver()
        _uiState.update {
            it.copy(
                boardState = it.boardState.copy(status = newStatus),
                selectedSquare = null,
                legalMovesForSelected = emptyList()
            )
        }
        if (state.isWifiGame) {
            wifiManager.sendMessage(WifiMessage.Resign)
        } else if (state.isBotGame) {
            finalizeBotGameIfNeeded(newStatus)
        }
    }

    fun offerDraw() {
        val state = _uiState.value
        if (state.boardState.status.isGameOver) return
        if (state.isWifiGame) {
            wifiManager.sendMessage(WifiMessage.DrawOffer)
            _uiState.update { it.copy(waitingForOfferResponse = true) }
            showToast("پیشنهاد تساوی برای حریف ارسال شد")
        } else {
            cancelBotThinking()
            stopClock()
            val newStatus = GameStatus.DrawByAgreement
            _uiState.update {
                it.copy(boardState = it.boardState.copy(status = newStatus))
            }
            if (state.isBotGame) {
                finalizeBotGameIfNeeded(newStatus)
            }
        }
    }

    fun requestUndo() {
        val state = _uiState.value
        if (state.boardState.previousState == null || state.boardState.status.isGameOver) return

        when {
            state.isWifiGame -> {
                wifiManager.sendMessage(WifiMessage.UndoOffer)
                _uiState.update { it.copy(waitingForOfferResponse = true) }
                showToast("درخواست بازگشت حرکت ارسال شد")
            }

            state.isBotGame -> {
                if (!state.canUndoLastPlayerMove) return
                cancelBotThinking()
                // Undo back to the player's turn (2 plies if bot already replied, 1 ply if bot was thinking)
                val targetState = if (state.boardState.turn == state.localPlayerColor) {
                    state.boardState.previousState?.previousState ?: state.boardState.previousState
                } else {
                    state.boardState.previousState
                } ?: return

                if (currentBotMoveLogs.isNotEmpty()) {
                    currentBotMoveLogs.removeAt(currentBotMoveLogs.lastIndex)
                }
                _uiState.update {
                    it.copy(
                        boardState = targetState,
                        selectedSquare = null,
                        legalMovesForSelected = emptyList(),
                        pendingPromotion = null,
                        canUndoLastPlayerMove = false,
                        lastMoveAssessment = currentBotMoveLogs.lastOrNull()?.assessment
                    )
                }
            }

            else -> {
                val prev = state.boardState.previousState
                _uiState.update {
                    it.copy(
                        boardState = prev,
                        selectedSquare = null,
                        legalMovesForSelected = emptyList(),
                        pendingPromotion = null
                    )
                }
            }
        }
    }

    fun requestRematch() {
        val state = _uiState.value
        when {
            state.isWifiGame -> {
                if (state.opponentDisconnected) {
                    showToast("حریف قطع شده است؛ به منو برگردید")
                    return
                }
                wifiManager.sendMessage(WifiMessage.RematchOffer)
                _uiState.update { it.copy(waitingForOfferResponse = true) }
                showToast("درخواست بازی مجدد ارسال شد")
            }

            state.isBotGame -> startBotGame()
            state.isBotVsBotGame -> startBotVsBotMatch()
            else -> startLocalPassAndPlay()
        }
    }

    fun respondToIncomingOffer(accepted: Boolean) {
        val offer = _uiState.value.incomingOffer ?: return
        _uiState.update { it.copy(incomingOffer = null) }

        when (offer) {
            IncomingOffer.DRAW -> {
                wifiManager.sendMessage(WifiMessage.DrawResponse(accepted))
                if (accepted) {
                    stopClock()
                    _uiState.update {
                        it.copy(boardState = it.boardState.copy(status = GameStatus.DrawByAgreement))
                    }
                }
            }
            IncomingOffer.UNDO -> {
                wifiManager.sendMessage(WifiMessage.UndoResponse(accepted))
                if (accepted) {
                    val prev = _uiState.value.boardState.previousState
                    if (prev != null) {
                        _uiState.update {
                            it.copy(
                                boardState = prev,
                                selectedSquare = null,
                                legalMovesForSelected = emptyList()
                            )
                        }
                    }
                }
            }
            IncomingOffer.REMATCH -> {
                wifiManager.sendMessage(WifiMessage.RematchResponse(accepted))
                if (accepted) {
                    startRematchSwappingColors()
                }
            }
        }
    }

    fun markChatRead() {
        _uiState.update { it.copy(unreadChatCount = 0) }
    }

    fun sendChatMessage(rawText: String) {
        val text = rawText.trim().take(160)
        if (text.isEmpty()) return
        val state = _uiState.value
        if (state.isWifiGame && !state.opponentDisconnected) {
            wifiManager.sendMessage(WifiMessage.QuickChat(text))
        }
        val sender = state.playerName.ifBlank { "شما" }
        appendChatMessage(
            ChatMessageItem(
                id = nextChatId++,
                senderName = sender,
                isFromMe = true,
                text = text
            ),
            incrementUnread = false
        )
        showChatBubble(senderName = sender, text = text)
    }

    fun sendSticker(stickerId: String) {
        val sticker = ChessStickers.findById(stickerId) ?: return
        val state = _uiState.value
        if (state.isWifiGame && !state.opponentDisconnected) {
            wifiManager.sendMessage(WifiMessage.Sticker(sticker.id))
        }
        val sender = state.playerName.ifBlank { "شما" }
        if (state.soundEnabled) soundPlayer.playChatPing()
        appendChatMessage(
            ChatMessageItem(
                id = nextChatId++,
                senderName = sender,
                isFromMe = true,
                sticker = sticker
            ),
            incrementUnread = false
        )
        showStickerOverlay(senderName = sender, sticker = sticker)
    }

    private fun appendChatMessage(item: ChatMessageItem, incrementUnread: Boolean) {
        _uiState.update {
            val updatedList = (it.chatMessages + item).takeLast(50)
            it.copy(
                chatMessages = updatedList,
                unreadChatCount = if (incrementUnread) it.unreadChatCount + 1 else it.unreadChatCount
            )
        }
    }

    private fun handleIncomingWifiMessage(message: WifiMessage) {
        val state = _uiState.value
        when (message) {
            is WifiMessage.Hello -> {
                val resolvedHostColor = when (state.colorPreference) {
                    ColorPreference.WHITE -> PieceColor.WHITE
                    ColorPreference.BLACK -> PieceColor.BLACK
                    ColorPreference.RANDOM -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
                }
                val hostName = state.playerName.ifBlank { "میزبان" }
                val guestName = message.playerName.ifBlank { "مهمان" }

                wifiManager.sendMessage(
                    WifiMessage.GameStart(
                        hostName = hostName,
                        guestName = guestName,
                        hostColor = resolvedHostColor,
                        timeControlSeconds = state.timeControlSeconds
                    )
                )
                startWifiMatch(
                    isHost = true,
                    localColor = resolvedHostColor,
                    opponentName = guestName,
                    timeControlSeconds = state.timeControlSeconds
                )
            }

            is WifiMessage.GameStart -> {
                val guestColor = message.hostColor.opposite
                startWifiMatch(
                    isHost = false,
                    localColor = guestColor,
                    opponentName = message.hostName,
                    timeControlSeconds = message.timeControlSeconds
                )
            }

            is WifiMessage.Move -> {
                val from = Square(message.fromRow, message.fromCol)
                val to = Square(message.toRow, message.toCol)
                val nextBoard = ChessEngine.applyMove(
                    state = state.boardState,
                    from = from,
                    to = to,
                    promotion = message.promotion
                ) ?: return

                playMoveSoundForBoard(nextBoard)

                _uiState.update {
                    it.copy(
                        boardState = nextBoard,
                        selectedSquare = null,
                        legalMovesForSelected = emptyList(),
                        whiteTimeMs = if (it.timeControlSeconds > 0 && message.whiteTimeMs > 0) message.whiteTimeMs else it.whiteTimeMs,
                        blackTimeMs = if (it.timeControlSeconds > 0 && message.blackTimeMs > 0) message.blackTimeMs else it.blackTimeMs
                    )
                }
                if (nextBoard.status.isGameOver) {
                    stopClock()
                }
            }

            WifiMessage.Resign -> {
                stopClock()
                if (state.soundEnabled) soundPlayer.playGameOver()
                val winner = state.localPlayerColor
                _uiState.update {
                    it.copy(
                        boardState = it.boardState.copy(status = GameStatus.Resigned(winner)),
                        selectedSquare = null,
                        legalMovesForSelected = emptyList()
                    )
                }
                showToast("حریف تسلیم شد — شما برنده شدید!")
            }

            WifiMessage.DrawOffer -> {
                _uiState.update { it.copy(incomingOffer = IncomingOffer.DRAW) }
            }

            is WifiMessage.DrawResponse -> {
                _uiState.update { it.copy(waitingForOfferResponse = false) }
                if (message.accepted) {
                    stopClock()
                    _uiState.update {
                        it.copy(boardState = it.boardState.copy(status = GameStatus.DrawByAgreement))
                    }
                    showToast("پیشنهاد تساوی پذیرفته شد")
                } else {
                    showToast("حریف پیشنهاد تساوی را رد کرد")
                }
            }

            WifiMessage.UndoOffer -> {
                if (state.boardState.previousState != null && !state.boardState.status.isGameOver) {
                    _uiState.update { it.copy(incomingOffer = IncomingOffer.UNDO) }
                }
            }

            is WifiMessage.UndoResponse -> {
                _uiState.update { it.copy(waitingForOfferResponse = false) }
                if (message.accepted) {
                    val prev = state.boardState.previousState
                    if (prev != null) {
                        _uiState.update {
                            it.copy(
                                boardState = prev,
                                selectedSquare = null,
                                legalMovesForSelected = emptyList()
                            )
                        }
                        showToast("آخرین حرکت برگردانده شد")
                    }
                } else {
                    showToast("حریف درخواست بازگشت حرکت را رد کرد")
                }
            }

            WifiMessage.RematchOffer -> {
                _uiState.update { it.copy(incomingOffer = IncomingOffer.REMATCH) }
            }

            is WifiMessage.RematchResponse -> {
                _uiState.update { it.copy(waitingForOfferResponse = false) }
                if (message.accepted) {
                    startRematchSwappingColors()
                } else {
                    showToast("حریف درخواست بازی مجدد را رد کرد")
                }
            }

            is WifiMessage.QuickChat -> {
                if (message.text.isNotBlank()) {
                    if (state.soundEnabled) soundPlayer.playChatPing()
                    appendChatMessage(
                        ChatMessageItem(
                            id = nextChatId++,
                            senderName = state.opponentName,
                            isFromMe = false,
                            text = message.text
                        ),
                        incrementUnread = true
                    )
                    showChatBubble(senderName = state.opponentName, text = message.text)
                }
            }

            is WifiMessage.Sticker -> {
                val sticker = ChessStickers.findById(message.stickerId)
                if (sticker != null) {
                    if (state.soundEnabled) soundPlayer.playChatPing()
                    appendChatMessage(
                        ChatMessageItem(
                            id = nextChatId++,
                            senderName = state.opponentName,
                            isFromMe = false,
                            sticker = sticker
                        ),
                        incrementUnread = true
                    )
                    showStickerOverlay(senderName = state.opponentName, sticker = sticker)
                }
            }

            WifiMessage.Ping, WifiMessage.Pong -> Unit
        }
    }

    private fun startWifiMatch(
        isHost: Boolean,
        localColor: PieceColor,
        opponentName: String,
        timeControlSeconds: Int
    ) {
        cancelBotThinking()
        val timeMs = timeControlSeconds * 1000L
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameMode = if (isHost) GameMode.WIFI_HOST else GameMode.WIFI_GUEST,
                localPlayerColor = localColor,
                opponentName = opponentName,
                timeControlSeconds = timeControlSeconds,
                boardFlipped = localColor == PieceColor.BLACK,
                boardState = ChessEngine.initialState(),
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                whiteTimeMs = timeMs,
                blackTimeMs = timeMs,
                incomingOffer = null,
                opponentDisconnected = false,
                waitingForOfferResponse = false,
                chatMessages = emptyList(),
                unreadChatCount = 0,
                latestChat = null,
                latestSticker = null,
                isBotThinking = false,
                lastMoveAssessment = null
            )
        }
        startClockIfNeeded()
    }

    private fun startRematchSwappingColors() {
        val state = _uiState.value
        val newColor = state.localPlayerColor.opposite
        val timeMs = state.timeControlSeconds * 1000L
        _uiState.update {
            it.copy(
                localPlayerColor = newColor,
                boardFlipped = newColor == PieceColor.BLACK,
                boardState = ChessEngine.initialState(),
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                whiteTimeMs = timeMs,
                blackTimeMs = timeMs,
                incomingOffer = null,
                waitingForOfferResponse = false
            )
        }
        startClockIfNeeded()
        showToast("دست جدید با رنگ‌های برعکس آغاز شد!")
    }

    private fun startClockIfNeeded() {
        stopClock()
        if (_uiState.value.timeControlSeconds <= 0) return

        clockJob = viewModelScope.launch {
            var lastTick = System.currentTimeMillis()
            while (isActive) {
                delay(200L)
                val now = System.currentTimeMillis()
                val elapsed = now - lastTick
                lastTick = now

                val current = _uiState.value
                if (current.screen != AppScreen.GAME ||
                    current.boardState.status.isGameOver ||
                    current.opponentDisconnected ||
                    (current.isBotVsBotGame && current.isBotMatchPaused)
                ) {
                    continue
                }
                if (current.boardState.history.isEmpty()) continue

                if (current.boardState.turn == PieceColor.WHITE) {
                    val remaining = (current.whiteTimeMs - elapsed).coerceAtLeast(0L)
                    if (remaining == 0L) {
                        cancelBotThinking()
                        if (current.soundEnabled) soundPlayer.playGameOver()
                        val timeoutStatus = GameStatus.Timeout(PieceColor.BLACK)
                        _uiState.update {
                            it.copy(
                                whiteTimeMs = 0L,
                                boardState = it.boardState.copy(status = timeoutStatus)
                            )
                        }
                        if (current.isBotGame) finalizeBotGameIfNeeded(timeoutStatus)
                        break
                    } else {
                        _uiState.update { it.copy(whiteTimeMs = remaining) }
                    }
                } else {
                    val remaining = (current.blackTimeMs - elapsed).coerceAtLeast(0L)
                    if (remaining == 0L) {
                        cancelBotThinking()
                        if (current.soundEnabled) soundPlayer.playGameOver()
                        val timeoutStatus = GameStatus.Timeout(PieceColor.WHITE)
                        _uiState.update {
                            it.copy(
                                blackTimeMs = 0L,
                                boardState = it.boardState.copy(status = timeoutStatus)
                            )
                        }
                        if (current.isBotGame) finalizeBotGameIfNeeded(timeoutStatus)
                        break
                    } else {
                        _uiState.update { it.copy(blackTimeMs = remaining) }
                    }
                }
            }
        }
    }

    private fun stopClock() {
        clockJob?.cancel()
        clockJob = null
    }

    private fun persistProfile(transform: (com.example.data.local.PlayerProfileEntity) -> com.example.data.local.PlayerProfileEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { localRepository.updateProfile(transform) }
        }
    }

    private fun showToast(message: String) {
        toastDismissJob?.cancel()
        _uiState.update { it.copy(statusToast = message) }
        toastDismissJob = viewModelScope.launch {
            delay(3000L)
            _uiState.update { it.copy(statusToast = null) }
        }
    }

    private fun showChatBubble(senderName: String, text: String) {
        chatDismissJob?.cancel()
        _uiState.update { it.copy(latestChat = QuickChatBubble(senderName, text)) }
        chatDismissJob = viewModelScope.launch {
            delay(4000L)
            _uiState.update { it.copy(latestChat = null) }
        }
    }

    private fun showStickerOverlay(senderName: String, sticker: ChessSticker) {
        stickerDismissJob?.cancel()
        _uiState.update { it.copy(latestSticker = StickerOverlay(senderName, sticker)) }
        stickerDismissJob = viewModelScope.launch {
            delay(2800L)
            _uiState.update { it.copy(latestSticker = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        cancelBotThinking()
        stopClock()
        engineRegistry.releaseAll()
        soundPlayer.release()
        wifiManager.release()
    }

    companion object {
        private const val KEY_TRANSPARENT_OCCLUDING = "transparent_occluding_pieces"
        private const val KEY_PIECE_SET_25D = "selected_piece_set_25d"
        private const val KEY_WHITE_PIECE_SET = "white_piece_set_id"
        private const val KEY_BLACK_PIECE_SET = "black_piece_set_id"
        private const val KEY_WHITE_PIECE_SET_25D = "white_piece_set_25d"
        private const val KEY_BLACK_PIECE_SET_25D = "black_piece_set_25d"
    }
}
