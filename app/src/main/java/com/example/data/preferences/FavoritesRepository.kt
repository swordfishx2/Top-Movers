package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ChangeWindow
import com.example.data.model.ChartTimeframe
import com.example.data.model.IndicatorConfig
import com.example.data.model.IndicatorPlacement
import com.example.data.model.IndicatorType
import com.example.data.model.VolumeFilterMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.favoritesDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "market_favorites",
)

class FavoritesRepository(private val context: Context) {
  private val favoritesKey = stringSetPreferencesKey("starred_symbols")
  private val indicatorsKey = stringPreferencesKey("chart_indicators_v2")
  private val quickTimeframesKey = stringPreferencesKey("quick_access_timeframes_v2")
  private val customTimeframesKey = stringPreferencesKey("custom_timeframes_v1")
  private val changeWindowKey = stringPreferencesKey("selected_change_window_v1")
  private val volumeFilterKey = stringPreferencesKey("selected_volume_filter_v1")

  val selectedChangeWindow: Flow<ChangeWindow> = context.favoritesDataStore.data.map { prefs ->
    val raw = prefs[changeWindowKey]
    ChangeWindow.entries.firstOrNull { it.name == raw } ?: ChangeWindow.H24
  }

  val selectedVolumeFilter: Flow<VolumeFilterMode> = context.favoritesDataStore.data.map { prefs ->
    val raw = prefs[volumeFilterKey]
    VolumeFilterMode.entries.firstOrNull { it.name == raw } ?: VolumeFilterMode.ALL
  }

  val favoriteSymbols: Flow<Set<String>> = context.favoritesDataStore.data.map { prefs ->
    prefs[favoritesKey] ?: emptySet()
  }

  val chartIndicators: Flow<List<IndicatorConfig>> = context.favoritesDataStore.data.map { prefs ->
    val raw = prefs[indicatorsKey]
    if (raw.isNullOrBlank()) IndicatorConfig.defaultIndicators
    else deserializeIndicators(raw)
  }

  val quickAccessTimeframes: Flow<List<ChartTimeframe>> = context.favoritesDataStore.data.map { prefs ->
    val raw = prefs[quickTimeframesKey]
    if (raw.isNullOrBlank()) {
      ChartTimeframe.defaultQuickAccess
    } else {
      val parsed = raw.split(",").mapNotNull { ChartTimeframe.fromApiValue(it.trim()) }
        .distinctBy { it.apiValue }
        .sortedWith(compareBy<ChartTimeframe> { it.secondsPerCandle }.thenBy { it.apiValue })
      parsed.ifEmpty { ChartTimeframe.defaultQuickAccess }
    }
  }

  val customTimeframes: Flow<List<ChartTimeframe>> = context.favoritesDataStore.data.map { prefs ->
    val raw = prefs[customTimeframesKey]
    if (raw.isNullOrBlank()) {
      emptyList()
    } else {
      raw.split(",").mapNotNull { ChartTimeframe.fromApiValue(it.trim()) }
        .distinctBy { it.apiValue }
        .sortedWith(compareBy<ChartTimeframe> { it.secondsPerCandle }.thenBy { it.apiValue })
    }
  }

  suspend fun toggleFavorite(symbol: String) {
    context.favoritesDataStore.edit { prefs ->
      val current = prefs[favoritesKey] ?: emptySet()
      prefs[favoritesKey] = if (symbol in current) current - symbol else current + symbol
    }
  }

  suspend fun saveIndicators(indicators: List<IndicatorConfig>) {
    context.favoritesDataStore.edit { prefs ->
      prefs[indicatorsKey] = serializeIndicators(indicators)
    }
  }

  suspend fun saveQuickAccessTimeframes(timeframes: List<ChartTimeframe>) {
    val clean = timeframes
      .distinctBy { it.apiValue }
      .sortedWith(compareBy<ChartTimeframe> { it.secondsPerCandle }.thenBy { it.apiValue })
      .ifEmpty { ChartTimeframe.defaultQuickAccess }
    context.favoritesDataStore.edit { prefs ->
      prefs[quickTimeframesKey] = clean.joinToString(",") { it.apiValue }
    }
  }

  suspend fun saveCustomTimeframes(timeframes: List<ChartTimeframe>) {
    val clean = timeframes
      .distinctBy { it.apiValue }
      .sortedWith(compareBy<ChartTimeframe> { it.secondsPerCandle }.thenBy { it.apiValue })
    context.favoritesDataStore.edit { prefs ->
      prefs[customTimeframesKey] = clean.joinToString(",") { it.apiValue }
    }
  }

  suspend fun saveChangeWindow(window: ChangeWindow) {
    context.favoritesDataStore.edit { prefs ->
      prefs[changeWindowKey] = window.name
    }
  }

  suspend fun saveVolumeFilter(mode: VolumeFilterMode) {
    context.favoritesDataStore.edit { prefs ->
      prefs[volumeFilterKey] = mode.name
    }
  }

  private fun serializeIndicators(list: List<IndicatorConfig>): String {
    val array = JSONArray()
    list.forEach { item ->
      val obj = JSONObject().apply {
        put("id", item.id)
        put("type", item.type.name)
        put("placement", item.placement.name)
        put("visible", item.visible)
        put("colorHex", item.colorHex)
        put("param1", item.param1)
        put("param2", item.param2)
        put("param3", item.param3)
        put("paneGroup", item.paneGroup)
      }
      array.put(obj)
    }
    return array.toString()
  }

  private fun deserializeIndicators(raw: String): List<IndicatorConfig> {
    return runCatching {
      val array = JSONArray(raw)
      val out = mutableListOf<IndicatorConfig>()
      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        val type = runCatching { IndicatorType.valueOf(obj.getString("type")) }.getOrNull() ?: continue
        val placement = runCatching { IndicatorPlacement.valueOf(obj.getString("placement")) }
          .getOrDefault(type.defaultPlacement)
        val id = obj.optString("id", "ind_$i")
        out.add(
          IndicatorConfig(
            id = id,
            type = type,
            placement = placement,
            visible = obj.optBoolean("visible", true),
            colorHex = obj.optLong("colorHex", type.defaultColorHex),
            param1 = obj.optDouble("param1", type.defaultParam1),
            param2 = obj.optDouble("param2", type.defaultParam2),
            param3 = obj.optDouble("param3", type.defaultParam3),
            paneGroup = obj.optString("paneGroup", id).ifBlank { id },
          ),
        )
      }
      out
    }.getOrDefault(IndicatorConfig.defaultIndicators)
  }
}
