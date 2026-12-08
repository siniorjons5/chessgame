package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

data class DiscoveredRoom(
    val serviceName: String,
    val displayHostName: String,
    val timeControlSeconds: Int,
    val hostIp: String,
    val port: Int
)

data class HostRoomInfo(
    val ipAddress: String,
    val port: Int,
    val roomLabel: String
)

sealed class WifiConnectionState {
    data object Idle : WifiConnectionState()
    data class Hosting(val roomInfo: HostRoomInfo) : WifiConnectionState()
    data object Scanning : WifiConnectionState()
    data class Connecting(val targetLabel: String) : WifiConnectionState()
    data class Connected(val isHost: Boolean, val peerAddress: String) : WifiConnectionState()
    data class Error(val message: String) : WifiConnectionState()
}

class WifiChessManager(private val appContext: Context) {

    companion object {
        private const val SERVICE_TYPE = "_wifichess._tcp."
        private const val SERVICE_PREFIX = "WChess_"
        private const val CONNECT_TIMEOUT_MS = 6000
        private const val HEARTBEAT_INTERVAL_MS = 5000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val callbackExecutor = Executors.newSingleThreadExecutor()

    private val _connectionState = MutableStateFlow<WifiConnectionState>(WifiConnectionState.Idle)
    val connectionState: StateFlow<WifiConnectionState> = _connectionState.asStateFlow()

    private val _discoveredRooms = MutableStateFlow<List<DiscoveredRoom>>(emptyList())
    val discoveredRooms: StateFlow<List<DiscoveredRoom>> = _discoveredRooms.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<WifiMessage>(extraBufferCapacity = 64)
    val incomingMessages: SharedFlow<WifiMessage> = _incomingMessages.asSharedFlow()

    private val _disconnectedEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val disconnectedEvents: SharedFlow<String> = _disconnectedEvents.asSharedFlow()

    private var multicastLock: WifiManager.MulticastLock? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var registeredServiceName: String? = null
    private val resolveMutex = Mutex()
    private val activeInfoCallbacks = mutableListOf<Any>()

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var writer: BufferedWriter? = null
    private val writeMutex = Mutex()

    private var acceptJob: Job? = null
    private var readerJob: Job? = null
    private var heartbeatJob: Job? = null
    @Volatile
    private var intentionalClose = false

    fun startHosting(hostName: String, timeControlSeconds: Int) {
        stopAll(emitDisconnect = false)
        intentionalClose = false

        acceptJob = scope.launch {
            try {
                val srv = ServerSocket(0)
                srv.reuseAddress = true
                serverSocket = srv
                val boundPort = srv.localPort
                val localIp = WifiNetworkUtils.getLocalWifiIpAddress() ?: "127.0.0.1"

                val safeName = sanitizeForServiceName(hostName)
                val advertisedName = "${SERVICE_PREFIX}${safeName}_${timeControlSeconds}"
                registerNsdService(advertisedName, boundPort)

                val info = HostRoomInfo(
                    ipAddress = localIp,
                    port = boundPort,
                    roomLabel = hostName.ifBlank { "میزبان" }
                )
                _connectionState.value = WifiConnectionState.Hosting(info)

                val acceptedSocket = srv.accept()
                unregisterNsdService()
                runCatching { srv.close() }
                serverSocket = null

                setupConnectedSocket(acceptedSocket, isHost = true)
            } catch (e: Exception) {
                if (!intentionalClose) {
                    _connectionState.value = WifiConnectionState.Error(
                        "خطا در راه‌اندازی اتاق وای‌فای: ${e.localizedMessage ?: "شبکه در دسترس نیست"}"
                    )
                }
            }
        }
    }

    fun startDiscovery() {
        stopAll(emitDisconnect = false)
        intentionalClose = false
        _discoveredRooms.value = emptyList()
        _connectionState.value = WifiConnectionState.Scanning

        acquireMulticastLock()
        val manager = nsdManager ?: return

        val listener = object : NsdManager.DiscoveryListener {
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                runCatching { manager.stopServiceDiscovery(this) }
            }

            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {
                runCatching { manager.stopServiceDiscovery(this) }
            }

            override fun onDiscoveryStarted(serviceType: String?) {}
            override fun onDiscoveryStopped(serviceType: String?) {}

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.contains("_wifichess")) return
                if (serviceInfo.serviceName == registeredServiceName) return
                resolveDiscoveredService(serviceInfo)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                _discoveredRooms.value = _discoveredRooms.value.filterNot {
                    it.serviceName == serviceInfo.serviceName
                }
            }
        }
        discoveryListener = listener
        runCatching {
            manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    fun connectToRoom(hostIp: String, port: Int, targetLabel: String = "$hostIp:$port") {
        stopDiscoveryOnly()
        closeSocketsOnly()
        intentionalClose = false
        _connectionState.value = WifiConnectionState.Connecting(targetLabel)

        scope.launch {
            try {
                val socket = Socket()
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(hostIp.trim(), port), CONNECT_TIMEOUT_MS)
                setupConnectedSocket(socket, isHost = false)
            } catch (e: Exception) {
                if (!intentionalClose) {
                    _connectionState.value = WifiConnectionState.Error(
                        "اتصال به $hostIp:$port ناموفق بود. از یکسان بودن وای‌فای و درستی پورت مطمئن شوید."
                    )
                }
            }
        }
    }

    fun sendMessage(message: WifiMessage) {
        scope.launch {
            writeMutex.withLock {
                try {
                    val w = writer ?: return@withLock
                    w.write(WifiProtocol.encode(message))
                    w.newLine()
                    w.flush()
                } catch (_: Exception) {
                    if (!intentionalClose) {
                        handleUnexpectedDisconnect("ارتباط شبکه با حریف قطع شد")
                    }
                }
            }
        }
    }

    fun stopAll(emitDisconnect: Boolean = false) {
        intentionalClose = true
        acceptJob?.cancel()
        acceptJob = null
        readerJob?.cancel()
        readerJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null

        unregisterNsdService()
        stopDiscoveryOnly()
        closeSocketsOnly()
        releaseMulticastLock()

        _discoveredRooms.value = emptyList()
        _connectionState.value = WifiConnectionState.Idle
        if (emitDisconnect) {
            _disconnectedEvents.tryEmit("اتصال بسته شد")
        }
    }

    fun release() {
        stopAll(emitDisconnect = false)
        callbackExecutor.shutdownNow()
        scope.cancel()
    }

    private fun setupConnectedSocket(socket: Socket, isHost: Boolean) {
        socket.tcpNoDelay = true
        clientSocket = socket
        writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
        val peerAddr = socket.inetAddress?.hostAddress ?: "LAN"
        _connectionState.value = WifiConnectionState.Connected(isHost = isHost, peerAddress = peerAddr)

        readerJob = scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    val msg = WifiProtocol.decode(line)
                    if (msg != null) {
                        if (msg is WifiMessage.Ping) {
                            sendMessage(WifiMessage.Pong)
                        } else if (msg !is WifiMessage.Pong) {
                            _incomingMessages.emit(msg)
                        }
                    }
                }
                if (!intentionalClose) {
                    handleUnexpectedDisconnect("حریف از بازی خارج شد یا وای‌فای قطع شد")
                }
            } catch (_: Exception) {
                if (!intentionalClose) {
                    handleUnexpectedDisconnect("ارتباط وای‌فای با حریف قطع شد")
                }
            }
        }

        heartbeatJob = scope.launch {
            while (isActive) {
                delay(HEARTBEAT_INTERVAL_MS)
                sendMessage(WifiMessage.Ping)
            }
        }
    }

    private fun handleUnexpectedDisconnect(reason: String) {
        closeSocketsOnly()
        heartbeatJob?.cancel()
        heartbeatJob = null
        _connectionState.value = WifiConnectionState.Error(reason)
        _disconnectedEvents.tryEmit(reason)
    }

    private fun registerNsdService(serviceName: String, port: Int) {
        acquireMulticastLock()
        val manager = nsdManager ?: return
        val info = NsdServiceInfo().apply {
            this.serviceName = serviceName
            this.serviceType = SERVICE_TYPE
            this.port = port
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(nsdServiceInfo: NsdServiceInfo) {
                registeredServiceName = nsdServiceInfo.serviceName
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {}
            override fun onServiceUnregistered(arg0: NsdServiceInfo?) {}
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {}
        }
        registrationListener = listener
        runCatching {
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        val manager = nsdManager ?: return
        val listener = registrationListener ?: return
        registrationListener = null
        registeredServiceName = null
        runCatching { manager.unregisterService(listener) }
    }

    private fun stopDiscoveryOnly() {
        val manager = nsdManager
        if (manager != null) {
            discoveryListener?.let { listener ->
                runCatching { manager.stopServiceDiscovery(listener) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                synchronized(activeInfoCallbacks) {
                    for (cb in activeInfoCallbacks) {
                        runCatching {
                            manager.unregisterServiceInfoCallback(cb as NsdManager.ServiceInfoCallback)
                        }
                    }
                    activeInfoCallbacks.clear()
                }
            }
        }
        discoveryListener = null
    }

    private fun resolveDiscoveredService(serviceInfo: NsdServiceInfo) {
        val manager = nsdManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val callback = object : NsdManager.ServiceInfoCallback {
                override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {}
                override fun onServiceUpdated(info: NsdServiceInfo) {
                    val ip = info.hostAddresses
                        .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
                        ?.hostAddress
                        ?: info.hostAddresses.firstOrNull()?.hostAddress
                        ?: return
                    addOrUpdateDiscoveredRoom(info.serviceName, ip, info.port)
                }

                override fun onServiceLost() {
                    _discoveredRooms.value = _discoveredRooms.value.filterNot {
                        it.serviceName == serviceInfo.serviceName
                    }
                }

                override fun onServiceInfoCallbackUnregistered() {}
            }
            synchronized(activeInfoCallbacks) { activeInfoCallbacks.add(callback) }
            runCatching {
                manager.registerServiceInfoCallback(serviceInfo, callbackExecutor, callback)
            }
        } else {
            scope.launch {
                resolveMutex.withLock {
                    @Suppress("DEPRECATION")
                    runCatching {
                        manager.resolveService(
                            serviceInfo,
                            object : NsdManager.ResolveListener {
                                override fun onResolveFailed(info: NsdServiceInfo?, errorCode: Int) {}
                                override fun onServiceResolved(info: NsdServiceInfo) {
                                    @Suppress("DEPRECATION")
                                    val ip = info.host?.hostAddress ?: return
                                    addOrUpdateDiscoveredRoom(info.serviceName, ip, info.port)
                                }
                            }
                        )
                    }
                    delay(250)
                }
            }
        }
    }

    private fun addOrUpdateDiscoveredRoom(serviceName: String, ip: String, port: Int) {
        if (port <= 0) return
        val (displayName, timeSec) = parseServiceMetadata(serviceName)
        val room = DiscoveredRoom(
            serviceName = serviceName,
            displayHostName = displayName,
            timeControlSeconds = timeSec,
            hostIp = ip,
            port = port
        )
        val current = _discoveredRooms.value.filterNot {
            it.serviceName == serviceName || (it.hostIp == ip && it.port == port)
        }
        _discoveredRooms.value = current + room
    }

    private fun parseServiceMetadata(serviceName: String): Pair<String, Int> {
        val stripped = serviceName.removePrefix(SERVICE_PREFIX)
        val lastUnderscore = stripped.lastIndexOf('_')
        if (lastUnderscore > 0) {
            val maybeTime = stripped.substring(lastUnderscore + 1).toIntOrNull()
            if (maybeTime != null) {
                val rawName = stripped.substring(0, lastUnderscore).replace('-', ' ').trim()
                return (rawName.ifBlank { "اتاق شطرنج" }) to maybeTime
            }
        }
        return stripped.ifBlank { "اتاق شطرنج" } to 600
    }

    private fun sanitizeForServiceName(name: String): String {
        val cleaned = name.trim()
            .replace("_", "-")
            .replace(" ", "-")
            .take(18)
        return cleaned.ifBlank { "Host" }
    }

    private fun closeSocketsOnly() {
        runCatching { writer?.close() }
        writer = null
        runCatching { clientSocket?.close() }
        clientSocket = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                multicastLock = wifiManager?.createMulticastLock("WifiChessNsdLock")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) {
                multicastLock?.acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
    }
}
