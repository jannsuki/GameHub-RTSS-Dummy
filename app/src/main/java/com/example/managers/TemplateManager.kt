package com.example.managers

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.DefaultOverlayData
import com.example.model.OverlayConfig
import com.example.model.OverlayPreset
import com.example.model.TemplatePackageManifest
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class PresetCollection(val presets: List<OverlayPreset> = emptyList())

class TemplateManager(private val context: Context, private val fontManager: FontManager) {

  private val presetsDir: File = File(context.filesDir, "presets").apply { mkdirs() }
  private val presetsFile: File = File(presetsDir, "presets.json")
  private val exportsCacheDir: File = File(context.cacheDir, "exports").apply { mkdirs() }

  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val collectionAdapter = moshi.adapter(PresetCollection::class.java)
  private val manifestAdapter = moshi.adapter(TemplatePackageManifest::class.java).indent("  ")
  private val configAdapter = moshi.adapter(OverlayConfig::class.java).indent("  ")

  private val _presets = MutableStateFlow<List<OverlayPreset>>(emptyList())
  val presets: StateFlow<List<OverlayPreset>> = _presets.asStateFlow()

  suspend fun initialize(): List<OverlayPreset> =
    withContext(Dispatchers.IO) {
      val loaded = readPresetsSync()
      val finalPresets =
        if (loaded.isEmpty()) {
          val starters = DefaultOverlayData.starterPresets()
          writePresetsSync(starters)
          starters
        } else {
          loaded
        }
      _presets.value = finalPresets
      finalPresets
    }

  private fun readPresetsSync(): List<OverlayPreset> {
    if (!presetsFile.exists()) return emptyList()
    return runCatching {
        collectionAdapter.fromJson(presetsFile.readText())?.presets?.map { preset ->
          preset.copy(config = DefaultOverlayData.migrateConfigToLiveSchema(preset.config))
        } ?: emptyList()
      }
      .getOrDefault(emptyList())
  }

  private fun writePresetsSync(list: List<OverlayPreset>) {
    val tmp = File(presetsDir, "presets.json.tmp")
    tmp.writeText(collectionAdapter.toJson(PresetCollection(list)))
    tmp.renameTo(presetsFile)
    _presets.value = list
  }

  suspend fun saveAsNewPreset(
    name: String,
    description: String,
    config: OverlayConfig,
  ): OverlayPreset =
    withContext(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val cleanName = name.trim().ifEmpty { "Custom Preset" }
      val newPreset =
        OverlayPreset(
          id = "preset_${UUID.randomUUID().toString().take(8)}",
          name = cleanName,
          description = description.trim(),
          createdAtMillis = now,
          updatedAtMillis = now,
          config = config.copy(name = cleanName),
        )
      val updated = _presets.value + newPreset
      writePresetsSync(updated)
      newPreset
    }

  suspend fun updatePresetConfig(presetId: String, config: OverlayConfig) =
    withContext(Dispatchers.IO) {
      val updated =
        _presets.value.map { preset ->
          if (preset.id == presetId) {
            preset.copy(
              updatedAtMillis = System.currentTimeMillis(),
              config = config.copy(name = preset.name),
            )
          } else {
            preset
          }
        }
      writePresetsSync(updated)
    }

  suspend fun renamePreset(presetId: String, newName: String) =
    withContext(Dispatchers.IO) {
      val trimmed = newName.trim()
      if (trimmed.isEmpty()) return@withContext
      val updated =
        _presets.value.map { preset ->
          if (preset.id == presetId) {
            preset.copy(
              name = trimmed,
              updatedAtMillis = System.currentTimeMillis(),
              config = preset.config.copy(name = trimmed),
            )
          } else {
            preset
          }
        }
      writePresetsSync(updated)
    }

