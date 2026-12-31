package com.deepdig.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ShopOverlay(
    hud: HudState,
    onBuyUpgrade: (UpgradeType) -> Unit,
    onBuyItem: (ConsumableItem) -> Unit,
    onSellBag: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
                .background(Color(0xFF0F172A), RoundedCornerShape(20.dp))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "🛒 Mining Outpost",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Upgrade gear or stock up on boosters",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "🪙 ${hud.money}",
                        color = Color(0xFFFACC15),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Button(
                        onClick = onClose,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Text("✕", color = Color.White)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TabPill("⛏️ Upgrades", selectedTab == 0, Modifier.weight(1f)) { selectedTab = 0 }
                TabPill("🧨 Items & Boosters", selectedTab == 1, Modifier.weight(1f)) { selectedTab = 1 }
            }

            Spacer(Modifier.height(12.dp))

            // Content
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    items(UpgradeType.entries) { up ->
                        val curIdx = hud.levels[up] ?: 0
                        val tiers = UPGRADE_TIERS[up]!!
                        val curTier = tiers[curIdx]
                        val nextTier = tiers.getOrNull(curIdx + 1)

                        ShopRow(
                            icon = up.icon,
                            title = "${up.title} (Lv.${curIdx + 1})",
                            subtitle = "${curTier.label} • ${up.description}",
                            buttonText = if (nextTier == null) "MAX" else "🪙 ${nextTier.cost}",
                            enabled = nextTier != null && hud.money >= nextTier.cost,
                            onClick = { onBuyUpgrade(up) }
                        )
                    }
                } else {
                    items(ConsumableItem.entries) { item ->
                        val owned = hud.items[item] ?: 0
                        ShopRow(
                            icon = item.icon,
                            title = "${item.title} (Owned: $owned)",
                            subtitle = item.description,
                            buttonText = "🪙 ${item.cost}",
                            enabled = hud.money >= item.cost,
                            onClick = { onBuyItem(item) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bag: ${hud.bagCount}/${hud.bagCap} (auto-sells on surface)",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
                Button(
                    onClick = onSellBag,
                    enabled = hud.bagCount > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                ) {
                    Text("💰 Sell Loot", fontSize = 12.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TabPill(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Color(0xFF2563EB) else Color(0xFF1E293B),
            contentColor = Color.White
        )
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ShopRow(
    icon: String,
    title: String,
    subtitle: String,
    buttonText: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E293B), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(icon, fontSize = 24.sp)
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(subtitle, color = Color(0xFF94A3B8), fontSize = 11.sp)
            }
        }
        Spacer(Modifier.width(8.dp))
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFEAB308),
                contentColor = Color(0xFF0F172A),
                disabledContainerColor = Color(0xFF334155),
                disabledContentColor = Color(0xFF94A3B8)
            )
        ) {
            Text(buttonText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}
