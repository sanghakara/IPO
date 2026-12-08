package com.example.domain

import com.example.model.BreakoutStage
import com.example.model.DailyCandle
import com.example.model.Under50StockOpportunity
import com.example.model.VolatilityRiskLevel
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * Dual-horizon quantitative engine for sub-₹50 Indian equities evaluating:
 * 1) 3-4 Month Breakout ("Boom") Potential: 20D/50D alignment, volatility contraction squeeze,
 *    15-session institutional volume expansion, 63-day relative momentum, MACD & RSI sweet spot.
 * 2) Long-Term Hold Quality: 200 DMA primary trend, 2-year CAGR, accumulation flow & drawdown control.
 */
object Under50BreakoutEngine {

    fun analyzeOpportunity(
        yahooSymbol: String,
        symbol: String,
        displayName: String,
        sectorOrTag: String,
        lastPrice: Double,
        previousClose: Double,
        candles: List<DailyCandle>
    ): Under50StockOpportunity {
        val valid = candles.filter { it.close > 0.0 && it.high > 0.0 && it.low > 0.0 }
        val closes = valid.map { it.close }.ifEmpty { listOf(lastPrice.coerceAtLeast(1.0)) }
        val cmp = if (lastPrice > 0.0) lastPrice else closes.last()

        val longTerm = LongTermStockEngine.analyzeStock(
            yahooSymbol = yahooSymbol,
            symbol = symbol,
            displayName = displayName,
            sectorOrTag = sectorOrTag,
            currencySymbol = "₹",
            lastPrice = cmp,
            previousClose = previousClose,
            candles = valid
        )

        val sma20 = closes.takeLast(min(20, closes.size)).average()
        val sma50 = longTerm.sma50
        val sma200 = longTerm.sma200

        // 3-Month (~63 trading days) momentum return
        val price3MAgo = closes.getOrElse((closes.size - 63).coerceAtLeast(0)) { closes.first() }
        val threeMonthPct = if (price3MAgo > 0.0) ((cmp - price3MAgo) / price3MAgo) * 100.0 else 0.0

        // 20-day base tightness / volatility contraction (smaller range = coiled spring)
        val recent20 = valid.takeLast(min(20, valid.size))
        val high20 = recent20.maxOfOrNull { it.high } ?: cmp
        val low20 = recent20.minOfOrNull { it.low } ?: cmp
        val baseTightnessPct = if (low20 > 0.0) ((high20 - low20) / low20) * 100.0 else 15.0

        // Volume expansion: recent 15 sessions vs prior 45 sessions
        val volSurge = computeVolumeExpansion(valid)

        // 3-4 Month Boom / Breakout Score (0..100, neutral baseline 45)
        var boom = 45
        val notes = mutableListOf<String>()

        // Factor 1: Short/medium MA breakout alignment
        when {
            cmp > sma20 && sma20 >= sma50 * 0.99 -> {
                boom += 16
                notes.add("Trading above 20 DMA (₹${fmt(sma20)}) & 50 DMA (₹${fmt(sma50)}) — short-term breakout alignment active.")
            }
            cmp >= sma20 * 0.97 && cmp >= sma200 * 0.95 -> {
                boom += 8
                notes.add("Consolidating near 20 DMA (₹${fmt(sma20)}); breakout trigger above ₹${fmt(high20)}.")
            }
            cmp < sma50 * 0.93 -> {
                boom -= 14
            }
        }

        // Factor 2: Volatility Contraction Base (Coiled Spring)
        when {
            baseTightnessPct <= 14.0 && cmp >= sma50 * 0.97 -> {
                boom += 14
                notes.add("Tight ${fmt(baseTightnessPct)}% 20-day consolidation base — coiled for a 3-4 month expansion move.")
            }
            baseTightnessPct <= 22.0 && cmp >= sma50 * 0.95 -> {
                boom += 7
            }
            baseTightnessPct >= 38.0 -> {
                boom -= 8
            }
        }

        // Factor 3: Volume Surge Confirmation
        when {
            volSurge >= 1.35 -> {
                boom += 14
                notes.add("Volume surge at ${String.format(Locale.US, "%.2fx", volSurge)} 60-day baseline signals fresh accumulation.")
            }
            volSurge >= 1.10 -> {
                boom += 7
            }
            volSurge <= 0.65 -> {
                boom -= 6
            }
        }

        // Factor 4: 3-Month Momentum & MACD/RSI Sweet Spot
        val rsi = longTerm.rsi14Daily
        val macdPositive = longTerm.macdLine > longTerm.macdSignal && longTerm.macdHistogram >= 0.0
        when {
            macdPositive && rsi in 48.0..68.0 -> {
                boom += 13
                notes.add("Fresh positive MACD crossover with balanced RSI (${fmt(rsi)}) — room to run over 3-4 months.")
            }
            rsi in 40.0..55.0 && threeMonthPct in -8.0..15.0 -> {
                boom += 6
            }
            rsi > 75.0 -> {
                boom -= 7
                notes.add("Near-term RSI overbought (${fmt(rsi)}); wait for a 5-8% dip before entering.")
            }
            !macdPositive && rsi < 40.0 -> {
                boom -= 12
            }
        }

        if (threeMonthPct in 6.0..35.0) {
            boom += 8
        } else if (threeMonthPct < -18.0) {
            boom -= 10
        }

        val boomScore = boom.coerceIn(12, 96)
        val longHoldScore = longTerm.convictionScore
        val combinedScore = ((boomScore * 0.55) + (longHoldScore * 0.45)).roundToInt().coerceIn(12, 96)

        val stage = when {
            boomScore >= 72 && longHoldScore >= 58 && rsi <= 72.0 -> BreakoutStage.COILED_BREAKOUT
            boomScore >= 62 && longHoldScore >= 50 -> BreakoutStage.EARLY_MOMENTUM
            longHoldScore >= 58 && boomScore >= 46 -> BreakoutStage.VALUE_ACCUMULATION
            rsi > 72.0 || (boomScore >= 55 && longHoldScore < 50) -> BreakoutStage.EXTENDED_WAIT
            else -> BreakoutStage.AVOID_WEAK
        }

        val riskLevel = when {
            longTerm.annualizedVolatilityPercent <= 32.0 && longTerm.maxDrawdownPercent <= 28.0 -> VolatilityRiskLevel.MODERATE
            longTerm.annualizedVolatilityPercent <= 48.0 && longTerm.maxDrawdownPercent <= 45.0 -> VolatilityRiskLevel.ELEVATED
            else -> VolatilityRiskLevel.HIGH
        }

        // 3-4 Month Swing Breakout Target & Long-Term Hold Target
        val swingBoostPct = when (stage) {
            BreakoutStage.COILED_BREAKOUT -> (18.0 + (boomScore - 70) * 0.65).coerceIn(18.0, 38.0)
            BreakoutStage.EARLY_MOMENTUM -> (14.0 + (boomScore - 60) * 0.55).coerceIn(14.0, 30.0)
            BreakoutStage.VALUE_ACCUMULATION -> 16.0
            BreakoutStage.EXTENDED_WAIT -> 10.0
            BreakoutStage.AVOID_WEAK -> 6.0
        } / 100.0

        val target3To4M = roundTick(max(cmp * (1.0 + swingBoostPct), high20 * 1.08))
        val targetLongTerm = roundTick(max(longTerm.target2Year, target3To4M * 1.25))

        // Disciplined Buy Zone & Strict Stop-Loss for Sub-₹50 Volatility
        val buyZoneHigh = roundTick(
            if (stage == BreakoutStage.EXTENDED_WAIT) min(cmp * 0.96, sma20 * 1.01) else cmp * 1.015
        )
        val buyZoneLow = roundTick(max(0.5, min(buyZoneHigh * 0.92, max(low20 * 0.99, sma50 * 0.96))))
        val stopLoss = roundTick(max(0.5, min(longTerm.exitStopLoss, min(low20 * 0.94, cmp * 0.87))))

        val upside3To4MPct = ((target3To4M - cmp) / cmp) * 100.0
        val upsideLongPct = ((targetLongTerm - cmp) / cmp) * 100.0
        val downsideRiskPct = ((cmp - stopLoss) / cmp) * 100.0

        if (longTerm.isGoldenCross && notes.size < 3) {
            notes.add("Long-term Golden Cross intact (50 DMA > 200 DMA) — suitable to trail beyond 3-4 months for compounding.")
        }
        if (notes.isEmpty()) {
            notes.add("Monitor breakout above 20-day high (₹${fmt(high20)}) with volume confirmation before scaling in.")
        }

        return Under50StockOpportunity(
            yahooSymbol = yahooSymbol,
            symbol = symbol,
            displayName = longTerm.displayName,
            sectorOrTag = sectorOrTag,
            lastPrice = roundTick(cmp),
            dayChangePercent = longTerm.dayChangePercent,
            threeMonthReturnPercent = threeMonthPct,
            oneYearReturnPercent = longTerm.oneYearReturnPercent,
            twoYearCagrPercent = longTerm.twoYearCagrPercent,
            boomScore3To4M = boomScore,
            longTermHoldScore = longHoldScore,
            combinedScore = combinedScore,
            stage = stage,
            riskLevel = riskLevel,
            volumeSurgeRatio = volSurge,
            baseTightnessPercent = baseTightnessPct,
            buyZoneLow = min(buyZoneLow, buyZoneHigh),
            buyZoneHigh = max(buyZoneLow, buyZoneHigh),
            target3To4Month = target3To4M,
            upside3To4MonthPercent = upside3To4MPct,
            targetLongTerm = targetLongTerm,
            upsideLongTermPercent = upsideLongPct,
            stopLoss = stopLoss,
            downsideRiskPercent = downsideRiskPct,
            catalystNotes = notes.take(3),
            longTermAnalysis = longTerm
        )
    }

    private fun computeVolumeExpansion(candles: List<DailyCandle>): Double {
        val vols = candles.map { it.volume }.filter { it > 0L }
        if (vols.size < 20) return 1.0
        val recent15 = vols.takeLast(15).average()
        val prior45 = vols.dropLast(15).takeLast(45).average()
        return if (prior45 > 0.0) (recent15 / prior45).coerceIn(0.25, 6.0) else 1.0
    }

    private fun roundTick(v: Double): Double = round(v * 20.0) / 20.0

    private fun fmt(v: Double): String = String.format(Locale.US, "%.1f", v)
}
