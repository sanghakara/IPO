package com.example.domain

import com.example.model.IndicatorBias
import com.example.model.IntradayAssetAnalysis
import com.example.model.IntradayCandle
import com.example.model.IntradayIndicatorVote
import com.example.model.IntradaySignal
import com.example.model.NewsSentiment
import com.example.model.PivotLevels
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Quantitative intraday technical engine computing VWAP, EMA(9/21), Supertrend(10,3),
 * MACD(12,26,9), Bollinger Bands(20,2), RSI(14), ATR(14), Classic Pivot Points,
 * volume spike ratios, and actionable Buy/Sell Entry, Target & Stop-Loss levels
 * from real 5-minute OHLCV candles.
 */
object IntradayTechnicalEngine {

    fun analyzeAsset(
        symbol: String,
        displayName: String,
        sectorOrTag: String,
        isIndex: Boolean,
        lastPrice: Double,
        previousClose: Double,
        candles: List<IntradayCandle>,
        marketStateLabel: String = "LIVE",
        yahooSymbol: String = "",
        currencySymbol: String = "₹"
    ): IntradayAssetAnalysis {
        val validCandles = candles.filter { it.close > 0.0 && it.high > 0.0 && it.low > 0.0 }
        val closes = validCandles.map { it.close }.ifEmpty { listOf(lastPrice) }

        val safePrice = if (lastPrice > 0.0) lastPrice else closes.last()
        val safePrevClose = if (previousClose > 0.0) previousClose else safePrice
        val changePts = safePrice - safePrevClose
        val changePct = if (safePrevClose > 0.0) (changePts / safePrevClose) * 100.0 else 0.0

        val dayHigh = validCandles.maxOfOrNull { it.high } ?: max(safePrice, safePrevClose)
        val dayLow = validCandles.minOfOrNull { it.low } ?: min(safePrice, safePrevClose)

        val vwap = computeVwap(validCandles, fallback = (dayHigh + dayLow + safePrice) / 3.0)
        val ema9 = computeEma(closes, period = 9)
        val ema21 = computeEma(closes, period = 21)
        val rsi14 = computeRsi(closes, period = 14)
        val atr14 = computeAtr(validCandles, period = 14, fallbackPrice = safePrice)
        val volSpike = computeVolumeSpike(validCandles)
        val (supertrendLevel, supertrendBullish) = computeSupertrend(validCandles, atr14, safePrice)
        val (_, _, macdHist) = computeMacd(closes)
        val (bbUpper, bbMid, bbLower) = computeBollingerBands(closes, period = 20, mult = 2.0)

        // Classic floor pivots derived from session High/Low/Close
        val pivot = (dayHigh + dayLow + safePrice) / 3.0
        val r1 = (2.0 * pivot) - dayLow
        val s1 = (2.0 * pivot) - dayHigh
        val r2 = pivot + (dayHigh - dayLow)
        val s2 = pivot - (dayHigh - dayLow)
        val pivots = PivotLevels(
            pivot = roundTick(pivot),
            r1 = roundTick(r1),
            r2 = roundTick(r2),
            s1 = roundTick(s1),
            s2 = roundTick(s2)
        )

        // 6-Indicator Intraday Signal Matrix
        val vwapBias = when {
            safePrice > vwap * 1.0008 -> IndicatorBias.BULLISH
            safePrice < vwap * 0.9992 -> IndicatorBias.BEARISH
            else -> IndicatorBias.NEUTRAL
        }
        val emaBias = when {
            ema9 > ema21 * 1.0005 -> IndicatorBias.BULLISH
            ema9 < ema21 * 0.9995 -> IndicatorBias.BEARISH
            else -> IndicatorBias.NEUTRAL
        }
        val stBias = if (supertrendBullish) IndicatorBias.BULLISH else IndicatorBias.BEARISH
        val macdBias = when {
            macdHist > safePrice * 0.00015 -> IndicatorBias.BULLISH
            macdHist < -safePrice * 0.00015 -> IndicatorBias.BEARISH
            else -> IndicatorBias.NEUTRAL
        }
        val rsiBias = when {
            rsi14 >= 55.0 -> IndicatorBias.BULLISH
            rsi14 <= 45.0 -> IndicatorBias.BEARISH
            else -> IndicatorBias.NEUTRAL
        }
        val bbWidth = (bbUpper - bbLower).takeIf { it > 0.0001 } ?: 1.0
        val bbPct = ((safePrice - bbLower) / bbWidth).coerceIn(0.0, 1.0)
        val bbBias = when {
            safePrice > bbMid && bbPct >= 0.60 -> IndicatorBias.BULLISH
            safePrice < bbMid && bbPct <= 0.40 -> IndicatorBias.BEARISH
            else -> IndicatorBias.NEUTRAL
        }

        val indicatorVotes = listOf(
            IntradayIndicatorVote(
                name = "Supertrend",
                valueLabel = if (supertrendBullish) "Buy > ${formatPlain(supertrendLevel)}" else "Sell < ${formatPlain(supertrendLevel)}",
                bias = stBias
            ),
            IntradayIndicatorVote(
                name = "VWAP",
                valueLabel = if (safePrice >= vwap) "Above ${formatPlain(vwap)}" else "Below ${formatPlain(vwap)}",
                bias = vwapBias
            ),
            IntradayIndicatorVote(
                name = "EMA 9/21",
                valueLabel = if (ema9 >= ema21) "Bullish Cross" else "Bearish Cross",
                bias = emaBias
            ),
            IntradayIndicatorVote(
                name = "MACD",
                valueLabel = if (macdHist >= 0.0) "+${formatTwoDec(macdHist)}" else formatTwoDec(macdHist),
                bias = macdBias
            ),
            IntradayIndicatorVote(
                name = "RSI (14)",
                valueLabel = formatOneDec(rsi14),
                bias = rsiBias
            ),
            IntradayIndicatorVote(
                name = "Bollinger",
                valueLabel = "${(bbPct * 100.0).roundToInt()}% Band",
                bias = bbBias
            )
        )

        val bullishCount = indicatorVotes.count { it.bias == IndicatorBias.BULLISH }
        val bearishCount = indicatorVotes.count { it.bias == IndicatorBias.BEARISH }

        // Multi-factor intraday scoring (-100 to +100)
        var score = 0
        val reasons = mutableListOf<String>()

        if (vwapBias == IndicatorBias.BULLISH) {
            score += 22
            reasons.add("Trading above session VWAP (${formatPlain(vwap)}), showing intraday buyer control.")
        } else if (vwapBias == IndicatorBias.BEARISH) {
            score -= 22
            reasons.add("Trading below session VWAP (${formatPlain(vwap)}), indicating overhead selling pressure.")
        } else {
            reasons.add("Hovering near session VWAP (${formatPlain(vwap)}); wait for decisive breakout.")
        }

        if (emaBias == IndicatorBias.BULLISH) {
            score += 20
            reasons.add("Bullish EMA 9 (${formatPlain(ema9)}) > EMA 21 (${formatPlain(ema21)}) short-term trend alignment.")
        } else if (emaBias == IndicatorBias.BEARISH) {
            score -= 20
            reasons.add("Bearish EMA 9 (${formatPlain(ema9)}) < EMA 21 (${formatPlain(ema21)}) downward momentum.")
        }

        if (supertrendBullish) {
            score += 14
            reasons.add("Supertrend(10,3) is BULLISH with dynamic trailing support at ${formatPlain(supertrendLevel)}.")
        } else {
            score -= 14
            reasons.add("Supertrend(10,3) is BEARISH with overhead resistance at ${formatPlain(supertrendLevel)}.")
        }

        if (macdBias == IndicatorBias.BULLISH) score += 8
        else if (macdBias == IndicatorBias.BEARISH) score -= 8

        when {
            rsi14 in 56.0..72.0 -> {
                score += 18
                reasons.add("Healthy bullish momentum with 5m RSI(14) at ${formatOneDec(rsi14)}.")
            }
            rsi14 > 72.0 -> {
                score += 8
                reasons.add("Strong upside impulse (RSI ${formatOneDec(rsi14)}) — slightly overbought, prefer buying pullbacks.")
            }
            rsi14 in 28.0..44.0 -> {
                score -= 18
                reasons.add("Bearish intraday momentum with 5m RSI(14) at ${formatOneDec(rsi14)}.")
            }
            rsi14 < 28.0 -> {
                score -= 8
                reasons.add("Oversold RSI (${formatOneDec(rsi14)}) — sharp short-covering bounces possible.")
            }
            else -> {
                reasons.add("Neutral RSI (${formatOneDec(rsi14)}) inside balanced intraday zone.")
            }
        }

        if (changePct >= 1.0) {
            score += 14
        } else if (changePct >= 0.3) {
            score += 8
        } else if (changePct <= -1.0) {
            score -= 14
        } else if (changePct <= -0.3) {
            score -= 8
        }

        if (volSpike >= 1.5) {
            if (score > 0) score += 10 else if (score < 0) score -= 10
            reasons.add("Volume surge detected (${formatOneDec(volSpike)}x session average), confirming institutional participation.")
        }

        // Disciplined intraday filter: require at least 4/6 indicators aligned to avoid whipsaw calls in choppy markets
        val signal = when {
            score >= 52 && bullishCount >= 5 -> IntradaySignal.STRONG_BUY
            score >= 28 && bullishCount >= 4 -> IntradaySignal.BUY
            score <= -52 && bearishCount >= 5 -> IntradaySignal.STRONG_SELL
            score <= -28 && bearishCount >= 4 -> IntradaySignal.SELL
            else -> IntradaySignal.NEUTRAL
        }

        // ATR-calibrated intraday Entry, Target 1, Target 2, and Stop-Loss
        val riskUnit = max(atr14 * 1.15, safePrice * if (isIndex) 0.0022 else 0.0045)
        val entryPrice: Double
        val target1: Double
        val target2: Double
        val stopLoss: Double

        when {
            signal.isBullish -> {
                entryPrice = roundTick(safePrice + riskUnit * 0.15)
                target1 = roundTick(entryPrice + riskUnit * 1.4)
                target2 = roundTick(entryPrice + riskUnit * 2.5)
                stopLoss = roundTick(max(1.0, min(entryPrice - riskUnit * 1.0, vwap - riskUnit * 0.35)))
            }
            signal.isBearish -> {
                entryPrice = roundTick(max(1.0, safePrice - riskUnit * 0.15))
                target1 = roundTick(max(1.0, entryPrice - riskUnit * 1.4))
                target2 = roundTick(max(1.0, entryPrice - riskUnit * 2.5))
                stopLoss = roundTick(max(entryPrice + riskUnit * 1.0, vwap + riskUnit * 0.35))
            }
            else -> {
                // Range-bound breakout levels
                entryPrice = roundTick(max(safePrice, r1))
                target1 = roundTick(entryPrice + riskUnit * 1.3)
                target2 = roundTick(entryPrice + riskUnit * 2.2)
                stopLoss = roundTick(max(1.0, min(s1, safePrice - riskUnit)))
            }
        }

        val reward = abs(target2 - entryPrice)
        val risk = max(0.05, abs(entryPrice - stopLoss))
        val rr = (reward / risk).coerceIn(0.5, 6.0)

        // Hotness score (0..100) for ranking hot intraday movers
        val hotScore = (
            abs(score) * 0.55 +
                min(abs(changePct) * 12.0, 30.0) +
                min(max(0.0, volSpike - 1.0) * 18.0, 20.0)
            ).roundToInt().coerceIn(10, 99)

        // Compact sparkline (up to 28 evenly sampled points)
        val sparkline = downsample(closes, maxPoints = 28)

        return IntradayAssetAnalysis(
            symbol = symbol,
            displayName = displayName,
            sectorOrTag = sectorOrTag,
            isIndex = isIndex,
            lastPrice = roundTick(safePrice),
            previousClose = roundTick(safePrevClose),
            changePoints = roundTick(changePts),
            changePercent = changePct,
            dayHigh = roundTick(dayHigh),
            dayLow = roundTick(dayLow),
            vwap = roundTick(vwap),
            ema9 = roundTick(ema9),
            ema21 = roundTick(ema21),
            rsi14 = rsi14,
            atr14 = roundTick(atr14),
            volumeSpikeRatio = volSpike,
            hotScore = hotScore,
            signal = signal,
            entryPrice = entryPrice,
            target1 = target1,
            target2 = target2,
            stopLoss = stopLoss,
            riskReward = rr,
            pivots = pivots,
            reasons = reasons.take(4),
            sparklinePrices = sparkline,
            marketStateLabel = marketStateLabel,
            yahooSymbol = yahooSymbol,
            currencySymbol = currencySymbol,
            supertrendLevel = roundTick(supertrendLevel),
            supertrendBullish = supertrendBullish,
            macdHistogram = macdHist,
            bollingerUpper = roundTick(bbUpper),
            bollingerLower = roundTick(bbLower),
            bullishIndicatorCount = bullishCount,
            bearishIndicatorCount = bearishCount,
            indicatorVotes = indicatorVotes
        )
    }

