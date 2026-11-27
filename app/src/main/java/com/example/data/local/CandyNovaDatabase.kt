package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LevelProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CandyNovaDatabase : RoomDatabase() {
    abstract fun levelProgressDao(): LevelProgressDao

    companion object {
        @Volatile
        private var INSTANCE: CandyNovaDatabase? = null

        fun getInstance(context: Context): CandyNovaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CandyNovaDatabase::class.java,
                    "candy_nova_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
