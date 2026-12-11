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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import com.example.model.AppSettings
import com.example.model.CustomFontInfo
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
import com.example.ui.theme.TelemetryRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameHubViewModel

@Composable
fun OverlayEditorScreen(
  viewModel: GameHubViewModel,
  config: OverlayConfig,
  fonts: List<CustomFontInfo>,
  selectedElementId: String?,
  settings: AppSettings,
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

      // Editable Dummy Telemetry Rows
      items(sortedElements, key = { it.id }) { element ->
        DummyStatEditorRow(
          element = element,
          isSelected = element.id == selectedElement?.id,
          canMoveUp = element.order > 0,
          canMoveDown = element.order < sortedElements.lastIndex,
          onSelect = { viewModel.selectElement(element.id) },
          onEdit = { editingElement = element },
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
      initialValue = "",
      initialCategory = StatCategory.CUSTOM,
      onDismiss = { showAddDialog = false },
      onConfirm = { label, value, cat ->
        viewModel.addElement(label, value, cat)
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
      onDismiss = { editingElement = null },
      onConfirm = { label, value, cat ->
        viewModel.updateElement(target.id) {
          it.copy(label = label.trim(), value = value.trim(), category = cat)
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
    )
  }
}

@Composable
private fun DummyStatEditorRow(
  element: OverlayElement,
  isSelected: Boolean,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  onSelect: () -> Unit,
  onEdit: () -> Unit,
  onStyleShortcut: () -> Unit,
  onToggleVisible: () -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onDelete: () -> Unit,
) {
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
            Text(
              text = element.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (element.visible) RtssOrange else TextMuted,
            )
            Text(
              text = element.value,
              style = MaterialTheme.typography.titleMedium,
              color = if (element.visible) Color.White else TextMuted,
            )
          }
        }

        // Quick Value/Label edit chip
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
              contentDescription = "Edit label and value",
              tint = TelemetryCyan,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Edit", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
          }
        }
      }

      // Action bar: Visibility, Reorder, Style, Delete
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = element.category.displayName,
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted,
        )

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

@Composable
private fun StatEditDialog(
  title: String,
  initialLabel: String,
  initialValue: String,
  initialCategory: StatCategory,
  onDismiss: () -> Unit,
  onConfirm: (label: String, value: String, category: StatCategory) -> Unit,
) {
  var label by remember { mutableStateOf(initialLabel) }
  var value by remember { mutableStateOf(initialValue) }
  var category by remember { mutableStateOf(initialCategory) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CarbonSurface,
    title = { Text(title, color = Color.White) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Label (e.g. CPU, GPU Temp, FPS)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_stat_label"),
        )
        OutlinedTextField(
          value = value,
          onValueChange = { value = it },
          label = { Text("Displayed Dummy Value (e.g. 64°C, 120)") },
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
        onClick = { onConfirm(label, value, category) },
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
