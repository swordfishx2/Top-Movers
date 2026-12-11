package com.example.ui.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerticalAlignCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChartAnchorPoint
import com.example.data.model.ChartDrawing
import com.example.data.model.ChartStyle
import com.example.data.model.ChartTimeframe
import com.example.data.model.ComputedIndicator
import com.example.data.model.DrawingTool
import com.example.data.model.IndicatorCategory
import com.example.data.model.IndicatorConfig
import com.example.data.model.IndicatorPlacement
import com.example.data.model.IndicatorSeries
import com.example.data.model.KlineCandle
import com.example.data.model.TradingViewDrawingSettings
import com.example.data.model.formatCompactVolume
import com.example.data.model.formatNumericPrice
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.RobotoMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun MultiPaneTradingChart(
  candles: List<KlineCandle>,
  computedIndicators: List<ComputedIndicator>,
  timeframe: ChartTimeframe,
  chartStyle: ChartStyle,
  visibleCount: Int,
  panOffsetFromEnd: Int,
  priceZoomScale: Float,
  pricePanFraction: Float,
  inspectedGlobalIndex: Int?,
  activeDrawingTool: DrawingTool,
  drawingSettings: TradingViewDrawingSettings = TradingViewDrawingSettings(),
  drawings: List<ChartDrawing>,
  selectedDrawingId: String? = null,
  activeRuler: ChartDrawing?,
  onVisibleCountChange: (Int) -> Unit,
  onPanOffsetChange: (Int) -> Unit,
  onPriceZoomChange: (Float) -> Unit,
  onPricePanChange: (Float) -> Unit,
  onResetPriceView: () -> Unit,
  onInspectIndexChange: (Int?) -> Unit,
  onCreateDrawing: (ChartDrawing) -> Unit,
  onUpdateDrawing: (ChartDrawing) -> Unit = {},
  onSelectDrawing: (String?) -> Unit = {},
  onRequestTextAnnotation: (ChartAnchorPoint) -> Unit = {},
  onUpdateRuler: (ChartDrawing?) -> Unit,
  onMoveIndicator: (String, Int) -> Unit,
  onChangePlacement: (String, IndicatorPlacement) -> Unit,
  onRequestMountIntoPane: (IndicatorConfig) -> Unit,
  onUnmountPane: (List<IndicatorConfig>) -> Unit,
  onEditIndicator: (IndicatorConfig) -> Unit,
  onOpenPaneSettings: (List<IndicatorConfig>) -> Unit,
  onRemoveIndicator: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  val textMeasurer = rememberTextMeasurer()

  val totalSize = candles.size
  val clampedCount = visibleCount.coerceIn(5, max(5, totalSize))
  val minOffset = -(clampedCount - 3).coerceAtLeast(12)
  val maxOffset = (totalSize - 5).coerceAtLeast(0)
  val safeOffset = panOffsetFromEnd.coerceIn(minOffset, maxOffset)
  val windowEnd = totalSize - safeOffset
  val windowStart = windowEnd - clampedCount
  val startInclusive = windowStart.coerceIn(0, totalSize)
  val endExclusive = windowEnd.coerceIn(0, totalSize)

  val visibleCandles = remember(candles, startInclusive, endExclusive) {
    if (startInclusive < endExclusive) candles.subList(startInclusive, endExclusive) else emptyList()
  }

  val topPaneGroups = remember(computedIndicators) {
    groupByPane(computedIndicators.filter { it.config.placement == IndicatorPlacement.TOP_PANE })
  }
  val overlayIndicators = remember(computedIndicators) {
    computedIndicators.filter { it.config.placement == IndicatorPlacement.OVERLAY }
  }
  val bottomPaneGroups = remember(computedIndicators) {
    groupByPane(computedIndicators.filter { it.config.placement == IndicatorPlacement.BOTTOM_PANE })
  }

  val timeFormatter = remember(timeframe) {
    val pattern = when {
      timeframe.isSeconds -> "h:mm:ss a"
      timeframe.secondsPerCandle >= 86_400 -> "dd/MM"
      timeframe.secondsPerCandle >= 14_400 -> "dd/MM h:mm a"
      else -> "h:mm a"
    }
    SimpleDateFormat(pattern, Locale.US)
  }

  val inspectedLocalIndex = remember(inspectedGlobalIndex, startInclusive, visibleCandles.size) {
    val g = inspectedGlobalIndex ?: return@remember null
    val local = g - startInclusive
    if (local in visibleCandles.indices) local else null
  }
  val inspectedSlot = remember(inspectedGlobalIndex, windowStart, clampedCount) {
    val g = inspectedGlobalIndex ?: return@remember null
    val slot = g - windowStart
    if (slot in 0 until clampedCount) slot else null
  }

  var liveCrosshairPlotXRatio by remember { mutableStateOf<Float?>(null) }
  var liveCrosshairMainY by remember { mutableStateOf<Float?>(null) }

  val totalSubPanes = topPaneGroups.size + bottomPaneGroups.size
  val defaultPaneHeight = remember(totalSubPanes) {
    when {
      totalSubPanes <= 2 -> 108.dp
      totalSubPanes <= 4 -> 86.dp
      else -> 72.dp
    }
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(marketColors.background),
  ) {
    val paneHeight = if (totalSubPanes > 0 && maxHeight > 0.dp) {
      val maxSubPanesTotal = maxHeight * 0.44f
      val perPaneLimit = maxSubPanesTotal / totalSubPanes
      minOf(defaultPaneHeight, perPaneLimit).coerceAtLeast(48.dp)
    } else {
      defaultPaneHeight
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(marketColors.background),
    ) {
    // 1. TOP INDICATOR PANES
    topPaneGroups.forEach { group ->
      val primary = group.first()
      IndicatorPaneBlock(
        groupIndicators = group,
        windowStart = windowStart,
        startInclusive = startInclusive,
        endExclusive = endExclusive,
        slotCount = clampedCount,
        totalCandleCount = totalSize,
        panOffsetFromEnd = safeOffset,
        inspectedSlot = inspectedSlot,
        liveCrosshairPlotXRatio = liveCrosshairPlotXRatio,
        activeDrawingTool = activeDrawingTool,
        onPanOffsetChange = onPanOffsetChange,
        onVisibleCountChange = onVisibleCountChange,
        onInspectGlobalIndexChange = onInspectIndexChange,
        onLiveCrosshairXRatioChange = { xRatio ->
          liveCrosshairPlotXRatio = xRatio
          if (xRatio == null) liveCrosshairMainY = null
        },
        onMoveUp = { onMoveIndicator(primary.config.id, -1) },
        onMoveDown = { onMoveIndicator(primary.config.id, 1) },
        onMoveToOverlay = {
          group.forEach { onChangePlacement(it.config.id, IndicatorPlacement.OVERLAY) }
        },
        onMoveOtherSide = {
          group.forEach { onChangePlacement(it.config.id, IndicatorPlacement.BOTTOM_PANE) }
        },
        otherSideLabel = "Mover abajo",
        onRequestMount = { onRequestMountIntoPane(primary.config) },
        onSplitPane = { onUnmountPane(group.map { it.config }) },
        onEdit = onEditIndicator,
        onOpenSettings = { onOpenPaneSettings(group.map { it.config }) },
        onRemove = {
          if (group.size == 1) {
            onRemoveIndicator(primary.config.id)
          } else {
            onRemoveIndicator(group.last().config.id)
          }
        },
        textMeasurer = textMeasurer,
        modifier = Modifier
          .fillMaxWidth()
          .height(paneHeight),
      )
      HorizontalDivider(color = marketColors.divider, thickness = 1.dp)
    }

    // 2. MAIN PRICE CHART + OVERLAY INDICATORS + DRAWINGS + RULER
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      MainPriceCanvas(
        allCandles = candles,
        visibleCandles = visibleCandles,
        overlayIndicators = overlayIndicators,
        windowStart = windowStart,
        startInclusive = startInclusive,
        endExclusive = endExclusive,
        panOffsetFromEnd = safeOffset,
        visibleCount = clampedCount,
        priceZoomScale = priceZoomScale,
        pricePanFraction = pricePanFraction,
        timeframe = timeframe,
        chartStyle = chartStyle,
        timeFormatter = timeFormatter,
        inspectedLocalIndex = inspectedLocalIndex,
        liveCrosshairPlotXRatio = liveCrosshairPlotXRatio,
        liveCrosshairMainY = liveCrosshairMainY,
        activeDrawingTool = activeDrawingTool,
        drawingSettings = drawingSettings,
        drawings = drawings,
        selectedDrawingId = selectedDrawingId,
        activeRuler = activeRuler,
        onVisibleCountChange = onVisibleCountChange,
        onPanOffsetChange = onPanOffsetChange,
        onPriceZoomChange = onPriceZoomChange,
        onPricePanChange = onPricePanChange,
        onResetPriceView = onResetPriceView,
        onInspectGlobalIndexChange = onInspectIndexChange,
        onLiveCrosshairChange = { xRatio, yPx ->
          liveCrosshairPlotXRatio = xRatio
          liveCrosshairMainY = yPx
        },
        onCreateDrawing = onCreateDrawing,
        onUpdateDrawing = onUpdateDrawing,
        onSelectDrawing = onSelectDrawing,
        onRequestTextAnnotation = onRequestTextAnnotation,
        onUpdateRuler = onUpdateRuler,
        textMeasurer = textMeasurer,
        modifier = Modifier.fillMaxSize(),
      )

      if (overlayIndicators.isNotEmpty()) {
        Row(
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(start = 8.dp, top = 4.dp, end = 74.dp)
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          overlayIndicators.forEach { computed ->
            val lastIdx = (inspectedLocalIndex?.let { startInclusive + it } ?: (endExclusive - 1))
              .coerceIn(0, max(0, totalSize - 1))
            val readout = extractIndicatorReadout(computed, lastIdx)
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(marketColors.headerBackground.copy(alpha = 0.88f))
                .border(0.8.dp, marketColors.border, RoundedCornerShape(4.dp))
                .clickable { onEditIndicator(computed.config) }
                .padding(horizontal = 6.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(computed.config.color),
              )
              Text(
                text = "${computed.config.titleLabel()} $readout",
                color = marketColors.textPrimary,
                fontFamily = RobotoMonoFontFamily,
                fontSize = 10.sp,
                maxLines = 1,
              )
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Editar parámetros",
                tint = marketColors.accentCyan,
                modifier = Modifier.size(11.dp),
              )
            }
          }
        }
      }

      if (abs(priceZoomScale - 1f) > 0.04f || abs(pricePanFraction) > 0.02f) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 6.dp, bottom = 22.dp)
            .clip(CircleShape)
            .background(marketColors.headerBackground.copy(alpha = 0.92f))
            .border(1.dp, marketColors.accentCyan, CircleShape)
            .clickable { onResetPriceView() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
          Text(
            text = "Auto ${String.format(Locale.US, "%.1fx", priceZoomScale)}",
            color = marketColors.accentCyan,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
          )
        }
      }
    }

    // 3. BOTTOM INDICATOR PANES (each pane can contain 1 or multiple stacked indicators, e.g. AO + ADX!)
    bottomPaneGroups.forEach { group ->
      val primary = group.first()
      HorizontalDivider(color = marketColors.divider, thickness = 1.dp)
      IndicatorPaneBlock(
        groupIndicators = group,
        windowStart = windowStart,
        startInclusive = startInclusive,
        endExclusive = endExclusive,
        slotCount = clampedCount,
        totalCandleCount = totalSize,
        panOffsetFromEnd = safeOffset,
        inspectedSlot = inspectedSlot,
        liveCrosshairPlotXRatio = liveCrosshairPlotXRatio,
        activeDrawingTool = activeDrawingTool,
        onPanOffsetChange = onPanOffsetChange,
        onVisibleCountChange = onVisibleCountChange,
        onInspectGlobalIndexChange = onInspectIndexChange,
        onLiveCrosshairXRatioChange = { xRatio ->
          liveCrosshairPlotXRatio = xRatio
          if (xRatio == null) liveCrosshairMainY = null
        },
        onMoveUp = { onMoveIndicator(primary.config.id, -1) },
        onMoveDown = { onMoveIndicator(primary.config.id, 1) },
        onMoveToOverlay = {
          group.forEach { onChangePlacement(it.config.id, IndicatorPlacement.OVERLAY) }
        },
        onMoveOtherSide = {
          group.forEach { onChangePlacement(it.config.id, IndicatorPlacement.TOP_PANE) }
        },
        otherSideLabel = "Mover arriba",
        onRequestMount = { onRequestMountIntoPane(primary.config) },
        onSplitPane = { onUnmountPane(group.map { it.config }) },
        onEdit = onEditIndicator,
        onOpenSettings = { onOpenPaneSettings(group.map { it.config }) },
        onRemove = {
          if (group.size == 1) {
            onRemoveIndicator(primary.config.id)
          } else {
            onRemoveIndicator(group.last().config.id)
          }
        },
        textMeasurer = textMeasurer,
        modifier = Modifier
          .fillMaxWidth()
          .height(paneHeight),
      )
    }
    }
  }
}

private fun groupByPane(items: List<ComputedIndicator>): List<List<ComputedIndicator>> {
  val map = linkedMapOf<String, MutableList<ComputedIndicator>>()
  items.forEach { item ->
    map.getOrPut(item.config.paneGroup) { mutableListOf() }.add(item)
  }
  return map.values.toList()
}

private data class PriceBounds(
  val paddedMin: Double,
  val paddedMax: Double,
  val priceRange: Double,
  val baseSpan: Double,
)

private fun computeMainPriceBounds(
  visibleCandles: List<KlineCandle>,
  overlayIndicators: List<ComputedIndicator>,
  startInclusive: Int,
  endExclusive: Int,
  priceZoomScale: Float = 1f,
  pricePanFraction: Float = 0f,
): PriceBounds {
  if (visibleCandles.isEmpty()) return PriceBounds(0.0, 1.0, 1.0, 1.0)
  var minLow = visibleCandles.minOf { it.low }
  var maxHigh = visibleCandles.maxOf { it.high }

  overlayIndicators.forEach { computed ->
    if (!isPriceScaleIndicator(computed)) return@forEach
    computed.series.forEach { s ->
      when (s) {
        is IndicatorSeries.Line -> {
          for (g in startInclusive until endExclusive) {
            val v = s.values.getOrNull(g) ?: continue
            if (v < minLow) minLow = v
            if (v > maxHigh) maxHigh = v
          }
        }
        is IndicatorSeries.BandFill -> {
          for (g in startInclusive until endExclusive) {
            s.upper.getOrNull(g)?.let { if (it > maxHigh) maxHigh = it }
            s.lower.getOrNull(g)?.let { if (it < minLow) minLow = it }
          }
        }
        else -> Unit
      }
    }
  }

  val rawRange = (maxHigh - minLow).let { if (it <= 0.0) max(maxHigh * 0.02, 1e-6) else it }
  val baseMin = minLow - rawRange * 0.06
  val baseMax = maxHigh + rawRange * 0.06
  val baseSpan = (baseMax - baseMin).coerceAtLeast(1e-12)
  val baseMid = (baseMin + baseMax) / 2.0

  val safeZoom = priceZoomScale.coerceIn(0.35f, 15f)
  val zoomedSpan = (baseSpan / safeZoom).coerceAtLeast(1e-12)
  val shiftedMid = baseMid + pricePanFraction * baseSpan
  val paddedMin = shiftedMid - zoomedSpan / 2.0
  val paddedMax = shiftedMid + zoomedSpan / 2.0
  return PriceBounds(paddedMin, paddedMax, zoomedSpan, baseSpan)
}

