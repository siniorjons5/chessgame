package com.example.bot.stockfish

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Manages extraction and SHA-256 verification of the official Stockfish 17 NNUE network files
 * bundled in `assets/nnue/` and the official GPLv3 license notice in `assets/licenses/`.
 */
object StockfishNnueManager {

    const val STOCKFISH_VERSION_LABEL = "Stockfish 17 (sf_17)"
    const val STOCKFISH_REPO_URL = "https://github.com/official-stockfish/Stockfish"
    const val BIG_NET_NAME = "nn-1111cefa1111.nnue"
    const val BIG_NET_SHA256_PREFIX = "1111cefa1111"
    const val SMALL_NET_NAME = "nn-37f18f62d772.nnue"
    const val SMALL_NET_SHA256_PREFIX = "37f18f62d772"

    private const val ASSETS_NNUE_DIR = "nnue"
    private const val ASSETS_GPL_PATH = "licenses/STOCKFISH_GPLv3.txt"
    private const val MIN_REQUIRED_FREE_BYTES = 95L * 1024L * 1024L // ~95 MB safety margin

    /**
     * Verifies directly that both official Stockfish 17 NNUE files exist and are readable in APK assets.
     */
    fun hasBundledAssets(context: Context): Boolean = diagnoseBundledAssets(context) == null

    fun diagnoseBundledAssets(context: Context): String? {
        val missing = mutableListOf<String>()
        for (name in listOf(BIG_NET_NAME, SMALL_NET_NAME)) {
            val ok = try {
                context.assets.open("$ASSETS_NNUE_DIR/$name").use { true }
            } catch (_: Throwable) {
                false
            }
            if (!ok) missing.add(name)
        }
        return if (missing.isEmpty()) {
            null
        } else {
            "فایل شبکه NNUE در APK یافت نشد: ${missing.joinToString(", ")}"
        }
    }

    /**
     * Extracts and SHA-256 verifies both official Stockfish 17 NNUE files into `filesDir/nnue/`.
     * Uses atomic temp-file replacement so partial writes never corrupt the networks.
     * Returns the verified directory or `null` if extraction or verification fails.
     */
    @Synchronized
    fun ensureExtractedAndVerified(context: Context): File? {
        return try {
            val targetDir = File(context.filesDir, "nnue")
            if (!targetDir.exists() && !targetDir.mkdirs()) return null

            val bigOk = ensureSingleNetwork(context, targetDir, BIG_NET_NAME, BIG_NET_SHA256_PREFIX)
            val smallOk = ensureSingleNetwork(context, targetDir, SMALL_NET_NAME, SMALL_NET_SHA256_PREFIX)
            if (bigOk && smallOk) targetDir else null
        } catch (_: Throwable) {
            null
        }
    }

    private fun ensureSingleNetwork(
        context: Context,
        targetDir: File,
        fileName: String,
        expectedShaPrefix: String
    ): Boolean {
        val targetFile = File(targetDir, fileName)
        if (targetFile.exists() && targetFile.length() > 100_000L) {
            if (sha256HexPrefix(targetFile) == expectedShaPrefix) {
                return true
            }
            targetFile.delete()
        }

        if (targetDir.usableSpace < MIN_REQUIRED_FREE_BYTES) {
            return false
        }

        val tempFile = File(targetDir, "$fileName.tmp")
        if (tempFile.exists()) tempFile.delete()

        val digest = MessageDigest.getInstance("SHA-256")
        context.assets.open("$ASSETS_NNUE_DIR/$fileName").use { input ->
            FileOutputStream(tempFile).use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                    output.write(buffer, 0, read)
                }
                output.flush()
            }
        }

        val actualPrefix = digest.digest().take(6).joinToString("") { "%02x".format(it) }
        if (actualPrefix != expectedShaPrefix) {
            tempFile.delete()
            return false
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.delete()
            return false
        }
        return true
    }

    private fun sha256HexPrefix(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().take(6).joinToString("") { "%02x".format(it) }
    }

    fun loadGplLicenseText(context: Context): String {
        return try {
            context.assets.open(ASSETS_GPL_PATH).bufferedReader().use { it.readText() }
        } catch (_: Throwable) {
            "GNU General Public License v3.0 — https://www.gnu.org/licenses/gpl-3.0.txt"
        }
    }
}
