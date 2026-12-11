package com.example.managers

import com.example.model.LiveIntensity
import com.example.model.MetricSimulationType
import com.example.model.MetricValueFormatter
import com.example.model.OverlayConfig
import com.example.model.OverlayElement
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Realistic Dummy Live Mode simulation engine (no real hardware polling, no root).
 *
 * Updates at a 500ms tick cadence using smoothed random walk, FPS stutter events,
 * 10-second moving average FPS, derived Frame Time (1000 / FPS), slow 1% Low,
 * FPS-correlated GPU/CPU usage, usage-correlated slow thermal drift, 5 MHz clock steps,
 * and near-static RAM/VRAM drift.
 */
class DummyLiveSimulator(private val random: Random = Random.Default) {

  private data class MetricWalkState(
    var current: Double,
    var target: Double,
    var lastBase: Double,
    var ticksUntilNextTarget: Int,
  )

  private val metricStates = mutableMapOf<String, MetricWalkState>()

  // Rolling 10-second FPS window (20 ticks at 500ms each)
  private val fpsHistory = ArrayDeque<Double>(24)

  // Stutter state for realistic FPS dips every 5–15 seconds (10% chance, 10–25% drop for 1–2s)
  private var ticksUntilStutterCheck: Int = random.nextInt(10, 31)
  private var stutterRemainingTicks: Int = 0
  private var stutterDropFactor: Double = 0.0

  // Slow 1% Low ratio (60%–75% of Avg FPS)
  private var lowRatioCurrent: Double = 0.68
  private var lowRatioTarget: Double = 0.68
  private var ticksUntilLowRatioChange: Int = 8

  private var lastLiveFps: Double = 120.0
  private var lastFpsBase: Double = 120.0
  private var lastAvgFps: Double = 120.0
  private var lastCpuUsage: Double = 42.0
  private var lastCpuUsageBase: Double = 42.0
  private var lastGpuUsage: Double = 78.0
  private var lastGpuUsageBase: Double = 78.0

  fun reset() {
    metricStates.clear()
    fpsHistory.clear()
    ticksUntilStutterCheck = random.nextInt(10, 31)
    stutterRemainingTicks = 0
    stutterDropFactor = 0.0
    lowRatioCurrent = 0.68
    lowRatioTarget = 0.68
    ticksUntilLowRatioChange = 8
  }

