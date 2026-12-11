package com.example.managers

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import com.example.model.CustomFontInfo
import com.example.model.GlobalOverlayStyle
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.InterFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RobotoMonoFamily
import com.example.ui.theme.ShareTechMonoFamily
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class CustomFontRegistry(val fonts: List<CustomFontInfo> = emptyList())

class FontManager(private val context: Context) {

  private val fontsDir: File = File(context.filesDir, "custom_fonts").apply { mkdirs() }
  private val registryFile: File = File(fontsDir, "fonts_registry.json")

  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val registryAdapter = moshi.adapter(CustomFontRegistry::class.java)

  private val fontFamilyCache = mutableMapOf<String, FontFamily>()

  private val builtInFonts: List<CustomFontInfo> =
    listOf(
      CustomFontInfo(
        id = GlobalOverlayStyle.BUILTIN_FONT_JETBRAINS_MONO,
        displayName = "JetBrains Mono",
        fileName = "jetbrains_mono.ttf",
        isBuiltIn = true,
        format = "TTF",
      ),
      CustomFontInfo(
        id = GlobalOverlayStyle.BUILTIN_FONT_ROBOTO_MONO,
        displayName = "Roboto Mono",
        fileName = "roboto_mono.ttf",
        isBuiltIn = true,
        format = "TTF",
      ),
      CustomFontInfo(
        id = GlobalOverlayStyle.BUILTIN_FONT_SHARE_TECH_MONO,
        displayName = "Share Tech Mono",
        fileName = "share_tech_mono.ttf",
        isBuiltIn = true,
        format = "TTF",
      ),
      CustomFontInfo(
        id = GlobalOverlayStyle.BUILTIN_FONT_CHAKRA_PETCH,
        displayName = "Chakra Petch",
        fileName = "chakra_petch.ttf",
        isBuiltIn = true,
        format = "TTF",
      ),
      CustomFontInfo(
        id = GlobalOverlayStyle.BUILTIN_FONT_INTER,
        displayName = "Inter UI",
        fileName = "inter.ttf",
        isBuiltIn = true,
        format = "TTF",
      ),
    )

  private val _fonts = MutableStateFlow<List<CustomFontInfo>>(loadAllFontsSync())
  val fonts: StateFlow<List<CustomFontInfo>> = _fonts.asStateFlow()

  private fun loadAllFontsSync(): List<CustomFontInfo> {
    val custom = readCustomRegistrySync().filter { File(fontsDir, it.fileName).exists() }
    return builtInFonts + custom
  }

  private fun readCustomRegistrySync(): List<CustomFontInfo> {
    if (!registryFile.exists()) return emptyList()
    return runCatching {
        registryAdapter.fromJson(registryFile.readText())?.fonts ?: emptyList()
      }
      .getOrDefault(emptyList())
  }

  private fun saveCustomRegistrySync(customFonts: List<CustomFontInfo>) {
    registryFile.writeText(registryAdapter.toJson(CustomFontRegistry(customFonts)))
    _fonts.value = builtInFonts + customFonts
  }

  fun refresh() {
    _fonts.value = loadAllFontsSync()
  }

  fun getFontInfo(fontId: String): CustomFontInfo? = _fonts.value.find { it.id == fontId }

  fun getFontFamily(fontId: String?): FontFamily {
    if (fontId == null) return JetBrainsMonoFamily
    return when (fontId) {
      GlobalOverlayStyle.BUILTIN_FONT_JETBRAINS_MONO -> JetBrainsMonoFamily
      GlobalOverlayStyle.BUILTIN_FONT_ROBOTO_MONO -> RobotoMonoFamily
      GlobalOverlayStyle.BUILTIN_FONT_SHARE_TECH_MONO -> ShareTechMonoFamily
      GlobalOverlayStyle.BUILTIN_FONT_CHAKRA_PETCH -> ChakraPetchFamily
      GlobalOverlayStyle.BUILTIN_FONT_INTER -> InterFamily
      else -> {
        fontFamilyCache[fontId]
          ?: run {
            val info = _fonts.value.find { it.id == fontId }
            val file = info?.let { File(fontsDir, it.fileName) }
            if (file != null && file.exists()) {
              val loaded =
                runCatching { FontFamily(Typeface.createFromFile(file)) }
                  .getOrDefault(JetBrainsMonoFamily)
              fontFamilyCache[fontId] = loaded
              loaded
            } else {
              JetBrainsMonoFamily
            }
          }
      }
    }
  }

  fun getCustomFontFile(fontId: String): File? {
    val info = _fonts.value.find { it.id == fontId && !it.isBuiltIn } ?: return null
    val file = File(fontsDir, info.fileName)
    return if (file.exists()) file else null
  }

  suspend fun importFontFromUri(uri: Uri): Result<CustomFontInfo> =
    withContext(Dispatchers.IO) {
      runCatching {
        val originalName = queryDisplayName(uri) ?: "custom_font.ttf"
        val ext = originalName.substringAfterLast('.', "").lowercase()
        require(ext == "ttf" || ext == "otf") {
          "Unsupported font file ($originalName). Please choose a .ttf or .otf file."
        }
        val bytes =
          context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open selected font file.")
        importFontFromBytes(originalName, bytes).getOrThrow()
      }
    }

  suspend fun importFontFromBytes(
    originalName: String,
    bytes: ByteArray,
    preferredId: String? = null,
  ): Result<CustomFontInfo> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(bytes.size >= 12) { "Font file appears empty or corrupted." }
        val ext = originalName.substringAfterLast('.', "ttf").lowercase()
        require(ext == "ttf" || ext == "otf") { "Only .ttf and .otf font formats are supported." }

        val id = preferredId ?: "custom_${UUID.randomUUID().toString().take(8)}"
        val safeBase =
          originalName
            .substringBeforeLast('.')
            .replace(Regex("[^A-Za-z0-9_ -]"), "_")
            .trim()
            .ifEmpty { "Imported Font" }
        val storedFileName = "${id}_${safeBase.replace(' ', '_').lowercase()}.$ext"
        val destFile = File(fontsDir, storedFileName)
        destFile.writeBytes(bytes)

        // Validate that Android can parse this TTF/OTF file
        val typeface =
          runCatching { Typeface.createFromFile(destFile) }.getOrNull()
            ?: run {
              destFile.delete()
              error("Android could not decode \"$originalName\" as a valid $ext font.")
            }

        val info =
          CustomFontInfo(
            id = id,
            displayName = safeBase.replace('_', ' '),
            fileName = storedFileName,
            isBuiltIn = false,
            format = ext.uppercase(),
            importedAtMillis = System.currentTimeMillis(),
            fileSizeBytes = bytes.size.toLong(),
          )

        fontFamilyCache[id] = FontFamily(typeface)
        val existing = readCustomRegistrySync().filterNot { it.id == id }
        saveCustomRegistrySync(existing + info)
        info
      }
    }

  suspend fun deleteCustomFont(fontId: String): Boolean =
    withContext(Dispatchers.IO) {
      val current = readCustomRegistrySync()
      val target = current.find { it.id == fontId } ?: return@withContext false
      File(fontsDir, target.fileName).delete()
      fontFamilyCache.remove(fontId)
      saveCustomRegistrySync(current.filterNot { it.id == fontId })
      true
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
