package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val playerName: String = "بازیکن",
    val estimatedElo: Int = 1200,
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val averageMoveQuality: Float = 0f,
    val totalMovesEvaluated: Int = 0,
    val preferredEngineId: String = "KOTLIN_CUSTOM",
    val preferredBotMode: String = "ADAPTIVE",
    val preferredFixedTier: Int = 5,
    val preferredResourceProfile: String = "EFFICIENT_STRENGTH",
    val preferredBoardTheme: Int = 0,
    val preferredPieceSetId: String = "classic",
    val preferredWhitePieceColor: Int = 3,
    val preferredBlackPieceColor: Int = 4,
    val preferredPieceScale: Float = 1.0f,
    val preferredWhitePieceArgb: Long = 0L,
    val preferredBlackPieceArgb: Long = 0L,
    val soundEnabled: Boolean = true,
    val showThreatHighlights: Boolean = true
)

@Entity(tableName = "bot_game_records")
data class BotGameRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMs: Long = System.currentTimeMillis(),
    val engineId: String,
    val difficultyMode: String,
    val resourceProfile: String,
    val playerColor: String,
    val result: String, // WIN, DRAW, LOSS
    val endReason: String,
    val movesCount: Int,
    val averageMoveQuality: Float,
    val averageBotTier: Float,
    val eloDelta: Int,
    val eloAfter: Int
)

@Entity(tableName = "move_quality_logs")
data class MoveQualityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val gameId: Long,
    val moveNumber: Int,
    val moveUci: String,
    val moveNotation: String,
    val qualityScore1To10: Int,
    val cpLoss: Int,
    val botResponseTier: Int
)
