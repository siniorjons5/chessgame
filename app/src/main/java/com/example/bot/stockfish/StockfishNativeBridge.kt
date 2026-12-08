package com.example.bot.stockfish

import android.util.Log

/**
 * Abstraction over the native Stockfish 17 UCI transport.
 * Production uses [StockfishNativeBridge] (JNI -> libstockfish_jni.so);
 * JVM unit tests can plug in a deterministic fake transport to verify the full UCI state machine.
 */
interface StockfishProcessTransport {
    fun isNativeLibraryLoaded(): Boolean
    fun lastLoadError(): String? = null
    fun start(workingDir: String): Boolean
    fun sendCommand(command: String): Boolean
    fun readLine(timeoutMs: Long): String?
    fun isRunning(): Boolean
    fun shutdown()
}

/**
 * Real Android JNI bridge to official Stockfish 17 compiled into `libstockfish_jni.so`.
 */
object StockfishNativeBridge : StockfishProcessTransport {

    private const val TAG = "StockfishJNI"

    @Volatile
    private var loadErrorMessage: String? = null

    private val libraryLoaded: Boolean = try {
        System.loadLibrary("stockfish_jni")
        loadErrorMessage = null
        true
    } catch (t: Throwable) {
        val reason = "${t::class.java.simpleName}: ${t.message ?: "unknown"}"
        loadErrorMessage = reason
        runCatching { Log.e(TAG, "Failed to load libstockfish_jni.so: $reason", t) }
        false
    }

    override fun isNativeLibraryLoaded(): Boolean = libraryLoaded

    override fun lastLoadError(): String? = loadErrorMessage

    override fun start(workingDir: String): Boolean {
        if (!libraryLoaded) return false
        return try {
            nativeStart(workingDir)
        } catch (t: Throwable) {
            loadErrorMessage = "nativeStart failed: ${t.message}"
            runCatching { Log.e(TAG, loadErrorMessage, t) }
            false
        }
    }

    override fun sendCommand(command: String): Boolean {
        if (!libraryLoaded) return false
        return try {
            nativeSendCommand(command)
        } catch (_: Throwable) {
            false
        }
    }

    override fun readLine(timeoutMs: Long): String? {
        if (!libraryLoaded) return null
        return try {
            nativeReadLine(timeoutMs)
        } catch (_: Throwable) {
            null
        }
    }

    override fun isRunning(): Boolean {
        if (!libraryLoaded) return false
        return try {
            nativeIsRunning()
        } catch (_: Throwable) {
            false
        }
    }

    override fun shutdown() {
        if (!libraryLoaded) return
        try {
            nativeShutdown()
        } catch (_: Throwable) {
            // Ignore native teardown failures
        }
    }

    private external fun nativeStart(workingDir: String): Boolean
    private external fun nativeSendCommand(command: String): Boolean
    private external fun nativeReadLine(timeoutMs: Long): String?
    private external fun nativeIsRunning(): Boolean
    private external fun nativeShutdown()
}
