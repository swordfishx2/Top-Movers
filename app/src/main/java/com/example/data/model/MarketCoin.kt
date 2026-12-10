package com.example.data.model

import java.util.Locale
import kotlin.math.abs

enum class RankingMode {
  GAINERS,
  LOSERS,
}

enum class SortColumn {
  PAIR,
  VOLUME,
  CHANGE,
}

enum class ChangeSortMode {
  GAINERS_FIRST,
  LOSERS_FIRST,
  BIGGEST_MOVE,
}

enum class ChangeWindow(val label: String) {
  H1("1H"),
  H4("4H"),
  H24("24H"),
}

enum class VolumeFilterMode {
  ALL,
  OVER_1M,
  UNDER_1M,
}

enum class TimeframeUnit(val suffix: String, val displaySuffix: String, val secondsMultiplier: Int) {
  SECONDS("s", "s", 1),
  MINUTES("m", "m", 60),
  HOURS("h", "H", 3600),
  DAYS("d", "D", 86400),
  WEEKS("w", "S", 604800),
}

data class ChartTimeframe(
  val apiValue: String,
  val displayLabel: String,
  val secondsPerCandle: Int,
  val isCustom: Boolean = false,
) {
  val isSeconds: Boolean get() = secondsPerCandle in 1 until 60

  companion object {
    val S1 = ChartTimeframe("1s", "1s", 1)
    val S5 = ChartTimeframe("5s", "5s", 5)
    val S10 = ChartTimeframe("10s", "10s", 10)
    val S15 = ChartTimeframe("15s", "15s", 15)
    val S30 = ChartTimeframe("30s", "30s", 30)
    val M1 = ChartTimeframe("1m", "1m", 60)
    val M3 = ChartTimeframe("3m", "3m", 180)
    val M5 = ChartTimeframe("5m", "5m", 300)
    val M15 = ChartTimeframe("15m", "15m", 900)
    val M30 = ChartTimeframe("30m", "30m", 1800)
    val H1 = ChartTimeframe("1h", "1H", 3600)
    val H2 = ChartTimeframe("2h", "2H", 7200)
    val H4 = ChartTimeframe("4h", "4H", 14400)
    val H6 = ChartTimeframe("6h", "6H", 21600)
    val H8 = ChartTimeframe("8h", "8H", 28800)
    val H12 = ChartTimeframe("12h", "12H", 43200)
    val D1 = ChartTimeframe("1d", "1D", 86400)
    val D3 = ChartTimeframe("3d", "3D", 259200)
    val W1 = ChartTimeframe("1w", "1S", 604800)

    val presets: List<ChartTimeframe> = listOf(
      S1, S5, S10, S15, S30,
      M1, M3, M5, M15, M30,
      H1, H2, H4, H6, H8, H12,
      D1, D3, W1,
    )

    val defaultQuickAccess: List<ChartTimeframe> = listOf(
      S1, S5, S15, S30, M1, M5, M15, H1, H4, D1,
    )

    val bitunixNativeIntervals: Set<String> = setOf(
      "1m", "5m", "15m", "30m", "1h", "2h", "4h", "6h", "8h", "12h", "1d", "3d", "1w",
    )

    fun createCustom(amount: Int, unit: TimeframeUnit): ChartTimeframe {
      val safeAmount = amount.coerceIn(1, 999)
      val api = "${safeAmount}${unit.suffix}"
      val preset = presets.firstOrNull { it.apiValue == api }
      if (preset != null) return preset
      return ChartTimeframe(
        apiValue = api,
        displayLabel = "${safeAmount}${unit.displaySuffix}",
        secondsPerCandle = safeAmount * unit.secondsMultiplier,
        isCustom = true,
      )
    }

    fun fromApiValue(value: String): ChartTimeframe? {
      val trimmed = value.trim()
      if (trimmed.isEmpty()) return null
      presets.firstOrNull { it.apiValue == trimmed }?.let { return it }
      val unitChar = trimmed.last()
      val num = trimmed.dropLast(1).toIntOrNull() ?: return null
      val unit = TimeframeUnit.entries.firstOrNull { it.suffix.first() == unitChar } ?: return null
      return createCustom(num, unit)
    }
  }
}

enum class ChartStyle {
  CANDLES,
  AREA,
}

data class KlineCandle(
  val openTimeMillis: Long,
  val open: Double,
  val high: Double,
  val low: Double,
  val close: Double,
  val volume: Double,
  val closeTimeMillis: Long,
) {
  val isBullish: Boolean get() = close >= open
}

