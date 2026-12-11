package com.example

import com.example.managers.DummyLiveSimulator
import com.example.model.LiveIntensity
import com.example.model.MetricSimulationType
import com.example.model.MetricValueFormatter
import com.example.model.OverlayConfig
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun `live disabled returns empty overrides`() {
    val simulator = DummyLiveSimulator(Random(42))
    val result = simulator.stepTick(OverlayConfig(), liveAnimationEnabled = false, intensity = LiveIntensity.NORMAL)
    assertTrue(result.isEmpty())
  }

  @Test
  fun `frametime equals 1000 divided by fps and clocks are multiples of 5`() {
    val simulator = DummyLiveSimulator(Random(1234))
    val config = OverlayConfig()

    repeat(40) {
      val map = simulator.stepTick(config, liveAnimationEnabled = true, intensity = LiveIntensity.NORMAL)
      val fpsStr = map["stat_fps"]
      val ftStr = map["stat_frametime"]
      val cpuClkStr = map["stat_cpu_clock"]
      val gpuClkStr = map["stat_gpu_clock"]

      assertNotNull(fpsStr)
      assertNotNull(ftStr)
      assertNotNull(cpuClkStr)
      assertNotNull(gpuClkStr)

      val fps = fpsStr!!.toInt()
      assertTrue(fps >= 1)

      val expectedFt = String.format(java.util.Locale.US, "%.1f ms", 1000.0 / fps)
      assertEquals(expectedFt, ftStr)

      val cpuMhz = MetricValueFormatter.parseFirstNumber(cpuClkStr!!)!!.toInt()
      val gpuMhz = MetricValueFormatter.parseFirstNumber(gpuClkStr!!)!!.toInt()
      assertEquals(0, cpuMhz % 5)
      assertEquals(0, gpuMhz % 5)
    }
  }

  @Test
  fun `per metric live toggle disables animation only for that metric`() {
    val simulator = DummyLiveSimulator(Random(99))
    val baseConfig = OverlayConfig()
    val modified =
      baseConfig.copy(
        elements =
          baseConfig.elements.map { el ->
            if (el.id == "stat_ram") el.copy(isLiveEnabled = false) else el
          }
      )

    val map = simulator.stepTick(modified, liveAnimationEnabled = true, intensity = LiveIntensity.AGGRESSIVE)
    assertFalse(map.containsKey("stat_ram"))
    assertTrue(map.containsKey("stat_fps"))
    assertTrue(map.containsKey("stat_gpu_temp"))
  }

  @Test
  fun `one percent low stays near 60 to 75 percent of avg fps`() {
    val simulator = DummyLiveSimulator(Random(7))
    val config = OverlayConfig()

    var lastAvg = 120.0
    var lastLow = 84.0
    repeat(60) {
      val map = simulator.stepTick(config, liveAnimationEnabled = true, intensity = LiveIntensity.CALM)
      lastAvg = MetricValueFormatter.parseFirstNumber(map["stat_avg_fps"]!!)!!.toDouble()
      lastLow = MetricValueFormatter.parseFirstNumber(map["stat_1pct_low"]!!)!!.toDouble()
    }
    val ratio = lastLow / lastAvg
    assertTrue("Expected 1% Low ratio near 0.60..0.75, got $ratio", ratio in 0.55..0.80)
  }

  @Test
  fun `intensity multipliers match calm normal aggressive spec`() {
    assertEquals(0.5f, LiveIntensity.CALM.multiplier, 0.001f)
    assertEquals(1.0f, LiveIntensity.NORMAL.multiplier, 0.001f)
    assertEquals(2.0f, LiveIntensity.AGGRESSIVE.multiplier, 0.001f)
  }

  @Test
  fun `all 12 live metrics have live enabled by default`() {
    val config = OverlayConfig()
    val liveTypes =
      config.elements
        .filter { it.isLiveEnabled }
        .map { it.simulationType }
        .toSet()

    val required =
      setOf(
        MetricSimulationType.FPS,
        MetricSimulationType.FRAME_TIME,
        MetricSimulationType.ONE_PERCENT_LOW,
        MetricSimulationType.AVG_FPS,
        MetricSimulationType.CPU_USAGE,
        MetricSimulationType.CPU_TEMP,
        MetricSimulationType.CPU_CLOCK,
        MetricSimulationType.GPU_USAGE,
        MetricSimulationType.GPU_TEMP,
        MetricSimulationType.GPU_CLOCK,
        MetricSimulationType.RAM_USAGE,
        MetricSimulationType.VRAM_USAGE,
      )
    assertEquals(required, liveTypes)
    assertTrue(abs(LiveIntensity.NORMAL.multiplier - 1.0f) < 0.001f)
  }
}
