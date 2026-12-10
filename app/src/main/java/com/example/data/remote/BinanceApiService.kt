package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

interface BinanceApiService {
  @GET
  suspend fun getBitunixTickers(
    @Url url: String = BITUNIX_TICKERS_URL,
    @Query("symbols") symbols: String? = null,
  ): BitunixTickersResponse

  @GET
  suspend fun getBitunixKlines(
    @Url url: String = BITUNIX_KLINES_URL,
    @Query("symbol") symbol: String,
    @Query("interval") interval: String,
    @Query("limit") limit: Int = 200,
    @Query("endTime") endTime: Long? = null,
    @Query("type") type: String = "LAST_PRICE",
  ): BitunixKlineResponse

  @GET
  suspend fun getKlinesRaw(
    @Url url: String,
    @Query("symbol") symbol: String,
    @Query("interval") interval: String,
    @Query("limit") limit: Int = 1000,
    @Query("endTime") endTime: Long? = null,
  ): ResponseBody

  @GET
  suspend fun get24hrTickersFallback(@Url url: String): List<BinanceTickerDto>

  companion object {
    const val BITUNIX_TICKERS_URL = "https://fapi.bitunix.com/api/v1/futures/market/tickers"
    const val BITUNIX_KLINES_URL = "https://fapi.bitunix.com/api/v1/futures/market/kline"
    const val BITUNIX_WS_URL = "wss://fapi.bitunix.com/public/"

    const val BINANCE_SECONDS_KLINES_URL = "https://data-api.binance.vision/api/v3/klines"
    const val BINANCE_FALLBACK_TICKERS_URL = "https://data-api.binance.vision/api/v3/ticker/24hr"

    fun createOkHttpClient(): OkHttpClient {
      return OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()
    }

    fun create(client: OkHttpClient = createOkHttpClient()): BinanceApiService {
      val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

      return Retrofit.Builder()
        .baseUrl("https://fapi.bitunix.com/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(BinanceApiService::class.java)
    }
  }
}
