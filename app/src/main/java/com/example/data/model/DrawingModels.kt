package com.example.data.model

enum class DrawingTool(val labelEs: String) {
  PAN("Mover"),
  TREND_LINE("Tendencia"),
  RAY("Rayo"),
  HORIZONTAL_LINE("Horizontal"),
  VERTICAL_LINE("Vertical"),
  FIB_RETRACEMENT("Retroceso Fib"),
  LONG_POSITION("Posición Larga"),
  SHORT_POSITION("Posición Corta"),
  BRUSH("Pincel"),
  RECTANGLE("Rectángulo"),
  TEXT("Texto"),
  RULER("Regla"),
  ZOOM("Zoom"),
  ;

  val isLineGroup: Boolean
    get() = this == TREND_LINE || this == RAY || this == HORIZONTAL_LINE || this == VERTICAL_LINE

  val isPositionGroup: Boolean
    get() = this == LONG_POSITION || this == SHORT_POSITION

  val isShapeGroup: Boolean
    get() = this == BRUSH || this == RECTANGLE
}

data class ChartAnchorPoint(
  val timeMillis: Long,
  val price: Double,
)

data class ChartDrawing(
  val id: String,
  val tool: DrawingTool,
  val start: ChartAnchorPoint,
  val end: ChartAnchorPoint,
  val colorHex: Long = 0xFF2CC5D3,
  val points: List<ChartAnchorPoint> = emptyList(),
  val stopPrice: Double? = null,
  val text: String = "",
  val locked: Boolean = false,
)

data class TradingViewDrawingSettings(
  val magnetEnabled: Boolean = false,
  val stayInDrawingMode: Boolean = false,
  val drawingsLocked: Boolean = false,
  val drawingsHidden: Boolean = false,
  val activeLineTool: DrawingTool = DrawingTool.TREND_LINE,
  val activePositionTool: DrawingTool = DrawingTool.LONG_POSITION,
  val activeShapeTool: DrawingTool = DrawingTool.BRUSH,
)

object DrawingColorPalette {
  val colors: List<Long> = listOf(
    0xFF2CC5D3, // Cyan
    0xFF2962FF, // TradingView Blue
    0xFFF5B731, // Gold
    0xFF0ECB81, // Bull Green
    0xFFF6465D, // Bear Red
    0xFFE9EEF5, // Crisp White
    0xFFB388FF, // Violet
  )
}
