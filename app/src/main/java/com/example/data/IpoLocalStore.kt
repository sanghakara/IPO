package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CustomIpoStrategyPlan
import com.example.model.IpoBoard
import com.example.model.IpoFeedSnapshot
import com.example.model.IpoItem
import com.example.model.IpoStatus
import com.example.model.ListingStance
import com.example.model.SavedStockEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.ipoPulseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ipo_pulse_prefs"
)

class IpoLocalStore(private val context: Context) {

    private object Keys {
        val WATCHLIST_IDS = stringSetPreferencesKey("watchlist_ids")
        val CACHED_IPOS_JSON = stringPreferencesKey("cached_ipos_json")
        val CACHED_FETCHED_AT = longPreferencesKey("cached_fetched_at")
        val CACHED_SOURCE = stringPreferencesKey("cached_source")
        val DEFAULT_STCG_TAX = booleanPreferencesKey("default_stcg_tax")
        val STRATEGY_PLANS_JSON = stringPreferencesKey("strategy_plans_json")
        val SAVED_STOCKS_JSON = stringPreferencesKey("saved_stocks_json")
    }

    val watchlistIdsFlow: Flow<Set<String>> = context.ipoPulseDataStore.data
        .map { prefs -> prefs[Keys.WATCHLIST_IDS] ?: emptySet() }

    val defaultStcgTaxFlow: Flow<Boolean> = context.ipoPulseDataStore.data
        .map { prefs -> prefs[Keys.DEFAULT_STCG_TAX] ?: false }

    val strategyPlansFlow: Flow<Map<String, CustomIpoStrategyPlan>> = context.ipoPulseDataStore.data
        .map { prefs -> parseStrategyPlans(prefs[Keys.STRATEGY_PLANS_JSON]) }

    val savedStocksFlow: Flow<List<SavedStockEntry>> = context.ipoPulseDataStore.data
        .map { prefs -> parseSavedStocks(prefs[Keys.SAVED_STOCKS_JSON]) }

    suspend fun toggleWatchlist(ipoId: String) {
        context.ipoPulseDataStore.edit { prefs ->
            val current = prefs[Keys.WATCHLIST_IDS] ?: emptySet()
            prefs[Keys.WATCHLIST_IDS] = if (ipoId in current) current - ipoId else current + ipoId
        }
    }

