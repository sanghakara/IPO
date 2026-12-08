package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.IpoRepository
import com.example.domain.IpoProfitCalculator
import com.example.domain.ListingStrategyEngine
import com.example.model.CustomIpoStrategyPlan
import com.example.model.HotStockFilter
import com.example.model.IntradayAssetAnalysis
import com.example.model.IntradaySubTab
import com.example.model.IpoBoard
import com.example.model.IpoFilter
import com.example.model.IpoItem
import com.example.model.IpoSortOption
import com.example.model.IpoStatus
import com.example.model.ListingStance
import com.example.model.MarketNewsItem
import com.example.model.NewsFilter
import com.example.model.NewsSentiment
import com.example.model.ProfitCalculationInput
import com.example.model.ProfitCalculationResult
import com.example.model.ResolvedIpoStrategy
import com.example.model.StrategyFilter
import com.example.model.SubscriptionTier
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
    val currentDestination: AppDestination = AppDestination.LIVE_FEED,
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
    val selectedIntradaySubTab: IntradaySubTab = IntradaySubTab.NIFTY_INDEX,
    val selectedHotStockFilter: HotStockFilter = HotStockFilter.ALL,
    val selectedNewsFilter: NewsFilter = NewsFilter.ALL,
    val intradaySearchQuery: String = ""
) {
    val activeUnlistedIpos: List<IpoItem>
        get() = allIpos.filter { it.status != IpoStatus.LISTED }

    val filteredIpos: List<IpoItem>
        get() {
            val query = searchQuery.trim()
            val base = activeUnlistedIpos.filter { ipo ->
                val matchesFilter = when (selectedFilter) {
                    IpoFilter.ALL -> true
                    IpoFilter.OPEN -> ipo.status == IpoStatus.OPEN
                    IpoFilter.UPCOMING -> ipo.status == IpoStatus.UPCOMING
                    IpoFilter.PENDING_LISTING -> ipo.status == IpoStatus.CLOSED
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
}

class IpoPulseViewModel(
    private val repository: IpoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(IpoPulseUiState())
    val uiState: StateFlow<IpoPulseUiState> = _uiState.asStateFlow()

    private var hasSeededCalculatorFromLive = false
    private var lastIntradayFetchMillis: Long = 0L

    init {
        observePreferences()
        loadInitialAndPoll()
        loadIntradayAndPoll()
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
