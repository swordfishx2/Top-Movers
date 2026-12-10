package com.example.ui.screener

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChangeSortMode
import com.example.data.model.ChangeWindow
import com.example.data.model.ChartDrawing
import com.example.data.model.ChartStyle
import com.example.data.model.ChartTimeframe
import com.example.data.model.ComputedIndicator
import com.example.data.model.DrawingTool
import com.example.data.model.IndicatorConfig
import com.example.data.model.IndicatorPlacement
import com.example.data.model.IndicatorType
import com.example.data.model.KlineCandle
import com.example.data.model.MarketCoin
import com.example.data.model.RankingMode
import com.example.data.model.SortColumn
import com.example.data.model.TimeframeUnit
import com.example.data.model.VolumeFilterMode
import com.example.data.model.formatNumericPrice
import com.example.data.preferences.FavoritesRepository
import com.example.data.repository.MarketRepository
import com.example.domain.IndicatorCalculator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class CoinChartUiState(
  val coin: MarketCoin,
  val timeframe: ChartTimeframe = ChartTimeframe.M15,
  val chartStyle: ChartStyle = ChartStyle.CANDLES,
  val candles: List<KlineCandle> = emptyList(),
  val computedIndicators: List<ComputedIndicator> = emptyList(),
  val activeDrawingTool: DrawingTool = DrawingTool.PAN,
  val drawings: List<ChartDrawing> = emptyList(),
  val activeRuler: ChartDrawing? = null,
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
)

data class MarketScreenerUiState(
  val isInitialLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val errorMessage: String? = null,
  val visibleCoins: List<MarketCoin> = emptyList(),
  val rankingMode: RankingMode = RankingMode.GAINERS,
  val favoritesOnly: Boolean = false,
  val favoriteSymbols: Set<String> = emptySet(),
  val searchExpanded: Boolean = false,
  val searchQuery: String = "",
  val sortColumn: SortColumn = SortColumn.CHANGE,
  val changeSortMode: ChangeSortMode = ChangeSortMode.GAINERS_FIRST,
  val changeWindow: ChangeWindow = ChangeWindow.H24,
  val volumeFilter: VolumeFilterMode = VolumeFilterMode.ALL,
  val pairAscending: Boolean = true,
  val volumeDescending: Boolean = true,
  val selectedSymbol: String? = null,
  val lastUpdatedTime: String = "",
  val activeChart: CoinChartUiState? = null,
  val wasInLandscape: Boolean = false,
  val indicators: List<IndicatorConfig> = IndicatorConfig.defaultIndicators,
  val quickTimeframes: List<ChartTimeframe> = ChartTimeframe.defaultQuickAccess,
  val customTimeframes: List<ChartTimeframe> = emptyList(),
)

private data class ScreenerFilterState(
  val rankingMode: RankingMode = RankingMode.GAINERS,
  val favoritesOnly: Boolean = false,
  val searchExpanded: Boolean = false,
  val searchQuery: String = "",
  val sortColumn: SortColumn = SortColumn.CHANGE,
  val changeSortMode: ChangeSortMode = ChangeSortMode.GAINERS_FIRST,
  val changeWindow: ChangeWindow = ChangeWindow.H24,
  val volumeFilter: VolumeFilterMode = VolumeFilterMode.ALL,
  val pairAscending: Boolean = true,
  val volumeDescending: Boolean = true,
  val selectedSymbol: String? = null,
)

private data class MarketFeedState(
  val isInitialLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val errorMessage: String? = null,
  val allCoins: List<MarketCoin> = emptyList(),
  val lastUpdatedTime: String = "",
)

private data class ChartSessionState(
  val activeCoin: MarketCoin? = null,
  val timeframe: ChartTimeframe = ChartTimeframe.M15,
  val chartStyle: ChartStyle = ChartStyle.CANDLES,
  val candles: List<KlineCandle> = emptyList(),
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
)

private data class ChartDrawingSessionState(
  val activeTool: DrawingTool = DrawingTool.PAN,
  val drawingsBySymbol: Map<String, List<ChartDrawing>> = emptyMap(),
  val activeRulerBySymbol: Map<String, ChartDrawing?> = emptyMap(),
)

private data class UserPreferencesBundle(
  val favorites: Set<String>,
  val indicators: List<IndicatorConfig>,
  val quickTimeframes: List<ChartTimeframe>,
  val customTimeframes: List<ChartTimeframe>,
)

