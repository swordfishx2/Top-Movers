package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BinanceTickerDto(
  val symbol: String,
  val priceChangePercent: String,
  val lastPrice: String,
  val highPrice: String = "0",
  val lowPrice: String = "0",
  val quoteVolume: String,
  val volume: String,
  val count: Long,
)
