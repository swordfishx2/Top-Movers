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
  drawings: List<ChartDrawing>,
  activeRuler: ChartDrawing?,
  onVisibleCountChange: (Int) -> Unit,
  onPanOffsetChange: (Int) -> Unit,
  onPriceZoomChange: (Float) -> Unit,
  onPricePanChange: (Float) -> Unit,
  onResetPriceView: () -> Unit,
  onInspectIndexChange: (Int?) -> Unit,
  onCreateDrawing: (ChartDrawing) -> Unit,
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
  val maxOffset = (totalSize - clampedCount).coerceAtLeast(0)
  val safeOffset = panOffsetFromEnd.coerceIn(0, maxOffset)
  val endExclusive = (totalSize - safeOffset).coerceIn(0, totalSize)
  val startInclusive = (endExclusive - clampedCount).coerceAtLeast(0)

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
        startInclusive = startInclusive,
        endExclusive = endExclusive,
        visibleCount = visibleCandles.size,
        totalCandleCount = totalSize,
        panOffsetFromEnd = safeOffset,
        inspectedLocalIndex = inspectedLocalIndex,
        activeDrawingTool = activeDrawingTool,
        onPanOffsetChange = onPanOffsetChange,
        onVisibleCountChange = onVisibleCountChange,
        onInspectLocalIndexChange = { local ->
          onInspectIndexChange(local?.let { startInclusive + it })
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
        activeDrawingTool = activeDrawingTool,
        drawings = drawings,
        activeRuler = activeRuler,
        onVisibleCountChange = onVisibleCountChange,
        onPanOffsetChange = onPanOffsetChange,
        onPriceZoomChange = onPriceZoomChange,
        onPricePanChange = onPricePanChange,
        onResetPriceView = onResetPriceView,
        onInspectLocalIndexChange = { local ->
          onInspectIndexChange(local?.let { startInclusive + it })
        },
        onCreateDrawing = onCreateDrawing,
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
        startInclusive = startInclusive,
        endExclusive = endExclusive,
        visibleCount = visibleCandles.size,
        totalCandleCount = totalSize,
        panOffsetFromEnd = safeOffset,
        inspectedLocalIndex = inspectedLocalIndex,
        activeDrawingTool = activeDrawingTool,
        onPanOffsetChange = onPanOffsetChange,
        onVisibleCountChange = onVisibleCountChange,
        onInspectLocalIndexChange = { local ->
          onInspectIndexChange(local?.let { startInclusive + it })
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
  activeDrawingTool: DrawingTool,
  drawings: List<ChartDrawing>,
  activeRuler: ChartDrawing?,
  onVisibleCountChange: (Int) -> Unit,
  onPanOffsetChange: (Int) -> Unit,
  onPriceZoomChange: (Float) -> Unit,
  onPricePanChange: (Float) -> Unit,
  onResetPriceView: () -> Unit,
  onInspectLocalIndexChange: (Int?) -> Unit,
  onCreateDrawing: (ChartDrawing) -> Unit,
  onUpdateRuler: (ChartDrawing?) -> Unit,
  textMeasurer: TextMeasurer,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  var draftDrawing by remember { mutableStateOf<ChartDrawing?>(null) }
  var lastTapTimeMs by remember { mutableLongStateOf(0L) }
  var lastTapPosition by remember { mutableStateOf(Offset.Zero) }

  val currentAllCandles by rememberUpdatedState(allCandles)
  val currentVisibleCandles by rememberUpdatedState(visibleCandles)
  val currentOverlays by rememberUpdatedState(overlayIndicators)
  val currentStart by rememberUpdatedState(startInclusive)
  val currentEnd by rememberUpdatedState(endExclusive)
  val currentPanOffset by rememberUpdatedState(panOffsetFromEnd)
  val currentVisibleCount by rememberUpdatedState(visibleCount)
  val currentPriceZoom by rememberUpdatedState(priceZoomScale)
  val currentPricePan by rememberUpdatedState(pricePanFraction)
  val currentTool by rememberUpdatedState(activeDrawingTool)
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
        awaitEachGesture {
          val firstDown = awaitFirstDown(requireUnconsumed = false)
          if (currentVisibleCandles.isEmpty()) return@awaitEachGesture

          val rightAxisWidth = 68.dp.toPx()
          val leftPadding = 6.dp.toPx()
          val topPadding = 10.dp.toPx()
          val bottomAxisHeight = 20.dp.toPx()
          val plotWidth = (size.width - rightAxisWidth - leftPadding).coerceAtLeast(1f)
          val plotHeight = (size.height - bottomAxisHeight - topPadding).coerceAtLeast(1f)

          fun indexAtX(x: Float): Int {
            val count = currentVisibleCandles.size
            if (count <= 1) return 0
            val clamped = (x - leftPadding).coerceIn(0f, plotWidth)
            return ((clamped / plotWidth) * (count - 1))
              .roundToInt()
              .coerceIn(0, count - 1)
          }

          fun offsetToAnchor(offset: Offset): ChartAnchorPoint {
            val candlesNow = currentAllCandles
            val visCount = currentVisibleCandles.size.coerceAtLeast(1)
            val stepWidth = plotWidth / visCount
            val localFloatIdx = (offset.x - leftPadding - stepWidth / 2f) / stepWidth
            val globalFloatIdx = currentStart + localFloatIdx
            val intervalMs = currentIntervalMs
            val timeMillis = when {
              candlesNow.isEmpty() -> System.currentTimeMillis()
              globalFloatIdx <= 0f -> candlesNow.first().openTimeMillis + (globalFloatIdx * intervalMs).toLong()
              globalFloatIdx >= candlesNow.lastIndex -> {
                candlesNow.last().openTimeMillis + ((globalFloatIdx - candlesNow.lastIndex) * intervalMs).toLong()
              }
              else -> {
                val lo = floor(globalFloatIdx.toDouble()).toInt().coerceIn(0, candlesNow.lastIndex - 1)
                val frac = globalFloatIdx - lo
                val t0 = candlesNow[lo].openTimeMillis
                val t1 = candlesNow[lo + 1].openTimeMillis
                t0 + ((t1 - t0) * frac).toLong()
              }
            }
            val boundsNow = computeMainPriceBounds(
              currentVisibleCandles,
              currentOverlays,
              currentStart,
              currentEnd,
              currentPriceZoom,
              currentPricePan,
            )
            val ratio = ((offset.y - topPadding) / plotHeight).coerceIn(-0.25f, 1.25f)
            val price = boundsNow.paddedMax - boundsNow.priceRange * ratio
            return ChartAnchorPoint(timeMillis = timeMillis, price = price)
          }

          val startPos = firstDown.position
          val nowMs = System.currentTimeMillis()
          val isDoubleTapStart = (nowMs - lastTapTimeMs) < 300L &&
            (startPos - lastTapPosition).getDistance() < 48.dp.toPx()
          val startedOnPriceAxis = startPos.x >= leftPadding + plotWidth

          var totalMovePx = 0f
          var dragAccumX = 0f
          var multiTouchUsed = false
          val toolAtStart = currentTool
          var workingOffset = currentPanOffset
          var workingVisibleCount = currentVisibleCount.toFloat()
          var workingPriceZoom = currentPriceZoom
          var workingPricePan = currentPricePan

          val startAnchor = offsetToAnchor(startPos)
          if (
            toolAtStart != DrawingTool.PAN &&
            toolAtStart != DrawingTool.ZOOM &&
            !startedOnPriceAxis &&
            !isDoubleTapStart
          ) {
            val initialDraft = ChartDrawing(
              id = UUID.randomUUID().toString().take(8),
              tool = toolAtStart,
              start = startAnchor,
              end = startAnchor,
              colorHex = if (toolAtStart == DrawingTool.RULER) 0xFFF5B731 else 0xFF2CC5D3,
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
                val stepWidth = (plotWidth / currentVisibleCandles.size.coerceAtLeast(1)).coerceAtLeast(4f)
                val shift = (dragAccumX / stepWidth).toInt()
                if (shift != 0) {
                  val maxOff = (currentAllCandles.size - workingVisibleCount.roundToInt()).coerceAtLeast(0)
                  workingOffset = (workingOffset + shift).coerceIn(0, maxOff)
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

              when {
                // 1. Dragging vertically on the right price axis zooms price scale directly!
                startedOnPriceAxis -> {
                  val factor = exp((-delta.y / 140.dp.toPx()).toDouble()).toFloat()
                  workingPriceZoom = (workingPriceZoom * factor).coerceIn(0.35f, 15f)
                  onPriceZoomChange(workingPriceZoom)
                }

                // 2. One-finger Zoom mode OR Double-Tap-and-Drag zooms both candles & price closer!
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

                // 3. Standard Pan mode: 1-finger horizontal pan + vertical price pan when zoomed
                toolAtStart == DrawingTool.PAN -> {
                  dragAccumX += delta.x
                  val stepWidth = (plotWidth / currentVisibleCandles.size.coerceAtLeast(1)).coerceAtLeast(4f)
                  val shift = (dragAccumX / stepWidth).toInt()
                  if (shift != 0) {
                    val maxOff = (currentAllCandles.size - currentVisibleCandles.size).coerceAtLeast(0)
                    workingOffset = (workingOffset + shift).coerceIn(0, maxOff)
                    dragAccumX -= shift * stepWidth
                    onPanOffsetChange(workingOffset)
                  }
                  if (abs(workingPriceZoom - 1f) > 0.04f || abs(workingPricePan) > 0.01f) {
                    workingPricePan = (workingPricePan + (delta.y / plotHeight) / workingPriceZoom)
                      .coerceIn(-2.5f, 2.5f)
                    onPricePanChange(workingPricePan)
                  }
                }

                // 4. Ruler or geometric drawing tools
                else -> {
                  val endAnchor = offsetToAnchor(change.position)
                  val updated = (draftDrawing ?: ChartDrawing(
                    id = UUID.randomUUID().toString().take(8),
                    tool = toolAtStart,
                    start = startAnchor,
                    end = endAnchor,
                  )).copy(end = endAnchor)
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
                lastTapTimeMs = 0L
              } else {
                lastTapTimeMs = nowMs
                lastTapPosition = startPos
                when (toolAtStart) {
                  DrawingTool.PAN, DrawingTool.ZOOM -> {
                    val tappedIdx = indexAtX(startPos.x)
                    onInspectLocalIndexChange(if (currentInspected == tappedIdx) null else tappedIdx)
                  }
                  DrawingTool.HORIZONTAL_LINE -> if (finalDraft != null) {
                    onCreateDrawing(finalDraft.copy(start = finalDraft.end))
                  }
                  DrawingTool.RULER -> onUpdateRuler(null)
                  else -> Unit
                }
              }
            } else {
              lastTapTimeMs = 0L
              when (toolAtStart) {
                DrawingTool.HORIZONTAL_LINE -> if (finalDraft != null) {
                  onCreateDrawing(finalDraft.copy(start = finalDraft.end))
                }
                DrawingTool.RULER -> if (finalDraft != null) {
                  onUpdateRuler(finalDraft)
                }
                DrawingTool.PAN, DrawingTool.ZOOM -> Unit
                else -> if (finalDraft != null) {
                  onCreateDrawing(finalDraft)
                }
              }
            }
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

    val stepWidth = plotWidth / visibleCandles.size
    val intervalMs = timeframe.secondsPerCandle.coerceAtLeast(1) * 1000L

    fun timeToX(timeMillis: Long): Float {
      val globalFloatIdx = findGlobalFloatIndex(allCandles, timeMillis, intervalMs)
      val localFloatIdx = globalFloatIdx - startInclusive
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
      val idx = (visibleCandles.size * t / verticalTicks).coerceIn(0, visibleCandles.lastIndex)
      val x = leftPadding + idx * stepWidth + stepWidth / 2f
      drawLine(
        color = marketColors.divider.copy(alpha = 0.6f),
        start = Offset(x, topPadding),
        end = Offset(x, topPadding + plotHeight),
        strokeWidth = 0.7.dp.toPx(),
      )
      val timeText = timeFormatter.format(Date(visibleCandles[idx].openTimeMillis))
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
      addAll(drawings)
      val activeRulerShown = activeRuler
      if (activeRulerShown != null) {
        add(activeRulerShown)
      } else if (draftDrawing != null) {
        add(draftDrawing!!)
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
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              valueToY = ::priceToY,
            )
          }
        }
      }

      when (chartStyle) {
        ChartStyle.CANDLES -> {
          val candleBodyWidth = max(2.dp.toPx(), stepWidth * 0.66f)
          val wickStroke = max(1.dp.toPx(), stepWidth * 0.14f).coerceAtMost(2.5.dp.toPx())
          visibleCandles.forEachIndexed { index, candle ->
            val centerX = leftPadding + index * stepWidth + stepWidth / 2f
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
            val x = leftPadding + index * stepWidth + stepWidth / 2f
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
                startInclusive = startInclusive,
                endExclusive = endExclusive,
                leftPadding = leftPadding,
                stepWidth = stepWidth,
                valueToY = ::priceToY,
              )
              is IndicatorSeries.Dots -> drawDotsSeries(
                series = series,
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
                startInclusive = startInclusive,
                endExclusive = endExclusive,
                leftPadding = leftPadding,
                stepWidth = stepWidth,
                valueToY = normY,
              )
              is IndicatorSeries.Histogram -> drawHistogramSeries(
                series = series,
                startInclusive = startInclusive,
                endExclusive = endExclusive,
                leftPadding = leftPadding,
                stepWidth = stepWidth,
                baselineY = normY(0.0).coerceIn(normTop, normTop + normHeight),
                valueToY = normY,
                alpha = 0.45f,
              )
              else -> Unit
            }
          }
        }
      }

      allToDraw.forEach { drawing ->
        drawChartDrawing(
          drawing = drawing,
          leftPadding = leftPadding,
          topPadding = topPadding,
          plotWidth = plotWidth,
          plotHeight = plotHeight,
          intervalMs = intervalMs,
          timeToX = ::timeToX,
          priceToY = ::priceToY,
          textMeasurer = textMeasurer,
          labelStyle = drawingLabelStyle,
          gainColor = marketColors.gainPill,
          lossColor = marketColors.lossPill,
          boxBgColor = marketColors.headerBackground,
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

    if (inspectedLocalIndex != null && inspectedLocalIndex in visibleCandles.indices) {
      val inspected = visibleCandles[inspectedLocalIndex]
      val cx = leftPadding + inspectedLocalIndex * stepWidth + stepWidth / 2f
      val cy = priceToY(inspected.close).coerceIn(topPadding, topPadding + plotHeight)
      val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
      drawLine(
        color = marketColors.textSecondary.copy(alpha = 0.85f),
        start = Offset(cx, topPadding),
        end = Offset(cx, topPadding + plotHeight),
        strokeWidth = 1.dp.toPx(),
        pathEffect = dash,
      )
      drawLine(
        color = marketColors.textSecondary.copy(alpha = 0.85f),
        start = Offset(leftPadding, cy),
        end = Offset(leftPadding + plotWidth, cy),
        strokeWidth = 1.dp.toPx(),
        pathEffect = dash,
      )
      drawCircle(
        color = marketColors.accentCyan,
        radius = 4.dp.toPx(),
        center = Offset(cx, cy),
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

private fun DrawScope.drawChartDrawing(
  drawing: ChartDrawing,
  leftPadding: Float,
  topPadding: Float,
  plotWidth: Float,
  plotHeight: Float,
  intervalMs: Long,
  timeToX: (Long) -> Float,
  priceToY: (Double) -> Float,
  textMeasurer: TextMeasurer,
  labelStyle: TextStyle,
  gainColor: Color,
  lossColor: Color,
  boxBgColor: Color,
) {
  val x1 = timeToX(drawing.start.timeMillis)
  val y1 = priceToY(drawing.start.price)
  val x2 = timeToX(drawing.end.timeMillis)
  val y2 = priceToY(drawing.end.price)
  val strokeColor = Color(drawing.colorHex)
  val strokePx = 1.8.dp.toPx()

  when (drawing.tool) {
    DrawingTool.HORIZONTAL_LINE -> {
      drawLine(
        color = strokeColor,
        start = Offset(leftPadding, y2),
        end = Offset(leftPadding + plotWidth, y2),
        strokeWidth = strokePx,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
      )
    }

    DrawingTool.TREND_LINE -> {
      drawLine(
        color = strokeColor,
        start = Offset(x1, y1),
        end = Offset(x2, y2),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      drawCircle(color = strokeColor, radius = 3.5.dp.toPx(), center = Offset(x1, y1))
      drawCircle(color = strokeColor, radius = 3.5.dp.toPx(), center = Offset(x2, y2))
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
      drawCircle(color = strokeColor, radius = 3.5.dp.toPx(), center = Offset(x1, y1))
      drawCircle(color = strokeColor, radius = 3.dp.toPx(), center = Offset(x2, y2))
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
  startInclusive: Int,
  endExclusive: Int,
  visibleCount: Int,
  totalCandleCount: Int,
  panOffsetFromEnd: Int,
  inspectedLocalIndex: Int?,
  activeDrawingTool: DrawingTool,
  onPanOffsetChange: (Int) -> Unit,
  onVisibleCountChange: (Int) -> Unit,
  onInspectLocalIndexChange: (Int?) -> Unit,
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

  val activeGlobalIdx = remember(inspectedLocalIndex, startInclusive, endExclusive) {
    val g = inspectedLocalIndex?.let { startInclusive + it } ?: (endExclusive - 1)
    g.coerceAtLeast(0)
  }

  val currentVisibleCount by rememberUpdatedState(visibleCount)
  val currentTotalCandles by rememberUpdatedState(totalCandleCount)
  val currentPanOffset by rememberUpdatedState(panOffsetFromEnd)
  val currentTool by rememberUpdatedState(activeDrawingTool)
  val currentInspected by rememberUpdatedState(inspectedLocalIndex)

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
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (currentVisibleCount <= 0) return@awaitEachGesture

            val rightAxisWidth = 68.dp.toPx()
            val leftPadding = 6.dp.toPx()
            val plotWidth = (size.width - rightAxisWidth - leftPadding).coerceAtLeast(1f)
            fun indexAtX(x: Float): Int {
              val cnt = currentVisibleCount
              if (cnt <= 1) return 0
              val clamped = (x - leftPadding).coerceIn(0f, plotWidth)
              return ((clamped / plotWidth) * (cnt - 1)).roundToInt().coerceIn(0, cnt - 1)
            }

            var totalMovePx = 0f
            var dragAccumX = 0f
            var workingOffset = currentPanOffset
            var workingVisibleCount = currentVisibleCount.toFloat()

            while (true) {
              val event = awaitPointerEvent()
              val pressed = event.changes.filter { it.pressed }
              if (pressed.isEmpty()) break

              if (pressed.size >= 2) {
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

                dragAccumX += delta.x
                val stepWidth = (plotWidth / currentVisibleCount.coerceAtLeast(1)).coerceAtLeast(4f)
                val shift = (dragAccumX / stepWidth).toInt()
                if (shift != 0) {
                  val maxOff = (currentTotalCandles - currentVisibleCount).coerceAtLeast(0)
                  workingOffset = (workingOffset + shift).coerceIn(0, maxOff)
                  dragAccumX -= shift * stepWidth
                  onPanOffsetChange(workingOffset)
                }
              }
            }

            if (totalMovePx < viewConfiguration.touchSlop) {
              val idx = indexAtX(down.position.x)
              onInspectLocalIndexChange(if (currentInspected == idx) null else idx)
            }
          }
        },
    ) {
      if (visibleCount <= 0) return@Canvas

      val rightAxisWidth = 68.dp.toPx()
      val leftPadding = 6.dp.toPx()
      val topPadding = 5.dp.toPx()
      val bottomPadding = 5.dp.toPx()
      val plotWidth = (size.width - rightAxisWidth - leftPadding).coerceAtLeast(1f)
      val plotHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(1f)
      val stepWidth = plotWidth / visibleCount

      val sharedFixedRange = groupIndicators.map { it.fixedRange }.distinct().let { ranges ->
        if (ranges.size == 1 && ranges.first() != null) ranges.first() else null
      }

      val (primaryMin, primaryMax) = sharedFixedRange
        ?: computeIndicatorRange(primary, startInclusive, endExclusive)
      val maxLabel = formatIndicatorNumber(primaryMax)
      val minLabel = formatIndicatorNumber(primaryMin)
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
        if (ind.series.any { it is IndicatorSeries.Histogram }) 0 else 1
      }

      sortedByLayer.forEachIndexed { layerIdx, computed ->
        val (minVal, maxVal) = sharedFixedRange
          ?: computeIndicatorRange(computed, startInclusive, endExclusive)
        val range = (maxVal - minVal).coerceAtLeast(1e-12)
        val valToY: (Double) -> Float = { v ->
          val ratio = ((v - minVal) / range).toFloat()
          topPadding + plotHeight * (1f - ratio)
        }

        if (layerIdx == 0) {
          computed.referenceLevels.forEach { level ->
            if (level in minVal..maxVal) {
              val y = valToY(level)
              drawLine(
                color = marketColors.border.copy(alpha = 0.7f),
                start = Offset(leftPadding, y),
                end = Offset(leftPadding + plotWidth, y),
                strokeWidth = 0.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f),
              )
            }
          }
        }

        val zeroY = valToY(0.0).coerceIn(topPadding, topPadding + plotHeight)
        val histAlpha = if (groupIndicators.size > 1) 0.52f else 0.9f

        computed.series.forEach { series ->
          when (series) {
            is IndicatorSeries.Histogram -> drawHistogramSeries(
              series = series,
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
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              valueToY = valToY,
            )
            is IndicatorSeries.BandFill -> drawBandFill(
              band = series,
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              valueToY = valToY,
            )
            is IndicatorSeries.Dots -> drawDotsSeries(
              series = series,
              startInclusive = startInclusive,
              endExclusive = endExclusive,
              leftPadding = leftPadding,
              stepWidth = stepWidth,
              valueToY = valToY,
            )
          }
        }
      }

      if (inspectedLocalIndex != null && inspectedLocalIndex in 0 until visibleCount) {
        val cx = leftPadding + inspectedLocalIndex * stepWidth + stepWidth / 2f
        drawLine(
          color = marketColors.textSecondary.copy(alpha = 0.85f),
          start = Offset(cx, 0f),
          end = Offset(cx, size.height),
          strokeWidth = 1.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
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
    val localIdx = g - startInclusive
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
    val localIdx = g - startInclusive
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

private fun DrawScope.drawDotsSeries(
  series: IndicatorSeries.Dots,
  startInclusive: Int,
  endExclusive: Int,
  leftPadding: Float,
  stepWidth: Float,
  valueToY: (Double) -> Float,
) {
  val radius = max(1.8.dp.toPx(), (stepWidth * 0.22f).coerceAtMost(3.5.dp.toPx()))
  val color = Color(series.colorHex)
  for (g in startInclusive until endExclusive) {
    val value = series.values.getOrNull(g) ?: continue
    val localIdx = g - startInclusive
    val cx = leftPadding + localIdx * stepWidth + stepWidth / 2f
    val cy = valueToY(value)
    drawCircle(color = color, radius = radius, center = Offset(cx, cy))
  }
}

private fun DrawScope.drawBandFill(
  band: IndicatorSeries.BandFill,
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
      val localIdx = g - startInclusive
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
      else -> Unit
    }
  }
  if (!minV.isFinite() || !maxV.isFinite()) return -1.0 to 1.0
  computed.referenceLevels.forEach { lvl ->
    if (lvl == 0.0) {
      if (0.0 < minV) minV = 0.0
      if (0.0 > maxV) maxV = 0.0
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
        val v = s.values.getOrNull(globalIdx)
        if (v != null) parts.add("${s.name}:${formatIndicatorNumber(v)}")
      }
      is IndicatorSeries.Histogram -> {
        val v = s.values.getOrNull(globalIdx)
        if (v != null) parts.add(formatIndicatorNumber(v))
      }
      is IndicatorSeries.Dots -> {
        val v = s.values.getOrNull(globalIdx)
        if (v != null) parts.add(formatIndicatorNumber(v))
      }
      else -> Unit
    }
  }
  return parts.take(3).joinToString(" ")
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
