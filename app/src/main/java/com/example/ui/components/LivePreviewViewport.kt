package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.OverlayConfig
import com.example.overlay.RtssOverlayContent
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.RtssOrange
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun LivePreviewViewport(
  config: OverlayConfig,
  resolveFontFamily: (String?) -> FontFamily,
  showGameBackdrop: Boolean,
  onToggleBackdrop: () -> Unit,
  modifier: Modifier = Modifier,
  liveDisplayValues: Map<String, String> = emptyMap(),
  isLiveMode: Boolean = false,
  heightDp: Int = 260,
  interactiveMode: Boolean = false,
  selectedElementId: String? = null,
  onSelectElement: ((String) -> Unit)? = null,
  onDragElement: ((elementId: String, deltaXDp: Float, deltaYDp: Float) -> Unit)? = null,
  onDragWholeOverlay: ((deltaXPx: Float, deltaYPx: Float) -> Unit)? = null,
  onOpenFullscreen: (() -> Unit)? = null,
) {
  val density = LocalDensity.current
  var previewOffsetX by remember(config.id) { mutableFloatStateOf(16f) }
  var previewOffsetY by remember(config.id) { mutableFloatStateOf(16f) }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(CarbonSurface)
        .border(1.dp, CarbonBorder, RoundedCornerShape(12.dp))
  ) {
    // Viewport header bar
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .background(Color(0xFF10131A))
          .padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.TouchApp,
          contentDescription = null,
          tint = RtssOrange,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text =
            if (interactiveMode) {
              if (config.freeformLayout) "VISUAL CANVAS • DRAG ELEMENTS"
              else "LIVE PREVIEW • DRAG HUD OR TAP ROW"
            } else {
              "LIVE RTSS PREVIEW"
            },
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onToggleBackdrop,
          modifier = Modifier.size(32.dp).testTag("toggle_preview_backdrop"),
        ) {
          Icon(
            imageVector = if (showGameBackdrop) Icons.Default.Image else Icons.Default.GridOn,
            contentDescription = "Toggle game preview background",
            tint = if (showGameBackdrop) TelemetryCyan else TextMuted,
            modifier = Modifier.size(17.dp),
          )
        }
        if (onOpenFullscreen != null) {
          IconButton(
            onClick = onOpenFullscreen,
            modifier = Modifier.size(32.dp).testTag("open_fullscreen_preview"),
          ) {
            Icon(
              imageVector = Icons.Default.Fullscreen,
              contentDescription = "Open full-screen live preview",
              tint = RtssOrange,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }
    }

    // Viewport Canvas
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxWidth()
          .height(heightDp.dp)
          .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
    ) {
      val maxWPx = with(density) { maxWidth.toPx() }
      val maxHPx = with(density) { maxHeight.toPx() }

      if (showGameBackdrop) {
        Image(
          painter = painterResource(id = R.drawable.img_game_preview_scene),
          contentDescription = "Game viewport preview background",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
      } else {
        TransparencyCheckerboard(modifier = Modifier.fillMaxSize())
      }

      val dragWholeModifier =
        if (interactiveMode && !config.freeformLayout) {
          Modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
              change.consume()
              previewOffsetX = (previewOffsetX + dragAmount.x).coerceIn(0f, (maxWPx - 160f).coerceAtLeast(0f))
              previewOffsetY = (previewOffsetY + dragAmount.y).coerceIn(0f, (maxHPx - 80f).coerceAtLeast(0f))
              onDragWholeOverlay?.invoke(dragAmount.x, dragAmount.y)
            }
          }
        } else {
          Modifier
        }

      Box(
        modifier =
          Modifier.offset {
              if (config.freeformLayout) {
                IntOffset(12, 12)
              } else {
                IntOffset(previewOffsetX.roundToInt(), previewOffsetY.roundToInt())
              }
            }
            .then(dragWholeModifier)
      ) {
        RtssOverlayContent(
          config = config,
          resolveFontFamily = resolveFontFamily,
          liveDisplayValues = liveDisplayValues,
          interactiveEditMode = interactiveMode,
          selectedElementId = selectedElementId,
          onSelectElement = onSelectElement,
          onDragElement = onDragElement,
        )
      }

      // Subtle watermark pill indicating dummy manual / live telemetry
      Surface(
        color = Color.Black.copy(alpha = 0.55f),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
      ) {
        Text(
          text =
            "${if (isLiveMode) "DUMMY LIVE • 500ms" else "DUMMY STATIC"} • ${config.globalStyle.scale.let { String.format("%.1fx", it) }}",
          style = MaterialTheme.typography.labelSmall,
          color = if (isLiveMode) TelemetryCyan else TextSecondary,
          fontSize = 9.sp,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
    }
  }
}

@Composable
fun FullScreenLivePreviewDialog(
  config: OverlayConfig,
  resolveFontFamily: (String?) -> FontFamily,
  showGameBackdrop: Boolean,
  onToggleBackdrop: () -> Unit,
  onDismiss: () -> Unit,
  liveDisplayValues: Map<String, String> = emptyMap(),
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF07090D))) {
      if (showGameBackdrop) {
        Image(
          painter = painterResource(id = R.drawable.img_game_preview_scene),
          contentDescription = "Full-screen game preview scene",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        TransparencyCheckerboard(modifier = Modifier.fillMaxSize())
      }

      val density = LocalDensity.current
      val xPx = config.windowState.x.coerceAtLeast(12)
      val yPx = config.windowState.y.coerceAtLeast(12)

      Box(
        modifier =
          Modifier.offset {
            IntOffset(
              x = (xPx / 2).coerceAtMost(with(density) { 200.dp.roundToPx() }),
              y = (yPx / 2).coerceAtMost(with(density) { 320.dp.roundToPx() }),
            )
          }
      ) {
        RtssOverlayContent(
          config = config,
          resolveFontFamily = resolveFontFamily,
          liveDisplayValues = liveDisplayValues,
        )
      }

      Row(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(24.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xD912161F))
            .border(1.dp, CarbonBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Full-Screen Overlay Preview",
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
        )
        FilledTonalIconButton(onClick = onToggleBackdrop) {
          Icon(
            imageVector = if (showGameBackdrop) Icons.Default.Image else Icons.Default.GridOn,
            contentDescription = "Toggle backdrop",
            tint = TelemetryCyan,
          )
        }
        FilledTonalIconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("close_fullscreen_preview"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close preview",
            tint = RtssOrange,
          )
        }
      }
    }
  }
}

@Composable
fun TransparencyCheckerboard(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val cellSize = 18.dp.toPx()
    val cols = (size.width / cellSize).toInt() + 1
    val rows = (size.height / cellSize).toInt() + 1
    val light = Color(0xFF1A1E29)
    val dark = Color(0xFF12151D)
    for (r in 0 until rows) {
      for (c in 0 until cols) {
        val color = if ((r + c) % 2 == 0) light else dark
        drawRect(
          color = color,
          topLeft = Offset(c * cellSize, r * cellSize),
          size = androidx.compose.ui.geometry.Size(cellSize, cellSize),
        )
      }
    }
  }
}
