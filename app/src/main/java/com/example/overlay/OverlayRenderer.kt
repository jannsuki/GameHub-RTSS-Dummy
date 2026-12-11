package com.example.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ColorHexUtils
import com.example.model.OverlayAlignment
import com.example.model.OverlayConfig
import com.example.model.OverlayElement
import com.example.ui.theme.RtssOrange
import com.example.ui.theme.TelemetryCyan
import kotlin.math.roundToInt

/**
 * Shared RTSS-authentic Compose renderer used identically by both the floating
 * WindowManager overlay service and the in-app Live Preview / Visual Drag-and-Drop Editor.
 */
@Composable
fun RtssOverlayContent(
  config: OverlayConfig,
  resolveFontFamily: (String?) -> FontFamily,
  modifier: Modifier = Modifier,
  liveDisplayValues: Map<String, String> = emptyMap(),
  interactiveEditMode: Boolean = false,
  selectedElementId: String? = null,
  onSelectElement: ((String) -> Unit)? = null,
  onDragElement: ((elementId: String, deltaXDp: Float, deltaYDp: Float) -> Unit)? = null,
) {
  val style = config.globalStyle
  val scale = style.scale.coerceIn(0.6f, 2.0f)
  val density = LocalDensity.current

  val bgColor =
    ColorHexUtils.parseColor(style.backgroundColorHex, Color(0xFF090B10))
      .copy(alpha = style.backgroundAlpha.coerceIn(0f, 1f))
  val borderColor = ColorHexUtils.parseColor(style.borderColorHex, RtssOrange)
  val cornerShape = RoundedCornerShape((style.cornerRadiusDp * scale).dp)

  val visibleElements =
    config.elements.filter { it.visible }.sortedBy { it.order }

  val containerWidthModifier =
    if (config.windowState.widthDp > 0f) {
      Modifier.width((config.windowState.widthDp * scale).dp)
    } else {
      Modifier
    }

  val containerHeightModifier =
    if (config.windowState.heightDp > 0f) {
      Modifier.height((config.windowState.heightDp * scale).dp)
    } else {
      Modifier
    }

  val borderModifier =
    if (style.borderEnabled && style.borderWidthDp > 0f) {
      Modifier.border(
        width = (style.borderWidthDp * scale).dp,
        color = borderColor,
        shape = cornerShape,
      )
    } else {
      Modifier
    }

  Box(
    modifier =
      modifier
        .alpha(style.overlayOpacity.coerceIn(0.1f, 1f))
        .then(containerWidthModifier)
        .then(containerHeightModifier)
        .clip(cornerShape)
        .background(bgColor, cornerShape)
        .then(borderModifier)
        .padding(
          horizontal = (style.paddingHorizontalDp * scale).dp,
          vertical = (style.paddingVerticalDp * scale).dp,
        )
  ) {
    if (visibleElements.isEmpty()) {
      Text(
        text = "NO VISIBLE STATS",
        color = ColorHexUtils.parseColor(style.labelColorHex, RtssOrange),
        fontFamily = resolveFontFamily(style.fontId),
        fontSize = (style.fontSizeSp * scale).sp,
      )
    } else if (config.freeformLayout) {
      // Freeform Canvas Positioning Mode
      val maxRequiredHeight =
        visibleElements.maxOfOrNull { el ->
          (el.yDp + (if (el.heightDp > 0f) el.heightDp else 32f))
        } ?: 120f
      val minCanvasHeight = maxOf(maxRequiredHeight, 120f)

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = (minCanvasHeight * scale).dp)
      ) {
        visibleElements.forEach { element ->
          val isSelected = interactiveEditMode && selectedElementId == element.id
          val dragModifier =
            if (interactiveEditMode && onDragElement != null) {
              Modifier.pointerInput(element.id, scale) {
                detectDragGestures { change, dragAmount ->
                  change.consume()
                  val dxDp = with(density) { dragAmount.x.toDp().value } / scale
                  val dyDp = with(density) { dragAmount.y.toDp().value } / scale
                  onDragElement(element.id, dxDp, dyDp)
                }
              }
            } else {
              Modifier
            }

          Box(
            modifier =
              Modifier.offset {
                  IntOffset(
                    x = with(density) { (element.xDp * scale).dp.roundToPx() },
                    y = with(density) { (element.yDp * scale).dp.roundToPx() },
                  )
                }
                .then(dragModifier)
                .then(
                  if (interactiveEditMode && onSelectElement != null) {
                    Modifier.clickable { onSelectElement(element.id) }
                  } else Modifier
                )
          ) {
            RtssElementRow(
              element = element,
              displayedValue = liveDisplayValues[element.id] ?: element.value,
              config = config,
              scale = scale,
              isSelected = isSelected,
              resolveFontFamily = resolveFontFamily,
              fillRowWidth = element.widthDp <= 0f,
            )
          }
        }
      }
    } else {
      // Classic RTSS Stacked Row Layout
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy((style.rowSpacingDp * scale).dp),
      ) {
        visibleElements.forEach { element ->
          val isSelected = interactiveEditMode && selectedElementId == element.id
          val clickMod =
            if (interactiveEditMode && onSelectElement != null) {
              Modifier.clickable { onSelectElement(element.id) }
            } else Modifier

          Box(modifier = Modifier.fillMaxWidth().then(clickMod)) {
            RtssElementRow(
              element = element,
              displayedValue = liveDisplayValues[element.id] ?: element.value,
              config = config,
              scale = scale,
              isSelected = isSelected,
              resolveFontFamily = resolveFontFamily,
              fillRowWidth = element.widthDp <= 0f,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RtssElementRow(
  element: OverlayElement,
  displayedValue: String,
  config: OverlayConfig,
  scale: Float,
  isSelected: Boolean,
  resolveFontFamily: (String?) -> FontFamily,
  fillRowWidth: Boolean,
) {
  val g = config.globalStyle
  val custom = element.useCustomStyle

  val fontFamily =
    resolveFontFamily(if (custom) element.fontId ?: g.fontId else g.fontId)
  val fontSizeSp = ((if (custom) element.fontSizeSp ?: g.fontSizeSp else g.fontSizeSp) * scale).sp
  val fontWeight =
    (if (custom) element.fontWeight ?: g.fontWeight else g.fontWeight).weight
  val labelColor =
    ColorHexUtils.parseColor(
      if (custom) element.labelColorHex ?: g.labelColorHex else g.labelColorHex,
      RtssOrange,
    )
  val valueColor =
    ColorHexUtils.parseColor(
      if (custom) element.valueColorHex ?: g.valueColorHex else g.valueColorHex,
      Color.White,
    )
  val alignment = if (custom) element.alignment ?: g.alignment else g.alignment
  val letterSpacing =
    ((if (custom) element.letterSpacingSp ?: g.letterSpacingSp else g.letterSpacingSp) * scale).sp

  val elemBg =
    if (custom && element.backgroundColorHex != null) {
      ColorHexUtils.parseColor(element.backgroundColorHex, Color.Transparent)
        .copy(alpha = (element.backgroundAlpha ?: 0.6f).coerceIn(0f, 1f))
    } else {
      Color.Transparent
    }

  val elemBorderColor =
    if (isSelected) {
      TelemetryCyan
    } else if (custom && element.borderWidthDp > 0f) {
      ColorHexUtils.parseColor(element.borderColorHex, RtssOrange)
    } else {
      Color.Transparent
    }

  val elemBorderWidth =
    when {
      isSelected -> 1.5.dp
      custom && element.borderWidthDp > 0f -> (element.borderWidthDp * scale).dp
      else -> 0.dp
    }

  val shadow =
    if (g.showTextShadow) {
      Shadow(
        color = Color.Black.copy(alpha = 0.92f),
        offset = Offset(1.3f * scale, 1.3f * scale),
        blurRadius = 2.0f * scale,
      )
    } else {
      null
    }

  val baseTextStyle =
    TextStyle(
      fontFamily = fontFamily,
      fontSize = fontSizeSp,
      fontWeight = fontWeight,
      letterSpacing = letterSpacing,
      fontFeatureSettings = "tnum",
      shadow = shadow,
    )

  val widthMod =
    when {
      element.widthDp > 0f -> Modifier.width((element.widthDp * scale).dp)
      fillRowWidth -> Modifier.fillMaxWidth()
      else -> Modifier
    }

  val heightMod =
    if (element.heightDp > 0f) {
      Modifier.height((element.heightDp * scale).dp)
    } else {
      Modifier
    }

  val shape = RoundedCornerShape((3f * scale).dp)

  Row(
    modifier =
      Modifier.then(widthMod)
        .then(heightMod)
        .clip(shape)
        .background(elemBg, shape)
        .then(
          if (elemBorderWidth > 0.dp) {
            Modifier.border(elemBorderWidth, elemBorderColor, shape)
          } else Modifier
        )
        .padding(
          horizontal = (element.paddingDp * scale).dp,
          vertical = ((element.paddingDp * 0.5f) * scale).dp,
        ),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement =
      when (alignment) {
        OverlayAlignment.LEFT -> Arrangement.SpaceBetween
        OverlayAlignment.CENTER -> Arrangement.Center
        OverlayAlignment.RIGHT -> Arrangement.End
      },
  ) {
    when (alignment) {
      OverlayAlignment.LEFT -> {
        Text(
          text = element.label,
          style = baseTextStyle,
          color = labelColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width((8f * scale).dp))
        Text(
          text = displayedValue,
          style = baseTextStyle,
          color = valueColor,
          textAlign = TextAlign.End,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      OverlayAlignment.CENTER -> {
        Text(
          text = "${element.label} ",
          style = baseTextStyle,
          color = labelColor,
          maxLines = 1,
        )
        Text(
          text = displayedValue,
          style = baseTextStyle,
          color = valueColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      OverlayAlignment.RIGHT -> {
        Text(
          text = "${element.label} ",
          style = baseTextStyle,
          color = labelColor,
          maxLines = 1,
        )
        Text(
          text = displayedValue,
          style = baseTextStyle,
          color = valueColor,
          textAlign = TextAlign.End,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
