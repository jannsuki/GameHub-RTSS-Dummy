package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.squareup.moshi.JsonClass
import java.util.UUID

enum class StatCategory(val displayName: String) {
  CPU("CPU"),
  GPU("GPU"),
  MEMORY("Memory"),
  FRAMERATE("Framerate"),
  API("Graphics API"),
  CUSTOM("Custom"),
}

enum class OverlayAlignment(val label: String) {
  LEFT("Left"),
  CENTER("Center"),
  RIGHT("Right");

  fun toTextAlign(): TextAlign =
    when (this) {
      LEFT -> TextAlign.Start
      CENTER -> TextAlign.Center
      RIGHT -> TextAlign.End
    }
}

enum class OverlayFontWeight(val label: String, val weight: FontWeight) {
  THIN("Thin", FontWeight.Thin),
  LIGHT("Light", FontWeight.Light),
  REGULAR("Regular", FontWeight.Normal),
  MEDIUM("Medium", FontWeight.Medium),
  SEMIBOLD("SemiBold", FontWeight.SemiBold),
  BOLD("Bold", FontWeight.Bold),
  EXTRABOLD("ExtraBold", FontWeight.ExtraBold),
}

@JsonClass(generateAdapter = true)
data class GlobalOverlayStyle(
  val fontId: String = BUILTIN_FONT_JETBRAINS_MONO,
  val fontSizeSp: Float = 12.5f,
  val fontWeight: OverlayFontWeight = OverlayFontWeight.BOLD,
  val labelColorHex: String = "#FFFF7A00",
  val valueColorHex: String = "#FFFFFFFF",
  val rowSpacingDp: Float = 2f,
  val letterSpacingSp: Float = 0.25f,
  val alignment: OverlayAlignment = OverlayAlignment.LEFT,
  val scale: Float = 1.0f,
  val overlayOpacity: Float = 1.0f,
  val backgroundColorHex: String = "#FF090B10",
  val backgroundAlpha: Float = 0.35f,
  val borderEnabled: Boolean = false,
  val borderWidthDp: Float = 1f,
  val borderColorHex: String = "#99FF7A00",
  val cornerRadiusDp: Float = 4f,
  val paddingHorizontalDp: Float = 8f,
  val paddingVerticalDp: Float = 6f,
  val showTextShadow: Boolean = true,
) {
  companion object {
    const val BUILTIN_FONT_JETBRAINS_MONO = "builtin_jetbrains_mono"
    const val BUILTIN_FONT_ROBOTO_MONO = "builtin_roboto_mono"
    const val BUILTIN_FONT_SHARE_TECH_MONO = "builtin_share_tech_mono"
    const val BUILTIN_FONT_CHAKRA_PETCH = "builtin_chakra_petch"
    const val BUILTIN_FONT_INTER = "builtin_inter"
  }
}