  /**
   * Advances simulation by one 500ms tick and returns formatted display values
   * keyed by [OverlayElement.id] for every metric that has Live enabled.
   */
  fun stepTick(
    config: OverlayConfig,
    liveAnimationEnabled: Boolean,
    intensity: LiveIntensity,
  ): Map<String, String> {
    if (!liveAnimationEnabled) return emptyMap()

    val multiplier = intensity.multiplier.toDouble()
    val elements = config.elements
    val activeIds = elements.map { it.id }.toSet()
    metricStates.keys.retainAll(activeIds)

    val output = LinkedHashMap<String, String>(elements.size)

    // Pass 1: FPS first so Frame Time, Avg FPS, 1% Low, and GPU/CPU Usage can correlate with it
    val fpsElement = elements.firstOrNull { it.simulationType == MetricSimulationType.FPS }
    if (fpsElement != null) {
      val fpsBase = resolveBase(fpsElement, 120.0).coerceAtLeast(5.0)
      lastFpsBase = fpsBase
      if (fpsElement.isLiveEnabled) {
        val effVar = (fpsElement.variation.toDouble() * multiplier).coerceAtLeast(0.0)
        val liveFps = stepFps(fpsElement.id, fpsBase, effVar)
        lastLiveFps = liveFps
        output[fpsElement.id] =
          MetricValueFormatter.format(MetricSimulationType.FPS, liveFps, fpsElement.unitSuffix)
      } else {
        lastLiveFps = fpsBase
        pushFpsHistory(fpsBase)
      }
    } else {
      pushFpsHistory(lastLiveFps)
    }

    lastAvgFps =
      if (fpsHistory.isEmpty()) lastLiveFps
      else fpsHistory.sum() / fpsHistory.size

    // FPS drop ratio (> 0 when FPS dips below base, used to correlate GPU/CPU load)
    val fpsDropRatio =
      ((lastFpsBase - lastLiveFps) / lastFpsBase.coerceAtLeast(1.0)).coerceIn(-0.35, 0.55)

    // Pass 2: Usage metrics (so temperatures can correlate with current CPU/GPU load)
    elements
      .filter {
        it.simulationType == MetricSimulationType.CPU_USAGE ||
          it.simulationType == MetricSimulationType.GPU_USAGE
      }
      .forEach { el ->
        val defaultBase = if (el.simulationType == MetricSimulationType.GPU_USAGE) 78.0 else 42.0
        val base = resolveBase(el, defaultBase).coerceIn(1.0, 100.0)
        if (el.simulationType == MetricSimulationType.CPU_USAGE) {
          lastCpuUsageBase = base
        } else {
          lastGpuUsageBase = base
        }

        if (el.isLiveEnabled) {
          val effVar = (el.variation.toDouble() * multiplier).coerceAtLeast(0.0)
          val fpsCorrelationBoost =
            if (el.simulationType == MetricSimulationType.GPU_USAGE) {
              fpsDropRatio * 18.0 * multiplier
            } else {
              fpsDropRatio * 8.0 * multiplier
            }
          val usageVal =
            stepUsage(
              id = el.id,
              base = base,
              effVar = effVar,
              correlationOffset = fpsCorrelationBoost,
            )
          if (el.simulationType == MetricSimulationType.CPU_USAGE) {
            lastCpuUsage = usageVal
          } else {
            lastGpuUsage = usageVal
          }
          output[el.id] =
            MetricValueFormatter.format(el.simulationType, usageVal, el.unitSuffix)
        } else {
          if (el.simulationType == MetricSimulationType.CPU_USAGE) {
            lastCpuUsage = base
          } else {
            lastGpuUsage = base
          }
        }
      }

    // Pass 3: Remaining live metrics
    for (el in elements) {
      if (!el.isLiveEnabled || el.simulationType == MetricSimulationType.NONE) continue
      if (el.id in output) continue

      val effVar = (el.variation.toDouble() * multiplier).coerceAtLeast(0.0)
      val computed: Double =
        when (el.simulationType) {
          MetricSimulationType.FRAME_TIME -> {
            val fpsForFt = lastLiveFps.coerceAtLeast(1.0)
            1000.0 / fpsForFt
          }
          MetricSimulationType.AVG_FPS -> {
            lastAvgFps.coerceAtLeast(1.0)
          }
          MetricSimulationType.ONE_PERCENT_LOW -> {
            stepOnePercentLow(el.id, lastAvgFps, multiplier)
          }
          MetricSimulationType.CPU_TEMP -> {
            val base = resolveBase(el, 61.0)
            val usageDelta = ((lastCpuUsage - lastCpuUsageBase) / 100.0) * 4.5
            stepTemperature(el.id, base, effVar, usageDelta, multiplier)
          }
          MetricSimulationType.GPU_TEMP -> {
            val base = resolveBase(el, 66.0)
            val usageDelta = ((lastGpuUsage - lastGpuUsageBase) / 100.0) * 5.0
            stepTemperature(el.id, base, effVar, usageDelta, multiplier)
          }
          MetricSimulationType.CPU_CLOCK -> {
            val base = resolveBase(el, 3300.0)
            stepClockMhz(el.id, base, effVar, multiplier)
          }
          MetricSimulationType.GPU_CLOCK -> {
            val base = resolveBase(el, 900.0)
            stepClockMhz(el.id, base, effVar, multiplier)
          }
          MetricSimulationType.RAM_USAGE -> {
            val base = resolveBase(el, 7420.0)
            stepMemoryMb(el.id, base, effVar, multiplier)
          }
          MetricSimulationType.VRAM_USAGE -> {
            val base = resolveBase(el, 3840.0)
            stepMemoryMb(el.id, base, effVar, multiplier)
          }
          MetricSimulationType.CUSTOM_NUMERIC -> {
            val base = resolveBase(el, 50.0)
            stepGenericSmoothWalk(el.id, base, effVar)
          }
          else -> continue
        }

      output[el.id] = MetricValueFormatter.format(el.simulationType, computed, el.unitSuffix)
    }

    return output
  }

