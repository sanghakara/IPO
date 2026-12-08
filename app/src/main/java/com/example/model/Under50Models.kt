package com.example.model

enum class BreakoutStage(
    val label: String,
    val shortLabel: String,
    val isBullish: Boolean,
    val isBearish: Boolean
) {
    COILED_BREAKOUT("Breakout Ready (3-4M)", "BREAKOUT READY", isBullish = true, isBearish = false),
    EARLY_MOMENTUM("Early Momentum", "EARLY BOOM", isBullish = true, isBearish = false),
    VALUE_ACCUMULATION("Long-Term Base", "ACCUMULATE", isBullish = true, isBearish = false),
    EXTENDED_WAIT("Wait for Dip", "WAIT DIP", isBullish = false, isBearish = false),
    AVOID_WEAK("Weak / High Risk", "HIGH RISK", isBullish = false, isBearish = true)
}

enum class VolatilityRiskLevel(val label: String) {
    MODERATE("Mod Volatility"),
    ELEVATED("Elevated Vol"),
    HIGH("High Volatility")
}

data class Under50StockOpportunity(
    val yahooSymbol: String,
    val symbol: String,
    val displayName: String,
    val sectorOrTag: String,
    val lastPrice: Double,
    val dayChangePercent: Double,
    val threeMonthReturnPercent: Double,
    val oneYearReturnPercent: Double,
    val twoYearCagrPercent: Double,
    val boomScore3To4M: Int, // 0..100 breakout/momentum score for 3-4 month horizon
    val longTermHoldScore: Int, // 0..100 durability/compounding score for 1-2Y+ hold
    val combinedScore: Int, // 0..100 weighted dual-horizon score
    val stage: BreakoutStage,
    val riskLevel: VolatilityRiskLevel,
    val volumeSurgeRatio: Double, // 15-day avg vol / 60-day avg vol
    val baseTightnessPercent: Double, // 20-day range compression %
    val buyZoneLow: Double,
    val buyZoneHigh: Double,
    val target3To4Month: Double,
    val upside3To4MonthPercent: Double,
    val targetLongTerm: Double,
    val upsideLongTermPercent: Double,
    val stopLoss: Double,
    val downsideRiskPercent: Double,
    val catalystNotes: List<String>,
    val longTermAnalysis: LongTermStockAnalysis
)

enum class Under50Filter(val label: String) {
    STRICT_UNDER_50("Under ₹50"),
    TOP_3_4M_BOOM("Top 3-4M Boom"),
    BEST_LONG_HOLD("Best Long Hold"),
    BREAKOUT_READY("Breakout Ready"),
    ALL_LOW_PRICE("All ≤ ₹65")
}
