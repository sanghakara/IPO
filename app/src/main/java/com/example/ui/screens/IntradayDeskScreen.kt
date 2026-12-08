package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.HotStockFilter
import com.example.model.IntradaySubTab
import com.example.model.NewsFilter
import com.example.ui.IntradayLoadState
import com.example.ui.IpoPulseUiState
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntradayDeskScreen(
    uiState: IpoPulseUiState,
    onRefresh: () -> Unit,
    onSelectSubTab: (IntradaySubTab) -> Unit,
    onSelectHotStockFilter: (HotStockFilter) -> Unit,
    onSelectNewsFilter: (NewsFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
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

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshingIntraday,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("intraday_desk_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Colorful Minimalist Intraday Hero Banner
                item(key = "intraday_hero") {
                    IntradayHeroBanner(
                        uiState = uiState,
                        onRefresh = onRefresh
                    )
                }

                // Warning Banner if live refresh failed while showing synced snapshot
                val warning = (uiState.intradayState as? IntradayLoadState.Ready)?.warningBanner
                if (warning != null) {
                    item(key = "intraday_warning") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = financeColors.amberContainer,
                            border = BorderStroke(1.dp, financeColors.amber.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = "Warning",
                                    tint = financeColors.amber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = warning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = financeColors.onAmberContainer
                                )
                            }
                        }
                    }
                }

                // 3-way Segmented Sub-Tab Switcher: Nifty & Indices | Hot Stocks | Live News
                item(key = "intraday_subtabs") {
                    val tabs = IntradaySubTab.entries
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("intraday_subtab_row")
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            SegmentedButton(
                                selected = uiState.selectedIntradaySubTab == tab,
                                onClick = { onSelectSubTab(tab) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                                modifier = Modifier.testTag("intraday_tab_${tab.name.lowercase(Locale.US)}")
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Content states
                when (val state = uiState.intradayState) {
                    is IntradayLoadState.Loading -> {
                        item(key = "intraday_loading") {
                            IntradayLoadingCard()
                        }
                    }

                    is IntradayLoadState.Error -> {
                        item(key = "intraday_error") {
                            IntradayErrorCard(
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
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                        )
                                    )
                                }

                                item(key = "hot_stocks_filters") {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(HotStockFilter.entries) { filter ->
                                            val selected = uiState.selectedHotStockFilter == filter
                                            FilterChip(
                                                selected = selected,
                                                onClick = { onSelectHotStockFilter(filter) },
                                                label = { Text(filter.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                modifier = Modifier.testTag("hot_filter_${filter.name.lowercase(Locale.US)}")
                                            )
                                        }
                                    }
                                }

                                val filteredStocks = uiState.filteredHotStocks
                                if (filteredStocks.isEmpty()) {
                                    item(key = "hot_stocks_empty") {
                                        IntradayEmptySectionCard(
                                            title = "No matching intraday stocks",
                                            subtitle = "Try switching to All Hot or clearing your search filter.",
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
                                        HotStockCard(stock = stock)
                                    }
                                }
                            }

                            IntradaySubTab.LIVE_NEWS -> {
                                item(key = "news_filters") {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(NewsFilter.entries) { filter ->
                                            val selected = uiState.selectedNewsFilter == filter
                                            FilterChip(
                                                selected = selected,
                                                onClick = { onSelectNewsFilter(filter) },
                                                label = { Text(filter.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                modifier = Modifier.testTag("news_filter_${filter.name.lowercase(Locale.US)}")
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
                        }
                    }
                }

                // Educational Disclaimer Footer
                item(key = "intraday_disclaimer") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = stringResource(R.string.disclaimer_intraday),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IntradayHeroBanner(
    uiState: IpoPulseUiState,
    onRefresh: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val pulseTransition = rememberInfiniteTransition(label = "intraday_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val syncedLabel = when (val s = uiState.intradayState) {
        is IntradayLoadState.Ready -> "Synced ${Formatters.formatClockTime(s.fetchedAtMillis)}"
        is IntradayLoadState.Loading -> "Fetching live NSE 5m candles…"
        is IntradayLoadState.Error -> "Offline"
    }

    val nifty = uiState.intradayIndices.firstOrNull { it.symbol.contains("NIFTY 50", ignoreCase = true) }
    val bankNifty = uiState.intradayIndices.firstOrNull { it.symbol.contains("BANK", ignoreCase = true) }
    val buyCallsCount = uiState.hotIntradayStocks.count { it.signal.isBullish }
    val sellCallsCount = uiState.hotIntradayStocks.count { it.signal.isBearish }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        financeColors.intradayHeroStart,
                        financeColors.intradayHeroMid,
                        financeColors.intradayHeroEnd
                    )
                )
            )
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(financeColors.livePulse)
                        )
                        Text(
                            text = "LIVE INTRADAY DESK",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = financeColors.heroSubtext
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Nifty, Hot Stocks & News",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = financeColors.heroText
                    )
                    Text(
                        text = syncedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = financeColors.heroSubtext
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(financeColors.heroText.copy(alpha = 0.16f))
                        .testTag("intraday_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.refresh_intraday_data),
                        tint = financeColors.heroText
                    )
                }
            }

            // Quick Live KPI Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroStatPill(
                    label = "NIFTY 50",
                    value = nifty?.let { String.format(Locale.US, "%,.0f", it.lastPrice) } ?: "—",
                    subLabel = nifty?.let { "${it.signal.shortLabel} · ${Formatters.formatPercent(it.changePercent)}" }
                        ?: "Loading",
                    modifier = Modifier.weight(1f)
                )
                HeroStatPill(
                    label = "BANK NIFTY",
                    value = bankNifty?.let { String.format(Locale.US, "%,.0f", it.lastPrice) } ?: "—",
                    subLabel = bankNifty?.let { "${it.signal.shortLabel} · ${Formatters.formatPercent(it.changePercent)}" }
                        ?: "Loading",
                    modifier = Modifier.weight(1f)
                )
                HeroStatPill(
                    label = "SIGNALS",
                    value = "${buyCallsCount}B / ${sellCallsCount}S",
                    subLabel = "${uiState.intradayNews.size} news",
                    modifier = Modifier.weight(0.85f)
                )
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    label: String,
    value: String,
    subLabel: String,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = financeColors.heroText.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = financeColors.heroSubtext,
                maxLines = 1
            )
            Text(
                text = value,
                style = MonoStyles.MediumFigure,
                fontWeight = FontWeight.Bold,
                color = financeColors.heroText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = financeColors.heroSubtext,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IntradayLoadingCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalFinanceColors.current.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(strokeWidth = 3.dp)
            Text(
                text = "Scanning Nifty 50, Hot NSE Stocks & Market News…",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Computing live 5-minute VWAP, EMA 9/21, RSI(14), ATR & Buy/Sell targets",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun IntradayErrorCard(
    message: String,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalFinanceColors.current.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = "Offline",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "Live Intraday Feed Unavailable",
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
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalFinanceColors.current.cardBorder)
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
                modifier = Modifier.size(30.dp)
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
                modifier = Modifier.testTag("intraday_empty_retry_button")
            ) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}
