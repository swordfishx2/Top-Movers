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
          series = listOf(IndicatorSeries.Histogram("AO", ao)),
          referenceLevels = listOf(0.0),
        )
      }

      IndicatorType.ADX -> {
        val len = config.param1.toInt().coerceIn(2, 100)
        val smooth = config.param2.toInt().coerceIn(2, 100)
        val (adx, plusDi, minusDi) = calculateAdx(highs, lows, closes, len, smooth)
        ComputedIndicator(
          config = config,
          series = listOf(
            IndicatorSeries.Line("ADX", adx, config.colorHex, 1.8f),
            IndicatorSeries.Line("+DI", plusDi, 0xFF1B9E82, 1.3f),
            IndicatorSeries.Line("-DI", minusDi, 0xFFD64554, 1.3f),
          ),
          referenceLevels = listOf(25.0),
          fixedRange = 0.0 to 100.0,
        )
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
        val len = config.param1.toInt().coerceIn(1, 300)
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
