package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class IndicatorPlacement(val labelEs: String) {
  TOP_PANE("Panel arriba"),
  OVERLAY("Sobre gráfico"),
  BOTTOM_PANE("Panel abajo"),
}

enum class IndicatorCategory(val labelEs: String) {
  OSCILLATOR("Osciladores y Tendencia"),
  OVERLAY("Medias y Bandas"),
  VOLUME("Volumen y Volatilidad"),
}

enum class IndicatorType(
  val shortName: String,
  val displayNameEs: String,
  val descriptionEs: String,
  val category: IndicatorCategory,
  val defaultPlacement: IndicatorPlacement,
  val defaultColorHex: Long,
  val param1Label: String? = null,
  val defaultParam1: Double = 14.0,
  val param2Label: String? = null,
  val defaultParam2: Double = 0.0,
  val param3Label: String? = null,
  val defaultParam3: Double = 0.0,
) {
  AO(
    shortName = "AO",
    displayNameEs = "Oscilador Asombroso (AO)",
    descriptionEs = "Mide el impulso del mercado restando SMA(5) y SMA(34) del punto medio",
    category = IndicatorCategory.OSCILLATOR,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFF00A896,
    param1Label = "Rápida",
    defaultParam1 = 5.0,
    param2Label = "Lenta",
    defaultParam2 = 34.0,
  ),
  ADX(
    shortName = "ADX",
    displayNameEs = "ADX (Índice Direccional Medio)",
    descriptionEs = "Fuerza de tendencia con línea única ADX",
    category = IndicatorCategory.OSCILLATOR,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFFFFFFFF,
    param1Label = "Longitud ADX",
    defaultParam1 = 14.0,
    param2Label = "Suavizado DI",
    defaultParam2 = 14.0,
  ),
  KONCORDE(
    shortName = "Koncorde",
    displayNameEs = "Koncorde 2.0 (Manos Fuertes / Débiles)",
    descriptionEs = "Tendencia (marrón y media roja), manos débiles (verde) y manos fuertes (azul)",
    category = IndicatorCategory.OSCILLATOR,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFF00DDF5,
    param1Label = "Media",
    defaultParam1 = 15.0,
    param2Label = "Bollinger",
    defaultParam2 = 25.0,
    param3Label = "Estocástico",
    defaultParam3 = 21.0,
  ),
  VMC_CIPHER_B(
    shortName = "Cipher B",
    displayNameEs = "VuManChu Cipher B + Divergencias",
    descriptionEs = "WaveTrend azul, flujo de dinero MFI verde/rojo, Stoch RSI, cruces y divergencias",
    category = IndicatorCategory.OSCILLATOR,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFF2563D8,
    param1Label = "Canal WT",
    defaultParam1 = 9.0,
    param2Label = "Media WT",
    defaultParam2 = 12.0,
    param3Label = "MFI Período",
    defaultParam3 = 60.0,
  ),
  BBWP(
    shortName = "BBWP",
    displayNameEs = "Bollinger Band Width Percentile (BBWP)",
    descriptionEs = "Percentil de volatilidad (0–100) con línea espectral y barras extremas rojas/azules",
    category = IndicatorCategory.VOLUME,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFFFF8800,
    param1Label = "Longitud BB",
    defaultParam1 = 13.0,
    param2Label = "Lookback",
    defaultParam2 = 252.0,
    param3Label = "Extremo Alto",
    defaultParam3 = 98.0,
  ),
  RSI(
    shortName = "RSI",
    displayNameEs = "RSI (Fuerza Relativa)",
    descriptionEs = "Oscilador de sobrecompra y sobreventa (0 a 100)",
    category = IndicatorCategory.OSCILLATOR,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFFAB47BC,
    param1Label = "Período",
    defaultParam1 = 14.0,
    param2Label = "Sobrecompra",
    defaultParam2 = 70.0,
    param3Label = "Sobreventa",
    defaultParam3 = 30.0,
  ),
  MACD(
    shortName = "MACD",
    displayNameEs = "MACD (12, 26, 9)",
    descriptionEs = "Convergencia/divergencia de medias móviles e histograma",
    category = IndicatorCategory.OSCILLATOR,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFF29B6F6,
    param1Label = "Rápida",
    defaultParam1 = 12.0,
    param2Label = "Lenta",
    defaultParam2 = 26.0,
    param3Label = "Señal",
    defaultParam3 = 9.0,
  ),
  STOCH(
    shortName = "Estoc.",
    displayNameEs = "Estocástico (%K / %D)",
    descriptionEs = "Impulso comparando precio de cierre respecto al rango reciente",
    category = IndicatorCategory.OSCILLATOR,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFF42A5F5,
    param1Label = "Período %K",
    defaultParam1 = 14.0,
    param2Label = "Período %D",
    defaultParam2 = 3.0,
    param3Label = "Suavizado",
    defaultParam3 = 3.0,
  ),
  CCI(
    shortName = "CCI",
    displayNameEs = "CCI (Índice Canal de Materias)",
    descriptionEs = "Identifica ciclos y extremos de precio respecto a su media",
    category = IndicatorCategory.OSCILLATOR,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFFFFB300,
    param1Label = "Período",
    defaultParam1 = 20.0,
  ),
  MOM(
    shortName = "MOM",
    displayNameEs = "Momentum",
    descriptionEs = "Velocidad de cambio del precio respecto a N velas atrás",
    category = IndicatorCategory.OSCILLATOR,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFF26A69A,
    param1Label = "Período",
    defaultParam1 = 10.0,
  ),
  WILLR(
    shortName = "%R",
    displayNameEs = "Williams %R",
    descriptionEs = "Oscilador de impulso entre 0 y -100",
    category = IndicatorCategory.OSCILLATOR,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFFEC407A,
    param1Label = "Período",
    defaultParam1 = 14.0,
  ),
  EMA(
    shortName = "EMA",
    displayNameEs = "EMA (Media Móvil Exponencial)",
    descriptionEs = "Media móvil con mayor peso en los cierres recientes",
    category = IndicatorCategory.OVERLAY,
    defaultPlacement = IndicatorPlacement.OVERLAY,
    defaultColorHex = 0xFFF5B731,
    param1Label = "Longitud",
    defaultParam1 = 20.0,
  ),
  SMA(
    shortName = "SMA",
    displayNameEs = "SMA (Media Móvil Simple)",
    descriptionEs = "Promedio aritmético clásico de precios de cierre",
    category = IndicatorCategory.OVERLAY,
    defaultPlacement = IndicatorPlacement.OVERLAY,
    defaultColorHex = 0xFF42A5F5,
    param1Label = "Longitud",
    defaultParam1 = 50.0,
  ),
  WMA(
    shortName = "WMA",
    displayNameEs = "WMA (Media Móvil Ponderada)",
    descriptionEs = "Media ponderada linealmente hacia el precio actual",
    category = IndicatorCategory.OVERLAY,
    defaultPlacement = IndicatorPlacement.OVERLAY,
    defaultColorHex = 0xFFAB47BC,
    param1Label = "Longitud",
    defaultParam1 = 20.0,
  ),
  BOLLINGER(
    shortName = "BB",
    displayNameEs = "Bandas de Bollinger (BB)",
    descriptionEs = "Canal de volatilidad con media central y desviación estándar",
    category = IndicatorCategory.OVERLAY,
    defaultPlacement = IndicatorPlacement.OVERLAY,
    defaultColorHex = 0xFF29B6F6,
    param1Label = "Longitud",
    defaultParam1 = 20.0,
    param2Label = "Desv. Est.",
    defaultParam2 = 2.0,
  ),
  VWAP(
    shortName = "VWAP",
    displayNameEs = "VWAP (Precio Ponderado Volumen)",
    descriptionEs = "Precio promedio ponderado por volumen acumulado",
    category = IndicatorCategory.OVERLAY,
    defaultPlacement = IndicatorPlacement.OVERLAY,
    defaultColorHex = 0xFFFF7043,
  ),
  PSAR(
    shortName = "PSAR",
    displayNameEs = "SAR Parabólico",
    descriptionEs = "Puntos dinámicos de tendencia y posible reversión",
    category = IndicatorCategory.OVERLAY,
    defaultPlacement = IndicatorPlacement.OVERLAY,
    defaultColorHex = 0xFF2CC5D3,
    param1Label = "Paso",
    defaultParam1 = 0.02,
    param2Label = "Máximo",
    defaultParam2 = 0.2,
  ),
  ICHIMOKU(
    shortName = "Ichimoku",
    displayNameEs = "Nube Ichimoku",
    descriptionEs = "Tenkan-sen, Kijun-sen y nube Senkou Span",
    category = IndicatorCategory.OVERLAY,
    defaultPlacement = IndicatorPlacement.OVERLAY,
    defaultColorHex = 0xFF26A69A,
    param1Label = "Tenkan",
    defaultParam1 = 9.0,
    param2Label = "Kijun",
    defaultParam2 = 26.0,
    param3Label = "Senkou B",
    defaultParam3 = 52.0,
  ),
  VOLUME(
    shortName = "VOL",
    displayNameEs = "Volumen (VOL)",
    descriptionEs = "Histograma de volumen por vela con media móvil",
    category = IndicatorCategory.VOLUME,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFF1B9E82,
    param1Label = "Media Vol.",
    defaultParam1 = 20.0,
  ),
  ATR(
    shortName = "ATR",
    displayNameEs = "ATR (Rango Verdadero Medio)",
    descriptionEs = "Mide la volatilidad promedio por vela",
    category = IndicatorCategory.VOLUME,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFFFF7043,
    param1Label = "Período",
    defaultParam1 = 14.0,
  ),
  OBV(
    shortName = "OBV",
    displayNameEs = "OBV (Volumen en Balance)",
    descriptionEs = "Flujo acumulado de volumen comprador vs vendedor",
    category = IndicatorCategory.VOLUME,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFF2CC5D3,
  ),
}

