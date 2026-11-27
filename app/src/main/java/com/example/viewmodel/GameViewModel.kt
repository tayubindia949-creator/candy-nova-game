package com.example.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import android.app.Activity
import com.example.data.ProgressRepository
import com.example.monetization.AdPlacement
import com.example.monetization.AdPlacementProvider
import com.example.game.BoardEngine
import com.example.game.LevelCatalog
import com.example.game.SwapAttemptResult
import com.example.game.WaveResult
import com.example.model.BoardExplosion
import com.example.model.CandyColor
import com.example.model.CellPos
import com.example.model.FloatingCallout
import com.example.model.LevelConfig
import com.example.model.LevelObjective
import com.example.model.MoveHint
import com.example.model.ObjectiveProgress
import com.example.model.Tile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GamePhase {
    IDLE,
    BUSY,
    WON,
    LOST
}

data class GameUiState(
    val levelConfig: LevelConfig,
    val grid: List<List<Tile>>,
    val score: Int = 0,
    val movesLeft: Int = levelConfig.movesLimit,
    val colorsCleared: Map<CandyColor, Int> = emptyMap(),
    val frostRemaining: Int = 0,
    val initialFrostTotal: Int = 0,
    val specialsTriggered: Int = 0,
    val selectedCell: CellPos? = null,
    val invalidSwapPair: Pair<CellPos, CellPos>? = null,
    val explosions: List<BoardExplosion> = emptyList(),
    val callout: FloatingCallout? = null,
    val hint: MoveHint? = null,
    val showShuffleBanner: Boolean = false,
    val phase: GamePhase = GamePhase.IDLE,
    val starsEarned: Int = 0,
    val isNewHighScore: Boolean = false,
    val previousBestScore: Int = 0,
    val novaBonus: Int = 0,
    val objectiveProgressList: List<ObjectiveProgress> = emptyList(),
    val extraMovesUsed: Boolean = false
)

