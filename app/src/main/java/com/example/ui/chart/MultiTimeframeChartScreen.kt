package com.example.ui.chart

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChartStyle
import com.example.data.model.ChartTimeframe
import com.example.data.model.EmaSlotConfig
import com.example.data.model.TimeframeUnit
import com.example.ui.screener.CoinAvatar
import com.example.ui.screener.MultiChartPaneUiState
import com.example.ui.screener.MultiTimeframeChartUiState
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.RobotoMonoFontFamily
import kotlin.math.abs

@Composable
fun MultiTimeframeChartScreen(
  multiChart: MultiTimeframeChartUiState,
  customTimeframes: List<ChartTimeframe>,
  isStarred: Boolean,
  onBackClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  onSelectPage: (Int) -> Unit,
  onSelectSlotTimeframe: (Int, ChartTimeframe) -> Unit,
  onAddCustomTimeframe: (Int, TimeframeUnit) -> ChartTimeframe,
  onSelectChartStyle: (ChartStyle) -> Unit,
  onToggleKoncorde: () -> Unit,
  onToggleCipherB: () -> Unit,
  onToggleBbwp: () -> Unit,
  onAddEmaSlot: () -> Unit,
  onUpdateEmaSlotPeriod: (String, Int) -> Unit,
  onUpdateEmaSlotColor: (String, Long) -> Unit,
  onRemoveEmaSlot: (String) -> Unit,
  onClearAllAddedIndicators: () -> Unit,
  onRefresh: () -> Unit,
) {
  // Back button ALWAYS returns straight to the main screener
  BackHandler(onBack = onBackClick)

  val marketColors = LocalMarketColors.current
  val coin = multiChart.coin
  val pillColor = if (coin.priceChangePercent >= 0.0) marketColors.gainPill else marketColors.lossPill
  var showSpecialIndicatorsSheet by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = marketColors.background,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(marketColors.background)
        .padding(innerPadding)
        .testTag("multi_timeframe_chart_screen"),
    ) {
      // Clean, uncluttered Top Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .background(marketColors.headerBackground)
          .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier
              .size(40.dp)
              .testTag("multi_chart_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              tint = marketColors.textPrimary,
              modifier = Modifier.size(20.dp),
            )
          }

          CoinAvatar(
            baseAsset = coin.baseAsset,
            iconUrl = coin.iconUrl,
            size = 26.dp,
          )
          Spacer(modifier = Modifier.width(8.dp))

          Column(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "${coin.baseAsset}/${coin.quoteAsset}",
              color = marketColors.textPrimary,
              fontFamily = InterFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = coin.formattedPrice,
                color = marketColors.textPrimary,
                fontFamily = RobotoMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                maxLines = 1,
                style = TextStyle(fontFeatureSettings = "tnum"),
              )
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(3.dp))
                  .background(pillColor)
                  .padding(horizontal = 4.dp, vertical = 1.dp),
              ) {
                Text(
                  text = coin.formattedChangePercent,
                  color = marketColors.textPrimary,
                  fontFamily = RobotoMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 9.5.sp,
                  maxLines = 1,
                )
              }
            }
          }
        }

        val extraIndicatorsCount = (if (multiChart.showKoncorde) 1 else 0) +
          (if (multiChart.showCipherB) 1 else 0) +
          (if (multiChart.showBbwp) 1 else 0) +
          multiChart.emaSlots.size
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier
              .height(32.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(
                if (extraIndicatorsCount > 0) {
                  marketColors.accentCyanTint
                } else {
                  marketColors.tabSurface
                },
              )
              .border(
                1.dp,
                if (extraIndicatorsCount > 0) {
                  marketColors.accentCyan
                } else {
                  marketColors.border
                },
                RoundedCornerShape(6.dp),
              )
              .clickable { showSpecialIndicatorsSheet = true }
              .padding(horizontal = 8.dp)
              .testTag("multi_chart_special_indicators_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = if (extraIndicatorsCount > 0) Icons.Rounded.Check else Icons.Rounded.Add,
              contentDescription = "Indicadores",
              tint = if (extraIndicatorsCount > 0) marketColors.accentCyan else marketColors.textSecondary,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = if (extraIndicatorsCount > 0) "Ind. ($extraIndicatorsCount)" else "Ind.",
              color = if (extraIndicatorsCount > 0) marketColors.accentCyan else marketColors.textPrimary,
              fontFamily = InterFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              maxLines = 1,
            )
            Icon(
              imageVector = Icons.Rounded.KeyboardArrowDown,
              contentDescription = null,
              tint = if (extraIndicatorsCount > 0) marketColors.accentCyan else marketColors.textSecondary,
              modifier = Modifier.size(14.dp),
            )
          }

          IconButton(
            onClick = {
              val next = if (multiChart.chartStyle == ChartStyle.CANDLES) ChartStyle.AREA else ChartStyle.CANDLES
              onSelectChartStyle(next)
            },
            modifier = Modifier
              .size(34.dp)
              .testTag("multi_chart_style_toggle"),
          ) {
            Icon(
              imageVector = if (multiChart.chartStyle == ChartStyle.CANDLES) {
                Icons.Rounded.CandlestickChart
              } else {
                Icons.Rounded.ShowChart
              },
              contentDescription = "Estilo de gráfico",
              tint = marketColors.accentCyan,
              modifier = Modifier.size(18.dp),
            )
          }

          IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier
              .size(34.dp)
              .testTag("multi_chart_favorite_button"),
          ) {
            Icon(
              imageVector = if (isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
              contentDescription = stringResource(R.string.cd_star_row),
              tint = if (isStarred) marketColors.starGold else marketColors.textSecondary,
              modifier = Modifier.size(18.dp),
            )
          }

          IconButton(
            onClick = onRefresh,
            modifier = Modifier
              .size(34.dp)
              .testTag("multi_chart_refresh_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.cd_refresh),
              tint = marketColors.textSecondary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      MultiChartGridWorkspace(
        multiChart = multiChart,
        customTimeframes = customTimeframes,
        onSelectPage = onSelectPage,
        onSelectSlotTimeframe = onSelectSlotTimeframe,
        onAddCustomTimeframe = onAddCustomTimeframe,
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
      )
    }
  }

  if (showSpecialIndicatorsSheet) {
    MultiChartSpecialIndicatorsSheet(
      emaSlots = multiChart.emaSlots,
      showKoncorde = multiChart.showKoncorde,
      showCipherB = multiChart.showCipherB,
      showBbwp = multiChart.showBbwp,
      onAddEmaSlot = onAddEmaSlot,
      onUpdateEmaSlotPeriod = onUpdateEmaSlotPeriod,
      onUpdateEmaSlotColor = onUpdateEmaSlotColor,
      onRemoveEmaSlot = onRemoveEmaSlot,
      onClearAllAddedIndicators = onClearAllAddedIndicators,
      onToggleKoncorde = onToggleKoncorde,
      onToggleCipherB = onToggleCipherB,
      onToggleBbwp = onToggleBbwp,
      onDismiss = { showSpecialIndicatorsSheet = false },
    )
  }
}

