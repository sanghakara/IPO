package com.example.domain

import com.example.model.CustomIpoStrategyPlan
import com.example.model.IpoBoard
import com.example.model.IpoItem
import com.example.model.IpoStatus
import com.example.model.ListingStance
import com.example.model.ResolvedIpoStrategy
import com.example.model.StrategyStep
import com.example.ui.util.Formatters
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt

object ListingStrategyEngine {

    /**
     * Generates a sensible default IPO-wise listing-day strategy plan based on live GMP %,
     * subscription demand, and Mainboard vs SME trading rules.
     */
    fun generateDefaultPlan(ipo: IpoItem): CustomIpoStrategyPlan {
        val entry = if (ipo.priceMax > 0.0) ipo.priceMax else 100.0
        val estListing = if (ipo.estimatedListingPrice > 0.0) {
            ipo.estimatedListingPrice
        } else {
            max(1.0, entry + ipo.gmp)
        }
        val gmpPct = ipo.gmpPercent
        val sub = ipo.subscriptionTotal ?: 0.0
        val isSme = ipo.board == IpoBoard.SME

        val stance = when {
            gmpPct >= 45.0 -> ListingStance.BOOK_LISTING_GAINS
            gmpPct >= 18.0 -> ListingStance.PARTIAL_BOOK_AND_TRAIL
            gmpPct >= 6.0 && (sub >= 5.0 || sub == 0.0) -> ListingStance.HOLD_MEDIUM_TERM
            gmpPct >= 6.0 -> ListingStance.PARTIAL_BOOK_AND_TRAIL
            else -> ListingStance.PROTECT_CAPITAL_SL
        }

        // Compute realistic Target 1 (open/listing), Target 2 (stretch/momentum), and Stop-Loss
        val target1Raw = when (stance) {
            ListingStance.BOOK_LISTING_GAINS -> estListing
            ListingStance.PARTIAL_BOOK_AND_TRAIL -> estListing * 1.03
            ListingStance.HOLD_MEDIUM_TERM -> max(estListing * 1.08, entry * 1.15)
            ListingStance.PROTECT_CAPITAL_SL -> max(estListing, entry * 1.05)
        }

        val target2Raw = when {
            isSme -> target1Raw * 1.05 // SME 5% upper circuit band on listing day
            stance == ListingStance.BOOK_LISTING_GAINS -> estListing * 1.12
            stance == ListingStance.PARTIAL_BOOK_AND_TRAIL -> estListing * 1.18
            stance == ListingStance.HOLD_MEDIUM_TERM -> max(estListing * 1.25, entry * 1.30)
            else -> max(target1Raw * 1.10, entry * 1.12)
        }

        val stopLossRaw = when (stance) {
            ListingStance.BOOK_LISTING_GAINS -> max(entry * 1.05, estListing * 0.92)
            ListingStance.PARTIAL_BOOK_AND_TRAIL -> max(entry, estListing * 0.93)
            ListingStance.HOLD_MEDIUM_TERM -> max(entry * 0.95, estListing * 0.90)
            ListingStance.PROTECT_CAPITAL_SL -> minOf(entry * 0.93, estListing * 0.94)
        }

        val bookPct = when {
            isSme && stance == ListingStance.BOOK_LISTING_GAINS -> 100
            isSme -> 100 // SME single lot cannot be partially split on exchange
            stance == ListingStance.BOOK_LISTING_GAINS -> 75
            stance == ListingStance.PARTIAL_BOOK_AND_TRAIL -> 50
            stance == ListingStance.HOLD_MEDIUM_TERM -> 25
            else -> 100
        }

        val trailingSlPct = when {
            isSme -> 5.0
            stance == ListingStance.BOOK_LISTING_GAINS -> 5.0
            stance == ListingStance.PARTIAL_BOOK_AND_TRAIL -> 7.0
            stance == ListingStance.HOLD_MEDIUM_TERM -> 8.0
            else -> 5.0
        }

        return CustomIpoStrategyPlan(
            ipoId = ipo.id,
            ipoName = ipo.name,
            board = ipo.board,
            stance = stance,
            entryPrice = roundPrice(entry),
            lotSize = ipo.lotSize.coerceAtLeast(1),
            allottedLots = 1,
            target1Price = roundPrice(target1Raw),
            target2Price = roundPrice(max(target2Raw, target1Raw * 1.03)),
            stopLossPrice = roundPrice(max(1.0, stopLossRaw)),
            bookAtOpenPercent = bookPct,
            trailingStopPercent = trailingSlPct,
            notes = "",
            completedStepIds = emptySet(),
            isCustomIpoEntry = false
        )
    }

