package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BoardEngine
import com.example.model.BlastKind
import com.example.model.BoardExplosion
import com.example.model.Candy
import com.example.model.CellPos
import com.example.model.FloatingCallout
import com.example.model.MoveHint
import com.example.model.Tile
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaPink
import com.example.ui.theme.NovaPlumSurface
import com.example.ui.theme.OutlineSubtle
import kotlin.math.abs
import kotlin.math.roundToInt

private data class PositionedCandy(
    val candy: Candy,
    val row: Int,
    val col: Int
)

@Composable
fun GameBoard(
    grid: List<List<Tile>>,
    selectedCell: CellPos?,
    invalidSwapPair: Pair<CellPos, CellPos>?,
    explosions: List<BoardExplosion>,
    callout: FloatingCallout?,
    hint: MoveHint?,
    showShuffleBanner: Boolean,
    onTileTapped: (CellPos) -> Unit,
    onSwipe: (from: CellPos, dRow: Int, dCol: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "board_idle_anim")
    val spinDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "special_spin"
    )
    val hintPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hint_pulse"
    )

    val shakeProgress = remember { Animatable(0f) }
    LaunchedEffect(invalidSwapPair) {
        if (invalidSwapPair != null) {
            shakeProgress.snapTo(0f)
            shakeProgress.animateTo(1f, animationSpec = tween(240))
        } else {
            shakeProgress.snapTo(0f)
        }
    }

    BoxWithConstraints(
        modifier = modifier.testTag("game_board"),
        contentAlignment = Alignment.Center
    ) {
        val boardSide = minOf(maxWidth, maxHeight)
        val innerPadding = 8.dp
        val gridSide = (boardSide - innerPadding * 2).coerceAtLeast(120.dp)
        val cellSizeDp = gridSide / BoardEngine.BOARD_SIZE
        val cellSizePx = with(LocalDensity.current) { cellSizeDp.toPx() }

        Box(
            modifier = Modifier
                .size(boardSide)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NovaPlumSurface.copy(alpha = 0.92f),
                            Color(0xFF170B36).copy(alpha = 0.95f)
                        )
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(NovaPink.copy(alpha = 0.7f), NovaCyan.copy(alpha = 0.7f))
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(innerPadding)
        ) {
            // Layer 1: Checkerboard tiles + Blocked void tiles
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until BoardEngine.BOARD_SIZE) {
                    for (c in 0 until BoardEngine.BOARD_SIZE) {
                        val tile = grid[r][c]
                        val tl = Offset(c * cellSizePx, r * cellSizePx)
                        if (tile.isBlocked) {
                            drawBlockedAsteroidTile(tl, cellSizePx)
                        } else {
                            val isDarkCell = (r + c) % 2 == 0
                            val cellColor = if (isDarkCell) {
                                Color(0xFF281654).copy(alpha = 0.68f)
                            } else {
                                Color(0xFF341D6B).copy(alpha = 0.56f)
                            }
                            drawRoundRect(
                                color = cellColor,
                                topLeft = Offset(tl.x + 2f, tl.y + 2f),
                                size = Size(cellSizePx - 4f, cellSizePx - 4f),
                                cornerRadius = CornerRadius(cellSizePx * 0.18f, cellSizePx * 0.18f)
                            )

                            val isSelected = selectedCell?.row == r && selectedCell.col == c
                            if (isSelected) {
                                drawRoundRect(
                                    color = NovaGold,
                                    topLeft = Offset(tl.x + 2f, tl.y + 2f),
                                    size = Size(cellSizePx - 4f, cellSizePx - 4f),
                                    cornerRadius = CornerRadius(cellSizePx * 0.18f, cellSizePx * 0.18f),
                                    style = Stroke(width = 5f)
                                )
                            }
                        }
                    }
                }
            }

            // Layer 2: Animated candies keyed by unique Candy ID so drops & swaps glide smoothly!
            val positionedCandies = remember(grid) {
                buildList {
                    for (r in 0 until BoardEngine.BOARD_SIZE) {
                        for (c in 0 until BoardEngine.BOARD_SIZE) {
                            val candy = grid[r][c].candy
                            if (candy != null) {
                                add(PositionedCandy(candy, r, c))
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(cellSizePx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startCol = (down.position.x / cellSizePx).toInt()
                                .coerceIn(0, BoardEngine.BOARD_SIZE - 1)
                            val startRow = (down.position.y / cellSizePx).toInt()
                                .coerceIn(0, BoardEngine.BOARD_SIZE - 1)
                            val startCell = CellPos(startRow, startCol)
                            val swipeThreshold = cellSizePx * 0.34f
                            var swiped = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    if (!swiped) {
                                        onTileTapped(startCell)
                                    }
                                    break
                                }
                                val dx = change.position.x - down.position.x
                                val dy = change.position.y - down.position.y
                                if (!swiped && (abs(dx) > swipeThreshold || abs(dy) > swipeThreshold)) {
                                    swiped = true
                                    change.consume()
                                    if (abs(dx) > abs(dy)) {
                                        onSwipe(startCell, 0, if (dx > 0f) 1 else -1)
                                    } else {
                                        onSwipe(startCell, if (dy > 0f) 1 else -1, 0)
                                    }
                                    break
                                }
                            }
                        }
                    }
            ) {
                for (item in positionedCandies) {
                    key(item.candy.id) {
                        val animRow by animateFloatAsState(
                            targetValue = item.row.toFloat(),
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "candy_row_${item.candy.id}"
                        )
                        val animCol by animateFloatAsState(
                            targetValue = item.col.toFloat(),
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "candy_col_${item.candy.id}"
                        )

                        val isSelected = selectedCell?.row == item.row && selectedCell.col == item.col
                        val isHinted = hint != null &&
                            ((hint.first.row == item.row && hint.first.col == item.col) ||
                                (hint.second.row == item.row && hint.second.col == item.col))
                        val isInvalid = invalidSwapPair != null &&
                            ((invalidSwapPair.first.row == item.row && invalidSwapPair.first.col == item.col) ||
                                (invalidSwapPair.second.row == item.row && invalidSwapPair.second.col == item.col))

                        val scaleFactor = when {
                            isSelected -> 1.13f
                            isHinted -> hintPulse
                            else -> 1f
                        }

                        val shakeOffsetPx = if (isInvalid) {
                            kotlin.math.sin(shakeProgress.value * kotlin.math.PI.toFloat() * 4f) * (cellSizePx * 0.14f)
                        } else {
                            0f
                        }

                        Canvas(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (animCol * cellSizePx + shakeOffsetPx).roundToInt(),
                                        y = (animRow * cellSizePx).roundToInt()
                                    )
                                }
                                .size(cellSizeDp)
                        ) {
                            drawCandyShape(
                                candy = item.candy,
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = (size.minDimension * 0.37f) * scaleFactor,
                                pulseAngle = spinDeg
                            )
                        }
                    }
                }

                // Layer 3: Frost crystal overlays on top of iced tiles
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until BoardEngine.BOARD_SIZE) {
                        for (c in 0 until BoardEngine.BOARD_SIZE) {
                            val ice = grid[r][c].iceLayer
                            if (ice > 0) {
                                drawFrostOverlay(
                                    topLeft = Offset(c * cellSizePx, r * cellSizePx),
                                    cellSize = cellSizePx,
                                    iceLayer = ice
                                )
                            }
                        }
                    }
                }

                // Layer 4: Explosion Beams & Shockwaves
                if (explosions.isNotEmpty()) {
                    ExplosionOverlay(
                        explosions = explosions,
                        cellSizePx = cellSizePx
                    )
                }

                // Layer 5: Floating Score / Combo Callout
                if (callout != null) {
                    key(callout.id) {
                        FloatingCalloutBadge(
                            callout = callout,
                            cellSizePx = cellSizePx
                        )
                    }
                }
            }

            // Layer 6: Shuffle Notification Banner
            AnimatedVisibility(
                visible = showShuffleBanner,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(NovaPlumSurface.copy(alpha = 0.95f))
                        .border(2.dp, NovaCyan, RoundedCornerShape(16.dp))
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "No moves left — Cosmic Shuffle!",
                        style = MaterialTheme.typography.titleMedium,
                        color = NovaCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ExplosionOverlay(
    explosions: List<BoardExplosion>,
    cellSizePx: Float
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(explosions) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing))
    }
    val t = progress.value
    val alpha = (1f - t).coerceIn(0f, 1f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        for (exp in explosions) {
            val cx = (exp.center.col + 0.5f) * cellSizePx
            val cy = (exp.center.row + 0.5f) * cellSizePx
            val center = Offset(cx, cy)

            when (exp.kind) {
                BlastKind.POP -> {
                    drawCircle(
                        color = exp.color.copy(alpha = alpha * 0.8f),
                        radius = cellSizePx * (0.25f + t * 0.45f),
                        center = center,
                        style = Stroke(width = 4f * alpha + 1f)
                    )
                }
                BlastKind.ROW_BEAM -> {
                    drawLine(
                        color = exp.color.copy(alpha = alpha),
                        start = Offset(0f, cy),
                        end = Offset(size.width, cy),
                        strokeWidth = cellSizePx * (0.45f * alpha + 0.1f),
                        cap = StrokeCap.Round
                    )
                }
                BlastKind.COL_BEAM -> {
                    drawLine(
                        color = exp.color.copy(alpha = alpha),
                        start = Offset(cx, 0f),
                        end = Offset(cx, size.height),
                        strokeWidth = cellSizePx * (0.45f * alpha + 0.1f),
                        cap = StrokeCap.Round
                    )
                }
                BlastKind.CROSS_BEAM -> {
                    drawLine(
                        color = exp.color.copy(alpha = alpha),
                        start = Offset(0f, cy),
                        end = Offset(size.width, cy),
                        strokeWidth = cellSizePx * (0.65f * alpha + 0.12f),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = exp.color.copy(alpha = alpha),
                        start = Offset(cx, 0f),
                        end = Offset(cx, size.height),
                        strokeWidth = cellSizePx * (0.65f * alpha + 0.12f),
                        cap = StrokeCap.Round
                    )
                }
                BlastKind.BOMB_RING, BlastKind.MEGA_NOVA -> {
                    val maxRad = if (exp.kind == BlastKind.MEGA_NOVA) cellSizePx * 4.2f else cellSizePx * 2.2f
                    drawCircle(
                        color = exp.color.copy(alpha = alpha * 0.85f),
                        radius = maxRad * t + cellSizePx * 0.3f,
                        center = center,
                        style = Stroke(width = 10f * alpha + 2f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = alpha * 0.35f),
                        radius = maxRad * t * 0.7f,
                        center = center
                    )
                }
                BlastKind.RAINBOW_ZAP -> {
                    for (target in exp.targetCells) {
                        val tx = (target.col + 0.5f) * cellSizePx
                        val ty = (target.row + 0.5f) * cellSizePx
                        drawLine(
                            color = exp.color.copy(alpha = alpha * 0.9f),
                            start = center,
                            end = Offset(tx, ty),
                            strokeWidth = 6f * alpha + 1.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingCalloutBadge(
    callout: FloatingCallout,
    cellSizePx: Float
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(callout.id) {
        anim.snapTo(0f)
        anim.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    val yLift = anim.value * cellSizePx * 0.9f
    val alpha = (1.15f - anim.value).coerceIn(0f, 1f)
    val xPx = ((callout.center.col + 0.5f) * cellSizePx).coerceIn(cellSizePx * 1.4f, cellSizePx * 6.6f)
    val yPx = ((callout.center.row + 0.2f) * cellSizePx - yLift).coerceAtLeast(8f)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - cellSizePx * 1.5f).roundToInt(), yPx.roundToInt()) }
            .size(width = with(LocalDensity.current) { (cellSizePx * 3f).toDp() }, height = 34.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = callout.text,
            color = callout.color.copy(alpha = alpha),
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            style = MaterialTheme.typography.titleLarge
        )
    }
}
