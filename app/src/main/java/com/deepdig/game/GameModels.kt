package com.deepdig.game

import androidx.compose.ui.graphics.Color

enum class BlockType(
    val hp: Float,
    val fuelCost: Float,
    val baseColor: Color,
    val darkColor: Color,
    val accentColor: Color? = null
) {
    EMPTY(0f, 0f, Color.Transparent, Color.Transparent),
    GRASS(1.0f, 0.7f, Color(0xFF6B4423), Color(0xFF523318), Color(0xFF22C55E)),
    DIRT(1.1f, 0.9f, Color(0xFF7C4D2B), Color(0xFF5E381E)),
    CLAY(2.2f, 1.4f, Color(0xFF93543B), Color(0xFF6E3B27)),
    STONE(4.2f, 2.1f, Color(0xFF475569), Color(0xFF334155)),
    OBSIDIAN(8.5f, 3.0f, Color(0xFF3B1764), Color(0xFF240D42), Color(0xFF7C3AED)),
    BEDROCK(99999f, 0f, Color(0xFF09090B), Color(0xFF000000))
}

enum class OreType(
    val displayName: String,
    val value: Int,
    val color: Color,
    val glowColor: Color,
    val minRow: Int,
    val maxRow: Int,
    val chance: Float
) {
    COAL("Coal", 10, Color(0xFF334155), Color(0xFF64748B), 4, 34, 0.11f),
    COPPER("Copper", 18, Color(0xFFEA580C), Color(0xFFFB923C), 6, 46, 0.095f),
    IRON("Iron", 32, Color(0xFF94A3B8), Color(0xFFE2E8F0), 18, 66, 0.085f),
    SILVER("Silver", 55, Color(0xFFCBD5E1), Color(0xFFFFFFFF), 30, 82, 0.07f),
    GOLD("Gold", 95, Color(0xFFEAB308), Color(0xFFFEF08A), 42, 98, 0.06f),
    EMERALD("Emerald", 155, Color(0xFF10B981), Color(0xFF6EE7B7), 55, 108, 0.048f),
    RUBY("Ruby", 230, Color(0xFFE11D48), Color(0xFFFDA4AF), 68, 114, 0.038f),
    DIAMOND("Diamond", 380, Color(0xFF0EA5E9), Color(0xFF7DD3FC), 80, 116, 0.032f),
    CHEST("Ancient Core Chest", 1500, Color(0xFFF59E0B), Color(0xFFFEF08A), 112, 115, 0f)
}

enum class UpgradeType(val title: String, val icon: String, val description: String) {
    DRILL("Drill", "⛏️", "Dig faster through hard rock"),
    BAG("Backpack", "🎒", "Carry more ores per trip"),
    FUEL("Fuel Tank", "⚡", "More energy for deeper runs"),
    JETPACK("Jetpack", "🚀", "Fly back to the surface faster")
}

data class UpgradeLevel(val label: String, val stat: Float, val cost: Int)

val UPGRADE_TIERS: Map<UpgradeType, List<UpgradeLevel>> = mapOf(
    UpgradeType.DRILL to listOf(
        UpgradeLevel("Wooden Shovel", 1.0f, 0),
        UpgradeLevel("Iron Spade", 2.0f, 40),
        UpgradeLevel("Steel Pickaxe", 3.6f, 130),
        UpgradeLevel("Pneumatic Drill", 6.2f, 320),
        UpgradeLevel("Diamond Bore", 10.5f, 750),
        UpgradeLevel("Plasma Cutter", 18.0f, 1600)
    ),
    UpgradeType.BAG to listOf(
        UpgradeLevel("Small Pouch (10)", 10f, 0),
        UpgradeLevel("Canvas Pack (18)", 18f, 35),
        UpgradeLevel("Miner Crate (28)", 28f, 110),
        UpgradeLevel("Reinforced Vault (42)", 42f, 280),
        UpgradeLevel("Quantum Satchel (64)", 64f, 650)
    ),
    UpgradeType.FUEL to listOf(
        UpgradeLevel("Basic Cell (100)", 100f, 0),
        UpgradeLevel("Dual Cell (165)", 165f, 45),
        UpgradeLevel("Lithium Core (250)", 250f, 140),
        UpgradeLevel("Fusion Tank (380)", 380f, 350),
        UpgradeLevel("Star Reactor (560)", 560f, 800)
    ),
    UpgradeType.JETPACK to listOf(
        UpgradeLevel("Leaf Blower", 1.0f, 0),
        UpgradeLevel("Rocket Pack", 1.35f, 50),
        UpgradeLevel("Turbo Thrusters", 1.75f, 160),
        UpgradeLevel("Ion Drive", 2.3f, 420)
    )
)

enum class ConsumableItem(
    val title: String,
    val icon: String,
    val description: String,
    val cost: Int
) {
    DYNAMITE("Dynamite", "🧨", "Blasts 3x3 blocks & collects ores", 35),
    TURBO("Turbo Boost", "⚡", "2.5x dig speed & free fuel (15s)", 50),
    MAGNET("Ore Magnet", "🧲", "Pulls nearby ores through rock (20s)", 65),
    TELEPORT("Surface Warp", "🌀", "Instant teleport to surface", 40),
    RADAR("Treasure Radar", "📡", "Highlights gems & chests (25s)", 45)
}

data class TileCell(
    var type: BlockType,
    var ore: OreType? = null,
    var hp: Float = type.hp,
    var variant: Int = 0
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var color: Color,
    var life: Float,
    var maxLife: Float
)

data class FloatingPopup(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var life: Float = 1.15f
)

data class HudState(
    val money: Int = 0,
    val depth: Int = 0,
    val maxDepth: Int = 0,
    val bagCount: Int = 0,
    val bagCap: Int = 10,
    val fuel: Float = 100f,
    val maxFuel: Float = 100f,
    val levels: Map<UpgradeType, Int> = UpgradeType.entries.associateWith { 0 },
    val items: Map<ConsumableItem, Int> = ConsumableItem.entries.associateWith { 0 },
    val turboTimer: Float = 0f,
    val magnetTimer: Float = 0f,
    val radarTimer: Float = 0f,
    val won: Boolean = false,
    val outOfFuelUnderground: Boolean = false
)
