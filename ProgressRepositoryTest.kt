package com.example

import com.example.data.ProgressRepository
import com.example.data.local.LevelProgressDao
import com.example.data.local.LevelProgressEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeLevelProgressDao : LevelProgressDao {
    private val store = MutableStateFlow<Map<Int, LevelProgressEntity>>(emptyMap())

    override fun observeAllProgress(): Flow<List<LevelProgressEntity>> =
        store.map { it.values.sortedBy { e -> e.levelNumber } }

    override suspend fun getProgressForLevel(levelNumber: Int): LevelProgressEntity? =
        store.value[levelNumber]

    override suspend fun upsertProgress(progress: LevelProgressEntity) {
        store.value = store.value + (progress.levelNumber to progress)
    }

    override suspend fun insertIfMissing(progress: LevelProgressEntity) {
        if (!store.value.containsKey(progress.levelNumber)) {
            store.value = store.value + (progress.levelNumber to progress)
        }
    }

    override suspend fun clearAllProgress() {
        store.value = emptyMap()
    }
}

class ProgressRepositoryTest {

    @Test
    fun `progress repository unlocks next level, keeps best score, and resets cleanly`() = runTest {
        val repository = ProgressRepository(FakeLevelProgressDao())
        repository.ensureLevelOneUnlocked()

        val initial = repository.progressMap.first()
        assertTrue(initial[1]?.unlocked == true)
        assertFalse(initial[2]?.unlocked == true)

        val firstWinNewBest = repository.recordLevelWin(levelNumber = 1, score = 2400, starsEarned = 2)
        assertTrue(firstWinNewBest)

        val afterWin = repository.progressMap.first()
        assertEquals(2400, afterWin[1]?.highScore)
        assertEquals(2, afterWin[1]?.stars)
        assertTrue(afterWin[2]?.unlocked == true)

        val replayNewBest = repository.recordLevelWin(levelNumber = 1, score = 1500, starsEarned = 1)
        assertFalse(replayNewBest)
        val afterReplay = repository.progressMap.first()
        assertEquals(2400, afterReplay[1]?.highScore)
        assertEquals(2, afterReplay[1]?.stars)
        assertEquals(2, afterReplay[1]?.timesCompleted)

        repository.resetAllProgress()
        val afterReset = repository.progressMap.first()
        assertEquals(1, afterReset.size)
        assertTrue(afterReset[1]?.unlocked == true)
        assertEquals(0, afterReset[1]?.highScore)
    }
}
