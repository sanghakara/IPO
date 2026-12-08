package com.example.model

data class SavedStockEntry(
    val yahooSymbol: String,
    val shortSymbol: String,
    val companyName: String,
    val sectorOrTag: String,
    val addedAtMillis: Long = System.currentTimeMillis()
)

enum class InvestDecision(
    val badgeText: String,
    val actionTitle: String,
    val isPositive: Boolean,
    val isNegative: Boolean
) {
    INVEST_NOW("YES · INVEST", "Good to Invest Now", isPositive = true, isNegative = false),
    ACCUMULATE_ON_DIPS("BUY ON DIPS", "Invest Gradually on Dips", isPositive = true, isNegative = false),
    WAIT_AND_WATCH("WAIT · WATCH", "Hold / Wait for Clarity", isPositive = false, isNegative = false),
    DO_NOT_INVEST("AVOID · NO", "Avoid / Do Not Invest Now", isPositive = false, isNegative = true)
}

data class StockPredictionSummary(
    val decision: InvestDecision,
    val confidencePercent: Int,
    val plainVerdict: String,
    val target3Month: Double,
    val upside3MonthPercent: Double,
    val target6Month: Double,
    val upside6MonthPercent: Double,
    val target1Year: Double,
    val upside1YearPercent: Double,
    val target2Year: Double,
    val upside2YearPercent: Double,
    val idealEntryLabel: String,
    val stopLossPrice: Double,
    val downsideRiskPercent: Double
)

data class MySavedStockAnalysis(
    val entry: SavedStockEntry,
    val longTerm: LongTermStockAnalysis,
    val prediction: StockPredictionSummary
)
