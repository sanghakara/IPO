package com.example.domain

import com.example.model.CrowdPsychologyState
import com.example.model.DayForecast
import com.example.model.ForecastConfidence
import com.example.model.GeopoliticalRiskLevel
import com.example.model.GuruVerdict
import com.example.model.IpoBoard
import com.example.model.IpoItem
import com.example.model.MacroGeopoliticalSnapshot
import com.example.model.MarketGuruInsight
import com.example.model.MarketRegime
import com.example.ui.util.Formatters
import java.util.Locale
import kotlin.math.max
import kotlin.math.round

/**
 * Quantitative Share Market Guru advisor and 3-day post-listing price trajectory model.
 * Combines live GMP %, subscription velocity, Mainboard vs SME circuit/liquidity dynamics,
 * and live 5-pillar macro/crowd/geopolitical conditions to calibrate Sell vs Hold prices.
 */
object MarketGuruAdvisor {

    fun analyze(
        ipoName: String,
        board: IpoBoard,
        issuePrice: Double,
        liveGmp: Double,
        subscriptionTotal: Double?,
        macro: MacroGeopoliticalSnapshot? = null
    ): MarketGuruInsight {
        val safeIssue = max(1.0, issuePrice)
        val estListing = max(1.0, safeIssue + liveGmp)
        val gmpPct = (liveGmp / safeIssue) * 100.0
        val sub = subscriptionTotal ?: 0.0
        val isSme = board == IpoBoard.SME

        val isHighStressMacro = macro != null && (
            macro.geoRiskLevel == GeopoliticalRiskLevel.HIGH_SHOCK ||
                macro.marketRegime == MarketRegime.BEAR_RISK_OFF ||
                macro.crowdState == CrowdPsychologyState.EXTREME_FEAR ||
                macro.indiaVix >= 22.0
            )
        val macroMult = (macro?.combinedMultiplier ?: 1.0).coerceIn(0.78, 1.10)

        val baseVerdict = when {
            gmpPct >= 45.0 && (isSme || sub < 60.0) -> GuruVerdict.SELL_ON_LISTING
            gmpPct >= 45.0 -> GuruVerdict.BOOK_PARTIAL_HOLD_REST
            gmpPct >= 18.0 -> GuruVerdict.BOOK_PARTIAL_HOLD_REST
            gmpPct >= 7.0 && (sub >= 8.0 || sub == 0.0) -> GuruVerdict.HOLD_FOR_MOMENTUM
            gmpPct >= 7.0 -> GuruVerdict.BOOK_PARTIAL_HOLD_REST
            else -> GuruVerdict.STRICT_SL_EXIT
        }
        // Under geopolitical shock / extreme fear / bear market, book listing pops earlier to dodge flipper dumps
        val verdict = when {
            isHighStressMacro && gmpPct >= 30.0 -> GuruVerdict.SELL_ON_LISTING
            isHighStressMacro && baseVerdict == GuruVerdict.HOLD_FOR_MOMENTUM -> GuruVerdict.BOOK_PARTIAL_HOLD_REST
            else -> baseVerdict
        }

        val confidence = when {
            sub >= 25.0 && gmpPct >= 20.0 -> ForecastConfidence.HIGH
            sub >= 5.0 || gmpPct >= 10.0 -> ForecastConfidence.MODERATE
            else -> ForecastConfidence.SPECULATIVE
        }

        val bookPct = when {
            isSme && verdict == GuruVerdict.SELL_ON_LISTING -> 100
            isSme && verdict == GuruVerdict.STRICT_SL_EXIT -> 100
            isSme -> 100 // SME single lots cannot be partially split
            verdict == GuruVerdict.SELL_ON_LISTING -> 80
            verdict == GuruVerdict.BOOK_PARTIAL_HOLD_REST -> 50
            verdict == GuruVerdict.HOLD_FOR_MOMENTUM -> 25
            else -> 100
        }

        val rawSellAt = when (verdict) {
            GuruVerdict.SELL_ON_LISTING -> estListing * 1.02
            GuruVerdict.BOOK_PARTIAL_HOLD_REST -> estListing * 1.04
            GuruVerdict.HOLD_FOR_MOMENTUM -> max(estListing * 1.10, safeIssue * 1.18)
            GuruVerdict.STRICT_SL_EXIT -> max(estListing * 1.02, safeIssue * 1.03)
        }
        // Apply dampened live macro/geo calibration to sell-at target
        val sellCalib = 1.0 + (macroMult - 1.0) * 0.45
        val sellAtPrice = roundPrice(max(1.0, rawSellAt * sellCalib))

        val baseStopLoss = when (verdict) {
            GuruVerdict.SELL_ON_LISTING -> max(safeIssue * 1.08, estListing * 0.93)
            GuruVerdict.BOOK_PARTIAL_HOLD_REST -> max(safeIssue * 1.02, estListing * 0.93)
            GuruVerdict.HOLD_FOR_MOMENTUM -> max(safeIssue * 0.96, estListing * 0.91)
            GuruVerdict.STRICT_SL_EXIT -> minOf(safeIssue * 0.93, estListing * 0.94)
        }
        val strictStopLoss = roundPrice(
            if (isHighStressMacro) {
                // Tighten SL upward to preserve listing capital during macro/geo shock
                minOf(sellAtPrice * 0.97, max(baseStopLoss, estListing * 0.955))
            } else {
                baseStopLoss
            }
        )

        val forecasts = buildThreeDayForecast(
            board = board,
            safeIssue = safeIssue,
            estListing = estListing,
            gmpPct = gmpPct,
            sub = sub,
            verdict = verdict,
            sellAtPrice = sellAtPrice,
            strictStopLoss = strictStopLoss,
            macroMult = macroMult
        )

        val day3Expected = forecasts.last().expectedPrice
        val holdTargetPrice = roundPrice(max(sellAtPrice * 1.04, max(day3Expected, forecasts.maxOf { it.rangeHigh } * 0.97)))

        val headline = when (verdict) {
            GuruVerdict.SELL_ON_LISTING ->
                "Sell near ${Formatters.formatInr(sellAtPrice)} on listing day to lock ${Formatters.formatPercent(gmpPct)} pop before afternoon profit-booking."
            GuruVerdict.BOOK_PARTIAL_HOLD_REST ->
                "Book $bookPct% near ${Formatters.formatInr(sellAtPrice)} at open; hold remaining for ${Formatters.formatInr(holdTargetPrice)} with SL ${Formatters.formatInr(strictStopLoss)}."
            GuruVerdict.HOLD_FOR_MOMENTUM ->
                "Hold through Days 1–3 targeting ${Formatters.formatInr(holdTargetPrice)}; keep strict stop-loss at ${Formatters.formatInr(strictStopLoss)}."
            GuruVerdict.STRICT_SL_EXIT ->
                "Weak grey market signal (${Formatters.formatPercent(gmpPct)}). Protect capital with SL ${Formatters.formatInr(strictStopLoss)} or exit near ${Formatters.formatInr(sellAtPrice)}."
        }

        val reasons = buildGuruReasons(
            ipoName = ipoName,
            board = board,
            gmpPct = gmpPct,
            sub = sub,
            verdict = verdict,
            sellAtPrice = sellAtPrice,
            strictStopLoss = strictStopLoss,
            macro = macro
        )

        return MarketGuruInsight(
            verdict = verdict,
            confidence = confidence,
            sellAtPrice = sellAtPrice,
            holdTargetPrice = holdTargetPrice,
            strictStopLoss = strictStopLoss,
            bookPercentSuggestion = bookPct,
            headlineSummary = headline,
            guruReasons = reasons,
            threeDayForecast = forecasts
        )
    }

