package com.example.data

import com.example.data.local.LevelProgressDao
import com.example.data.local.LevelProgressEntity
import com.example.game.LevelCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProgressRepository(
    private val dao: LevelProgressDao
) {
    val progressMap: Flow<Map<Int, LevelProgressEntity>> =
        dao.observeAllProgress().map { list ->
            val map = list.associateBy { it.levelNumber }.toMutableMap()
            if (!map.containsKey(1)) {
                map[1] = LevelProgressEntity(
                    levelNumber = 1,
                    unlocked = true,
                    stars = 0,
                    highScore = 0,
                    timesCompleted = 0
                )
            }
            map.toMap()
        }

    suspend fun ensureLevelOneUnlocked() {
        dao.insertIfMissing(
            LevelProgressEntity(
                levelNumber = 1,
                unlocked = true,
                stars = 0,
                highScore = 0,
                timesCompleted = 0
            )
        )
    }

    suspend fun recordLevelWin(
        levelNumber: Int,
        score: Int,
        starsEarned: Int
    ): Boolean {
        val clampedStars = starsEarned.coerceIn(1, 3)
        val existing = dao.getProgressForLevel(levelNumber)
        val isNewBest = existing == null || score > existing.highScore
        val updated = LevelProgressEntity(
            levelNumber = levelNumber,
            unlocked = true,
            stars = maxOf(existing?.stars ?: 0, clampedStars),
            highScore = maxOf(existing?.highScore ?: 0, score),
            timesCompleted = (existing?.timesCompleted ?: 0) + 1,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProgress(updated)

        val nextLevel = levelNumber + 1
        if (nextLevel <= LevelCatalog.TOTAL_LEVELS) {
            dao.insertIfMissing(
                LevelProgressEntity(
                    levelNumber = nextLevel,
                    unlocked = true,
                    stars = 0,
                    highScore = 0,
                    timesCompleted = 0
                )
            )
        }
        return isNewBest
    }

    suspend fun resetAllProgress() {
        dao.clearAllProgress()
        ensureLevelOneUnlocked()
    }
}
