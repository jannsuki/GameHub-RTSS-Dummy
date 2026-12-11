package com.example.managers

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.DefaultOverlayData
import com.example.model.OverlayConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.settingsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "gamehub_rtss_settings")

class SettingsManager(private val context: Context) {

  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val settingsAdapter = moshi.adapter(AppSettings::class.java)
  private val configAdapter = moshi.adapter(OverlayConfig::class.java)

  private val activeConfigFile: File = File(context.filesDir, "active_overlay_config.json")

  companion object {
    private val KEY_APP_SETTINGS = stringPreferencesKey("app_settings_json")
    private val KEY_ACTIVE_PRESET_ID = stringPreferencesKey("active_preset_id")
    private val KEY_ACTIVE_OVERLAY_CONFIG = stringPreferencesKey("active_overlay_config_json")
  }

  val appSettingsFlow: Flow<AppSettings> =
    context.settingsDataStore.data.map { prefs ->
      val json = prefs[KEY_APP_SETTINGS]
      if (json.isNullOrBlank()) {
        AppSettings()
      } else {
        runCatching { settingsAdapter.fromJson(json) }.getOrNull() ?: AppSettings()
      }
    }

  val activePresetIdFlow: Flow<String?> =
    context.settingsDataStore.data.map { prefs -> prefs[KEY_ACTIVE_PRESET_ID] }

  suspend fun getAppSettings(): AppSettings = appSettingsFlow.first()

  suspend fun saveAppSettings(settings: AppSettings) {
    context.settingsDataStore.edit { prefs ->
      prefs[KEY_APP_SETTINGS] = settingsAdapter.toJson(settings)
    }
  }

  suspend fun getActivePresetId(): String? = activePresetIdFlow.first()

  suspend fun setActivePresetId(presetId: String) {
    context.settingsDataStore.edit { prefs -> prefs[KEY_ACTIVE_PRESET_ID] = presetId }
  }

  suspend fun loadActiveConfig(): OverlayConfig? =
    withContext(Dispatchers.IO) {
      // Primary: DataStore Preferences (persists all base, variation, and live toggles reliably)
      val dsJson = context.settingsDataStore.data.first()[KEY_ACTIVE_OVERLAY_CONFIG]
      val fromDataStore =
        if (!dsJson.isNullOrBlank()) {
          runCatching { configAdapter.fromJson(dsJson) }.getOrNull()
        } else null

      val raw =
        fromDataStore
          ?: if (activeConfigFile.exists()) {
            runCatching { configAdapter.fromJson(activeConfigFile.readText()) }.getOrNull()
          } else {
            null
          }

      raw?.let { DefaultOverlayData.migrateConfigToLiveSchema(it) }
    }

  suspend fun saveActiveConfig(config: OverlayConfig) =
    withContext(Dispatchers.IO) {
      val json = configAdapter.toJson(config)
      context.settingsDataStore.edit { prefs -> prefs[KEY_ACTIVE_OVERLAY_CONFIG] = json }
      val tmpFile = File(context.filesDir, "active_overlay_config.json.tmp")
      tmpFile.writeText(json)
      tmpFile.renameTo(activeConfigFile)
    }
}
