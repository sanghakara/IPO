package com.example.domain

import com.example.model.InvestDecision
import com.example.model.LongTermStockAnalysis
import com.example.model.LongTermVerdict
import com.example.model.StockPredictionSummary
import java.util.Locale
import kotlin.math.max
import kotlin.math.round

/**
 * Translates technical 2-year OHLCV analysis into a plain-English "Should You Invest?" decision
 * and multi-horizon quantitative price projections (3M, 6M, 1Y, 2Y) for user-added stocks.
 */
object StockPredictionEngine {

    fun buildPrediction(stock: LongTermStockAnalysis): StockPredictionSummary {
        val cmp = stock.lastPrice.coerceAtLeast(0.05)

        val decision = when (stock.verdict) {
            LongTermVerdict.STRONG_BUY -> InvestDecision.INVEST_NOW
            LongTermVerdict.BUY_ON_DIPS -> InvestDecision.ACCUMULATE_ON_DIPS
            LongTermVerdict.HOLD_WATCH -> InvestDecision.WAIT_AND_WATCH
            LongTermVerdict.BOOK_PROFIT, LongTermVerdict.SELL_EXIT -> InvestDecision.DO_NOT_INVEST
        }

        // Derive realistic 3M and 6M technical price projections anchored between CMP and 1Y target
        val oneYearGain = (stock.target1Year - cmp).coerceAtLeast(cmp * 0.02)
        val momentumBoost = when {
            stock.verdict == LongTermVerdict.STRONG_BUY -> 1.08
            stock.verdict == LongTermVerdict.BUY_ON_DIPS -> 1.0
            stock.verdict == LongTermVerdict.HOLD_WATCH -> 0.85
            else -> 0.65
        }
        val raw3M = cmp + (oneYearGain * 0.30 * momentumBoost)
        val raw6M = cmp + (oneYearGain * 0.58 * momentumBoost)

        val target3M = roundNice(raw3M.coerceIn(cmp * 1.01, stock.target1Year * 0.94))
        val target6M = roundNice(max(target3M * 1.02, raw6M).coerceAtMost(stock.target1Year * 0.98))
        val target1Y = roundNice(max(target6M * 1.02, stock.target1Year))
        val target2Y = roundNice(max(target1Y * 1.05, stock.target2Year))

        val upside3M = ((target3M - cmp) / cmp) * 100.0
        val upside6M = ((target6M - cmp) / cmp) * 100.0
        val upside1Y = ((target1Y - cmp) / cmp) * 100.0
        val upside2Y = ((target2Y - cmp) / cmp) * 100.0

        val cur = stock.currencySymbol
        val dmaTag = if (stock.isGoldenCross) "Golden Cross (50 DMA > 200 DMA)" else "50 DMA below 200 DMA"
        val cagrTxt = String.format(Locale.US, "%+.1f%%", stock.twoYearCagrPercent)
        val buyZoneTxt = "$cur${fmtShort(stock.buyZoneLow)}–${fmtShort(stock.buyZoneHigh)}"

        val plainVerdict = when (decision) {
            InvestDecision.INVEST_NOW ->
                "Strong bullish structure with $dmaTag and $cagrTxt 2Y CAGR. You can invest in staggered tranches inside $buyZoneTxt with a protective stop-loss at $cur${fmtShort(stock.exitStopLoss)}."
            InvestDecision.ACCUMULATE_ON_DIPS ->
                "Healthy long-term trend ($cagrTxt 2Y CAGR), but chasing sharp rallies lowers risk-reward. Accumulate gradually on dips near $buyZoneTxt for 1–2Y compounding."
            InvestDecision.WAIT_AND_WATCH ->
                "Momentum is mixed or consolidating near key moving averages (RSI ${String.format(Locale.US, "%.0f", stock.rsi14Daily)}). Wait for a clearer breakout above resistance or pullback toward 200 DMA before committing fresh capital."
            InvestDecision.DO_NOT_INVEST ->
                "Weak technical structure ($dmaTag, ${String.format(Locale.US, "%.1f%%", stock.discountFrom52WHighPercent)} below 52W high). Avoid fresh buying right now and protect existing capital below $cur${fmtShort(stock.exitStopLoss)}."
        }

        val confidence = when (decision) {
            InvestDecision.INVEST_NOW -> stock.convictionScore.coerceIn(68, 95)
            InvestDecision.ACCUMULATE_ON_DIPS -> stock.convictionScore.coerceIn(58, 86)
            InvestDecision.WAIT_AND_WATCH -> stock.convictionScore.coerceIn(42, 65)
            InvestDecision.DO_NOT_INVEST -> (100 - stock.convictionScore).coerceIn(60, 92)
        }

        return StockPredictionSummary(
            decision = decision,
            confidencePercent = confidence,
            plainVerdict = plainVerdict,
            target3Month = target3M,
            upside3MonthPercent = upside3M,
            target6Month = target6M,
            upside6MonthPercent = upside6M,
            target1Year = target1Y,
            upside1YearPercent = upside1Y,
            target2Year = target2Y,
            upside2YearPercent = upside2Y,
            idealEntryLabel = buyZoneTxt,
            stopLossPrice = stock.exitStopLoss,
            downsideRiskPercent = stock.downsideRiskPercent
        )
    }

    private fun roundNice(value: Double): Double = when {
        value < 20.0 -> round(value * 20.0) / 20.0
        value < 200.0 -> round(value * 10.0) / 10.0
        else -> round(value)
    }

    private fun fmtShort(v: Double): String = when {
        v >= 1000.0 -> String.format(Locale.US, "%,.0f", v)
        v < 20.0 -> String.format(Locale.US, "%.2f", v)
        else -> String.format(Locale.US, "%.1f", v)
    }
}