  private fun getOrInitState(
    id: String,
    base: Double,
    initialTickCountdown: Int,
  ): MetricWalkState {
    val existing = metricStates[id]
    if (existing == null) {
      return MetricWalkState(
        current = base,
        target = base,
        lastBase = base,
        ticksUntilNextTarget = initialTickCountdown,
      ).also { metricStates[id] = it }
    }
    // If user edited base value in OverlayEditor, shift immediately so feedback is instant
    if (kotlin.math.abs(existing.lastBase - base) > 0.001) {
      val delta = base - existing.lastBase
      existing.current += delta
      existing.target += delta
      existing.lastBase = base
    }
    return existing
  }

  private fun stepFps(id: String, base: Double, effVar: Double): Double {
    val state = getOrInitState(id, base, initialTickCountdown = random.nextInt(2, 5))

    // Stutter scheduling: every 5–15 seconds (10–30 ticks), 10% chance of 10–25% drop for 1–2s
    if (stutterRemainingTicks > 0) {
      stutterRemainingTicks--
    } else {
      ticksUntilStutterCheck--
      if (ticksUntilStutterCheck <= 0) {
        ticksUntilStutterCheck = random.nextInt(10, 31)
        if (random.nextDouble() < 0.10) {
          stutterRemainingTicks = random.nextInt(2, 5) // 1–2 seconds
          stutterDropFactor = random.nextDouble(0.10, 0.25) // 10–25% drop
        }
      }
    }

    if (stutterRemainingTicks > 0) {
      val stutterTarget = (base * (1.0 - stutterDropFactor)).coerceAtLeast(1.0)
      state.current += (stutterTarget - state.current) * 0.45
    } else {
      state.ticksUntilNextTarget--
      if (state.ticksUntilNextTarget <= 0) {
        state.target = (base + randomSigned(effVar)).coerceAtLeast(1.0)
        state.ticksUntilNextTarget = random.nextInt(2, 5) // 1–2 seconds
      }
      state.current += (state.target - state.current) * 0.15
    }

    val displayed = state.current.roundToInt().coerceAtLeast(1).toDouble()
    pushFpsHistory(displayed)
    return displayed
  }

  private fun pushFpsHistory(fps: Double) {
    fpsHistory.addLast(fps)
    while (fpsHistory.size > 20) {
      fpsHistory.removeFirst()
    }
  }

  private fun stepOnePercentLow(id: String, avgFps: Double, multiplier: Double): Double {
    ticksUntilLowRatioChange--
    if (ticksUntilLowRatioChange <= 0) {
      lowRatioTarget = random.nextDouble(0.60, 0.75)
      ticksUntilLowRatioChange = random.nextInt(6, 12) // 3–6 seconds
    }
    lowRatioCurrent += (lowRatioTarget - lowRatioCurrent) * 0.08
    val desired =
      if (stutterRemainingTicks > 0) {
        avgFps * (lowRatioCurrent - 0.04 * multiplier).coerceAtLeast(0.55)
      } else {
        avgFps * lowRatioCurrent
      }
    val state = getOrInitState(id, desired, initialTickCountdown = 6)
    // Very slow smoothing toward 60–75% of avg FPS
    state.current += (desired - state.current) * 0.06
    return state.current.coerceAtLeast(1.0)
  }

  private fun stepUsage(
    id: String,
    base: Double,
    effVar: Double,
    correlationOffset: Double,
  ): Double {
    val state = getOrInitState(id, base, initialTickCountdown = 2)
    state.ticksUntilNextTarget--
    if (state.ticksUntilNextTarget <= 0) {
      state.target = (base + randomSigned(effVar) + correlationOffset).coerceIn(1.0, 100.0)
      state.ticksUntilNextTarget = 2 // every 1 second
    }
    val dynamicTarget = (state.target + correlationOffset * 0.35).coerceIn(1.0, 100.0)
    state.current += (dynamicTarget - state.current) * 0.15
    return state.current.coerceIn(1.0, 100.0)
  }

