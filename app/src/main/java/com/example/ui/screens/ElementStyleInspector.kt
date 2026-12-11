package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ColorHexUtils
import com.example.model.CustomFontInfo
import com.example.model.OverlayAlignment
import com.example.model.OverlayConfig
import com.example.model.OverlayElement
import com.example.model.OverlayFontWeight
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.RtssOrange
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameHubViewModel

@Composable
fun ElementStyleInspector(
  viewModel: GameHubViewModel,
  config: OverlayConfig,
  fonts: List<CustomFontInfo>,
  selectedElement: OverlayElement?,
  modifier: Modifier = Modifier,
) {
  var editingGlobal by remember(selectedElement?.id) {
    mutableStateOf(selectedElement == null)
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Target Selector: Global Defaults vs Individual Element
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = editingGlobal,
        onClick = { editingGlobal = true },
        label = { Text("Global HUD Style") },
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = RtssOrange.copy(alpha = 0.22f),
            selectedLabelColor = RtssOrange,
          ),
      )
      config.elements.sortedBy { it.order }.forEach { el ->
        val isSel = !editingGlobal && selectedElement?.id == el.id
        FilterChip(
          selected = isSel,
          onClick = {
            viewModel.selectElement(el.id)
            editingGlobal = false
          },
          label = { Text(el.label) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = TelemetryCyan.copy(alpha = 0.22f),
              selectedLabelColor = TelemetryCyan,
            ),
        )
      }
    }

    if (editingGlobal || selectedElement == null) {
      GlobalStyleEditorCard(viewModel = viewModel, config = config, fonts = fonts)
    } else {
      IndividualElementStyleCard(
        viewModel = viewModel,
        config = config,
        element = selectedElement,
        fonts = fonts,
      )
    }
  }
}

