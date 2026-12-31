# Deep Dig (Android)

A native Android mining & digging game built with **Kotlin**, **Jetpack Compose**, and **Android Canvas**.

## Features
- **Layered Underground World**: Dig through Grass, Dirt, Clay, Stone, and Obsidian to reach the Ancient Core Chest.
- **Ores & Gems**: Coal, Copper, Iron, Silver, Gold, Emerald, Ruby, and Diamond.
- **Gear Upgrades**: Drill, Backpack, Fuel Tank, and Jetpack.
- **Speed & Utility Items**:
  - **Dynamite** — Blasts 3x3 blocks and collects ores
  - **Turbo Boost** — 2.5x digging speed & zero fuel drain (15s)
  - **Ore Magnet** — Pulls nearby ores through walls (20s)
  - **Surface Warp** — Instant teleport back to the surface
  - **Treasure Radar** — Highlights rare gems and chests (25s)
- **Auto-Save & Haptics**: Progress saves automatically via SharedPreferences with haptic vibration feedback.

## Download APK
Every push to `main` automatically builds a debug APK via **GitHub Actions**. Go to the **Actions** tab, open the latest workflow run, and download the `deep-dig-debug-apk` artifact.
