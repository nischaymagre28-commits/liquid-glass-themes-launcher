# Liquid Glass Themes Launcher (Universal 32-bit & 64-bit)

A lightweight, crash-shielded, transparent **Liquid Glass Android HOME Launcher** (~762 KB) with **9 pure-cutout icon themes** (zero opaque box backgrounds behind icons), **frosted blur Liquid Glass Clock with depth parallax**, **3D / 4D / 5D wallpaper depth effects**, **custom gallery & lock screen wallpaper support**, **6 smooth sliding transitions**, and adaptive performance tuning for **2GB, 4GB, 6GB, and 8GB+ RAM** devices.

## Download APK
- **Direct APK Download (762 KB, v1 + v2 + v3 Signed):** [Download `LiquidGlassLauncher-v1.0.0-universal.apk`](https://github.com/nischaymagre28-commits/liquid-glass-themes-launcher/raw/main/releases/LiquidGlassLauncher-v1.0.0-universal.apk)
- **SHA-256:** `f7b1f8b399c3124478a1973d362d004aff8aa81ae7181a99906770f635e62b16`

- **Package**: `com.liquidglass.launcher`
- **APK Size**: ~762 KB
- **Android Versions**: Android 5.0 (API 21) – Android 16 (API 36) *(compiled with `targetSdk 35`)*
- **CPU Architecture**: Universal **32-bit** (`armeabi-v7a`, `x86`) & **64-bit** (`arm64-v8a`, `x86_64`) — pure DEX bytecode, **zero native `.so` libraries**
- **Signing**: APK Signature Scheme **v1 + v2 + v3**
- **RAM Profiles**: Auto-tunes cache, render resolution, blur downsample, and particle count for **2GB / 4GB / 6GB / 8GB+** RAM

## 9 Pure-Cutout Icon Themes
| Theme | Style |
|---|---|
| **Liquid Waterdrop** | Crystal clear refractive glass lens + crescent shine + water droplets |
| **Raindrop Pure** | Zero frame/ring/box cutout floating icons + curved glass gloss + micro droplets |
| **Emerald Marble** | Malachite veined marble medallion + brushed silver chrome bezel |
| **3D Chrome Coin** | 3D extruded metallic chrome rim coin + glossy color face + raised silver glyph |
| **Obsidian Glass** | Smoked dark crystal glass + icy cyan refraction rim |
| **Aurora Prism** | Iridescent rainbow-caustic clear glass ring |
| **Rose Marble** | Dark burgundy-obsidian marble with rose-gold veins & bezel |
| **Neon Hollow** | Ultra-transparent glowing outline icons |
| **Pure Original** | Stripped raw icons with soft floating drop shadow (no box) |

## Key Features
- **Transparent Blur Liquid Glass Clock**: Real cropped StackBlur wallpaper refraction inside numerals, water droplets, date + live battery/charging pill, 5 styles (`Waterdrop Glass`, `Frosted Blur Pill`, `Minimal Hollow`, `3D Chrome`, `Hidden`), plus size/blur/opacity/12h-24h/vertical offset controls.
- **3D / 4D / 5D Wallpaper Depth Effect**: Gyro / rotation-vector / accelerometer parallax with touch fallback, floating bokeh depth orbs (4D), and caustic shimmer + tap water ripples (5D).
- **Custom & Lock Screen Wallpaper**: Built-in HD wallpapers (`Sakura Glass`, `Emerald Aurora`, `Sapphire Chrome`), procedural presets (`Crystal Prism`, `Obsidian Rose`), `System Live` transparent mode, gallery photo import (`ACTION_OPEN_DOCUMENT`), Home/Lock/Both wallpaper applier (`FLAG_SYSTEM` / `FLAG_LOCK` with OEM chooser fallback), and full-screen Lock Screen Preview.
- **Subtle Sliding Animations**: `Smooth Glass`, `3D Cube`, `Depth Zoom`, `Liquid Stack`, `Tilt Cascade`, `Classic Flat`.
- **Frosted App Drawer & Gestures**: Swipe up for searchable app drawer, swipe down for notification shade, double-tap empty space for Clean Wallpaper View, long-press empty space for Theme Studio, long-press icon for App Info / Pin Dock / Hide / Uninstall.
- **Lag Fix & Crash Shield**: Adaptive RAM tuner, background-thread rendering, `onTrimMemory`/`onLowMemory` eviction, global uncaught exception diagnostics, and one-tap **Clear Cache / Fix Lag**.

## Build From Source
Requires Android SDK Build-Tools `35.0.0`, Platform `android-35`, and JDK 17/21.

```bash
chmod +x build_apk.sh
KEYSTORE_PASS="your-password" ./build_apk.sh
```
Output: `LiquidGlassLauncher-v1.0.0-universal.apk`
