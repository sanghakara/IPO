package com.example.domain

import com.example.model.DailyCandle
import com.example.model.IndicatorBias
import com.example.model.LongTermIndicatorCheck
import com.example.model.LongTermStockAnalysis
import com.example.model.LongTermVerdict
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Quantitative 1-2 year long-term stock analysis engine computing:
 * - 50 DMA & 200 DMA (Golden/Death Cross & distance from 200 DMA)
 * - 52-week High/Low range positioning
 * - 1-Year total return & 2-Year CAGR
 * - Daily MACD (12, 26, 9) & RSI (14)
 * - Annualized volatility & peak-to-trough Max Drawdown
 * - 60-session Accumulation/Distribution volume ratio
 * - Actionable 1-2Y Buy Accumulation Zone, 1Y Target, 2Y Target, and Structural Exit/Stop-Loss
 */
object LongTermStockEngine {

    fun analyzeStock(
        yahooSymbol: String,
        symbol: String,
        displayName: String,
        sectorOrTag: String,
        currencySymbol: String = "₹",
        lastPrice: Double,
        previousClose: Double,
        candles: List<DailyCandle>
    ): LongTermStockAnalysis {
        val valid = candles.filter { it.close > 0.0 && it.high > 0.0 && it.low > 0.0 }
        val closes = valid.map { it.close }.ifEmpty { listOf(lastPrice.coerceAtLeast(1.0)) }

        val cmp = if (lastPrice > 0.0) lastPrice else closes.last()
        val prev = if (previousClose > 0.0) previousClose else closes.getOrElse(closes.lastIndex - 1) { cmp }
        val dayChangePct = if (prev > 0.0) ((cmp - prev) / prev) * 100.0 else 0.0

        // Moving averages (full series for chart + latest values)
        val sma50Series = computeRollingSma(closes, 50)
        val sma200Series = computeRollingSma(closes, 200)
        val sma50 = sma50Series.lastOrNull() ?: cmp
        val sma200 = sma200Series.lastOrNull() ?: cmp
        val isGoldenCross = sma50 >= sma200
        val dist200Pct = if (sma200 > 0.0) ((cmp - sma200) / sma200) * 100.0 else 0.0

        // 52-week window (~252 trading days)
        val window52W = valid.takeLast(min(252, valid.size))
        val week52High = max(cmp, window52W.maxOfOrNull { it.high } ?: cmp)
        val week52Low = min(cmp, window52W.minOfOrNull { it.low } ?: cmp)
        val range52W = (week52High - week52Low).takeIf { it > 0.0001 } ?: 1.0
        val pos52W = ((cmp - week52Low) / range52W).coerceIn(0.0, 1.0)
        val discountFromHighPct = if (week52High > 0.0) ((week52High - cmp) / week52High) * 100.0 else 0.0

        // 1-Year return (~252 sessions) and 2-Year CAGR
        val price1YAgo = closes.getOrElse((closes.size - 252).coerceAtLeast(0)) { closes.first() }
        val oneYearReturnPct = if (price1YAgo > 0.0) ((cmp - price1YAgo) / price1YAgo) * 100.0 else 0.0

        val startPrice = closes.first()
        val yearsSpan = (closes.size.toDouble() / 252.0).coerceIn(0.25, 2.5)
        val twoYearCagrPct = if (startPrice > 0.0 && cmp > 0.0) {
            ((cmp / startPrice).pow(1.0 / yearsSpan) - 1.0) * 100.0
        } else {
            0.0
        }

        // Trend structure: compare recent 60d swing high/low vs prior 60d
        val recentSlice = valid.takeLast(min(60, valid.size))
        val priorSlice = valid.dropLast(min(60, valid.size)).takeLast(60)
        val higherHighsHigherLows = if (recentSlice.isNotEmpty() && priorSlice.isNotEmpty()) {
            val recHigh = recentSlice.maxOf { it.high }
            val recLow = recentSlice.minOf { it.low }
            val priHigh = priorSlice.maxOf { it.high }
            val priLow = priorSlice.minOf { it.low }
            recHigh >= priHigh * 0.98 && recLow >= priLow * 0.98
        } else {
            cmp >= sma200
        }

        // Momentum: Daily RSI(14) & MACD(12, 26, 9)
        val rsi14 = computeRsi(closes, 14)
        val (macdLine, macdSignal, macdHist) = computeMacd(closes)

        // Risk metrics: Annualized Volatility & Max Drawdown over available 2Y history
        val annVolatilityPct = computeAnnualizedVolatility(closes)
        val maxDrawdownPct = computeMaxDrawdown(closes)

        // 60-session Volume Accumulation / Distribution Ratio
        val accRatio = computeAccumulationRatio(valid.takeLast(min(60, valid.size)))

        // Weekly-smoothed 5-day closing anchor to eliminate 1-day overnight whipsaw flips
        val smoothedClose5D = closes.takeLast(min(5, closes.size)).average()
        val smoothedDist200Pct = if (sma200 > 0.0) ((smoothedClose5D - sma200) / sma200) * 100.0 else 0.0
        val sma200Prior = sma200Series.getOrElse((sma200Series.size - 21).coerceAtLeast(0)) { sma200 }
        val is200DmaRising = sma200 >= sma200Prior * 0.995

        // Multi-factor 1-2 Year Conviction Scoring (0..100, starting from 50 neutral)
        // Weighted heavily on slow weekly/structural metrics (200 DMA, 50 DMA, 2Y CAGR, 60D Volume)
        // so single-day noise cannot flip a long-term Buy into a Sell overnight.
        var score = 50
        val checks = mutableListOf<LongTermIndicatorCheck>()
        val thesis = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        // 1. Primary Structural Trend (Weekly-Smoothed Price vs 50 & 200 DMA — smooth buffer, no overnight cliff)
        when {
            smoothedClose5D >= sma200 * 0.99 && isGoldenCross && smoothedDist200Pct <= 22.0 -> {
                score += 18
                checks.add(
                    LongTermIndicatorCheck(
                        name = "Weekly 50 / 200 DMA Trend",
                        valueLabel = "Golden Cross",
                        statusNote = "5-day avg is ${formatSignedPct(smoothedDist200Pct)} above 200 DMA (${currencySymbol}${formatNum(sma200)})",
                        bias = IndicatorBias.BULLISH
                    )
                )
                thesis.add("Stable primary uptrend: 50 DMA above 200 DMA with weekly-smoothed price in an actionable zone (${formatSignedPct(smoothedDist200Pct)} vs 200 DMA).")
            }
            smoothedClose5D >= sma200 && isGoldenCross && smoothedDist200Pct > 22.0 -> {
                score += 11
                checks.add(
                    LongTermIndicatorCheck(
                        name = "Weekly 50 / 200 DMA Trend",
                        valueLabel = "Uptrend +${formatOneDec(smoothedDist200Pct)}%",
                        statusNote = "Strong uptrend above 200 DMA — prefer buying on dips",
                        bias = IndicatorBias.BULLISH
                    )
                )
                thesis.add("Strong secular uptrend above 50 & 200 DMA; avoid chasing spikes and buy pullbacks.")
                warnings.add("Stretched ${formatOneDec(smoothedDist200Pct)}% above 200 DMA; stagger entries on dips rather than lump-sum.")
            }
            smoothedDist200Pct in -3.5..2.0 || (smoothedDist200Pct >= -4.5 && is200DmaRising) -> {
                // Calm anti-whipsaw buffer near 200 DMA — never triggers a sudden panic Sell
                score += 3
                checks.add(
                    LongTermIndicatorCheck(
                        name = "Weekly 50 / 200 DMA Trend",
                        valueLabel = "200 DMA Support",
                        statusNote = "Consolidating near 200 DMA (${currencySymbol}${formatNum(sma200)}) — hold / wait for direction",
                        bias = IndicatorBias.NEUTRAL
                    )
                )
                thesis.add("Trading inside the 200 DMA support buffer — normal consolidation, not a structural breakdown.")
            }
            smoothedClose5D < sma200 * 0.965 && !isGoldenCross -> {
                score -= 18
                checks.add(
                    LongTermIndicatorCheck(
                        name = "Weekly 50 / 200 DMA Trend",
                        valueLabel = "Death Cross",
                        statusNote = "Confirmed below both 50 & 200 DMA (${formatSignedPct(smoothedDist200Pct)})",
                        bias = IndicatorBias.BEARISH
                    )
                )
                warnings.add("Confirmed structural downtrend (Death Cross below 200 DMA). Wait for a weekly reclaim above ${currencySymbol}${formatNum(sma50)}.")
            }
            else -> {
                score -= 6
                checks.add(
                    LongTermIndicatorCheck(
                        name = "Weekly 50 / 200 DMA Trend",
                        valueLabel = "Below 200 DMA",
                        statusNote = "${formatSignedPct(smoothedDist200Pct)} vs 200 DMA (${currencySymbol}${formatNum(sma200)})",
                        bias = IndicatorBias.NEUTRAL
                    )
                )
                warnings.add("Soft momentum below 200 DMA; wait for confirmation above ${currencySymbol}${formatNum(sma50)} before adding.")
            }
        }

        // 2. Compounding Power (2Y CAGR & 1Y Return)
        when {
            twoYearCagrPct >= 16.0 && oneYearReturnPct >= 8.0 -> {
                score += 14
                checks.add(
                    LongTermIndicatorCheck(
                        name = "2Y CAGR & 1Y Growth",
                        valueLabel = "${formatSignedPct(twoYearCagrPct)} CAGR",
                        statusNote = "1Y return ${formatSignedPct(oneYearReturnPct)} — consistent compounder",
                        bias = IndicatorBias.BULLISH
                    )
                )
                thesis.add("Proven multi-year compounding at ${formatSignedPct(twoYearCagrPct)} CAGR (${formatSignedPct(oneYearReturnPct)} 1Y).")
            }
            twoYearCagrPct >= 7.0 -> {
                score += 7
                checks.add(
                    LongTermIndicatorCheck(
                        name = "2Y CAGR & 1Y Growth",
                        valueLabel = "${formatSignedPct(twoYearCagrPct)} CAGR",
                        statusNote = "1Y return ${formatSignedPct(oneYearReturnPct)} — steady growth",
                        bias = IndicatorBias.BULLISH
                    )
                )
            }
            twoYearCagrPct <= -8.0 -> {
                score -= 14
                checks.add(
                    LongTermIndicatorCheck(
                        name = "2Y CAGR & 1Y Growth",
                        valueLabel = "${formatSignedPct(twoYearCagrPct)} CAGR",
                        statusNote = "1Y return ${formatSignedPct(oneYearReturnPct)} — prolonged capital erosion",
                        bias = IndicatorBias.BEARISH
                    )
                )
                warnings.add("Negative 2-year CAGR (${formatSignedPct(twoYearCagrPct)}) signals sustained underperformance.")
            }
            else -> {
                checks.add(
                    LongTermIndicatorCheck(
                        name = "2Y CAGR & 1Y Growth",
                        valueLabel = "${formatSignedPct(twoYearCagrPct)} CAGR",
                        statusNote = "1Y return ${formatSignedPct(oneYearReturnPct)} — sideways base",
                        bias = IndicatorBias.NEUTRAL
                    )
                )
            }
        }

        // 3. 52-Week Range & Valuation Pullback Position
        when {
            discountFromHighPct in 4.0..22.0 && smoothedClose5D >= sma200 * 0.97 -> {
                score += 10
                checks.add(
                    LongTermIndicatorCheck(
                        name = "52-Week Range",
                        valueLabel = "-${formatOneDec(discountFromHighPct)}% off High",
                        statusNote = "Healthy pullback in uptrend (52W: ${currencySymbol}${formatNum(week52Low)} – ${currencySymbol}${formatNum(week52High)})",
                        bias = IndicatorBias.BULLISH
                    )
                )
                thesis.add("Trading ${formatOneDec(discountFromHighPct)}% below 52W high while keeping primary uptrend intact.")
            }
            discountFromHighPct < 4.0 -> {
                score += 6
                checks.add(
                    LongTermIndicatorCheck(
                        name = "52-Week Range",
                        valueLabel = "Near 52W High",
                        statusNote = "${formatOneDec(pos52W * 100.0)}% of 52W range — strong leadership",
                        bias = IndicatorBias.BULLISH
                    )
                )
            }
            discountFromHighPct > 35.0 -> {
                score -= 10
                checks.add(
                    LongTermIndicatorCheck(
                        name = "52-Week Range",
                        valueLabel = "-${formatOneDec(discountFromHighPct)}% off High",
                        statusNote = "Deep correction — wait for multi-week base before buying",
                        bias = IndicatorBias.BEARISH
                    )
                )
                warnings.add("Down ${formatOneDec(discountFromHighPct)}% from its 52-week high; heavy overhead supply.")
            }
            else -> {
                checks.add(
                    LongTermIndicatorCheck(
                        name = "52-Week Range",
                        valueLabel = "${formatOneDec(pos52W * 100.0)}% Position",
                        statusNote = "Mid-range between ${currencySymbol}${formatNum(week52Low)} and ${currencySymbol}${formatNum(week52High)}",
                        bias = IndicatorBias.NEUTRAL
                    )
                )
            }
        }

        // 4. Entry Timing Filter (Daily MACD & RSI — intentionally low weight ±4 so 1-day noise NEVER flips a long-term call)
        val macdBullish = macdLine > macdSignal && macdHist >= 0.0
        val macdBearish = macdLine < macdSignal && macdHist < 0.0
        when {
            macdBullish && rsi14 in 40.0..68.0 -> {
                score += 4
                checks.add(
                    LongTermIndicatorCheck(
                        name = "Entry Timing (RSI/MACD)",
                        valueLabel = "RSI ${formatOneDec(rsi14)} · Healthy",
                        statusNote = "Balanced momentum for staggered entry",
                        bias = IndicatorBias.BULLISH
                    )
                )
            }
            rsi14 > 75.0 -> {
                score -= 3
                checks.add(
                    LongTermIndicatorCheck(
                        name = "Entry Timing (RSI/MACD)",
                        valueLabel = "RSI ${formatOneDec(rsi14)} · Stretched",
                        statusNote = "Overbought short-term — wait for minor dip instead of chasing",
                        bias = IndicatorBias.NEUTRAL
                    )
                )
                warnings.add("Short-term RSI (${formatOneDec(rsi14)}) is warm; avoid chasing spikes and buy on dips.")
            }
            macdBearish && rsi14 < 38.0 -> {
                score -= 4
                checks.add(
                    LongTermIndicatorCheck(
                        name = "Entry Timing (RSI/MACD)",
                        valueLabel = "RSI ${formatOneDec(rsi14)} · Soft",
                        statusNote = "Short-term pullback active — wait for green candle stabilization",
                        bias = IndicatorBias.BEARISH
                    )
                )
            }
            else -> {
                checks.add(
                    LongTermIndicatorCheck(
                        name = "Entry Timing (RSI/MACD)",
                        valueLabel = "RSI ${formatOneDec(rsi14)} · Neutral",
                        statusNote = if (macdBullish) "Steady momentum" else "Normal consolidation",
                        bias = IndicatorBias.NEUTRAL
                    )
                )
            }
        }

        // 5. Institutional Volume Flow (60-session Accumulation/Distribution — slow & stable)
        when {
            accRatio >= 1.15 -> {
                score += 9
                checks.add(
                    LongTermIndicatorCheck(
                        name = "60-Day Volume Flow",
                        valueLabel = "${formatTwoDec(accRatio)}x Up-Vol",
                        statusNote = "Stronger institutional buying on up-days over 60 sessions",
                        bias = IndicatorBias.BULLISH
                    )
                )
                thesis.add("60-day institutional accumulation (${formatTwoDec(accRatio)}x up-day vs down-day volume).")
            }
            accRatio <= 0.80 -> {
                score -= 8
                checks.add(
                    LongTermIndicatorCheck(
                        name = "60-Day Volume Flow",
                        valueLabel = "${formatTwoDec(accRatio)}x Selling",
                        statusNote = "Heavier volume on red sessions over past 60 days",
                        bias = IndicatorBias.BEARISH
                    )
                )
                warnings.add("60-day distribution (${formatTwoDec(accRatio)}x ratio) indicates persistent supply.")
            }
            else -> {
                checks.add(
                    LongTermIndicatorCheck(
                        name = "60-Day Volume Flow",
                        valueLabel = "${formatTwoDec(accRatio)}x Balanced",
                        statusNote = "Balanced institutional participation",
                        bias = IndicatorBias.NEUTRAL
                    )
                )
            }
        }

        // 6. Risk & Drawdown Stability
        val riskBias = when {
            maxDrawdownPct <= 22.0 && annVolatilityPct <= 30.0 -> {
                score += 6
                IndicatorBias.BULLISH
            }
            maxDrawdownPct >= 40.0 || annVolatilityPct >= 48.0 -> {
                score -= 6
                warnings.add("High historical drawdown (-${formatOneDec(maxDrawdownPct)}%) — keep position size small.")
                IndicatorBias.BEARISH
            }
            else -> IndicatorBias.NEUTRAL
        }
        checks.add(
            LongTermIndicatorCheck(
                name = "Risk & Drawdown",
                valueLabel = "-${formatOneDec(maxDrawdownPct)}% Max DD",
                statusNote = "Volatility ${formatOneDec(annVolatilityPct)}%/yr${if (higherHighsHigherLows) " · Higher-Lows intact" else ""}",
                bias = riskBias
            )
        )

        if (higherHighsHigherLows) {
            score += 5
        }

        val convictionScore = score.coerceIn(10, 96)

        // Anti-Whipsaw Verdict Rules:
        // - SELL_EXIT / BOOK_PROFIT requires a CONFIRMED structural breakdown below 200 DMA (never triggered by a 1-day dip!)
        // - Wide HOLD_WATCH zone protects investors from flip-flopping calls
        val confirmedDowntrend = smoothedClose5D < sma200 * 0.965 && !isGoldenCross
        val mildStructuralWeakness = smoothedClose5D < sma200 * 0.96 && twoYearCagrPct < 0.0
        val verdict = when {
            convictionScore >= 70 && smoothedClose5D >= sma200 * 0.99 && isGoldenCross && smoothedDist200Pct <= 24.0 && rsi14 <= 74.0 ->
                LongTermVerdict.STRONG_BUY
            convictionScore >= 58 && smoothedClose5D >= sma200 * 0.97 ->
                LongTermVerdict.BUY_ON_DIPS
            confirmedDowntrend && convictionScore < 38 ->
                LongTermVerdict.SELL_EXIT
            (confirmedDowntrend || mildStructuralWeakness) && convictionScore < 46 ->
                LongTermVerdict.BOOK_PROFIT
            else ->
                LongTermVerdict.HOLD_WATCH
        }

        // Compute actionable 1-2 Year Buy Zone, 1Y Target, 2Y Target, and Structural Exit SL
        val volFactor = (annVolatilityPct / 100.0).coerceIn(0.14, 0.45)

        val buyZoneHigh: Double
        val buyZoneLow: Double
        when (verdict) {
            LongTermVerdict.STRONG_BUY -> {
                buyZoneHigh = roundTick(cmp * 1.015)
                buyZoneLow = roundTick(max(week52Low * 1.02, min(cmp * 0.94, sma50 * 0.985)))
            }
            LongTermVerdict.BUY_ON_DIPS -> {
                buyZoneHigh = roundTick(min(cmp * 0.985, max(sma50, cmp * 0.94)))
                buyZoneLow = roundTick(max(week52Low * 1.02, min(buyZoneHigh * 0.94, sma200 * 1.01)))
            }
            else -> {
                // Conservative deep value zone near 200 DMA / structural support
                val supportAnchor = min(sma200, cmp * 0.92)
                buyZoneHigh = roundTick(max(1.0, supportAnchor * 1.01))
                buyZoneLow = roundTick(max(1.0, supportAnchor * 0.93))
            }
        }

        // Projected 1-Year & 2-Year Targets grounded in historical CAGR blended with volatility-adjusted upside
        val baseAnnualGrowth = when (verdict) {
            LongTermVerdict.STRONG_BUY -> (twoYearCagrPct * 0.45 + 16.0).coerceIn(15.0, 34.0)
            LongTermVerdict.BUY_ON_DIPS -> (twoYearCagrPct * 0.40 + 13.0).coerceIn(12.0, 28.0)
            LongTermVerdict.HOLD_WATCH -> (twoYearCagrPct * 0.30 + 9.0).coerceIn(8.0, 18.0)
            LongTermVerdict.BOOK_PROFIT -> (twoYearCagrPct * 0.20 + 6.0).coerceIn(4.0, 12.0)
            LongTermVerdict.SELL_EXIT -> 5.0
        } / 100.0

        val target1Y = roundTick(max(cmp * (1.0 + baseAnnualGrowth), week52High * 1.04))
        val target2Y = roundTick(
            max(
                target1Y * (1.0 + (baseAnnualGrowth * 0.85).coerceAtLeast(0.08)),
                cmp * (1.0 + baseAnnualGrowth).pow(1.92)
            )
        )

        // Structural Long-Term Exit / Stop-Loss below 200 DMA or volatility cushion
        val slAnchor = min(sma200 * 0.94, cmp * (1.0 - max(0.11, volFactor * 0.52)))
        val exitStopLoss = roundTick(max(1.0, min(slAnchor, cmp * 0.89)))

        val expectedUpside1Y = ((target1Y - cmp) / cmp) * 100.0
        val expectedUpside2Y = ((target2Y - cmp) / cmp) * 100.0
        val downsideRisk = ((cmp - exitStopLoss) / cmp) * 100.0
        val riskReward2Y = if (downsideRisk > 0.1) (expectedUpside2Y / downsideRisk).coerceIn(0.4, 8.0) else 2.0

        if (thesis.isEmpty()) {
            thesis.add("Balanced medium-term structure; monitor breakout above ${currencySymbol}${formatNum(max(sma50, week52High * 0.96))} for accelerated upside.")
        }

        // Downsample 2Y chart series to 48 points for crisp Compose Canvas rendering
        val chartCloses = downsample(closes, 48)
        val chartSma50 = downsample(sma50Series, 48)
        val chartSma200 = downsample(sma200Series, 48)

        return LongTermStockAnalysis(
            yahooSymbol = yahooSymbol,
            symbol = symbol,
            displayName = displayName,
            sectorOrTag = sectorOrTag,
            currencySymbol = currencySymbol,
            lastPrice = roundTick(cmp),
            dayChangePercent = dayChangePct,
            oneYearReturnPercent = oneYearReturnPct,
            twoYearCagrPercent = twoYearCagrPct,
            week52High = roundTick(week52High),
            week52Low = roundTick(week52Low),
            positionIn52WeekRange = pos52W,
            discountFrom52WHighPercent = discountFromHighPct,
            sma50 = roundTick(sma50),
            sma200 = roundTick(sma200),
            distanceFrom200DmaPercent = dist200Pct,
            isGoldenCross = isGoldenCross,
            rsi14Daily = rsi14,
            macdLine = macdLine,
            macdSignal = macdSignal,
            macdHistogram = macdHist,
            annualizedVolatilityPercent = annVolatilityPct,
            maxDrawdownPercent = maxDrawdownPct,
            accumulationRatio = accRatio,
            convictionScore = convictionScore,
            verdict = verdict,
            buyZoneLow = min(buyZoneLow, buyZoneHigh),
            buyZoneHigh = max(buyZoneLow, buyZoneHigh),
            target1Year = target1Y,
            target2Year = target2Y,
            exitStopLoss = exitStopLoss,
            riskReward2Y = riskReward2Y,
            expectedUpside1YPercent = expectedUpside1Y,
            expectedUpside2YPercent = expectedUpside2Y,
            downsideRiskPercent = downsideRisk,
            indicatorChecks = checks,
            thesisPoints = thesis.take(3),
            riskWarnings = warnings.take(3),
            chartCloses = chartCloses,
            chartSma50 = chartSma50,
            chartSma200 = chartSma200
        )
    }