@Composable
internal fun MultiChartGridWorkspace(
  multiChart: MultiTimeframeChartUiState,
  customTimeframes: List<ChartTimeframe>,
  onSelectPage: (Int) -> Unit,
  onSelectSlotTimeframe: (Int, ChartTimeframe) -> Unit,
  onAddCustomTimeframe: (Int, TimeframeUnit) -> ChartTimeframe,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  var pickingSlotIndex by remember { mutableStateOf<Int?>(null) }
  var slideFromRight by remember { mutableStateOf(true) }

  val currentActivePage by rememberUpdatedState(multiChart.activePage)
  val currentOnSelectPage by rememberUpdatedState(onSelectPage)

  fun triggerPageSwipe(direction: Int) {
    slideFromRight = direction < 0
    val nextPage = if (direction > 0) {
      (currentActivePage + 1) % 3
    } else {
      (currentActivePage + 2) % 3
    }
    currentOnSelectPage(nextPage)
  }

  val swipePageModifier = Modifier.pointerInput(Unit) {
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
          triggerPageSwipe(if (dragAccum > 0f) 1 else -1)
        }
      },
    )
  }

  val visiblePaneCount = multiChart.paneCount.coerceIn(2, 4)

  Column(modifier = modifier) {
    val page1Summary = multiChart.panes.take(visiblePaneCount).joinToString("·") { it.timeframe.displayLabel }
    val page2Summary = multiChart.page2Panes.take(visiblePaneCount).joinToString("·") { it.timeframe.displayLabel }
    val page3Summary = multiChart.page3Panes.take(visiblePaneCount).joinToString("·") { it.timeframe.displayLabel }
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(34.dp)
        .background(marketColors.headerBackground)
        .then(swipePageModifier)
        .padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      MultiChartPageTab(
        label = "1 · $page1Summary",
        selected = multiChart.activePage == 0,
        onClick = {
          slideFromRight = false
          onSelectPage(0)
        },
        modifier = Modifier
          .weight(1f)
          .testTag("multi_chart_page_tab_0"),
      )
      MultiChartPageTab(
        label = "2 · $page2Summary",
        selected = multiChart.activePage == 1,
        onClick = {
          slideFromRight = 1 > multiChart.activePage
          onSelectPage(1)
        },
        modifier = Modifier
          .weight(1f)
          .testTag("multi_chart_page_tab_1"),
      )
      MultiChartPageTab(
        label = "3 · $page3Summary",
        selected = multiChart.activePage == 2,
        onClick = {
          slideFromRight = true
          onSelectPage(2)
        },
        modifier = Modifier
          .weight(1f)
          .testTag("multi_chart_page_tab_2"),
      )
    }

    HorizontalDivider(color = marketColors.divider, thickness = 1.dp)

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      AnimatedContent(
        targetState = multiChart.activePage,
        transitionSpec = {
          val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(
            durationMillis = 280,
            easing = FastOutSlowInEasing,
          )
          val fadeSpec = tween<Float>(durationMillis = 180)
          if (slideFromRight) {
            (slideInHorizontally(animationSpec = slideSpec) { fullWidth -> fullWidth } + fadeIn(fadeSpec)) togetherWith
              (slideOutHorizontally(animationSpec = slideSpec) { fullWidth -> -fullWidth } + fadeOut(fadeSpec))
          } else {
            (slideInHorizontally(animationSpec = slideSpec) { fullWidth -> -fullWidth } + fadeIn(fadeSpec)) togetherWith
              (slideOutHorizontally(animationSpec = slideSpec) { fullWidth -> fullWidth } + fadeOut(fadeSpec))
          }
        },
        label = "multi_chart_page_transition",
        modifier = Modifier.fillMaxSize(),
      ) { pageIdx ->
        val pagePanes: List<MultiChartPaneUiState> = when (pageIdx) {
          1 -> multiChart.page2Panes
          2 -> multiChart.page3Panes
          else -> multiChart.panes
        }
        val baseSlot = pageIdx * 4
        when (visiblePaneCount) {
          2 -> {
            Row(modifier = Modifier.fillMaxSize()) {
              pagePanes.getOrNull(0)?.let { pane0 ->
                MultiChartQuadrantPane(
                  pane = pane0,
                  chartStyle = multiChart.chartStyle,
                  onPickTimeframeClick = { pickingSlotIndex = baseSlot },
                  onHeaderSwipePage = { dir -> triggerPageSwipe(dir) },
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                )
              }
              Box(
                modifier = Modifier
                  .width(1.5.dp)
                  .fillMaxHeight()
                  .background(marketColors.divider),
              )
              pagePanes.getOrNull(1)?.let { pane1 ->
                MultiChartQuadrantPane(
                  pane = pane1,
                  chartStyle = multiChart.chartStyle,
                  onPickTimeframeClick = { pickingSlotIndex = baseSlot + 1 },
                  onHeaderSwipePage = { dir -> triggerPageSwipe(dir) },
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                )
              }
            }
          }

          3 -> {
            Row(modifier = Modifier.fillMaxSize()) {
              pagePanes.getOrNull(0)?.let { pane0 ->
                MultiChartQuadrantPane(
                  pane = pane0,
                  chartStyle = multiChart.chartStyle,
                  onPickTimeframeClick = { pickingSlotIndex = baseSlot },
                  onHeaderSwipePage = { dir -> triggerPageSwipe(dir) },
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                )
              }
              Box(
                modifier = Modifier
                  .width(1.5.dp)
                  .fillMaxHeight()
                  .background(marketColors.divider),
              )
              pagePanes.getOrNull(1)?.let { pane1 ->
                MultiChartQuadrantPane(
                  pane = pane1,
                  chartStyle = multiChart.chartStyle,
                  onPickTimeframeClick = { pickingSlotIndex = baseSlot + 1 },
                  onHeaderSwipePage = { dir -> triggerPageSwipe(dir) },
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                )
              }
              Box(
                modifier = Modifier
                  .width(1.5.dp)
                  .fillMaxHeight()
                  .background(marketColors.divider),
              )
              pagePanes.getOrNull(2)?.let { pane2 ->
                MultiChartQuadrantPane(
                  pane = pane2,
                  chartStyle = multiChart.chartStyle,
                  onPickTimeframeClick = { pickingSlotIndex = baseSlot + 2 },
                  onHeaderSwipePage = { dir -> triggerPageSwipe(dir) },
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                )
              }
            }
          }

          else -> {
            Column(modifier = Modifier.fillMaxSize()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(1f),
              ) {
                pagePanes.getOrNull(0)?.let { pane0 ->
                  MultiChartQuadrantPane(
                    pane = pane0,
                    chartStyle = multiChart.chartStyle,
                    onPickTimeframeClick = { pickingSlotIndex = baseSlot },
                    onHeaderSwipePage = { dir -> triggerPageSwipe(dir) },
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight(),
                  )
                }
                Box(
                  modifier = Modifier
                    .width(1.5.dp)
                    .fillMaxHeight()
                    .background(marketColors.divider),
                )
                pagePanes.getOrNull(1)?.let { pane1 ->
                  MultiChartQuadrantPane(
                    pane = pane1,
                    chartStyle = multiChart.chartStyle,
                    onPickTimeframeClick = { pickingSlotIndex = baseSlot + 1 },
                    onHeaderSwipePage = { dir -> triggerPageSwipe(dir) },
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight(),
                  )
                }
              }

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(1.5.dp)
                  .background(marketColors.divider),
              )

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(1f),
              ) {
                pagePanes.getOrNull(2)?.let { pane2 ->
                  MultiChartQuadrantPane(
                    pane = pane2,
                    chartStyle = multiChart.chartStyle,
                    onPickTimeframeClick = { pickingSlotIndex = baseSlot + 2 },
                    onHeaderSwipePage = { dir -> triggerPageSwipe(dir) },
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight(),
                  )
                }
                Box(
                  modifier = Modifier
                    .width(1.5.dp)
                    .fillMaxHeight()
                    .background(marketColors.divider),
                )
                pagePanes.getOrNull(3)?.let { pane3 ->
                  MultiChartQuadrantPane(
                    pane = pane3,
                    chartStyle = multiChart.chartStyle,
                    onPickTimeframeClick = { pickingSlotIndex = baseSlot + 3 },
                    onHeaderSwipePage = { dir -> triggerPageSwipe(dir) },
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight(),
                  )
                }
              }
            }
          }
        }
      }

      Box(
        modifier = Modifier
          .align(Alignment.CenterStart)
          .width(18.dp)
          .fillMaxHeight()
          .then(swipePageModifier)
          .testTag("multi_chart_left_swipe_edge"),
      )
    }
  }

  val activeSlotIndex = pickingSlotIndex
  if (activeSlotIndex != null) {
    val activePane = when {
      activeSlotIndex < 4 -> multiChart.panes.getOrNull(activeSlotIndex)
      activeSlotIndex < 8 -> multiChart.page2Panes.getOrNull(activeSlotIndex - 4)
      else -> multiChart.page3Panes.getOrNull(activeSlotIndex - 8)
    }
    if (activePane != null) {
      SlotTimeframePickerSheet(
        slotIndex = activeSlotIndex,
        currentTimeframe = activePane.timeframe,
        customTimeframes = customTimeframes,
        onSelectTimeframe = { tf ->
          onSelectSlotTimeframe(activeSlotIndex, tf)
          pickingSlotIndex = null
        },
        onAddCustomTimeframe = onAddCustomTimeframe,
        onDismiss = { pickingSlotIndex = null },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MultiChartSpecialIndicatorsSheet(
  emaSlots: List<EmaSlotConfig>,
  showKoncorde: Boolean,
  showCipherB: Boolean,
  showBbwp: Boolean,
  onAddEmaSlot: () -> Unit,
  onUpdateEmaSlotPeriod: (String, Int) -> Unit,
  onUpdateEmaSlotColor: (String, Long) -> Unit,
  onRemoveEmaSlot: (String) -> Unit,
  onClearAllAddedIndicators: () -> Unit,
  onToggleKoncorde: () -> Unit,
  onToggleCipherB: () -> Unit,
  onToggleBbwp: () -> Unit,
  onDismiss: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = marketColors.headerBackground,
    contentColor = marketColors.textPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 600.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Indicadores del gráfico",
            color = marketColors.textPrimary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
          )
          Text(
            text = "AO + ADX activos · Cambios aplicados a todos los cuadrantes",
            color = marketColors.textSecondary,
            fontFamily = InterFontFamily,
            fontSize = 11.5.sp,
          )
        }
        TextButton(onClick = onDismiss) {
          Text(
            text = stringResource(R.string.done),
            color = marketColors.accentCyan,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
          )
        }
      }

      val addedCount = emaSlots.size +
        (if (showKoncorde) 1 else 0) +
        (if (showCipherB) 1 else 0) +
        (if (showBbwp) 1 else 0)

      ClearAllIndicatorsButton(
        addedCount = addedCount,
        onClick = onClearAllAddedIndicators,
        testTagName = "multi_chart_clear_all_indicators_button",
      )

      // Section 1: Overlay EMAs (up to 4 with custom periods, shared across all charts)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "SOBRE EL GRÁFICO",
          color = marketColors.textMuted,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.5.sp,
          letterSpacing = 0.7.sp,
        )
        EmaManagerSection(
          emaSlots = emaSlots,
          onAddEmaSlot = onAddEmaSlot,
          onUpdateEmaSlotPeriod = onUpdateEmaSlotPeriod,
          onUpdateEmaSlotColor = onUpdateEmaSlotColor,
          onRemoveEmaSlot = onRemoveEmaSlot,
        )
      }

      HorizontalDivider(color = marketColors.divider, thickness = 1.dp)

      // Section 2: Lower Oscillator Panels
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "PANELES INFERIORES",
          color = marketColors.textMuted,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.5.sp,
          letterSpacing = 0.7.sp,
        )

        SpecialIndicatorToggleCard(
          title = "Koncorde 2.0",
          subtitle = "Tendencia marrón, media roja, manos débiles y manos fuertes",
          accentColor = androidx.compose.ui.graphics.Color(0xFF00DDF5),
          enabled = showKoncorde,
          onClick = onToggleKoncorde,
          testTagName = "multi_chart_koncorde_toggle",
        )

        SpecialIndicatorToggleCard(
          title = "VuManChu Cipher B + Divergences",
          subtitle = "WaveTrend azul, flujo MFI verde/rojo, Stoch RSI y divergencias",
          accentColor = androidx.compose.ui.graphics.Color(0xFF6EA8FE),
          enabled = showCipherB,
          onClick = onToggleCipherB,
          testTagName = "multi_chart_cipher_b_toggle",
        )

        SpecialIndicatorToggleCard(
          title = "Bollinger Band Width Percentile (BBWP)",
          subtitle = "Percentil de volatilidad (0–100) con espectro y barras extremas",
          accentColor = androidx.compose.ui.graphics.Color(0xFFFF9100),
          enabled = showBbwp,
          onClick = onToggleBbwp,
          testTagName = "multi_chart_bbwp_toggle",
        )
      }

      Spacer(modifier = Modifier.height(18.dp))
    }
  }
}

