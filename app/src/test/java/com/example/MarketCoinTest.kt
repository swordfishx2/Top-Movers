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
}
