package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.bot.adaptive.MoveQualityAssessment
import com.example.data.local.ChessLocalDatabase
import com.example.data.local.ChessLocalRepository
import com.example.data.local.PendingMoveLog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChessLocalRepositoryTest {

    private lateinit var database: ChessLocalDatabase
    private lateinit var repository: ChessLocalRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ChessLocalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ChessLocalRepository(
            profileDao = database.playerProfileDao(),
            historyDao = database.botGameHistoryDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun profileCreationAndUpdatesPersistLocally() = runBlocking {
        val initial = repository.ensureInitialProfile("آرش")
        assertEquals("آرش", initial.playerName)
        assertEquals(1200, initial.estimatedElo)

        repository.updateProfile {
            it.copy(
                preferredBotMode = "FIXED",
                preferredFixedTier = 8,
                preferredResourceProfile = "MAXIMUM_STRENGTH",
                preferredPieceSetId = "heroic_lion",
                preferredWhitePieceColor = 3,
                preferredBlackPieceColor = 0,
                preferredPieceScale = 1.12f,
                preferredWhitePieceArgb = 0xFF00BCD4L,
                preferredBlackPieceArgb = 0xFFE91E63L,
                soundEnabled = false,
                showThreatHighlights = false
            )
        }

        val observed = repository.profileFlow.first()
        assertEquals("آرش", observed.playerName)
        assertEquals("FIXED", observed.preferredBotMode)
        assertEquals(8, observed.preferredFixedTier)
        assertEquals("MAXIMUM_STRENGTH", observed.preferredResourceProfile)
        assertEquals("heroic_lion", observed.preferredPieceSetId)
        assertEquals(3, observed.preferredWhitePieceColor)
        assertEquals(0, observed.preferredBlackPieceColor)
        assertEquals(1.12f, observed.preferredPieceScale, 0.001f)
        assertEquals(0xFF00BCD4L, observed.preferredWhitePieceArgb)
        assertEquals(0xFFE91E63L, observed.preferredBlackPieceArgb)
        assertEquals(false, observed.soundEnabled)
        assertEquals(false, observed.showThreatHighlights)
    }

    @Test
    fun recordCompletedBotGamePersistsHistoryMoveLogsAndUpdatesElo() = runBlocking {
        repository.ensureInitialProfile("سارا")

        val logs = listOf(
            PendingMoveLog(
                moveNumber = 1,
                assessment = MoveQualityAssessment(9, 12, "عالی", "e2e4", "e2e4", "e4"),
                botResponseTier = 9
            ),
            PendingMoveLog(
                moveNumber = 2,
                assessment = MoveQualityAssessment(7, 55, "خوب", "g1f3", "d2d4", "Nf3"),
                botResponseTier = 7
            )
        )

        val savedGame = repository.recordCompletedBotGame(
            engineId = "KOTLIN_CUSTOM",
            difficultyMode = "ADAPTIVE",
            resourceProfile = "EFFICIENT_STRENGTH",
            playerColor = "WHITE",
            result = "WIN",
            endReason = "کیش و مات",
            movesCount = 24,
            moveLogs = logs,
            fallbackBotTier = 8
        )

        assertTrue(savedGame.id > 0L)
        assertTrue(savedGame.eloDelta > 0)
        assertEquals(8.0f, savedGame.averageMoveQuality, 0.01f)
        assertEquals(8.0f, savedGame.averageBotTier, 0.01f)

        val updatedProfile = repository.profileFlow.first()
        assertEquals(1, updatedProfile.gamesPlayed)
        assertEquals(1, updatedProfile.wins)
        assertEquals(0, updatedProfile.losses)
        assertEquals(savedGame.eloAfter, updatedProfile.estimatedElo)
        assertEquals(8.0f, updatedProfile.averageMoveQuality, 0.01f)
        assertEquals(2, updatedProfile.totalMovesEvaluated)

        val recentGames = repository.recentGamesFlow.first()
        assertEquals(1, recentGames.size)
        assertEquals(savedGame.id, recentGames.first().id)

        val persistedMoveLogs = repository.getMoveLogsForGame(savedGame.id)
        assertEquals(2, persistedMoveLogs.size)
        assertEquals("e2e4", persistedMoveLogs[0].moveUci)
        assertEquals(9, persistedMoveLogs[0].qualityScore1To10)
        assertEquals("g1f3", persistedMoveLogs[1].moveUci)
        assertEquals(7, persistedMoveLogs[1].botResponseTier)
    }
}
