package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IpoBoard
import com.example.model.IpoFilter
import com.example.model.IpoItem
import com.example.model.IpoSortOption
import com.example.model.IpoStatus
import com.example.ui.FeedLoadState
import com.example.ui.IpoPulseUiState
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketFeedScreen(
    uiState: IpoPulseUiState,
    onRefresh: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterSelect: (IpoFilter) -> Unit,
    onSortSelect: (IpoSortOption) -> Unit,
    onIpoClick: (IpoItem) -> Unit,
    onCalculateClick: (IpoItem) -> Unit,
    onToggleWatchlist: (String) -> Unit,
    onOpenCustomCalculator: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    var sortMenuExpanded by remember { mutableStateOf(false) }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("market_feed_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero live market status banner
                item(key = "hero_banner") {
                    LiveMarketHeroCard(
                        uiState = uiState,
                        onRefresh = onRefresh
                    )
                }

                // Compact Live Market / VIX / Geopolitical Pulse Strip
                if (uiState.macroSnapshot != null || uiState.isRefreshingMacro) {
                    item(key = "ipo_macro_geo_strip") {
                        LiveMacroGeoStrip(
                            macro = uiState.macroSnapshot,
                            isLoading = uiState.isRefreshingMacro,
                            onRefresh = onRefresh
                        )
                    }
                }

                // Offline / cache warning strip if applicable
                val warning = (uiState.feedState as? FeedLoadState.Ready)?.warningBanner
                if (warning != null) {
                    item(key = "warning_banner") {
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
                                    color = financeColors.onAmberContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Search & Sort row
                item(key = "search_sort_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchChange,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_ipo_input"),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.search_ipos_placeholder),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search IPOs"
                                )
                            },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchChange("") },
                                        modifier = Modifier.testTag("clear_search_button")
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
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = financeColors.cardBorder
                            )
                        )

                        Box {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, financeColors.cardBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { sortMenuExpanded = true }
                                    .testTag("sort_ipo_button")
                            ) {
                                Box(
                                    modifier = Modifier.padding(14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = "Sort IPOs",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                IpoSortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label,
                                                fontWeight = if (option == uiState.selectedSort) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Normal
                                                },
                                                color = if (option == uiState.selectedSort) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        },
                                        onClick = {
                                            sortMenuExpanded = false
                                            onSortSelect(option)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Filter chip strip
                item(key = "filter_chips") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(IpoFilter.entries, key = { it.name }) { filter ->
                            val selected = uiState.selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onFilterSelect(filter) },
                                label = {
                                    Text(
                                        text = filter.label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = financeColors.cardBorder
                                ),
                                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                // Feed body based on load state
                when (val feedState = uiState.feedState) {
                    is FeedLoadState.Loading -> {
                        item(key = "loading_state") {
                            LoadingMarketCard()
                        }
                    }

                    is FeedLoadState.Error -> {
                        item(key = "error_state") {
                            NetworkErrorCard(
                                message = feedState.message,
                                onRetry = onRefresh,
                                onOpenCustomCalculator = onOpenCustomCalculator
                            )
                        }
                    }

                    is FeedLoadState.Ready -> {
                        val ipos = uiState.filteredIpos
                        if (ipos.isEmpty()) {
                            item(key = "empty_filter") {
                                EmptyFilterCard(
                                    onReset = {
                                        onSearchChange("")
                                        onFilterSelect(IpoFilter.ALL)
                                    }
                                )
                            }
                        } else {
                            item(key = "count_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${ipos.size} IPO${if (ipos.size == 1) "" else "s"} · ${uiState.selectedSort.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Tap any IPO to inspect",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            items(ipos, key = { it.id }) { ipo ->
                                IpoGmpCard(
                                    ipo = ipo,
                                    isWatchlisted = ipo.id in uiState.watchlistIds,
                                    onCardClick = { onIpoClick(ipo) },
                                    onCalculateClick = { onCalculateClick(ipo) },
                                    onToggleWatchlist = { onToggleWatchlist(ipo.id) }
                                )
                            }

                            item(key = "disclaimer_footer") {
                                Text(
                                    text = stringResource(R.string.disclaimer_gmp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveMarketHeroCard(
    uiState: IpoPulseUiState,
    onRefresh: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val pulseTransition = rememberInfiniteTransition(label = "live_dot")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val readyState = uiState.feedState as? FeedLoadState.Ready

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            financeColors.marketHeroStart,
                            financeColors.marketHeroMid,
                            financeColors.marketHeroEnd
                        )
                    )
                )
        ) {
            // Subtle minimalist geometric accent circles
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.height * 0.65f,
                    center = Offset(size.width * 0.92f, size.height * 0.15f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.height * 0.42f,
                    center = Offset(size.width * 0.78f, size.height * 0.95f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .alpha(if (readyState?.isFromCache == true) 0.5f else dotAlpha)
                                    .clip(CircleShape)
                                    .background(
                                        if (readyState?.isFromCache == true) financeColors.amber
                                        else financeColors.livePulse
                                    )
                            )
                            Text(
                                text = when {
                                    readyState == null -> "CONNECTING TO LIVE FEED"
                                    readyState.isFromCache -> "CACHED SNAPSHOT"
                                    else -> "LIVE GMP PULSE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = financeColors.heroSubtext,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "IPO Pulse",
                            style = MaterialTheme.typography.headlineMedium,
                            color = financeColors.heroText
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                    ) {
                        IconButton(
                            onClick = onRefresh,
                            enabled = !uiState.isRefreshing,
                            modifier = Modifier.testTag("refresh_feed_button")
                        ) {
                            if (uiState.isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = financeColors.heroText
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.refresh_live_data),
                                    tint = financeColors.heroText
                                )
                            }
                        }
                    }
                }

                // 3 compact live KPI stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroMetricPill(
                        label = "Open Now",
                        value = uiState.openIposCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricPill(
                        label = "All Tracked",
                        value = uiState.allIpos.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricPill(
                        label = "Top GMP",
                        value = uiState.topGmpPercent?.let { Formatters.formatPercent(it) } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                }

                AnimatedVisibility(visible = readyState != null) {
                    readyState?.let { ready ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = financeColors.heroSubtext,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Updated ${Formatters.formatClockTime(ready.fetchedAtMillis)}",
                                    style = MonoStyles.SmallFigure,
                                    color = financeColors.heroSubtext
                                )
                            }
                            Text(
                                text = ready.sourceName,
                                style = MaterialTheme.typography.labelSmall,
                                color = financeColors.heroSubtext
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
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
                style = MonoStyles.LargeFigure,
                color = financeColors.heroText,
                maxLines = 1
            )
        }
    }
}

@Composable
fun IpoGmpCard(
    ipo: IpoItem,
    isWatchlisted: Boolean,
    onCardClick: () -> Unit,
    onCalculateClick: () -> Unit,
    onToggleWatchlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val isPositive = ipo.gmp > 0.0
    val isNegative = ipo.gmp < 0.0
    val gmpTint = when {
        isPositive -> financeColors.gain
        isNegative -> financeColors.loss
        else -> financeColors.neutral
    }
    val gmpBg = when {
        isPositive -> financeColors.gainContainer
        isNegative -> financeColors.lossContainer
        else -> financeColors.neutralContainer
    }

    Card(
        onClick = onCardClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ipo_card_${ipo.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top header: Name, Board/Status pills, Bookmark
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = ipo.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(status = ipo.status)
                        BoardBadge(board = ipo.board)
                        ipo.subscriptionTotal?.let { sub ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "${Formatters.formatSubscription(sub)} Sub",
                                    style = MonoStyles.SmallFigure,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onToggleWatchlist,
                    modifier = Modifier.testTag("bookmark_${ipo.id}")
                ) {
                    Icon(
                        imageVector = if (isWatchlisted) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(R.string.bookmark_ipo),
                        tint = if (isWatchlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Highlighted Live GMP Banner Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = gmpBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isNegative) {
                                Icons.AutoMirrored.Rounded.TrendingDown
                            } else {
                                Icons.AutoMirrored.Rounded.TrendingUp
                            },
                            contentDescription = null,
                            tint = gmpTint,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Live GMP",
                                style = MaterialTheme.typography.labelSmall,
                                color = gmpTint.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "${Formatters.formatInr(ipo.gmp, showSign = true)} (${Formatters.formatPercent(ipo.gmpPercent)})",
                                style = MonoStyles.LargeFigure,
                                color = gmpTint
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Est. Listing",
                            style = MaterialTheme.typography.labelSmall,
                            color = gmpTint.copy(alpha = 0.85f)
                        )
                        Text(
                            text = if (ipo.estimatedListingPrice > 0.0) {
                                Formatters.formatInr(ipo.estimatedListingPrice)
                            } else {
                                "TBA"
                            },
                            style = MonoStyles.MediumFigure,
                            color = gmpTint
                        )
                    }
                }
            }

            // Custom Canvas GMP Momentum Gauge
            GmpMomentumBar(
                gmpPercent = ipo.gmpPercent,
                gainColor = financeColors.gain,
                lossColor = financeColors.loss,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            // Share Market Guru compact verdict + Day 3 target strip
            val guruInsight = remember(ipo.id, ipo.gmp, ipo.priceMax, ipo.subscriptionTotal) {
                com.example.domain.MarketGuruAdvisor.analyze(ipo)
            }
            GuruCompactCallStrip(insight = guruInsight)

            // Compact financial spec row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniMetric(
                    label = "Issue Price",
                    value = ipo.priceBandLabel,
                    modifier = Modifier.weight(1f)
                )
                MiniMetric(
                    label = "Lot Size",
                    value = "${ipo.lotSize} sh",
                    modifier = Modifier.weight(0.85f)
                )
                MiniMetric(
                    label = "1-Lot Profit",
                    value = Formatters.formatInr(ipo.singleLotEstimatedProfit, showSign = true),
                    valueColor = gmpTint,
                    alignment = Alignment.End,
                    modifier = Modifier.weight(1.1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Footer: Timeline + Direct Profit Calculator CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dateSummary = when {
                    !ipo.openDate.isNullOrBlank() && !ipo.closeDate.isNullOrBlank() ->
                        "${ipo.openDate} – ${ipo.closeDate}"
                    !ipo.listingDate.isNullOrBlank() -> "Listing: ${ipo.listingDate}"
                    !ipo.openDate.isNullOrBlank() -> "Opens: ${ipo.openDate}"
                    else -> "Dates TBA"
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dateSummary,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ipo.issueSizeLabel?.let { size ->
                        Text(
                            text = "Issue Size: $size",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalButton(
                    onClick = onCalculateClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("calculate_btn_${ipo.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Calculate",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun GmpMomentumBar(
    gmpPercent: Double,
    gainColor: Color,
    lossColor: Color,
    trackColor: Color
) {
    val fillFraction = (kotlin.math.abs(gmpPercent).toFloat() / 80f).coerceIn(0.04f, 1f)
    val barColor = if (gmpPercent < 0.0) lossColor else gainColor

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = radius
        )
        if (gmpPercent != 0.0) {
            drawRoundRect(
                color = barColor,
                topLeft = Offset.Zero,
                size = Size(width = size.width * fillFraction, height = size.height),
                cornerRadius = radius
            )
        }
    }
}

@Composable
fun StatusBadge(status: IpoStatus) {
    val financeColors = LocalFinanceColors.current
    val (bg, fg) = when (status) {
        IpoStatus.OPEN -> financeColors.gainContainer to financeColors.onGainContainer
        IpoStatus.UPCOMING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        IpoStatus.CLOSED -> financeColors.neutralContainer to financeColors.neutral
        IpoStatus.LISTED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun BoardBadge(board: IpoBoard) {
    val financeColors = LocalFinanceColors.current
    val (bg, fg) = when (board) {
        IpoBoard.MAINBOARD -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        IpoBoard.SME -> financeColors.amberContainer to financeColors.onAmberContainer
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = board.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun MiniMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    Column(
        modifier = modifier,
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MonoStyles.MediumFigure,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LoadingMarketCard() {
    val financeColors = LocalFinanceColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Text(
                text = "Fetching real-time IPO GMP quotes…",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Syncing Mainboard & SME grey market premiums and live subscription data.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NetworkErrorCard(
    message: String,
    onRetry: () -> Unit,
    onOpenCustomCalculator: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("network_error_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = financeColors.lossContainer
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = "Offline",
                    tint = financeColors.loss,
                    modifier = Modifier
                        .padding(14.dp)
                        .size(28.dp)
                )
            }
            Text(
                text = "Live GMP Feed Unavailable",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("retry_feed_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.retry))
                }
                OutlinedButton(
                    onClick = onOpenCustomCalculator,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("error_open_calculator_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Calculator")
                }
            }
        }
    }
}

@Composable
private fun EmptyFilterCard(onReset: () -> Unit) {
    val financeColors = LocalFinanceColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "No matching IPOs found",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Try clearing your search or switching back to All IPOs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onReset,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(),
                modifier = Modifier.testTag("reset_filters_button")
            ) {
                Text("Reset Filters")
            }
        }
    }
}
