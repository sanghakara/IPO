package com.example.model

enum class LongTermVerdict(
    val label: String,
    val shortLabel: String,
    val isBullish: Boolean,
    val isBearish: Boolean
) {
    STRONG_BUY("Strong Buy (1-2Y)", "STRONG BUY", isBullish = true, isBearish = false),
    BUY_ON_DIPS("Buy on Dips", "BUY DIPS", isBullish = true, isBearish = false),
    HOLD_WATCH("Hold / Wait", "HOLD", isBullish = false, isBearish = false),
    BOOK_PROFIT("Book Partial Profit", "BOOK PROFIT", isBullish = false, isBearish = true),
    SELL_EXIT("Sell / Exit", "SELL / EXIT", isBullish = false, isBearish = true)
}

enum class IndicatorBias(val label: String) {
    BULLISH("Bullish"),
    BEARISH("Bearish"),
    NEUTRAL("Neutral")
}

data class DailyCandle(
    val timestampEpochSec: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
)

data class LongTermIndicatorCheck(
    val name: String,
    val valueLabel: String,
    val statusNote: String,
    val bias: IndicatorBias
)

data class LongTermStockAnalysis(
    val yahooSymbol: String,
    val symbol: String,
    val displayName: String,
    val sectorOrTag: String,
    val currencySymbol: String,
    val lastPrice: Double,
    val dayChangePercent: Double,
    val oneYearReturnPercent: Double,
    val twoYearCagrPercent: Double,
    val week52High: Double,
    val week52Low: Double,
    val positionIn52WeekRange: Double, // 0.0 (52W Low) .. 1.0 (52W High)
    val discountFrom52WHighPercent: Double,
    val sma50: Double,
    val sma200: Double,
    val distanceFrom200DmaPercent: Double,
    val isGoldenCross: Boolean,
    val rsi14Daily: Double,
    val macdLine: Double,
    val macdSignal: Double,
    val macdHistogram: Double,
    val annualizedVolatilityPercent: Double,
    val maxDrawdownPercent: Double,
    val accumulationRatio: Double, // >1.0 indicates accumulation
    val convictionScore: Int, // 0..100
    val verdict: LongTermVerdict,
    val buyZoneLow: Double,
    val buyZoneHigh: Double,
    val target1Year: Double,
    val target2Year: Double,
    val exitStopLoss: Double,
    val riskReward2Y: Double,
    val expectedUpside1YPercent: Double,
    val expectedUpside2YPercent: Double,
    val downsideRiskPercent: Double,
    val indicatorChecks: List<LongTermIndicatorCheck>,
    val thesisPoints: List<String>,
    val riskWarnings: List<String>,
    val chartCloses: List<Double>,
    val chartSma50: List<Double>,
    val chartSma200: List<Double>
)

data class StockSearchResult(
    val yahooSymbol: String,
    val shortSymbol: String,
    val companyName: String,
    val exchange: String,
    val sectorOrType: String
)

enum class LongTermFilter(val label: String) {
    ALL("All 1-2Y"),
    STRONG_BUY("Strong Buy"),
    BUY_DIPS("Buy Dips"),
    SELL_EXIT("Sell / Exit"),
    NEAR_200DMA("Near 200 DMA"),
    TOP_CAGR("Top 2Y CAGR")
}

enum class DeepDiveHorizonTab(val label: String) {
    LONG_TERM_1_2Y("1-2Y Long Term"),
    INTRADAY_INDICATORS("Intraday Signals")
}

data class DualHorizonStockReport(
    val yahooSymbol: String,
    val symbol: String,
    val displayName: String,
    val sectorOrTag: String,
    val longTerm: LongTermStockAnalysis?,
    val intraday: IntradayAssetAnalysis?,
    val fetchedAtMillis: Long,
    val companyBackData: CompanyBackData? = null
)
