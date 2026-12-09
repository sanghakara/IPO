package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.IpoRepository
import com.example.domain.IpoProfitCalculator
import com.example.domain.ListingStrategyEngine
import com.example.model.BreakoutStage
import com.example.model.CustomIpoStrategyPlan
import com.example.model.DeepDiveHorizonTab
import com.example.model.DualHorizonStockReport
import com.example.model.HotStockFilter
import com.example.model.IntradayAssetAnalysis
import com.example.model.IntradaySubTab
import com.example.model.IpoBoard
import com.example.model.IpoFilter
import com.example.model.IpoItem
import com.example.model.IpoSortOption
import com.example.model.IpoStatus
import com.example.model.ListingStance
import com.example.model.LongTermFilter
import com.example.model.LongTermStockAnalysis
import com.example.model.LongTermVerdict
import com.example.model.MacroGeopoliticalSnapshot
import com.example.model.MarketNewsItem
import com.example.model.MySavedStockAnalysis
import com.example.model.NewsFilter
import com.example.model.NewsSentiment
import com.example.model.PennyBoomSignal
import com.example.model.PennyStockFilter
import com.example.model.PennyStockOpportunity
import com.example.model.ProfitCalculationInput
import com.example.model.ProfitCalculationResult
import com.example.model.ResolvedIpoStrategy
import com.example.model.SavedStockEntry
import com.example.model.StockSearchResult
import com.example.model.StrategyFilter
import com.example.model.SubscriptionTier
import com.example.model.Under50Filter
import com.example.model.Under50StockOpportunity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class AppDestination(val route: String) {
    LIVE_FEED("live_feed"),
    INTRADAY("intraday"),
    STRATEGY("strategy"),
    CALCULATOR("calculator"),
    WATCHLIST("watchlist")
}

sealed interface IntradayLoadState {
    data object Loading : IntradayLoadState
    data class Ready(
        val fetchedAtMillis: Long,
        val warningBanner: String? = null
    ) : IntradayLoadState

    data class Error(val message: String) : IntradayLoadState
}

sealed interface LongTermLoadState {
    data object Loading : LongTermLoadState
    data class Ready(
        val fetchedAtMillis: Long,
        val warningBanner: String? = null
    ) : LongTermLoadState

    data class Error(val message: String) : LongTermLoadState
}

sealed interface Under50LoadState {
    data object Loading : Under50LoadState
    data class Ready(
        val fetchedAtMillis: Long,
        val warningBanner: String? = null
    ) : Under50LoadState

    data class Error(val message: String) : Under50LoadState
}

sealed interface PennyLoadState {
    data object Loading : PennyLoadState
    data class Ready(
        val fetchedAtMillis: Long,
        val warningBanner: String? = null
    ) : PennyLoadState

    data class Error(val message: String) : PennyLoadState
}

sealed interface MyStocksLoadState {
    data object Empty : MyStocksLoadState
    data object Loading : MyStocksLoadState
    data class Ready(
        val fetchedAtMillis: Long,
        val warningBanner: String? = null
    ) : MyStocksLoadState

    data class Error(val message: String) : MyStocksLoadState
}

sealed interface StockDeepDiveState {
    data object Hidden : StockDeepDiveState
    data class Loading(val displayLabel: String) : StockDeepDiveState
    data class Ready(val report: DualHorizonStockReport) : StockDeepDiveState
    data class Error(val displayLabel: String, val message: String) : StockDeepDiveState
}

sealed interface FeedLoadState {
    data object Loading : FeedLoadState
    data class Ready(
        val sourceName: String,
        val fetchedAtMillis: Long,
        val isFromCache: Boolean,
        val totalTrackedCount: Int,
        val warningBanner: String? = null
    ) : FeedLoadState

    data class Error(val message: String) : FeedLoadState
}

