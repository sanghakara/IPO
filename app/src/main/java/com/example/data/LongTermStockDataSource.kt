package com.example.data

import com.example.domain.IntradayTechnicalEngine
import com.example.domain.LongTermStockEngine
import com.example.domain.PennyStockBoomEngine
import com.example.domain.StockPredictionEngine
import com.example.domain.Under50BreakoutEngine
import com.example.model.CompanyBackData
import com.example.model.DailyCandle
import com.example.model.DualHorizonStockReport
import com.example.model.IntradayAssetAnalysis
import com.example.model.IntradayCandle
import com.example.model.LongTermStockAnalysis
import com.example.model.MySavedStockAnalysis
import com.example.model.PennyStockOpportunity
import com.example.model.SavedStockEntry
import com.example.model.StockSearchResult
import com.example.model.Under50StockOpportunity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

class LongTermStockDataSource(
    private val client: OkHttpClient = IntradayMarketDataSource.defaultIntradayClient(),
    private val macroCompanyDataSource: MacroAndCompanyDataSource = MacroAndCompanyDataSource(client)
) {
    private data class StockSpec(
        val yahooSymbol: String,
        val shortSymbol: String,
        val displayName: String,
        val sectorOrTag: String
    )

    private val curatedLongTermSpecs = listOf(
        StockSpec("RELIANCE.NS", "RELIANCE", "Reliance Industries", "Energy & Telecom"),
        StockSpec("TCS.NS", "TCS", "Tata Consultancy", "IT Services"),
        StockSpec("HDFCBANK.NS", "HDFCBANK", "HDFC Bank", "Private Bank"),
        StockSpec("ICICIBANK.NS", "ICICIBANK", "ICICI Bank", "Private Bank"),
        StockSpec("INFY.NS", "INFY", "Infosys", "IT Services"),
        StockSpec("SBIN.NS", "SBIN", "State Bank of India", "PSU Bank"),
        StockSpec("BHARTIARTL.NS", "BHARTIARTL", "Bharti Airtel", "Telecom"),
        StockSpec("LT.NS", "LT", "Larsen & Toubro", "Infra & CapEx"),
        StockSpec("ITC.NS", "ITC", "ITC Limited", "FMCG & Diversified"),
        StockSpec("TATAMOTORS.NS", "TATAMOTORS", "Tata Motors", "Auto & EV"),
        StockSpec("BAJFINANCE.NS", "BAJFINANCE", "Bajaj Finance", "NBFC"),
        StockSpec("SUNPHARMA.NS", "SUNPHARMA", "Sun Pharma", "Pharmaceuticals"),
        StockSpec("M&M.NS", "M&M", "Mahindra & Mahindra", "Auto & Farm"),
        StockSpec("TITAN.NS", "TITAN", "Titan Company", "Consumer & Jewellery"),
        StockSpec("HAL.NS", "HAL", "Hindustan Aeronautics", "Defence & Aerospace"),
        StockSpec("TRENT.NS", "TRENT", "Trent Limited", "Retail Growth")
    )

    private val curatedUnder50Specs = listOf(
        StockSpec("YESBANK.NS", "YESBANK", "Yes Bank", "Private Bank"),
        StockSpec("IDEA.NS", "IDEA", "Vodafone Idea", "Telecom"),
        StockSpec("JPOWER.NS", "JPOWER", "Jaiprakash Power", "Power & Hydro"),
        StockSpec("RPOWER.NS", "RPOWER", "Reliance Power", "Power Generation"),
        StockSpec("UCOBANK.NS", "UCOBANK", "UCO Bank", "PSU Bank"),
        StockSpec("IOB.NS", "IOB", "Indian Overseas Bank", "PSU Bank"),
        StockSpec("CENTRALBK.NS", "CENTRALBK", "Central Bank of India", "PSU Bank"),
        StockSpec("PSB.NS", "PSB", "Punjab & Sind Bank", "PSU Bank"),
        StockSpec("MAHABANK.NS", "MAHABANK", "Bank of Maharashtra", "PSU Bank"),
        StockSpec("SOUTHBANK.NS", "SOUTHBANK", "South Indian Bank", "Regional Bank"),
        StockSpec("UJJIVANSFB.NS", "UJJIVANSFB", "Ujjivan Small Finance", "Small Finance Bank"),
        StockSpec("TRIDENT.NS", "TRIDENT", "Trident Limited", "Textiles & Paper"),
        StockSpec("INFIBEAM.NS", "INFIBEAM", "Infibeam Avenues", "Fintech & Payments"),
        StockSpec("ALOKINDS.NS", "ALOKINDS", "Alok Industries", "Textiles"),
        StockSpec("RENUKA.NS", "RENUKA", "Shree Renuka Sugars", "Ethanol & Sugar"),
        StockSpec("RTNPOWER.NS", "RTNPOWER", "RattanIndia Power", "Power Utility"),
        StockSpec("HCC.NS", "HCC", "Hindustan Construction", "Infrastructure"),
        StockSpec("PATELENG.NS", "PATELENG", "Patel Engineering", "Hydro & Tunnel Infra"),
        StockSpec("IFCI.NS", "IFCI", "IFCI Limited", "PSU Infra Finance"),
        StockSpec("DCW.NS", "DCW", "DCW Limited", "Specialty Chemicals"),
        StockSpec("SUZLON.NS", "SUZLON", "Suzlon Energy", "Renewable Wind Power"),
        StockSpec("MOREPENLAB.NS", "MOREPENLAB", "Morepen Laboratories", "Pharma & API")
    )

    private val curatedPennySpecs = listOf(
        StockSpec("GTLINFRA.NS", "GTLINFRA", "GTL Infrastructure", "Telecom Towers"),
        StockSpec("VIKASECO.NS", "VIKASECO", "Vikas EcoTech", "Specialty Polymers"),
        StockSpec("VIKASLIFE.NS", "VIKASLIFE", "Vikas Lifecare", "Infra & Polymers"),
        StockSpec("FCSSOFT.NS", "FCSSOFT", "FCS Software Solutions", "IT Services"),
        StockSpec("SARVESHWAR.NS", "SARVESHWAR", "Sarveshwar Foods", "Agro & FMCG"),
        StockSpec("IDEA.NS", "IDEA", "Vodafone Idea", "Telecom"),
        StockSpec("RTNPOWER.NS", "RTNPOWER", "RattanIndia Power", "Power Utility"),
        StockSpec("DISHTV.NS", "DISHTV", "Dish TV India", "Media & DTH"),
        StockSpec("URJA.NS", "URJA", "Urja Global", "Solar & EV"),
        StockSpec("JPOWER.NS", "JPOWER", "Jaiprakash Power", "Power & Hydro"),
        StockSpec("YESBANK.NS", "YESBANK", "Yes Bank", "Private Bank"),
        StockSpec("VAKRANGEE.NS", "VAKRANGEE", "Vakrangee Limited", "Digital Services"),
        StockSpec("HATHWAY.NS", "HATHWAY", "Hathway Cable", "Broadband & Media"),
        StockSpec("SEPC.NS", "SEPC", "SEPC Limited", "Infrastructure EPC"),
        StockSpec("ALOKINDS.NS", "ALOKINDS", "Alok Industries", "Textiles"),
        StockSpec("SOUTHBANK.NS", "SOUTHBANK", "South Indian Bank", "Regional Bank"),
        StockSpec("INFIBEAM.NS", "INFIBEAM", "Infibeam Avenues", "Fintech & Payments"),
        StockSpec("SUBEXLTD.NS", "SUBEXLTD", "Subex Limited", "Telecom AI"),
        StockSpec("BAJAJHIND.NS", "BAJAJHIND", "Bajaj Hindusthan", "Sugar & Ethanol"),
        StockSpec("MISHTANN.NS", "MISHTANN", "Mishtann Foods", "Agro Foods"),
        StockSpec("TRIDENT.NS", "TRIDENT", "Trident Limited", "Textiles & Paper"),
        StockSpec("RPOWER.NS", "RPOWER", "Reliance Power", "Power Generation")
    )

    suspend fun fetchPennyBoomOpportunities(): Result<List<PennyStockOpportunity>> =
        withContext(Dispatchers.IO) {
            try {
                val semaphore = Semaphore(6)
                coroutineScope {
                    val jobs = curatedPennySpecs.map { spec ->
                        async {
                            semaphore.withPermit {
                                fetchPennyStock(spec)
                            }
                        }
                    }
                    val list = jobs.awaitAll()
                        .filterNotNull()
                        .filter { it.lastPrice in 0.5..30.0 }
                        .sortedByDescending { it.overallScore }
                    if (list.isEmpty()) {
                        Result.failure(
                            IllegalStateException("Unable to load live NSE penny stock history. Check connection and retry.")
                        )
                    } else {
                        Result.success(list)
                    }
                }
            } catch (t: Throwable) {
                Result.failure(
                    IllegalStateException(t.message ?: "Failed to load penny stock breakout opportunities.", t)
                )
            }
        }

    private fun fetchPennyStock(spec: StockSpec): PennyStockOpportunity? {
        val encoded = URLEncoder.encode(spec.yahooSymbol, "UTF-8")
        val urls = listOf(
            "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?interval=1d&range=2y",
            "https://query2.finance.yahoo.com/v8/finance/chart/$encoded?interval=1d&range=2y"
        )
        for (url in urls) {
            val body = executeGet(url) ?: continue
            val parsed = parsePennyYahooJson(body, spec)
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parsePennyYahooJson(jsonText: String, spec: StockSpec): PennyStockOpportunity? {
        return try {
            val root = JSONObject(jsonText)
            val result = root.optJSONObject("chart")
                ?.optJSONArray("result")
                ?.optJSONObject(0) ?: return null
            val meta = result.optJSONObject("meta") ?: return null

            val resolvedName = meta.optString("longName")
                .ifBlank { meta.optString("shortName") }
                .ifBlank { spec.displayName }
            val lastPrice = meta.optDouble("regularMarketPrice", Double.NaN)
            val timestamps = result.optJSONArray("timestamp") ?: return null
            val quoteObj = result.optJSONObject("indicators")
                ?.optJSONArray("quote")
                ?.optJSONObject(0) ?: return null

            val opens = quoteObj.optJSONArray("open")
            val highs = quoteObj.optJSONArray("high")
            val lows = quoteObj.optJSONArray("low")
            val closes = quoteObj.optJSONArray("close")
            val volumes = quoteObj.optJSONArray("volume")

            val candles = mutableListOf<DailyCandle>()
            for (i in 0 until timestamps.length()) {
                if (closes == null || closes.isNull(i)) continue
                val closeVal = closes.optDouble(i, Double.NaN)
                if (closeVal.isNaN() || closeVal <= 0.0) continue
                val openVal = opens?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                val highVal = highs?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                val lowVal = lows?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                val volVal = volumes?.takeIf { !it.isNull(i) }?.optLong(i, 0L) ?: 0L
                candles.add(
                    DailyCandle(
                        timestampEpochSec = timestamps.optLong(i, 0L),
                        open = openVal,
                        high = maxOf(highVal, openVal, closeVal),
                        low = minOf(lowVal, openVal, closeVal),
                        close = closeVal,
                        volume = volVal.coerceAtLeast(0L)
                    )
                )
            }
            if (candles.size < 15) return null

            val cmp = if (!lastPrice.isNaN() && lastPrice > 0.0) lastPrice else candles.last().close
            val prev = candles.getOrElse(candles.lastIndex - 1) { candles.last() }.close

            PennyStockBoomEngine.analyzePennyStock(
                yahooSymbol = spec.yahooSymbol,
                symbol = spec.shortSymbol,
                displayName = resolvedName,
                sectorOrTag = spec.sectorOrTag,
                lastPrice = cmp,
                previousClose = prev,
                candles = candles
            )
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun fetchUnder50Opportunities(): Result<List<Under50StockOpportunity>> =
        withContext(Dispatchers.IO) {
            try {
                val semaphore = Semaphore(6)
                coroutineScope {
                    val jobs = curatedUnder50Specs.map { spec ->
                        async {
                            semaphore.withPermit {
                                fetchUnder50Stock(spec)
                            }
                        }
                    }
                    val list = jobs.awaitAll()
                        .filterNotNull()
                        .filter { it.lastPrice in 1.0..65.0 }
                        .sortedByDescending { it.combinedScore }
                    if (list.isEmpty()) {
                        Result.failure(
                            IllegalStateException("Unable to load live Under-₹50 NSE stock history. Check connection and retry.")
                        )
                    } else {
                        Result.success(list)
                    }
                }
            } catch (t: Throwable) {
                Result.failure(
                    IllegalStateException(t.message ?: "Failed to load Under-₹50 breakout opportunities.", t)
                )
            }
        }

    private fun fetchUnder50Stock(spec: StockSpec): Under50StockOpportunity? {
        val encoded = URLEncoder.encode(spec.yahooSymbol, "UTF-8")
        val urls = listOf(
            "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?interval=1d&range=2y",
            "https://query2.finance.yahoo.com/v8/finance/chart/$encoded?interval=1d&range=2y"
        )
        for (url in urls) {
            val body = executeGet(url) ?: continue
            val parsed = parseUnder50YahooJson(body, spec)
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseUnder50YahooJson(jsonText: String, spec: StockSpec): Under50StockOpportunity? {
        return try {
            val root = JSONObject(jsonText)
            val result = root.optJSONObject("chart")
                ?.optJSONArray("result")
                ?.optJSONObject(0) ?: return null
            val meta = result.optJSONObject("meta") ?: return null

            val resolvedName = meta.optString("longName")
                .ifBlank { meta.optString("shortName") }
                .ifBlank { spec.displayName }
            val lastPrice = meta.optDouble("regularMarketPrice", Double.NaN)
            val timestamps = result.optJSONArray("timestamp") ?: return null
            val quoteObj = result.optJSONObject("indicators")
                ?.optJSONArray("quote")
                ?.optJSONObject(0) ?: return null

            val opens = quoteObj.optJSONArray("open")
            val highs = quoteObj.optJSONArray("high")
            val lows = quoteObj.optJSONArray("low")
            val closes = quoteObj.optJSONArray("close")
            val volumes = quoteObj.optJSONArray("volume")

            val candles = mutableListOf<DailyCandle>()
            for (i in 0 until timestamps.length()) {
                if (closes == null || closes.isNull(i)) continue
                val closeVal = closes.optDouble(i, Double.NaN)
                if (closeVal.isNaN() || closeVal <= 0.0) continue
                val openVal = opens?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                val highVal = highs?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                val lowVal = lows?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                val volVal = volumes?.takeIf { !it.isNull(i) }?.optLong(i, 0L) ?: 0L
                candles.add(
                    DailyCandle(
                        timestampEpochSec = timestamps.optLong(i, 0L),
                        open = openVal,
                        high = maxOf(highVal, openVal, closeVal),
                        low = minOf(lowVal, openVal, closeVal),
                        close = closeVal,
                        volume = volVal.coerceAtLeast(0L)
                    )
                )
            }
            if (candles.size < 15) return null

            val cmp = if (!lastPrice.isNaN() && lastPrice > 0.0) lastPrice else candles.last().close
            val prev = candles.getOrElse(candles.lastIndex - 1) { candles.last() }.close

            Under50BreakoutEngine.analyzeOpportunity(
                yahooSymbol = spec.yahooSymbol,
                symbol = spec.shortSymbol,
                displayName = resolvedName,
                sectorOrTag = spec.sectorOrTag,
                lastPrice = cmp,
                previousClose = prev,
                candles = candles
            )
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun fetchCuratedLongTermAnalyses(): Result<List<LongTermStockAnalysis>> =
        withContext(Dispatchers.IO) {
            try {
                val semaphore = Semaphore(6)
                coroutineScope {
                    val jobs = curatedLongTermSpecs.map { spec ->
                        async {
                            semaphore.withPermit {
                                fetchLongTermAnalysis(
                                    yahooSymbol = spec.yahooSymbol,
                                    shortSymbol = spec.shortSymbol,
                                    displayName = spec.displayName,
                                    sectorOrTag = spec.sectorOrTag
                                )
                            }
                        }
                    }
                    val list = jobs.awaitAll()
                        .filterNotNull()
                        .sortedByDescending { it.convictionScore }
                    if (list.isEmpty()) {
                        Result.failure(
                            IllegalStateException("Unable to load 2-year stock history from market feeds. Check connection and retry.")
                        )
                    } else {
                        Result.success(list)
                    }
                }
            } catch (t: Throwable) {
                Result.failure(
                    IllegalStateException(t.message ?: "Failed to load long-term stock analysis.", t)
                )
            }
        }

    suspend fun searchStocks(rawQuery: String): Result<List<StockSearchResult>> =
        withContext(Dispatchers.IO) {
            val query = rawQuery.trim()
            if (query.length < 2) return@withContext Result.success(emptyList())
            try {
                val encoded = URLEncoder.encode(query, "UTF-8")
                val urls = listOf(
                    "https://query1.finance.yahoo.com/v1/finance/search?q=$encoded&quotesCount=12&newsCount=0",
                    "https://query2.finance.yahoo.com/v1/finance/search?q=$encoded&quotesCount=12&newsCount=0"
                )
                for (url in urls) {
                    val body = executeGet(url) ?: continue
                    val parsed = parseSearchJson(body)
                    if (parsed.isNotEmpty()) return@withContext Result.success(parsed)
                }
                // Direct NSE symbol fallback suggestion if search endpoint returned empty
                val cleanTicker = query.uppercase(Locale.US).replace(Regex("[^A-Z0-9&.-]"), "")
                if (cleanTicker.isNotBlank()) {
                    val nseSymbol = if (cleanTicker.contains(".")) cleanTicker else "$cleanTicker.NS"
                    Result.success(
                        listOf(
                            StockSearchResult(
                                yahooSymbol = nseSymbol,
                                shortSymbol = cleanTicker.substringBefore("."),
                                companyName = "Analyze $nseSymbol directly",
                                exchange = if (nseSymbol.endsWith(".NS")) "NSE" else "GLOBAL",
                                sectorOrType = "Direct Ticker Lookup"
                            )
                        )
                    )
                } else {
                    Result.success(emptyList())
                }
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    suspend fun fetchSavedStockAnalyses(
        entries: List<SavedStockEntry>
    ): Result<List<MySavedStockAnalysis>> = withContext(Dispatchers.IO) {
        if (entries.isEmpty()) return@withContext Result.success(emptyList())
        try {
            val semaphore = Semaphore(6)
            coroutineScope {
                val jobs = entries.map { entry ->
                    async {
                        semaphore.withPermit {
                            val candidates = resolveSymbolCandidates(entry.yahooSymbol)
                            var analyzed: LongTermStockAnalysis? = null
                            for (candidate in candidates) {
                                val res = fetchLongTermAnalysis(
                                    yahooSymbol = candidate,
                                    shortSymbol = entry.shortSymbol,
                                    displayName = entry.companyName,
                                    sectorOrTag = entry.sectorOrTag
                                )
                                if (res != null) {
                                    analyzed = res
                                    break
                                }
                            }
                            analyzed?.let { lt ->
                                MySavedStockAnalysis(
                                    entry = entry.copy(
                                        yahooSymbol = lt.yahooSymbol,
                                        shortSymbol = lt.symbol,
                                        companyName = lt.displayName
                                    ),
                                    longTerm = lt,
                                    prediction = StockPredictionEngine.buildPrediction(lt)
                                )
                            }
                        }
                    }
                }
                val list = jobs.awaitAll().filterNotNull()
                if (list.isEmpty()) {
                    Result.failure(
                        IllegalStateException("Unable to fetch live predictions for your saved stocks. Check your connection and retry.")
                    )
                } else {
                    Result.success(list)
                }
            }
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException(t.message ?: "Unable to analyze saved stocks right now.", t)
            )
        }
    }

    suspend fun fetchDualHorizonReport(
        yahooSymbol: String,
        shortSymbol: String,
        displayName: String,
        sectorOrTag: String
    ): Result<DualHorizonStockReport> = withContext(Dispatchers.IO) {
        try {
            val candidates = resolveSymbolCandidates(yahooSymbol)
            var resolvedYahoo = candidates.first()
            var longTerm: LongTermStockAnalysis? = null
            var intraday: IntradayAssetAnalysis? = null
            var companyBackData: CompanyBackData? = null

            for (candidate in candidates) {
                val resolvedShort = shortSymbol.ifBlank { candidate.substringBefore(".") }
                val triple = coroutineScope {
                    val ltJob = async {
                        fetchLongTermAnalysis(
                            yahooSymbol = candidate,
                            shortSymbol = resolvedShort,
                            displayName = displayName.ifBlank { resolvedShort },
                            sectorOrTag = sectorOrTag.ifBlank { "Equity" }
                        )
                    }
                    val intraJob = async {
                        fetchIntradayAnalysis(
                            yahooSymbol = candidate,
                            shortSymbol = resolvedShort,
                            displayName = displayName.ifBlank { resolvedShort },
                            sectorOrTag = sectorOrTag.ifBlank { "Equity" }
                        )
                    }
                    val backDataJob = async {
                        macroCompanyDataSource.fetchCompanyBackData(
                            yahooSymbol = candidate,
                            shortSymbol = resolvedShort
                        )
                    }
                    Triple(ltJob.await(), intraJob.await(), backDataJob.await())
                }
                if (triple.first != null || triple.second != null) {
                    resolvedYahoo = candidate
                    longTerm = triple.first
                    intraday = triple.second
                    companyBackData = triple.third
                    break
                }
            }

            if (longTerm == null && intraday == null) {
                Result.failure(
                    IllegalStateException("Could not find live market data for \"$shortSymbol\". Try an NSE symbol (e.g. RELIANCE, TCS, ITC) or US ticker (e.g. AAPL, NVDA).")
                )
            } else {
                Result.success(
                    DualHorizonStockReport(
                        yahooSymbol = resolvedYahoo,
                        symbol = longTerm?.symbol ?: intraday?.symbol ?: shortSymbol,
                        displayName = longTerm?.displayName ?: intraday?.displayName ?: displayName,
                        sectorOrTag = longTerm?.sectorOrTag ?: intraday?.sectorOrTag ?: sectorOrTag,
                        longTerm = longTerm,
                        intraday = intraday,
                        fetchedAtMillis = System.currentTimeMillis(),
                        companyBackData = companyBackData
                    )
                )
            }
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException(t.message ?: "Unable to analyze stock right now.", t)
            )
        }
    }

    private fun resolveSymbolCandidates(input: String): List<String> {
        val clean = input.trim().uppercase(Locale.US)
        if (clean.contains(".") || clean.startsWith("^")) return listOf(clean)
        return listOf("$clean.NS", clean, "$clean.BO")
    }

    private fun fetchLongTermAnalysis(
        yahooSymbol: String,
        shortSymbol: String,
        displayName: String,
        sectorOrTag: String
    ): LongTermStockAnalysis? {
        val encoded = URLEncoder.encode(yahooSymbol, "UTF-8")
        val urls = listOf(
            "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?interval=1d&range=2y",
            "https://query2.finance.yahoo.com/v8/finance/chart/$encoded?interval=1d&range=2y"
        )
        for (url in urls) {
            val body = executeGet(url) ?: continue
            val parsed = parseLongTermYahooJson(
                jsonText = body,
                yahooSymbol = yahooSymbol,
                shortSymbol = shortSymbol,
                displayName = displayName,
                sectorOrTag = sectorOrTag
            )
            if (parsed != null) return parsed
        }
        return null
    }

    private fun fetchIntradayAnalysis(
        yahooSymbol: String,
        shortSymbol: String,
        displayName: String,
        sectorOrTag: String
    ): IntradayAssetAnalysis? {
        val encoded = URLEncoder.encode(yahooSymbol, "UTF-8")
        val urls = listOf(
            "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?interval=5m&range=1d",
            "https://query2.finance.yahoo.com/v8/finance/chart/$encoded?interval=5m&range=1d"
        )
        for (url in urls) {
            val body = executeGet(url) ?: continue
            val parsed = parseIntradayYahooJson(
                jsonText = body,
                yahooSymbol = yahooSymbol,
                shortSymbol = shortSymbol,
                displayName = displayName,
                sectorOrTag = sectorOrTag
            )
            if (parsed != null) return parsed
        }
        return null
    }

    internal fun parseLongTermYahooJson(
        jsonText: String,
        yahooSymbol: String,
        shortSymbol: String,
        displayName: String,
        sectorOrTag: String
    ): LongTermStockAnalysis? {
        return try {
            val root = JSONObject(jsonText)
            val result = root.optJSONObject("chart")
                ?.optJSONArray("result")
                ?.optJSONObject(0) ?: return null
            val meta = result.optJSONObject("meta") ?: return null

            val currencyCode = meta.optString("currency", "INR").uppercase(Locale.US)
            val currencySymbol = currencyToSymbol(currencyCode)
            val resolvedName = meta.optString("longName")
                .ifBlank { meta.optString("shortName") }
                .ifBlank { displayName }

            val lastPrice = meta.optDouble("regularMarketPrice", Double.NaN)
            val prevClose = meta.optDouble("chartPreviousClose", Double.NaN).let { cp ->
                if (cp.isNaN() || cp <= 0.0) meta.optDouble("previousClose", Double.NaN) else cp
            }

            val timestamps = result.optJSONArray("timestamp") ?: return null
            val quoteObj = result.optJSONObject("indicators")
                ?.optJSONArray("quote")
                ?.optJSONObject(0) ?: return null

            val opens = quoteObj.optJSONArray("open")
            val highs = quoteObj.optJSONArray("high")
            val lows = quoteObj.optJSONArray("low")
            val closes = quoteObj.optJSONArray("close")
            val volumes = quoteObj.optJSONArray("volume")

            val candles = mutableListOf<DailyCandle>()
            for (i in 0 until timestamps.length()) {
                if (closes == null || closes.isNull(i)) continue
                val closeVal = closes.optDouble(i, Double.NaN)
                if (closeVal.isNaN() || closeVal <= 0.0) continue
                val openVal = opens?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                val highVal = highs?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                val lowVal = lows?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                val volVal = volumes?.takeIf { !it.isNull(i) }?.optLong(i, 0L) ?: 0L
                candles.add(
                    DailyCandle(
                        timestampEpochSec = timestamps.optLong(i, 0L),
                        open = openVal,
                        high = maxOf(highVal, openVal, closeVal),
                        low = minOf(lowVal, openVal, closeVal),
                        close = closeVal,
                        volume = volVal.coerceAtLeast(0L)
                    )
                )
            }
            if (candles.size < 10) return null

            val cmp = if (!lastPrice.isNaN() && lastPrice > 0.0) lastPrice else candles.last().close
            val prev = if (!prevClose.isNaN() && prevClose > 0.0) {
                candles.getOrElse(candles.lastIndex - 1) { candles.last() }.close
            } else {
                candles.getOrElse(candles.lastIndex - 1) { candles.last() }.close
            }

            LongTermStockEngine.analyzeStock(
                yahooSymbol = yahooSymbol,
                symbol = shortSymbol.ifBlank { yahooSymbol.substringBefore(".") },
                displayName = resolvedName,
                sectorOrTag = sectorOrTag,
                currencySymbol = currencySymbol,
                lastPrice = cmp,
                previousClose = prev,
                candles = candles
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun parseIntradayYahooJson(
        jsonText: String,
        yahooSymbol: String,
        shortSymbol: String,
        displayName: String,
        sectorOrTag: String
    ): IntradayAssetAnalysis? {
        return try {
            val root = JSONObject(jsonText)
            val result = root.optJSONObject("chart")
                ?.optJSONArray("result")
                ?.optJSONObject(0) ?: return null
            val meta = result.optJSONObject("meta") ?: return null

            val currencyCode = meta.optString("currency", "INR").uppercase(Locale.US)
            val currencySymbol = currencyToSymbol(currencyCode)
            val resolvedName = meta.optString("shortName")
                .ifBlank { meta.optString("longName") }
                .ifBlank { displayName }

            val lastPrice = meta.optDouble("regularMarketPrice", Double.NaN)
            val prevClose = meta.optDouble("chartPreviousClose", Double.NaN).let { cp ->
                if (cp.isNaN() || cp <= 0.0) meta.optDouble("previousClose", Double.NaN) else cp
            }

            val marketStateRaw = meta.optString("marketState", "").uppercase(Locale.US)
            val marketStateLabel = when {
                marketStateRaw.contains("REGULAR") -> "LIVE"
                marketStateRaw.contains("PRE") -> "PRE-OPEN"
                marketStateRaw.contains("POST") -> "POST-MKT"
                marketStateRaw.contains("CLOSED") -> "LAST SESSION"
                else -> "LIVE"
            }

            val timestamps = result.optJSONArray("timestamp")
            val quoteObj = result.optJSONObject("indicators")
                ?.optJSONArray("quote")
                ?.optJSONObject(0)

            val candles = mutableListOf<IntradayCandle>()
            if (timestamps != null && quoteObj != null) {
                val opens = quoteObj.optJSONArray("open")
                val highs = quoteObj.optJSONArray("high")
                val lows = quoteObj.optJSONArray("low")
                val closes = quoteObj.optJSONArray("close")
                val volumes = quoteObj.optJSONArray("volume")
                for (i in 0 until timestamps.length()) {
                    if (closes == null || closes.isNull(i)) continue
                    val closeVal = closes.optDouble(i, Double.NaN)
                    if (closeVal.isNaN() || closeVal <= 0.0) continue
                    val openVal = opens?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                    val highVal = highs?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                    val lowVal = lows?.takeIf { !it.isNull(i) }?.optDouble(i, closeVal) ?: closeVal
                    val volVal = volumes?.takeIf { !it.isNull(i) }?.optLong(i, 0L) ?: 0L
                    candles.add(
                        IntradayCandle(
                            timestampEpochSec = timestamps.optLong(i, 0L),
                            open = openVal,
                            high = maxOf(highVal, openVal, closeVal),
                            low = minOf(lowVal, openVal, closeVal),
                            close = closeVal,
                            volume = volVal.coerceAtLeast(0L)
                        )
                    )
                }
            }

            val cmp = when {
                !lastPrice.isNaN() && lastPrice > 0.0 -> lastPrice
                candles.isNotEmpty() -> candles.last().close
                else -> return null
            }
            val prev = when {
                !prevClose.isNaN() && prevClose > 0.0 -> prevClose
                candles.isNotEmpty() -> candles.first().open
                else -> cmp
            }

            IntradayTechnicalEngine.analyzeAsset(
                symbol = shortSymbol.ifBlank { yahooSymbol.substringBefore(".") },
                displayName = resolvedName,
                sectorOrTag = sectorOrTag,
                isIndex = yahooSymbol.startsWith("^"),
                lastPrice = cmp,
                previousClose = prev,
                candles = candles,
                marketStateLabel = marketStateLabel,
                yahooSymbol = yahooSymbol,
                currencySymbol = currencySymbol
            )
        } catch (_: Throwable) {
            null
        }
    }

    internal fun parseSearchJson(jsonText: String): List<StockSearchResult> {
        return try {
            val root = JSONObject(jsonText)
            val quotes = root.optJSONArray("quotes") ?: return emptyList()
            val results = mutableListOf<StockSearchResult>()
            for (i in 0 until quotes.length()) {
                val obj = quotes.optJSONObject(i) ?: continue
                val quoteType = obj.optString("quoteType", "").uppercase(Locale.US)
                if (quoteType != "EQUITY" && quoteType != "ETF" && quoteType != "INDEX") continue
                val symbol = obj.optString("symbol", "").trim()
                if (symbol.isBlank()) continue
                val name = obj.optString("shortname")
                    .ifBlank { obj.optString("longname") }
                    .ifBlank { symbol }
                val exchange = obj.optString("exchDisp")
                    .ifBlank { obj.optString("exchange", "") }
                val sector = obj.optString("sector")
                    .ifBlank { obj.optString("industry") }
                    .ifBlank { quoteType }

                results.add(
                    StockSearchResult(
                        yahooSymbol = symbol,
                        shortSymbol = symbol.substringBefore("."),
                        companyName = name,
                        exchange = exchange,
                        sectorOrType = sector
                    )
                )
            }
            // Prioritize NSE/BSE Indian stocks first, then global equities
            results.sortedByDescending { item ->
                when {
                    item.yahooSymbol.endsWith(".NS", ignoreCase = true) -> 3
                    item.yahooSymbol.endsWith(".BO", ignoreCase = true) -> 2
                    else -> 1
                }
            }.take(8)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun executeGet(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "application/json, */*")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                response.body?.string()?.takeIf { it.isNotBlank() }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun currencyToSymbol(code: String): String = when (code) {
        "INR" -> "₹"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        else -> "$code "
    }
}