    fun analyze(
        ipo: IpoItem,
        macro: MacroGeopoliticalSnapshot? = null
    ): MarketGuruInsight = analyze(
        ipoName = ipo.name,
        board = ipo.board,
        issuePrice = if (ipo.priceMax > 0.0) ipo.priceMax else 100.0,
        liveGmp = ipo.gmp,
        subscriptionTotal = ipo.subscriptionTotal,
        macro = macro
    )

    private fun buildThreeDayForecast(
        board: IpoBoard,
        safeIssue: Double,
        estListing: Double,
        gmpPct: Double,
        sub: Double,
        verdict: GuruVerdict,
        sellAtPrice: Double,
        strictStopLoss: Double,
        macroMult: Double = 1.0
    ): List<DayForecast> {
        val isSme = board == IpoBoard.SME
        val dayStepAdj = 1.0 + (macroMult - 1.0) * 0.35

        // Day 1 (Listing Day): Open near Est. Listing; intraday move driven by subscription vs flipper supply + live macro
        val d1CloseMult = when {
            isSme && gmpPct >= 25.0 -> 1.048 // SME often locks at +5% upper circuit above listing open
            isSme && gmpPct < 5.0 -> 0.96
            gmpPct >= 60.0 && sub < 40.0 -> 0.95 // Stretched bumper pop sees afternoon profit-booking
            sub >= 40.0 && gmpPct >= 15.0 -> 1.05 // Heavy institutional spillover lifts close
            gmpPct >= 10.0 -> 1.02
            gmpPct >= 0.0 -> 0.99
            else -> 0.95
        } * dayStepAdj
        val d1Close = roundPrice(max(1.0, estListing * d1CloseMult))
        val d1Spread = if (isSme) 0.05 else if (gmpPct >= 40.0) 0.09 else 0.06
        val d1Low = roundPrice(max(1.0, minOf(estListing, d1Close) * (1.0 - d1Spread * 0.65)))
        val d1High = roundPrice(maxOf(estListing, d1Close) * (1.0 + d1Spread * 0.7))

        // Day 2 (T+1): Short-term flippers exit vs fresh delivery buying
        val d2Mult = when {
            isSme && gmpPct >= 30.0 -> 1.045 // 5% circuit continuation
            isSme && gmpPct < 5.0 -> 0.955
            verdict == GuruVerdict.SELL_ON_LISTING -> 0.965 // Cooling/mean reversion after Day 1 spike
            sub >= 30.0 && gmpPct >= 12.0 -> 1.04
            gmpPct >= 8.0 -> 1.015
            else -> 0.97
        } * dayStepAdj
        val d2Expected = roundPrice(max(1.0, d1Close * d2Mult))
        val d2Band = if (isSme) 0.05 else 0.065
        val d2Low = roundPrice(max(1.0, d2Expected * (1.0 - d2Band)))
        val d2High = roundPrice(d2Expected * (1.0 + d2Band))

        // Day 3 (T+2): Post-listing trend establishment (institutional follow-through vs base building)
        val d3Mult = when {
            isSme && gmpPct >= 35.0 -> 1.035
            isSme && gmpPct < 5.0 -> 0.96
            verdict == GuruVerdict.HOLD_FOR_MOMENTUM -> 1.055
            verdict == GuruVerdict.BOOK_PARTIAL_HOLD_REST && sub >= 20.0 -> 1.045
            verdict == GuruVerdict.SELL_ON_LISTING -> 0.985
            else -> 0.98
        } * dayStepAdj
        val d3Expected = roundPrice(max(1.0, d2Expected * d3Mult))
        val d3Band = if (isSme) 0.05 else 0.075
        val d3Low = roundPrice(max(1.0, d3Expected * (1.0 - d3Band)))
        val d3High = roundPrice(d3Expected * (1.0 + d3Band))

        val day1 = DayForecast(
            dayNumber = 1,
            dayLabel = "Day 1",
            sessionTag = "Listing Open",
            expectedPrice = d1Close,
            rangeLow = d1Low,
            rangeHigh = d1High,
            gainVsIssuePercent = ((d1Close - safeIssue) / safeIssue) * 100.0,
            trendTag = when {
                isSme && gmpPct >= 25.0 -> "Upper Circuit Watch (+5%)"
                gmpPct >= 45.0 -> "Gap-Up & Profit Booking"
                gmpPct >= 15.0 -> "Strong Opening Demand"
                gmpPct >= 0.0 -> "Muted / Range-Bound Open"
                else -> "Discount Open Risk"
            },
            guruAction = when (verdict) {
                GuruVerdict.SELL_ON_LISTING -> "Sell near ${Formatters.formatInr(sellAtPrice)} in first 30 mins."
                GuruVerdict.BOOK_PARTIAL_HOLD_REST -> "Book partial near ${Formatters.formatInr(sellAtPrice)}; set SL ${Formatters.formatInr(strictStopLoss)}."
                GuruVerdict.HOLD_FOR_MOMENTUM -> "Hold opening dip if above ${Formatters.formatInr(strictStopLoss)}."
                GuruVerdict.STRICT_SL_EXIT -> "Exit on bounce near ${Formatters.formatInr(sellAtPrice)}; honor SL ${Formatters.formatInr(strictStopLoss)}."
            }
        )

        val day2 = DayForecast(
            dayNumber = 2,
            dayLabel = "Day 2",
            sessionTag = "T+1 Follow-Through",
            expectedPrice = d2Expected,
            rangeLow = d2Low,
            rangeHigh = d2High,
            gainVsIssuePercent = ((d2Expected - safeIssue) / safeIssue) * 100.0,
            trendTag = when {
                d2Expected > d1Close * 1.02 -> "Institutional Accumulation"
                d2Expected < d1Close * 0.98 -> "Flipper Supply Dip"
                else -> "Sideways Consolidation"
            },
            guruAction = if (d2Expected >= d1Close) {
                "Raise trailing SL to ${Formatters.formatInr(roundPrice(max(strictStopLoss, d1Low)))} and ride momentum."
            } else {
                "Avoid fresh averaging; exit remaining shares if ${Formatters.formatInr(d2Low)} breaks."
            }
        )

        val day3 = DayForecast(
            dayNumber = 3,
            dayLabel = "Day 3",
            sessionTag = "T+2 Trend Setup",
            expectedPrice = d3Expected,
            rangeLow = d3Low,
            rangeHigh = d3High,
            gainVsIssuePercent = ((d3Expected - safeIssue) / safeIssue) * 100.0,
            trendTag = when {
                d3Expected > d2Expected * 1.02 -> "Momentum Breakout"
                d3Expected < d2Expected * 0.98 -> "Post-Pop Mean Reversion"
                else -> "Support Base Formation"
            },
            guruAction = if (d3Expected >= sellAtPrice) {
                "Book next tranche near ${Formatters.formatInr(d3High)} or hold for long-term with SL ${Formatters.formatInr(d2Low)}."
            } else {
                "Review exit near ${Formatters.formatInr(d3Expected)} if volume dries up below Day 1 open."
            }
        )

        return listOf(day1, day2, day3)
    }