data class IpoPulseUiState(
    val currentDestination: AppDestination = AppDestination.INTRADAY,
    val feedState: FeedLoadState = FeedLoadState.Loading,
    val isRefreshing: Boolean = false,
    val allIpos: List<IpoItem> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: IpoFilter = IpoFilter.ALL,
    val selectedSort: IpoSortOption = IpoSortOption.STATUS_THEN_GMP,
    val watchlistIds: Set<String> = emptySet(),
    val selectedIpoForDetail: IpoItem? = null,
    val savedStrategyPlans: Map<String, CustomIpoStrategyPlan> = emptyMap(),
    val strategySearchQuery: String = "",
    val selectedStrategyFilter: StrategyFilter = StrategyFilter.ALL,
    val editingStrategyPlan: CustomIpoStrategyPlan? = null,
    val editingStrategyLiveGmp: Double? = null,
    val calculatorInput: ProfitCalculationInput = ProfitCalculationInput(),
    val calculatorResult: ProfitCalculationResult = IpoProfitCalculator.calculate(ProfitCalculationInput()),
    // Intraday Nifty, Hot Stocks & Live Market News state
    val intradayState: IntradayLoadState = IntradayLoadState.Loading,
    val isRefreshingIntraday: Boolean = false,
    val intradayIndices: List<IntradayAssetAnalysis> = emptyList(),
    val hotIntradayStocks: List<IntradayAssetAnalysis> = emptyList(),
    val intradayNews: List<MarketNewsItem> = emptyList(),
    val selectedIntradaySubTab: IntradaySubTab = IntradaySubTab.MY_STOCKS,
    val selectedHotStockFilter: HotStockFilter = HotStockFilter.ALL,
    val selectedNewsFilter: NewsFilter = NewsFilter.ALL,
    val intradaySearchQuery: String = "",
    // Long-Term 1-2Y Stock Analyzer & Any-Stock Live Search state
    val longTermState: LongTermLoadState = LongTermLoadState.Loading,
    val isRefreshingLongTerm: Boolean = false,
    val longTermStocks: List<LongTermStockAnalysis> = emptyList(),
    val selectedLongTermFilter: LongTermFilter = LongTermFilter.ALL,
    // Under-₹50 (3-4M Boom + Long-Term Hold) Scanner state
    val under50State: Under50LoadState = Under50LoadState.Loading,
    val isRefreshingUnder50: Boolean = false,
    val under50Stocks: List<Under50StockOpportunity> = emptyList(),
    val selectedUnder50Filter: Under50Filter = Under50Filter.STRICT_UNDER_50,
    // Penny Stock (5-15D Spike + 1-3M Boom) Scanner state
    val pennyState: PennyLoadState = PennyLoadState.Loading,
    val isRefreshingPenny: Boolean = false,
    val pennyStocks: List<PennyStockOpportunity> = emptyList(),
    val selectedPennyFilter: PennyStockFilter = PennyStockFilter.UNDER_20,
    // User-Added Custom Stocks & Predictions state
    val savedStockEntries: List<SavedStockEntry> = emptyList(),
    val myStockAnalyses: List<MySavedStockAnalysis> = emptyList(),
    val myStocksState: MyStocksLoadState = MyStocksLoadState.Empty,
    val isRefreshingMyStocks: Boolean = false,
    val stockSearchQuery: String = "",
    val stockSearchResults: List<StockSearchResult> = emptyList(),
    val isSearchingStocks: Boolean = false,
    val deepDiveState: StockDeepDiveState = StockDeepDiveState.Hidden,
    val deepDiveInitialTab: DeepDiveHorizonTab = DeepDiveHorizonTab.LONG_TERM_1_2Y,
    // Live Macro, Crowd Psychology & Geopolitical Risk state
    val macroSnapshot: MacroGeopoliticalSnapshot? = null,
    val isRefreshingMacro: Boolean = false
) {
    val activeUnlistedIpos: List<IpoItem>
        get() = allIpos.filter { it.status != IpoStatus.LISTED }

    val filteredIpos: List<IpoItem>
        get() {
            val query = searchQuery.trim()
            val base = allIpos.filter { ipo ->
                val matchesFilter = when (selectedFilter) {
                    IpoFilter.ALL -> true
                    IpoFilter.OPEN -> ipo.status == IpoStatus.OPEN
                    IpoFilter.UPCOMING -> ipo.status == IpoStatus.UPCOMING
                    IpoFilter.PENDING_LISTING -> ipo.status == IpoStatus.CLOSED
                    IpoFilter.LISTED -> ipo.status == IpoStatus.LISTED
                    IpoFilter.MAINBOARD -> ipo.board == IpoBoard.MAINBOARD
                    IpoFilter.SME -> ipo.board == IpoBoard.SME
                    IpoFilter.HIGH_GMP -> ipo.gmpPercent >= 20.0
                }
                val matchesQuery = query.isBlank() ||
                    ipo.name.contains(query, ignoreCase = true) ||
                    ipo.board.label.contains(query, ignoreCase = true) ||
                    ipo.status.label.contains(query, ignoreCase = true)
                matchesFilter && matchesQuery
            }
            return when (selectedSort) {
                IpoSortOption.STATUS_THEN_GMP -> base.sortedWith(
                    compareBy<IpoItem> { it.status.sortOrder }
                        .thenByDescending { it.gmpPercent }
                )
                IpoSortOption.GMP_PERCENT_DESC -> base.sortedByDescending { it.gmpPercent }
                IpoSortOption.GMP_AMOUNT_DESC -> base.sortedByDescending { it.gmp }
                IpoSortOption.SUBSCRIPTION_DESC -> base.sortedByDescending { it.subscriptionTotal ?: -1.0 }
                IpoSortOption.NAME_ASC -> base.sortedBy { it.name.lowercase() }
            }
        }

    val allResolvedStrategies: List<ResolvedIpoStrategy>
        get() {
            val liveUnlisted = activeUnlistedIpos
            val liveIds = liveUnlisted.mapTo(hashSetOf()) { it.id }
            val liveResolved = liveUnlisted
                .sortedWith(
                    compareByDescending<IpoItem> { it.id in savedStrategyPlans }
                        .thenBy { it.status.sortOrder }
                        .thenByDescending { it.gmpPercent }
                )
                .map { ipo ->
                    ListingStrategyEngine.resolveForLiveIpo(
                        ipo = ipo,
                        savedPlan = savedStrategyPlans[ipo.id]
                    )
                }

            val customStandalone = savedStrategyPlans.values
                .filter { it.isCustomIpoEntry }
                .sortedByDescending { it.updatedAtMillis }
                .map { plan -> ListingStrategyEngine.resolveCustomEntry(plan) }

            return customStandalone + liveResolved
        }

    val filteredStrategies: List<ResolvedIpoStrategy>
        get() {
            val q = strategySearchQuery.trim()
            return allResolvedStrategies.filter { strategy ->
                val matchesFilter = when (selectedStrategyFilter) {
                    StrategyFilter.ALL -> true
                    StrategyFilter.CUSTOMIZED -> strategy.isUserCustomized
                    StrategyFilter.BOOK_GAINS -> strategy.plan.stance == ListingStance.BOOK_LISTING_GAINS ||
                        strategy.plan.stance == ListingStance.PARTIAL_BOOK_AND_TRAIL
                    StrategyFilter.HOLD -> strategy.plan.stance == ListingStance.HOLD_MEDIUM_TERM
                    StrategyFilter.DEFENSIVE -> strategy.plan.stance == ListingStance.PROTECT_CAPITAL_SL
                }
                val matchesQuery = q.isBlank() ||
                    strategy.ipoName.contains(q, ignoreCase = true) ||
                    strategy.plan.stance.label.contains(q, ignoreCase = true) ||
                    strategy.plan.notes.contains(q, ignoreCase = true)
                matchesFilter && matchesQuery
            }
        }

    val customizedStrategyCount: Int
        get() = savedStrategyPlans.size

    val watchlistedIpos: List<IpoItem>
        get() = activeUnlistedIpos.filter { it.id in watchlistIds }
            .sortedWith(compareBy<IpoItem> { it.status.sortOrder }.thenByDescending { it.gmpPercent })

    val openIposCount: Int
        get() = activeUnlistedIpos.count { it.status == IpoStatus.OPEN }

    val topGmpPercent: Double?
        get() = activeUnlistedIpos.maxOfOrNull { it.gmpPercent }

    val averagePositiveGmpPercent: Double?
        get() {
            val active = activeUnlistedIpos.filter { it.status == IpoStatus.OPEN || it.status == IpoStatus.UPCOMING }
                .ifEmpty { activeUnlistedIpos }
            return if (active.isEmpty()) null else active.map { it.gmpPercent }.average()
        }

    val filteredHotStocks: List<IntradayAssetAnalysis>
        get() {
            val q = intradaySearchQuery.trim()
            val base = hotIntradayStocks.filter { stock ->
                val matchesQuery = q.isBlank() ||
                    stock.symbol.contains(q, ignoreCase = true) ||
                    stock.displayName.contains(q, ignoreCase = true) ||
                    stock.sectorOrTag.contains(q, ignoreCase = true)
                val matchesFilter = when (selectedHotStockFilter) {
                    HotStockFilter.ALL -> true
                    HotStockFilter.BUY_CALLS -> stock.signal.isBullish
                    HotStockFilter.SELL_CALLS -> stock.signal.isBearish
                    HotStockFilter.TOP_MOVERS -> true
                    HotStockFilter.VOLUME_SURGE -> stock.volumeSpikeRatio >= 1.15
                }
                matchesQuery && matchesFilter
            }
            return when (selectedHotStockFilter) {
                HotStockFilter.TOP_MOVERS -> base.sortedByDescending { abs(it.changePercent) }
                HotStockFilter.VOLUME_SURGE -> base.sortedByDescending { it.volumeSpikeRatio }
                else -> base.sortedWith(
                    compareByDescending<IntradayAssetAnalysis> { it.hotScore }
                        .thenByDescending { abs(it.changePercent) }
                )
            }
        }

    val filteredIntradayNews: List<MarketNewsItem>
        get() = intradayNews.filter { item ->
            when (selectedNewsFilter) {
                NewsFilter.ALL -> true
                NewsFilter.BULLISH -> item.sentiment == NewsSentiment.BULLISH
                NewsFilter.BEARISH -> item.sentiment == NewsSentiment.BEARISH
                NewsFilter.NIFTY -> item.tags.any {
                    it.equals("NIFTY", ignoreCase = true) ||
                        it.equals("BANKNIFTY", ignoreCase = true) ||
                        it.equals("SENSEX", ignoreCase = true)
                } || item.title.contains("nifty", ignoreCase = true) ||
                    item.title.contains("sensex", ignoreCase = true)
            }
        }
    val filteredLongTermStocks: List<LongTermStockAnalysis>
        get() {
            val base = longTermStocks.filter { stock ->
                when (selectedLongTermFilter) {
                    LongTermFilter.ALL -> true
                    LongTermFilter.STRONG_BUY -> stock.verdict == LongTermVerdict.STRONG_BUY
                    LongTermFilter.BUY_DIPS -> stock.verdict == LongTermVerdict.BUY_ON_DIPS
                    LongTermFilter.SELL_EXIT -> stock.verdict == LongTermVerdict.SELL_EXIT ||
                        stock.verdict == LongTermVerdict.BOOK_PROFIT
                    LongTermFilter.NEAR_200DMA -> stock.distanceFrom200DmaPercent in -6.0..8.0
                    LongTermFilter.TOP_CAGR -> stock.twoYearCagrPercent >= 12.0
                }
            }
            return when (selectedLongTermFilter) {
                LongTermFilter.TOP_CAGR -> base.sortedByDescending { it.twoYearCagrPercent }
                LongTermFilter.NEAR_200DMA -> base.sortedBy { abs(it.distanceFrom200DmaPercent) }
                else -> base.sortedByDescending { it.convictionScore }
            }
        }

    val filteredUnder50Stocks: List<Under50StockOpportunity>
        get() {
            val base = under50Stocks.filter { stock ->
                when (selectedUnder50Filter) {
                    Under50Filter.STRICT_UNDER_50 -> stock.lastPrice <= 50.0
                    Under50Filter.TOP_3_4M_BOOM -> stock.lastPrice <= 50.0 && stock.boomScore3To4M >= 55
                    Under50Filter.BEST_LONG_HOLD -> stock.lastPrice <= 50.0 && stock.longTermHoldScore >= 52
                    Under50Filter.BREAKOUT_READY -> stock.lastPrice <= 50.0 &&
                        (stock.stage == BreakoutStage.COILED_BREAKOUT || stock.stage == BreakoutStage.EARLY_MOMENTUM)
                    Under50Filter.ALL_LOW_PRICE -> stock.lastPrice <= 65.0
                }
            }
            return when (selectedUnder50Filter) {
                Under50Filter.TOP_3_4M_BOOM -> base.sortedByDescending { it.boomScore3To4M }
                Under50Filter.BEST_LONG_HOLD -> base.sortedByDescending { it.longTermHoldScore }
                else -> base.sortedByDescending { it.combinedScore }
            }
        }

    val filteredPennyStocks: List<PennyStockOpportunity>
        get() {
            val base = pennyStocks.filter { stock ->
                when (selectedPennyFilter) {
                    PennyStockFilter.UNDER_20 -> stock.lastPrice <= 20.0
                    PennyStockFilter.UNDER_10 -> stock.lastPrice <= 10.0
                    PennyStockFilter.DAYS_SPIKE -> stock.daysBoomScore >= 58 ||
                        stock.signal == PennyBoomSignal.IMMINENT_BREAKOUT
                    PennyStockFilter.MONTHS_BOOM -> stock.monthsBoomScore >= 55 ||
                        stock.signal == PennyBoomSignal.SWING_ACCUMULATE
                    PennyStockFilter.VOLUME_BLAST -> stock.volumeBlastRatio3D >= 1.25
                    PennyStockFilter.ALL_PENNY -> stock.lastPrice <= 30.0
                }
            }
            return when (selectedPennyFilter) {
                PennyStockFilter.DAYS_SPIKE -> base.sortedByDescending { it.daysBoomScore }
                PennyStockFilter.MONTHS_BOOM -> base.sortedByDescending { it.monthsBoomScore }
                PennyStockFilter.VOLUME_BLAST -> base.sortedByDescending { it.volumeBlastRatio3D }
                else -> base.sortedByDescending { it.overallScore }
            }
        }
}

