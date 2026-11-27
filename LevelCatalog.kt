package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.model.CandyColor
import com.example.model.CellPos
import com.example.model.LevelConfig
import com.example.model.LevelObjective
import com.example.model.WorldTheme

object LevelCatalog {

    const val TOTAL_LEVELS = 120
    const val LEVELS_PER_WORLD = 20

    val worlds: List<WorldTheme> = listOf(
        WorldTheme(
            index = 0,
            name = "Sugar Nebula",
            subtitle = "Sweet Stardust",
            accentColor = Color(0xFFFF4D94),
            secondaryAccent = Color(0xFFFFC300)
        ),
        WorldTheme(
            index = 1,
            name = "Frost Comets",
            subtitle = "Crystal Icing",
            accentColor = Color(0xFF2CE6FF),
            secondaryAccent = Color(0xFF7B61FF)
        ),
        WorldTheme(
            index = 2,
            name = "Citrus Orbit",
            subtitle = "Solar Flare",
            accentColor = Color(0xFFFF9F1C),
            secondaryAccent = Color(0xFF19E68C)
        ),
        WorldTheme(
            index = 3,
            name = "Amethyst Rift",
            subtitle = "Void Asteroids",
            accentColor = Color(0xFFB552FF),
            secondaryAccent = Color(0xFFFF4D94)
        ),
        WorldTheme(
            index = 4,
            name = "Prismatic Core",
            subtitle = "Rainbow Matrix",
            accentColor = Color(0xFF19E68C),
            secondaryAccent = Color(0xFF2CE6FF)
        ),
        WorldTheme(
            index = 5,
            name = "Supernova Galaxy",
            subtitle = "Grand Finale",
            accentColor = Color(0xFFFFC93C),
            secondaryAccent = Color(0xFFFF3366)
        )
    )

    val allLevels: List<LevelConfig> by lazy {
        (1..TOTAL_LEVELS).map { generateLevel(it) }
    }

    fun getLevel(levelNumber: Int): LevelConfig {
        val clamped = levelNumber.coerceIn(1, TOTAL_LEVELS)
        return allLevels[clamped - 1]
    }

    fun getWorldForLevel(levelNumber: Int): WorldTheme {
        val worldIndex = ((levelNumber - 1) / LEVELS_PER_WORLD).coerceIn(0, worlds.lastIndex)
        return worlds[worldIndex]
    }

    private fun generateLevel(level: Int): LevelConfig {
        val worldIndex = (level - 1) / LEVELS_PER_WORLD
        val levelInWorld = (level - 1) % LEVELS_PER_WORLD

        // Palette size scales from 4 colors in early levels -> 5 -> 6 in advanced worlds
        val paletteSize = when {
            level <= 6 -> 4
            level <= 45 -> 5
            level % 4 == 0 && level <= 70 -> 5
            else -> 6
        }
        val colorOffset = (level - 1) % CandyColor.entries.size
        val allColors = CandyColor.entries
        val levelColors = List(paletteSize) { i ->
            allColors[(colorOffset + i) % allColors.size]
        }

        val blocked = buildBlockedPattern(level, worldIndex, levelInWorld)
        val frostMap = buildFrostPattern(level, worldIndex, levelInWorld, blocked)

        val moves = computeMovesLimit(level, worldIndex, frostMap.size, blocked.size)
        val baseScore = 1100 + level * 220 + (worldIndex * 350)
        val twoStar = (baseScore * 1.45f).toInt()
        val threeStar = (baseScore * 1.95f).toInt()

        val objectives = buildObjectives(
            level = level,
            worldIndex = worldIndex,
            colors = levelColors,
            frostMap = frostMap,
            baseScore = baseScore
        )

        return LevelConfig(
            levelNumber = level,
            worldIndex = worldIndex,
            movesLimit = moves,
            candyColors = levelColors,
            objectives = objectives,
            oneStarScore = baseScore,
            twoStarScore = twoStar,
            threeStarScore = threeStar,
            initialFrostMap = frostMap,
            blockedCells = blocked
        )
    }

    private fun computeMovesLimit(
        level: Int,
        worldIndex: Int,
        frostTileCount: Int,
        blockedCount: Int
    ): Int {
        val base = when (worldIndex) {
            0 -> 18 + (level % 5)
            1 -> 20 + (level % 6)
            2 -> 21 + (level % 6)
            3 -> 22 + (level % 5)
            4 -> 22 + (level % 6)
            else -> 24 + (level % 6)
        }
        val frostBonus = if (frostTileCount > 12) 3 else if (frostTileCount > 0) 1 else 0
        val tightModifier = if (level % 5 == 0) -1 else 0
        return (base + frostBonus + tightModifier - (blockedCount / 10)).coerceIn(16, 32)
    }