    suspend fun setDefaultStcgTax(enabled: Boolean) {
        context.ipoPulseDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_STCG_TAX] = enabled
        }
    }

    suspend fun saveStrategyPlan(plan: CustomIpoStrategyPlan) {
        context.ipoPulseDataStore.edit { prefs ->
            val existing = parseStrategyPlans(prefs[Keys.STRATEGY_PLANS_JSON]).toMutableMap()
            existing[plan.ipoId] = plan.copy(updatedAtMillis = System.currentTimeMillis())
            prefs[Keys.STRATEGY_PLANS_JSON] = serializeStrategyPlans(existing)
        }
    }

    suspend fun removeStrategyPlan(ipoId: String) {
        context.ipoPulseDataStore.edit { prefs ->
            val existing = parseStrategyPlans(prefs[Keys.STRATEGY_PLANS_JSON]).toMutableMap()
            existing.remove(ipoId)
            prefs[Keys.STRATEGY_PLANS_JSON] = serializeStrategyPlans(existing)
        }
    }

    suspend fun addSavedStock(entry: SavedStockEntry) {
        context.ipoPulseDataStore.edit { prefs ->
            val current = parseSavedStocks(prefs[Keys.SAVED_STOCKS_JSON]).toMutableList()
            val normalizedKey = entry.yahooSymbol.uppercase()
            current.removeAll { it.yahooSymbol.equals(normalizedKey, ignoreCase = true) }
            current.add(0, entry.copy(addedAtMillis = System.currentTimeMillis()))
            prefs[Keys.SAVED_STOCKS_JSON] = serializeSavedStocks(current.take(40))
        }
    }

    suspend fun removeSavedStock(yahooSymbol: String) {
        context.ipoPulseDataStore.edit { prefs ->
            val current = parseSavedStocks(prefs[Keys.SAVED_STOCKS_JSON]).toMutableList()
            current.removeAll { it.yahooSymbol.equals(yahooSymbol, ignoreCase = true) }
            prefs[Keys.SAVED_STOCKS_JSON] = serializeSavedStocks(current)
        }
    }

    private fun serializeSavedStocks(entries: List<SavedStockEntry>): String {
        val arr = JSONArray()
        entries.forEach { item ->
            val obj = JSONObject().apply {
                put("yahooSymbol", item.yahooSymbol)
                put("shortSymbol", item.shortSymbol)
                put("companyName", item.companyName)
                put("sectorOrTag", item.sectorOrTag)
                put("addedAtMillis", item.addedAtMillis)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseSavedStocks(raw: String?): List<SavedStockEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val yahoo = o.optString("yahooSymbol").trim()
                    if (yahoo.isBlank()) continue
                    add(
                        SavedStockEntry(
                            yahooSymbol = yahoo,
                            shortSymbol = o.optString("shortSymbol").ifBlank { yahoo.substringBefore(".") },
                            companyName = o.optString("companyName").ifBlank { yahoo },
                            sectorOrTag = o.optString("sectorOrTag").ifBlank { "Equity" },
                            addedAtMillis = o.optLong("addedAtMillis", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeStrategyPlans(plans: Map<String, CustomIpoStrategyPlan>): String {
        val arr = JSONArray()
        plans.values.forEach { plan ->
            val stepsArr = JSONArray()
            plan.completedStepIds.forEach { stepsArr.put(it) }
            val obj = JSONObject().apply {
                put("ipoId", plan.ipoId)
                put("ipoName", plan.ipoName)
                put("board", plan.board.name)
                put("stance", plan.stance.name)
                put("entryPrice", plan.entryPrice)
                put("lotSize", plan.lotSize)
                put("allottedLots", plan.allottedLots)
                put("target1Price", plan.target1Price)
                put("target2Price", plan.target2Price)
                put("stopLossPrice", plan.stopLossPrice)
                put("bookAtOpenPercent", plan.bookAtOpenPercent)
                put("trailingStopPercent", plan.trailingStopPercent)
                put("notes", plan.notes)
                put("completedStepIds", stepsArr)
                put("isCustomIpoEntry", plan.isCustomIpoEntry)
                put("updatedAtMillis", plan.updatedAtMillis)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseStrategyPlans(raw: String?): Map<String, CustomIpoStrategyPlan> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val result = linkedMapOf<String, CustomIpoStrategyPlan>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("ipoId")
                if (id.isBlank()) continue
                val stepsJson = o.optJSONArray("completedStepIds")
                val steps = buildSet {
                    if (stepsJson != null) {
                        for (j in 0 until stepsJson.length()) {
                            val s = stepsJson.optString(j)
                            if (s.isNotBlank()) add(s)
                        }
                    }
                }
                result[id] = CustomIpoStrategyPlan(
                    ipoId = id,
                    ipoName = o.optString("ipoName", "Custom IPO"),
                    board = runCatching { IpoBoard.valueOf(o.optString("board")) }.getOrDefault(IpoBoard.MAINBOARD),
                    stance = runCatching { ListingStance.valueOf(o.optString("stance")) }
                        .getOrDefault(ListingStance.PARTIAL_BOOK_AND_TRAIL),
                    entryPrice = o.optDouble("entryPrice", 100.0),
                    lotSize = o.optInt("lotSize", 1).coerceAtLeast(1),
                    allottedLots = o.optInt("allottedLots", 1).coerceAtLeast(1),
                    target1Price = o.optDouble("target1Price", 120.0),
                    target2Price = o.optDouble("target2Price", 140.0),
                    stopLossPrice = o.optDouble("stopLossPrice", 95.0),
                    bookAtOpenPercent = o.optInt("bookAtOpenPercent", 50).coerceIn(0, 100),
                    trailingStopPercent = o.optDouble("trailingStopPercent", 5.0),
                    notes = o.optString("notes", ""),
                    completedStepIds = steps,
                    isCustomIpoEntry = o.optBoolean("isCustomIpoEntry", false),
                    updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    suspend fun saveLiveSnapshot(snapshot: IpoFeedSnapshot) {
        val arr = JSONArray()
        snapshot.ipos.forEach { ipo ->
            val obj = JSONObject().apply {
                put("id", ipo.id)
                put("name", ipo.name)
                put("board", ipo.board.name)
                put("status", ipo.status.name)
                if (ipo.priceMin != null) put("priceMin", ipo.priceMin)
                put("priceMax", ipo.priceMax)
                put("lotSize", ipo.lotSize)
                put("gmp", ipo.gmp)
                put("gmpPercent", ipo.gmpPercent)
                put("estimatedListingPrice", ipo.estimatedListingPrice)
                if (ipo.subscriptionTotal != null) put("subscriptionTotal", ipo.subscriptionTotal)
                putOpt("issueSizeLabel", ipo.issueSizeLabel)
                putOpt("openDate", ipo.openDate)
                putOpt("closeDate", ipo.closeDate)
                putOpt("allotmentDate", ipo.allotmentDate)
                putOpt("listingDate", ipo.listingDate)
                putOpt("gmpRangeLabel", ipo.gmpRangeLabel)
                putOpt("confidenceLabel", ipo.confidenceLabel)
                put("ratingScore", ipo.ratingScore)
                putOpt("lastUpdatedLabel", ipo.lastUpdatedLabel)
                put("sourceName", ipo.sourceName)
            }
            arr.put(obj)
        }
        context.ipoPulseDataStore.edit { prefs ->
            prefs[Keys.CACHED_IPOS_JSON] = arr.toString()
            prefs[Keys.CACHED_FETCHED_AT] = snapshot.fetchedAtMillis
            prefs[Keys.CACHED_SOURCE] = snapshot.sourceName
        }
    }

    suspend fun readCachedSnapshot(): IpoFeedSnapshot? {
        val prefs = context.ipoPulseDataStore.data.first()
        val raw = prefs[Keys.CACHED_IPOS_JSON] ?: return null
        val fetchedAt = prefs[Keys.CACHED_FETCHED_AT] ?: 0L
        val source = prefs[Keys.CACHED_SOURCE] ?: "Cached Live Feed"

        return runCatching {
            val arr = JSONArray(raw)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        IpoItem(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            board = runCatching { IpoBoard.valueOf(o.getString("board")) }.getOrDefault(IpoBoard.MAINBOARD),
                            status = runCatching { IpoStatus.valueOf(o.getString("status")) }.getOrDefault(IpoStatus.OPEN),
                            priceMin = if (o.has("priceMin") && !o.isNull("priceMin")) o.optDouble("priceMin") else null,
                            priceMax = o.optDouble("priceMax", 0.0),
                            lotSize = o.optInt("lotSize", 1).coerceAtLeast(1),
                            gmp = o.optDouble("gmp", 0.0),
                            gmpPercent = o.optDouble("gmpPercent", 0.0),
                            estimatedListingPrice = o.optDouble("estimatedListingPrice", 0.0),
                            subscriptionTotal = if (o.has("subscriptionTotal") && !o.isNull("subscriptionTotal")) o.optDouble("subscriptionTotal") else null,
                            issueSizeLabel = o.optString("issueSizeLabel").ifBlank { null },
                            openDate = o.optString("openDate").ifBlank { null },
                            closeDate = o.optString("closeDate").ifBlank { null },
                            allotmentDate = o.optString("allotmentDate").ifBlank { null },
                            listingDate = o.optString("listingDate").ifBlank { null },
                            gmpRangeLabel = o.optString("gmpRangeLabel").ifBlank { null },
                            confidenceLabel = o.optString("confidenceLabel").ifBlank { null },
                            ratingScore = o.optInt("ratingScore", 1),
                            lastUpdatedLabel = o.optString("lastUpdatedLabel").ifBlank { null },
                            sourceName = o.optString("sourceName", source)
                        )
                    )
                }
            }
            if (list.isEmpty()) null else IpoFeedSnapshot(
                ipos = list,
                fetchedAtMillis = fetchedAt,
                sourceName = source,
                isFromCache = true,
                totalTrackedCount = list.size
            )
        }.getOrNull()
    }
}