    private fun computeRollingSma(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val result = ArrayList<Double>(values.size)
        var runningSum = 0.0
        for (i in values.indices) {
            runningSum += values[i]
            if (i >= period) {
                runningSum -= values[i - period]
                result.add(runningSum / period)
            } else {
                result.add(runningSum / (i + 1))
            }
        }
        return result
    }

    private fun computeEmaSeries(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val k = 2.0 / (period + 1.0)
        val result = ArrayList<Double>(values.size)
        var ema = values.first()
        result.add(ema)
        for (i in 1 until values.size) {
            ema = (values[i] - ema) * k + ema
            result.add(ema)
        }
        return result
    }

    private fun computeMacd(closes: List<Double>): Triple<Double, Double, Double> {
        if (closes.size < 26) return Triple(0.0, 0.0, 0.0)
        val ema12 = computeEmaSeries(closes, 12)
        val ema26 = computeEmaSeries(closes, 26)
        val macdSeries = ema12.indices.map { ema12[it] - ema26[it] }
        val signalSeries = computeEmaSeries(macdSeries, 9)
        val macd = macdSeries.last()
        val signal = signalSeries.last()
        return Triple(macd, signal, macd - signal)
    }

    private fun computeRsi(closes: List<Double>, period: Int): Double {
        if (closes.size < 3) return 50.0
        val eff = min(period, closes.size - 1)
        var gains = 0.0
        var losses = 0.0
        for (i in 1..eff) {
            val diff = closes[i] - closes[i - 1]
            if (diff >= 0.0) gains += diff else losses -= diff
        }
        var avgGain = gains / eff
        var avgLoss = losses / eff
        for (i in (eff + 1) until closes.size) {
            val diff = closes[i] - closes[i - 1]
            val gain = if (diff > 0.0) diff else 0.0
            val loss = if (diff < 0.0) -diff else 0.0
            avgGain = ((avgGain * (eff - 1)) + gain) / eff
            avgLoss = ((avgLoss * (eff - 1)) + loss) / eff
        }
        if (avgLoss == 0.0) return if (avgGain > 0.0) 85.0 else 50.0
        val rs = avgGain / avgLoss
        return (100.0 - (100.0 / (1.0 + rs))).coerceIn(5.0, 95.0)
    }

