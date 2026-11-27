package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.Candy
import com.example.model.CandyColor
import com.example.model.SpecialType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CandyBadgeIcon(
    color: CandyColor,
    special: SpecialType = SpecialType.NONE,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        drawCandyShape(
            candy = Candy(id = 0L, color = color, special = special),
            center = Offset(this.size.width / 2f, this.size.height / 2f),
            radius = this.size.minDimension * 0.42f,
            pulseAngle = 0f
        )
    }
}

fun DrawScope.drawCandyShape(
    candy: Candy,
    center: Offset,
    radius: Float,
    pulseAngle: Float
) {
    if (candy.special == SpecialType.RAINBOW) {
        drawPrismaticNovaCore(center = center, radius = radius, rotationDeg = pulseAngle)
        return
    }

    val primary = candy.color.primaryColor
    val secondary = candy.color.secondaryColor
    val glow = candy.color.glowColor

    // Soft outer glow behind candy
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow.copy(alpha = 0.35f), Color.Transparent),
            center = center,
            radius = radius * 1.25f
        ),
        radius = radius * 1.25f,
        center = center
    )

    when (candy.color) {
        CandyColor.RUBY -> drawRubyGem(center, radius, primary, secondary)
        CandyColor.CITRUS -> drawCitrusHex(center, radius, primary, secondary)
        CandyColor.MINT -> drawMintClover(center, radius, primary, secondary)
        CandyColor.SAPPHIRE -> drawSapphireDrop(center, radius, primary, secondary)
        CandyColor.AMETHYST -> drawAmethystStar(center, radius, primary, secondary)
        CandyColor.PEACH -> drawPeachSwirl(center, radius, primary, secondary)
    }

    // Special candy visual overlays
    when (candy.special) {
        SpecialType.STRIPED_H -> drawStripesOverlay(center, radius, horizontal = true)
        SpecialType.STRIPED_V -> drawStripesOverlay(center, radius, horizontal = false)
        SpecialType.BOMB -> drawStarburstBombOverlay(center, radius, glow, pulseAngle)
        SpecialType.RAINBOW, SpecialType.NONE -> Unit
    }
}

private fun DrawScope.drawRubyGem(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color
) {
    // Cushioned diamond-heart crystal
    val path = Path().apply {
        moveTo(center.x, center.y - r * 0.92f)
        cubicTo(
            center.x + r * 0.85f, center.y - r * 0.85f,
            center.x + r * 1.02f, center.y - r * 0.05f,
            center.x + r * 0.72f, center.y + r * 0.52f
        )
        lineTo(center.x, center.y + r * 0.96f)
        lineTo(center.x - r * 0.72f, center.y + r * 0.52f)
        cubicTo(
            center.x - r * 1.02f, center.y - r * 0.05f,
            center.x - r * 0.85f, center.y - r * 0.85f,
            center.x, center.y - r * 0.92f
        )
        close()
    }
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(primary, secondary),
            start = Offset(center.x - r, center.y - r),
            end = Offset(center.x + r, center.y + r)
        )
    )
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.4f),
        style = Stroke(width = r * 0.09f)
    )
    // Glossy facet highlight
    drawOval(
        color = Color.White.copy(alpha = 0.52f),
        topLeft = Offset(center.x - r * 0.45f, center.y - r * 0.62f),
        size = Size(r * 0.5f, r * 0.25f)
    )
}

private fun DrawScope.drawCitrusHex(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color
) {
    val path = Path()
    for (i in 0 until 6) {
        val angle = (PI / 3.0) * i - PI / 6.0
        val px = center.x + r * 0.96f * cos(angle).toFloat()
        val py = center.y + r * 0.96f * sin(angle).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()

    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF3B0), primary, secondary),
            center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
            radius = r * 1.3f
        )
    )
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.45f),
        style = Stroke(width = r * 0.09f)
    )
    // Inner citrus sun ring
    drawCircle(
        color = Color.White.copy(alpha = 0.3f),
        radius = r * 0.46f,
        center = center,
        style = Stroke(width = r * 0.08f)
    )
}

