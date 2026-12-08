package com.example.viewmodel

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chess.BoardState
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.network.DiscoveredRoom
import com.example.network.WifiChessManager
import com.example.network.WifiConnectionState
import com.example.network.WifiMessage
import com.example.network.WifiNetworkUtils
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.BoardThemes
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
    GAME
}

enum class GameMode {
    WIFI_HOST,
    WIFI_GUEST,
    LOCAL_PASS_AND_PLAY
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

data class QuickChatBubble(
    val senderName: String,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ChessUiState(
    val screen: AppScreen = AppScreen.LOBBY,
    val playerName: String = defaultDeviceDisplayName(),
    val opponentName: String = "حریف",
    val colorPreference: ColorPreference = ColorPreference.WHITE,
    val timeControlSeconds: Int = 600, // 10 min default, 0 = unlimited
    val gameMode: GameMode = GameMode.LOCAL_PASS_AND_PLAY,
    val localPlayerColor: PieceColor = PieceColor.WHITE,
    val boardFlipped: Boolean = false,
    val boardThemeIndex: Int = 0,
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
    val latestChat: QuickChatBubble? = null,
    val opponentDisconnected: Boolean = false,
    val waitingForOfferResponse: Boolean = false
) {
    val activeBoardPalette: BoardPalette
        get() = BoardThemes[boardThemeIndex.coerceIn(0, BoardThemes.lastIndex)]

    val isWifiGame: Boolean
        get() = gameMode == GameMode.WIFI_HOST || gameMode == GameMode.WIFI_GUEST

    val canLocalPlayerMoveNow: Boolean
        get() = !boardState.status.isGameOver &&
            !opponentDisconnected &&
            (!isWifiGame || boardState.turn == localPlayerColor)
}

private fun defaultDeviceDisplayName(): String {
    val model = Build.MODEL?.trim().orEmpty()
    return if (model.isNotEmpty() && model.length <= 16) model else "بازیکن"
}

class ChessViewModel(application: Application) : AndroidViewModel(application) {

    private val wifiManager = WifiChessManager(application.applicationContext)

    private val _uiState = MutableStateFlow(ChessUiState())
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    private var clockJob: Job? = null
    private var chatDismissJob: Job? = null
    private var toastDismissJob: Job? = null

    init {
        refreshNetworkStatus()

        viewModelScope.launch {
            wifiManager.connectionState.collect { connState ->
                _uiState.update { it.copy(connectionState = connState) }
                if (connState is WifiConnectionState.Connected && !connState.isHost) {
                    // Guest sends HELLO immediately upon TCP connection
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
        _uiState.update { it.copy(playerName = name.take(20)) }
    }

    fun updateColorPreference(pref: ColorPreference) {
        _uiState.update { it.copy(colorPreference = pref) }
    }

    fun updateTimeControl(seconds: Int) {
        _uiState.update { it.copy(timeControlSeconds = seconds) }
    }

    fun cycleBoardTheme() {
        _uiState.update {
            it.copy(boardThemeIndex = (it.boardThemeIndex + 1) % BoardThemes.size)
        }
    }

    fun selectBoardTheme(index: Int) {
        _uiState.update {
            it.copy(boardThemeIndex = index.coerceIn(0, BoardThemes.lastIndex))
        }
    }

    fun openHostWifiScreen() {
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
        refreshNetworkStatus()
        _uiState.update { it.copy(screen = AppScreen.JOIN_WIFI, opponentDisconnected = false) }
        wifiManager.startDiscovery()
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

    fun startLocalPassAndPlay() {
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
                latestChat = null,
                waitingForOfferResponse = false
            )
        }
        startClockIfNeeded()
    }

    fun navigateBackToLobby() {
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
                latestChat = null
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

        // If tapping a legal destination for currently selected piece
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

        // Otherwise select own piece on tapped square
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
        val nextBoard = ChessEngine.applyMove(current.boardState, from, to, promotion) ?: return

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
        }
    }

    fun resignGame() {
        val state = _uiState.value
        if (state.boardState.status.isGameOver) return

        val resigningColor = if (state.isWifiGame) state.localPlayerColor else state.boardState.turn
        val winner = resigningColor.opposite
        stopClock()
        _uiState.update {
            it.copy(
                boardState = it.boardState.copy(status = GameStatus.Resigned(winner)),
                selectedSquare = null,
                legalMovesForSelected = emptyList()
            )
        }
        if (state.isWifiGame) {
            wifiManager.sendMessage(WifiMessage.Resign)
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
            stopClock()
            _uiState.update {
                it.copy(boardState = it.boardState.copy(status = GameStatus.DrawByAgreement))
            }
        }
    }

    fun requestUndo() {
        val state = _uiState.value
        if (state.boardState.previousState == null || state.boardState.status.isGameOver) return
        if (state.isWifiGame) {
            wifiManager.sendMessage(WifiMessage.UndoOffer)
            _uiState.update { it.copy(waitingForOfferResponse = true) }
            showToast("درخواست بازگشت حرکت ارسال شد")
        } else {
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

    fun requestRematch() {
        val state = _uiState.value
        if (state.isWifiGame) {
            if (state.opponentDisconnected) {
                showToast("حریف قطع شده است؛ به منو برگردید")
                return
            }
            wifiManager.sendMessage(WifiMessage.RematchOffer)
            _uiState.update { it.copy(waitingForOfferResponse = true) }
            showToast("درخواست بازی مجدد ارسال شد")
        } else {
            startLocalPassAndPlay()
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

    fun sendQuickChat(message: String) {
        val state = _uiState.value
        if (!state.isWifiGame || state.opponentDisconnected) return
        wifiManager.sendMessage(WifiMessage.QuickChat(message))
        showChatBubble(senderName = state.playerName.ifBlank { "شما" }, text = message)
    }

    private fun handleIncomingWifiMessage(message: WifiMessage) {
        val state = _uiState.value
        when (message) {
            is WifiMessage.Hello -> {
                // Host receives guest's HELLO -> determine colors and send GAME_START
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
                // Guest receives GAME_START from host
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
                    showChatBubble(senderName = state.opponentName, text = message.text)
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
                latestChat = null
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
                if (current.screen != AppScreen.GAME || current.boardState.status.isGameOver || current.opponentDisconnected) {
                    continue
                }
                // Wait until at least 1 ply has been played before ticking the clock (fair opening start)
                if (current.boardState.history.isEmpty()) continue

                if (current.boardState.turn == PieceColor.WHITE) {
                    val remaining = (current.whiteTimeMs - elapsed).coerceAtLeast(0L)
                    if (remaining == 0L) {
                        _uiState.update {
                            it.copy(
                                whiteTimeMs = 0L,
                                boardState = it.boardState.copy(status = GameStatus.Timeout(PieceColor.BLACK))
                            )
                        }
                        break
                    } else {
                        _uiState.update { it.copy(whiteTimeMs = remaining) }
                    }
                } else {
                    val remaining = (current.blackTimeMs - elapsed).coerceAtLeast(0L)
                    if (remaining == 0L) {
                        _uiState.update {
                            it.copy(
                                blackTimeMs = 0L,
                                boardState = it.boardState.copy(status = GameStatus.Timeout(PieceColor.WHITE))
                            )
                        }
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

    private fun showToast(message: String) {
        toastDismissJob?.cancel()
        _uiState.update { it.copy(statusToast = message) }
        toastDismissJob = viewModelScope.launch {
            delay(3200L)
            _uiState.update { it.copy(statusToast = null) }
        }
    }

    private fun showChatBubble(senderName: String, text: String) {
        chatDismissJob?.cancel()
        _uiState.update { it.copy(latestChat = QuickChatBubble(senderName, text)) }
        chatDismissJob = viewModelScope.launch {
            delay(4200L)
            _uiState.update { it.copy(latestChat = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopClock()
        wifiManager.release()
    }
}
