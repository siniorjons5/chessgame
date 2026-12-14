package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        BotGameRecordEntity::class,
        MoveQualityLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class ChessLocalDatabase : RoomDatabase() {
    abstract fun playerProfileDao(): PlayerProfileDao
    abstract fun botGameHistoryDao(): BotGameHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: ChessLocalDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN preferredPieceSetId TEXT NOT NULL DEFAULT 'classic'"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN preferredWhitePieceColor INTEGER NOT NULL DEFAULT 3"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN preferredBlackPieceColor INTEGER NOT NULL DEFAULT 4"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN preferredPieceScale REAL NOT NULL DEFAULT 1.0"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN preferredWhitePieceArgb INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE player_profile ADD COLUMN preferredBlackPieceArgb INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getInstance(context: Context): ChessLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChessLocalDatabase::class.java,
                    "wifi_chess_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