@Composable
private fun MainPriceCanvas(
  allCandles: List<KlineCandle>,
  visibleCandles: List<KlineCandle>,
  overlayIndicators: List<ComputedIndicator>,
  windowStart: Int,
  startInclusive: Int,
  endExclusive: Int,
  panOffsetFromEnd: Int,
  visibleCount: Int,
  priceZoomScale: Float,
  pricePanFraction: Float,
  timeframe: ChartTimeframe,
  chartStyle: ChartStyle,
  timeFormatter: SimpleDateFormat,
  inspectedLocalIndex: Int?,
  liveCrosshairPlotXRatio: Float?,
  liveCrosshairMainY: Float?,
  activeDrawingTool: DrawingTool,
  drawingSettings: TradingViewDrawingSettings,
  drawings: List<ChartDrawing>,
  selectedDrawingId: String?,
  activeRuler: ChartDrawing?,
  onVisibleCountChange: (Int) -> Unit,
  onPanOffsetChange: (Int) -> Unit,
  onPriceZoomChange: (Float) -> Unit,
  onPricePanChange: (Float) -> Unit,
  onResetPriceView: () -> Unit,
  onInspectGlobalIndexChange: (Int?) -> Unit,
  onLiveCrosshairChange: (Float?, Float?) -> Unit,
  onCreateDrawing: (ChartDrawing) -> Unit,
  onUpdateDrawing: (ChartDrawing) -> Unit,
  onSelectDrawing: (String?) -> Unit,
  onRequestTextAnnotation: (ChartAnchorPoint) -> Unit,
  onUpdateRuler: (ChartDrawing?) -> Unit,
  textMeasurer: TextMeasurer,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  var draftDrawing by remember { mutableStateOf<ChartDrawing?>(null) }
  var pendingTapAnchor by remember(activeDrawingTool) { mutableStateOf<ChartAnchorPoint?>(null) }
  var hoverAnchor by remember { mutableStateOf<ChartAnchorPoint?>(null) }
  var lastTapTimeMs by remember { mutableLongStateOf(0L) }
  var lastTapPosition by remember { mutableStateOf(Offset.Zero) }

  val currentAllCandles by rememberUpdatedState(allCandles)
  val currentVisibleCandles by rememberUpdatedState(visibleCandles)
  val currentOverlays by rememberUpdatedState(overlayIndicators)
  val currentWindowStart by rememberUpdatedState(windowStart)
  val currentStart by rememberUpdatedState(startInclusive)
  val currentEnd by rememberUpdatedState(endExclusive)
  val currentPanOffset by rememberUpdatedState(panOffsetFromEnd)
  val currentVisibleCount by rememberUpdatedState(visibleCount)
  val currentPriceZoom by rememberUpdatedState(priceZoomScale)
  val currentPricePan by rememberUpdatedState(pricePanFraction)
  val currentTool by rememberUpdatedState(activeDrawingTool)
  val currentSettings by rememberUpdatedState(drawingSettings)
  val currentDrawings by rememberUpdatedState(drawings)
  val currentSelectedId by rememberUpdatedState(selectedDrawingId)
  val currentInspected by rememberUpdatedState(inspectedLocalIndex)
  val currentIntervalMs by rememberUpdatedState(timeframe.secondsPerCandle.coerceAtLeast(1) * 1000L)

  val axisTextStyle = remember(marketColors.textSecondary) {
    TextStyle(
      color = marketColors.textSecondary,
      fontFamily = RobotoMonoFontFamily,
      fontSize = 10.sp,
    )
  }
  val currentPriceTagStyle = remember(marketColors.textPrimary) {
    TextStyle(
      color = marketColors.textPrimary,
      fontFamily = RobotoMonoFontFamily,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
    )
  }
  val drawingLabelStyle = remember(marketColors.textPrimary) {
    TextStyle(
      color = marketColors.textPrimary,
      fontFamily = RobotoMonoFontFamily,
      fontSize = 9.5.sp,
      fontWeight = FontWeight.SemiBold,
    )
  }

  val priceBounds = remember(
    visibleCandles,
    overlayIndicators,
    startInclusive,
    endExclusive,
    priceZoomScale,
    pricePanFraction,
  ) {
    computeMainPriceBounds(
      visibleCandles = visibleCandles,
      overlayIndicators = overlayIndicators,
      startInclusive = startInclusive,
      endExclusive = endExclusive,
      priceZoomScale = priceZoomScale,
      pricePanFraction = pricePanFraction,
    )
  }

  Canvas(
    modifier = modifier
      .pointerInput(Unit) {
        awaitPointerEventScope {
          while (true) {
            val event = awaitPointerEvent()
            if (currentAllCandles.isEmpty()) continue
            val rightAxisWidth = 68.dp.toPx()
            val leftPadding = 6.dp.toPx()
            val topPadding = 10.dp.toPx()
            val bottomAxisHeight = 20.dp.toPx()
            val plotWidth = (size.width - rightAxisWidth - leftPadding).coerceAtLeast(1f)
            val plotHeight = (size.height - bottomAxisHeight - topPadding).coerceAtLeast(1f)
            val slotCount = currentVisibleCount.coerceAtLeast(1)

            when (event.type) {
              PointerEventType.Move -> {
                val pos = event.changes.firstOrNull()?.position
                if (pos != null && pos.x <= leftPadding + plotWidth) {
                  val ratio = ((pos.x - leftPadding) / plotWidth).coerceIn(0f, 1f)
                  onLiveCrosshairChange(ratio, pos.y)
                  val slotIdx = (ratio * (slotCount - 1)).roundToInt().coerceIn(0, slotCount - 1)
                  val globalIdx = currentWindowStart + slotIdx
                  onInspectGlobalIndexChange(if (globalIdx in currentAllCandles.indices) globalIdx else null)
                  if (pendingTapAnchor != null) {
                    hoverAnchor = offsetToChartAnchor(
                      offset = pos,
                      allCandles = currentAllCandles,
                      visibleCandles = currentVisibleCandles,
                      overlayIndicators = currentOverlays,
                      windowStart = currentWindowStart,
                      startInclusive = currentStart,
                      endExclusive = currentEnd,
                      visibleCount = currentVisibleCount,
                      priceZoomScale = currentPriceZoom,
                      pricePanFraction = currentPricePan,
                      intervalMs = currentIntervalMs,
                      leftPadding = leftPadding,
                      topPadding = topPadding,
                      plotWidth = plotWidth,
                      plotHeight = plotHeight,
                      magnetEnabled = currentSettings.magnetEnabled,
                      magnetSnapPx = 40.dp.toPx(),
                    )
                  }
                } else {
                  onLiveCrosshairChange(null, null)
                  hoverAnchor = null
                }
              }

              PointerEventType.Exit -> {
                onLiveCrosshairChange(null, null)
                hoverAnchor = null
              }

              PointerEventType.Scroll -> {
                val delta = event.changes.firstOrNull()?.scrollDelta ?: Offset.Zero
                if (delta.y != 0f) {
                  val zoomFactor = if (delta.y < 0f) 1.15f else 0.87f
                  val maxCandles = max(10, currentAllCandles.size)
                  val nextCount = (currentVisibleCount / zoomFactor).roundToInt().coerceIn(5, maxCandles)
                  onVisibleCountChange(nextCount)
                }
                if (delta.x != 0f) {
                  val minOff = -(currentVisibleCount - 3).coerceAtLeast(12)
                  val maxOff = (currentAllCandles.size - 5).coerceAtLeast(0)
                  val shift = (-delta.x * 4f).roundToInt()
                  onPanOffsetChange((currentPanOffset + shift).coerceIn(minOff, maxOff))
                }
              }

              else -> Unit
            }
          }
        }
      }
      .pointerInput(Unit) {
        awaitEachGesture {
          val firstDown = awaitFirstDown(requireUnconsumed = false)
          if (currentVisibleCandles.isEmpty()) return@awaitEachGesture

          val rightAxisWidth = 68.dp.toPx()
          val leftPadding = 6.dp.toPx()
          val topPadding = 10.dp.toPx()
          val bottomAxisHeight = 20.dp.toPx()
          val plotWidth = (size.width - rightAxisWidth - leftPadding).coerceAtLeast(1f)
          val plotHeight = (size.height - bottomAxisHeight - topPadding).coerceAtLeast(1f)
          val magnetSnapPx = 42.dp.toPx()
          val handleRadiusPx = 22.dp.toPx()
          val hitThresholdPx = 20.dp.toPx()

          fun globalIndexAtX(x: Float): Int? {
            val slotCount = currentVisibleCount.coerceAtLeast(1)
            val clamped = (x - leftPadding).coerceIn(0f, plotWidth)
            val slot = if (slotCount <= 1) 0 else ((clamped / plotWidth) * (slotCount - 1)).roundToInt()
            val g = currentWindowStart + slot
            return if (g in currentAllCandles.indices) g else null
          }

          fun offsetToAnchor(offset: Offset, useMagnet: Boolean): ChartAnchorPoint {
            return offsetToChartAnchor(
              offset = offset,
              allCandles = currentAllCandles,
              visibleCandles = currentVisibleCandles,
              overlayIndicators = currentOverlays,
              windowStart = currentWindowStart,
              startInclusive = currentStart,
              endExclusive = currentEnd,
              visibleCount = currentVisibleCount,
              priceZoomScale = currentPriceZoom,
              pricePanFraction = currentPricePan,
              intervalMs = currentIntervalMs,
              leftPadding = leftPadding,
              topPadding = topPadding,
              plotWidth = plotWidth,
              plotHeight = plotHeight,
              magnetEnabled = useMagnet,
              magnetSnapPx = magnetSnapPx,
            )
          }

          val boundsNow = computeMainPriceBounds(
            currentVisibleCandles,
            currentOverlays,
            currentStart,
            currentEnd,
            currentPriceZoom,
            currentPricePan,
          )
          val slotCountNow = currentVisibleCount.coerceAtLeast(1)
          val stepWidthNow = plotWidth / slotCountNow
          fun anchorToScreen(anchor: ChartAnchorPoint): Offset {
            val gFloat = findGlobalFloatIndex(currentAllCandles, anchor.timeMillis, currentIntervalMs)
            val localFloat = gFloat - currentWindowStart
            val x = leftPadding + localFloat * stepWidthNow + stepWidthNow / 2f
            val ratio = ((anchor.price - boundsNow.paddedMin) / boundsNow.priceRange).toFloat()
            val y = topPadding + plotHeight * (1f - ratio)
            return Offset(x, y)
          }

          val startPos = firstDown.position
          val nowMs = System.currentTimeMillis()
          val isDoubleTapStart = (nowMs - lastTapTimeMs) < 300L &&
            (startPos - lastTapPosition).getDistance() < 48.dp.toPx()
          val startedOnPriceAxis = startPos.x >= leftPadding + plotWidth
          if (!startedOnPriceAxis) {
            val ratio = ((startPos.x - leftPadding) / plotWidth).coerceIn(0f, 1f)
            onLiveCrosshairChange(ratio, startPos.y)
            onInspectGlobalIndexChange(globalIndexAtX(startPos.x))
          }

          var totalMovePx = 0f
          var dragAccumX = 0f
          var multiTouchUsed = false
          val toolAtStart = currentTool
          val settingsAtStart = currentSettings
          var workingOffset = currentPanOffset
          var workingVisibleCount = currentVisibleCount.toFloat()
          var workingPriceZoom = currentPriceZoom
          var workingPricePan = currentPricePan

          val useMagnetForTool = settingsAtStart.magnetEnabled &&
            toolAtStart != DrawingTool.PAN &&
            toolAtStart != DrawingTool.ZOOM &&
            toolAtStart != DrawingTool.BRUSH
          val startAnchor = offsetToAnchor(startPos, useMagnetForTool)
          val rawStartAnchor = offsetToAnchor(startPos, false)

          // Check if dragging handle or body of an already selected drawing in PAN mode
          var editDragMode: DrawingDragTarget? = null
          if (
            toolAtStart == DrawingTool.PAN &&
            !startedOnPriceAxis &&
            !settingsAtStart.drawingsLocked &&
            !settingsAtStart.drawingsHidden
          ) {
            val sel = currentDrawings.firstOrNull { it.id == currentSelectedId }
            if (sel != null && !sel.locked) {
              editDragMode = findDrawingDragTarget(
                tap = startPos,
                drawing = sel,
                anchorToScreen = ::anchorToScreen,
                leftPadding = leftPadding,
                topPadding = topPadding,
                plotWidth = plotWidth,
                plotHeight = plotHeight,
                priceRange = boundsNow.priceRange,
                handleRadiusPx = handleRadiusPx,
                bodyHitPx = hitThresholdPx,
              )
            }
          }

          val brushPoints = mutableListOf<ChartAnchorPoint>()
          if (toolAtStart == DrawingTool.BRUSH && !startedOnPriceAxis) {
            brushPoints.add(rawStartAnchor)
          }

          val pendingAtStart = pendingTapAnchor
          if (
            toolAtStart != DrawingTool.PAN &&
            toolAtStart != DrawingTool.ZOOM &&
            toolAtStart != DrawingTool.TEXT &&
            !startedOnPriceAxis &&
            !isDoubleTapStart
          ) {
            val initialStart = pendingAtStart ?: startAnchor
            val initialEnd = startAnchor
            val initialDraft = buildToolDraft(
              id = UUID.randomUUID().toString().take(8),
              tool = toolAtStart,
              start = initialStart,
              end = initialEnd,
              brushPoints = brushPoints,
              priceRange = boundsNow.priceRange,
            )
            draftDrawing = initialDraft
            if (toolAtStart == DrawingTool.RULER) {
              onUpdateRuler(initialDraft)
            }
          }

          while (true) {
            val event = awaitPointerEvent()
            val pressedChanges = event.changes.filter { it.pressed }
            if (pressedChanges.isEmpty()) {
              break
            }

            if (pressedChanges.size >= 2) {
              multiTouchUsed = true
              draftDrawing = null
              editDragMode = null
              onLiveCrosshairChange(null, null)
              val p0 = pressedChanges[0]
              val p1 = pressedChanges[1]
              val prevXSpan = abs(p0.previousPosition.x - p1.previousPosition.x)
              val currXSpan = abs(p0.position.x - p1.position.x)
              val prevYSpan = abs(p0.previousPosition.y - p1.previousPosition.y)
              val currYSpan = abs(p0.position.y - p1.position.y)

              val overallZoom = event.calculateZoom()
              val minTouchSep = 20.dp.toPx()
              val xZoom = if (prevXSpan > minTouchSep && currXSpan > minTouchSep) {
                (currXSpan / prevXSpan).coerceIn(0.75f, 1.35f)
              } else {
                overallZoom
              }
              val yZoom = if (prevYSpan > minTouchSep && currYSpan > minTouchSep) {
                (currYSpan / prevYSpan).coerceIn(0.75f, 1.35f)
              } else {
                1f
              }

              val maxCandles = max(10, currentAllCandles.size).toFloat()
              if (abs(xZoom - 1f) > 0.004f) {
                workingVisibleCount = (workingVisibleCount / xZoom).coerceIn(5f, maxCandles)
                onVisibleCountChange(workingVisibleCount.roundToInt())
              }
              if (abs(yZoom - 1f) > 0.004f) {
                workingPriceZoom = (workingPriceZoom * yZoom).coerceIn(0.35f, 15f)
                onPriceZoomChange(workingPriceZoom)
              }

              val pan = event.calculatePan()
              if (abs(pan.x) > 0.5f) {
                dragAccumX += pan.x
                val stepWidth = (plotWidth / currentVisibleCount.coerceAtLeast(1)).coerceAtLeast(4f)
                val shift = (dragAccumX / stepWidth).toInt()
                if (shift != 0) {
                  val minOff = -(workingVisibleCount.roundToInt() - 3).coerceAtLeast(12)
                  val maxOff = (currentAllCandles.size - 5).coerceAtLeast(0)
                  workingOffset = (workingOffset + shift).coerceIn(minOff, maxOff)
                  dragAccumX -= shift * stepWidth
                  onPanOffsetChange(workingOffset)
                }
              }
              event.changes.forEach { it.consume() }
              continue
            }

            val change = pressedChanges.first()
            if (change.positionChanged()) {
              val delta = change.position - change.previousPosition
              totalMovePx += abs(delta.x) + abs(delta.y)
              change.consume()

              if (!startedOnPriceAxis && change.position.x <= leftPadding + plotWidth) {
                val ratio = ((change.position.x - leftPadding) / plotWidth).coerceIn(0f, 1f)
                onLiveCrosshairChange(ratio, change.position.y)
                onInspectGlobalIndexChange(globalIndexAtX(change.position.x))
              }

              when {
                // 1. Dragging vertically on the right price axis zooms price scale directly!
                startedOnPriceAxis -> {
                  val factor = exp((-delta.y / 140.dp.toPx()).toDouble()).toFloat()
                  workingPriceZoom = (workingPriceZoom * factor).coerceIn(0.35f, 15f)
                  onPriceZoomChange(workingPriceZoom)
                }

                // 2. Editing a selected drawing handle or body in PAN mode
                editDragMode != null -> {
                  val dragMode = editDragMode!!
                  val snappedCursor = offsetToAnchor(change.position, settingsAtStart.magnetEnabled)
                  val rawCursor = offsetToAnchor(change.position, false)
                  val updated = applyDrawingDrag(
                    original = dragMode.original,
                    kind = dragMode.kind,
                    snappedCursor = snappedCursor,
                    rawCursor = rawCursor,
                    dragStartRaw = rawStartAnchor,
                    priceRange = boundsNow.priceRange,
                  )
                  onUpdateDrawing(updated)
                }

                // 3. One-finger Zoom mode OR Double-Tap-and-Drag zooms both candles & price closer!
                toolAtStart == DrawingTool.ZOOM || (toolAtStart == DrawingTool.PAN && isDoubleTapStart) -> {
                  val verticalFactor = exp((-delta.y / 160.dp.toPx()).toDouble()).toFloat()
                  val horizFactor = exp((delta.x / 220.dp.toPx()).toDouble()).toFloat()
                  val combinedFactor = verticalFactor * horizFactor
                  val maxCandles = max(10, currentAllCandles.size).toFloat()
                  workingVisibleCount = (workingVisibleCount / combinedFactor).coerceIn(5f, maxCandles)
                  workingPriceZoom = (workingPriceZoom * verticalFactor).coerceIn(0.35f, 15f)
                  onVisibleCountChange(workingVisibleCount.roundToInt())
                  onPriceZoomChange(workingPriceZoom)
                }

                // 4. Standard Pan mode: 1-finger horizontal pan (including into future right space!) + vertical price pan
                toolAtStart == DrawingTool.PAN -> {
                  dragAccumX += delta.x
                  val stepWidth = (plotWidth / currentVisibleCount.coerceAtLeast(1)).coerceAtLeast(4f)
                  val shift = (dragAccumX / stepWidth).toInt()
                  if (shift != 0) {
                    val minOff = -(currentVisibleCount - 3).coerceAtLeast(12)
                    val maxOff = (currentAllCandles.size - 5).coerceAtLeast(0)
                    workingOffset = (workingOffset + shift).coerceIn(minOff, maxOff)
                    dragAccumX -= shift * stepWidth
                    onPanOffsetChange(workingOffset)
                  }
                  if (abs(workingPriceZoom - 1f) > 0.04f || abs(workingPricePan) > 0.01f) {
                    workingPricePan = (workingPricePan + (delta.y / plotHeight) / workingPriceZoom)
                      .coerceIn(-2.5f, 2.5f)
                    onPricePanChange(workingPricePan)
                  }
                }

                // 5. Brush freehand stroke
                toolAtStart == DrawingTool.BRUSH -> {
                  val nextPt = offsetToAnchor(change.position, false)
                  if (brushPoints.isEmpty() ||
                    abs(anchorToScreen(brushPoints.last()).x - change.position.x) +
                    abs(anchorToScreen(brushPoints.last()).y - change.position.y) >= 4f
                  ) {
                    brushPoints.add(nextPt)
                  }
                  draftDrawing = buildToolDraft(
                    id = draftDrawing?.id ?: UUID.randomUUID().toString().take(8),
                    tool = DrawingTool.BRUSH,
                    start = brushPoints.first(),
                    end = brushPoints.last(),
                    brushPoints = brushPoints.toList(),
                    priceRange = boundsNow.priceRange,
                  )
                }

                // 6. Ruler or geometric 2-point drawing tools
                else -> {
                  val endAnchor = offsetToAnchor(change.position, useMagnetForTool)
                  val baseStart = pendingAtStart ?: startAnchor
                  val updated = buildToolDraft(
                    id = draftDrawing?.id ?: UUID.randomUUID().toString().take(8),
                    tool = toolAtStart,
                    start = baseStart,
                    end = endAnchor,
                    brushPoints = emptyList(),
                    priceRange = boundsNow.priceRange,
                  )
                  draftDrawing = updated
                  if (toolAtStart == DrawingTool.RULER) {
                    onUpdateRuler(updated)
                  }
                }
              }
            }
          }

          // Finger lifted
          val finalDraft = draftDrawing
          draftDrawing = null
          if (!multiTouchUsed) {
            val isTap = totalMovePx < viewConfiguration.touchSlop
            if (isTap) {
              if (startedOnPriceAxis && isDoubleTapStart) {
                onResetPriceView()
                onLiveCrosshairChange(null, null)
                lastTapTimeMs = 0L
              } else {
                lastTapTimeMs = nowMs
                lastTapPosition = startPos
                when (toolAtStart) {
                  DrawingTool.PAN -> {
                    val tappedDrawing = if (!settingsAtStart.drawingsHidden) {
                      currentDrawings.lastOrNull { drawing ->
                        findDrawingDragTarget(
                          tap = startPos,
                          drawing = drawing,
                          anchorToScreen = ::anchorToScreen,
                          leftPadding = leftPadding,
                          topPadding = topPadding,
                          plotWidth = plotWidth,
                          plotHeight = plotHeight,
                          priceRange = boundsNow.priceRange,
                          handleRadiusPx = handleRadiusPx,
                          bodyHitPx = hitThresholdPx,
                        ) != null
                      }
                    } else {
                      null
                    }
                    if (tappedDrawing != null) {
                      onSelectDrawing(tappedDrawing.id)
                      onInspectGlobalIndexChange(null)
                      onLiveCrosshairChange(null, null)
                    } else if (currentSelectedId != null) {
                      onSelectDrawing(null)
                      onLiveCrosshairChange(null, null)
                    } else {
                      val tappedGlobal = globalIndexAtX(startPos.x)
                      val currentGlobal = currentInspected?.let { currentStart + it }
                      val nextGlobal = if (currentGlobal == tappedGlobal) null else tappedGlobal
                      onInspectGlobalIndexChange(nextGlobal)
                      if (nextGlobal == null) {
                        onLiveCrosshairChange(null, null)
                      }
                    }
                  }

                  DrawingTool.ZOOM -> {
                    val tappedGlobal = globalIndexAtX(startPos.x)
                    val currentGlobal = currentInspected?.let { currentStart + it }
                    val nextGlobal = if (currentGlobal == tappedGlobal) null else tappedGlobal
                    onInspectGlobalIndexChange(nextGlobal)
                    if (nextGlobal == null) {
                      onLiveCrosshairChange(null, null)
                    }
                  }

                  DrawingTool.HORIZONTAL_LINE, DrawingTool.VERTICAL_LINE -> {
                    onLiveCrosshairChange(null, null)
                    pendingTapAnchor = null
                    if (finalDraft != null) {
                      onCreateDrawing(finalDraft.copy(start = finalDraft.end))
                    }
                  }

                  DrawingTool.TEXT -> {
                    onLiveCrosshairChange(null, null)
                    pendingTapAnchor = null
                    if (!startedOnPriceAxis) {
                      onRequestTextAnnotation(startAnchor)
                    }
                  }

                  DrawingTool.RULER -> {
                    onLiveCrosshairChange(null, null)
                    if (pendingAtStart == null) {
                      pendingTapAnchor = startAnchor
                    } else {
                      val finished = buildToolDraft(
                        id = UUID.randomUUID().toString().take(8),
                        tool = DrawingTool.RULER,
                        start = pendingAtStart,
                        end = startAnchor,
                        brushPoints = emptyList(),
                        priceRange = boundsNow.priceRange,
                      )
                      pendingTapAnchor = null
                      onUpdateRuler(finished)
                    }
                  }

                  DrawingTool.BRUSH -> {
                    onLiveCrosshairChange(null, null)
                  }

                  // TradingView 2-Tap placement for 2-point tools!
                  else -> {
                    if (pendingAtStart == null) {
                      pendingTapAnchor = startAnchor
                      hoverAnchor = startAnchor
                    } else {
                      val finished = buildToolDraft(
                        id = UUID.randomUUID().toString().take(8),
                        tool = toolAtStart,
                        start = pendingAtStart,
                        end = startAnchor,
                        brushPoints = emptyList(),
                        priceRange = boundsNow.priceRange,
                      )
                      pendingTapAnchor = null
                      hoverAnchor = null
                      onLiveCrosshairChange(null, null)
                      onCreateDrawing(finished)
                    }
                  }
                }
              }
            } else {
              lastTapTimeMs = 0L
              onLiveCrosshairChange(null, null)
              if (editDragMode != null) {
                // Already updated live via onUpdateDrawing
              } else {
                when (toolAtStart) {
                  DrawingTool.HORIZONTAL_LINE, DrawingTool.VERTICAL_LINE -> if (finalDraft != null) {
                    pendingTapAnchor = null
                    onCreateDrawing(finalDraft.copy(start = finalDraft.end))
                  }
                  DrawingTool.RULER -> if (finalDraft != null) {
                    pendingTapAnchor = null
                    onUpdateRuler(finalDraft)
                  }
                  DrawingTool.BRUSH -> if (finalDraft != null && finalDraft.points.size >= 2) {
                    pendingTapAnchor = null
                    onCreateDrawing(finalDraft)
                  }
                  DrawingTool.PAN, DrawingTool.ZOOM, DrawingTool.TEXT -> Unit
                  else -> if (finalDraft != null) {
                    pendingTapAnchor = null
                    hoverAnchor = null
                    onCreateDrawing(finalDraft)
                  }
                }
              }
            }
          } else {
            onLiveCrosshairChange(null, null)
          }
        }
      },
  ) {
    if (visibleCandles.isEmpty()) return@Canvas

    val rightAxisWidth = 68.dp.toPx()
    val bottomAxisHeight = 20.dp.toPx()
    val topPadding = 10.dp.toPx()
    val leftPadding = 6.dp.toPx()

    val plotWidth = (size.width - rightAxisWidth - leftPadding).coerceAtLeast(1f)
    val plotHeight = (size.height - bottomAxisHeight - topPadding).coerceAtLeast(1f)

    val paddedMin = priceBounds.paddedMin
    val paddedMax = priceBounds.paddedMax
    val priceRange = priceBounds.priceRange

    fun priceToY(price: Double): Float {
      val ratio = ((price - paddedMin) / priceRange).toFloat()
      return topPadding + plotHeight * (1f - ratio)
    }

    val slotCount = visibleCount.coerceAtLeast(1)
    val stepWidth = plotWidth / slotCount
    val intervalMs = timeframe.secondsPerCandle.coerceAtLeast(1) * 1000L

    fun timeToX(timeMillis: Long): Float {
      val globalFloatIdx = findGlobalFloatIndex(allCandles, timeMillis, intervalMs)
      val localFloatIdx = globalFloatIdx - windowStart
      return leftPadding + localFloatIdx * stepWidth + stepWidth / 2f
    }

    // Subtle divider highlighting interactive right price axis
    drawLine(
      color = marketColors.divider,
      start = Offset(leftPadding + plotWidth, topPadding),
      end = Offset(leftPadding + plotWidth, topPadding + plotHeight),
      strokeWidth = 0.8.dp.toPx(),
    )

    val gridSteps = 4
    for (step in 0..gridSteps) {
      val fraction = step.toFloat() / gridSteps
      val y = topPadding + plotHeight * fraction
      drawLine(
        color = marketColors.divider,
        start = Offset(leftPadding, y),
        end = Offset(leftPadding + plotWidth, y),
        strokeWidth = 0.8.dp.toPx(),
      )
      val priceAtLine = paddedMax - priceRange * fraction
      val measured = textMeasurer.measure(formatNumericPrice(priceAtLine), axisTextStyle)
      drawText(
        textLayoutResult = measured,
        topLeft = Offset(
          x = leftPadding + plotWidth + 5.dp.toPx(),
          y = (y - measured.size.height / 2f).coerceIn(
            0f,
            (size.height - bottomAxisHeight).coerceAtLeast(0f),
          ),
        ),
      )
    }

    val verticalTicks = 4
    for (t in 1 until verticalTicks) {
      val slot = (slotCount * t / verticalTicks).coerceIn(0, slotCount - 1)
      val x = leftPadding + slot * stepWidth + stepWidth / 2f
      drawLine(
        color = marketColors.divider.copy(alpha = 0.6f),
        start = Offset(x, topPadding),
        end = Offset(x, topPadding + plotHeight),
        strokeWidth = 0.7.dp.toPx(),
      )
      val globalApprox = windowStart + slot
      val tickTimeMillis = when {
        globalApprox in allCandles.indices -> allCandles[globalApprox].openTimeMillis
        globalApprox > allCandles.lastIndex -> {
          allCandles.last().openTimeMillis + (globalApprox - allCandles.lastIndex) * intervalMs
        }
        else -> {
          allCandles.first().openTimeMillis + globalApprox * intervalMs
        }
      }
      val timeText = timeFormatter.format(Date(tickTimeMillis))
      val measuredTime = textMeasurer.measure(timeText, axisTextStyle)
      drawText(
        textLayoutResult = measuredTime,
        topLeft = Offset(
          x = (x - measuredTime.size.width / 2f).coerceIn(
            leftPadding,
            (leftPadding + plotWidth - measuredTime.size.width).coerceAtLeast(leftPadding),
          ),
          y = topPadding + plotHeight + 3.dp.toPx(),
        ),
      )
    }

    val allToDraw = buildList {
      if (!drawingSettings.drawingsHidden) {
        addAll(drawings)
      }
      val activeRulerShown = activeRuler
      if (activeRulerShown != null) {
        add(activeRulerShown)
      } else if (draftDrawing != null) {
        add(draftDrawing!!)
      } else if (pendingTapAnchor != null && activeDrawingTool != DrawingTool.PAN && activeDrawingTool != DrawingTool.ZOOM) {
        add(
          buildToolDraft(
            id = "pending_preview",
            tool = activeDrawingTool,
            start = pendingTapAnchor!!,
            end = hoverAnchor ?: pendingTapAnchor!!,
            brushPoints = emptyList(),
            priceRange = priceRange,
          ),
        )
      }
    }

    clipRect(
      left = leftPadding,
      top = topPadding,
      right = leftPadding + plotWidth,
      bottom = topPadding + plotHeight,
    ) {
      overlayIndicators.forEach { computed ->
        if (isPriceScaleIndicator(computed)) {
          computed.series.filterIsInstance<IndicatorSeries.BandFill>().forEach { band ->
            drawBandFill(
              band = band,
              windowStart = windowStart,
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              valueToY = ::priceToY,
            )
          }
        }
      }

      val leadingSlots = startInclusive - windowStart
      when (chartStyle) {
        ChartStyle.CANDLES -> {
          val candleBodyWidth = max(2.dp.toPx(), stepWidth * 0.66f)
          val wickStroke = max(1.dp.toPx(), stepWidth * 0.14f).coerceAtMost(2.5.dp.toPx())
          visibleCandles.forEachIndexed { index, candle ->
            val slot = leadingSlots + index
            val centerX = leftPadding + slot * stepWidth + stepWidth / 2f
            val candleColor = if (candle.isBullish) marketColors.gainPill else marketColors.lossPill
            val highY = priceToY(candle.high)
            val lowY = priceToY(candle.low)
            val openY = priceToY(candle.open)
            val closeY = priceToY(candle.close)

            drawLine(
              color = candleColor,
              start = Offset(centerX, highY),
              end = Offset(centerX, lowY),
              strokeWidth = wickStroke,
              cap = StrokeCap.Round,
            )

            val bodyTop = minOf(openY, closeY)
            val bodyBottom = maxOf(openY, closeY)
            val bodyHeight = max(1.6.dp.toPx(), bodyBottom - bodyTop)
            drawRect(
              color = candleColor,
              topLeft = Offset(centerX - candleBodyWidth / 2f, bodyTop),
              size = Size(candleBodyWidth, bodyHeight),
            )
          }
        }

        ChartStyle.AREA -> {
          val linePath = Path()
          val areaPath = Path()
          visibleCandles.forEachIndexed { index, candle ->
            val slot = leadingSlots + index
            val x = leftPadding + slot * stepWidth + stepWidth / 2f
            val y = priceToY(candle.close)
            if (index == 0) {
              linePath.moveTo(x, y)
              areaPath.moveTo(x, topPadding + plotHeight)
              areaPath.lineTo(x, y)
            } else {
              linePath.lineTo(x, y)
              areaPath.lineTo(x, y)
            }
            if (index == visibleCandles.lastIndex) {
              areaPath.lineTo(x, topPadding + plotHeight)
              areaPath.close()
            }
          }
          drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
              colors = listOf(
                marketColors.accentCyan.copy(alpha = 0.28f),
                marketColors.accentCyan.copy(alpha = 0.02f),
              ),
              startY = topPadding,
              endY = topPadding + plotHeight,
            ),
          )
          drawPath(
            path = linePath,
            color = marketColors.accentCyan,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
        }
      }

      overlayIndicators.forEach { computed ->
        if (isPriceScaleIndicator(computed)) {
          computed.series.forEach { series ->
            when (series) {
              is IndicatorSeries.Line -> drawLineSeries(
                series = series,
                windowStart = windowStart,
                startInclusive = startInclusive,
                endExclusive = endExclusive,
                leftPadding = leftPadding,
                stepWidth = stepWidth,
                valueToY = ::priceToY,
              )
              is IndicatorSeries.Dots -> drawDotsSeries(
                series = series,
                windowStart = windowStart,
                startInclusive = startInclusive,
                endExclusive = endExclusive,
                leftPadding = leftPadding,
                stepWidth = stepWidth,
                valueToY = ::priceToY,
              )
              else -> Unit
            }
          }
        } else {
          val (indMin, indMax) = computeIndicatorRange(computed, startInclusive, endExclusive)
          val indRange = (indMax - indMin).coerceAtLeast(1e-9)
          val normTop = topPadding + plotHeight * 0.56f
          val normHeight = plotHeight * 0.40f
          val normY: (Double) -> Float = { v ->
            val r = ((v - indMin) / indRange).toFloat().coerceIn(0f, 1f)
            normTop + normHeight * (1f - r)
          }
          computed.series.forEach { series ->
            when (series) {
              is IndicatorSeries.Line -> drawLineSeries(
                series = series,
                windowStart = windowStart,
                startInclusive = startInclusive,
                endExclusive = endExclusive,
                leftPadding = leftPadding,
                stepWidth = stepWidth,
                valueToY = normY,
              )
              is IndicatorSeries.Histogram -> drawHistogramSeries(
                series = series,
                windowStart = windowStart,
                startInclusive = startInclusive,
                endExclusive = endExclusive,
                leftPadding = leftPadding,
                stepWidth = stepWidth,
                baselineY = normY(0.0).coerceIn(normTop, normTop + normHeight),
                valueToY = normY,
                alpha = 0.45f,
              )
              is IndicatorSeries.Area -> drawAreaSeries(
                series = series,
                windowStart = windowStart,
                startInclusive = startInclusive,
                endExclusive = endExclusive,
                leftPadding = leftPadding,
                stepWidth = stepWidth,
                valueToY = normY,
                alphaScale = 0.55f,
              )
              else -> Unit
            }
          }
        }
      }

      allToDraw.forEach { drawing ->
        val isSelected = !drawingSettings.drawingsLocked && drawing.id == selectedDrawingId
        drawChartDrawing(
          drawing = drawing,
          isSelected = isSelected,
          leftPadding = leftPadding,
          topPadding = topPadding,
          plotWidth = plotWidth,
          plotHeight = plotHeight,
          intervalMs = intervalMs,
          priceRange = priceRange,
          timeToX = ::timeToX,
          priceToY = ::priceToY,
          textMeasurer = textMeasurer,
          labelStyle = drawingLabelStyle,
          gainColor = marketColors.gainPill,
          lossColor = marketColors.lossPill,
          boxBgColor = marketColors.headerBackground,
          accentCyan = marketColors.accentCyan,
        )
      }

      pendingTapAnchor?.let { anchor ->
        val ax = timeToX(anchor.timeMillis)
        val ay = priceToY(anchor.price)
        drawCircle(
          color = marketColors.accentCyan.copy(alpha = 0.25f),
          radius = 10.dp.toPx(),
          center = Offset(ax, ay),
        )
        drawCircle(
          color = Color.White,
          radius = 4.5.dp.toPx(),
          center = Offset(ax, ay),
        )
        drawCircle(
          color = marketColors.accentCyan,
          radius = 4.5.dp.toPx(),
          center = Offset(ax, ay),
          style = Stroke(width = 2.dp.toPx()),
        )
      }
    }

    // Right-axis price tags for Horizontal Lines
    allToDraw.filter { it.tool == DrawingTool.HORIZONTAL_LINE }.forEach { hLine ->
      val y = priceToY(hLine.end.price)
      if (y in topPadding..(topPadding + plotHeight)) {
        val label = formatNumericPrice(hLine.end.price)
        val measured = textMeasurer.measure(label, currentPriceTagStyle)
        val tagH = measured.size.height + 4.dp.toPx()
        val tagY = (y - tagH / 2f).coerceIn(
          topPadding,
          (topPadding + plotHeight - tagH).coerceAtLeast(topPadding),
        )
        drawRoundRect(
          color = Color(hLine.colorHex),
          topLeft = Offset(leftPadding + plotWidth + 3.dp.toPx(), tagY),
          size = Size(rightAxisWidth - 6.dp.toPx(), tagH),
          cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
        drawText(
          textLayoutResult = measured,
          topLeft = Offset(leftPadding + plotWidth + 7.dp.toPx(), tagY + 2.dp.toPx()),
        )
      }
    }

    // Bottom-axis time tags for Vertical Lines
    allToDraw.filter { it.tool == DrawingTool.VERTICAL_LINE }.forEach { vLine ->
      val x = timeToX(vLine.end.timeMillis)
      if (x in leftPadding..(leftPadding + plotWidth)) {
        val label = timeFormatter.format(Date(vLine.end.timeMillis))
        val measured = textMeasurer.measure(label, currentPriceTagStyle)
        val tagW = measured.size.width + 10.dp.toPx()
        val tagH = measured.size.height + 3.dp.toPx()
        val tagX = (x - tagW / 2f).coerceIn(
          leftPadding,
          (leftPadding + plotWidth - tagW).coerceAtLeast(leftPadding),
        )
        val tagY = topPadding + plotHeight + 1.5.dp.toPx()
        drawRoundRect(
          color = Color(vLine.colorHex),
          topLeft = Offset(tagX, tagY),
          size = Size(tagW, tagH),
          cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
        drawText(
          textLayoutResult = measured,
          topLeft = Offset(tagX + 5.dp.toPx(), tagY + 1.5.dp.toPx()),
        )
      }
    }

    // Latest close line & pill
    val latestCandle = visibleCandles.last()
    val currentY = priceToY(latestCandle.close).coerceIn(topPadding, topPadding + plotHeight)
    val currentColor = if (latestCandle.isBullish) marketColors.gainPill else marketColors.lossPill
    drawLine(
      color = currentColor.copy(alpha = 0.85f),
      start = Offset(leftPadding, currentY),
      end = Offset(leftPadding + plotWidth, currentY),
      strokeWidth = 1.dp.toPx(),
      pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
    )

    val latestLabel = formatNumericPrice(latestCandle.close)
    val measuredLatest = textMeasurer.measure(latestLabel, currentPriceTagStyle)
    val tagHeight = measuredLatest.size.height + 6.dp.toPx()
    val tagY = (currentY - tagHeight / 2f).coerceIn(
      topPadding,
      (topPadding + plotHeight - tagHeight).coerceAtLeast(topPadding),
    )
    drawRoundRect(
      color = currentColor,
      topLeft = Offset(leftPadding + plotWidth + 3.dp.toPx(), tagY),
      size = Size(rightAxisWidth - 6.dp.toPx(), tagHeight),
      cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
    )
    drawText(
      textLayoutResult = measuredLatest,
      topLeft = Offset(leftPadding + plotWidth + 7.dp.toPx(), tagY + 3.dp.toPx()),
    )

    val crosshairData: Triple<Float, Float, Pair<Double, Long>>? = when {
      liveCrosshairPlotXRatio != null && liveCrosshairMainY != null -> {
        val cx = (leftPadding + liveCrosshairPlotXRatio * plotWidth).coerceIn(leftPadding, leftPadding + plotWidth)
        val cy = liveCrosshairMainY.coerceIn(topPadding, topPadding + plotHeight)
        val slotFloat = (cx - leftPadding - stepWidth / 2f) / stepWidth
        val globalFloat = windowStart + slotFloat
        val cursorTimeMs = when {
          globalFloat <= 0f -> allCandles.first().openTimeMillis + (globalFloat * intervalMs).toLong()
          globalFloat >= allCandles.lastIndex -> {
            allCandles.last().openTimeMillis + ((globalFloat - allCandles.lastIndex) * intervalMs).toLong()
          }
          else -> {
            val lo = floor(globalFloat.toDouble()).toInt().coerceIn(0, (allCandles.lastIndex - 1).coerceAtLeast(0))
            val hi = (lo + 1).coerceAtMost(allCandles.lastIndex)
            val frac = globalFloat - lo
            allCandles[lo].openTimeMillis + ((allCandles[hi].openTimeMillis - allCandles[lo].openTimeMillis) * frac).toLong()
          }
        }
        val cursorPrice = paddedMax - priceRange * ((cy - topPadding) / plotHeight)
        Triple(cx, cy, cursorPrice to cursorTimeMs)
      }

      inspectedLocalIndex != null && inspectedLocalIndex in visibleCandles.indices -> {
        val inspected = visibleCandles[inspectedLocalIndex]
        val slot = (startInclusive - windowStart) + inspectedLocalIndex
        val cx = (leftPadding + slot * stepWidth + stepWidth / 2f).coerceIn(leftPadding, leftPadding + plotWidth)
        val cy = priceToY(inspected.close).coerceIn(topPadding, topPadding + plotHeight)
        Triple(cx, cy, inspected.close to inspected.openTimeMillis)
      }

      else -> null
    }

    if (crosshairData != null) {
      val (cx, cy, priceAndTime) = crosshairData
      val (cursorPrice, cursorTimeMs) = priceAndTime
      val dotted = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 3.5.dp.toPx()), 0f)
      val crosshairColor = marketColors.textSecondary.copy(alpha = 0.88f)
      drawLine(
        color = crosshairColor,
        start = Offset(cx, topPadding),
        end = Offset(cx, topPadding + plotHeight),
        strokeWidth = 1.dp.toPx(),
        pathEffect = dotted,
      )
      drawLine(
        color = crosshairColor,
        start = Offset(leftPadding, cy),
        end = Offset(leftPadding + plotWidth, cy),
        strokeWidth = 1.dp.toPx(),
        pathEffect = dotted,
      )
      drawCircle(
        color = marketColors.textPrimary.copy(alpha = 0.92f),
        radius = 2.6.dp.toPx(),
        center = Offset(cx, cy),
      )

      // Right price-axis crosshair badge
      val crossPriceLabel = formatNumericPrice(cursorPrice)
      val measuredCrossPrice = textMeasurer.measure(crossPriceLabel, currentPriceTagStyle)
      val crossPriceH = measuredCrossPrice.size.height + 5.dp.toPx()
      val crossPriceY = (cy - crossPriceH / 2f).coerceIn(
        topPadding,
        (topPadding + plotHeight - crossPriceH).coerceAtLeast(topPadding),
      )
      drawRoundRect(
        color = marketColors.tabSurface,
        topLeft = Offset(leftPadding + plotWidth + 3.dp.toPx(), crossPriceY),
        size = Size(rightAxisWidth - 6.dp.toPx(), crossPriceH),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
      )
      drawRoundRect(
        color = marketColors.border,
        topLeft = Offset(leftPadding + plotWidth + 3.dp.toPx(), crossPriceY),
        size = Size(rightAxisWidth - 6.dp.toPx(), crossPriceH),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        style = Stroke(width = 0.8.dp.toPx()),
      )
      drawText(
        textLayoutResult = measuredCrossPrice,
        topLeft = Offset(leftPadding + plotWidth + 7.dp.toPx(), crossPriceY + 2.5.dp.toPx()),
      )

      // Bottom time-axis crosshair badge
      val crossTimeLabel = timeFormatter.format(Date(cursorTimeMs))
      val measuredCrossTime = textMeasurer.measure(crossTimeLabel, currentPriceTagStyle)
      val crossTimeW = measuredCrossTime.size.width + 10.dp.toPx()
      val crossTimeH = measuredCrossTime.size.height + 3.dp.toPx()
      val crossTimeX = (cx - crossTimeW / 2f).coerceIn(
        leftPadding,
        (leftPadding + plotWidth - crossTimeW).coerceAtLeast(leftPadding),
      )
      val crossTimeY = topPadding + plotHeight + 1.5.dp.toPx()
      drawRoundRect(
        color = marketColors.tabSurface,
        topLeft = Offset(crossTimeX, crossTimeY),
        size = Size(crossTimeW, crossTimeH),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
      )
      drawRoundRect(
        color = marketColors.border,
        topLeft = Offset(crossTimeX, crossTimeY),
        size = Size(crossTimeW, crossTimeH),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        style = Stroke(width = 0.8.dp.toPx()),
      )
      drawText(
        textLayoutResult = measuredCrossTime,
        topLeft = Offset(crossTimeX + 5.dp.toPx(), crossTimeY + 1.5.dp.toPx()),
      )
    }
  }
}