@Composable
private fun SpecialIndicatorToggleCard(
  title: String,
  subtitle: String,
  accentColor: androidx.compose.ui.graphics.Color,
  enabled: Boolean,
  onClick: () -> Unit,
  testTagName: String,
) {
  val marketColors = LocalMarketColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(if (enabled) accentColor.copy(alpha = 0.14f) else marketColors.tabSurface)
      .border(
        1.dp,
        if (enabled) accentColor else marketColors.border,
        RoundedCornerShape(8.dp),
      )
      .clickable { onClick() }
      .padding(horizontal = 12.dp, vertical = 11.dp)
      .testTag(testTagName),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        color = if (enabled) accentColor else marketColors.textPrimary,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        color = marketColors.textSecondary,
        fontFamily = InterFontFamily,
        fontSize = 11.5.sp,
      )
    }
    Spacer(modifier = Modifier.width(10.dp))
    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(5.dp))
        .background(if (enabled) marketColors.lossPill else accentColor)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
      Text(
        text = if (enabled) "Quitar" else "+ Añadir",
        color = if (enabled) marketColors.textPrimary else androidx.compose.ui.graphics.Color(0xFF071318),
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
      )
    }
  }
}

@Composable
private fun MultiChartPageTab(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val marketColors = LocalMarketColors.current
  Box(
    modifier = modifier
      .fillMaxHeight()
      .clip(RoundedCornerShape(5.dp))
      .background(if (selected) marketColors.accentCyanTint else marketColors.background.copy(alpha = 0.6f))
      .border(
        1.dp,
        if (selected) marketColors.accentCyan else marketColors.border,
        RoundedCornerShape(5.dp),
      )
      .clickable { onClick() }
      .padding(horizontal = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = if (selected) marketColors.accentCyan else marketColors.textSecondary,
      fontFamily = InterFontFamily,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      fontSize = 9.5.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SlotTimeframePickerSheet(
  slotIndex: Int,
  currentTimeframe: ChartTimeframe,
  customTimeframes: List<ChartTimeframe>,
  onSelectTimeframe: (ChartTimeframe) -> Unit,
  onAddCustomTimeframe: (Int, TimeframeUnit) -> ChartTimeframe,
  onDismiss: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var customAmountText by remember { mutableStateOf("2") }
  var selectedUnit by remember { mutableStateOf(TimeframeUnit.MINUTES) }

  val pageNumber = (slotIndex / 4) + 1
  val chartNumberInPage = (slotIndex % 4) + 1

  val allTimeframes = remember(customTimeframes) {
    (ChartTimeframe.presets + customTimeframes)
      .distinctBy { it.apiValue }
      .sortedWith(compareBy<ChartTimeframe> { it.secondsPerCandle }.thenBy { it.apiValue })
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = marketColors.headerBackground,
    contentColor = marketColors.textPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 540.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 14.dp, vertical = 4.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Pág. $pageNumber · Gráfico $chartNumberInPage",
          color = marketColors.textPrimary,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp,
        )
        TextButton(onClick = onDismiss) {
          Text(
            text = stringResource(R.string.cancel),
            color = marketColors.textSecondary,
            fontFamily = InterFontFamily,
          )
        }
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        allTimeframes.forEach { tf ->
          val isSelected = tf.apiValue == currentTimeframe.apiValue
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(if (isSelected) marketColors.accentCyanTint else marketColors.tabSurface)
              .border(
                1.dp,
                if (isSelected) marketColors.accentCyan else marketColors.border,
                RoundedCornerShape(6.dp),
              )
              .clickable { onSelectTimeframe(tf) }
              .padding(horizontal = 12.dp, vertical = 8.dp)
              .testTag("multi_tf_option_${tf.apiValue}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (isSelected) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = marketColors.accentCyan,
                modifier = Modifier.size(14.dp),
              )
            }
            Text(
              text = tf.displayLabel,
              color = if (isSelected) marketColors.accentCyan else marketColors.textPrimary,
              fontFamily = InterFontFamily,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              fontSize = 13.sp,
            )
          }
        }
      }

      // Custom timeframe builder so any custom duration can also be applied to this quadrant
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(8.dp))
          .background(marketColors.tabSurface)
          .border(1.dp, marketColors.border, RoundedCornerShape(8.dp))
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Temporalidad personalizada",
          color = marketColors.accentCyan,
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 12.5.sp,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = customAmountText,
            onValueChange = { input ->
              customAmountText = input.filter { it.isDigit() }.take(3)
            },
            singleLine = true,
            label = { Text("Cant.", fontSize = 11.sp) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = marketColors.accentCyan,
              unfocusedBorderColor = marketColors.border,
              focusedTextColor = marketColors.textPrimary,
              unfocusedTextColor = marketColors.textPrimary,
            ),
            modifier = Modifier
              .width(84.dp)
              .testTag("multi_custom_tf_amount_input"),
          )

          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            val units = listOf(
              TimeframeUnit.SECONDS to "Seg",
              TimeframeUnit.MINUTES to "Min",
              TimeframeUnit.HOURS to "Hrs",
              TimeframeUnit.DAYS to "D",
              TimeframeUnit.WEEKS to "S",
            )
            units.forEach { (unit, label) ->
              val unitSelected = selectedUnit == unit
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(5.dp))
                  .background(if (unitSelected) marketColors.accentCyanTint else marketColors.background)
                  .border(
                    1.dp,
                    if (unitSelected) marketColors.accentCyan else marketColors.border,
                    RoundedCornerShape(5.dp),
                  )
                  .clickable { selectedUnit = unit }
                  .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  color = if (unitSelected) marketColors.accentCyan else marketColors.textSecondary,
                  fontFamily = InterFontFamily,
                  fontWeight = if (unitSelected) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 11.sp,
                )
              }
            }
          }
        }

        val parsedAmt = customAmountText.toIntOrNull()?.coerceIn(1, 999) ?: 0
        Button(
          onClick = {
            if (parsedAmt > 0) {
              val created = onAddCustomTimeframe(parsedAmt, selectedUnit)
              onSelectTimeframe(created)
            }
          },
          enabled = parsedAmt > 0,
          colors = ButtonDefaults.buttonColors(
            containerColor = marketColors.accentCyan,
            contentColor = marketColors.headerBackground,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("multi_create_custom_tf_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (parsedAmt > 0) {
              "Usar ${parsedAmt}${selectedUnit.displaySuffix} en Pág. $pageNumber · Gráfico $chartNumberInPage"
            } else {
              "Ingresa un número válido"
            },
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}
