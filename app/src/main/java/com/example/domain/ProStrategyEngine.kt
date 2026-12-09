package com.example.domain

import com.example.model.BuyTranchePoint
import com.example.model.CompanyBackData
import com.example.model.GeopoliticalRiskLevel
import com.example.model.LongTermStockAnalysis
import com.example.model.MacroGeopoliticalSnapshot
import com.example.model.MarketRegime
import com.example.model.MarketStage
import com.example.model.ProStrategyPlaybook
import com.example.model.SellTargetPoint
import com.example.model.StrategyCheckStatus
import com.example.model.StrategyChecklistItem
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

object ProStrategyEngine {

    fun buildPlaybook(
        stock: LongTermStockAnalysis,
        macro: MacroGeopoliticalSnapshot? = null,
        backData: CompanyBackData? = null
    ): ProStrategyPlaybook {
        val cmp = max(stock.lastPrice, 0.05)
        val sma50 = max(stock.sma50, 0.05)
        val sma200 = max(stock.sma200, 0.05)
        val high52 = max(stock.week52High, cmp)
        val low52 = min(stock.week52Low, cmp).coerceAtLeast(0.01)
        val range52 = max(high52 - low52, cmp * 0.05)

        // Fibonacci retracement support levels from 52-week range
        val fib382 = roundPrice(high52 - range52 * 0.382)
        val fib500 = roundPrice(high52 - range52 * 0.500)
        val fib618 = roundPrice(high52 - range52 * 0.618)

        // 1. Weinstein 4-Stage Market Cycle Analysis
        val stage = classifyMarketStage(stock, cmp, sma50, sma200)
        val weinsteinStatus = when (stage) {
            MarketStage.STAGE_2_ADVANCING -> StrategyCheckStatus.PASS
            MarketStage.STAGE_1_ACCUMULATION -> StrategyCheckStatus.WATCH
            MarketStage.STAGE_3_DISTRIBUTION, MarketStage.STAGE_4_DECLINING -> StrategyCheckStatus.FAIL
        }
        val weinsteinCheck = StrategyChecklistItem(
            strategyName = "Weinstein Stage Analysis",
            status = weinsteinStatus,
            metricLabel = "${stage.stageCode} · ${stage.shortTitle}",
            explanation = stage.stanceNote
        )

        // 2. Minervini SEPA Trend Template (4 core criteria)
        val condAbove50 = cmp >= sma50 * 0.985
        val condGolden = sma50 >= sma200 * 0.99
        val condNearHigh = stock.discountFrom52WHighPercent <= 25.0
        val condOffLow = cmp >= low52 * 1.25
        val sepaPassed = listOf(condAbove50, condGolden, condNearHigh, condOffLow).count { it }
        val sepaStatus = when {
            sepaPassed >= 3 && cmp >= sma200 -> StrategyCheckStatus.PASS
            sepaPassed >= 2 -> StrategyCheckStatus.WATCH
            else -> StrategyCheckStatus.FAIL
        }
        val sepaCheck = StrategyChecklistItem(
            strategyName = "Minervini SEPA Trend Template",
            status = sepaStatus,
            metricLabel = "$sepaPassed/4 Criteria",
            explanation = when (sepaStatus) {
                StrategyCheckStatus.PASS ->
                    "Strong institutional alignment: trading above long-term trend, within 25% of 52W high, and well off 52W lows."
                StrategyCheckStatus.WATCH ->
                    "Partial trend alignment ($sepaPassed/4). Wait for price to hold firmly above the 50 DMA before deploying full size."
                StrategyCheckStatus.FAIL ->
                    "Fails trend leadership ($sepaPassed/4). Price lags moving averages or sits deep below 52W peak—avoid fighting the trend."
            }
        )

        // 3. Smart Money Volume Accumulation Footprint
        val accumStatus = when {
            stock.accumulationRatio >= 1.12 && stock.macdHistogram >= -0.05 -> StrategyCheckStatus.PASS
            stock.accumulationRatio >= 0.92 -> StrategyCheckStatus.WATCH
            else -> StrategyCheckStatus.FAIL
        }
        val accumCheck = StrategyChecklistItem(
            strategyName = "Smart Money Volume Flow",
            status = accumStatus,
            metricLabel = String.format("%.2fx Up/Dn Vol", stock.accumulationRatio),
            explanation = when (accumStatus) {
                StrategyCheckStatus.PASS ->
                    "Up-day volume outpaces down-day selling (${String.format("%.2fx", stock.accumulationRatio)}), confirming institutional buying footprints."
                StrategyCheckStatus.WATCH ->
                    "Balanced volume footprint (${String.format("%.2fx", stock.accumulationRatio)}). Look for a high-volume breakout day to confirm demand."
                StrategyCheckStatus.FAIL ->
                    "Distribution warning (${String.format("%.2fx", stock.accumulationRatio)}): heavier volume on red days signals supply pressure."
            }
        )

        // 4. Fibonacci & Moving-Average Value Cushion
        val extFrom200 = stock.distanceFrom200DmaPercent
        val rsi = stock.rsi14Daily
        val valueStatus = when {
            extFrom200 in -6.0..30.0 && rsi in 40.0..70.0 -> StrategyCheckStatus.PASS
            extFrom200 in -14.0..42.0 && rsi in 32.0..76.0 -> StrategyCheckStatus.WATCH
            else -> StrategyCheckStatus.FAIL
        }
        val valueCheck = StrategyChecklistItem(
            strategyName = "Fibonacci & 200 DMA Cushion",
            status = valueStatus,
            metricLabel = String.format("%+.1f%% vs 200D · RSI %.0f", extFrom200, rsi),
            explanation = when {
                extFrom200 > 35.0 || rsi > 74.0 ->
                    "Stretched above 200 DMA (${String.format("%+.1f%%", extFrom200)}). Do not chase—let price pull back toward 50 DMA or Fib 38.2%."
                extFrom200 < -12.0 ->
                    "Trading well under 200 DMA (${String.format("%+.1f%%", extFrom200)}). Cheap alone is not a buy signal until support stabilizes."
                valueStatus == StrategyCheckStatus.PASS ->
                    "Healthy entry cushion near moving averages with non-overheated RSI (${rsi.toInt()}), limiting downside whipsaws."
                else ->
                    "Moderate extension near support/resistance zones. Stagger entries instead of buying in a single lump sum."
            }
        )

        // 5. O'Neil Asymmetric Risk-Reward Discipline
        val rrStatus = when {
            stock.riskReward2Y >= 2.2 -> StrategyCheckStatus.PASS
            stock.riskReward2Y >= 1.4 -> StrategyCheckStatus.WATCH
            else -> StrategyCheckStatus.FAIL
        }
        val rrCheck = StrategyChecklistItem(
            strategyName = "Asymmetric Risk-Reward Rule",
            status = rrStatus,
            metricLabel = String.format("1 : %.1f R:R", stock.riskReward2Y),
            explanation = when (rrStatus) {
                StrategyCheckStatus.PASS ->
                    "Favorable payoff (${String.format("1:%.1f", stock.riskReward2Y)}): projected 2-year upside is over 2x the stop-loss risk."
                StrategyCheckStatus.WATCH ->
                    "Acceptable payoff (${String.format("1:%.1f", stock.riskReward2Y)}), but better entered on dips closer to support to widen reward."
                StrategyCheckStatus.FAIL ->
                    "Unfavorable risk-reward (${String.format("1:%.1f", stock.riskReward2Y)}). Waiting for a cheaper pullback improves downside protection."
            }
        )

        val checks = listOf(weinsteinCheck, sepaCheck, accumCheck, valueCheck, rrCheck)
        val passCount = checks.count { it.status == StrategyCheckStatus.PASS }

        // 5-Pillar Live Intelligence (Macro, Human Nature, Company Back Data, Geopolitics)
        val fivePillarReport = if (macro != null || backData != null) {
            FivePillarIntelligenceEngine.evaluateStock(
                stock = stock,
                macro = macro,
                backData = backData
            )
        } else {
            null
        }
        val targetMultiplier = fivePillarReport?.targetMultiplier ?: 1.0

        // Single source of truth: strictly consistent with LongTermStockAnalysis.verdict (no contradictory signals!)
        val shouldAvoidFreshBuy = stock.verdict.isBearish || stage == MarketStage.STAGE_4_DECLINING

        // Structural stop-loss tightened modestly during geopolitical shock or bear risk-off regime
        val baseStop = stock.exitStopLoss.coerceAtLeast(0.01)
        val isMacroShock = macro != null && (
            macro.geoRiskLevel == GeopoliticalRiskLevel.HIGH_SHOCK ||
                macro.marketRegime == MarketRegime.BEAR_RISK_OFF
            )
        val hardStop = if (isMacroShock && baseStop < cmp * 0.94) {
            roundPrice((baseStop + (cmp - baseStop) * 0.16).coerceAtMost(cmp * 0.955))
        } else {
            baseStop
        }
        val stopRiskPct = (((cmp - hardStop) / cmp) * 100.0).coerceIn(3.0, 35.0)

        // Exact Reversal Trigger Price (for Stage 4 / Bearish wait discipline)
        val reversalTrigger = roundPrice(max(sma50 * 1.02, max(cmp * 1.04, sma200 * 1.01)))

        // Staged 3-Tranche Buy Ladder ("Invest at Which Point")
        val buyLadder = buildBuyLadder(
            stock = stock,
            cmp = cmp,
            sma50 = sma50,
            sma200 = sma200,
            fib382 = fib382,
            fib500 = fib500,
            fib618 = fib618,
            hardStop = hardStop,
            high52 = high52,
            reversalTrigger = reversalTrigger,
            shouldAvoidFreshBuy = shouldAvoidFreshBuy,
            stage = stage
        )

        // Staged 3-Step Sell & Profit-Booking Ladder ("Sell at Which Point"), calibrated by 5-Pillar Engine
        val sellLadder = buildSellLadder(
            stock = stock,
            cmp = cmp,
            high52 = high52,
            stage = stage,
            targetMultiplier = targetMultiplier
        )

        val proGradeLabel = when {
            shouldAvoidFreshBuy -> "Avoid Fresh Entry · Protect Capital"
            passCount >= 4 && stock.verdict.isBullish -> "Strong Uptrend Setup ($passCount/5)"
            stock.verdict.isBullish -> "Buy on Dips Setup ($passCount/5)"
            else -> "Hold / Wait for Clarity ($passCount/5)"
        }

        val currency = stock.currencySymbol
        val t1Price = buyLadder.first().triggerPrice
        val t2Price = buyLadder[1].triggerPrice
        val s1Price = sellLadder.first().targetPrice
        val s2Price = sellLadder[1].targetPrice
        val s3Price = sellLadder[2].targetPrice

        val bestActionHeadline = when {
            shouldAvoidFreshBuy ->
                "Confirmed downtrend below 200 DMA. Stay out of fresh buys until price reclaims ${fmt(currency, reversalTrigger)} on a weekly basis."
            stock.verdict == com.example.model.LongTermVerdict.STRONG_BUY ->
                "Primary uptrend intact. Accumulate in 3 steps between ${fmt(currency, t2Price)} and ${fmt(currency, t1Price)}; hold for 1–2 years."
            stock.verdict == com.example.model.LongTermVerdict.BUY_ON_DIPS ->
                "Uptrend intact. Don't chase green candles — add calmly on pullbacks between ${fmt(currency, t2Price)} and ${fmt(currency, t1Price)}."
            else ->
                "Sideways / consolidation zone. Existing holders can hold above ${fmt(currency, hardStop)}; fresh buyers wait for pullback near ${fmt(currency, t2Price)}."
        }

        val exactBuySummary = if (shouldAvoidFreshBuy) {
            "Avoid now · Re-enter only above ${fmt(currency, reversalTrigger)}"
        } else {
            "Buy ${fmt(currency, t2Price)} – ${fmt(currency, t1Price)}"
        }

        val exactSellSummary =
            "Sell @ ${fmt(currency, s1Price)} / ${fmt(currency, s2Price)} · Trail ${fmt(currency, s3Price)}"

        val trailingStopRule =
            "After Target 1 (${fmt(currency, s1Price)}) hits, move Stop-Loss to your Buy Price (risk-free). Trail remaining shares with weekly closes below 50 DMA (${fmt(currency, sma50)})."

        val riskManagementRule =
            "Risk Rule: Limit risk to 1%–2% of capital per stock (Stop distance: ${String.format("%.1f%%", stopRiskPct)}). Never average down below ${fmt(currency, hardStop)}."

        return ProStrategyPlaybook(
            stage = stage,
            strategyPassCount = passCount,
            totalStrategies = checks.size,
            proGradeLabel = proGradeLabel,
            bestActionHeadline = bestActionHeadline,
            exactBuySummary = exactBuySummary,
            exactSellSummary = exactSellSummary,
            shouldAvoidFreshBuy = shouldAvoidFreshBuy,
            reversalTriggerPrice = reversalTrigger,
            buyLadder = buyLadder,
            sellLadder = sellLadder,
            hardStopLossPrice = hardStop,
            stopLossRiskPercent = stopRiskPct,
            trailingStopRule = trailingStopRule,
            fibSupport382 = fib382,
            fibSupport500 = fib500,
            fibSupport618 = fib618,
            strategyChecks = checks,
            riskManagementRule = riskManagementRule,
            fivePillarReport = fivePillarReport
        )
    }