private fun findGlobalFloatIndex(
  candles: List<KlineCandle>,
  timeMillis: Long,
  intervalMs: Long,
): Float {
  if (candles.isEmpty()) return 0f
  if (timeMillis <= candles.first().openTimeMillis) {
    return (timeMillis - candles.first().openTimeMillis).toFloat() / intervalMs.toFloat()
  }
  if (timeMillis >= candles.last().openTimeMillis) {
    return candles.lastIndex + (timeMillis - candles.last().openTimeMillis).toFloat() / intervalMs.toFloat()
  }
  var lo = 0
  var hi = candles.lastIndex
  while (lo <= hi) {
    val mid = (lo + hi) ushr 1
    val t = candles[mid].openTimeMillis
    when {
      t == timeMillis -> return mid.toFloat()
      t < timeMillis -> lo = mid + 1
      else -> hi = mid - 1
    }
  }
  val prev = (lo - 1).coerceIn(0, candles.lastIndex - 1)
  val next = prev + 1
  val span = (candles[next].openTimeMillis - candles[prev].openTimeMillis).coerceAtLeast(1L)
  return prev + (timeMillis - candles[prev].openTimeMillis).toFloat() / span.toFloat()
}

private fun offsetToChartAnchor(
  offset: Offset,
  allCandles: List<KlineCandle>,
  visibleCandles: List<KlineCandle>,
  overlayIndicators: List<ComputedIndicator>,
  windowStart: Int,
  startInclusive: Int,
  endExclusive: Int,
  visibleCount: Int,
  priceZoomScale: Float,
  pricePanFraction: Float,
  intervalMs: Long,
  leftPadding: Float,
  topPadding: Float,
  plotWidth: Float,
  plotHeight: Float,
  magnetEnabled: Boolean,
  magnetSnapPx: Float,
): ChartAnchorPoint {
  val slotCount = visibleCount.coerceAtLeast(1)
  val stepWidth = plotWidth / slotCount
  val localFloatIdx = (offset.x - leftPadding - stepWidth / 2f) / stepWidth
  val globalFloatIdx = windowStart + localFloatIdx
  val timeMillis = when {
    allCandles.isEmpty() -> System.currentTimeMillis()
    globalFloatIdx <= 0f -> allCandles.first().openTimeMillis + (globalFloatIdx * intervalMs).toLong()
    globalFloatIdx >= allCandles.lastIndex -> {
      allCandles.last().openTimeMillis + ((globalFloatIdx - allCandles.lastIndex) * intervalMs).toLong()
    }
    else -> {
      val lo = floor(globalFloatIdx.toDouble()).toInt().coerceIn(0, (allCandles.lastIndex - 1).coerceAtLeast(0))
      val hi = (lo + 1).coerceAtMost(allCandles.lastIndex)
      val frac = globalFloatIdx - lo
      val t0 = allCandles[lo].openTimeMillis
      val t1 = allCandles[hi].openTimeMillis
      t0 + ((t1 - t0) * frac).toLong()
    }
  }
  val boundsNow = computeMainPriceBounds(
    visibleCandles,
    overlayIndicators,
    startInclusive,
    endExclusive,
    priceZoomScale,
    pricePanFraction,
  )
  val ratio = ((offset.y - topPadding) / plotHeight).coerceIn(-0.25f, 1.25f)
  val rawPrice = boundsNow.paddedMax - boundsNow.priceRange * ratio

  if (!magnetEnabled || allCandles.isEmpty()) {
    return ChartAnchorPoint(timeMillis = timeMillis, price = rawPrice)
  }

  val nearestIdx = globalFloatIdx.roundToInt()
  if (nearestIdx !in allCandles.indices) {
    return ChartAnchorPoint(timeMillis = timeMillis, price = rawPrice)
  }
  val candle = allCandles[nearestIdx]
  val candleScreenX = leftPadding + (nearestIdx - windowStart) * stepWidth + stepWidth / 2f
  if (abs(candleScreenX - offset.x) > magnetSnapPx * 1.4f) {
    return ChartAnchorPoint(timeMillis = timeMillis, price = rawPrice)
  }

  fun priceScreenY(p: Double): Float {
    val r = ((p - boundsNow.paddedMin) / boundsNow.priceRange).toFloat()
    return topPadding + plotHeight * (1f - r)
  }

  val ohlc = listOf(candle.high, candle.low, candle.open, candle.close)
  var bestPrice = rawPrice
  var bestDist = magnetSnapPx
  for (candidate in ohlc) {
    val dist = abs(priceScreenY(candidate) - offset.y)
    if (dist <= bestDist) {
      bestDist = dist
      bestPrice = candidate
    }
  }
  val snappedTime = if (bestDist < magnetSnapPx) candle.openTimeMillis else timeMillis
  return ChartAnchorPoint(timeMillis = snappedTime, price = bestPrice)
}