@Composable
private fun GlobalStyleEditorCard(
  viewModel: GameHubViewModel,
  config: OverlayConfig,
  fonts: List<CustomFontInfo>,
) {
  val g = config.globalStyle
  val ws = config.windowState

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Typography Section
    StyleSectionCard(title = "TYPOGRAPHY & SPACING") {
      Text("Font Family", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        fonts.forEach { font ->
          FilterChip(
            selected = g.fontId == font.id,
            onClick = { viewModel.updateGlobalStyle { it.copy(fontId = font.id) } },
            label = { Text(font.displayName) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = RtssOrange.copy(alpha = 0.2f),
                selectedLabelColor = RtssOrange,
              ),
          )
        }
      }

      SliderRow(
        label = "Font Size",
        valueText = "${String.format("%.1f", g.fontSizeSp)} sp",
        value = g.fontSizeSp,
        range = 8f..24f,
        onValueChange = { v -> viewModel.updateGlobalStyle { it.copy(fontSizeSp = v) } },
      )

      Text("Font Weight", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OverlayFontWeight.entries.forEach { fw ->
          FilterChip(
            selected = g.fontWeight == fw,
            onClick = { viewModel.updateGlobalStyle { it.copy(fontWeight = fw) } },
            label = { Text(fw.label) },
          )
        }
      }

      Text("Text Alignment", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OverlayAlignment.entries.forEach { align ->
          FilterChip(
            selected = g.alignment == align,
            onClick = { viewModel.updateGlobalStyle { it.copy(alignment = align) } },
            label = { Text(align.label) },
            modifier = Modifier.testTag("global_align_${align.name}"),
          )
        }
      }

      SliderRow(
        label = "Row Spacing",
        valueText = "${String.format("%.1f", g.rowSpacingDp)} dp",
        value = g.rowSpacingDp,
        range = 0f..16f,
        onValueChange = { v -> viewModel.updateGlobalStyle { it.copy(rowSpacingDp = v) } },
      )

      SliderRow(
        label = "Letter Spacing",
        valueText = "${String.format("%.2f", g.letterSpacingSp)} sp",
        value = g.letterSpacingSp,
        range = -0.5f..3f,
        onValueChange = { v -> viewModel.updateGlobalStyle { it.copy(letterSpacingSp = v) } },
      )

      SwitchRow(
        label = "Classic RTSS Text Shadow",
        checked = g.showTextShadow,
        onCheckedChange = { c -> viewModel.updateGlobalStyle { it.copy(showTextShadow = c) } },
      )
    }

    // Colors Section
    StyleSectionCard(title = "TEXT & VALUE COLORS") {
      ColorPickerRow(
        label = "Label Color (e.g. CPU / FPS)",
        currentHex = g.labelColorHex,
        onSelectHex = { hex -> viewModel.updateGlobalStyle { it.copy(labelColorHex = hex) } },
      )
      ColorPickerRow(
        label = "Value Color",
        currentHex = g.valueColorHex,
        onSelectHex = { hex -> viewModel.updateGlobalStyle { it.copy(valueColorHex = hex) } },
      )
    }

    // Background, Border & Scale Section
    StyleSectionCard(title = "BACKGROUND, BORDER & DIMENSIONS") {
      ColorPickerRow(
        label = "Background Color",
        currentHex = g.backgroundColorHex,
        onSelectHex = { hex -> viewModel.updateGlobalStyle { it.copy(backgroundColorHex = hex) } },
      )

      SliderRow(
        label = "Background Transparency (Alpha)",
        valueText = "${(g.backgroundAlpha * 100).toInt()}%",
        value = g.backgroundAlpha,
        range = 0f..1f,
        onValueChange = { v -> viewModel.updateGlobalStyle { it.copy(backgroundAlpha = v) } },
      )

      SliderRow(
        label = "Overlay Scale",
        valueText = "${String.format("%.2f", g.scale)}x",
        value = g.scale,
        range = 0.6f..1.8f,
        onValueChange = { v -> viewModel.updateGlobalStyle { it.copy(scale = v) } },
      )

      SliderRow(
        label = "Overall Overlay Opacity",
        valueText = "${(g.overlayOpacity * 100).toInt()}%",
        value = g.overlayOpacity,
        range = 0.15f..1f,
        onValueChange = { v -> viewModel.updateGlobalStyle { it.copy(overlayOpacity = v) } },
      )

      SliderRow(
        label = "Overlay Width (0 = Auto)",
        valueText = if (ws.widthDp <= 0f) "Auto" else "${ws.widthDp.toInt()} dp",
        value = ws.widthDp,
        range = 0f..380f,
        onValueChange = { v -> viewModel.updateWindowState { it.copy(widthDp = v) } },
      )

      SliderRow(
        label = "Overlay Height (0 = Auto)",
        valueText = if (ws.heightDp <= 0f) "Auto" else "${ws.heightDp.toInt()} dp",
        value = ws.heightDp,
        range = 0f..500f,
        onValueChange = { v -> viewModel.updateWindowState { it.copy(heightDp = v) } },
      )

      SliderRow(
        label = "Corner Radius",
        valueText = "${g.cornerRadiusDp.toInt()} dp",
        value = g.cornerRadiusDp,
        range = 0f..20f,
        onValueChange = { v -> viewModel.updateGlobalStyle { it.copy(cornerRadiusDp = v) } },
      )

      SwitchRow(
        label = "Enable Overlay Border",
        checked = g.borderEnabled,
        onCheckedChange = { c -> viewModel.updateGlobalStyle { it.copy(borderEnabled = c) } },
      )

      if (g.borderEnabled) {
        SliderRow(
          label = "Border Width",
          valueText = "${String.format("%.1f", g.borderWidthDp)} dp",
          value = g.borderWidthDp,
          range = 0.5f..5f,
          onValueChange = { v -> viewModel.updateGlobalStyle { it.copy(borderWidthDp = v) } },
        )
        ColorPickerRow(
          label = "Border Color",
          currentHex = g.borderColorHex,
          onSelectHex = { hex -> viewModel.updateGlobalStyle { it.copy(borderColorHex = hex) } },
        )
      }
    }
  }
}