data class IndicatorConfig(
  val id: String,
  val type: IndicatorType,
  val placement: IndicatorPlacement = type.defaultPlacement,
  val visible: Boolean = true,
  val colorHex: Long = type.defaultColorHex,
  val param1: Double = type.defaultParam1,
  val param2: Double = type.defaultParam2,
  val param3: Double = type.defaultParam3,
  val paneGroup: String = id,
) {
  val color: Color get() = Color(colorHex)

  fun titleLabel(): String {
    return when {
      type.param3Label != null -> "${type.shortName}(${fmtParam(param1)},${fmtParam(param2)},${fmtParam(param3)})"
      type.param2Label != null -> "${type.shortName}(${fmtParam(param1)},${fmtParam(param2)})"
      type.param1Label != null -> "${type.shortName}(${fmtParam(param1)})"
      else -> type.shortName
    }
  }

  private fun fmtParam(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
  }

  companion object {
    const val DEFAULT_AO_ADX_GROUP = "default_ao_adx"

    val defaultIndicators: List<IndicatorConfig> = listOf(
      IndicatorConfig(
        id = "default_ao",
        type = IndicatorType.AO,
        placement = IndicatorPlacement.BOTTOM_PANE,
        visible = true,
        colorHex = IndicatorType.AO.defaultColorHex,
        param1 = 5.0,
        param2 = 34.0,
        paneGroup = DEFAULT_AO_ADX_GROUP,
      ),
      IndicatorConfig(
        id = "default_adx",
        type = IndicatorType.ADX,
        placement = IndicatorPlacement.BOTTOM_PANE,
        visible = true,
        colorHex = IndicatorType.ADX.defaultColorHex,
        param1 = 14.0,
        param2 = 14.0,
        paneGroup = DEFAULT_AO_ADX_GROUP,
      ),
    )

    val paletteOptions: List<Long> = listOf(
      0xFF2CC5D3, // Cyan
      0xFF1B9E82, // Emerald
      0xFFD64554, // Coral Red
      0xFFF5B731, // Gold
      0xFF42A5F5, // Sky Blue
      0xFFAB47BC, // Purple
      0xFFFF7043, // Orange
      0xFFEC407A, // Pink
      0xFFF1F5F9, // White
    )
  }
}