    /**
     * Resolves an IPO + optional saved user override into a full listing-day playbook with
     * exact share splits, target profits, risk-reward ratio, and timed execution steps.
     */
    fun resolveForLiveIpo(
        ipo: IpoItem,
        savedPlan: CustomIpoStrategyPlan?
    ): ResolvedIpoStrategy {
        val defaultPlan = generateDefaultPlan(ipo)
        val activePlan = savedPlan ?: defaultPlan
        return buildResolvedStrategy(
            ipoId = ipo.id,
            ipoName = ipo.name,
            board = ipo.board,
            status = ipo.status,
            liveGmp = ipo.gmp,
            liveGmpPercent = ipo.gmpPercent,
            estimatedListingPrice = if (ipo.estimatedListingPrice > 0.0) ipo.estimatedListingPrice else activePlan.entryPrice + ipo.gmp,
            subscriptionTotal = ipo.subscriptionTotal,
            listingDate = ipo.listingDate,
            isUserCustomized = savedPlan != null,
            plan = activePlan
        )
    }

    /**
     * Resolves a user-created custom IPO strategy (not linked to a live feed entry).
     */
    fun resolveCustomEntry(plan: CustomIpoStrategyPlan): ResolvedIpoStrategy {
        val impliedGmp = plan.target1Price - plan.entryPrice
        val impliedPct = if (plan.entryPrice > 0.0) (impliedGmp / plan.entryPrice) * 100.0 else 0.0
        return buildResolvedStrategy(
            ipoId = plan.ipoId,
            ipoName = plan.ipoName,
            board = plan.board,
            status = IpoStatus.UPCOMING,
            liveGmp = impliedGmp,
            liveGmpPercent = impliedPct,
            estimatedListingPrice = plan.target1Price,
            subscriptionTotal = null,
            listingDate = "Custom Target",
            isUserCustomized = true,
            plan = plan
        )
    }

    private fun buildResolvedStrategy(
        ipoId: String,
        ipoName: String,
        board: IpoBoard,
        status: IpoStatus,
        liveGmp: Double,
        liveGmpPercent: Double,
        estimatedListingPrice: Double,
        subscriptionTotal: Double?,
        listingDate: String?,
        isUserCustomized: Boolean,
        plan: CustomIpoStrategyPlan
    ): ResolvedIpoStrategy {
        val safeEntry = max(0.01, plan.entryPrice)
        val totalShares = max(1, plan.lotSize) * max(1, plan.allottedLots)
        val clampedBookPct = plan.bookAtOpenPercent.coerceIn(0, 100)
        val sharesToBook = if (board == IpoBoard.SME && plan.allottedLots == 1) {
            if (clampedBookPct >= 50) totalShares else 0
        } else {
            ((totalShares * clampedBookPct) / 100.0).roundToInt().coerceIn(0, totalShares)
        }
        val sharesToTrail = (totalShares - sharesToBook).coerceAtLeast(0)

        val profitT1 = (plan.target1Price - safeEntry) * totalShares
        val profitT2 = (plan.target2Price - safeEntry) * totalShares
        val pnlSl = (plan.stopLossPrice - safeEntry) * totalShares

        val t1Pct = ((plan.target1Price - safeEntry) / safeEntry) * 100.0
        val t2Pct = ((plan.target2Price - safeEntry) / safeEntry) * 100.0
        val slPct = ((plan.stopLossPrice - safeEntry) / safeEntry) * 100.0

        // Risk-Reward measured from Estimated Listing Open (or Entry if listing <= SL)
        val referencePrice = max(safeEntry, estimatedListingPrice)
        val rewardFromRef = (plan.target2Price - referencePrice).coerceAtLeast(plan.target1Price - safeEntry)
        val riskFromRef = abs(referencePrice - plan.stopLossPrice)
        val rr = if (riskFromRef > 0.5 && rewardFromRef > 0.0) {
            (rewardFromRef / riskFromRef).coerceIn(0.1, 20.0)
        } else {
            null
        }

        val rationale = buildRationale(
            board = board,
            stance = plan.stance,
            liveGmpPercent = liveGmpPercent,
            subscriptionTotal = subscriptionTotal,
            isUserCustomized = isUserCustomized
        )

        val steps = buildExecutionSteps(
            board = board,
            plan = plan,
            estimatedListingPrice = estimatedListingPrice,
            sharesToBook = sharesToBook,
            sharesToTrail = sharesToTrail
        )

        val guruInsight = MarketGuruAdvisor.analyze(
            ipoName = ipoName,
            board = board,
            issuePrice = safeEntry,
            liveGmp = liveGmp,
            subscriptionTotal = subscriptionTotal
        )

        return ResolvedIpoStrategy(
            ipoId = ipoId,
            ipoName = ipoName,
            board = board,
            status = status,
            liveGmp = liveGmp,
            liveGmpPercent = liveGmpPercent,
            estimatedListingPrice = estimatedListingPrice,
            subscriptionTotal = subscriptionTotal,
            listingDate = listingDate,
            isUserCustomized = isUserCustomized,
            isCustomIpoEntry = plan.isCustomIpoEntry,
            plan = plan,
            rationale = rationale,
            totalShares = totalShares,
            sharesToBookAtOpen = sharesToBook,
            sharesToTrail = sharesToTrail,
            profitAtTarget1 = profitT1,
            profitAtTarget2 = profitT2,
            pnlAtStopLoss = pnlSl,
            target1GainPercent = t1Pct,
            target2GainPercent = t2Pct,
            stopLossVsEntryPercent = slPct,
            riskRewardRatio = rr,
            executionSteps = steps,
            guruInsight = guruInsight
        )
    }

