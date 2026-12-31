package com.deepdig.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val popupPaint = Paint().apply {
    isAntiAlias = true
    textAlign = Paint.Align.CENTER
    textSize = 34f
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
}

private val signPaint = Paint().apply {
    isAntiAlias = true
    textAlign = Paint.Align.CENTER
    textSize = 20f
    color = android.graphics.Color.WHITE
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
}

fun DrawScope.renderGame(engine: GameEngine) {
    val tile = GameEngine.TILE
    val shakeX = if (engine.shake > 0f) (Random.nextFloat() - 0.5f) * engine.shake else 0f
    val shakeY = if (engine.shake > 0f) (Random.nextFloat() - 0.5f) * engine.shake else 0f

    translate(left = shakeX, top = shakeY) {
        // Sky gradient
        val groundY = GameEngine.SURFACE_ROW * tile - engine.camY
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0284C7), Color(0xFF7DD3FC)),
                startY = -engine.camY,
                endY = max(10f, groundY + 40f)
            ),
            size = size
        )

        // Underground dark backdrop
        if (groundY < size.height) {
            drawRect(
                color = Color(0xFF14110F),
                topLeft = Offset(0f, max(0f, groundY)),
                size = Size(size.width, size.height - max(0f, groundY) + 20f)
            )
        }

        // Clouds
        if (engine.camY < 260f) {
            val cloudColor = Color.White.copy(alpha = 0.78f)
            val clouds = listOf(
                Triple(140f, 80f, 46f),
                Triple(460f, 55f, 58f),
                Triple(820f, 90f, 48f),
                Triple(1050f, 65f, 52f)
            )
            for ((cx, cy, r) in clouds) {
                val sx = cx - engine.camX * 0.35f
                val sy = cy - engine.camY
                drawCircle(cloudColor, r * 0.52f, Offset(sx, sy))
                drawCircle(cloudColor, r * 0.62f, Offset(sx + r * 0.45f, sy - 8f))
                drawCircle(cloudColor, r * 0.46f, Offset(sx + r * 0.9f, sy))
            }
        }

        // Surface Outpost Hut
        val hutX = 4f * tile - engine.camX
        val hutY = (GameEngine.SURFACE_ROW - 1.6f) * tile - engine.camY
        if (hutY + 120f > 0f && hutY < size.height) {
            drawRoundRect(
                color = Color(0xFF78350F),
                topLeft = Offset(hutX, hutY + 26f),
                size = Size(116f, 76f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            val roof = Path().apply {
                moveTo(hutX - 12f, hutY + 30f)
                lineTo(hutX + 58f, hutY - 12f)
                lineTo(hutX + 128f, hutY + 30f)
                close()
            }
            drawPath(roof, Color(0xFFDC2626))
            drawRoundRect(
                color = Color(0xFFFEF08A),
                topLeft = Offset(hutX + 40f, hutY + 50f),
                size = Size(36f, 52f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawContext.canvas.nativeCanvas.drawText("OUTPOST", hutX + 58f, hutY + 22f, signPaint)
        }

        // Visible tiles
        val startC = max(0, floor(engine.camX / tile).toInt())
        val endC = min(GameEngine.COLS - 1, ceil((engine.camX + size.width) / tile).toInt())
        val startR = max(0, floor(engine.camY / tile).toInt())
        val endR = min(GameEngine.ROWS - 1, ceil((engine.camY + size.height) / tile).toInt())

        for (r in startR..endR) {
            for (c in startC..endC) {
                val cell = engine.grid[r][c]
                if (cell.type == BlockType.EMPTY) continue
                val x = c * tile - engine.camX
                val y = r * tile - engine.camY

                // Base block with subtle bevel
                drawRect(cell.type.baseColor, Offset(x, y), Size(tile + 0.8f, tile + 0.8f))
                drawRect(cell.type.darkColor, Offset(x, y + tile - 5f), Size(tile + 0.8f, 5f))
                drawRect(Color.White.copy(alpha = 0.06f), Offset(x, y), Size(tile, 3f))

                // Procedural rock/dirt texture specks
                val v = cell.variant
                drawCircle(
                    color = cell.type.darkColor.copy(alpha = 0.55f),
                    radius = 4f + v,
                    center = Offset(x + 14f + v * 9f, y + 18f + (v % 2) * 18f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = 3f,
                    center = Offset(x + 44f - v * 6f, y + 40f - v * 4f)
                )

                // Grass top
                val accent = cell.type.accentColor
                if (cell.type == BlockType.GRASS && accent != null) {
                    drawRect(accent, Offset(x, y), Size(tile + 0.8f, 14f))
                    drawRect(Color(0xFF15803D), Offset(x, y + 12f), Size(tile + 0.8f, 4f))
                }

                // Ore rendering
                val ore = cell.ore
                if (ore != null) {
                    val pulse = 0.85f + 0.15f * sin(engine.timeSec * 4f + r + c)
                    if (ore == OreType.CHEST) {
                        drawRoundRect(
                            color = Color(0xFFB45309),
                            topLeft = Offset(x + 10f, y + 16f),
                            size = Size(44f, 32f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRect(Color(0xFFFDE047), Offset(x + 10f, y + 28f), Size(44f, 6f))
                        drawRect(Color(0xFFFEF08A), Offset(x + 28f, y + 22f), Size(8f, 14f))
                    } else {
                        drawCircle(
                            color = ore.glowColor.copy(alpha = 0.25f * pulse),
                            radius = 22f,
                            center = Offset(x + tile / 2f, y + tile / 2f)
                        )
                        val gem = Path().apply {
                            moveTo(x + 22f, y + 14f)
                            lineTo(x + 44f, y + 20f)
                            lineTo(x + 48f, y + 40f)
                            lineTo(x + 28f, y + 50f)
                            lineTo(x + 14f, y + 34f)
                            close()
                        }
                        drawPath(gem, ore.color)
                        drawCircle(ore.glowColor.copy(alpha = 0.85f), 5f, Offset(x + 26f, y + 24f))
                    }

                    // Radar highlight ring
                    if (engine.radarTimer > 0f && ore.value >= 55) {
                        drawCircle(
                            color = Color(0xFF34D399).copy(alpha = 0.7f * pulse),
                            radius = 28f + 4f * pulse,
                            center = Offset(x + tile / 2f, y + tile / 2f),
                            style = Stroke(width = 3f)
                        )
                    }
                }

                // Digging cracks
                if (engine.digCol == c && engine.digRow == r) {
                    val ratio = (engine.digProgress / cell.type.hp).coerceIn(0f, 1f)
                    val cx = x + tile / 2f
                    val cy = y + tile / 2f
                    drawLine(Color.Black.copy(alpha = 0.8f), Offset(cx, cy), Offset(cx - 20f * ratio, cy - 16f * ratio), 3f)
                    drawLine(Color.Black.copy(alpha = 0.8f), Offset(cx, cy), Offset(cx + 22f * ratio, cy + 14f * ratio), 3f)
                    drawLine(Color.Black.copy(alpha = 0.8f), Offset(cx, cy), Offset(cx - 10f * ratio, cy + 22f * ratio), 3f)
                }
            }
        }

        // Draw Player
        val px = engine.px - engine.camX
        val py = engine.py - engine.camY
        val pw = engine.pw
        val ph = engine.ph

        // Turbo aura
        if (engine.turboTimer > 0f) {
            drawCircle(
                color = Color(0xFFFACC15).copy(alpha = 0.25f),
                radius = 44f,
                center = Offset(px + pw / 2f, py + ph / 2f)
            )
        }
        // Magnet aura
        if (engine.magnetTimer > 0f) {
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.35f),
                radius = 58f,
                center = Offset(px + pw / 2f, py + ph / 2f),
                style = Stroke(width = 2.5f)
            )
        }

        // Jetpack
        val packX = if (engine.facing > 0) px - 8f else px + pw - 2f
        drawRoundRect(Color(0xFF64748B), Offset(packX, py + 14f), Size(10f, 24f), CornerRadius(3f, 3f))

        // Body
        drawRoundRect(Color(0xFF2563EB), Offset(px + 4f, py + 18f), Size(pw - 8f, ph - 20f), CornerRadius(6f, 6f))
        // Head
        drawRoundRect(Color(0xFFFED7AA), Offset(px + 8f, py + 4f), Size(pw - 16f, 18f), CornerRadius(5f, 5f))
        // Helmet
        drawRoundRect(Color(0xFFFACC15), Offset(px + 3f, py), Size(pw - 6f, 10f), CornerRadius(4f, 4f))
        // Headlamp
        val lampX = if (engine.facing > 0) px + pw - 10f else px + 4f
        drawRect(Color.White, Offset(lampX, py + 2f), Size(6f, 6f))
        // Eye
        val eyeX = if (engine.facing > 0) px + pw - 15f else px + 11f
        drawRect(Color(0xFF0F172A), Offset(eyeX, py + 11f), Size(4f, 5f))
        // Drill
        val drillX = if (engine.facing > 0) px + pw - 2f else px - 14f
        val drillColor = if (engine.turboTimer > 0f) Color(0xFFFDE047) else Color(0xFFE2E8F0)
        drawRoundRect(drillColor, Offset(drillX, py + 26f), Size(16f, 7f), CornerRadius(2f, 2f))

        // Underground darkness & headlamp glow
        val depth = max(0f, (engine.py / tile) - GameEngine.SURFACE_ROW)
        val darkness = min(0.76f, depth * 0.011f)
        if (darkness > 0.02f && engine.radarTimer <= 0f) {
            val lightCenter = Offset(px + pw / 2f, py + ph / 2f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFF020617).copy(alpha = darkness)),
                    center = lightCenter,
                    radius = 360f
                ),
                size = size
            )
        }

        // Particles
        for (p in engine.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawRect(
                color = p.color.copy(alpha = alpha),
                topLeft = Offset(p.x - engine.camX, p.y - engine.camY),
                size = Size(p.size, p.size)
            )
        }

        // Floating popups
        for (pop in engine.popups) {
            val alpha = (pop.life * 1.3f).coerceIn(0f, 1f)
            val sx = pop.x - engine.camX
            val sy = pop.y - engine.camY
            popupPaint.color = android.graphics.Color.argb((alpha * 220).toInt(), 0, 0, 0)
            drawContext.canvas.nativeCanvas.drawText(pop.text, sx + 2f, sy + 2f, popupPaint)
            popupPaint.color = pop.color.copy(alpha = alpha).toArgb()
            drawContext.canvas.nativeCanvas.drawText(pop.text, sx, sy, popupPaint)
        }
    }
}
