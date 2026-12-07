package com.example.domain

import com.example.model.GmpScenario
import com.example.model.IpoBoard
import com.example.model.ProfitCalculationInput
import com.example.model.ProfitCalculationResult
import com.example.model.SubscriptionTier
import com.example.model.TierComparisonRow
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object IpoProfitCalculator {

    private const val RETAIL_CAP_INR = 200_000.0
    private const val SHNI_MIN_INR = 200_001.0
    private const val SHNI_MAX_INR = 1_000_000.0
    private const val BHNI_MIN_INR = 1_000_001.0
    private const val EMPLOYEE_MAX_INR = 500_000.0

    fun computeMinLotsForTier(
        tier: SubscriptionTier,
        issuePrice: Double,
        lotSize: Int
    ): Int {
        val lotCost = issuePrice * lotSize
        if (lotCost <= 0.0) return if (tier == SubscriptionTier.SME_RETAIL) 2 else 1

        return when (tier) {
            SubscriptionTier.RETAIL,
            SubscriptionTier.SHAREHOLDER,
            SubscriptionTier.EMPLOYEE -> 1
            SubscriptionTier.SHNI -> max(1, ceil(SHNI_MIN_INR / lotCost).toInt())
            SubscriptionTier.BHNI -> max(1, ceil(BHNI_MIN_INR / lotCost).toInt())
            SubscriptionTier.SME_RETAIL -> {
                // SEBI SME retail norm: minimum 2 lots (unless a single lot already exceeds ₹2L)
                if (lotCost >= RETAIL_CAP_INR) 1 else 2
            }
            SubscriptionTier.SME_HNI -> {
                val baseSmeMin = if (lotCost >= RETAIL_CAP_INR) 2 else 3
                max(baseSmeMin, ceil(SHNI_MIN_INR / lotCost).toInt())
            }
        }
    }

    fun computeMaxLotsForTier(
        tier: SubscriptionTier,
        issuePrice: Double,
        lotSize: Int
    ): Int? {
        val lotCost = issuePrice * lotSize
        if (lotCost <= 0.0) return null

        return when (tier) {
            SubscriptionTier.RETAIL,
            SubscriptionTier.SHAREHOLDER -> max(1, floor(RETAIL_CAP_INR / lotCost).toInt())
            SubscriptionTier.SHNI -> {
                val minLots = computeMinLotsForTier(tier, issuePrice, lotSize)
                max(minLots, floor(SHNI_MAX_INR / lotCost).toInt())
            }
            SubscriptionTier.EMPLOYEE -> max(1, floor(EMPLOYEE_MAX_INR / lotCost).toInt())
            SubscriptionTier.SME_RETAIL -> computeMinLotsForTier(tier, issuePrice, lotSize)
            SubscriptionTier.BHNI,
            SubscriptionTier.SME_HNI -> null
        }
    }

    fun calculate(input: ProfitCalculationInput): ProfitCalculationResult {
        val safeIssuePrice = max(0.0, input.issuePrice)
        val safeLotSize = max(1, input.lotSize)
        val safeLots = max(1, input.lotsApplied)
        val safePanCount = max(1, input.panApplications)
        val safeSub = max(0.01, input.categorySubscription)
        val safeDiscount = if (input.tier.supportsEmployeeDiscount) {
            input.employeeDiscountPerShare.coerceIn(0.0, safeIssuePrice)
        } else {
            0.0
        }

        val effectiveIssuePrice = max(0.0, safeIssuePrice - safeDiscount)
        val estimatedListingPrice = max(0.0, safeIssuePrice + input.gmp)
        val gainPerShare = estimatedListingPrice - effectiveIssuePrice
        val listingGainPercent = if (effectiveIssuePrice > 0.0) {
            (gainPerShare / effectiveIssuePrice) * 100.0
        } else {
            0.0
        }

        val minLots = computeMinLotsForTier(input.tier, safeIssuePrice, safeLotSize)
        val maxLots = computeMaxLotsForTier(input.tier, safeIssuePrice, safeLotSize)

        val sharesAppliedPerPan = safeLots * safeLotSize
        val totalSharesAppliedAllPans = sharesAppliedPerPan * safePanCount
        val capitalPerPan = sharesAppliedPerPan * effectiveIssuePrice
        val totalCapitalBlocked = capitalPerPan * safePanCount

        val warning = buildTierWarning(
            tier = input.tier,
            lotsApplied = safeLots,
            minLots = minLots,
            maxLots = maxLots,
            capitalPerPan = capitalPerPan
        )

        // SEBI allotment block size on oversubscription (> 1x)
        val minAllotmentLotsOnOversubscription = when (input.tier) {
            SubscriptionTier.RETAIL,
            SubscriptionTier.SHAREHOLDER,
            SubscriptionTier.EMPLOYEE -> 1
            SubscriptionTier.SHNI -> minLots
            SubscriptionTier.BHNI -> computeMinLotsForTier(SubscriptionTier.SHNI, safeIssuePrice, safeLotSize)
            SubscriptionTier.SME_RETAIL -> minLots
            SubscriptionTier.SME_HNI -> computeMinLotsForTier(SubscriptionTier.SME_RETAIL, safeIssuePrice, safeLotSize)
        }

        val allottedLotsPerWinningPan = if (safeSub <= 1.0) {
            safeLots
        } else {
            min(safeLots, minAllotmentLotsOnOversubscription)
        }
        val allottedSharesPerWinningPan = allottedLotsPerWinningPan * safeLotSize
        val allottedCapitalPerWinningPan = allottedSharesPerWinningPan * effectiveIssuePrice

        val grossProfitPerWinningPan = allottedSharesPerWinningPan * gainPerShare
        val taxPerWinningPan = calculateTax(
            grossProfit = grossProfitPerWinningPan,
            applyTax = input.applyStcgTax,
            taxRatePercent = input.stcgTaxRatePercent
        )
        val charges = max(0.0, input.brokerageCharges)
        val netProfitPerWinningPan = grossProfitPerWinningPan - taxPerWinningPan - charges

        val fullAppliedGrossAllPans = totalSharesAppliedAllPans * gainPerShare
        val fullAppliedTax = calculateTax(
            grossProfit = fullAppliedGrossAllPans,
            applyTax = input.applyStcgTax,
            taxRatePercent = input.stcgTaxRatePercent
        )
        val fullAppliedNetAllPans = fullAppliedGrossAllPans - fullAppliedTax - (charges * safePanCount)

        val roiOnAllottedPercent = if (allottedCapitalPerWinningPan > 0.0) {
            (netProfitPerWinningPan / allottedCapitalPerWinningPan) * 100.0
        } else {
            0.0
        }

        // Probability model per PAN application
        val singlePanProb = calculateSinglePanAllotmentProbability(
            tier = input.tier,
            lotsApplied = safeLots,
            minAllotmentLots = minAllotmentLotsOnOversubscription,
            subscriptionTimes = safeSub
        )

        // Multi-PAN binomial probability: P(at least 1 winning PAN) = 1 - (1 - p)^N
        val atLeastOneProb = 1.0 - (1.0 - singlePanProb).pow(safePanCount.toDouble())
        val expectedWinningPans = singlePanProb * safePanCount
        val expectedNetProfitAllPans = expectedWinningPans * netProfitPerWinningPan

        val breakevenListingPrice = if (allottedSharesPerWinningPan > 0) {
            effectiveIssuePrice + (charges / allottedSharesPerWinningPan)
        } else {
            effectiveIssuePrice
        }

        val scenarios = buildScenarios(
            safeIssuePrice = safeIssuePrice,
            effectiveIssuePrice = effectiveIssuePrice,
            baseGmp = input.gmp,
            allottedShares = allottedSharesPerWinningPan,
            applyTax = input.applyStcgTax,
            taxRatePercent = input.stcgTaxRatePercent,
            charges = charges
        )

        val comparisonTiers = when (input.board) {
            IpoBoard.MAINBOARD -> listOf(
                SubscriptionTier.RETAIL,
                SubscriptionTier.SHNI,
                SubscriptionTier.BHNI
            )
            IpoBoard.SME -> listOf(
                SubscriptionTier.SME_RETAIL,
                SubscriptionTier.SME_HNI
            )
        }

        val tierComparison = comparisonTiers.map { tier ->
            val recLots = computeMinLotsForTier(tier, safeIssuePrice, safeLotSize)
            val subInput = input.copy(
                tier = tier,
                lotsApplied = recLots,
                panApplications = 1,
                employeeDiscountPerShare = 0.0
            )
            val tierShares = recLots * safeLotSize
            val tierCapital = tierShares * safeIssuePrice
            val tierMinAllotLots = when (tier) {
                SubscriptionTier.RETAIL -> 1
                SubscriptionTier.SHNI -> recLots
                SubscriptionTier.BHNI -> computeMinLotsForTier(SubscriptionTier.SHNI, safeIssuePrice, safeLotSize)
                SubscriptionTier.SME_RETAIL -> recLots
                SubscriptionTier.SME_HNI -> computeMinLotsForTier(SubscriptionTier.SME_RETAIL, safeIssuePrice, safeLotSize)
                else -> 1
            }
            val wonLots = if (safeSub <= 1.0) recLots else min(recLots, tierMinAllotLots)
            val wonShares = wonLots * safeLotSize
            val wonCap = wonShares * safeIssuePrice
            val tierGross = wonShares * (estimatedListingPrice - safeIssuePrice)
            val tierTax = calculateTax(tierGross, subInput.applyStcgTax, subInput.stcgTaxRatePercent)
            val tierNet = tierGross - tierTax - charges
            val tierRoi = if (wonCap > 0.0) (tierNet / wonCap) * 100.0 else 0.0
            val tierProb = calculateSinglePanAllotmentProbability(
                tier = tier,
                lotsApplied = recLots,
                minAllotmentLots = tierMinAllotLots,
                subscriptionTimes = safeSub
            )
            TierComparisonRow(
                tier = tier,
                recommendedLots = recLots,
                sharesPerPan = tierShares,
                capitalRequired = tierCapital,
                allottedSharesIfWon = wonShares,
                netProfitIfWon = tierNet,
                roiOnAllottedPercent = tierRoi,
                allotmentChancePercent = tierProb * 100.0,
                expectedProfit = tierNet * tierProb
            )
        }

        return ProfitCalculationResult(
            effectiveIssuePrice = effectiveIssuePrice,
            estimatedListingPrice = estimatedListingPrice,
            listingGainPercent = listingGainPercent,
            minLotsForTier = minLots,
            maxLotsForTier = maxLots,
            effectiveLotsApplied = safeLots,
            tierConstraintWarning = warning,
            sharesAppliedPerPan = sharesAppliedPerPan,
            totalSharesAppliedAllPans = totalSharesAppliedAllPans,
            capitalPerPan = capitalPerPan,
            totalCapitalBlocked = totalCapitalBlocked,
            allottedLotsPerWinningPan = allottedLotsPerWinningPan,
            allottedSharesPerWinningPan = allottedSharesPerWinningPan,
            allottedCapitalPerWinningPan = allottedCapitalPerWinningPan,
            grossProfitPerWinningPan = grossProfitPerWinningPan,
            taxAmountPerWinningPan = taxPerWinningPan,
            netProfitPerWinningPan = netProfitPerWinningPan,
            fullAppliedGrossProfitAllPans = fullAppliedGrossAllPans,
            fullAppliedNetProfitAllPans = fullAppliedNetAllPans,
            roiOnAllottedPercent = roiOnAllottedPercent,
            singlePanAllotmentProbability = singlePanProb,
            atLeastOneLotProbability = atLeastOneProb,
            expectedWinningPans = expectedWinningPans,
            expectedNetProfitAllPans = expectedNetProfitAllPans,
            breakevenListingPrice = breakevenListingPrice,
            scenarios = scenarios,
            tierComparison = tierComparison
        )
    }

    private fun calculateSinglePanAllotmentProbability(
        tier: SubscriptionTier,
        lotsApplied: Int,
        minAllotmentLots: Int,
        subscriptionTimes: Double
    ): Double {
        if (subscriptionTimes <= 1.0) return 1.0
        return when (tier) {
            SubscriptionTier.RETAIL,
            SubscriptionTier.SHNI,
            SubscriptionTier.SME_RETAIL -> (1.0 / subscriptionTimes).coerceIn(0.0, 1.0)
            SubscriptionTier.BHNI,
            SubscriptionTier.SME_HNI -> {
                // bHNI applicants receive a minimum of one sHNI lot block; applying for >1x the
                // minimum allotment block improves effective odds roughly proportionally up to 1.0.
                val lotRatio = (lotsApplied.toDouble() / max(1, minAllotmentLots).toDouble())
                (lotRatio / subscriptionTimes).coerceIn(0.0, 1.0)
            }
            SubscriptionTier.SHAREHOLDER,
            SubscriptionTier.EMPLOYEE -> {
                (lotsApplied.toDouble() / subscriptionTimes).coerceIn(0.0, 1.0)
            }
        }
    }

    private fun calculateTax(
        grossProfit: Double,
        applyTax: Boolean,
        taxRatePercent: Double
    ): Double {
        if (!applyTax || grossProfit <= 0.0) return 0.0
        return grossProfit * (taxRatePercent.coerceIn(0.0, 50.0) / 100.0)
    }

    private fun buildTierWarning(
        tier: SubscriptionTier,
        lotsApplied: Int,
        minLots: Int,
        maxLots: Int?,
        capitalPerPan: Double
    ): String? {
        if (lotsApplied < minLots) {
            return "${tier.shortName} requires at least $minLots lot${if (minLots > 1) "s" else ""} (${tier.capitalRangeLabel})."
        }
        if (maxLots != null && lotsApplied > maxLots) {
            return "${tier.shortName} allows up to $maxLots lot${if (maxLots > 1) "s" else ""} (${tier.capitalRangeLabel}); switch to a higher tier."
        }
        if (tier.minCapitalThreshold > 0.0 && capitalPerPan < tier.minCapitalThreshold) {
            return "Application value is below ${tier.shortName} threshold (${tier.capitalRangeLabel})."
        }
        return null
    }

    private fun buildScenarios(
        safeIssuePrice: Double,
        effectiveIssuePrice: Double,
        baseGmp: Double,
        allottedShares: Int,
        applyTax: Boolean,
        taxRatePercent: Double,
        charges: Double
    ): List<GmpScenario> {
        val bearGmp = if (baseGmp >= 0.0) baseGmp * 0.6 else baseGmp * 1.4
        val bullGmp = if (baseGmp >= 0.0) baseGmp * 1.35 else max(0.0, baseGmp * 0.5)

        val definitions = listOf(
            Triple("Flat", "₹0 GMP", 0.0),
            Triple("Bear", "-40%", bearGmp),
            Triple("Current", "Live", baseGmp),
            Triple("Bull", "+35%", bullGmp)
        )

        return definitions.map { (label, tag, gmpVal) ->
            val listing = max(0.0, safeIssuePrice + gmpVal)
            val gainPerShare = listing - effectiveIssuePrice
            val pct = if (effectiveIssuePrice > 0.0) (gainPerShare / effectiveIssuePrice) * 100.0 else 0.0
            val gross = allottedShares * gainPerShare
            val tax = calculateTax(gross, applyTax, taxRatePercent)
            val net = gross - tax - charges
            GmpScenario(
                label = label,
                deltaTag = tag,
                gmpValue = gmpVal,
                listingPrice = listing,
                listingGainPercent = pct,
                netProfitPerWinningPan = net
            )
        }
    }
}
