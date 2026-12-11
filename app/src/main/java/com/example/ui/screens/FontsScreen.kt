package com.example.ui.screens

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CustomFontInfo
import com.example.model.OverlayConfig
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.RtssOrange
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.TelemetryRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameHubViewModel

@Composable
fun FontsScreen(
  viewModel: GameHubViewModel,
  fonts: List<CustomFontInfo>,
  config: OverlayConfig,
  modifier: Modifier = Modifier,
) {
  var previewFontId by remember(config.globalStyle.fontId) {
    mutableStateOf(config.globalStyle.fontId)
  }
  var previewSizeSp by remember { mutableFloatStateOf(14f) }

  val fontPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        viewModel.importFont(uri)
      }
    }

  val previewFontInfo = fonts.find { it.id == previewFontId } ?: fonts.firstOrNull()
  val previewFamily = viewModel.resolveFontFamily(previewFontInfo?.id)

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Import Font Card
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
          Text(
            text = "CUSTOM FONT MANAGER",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text =
              "Import .ttf or .otf fonts from your device storage, preview how telemetry rows render, and apply to your RTSS overlay.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
          Button(
            onClick = {
              fontPickerLauncher.launch(
                arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream", "*/*")
              )
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_font_button"),
            colors = ButtonDefaults.buttonColors(containerColor = RtssOrange),
            shape = RoundedCornerShape(10.dp),
          ) {
            Icon(Icons.Default.FileOpen, contentDescription = null, tint = Color.Black)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Import .TTF / .OTF Font",
              color = Color.Black,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }

    // Interactive Font Preview Card (before applying!)
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(16.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(1.dp, TelemetryCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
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
            Column {
              Text(
                text = "FONT PREVIEW",
                style = MaterialTheme.typography.labelSmall,
                color = TelemetryCyan,
              )
              Text(
                text = previewFontInfo?.displayName ?: "JetBrains Mono",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
            }
            Button(
              onClick = { previewFontInfo?.let { viewModel.applyFontGlobally(it.id) } },
              enabled = previewFontInfo != null && previewFontInfo.id != config.globalStyle.fontId,
              colors = ButtonDefaults.buttonColors(containerColor = RtssOrange),
              modifier = Modifier.testTag("apply_preview_font_btn"),
            ) {
              Text(
                text =
                  if (previewFontInfo?.id == config.globalStyle.fontId) "Applied" else "Apply",
                color = Color.Black,
              )
            }
          }

          // RTSS Sample Box rendered in selected font
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .background(Color(0xFF07090E), RoundedCornerShape(10.dp))
                .border(1.dp, CarbonBorder, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "CPU",
                fontFamily = previewFamily,
                fontSize = previewSizeSp.sp,
                fontWeight = FontWeight.Bold,
                color = RtssOrange,
              )
              Text(
                text = "42%  61°C  3300 MHz",
                fontFamily = previewFamily,
                fontSize = previewSizeSp.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "GPU",
                fontFamily = previewFamily,
                fontSize = previewSizeSp.sp,
                fontWeight = FontWeight.Bold,
                color = TelemetryGreen,
              )
              Text(
                text = "78%  66°C  903 MHz",
                fontFamily = previewFamily,
                fontSize = previewSizeSp.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "VULKAN FPS",
                fontFamily = previewFamily,
                fontSize = previewSizeSp.sp,
                fontWeight = FontWeight.Bold,
                color = TelemetryCyan,
              )
              Text(
                text = "120  (8.3 ms)",
                fontFamily = previewFamily,
                fontSize = previewSizeSp.sp,
                fontWeight = FontWeight.Bold,
                color = RtssOrange,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "0123456789 ABCDEFGHIJKLMNOPQRSTUVWXYZ %°C",
              fontFamily = previewFamily,
              fontSize = (previewSizeSp * 0.85f).sp,
              color = TextSecondary,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Preview Size", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(
              text = "${previewSizeSp.toInt()} sp",
              style = MaterialTheme.typography.labelMedium,
              color = RtssOrange,
            )
          }
          Slider(
            value = previewSizeSp,
            onValueChange = { previewSizeSp = it },
            valueRange = 10f..22f,
            colors = SliderDefaults.colors(thumbColor = RtssOrange, activeTrackColor = RtssOrange),
          )
        }
      }
    }

    // Font Library List
    items(fonts, key = { it.id }) { font ->
      val isApplied = font.id == config.globalStyle.fontId
      val isPreviewing = font.id == previewFontId
      val fontFam = viewModel.resolveFontFamily(font.id)

      Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        shape = RoundedCornerShape(12.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(
              width = if (isPreviewing) 1.5.dp else 1.dp,
              color = if (isPreviewing) TelemetryCyan else CarbonBorder,
              shape = RoundedCornerShape(12.dp),
            )
            .clickable { previewFontId = font.id },
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Default.FontDownload,
              contentDescription = null,
              tint = if (isApplied) RtssOrange else TelemetryCyan,
            )
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = font.displayName,
                  fontFamily = fontFam,
                  fontSize = 16.sp,
                  color = Color.White,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                  color = Color(0xFF232938),
                  shape = RoundedCornerShape(4.dp),
                ) {
                  Text(
                    text = if (font.isBuiltIn) "BUILT-IN" else font.format,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (font.isBuiltIn) TextSecondary else RtssOrange,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
              Text(
                text =
                  if (font.isBuiltIn) font.fileName
                  else "${font.fileName} • ${(font.fileSizeBytes / 1024).coerceAtLeast(1)} KB",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            if (isApplied) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Active overlay font",
                tint = TelemetryGreen,
                modifier = Modifier.padding(end = 6.dp).size(20.dp),
              )
            } else {
              OutlinedButton(
                onClick = {
                  previewFontId = font.id
                  viewModel.applyFontGlobally(font.id)
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp),
              ) {
                Text("Use", style = MaterialTheme.typography.labelSmall, color = RtssOrange)
              }
            }
            if (!font.isBuiltIn) {
              IconButton(onClick = { viewModel.deleteCustomFont(font.id) }) {
                Icon(
                  imageVector = Icons.Default.Delete,
                  contentDescription = "Delete custom font",
                  tint = TelemetryRed,
                  modifier = Modifier.size(19.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
