package com.example.domain

import com.example.model.DailyCandle
import com.example.model.PennyBoomSignal
import com.example.model.PennyLiquidityTier
import com.example.model.PennyStockOpportunity
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * Quantitative penny-stock breakout scanner scoring sub-₹30 Indian equities across:
 * 1) Near-Term Spike (5-15 Days): 3-day volume blast vs 30-day baseline, EMA 5/13 crossover,
 *    10-day range breakout momentum, MACD histogram acceleration, and RSI momentum zone.
 * 2) Multi-Month Boom (1-3 Months): 20/50 DMA alignment, base consolidation, institutional
 *    volume accumulation, and rebound cushion off 52-week lows.
 * Also computes daily rupee turnover liquidity tier and tight capital-protection Stop-Loss.
 */
object PennyStockBoomEngine {

    fun analyzePennyStock(
        yahooSymbol: String,
        symbol: String,
        displayName: String,
        sectorOrTag: String,
        lastPrice: Double,
        previousClose: Double,
        candles: List<DailyCandle>
    ): PennyStockOpportunity {
        val valid = candles.filter { it.close > 0.0 && it.high > 0.0 && it.low > 0.0 }
        val closes = valid.map { it.close }.ifEmpty { listOf(lastPrice.coerceAtLeast(0.5)) }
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

        val ema5 = computeEma(closes, 5)
        val ema13 = computeEma(closes, 13)
        val sma20 = closes.takeLast(min(20, closes.size)).average()
        val sma50 = longTerm.sma50

        val price5DAgo = closes.getOrElse((closes.size - 6).coerceAtLeast(0)) { closes.first() }
        val price1MAgo = closes.getOrElse((closes.size - 22).coerceAtLeast(0)) { closes.first() }
        val fiveDayReturnPct = if (price5DAgo > 0.0) ((cmp - price5DAgo) / price5DAgo) * 100.0 else 0.0
        val oneMonthReturnPct = if (price1MAgo > 0.0) ((cmp - price1MAgo) / price1MAgo) * 100.0 else 0.0

        val recent10 = valid.takeLast(min(10, valid.size))
        val high10 = recent10.maxOfOrNull { it.high } ?: cmp
        val low10 = recent10.minOfOrNull { it.low } ?: cmp

        val recent20 = valid.takeLast(min(20, valid.size))
        val high20 = recent20.maxOfOrNull { it.high } ?: cmp
        val low20 = recent20.minOfOrNull { it.low } ?: cmp
        val range20Pct = if (low20 > 0.0) ((high20 - low20) / low20) * 100.0 else 18.0

        // 3-Day Volume Blast Ratio & Average Daily Turnover (₹ Crore)
        val volBlast3D = computeVolumeBlast3D(valid)
        val avgDailyTurnoverCr = computeAverageTurnoverCr(valid.takeLast(min(20, valid.size)))
        val liquidityTier = when {
            avgDailyTurnoverCr >= 10.0 -> PennyLiquidityTier.HIGH
            avgDailyTurnoverCr >= 1.5 -> PennyLiquidityTier.MODERATE
            else -> PennyLiquidityTier.THIN
        }

        val rsi = longTerm.rsi14Daily
        val macdPositive = longTerm.macdLine > longTerm.macdSignal && longTerm.macdHistogram >= 0.0
        val notes = mutableListOf<String>()

        // --- 1. Near-Term 5-15 Days Spike Score (0..100) ---
        var daysScore = 44

        // Short-term EMA 5 / 13 crossover
        if (ema5 > ema13 * 1.005 && cmp >= ema5 * 0.99) {
            daysScore += 16
            notes.add("Short-term EMA 5 (₹${fmt(ema5)}) > EMA 13 (₹${fmt(ema13)}) — active 5-15 day momentum breakout.")
        } else if (cmp >= ema13 * 0.98) {
            daysScore += 6
        } else {
            daysScore -= 14
        }

        // 3-Day Volume Blast (strongest penny breakout catalyst)
        when {
            volBlast3D >= 2.0 -> {
                daysScore += 20
                notes.add("Heavy ${String.format(Locale.US, "%.1fx", volBlast3D)} 3-day volume blast vs 30-day average signals strong short-term demand.")
            }
            volBlast3D >= 1.35 -> {
                daysScore += 12
                notes.add("Rising volume (${String.format(Locale.US, "%.1fx", volBlast3D)} 30-day average) building ahead of breakout.")
            }
            volBlast3D <= 0.65 -> {
                daysScore -= 8
            }
        }

        // Near 10-day breakout resistance
        if (cmp >= high10 * 0.97 && fiveDayReturnPct in 1.5..18.0) {
            daysScore += 12
        } else if (fiveDayReturnPct > 28.0) {
            daysScore -= 8 // chasing vertical spike is risky
            notes.add("Up +${fmt(fiveDayReturnPct)}% in 5 sessions — elevated pullback/circuit risk, avoid chasing.")
        } else if (fiveDayReturnPct < -10.0) {
            daysScore -= 10
        }

        // RSI & MACD short-term impulse
        when {
            macdPositive && rsi in 50.0..72.0 -> daysScore += 12
            rsi > 78.0 -> daysScore -= 8
            !macdPositive && rsi < 42.0 -> daysScore -= 10
        }

        val clampedDaysScore = daysScore.coerceIn(10, 96)

        // --- 2. Multi-Month 1-3 Months Boom Score (0..100) ---
        var monthsScore = 44

        when {
            cmp > sma20 && sma20 >= sma50 * 0.98 -> {
                monthsScore += 16
                notes.add("Trading above 20 DMA (₹${fmt(sma20)}) & 50 DMA (₹${fmt(sma50)}) — multi-month uptrend structure.")
            }
            cmp >= sma50 * 0.95 -> {
                monthsScore += 7
            }
            else -> {
                monthsScore -= 14
            }
        }

        if (range20Pct <= 18.0 && cmp >= sma20 * 0.97) {
            monthsScore += 12
            notes.add("Tight ${fmt(range20Pct)}% 20-day consolidation base — coiled for multi-month expansion.")
        } else if (range20Pct >= 42.0) {
            monthsScore -= 6
        }

        if (longTerm.accumulationRatio >= 1.15) {
            monthsScore += 12
        } else if (longTerm.accumulationRatio <= 0.80) {
            monthsScore -= 10
        }

        if (oneMonthReturnPct in 4.0..30.0) {
            monthsScore += 10
        } else if (oneMonthReturnPct < -15.0) {
            monthsScore -= 10
        }

        if (longTerm.isGoldenCross) {
            monthsScore += 8
        }

        // Penalize extreme illiquidity slightly on multi-month reliability
        if (liquidityTier == PennyLiquidityTier.THIN) {
            monthsScore -= 6
        }

        val clampedMonthsScore = monthsScore.coerceIn(10, 96)
        val overallScore = ((clampedDaysScore * 0.52) + (clampedMonthsScore * 0.48))
            .roundToInt()
            .coerceIn(10, 96)

        val signal = when {
            rsi > 77.0 || fiveDayReturnPct > 28.0 -> PennyBoomSignal.OVERHEATED_WAIT
            clampedDaysScore >= 72 && volBlast3D >= 1.3 -> PennyBoomSignal.IMMINENT_BREAKOUT
            clampedMonthsScore >= 64 && clampedDaysScore >= 52 -> PennyBoomSignal.SWING_ACCUMULATE
            volBlast3D >= 1.45 && overallScore >= 52 -> PennyBoomSignal.VOLUME_WATCH
            overallScore >= 56 -> PennyBoomSignal.SWING_ACCUMULATE
            else -> PennyBoomSignal.HIGH_RISK_AVOID
        }

        // Actionable Buy Zone, 5-15 Days Target, 1-3 Months Target, and Strict Stop-Loss
        val daysBoost = when (signal) {
            PennyBoomSignal.IMMINENT_BREAKOUT -> (10.0 + (clampedDaysScore - 70) * 0.45).coerceIn(10.0, 22.0)
            PennyBoomSignal.SWING_ACCUMULATE -> 10.0
            PennyBoomSignal.VOLUME_WATCH -> 9.0
            PennyBoomSignal.OVERHEATED_WAIT -> 6.0
            PennyBoomSignal.HIGH_RISK_AVOID -> 4.0
        } / 100.0

        val monthsBoost = when (signal) {
            PennyBoomSignal.IMMINENT_BREAKOUT -> (24.0 + (clampedMonthsScore - 55) * 0.6).coerceIn(22.0, 48.0)
            PennyBoomSignal.SWING_ACCUMULATE -> (20.0 + (clampedMonthsScore - 55) * 0.55).coerceIn(20.0, 42.0)
            PennyBoomSignal.VOLUME_WATCH -> 18.0
            PennyBoomSignal.OVERHEATED_WAIT -> 14.0
            PennyBoomSignal.HIGH_RISK_AVOID -> 8.0
        } / 100.0

        val targetDays = roundPennyTick(max(cmp * (1.0 + daysBoost), high10 * 1.05))
        val targetMonths = roundPennyTick(max(targetDays * 1.12, cmp * (1.0 + monthsBoost)))

        val buyZoneHigh = roundPennyTick(
            if (signal == PennyBoomSignal.OVERHEATED_WAIT) min(cmp * 0.94, ema13 * 1.02) else cmp * 1.015
        )
        val buyZoneLow = roundPennyTick(max(0.20, min(buyZoneHigh * 0.93, max(low10 * 0.98, sma20 * 0.96))))
        val strictSl = roundPennyTick(max(0.15, min(low10 * 0.94, cmp * 0.88)))

        val upsideDaysPct = ((targetDays - cmp) / cmp) * 100.0
        val upsideMonthsPct = ((targetMonths - cmp) / cmp) * 100.0
        val riskPct = ((cmp - strictSl) / cmp) * 100.0

        if (notes.isEmpty()) {
            notes.add("Watch for a decisive daily close above ₹${fmt(high10)} with >1.5x volume before taking a small speculative position.")
        }

        return PennyStockOpportunity(
            yahooSymbol = yahooSymbol,
            symbol = symbol,
            displayName = longTerm.displayName,
            sectorOrTag = sectorOrTag,
            lastPrice = roundPennyTick(cmp),
            dayChangePercent = longTerm.dayChangePercent,
            fiveDayReturnPercent = fiveDayReturnPct,
            oneMonthReturnPercent = oneMonthReturnPct,
            daysBoomScore = clampedDaysScore,
            monthsBoomScore = clampedMonthsScore,
            overallScore = overallScore,
            signal = signal,
            liquidityTier = liquidityTier,
            volumeBlastRatio3D = volBlast3D,
            avgDailyTurnoverCr = avgDailyTurnoverCr,
            buyZoneLow = min(buyZoneLow, buyZoneHigh),
            buyZoneHigh = max(buyZoneLow, buyZoneHigh),
            targetDays = targetDays,
            upsideDaysPercent = upsideDaysPct,
            targetMonths = targetMonths,
            upsideMonthsPercent = upsideMonthsPct,
            strictStopLoss = strictSl,
            downsideRiskPercent = riskPct,
            triggerNotes = notes.take(3),
            longTermAnalysis = longTerm
        )
    }