  suspend fun duplicatePreset(presetId: String): OverlayPreset? =
    withContext(Dispatchers.IO) {
      val original = _presets.value.find { it.id == presetId } ?: return@withContext null
      val now = System.currentTimeMillis()
      val copyName = "${original.name} (Copy)"
      val duplicate =
        original.copy(
          id = "preset_${UUID.randomUUID().toString().take(8)}",
          name = copyName,
          createdAtMillis = now,
          updatedAtMillis = now,
          config = original.config.copy(id = UUID.randomUUID().toString(), name = copyName),
        )
      writePresetsSync(_presets.value + duplicate)
      duplicate
    }

  suspend fun deletePreset(presetId: String): List<OverlayPreset> =
    withContext(Dispatchers.IO) {
      val remaining = _presets.value.filterNot { it.id == presetId }
      val finalPresets = remaining.ifEmpty { DefaultOverlayData.starterPresets() }
      writePresetsSync(finalPresets)
      finalPresets
    }

  suspend fun restoreStarterPresets(): List<OverlayPreset> =
    withContext(Dispatchers.IO) {
      val starters = DefaultOverlayData.starterPresets()
      val existingIds = _presets.value.map { it.id }.toSet()
      val merged = _presets.value + starters.filterNot { it.id in existingIds }
      writePresetsSync(merged)
      merged
    }

