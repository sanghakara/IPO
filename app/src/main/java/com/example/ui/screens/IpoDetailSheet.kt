package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.FivePillarIntelligenceEngine
import com.example.domain.IpoProfitCalculator
import com.example.model.IpoBoard
import com.example.model.IpoItem
import com.example.model.MacroGeopoliticalSnapshot
import com.example.model.ProfitCalculationInput
import com.example.model.SubscriptionTier
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IpoDetailSheet(
    ipo: IpoItem,
    isWatchlisted: Boolean,
    macroSnapshot: MacroGeopoliticalSnapshot? = null,
    onDismiss: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onOpenInCalculator: () -> Unit,
    onOpenStrategy: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current

    val quickPreview = remember(ipo) {
        val defaultTier = if (ipo.board == IpoBoard.SME) SubscriptionTier.SME_RETAIL else SubscriptionTier.RETAIL
        val safePrice = if (ipo.priceMax > 0.0) ipo.priceMax else 100.0
        val minLots = IpoProfitCalculator.computeMinLotsForTier(defaultTier, safePrice, ipo.lotSize)
        IpoProfitCalculator.calculate(
            ProfitCalculationInput(
                selectedIpoId = ipo.id,
                ipoName = ipo.name,
                board = ipo.board,
                tier = defaultTier,
                issuePrice = safePrice,
                gmp = ipo.gmp,
                lotSize = ipo.lotSize,
                lotsApplied = minLots,
                categorySubscription = ipo.subscriptionTotal?.coerceAtLeast(1.0) ?: 5.0
            )
        )
    }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = ipo.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge(status = ipo.status)
                        BoardBadge(board = ipo.board)
                    }
                }
                IconButton(
                    onClick = onToggleWatchlist,
                    modifier = Modifier.testTag("detail_bookmark_button")
                ) {
                    Icon(
                        imageVector = if (isWatchlisted) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Toggle Watchlist",
                        tint = if (isWatchlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Key GMP & Pricing grid
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, financeColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DetailStat(
                            label = "Live GMP",
                            value = "${Formatters.formatInr(ipo.gmp, showSign = true)} (${Formatters.formatPercent(ipo.gmpPercent)})",
                            highlightColor = if (ipo.gmp >= 0) financeColors.gain else financeColors.loss,
                            modifier = Modifier.weight(1f)
                        )
                        DetailStat(
                            label = "Est. Listing",
                            value = if (ipo.estimatedListingPrice > 0) Formatters.formatInr(ipo.estimatedListingPrice) else "TBA",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DetailStat(
                            label = "Price Band",
                            value = ipo.priceBandLabel,
                            modifier = Modifier.weight(1f)
                        )
                        DetailStat(
                            label = "Lot Size",
                            value = "${ipo.lotSize} Shares",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DetailStat(
                            label = "1-Lot Capital",
                            value = Formatters.formatInr(ipo.minLotInvestment),
                            modifier = Modifier.weight(1f)
                        )
                        DetailStat(
                            label = "Subscription",
                            value = Formatters.formatSubscription(ipo.subscriptionTotal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Share Market Guru Verdict & 3-Day Post-Listing Forecast (calibrated by live 5-Pillar Macro/Geo data)
            val guruInsight = remember(ipo, macroSnapshot) {
                com.example.domain.MarketGuruAdvisor.analyze(ipo, macroSnapshot)
            }
            MarketGuruAdvisoryPanel(
                insight = guruInsight,
                issuePrice = if (ipo.priceMax > 0.0) ipo.priceMax else 100.0
            )

            val ipoFivePillar = remember(ipo, macroSnapshot) {
                FivePillarIntelligenceEngine.evaluateIpoMacroContext(ipo, macroSnapshot)
            }
            FivePillarBreakdownCard(
                report = ipoFivePillar,
                title = "5-Pillar IPO Context (Macro, VIX & Geopolitics)",
                initiallyExpanded = false
            )

            // Timeline milestones
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Issue Schedule & Details",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TimelineRow("Open Date", ipo.openDate ?: "TBA")
                TimelineRow("Close Date", ipo.closeDate ?: "TBA")
                TimelineRow("Allotment Date", ipo.allotmentDate ?: "TBA")
                TimelineRow("Listing Date", ipo.listingDate ?: "TBA")
                ipo.issueSizeLabel?.let { TimelineRow("Issue Size", it) }
                ipo.gmpRangeLabel?.let { TimelineRow("Tracker GMP Range", it) }
                ipo.confidenceLabel?.let { TimelineRow("Feed Confidence", it) }
                TimelineRow("Data Source", ipo.sourceName)
            }

            // Quick tier snapshot
            if (ipo.priceMax > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick Profit Preview by Tier",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    quickPreview.tierComparison.forEach { row ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, financeColors.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${row.tier.shortName} (${row.recommendedLots} lot${if (row.recommendedLots > 1) "s" else ""})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Capital ${Formatters.formatInrCompact(row.capitalRequired)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = Formatters.formatInr(row.netProfitIfWon, showSign = true),
                                    style = MonoStyles.LargeFigure,
                                    color = if (row.netProfitIfWon >= 0) financeColors.gain else financeColors.loss
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
                onClick = onOpenStrategy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("detail_open_strategy_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.TrackChanges,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Set Listing-Day Strategy & Targets",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Button(
                onClick = onOpenInCalculator,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("detail_open_calculator_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Customize Tiers & Calculate Profit",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun DetailStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlightColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoStyles.MediumFigure,
            color = highlightColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TimelineRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoStyles.SmallFigure,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
