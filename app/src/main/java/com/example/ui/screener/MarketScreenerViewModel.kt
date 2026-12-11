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
import com.example.data.model.EmaSlotConfig
import com.example.data.model.IndicatorConfig
import com.example.data.model.IndicatorPlacement
import com.example.data.model.IndicatorType
import com.example.data.model.KlineCandle
import com.example.data.model.MarketCoin
import com.example.data.model.RankingMode
import com.example.data.model.SortColumn
import com.example.data.model.TimeframeUnit
import com.example.data.model.TradingViewDrawingSettings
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
  val drawingSettings: TradingViewDrawingSettings = TradingViewDrawingSettings(),
  val drawings: List<ChartDrawing> = emptyList(),
  val selectedDrawingId: String? = null,
  val activeRuler: ChartDrawing? = null,
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
)

data class MultiChartPaneUiState(
  val slotIndex: Int,
  val timeframe: ChartTimeframe,
  val candles: List<KlineCandle> = emptyList(),
  val aoIndicator: ComputedIndicator? = null,
  val adxIndicator: ComputedIndicator? = null,
  val koncordeIndicator: ComputedIndicator? = null,
  val cipherBIndicator: ComputedIndicator? = null,
  val bbwpIndicator: ComputedIndicator? = null,
  val emaIndicators: List<ComputedIndicator> = emptyList(),
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
)

data class MultiTimeframeChartUiState(
  val coin: MarketCoin,
  val panes: List<MultiChartPaneUiState> = emptyList(),
  val page2Panes: List<MultiChartPaneUiState> = emptyList(),
  val page3Panes: List<MultiChartPaneUiState> = emptyList(),
  val activePage: Int = 0,
  val paneCount: Int = 4,
  val chartStyle: ChartStyle = ChartStyle.CANDLES,
  val showKoncorde: Boolean = false,
  val showCipherB: Boolean = false,
  val showBbwp: Boolean = false,
  val emaSlots: List<EmaSlotConfig> = emptyList(),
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
  val volumeFilter: VolumeFilterMode = VolumeFilterMode.OVER_1M,
  val pairAscending: Boolean = true,
  val volumeDescending: Boolean = true,
  val selectedSymbol: String? = null,
  val lastUpdatedTime: String = "",
  val activeChart: CoinChartUiState? = null,
  val activeMultiChart: MultiTimeframeChartUiState? = null,
  val wasInLandscape: Boolean = false,
  val indicators: List<IndicatorConfig> = IndicatorConfig.defaultIndicators,
  val emaSlots: List<EmaSlotConfig> = emptyList(),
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
  val volumeFilter: VolumeFilterMode = VolumeFilterMode.OVER_1M,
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
  val settings: TradingViewDrawingSettings = TradingViewDrawingSettings(),
  val drawingsBySymbol: Map<String, List<ChartDrawing>> = emptyMap(),
  val selectedDrawingIdBySymbol: Map<String, String?> = emptyMap(),
  val activeRulerBySymbol: Map<String, ChartDrawing?> = emptyMap(),
)

private data class MultiChartSessionState(
  val activeCoin: MarketCoin? = null,
  val activePage: Int = 0,
  val paneCount: Int = 4,
  val chartStyle: ChartStyle = ChartStyle.CANDLES,
  val candlesByApi: Map<String, List<KlineCandle>> = emptyMap(),
  val loadingApis: Set<String> = emptySet(),
  val errorsByApi: Map<String, String> = emptyMap(),
)

private data class MultiChartPrefs(
  val page1: List<ChartTimeframe>,
  val page2: List<ChartTimeframe>,
  val page3: List<ChartTimeframe>,
  val showKoncorde: Boolean,
  val showCipherB: Boolean,
  val showBbwp: Boolean,
  val sharedEmas: List<EmaSlotConfig>,
)

private data class UserPreferencesBundle(
  val favorites: Set<String>,
  val indicators: List<IndicatorConfig>,
  val quickTimeframes: List<ChartTimeframe>,
  val customTimeframes: List<ChartTimeframe>,
  val multiChartTimeframes: List<ChartTimeframe>,
  val multiChartPage2Timeframes: List<ChartTimeframe>,
  val multiChartPage3Timeframes: List<ChartTimeframe>,
  val multiChartShowKoncorde: Boolean,
  val multiChartShowCipherB: Boolean,
  val multiChartShowBbwp: Boolean,
  val sharedEmas: List<EmaSlotConfig>,
)