private fun DrawScope.drawMintClover(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color
) {
    // Rounded emerald square rotated slightly like a bevelled mint drop
    rotate(degrees = 45f, pivot = center) {
        val boxSize = r * 1.44f
        val topLeft = Offset(center.x - boxSize / 2f, center.y - boxSize / 2f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(primary, secondary),
                start = topLeft,
                end = Offset(center.x + boxSize / 2f, center.y + boxSize / 2f)
            ),
            topLeft = topLeft,
            size = Size(boxSize, boxSize),
            cornerRadius = CornerRadius(r * 0.36f, r * 0.36f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.45f),
            topLeft = topLeft,
            size = Size(boxSize, boxSize),
            cornerRadius = CornerRadius(r * 0.36f, r * 0.36f),
            style = Stroke(width = r * 0.09f)
        )
    }
    drawCircle(
        color = Color.White.copy(alpha = 0.48f),
        radius = r * 0.22f,
        center = Offset(center.x - r * 0.25f, center.y - r * 0.28f)
    )
}

private fun DrawScope.drawSapphireDrop(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - r * 0.98f)
        cubicTo(
            center.x + r * 0.95f, center.y - r * 0.15f,
            center.x + r * 0.95f, center.y + r * 0.92f,
            center.x, center.y + r * 0.94f
        )
        cubicTo(
            center.x - r * 0.95f, center.y + r * 0.92f,
            center.x - r * 0.95f, center.y - r * 0.15f,
            center.x, center.y - r * 0.98f
        )
        close()
    }
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFB5F4FF), primary, secondary),
            center = Offset(center.x - r * 0.2f, center.y - r * 0.1f),
            radius = r * 1.2f
        )
    )
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.45f),
        style = Stroke(width = r * 0.09f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.58f),
        radius = r * 0.17f,
        center = Offset(center.x - r * 0.22f, center.y + r * 0.05f)
    )
}

private fun DrawScope.drawAmethystStar(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color
) {
    val path = Path()
    val points = 5
    val outer = r * 1.02f
    val inner = r * 0.52f
    for (i in 0 until points * 2) {
        val rad = if (i % 2 == 0) outer else inner
        val angle = -PI / 2.0 + i * (PI / points)
        val px = center.x + rad * cos(angle).toFloat()
        val py = center.y + rad * sin(angle).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()

    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFF3D1FF), primary, secondary),
            center = Offset(center.x - r * 0.15f, center.y - r * 0.2f),
            radius = r * 1.1f
        )
    )
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.5f),
        style = Stroke(width = r * 0.085f)
    )
}

private fun DrawScope.drawPeachSwirl(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFDDE9), primary, secondary),
            center = Offset(center.x - r * 0.28f, center.y - r * 0.28f),
            radius = r * 1.25f
        ),
        radius = r * 0.88f,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.45f),
        radius = r * 0.88f,
        center = center,
        style = Stroke(width = r * 0.09f)
    )
    // Original cosmic swirl arc
    drawArc(
        color = Color.White.copy(alpha = 0.65f),
        startAngle = -140f,
        sweepAngle = 210f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.46f, center.y - r * 0.46f),
        size = Size(r * 0.92f, r * 0.92f),
        style = Stroke(width = r * 0.14f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawStripesOverlay(
    center: Offset,
    r: Float,
    horizontal: Boolean
) {
    val stripeColor = Color.White.copy(alpha = 0.88f)
    val bandWidth = r * 0.18f
    if (horizontal) {
        for (offset in listOf(-r * 0.34f, 0f, r * 0.34f)) {
            drawLine(
                color = stripeColor,
                start = Offset(center.x - r * 0.72f, center.y + offset),
                end = Offset(center.x + r * 0.72f, center.y + offset),
                strokeWidth = bandWidth,
                cap = StrokeCap.Round
            )
        }
    } else {
        for (offset in listOf(-r * 0.34f, 0f, r * 0.34f)) {
            drawLine(
                color = stripeColor,
                start = Offset(center.x + offset, center.y - r * 0.72f),
                end = Offset(center.x + offset, center.y + r * 0.72f),
                strokeWidth = bandWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawStarburstBombOverlay(
    center: Offset,
    r: Float,
    glow: Color,
    pulseAngle: Float
) {
    rotate(degrees = pulseAngle, pivot = center) {
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = r * 0.96f,
            center = center,
            style = Stroke(width = r * 0.12f)
        )
        for (i in 0 until 4) {
            val angle = i * (PI / 2.0)
            val dx = (r * 1.06f * cos(angle)).toFloat()
            val dy = (r * 1.06f * sin(angle)).toFloat()
            drawCircle(
                color = glow,
                radius = r * 0.16f,
                center = Offset(center.x + dx, center.y + dy)
            )
        }
    }
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = r * 0.24f,
        center = center
    )
}

private fun DrawScope.drawPrismaticNovaCore(
    center: Offset,
    radius: Float,
    rotationDeg: Float
) {
    val petalColors = listOf(
        CandyColor.RUBY.primaryColor,
        CandyColor.CITRUS.primaryColor,
        CandyColor.MINT.primaryColor,
        CandyColor.SAPPHIRE.primaryColor,
        CandyColor.AMETHYST.primaryColor,
        CandyColor.PEACH.primaryColor
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
            center = center,
            radius = radius * 1.35f
        ),
        radius = radius * 1.35f,
        center = center
    )

    rotate(degrees = rotationDeg, pivot = center) {
        for (i in petalColors.indices) {
            val angle = (2.0 * PI / petalColors.size) * i
            val px = center.x + radius * 0.48f * cos(angle).toFloat()
            val py = center.y + radius * 0.48f * sin(angle).toFloat()
            drawCircle(
                color = petalColors[i],
                radius = radius * 0.36f,
                center = Offset(px, py)
            )
        }
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFEBF8FF), Color(0xFF8BE8FF)),
            center = center,
            radius = radius * 0.45f
        ),
        radius = radius * 0.44f,
        center = center
    )
    drawCircle(
        color = Color.White,
        radius = radius * 0.44f,
        center = center,
        style = Stroke(width = radius * 0.08f)
    )
}

