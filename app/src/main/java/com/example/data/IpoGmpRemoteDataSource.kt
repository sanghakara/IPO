package com.example.data

import com.example.model.IpoBoard
import com.example.model.IpoFeedSnapshot
import com.example.model.IpoItem
import com.example.model.IpoStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

class IpoGmpRemoteDataSource(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val htmlTagRegex = Regex("<[^>]+>")
    private val whitespaceRegex = Regex("\\s+")
    private val numberRegex = Regex("-?\\d+(?:,\\d+)*(?:\\.\\d+)?")

    suspend fun fetchLiveIpoGmp(): Result<IpoFeedSnapshot> = withContext(Dispatchers.IO) {
        val errors = mutableListOf<String>()

        // Source 1: InvestorGain live GMP report JSON endpoint
        runCatching { fetchFromInvestorGain() }
            .onSuccess { snapshot ->
                if (snapshot.ipos.isNotEmpty()) return@withContext Result.success(snapshot)
            }
            .onFailure { errors.add("InvestorGain: ${it.message}") }

        // Source 2: GMPToday open JSON feed (CC-BY-4.0)
        runCatching { fetchFromGmpToday() }
            .onSuccess { snapshot ->
                if (snapshot.ipos.isNotEmpty()) return@withContext Result.success(snapshot)
            }
            .onFailure { errors.add("GMPToday: ${it.message}") }

        // Source 3: IPOWatch live GMP table fallback
        runCatching { fetchFromIpoWatchHtml() }
            .onSuccess { snapshot ->
                if (snapshot.ipos.isNotEmpty()) return@withContext Result.success(snapshot)
            }
            .onFailure { errors.add("IPOWatch: ${it.message}") }

        Result.failure(
            IOException(
                "Unable to reach live IPO GMP feeds. Check your internet connection and retry. (${errors.joinToString("; ")})"
            )
        )
    }

    private fun fetchFromInvestorGain(): IpoFeedSnapshot {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        val fyStart = if (month >= 4) year else year - 1
        val fyEndShort = (fyStart + 1) % 100
        val fy = String.format(Locale.US, "%d-%02d", fyStart, fyEndShort)
        val cacheBuster = System.currentTimeMillis() / 60_000L

        val url = "https://webnodejs.investorgain.com/cloud/report/data-read/331/1/$month/$year/$fy/0/all?search=&v=$cacheBuster"
        val body = executeGet(
            url = url,
            referer = "https://www.investorgain.com/report/live-ipo-gmp/331/"
        )

        val root = JSONObject(body)
        val table = root.optJSONArray("reportTableData")
            ?: throw IOException("Missing reportTableData")

        val items = parseInvestorGainRows(table)
        return IpoFeedSnapshot(
            ipos = items,
            fetchedAtMillis = System.currentTimeMillis(),
            sourceName = "InvestorGain Live",
            isFromCache = false,
            totalTrackedCount = items.size
        )
    }

    internal fun parseInvestorGainRows(table: JSONArray): List<IpoItem> {
        val result = mutableListOf<IpoItem>()
        for (i in 0 until table.length()) {
            val row = table.optJSONObject(i) ?: continue

            val rawName = firstNonBlank(
                row.optString("~ipo_name"),
                row.optString("Name"),
                row.optString("IPO")
            )
            val cleanName = stripHtml(rawName)
                .replace(Regex("\\s*(IPO|SME)\\s*$", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { stripHtml(rawName) }
            if (cleanName.isBlank()) continue

            val rawCategory = firstNonBlank(
                row.optString("~IPO_Category"),
                row.optString("Category"),
                rawName
            )
            val board = if (
                rawCategory.contains("SME", ignoreCase = true) ||
                rawName.contains("SME", ignoreCase = true)
            ) IpoBoard.SME else IpoBoard.MAINBOARD

            val rawStatusText = firstNonBlank(
                row.optString("Name"),
                row.optString("Status"),
                row.optString("~status")
            )
            val status = inferStatus(
                rawStatus = rawStatusText,
                openDate = stripHtml(row.optString("Open")),
                closeDate = stripHtml(row.optString("Close")),
                listingDate = stripHtml(row.optString("Listing"))
            )

            val priceText = firstNonBlank(row.optString("Price"), row.optString("~Price"))
            val (priceMin, priceMax) = parsePriceBand(priceText)

            val gmpText = firstNonBlank(row.optString("GMP"), row.optString("~GMP"))
            val gmpValue = parseFirstSignedNumber(gmpText) ?: 0.0

            val estListingText = firstNonBlank(
                row.optString("Est Listing"),
                row.optString("~Est_Listing")
            )
            val parsedEstListing = parseFirstPositiveNumber(estListingText)
            val estimatedListingPrice = when {
                priceMax > 0.0 -> (priceMax + gmpValue).coerceAtLeast(0.0)
                parsedEstListing != null -> parsedEstListing
                else -> 0.0
            }

            val parsedPctFromEst = Regex("\\((-?\\d+(?:\\.\\d+)?)%\\)")
                .find(stripHtml(estListingText))
                ?.groupValues?.getOrNull(1)?.toDoubleOrNull()
            val gmpPercent = when {
                priceMax > 0.0 -> (gmpValue / priceMax) * 100.0
                parsedPctFromEst != null -> parsedPctFromEst
                else -> 0.0
            }

            val lotText = firstNonBlank(row.optString("Lot"), row.optString("Lot Size"))
            val lotSize = parseFirstPositiveNumber(lotText)?.roundToInt()?.coerceAtLeast(1)
                ?: estimateDefaultLotSize(priceMax, board)

            val subText = firstNonBlank(row.optString("Sub"), row.optString("~Str_Sub"))
            val subscription = parseFirstPositiveNumber(subText)

            val ratingRaw = firstNonBlank(row.optString("Fire Rating"), row.optString("Rating"))
            val ratingScore = parseRatingScore(ratingRaw, gmpPercent)

            val issueSize = stripHtml(row.optString("IPO Size")).ifBlank { null }
            val openDate = stripHtml(row.optString("Open")).ifBlank { null }
            val closeDate = stripHtml(row.optString("Close")).ifBlank { null }
            val allotmentDate = stripHtml(
                firstNonBlank(row.optString("BoA Dt"), row.optString("~Srt_BoA_Dt"))
            ).ifBlank { null }
            val listingDate = stripHtml(row.optString("Listing")).ifBlank { null }
            val updated = stripHtml(
                firstNonBlank(row.optString("GMP Updated"), row.optString("~GMP_Date"))
            ).ifBlank { null }

            val id = firstNonBlank(
                row.optString("~id"),
                row.optString("~URLRewrite_Folder_Name"),
                cleanName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")
            )

            result.add(
                IpoItem(
                    id = id,
                    name = cleanName,
                    board = board,
                    status = status,
                    priceMin = priceMin,
                    priceMax = priceMax,
                    lotSize = lotSize,
                    gmp = gmpValue,
                    gmpPercent = gmpPercent,
                    estimatedListingPrice = estimatedListingPrice,
                    subscriptionTotal = subscription,
                    issueSizeLabel = issueSize,
                    openDate = openDate,
                    closeDate = closeDate,
                    allotmentDate = allotmentDate,
                    listingDate = listingDate,
                    gmpRangeLabel = null,
                    confidenceLabel = null,
                    ratingScore = ratingScore,
                    lastUpdatedLabel = updated,
                    sourceName = "InvestorGain Live"
                )
            )
        }
        return result
    }

    private fun fetchFromGmpToday(): IpoFeedSnapshot {
        val body = executeGet(
            url = "https://gmptoday.in/api/gmp.json",
            referer = "https://gmptoday.in/"
        )
        val root = JSONObject(body)
        val iposArray = root.optJSONArray("ipos")
            ?: root.optJSONArray("data")
            ?: throw IOException("Missing ipos array in GMPToday feed")

        val totalTracked = root.optInt("n_ipos_tracked", iposArray.length())
        val updatedAt = root.optString("updated_at")
            .ifBlank { root.optString("generated_at") }
            .ifBlank { null }

        val items = parseGmpTodayArray(iposArray, updatedAt)
        return IpoFeedSnapshot(
            ipos = items,
            fetchedAtMillis = System.currentTimeMillis(),
            sourceName = "GMPToday Live",
            isFromCache = false,
            totalTrackedCount = totalTracked
        )
    }

    internal fun parseGmpTodayArray(iposArray: JSONArray, defaultUpdatedAt: String?): List<IpoItem> {
        val items = mutableListOf<IpoItem>()
        for (i in 0 until iposArray.length()) {
            val obj = iposArray.optJSONObject(i) ?: continue
            val name = firstNonBlank(obj.optString("name"), obj.optString("ipo_name")).trim()
            if (name.isBlank()) continue

            val boardStr = firstNonBlank(obj.optString("board"), obj.optString("category"), obj.optString("type"))
            val board = if (boardStr.contains("sme", ignoreCase = true)) IpoBoard.SME else IpoBoard.MAINBOARD

            val statusStr = obj.optString("status")
            val openDate = obj.optString("open_date").ifBlank { null }
            val closeDate = obj.optString("close_date").ifBlank { null }
            val listingDate = obj.optString("listing_date").ifBlank { null }
            val allotmentDate = obj.optString("allotment_date").ifBlank { null }
            val status = inferStatus(statusStr, openDate, closeDate, listingDate)

            val priceBand = obj.optString("price_band")
            val (parsedMin, parsedMax) = parsePriceBand(priceBand)
            val priceMax = when {
                obj.has("price_max") && obj.optDouble("price_max", 0.0) > 0.0 -> obj.optDouble("price_max")
                obj.has("issue_price") && obj.optDouble("issue_price", 0.0) > 0.0 -> obj.optDouble("issue_price")
                else -> parsedMax
            }
            val priceMin = when {
                obj.has("price_min") && obj.optDouble("price_min", 0.0) > 0.0 -> obj.optDouble("price_min")
                else -> parsedMin
            }

            val gmpNested = obj.optJSONObject("gmp")
            val gmp = when {
                obj.has("gmp_median") && !obj.isNull("gmp_median") -> obj.optDouble("gmp_median", 0.0)
                obj.has("median_gmp") && !obj.isNull("median_gmp") -> obj.optDouble("median_gmp", 0.0)
                obj.has("gmp_rs") && !obj.isNull("gmp_rs") -> obj.optDouble("gmp_rs", 0.0)
                gmpNested != null -> gmpNested.optDouble("gmp_price", 0.0)
                else -> 0.0
            }

            val gmpPercent = when {
                priceMax > 0.0 -> (gmp / priceMax) * 100.0
                obj.has("est_listing_gain_pct") -> obj.optDouble("est_listing_gain_pct", 0.0)
                else -> 0.0
            }

            val estListing = if (priceMax > 0.0) (priceMax + gmp).coerceAtLeast(0.0) else 0.0
            val lotSize = obj.optInt("lot_size", 0).takeIf { it > 0 }
                ?: estimateDefaultLotSize(priceMax, board)

            val subVal = when {
                obj.has("subscription_total") && !obj.isNull("subscription_total") -> obj.optDouble("subscription_total")
                obj.has("subscription") && !obj.isNull("subscription") -> {
                    parseFirstPositiveNumber(obj.optString("subscription"))
                }
                else -> null
            }

            val gmpMin = if (obj.has("gmp_min") && !obj.isNull("gmp_min")) obj.optDouble("gmp_min") else null
            val gmpMax = if (obj.has("gmp_max") && !obj.isNull("gmp_max")) obj.optDouble("gmp_max") else null
            val rangeLabel = if (gmpMin != null && gmpMax != null) {
                "₹${gmpMin.roundToInt()}–₹${gmpMax.roundToInt()}"
            } else {
                null
            }

            val confidence = firstNonBlank(obj.optString("confidence"), obj.optString("grade")).ifBlank { null }
            val issueSize = firstNonBlank(obj.optString("issue_size"), obj.optString("issue_size_cr")).ifBlank { null }
            val id = firstNonBlank(
                obj.optString("slug"),
                obj.optString("id"),
                name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")
            )

            items.add(
                IpoItem(
                    id = id,
                    name = name,
                    board = board,
                    status = status,
                    priceMin = priceMin,
                    priceMax = priceMax,
                    lotSize = lotSize,
                    gmp = gmp,
                    gmpPercent = gmpPercent,
                    estimatedListingPrice = estListing,
                    subscriptionTotal = subVal,
                    issueSizeLabel = issueSize,
                    openDate = openDate,
                    closeDate = closeDate,
                    allotmentDate = allotmentDate,
                    listingDate = listingDate,
                    gmpRangeLabel = rangeLabel,
                    confidenceLabel = confidence,
                    ratingScore = parseRatingScore("", gmpPercent),
                    lastUpdatedLabel = obj.optString("observed_at").ifBlank { defaultUpdatedAt },
                    sourceName = "GMPToday Live"
                )
            )
        }
        return items
    }

    private fun fetchFromIpoWatchHtml(): IpoFeedSnapshot {
        val html = executeGet(
            url = "https://ipowatch.in/ipo-grey-market-premium-latest-ipo-gmp/",
            referer = "https://ipowatch.in/"
        )
        val items = parseHtmlTableRows(html)
        return IpoFeedSnapshot(
            ipos = items,
            fetchedAtMillis = System.currentTimeMillis(),
            sourceName = "IPOWatch Live",
            isFromCache = false,
            totalTrackedCount = items.size
        )
    }

    internal fun parseHtmlTableRows(html: String): List<IpoItem> {
        val rowRegex = Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val cellRegex = Regex("<t[dh][^>]*>(.*?)</t[dh]>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

        val items = mutableListOf<IpoItem>()
        for (rowMatch in rowRegex.findAll(html)) {
            val cells = cellRegex.findAll(rowMatch.groupValues[1])
                .map { stripHtml(it.groupValues[1]) }
                .toList()
            if (cells.size < 4) continue

            val name = cells[0].trim()
            if (name.isBlank() || name.contains("IPO", ignoreCase = true) && cells[1].contains("Price", ignoreCase = true)) {
                continue
            }
            if (name.equals("Stock", ignoreCase = true) || name.equals("Company", ignoreCase = true)) continue

            // Typical IPOWatch columns: [IPO Name, Date, Type, Price, GMP, Gain %] or [IPO, Price, GMP, Kostak, Subject, Date]
            val priceCandidate = cells.drop(1).firstOrNull { it.contains("₹") || Regex("^\\d{2,5}").containsMatchIn(it) }
            val gmpCandidate = cells.drop(1).firstOrNull {
                it != priceCandidate && (it.contains("₹") || it.contains("-") || Regex("^-?\\d+").containsMatchIn(it))
            }
            val (_, priceMax) = parsePriceBand(priceCandidate ?: "")
            if (priceMax <= 0.0) continue

            val gmpVal = parseFirstSignedNumber(gmpCandidate ?: "") ?: 0.0
            val board = if (cells.any { it.contains("SME", ignoreCase = true) }) IpoBoard.SME else IpoBoard.MAINBOARD
            val lotSize = estimateDefaultLotSize(priceMax, board)
            val pct = (gmpVal / priceMax) * 100.0

            items.add(
                IpoItem(
                    id = name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_"),
                    name = name,
                    board = board,
                    status = IpoStatus.OPEN,
                    priceMin = null,
                    priceMax = priceMax,
                    lotSize = lotSize,
                    gmp = gmpVal,
                    gmpPercent = pct,
                    estimatedListingPrice = (priceMax + gmpVal).coerceAtLeast(0.0),
                    subscriptionTotal = null,
                    issueSizeLabel = null,
                    openDate = cells.getOrNull(1)?.takeIf { it.any(Char::isLetter) },
                    closeDate = null,
                    allotmentDate = null,
                    listingDate = null,
                    gmpRangeLabel = null,
                    confidenceLabel = null,
                    ratingScore = parseRatingScore("", pct),
                    lastUpdatedLabel = "Live",
                    sourceName = "IPOWatch Live"
                )
            )
            if (items.size >= 40) break
        }
        return items
    }

    private fun executeGet(url: String, referer: String): String {
        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            )
            .header("Accept", "application/json, text/plain, */*")
            .header("Referer", referer)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} from $url")
            }
            return response.body?.string() ?: throw IOException("Empty response from $url")
        }
    }

    internal fun stripHtml(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(htmlTagRegex, " ")
            .replace("&#8377;", "₹")
            .replace("&amp;", "&")
            .replace("&nbsp;", " ")
            .replace("&ndash;", "–")
            .replace("&mdash;", "—")
            .replace("&#x20B9;", "₹")
            .replace(whitespaceRegex, " ")
            .trim()
    }

    internal fun parsePriceBand(raw: String): Pair<Double?, Double> {
        val cleaned = stripHtml(raw)
        val nums = numberRegex.findAll(cleaned)
            .mapNotNull { it.value.replace(",", "").toDoubleOrNull() }
            .filter { it > 0.0 }
            .toList()
        return when {
            nums.isEmpty() -> null to 0.0
            nums.size == 1 -> null to nums[0]
            else -> nums.min() to nums.max()
        }
    }

    private fun parseFirstSignedNumber(raw: String): Double? {
        val cleaned = stripHtml(raw)
        if (cleaned == "--" || cleaned.equals("N/A", ignoreCase = true)) return 0.0
        return numberRegex.find(cleaned)?.value?.replace(",", "")?.toDoubleOrNull()
    }

    private fun parseFirstPositiveNumber(raw: String): Double? {
        val cleaned = stripHtml(raw)
        return numberRegex.find(cleaned)?.value?.replace(",", "")?.toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    private fun inferStatus(
        rawStatus: String,
        openDate: String?,
        closeDate: String?,
        listingDate: String?
    ): IpoStatus {
        val text = rawStatus.lowercase(Locale.US)
        return when {
            text.contains("open") && !text.contains("not open") -> IpoStatus.OPEN
            text.contains("upcoming") || text.contains("announced") -> IpoStatus.UPCOMING
            text.contains("listed") || text.contains("l@") -> IpoStatus.LISTED
            text.contains("close") || text.contains("allot") -> IpoStatus.CLOSED
            !openDate.isNullOrBlank() && listingDate.isNullOrBlank() -> IpoStatus.UPCOMING
            else -> IpoStatus.CLOSED
        }
    }

    private fun parseRatingScore(raw: String, gmpPercent: Double): Int {
        val fires = Regex("🔥|★").findAll(raw).count()
        if (fires in 1..5) return fires
        val numeric = Regex("(\\d)/5").find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (numeric != null && numeric in 1..5) return numeric
        return when {
            gmpPercent >= 50.0 -> 5
            gmpPercent >= 25.0 -> 4
            gmpPercent >= 10.0 -> 3
            gmpPercent > 0.0 -> 2
            else -> 1
        }
    }

    private fun estimateDefaultLotSize(priceMax: Double, board: IpoBoard): Int {
        if (priceMax <= 0.0) return 1
        val targetInvestment = if (board == IpoBoard.SME) 120_000.0 else 14_800.0
        val raw = (targetInvestment / priceMax).roundToInt().coerceAtLeast(1)
        return if (board == IpoBoard.SME && raw > 100) {
            ((raw + 50) / 100) * 100
        } else {
            raw
        }
    }

    private fun firstNonBlank(vararg values: String?): String {
        return values.firstOrNull { !it.isNullOrBlank() && it != "null" } ?: ""
    }

    @Suppress("unused")
    private fun safeAbs(v: Double): Double = abs(v)
}