    private fun classifyMarketStage(
        stock: LongTermStockAnalysis,
        cmp: Double,
        sma50: Double,
        sma200: Double
    ): MarketStage {
        val anchor = stock.chartCloses.takeLast(3).takeIf { it.isNotEmpty() }?.average() ?: cmp
        val above200 = anchor >= sma200 * 0.97
        val nearOrAbove50 = anchor >= sma50 * 0.955
        val golden = sma50 >= sma200 * 0.985

        return when {
            stock.verdict.isBullish && above200 && golden ->
                MarketStage.STAGE_2_ADVANCING
            above200 && nearOrAbove50 && golden && stock.accumulationRatio >= 0.88 ->
                MarketStage.STAGE_2_ADVANCING
            above200 && golden && (!nearOrAbove50 || stock.accumulationRatio < 0.85 || stock.rsi14Daily > 78.0) ->
                MarketStage.STAGE_3_DISTRIBUTION
            !above200 && !nearOrAbove50 && (!golden || stock.oneYearReturnPercent < -10.0) ->
                MarketStage.STAGE_4_DECLINING
            nearOrAbove50 && !above200 ->
                MarketStage.STAGE_1_ACCUMULATION
            abs(stock.distanceFrom200DmaPercent) <= 8.0 && stock.accumulationRatio >= 0.90 ->
                MarketStage.STAGE_1_ACCUMULATION
            else ->
                MarketStage.STAGE_4_DECLINING
        }
    }

