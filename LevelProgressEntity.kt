package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelNumber: Int,
    val unlocked: Boolean,
    val stars: Int,
    val highScore: Int,
    val timesCompleted: Int,
    val updatedAt: Long = System.currentTimeMillis()
)
