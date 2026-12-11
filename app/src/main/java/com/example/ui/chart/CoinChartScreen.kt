package com.example.ui.chart

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Addchart
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChartAnchorPoint
import com.example.data.model.ChartDrawing
import com.example.data.model.ChartStyle
import com.example.data.model.ChartTimeframe
import com.example.data.model.ComputedIndicator
import com.example.data.model.DrawingTool
import com.example.data.model.EmaSlotConfig
import com.example.data.model.IndicatorConfig
import com.example.data.model.IndicatorPlacement
import com.example.data.model.IndicatorType
import com.example.data.model.KlineCandle
import com.example.data.model.MarketCoin
import com.example.data.model.TimeframeUnit
import com.example.data.model.TradingViewDrawingSettings
import com.example.data.model.formatCompactVolume
import com.example.data.model.formatNumericPrice
import com.example.ui.screener.CoinAvatar
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.RobotoMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun CoinChartScreen(
  coin: MarketCoin,
  candles: List<KlineCandle>,
  computedIndicators: List<ComputedIndicator>,
  allIndicators: List<IndicatorConfig>,
  emaSlots: List<EmaSlotConfig> = emptyList(),
  quickTimeframes: List<ChartTimeframe>,
  customTimeframes: List<ChartTimeframe>,
  timeframe: ChartTimeframe,
  chartStyle: ChartStyle,
  activeDrawingTool: DrawingTool,
  drawingSettings: TradingViewDrawingSettings,
  drawings: List<ChartDrawing>,
  selectedDrawingId: String?,
  activeRuler: ChartDrawing?,
  isStarred: Boolean,
  isLoading: Boolean,
  errorMessage: String?,
  onBackClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  onSelectTimeframe: (ChartTimeframe) -> Unit,
  onSelectChartStyle: (ChartStyle) -> Unit,
  onRefreshChart: () -> Unit,
  onAddIndicator: (IndicatorType) -> IndicatorConfig,
  onAddAoAdxCombined: () -> Unit,
  onAddEmaSlot: () -> Unit = {},
  onUpdateEmaSlotPeriod: (String, Int) -> Unit = { _, _ -> },
  onUpdateEmaSlotColor: (String, Long) -> Unit = { _, _ -> },
  onRemoveEmaSlot: (String) -> Unit = {},
  onClearAllAddedIndicators: () -> Unit = {},
  onUpdateIndicator: (IndicatorConfig) -> Unit,
  onRemoveIndicator: (String) -> Unit,
  onToggleIndicatorVisibility: (String) -> Unit,
  onChangeIndicatorPlacement: (String, IndicatorPlacement) -> Unit,
  onMountIndicatorOn: (String, String) -> Unit,
  onUnmountIndicator: (String) -> Unit,
  onMoveIndicator: (String, Int) -> Unit,
  onAddCustomTimeframe: (Int, TimeframeUnit) -> ChartTimeframe,
  onRemoveCustomTimeframe: (ChartTimeframe) -> Unit,
  onToggleQuickTimeframe: (ChartTimeframe) -> Unit,
  onSelectDrawingTool: (DrawingTool) -> Unit,
  onCreateDrawing: (ChartDrawing) -> Unit,
  onUpdateDrawing: (ChartDrawing) -> Unit,
  onSelectDrawing: (String?) -> Unit,
  onDeleteSelectedDrawing: () -> Unit,
  onToggleMagnetMode: () -> Unit,
  onToggleStayInDrawingMode: () -> Unit,
  onToggleDrawingsLocked: () -> Unit,
  onToggleDrawingsHidden: () -> Unit,
  onUpdateRuler: (ChartDrawing?) -> Unit,
  onUndoDrawing: () -> Unit,
  onClearDrawings: () -> Unit,
  onRotateToLandscape: () -> Unit = {},
) {
  BackHandler(onBack = onBackClick)

  val marketColors = LocalMarketColors.current
  var inspectedGlobalIndex by remember(coin.symbol, timeframe) { mutableStateOf<Int?>(null) }
  var visibleCount by remember(coin.symbol, timeframe) { mutableIntStateOf(72) }
  var panOffsetFromEnd by remember(coin.symbol, timeframe) { mutableIntStateOf(0) }
  var priceZoomScale by remember(coin.symbol, timeframe) { mutableFloatStateOf(1f) }
  var pricePanFraction by remember(coin.symbol, timeframe) { mutableFloatStateOf(0f) }

  var showIndicatorsSheet by remember { mutableStateOf(false) }
  var showTimeframesSheet by remember { mutableStateOf(false) }
  var editingIndicator by remember { mutableStateOf<IndicatorConfig?>(null) }
  var paneToMountInto by remember { mutableStateOf<IndicatorConfig?>(null) }
  var paneSettingsChoices by remember { mutableStateOf<List<IndicatorConfig>>(emptyList()) }

  var openFlyout by remember { mutableStateOf<RailFlyoutGroup?>(null) }
  var flyoutAnchorBounds by remember { mutableStateOf(Rect.Zero) }
  var rootBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
  var pendingTextAnchor by remember { mutableStateOf<ChartAnchorPoint?>(null) }
  var editingTextDrawing by remember { mutableStateOf<ChartDrawing?>(null) }

  val selectedDrawing = remember(drawings, selectedDrawingId) {
    drawings.firstOrNull { it.id == selectedDrawingId }
  }

  val inspectedCandle = remember(candles, inspectedGlobalIndex) {
    val idx = inspectedGlobalIndex
    if (idx != null && idx in candles.indices) candles[idx] else candles.lastOrNull()
  }

  val fullDateFormatter = remember(timeframe) {
    val pattern = if (timeframe.isSeconds) "dd MMM h:mm:ss a" else "dd MMM h:mm a"
    SimpleDateFormat(pattern, Locale.US)
  }

  Scaffold(
    containerColor = marketColors.background,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(marketColors.background)
        .padding(innerPadding)
        .onGloballyPositioned { rootBoundsInWindow = it.boundsInWindow() },
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 820.dp),
      ) {
        // Top Header Bar with rounded action buttons
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(marketColors.headerBackground)
            .padding(horizontal = 6.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("chart_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              tint = marketColors.textPrimary,
            )
          }

          CoinAvatar(
            baseAsset = coin.baseAsset,
            iconUrl = coin.iconUrl,
          )

          Spacer(modifier = Modifier.width(8.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = buildAnnotatedString {
                withStyle(
                  SpanStyle(
                    color = marketColors.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                  ),
                ) {
                  append(coin.baseAsset)
                }
                withStyle(
                  SpanStyle(
                    color = marketColors.textSecondary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                  ),
                ) {
                  append(".${coin.quoteAsset}")
                }
              },
              maxLines = 1,
            )
            Text(
              text = "Bitunix · ${coin.formattedPrice} (${coin.formattedChangePercent})",
              color = if (coin.priceChangePercent >= 0.0) marketColors.gainPill else marketColors.lossPill,
              fontFamily = RobotoMonoFontFamily,
              fontSize = 11.sp,
              maxLines = 1,
            )
          }

          val totalVisibleIndicators = allIndicators.count { it.visible } + emaSlots.size
          Row(
            modifier = Modifier
              .height(34.dp)
              .clip(CircleShape)
              .background(marketColors.accentCyanTint)
              .border(1.dp, marketColors.accentCyan, CircleShape)
              .clickable { showIndicatorsSheet = true }
              .padding(horizontal = 9.dp)
              .testTag("open_indicators_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Addchart,
              contentDescription = stringResource(R.string.indicators_button),
              tint = marketColors.accentCyan,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = "Ind. ($totalVisibleIndicators)",
              color = marketColors.accentCyan,
              fontFamily = InterFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 11.5.sp,
              maxLines = 1,
            )
            Icon(
              imageVector = Icons.Rounded.KeyboardArrowDown,
              contentDescription = null,
              tint = marketColors.accentCyan,
              modifier = Modifier.size(14.dp),
            )
          }

          Spacer(modifier = Modifier.width(6.dp))

          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(marketColors.tabSurface)
              .border(1.dp, marketColors.border, CircleShape)
              .clickable { onToggleFavorite() }
              .testTag("chart_star_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
              contentDescription = stringResource(R.string.cd_star_row),
              tint = if (isStarred) marketColors.starGold else marketColors.textSecondary,
              modifier = Modifier.size(17.dp),
            )
          }

          Spacer(modifier = Modifier.width(4.dp))

          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(marketColors.tabSurface)
              .border(1.dp, marketColors.border, CircleShape)
              .clickable { onRotateToLandscape() }
              .testTag("rotate_to_landscape_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.ScreenRotation,
              contentDescription = stringResource(R.string.cd_rotate_landscape),
              tint = marketColors.accentCyan,
              modifier = Modifier.size(16.dp),
            )
          }

          Spacer(modifier = Modifier.width(4.dp))

          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(marketColors.tabSurface)
              .border(1.dp, marketColors.border, CircleShape)
              .clickable { onRefreshChart() }
              .testTag("chart_refresh_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.cd_refresh),
              tint = marketColors.textSecondary,
              modifier = Modifier.size(17.dp),
            )
          }
        }

        // Quick-Access Timeframes Bar + Customizer + Chart Style
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(marketColors.background)
            .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier
              .weight(1f)
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val displayedTimeframes = remember(quickTimeframes, timeframe) {
              (quickTimeframes + timeframe)
                .distinctBy { it.apiValue }
                .sortedWith(compareBy<ChartTimeframe> { it.secondsPerCandle }.thenBy { it.apiValue })
            }
            displayedTimeframes.forEach { tf ->
              val isSelected = tf == timeframe
              val borderColor = if (isSelected) marketColors.accentCyan else marketColors.border
              val bgColor = if (isSelected) marketColors.accentCyanTint else marketColors.tabSurface
              val textColor = if (isSelected) marketColors.accentCyan else marketColors.textSecondary

              Box(
                modifier = Modifier
                  .defaultMinSize(minWidth = 36.dp, minHeight = 32.dp)
                  .clip(CircleShape)
                  .clickable { onSelectTimeframe(tf) }
                  .padding(vertical = 2.dp)
                  .testTag("timeframe_tab_${tf.apiValue}"),
                contentAlignment = Alignment.Center,
              ) {
                Box(
                  modifier = Modifier
                    .height(27.dp)
                    .clip(CircleShape)
                    .background(bgColor)
                    .border(1.dp, borderColor, CircleShape)
                    .padding(horizontal = 9.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = tf.displayLabel,
                    color = textColor,
                    fontFamily = InterFontFamily,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.width(6.dp))

          ChartToolbarIconButton(
            icon = Icons.Rounded.Tune,
            contentDescription = stringResource(R.string.timeframes_sheet_title),
            selected = false,
            onClick = { showTimeframesSheet = true },
            modifier = Modifier.testTag("customize_timeframes_button"),
          )

          Spacer(modifier = Modifier.width(4.dp))

          ChartToolbarIconButton(
            icon = Icons.Rounded.CandlestickChart,
            contentDescription = stringResource(R.string.chart_mode_candles),
            selected = chartStyle == ChartStyle.CANDLES,
            onClick = { onSelectChartStyle(ChartStyle.CANDLES) },
            modifier = Modifier.testTag("chart_mode_candles"),
          )

          Spacer(modifier = Modifier.width(4.dp))

          ChartToolbarIconButton(
            icon = Icons.Rounded.ShowChart,
            contentDescription = stringResource(R.string.chart_mode_area),
            selected = chartStyle == ChartStyle.AREA,
            onClick = { onSelectChartStyle(ChartStyle.AREA) },
            modifier = Modifier.testTag("chart_mode_area"),
          )
        }

        // OHLCV + Zoom / Pan strip
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(marketColors.headerBackground.copy(alpha = 0.65f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          if (inspectedCandle != null) {
            val candleColor = if (inspectedCandle.isBullish) marketColors.gainPill else marketColors.lossPill
            Row(
              modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = fullDateFormatter.format(Date(inspectedCandle.openTimeMillis)),
                color = marketColors.textSecondary,
                fontFamily = RobotoMonoFontFamily,
                fontSize = 10.sp,
              )
              OhlcItem(stringResource(R.string.ohlc_open), formatNumericPrice(inspectedCandle.open), candleColor)
              OhlcItem(stringResource(R.string.ohlc_high), formatNumericPrice(inspectedCandle.high), candleColor)
              OhlcItem(stringResource(R.string.ohlc_low), formatNumericPrice(inspectedCandle.low), candleColor)
              OhlcItem(stringResource(R.string.ohlc_close), formatNumericPrice(inspectedCandle.close), candleColor)
              OhlcItem(stringResource(R.string.ohlc_vol), formatCompactVolume(inspectedCandle.volume), marketColors.accentCyan)
            }
          } else {
            Spacer(modifier = Modifier.weight(1f))
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            MiniNavIcon(
              icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
              contentDescription = "Mover atrás",
              onClick = {
                val maxOffset = (candles.size - 5).coerceAtLeast(0)
                panOffsetFromEnd = (panOffsetFromEnd + 12).coerceAtMost(maxOffset)
              },
            )
            MiniNavIcon(
              icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "Mover adelante",
              onClick = {
                val minOffset = -(visibleCount - 3).coerceAtLeast(12)
                panOffsetFromEnd = (panOffsetFromEnd - 12).coerceAtLeast(minOffset)
              },
            )
            MiniNavIcon(
              icon = Icons.Rounded.ZoomIn,
              contentDescription = "Acercar gráfico",
              onClick = {
                visibleCount = (visibleCount * 0.78f).toInt().coerceAtLeast(5)
                priceZoomScale = (priceZoomScale * 1.15f).coerceAtMost(15f)
              },
            )
            MiniNavIcon(
              icon = Icons.Rounded.ZoomOut,
              contentDescription = "Alejar gráfico",
              onClick = {
                visibleCount = (visibleCount * 1.28f).toInt().coerceAtMost(candles.size.coerceAtLeast(20))
                priceZoomScale = (priceZoomScale / 1.15f).coerceAtLeast(0.35f)
              },
            )
          }
        }

        HorizontalDivider(color = marketColors.divider, thickness = 1.dp)

        // TradingView Left Drawing Rail + Multi-Pane Modifiable Chart Canvas
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        ) {
          TradingViewDrawingRail(
            activeTool = activeDrawingTool,
            settings = drawingSettings,
            drawingCount = drawings.size,
            hasSelectedDrawing = selectedDrawing != null,
            hasActiveRuler = activeRuler != null,
            openFlyout = openFlyout,
            compact = false,
            onSelectTool = { tool ->
              openFlyout = null
              onSelectDrawingTool(tool)
            },
            onOpenFlyout = { group, bounds ->
              if (openFlyout == group) {
                openFlyout = null
              } else {
                flyoutAnchorBounds = bounds
                openFlyout = group
              }
            },
            onToggleMagnet = onToggleMagnetMode,
            onToggleStayInDrawingMode = onToggleStayInDrawingMode,
            onToggleLocked = onToggleDrawingsLocked,
            onToggleHidden = onToggleDrawingsHidden,
            onDeleteSelected = onDeleteSelectedDrawing,
            onClearAll = onClearDrawings,
          )

          Box(
            modifier = Modifier
              .width(1.dp)
              .fillMaxHeight()
              .background(marketColors.divider),
          )

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .testTag("coin_chart_canvas_container"),
            contentAlignment = Alignment.Center,
          ) {
            when {
              isLoading && candles.isEmpty() -> {
                CircularProgressIndicator(color = marketColors.accentCyan)
              }

              errorMessage != null && candles.isEmpty() -> {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                  modifier = Modifier.padding(24.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = marketColors.textSecondary,
                    modifier = Modifier.size(40.dp),
                  )
                  Spacer(modifier = Modifier.height(10.dp))
                  Text(
                    text = stringResource(R.string.error_chart_title),
                    color = marketColors.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  Button(
                    onClick = onRefreshChart,
                    colors = ButtonDefaults.buttonColors(
                      containerColor = marketColors.accentCyan,
                      contentColor = marketColors.headerBackground,
                    ),
                  ) {
                    Text(
                      text = stringResource(R.string.retry),
                      fontFamily = InterFontFamily,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }

              else -> {
                MultiPaneTradingChart(
                  candles = candles,
                  computedIndicators = computedIndicators,
                  timeframe = timeframe,
                  chartStyle = chartStyle,
                  visibleCount = visibleCount,
                  panOffsetFromEnd = panOffsetFromEnd,
                  priceZoomScale = priceZoomScale,
                  pricePanFraction = pricePanFraction,
                  inspectedGlobalIndex = inspectedGlobalIndex,
                  activeDrawingTool = activeDrawingTool,
                  drawingSettings = drawingSettings,
                  drawings = drawings,
                  selectedDrawingId = selectedDrawingId,
                  activeRuler = activeRuler,
                  onVisibleCountChange = { next ->
                    visibleCount = next.coerceIn(5, candles.size.coerceAtLeast(20))
                  },
                  onPanOffsetChange = { next ->
                    val minOffset = -(visibleCount - 3).coerceAtLeast(12)
                    val maxOffset = (candles.size - 5).coerceAtLeast(0)
                    panOffsetFromEnd = next.coerceIn(minOffset, maxOffset)
                  },
                  onPriceZoomChange = { next ->
                    priceZoomScale = next.coerceIn(0.35f, 15f)
                  },
                  onPricePanChange = { next ->
                    pricePanFraction = next.coerceIn(-2.5f, 2.5f)
                  },
                  onResetPriceView = {
                    priceZoomScale = 1f
                    pricePanFraction = 0f
                  },
                  onInspectIndexChange = { inspectedGlobalIndex = it },
                  onCreateDrawing = onCreateDrawing,
                  onUpdateDrawing = onUpdateDrawing,
                  onSelectDrawing = onSelectDrawing,
                  onRequestTextAnnotation = { anchor -> pendingTextAnchor = anchor },
                  onUpdateRuler = onUpdateRuler,
                  onMoveIndicator = onMoveIndicator,
                  onChangePlacement = onChangeIndicatorPlacement,
                  onRequestMountIntoPane = { targetPanePrimary ->
                    paneToMountInto = targetPanePrimary
                  },
                  onUnmountPane = { configs ->
                    configs.forEach { onUnmountIndicator(it.id) }
                  },
                  onEditIndicator = { editingIndicator = it },
                  onOpenPaneSettings = { configs ->
                    if (configs.size == 1) {
                      editingIndicator = configs.first()
                    } else if (configs.isNotEmpty()) {
                      paneSettingsChoices = configs
                    }
                  },
                  onRemoveIndicator = onRemoveIndicator,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }

            if (selectedDrawing != null && !drawingSettings.drawingsHidden) {
              SelectedDrawingFloatingBar(
                drawing = selectedDrawing,
                onUpdateDrawing = onUpdateDrawing,
                onEditText = { editingTextDrawing = selectedDrawing },
                onDelete = onDeleteSelectedDrawing,
                onDeselect = { onSelectDrawing(null) },
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .padding(start = 6.dp, end = 6.dp, bottom = 24.dp),
              )
            }
          }
        }
      }

      val activeFlyout = openFlyout
      if (activeFlyout != null) {
        TradingViewFlyoutOverlay(
          group = activeFlyout,
          anchorBoundsInWindow = flyoutAnchorBounds,
          rootBoundsInWindow = rootBoundsInWindow,
          activeTool = activeDrawingTool,
          drawingCount = drawings.size,
          hasSelectedDrawing = selectedDrawing != null,
          onSelectTool = onSelectDrawingTool,
          onDeleteSelected = onDeleteSelectedDrawing,
          onUndo = onUndoDrawing,
          onClearAll = onClearDrawings,
          onDismiss = { openFlyout = null },
        )
      }
    }
  }

  val textAnchor = pendingTextAnchor
  val textEditTarget = editingTextDrawing
  if (textAnchor != null || textEditTarget != null) {
    ChartTextAnnotationDialog(
      initialText = textEditTarget?.text.orEmpty(),
      onConfirm = { text ->
        if (textEditTarget != null) {
          onUpdateDrawing(textEditTarget.copy(text = text))
        } else if (textAnchor != null) {
          onCreateDrawing(
            ChartDrawing(
              id = UUID.randomUUID().toString().take(8),
              tool = DrawingTool.TEXT,
              start = textAnchor,
              end = textAnchor,
              colorHex = 0xFF2CC5D3,
              text = text,
            ),
          )
        }
        pendingTextAnchor = null
        editingTextDrawing = null
      },
      onDismiss = {
        pendingTextAnchor = null
        editingTextDrawing = null
      },
    )
  }

  ChartModalsHost(
    timeframe = timeframe,
    allIndicators = allIndicators,
    emaSlots = emaSlots,
    quickTimeframes = quickTimeframes,
    customTimeframes = customTimeframes,
    showIndicatorsSheet = showIndicatorsSheet,
    showTimeframesSheet = showTimeframesSheet,
    editingIndicator = editingIndicator,
    paneToMountInto = paneToMountInto,
    paneSettingsChoices = paneSettingsChoices,
    onDismissIndicatorsSheet = { showIndicatorsSheet = false },
    onDismissTimeframesSheet = { showTimeframesSheet = false },
    onEditIndicator = { editingIndicator = it },
    onDismissPaneMount = { paneToMountInto = null },
    onDismissPaneSettings = { paneSettingsChoices = emptyList() },
    onSelectTimeframe = onSelectTimeframe,
    onAddIndicator = onAddIndicator,
    onAddAoAdxCombined = onAddAoAdxCombined,
    onAddEmaSlot = onAddEmaSlot,
    onUpdateEmaSlotPeriod = onUpdateEmaSlotPeriod,
    onUpdateEmaSlotColor = onUpdateEmaSlotColor,
    onRemoveEmaSlot = onRemoveEmaSlot,
    onClearAllAddedIndicators = onClearAllAddedIndicators,
    onUpdateIndicator = onUpdateIndicator,
    onRemoveIndicator = onRemoveIndicator,
    onToggleIndicatorVisibility = onToggleIndicatorVisibility,
    onChangeIndicatorPlacement = onChangeIndicatorPlacement,
    onMountIndicatorOn = onMountIndicatorOn,
    onUnmountIndicator = onUnmountIndicator,
    onMoveIndicator = onMoveIndicator,
    onAddCustomTimeframe = onAddCustomTimeframe,
    onRemoveCustomTimeframe = onRemoveCustomTimeframe,
    onToggleQuickTimeframe = onToggleQuickTimeframe,
  )
}

@Composable
internal fun ChartModalsHost(
  timeframe: ChartTimeframe,
  allIndicators: List<IndicatorConfig>,
  emaSlots: List<EmaSlotConfig> = emptyList(),
  quickTimeframes: List<ChartTimeframe>,
  customTimeframes: List<ChartTimeframe>,
  showIndicatorsSheet: Boolean,
  showTimeframesSheet: Boolean,
  editingIndicator: IndicatorConfig?,
  paneToMountInto: IndicatorConfig?,
  paneSettingsChoices: List<IndicatorConfig>,
  onDismissIndicatorsSheet: () -> Unit,
  onDismissTimeframesSheet: () -> Unit,
  onEditIndicator: (IndicatorConfig?) -> Unit,
  onDismissPaneMount: () -> Unit,
  onDismissPaneSettings: () -> Unit,
  onSelectTimeframe: (ChartTimeframe) -> Unit,
  onAddIndicator: (IndicatorType) -> IndicatorConfig,
  onAddAoAdxCombined: () -> Unit,
  onAddEmaSlot: () -> Unit = {},
  onUpdateEmaSlotPeriod: (String, Int) -> Unit = { _, _ -> },
  onUpdateEmaSlotColor: (String, Long) -> Unit = { _, _ -> },
  onRemoveEmaSlot: (String) -> Unit = {},
  onClearAllAddedIndicators: () -> Unit = {},
  onUpdateIndicator: (IndicatorConfig) -> Unit,
  onRemoveIndicator: (String) -> Unit,
  onToggleIndicatorVisibility: (String) -> Unit,
  onChangeIndicatorPlacement: (String, IndicatorPlacement) -> Unit,
  onMountIndicatorOn: (String, String) -> Unit,
  onUnmountIndicator: (String) -> Unit,
  onMoveIndicator: (String, Int) -> Unit,
  onAddCustomTimeframe: (Int, TimeframeUnit) -> ChartTimeframe,
  onRemoveCustomTimeframe: (ChartTimeframe) -> Unit,
  onToggleQuickTimeframe: (ChartTimeframe) -> Unit,
) {
  if (showIndicatorsSheet) {
    IndicatorsManagerSheet(
      activeIndicators = allIndicators,
      emaSlots = emaSlots,
      onAddEmaSlot = onAddEmaSlot,
      onUpdateEmaSlotPeriod = onUpdateEmaSlotPeriod,
      onUpdateEmaSlotColor = onUpdateEmaSlotColor,
      onRemoveEmaSlot = onRemoveEmaSlot,
      onClearAllAddedIndicators = onClearAllAddedIndicators,
      onAddIndicator = { type ->
        if (type == IndicatorType.EMA) {
          onAddEmaSlot()
        } else {
          val created = onAddIndicator(type)
          onEditIndicator(created)
        }
      },
      onAddAoAdxCombined = onAddAoAdxCombined,
      onToggleVisibility = onToggleIndicatorVisibility,
      onChangePlacement = onChangeIndicatorPlacement,
      onMountIndicatorOn = onMountIndicatorOn,
      onUnmountIndicator = onUnmountIndicator,
      onMoveIndicator = onMoveIndicator,
      onEditIndicator = { onEditIndicator(it) },
      onRemoveIndicator = onRemoveIndicator,
      onDismiss = onDismissIndicatorsSheet,
    )
  }

  if (showTimeframesSheet) {
    TimeframeCustomizerSheet(
      currentTimeframe = timeframe,
      quickTimeframes = quickTimeframes,
      customTimeframes = customTimeframes,
      onSelectTimeframeNow = onSelectTimeframe,
      onAddCustomTimeframe = onAddCustomTimeframe,
      onRemoveCustomTimeframe = onRemoveCustomTimeframe,
      onToggleQuickTimeframe = onToggleQuickTimeframe,
      onDismiss = onDismissTimeframesSheet,
    )
  }

  if (paneSettingsChoices.isNotEmpty()) {
    PaneIndicatorChooserDialog(
      indicatorsInPane = paneSettingsChoices,
      onSelectIndicator = { chosen ->
        onDismissPaneSettings()
        onEditIndicator(chosen)
      },
      onDismiss = onDismissPaneSettings,
    )
  }

  paneToMountInto?.let { targetPane ->
    val candidates = allIndicators.filter {
      it.id != targetPane.id &&
        !(it.placement == targetPane.placement && it.paneGroup == targetPane.paneGroup)
    }
    MountIndicatorDialog(
      sourceIndicator = targetPane,
      candidates = candidates,
      titleText = "Montar indicador encima de ${targetPane.titleLabel()}:",
      onSelectTarget = { chosen ->
        onMountIndicatorOn(chosen.id, targetPane.id)
        onDismissPaneMount()
      },
      onDismiss = onDismissPaneMount,
    )
  }

  editingIndicator?.let { config ->
    val liveConfig = allIndicators.firstOrNull { it.id == config.id } ?: config
    EditIndicatorDialog(
      config = liveConfig,
      otherIndicators = allIndicators.filter { it.id != liveConfig.id },
      onSave = { updated ->
        onUpdateIndicator(updated)
        onEditIndicator(null)
      },
      onMountOn = { targetId ->
        onMountIndicatorOn(liveConfig.id, targetId)
        onEditIndicator(null)
      },
      onRemove = {
        onRemoveIndicator(liveConfig.id)
        onEditIndicator(null)
      },
      onDismiss = { onEditIndicator(null) },
    )
  }
}


@Composable
internal fun OhlcItem(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color,
) {
  val marketColors = LocalMarketColors.current
  Row(
    horizontalArrangement = Arrangement.spacedBy(2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "$label:",
      color = marketColors.textMuted,
      fontFamily = RobotoMonoFontFamily,
      fontSize = 10.sp,
    )
    Text(
      text = value,
      color = valueColor,
      fontFamily = RobotoMonoFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 10.sp,
    )
  }
}

@Composable
internal fun ChartToolbarIconButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  val borderColor = if (selected) marketColors.accentCyan else marketColors.border
  val bgColor = if (selected) marketColors.accentCyanTint else marketColors.tabSurface
  val tint = if (selected) marketColors.accentCyan else marketColors.textSecondary

  Box(
    modifier = modifier
      .size(30.dp)
      .clip(CircleShape)
      .background(bgColor)
      .border(1.dp, borderColor, CircleShape)
      .clickable { onClick() },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = Modifier.size(16.dp),
    )
  }
}

@Composable
internal fun MiniNavIcon(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  Box(
    modifier = Modifier
      .size(24.dp)
      .clip(RoundedCornerShape(3.dp))
      .background(marketColors.tabSurface)
      .clickable { onClick() },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = marketColors.textSecondary,
      modifier = Modifier.size(15.dp),
    )
  }
}
