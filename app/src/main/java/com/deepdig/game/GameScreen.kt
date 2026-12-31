package com.deepdig.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

@Composable
fun GameScreen(engine: GameEngine) {
    var hud by remember { mutableStateOf(engine.getHudState()) }
    var shopOpen by remember { mutableStateOf(false) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // 60 FPS Game Loop
    LaunchedEffect(Unit) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = min(0.05f, (now - lastNanos) / 1_000_000_000f)
                lastNanos = now
                engine.update(
                    dt = dt,
                    viewW = canvasSize.width.toFloat(),
                    viewH = canvasSize.height.toFloat(),
                    paused = shopOpen
                )
                hud = engine.getHudState()
                frameTick = now
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020617))
            .systemBarsPadding()
    ) {
        // Main Game Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick
            renderGame(engine)
        }

        // Top HUD Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCC0F172A), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Depth & Money
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${hud.depth}m",
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "🪙 ${hud.money}",
                        color = Color(0xFFFACC15),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "🎒 ${hud.bagCount}/${hud.bagCap}",
                        color = if (hud.bagCount >= hud.bagCap) Color(0xFFFB923C) else Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }

                // Shop button
                Button(
                    onClick = { shopOpen = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("🛒 Shop", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Fuel Bar + Active Booster Timers
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val fuelPct = (hud.fuel / hud.maxFuel).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xCC0F172A), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("⚡", fontSize = 13.sp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF1E293B))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fuelPct)
                                .background(
                                    if (hud.turboTimer > 0f) Color(0xFFFACC15)
                                    else if (fuelPct < 0.25f) Color(0xFFEF4444)
                                    else Color(0xFF22C55E)
                                )
                        )
                    }
                    Text("${(fuelPct * 100).toInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                if (hud.outOfFuelUnderground) {
                    Button(
                        onClick = { engine.emergencyRescue() },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        Text("🆘 Rescue", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Active Booster Chips
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (hud.turboTimer > 0f) BoosterChip("⚡ ${hud.turboTimer.toInt()}s", Color(0xFFEAB308))
                if (hud.magnetTimer > 0f) BoosterChip("🧲 ${hud.magnetTimer.toInt()}s", Color(0xFF0284C7))
                if (hud.radarTimer > 0f) BoosterChip("📡 ${hud.radarTimer.toInt()}s", Color(0xFF059669))
            }
        }

        // Bottom Controls: Quick Item Bar + Touch D-Pad & Jetpack
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick-use Consumable Items Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                ConsumableItem.entries.forEach { item ->
                    val count = hud.items[item] ?: 0
                    ItemQuickButton(
                        icon = item.icon,
                        count = count,
                        onClick = { engine.useItem(item) }
                    )
                }
            }

            // Thumb Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left / Down / Right
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HoldControlButton("◀", 62.dp, Color(0xCC1E293B)) { engine.inputLeft = it }
                    HoldControlButton("▼", 62.dp, Color(0xCC1E293B)) { engine.inputDown = it }
                    HoldControlButton("▶", 62.dp, Color(0xCC1E293B)) { engine.inputRight = it }
                }

                // Jetpack Up Button
                HoldControlButton("🚀", 72.dp, Color(0xDD2563EB)) { engine.inputUp = it }
            }
        }

        // Shop Overlay
        if (shopOpen) {
            ShopOverlay(
                hud = hud,
                onBuyUpgrade = { engine.buyUpgrade(it) },
                onBuyItem = { engine.buyItem(it) },
                onSellBag = { engine.sellBag() },
                onClose = { shopOpen = false }
            )
        }

        // Victory Dialog
        if (hud.won) {
            AlertDialog(
                onDismissRequest = { engine.showWinDialog = false },
                containerColor = Color(0xFF0F172A),
                titleContentColor = Color.White,
                textContentColor = Color(0xFFCBD5E1),
                title = { Text("🏆 You Reached the Core!") },
                text = { Text("You dug all the way down and discovered the Ancient Core Chest (+1500 🪙)!") },
                confirmButton = {
                    Button(onClick = { engine.showWinDialog = false }) {
                        Text("Keep Digging")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { engine.loadOrReset(fromSave = false) }) {
                        Text("New World", color = Color(0xFF94A3B8))
                    }
                }
            )
        }
    }
}

@Composable
private fun BoosterChip(text: String, bg: Color) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .background(bg, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun ItemQuickButton(icon: String, count: Int, onClick: () -> Unit) {
    val active = count > 0
    Button(
        onClick = onClick,
        enabled = active,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xCC0F172A),
            disabledContainerColor = Color(0x660F172A)
        ),
        modifier = Modifier.border(
            1.dp,
            if (active) Color(0xFF38BDF8) else Color(0xFF334155),
            RoundedCornerShape(12.dp)
        )
    ) {
        Text("$icon $count", color = if (active) Color.White else Color(0xFF64748B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HoldControlButton(
    label: String,
    sizeDp: androidx.compose.ui.unit.Dp,
    bgColor: Color,
    onHoldChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(if (pressed) Color(0xFF38BDF8) else bgColor)
            .border(2.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHoldChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onHoldChange(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