@Composable
private fun IndividualElementStyleCard(
  viewModel: GameHubViewModel,
  config: OverlayConfig,
  element: OverlayElement,
  fonts: List<CustomFontInfo>,
) {
  val g = config.globalStyle
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    StyleSectionCard(title = "ELEMENT: ${element.label.uppercase()}") {
      SwitchRow(
        label = "Element Visible",
        checked = element.visible,
        onCheckedChange = { vis ->
          viewModel.updateElement(element.id) { it.copy(visible = vis) }
        },
      )

      SwitchRow(
        label = "Use Custom Style Overrides",
        checked = element.useCustomStyle,
        onCheckedChange = { custom ->
          viewModel.updateElement(element.id) { it.copy(useCustomStyle = custom) }
        },
      )

      if (config.freeformLayout) {
        SliderRow(
          label = "Position X",
          valueText = "${element.xDp.toInt()} dp",
          value = element.xDp,
          range = 0f..320f,
          onValueChange = { x -> viewModel.updateElement(element.id) { it.copy(xDp = x) } },
        )
        SliderRow(
          label = "Position Y",
          valueText = "${element.yDp.toInt()} dp",
          value = element.yDp,
          range = 0f..480f,
          onValueChange = { y -> viewModel.updateElement(element.id) { it.copy(yDp = y) } },
        )
      }

      SliderRow(
        label = "Element Width (0 = Auto)",
        valueText = if (element.widthDp <= 0f) "Auto" else "${element.widthDp.toInt()} dp",
        value = element.widthDp,
        range = 0f..340f,
        onValueChange = { w -> viewModel.updateElement(element.id) { it.copy(widthDp = w) } },
      )

      SliderRow(
        label = "Element Height (0 = Auto)",
        valueText = if (element.heightDp <= 0f) "Auto" else "${element.heightDp.toInt()} dp",
        value = element.heightDp,
        range = 0f..120f,
        onValueChange = { h -> viewModel.updateElement(element.id) { it.copy(heightDp = h) } },
      )
    }

    if (element.useCustomStyle) {
      StyleSectionCard(title = "ELEMENT TYPOGRAPHY & COLORS") {
        Text("Element Font", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          fonts.forEach { font ->
            val currentFontId = element.fontId ?: g.fontId
            FilterChip(
              selected = currentFontId == font.id,
              onClick = { viewModel.updateElement(element.id) { it.copy(fontId = font.id) } },
              label = { Text(font.displayName) },
            )
          }
        }

        val currentSize = element.fontSizeSp ?: g.fontSizeSp
        SliderRow(
          label = "Font Size",
          valueText = "${String.format("%.1f", currentSize)} sp",
          value = currentSize,
          range = 8f..26f,
          onValueChange = { v -> viewModel.updateElement(element.id) { it.copy(fontSizeSp = v) } },
        )

        val currentWeight = element.fontWeight ?: g.fontWeight
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OverlayFontWeight.entries.forEach { fw ->
            FilterChip(
              selected = currentWeight == fw,
              onClick = { viewModel.updateElement(element.id) { it.copy(fontWeight = fw) } },
              label = { Text(fw.label) },
            )
          }
        }

        val currentAlign = element.alignment ?: g.alignment
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OverlayAlignment.entries.forEach { align ->
            FilterChip(
              selected = currentAlign == align,
              onClick = { viewModel.updateElement(element.id) { it.copy(alignment = align) } },
              label = { Text(align.label) },
            )
          }
        }

        val currentLetterSpacing = element.letterSpacingSp ?: g.letterSpacingSp
        SliderRow(
          label = "Text Letter Spacing",
          valueText = "${String.format("%.2f", currentLetterSpacing)} sp",
          value = currentLetterSpacing,
          range = -0.5f..3f,
          onValueChange = { v ->
            viewModel.updateElement(element.id) { it.copy(letterSpacingSp = v) }
          },
        )

        ColorPickerRow(
          label = "Element Label Color",
          currentHex = element.labelColorHex ?: g.labelColorHex,
          onSelectHex = { hex ->
            viewModel.updateElement(element.id) { it.copy(labelColorHex = hex) }
          },
        )

        ColorPickerRow(
          label = "Element Value Color",
          currentHex = element.valueColorHex ?: g.valueColorHex,
          onSelectHex = { hex ->
            viewModel.updateElement(element.id) { it.copy(valueColorHex = hex) }
          },
        )
      }

      StyleSectionCard(title = "ELEMENT BACKGROUND & BORDER") {
        ColorPickerRow(
          label = "Element Background Color",
          currentHex = element.backgroundColorHex ?: "#FF141821",
          onSelectHex = { hex ->
            viewModel.updateElement(element.id) { it.copy(backgroundColorHex = hex) }
          },
        )
        SliderRow(
          label = "Element Background Transparency",
          valueText = "${((element.backgroundAlpha ?: 0f) * 100).toInt()}%",
          value = element.backgroundAlpha ?: 0f,
          range = 0f..1f,
          onValueChange = { a ->
            viewModel.updateElement(element.id) {
              it.copy(
                backgroundColorHex = it.backgroundColorHex ?: "#FF141821",
                backgroundAlpha = a,
              )
            }
          },
        )
        SliderRow(
          label = "Element Border Width",
          valueText = "${String.format("%.1f", element.borderWidthDp)} dp",
          value = element.borderWidthDp,
          range = 0f..4f,
          onValueChange = { bw ->
            viewModel.updateElement(element.id) {
              it.copy(
                borderWidthDp = bw,
                borderColorHex =
                  if (it.borderColorHex == "#00000000") "#99FF7A00" else it.borderColorHex,
              )
            }
          },
        )
        if (element.borderWidthDp > 0f) {
          ColorPickerRow(
            label = "Element Border Color",
            currentHex = element.borderColorHex,
            onSelectHex = { hex ->
              viewModel.updateElement(element.id) { it.copy(borderColorHex = hex) }
            },
          )
        }
      }
    }
  }
}

