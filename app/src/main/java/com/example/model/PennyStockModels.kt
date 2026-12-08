package com.example.model

enum class PennyBoomSignal(
    val label: String,
    val shortLabel: String,
    val isBullish: Boolean,
    val isBearish: Boolean
) {
    IMMINENT_BREAKOUT("5-15D Breakout", "5-15D BOOM", isBullish = true, isBearish = false),
    SWING_ACCUMULATE("1-3M Boom Setup", "1-3M BOOM", isBullish = true, isBearish = false),
    VOLUME_WATCH("Volume Surge Watch", "VOL WATCH", isBullish = true, isBearish = false),
    OVERHEATED_WAIT("Overheated / Wait", "WAIT DIP", isBullish = false, isBearish = false),
    HIGH_RISK_AVOID("Weak / High Risk", "AVOID", isBullish = false, isBearish = true)
}

enum class PennyLiquidityTier(val label: String) {
    HIGH("High Liquidity"),
    MODERATE("Moderate Liq."),
    THIN("Thin / Circuit Risk")
}

data class PennyStockOpportunity(
    val yahooSymbol: String,
    val symbol: String,
    val displayName: String,
    val sectorOrTag: String,
    val lastPrice: Double,
    val dayChangePercent: Double,
    val fiveDayReturnPercent: Double,
    val oneMonthReturnPercent: Double,
    val daysBoomScore: Int, // 0..100 near-term 5-15 days spike score
    val monthsBoomScore: Int, // 0..100 medium-term 1-3 months boom score
    val overallScore: Int, // 0..100 combined score
    val signal: PennyBoomSignal,
    val liquidityTier: PennyLiquidityTier,
    val volumeBlastRatio3D: Double, // 3-day avg vol / 30-day avg vol
    val avgDailyTurnoverCr: Double, // average daily turnover in ₹ Crore
    val buyZoneLow: Double,
    val buyZoneHigh: Double,
    val targetDays: Double, // 5-15 days swing target
    val upsideDaysPercent: Double,
    val targetMonths: Double, // 1-3 months boom target
    val upsideMonthsPercent: Double,
    val strictStopLoss: Double,
    val downsideRiskPercent: Double,
    val triggerNotes: List<String>,
    val longTermAnalysis: LongTermStockAnalysis
)

enum class PennyStockFilter(val label: String) {
    UNDER_20("Under ₹20"),
    UNDER_10("Under ₹10"),
    DAYS_SPIKE("5-15D Spike"),
    MONTHS_BOOM("1-3M Boom"),
    VOLUME_BLAST("Vol Blast"),
    ALL_PENNY("All ≤ ₹30")
}
