package com.deepdig.game

import android.content.Context

class SaveManager(context: Context) {
    private val prefs = context.getSharedPreferences("deep_dig_save", Context.MODE_PRIVATE)

    fun save(
        money: Int,
        maxDepth: Int,
        levels: Map<UpgradeType, Int>,
        items: Map<ConsumableItem, Int>
    ) {
        prefs.edit().apply {
            putInt("money", money)
            putInt("maxDepth", maxDepth)
            levels.forEach { (k, v) -> putInt("lvl_${k.name}", v) }
            items.forEach { (k, v) -> putInt("item_${k.name}", v) }
            apply()
        }
    }

    fun loadMoney(): Int = prefs.getInt("money", 0)
    fun loadMaxDepth(): Int = prefs.getInt("maxDepth", 0)

    fun loadLevels(): MutableMap<UpgradeType, Int> {
        val map = mutableMapOf<UpgradeType, Int>()
        UpgradeType.entries.forEach {
            val maxIdx = (UPGRADE_TIERS[it]?.size ?: 1) - 1
            map[it] = prefs.getInt("lvl_${it.name}", 0).coerceIn(0, maxIdx)
        }
        return map
    }

    fun loadItems(): MutableMap<ConsumableItem, Int> {
        val map = mutableMapOf<ConsumableItem, Int>()
        ConsumableItem.entries.forEach {
            val defaultCount = if (it == ConsumableItem.DYNAMITE) 1 else 0
            map[it] = prefs.getInt("item_${it.name}", defaultCount).coerceAtLeast(0)
        }
        return map
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