@Composable
private fun StyleSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth().border(1.dp, CarbonBorder, RoundedCornerShape(14.dp)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = RtssOrange,
      )
      content()
    }
  }
}

@Composable
private fun SliderRow(
  label: String,
  valueText: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
) {
  Column {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Text(valueText, style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
    }
    Slider(
      value = value.coerceIn(range.start, range.endInclusive),
      onValueChange = onValueChange,
      valueRange = range,
      colors = SliderDefaults.colors(thumbColor = RtssOrange, activeTrackColor = RtssOrange),
    )
  }
}

@Composable
private fun SwitchRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.Black,
          checkedTrackColor = RtssOrange,
          uncheckedTrackColor = CarbonElevated,
        ),
    )
  }
}

@Composable
private fun ColorPickerRow(
  label: String,
  currentHex: String,
  onSelectHex: (String) -> Unit,
) {
  var hexDraft by remember(currentHex) { mutableStateOf(currentHex) }
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Text(currentHex, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ColorHexUtils.swatchHexes.forEach { hex ->
        val color = ColorHexUtils.parseColor(hex)
        val selected = currentHex.equals(hex, ignoreCase = true)
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .background(color)
              .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) RtssOrange else CarbonBorder,
                shape = CircleShape,
              )
              .clickable {
                hexDraft = hex
                onSelectHex(hex)
              },
          contentAlignment = Alignment.Center,
        ) {
          if (selected) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "Selected color",
              tint = if (color == Color.White || color == Color(0xFF76FF03)) Color.Black else Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
      Spacer(modifier = Modifier.width(4.dp))
      OutlinedTextField(
        value = hexDraft,
        onValueChange = { input ->
          hexDraft = input
          val clean = input.trim().removePrefix("#")
          if (clean.length == 6 || clean.length == 8) {
            onSelectHex("#${clean.uppercase()}")
          }
        },
        singleLine = true,
        label = { Text("Hex") },
        modifier = Modifier.width(125.dp),
      )
    }
  }
}
