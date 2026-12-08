package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BreakoutStage
import com.example.model.HotStockFilter
import com.example.model.IntradayAssetAnalysis
import com.example.model.IntradaySubTab
import com.example.model.LongTermFilter
import com.example.model.LongTermStockAnalysis
import com.example.model.MySavedStockAnalysis
import com.example.model.NewsFilter
import com.example.model.PennyBoomSignal
import com.example.model.PennyStockFilter
import com.example.model.PennyStockOpportunity
import com.example.model.SavedStockEntry
import com.example.model.StockSearchResult
import com.example.model.Under50Filter
import com.example.model.Under50StockOpportunity
import com.example.ui.IntradayLoadState
import com.example.ui.IpoPulseUiState
import com.example.ui.LongTermLoadState
import com.example.ui.MyStocksLoadState
import com.example.ui.PennyLoadState
import com.example.ui.Under50LoadState
import com.example.ui.theme.LocalFinanceColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntradayDeskScreen(
    uiState: IpoPulseUiState,
    onRefresh: () -> Unit,
    onSelectSubTab: (IntradaySubTab) -> Unit,
    onSelectPennyFilter: (PennyStockFilter) -> Unit,
    onSelectUnder50Filter: (Under50Filter) -> Unit,
    onSelectLongTermFilter: (LongTermFilter) -> Unit,
    onSelectHotStockFilter: (HotStockFilter) -> Unit,
    onSelectNewsFilter: (NewsFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onAnyStockQueryChange: (String) -> Unit,
    onClearAnyStockQuery: () -> Unit,
    onSubmitAnyStockLookup: () -> Unit,
    onAddDirectStock: () -> Unit,
    onSelectSearchResult: (StockSearchResult) -> Unit,
    onAddSearchResult: (StockSearchResult) -> Unit,
    onQuickAddStock: (SavedStockEntry) -> Unit,
    onRemoveSavedStock: (String) -> Unit,
    onOpenMyStockDeepDive: (MySavedStockAnalysis) -> Unit,
    onOpenPennyDeepDive: (PennyStockOpportunity) -> Unit,
    onOpenUnder50DeepDive: (Under50StockOpportunity) -> Unit,
    onOpenLongTermDeepDive: (LongTermStockAnalysis) -> Unit,
    onOpenIntradayDeepDive: (IntradayAssetAnalysis) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    fun openExternalUrl(url: String) {
        if (url.isBlank()) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            // Gracefully ignore if no browser handles the URI
        }
    }

    val isRefreshingAny = uiState.isRefreshingIntraday ||
        uiState.isRefreshingLongTerm ||
        uiState.isRefreshingUnder50 ||
        uiState.isRefreshingPenny ||
        uiState.isRefreshingMyStocks

    Column(modifier = modifier.fillMaxSize()) {
        // Pinned Broker Header: Markets Bar + Live NIFTY/SENSEX Ticker + Search + Underlined Tabs
        BrokerMarketHeader(
            uiState = uiState,
            onRefresh = onRefresh,
            onSelectSubTab = onSelectSubTab,
            onAnyStockQueryChange = onAnyStockQueryChange,
            onClearAnyStockQuery = onClearAnyStockQuery,
            onSubmitAnyStockLookup = onSubmitAnyStockLookup,
            onAddDirectStock = onAddDirectStock,
            onSelectSearchResult = onSelectSearchResult,
            onAddSearchResult = onAddSearchResult
        )

        PullToRefreshBox(
            isRefreshing = isRefreshingAny,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .testTag("intraday_desk_list"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Sub-Tab Content
                    when (uiState.selectedIntradaySubTab) {
                        IntradaySubTab.MY_STOCKS -> {
                            val myWarning = (uiState.myStocksState as? MyStocksLoadState.Ready)?.warningBanner
                            if (myWarning != null) {
                                item(key = "my_stocks_warning") {
                                    WarningPillBanner(message = myWarning)
                                }
                            }

                            when (val myState = uiState.myStocksState) {
                                is MyStocksLoadState.Empty -> {
                                    item(key = "my_stocks_empty") {
                                        MyStocksEmptyCard(onQuickAddStock = onQuickAddStock)
                                    }
                                }

                                is MyStocksLoadState.Loading -> {
                                    item(key = "my_stocks_loading") {
                                        ScannerLoadingCard(
                                            title = "Analyzing Your Added Stocks…",
                                            subtitle = "Computing live Buy/Avoid verdict, 50/200 DMA, RSI, and 3M / 6M / 1Y / 2Y price predictions"
                                        )
                                    }
                                }

                                is MyStocksLoadState.Error -> {
                                    item(key = "my_stocks_error") {
                                        IntradayErrorCard(
                                            title = "Unable to Analyze Saved Stocks",
                                            message = myState.message,
                                            onRetry = onRefresh
                                        )
                                    }
                                }

                                is MyStocksLoadState.Ready -> {
                                    if (uiState.myStockAnalyses.isEmpty()) {
                                        item(key = "my_stocks_empty_ready") {
                                            MyStocksEmptyCard(onQuickAddStock = onQuickAddStock)
                                        }
                                    } else {
                                        items(
                                            items = uiState.myStockAnalyses,
                                            key = { "my_${it.entry.yahooSymbol}" }
                                        ) { item ->
                                            MySavedStockCard(
                                                item = item,
                                                onClick = { onOpenMyStockDeepDive(item) },
                                                onRemove = { onRemoveSavedStock(item.entry.yahooSymbol) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        IntradaySubTab.PENNY_BOOM -> {
                            val pennyWarning = (uiState.pennyState as? PennyLoadState.Ready)?.warningBanner
                            if (pennyWarning != null) {
                                item(key = "penny_warning") {
                                    WarningPillBanner(message = pennyWarning)
                                }
                            }

                            when (val pState = uiState.pennyState) {
                                is PennyLoadState.Loading -> {
                                    item(key = "penny_loading") {
                                        ScannerLoadingCard(
                                            title = "Scanning Live NSE Penny Stocks (≤ ₹30)…",
                                            subtitle = "Analyzing 3-day volume blasts, EMA 5/13 breakouts, 20-day range squeeze & 5-15D / 1-3M boom targets"
                                        )
                                    }
                                }

                                is PennyLoadState.Error -> {
                                    item(key = "penny_error") {
                                        IntradayErrorCard(
                                            title = "Penny Stock Scanner Unavailable",
                                            message = pState.message,
                                            onRetry = onRefresh
                                        )
                                    }
                                }

                                is PennyLoadState.Ready -> {
                                    item(key = "penny_summary") {
                                        val under20Count = uiState.pennyStocks.count { it.lastPrice <= 20.0 }
                                        val boomReadyCount = uiState.pennyStocks.count {
                                            it.signal == PennyBoomSignal.IMMINENT_BREAKOUT ||
                                                it.signal == PennyBoomSignal.SWING_ACCUMULATE
                                        }
                                        PennySummaryStrip(
                                            under20Count = under20Count,
                                            boomReadyCount = boomReadyCount,
                                            totalScanned = uiState.pennyStocks.size
                                        )
                                    }

                                    item(key = "penny_filters") {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(PennyStockFilter.entries) { filter ->
                                                BrokerFilterChip(
                                                    label = filter.label,
                                                    selected = uiState.selectedPennyFilter == filter,
                                                    onClick = { onSelectPennyFilter(filter) },
                                                    testTag = "penny_filter_${filter.name.lowercase(Locale.US)}"
                                                )
                                            }
                                        }
                                    }

                                    val filtered = uiState.filteredPennyStocks
                                    if (filtered.isEmpty()) {
                                        item(key = "penny_empty") {
                                            IntradayEmptySectionCard(
                                                title = "No penny stocks match this filter",
                                                subtitle = "Switch to Under ₹20 or All ≤ ₹30 to see all live NSE penny stock breakout setups.",
                                                onRetry = { onSelectPennyFilter(PennyStockFilter.ALL_PENNY) }
                                            )
                                        }
                                    } else {
                                        items(
                                            items = filtered,
                                            key = { "penny_${it.yahooSymbol}" }
                                        ) { stock ->
                                            PennyStockCard(
                                                stock = stock,
                                                onClick = { onOpenPennyDeepDive(stock) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        IntradaySubTab.UNDER_50 -> {
                            val u50Warning = (uiState.under50State as? Under50LoadState.Ready)?.warningBanner
                            if (u50Warning != null) {
                                item(key = "u50_warning") {
                                    WarningPillBanner(message = u50Warning)
                                }
                            }

                            when (val u50State = uiState.under50State) {
                                is Under50LoadState.Loading -> {
                                    item(key = "u50_loading") {
                                        ScannerLoadingCard(
                                            title = "Scanning Live NSE Stocks Under ₹50…",
                                            subtitle = "Analyzing 3-4 month breakout squeeze, volume surge, 50/200 DMA & long-term compounding durability"
                                        )
                                    }
                                }

                                is Under50LoadState.Error -> {
                                    item(key = "u50_error") {
                                        IntradayErrorCard(
                                            title = "Under-₹50 Scanner Unavailable",
                                            message = u50State.message,
                                            onRetry = onRefresh
                                        )
                                    }
                                }

                                is Under50LoadState.Ready -> {
                                    item(key = "u50_summary") {
                                        val strictCount = uiState.under50Stocks.count { it.lastPrice <= 50.0 }
                                        val breakoutCount = uiState.under50Stocks.count {
                                            it.lastPrice <= 50.0 &&
                                                (it.stage == BreakoutStage.COILED_BREAKOUT || it.stage == BreakoutStage.EARLY_MOMENTUM)
                                        }
                                        Under50SummaryStrip(
                                            strictUnder50Count = strictCount,
                                            breakoutReadyCount = breakoutCount,
                                            totalScanned = uiState.under50Stocks.size
                                        )
                                    }

                                    item(key = "u50_filters") {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(Under50Filter.entries) { filter ->
                                                BrokerFilterChip(
                                                    label = filter.label,
                                                    selected = uiState.selectedUnder50Filter == filter,
                                                    onClick = { onSelectUnder50Filter(filter) },
                                                    testTag = "u50_filter_${filter.name.lowercase(Locale.US)}"
                                                )
                                            }
                                        }
                                    }

                                    val filtered = uiState.filteredUnder50Stocks
                                    if (filtered.isEmpty()) {
                                        item(key = "u50_empty") {
                                            IntradayEmptySectionCard(
                                                title = "No Under-₹50 stocks match this filter",
                                                subtitle = "Switch to Under ₹50 or All ≤ ₹65 to view all live low-price breakout & long-term picks.",
                                                onRetry = { onSelectUnder50Filter(Under50Filter.STRICT_UNDER_50) }
                                            )
                                        }
                                    } else {
                                        items(
                                            items = filtered,
                                            key = { "u50_${it.yahooSymbol}" }
                                        ) { stock ->
                                            Under50StockCard(
                                                stock = stock,
                                                onClick = { onOpenUnder50DeepDive(stock) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        IntradaySubTab.LONG_TERM_1_2Y -> {
                            val ltWarning = (uiState.longTermState as? LongTermLoadState.Ready)?.warningBanner
                            if (ltWarning != null) {
                                item(key = "lt_warning") {
                                    WarningPillBanner(message = ltWarning)
                                }
                            }

                            when (val ltState = uiState.longTermState) {
                                is LongTermLoadState.Loading -> {
                                    item(key = "lt_loading") {
                                        ScannerLoadingCard(
                                            title = "Scanning 2-Year Daily History for Top NSE Stocks…",
                                            subtitle = "Computing 50/200 DMA, Golden Cross, 2Y CAGR, MACD, RSI(14), Drawdown & 1-2Y Buy/Sell targets"
                                        )
                                    }
                                }

                                is LongTermLoadState.Error -> {
                                    item(key = "lt_error") {
                                        IntradayErrorCard(
                                            title = "1-2Y Stock Scanner Unavailable",
                                            message = ltState.message,
                                            onRetry = onRefresh
                                        )
                                    }
                                }

                                is LongTermLoadState.Ready -> {
                                    item(key = "lt_filters") {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(LongTermFilter.entries) { filter ->
                                                BrokerFilterChip(
                                                    label = filter.label,
                                                    selected = uiState.selectedLongTermFilter == filter,
                                                    onClick = { onSelectLongTermFilter(filter) },
                                                    testTag = "lt_filter_${filter.name.lowercase(Locale.US)}"
                                                )
                                            }
                                        }
                                    }

                                    val filtered = uiState.filteredLongTermStocks
                                    if (filtered.isEmpty()) {
                                        item(key = "lt_empty") {
                                            IntradayEmptySectionCard(
                                                title = "No stocks in this 1-2Y filter",
                                                subtitle = "Switch back to All 1-2Y or search any NSE/US stock above to run a custom analysis.",
                                                onRetry = { onSelectLongTermFilter(LongTermFilter.ALL) }
                                            )
                                        }
                                    } else {
                                        items(
                                            items = filtered,
                                            key = { "lt_${it.yahooSymbol}" }
                                        ) { stock ->
                                            LongTermStockCard(
                                                stock = stock,
                                                onClick = { onOpenLongTermDeepDive(stock) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        IntradaySubTab.HOT_STOCKS, IntradaySubTab.NIFTY_INDEX, IntradaySubTab.LIVE_NEWS -> {
                            val warning = (uiState.intradayState as? IntradayLoadState.Ready)?.warningBanner
                            if (warning != null) {
                                item(key = "intraday_warning") {
                                    WarningPillBanner(message = warning)
                                }
                            }

                            when (val state = uiState.intradayState) {
                                is IntradayLoadState.Loading -> {
                                    item(key = "intraday_loading") {
                                        ScannerLoadingCard(
                                            title = "Scanning Nifty 50, Hot NSE Stocks & Market News…",
                                            subtitle = "Computing live 5-min Supertrend, VWAP, EMA 9/21, MACD, Bollinger, RSI(14) & Buy/Sell targets"
                                        )
                                    }
                                }

                                is IntradayLoadState.Error -> {
                                    item(key = "intraday_error") {
                                        IntradayErrorCard(
                                            title = "Live Intraday Feed Unavailable",
                                            message = state.message,
                                            onRetry = onRefresh
                                        )
                                    }
                                }

                                is IntradayLoadState.Ready -> {
                                    when (uiState.selectedIntradaySubTab) {
                                        IntradaySubTab.NIFTY_INDEX -> {
                                            if (uiState.intradayIndices.isEmpty()) {
                                                item(key = "indices_empty") {
                                                    IntradayEmptySectionCard(
                                                        title = "Index quotes unavailable right now",
                                                        subtitle = "Tap refresh to re-fetch live Nifty 50, Bank Nifty, and Sensex 5-minute charts.",
                                                        onRetry = onRefresh
                                                    )
                                                }
                                            } else {
                                                items(
                                                    items = uiState.intradayIndices,
                                                    key = { "idx_${it.symbol}" }
                                                ) { indexAsset ->
                                                    IndexBuySellCard(asset = indexAsset)
                                                }
                                            }
                                        }

                                        IntradaySubTab.HOT_STOCKS -> {
                                            item(key = "hot_stocks_search") {
                                                OutlinedTextField(
                                                    value = uiState.intradaySearchQuery,
                                                    onValueChange = onSearchChange,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("intraday_search_input"),
                                                    placeholder = {
                                                        Text(stringResource(R.string.search_intraday_placeholder))
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Search,
                                                            contentDescription = null
                                                        )
                                                    },
                                                    trailingIcon = {
                                                        if (uiState.intradaySearchQuery.isNotEmpty()) {
                                                            IconButton(
                                                                onClick = { onSearchChange("") },
                                                                modifier = Modifier.testTag("intraday_clear_search")
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Close,
                                                                    contentDescription = stringResource(R.string.clear_search)
                                                                )
                                                            }
                                                        }
                                                    },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        unfocusedBorderColor = LocalFinanceColors.current.cardBorder
                                                    )
                                                )
                                            }

                                            item(key = "hot_stocks_filters") {
                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    items(HotStockFilter.entries) { filter ->
                                                        BrokerFilterChip(
                                                            label = filter.label,
                                                            selected = uiState.selectedHotStockFilter == filter,
                                                            onClick = { onSelectHotStockFilter(filter) },
                                                            testTag = "hot_filter_${filter.name.lowercase(Locale.US)}"
                                                        )
                                                    }
                                                }
                                            }

                                            val filteredStocks = uiState.filteredHotStocks
                                            if (filteredStocks.isEmpty()) {
                                                item(key = "hot_stocks_empty") {
                                                    IntradayEmptySectionCard(
                                                        title = "No matching intraday stocks",
                                                        subtitle = "Try switching to All Signals or clearing your filter.",
                                                        onRetry = {
                                                            onSearchChange("")
                                                            onSelectHotStockFilter(HotStockFilter.ALL)
                                                        }
                                                    )
                                                }
                                            } else {
                                                items(
                                                    items = filteredStocks,
                                                    key = { "stk_${it.symbol}" }
                                                ) { stock ->
                                                    HotStockCard(
                                                        stock = stock,
                                                        onOpenDeepDive = { onOpenIntradayDeepDive(stock) }
                                                    )
                                                }
                                            }
                                        }

                                        IntradaySubTab.LIVE_NEWS -> {
                                            item(key = "news_filters") {
                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    items(NewsFilter.entries) { filter ->
                                                        BrokerFilterChip(
                                                            label = filter.label,
                                                            selected = uiState.selectedNewsFilter == filter,
                                                            onClick = { onSelectNewsFilter(filter) },
                                                            testTag = "news_filter_${filter.name.lowercase(Locale.US)}"
                                                        )
                                                    }
                                                }
                                            }

                                            val filteredNews = uiState.filteredIntradayNews
                                            if (filteredNews.isEmpty()) {
                                                item(key = "news_empty") {
                                                    IntradayEmptySectionCard(
                                                        title = "No headlines in this filter",
                                                        subtitle = "Switch to All News or tap refresh to sync the latest market reports.",
                                                        onRetry = {
                                                            onSelectNewsFilter(NewsFilter.ALL)
                                                            onRefresh()
                                                        }
                                                    )
                                                }
                                            } else {
                                                items(
                                                    items = filteredNews,
                                                    key = { it.id }
                                                ) { article ->
                                                    NewsArticleCard(
                                                        item = article,
                                                        onOpenArticle = ::openExternalUrl
                                                    )
                                                }
                                            }
                                        }

                                        IntradaySubTab.MY_STOCKS, IntradaySubTab.PENNY_BOOM, IntradaySubTab.UNDER_50, IntradaySubTab.LONG_TERM_1_2Y -> Unit
                                    }
                                }
                            }
                        }
                    }

                    // Educational Disclaimer Footer
                    item(key = "intraday_disclaimer") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LocalFinanceColors.current.cardBorder)
                        ) {
                            Text(
                                text = stringResource(R.string.disclaimer_intraday),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrokerFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val financeColors = LocalFinanceColors.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        shape = RoundedCornerShape(8.dp),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = financeColors.cardBorder,
            selectedBorderColor = MaterialTheme.colorScheme.primary
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun WarningPillBanner(message: String) {
    val financeColors = LocalFinanceColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = financeColors.amberContainer,
        border = BorderStroke(1.dp, financeColors.amber.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Warning",
                tint = financeColors.amber,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = financeColors.onAmberContainer
            )
        }
    }
}

@Composable
private fun ScannerLoadingCard(
    title: String,
    subtitle: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalFinanceColors.current.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(strokeWidth = 3.dp)
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun IntradayErrorCard(
    title: String,
    message: String,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalFinanceColors.current.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = "Offline",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("intraday_retry_button")
            ) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun IntradayEmptySectionCard(
    title: String,
    subtitle: String,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalFinanceColors.current.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Newspaper,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("intraday_empty_retry_button")
            ) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}
