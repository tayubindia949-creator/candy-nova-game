package com.example.model

import androidx.compose.ui.graphics.Color

sealed interface LevelObjective {
    data class TargetScore(val target: Int) : LevelObjective
    data class CollectColor(val color: CandyColor, val targetCount: Int) : LevelObjective
    data class ClearFrost(val totalFrostTiles: Int) : LevelObjective
    data class TriggerSpecials(val targetCount: Int) : LevelObjective
}

data class WorldTheme(
    val index: Int,
    val name: String,
    val subtitle: String,
    val accentColor: Color,
    val secondaryAccent: Color
)

data class LevelConfig(
    val levelNumber: Int,
    val worldIndex: Int,
    val movesLimit: Int,
    val candyColors: List<CandyColor>,
    val objectives: List<LevelObjective>,
    val oneStarScore: Int,
    val twoStarScore: Int,
    val threeStarScore: Int,
    val initialFrostMap: Map<CellPos, Int> = emptyMap(),
    val blockedCells: Set<CellPos> = emptySet()
)

data class ObjectiveProgress(
    val objective: LevelObjective,
    val current: Int,
    val target: Int
) {
    val isCompleted: Boolean get() = current >= target
    val fraction: Float get() = if (target <= 0) 1f else (current.toFloat() / target).coerceIn(0f, 1f)
}
