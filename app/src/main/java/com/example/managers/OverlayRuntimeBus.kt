package com.example.managers

import com.example.model.LiveIntensity
import com.example.model.OverlayConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class OverlayRuntimeState(
  val isServiceRunning: Boolean = false,
  val isHidden: Boolean = false,
  val isLocked: Boolean = false,
  val liveAnimationEnabled: Boolean = true,
  val liveIntensity: LiveIntensity = LiveIntensity.NORMAL,
  val config: OverlayConfig = OverlayConfig(),
  val liveDisplayValues: Map<String, String> = emptyMap(),
)

/**
 * Process-wide reactive bridge between the Jetpack Compose UI / ViewModel
 * and the floating WindowManager [com.example.overlay.OverlayService].
 *
 * Drives the 500ms Dummy Live Mode simulation loop so both the in-app preview
 * and the floating system overlay redraw smoothly without restarting OverlayService.
 */
object OverlayRuntimeBus {
  private const val TICK_INTERVAL_MS = 500L

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val simulator = DummyLiveSimulator()
  private var simulationJob: Job? = null

  private val _state = MutableStateFlow(OverlayRuntimeState())
  val state: StateFlow<OverlayRuntimeState> = _state.asStateFlow()

  private var onPositionOrSizeChangedFromOverlay: ((x: Int, y: Int, widthDp: Float) -> Unit)? = null

  init {
    ensureSimulationLoopState()
  }

  fun registerWindowChangeListener(listener: ((x: Int, y: Int, widthDp: Float) -> Unit)?) {
    onPositionOrSizeChangedFromOverlay = listener
  }

  fun publishConfig(config: OverlayConfig) {
    val cur = _state.value
    val updatedValues =
      if (cur.liveAnimationEnabled) {
        simulator.stepTick(config, true, cur.liveIntensity)
      } else {
        emptyMap()
      }
    _state.value =
      cur.copy(
        config = config,
        isLocked = config.windowState.isLocked,
        isHidden = config.windowState.isHidden,
        liveDisplayValues = updatedValues,
      )
    ensureSimulationLoopState()
  }

  fun publishLiveSettings(enabled: Boolean, intensity: LiveIntensity) {
    val cur = _state.value
    val nextValues =
      if (enabled) {
        simulator.stepTick(cur.config, true, intensity)
      } else {
        emptyMap()
      }
    _state.value =
      cur.copy(
        liveAnimationEnabled = enabled,
        liveIntensity = intensity,
        liveDisplayValues = nextValues,
      )
    ensureSimulationLoopState()
  }

  fun setServiceRunning(running: Boolean) {
    _state.value = _state.value.copy(isServiceRunning = running)
    ensureSimulationLoopState()
  }

  fun setHidden(hidden: Boolean) {
    val updated =
      _state.value.config.copy(
        windowState = _state.value.config.windowState.copy(isHidden = hidden)
      )
    _state.value = _state.value.copy(isHidden = hidden, config = updated)
  }

  fun setLocked(locked: Boolean) {
    val updated =
      _state.value.config.copy(
        windowState = _state.value.config.windowState.copy(isLocked = locked)
      )
    _state.value = _state.value.copy(isLocked = locked, config = updated)
  }

  fun notifyWindowMovedOrResized(x: Int, y: Int, widthDp: Float) {
    val updated =
      _state.value.config.copy(
        windowState = _state.value.config.windowState.copy(x = x, y = y, widthDp = widthDp)
      )
    _state.value = _state.value.copy(config = updated)
    onPositionOrSizeChangedFromOverlay?.invoke(x, y, widthDp)
  }

  private fun ensureSimulationLoopState() {
    val enabled = _state.value.liveAnimationEnabled
    if (enabled) {
      if (simulationJob?.isActive != true) {
        simulationJob =
          scope.launch {
            while (isActive) {
              delay(TICK_INTERVAL_MS)
              val snapshot = _state.value
              if (!snapshot.liveAnimationEnabled) break
              val nextDisplay =
                simulator.stepTick(
                  config = snapshot.config,
                  liveAnimationEnabled = true,
                  intensity = snapshot.liveIntensity,
                )
              _state.value = _state.value.copy(liveDisplayValues = nextDisplay)
            }
          }
      }
    } else {
      simulationJob?.cancel()
      simulationJob = null
      if (_state.value.liveDisplayValues.isNotEmpty()) {
        _state.value = _state.value.copy(liveDisplayValues = emptyMap())
      }
    }
  }
}
