# GameHub RTSS (Android Custom Performance Overlay)

**GameHub RTSS** is a native Kotlin + Jetpack Compose Android application inspired by **MSI Afterburner** and **RivaTuner Statistics Server (RTSS)**. It recreates the classic compact, monospace, transparent RTSS HUD on Android and floats above other apps and games using `SYSTEM_ALERT_WINDOW`.

> **Dummy Telemetry Mode (v1.0):** All performance values are manually editable by the user. This version does not perform root or kernel hardware polling.

## Features

- **Classic RTSS Overlay Renderer (`OverlayRenderer.kt`)**:
  - Transparent dark backing, crisp tabular monospace alignment, drop-shadow text, customizable label/value colors, left/center/right alignment, row spacing, letter spacing, borders, scale, and opacity.
  - Supports both **Classic RTSS Stacked Rows** and **Freeform Drag-and-Drop Canvas** positioning.
- **Manually Editable Dummy Statistics (`OverlayEditor.kt`, `ElementStyleInspector.kt`)**:
  - Includes CPU Name, CPU Usage (%), CPU Temp (°C), CPU Clock (MHz), RAM Usage (MB), GPU Name, GPU Usage (%), GPU Temp (°C), GPU Clock (MHz), VRAM Usage (MB), Graphics API (Vulkan / OpenGL / DirectX 11 / DirectX 12), FPS, Frame Time (ms), 1% Low FPS, and Average FPS.
  - Edit labels and values, add new metrics, delete, reorder, toggle visibility, and customize per-element styles.
- **Floating System Overlay (`OverlayService.kt`)**:
  - Uses `WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY` (Android 8.0+ / API 26+).
  - Drag to reposition, corner handle to resize width, **Lock/Unlock** for 100% **touch-through** (`FLAG_NOT_TOUCHABLE`) while gaming, **Hide/Show**, and **Stop** controls both on the unlocked HUD and in the persistent notification.
- **Custom Font Importing (`FontManager.kt`, `FontsScreen.kt`)**:
  - Built-in bundled fonts (`JetBrains Mono`, `Roboto Mono`, `Share Tech Mono`, `Chakra Petch`, `Inter`).
  - Import `.ttf` and `.otf` font files from device storage via Android Storage Access Framework (`OpenDocument`), preview live RTSS samples before applying, and manage imported fonts.
- **Template & Preset System (`TemplateManager.kt`, `TemplatesScreen.kt`)**:
  - Save, switch, rename, duplicate, and delete presets.
  - Export and import `.json` templates or `.zip` template packages (bundling `template.json` + custom `.ttf`/`.otf` fonts).

## Project Structure

- `app/src/main/java/com/example/MainActivity.kt` — App entry point, edge-to-edge scaffold, adaptive NavigationBar / NavigationRail.
- `app/src/main/java/com/example/model/OverlayModels.kt` — Moshi-annotated data models and starter presets.
- `app/src/main/java/com/example/overlay/OverlayRenderer.kt` — Shared Compose RTSS HUD renderer.
- `app/src/main/java/com/example/overlay/OverlayService.kt` — Foreground `WindowManager` floating overlay service.
- `app/src/main/java/com/example/managers/FontManager.kt` — Built-in & `.ttf`/`.otf` custom font storage and typeface cache.
- `app/src/main/java/com/example/managers/TemplateManager.kt` — Preset CRUD and `.json` / `.zip` import/export.
- `app/src/main/java/com/example/managers/SettingsManager.kt` — Local DataStore + atomic JSON persistence.
- `app/src/main/java/com/example/managers/OverlayRuntimeBus.kt` — Reactive state bridge between UI and `OverlayService`.
- `app/src/main/java/com/example/ui/screens/` — `HomeScreen`, `OverlayEditor`, `ElementStyleInspector`, `TemplatesScreen`, `FontsScreen`, `SettingsScreen`.

## Build & Installation Instructions

1. **Open in Android Studio** (Ladybug or newer recommended, JDK 11+, Android SDK 36, Min SDK 26 / Android 8.0).
2. Let Gradle sync dependencies automatically.
3. Build or install a debug APK via Android Studio (**Run > Run 'app'**) or from the terminal:
   ```bash
   ./gradlew assembleDebug
   ```
   Output APK path: `app/build/outputs/apk/debug/app-debug.apk`.
4. On your Android device (Android 8.0+), open **GameHub RTSS**, tap **Grant** on the *Display over other apps* prompt, and tap **LAUNCH OVERLAY**.