    private fun buildBuyLadder(
        stock: LongTermStockAnalysis,
        cmp: Double,
        sma50: Double,
        sma200: Double,
        fib382: Double,
        fib500: Double,
        fib618: Double,
        hardStop: Double,
        high52: Double,
        reversalTrigger: Double,
        shouldAvoidFreshBuy: Boolean,
        stage: MarketStage
    ): List<BuyTranchePoint> {
        if (shouldAvoidFreshBuy) {
            val confirmBreakout = roundPrice(max(reversalTrigger * 1.05, sma200 * 1.03))
            val deepBase = roundPrice(max(hardStop * 1.03, min(cmp * 0.92, fib618)))
            return listOf(
                BuyTranchePoint(
                    trancheLabel = "Wait · Reversal Entry (40%)",
                    allocationPercent = 40,
                    triggerPrice = reversalTrigger,
                    ruleNote = "Do NOT buy current weakness. Enter only after a strong daily close back above 50 DMA."
                ),
                BuyTranchePoint(
                    trancheLabel = "Confirmation Add (35%)",
                    allocationPercent = 35,
                    triggerPrice = confirmBreakout,
                    ruleNote = "Add on follow-through strength above 200 DMA with higher-than-average volume."
                ),
                BuyTranchePoint(
                    trancheLabel = "Base Re-Test Reserve (25%)",
                    allocationPercent = 25,
                    triggerPrice = deepBase,
                    ruleNote = "Only if a multi-week higher low forms and holds firmly above stop-loss."
                )
            )
        }

        // Favorable Stage 1 / Stage 2 / selective dip setup
        val rawT1 = if (stock.distanceFrom200DmaPercent > 26.0) {
            min(cmp * 0.97, max(stock.buyZoneHigh, sma50 * 1.02))
        } else {
            min(cmp * 1.005, max(stock.buyZoneHigh, cmp * 0.985))
        }
        val t1 = roundPrice(max(rawT1, hardStop * 1.08))

        val supportAnchor = listOf(stock.buyZoneLow, sma50, fib382)
            .filter { it < t1 * 0.985 && it > hardStop * 1.03 }
            .maxOrNull() ?: (t1 * 0.945)
        val t2 = roundPrice(min(supportAnchor, t1 * 0.965).coerceAtLeast(hardStop * 1.05))

        val deepAnchor = listOf(sma200, fib500, stock.buyZoneLow * 0.96)
            .filter { it < t2 * 0.985 && it > hardStop * 1.02 }
            .maxOrNull() ?: (t2 * 0.94)
        val t3 = if (stage == MarketStage.STAGE_2_ADVANCING && high52 <= cmp * 1.12) {
            roundPrice(max(high52 * 1.01, cmp * 1.03))
        } else {
            roundPrice(min(deepAnchor, t2 * 0.965).coerceAtLeast(hardStop * 1.025))
        }

        val t3Label = if (t3 > t1) {
            "Tranche 3 · Breakout Pyramid"
        } else {
            "Tranche 3 · Deep Value Zone"
        }
        val t3Rule = if (t3 > t1) {
            "Pyramid final 25% on fresh 52-week breakout above resistance with rising volume."
        } else {
            "Deploy final 25% near 200 DMA / Fib 50% strong demand zone if support holds."
        }

        return listOf(
            BuyTranchePoint(
                trancheLabel = "Tranche 1 · Starter Entry",
                allocationPercent = 40,
                triggerPrice = t1,
                ruleNote = "Initiate core position near upper buy zone when daily trend stays above support."
            ),
            BuyTranchePoint(
                trancheLabel = "Tranche 2 · Pullback Dip",
                allocationPercent = 35,
                triggerPrice = t2,
                ruleNote = "Accumulate on healthy pullback toward 50 DMA / Fib 38.2% support zone."
            ),
            BuyTranchePoint(
                trancheLabel = t3Label,
                allocationPercent = 25,
                triggerPrice = t3,
                ruleNote = t3Rule
            )
        )
    }

