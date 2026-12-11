package com.example.managers

import com.example.model.OverlayConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class OverlayRuntimeState(
  val isServiceRunning: Boolean = false,
  val isHidden: Boolean = false,
  val isLocked: Boolean = false,
  val config: OverlayConfig = OverlayConfig(),
)

/**
 * Process-wide reactive bridge between the Jetpack Compose UI / ViewModel
 * and the floating WindowManager [com.example.overlay.OverlayService].
 */
object OverlayRuntimeBus {
  private val _state = MutableStateFlow(OverlayRuntimeState())
  val state: StateFlow<OverlayRuntimeState> = _state.asStateFlow()

  private var onPositionOrSizeChangedFromOverlay: ((x: Int, y: Int, widthDp: Float) -> Unit)? = null

  fun registerWindowChangeListener(listener: ((x: Int, y: Int, widthDp: Float) -> Unit)?) {
    onPositionOrSizeChangedFromOverlay = listener
  }

  fun publishConfig(config: OverlayConfig) {
    _state.value =
      _state.value.copy(
        config = config,
        isLocked = config.windowState.isLocked,
        isHidden = config.windowState.isHidden,
      )
  }

  fun setServiceRunning(running: Boolean) {
    _state.value = _state.value.copy(isServiceRunning = running)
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
}
