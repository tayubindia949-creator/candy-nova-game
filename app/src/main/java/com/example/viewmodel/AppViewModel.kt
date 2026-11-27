package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.GameSettings
import com.example.data.ProgressRepository
import com.example.data.SettingsRepository
import com.example.data.local.CandyNovaDatabase
import com.example.data.local.LevelProgressEntity
import com.example.game.LevelCatalog
import com.example.monetization.AdPlacementProvider
import com.example.monetization.UnityRewardedAdProvider
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val database = CandyNovaDatabase.getInstance(application)
    val progressRepository = ProgressRepository(database.levelProgressDao())
    val settingsRepository = SettingsRepository(application)
    val soundEngine = SoundEngine()
    val adPlacementProvider: AdPlacementProvider = UnityRewardedAdProvider()

    val progressMap: StateFlow<Map<Int, LevelProgressEntity>> =
        progressRepository.progressMap.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = mapOf(
                1 to LevelProgressEntity(
                    levelNumber = 1,
                    unlocked = true,
                    stars = 0,
                    highScore = 0,
                    timesCompleted = 0
                )
            )
        )

    val settings: StateFlow<GameSettings> =
        settingsRepository.settings
            .onEach { soundEngine.updateSettings(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = GameSettings()
            )

    val highestUnlockedLevel: StateFlow<Int> = progressMap
        .map { map ->
            (map.values.filter { it.unlocked }.maxOfOrNull { it.levelNumber } ?: 1)
                .coerceIn(1, LevelCatalog.TOTAL_LEVELS)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 1
        )

    val totalStars: StateFlow<Int> = progressMap
        .map { map -> map.values.sumOf { it.stars } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val completedLevelsCount: StateFlow<Int> = progressMap
        .map { map -> map.values.count { it.stars > 0 } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    init {
        adPlacementProvider.initialize(application)
        viewModelScope.launch {
            progressRepository.ensureLevelOneUnlocked()
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoundEnabled(enabled) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setMusicEnabled(enabled) }
    }

    fun setSoundVolume(volume: Float) {
        viewModelScope.launch { settingsRepository.setSoundVolume(volume) }
    }

    fun setMusicVolume(volume: Float) {
        viewModelScope.launch { settingsRepository.setMusicVolume(volume) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun resetAllProgress() {
        viewModelScope.launch { progressRepository.resetAllProgress() }
    }

    fun onAppForegroundChanged(foreground: Boolean) {
        soundEngine.onForegroundChanged(foreground)
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
