package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IntradayAssetAnalysis
import com.example.model.IntradaySubTab
import com.example.model.StockSearchResult
import com.example.ui.IntradayLoadState
import com.example.ui.IpoPulseUiState
import com.example.ui.LongTermLoadState
import com.example.ui.PennyLoadState
import com.example.ui.Under50LoadState
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters
import java.util.Locale

@Composable
fun BrokerMarketHeader(
    uiState: IpoPulseUiState,
    onRefresh: () -> Unit,
    onSelectSubTab: (IntradaySubTab) -> Unit,
    onAnyStockQueryChange: (String) -> Unit,
    onClearAnyStockQuery: () -> Unit,
    onSubmitAnyStockLookup: () -> Unit,
    onAddDirectStock: () -> Unit,
    onSelectSearchResult: (StockSearchResult) -> Unit,
    onAddSearchResult: (StockSearchResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val pulseTransition = rememberInfiniteTransition(label = "broker_live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val syncedMillis = maxOf(
        (uiState.intradayState as? IntradayLoadState.Ready)?.fetchedAtMillis ?: 0L,
        (uiState.longTermState as? LongTermLoadState.Ready)?.fetchedAtMillis ?: 0L,
        (uiState.under50State as? Under50LoadState.Ready)?.fetchedAtMillis ?: 0L,
        (uiState.pennyState as? PennyLoadState.Ready)?.fetchedAtMillis ?: 0L
    )
    val isRefreshingAny = uiState.isRefreshingIntraday ||
        uiState.isRefreshingLongTerm ||
        uiState.isRefreshingUnder50 ||
        uiState.isRefreshingPenny

    val syncedLabel = when {
        syncedMillis > 0L -> "LIVE · ${Formatters.formatClockTime(syncedMillis)}"
        isRefreshingAny -> "SYNCING LIVE NSE…"
        else -> "OFFLINE"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Clean Broker Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = "IPO Pulse",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Markets",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(pulseAlpha)
                                    .clip(CircleShape)
                                    .background(financeColors.livePulse)
                            )
                            Text(
                                text = syncedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("intraday_refresh_button")
                ) {
                    if (isRefreshingAny) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.refresh_intraday_data),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 2. Signature Broker Live Market Indices Strip (NIFTY 50 · BANKNIFTY · SENSEX)
            LiveIndicesTickerStrip(
                indices = uiState.intradayIndices,
                onClickIndex = { onSelectSubTab(IntradaySubTab.NIFTY_INDEX) }
            )

            // 3. Friendly Broker Search & Add Stock Input
            val savedSymbols = uiState.savedStockEntries.mapTo(hashSetOf()) { it.yahooSymbol.uppercase(Locale.US) }
            BrokerStockSearchBar(
                query = uiState.stockSearchQuery,
                isSearching = uiState.isSearchingStocks,
                results = uiState.stockSearchResults,
                savedStockSymbols = savedSymbols,
                onQueryChange = onAnyStockQueryChange,
                onClear = onClearAnyStockQuery,
                onSubmit = onSubmitAnyStockLookup,
                onAddDirectStock = onAddDirectStock,
                onSelectResult = onSelectSearchResult,
                onAddResult = onAddSearchResult,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // 4. Clean Underlined Broker Sub-Tab Bar
            BrokerUnderlineTabRow(
                selectedTab = uiState.selectedIntradaySubTab,
                savedCount = uiState.savedStockEntries.size,
                onSelectTab = onSelectSubTab
            )

            HorizontalDivider(color = financeColors.cardBorder)
        }
    }
}

