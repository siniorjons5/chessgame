package com.example.bot.stockfish

/**
 * Abstraction over the native Stockfish 17 UCI transport.
 * Production uses [StockfishNativeBridge] (JNI -> libstockfish_jni.so);
 * JVM unit tests can plug in a deterministic fake transport to verify the full UCI state machine.
 */
interface StockfishProcessTransport {
    fun isNativeLibraryLoaded(): Boolean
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

    private val libraryLoaded: Boolean = try {
        System.loadLibrary("stockfish_jni")
        true
    } catch (_: Throwable) {
        false
    }

    override fun isNativeLibraryLoaded(): Boolean = libraryLoaded

    override fun start(workingDir: String): Boolean {
        if (!libraryLoaded) return false
        return try {
            nativeStart(workingDir)
        } catch (_: Throwable) {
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
