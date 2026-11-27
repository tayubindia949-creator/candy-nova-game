package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelMapScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CandyNovaTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.GameViewModel

object Routes {
    const val HOME = "home"
    const val MAP = "map"
    const val GAME = "game/{levelNumber}"
    const val SETTINGS = "settings"

    fun gameRoute(levelNumber: Int): String = "game/$levelNumber"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CandyNovaTheme {
                CandyNovaApp()
            }
        }
    }
}

@Composable
fun CandyNovaApp(
    appViewModel: AppViewModel = viewModel()
) {
    val navController = rememberNavController()
    val progressMap by appViewModel.progressMap.collectAsStateWithLifecycle()
    val settings by appViewModel.settings.collectAsStateWithLifecycle()
    val highestUnlocked by appViewModel.highestUnlockedLevel.collectAsStateWithLifecycle()
    val totalStars by appViewModel.totalStars.collectAsStateWithLifecycle()
    val completedLevels by appViewModel.completedLevelsCount.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> appViewModel.onAppForegroundChanged(true)
                Lifecycle.Event.ON_PAUSE -> appViewModel.onAppForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                highestUnlockedLevel = highestUnlocked,
                totalStars = totalStars,
                completedLevelsCount = completedLevels,
                onPlayCurrentLevel = { level ->
                    appViewModel.soundEngine.playClick()
                    navController.navigate(Routes.gameRoute(level))
                },
                onOpenMap = {
                    appViewModel.soundEngine.playClick()
                    navController.navigate(Routes.MAP)
                },
                onOpenSettings = {
                    appViewModel.soundEngine.playClick()
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(Routes.MAP) {
            LevelMapScreen(
                progressMap = progressMap,
                highestUnlockedLevel = highestUnlocked,
                totalStars = totalStars,
                onSelectLevel = { level ->
                    appViewModel.soundEngine.playClick()
                    navController.navigate(Routes.gameRoute(level))
                },
                onBack = {
                    appViewModel.soundEngine.playClick()
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Routes.GAME,
            arguments = listOf(
                navArgument("levelNumber") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val levelNumber = backStackEntry.arguments?.getInt("levelNumber") ?: 1
            val gameViewModel: GameViewModel = viewModel(
                key = "game_level_$levelNumber",
                factory = GameViewModel.Factory(
                    levelNumber = levelNumber,
                    progressRepository = appViewModel.progressRepository,
                    soundEngine = appViewModel.soundEngine,
                    adPlacementProvider = appViewModel.adPlacementProvider
                )
            )
            val gameUiState by gameViewModel.uiState.collectAsStateWithLifecycle()

            val activity = LocalContext.current as Activity
            GameScreen(
                uiState = gameUiState,
                soundEnabled = settings.soundEnabled,
                hapticsEnabled = settings.hapticsEnabled,
                onToggleSound = {
                    appViewModel.setSoundEnabled(!settings.soundEnabled)
                },
                onTileTapped = gameViewModel::onTileTapped,
                onSwipe = gameViewModel::onSwipe,
                onRestartLevel = {
                    appViewModel.soundEngine.playClick()
                    gameViewModel.loadLevel(gameUiState.levelConfig.levelNumber)
                },
                onNextLevel = { nextLevel ->
                    appViewModel.soundEngine.playClick()
                    navController.navigate(Routes.gameRoute(nextLevel)) {
                        popUpTo(Routes.GAME) { inclusive = true }
                    }
                },
                onBackToMap = {
                    appViewModel.soundEngine.playClick()
                    navController.popBackStack()
                },
                onWatchRewardedAd = { gameViewModel.watchAdForExtraMoves(activity) },
                onShowInterstitial = { gameViewModel.showInterstitialAd(activity) },
                adPlacementProvider = appViewModel.adPlacementProvider
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                onSetSoundEnabled = appViewModel::setSoundEnabled,
                onSetMusicEnabled = appViewModel::setMusicEnabled,
                onSetSoundVolume = appViewModel::setSoundVolume,
                onSetMusicVolume = appViewModel::setMusicVolume,
                onSetHapticsEnabled = appViewModel::setHapticsEnabled,
                onResetProgress = {
                    appViewModel.soundEngine.playClick()
                    appViewModel.resetAllProgress()
                },
                onBack = {
                    appViewModel.soundEngine.playClick()
                    navController.popBackStack()
                }
            )
        }
    }
}
