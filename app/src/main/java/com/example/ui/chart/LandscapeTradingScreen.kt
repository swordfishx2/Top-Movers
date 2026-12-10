package com.example.ui.chart

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Addchart
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChangeWindow
import com.example.data.model.ChartDrawing
import com.example.data.model.ChartStyle
import com.example.data.model.ChartTimeframe
import com.example.data.model.DrawingTool
import com.example.data.model.IndicatorConfig
import com.example.data.model.IndicatorPlacement
import com.example.data.model.IndicatorType
import com.example.data.model.MarketCoin
import com.example.data.model.RankingMode
import com.example.data.model.SortColumn
import com.example.data.model.TimeframeUnit
import com.example.data.model.formatCompactVolume
import com.example.data.model.formatNumericPrice
import com.example.ui.screener.CoinChartUiState
import com.example.ui.screener.CoinTickerRow
import com.example.ui.screener.CompactLandscapeScreenerHeader
import com.example.ui.screener.MarketScreenerUiState
import com.example.ui.screener.SearchAndColumnHeaderBar
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.RobotoMonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandscapeTradingScreen(
  uiState: MarketScreenerUiState,
  rightPaneWidth: Dp,
  onSelectCoin: (MarketCoin) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onSelectRankingMode: (RankingMode) -> Unit,
  onToggleFavoritesFilter: () -> Unit,
  onRefreshScreener: () -> Unit,
  onToggleSearch: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSortColumnClick: (SortColumn) -> Unit,
  onSelectChangeWindow: (ChangeWindow) -> Unit,
  onSelectTimeframe: (ChartTimeframe) -> Unit,
  onSelectChartStyle: (ChartStyle) -> Unit,
  onRefreshChart: () -> Unit,
  onAddIndicator: (IndicatorType) -> IndicatorConfig,
  onAddAoAdxCombined: () -> Unit,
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
  onCreateDrawing: (String, ChartDrawing) -> Unit,
  onUpdateRuler: (String, ChartDrawing?) -> Unit,
  onUndoDrawing: (String) -> Unit,
  onClearDrawings: (String) -> Unit,
) {
  val marketColors = LocalMarketColors.current
  val listState = rememberLazyListState()
  val chart = uiState.activeChart

  var inspectedGlobalIndex by remember(chart?.coin?.symbol, chart?.timeframe) {
    mutableStateOf<Int?>(null)
  }
  var visibleCount by remember(chart?.coin?.symbol, chart?.timeframe) { mutableIntStateOf(72) }
  var panOffsetFromEnd by remember(chart?.coin?.symbol, chart?.timeframe) { mutableIntStateOf(0) }
  var priceZoomScale by remember(chart?.coin?.symbol, chart?.timeframe) { mutableFloatStateOf(1f) }
  var pricePanFraction by remember(chart?.coin?.symbol, chart?.timeframe) { mutableFloatStateOf(0f) }

  var showIndicatorsSheet by remember { mutableStateOf(false) }
  var showTimeframesSheet by remember { mutableStateOf(false) }
  var editingIndicator by remember { mutableStateOf<IndicatorConfig?>(null) }
  var paneToMountInto by remember { mutableStateOf<IndicatorConfig?>(null) }
  var paneSettingsChoices by remember { mutableStateOf<List<IndicatorConfig>>(emptyList()) }

  var windowMenuExpanded by remember { mutableStateOf(false) }
  var rootBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
  var anchorBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
  var rootSize by remember { mutableStateOf(IntSize.Zero) }

  Scaffold(
    containerColor = marketColors.background,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(marketColors.background)
        .padding(innerPadding)
        .onGloballyPositioned { coords ->
          rootBoundsInWindow = coords.boundsInWindow()
          rootSize = coords.size
        }
        .testTag("landscape_split_screen"),
    ) {
      Row(modifier = Modifier.fillMaxSize()) {
        // 1. Far-Left Vertical Drawing Toolbar (TradingView style)
        VerticalDrawingToolsRail(
          activeTool = chart?.activeDrawingTool ?: DrawingTool.PAN,
          drawingCount = chart?.drawings?.size ?: 0,
          hasActiveRuler = chart?.activeRuler != null,
          onSelectTool = onSelectDrawingTool,
          onUndo = { chart?.let { onUndoDrawing(it.coin.symbol) } },
          onClear = { chart?.let { onClearDrawings(it.coin.symbol) } },
        )

        Box(
          modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(marketColors.divider),
        )

        // 2. Center Chart Workspace (Header Strip + MultiPaneTradingChart + Bottom Bar)
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(marketColors.background),
        ) {
          // Top compact symbol + OHLCV + quick chart controls
          LandscapeChartTopBar(
            chart = chart,
            inspectedGlobalIndex = inspectedGlobalIndex,
            activeIndicatorCount = uiState.indicators.count { it.visible },
            isStarred = chart?.coin?.symbol in uiState.favoriteSymbols,
            onOpenIndicators = { showIndicatorsSheet = true },
            onToggleFavorite = { chart?.let { onToggleFavorite(it.coin.symbol) } },
            onSelectChartStyle = onSelectChartStyle,
            onRefreshChart = onRefreshChart,
          )

          HorizontalDivider(color = marketColors.divider, thickness = 1.dp)

          // Chart Canvas
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .testTag("coin_chart_canvas_container"),
            contentAlignment = Alignment.Center,
          ) {
            when {
              chart == null || (chart.isLoading && chart.candles.isEmpty()) -> {
                CircularProgressIndicator(color = marketColors.accentCyan)
              }

              chart.errorMessage != null && chart.candles.isEmpty() -> {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                  modifier = Modifier.padding(16.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = marketColors.textSecondary,
                    modifier = Modifier.size(34.dp),
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = stringResource(R.string.error_chart_title),
                    color = marketColors.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                  )
                  Spacer(modifier = Modifier.height(10.dp))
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
                  candles = chart.candles,
                  computedIndicators = chart.computedIndicators,
                  timeframe = chart.timeframe,
                  chartStyle = chart.chartStyle,
                  visibleCount = visibleCount,
                  panOffsetFromEnd = panOffsetFromEnd,
                  priceZoomScale = priceZoomScale,
                  pricePanFraction = pricePanFraction,
                  inspectedGlobalIndex = inspectedGlobalIndex,
                  activeDrawingTool = chart.activeDrawingTool,
                  drawings = chart.drawings,
                  activeRuler = chart.activeRuler,
                  onVisibleCountChange = { next ->
                    visibleCount = next.coerceIn(5, chart.candles.size.coerceAtLeast(20))
                  },
                  onPanOffsetChange = { next ->
                    val maxOffset = (chart.candles.size - visibleCount).coerceAtLeast(0)
                    panOffsetFromEnd = next.coerceIn(0, maxOffset)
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
                  onCreateDrawing = { drawing -> onCreateDrawing(chart.coin.symbol, drawing) },
                  onUpdateRuler = { ruler -> onUpdateRuler(chart.coin.symbol, ruler) },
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
          }

          HorizontalDivider(color = marketColors.divider, thickness = 1.dp)

          // Bottom Bar: Timeframes + Customizer on Left | Nav/Zoom + Clock + Auto on Right
          LandscapeChartBottomBar(
            quickTimeframes = uiState.quickTimeframes,
            currentTimeframe = chart?.timeframe ?: ChartTimeframe.M15,
            lastUpdatedTime = uiState.lastUpdatedTime,
            onSelectTimeframe = onSelectTimeframe,
            onOpenTimeframesSheet = { showTimeframesSheet = true },
            onPanLeft = {
              val candleCount = chart?.candles?.size ?: 0
              val maxOffset = (candleCount - visibleCount).coerceAtLeast(0)
              panOffsetFromEnd = (panOffsetFromEnd + 12).coerceAtMost(maxOffset)
            },
            onPanRight = {
              panOffsetFromEnd = (panOffsetFromEnd - 12).coerceAtLeast(0)
            },
            onZoomIn = {
              visibleCount = (visibleCount * 0.78f).toInt().coerceAtLeast(5)
              priceZoomScale = (priceZoomScale * 1.15f).coerceAtMost(15f)
            },
            onZoomOut = {
              val maxVisible = (chart?.candles?.size ?: 20).coerceAtLeast(20)
              visibleCount = (visibleCount * 1.28f).toInt().coerceAtMost(maxVisible)
              priceZoomScale = (priceZoomScale / 1.15f).coerceAtLeast(0.35f)
            },
            onAutoReset = {
              priceZoomScale = 1f
              pricePanFraction = 0f
              panOffsetFromEnd = 0
            },
          )
        }

        Box(
          modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(marketColors.divider),
        )

        // 3. Right Watchlist / Screener Panel
        Column(
          modifier = Modifier
            .width(rightPaneWidth)
            .fillMaxHeight()
            .background(marketColors.background)
            .testTag("landscape_watchlist_panel"),
        ) {
          CompactLandscapeScreenerHeader(
            rankingMode = uiState.rankingMode,
            isRefreshing = uiState.isRefreshing,
            favoritesOnly = uiState.favoritesOnly,
            onSelectRankingMode = onSelectRankingMode,
            onToggleFavoritesOnly = onToggleFavoritesFilter,
            onRefreshClick = onRefreshScreener,
          )

          SearchAndColumnHeaderBar(
            searchExpanded = uiState.searchExpanded,
            searchQuery = uiState.searchQuery,
            sortColumn = uiState.sortColumn,
            changeSortMode = uiState.changeSortMode,
            changeWindow = uiState.changeWindow,
            pairAscending = uiState.pairAscending,
            volumeDescending = uiState.volumeDescending,
            onToggleSearch = onToggleSearch,
            onSearchQueryChange = onSearchQueryChange,
            onSortColumnClick = onSortColumnClick,
            onOpenChangeWindowMenu = { windowMenuExpanded = !windowMenuExpanded },
            onChangeWindowAnchorBounds = { bounds -> anchorBoundsInWindow = bounds },
            compact = true,
          )

          PullToRefreshBox(
            isRefreshing = uiState.isRefreshing && !uiState.isInitialLoading,
            onRefresh = onRefreshScreener,
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
          ) {
            when {
              uiState.isInitialLoading -> {
                Box(
                  modifier = Modifier.fillMaxSize(),
                  contentAlignment = Alignment.Center,
                ) {
                  CircularProgressIndicator(
                    color = marketColors.accentCyan,
                    modifier = Modifier.size(28.dp),
                  )
                }
              }

              uiState.errorMessage != null && uiState.visibleCoins.isEmpty() -> {
                LandscapeWatchlistEmptyState(
                  icon = Icons.Rounded.CloudOff,
                  title = stringResource(R.string.error_load_title),
                  showRetry = true,
                  onRetry = onRefreshScreener,
                )
              }

              uiState.visibleCoins.isEmpty() -> {
                LandscapeWatchlistEmptyState(
                  icon = if (uiState.favoritesOnly) Icons.Outlined.StarBorder else Icons.Rounded.SearchOff,
                  title = stringResource(
                    if (uiState.favoritesOnly) R.string.empty_favorites_title else R.string.empty_search_title,
                  ),
                  showRetry = false,
                  onRetry = {},
                )
              }

              else -> {
                val activeSymbol = chart?.coin?.symbol ?: uiState.selectedSymbol
                LazyColumn(
                  state = listState,
                  modifier = Modifier
                    .fillMaxSize()
                    .testTag("market_ticker_list"),
                ) {
                  items(
                    items = uiState.visibleCoins,
                    key = { it.symbol },
                    contentType = { "coin_row" },
                  ) { coin ->
                    CoinTickerRow(
                      coin = coin,
                      isStarred = coin.symbol in uiState.favoriteSymbols,
                      isSelected = activeSymbol == coin.symbol,
                      onRowClick = { onSelectCoin(coin) },
                      onStarClick = { onToggleFavorite(coin.symbol) },
                      compact = true,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // In-window anchored 1H / 4H / 24H menu overlay (no PopupWindow)
      if (windowMenuExpanded) {
        BackHandler { windowMenuExpanded = false }
        val density = LocalDensity.current
        val menuWidthDp = 104.dp
        val menuWidthPx = with(density) { menuWidthDp.roundToPx() }
        val marginPx = with(density) { 6.dp.roundToPx() }
        val gapPx = with(density) { 4.dp.roundToPx() }
        val rawX = (anchorBoundsInWindow.left - rootBoundsInWindow.left).roundToInt()
        val maxX = (rootSize.width - menuWidthPx - marginPx).coerceAtLeast(marginPx)
        val menuX = rawX.coerceIn(marginPx, maxX)
        val menuY = (anchorBoundsInWindow.bottom - rootBoundsInWindow.top + gapPx)
          .roundToInt()
          .coerceAtLeast(0)

        Box(
          modifier = Modifier
            .fillMaxSize()
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { windowMenuExpanded = false },
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = marketColors.headerBackground,
            shadowElevation = 8.dp,
            modifier = Modifier
              .offset { IntOffset(menuX, menuY) }
              .width(menuWidthDp)
              .border(1.dp, marketColors.border, RoundedCornerShape(8.dp))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {},
          ) {
            Column(modifier = Modifier.padding(vertical = 3.dp)) {
              ChangeWindow.entries.forEach { window ->
                val selected = window == uiState.changeWindow
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      windowMenuExpanded = false
                      onSelectChangeWindow(window)
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("change_window_option_${window.label.lowercase()}"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = window.label,
                    color = if (selected) marketColors.accentCyan else marketColors.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                  )
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = marketColors.accentCyan,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (chart != null) {
    ChartModalsHost(
      timeframe = chart.timeframe,
      allIndicators = uiState.indicators,
      quickTimeframes = uiState.quickTimeframes,
      customTimeframes = uiState.customTimeframes,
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
}

@Composable
private fun VerticalDrawingToolsRail(
  activeTool: DrawingTool,
  drawingCount: Int,
  hasActiveRuler: Boolean,
  onSelectTool: (DrawingTool) -> Unit,
  onUndo: () -> Unit,
  onClear: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  Column(
    modifier = Modifier
      .width(42.dp)
      .fillMaxHeight()
      .background(marketColors.headerBackground)
      .verticalScroll(rememberScrollState())
      .padding(vertical = 5.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    DrawingTool.entries.forEach { tool ->
      val selected = tool == activeTool
      val bgColor = if (selected) marketColors.accentCyanTint else marketColors.tabSurface
      val borderColor = if (selected) marketColors.accentCyan else marketColors.border.copy(alpha = 0.55f)
      val tint = if (selected) marketColors.accentCyan else marketColors.textSecondary

      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(RoundedCornerShape(7.dp))
          .background(bgColor)
          .border(1.dp, borderColor, RoundedCornerShape(7.dp))
          .clickable { onSelectTool(tool) }
          .testTag("tool_${tool.name.lowercase()}"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = drawingToolIcon(tool),
          contentDescription = tool.labelEs,
          tint = tint,
          modifier = Modifier.size(16.dp),
        )
      }
    }

    if (drawingCount > 0 || hasActiveRuler) {
      HorizontalDivider(
        color = marketColors.divider,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
      )

      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(RoundedCornerShape(7.dp))
          .background(marketColors.tabSurface)
          .border(1.dp, marketColors.border, RoundedCornerShape(7.dp))
          .clickable { onUndo() }
          .testTag("drawing_undo_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.Undo,
          contentDescription = "Deshacer trazo",
          tint = marketColors.textPrimary,
          modifier = Modifier.size(16.dp),
        )
      }

      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(RoundedCornerShape(7.dp))
          .background(marketColors.lossPill.copy(alpha = 0.16f))
          .border(1.dp, marketColors.lossPill.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
          .clickable { onClear() }
          .testTag("drawing_clear_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteSweep,
          contentDescription = "Limpiar trazos",
          tint = marketColors.lossPill,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun LandscapeChartTopBar(
  chart: CoinChartUiState?,
  inspectedGlobalIndex: Int?,
  activeIndicatorCount: Int,
  isStarred: Boolean,
  onOpenIndicators: () -> Unit,
  onToggleFavorite: () -> Unit,
  onSelectChartStyle: (ChartStyle) -> Unit,
  onRefreshChart: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  val inspectedCandle = remember(chart?.candles, inspectedGlobalIndex) {
    val candles = chart?.candles.orEmpty()
    val idx = inspectedGlobalIndex
    if (idx != null && idx in candles.indices) candles[idx] else candles.lastOrNull()
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(marketColors.headerBackground)
      .padding(horizontal = 8.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .horizontalScroll(rememberScrollState()),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (chart != null) {
        val coin = chart.coin
        val changeColor = if (coin.priceChangePercent >= 0.0) marketColors.gainPill else marketColors.lossPill

        Text(
          text = buildAnnotatedString {
            withStyle(
              SpanStyle(
                color = marketColors.textPrimary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
              ),
            ) {
              append("${coin.baseAsset}${coin.quoteAsset}")
            }
            withStyle(
              SpanStyle(
                color = marketColors.textSecondary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
              ),
            ) {
              append(" · ${chart.timeframe.displayLabel} · Bitunix")
            }
          },
          maxLines = 1,
        )

        Text(
          text = "${coin.formattedPrice} (${coin.formattedChangePercent})",
          color = changeColor,
          fontFamily = RobotoMonoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 11.sp,
          maxLines = 1,
        )

        if (inspectedCandle != null) {
          val candleColor = if (inspectedCandle.isBullish) marketColors.gainPill else marketColors.lossPill
          OhlcItem(stringResource(R.string.ohlc_open), formatNumericPrice(inspectedCandle.open), candleColor)
          OhlcItem(stringResource(R.string.ohlc_high), formatNumericPrice(inspectedCandle.high), candleColor)
          OhlcItem(stringResource(R.string.ohlc_low), formatNumericPrice(inspectedCandle.low), candleColor)
          OhlcItem(stringResource(R.string.ohlc_close), formatNumericPrice(inspectedCandle.close), candleColor)
          OhlcItem(stringResource(R.string.ohlc_vol), formatCompactVolume(inspectedCandle.volume), marketColors.accentCyan)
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
          .clip(CircleShape)
          .background(marketColors.accentCyanTint)
          .border(1.dp, marketColors.accentCyan, CircleShape)
          .clickable { onOpenIndicators() }
          .padding(horizontal = 8.dp, vertical = 4.dp)
          .testTag("open_indicators_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Addchart,
          contentDescription = null,
          tint = marketColors.accentCyan,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = "$activeIndicatorCount",
          color = marketColors.accentCyan,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 11.sp,
        )
      }

      ChartToolbarIconButton(
        icon = Icons.Rounded.CandlestickChart,
        contentDescription = stringResource(R.string.chart_mode_candles),
        selected = chart?.chartStyle == ChartStyle.CANDLES,
        onClick = { onSelectChartStyle(ChartStyle.CANDLES) },
        modifier = Modifier.testTag("chart_mode_candles"),
      )

      ChartToolbarIconButton(
        icon = Icons.Rounded.ShowChart,
        contentDescription = stringResource(R.string.chart_mode_area),
        selected = chart?.chartStyle == ChartStyle.AREA,
        onClick = { onSelectChartStyle(ChartStyle.AREA) },
        modifier = Modifier.testTag("chart_mode_area"),
      )

      Box(
        modifier = Modifier
          .size(28.dp)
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
          modifier = Modifier.size(15.dp),
        )
      }

      Box(
        modifier = Modifier
          .size(28.dp)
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
          modifier = Modifier.size(15.dp),
        )
      }
    }
  }
}

@Composable
private fun LandscapeChartBottomBar(
  quickTimeframes: List<ChartTimeframe>,
  currentTimeframe: ChartTimeframe,
  lastUpdatedTime: String,
  onSelectTimeframe: (ChartTimeframe) -> Unit,
  onOpenTimeframesSheet: () -> Unit,
  onPanLeft: () -> Unit,
  onPanRight: () -> Unit,
  onZoomIn: () -> Unit,
  onZoomOut: () -> Unit,
  onAutoReset: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  val displayedTimeframes = remember(quickTimeframes, currentTimeframe) {
    (quickTimeframes + currentTimeframe)
      .distinctBy { it.apiValue }
      .sortedWith(compareBy<ChartTimeframe> { it.secondsPerCandle }.thenBy { it.apiValue })
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(marketColors.headerBackground)
      .padding(horizontal = 6.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      displayedTimeframes.forEach { tf ->
        val isSelected = tf == currentTimeframe
        val borderColor = if (isSelected) marketColors.accentCyan else marketColors.border.copy(alpha = 0.6f)
        val bgColor = if (isSelected) marketColors.accentCyanTint else marketColors.tabSurface
        val textColor = if (isSelected) marketColors.accentCyan else marketColors.textSecondary

        Box(
          modifier = Modifier
            .height(24.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(5.dp))
            .clickable { onSelectTimeframe(tf) }
            .padding(horizontal = 8.dp)
            .testTag("timeframe_tab_${tf.apiValue}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = tf.displayLabel,
            color = textColor,
            fontFamily = InterFontFamily,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp,
            maxLines = 1,
          )
        }
      }

      Box(
        modifier = Modifier
          .size(24.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(marketColors.tabSurface)
          .border(1.dp, marketColors.border, RoundedCornerShape(5.dp))
          .clickable { onOpenTimeframesSheet() }
          .testTag("customize_timeframes_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Tune,
          contentDescription = stringResource(R.string.timeframes_sheet_title),
          tint = marketColors.textSecondary,
          modifier = Modifier.size(14.dp),
        )
      }
    }

    Spacer(modifier = Modifier.width(6.dp))

    Box(
      modifier = Modifier
        .width(1.dp)
        .height(16.dp)
        .background(marketColors.divider),
    )

    Spacer(modifier = Modifier.width(6.dp))

    Row(
      horizontalArrangement = Arrangement.spacedBy(3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      MiniNavIcon(
        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
        contentDescription = "Mover atrás",
        onClick = onPanLeft,
      )
      MiniNavIcon(
        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = "Mover adelante",
        onClick = onPanRight,
      )
      MiniNavIcon(
        icon = Icons.Rounded.ZoomIn,
        contentDescription = "Acercar gráfico",
        onClick = onZoomIn,
      )
      MiniNavIcon(
        icon = Icons.Rounded.ZoomOut,
        contentDescription = "Alejar gráfico",
        onClick = onZoomOut,
      )

      if (lastUpdatedTime.isNotEmpty()) {
        Text(
          text = lastUpdatedTime,
          color = marketColors.textSecondary,
          fontFamily = RobotoMonoFontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = 10.5.sp,
          maxLines = 1,
          style = TextStyle(fontFeatureSettings = "tnum"),
          modifier = Modifier
            .padding(horizontal = 4.dp)
            .testTag("landscape_clock_text"),
        )
      }

      Box(
        modifier = Modifier
          .height(24.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(marketColors.tabSurface)
          .border(1.dp, marketColors.border, RoundedCornerShape(5.dp))
          .clickable { onAutoReset() }
          .padding(horizontal = 7.dp)
          .testTag("landscape_chart_auto_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "auto",
          color = marketColors.accentCyan,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 10.5.sp,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun LandscapeWatchlistEmptyState(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  showRetry: Boolean,
  onRetry: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = marketColors.textSecondary,
      modifier = Modifier.size(30.dp),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = title,
      color = marketColors.textPrimary,
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 13.sp,
      textAlign = TextAlign.Center,
    )
    if (showRetry) {
      Spacer(modifier = Modifier.height(10.dp))
      Button(
        onClick = onRetry,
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
}