    private fun computeAnnualizedVolatility(closes: List<Double>): Double {
        if (closes.size < 10) return 22.0
        val returns = mutableListOf<Double>()
        for (i in 1 until closes.size) {
            val prev = closes[i - 1]
            if (prev > 0.0) {
                returns.add((closes[i] - prev) / prev)
            }
        }
        if (returns.size < 5) return 22.0
        val mean = returns.average()
        val variance = returns.map { (it - mean) * (it - mean) }.average()
        val dailyStd = sqrt(variance.coerceAtLeast(0.0))
        return (dailyStd * sqrt(252.0) * 100.0).coerceIn(6.0, 95.0)
    }

    private fun computeMaxDrawdown(closes: List<Double>): Double {
        if (closes.size < 2) return 0.0
        var peak = closes.first()
        var maxDd = 0.0
        for (c in closes) {
            if (c > peak) peak = c
            if (peak > 0.0) {
                val dd = ((peak - c) / peak) * 100.0
                if (dd > maxDd) maxDd = dd
            }
        }
        return maxDd.coerceIn(0.0, 95.0)
    }

    private fun computeAccumulationRatio(candles: List<DailyCandle>): Double {
        if (candles.size < 5) return 1.0
        var upVol = 0.0
        var downVol = 0.0
        for (i in 1 until candles.size) {
            val vol = candles[i].volume.toDouble()
            if (vol <= 0.0) continue
            if (candles[i].close >= candles[i - 1].close) {
                upVol += vol
            } else {
                downVol += vol
            }
        }
        if (upVol == 0.0 && downVol == 0.0) return 1.0
        if (downVol == 0.0) return 2.5
        return (upVol / downVol).coerceIn(0.3, 3.5)
    }

    private fun downsample(values: List<Double>, maxPoints: Int): List<Double> {
        if (values.size <= maxPoints) return values
        val step = (values.size - 1).toDouble() / (maxPoints - 1).toDouble()
        return List(maxPoints) { idx ->
            values[(idx * step).roundToInt().coerceIn(0, values.lastIndex)]
        }
    }

    private fun roundTick(v: Double): Double = round(v * 20.0) / 20.0

    private fun formatNum(v: Double): String = String.format(Locale.US, "%,.1f", v)

    private fun formatOneDec(v: Double): String = String.format(Locale.US, "%.1f", v)

    private fun formatTwoDec(v: Double): String = String.format(Locale.US, "%.2f", v)

    private fun formatSignedPct(v: Double): String {
        val sign = if (v > 0.0) "+" else ""
        return String.format(Locale.US, "%s%.1f%%", sign, v)
    }
}
