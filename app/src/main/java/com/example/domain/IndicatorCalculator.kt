package com.example.domain

import com.example.data.model.ComputedIndicator
import com.example.data.model.IndicatorConfig
import com.example.data.model.IndicatorSeries
import com.example.data.model.IndicatorType
import com.example.data.model.KlineCandle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object IndicatorCalculator {

  fun computeAll(
    candles: List<KlineCandle>,
    configs: List<IndicatorConfig>,
  ): List<ComputedIndicator> {
    if (candles.isEmpty()) return emptyList()
    return configs.filter { it.visible }.map { config ->
      compute(candles, config)
    }
  }

  fun compute(candles: List<KlineCandle>, config: IndicatorConfig): ComputedIndicator {
    val closes = candles.map { it.close }
    val highs = candles.map { it.high }
    val lows = candles.map { it.low }

    return when (config.type) {
      IndicatorType.AO -> {
        val fast = config.param1.toInt().coerceIn(2, 100)
        val slow = config.param2.toInt().coerceIn(fast + 1, 200)
        val median = candles.map { (it.high + it.low) / 2.0 }
        val fastSma = sma(median, fast)
        val slowSma = sma(median, slow)
        val ao = List(candles.size) { i ->
          val f = fastSma[i]
          val s = slowSma[i]
          if (f != null && s != null) f - s else null
        }
        ComputedIndicator(
          config = config,
          series = listOf(
            IndicatorSeries.Histogram(
              name = "AO",
              values = ao,
              positiveRisingColor = 0xFF00A896,
              positiveFallingColor = 0xFFF23645,
              negativeRisingColor = 0xFF00A896,
              negativeFallingColor = 0xFFF23645,
            ),
          ),
          referenceLevels = listOf(0.0),
        )
      }

      IndicatorType.ADX -> {
        val len = config.param1.toInt().coerceIn(2, 100)
        val smooth = config.param2.toInt().coerceIn(2, 100)
        val (adx, _, _) = calculateAdx(highs, lows, closes, len, smooth)
        ComputedIndicator(
          config = config,
          series = listOf(
            IndicatorSeries.Line("ADX", adx, config.colorHex, 1.35f),
          ),
          referenceLevels = emptyList(),
          fixedRange = null,
        )
      }

      IndicatorType.KONCORDE -> {
        computeKoncorde(candles, config)
      }

      IndicatorType.VMC_CIPHER_B -> {
        computeVmcCipherB(candles, config)
      }

      IndicatorType.BBWP -> {
        computeBbwp(candles, config)
      }

      IndicatorType.RSI -> {
        val period = config.param1.toInt().coerceIn(2, 100)
        val rsiValues = calculateRsi(closes, period)
        ComputedIndicator(
          config = config,
          series = listOf(IndicatorSeries.Line("RSI", rsiValues, config.colorHex, 1.7f)),
          referenceLevels = listOf(config.param2, 50.0, config.param3),
          fixedRange = 0.0 to 100.0,
        )
      }

      IndicatorType.MACD -> {
        val fast = config.param1.toInt().coerceIn(2, 100)
        val slow = config.param2.toInt().coerceIn(fast + 1, 200)
        val sig = config.param3.toInt().coerceIn(2, 50)
        val emaFast = ema(closes, fast)
        val emaSlow = ema(closes, slow)
        val macdLine = List(closes.size) { i ->
          val f = emaFast[i]
          val s = emaSlow[i]
          if (f != null && s != null) f - s else null
        }
        val signalLine = emaNullable(macdLine, sig)
        val hist = List(closes.size) { i ->
          val m = macdLine[i]
          val s = signalLine[i]
          if (m != null && s != null) m - s else null
        }
        ComputedIndicator(
          config = config,
          series = listOf(
            IndicatorSeries.Histogram("Hist", hist),
            IndicatorSeries.Line("MACD", macdLine, config.colorHex, 1.6f),
            IndicatorSeries.Line("Señal", signalLine, 0xFFF5B731, 1.4f),
          ),
          referenceLevels = listOf(0.0),
        )
      }

      IndicatorType.STOCH -> {
        val kLen = config.param1.toInt().coerceIn(2, 100)
        val dLen = config.param2.toInt().coerceIn(1, 50)
        val smooth = config.param3.toInt().coerceIn(1, 50)
        val rawK = List(candles.size) { i ->
          if (i < kLen - 1) null
          else {
            val subHigh = highs.subList(i - kLen + 1, i + 1).max()
            val subLow = lows.subList(i - kLen + 1, i + 1).min()
            val denom = subHigh - subLow
            if (denom <= 0.0) 50.0 else ((closes[i] - subLow) / denom) * 100.0
          }
        }
        val kLine = smaNullable(rawK, smooth)
        val dLine = smaNullable(kLine, dLen)
        ComputedIndicator(
          config = config,
          series = listOf(
            IndicatorSeries.Line("%K", kLine, config.colorHex, 1.6f),
            IndicatorSeries.Line("%D", dLine, 0xFFFF7043, 1.4f),
          ),
          referenceLevels = listOf(80.0, 20.0),
          fixedRange = 0.0 to 100.0,
        )
      }

      IndicatorType.CCI -> {
        val period = config.param1.toInt().coerceIn(2, 100)
        val tp = candles.map { (it.high + it.low + it.close) / 3.0 }
        val tpSma = sma(tp, period)
        val cci = List(candles.size) { i ->
          val mean = tpSma[i] ?: return@List null
          if (i < period - 1) return@List null
          var mad = 0.0
          for (j in (i - period + 1)..i) {
            mad += abs(tp[j] - mean)
          }
          mad /= period
          if (mad <= 1e-12) 0.0 else (tp[i] - mean) / (0.015 * mad)
        }
        ComputedIndicator(
          config = config,
          series = listOf(IndicatorSeries.Line("CCI", cci, config.colorHex, 1.6f)),
          referenceLevels = listOf(100.0, 0.0, -100.0),
        )
      }

      IndicatorType.MOM -> {
        val period = config.param1.toInt().coerceIn(1, 100)
        val mom = List(closes.size) { i ->
          if (i < period) null else closes[i] - closes[i - period]
        }
        ComputedIndicator(
          config = config,
          series = listOf(IndicatorSeries.Line("MOM", mom, config.colorHex, 1.6f)),
          referenceLevels = listOf(0.0),
        )
      }

      IndicatorType.WILLR -> {
        val period = config.param1.toInt().coerceIn(2, 100)
        val wr = List(candles.size) { i ->
          if (i < period - 1) null
          else {
            val hh = highs.subList(i - period + 1, i + 1).max()
            val ll = lows.subList(i - period + 1, i + 1).min()
            val denom = hh - ll
            if (denom <= 1e-12) -50.0 else ((hh - closes[i]) / denom) * -100.0
          }
        }
        ComputedIndicator(
          config = config,
          series = listOf(IndicatorSeries.Line("%R", wr, config.colorHex, 1.6f)),
          referenceLevels = listOf(-20.0, -80.0),
          fixedRange = -100.0 to 0.0,
        )
      }

      IndicatorType.EMA -> {
        val len = config.param1.toInt().coerceIn(1, 500)
        ComputedIndicator(
          config = config,
          series = listOf(IndicatorSeries.Line("EMA($len)", ema(closes, len), config.colorHex, 1.7f)),
        )
      }

      IndicatorType.SMA -> {
        val len = config.param1.toInt().coerceIn(1, 300)
        ComputedIndicator(
          config = config,
          series = listOf(IndicatorSeries.Line("SMA($len)", sma(closes, len), config.colorHex, 1.7f)),
        )
      }

      IndicatorType.WMA -> {
        val len = config.param1.toInt().coerceIn(1, 300)
        ComputedIndicator(
          config = config,
          series = listOf(IndicatorSeries.Line("WMA($len)", wma(closes, len), config.colorHex, 1.7f)),
        )
      }

      IndicatorType.BOLLINGER -> {
        val len = config.param1.toInt().coerceIn(2, 200)
        val mult = config.param2.coerceIn(0.5, 5.0)
        val basis = sma(closes, len)
        val upper = MutableList<Double?>(closes.size) { null }
        val lower = MutableList<Double?>(closes.size) { null }
        for (i in closes.indices) {
          val b = basis[i] ?: continue
          if (i < len - 1) continue
          var sumSq = 0.0
          for (j in (i - len + 1)..i) {
            val d = closes[j] - b
            sumSq += d * d
          }
          val sd = sqrt(sumSq / len)
          upper[i] = b + mult * sd
          lower[i] = b - mult * sd
        }
        ComputedIndicator(
          config = config,
          series = listOf(
            IndicatorSeries.BandFill(upper, lower, config.colorHex),
            IndicatorSeries.Line("Sup", upper, config.colorHex, 1.2f),
            IndicatorSeries.Line("Media", basis, 0xFFF5B731, 1.2f),
            IndicatorSeries.Line("Inf", lower, config.colorHex, 1.2f),
          ),
        )
      }

      IndicatorType.VWAP -> {
        var cumPv = 0.0
        var cumV = 0.0
        val vwap = candles.map { c ->
          val tp = (c.high + c.low + c.close) / 3.0
          val v = max(c.volume, 1e-9)
          cumPv += tp * v
          cumV += v
          cumPv / cumV
        }
        ComputedIndicator(
          config = config,
          series = listOf(IndicatorSeries.Line("VWAP", vwap, config.colorHex, 1.7f)),
        )
      }

      IndicatorType.PSAR -> {
        val step = config.param1.coerceIn(0.005, 0.2)
        val maxStep = config.param2.coerceIn(step, 0.5)
        val psar = calculatePsar(highs, lows, step, maxStep)
        ComputedIndicator(
          config = config,
          series = listOf(IndicatorSeries.Dots("PSAR", psar, config.colorHex)),
        )
      }

      IndicatorType.ICHIMOKU -> {
        val tLen = config.param1.toInt().coerceIn(2, 100)
        val kLen = config.param2.toInt().coerceIn(2, 150)
        val bLen = config.param3.toInt().coerceIn(2, 200)
        val tenkan = midpointSeries(highs, lows, tLen)
        val kijun = midpointSeries(highs, lows, kLen)
        val spanA = List(candles.size) { i ->
          val t = tenkan[i]
          val k = kijun[i]
          if (t != null && k != null) (t + k) / 2.0 else null
        }
        val spanB = midpointSeries(highs, lows, bLen)
        ComputedIndicator(
          config = config,
          series = listOf(
            IndicatorSeries.BandFill(spanA, spanB, config.colorHex),
            IndicatorSeries.Line("Tenkan", tenkan, 0xFF29B6F6, 1.2f),
            IndicatorSeries.Line("Kijun", kijun, 0xFFD64554, 1.2f),
          ),
        )
      }

      IndicatorType.VOLUME -> {
        val maLen = config.param1.toInt().coerceIn(2, 100)
        val vols = candles.map { it.volume }
        val signedVol = candles.map { c -> if (c.isBullish) c.volume else -c.volume }
        val volMa = sma(vols, maLen)
        ComputedIndicator(
          config = config,
          series = listOf(
            IndicatorSeries.Histogram("Vol", signedVol),
            IndicatorSeries.Line("MA", volMa, 0xFFF5B731, 1.2f),
          ),
        )
      }

      IndicatorType.ATR -> {
        val period = config.param1.toInt().coerceIn(2, 100)
        val tr = List(candles.size) { i ->
          if (i == 0) highs[0] - lows[0]
          else maxOf(
            highs[i] - lows[i],
            abs(highs[i] - closes[i - 1]),
            abs(lows[i] - closes[i - 1]),
          )
        }
        val atr = wilderRma(tr, period)
        ComputedIndicator(
          config = config,
          series = listOf(IndicatorSeries.Line("ATR", atr, config.colorHex, 1.7f)),
        )
      }

      IndicatorType.OBV -> {
        val obv = MutableList<Double?>(candles.size) { null }
        var acc = 0.0
        for (i in candles.indices) {
          if (i > 0) {
            if (closes[i] > closes[i - 1]) acc += candles[i].volume
            else if (closes[i] < closes[i - 1]) acc -= candles[i].volume
          }
          obv[i] = acc
        }
        ComputedIndicator(
          config = config,
          series = listOf(IndicatorSeries.Line("OBV", obv, config.colorHex, 1.7f)),
        )
      }
    }
  }

  private fun computeKoncorde(
    candles: List<KlineCandle>,
    config: IndicatorConfig,
  ): ComputedIndicator {
    val n = candles.size
    val m = config.param1.toInt().coerceIn(2, 100)
    val bbLen = config.param2.toInt().coerceIn(5, 100)
    val stochLen = config.param3.toInt().coerceIn(5, 100)

    val closes = candles.map { it.close }
    val highs = candles.map { it.high }
    val lows = candles.map { it.low }
    val volumes = candles.map { it.volume }
    val tprice = candles.map { (it.open + it.high + it.low + it.close) / 4.0 }

    val xrsi = calculateRsi(tprice, 14)
    val xmf = calculateMfi(highs, lows, closes, volumes, 14)

    // Bollinger Oscillator on ohlc4
    val bbBasis = sma(tprice, bbLen)
    val bollosc = MutableList<Double?>(n) { null }
    for (i in 0 until n) {
      val basis = bbBasis[i] ?: continue
      if (i < bbLen - 1) continue
      var sumSq = 0.0
      for (j in (i - bbLen + 1)..i) {
        val d = tprice[j] - basis
        sumSq += d * d
      }
      val sd = sqrt(sumSq / bbLen)
      val upper = basis + 2.0 * sd
      val lower = basis - 2.0 * sd
      val denom = upper - lower
      bollosc[i] = if (denom <= 1e-12) 50.0 else ((tprice[i] - lower) / denom) * 100.0
    }

    // Stochastic on ohlc4 smoothed by SMA(3)
    val rawStoch = List(n) { i ->
      if (i < stochLen - 1) null
      else {
        var hh = Double.NEGATIVE_INFINITY
        var ll = Double.POSITIVE_INFINITY
        for (j in (i - stochLen + 1)..i) {
          if (highs[j] > hh) hh = highs[j]
          if (lows[j] < ll) ll = lows[j]
        }
        val denom = hh - ll
        if (denom <= 1e-12) 50.0 else ((tprice[i] - ll) / denom) * 100.0
      }
    }
    val stoc = smaNullable(rawStoch, 3)

    // PVI (Weak Hands / Verde) & NVI (Strong Hands / Azul)
    val pvi = DoubleArray(n)
    val nvi = DoubleArray(n)
    if (n > 0) {
      pvi[0] = 1.0
      nvi[0] = 1.0
      for (i in 1 until n) {
        val pct = if (closes[i - 1] > 1e-12) (closes[i] - closes[i - 1]) / closes[i - 1] else 0.0
        pvi[i] = if (volumes[i] > volumes[i - 1]) pvi[i - 1] + pct * pvi[i - 1] else pvi[i - 1]
        nvi[i] = if (volumes[i] < volumes[i - 1]) nvi[i - 1] + pct * nvi[i - 1] else nvi[i - 1]
      }
    }
    val pviList = pvi.toList()
    val nviList = nvi.toList()
    val pvim = ema(pviList, m)
    val nvim = ema(nviList, m)

    val oscp = MutableList<Double?>(n) { null }
    val azul = MutableList<Double?>(n) { null }
    for (i in 0 until n) {
      val pm = pvim[i]
      if (pm != null) {
        val start = max(0, i - 89)
        var pMax = Double.NEGATIVE_INFINITY
        var pMin = Double.POSITIVE_INFINITY
        for (j in start..i) {
          val v = pvim[j] ?: continue
          if (v > pMax) pMax = v
          if (v < pMin) pMin = v
        }
        val span = pMax - pMin
        oscp[i] = if (span > 1e-12) (((pvi[i] - pm) * 100.0) / span).coerceIn(-120.0, 120.0) else 0.0
      }

      val nm = nvim[i]
      if (nm != null) {
        val start = max(0, i - 89)
        var nMax = Double.NEGATIVE_INFINITY
        var nMin = Double.POSITIVE_INFINITY
        for (j in start..i) {
          val v = nvim[j] ?: continue
          if (v > nMax) nMax = v
          if (v < nMin) nMin = v
        }
        val span = nMax - nMin
        azul[i] = if (span > 1e-12) (((nvi[i] - nm) * 100.0) / span).coerceIn(-120.0, 140.0) else 0.0
      }
    }

    val marron = MutableList<Double?>(n) { null }
    val verde = MutableList<Double?>(n) { null }
    val marronBase = MutableList<Double?>(n) { null }
    for (i in 0 until n) {
      val r = xrsi[i]
      val mf = xmf[i]
      val bb = bollosc[i]
      val st = stoc[i]
      if (r != null && mf != null && bb != null && st != null) {
        val mVal = (r + mf + bb + (st / 3.0)) / 2.0
        val vVal = mVal + (oscp[i] ?: 0.0)
        marron[i] = mVal
        verde[i] = vVal
        marronBase[i] = min(mVal, vVal)
      }
    }
    val media = emaNullable(marron, m)

    return ComputedIndicator(
      config = config,
      series = listOf(
        // 1. Weak Hands (Green cap when verde > marron)
        IndicatorSeries.Area(
          name = "V",
          values = verde,
          fillColorHex = 0xFF39B54A,
          fillAlpha = 0.90f,
          outlineColorHex = 0xFF0A6818,
          outlineWidthDp = 1.2f,
          baseline = 0.0,
        ),
        // 2. Darker brown strip visible where verde < marron (weak hands distributing)
        IndicatorSeries.Area(
          name = "",
          values = marron,
          fillColorHex = 0xFF8E6744,
          fillAlpha = 0.92f,
          outlineColorHex = 0xFF5D3A1A,
          outlineWidthDp = 1.1f,
          baseline = 0.0,
        ),
        // 3. Main warm sand/khaki trend mountain from 0 to min(marron, verde)
        IndicatorSeries.Area(
          name = "",
          values = marronBase,
          fillColorHex = 0xFFBEB77A,
          fillAlpha = 0.96f,
          outlineColorHex = 0xFF0A6818,
          outlineWidthDp = 1.0f,
          baseline = 0.0,
        ),
        // 4. Crisp dark brown trend crest line
        IndicatorSeries.Line(
          name = "M",
          values = marron,
          colorHex = 0xFF5D3A1A,
          strokeWidthDp = 1.15f,
        ),
        // 5. Strong Hands (Bright cyan area with blue outline, positive & negative around 0)
        IndicatorSeries.Area(
          name = "A",
          values = azul,
          fillColorHex = 0xFF00DDF5,
          fillAlpha = 0.94f,
          outlineColorHex = 0xFF0055FF,
          outlineWidthDp = 1.25f,
          baseline = 0.0,
        ),
        // 6. Red signal moving average EMA(15) on marron
        IndicatorSeries.Line(
          name = "Med",
          values = media,
          colorHex = 0xFFD92B2B,
          strokeWidthDp = 1.45f,
        ),
      ),
      referenceLevels = listOf(0.0, 50.0),
      fixedRange = null,
    )
  }

  private fun computeVmcCipherB(
    candles: List<KlineCandle>,
    config: IndicatorConfig,
  ): ComputedIndicator {
    val n = candles.size
    val wtChannelLen = config.param1.toInt().coerceIn(2, 60)
    val wtAverageLen = config.param2.toInt().coerceIn(2, 100)
    val mfiPeriod = config.param3.toInt().coerceIn(5, 120)

    val closes = candles.map { it.close }
    val highs = candles.map { it.high }
    val lows = candles.map { it.low }
    val hlc3 = candles.map { (it.high + it.low + it.close) / 3.0 }

    // 1. WaveTrend (WT1 & WT2)
    val esa = ema(hlc3, wtChannelLen)
    val absDiff = List(n) { i ->
      val e = esa[i]
      if (e != null) abs(hlc3[i] - e) else null
    }
    val de = emaNullable(absDiff, wtChannelLen)
    val ci = List(n) { i ->
      val e = esa[i]
      val d = de[i]
      if (e != null && d != null && d > 1e-12) ((hlc3[i] - e) / (0.015 * d)).coerceIn(-130.0, 130.0)
      else if (e != null && d != null) 0.0
      else null
    }
    val wt1 = emaNullable(ci, wtAverageLen)
    val wt2 = smaNullable(wt1, 3)

    // 2. RSI + MFI Money Flow wave (exact VMC Cipher B formula: sma((close-open)/(high-low) * 150, period) - 2.5)
    val rawFlow = List(n) { i ->
      val range = highs[i] - lows[i]
      if (range > 1e-12) ((closes[i] - candles[i].open) / range) * 150.0 else 0.0
    }
    val effMfiLen = min(mfiPeriod, max(5, n / 2))
    val mfiSmooth = sma(rawFlow, effMfiLen)
    val mfiPos = MutableList<Double?>(n) { null }
    val mfiNeg = MutableList<Double?>(n) { null }
    val mfiRibbon = MutableList<Boolean?>(n) { null }
    for (i in 0 until n) {
      val v = mfiSmooth[i]?.let { it - 2.5 }
      if (v != null) {
        mfiPos[i] = if (v >= 0.0) v else 0.0
        mfiNeg[i] = if (v < 0.0) v else 0.0
        mfiRibbon[i] = v >= 0.0
      } else {
        // Fallback early ribbon from wt1 - wt2 before MFI warms up
        val w1 = wt1[i]
        val w2 = wt2[i]
        if (w1 != null && w2 != null) {
          mfiRibbon[i] = w1 >= w2
        }
      }
    }

    // 3. Stochastic RSI (K = orange, D = purple, range 0..100)
    val rsi14 = calculateRsi(closes, 14)
    val rawStochRsi = List(n) { i ->
      val rNow = rsi14[i] ?: return@List null
      if (i < 27) return@List null
      var hh = Double.NEGATIVE_INFINITY
      var ll = Double.POSITIVE_INFINITY
      for (j in (i - 13)..i) {
        val rv = rsi14[j] ?: continue
        if (rv > hh) hh = rv
        if (rv < ll) ll = rv
      }
      val span = hh - ll
      if (span <= 1e-12) 50.0 else ((rNow - ll) / span) * 100.0
    }
    val stochK = smaNullable(rawStochRsi, 3)
    val stochD = smaNullable(stochK, 3)

    // 4. WaveTrend Cross Dots (Green bullish cross, Red bearish cross)
    val bullCrossDots = MutableList<Double?>(n) { null }
    val bearCrossDots = MutableList<Double?>(n) { null }
    for (i in 1 until n) {
      val w1Prev = wt1[i - 1]
      val w2Prev = wt2[i - 1]
      val w1Now = wt1[i]
      val w2Now = wt2[i]
      if (w1Prev != null && w2Prev != null && w1Now != null && w2Now != null) {
        if (w1Prev < w2Prev && w1Now >= w2Now) {
          bullCrossDots[i] = w2Now
        } else if (w1Prev > w2Prev && w1Now <= w2Now) {
          bearCrossDots[i] = w2Now
        }
      }
    }

    // 5. Regular WT Divergences (Bullish & Bearish fractal pivots)
    val bullDivDots = MutableList<Double?>(n) { null }
    val bearDivDots = MutableList<Double?>(n) { null }
    var lastTopWt: Double? = null
    var lastTopHigh: Double? = null
    var lastBotWt: Double? = null
    var lastBotLow: Double? = null
    for (i in 2 until n - 2) {
      val c = wt2[i] ?: continue
      val l1 = wt2[i - 1] ?: continue
      val l2 = wt2[i - 2] ?: continue
      val r1 = wt2[i + 1] ?: continue
      val r2 = wt2[i + 2] ?: continue

      // Local top fractal
      if (c > l1 && c >= l2 && c > r1 && c >= r2 && c > 0.0) {
        val prevWt = lastTopWt
        val prevH = lastTopHigh
        if (prevWt != null && prevH != null && highs[i] > prevH && c < prevWt) {
          bearDivDots[i] = 105.0
        }
        lastTopWt = c
        lastTopHigh = highs[i]
      }
      // Local bottom fractal
      if (c < l1 && c <= l2 && c < r1 && c <= r2 && c < 0.0) {
        val prevWt = lastBotWt
        val prevL = lastBotLow
        if (prevWt != null && prevL != null && lows[i] < prevL && c > prevWt) {
          bullDivDots[i] = -105.0
        }
        lastBotWt = c
        lastBotLow = lows[i]
      }
    }

    return ComputedIndicator(
      config = config,
      series = listOf(
        // 1. Light blue WaveTrend WT1 backing
        IndicatorSeries.Area(
          name = "WT1",
          values = wt1,
          fillColorHex = 0xFF6EA8FE,
          fillAlpha = 0.68f,
          outlineColorHex = 0xFF8AB8FF,
          outlineWidthDp = 0.85f,
          baseline = 0.0,
        ),
        // 2. Deep cobalt blue WaveTrend WT2 body
        IndicatorSeries.Area(
          name = "WT2",
          values = wt2,
          fillColorHex = 0xFF2563D8,
          fillAlpha = 0.90f,
          outlineColorHex = 0xFF1D4FB8,
          outlineWidthDp = 1.0f,
          baseline = 0.0,
        ),
        // 3. Green positive Money Flow wave
        IndicatorSeries.Area(
          name = "",
          values = mfiPos,
          fillColorHex = 0xFF2BB656,
          fillAlpha = 0.78f,
          outlineColorHex = 0xFF219645,
          outlineWidthDp = 0.9f,
          baseline = 0.0,
        ),
        // 4. Burgundy/red negative Money Flow wave
        IndicatorSeries.Area(
          name = "",
          values = mfiNeg,
          fillColorHex = 0xFFA63D49,
          fillAlpha = 0.80f,
          outlineColorHex = 0xFF8C2D38,
          outlineWidthDp = 0.9f,
          baseline = 0.0,
        ),
        // 5. Stoch RSI D (dark purple) & K (bright orange)
        IndicatorSeries.Line(
          name = "",
          values = stochD,
          colorHex = 0xFF5B3A99,
          strokeWidthDp = 1.0f,
        ),
        IndicatorSeries.Line(
          name = "SRSI",
          values = stochK,
          colorHex = 0xFFEB7D24,
          strokeWidthDp = 1.3f,
        ),
        // 6. Green & Red WT Cross Dots
        IndicatorSeries.Dots(
          name = "",
          values = bullCrossDots,
          colorHex = 0xFF00E676,
          radiusDp = 2.6f,
        ),
        IndicatorSeries.Dots(
          name = "",
          values = bearCrossDots,
          colorHex = 0xFFFF5252,
          radiusDp = 2.6f,
        ),
        // 7. Divergence Dots (top red / bottom green)
        IndicatorSeries.Dots(
          name = "",
          values = bearDivDots,
          colorHex = 0xFFD50000,
          radiusDp = 1.9f,
        ),
        IndicatorSeries.Dots(
          name = "",
          values = bullDivDots,
          colorHex = 0xFF00C853,
          radiusDp = 1.9f,
        ),
        // 8. Bottom red/green momentum trend strip
        IndicatorSeries.BottomRibbon(
          name = "",
          values = mfiRibbon,
          positiveColorHex = 0xFF2EE64B,
          negativeColorHex = 0xFFFF2E2E,
        ),
      ),
      referenceLevels = listOf(-60.0, 0.0, 60.0, 100.0),
      fixedRange = null,
    )
  }

  private fun computeBbwp(
    candles: List<KlineCandle>,
    config: IndicatorConfig,
  ): ComputedIndicator {
    val n = candles.size
    val basisLen = config.param1.toInt().coerceIn(2, 100)
    val lookback = config.param2.toInt().coerceIn(10, 500)
    val highExtreme = config.param3.coerceIn(70.0, 100.0)
    val lowExtreme = (100.0 - highExtreme).coerceIn(0.0, 30.0)

    val closes = candles.map { it.close }
    val bbw = MutableList<Double?>(n) { null }
    val firstValidBbw = basisLen - 1

    for (i in firstValidBbw until n) {
      var sum = 0.0
      for (j in (i - basisLen + 1)..i) sum += closes[j]
      val mean = sum / basisLen
      var varianceSum = 0.0
      for (j in (i - basisLen + 1)..i) {
        val diff = closes[j] - mean
        varianceSum += diff * diff
      }
      val stdDev = sqrt(varianceSum / basisLen)
      bbw[i] = if (abs(mean) > 1e-12) (2.0 * stdDev) / mean else 0.0
    }

    val bbwp = MutableList<Double?>(n) { null }
    val extremeBars = MutableList<Int?>(n) { null }
    val minPriorBars = min(8, max(2, n / 6))

    for (i in (firstValidBbw + 1) until n) {
      val currentBbw = bbw[i] ?: continue
      val availablePrior = i - firstValidBbw
      if (availablePrior < minPriorBars) continue
      val effectiveLen = min(availablePrior, lookback)
      var countLe = 0
      for (offset in 1..effectiveLen) {
        val prevBbw = bbw[i - offset] ?: continue
        if (prevBbw <= currentBbw) {
          countLe++
        }
      }
      val pct = ((countLe.toDouble() / effectiveLen.toDouble()) * 100.0).coerceIn(0.0, 100.0)
      bbwp[i] = pct
      extremeBars[i] = when {
        pct >= highExtreme -> 1
        pct <= lowExtreme -> -1
        else -> null
      }
    }

    return ComputedIndicator(
      config = config,
      series = listOf(
        IndicatorSeries.VerticalBars(
          name = "",
          values = extremeBars,
          highColorHex = 0xFFC00000,
          lowColorHex = 0xFF0026D6,
          alpha = 0.88f,
        ),
        IndicatorSeries.SpectrumLine(
          name = "BBWP",
          values = bbwp,
          minValue = 0.0,
          maxValue = 100.0,
          strokeWidthDp = 1.55f,
        ),
      ),
      referenceLevels = listOf(0.0, lowExtreme, 50.0, highExtreme, 100.0),
      fixedRange = -4.0 to 106.0,
    )
  }

  private fun calculateMfi(
    highs: List<Double>,
    lows: List<Double>,
    closes: List<Double>,
    volumes: List<Double>,
    period: Int,
  ): List<Double?> {
    val n = closes.size
    val out = MutableList<Double?>(n) { null }
    if (n <= period) return out
    val tp = DoubleArray(n) { i -> (highs[i] + lows[i] + closes[i]) / 3.0 }
    val posMf = DoubleArray(n)
    val negMf = DoubleArray(n)
    for (i in 1 until n) {
      val flow = tp[i] * max(volumes[i], 0.0)
      when {
        tp[i] > tp[i - 1] -> posMf[i] = flow
        tp[i] < tp[i - 1] -> negMf[i] = flow
      }
    }
    var posSum = 0.0
    var negSum = 0.0
    for (i in 1..period) {
      posSum += posMf[i]
      negSum += negMf[i]
    }
    out[period] = when {
      negSum <= 1e-12 && posSum <= 1e-12 -> 50.0
      negSum <= 1e-12 -> 100.0
      else -> 100.0 - (100.0 / (1.0 + posSum / negSum))
    }
    for (i in (period + 1) until n) {
      posSum += posMf[i] - posMf[i - period]
      negSum += negMf[i] - negMf[i - period]
      out[i] = when {
        negSum <= 1e-12 && posSum <= 1e-12 -> 50.0
        negSum <= 1e-12 -> 100.0
        else -> 100.0 - (100.0 / (1.0 + posSum / negSum))
      }
    }
    return out
  }

  private fun sma(values: List<Double>, period: Int): List<Double?> {
    val result = MutableList<Double?>(values.size) { null }
    if (values.size < period) return result
    var sum = 0.0
    for (i in values.indices) {
      sum += values[i]
      if (i >= period) sum -= values[i - period]
      if (i >= period - 1) result[i] = sum / period
    }
    return result
  }

  private fun smaNullable(values: List<Double?>, period: Int): List<Double?> {
    val result = MutableList<Double?>(values.size) { null }
    for (i in values.indices) {
      if (i < period - 1) continue
      var sum = 0.0
      var count = 0
      for (j in (i - period + 1)..i) {
        val v = values[j]
        if (v != null) {
          sum += v
          count++
        }
      }
      if (count == period) result[i] = sum / period
    }
    return result
  }

  private fun wma(values: List<Double>, period: Int): List<Double?> {
    val result = MutableList<Double?>(values.size) { null }
    val denom = period * (period + 1) / 2.0
    for (i in values.indices) {
      if (i < period - 1) continue
      var weightedSum = 0.0
      for (j in 0 until period) {
        weightedSum += values[i - period + 1 + j] * (j + 1)
      }
      result[i] = weightedSum / denom
    }
    return result
  }

  private fun ema(values: List<Double>, period: Int): List<Double?> {
    val result = MutableList<Double?>(values.size) { null }
    if (values.size < period) return result
    val k = 2.0 / (period + 1)
    var prev = values.subList(0, period).average()
    result[period - 1] = prev
    for (i in period until values.size) {
      prev = values[i] * k + prev * (1.0 - k)
      result[i] = prev
    }
    return result
  }

  private fun emaNullable(values: List<Double?>, period: Int): List<Double?> {
    val result = MutableList<Double?>(values.size) { null }
    val firstNonNull = values.indexOfFirst { it != null }
    if (firstNonNull < 0 || values.size - firstNonNull < period) return result
    val k = 2.0 / (period + 1)
    var sum = 0.0
    for (i in firstNonNull until firstNonNull + period) {
      sum += values[i] ?: return result
    }
    var prev = sum / period
    result[firstNonNull + period - 1] = prev
    for (i in (firstNonNull + period) until values.size) {
      val v = values[i] ?: continue
      prev = v * k + prev * (1.0 - k)
      result[i] = prev
    }
    return result
  }

  private fun wilderRma(values: List<Double>, period: Int): List<Double?> {
    val result = MutableList<Double?>(values.size) { null }
    if (values.size < period) return result
    var prev = values.subList(0, period).average()
    result[period - 1] = prev
    for (i in period until values.size) {
      prev = (prev * (period - 1) + values[i]) / period
      result[i] = prev
    }
    return result
  }

  private fun calculateRsi(closes: List<Double>, period: Int): List<Double?> {
    val result = MutableList<Double?>(closes.size) { null }
    if (closes.size <= period) return result
    var gainSum = 0.0
    var lossSum = 0.0
    for (i in 1..period) {
      val diff = closes[i] - closes[i - 1]
      if (diff >= 0) gainSum += diff else lossSum -= diff
    }
    var avgGain = gainSum / period
    var avgLoss = lossSum / period
    result[period] = if (avgLoss <= 1e-12) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
    for (i in (period + 1) until closes.size) {
      val diff = closes[i] - closes[i - 1]
      val gain = if (diff > 0) diff else 0.0
      val loss = if (diff < 0) -diff else 0.0
      avgGain = (avgGain * (period - 1) + gain) / period
      avgLoss = (avgLoss * (period - 1) + loss) / period
      result[i] = if (avgLoss <= 1e-12) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
    }
    return result
  }

  private fun calculateAdx(
    highs: List<Double>,
    lows: List<Double>,
    closes: List<Double>,
    diPeriod: Int,
    adxSmoothing: Int,
  ): Triple<List<Double?>, List<Double?>, List<Double?>> {
    val n = closes.size
    val adxOut = MutableList<Double?>(n) { null }
    val plusDiOut = MutableList<Double?>(n) { null }
    val minusDiOut = MutableList<Double?>(n) { null }
    if (n <= diPeriod + 1) return Triple(adxOut, plusDiOut, minusDiOut)

    val trList = MutableList(n) { 0.0 }
    val plusDmList = MutableList(n) { 0.0 }
    val minusDmList = MutableList(n) { 0.0 }

    for (i in 1 until n) {
      val upMove = highs[i] - highs[i - 1]
      val downMove = lows[i - 1] - lows[i]
      plusDmList[i] = if (upMove > downMove && upMove > 0.0) upMove else 0.0
      minusDmList[i] = if (downMove > upMove && downMove > 0.0) downMove else 0.0
      trList[i] = maxOf(
        highs[i] - lows[i],
        abs(highs[i] - closes[i - 1]),
        abs(lows[i] - closes[i - 1]),
      )
    }

    var smoothTr = 0.0
    var smoothPlusDm = 0.0
    var smoothMinusDm = 0.0
    for (i in 1..diPeriod) {
      smoothTr += trList[i]
      smoothPlusDm += plusDmList[i]
      smoothMinusDm += minusDmList[i]
    }

    val dxList = MutableList<Double?>(n) { null }
    for (i in diPeriod until n) {
      if (i > diPeriod) {
        smoothTr = smoothTr - (smoothTr / diPeriod) + trList[i]
        smoothPlusDm = smoothPlusDm - (smoothPlusDm / diPeriod) + plusDmList[i]
        smoothMinusDm = smoothMinusDm - (smoothMinusDm / diPeriod) + minusDmList[i]
      }
      val pDi = if (smoothTr <= 1e-12) 0.0 else 100.0 * (smoothPlusDm / smoothTr)
      val mDi = if (smoothTr <= 1e-12) 0.0 else 100.0 * (smoothMinusDm / smoothTr)
      plusDiOut[i] = pDi
      minusDiOut[i] = mDi
      val sumDi = pDi + mDi
      dxList[i] = if (sumDi <= 1e-12) 0.0 else 100.0 * abs(pDi - mDi) / sumDi
    }

    val startIdx = diPeriod + adxSmoothing - 1
    if (startIdx < n) {
      var sumDx = 0.0
      var count = 0
      for (i in diPeriod..startIdx) {
        val dx = dxList[i]
        if (dx != null) {
          sumDx += dx
          count++
        }
      }
      if (count > 0) {
        var prevAdx = sumDx / count
        adxOut[startIdx] = prevAdx
        for (i in (startIdx + 1) until n) {
          val dx = dxList[i] ?: continue
          prevAdx = ((prevAdx * (adxSmoothing - 1)) + dx) / adxSmoothing
          adxOut[i] = prevAdx
        }
      }
    }

    return Triple(adxOut, plusDiOut, minusDiOut)
  }

  private fun calculatePsar(
    highs: List<Double>,
    lows: List<Double>,
    step: Double,
    maxStep: Double,
  ): List<Double?> {
    val n = highs.size
    val out = MutableList<Double?>(n) { null }
    if (n < 2) return out

    var bull = highs[1] >= highs[0]
    var af = step
    var ep = if (bull) highs[0] else lows[0]
    var sar = if (bull) lows[0] else highs[0]
    out[0] = sar

    for (i in 1 until n) {
      sar += af * (ep - sar)
      if (bull) {
        sar = min(sar, min(lows[i - 1], if (i >= 2) lows[i - 2] else lows[i - 1]))
        if (lows[i] < sar) {
          bull = false
          sar = ep
          ep = lows[i]
          af = step
        } else {
          if (highs[i] > ep) {
            ep = highs[i]
            af = min(af + step, maxStep)
          }
        }
      } else {
        sar = max(sar, max(highs[i - 1], if (i >= 2) highs[i - 2] else highs[i - 1]))
        if (highs[i] > sar) {
          bull = true
          sar = ep
          ep = highs[i]
          af = step
        } else {
          if (lows[i] < ep) {
            ep = lows[i]
            af = min(af + step, maxStep)
          }
        }
      }
      out[i] = sar
    }
    return out
  }

  private fun midpointSeries(highs: List<Double>, lows: List<Double>, period: Int): List<Double?> {
    return List(highs.size) { i ->
      if (i < period - 1) null
      else {
        val hh = highs.subList(i - period + 1, i + 1).max()
        val ll = lows.subList(i - period + 1, i + 1).min()
        (hh + ll) / 2.0
      }
    }
  }
}
