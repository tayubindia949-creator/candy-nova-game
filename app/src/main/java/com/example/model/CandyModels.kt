package com.example.model

import androidx.compose.ui.graphics.Color

enum class CandyColor(
    val displayName: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color
) {
    RUBY(
        displayName = "Ruby Berry",
        primaryColor = Color(0xFFFF3366),
        secondaryColor = Color(0xFFB80D48),
        glowColor = Color(0xFFFF7A9E)
    ),
    CITRUS(
        displayName = "Solar Citrus",
        primaryColor = Color(0xFFFFC300),
        secondaryColor = Color(0xFFFF7A00),
        glowColor = Color(0xFFFFE57F)
    ),
    MINT(
        displayName = "Emerald Mint",
        primaryColor = Color(0xFF19E68C),
        secondaryColor = Color(0xFF00995C),
        glowColor = Color(0xFF8CFFC8)
    ),
    SAPPHIRE(
        displayName = "Sapphire Orb",
        primaryColor = Color(0xFF19CFFF),
        secondaryColor = Color(0xFF0066FF),
        glowColor = Color(0xFF8BE8FF)
    ),
    AMETHYST(
        displayName = "Amethyst Star",
        primaryColor = Color(0xFFB552FF),
        secondaryColor = Color(0xFF6A00E8),
        glowColor = Color(0xFFDDA8FF)
    ),
    PEACH(
        displayName = "Rose Nebula",
        primaryColor = Color(0xFFFF79B0),
        secondaryColor = Color(0xFFD9387A),
        glowColor = Color(0xFFFFB8D6)
    )
}

enum class SpecialType {
    NONE,
    STRIPED_H,
    STRIPED_V,
    BOMB,
    RAINBOW
}

data class Candy(
    val id: Long,
    val color: CandyColor,
    val special: SpecialType = SpecialType.NONE
)

data class CellPos(val row: Int, val col: Int)

data class Tile(
    val row: Int,
    val col: Int,
    val candy: Candy? = null,
    val iceLayer: Int = 0,
    val isBlocked: Boolean = false
)

data class MatchGroup(
    val cells: Set<CellPos>,
    val color: CandyColor,
    val maxHorizontalRun: Int,
    val maxVerticalRun: Int,
    val hasIntersection: Boolean
)

enum class BlastKind {
    POP,
    ROW_BEAM,
    COL_BEAM,
    CROSS_BEAM,
    BOMB_RING,
    MEGA_NOVA,
    RAINBOW_ZAP
}

data class BoardExplosion(
    val id: Long,
    val center: CellPos,
    val kind: BlastKind,
    val color: Color,
    val targetCells: List<CellPos> = emptyList()
)

data class FloatingCallout(
    val id: Long,
    val center: CellPos,
    val text: String,
    val color: Color
)

data class MoveHint(
    val first: CellPos,
    val second: CellPos
)