    private fun computeEma(values: List<Double>, period: Int): Double {
        if (values.isEmpty()) return 0.0
        if (values.size == 1) return values.first()
        val k = 2.0 / (period + 1.0)
        var ema = values.take(min(period, values.size)).average()
        for (i in min(period, values.size) until values.size) {
            ema = (values[i] - ema) * k + ema
        }
        return ema
    }

    private fun computeVolumeBlast3D(candles: List<DailyCandle>): Double {
        val vols = candles.map { it.volume }.filter { it > 0L }
        if (vols.size < 8) return 1.0
        val recent3 = vols.takeLast(3).average()
        val prior30 = vols.dropLast(3).takeLast(30).average()
        return if (prior30 > 0.0) (recent3 / prior30).coerceIn(0.2, 8.0) else 1.0
    }

    private fun computeAverageTurnoverCr(candles: List<DailyCandle>): Double {
        if (candles.isEmpty()) return 0.0
        val dailyRupees = candles.map { it.close * it.volume.toDouble() }.filter { it > 0.0 }
        if (dailyRupees.isEmpty()) return 0.0
        return dailyRupees.average() / 10_000_000.0 // 1 Crore = 1e7
    }

    private fun roundPennyTick(v: Double): Double = round(v * 20.0) / 20.0

    private fun fmt(v: Double): String = String.format(Locale.US, "%.2f", v)
}