class GameViewModel(
    initialLevelNumber: Int,
    private val progressRepository: ProgressRepository,
    private val soundEngine: SoundEngine,
    private val adPlacementProvider: AdPlacementProvider
) : ViewModel() {

    private val engine = BoardEngine()
    private val _uiState = MutableStateFlow(buildInitialState(LevelCatalog.getLevel(initialLevelNumber)))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var hintJob: Job? = null
    private var calloutIdCounter = 1L

    init {
        loadLevel(initialLevelNumber)
    }

    fun showInterstitialAd(activity: Activity) {
        if (adPlacementProvider.isReady(AdPlacement.LEVEL_INTERSTITIAL)) {
            adPlacementProvider.showAd(activity, AdPlacement.LEVEL_INTERSTITIAL) { }
        }
    }

    fun watchAdForExtraMoves(activity: Activity) {
        val state = _uiState.value
        if (state.phase != GamePhase.LOST || state.extraMovesUsed) return
        if (!adPlacementProvider.isReady(AdPlacement.EXTRA_MOVES_REWARDED)) {
            // Ads are still loading; ask provider to attempt a show/load without granting a reward.
            adPlacementProvider.showAd(activity, AdPlacement.EXTRA_MOVES_REWARDED) { rewarded ->
                if (rewarded) grantExtraMoves()
            }
            return
        }
        adPlacementProvider.showAd(activity, AdPlacement.EXTRA_MOVES_REWARDED) { rewarded ->
            if (rewarded) grantExtraMoves()
        }
    }

    private fun grantExtraMoves() {
        val state = _uiState.value
        if (state.phase != GamePhase.LOST || state.extraMovesUsed) return
        _uiState.update {
            it.copy(
                movesLeft = 5,
                phase = GamePhase.IDLE,
                extraMovesUsed = true,
                selectedCell = null,
                hint = null
            )
        }
        scheduleHintTimer()
    }

    fun loadLevel(levelNumber: Int) {
        hintJob?.cancel()
        val config = LevelCatalog.getLevel(levelNumber)
        _uiState.value = buildInitialState(config)
        viewModelScope.launch {
            val prevBest = progressRepository.progressMap.firstOrNull()
                ?.get(levelNumber)?.highScore ?: 0
            _uiState.update { it.copy(previousBestScore = prevBest) }
        }
        scheduleHintTimer()
    }

    fun setPreviousBestScore(best: Int) {
        _uiState.update { it.copy(previousBestScore = best) }
    }

    private fun buildInitialState(config: LevelConfig): GameUiState {
        val board = engine.createInitialBoard(config)
        val totalFrost = board.sumOf { row -> row.sumOf { it.iceLayer } }
        val base = GameUiState(
            levelConfig = config,
            grid = board,
            score = 0,
            movesLeft = config.movesLimit,
            frostRemaining = totalFrost,
            initialFrostTotal = totalFrost
        )
        return base.copy(objectiveProgressList = computeObjectiveProgress(base))
    }

    fun onTileTapped(pos: CellPos) {
        val state = _uiState.value
        if (state.phase != GamePhase.IDLE) return
        val tile = state.grid.getOrNull(pos.row)?.getOrNull(pos.col) ?: return
        if (tile.isBlocked || tile.candy == null) return

        val currentSelected = state.selectedCell
        if (currentSelected == null) {
            soundEngine.playClick()
            _uiState.update { it.copy(selectedCell = pos, hint = null) }
            scheduleHintTimer()
        } else if (currentSelected == pos) {
            _uiState.update { it.copy(selectedCell = null) }
        } else if (engine.areAdjacent(currentSelected, pos)) {
            attemptSwap(currentSelected, pos)
        } else {
            soundEngine.playClick()
            _uiState.update { it.copy(selectedCell = pos, hint = null) }
            scheduleHintTimer()
        }
    }

    fun onSwipe(from: CellPos, dRow: Int, dCol: Int) {
        val state = _uiState.value
        if (state.phase != GamePhase.IDLE) return
        val to = CellPos(from.row + dRow, from.col + dCol)
        if (to.row !in 0 until BoardEngine.BOARD_SIZE || to.col !in 0 until BoardEngine.BOARD_SIZE) return
        val fromTile = state.grid[from.row][from.col]
        val toTile = state.grid[to.row][to.col]
        if (fromTile.isBlocked || toTile.isBlocked || fromTile.candy == null || toTile.candy == null) return
        attemptSwap(from, to)
    }

    private fun attemptSwap(from: CellPos, to: CellPos) {
        val currentState = _uiState.value
        if (currentState.phase != GamePhase.IDLE) return
        hintJob?.cancel()

        when (val result = engine.executeSwap(currentState.grid, from, to)) {
            is SwapAttemptResult.Invalid -> {
                soundEngine.playInvalidSwap()
                viewModelScope.launch {
                    _uiState.update {
                        it.copy(
                            selectedCell = null,
                            invalidSwapPair = from to to,
                            hint = null
                        )
                    }
                    delay(260)
                    _uiState.update { it.copy(invalidSwapPair = null) }
                    scheduleHintTimer()
                }
            }
            is SwapAttemptResult.Valid -> {
                soundEngine.playSwap()
                viewModelScope.launch {
                    _uiState.update {
                        it.copy(
                            phase = GamePhase.BUSY,
                            selectedCell = null,
                            hint = null,
                            movesLeft = (it.movesLeft - 1).coerceAtLeast(0)
                        )
                    }

                    applyWaveToState(result.waveResult, comboStep = 1, center = to)
                    delay(220)

                    var comboStep = 1
                    while (true) {
                        val refilledGrid = engine.applyGravityAndRefill(
                            grid = _uiState.value.grid,
                            allowedColors = _uiState.value.levelConfig.candyColors
                        )
                        _uiState.update { it.copy(grid = refilledGrid, explosions = emptyList()) }
                        delay(230)

                        val matches = engine.findMatches(refilledGrid)
                        if (matches.isEmpty()) break

                        comboStep++
                        val wave = engine.resolveMatches(
                            grid = refilledGrid,
                            matches = matches,
                            comboStep = comboStep
                        )
                        applyWaveToState(wave, comboStep = comboStep, center = matches.first().cells.first())
                        delay(220)
                    }

                    _uiState.update { it.copy(explosions = emptyList(), callout = null) }
                    evaluateEndOfTurn()
                }
            }
        }
    }

    private fun applyWaveToState(wave: WaveResult, comboStep: Int, center: CellPos) {
        if (wave.specialsTriggered > 0) {
            soundEngine.playSpecialBlast()
        } else {
            soundEngine.playMatch(comboStep)
        }

        _uiState.update { prev ->
            val mergedColors = prev.colorsCleared.toMutableMap()
            wave.colorsCleared.forEach { (color, count) ->
                mergedColors[color] = (mergedColors[color] ?: 0) + count
            }
            val newScore = prev.score + wave.scoreGained
            val remainingFrost = wave.grid.sumOf { row -> row.sumOf { it.iceLayer } }
            val newSpecials = prev.specialsTriggered + wave.specialsTriggered

            val calloutLabel = wave.calloutText ?: if (wave.scoreGained > 0) "+${wave.scoreGained}" else null
            val newCallout = calloutLabel?.let {
                FloatingCallout(
                    id = calloutIdCounter++,
                    center = center,
                    text = it,
                    color = if (comboStep >= 2) Color(0xFFFFC93C) else Color(0xFFFFF8FF)
                )
            }

            val updated = prev.copy(
                grid = wave.grid,
                score = newScore,
                colorsCleared = mergedColors,
                frostRemaining = remainingFrost,
                specialsTriggered = newSpecials,
                explosions = wave.explosions,
                callout = newCallout
            )
            updated.copy(objectiveProgressList = computeObjectiveProgress(updated))
        }
    }

    private suspend fun evaluateEndOfTurn() {
        val state = _uiState.value
        val allMet = state.objectiveProgressList.all { it.isCompleted }

        if (allMet) {
            val bonus = state.movesLeft * 250
            val finalScore = state.score + bonus
            val config = state.levelConfig
            val stars = when {
                finalScore >= config.threeStarScore -> 3
                finalScore >= config.twoStarScore -> 2
                else -> 1
            }
            soundEngine.playWin()
            val isNewBest = progressRepository.recordLevelWin(
                levelNumber = config.levelNumber,
                score = finalScore,
                starsEarned = stars
            )
            _uiState.update {
                it.copy(
                    score = finalScore,
                    novaBonus = bonus,
                    starsEarned = stars,
                    isNewHighScore = isNewBest,
                    phase = GamePhase.WON,
                    objectiveProgressList = computeObjectiveProgress(it.copy(score = finalScore))
                )
            }
            return
        }

        if (state.movesLeft <= 0) {
            soundEngine.playGameOver()
            _uiState.update { it.copy(phase = GamePhase.LOST) }
            return
        }

        // Deadlock check: shuffle automatically if no valid moves remain
        if (engine.findValidMoves(state.grid).isEmpty()) {
            _uiState.update { it.copy(showShuffleBanner = true) }
            delay(550)
            val shuffled = engine.shuffleBoard(state.grid, state.levelConfig.candyColors)
            _uiState.update {
                it.copy(
                    grid = shuffled,
                    showShuffleBanner = false,
                    phase = GamePhase.IDLE
                )
            }
        } else {
            _uiState.update { it.copy(phase = GamePhase.IDLE) }
        }
        scheduleHintTimer()
    }

    private fun scheduleHintTimer() {
        hintJob?.cancel()
        hintJob = viewModelScope.launch {
            delay(4800)
            val state = _uiState.value
            if (state.phase == GamePhase.IDLE) {
                val validMoves = engine.findValidMoves(state.grid)
                if (validMoves.isNotEmpty()) {
                    _uiState.update { it.copy(hint = validMoves.first()) }
                }
            }
        }
    }

    private fun computeObjectiveProgress(state: GameUiState): List<ObjectiveProgress> {
        return state.levelConfig.objectives.map { obj ->
            when (obj) {
                is LevelObjective.TargetScore -> ObjectiveProgress(
                    objective = obj,
                    current = state.score,
                    target = obj.target
                )
                is LevelObjective.CollectColor -> ObjectiveProgress(
                    objective = obj,
                    current = state.colorsCleared[obj.color] ?: 0,
                    target = obj.targetCount
                )
                is LevelObjective.ClearFrost -> ObjectiveProgress(
                    objective = obj,
                    current = (state.initialFrostTotal - state.frostRemaining).coerceAtLeast(0),
                    target = obj.totalFrostTiles
                )
                is LevelObjective.TriggerSpecials -> ObjectiveProgress(
                    objective = obj,
                    current = state.specialsTriggered,
                    target = obj.targetCount
                )
            }
        }
    }

    class Factory(
        private val levelNumber: Int,
        private val progressRepository: ProgressRepository,
        private val soundEngine: SoundEngine,
        private val adPlacementProvider: AdPlacementProvider
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(levelNumber, progressRepository, soundEngine, adPlacementProvider) as T
        }
    }
}