private fun defaultStopPrice(tool: DrawingTool, entry: Double, target: Double, priceRange: Double): Double {
  val minDelta = max(priceRange * 0.03, abs(entry) * 0.002)
  return when (tool) {
    DrawingTool.LONG_POSITION -> {
      val gainSpan = max(abs(target - entry), minDelta)
      entry - gainSpan * 0.5
    }
    DrawingTool.SHORT_POSITION -> {
      val gainSpan = max(abs(entry - target), minDelta)
      entry + gainSpan * 0.5
    }
    else -> entry
  }
}

private fun buildToolDraft(
  id: String,
  tool: DrawingTool,
  start: ChartAnchorPoint,
  end: ChartAnchorPoint,
  brushPoints: List<ChartAnchorPoint>,
  priceRange: Double,
): ChartDrawing {
  val colorHex = when (tool) {
    DrawingTool.RULER -> 0xFFF5B731
    DrawingTool.LONG_POSITION -> 0xFF0ECB81
    DrawingTool.SHORT_POSITION -> 0xFFF6465D
    else -> 0xFF2CC5D3
  }
  val resolvedEnd = when (tool) {
    DrawingTool.LONG_POSITION -> {
      if (end.price <= start.price && abs(end.price - start.price) < priceRange * 0.008) {
        end.copy(price = start.price + max(priceRange * 0.06, abs(start.price) * 0.004))
      } else {
        end
      }
    }
    DrawingTool.SHORT_POSITION -> {
      if (end.price >= start.price && abs(end.price - start.price) < priceRange * 0.008) {
        end.copy(price = start.price - max(priceRange * 0.06, abs(start.price) * 0.004))
      } else {
        end
      }
    }
    else -> end
  }
  val stop = if (tool == DrawingTool.LONG_POSITION || tool == DrawingTool.SHORT_POSITION) {
    defaultStopPrice(tool, start.price, resolvedEnd.price, priceRange)
  } else {
    null
  }
  return ChartDrawing(
    id = id,
    tool = tool,
    start = start,
    end = resolvedEnd,
    colorHex = colorHex,
    points = brushPoints,
    stopPrice = stop,
  )
}

