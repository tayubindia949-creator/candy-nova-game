package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.FrameLayout
import com.example.monetization.AdPlacementProvider
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.LevelCatalog
import com.example.model.CandyColor
import com.example.model.CellPos
import com.example.model.LevelObjective
import com.example.model.ObjectiveProgress
import com.example.model.SpecialType
import com.example.ui.components.CandyBadgeIcon
import com.example.ui.components.CosmicBackground
import com.example.ui.components.GameBoard
import com.example.ui.theme.NovaCardElevated
import com.example.ui.theme.NovaCardSurface
import com.example.ui.theme.NovaCoral
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaMint
import com.example.ui.theme.NovaPink
import com.example.ui.theme.NovaPlumSurface
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GamePhase
import com.example.viewmodel.GameUiState

@Composable
fun GameScreen(
    uiState: GameUiState,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onToggleSound: () -> Unit,
    onTileTapped: (CellPos) -> Unit,
    onSwipe: (from: CellPos, dRow: Int, dCol: Int) -> Unit,
    onRestartLevel: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onBackToMap: () -> Unit,
    onWatchRewardedAd: () -> Unit,
    onShowInterstitial: () -> Unit,
    adPlacementProvider: AdPlacementProvider
) {
    val haptic = LocalHapticFeedback.current
    var showCombosDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.explosions) {
        if (hapticsEnabled && uiState.explosions.any { it.targetCells.isNotEmpty() }) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(uiState.phase, uiState.levelConfig.levelNumber) {
        if (uiState.phase == GamePhase.WON &&
            uiState.levelConfig.levelNumber % 3 == 0
        ) {
            onShowInterstitial()
        }
    }

    val world = remember(uiState.levelConfig.levelNumber) {
        LevelCatalog.getWorldForLevel(uiState.levelConfig.levelNumber)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicBackground(scrimAlpha = 0.56f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBackToMap,
                        modifier = Modifier.testTag("game_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Level Map",
                            tint = TextPrimary
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.level_title, uiState.levelConfig.levelNumber),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = world.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = world.accentColor
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("game_mute_button")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = "Toggle Sound",
                            tint = if (soundEnabled) NovaCyan else TextSecondary
                        )
                    }
                    IconButton(
                        onClick = { showCombosDialog = true },
                        modifier = Modifier.testTag("game_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "Special Candies Guide",
                            tint = NovaGold
                        )
                    }
                    IconButton(
                        onClick = onRestartLevel,
                        modifier = Modifier.testTag("game_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Restart Level",
                            tint = TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // HUD: Moves + Score/Star Bar + Objectives
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Moves Counter Card
                val lowMoves = uiState.movesLeft <= 5
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (lowMoves) NovaCoral.copy(alpha = 0.25f) else NovaCardSurface.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.5.dp,
                        if (lowMoves) NovaCoral else NovaPink.copy(alpha = 0.65f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.moves_label).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (lowMoves) NovaCoral else TextSecondary
                        )
                        Text(
                            text = uiState.movesLeft.toString(),
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (lowMoves) NovaCoral else TextPrimary,
                            modifier = Modifier.testTag("moves_left_text")
                        )
                    }
                }

                // Score & 3-Star Progress Card
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = NovaCardSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.5.dp, OutlineSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.score_label).uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = uiState.score.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = NovaGold,
                                modifier = Modifier.testTag("score_text")
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val starProgress by animateFloatAsState(
                            targetValue = (uiState.score.toFloat() / uiState.levelConfig.threeStarScore.coerceAtLeast(1))
                                .coerceIn(0f, 1f),
                            label = "star_bar"
                        )
                        LinearProgressIndicator(
                            progress = { starProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = NovaGold,
                            trackColor = NovaPlumSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StarThresholdTag(
                                reached = uiState.score >= uiState.levelConfig.oneStarScore,
                                label = "1★"
                            )
                            StarThresholdTag(
                                reached = uiState.score >= uiState.levelConfig.twoStarScore,
                                label = "2★"
                            )
                            StarThresholdTag(
                                reached = uiState.score >= uiState.levelConfig.threeStarScore,
                                label = "3★"
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Objectives Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                uiState.objectiveProgressList.forEach { progress ->
                    ObjectiveChip(
                        progress = progress,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 8x8 Interactive Board
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                contentAlignment = Alignment.Center
            ) {
                GameBoard(
                    grid = uiState.grid,
                    selectedCell = uiState.selectedCell,
                    invalidSwapPair = uiState.invalidSwapPair,
                    explosions = uiState.explosions,
                    callout = uiState.callout,
                    hint = uiState.hint,
                    showShuffleBanner = uiState.showShuffleBanner,
                    onTileTapped = onTileTapped,
                    onSwipe = onSwipe,
                    modifier = Modifier.fillMaxSize()
                )
            }

            AndroidView(
                factory = { context ->
                    FrameLayout(context).also { adPlacementProvider.showBannerIn(it) }
                },
                update = { adPlacementProvider.showBannerIn(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))
        }

        // Level Win Overlay
        AnimatedVisibility(
            visible = uiState.phase == GamePhase.WON,
            enter = fadeIn() + scaleIn(initialScale = 0.85f)
        ) {
            LevelWinOverlay(
                levelNumber = uiState.levelConfig.levelNumber,
                score = uiState.score,
                novaBonus = uiState.novaBonus,
                stars = uiState.starsEarned,
                isNewBest = uiState.isNewHighScore,
                hasNextLevel = uiState.levelConfig.levelNumber < LevelCatalog.TOTAL_LEVELS,
                onNextLevel = { onNextLevel(uiState.levelConfig.levelNumber + 1) },
                onReplay = onRestartLevel,
                onMap = onBackToMap
            )
        }

        // Game Over Overlay
        AnimatedVisibility(
            visible = uiState.phase == GamePhase.LOST,
            enter = fadeIn() + scaleIn(initialScale = 0.85f)
        ) {
            GameOverOverlay(
                levelNumber = uiState.levelConfig.levelNumber,
                score = uiState.score,
                objectives = uiState.objectiveProgressList,
                onRetry = onRestartLevel,
                onMap = onBackToMap,
                onWatchRewardedAd = onWatchRewardedAd,
                showRewardedOption = !uiState.extraMovesUsed
            )
        }

        if (showCombosDialog) {
            CombosGuideDialog(onDismiss = { showCombosDialog = false })
        }
    }
}

@Composable
private fun StarThresholdTag(reached: Boolean, label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (reached) NovaGold else TextSecondary.copy(alpha = 0.5f),
        fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal
    )
}

@Composable
private fun ObjectiveChip(
    progress: ObjectiveProgress,
    modifier: Modifier = Modifier
) {
    val done = progress.isCompleted
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (done) NovaMint.copy(alpha = 0.2f) else NovaCardSurface.copy(alpha = 0.9f),
        border = BorderStroke(
            1.dp,
            if (done) NovaMint else OutlineSubtle
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (val obj = progress.objective) {
                is LevelObjective.CollectColor -> {
                    CandyBadgeIcon(color = obj.color, size = 22.dp)
                }
                is LevelObjective.ClearFrost -> {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = "Frost",
                        tint = NovaCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                is LevelObjective.TriggerSpecials -> {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Specials",
                        tint = NovaGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                is LevelObjective.TargetScore -> {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Target Score",
                        tint = NovaGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (done) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Completed",
                    tint = NovaMint,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    text = "${progress.current.coerceAtMost(progress.target)}/${progress.target}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun LevelWinOverlay(
    levelNumber: Int,
    score: Int,
    novaBonus: Int,
    stars: Int,
    isNewBest: Boolean,
    hasNextLevel: Boolean,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onMap: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("level_win_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = NovaCardSurface,
            border = BorderStroke(2.dp, NovaGold)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.level_title, levelNumber),
                    style = MaterialTheme.typography.labelLarge,
                    color = NovaCyan
                )
                Text(
                    text = stringResource(R.string.level_complete_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 3-Star Showcase
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..3) {
                        val earned = i <= stars
                        val scale by animateFloatAsState(
                            targetValue = if (earned) 1.1f else 0.9f,
                            animationSpec = spring(dampingRatio = 0.5f),
                            label = "win_star_$i"
                        )
                        Icon(
                            imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (earned) NovaGold else TextSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size((46 * scale).dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isNewBest) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NovaPink.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, NovaPink)
                    ) {
                        Text(
                            text = stringResource(R.string.new_best_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = NovaPink,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Text(
                    text = "Score: $score",
                    style = MaterialTheme.typography.headlineLarge,
                    color = NovaGold
                )
                if (novaBonus > 0) {
                    Text(
                        text = "Includes +$novaBonus Remaining Moves Nova Bonus!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NovaMint,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                if (hasNextLevel) {
                    Button(
                        onClick = onNextLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("next_level_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NovaPink)
                    ) {
                        Text(
                            text = stringResource(R.string.next_level_button),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReplay,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, OutlineSubtle)
                    ) {
                        Text(stringResource(R.string.replay_button), color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = onMap,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, NovaCyan)
                    ) {
                        Text(stringResource(R.string.back_to_map_button), color = NovaCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameOverOverlay(
    levelNumber: Int,
    score: Int,
    objectives: List<ObjectiveProgress>,
    onRetry: () -> Unit,
    onMap: () -> Unit,
    onWatchRewardedAd: () -> Unit,
    showRewardedOption: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.74f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("game_over_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = NovaCardSurface,
            border = BorderStroke(2.dp, NovaCoral)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.level_title, levelNumber),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Text(
                    text = stringResource(R.string.game_over_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = NovaCoral,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Final Score: $score",
                    style = MaterialTheme.typography.titleLarge,
                    color = NovaGold
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    objectives.forEach { prog ->
                        ObjectiveChip(progress = prog)
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
                if (showRewardedOption) {
                    Button(
                        onClick = onWatchRewardedAd,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("rewarded_extra_moves_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NovaMint)
                    ) {
                        Text("Watch Ad for 5 Extra Moves", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("retry_button"),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NovaPink)
                ) {
                    Text(
                        text = stringResource(R.string.try_again_button),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onMap,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, NovaCyan)
                ) {
                    Text(stringResource(R.string.back_to_map_button), color = NovaCyan)
                }
            }
        }
    }
}

@Composable
fun CombosGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NovaCardElevated,
        title = {
            Text(
                text = stringResource(R.string.combos_guide_title),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ComboRow(
                    color = CandyColor.RUBY,
                    special = SpecialType.STRIPED_H,
                    title = "Nova Beam (Match 4)",
                    desc = "Clears an entire row or column in a single cosmic flash."
                )
                ComboRow(
                    color = CandyColor.CITRUS,
                    special = SpecialType.BOMB,
                    title = "Starburst Bomb (L or T Match)",
                    desc = "Detonates a 3x3 blast around the candy."
                )
                ComboRow(
                    color = CandyColor.SAPPHIRE,
                    special = SpecialType.RAINBOW,
                    title = "Prismatic Nova Core (Match 5)",
                    desc = "Swap with any candy to zap every candy of that color!"
                )
                Text(
                    text = "Tip: Swap any two special candies together (like Striped + Bomb or Rainbow + Striped) for massive board-clearing Super Combos!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaCyan
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got It!", color = NovaGold, style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun ComboRow(
    color: CandyColor,
    special: SpecialType,
    title: String,
    desc: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CandyBadgeIcon(color = color, special = special, size = 34.dp)
        Column {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}