class MarketScreenerViewModel(
  private val marketRepository: MarketRepository,
  private val favoritesRepository: FavoritesRepository,
) : ViewModel() {

  private val feedState = MutableStateFlow(MarketFeedState())
  private val filterState = MutableStateFlow(ScreenerFilterState())
  private val chartState = MutableStateFlow(ChartSessionState())
  private val drawingState = MutableStateFlow(ChartDrawingSessionState())
  private val wasLandscapeState = MutableStateFlow(false)
  private var secondsStreamJob: Job? = null

  private val timeFormatter = SimpleDateFormat("h:mm:ss a", Locale.US)

  private val preferencesFlow = combine(
    favoritesRepository.favoriteSymbols,
    favoritesRepository.chartIndicators,
    favoritesRepository.quickAccessTimeframes,
    favoritesRepository.customTimeframes,
  ) { favorites, indicators, quickTimeframes, customTimeframes ->
    UserPreferencesBundle(
      favorites = favorites,
      indicators = indicators,
      quickTimeframes = quickTimeframes,
      customTimeframes = customTimeframes,
    )
  }

  private val chartAndDrawingFlow = combine(
    chartState,
    drawingState,
    wasLandscapeState,
  ) { chart, drawings, wasInLandscape ->
    Triple(chart, drawings, wasInLandscape)
  }

  val uiState: StateFlow<MarketScreenerUiState> = combine(
    feedState,
    filterState,
    preferencesFlow,
    chartAndDrawingFlow,
  ) { feed, filter, prefs, (chart, drawings, wasInLandscape) ->
    val visible = computeVisibleCoins(feed.allCoins, filter, prefs.favorites)
    val latestChartCoin = chart.activeCoin?.let { current ->
      feed.allCoins.firstOrNull { it.symbol == current.symbol } ?: current
    }
    val computed = if (latestChartCoin != null && chart.candles.isNotEmpty()) {
      IndicatorCalculator.computeAll(chart.candles, prefs.indicators)
    } else {
      emptyList()
    }

    MarketScreenerUiState(
      isInitialLoading = feed.isInitialLoading,
      isRefreshing = feed.isRefreshing,
      errorMessage = feed.errorMessage,
      visibleCoins = visible,
      rankingMode = filter.rankingMode,
      favoritesOnly = filter.favoritesOnly,
      favoriteSymbols = prefs.favorites,
      searchExpanded = filter.searchExpanded,
      searchQuery = filter.searchQuery,
      sortColumn = filter.sortColumn,
      changeSortMode = filter.changeSortMode,
      changeWindow = filter.changeWindow,
      volumeFilter = filter.volumeFilter,
      pairAscending = filter.pairAscending,
      volumeDescending = filter.volumeDescending,
      selectedSymbol = filter.selectedSymbol,
      lastUpdatedTime = feed.lastUpdatedTime,
      wasInLandscape = wasInLandscape,
      indicators = prefs.indicators,
      quickTimeframes = prefs.quickTimeframes,
      customTimeframes = prefs.customTimeframes,
      activeChart = latestChartCoin?.let { coin ->
        CoinChartUiState(
          coin = coin,
          timeframe = chart.timeframe,
          chartStyle = chart.chartStyle,
          candles = chart.candles,
          computedIndicators = computed,
          activeDrawingTool = drawings.activeTool,
          drawings = drawings.drawingsBySymbol[coin.symbol].orEmpty(),
          activeRuler = drawings.activeRulerBySymbol[coin.symbol],
          isLoading = chart.isLoading,
          errorMessage = chart.errorMessage,
        )
      },
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = MarketScreenerUiState(),
  )

  init {
    startLivePolling()
  }

  private fun startLivePolling() {
    viewModelScope.launch {
      val savedWindow = runCatching {
        favoritesRepository.selectedChangeWindow.first()
      }.getOrDefault(ChangeWindow.H24)
      filterState.update {
        it.copy(
          changeWindow = savedWindow,
          volumeFilter = VolumeFilterMode.ALL,
        )
      }

      loadMarketData(isManualRefresh = false)
      while (isActive) {
        delay(5_000L)
        loadMarketData(isManualRefresh = false)
        val chart = chartState.value
        val activeCoin = chart.activeCoin
        if (activeCoin != null && !chart.timeframe.isSeconds) {
          loadChartKlines(activeCoin.symbol, chart.timeframe, showLoading = false)
        }
      }
    }
  }

  fun refreshNow() {
    viewModelScope.launch {
      loadMarketData(isManualRefresh = true)
    }
  }

  private suspend fun loadMarketData(isManualRefresh: Boolean) {
    val activeWindow = filterState.value.changeWindow
    feedState.update { state ->
      state.copy(
        isRefreshing = isManualRefresh || !state.isInitialLoading,
        errorMessage = if (isManualRefresh) null else state.errorMessage,
      )
    }
    val result = marketRepository.fetchBitunixGainers(activeWindow)
    result
      .onSuccess { coins ->
        feedState.update {
          it.copy(
            isInitialLoading = false,
            isRefreshing = false,
            errorMessage = null,
            allCoins = coins,
            lastUpdatedTime = timeFormatter.format(Date()),
          )
        }
      }
      .onFailure { error ->
        feedState.update {
          it.copy(
            isInitialLoading = false,
            isRefreshing = false,
            errorMessage = if (it.allCoins.isEmpty()) {
              error.localizedMessage ?: "Error de red al consultar Bitunix"
            } else {
              null
            },
          )
        }
      }
  }

  fun openCoinChart(coin: MarketCoin) {
    filterState.update { it.copy(selectedSymbol = coin.symbol) }
    val timeframe = chartState.value.timeframe
    chartState.update {
      it.copy(
        activeCoin = coin,
        candles = if (it.activeCoin?.symbol == coin.symbol) it.candles else emptyList(),
        isLoading = true,
        errorMessage = null,
      )
    }
    viewModelScope.launch {
      loadChartKlines(coin.symbol, timeframe, showLoading = true)
    }
    restartSecondsLiveStream(coin.symbol, timeframe)
  }

  fun onOrientationChanged(isLandscape: Boolean) {
    if (isLandscape) {
      wasLandscapeState.value = true
    } else if (wasLandscapeState.value) {
      wasLandscapeState.value = false
      closeCoinChart()
    }
  }

  fun closeCoinChart() {
    secondsStreamJob?.cancel()
    secondsStreamJob = null
    chartState.update {
      it.copy(activeCoin = null, isLoading = false, errorMessage = null)
    }
  }

  fun selectChartTimeframe(timeframe: ChartTimeframe) {
    val activeCoin = chartState.value.activeCoin ?: return
    chartState.update {
      it.copy(
        timeframe = timeframe,
        candles = emptyList(),
        isLoading = true,
        errorMessage = null,
      )
    }
    viewModelScope.launch {
      loadChartKlines(activeCoin.symbol, timeframe, showLoading = true)
    }
    restartSecondsLiveStream(activeCoin.symbol, timeframe)
  }

  fun selectChartStyle(style: ChartStyle) {
    chartState.update { it.copy(chartStyle = style) }
  }

  fun refreshChart() {
    val current = chartState.value
    val activeCoin = current.activeCoin ?: return
    viewModelScope.launch {
      loadChartKlines(activeCoin.symbol, current.timeframe, showLoading = current.candles.isEmpty())
      loadMarketData(isManualRefresh = false)
    }
  }

  private fun restartSecondsLiveStream(symbol: String, timeframe: ChartTimeframe) {
    secondsStreamJob?.cancel()
    if (!timeframe.isSeconds) {
      secondsStreamJob = null
      return
    }
    secondsStreamJob = viewModelScope.launch {
      // Live Bitunix WebSocket trade ticks aggregated into seconds buckets
      launch {
        marketRepository.observeBitunixLiveTrades(symbol).collect { tick ->
          applyLiveTickToChart(symbol, timeframe, tick.price, tick.volume, tick.timestampMillis)
        }
      }
      // 1-second Bitunix ticker fallback so even quieter contracts keep forming seconds candles
      while (isActive) {
        delay(1_000L)
        marketRepository.fetchSingleBitunixTicker(symbol).onSuccess { latestCoin ->
          if (latestCoin != null) {
            applyLiveTickToChart(
              symbol = symbol,
              timeframe = timeframe,
              price = latestCoin.lastPrice,
              volume = 0.0,
              timestampMillis = System.currentTimeMillis(),
            )
            feedState.update { feed ->
              val updated = feed.allCoins.map { if (it.symbol == symbol) latestCoin else it }
              feed.copy(allCoins = updated, lastUpdatedTime = timeFormatter.format(Date()))
            }
          }
        }
      }
    }
  }

  private fun applyLiveTickToChart(
    symbol: String,
    timeframe: ChartTimeframe,
    price: Double,
    volume: Double,
    timestampMillis: Long,
  ) {
    if (price <= 0.0) return
    chartState.update { state ->
      if (state.activeCoin?.symbol != symbol || state.timeframe != timeframe) return@update state
      val bucketMs = timeframe.secondsPerCandle * 1000L
      val bucketStart = (timestampMillis / bucketMs) * bucketMs
      val currentCandles = state.candles.toMutableList()
      if (currentCandles.isEmpty()) {
        currentCandles.add(
          KlineCandle(
            openTimeMillis = bucketStart,
            open = price,
            high = price,
            low = price,
            close = price,
            volume = volume,
            closeTimeMillis = bucketStart + bucketMs - 1L,
          ),
        )
      } else {
        val last = currentCandles.last()
        if (bucketStart <= last.openTimeMillis) {
          currentCandles[currentCandles.lastIndex] = last.copy(
            high = maxOf(last.high, price),
            low = minOf(last.low, price),
            close = price,
            volume = last.volume + volume,
          )
        } else {
          currentCandles.add(
            KlineCandle(
              openTimeMillis = bucketStart,
              open = last.close,
              high = maxOf(last.close, price),
              low = minOf(last.close, price),
              close = price,
              volume = volume,
              closeTimeMillis = bucketStart + bucketMs - 1L,
            ),
          )
          if (currentCandles.size > 250) {
            currentCandles.removeAt(0)
          }
        }
      }
      val updatedCoin = state.activeCoin.copy(
        lastPrice = price,
        rawLastPrice = formatNumericPrice(price).replace(" ", ""),
      )
      state.copy(
        activeCoin = updatedCoin,
        candles = currentCandles,
        isLoading = false,
      )
    }
  }

  private suspend fun loadChartKlines(
    symbol: String,
    timeframe: ChartTimeframe,
    showLoading: Boolean,
  ) {
    if (showLoading) {
      chartState.update { it.copy(isLoading = true, errorMessage = null) }
    }
    val result = marketRepository.fetchKlines(symbol = symbol, timeframe = timeframe)
    val current = chartState.value
    if (current.activeCoin?.symbol != symbol || current.timeframe != timeframe) return

    result
      .onSuccess { candles ->
        chartState.update {
          it.copy(
            candles = candles,
            isLoading = false,
            errorMessage = null,
          )
        }
      }
      .onFailure { error ->
        chartState.update {
          it.copy(
            isLoading = false,
            errorMessage = if (it.candles.isEmpty()) {
              error.localizedMessage ?: "Error al cargar velas"
            } else {
              null
            },
          )
        }
      }
  }

  // --- Indicator Customization (Unlimited TradingView Indicators + Free Positioning) ---

  fun addIndicator(type: IndicatorType): IndicatorConfig {
    val current = uiState.value.indicators
    val newConfig = IndicatorConfig(
      id = "${type.name.lowercase(Locale.US)}_${UUID.randomUUID().toString().take(8)}",
      type = type,
      placement = type.defaultPlacement,
      visible = true,
      colorHex = type.defaultColorHex,
      param1 = type.defaultParam1,
      param2 = type.defaultParam2,
      param3 = type.defaultParam3,
    )
    viewModelScope.launch {
      favoritesRepository.saveIndicators(current + newConfig)
    }
    return newConfig
  }

  fun addAoAdxCombinedPreset() {
    val current = uiState.value.indicators
    val groupId = "ao_adx_${UUID.randomUUID().toString().take(6)}"
    val aoConfig = IndicatorConfig(
      id = "ao_${UUID.randomUUID().toString().take(8)}",
      type = IndicatorType.AO,
      placement = IndicatorPlacement.BOTTOM_PANE,
      visible = true,
      colorHex = IndicatorType.AO.defaultColorHex,
      param1 = IndicatorType.AO.defaultParam1,
      param2 = IndicatorType.AO.defaultParam2,
      paneGroup = groupId,
    )
    val adxConfig = IndicatorConfig(
      id = "adx_${UUID.randomUUID().toString().take(8)}",
      type = IndicatorType.ADX,
      placement = IndicatorPlacement.BOTTOM_PANE,
      visible = true,
      colorHex = IndicatorType.ADX.defaultColorHex,
      param1 = IndicatorType.ADX.defaultParam1,
      param2 = IndicatorType.ADX.defaultParam2,
      paneGroup = groupId,
    )
    viewModelScope.launch {
      favoritesRepository.saveIndicators(current + aoConfig + adxConfig)
    }
  }

  fun updateIndicator(updated: IndicatorConfig) {
    val current = uiState.value.indicators
    val next = current.map { if (it.id == updated.id) updated else it }
    viewModelScope.launch {
      favoritesRepository.saveIndicators(next)
    }
  }

  fun removeIndicator(id: String) {
    val current = uiState.value.indicators
    viewModelScope.launch {
      favoritesRepository.saveIndicators(current.filterNot { it.id == id })
    }
  }

  fun toggleIndicatorVisibility(id: String) {
    val current = uiState.value.indicators
    val next = current.map { if (it.id == id) it.copy(visible = !it.visible) else it }
    viewModelScope.launch {
      favoritesRepository.saveIndicators(next)
    }
  }

  fun changeIndicatorPlacement(id: String, placement: IndicatorPlacement) {
    val current = uiState.value.indicators
    val next = current.map {
      if (it.id == id) it.copy(placement = placement, paneGroup = id) else it
    }
    viewModelScope.launch {
      favoritesRepository.saveIndicators(next)
    }
  }

  fun mountIndicatorOn(sourceId: String, targetId: String) {
    if (sourceId == targetId) return
    val current = uiState.value.indicators
    val target = current.firstOrNull { it.id == targetId } ?: return
    val next = current.map { item ->
      if (item.id == sourceId) {
        item.copy(
          placement = target.placement,
          paneGroup = if (target.placement == IndicatorPlacement.OVERLAY) item.id else target.paneGroup,
        )
      } else {
        item
      }
    }
    viewModelScope.launch {
      favoritesRepository.saveIndicators(next)
    }
  }

  fun unmountIndicator(id: String) {
    val current = uiState.value.indicators
    val next = current.map { item ->
      if (item.id == id) {
        val nextPlacement = if (item.placement == IndicatorPlacement.OVERLAY) {
          IndicatorPlacement.BOTTOM_PANE
        } else {
          item.placement
        }
        item.copy(placement = nextPlacement, paneGroup = item.id)
      } else {
        item
      }
    }
    viewModelScope.launch {
      favoritesRepository.saveIndicators(next)
    }
  }

  fun moveIndicator(id: String, delta: Int) {
    val list = uiState.value.indicators.toMutableList()
    val index = list.indexOfFirst { it.id == id }
    if (index < 0) return
    val targetIndex = (index + delta).coerceIn(0, list.lastIndex)
    if (targetIndex == index) return
    val item = list.removeAt(index)
    list.add(targetIndex, item)
    viewModelScope.launch {
      favoritesRepository.saveIndicators(list)
    }
  }

  // --- Drawing Tools & Ruler ---

  fun selectDrawingTool(tool: DrawingTool) {
    drawingState.update { state ->
      val symbol = chartState.value.activeCoin?.symbol
      val nextRulers = if (tool != DrawingTool.RULER && symbol != null) {
        state.activeRulerBySymbol - symbol
      } else {
        state.activeRulerBySymbol
      }
      state.copy(activeTool = tool, activeRulerBySymbol = nextRulers)
    }
  }

  fun addDrawing(symbol: String, drawing: ChartDrawing) {
    drawingState.update { state ->
      val existing = state.drawingsBySymbol[symbol].orEmpty()
      state.copy(drawingsBySymbol = state.drawingsBySymbol + (symbol to (existing + drawing)))
    }
  }

  fun setActiveRuler(symbol: String, ruler: ChartDrawing?) {
    drawingState.update { state ->
      state.copy(activeRulerBySymbol = state.activeRulerBySymbol + (symbol to ruler))
    }
  }

  fun undoLastDrawing(symbol: String) {
    drawingState.update { state ->
      val existing = state.drawingsBySymbol[symbol].orEmpty()
      if (existing.isEmpty()) {
        state.copy(activeRulerBySymbol = state.activeRulerBySymbol - symbol)
      } else {
        state.copy(drawingsBySymbol = state.drawingsBySymbol + (symbol to existing.dropLast(1)))
      }
    }
  }

  fun clearDrawings(symbol: String) {
    drawingState.update { state ->
      state.copy(
        drawingsBySymbol = state.drawingsBySymbol - symbol,
        activeRulerBySymbol = state.activeRulerBySymbol - symbol,
      )
    }
  }

  // --- Quick-Access & Custom Timeframes Customization ---

  private fun List<ChartTimeframe>.sortedChronologically(): List<ChartTimeframe> {
    return distinctBy { it.apiValue }
      .sortedWith(compareBy<ChartTimeframe> { it.secondsPerCandle }.thenBy { it.apiValue })
  }

  fun addCustomTimeframe(amount: Int, unit: TimeframeUnit): ChartTimeframe {
    val created = ChartTimeframe.createCustom(amount, unit)
    val currentCustom = uiState.value.customTimeframes
    val currentQuick = uiState.value.quickTimeframes
    viewModelScope.launch {
      if (created !in ChartTimeframe.presets && currentCustom.none { it.apiValue == created.apiValue }) {
        favoritesRepository.saveCustomTimeframes((currentCustom + created).sortedChronologically())
      }
      if (currentQuick.none { it.apiValue == created.apiValue }) {
        favoritesRepository.saveQuickAccessTimeframes((currentQuick + created).sortedChronologically())
      }
    }
    return created
  }

  fun removeCustomTimeframe(timeframe: ChartTimeframe) {
    val nextCustom = uiState.value.customTimeframes
      .filterNot { it.apiValue == timeframe.apiValue }
      .sortedChronologically()
    val nextQuick = uiState.value.quickTimeframes
      .filterNot { it.apiValue == timeframe.apiValue }
      .sortedChronologically()
      .ifEmpty { listOf(ChartTimeframe.M15) }
    viewModelScope.launch {
      favoritesRepository.saveCustomTimeframes(nextCustom)
      favoritesRepository.saveQuickAccessTimeframes(nextQuick)
    }
    if (chartState.value.timeframe.apiValue == timeframe.apiValue) {
      selectChartTimeframe(nextQuick.first())
    }
  }

  fun toggleQuickTimeframe(timeframe: ChartTimeframe) {
    val current = uiState.value.quickTimeframes.toMutableList()
    val exists = current.any { it.apiValue == timeframe.apiValue }
    if (exists) {
      if (current.size > 1) {
        current.removeAll { it.apiValue == timeframe.apiValue }
      }
    } else {
      current.add(timeframe)
    }
    val sorted = current.sortedChronologically()
    viewModelScope.launch {
      favoritesRepository.saveQuickAccessTimeframes(sorted)
    }
  }

  fun selectRankingMode(mode: RankingMode) {
    filterState.update { state ->
      val nextChangeMode = when (mode) {
        RankingMode.GAINERS -> ChangeSortMode.GAINERS_FIRST
        RankingMode.LOSERS -> ChangeSortMode.LOSERS_FIRST
      }
      state.copy(
        rankingMode = mode,
        sortColumn = SortColumn.CHANGE,
        changeSortMode = nextChangeMode,
      )
    }
  }

  fun selectChangeWindow(window: ChangeWindow) {
    if (filterState.value.changeWindow == window) return
    filterState.update { it.copy(changeWindow = window) }
    viewModelScope.launch {
      favoritesRepository.saveChangeWindow(window)
      loadMarketData(isManualRefresh = true)
    }
  }

  fun selectVolumeFilter(mode: VolumeFilterMode) {
    val nextMode = if (filterState.value.volumeFilter == mode) VolumeFilterMode.ALL else mode
    filterState.update { it.copy(volumeFilter = nextMode) }
    viewModelScope.launch {
      favoritesRepository.saveVolumeFilter(nextMode)
    }
  }

  fun toggleFavoritesFilter() {
    filterState.update { state ->
      state.copy(favoritesOnly = !state.favoritesOnly)
    }
  }

  fun toggleSearch() {
    filterState.update { state ->
      val nextExpanded = !state.searchExpanded
      state.copy(
        searchExpanded = nextExpanded,
        searchQuery = if (nextExpanded) state.searchQuery else "",
      )
    }
  }

  fun updateSearchQuery(query: String) {
    filterState.update { it.copy(searchQuery = query) }
  }

  fun onSortColumnClicked(column: SortColumn) {
    filterState.update { state ->
      when (column) {
        SortColumn.PAIR -> {
          val nextAsc = if (state.sortColumn == SortColumn.PAIR) !state.pairAscending else true
          state.copy(sortColumn = SortColumn.PAIR, pairAscending = nextAsc)
        }
        SortColumn.VOLUME -> {
          val nextDesc = if (state.sortColumn == SortColumn.VOLUME) !state.volumeDescending else true
          state.copy(sortColumn = SortColumn.VOLUME, volumeDescending = nextDesc)
        }
        SortColumn.CHANGE -> {
          val nextMode = if (state.sortColumn == SortColumn.CHANGE) {
            when (state.changeSortMode) {
              ChangeSortMode.GAINERS_FIRST -> ChangeSortMode.LOSERS_FIRST
              ChangeSortMode.LOSERS_FIRST -> ChangeSortMode.BIGGEST_MOVE
              ChangeSortMode.BIGGEST_MOVE -> ChangeSortMode.GAINERS_FIRST
            }
          } else {
            if (state.rankingMode == RankingMode.LOSERS) ChangeSortMode.LOSERS_FIRST
            else ChangeSortMode.GAINERS_FIRST
          }
          val nextRanking = when (nextMode) {
            ChangeSortMode.LOSERS_FIRST -> RankingMode.LOSERS
            ChangeSortMode.GAINERS_FIRST -> RankingMode.GAINERS
            ChangeSortMode.BIGGEST_MOVE -> state.rankingMode
          }
          state.copy(
            sortColumn = SortColumn.CHANGE,
            changeSortMode = nextMode,
            rankingMode = nextRanking,
          )
        }
      }
    }
  }

  fun toggleFavorite(symbol: String) {
    viewModelScope.launch {
      favoritesRepository.toggleFavorite(symbol)
    }
  }

  private fun computeVisibleCoins(
    allCoins: List<MarketCoin>,
    filter: ScreenerFilterState,
    favorites: Set<String>,
  ): List<MarketCoin> {
    if (allCoins.isEmpty()) return emptyList()
    val query = filter.searchQuery.trim().uppercase(Locale.US)

    val filtered = allCoins.asSequence()
      .filter { coin ->
        when (filter.volumeFilter) {
          VolumeFilterMode.ALL -> true
          VolumeFilterMode.OVER_1M -> coin.quoteVolume >= 1_000_000.0
          VolumeFilterMode.UNDER_1M -> coin.quoteVolume < 1_000_000.0
        }
      }
      .filter { coin ->
        if (filter.favoritesOnly) coin.symbol in favorites else true
      }
      .filter { coin ->
        if (query.isEmpty()) true
        else coin.baseAsset.contains(query) || coin.symbol.contains(query)
      }

    val sorted = when (filter.sortColumn) {
      SortColumn.PAIR -> {
        if (filter.pairAscending) filtered.sortedBy { it.baseAsset }
        else filtered.sortedByDescending { it.baseAsset }
      }
      SortColumn.VOLUME -> {
        if (filter.volumeDescending) filtered.sortedByDescending { it.quoteVolume }
        else filtered.sortedBy { it.quoteVolume }
      }
      SortColumn.CHANGE -> {
        val priorityComparator = compareByDescending<MarketCoin> { it.quoteVolume >= 1_000_000.0 }
        val comparator = when (filter.changeSortMode) {
          ChangeSortMode.GAINERS_FIRST -> priorityComparator.thenByDescending { it.priceChangePercent }
          ChangeSortMode.LOSERS_FIRST -> priorityComparator.thenBy { it.priceChangePercent }
          ChangeSortMode.BIGGEST_MOVE -> priorityComparator.thenByDescending { abs(it.priceChangePercent) }
        }
        filtered.sortedWith(comparator)
      }
    }

    return sorted.toList()
  }

  class Factory(
    private val marketRepository: MarketRepository,
    private val favoritesRepository: FavoritesRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MarketScreenerViewModel(marketRepository, favoritesRepository) as T
    }
  }
}