private enum class DragHandleKind {
  START,
  END,
  STOP,
  BODY,
}

private data class DrawingDragTarget(
  val original: ChartDrawing,
  val kind: DragHandleKind,
)

private fun distanceToSegment(p: Offset, a: Offset, b: Offset): Float {
  val dx = b.x - a.x
  val dy = b.y - a.y
  val lenSq = dx * dx + dy * dy
  if (lenSq <= 1e-4f) return (p - a).getDistance()
  val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
  val proj = Offset(a.x + t * dx, a.y + t * dy)
  return (p - proj).getDistance()
}

private fun findDrawingDragTarget(
  tap: Offset,
  drawing: ChartDrawing,
  anchorToScreen: (ChartAnchorPoint) -> Offset,
  leftPadding: Float,
  topPadding: Float,
  plotWidth: Float,
  plotHeight: Float,
  priceRange: Double,
  handleRadiusPx: Float,
  bodyHitPx: Float,
): DrawingDragTarget? {
  val p1 = anchorToScreen(drawing.start)
  val p2 = anchorToScreen(drawing.end)
  return when (drawing.tool) {
    DrawingTool.HORIZONTAL_LINE -> {
      val handle = Offset(leftPadding + plotWidth * 0.5f, p2.y)
      when {
        (tap - handle).getDistance() <= handleRadiusPx -> DrawingDragTarget(drawing, DragHandleKind.END)
        abs(tap.y - p2.y) <= bodyHitPx -> DrawingDragTarget(drawing, DragHandleKind.BODY)
        else -> null
      }
    }

    DrawingTool.VERTICAL_LINE -> {
      val handle = Offset(p2.x, topPadding + plotHeight * 0.5f)
      when {
        (tap - handle).getDistance() <= handleRadiusPx -> DrawingDragTarget(drawing, DragHandleKind.END)
        abs(tap.x - p2.x) <= bodyHitPx -> DrawingDragTarget(drawing, DragHandleKind.BODY)
        else -> null
      }
    }

    DrawingTool.TREND_LINE -> {
      when {
        (tap - p1).getDistance() <= handleRadiusPx -> DrawingDragTarget(drawing, DragHandleKind.START)
        (tap - p2).getDistance() <= handleRadiusPx -> DrawingDragTarget(drawing, DragHandleKind.END)
        distanceToSegment(tap, p1, p2) <= bodyHitPx -> DrawingDragTarget(drawing, DragHandleKind.BODY)
        else -> null
      }
    }

    DrawingTool.RAY -> {
      val dx = p2.x - p1.x
      val dy = p2.y - p1.y
      val rayEnd = if (abs(dx) < 0.5f && abs(dy) < 0.5f) {
        Offset(leftPadding + plotWidth, p1.y)
      } else {
        val scale = max(plotWidth, plotHeight) * 4f / max(abs(dx), abs(dy))
        Offset(p1.x + dx * scale, p1.y + dy * scale)
      }
      when {
        (tap - p1).getDistance() <= handleRadiusPx -> DrawingDragTarget(drawing, DragHandleKind.START)
        (tap - p2).getDistance() <= handleRadiusPx -> DrawingDragTarget(drawing, DragHandleKind.END)
        distanceToSegment(tap, p1, rayEnd) <= bodyHitPx -> DrawingDragTarget(drawing, DragHandleKind.BODY)
        else -> null
      }
    }

    DrawingTool.RECTANGLE, DrawingTool.FIB_RETRACEMENT -> {
      val left = min(p1.x, p2.x)
      val right = max(p1.x, p2.x)
      val top = min(p1.y, p2.y)
      val bottom = max(p1.y, p2.y)
      when {
        (tap - p1).getDistance() <= handleRadiusPx -> DrawingDragTarget(drawing, DragHandleKind.START)
        (tap - p2).getDistance() <= handleRadiusPx -> DrawingDragTarget(drawing, DragHandleKind.END)
        tap.x in (left - bodyHitPx)..(right + bodyHitPx) &&
          tap.y in (top - bodyHitPx)..(bottom + bodyHitPx) -> DrawingDragTarget(drawing, DragHandleKind.BODY)
        else -> null
      }
    }

    DrawingTool.LONG_POSITION, DrawingTool.SHORT_POSITION -> {
      val sl = drawing.stopPrice ?: defaultStopPrice(drawing.tool, drawing.start.price, drawing.end.price, priceRange)
      val slScreen = anchorToScreen(ChartAnchorPoint(drawing.start.timeMillis, sl))
      val left = min(p1.x, p2.x)
      val right = max(p1.x, p2.x)
      val top = minOf(p1.y, p2.y, slScreen.y)
      val bottom = maxOf(p1.y, p2.y, slScreen.y)
      when {
        (tap - p1).getDistance() <= handleRadiusPx -> DrawingDragTarget(drawing, DragHandleKind.START)
        (tap - p2).getDistance() <= handleRadiusPx -> DrawingDragTarget(drawing, DragHandleKind.END)
        (tap - slScreen).getDistance() <= handleRadiusPx -> DrawingDragTarget(drawing, DragHandleKind.STOP)
        tap.x in (left - bodyHitPx)..(right + bodyHitPx) &&
          tap.y in (top - bodyHitPx)..(bottom + bodyHitPx) -> DrawingDragTarget(drawing, DragHandleKind.BODY)
        else -> null
      }
    }

    DrawingTool.BRUSH -> {
      val pts = drawing.points.map(anchorToScreen)
      val hit = pts.indices.any { idx ->
        if (idx == 0) (tap - pts[0]).getDistance() <= bodyHitPx
        else distanceToSegment(tap, pts[idx - 1], pts[idx]) <= bodyHitPx
      }
      if (hit) DrawingDragTarget(drawing, DragHandleKind.BODY) else null
    }

    DrawingTool.TEXT -> {
      if (abs(tap.x - p1.x) <= 72f && abs(tap.y - p1.y) <= 30f) {
        DrawingDragTarget(drawing, DragHandleKind.BODY)
      } else {
        null
      }
    }

    DrawingTool.PAN, DrawingTool.ZOOM, DrawingTool.RULER -> null
  }
}

private fun applyDrawingDrag(
  original: ChartDrawing,
  kind: DragHandleKind,
  snappedCursor: ChartAnchorPoint,
  rawCursor: ChartAnchorPoint,
  dragStartRaw: ChartAnchorPoint,
  priceRange: Double,
): ChartDrawing {
  return when (kind) {
    DragHandleKind.START -> {
      if (original.tool == DrawingTool.LONG_POSITION || original.tool == DrawingTool.SHORT_POSITION) {
        val currentSl = original.stopPrice ?: defaultStopPrice(original.tool, original.start.price, original.end.price, priceRange)
        original.copy(start = snappedCursor, stopPrice = currentSl)
      } else {
        original.copy(start = snappedCursor)
      }
    }

    DragHandleKind.END -> {
      if (original.tool == DrawingTool.HORIZONTAL_LINE || original.tool == DrawingTool.VERTICAL_LINE) {
        original.copy(start = snappedCursor, end = snappedCursor)
      } else {
        original.copy(end = snappedCursor)
      }
    }

    DragHandleKind.STOP -> {
      original.copy(stopPrice = snappedCursor.price)
    }

    DragHandleKind.BODY -> {
      val dt = rawCursor.timeMillis - dragStartRaw.timeMillis
      val dp = rawCursor.price - dragStartRaw.price
      original.copy(
        start = ChartAnchorPoint(original.start.timeMillis + dt, original.start.price + dp),
        end = ChartAnchorPoint(original.end.timeMillis + dt, original.end.price + dp),
        stopPrice = original.stopPrice?.let { it + dp },
        points = original.points.map { pt -> ChartAnchorPoint(pt.timeMillis + dt, pt.price + dp) },
      )
    }
  }
}

private fun DrawScope.drawSelectionHandle(center: Offset, borderColor: Color) {
  drawCircle(color = Color.White, radius = 5.dp.toPx(), center = center)
  drawCircle(color = borderColor, radius = 5.dp.toPx(), center = center, style = Stroke(width = 2.dp.toPx()))
}

