package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LevelProgressEntity
import com.example.game.LevelCatalog
import com.example.model.LevelConfig
import com.example.model.LevelObjective
import com.example.model.WorldTheme
import com.example.ui.components.CandyBadgeIcon
import com.example.ui.components.CosmicBackground
import com.example.ui.theme.NovaCardElevated
import com.example.ui.theme.NovaCardSurface
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaPink
import com.example.ui.theme.NovaPlumSurface
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.sin

private sealed interface MapRowItem {
    data class WorldHeader(val world: WorldTheme) : MapRowItem
    data class LevelNode(val level: LevelConfig, val world: WorldTheme) : MapRowItem
}

@Composable
fun LevelMapScreen(
    progressMap: Map<Int, LevelProgressEntity>,
    highestUnlockedLevel: Int,
    totalStars: Int,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    val mapRows = remember {
        buildList {
            LevelCatalog.worlds.forEach { world ->
                add(MapRowItem.WorldHeader(world))
                val start = world.index * LevelCatalog.LEVELS_PER_WORLD + 1
                val end = start + LevelCatalog.LEVELS_PER_WORLD - 1
                for (lvl in start..end) {
                    add(MapRowItem.LevelNode(LevelCatalog.getLevel(lvl), world))
                }
            }
        }
    }

    val worldHeaderIndices = remember(mapRows) {
        mapRows.mapIndexedNotNull { idx, item ->
            if (item is MapRowItem.WorldHeader) item.world.index to idx else null
        }.toMap()
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var selectedWorldIndex by remember { mutableIntStateOf(0) }
    var previewLevel by remember { mutableStateOf<LevelConfig?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicBackground(scrimAlpha = 0.5f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("map_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Text(
                        text = "Cosmic Map",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = NovaCardSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, NovaGold.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Stars",
                            tint = NovaGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$totalStars / ${LevelCatalog.TOTAL_LEVELS * 3}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }

            // World Quick-Jump Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LevelCatalog.worlds.forEach { world ->
                    val startLvl = world.index * LevelCatalog.LEVELS_PER_WORLD + 1
                    val endLvl = startLvl + LevelCatalog.LEVELS_PER_WORLD - 1
                    FilterChip(
                        selected = selectedWorldIndex == world.index,
                        onClick = {
                            selectedWorldIndex = world.index
                            val targetIdx = worldHeaderIndices[world.index] ?: 0
                            scope.launch {
                                listState.animateScrollToItem(targetIdx)
                            }
                        },
                        label = {
                            Text(
                                text = "${world.name} ($startLvl-$endLvl)",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NovaPlumSurface.copy(alpha = 0.8f),
                            labelColor = TextSecondary,
                            selectedContainerColor = world.accentColor.copy(alpha = 0.25f),
                            selectedLabelColor = TextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedWorldIndex == world.index,
                            borderColor = OutlineSubtle,
                            selectedBorderColor = world.accentColor
                        )
                    )
                }
            }

            // Winding Cosmic Level Trail
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("level_map_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(
                    items = mapRows,
                    key = { item ->
                        when (item) {
                            is MapRowItem.WorldHeader -> "world_${item.world.index}"
                            is MapRowItem.LevelNode -> "level_${item.level.levelNumber}"
                        }
                    }
                ) { item ->
                    when (item) {
                        is MapRowItem.WorldHeader -> {
                            WorldBannerCard(
                                world = item.world,
                                progressMap = progressMap
                            )
                        }
                        is MapRowItem.LevelNode -> {
                            val progress = progressMap[item.level.levelNumber]
                            val unlocked = item.level.levelNumber == 1 || (progress?.unlocked == true)
                            val stars = progress?.stars ?: 0
                            val isCurrent = item.level.levelNumber == highestUnlockedLevel
                            val offsetX = (sin(item.level.levelNumber * 0.75) * 68.0).dp

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 520.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LevelNodePill(
                                    levelNumber = item.level.levelNumber,
                                    stars = stars,
                                    unlocked = unlocked,
                                    isCurrent = isCurrent,
                                    accentColor = item.world.accentColor,
                                    highScore = progress?.highScore ?: 0,
                                    modifier = Modifier.offset(x = offsetX),
                                    onClick = {
                                        if (unlocked) {
                                            previewLevel = item.level
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Level Preview Modal before playing
        previewLevel?.let { level ->
            val progress = progressMap[level.levelNumber]
            LevelPreviewDialog(
                level = level,
                bestScore = progress?.highScore ?: 0,
                bestStars = progress?.stars ?: 0,
                onDismiss = { previewLevel = null },
                onPlay = {
                    val lvlNum = level.levelNumber
                    previewLevel = null
                    onSelectLevel(lvlNum)
                }
            )
        }
    }
}

@Composable
private fun WorldBannerCard(
    world: WorldTheme,
    progressMap: Map<Int, LevelProgressEntity>
) {
    val startLvl = world.index * LevelCatalog.LEVELS_PER_WORLD + 1
    val endLvl = startLvl + LevelCatalog.LEVELS_PER_WORLD - 1
    val worldStars = (startLvl..endLvl).sumOf { progressMap[it]?.stars ?: 0 }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .padding(top = 8.dp),
        shape = RoundedCornerShape(20.dp),
        color = NovaCardSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, world.accentColor.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            world.accentColor.copy(alpha = 0.2f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "WORLD ${world.index + 1} • LEVELS $startLvl–$endLvl",
                    style = MaterialTheme.typography.labelMedium,
                    color = world.accentColor
                )
                Text(
                    text = world.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = world.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = NovaGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "$worldStars/${LevelCatalog.LEVELS_PER_WORLD * 3}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun LevelNodePill(
    levelNumber: Int,
    stars: Int,
    unlocked: Boolean,
    isCurrent: Boolean,
    accentColor: Color,
    highScore: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor = when {
        isCurrent -> accentColor
        unlocked -> NovaCardElevated
        else -> NovaPlumSurface.copy(alpha = 0.7f)
    }
    val borderColor = when {
        isCurrent -> NovaGold
        unlocked -> accentColor.copy(alpha = 0.8f)
        else -> OutlineSubtle.copy(alpha = 0.45f)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(bgColor)
                .border(
                    width = if (isCurrent) 3.dp else 2.dp,
                    color = borderColor,
                    shape = CircleShape
                )
                .clickable(enabled = unlocked, onClick = onClick)
                .testTag("level_node_$levelNumber"),
            contentAlignment = Alignment.Center
        ) {
            if (unlocked) {
                Text(
                    text = levelNumber.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Level $levelNumber locked",
                    tint = TextSecondary.copy(alpha = 0.55f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (unlocked) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (i in 1..3) {
                    Icon(
                        imageVector = if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = if (i <= stars) NovaGold else TextSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (highScore > 0) {
                Text(
                    text = highScore.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun LevelPreviewDialog(
    level: LevelConfig,
    bestScore: Int,
    bestStars: Int,
    onDismiss: () -> Unit,
    onPlay: () -> Unit
) {
    val world = LevelCatalog.getWorldForLevel(level.levelNumber)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NovaCardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Column {
                Text(
                    text = world.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = world.accentColor
                )
                Text(
                    text = stringResource(R.string.level_title, level.levelNumber),
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = if (i <= bestStars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (i <= bestStars) NovaGold else TextSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    if (bestScore > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Best: $bestScore",
                            style = MaterialTheme.typography.titleMedium,
                            color = NovaCyan,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }

                Text(
                    text = "Moves Limit: ${level.movesLimit}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )

                Text(
                    text = stringResource(R.string.objectives_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = NovaCyan
                )

                level.objectives.forEach { obj ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (obj) {
                            is LevelObjective.CollectColor -> {
                                CandyBadgeIcon(color = obj.color, size = 24.dp)
                                Text("Collect ${obj.targetCount} ${obj.color.displayName}", color = TextPrimary)
                            }
                            is LevelObjective.ClearFrost -> {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = null,
                                    tint = NovaCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text("Break ${obj.totalFrostTiles} Frost Layers", color = TextPrimary)
                            }
                            is LevelObjective.TriggerSpecials -> {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = NovaGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text("Trigger ${obj.targetCount} Special Candies", color = TextPrimary)
                            }
                            is LevelObjective.TargetScore -> {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = NovaGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text("Reach ${obj.target} Score", color = TextPrimary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(containerColor = NovaPink),
                modifier = Modifier.testTag("preview_play_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Play")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = TextSecondary)
            }
        }
    )
}
