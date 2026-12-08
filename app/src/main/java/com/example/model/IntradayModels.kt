package com.example.model

enum class IntradaySignal(
    val label: String,
    val shortLabel: String,
    val isBullish: Boolean,
    val isBearish: Boolean
) {
    STRONG_BUY("Strong Buy", "STRONG BUY", isBullish = true, isBearish = false),
    BUY("Buy", "BUY", isBullish = true, isBearish = false),
    NEUTRAL("Wait / Range", "RANGE", isBullish = false, isBearish = false),
    SELL("Sell", "SELL", isBullish = false, isBearish = true),
    STRONG_SELL("Strong Sell", "STRONG SELL", isBullish = false, isBearish = true)
}

data class IntradayCandle(
    val timestampEpochSec: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
)

data class PivotLevels(
    val pivot: Double,
    val r1: Double,
    val r2: Double,
    val s1: Double,
    val s2: Double
)

data class IntradayIndicatorVote(
    val name: String,
    val valueLabel: String,
    val bias: IndicatorBias
)

data class IntradayAssetAnalysis(
    val symbol: String,
    val displayName: String,
    val sectorOrTag: String,
    val isIndex: Boolean,
    val lastPrice: Double,
    val previousClose: Double,
    val changePoints: Double,
    val changePercent: Double,
    val dayHigh: Double,
    val dayLow: Double,
    val vwap: Double,
    val ema9: Double,
    val ema21: Double,
    val rsi14: Double,
    val atr14: Double,
    val volumeSpikeRatio: Double,
    val hotScore: Int, // 0..100
    val signal: IntradaySignal,
    val entryPrice: Double,
    val target1: Double,
    val target2: Double,
    val stopLoss: Double,
    val riskReward: Double,
    val pivots: PivotLevels,
    val reasons: List<String>,
    val sparklinePrices: List<Double>,
    val marketStateLabel: String,
    val yahooSymbol: String = "",
    val currencySymbol: String = "₹",
    val supertrendLevel: Double = vwap,
    val supertrendBullish: Boolean = signal.isBullish,
    val macdHistogram: Double = 0.0,
    val bollingerUpper: Double = dayHigh,
    val bollingerLower: Double = dayLow,
    val bullishIndicatorCount: Int = 0,
    val bearishIndicatorCount: Int = 0,
    val indicatorVotes: List<IntradayIndicatorVote> = emptyList()
)

enum class NewsSentiment(val label: String) {
    BULLISH("Bullish"),
    BEARISH("Bearish"),
    NEUTRAL("Market Update")
}

data class MarketNewsItem(
    val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val link: String,
    val publishedAtMillis: Long,
    val timeAgoLabel: String,
    val sentiment: NewsSentiment,
    val tags: List<String>
)

enum class IntradaySubTab(val label: String) {
    MY_STOCKS("My Stocks"),
    PENNY_BOOM("Penny Boom"),
    UNDER_50("Under ₹50"),
    LONG_TERM_1_2Y("1-2Y Long"),
    HOT_STOCKS("Intraday"),
    NIFTY_INDEX("Indices"),
    LIVE_NEWS("News")
}

enum class HotStockFilter(val label: String) {
    ALL("All Signals"),
    BUY_CALLS("Buy Calls"),
    SELL_CALLS("Sell Calls"),
    TOP_MOVERS("Top Movers"),
    VOLUME_SURGE("Vol Surge")
}

enum class NewsFilter(val label: String) {
    ALL("All News"),
    BULLISH("Bullish"),
    BEARISH("Bearish"),
    NIFTY("Nifty / Index")
}

data class IntradayMarketSnapshot(
    val indices: List<IntradayAssetAnalysis>,
    val hotStocks: List<IntradayAssetAnalysis>,
    val news: List<MarketNewsItem>,
    val fetchedAtMillis: Long
)