private fun DrawScope.drawChartDrawing(
  drawing: ChartDrawing,
  isSelected: Boolean,
  leftPadding: Float,
  topPadding: Float,
  plotWidth: Float,
  plotHeight: Float,
  intervalMs: Long,
  priceRange: Double,
  timeToX: (Long) -> Float,
  priceToY: (Double) -> Float,
  textMeasurer: TextMeasurer,
  labelStyle: TextStyle,
  gainColor: Color,
  lossColor: Color,
  boxBgColor: Color,
  accentCyan: Color,
) {
  val x1 = timeToX(drawing.start.timeMillis)
  val y1 = priceToY(drawing.start.price)
  val x2 = timeToX(drawing.end.timeMillis)
  val y2 = priceToY(drawing.end.price)
  val strokeColor = Color(drawing.colorHex)
  val strokePx = if (isSelected) 2.2.dp.toPx() else 1.8.dp.toPx()

  when (drawing.tool) {
    DrawingTool.HORIZONTAL_LINE -> {
      drawLine(
        color = strokeColor,
        start = Offset(leftPadding, y2),
        end = Offset(leftPadding + plotWidth, y2),
        strokeWidth = strokePx,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
      )
      if (isSelected) {
        drawSelectionHandle(Offset(leftPadding + plotWidth * 0.5f, y2), strokeColor)
      }
    }

    DrawingTool.VERTICAL_LINE -> {
      drawLine(
        color = strokeColor,
        start = Offset(x2, topPadding),
        end = Offset(x2, topPadding + plotHeight),
        strokeWidth = strokePx,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
      )
      if (isSelected) {
        drawSelectionHandle(Offset(x2, topPadding + plotHeight * 0.5f), strokeColor)
      }
    }

    DrawingTool.TREND_LINE -> {
      drawLine(
        color = strokeColor,
        start = Offset(x1, y1),
        end = Offset(x2, y2),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      if (isSelected) {
        drawSelectionHandle(Offset(x1, y1), strokeColor)
        drawSelectionHandle(Offset(x2, y2), strokeColor)
      } else {
        drawCircle(color = strokeColor, radius = 3.2.dp.toPx(), center = Offset(x1, y1))
        drawCircle(color = strokeColor, radius = 3.2.dp.toPx(), center = Offset(x2, y2))
      }
    }

    DrawingTool.RAY -> {
      val dx = x2 - x1
      val dy = y2 - y1
      val endPoint = if (abs(dx) < 0.5f && abs(dy) < 0.5f) {
        Offset(leftPadding + plotWidth, y1)
      } else {
        val scale = max(plotWidth, plotHeight) * 4f / max(abs(dx), abs(dy))
        Offset(x1 + dx * scale, y1 + dy * scale)
      }
      drawLine(
        color = strokeColor,
        start = Offset(x1, y1),
        end = endPoint,
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      if (isSelected) {
        drawSelectionHandle(Offset(x1, y1), strokeColor)
        drawSelectionHandle(Offset(x2, y2), strokeColor)
      } else {
        drawCircle(color = strokeColor, radius = 3.2.dp.toPx(), center = Offset(x1, y1))
        drawCircle(color = strokeColor, radius = 2.8.dp.toPx(), center = Offset(x2, y2))
      }
    }

    DrawingTool.FIB_RETRACEMENT -> {
      val left = min(x1, x2)
      val right = max(x1, x2).let { if (it - left < 24f) left + 90f else it }
      val fibLevels = listOf(
        0.0 to Color(0xFF787B86),
        0.236 to Color(0xFFF44336),
        0.382 to Color(0xFFFF9800),
        0.5 to Color(0xFF4CAF50),
        0.618 to Color(0xFF00BCD4),
        0.786 to Color(0xFF2196F3),
        1.0 to Color(0xFF9C27B0),
      )
      val diff = drawing.end.price - drawing.start.price
      val levelYs = fibLevels.map { (lvl, clr) ->
        val priceAtLevel = drawing.end.price - diff * lvl
        Triple(lvl, clr, priceToY(priceAtLevel) to priceAtLevel)
      }
      for (i in 0 until levelYs.lastIndex) {
        val yA = levelYs[i].third.first
        val yB = levelYs[i + 1].third.first
        val bandTop = min(yA, yB)
        val bandH = abs(yB - yA)
        drawRect(
          color = levelYs[i + 1].second.copy(alpha = 0.08f),
          topLeft = Offset(left, bandTop),
          size = Size(right - left, bandH),
        )
      }
      drawLine(
        color = strokeColor.copy(alpha = 0.65f),
        start = Offset(x1, y1),
        end = Offset(x2, y2),
        strokeWidth = 1.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
      )
      levelYs.forEach { (lvl, clr, yAndPrice) ->
        val (ly, pVal) = yAndPrice
        drawLine(
          color = clr.copy(alpha = 0.9f),
          start = Offset(left, ly),
          end = Offset(right, ly),
          strokeWidth = 1.2.dp.toPx(),
        )
        val lbl = "${String.format(Locale.US, "%.3f", lvl).trimEnd('0').trimEnd('.')} (${formatNumericPrice(pVal)})"
        val measured = textMeasurer.measure(lbl, labelStyle.copy(color = clr, fontSize = 8.5.sp))
        drawText(
          textLayoutResult = measured,
          topLeft = Offset(left + 3.dp.toPx(), ly - measured.size.height - 1.dp.toPx()),
        )
      }
      if (isSelected) {
        drawSelectionHandle(Offset(x1, y1), accentCyan)
        drawSelectionHandle(Offset(x2, y2), accentCyan)
      }
    }

    DrawingTool.LONG_POSITION, DrawingTool.SHORT_POSITION -> {
      val entryPrice = drawing.start.price
      val tpPrice = drawing.end.price
      val slPrice = drawing.stopPrice ?: defaultStopPrice(drawing.tool, entryPrice, tpPrice, priceRange)
      val boxLeft = min(x1, x2)
      val boxRight = max(x1, x2).let { if (it - boxLeft < 40f) boxLeft + 110f else it }
      val boxWidth = boxRight - boxLeft
      val entryY = priceToY(entryPrice)
      val tpY = priceToY(tpPrice)
      val slY = priceToY(slPrice)

      // Profit Zone (Green)
      drawRect(
        color = gainColor.copy(alpha = 0.22f),
        topLeft = Offset(boxLeft, min(entryY, tpY)),
        size = Size(boxWidth, max(2f, abs(tpY - entryY))),
      )
      drawRect(
        color = gainColor.copy(alpha = 0.75f),
        topLeft = Offset(boxLeft, min(entryY, tpY)),
        size = Size(boxWidth, max(2f, abs(tpY - entryY))),
        style = Stroke(width = 1.dp.toPx()),
      )

      // Loss Zone (Red)
      drawRect(
        color = lossColor.copy(alpha = 0.22f),
        topLeft = Offset(boxLeft, min(entryY, slY)),
        size = Size(boxWidth, max(2f, abs(slY - entryY))),
      )
      drawRect(
        color = lossColor.copy(alpha = 0.75f),
        topLeft = Offset(boxLeft, min(entryY, slY)),
        size = Size(boxWidth, max(2f, abs(slY - entryY))),
        style = Stroke(width = 1.dp.toPx()),
      )

      // Entry line
      drawLine(
        color = Color.White.copy(alpha = 0.9f),
        start = Offset(boxLeft, entryY),
        end = Offset(boxRight, entryY),
        strokeWidth = 1.5.dp.toPx(),
      )

      val reward = abs(tpPrice - entryPrice)
      val risk = abs(entryPrice - slPrice).coerceAtLeast(1e-12)
      val rr = reward / risk
      val tpPct = if (entryPrice != 0.0) (reward / entryPrice) * 100.0 else 0.0
      val slPct = if (entryPrice != 0.0) (abs(entryPrice - slPrice) / entryPrice) * 100.0 else 0.0
      val summary = "R:R ${String.format(Locale.US, "%.2f", rr)}  +${String.format(Locale.US, "%.1f", tpPct)}% / -${String.format(Locale.US, "%.1f", slPct)}%"
      val measured = textMeasurer.measure(summary, labelStyle.copy(color = Color.White, fontSize = 8.5.sp))
      val tagW = measured.size.width + 10.dp.toPx()
      val tagH = measured.size.height + 4.dp.toPx()
      drawRoundRect(
        color = boxBgColor.copy(alpha = 0.92f),
        topLeft = Offset(boxLeft + 4.dp.toPx(), entryY - tagH / 2f),
        size = Size(tagW, tagH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
      )
      drawText(
        textLayoutResult = measured,
        topLeft = Offset(boxLeft + 9.dp.toPx(), entryY - tagH / 2f + 2.dp.toPx()),
      )

      if (isSelected) {
        drawSelectionHandle(Offset(x1, entryY), accentCyan)
        drawSelectionHandle(Offset(x2, tpY), gainColor)
        drawSelectionHandle(Offset(x1, slY), lossColor)
      }
    }

    DrawingTool.BRUSH -> {
      val pts = drawing.points
      if (pts.size >= 2) {
        val path = Path().apply {
          moveTo(timeToX(pts.first().timeMillis), priceToY(pts.first().price))
          for (i in 1 until pts.size) {
            lineTo(timeToX(pts[i].timeMillis), priceToY(pts[i].price))
          }
        }
        drawPath(
          path = path,
          color = strokeColor,
          style = Stroke(width = if (isSelected) 3.dp.toPx() else 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        if (isSelected) {
          drawSelectionHandle(Offset(timeToX(pts.first().timeMillis), priceToY(pts.first().price)), strokeColor)
          drawSelectionHandle(Offset(timeToX(pts.last().timeMillis), priceToY(pts.last().price)), strokeColor)
        }
      }
    }

    DrawingTool.RECTANGLE -> {
      val left = min(x1, x2)
      val top = min(y1, y2)
      val width = max(2f, abs(x2 - x1))
      val height = max(2f, abs(y2 - y1))
      drawRect(
        color = strokeColor.copy(alpha = 0.14f),
        topLeft = Offset(left, top),
        size = Size(width, height),
      )
      drawRect(
        color = strokeColor,
        topLeft = Offset(left, top),
        size = Size(width, height),
        style = Stroke(width = strokePx),
      )
      if (isSelected) {
        drawSelectionHandle(Offset(x1, y1), strokeColor)
        drawSelectionHandle(Offset(x2, y2), strokeColor)
      }
    }

    DrawingTool.TEXT -> {
      val display = drawing.text.ifBlank { "Texto" }
      val measured = textMeasurer.measure(display, labelStyle.copy(color = strokeColor, fontSize = 11.5.sp))
      val padX = 7.dp.toPx()
      val padY = 4.dp.toPx()
      val w = measured.size.width + padX * 2f
      val h = measured.size.height + padY * 2f
      drawRoundRect(
        color = boxBgColor.copy(alpha = 0.88f),
        topLeft = Offset(x1 - w / 2f, y1 - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
      )
      drawRoundRect(
        color = if (isSelected) accentCyan else strokeColor.copy(alpha = 0.65f),
        topLeft = Offset(x1 - w / 2f, y1 - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        style = Stroke(width = if (isSelected) 1.5.dp.toPx() else 0.9.dp.toPx()),
      )
      drawText(
        textLayoutResult = measured,
        topLeft = Offset(x1 - w / 2f + padX, y1 - h / 2f + padY),
      )
    }

    DrawingTool.RULER -> {
      val left = min(x1, x2)
      val right = max(x1, x2)
      val top = min(y1, y2)
      val bottom = max(y1, y2)
      val width = max(2f, right - left)
      val height = max(2f, bottom - top)
      val priceDiff = drawing.end.price - drawing.start.price
      val pctDiff = if (drawing.start.price != 0.0) {
        (priceDiff / drawing.start.price) * 100.0
      } else {
        0.0
      }
      val isPositive = priceDiff >= 0.0
      val toneColor = if (isPositive) gainColor else lossColor

      drawRect(
        color = toneColor.copy(alpha = 0.16f),
        topLeft = Offset(left, top),
        size = Size(width, height),
      )
      drawRect(
        color = toneColor.copy(alpha = 0.7f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        style = Stroke(width = 1.dp.toPx()),
      )
      drawLine(
        color = toneColor,
        start = Offset(x1, y1),
        end = Offset(x2, y2),
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
      )
      drawCircle(color = toneColor, radius = 3.5.dp.toPx(), center = Offset(x1, y1))
      drawCircle(color = toneColor, radius = 3.5.dp.toPx(), center = Offset(x2, y2))

      val durationMs = abs(drawing.end.timeMillis - drawing.start.timeMillis)
      val barCount = (durationMs / intervalMs.coerceAtLeast(1L)).toInt().coerceAtLeast(1)
      val sign = if (isPositive) "+" else ""
      val diffLine = "$sign${formatNumericPrice(priceDiff)} ($sign${String.format(Locale.US, "%.2f", pctDiff)}%)"
      val timeLine = "$barCount velas • ${formatDurationCompact(durationMs)}"
      val measured = textMeasurer.measure(
        text = "$diffLine\n$timeLine",
        style = labelStyle.copy(color = Color.White),
      )
      val padX = 8.dp.toPx()
      val padY = 5.dp.toPx()
      val boxW = measured.size.width + padX * 2f
      val boxH = measured.size.height + padY * 2f
      val boxLeft = ((left + right - boxW) / 2f)
        .coerceIn(leftPadding + 4.dp.toPx(), (leftPadding + plotWidth - boxW - 4.dp.toPx()).coerceAtLeast(leftPadding + 4.dp.toPx()))
      val preferredTop = if (isPositive) top - boxH - 6.dp.toPx() else bottom + 6.dp.toPx()
      val boxTop = preferredTop.coerceIn(
        topPadding + 4.dp.toPx(),
        (topPadding + plotHeight - boxH - 4.dp.toPx()).coerceAtLeast(topPadding + 4.dp.toPx()),
      )
      drawRoundRect(
        color = boxBgColor.copy(alpha = 0.92f),
        topLeft = Offset(boxLeft, boxTop),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
      )
      drawRoundRect(
        color = toneColor.copy(alpha = 0.85f),
        topLeft = Offset(boxLeft, boxTop),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 1.dp.toPx()),
      )
      drawText(
        textLayoutResult = measured,
        topLeft = Offset(boxLeft + padX, boxTop + padY),
      )
    }

    DrawingTool.PAN, DrawingTool.ZOOM -> Unit
  }
}

private fun formatDurationCompact(millis: Long): String {
  val totalSec = (millis / 1000L).coerceAtLeast(0L)
  val days = totalSec / 86_400L
  val hours = (totalSec % 86_400L) / 3_600L
  val mins = (totalSec % 3_600L) / 60L
  val secs = totalSec % 60L
  return when {
    days > 0 -> "${days}d ${hours}h"
    hours > 0 -> "${hours}h ${mins}m"
    mins > 0 -> "${mins}m ${secs}s"
    else -> "${secs}s"
  }
}

@Composable
private fun IndicatorPaneBlock(
  groupIndicators: List<ComputedIndicator>,
  windowStart: Int,
  startInclusive: Int,
  endExclusive: Int,
  slotCount: Int,
  totalCandleCount: Int,
  panOffsetFromEnd: Int,
  inspectedSlot: Int?,
  liveCrosshairPlotXRatio: Float?,
  activeDrawingTool: DrawingTool,
  onPanOffsetChange: (Int) -> Unit,
  onVisibleCountChange: (Int) -> Unit,
  onInspectGlobalIndexChange: (Int?) -> Unit,
  onLiveCrosshairXRatioChange: (Float?) -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onMoveToOverlay: () -> Unit,
  onMoveOtherSide: () -> Unit,
  otherSideLabel: String,
  onRequestMount: () -> Unit,
  onSplitPane: () -> Unit,
  onEdit: (IndicatorConfig) -> Unit,
  onOpenSettings: () -> Unit,
  onRemove: () -> Unit,
  textMeasurer: TextMeasurer,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  val primary = groupIndicators.first()
  var menuExpanded by remember { mutableStateOf(false) }

  val activeGlobalIdx = remember(inspectedSlot, windowStart, endExclusive) {
    val g = inspectedSlot?.let { windowStart + it } ?: (endExclusive - 1)
    g.coerceIn(0, (totalCandleCount - 1).coerceAtLeast(0))
  }

  val currentSlotCount by rememberUpdatedState(slotCount)
  val currentWindowStart by rememberUpdatedState(windowStart)
  val currentTotalCandles by rememberUpdatedState(totalCandleCount)
  val currentPanOffset by rememberUpdatedState(panOffsetFromEnd)
  val currentTool by rememberUpdatedState(activeDrawingTool)
  val currentInspectedSlot by rememberUpdatedState(inspectedSlot)

  val axisTextStyle = remember(marketColors.textSecondary) {
    TextStyle(
      color = marketColors.textSecondary,
      fontFamily = RobotoMonoFontFamily,
      fontSize = 9.5.sp,
    )
  }

  Column(
    modifier = modifier.background(marketColors.background),
  ) {
    // Clean, legible Pane Toolbar with direct clickable parameter chips + "Parám." button
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(marketColors.headerBackground.copy(alpha = 0.65f))
        .padding(horizontal = 8.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        groupIndicators.forEach { computed ->
          val readout = extractIndicatorReadout(computed, activeGlobalIdx)
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(4.dp))
              .background(marketColors.tabSurface)
              .border(0.7.dp, marketColors.border, RoundedCornerShape(4.dp))
              .clickable { onEdit(computed.config) }
              .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(computed.config.color),
            )
            Text(
              text = computed.config.titleLabel(),
              color = marketColors.textPrimary,
              fontFamily = InterFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 10.5.sp,
              maxLines = 1,
            )
            if (readout.isNotEmpty()) {
              Text(
                text = readout,
                color = marketColors.accentCyan,
                fontFamily = RobotoMonoFontFamily,
                fontSize = 9.5.sp,
                maxLines = 1,
              )
            }
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = "Modificar parámetros de ${computed.config.type.shortName}",
              tint = marketColors.accentCyan,
              modifier = Modifier.size(11.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(6.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(marketColors.accentCyanTint)
            .border(0.8.dp, marketColors.accentCyan.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            .clickable { onOpenSettings() }
            .padding(horizontal = 6.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = "Parámetros",
            tint = marketColors.accentCyan,
            modifier = Modifier.size(12.dp),
          )
          Text(
            text = "Parám.",
            color = marketColors.accentCyan,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
          )
        }

        PaneMicroAction(
          icon = Icons.Rounded.Layers,
          contentDescription = "Montar indicador encima",
          tint = marketColors.accentCyan,
          onClick = onRequestMount,
        )

        PaneMicroAction(
          icon = Icons.Rounded.MoreVert,
          contentDescription = "Más opciones del panel",
          onClick = { menuExpanded = true },
        )
      }
    }

    if (menuExpanded) {
      AlertDialog(
        onDismissRequest = { menuExpanded = false },
        containerColor = marketColors.headerBackground,
        title = {
          Text(
            text = "Opciones del panel",
            color = marketColors.textPrimary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp,
          )
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (groupIndicators.size > 1) {
              PaneOptionRow(
                icon = Icons.Rounded.CallSplit,
                label = "Separar indicadores",
                tint = marketColors.starGold,
                onClick = {
                  menuExpanded = false
                  onSplitPane()
                },
              )
            }
            PaneOptionRow(
              icon = Icons.Rounded.ArrowUpward,
              label = otherSideLabel,
              tint = marketColors.textPrimary,
              onClick = {
                menuExpanded = false
                onMoveOtherSide()
              },
            )
            PaneOptionRow(
              icon = Icons.Rounded.VerticalAlignCenter,
              label = "Mover sobre gráfico",
              tint = marketColors.textPrimary,
              onClick = {
                menuExpanded = false
                onMoveToOverlay()
              },
            )
            PaneOptionRow(
              icon = Icons.Rounded.ArrowUpward,
              label = "Subir orden",
              tint = marketColors.textPrimary,
              onClick = {
                menuExpanded = false
                onMoveUp()
              },
            )
            PaneOptionRow(
              icon = Icons.Rounded.ArrowDownward,
              label = "Bajar orden",
              tint = marketColors.textPrimary,
              onClick = {
                menuExpanded = false
                onMoveDown()
              },
            )
            PaneOptionRow(
              icon = Icons.Rounded.Close,
              label = "Quitar del panel",
              tint = marketColors.lossPill,
              onClick = {
                menuExpanded = false
                onRemove()
              },
            )
          }
        },
        confirmButton = {
          TextButton(onClick = { menuExpanded = false }) {
            Text(
              text = "Cerrar",
              color = marketColors.accentCyan,
              fontFamily = InterFontFamily,
              fontWeight = FontWeight.SemiBold,
            )
          }
        },
      )
    }

    // Shared Canvas for all stacked indicators in this paneGroup (with finger pan, pinch zoom + crosshair sync!)
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              if (currentSlotCount <= 0 || currentTotalCandles <= 0) continue
              val rightAxisWidth = 68.dp.toPx()
              val leftPadding = 6.dp.toPx()
              val plotWidth = (size.width - rightAxisWidth - leftPadding).coerceAtLeast(1f)

              when (event.type) {
                PointerEventType.Move -> {
                  val pos = event.changes.firstOrNull()?.position
                  if (pos != null && pos.x <= leftPadding + plotWidth) {
                    val ratio = ((pos.x - leftPadding) / plotWidth).coerceIn(0f, 1f)
                    onLiveCrosshairXRatioChange(ratio)
                    val slotIdx = (ratio * (currentSlotCount - 1)).roundToInt().coerceIn(0, currentSlotCount - 1)
                    val globalIdx = currentWindowStart + slotIdx
                    onInspectGlobalIndexChange(if (globalIdx in 0 until currentTotalCandles) globalIdx else null)
                  } else {
                    onLiveCrosshairXRatioChange(null)
                  }
                }
                PointerEventType.Exit -> onLiveCrosshairXRatioChange(null)
                else -> Unit
              }
            }
          }
        }
        .pointerInput(Unit) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (currentSlotCount <= 0) return@awaitEachGesture

            val rightAxisWidth = 68.dp.toPx()
            val leftPadding = 6.dp.toPx()
            val plotWidth = (size.width - rightAxisWidth - leftPadding).coerceAtLeast(1f)
            fun slotAtX(x: Float): Int {
              val cnt = currentSlotCount
              if (cnt <= 1) return 0
              val clamped = (x - leftPadding).coerceIn(0f, plotWidth)
              return ((clamped / plotWidth) * (cnt - 1)).roundToInt().coerceIn(0, cnt - 1)
            }

            if (down.position.x <= leftPadding + plotWidth) {
              val ratio = ((down.position.x - leftPadding) / plotWidth).coerceIn(0f, 1f)
              onLiveCrosshairXRatioChange(ratio)
              val g = currentWindowStart + slotAtX(down.position.x)
              onInspectGlobalIndexChange(if (g in 0 until currentTotalCandles) g else null)
            }

            var totalMovePx = 0f
            var dragAccumX = 0f
            var workingOffset = currentPanOffset
            var workingVisibleCount = currentSlotCount.toFloat()

            while (true) {
              val event = awaitPointerEvent()
              val pressed = event.changes.filter { it.pressed }
              if (pressed.isEmpty()) break

              if (pressed.size >= 2) {
                onLiveCrosshairXRatioChange(null)
                val zoom = event.calculateZoom()
                if (abs(zoom - 1f) > 0.005f) {
                  workingVisibleCount = (workingVisibleCount / zoom).coerceIn(5f, max(10, currentTotalCandles).toFloat())
                  onVisibleCountChange(workingVisibleCount.roundToInt())
                }
                event.changes.forEach { it.consume() }
                continue
              }

              val change = pressed.first()
              if (change.positionChanged()) {
                val delta = change.position - change.previousPosition
                totalMovePx += abs(delta.x) + abs(delta.y)
                change.consume()

                if (change.position.x <= leftPadding + plotWidth) {
                  val ratio = ((change.position.x - leftPadding) / plotWidth).coerceIn(0f, 1f)
                  onLiveCrosshairXRatioChange(ratio)
                  val g = currentWindowStart + slotAtX(change.position.x)
                  onInspectGlobalIndexChange(if (g in 0 until currentTotalCandles) g else null)
                }

                dragAccumX += delta.x
                val stepWidth = (plotWidth / currentSlotCount.coerceAtLeast(1)).coerceAtLeast(4f)
                val shift = (dragAccumX / stepWidth).toInt()
                if (shift != 0) {
                  val minOff = -(currentSlotCount - 3).coerceAtLeast(12)
                  val maxOff = (currentTotalCandles - 5).coerceAtLeast(0)
                  workingOffset = (workingOffset + shift).coerceIn(minOff, maxOff)
                  dragAccumX -= shift * stepWidth
                  onPanOffsetChange(workingOffset)
                }
              }
            }

            if (totalMovePx < viewConfiguration.touchSlop) {
              val slot = slotAtX(down.position.x)
              if (currentInspectedSlot == slot) {
                onInspectGlobalIndexChange(null)
                onLiveCrosshairXRatioChange(null)
              } else {
                val g = currentWindowStart + slot
                onInspectGlobalIndexChange(if (g in 0 until currentTotalCandles) g else null)
              }
            } else {
              onLiveCrosshairXRatioChange(null)
            }
          }
        },
    ) {
      if (slotCount <= 0) return@Canvas

      val rightAxisWidth = 68.dp.toPx()
      val leftPadding = 6.dp.toPx()
      val topPadding = 5.dp.toPx()
      val bottomPadding = 5.dp.toPx()
      val plotWidth = (size.width - rightAxisWidth - leftPadding).coerceAtLeast(1f)
      val plotHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(1f)
      val stepWidth = plotWidth / slotCount

      val sharedFixedRange = groupIndicators.map { it.fixedRange }.distinct().let { ranges ->
        if (ranges.size == 1 && ranges.first() != null) ranges.first() else null
      }

      val (primaryMin, primaryMax) = sharedFixedRange
        ?: computeIndicatorRange(primary, startInclusive, endExclusive)
      val isPrimaryBbwp = primary.config.type == com.example.data.model.IndicatorType.BBWP
      val maxLabel = if (isPrimaryBbwp) "100" else formatIndicatorNumber(primaryMax)
      val minLabel = if (isPrimaryBbwp) "0" else formatIndicatorNumber(primaryMin)
      val measuredMax = textMeasurer.measure(maxLabel, axisTextStyle)
      val measuredMin = textMeasurer.measure(minLabel, axisTextStyle)
      drawText(
        textLayoutResult = measuredMax,
        topLeft = Offset(leftPadding + plotWidth + 5.dp.toPx(), topPadding),
      )
      drawText(
        textLayoutResult = measuredMin,
        topLeft = Offset(
          leftPadding + plotWidth + 5.dp.toPx(),
          (size.height - bottomPadding - measuredMin.size.height).coerceAtLeast(topPadding),
        ),
      )

      val sortedByLayer = groupIndicators.sortedBy { ind ->
        when {
          ind.series.any { it is IndicatorSeries.Area } -> 0
          ind.series.any { it is IndicatorSeries.Histogram } -> 1
          else -> 2
        }
      }

      sortedByLayer.forEachIndexed { layerIdx, computed ->
        val (minVal, maxVal) = sharedFixedRange
          ?: computeIndicatorRange(computed, startInclusive, endExclusive)
        val range = (maxVal - minVal).coerceAtLeast(1e-12)
        val valToY: (Double) -> Float = { v ->
          val ratio = ((v - minVal) / range).toFloat()
          topPadding + plotHeight * (1f - ratio)
        }
        val isKoncorde = computed.config.type == com.example.data.model.IndicatorType.KONCORDE
        val isVmcCipher = computed.config.type == com.example.data.model.IndicatorType.VMC_CIPHER_B
        val isBbwp = computed.config.type == com.example.data.model.IndicatorType.BBWP

        // Draw full-height vertical extreme bars behind reference lines and curve, clipped to plot area
        clipRect(left = leftPadding, top = 0f, right = leftPadding + plotWidth, bottom = size.height) {
          computed.series.forEach { series ->
            if (series is IndicatorSeries.VerticalBars) {
              drawVerticalBarsSeries(
                series = series,
                windowStart = windowStart,
                startInclusive = startInclusive,
                endExclusive = endExclusive,
                leftPadding = leftPadding,
                stepWidth = stepWidth,
                topY = 0f,
                bottomY = size.height,
              )
            }
          }
        }

        if (layerIdx == 0) {
          computed.referenceLevels.forEach { level ->
            if (level in minVal..maxVal) {
              val y = valToY(level)
              when {
                isBbwp && level >= 90.0 -> {
                  drawLine(
                    color = Color(0xFFD91E1E).copy(alpha = if (level >= 100.0) 0.90f else 0.72f),
                    start = Offset(leftPadding, y),
                    end = Offset(leftPadding + plotWidth, y),
                    strokeWidth = 0.85.dp.toPx(),
                  )
                }
                isBbwp && level <= 10.0 -> {
                  drawLine(
                    color = Color(0xFF1A4CFF).copy(alpha = if (level <= 0.0) 0.90f else 0.72f),
                    start = Offset(leftPadding, y),
                    end = Offset(leftPadding + plotWidth, y),
                    strokeWidth = 0.85.dp.toPx(),
                  )
                }
                isBbwp && level == 50.0 -> {
                  drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(leftPadding, y),
                    end = Offset(leftPadding + plotWidth, y),
                    strokeWidth = 0.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f),
                  )
                }
                isKoncorde && level == 50.0 -> {
                  drawLine(
                    color = Color(0xFFE6C84C).copy(alpha = 0.85f),
                    start = Offset(leftPadding, y),
                    end = Offset(leftPadding + plotWidth, y),
                    strokeWidth = 0.9.dp.toPx(),
                  )
                }
                isVmcCipher && level == 100.0 -> {
                  drawLine(
                    color = Color.White.copy(alpha = 0.9f),
                    start = Offset(leftPadding, y),
                    end = Offset(leftPadding + plotWidth, y),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx()), 0f),
                  )
                }
                isVmcCipher && (level == 60.0 || level == -60.0) -> {
                  drawLine(
                    color = Color.White.copy(alpha = 0.78f),
                    start = Offset(leftPadding, y),
                    end = Offset(leftPadding + plotWidth, y),
                    strokeWidth = 0.85.dp.toPx(),
                  )
                }
                else -> {
                  drawLine(
                    color = marketColors.border.copy(alpha = 0.7f),
                    start = Offset(leftPadding, y),
                    end = Offset(leftPadding + plotWidth, y),
                    strokeWidth = 0.8.dp.toPx(),
                    pathEffect = if ((isKoncorde || isVmcCipher) && level == 0.0) {
                      null
                    } else {
                      PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                    },
                  )
                }
              }
            }
          }
        }

        val zeroY = valToY(0.0).coerceIn(topPadding, topPadding + plotHeight)
        val histAlpha = 0.94f

        computed.series.forEach { series ->
          when (series) {
            is IndicatorSeries.Area -> drawAreaSeries(
              series = series,
              windowStart = windowStart,
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              valueToY = valToY,
            )
            is IndicatorSeries.Histogram -> drawHistogramSeries(
              series = series,
              windowStart = windowStart,
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              baselineY = zeroY,
              valueToY = valToY,
              alpha = histAlpha,
            )
            is IndicatorSeries.Line -> drawLineSeries(
              series = series,
              windowStart = windowStart,
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              valueToY = valToY,
            )
            is IndicatorSeries.BandFill -> drawBandFill(
              band = series,
              windowStart = windowStart,
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              valueToY = valToY,
            )
            is IndicatorSeries.Dots -> drawDotsSeries(
              series = series,
              windowStart = windowStart,
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              valueToY = valToY,
            )
            is IndicatorSeries.BottomRibbon -> drawBottomRibbon(
              series = series,
              windowStart = windowStart,
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              bottomY = topPadding + plotHeight,
              ribbonHeight = 4.dp.toPx(),
            )
            is IndicatorSeries.VerticalBars -> Unit // Drawn behind reference lines above
            is IndicatorSeries.SpectrumLine -> drawSpectrumLineSeries(
              series = series,
              windowStart = windowStart,
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              valueToY = valToY,
            )
          }
        }
      }

      val crossX: Float? = when {
        liveCrosshairPlotXRatio != null -> {
          (leftPadding + liveCrosshairPlotXRatio * plotWidth).coerceIn(leftPadding, leftPadding + plotWidth)
        }
        inspectedSlot != null && inspectedSlot in 0 until slotCount -> {
          (leftPadding + inspectedSlot * stepWidth + stepWidth / 2f).coerceIn(leftPadding, leftPadding + plotWidth)
        }
        else -> null
      }
      if (crossX != null) {
        drawLine(
          color = marketColors.textSecondary.copy(alpha = 0.88f),
          start = Offset(crossX, 0f),
          end = Offset(crossX, size.height),
          strokeWidth = 1.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 3.5.dp.toPx()), 0f),
        )
      }
    }
  }
}