data class MarketCoin(
  val symbol: String,
  val baseAsset: String,
  val quoteAsset: String,
  val rawLastPrice: String,
  val lastPrice: Double,
  val rawHighPrice: String = "0",
  val highPrice: Double = 0.0,
  val rawLowPrice: String = "0",
  val lowPrice: Double = 0.0,
  val quoteVolume: Double,
  val priceChangePercent: Double,
  val tradeCount: Long = 100L,
) {
  val iconUrl: String
    get() {
      val cleanBase = baseAsset.removePrefix("1000").removePrefix("10000")
        .ifEmpty { baseAsset }
        .lowercase(Locale.US)
      return "https://assets.coincap.io/assets/icons/${cleanBase}@2x.png"
    }

  val formattedPrice: String
    get() = formatBinancePrice(rawLastPrice, lastPrice)

  val formattedHighPrice: String
    get() = formatBinancePrice(rawHighPrice, highPrice)

  val formattedLowPrice: String
    get() = formatBinancePrice(rawLowPrice, lowPrice)

  val formattedVolume: String
    get() = formatCompactVolume(quoteVolume)

  val formattedChangePercent: String
    get() {
      val prefix = if (priceChangePercent > 0.0) "+" else ""
      return String.format(Locale.US, "%s%.2f%%", prefix, priceChangePercent)
    }
}

object BinanceSymbolParser {
  private val knownQuotes = listOf(
    "FDUSD",
    "USDT",
    "USDC",
    "TUSD",
    "BUSD",
    "USD",
  )

  fun parse(symbol: String): Pair<String, String>? {
    val clean = symbol.trim().uppercase(Locale.US)
    for (quote in knownQuotes) {
      if (clean.endsWith(quote) && clean.length > quote.length) {
        return clean.removeSuffix(quote) to quote
      }
    }
    return null
  }
}

fun formatBinancePrice(rawPrice: String, numericPrice: Double): String {
  if (numericPrice <= 0.0) return "0.00"
  val trimmed = if ('.' in rawPrice) {
    val parts = rawPrice.split('.')
    val intPart = parts[0]
    var decPart = parts[1].trimEnd('0')
    if (numericPrice >= 1.0) {
      if (decPart.length < 2) {
        decPart = decPart.padEnd(2, '0')
      } else if (decPart.length > 4) {
        decPart = decPart.take(4).trimEnd('0').let { if (it.length < 2) it.padEnd(2, '0') else it }
      }
    } else if (decPart.isEmpty()) {
      decPart = "00"
    }
    val groupedInt = groupWithSpaces(intPart)
    "$groupedInt.$decPart"
  } else {
    groupWithSpaces(rawPrice)
  }
  return trimmed
}

fun formatNumericPrice(price: Double): String {
  if (price <= 0.0) return "0.00"
  val raw = when {
    price >= 1000.0 -> String.format(Locale.US, "%.2f", price)
    price >= 10.0 -> String.format(Locale.US, "%.3f", price)
    price >= 1.0 -> String.format(Locale.US, "%.4f", price)
    price >= 0.01 -> String.format(Locale.US, "%.5f", price)
    else -> String.format(Locale.US, "%.6f", price)
  }
  return formatBinancePrice(raw, price)
}

private fun groupWithSpaces(digits: String): String {
  if (digits.length <= 3) return digits
  val sb = StringBuilder()
  var count = 0
  for (i in digits.length - 1 downTo 0) {
    sb.append(digits[i])
    count++
    if (count % 3 == 0 && i > 0 && digits[i - 1].isDigit()) {
      sb.append(' ')
    }
  }
  return sb.reverse().toString()
}

fun formatCompactVolume(volume: Double): String {
  val absVol = abs(volume)
  return when {
    absVol >= 1_000_000_000.0 -> String.format(Locale.US, "%.2fB", volume / 1_000_000_000.0)
    absVol >= 100_000_000.0 -> String.format(Locale.US, "%.1fM", volume / 1_000_000.0)
    absVol >= 1_000_000.0 -> String.format(Locale.US, "%.2fM", volume / 1_000_000.0)
    absVol >= 1_000.0 -> String.format(Locale.US, "%.2fK", volume / 1_000.0)
    else -> String.format(Locale.US, "%.2f", volume)
  }
}
