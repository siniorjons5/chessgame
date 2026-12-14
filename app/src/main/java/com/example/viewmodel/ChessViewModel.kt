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
import com.example.bot.core.NativeEngineOptions
import com.example.bot.stockfish.StockfishNnueManager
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
    val whitePieceColorCol: Int = ChessPieceSets.DEFAULT_WHITE_COLOR_COL,
    val blackPieceColorCol: Int = ChessPieceSets.DEFAULT_BLACK_COLOR_COL,
    val pieceScaleFactor: Float = ChessPieceSets.DEFAULT_PIECE_SCALE,
    val whitePieceCustomArgb: Long = 0L,
    val blackPieceCustomArgb: Long = 0L,
    val soundEnabled: Boolean = true,
    val showThreatHighlights: Boolean = true,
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
    // Phase 1 Bot & Room Profile State
    val selectedEngineId: BotEngineId = BotEngineId.KOTLIN_CUSTOM,
    val isStockfishAvailable: Boolean = false,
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
    // Phase 2 Official Stockfish 17 UCI Controls (UCI_LimitStrength OFF by default)
    val uciThreads: Int = AdaptiveMoveResponsePolicy.nativeOptionsFor(EngineResourceProfile.EFFICIENT_STRENGTH).threads,
    val uciHashMb: Int = AdaptiveMoveResponsePolicy.nativeOptionsFor(EngineResourceProfile.EFFICIENT_STRENGTH).hashMb,
    val uciMultiPv: Int = 1,
    val uciThinkTimeMs: Long = 0L, // 0L = auto by tier & resource profile
    val uciLimitStrengthEnabled: Boolean = false,
    val uciTargetElo: Int = 1800,
    val maxSafeThreads: Int = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 8),
    val stockfishDiagnosticNote: String? = null,
    // Bot vs Bot Arena State
    val whiteBotConfig: ArenaBotConfig = BotArenaPolicy.defaultWhiteConfig(
        stockfishAvailable = false,
        maxSafeThreads = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 8)
    ),
    val blackBotConfig: ArenaBotConfig = BotArenaPolicy.defaultBlackConfig(
        stockfishAvailable = false,
        maxSafeThreads = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 8)
    ),
    val botMatchPacingMs: Long = 500L,
    val isBotMatchPaused: Boolean = false,
    val botMatchTelemetry: BotVsBotTelemetry? = null,
    val arenaWhiteName: String = "Kotlin · سطح ۶",
    val arenaBlackName: String = "Kotlin · سطح ۸"
) {
    val activeBoardPalette: BoardPalette
        get() = BoardThemes[boardThemeIndex.coerceIn(0, BoardThemes.lastIndex)]

    val pieceAppearance: PieceAppearanceConfig
        get() = PieceAppearanceConfig(
            setId = ChessPieceSets.normalizeSetId(pieceSetId),
            whiteColorCol = whitePieceColorCol.coerceIn(0, 5),
            blackColorCol = blackPieceColorCol.coerceIn(0, 5),
            pieceScaleFactor = pieceScaleFactor.coerceIn(
                ChessPieceSets.MIN_PIECE_SCALE,
                ChessPieceSets.MAX_PIECE_SCALE
            ),
            whiteCustomArgb = whitePieceCustomArgb,
            blackCustomArgb = blackPieceCustomArgb
        )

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

    private val wifiManager = WifiChessManager(application.applicationContext)
    private val soundPlayer = ChessSoundPlayer()
    private val engineRegistry = BotEngineRegistry.createForAndroid(application.applicationContext)
    private val localRepository: ChessLocalRepository by lazy {
        val db = ChessLocalDatabase.getInstance(application.applicationContext)
        ChessLocalRepository(db.playerProfileDao(), db.botGameHistoryDao())
    }

    private val initialStockfishAvailable = engineRegistry.isEngineAvailable(BotEngineId.STOCKFISH_JNI)
    private val initialMaxSafeThreads = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 8)
    private val initialWhiteArena = BotArenaPolicy.defaultWhiteConfig(initialStockfishAvailable, initialMaxSafeThreads)
    private val initialBlackArena = BotArenaPolicy.defaultBlackConfig(initialStockfishAvailable, initialMaxSafeThreads)

    private val _uiState = MutableStateFlow(
        ChessUiState(
            isStockfishAvailable = initialStockfishAvailable,
            stockfishDiagnosticNote = engineRegistry.stockfishDiagnosticReason(),
            whiteBotConfig = initialWhiteArena,
            blackBotConfig = initialBlackArena,
            arenaWhiteName = initialWhiteArena.displayLabel(initialStockfishAvailable),
            arenaBlackName = initialBlackArena.displayLabel(initialStockfishAvailable)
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
                val engineId = runCatching { BotEngineId.valueOf(profile.preferredEngineId) }
                    .getOrDefault(BotEngineId.KOTLIN_CUSTOM)
                val botMode = runCatching { BotDifficultyMode.valueOf(profile.preferredBotMode) }
                    .getOrDefault(BotDifficultyMode.ADAPTIVE)
                val resProfile = runCatching { EngineResourceProfile.valueOf(profile.preferredResourceProfile) }
                    .getOrDefault(EngineResourceProfile.EFFICIENT_STRENGTH)
                val recommendedNative = AdaptiveMoveResponsePolicy.nativeOptionsFor(resProfile)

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
                        uciThreads = recommendedNative.threads,
                        uciHashMb = recommendedNative.hashMb,
                        boardThemeIndex = profile.preferredBoardTheme.coerceIn(0, BoardThemes.lastIndex),
                        pieceSetId = ChessPieceSets.normalizeSetId(profile.preferredPieceSetId),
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
        val sfAvailable = engineRegistry.isEngineAvailable(BotEngineId.STOCKFISH_JNI)
        val diagNote = engineRegistry.stockfishDiagnosticReason()
        if (engineId == BotEngineId.STOCKFISH_JNI && !sfAvailable) {
            showToast(diagNote ?: "Stockfish 17 روی این دستگاه در دسترس نیست؛ موتور اختصاصی Kotlin فعال می‌شود")
        }
        _uiState.update {
            it.copy(
                selectedEngineId = engineId,
                isStockfishAvailable = sfAvailable,
                stockfishDiagnosticNote = diagNote
            )
        }
        persistProfile { it.copy(preferredEngineId = engineId.name) }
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
        val recommended = AdaptiveMoveResponsePolicy.nativeOptionsFor(profile)
        _uiState.update {
            it.copy(
                engineResourceProfile = profile,
                uciThreads = recommended.threads,
                uciHashMb = recommended.hashMb
            )
        }
        persistProfile { it.copy(preferredResourceProfile = profile.name) }
    }

    fun updateUciThreads(threads: Int) {
        val maxSafe = _uiState.value.maxSafeThreads.coerceAtLeast(1)
        _uiState.update { it.copy(uciThreads = threads.coerceIn(1, maxSafe)) }
    }

    fun updateUciHashMb(hashMb: Int) {
        _uiState.update { it.copy(uciHashMb = hashMb.coerceIn(16, 256)) }
    }

    fun updateUciMultiPv(multiPv: Int) {
        _uiState.update { it.copy(uciMultiPv = multiPv.coerceIn(1, 4)) }
    }

    fun updateUciThinkTimeMs(ms: Long) {
        _uiState.update { it.copy(uciThinkTimeMs = ms.coerceIn(0L, 10_000L)) }
    }

    fun toggleUciLimitStrength(enabled: Boolean) {
        _uiState.update { it.copy(uciLimitStrengthEnabled = enabled) }
    }

    fun updateUciTargetElo(elo: Int) {
        _uiState.update { it.copy(uciTargetElo = elo.coerceIn(1320, 3190)) }
    }

    fun loadStockfishGplLicenseText(): String {
        return StockfishNnueManager.loadGplLicenseText(getApplication<Application>().applicationContext)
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
        _uiState.update { it.copy(pieceSetId = normalized) }
        persistProfile { it.copy(preferredPieceSetId = normalized) }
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
        val sfAvailable = engineRegistry.isEngineAvailable(BotEngineId.STOCKFISH_JNI)
        val diagNote = engineRegistry.stockfishDiagnosticReason()
        _uiState.update {
            it.copy(
                screen = AppScreen.BOT_VS_BOT_SETUP,
                opponentDisconnected = false,
                isBotMatchPaused = false,
                isStockfishAvailable = sfAvailable,
                stockfishDiagnosticNote = diagNote,
                arenaWhiteName = it.whiteBotConfig.displayLabel(sfAvailable),
                arenaBlackName = it.blackBotConfig.displayLabel(sfAvailable)
            )
        }
    }

    fun updateWhiteBotConfig(transform: (ArenaBotConfig) -> ArenaBotConfig) {
        val current = _uiState.value
        val updated = transform(current.whiteBotConfig).clamped(current.maxSafeThreads)
        val sfAvailable = engineRegistry.isEngineAvailable(BotEngineId.STOCKFISH_JNI)
        val diagNote = engineRegistry.stockfishDiagnosticReason()
        if (updated.engineId == BotEngineId.STOCKFISH_JNI && !sfAvailable && current.whiteBotConfig.engineId != BotEngineId.STOCKFISH_JNI) {
            showToast(diagNote ?: "Stockfish 17 در دسترس نیست؛ موتور Kotlin برای سفید اجرا می‌شود")
        }
        _uiState.update {
            it.copy(
                whiteBotConfig = updated,
                isStockfishAvailable = sfAvailable,
                stockfishDiagnosticNote = diagNote,
                arenaWhiteName = updated.displayLabel(sfAvailable)
            )
        }
    }

    fun updateBlackBotConfig(transform: (ArenaBotConfig) -> ArenaBotConfig) {
        val current = _uiState.value
        val updated = transform(current.blackBotConfig).clamped(current.maxSafeThreads)
        val sfAvailable = engineRegistry.isEngineAvailable(BotEngineId.STOCKFISH_JNI)
        val diagNote = engineRegistry.stockfishDiagnosticReason()
        if (updated.engineId == BotEngineId.STOCKFISH_JNI && !sfAvailable && current.blackBotConfig.engineId != BotEngineId.STOCKFISH_JNI) {
            showToast(diagNote ?: "Stockfish 17 در دسترس نیست؛ موتور Kotlin برای سیاه اجرا می‌شود")
        }
        _uiState.update {
            it.copy(
                blackBotConfig = updated,
                isStockfishAvailable = sfAvailable,
                stockfishDiagnosticNote = diagNote,
                arenaBlackName = updated.displayLabel(sfAvailable)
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
                arenaWhiteName = newWhite.displayLabel(state.isStockfishAvailable),
                arenaBlackName = newBlack.displayLabel(state.isStockfishAvailable)
            )
        }
        showToast("تنظیمات ربات سفید و سیاه جابه‌جا شد")
    }

    fun applyArenaPreset(preset: ArenaMatchPreset) {
        val sfAvailable = engineRegistry.isEngineAvailable(BotEngineId.STOCKFISH_JNI)
        val maxSafe = _uiState.value.maxSafeThreads
        val (whiteCfg, blackCfg) = BotArenaPolicy.applyPreset(preset, sfAvailable, maxSafe)
        _uiState.update {
            it.copy(
                isStockfishAvailable = sfAvailable,
                whiteBotConfig = whiteCfg,
                blackBotConfig = blackCfg,
                arenaWhiteName = whiteCfg.displayLabel(sfAvailable),
                arenaBlackName = blackCfg.displayLabel(sfAvailable)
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
        val sfAvailable = engineRegistry.isEngineAvailable(BotEngineId.STOCKFISH_JNI)
        val timeMs = state.timeControlSeconds * 1000L
        val whiteLabel = state.whiteBotConfig.displayLabel(sfAvailable)
        val blackLabel = state.blackBotConfig.displayLabel(sfAvailable)
        val requestedSfUnavailable = !sfAvailable &&
            (state.whiteBotConfig.engineId == BotEngineId.STOCKFISH_JNI || state.blackBotConfig.engineId == BotEngineId.STOCKFISH_JNI)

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
                isStockfishAvailable = sfAvailable,
                arenaWhiteName = whiteLabel,
                arenaBlackName = blackLabel
            )
        }

        if (requestedSfUnavailable) {
            showToast("موتور Stockfish 17 روی این دستگاه در دسترس نیست — جایگزینی خودکار با Kotlin انجام شد")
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
                lastMoveAssessment = null
            )
        }

        if (resolvedEngine.fellBackToKotlin) {
            showToast("موتور Stockfish بومی نصب نیست — بازی با موتور اختصاصی Kotlin شروع شد")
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
                pendingPromotion = null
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
        var activeEngine = engineRegistry.resolveEngine(snapshot.selectedEngineId).engine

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
                if (activeEngine.engineId == BotEngineId.STOCKFISH_JNI && !activeEngine.isAvailable()) {
                    activeEngine = engineRegistry.fallbackKotlinEngine
                    _uiState.update { it.copy(isStockfishAvailable = false) }
                    assessment = MoveQualityEvaluator.evaluatePlayerMove(
                        engine = activeEngine,
                        stateBeforeMove = stateBeforePlayerMove,
                        stateAfterMove = currentBoardAfterPlayer,
                        playedMove = playedMove,
                        playedNotation = playedNotation
                    )
                }
            }
            if (!isActive) return@launch

            // 2) Resolve bot reply strength tier via AdaptiveMoveResponsePolicy
            val replyTier = AdaptiveMoveResponsePolicy.resolveTierForNextReply(
                mode = snapshot.botDifficultyMode,
                fixedTier = snapshot.fixedBotTier,
                lastPlayerMoveScore = assessment?.score1To10
            )
            val baseProfile = AdaptiveMoveResponsePolicy.profileForTier(
                tier = replyTier,
                resourceProfile = snapshot.engineResourceProfile
            )
            val responseProfile = if (snapshot.uciThinkTimeMs > 0L) {
                baseProfile.copy(maxThinkTimeMs = snapshot.uciThinkTimeMs)
            } else {
                baseProfile
            }
            val nativeOptions = NativeEngineOptions(
                resourceProfile = snapshot.engineResourceProfile,
                limitStrength = snapshot.uciLimitStrengthEnabled,
                uciElo = if (snapshot.uciLimitStrengthEnabled) snapshot.uciTargetElo else null,
                threads = snapshot.uciThreads,
                hashMb = snapshot.uciHashMb,
                multiPv = snapshot.uciMultiPv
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

            // 3) Run engine search on Dispatchers.Default with automatic runtime fallback to Kotlin
            val moveRequest = BotMoveRequest(
                boardState = currentBoardAfterPlayer,
                profile = responseProfile,
                nativeOptions = nativeOptions
            )
            var result = activeEngine.findBestMove(moveRequest)
            if (result == null && isActive && activeEngine.engineId == BotEngineId.STOCKFISH_JNI) {
                val sfStillAvailable = engineRegistry.isEngineAvailable(BotEngineId.STOCKFISH_JNI)
                val diag = engineRegistry.stockfishDiagnosticReason()
                _uiState.update {
                    it.copy(
                        isStockfishAvailable = sfStillAvailable,
                        stockfishDiagnosticNote = diag
                    )
                }
                showToast(diag ?: "موتور Stockfish 17 پاسخ نداد؛ موتور اختصاصی Kotlin جایگزین شد")
                result = engineRegistry.fallbackKotlinEngine.findBestMove(moveRequest)
            }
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
            var fallbackNotified = false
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
                var activeEngine = resolved.engine
                val moveRequest = BotMoveRequest(
                    boardState = currentBoard,
                    profile = activeConfig.toResponseProfile(),
                    nativeOptions = activeConfig.toNativeOptions()
                )

                val turnStartMs = System.currentTimeMillis()
                var result = activeEngine.findBestMove(moveRequest)

                if (result == null && isActive && activeEngine.engineId == BotEngineId.STOCKFISH_JNI) {
                    val sfStillAvailable = engineRegistry.isEngineAvailable(BotEngineId.STOCKFISH_JNI)
                    val diag = engineRegistry.stockfishDiagnosticReason()
                    _uiState.update {
                        it.copy(
                            isStockfishAvailable = sfStillAvailable,
                            stockfishDiagnosticNote = diag,
                            arenaWhiteName = it.whiteBotConfig.displayLabel(sfStillAvailable),
                            arenaBlackName = it.blackBotConfig.displayLabel(sfStillAvailable)
                        )
                    }
                    if (!fallbackNotified) {
                        fallbackNotified = true
                        showToast(diag ?: "Stockfish 17 پاسخ نداد؛ موتور Kotlin جایگزین شد")
                    }
                    activeEngine = engineRegistry.fallbackKotlinEngine
                    result = activeEngine.findBestMove(moveRequest)
                }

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
                    engineLabel = activeConfig.displayLabel(activeEngine.engineId == BotEngineId.STOCKFISH_JNI),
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
}
