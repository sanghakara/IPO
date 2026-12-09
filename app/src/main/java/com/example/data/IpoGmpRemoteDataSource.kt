package com.example.data

import com.example.model.IpoBoard
import com.example.model.IpoFeedSnapshot
import com.example.model.IpoItem
import com.example.model.IpoStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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

    private val monthMap = mapOf(
        "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
        "jul" to 7, "aug" to 8, "sep" to 9, "sept" to 9, "oct" to 10, "nov" to 11, "dec" to 12
    )

    /**
     * Fetches ALL live Indian Mainboard & SME IPOs concurrently from multiple independent
     * live trackers (InvestorGain full-FY + monthly, GMPToday, IPOWatch), merges & deduplicates
     * them so no Open, Upcoming, Closed/Allotment, or Recently Listed IPO is missed.
     */
    suspend fun fetchLiveIpoGmp(): Result<IpoFeedSnapshot> = withContext(Dispatchers.IO) {
        val errors = mutableListOf<String>()
        val sourceBuckets = mutableListOf<Pair<String, List<IpoItem>>>()

        coroutineScope {
            val igCurrentJob = async { runCatching { fetchFromInvestorGain(allMonths = false) } }
            val igFullFyJob = async { runCatching { fetchFromInvestorGain(allMonths = true) } }
            val gmpTodayJob = async { runCatching { fetchFromGmpToday() } }
            val ipoWatchJob = async { runCatching { fetchFromIpoWatchHtml() } }

            igFullFyJob.await()
                .onSuccess { if (it.isNotEmpty()) sourceBuckets.add("InvestorGain" to it) }
                .onFailure { errors.add("InvestorGain-FY: ${it.message}") }

            igCurrentJob.await()
                .onSuccess { if (it.isNotEmpty()) sourceBuckets.add("InvestorGain" to it) }
                .onFailure { errors.add("InvestorGain: ${it.message}") }

            gmpTodayJob.await()
                .onSuccess { if (it.isNotEmpty()) sourceBuckets.add("GMPToday" to it) }
                .onFailure { errors.add("GMPToday: ${it.message}") }

            ipoWatchJob.await()
                .onSuccess { if (it.isNotEmpty()) sourceBuckets.add("IPOWatch" to it) }
                .onFailure { errors.add("IPOWatch: ${it.message}") }
        }

        if (sourceBuckets.isEmpty()) {
            return@withContext Result.failure(
                IOException(
                    "Unable to reach live IPO GMP feeds. Check your internet connection and retry. (${errors.joinToString("; ")})"
                )
            )
        }

        val merged = mergeAndDeduplicateIpos(sourceBuckets.map { it.second })
        val activeSources = sourceBuckets.map { it.first }.distinct().joinToString(" + ")

        Result.success(
            IpoFeedSnapshot(
                ipos = merged,
                fetchedAtMillis = System.currentTimeMillis(),
                sourceName = "$activeSources Live",
                isFromCache = false,
                totalTrackedCount = merged.size
            )
        )
    }

    private fun fetchFromInvestorGain(allMonths: Boolean): List<IpoItem> {
        val cal = Calendar.getInstance()
        val month = if (allMonths) 0 else (cal.get(Calendar.MONTH) + 1)
        val year = cal.get(Calendar.YEAR)
        val fyStart = if ((cal.get(Calendar.MONTH) + 1) >= 4) year else year - 1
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

        return parseInvestorGainRows(table)
    }

    internal fun parseInvestorGainRows(
        table: JSONArray,
        todayDayCode: Int = currentLocalDayCode()
    ): List<IpoItem> {
        val result = mutableListOf<IpoItem>()
        for (i in 0 until table.length()) {
            val row = table.optJSONObject(i) ?: continue

            val rawNameField = firstNonBlank(
                row.optString("~ipo_name"),
                row.optString("Name"),
                row.optString("IPO")
            )
            val fullNameHtml = stripHtml(row.optString("Name"))
            val estListingRaw = firstNonBlank(row.optString("Est Listing"), row.optString("~Est_Listing"))
            val cleanName = stripHtml(rawNameField)
                .replace(Regex("\\s*(L@.*|Open|Close|Closed|Upcoming|Listed).*$", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*(IPO|SME)\\s*$", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { stripHtml(rawNameField) }
            if (cleanName.isBlank()) continue

            val rawCategory = firstNonBlank(
                row.optString("~IPO_Category"),
                row.optString("Category"),
                rawNameField
            )
            val board = if (
                rawCategory.contains("SME", ignoreCase = true) ||
                rawNameField.contains("SME", ignoreCase = true)
            ) IpoBoard.SME else IpoBoard.MAINBOARD

            val openDateDisplay = stripHtml(row.optString("Open")).ifBlank { null }
            val closeDateDisplay = stripHtml(row.optString("Close")).ifBlank { null }
            val allotmentDateDisplay = stripHtml(
                firstNonBlank(row.optString("BoA Dt"), row.optString("~Srt_BoA_Dt"))
            ).ifBlank { null }
            val listingDateDisplay = stripHtml(row.optString("Listing")).ifBlank { null }

            val openDateForCheck = firstNonBlank(row.optString("~Srt_Open"), openDateDisplay)
            val closeDateForCheck = firstNonBlank(row.optString("~Srt_Close"), closeDateDisplay)
            val listingDateForCheck = firstNonBlank(
                row.optString("~str_listing"),
                row.optString("~Srt_Listing"),
                listingDateDisplay
            )

            val combinedStatusSignal = listOf(
                fullNameHtml,
                stripHtml(row.optString("Status")),
                stripHtml(row.optString("~status"))
            ).joinToString(" ")

            val status = inferStatus(
                rawStatus = combinedStatusSignal,
                openDate = openDateForCheck,
                closeDate = closeDateForCheck,
                listingDate = listingDateForCheck,
                todayDayCode = todayDayCode
            )

            // Keep ALL Open, Upcoming, Closed/Allotment, and Recently Listed IPOs (last 45 days)
            if (status == IpoStatus.LISTED && isOlderThanDays(listingDateForCheck.ifBlank { closeDateForCheck }, todayDayCode, 45)) {
                continue
            }

            val priceText = firstNonBlank(row.optString("Price"), row.optString("~Price"))
            val (priceMin, priceMax) = parsePriceBand(priceText)

            val gmpText = firstNonBlank(row.optString("GMP"), row.optString("~GMP"))
            val gmpValue = parseFirstSignedNumber(gmpText) ?: 0.0

            val parsedEstListing = parseFirstPositiveNumber(estListingRaw)
            val estimatedListingPrice = when {
                priceMax > 0.0 -> (priceMax + gmpValue).coerceAtLeast(0.0)
                parsedEstListing != null -> parsedEstListing
                else -> 0.0
            }

            val parsedPctFromEst = Regex("\\((-?\\d+(?:\\.\\d+)?)%\\)")
                .find(stripHtml(estListingRaw))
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
            val updated = stripHtml(
                firstNonBlank(row.optString("GMP Updated"), row.optString("~GMP_Date"))
            ).ifBlank { null }

            val id = normalizeKey(cleanName)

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
                    openDate = openDateDisplay,
                    closeDate = closeDateDisplay,
                    allotmentDate = allotmentDateDisplay,
                    listingDate = listingDateDisplay,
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

    private fun fetchFromGmpToday(): List<IpoItem> {
        val body = executeGet(
            url = "https://gmptoday.in/api/gmp.json",
            referer = "https://gmptoday.in/"
        )
        val root = JSONObject(body)
        val iposArray = root.optJSONArray("ipos")
            ?: root.optJSONArray("data")
            ?: throw IOException("Missing ipos array in GMPToday feed")

        val updatedAt = root.optString("updated_at")
            .ifBlank { root.optString("generated_at") }
            .ifBlank { null }

        return parseGmpTodayArray(iposArray, updatedAt)
    }

    internal fun parseGmpTodayArray(
        iposArray: JSONArray,
        defaultUpdatedAt: String?,
        todayDayCode: Int = currentLocalDayCode()
    ): List<IpoItem> {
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
            val status = inferStatus(
                rawStatus = statusStr,
                openDate = openDate,
                closeDate = closeDate,
                listingDate = listingDate,
                todayDayCode = todayDayCode
            )

            if (status == IpoStatus.LISTED && isOlderThanDays(listingDate ?: closeDate, todayDayCode, 45)) {
                continue
            }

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

            items.add(
                IpoItem(
                    id = normalizeKey(name),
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

    private fun fetchFromIpoWatchHtml(): List<IpoItem> {
        val html = executeGet(
            url = "https://ipowatch.in/ipo-grey-market-premium-latest-ipo-gmp/",
            referer = "https://ipowatch.in/"
        )
        return parseHtmlTableRows(html)
    }

    internal fun parseHtmlTableRows(
        html: String,
        todayDayCode: Int = currentLocalDayCode()
    ): List<IpoItem> {
        val rowRegex = Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val cellRegex = Regex("<t[dh][^>]*>(.*?)</t[dh]>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

        val items = mutableListOf<IpoItem>()
        for (rowMatch in rowRegex.findAll(html)) {
            val cells = cellRegex.findAll(rowMatch.groupValues[1])
                .map { stripHtml(it.groupValues[1]) }
                .toList()
            if (cells.size < 4) continue

            val name = cells[0]
                .replace(Regex("\\s*(IPO|SME)\\s*$", RegexOption.IGNORE_CASE), "")
                .trim()
            if (name.isBlank() || (cells[0].contains("IPO", ignoreCase = true) && cells[1].contains("Price", ignoreCase = true))) {
                continue
            }
            if (name.equals("Stock", ignoreCase = true) || name.equals("Company", ignoreCase = true)) continue

            val dateCell = cells.getOrNull(1)?.takeIf { it.any(Char::isLetter) }
            val (openStr, closeStr) = splitDateRange(dateCell)
            val status = inferStatus(
                rawStatus = cells.joinToString(" "),
                openDate = openStr,
                closeDate = closeStr,
                listingDate = null,
                todayDayCode = todayDayCode
            )
            if (status == IpoStatus.LISTED && isOlderThanDays(closeStr ?: openStr, todayDayCode, 45)) {
                continue
            }

            val priceCandidate = cells.drop(1).firstOrNull { it.contains("₹") || Regex("^\\d{2,5}").containsMatchIn(it) }
            val gmpCandidate = cells.drop(1).firstOrNull {
                it != priceCandidate && (it.contains("₹") || it.contains("-") || Regex("^-?\\d+").containsMatchIn(it))
            }
            val (priceMin, priceMax) = parsePriceBand(priceCandidate ?: "")

            val gmpVal = parseFirstSignedNumber(gmpCandidate ?: "") ?: 0.0
            val board = if (cells.any { it.contains("SME", ignoreCase = true) }) IpoBoard.SME else IpoBoard.MAINBOARD
            val lotSize = estimateDefaultLotSize(priceMax, board)
            val pct = if (priceMax > 0.0) (gmpVal / priceMax) * 100.0 else 0.0

            items.add(
                IpoItem(
                    id = normalizeKey(name),
                    name = name,
                    board = board,
                    status = status,
                    priceMin = priceMin,
                    priceMax = priceMax,
                    lotSize = lotSize,
                    gmp = gmpVal,
                    gmpPercent = pct,
                    estimatedListingPrice = if (priceMax > 0.0) (priceMax + gmpVal).coerceAtLeast(0.0) else 0.0,
                    subscriptionTotal = null,
                    issueSizeLabel = null,
                    openDate = openStr ?: dateCell,
                    closeDate = closeStr,
                    allotmentDate = null,
                    listingDate = null,
                    gmpRangeLabel = null,
                    confidenceLabel = null,
                    ratingScore = parseRatingScore("", pct),
                    lastUpdatedLabel = "Live",
                    sourceName = "IPOWatch Live"
                )
            )
            if (items.size >= 120) break
        }
        return items
    }

    /**
     * Merges IPOs from multiple live sources into a single deduplicated list, enriching
     * missing fields (GMP, price band, lot size, subscription, dates) from whichever source has them.
     */
    internal fun mergeAndDeduplicateIpos(sources: List<List<IpoItem>>): List<IpoItem> {
        val mergedByKey = LinkedHashMap<String, IpoItem>()
        for (list in sources) {
            for (item in list) {
                val key = normalizeKey(item.name)
                if (key.isBlank()) continue
                val existing = mergedByKey[key]
                if (existing == null) {
                    mergedByKey[key] = item.copy(id = key)
                } else {
                    mergedByKey[key] = mergePair(existing, item, key)
                }
            }
        }

        // Keep ALL Open, Upcoming, Closed/Allotment IPOs, plus up to 35 most recent Listed IPOs
        val all = mergedByKey.values.toList()
        val active = all.filter { it.status != IpoStatus.LISTED }
            .sortedWith(compareBy<IpoItem> { it.status.sortOrder }.thenByDescending { it.gmpPercent })
        val recentListed = all.filter { it.status == IpoStatus.LISTED }
            .sortedByDescending { it.gmpPercent }
            .take(35)

        return active + recentListed
    }

    private fun mergePair(primary: IpoItem, incoming: IpoItem, key: String): IpoItem {
        val priceMax = if (primary.priceMax > 0.0) primary.priceMax else incoming.priceMax
        val priceMin = primary.priceMin ?: incoming.priceMin
        val gmp = if (primary.gmp != 0.0) primary.gmp else incoming.gmp
        val gmpPct = when {
            priceMax > 0.0 -> (gmp / priceMax) * 100.0
            primary.gmpPercent != 0.0 -> primary.gmpPercent
            else -> incoming.gmpPercent
        }
        val estListing = if (priceMax > 0.0) (priceMax + gmp).coerceAtLeast(0.0) else maxOf(primary.estimatedListingPrice, incoming.estimatedListingPrice)
        // Prefer more specific active status over generic fallback
        val bestStatus = if (primary.status.sortOrder <= incoming.status.sortOrder) primary.status else incoming.status

        return primary.copy(
            id = key,
            status = bestStatus,
            priceMin = priceMin,
            priceMax = priceMax,
            lotSize = if (primary.lotSize > 1) primary.lotSize else incoming.lotSize,
            gmp = gmp,
            gmpPercent = gmpPct,
            estimatedListingPrice = estListing,
            subscriptionTotal = primary.subscriptionTotal ?: incoming.subscriptionTotal,
            issueSizeLabel = primary.issueSizeLabel ?: incoming.issueSizeLabel,
            openDate = primary.openDate ?: incoming.openDate,
            closeDate = primary.closeDate ?: incoming.closeDate,
            allotmentDate = primary.allotmentDate ?: incoming.allotmentDate,
            listingDate = primary.listingDate ?: incoming.listingDate,
            gmpRangeLabel = primary.gmpRangeLabel ?: incoming.gmpRangeLabel,
            confidenceLabel = primary.confidenceLabel ?: incoming.confidenceLabel,
            ratingScore = maxOf(primary.ratingScore, incoming.ratingScore),
            lastUpdatedLabel = primary.lastUpdatedLabel ?: incoming.lastUpdatedLabel
        )
    }

    internal fun normalizeKey(name: String): String {
        return name.lowercase(Locale.US)
            .replace(Regex("\\b(ipo|sme|ltd|limited|india|private|pvt)\\b"), "")
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_') }
    }

    private fun isOlderThanDays(dateStr: String?, todayDayCode: Int, maxAgeDays: Int): Boolean {
        val refYear = todayDayCode / 10_000
        val refMonth = (todayDayCode % 10_000) / 100
        val code = parseDateToDayCode(dateStr, refYear, refMonth) ?: return false
        return daysBetween(code, todayDayCode) > maxAgeDays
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

    internal fun inferStatus(
        rawStatus: String,
        openDate: String?,
        closeDate: String?,
        listingDate: String?,
        todayDayCode: Int = currentLocalDayCode()
    ): IpoStatus {
        val text = rawStatus.lowercase(Locale.US)
        val refYear = todayDayCode / 10_000
        val refMonth = (todayDayCode % 10_000) / 100

        // Explicit listed markers take highest priority (e.g. InvestorGain "L@145.50", "Listed")
        if (
            Regex("\\bl@\\s*\\d").containsMatchIn(text) ||
            Regex("\\blisted\\b").containsMatchIn(text)
        ) {
            return IpoStatus.LISTED
        }

        val listCode = parseDateToDayCode(listingDate, refYear, refMonth)
        if (listCode != null && listCode < todayDayCode) {
            return IpoStatus.LISTED
        }

        val openCode = parseDateToDayCode(openDate, refYear, refMonth)
        val closeCode = parseDateToDayCode(closeDate, refYear, refMonth)

        if (openCode != null && closeCode != null) {
            if (todayDayCode < openCode) return IpoStatus.UPCOMING
            if (todayDayCode in openCode..closeCode) return IpoStatus.OPEN
            if (listCode != null && listCode >= todayDayCode) {
                return IpoStatus.CLOSED
            }
            if (listCode == null && daysBetween(closeCode, todayDayCode) > 10) {
                return IpoStatus.LISTED
            }
            return IpoStatus.CLOSED
        }

        if (closeCode != null && todayDayCode > closeCode) {
            if (listCode == null && daysBetween(closeCode, todayDayCode) > 10) {
                return IpoStatus.LISTED
            }
            return IpoStatus.CLOSED
        }

        if (openCode != null && todayDayCode < openCode) {
            return IpoStatus.UPCOMING
        }

        return when {
            text.contains("open") && !text.contains("not open") -> IpoStatus.OPEN
            text.contains("upcoming") || text.contains("announced") -> IpoStatus.UPCOMING
            text.contains("close") || text.contains("allot") -> IpoStatus.CLOSED
            !openDate.isNullOrBlank() && listingDate.isNullOrBlank() -> IpoStatus.UPCOMING
            else -> IpoStatus.CLOSED
        }
    }

    internal fun parseDateToDayCode(raw: String?, refYear: Int, refMonth: Int): Int? {
        if (raw.isNullOrBlank()) return null
        val cleaned = stripHtml(raw).trim()
        if (cleaned.equals("TBA", ignoreCase = true) || cleaned == "--" || cleaned == "-") return null

        Regex("(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})").find(cleaned)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return null
            val mo = m.groupValues[2].toIntOrNull() ?: return null
            val d = m.groupValues[3].toIntOrNull() ?: return null
            if (mo in 1..12 && d in 1..31) return y * 10_000 + mo * 100 + d
        }

        Regex("(\\d{1,2})[\\s-]+([A-Za-z]{3,4})(?:[\\s,-]+(\\d{2,4}))?").find(cleaned)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return null
            val mo = monthMap[m.groupValues[2].lowercase(Locale.US)] ?: return null
            val explicitYear = m.groupValues[3].toIntOrNull()?.let { if (it < 100) 2000 + it else it }
            val y = explicitYear ?: inferYearForMonth(mo, refYear, refMonth)
            if (d in 1..31) return y * 10_000 + mo * 100 + d
        }

        Regex("([A-Za-z]{3,4})[\\s-]+(\\d{1,2})(?:[\\s,]+(\\d{2,4}))?").find(cleaned)?.let { m ->
            val mo = monthMap[m.groupValues[1].lowercase(Locale.US)] ?: return null
            val d = m.groupValues[2].toIntOrNull() ?: return null
            val explicitYear = m.groupValues[3].toIntOrNull()?.let { if (it < 100) 2000 + it else it }
            val y = explicitYear ?: inferYearForMonth(mo, refYear, refMonth)
            if (d in 1..31) return y * 10_000 + mo * 100 + d
        }

        return null
    }

    private fun inferYearForMonth(targetMonth: Int, refYear: Int, refMonth: Int): Int {
        return when {
            refMonth >= 11 && targetMonth <= 2 -> refYear + 1
            refMonth <= 2 && targetMonth >= 11 -> refYear - 1
            else -> refYear
        }
    }

    private fun daysBetween(earlierCode: Int, laterCode: Int): Int {
        fun toEpochDay(code: Int): Long {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, code / 10_000)
                set(Calendar.MONTH, ((code % 10_000) / 100) - 1)
                set(Calendar.DAY_OF_MONTH, code % 100)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis / 86_400_000L
        }
        return (toEpochDay(laterCode) - toEpochDay(earlierCode)).toInt()
    }

    private fun splitDateRange(raw: String?): Pair<String?, String?> {
        if (raw.isNullOrBlank()) return null to null
        val sameMonth = Regex("(\\d{1,2})\\s*[-–to]+\\s*(\\d{1,2})\\s+([A-Za-z]{3,4})(?:\\s+(\\d{4}))?", RegexOption.IGNORE_CASE)
            .find(raw)
        if (sameMonth != null) {
            val d1 = sameMonth.groupValues[1]
            val d2 = sameMonth.groupValues[2]
            val mon = sameMonth.groupValues[3]
            val yr = sameMonth.groupValues[4].takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
            return "$d1 $mon$yr" to "$d2 $mon$yr"
        }
        val parts = raw.split(Regex("\\s*(?:–|to|-)\\s*"), limit = 2)
        return if (parts.size == 2) parts[0].trim() to parts[1].trim() else raw to null
    }

    private fun currentLocalDayCode(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) * 10_000 +
            (cal.get(Calendar.MONTH) + 1) * 100 +
            cal.get(Calendar.DAY_OF_MONTH)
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
