package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.bot.stockfish.StockfishNnueManager
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StockfishAssetsRobolectricTest {

    @Test
    fun officialStockfish17NnueNetworksAndGplv3LicenseAreBundledInAssets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(
            "Both official Stockfish 17 NNUE files must be bundled in assets/nnue/",
            StockfishNnueManager.hasBundledAssets(context)
        )
        val gplText = StockfishNnueManager.loadGplLicenseText(context)
        assertTrue(gplText.contains("GNU GENERAL PUBLIC LICENSE"))
        assertTrue(gplText.contains("Version 3"))
    }
}
