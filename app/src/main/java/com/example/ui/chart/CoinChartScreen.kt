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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Addchart
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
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
import com.example.data.model.TimeframeUnit
import com.example.data.model.formatCompactVolume
import com.example.data.model.formatNumericPrice
import com.example.ui.screener.CoinAvatar
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.RobotoMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CoinChartScreen(
  coin: MarketCoin,
  candles: List<KlineCandle>,
  computedIndicators: List<ComputedIndicator>,
  allIndicators: List<IndicatorConfig>,
  quickTimeframes: List<ChartTimeframe>,
  customTimeframes: List<ChartTimeframe>,
  timeframe: ChartTimeframe,
  chartStyle: ChartStyle,
  activeDrawingTool: DrawingTool,
  drawings: List<ChartDrawing>,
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
  onUpdateRuler: (ChartDrawing?) -> Unit,
  onUndoDrawing: () -> Unit,
  onClearDrawings: () -> Unit,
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
        .padding(innerPadding),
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

          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(marketColors.accentCyanTint)
              .border(1.dp, marketColors.accentCyan, CircleShape)
              .clickable { showIndicatorsSheet = true }
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .testTag("open_indicators_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Addchart,
              contentDescription = null,
              tint = marketColors.accentCyan,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "${stringResource(R.string.indicators_button)} (${allIndicators.count { it.visible }})",
              color = marketColors.accentCyan,
              fontFamily = InterFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 11.5.sp,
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
                val maxOffset = (candles.size - visibleCount).coerceAtLeast(0)
                panOffsetFromEnd = (panOffsetFromEnd + 12).coerceAtMost(maxOffset)
              },
            )
            MiniNavIcon(
              icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "Mover adelante",
              onClick = {
                panOffsetFromEnd = (panOffsetFromEnd - 12).coerceAtLeast(0)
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

        // Drawing Tools & Ruler Bar
        DrawingToolsToolbar(
          activeTool = activeDrawingTool,
          drawingCount = drawings.size,
          hasActiveRuler = activeRuler != null,
          onSelectTool = onSelectDrawingTool,
          onUndo = onUndoDrawing,
          onClear = onClearDrawings,
        )

        HorizontalDivider(color = marketColors.divider, thickness = 1.dp)

        // Multi-Pane Modifiable Chart Canvas
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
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
                drawings = drawings,
                activeRuler = activeRuler,
                onVisibleCountChange = { next ->
                  visibleCount = next.coerceIn(5, candles.size.coerceAtLeast(20))
                },
                onPanOffsetChange = { next ->
                  val maxOffset = (candles.size - visibleCount).coerceAtLeast(0)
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
                onCreateDrawing = onCreateDrawing,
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
        }
      }
    }
  }

  ChartModalsHost(
    timeframe = timeframe,
    allIndicators = allIndicators,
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
      onAddIndicator = { type ->
        val created = onAddIndicator(type)
        onEditIndicator(created)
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
private fun DrawingToolsToolbar(
  activeTool: DrawingTool,
  drawingCount: Int,
  hasActiveRuler: Boolean,
  onSelectTool: (DrawingTool) -> Unit,
  onUndo: () -> Unit,
  onClear: () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(marketColors.background)
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 8.dp, vertical = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    DrawingTool.entries.forEach { tool ->
      val selected = tool == activeTool
      val icon = drawingToolIcon(tool)
      val bgColor = if (selected) marketColors.accentCyanTint else marketColors.tabSurface
      val borderColor = if (selected) marketColors.accentCyan else marketColors.border
      val contentColor = if (selected) marketColors.accentCyan else marketColors.textSecondary

      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(bgColor)
          .border(1.dp, borderColor, CircleShape)
          .clickable { onSelectTool(tool) }
          .padding(horizontal = 9.dp, vertical = 4.dp)
          .testTag("tool_${tool.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = tool.labelEs,
          tint = contentColor,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = tool.labelEs,
          color = contentColor,
          fontFamily = InterFontFamily,
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
          fontSize = 11.sp,
          maxLines = 1,
        )
      }
    }

    if (drawingCount > 0 || hasActiveRuler) {
      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(marketColors.tabSurface)
          .border(1.dp, marketColors.border, CircleShape)
          .clickable { onUndo() }
          .padding(horizontal = 8.dp, vertical = 4.dp)
          .testTag("drawing_undo_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.Undo,
          contentDescription = "Deshacer trazo",
          tint = marketColors.textPrimary,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = "Deshacer",
          color = marketColors.textPrimary,
          fontFamily = InterFontFamily,
          fontSize = 11.sp,
        )
      }

      Row(
        modifier = Modifier
          .clip(CircleShape)
          .background(marketColors.lossPill.copy(alpha = 0.16f))
          .border(1.dp, marketColors.lossPill.copy(alpha = 0.55f), CircleShape)
          .clickable { onClear() }
          .padding(horizontal = 8.dp, vertical = 4.dp)
          .testTag("drawing_clear_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteSweep,
          contentDescription = "Limpiar trazos",
          tint = marketColors.lossPill,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = if (drawingCount > 0) "Limpiar ($drawingCount)" else "Limpiar",
          color = marketColors.lossPill,
          fontFamily = InterFontFamily,
          fontSize = 11.sp,
        )
      }
    }
  }
}

internal fun drawingToolIcon(tool: DrawingTool): androidx.compose.ui.graphics.vector.ImageVector {
  return when (tool) {
    DrawingTool.PAN -> Icons.Rounded.OpenWith
    DrawingTool.ZOOM -> Icons.Rounded.ZoomIn
    DrawingTool.RULER -> Icons.Rounded.Straighten
    DrawingTool.TREND_LINE -> Icons.Rounded.Timeline
    DrawingTool.HORIZONTAL_LINE -> Icons.Rounded.HorizontalRule
    DrawingTool.RAY -> Icons.Rounded.TrendingUp
    DrawingTool.RECTANGLE -> Icons.Rounded.CropSquare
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