    private fun buildObjectives(
        level: Int,
        worldIndex: Int,
        colors: List<CandyColor>,
        frostMap: Map<CellPos, Int>,
        baseScore: Int
    ): List<LevelObjective> {
        val objectives = mutableListOf<LevelObjective>()
        val totalFrostLayers = frostMap.values.sum()

        if (totalFrostLayers > 0) {
            objectives += LevelObjective.ClearFrost(totalFrostLayers)
        }

        when {
            level == 1 -> {
                objectives += LevelObjective.TargetScore(baseScore)
            }
            level % 7 == 0 -> {
                val targetSpecials = (3 + worldIndex).coerceAtMost(8)
                objectives += LevelObjective.TriggerSpecials(targetSpecials)
                if (totalFrostLayers == 0) {
                    objectives += LevelObjective.TargetScore(baseScore)
                }
            }
            level % 2 == 0 -> {
                val c1 = colors[0]
                val count1 = 14 + (level / 4).coerceAtMost(24)
                objectives += LevelObjective.CollectColor(c1, count1)
                if (worldIndex >= 2 && colors.size >= 2) {
                    val c2 = colors[1]
                    val count2 = 12 + (level / 5).coerceAtMost(20)
                    objectives += LevelObjective.CollectColor(c2, count2)
                } else if (totalFrostLayers == 0) {
                    objectives += LevelObjective.TargetScore((baseScore * 0.9f).toInt())
                }
            }
            else -> {
                if (totalFrostLayers == 0) {
                    objectives += LevelObjective.TargetScore(baseScore)
                    if (worldIndex >= 1) {
                        val c1 = colors[level % colors.size]
                        objectives += LevelObjective.CollectColor(c1, 14 + (level / 5).coerceAtMost(22))
                    }
                } else {
                    val c1 = colors[level % colors.size]
                    objectives += LevelObjective.CollectColor(c1, 12 + (level / 6).coerceAtMost(18))
                }
            }
        }
        return objectives
    }

    private fun buildBlockedPattern(
        level: Int,
        worldIndex: Int,
        levelInWorld: Int
    ): Set<CellPos> {
        // World 0 and 1 keep clean full 8x8 boards so players ease into mechanics
        if (worldIndex < 2) return emptySet()
        if (level % 3 != 0 && worldIndex < 4) return emptySet()

        val patternIndex = (levelInWorld + worldIndex) % 6
        return when (patternIndex) {
            0 -> setOf(
                CellPos(0, 0), CellPos(0, 7),
                CellPos(7, 0), CellPos(7, 7)
            )
            1 -> setOf(
                CellPos(3, 3), CellPos(3, 4),
                CellPos(4, 3), CellPos(4, 4)
            )
            2 -> setOf(
                CellPos(2, 0), CellPos(5, 0),
                CellPos(2, 7), CellPos(5, 7)
            )
            3 -> setOf(
                CellPos(0, 3), CellPos(0, 4),
                CellPos(7, 3), CellPos(7, 4)
            )
            4 -> setOf(
                CellPos(1, 1), CellPos(1, 6),
                CellPos(6, 1), CellPos(6, 6)
            )
            else -> emptySet()
        }
    }

    private fun buildFrostPattern(
        level: Int,
        worldIndex: Int,
        levelInWorld: Int,
        blocked: Set<CellPos>
    ): Map<CellPos, Int> {
        // Introduce Frost starting at Level 10 and prominently from World 1 onward
        if (level < 10) return emptyMap()
        if (worldIndex == 0 && level % 3 != 0) return emptyMap()
        if (worldIndex >= 2 && level % 3 == 1 && level % 2 != 0) return emptyMap()

        val result = mutableMapOf<CellPos, Int>()
        val layers = if (worldIndex >= 3 && level % 2 == 0) 2 else 1

        when ((levelInWorld + worldIndex) % 5) {
            0 -> {
                // Bottom two rows frost
                for (r in 6..7) for (c in 1..6) {
                    val pos = CellPos(r, c)
                    if (pos !in blocked) result[pos] = layers
                }
            }
            1 -> {
                // Center diamond frost
                for (r in 2..5) for (c in 2..5) {
                    val pos = CellPos(r, c)
                    if (pos !in blocked && (r == 2 || r == 5 || c == 2 || c == 5)) {
                        result[pos] = layers
                    }
                }
            }
            2 -> {
                // Checkerboard center frost
                for (r in 2..5) for (c in 1..6) {
                    val pos = CellPos(r, c)
                    if (pos !in blocked && (r + c) % 2 == 0) {
                        result[pos] = layers
                    }
                }
            }
            3 -> {
                // Twin columns frost
                for (r in 1..6) for (c in listOf(2, 5)) {
                    val pos = CellPos(r, c)
                    if (pos !in blocked) result[pos] = layers
                }
            }
            else -> {
                // Diagonal cross frost
                for (i in 1..6) {
                    val p1 = CellPos(i, i)
                    val p2 = CellPos(i, 7 - i)
                    if (p1 !in blocked) result[p1] = layers
                    if (p2 !in blocked) result[p2] = layers
                }
            }
        }
        return result
    }
}