@Composable
private fun PaneMicroAction(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  tint: Color = LocalMarketColors.current.textSecondary,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(26.dp)
      .clip(RoundedCornerShape(4.dp))
      .clickable { onClick() },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = Modifier.size(15.dp),
    )
  }
}

@Composable
private fun PaneOptionRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(6.dp))
      .clickable { onClick() }
      .padding(horizontal = 8.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(18.dp),
    )
    Text(
      text = label,
      color = tint,
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 14.sp,
    )
  }
}

private fun DrawScope.drawLineSeries(
  series: IndicatorSeries.Line,
  windowStart: Int,
  startInclusive: Int,
  endExclusive: Int,
  leftPadding: Float,
  stepWidth: Float,
  valueToY: (Double) -> Float,
) {
  val path = Path()
  var started = false
  var segmentPointCount = 0
  var lastPoint: Offset? = null
  for (g in startInclusive until endExclusive) {
    val value = series.values.getOrNull(g)
    if (value == null) {
      if (segmentPointCount == 1 && lastPoint != null) {
        drawCircle(
          color = Color(series.colorHex),
          radius = (series.strokeWidthDp * 1.1f).dp.toPx(),
          center = lastPoint,
        )
      }
      started = false
      segmentPointCount = 0
      lastPoint = null
      continue
    }
    val localIdx = g - windowStart
    val x = leftPadding + localIdx * stepWidth + stepWidth / 2f
    val y = valueToY(value)
    val pt = Offset(x, y)
    if (!started) {
      path.moveTo(x, y)
      started = true
      segmentPointCount = 1
    } else {
      path.lineTo(x, y)
      segmentPointCount++
    }
    lastPoint = pt
  }
  if (segmentPointCount == 1 && lastPoint != null) {
    drawCircle(
      color = Color(series.colorHex),
      radius = (series.strokeWidthDp * 1.1f).dp.toPx(),
      center = lastPoint,
    )
  }
  drawPath(
    path = path,
    color = Color(series.colorHex),
    style = Stroke(
      width = series.strokeWidthDp.dp.toPx(),
      cap = StrokeCap.Round,
      join = StrokeJoin.Round,
    ),
  )
}