  suspend fun exportJsonToUri(uri: Uri, presetName: String, config: OverlayConfig): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val manifest =
          TemplatePackageManifest(
            presetName = presetName,
            description = "GameHub RTSS JSON Template",
            config = config,
          )
        val json = manifestAdapter.toJson(manifest)
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(json.toByteArray(Charsets.UTF_8))
        } ?: error("Could not open destination URI for writing.")
      }
    }

  suspend fun exportZipToUri(uri: Uri, presetName: String, config: OverlayConfig): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val zipBytes = buildZipPackageBytes(presetName, config)
        context.contentResolver.openOutputStream(uri)?.use { out -> out.write(zipBytes) }
          ?: error("Could not open destination URI for writing.")
      }
    }

  suspend fun createShareableExportFile(
    presetName: String,
    config: OverlayConfig,
    asZip: Boolean,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val safeName =
          presetName.replace(Regex("[^A-Za-z0-9_-]"), "_").lowercase().ifEmpty { "rtss_template" }
        val file =
          File(exportsCacheDir, if (asZip) "${safeName}.zip" else "${safeName}.json")
        if (asZip) {
          file.writeBytes(buildZipPackageBytes(presetName, config))
        } else {
          val manifest =
            TemplatePackageManifest(
              presetName = presetName,
              description = "GameHub RTSS JSON Template",
              config = config,
            )
          file.writeText(manifestAdapter.toJson(manifest))
        }
        file
      }
    }

  private fun buildZipPackageBytes(presetName: String, config: OverlayConfig): ByteArray {
    val fontIds = buildSet {
      add(config.globalStyle.fontId)
      config.elements.mapNotNull { it.fontId }.forEach { add(it) }
    }
    val customFontEntries =
      fontIds.mapNotNull { id ->
        val file = fontManager.getCustomFontFile(id)
        val info = fontManager.getFontInfo(id)
        if (file != null && info != null) Triple(id, info.fileName, file) else null
      }

    val manifest =
      TemplatePackageManifest(
        presetName = presetName,
        description = "GameHub RTSS ZIP Template Package",
        embeddedFontFileNames = customFontEntries.map { it.second },
        config = config,
      )

    val baos = ByteArrayOutputStream()
    ZipOutputStream(baos).use { zos ->
      zos.putNextEntry(ZipEntry("template.json"))
      zos.write(manifestAdapter.toJson(manifest).toByteArray(Charsets.UTF_8))
      zos.closeEntry()

      customFontEntries.forEach { (_, fileName, fontFile) ->
        zos.putNextEntry(ZipEntry("fonts/$fileName"))
        zos.write(fontFile.readBytes())
        zos.closeEntry()
      }
    }
    return baos.toByteArray()
  }

  suspend fun importTemplateFromUri(uri: Uri): Result<OverlayPreset> =
    withContext(Dispatchers.IO) {
      runCatching {
        val displayName = queryDisplayName(uri) ?: "imported_template"
        val bytes =
          context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to read selected template file.")
        require(bytes.isNotEmpty()) { "Selected file is empty." }

        val isZip =
          displayName.lowercase().endsWith(".zip") ||
            (bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte())

        if (isZip) {
          importZipBytes(bytes, displayName)
        } else {
          importJsonString(bytes.toString(Charsets.UTF_8), displayName)
        }
      }
    }

  private suspend fun importZipBytes(bytes: ByteArray, fileName: String): OverlayPreset {
    var templateJson: String? = null
    val fontEntries = mutableListOf<Pair<String, ByteArray>>()

    ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        if (!entry.isDirectory) {
          val entryBytes = zis.readBytes()
          val lower = entry.name.lowercase()
          when {
            lower == "template.json" || lower.endsWith(".json") && templateJson == null -> {
              templateJson = entryBytes.toString(Charsets.UTF_8)
            }
            lower.endsWith(".ttf") || lower.endsWith(".otf") -> {
              fontEntries.add(entry.name.substringAfterLast('/') to entryBytes)
            }
          }
        }
        zis.closeEntry()
        entry = zis.nextEntry
      }
    }

    val rawJson = templateJson ?: error("ZIP package does not contain a template.json file.")
    val importedFontMap = mutableMapOf<String, String>() // oldFileName -> newFontId

    for ((fontFileName, fontBytes) in fontEntries) {
      val possibleOldId =
        if (fontFileName.startsWith("custom_")) {
          fontFileName.substringBefore("_", "").let { prefix ->
            val parts = fontFileName.split("_")
            if (parts.size >= 2) "${parts[0]}_${parts[1]}" else null
          }
        } else null
      val imported =
        fontManager.importFontFromBytes(fontFileName, fontBytes, preferredId = possibleOldId)
      imported.getOrNull()?.let { info ->
        importedFontMap[fontFileName] = info.id
        if (possibleOldId != null) importedFontMap[possibleOldId] = info.id
      }
    }

    val preset = parseJsonToPreset(rawJson, fileName)
    // Remap any font references if needed
    val remappedGlobalFont =
      importedFontMap[preset.config.globalStyle.fontId] ?: preset.config.globalStyle.fontId
    val remappedConfig =
      preset.config.copy(
        globalStyle = preset.config.globalStyle.copy(fontId = remappedGlobalFont),
        elements =
          preset.config.elements.map { el ->
            val mappedElFont = el.fontId?.let { importedFontMap[it] ?: it }
            el.copy(fontId = mappedElFont)
          },
      )

    return saveAsNewPreset(
      name = preset.name,
      description =
        preset.description.ifEmpty {
          "Imported ZIP package (${fontEntries.size} font${if (fontEntries.size == 1) "" else "s"})"
        },
      config = remappedConfig,
    )
  }

  private suspend fun importJsonString(json: String, fileName: String): OverlayPreset {
    val parsed = parseJsonToPreset(json, fileName)
    return saveAsNewPreset(
      name = parsed.name,
      description = parsed.description.ifEmpty { "Imported JSON template" },
      config = parsed.config,
    )
  }

  private fun parseJsonToPreset(json: String, fileName: String): OverlayPreset {
    val manifest = runCatching { manifestAdapter.fromJson(json) }.getOrNull()
    if (manifest != null) {
      return OverlayPreset(
        name = manifest.presetName.ifBlank { fileName.substringBeforeLast('.') },
        description = manifest.description,
        config = manifest.config,
      )
    }
    val rawConfig =
      runCatching { configAdapter.fromJson(json) }.getOrNull()
        ?: error("Invalid template JSON format.")
    return OverlayPreset(
      name = rawConfig.name.ifBlank { fileName.substringBeforeLast('.') },
      description = "Imported overlay config",
      config = rawConfig,
    )
  }

  private fun queryDisplayName(uri: Uri): String? {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
      ?.use { cursor ->
        if (cursor.moveToFirst()) {
          val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (index >= 0) return cursor.getString(index)
        }
      }
    return uri.lastPathSegment?.substringAfterLast('/')
  }
}
