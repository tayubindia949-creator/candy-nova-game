package com.example

import com.example.game.BoardEngine
import com.example.game.LevelCatalog
import com.example.game.SwapAttemptResult
import com.example.model.Candy
import com.example.model.CandyColor
import com.example.model.CellPos
import com.example.model.SpecialType
import com.example.model.Tile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BoardEngineTest {

    private val engine = BoardEngine(Random(1234L))

    private fun buildGridFromPattern(
        rows: List<String>,
        iceMap: Map<CellPos, Int> = emptyMap(),
        specials: Map<CellPos, SpecialType> = emptyMap()
    ): List<List<Tile>> {
        val charToColor = mapOf(
            'R' to CandyColor.RUBY,
            'C' to CandyColor.CITRUS,
            'M' to CandyColor.MINT,
            'S' to CandyColor.SAPPHIRE,
            'A' to CandyColor.AMETHYST,
            'P' to CandyColor.PEACH
        )
        var id = 1L
        return List(8) { r ->
            List(8) { c ->
                val ch = rows[r][c]
                val pos = CellPos(r, c)
                val color = charToColor.getValue(ch)
                val sp = specials[pos] ?: SpecialType.NONE
                Tile(
                    row = r,
                    col = c,
                    candy = Candy(id = id++, color = color, special = sp),
                    iceLayer = iceMap[pos] ?: 0
                )
            }
        }
    }

    private fun checkerboardGrid(): MutableList<String> {
        // Alternating pattern with zero 3-in-a-row matches
        val rowA = "RCMSRCMS"
        val rowB = "APRCAPRC"
        val rowC = "MSAPMSAP"
        return mutableListOf(rowA, rowB, rowC, rowA, rowB, rowC, rowA, rowB)
    }

    @Test
    fun `level catalog contains 120 valid levels`() {
        assertEquals(120, LevelCatalog.allLevels.size)
        LevelCatalog.allLevels.forEach { level ->
            assertTrue("Level ${level.levelNumber} needs objectives", level.objectives.isNotEmpty())
            assertTrue("Level ${level.levelNumber} needs moves", level.movesLimit > 0)
            assertTrue(level.candyColors.size >= 4)
            assertTrue(level.oneStarScore < level.twoStarScore)
            assertTrue(level.twoStarScore < level.threeStarScore)
        }
    }

    @Test
    fun `initial board has no pre-matches and at least one valid move`() {
        for (lvl in listOf(1, 15, 35, 75, 120)) {
            val config = LevelCatalog.getLevel(lvl)
            val board = engine.createInitialBoard(config)
            assertEquals(8, board.size)
            assertTrue(engine.findMatches(board).isEmpty())
            assertTrue(engine.findValidMoves(board).isNotEmpty())
        }
    }

    @Test
    fun `swap forming 4-match creates striped candy and clears frost`() {
        val rows = checkerboardGrid()
        // Set up row 0: R R C R and put R at (1, 2) so swapping (0,2)<->(1,2) makes RRRR!
        rows[0] = "RRCRMSAP"
        rows[1] = "AMRSMCSA"
        val grid = buildGridFromPattern(
            rows = rows,
            iceMap = mapOf(CellPos(0, 0) to 2, CellPos(0, 1) to 1)
        )

        val res = engine.executeSwap(grid, CellPos(1, 2), CellPos(0, 2))
        assertTrue(res is SwapAttemptResult.Valid)
        val wave = (res as SwapAttemptResult.Valid).waveResult

        // Spawned striped candy at (0, 2)
        val spawned = wave.grid[0][2].candy
        assertNotNull(spawned)
        assertEquals(SpecialType.STRIPED_V, spawned?.special)
        assertEquals(CandyColor.RUBY, spawned?.color)

        // Frost layers decremented by 1
        assertEquals(1, wave.grid[0][0].iceLayer)
        assertEquals(0, wave.grid[0][1].iceLayer)
        assertEquals(2, wave.frostCleared)
    }

    @Test
    fun `swap forming 5-match creates rainbow core`() {
        val rows = checkerboardGrid()
        rows[2] = "RRCRRMSA"
        rows[3] = "AMRSACMS"
        val grid = buildGridFromPattern(rows)

        val res = engine.executeSwap(grid, CellPos(3, 2), CellPos(2, 2))
        assertTrue(res is SwapAttemptResult.Valid)
        val wave = (res as SwapAttemptResult.Valid).waveResult

        val spawned = wave.grid[2][2].candy
        assertNotNull(spawned)
        assertEquals(SpecialType.RAINBOW, spawned?.special)
    }

    @Test
    fun `swap forming L-shape intersection creates starburst bomb`() {
        val rows = checkerboardGrid()
        // Row 0: R R C ... Col 2: (1,2)=R, (2,2)=R, and swap (0,3)=R into (0,2)
        rows[0] = "RRCRMSAP"
        rows[1] = "AMRSMCSA"
        rows[2] = "SCRPMASC"
        val grid = buildGridFromPattern(rows)

        // Swap (0,3) R with (0,2) C -> Row 0 has (0,0),(0,1),(0,2) R and Col 2 has (0,2),(1,2),(2,2) R
        val res = engine.executeSwap(grid, CellPos(0, 3), CellPos(0, 2))
        assertTrue(res is SwapAttemptResult.Valid)
        val wave = (res as SwapAttemptResult.Valid).waveResult

        val spawned = wave.grid[0][2].candy
        assertNotNull(spawned)
        assertEquals(SpecialType.BOMB, spawned?.special)
    }

    @Test
    fun `rainbow plus rainbow clears entire 8x8 board`() {
        val grid = buildGridFromPattern(
            rows = checkerboardGrid(),
            specials = mapOf(
                CellPos(3, 3) to SpecialType.RAINBOW,
                CellPos(3, 4) to SpecialType.RAINBOW
            )
        )
        val res = engine.executeSwap(grid, CellPos(3, 3), CellPos(3, 4))
        assertTrue(res is SwapAttemptResult.Valid)
        val wave = (res as SwapAttemptResult.Valid).waveResult

        for (r in 0 until 8) {
            for (c in 0 until 8) {
                assertNull(wave.grid[r][c].candy)
            }
        }
    }

    @Test
    fun `striped plus striped clears full row and full column`() {
        val grid = buildGridFromPattern(
            rows = checkerboardGrid(),
            specials = mapOf(
                CellPos(4, 4) to SpecialType.STRIPED_H,
                CellPos(4, 5) to SpecialType.STRIPED_V
            )
        )
        val res = engine.executeSwap(grid, CellPos(4, 4), CellPos(4, 5))
        assertTrue(res is SwapAttemptResult.Valid)
        val wave = (res as SwapAttemptResult.Valid).waveResult

        for (c in 0 until 8) {
            assertNull(wave.grid[4][c].candy)
        }
        for (r in 0 until 8) {
            assertNull(wave.grid[r][5].candy)
        }
    }

    @Test
    fun `gravity and refill drops upper candies down and fills all gaps`() {
        val rows = checkerboardGrid()
        rows[0] = "RRRMSAPC"
        val grid = buildGridFromPattern(rows)

        val matches = engine.findMatches(grid)
        assertFalse(matches.isEmpty())
        val wave = engine.resolveMatches(grid, matches)
        // Row 0 cols 0,1,2 cleared
        assertNull(wave.grid[0][0].candy)

        // Now clear a bottom block manually to verify gravity pulls row 0..4 down
        val withGap = wave.grid.mapIndexed { r, rowList ->
            rowList.mapIndexed { c, tile ->
                if (r in 5..7 && c == 6) tile.copy(candy = null) else tile
            }
        }
        val expectedFallingCandy = withGap[4][6].candy
        val refilled = engine.applyGravityAndRefill(withGap, CandyColor.entries)

        assertEquals(expectedFallingCandy?.id, refilled[7][6].candy?.id)
        for (r in 0 until 8) {
            for (c in 0 until 8) {
                assertNotNull(refilled[r][c].candy)
            }
        }
    }

    @Test
    fun `invalid non-matching swap returns Invalid`() {
        val grid = buildGridFromPattern(checkerboardGrid())
        val res = engine.executeSwap(grid, CellPos(0, 0), CellPos(0, 1))
        assertTrue(res is SwapAttemptResult.Invalid)
    }

    @Test
    fun `rainbow plus striped converts matching color candies and triggers line blasts`() {
        val rows = checkerboardGrid()
        val grid = buildGridFromPattern(
            rows = rows,
            specials = mapOf(
                CellPos(3, 3) to SpecialType.RAINBOW,
                CellPos(3, 4) to SpecialType.STRIPED_H
            )
        )
        val res = engine.executeSwap(grid, CellPos(3, 3), CellPos(3, 4))
        assertTrue(res is SwapAttemptResult.Valid)
        val wave = (res as SwapAttemptResult.Valid).waveResult
        assertTrue(wave.specialsTriggered >= 2)
        assertTrue(wave.scoreGained > 500)
    }

    @Test
    fun `bomb plus bomb clears 5x5 starburst region`() {
        val grid = buildGridFromPattern(
            rows = checkerboardGrid(),
            specials = mapOf(
                CellPos(4, 3) to SpecialType.BOMB,
                CellPos(4, 4) to SpecialType.BOMB
            )
        )
        val res = engine.executeSwap(grid, CellPos(4, 3), CellPos(4, 4))
        assertTrue(res is SwapAttemptResult.Valid)
        val wave = (res as SwapAttemptResult.Valid).waveResult
        for (r in 2..6) {
            for (c in 2..6) {
                assertNull("Expected ($r,$c) cleared by 5x5 bomb blast", wave.grid[r][c].candy)
            }
        }
    }

    @Test
    fun `shuffleBoard produces valid board with no pre-matches and at least one valid move`() {
        val config = LevelCatalog.getLevel(1)
        val initial = engine.createInitialBoard(config)
        val shuffled = engine.shuffleBoard(initial, config.candyColors)
        assertTrue(engine.findMatches(shuffled).isEmpty())
        assertTrue(engine.findValidMoves(shuffled).isNotEmpty())
    }
}
