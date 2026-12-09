package com.example.data.model

enum class DrawingTool(val labelEs: String) {
  PAN("Mover"),
  ZOOM("Zoom"),
  RULER("Regla"),
  TREND_LINE("Tendencia"),
  HORIZONTAL_LINE("Horizontal"),
  RAY("Rayo"),
  RECTANGLE("Rectángulo"),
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
)
