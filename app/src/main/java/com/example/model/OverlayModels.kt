package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.squareup.moshi.JsonClass
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

enum class StatCategory(val displayName: String) {
  CPU("CPU"),
  GPU("GPU"),
  MEMORY("Memory"),
  FRAMERATE("Framerate"),
  API("Graphics API"),
  CUSTOM("Custom"),
}

enum class MetricSimulationType(val displayName: String, val isDerivedFromFps: Boolean = false) {
  NONE("Static Text"),
  FPS("FPS (Stutter + Walk)"),
  FRAME_TIME("Frame Time (1000/FPS)", isDerivedFromFps = true),
  ONE_PERCENT_LOW("1% Low (60-75% Avg)", isDerivedFromFps = true),
  AVG_FPS("Avg FPS (10s Avg)", isDerivedFromFps = true),
  CPU_USAGE("CPU Usage (%)"),
  CPU_TEMP("CPU Temp (°C)"),
  CPU_CLOCK("CPU Clock (MHz)"),
  GPU_USAGE("GPU Usage (%)"),
  GPU_TEMP("GPU Temp (°C)"),
  GPU_CLOCK("GPU Clock (MHz)"),
  RAM_USAGE("RAM Usage (MB)"),
  VRAM_USAGE("VRAM Usage (MB)"),
  CUSTOM_NUMERIC("Custom Numeric"),
}

enum class LiveIntensity(val label: String, val multiplier: Float, val stepIndex: Int) {
  CALM("Calm", 0.5f, 0),
  NORMAL("Normal", 1.0f, 1),
  AGGRESSIVE("Aggressive", 2.0f, 2);

  companion object {
    fun fromStepIndex(index: Int): LiveIntensity =
      entries.find { it.stepIndex == index } ?: NORMAL
  }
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
  // Dummy Live Mode parameters
  val baseValue: Float? = null,
  val variation: Float = 0f,
  val unitSuffix: String = "",
  val isLiveEnabled: Boolean = false,
  val simulationType: MetricSimulationType = MetricSimulationType.NONE,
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
) {
  fun supportsLiveMode(): Boolean = simulationType != MetricSimulationType.NONE
}

