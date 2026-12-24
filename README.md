# Lumina Studio

A native Android photo editing app built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Features
- **Filters & Effects Gallery**
  - **9 Filters:** `Golden`, `Kodak` (default 80%), `Cinema`, `Mono`, `Crisp`, `Fade`, `Moody`, `Fuji`, `Noir`
  - **4 Effects:** `Bokeh Blur`, `Film Grain`, `Warm Glow`, `Halation`
  - **2 Presets:** `Coastal Sun`, `Tokyo Neon`
  - Smooth **0%–100% intensity slider** backed by interpolated 4×5 `ColorMatrix` math
  - Live preview badge, tabular monospace strength readout, and one-tap **Original** reset
- **Photo Editor**
  - Open photos from your device (`PickVisualMedia`), handle `EDIT`/`SEND` image intents, or switch between bundled sample photos (`Coastal Hour`, `Tokyo Dusk`)
  - Press-and-hold **Compare** to preview the untouched original
  - **Undo / Redo** edit history stack
  - **Adjustments:** Brightness, Contrast, Saturation, Warmth, Vignette
  - **Transform:** Rotate 90° left/right, Flip Horizontal/Vertical, and centered crop ratios (`Original`, `1:1`, `4:3`, `3:4`, `16:9`)
  - **Dark / Light theme toggle**
- **Export & Share**
  - Save to `Pictures/Lumina Studio` via `MediaStore` (JPEG with quality slider or PNG)
  - Share directly via `FileProvider`

## Requirements
- Android 8.0+ (`minSdk 26`, `targetSdk 35`)
- JDK 17+ / Android Studio Ladybug or newer

## Build & Test
```bash
./gradlew testDebugUnitTest assembleDebug
```
The compiled debug APK is written to:
`app/build/outputs/apk/debug/app-debug.apk`

## Install on a Device
Enable **USB debugging** on your Android phone, connect it to your computer, and run:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