@Composable
private fun LiveIndicesTickerStrip(
    indices: List<IntradayAssetAnalysis>,
    onClickIndex: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val placeholders = listOf("NIFTY 50", "BANKNIFTY", "SENSEX")

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_indices_ticker_strip"),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (indices.isEmpty()) {
            items(placeholders) { name ->
                Surface(
                    modifier = Modifier
                        .clickable(onClick = onClickIndex),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, financeColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "—",
                            style = MonoStyles.SmallFigure,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        } else {
            items(indices, key = { "ticker_${it.symbol}" }) { idx ->
                val isUp = idx.changePoints >= 0.0
                val changeColor = if (isUp) financeColors.gain else financeColors.loss
                Surface(
                    modifier = Modifier
                        .clickable(onClick = onClickIndex)
                        .testTag("ticker_${idx.symbol.lowercase(Locale.US).replace(" ", "_")}"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, financeColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = idx.displayName.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = if (isUp) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,
                                contentDescription = if (isUp) "Up" else "Down",
                                tint = changeColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%,.1f", idx.lastPrice),
                                style = MonoStyles.SmallFigure,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = Formatters.formatPercent(idx.changePercent),
                                style = MonoStyles.SmallFigure,
                                fontWeight = FontWeight.SemiBold,
                                color = changeColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrokerStockSearchBar(
    query: String,
    isSearching: Boolean,
    results: List<StockSearchResult>,
    savedStockSymbols: Set<String>,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    onAddDirectStock: () -> Unit,
    onSelectResult: (StockSearchResult) -> Unit,
    onAddResult: (StockSearchResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag("any_stock_search_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_any_stock_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    when {
                        isSearching -> CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        query.isNotEmpty() -> IconButton(
                            onClick = onClear,
                            modifier = Modifier.testTag("any_stock_clear_search")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = financeColors.cardBorder
                )
            )
            if (query.trim().length >= 2) {
                FilledTonalButton(
                    onClick = onAddDirectStock,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("any_stock_add_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (results.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, financeColors.cardBorder),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    results.forEachIndexed { idx, item ->
                        if (idx > 0) HorizontalDivider(color = financeColors.cardBorder)
                        val isSaved = item.yahooSymbol.uppercase(Locale.US) in savedStockSymbols
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectResult(item) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("search_result_${item.shortSymbol.lowercase(Locale.US)}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.shortSymbol,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = item.exchange,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${item.companyName} · ${item.sectorOrType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onAddResult(item) }
                                        .testTag("search_add_${item.shortSymbol.lowercase(Locale.US)}"),
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSaved) financeColors.gainContainer else MaterialTheme.colorScheme.primary
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Add,
                                            contentDescription = if (isSaved) "Added" else "Add to My Stocks",
                                            tint = if (isSaved) financeColors.onGainContainer else MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (isSaved) "Added" else "Add",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSaved) financeColors.onGainContainer else MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "Predict",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrokerUnderlineTabRow(
    selectedTab: IntradaySubTab,
    savedCount: Int,
    onSelectTab: (IntradaySubTab) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("intraday_subtab_row"),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(IntradaySubTab.entries) { tab ->
            val selected = selectedTab == tab
            val tabIcon = when (tab) {
                IntradaySubTab.MY_STOCKS -> Icons.Rounded.BookmarkAdded
                IntradaySubTab.PENNY_BOOM -> Icons.Rounded.RocketLaunch
                IntradaySubTab.UNDER_50 -> Icons.Rounded.LocalFireDepartment
                IntradaySubTab.LONG_TERM_1_2Y -> Icons.Rounded.AutoGraph
                IntradaySubTab.HOT_STOCKS -> Icons.Rounded.Bolt
                IntradaySubTab.NIFTY_INDEX -> Icons.AutoMirrored.Rounded.ShowChart
                IntradaySubTab.LIVE_NEWS -> Icons.Rounded.Newspaper
            }
            val contentColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val displayLabel = if (tab == IntradaySubTab.MY_STOCKS && savedCount > 0) {
                "${tab.label} ($savedCount)"
            } else {
                tab.label
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 10.dp)
                    .testTag("intraday_tab_${tab.name.lowercase(Locale.US)}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.padding(top = 10.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = tabIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = displayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .width(if (selected) 58.dp else 0.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                )
            }
        }
    }
}
