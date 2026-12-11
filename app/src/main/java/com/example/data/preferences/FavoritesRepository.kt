package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ChangeWindow
import com.example.data.model.ChartTimeframe
import com.example.data.model.EmaSlotConfig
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
  private val indicatorsKey = stringPreferencesKey("chart_indicators_v3")
  private val quickTimeframesKey = stringPreferencesKey("quick_access_timeframes_v2")
  private val customTimeframesKey = stringPreferencesKey("custom_timeframes_v1")
  private val changeWindowKey = stringPreferencesKey("selected_change_window_v1")
  private val volumeFilterKey = stringPreferencesKey("selected_volume_filter_v2")
  private val multiChartTimeframesKey = stringPreferencesKey("multi_chart_timeframes_v2")
  private val multiChartPage2TimeframesKey = stringPreferencesKey("multi_chart_page2_timeframes_v1")
  private val multiChartPage3TimeframesKey = stringPreferencesKey("multi_chart_page3_timeframes_v1")
  private val multiChartShowKoncordeKey = booleanPreferencesKey("multi_chart_show_koncorde_v1")
  private val multiChartShowCipherBKey = booleanPreferencesKey("multi_chart_show_cipher_b_v1")
  private val multiChartShowBbwpKey = booleanPreferencesKey("multi_chart_show_bbwp_v1")
  private val sharedEmasKey = stringPreferencesKey("shared_emas_v1")

  val selectedChangeWindow: Flow<ChangeWindow> = context.favoritesDataStore.data.map { prefs ->
    val raw = prefs[changeWindowKey]
    ChangeWindow.entries.firstOrNull { it.name == raw } ?: ChangeWindow.H24
  }

  val selectedVolumeFilter: Flow<VolumeFilterMode> = context.favoritesDataStore.data.map { prefs ->
    val raw = prefs[volumeFilterKey]
    VolumeFilterMode.entries.firstOrNull { it.name == raw } ?: VolumeFilterMode.OVER_1M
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

  val multiChartTimeframes: Flow<List<ChartTimeframe>> = context.favoritesDataStore.data.map { prefs ->
    parseMultiChartSlots(prefs[multiChartTimeframesKey], defaultMultiChartTimeframes)
  }

  val multiChartPage2Timeframes: Flow<List<ChartTimeframe>> = context.favoritesDataStore.data.map { prefs ->
    parseMultiChartSlots(prefs[multiChartPage2TimeframesKey], defaultMultiChartPage2Timeframes)
  }

  val multiChartPage3Timeframes: Flow<List<ChartTimeframe>> = context.favoritesDataStore.data.map { prefs ->
    parseMultiChartSlots(prefs[multiChartPage3TimeframesKey], defaultMultiChartPage3Timeframes)
  }

  val multiChartShowKoncorde: Flow<Boolean> = context.favoritesDataStore.data.map { prefs ->
    prefs[multiChartShowKoncordeKey] ?: false
  }

  val multiChartShowCipherB: Flow<Boolean> = context.favoritesDataStore.data.map { prefs ->
    prefs[multiChartShowCipherBKey] ?: false
  }

  val multiChartShowBbwp: Flow<Boolean> = context.favoritesDataStore.data.map { prefs ->
    prefs[multiChartShowBbwpKey] ?: false
  }

  val sharedEmas: Flow<List<EmaSlotConfig>> = context.favoritesDataStore.data.map { prefs ->
    parseSharedEmas(prefs[sharedEmasKey])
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

  suspend fun saveMultiChartTimeframes(slots: List<ChartTimeframe>) {
    val normalized = normalizeMultiChartSlots(slots, defaultMultiChartTimeframes)
    context.favoritesDataStore.edit { prefs ->
      prefs[multiChartTimeframesKey] = normalized.joinToString(",") { it.apiValue }
    }
  }

  suspend fun saveMultiChartPage2Timeframes(slots: List<ChartTimeframe>) {
    val normalized = normalizeMultiChartSlots(slots, defaultMultiChartPage2Timeframes)
    context.favoritesDataStore.edit { prefs ->
      prefs[multiChartPage2TimeframesKey] = normalized.joinToString(",") { it.apiValue }
    }
  }

  suspend fun saveMultiChartPage3Timeframes(slots: List<ChartTimeframe>) {
    val normalized = normalizeMultiChartSlots(slots, defaultMultiChartPage3Timeframes)
    context.favoritesDataStore.edit { prefs ->
      prefs[multiChartPage3TimeframesKey] = normalized.joinToString(",") { it.apiValue }
    }
  }

  suspend fun saveMultiChartShowKoncorde(enabled: Boolean) {
    context.favoritesDataStore.edit { prefs ->
      prefs[multiChartShowKoncordeKey] = enabled
    }
  }

  suspend fun saveMultiChartShowCipherB(enabled: Boolean) {
    context.favoritesDataStore.edit { prefs ->
      prefs[multiChartShowCipherBKey] = enabled
    }
  }

  suspend fun saveMultiChartShowBbwp(enabled: Boolean) {
    context.favoritesDataStore.edit { prefs ->
      prefs[multiChartShowBbwpKey] = enabled
    }
  }

  suspend fun saveSharedEmas(emas: List<EmaSlotConfig>) {
    val clean = emas
      .take(EmaSlotConfig.MAX_EMAS)
      .map { slot ->
        slot.copy(
          period = slot.period.coerceIn(EmaSlotConfig.MIN_PERIOD, EmaSlotConfig.MAX_PERIOD),
          colorHex = EmaSlotConfig.normalizeOpaqueColorHex(slot.colorHex),
        )
      }
    context.favoritesDataStore.edit { prefs ->
      prefs[sharedEmasKey] = serializeSharedEmas(clean)
    }
  }

  suspend fun clearAllMultiChartAddedIndicators() {
    context.favoritesDataStore.edit { prefs ->
      prefs[sharedEmasKey] = ""
      prefs[multiChartShowKoncordeKey] = false
      prefs[multiChartShowCipherBKey] = false
      prefs[multiChartShowBbwpKey] = false
    }
  }

  suspend fun clearAllSingleChartAddedIndicators() {
    context.favoritesDataStore.edit { prefs ->
      prefs[sharedEmasKey] = ""
      val raw = prefs[indicatorsKey]
      val current = if (raw.isNullOrBlank()) IndicatorConfig.defaultIndicators else deserializeIndicators(raw)
      val remaining = filterDefaultIndicatorsOnly(current)
      prefs[indicatorsKey] = serializeIndicators(remaining)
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

  companion object {
    val defaultMultiChartTimeframes: List<ChartTimeframe> = listOf(
      ChartTimeframe.M1,
      ChartTimeframe.M5,
      ChartTimeframe.M15,
      ChartTimeframe.H1,
    )

    val defaultMultiChartPage2Timeframes: List<ChartTimeframe> = listOf(
      ChartTimeframe.M30,
      ChartTimeframe.H4,
      ChartTimeframe.D1,
      ChartTimeframe.W1,
    )

    val defaultMultiChartPage3Timeframes: List<ChartTimeframe> = listOf(
      ChartTimeframe.H2,
      ChartTimeframe.H6,
      ChartTimeframe.H12,
      ChartTimeframe.D3,
    )

    fun parseMultiChartSlots(
      raw: String?,
      defaults: List<ChartTimeframe> = defaultMultiChartTimeframes,
    ): List<ChartTimeframe> {
      if (raw.isNullOrBlank()) return defaults
      val tokens = raw.split(",")
      return (0 until 4).map { idx ->
        tokens.getOrNull(idx)?.trim()?.let { ChartTimeframe.fromApiValue(it) }
          ?: defaults[idx]
      }
    }

    fun normalizeMultiChartSlots(
      slots: List<ChartTimeframe>,
      defaults: List<ChartTimeframe> = defaultMultiChartTimeframes,
    ): List<ChartTimeframe> {
      return (0 until 4).map { idx ->
        slots.getOrNull(idx) ?: defaults[idx]
      }
    }

    fun serializeSharedEmas(emas: List<EmaSlotConfig>): String {
      return emas
        .take(EmaSlotConfig.MAX_EMAS)
        .joinToString(",") { slot ->
          val safeId = slot.id.replace(":", "_").replace(",", "_")
          val safePeriod = slot.period.coerceIn(EmaSlotConfig.MIN_PERIOD, EmaSlotConfig.MAX_PERIOD)
          "$safeId:$safePeriod:${slot.colorHex}"
        }
    }

    fun parseSharedEmas(raw: String?): List<EmaSlotConfig> {
      if (raw.isNullOrBlank()) return emptyList()
      return raw.split(",")
        .mapNotNull { entry ->
          val parts = entry.trim().split(":")
          if (parts.size < 3) return@mapNotNull null
          val id = parts[0].ifBlank { return@mapNotNull null }
          val period = parts[1].toIntOrNull()?.coerceIn(EmaSlotConfig.MIN_PERIOD, EmaSlotConfig.MAX_PERIOD)
            ?: return@mapNotNull null
          val colorHex = parts[2].toLongOrNull() ?: EmaSlotConfig.defaultColors.first()
          EmaSlotConfig(id = id, period = period, colorHex = colorHex)
        }
        .distinctBy { it.id }
        .take(EmaSlotConfig.MAX_EMAS)
    }

    fun filterDefaultIndicatorsOnly(list: List<IndicatorConfig>): List<IndicatorConfig> {
      return list.filter { it.id == "default_ao" || it.id == "default_adx" }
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