  private fun stepTemperature(
    id: String,
    base: Double,
    effVar: Double,
    usageThermalBias: Double,
    multiplier: Double,
  ): Double {
    val state = getOrInitState(id, base, initialTickCountdown = random.nextInt(6, 11))
    state.ticksUntilNextTarget--
    if (state.ticksUntilNextTarget <= 0) {
      // ±1°C step per 3–5 seconds (6–10 ticks), bounded by base ± effVar and nudged by usage
      val step = randomSigned(1.0 * multiplier)
      val minTemp = (base - effVar.coerceAtLeast(2.0)).coerceAtLeast(20.0)
      val maxTemp = (base + effVar.coerceAtLeast(2.0)).coerceAtMost(105.0)
      state.target = (state.target + step + usageThermalBias * 0.25).coerceIn(minTemp, maxTemp)
      state.ticksUntilNextTarget = random.nextInt(6, 11) // 3–5 seconds
    }
    state.current += ((state.target + usageThermalBias * 0.15) - state.current) * 0.08
    return state.current
  }

  private fun stepClockMhz(
    id: String,
    base: Double,
    effVar: Double,
    multiplier: Double,
  ): Double {
    val state = getOrInitState(id, base, initialTickCountdown = random.nextInt(2, 5))
    state.ticksUntilNextTarget--
    if (state.ticksUntilNextTarget <= 0) {
      // Step ±15–30 MHz scaled by intensity, bounded within base ± effVar
      val magnitude = random.nextDouble(15.0, 30.0) * multiplier
      val signedStep = if (random.nextBoolean()) magnitude else -magnitude
      val bound = effVar.coerceAtLeast(30.0 * multiplier)
      val candidate = (state.target + signedStep).coerceIn((base - bound).coerceAtLeast(100.0), base + bound)
      state.target = ((candidate / 5.0).roundToInt() * 5).toDouble()
      state.ticksUntilNextTarget = random.nextInt(2, 5) // 1–2 seconds
    }
    state.current += (state.target - state.current) * 0.15
    return ((state.current / 5.0).roundToInt() * 5).toDouble()
  }

  private fun stepMemoryMb(
    id: String,
    base: Double,
    effVar: Double,
    multiplier: Double,
  ): Double {
    val state = getOrInitState(id, base, initialTickCountdown = random.nextInt(6, 13))
    state.ticksUntilNextTarget--
    if (state.ticksUntilNextTarget <= 0) {
      // Near-static drift ±10 MB every few seconds
      val step = randomSigned(10.0 * multiplier)
      val bound = effVar.coerceAtLeast(15.0 * multiplier)
      state.target = (state.target + step).coerceIn((base - bound).coerceAtLeast(64.0), base + bound)
      state.ticksUntilNextTarget = random.nextInt(6, 13) // 3–6 seconds
    }
    state.current += (state.target - state.current) * 0.10
    return state.current
  }

  private fun stepGenericSmoothWalk(id: String, base: Double, effVar: Double): Double {
    val state = getOrInitState(id, base, initialTickCountdown = random.nextInt(2, 5))
    state.ticksUntilNextTarget--
    if (state.ticksUntilNextTarget <= 0) {
      state.target = base + randomSigned(effVar)
      state.ticksUntilNextTarget = random.nextInt(2, 5)
    }
    state.current += (state.target - state.current) * 0.15
    return state.current
  }

  private fun resolveBase(element: OverlayElement, fallback: Double): Double {
    return element.baseValue?.toDouble()
      ?: MetricValueFormatter.parseFirstNumber(element.value)?.toDouble()
      ?: fallback
  }

  private fun randomSigned(amplitude: Double): Double {
    if (amplitude <= 0.0) return 0.0
    return (random.nextDouble() * 2.0 - 1.0) * amplitude
  }
}