sealed interface IndicatorSeries {
  data class Line(
    val name: String,
    val values: List<Double?>,
    val colorHex: Long,
    val strokeWidthDp: Float = 1.6f,
  ) : IndicatorSeries

  data class Histogram(
    val name: String,
    val values: List<Double?>,
    val positiveRisingColor: Long = 0xFF00A896,
    val positiveFallingColor: Long = 0xFFF23645,
    val negativeFallingColor: Long = 0xFFF23645,
    val negativeRisingColor: Long = 0xFF00A896,
  ) : IndicatorSeries

  data class BandFill(
    val upper: List<Double?>,
    val lower: List<Double?>,
    val fillColorHex: Long,
  ) : IndicatorSeries

  data class Dots(
    val name: String,
    val values: List<Double?>,
    val colorHex: Long,
    val radiusDp: Float = 2.4f,
  ) : IndicatorSeries

  data class Area(
    val name: String,
    val values: List<Double?>,
    val fillColorHex: Long,
    val fillAlpha: Float = 0.9f,
    val outlineColorHex: Long,
    val outlineWidthDp: Float = 1.2f,
    val baseline: Double = 0.0,
  ) : IndicatorSeries

  data class BottomRibbon(
    val name: String,
    val values: List<Boolean?>,
    val positiveColorHex: Long = 0xFF2EE64B,
    val negativeColorHex: Long = 0xFFFF2E2E,
  ) : IndicatorSeries

