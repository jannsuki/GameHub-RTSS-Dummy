# GameHub RTSS (Android Custom Performance Overlay)

**GameHub RTSS** is a complete native Android Kotlin + Jetpack Compose project with full Gradle Kotlin DSL (`*.gradle.kts`) and Version Catalog (`gradle/libs.versions.toml`) configuration, inspired by **MSI Afterburner** and **RivaTuner Statistics Server (RTSS)**.

> **Dummy Telemetry Mode (v1.0):** All performance values are manually editable by the user. This version does not perform root or kernel hardware polling.

## Complete Android Kotlin & Gradle Structure

```text
GameHub RTSS/
├── build.gradle.kts                                # Root Gradle plugin declarations (AGP, Compose, KSP, Secrets)
├── settings.gradle.kts                             # Project name ("GameHub RTSS") & module includes (:app)
├── gradle.properties                               # JVM memory, parallel build, caching, Kotlin code style
├── gradlew                                         # Gradle Wrapper (Linux / macOS)
├── gradlew.bat                                     # Gradle Wrapper (Windows)
├── gradle/
│   ├── libs.versions.toml                          # Centralized Gradle Version Catalog
│   └── wrapper/
│       ├── gradle-wrapper.jar                      # Gradle Wrapper bootstrapper
│       └── gradle-wrapper.properties               # Pinned Gradle 9.3.1 distribution
└── app/
    ├── build.gradle.kts                            # App module config (minSdk 26, targetSdk 36, Compose, KSP, Moshi)
    ├── proguard-rules.pro                          # R8 / ProGuard keep rules for Moshi models & OverlayService
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml                 # SYSTEM_ALERT_WINDOW, FGS specialUse, FileProvider
        │   ├── java/com/example/
        │   │   ├── MainActivity.kt                 # Edge-to-edge activity & adaptive NavigationBar/NavigationRail
        │   │   ├── model/
        │   │   │   └── OverlayModels.kt            # OverlayConfig, OverlayElement, GlobalOverlayStyle, Presets
        │   │   ├── overlay/
        │   │   │   ├── OverlayRenderer.kt          # Shared RTSS Compose HUD renderer (Stacked & Freeform)
        │   │   │   └── OverlayService.kt           # Floating WindowManager overlay service (drag/resize/lock)
        │   │   ├── managers/
        │   │   │   ├── FontManager.kt              # Built-in & SAF-imported .ttf/.otf font manager
        │   │   │   ├── TemplateManager.kt          # Preset CRUD & .json/.zip template import/export
        │   │   │   ├── SettingsManager.kt          # DataStore Preferences & atomic JSON persistence
        │   │   │   └── OverlayRuntimeBus.kt        # Reactive StateFlow bridge between UI and OverlayService
        │   │   ├── viewmodel/
        │   │   │   └── GameHubViewModel.kt         # MVVM state coordinator
        │   │   └── ui/
        │   │       ├── theme/
        │   │       │   ├── Color.kt                # Dark obsidian + RTSS orange palette
        │   │       │   ├── Type.kt                 # Bundled Chakra Petch, Inter, JetBrains/Roboto/Share Tech Mono
        │   │       │   └── Theme.kt                # Material 3 dark theme & shapes
        │   │       ├── components/
        │   │       │   └── LivePreviewViewport.kt  # Live interactive preview & full-screen preview dialog
        │   │       └── screens/
        │   │           ├── HomeScreen.kt           # Launch/stop HUD, permission flow, quick position & presets
        │   │           ├── OverlayEditor.kt        # Visual drag-and-drop canvas & dummy metric CRUD
        │   │           ├── ElementStyleInspector.kt# Global & per-element typography, color, border, size controls
        │   │           ├── TemplatesScreen.kt      # Preset library + JSON/ZIP import/export/share
        │   │           ├── FontsScreen.kt          # .TTF/.OTF importer + live RTSS font preview
        │   │           └── SettingsScreen.kt       # Permissions & overlay behavior preferences
        │   └── res/
        │       ├── drawable/                       # Adaptive icon layers, notification icon, game preview backdrop
        │       ├── font/                           # Bundled local .ttf Google Fonts
        │       ├── mipmap-*/                       # Custom adaptive & legacy PNG launcher icons
        │       ├── values/                         # strings.xml, colors.xml, themes.xml
        │       └── xml/                            # file_paths.xml, backup_rules.xml, data_extraction_rules.xml
        ├── test/java/com/example/
        │   ├── ExampleRobolectricTest.kt           # Robolectric tests for metrics, colors, & ZIP roundtrip
        │   └── ExampleUnitTest.kt                  # Standard JVM unit test
        └── androidTest/java/com/example/
            └── ExampleInstrumentedTest.kt          # Android instrumented context test
```

## Key Features

- **Classic RTSS Overlay Renderer (`OverlayRenderer.kt`)**: Transparent dark backing, compact tabular monospace typography, drop-shadow text, customizable label/value colors, left/center/right alignment, row & letter spacing, borders, scale, opacity, and both **Classic RTSS Rows** and **Freeform Drag-and-Drop Canvas** layouts.
- **Manually Editable Dummy Statistics (`OverlayEditor.kt`)**: 15 pre-populated editable dummy metrics (CPU Name/Usage/Temp/Clock, RAM, GPU Name/Usage/Temp/Clock, VRAM, Graphics API, FPS, Frame Time, 1% Low FPS, Average FPS) with full add, edit, delete, reorder, hide/show, and per-element style overrides.
- **Floating System Overlay (`OverlayService.kt`)**: Floats over games and apps via `TYPE_APPLICATION_OVERLAY`, with drag positioning, corner width resize, **Lock/Unlock** for 100% **touch-through** (`FLAG_NOT_TOUCHABLE`), **Show/Hide**, and **Stop** controls on both the overlay and foreground notification.
- **Custom Font Importing (`FontManager.kt`)**: Built-in monospace & gaming fonts plus `.ttf` and `.otf` importing via Android Storage Access Framework with a live RTSS font preview before applying.
- **Templates & Presets (`TemplateManager.kt`)**: Save, switch, rename, duplicate, and delete multiple presets, plus `.json` template and `.zip` template package (JSON + custom fonts) import/export/share.

## Build & Installation Instructions

### Android Studio
1. Open this project folder in **Android Studio** (JDK 11+, Android SDK 36, Min SDK 26 / Android 8.0).
2. Wait for Gradle sync to complete automatically using the included Gradle Wrapper (`gradle/wrapper/gradle-wrapper.properties`).
3. Click **Run (`▶`)** to install and launch on a physical device or emulator.

### Command Line (Gradle Wrapper)
- **Linux / macOS**:
  ```bash
  ./gradlew assembleDebug
  ./gradlew :app:testDebugUnitTest
  ```
- **Windows**:
  ```bat
  gradlew.bat assembleDebug
  gradlew.bat :app:testDebugUnitTest
  ```
- Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
- First launch on device: grant **Display over other apps** (`SYSTEM_ALERT_WINDOW`) and tap **LAUNCH OVERLAY**.
