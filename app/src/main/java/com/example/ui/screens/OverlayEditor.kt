package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AppSettings
import com.example.model.CustomFontInfo
import com.example.model.MetricSimulationType
import com.example.model.MetricValueFormatter
import com.example.model.OverlayConfig
import com.example.model.OverlayElement
import com.example.model.StatCategory
import com.example.ui.components.FullScreenLivePreviewDialog
import com.example.ui.components.LivePreviewViewport
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.RtssOrange
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.TelemetryRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameHubViewModel
import java.util.Locale

@Composable
fun OverlayEditorScreen(
  viewModel: GameHubViewModel,
  config: OverlayConfig,
  fonts: List<CustomFontInfo>,
  selectedElementId: String?,
  settings: AppSettings,
  liveDisplayValues: Map<String, String> = emptyMap(),
  isLiveAnimationEnabled: Boolean = true,
  modifier: Modifier = Modifier,
) {
  var editorTab by remember { mutableIntStateOf(0) } // 0 = Dummy Stats, 1 = Style & Layout
  var showAddDialog by remember { mutableStateOf(false) }
  var editingElement by remember { mutableStateOf<OverlayElement?>(null) }
  var showFullscreenPreview by remember { mutableStateOf(false) }

  val sortedElements = remember(config.elements) { config.elements.sortedBy { it.order } }
  val selectedElement =
    remember(sortedElements, selectedElementId) {
      sortedElements.find { it.id == selectedElementId } ?: sortedElements.firstOrNull()
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Live Interactive Preview + Drag-and-Drop Canvas
    item {
      LivePreviewViewport(
        config = config,
        resolveFontFamily = viewModel::resolveFontFamily,
        showGameBackdrop = settings.showPreviewBackdrop,
        onToggleBackdrop = {
          viewModel.updateAppSettings { it.copy(showPreviewBackdrop = !it.showPreviewBackdrop) }
        },
        liveDisplayValues = liveDisplayValues,
        isLiveMode = isLiveAnimationEnabled,
        heightDp = 250,
        interactiveMode = true,
        selectedElementId = selectedElement?.id,
        onSelectElement = { id ->
          viewModel.selectElement(id)
          editorTab = 1
        },
        onDragElement = { id, dxDp, dyDp ->
          viewModel.selectElement(id)
          viewModel.dragElementInEditor(id, dxDp, dyDp)
        },
        onDragWholeOverlay = { dxPx, dyPx ->
          viewModel.updateWindowState { ws ->
            ws.copy(
              x = (ws.x + dxPx.toInt()).coerceAtLeast(0),
              y = (ws.y + dyPx.toInt()).coerceAtLeast(0),
            )
          }
        },
        onOpenFullscreen = { showFullscreenPreview = true },
      )
    }

    // 2. Layout Mode Toggle Bar (Classic RTSS Rows vs Freeform Drag-and-Drop Canvas)
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, CarbonBorder, RoundedCornerShape(12.dp)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Freeform Drag-and-Drop Canvas",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
            Text(
              text =
                if (config.freeformLayout) "Drag individual metrics anywhere on the canvas"
                else "Classic RTSS stacked telemetry rows",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
          Switch(
            checked = config.freeformLayout,
            onCheckedChange = { viewModel.setFreeformLayout(it) },
            modifier = Modifier.testTag("toggle_freeform_mode"),
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = RtssOrange,
                uncheckedTrackColor = CarbonElevated,
              ),
          )
        }
      }
    }

    // 3. Editor Mode Segmented Switch (Dummy Stats vs Element & Style)
    item {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = editorTab == 0,
          onClick = { editorTab = 0 },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          modifier = Modifier.testTag("editor_tab_stats"),
        ) {
          Text("Dummy Stats (${sortedElements.size})")
        }
        SegmentedButton(
          selected = editorTab == 1,
          onClick = { editorTab = 1 },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          modifier = Modifier.testTag("editor_tab_style"),
        ) {
          Text("Element & Style")
        }
      }
    }

    if (editorTab == 0) {
      // Action row: Add Statistic & Reset Defaults
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = { showAddDialog = true },
            modifier = Modifier.weight(1f).height(46.dp).testTag("add_stat_button"),
            colors = ButtonDefaults.buttonColors(containerColor = RtssOrange),
            shape = RoundedCornerShape(10.dp),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Statistic", color = Color.Black, style = MaterialTheme.typography.labelLarge)
          }
          OutlinedButton(
            onClick = { viewModel.resetMetricsToDefault() },
            modifier = Modifier.height(46.dp).testTag("reset_stats_button"),
            shape = RoundedCornerShape(10.dp),
          ) {
            Icon(
              Icons.Default.RestartAlt,
              contentDescription = "Reset default metrics",
              tint = TelemetryCyan,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Defaults", color = TelemetryCyan)
          }
        }
      }

      // Editable Dummy Telemetry Rows (with Base, ±Variation, and per-metric Live toggle)
      items(sortedElements, key = { it.id }) { element ->
        DummyStatEditorRow(
          element = element,
          liveValue = liveDisplayValues[element.id],
          globalLiveEnabled = isLiveAnimationEnabled,
          isSelected = element.id == selectedElement?.id,
          canMoveUp = element.order > 0,
          canMoveDown = element.order < sortedElements.lastIndex,
          onSelect = { viewModel.selectElement(element.id) },
          onEdit = { editingElement = element },
          onToggleLive = { enabled ->
            viewModel.updateElement(element.id) { el ->
              if (el.simulationType == MetricSimulationType.NONE && enabled) {
                val parsed = MetricValueFormatter.parseFirstNumber(el.value) ?: 50f
                el.copy(
                  simulationType = MetricSimulationType.CUSTOM_NUMERIC,
                  baseValue = el.baseValue ?: parsed,
                  variation = if (el.variation > 0f) el.variation else 5f,
                  isLiveEnabled = true,
                )
              } else {
                el.copy(isLiveEnabled = enabled)
              }
            }
          },
          onStyleShortcut = {
            viewModel.selectElement(element.id)
            editorTab = 1
          },
          onToggleVisible = {
            viewModel.updateElement(element.id) { it.copy(visible = !it.visible) }
          },
          onMoveUp = { viewModel.moveElementUp(element.id) },
          onMoveDown = { viewModel.moveElementDown(element.id) },
          onDelete = { viewModel.deleteElement(element.id) },
        )
      }
    } else {
      item {
        ElementStyleInspector(
          viewModel = viewModel,
          config = config,
          fonts = fonts,
          selectedElement = selectedElement,
        )
      }
    }
  }

  if (showAddDialog) {
    StatEditDialog(
      title = "Add Dummy Statistic",
      initialLabel = "",
      initialValue = "60",
      initialCategory = StatCategory.CUSTOM,
      initialSimType = MetricSimulationType.CUSTOM_NUMERIC,
      initialBase = 60f,
      initialVariation = 5f,
      initialUnitSuffix = "",
      initialLiveEnabled = true,
      onDismiss = { showAddDialog = false },
      onConfirm = { label, value, cat, simType, base, variation, suffix, live ->
        viewModel.addElement(
          label = label,
          value = value,
          category = cat,
          simulationType = simType,
          baseValue = base,
          variation = variation,
          unitSuffix = suffix,
          isLiveEnabled = live,
        )
        showAddDialog = false
      },
    )
  }

  editingElement?.let { target ->
    StatEditDialog(
      title = "Edit Dummy Statistic",
      initialLabel = target.label,
      initialValue = target.value,
      initialCategory = target.category,
      initialSimType = target.simulationType,
      initialBase = target.baseValue ?: MetricValueFormatter.parseFirstNumber(target.value),
      initialVariation = target.variation,
      initialUnitSuffix = target.unitSuffix,
      initialLiveEnabled = target.isLiveEnabled,
      onDismiss = { editingElement = null },
      onConfirm = { label, value, cat, simType, base, variation, suffix, live ->
        val formattedStatic =
          if (simType != MetricSimulationType.NONE && base != null) {
            MetricValueFormatter.format(simType, base.toDouble(), suffix)
          } else {
            value.trim()
          }
        viewModel.updateElement(target.id) {
          it.copy(
            label = label.trim(),
            value = formattedStatic,
            category = cat,
            simulationType = simType,
            baseValue = base,
            variation = variation.coerceAtLeast(0f),
            unitSuffix = suffix,
            isLiveEnabled = live && simType != MetricSimulationType.NONE,
          )
        }
        editingElement = null
      },
    )
  }

  if (showFullscreenPreview) {
    FullScreenLivePreviewDialog(
      config = config,
      resolveFontFamily = viewModel::resolveFontFamily,
      showGameBackdrop = settings.showPreviewBackdrop,
      onToggleBackdrop = {
        viewModel.updateAppSettings { it.copy(showPreviewBackdrop = !it.showPreviewBackdrop) }
      },
      onDismiss = { showFullscreenPreview = false },
      liveDisplayValues = liveDisplayValues,
    )
  }
}

