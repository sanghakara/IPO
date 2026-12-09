package com.example.data

import com.example.model.CustomIpoStrategyPlan
import com.example.model.DualHorizonStockReport
import com.example.model.IntradayMarketSnapshot
import com.example.model.IpoFeedSnapshot
import com.example.model.LongTermStockAnalysis
import com.example.model.MacroGeopoliticalSnapshot
import com.example.model.MySavedStockAnalysis
import com.example.model.PennyStockOpportunity
import com.example.model.SavedStockEntry
import com.example.model.StockSearchResult
import com.example.model.Under50StockOpportunity
import kotlinx.coroutines.flow.Flow

class IpoRepository(
    private val remoteDataSource: IpoGmpRemoteDataSource,
    private val localStore: IpoLocalStore,
    private val intradayDataSource: IntradayMarketDataSource = IntradayMarketDataSource(),
    private val longTermDataSource: LongTermStockDataSource = LongTermStockDataSource(),
    private val macroDataSource: MacroAndCompanyDataSource = MacroAndCompanyDataSource()
) {
    val watchlistIdsFlow: Flow<Set<String>> = localStore.watchlistIdsFlow
    val defaultStcgTaxFlow: Flow<Boolean> = localStore.defaultStcgTaxFlow
    val strategyPlansFlow: Flow<Map<String, CustomIpoStrategyPlan>> = localStore.strategyPlansFlow
    val savedStocksFlow: Flow<List<SavedStockEntry>> = localStore.savedStocksFlow

    suspend fun getCachedSnapshot(): IpoFeedSnapshot? = localStore.readCachedSnapshot()

    suspend fun refreshLiveFeed(): Result<IpoFeedSnapshot> {
        val result = remoteDataSource.fetchLiveIpoGmp()
        result.onSuccess { snapshot ->
            localStore.saveLiveSnapshot(snapshot)
        }
        return result
    }

    suspend fun refreshIntradayDesk(): Result<IntradayMarketSnapshot> {
        return intradayDataSource.fetchIntradaySnapshot()
    }

    suspend fun refreshMacroIntelligence(): Result<MacroGeopoliticalSnapshot> {
        return macroDataSource.fetchMacroGeopoliticalSnapshot()
    }

    suspend fun refreshLongTermScanner(): Result<List<LongTermStockAnalysis>> {
        return longTermDataSource.fetchCuratedLongTermAnalyses()
    }

    suspend fun refreshUnder50Scanner(): Result<List<Under50StockOpportunity>> {
        return longTermDataSource.fetchUnder50Opportunities()
    }

    suspend fun refreshPennyBoomScanner(): Result<List<PennyStockOpportunity>> {
        return longTermDataSource.fetchPennyBoomOpportunities()
    }

    suspend fun searchStocks(query: String): Result<List<StockSearchResult>> {
        return longTermDataSource.searchStocks(query)
    }

    suspend fun analyzeStockDualHorizon(
        yahooSymbol: String,
        shortSymbol: String,
        displayName: String,
        sectorOrTag: String
    ): Result<DualHorizonStockReport> {
        return longTermDataSource.fetchDualHorizonReport(
            yahooSymbol = yahooSymbol,
            shortSymbol = shortSymbol,
            displayName = displayName,
            sectorOrTag = sectorOrTag
        )
    }

    suspend fun toggleWatchlist(ipoId: String) {
        localStore.toggleWatchlist(ipoId)
    }

    suspend fun setDefaultStcgTax(enabled: Boolean) {
        localStore.setDefaultStcgTax(enabled)
    }

    suspend fun saveStrategyPlan(plan: CustomIpoStrategyPlan) {
        localStore.saveStrategyPlan(plan)
    }

    suspend fun removeStrategyPlan(ipoId: String) {
        localStore.removeStrategyPlan(ipoId)
    }

    suspend fun addSavedStock(entry: SavedStockEntry) {
        localStore.addSavedStock(entry)
    }

    suspend fun removeSavedStock(yahooSymbol: String) {
        localStore.removeSavedStock(yahooSymbol)
    }

    suspend fun analyzeSavedStocks(entries: List<SavedStockEntry>): Result<List<MySavedStockAnalysis>> {
        return longTermDataSource.fetchSavedStockAnalyses(entries)
    }
}
