package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.model.AppSettings
import com.example.model.OverlayPreset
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun TemplatesScreen(
  viewModel: GameHubViewModel,
  presets: List<OverlayPreset>,
  activePresetId: String?,
  settings: AppSettings,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var showSaveAsDialog by remember { mutableStateOf(false) }
  var renameTarget by remember { mutableStateOf<OverlayPreset?>(null) }
  var deleteTarget by remember { mutableStateOf<OverlayPreset?>(null) }
  var pendingExportTarget by remember { mutableStateOf<OverlayPreset?>(null) }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        viewModel.importTemplate(uri)
      }
    }

  val exportJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        viewModel.exportPresetJson(uri, pendingExportTarget)
      }
      pendingExportTarget = null
    }

  val exportZipLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
      if (uri != null) {
        viewModel.exportPresetZip(uri, pendingExportTarget)
      }
      pendingExportTarget = null
    }

  fun shareTemplate(preset: OverlayPreset?, asZip: Boolean) {
    scope.launch {
      viewModel
        .createShareFile(preset, asZip)
        .onSuccess { file ->
          val authority = "${context.packageName}.fileprovider"
          val uri = FileProvider.getUriForFile(context, authority, file)
          val mime = if (asZip) "application/zip" else "application/json"
          val intent =
            Intent(Intent.ACTION_SEND).apply {
              type = mime
              putExtra(Intent.EXTRA_STREAM, uri)
              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
          context.startActivity(Intent.createChooser(intent, "Share RTSS Template"))
        }
        .onFailure { viewModel.showToast(it.message ?: "Failed to prepare share file") }
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Header & Import/Export Actions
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
          Text(
            text = "TEMPLATES & PRESETS",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text =
              "Save multiple HUD presets or share JSON templates and full ZIP packages (with bundled custom .ttf/.otf fonts).",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { showSaveAsDialog = true },
              modifier = Modifier.weight(1f).height(46.dp).testTag("save_new_preset_btn"),
              colors = ButtonDefaults.buttonColors(containerColor = RtssOrange),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save New", color = Color.Black, style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
              onClick = {
                importLauncher.launch(
                  arrayOf("application/json", "application/zip", "application/octet-stream", "*/*")
                )
              },
              modifier = Modifier.weight(1f).height(46.dp).testTag("import_template_btn"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(Icons.Default.FileUpload, contentDescription = null, tint = TelemetryCyan)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Import", color = TelemetryCyan)
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                pendingExportTarget = null
                exportJsonLauncher.launch("gamehub_rtss_template.json")
              },
              modifier = Modifier.weight(1f).height(42.dp).testTag("export_active_json_btn"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(
                Icons.Default.FileDownload,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Export JSON", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }

            OutlinedButton(
              onClick = {
                pendingExportTarget = null
                exportZipLauncher.launch("gamehub_rtss_package.zip")
              },
              modifier = Modifier.weight(1f).height(42.dp).testTag("export_active_zip_btn"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(
                Icons.Default.FolderZip,
                contentDescription = null,
                tint = RtssOrange,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Export ZIP", style = MaterialTheme.typography.labelMedium, color = RtssOrange)
            }
          }
        }
      }
    }

    // Presets List
    items(presets, key = { it.id }) { preset ->
      val isActive = preset.id == activePresetId
      val dateFormatted = remember(preset.updatedAtMillis) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(preset.updatedAtMillis))
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(
              width = if (isActive) 1.5.dp else 1.dp,
              color = if (isActive) RtssOrange else CarbonBorder,
              shape = RoundedCornerShape(14.dp),
            )
            .clickable { viewModel.switchPreset(preset) },
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = preset.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                )
                if (isActive) {
                  Spacer(modifier = Modifier.width(8.dp))
                  Surface(
                    color = TelemetryGreen.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = TelemetryGreen,
                        modifier = Modifier.size(12.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = "ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryGreen,
                      )
                    }
                  }
                }
              }
              if (preset.description.isNotBlank()) {
                Text(
                  text = preset.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary,
                )
              }
              Text(
                text =
                  "${preset.config.elements.count { it.visible }} visible stats • ${if (preset.config.freeformLayout) "Freeform" else "Classic RTSS"} • Updated $dateFormatted",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
              )
            }
          }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(CarbonElevated, RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(onClick = { viewModel.switchPreset(preset) }) {
              Text(
                text = if (isActive) "Active" else "Load",
                color = if (isActive) TelemetryGreen else RtssOrange,
              )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = { renameTarget = preset }) {
                Icon(
                  imageVector = Icons.Default.DriveFileRenameOutline,
                  contentDescription = "Rename preset",
                  tint = Color.White,
                  modifier = Modifier.size(19.dp),
                )
              }
              IconButton(onClick = { viewModel.duplicatePreset(preset.id) }) {
                Icon(
                  imageVector = Icons.Default.ContentCopy,
                  contentDescription = "Duplicate preset",
                  tint = TelemetryCyan,
                  modifier = Modifier.size(19.dp),
                )
              }
              IconButton(
                onClick = {
                  pendingExportTarget = preset
                  val safe = preset.name.replace(Regex("[^A-Za-z0-9_-]"), "_").lowercase()
                  exportZipLauncher.launch("${safe}.zip")
                }
              ) {
                Icon(
                  imageVector = Icons.Default.FolderZip,
                  contentDescription = "Export ZIP package",
                  tint = RtssOrange,
                  modifier = Modifier.size(19.dp),
                )
              }
              IconButton(onClick = { shareTemplate(preset, asZip = true) }) {
                Icon(
                  imageVector = Icons.Default.Share,
                  contentDescription = "Share template package",
                  tint = Color.White,
                  modifier = Modifier.size(19.dp),
                )
              }
              IconButton(
                onClick = {
                  if (settings.confirmBeforeDelete) {
                    deleteTarget = preset
                  } else {
                    viewModel.deletePreset(preset.id)
                  }
                }
              ) {
                Icon(
                  imageVector = Icons.Default.Delete,
                  contentDescription = "Delete preset",
                  tint = TelemetryRed,
                  modifier = Modifier.size(19.dp),
                )
              }
            }
          }
        }
      }
    }

    item {
      OutlinedButton(
        onClick = { viewModel.restoreStarterPresets() },
        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("restore_starters_btn"),
        shape = RoundedCornerShape(10.dp),
      ) {
        Icon(Icons.Default.Restore, contentDescription = null, tint = TextSecondary)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Restore Built-in Starter Presets", color = TextSecondary)
      }
    }
  }

  if (showSaveAsDialog) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showSaveAsDialog = false },
      containerColor = CarbonSurface,
      title = { Text("Save Current Overlay as Preset", color = Color.White) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Preset Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("preset_name_input"),
          )
          OutlinedTextField(
            value = desc,
            onValueChange = { desc = it },
            label = { Text("Description (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.saveCurrentAsNewPreset(name, desc)
            showSaveAsDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = RtssOrange),
        ) {
          Text("Save", color = Color.Black)
        }
      },
      dismissButton = {
        TextButton(onClick = { showSaveAsDialog = false }) { Text("Cancel", color = TextSecondary) }
      },
    )
  }

  renameTarget?.let { target ->
    var newName by remember(target.id) { mutableStateOf(target.name) }
    AlertDialog(
      onDismissRequest = { renameTarget = null },
      containerColor = CarbonSurface,
      title = { Text("Rename Preset", color = Color.White) },
      text = {
        OutlinedTextField(
          value = newName,
          onValueChange = { newName = it },
          label = { Text("Preset Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.renamePreset(target.id, newName)
            renameTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = RtssOrange),
        ) {
          Text("Rename", color = Color.Black)
        }
      },
      dismissButton = {
        TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = TextSecondary) }
      },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      containerColor = CarbonSurface,
      title = { Text("Delete Preset?", color = Color.White) },
      text = { Text("Delete \"${target.name}\"? This cannot be undone.", color = TextSecondary) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deletePreset(target.id)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = TelemetryRed),
        ) {
          Text("Delete", color = Color.White)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = TextSecondary) }
      },
    )
  }
}