private fun DrawScope.drawHistogramSeries(
  series: IndicatorSeries.Histogram,
  windowStart: Int,
  startInclusive: Int,
  endExclusive: Int,
  leftPadding: Float,
  stepWidth: Float,
  baselineY: Float,
  valueToY: (Double) -> Float,
  alpha: Float,
) {
  val barWidth = max(1.8.dp.toPx(), stepWidth * 0.65f)
  for (g in startInclusive until endExclusive) {
    val value = series.values.getOrNull(g) ?: continue
    val prev = series.values.getOrNull(g - 1) ?: value
    val isRising = value >= prev
    val colorLong = when {
      value >= 0.0 && isRising -> series.positiveRisingColor
      value >= 0.0 -> series.positiveFallingColor
      isRising -> series.negativeRisingColor
      else -> series.negativeFallingColor
    }
    val localIdx = g - windowStart
    val centerX = leftPadding + localIdx * stepWidth + stepWidth / 2f
    val y = valueToY(value)
    val top = minOf(y, baselineY)
    val height = max(1.2.dp.toPx(), abs(y - baselineY))
    drawRect(
      color = Color(colorLong).copy(alpha = alpha),
      topLeft = Offset(centerX - barWidth / 2f, top),
      size = Size(barWidth, height),
    )
  }
}

internal fun DrawScope.drawDotsSeries(
  series: IndicatorSeries.Dots,
  windowStart: Int,
  startInclusive: Int,
  endExclusive: Int,
  leftPadding: Float,
  stepWidth: Float,
  valueToY: (Double) -> Float,
  radiusScale: Float = 1f,
) {
  val baseRadius = (series.radiusDp * radiusScale).dp.toPx()
  val radius = baseRadius.coerceIn(1.5.dp.toPx(), 4.dp.toPx())
  val color = Color(series.colorHex)
  for (g in startInclusive until endExclusive) {
    val value = series.values.getOrNull(g) ?: continue
    val localIdx = g - windowStart
    val cx = leftPadding + localIdx * stepWidth + stepWidth / 2f
    val cy = valueToY(value)
    drawCircle(color = color, radius = radius, center = Offset(cx, cy))
  }
}

internal fun DrawScope.drawBottomRibbon(
  series: IndicatorSeries.BottomRibbon,
  windowStart: Int,
  startInclusive: Int,
  endExclusive: Int,
  leftPadding: Float,
  stepWidth: Float,
  bottomY: Float,
  ribbonHeight: Float,
) {
  val topY = bottomY - ribbonHeight
  for (g in startInclusive until endExclusive) {
    val bullish = series.values.getOrNull(g) ?: continue
    val localIdx = g - windowStart
    val x = leftPadding + localIdx * stepWidth
    drawRect(
      color = Color(if (bullish) series.positiveColorHex else series.negativeColorHex),
      topLeft = Offset(x, topY),
      size = Size(stepWidth + 0.5f, ribbonHeight),
    )
  }
}

internal fun bbwpSpectrumColor(value: Double): Color {
  val v = value.coerceIn(0.0, 100.0).toFloat()
  return when {
    v <= 20f -> androidx.compose.ui.graphics.lerp(
      Color(0xFF002BFF),
      Color(0xFF00B8FF),
      v / 20f,
    )
    v <= 40f -> androidx.compose.ui.graphics.lerp(
      Color(0xFF00B8FF),
      Color(0xFF00E676),
      (v - 20f) / 20f,
    )
    v <= 60f -> androidx.compose.ui.graphics.lerp(
      Color(0xFF00E676),
      Color(0xFFD4FF00),
      (v - 40f) / 20f,
    )
    v <= 80f -> androidx.compose.ui.graphics.lerp(
      Color(0xFFD4FF00),
      Color(0xFFFF8C00),
      (v - 60f) / 20f,
    )
    else -> androidx.compose.ui.graphics.lerp(
      Color(0xFFFF8C00),
      Color(0xFFFF1717),
      (v - 80f) / 20f,
    )
  }
}

internal fun DrawScope.drawVerticalBarsSeries(
  series: IndicatorSeries.VerticalBars,
  windowStart: Int,
  startInclusive: Int,
  endExclusive: Int,
  leftPadding: Float,
  stepWidth: Float,
  topY: Float,
  bottomY: Float,
) {
  val barHeight = (bottomY - topY).coerceAtLeast(1f)
  val highColor = Color(series.highColorHex).copy(alpha = series.alpha)
  val lowColor = Color(series.lowColorHex).copy(alpha = series.alpha)
  for (g in startInclusive until endExclusive) {
    val state = series.values.getOrNull(g) ?: continue
    if (state == 0) continue
    val localIdx = g - windowStart
    val x = leftPadding + localIdx * stepWidth
    drawRect(
      color = if (state > 0) highColor else lowColor,
      topLeft = Offset(x, topY),
      size = Size(stepWidth + 0.6f, barHeight),
    )
  }
}

internal fun DrawScope.drawSpectrumLineSeries(
  series: IndicatorSeries.SpectrumLine,
  windowStart: Int,
  startInclusive: Int,
  endExclusive: Int,
  leftPadding: Float,
  stepWidth: Float,
  valueToY: (Double) -> Float,
  strokeScale: Float = 1f,
) {
  val strokePx = (series.strokeWidthDp * strokeScale).dp.toPx()
  var prevPt: Offset? = null
  var prevVal: Double? = null
  for (g in startInclusive until endExclusive) {
    val value = series.values.getOrNull(g)
    if (value == null) {
      prevPt = null
      prevVal = null
      continue
    }
    val localIdx = g - windowStart
    val x = leftPadding + localIdx * stepWidth + stepWidth / 2f
    val y = valueToY(value)
    val currPt = Offset(x, y)
    val p0 = prevPt
    val v0 = prevVal
    if (p0 != null && v0 != null) {
      val c0 = bbwpSpectrumColor(v0)
      val c1 = bbwpSpectrumColor(value)
      drawLine(
        brush = Brush.linearGradient(
          colors = listOf(c0, c1),
          start = p0,
          end = currPt,
        ),
        start = p0,
        end = currPt,
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
    }
    prevPt = currPt
    prevVal = value
  }
}

private fun DrawScope.drawBandFill(
  band: IndicatorSeries.BandFill,
  windowStart: Int,
  startInclusive: Int,
  endExclusive: Int,
  leftPadding: Float,
  stepWidth: Float,
  valueToY: (Double) -> Float,
) {
  val upperPoints = mutableListOf<Offset>()
  val lowerPoints = mutableListOf<Offset>()
  for (g in startInclusive until endExclusive) {
    val u = band.upper.getOrNull(g)
    val l = band.lower.getOrNull(g)
    if (u != null && l != null) {
      val localIdx = g - windowStart
      val x = leftPadding + localIdx * stepWidth + stepWidth / 2f
      upperPoints.add(Offset(x, valueToY(u)))
      lowerPoints.add(Offset(x, valueToY(l)))
    }
  }
  if (upperPoints.size < 2) return
  val path = Path().apply {
    moveTo(upperPoints.first().x, upperPoints.first().y)
    for (i in 1 until upperPoints.size) {
      lineTo(upperPoints[i].x, upperPoints[i].y)
    }
    for (i in lowerPoints.indices.reversed()) {
      lineTo(lowerPoints[i].x, lowerPoints[i].y)
    }
    close()
  }
  drawPath(path = path, color = Color(band.fillColorHex).copy(alpha = 0.12f))
}

internal fun DrawScope.drawAreaSeries(
  series: IndicatorSeries.Area,
  windowStart: Int,
  startInclusive: Int,
  endExclusive: Int,
  leftPadding: Float,
  stepWidth: Float,
  valueToY: (Double) -> Float,
  alphaScale: Float = 1f,
) {
  val baselineY = valueToY(series.baseline)
  val fillColor = Color(series.fillColorHex).copy(alpha = (series.fillAlpha * alphaScale).coerceIn(0f, 1f))
  val outlineColor = Color(series.outlineColorHex).copy(alpha = alphaScale.coerceIn(0f, 1f))
  val outlineStroke = Stroke(
    width = series.outlineWidthDp.dp.toPx(),
    cap = StrokeCap.Round,
    join = StrokeJoin.Round,
  )

  var segmentFill: Path? = null
  var segmentLine: Path? = null
  var firstX = 0f
  var lastX = 0f
  var pointCount = 0

  fun flushSegment() {
    val fill = segmentFill
    val line = segmentLine
    if (fill != null && line != null && pointCount >= 2) {
      fill.lineTo(lastX, baselineY)
      fill.lineTo(firstX, baselineY)
      fill.close()
      drawPath(path = fill, color = fillColor)
      drawPath(path = line, color = outlineColor, style = outlineStroke)
    }
    segmentFill = null
    segmentLine = null
    pointCount = 0
  }

  for (g in startInclusive until endExclusive) {
    val value = series.values.getOrNull(g)
    if (value == null) {
      flushSegment()
      continue
    }
    val localIdx = g - windowStart
    val x = leftPadding + localIdx * stepWidth + stepWidth / 2f
    val y = valueToY(value)
    if (segmentFill == null) {
      firstX = x
      segmentFill = Path().apply {
        moveTo(x, baselineY)
        lineTo(x, y)
      }
      segmentLine = Path().apply {
        moveTo(x, y)
      }
      pointCount = 1
    } else {
      segmentFill?.lineTo(x, y)
      segmentLine?.lineTo(x, y)
      pointCount++
    }
    lastX = x
  }
  flushSegment()
}

private fun isPriceScaleIndicator(computed: ComputedIndicator): Boolean {
  return computed.config.type.category == IndicatorCategory.OVERLAY
}

private fun computeIndicatorRange(
  computed: ComputedIndicator,
  startInclusive: Int,
  endExclusive: Int,
): Pair<Double, Double> {
  computed.fixedRange?.let { return it }
  var minV = Double.POSITIVE_INFINITY
  var maxV = Double.NEGATIVE_INFINITY
  computed.series.forEach { s ->
    when (s) {
      is IndicatorSeries.Line -> {
        for (g in startInclusive until endExclusive) {
          val v = s.values.getOrNull(g) ?: continue
          if (v < minV) minV = v
          if (v > maxV) maxV = v
        }
      }
      is IndicatorSeries.Histogram -> {
        for (g in startInclusive until endExclusive) {
          val v = s.values.getOrNull(g) ?: continue
          if (v < minV) minV = v
          if (v > maxV) maxV = v
        }
      }
      is IndicatorSeries.Area -> {
        for (g in startInclusive until endExclusive) {
          val v = s.values.getOrNull(g) ?: continue
          if (v < minV) minV = v
          if (v > maxV) maxV = v
        }
        if (s.baseline < minV) minV = s.baseline
        if (s.baseline > maxV) maxV = s.baseline
      }
      is IndicatorSeries.SpectrumLine -> {
        for (g in startInclusive until endExclusive) {
          val v = s.values.getOrNull(g) ?: continue
          if (v < minV) minV = v
          if (v > maxV) maxV = v
        }
      }
      else -> Unit
    }
  }
  if (!minV.isFinite() || !maxV.isFinite()) return -1.0 to 1.0
  computed.referenceLevels.forEach { lvl ->
    if (lvl == 0.0 || computed.config.type == com.example.data.model.IndicatorType.VMC_CIPHER_B) {
      if (lvl < minV) minV = lvl
      if (lvl > maxV) maxV = lvl
    }
  }
  val span = (maxV - minV).let { if (it <= 1e-12) max(abs(maxV) * 0.2, 1.0) else it }
  return (minV - span * 0.1) to (maxV + span * 0.1)
}

private fun extractIndicatorReadout(computed: ComputedIndicator, globalIdx: Int): String {
  val parts = mutableListOf<String>()
  computed.series.forEach { s ->
    when (s) {
      is IndicatorSeries.Line -> {
        if (s.name.isNotBlank()) {
          val v = s.values.getOrNull(globalIdx)
          if (v != null) parts.add("${s.name}:${formatIndicatorNumber(v)}")
        }
      }
      is IndicatorSeries.SpectrumLine -> {
        if (s.name.isNotBlank()) {
          val v = s.values.getOrNull(globalIdx)
          if (v != null) parts.add("${s.name}:${String.format(Locale.US, "%.1f%%", v)}")
        }
      }
      is IndicatorSeries.Histogram -> {
        val v = s.values.getOrNull(globalIdx)
        if (v != null) parts.add(formatIndicatorNumber(v))
      }
      is IndicatorSeries.Area -> {
        if (s.name.isNotBlank()) {
          val v = s.values.getOrNull(globalIdx)
          if (v != null) parts.add("${s.name}:${formatIndicatorNumber(v)}")
        }
      }
      is IndicatorSeries.Dots -> {
        if (s.name.isNotBlank()) {
          val v = s.values.getOrNull(globalIdx)
          if (v != null) parts.add(formatIndicatorNumber(v))
        }
      }
      else -> Unit
    }
  }
  return parts.take(4).joinToString(" ")
}

private fun formatIndicatorNumber(value: Double): String {
  val absVal = abs(value)
  return when {
    absVal >= 1_000_000.0 -> formatCompactVolume(value)
    absVal >= 100.0 -> String.format(Locale.US, "%.1f", value)
    absVal >= 1.0 -> String.format(Locale.US, "%.2f", value)
    absVal >= 0.01 -> String.format(Locale.US, "%.4f", value)
    else -> String.format(Locale.US, "%.6f", value)
  }
}