class IpoPulseViewModel(
    private val repository: IpoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(IpoPulseUiState())
    val uiState: StateFlow<IpoPulseUiState> = _uiState.asStateFlow()

    private var hasSeededCalculatorFromLive = false
    private var lastIntradayFetchMillis: Long = 0L
    private var lastLongTermFetchMillis: Long = 0L
    private var lastUnder50FetchMillis: Long = 0L
    private var lastPennyFetchMillis: Long = 0L
    private var lastMacroFetchMillis: Long = 0L
    private var stockSearchJob: Job? = null
    private var lastDeepDiveRequest: Triple<String, String, String>? = null
    private var lastDeepDiveSector: String = "Equity"

    init {
        observePreferences()
        loadInitialAndPoll()
        loadIntradayAndPoll()
        refreshMacroIntelligence(isManual = false)
        refreshLongTermScanner(isManual = false)
        refreshUnder50Scanner(isManual = false)
        refreshPennyBoomScanner(isManual = false)
    }

    private fun observePreferences() {
        viewModelScope.launch {
            repository.watchlistIdsFlow.collect { ids ->
                _uiState.update { it.copy(watchlistIds = ids) }
            }
        }
        viewModelScope.launch {
            repository.defaultStcgTaxFlow.collect { taxEnabled ->
                _uiState.update { state ->
                    val updated = state.calculatorInput.copy(applyStcgTax = taxEnabled)
                    state.copy(
                        calculatorInput = updated,
                        calculatorResult = IpoProfitCalculator.calculate(updated)
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.strategyPlansFlow.collect { plans ->
                _uiState.update { it.copy(savedStrategyPlans = plans) }
            }
        }
        viewModelScope.launch {
            repository.savedStocksFlow.collect { entries ->
                val prevSymbols = _uiState.value.savedStockEntries.map { it.yahooSymbol.uppercase() }
                val newSymbols = entries.map { it.yahooSymbol.uppercase() }
                _uiState.update { state ->
                    val kept = state.myStockAnalyses.filter { item ->
                        entries.any {
                            it.yahooSymbol.equals(item.entry.yahooSymbol, ignoreCase = true) ||
                                it.shortSymbol.equals(item.longTerm.symbol, ignoreCase = true)
                        }
                    }
                    state.copy(
                        savedStockEntries = entries,
                        myStockAnalyses = kept,
                        myStocksState = if (entries.isEmpty()) MyStocksLoadState.Empty else state.myStocksState
                    )
                }
                if (entries.isNotEmpty() && (prevSymbols != newSymbols || _uiState.value.myStockAnalyses.isEmpty())) {
                    refreshMyStocks(entries = entries)
                }
            }
        }
    }

    private fun loadInitialAndPoll() {
        viewModelScope.launch {
            val cached = repository.getCachedSnapshot()
            if (cached != null && cached.ipos.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(
                        allIpos = cached.ipos,
                        feedState = FeedLoadState.Ready(
                            sourceName = cached.sourceName,
                            fetchedAtMillis = cached.fetchedAtMillis,
                            isFromCache = true,
                            totalTrackedCount = cached.totalTrackedCount
                        )
                    )
                }
            }
            refreshLiveFeed(isManual = false)

            // Live auto-refresh loop every 90 seconds while ViewModel is alive
            while (isActive) {
                delay(90_000L)
                refreshLiveFeed(isManual = false)
            }
        }
    }

    fun refreshLiveFeed(isManual: Boolean = true) {
        refreshMacroIntelligence(isManual = isManual)
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isRefreshing = true,
                    feedState = if (state.allIpos.isEmpty()) FeedLoadState.Loading else state.feedState
                )
            }

            repository.refreshLiveFeed()
                .onSuccess { snapshot ->
                    _uiState.update { state ->
                        val nextState = state.copy(
                            allIpos = snapshot.ipos,
                            isRefreshing = false,
                            feedState = FeedLoadState.Ready(
                                sourceName = snapshot.sourceName,
                                fetchedAtMillis = snapshot.fetchedAtMillis,
                                isFromCache = false,
                                totalTrackedCount = snapshot.totalTrackedCount,
                                warningBanner = null
                            )
                        )
                        if (!hasSeededCalculatorFromLive && state.calculatorInput.selectedIpoId == null) {
                            val featured = snapshot.ipos
                                .filter { it.priceMax > 0.0 && it.lotSize > 0 }
                                .sortedWith(
                                    compareBy<IpoItem> { it.status.sortOrder }
                                        .thenByDescending { it.gmpPercent }
                                )
                                .firstOrNull()
                            if (featured != null) {
                                hasSeededCalculatorFromLive = true
                                applyIpoToCalculatorState(nextState, featured, switchTab = false)
                            } else {
                                nextState
                            }
                        } else {
                            val currentId = state.calculatorInput.selectedIpoId
                            val refreshedIpo = currentId?.let { id -> snapshot.ipos.firstOrNull { it.id == id } }
                            if (refreshedIpo != null && isManual) {
                                val updatedInput = state.calculatorInput.copy(
                                    gmp = refreshedIpo.gmp,
                                    categorySubscription = refreshedIpo.subscriptionTotal
                                        ?: state.calculatorInput.categorySubscription
                                )
                                nextState.copy(
                                    calculatorInput = updatedInput,
                                    calculatorResult = IpoProfitCalculator.calculate(updatedInput)
                                )
                            } else {
                                nextState
                            }
                        }
                    }
                }
                .onFailure { error ->
                    _uiState.update { state ->
                        if (state.allIpos.isNotEmpty()) {
                            val currentReady = state.feedState as? FeedLoadState.Ready
                            state.copy(
                                isRefreshing = false,
                                feedState = FeedLoadState.Ready(
                                    sourceName = currentReady?.sourceName ?: "Cached Live Feed",
                                    fetchedAtMillis = currentReady?.fetchedAtMillis ?: 0L,
                                    isFromCache = true,
                                    totalTrackedCount = state.allIpos.size,
                                    warningBanner = "Live refresh failed — showing last synced snapshot."
                                )
                            )
                        } else {
                            state.copy(
                                isRefreshing = false,
                                feedState = FeedLoadState.Error(
                                    message = error.message ?: "Unable to connect to live IPO GMP feeds."
                                )
                            )
                        }
                    }
                }
        }
    }

    private fun loadIntradayAndPoll() {
        viewModelScope.launch {
            refreshIntradayDesk(isManual = false)
            while (isActive) {
                delay(60_000L)
                if (_uiState.value.currentDestination == AppDestination.INTRADAY) {
                    refreshIntradayDesk(isManual = false)
                }
            }
        }
    }

    fun refreshIntradayDesk(isManual: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { state ->
                val hasData = state.intradayIndices.isNotEmpty() ||
                    state.hotIntradayStocks.isNotEmpty() ||
                    state.intradayNews.isNotEmpty()
                state.copy(
                    isRefreshingIntraday = true,
                    intradayState = if (!hasData) IntradayLoadState.Loading else state.intradayState
                )
            }

            repository.refreshIntradayDesk()
                .onSuccess { snapshot ->
                    lastIntradayFetchMillis = snapshot.fetchedAtMillis
                    _uiState.update { state ->
                        state.copy(
                            isRefreshingIntraday = false,
                            intradayIndices = snapshot.indices.ifEmpty { state.intradayIndices },
                            hotIntradayStocks = snapshot.hotStocks.ifEmpty { state.hotIntradayStocks },
                            intradayNews = snapshot.news.ifEmpty { state.intradayNews },
                            intradayState = IntradayLoadState.Ready(
                                fetchedAtMillis = snapshot.fetchedAtMillis,
                                warningBanner = null
                            )
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { state ->
                        val hasData = state.intradayIndices.isNotEmpty() ||
                            state.hotIntradayStocks.isNotEmpty() ||
                            state.intradayNews.isNotEmpty()
                        if (hasData) {
                            val currentReady = state.intradayState as? IntradayLoadState.Ready
                            state.copy(
                                isRefreshingIntraday = false,
                                intradayState = IntradayLoadState.Ready(
                                    fetchedAtMillis = currentReady?.fetchedAtMillis ?: lastIntradayFetchMillis,
                                    warningBanner = "Live intraday refresh failed — showing last synced prices & headlines."
                                )
                            )
                        } else {
                            state.copy(
                                isRefreshingIntraday = false,
                                intradayState = IntradayLoadState.Error(
                                    message = error.message
                                        ?: "Unable to load live Nifty/NSE intraday quotes or news."
                                )
                            )
                        }
                    }
                }
        }
    }

    fun refreshMacroIntelligence(isManual: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!isManual && lastMacroFetchMillis > 0L && now - lastMacroFetchMillis < 120_000L) {
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingMacro = true) }
            repository.refreshMacroIntelligence()
                .onSuccess { snapshot ->
                    lastMacroFetchMillis = snapshot.fetchedAtMillis
                    _uiState.update { state ->
                        state.copy(
                            macroSnapshot = snapshot,
                            isRefreshingMacro = false
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isRefreshingMacro = false) }
                }
        }
    }

    fun refreshMarketAnalyzer(isManual: Boolean = true) {
        refreshMacroIntelligence(isManual = isManual)
        refreshIntradayDesk(isManual = isManual)
        refreshLongTermScanner(isManual = isManual)
        refreshUnder50Scanner(isManual = isManual)
        refreshPennyBoomScanner(isManual = isManual)
        val saved = _uiState.value.savedStockEntries
        if (saved.isNotEmpty()) {
            refreshMyStocks(entries = saved)
        }
    }

    fun refreshMyStocks(entries: List<SavedStockEntry> = _uiState.value.savedStockEntries) {
        if (entries.isEmpty()) {
            _uiState.update {
                it.copy(
                    isRefreshingMyStocks = false,
                    myStockAnalyses = emptyList(),
                    myStocksState = MyStocksLoadState.Empty
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isRefreshingMyStocks = true,
                    myStocksState = if (state.myStockAnalyses.isEmpty()) MyStocksLoadState.Loading else state.myStocksState
                )
            }
            repository.analyzeSavedStocks(entries)
                .onSuccess { list ->
                    val now = System.currentTimeMillis()
                    _uiState.update { state ->
                        state.copy(
                            isRefreshingMyStocks = false,
                            myStockAnalyses = list,
                            myStocksState = MyStocksLoadState.Ready(
                                fetchedAtMillis = now,
                                warningBanner = null
                            )
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { state ->
                        if (state.myStockAnalyses.isNotEmpty()) {
                            val current = state.myStocksState as? MyStocksLoadState.Ready
                            state.copy(
                                isRefreshingMyStocks = false,
                                myStocksState = MyStocksLoadState.Ready(
                                    fetchedAtMillis = current?.fetchedAtMillis ?: System.currentTimeMillis(),
                                    warningBanner = "Could not refresh some saved stocks — showing last predictions."
                                )
                            )
                        } else {
                            state.copy(
                                isRefreshingMyStocks = false,
                                myStocksState = MyStocksLoadState.Error(
                                    message = err.message ?: "Unable to fetch predictions for your stocks."
                                )
                            )
                        }
                    }
                }
        }
    }

    fun addSearchResultToMyStocks(result: StockSearchResult) {
        clearStockSearch()
        val entry = SavedStockEntry(
            yahooSymbol = result.yahooSymbol,
            shortSymbol = result.shortSymbol,
            companyName = result.companyName,
            sectorOrTag = result.sectorOrType
        )
        addSavedStockEntry(entry, switchToMyStocks = true)
    }

    fun addDirectStockToMyStocks() {
        val raw = _uiState.value.stockSearchQuery.trim()
        if (raw.isBlank()) return
        val firstMatch = _uiState.value.stockSearchResults.firstOrNull()
        if (firstMatch != null) {
            addSearchResultToMyStocks(firstMatch)
        } else {
            val clean = raw.uppercase(java.util.Locale.US).replace(" ", "")
            val yahoo = if (clean.contains(".") || clean.startsWith("^")) clean else "$clean.NS"
            clearStockSearch()
            addSavedStockEntry(
                entry = SavedStockEntry(
                    yahooSymbol = yahoo,
                    shortSymbol = clean.substringBefore("."),
                    companyName = clean.substringBefore("."),
                    sectorOrTag = "Custom Stock"
                ),
                switchToMyStocks = true
            )
        }
    }

    fun addSavedStockEntry(entry: SavedStockEntry, switchToMyStocks: Boolean = false) {
        if (switchToMyStocks) {
            _uiState.update { it.copy(selectedIntradaySubTab = IntradaySubTab.MY_STOCKS) }
        }
        viewModelScope.launch {
            repository.addSavedStock(entry)
        }
    }

    fun removeSavedStock(yahooSymbol: String) {
        viewModelScope.launch {
            repository.removeSavedStock(yahooSymbol)
        }
    }

    fun toggleSavedStockFromReport(report: DualHorizonStockReport) {
        val existing = _uiState.value.savedStockEntries.firstOrNull {
            it.yahooSymbol.equals(report.yahooSymbol, ignoreCase = true) ||
                it.shortSymbol.equals(report.symbol, ignoreCase = true)
        }
        if (existing != null) {
            removeSavedStock(existing.yahooSymbol)
        } else {
            addSavedStockEntry(
                entry = SavedStockEntry(
                    yahooSymbol = report.yahooSymbol,
                    shortSymbol = report.symbol,
                    companyName = report.displayName,
                    sectorOrTag = report.sectorOrTag
                ),
                switchToMyStocks = false
            )
        }
    }

    fun openMyStockDeepDive(item: MySavedStockAnalysis) {
        openLongTermDeepDive(item.longTerm)
    }

    fun refreshPennyBoomScanner(isManual: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isRefreshingPenny = true,
                    pennyState = if (state.pennyStocks.isEmpty()) PennyLoadState.Loading else state.pennyState
                )
            }
            repository.refreshPennyBoomScanner()
                .onSuccess { list ->
                    val now = System.currentTimeMillis()
                    lastPennyFetchMillis = now
                    _uiState.update { state ->
                        state.copy(
                            isRefreshingPenny = false,
                            pennyStocks = list,
                            pennyState = PennyLoadState.Ready(
                                fetchedAtMillis = now,
                                warningBanner = null
                            )
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { state ->
                        if (state.pennyStocks.isNotEmpty()) {
                            val current = state.pennyState as? PennyLoadState.Ready
                            state.copy(
                                isRefreshingPenny = false,
                                pennyState = PennyLoadState.Ready(
                                    fetchedAtMillis = current?.fetchedAtMillis ?: lastPennyFetchMillis,
                                    warningBanner = "Penny scanner refresh failed — showing last synced stocks."
                                )
                            )
                        } else {
                            state.copy(
                                isRefreshingPenny = false,
                                pennyState = PennyLoadState.Error(
                                    message = err.message ?: "Unable to load live NSE penny stocks."
                                )
                            )
                        }
                    }
                }
        }
    }

    fun selectPennyFilter(filter: PennyStockFilter) {
        _uiState.update { it.copy(selectedPennyFilter = filter) }
    }

    fun openPennyDeepDive(stock: PennyStockOpportunity) {
        openLongTermDeepDive(stock.longTermAnalysis)
    }

    fun refreshUnder50Scanner(isManual: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isRefreshingUnder50 = true,
                    under50State = if (state.under50Stocks.isEmpty()) Under50LoadState.Loading else state.under50State
                )
            }
            repository.refreshUnder50Scanner()
                .onSuccess { list ->
                    val now = System.currentTimeMillis()
                    lastUnder50FetchMillis = now
                    _uiState.update { state ->
                        state.copy(
                            isRefreshingUnder50 = false,
                            under50Stocks = list,
                            under50State = Under50LoadState.Ready(
                                fetchedAtMillis = now,
                                warningBanner = null
                            )
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { state ->
                        if (state.under50Stocks.isNotEmpty()) {
                            val current = state.under50State as? Under50LoadState.Ready
                            state.copy(
                                isRefreshingUnder50 = false,
                                under50State = Under50LoadState.Ready(
                                    fetchedAtMillis = current?.fetchedAtMillis ?: lastUnder50FetchMillis,
                                    warningBanner = "Under-₹50 refresh failed — showing last synced stocks."
                                )
                            )
                        } else {
                            state.copy(
                                isRefreshingUnder50 = false,
                                under50State = Under50LoadState.Error(
                                    message = err.message ?: "Unable to load live Under-₹50 NSE stocks."
                                )
                            )
                        }
                    }
                }
        }
    }

    fun selectUnder50Filter(filter: Under50Filter) {
        _uiState.update { it.copy(selectedUnder50Filter = filter) }
    }

    fun openUnder50DeepDive(stock: Under50StockOpportunity) {
        openLongTermDeepDive(stock.longTermAnalysis)
    }

    fun refreshLongTermScanner(isManual: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isRefreshingLongTerm = true,
                    longTermState = if (state.longTermStocks.isEmpty()) LongTermLoadState.Loading else state.longTermState
                )
            }
            repository.refreshLongTermScanner()
                .onSuccess { list ->
                    val now = System.currentTimeMillis()
                    lastLongTermFetchMillis = now
                    _uiState.update { state ->
                        state.copy(
                            isRefreshingLongTerm = false,
                            longTermStocks = list,
                            longTermState = LongTermLoadState.Ready(
                                fetchedAtMillis = now,
                                warningBanner = null
                            )
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { state ->
                        if (state.longTermStocks.isNotEmpty()) {
                            val current = state.longTermState as? LongTermLoadState.Ready
                            state.copy(
                                isRefreshingLongTerm = false,
                                longTermState = LongTermLoadState.Ready(
                                    fetchedAtMillis = current?.fetchedAtMillis ?: lastLongTermFetchMillis,
                                    warningBanner = "1-2Y refresh failed — showing last synced stocks."
                                )
                            )
                        } else {
                            state.copy(
                                isRefreshingLongTerm = false,
                                longTermState = LongTermLoadState.Error(
                                    message = err.message ?: "Unable to fetch 2-year stock data."
                                )
                            )
                        }
                    }
                }
        }
    }

    fun selectLongTermFilter(filter: LongTermFilter) {
        _uiState.update { it.copy(selectedLongTermFilter = filter) }
    }

    fun updateStockSearchQuery(query: String) {
        _uiState.update { it.copy(stockSearchQuery = query) }
        stockSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(stockSearchResults = emptyList(), isSearchingStocks = false) }
            return
        }
        stockSearchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingStocks = true) }
            delay(320L)
            repository.searchStocks(trimmed)
                .onSuccess { results ->
                    _uiState.update { it.copy(stockSearchResults = results, isSearchingStocks = false) }
                }
                .onFailure {
                    _uiState.update { it.copy(isSearchingStocks = false) }
                }
        }
    }

    fun clearStockSearch() {
        stockSearchJob?.cancel()
        _uiState.update {
            it.copy(
                stockSearchQuery = "",
                stockSearchResults = emptyList(),
                isSearchingStocks = false
            )
        }
    }

    fun submitDirectStockLookup() {
        val raw = _uiState.value.stockSearchQuery.trim()
        if (raw.isBlank()) return
        val firstMatch = _uiState.value.stockSearchResults.firstOrNull()
        if (firstMatch != null) {
            openSearchResultDeepDive(firstMatch)
        } else {
            val clean = raw.uppercase(java.util.Locale.US).replace(" ", "")
            launchStockDeepDive(
                yahooSymbol = clean,
                shortSymbol = clean.substringBefore("."),
                displayName = clean,
                sectorOrTag = "Live Lookup",
                initialTab = DeepDiveHorizonTab.LONG_TERM_1_2Y
            )
        }
    }

    fun openSearchResultDeepDive(result: StockSearchResult) {
        clearStockSearch()
        launchStockDeepDive(
            yahooSymbol = result.yahooSymbol,
            shortSymbol = result.shortSymbol,
            displayName = result.companyName,
            sectorOrTag = result.sectorOrType,
            initialTab = DeepDiveHorizonTab.LONG_TERM_1_2Y
        )
    }

    fun openLongTermDeepDive(stock: LongTermStockAnalysis) {
        val matchingIntraday = _uiState.value.hotIntradayStocks.firstOrNull {
            it.symbol.equals(stock.symbol, ignoreCase = true)
        }
        if (matchingIntraday != null) {
            lastDeepDiveRequest = Triple(stock.yahooSymbol, stock.symbol, stock.displayName)
            lastDeepDiveSector = stock.sectorOrTag
            _uiState.update {
                it.copy(
                    deepDiveInitialTab = DeepDiveHorizonTab.LONG_TERM_1_2Y,
                    deepDiveState = StockDeepDiveState.Ready(
                        DualHorizonStockReport(
                            yahooSymbol = stock.yahooSymbol,
                            symbol = stock.symbol,
                            displayName = stock.displayName,
                            sectorOrTag = stock.sectorOrTag,
                            longTerm = stock,
                            intraday = matchingIntraday,
                            fetchedAtMillis = System.currentTimeMillis()
                        )
                    )
                )
            }
        } else {
            launchStockDeepDive(
                yahooSymbol = stock.yahooSymbol,
                shortSymbol = stock.symbol,
                displayName = stock.displayName,
                sectorOrTag = stock.sectorOrTag,
                initialTab = DeepDiveHorizonTab.LONG_TERM_1_2Y
            )
        }
    }

    fun openIntradayDeepDive(asset: IntradayAssetAnalysis) {
        val matchingLongTerm = _uiState.value.longTermStocks.firstOrNull {
            it.symbol.equals(asset.symbol, ignoreCase = true)
        }
        val yahooSym = asset.yahooSymbol.ifBlank { "${asset.symbol}.NS" }
        if (matchingLongTerm != null) {
            lastDeepDiveRequest = Triple(yahooSym, asset.symbol, asset.displayName)
            lastDeepDiveSector = asset.sectorOrTag
            _uiState.update {
                it.copy(
                    deepDiveInitialTab = DeepDiveHorizonTab.INTRADAY_INDICATORS,
                    deepDiveState = StockDeepDiveState.Ready(
                        DualHorizonStockReport(
                            yahooSymbol = yahooSym,
                            symbol = asset.symbol,
                            displayName = asset.displayName,
                            sectorOrTag = asset.sectorOrTag,
                            longTerm = matchingLongTerm,
                            intraday = asset,
                            fetchedAtMillis = System.currentTimeMillis()
                        )
                    )
                )
            }
        } else {
            launchStockDeepDive(
                yahooSymbol = yahooSym,
                shortSymbol = asset.symbol,
                displayName = asset.displayName,
                sectorOrTag = asset.sectorOrTag,
                initialTab = DeepDiveHorizonTab.INTRADAY_INDICATORS
            )
        }
    }

    private fun launchStockDeepDive(
        yahooSymbol: String,
        shortSymbol: String,
        displayName: String,
        sectorOrTag: String,
        initialTab: DeepDiveHorizonTab
    ) {
        lastDeepDiveRequest = Triple(yahooSymbol, shortSymbol, displayName)
        lastDeepDiveSector = sectorOrTag
        _uiState.update {
            it.copy(
                deepDiveInitialTab = initialTab,
                deepDiveState = StockDeepDiveState.Loading(displayLabel = shortSymbol.ifBlank { yahooSymbol })
            )
        }
        viewModelScope.launch {
            repository.analyzeStockDualHorizon(
                yahooSymbol = yahooSymbol,
                shortSymbol = shortSymbol,
                displayName = displayName,
                sectorOrTag = sectorOrTag
            ).onSuccess { report ->
                _uiState.update {
                    it.copy(deepDiveState = StockDeepDiveState.Ready(report))
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        deepDiveState = StockDeepDiveState.Error(
                            displayLabel = shortSymbol.ifBlank { yahooSymbol },
                            message = err.message ?: "Unable to fetch live stock analysis."
                        )
                    )
                }
            }
        }
    }

    fun retryStockDeepDive() {
        val req = lastDeepDiveRequest ?: return
        launchStockDeepDive(
            yahooSymbol = req.first,
            shortSymbol = req.second,
            displayName = req.third,
            sectorOrTag = lastDeepDiveSector,
            initialTab = _uiState.value.deepDiveInitialTab
        )
    }

    fun dismissStockDeepDive() {
        _uiState.update { it.copy(deepDiveState = StockDeepDiveState.Hidden) }
    }

    fun selectIntradaySubTab(tab: IntradaySubTab) {
        _uiState.update { it.copy(selectedIntradaySubTab = tab) }
    }

    fun selectHotStockFilter(filter: HotStockFilter) {
        _uiState.update { it.copy(selectedHotStockFilter = filter) }
    }

    fun selectNewsFilter(filter: NewsFilter) {
        _uiState.update { it.copy(selectedNewsFilter = filter) }
    }

    fun updateIntradaySearchQuery(query: String) {
        _uiState.update { it.copy(intradaySearchQuery = query) }
    }

    fun selectDestination(destination: AppDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
        if (destination == AppDestination.INTRADAY) {
            val stale = System.currentTimeMillis() - lastIntradayFetchMillis > 45_000L
            val inError = _uiState.value.intradayState is IntradayLoadState.Error
            if ((stale || inError) && !_uiState.value.isRefreshingIntraday) {
                refreshIntradayDesk(isManual = false)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectFilter(filter: IpoFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun selectSort(sort: IpoSortOption) {
        _uiState.update { it.copy(selectedSort = sort) }
    }

    fun openIpoDetail(ipo: IpoItem) {
        _uiState.update { it.copy(selectedIpoForDetail = ipo) }
    }

    fun dismissIpoDetail() {
        _uiState.update { it.copy(selectedIpoForDetail = null) }
    }

    fun toggleWatchlist(ipoId: String) {
        viewModelScope.launch {
            repository.toggleWatchlist(ipoId)
        }
    }

    // --- Listing-Day Strategy & Per-IPO Target Management ---

    fun updateStrategySearchQuery(query: String) {
        _uiState.update { it.copy(strategySearchQuery = query) }
    }

    fun selectStrategyFilter(filter: StrategyFilter) {
        _uiState.update { it.copy(selectedStrategyFilter = filter) }
    }

    fun openStrategyForIpo(ipo: IpoItem) {
        val existing = _uiState.value.savedStrategyPlans[ipo.id]
        val planToEdit = existing ?: ListingStrategyEngine.generateDefaultPlan(ipo)
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.STRATEGY,
                selectedIpoForDetail = null,
                editingStrategyPlan = planToEdit,
                editingStrategyLiveGmp = ipo.gmp
            )
        }
    }

    fun openStrategyEditor(strategy: ResolvedIpoStrategy) {
        _uiState.update {
            it.copy(
                editingStrategyPlan = strategy.plan,
                editingStrategyLiveGmp = strategy.liveGmp
            )
        }
    }

    fun openNewCustomStrategyEditor() {
        val uniqueId = "custom_${System.currentTimeMillis()}"
        val template = CustomIpoStrategyPlan(
            ipoId = uniqueId,
            ipoName = "",
            board = IpoBoard.MAINBOARD,
            stance = ListingStance.PARTIAL_BOOK_AND_TRAIL,
            entryPrice = 250.0,
            lotSize = 60,
            allottedLots = 1,
            target1Price = 310.0,
            target2Price = 360.0,
            stopLossPrice = 240.0,
            bookAtOpenPercent = 50,
            trailingStopPercent = 7.0,
            notes = "",
            isCustomIpoEntry = true
        )
        _uiState.update {
            it.copy(
                editingStrategyPlan = template,
                editingStrategyLiveGmp = null
            )
        }
    }

    fun dismissStrategyEditor() {
        _uiState.update {
            it.copy(
                editingStrategyPlan = null,
                editingStrategyLiveGmp = null
            )
        }
    }

    fun saveStrategyPlan(plan: CustomIpoStrategyPlan) {
        val cleanName = plan.ipoName.trim().ifBlank { "Custom IPO" }
        val normalized = plan.copy(
            ipoName = cleanName,
            entryPrice = plan.entryPrice.coerceAtLeast(1.0),
            lotSize = plan.lotSize.coerceAtLeast(1),
            allottedLots = plan.allottedLots.coerceAtLeast(1),
            target1Price = plan.target1Price.coerceAtLeast(1.0),
            target2Price = plan.target2Price.coerceAtLeast(1.0),
            stopLossPrice = plan.stopLossPrice.coerceAtLeast(1.0),
            bookAtOpenPercent = plan.bookAtOpenPercent.coerceIn(0, 100),
            trailingStopPercent = plan.trailingStopPercent.coerceIn(1.0, 25.0)
        )
        viewModelScope.launch {
            repository.saveStrategyPlan(normalized)
        }
        _uiState.update {
            it.copy(
                editingStrategyPlan = null,
                editingStrategyLiveGmp = null
            )
        }
    }

    fun resetOrDeleteStrategyPlan(ipoId: String) {
        viewModelScope.launch {
            repository.removeStrategyPlan(ipoId)
        }
        _uiState.update {
            it.copy(
                editingStrategyPlan = null,
                editingStrategyLiveGmp = null
            )
        }
    }

    fun toggleStrategyChecklistStep(strategy: ResolvedIpoStrategy, stepId: String) {
        val currentSteps = strategy.plan.completedStepIds
        val nextSteps = if (stepId in currentSteps) currentSteps - stepId else currentSteps + stepId
        val updatedPlan = strategy.plan.copy(completedStepIds = nextSteps)
        viewModelScope.launch {
            repository.saveStrategyPlan(updatedPlan)
        }
    }

    fun loadStrategyIntoCalculator(strategy: ResolvedIpoStrategy) {
        val matchingLive = _uiState.value.allIpos.firstOrNull { it.id == strategy.ipoId }
        if (matchingLive != null) {
            loadIpoIntoCalculator(matchingLive)
        } else {
            val defaultTier = if (strategy.board == IpoBoard.SME) {
                SubscriptionTier.SME_RETAIL
            } else {
                SubscriptionTier.RETAIL
            }
            val minLots = IpoProfitCalculator.computeMinLotsForTier(
                defaultTier,
                strategy.plan.entryPrice,
                strategy.plan.lotSize
            )
            _uiState.update { state ->
                val updated = state.calculatorInput.copy(
                    selectedIpoId = null,
                    ipoName = strategy.ipoName,
                    board = strategy.board,
                    tier = defaultTier,
                    issuePrice = strategy.plan.entryPrice,
                    gmp = (strategy.plan.target1Price - strategy.plan.entryPrice),
                    lotSize = strategy.plan.lotSize,
                    lotsApplied = maxOf(minLots, strategy.plan.allottedLots)
                )
                state.copy(
                    currentDestination = AppDestination.CALCULATOR,
                    calculatorInput = updated,
                    calculatorResult = IpoProfitCalculator.calculate(updated)
                )
            }
        }
    }

    // --- Profit Calculator State ---

    fun loadIpoIntoCalculator(ipo: IpoItem) {
        hasSeededCalculatorFromLive = true
        _uiState.update { state ->
            applyIpoToCalculatorState(state, ipo, switchTab = true)
        }
    }

    fun switchToCustomCalculator() {
        _uiState.update { state ->
            val input = state.calculatorInput.copy(
                selectedIpoId = null,
                ipoName = "Custom IPO"
            )
            state.copy(
                currentDestination = AppDestination.CALCULATOR,
                calculatorInput = input,
                calculatorResult = IpoProfitCalculator.calculate(input)
            )
        }
    }

    fun updateCalculatorBoard(board: IpoBoard) {
        updateCalculatorInput { current ->
            val validTiers = SubscriptionTier.tiersForBoard(board)
            val nextTier = if (current.tier in validTiers) current.tier else validTiers.first()
            val minLots = IpoProfitCalculator.computeMinLotsForTier(nextTier, current.issuePrice, current.lotSize)
            current.copy(
                board = board,
                tier = nextTier,
                lotsApplied = minLots
            )
        }
    }

    fun updateCalculatorTier(tier: SubscriptionTier) {
        updateCalculatorInput { current ->
            val minLots = IpoProfitCalculator.computeMinLotsForTier(tier, current.issuePrice, current.lotSize)
            current.copy(
                tier = tier,
                lotsApplied = minLots,
                employeeDiscountPerShare = if (tier.supportsEmployeeDiscount) current.employeeDiscountPerShare else 0.0
            )
        }
    }

    fun updateIssuePrice(price: Double) {
        updateCalculatorInput { current ->
            val safePrice = price.coerceAtLeast(0.0)
            val minLots = IpoProfitCalculator.computeMinLotsForTier(current.tier, safePrice, current.lotSize)
            val maxLots = IpoProfitCalculator.computeMaxLotsForTier(current.tier, safePrice, current.lotSize)
            val adjustedLots = when {
                current.lotsApplied < minLots -> minLots
                maxLots != null && current.lotsApplied > maxLots -> maxLots
                else -> current.lotsApplied
            }
            current.copy(issuePrice = safePrice, lotsApplied = adjustedLots)
        }
    }

    fun updateGmp(gmp: Double) {
        updateCalculatorInput { it.copy(gmp = gmp) }
    }

    fun updateLotSize(lotSize: Int) {
        updateCalculatorInput { current ->
            val safeLotSize = lotSize.coerceAtLeast(1)
            val minLots = IpoProfitCalculator.computeMinLotsForTier(current.tier, current.issuePrice, safeLotSize)
            val maxLots = IpoProfitCalculator.computeMaxLotsForTier(current.tier, current.issuePrice, safeLotSize)
            val adjustedLots = when {
                current.lotsApplied < minLots -> minLots
                maxLots != null && current.lotsApplied > maxLots -> maxLots
                else -> current.lotsApplied
            }
            current.copy(lotSize = safeLotSize, lotsApplied = adjustedLots)
        }
    }

    fun updateLotsApplied(lots: Int) {
        updateCalculatorInput { it.copy(lotsApplied = lots.coerceIn(1, 500)) }
    }

    fun updatePanApplications(count: Int) {
        updateCalculatorInput { it.copy(panApplications = count.coerceIn(1, 15)) }
    }

    fun updateCategorySubscription(subscription: Double) {
        updateCalculatorInput { it.copy(categorySubscription = subscription.coerceIn(0.1, 2000.0)) }
    }

    fun updateEmployeeDiscount(discount: Double) {
        updateCalculatorInput { it.copy(employeeDiscountPerShare = discount.coerceAtLeast(0.0)) }
    }

    fun updateBrokerageCharges(charges: Double) {
        updateCalculatorInput { it.copy(brokerageCharges = charges.coerceAtLeast(0.0)) }
    }

    fun toggleStcgTax(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDefaultStcgTax(enabled)
        }
        updateCalculatorInput { it.copy(applyStcgTax = enabled) }
    }

    private fun updateCalculatorInput(transform: (ProfitCalculationInput) -> ProfitCalculationInput) {
        _uiState.update { state ->
            val updated = transform(state.calculatorInput)
            state.copy(
                calculatorInput = updated,
                calculatorResult = IpoProfitCalculator.calculate(updated)
            )
        }
    }

    private fun applyIpoToCalculatorState(
        state: IpoPulseUiState,
        ipo: IpoItem,
        switchTab: Boolean
    ): IpoPulseUiState {
        val defaultTier = if (ipo.board == IpoBoard.SME) {
            SubscriptionTier.SME_RETAIL
        } else {
            SubscriptionTier.RETAIL
        }
        val safePrice = if (ipo.priceMax > 0.0) ipo.priceMax else 100.0
        val safeLotSize = ipo.lotSize.coerceAtLeast(1)
        val minLots = IpoProfitCalculator.computeMinLotsForTier(defaultTier, safePrice, safeLotSize)

        val newInput = state.calculatorInput.copy(
            selectedIpoId = ipo.id,
            ipoName = ipo.name,
            board = ipo.board,
            tier = defaultTier,
            issuePrice = safePrice,
            gmp = ipo.gmp,
            lotSize = safeLotSize,
            lotsApplied = minLots,
            categorySubscription = ipo.subscriptionTotal?.coerceAtLeast(0.5) ?: 8.0,
            employeeDiscountPerShare = 0.0
        )
        return state.copy(
            currentDestination = if (switchTab) AppDestination.CALCULATOR else state.currentDestination,
            selectedIpoForDetail = null,
            calculatorInput = newInput,
            calculatorResult = IpoProfitCalculator.calculate(newInput)
        )
    }

    class Factory(private val repository: IpoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return IpoPulseViewModel(repository) as T
        }
    }
}
