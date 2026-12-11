package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.managers.FontManager
import com.example.managers.OverlayRuntimeBus
import com.example.managers.OverlayRuntimeState
import com.example.managers.SettingsManager
import com.example.managers.TemplateManager
import com.example.model.AppSettings
import com.example.model.CustomFontInfo
import com.example.model.DefaultOverlayData
import com.example.model.GlobalOverlayStyle
import com.example.model.MetricSimulationType
import com.example.model.MetricValueFormatter
import com.example.model.OverlayConfig
import com.example.model.OverlayElement
import com.example.model.OverlayPreset
import com.example.model.OverlayWindowState
import com.example.model.StatCategory
import com.example.overlay.OverlayService
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameHubViewModel(application: Application) : AndroidViewModel(application) {

  val fontManager = FontManager(application)
  private val settingsManager = SettingsManager(application)
  private val templateManager = TemplateManager(application, fontManager)

  private val _config = MutableStateFlow(OverlayConfig())
  val config: StateFlow<OverlayConfig> = _config.asStateFlow()

  val presets: StateFlow<List<OverlayPreset>> = templateManager.presets
  val fonts: StateFlow<List<CustomFontInfo>> = fontManager.fonts
  val runtimeState: StateFlow<OverlayRuntimeState> = OverlayRuntimeBus.state

  private val _activePresetId = MutableStateFlow<String?>(null)
  val activePresetId: StateFlow<String?> = _activePresetId.asStateFlow()

  private val _settings = MutableStateFlow(AppSettings())
  val settings: StateFlow<AppSettings> = _settings.asStateFlow()

  private val _selectedElementId = MutableStateFlow<String?>(null)
  val selectedElementId: StateFlow<String?> = _selectedElementId.asStateFlow()

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  private var persistJob: Job? = null

  init {
    viewModelScope.launch {
      val loadedSettings = settingsManager.getAppSettings()
      _settings.value = loadedSettings

      val loadedPresets = templateManager.initialize()
      val savedPresetId = settingsManager.getActivePresetId()
      val savedConfig = settingsManager.loadActiveConfig()

      val chosenPreset =
        loadedPresets.find { it.id == savedPresetId } ?: loadedPresets.firstOrNull()

      val initialConfig = savedConfig ?: chosenPreset?.config ?: OverlayConfig()
      _activePresetId.value = chosenPreset?.id
      _config.value = initialConfig
      _selectedElementId.value = initialConfig.elements.firstOrNull()?.id
      OverlayRuntimeBus.publishConfig(initialConfig)
      OverlayRuntimeBus.publishLiveSettings(
        enabled = loadedSettings.liveAnimationEnabled,
        intensity = loadedSettings.liveIntensity,
      )

      OverlayRuntimeBus.registerWindowChangeListener { x, y, widthDp ->
        val updated =
          _config.value.copy(
            windowState = _config.value.windowState.copy(x = x, y = y, widthDp = widthDp)
          )
        _config.value = updated
        schedulePersist(updated)
      }

      // Keep lock/hide toggles from notification or floating controls in sync
      launch {
        OverlayRuntimeBus.state.collect { rt ->
          val current = _config.value
          if (
            current.windowState.isLocked != rt.isLocked ||
              current.windowState.isHidden != rt.isHidden
          ) {
            val synced =
              current.copy(
                windowState =
                  current.windowState.copy(isLocked = rt.isLocked, isHidden = rt.isHidden)
              )
            _config.value = synced
            schedulePersist(synced)
          }
        }
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    OverlayRuntimeBus.registerWindowChangeListener(null)
  }

  fun resolveFontFamily(fontId: String?): FontFamily = fontManager.getFontFamily(fontId)

  private fun updateConfig(transform: (OverlayConfig) -> OverlayConfig) {
    val updated = transform(_config.value)
    _config.value = updated
    OverlayRuntimeBus.publishConfig(updated)
    schedulePersist(updated)
  }

  private fun schedulePersist(updated: OverlayConfig) {
    persistJob?.cancel()
    persistJob =
      viewModelScope.launch {
        delay(220)
        settingsManager.saveActiveConfig(updated)
        _activePresetId.value?.let { presetId ->
          templateManager.updatePresetConfig(presetId, updated)
        }
      }
  }

  // --- Overlay Service Controls ---

  fun hasOverlayPermission(): Boolean = Settings.canDrawOverlays(getApplication())

  fun startOverlayService() {
    val app = getApplication<Application>()
    if (!Settings.canDrawOverlays(app)) {
      _messages.tryEmit("Grant 'Display over other apps' permission first.")
      return
    }
    val initialState =
      _config.value.windowState.copy(
        isHidden = false,
        isLocked = _settings.value.startLocked,
        touchThroughWhenLocked = _settings.value.defaultTouchThrough,
      )
    updateConfig { it.copy(windowState = initialState) }
    OverlayService.start(app)
    _messages.tryEmit("Floating RTSS overlay started")
  }

  fun stopOverlayService() {
    OverlayService.stop(getApplication())
    _messages.tryEmit("Floating RTSS overlay stopped")
  }

  fun toggleOverlayHidden() {
    val next = !OverlayRuntimeBus.state.value.isHidden
    OverlayRuntimeBus.setHidden(next)
    updateConfig { it.copy(windowState = it.windowState.copy(isHidden = next)) }
  }

  fun toggleOverlayLocked() {
    val next = !OverlayRuntimeBus.state.value.isLocked
    OverlayRuntimeBus.setLocked(next)
    updateConfig { it.copy(windowState = it.windowState.copy(isLocked = next)) }
  }

  fun updateWindowState(transform: (OverlayWindowState) -> OverlayWindowState) {
    updateConfig { it.copy(windowState = transform(it.windowState)) }
  }

  fun snapWindowPreset(preset: String) {
    val dm = getApplication<Application>().resources.displayMetrics
    val w = dm.widthPixels
    val h = dm.heightPixels
    val overlayW = ((_config.value.windowState.widthDp.takeIf { it > 0 } ?: 230f) * dm.density).toInt()
    val margin = (16 * dm.density).toInt()
    val topMargin = (36 * dm.density).toInt()
    val bottomMargin = (240 * dm.density).toInt()

    val (nx, ny) =
      when (preset) {
        "TOP_LEFT" -> margin to topMargin
        "TOP_RIGHT" -> (w - overlayW - margin).coerceAtLeast(margin) to topMargin
        "BOTTOM_LEFT" -> margin to (h - bottomMargin).coerceAtLeast(topMargin)
        "BOTTOM_RIGHT" ->
          (w - overlayW - margin).coerceAtLeast(margin) to
            (h - bottomMargin).coerceAtLeast(topMargin)
        else -> margin to topMargin
      }
    updateWindowState { it.copy(x = nx, y = ny) }
  }

  // --- Global & Element Editing ---

  fun selectElement(elementId: String?) {
    _selectedElementId.value = elementId
  }

  fun setFreeformLayout(freeform: Boolean) {
    updateConfig { cfg ->
      if (freeform && !cfg.freeformLayout) {
        // Assign sensible non-overlapping Y coordinates when entering freeform mode
        val laidOut =
          cfg.elements.sortedBy { it.order }.mapIndexed { idx, el ->
            if (el.xDp == 8f && el.yDp == 8f && idx > 0) {
              el.copy(xDp = 8f, yDp = 8f + idx * 24f)
            } else el
          }
        cfg.copy(freeformLayout = true, elements = laidOut)
      } else {
        cfg.copy(freeformLayout = freeform)
      }
    }
  }

  fun updateGlobalStyle(transform: (GlobalOverlayStyle) -> GlobalOverlayStyle) {
    updateConfig { it.copy(globalStyle = transform(it.globalStyle)) }
  }

  fun updateElement(elementId: String, transform: (OverlayElement) -> OverlayElement) {
    updateConfig { cfg ->
      cfg.copy(
        elements = cfg.elements.map { el -> if (el.id == elementId) transform(el) else el }
      )
    }
  }

  fun dragElementInEditor(elementId: String, deltaXDp: Float, deltaYDp: Float) {
    val snap = _settings.value.snapToGridInEditor
    val grid = _settings.value.gridSizeDp.coerceAtLeast(2f)
    updateElement(elementId) { el ->
      val rawX = (el.xDp + deltaXDp).coerceIn(0f, 340f)
      val rawY = (el.yDp + deltaYDp).coerceIn(0f, 520f)
      val finalX = if (snap) ((rawX / grid).toInt() * grid) else rawX
      val finalY = if (snap) ((rawY / grid).toInt() * grid) else rawY
      el.copy(xDp = finalX, yDp = finalY)
    }
  }

  fun addElement(
    label: String,
    value: String,
    category: StatCategory,
    simulationType: MetricSimulationType = MetricSimulationType.NONE,
    baseValue: Float? = null,
    variation: Float = 0f,
    unitSuffix: String = "",
    isLiveEnabled: Boolean = false,
  ) {
    val cleanLabel = label.trim().ifEmpty { "STAT" }
    val formattedValue =
      if (simulationType != MetricSimulationType.NONE && baseValue != null) {
        MetricValueFormatter.format(simulationType, baseValue.toDouble(), unitSuffix)
      } else {
        value.trim().ifEmpty { "0" }
      }
    updateConfig { cfg ->
      val nextOrder = (cfg.elements.maxOfOrNull { it.order } ?: -1) + 1
      val nextY = (cfg.elements.maxOfOrNull { it.yDp } ?: 0f) + 24f
      val newEl =
        OverlayElement(
          id = "stat_${UUID.randomUUID().toString().take(8)}",
          label = cleanLabel,
          value = formattedValue,
          category = category,
          visible = true,
          order = nextOrder,
          baseValue = baseValue,
          variation = variation.coerceAtLeast(0f),
          unitSuffix = unitSuffix,
          isLiveEnabled = isLiveEnabled && simulationType != MetricSimulationType.NONE,
          simulationType = simulationType,
          xDp = 8f,
          yDp = nextY.coerceAtMost(360f),
        )
      _selectedElementId.value = newEl.id
      cfg.copy(elements = cfg.elements + newEl)
    }
    _messages.tryEmit("Added metric \"$cleanLabel\"")
  }

  fun deleteElement(elementId: String) {
    updateConfig { cfg ->
      val remaining =
        cfg.elements
          .filterNot { it.id == elementId }
          .sortedBy { it.order }
          .mapIndexed { index, el -> el.copy(order = index) }
      if (_selectedElementId.value == elementId) {
        _selectedElementId.value = remaining.firstOrNull()?.id
      }
      cfg.copy(elements = remaining)
    }
  }

  fun moveElementUp(elementId: String) {
    updateConfig { cfg ->
      val sorted = cfg.elements.sortedBy { it.order }.toMutableList()
      val idx = sorted.indexOfFirst { it.id == elementId }
      if (idx > 0) {
        val temp = sorted[idx - 1]
        sorted[idx - 1] = sorted[idx]
        sorted[idx] = temp
      }
      cfg.copy(elements = sorted.mapIndexed { i, el -> el.copy(order = i) })
    }
  }

  fun moveElementDown(elementId: String) {
    updateConfig { cfg ->
      val sorted = cfg.elements.sortedBy { it.order }.toMutableList()
      val idx = sorted.indexOfFirst { it.id == elementId }
      if (idx in 0 until sorted.lastIndex) {
        val temp = sorted[idx + 1]
        sorted[idx + 1] = sorted[idx]
        sorted[idx] = temp
      }
      cfg.copy(elements = sorted.mapIndexed { i, el -> el.copy(order = i) })
    }
  }

  fun resetMetricsToDefault() {
    updateConfig { cfg ->
      val defaults = DefaultOverlayData.defaultElements()
      _selectedElementId.value = defaults.firstOrNull()?.id
      cfg.copy(elements = defaults)
    }
    _messages.tryEmit("Restored all 15 default dummy metrics")
  }

  // --- Fonts ---

  fun importFont(uri: Uri) {
    viewModelScope.launch {
      fontManager
        .importFontFromUri(uri)
        .onSuccess { info -> _messages.tryEmit("Imported font \"${info.displayName}\" (${info.format})") }
        .onFailure { err -> _messages.tryEmit(err.message ?: "Failed to import font") }
    }
  }

  fun applyFontGlobally(fontId: String) {
    val name = fontManager.getFontInfo(fontId)?.displayName ?: "Font"
    updateGlobalStyle { it.copy(fontId = fontId) }
    _messages.tryEmit("Applied \"$name\" to overlay")
  }

  fun deleteCustomFont(fontId: String) {
    viewModelScope.launch {
      val deleted = fontManager.deleteCustomFont(fontId)
      if (deleted) {
        if (_config.value.globalStyle.fontId == fontId) {
          updateGlobalStyle { it.copy(fontId = GlobalOverlayStyle.BUILTIN_FONT_JETBRAINS_MONO) }
        }
        _messages.tryEmit("Deleted custom font")
      }
    }
  }

  // --- Presets & Templates ---

  fun switchPreset(preset: OverlayPreset) {
    viewModelScope.launch {
      _activePresetId.value = preset.id
      settingsManager.setActivePresetId(preset.id)
      val preservedWindowLock = _config.value.windowState.isLocked
      val nextConfig =
        preset.config.copy(
          windowState = preset.config.windowState.copy(isLocked = preservedWindowLock)
        )
      _config.value = nextConfig
      _selectedElementId.value = nextConfig.elements.firstOrNull()?.id
      OverlayRuntimeBus.publishConfig(nextConfig)
      settingsManager.saveActiveConfig(nextConfig)
      _messages.tryEmit("Switched to \"${preset.name}\"")
    }
  }

  fun saveCurrentAsNewPreset(name: String, description: String) {
    viewModelScope.launch {
      val created = templateManager.saveAsNewPreset(name, description, _config.value)
      _activePresetId.value = created.id
      settingsManager.setActivePresetId(created.id)
      _messages.tryEmit("Saved preset \"${created.name}\"")
    }
  }

  fun renamePreset(presetId: String, newName: String) {
    viewModelScope.launch {
      templateManager.renamePreset(presetId, newName)
      if (_activePresetId.value == presetId) {
        _config.value = _config.value.copy(name = newName.trim())
      }
      _messages.tryEmit("Renamed preset")
    }
  }

  fun duplicatePreset(presetId: String) {
    viewModelScope.launch {
      val dup = templateManager.duplicatePreset(presetId)
      if (dup != null) {
        _messages.tryEmit("Duplicated \"${dup.name}\"")
      }
    }
  }

  fun deletePreset(presetId: String) {
    viewModelScope.launch {
      val remaining = templateManager.deletePreset(presetId)
      if (_activePresetId.value == presetId) {
        remaining.firstOrNull()?.let { switchPreset(it) }
      }
      _messages.tryEmit("Preset deleted")
    }
  }

  fun restoreStarterPresets() {
    viewModelScope.launch {
      templateManager.restoreStarterPresets()
      _messages.tryEmit("Starter presets restored")
    }
  }

  fun exportPresetJson(uri: Uri, preset: OverlayPreset?) {
    viewModelScope.launch {
      val targetConfig = preset?.config ?: _config.value
      val name = preset?.name ?: _config.value.name
      templateManager
        .exportJsonToUri(uri, name, targetConfig)
        .onSuccess { _messages.tryEmit("Exported JSON template for \"$name\"") }
        .onFailure { _messages.tryEmit(it.message ?: "JSON export failed") }
    }
  }

  fun exportPresetZip(uri: Uri, preset: OverlayPreset?) {
    viewModelScope.launch {
      val targetConfig = preset?.config ?: _config.value
      val name = preset?.name ?: _config.value.name
      templateManager
        .exportZipToUri(uri, name, targetConfig)
        .onSuccess { _messages.tryEmit("Exported ZIP template package for \"$name\"") }
        .onFailure { _messages.tryEmit(it.message ?: "ZIP export failed") }
    }
  }

  suspend fun createShareFile(preset: OverlayPreset?, asZip: Boolean): Result<File> {
    val targetConfig = preset?.config ?: _config.value
    val name = preset?.name ?: _config.value.name
    return templateManager.createShareableExportFile(name, targetConfig, asZip)
  }

  fun importTemplate(uri: Uri) {
    viewModelScope.launch {
      templateManager
        .importTemplateFromUri(uri)
        .onSuccess { preset ->
          fontManager.refresh()
          switchPreset(preset)
          _messages.tryEmit("Imported template \"${preset.name}\"")
        }
        .onFailure { err -> _messages.tryEmit(err.message ?: "Template import failed") }
    }
  }

  // --- App Settings ---

  fun updateAppSettings(transform: (AppSettings) -> AppSettings) {
    viewModelScope.launch {
      val updated = transform(_settings.value)
      _settings.value = updated
      settingsManager.saveAppSettings(updated)
      OverlayRuntimeBus.publishLiveSettings(
        enabled = updated.liveAnimationEnabled,
        intensity = updated.liveIntensity,
      )
      if (updated.defaultTouchThrough != _config.value.windowState.touchThroughWhenLocked) {
        updateWindowState { it.copy(touchThroughWhenLocked = updated.defaultTouchThrough) }
      }
    }
  }

  fun showToast(msg: String) {
    _messages.tryEmit(msg)
  }
}
