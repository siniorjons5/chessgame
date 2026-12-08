package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerProfileDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)
}

@Dao
interface BotGameHistoryDao {
    @Query("SELECT * FROM bot_game_records ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecentGames(limit: Int = 20): Flow<List<BotGameRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGame(record: BotGameRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoveLogs(logs: List<MoveQualityLogEntity>)

    @Query("SELECT * FROM move_quality_logs WHERE gameId = :gameId ORDER BY moveNumber ASC")
    suspend fun getMoveLogsForGame(gameId: Long): List<MoveQualityLogEntity>

    @Query("DELETE FROM bot_game_records")
    suspend fun clearGames()

    @Query("DELETE FROM move_quality_logs")
    suspend fun clearMoveLogs()
}
