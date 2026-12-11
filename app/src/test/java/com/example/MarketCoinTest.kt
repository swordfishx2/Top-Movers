package com.example

import com.example.data.model.BinanceSymbolParser
import com.example.data.model.IndicatorConfig
import com.example.data.model.IndicatorSeries
import com.example.data.model.IndicatorType
import com.example.data.model.KlineCandle
import com.example.data.model.formatBinancePrice
import com.example.data.model.formatCompactVolume
import com.example.data.model.formatNumericPrice
import com.example.data.remote.BitunixTickerDto
import com.example.data.repository.MarketRepository
import com.example.domain.IndicatorCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketCoinTest {

  @Test
  fun parseBinanceSymbols_extractsBaseAndQuote() {
    assertEquals("IOST" to "USDT", BinanceSymbolParser.parse("IOSTUSDT"))
    assertEquals("RAY" to "USDT", BinanceSymbolParser.parse("RAYUSDT"))
    assertEquals("BTC" to "FDUSD", BinanceSymbolParser.parse("BTCFDUSD"))
  }

  @Test
  fun formatBinancePrice_matchesReferenceStyle() {
    assertEquals("0.001614", formatBinancePrice("0.00161400", 0.001614))
    assertEquals("1.3618", formatBinancePrice("1.36180000", 1.3618))
    assertEquals("1 261.20", formatBinancePrice("1261.20000000", 1261.2))
    assertEquals("4.964", formatBinancePrice("4.96400000", 4.964))
    assertEquals("1 261.20", formatNumericPrice(1261.2))
  }

  @Test
  fun formatCompactVolume_matchesReferenceStyle() {
    assertEquals("20.45M", formatCompactVolume(20_450_000.0))
    assertEquals("321.4M", formatCompactVolume(321_400_000.0))
    assertEquals("896.98K", formatCompactVolume(896_980.0))
  }

  @Test
  fun mapBitunixTickers_computes24hGainPercent() {
    val repo = MarketRepository()
    val coins = repo.mapBitunixTickers(
      listOf(
        BitunixTickerDto(
          symbol = "SOLUSDT",
          lastPrice = "150.0",
          open = "100.0",
          high = "155.0",
          low = "99.0",
          quoteVol = "25000000.0",
        ),
      ),
    )
    assertEquals(1, coins.size)
    assertEquals("SOL", coins[0].baseAsset)
    assertEquals("USDT", coins[0].quoteAsset)
    assertEquals(50.0, coins[0].priceChangePercent, 1e-6)
  }

  @Test
  fun aggregateCandles_builds5SecondBarsFrom1SecondBars() {
    val repo = MarketRepository()
    val oneSec = (0 until 10).map { i ->
      val t = 1_700_000_000_000L + i * 1000L
      KlineCandle(
        openTimeMillis = t,
        open = 100.0 + i,
        high = 102.0 + i,
        low = 99.0 + i,
        close = 101.0 + i,
        volume = 10.0,
        closeTimeMillis = t + 999L,
      )
    }
    val fiveSec = repo.aggregateCandles(oneSec, 5)
    assertEquals(2, fiveSec.size)
    assertEquals(100.0, fiveSec[0].open, 1e-6)
    assertEquals(106.0, fiveSec[0].high, 1e-6)
    assertEquals(99.0, fiveSec[0].low, 1e-6)
    assertEquals(105.0, fiveSec[0].close, 1e-6)
    assertEquals(50.0, fiveSec[0].volume, 1e-6)
  }

  @Test
  fun indicatorCalculator_computesDefaultAoAndAdx() {
    val candles = (0 until 60).map { i ->
      val base = 100.0 + i * 0.5
      KlineCandle(
        openTimeMillis = 1_700_000_000_000L + i * 60_000L,
        open = base,
        high = base + 2.0,
        low = base - 1.0,
        close = base + 1.2,
        volume = 1000.0 + i * 10,
        closeTimeMillis = 1_700_000_059_999L + i * 60_000L,
      )
    }
    val computed = IndicatorCalculator.computeAll(candles, IndicatorConfig.defaultIndicators)
    assertEquals(2, computed.size)
    assertEquals(IndicatorType.AO, computed[0].config.type)
    assertEquals(IndicatorType.ADX, computed[1].config.type)

    val aoHist = computed[0].series.first() as IndicatorSeries.Histogram
    assertNotNull(aoHist.values.last())
    assertTrue((aoHist.values.last() ?: 0.0) > 0.0)

    val adxLine = computed[1].series.first() as IndicatorSeries.Line
    assertNotNull(adxLine.values.last())

    // AO and ADX share the exact same default paneGroup so they render together in 1 panel
    assertEquals(
      IndicatorConfig.defaultIndicators[0].paneGroup,
      IndicatorConfig.defaultIndicators[1].paneGroup,
    )
  }

  @Test
  fun chartTimeframe_createsAndParsesAnyCustomTimeframe() {
    val custom7s = com.example.data.model.ChartTimeframe.createCustom(7, com.example.data.model.TimeframeUnit.SECONDS)
    assertEquals("7s", custom7s.apiValue)
    assertEquals("7s", custom7s.displayLabel)
    assertEquals(7, custom7s.secondsPerCandle)
    assertTrue(custom7s.isSeconds)
    assertTrue(custom7s.isCustom)

    val custom45m = com.example.data.model.ChartTimeframe.fromApiValue("45m")
    assertNotNull(custom45m)
    assertEquals("45m", custom45m!!.displayLabel)
    assertEquals(2700, custom45m.secondsPerCandle)
    assertTrue(custom45m.isCustom)

    val custom3h = com.example.data.model.ChartTimeframe.fromApiValue("3h")
    assertNotNull(custom3h)
    assertEquals("3H", custom3h!!.displayLabel)
    assertEquals(10800, custom3h.secondsPerCandle)
  }

  @Test
  fun aggregateCandles_buildsCustom7MinuteBarsFrom1MinuteBars() {
    val repo = MarketRepository()
    val startAligned = 420_000L * 4_000_000L // exact multiple of 7m (420_000ms)
    val oneMin = (0 until 14).map { i ->
      val t = startAligned + i * 60_000L
      KlineCandle(
        openTimeMillis = t,
        open = 10.0 + i,
        high = 12.0 + i,
        low = 9.0 + i,
        close = 11.0 + i,
        volume = 100.0,
        closeTimeMillis = t + 59_999L,
      )
    }
    val sevenMin = repo.aggregateCandles(oneMin, 7 * 60)
    assertEquals(2, sevenMin.size)
    assertEquals(700.0, sevenMin[0].volume, 1e-6)
    assertEquals(10.0, sevenMin[0].open, 1e-6)
    assertEquals(17.0, sevenMin[0].close, 1e-6)
  }

  @Test
  fun changeWindow_exposes1h4h24hAndDrawingToolExcludesCursorAndFibonacci() {
    assertEquals(
      listOf("1H", "4H", "24H"),
      com.example.data.model.ChangeWindow.entries.map { it.label },
    )
    val toolLabels = com.example.data.model.DrawingTool.entries.map { it.labelEs }
    assertTrue("Mover" in toolLabels)
    assertTrue("Zoom" in toolLabels)
    assertTrue("Regla" in toolLabels)
    assertTrue("Cursor" !in toolLabels)
    assertTrue("Fibonacci" !in toolLabels)
  }

  @Test
  fun customTimeframes_sortChronologicallyAndComputeAoAdxOn7mCandles() {
    val m6 = com.example.data.model.ChartTimeframe.createCustom(6, com.example.data.model.TimeframeUnit.MINUTES)
    val m7 = com.example.data.model.ChartTimeframe.createCustom(7, com.example.data.model.TimeframeUnit.MINUTES)
    val m8 = com.example.data.model.ChartTimeframe.createCustom(8, com.example.data.model.TimeframeUnit.MINUTES)
    val unsorted = listOf(
      com.example.data.model.ChartTimeframe.M15,
      m8,
      com.example.data.model.ChartTimeframe.M1,
      m7,
      com.example.data.model.ChartTimeframe.M5,
      m6,
    )
    val sortedLabels = unsorted
      .distinctBy { it.apiValue }
      .sortedWith(compareBy<com.example.data.model.ChartTimeframe> { it.secondsPerCandle }.thenBy { it.apiValue })
      .map { it.displayLabel }
    assertEquals(listOf("1m", "5m", "6m", "7m", "8m", "15m"), sortedLabels)

    val repo = MarketRepository()
    val startAligned = 420_000L * 4_000_000L
    val oneMinBars = (0 until 770).map { i ->
      val t = startAligned + i * 60_000L
      val price = 100.0 + i * 0.1
      KlineCandle(
        openTimeMillis = t,
        open = price,
        high = price + 1.5,
        low = price - 0.8,
        close = price + 0.6,
        volume = 50.0,
        closeTimeMillis = t + 59_999L,
      )
    }
    val sevenMinBars = repo.aggregateCandles(oneMinBars, m7.secondsPerCandle)
    assertTrue(sevenMinBars.size >= 100)

    val computed = IndicatorCalculator.computeAll(sevenMinBars, IndicatorConfig.defaultIndicators)
    val aoHist = computed[0].series.first() as IndicatorSeries.Histogram
    val adxLine = computed[1].series.first() as IndicatorSeries.Line
    assertTrue(aoHist.values.count { it != null } >= 50)
    assertTrue(adxLine.values.count { it != null } >= 50)
  }

  @Test
  fun oneMillionPriority_placesOver1MCoinsFirstAndFormatsPlusSign() {
    val lowVolJump = com.example.data.model.MarketCoin(
      symbol = "BANUSDT",
      baseAsset = "BAN",
      quoteAsset = "USDT",
      rawLastPrice = "0.05816",
      lastPrice = 0.05816,
      quoteVolume = 867_120.0,
      priceChangePercent = 200.0,
    )
    val highVolGainer = com.example.data.model.MarketCoin(
      symbol = "IOTXUSDT",
      baseAsset = "IOTX",
      quoteAsset = "USDT",
      rawLastPrice = "0.004248",
      lastPrice = 0.004248,
      quoteVolume = 13_440_000.0,
      priceChangePercent = 121.25,
    )
    val secondHighVol = com.example.data.model.MarketCoin(
      symbol = "ALLOUSDT",
      baseAsset = "ALLO",
      quoteAsset = "USDT",
      rawLastPrice = "0.16710",
      lastPrice = 0.16710,
      quoteVolume = 4_560_000.0,
      priceChangePercent = 58.96,
    )
    assertEquals("+121.25%", highVolGainer.formattedChangePercent)

    val ranked = listOf(lowVolJump, secondHighVol, highVolGainer).sortedWith(
      compareByDescending<com.example.data.model.MarketCoin> { it.quoteVolume >= 1_000_000.0 }
        .thenByDescending { it.priceChangePercent },
    )
    assertEquals(listOf("IOTXUSDT", "ALLOUSDT", "BANUSDT"), ranked.map { it.symbol })
  }

  @Test
  fun volumeFilterMode_separatesOver1MAndUnder1MCoins() {
    val over = com.example.data.model.MarketCoin(
      symbol = "IOTXUSDT",
      baseAsset = "IOTX",
      quoteAsset = "USDT",
      rawLastPrice = "0.004248",
      lastPrice = 0.004248,
      quoteVolume = 13_440_000.0,
      priceChangePercent = 121.25,
    )
    val under = com.example.data.model.MarketCoin(
      symbol = "BANUSDT",
      baseAsset = "BAN",
      quoteAsset = "USDT",
      rawLastPrice = "0.05816",
      lastPrice = 0.05816,
      quoteVolume = 867_120.0,
      priceChangePercent = 22.0,
    )
    val all = listOf(over, under)
    val overFiltered = all.filter { it.quoteVolume >= 1_000_000.0 }
    val underFiltered = all.filter { it.quoteVolume < 1_000_000.0 }
    assertEquals(listOf("IOTXUSDT"), overFiltered.map { it.symbol })
    assertEquals(listOf("BANUSDT"), underFiltered.map { it.symbol })
    assertEquals(3, com.example.data.model.VolumeFilterMode.entries.size)
  }

  @Test
  fun multiChartDefaults_use1m5m15m1hAndSingleWhiteAdxLineWithAo() {
    val defaults = com.example.data.preferences.FavoritesRepository.defaultMultiChartTimeframes
    assertEquals(listOf("1m", "5m", "15m", "1h"), defaults.map { it.apiValue })

    val parsedDefault = com.example.data.preferences.FavoritesRepository.parseMultiChartSlots(null)
    assertEquals(listOf("1m", "5m", "15m", "1h"), parsedDefault.map { it.apiValue })

    val customParsed = com.example.data.preferences.FavoritesRepository.parseMultiChartSlots("1m,5m,15m,4h")
    assertEquals(listOf("1m", "5m", "15m", "4h"), customParsed.map { it.apiValue })

    val candles = (0 until 60).map { i ->
      val price = 50.0 + i * 0.4
      KlineCandle(
        openTimeMillis = 1_700_000_000_000L + i * 60_000L,
        open = price,
        high = price + 1.0,
        low = price - 0.5,
        close = price + 0.5,
        volume = 100.0,
        closeTimeMillis = 1_700_000_059_999L + i * 60_000L,
      )
    }
    val computed = IndicatorCalculator.computeAll(candles, IndicatorConfig.defaultIndicators)
    assertEquals(2, computed.size)

    val aoHist = computed[0].series.first() as IndicatorSeries.Histogram
    assertEquals(0xFF00A896, aoHist.positiveRisingColor)
    assertEquals(0xFF00A896, aoHist.negativeRisingColor)
    assertEquals(0xFFF23645, aoHist.positiveFallingColor)
    assertEquals(0xFFF23645, aoHist.negativeFallingColor)
    assertNotNull(aoHist.values.last())

    val adxComputed = computed[1]
    assertEquals(1, adxComputed.series.size)
    val adxLine = adxComputed.series.first() as IndicatorSeries.Line
    assertEquals("ADX", adxLine.name)
    assertEquals(0xFFFFFFFF, adxLine.colorHex)
    assertEquals(null, adxComputed.fixedRange)
    assertNotNull(adxLine.values.last())
  }

  @Test
  fun multiChartPage2Defaults_andCustomSlotParsing() {
    val page2Defaults = com.example.data.preferences.FavoritesRepository.defaultMultiChartPage2Timeframes
    assertEquals(listOf("30m", "4h", "1d", "1w"), page2Defaults.map { it.apiValue })

    val parsedDefault = com.example.data.preferences.FavoritesRepository.parseMultiChartSlots(
      raw = null,
      defaults = page2Defaults,
    )
    assertEquals(listOf("30m", "4h", "1d", "1w"), parsedDefault.map { it.apiValue })

    val parsedCustom = com.example.data.preferences.FavoritesRepository.parseMultiChartSlots(
      raw = "3m,15m,2h,1d",
      defaults = page2Defaults,
    )
    assertEquals(listOf("3m", "15m", "2h", "1d"), parsedCustom.map { it.apiValue })

    val parsedPartial = com.example.data.preferences.FavoritesRepository.parseMultiChartSlots(
      raw = "2h,invalid",
      defaults = page2Defaults,
    )
    assertEquals(listOf("2h", "4h", "1d", "1w"), parsedPartial.map { it.apiValue })

    val page3Defaults = com.example.data.preferences.FavoritesRepository.defaultMultiChartPage3Timeframes
    assertEquals(listOf("2h", "6h", "12h", "3d"), page3Defaults.map { it.apiValue })
    val parsedPage3 = com.example.data.preferences.FavoritesRepository.parseMultiChartSlots(
      raw = "3m,10m,1h,4h",
      defaults = page3Defaults,
    )
    assertEquals(listOf("3m", "10m", "1h", "4h"), parsedPage3.map { it.apiValue })
  }

  @Test
  fun koncorde20_computesVerdeMarronAzulAndRedMedia() {
    val candles = (0 until 100).map { i ->
      val wave = kotlin.math.sin(i * 0.25) * 4.0
      val base = 100.0 + i * 0.3 + wave
      val vol = 1000.0 + (if (i % 2 == 0) 450.0 else -250.0) + (i % 5) * 120.0
      KlineCandle(
        openTimeMillis = 1_700_000_000_000L + i * 60_000L,
        open = base,
        high = base + 1.8,
        low = base - 1.4,
        close = base + if (i % 3 == 0) -0.7 else 0.9,
        volume = vol,
        closeTimeMillis = 1_700_000_059_999L + i * 60_000L,
      )
    }
    val config = IndicatorConfig(
      id = "test_koncorde",
      type = IndicatorType.KONCORDE,
    )
    val computed = IndicatorCalculator.compute(candles, config)
    assertEquals(6, computed.series.size)
    assertEquals(listOf(0.0, 50.0), computed.referenceLevels)

    val verde = computed.series[0] as IndicatorSeries.Area
    val marronLine = computed.series[3] as IndicatorSeries.Line
    val azul = computed.series[4] as IndicatorSeries.Area
    val media = computed.series[5] as IndicatorSeries.Line

    assertEquals("V", verde.name)
    assertEquals(0xFF39B54A, verde.fillColorHex)
    assertEquals("M", marronLine.name)
    assertEquals("A", azul.name)
    assertEquals(0xFF00DDF5, azul.fillColorHex)
    assertEquals("Med", media.name)
    assertEquals(0xFFD92B2B, media.colorHex)

    assertNotNull(verde.values.last())
    assertNotNull(marronLine.values.last())
    assertNotNull(azul.values.last())
    assertNotNull(media.values.last())
    assertTrue(verde.values.count { it != null } >= 60)
    assertTrue(azul.values.count { it != null } >= 70)
    assertTrue(media.values.count { it != null } >= 50)
  }

  @Test
  fun vmcCipherB_computesWaveTrendMfiStochRsiCrossesAndRibbon() {
    val candles = (0 until 140).map { i ->
      val wave = kotlin.math.sin(i * 0.22) * 8.0 + kotlin.math.cos(i * 0.08) * 3.0
      val base = 100.0 + wave + i * 0.05
      val bullish = kotlin.math.sin(i * 0.16) >= 0.0
      val open = if (bullish) base - 1.2 else base + 1.2
      val close = if (bullish) base + 1.4 else base - 1.4
      KlineCandle(
        openTimeMillis = 1_700_000_000_000L + i * 60_000L,
        open = open,
        high = maxOf(open, close) + 0.9,
        low = minOf(open, close) - 0.9,
        close = close,
        volume = 1200.0 + (i % 7) * 180.0,
        closeTimeMillis = 1_700_000_059_999L + i * 60_000L,
      )
    }
    val config = IndicatorConfig(
      id = "test_vmc_cipher_b",
      type = IndicatorType.VMC_CIPHER_B,
    )
    val computed = IndicatorCalculator.compute(candles, config)
    assertEquals(11, computed.series.size)
    assertEquals(listOf(-60.0, 0.0, 60.0, 100.0), computed.referenceLevels)

    val wt1 = computed.series[0] as IndicatorSeries.Area
    val wt2 = computed.series[1] as IndicatorSeries.Area
    val mfiPos = computed.series[2] as IndicatorSeries.Area
    val mfiNeg = computed.series[3] as IndicatorSeries.Area
    val stochD = computed.series[4] as IndicatorSeries.Line
    val stochK = computed.series[5] as IndicatorSeries.Line
    val bullCross = computed.series[6] as IndicatorSeries.Dots
    val bearCross = computed.series[7] as IndicatorSeries.Dots
    val ribbon = computed.series[10] as IndicatorSeries.BottomRibbon

    assertEquals("WT1", wt1.name)
    assertEquals("WT2", wt2.name)
    assertEquals("SRSI", stochK.name)
    assertEquals(0xFF2563D8, wt2.fillColorHex)
    assertEquals(0xFFEB7D24, stochK.colorHex)
    assertEquals(0xFF5B3A99, stochD.colorHex)

    assertNotNull(wt1.values.last())
    assertNotNull(wt2.values.last())
    assertNotNull(stochK.values.last())
    assertTrue(wt1.values.count { it != null } >= 100)
    assertTrue(mfiPos.values.any { (it ?: 0.0) > 0.0 })
    assertTrue(mfiNeg.values.any { (it ?: 0.0) < 0.0 })
    assertTrue(bullCross.values.any { it != null })
    assertTrue(bearCross.values.any { it != null })
    assertTrue(ribbon.values.any { it == true })
    assertTrue(ribbon.values.any { it == false })
  }

  @Test
  fun bbwp_computesPercentileAndTriggersHighAndLowExtremeBars() {
    val candles = (0 until 120).map { i ->
      // Low-volatility flat phase (0..35), moderate wave (36..75), sudden volatility spike (76..95), then tight squeeze (96..119)
      val offset = when {
        i < 35 -> kotlin.math.sin(i * 0.4) * 1.2
        i < 75 -> kotlin.math.sin(i * 0.35) * 3.0
        i < 95 -> kotlin.math.sin(i * 0.7) * 18.0
        else -> kotlin.math.sin(i * 0.2) * 0.15
      }
      val close = 100.0 + offset
      KlineCandle(
        openTimeMillis = 1_700_000_000_000L + i * 60_000L,
        open = close - 0.1,
        high = close + 0.5,
        low = close - 0.5,
        close = close,
        volume = 1000.0,
        closeTimeMillis = 1_700_000_059_999L + i * 60_000L,
      )
    }
    val config = IndicatorConfig(
      id = "test_bbwp",
      type = IndicatorType.BBWP,
    )
    val computed = IndicatorCalculator.compute(candles, config)
    assertEquals(2, computed.series.size)
    assertEquals(listOf(0.0, 2.0, 50.0, 98.0, 100.0), computed.referenceLevels)

    val bars = computed.series[0] as IndicatorSeries.VerticalBars
    val line = computed.series[1] as IndicatorSeries.SpectrumLine

    assertEquals("BBWP", line.name)
    assertNotNull(line.values.last())
    assertTrue(line.values.filterNotNull().all { it in 0.0..100.0 })
    assertTrue(line.values.count { it != null } >= 90)
    // Volatility explosion triggers extreme high (red = 1) vertical bars
    assertTrue(bars.values.any { it == 1 })
    // Subsequent tight compression triggers extreme low (blue = -1) vertical bars
    assertTrue(bars.values.any { it == -1 })
  }

  @Test
  fun sharedEmas_enforcesMax4LimitAndComputesVariablePeriods() {
    val fiveSlots = listOf(
      com.example.data.model.EmaSlotConfig("a", 9, 0xFFF5B731),
      com.example.data.model.EmaSlotConfig("b", 21, 0xFF29B6F6),
      com.example.data.model.EmaSlotConfig("c", 55, 0xFFE040FB),
      com.example.data.model.EmaSlotConfig("d", 200, 0xFFFF7043),
      com.example.data.model.EmaSlotConfig("e", 300, 0xFFFFFFFF),
    )
    val serialized = com.example.data.preferences.FavoritesRepository.serializeSharedEmas(fiveSlots)
    val parsed = com.example.data.preferences.FavoritesRepository.parseSharedEmas(serialized)
    assertEquals(4, parsed.size)
    assertEquals(listOf(9, 21, 55, 200), parsed.map { it.period })

    val candles = (0 until 80).map { i ->
      val close = 50.0 + i * 0.6
      KlineCandle(
        openTimeMillis = 1_700_000_000_000L + i * 60_000L,
        open = close - 0.2,
        high = close + 0.5,
        low = close - 0.5,
        close = close,
        volume = 500.0,
        closeTimeMillis = 1_700_000_059_999L + i * 60_000L,
      )
    }
    val ema21Computed = IndicatorCalculator.compute(candles, parsed[1].toIndicatorConfig())
    val ema21Line = ema21Computed.series.first() as IndicatorSeries.Line
    assertEquals("EMA(21)", ema21Line.name)
    assertEquals(0xFF29B6F6, ema21Line.colorHex)
    assertNotNull(ema21Line.values.last())
  }

  @Test
  fun sharedEmas_customColorRoundTripAndHsvConversion() {
    val customHex = com.example.data.model.EmaSlotConfig.normalizeOpaqueColorHex(0x0012C89AL)
    assertEquals(0xFF12C89AL, customHex)

    val slot = com.example.data.model.EmaSlotConfig("c1", 34, customHex)
    val serialized = com.example.data.preferences.FavoritesRepository.serializeSharedEmas(listOf(slot))
    val parsed = com.example.data.preferences.FavoritesRepository.parseSharedEmas(serialized)
    assertEquals(1, parsed.size)
    assertEquals(0xFF12C89AL, parsed.first().colorHex)
    assertEquals(0xFF12C89AL, parsed.first().toIndicatorConfig().colorHex)

    val hsv = com.example.ui.chart.argbLongToHsv(0xFF12C89AL)
    val roundTripped = com.example.ui.chart.hsvToArgbLong(hsv[0], hsv[1], hsv[2])
    assertEquals("12C89A", com.example.ui.chart.formatRgbHex(roundTripped))
  }

  @Test
  fun clearAllAddedIndicators_keepsOnlyDefaultAoAndAdx() {
    val mixed = IndicatorConfig.defaultIndicators + listOf(
      IndicatorConfig(id = "added_koncorde", type = IndicatorType.KONCORDE),
      IndicatorConfig(id = "added_cipher", type = IndicatorType.VMC_CIPHER_B),
      IndicatorConfig(id = "added_bbwp", type = IndicatorType.BBWP),
      IndicatorConfig(id = "added_rsi", type = IndicatorType.RSI),
    )
    val remaining = com.example.data.preferences.FavoritesRepository.filterDefaultIndicatorsOnly(mixed)
    assertEquals(listOf("default_ao", "default_adx"), remaining.map { it.id })
  }
}
