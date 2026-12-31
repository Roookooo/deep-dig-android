package com.deepdig.game

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class GameEngine(
    private val saveManager: SaveManager,
    private val onHaptic: (Boolean) -> Unit
) {
    companion object {
        const val TILE = 64f
        const val COLS = 18
        const val SURFACE_ROW = 4
        const val ROWS = 118
    }

    lateinit var grid: Array<Array<TileCell>>
    val particles = mutableListOf<Particle>()
    val popups = mutableListOf<FloatingPopup>()

    var money: Int = 0
    var maxDepth: Int = 0
    val bag = mutableListOf<OreType>()
    var levels = mutableMapOf<UpgradeType, Int>()
    var items = mutableMapOf<ConsumableItem, Int>()

    // Player state
    var px = (COLS / 2) * TILE
    var py = (SURFACE_ROW - 1) * TILE
    var vx = 0f
    var vy = 0f
    val pw = TILE * 0.70f
    val ph = TILE * 0.80f
    var facing = 1
    var fuel = 100f
    var onGround = false
    var jetpackOn = false

    // Digging state
    var digCol = -1
    var digRow = -1
    var digProgress = 0f

    // Active booster timers
    var turboTimer = 0f
    var magnetTimer = 0f
    var radarTimer = 0f

    // Camera & juice
    var camX = 0f
    var camY = 0f
    var shake = 0f
    var won = false
    var showWinDialog = false
    var timeSec = 0f

    // Input flags
    var inputLeft = false
    var inputRight = false
    var inputDown = false
    var inputUp = false

    init {
        loadOrReset(fromSave = true)
    }

    fun getDrillPower(): Float {
        val base = UPGRADE_TIERS[UpgradeType.DRILL]!![levels[UpgradeType.DRILL] ?: 0].stat
        return if (turboTimer > 0f) base * 2.5f else base
    }

    fun getBagCap(): Int = UPGRADE_TIERS[UpgradeType.BAG]!![levels[UpgradeType.BAG] ?: 0].stat.toInt()
    fun getMaxFuel(): Float = UPGRADE_TIERS[UpgradeType.FUEL]!![levels[UpgradeType.FUEL] ?: 0].stat
    fun getJetSpeed(): Float = UPGRADE_TIERS[UpgradeType.JETPACK]!![levels[UpgradeType.JETPACK] ?: 0].stat

    fun loadOrReset(fromSave: Boolean) {
        if (fromSave) {
            money = saveManager.loadMoney()
            maxDepth = saveManager.loadMaxDepth()
            levels = saveManager.loadLevels()
            items = saveManager.loadItems()
        } else {
            saveManager.clear()
            money = 0
            maxDepth = 0
            levels = UpgradeType.entries.associateWith { 0 }.toMutableMap()
            items = ConsumableItem.entries.associateWith {
                if (it == ConsumableItem.DYNAMITE) 1 else 0
            }.toMutableMap()
        }
        bag.clear()
        particles.clear()
        popups.clear()
        turboTimer = 0f
        magnetTimer = 0f
        radarTimer = 0f
        won = false
        showWinDialog = false
        generateWorld()
        px = (COLS / 2) * TILE + (TILE - pw) / 2f
        py = (SURFACE_ROW - 1) * TILE
        vx = 0f
        vy = 0f
        fuel = getMaxFuel()
        digCol = -1
        digRow = -1
        digProgress = 0f
    }

    private fun generateWorld() {
        grid = Array(ROWS) { r ->
            Array(COLS) { c ->
                when {
                    r < SURFACE_ROW -> TileCell(BlockType.EMPTY)
                    r == SURFACE_ROW -> TileCell(BlockType.GRASS, variant = Random.nextInt(3))
                    r >= ROWS - 2 -> TileCell(BlockType.BEDROCK)
                    else -> {
                        var type = when {
                            r > 76 -> BlockType.OBSIDIAN
                            r > 44 -> BlockType.STONE
                            r > 18 -> BlockType.CLAY
                            else -> BlockType.DIRT
                        }
                        if (r in 17..20 && Random.nextFloat() < 0.45f) type = BlockType.CLAY
                        if (r in 42..46 && Random.nextFloat() < 0.45f) type = BlockType.STONE
                        if (r in 74..78 && Random.nextFloat() < 0.45f) type = BlockType.OBSIDIAN

                        var ore: OreType? = null
                        for (o in OreType.entries) {
                            if (o == OreType.CHEST) continue
                            if (r in o.minRow..o.maxRow && Random.nextFloat() < o.chance) {
                                ore = o
                                break
                            }
                        }
                        TileCell(type, ore, type.hp, Random.nextInt(4))
                    }
                }
            }
        }

        val chestCol = (COLS / 2) + Random.nextInt(-2, 3)
        val chestRow = ROWS - 4
        grid[chestRow][chestCol] = TileCell(BlockType.OBSIDIAN, OreType.CHEST, BlockType.OBSIDIAN.hp)
    }

    fun getHudState(): HudState {
        val depth = max(0, floor((py + ph) / TILE).toInt() - SURFACE_ROW)
        return HudState(
            money = money,
            depth = depth,
            maxDepth = maxDepth,
            bagCount = bag.size,
            bagCap = getBagCap(),
            fuel = fuel,
            maxFuel = getMaxFuel(),
            levels = levels.toMap(),
            items = items.toMap(),
            turboTimer = turboTimer,
            magnetTimer = magnetTimer,
            radarTimer = radarTimer,
            won = showWinDialog,
            outOfFuelUnderground = fuel <= 0f && depth > 0
        )
    }

    fun buyUpgrade(type: UpgradeType): Boolean {
        val cur = levels[type] ?: 0
        val tiers = UPGRADE_TIERS[type] ?: return false
        if (cur + 1 >= tiers.size) return false
        val next = tiers[cur + 1]
        if (money < next.cost) return false
        money -= next.cost
        levels[type] = cur + 1
        if (type == UpgradeType.FUEL) fuel = getMaxFuel()
        persist()
        onHaptic(false)
        return true
    }

    fun buyItem(item: ConsumableItem): Boolean {
        if (money < item.cost) return false
        money -= item.cost
        items[item] = (items[item] ?: 0) + 1
        persist()
        onHaptic(false)
        return true
    }

    fun useItem(item: ConsumableItem): Boolean {
        val count = items[item] ?: 0
        if (count <= 0) return false
        items[item] = count - 1
        when (item) {
            ConsumableItem.DYNAMITE -> triggerDynamite()
            ConsumableItem.TURBO -> {
                turboTimer = 15f
                addPopup(px + pw / 2f, py - 10f, "⚡ TURBO 15s!", Color(0xFFFACC15))
            }
            ConsumableItem.MAGNET -> {
                magnetTimer = 20f
                addPopup(px + pw / 2f, py - 10f, "🧲 MAGNET 20s!", Color(0xFF38BDF8))
            }
            ConsumableItem.TELEPORT -> {
                px = (COLS / 2) * TILE + (TILE - pw) / 2f
                py = (SURFACE_ROW - 1) * TILE
                vx = 0f
                vy = 0f
                fuel = getMaxFuel()
                spawnParticles(px + pw / 2f, py + ph / 2f, Color(0xFFA855F7), 18)
                addPopup(px + pw / 2f, py - 12f, "🌀 WARPED!", Color(0xFFC084FC))
            }
            ConsumableItem.RADAR -> {
                radarTimer = 25f
                addPopup(px + pw / 2f, py - 10f, "📡 RADAR 25s!", Color(0xFF34D399))
            }
        }
        persist()
        onHaptic(item == ConsumableItem.DYNAMITE)
        return true
    }

    private fun triggerDynamite() {
        val centerC = floor((px + pw / 2f) / TILE).toInt()
        val centerR = floor((py + ph / 2f) / TILE).toInt()
        shake = 14f
        for (dr in -1..1) {
            for (dc in -1..1) {
                val r = centerR + dr
                val c = centerC + dc
                if (r in SURFACE_ROW until ROWS - 2 && c in 0 until COLS) {
                    val cell = grid[r][c]
                    if (cell.type != BlockType.EMPTY && cell.type != BlockType.BEDROCK) {
                        collectCellOre(cell, c, r)
                        spawnParticles(c * TILE + TILE / 2f, r * TILE + TILE / 2f, Color(0xFFFB923C), 8)
                        grid[r][c] = TileCell(BlockType.EMPTY)
                    }
                }
            }
        }
        addPopup(px + pw / 2f, py - 14f, "💥 BOOM!", Color(0xFFFB923C))
    }

    fun emergencyRescue() {
        val lost = (bag.size * 0.25f).toInt()
        repeat(lost) { if (bag.isNotEmpty()) bag.removeAt(0) }
        px = (COLS / 2) * TILE + (TILE - pw) / 2f
        py = (SURFACE_ROW - 1) * TILE
        vx = 0f
        vy = 0f
        fuel = getMaxFuel()
        digCol = -1
        digRow = -1
        addPopup(px + pw / 2f, py - 12f, if (lost > 0) "Rescued (-$lost ores)" else "Rescued!", Color(0xFFFB923C))
    }

    fun sellBag() {
        if (bag.isEmpty()) return
        val total = bag.sumOf { it.value }
        money += total
        bag.clear()
        addPopup(px + pw / 2f, py - 14f, "+$total 🪙", Color(0xFF4ADE80))
        persist()
    }

    private fun persist() {
        saveManager.save(money, maxDepth, levels, items)
    }

    private fun isSolid(c: Int, r: Int): Boolean {
        if (c < 0 || c >= COLS || r >= ROWS) return true
        if (r < 0) return false
        return grid[r][c].type != BlockType.EMPTY
    }

    private fun collectCellOre(cell: TileCell, c: Int, r: Int) {
        val ore = cell.ore ?: return
        spawnParticles(c * TILE + TILE / 2f, r * TILE + TILE / 2f, ore.glowColor, 14)
        if (ore == OreType.CHEST) {
            money += ore.value
            addPopup(c * TILE + TILE / 2f, r * TILE, "+${ore.value} 🪙 TREASURE!", Color(0xFFFEF08A))
            if (!won) {
                won = true
                showWinDialog = true
            }
            persist()
        } else if (bag.size < getBagCap()) {
            bag.add(ore)
            addPopup(c * TILE + TILE / 2f, r * TILE, "+${ore.displayName}", ore.glowColor)
        } else {
            addPopup(c * TILE + TILE / 2f, r * TILE, "Bag Full!", Color(0xFFF87171))
        }
    }

    private fun tryDig(c: Int, r: Int, dt: Float) {
        if (c !in 0 until COLS || r !in 0 until ROWS) return
        val cell = grid[r][c]
        if (cell.type == BlockType.EMPTY || cell.type == BlockType.BEDROCK) return
        if (fuel <= 0f && turboTimer <= 0f) return

        if (digCol != c || digRow != r) {
            digCol = c
            digRow = r
            digProgress = 0f
        }

        digProgress += getDrillPower() * dt * 2.9f
        if (Random.nextFloat() < 0.35f) {
            spawnParticles(c * TILE + TILE / 2f, r * TILE + TILE / 2f, cell.type.baseColor, 1)
        }

        if (digProgress >= cell.hp) {
            if (turboTimer <= 0f) {
                fuel = max(0f, fuel - cell.type.fuelCost)
            }
            spawnParticles(c * TILE + TILE / 2f, r * TILE + TILE / 2f, cell.type.baseColor, 10)
            shake = min(9f, 2f + cell.hp * 0.55f)
            collectCellOre(cell, c, r)
            grid[r][c] = TileCell(BlockType.EMPTY)
            digCol = -1
            digRow = -1
            digProgress = 0f
            onHaptic(false)
        }
    }

    fun update(dt: Float, viewW: Float, viewH: Float, paused: Boolean) {
        timeSec += dt
        if (paused) return

        if (turboTimer > 0f) turboTimer = max(0f, turboTimer - dt)
        if (magnetTimer > 0f) {
            magnetTimer = max(0f, magnetTimer - dt)
            pullNearbyOres()
        }
        if (radarTimer > 0f) radarTimer = max(0f, radarTimer - dt)

        val moveSpeed = 300f
        val gravity = 980f
        val jetThrust = 1260f * getJetSpeed()

        val dirX = (if (inputRight) 1 else 0) - (if (inputLeft) 1 else 0)
        if (dirX != 0) {
            facing = dirX
            vx = dirX * moveSpeed
        } else {
            vx *= 0.72f
            if (abs(vx) < 6f) vx = 0f
        }

        jetpackOn = false
        if (inputUp && (fuel > 0f || turboTimer > 0f)) {
            vy -= jetThrust * dt
            val maxUp = -430f * getJetSpeed()
            if (vy < maxUp) vy = maxUp
            if (turboTimer <= 0f) fuel = max(0f, fuel - 6.2f * dt)
            jetpackOn = true
            if (Random.nextFloat() < 0.65f) {
                spawnParticles(
                    px + pw / 2f - facing * 10f,
                    py + ph,
                    if (Random.nextBoolean()) Color(0xFFFB923C) else Color(0xFFFDE047),
                    1
                )
            }
        } else {
            vy = min(720f, vy + gravity * dt)
        }

        // Move X
        var nextX = px + vx * dt
        val topRow = floor((py + 6f) / TILE).toInt()
        val botRow = floor((py + ph - 6f) / TILE).toInt()
        var blockedSide = false
        var sideCol = -1

        if (dirX > 0) {
            val rightCol = floor((nextX + pw) / TILE).toInt()
            if (isSolid(rightCol, topRow) || isSolid(rightCol, botRow)) {
                nextX = rightCol * TILE - pw - 0.1f
                blockedSide = true
                sideCol = rightCol
            }
        } else if (dirX < 0) {
            val leftCol = floor(nextX / TILE).toInt()
            if (isSolid(leftCol, topRow) || isSolid(leftCol, botRow)) {
                nextX = (leftCol + 1) * TILE + 0.1f
                blockedSide = true
                sideCol = leftCol
            }
        }
        px = nextX.coerceIn(2f, COLS * TILE - pw - 2f)

        // Move Y
        var nextY = py + vy * dt
        val leftCol = floor((px + 6f) / TILE).toInt()
        val rightCol = floor((px + pw - 6f) / TILE).toInt()
        onGround = false

        if (vy > 0f) {
            val belowRow = floor((nextY + ph) / TILE).toInt()
            if (isSolid(leftCol, belowRow) || isSolid(rightCol, belowRow)) {
                nextY = belowRow * TILE - ph - 0.1f
                vy = 0f
                onGround = true
            }
        } else if (vy < 0f) {
            val aboveRow = floor(nextY / TILE).toInt()
            if (isSolid(leftCol, aboveRow) || isSolid(rightCol, aboveRow)) {
                nextY = (aboveRow + 1) * TILE + 0.1f
                vy = 0f
            }
        }
        py = max(0f, nextY)

        // Digging
        val centerC = floor((px + pw / 2f) / TILE).toInt()
        val centerR = floor((py + ph / 2f) / TILE).toInt()
        if (inputDown && onGround) {
            val belowR = floor((py + ph + 6f) / TILE).toInt()
            tryDig(centerC, belowR, dt)
        } else if (blockedSide && sideCol >= 0) {
            tryDig(sideCol, centerR, dt)
        } else {
            digCol = -1
            digRow = -1
            digProgress = 0f
        }

        // Depth tracking & surface refill/sell
        val depth = max(0, floor((py + ph) / TILE).toInt() - SURFACE_ROW)
        if (depth > maxDepth) {
            maxDepth = depth
            persist()
        }
        if (depth == 0) {
            if (fuel < getMaxFuel()) fuel = min(getMaxFuel(), fuel + 140f * dt)
            if (bag.isNotEmpty()) sellBag()
        }

        // Smooth camera
        if (viewW > 0f && viewH > 0f) {
            val targetCamX = px + pw / 2f - viewW / 2f
            val targetCamY = py + ph / 2f - viewH * 0.42f
            val maxCamX = max(0f, COLS * TILE - viewW)
            val maxCamY = max(0f, ROWS * TILE - viewH)
            camX += (targetCamX.coerceIn(0f, maxCamX) - camX) * min(1f, dt * 8f)
            camY += (targetCamY.coerceIn(0f, maxCamY) - camY) * min(1f, dt * 8f)
        }

        // Update particles
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 580f * dt
            p.life -= dt
            if (p.life <= 0f) pIter.remove()
        }

        // Update popups
        val popIter = popups.iterator()
        while (popIter.hasNext()) {
            val pop = popIter.next()
            pop.y -= 54f * dt
            pop.life -= dt
            if (pop.life <= 0f) popIter.remove()
        }

        if (shake > 0f) shake = max(0f, shake - dt * 28f)
    }

    private fun pullNearbyOres() {
        if (bag.size >= getBagCap()) return
        val centerC = floor((px + pw / 2f) / TILE).toInt()
        val centerR = floor((py + ph / 2f) / TILE).toInt()
        for (dr in -2..2) {
            for (dc in -2..2) {
                val r = centerR + dr
                val c = centerC + dc
                if (r in SURFACE_ROW until ROWS - 2 && c in 0 until COLS) {
                    val cell = grid[r][c]
                    if (cell.ore != null && cell.ore != OreType.CHEST && bag.size < getBagCap()) {
                        collectCellOre(cell, c, r)
                        cell.ore = null
                    }
                }
            }
        }
    }

    private fun spawnParticles(wx: Float, wy: Float, color: Color, count: Int) {
        repeat(count) {
            val life = 0.35f + Random.nextFloat() * 0.3f
            particles.add(
                Particle(
                    x = wx,
                    y = wy,
                    vx = (Random.nextFloat() - 0.5f) * 240f,
                    vy = (Random.nextFloat() - 0.8f) * 220f,
                    size = 5f + Random.nextFloat() * 6f,
                    color = color,
                    life = life,
                    maxLife = life
                )
            )
        }
    }

    private fun addPopup(wx: Float, wy: Float, text: String, color: Color) {
        popups.add(FloatingPopup(wx, wy, text, color))
    }
}
