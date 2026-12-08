package com.example.data

import com.example.domain.IntradayTechnicalEngine
import com.example.model.IntradayAssetAnalysis
import com.example.model.IntradayCandle
import com.example.model.IntradayMarketSnapshot
import com.example.model.MarketNewsItem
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
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class IntradayMarketDataSource(
    private val client: OkHttpClient = defaultIntradayClient()
) {

    private data class SymbolSpec(
        val yahooSymbol: String,
        val shortSymbol: String,
        val displayName: String,
        val sectorOrTag: String,
        val isIndex: Boolean
    )

    private data class NewsFeedSpec(
        val sourceName: String,
        val url: String
    )

    private val indexSpecs = listOf(
        SymbolSpec("^NSEI", "NIFTY 50", "NIFTY 50", "NSE Benchmark", isIndex = true),
        SymbolSpec("^NSEBANK", "BANKNIFTY", "BANK NIFTY", "Banking Index", isIndex = true),
        SymbolSpec("^BSESN", "SENSEX", "BSE SENSEX", "BSE 30 Index", isIndex = true)
    )

    private val stockSpecs = listOf(
        SymbolSpec("RELIANCE.NS", "RELIANCE", "Reliance Ind.", "Energy & Telecom", isIndex = false),
        SymbolSpec("HDFCBANK.NS", "HDFCBANK", "HDFC Bank", "Private Bank", isIndex = false),
        SymbolSpec("ICICIBANK.NS", "ICICIBANK", "ICICI Bank", "Private Bank", isIndex = false),
        SymbolSpec("SBIN.NS", "SBIN", "State Bank", "PSU Bank", isIndex = false),
        SymbolSpec("TCS.NS", "TCS", "TCS", "IT Services", isIndex = false),
        SymbolSpec("INFY.NS", "INFY", "Infosys", "IT Services", isIndex = false),
        SymbolSpec("TATAMOTORS.NS", "TATAMOTORS", "Tata Motors", "Auto", isIndex = false),
        SymbolSpec("AXISBANK.NS", "AXISBANK", "Axis Bank", "Private Bank", isIndex = false),
        SymbolSpec("BAJFINANCE.NS", "BAJFINANCE", "Bajaj Finance", "NBFC", isIndex = false),
        SymbolSpec("LT.NS", "LT", "Larsen & Toubro", "Infra & CapEx", isIndex = false),
        SymbolSpec("BHARTIARTL.NS", "BHARTIARTL", "Bharti Airtel", "Telecom", isIndex = false),
        SymbolSpec("ADANIENT.NS", "ADANIENT", "Adani Ent.", "Conglomerate", isIndex = false),
        SymbolSpec("M&M.NS", "M&M", "Mahindra & M", "Auto & Farm", isIndex = false),
        SymbolSpec("SUNPHARMA.NS", "SUNPHARMA", "Sun Pharma", "Pharma", isIndex = false)
    )

    private val newsFeeds = listOf(
        NewsFeedSpec(
            sourceName = "Economic Times",
            url = "https://economictimes.indiatimes.com/markets/stocks/rssfeeds/2146842.cms"
        ),
        NewsFeedSpec(
            sourceName = "Moneycontrol",
            url = "https://www.moneycontrol.com/rss/marketreports.xml"
        ),
        NewsFeedSpec(
            sourceName = "Mint Markets",
            url = "https://www.livemint.com/rss/markets"
        ),
        NewsFeedSpec(
            sourceName = "ET Markets",
            url = "https://economictimes.indiatimes.com/markets/rssfeeds/1977021501.cms"
        )
    )

    suspend fun fetchIntradaySnapshot(): Result<IntradayMarketSnapshot> = withContext(Dispatchers.IO) {
        try {
            val nowMillis = System.currentTimeMillis()
            val semaphore = Semaphore(6)

            coroutineScope {
                val indexJobs = indexSpecs.map { spec ->
                    async {
                        semaphore.withPermit {
                            fetchAssetAnalysis(spec)
                        }
                    }
                }
                val stockJobs = stockSpecs.map { spec ->
                    async {
                        semaphore.withPermit {
                            fetchAssetAnalysis(spec)
                        }
                    }
                }
                val newsJobs = newsFeeds.map { feed ->
                    async {
                        semaphore.withPermit {
                            fetchNewsFeed(feed, nowMillis)
                        }
                    }
                }

                val indices = indexJobs.awaitAll().filterNotNull()
                val hotStocks = stockJobs.awaitAll()
                    .filterNotNull()
                    .sortedWith(
                        compareByDescending<IntradayAssetAnalysis> { it.hotScore }
                            .thenByDescending { abs(it.changePercent) }
                    )

                val seenTitles = hashSetOf<String>()
                val news = newsJobs.awaitAll()
                    .flatten()
                    .sortedByDescending { it.publishedAtMillis }
                    .filter { item ->
                        val normKey = item.title.lowercase(Locale.US)
                            .replace(Regex("[^a-z0-9]"), "")
                            .take(48)
                        normKey.isNotBlank() && seenTitles.add(normKey)
                    }
                    .take(35)

                if (indices.isEmpty() && hotStocks.isEmpty() && news.isEmpty()) {
                    Result.failure(
                        IllegalStateException(
                            "Unable to fetch live NSE/Nifty quotes or market news. Check internet connection and retry."
                        )
                    )
                } else {
                    Result.success(
                        IntradayMarketSnapshot(
                            indices = indices,
                            hotStocks = hotStocks,
                            news = news,
                            fetchedAtMillis = nowMillis
                        )
                    )
                }
            }
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException(
                    t.message ?: "Unable to connect to live intraday market feeds.",
                    t
                )
            )
        }
    }

    private fun fetchAssetAnalysis(spec: SymbolSpec): IntradayAssetAnalysis? {
        val encoded = URLEncoder.encode(spec.yahooSymbol, "UTF-8")
        val urls = listOf(
            "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?interval=5m&range=1d",
            "https://query2.finance.yahoo.com/v8/finance/chart/$encoded?interval=5m&range=1d"
        )
        for (url in urls) {
            val body = executeGet(url) ?: continue
            val parsed = parseYahooChartJson(
                jsonText = body,
                symbol = spec.shortSymbol,
                displayName = spec.displayName,
                sectorOrTag = spec.sectorOrTag,
                isIndex = spec.isIndex,
                yahooSymbol = spec.yahooSymbol
            )
            if (parsed != null) return parsed
        }
        return null
    }

    private fun fetchNewsFeed(feed: NewsFeedSpec, nowMillis: Long): List<MarketNewsItem> {
        val body = executeGet(feed.url) ?: return emptyList()
        return parseRssXml(body, feed.sourceName, nowMillis)
    }

    private fun executeGet(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "application/json, application/xml, text/xml, */*")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                response.body?.string()?.takeIf { it.isNotBlank() }
            }
        } catch (_: Throwable) {
            null
        }
    }

    internal fun parseYahooChartJson(
        jsonText: String,
        symbol: String,
        displayName: String,
        sectorOrTag: String,
        isIndex: Boolean,
        yahooSymbol: String = ""
    ): IntradayAssetAnalysis? {
        return try {
            val root = JSONObject(jsonText)
            val chart = root.optJSONObject("chart") ?: return null
            val results = chart.optJSONArray("result") ?: return null
            if (results.length() == 0) return null
            val first = results.optJSONObject(0) ?: return null
            val meta = first.optJSONObject("meta") ?: return null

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

            val timestamps = first.optJSONArray("timestamp")
            val quoteObj = first.optJSONObject("indicators")
                ?.optJSONArray("quote")
                ?.optJSONObject(0)

            val candles = mutableListOf<IntradayCandle>()
            if (timestamps != null && quoteObj != null) {
                val opens = quoteObj.optJSONArray("open")
                val highs = quoteObj.optJSONArray("high")
                val lows = quoteObj.optJSONArray("low")
                val closes = quoteObj.optJSONArray("close")
                val volumes = quoteObj.optJSONArray("volume")
                val count = timestamps.length()
                for (i in 0 until count) {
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

            val resolvedLastPrice = when {
                !lastPrice.isNaN() && lastPrice > 0.0 -> lastPrice
                candles.isNotEmpty() -> candles.last().close
                else -> return null
            }
            val resolvedPrevClose = when {
                !prevClose.isNaN() && prevClose > 0.0 -> prevClose
                candles.isNotEmpty() -> candles.first().open
                else -> resolvedLastPrice
            }

            IntradayTechnicalEngine.analyzeAsset(
                symbol = symbol,
                displayName = displayName,
                sectorOrTag = sectorOrTag,
                isIndex = isIndex,
                lastPrice = resolvedLastPrice,
                previousClose = resolvedPrevClose,
                candles = candles,
                marketStateLabel = marketStateLabel,
                yahooSymbol = yahooSymbol
            )
        } catch (_: Throwable) {
            null
        }
    }

    internal fun parseRssXml(
        xmlText: String,
        sourceName: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<MarketNewsItem> {
        val items = mutableListOf<MarketNewsItem>()
        val itemMatches = ITEM_REGEX.findAll(xmlText)
        for ((index, match) in itemMatches.withIndex()) {
            val block = match.groupValues[1]
            val rawTitle = extractTagContent(block, "title")
            val rawLink = extractTagContent(block, "link")
            val rawDesc = extractTagContent(block, "description")
            val rawPubDate = extractTagContent(block, "pubDate")

            val title = cleanHtmlAndEntities(rawTitle)
            if (title.length < 12) continue

            val link = cleanHtmlAndEntities(rawLink).trim()
            val summary = cleanHtmlAndEntities(rawDesc)
                .replace(title, "", ignoreCase = true)
                .trim()
                .take(220)

            val publishedMillis = parseRssDate(rawPubDate, fallbackMillis = nowMillis - (index * 60_000L))
            val timeAgo = formatTimeAgo(publishedMillis, nowMillis)
            val sentiment = IntradayTechnicalEngine.classifyNewsSentiment(title, summary)
            val tags = IntradayTechnicalEngine.extractNewsTags(title, summary)

            val id = "${sourceName.lowercase(Locale.US).replace(" ", "_")}_${title.hashCode()}_$index"
            items.add(
                MarketNewsItem(
                    id = id,
                    title = title,
                    summary = summary,
                    source = sourceName,
                    link = link,
                    publishedAtMillis = publishedMillis,
                    timeAgoLabel = timeAgo,
                    sentiment = sentiment,
                    tags = tags
                )
            )
            if (items.size >= 15) break
        }
        return items
    }

    private fun extractTagContent(block: String, tag: String): String {
        val regex = Regex("<$tag(?:\\s[^>]*)?>(.*?)</$tag>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val raw = regex.find(block)?.groupValues?.getOrNull(1) ?: return ""
        return raw.replace("<![CDATA[", "").replace("]]>", "").trim()
    }

    private fun cleanHtmlAndEntities(input: String): String {
        if (input.isBlank()) return ""
        return input
            .replace(HTML_TAG_REGEX, " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&#8217;", "'")
            .replace("&#8216;", "'")
            .replace("&#8220;", "\"")
            .replace("&#8221;", "\"")
            .replace("&#8211;", "-")
            .replace("&#8212;", "-")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    private fun parseRssDate(raw: String, fallbackMillis: Long): Long {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return fallbackMillis
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "dd MMM yyyy HH:mm:ss Z",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                if (pattern.endsWith("'Z'")) {
                    sdf.timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Throwable) {
                // Try next date format
            }
        }
        return fallbackMillis
    }

    private fun formatTimeAgo(publishedMillis: Long, nowMillis: Long): String {
        val diffSec = ((nowMillis - publishedMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 90L -> "Just now"
            diffSec < 3600L -> "${diffSec / 60L}m ago"
            diffSec < 86_400L -> "${diffSec / 3600L}h ago"
            else -> "${diffSec / 86_400L}d ago"
        }
    }

    companion object {
        private val ITEM_REGEX = Regex("<item(?:\\s[^>]*)?>(.*?)</item>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        private val HTML_TAG_REGEX = Regex("<[^>]+>")
        private val WHITESPACE_REGEX = Regex("\\s+")

        fun defaultIntradayClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
        }
    }
}