    fun classifyNewsSentiment(title: String, summary: String): NewsSentiment {
        val text = "$title $summary".lowercase()
        val bullishKeywords = listOf(
            "rally", "rallies", "surge", "surges", "jumps", "jump", "gains", "gain",
            "breakout", "bullish", "record high", "all-time high", "upbeat", "beats",
            "buy call", "upgrade", "outperform", "soars", "soar", "climbs", "rebounds",
            "strong q", "order win", "bags order", "dividend", "positive"
        )
        val bearishKeywords = listOf(
            "falls", "fall", "slumps", "slump", "plunge", "plunges", "drops", "drop",
            "crash", "bearish", "selloff", "sell-off", "tumbles", "slides", "downgrade",
            "miss", "loss widens", "weak", "pressure", "red", "tanks", "underperform",
            "correction", "decline", "declines", "lowers"
        )
        val bullHits = bullishKeywords.count { text.contains(it) }
        val bearHits = bearishKeywords.count { text.contains(it) }
        return when {
            bullHits > bearHits -> NewsSentiment.BULLISH
            bearHits > bullHits -> NewsSentiment.BEARISH
            else -> NewsSentiment.NEUTRAL
        }
    }

    fun extractNewsTags(title: String, summary: String): List<String> {
        val text = "$title $summary".lowercase()
        val candidates = listOf(
            "NIFTY" to listOf("nifty", "nifty 50", "nifty50"),
            "BANKNIFTY" to listOf("bank nifty", "banknifty", "banking"),
            "SENSEX" to listOf("sensex", "bse"),
            "IT" to listOf("tcs", "infosys", "wipro", "hcl", "it stocks", "tech"),
            "AUTO" to listOf("tata motors", "maruti", "m&m", "bajaj auto", "auto"),
            "PHARMA" to listOf("pharma", "sun pharma", "cipla", "dr reddy"),
            "F&O" to listOf("f&o", "options", "expiry", "futures", "open interest"),
            "RBI" to listOf("rbi", "repo rate", "monetary policy", "inflation"),
            "IPO" to listOf("ipo", "gmp", "listing")
        )
        val matched = candidates.filter { (_, kws) -> kws.any { text.contains(it) } }
            .map { it.first }
            .take(3)
        return matched.ifEmpty { listOf("STOCKS") }
    }