@Composable
private fun DummyStatEditorRow(
  element: OverlayElement,
  liveValue: String?,
  globalLiveEnabled: Boolean,
  isSelected: Boolean,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  onSelect: () -> Unit,
  onEdit: () -> Unit,
  onToggleLive: (Boolean) -> Unit,
  onStyleShortcut: () -> Unit,
  onToggleVisible: () -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onDelete: () -> Unit,
) {
  val isActivelyLive = globalLiveEnabled && element.isLiveEnabled && element.supportsLiveMode()
  val shownValue = liveValue ?: element.value

  Card(
    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
    shape = RoundedCornerShape(12.dp),
    modifier =
      Modifier.fillMaxWidth()
        .border(
          width = if (isSelected) 1.5.dp else 1.dp,
          color = if (isSelected) RtssOrange else CarbonBorder,
          shape = RoundedCornerShape(12.dp),
        )
        .clickable { onSelect() },
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.DragIndicator,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(18.dp),
          )
          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = element.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (element.visible) RtssOrange else TextMuted,
              )
              if (isActivelyLive) {
                Surface(
                  color = TelemetryGreen.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(4.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Box(
                      modifier = Modifier.size(5.dp).clip(CircleShape).background(TelemetryGreen)
                    )
                    Text(
                      text = "LIVE",
                      style = MaterialTheme.typography.labelSmall,
                      color = TelemetryGreen,
                    )
                  }
                }
              }
            }
            Text(
              text = shownValue,
              style = MaterialTheme.typography.titleMedium,
              color = if (element.visible) Color.White else TextMuted,
            )
            if (element.supportsLiveMode()) {
              val metaText =
                if (element.simulationType.isDerivedFromFps && element.isLiveEnabled) {
                  "${element.simulationType.displayName} • Base ${formatNum(element.baseValue)} ±${formatNum(element.variation)}"
                } else {
                  "Base: ${formatNum(element.baseValue)}${element.unitSuffix}  •  ±${formatNum(element.variation)}"
                }
              Text(
                text = metaText,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
            }
          }
        }

        // Quick Value/Base/Variation edit chip
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(8.dp))
              .background(CarbonElevated)
              .clickable { onEdit() }
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .testTag("edit_stat_${element.id}")
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Edit,
              contentDescription = "Edit base, variation, and label",
              tint = TelemetryCyan,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Edit", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
          }
        }
      }

      // Action bar: Per-Metric Live Toggle, Visibility, Reorder, Style, Delete
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (element.supportsLiveMode()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Live",
              style = MaterialTheme.typography.labelSmall,
              color = if (element.isLiveEnabled) TelemetryGreen else TextMuted,
            )
            Switch(
              checked = element.isLiveEnabled,
              onCheckedChange = onToggleLive,
              modifier = Modifier.testTag("toggle_live_${element.id}"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.Black,
                  checkedTrackColor = TelemetryGreen,
                  uncheckedTrackColor = CarbonElevated,
                ),
            )
          }
        } else {
          Text(
            text = "${element.category.displayName} • Static",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onToggleVisible, modifier = Modifier.size(40.dp)) {
            Icon(
              imageVector =
                if (element.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
              contentDescription = if (element.visible) "Hide stat" else "Show stat",
              tint = if (element.visible) TelemetryCyan else TextMuted,
              modifier = Modifier.size(19.dp),
            )
          }
          IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp,
            modifier = Modifier.size(40.dp),
          ) {
            Icon(
              imageVector = Icons.Default.ArrowUpward,
              contentDescription = "Move up",
              tint = if (canMoveUp) Color.White else TextMuted.copy(alpha = 0.35f),
              modifier = Modifier.size(19.dp),
            )
          }
          IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown,
            modifier = Modifier.size(40.dp),
          ) {
            Icon(
              imageVector = Icons.Default.ArrowDownward,
              contentDescription = "Move down",
              tint = if (canMoveDown) Color.White else TextMuted.copy(alpha = 0.35f),
              modifier = Modifier.size(19.dp),
            )
          }
          IconButton(onClick = onStyleShortcut, modifier = Modifier.size(40.dp)) {
            Icon(
              imageVector = Icons.Default.Palette,
              contentDescription = "Style this element",
              tint = RtssOrange,
              modifier = Modifier.size(19.dp),
            )
          }
          IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete statistic",
              tint = TelemetryRed,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }
    }
  }
}

