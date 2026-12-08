package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        BotGameRecordEntity::class,
        MoveQualityLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ChessLocalDatabase : RoomDatabase() {
    abstract fun playerProfileDao(): PlayerProfileDao
    abstract fun botGameHistoryDao(): BotGameHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: ChessLocalDatabase? = null

        fun getInstance(context: Context): ChessLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChessLocalDatabase::class.java,
                    "wifi_chess_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
