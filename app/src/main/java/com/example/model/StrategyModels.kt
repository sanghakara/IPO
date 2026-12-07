package com.example.model

enum class ListingStance(
    val label: String,
    val shortLabel: String,
    val summary: String
) {
    BOOK_LISTING_GAINS(
        label = "Book Listing Gains",
        shortLabel = "Book Gains",
        summary = "Lock bumper or speculative listing gains near open before profit-booking kicks in."
    ),
    PARTIAL_BOOK_AND_TRAIL(
        label = "Partial Book & Trail",
        shortLabel = "Book & Trail",
        summary = "Sell a tranche at Target 1 to lock profits and trail remaining shares with a strict stop-loss."
    ),
    HOLD_MEDIUM_TERM(
        label = "Hold with Trailing SL",
        shortLabel = "Hold & Trail",
        summary = "Moderate premium with healthy demand; hold for post-listing momentum while protecting capital."
    ),
    PROTECT_CAPITAL_SL(
        label = "Capital Protection / Tight SL",
        shortLabel = "Tight SL",
        summary = "Muted or negative grey market sentiment; prioritize strict stop-loss discipline on listing."
    )
}

data class StrategyStep(
    val id: String,
    val timeWindow: String,
    val title: String,
    val instruction: String
)

/**
 * User-editable & persisted per-IPO listing-day strategy configuration.
 */
data class CustomIpoStrategyPlan(
    val ipoId: String,
    val ipoName: String,
    val board: IpoBoard = IpoBoard.MAINBOARD,
    val stance: ListingStance,
    val entryPrice: Double,
    val lotSize: Int,
    val allottedLots: Int = 1,
    val target1Price: Double,
    val target2Price: Double,
    val stopLossPrice: Double,
    val bookAtOpenPercent: Int,
    val trailingStopPercent: Double,
    val notes: String = "",
    val completedStepIds: Set<String> = emptySet(),
    val isCustomIpoEntry: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Resolved IPO-wise listing-day strategy combining live IPO metrics with either
 * smart auto-generated targets or the user's saved custom plan.
 */
data class ResolvedIpoStrategy(
    val ipoId: String,
    val ipoName: String,
    val board: IpoBoard,
    val status: IpoStatus,
    val liveGmp: Double,
    val liveGmpPercent: Double,
    val estimatedListingPrice: Double,
    val subscriptionTotal: Double?,
    val listingDate: String?,
    val isUserCustomized: Boolean,
    val isCustomIpoEntry: Boolean,
    val plan: CustomIpoStrategyPlan,
    val rationale: String,
    val totalShares: Int,
    val sharesToBookAtOpen: Int,
    val sharesToTrail: Int,
    val profitAtTarget1: Double,
    val profitAtTarget2: Double,
    val pnlAtStopLoss: Double,
    val target1GainPercent: Double,
    val target2GainPercent: Double,
    val stopLossVsEntryPercent: Double,
    val riskRewardRatio: Double?,
    val executionSteps: List<StrategyStep>,
    val guruInsight: MarketGuruInsight
)

enum class StrategyFilter(val label: String) {
    ALL("All IPOs"),
    CUSTOMIZED("My Targets"),
    BOOK_GAINS("Book / Trail"),
    HOLD("Hold"),
    DEFENSIVE("Tight SL")
}