@JsonClass(generateAdapter = true)
data class OverlayWindowState(
  val x: Int = 24,
  val y: Int = 72,
  val widthDp: Float = 240f,
  val heightDp: Float = 0f, // 0f means wrap content height
  val isLocked: Boolean = false,
  val isHidden: Boolean = false,
  val touchThroughWhenLocked: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class OverlayElement(
  val id: String = UUID.randomUUID().toString(),
  val label: String,
  val value: String,
  val category: StatCategory = StatCategory.CUSTOM,
  val visible: Boolean = true,
  val order: Int = 0,
  // Freeform positioning & dimensions (dp)
  val xDp: Float = 8f,
  val yDp: Float = 8f,
  val widthDp: Float = 0f, // 0f = auto width
  val heightDp: Float = 0f, // 0f = auto height
  // Per-element customization overrides
  val useCustomStyle: Boolean = false,
  val fontId: String? = null,
  val fontSizeSp: Float? = null,
  val fontWeight: OverlayFontWeight? = null,
  val labelColorHex: String? = null,
  val valueColorHex: String? = null,
  val alignment: OverlayAlignment? = null,
  val letterSpacingSp: Float? = null,
  val backgroundColorHex: String? = null,
  val backgroundAlpha: Float? = null,
  val borderWidthDp: Float = 0f,
  val borderColorHex: String = "#00000000",
  val paddingDp: Float = 2f,
)

@JsonClass(generateAdapter = true)
data class OverlayConfig(
  val id: String = UUID.randomUUID().toString(),
  val name: String = "Classic RTSS Orange",
  val version: Int = 1,
  val freeformLayout: Boolean = false,
  val globalStyle: GlobalOverlayStyle = GlobalOverlayStyle(),
  val windowState: OverlayWindowState = OverlayWindowState(),
  val elements: List<OverlayElement> = DefaultOverlayData.defaultElements(),
)

@JsonClass(generateAdapter = true)
data class OverlayPreset(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val description: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
  val config: OverlayConfig,
)

@JsonClass(generateAdapter = true)
data class CustomFontInfo(
  val id: String,
  val displayName: String,
  val fileName: String,
  val isBuiltIn: Boolean,
  val format: String, // "TTF" or "OTF"
  val importedAtMillis: Long = 0L,
  val fileSizeBytes: Long = 0L,
)

@JsonClass(generateAdapter = true)
data class AppSettings(
  val startLocked: Boolean = false,
  val showNotificationControls: Boolean = true,
  val defaultTouchThrough: Boolean = true,
  val showPreviewBackdrop: Boolean = true,
  val snapToGridInEditor: Boolean = true,
  val gridSizeDp: Float = 8f,
  val confirmBeforeDelete: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class TemplatePackageManifest(
  val formatVersion: Int = 1,
  val exportedAtMillis: Long = System.currentTimeMillis(),
  val presetName: String,
  val description: String = "",
  val embeddedFontFileNames: List<String> = emptyList(),
  val config: OverlayConfig,
)

object ColorHexUtils {
  fun parseColor(hex: String, fallback: Color = Color.White): Color {
    return try {
      val clean = hex.trim().removePrefix("#")
      val value = clean.toLong(16)
      when (clean.length) {
        6 -> Color((0xFF000000L or value).toInt())
        8 -> Color(value.toInt())
        else -> fallback
      }
    } catch (_: Exception) {
      fallback
    }
  }

  fun toHexString(color: Color): String {
    val a = (color.alpha * 255f).toInt().coerceIn(0, 255)
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X%02X", a, r, g, b)
  }

  val swatchHexes =
    listOf(
      "#FFFF7A00", // RTSS Orange
      "#FFFFAB00", // Amber Gold
      "#FFFF3D00", // Thermal Red-Orange
      "#FF00E5FF", // Telemetry Cyan
      "#FF76FF03", // FPS Lime
      "#FFFFFFFF", // Pure White
      "#FFB0BEC5", // Cool Silver
      "#FFE040FB", // Neon Magenta
      "#FF090B10", // Deep Obsidian
      "#FF141821", // Carbon Dark
    )
}

object DefaultOverlayData {

  fun defaultElements(): List<OverlayElement> =
    listOf(
      OverlayElement(
        id = "stat_cpu_name",
        label = "CPU",
        value = "Snapdragon 8 Gen 3",
        category = StatCategory.CPU,
        visible = true,
        order = 0,
        xDp = 8f,
        yDp = 8f,
        useCustomStyle = true,
        labelColorHex = "#FFFF7A00",
        valueColorHex = "#FFFFC400",
      ),
      OverlayElement(
        id = "stat_cpu_usage",
        label = "CPU Load",
        value = "42%",
        category = StatCategory.CPU,
        visible = true,
        order = 1,
        xDp = 8f,
        yDp = 28f,
      ),
      OverlayElement(
        id = "stat_cpu_temp",
        label = "CPU Temp",
        value = "61°C",
        category = StatCategory.CPU,
        visible = true,
        order = 2,
        xDp = 8f,
        yDp = 48f,
      ),
      OverlayElement(
        id = "stat_cpu_clock",
        label = "CPU Clk",
        value = "3300 MHz",
        category = StatCategory.CPU,
        visible = true,
        order = 3,
        xDp = 8f,
        yDp = 68f,
      ),
      OverlayElement(
        id = "stat_ram",
        label = "RAM",
        value = "7420 MB",
        category = StatCategory.MEMORY,
        visible = true,
        order = 4,
        xDp = 8f,
        yDp = 88f,
        useCustomStyle = true,
        labelColorHex = "#FF00E5FF",
      ),
      OverlayElement(
        id = "stat_gpu_name",
        label = "GPU",
        value = "Adreno 750",
        category = StatCategory.GPU,
        visible = true,
        order = 5,
        xDp = 8f,
        yDp = 112f,
        useCustomStyle = true,
        labelColorHex = "#FF76FF03",
        valueColorHex = "#FFB2FF59",
      ),
      OverlayElement(
        id = "stat_gpu_usage",
        label = "GPU Load",
        value = "78%",
        category = StatCategory.GPU,
        visible = true,
        order = 6,
        xDp = 8f,
        yDp = 132f,
        useCustomStyle = true,
        labelColorHex = "#FF76FF03",
      ),
      OverlayElement(
        id = "stat_gpu_temp",
        label = "GPU Temp",
        value = "66°C",
        category = StatCategory.GPU,
        visible = true,
        order = 7,
        xDp = 8f,
        yDp = 152f,
        useCustomStyle = true,
        labelColorHex = "#FF76FF03",
      ),
      OverlayElement(
        id = "stat_gpu_clock",
        label = "GPU Clk",
        value = "903 MHz",
        category = StatCategory.GPU,
        visible = true,
        order = 8,
        xDp = 8f,
        yDp = 172f,
        useCustomStyle = true,
        labelColorHex = "#FF76FF03",
      ),
      OverlayElement(
        id = "stat_vram",
        label = "VRAM",
        value = "3840 MB",
        category = StatCategory.MEMORY,
        visible = true,
        order = 9,
        xDp = 8f,
        yDp = 192f,
        useCustomStyle = true,
        labelColorHex = "#FF00E5FF",
      ),
      OverlayElement(
        id = "stat_api",
        label = "API",
        value = "Vulkan",
        category = StatCategory.API,
        visible = true,
        order = 10,
        xDp = 8f,
        yDp = 216f,
        useCustomStyle = true,
        labelColorHex = "#FFFFAB00",
        valueColorHex = "#FFFFAB00",
      ),
      OverlayElement(
        id = "stat_fps",
        label = "FPS",
        value = "120",
        category = StatCategory.FRAMERATE,
        visible = true,
        order = 11,
        xDp = 8f,
        yDp = 236f,
        useCustomStyle = true,
        fontSizeSp = 14f,
        labelColorHex = "#FFFF7A00",
        valueColorHex = "#FFFF7A00",
      ),
      OverlayElement(
        id = "stat_frametime",
        label = "Frametime",
        value = "8.3 ms",
        category = StatCategory.FRAMERATE,
        visible = true,
        order = 12,
        xDp = 8f,
        yDp = 258f,
      ),
      OverlayElement(
        id = "stat_1pct_low",
        label = "1% Low",
        value = "98 FPS",
        category = StatCategory.FRAMERATE,
        visible = true,
        order = 13,
        xDp = 8f,
        yDp = 278f,
      ),
      OverlayElement(
        id = "stat_avg_fps",
        label = "AVG FPS",
        value = "116 FPS",
        category = StatCategory.FRAMERATE,
        visible = true,
        order = 14,
        xDp = 8f,
        yDp = 298f,
      ),
    )

  fun starterPresets(): List<OverlayPreset> {
    val classicConfig =
      OverlayConfig(
        id = "preset_classic_rtss",
        name = "Classic RTSS Orange",
        freeformLayout = false,
        globalStyle = GlobalOverlayStyle(),
        windowState = OverlayWindowState(x = 24, y = 72, widthDp = 230f),
        elements = defaultElements(),
      )

    val minimalCyberConfig =
      OverlayConfig(
        id = "preset_cyber_minimal",
        name = "Cyberpunk Minimal",
        freeformLayout = false,
        globalStyle =
          GlobalOverlayStyle(
            fontId = GlobalOverlayStyle.BUILTIN_FONT_SHARE_TECH_MONO,
            fontSizeSp = 12f,
            labelColorHex = "#FF00E5FF",
            valueColorHex = "#FFFFFFFF",
            rowSpacingDp = 2f,
            backgroundColorHex = "#FF070B12",
            backgroundAlpha = 0.55f,
            borderEnabled = true,
            borderWidthDp = 1f,
            borderColorHex = "#8000E5FF",
            cornerRadiusDp = 3f,
          ),
        windowState = OverlayWindowState(x = 24, y = 72, widthDp = 200f),
        elements =
          defaultElements().map { elem ->
            val keepVisible =
              elem.id in
                setOf(
                  "stat_api",
                  "stat_fps",
                  "stat_frametime",
                  "stat_1pct_low",
                  "stat_cpu_usage",
                  "stat_cpu_temp",
                  "stat_gpu_usage",
                  "stat_gpu_temp",
                  "stat_ram",
                )
            elem.copy(
              visible = keepVisible,
              useCustomStyle = elem.id == "stat_fps",
              labelColorHex = if (elem.id == "stat_fps") "#FF76FF03" else null,
              valueColorHex = if (elem.id == "stat_fps") "#FF76FF03" else null,
            )
          },
      )

    val freeformHudConfig =
      OverlayConfig(
        id = "preset_freeform_hud",
        name = "Freeform Tactical HUD",
        freeformLayout = true,
        globalStyle =
          GlobalOverlayStyle(
            fontId = GlobalOverlayStyle.BUILTIN_FONT_CHAKRA_PETCH,
            fontSizeSp = 12f,
            labelColorHex = "#FFFF7A00",
            valueColorHex = "#FFFFFFFF",
            backgroundColorHex = "#FF0B0D12",
            backgroundAlpha = 0.25f,
            borderEnabled = true,
            borderWidthDp = 1f,
            borderColorHex = "#55FF7A00",
            cornerRadiusDp = 6f,
          ),
        windowState = OverlayWindowState(x = 24, y = 72, widthDp = 280f, heightDp = 132f),
        elements =
          listOf(
            OverlayElement(
              id = "stat_api",
              label = "API",
              value = "DirectX 12",
              category = StatCategory.API,
              order = 0,
              xDp = 8f,
              yDp = 8f,
              widthDp = 126f,
              heightDp = 28f,
              useCustomStyle = true,
              backgroundColorHex = "#FF131722",
              backgroundAlpha = 0.85f,
              borderWidthDp = 1f,
              borderColorHex = "#80FF7A00",
              paddingDp = 4f,
            ),
            OverlayElement(
              id = "stat_fps",
              label = "FPS",
              value = "144",
              category = StatCategory.FRAMERATE,
              order = 1,
              xDp = 142f,
              yDp = 8f,
              widthDp = 126f,
              heightDp = 28f,
              useCustomStyle = true,
              fontSizeSp = 13.5f,
              labelColorHex = "#FF76FF03",
              valueColorHex = "#FF76FF03",
              backgroundColorHex = "#FF131722",
              backgroundAlpha = 0.85f,
              borderWidthDp = 1f,
              borderColorHex = "#8076FF03",
              paddingDp = 4f,
            ),
            OverlayElement(
              id = "stat_cpu_usage",
              label = "CPU",
              value = "38% 59°C",
              category = StatCategory.CPU,
              order = 2,
              xDp = 8f,
              yDp = 44f,
              widthDp = 126f,
              heightDp = 32f,
              useCustomStyle = true,
              backgroundColorHex = "#FF131722",
              backgroundAlpha = 0.8f,
              borderWidthDp = 1f,
              borderColorHex = "#55FFFFFF",
              paddingDp = 4f,
            ),
            OverlayElement(
              id = "stat_gpu_usage",
              label = "GPU",
              value = "84% 67°C",
              category = StatCategory.GPU,
              order = 3,
              xDp = 142f,
              yDp = 44f,
              widthDp = 126f,
              heightDp = 32f,
              useCustomStyle = true,
              labelColorHex = "#FF00E5FF",
              backgroundColorHex = "#FF131722",
              backgroundAlpha = 0.8f,
              borderWidthDp = 1f,
              borderColorHex = "#5500E5FF",
              paddingDp = 4f,
            ),
            OverlayElement(
              id = "stat_frametime",
              label = "Frametime",
              value = "6.9 ms",
              category = StatCategory.FRAMERATE,
              order = 4,
              xDp = 8f,
              yDp = 84f,
              widthDp = 126f,
              heightDp = 30f,
              useCustomStyle = true,
              backgroundColorHex = "#FF131722",
              backgroundAlpha = 0.8f,
              paddingDp = 4f,
            ),
            OverlayElement(
              id = "stat_1pct_low",
              label = "1% Low",
              value = "118 FPS",
              category = StatCategory.FRAMERATE,
              order = 5,
              xDp = 142f,
              yDp = 84f,
              widthDp = 126f,
              heightDp = 30f,
              useCustomStyle = true,
              backgroundColorHex = "#FF131722",
              backgroundAlpha = 0.8f,
              paddingDp = 4f,
            ),
          ),
      )

    return listOf(
      OverlayPreset(
        id = classicConfig.id,
        name = classicConfig.name,
        description = "Authentic MSI Afterburner + RTSS top-left orange telemetry stack.",
        config = classicConfig,
      ),
      OverlayPreset(
        id = minimalCyberConfig.id,
        name = minimalCyberConfig.name,
        description = "Compact high-contrast cyan HUD focused on FPS, temps, and load.",
        config = minimalCyberConfig,
      ),
      OverlayPreset(
        id = freeformHudConfig.id,
        name = freeformHudConfig.name,
        description = "Drag-and-drop modular telemetry tiles with custom borders and sizing.",
        config = freeformHudConfig,
      ),
    )
  }
}
