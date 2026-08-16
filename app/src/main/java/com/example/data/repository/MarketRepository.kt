package com.example.data.repository

import com.example.BuildConfig
import com.example.data.remote.FinnhubApiService
import com.example.data.remote.TwelveDataApiService
import com.example.domain.trading.Candle

sealed class MarketDataResult {
    data class Success(val candles: List<Candle>, val source: String) : MarketDataResult()
    data class Error(val message: String) : MarketDataResult()
}

class MarketRepository(
    private val apiService: TwelveDataApiService = TwelveDataApiService.create(),
    private val finnhubApi: FinnhubApiService = FinnhubApiService.create()
) {
    val supportedSymbols = listOf("BTC/USD", "EUR/USD", "XAU/USD", "AAPL", "TSLA", "NVDA")
    val supportedTimeframes = listOf("1m", "5m", "15m", "1H", "4H", "1D")

    private val timeframeIntervalMap = mapOf("1m" to "1min", "5m" to "5min", "15m" to "15min", "1H" to "1h", "4H" to "4h", "1D" to "1day")

    suspend fun fetchMarketCandles(symbol: String, timeframe: String): MarketDataResult {
        val twelveKey = BuildConfig.TWELVE_DATA_API_KEY
        val interval = timeframeIntervalMap[timeframe] ?: "1h"
        if (twelveKey.isNotBlank() && twelveKey != "YOUR_TWELVE_DATA_API_KEY_HERE") {
            runCatching {
                val response = apiService.getTimeSeries(symbol, interval, 100, "ASC", twelveKey)
                if (response.isSuccessful) {
                    val body = response.body()
                    val candles = body?.values.orEmpty().mapNotNull { v ->
                        val o = v.open.toDoubleOrNull(); val h = v.high.toDoubleOrNull(); val l = v.low.toDoubleOrNull(); val c = v.close.toDoubleOrNull()
                        if (o != null && h != null && l != null && c != null) Candle(v.datetime, o, h, l, c, v.volume?.toDoubleOrNull()) else null
                    }
                    if (candles.isNotEmpty()) return MarketDataResult.Success(candles, "Twelve Data")
                }
            }
        }
        return fetchFromFinnhub(symbol, timeframe)
    }

    private suspend fun fetchFromFinnhub(symbol: String, timeframe: String): MarketDataResult {
        val key = BuildConfig.FINNHUB_API_KEY
        if (key.isBlank() || key == "YOUR_FINNHUB_API_KEY_HERE") return MarketDataResult.Error("Twelve Data unavailable and Finnhub API key is missing.")
        val now = System.currentTimeMillis() / 1000
        val seconds = when (timeframe) { "1m" -> 86400L * 2; "5m" -> 86400L * 5; "15m" -> 86400L * 14; "1H" -> 86400L * 90; "4H" -> 86400L * 180; else -> 86400L * 730 }
        val resolution = when (timeframe) { "1m" -> "1"; "5m" -> "5"; "15m" -> "15"; "1H" -> "60"; "4H" -> "60"; else -> "D" }
        return try {
            val response = when {
                symbol == "BTC/USD" -> finnhubApi.cryptoCandle("BINANCE:BTCUSDT", resolution, now - seconds, now, key)
                symbol.contains("/") -> finnhubApi.forexCandle("OANDA:${symbol.replace('/', '_')}", resolution, now - seconds, now, key)
                else -> finnhubApi.stockCandle(symbol, resolution, now - seconds, now, key)
            }
            if (!response.isSuccessful) return MarketDataResult.Error("Finnhub HTTP ${response.code()}: ${response.message()}")
            val b = response.body() ?: return MarketDataResult.Error("Finnhub returned no data.")
            if (b.status != null && b.status != "ok") return MarketDataResult.Error("Finnhub status: ${b.status}")
            val ts = b.timestamp.orEmpty(); val o = b.open.orEmpty(); val h = b.high.orEmpty(); val l = b.low.orEmpty(); val c = b.close.orEmpty(); val v = b.volume.orEmpty()
            val n = listOf(ts.size, o.size, h.size, l.size, c.size).minOrNull() ?: 0
            if (n == 0) return MarketDataResult.Error("Finnhub returned no candles.")
            val candles = (0 until n).map { i -> Candle(ts[i].toString(), o[i], h[i], l[i], c[i], v.getOrNull(i)) }
            MarketDataResult.Success(candles, "Finnhub")
        } catch (e: Exception) {
            MarketDataResult.Error("Finnhub network error: ${e.localizedMessage ?: "Unable to connect."}")
        }
    }

    suspend fun testApiConnection(): Boolean = when (fetchMarketCandles("BTC/USD", "1H")) { is MarketDataResult.Success -> true; is MarketDataResult.Error -> false }
}
