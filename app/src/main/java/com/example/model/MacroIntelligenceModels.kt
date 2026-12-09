package com.example.model

enum class MarketRegime(
    val label: String,
    val shortLabel: String,
    val multiplier: Double,
    val summary: String
) {
    STRONG_BULL(
        label = "Strong Bull Market",
        shortLabel = "Bull",
        multiplier = 1.07,
        summary = "Nifty 50 leads above rising 50 & 200 DMA with steady global liquidity."
    ),
    HEALTHY_UPTREND(
        label = "Healthy Uptrend",
        shortLabel = "Uptrend",
        multiplier = 1.03,
        summary = "Broader market above 200 DMA; pullbacks attract institutional buyers."
    ),
    SIDEWAYS_CAUTIOUS(
        label = "Sideways / Cautious",
        shortLabel = "Neutral",
        multiplier = 0.98,
        summary = "Index consolidating near moving averages; selective stock picking works best."
    ),
    CORRECTION(
        label = "Market Correction",
        shortLabel = "Correction",
        multiplier = 0.91,
        summary = "Nifty below 50 DMA with pressure on rallies; targets trimmed conservatively."
    ),
    BEAR_RISK_OFF(
        label = "Risk-Off / Bear Market",
        shortLabel = "Risk-Off",
        multiplier = 0.84,
        summary = "Nifty below 200 DMA with heavy risk aversion; protect capital and reduce targets."
    )
}

enum class CrowdPsychologyState(
    val label: String,
    val shortLabel: String,
    val note: String
) {
    EXTREME_FEAR(
        label = "Extreme Fear (Panic)",
        shortLabel = "Panic",
        note = "High VIX signals emotional selling. Historically strong long-term accumulation zone for quality companies, but avoid leverage."
    ),
    FEAR_CAUTIOUS(
        label = "Cautious / Nervous",
        shortLabel = "Fear",
        note = "Elevated volatility makes retail traders hesitant; staggered buying works better than chasing breakouts."
    ),
    CALM_BALANCED(
        label = "Calm & Balanced",
        shortLabel = "Calm",
        note = "Healthy VIX range (12–17) supports orderly trends with lower whipsaw risk."
    ),
    GREED_OPTIMISM(
        label = "Optimistic / Greed",
        shortLabel = "Greed",
        note = "Low VIX and rising prices spark retail FOMO. Respect buy zones and never chase vertical green candles."
    ),
    EXTREME_EUPHORIA(
        label = "Extreme Euphoria (FOMO)",
        shortLabel = "Euphoria",
        note = "Complacent crowd mood raises sudden pullback & IPO flipper-dump risk. Book partial profits into strength."
    )
}

enum class GeopoliticalRiskLevel(
    val label: String,
    val shortLabel: String,
    val multiplier: Double,
    val note: String
) {
    LOW(
        label = "Low Geo Risk",
        shortLabel = "Low",
        multiplier = 1.02,
        note = "Brent Crude, Gold, and global headlines are calm — favorable macro backdrop for Indian equities & IPOs."
    ),
    MODERATE(
        label = "Moderate Watch",
        shortLabel = "Moderate",
        multiplier = 0.98,
        note = "Normal global news flow and commodity fluctuations; monitor oil & USD/INR trends."
    ),
    ELEVATED(
        label = "Elevated Geo Stress",
        shortLabel = "Elevated",
        multiplier = 0.92,
        note = "Rising Crude/Gold or active global conflict/tariff headlines create FII volatility — targets trimmed defensively."
    ),
    HIGH_SHOCK(
        label = "High Geopolitical Shock",
        shortLabel = "High Risk",
        multiplier = 0.85,
        note = "Sharp oil/safe-haven gold surge or major geopolitical shock — expect gap volatility and protect downside strictly."
    )
}

data class MacroGeopoliticalSnapshot(
    val niftyPrice: Double,
    val niftyDayChangePct: Double,
    val niftyVs50DmaPct: Double,
    val niftyVs200DmaPct: Double,
    val sp500DayChangePct: Double,
    val indiaVix: Double,
    val usVix: Double,
    val fearGreedScore: Int, // 0 (Extreme Fear) .. 100 (Extreme Greed)
    val brentCrudePrice: Double,
    val brentCrude5DayChangePct: Double,
    val goldPriceUsd: Double,
    val gold5DayChangePct: Double,
    val usdInrPrice: Double,
    val usdInr5DayChangePct: Double,
    val us10yYield: Double,
    val marketRegime: MarketRegime,
    val crowdState: CrowdPsychologyState,
    val geoRiskLevel: GeopoliticalRiskLevel,
    val geoHeadlines: List<String>,
    val geoStressKeywordHits: Int,
    val combinedMultiplier: Double,
    val fetchedAtMillis: Long,
    val isLive: Boolean = true
)

data class CompanyBackData(
    val symbol: String,
    val marketCapCr: Double? = null,
    val peRatio: Double? = null,
    val roePercent: Double? = null,
    val rocePercent: Double? = null,
    val bookValue: Double? = null,
    val dividendYieldPercent: Double? = null,
    val salesGrowth3YPercent: Double? = null,
    val profitGrowth3YPercent: Double? = null,
    val fiveYearCagrPercent: Double? = null,
    val positiveYearsCount: Int = 0,
    val totalYearsAnalyzed: Int = 0,
    val worst5YearDrawdownPercent: Double? = null,
    val fundamentalScore: Int = 55, // 0..100
    val qualityLabel: String = "Standard Track Record",
    val fundamentalMultiplier: Double = 1.0, // 0.84..1.12
    val summaryNote: String = "",
    val sourceLabel: String = "Live 5Y History"
)

data class FivePillarScoreItem(
    val pillarName: String,
    val liveMetric: String,
    val status: StrategyCheckStatus,
    val impactNote: String
)

data class FivePillarIntelligenceReport(
    val targetMultiplier: Double,
    val adjustmentPercent: Double,
    val adjustmentHeadline: String,
    val pillars: List<FivePillarScoreItem>,
    val macroUsed: MacroGeopoliticalSnapshot?,
    val companyBackData: CompanyBackData?
)
