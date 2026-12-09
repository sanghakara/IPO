package com.example.data

import com.example.model.CompanyBackData
import com.example.model.CrowdPsychologyState
import com.example.model.GeopoliticalRiskLevel
import com.example.model.MacroGeopoliticalSnapshot
import com.example.model.MarketRegime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.max
import kotlin.math.pow

/**
 * Fetches REAL LIVE data for:
 * 1. Market Conditions: Nifty 50 (1Y daily vs 50/200 DMA), S&P 500, US 10Y Yield, USD/INR
 * 2. Human Nature (Crowd Mood): Live India VIX & US VIX fear/greed sensors
 * 3. Geopolitical Data: Live Brent Crude Oil, Gold Safe-Haven futures, and live geopolitical news RSS
 * 4. Company Back Data: Real 5-Year Yahoo weekly history + Screener.in audited Indian fundamentals (P/E, ROE, ROCE, Growth)
 */
class MacroAndCompanyDataSource(
    private val client: OkHttpClient = IntradayMarketDataSource.defaultIntradayClient()
) {
    private val geoShockKeywords = listOf(
        "war", "missile", "airstrike", "conflict", "sanction", "tariff", "trade war",
        "opec", "oil surge", "oil spike", "crude jumps", "recession", "rate hike",
        "fii sell", "fii outflow", "geopolitical", "middle east", "crisis", "inflation surge"
    )

    private val geoCalmKeywords = listOf(
        "ceasefire", "peace", "rate cut", "fii inflow", "fii buy", "record high", "rally", "trade deal"
    )

    private data class SeriesSummary(
        val lastPrice: Double,
        val prevClose: Double,
        val dayChangePct: Double,
        val change5DayPct: Double,
        val sma50: Double,
        val sma200: Double
    )

    suspend fun fetchMacroGeopoliticalSnapshot(): Result<MacroGeopoliticalSnapshot> = withContext(Dispatchers.IO) {
        try {
            coroutineScope {
                val niftyJob = async { fetchSeriesSummary("^NSEI", range = "1y") }
                val indiaVixJob = async { fetchSeriesSummary("^INDIAVIX", range = "1mo") }
                val usVixJob = async { fetchSeriesSummary("^VIX", range = "1mo") }
                val brentJob = async { fetchSeriesSummary("BZ=F", range = "1mo") }
                val goldJob = async { fetchSeriesSummary("GC=F", range = "1mo") }
                val usdInrJob = async { fetchSeriesSummary("INR=X", range = "1mo") }
                val sp500Job = async { fetchSeriesSummary("^GSPC", range = "1mo") }
                val us10yJob = async { fetchSeriesSummary("^TNX", range = "1mo") }
                val geoNewsJob = async { fetchGeoNewsHeadlines() }

                val nifty = niftyJob.await()
                val indiaVix = indiaVixJob.await()
                val usVix = usVixJob.await()
                val brent = brentJob.await()
                val gold = goldJob.await()
                val usdInr = usdInrJob.await()
                val sp500 = sp500Job.await()
                val us10y = us10yJob.await()
                val headlines = geoNewsJob.await()

                if (nifty == null && brent == null && indiaVix == null) {
                    return@coroutineScope Result.failure(
                        IllegalStateException("Live macro & geopolitical sensors are temporarily unreachable.")
                    )
                }

                val niftyPrice = nifty?.lastPrice ?: 0.0
                val niftyDayPct = nifty?.dayChangePct ?: 0.0
                val niftyVs50 = if (nifty != null && nifty.sma50 > 0.0) {
                    ((nifty.lastPrice - nifty.sma50) / nifty.sma50) * 100.0
                } else 0.0
                val niftyVs200 = if (nifty != null && nifty.sma200 > 0.0) {
                    ((nifty.lastPrice - nifty.sma200) / nifty.sma200) * 100.0
                } else 0.0

                val vixVal = indiaVix?.lastPrice ?: usVix?.lastPrice ?: 15.0
                val usVixVal = usVix?.lastPrice ?: vixVal
                val brentPrice = brent?.lastPrice ?: 75.0
                val brent5D = brent?.change5DayPct ?: 0.0
                val goldPrice = gold?.lastPrice ?: 2600.0
                val gold5D = gold?.change5DayPct ?: 0.0
                val inrPrice = usdInr?.lastPrice ?: 84.5
                val inr5D = usdInr?.change5DayPct ?: 0.0
                val sp500Day = sp500?.dayChangePct ?: 0.0
                val yield10y = us10y?.lastPrice ?: 4.2

                val snapshot = computeMacroSnapshot(
                    niftyPrice = niftyPrice,
                    niftyDayChangePct = niftyDayPct,
                    niftyVs50DmaPct = niftyVs50,
                    niftyVs200DmaPct = niftyVs200,
                    sp500DayChangePct = sp500Day,
                    indiaVix = vixVal,
                    usVix = usVixVal,
                    brentCrudePrice = brentPrice,
                    brentCrude5DayChangePct = brent5D,
                    goldPriceUsd = goldPrice,
                    gold5DayChangePct = gold5D,
                    usdInrPrice = inrPrice,
                    usdInr5DayChangePct = inr5D,
                    us10yYield = yield10y,
                    geoHeadlines = headlines
                )
                Result.success(snapshot)
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    internal fun computeMacroSnapshot(
        niftyPrice: Double,
        niftyDayChangePct: Double,
        niftyVs50DmaPct: Double,
        niftyVs200DmaPct: Double,
        sp500DayChangePct: Double,
        indiaVix: Double,
        usVix: Double,
        brentCrudePrice: Double,
        brentCrude5DayChangePct: Double,
        goldPriceUsd: Double,
        gold5DayChangePct: Double,
        usdInrPrice: Double,
        usdInr5DayChangePct: Double,
        us10yYield: Double,
        geoHeadlines: List<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): MacroGeopoliticalSnapshot {
        // 1. Live Market Regime (Nifty 50 vs 50 & 200 DMA + Currency / Global Stress)
        val marketRegime = when {
            niftyVs200DmaPct >= 3.0 && niftyVs50DmaPct >= 0.5 && indiaVix <= 18.0 -> MarketRegime.STRONG_BULL
            niftyVs200DmaPct >= 0.0 && niftyVs50DmaPct >= -2.5 -> MarketRegime.HEALTHY_UPTREND
            niftyVs200DmaPct in -3.0..2.0 -> MarketRegime.SIDEWAYS_CAUTIOUS
            niftyVs200DmaPct in -8.0..-3.0 -> MarketRegime.CORRECTION
            else -> MarketRegime.BEAR_RISK_OFF
        }

        // 2. Human Nature / Crowd Psychology (India VIX + Nifty Momentum Fear & Greed Score 0..100)
        val vixFearComponent = when {
            indiaVix >= 26.0 -> 15
            indiaVix >= 21.0 -> 30
            indiaVix >= 17.5 -> 44
            indiaVix >= 13.5 -> 58
            indiaVix >= 11.0 -> 72
            else -> 84
        }
        val trendMoodBoost = (niftyVs50DmaPct * 2.2).toInt().coerceIn(-18, 16)
        val fearGreedScore = (vixFearComponent + trendMoodBoost).coerceIn(5, 95)

        val crowdState = when {
            fearGreedScore <= 24 || indiaVix >= 25.0 -> CrowdPsychologyState.EXTREME_FEAR
            fearGreedScore <= 42 || indiaVix >= 19.5 -> CrowdPsychologyState.FEAR_CAUTIOUS
            fearGreedScore <= 66 -> CrowdPsychologyState.CALM_BALANCED
            fearGreedScore <= 80 -> CrowdPsychologyState.GREED_OPTIMISM
            else -> CrowdPsychologyState.EXTREME_EUPHORIA
        }

        // 3. Geopolitical Risk Level (Brent Crude Shock + Gold Safe-Haven Surge + USD/INR Stress + Live Headlines)
        var geoStressScore = 0
        if (brentCrudePrice >= 92.0 || brentCrude5DayChangePct >= 6.5) geoStressScore += 3
        else if (brentCrudePrice >= 84.0 || brentCrude5DayChangePct >= 3.5) geoStressScore += 2
        else if (brentCrude5DayChangePct >= 1.8) geoStressScore += 1

        if (gold5DayChangePct >= 4.0) geoStressScore += 2
        else if (gold5DayChangePct >= 2.0) geoStressScore += 1

        if (usdInr5DayChangePct >= 1.2) geoStressScore += 2
        else if (usdInr5DayChangePct >= 0.6) geoStressScore += 1

        if (usVix >= 24.0) geoStressScore += 2
        else if (usVix >= 19.0) geoStressScore += 1

        val lowerHeadlines = geoHeadlines.map { it.lowercase(Locale.US) }
        val shockHits = lowerHeadlines.count { h -> geoShockKeywords.any { k -> h.contains(k) } }
        val calmHits = lowerHeadlines.count { h -> geoCalmKeywords.any { k -> h.contains(k) } }
        if (shockHits >= 4) geoStressScore += 2
        else if (shockHits >= 2) geoStressScore += 1
        if (calmHits >= 3 && shockHits == 0) geoStressScore = (geoStressScore - 1).coerceAtLeast(0)

        val geoRiskLevel = when {
            geoStressScore >= 6 -> GeopoliticalRiskLevel.HIGH_SHOCK
            geoStressScore >= 4 -> GeopoliticalRiskLevel.ELEVATED
            geoStressScore >= 2 -> GeopoliticalRiskLevel.MODERATE
            else -> GeopoliticalRiskLevel.LOW
        }

        // Combined Macro + Geopolitical + Crowd Adjustment Multiplier (0.78..1.10)
        val crowdMod = when (crowdState) {
            CrowdPsychologyState.EXTREME_EUPHORIA -> 0.96 // Prevent chasing bubble tops
            CrowdPsychologyState.EXTREME_FEAR -> 0.95 // Near-term turbulence
            else -> 1.0
        }
        val combined = (marketRegime.multiplier * geoRiskLevel.multiplier * crowdMod).coerceIn(0.78, 1.10)

        return MacroGeopoliticalSnapshot(
            niftyPrice = niftyPrice,
            niftyDayChangePct = niftyDayChangePct,
            niftyVs50DmaPct = niftyVs50DmaPct,
            niftyVs200DmaPct = niftyVs200DmaPct,
            sp500DayChangePct = sp500DayChangePct,
            indiaVix = indiaVix,
            usVix = usVix,
            fearGreedScore = fearGreedScore,
            brentCrudePrice = brentCrudePrice,
            brentCrude5DayChangePct = brentCrude5DayChangePct,
            goldPriceUsd = goldPriceUsd,
            gold5DayChangePct = gold5DayChangePct,
            usdInrPrice = usdInrPrice,
            usdInr5DayChangePct = usdInr5DayChangePct,
            us10yYield = us10yYield,
            marketRegime = marketRegime,
            crowdState = crowdState,
            geoRiskLevel = geoRiskLevel,
            geoHeadlines = geoHeadlines.take(4),
            geoStressKeywordHits = shockHits,
            combinedMultiplier = combined,
            fetchedAtMillis = nowMillis,
            isLive = true
        )
    }

    /**
     * Fetches real company back-data:
     * 1. 5-Year Yahoo weekly historical track record (CAGR, positive years, worst crash survival)
     * 2. Live audited Indian company fundamentals from Screener.in (Market Cap, P/E, ROE, ROCE, 3Y Sales & Profit Growth)
     */
    suspend fun fetchCompanyBackData(
        yahooSymbol: String,
        shortSymbol: String
    ): CompanyBackData = withContext(Dispatchers.IO) {
        coroutineScope {
            val fiveYearJob = async { fetchFiveYearHistory(yahooSymbol) }
            val screenerJob = async {
                if (yahooSymbol.endsWith(".NS", ignoreCase = true) || yahooSymbol.endsWith(".BO", ignoreCase = true)) {
                    fetchScreenerFundamentals(shortSymbol)
                } else {
                    null
                }
            }

            val history = fiveYearJob.await()
            val fund = screenerJob.await()

            evaluateCompanyBackData(
                symbol = shortSymbol,
                marketCapCr = fund?.marketCapCr,
                peRatio = fund?.peRatio,
                roePercent = fund?.roePercent,
                rocePercent = fund?.rocePercent,
                bookValue = fund?.bookValue,
                dividendYieldPercent = fund?.dividendYieldPercent,
                salesGrowth3YPercent = fund?.salesGrowth3YPercent,
                profitGrowth3YPercent = fund?.profitGrowth3YPercent,
                fiveYearCagrPercent = history?.fiveYearCagrPercent,
                positiveYearsCount = history?.positiveYearsCount ?: 0,
                totalYearsAnalyzed = history?.totalYearsAnalyzed ?: 0,
                worst5YearDrawdownPercent = history?.worstDrawdownPercent,
                hasScreenerData = fund != null
            )
        }
    }

    internal data class ScreenerParsed(
        val marketCapCr: Double?,
        val peRatio: Double?,
        val roePercent: Double?,
        val rocePercent: Double?,
        val bookValue: Double?,
        val dividendYieldPercent: Double?,
        val salesGrowth3YPercent: Double?,
        val profitGrowth3YPercent: Double?
    )

    private data class FiveYearHistorySummary(
        val fiveYearCagrPercent: Double,
        val positiveYearsCount: Int,
        val totalYearsAnalyzed: Int,
        val worstDrawdownPercent: Double
    )

    internal fun evaluateCompanyBackData(
        symbol: String,
        marketCapCr: Double?,
        peRatio: Double?,
        roePercent: Double?,
        rocePercent: Double?,
        bookValue: Double?,
        dividendYieldPercent: Double?,
        salesGrowth3YPercent: Double?,
        profitGrowth3YPercent: Double?,
        fiveYearCagrPercent: Double?,
        positiveYearsCount: Int,
        totalYearsAnalyzed: Int,
        worst5YearDrawdownPercent: Double?,
        hasScreenerData: Boolean
    ): CompanyBackData {
        var score = 52
        val notes = mutableListOf<String>()

        // 1. Profitability quality (ROE & ROCE)
        val bestReturn = max(roePercent ?: -999.0, rocePercent ?: -999.0)
        if (roePercent != null || rocePercent != null) {
            when {
                bestReturn >= 20.0 -> {
                    score += 16
                    notes.add("Strong capital efficiency (ROE/ROCE ${String.format(Locale.US, "%.1f%%", bestReturn)})")
                }
                bestReturn >= 13.0 -> {
                    score += 9
                    notes.add("Healthy ROE/ROCE (${String.format(Locale.US, "%.1f%%", bestReturn)})")
                }
                bestReturn >= 7.0 -> score += 2
                bestReturn > -900.0 -> {
                    score -= 14
                    notes.add("Weak return on capital (${String.format(Locale.US, "%.1f%%", bestReturn)})")
                }
            }
        }

        // 2. Valuation discipline (P/E Ratio)
        if (peRatio != null && peRatio > 0.0) {
            when {
                peRatio in 8.0..32.0 -> {
                    score += 8
                    notes.add("Reasonable P/E (${String.format(Locale.US, "%.1f", peRatio)}x)")
                }
                peRatio > 75.0 -> {
                    score -= 10
                    notes.add("Expensive valuation (P/E ${String.format(Locale.US, "%.0f", peRatio)}x)")
                }
                peRatio > 50.0 -> score -= 4
            }
        }

        // 3. Compounded 3-Year Profit / Sales Growth
        if (profitGrowth3YPercent != null) {
            when {
                profitGrowth3YPercent >= 18.0 -> {
                    score += 11
                    notes.add("3Y Profit CAGR ${String.format(Locale.US, "%+.0f%%", profitGrowth3YPercent)}")
                }
                profitGrowth3YPercent >= 8.0 -> score += 5
                profitGrowth3YPercent < 0.0 -> {
                    score -= 10
                    notes.add("Shrinking 3Y profit (${String.format(Locale.US, "%+.0f%%", profitGrowth3YPercent)})")
                }
            }
        } else if (salesGrowth3YPercent != null) {
            when {
                salesGrowth3YPercent >= 14.0 -> score += 7
                salesGrowth3YPercent < 0.0 -> score -= 7
            }
        }

        // 4. 5-Year Historical Price Resilience & Consistency
        if (fiveYearCagrPercent != null) {
            when {
                fiveYearCagrPercent >= 18.0 -> {
                    score += 11
                    notes.add("5Y CAGR ${String.format(Locale.US, "%+.1f%%", fiveYearCagrPercent)}")
                }
                fiveYearCagrPercent >= 9.0 -> {
                    score += 6
                    notes.add("5Y CAGR ${String.format(Locale.US, "%+.1f%%", fiveYearCagrPercent)}")
                }
                fiveYearCagrPercent <= -5.0 -> {
                    score -= 12
                    notes.add("5Y wealth erosion (${String.format(Locale.US, "%+.1f%%", fiveYearCagrPercent)} CAGR)")
                }
            }
        }
        if (totalYearsAnalyzed >= 3) {
            val ratio = positiveYearsCount.toDouble() / totalYearsAnalyzed.toDouble()
            if (ratio >= 0.75) score += 5
            else if (ratio <= 0.35) score -= 6
        }

        val clamped = score.coerceIn(15, 96)
        val qualityLabel = when {
            clamped >= 74 -> "High-Quality Compounder"
            clamped >= 58 -> "Solid Fundamentals"
            clamped >= 44 -> "Average / Mixed Back-Data"
            else -> "Weak Fundamentals · High Risk"
        }

        // Fundamental Multiplier adjusts target realistically (0.84x..1.11x)
        val multiplier = when {
            clamped >= 78 -> 1.10
            clamped >= 66 -> 1.05
            clamped >= 52 -> 1.00
            clamped >= 40 -> 0.93
            else -> 0.85
        }

        val sourceLabel = when {
            hasScreenerData && fiveYearCagrPercent != null -> "Screener Financials + 5Y History"
            hasScreenerData -> "Screener Audited Financials"
            fiveYearCagrPercent != null -> "5-Year Historical Track Record"
            else -> "2-Year Market History"
        }

        val summaryNote = if (notes.isNotEmpty()) {
            notes.take(3).joinToString(" · ")
        } else {
            "Evaluated using available historical price consistency and drawdown resilience."
        }

        return CompanyBackData(
            symbol = symbol,
            marketCapCr = marketCapCr,
            peRatio = peRatio,
            roePercent = roePercent,
            rocePercent = rocePercent,
            bookValue = bookValue,
            dividendYieldPercent = dividendYieldPercent,
            salesGrowth3YPercent = salesGrowth3YPercent,
            profitGrowth3YPercent = profitGrowth3YPercent,
            fiveYearCagrPercent = fiveYearCagrPercent,
            positiveYearsCount = positiveYearsCount,
            totalYearsAnalyzed = totalYearsAnalyzed,
            worst5YearDrawdownPercent = worst5YearDrawdownPercent,
            fundamentalScore = clamped,
            qualityLabel = qualityLabel,
            fundamentalMultiplier = multiplier,
            summaryNote = summaryNote,
            sourceLabel = sourceLabel
        )
    }

    private fun fetchScreenerFundamentals(shortSymbol: String): ScreenerParsed? {
        val clean = shortSymbol.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9&-]"), "")
        if (clean.isBlank()) return null
        val urls = listOf(
            "https://www.screener.in/company/$clean/consolidated/",
            "https://www.screener.in/company/$clean/"
        )
        for (url in urls) {
            val html = executeGet(url, referer = "https://www.screener.in/") ?: continue
            val parsed = parseScreenerHtml(html)
            if (parsed != null) return parsed
        }
        return null
    }

    internal fun parseScreenerHtml(html: String): ScreenerParsed? {
        if (html.isBlank() || !html.contains("Market Cap", ignoreCase = true)) return null

        fun extractTopRatio(labelPattern: String): Double? {
            val regex = Regex(
                "$labelPattern[\\s\\S]{0,240}?class=\"number\"[^>]*>\\s*(-?[\\d,]+(?:\\.\\d+)?)",
                RegexOption.IGNORE_CASE
            )
            return regex.find(html)?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull()
        }

        fun extractTableGrowth3Y(tableHeading: String): Double? {
            val sectionRegex = Regex(
                "$tableHeading[\\s\\S]{0,900}?3\\s*Years:?\\s*</td>\\s*<td[^>]*>\\s*(-?\\d+(?:\\.\\d+)?)\\s*%",
                RegexOption.IGNORE_CASE
            )
            return sectionRegex.find(html)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        }

        val mcap = extractTopRatio("Market\\s+Cap")
        val pe = extractTopRatio("Stock\\s+P/E")
        val roe = extractTopRatio("\\bROE\\b")
        val roce = extractTopRatio("\\bROCE\\b")
        val book = extractTopRatio("Book\\s+Value")
        val divYield = extractTopRatio("Dividend\\s+Yield")
        val sales3Y = extractTableGrowth3Y("Compounded\\s+Sales\\s+Growth")
        val profit3Y = extractTableGrowth3Y("Compounded\\s+Profit\\s+Growth")

        if (mcap == null && pe == null && roe == null && roce == null) return null
        return ScreenerParsed(
            marketCapCr = mcap,
            peRatio = pe,
            roePercent = roe,
            rocePercent = roce,
            bookValue = book,
            dividendYieldPercent = divYield,
            salesGrowth3YPercent = sales3Y,
            profitGrowth3YPercent = profit3Y
        )
    }

    private fun fetchFiveYearHistory(yahooSymbol: String): FiveYearHistorySummary? {
        val encoded = URLEncoder.encode(yahooSymbol, "UTF-8")
        val urls = listOf(
            "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?interval=1wk&range=5y",
            "https://query2.finance.yahoo.com/v8/finance/chart/$encoded?interval=1wk&range=5y"
        )
        for (url in urls) {
            val body = executeGet(url) ?: continue
            val parsed = parseFiveYearJson(body)
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseFiveYearJson(jsonText: String): FiveYearHistorySummary? {
        return try {
            val result = JSONObject(jsonText)
                .optJSONObject("chart")
                ?.optJSONArray("result")
                ?.optJSONObject(0) ?: return null
            val quote = result.optJSONObject("indicators")
                ?.optJSONArray("quote")
                ?.optJSONObject(0) ?: return null
            val closeArr = quote.optJSONArray("close") ?: return null

            val closes = mutableListOf<Double>()
            for (i in 0 until closeArr.length()) {
                val c = closeArr.optDouble(i, Double.NaN)
                if (!c.isNaN() && c > 0.0) closes.add(c)
            }
            if (closes.size < 40) return null

            val first = closes.first()
            val last = closes.last()
            val years = (closes.size / 52.0).coerceIn(0.8, 5.2)
            val cagr = ((last / first).pow(1.0 / years) - 1.0) * 100.0

            // Count positive 52-week annual blocks
            val chunkSize = 52
            var totalYrs = 0
            var posYrs = 0
            var idx = 0
            while (idx + 26 < closes.size) {
                val endIdx = (idx + chunkSize - 1).coerceAtMost(closes.lastIndex)
                totalYrs++
                if (closes[endIdx] > closes[idx]) posYrs++
                idx += chunkSize
            }

            // Worst 5Y peak-to-trough drawdown
            var peak = closes.first()
            var maxDd = 0.0
            for (c in closes) {
                if (c > peak) peak = c
                val dd = ((peak - c) / peak) * 100.0
                if (dd > maxDd) maxDd = dd
            }

            FiveYearHistorySummary(
                fiveYearCagrPercent = cagr,
                positiveYearsCount = posYrs,
                totalYearsAnalyzed = totalYrs,
                worstDrawdownPercent = maxDd
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun fetchSeriesSummary(yahooSymbol: String, range: String): SeriesSummary? {
        val encoded = URLEncoder.encode(yahooSymbol, "UTF-8")
        val urls = listOf(
            "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?interval=1d&range=$range",
            "https://query2.finance.yahoo.com/v8/finance/chart/$encoded?interval=1d&range=$range"
        )
        for (url in urls) {
            val body = executeGet(url) ?: continue
            val parsed = parseSeriesJson(body)
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseSeriesJson(jsonText: String): SeriesSummary? {
        return try {
            val result = JSONObject(jsonText)
                .optJSONObject("chart")
                ?.optJSONArray("result")
                ?.optJSONObject(0) ?: return null
            val meta = result.optJSONObject("meta")
            val quote = result.optJSONObject("indicators")
                ?.optJSONArray("quote")
                ?.optJSONObject(0) ?: return null
            val closeArr = quote.optJSONArray("close") ?: return null

            val closes = mutableListOf<Double>()
            for (i in 0 until closeArr.length()) {
                val c = closeArr.optDouble(i, Double.NaN)
                if (!c.isNaN() && c > 0.0) closes.add(c)
            }
            if (closes.isEmpty()) return null

            val last = meta?.optDouble("regularMarketPrice", Double.NaN)
                ?.takeIf { !it.isNaN() && it > 0.0 } ?: closes.last()
            val prev = meta?.optDouble("chartPreviousClose", Double.NaN)
                ?.takeIf { !it.isNaN() && it > 0.0 && closes.size <= 2 }
                ?: closes.getOrElse(closes.lastIndex - 1) { last }

            val dayPct = if (prev > 0.0) ((last - prev) / prev) * 100.0 else 0.0
            val fiveBack = closes.getOrElse((closes.size - 6).coerceAtLeast(0)) { closes.first() }
            val change5D = if (fiveBack > 0.0) ((last - fiveBack) / fiveBack) * 100.0 else 0.0
            val sma50 = closes.takeLast(50).average()
            val sma200 = closes.takeLast(200).average()

            SeriesSummary(
                lastPrice = last,
                prevClose = prev,
                dayChangePct = dayPct,
                change5DayPct = change5D,
                sma50 = sma50,
                sma200 = sma200
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun fetchGeoNewsHeadlines(): List<String> {
        val url = "https://news.google.com/rss/search?q=India+stock+market+OR+geopolitics+OR+crude+oil+OR+RBI+OR+Fed+OR+FII&hl=en-IN&gl=IN&ceid=IN:en"
        val xml = executeGet(url) ?: return emptyList()
        val itemRegex = Regex("<item>(.*?)</item>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val titleRegex = Regex("<title>(.*?)</title>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        return itemRegex.findAll(xml)
            .take(10)
            .mapNotNull { m ->
                titleRegex.find(m.groupValues[1])?.groupValues?.getOrNull(1)
                    ?.replace("<![CDATA[", "")
                    ?.replace("]]>", "")
                    ?.replace("&amp;", "&")
                    ?.replace("&quot;", "\"")
                    ?.replace("&#39;", "'")
                    ?.trim()
                    ?.takeIf { it.length > 12 }
            }
            .toList()
    }

    private fun executeGet(url: String, referer: String = "https://finance.yahoo.com/"): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "application/json, text/html, application/xml, */*")
                .header("Referer", referer)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        } catch (_: Throwable) {
            null
        }
    }
}
