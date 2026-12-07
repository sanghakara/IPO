package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CustomIpoStrategyPlan
import com.example.model.IpoBoard
import com.example.model.ListingStance
import com.example.model.ResolvedIpoStrategy
import com.example.model.StrategyFilter
import com.example.ui.IpoPulseUiState
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt

@Composable
fun ListingStrategyScreen(
    uiState: IpoPulseUiState,
    onSearchChange: (String) -> Unit,
    onFilterSelect: (StrategyFilter) -> Unit,
    onEditStrategy: (ResolvedIpoStrategy) -> Unit,
    onCreateCustomStrategy: () -> Unit,
    onToggleChecklistStep: (ResolvedIpoStrategy, String) -> Unit,
    onOpenCalculator: (ResolvedIpoStrategy) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val strategies = uiState.filteredStrategies

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("strategy_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Strategy Desk Hero Card
            item(key = "strategy_hero") {
                StrategyDeskHeroCard(
                    totalIpos = uiState.allResolvedStrategies.size,
                    customizedCount = uiState.customizedStrategyCount,
                    onCreateCustomStrategy = onCreateCustomStrategy
                )
            }

            // Search Input
            item(key = "strategy_search") {
                OutlinedTextField(
                    value = uiState.strategySearchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("strategy_search_input"),
                    placeholder = {
                        Text(
                            text = "Search IPO, strategy stance, or note…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search IPO strategies"
                        )
                    },
                    trailingIcon = {
                        if (uiState.strategySearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search"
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
            }

            // Filter Chips
            item(key = "strategy_filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(StrategyFilter.entries, key = { it.name }) { filter ->
                        val selected = uiState.selectedStrategyFilter == filter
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
                            modifier = Modifier.testTag("strategy_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (strategies.isEmpty()) {
                item(key = "strategy_empty") {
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
                            Icon(
                                imageVector = Icons.Rounded.TrackChanges,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No IPO Strategies Match",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Create your own custom IPO target plan or reset your strategy filters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (uiState.selectedStrategyFilter != StrategyFilter.ALL || uiState.strategySearchQuery.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            onSearchChange("")
                                            onFilterSelect(StrategyFilter.ALL)
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Show All")
                                    }
                                }
                                Button(
                                    onClick = onCreateCustomStrategy,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Custom IPO")
                                }
                            }
                        }
                    }
                }
            } else {
                items(strategies, key = { it.ipoId }) { strategy ->
                    IpoListingStrategyCard(
                        strategy = strategy,
                        onEditClick = { onEditStrategy(strategy) },
                        onToggleStep = { stepId -> onToggleChecklistStep(strategy, stepId) },
                        onCalculateClick = { onOpenCalculator(strategy) }
                    )
                }
            }

            item(key = "strategy_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun StrategyDeskHeroCard(
    totalIpos: Int,
    customizedCount: Int,
    onCreateCustomStrategy: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("strategy_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            financeColors.strategyHeroStart,
                            financeColors.strategyHeroMid,
                            financeColors.strategyHeroEnd
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.height * 0.6f,
                    center = Offset(size.width * 0.94f, size.height * 0.12f)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "LISTING-DAY PLAYBOOK",
                            style = MaterialTheme.typography.labelSmall,
                            color = financeColors.heroSubtext,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "IPO Strategy & Targets",
                            style = MaterialTheme.typography.headlineMedium,
                            color = financeColors.heroText
                        )
                        Text(
                            text = "Set Target 1, Target 2, Stop-Loss, open booking split & listing-day checklist for every IPO.",
                            style = MaterialTheme.typography.bodySmall,
                            color = financeColors.heroSubtext
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "$totalIpos Playbooks",
                                style = MonoStyles.SmallFigure,
                                color = financeColors.heroText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "$customizedCount Custom",
                                style = MonoStyles.SmallFigure,
                                color = financeColors.heroText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onCreateCustomStrategy)
                            .testTag("add_custom_strategy_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = financeColors.strategyHeroStart,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Custom IPO",
                                style = MaterialTheme.typography.labelLarge,
                                color = financeColors.strategyHeroStart,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IpoListingStrategyCard(
    strategy: ResolvedIpoStrategy,
    onEditClick: () -> Unit,
    onToggleStep: (String) -> Unit,
    onCalculateClick: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    var checklistExpanded by rememberSaveable(strategy.ipoId) { mutableStateOf(false) }

    val (stanceBg, stanceFg) = when (strategy.plan.stance) {
        ListingStance.BOOK_LISTING_GAINS -> financeColors.gainContainer to financeColors.onGainContainer
        ListingStance.PARTIAL_BOOK_AND_TRAIL -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ListingStance.HOLD_MEDIUM_TERM -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        ListingStance.PROTECT_CAPITAL_SL -> financeColors.amberContainer to financeColors.onAmberContainer
    }

    val completedCount = strategy.executionSteps.count { it.id in strategy.plan.completedStepIds }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (strategy.isUserCustomized) 1.5.dp else 1.dp,
            color = if (strategy.isUserCustomized) MaterialTheme.colorScheme.primary else financeColors.cardBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("strategy_card_${strategy.ipoId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: Name + Stance & Custom badges + Edit Target CTA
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
                        text = strategy.ipoName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = stanceBg
                        ) {
                            Text(
                                text = strategy.plan.stance.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = stanceFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        BoardBadge(board = strategy.board)
                        if (strategy.isUserCustomized) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "Custom Target",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                FilledTonalButton(
                    onClick = onEditClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("edit_target_btn_${strategy.ipoId}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit Targets",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Set Targets", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Visual Price Ladder Gauge (SL -> Entry -> Listing -> Target 1 -> Target 2)
            PriceLadderGauge(
                entryPrice = strategy.plan.entryPrice,
                estimatedListing = strategy.estimatedListingPrice,
                stopLoss = strategy.plan.stopLossPrice,
                target1 = strategy.plan.target1Price,
                target2 = strategy.plan.target2Price
            )

            // 3-column Target 1 / Target 2 / Stop-Loss KPI cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TargetLevelTile(
                    label = "Target 1",
                    price = Formatters.formatInr(strategy.plan.target1Price),
                    sub = "${Formatters.formatPercent(strategy.target1GainPercent)} · ${Formatters.formatInrCompact(strategy.profitAtTarget1, showSign = true)}",
                    accentColor = financeColors.gain,
                    containerColor = financeColors.gainContainer.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f)
                )
                TargetLevelTile(
                    label = "Target 2",
                    price = Formatters.formatInr(strategy.plan.target2Price),
                    sub = "${Formatters.formatPercent(strategy.target2GainPercent)} · ${Formatters.formatInrCompact(strategy.profitAtTarget2, showSign = true)}",
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f)
                )
                TargetLevelTile(
                    label = "Stop-Loss",
                    price = Formatters.formatInr(strategy.plan.stopLossPrice),
                    sub = "${Formatters.formatPercent(strategy.stopLossVsEntryPercent)} · ${Formatters.formatInrCompact(strategy.pnlAtStopLoss, showSign = true)}",
                    accentColor = if (strategy.pnlAtStopLoss >= 0) financeColors.amber else financeColors.loss,
                    containerColor = if (strategy.pnlAtStopLoss >= 0) financeColors.amberContainer.copy(alpha = 0.55f) else financeColors.lossContainer.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f)
                )
            }

            // Execution Allocation Strip (Entry, Share Split, Trailing SL, R:R)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Entry ${Formatters.formatInr(strategy.plan.entryPrice)} · ${strategy.plan.allottedLots} lot (${strategy.totalShares} sh)",
                            style = MonoStyles.SmallFigure,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Open Book: ${strategy.sharesToBookAtOpen} sh (${strategy.plan.bookAtOpenPercent}%)  •  Trail: ${strategy.sharesToTrail} sh (${strategy.plan.trailingStopPercent.roundToInt()}% SL)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    strategy.riskRewardRatio?.let { rr ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = String.format(Locale.US, "R:R %.1f", rr),
                                style = MonoStyles.SmallFigure,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Share Market Guru verdict strip
            GuruCompactCallStrip(insight = strategy.guruInsight)

            // Strategy Rationale
            Text(
                text = strategy.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // User Personal Note if saved
            if (strategy.plan.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = financeColors.amberContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, financeColors.amber.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "Personal note",
                            tint = financeColors.amber,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = strategy.plan.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = financeColors.onAmberContainer
                        )
                    }
                }
            }

            // Expandable 3-Day Forecast & Guru Deep Dive
            var forecastExpanded by rememberSaveable("forecast_${strategy.ipoId}") { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { forecastExpanded = !forecastExpanded }
                    .testTag("toggle_forecast_${strategy.ipoId}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Guru Analysis & 3-Day Stock Prediction",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = if (forecastExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (forecastExpanded) "Collapse forecast" else "Expand forecast",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = forecastExpanded) {
                MarketGuruAdvisoryPanel(
                    insight = strategy.guruInsight,
                    issuePrice = strategy.plan.entryPrice
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Expandable Listing-Day Timeline Checklist toggle + Calc shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { checklistExpanded = !checklistExpanded }
                        .testTag("toggle_checklist_${strategy.ipoId}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Listing-Day Steps ($completedCount/${strategy.executionSteps.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = if (checklistExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (checklistExpanded) "Collapse steps" else "Expand steps",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                TextButton(
                    onClick = onCalculateClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Profit Calc", style = MaterialTheme.typography.labelLarge)
                }
            }

            AnimatedVisibility(visible = checklistExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    strategy.executionSteps.forEach { step ->
                        val checked = step.id in strategy.plan.completedStepIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (checked) {
                                financeColors.gainContainer.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleStep(step.id) }
                                .testTag("step_${strategy.ipoId}_${step.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    contentDescription = if (checked) "Completed" else "Pending",
                                    tint = if (checked) financeColors.gain else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = step.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = step.timeWindow,
                                            style = MonoStyles.SmallFigure,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = step.instruction,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun TargetLevelTile(
    label: String,
    price: String,
    sub: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = price,
                style = MonoStyles.LargeFigure,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MonoStyles.SmallFigure,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PriceLadderGauge(
    entryPrice: Double,
    estimatedListing: Double,
    stopLoss: Double,
    target1: Double,
    target2: Double
) {
    val financeColors = LocalFinanceColors.current
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val entryColor = MaterialTheme.colorScheme.onSurfaceVariant
    val t2Color = MaterialTheme.colorScheme.tertiary

    val minVal = minOf(stopLoss, entryPrice, estimatedListing, target1, target2) * 0.96
    val maxVal = maxOf(stopLoss, entryPrice, estimatedListing, target1, target2) * 1.04
    val span = max(1.0, maxVal - minVal)

    fun pos(v: Double): Float = ((v - minVal) / span).toFloat().coerceIn(0.03f, 0.97f)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
        ) {
            val cy = size.height / 2f
            val barH = 6.dp.toPx()
            val radius = CornerRadius(barH / 2f, barH / 2f)

            // Base track
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, cy - barH / 2f),
                size = Size(size.width, barH),
                cornerRadius = radius
            )

            // Green profit zone between Entry and Target 2
            val entryX = size.width * pos(entryPrice)
            val t2X = size.width * pos(target2)
            if (t2X > entryX) {
                drawRoundRect(
                    color = financeColors.gain.copy(alpha = 0.35f),
                    topLeft = Offset(entryX, cy - barH / 2f),
                    size = Size(t2X - entryX, barH),
                    cornerRadius = radius
                )
            }

            // Risk zone between Stop-Loss and Entry (if SL < Entry)
            val slX = size.width * pos(stopLoss)
            if (slX < entryX) {
                drawRoundRect(
                    color = financeColors.loss.copy(alpha = 0.4f),
                    topLeft = Offset(slX, cy - barH / 2f),
                    size = Size(entryX - slX, barH),
                    cornerRadius = radius
                )
            }

            // Markers
            drawCircle(color = financeColors.loss, radius = 5.dp.toPx(), center = Offset(slX, cy))
            drawCircle(color = entryColor, radius = 4.5.dp.toPx(), center = Offset(entryX, cy))
            drawCircle(color = financeColors.gain, radius = 5.5.dp.toPx(), center = Offset(size.width * pos(target1), cy))
            drawCircle(color = t2Color, radius = 5.dp.toPx(), center = Offset(t2X, cy))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "SL ${Formatters.formatInr(stopLoss)}",
                style = MonoStyles.SmallFigure,
                color = financeColors.loss
            )
            Text(
                text = "Issue ${Formatters.formatInr(entryPrice)}",
                style = MonoStyles.SmallFigure,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "T1 ${Formatters.formatInr(target1)}",
                style = MonoStyles.SmallFigure,
                color = financeColors.gain
            )
            Text(
                text = "T2 ${Formatters.formatInr(target2)}",
                style = MonoStyles.SmallFigure,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrategyTargetEditorSheet(
    initialPlan: CustomIpoStrategyPlan,
    liveGmp: Double?,
    isAlreadyCustomized: Boolean,
    onDismiss: () -> Unit,
    onSave: (CustomIpoStrategyPlan) -> Unit,
    onResetOrDelete: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current

    var ipoName by remember(initialPlan.ipoId) { mutableStateOf(initialPlan.ipoName) }
    var board by remember(initialPlan.ipoId) { mutableStateOf(initialPlan.board) }
    var stance by remember(initialPlan.ipoId) { mutableStateOf(initialPlan.stance) }
    var entryText by remember(initialPlan.ipoId) { mutableStateOf(formatCleanDecimal(initialPlan.entryPrice)) }
    var lotSizeText by remember(initialPlan.ipoId) { mutableStateOf(initialPlan.lotSize.toString()) }
    var allottedLots by remember(initialPlan.ipoId) { mutableIntStateOf(initialPlan.allottedLots) }
    var t1Text by remember(initialPlan.ipoId) { mutableStateOf(formatCleanDecimal(initialPlan.target1Price)) }
    var t2Text by remember(initialPlan.ipoId) { mutableStateOf(formatCleanDecimal(initialPlan.target2Price)) }
    var slText by remember(initialPlan.ipoId) { mutableStateOf(formatCleanDecimal(initialPlan.stopLossPrice)) }
    var bookPct by remember(initialPlan.ipoId) { mutableIntStateOf(initialPlan.bookAtOpenPercent) }
    var trailingSlPct by remember(initialPlan.ipoId) { mutableDoubleStateOf(initialPlan.trailingStopPercent) }
    var notes by remember(initialPlan.ipoId) { mutableStateOf(initialPlan.notes) }

    val entryVal = entryText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: initialPlan.entryPrice
    val lotSizeVal = lotSizeText.toIntOrNull()?.coerceAtLeast(1) ?: initialPlan.lotSize
    val t1Val = t1Text.toDoubleOrNull()?.coerceAtLeast(1.0) ?: initialPlan.target1Price
    val t2Val = t2Text.toDoubleOrNull()?.coerceAtLeast(1.0) ?: initialPlan.target2Price
    val slVal = slText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: initialPlan.stopLossPrice
    val totalShares = lotSizeVal * allottedLots
    val estListing = if (liveGmp != null) max(1.0, entryVal + liveGmp) else t1Val

    val t1Profit = (t1Val - entryVal) * totalShares
    val t2Profit = (t2Val - entryVal) * totalShares
    val slPnl = (slVal - entryVal) * totalShares

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (initialPlan.isCustomIpoEntry) "Custom IPO Strategy" else "Set Listing Targets",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!initialPlan.isCustomIpoEntry) {
                        Text(
                            text = initialPlan.ipoName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (isAlreadyCustomized) {
                    TextButton(
                        onClick = { onResetOrDelete(initialPlan.ipoId) },
                        modifier = Modifier.testTag("reset_or_delete_strategy_btn")
                    ) {
                        Icon(
                            imageVector = if (initialPlan.isCustomIpoEntry) Icons.Rounded.DeleteOutline else Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = financeColors.loss,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (initialPlan.isCustomIpoEntry) "Delete" else "Auto",
                            color = financeColors.loss
                        )
                    }
                }
            }

            // Custom IPO Name + Board when creating a custom IPO strategy
            if (initialPlan.isCustomIpoEntry) {
                OutlinedTextField(
                    value = ipoName,
                    onValueChange = { ipoName = it },
                    label = { Text("IPO Company Name") },
                    placeholder = { Text("e.g., Acme FinTech Ltd") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_ipo_name_input")
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    IpoBoard.entries.forEachIndexed { idx, b ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(idx, IpoBoard.entries.size),
                            selected = board == b,
                            onClick = { board = b }
                        ) {
                            Text(b.label)
                        }
                    }
                }
            }

            // Live Profit Preview at Target 1, Target 2, Stop-Loss
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, financeColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EditorPreviewStat(
                        label = "T1 Profit",
                        value = Formatters.formatInr(t1Profit, showSign = true),
                        color = if (t1Profit >= 0) financeColors.gain else financeColors.loss,
                        modifier = Modifier.weight(1f)
                    )
                    EditorPreviewStat(
                        label = "T2 Profit",
                        value = Formatters.formatInr(t2Profit, showSign = true),
                        color = if (t2Profit >= 0) MaterialTheme.colorScheme.tertiary else financeColors.loss,
                        modifier = Modifier.weight(1f)
                    )
                    EditorPreviewStat(
                        label = "At SL",
                        value = Formatters.formatInr(slPnl, showSign = true),
                        color = if (slPnl >= 0) financeColors.amber else financeColors.loss,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Strategy Stance Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Listing-Day Stance",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ListingStance.entries, key = { it.name }) { option ->
                        val selected = stance == option
                        FilterChip(
                            selected = selected,
                            onClick = { stance = option },
                            label = { Text(option.shortLabel) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("stance_chip_${option.name.lowercase()}")
                        )
                    }
                }
            }

            // Entry Price, Lot Size & Allotted Lots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = entryText,
                    onValueChange = { entryText = it },
                    label = { Text("Issue / Entry (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MonoStyles.MediumFigure,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_entry_price")
                )
                OutlinedTextField(
                    value = lotSizeText,
                    onValueChange = { lotSizeText = it },
                    label = { Text("Lot Size") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MonoStyles.MediumFigure,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("editor_lot_size")
                )
            }

            // Allotted Lots Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Allotted Lots",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$totalShares total shares · Capital ${Formatters.formatInr(entryVal * totalShares)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                        IconButton(
                            onClick = { if (allottedLots > 1) allottedLots-- },
                            enabled = allottedLots > 1
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease allotted lots")
                        }
                    }
                    Text(
                        text = allottedLots.toString(),
                        style = MonoStyles.LargeFigure,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        IconButton(
                            onClick = { if (allottedLots < 100) allottedLots++ }
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Increase allotted lots",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Target 1 Price + Quick Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = t1Text,
                    onValueChange = { t1Text = it },
                    label = { Text("Target 1 — Listing / Primary Target (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MonoStyles.MediumFigure,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_target1_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (liveGmp != null) {
                        AssistChip(
                            onClick = { t1Text = formatCleanDecimal(roundHalf(estListing)) },
                            label = { Text("At GMP (${Formatters.formatInr(estListing)})") }
                        )
                    }
                    AssistChip(
                        onClick = { t1Text = formatCleanDecimal(roundHalf(entryVal * 1.15)) },
                        label = { Text("+15%") }
                    )
                    AssistChip(
                        onClick = { t1Text = formatCleanDecimal(roundHalf(entryVal * 1.30)) },
                        label = { Text("+30%") }
                    )
                }
            }

            // Target 2 Price + Quick Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = t2Text,
                    onValueChange = { t2Text = it },
                    label = { Text("Target 2 — Stretch / Momentum Target (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MonoStyles.MediumFigure,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_target2_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { t2Text = formatCleanDecimal(roundHalf(t1Val * 1.05)) },
                        label = { Text("+5% T1 (UC)") }
                    )
                    AssistChip(
                        onClick = { t2Text = formatCleanDecimal(roundHalf(t1Val * 1.15)) },
                        label = { Text("+15% T1") }
                    )
                    AssistChip(
                        onClick = { t2Text = formatCleanDecimal(roundHalf(entryVal * 1.50)) },
                        label = { Text("+50% Issue") }
                    )
                }
            }

            // Stop-Loss Price + Quick Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = slText,
                    onValueChange = { slText = it },
                    label = { Text("Stop-Loss Price (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MonoStyles.MediumFigure,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_stoploss_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { slText = formatCleanDecimal(roundHalf(entryVal)) },
                        label = { Text("Cost (${Formatters.formatInr(entryVal)})") }
                    )
                    AssistChip(
                        onClick = { slText = formatCleanDecimal(roundHalf(max(1.0, estListing * 0.93))) },
                        label = { Text("-7% Listing") }
                    )
                    AssistChip(
                        onClick = { slText = formatCleanDecimal(roundHalf(max(1.0, entryVal * 0.92))) },
                        label = { Text("-8% Issue") }
                    )
                }
            }

            // Book at Open % Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Book at Listing Open",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$bookPct% Book · ${100 - bookPct}% Trail",
                        style = MonoStyles.SmallFigure,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = bookPct.toFloat(),
                    onValueChange = { bookPct = ((it / 5f).roundToInt() * 5).coerceIn(0, 100) },
                    valueRange = 0f..100f,
                    modifier = Modifier.testTag("editor_book_percent_slider")
                )
            }

            // Trailing SL % Presets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Trailing Stop-Loss % (Post-Open)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3.0, 5.0, 7.0, 10.0).forEach { pct ->
                        FilterChip(
                            selected = abs(trailingSlPct - pct) < 0.2,
                            onClick = { trailingSlPct = pct },
                            label = { Text("${pct.roundToInt()}%") }
                        )
                    }
                }
            }

            // Personal Listing-Day Trade Note
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Personal Listing-Day Note (optional)") },
                placeholder = { Text("e.g., Exit 50% in pre-open if > T1, trail rest for Q2 results") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_notes_input")
            )

            // Save CTA
            Button(
                onClick = {
                    onSave(
                        initialPlan.copy(
                            ipoName = ipoName,
                            board = board,
                            stance = stance,
                            entryPrice = entryVal,
                            lotSize = lotSizeVal,
                            allottedLots = allottedLots,
                            target1Price = t1Val,
                            target2Price = t2Val,
                            stopLossPrice = slVal,
                            bookAtOpenPercent = bookPct,
                            trailingStopPercent = trailingSlPct,
                            notes = notes.trim()
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_strategy_targets_button")
            ) {
                Text(
                    text = "Save IPO Targets & Strategy",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun EditorPreviewStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoStyles.MediumFigure,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun roundHalf(v: Double): Double = round(v * 2.0) / 2.0

private fun formatCleanDecimal(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value)
    }
}