private fun formatNum(value: Float?): String {
  if (value == null) return "0"
  return if (kotlin.math.abs(value - value.toInt()) < 0.01f) {
    value.toInt().toString()
  } else {
    String.format(Locale.US, "%.1f", value)
  }
}

@Composable
private fun StatEditDialog(
  title: String,
  initialLabel: String,
  initialValue: String,
  initialCategory: StatCategory,
  initialSimType: MetricSimulationType,
  initialBase: Float?,
  initialVariation: Float,
  initialUnitSuffix: String,
  initialLiveEnabled: Boolean,
  onDismiss: () -> Unit,
  onConfirm:
    (
      label: String,
      value: String,
      category: StatCategory,
      simType: MetricSimulationType,
      base: Float?,
      variation: Float,
      unitSuffix: String,
      isLive: Boolean,
    ) -> Unit,
) {
  var label by remember { mutableStateOf(initialLabel) }
  var value by remember { mutableStateOf(initialValue) }
  var category by remember { mutableStateOf(initialCategory) }
  var simType by remember { mutableStateOf(initialSimType) }
  var baseText by remember { mutableStateOf(initialBase?.let { formatNum(it) } ?: "") }
  var variationText by remember { mutableStateOf(formatNum(initialVariation)) }
  var unitSuffix by remember { mutableStateOf(initialUnitSuffix) }
  var isLive by remember { mutableStateOf(initialLiveEnabled) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CarbonSurface,
    title = { Text(title, color = Color.White) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Label (e.g. CPU Load, GPU Temp, FPS)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_stat_label"),
        )

        Text("Live Simulation Type", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          MetricSimulationType.entries.forEach { type ->
            FilterChip(
              selected = simType == type,
              onClick = {
                simType = type
                if (type != MetricSimulationType.NONE) {
                  if (unitSuffix.isEmpty()) unitSuffix = MetricValueFormatter.defaultUnitFor(type)
                  if (baseText.isBlank()) {
                    baseText = MetricValueFormatter.parseFirstNumber(value)?.let { formatNum(it) } ?: "60"
                  }
                } else {
                  isLive = false
                }
              },
              label = { Text(type.displayName) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = TelemetryCyan.copy(alpha = 0.2f),
                  selectedLabelColor = TelemetryCyan,
                ),
            )
          }
        }

        if (simType != MetricSimulationType.NONE) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Live Mode for Metric", style = MaterialTheme.typography.bodyMedium, color = Color.White)
              Text(
                text =
                  if (simType.isDerivedFromFps) "Calculated dynamically from live FPS"
                  else "Smooth random walk around Base ± Variation",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
            Switch(
              checked = isLive,
              onCheckedChange = { isLive = it },
              modifier = Modifier.testTag("dialog_stat_live_switch"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.Black,
                  checkedTrackColor = TelemetryGreen,
                  uncheckedTrackColor = CarbonElevated,
                ),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = baseText,
              onValueChange = { baseText = it },
              label = { Text("Base Value") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier.weight(1f).testTag("dialog_stat_base"),
            )
            OutlinedTextField(
              value = variationText,
              onValueChange = { variationText = it },
              label = { Text("Variation (±)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier.weight(1f).testTag("dialog_stat_variation"),
            )
          }

          OutlinedTextField(
            value = unitSuffix,
            onValueChange = { unitSuffix = it },
            label = { Text("Unit Suffix (e.g. %, °C,  MHz,  MB,  ms)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("dialog_stat_unit"),
          )
        } else {
          OutlinedTextField(
            value = value,
            onValueChange = { value = it },
            label = { Text("Displayed Static Text") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("dialog_stat_value"),
          )

          if (category == StatCategory.API || label.equals("API", ignoreCase = true)) {
            Text("Quick API Presets", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              listOf("Vulkan", "OpenGL", "DirectX 11", "DirectX 12").forEach { api ->
                FilterChip(
                  selected = value == api,
                  onClick = { value = api },
                  label = { Text(api) },
                )
              }
            }
          }
        }

        Text("Category", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StatCategory.entries.forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.displayName) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = RtssOrange.copy(alpha = 0.2f),
                  selectedLabelColor = RtssOrange,
                ),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedBase = baseText.trim().toFloatOrNull()
          val parsedVar = variationText.trim().toFloatOrNull()?.coerceAtLeast(0f) ?: 0f
          onConfirm(label, value, category, simType, parsedBase, parsedVar, unitSuffix, isLive)
        },
        colors = ButtonDefaults.buttonColors(containerColor = RtssOrange),
        modifier = Modifier.testTag("dialog_stat_confirm"),
      ) {
        Text("Save", color = Color.Black)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
    },
  )
}
