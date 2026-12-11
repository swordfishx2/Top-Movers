package com.example.ui.chart

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Addchart
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LastPage
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.model.ChartAnchorPoint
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
import com.example.data.model.TradingViewDrawingSettings
import com.example.data.model.VolumeFilterMode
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
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandscapeTradingScreen(
  uiState: MarketScreenerUiState,
  rightPaneWidth: Dp,
  onSelectCoin: (MarketCoin) -> Unit,
  onLongPressCoin: (MarketCoin) -> Unit = {},
  onToggleFavorite: (String) -> Unit,
  onSelectRankingMode: (RankingMode) -> Unit,
  onSelectVolumeFilter: (VolumeFilterMode) -> Unit,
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
  onCreateDrawing: (String, ChartDrawing) -> Unit,
  onUpdateDrawing: (String, ChartDrawing) -> Unit,
  onSelectDrawing: (String, String?) -> Unit,
  onDeleteSelectedDrawing: (String) -> Unit,
  onToggleMagnetMode: () -> Unit,
  onToggleStayInDrawingMode: () -> Unit,
  onToggleDrawingsLocked: () -> Unit,
  onToggleDrawingsHidden: () -> Unit,
  onUpdateRuler: (String, ChartDrawing?) -> Unit,
  onUndoDrawing: (String) -> Unit,
  onClearDrawings: (String) -> Unit,
  onTogglePortrait: () -> Unit,
  onSelectMultiChartLayout: (Int) -> Unit = {},
  onSelectMultiChartPage: (Int) -> Unit = {},
  onSelectMultiChartSlotTimeframe: (Int, ChartTimeframe) -> Unit = { _, _ -> },
  onSelectMultiChartStyle: (ChartStyle) -> Unit = {},
  onToggleMultiChartKoncorde: () -> Unit = {},
  onToggleMultiChartCipherB: () -> Unit = {},
  onToggleMultiChartBbwp: () -> Unit = {},
  onClearAllMultiChartAddedIndicators: () -> Unit = {},
  onRefreshMultiChart: () -> Unit = {},
) {
  val marketColors = LocalMarketColors.current
  val chart = uiState.activeChart
  val activeMulti = uiState.activeMultiChart
  val isFourTimeframeMode = activeMulti != null
  val activePaneCount = activeMulti?.paneCount ?: 1
  val activeCoin = activeMulti?.coin ?: chart?.coin

  var isWatchlistVisible by rememberSaveable { mutableStateOf(true) }

  var inspectedGlobalIndex by remember(chart?.coin?.symbol, chart?.timeframe) {
    mutableStateOf<Int?>(null)
  }
  var visibleCount by remember(chart?.coin?.symbol, chart?.timeframe) { mutableIntStateOf(72) }
  var panOffsetFromEnd by remember(chart?.coin?.symbol, chart?.timeframe) { mutableIntStateOf(0) }
  var priceZoomScale by remember(chart?.coin?.symbol, chart?.timeframe) { mutableFloatStateOf(1f) }
  var pricePanFraction by remember(chart?.coin?.symbol, chart?.timeframe) { mutableFloatStateOf(0f) }

  var showIndicatorsSheet by remember { mutableStateOf(false) }
  var showMultiIndicatorsSheet by remember { mutableStateOf(false) }
  var showTimeframesSheet by remember { mutableStateOf(false) }
  var editingIndicator by remember { mutableStateOf<IndicatorConfig?>(null) }
  var paneToMountInto by remember { mutableStateOf<IndicatorConfig?>(null) }
  var paneSettingsChoices by remember { mutableStateOf<List<IndicatorConfig>>(emptyList()) }

  var windowMenuExpanded by remember { mutableStateOf(false) }
  var layoutMenuExpanded by remember { mutableStateOf(false) }
  var rootBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
  var anchorBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
  var layoutAnchorBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
  var rootSize by remember { mutableStateOf(IntSize.Zero) }

  var openFlyout by remember { mutableStateOf<RailFlyoutGroup?>(null) }
  var flyoutAnchorBounds by remember { mutableStateOf(Rect.Zero) }
  var pendingTextAnchor by remember { mutableStateOf<ChartAnchorPoint?>(null) }
  var editingTextDrawing by remember { mutableStateOf<ChartDrawing?>(null) }

  val selectedDrawing = remember(chart?.drawings, chart?.selectedDrawingId) {
    chart?.drawings?.firstOrNull { it.id == chart.selectedDrawingId }
  }

  if (isFourTimeframeMode) {
    BackHandler { onSelectMultiChartLayout(1) }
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
        .onGloballyPositioned { coords ->
          rootBoundsInWindow = coords.boundsInWindow()
          rootSize = coords.size
        }
        .testTag("landscape_split_screen"),
    ) {
      Row(modifier = Modifier.fillMaxSize()) {
        // 1. Far-Left Vertical Drawing Toolbar (Single-chart mode; collapses in 4T mode for extra chart space)
        AnimatedVisibility(
          visible = !isFourTimeframeMode,
          enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
          exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(),
        ) {
          Row(modifier = Modifier.fillMaxHeight()) {
            TradingViewDrawingRail(
              activeTool = chart?.activeDrawingTool ?: DrawingTool.PAN,
              settings = chart?.drawingSettings ?: TradingViewDrawingSettings(),
              drawingCount = chart?.drawings?.size ?: 0,
              hasSelectedDrawing = selectedDrawing != null,
              hasActiveRuler = chart?.activeRuler != null,
              openFlyout = openFlyout,
              compact = true,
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
              onDeleteSelected = { chart?.let { onDeleteSelectedDrawing(it.coin.symbol) } },
              onClearAll = { chart?.let { onClearDrawings(it.coin.symbol) } },
            )

            Box(
              modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(marketColors.divider),
            )
          }
        }

        // 2. Center Chart Workspace (Header Strip + Single Chart OR 4-Timeframe Grid)
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(marketColors.background),
        ) {
          val multiExtraIndicatorsCount = if (activeMulti != null) {
            (if (activeMulti.showKoncorde) 1 else 0) +
              (if (activeMulti.showCipherB) 1 else 0) +
              (if (activeMulti.showBbwp) 1 else 0) +
              activeMulti.emaSlots.size
          } else {
            0
          }
          val indicatorCountForHeader = if (isFourTimeframeMode) {
            multiExtraIndicatorsCount
          } else {
            uiState.indicators.count { it.visible } + uiState.emaSlots.size
          }
          val activeChartStyle = activeMulti?.chartStyle ?: chart?.chartStyle ?: ChartStyle.CANDLES

          // Top compact symbol + OHLCV + quick chart controls (including 1T/2T/3T/4T & Hide/Show Coins)
          LandscapeChartTopBar(
            chart = chart,
            activeCoin = activeCoin,
            activePaneCount = activePaneCount,
            isWatchlistVisible = isWatchlistVisible,
            activeChartStyle = activeChartStyle,
            inspectedGlobalIndex = inspectedGlobalIndex,
            activeIndicatorCount = indicatorCountForHeader,
            isStarred = activeCoin?.symbol in uiState.favoriteSymbols,
            lastUpdatedTime = uiState.lastUpdatedTime,
            onOpenLayoutMenu = {
              windowMenuExpanded = false
              layoutMenuExpanded = !layoutMenuExpanded
            },
            onLayoutAnchorBounds = { bounds -> layoutAnchorBoundsInWindow = bounds },
            onToggleWatchlist = {
              isWatchlistVisible = !isWatchlistVisible
              if (!isWatchlistVisible) windowMenuExpanded = false
            },
            onOpenIndicators = {
              if (isFourTimeframeMode) {
                showMultiIndicatorsSheet = true
              } else {
                showIndicatorsSheet = true
              }
            },
            onToggleFavorite = { activeCoin?.let { onToggleFavorite(it.symbol) } },
            onSelectChartStyle = { style ->
              if (isFourTimeframeMode) {
                onSelectMultiChartStyle(style)
              } else {
                onSelectChartStyle(style)
              }
            },
            onRefreshChart = {
              if (isFourTimeframeMode) {
                onRefreshMultiChart()
              } else {
                onRefreshChart()
              }
            },
            onTogglePortrait = onTogglePortrait,
          )

          HorizontalDivider(color = marketColors.divider, thickness = 1.dp)

          if (activeMulti != null) {
            MultiChartGridWorkspace(
              multiChart = activeMulti,
              customTimeframes = uiState.customTimeframes,
              onSelectPage = onSelectMultiChartPage,
              onSelectSlotTimeframe = onSelectMultiChartSlotTimeframe,
              onAddCustomTimeframe = onAddCustomTimeframe,
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("landscape_multi_chart_workspace"),
            )
          } else {
            // Single Chart Canvas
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
                  drawingSettings = chart.drawingSettings,
                  drawings = chart.drawings,
                  selectedDrawingId = chart.selectedDrawingId,
                  activeRuler = chart.activeRuler,
                  onVisibleCountChange = { next ->
                    visibleCount = next.coerceIn(5, chart.candles.size.coerceAtLeast(20))
                  },
                  onPanOffsetChange = { next ->
                    val minOffset = -(visibleCount - 3).coerceAtLeast(12)
                    val maxOffset = (chart.candles.size - 5).coerceAtLeast(0)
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
                  onCreateDrawing = { drawing -> onCreateDrawing(chart.coin.symbol, drawing) },
                  onUpdateDrawing = { drawing -> onUpdateDrawing(chart.coin.symbol, drawing) },
                  onSelectDrawing = { drawingId -> onSelectDrawing(chart.coin.symbol, drawingId) },
                  onRequestTextAnnotation = { anchor -> pendingTextAnchor = anchor },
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

            if (chart != null && selectedDrawing != null && !chart.drawingSettings.drawingsHidden) {
              SelectedDrawingFloatingBar(
                drawing = selectedDrawing,
                onUpdateDrawing = { updated -> onUpdateDrawing(chart.coin.symbol, updated) },
                onEditText = { editingTextDrawing = selectedDrawing },
                onDelete = { onDeleteSelectedDrawing(chart.coin.symbol) },
                onDeselect = { onSelectDrawing(chart.coin.symbol, null) },
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .padding(start = 6.dp, end = 6.dp, bottom = 24.dp),
              )
            }
          }

            HorizontalDivider(color = marketColors.divider, thickness = 1.dp)

            // Bottom Bar: Timeframes + Customizer on Left | Auto on Right
            LandscapeChartBottomBar(
              quickTimeframes = uiState.quickTimeframes,
              currentTimeframe = chart?.timeframe ?: ChartTimeframe.M15,
              onSelectTimeframe = onSelectTimeframe,
              onOpenTimeframesSheet = { showTimeframesSheet = true },
              onAutoReset = {
                priceZoomScale = 1f
                pricePanFraction = 0f
                panOffsetFromEnd = 0
              },
            )
          }
        }

        // 3. Right Watchlist / Screener Panel (collapsible via Hide/Show Coins button)
        AnimatedVisibility(
          visible = isWatchlistVisible,
          enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
          exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut(),
        ) {
          Row(modifier = Modifier.fillMaxHeight()) {
            Box(
              modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(marketColors.divider),
            )

            Column(
              modifier = Modifier
                .width(rightPaneWidth)
                .fillMaxHeight()
                .background(marketColors.background)
                .testTag("landscape_watchlist_panel"),
            ) {
          CompactLandscapeScreenerHeader(
            rankingMode = uiState.rankingMode,
            volumeFilter = uiState.volumeFilter,
            isRefreshing = uiState.isRefreshing,
            favoritesOnly = uiState.favoritesOnly,
            onSelectRankingMode = onSelectRankingMode,
            onSelectVolumeFilter = onSelectVolumeFilter,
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
                val activeSymbol = activeCoin?.symbol ?: uiState.selectedSymbol
                key(
                  uiState.rankingMode,
                  uiState.volumeFilter,
                  uiState.sortColumn,
                  uiState.changeSortMode,
                  uiState.favoritesOnly,
                  uiState.changeWindow,
                ) {
                  val listState = rememberLazyListState()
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
                        onRowLongClick = { onLongPressCoin(coin) },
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
      // In-window anchored 1T / 2T / 3T / 4T layout selector overlay (no PopupWindow)
      if (layoutMenuExpanded) {
        BackHandler { layoutMenuExpanded = false }
        val density = LocalDensity.current
        val menuWidthDp = 186.dp
        val menuWidthPx = with(density) { menuWidthDp.roundToPx() }
        val marginPx = with(density) { 6.dp.roundToPx() }
        val gapPx = with(density) { 4.dp.roundToPx() }
        val rawX = (layoutAnchorBoundsInWindow.left - rootBoundsInWindow.left).roundToInt()
        val maxX = (rootSize.width - menuWidthPx - marginPx).coerceAtLeast(marginPx)
        val menuX = rawX.coerceIn(marginPx, maxX)
        val menuY = (layoutAnchorBoundsInWindow.bottom - rootBoundsInWindow.top + gapPx)
          .roundToInt()
          .coerceAtLeast(0)

        Box(
          modifier = Modifier
            .fillMaxSize()
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { layoutMenuExpanded = false },
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = marketColors.headerBackground,
            shadowElevation = 10.dp,
            modifier = Modifier
              .offset { IntOffset(menuX, menuY) }
              .width(menuWidthDp)
              .border(1.dp, marketColors.border, RoundedCornerShape(10.dp))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {},
          ) {
            Column(modifier = Modifier.padding(vertical = 5.dp)) {
              Text(
                text = "DIVISIÓN DE GRÁFICOS",
                color = marketColors.textMuted,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.6.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
              )
              val options = listOf(
                1 to "1 temporalidad",
                2 to "2 temporalidades",
                3 to "3 temporalidades",
                4 to "4 temporalidades",
              )
              options.forEach { (count, label) ->
                val selected = activePaneCount == count
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .background(if (selected) marketColors.accentCyanTint else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable {
                      layoutMenuExpanded = false
                      onSelectMultiChartLayout(count)
                    }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("landscape_layout_option_${count}t"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                  ) {
                    LayoutSchematicMiniIcon(
                      paneCount = count,
                      tint = if (selected) marketColors.accentCyan else marketColors.textSecondary,
                    )
                    Text(
                      text = label,
                      color = if (selected) marketColors.accentCyan else marketColors.textPrimary,
                      fontFamily = InterFontFamily,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      fontSize = 12.5.sp,
                    )
                  }
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = marketColors.accentCyan,
                      modifier = Modifier.size(15.dp),
                    )
                  }
                }
              }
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
          activeTool = chart?.activeDrawingTool ?: DrawingTool.PAN,
          drawingCount = chart?.drawings?.size ?: 0,
          hasSelectedDrawing = selectedDrawing != null,
          onSelectTool = onSelectDrawingTool,
          onDeleteSelected = { chart?.let { onDeleteSelectedDrawing(it.coin.symbol) } },
          onUndo = { chart?.let { onUndoDrawing(it.coin.symbol) } },
          onClearAll = { chart?.let { onClearDrawings(it.coin.symbol) } },
          onDismiss = { openFlyout = null },
        )
      }
    }
  }

  val textAnchor = pendingTextAnchor
  val textEditTarget = editingTextDrawing
  if (chart != null && (textAnchor != null || textEditTarget != null)) {
    ChartTextAnnotationDialog(
      initialText = textEditTarget?.text.orEmpty(),
      onConfirm = { text ->
        if (textEditTarget != null) {
          onUpdateDrawing(chart.coin.symbol, textEditTarget.copy(text = text))
        } else if (textAnchor != null) {
          onCreateDrawing(
            chart.coin.symbol,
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

  if (showMultiIndicatorsSheet && activeMulti != null) {
    MultiChartSpecialIndicatorsSheet(
      emaSlots = activeMulti.emaSlots,
      showKoncorde = activeMulti.showKoncorde,
      showCipherB = activeMulti.showCipherB,
      showBbwp = activeMulti.showBbwp,
      onAddEmaSlot = onAddEmaSlot,
      onUpdateEmaSlotPeriod = onUpdateEmaSlotPeriod,
      onUpdateEmaSlotColor = onUpdateEmaSlotColor,
      onRemoveEmaSlot = onRemoveEmaSlot,
      onClearAllAddedIndicators = onClearAllMultiChartAddedIndicators,
      onToggleKoncorde = onToggleMultiChartKoncorde,
      onToggleCipherB = onToggleMultiChartCipherB,
      onToggleBbwp = onToggleMultiChartBbwp,
      onDismiss = { showMultiIndicatorsSheet = false },
    )
  }

  if (chart != null && !isFourTimeframeMode) {
    ChartModalsHost(
      timeframe = chart.timeframe,
      allIndicators = uiState.indicators,
      emaSlots = uiState.emaSlots,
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
}

@Composable
private fun LandscapeChartTopBar(
  chart: CoinChartUiState?,
  activeCoin: MarketCoin?,
  activePaneCount: Int,
  isWatchlistVisible: Boolean,
  activeChartStyle: ChartStyle,
  inspectedGlobalIndex: Int?,
  activeIndicatorCount: Int,
  isStarred: Boolean,
  lastUpdatedTime: String,
  onOpenLayoutMenu: () -> Unit,
  onLayoutAnchorBounds: (Rect) -> Unit,
  onToggleWatchlist: () -> Unit,
  onOpenIndicators: () -> Unit,
  onToggleFavorite: () -> Unit,
  onSelectChartStyle: (ChartStyle) -> Unit,
  onRefreshChart: () -> Unit,
  onTogglePortrait: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  val isMultiMode = activePaneCount > 1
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
      if (lastUpdatedTime.isNotEmpty()) {
        Row(
          modifier = Modifier
            .clip(CircleShape)
            .background(marketColors.tabSurface)
            .border(1.dp, marketColors.border, CircleShape)
            .padding(horizontal = 7.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Box(
            modifier = Modifier
              .size(6.dp)
              .clip(CircleShape)
              .background(marketColors.gainPill),
          )
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = marketColors.accentCyan,
            modifier = Modifier.size(11.dp),
          )
          Text(
            text = lastUpdatedTime,
            color = marketColors.textPrimary,
            fontFamily = RobotoMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.5.sp,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.testTag("landscape_clock_text"),
          )
        }
      }

      if (activeCoin != null) {
        val changeColor = if (activeCoin.priceChangePercent >= 0.0) marketColors.gainPill else marketColors.lossPill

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
              append("${activeCoin.baseAsset}${activeCoin.quoteAsset}")
            }
            withStyle(
              SpanStyle(
                color = if (isMultiMode) marketColors.accentCyan else marketColors.textSecondary,
                fontFamily = InterFontFamily,
                fontWeight = if (isMultiMode) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.5.sp,
              ),
            ) {
              append(if (isMultiMode) " · ${activePaneCount}T" else " · ${chart?.timeframe?.displayLabel ?: "15m"}")
            }
          },
          maxLines = 1,
        )

        Text(
          text = "${activeCoin.formattedPrice} (${activeCoin.formattedChangePercent})",
          color = changeColor,
          fontFamily = RobotoMonoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 11.sp,
          maxLines = 1,
        )

        if (!isMultiMode && inspectedCandle != null) {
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
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      // Multi-timeframe layout selector button (1T / 2T / 3T / 4T)
      Row(
        modifier = Modifier
          .height(28.dp)
          .onGloballyPositioned { coords -> onLayoutAnchorBounds(coords.boundsInWindow()) }
          .clip(RoundedCornerShape(7.dp))
          .background(if (isMultiMode) marketColors.accentCyanTint else marketColors.tabSurface)
          .border(
            1.dp,
            if (isMultiMode) marketColors.accentCyan else marketColors.border,
            RoundedCornerShape(7.dp),
          )
          .clickable { onOpenLayoutMenu() }
          .padding(horizontal = 7.dp)
          .testTag("landscape_toggle_4t_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.GridView,
          contentDescription = "Elegir 1, 2, 3 o 4 temporalidades",
          tint = if (isMultiMode) marketColors.accentCyan else marketColors.textSecondary,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = if (isMultiMode) "${activePaneCount}T" else "4T",
          color = if (isMultiMode) marketColors.accentCyan else marketColors.textPrimary,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 11.sp,
          maxLines = 1,
        )
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowDown,
          contentDescription = null,
          tint = if (isMultiMode) marketColors.accentCyan else marketColors.textSecondary,
          modifier = Modifier.size(13.dp),
        )
      }

      // Indicators dropdown button
      Row(
        modifier = Modifier
          .height(28.dp)
          .clip(RoundedCornerShape(7.dp))
          .background(if (activeIndicatorCount > 0) marketColors.accentCyanTint else marketColors.tabSurface)
          .border(
            1.dp,
            if (activeIndicatorCount > 0) marketColors.accentCyan else marketColors.border,
            RoundedCornerShape(7.dp),
          )
          .clickable { onOpenIndicators() }
          .padding(horizontal = 7.dp)
          .testTag("open_indicators_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Addchart,
          contentDescription = "Indicadores",
          tint = if (activeIndicatorCount > 0) marketColors.accentCyan else marketColors.textSecondary,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = if (activeIndicatorCount > 0) "Ind. ($activeIndicatorCount)" else "Ind.",
          color = if (activeIndicatorCount > 0) marketColors.accentCyan else marketColors.textPrimary,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 11.sp,
          maxLines = 1,
        )
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowDown,
          contentDescription = null,
          tint = if (activeIndicatorCount > 0) marketColors.accentCyan else marketColors.textSecondary,
          modifier = Modifier.size(13.dp),
        )
      }

      // Single compact chart style toggle (Candles <-> Area)
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(marketColors.tabSurface)
          .border(1.dp, marketColors.border, CircleShape)
          .clickable {
            val next = if (activeChartStyle == ChartStyle.CANDLES) ChartStyle.AREA else ChartStyle.CANDLES
            onSelectChartStyle(next)
          }
          .testTag(if (activeChartStyle == ChartStyle.CANDLES) "chart_mode_candles" else "chart_mode_area"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (activeChartStyle == ChartStyle.CANDLES) {
            Icons.Rounded.CandlestickChart
          } else {
            Icons.Rounded.ShowChart
          },
          contentDescription = stringResource(
            if (activeChartStyle == ChartStyle.CANDLES) R.string.chart_mode_candles else R.string.chart_mode_area,
          ),
          tint = marketColors.accentCyan,
          modifier = Modifier.size(15.dp),
        )
      }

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
          .clickable { onTogglePortrait() }
          .testTag("rotate_to_portrait_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.ScreenRotation,
          contentDescription = stringResource(R.string.cd_rotate_portrait),
          tint = marketColors.accentCyan,
          modifier = Modifier.size(14.dp),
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

      // Hide / Show right coins watchlist button
      Row(
        modifier = Modifier
          .height(28.dp)
          .clip(RoundedCornerShape(7.dp))
          .background(if (!isWatchlistVisible) marketColors.accentCyanTint else marketColors.tabSurface)
          .border(
            1.dp,
            if (!isWatchlistVisible) marketColors.accentCyan else marketColors.border,
            RoundedCornerShape(7.dp),
          )
          .clickable { onToggleWatchlist() }
          .padding(horizontal = if (isWatchlistVisible) 6.dp else 8.dp)
          .testTag("landscape_toggle_watchlist_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = if (isWatchlistVisible) Icons.Rounded.LastPage else Icons.Rounded.FirstPage,
          contentDescription = if (isWatchlistVisible) "Esconder monedas" else "Mostrar monedas",
          tint = if (!isWatchlistVisible) marketColors.accentCyan else marketColors.textSecondary,
          modifier = Modifier.size(16.dp),
        )
        if (!isWatchlistVisible) {
          Text(
            text = "Monedas",
            color = marketColors.accentCyan,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun LandscapeChartBottomBar(
  quickTimeframes: List<ChartTimeframe>,
  currentTimeframe: ChartTimeframe,
  onSelectTimeframe: (ChartTimeframe) -> Unit,
  onOpenTimeframesSheet: () -> Unit,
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

    Box(
      modifier = Modifier
        .height(24.dp)
        .clip(RoundedCornerShape(5.dp))
        .background(marketColors.tabSurface)
        .border(1.dp, marketColors.border, RoundedCornerShape(5.dp))
        .clickable { onAutoReset() }
        .padding(horizontal = 8.dp)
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

@Composable
private fun LayoutSchematicMiniIcon(
  paneCount: Int,
  tint: androidx.compose.ui.graphics.Color,
) {
  val cellShape = RoundedCornerShape(1.5.dp)
  val borderColor = tint.copy(alpha = 0.9f)
  val fillColor = tint.copy(alpha = 0.22f)

  Box(
    modifier = Modifier.size(width = 18.dp, height = 14.dp),
    contentAlignment = Alignment.Center,
  ) {
    when (paneCount) {
      1 -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .clip(cellShape)
            .background(fillColor)
            .border(1.1.dp, borderColor, cellShape),
        )
      }

      2 -> {
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          repeat(2) {
            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(cellShape)
                .background(fillColor)
                .border(1.1.dp, borderColor, cellShape),
            )
          }
        }
      }

      3 -> {
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        ) {
          repeat(3) {
            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(cellShape)
                .background(fillColor)
                .border(1.dp, borderColor, cellShape),
            )
          }
        }
      }

      else -> {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(1.5.dp),
        ) {
          repeat(2) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
              horizontalArrangement = Arrangement.spacedBy(1.5.dp),
            ) {
              repeat(2) {
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(cellShape)
                    .background(fillColor)
                    .border(1.dp, borderColor, cellShape),
                )
              }
            }
          }
        }
      }
    }
  }
}
