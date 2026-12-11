package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.model.AppSettings
import com.example.model.LiveIntensity
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.RtssOrange
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.TelemetryRed
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameHubViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  viewModel: GameHubViewModel,
  settings: AppSettings,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
  var hasNotificationPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    )
  }

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotificationPermission = granted
    }

  LifecycleResumeEffect(Unit) {
    hasOverlayPermission = Settings.canDrawOverlays(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      hasNotificationPermission =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
    }
    onPauseOrDispose {}
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Dummy Live Mode Animation & Intensity Card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(16.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(1.dp, RtssOrange.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Speed, contentDescription = null, tint = RtssOrange)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "DUMMY LIVE MODE",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
          }

          SettingToggleRow(
            title = "Live Animation",
            subtitle = "Animate dummy metrics realistically every 500ms without restarting overlay.",
            checked = settings.liveAnimationEnabled,
            onCheckedChange = { enabled ->
              viewModel.updateAppSettings { it.copy(liveAnimationEnabled = enabled) }
            },
            switchTestTag = "settings_live_animation_toggle",
          )

          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Intensity", style = MaterialTheme.typography.bodyLarge, color = Color.White)
              Text(
                text = "${settings.liveIntensity.label} (×${settings.liveIntensity.multiplier})",
                style = MaterialTheme.typography.labelMedium,
                color = if (settings.liveAnimationEnabled) TelemetryCyan else TextSecondary,
              )
            }
            Text(
              text = "Multiplies each metric's ±variation (Calm ×0.5 / Normal ×1.0 / Aggressive ×2.0).",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )

            Slider(
              value = settings.liveIntensity.stepIndex.toFloat(),
              onValueChange = { raw ->
                val picked = LiveIntensity.fromStepIndex(raw.roundToInt())
                if (picked != settings.liveIntensity) {
                  viewModel.updateAppSettings { it.copy(liveIntensity = picked) }
                }
              },
              valueRange = 0f..2f,
              steps = 1,
              enabled = settings.liveAnimationEnabled,
              modifier = Modifier.testTag("settings_live_intensity_slider"),
              colors =
                SliderDefaults.colors(
                  thumbColor = RtssOrange,
                  activeTrackColor = RtssOrange,
                ),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              LiveIntensity.entries.forEach { level ->
                val selected = settings.liveIntensity == level
                Text(
                  text = "${level.label} (×${level.multiplier})",
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    when {
                      !settings.liveAnimationEnabled -> TextSecondary.copy(alpha = 0.5f)
                      selected -> RtssOrange
                      else -> TextSecondary
                    },
                  modifier =
                    Modifier.clickable(enabled = settings.liveAnimationEnabled) {
                        viewModel.updateAppSettings { it.copy(liveIntensity = level) }
                      }
                      .padding(horizontal = 4.dp, vertical = 4.dp)
                      .testTag("intensity_${level.name.lowercase()}"),
                )
              }
            }
          }
        }
      }
    }

    // Permissions Card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, CarbonBorder, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Security, contentDescription = null, tint = RtssOrange)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "ANDROID PERMISSIONS",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Display Over Other Apps", style = MaterialTheme.typography.bodyLarge, color = Color.White)
              Text(
                text = if (hasOverlayPermission) "Granted (SYSTEM_ALERT_WINDOW)" else "Required for floating overlay",
                style = MaterialTheme.typography.bodySmall,
                color = if (hasOverlayPermission) TelemetryGreen else TelemetryRed,
              )
            }
            Button(
              onClick = {
                val intent =
                  Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                  )
                context.startActivity(intent)
              },
              colors = ButtonDefaults.buttonColors(containerColor = RtssOrange),
              modifier = Modifier.testTag("settings_overlay_permission_btn"),
            ) {
              Text(if (hasOverlayPermission) "Configure" else "Grant", color = Color.Black)
            }
          }

          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Overlay Controls Notification", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                Text(
                  text = if (hasNotificationPermission) "Granted (Quick Hide/Lock/Stop)" else "Allows quick controls in notification shade",
                  style = MaterialTheme.typography.bodySmall,
                  color = if (hasNotificationPermission) TelemetryGreen else TextSecondary,
                )
              }
              if (!hasNotificationPermission) {
                Button(
                  onClick = {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = TelemetryCyan),
                ) {
                  Icon(Icons.Default.Notifications, contentDescription = null, tint = Color.Black)
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Allow", color = Color.Black)
                }
              }
            }
          }
        }
      }
    }

    // Floating Overlay Behavior Card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, CarbonBorder, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Layers, contentDescription = null, tint = TelemetryCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "FLOATING OVERLAY BEHAVIOR",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
          }

          SettingToggleRow(
            title = "Touch-Through When Locked",
            subtitle = "Passes 100% of touches straight to games when HUD position is locked.",
            checked = settings.defaultTouchThrough,
            onCheckedChange = { v ->
              viewModel.updateAppSettings { it.copy(defaultTouchThrough = v) }
            },
          )

          SettingToggleRow(
            title = "Start Overlay Locked",
            subtitle = "Automatically lock HUD position immediately on launch.",
            checked = settings.startLocked,
            onCheckedChange = { v -> viewModel.updateAppSettings { it.copy(startLocked = v) } },
          )

          SettingToggleRow(
            title = "Show Game Backdrop in Preview",
            subtitle = "Render a dark futuristic game scene behind Live Preview.",
            checked = settings.showPreviewBackdrop,
            onCheckedChange = { v ->
              viewModel.updateAppSettings { it.copy(showPreviewBackdrop = v) }
            },
          )

          SettingToggleRow(
            title = "Snap-to-Grid in Visual Editor",
            subtitle = "Align dragged elements to a clean coordinate grid.",
            checked = settings.snapToGridInEditor,
            onCheckedChange = { v ->
              viewModel.updateAppSettings { it.copy(snapToGridInEditor = v) }
            },
          )

          if (settings.snapToGridInEditor) {
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("Editor Grid Step", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text("${settings.gridSizeDp.toInt()} dp", style = MaterialTheme.typography.labelMedium, color = RtssOrange)
              }
              Slider(
                value = settings.gridSizeDp,
                onValueChange = { g -> viewModel.updateAppSettings { it.copy(gridSizeDp = g) } },
                valueRange = 2f..16f,
                colors = SliderDefaults.colors(thumbColor = RtssOrange, activeTrackColor = RtssOrange),
              )
            }
          }

          SettingToggleRow(
            title = "Confirm Preset Deletion",
            subtitle = "Show confirmation dialog before deleting saved templates.",
            checked = settings.confirmBeforeDelete,
            onCheckedChange = { v ->
              viewModel.updateAppSettings { it.copy(confirmBeforeDelete = v) }
            },
          )
        }
      }
    }

    // About / Dummy Telemetry Disclaimer Card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, CarbonBorder, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Info, contentDescription = null, tint = RtssOrange)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "GAMEHUB RTSS • VERSION 1.0",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
          }
          Text(
            text =
              "Dummy Live Mode animates user-configured base and variation values locally via smoothed random walk and correlated metrics. No root access, ADB, or kernel hardware polling is used.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "All base values, variations, fonts, and templates are persisted locally via DataStore.",
            style = MaterialTheme.typography.labelSmall,
            color = TelemetryCyan,
          )
        }
      }
    }
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  switchTestTag: String? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.bodyLarge, color = Color.White)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.Black,
          checkedTrackColor = RtssOrange,
          uncheckedTrackColor = CarbonElevated,
        ),
    )
  }
}
