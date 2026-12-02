package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DashboardSection
import com.example.data.model.OperatorSettings
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.operatorDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "operator_preferences")

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val CALLSIGN = stringPreferencesKey("operator_callsign")
    val GRID_SQUARE = stringPreferencesKey("operator_grid_square")
    val TIMEZONE_ID = stringPreferencesKey("operator_timezone")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DASHBOARD_SECTIONS = stringPreferencesKey("dashboard_sections")
  }

  val settingsFlow: Flow<OperatorSettings> =
    context.operatorDataStore.data.map { prefs ->
      val callsign = prefs[Keys.CALLSIGN]?.takeIf { it.isNotBlank() } ?: "KC8UOK"
      val grid = prefs[Keys.GRID_SQUARE]?.takeIf { it.isNotBlank() } ?: "DM26KA"
      val tz = prefs[Keys.TIMEZONE_ID]?.takeIf { it.isNotBlank() } ?: "America/Los_Angeles"
      val theme =
        prefs[Keys.THEME_MODE]?.let { raw ->
          ThemeMode.entries.firstOrNull { it.name == raw }
        } ?: ThemeMode.SYSTEM

      val sectionsRaw = prefs[Keys.DASHBOARD_SECTIONS]
      val sections =
        if (sectionsRaw == null) {
          DashboardSection.entries
        } else {
          sectionsRaw
            .split(",")
            .mapNotNull { key -> DashboardSection.entries.firstOrNull { it.key == key } }
            .distinct()
        }

      OperatorSettings(
        callsign = callsign,
        gridSquare = grid,
        timezoneId = tz,
        themeMode = theme,
        visibleSections = sections,
      )
    }

  suspend fun updateCallsign(callsign: String) {
    val normalized = callsign.uppercase().trim().ifBlank { "KC8UOK" }
    context.operatorDataStore.edit { it[Keys.CALLSIGN] = normalized }
  }

  suspend fun updateGridSquare(grid: String) {
    val normalized = grid.uppercase().trim().ifBlank { "DM26KA" }
    context.operatorDataStore.edit { it[Keys.GRID_SQUARE] = normalized }
  }

  suspend fun updateTimezone(timezoneId: String) {
    val normalized = timezoneId.trim().ifBlank { "America/Los_Angeles" }
    context.operatorDataStore.edit { it[Keys.TIMEZONE_ID] = normalized }
  }

  suspend fun updateThemeMode(themeMode: ThemeMode) {
    context.operatorDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
  }

  suspend fun updateDashboardSections(sections: List<DashboardSection>) {
    context.operatorDataStore.edit {
      it[Keys.DASHBOARD_SECTIONS] = sections.joinToString(",") { s -> s.key }
    }
  }
}