@JsonClass(generateAdapter = true)
data class OverlayConfig(
  val id: String = UUID.randomUUID().toString(),
  val name: String = "Classic RTSS Orange",
  val version: Int = 2,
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
  val liveAnimationEnabled: Boolean = true,
  val liveIntensity: LiveIntensity = LiveIntensity.NORMAL,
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

object MetricValueFormatter {
  fun format(
    type: MetricSimulationType,
    numericValue: Double,
    unitSuffix: String,
  ): String {
    return when (type) {
      MetricSimulationType.FPS -> "${numericValue.roundToInt().coerceAtLeast(1)}$unitSuffix"
      MetricSimulationType.FRAME_TIME ->
        "${String.format(Locale.US, "%.1f", numericValue.coerceAtLeast(0.1))}$unitSuffix"
      MetricSimulationType.ONE_PERCENT_LOW,
      MetricSimulationType.AVG_FPS -> "${numericValue.roundToInt().coerceAtLeast(1)}$unitSuffix"
      MetricSimulationType.CPU_USAGE,
      MetricSimulationType.GPU_USAGE -> "${numericValue.roundToInt().coerceIn(0, 100)}$unitSuffix"
      MetricSimulationType.CPU_TEMP,
      MetricSimulationType.GPU_TEMP -> "${numericValue.roundToInt().coerceIn(15, 115)}$unitSuffix"
      MetricSimulationType.CPU_CLOCK,
      MetricSimulationType.GPU_CLOCK -> {
        val rounded5 = ((numericValue / 5.0).roundToInt() * 5).coerceAtLeast(50)
        "$rounded5$unitSuffix"
      }
      MetricSimulationType.RAM_USAGE,
      MetricSimulationType.VRAM_USAGE -> "${numericValue.roundToInt().coerceAtLeast(0)}$unitSuffix"
      MetricSimulationType.CUSTOM_NUMERIC -> {
        val isWhole = kotlin.math.abs(numericValue - numericValue.roundToInt()) < 0.05
        val numStr =
          if (isWhole) numericValue.roundToInt().toString()
          else String.format(Locale.US, "%.1f", numericValue)
        "$numStr$unitSuffix"
      }
      MetricSimulationType.NONE -> numericValue.toString()
    }
  }

  fun parseFirstNumber(raw: String): Float? {
    val match = Regex("-?\\d+(\\.\\d+)?").find(raw)
    return match?.value?.toFloatOrNull()
  }

  fun defaultUnitFor(type: MetricSimulationType): String =
    when (type) {
      MetricSimulationType.FPS -> ""
      MetricSimulationType.FRAME_TIME -> " ms"
      MetricSimulationType.ONE_PERCENT_LOW -> " FPS"
      MetricSimulationType.AVG_FPS -> " FPS"
      MetricSimulationType.CPU_USAGE,
      MetricSimulationType.GPU_USAGE -> "%"
      MetricSimulationType.CPU_TEMP,
      MetricSimulationType.GPU_TEMP -> "°C"
      MetricSimulationType.CPU_CLOCK,
      MetricSimulationType.GPU_CLOCK -> " MHz"
      MetricSimulationType.RAM_USAGE,
      MetricSimulationType.VRAM_USAGE -> " MB"
      MetricSimulationType.CUSTOM_NUMERIC,
      MetricSimulationType.NONE -> ""
    }
}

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
        isLiveEnabled = false,
        simulationType = MetricSimulationType.NONE,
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
        baseValue = 42f,
        variation = 10f,
        unitSuffix = "%",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.CPU_USAGE,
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
        baseValue = 61f,
        variation = 4f,
        unitSuffix = "°C",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.CPU_TEMP,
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
        baseValue = 3300f,
        variation = 90f,
        unitSuffix = " MHz",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.CPU_CLOCK,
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
        baseValue = 7420f,
        variation = 40f,
        unitSuffix = " MB",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.RAM_USAGE,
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
        isLiveEnabled = false,
        simulationType = MetricSimulationType.NONE,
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
        baseValue = 78f,
        variation = 10f,
        unitSuffix = "%",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.GPU_USAGE,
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
        baseValue = 66f,
        variation = 4f,
        unitSuffix = "°C",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.GPU_TEMP,
        xDp = 8f,
        yDp = 152f,
        useCustomStyle = true,
        labelColorHex = "#FF76FF03",
      ),
      OverlayElement(
        id = "stat_gpu_clock",
        label = "GPU Clk",
        value = "900 MHz",
        category = StatCategory.GPU,
        visible = true,
        order = 8,
        baseValue = 900f,
        variation = 45f,
        unitSuffix = " MHz",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.GPU_CLOCK,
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
        baseValue = 3840f,
        variation = 35f,
        unitSuffix = " MB",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.VRAM_USAGE,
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
        isLiveEnabled = false,
        simulationType = MetricSimulationType.NONE,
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
        baseValue = 120f,
        variation = 8f,
        unitSuffix = "",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.FPS,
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
        baseValue = 8.3f,
        variation = 0.8f,
        unitSuffix = " ms",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.FRAME_TIME,
        xDp = 8f,
        yDp = 258f,
      ),
      OverlayElement(
        id = "stat_1pct_low",
        label = "1% Low",
        value = "84 FPS",
        category = StatCategory.FRAMERATE,
        visible = true,
        order = 13,
        baseValue = 84f,
        variation = 5f,
        unitSuffix = " FPS",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.ONE_PERCENT_LOW,
        xDp = 8f,
        yDp = 278f,
      ),
      OverlayElement(
        id = "stat_avg_fps",
        label = "AVG FPS",
        value = "118 FPS",
        category = StatCategory.FRAMERATE,
        visible = true,
        order = 14,
        baseValue = 118f,
        variation = 4f,
        unitSuffix = " FPS",
        isLiveEnabled = true,
        simulationType = MetricSimulationType.AVG_FPS,
        xDp = 8f,
        yDp = 298f,
      ),
    )

  /**
   * Migrates saved configs from v1 (before Dummy Live Mode fields) so all built-in metrics
   * automatically receive realistic base/variation/simulationType values without losing user edits.
   */
  fun migrateConfigToLiveSchema(config: OverlayConfig): OverlayConfig {
    if (config.version >= 2 && config.elements.any { it.simulationType != MetricSimulationType.NONE }) {
      return config
    }
    val defaultById = defaultElements().associateBy { it.id }
    val migrated =
      config.elements.map { el ->
        if (el.simulationType != MetricSimulationType.NONE) {
          el
        } else {
          val ref = defaultById[el.id]
          if (ref != null && ref.simulationType != MetricSimulationType.NONE) {
            val parsedBase = MetricValueFormatter.parseFirstNumber(el.value) ?: ref.baseValue
            el.copy(
              baseValue = el.baseValue ?: parsedBase,
              variation = if (el.variation > 0f) el.variation else ref.variation,
              unitSuffix = el.unitSuffix.ifEmpty { ref.unitSuffix },
              isLiveEnabled = true,
              simulationType = ref.simulationType,
            )
          } else {
            el
          }
        }
      }
    return config.copy(version = 2, elements = migrated)
  }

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
              simulationType = MetricSimulationType.NONE,
              isLiveEnabled = false,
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
              baseValue = 144f,
              variation = 10f,
              unitSuffix = "",
              isLiveEnabled = true,
              simulationType = MetricSimulationType.FPS,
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
              value = "38%",
              category = StatCategory.CPU,
              order = 2,
              baseValue = 38f,
              variation = 9f,
              unitSuffix = "%",
              isLiveEnabled = true,
              simulationType = MetricSimulationType.CPU_USAGE,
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
              value = "84%",
              category = StatCategory.GPU,
              order = 3,
              baseValue = 84f,
              variation = 8f,
              unitSuffix = "%",
              isLiveEnabled = true,
              simulationType = MetricSimulationType.GPU_USAGE,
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
              baseValue = 6.9f,
              variation = 0.6f,
              unitSuffix = " ms",
              isLiveEnabled = true,
              simulationType = MetricSimulationType.FRAME_TIME,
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
              value = "102 FPS",
              category = StatCategory.FRAMERATE,
              order = 5,
              baseValue = 102f,
              variation = 6f,
              unitSuffix = " FPS",
              isLiveEnabled = true,
              simulationType = MetricSimulationType.ONE_PERCENT_LOW,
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