fun DrawScope.drawFrostOverlay(
    topLeft: Offset,
    cellSize: Float,
    iceLayer: Int
) {
    if (iceLayer <= 0) return
    val pad = cellSize * 0.05f
    val box = Size(cellSize - pad * 2, cellSize - pad * 2)
    val tl = Offset(topLeft.x + pad, topLeft.y + pad)
    val alpha = if (iceLayer >= 2) 0.48f else 0.28f

    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFD8F7FF).copy(alpha = alpha),
                Color(0xFF7BE3FF).copy(alpha = alpha * 0.8f)
            ),
            start = tl,
            end = Offset(tl.x + box.width, tl.y + box.height)
        ),
        topLeft = tl,
        size = box,
        cornerRadius = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)
    )
    drawRoundRect(
        color = Color(0xFFBDF3FF).copy(alpha = if (iceLayer >= 2) 0.9f else 0.65f),
        topLeft = tl,
        size = box,
        cornerRadius = CornerRadius(cellSize * 0.22f, cellSize * 0.22f),
        style = Stroke(width = cellSize * (if (iceLayer >= 2) 0.07f else 0.045f))
    )
    if (iceLayer >= 2) {
        // Double-layer crystal crack lines
        drawLine(
            color = Color.White.copy(alpha = 0.7f),
            start = Offset(tl.x + box.width * 0.18f, tl.y + box.height * 0.18f),
            end = Offset(tl.x + box.width * 0.45f, tl.y + box.height * 0.42f),
            strokeWidth = cellSize * 0.035f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.7f),
            start = Offset(tl.x + box.width * 0.82f, tl.y + box.height * 0.78f),
            end = Offset(tl.x + box.width * 0.56f, tl.y + box.height * 0.54f),
            strokeWidth = cellSize * 0.035f,
            cap = StrokeCap.Round
        )
    }
}

fun DrawScope.drawBlockedAsteroidTile(
    topLeft: Offset,
    cellSize: Float
) {
    val pad = cellSize * 0.08f
    val box = Size(cellSize - pad * 2, cellSize - pad * 2)
    val tl = Offset(topLeft.x + pad, topLeft.y + pad)
    drawRoundRect(
        color = Color(0xFF140928),
        topLeft = tl,
        size = box,
        cornerRadius = CornerRadius(cellSize * 0.2f, cellSize * 0.2f)
    )
    drawRoundRect(
        color = Color(0xFF3E2672).copy(alpha = 0.65f),
        topLeft = tl,
        size = box,
        cornerRadius = CornerRadius(cellSize * 0.2f, cellSize * 0.2f),
        style = Stroke(width = cellSize * 0.04f)
    )
}
