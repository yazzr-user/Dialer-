package com.example.sonicdialer.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.io.IOException

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonic_theme_studio")

class ThemeManager(private val context: Context) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private object Keys {
    val ACTIVE_THEME_JSON = stringPreferencesKey("active_theme_json")
    val PREVIOUS_THEME_JSON = stringPreferencesKey("previous_theme_json")
    val SAVED_THEMES_JSON = stringPreferencesKey("saved_themes_json")
  }

  private val _activeTheme = MutableStateFlow(SonicThemePresets.AMOLED_BLACK)
  val activeTheme: StateFlow<SonicThemeConfig> = _activeTheme.asStateFlow()

  private val _previousTheme = MutableStateFlow<SonicThemeConfig?>(null)
  val previousTheme: StateFlow<SonicThemeConfig?> = _previousTheme.asStateFlow()

  private val _savedThemes = MutableStateFlow<List<SonicThemeConfig>>(emptyList())
  val savedThemes: StateFlow<List<SonicThemeConfig>> = _savedThemes.asStateFlow()

  val builtInThemes: List<SonicThemeConfig> = SonicThemePresets.builtIns

  init {
    scope.launch {
      context.themeDataStore.data
        .catch { e ->
          if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw e
        }
        .collect { prefs ->
          val active = prefs[Keys.ACTIVE_THEME_JSON]?.let {
            ThemeJsonSerializer.fromJson(it).getOrNull()
          } ?: SonicThemePresets.AMOLED_BLACK
          val prev = prefs[Keys.PREVIOUS_THEME_JSON]?.let {
            ThemeJsonSerializer.fromJson(it).getOrNull()
          }
          val saved = prefs[Keys.SAVED_THEMES_JSON]?.let {
            ThemeJsonSerializer.listFromJson(it)
          } ?: emptyList()

          _activeTheme.value = active
          _previousTheme.value = prev
          _savedThemes.value = saved
        }
    }
  }

  fun applyTheme(theme: SonicThemeConfig) {
    val sanitized = SonicThemeConfig.sanitize(theme)
    val old = _activeTheme.value
    _previousTheme.value = old
    _activeTheme.value = sanitized
    scope.launch(Dispatchers.IO) {
      context.themeDataStore.edit { prefs ->
        prefs[Keys.PREVIOUS_THEME_JSON] = ThemeJsonSerializer.toJson(old)
        prefs[Keys.ACTIVE_THEME_JSON] = ThemeJsonSerializer.toJson(sanitized)
      }
    }
  }

  fun rollbackPreviousTheme(): Boolean {
    val prev = _previousTheme.value ?: return false
    val current = _activeTheme.value
    _activeTheme.value = prev
    _previousTheme.value = current
    scope.launch(Dispatchers.IO) {
      context.themeDataStore.edit { prefs ->
        prefs[Keys.ACTIVE_THEME_JSON] = ThemeJsonSerializer.toJson(prev)
        prefs[Keys.PREVIOUS_THEME_JSON] = ThemeJsonSerializer.toJson(current)
      }
    }
    return true
  }

  fun saveCustomTheme(theme: SonicThemeConfig, applyImmediately: Boolean = true): SonicThemeConfig {
    val sanitized = SonicThemeConfig.sanitize(
      theme.copy(isBuiltIn = false)
    )
    // Prevent duplicate entries by ID or normalized name
    val currentSaved = _savedThemes.value.toMutableList()
    val existingIdx = currentSaved.indexOfFirst {
      it.id.equals(sanitized.id, ignoreCase = true) ||
        it.name.equals(sanitized.name, ignoreCase = true)
    }
    val stored = if (existingIdx >= 0) {
      val prev = currentSaved[existingIdx]
      val bumped = sanitized.copy(id = prev.id, version = maxOf(prev.version + 1, sanitized.version))
      currentSaved[existingIdx] = bumped
      bumped
    } else {
      val uniqueId = if (builtInThemes.any { it.id == sanitized.id }) {
        "${sanitized.id}_${System.currentTimeMillis() % 10000}"
      } else {
        sanitized.id
      }
      val entry = sanitized.copy(id = uniqueId)
      currentSaved.add(0, entry)
      entry
    }
    _savedThemes.value = currentSaved
    scope.launch(Dispatchers.IO) {
      context.themeDataStore.edit { prefs ->
        prefs[Keys.SAVED_THEMES_JSON] = ThemeJsonSerializer.listToJson(currentSaved)
      }
    }
    if (applyImmediately) {
      applyTheme(stored)
    }
    return stored
  }

  fun deleteSavedTheme(themeId: String) {
    val next = _savedThemes.value.filterNot { it.id == themeId }
    _savedThemes.value = next
    scope.launch(Dispatchers.IO) {
      context.themeDataStore.edit { prefs ->
        prefs[Keys.SAVED_THEMES_JSON] = ThemeJsonSerializer.listToJson(next)
      }
    }
    if (_activeTheme.value.id == themeId) {
      applyTheme(SonicThemePresets.AMOLED_BLACK)
    }
  }

  fun importThemeJson(json: String, saveToLibrary: Boolean = true): Result<SonicThemeConfig> {
    val parsed = ThemeJsonSerializer.fromJson(json)
    parsed.onSuccess { theme ->
      val prepared = theme.copy(isBuiltIn = false, sourceLabel = theme.sourceLabel.ifBlank { "Imported" })
      if (saveToLibrary) {
        saveCustomTheme(prepared, applyImmediately = true)
      } else {
        applyTheme(prepared)
      }
    }
    return parsed
  }

  fun exportActiveThemeJson(): String = ThemeJsonSerializer.toJson(_activeTheme.value)

  fun resetToDefault() {
    applyTheme(SonicThemePresets.AMOLED_BLACK)
  }
}
