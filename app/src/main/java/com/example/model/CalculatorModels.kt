package com.example.model

enum class SubscriptionTier(
    val displayName: String,
    val shortName: String,
    val capitalRangeLabel: String,
    val minCapitalThreshold: Double,
    val maxCapitalCap: Double?,
    val supportsEmployeeDiscount: Boolean,
    val isSmeOnly: Boolean,
    val allotmentRuleSummary: String
) {
    RETAIL(
        displayName = "Retail (RII)",
        shortName = "Retail",
        capitalRangeLabel = "Up to ₹2L",
        minCapitalThreshold = 0.0,
        maxCapitalCap = 200_000.0,
        supportsEmployeeDiscount = false,
        isSmeOnly = false,
        allotmentRuleSummary = "Up to ₹2,00,000. When oversubscribed (>1x), SEBI conducts a lottery allotting 1 lot per winning PAN."
    ),
    SHNI(
        displayName = "Small HNI (sHNI)",
        shortName = "sHNI",
        capitalRangeLabel = "₹2L – ₹10L",
        minCapitalThreshold = 200_001.0,
        maxCapitalCap = 1_000_000.0,
        supportsEmployeeDiscount = false,
        isSmeOnly = false,
        allotmentRuleSummary = "₹2L to ₹10L bracket. On oversubscription, lottery allots the minimum sHNI lot block (~₹2L+)."
    ),
    BHNI(
        displayName = "Big HNI (bHNI)",
        shortName = "bHNI",
        capitalRangeLabel = "Above ₹10L",
        minCapitalThreshold = 1_000_001.0,
        maxCapitalCap = null,
        supportsEmployeeDiscount = false,
        isSmeOnly = false,
        allotmentRuleSummary = "Above ₹10,00,000. High-value NII bracket; minimum allotment equals one sHNI lot block (~₹2L+) on oversubscription."
    ),
    SHAREHOLDER(
        displayName = "Shareholder",
        shortName = "Shareholder",
        capitalRangeLabel = "Up to ₹2L",
        minCapitalThreshold = 0.0,
        maxCapitalCap = 200_000.0,
        supportsEmployeeDiscount = false,
        isSmeOnly = false,
        allotmentRuleSummary = "Reserved quota for eligible parent-company shareholders (up to ₹2L). Proportionate or lottery allotment."
    ),
    EMPLOYEE(
        displayName = "Employee",
        shortName = "Employee",
        capitalRangeLabel = "Up to ₹5L",
        minCapitalThreshold = 0.0,
        maxCapitalCap = 500_000.0,
        supportsEmployeeDiscount = true,
        isSmeOnly = false,
        allotmentRuleSummary = "Reserved for eligible employees. Supports per-share discount reducing your effective issue cost."
    ),
    SME_RETAIL(
        displayName = "SME Retail",
        shortName = "SME Retail",
        capitalRangeLabel = "Min 2 Lots",
        minCapitalThreshold = 0.0,
        maxCapitalCap = 300_000.0,
        supportsEmployeeDiscount = false,
        isSmeOnly = true,
        allotmentRuleSummary = "SME IPO retail category typically requires 2 lots (~₹2L+); lottery allotment on oversubscription."
    ),
    SME_HNI(
        displayName = "SME HNI (NII)",
        shortName = "SME HNI",
        capitalRangeLabel = "3+ Lots (>₹2L)",
        minCapitalThreshold = 200_001.0,
        maxCapitalCap = null,
        supportsEmployeeDiscount = false,
        isSmeOnly = true,
        allotmentRuleSummary = "SME Non-Institutional tier (above ₹2L / 3+ lots). Proportionate allotment with minimum 2-lot base."
    );

    companion object {
        fun tiersForBoard(board: IpoBoard): List<SubscriptionTier> = when (board) {
            IpoBoard.MAINBOARD -> listOf(RETAIL, SHNI, BHNI, SHAREHOLDER, EMPLOYEE)
            IpoBoard.SME -> listOf(SME_RETAIL, SME_HNI)
        }
    }
}

data class ProfitCalculationInput(
    val selectedIpoId: String? = null,
    val ipoName: String = "Custom IPO",
    val board: IpoBoard = IpoBoard.MAINBOARD,
    val tier: SubscriptionTier = SubscriptionTier.RETAIL,
    val issuePrice: Double = 250.0,
    val gmp: Double = 65.0,
    val lotSize: Int = 60,
    val lotsApplied: Int = 1,
    val panApplications: Int = 1,
    val categorySubscription: Double = 12.0,
    val employeeDiscountPerShare: Double = 0.0,
    val applyStcgTax: Boolean = false,
    val stcgTaxRatePercent: Double = 20.0,
    val brokerageCharges: Double = 0.0
)

data class GmpScenario(
    val label: String,
    val deltaTag: String,
    val gmpValue: Double,
    val listingPrice: Double,
    val listingGainPercent: Double,
    val netProfitPerWinningPan: Double
)

data class TierComparisonRow(
    val tier: SubscriptionTier,
    val recommendedLots: Int,
    val sharesPerPan: Int,
    val capitalRequired: Double,
    val allottedSharesIfWon: Int,
    val netProfitIfWon: Double,
    val roiOnAllottedPercent: Double,
    val allotmentChancePercent: Double,
    val expectedProfit: Double
)

data class ProfitCalculationResult(
    val effectiveIssuePrice: Double,
    val estimatedListingPrice: Double,
    val listingGainPercent: Double,
    val minLotsForTier: Int,
    val maxLotsForTier: Int?,
    val effectiveLotsApplied: Int,
    val tierConstraintWarning: String?,
    val sharesAppliedPerPan: Int,
    val totalSharesAppliedAllPans: Int,
    val capitalPerPan: Double,
    val totalCapitalBlocked: Double,
    val allottedLotsPerWinningPan: Int,
    val allottedSharesPerWinningPan: Int,
    val allottedCapitalPerWinningPan: Double,
    val grossProfitPerWinningPan: Double,
    val taxAmountPerWinningPan: Double,
    val netProfitPerWinningPan: Double,
    val fullAppliedGrossProfitAllPans: Double,
    val fullAppliedNetProfitAllPans: Double,
    val roiOnAllottedPercent: Double,
    val singlePanAllotmentProbability: Double,
    val atLeastOneLotProbability: Double,
    val expectedWinningPans: Double,
    val expectedNetProfitAllPans: Double,
    val breakevenListingPrice: Double,
    val scenarios: List<GmpScenario>,
    val tierComparison: List<TierComparisonRow>
)
