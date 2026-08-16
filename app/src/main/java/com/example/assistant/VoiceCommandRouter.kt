package com.example.assistant

import com.example.data.repository.MarketDataResult
import com.example.data.repository.MarketRepository
import com.example.domain.trading.TradingAnalyzerEngine

class VoiceCommandRouter(
    private val marketRepository: MarketRepository = MarketRepository(),
    private val engine: TradingAnalyzerEngine = TradingAnalyzerEngine
) {
    data class CommandResult(val spoken: String, val openAnalyzer: Boolean = false)

    suspend fun handle(text: String): CommandResult {
        val normalized = text.trim().lowercase()
        if (normalized.isBlank()) return CommandResult("আমি শুনতে পাইনি। আবার বলুন।")
        if (normalized.contains("stop listening") || normalized.contains("বন্ধ হও") || normalized.contains("বন্ধ কর")) {
            return CommandResult("ঠিক আছে। HEY JANNAT listening বন্ধ করছি।")
        }
        val symbol = detectSymbol(normalized)
        if (symbol != null && (normalized.contains("analy") || normalized.contains("analyz") || normalized.contains("analysis") || normalized.contains("analyze") || normalized.contains("বিশ্লেষণ") || normalized.contains("চেক"))) {
            val timeframe = detectTimeframe(normalized)
            return when (val result = marketRepository.fetchMarketCandles(symbol, timeframe)) {
                is MarketDataResult.Success -> {
                    val analysis = engine.runConfirmationEngine(result.candles)
                    val direction = analysis.direction
                    val risk = when {
                        analysis.score >= 6 -> "MEDIUM"
                        analysis.score >= 4 -> "MEDIUM-HIGH"
                        else -> "HIGH"
                    }
                    val levels = analysis.levels
                    val spoken = buildString {
                        append("$symbol $timeframe analysis complete. ")
                        append("Signal $direction. Trend ${analysis.trend}. Score ${analysis.score}. ")
                        append("Risk $risk. ")
                        levels?.let {
                            append("Entry ${fmt(it.entry)}, stop loss ${fmt(it.sl)}, target one ${fmt(it.tp1)}. ")
                        }
                        append("This is an analytical setup, not a guaranteed result.")
                    }
                    CommandResult(spoken, openAnalyzer = true)
                }
                is MarketDataResult.Error -> CommandResult("Live market data পাওয়া যায়নি। ${result.message}")
            }
        }
        return when {
            normalized.contains("time") || normalized.contains("সময়") -> {
                val now = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
                CommandResult("এখন সময় $now।")
            }
            normalized.contains("hello") || normalized.contains("hi") || normalized.contains("হ্যালো") -> CommandResult("হ্যালো। আমি HEY JANNAT। কীভাবে সাহায্য করতে পারি?")
            normalized.contains("who are you") || normalized.contains("কে তুমি") -> CommandResult("আমি HEY JANNAT, এই অ্যাপের AI voice assistant।")
            else -> CommandResult("আমি আপনার কথা বুঝেছি, কিন্তু এই command এখনো যুক্ত করা হয়নি। আপনি বলতে পারেন, Hey Jannat, BTCUSD analyze করো।")
        }
    }

    private fun detectSymbol(text: String): String? = when {
        text.contains("btc") || text.contains("bitcoin") -> "BTC/USD"
        text.contains("eurusd") || text.contains("eur usd") || text.contains("euro dollar") -> "EUR/USD"
        text.contains("xauusd") || text.contains("xau usd") || text.contains("gold") || text.contains("গোল্ড") -> "XAU/USD"
        text.contains("aapl") -> "AAPL"
        text.contains("tsla") -> "TSLA"
        text.contains("nvda") -> "NVDA"
        else -> null
    }

    private fun detectTimeframe(text: String): String = when {
        text.contains("1 minute") || text.contains("1m") || text.contains("এক মিনিট") -> "1m"
        text.contains("5 minute") || text.contains("5m") || text.contains("পাঁচ মিনিট") -> "5m"
        text.contains("15 minute") || text.contains("15m") || text.contains("পনেরো মিনিট") -> "15m"
        text.contains("4 hour") || text.contains("4h") || text.contains("চার ঘণ্টা") -> "4H"
        text.contains("1 day") || text.contains("daily") || text.contains("1d") || text.contains("দৈনিক") -> "1D"
        else -> "1H"
    }

    private fun fmt(v: Double): String = "%.4f".format(java.util.Locale.US, v)
}