    private fun buildSellLadder(
        stock: LongTermStockAnalysis,
        cmp: Double,
        high52: Double,
        stage: MarketStage,
        targetMultiplier: Double = 1.0
    ): List<SellTargetPoint> {
        val baseS2 = max(stock.target1Year, cmp * 1.24)
        val baseS3 = max(stock.target2Year, baseS2 * 1.25)

        val baseS1 = when {
            high52 > cmp * 1.10 && high52 < baseS2 * 0.92 -> high52
            else -> cmp + (baseS2 - cmp) * 0.52
        }.coerceAtLeast(cmp * 1.12)

        // Calibrate target prices using 5-Pillar Macro + Geopolitical + Company Back Data multiplier
        // Scaling the target level directly (with strict ascending floors above CMP)
        val scaledS1 = max(cmp * 1.06, baseS1 * targetMultiplier)
        val scaledS2 = max(scaledS1 * 1.08, baseS2 * targetMultiplier)
        val scaledS3 = max(scaledS2 * 1.12, baseS3 * targetMultiplier)

        val s1 = roundPrice(scaledS1)
        val s2 = roundPrice(max(scaledS2, s1 * 1.08))
        val s3 = roundPrice(max(scaledS3, s2 * 1.12))

        val s1Upside = ((s1 - cmp) / cmp) * 100.0
        val s2Upside = ((s2 - cmp) / cmp) * 100.0
        val s3Upside = ((s3 - cmp) / cmp) * 100.0

        val step1Note = if (stage == MarketStage.STAGE_3_DISTRIBUTION || stage == MarketStage.STAGE_4_DECLINING) {
            "Use relief rallies to lighten position & shift stop-loss to break-even."
        } else {
            "Book partial profits at first resistance & raise stop-loss to cost (risk-free trade)."
        }

        return listOf(
            SellTargetPoint(
                stepLabel = "Sell 1 · Risk-Free Milestone",
                bookPercent = 30,
                targetPrice = s1,
                upsidePercent = s1Upside,
                trailingNote = step1Note
            ),
            SellTargetPoint(
                stepLabel = "Sell 2 · 1-Year Core Target",
                bookPercent = 40,
                targetPrice = s2,
                upsidePercent = s2Upside,
                trailingNote = "Lock major compounding gains; trail remaining shares using the 50 DMA."
            ),
            SellTargetPoint(
                stepLabel = "Sell 3 · Multi-Year Runner",
                bookPercent = 30,
                targetPrice = s3,
                upsidePercent = s3Upside,
                trailingNote = "Hold runners for 18–24M upside; exit fully if weekly close breaks 50 DMA."
            )
        )
    }

    private fun roundPrice(value: Double): Double {
        return when {
            value < 10.0 -> round(value * 100.0) / 100.0
            value < 100.0 -> round(value * 10.0) / 10.0
            else -> round(value * 2.0) / 2.0
        }
    }

    private fun fmt(currency: String, value: Double): String {
        return if (value < 50.0) {
            "$currency${String.format("%.2f", value)}"
        } else {
            "$currency${String.format("%.1f", value)}"
        }
    }
}
