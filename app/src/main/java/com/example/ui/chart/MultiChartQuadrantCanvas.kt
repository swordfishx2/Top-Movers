package com.example.ui.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChartStyle
import com.example.data.model.IndicatorSeries
import com.example.data.model.formatCompactVolume
import com.example.data.model.formatNumericPrice
import com.example.ui.screener.MultiChartPaneUiState
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.RobotoMonoFontFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun MultiChartQuadrantPane(
  pane: MultiChartPaneUiState,
  chartStyle: ChartStyle,
  onPickTimeframeClick: () -> Unit,
  onHeaderSwipePage: (Int) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  val textMeasurer = rememberTextMeasurer()

  var visibleCount by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableIntStateOf(46) }
  var panOffsetFromEnd by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableIntStateOf(-4) }
  var priceZoomScale by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableFloatStateOf(1f) }
  var pricePanFraction by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableFloatStateOf(0f) }
  var isDraggingPriceAxis by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableStateOf(false) }
  var aoZoomScale by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableFloatStateOf(1f) }
  var koncordeZoomScale by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableFloatStateOf(1f) }
  var cipherBZoomScale by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableFloatStateOf(1f) }
  var bbwpZoomScale by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableFloatStateOf(1f) }
  var inspectedGlobalIndex by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableStateOf<Int?>(null) }
  var liveCrosshairRatio by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableStateOf<Float?>(null) }
  var lastPriceAxisTapTime by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableLongStateOf(0L) }
  var lastPlotTapTime by remember(pane.slotIndex, pane.timeframe.apiValue) { mutableLongStateOf(0L) }

  val candles = pane.candles
  val totalSize = candles.size
  val clampedCount = visibleCount.coerceIn(5, max(5, totalSize))
  val minOffset = -(clampedCount - 3).coerceAtLeast(10)
  val maxOffset = (totalSize - 5).coerceAtLeast(0)
  val safeOffset = panOffsetFromEnd.coerceIn(minOffset, maxOffset)
  val windowEnd = totalSize - safeOffset
  val windowStart = windowEnd - clampedCount
  val startInclusive = windowStart.coerceIn(0, totalSize)
  val endExclusive = windowEnd.coerceIn(0, totalSize)

  val activeCandleIndex = inspectedGlobalIndex?.takeIf { it in candles.indices } ?: candles.lastIndex
  val activeCandle = candles.getOrNull(activeCandleIndex)
  val aoHistogram = pane.aoIndicator?.series?.firstOrNull() as? IndicatorSeries.Histogram
  val adxLine = pane.adxIndicator?.series?.firstOrNull() as? IndicatorSeries.Line
  val activeAoValue = aoHistogram?.values?.getOrNull(activeCandleIndex)
  val prevAoValue = aoHistogram?.values?.getOrNull(activeCandleIndex - 1) ?: activeAoValue
  val activeAdxValue = adxLine?.values?.getOrNull(activeCandleIndex)
  val aoColor = when {
    activeAoValue == null -> marketColors.textSecondary
    activeAoValue >= (prevAoValue ?: activeAoValue) -> Color(aoHistogram.positiveRisingColor)
    else -> Color(aoHistogram.negativeFallingColor)
  }

  val isManuallyScaled = abs(priceZoomScale - 1f) > 0.03f ||
    abs(pricePanFraction) > 0.02f ||
    abs(aoZoomScale - 1f) > 0.03f ||
    abs(koncordeZoomScale - 1f) > 0.03f ||
    abs(cipherBZoomScale - 1f) > 0.03f ||
    abs(bbwpZoomScale - 1f) > 0.03f
  val currentHeaderSwipe by rememberUpdatedState(onHeaderSwipePage)

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(marketColors.background)
      .testTag("multi_chart_pane_${pane.slotIndex}"),
  ) {
    // Compact quadrant top header (also swipeable horizontally to switch 4-chart pages)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(28.dp)
        .background(marketColors.headerBackground)
        .pointerInput(pane.slotIndex) {
          var dragAccum = 0f
          var triggered = false
          detectHorizontalDragGestures(
            onDragStart = {
              dragAccum = 0f
              triggered = false
            },
            onHorizontalDrag = { _, dragAmount ->
              if (triggered) return@detectHorizontalDragGestures
              dragAccum += dragAmount
              val thresholdPx = 42.dp.toPx()
              if (abs(dragAccum) >= thresholdPx) {
                triggered = true
                currentHeaderSwipe(if (dragAccum > 0f) 1 else -1)
              }
            },
          )
        }
        .padding(horizontal = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(4.dp))
          .background(marketColors.accentCyanTint)
          .border(1.dp, marketColors.accentCyan.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
          .clickable { onPickTimeframeClick() }
          .padding(horizontal = 6.dp, vertical = 2.dp)
          .testTag("multi_chart_tf_button_${pane.slotIndex}"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = pane.timeframe.displayLabel,
          color = marketColors.accentCyan,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.5.sp,
          maxLines = 1,
        )
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowDown,
          contentDescription = "Cambiar temporalidad",
          tint = marketColors.accentCyan,
          modifier = Modifier.size(13.dp),
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.padding(start = 4.dp),
      ) {
        if (activeCandle != null) {
          val candlePositive = activeCandle.close >= activeCandle.open
          Text(
            text = formatNumericPrice(activeCandle.close),
            color = if (candlePositive) marketColors.gainPill else marketColors.lossPill,
            fontFamily = RobotoMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (activeAdxValue != null) {
          Text(
            text = "ADX ${String.format(Locale.US, "%.1f", activeAdxValue)}",
            color = Color.White,
            fontFamily = RobotoMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            maxLines = 1,
          )
        }
        if (activeAoValue != null) {
          Text(
            text = formatCompactAo(activeAoValue),
            color = aoColor,
            fontFamily = RobotoMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            maxLines = 1,
          )
        }
      }
    }

    HorizontalDivider(color = marketColors.divider, thickness = 0.7.dp)

    // Chart + AO/ADX Body
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      when {
        pane.isLoading && candles.isEmpty() -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
              color = marketColors.accentCyan,
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
            )
          }
        }

        pane.errorMessage != null && candles.isEmpty() -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(8.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = pane.errorMessage,
              color = marketColors.textSecondary,
              fontFamily = InterFontFamily,
              fontSize = 10.sp,
            )
          }
        }

        else -> {
          val currentSlotCount by rememberUpdatedState(clampedCount)
          val currentWindowStart by rememberUpdatedState(windowStart)
          val currentTotalCandles by rememberUpdatedState(totalSize)
          val currentPanOffset by rememberUpdatedState(safeOffset)
          val currentPriceZoom by rememberUpdatedState(priceZoomScale)
          val currentPricePan by rememberUpdatedState(pricePanFraction)
          val currentAoZoom by rememberUpdatedState(aoZoomScale)
          val currentInspected by rememberUpdatedState(inspectedGlobalIndex)

          // TradingView-style gesture handler for the main price chart:
          // - Drag vertically on right price axis -> zoom price scale vertically (double-tap resets auto-fit)
          // - 1-finger drag on plot -> pan horizontally + vertically freely
          // - 2-finger pinch -> zoom horizontally & vertically + pan
          // - Double-tap + drag on plot -> 1-finger zoom
          val priceGestureModifier = Modifier
            .pointerInput(pane.slotIndex, pane.timeframe.apiValue) {
              awaitPointerEventScope {
                while (true) {
                  val event = awaitPointerEvent()
                  if (currentSlotCount <= 0 || currentTotalCandles <= 0) continue
                  val rightAxisWidth = 52.dp.toPx()
                  val leftPad = 3.dp.toPx()
                  val plotWidth = (size.width - rightAxisWidth - leftPad).coerceAtLeast(1f)
                  when (event.type) {
                    PointerEventType.Move -> {
                      val pos = event.changes.firstOrNull()?.position
                      if (pos != null && pos.x in leftPad..(leftPad + plotWidth)) {
                        val ratio = ((pos.x - leftPad) / plotWidth).coerceIn(0f, 1f)
                        liveCrosshairRatio = ratio
                        val slotIdx = (ratio * (currentSlotCount - 1)).roundToInt().coerceIn(0, currentSlotCount - 1)
                        val globalIdx = currentWindowStart + slotIdx
                        inspectedGlobalIndex = if (globalIdx in 0 until currentTotalCandles) globalIdx else null
                      } else {
                        liveCrosshairRatio = null
                      }
                    }
                    PointerEventType.Exit -> liveCrosshairRatio = null
                    else -> Unit
                  }
                }
              }
            }
            .pointerInput(pane.slotIndex, pane.timeframe.apiValue) {
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (currentSlotCount <= 0) return@awaitEachGesture

                val rightAxisWidth = 52.dp.toPx()
                val leftPad = 3.dp.toPx()
                val topPad = 4.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val plotWidth = (size.width - rightAxisWidth - leftPad).coerceAtLeast(1f)
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val axisHitStart = leftPad + plotWidth - 4.dp.toPx()
                val startedOnPriceAxis = down.position.x >= axisHitStart

                val nowMs = System.currentTimeMillis()
                val isDoubleTapOnPlot = !startedOnPriceAxis && (nowMs - lastPlotTapTime < 280L)

                if (startedOnPriceAxis) {
                  isDraggingPriceAxis = true
                  liveCrosshairRatio = null
                }

                fun slotAtX(x: Float): Int {
                  val cnt = currentSlotCount
                  if (cnt <= 1) return 0
                  val clamped = (x - leftPad).coerceIn(0f, plotWidth)
                  return ((clamped / plotWidth) * (cnt - 1)).roundToInt().coerceIn(0, cnt - 1)
                }

                if (!startedOnPriceAxis && down.position.x <= leftPad + plotWidth) {
                  val ratio = ((down.position.x - leftPad) / plotWidth).coerceIn(0f, 1f)
                  liveCrosshairRatio = ratio
                  val g = currentWindowStart + slotAtX(down.position.x)
                  inspectedGlobalIndex = if (g in 0 until currentTotalCandles) g else null
                }

                var totalMovePx = 0f
                var dragAccumX = 0f
                var workingOffset = currentPanOffset
                var workingVisible = currentSlotCount.toFloat()
                var workingPriceZoom = currentPriceZoom
                var workingPricePan = currentPricePan
                var multiTouchUsed = false

                try {
                  while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty()) break

                    if (pressed.size >= 2) {
                      multiTouchUsed = true
                      liveCrosshairRatio = null
                      val p0 = pressed[0]
                      val p1 = pressed[1]
                      val prevXSpan = abs(p0.previousPosition.x - p1.previousPosition.x)
                      val currXSpan = abs(p0.position.x - p1.position.x)
                      val prevYSpan = abs(p0.previousPosition.y - p1.previousPosition.y)
                      val currYSpan = abs(p0.position.y - p1.position.y)
                      val minSep = 16.dp.toPx()
                      val overallZoom = event.calculateZoom()

                      val xZoom = if (prevXSpan > minSep && currXSpan > minSep) {
                        (currXSpan / prevXSpan).coerceIn(0.75f, 1.35f)
                      } else {
                        overallZoom
                      }
                      val yZoom = if (prevYSpan > minSep && currYSpan > minSep) {
                        (currYSpan / prevYSpan).coerceIn(0.75f, 1.35f)
                      } else {
                        1f
                      }

                      if (abs(xZoom - 1f) > 0.004f) {
                        workingVisible = (workingVisible / xZoom).coerceIn(6f, max(12, currentTotalCandles).toFloat())
                        visibleCount = workingVisible.roundToInt()
                      }
                      if (abs(yZoom - 1f) > 0.004f) {
                        workingPriceZoom = (workingPriceZoom * yZoom).coerceIn(0.25f, 15f)
                        priceZoomScale = workingPriceZoom
                      }

                      val pan = event.calculatePan()
                      if (abs(pan.x) > 0.5f) {
                        dragAccumX += pan.x
                        val stepW = (plotWidth / currentSlotCount.coerceAtLeast(1)).coerceAtLeast(3f)
                        val shift = (dragAccumX / stepW).toInt()
                        if (shift != 0) {
                          val minOff = -(workingVisible.roundToInt() - 3).coerceAtLeast(10)
                          val maxOff = (currentTotalCandles - 5).coerceAtLeast(0)
                          workingOffset = (workingOffset + shift).coerceIn(minOff, maxOff)
                          dragAccumX -= shift * stepW
                          panOffsetFromEnd = workingOffset
                        }
                      }
                      event.changes.forEach { it.consume() }
                      continue
                    }

                    val change = pressed.first()
                    if (change.positionChanged()) {
                      val delta = change.position - change.previousPosition
                      totalMovePx += abs(delta.x) + abs(delta.y)
                      change.consume()

                      when {
                        // 1. Right Price Axis vertical drag -> TradingView price zoom!
                        startedOnPriceAxis -> {
                          val factor = exp((-delta.y / 110.dp.toPx()).toDouble()).toFloat()
                          workingPriceZoom = (workingPriceZoom * factor).coerceIn(0.25f, 15f)
                          priceZoomScale = workingPriceZoom
                        }

                        // 2. Double-tap + drag on candle plot -> smooth 1-finger zoom!
                        isDoubleTapOnPlot -> {
                          val vFactor = exp((-delta.y / 130.dp.toPx()).toDouble()).toFloat()
                          val hFactor = exp((delta.x / 180.dp.toPx()).toDouble()).toFloat()
                          val combined = vFactor * hFactor
                          workingVisible = (workingVisible / combined).coerceIn(6f, max(12, currentTotalCandles).toFloat())
                          workingPriceZoom = (workingPriceZoom * vFactor).coerceIn(0.25f, 15f)
                          visibleCount = workingVisible.roundToInt()
                          priceZoomScale = workingPriceZoom
                        }

                        // 3. Standard TradingView pan: horizontal candle pan + free vertical price pan!
                        else -> {
                          if (change.position.x <= leftPad + plotWidth) {
                            val ratio = ((change.position.x - leftPad) / plotWidth).coerceIn(0f, 1f)
                            liveCrosshairRatio = ratio
                            val g = currentWindowStart + slotAtX(change.position.x)
                            inspectedGlobalIndex = if (g in 0 until currentTotalCandles) g else null
                          }

                          dragAccumX += delta.x
                          val stepWidth = (plotWidth / currentSlotCount.coerceAtLeast(1)).coerceAtLeast(3f)
                          val shift = (dragAccumX / stepWidth).toInt()
                          if (shift != 0) {
                            val minOff = -(currentSlotCount - 3).coerceAtLeast(10)
                            val maxOff = (currentTotalCandles - 5).coerceAtLeast(0)
                            workingOffset = (workingOffset + shift).coerceIn(minOff, maxOff)
                            dragAccumX -= shift * stepWidth
                            panOffsetFromEnd = workingOffset
                          }

                          // Allow free vertical moving just like TradingView whenever zoomed or dragging vertically
                          val shouldPanVertical = abs(workingPriceZoom - 1f) > 0.02f ||
                            abs(workingPricePan) > 0.01f ||
                            abs(delta.y) > abs(delta.x) * 1.15f
                          if (shouldPanVertical && abs(delta.y) > 0.5f) {
                            workingPricePan = (workingPricePan + (delta.y / plotHeight) / workingPriceZoom)
                              .coerceIn(-3.0f, 3.0f)
                            pricePanFraction = workingPricePan
                          }
                        }
                      }
                    }
                  }
                } finally {
                  isDraggingPriceAxis = false
                }

                if (!multiTouchUsed && totalMovePx < viewConfiguration.touchSlop) {
                  val tapNow = System.currentTimeMillis()
                  if (startedOnPriceAxis) {
                    if (tapNow - lastPriceAxisTapTime < 340L) {
                      priceZoomScale = 1f
                      pricePanFraction = 0f
                      aoZoomScale = 1f
                      koncordeZoomScale = 1f
                      cipherBZoomScale = 1f
                      bbwpZoomScale = 1f
                      lastPriceAxisTapTime = 0L
                    } else {
                      lastPriceAxisTapTime = tapNow
                    }
                  } else {
                    lastPlotTapTime = tapNow
                    val slot = slotAtX(down.position.x)
                    val g = currentWindowStart + slot
                    if (currentInspected == g) {
                      inspectedGlobalIndex = null
                      liveCrosshairRatio = null
                    } else {
                      inspectedGlobalIndex = if (g in 0 until currentTotalCandles) g else null
                    }
                  }
                } else {
                  liveCrosshairRatio = null
                }
              }
            }

          // Indicator pane gesture handler: horizontal pan + pinch zoom + right-axis vertical zoom for AO/ADX
          val indicatorGestureModifier = Modifier
            .pointerInput(pane.slotIndex, pane.timeframe.apiValue) {
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (currentSlotCount <= 0) return@awaitEachGesture

                val rightAxisWidth = 52.dp.toPx()
                val leftPad = 3.dp.toPx()
                val plotWidth = (size.width - rightAxisWidth - leftPad).coerceAtLeast(1f)
                val startedOnAxis = down.position.x >= leftPad + plotWidth - 4.dp.toPx()

                fun slotAtX(x: Float): Int {
                  val cnt = currentSlotCount
                  if (cnt <= 1) return 0
                  val clamped = (x - leftPad).coerceIn(0f, plotWidth)
                  return ((clamped / plotWidth) * (cnt - 1)).roundToInt().coerceIn(0, cnt - 1)
                }

                var totalMovePx = 0f
                var dragAccumX = 0f
                var workingOffset = currentPanOffset
                var workingVisible = currentSlotCount.toFloat()
                var workingAoZoom = currentAoZoom

                while (true) {
                  val event = awaitPointerEvent()
                  val pressed = event.changes.filter { it.pressed }
                  if (pressed.isEmpty()) break

                  if (pressed.size >= 2) {
                    liveCrosshairRatio = null
                    val zoom = event.calculateZoom()
                    if (abs(zoom - 1f) > 0.005f) {
                      workingVisible = (workingVisible / zoom).coerceIn(6f, max(12, currentTotalCandles).toFloat())
                      visibleCount = workingVisible.roundToInt()
                    }
                    event.changes.forEach { it.consume() }
                    continue
                  }

                  val change = pressed.first()
                  if (change.positionChanged()) {
                    val delta = change.position - change.previousPosition
                    totalMovePx += abs(delta.x) + abs(delta.y)
                    change.consume()

                    if (startedOnAxis) {
                      val factor = exp((-delta.y / 95.dp.toPx()).toDouble()).toFloat()
                      workingAoZoom = (workingAoZoom * factor).coerceIn(0.35f, 8f)
                      aoZoomScale = workingAoZoom
                    } else {
                      if (change.position.x <= leftPad + plotWidth) {
                        val ratio = ((change.position.x - leftPad) / plotWidth).coerceIn(0f, 1f)
                        liveCrosshairRatio = ratio
                        val g = currentWindowStart + slotAtX(change.position.x)
                        inspectedGlobalIndex = if (g in 0 until currentTotalCandles) g else null
                      }
                      dragAccumX += delta.x
                      val stepWidth = (plotWidth / currentSlotCount.coerceAtLeast(1)).coerceAtLeast(3f)
                      val shift = (dragAccumX / stepWidth).toInt()
                      if (shift != 0) {
                        val minOff = -(currentSlotCount - 3).coerceAtLeast(10)
                        val maxOff = (currentTotalCandles - 5).coerceAtLeast(0)
                        workingOffset = (workingOffset + shift).coerceIn(minOff, maxOff)
                        dragAccumX -= shift * stepWidth
                        panOffsetFromEnd = workingOffset
                      }
                    }
                  }
                }

                if (totalMovePx < viewConfiguration.touchSlop) {
                  if (startedOnAxis) {
                    val now = System.currentTimeMillis()
                    if (now - lastPriceAxisTapTime < 340L) {
                      aoZoomScale = 1f
                      lastPriceAxisTapTime = 0L
                    } else {
                      lastPriceAxisTapTime = now
                    }
                  } else {
                    val slot = slotAtX(down.position.x)
                    val g = currentWindowStart + slot
                    if (currentInspected == g) {
                      inspectedGlobalIndex = null
                      liveCrosshairRatio = null
                    } else {
                      inspectedGlobalIndex = if (g in 0 until currentTotalCandles) g else null
                    }
                  }
                } else {
                  liveCrosshairRatio = null
                }
              }
            }

          val axisTextStyle = TextStyle(
            color = marketColors.textSecondary,
            fontFamily = RobotoMonoFontFamily,
            fontSize = 8.sp,
          )
          val inspectedSlot = inspectedGlobalIndex?.let { g ->
            val s = g - windowStart
            if (s in 0 until clampedCount) s else null
          }

          val hasKoncorde = pane.koncordeIndicator != null
          val hasCipherB = pane.cipherBIndicator != null
          val hasBbwp = pane.bbwpIndicator != null
          val extraCount = (if (hasKoncorde) 1 else 0) + (if (hasCipherB) 1 else 0) + (if (hasBbwp) 1 else 0)
          val priceWeight = when (extraCount) {
            3 -> 0.38f
            2 -> 0.42f
            1 -> 0.50f
            else -> 0.65f
          }
          val aoWeight = when (extraCount) {
            3 -> 0.155f
            2 -> 0.193f
            1 -> 0.25f
            else -> 0.35f
          }
          val extraPaneWeight = when (extraCount) {
            3 -> 0.155f
            2 -> 0.193f
            else -> 0.25f
          }

          Column(modifier = Modifier.fillMaxSize()) {
            // 1. Price Candles / Area Pane with TradingView Right-Axis Vertical Zoom
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .weight(priceWeight),
            ) {
              Canvas(
                modifier = Modifier
                  .fillMaxSize()
                  .then(priceGestureModifier),
              ) {
                if (clampedCount <= 0 || startInclusive >= endExclusive) return@Canvas
                val rightAxisWidth = 52.dp.toPx()
                val leftPad = 3.dp.toPx()
                val topPad = 4.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val plotWidth = (size.width - rightAxisWidth - leftPad).coerceAtLeast(1f)
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val stepWidth = plotWidth / clampedCount

                var minLow = Double.POSITIVE_INFINITY
                var maxHigh = Double.NEGATIVE_INFINITY
                for (g in startInclusive until endExclusive) {
                  val c = candles[g]
                  if (c.low < minLow) minLow = c.low
                  if (c.high > maxHigh) maxHigh = c.high
                }
                if (!minLow.isFinite() || !maxHigh.isFinite()) return@Canvas
                val rawSpan = (maxHigh - minLow).let { if (it <= 1e-12) maxHigh * 0.02 + 1e-6 else it }
                val baseMin = minLow - rawSpan * 0.08
                val baseMax = maxHigh + rawSpan * 0.08
                val baseSpan = (baseMax - baseMin).coerceAtLeast(1e-12)
                val centerPrice = (baseMax + baseMin) / 2.0 + baseSpan * pricePanFraction
                val halfZoomedSpan = (baseSpan / 2.0) / priceZoomScale.toDouble().coerceAtLeast(0.25)
                val paddedMin = centerPrice - halfZoomedSpan
                val paddedMax = centerPrice + halfZoomedSpan
                val priceRange = (paddedMax - paddedMin).coerceAtLeast(1e-12)

                fun priceToY(price: Double): Float {
                  val ratio = ((price - paddedMin) / priceRange).toFloat()
                  return topPad + plotHeight * (1f - ratio)
                }

                // Subtle highlight on interactive right price scale while dragging
                if (isDraggingPriceAxis) {
                  drawRect(
                    color = marketColors.accentCyan.copy(alpha = 0.12f),
                    topLeft = Offset(leftPad + plotWidth, 0f),
                    size = Size(rightAxisWidth, size.height),
                  )
                }

                // 4 horizontal grid levels & right-axis price labels
                val gridSteps = 3
                for (step in 0..gridSteps) {
                  val frac = step.toFloat() / gridSteps
                  val y = topPad + plotHeight * frac
                  val lvl = paddedMax - priceRange * frac
                  drawLine(
                    color = marketColors.divider.copy(alpha = 0.45f),
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + plotWidth, y),
                    strokeWidth = 0.6.dp.toPx(),
                  )
                  val label = formatNumericPrice(lvl).replace(" ", "")
                  val measured = textMeasurer.measure(label, axisTextStyle)
                  val labelY = (y - measured.size.height / 2f)
                    .coerceIn(1f, (size.height - measured.size.height - 1f).coerceAtLeast(1f))
                  drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(leftPad + plotWidth + 3.dp.toPx(), labelY),
                  )
                }

                drawLine(
                  color = if (isDraggingPriceAxis) marketColors.accentCyan else marketColors.divider,
                  start = Offset(leftPad + plotWidth, 0f),
                  end = Offset(leftPad + plotWidth, size.height),
                  strokeWidth = if (isDraggingPriceAxis) 1.2.dp.toPx() else 0.7.dp.toPx(),
                )

                clipRect(left = leftPad, top = 0f, right = leftPad + plotWidth, bottom = size.height) {
                  if (chartStyle == ChartStyle.CANDLES) {
                    val bodyWidth = max(1.4.dp.toPx(), stepWidth * 0.66f)
                    val wickWidth = max(0.9.dp.toPx(), bodyWidth * 0.22f)
                    for (g in startInclusive until endExclusive) {
                      val c = candles[g]
                      val localSlot = g - windowStart
                      val cx = leftPad + localSlot * stepWidth + stepWidth / 2f
                      val candleColor = if (c.close >= c.open) marketColors.gainPill else marketColors.lossPill

                      val highY = priceToY(c.high)
                      val lowY = priceToY(c.low)
                      val openY = priceToY(c.open)
                      val closeY = priceToY(c.close)

                      drawLine(
                        color = candleColor,
                        start = Offset(cx, highY),
                        end = Offset(cx, lowY),
                        strokeWidth = wickWidth,
                      )

                      val topBody = min(openY, closeY)
                      val bodyH = max(1.1.dp.toPx(), abs(closeY - openY))
                      drawRect(
                        color = candleColor,
                        topLeft = Offset(cx - bodyWidth / 2f, topBody),
                        size = Size(bodyWidth, bodyH),
                      )
                    }
                  } else {
                    val linePath = Path()
                    val fillPath = Path()
                    var firstX = leftPad
                    var lastX = leftPad
                    var started = false
                    for (g in startInclusive until endExclusive) {
                      val c = candles[g]
                      val localSlot = g - windowStart
                      val cx = leftPad + localSlot * stepWidth + stepWidth / 2f
                      val cy = priceToY(c.close)
                      if (!started) {
                        linePath.moveTo(cx, cy)
                        fillPath.moveTo(cx, topPad + plotHeight)
                        fillPath.lineTo(cx, cy)
                        firstX = cx
                        started = true
                      } else {
                        linePath.lineTo(cx, cy)
                        fillPath.lineTo(cx, cy)
                      }
                      lastX = cx
                    }
                    if (started) {
                      fillPath.lineTo(lastX, topPad + plotHeight)
                      fillPath.lineTo(firstX, topPad + plotHeight)
                      fillPath.close()
                      drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                          colors = listOf(
                            marketColors.accentCyan.copy(alpha = 0.28f),
                            Color.Transparent,
                          ),
                          startY = topPad,
                          endY = topPad + plotHeight,
                        ),
                      )
                      drawPath(
                        path = linePath,
                        color = marketColors.accentCyan,
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                      )
                    }
                  }

                  // Overlay active Exponential Moving Averages (up to 4) cleanly on top of price
                  pane.emaIndicators.forEach { emaComputed ->
                    val lineSeries = emaComputed.series.firstOrNull() as? IndicatorSeries.Line ?: return@forEach
                    val emaPath = Path()
                    var emaStarted = false
                    for (g in startInclusive until endExclusive) {
                      val v = lineSeries.values.getOrNull(g)
                      if (v == null) {
                        emaStarted = false
                        continue
                      }
                      val localSlot = g - windowStart
                      val cx = leftPad + localSlot * stepWidth + stepWidth / 2f
                      val cy = priceToY(v)
                      if (!emaStarted) {
                        emaPath.moveTo(cx, cy)
                        emaStarted = true
                      } else {
                        emaPath.lineTo(cx, cy)
                      }
                    }
                    if (emaStarted) {
                      drawPath(
                        path = emaPath,
                        color = Color(lineSeries.colorHex),
                        style = Stroke(
                          width = 1.25.dp.toPx(),
                          cap = StrokeCap.Round,
                          join = StrokeJoin.Round,
                        ),
                      )
                    }
                  }
                }

                val lastClose = candles.lastOrNull()?.close
                if (lastClose != null) {
                  val lastY = priceToY(lastClose).coerceIn(topPad, topPad + plotHeight)
                  val lastPositive = candles.last().let { it.close >= it.open }
                  val pillColor = if (lastPositive) marketColors.gainPill else marketColors.lossPill
                  drawLine(
                    color = pillColor.copy(alpha = 0.72f),
                    start = Offset(leftPad, lastY),
                    end = Offset(leftPad + plotWidth, lastY),
                    strokeWidth = 0.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()), 0f),
                  )
                  val tagText = formatNumericPrice(lastClose).replace(" ", "")
                  val tagMeasured = textMeasurer.measure(
                    tagText,
                    axisTextStyle.copy(color = marketColors.textPrimary, fontWeight = FontWeight.Bold),
                  )
                  val pillTop = (lastY - tagMeasured.size.height / 2f - 2.dp.toPx())
                    .coerceIn(0f, (size.height - tagMeasured.size.height - 4.dp.toPx()).coerceAtLeast(0f))
                  drawRect(
                    color = pillColor,
                    topLeft = Offset(leftPad + plotWidth + 1.dp.toPx(), pillTop),
                    size = Size(rightAxisWidth - 2.dp.toPx(), tagMeasured.size.height + 4.dp.toPx()),
                  )
                  drawText(
                    textLayoutResult = tagMeasured,
                    topLeft = Offset(leftPad + plotWidth + 3.dp.toPx(), pillTop + 2.dp.toPx()),
                  )
                }

                val crossX = resolveCrosshairX(
                  liveRatio = liveCrosshairRatio,
                  inspectedSlot = inspectedSlot,
                  slotCount = clampedCount,
                  leftPad = leftPad,
                  plotWidth = plotWidth,
                  stepWidth = stepWidth,
                )
                if (crossX != null) {
                  drawLine(
                    color = marketColors.textSecondary.copy(alpha = 0.85f),
                    start = Offset(crossX, 0f),
                    end = Offset(crossX, size.height),
                    strokeWidth = 0.9.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 3.dp.toPx()), 0f),
                  )
                }
              }

              // Compact non-intrusive EMA legend in top-left of price pane so header stays uncluttered
              if (pane.emaIndicators.isNotEmpty()) {
                Row(
                  modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 4.dp, top = 2.dp, end = 54.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(marketColors.background.copy(alpha = 0.72f))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  pane.emaIndicators.forEach { emaInd ->
                    Text(
                      text = "E${emaInd.config.param1.toInt()}",
                      color = emaInd.config.color,
                      fontFamily = RobotoMonoFontFamily,
                      fontWeight = FontWeight.Bold,
                      fontSize = 7.5.sp,
                      maxLines = 1,
                    )
                  }
                }
              }

              // Subtle "Auto" reset badge when user manually zoomed/panned vertically
              if (isManuallyScaled) {
                Box(
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 55.dp, bottom = 3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(marketColors.headerBackground.copy(alpha = 0.9f))
                    .border(0.8.dp, marketColors.accentCyan.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                    .clickable {
                      priceZoomScale = 1f
                      pricePanFraction = 0f
                      aoZoomScale = 1f
                      koncordeZoomScale = 1f
                      cipherBZoomScale = 1f
                      bbwpZoomScale = 1f
                    }
                    .padding(horizontal = 5.dp, vertical = 1.dp)
                    .testTag("multi_chart_auto_reset_${pane.slotIndex}"),
                ) {
                  Text(
                    text = "Auto",
                    color = marketColors.accentCyan,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                  )
                }
              }
            }

            HorizontalDivider(color = marketColors.divider, thickness = 0.8.dp)

            // 2. Awesome Oscillator (AO) + Single White ADX Line Bottom Pane
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .weight(aoWeight),
            ) {
              Canvas(
                modifier = Modifier
                  .fillMaxSize()
                  .then(indicatorGestureModifier),
              ) {
                if (clampedCount <= 0 || (aoHistogram == null && adxLine == null)) return@Canvas
                val rightAxisWidth = 52.dp.toPx()
                val leftPad = 3.dp.toPx()
                val topPad = 4.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val plotWidth = (size.width - rightAxisWidth - leftPad).coerceAtLeast(1f)
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val stepWidth = plotWidth / clampedCount

                drawLine(
                  color = marketColors.divider,
                  start = Offset(leftPad + plotWidth, 0f),
                  end = Offset(leftPad + plotWidth, size.height),
                  strokeWidth = 0.7.dp.toPx(),
                )

                // AO Histogram Layer (teal-green rising / coral-red falling)
                if (aoHistogram != null) {
                  var minV = 0.0
                  var maxV = 0.0
                  for (g in startInclusive until endExclusive) {
                    val v = aoHistogram.values.getOrNull(g) ?: continue
                    if (v < minV) minV = v
                    if (v > maxV) maxV = v
                  }
                  val span = (maxV - minV).let { if (it <= 1e-12) 1.0 else it }
                  val zoomedHalf = ((span * 1.2) / 2.0) / aoZoomScale.toDouble().coerceAtLeast(0.35)
                  val center = (maxV + minV) / 2.0
                  val paddedMin = min(0.0, center - zoomedHalf)
                  val paddedMax = max(0.0, center + zoomedHalf)
                  val range = (paddedMax - paddedMin).coerceAtLeast(1e-12)

                  fun aoValToY(v: Double): Float {
                    val ratio = ((v - paddedMin) / range).toFloat()
                    return topPad + plotHeight * (1f - ratio)
                  }

                  val topAoLabel = textMeasurer.measure(formatCompactAo(paddedMax), axisTextStyle)
                  val botAoLabel = textMeasurer.measure(formatCompactAo(paddedMin), axisTextStyle)
                  drawText(topAoLabel, topLeft = Offset(leftPad + plotWidth + 3.dp.toPx(), topPad))
                  drawText(
                    botAoLabel,
                    topLeft = Offset(
                      leftPad + plotWidth + 3.dp.toPx(),
                      (size.height - bottomPad - botAoLabel.size.height).coerceAtLeast(topPad),
                    ),
                  )

                  val zeroY = aoValToY(0.0).coerceIn(topPad, topPad + plotHeight)
                  drawLine(
                    color = marketColors.border.copy(alpha = 0.7f),
                    start = Offset(leftPad, zeroY),
                    end = Offset(leftPad + plotWidth, zeroY),
                    strokeWidth = 0.7.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()), 0f),
                  )

                  clipRect(left = leftPad, top = 0f, right = leftPad + plotWidth, bottom = size.height) {
                    val barWidth = max(1.4.dp.toPx(), stepWidth * 0.62f)
                    for (g in startInclusive until endExclusive) {
                      val value = aoHistogram.values.getOrNull(g) ?: continue
                      val prev = aoHistogram.values.getOrNull(g - 1) ?: value
                      val isRising = value >= prev
                      val colorLong = when {
                        value >= 0.0 && isRising -> aoHistogram.positiveRisingColor
                        value >= 0.0 -> aoHistogram.positiveFallingColor
                        isRising -> aoHistogram.negativeRisingColor
                        else -> aoHistogram.negativeFallingColor
                      }
                      val localIdx = g - windowStart
                      val cx = leftPad + localIdx * stepWidth + stepWidth / 2f
                      val y = aoValToY(value)
                      val top = minOf(y, zeroY)
                      val barH = max(1.dp.toPx(), abs(y - zeroY))
                      drawRect(
                        color = Color(colorLong).copy(alpha = 0.94f),
                        topLeft = Offset(cx - barWidth / 2f, top),
                        size = Size(barWidth, barH),
                      )
                    }
                  }
                }

                // Single Crisp White ADX Line Layer (independently auto-scaled across visible window)
                if (adxLine != null) {
                  var adxMin = Double.POSITIVE_INFINITY
                  var adxMax = Double.NEGATIVE_INFINITY
                  for (g in startInclusive until endExclusive) {
                    val v = adxLine.values.getOrNull(g) ?: continue
                    if (v < adxMin) adxMin = v
                    if (v > adxMax) adxMax = v
                  }
                  if (adxMin.isFinite() && adxMax.isFinite()) {
                    val adxSpan = (adxMax - adxMin).let { if (it <= 1e-9) 10.0 else it }
                    val halfAdx = ((adxSpan * 1.16) / 2.0) / aoZoomScale.toDouble().coerceAtLeast(0.35)
                    val midAdx = (adxMax + adxMin) / 2.0
                    val padMin = midAdx - halfAdx
                    val padMax = midAdx + halfAdx
                    val adxRange = (padMax - padMin).coerceAtLeast(1e-9)

                    fun adxToY(v: Double): Float {
                      val ratio = ((v - padMin) / adxRange).toFloat()
                      return topPad + plotHeight * (1f - ratio)
                    }

                    clipRect(left = leftPad, top = 0f, right = leftPad + plotWidth, bottom = size.height) {
                      val adxPath = Path()
                      var started = false
                      for (g in startInclusive until endExclusive) {
                        val v = adxLine.values.getOrNull(g)
                        if (v == null) {
                          started = false
                          continue
                        }
                        val localIdx = g - windowStart
                        val x = leftPad + localIdx * stepWidth + stepWidth / 2f
                        val y = adxToY(v)
                        if (!started) {
                          adxPath.moveTo(x, y)
                          started = true
                        } else {
                          adxPath.lineTo(x, y)
                        }
                      }
                      drawPath(
                        path = adxPath,
                        color = Color(adxLine.colorHex),
                        style = Stroke(
                          width = 1.2.dp.toPx(),
                          cap = StrokeCap.Round,
                          join = StrokeJoin.Round,
                        ),
                      )
                    }
                  }
                }

                val crossX = resolveCrosshairX(
                  liveRatio = liveCrosshairRatio,
                  inspectedSlot = inspectedSlot,
                  slotCount = clampedCount,
                  leftPad = leftPad,
                  plotWidth = plotWidth,
                  stepWidth = stepWidth,
                )
                if (crossX != null) {
                  drawLine(
                    color = marketColors.textSecondary.copy(alpha = 0.85f),
                    start = Offset(crossX, 0f),
                    end = Offset(crossX, size.height),
                    strokeWidth = 0.9.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 3.dp.toPx()), 0f),
                  )
                }
              }

              Column(
                modifier = Modifier
                  .align(Alignment.TopStart)
                  .padding(start = 5.dp, top = 2.dp),
              ) {
                Text(
                  text = "ADX",
                  color = Color.White.copy(alpha = 0.9f),
                  fontFamily = InterFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 8.sp,
                  lineHeight = 9.sp,
                )
                Text(
                  text = "AO",
                  color = marketColors.textSecondary.copy(alpha = 0.85f),
                  fontFamily = InterFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 8.sp,
                  lineHeight = 9.sp,
                )
              }
            }

            // 3. Optional Koncorde 2.0 Pane (when toggled ON in Multi-Chart header)
            val koncorde = pane.koncordeIndicator
            if (koncorde != null) {
              HorizontalDivider(color = marketColors.divider, thickness = 0.8.dp)
              val currentKoncordeZoom by rememberUpdatedState(koncordeZoomScale)
              val koncordeGestureModifier = Modifier.pointerInput(pane.slotIndex, pane.timeframe.apiValue, "konc") {
                awaitEachGesture {
                  val down = awaitFirstDown(requireUnconsumed = false)
                  if (currentSlotCount <= 0) return@awaitEachGesture

                  val rightAxisWidth = 52.dp.toPx()
                  val leftPad = 3.dp.toPx()
                  val plotWidth = (size.width - rightAxisWidth - leftPad).coerceAtLeast(1f)
                  val startedOnAxis = down.position.x >= leftPad + plotWidth - 4.dp.toPx()

                  fun slotAtX(x: Float): Int {
                    val cnt = currentSlotCount
                    if (cnt <= 1) return 0
                    val clamped = (x - leftPad).coerceIn(0f, plotWidth)
                    return ((clamped / plotWidth) * (cnt - 1)).roundToInt().coerceIn(0, cnt - 1)
                  }

                  var totalMovePx = 0f
                  var dragAccumX = 0f
                  var workingOffset = currentPanOffset
                  var workingVisible = currentSlotCount.toFloat()
                  var workingKoncZoom = currentKoncordeZoom

                  while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty()) break

                    if (pressed.size >= 2) {
                      liveCrosshairRatio = null
                      val zoom = event.calculateZoom()
                      if (abs(zoom - 1f) > 0.005f) {
                        workingVisible = (workingVisible / zoom).coerceIn(6f, max(12, currentTotalCandles).toFloat())
                        visibleCount = workingVisible.roundToInt()
                      }
                      event.changes.forEach { it.consume() }
                      continue
                    }

                    val change = pressed.first()
                    if (change.positionChanged()) {
                      val delta = change.position - change.previousPosition
                      totalMovePx += abs(delta.x) + abs(delta.y)
                      change.consume()

                      if (startedOnAxis) {
                        val factor = exp((-delta.y / 95.dp.toPx()).toDouble()).toFloat()
                        workingKoncZoom = (workingKoncZoom * factor).coerceIn(0.35f, 8f)
                        koncordeZoomScale = workingKoncZoom
                      } else {
                        if (change.position.x <= leftPad + plotWidth) {
                          val ratio = ((change.position.x - leftPad) / plotWidth).coerceIn(0f, 1f)
                          liveCrosshairRatio = ratio
                          val g = currentWindowStart + slotAtX(change.position.x)
                          inspectedGlobalIndex = if (g in 0 until currentTotalCandles) g else null
                        }
                        dragAccumX += delta.x
                        val stepWidth = (plotWidth / currentSlotCount.coerceAtLeast(1)).coerceAtLeast(3f)
                        val shift = (dragAccumX / stepWidth).toInt()
                        if (shift != 0) {
                          val minOff = -(currentSlotCount - 3).coerceAtLeast(10)
                          val maxOff = (currentTotalCandles - 5).coerceAtLeast(0)
                          workingOffset = (workingOffset + shift).coerceIn(minOff, maxOff)
                          dragAccumX -= shift * stepWidth
                          panOffsetFromEnd = workingOffset
                        }
                      }
                    }
                  }

                  if (totalMovePx < viewConfiguration.touchSlop) {
                    if (startedOnAxis) {
                      val now = System.currentTimeMillis()
                      if (now - lastPriceAxisTapTime < 340L) {
                        koncordeZoomScale = 1f
                        lastPriceAxisTapTime = 0L
                      } else {
                        lastPriceAxisTapTime = now
                      }
                    } else {
                      val slot = slotAtX(down.position.x)
                      val g = currentWindowStart + slot
                      if (currentInspected == g) {
                        inspectedGlobalIndex = null
                        liveCrosshairRatio = null
                      } else {
                        inspectedGlobalIndex = if (g in 0 until currentTotalCandles) g else null
                      }
                    }
                  } else {
                    liveCrosshairRatio = null
                  }
                }
              }

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(extraPaneWeight)
                  .testTag("multi_chart_koncorde_pane_${pane.slotIndex}"),
              ) {
                Canvas(
                  modifier = Modifier
                    .fillMaxSize()
                    .then(koncordeGestureModifier),
                ) {
                  if (clampedCount <= 0) return@Canvas
                  val rightAxisWidth = 52.dp.toPx()
                  val leftPad = 3.dp.toPx()
                  val topPad = 4.dp.toPx()
                  val bottomPad = 4.dp.toPx()
                  val plotWidth = (size.width - rightAxisWidth - leftPad).coerceAtLeast(1f)
                  val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                  val stepWidth = plotWidth / clampedCount

                  drawLine(
                    color = marketColors.divider,
                    start = Offset(leftPad + plotWidth, 0f),
                    end = Offset(leftPad + plotWidth, size.height),
                    strokeWidth = 0.7.dp.toPx(),
                  )

                  var minV = 0.0
                  var maxV = 0.0
                  koncorde.series.forEach { s ->
                    val vals = when (s) {
                      is IndicatorSeries.Area -> s.values
                      is IndicatorSeries.Line -> s.values
                      else -> emptyList()
                    }
                    for (g in startInclusive until endExclusive) {
                      val v = vals.getOrNull(g) ?: continue
                      if (v < minV) minV = v
                      if (v > maxV) maxV = v
                    }
                  }
                  val span = (maxV - minV).let { if (it <= 1e-9) 100.0 else it }
                  val halfZoomed = ((span * 1.18) / 2.0) / koncordeZoomScale.toDouble().coerceAtLeast(0.35)
                  val center = (maxV + minV) / 2.0
                  val paddedMin = min(0.0, center - halfZoomed)
                  val paddedMax = max(0.0, center + halfZoomed)
                  val range = (paddedMax - paddedMin).coerceAtLeast(1e-9)

                  fun koncToY(v: Double): Float {
                    val ratio = ((v - paddedMin) / range).toFloat()
                    return topPad + plotHeight * (1f - ratio)
                  }

                  val topLbl = textMeasurer.measure(String.format(Locale.US, "%.0f", paddedMax), axisTextStyle)
                  val botLbl = textMeasurer.measure(String.format(Locale.US, "%.0f", paddedMin), axisTextStyle)
                  drawText(topLbl, topLeft = Offset(leftPad + plotWidth + 3.dp.toPx(), topPad))
                  drawText(
                    botLbl,
                    topLeft = Offset(
                      leftPad + plotWidth + 3.dp.toPx(),
                      (size.height - bottomPad - botLbl.size.height).coerceAtLeast(topPad),
                    ),
                  )

                  if (50.0 in paddedMin..paddedMax) {
                    val y50 = koncToY(50.0)
                    drawLine(
                      color = Color(0xFFE6C84C).copy(alpha = 0.8f),
                      start = Offset(leftPad, y50),
                      end = Offset(leftPad + plotWidth, y50),
                      strokeWidth = 0.8.dp.toPx(),
                    )
                  }
                  val y0 = koncToY(0.0).coerceIn(topPad, topPad + plotHeight)
                  drawLine(
                    color = marketColors.border.copy(alpha = 0.75f),
                    start = Offset(leftPad, y0),
                    end = Offset(leftPad + plotWidth, y0),
                    strokeWidth = 0.7.dp.toPx(),
                  )

                  clipRect(left = leftPad, top = 0f, right = leftPad + plotWidth, bottom = size.height) {
                    koncorde.series.forEach { series ->
                      when (series) {
                        is IndicatorSeries.Area -> drawAreaSeries(
                          series = series,
                          windowStart = windowStart,
                          startInclusive = startInclusive,
                          endExclusive = endExclusive,
                          leftPadding = leftPad,
                          stepWidth = stepWidth,
                          valueToY = ::koncToY,
                        )
                        is IndicatorSeries.Line -> {
                          val linePath = Path()
                          var started = false
                          for (g in startInclusive until endExclusive) {
                            val v = series.values.getOrNull(g)
                            if (v == null) {
                              started = false
                              continue
                            }
                            val localIdx = g - windowStart
                            val x = leftPad + localIdx * stepWidth + stepWidth / 2f
                            val y = koncToY(v)
                            if (!started) {
                              linePath.moveTo(x, y)
                              started = true
                            } else {
                              linePath.lineTo(x, y)
                            }
                          }
                          drawPath(
                            path = linePath,
                            color = Color(series.colorHex),
                            style = Stroke(
                              width = (series.strokeWidthDp * 0.85f).dp.toPx(),
                              cap = StrokeCap.Round,
                              join = StrokeJoin.Round,
                            ),
                          )
                        }
                        else -> Unit
                      }
                    }
                  }

                  val crossX = resolveCrosshairX(
                    liveRatio = liveCrosshairRatio,
                    inspectedSlot = inspectedSlot,
                    slotCount = clampedCount,
                    leftPad = leftPad,
                    plotWidth = plotWidth,
                    stepWidth = stepWidth,
                  )
                  if (crossX != null) {
                    drawLine(
                      color = marketColors.textSecondary.copy(alpha = 0.85f),
                      start = Offset(crossX, 0f),
                      end = Offset(crossX, size.height),
                      strokeWidth = 0.9.dp.toPx(),
                      pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 3.dp.toPx()), 0f),
                    )
                  }
                }

                Text(
                  text = "Koncorde 2.0",
                  color = Color(0xFF00DDF5).copy(alpha = 0.9f),
                  fontFamily = InterFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 7.5.sp,
                  modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 5.dp, top = 2.dp),
                )
              }
            }

            // 4. Optional VuManChu Cipher B + Divergences Pane
            val cipherB = pane.cipherBIndicator
            if (cipherB != null) {
              HorizontalDivider(color = marketColors.divider, thickness = 0.8.dp)
              val currentCipherZoom by rememberUpdatedState(cipherBZoomScale)
              val cipherGestureModifier = Modifier.pointerInput(pane.slotIndex, pane.timeframe.apiValue, "vmc") {
                awaitEachGesture {
                  val down = awaitFirstDown(requireUnconsumed = false)
                  if (currentSlotCount <= 0) return@awaitEachGesture

                  val rightAxisWidth = 52.dp.toPx()
                  val leftPad = 3.dp.toPx()
                  val plotWidth = (size.width - rightAxisWidth - leftPad).coerceAtLeast(1f)
                  val startedOnAxis = down.position.x >= leftPad + plotWidth - 4.dp.toPx()

                  fun slotAtX(x: Float): Int {
                    val cnt = currentSlotCount
                    if (cnt <= 1) return 0
                    val clamped = (x - leftPad).coerceIn(0f, plotWidth)
                    return ((clamped / plotWidth) * (cnt - 1)).roundToInt().coerceIn(0, cnt - 1)
                  }

                  var totalMovePx = 0f
                  var dragAccumX = 0f
                  var workingOffset = currentPanOffset
                  var workingVisible = currentSlotCount.toFloat()
                  var workingCipherZoom = currentCipherZoom

                  while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty()) break

                    if (pressed.size >= 2) {
                      liveCrosshairRatio = null
                      val zoom = event.calculateZoom()
                      if (abs(zoom - 1f) > 0.005f) {
                        workingVisible = (workingVisible / zoom).coerceIn(6f, max(12, currentTotalCandles).toFloat())
                        visibleCount = workingVisible.roundToInt()
                      }
                      event.changes.forEach { it.consume() }
                      continue
                    }

                    val change = pressed.first()
                    if (change.positionChanged()) {
                      val delta = change.position - change.previousPosition
                      totalMovePx += abs(delta.x) + abs(delta.y)
                      change.consume()

                      if (startedOnAxis) {
                        val factor = exp((-delta.y / 95.dp.toPx()).toDouble()).toFloat()
                        workingCipherZoom = (workingCipherZoom * factor).coerceIn(0.35f, 8f)
                        cipherBZoomScale = workingCipherZoom
                      } else {
                        if (change.position.x <= leftPad + plotWidth) {
                          val ratio = ((change.position.x - leftPad) / plotWidth).coerceIn(0f, 1f)
                          liveCrosshairRatio = ratio
                          val g = currentWindowStart + slotAtX(change.position.x)
                          inspectedGlobalIndex = if (g in 0 until currentTotalCandles) g else null
                        }
                        dragAccumX += delta.x
                        val stepWidth = (plotWidth / currentSlotCount.coerceAtLeast(1)).coerceAtLeast(3f)
                        val shift = (dragAccumX / stepWidth).toInt()
                        if (shift != 0) {
                          val minOff = -(currentSlotCount - 3).coerceAtLeast(10)
                          val maxOff = (currentTotalCandles - 5).coerceAtLeast(0)
                          workingOffset = (workingOffset + shift).coerceIn(minOff, maxOff)
                          dragAccumX -= shift * stepWidth
                          panOffsetFromEnd = workingOffset
                        }
                      }
                    }
                  }

                  if (totalMovePx < viewConfiguration.touchSlop) {
                    if (startedOnAxis) {
                      val now = System.currentTimeMillis()
                      if (now - lastPriceAxisTapTime < 340L) {
                        cipherBZoomScale = 1f
                        lastPriceAxisTapTime = 0L
                      } else {
                        lastPriceAxisTapTime = now
                      }
                    } else {
                      val slot = slotAtX(down.position.x)
                      val g = currentWindowStart + slot
                      if (currentInspected == g) {
                        inspectedGlobalIndex = null
                        liveCrosshairRatio = null
                      } else {
                        inspectedGlobalIndex = if (g in 0 until currentTotalCandles) g else null
                      }
                    }
                  } else {
                    liveCrosshairRatio = null
                  }
                }
              }

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(extraPaneWeight)
                  .testTag("multi_chart_cipher_b_pane_${pane.slotIndex}"),
              ) {
                Canvas(
                  modifier = Modifier
                    .fillMaxSize()
                    .then(cipherGestureModifier),
                ) {
                  if (clampedCount <= 0) return@Canvas
                  val rightAxisWidth = 52.dp.toPx()
                  val leftPad = 3.dp.toPx()
                  val topPad = 4.dp.toPx()
                  val bottomPad = 6.dp.toPx()
                  val plotWidth = (size.width - rightAxisWidth - leftPad).coerceAtLeast(1f)
                  val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                  val stepWidth = plotWidth / clampedCount

                  drawLine(
                    color = marketColors.divider,
                    start = Offset(leftPad + plotWidth, 0f),
                    end = Offset(leftPad + plotWidth, size.height),
                    strokeWidth = 0.7.dp.toPx(),
                  )

                  var minV = -65.0
                  var maxV = 105.0
                  cipherB.series.forEach { s ->
                    val vals = when (s) {
                      is IndicatorSeries.Area -> s.values
                      is IndicatorSeries.Line -> s.values
                      is IndicatorSeries.Dots -> s.values
                      else -> emptyList()
                    }
                    for (g in startInclusive until endExclusive) {
                      val v = vals.getOrNull(g) ?: continue
                      if (v < minV) minV = v
                      if (v > maxV) maxV = v
                    }
                  }
                  val span = (maxV - minV).let { if (it <= 1e-9) 180.0 else it }
                  val halfZoomed = ((span * 1.12) / 2.0) / cipherBZoomScale.toDouble().coerceAtLeast(0.35)
                  val center = (maxV + minV) / 2.0
                  val paddedMin = center - halfZoomed
                  val paddedMax = center + halfZoomed
                  val range = (paddedMax - paddedMin).coerceAtLeast(1e-9)

                  fun vmcToY(v: Double): Float {
                    val ratio = ((v - paddedMin) / range).toFloat()
                    return topPad + plotHeight * (1f - ratio)
                  }

                  val topLbl = textMeasurer.measure(String.format(Locale.US, "%.0f", paddedMax), axisTextStyle)
                  val botLbl = textMeasurer.measure(String.format(Locale.US, "%.0f", paddedMin), axisTextStyle)
                  drawText(topLbl, topLeft = Offset(leftPad + plotWidth + 3.dp.toPx(), topPad))
                  drawText(
                    botLbl,
                    topLeft = Offset(
                      leftPad + plotWidth + 3.dp.toPx(),
                      (size.height - bottomPad - botLbl.size.height).coerceAtLeast(topPad),
                    ),
                  )

                  if (100.0 in paddedMin..paddedMax) {
                    val y100 = vmcToY(100.0)
                    drawLine(
                      color = Color.White.copy(alpha = 0.85f),
                      start = Offset(leftPad, y100),
                      end = Offset(leftPad + plotWidth, y100),
                      strokeWidth = 1.dp.toPx(),
                      pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.8.dp.toPx(), 3.2.dp.toPx()), 0f),
                    )
                  }
                  listOf(60.0, -60.0).forEach { lvl ->
                    if (lvl in paddedMin..paddedMax) {
                      val y = vmcToY(lvl)
                      drawLine(
                        color = Color.White.copy(alpha = 0.7f),
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + plotWidth, y),
                        strokeWidth = 0.7.dp.toPx(),
                      )
                    }
                  }
                  val y0 = vmcToY(0.0).coerceIn(topPad, topPad + plotHeight)
                  drawLine(
                    color = marketColors.border.copy(alpha = 0.7f),
                    start = Offset(leftPad, y0),
                    end = Offset(leftPad + plotWidth, y0),
                    strokeWidth = 0.6.dp.toPx(),
                  )

                  clipRect(left = leftPad, top = 0f, right = leftPad + plotWidth, bottom = size.height) {
                    cipherB.series.forEach { series ->
                      when (series) {
                        is IndicatorSeries.Area -> drawAreaSeries(
                          series = series,
                          windowStart = windowStart,
                          startInclusive = startInclusive,
                          endExclusive = endExclusive,
                          leftPadding = leftPad,
                          stepWidth = stepWidth,
                          valueToY = ::vmcToY,
                        )
                        is IndicatorSeries.Line -> {
                          val linePath = Path()
                          var started = false
                          for (g in startInclusive until endExclusive) {
                            val v = series.values.getOrNull(g)
                            if (v == null) {
                              started = false
                              continue
                            }
                            val localIdx = g - windowStart
                            val x = leftPad + localIdx * stepWidth + stepWidth / 2f
                            val y = vmcToY(v)
                            if (!started) {
                              linePath.moveTo(x, y)
                              started = true
                            } else {
                              linePath.lineTo(x, y)
                            }
                          }
                          drawPath(
                            path = linePath,
                            color = Color(series.colorHex),
                            style = Stroke(
                              width = (series.strokeWidthDp * 0.8f).dp.toPx(),
                              cap = StrokeCap.Round,
                              join = StrokeJoin.Round,
                            ),
                          )
                        }
                        is IndicatorSeries.Dots -> drawDotsSeries(
                          series = series,
                          windowStart = windowStart,
                          startInclusive = startInclusive,
                          endExclusive = endExclusive,
                          leftPadding = leftPad,
                          stepWidth = stepWidth,
                          valueToY = ::vmcToY,
                          radiusScale = 0.75f,
                        )
                        is IndicatorSeries.BottomRibbon -> drawBottomRibbon(
                          series = series,
                          windowStart = windowStart,
                          startInclusive = startInclusive,
                          endExclusive = endExclusive,
                          leftPadding = leftPad,
                          stepWidth = stepWidth,
                          bottomY = size.height - 1.dp.toPx(),
                          ribbonHeight = 3.dp.toPx(),
                        )
                        else -> Unit
                      }
                    }
                  }

                  val crossX = resolveCrosshairX(
                    liveRatio = liveCrosshairRatio,
                    inspectedSlot = inspectedSlot,
                    slotCount = clampedCount,
                    leftPad = leftPad,
                    plotWidth = plotWidth,
                    stepWidth = stepWidth,
                  )
                  if (crossX != null) {
                    drawLine(
                      color = marketColors.textSecondary.copy(alpha = 0.85f),
                      start = Offset(crossX, 0f),
                      end = Offset(crossX, size.height),
                      strokeWidth = 0.9.dp.toPx(),
                      pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 3.dp.toPx()), 0f),
                    )
                  }
                }

                Text(
                  text = "Cipher B",
                  color = Color(0xFF6EA8FE).copy(alpha = 0.92f),
                  fontFamily = InterFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 7.5.sp,
                  modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 5.dp, top = 2.dp),
                )
              }
            }

            // 5. Optional Bollinger Band Width Percentile (BBWP) Pane
            val bbwp = pane.bbwpIndicator
            if (bbwp != null) {
              HorizontalDivider(color = marketColors.divider, thickness = 0.8.dp)
              val currentBbwpZoom by rememberUpdatedState(bbwpZoomScale)
              val bbwpGestureModifier = Modifier.pointerInput(pane.slotIndex, pane.timeframe.apiValue, "bbwp") {
                awaitEachGesture {
                  val down = awaitFirstDown(requireUnconsumed = false)
                  if (currentSlotCount <= 0) return@awaitEachGesture

                  val rightAxisWidth = 52.dp.toPx()
                  val leftPad = 3.dp.toPx()
                  val plotWidth = (size.width - rightAxisWidth - leftPad).coerceAtLeast(1f)
                  val startedOnAxis = down.position.x >= leftPad + plotWidth - 4.dp.toPx()

                  fun slotAtX(x: Float): Int {
                    val cnt = currentSlotCount
                    if (cnt <= 1) return 0
                    val clamped = (x - leftPad).coerceIn(0f, plotWidth)
                    return ((clamped / plotWidth) * (cnt - 1)).roundToInt().coerceIn(0, cnt - 1)
                  }

                  var totalMovePx = 0f
                  var dragAccumX = 0f
                  var workingOffset = currentPanOffset
                  var workingVisible = currentSlotCount.toFloat()
                  var workingBbwpZoom = currentBbwpZoom

                  while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty()) break

                    if (pressed.size >= 2) {
                      liveCrosshairRatio = null
                      val zoom = event.calculateZoom()
                      if (abs(zoom - 1f) > 0.005f) {
                        workingVisible = (workingVisible / zoom).coerceIn(6f, max(12, currentTotalCandles).toFloat())
                        visibleCount = workingVisible.roundToInt()
                      }
                      event.changes.forEach { it.consume() }
                      continue
                    }

                    val change = pressed.first()
                    if (change.positionChanged()) {
                      val delta = change.position - change.previousPosition
                      totalMovePx += abs(delta.x) + abs(delta.y)
                      change.consume()

                      if (startedOnAxis) {
                        val factor = exp((-delta.y / 95.dp.toPx()).toDouble()).toFloat()
                        workingBbwpZoom = (workingBbwpZoom * factor).coerceIn(0.35f, 8f)
                        bbwpZoomScale = workingBbwpZoom
                      } else {
                        if (change.position.x <= leftPad + plotWidth) {
                          val ratio = ((change.position.x - leftPad) / plotWidth).coerceIn(0f, 1f)
                          liveCrosshairRatio = ratio
                          val g = currentWindowStart + slotAtX(change.position.x)
                          inspectedGlobalIndex = if (g in 0 until currentTotalCandles) g else null
                        }
                        dragAccumX += delta.x
                        val stepWidth = (plotWidth / currentSlotCount.coerceAtLeast(1)).coerceAtLeast(3f)
                        val shift = (dragAccumX / stepWidth).toInt()
                        if (shift != 0) {
                          val minOff = -(currentSlotCount - 3).coerceAtLeast(10)
                          val maxOff = (currentTotalCandles - 5).coerceAtLeast(0)
                          workingOffset = (workingOffset + shift).coerceIn(minOff, maxOff)
                          dragAccumX -= shift * stepWidth
                          panOffsetFromEnd = workingOffset
                        }
                      }
                    }
                  }

                  if (totalMovePx < viewConfiguration.touchSlop) {
                    if (startedOnAxis) {
                      val now = System.currentTimeMillis()
                      if (now - lastPriceAxisTapTime < 340L) {
                        bbwpZoomScale = 1f
                        lastPriceAxisTapTime = 0L
                      } else {
                        lastPriceAxisTapTime = now
                      }
                    } else {
                      val slot = slotAtX(down.position.x)
                      val g = currentWindowStart + slot
                      if (currentInspected == g) {
                        inspectedGlobalIndex = null
                        liveCrosshairRatio = null
                      } else {
                        inspectedGlobalIndex = if (g in 0 until currentTotalCandles) g else null
                      }
                    }
                  } else {
                    liveCrosshairRatio = null
                  }
                }
              }

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(extraPaneWeight)
                  .testTag("multi_chart_bbwp_pane_${pane.slotIndex}"),
              ) {
                Canvas(
                  modifier = Modifier
                    .fillMaxSize()
                    .then(bbwpGestureModifier),
                ) {
                  if (clampedCount <= 0) return@Canvas
                  val rightAxisWidth = 52.dp.toPx()
                  val leftPad = 3.dp.toPx()
                  val topPad = 4.dp.toPx()
                  val bottomPad = 4.dp.toPx()
                  val plotWidth = (size.width - rightAxisWidth - leftPad).coerceAtLeast(1f)
                  val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                  val stepWidth = plotWidth / clampedCount

                  drawLine(
                    color = marketColors.divider,
                    start = Offset(leftPad + plotWidth, 0f),
                    end = Offset(leftPad + plotWidth, size.height),
                    strokeWidth = 0.7.dp.toPx(),
                  )

                  val halfZoomed = (55.0) / bbwpZoomScale.toDouble().coerceAtLeast(0.35)
                  val paddedMin = 50.0 - halfZoomed
                  val paddedMax = 50.0 + halfZoomed
                  val range = (paddedMax - paddedMin).coerceAtLeast(1e-9)

                  fun bbwpToY(v: Double): Float {
                    val ratio = ((v - paddedMin) / range).toFloat()
                    return topPad + plotHeight * (1f - ratio)
                  }

                  val topLbl = textMeasurer.measure(String.format(Locale.US, "%.0f", paddedMax.coerceAtMost(100.0)), axisTextStyle)
                  val botLbl = textMeasurer.measure(String.format(Locale.US, "%.0f", paddedMin.coerceAtLeast(0.0)), axisTextStyle)
                  drawText(topLbl, topLeft = Offset(leftPad + plotWidth + 3.dp.toPx(), topPad))
                  drawText(
                    botLbl,
                    topLeft = Offset(
                      leftPad + plotWidth + 3.dp.toPx(),
                      (size.height - bottomPad - botLbl.size.height).coerceAtLeast(topPad),
                    ),
                  )

                  clipRect(left = leftPad, top = 0f, right = leftPad + plotWidth, bottom = size.height) {
                    // 1. Extreme high/low full-height vertical bars behind lines
                    bbwp.series.forEach { series ->
                      if (series is IndicatorSeries.VerticalBars) {
                        drawVerticalBarsSeries(
                          series = series,
                          windowStart = windowStart,
                          startInclusive = startInclusive,
                          endExclusive = endExclusive,
                          leftPadding = leftPad,
                          stepWidth = stepWidth,
                          topY = 0f,
                          bottomY = size.height,
                        )
                      }
                    }

                    // 2. Reference horizontal lines (100/98 red, 50 dashed white, 2/0 blue)
                    bbwp.referenceLevels.forEach { level ->
                      if (level in paddedMin..paddedMax) {
                        val y = bbwpToY(level)
                        when {
                          level >= 90.0 -> drawLine(
                            color = Color(0xFFD91E1E).copy(alpha = if (level >= 100.0) 0.90f else 0.72f),
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + plotWidth, y),
                            strokeWidth = 0.75.dp.toPx(),
                          )
                          level <= 10.0 -> drawLine(
                            color = Color(0xFF1A4CFF).copy(alpha = if (level <= 0.0) 0.90f else 0.72f),
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + plotWidth, y),
                            strokeWidth = 0.75.dp.toPx(),
                          )
                          level == 50.0 -> drawLine(
                            color = Color.White.copy(alpha = 0.55f),
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + plotWidth, y),
                            strokeWidth = 0.7.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()), 0f),
                          )
                        }
                      }
                    }

                    // 3. Rainbow spectrum BBWP line
                    bbwp.series.forEach { series ->
                      if (series is IndicatorSeries.SpectrumLine) {
                        drawSpectrumLineSeries(
                          series = series,
                          windowStart = windowStart,
                          startInclusive = startInclusive,
                          endExclusive = endExclusive,
                          leftPadding = leftPad,
                          stepWidth = stepWidth,
                          valueToY = ::bbwpToY,
                          strokeScale = 0.82f,
                        )
                      }
                    }
                  }

                  val crossX = resolveCrosshairX(
                    liveRatio = liveCrosshairRatio,
                    inspectedSlot = inspectedSlot,
                    slotCount = clampedCount,
                    leftPad = leftPad,
                    plotWidth = plotWidth,
                    stepWidth = stepWidth,
                  )
                  if (crossX != null) {
                    drawLine(
                      color = marketColors.textSecondary.copy(alpha = 0.85f),
                      start = Offset(crossX, 0f),
                      end = Offset(crossX, size.height),
                      strokeWidth = 0.9.dp.toPx(),
                      pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 3.dp.toPx()), 0f),
                    )
                  }
                }

                Text(
                  text = "BBWP",
                  color = Color(0xFFFF9100).copy(alpha = 0.94f),
                  fontFamily = InterFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 7.5.sp,
                  modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 5.dp, top = 2.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun resolveCrosshairX(
  liveRatio: Float?,
  inspectedSlot: Int?,
  slotCount: Int,
  leftPad: Float,
  plotWidth: Float,
  stepWidth: Float,
): Float? {
  return when {
    liveRatio != null -> {
      (leftPad + liveRatio * plotWidth).coerceIn(leftPad, leftPad + plotWidth)
    }
    inspectedSlot != null && inspectedSlot in 0 until slotCount -> {
      (leftPad + inspectedSlot * stepWidth + stepWidth / 2f).coerceIn(leftPad, leftPad + plotWidth)
    }
    else -> null
  }
}

private fun formatCompactAo(value: Double): String {
  val absVal = abs(value)
  return when {
    absVal >= 1_000_000.0 -> formatCompactVolume(value)
    absVal >= 100.0 -> String.format(Locale.US, "%.1f", value)
    absVal >= 1.0 -> String.format(Locale.US, "%.2f", value)
    absVal >= 0.01 -> String.format(Locale.US, "%.4f", value)
    else -> String.format(Locale.US, "%.5f", value)
  }
}