    private fun buildGuruReasons(
        ipoName: String,
        board: IpoBoard,
        gmpPct: Double,
        sub: Double,
        verdict: GuruVerdict,
        sellAtPrice: Double,
        strictStopLoss: Double,
        macro: MacroGeopoliticalSnapshot? = null
    ): List<String> {
        val list = mutableListOf<String>()
        list.add(
            when {
                gmpPct >= 45.0 ->
                    "High grey market premium (${Formatters.formatPercent(gmpPct)}) typically prices in near-term upside at listing, making partial/full booking near ${Formatters.formatInr(sellAtPrice)} prudent."
                gmpPct >= 18.0 ->
                    "Healthy ${Formatters.formatPercent(gmpPct)} GMP creates a strong listing buffer—booking half at open lets you ride Day 2–3 gains risk-free."
                gmpPct >= 7.0 ->
                    "Moderate ${Formatters.formatPercent(gmpPct)} premium leaves room for steady institutional buying over the first 2–3 trading sessions."
                else ->
                    "Flat/negative GMP (${Formatters.formatPercent(gmpPct)}) indicates weak grey market appetite—strictly respect your ${Formatters.formatInr(strictStopLoss)} stop-loss."
            }
        )

        if (macro != null) {
            val adjPct = (macro.combinedMultiplier - 1.0) * 100.0
            list.add(
                String.format(
                    Locale.US,
                    "Live Macro & Geo Calibration (%+.1f%%): Nifty %s · India VIX %.1f (%s) · Brent Crude $%.0f (%s geo risk).",
                    adjPct,
                    macro.marketRegime.shortLabel,
                    macro.indiaVix,
                    macro.crowdState.shortLabel,
                    macro.brentCrudePrice,
                    macro.geoRiskLevel.shortLabel
                )
            )
        }

        if (sub > 0.0) {
            list.add(
                when {
                    sub >= 40.0 -> "Oversubscribed ${Formatters.formatSubscription(sub)} — unmet institutional/HNI demand often drives Day 1–2 follow-through buying."
                    sub >= 10.0 -> "Solid ${Formatters.formatSubscription(sub)} subscription supports healthy listing liquidity and tighter bid-ask spreads."
                    else -> "Subdued ${Formatters.formatSubscription(sub)} subscription means limited post-listing chase demand; watch opening volume closely."
                }
            )
        } else {
            list.add("Subscription ratio is still updating—re-check final Day-3 QIB & NII demand before finalizing listing-day size.")
        }

        if (board == IpoBoard.SME) {
            list.add("SME Rule: $ipoName trades in full lot sizes with strict 5% daily circuit limits—prefer pre-open limit orders to avoid getting trapped in a lower circuit.")
        } else {
            val secondTip = if (verdict == GuruVerdict.HOLD_FOR_MOMENTUM) {
                "Watch the 10:15 AM opening-range low on Day 1; sustained closes above it confirm institutional accumulation into Day 3."
            } else {
                "Retail & HNI short-term flippers usually create peak volatility between 10:00 AM and 10:45 AM on Day 1."
            }
            list.add(secondTip)
        }
        return list
    }

    private fun roundPrice(value: Double): Double = round(value * 2.0) / 2.0
}
