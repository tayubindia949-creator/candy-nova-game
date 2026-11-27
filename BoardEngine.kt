package com.example.game

import com.example.model.BlastKind
import com.example.model.BoardExplosion
import com.example.model.Candy
import com.example.model.CandyColor
import com.example.model.CellPos
import com.example.model.LevelConfig
import com.example.model.MatchGroup
import com.example.model.MoveHint
import com.example.model.SpecialType
import com.example.model.Tile
import kotlin.math.abs
import kotlin.random.Random

data class WaveResult(
    val grid: List<List<Tile>>,
    val scoreGained: Int,
    val colorsCleared: Map<CandyColor, Int>,
    val frostCleared: Int,
    val specialsTriggered: Int,
    val explosions: List<BoardExplosion>,
    val calloutText: String?,
    val clearedAny: Boolean
)

sealed interface SwapAttemptResult {
    data object Invalid : SwapAttemptResult
    data class Valid(val waveResult: WaveResult) : SwapAttemptResult
}

class BoardEngine(
    private val random: Random = Random.Default
) {
    companion object {
        const val BOARD_SIZE = 8
    }

    private var nextCandyId: Long = 1L
    private var nextEffectId: Long = 1L

    fun nextId(): Long = nextCandyId++
    private fun nextEffect(): Long = nextEffectId++

    fun createInitialBoard(level: LevelConfig): List<List<Tile>> {
        val grid = MutableList(BOARD_SIZE) { row ->
            MutableList(BOARD_SIZE) { col ->
                val pos = CellPos(row, col)
                val blocked = pos in level.blockedCells
                val ice = if (blocked) 0 else (level.initialFrostMap[pos] ?: 0)
                Tile(row = row, col = col, candy = null, iceLayer = ice, isBlocked = blocked)
            }
        }

        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (grid[r][c].isBlocked) continue
                val forbidden = mutableSetOf<CandyColor>()
                // Avoid horizontal 3-in-a-row
                if (c >= 2) {
                    val left1 = grid[r][c - 1].candy?.color
                    val left2 = grid[r][c - 2].candy?.color
                    if (left1 != null && left1 == left2) {
                        forbidden += left1
                    }
                }
                // Avoid vertical 3-in-a-row
                if (r >= 2) {
                    val up1 = grid[r - 1][c].candy?.color
                    val up2 = grid[r - 2][c].candy?.color
                    if (up1 != null && up1 == up2) {
                        forbidden += up1
                    }
                }
                val candidates = level.candyColors.filter { it !in forbidden }
                val chosenColor = (if (candidates.isNotEmpty()) candidates else level.candyColors)
                    .random(random)
                grid[r][c] = grid[r][c].copy(
                    candy = Candy(id = nextId(), color = chosenColor, special = SpecialType.NONE)
                )
            }
        }

        val immutable = grid.map { it.toList() }
        return if (findValidMoves(immutable).isEmpty()) {
            shuffleBoard(immutable, level.candyColors)
        } else {
            immutable
        }
    }

    fun areAdjacent(a: CellPos, b: CellPos): Boolean {
        val dr = abs(a.row - b.row)
        val dc = abs(a.col - b.col)
        return (dr == 1 && dc == 0) || (dr == 0 && dc == 1)
    }

    fun swapCandies(grid: List<List<Tile>>, a: CellPos, b: CellPos): List<List<Tile>> {
        val tileA = grid[a.row][a.col]
        val tileB = grid[b.row][b.col]
        return grid.mapIndexed { r, rowList ->
            rowList.mapIndexed { c, tile ->
                when {
                    r == a.row && c == a.col -> tile.copy(candy = tileB.candy)
                    r == b.row && c == b.col -> tile.copy(candy = tileA.candy)
                    else -> tile
                }
            }
        }
    }

    fun canSwap(grid: List<List<Tile>>, a: CellPos, b: CellPos): Boolean {
        if (!inBounds(a) || !inBounds(b) || !areAdjacent(a, b)) return false
        val tileA = grid[a.row][a.col]
        val tileB = grid[b.row][b.col]
        if (tileA.isBlocked || tileB.isBlocked) return false
        val candyA = tileA.candy ?: return false
        val candyB = tileB.candy ?: return false

        if (isSpecialSwapCombo(candyA, candyB)) return true
        val swapped = swapCandies(grid, a, b)
        return findMatches(swapped).isNotEmpty()
    }

    private fun isSpecialSwapCombo(a: Candy, b: Candy): Boolean {
        if (a.special == SpecialType.RAINBOW || b.special == SpecialType.RAINBOW) return true
        if (a.special != SpecialType.NONE && b.special != SpecialType.NONE) return true
        return false
    }

    fun findMatches(grid: List<List<Tile>>): List<MatchGroup> {
        val horizontalRuns = mutableListOf<List<CellPos>>()
        val verticalRuns = mutableListOf<List<CellPos>>()

        // Horizontal runs
        for (r in 0 until BOARD_SIZE) {
            var c = 0
            while (c < BOARD_SIZE) {
                val tile = grid[r][c]
                val candy = tile.candy
                if (tile.isBlocked || candy == null || candy.special == SpecialType.RAINBOW) {
                    c++
                    continue
                }
                val color = candy.color
                val run = mutableListOf(CellPos(r, c))
                var nc = c + 1
                while (nc < BOARD_SIZE) {
                    val nextTile = grid[r][nc]
                    val nextCandy = nextTile.candy
                    if (!nextTile.isBlocked && nextCandy != null &&
                        nextCandy.special != SpecialType.RAINBOW && nextCandy.color == color
                    ) {
                        run += CellPos(r, nc)
                        nc++
                    } else {
                        break
                    }
                }
                if (run.size >= 3) {
                    horizontalRuns += run
                }
                c = nc
            }
        }

        // Vertical runs
        for (c in 0 until BOARD_SIZE) {
            var r = 0
            while (r < BOARD_SIZE) {
                val tile = grid[r][c]
                val candy = tile.candy
                if (tile.isBlocked || candy == null || candy.special == SpecialType.RAINBOW) {
                    r++
                    continue
                }
                val color = candy.color
                val run = mutableListOf(CellPos(r, c))
                var nr = r + 1
                while (nr < BOARD_SIZE) {
                    val nextTile = grid[nr][c]
                    val nextCandy = nextTile.candy
                    if (!nextTile.isBlocked && nextCandy != null &&
                        nextCandy.special != SpecialType.RAINBOW && nextCandy.color == color
                    ) {
                        run += CellPos(nr, c)
                        nr++
                    } else {
                        break
                    }
                }
                if (run.size >= 3) {
                    verticalRuns += run
                }
                r = nr
            }
        }

        if (horizontalRuns.isEmpty() && verticalRuns.isEmpty()) return emptyList()

        // Merge intersecting runs of the same color into unified MatchGroups
        data class TaggedRun(val cells: Set<CellPos>, val color: CandyColor, val isHorizontal: Boolean, val length: Int)

        val allRuns = mutableListOf<TaggedRun>()
        horizontalRuns.forEach { run ->
            val color = grid[run.first().row][run.first().col].candy!!.color
            allRuns += TaggedRun(run.toSet(), color, isHorizontal = true, length = run.size)
        }
        verticalRuns.forEach { run ->
            val color = grid[run.first().row][run.first().col].candy!!.color
            allRuns += TaggedRun(run.toSet(), color, isHorizontal = false, length = run.size)
        }

        val visited = BooleanArray(allRuns.size)
        val mergedGroups = mutableListOf<MatchGroup>()

        for (i in allRuns.indices) {
            if (visited[i]) continue
            visited[i] = true
            val queue = ArrayDeque<Int>()
            queue.add(i)
            val combinedCells = mutableSetOf<CellPos>()
            val color = allRuns[i].color
            var maxH = 0
            var maxV = 0
            var hasH = false
            var hasV = false

            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                val cur = allRuns[idx]
                combinedCells.addAll(cur.cells)
                if (cur.isHorizontal) {
                    hasH = true
                    maxH = maxOf(maxH, cur.length)
                } else {
                    hasV = true
                    maxV = maxOf(maxV, cur.length)
                }
                for (j in allRuns.indices) {
                    if (!visited[j] && allRuns[j].color == color &&
                        allRuns[j].cells.any { it in cur.cells }
                    ) {
                        visited[j] = true
                        queue.add(j)
                    }
                }
            }
            mergedGroups += MatchGroup(
                cells = combinedCells,
                color = color,
                maxHorizontalRun = maxH,
                maxVerticalRun = maxV,
                hasIntersection = hasH && hasV
            )
        }

        return mergedGroups
    }

    fun executeSwap(
        grid: List<List<Tile>>,
        from: CellPos,
        to: CellPos
    ): SwapAttemptResult {
        if (!canSwap(grid, from, to)) return SwapAttemptResult.Invalid
        val swappedGrid = swapCandies(grid, from, to)
        val candyAtFrom = swappedGrid[from.row][from.col].candy!!
        val candyAtTo = swappedGrid[to.row][to.col].candy!!

        if (isSpecialSwapCombo(candyAtFrom, candyAtTo)) {
            val comboWave = executeSpecialCombo(swappedGrid, from, to, candyAtFrom, candyAtTo)
            return SwapAttemptResult.Valid(comboWave)
        }

        val matches = findMatches(swappedGrid)
        if (matches.isEmpty()) return SwapAttemptResult.Invalid
        val wave = resolveMatches(
            grid = swappedGrid,
            matches = matches,
            pivotPreferences = listOf(to, from),
            comboStep = 1
        )
        return SwapAttemptResult.Valid(wave)
    }

    private fun executeSpecialCombo(
        grid: List<List<Tile>>,
        posA: CellPos,
        posB: CellPos,
        candyA: Candy,
        candyB: Candy
    ): WaveResult {
        val workingGrid = grid.map { it.toMutableList() }
        val toClear = linkedSetOf<CellPos>()
        val detonationQueue = ArrayDeque<CellPos>()
        val visitedDetonations = mutableSetOf<CellPos>()
        val explosions = mutableListOf<BoardExplosion>()
        var specialsCount = 0
        var callout = "NOVA COMBO!"

        val rainbowPos: CellPos? = when {
            candyA.special == SpecialType.RAINBOW && candyB.special == SpecialType.RAINBOW -> null
            candyA.special == SpecialType.RAINBOW -> posA
            candyB.special == SpecialType.RAINBOW -> posB
            else -> null
        }

        when {
            // Double Rainbow -> Clear ENTIRE board!
            candyA.special == SpecialType.RAINBOW && candyB.special == SpecialType.RAINBOW -> {
                callout = "SUPERNOVA CLEAR!"
                specialsCount += 2
                val allCells = mutableListOf<CellPos>()
                for (r in 0 until BOARD_SIZE) {
                    for (c in 0 until BOARD_SIZE) {
                        val pos = CellPos(r, c)
                        if (!workingGrid[r][c].isBlocked) {
                            toClear += pos
                            allCells += pos
                            visitedDetonations += pos
                        }
                    }
                }
                explosions += BoardExplosion(
                    id = nextEffect(),
                    center = posB,
                    kind = BlastKind.MEGA_NOVA,
                    color = ColorRainbowAccent,
                    targetCells = allCells
                )
            }

            // Rainbow + Striped or Bomb -> Transform all candies of target color into that special and detonate!
            rainbowPos != null -> {
                val otherPos = if (rainbowPos == posA) posB else posA
                val otherCandy = if (rainbowPos == posA) candyB else candyA
                val targetColor = otherCandy.color
                toClear += rainbowPos
                visitedDetonations += rainbowPos
                specialsCount += 1

                val matchingCells = mutableListOf<CellPos>()
                for (r in 0 until BOARD_SIZE) {
                    for (c in 0 until BOARD_SIZE) {
                        val pos = CellPos(r, c)
                        val t = workingGrid[r][c]
                        if (!t.isBlocked && t.candy != null && t.candy.color == targetColor) {
                            matchingCells += pos
                        }
                    }
                }

                when (otherCandy.special) {
                    SpecialType.STRIPED_H, SpecialType.STRIPED_V -> {
                        callout = "PRISMATIC BEAMS!"
                        matchingCells.forEachIndexed { idx, cell ->
                            val c = workingGrid[cell.row][cell.col].candy!!
                            val stripeType = if (idx % 2 == 0) SpecialType.STRIPED_H else SpecialType.STRIPED_V
                            workingGrid[cell.row][cell.col] = workingGrid[cell.row][cell.col].copy(
                                candy = c.copy(special = stripeType)
                            )
                            toClear += cell
                            detonationQueue.add(cell)
                        }
                    }
                    SpecialType.BOMB -> {
                        callout = "STARBURST STORM!"
                        matchingCells.forEach { cell ->
                            val c = workingGrid[cell.row][cell.col].candy!!
                            workingGrid[cell.row][cell.col] = workingGrid[cell.row][cell.col].copy(
                                candy = c.copy(special = SpecialType.BOMB)
                            )
                            toClear += cell
                            detonationQueue.add(cell)
                        }
                    }
                    else -> {
                        callout = "PRISMATIC ZAP!"
                        matchingCells.forEach { cell ->
                            toClear += cell
                            val cellCandy = workingGrid[cell.row][cell.col].candy
                            if (cellCandy != null && cellCandy.special != SpecialType.NONE) {
                                detonationQueue.add(cell)
                            }
                        }
                    }
                }

                explosions += BoardExplosion(
                    id = nextEffect(),
                    center = rainbowPos,
                    kind = BlastKind.RAINBOW_ZAP,
                    color = targetColor.glowColor,
                    targetCells = matchingCells
                )
            }

            // Bomb + Bomb -> 5x5 Mega Bomb
            candyA.special == SpecialType.BOMB && candyB.special == SpecialType.BOMB -> {
                callout = "MEGA STARBURST!"
                specialsCount += 2
                visitedDetonations += posA
                visitedDetonations += posB
                val affected = mutableListOf<CellPos>()
                for (r in (posB.row - 2)..(posB.row + 2)) {
                    for (c in (posB.col - 2)..(posB.col + 2)) {
                        val pos = CellPos(r, c)
                        if (inBounds(pos) && !workingGrid[r][c].isBlocked) {
                            toClear += pos
                            affected += pos
                            if (pos != posA && pos != posB &&
                                (workingGrid[r][c].candy?.special ?: SpecialType.NONE) != SpecialType.NONE
                            ) {
                                detonationQueue.add(pos)
                            }
                        }
                    }
                }
                explosions += BoardExplosion(
                    id = nextEffect(),
                    center = posB,
                    kind = BlastKind.MEGA_NOVA,
                    color = candyB.color.glowColor,
                    targetCells = affected
                )
            }

            // Bomb + Striped -> 3-row + 3-column Giant Cross!
            (candyA.special == SpecialType.BOMB && (candyB.special == SpecialType.STRIPED_H || candyB.special == SpecialType.STRIPED_V)) ||
                (candyB.special == SpecialType.BOMB && (candyA.special == SpecialType.STRIPED_H || candyA.special == SpecialType.STRIPED_V)) -> {
                callout = "GALAXY CROSS!"
                specialsCount += 2
                visitedDetonations += posA
                visitedDetonations += posB
                val affected = mutableSetOf<CellPos>()
                for (dr in -1..1) {
                    val rr = posB.row + dr
                    if (rr in 0 until BOARD_SIZE) {
                        for (c in 0 until BOARD_SIZE) {
                            val pos = CellPos(rr, c)
                            if (!workingGrid[rr][c].isBlocked) {
                                toClear += pos
                                affected += pos
                            }
                        }
                    }
                }
                for (dc in -1..1) {
                    val cc = posB.col + dc
                    if (cc in 0 until BOARD_SIZE) {
                        for (r in 0 until BOARD_SIZE) {
                            val pos = CellPos(r, cc)
                            if (!workingGrid[r][cc].isBlocked) {
                                toClear += pos
                                affected += pos
                            }
                        }
                    }
                }
                affected.forEach { pos ->
                    if (pos != posA && pos != posB &&
                        (workingGrid[pos.row][pos.col].candy?.special ?: SpecialType.NONE) != SpecialType.NONE
                    ) {
                        detonationQueue.add(pos)
                    }
                }
                explosions += BoardExplosion(
                    id = nextEffect(),
                    center = posB,
                    kind = BlastKind.CROSS_BEAM,
                    color = candyB.color.glowColor,
                    targetCells = affected.toList()
                )
            }

            // Striped + Striped -> Cross Beam (Row + Col)
            else -> {
                callout = "NOVA CROSS!"
                specialsCount += 2
                visitedDetonations += posA
                visitedDetonations += posB
                val affected = mutableSetOf<CellPos>()
                for (c in 0 until BOARD_SIZE) {
                    val pos = CellPos(posB.row, c)
                    if (!workingGrid[pos.row][pos.col].isBlocked) {
                        toClear += pos
                        affected += pos
                    }
                }
                for (r in 0 until BOARD_SIZE) {
                    val pos = CellPos(r, posB.col)
                    if (!workingGrid[pos.row][pos.col].isBlocked) {
                        toClear += pos
                        affected += pos
                    }
                }
                affected.forEach { pos ->
                    if (pos != posA && pos != posB &&
                        (workingGrid[pos.row][pos.col].candy?.special ?: SpecialType.NONE) != SpecialType.NONE
                    ) {
                        detonationQueue.add(pos)
                    }
                }
                explosions += BoardExplosion(
                    id = nextEffect(),
                    center = posB,
                    kind = BlastKind.CROSS_BEAM,
                    color = candyB.color.glowColor,
                    targetCells = affected.toList()
                )
            }
        }

        val chainResult = processDetonationsAndClear(
            workingGrid = workingGrid,
            initialCleared = toClear,
            detonationQueue = detonationQueue,
            visitedDetonations = visitedDetonations,
            spawns = emptyMap(),
            explosions = explosions,
            initialSpecialsTriggered = specialsCount,
            comboStep = 1,
            calloutOverride = callout
        )
        return chainResult
    }

    fun resolveMatches(
        grid: List<List<Tile>>,
        matches: List<MatchGroup>,
        pivotPreferences: List<CellPos> = emptyList(),
        comboStep: Int = 1
    ): WaveResult {
        val workingGrid = grid.map { it.toMutableList() }
        val toClear = linkedSetOf<CellPos>()
        val spawns = mutableMapOf<CellPos, Candy>()
        val detonationQueue = ArrayDeque<CellPos>()
        val visitedDetonations = mutableSetOf<CellPos>()
        val explosions = mutableListOf<BoardExplosion>()

        for (group in matches) {
            toClear.addAll(group.cells)

            val spawnType = when {
                group.maxHorizontalRun >= 5 || group.maxVerticalRun >= 5 -> SpecialType.RAINBOW
                group.hasIntersection -> SpecialType.BOMB
                group.maxHorizontalRun == 4 -> SpecialType.STRIPED_V
                group.maxVerticalRun == 4 -> SpecialType.STRIPED_H
                else -> SpecialType.NONE
            }

            if (spawnType != SpecialType.NONE) {
                val pivot = pivotPreferences.firstOrNull { it in group.cells }
                    ?: group.cells.elementAt(group.cells.size / 2)
                spawns[pivot] = Candy(id = nextId(), color = group.color, special = spawnType)
            }
        }

        // Any existing special candy inside the cleared cells (that isn't replaced as a new spawn) triggers!
        for (pos in toClear) {
            val existingCandy = workingGrid[pos.row][pos.col].candy
            if (existingCandy != null && existingCandy.special != SpecialType.NONE) {
                detonationQueue.add(pos)
            }
        }

        val callout = when {
            spawns.values.any { it.special == SpecialType.RAINBOW } -> "PRISMATIC NOVA!"
            spawns.values.any { it.special == SpecialType.BOMB } -> "STARBURST!"
            comboStep >= 4 -> "COSMIC x$comboStep!"
            comboStep == 3 -> "SUPER x3!"
            comboStep == 2 -> "COMBO x2!"
            else -> null
        }

        return processDetonationsAndClear(
            workingGrid = workingGrid,
            initialCleared = toClear,
            detonationQueue = detonationQueue,
            visitedDetonations = visitedDetonations,
            spawns = spawns,
            explosions = explosions,
            initialSpecialsTriggered = 0,
            comboStep = comboStep,
            calloutOverride = callout
        )
    }

    private fun processDetonationsAndClear(
        workingGrid: List<MutableList<Tile>>,
        initialCleared: MutableSet<CellPos>,
        detonationQueue: ArrayDeque<CellPos>,
        visitedDetonations: MutableSet<CellPos>,
        spawns: Map<CellPos, Candy>,
        explosions: MutableList<BoardExplosion>,
        initialSpecialsTriggered: Int,
        comboStep: Int,
        calloutOverride: String?
    ): WaveResult {
        var specialsTriggered = initialSpecialsTriggered

        while (detonationQueue.isNotEmpty()) {
            val pos = detonationQueue.removeFirst()
            if (pos in visitedDetonations) continue
            visitedDetonations += pos

            val candy = workingGrid[pos.row][pos.col].candy ?: continue
            if (candy.special == SpecialType.NONE) continue
            specialsTriggered++

            val blasted = mutableListOf<CellPos>()
            val kind: BlastKind
            when (candy.special) {
                SpecialType.STRIPED_H -> {
                    kind = BlastKind.ROW_BEAM
                    for (c in 0 until BOARD_SIZE) {
                        val p = CellPos(pos.row, c)
                        if (!workingGrid[p.row][p.col].isBlocked) blasted += p
                    }
                }
                SpecialType.STRIPED_V -> {
                    kind = BlastKind.COL_BEAM
                    for (r in 0 until BOARD_SIZE) {
                        val p = CellPos(r, pos.col)
                        if (!workingGrid[p.row][p.col].isBlocked) blasted += p
                    }
                }
                SpecialType.BOMB -> {
                    kind = BlastKind.BOMB_RING
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            val p = CellPos(pos.row + dr, pos.col + dc)
                            if (inBounds(p) && !workingGrid[p.row][p.col].isBlocked) {
                                blasted += p
                            }
                        }
                    }
                }
                SpecialType.RAINBOW -> {
                    kind = BlastKind.RAINBOW_ZAP
                    // Pick most common color on board
                    val targetColor = findMostCommonColor(workingGrid) ?: candy.color
                    for (r in 0 until BOARD_SIZE) {
                        for (c in 0 until BOARD_SIZE) {
                            val p = CellPos(r, c)
                            val t = workingGrid[r][c]
                            if (!t.isBlocked && t.candy?.color == targetColor) {
                                blasted += p
                            }
                        }
                    }
                }
                SpecialType.NONE -> {
                    kind = BlastKind.POP
                }
            }

            explosions += BoardExplosion(
                id = nextEffect(),
                center = pos,
                kind = kind,
                color = candy.color.glowColor,
                targetCells = blasted
            )

            for (p in blasted) {
                initialCleared += p
                val hitCandy = workingGrid[p.row][p.col].candy
                if (hitCandy != null && hitCandy.special != SpecialType.NONE && p !in visitedDetonations) {
                    detonationQueue.add(p)
                }
            }
        }

        // Clear all marked cells and break 1 layer of frost
        val colorsCleared = mutableMapOf<CandyColor, Int>()
        var frostCleared = 0
        var clearedCandies = 0

        for (pos in initialCleared) {
            val tile = workingGrid[pos.row][pos.col]
            if (tile.isBlocked) continue

            val candy = tile.candy
            if (candy != null) {
                clearedCandies++
                colorsCleared[candy.color] = (colorsCleared[candy.color] ?: 0) + 1
            }

            val newIce = if (tile.iceLayer > 0) {
                frostCleared++
                tile.iceLayer - 1
            } else {
                0
            }

            workingGrid[pos.row][pos.col] = tile.copy(candy = null, iceLayer = newIce)

            if (candy != null && explosions.size < 16 && pos !in visitedDetonations) {
                explosions += BoardExplosion(
                    id = nextEffect(),
                    center = pos,
                    kind = BlastKind.POP,
                    color = candy.color.glowColor
                )
            }
        }

        // Place newly spawned special candies
        for ((pos, newSpecialCandy) in spawns) {
            val tile = workingGrid[pos.row][pos.col]
            if (!tile.isBlocked) {
                workingGrid[pos.row][pos.col] = tile.copy(candy = newSpecialCandy)
            }
        }

        val multiplier = 1f + (comboStep - 1) * 0.5f
        val rawScore = clearedCandies * 35 + specialsTriggered * 140 + frostCleared * 80 + spawns.size * 60
        val finalScore = (rawScore * multiplier).toInt()

        return WaveResult(
            grid = workingGrid.map { it.toList() },
            scoreGained = finalScore,
            colorsCleared = colorsCleared,
            frostCleared = frostCleared,
            specialsTriggered = specialsTriggered,
            explosions = explosions,
            calloutText = calloutOverride,
            clearedAny = clearedCandies > 0 || spawns.isNotEmpty()
        )
    }

    fun applyGravityAndRefill(
        grid: List<List<Tile>>,
        allowedColors: List<CandyColor>
    ): List<List<Tile>> {
        val working = grid.map { it.toMutableList() }

        for (c in 0 until BOARD_SIZE) {
            // Collect non-blocked segments between blocked cells or across the column
            var writeRow = BOARD_SIZE - 1
            while (writeRow >= 0) {
                if (working[writeRow][c].isBlocked) {
                    writeRow--
                    continue
                }
                if (working[writeRow][c].candy == null) {
                    // Find nearest candy above in this column without crossing a blocked cell?
                    // Actually, candies fall through/past blocked cells cleanly from top so gaps never stay empty!
                    var readRow = writeRow - 1
                    while (readRow >= 0 && (working[readRow][c].isBlocked || working[readRow][c].candy == null)) {
                        readRow--
                    }
                    if (readRow >= 0) {
                        val fallingCandy = working[readRow][c].candy
                        working[writeRow][c] = working[writeRow][c].copy(candy = fallingCandy)
                        working[readRow][c] = working[readRow][c].copy(candy = null)
                    } else {
                        // Spawn fresh candy at top
                        val freshColor = allowedColors.random(random)
                        working[writeRow][c] = working[writeRow][c].copy(
                            candy = Candy(id = nextId(), color = freshColor, special = SpecialType.NONE)
                        )
                    }
                }
                writeRow--
            }
        }
        return working.map { it.toList() }
    }

    fun findValidMoves(grid: List<List<Tile>>): List<MoveHint> {
        val hints = mutableListOf<MoveHint>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val pos = CellPos(r, c)
                if (grid[r][c].isBlocked || grid[r][c].candy == null) continue
                val right = CellPos(r, c + 1)
                if (inBounds(right) && canSwap(grid, pos, right)) {
                    hints += MoveHint(pos, right)
                }
                val down = CellPos(r + 1, c)
                if (inBounds(down) && canSwap(grid, pos, down)) {
                    hints += MoveHint(pos, down)
                }
            }
        }
        return hints
    }

    fun shuffleBoard(
        grid: List<List<Tile>>,
        allowedColors: List<CandyColor>
    ): List<List<Tile>> {
        val nonBlockedPositions = mutableListOf<CellPos>()
        val existingCandies = mutableListOf<Candy>()

        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val t = grid[r][c]
                if (!t.isBlocked && t.candy != null) {
                    nonBlockedPositions += CellPos(r, c)
                    existingCandies += t.candy
                }
            }
        }

        // Try shuffling existing candies up to 25 times for zero pre-matches and >= 1 valid move
        repeat(25) {
            val shuffled = existingCandies.shuffled(random)
            val candidate = grid.map { it.toMutableList() }
            nonBlockedPositions.forEachIndexed { index, pos ->
                candidate[pos.row][pos.col] = candidate[pos.row][pos.col].copy(candy = shuffled[index])
            }
            val immutable = candidate.map { it.toList() }
            if (findMatches(immutable).isEmpty() && findValidMoves(immutable).isNotEmpty()) {
                return immutable
            }
        }

        // Fallback: regenerate fresh candies while preserving ice & blocked cells & any specials
        val fallback = grid.map { it.toMutableList() }
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (fallback[r][c].isBlocked) continue
                val forbidden = mutableSetOf<CandyColor>()
                if (c >= 2) {
                    val l1 = fallback[r][c - 1].candy?.color
                    val l2 = fallback[r][c - 2].candy?.color
                    if (l1 != null && l1 == l2) forbidden += l1
                }
                if (r >= 2) {
                    val u1 = fallback[r - 1][c].candy?.color
                    val u2 = fallback[r - 2][c].candy?.color
                    if (u1 != null && u1 == u2) forbidden += u1
                }
                val choices = allowedColors.filter { it !in forbidden }.ifEmpty { allowedColors }
                val existingSpecial = fallback[r][c].candy?.special ?: SpecialType.NONE
                fallback[r][c] = fallback[r][c].copy(
                    candy = Candy(id = nextId(), color = choices.random(random), special = existingSpecial)
                )
            }
        }
        return fallback.map { it.toList() }
    }

    private fun findMostCommonColor(grid: List<List<Tile>>): CandyColor? {
        val counts = mutableMapOf<CandyColor, Int>()
        for (row in grid) {
            for (tile in row) {
                val c = tile.candy
                if (!tile.isBlocked && c != null && c.special != SpecialType.RAINBOW) {
                    counts[c.color] = (counts[c.color] ?: 0) + 1
                }
            }
        }
        return counts.maxByOrNull { it.value }?.key
    }

    private fun inBounds(pos: CellPos): Boolean =
        pos.row in 0 until BOARD_SIZE && pos.col in 0 until BOARD_SIZE

    private val ColorRainbowAccent = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
}
