package com.example.model

enum class GuruVerdict(
    val title: String,
    val shortBadge: String,
    val actionHeadline: String
) {
    SELL_ON_LISTING(
        title = "Sell on Listing",
        shortBadge = "Sell @ Open",
        actionHeadline = "Book Listing Gains Near Open"
    ),
    BOOK_PARTIAL_HOLD_REST(
        title = "Sell Partial & Hold",
        shortBadge = "Book 50% · Hold",
        actionHeadline = "Book Partial Profit & Trail Rest"
    ),
    HOLD_FOR_MOMENTUM(
        title = "Hold 2–3 Days",
        shortBadge = "Hold · Trail SL",
        actionHeadline = "Hold for Post-Listing Momentum"
    ),
    STRICT_SL_EXIT(
        title = "Strict SL / Exit",
        shortBadge = "Exit / Tight SL",
        actionHeadline = "Protect Capital & Exit on Bounce"
    )
}

enum class ForecastConfidence(val label: String) {
    HIGH("High Conviction"),
    MODERATE("Moderate"),
    SPECULATIVE("Speculative")
}

data class DayForecast(
    val dayNumber: Int,
    val dayLabel: String,
    val sessionTag: String,
    val expectedPrice: Double,
    val rangeLow: Double,
    val rangeHigh: Double,
    val gainVsIssuePercent: Double,
    val trendTag: String,
    val guruAction: String
)

data class MarketGuruInsight(
    val verdict: GuruVerdict,
    val confidence: ForecastConfidence,
    val sellAtPrice: Double,
    val holdTargetPrice: Double,
    val strictStopLoss: Double,
    val bookPercentSuggestion: Int,
    val headlineSummary: String,
    val guruReasons: List<String>,
    val threeDayForecast: List<DayForecast>
)