class MarketScreenerViewModel(
  private val marketRepository: MarketRepository,
  private val favoritesRepository: FavoritesRepository,
) : ViewModel() {

  private val feedState = MutableStateFlow(MarketFeedState())
  private val filterState = MutableStateFlow(ScreenerFilterState())
  private val chartState = MutableStateFlow(ChartSessionState())
  private val multiChartState = MutableStateFlow(MultiChartSessionState())
  private val drawingState = MutableStateFlow(ChartDrawingSessionState())
  private val wasLandscapeState = MutableStateFlow(false)
  private var secondsStreamJob: Job? = null
  private var multiSecondsStreamJob: Job? = null

  private val multiChartAoConfig = IndicatorConfig(
    id = "multi_chart_ao",
    type = IndicatorType.AO,
    placement = IndicatorPlacement.BOTTOM_PANE,
    visible = true,
    colorHex = IndicatorType.AO.defaultColorHex,
    param1 = 5.0,
    param2 = 34.0,
    paneGroup = "multi_chart_ao_adx",
  )

  private val multiChartAdxConfig = IndicatorConfig(
    id = "multi_chart_adx",
    type = IndicatorType.ADX,
    placement = IndicatorPlacement.BOTTOM_PANE,
    visible = true,
    colorHex = 0xFFFFFFFF,
    param1 = 14.0,
    param2 = 14.0,
    paneGroup = "multi_chart_ao_adx",
  )

  private val multiChartKoncordeConfig = IndicatorConfig(
    id = "multi_chart_koncorde",
    type = IndicatorType.KONCORDE,
    placement = IndicatorPlacement.BOTTOM_PANE,
    visible = true,
    colorHex = IndicatorType.KONCORDE.defaultColorHex,
    param1 = IndicatorType.KONCORDE.defaultParam1,
    param2 = IndicatorType.KONCORDE.defaultParam2,
    param3 = IndicatorType.KONCORDE.defaultParam3,
    paneGroup = "multi_chart_koncorde",
  )

  private val multiChartCipherBConfig = IndicatorConfig(
    id = "multi_chart_cipher_b",
    type = IndicatorType.VMC_CIPHER_B,
    placement = IndicatorPlacement.BOTTOM_PANE,
    visible = true,
    colorHex = IndicatorType.VMC_CIPHER_B.defaultColorHex,
    param1 = IndicatorType.VMC_CIPHER_B.defaultParam1,
    param2 = IndicatorType.VMC_CIPHER_B.defaultParam2,
    param3 = IndicatorType.VMC_CIPHER_B.defaultParam3,
    paneGroup = "multi_chart_cipher_b",
  )

  private val multiChartBbwpConfig = IndicatorConfig(
    id = "multi_chart_bbwp",
    type = IndicatorType.BBWP,
    placement = IndicatorPlacement.BOTTOM_PANE,
    visible = true,
    colorHex = IndicatorType.BBWP.defaultColorHex,
    param1 = IndicatorType.BBWP.defaultParam1,
    param2 = IndicatorType.BBWP.defaultParam2,
    param3 = IndicatorType.BBWP.defaultParam3,
    paneGroup = "multi_chart_bbwp",
  )

  private val timeFormatter = SimpleDateFormat("h:mm:ss a", Locale.US)

  private val multiChartPagesFlow = combine(
    favoritesRepository.multiChartTimeframes,
    favoritesRepository.multiChartPage2Timeframes,
    favoritesRepository.multiChartPage3Timeframes,
  ) { page1, page2, page3 ->
    Triple(page1, page2, page3)
  }

  private val multiChartTogglesFlow = combine(
    favoritesRepository.multiChartShowKoncorde,
    favoritesRepository.multiChartShowCipherB,
    favoritesRepository.multiChartShowBbwp,
  ) { showKoncorde, showCipherB, showBbwp ->
    Triple(showKoncorde, showCipherB, showBbwp)
  }

  private val multiSlotsFlow = combine(
    multiChartPagesFlow,
    multiChartTogglesFlow,
    favoritesRepository.sharedEmas,
  ) { (page1, page2, page3), (showKoncorde, showCipherB, showBbwp), sharedEmas ->
    MultiChartPrefs(page1, page2, page3, showKoncorde, showCipherB, showBbwp, sharedEmas)
  }

  private val preferencesFlow = combine(
    favoritesRepository.favoriteSymbols,
    favoritesRepository.chartIndicators,
    favoritesRepository.quickAccessTimeframes,
    favoritesRepository.customTimeframes,
    multiSlotsFlow,
  ) { favorites, indicators, quickTimeframes, customTimeframes, multiPrefs ->
    UserPreferencesBundle(
      favorites = favorites,
      indicators = indicators,
      quickTimeframes = quickTimeframes,
      customTimeframes = customTimeframes,
      multiChartTimeframes = multiPrefs.page1,
      multiChartPage2Timeframes = multiPrefs.page2,
      multiChartPage3Timeframes = multiPrefs.page3,
      multiChartShowKoncorde = multiPrefs.showKoncorde,
      multiChartShowCipherB = multiPrefs.showCipherB,
      multiChartShowBbwp = multiPrefs.showBbwp,
      sharedEmas = multiPrefs.sharedEmas,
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
    multiChartState,
  ) { feed, filter, prefs, (chart, drawings, wasInLandscape), multi ->
    val visible = computeVisibleCoins(feed.allCoins, filter, prefs.favorites)
    val latestChartCoin = chart.activeCoin?.let { current ->
      feed.allCoins.firstOrNull { it.symbol == current.symbol } ?: current
    }
    val computed = if (latestChartCoin != null && chart.candles.isNotEmpty()) {
      val sharedEmaComputed = prefs.sharedEmas.map { slot ->
        IndicatorCalculator.compute(chart.candles, slot.toIndicatorConfig())
      }
      sharedEmaComputed + IndicatorCalculator.computeAll(chart.candles, prefs.indicators)
    } else {
      emptyList()
    }

    val latestMultiCoin = multi.activeCoin?.let { current ->
      feed.allCoins.firstOrNull { it.symbol == current.symbol } ?: current
    }
    val activeMulti = latestMultiCoin?.let { coin ->
      val aoByApi = multi.candlesByApi.mapValues { (_, candles) ->
        if (candles.isNotEmpty()) IndicatorCalculator.compute(candles, multiChartAoConfig) else null
      }
      val adxByApi = multi.candlesByApi.mapValues { (_, candles) ->
        if (candles.isNotEmpty()) IndicatorCalculator.compute(candles, multiChartAdxConfig) else null
      }
      val koncordeByApi = if (prefs.multiChartShowKoncorde) {
        multi.candlesByApi.mapValues { (_, candles) ->
          if (candles.isNotEmpty()) IndicatorCalculator.compute(candles, multiChartKoncordeConfig) else null
        }
      } else {
        emptyMap()
      }
      val cipherBByApi = if (prefs.multiChartShowCipherB) {
        multi.candlesByApi.mapValues { (_, candles) ->
          if (candles.isNotEmpty()) IndicatorCalculator.compute(candles, multiChartCipherBConfig) else null
        }
      } else {
        emptyMap()
      }
      val bbwpByApi = if (prefs.multiChartShowBbwp) {
        multi.candlesByApi.mapValues { (_, candles) ->
          if (candles.isNotEmpty()) IndicatorCalculator.compute(candles, multiChartBbwpConfig) else null
        }
      } else {
        emptyMap()
      }
      val emasByApi = if (prefs.sharedEmas.isNotEmpty()) {
        val emaConfigs = prefs.sharedEmas.map { it.toIndicatorConfig() }
        multi.candlesByApi.mapValues { (_, candles) ->
          if (candles.isNotEmpty()) {
            emaConfigs.map { cfg -> IndicatorCalculator.compute(candles, cfg) }
          } else {
            emptyList()
          }
        }
      } else {
        emptyMap()
      }
      fun buildPanes(slots: List<ChartTimeframe>, offset: Int): List<MultiChartPaneUiState> {
        return slots.mapIndexed { index, tf ->
          val candles = multi.candlesByApi[tf.apiValue].orEmpty()
          MultiChartPaneUiState(
            slotIndex = offset + index,
            timeframe = tf,
            candles = candles,
            aoIndicator = aoByApi[tf.apiValue],
            adxIndicator = adxByApi[tf.apiValue],
            koncordeIndicator = koncordeByApi[tf.apiValue],
            cipherBIndicator = cipherBByApi[tf.apiValue],
            bbwpIndicator = bbwpByApi[tf.apiValue],
            emaIndicators = emasByApi[tf.apiValue].orEmpty(),
            isLoading = tf.apiValue in multi.loadingApis,
            errorMessage = multi.errorsByApi[tf.apiValue],
          )
        }
      }
      MultiTimeframeChartUiState(
        coin = coin,
        panes = buildPanes(prefs.multiChartTimeframes, 0),
        page2Panes = buildPanes(prefs.multiChartPage2Timeframes, 4),
        page3Panes = buildPanes(prefs.multiChartPage3Timeframes, 8),
        activePage = multi.activePage,
        paneCount = multi.paneCount,
        chartStyle = multi.chartStyle,
        showKoncorde = prefs.multiChartShowKoncorde,
        showCipherB = prefs.multiChartShowCipherB,
        showBbwp = prefs.multiChartShowBbwp,
        emaSlots = prefs.sharedEmas,
      )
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
      emaSlots = prefs.sharedEmas,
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
          drawingSettings = drawings.settings,
          drawings = drawings.drawingsBySymbol[coin.symbol].orEmpty(),
          selectedDrawingId = drawings.selectedDrawingIdBySymbol[coin.symbol],
          activeRuler = drawings.activeRulerBySymbol[coin.symbol],
          isLoading = chart.isLoading,
          errorMessage = chart.errorMessage,
        )
      },
      activeMultiChart = activeMulti,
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
      val savedVolumeFilter = runCatching {
        favoritesRepository.selectedVolumeFilter.first()
      }.getOrDefault(VolumeFilterMode.OVER_1M)
      filterState.update {
        it.copy(
          changeWindow = savedWindow,
          volumeFilter = savedVolumeFilter,
        )
      }

      loadMarketData(isManualRefresh = false)
      while (isActive) {
        delay(5_000L)
        loadMarketData(isManualRefresh = false)
        val multi = multiChartState.value
        val multiCoin = multi.activeCoin
        if (multiCoin != null) {
          val activeSlots = when (multi.activePage) {
            1 -> runCatching { favoritesRepository.multiChartPage2Timeframes.first() }
              .getOrDefault(FavoritesRepository.defaultMultiChartPage2Timeframes)
            2 -> runCatching { favoritesRepository.multiChartPage3Timeframes.first() }
              .getOrDefault(FavoritesRepository.defaultMultiChartPage3Timeframes)
            else -> runCatching { favoritesRepository.multiChartTimeframes.first() }
              .getOrDefault(FavoritesRepository.defaultMultiChartTimeframes)
          }
          activeSlots.distinctBy { it.apiValue }
            .filter { !it.isSeconds }
            .forEach { tf ->
              launch {
                loadMultiChartKlines(multiCoin.symbol, tf, showLoading = false)
              }
            }
        } else {
          val chart = chartState.value
          val activeCoin = chart.activeCoin
          if (activeCoin != null && !chart.timeframe.isSeconds) {
            loadChartKlines(activeCoin.symbol, chart.timeframe, showLoading = false)
          }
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
    if (filterState.value.changeWindow != activeWindow) return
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
      if (multiChartState.value.activeCoin == null) {
        closeCoinChart()
      }
    }
  }

  fun closeCoinChart() {
    secondsStreamJob?.cancel()
    secondsStreamJob = null
    chartState.update {
      it.copy(activeCoin = null, isLoading = false, errorMessage = null)
    }
  }

  // --- 4-Timeframe Multi-Chart (3 Pages x 4 Slots = 12 Persisted Timeframes, AO + ADX) ---

  fun openMultiChart(
    coin: MarketCoin,
    keepActivePage: Boolean = false,
    paneCount: Int? = null,
  ) {
    filterState.update { it.copy(selectedSymbol = coin.symbol) }
    val sameCoin = multiChartState.value.activeCoin?.symbol == coin.symbol
    val resolvedPaneCount = paneCount?.coerceIn(2, 4)
    viewModelScope.launch {
      val page1 = runCatching { favoritesRepository.multiChartTimeframes.first() }
        .getOrDefault(FavoritesRepository.defaultMultiChartTimeframes)
      val page2 = runCatching { favoritesRepository.multiChartPage2Timeframes.first() }
        .getOrDefault(FavoritesRepository.defaultMultiChartPage2Timeframes)
      val page3 = runCatching { favoritesRepository.multiChartPage3Timeframes.first() }
        .getOrDefault(FavoritesRepository.defaultMultiChartPage3Timeframes)
      val uniqueTimeframes = (page1 + page2 + page3).distinctBy { it.apiValue }
      multiChartState.update { state ->
        state.copy(
          activeCoin = coin,
          activePage = if (keepActivePage) state.activePage else 0,
          paneCount = resolvedPaneCount ?: if (keepActivePage) state.paneCount else 4,
          candlesByApi = if (sameCoin) state.candlesByApi else emptyMap(),
          loadingApis = uniqueTimeframes.map { it.apiValue }.toSet(),
          errorsByApi = emptyMap(),
        )
      }
      uniqueTimeframes.forEach { tf ->
        launch { loadMultiChartKlines(coin.symbol, tf, showLoading = true) }
      }
      restartMultiSecondsLiveStreams(coin.symbol, uniqueTimeframes)
    }
  }

  fun setMultiChartPaneCount(paneCount: Int) {
    val clamped = paneCount.coerceIn(2, 4)
    multiChartState.update { it.copy(paneCount = clamped) }
  }

  fun setMultiChartPage(page: Int) {
    val clamped = page.coerceIn(0, 2)
    if (multiChartState.value.activePage == clamped) return
    multiChartState.update { it.copy(activePage = clamped) }
    val activeCoin = multiChartState.value.activeCoin ?: return
    viewModelScope.launch {
      val slots = when (clamped) {
        1 -> runCatching { favoritesRepository.multiChartPage2Timeframes.first() }
          .getOrDefault(FavoritesRepository.defaultMultiChartPage2Timeframes)
        2 -> runCatching { favoritesRepository.multiChartPage3Timeframes.first() }
          .getOrDefault(FavoritesRepository.defaultMultiChartPage3Timeframes)
        else -> runCatching { favoritesRepository.multiChartTimeframes.first() }
          .getOrDefault(FavoritesRepository.defaultMultiChartTimeframes)
      }
      slots.distinctBy { it.apiValue }.forEach { tf ->
        val empty = multiChartState.value.candlesByApi[tf.apiValue].isNullOrEmpty()
        if (empty) {
          launch { loadMultiChartKlines(activeCoin.symbol, tf, showLoading = true) }
        }
      }
    }
  }

  fun closeMultiChart() {
    multiSecondsStreamJob?.cancel()
    multiSecondsStreamJob = null
    multiChartState.update {
      it.copy(activeCoin = null, activePage = 0, loadingApis = emptySet(), errorsByApi = emptyMap())
    }
  }

  fun setMultiChartSlotTimeframe(slotIndex: Int, timeframe: ChartTimeframe) {
    if (slotIndex !in 0..11) return
    val activeCoin = multiChartState.value.activeCoin
    viewModelScope.launch {
      val page1 = FavoritesRepository.normalizeMultiChartSlots(
        runCatching { favoritesRepository.multiChartTimeframes.first() }
          .getOrDefault(FavoritesRepository.defaultMultiChartTimeframes),
        FavoritesRepository.defaultMultiChartTimeframes,
      ).toMutableList()
      val page2 = FavoritesRepository.normalizeMultiChartSlots(
        runCatching { favoritesRepository.multiChartPage2Timeframes.first() }
          .getOrDefault(FavoritesRepository.defaultMultiChartPage2Timeframes),
        FavoritesRepository.defaultMultiChartPage2Timeframes,
      ).toMutableList()
      val page3 = FavoritesRepository.normalizeMultiChartSlots(
        runCatching { favoritesRepository.multiChartPage3Timeframes.first() }
          .getOrDefault(FavoritesRepository.defaultMultiChartPage3Timeframes),
        FavoritesRepository.defaultMultiChartPage3Timeframes,
      ).toMutableList()

      when {
        slotIndex < 4 -> {
          page1[slotIndex] = timeframe
          favoritesRepository.saveMultiChartTimeframes(page1)
        }
        slotIndex < 8 -> {
          page2[slotIndex - 4] = timeframe
          favoritesRepository.saveMultiChartPage2Timeframes(page2)
        }
        else -> {
          page3[slotIndex - 8] = timeframe
          favoritesRepository.saveMultiChartPage3Timeframes(page3)
        }
      }

      if (activeCoin != null) {
        val uniqueTimeframes = (page1 + page2 + page3).distinctBy { it.apiValue }
        val alreadyHasCandles = multiChartState.value.candlesByApi[timeframe.apiValue]?.isNotEmpty() == true
        if (!alreadyHasCandles) {
          loadMultiChartKlines(activeCoin.symbol, timeframe, showLoading = true)
        }
        restartMultiSecondsLiveStreams(activeCoin.symbol, uniqueTimeframes)
      }
    }
  }

  fun selectMultiChartStyle(style: ChartStyle) {
    multiChartState.update { it.copy(chartStyle = style) }
  }

  fun toggleMultiChartKoncorde() {
    viewModelScope.launch {
      val current = runCatching { favoritesRepository.multiChartShowKoncorde.first() }.getOrDefault(false)
      favoritesRepository.saveMultiChartShowKoncorde(!current)
    }
  }

  fun toggleMultiChartCipherB() {
    viewModelScope.launch {
      val current = runCatching { favoritesRepository.multiChartShowCipherB.first() }.getOrDefault(false)
      favoritesRepository.saveMultiChartShowCipherB(!current)
    }
  }

  fun toggleMultiChartBbwp() {
    viewModelScope.launch {
      val current = runCatching { favoritesRepository.multiChartShowBbwp.first() }.getOrDefault(false)
      favoritesRepository.saveMultiChartShowBbwp(!current)
    }
  }

  fun addEmaSlot(initialPeriod: Int? = null) {
    viewModelScope.launch {
      val current = runCatching { favoritesRepository.sharedEmas.first() }.getOrDefault(emptyList())
      if (current.size >= EmaSlotConfig.MAX_EMAS) return@launch
      val usedPeriods = current.map { it.period }.toSet()
      val usedColors = current.map { it.colorHex }.toSet()
      val nextPeriod = (initialPeriod ?: EmaSlotConfig.defaultPeriods.firstOrNull { it !in usedPeriods } ?: 20)
        .coerceIn(EmaSlotConfig.MIN_PERIOD, EmaSlotConfig.MAX_PERIOD)
      val nextColor = EmaSlotConfig.defaultColors.firstOrNull { it !in usedColors }
        ?: EmaSlotConfig.defaultColors[current.size % EmaSlotConfig.defaultColors.size]
      val newSlot = EmaSlotConfig(
        id = UUID.randomUUID().toString().take(8),
        period = nextPeriod,
        colorHex = nextColor,
      )
      favoritesRepository.saveSharedEmas(current + newSlot)
    }
  }

  fun updateEmaSlotPeriod(slotId: String, newPeriod: Int) {
    val clamped = newPeriod.coerceIn(EmaSlotConfig.MIN_PERIOD, EmaSlotConfig.MAX_PERIOD)
    viewModelScope.launch {
      val current = runCatching { favoritesRepository.sharedEmas.first() }.getOrDefault(emptyList())
      val updated = current.map { slot ->
        if (slot.id == slotId) slot.copy(period = clamped) else slot
      }
      favoritesRepository.saveSharedEmas(updated)
    }
  }

  fun updateEmaSlotColor(slotId: String, colorHex: Long) {
    val opaqueColor = EmaSlotConfig.normalizeOpaqueColorHex(colorHex)
    viewModelScope.launch {
      val current = runCatching { favoritesRepository.sharedEmas.first() }.getOrDefault(emptyList())
      val updated = current.map { slot ->
        if (slot.id == slotId) slot.copy(colorHex = opaqueColor) else slot
      }
      favoritesRepository.saveSharedEmas(updated)
    }
  }

  fun removeEmaSlot(slotId: String) {
    viewModelScope.launch {
      val current = runCatching { favoritesRepository.sharedEmas.first() }.getOrDefault(emptyList())
      favoritesRepository.saveSharedEmas(current.filterNot { it.id == slotId })
    }
  }

  fun clearAllMultiChartAddedIndicators() {
    viewModelScope.launch {
      favoritesRepository.clearAllMultiChartAddedIndicators()
    }
  }

  fun clearAllSingleChartAddedIndicators() {
    viewModelScope.launch {
      favoritesRepository.clearAllSingleChartAddedIndicators()
    }
  }

  fun refreshMultiChart() {
    val activeCoin = multiChartState.value.activeCoin ?: return
    viewModelScope.launch {
      val page1 = runCatching { favoritesRepository.multiChartTimeframes.first() }
        .getOrDefault(FavoritesRepository.defaultMultiChartTimeframes)
      val page2 = runCatching { favoritesRepository.multiChartPage2Timeframes.first() }
        .getOrDefault(FavoritesRepository.defaultMultiChartPage2Timeframes)
      val page3 = runCatching { favoritesRepository.multiChartPage3Timeframes.first() }
        .getOrDefault(FavoritesRepository.defaultMultiChartPage3Timeframes)
      (page1 + page2 + page3).distinctBy { it.apiValue }.forEach { tf ->
        val empty = multiChartState.value.candlesByApi[tf.apiValue].isNullOrEmpty()
        launch { loadMultiChartKlines(activeCoin.symbol, tf, showLoading = empty) }
      }
      loadMarketData(isManualRefresh = false)
    }
  }

  private suspend fun loadMultiChartKlines(
    symbol: String,
    timeframe: ChartTimeframe,
    showLoading: Boolean,
  ) {
    val apiKey = timeframe.apiValue
    if (showLoading) {
      multiChartState.update { state ->
        state.copy(
          loadingApis = state.loadingApis + apiKey,
          errorsByApi = state.errorsByApi - apiKey,
        )
      }
    }
    val result = marketRepository.fetchKlines(symbol = symbol, timeframe = timeframe)
    if (multiChartState.value.activeCoin?.symbol != symbol) return
    result
      .onSuccess { candles ->
        multiChartState.update { state ->
          if (state.activeCoin?.symbol != symbol) return@update state
          state.copy(
            candlesByApi = state.candlesByApi + (apiKey to candles),
            loadingApis = state.loadingApis - apiKey,
            errorsByApi = state.errorsByApi - apiKey,
          )
        }
      }
      .onFailure { error ->
        multiChartState.update { state ->
          if (state.activeCoin?.symbol != symbol) return@update state
          val existing = state.candlesByApi[apiKey]
          state.copy(
            loadingApis = state.loadingApis - apiKey,
            errorsByApi = if (existing.isNullOrEmpty()) {
              state.errorsByApi + (apiKey to (error.localizedMessage ?: "Error al cargar velas"))
            } else {
              state.errorsByApi
            },
          )
        }
      }
  }

  private fun restartMultiSecondsLiveStreams(
    symbol: String,
    uniqueTimeframes: List<ChartTimeframe>,
  ) {
    multiSecondsStreamJob?.cancel()
    val secondsFrames = uniqueTimeframes.filter { it.isSeconds }
    if (secondsFrames.isEmpty()) {
      multiSecondsStreamJob = null
      return
    }
    multiSecondsStreamJob = viewModelScope.launch {
      launch {
        marketRepository.observeBitunixLiveTrades(symbol).collect { tick ->
          secondsFrames.forEach { tf ->
            applyLiveTickToMultiChart(symbol, tf, tick.price, tick.volume, tick.timestampMillis)
          }
        }
      }
      while (isActive) {
        delay(1_000L)
        marketRepository.fetchSingleBitunixTicker(symbol).onSuccess { latestCoin ->
          if (latestCoin != null) {
            val now = System.currentTimeMillis()
            secondsFrames.forEach { tf ->
              applyLiveTickToMultiChart(symbol, tf, latestCoin.lastPrice, 0.0, now)
            }
            feedState.update { feed ->
              val updated = feed.allCoins.map { if (it.symbol == symbol) latestCoin else it }
              feed.copy(allCoins = updated, lastUpdatedTime = timeFormatter.format(Date()))
            }
          }
        }
      }
    }
  }

  private fun applyLiveTickToMultiChart(
    symbol: String,
    timeframe: ChartTimeframe,
    price: Double,
    volume: Double,
    timestampMillis: Long,
  ) {
    if (price <= 0.0) return
    multiChartState.update { state ->
      if (state.activeCoin?.symbol != symbol) return@update state
      val apiKey = timeframe.apiValue
      val currentCandles = state.candlesByApi[apiKey].orEmpty().toMutableList()
      val bucketMs = timeframe.secondsPerCandle * 1000L
      val bucketStart = (timestampMillis / bucketMs) * bucketMs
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
        candlesByApi = state.candlesByApi + (apiKey to currentCandles),
        loadingApis = state.loadingApis - apiKey,
      )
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

  // --- Drawing Tools & Ruler (TradingView Behavior) ---

  fun selectDrawingTool(tool: DrawingTool) {
    drawingState.update { state ->
      val symbol = chartState.value.activeCoin?.symbol
      val nextRulers = if (tool != DrawingTool.RULER && symbol != null) {
        state.activeRulerBySymbol - symbol
      } else {
        state.activeRulerBySymbol
      }
      val updatedSettings = state.settings.copy(
        activeLineTool = if (tool.isLineGroup) tool else state.settings.activeLineTool,
        activePositionTool = if (tool.isPositionGroup) tool else state.settings.activePositionTool,
        activeShapeTool = if (tool.isShapeGroup) tool else state.settings.activeShapeTool,
      )
      val nextSelected = if (tool != DrawingTool.PAN && symbol != null) {
        state.selectedDrawingIdBySymbol - symbol
      } else {
        state.selectedDrawingIdBySymbol
      }
      state.copy(
        activeTool = tool,
        settings = updatedSettings,
        selectedDrawingIdBySymbol = nextSelected,
        activeRulerBySymbol = nextRulers,
      )
    }
  }

  fun addDrawing(symbol: String, drawing: ChartDrawing) {
    drawingState.update { state ->
      val existing = state.drawingsBySymbol[symbol].orEmpty()
      val shouldReturnToPan = !state.settings.stayInDrawingMode &&
        drawing.tool != DrawingTool.RULER &&
        drawing.tool != DrawingTool.BRUSH
      state.copy(
        activeTool = if (shouldReturnToPan) DrawingTool.PAN else state.activeTool,
        drawingsBySymbol = state.drawingsBySymbol + (symbol to (existing + drawing)),
        selectedDrawingIdBySymbol = if (shouldReturnToPan) {
          state.selectedDrawingIdBySymbol + (symbol to drawing.id)
        } else {
          state.selectedDrawingIdBySymbol
        },
      )
    }
  }

  fun updateDrawing(symbol: String, drawing: ChartDrawing) {
    drawingState.update { state ->
      val existing = state.drawingsBySymbol[symbol].orEmpty()
      if (existing.none { it.id == drawing.id }) return@update state
      state.copy(
        drawingsBySymbol = state.drawingsBySymbol + (symbol to existing.map { if (it.id == drawing.id) drawing else it }),
      )
    }
  }

  fun selectDrawing(symbol: String, drawingId: String?) {
    drawingState.update { state ->
      state.copy(selectedDrawingIdBySymbol = state.selectedDrawingIdBySymbol + (symbol to drawingId))
    }
  }

  fun deleteSelectedDrawing(symbol: String) {
    drawingState.update { state ->
      val selectedId = state.selectedDrawingIdBySymbol[symbol] ?: return@update state
      val existing = state.drawingsBySymbol[symbol].orEmpty()
      state.copy(
        drawingsBySymbol = state.drawingsBySymbol + (symbol to existing.filterNot { it.id == selectedId }),
        selectedDrawingIdBySymbol = state.selectedDrawingIdBySymbol - symbol,
      )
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
        val dropped = existing.last()
        val nextSelected = if (state.selectedDrawingIdBySymbol[symbol] == dropped.id) {
          state.selectedDrawingIdBySymbol - symbol
        } else {
          state.selectedDrawingIdBySymbol
        }
        state.copy(
          drawingsBySymbol = state.drawingsBySymbol + (symbol to existing.dropLast(1)),
          selectedDrawingIdBySymbol = nextSelected,
        )
      }
    }
  }

  fun clearDrawings(symbol: String) {
    drawingState.update { state ->
      state.copy(
        drawingsBySymbol = state.drawingsBySymbol - symbol,
        selectedDrawingIdBySymbol = state.selectedDrawingIdBySymbol - symbol,
        activeRulerBySymbol = state.activeRulerBySymbol - symbol,
      )
    }
  }

  fun toggleMagnetMode() {
    drawingState.update { state ->
      state.copy(settings = state.settings.copy(magnetEnabled = !state.settings.magnetEnabled))
    }
  }

  fun toggleStayInDrawingMode() {
    drawingState.update { state ->
      state.copy(settings = state.settings.copy(stayInDrawingMode = !state.settings.stayInDrawingMode))
    }
  }

  fun toggleDrawingsLocked() {
    drawingState.update { state ->
      state.copy(settings = state.settings.copy(drawingsLocked = !state.settings.drawingsLocked))
    }
  }

  fun toggleDrawingsHidden() {
    drawingState.update { state ->
      state.copy(settings = state.settings.copy(drawingsHidden = !state.settings.drawingsHidden))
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
    if (filterState.value.volumeFilter == mode) return
    filterState.update { it.copy(volumeFilter = mode) }
    viewModelScope.launch {
      favoritesRepository.saveVolumeFilter(mode)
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
        val comparator = when (filter.changeSortMode) {
          ChangeSortMode.GAINERS_FIRST -> compareByDescending<MarketCoin> {
            if (it.priceChangePercent.isFinite()) it.priceChangePercent else Double.NEGATIVE_INFINITY
          }.thenByDescending { it.quoteVolume }
          ChangeSortMode.LOSERS_FIRST -> compareBy<MarketCoin> {
            if (it.priceChangePercent.isFinite()) it.priceChangePercent else Double.POSITIVE_INFINITY
          }.thenByDescending { it.quoteVolume }
          ChangeSortMode.BIGGEST_MOVE -> compareByDescending<MarketCoin> {
            if (it.priceChangePercent.isFinite()) abs(it.priceChangePercent) else 0.0
          }.thenByDescending { it.quoteVolume }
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
