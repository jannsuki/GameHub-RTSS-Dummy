package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.managers.OverlayRuntimeState
import com.example.model.AppSettings
import com.example.model.OverlayConfig
import com.example.model.OverlayPreset
import com.example.ui.components.FullScreenLivePreviewDialog
import com.example.ui.components.LivePreviewViewport
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.RtssOrange
import com.example.ui.theme.RtssOrangeDim
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.TelemetryRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameHubViewModel

@Composable
fun HomeScreen(
  viewModel: GameHubViewModel,
  config: OverlayConfig,
  presets: List<OverlayPreset>,
  activePresetId: String?,
  runtimeState: OverlayRuntimeState,
  settings: AppSettings,
  onNavigateToEditor: () -> Unit,
  onNavigateToTemplates: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
  var showFullscreenPreview by remember { mutableStateOf(false) }

  LifecycleResumeEffect(Unit) {
    hasOverlayPermission = Settings.canDrawOverlays(context)
    onPauseOrDispose {}
  }

  val statusColor by
    animateColorAsState(
      targetValue = if (runtimeState.isServiceRunning) TelemetryGreen else TextMuted,
      label = "service_status_color",
    )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Hardware Header Banner & Service Control Card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(16.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(1.dp, CarbonBorder, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  listOf(RtssOrangeDim.copy(alpha = 0.45f), CarbonSurface)
                )
              )
              .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "GAMEHUB RTSS",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
              )
              Text(
                text =
                  if (settings.liveAnimationEnabled) {
                    "Dummy Live Mode (${settings.liveIntensity.label}) • v1.0"
                  } else {
                    "Dummy Static Mode • v1.0"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = if (settings.liveAnimationEnabled) TelemetryCyan else TextSecondary,
              )
            }

            Surface(
              color = statusColor.copy(alpha = 0.14f),
              shape = RoundedCornerShape(20.dp),
              modifier = Modifier.border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(8.dp).clip(CircleShape).background(statusColor)
                )
                Text(
                  text = if (runtimeState.isServiceRunning) "OVERLAY ACTIVE" else "STANDBY",
                  style = MaterialTheme.typography.labelSmall,
                  color = statusColor,
                )
              }
            }
          }

          if (!hasOverlayPermission) {
            Surface(
              color = RtssOrange.copy(alpha = 0.12f),
              shape = RoundedCornerShape(10.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .border(1.dp, RtssOrange.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = RtssOrange,
                  )
                  Column {
                    Text(
                      text = "Overlay Permission Required",
                      style = MaterialTheme.typography.titleMedium,
                      color = Color.White,
                    )
                    Text(
                      text = "Allow Display Over Other Apps to render HUD above games.",
                      style = MaterialTheme.typography.bodySmall,
                      color = TextSecondary,
                    )
                  }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                  onClick = {
                    val intent =
                      Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                      )
                    context.startActivity(intent)
                  },
                  modifier = Modifier.testTag("grant_overlay_permission_btn"),
                  colors = ButtonDefaults.buttonColors(containerColor = RtssOrange),
                ) {
                  Text("Grant", color = Color.Black, fontWeight = FontWeight.Bold)
                }
              }
            }
          }

          // Primary Start / Stop + Quick Controls
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (!runtimeState.isServiceRunning) {
              Button(
                onClick = { viewModel.startOverlayService() },
                modifier = Modifier.weight(1f).height(48.dp).testTag("start_overlay_button"),
                colors = ButtonDefaults.buttonColors(containerColor = RtssOrange),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.PlayArrow,
                  contentDescription = null,
                  tint = Color.Black,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "LAUNCH OVERLAY",
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.Black,
                )
              }
            } else {
              Button(
                onClick = { viewModel.stopOverlayService() },
                modifier = Modifier.weight(1f).height(48.dp).testTag("stop_overlay_button"),
                colors = ButtonDefaults.buttonColors(containerColor = TelemetryRed),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Stop,
                  contentDescription = null,
                  tint = Color.White,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "STOP OVERLAY",
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                )
              }
            }

            OutlinedButton(
              onClick = { showFullscreenPreview = true },
              modifier = Modifier.height(48.dp).testTag("home_fullscreen_preview_btn"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Fullscreen,
                contentDescription = "Full Preview",
                tint = TelemetryCyan,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Preview", color = TelemetryCyan)
            }
          }

          // Show/Hide & Lock/Unlock touch-through toggles
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { viewModel.toggleOverlayHidden() },
              modifier = Modifier.weight(1f).height(48.dp).testTag("toggle_hide_overlay_btn"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(
                imageVector =
                  if (runtimeState.isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                contentDescription = null,
                tint = if (runtimeState.isHidden) RtssOrange else TextSecondary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (runtimeState.isHidden) "Show HUD" else "Hide HUD",
                color = Color.White,
              )
            }

            OutlinedButton(
              onClick = { viewModel.toggleOverlayLocked() },
              modifier = Modifier.weight(1f).height(48.dp).testTag("toggle_lock_overlay_btn"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(
                imageVector =
                  if (runtimeState.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = null,
                tint = if (runtimeState.isLocked) TelemetryCyan else RtssOrange,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (runtimeState.isLocked) "Locked (Pass)" else "Unlocked",
                color = Color.White,
              )
            }
          }
        }
      }
    }

    // 2. Live Preview Card
    item {
      LivePreviewViewport(
        config = config,
        resolveFontFamily = viewModel::resolveFontFamily,
        showGameBackdrop = settings.showPreviewBackdrop,
        onToggleBackdrop = {
          viewModel.updateAppSettings { it.copy(showPreviewBackdrop = !it.showPreviewBackdrop) }
        },
        liveDisplayValues = runtimeState.liveDisplayValues,
        isLiveMode = runtimeState.liveAnimationEnabled,
        heightDp = 240,
        onOpenFullscreen = { showFullscreenPreview = true },
      )
    }

    // 3. Quick Position, Scale & Opacity Card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, CarbonBorder, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = RtssOrange,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "HUD POSITION & SCALE",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
            }
            Text(
              text = "X:${config.windowState.x} Y:${config.windowState.y}",
              style = MaterialTheme.typography.labelSmall,
              color = TelemetryCyan,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
              "TOP_LEFT" to "Top-Left",
              "TOP_RIGHT" to "Top-Right",
              "BOTTOM_LEFT" to "Bot-Left",
              "BOTTOM_RIGHT" to "Bot-Right",
            ).forEach { (key, label) ->
              OutlinedButton(
                onClick = { viewModel.snapWindowPreset(key) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f).height(40.dp).testTag("snap_$key"),
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Overlay Scale", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(
              text = String.format("%.2fx", config.globalStyle.scale),
              style = MaterialTheme.typography.labelMedium,
              color = RtssOrange,
            )
          }
          Slider(
            value = config.globalStyle.scale,
            onValueChange = { s -> viewModel.updateGlobalStyle { it.copy(scale = s) } },
            valueRange = 0.6f..1.8f,
            colors = SliderDefaults.colors(thumbColor = RtssOrange, activeTrackColor = RtssOrange),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Overlay Opacity", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(
              text = "${(config.globalStyle.overlayOpacity * 100).toInt()}%",
              style = MaterialTheme.typography.labelMedium,
              color = TelemetryCyan,
            )
          }
          Slider(
            value = config.globalStyle.overlayOpacity,
            onValueChange = { a -> viewModel.updateGlobalStyle { it.copy(overlayOpacity = a) } },
            valueRange = 0.2f..1.0f,
            colors =
              SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan),
          )
        }
      }
    }

    // 4. Active Preset Switcher Strip
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, CarbonBorder, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Layers,
                contentDescription = null,
                tint = TelemetryCyan,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "QUICK PRESETS",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
            }
            Text(
              text = "Manage All",
              style = MaterialTheme.typography.labelLarge,
              color = RtssOrange,
              modifier = Modifier.clickable { onNavigateToTemplates() }.padding(4.dp),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            presets.forEach { preset ->
              val selected = preset.id == activePresetId
              FilterChip(
                selected = selected,
                onClick = { viewModel.switchPreset(preset) },
                label = { Text(preset.name) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RtssOrange.copy(alpha = 0.2f),
                    selectedLabelColor = RtssOrange,
                  ),
              )
            }
          }
        }
      }
    }

    // 5. Quick Dummy Telemetry Values Card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, CarbonBorder, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "ACTIVE DUMMY METRICS (${config.elements.count { it.visible }}/${config.elements.size})",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
            OutlinedButton(
              onClick = onNavigateToEditor,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              modifier = Modifier.height(36.dp).testTag("home_edit_metrics_btn"),
            ) {
              Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                tint = RtssOrange,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Edit All", color = RtssOrange, style = MaterialTheme.typography.labelLarge)
            }
          }

          val topStats = config.elements.filter { it.visible }.sortedBy { it.order }.take(6)
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            topStats.forEach { stat ->
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CarbonElevated)
                    .clickable {
                      viewModel.selectElement(stat.id)
                      onNavigateToEditor()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stat.label,
                  style = MaterialTheme.typography.labelMedium,
                  color = RtssOrange,
                )
                Text(
                  text = runtimeState.liveDisplayValues[stat.id] ?: stat.value,
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White,
                )
              }
            }
          }
        }
      }
    }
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
      liveDisplayValues = runtimeState.liveDisplayValues,
    )
  }
}
