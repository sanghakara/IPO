package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.IpoGmpRemoteDataSource
import com.example.data.IpoLocalStore
import com.example.data.IpoRepository
import com.example.ui.AppDestination
import com.example.ui.IpoPulseUiState
import com.example.ui.IpoPulseViewModel
import com.example.ui.StockDeepDiveState
import com.example.ui.screens.IntradayDeskScreen
import com.example.ui.screens.IpoDetailSheet
import com.example.ui.screens.ListingStrategyScreen
import com.example.ui.screens.MarketFeedScreen
import com.example.ui.screens.ProfitCalculatorScreen
import com.example.ui.screens.StockDeepDiveSheet
import com.example.ui.screens.StrategyTargetEditorSheet
import com.example.ui.screens.WatchlistScreen
import com.example.ui.theme.IpoPulseTheme
import com.example.ui.theme.LocalFinanceColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = IpoRepository(
            remoteDataSource = IpoGmpRemoteDataSource(),
            localStore = IpoLocalStore(applicationContext)
        )

        setContent {
            IpoPulseTheme {
                val viewModel: IpoPulseViewModel = viewModel(
                    factory = IpoPulseViewModel.Factory(repository)
                )
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                IpoPulseAppShell(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

private data class NavItemSpec(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val appNavItems = listOf(
    NavItemSpec(
        destination = AppDestination.INTRADAY,
        labelRes = R.string.nav_intraday,
        selectedIcon = Icons.Rounded.AutoGraph,
        unselectedIcon = Icons.Outlined.AutoGraph,
        testTag = "nav_intraday"
    ),
    NavItemSpec(
        destination = AppDestination.LIVE_FEED,
        labelRes = R.string.nav_live_gmp,
        selectedIcon = Icons.AutoMirrored.Rounded.ShowChart,
        unselectedIcon = Icons.AutoMirrored.Outlined.ShowChart,
        testTag = "nav_live_gmp"
    ),
    NavItemSpec(
        destination = AppDestination.STRATEGY,
        labelRes = R.string.nav_strategy,
        selectedIcon = Icons.Rounded.TrackChanges,
        unselectedIcon = Icons.Outlined.TrackChanges,
        testTag = "nav_strategy"
    ),
    NavItemSpec(
        destination = AppDestination.CALCULATOR,
        labelRes = R.string.nav_calculator,
        selectedIcon = Icons.Rounded.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
        testTag = "nav_calculator"
    ),
    NavItemSpec(
        destination = AppDestination.WATCHLIST,
        labelRes = R.string.nav_watchlist,
        selectedIcon = Icons.Rounded.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_watchlist"
    )
)

@Composable
fun IpoPulseAppShell(
    uiState: IpoPulseUiState,
    viewModel: IpoPulseViewModel
) {
    BackHandler(enabled = uiState.currentDestination != AppDestination.INTRADAY) {
        viewModel.selectDestination(AppDestination.INTRADAY)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavigationRail) {
                    val financeColors = LocalFinanceColors.current
                    Column {
                        HorizontalDivider(color = financeColors.cardBorder)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            appNavItems.forEach { item ->
                                val selected = uiState.currentDestination == item.destination
                                val badgeCount = when (item.destination) {
                                    AppDestination.WATCHLIST -> uiState.watchlistedIpos.size
                                    AppDestination.STRATEGY -> uiState.customizedStrategyCount
                                    else -> 0
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDestination(item.destination) },
                                    icon = {
                                        NavIconWithBadge(
                                            selected = selected,
                                            selectedIcon = item.selectedIcon,
                                            unselectedIcon = item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes),
                                            badgeCount = badgeCount
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        appNavItems.forEach { item ->
                            val selected = uiState.currentDestination == item.destination
                            val badgeCount = when (item.destination) {
                                AppDestination.WATCHLIST -> uiState.watchlistedIpos.size
                                AppDestination.STRATEGY -> uiState.customizedStrategyCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectDestination(item.destination) },
                                icon = {
                                    NavIconWithBadge(
                                        selected = selected,
                                        selectedIcon = item.selectedIcon,
                                        unselectedIcon = item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                        badgeCount = badgeCount
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                when (uiState.currentDestination) {
                    AppDestination.LIVE_FEED -> {
                        MarketFeedScreen(
                            uiState = uiState,
                            onRefresh = { viewModel.refreshLiveFeed(isManual = true) },
                            onSearchChange = viewModel::updateSearchQuery,
                            onFilterSelect = viewModel::selectFilter,
                            onSortSelect = viewModel::selectSort,
                            onIpoClick = viewModel::openIpoDetail,
                            onCalculateClick = viewModel::loadIpoIntoCalculator,
                            onToggleWatchlist = viewModel::toggleWatchlist,
                            onOpenCustomCalculator = viewModel::switchToCustomCalculator,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AppDestination.INTRADAY -> {
                        IntradayDeskScreen(
                            uiState = uiState,
                            onRefresh = { viewModel.refreshMarketAnalyzer(isManual = true) },
                            onSelectSubTab = viewModel::selectIntradaySubTab,
                            onSelectPennyFilter = viewModel::selectPennyFilter,
                            onSelectUnder50Filter = viewModel::selectUnder50Filter,
                            onSelectLongTermFilter = viewModel::selectLongTermFilter,
                            onSelectHotStockFilter = viewModel::selectHotStockFilter,
                            onSelectNewsFilter = viewModel::selectNewsFilter,
                            onSearchChange = viewModel::updateIntradaySearchQuery,
                            onAnyStockQueryChange = viewModel::updateStockSearchQuery,
                            onClearAnyStockQuery = viewModel::clearStockSearch,
                            onSubmitAnyStockLookup = viewModel::submitDirectStockLookup,
                            onAddDirectStock = viewModel::addDirectStockToMyStocks,
                            onSelectSearchResult = viewModel::openSearchResultDeepDive,
                            onAddSearchResult = viewModel::addSearchResultToMyStocks,
                            onQuickAddStock = { viewModel.addSavedStockEntry(it, switchToMyStocks = true) },
                            onRemoveSavedStock = viewModel::removeSavedStock,
                            onOpenMyStockDeepDive = viewModel::openMyStockDeepDive,
                            onOpenPennyDeepDive = viewModel::openPennyDeepDive,
                            onOpenUnder50DeepDive = viewModel::openUnder50DeepDive,
                            onOpenLongTermDeepDive = viewModel::openLongTermDeepDive,
                            onOpenIntradayDeepDive = viewModel::openIntradayDeepDive,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AppDestination.STRATEGY -> {
                        ListingStrategyScreen(
                            uiState = uiState,
                            onSearchChange = viewModel::updateStrategySearchQuery,
                            onFilterSelect = viewModel::selectStrategyFilter,
                            onEditStrategy = viewModel::openStrategyEditor,
                            onCreateCustomStrategy = viewModel::openNewCustomStrategyEditor,
                            onToggleChecklistStep = viewModel::toggleStrategyChecklistStep,
                            onOpenCalculator = viewModel::loadStrategyIntoCalculator,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AppDestination.CALCULATOR -> {
                        ProfitCalculatorScreen(
                            uiState = uiState,
                            onSelectLiveIpo = viewModel::loadIpoIntoCalculator,
                            onSwitchCustom = viewModel::switchToCustomCalculator,
                            onBoardChange = viewModel::updateCalculatorBoard,
                            onTierChange = viewModel::updateCalculatorTier,
                            onIssuePriceChange = viewModel::updateIssuePrice,
                            onGmpChange = viewModel::updateGmp,
                            onLotSizeChange = viewModel::updateLotSize,
                            onLotsAppliedChange = viewModel::updateLotsApplied,
                            onPanApplicationsChange = viewModel::updatePanApplications,
                            onSubscriptionChange = viewModel::updateCategorySubscription,
                            onEmployeeDiscountChange = viewModel::updateEmployeeDiscount,
                            onBrokerageChange = viewModel::updateBrokerageCharges,
                            onToggleStcgTax = viewModel::toggleStcgTax,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AppDestination.WATCHLIST -> {
                        WatchlistScreen(
                            uiState = uiState,
                            onIpoClick = viewModel::openIpoDetail,
                            onCalculateClick = viewModel::loadIpoIntoCalculator,
                            onToggleWatchlist = viewModel::toggleWatchlist,
                            onBrowseLiveFeed = { viewModel.selectDestination(AppDestination.LIVE_FEED) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        uiState.selectedIpoForDetail?.let { ipo ->
            IpoDetailSheet(
                ipo = ipo,
                isWatchlisted = ipo.id in uiState.watchlistIds,
                macroSnapshot = uiState.macroSnapshot,
                onDismiss = viewModel::dismissIpoDetail,
                onToggleWatchlist = { viewModel.toggleWatchlist(ipo.id) },
                onOpenInCalculator = { viewModel.loadIpoIntoCalculator(ipo) },
                onOpenStrategy = { viewModel.openStrategyForIpo(ipo) }
            )
        }

        uiState.editingStrategyPlan?.let { editingPlan ->
            StrategyTargetEditorSheet(
                initialPlan = editingPlan,
                liveGmp = uiState.editingStrategyLiveGmp,
                isAlreadyCustomized = editingPlan.ipoId in uiState.savedStrategyPlans,
                onDismiss = viewModel::dismissStrategyEditor,
                onSave = viewModel::saveStrategyPlan,
                onResetOrDelete = viewModel::resetOrDeleteStrategyPlan
            )
        }

        if (uiState.deepDiveState !is StockDeepDiveState.Hidden) {
            val readyReport = (uiState.deepDiveState as? StockDeepDiveState.Ready)?.report
            val isSavedInMyStocks = readyReport != null && uiState.savedStockEntries.any {
                it.yahooSymbol.equals(readyReport.yahooSymbol, ignoreCase = true) ||
                    it.shortSymbol.equals(readyReport.symbol, ignoreCase = true)
            }
            StockDeepDiveSheet(
                state = uiState.deepDiveState,
                initialTab = uiState.deepDiveInitialTab,
                macroSnapshot = uiState.macroSnapshot,
                isSavedInMyStocks = isSavedInMyStocks,
                onToggleSaveStock = viewModel::toggleSavedStockFromReport,
                onDismiss = viewModel::dismissStockDeepDive,
                onRetry = viewModel::retryStockDeepDive
            )
        }
    }
}

@Composable
private fun NavIconWithBadge(
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    contentDescription: String,
    badgeCount: Int
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(badgeCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = contentDescription
            )
        }
    } else {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = contentDescription
        )
    }
}