    private fun buildRationale(
        board: IpoBoard,
        stance: ListingStance,
        liveGmpPercent: Double,
        subscriptionTotal: Double?,
        isUserCustomized: Boolean
    ): String {
        val prefix = if (isUserCustomized) "Custom plan active. " else ""
        val subHint = if (subscriptionTotal != null && subscriptionTotal >= 25.0) {
            "Heavy ${Formatters.formatSubscription(subscriptionTotal)} subscription indicates strong debut liquidity. "
        } else if (subscriptionTotal != null && subscriptionTotal > 0.0) {
            "Subscription at ${Formatters.formatSubscription(subscriptionTotal)}. "
        } else {
            ""
        }
        val smeHint = if (board == IpoBoard.SME) {
            "SME stocks trade in full lots with 5% circuit limits—prefer pre-open limit orders."
        } else {
            ""
        }
        return when (stance) {
            ListingStance.BOOK_LISTING_GAINS ->
                "${prefix}Live GMP (${Formatters.formatPercent(liveGmpPercent)}) signals a bumper pop. ${subHint}Locking gains near Target 1 avoids post-open profit-booking drawdowns. $smeHint".trim()
            ListingStance.PARTIAL_BOOK_AND_TRAIL ->
                "${prefix}Healthy GMP (${Formatters.formatPercent(liveGmpPercent)}). ${subHint}Book partial shares at Target 1 to secure profit and let remaining shares ride toward Target 2 with a trailing SL. $smeHint".trim()
            ListingStance.HOLD_MEDIUM_TERM ->
                "${prefix}Measured GMP (${Formatters.formatPercent(liveGmpPercent)}). ${subHint}Keep a disciplined stop-loss to protect capital while giving post-listing institutional buying room to play out. $smeHint".trim()
            ListingStance.PROTECT_CAPITAL_SL ->
                "${prefix}Subdued GMP (${Formatters.formatPercent(liveGmpPercent)}). ${subHint}Avoid averaging down on listing day; strictly honor your stop-loss and exit on strength near Target 1. $smeHint".trim()
        }
    }

    private fun buildExecutionSteps(
        board: IpoBoard,
        plan: CustomIpoStrategyPlan,
        estimatedListingPrice: Double,
        sharesToBook: Int,
        sharesToTrail: Int
    ): List<StrategyStep> {
        val estStr = Formatters.formatInr(estimatedListingPrice)
        val t1Str = Formatters.formatInr(plan.target1Price)
        val t2Str = Formatters.formatInr(plan.target2Price)
        val slStr = Formatters.formatInr(plan.stopLossPrice)
        val entryStr = Formatters.formatInr(plan.entryPrice)

        return listOf(
            StrategyStep(
                id = "pre_open",
                timeWindow = "9:00 – 9:45 AM",
                title = "Pre-Open Price Discovery",
                instruction = "Track equilibrium price against expected listing ($estStr). ${if (board == IpoBoard.SME) "Place full-lot limit order before 9:45 AM if matching Target 1 ($t1Str)." else "Watch bid-ask depth for gap-up strength."}"
            ),
            StrategyStep(
                id = "open_booking",
                timeWindow = "9:45 – 10:05 AM",
                title = if (sharesToBook > 0) "Book $sharesToBook Shares (${plan.bookAtOpenPercent}%)" else "Hold Initial Opening Range",
                instruction = if (sharesToBook > 0) {
                    "Sell $sharesToBook shares near Target 1 ($t1Str) via limit order to lock listing gains immediately."
                } else {
                    "Hold all $sharesToTrail shares through opening volatility; avoid market-order panic fills."
                }
            ),
            StrategyStep(
                id = "sl_protection",
                timeWindow = "10:05 – 10:30 AM",
                title = "Set Stop-Loss at $slStr",
                instruction = "Place SL-M / GTT protection at $slStr (${if (plan.stopLossPrice >= plan.entryPrice) "above issue price $entryStr to lock profit" else "capping downside risk"})."
            ),
            StrategyStep(
                id = "trail_t2",
                timeWindow = "Post 10:30 AM",
                title = if (sharesToTrail > 0) "Trail $sharesToTrail Shares to $t2Str" else "Review Re-Entry / Exit Complete",
                instruction = if (sharesToTrail > 0) {
                    "Trail remaining $sharesToTrail shares using a ${plan.trailingStopPercent.roundToInt()}% trailing SL toward Target 2 ($t2Str)."
                } else {
                    "Full allotment planned for open exit at $t1Str. Watch upper-circuit / Target 2 ($t2Str) only if re-entering."
                }
            )
        )
    }

    private fun roundPrice(value: Double): Double {
        return round(value * 2.0) / 2.0
    }
}
