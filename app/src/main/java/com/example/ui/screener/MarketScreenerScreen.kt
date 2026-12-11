package com.example.ui.screener

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ChangeWindow
import com.example.ui.chart.CoinChartScreen
import com.example.ui.chart.LandscapeTradingScreen
import com.example.ui.chart.MultiTimeframeChartScreen
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketScreenerScreen(
  viewModel: MarketScreenerViewModel,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val marketColors = LocalMarketColors.current
  val activity = LocalContext.current.findActivity()

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(marketColors.background),
  ) {
    val hasValidBounds = maxWidth > 0.dp && maxHeight > 0.dp
    val isLandscape = hasValidBounds && maxWidth > maxHeight
    val rightPaneWidth = (maxWidth * 0.31f).coerceIn(248.dp, 330.dp)

    LaunchedEffect(hasValidBounds, isLandscape) {
      if (hasValidBounds) {
        viewModel.onOrientationChanged(isLandscape)
      }
    }

    LaunchedEffect(
      isLandscape,
      uiState.visibleCoins.isNotEmpty(),
      uiState.activeChart == null,
      uiState.activeMultiChart == null,
    ) {
      if (isLandscape &&
        uiState.activeMultiChart == null &&
        uiState.activeChart == null &&
        uiState.visibleCoins.isNotEmpty()
      ) {
        val targetCoin = uiState.visibleCoins.firstOrNull { it.symbol == uiState.selectedSymbol }
          ?: uiState.visibleCoins.firstOrNull()
        if (targetCoin != null) {
          viewModel.openCoinChart(targetCoin)
        }
      }
    }

    val activeMulti = uiState.activeMultiChart
    if (isLandscape) {
      LandscapeTradingScreen(
        uiState = uiState,
        rightPaneWidth = rightPaneWidth,
        onSelectCoin = { coin ->
          viewModel.openCoinChart(coin)
          if (uiState.activeMultiChart != null) {
            viewModel.openMultiChart(coin, keepActivePage = true)
          }
        },
        onLongPressCoin = { coin ->
          viewModel.openCoinChart(coin)
          viewModel.openMultiChart(coin)
        },
        onToggleFavorite = viewModel::toggleFavorite,
        onSelectRankingMode = viewModel::selectRankingMode,
        onSelectVolumeFilter = viewModel::selectVolumeFilter,
        onToggleFavoritesFilter = viewModel::toggleFavoritesFilter,
        onRefreshScreener = viewModel::refreshNow,
        onToggleSearch = viewModel::toggleSearch,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onSortColumnClick = viewModel::onSortColumnClicked,
        onSelectChangeWindow = viewModel::selectChangeWindow,
        onSelectTimeframe = viewModel::selectChartTimeframe,
        onSelectChartStyle = viewModel::selectChartStyle,
        onRefreshChart = viewModel::refreshChart,
        onAddIndicator = viewModel::addIndicator,
        onAddAoAdxCombined = viewModel::addAoAdxCombinedPreset,
        onAddEmaSlot = viewModel::addEmaSlot,
        onUpdateEmaSlotPeriod = viewModel::updateEmaSlotPeriod,
        onUpdateEmaSlotColor = viewModel::updateEmaSlotColor,
        onRemoveEmaSlot = viewModel::removeEmaSlot,
        onClearAllAddedIndicators = viewModel::clearAllSingleChartAddedIndicators,
        onUpdateIndicator = viewModel::updateIndicator,
        onRemoveIndicator = viewModel::removeIndicator,
        onToggleIndicatorVisibility = viewModel::toggleIndicatorVisibility,
        onChangeIndicatorPlacement = viewModel::changeIndicatorPlacement,
        onMountIndicatorOn = viewModel::mountIndicatorOn,
        onUnmountIndicator = viewModel::unmountIndicator,
        onMoveIndicator = viewModel::moveIndicator,
        onAddCustomTimeframe = viewModel::addCustomTimeframe,
        onRemoveCustomTimeframe = viewModel::removeCustomTimeframe,
        onToggleQuickTimeframe = viewModel::toggleQuickTimeframe,
        onSelectDrawingTool = viewModel::selectDrawingTool,
        onCreateDrawing = viewModel::addDrawing,
        onUpdateDrawing = viewModel::updateDrawing,
        onSelectDrawing = viewModel::selectDrawing,
        onDeleteSelectedDrawing = viewModel::deleteSelectedDrawing,
        onToggleMagnetMode = viewModel::toggleMagnetMode,
        onToggleStayInDrawingMode = viewModel::toggleStayInDrawingMode,
        onToggleDrawingsLocked = viewModel::toggleDrawingsLocked,
        onToggleDrawingsHidden = viewModel::toggleDrawingsHidden,
        onUpdateRuler = viewModel::setActiveRuler,
        onUndoDrawing = viewModel::undoLastDrawing,
        onClearDrawings = viewModel::clearDrawings,
        onTogglePortrait = {
          activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        },
        onSelectMultiChartLayout = { count ->
          if (count <= 1) {
            viewModel.closeMultiChart()
          } else if (uiState.activeMultiChart != null) {
            viewModel.setMultiChartPaneCount(count)
          } else {
            val targetCoin = uiState.activeChart?.coin
              ?: uiState.visibleCoins.firstOrNull { it.symbol == uiState.selectedSymbol }
              ?: uiState.visibleCoins.firstOrNull()
            if (targetCoin != null) {
              viewModel.openMultiChart(targetCoin, paneCount = count)
            }
          }
        },
        onSelectMultiChartPage = viewModel::setMultiChartPage,
        onSelectMultiChartSlotTimeframe = viewModel::setMultiChartSlotTimeframe,
        onSelectMultiChartStyle = viewModel::selectMultiChartStyle,
        onToggleMultiChartKoncorde = viewModel::toggleMultiChartKoncorde,
        onToggleMultiChartCipherB = viewModel::toggleMultiChartCipherB,
        onToggleMultiChartBbwp = viewModel::toggleMultiChartBbwp,
        onClearAllMultiChartAddedIndicators = viewModel::clearAllMultiChartAddedIndicators,
        onRefreshMultiChart = viewModel::refreshMultiChart,
      )
      if (activeMulti == null &&
        (activity?.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE ||
          activity?.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
      ) {
        BackHandler {
          activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
      }
    } else if (activeMulti != null) {
      MultiTimeframeChartScreen(
        multiChart = activeMulti,
        customTimeframes = uiState.customTimeframes,
        isStarred = activeMulti.coin.symbol in uiState.favoriteSymbols,
        onBackClick = viewModel::closeMultiChart,
        onToggleFavorite = { viewModel.toggleFavorite(activeMulti.coin.symbol) },
        onSelectPage = viewModel::setMultiChartPage,
        onSelectSlotTimeframe = viewModel::setMultiChartSlotTimeframe,
        onAddCustomTimeframe = viewModel::addCustomTimeframe,
        onSelectChartStyle = viewModel::selectMultiChartStyle,
        onToggleKoncorde = viewModel::toggleMultiChartKoncorde,
        onToggleCipherB = viewModel::toggleMultiChartCipherB,
        onToggleBbwp = viewModel::toggleMultiChartBbwp,
        onAddEmaSlot = viewModel::addEmaSlot,
        onUpdateEmaSlotPeriod = viewModel::updateEmaSlotPeriod,
        onUpdateEmaSlotColor = viewModel::updateEmaSlotColor,
        onRemoveEmaSlot = viewModel::removeEmaSlot,
        onClearAllAddedIndicators = viewModel::clearAllMultiChartAddedIndicators,
        onRefresh = viewModel::refreshMultiChart,
      )
    } else {
      AnimatedContent(
        targetState = uiState.activeChart != null && !uiState.wasInLandscape,
        transitionSpec = {
          if (targetState) {
            (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (fadeOut())
          } else {
            (fadeIn()) togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
          }
        },
        label = "screener_chart_transition",
      ) { showingChart ->
        val chart = uiState.activeChart
        if (showingChart && chart != null) {
      CoinChartScreen(
        coin = chart.coin,
        candles = chart.candles,
        computedIndicators = chart.computedIndicators,
        allIndicators = uiState.indicators,
        emaSlots = uiState.emaSlots,
        quickTimeframes = uiState.quickTimeframes,
        customTimeframes = uiState.customTimeframes,
        timeframe = chart.timeframe,
        chartStyle = chart.chartStyle,
        activeDrawingTool = chart.activeDrawingTool,
        drawingSettings = chart.drawingSettings,
        drawings = chart.drawings,
        selectedDrawingId = chart.selectedDrawingId,
        activeRuler = chart.activeRuler,
        isStarred = chart.coin.symbol in uiState.favoriteSymbols,
        isLoading = chart.isLoading,
        errorMessage = chart.errorMessage,
        onBackClick = viewModel::closeCoinChart,
        onToggleFavorite = { viewModel.toggleFavorite(chart.coin.symbol) },
        onSelectTimeframe = viewModel::selectChartTimeframe,
        onSelectChartStyle = viewModel::selectChartStyle,
        onRefreshChart = viewModel::refreshChart,
        onAddIndicator = viewModel::addIndicator,
        onAddAoAdxCombined = viewModel::addAoAdxCombinedPreset,
        onAddEmaSlot = viewModel::addEmaSlot,
        onUpdateEmaSlotPeriod = viewModel::updateEmaSlotPeriod,
        onUpdateEmaSlotColor = viewModel::updateEmaSlotColor,
        onRemoveEmaSlot = viewModel::removeEmaSlot,
        onClearAllAddedIndicators = viewModel::clearAllSingleChartAddedIndicators,
        onUpdateIndicator = viewModel::updateIndicator,
        onRemoveIndicator = viewModel::removeIndicator,
        onToggleIndicatorVisibility = viewModel::toggleIndicatorVisibility,
        onChangeIndicatorPlacement = viewModel::changeIndicatorPlacement,
        onMountIndicatorOn = viewModel::mountIndicatorOn,
        onUnmountIndicator = viewModel::unmountIndicator,
        onMoveIndicator = viewModel::moveIndicator,
        onAddCustomTimeframe = viewModel::addCustomTimeframe,
        onRemoveCustomTimeframe = viewModel::removeCustomTimeframe,
        onToggleQuickTimeframe = viewModel::toggleQuickTimeframe,
        onSelectDrawingTool = viewModel::selectDrawingTool,
        onCreateDrawing = { drawing -> viewModel.addDrawing(chart.coin.symbol, drawing) },
        onUpdateDrawing = { drawing -> viewModel.updateDrawing(chart.coin.symbol, drawing) },
        onSelectDrawing = { drawingId -> viewModel.selectDrawing(chart.coin.symbol, drawingId) },
        onDeleteSelectedDrawing = { viewModel.deleteSelectedDrawing(chart.coin.symbol) },
        onToggleMagnetMode = viewModel::toggleMagnetMode,
        onToggleStayInDrawingMode = viewModel::toggleStayInDrawingMode,
        onToggleDrawingsLocked = viewModel::toggleDrawingsLocked,
        onToggleDrawingsHidden = viewModel::toggleDrawingsHidden,
        onUpdateRuler = { ruler -> viewModel.setActiveRuler(chart.coin.symbol, ruler) },
        onUndoDrawing = { viewModel.undoLastDrawing(chart.coin.symbol) },
        onClearDrawings = { viewModel.clearDrawings(chart.coin.symbol) },
        onRotateToLandscape = {
          activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        },
      )
    } else {
      Scaffold(
        containerColor = marketColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
      ) { innerPadding ->
        var windowMenuExpanded by remember { mutableStateOf(false) }
        var rootBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
        var anchorBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
        var rootSize by remember { mutableStateOf(IntSize.Zero) }

        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(marketColors.background)
            .padding(innerPadding)
            .onGloballyPositioned { coords ->
              rootBoundsInWindow = coords.boundsInWindow()
              rootSize = coords.size
            },
          contentAlignment = Alignment.TopCenter,
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .widthIn(max = 680.dp),
          ) {
            ScreenerTopMenuBar(
              rankingMode = uiState.rankingMode,
              volumeFilter = uiState.volumeFilter,
              isRefreshing = uiState.isRefreshing,
              favoritesOnly = uiState.favoritesOnly,
              lastUpdatedTime = uiState.lastUpdatedTime,
              onSelectRankingMode = viewModel::selectRankingMode,
              onSelectVolumeFilter = viewModel::selectVolumeFilter,
              onToggleFavoritesOnly = viewModel::toggleFavoritesFilter,
              onRefreshClick = viewModel::refreshNow,
              onRotateToLandscape = {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
              },
            )

            SearchAndColumnHeaderBar(
              searchExpanded = uiState.searchExpanded,
              searchQuery = uiState.searchQuery,
              sortColumn = uiState.sortColumn,
              changeSortMode = uiState.changeSortMode,
              changeWindow = uiState.changeWindow,
              pairAscending = uiState.pairAscending,
              volumeDescending = uiState.volumeDescending,
              onToggleSearch = viewModel::toggleSearch,
              onSearchQueryChange = viewModel::updateSearchQuery,
              onSortColumnClick = viewModel::onSortColumnClicked,
              onOpenChangeWindowMenu = { windowMenuExpanded = !windowMenuExpanded },
              onChangeWindowAnchorBounds = { bounds -> anchorBoundsInWindow = bounds },
            )

            PullToRefreshBox(
              isRefreshing = uiState.isRefreshing && !uiState.isInitialLoading,
              onRefresh = viewModel::refreshNow,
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
                    CircularProgressIndicator(color = marketColors.accentCyan)
                  }
                }

                uiState.errorMessage != null && uiState.visibleCoins.isEmpty() -> {
                  ScreenerEmptyOrErrorState(
                    icon = Icons.Rounded.CloudOff,
                    title = stringResource(R.string.error_load_title),
                    subtitle = uiState.errorMessage.orEmpty(),
                    showRetry = true,
                    onRetry = viewModel::refreshNow,
                  )
                }

                uiState.visibleCoins.isEmpty() -> {
                  ScreenerEmptyOrErrorState(
                    icon = if (uiState.favoritesOnly) Icons.Outlined.StarBorder else Icons.Rounded.SearchOff,
                    title = stringResource(
                      if (uiState.favoritesOnly) R.string.empty_favorites_title else R.string.empty_search_title,
                    ),
                    subtitle = stringResource(
                      if (uiState.favoritesOnly) R.string.empty_favorites_subtitle else R.string.empty_search_subtitle,
                    ),
                    showRetry = false,
                    onRetry = {},
                  )
                }

                else -> {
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
                          isSelected = uiState.selectedSymbol == coin.symbol,
                          onRowClick = { viewModel.openCoinChart(coin) },
                          onRowLongClick = { viewModel.openMultiChart(coin) },
                          onStarClick = { viewModel.toggleFavorite(coin.symbol) },
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          if (windowMenuExpanded) {
            BackHandler { windowMenuExpanded = false }
            val density = LocalDensity.current
            val menuWidthDp = 112.dp
            val menuWidthPx = with(density) { menuWidthDp.roundToPx() }
            val marginPx = with(density) { 8.dp.roundToPx() }
            val gapPx = with(density) { 6.dp.roundToPx() }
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
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                  ChangeWindow.entries.forEach { window ->
                    val selected = window == uiState.changeWindow
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                          windowMenuExpanded = false
                          viewModel.selectChangeWindow(window)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("change_window_option_${window.label.lowercase()}"),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = window.label,
                        color = if (selected) marketColors.accentCyan else marketColors.textPrimary,
                        fontFamily = InterFontFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 14.sp,
                      )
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
        }
      }
    }
  }
}
}
}

@Composable
private fun ScreenerEmptyOrErrorState(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  showRetry: Boolean,
  onRetry: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(32.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = marketColors.textSecondary,
      modifier = Modifier.size(44.dp),
    )
    Spacer(modifier = Modifier.height(12.dp))
    Text(
      text = title,
      color = marketColors.textPrimary,
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 16.sp,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = subtitle,
      color = marketColors.textSecondary,
      fontFamily = InterFontFamily,
      fontSize = 13.sp,
      textAlign = TextAlign.Center,
    )
    if (showRetry) {
      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = onRetry,
        colors = ButtonDefaults.buttonColors(
          containerColor = marketColors.accentCyan,
          contentColor = marketColors.headerBackground,
        ),
        modifier = Modifier.testTag("retry_button"),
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}
