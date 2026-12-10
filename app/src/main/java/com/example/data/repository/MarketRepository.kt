package com.example.data.repository

import com.example.data.model.BinanceSymbolParser
import com.example.data.model.ChangeWindow
import com.example.data.model.ChartTimeframe
import com.example.data.model.KlineCandle
import com.example.data.model.MarketCoin
import com.example.data.remote.BinanceApiService
import com.example.data.remote.BitunixTickerDto
import com.squareup.moshi.JsonReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject

data class LiveTradeTick(
  val price: Double,
  val volume: Double,
  val timestampMillis: Long,
)

class MarketRepository(
  private val okHttpClient: OkHttpClient = BinanceApiService.createOkHttpClient(),
  private val apiService: BinanceApiService = BinanceApiService.create(okHttpClient),
) {

  suspend fun fetchBitunixGainers(
    changeWindow: ChangeWindow = ChangeWindow.H24,
  ): Result<List<MarketCoin>> = withContext(Dispatchers.IO) {
    runCatching {
      val response = apiService.getBitunixTickers()
      val bitunixList = response.data.orEmpty()
      val baseCoins = mapBitunixTickers(bitunixList)
      if (baseCoins.isEmpty()) {
        throw IllegalStateException(response.msg ?: "Bitunix no devolvió pares activos")
      }
      if (changeWindow == ChangeWindow.H24) {
        baseCoins
      } else {
        computeWindowChanges(baseCoins, changeWindow)
      }
    }
  }

  private suspend fun computeWindowChanges(
    baseCoins: List<MarketCoin>,
    window: ChangeWindow,
  ): List<MarketCoin> = coroutineScope {
    val oneMillionCoins = baseCoins
      .filter { it.quoteVolume >= 1_000_000.0 }
      .sortedByDescending { it.quoteVolume }
      .take(120)
    val underMillionActive = baseCoins
      .filter { it.quoteVolume < 1_000_000.0 }
      .sortedByDescending { it.quoteVolume }
      .take(40)
    val topByMove = baseCoins.sortedByDescending { kotlin.math.abs(it.priceChangePercent) }.take(25)
    val targetCoins = (oneMillionCoins + underMillionActive + topByMove).distinctBy { it.symbol }

    val (interval, limit) = when (window) {
      ChangeWindow.H1 -> "15m" to 5
      ChangeWindow.H4 -> "1h" to 5
      ChangeWindow.H24 -> return@coroutineScope baseCoins
    }

    val semaphore = Semaphore(12)
    val computedMap = targetCoins.map { coin ->
      async {
        semaphore.withPermit {
          runCatching {
            val klines = apiService.getBitunixKlines(
              symbol = coin.symbol,
              interval = interval,
              limit = limit,
            ).data.orEmpty().sortedBy { it.time }

            if (klines.isEmpty()) return@runCatching coin
            val referenceCandle = if (klines.size >= 4) klines[klines.size - 4] else klines.first()
            val openRef = referenceCandle.open.toDoubleOrNull()
            if (openRef != null && openRef > 0.0) {
              val pct = ((coin.lastPrice - openRef) / openRef) * 100.0
              coin.copy(priceChangePercent = pct)
            } else {
              coin
            }
          }.getOrDefault(coin)
        }
      }
    }.awaitAll().associateBy { it.symbol }

    baseCoins.map { coin -> computedMap[coin.symbol] ?: coin }
  }

  suspend fun fetchSingleBitunixTicker(symbol: String): Result<MarketCoin?> = withContext(Dispatchers.IO) {
    runCatching {
      val response = apiService.getBitunixTickers(symbols = symbol)
      mapBitunixTickers(response.data.orEmpty()).firstOrNull()
    }
  }

  suspend fun fetchKlines(
    symbol: String,
    timeframe: ChartTimeframe,
    limit: Int = 200,
  ): Result<List<KlineCandle>> = withContext(Dispatchers.IO) {
    runCatching {
      when {
        timeframe.isSeconds -> fetchSecondsCandles(symbol, timeframe)
        timeframe.apiValue in ChartTimeframe.bitunixNativeIntervals -> {
          val direct = fetchBitunixNativeKlines(symbol, timeframe.apiValue, timeframe.secondsPerCandle, limit.coerceIn(20, 200))
          if (direct.isNotEmpty()) direct
          else fetchBinanceFallbackKlines(symbol, timeframe.apiValue, limit)
        }
        else -> fetchCustomAggregatedCandles(symbol, timeframe)
      }
    }
  }

  private suspend fun fetchBitunixNativeKlines(
    symbol: String,
    interval: String,
    intervalSeconds: Int,
    limit: Int,
    endTime: Long? = null,
  ): List<KlineCandle> {
    val response = apiService.getBitunixKlines(
      symbol = symbol,
      interval = interval,
      limit = limit.coerceIn(20, 200),
      endTime = endTime,
    )
    return response.data.orEmpty()
      .mapNotNull { dto ->
        val open = dto.open.toDoubleOrNull() ?: return@mapNotNull null
        val high = dto.high.toDoubleOrNull() ?: return@mapNotNull null
        val low = dto.low.toDoubleOrNull() ?: return@mapNotNull null
        val close = dto.close.toDoubleOrNull() ?: return@mapNotNull null
        val vol = dto.quoteVol?.toDoubleOrNull() ?: dto.baseVol?.toDoubleOrNull() ?: 0.0
        KlineCandle(
          openTimeMillis = dto.time,
          open = open,
          high = high,
          low = low,
          close = close,
          volume = vol,
          closeTimeMillis = dto.time + intervalSeconds * 1000L - 1L,
        )
      }
      .sortedBy { it.openTimeMillis }
  }

  private suspend fun fetchBitunixPaginatedKlines(
    symbol: String,
    interval: String,
    intervalSeconds: Int,
    desiredBars: Int,
  ): List<KlineCandle> {
    val targetBars = desiredBars.coerceIn(20, 2000)
    val maxPages = ((targetBars + 199) / 200).coerceIn(1, 10)
    val collected = LinkedHashMap<Long, KlineCandle>()
    var endTime: Long? = null

    for (pageIdx in 0 until maxPages) {
      val page = runCatching {
        fetchBitunixNativeKlines(
          symbol = symbol,
          interval = interval,
          intervalSeconds = intervalSeconds,
          limit = 200,
          endTime = endTime,
        )
      }.getOrDefault(emptyList())
      if (page.isEmpty()) break

      val previousOldest = collected.keys.minOrNull()
      page.forEach { candle ->
        collected[candle.openTimeMillis] = candle
      }
      val newestOldest = page.first().openTimeMillis
      if (previousOldest != null && newestOldest >= previousOldest) break
      if (collected.size >= targetBars || page.size < 100) break
      endTime = newestOldest
    }

    return collected.values.sortedBy { it.openTimeMillis }
  }

  private suspend fun fetchCustomAggregatedCandles(
    symbol: String,
    timeframe: ChartTimeframe,
  ): List<KlineCandle> {
    val targetSeconds = timeframe.secondsPerCandle.coerceAtLeast(60)
    val nativeCandidates = listOf(
      "1w" to 604_800,
      "3d" to 259_200,
      "1d" to 86_400,
      "12h" to 43_200,
      "8h" to 28_800,
      "6h" to 21_600,
      "4h" to 14_400,
      "2h" to 7_200,
      "1h" to 3_600,
      "30m" to 1_800,
      "15m" to 900,
      "5m" to 300,
      "1m" to 60,
    )
    val (baseInterval, baseSeconds) = nativeCandidates.firstOrNull { (_, secs) ->
      secs <= targetSeconds && targetSeconds % secs == 0
    } ?: ("1m" to 60)

    val ratio = (targetSeconds / baseSeconds).coerceAtLeast(1)
    val desiredBaseBars = (ratio * 110).coerceIn(140, 2000)

    // 1. Primary: Bitunix Futures paginated klines (matches Bitunix prices & works for all futures pairs)
    val bitunixBase = fetchBitunixPaginatedKlines(symbol, baseInterval, baseSeconds, desiredBaseBars)
    if (bitunixBase.isNotEmpty()) {
      val aggregated = aggregateCandles(bitunixBase, targetSeconds)
      if (aggregated.size >= 40) return aggregated
      val binanceExtended = fetchBinancePaginatedKlines(symbol, baseInterval, desiredBaseBars)
      val binanceAgg = aggregateCandles(binanceExtended, targetSeconds)
      return if (binanceAgg.size > aggregated.size) binanceAgg else aggregated
    }

    // 2. Fallback: Binance paginated history
    val binanceFallback = fetchBinancePaginatedKlines(symbol, baseInterval, desiredBaseBars)
    return aggregateCandles(binanceFallback, targetSeconds)
  }

  private suspend fun fetchSecondsCandles(
    symbol: String,
    timeframe: ChartTimeframe,
  ): List<KlineCandle> {
    val desiredOneSecBars = (timeframe.secondsPerCandle * 90).coerceIn(1000, 4000)
    val maxPages = ((desiredOneSecBars + 999) / 1000).coerceIn(1, 4)

    // 1. Try 1s historical backfill from Binance public market data (paginated up to 4000s so 30s-59s also render AO/ADX)
    val multiplierAndSymbol = resolveSpotSymbolCandidates(symbol)
    for ((candidateSymbol, scaleFactor) in multiplierAndSymbol) {
      val collected = LinkedHashMap<Long, KlineCandle>()
      var endTime: Long? = null
      for (pageIdx in 0 until maxPages) {
        val page = runCatching {
          val body = apiService.getKlinesRaw(
            url = BinanceApiService.BINANCE_SECONDS_KLINES_URL,
            symbol = candidateSymbol,
            interval = "1s",
            limit = 1000,
            endTime = endTime,
          )
          parseKlinesJson(body.string(), scaleFactor = scaleFactor)
        }.getOrNull().orEmpty()
        if (page.isEmpty()) break

        val previousOldest = collected.keys.minOrNull()
        page.forEach { candle -> collected[candle.openTimeMillis] = candle }
        val oldest = page.first().openTimeMillis
        if (previousOldest != null && oldest >= previousOldest) break
        if (collected.size >= desiredOneSecBars || page.size < 800) break
        endTime = oldest - 1L
      }

      if (collected.isNotEmpty()) {
        return aggregateCandles(collected.values.sortedBy { it.openTimeMillis }, timeframe.secondsPerCandle)
      }
    }

    // 2. Fallback: fetch latest 200 Bitunix 1m candles so all indicators (AO, ADX, EMA) appear while WebSocket streams live seconds
    return fetchBitunixNativeKlines(symbol, "1m", 60, 200)
  }

  private suspend fun fetchBinancePaginatedKlines(
    symbol: String,
    interval: String,
    desiredBars: Int,
  ): List<KlineCandle> {
    val targetBars = desiredBars.coerceIn(20, 2000)
    val maxPages = ((targetBars + 999) / 1000).coerceIn(1, 2)
    val candidates = resolveSpotSymbolCandidates(symbol)
    for ((candidateSymbol, scale) in candidates) {
      val collected = LinkedHashMap<Long, KlineCandle>()
      var endTime: Long? = null
      for (pageIdx in 0 until maxPages) {
        val page = runCatching {
          val body = apiService.getKlinesRaw(
            url = BinanceApiService.BINANCE_SECONDS_KLINES_URL,
            symbol = candidateSymbol,
            interval = interval,
            limit = targetBars.coerceIn(20, 1000),
            endTime = endTime,
          )
          parseKlinesJson(body.string(), scaleFactor = scale)
        }.getOrNull().orEmpty()
        if (page.isEmpty()) break

        val previousOldest = collected.keys.minOrNull()
        page.forEach { candle -> collected[candle.openTimeMillis] = candle }
        val oldest = page.first().openTimeMillis
        if (previousOldest != null && oldest >= previousOldest) break
        if (collected.size >= targetBars || page.size < 800) break
        endTime = oldest - 1L
      }
      if (collected.isNotEmpty()) return collected.values.sortedBy { it.openTimeMillis }
    }
    return emptyList()
  }

  private suspend fun fetchBinanceFallbackKlines(
    symbol: String,
    interval: String,
    limit: Int,
  ): List<KlineCandle> = fetchBinancePaginatedKlines(symbol, interval, limit)

  fun observeBitunixLiveTrades(symbol: String): Flow<LiveTradeTick> = callbackFlow {
    val request = Request.Builder()
      .url(BinanceApiService.BITUNIX_WS_URL)
      .build()

    val listener = object : WebSocketListener() {
      override fun onOpen(webSocket: WebSocket, response: Response) {
        val subscribePayload = JSONObject().apply {
          put("op", "subscribe")
          put(
            "args",
            JSONArray().put(
              JSONObject().apply {
                put("symbol", symbol)
                put("ch", "trade")
              },
            ),
          )
        }
        webSocket.send(subscribePayload.toString())
      }

      override fun onMessage(webSocket: WebSocket, text: String) {
        parseBitunixWsTrade(text).forEach { tick ->
          trySend(tick)
        }
      }
    }

    val ws = okHttpClient.newWebSocket(request, listener)
    awaitClose {
      ws.close(1000, "closed")
    }
  }

  private fun parseBitunixWsTrade(text: String): List<LiveTradeTick> {
    return runCatching {
      val root = JSONObject(text)
      if (root.optString("ch") != "trade") return@runCatching emptyList()
      val dataArr = root.optJSONArray("data") ?: return@runCatching emptyList()
      val ticks = mutableListOf<LiveTradeTick>()
      for (i in 0 until dataArr.length()) {
        val item = dataArr.optJSONObject(i) ?: continue
        val price = item.optString("p").ifEmpty { item.optString("price") }.toDoubleOrNull() ?: continue
        val vol = item.optString("v").ifEmpty { item.optString("qty") }.toDoubleOrNull() ?: 0.0
        val ts = item.optLong("t", System.currentTimeMillis())
        ticks.add(LiveTradeTick(price = price, volume = vol, timestampMillis = ts))
      }
      ticks
    }.getOrDefault(emptyList())
  }

  private fun resolveSpotSymbolCandidates(symbol: String): List<Pair<String, Double>> {
    val list = mutableListOf(symbol to 1.0)
    if (symbol.startsWith("10000")) {
      list.add(symbol.removePrefix("10000") to 10_000.0)
    } else if (symbol.startsWith("1000")) {
      list.add(symbol.removePrefix("1000") to 1_000.0)
    }
    return list
  }

  internal fun aggregateCandles(
    baseCandles: List<KlineCandle>,
    bucketSeconds: Int,
  ): List<KlineCandle> {
    if (bucketSeconds <= 1 || baseCandles.isEmpty()) return baseCandles
    val sorted = baseCandles.sortedBy { it.openTimeMillis }
    val bucketMillis = bucketSeconds * 1000L
    val grouped = linkedMapOf<Long, MutableList<KlineCandle>>()
    for (candle in sorted) {
      val bucketStart = (candle.openTimeMillis / bucketMillis) * bucketMillis
      grouped.getOrPut(bucketStart) { mutableListOf() }.add(candle)
    }
    return grouped.entries.map { (bucketStart, items) ->
      KlineCandle(
        openTimeMillis = bucketStart,
        open = items.first().open,
        high = items.maxOf { it.high },
        low = items.minOf { it.low },
        close = items.last().close,
        volume = items.sumOf { it.volume },
        closeTimeMillis = bucketStart + bucketMillis - 1L,
      )
    }
  }

  internal fun parseKlinesJson(rawJson: String, scaleFactor: Double = 1.0): List<KlineCandle> {
    val candles = mutableListOf<KlineCandle>()
    val reader = JsonReader.of(Buffer().writeUtf8(rawJson))
    reader.beginArray()
    while (reader.hasNext()) {
      reader.beginArray()
      var idx = 0
      var openTime = 0L
      var open: Double? = null
      var high: Double? = null
      var low: Double? = null
      var close: Double? = null
      var volume = 0.0
      var closeTime = 0L
      while (reader.hasNext()) {
        when (idx) {
          0 -> openTime = reader.nextLong()
          1 -> open = reader.nextString().toDoubleOrNull()?.times(scaleFactor)
          2 -> high = reader.nextString().toDoubleOrNull()?.times(scaleFactor)
          3 -> low = reader.nextString().toDoubleOrNull()?.times(scaleFactor)
          4 -> close = reader.nextString().toDoubleOrNull()?.times(scaleFactor)
          5 -> volume = reader.nextString().toDoubleOrNull() ?: 0.0
          6 -> closeTime = reader.nextLong()
          else -> reader.skipValue()
        }
        idx++
      }
      reader.endArray()
      if (open != null && high != null && low != null && close != null) {
        candles.add(
          KlineCandle(
            openTimeMillis = openTime,
            open = open,
            high = high,
            low = low,
            close = close,
            volume = volume,
            closeTimeMillis = if (closeTime > 0L) closeTime else openTime,
          ),
        )
      }
    }
    reader.endArray()
    return candles
  }

  internal fun mapBitunixTickers(dtos: List<BitunixTickerDto>): List<MarketCoin> {
    return dtos.mapNotNull { dto ->
      val parsed = BinanceSymbolParser.parse(dto.symbol) ?: return@mapNotNull null
      val rawPrice = dto.lastPrice?.takeIf { it.isNotBlank() }
        ?: dto.last?.takeIf { it.isNotBlank() }
        ?: dto.markPrice?.takeIf { it.isNotBlank() }
        ?: return@mapNotNull null
      val lastPrice = rawPrice.toDoubleOrNull() ?: return@mapNotNull null
      val openPrice = dto.open?.toDoubleOrNull() ?: return@mapNotNull null
      if (lastPrice <= 0.0 || openPrice <= 0.0) return@mapNotNull null

      val quoteVol = dto.quoteVol?.toDoubleOrNull() ?: 0.0
      if (quoteVol <= 0.0) return@mapNotNull null

      val rawHigh = dto.high?.takeIf { it.isNotBlank() } ?: rawPrice
      val rawLow = dto.low?.takeIf { it.isNotBlank() } ?: rawPrice
      val highPrice = rawHigh.toDoubleOrNull() ?: lastPrice
      val lowPrice = rawLow.toDoubleOrNull() ?: lastPrice
      val changePct = ((lastPrice - openPrice) / openPrice) * 100.0

      MarketCoin(
        symbol = dto.symbol,
        baseAsset = parsed.first,
        quoteAsset = parsed.second,
        rawLastPrice = rawPrice,
        lastPrice = lastPrice,
        rawHighPrice = rawHigh,
        highPrice = highPrice,
        rawLowPrice = rawLow,
        lowPrice = lowPrice,
        quoteVolume = quoteVol,
        priceChangePercent = changePct,
      )
    }
  }
}
