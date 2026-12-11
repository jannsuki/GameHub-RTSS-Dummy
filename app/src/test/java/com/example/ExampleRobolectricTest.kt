package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.managers.FontManager
import com.example.managers.TemplateManager
import com.example.model.ColorHexUtils
import com.example.model.DefaultOverlayData
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `app name matches GameHub RTSS`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("GameHub RTSS", appName)
  }

  @Test
  fun `default dummy stats include all 15 required metrics`() {
    val elements = DefaultOverlayData.defaultElements()
    assertEquals(15, elements.size)
    val labels = elements.map { it.label }
    assertTrue(labels.contains("CPU"))
    assertTrue(labels.contains("GPU"))
    assertTrue(labels.contains("FPS"))
    assertTrue(labels.contains("Frametime"))
    assertTrue(labels.contains("1% Low"))
    assertTrue(labels.contains("AVG FPS"))
    assertTrue(labels.contains("API"))
  }

  @Test
  fun `template manager initializes presets and exports zip roundtrip`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val fontManager = FontManager(context)
    val templateManager = TemplateManager(context, fontManager)

    val presets = templateManager.initialize()
    assertTrue(presets.size >= 3)

    val first = presets.first()
    val zipFile = templateManager.createShareableExportFile(first.name, first.config, asZip = true).getOrThrow()
    assertTrue(zipFile.exists())
    assertTrue(zipFile.length() > 0L)

    val imported = templateManager.importTemplateFromUri(Uri.fromFile(zipFile)).getOrThrow()
    assertEquals(first.name, imported.name)
    assertEquals(first.config.elements.size, imported.config.elements.size)
  }

  @Test
  fun `color hex parsing handles 6 and 8 digit hex codes`() {
    val c6 = ColorHexUtils.parseColor("#FF6B00")
    val c8 = ColorHexUtils.parseColor("#FFFF7A00")
    assertEquals(1f, c6.alpha, 0.01f)
    assertEquals(1f, c8.alpha, 0.01f)
  }
}