    private fun computeVwap(candles: List<IntradayCandle>, fallback: Double): Double {
        var pvSum = 0.0
        var volSum = 0.0
        for (c in candles) {
            if (c.volume > 0L) {
                val typical = (c.high + c.low + c.close) / 3.0
                pvSum += typical * c.volume
                volSum += c.volume
            }
        }
        return if (volSum > 0.0) pvSum / volSum else fallback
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

    private fun computeRsi(closes: List<Double>, period: Int): Double {
        if (closes.size < 3) return 50.0
        val effectivePeriod = min(period, closes.size - 1)
        var gains = 0.0
        var losses = 0.0
        for (i in 1..effectivePeriod) {
            val diff = closes[i] - closes[i - 1]
            if (diff >= 0) gains += diff else losses -= diff
        }
        var avgGain = gains / effectivePeriod
        var avgLoss = losses / effectivePeriod

        for (i in (effectivePeriod + 1) until closes.size) {
            val diff = closes[i] - closes[i - 1]
            val gain = if (diff > 0) diff else 0.0
            val loss = if (diff < 0) -diff else 0.0
            avgGain = ((avgGain * (effectivePeriod - 1)) + gain) / effectivePeriod
            avgLoss = ((avgLoss * (effectivePeriod - 1)) + loss) / effectivePeriod
        }
        if (avgLoss == 0.0) return if (avgGain > 0.0) 85.0 else 50.0
        val rs = avgGain / avgLoss
        return (100.0 - (100.0 / (1.0 + rs))).coerceIn(5.0, 95.0)
    }

    private fun computeAtr(candles: List<IntradayCandle>, period: Int, fallbackPrice: Double): Double {
        if (candles.size < 2) return fallbackPrice * 0.005
        val trs = mutableListOf<Double>()
        for (i in 1 until candles.size) {
            val cur = candles[i]
            val prevClose = candles[i - 1].close
            val tr = maxOf(
                cur.high - cur.low,
                abs(cur.high - prevClose),
                abs(cur.low - prevClose)
            )
            trs.add(tr)
        }
        val window = trs.takeLast(min(period, trs.size))
        return window.average().coerceAtLeast(fallbackPrice * 0.0015)
    }

    private fun computeVolumeSpike(candles: List<IntradayCandle>): Double {
        val vols = candles.map { it.volume }.filter { it > 0L }
        if (vols.size < 4) return 1.0
        val recentAvg = vols.takeLast(3).average()
        val sessionAvg = vols.dropLast(3).average()
        return if (sessionAvg > 0.0) (recentAvg / sessionAvg).coerceIn(0.2, 8.0) else 1.0
    }

    private fun computeSupertrend(
        candles: List<IntradayCandle>,
        atr: Double,
        fallbackPrice: Double,
        multiplier: Double = 3.0
    ): Pair<Double, Boolean> {
        if (candles.size < 3) {
            return (fallbackPrice - atr * 2.0).coerceAtLeast(1.0) to true
        }
        var finalUpper = 0.0
        var finalLower = 0.0
        var isBullish = true
        var supertrend = fallbackPrice

        for (i in candles.indices) {
            val c = candles[i]
            val hl2 = (c.high + c.low) / 2.0
            val basicUpper = hl2 + multiplier * atr
            val basicLower = hl2 - multiplier * atr

            if (i == 0) {
                finalUpper = basicUpper
                finalLower = basicLower
                isBullish = c.close >= hl2
                supertrend = if (isBullish) finalLower else finalUpper
            } else {
                val prevClose = candles[i - 1].close
                finalUpper = if (basicUpper < finalUpper || prevClose > finalUpper) basicUpper else finalUpper
                finalLower = if (basicLower > finalLower || prevClose < finalLower) basicLower else finalLower

                isBullish = when {
                    isBullish && c.close < finalLower -> false
                    !isBullish && c.close > finalUpper -> true
                    else -> isBullish
                }
                supertrend = if (isBullish) finalLower else finalUpper
            }
        }
        return supertrend.coerceAtLeast(1.0) to isBullish
    }

    private fun computeEmaSeries(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val k = 2.0 / (period + 1.0)
        val out = ArrayList<Double>(values.size)
        var ema = values.first()
        out.add(ema)
        for (i in 1 until values.size) {
            ema = (values[i] - ema) * k + ema
            out.add(ema)
        }
        return out
    }

    private fun computeMacd(closes: List<Double>): Triple<Double, Double, Double> {
        if (closes.size < 12) return Triple(0.0, 0.0, 0.0)
        val ema12 = computeEmaSeries(closes, 12)
        val ema26 = computeEmaSeries(closes, min(26, closes.size))
        val macd = ema12.indices.map { ema12[it] - ema26[it] }
        val signal = computeEmaSeries(macd, 9)
        val m = macd.last()
        val s = signal.last()
        return Triple(m, s, m - s)
    }

    private fun computeBollingerBands(
        closes: List<Double>,
        period: Int = 20,
        mult: Double = 2.0
    ): Triple<Double, Double, Double> {
        if (closes.isEmpty()) return Triple(0.0, 0.0, 0.0)
        val window = closes.takeLast(min(period, closes.size))
        val mean = window.average()
        val variance = window.map { (it - mean) * (it - mean) }.average()
        val std = sqrt(variance.coerceAtLeast(0.0))
        return Triple(mean + mult * std, mean, (mean - mult * std).coerceAtLeast(0.0))
    }

    private fun downsample(values: List<Double>, maxPoints: Int): List<Double> {
        if (values.size <= maxPoints) return values
        val step = (values.size - 1).toDouble() / (maxPoints - 1).toDouble()
        return List(maxPoints) { idx ->
            values[(idx * step).roundToInt().coerceIn(0, values.lastIndex)]
        }
    }

    private fun roundTick(v: Double): Double = round(v * 20.0) / 20.0

    private fun formatPlain(v: Double): String = String.format(java.util.Locale.US, "%.1f", v)

    private fun formatOneDec(v: Double): String = String.format(java.util.Locale.US, "%.1f", v)

    private fun formatTwoDec(v: Double): String = String.format(java.util.Locale.US, "%.2f", v)
}
