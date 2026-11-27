package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.NovaDeepSpace
import com.example.ui.theme.NovaPlumSurface
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class StarSpec(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val phase: Float,
    val color: Color
)

@Composable
fun CosmicBackground(
    modifier: Modifier = Modifier,
    scrimAlpha: Float = 0.45f
) {
    val stars = remember {
        val rng = Random(42)
        val palette = listOf(
            Color(0xFFFFFFFF),
            Color(0xFFFFB8E6),
            Color(0xFF9CEEFF),
            Color(0xFFFFE599)
        )
        List(44) {
            StarSpec(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                radiusDp = 1.0f + rng.nextFloat() * 2.2f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                color = palette[it % palette.size]
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "stars_twinkle")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle_phase"
    )

    Box(modifier = modifier.fillMaxSize().background(NovaDeepSpace)) {
        Image(
            painter = painterResource(id = R.drawable.img_nova_backdrop),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NovaDeepSpace.copy(alpha = scrimAlpha),
                            NovaPlumSurface.copy(alpha = scrimAlpha * 0.7f),
                            NovaDeepSpace.copy(alpha = scrimAlpha + 0.2f)
                        )
                    )
                )
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            for (star in stars) {
                val twinkle = 0.35f + 0.65f * ((sin(pulse + star.phase) + 1f) * 0.5f)
                val center = Offset(size.width * star.xFrac, size.height * star.yFrac)
                val radiusPx = star.radiusDp * density
                drawCircle(
                    color = star.color.copy(alpha = twinkle * 0.85f),
                    radius = radiusPx,
                    center = center
                )
                if (star.radiusDp > 2.3f) {
                    drawCircle(
                        color = star.color.copy(alpha = twinkle * 0.25f),
                        radius = radiusPx * 2.6f,
                        center = center
                    )
                }
            }
        }
    }
}
