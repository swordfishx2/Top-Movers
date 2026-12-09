package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BitunixTickersResponse(
  val code: Int = 0,
  val msg: String? = null,
  val data: List<BitunixTickerDto>? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixTickerDto(
  val symbol: String = "",
  val markPrice: String? = null,
  val lastPrice: String? = null,
  val last: String? = null,
  val open: String? = null,
  val high: String? = null,
  val low: String? = null,
  val quoteVol: String? = null,
  val baseVol: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixKlineResponse(
  val code: Int = 0,
  val msg: String? = null,
  val data: List<BitunixKlineDto>? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixKlineDto(
  val open: String = "0",
  val high: String = "0",
  val low: String = "0",
  val close: String = "0",
  val quoteVol: String? = null,
  val baseVol: String? = null,
  val time: Long = 0L,
)
