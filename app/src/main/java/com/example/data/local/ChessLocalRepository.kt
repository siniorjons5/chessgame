package com.example.data.local

import com.example.bot.adaptive.AdaptiveMoveResponsePolicy
import com.example.bot.adaptive.MoveQualityAssessment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class PendingMoveLog(
    val moveNumber: Int,
    val assessment: MoveQualityAssessment,
    val botResponseTier: Int
)

class ChessLocalRepository(
    private val profileDao: PlayerProfileDao,
    private val historyDao: BotGameHistoryDao
) {
    val profileFlow: Flow<PlayerProfileEntity> = profileDao.observeProfile()
        .map { it ?: PlayerProfileEntity() }

    val recentGamesFlow: Flow<List<BotGameRecordEntity>> = historyDao.observeRecentGames(20)

    suspend fun ensureInitialProfile(defaultName: String): PlayerProfileEntity {
        val existing = profileDao.getProfileOnce()
        if (existing != null) return existing
        val created = PlayerProfileEntity(playerName = defaultName)
        profileDao.upsertProfile(created)
        return created
    }

    suspend fun updateProfile(transform: (PlayerProfileEntity) -> PlayerProfileEntity): PlayerProfileEntity {
        val current = profileDao.getProfileOnce() ?: PlayerProfileEntity()
        val updated = transform(current)
        profileDao.upsertProfile(updated)
        return updated
    }

    suspend fun recordCompletedBotGame(
        engineId: String,
        difficultyMode: String,
        resourceProfile: String,
        playerColor: String,
        result: String, // WIN, DRAW, LOSS
        endReason: String,
        movesCount: Int,
        moveLogs: List<PendingMoveLog>,
        fallbackBotTier: Int
    ): BotGameRecordEntity {
        val currentProfile = profileDao.getProfileOnce() ?: PlayerProfileEntity()

        val avgMoveQuality = if (moveLogs.isNotEmpty()) {
            moveLogs.map { it.assessment.score1To10 }.average().toFloat()
        } else {
            0f
        }
        val avgBotTier = if (moveLogs.isNotEmpty()) {
            moveLogs.map { it.botResponseTier }.average().toFloat()
        } else {
            fallbackBotTier.toFloat()
        }

        val opponentElo = AdaptiveMoveResponsePolicy.approximateEloForTier(avgBotTier.toInt().coerceIn(1, 10))
        val actualScore = when (result) {
            "WIN" -> 1.0
            "DRAW" -> 0.5
            else -> 0.0
        }
        val eloDelta = AdaptiveMoveResponsePolicy.calculateEloDelta(
            playerElo = currentProfile.estimatedElo,
            opponentElo = opponentElo,
            actualScore = actualScore,
            gamesPlayed = currentProfile.gamesPlayed
        )
        val newElo = (currentProfile.estimatedElo + eloDelta).coerceIn(400, 2600)

        val prevTotalMoves = currentProfile.totalMovesEvaluated
        val newTotalMoves = prevTotalMoves + moveLogs.size
        val newGlobalAvgQuality = if (newTotalMoves > 0) {
            val prevWeighted = currentProfile.averageMoveQuality * prevTotalMoves
            val addedSum = moveLogs.sumOf { it.assessment.score1To10 }.toFloat()
            (prevWeighted + addedSum) / newTotalMoves
        } else {
            currentProfile.averageMoveQuality
        }

        val updatedProfile = currentProfile.copy(
            estimatedElo = newElo,
            gamesPlayed = currentProfile.gamesPlayed + 1,
            wins = currentProfile.wins + if (result == "WIN") 1 else 0,
            draws = currentProfile.draws + if (result == "DRAW") 1 else 0,
            losses = currentProfile.losses + if (result == "LOSS") 1 else 0,
            averageMoveQuality = newGlobalAvgQuality,
            totalMovesEvaluated = newTotalMoves
        )
        profileDao.upsertProfile(updatedProfile)

        val record = BotGameRecordEntity(
            engineId = engineId,
            difficultyMode = difficultyMode,
            resourceProfile = resourceProfile,
            playerColor = playerColor,
            result = result,
            endReason = endReason,
            movesCount = movesCount,
            averageMoveQuality = avgMoveQuality,
            averageBotTier = avgBotTier,
            eloDelta = eloDelta,
            eloAfter = newElo
        )
        val insertedGameId = historyDao.insertGame(record)
        if (moveLogs.isNotEmpty()) {
            historyDao.insertMoveLogs(
                moveLogs.map { log ->
                    MoveQualityLogEntity(
                        gameId = insertedGameId,
                        moveNumber = log.moveNumber,
                        moveUci = log.assessment.playedMoveUci,
                        moveNotation = log.assessment.playedMoveNotation,
                        qualityScore1To10 = log.assessment.score1To10,
                        cpLoss = log.assessment.cpLoss,
                        botResponseTier = log.botResponseTier
                    )
                }
            )
        }
        return record.copy(id = insertedGameId)
    }

    suspend fun getMoveLogsForGame(gameId: Long): List<MoveQualityLogEntity> {
        return historyDao.getMoveLogsForGame(gameId)
    }
}
