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
    defaultColorHex = 0xFF1B9E82,
    param1Label = "Rápida",
    defaultParam1 = 5.0,
    param2Label = "Lenta",
    defaultParam2 = 34.0,
  ),
  ADX(
    shortName = "ADX",
    displayNameEs = "ADX (Índice Direccional Medio)",
    descriptionEs = "Fuerza de tendencia con líneas ADX, +DI y -DI",
    category = IndicatorCategory.OSCILLATOR,
    defaultPlacement = IndicatorPlacement.BOTTOM_PANE,
    defaultColorHex = 0xFF2CC5D3,
    param1Label = "Longitud ADX",
    defaultParam1 = 14.0,
    param2Label = "Suavizado DI",
    defaultParam2 = 14.0,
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
    val positiveRisingColor: Long = 0xFF1B9E82,
    val positiveFallingColor: Long = 0xFF136E5B,
    val negativeFallingColor: Long = 0xFFD64554,
    val negativeRisingColor: Long = 0xFF9E333E,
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
  ) : IndicatorSeries
}

data class ComputedIndicator(
  val config: IndicatorConfig,
  val series: List<IndicatorSeries>,
  val referenceLevels: List<Double> = emptyList(),
  val fixedRange: Pair<Double, Double>? = null,
)