  data class VerticalBars(
    val name: String,
    val values: List<Int?>,
    val highColorHex: Long = 0xFFC00000,
    val lowColorHex: Long = 0xFF0026D6,
    val alpha: Float = 0.88f,
  ) : IndicatorSeries

  data class SpectrumLine(
    val name: String,
    val values: List<Double?>,
    val minValue: Double = 0.0,
    val maxValue: Double = 100.0,
    val strokeWidthDp: Float = 1.6f,
  ) : IndicatorSeries
}

data class EmaSlotConfig(
  val id: String,
  val period: Int,
  val colorHex: Long,
) {
  val color: Color get() = Color(colorHex)

  fun toIndicatorConfig(): IndicatorConfig {
    return IndicatorConfig(
      id = "shared_ema_$id",
      type = IndicatorType.EMA,
      placement = IndicatorPlacement.OVERLAY,
      visible = true,
      colorHex = colorHex,
      param1 = period.coerceIn(MIN_PERIOD, MAX_PERIOD).toDouble(),
      paneGroup = "shared_ema_$id",
    )
  }

  companion object {
    const val MAX_EMAS = 4
    const val MIN_PERIOD = 1
    const val MAX_PERIOD = 500
    val defaultPeriods: List<Int> = listOf(9, 20, 50, 200)
    val defaultColors: List<Long> = listOf(
      0xFFF5B731, // Warm Gold
      0xFF29B6F6, // Sky Cyan
      0xFFE040FB, // Vivid Magenta
      0xFFFF7043, // Coral Orange
    )
    val quickPeriodPresets: List<Int> = listOf(9, 13, 20, 21, 50, 100, 200)
    val quickColorSwatches: List<Long> = listOf(
      0xFFF5B731, // Warm Gold
      0xFFFFEB3B, // Bright Yellow
      0xFF76FF03, // Neon Lime
      0xFF00E676, // Emerald Green
      0xFF1DE9B6, // Mint Teal
      0xFF00E5FF, // Electric Cyan
      0xFF29B6F6, // Sky Blue
      0xFF448AFF, // Royal Blue
      0xFF7C4DFF, // Deep Violet
      0xFFE040FB, // Vivid Magenta
      0xFFFF4081, // Hot Pink
      0xFFFF5252, // Coral Red
      0xFFFF7043, // Sunset Orange
      0xFFF8FAFC, // Pure White
    )

    fun normalizeOpaqueColorHex(colorHex: Long): Long {
      return (colorHex and 0x00FFFFFFL) or 0xFF000000L
    }
  }
}

data class ComputedIndicator(
  val config: IndicatorConfig,
  val series: List<IndicatorSeries>,
  val referenceLevels: List<Double> = emptyList(),
  val fixedRange: Pair<Double, Double>? = null,
)
