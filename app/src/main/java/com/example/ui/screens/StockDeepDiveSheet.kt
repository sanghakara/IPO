package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CompanyBackData
import com.example.model.DeepDiveHorizonTab
import com.example.model.DualHorizonStockReport
import com.example.model.IndicatorBias
import com.example.model.IntradayAssetAnalysis
import com.example.model.LongTermStockAnalysis
import com.example.model.MacroGeopoliticalSnapshot
import com.example.ui.StockDeepDiveState
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDeepDiveSheet(
    state: StockDeepDiveState,
    initialTab: DeepDiveHorizonTab,
    macroSnapshot: MacroGeopoliticalSnapshot? = null,
    isSavedInMyStocks: Boolean = false,
    onToggleSaveStock: ((DualHorizonStockReport) -> Unit)? = null,
    onDismiss: () -> Unit,
    onRetry: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by rememberSaveable(state) { mutableStateOf(initialTab) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        when (state) {
            is StockDeepDiveState.Hidden -> Unit
            is StockDeepDiveState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(strokeWidth = 3.dp)
                    Text(
                        text = "Analyzing ${state.displayLabel}…",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Fetching 2-Year Daily candles (50/200 DMA, CAGR, MACD) & Live 5-Min Intraday indicators (Supertrend, VWAP, RSI)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is StockDeepDiveState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = "Error",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Unable to Analyze ${state.displayLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.testTag("deep_dive_retry_button")
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }

            is StockDeepDiveState.Ready -> {
                StockDeepDiveContent(
                    report = state.report,
                    macroSnapshot = macroSnapshot,
                    selectedTab = selectedTab,
                    isSavedInMyStocks = isSavedInMyStocks,
                    onToggleSaveStock = onToggleSaveStock,
                    onSelectTab = { selectedTab = it },
                    onDismiss = onDismiss
                )
            }
        }
    }
}

@Composable
private fun StockDeepDiveContent(
    report: DualHorizonStockReport,
    macroSnapshot: MacroGeopoliticalSnapshot?,
    selectedTab: DeepDiveHorizonTab,
    isSavedInMyStocks: Boolean,
    onToggleSaveStock: ((DualHorizonStockReport) -> Unit)?,
    onSelectTab: (DeepDiveHorizonTab) -> Unit,
    onDismiss: () -> Unit
) {
    val activePrice = report.intraday?.lastPrice ?: report.longTerm?.lastPrice ?: 0.0
    val currency = report.longTerm?.currencySymbol ?: report.intraday?.currencySymbol ?: "₹"

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("stock_deep_dive_sheet"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = report.symbol,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = report.yahooSymbol,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${report.displayName} · ${report.sectorOrTag}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = formatCurrencyPrice(activePrice, currency),
                            style = MonoStyles.LargeFigure,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (onToggleSaveStock != null) {
                            val fc = LocalFinanceColors.current
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onToggleSaveStock(report) }
                                    .testTag("deep_dive_save_stock_button"),
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSavedInMyStocks) fc.gainContainer else MaterialTheme.colorScheme.primary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSavedInMyStocks) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = if (isSavedInMyStocks) "Saved in My Stocks" else "Add to My Stocks",
                                        tint = if (isSavedInMyStocks) fc.onGainContainer else MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isSavedInMyStocks) "In My Stocks" else "Add to My Stocks",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSavedInMyStocks) fc.onGainContainer else MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("deep_dive_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close stock analysis"
                    )
                }
            }
        }

        // Horizon Toggle: 1-2Y Long Term | Intraday Signals
        item(key = "horizon_tabs") {
            val tabs = DeepDiveHorizonTab.entries
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deep_dive_horizon_tabs")
            ) {
                tabs.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.testTag("deep_dive_tab_${tab.name.lowercase(Locale.US)}")
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            DeepDiveHorizonTab.LONG_TERM_1_2Y -> {
                val lt = report.longTerm
                if (lt == null) {
                    item(key = "lt_missing") {
                        Text(
                            text = "2-Year daily history is unavailable for this ticker.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    item(key = "lt_section") {
                        LongTermDeepDiveSection(
                            stock = lt,
                            macro = macroSnapshot,
                            backData = report.companyBackData
                        )
                    }
                }
            }

            DeepDiveHorizonTab.INTRADAY_INDICATORS -> {
                val intra = report.intraday
                if (intra == null) {
                    item(key = "intra_missing") {
                        Text(
                            text = "Live 5-minute intraday candles are unavailable for this ticker.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    item(key = "intra_section") {
                        IntradayDeepDiveSection(asset = intra)
                    }
                }
            }
        }
    }
}

@Composable
private fun LongTermDeepDiveSection(
    stock: LongTermStockAnalysis,
    macro: MacroGeopoliticalSnapshot?,
    backData: CompanyBackData?
) {
    val financeColors = LocalFinanceColors.current
    val playbook = remember(stock, macro, backData) {
        com.example.domain.ProStrategyEngine.buildPlaybook(
            stock = stock,
            macro = macro,
            backData = backData
        )
    }
    val pred = remember(stock) { com.example.domain.StockPredictionEngine.buildPrediction(stock) }
    var capital by rememberSaveable(stock.yahooSymbol) { mutableDoubleStateOf(100_000.0) }
    val capitalPresets = listOf(25_000.0, 50_000.0, 100_000.0, 250_000.0, 500_000.0)
    val calibrated1YTarget = playbook.sellLadder.getOrNull(1)?.targetPrice ?: stock.target1Year
    val calibrated2YTarget = playbook.sellLadder.getOrNull(2)?.targetPrice ?: stock.target2Year
    val calibratedStop = playbook.hardStopLossPrice

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Card 1: Single Unified Decision + Stability Note + 2-Year Trend Chart
        Surface(
            modifier = Modifier.testTag("stock_prediction_verdict_card"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, financeColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InvestDecisionBadge(decision = pred.decision)
                    MarketStageBadge(stage = playbook.stage)
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = pred.decision.actionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Weekly-trend signal · Ignores 1-day price noise",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = playbook.bestActionHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Clean 2-Year Multi-Overlay Chart
                LongTermPriceDmaChart(
                    closes = stock.chartCloses,
                    sma50 = stock.chartSma50,
                    sma200 = stock.chartSma200,
                    isBullish = stock.verdict.isBullish || stock.twoYearCagrPercent >= 0.0,
                    buyZoneLow = stock.buyZoneLow,
                    buyZoneHigh = stock.buyZoneHigh,
                    targetPrice = calibrated1YTarget,
                    stopLossPrice = calibratedStop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ChartLegendDot("Price", if (stock.verdict.isBullish) financeColors.gain else financeColors.loss)
                    ChartLegendDot("50 DMA", financeColors.amber)
                    ChartLegendDot("200 DMA", MaterialTheme.colorScheme.tertiary)
                    ChartLegendDot("Buy Zone", financeColors.gain.copy(alpha = 0.5f))
                }

                // 52-Week Low / High Position Bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "52W Low ${formatCurrencyPrice(stock.week52Low, stock.currencySymbol)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "52W High ${formatCurrencyPrice(stock.week52High, stock.currencySymbol)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { stock.positionIn52WeekRange.toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        // Card 2 & 3: Unified Buy/Sell/Stop-Loss Plan + 5-Pillar Calibration + Expandable Strategy Proof
        ProStrategyPlaybookSection(
            stock = stock,
            macro = macro,
            backData = backData
        )

        // Card 4: Simple Capital & Risk Calculator
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, financeColors.cardBorder)
        ) {
            val shares = floor(capital / max(1.0, stock.lastPrice)).toInt().coerceAtLeast(1)
            val deployed = shares * stock.lastPrice
            val profit1Y = shares * (calibrated1YTarget - stock.lastPrice)
            val profit2Y = shares * (calibrated2YTarget - stock.lastPrice)
            val maxLoss = shares * (stock.lastPrice - calibratedStop)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Quick Investment Simulator",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(capitalPresets) { amt ->
                        val label = if (stock.currencySymbol == "₹") {
                            Formatters.formatInrCompact(amt)
                        } else {
                            String.format(Locale.US, "%s%.0fK", stock.currencySymbol, amt / 1000.0)
                        }
                        FilterChip(
                            selected = capital == amt,
                            onClick = { capital = amt },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("lt_capital_${amt.toInt()}")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlanBox(
                        title = "Qty ($shares sh)",
                        value = formatCurrencyPrice(deployed, stock.currencySymbol),
                        sub = "Invest in 3 steps",
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    PlanBox(
                        title = "Est. 1Y / 2Y Gain",
                        value = "+${formatCurrencyPrice(profit1Y, stock.currencySymbol)}",
                        sub = "2Y: +${formatCurrencyPrice(profit2Y, stock.currencySymbol)}",
                        accent = financeColors.gain,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "Max risk if Stop-Loss (${formatCurrencyPrice(calibratedStop, stock.currencySymbol)}) hits: -${formatCurrencyPrice(maxLoss, stock.currencySymbol)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = financeColors.loss
                )
            }
        }
    }
}

@Composable
private fun IntradayDeepDiveSection(asset: IntradayAssetAnalysis) {
    val financeColors = LocalFinanceColors.current
    var tradingCapital by rememberSaveable(asset.symbol) { mutableDoubleStateOf(100_000.0) }
    var riskPercent by rememberSaveable(asset.symbol) { mutableDoubleStateOf(1.0) }

    val riskPerShare = max(0.25, abs(asset.entryPrice - asset.stopLoss))
    val maxRiskRupees = tradingCapital * (riskPercent / 100.0)
    val safeQty = max(1, floor(maxRiskRupees / riskPerShare).toInt())
    val t1Profit = safeQty * abs(asset.target1 - asset.entryPrice)
    val t2Profit = safeQty * abs(asset.target2 - asset.entryPrice)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Signal + Confluence Summary
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, financeColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "INTRADAY 5-MIN SIGNAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${asset.bullishIndicatorCount} Bullish · ${asset.bearishIndicatorCount} Bearish (6 Indicators)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IntradaySignalBadge(signal = asset.signal)
                }

                if (asset.sparklinePrices.size >= 2) {
                    IntradaySparklineChart(
                        prices = asset.sparklinePrices,
                        vwap = asset.vwap,
                        isPositive = asset.changePoints >= 0.0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                    )
                }

                // Entry / T1 / T2 / SL
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlanBox(
                        title = if (asset.signal.isBearish) "Sell Below" else "Buy Above",
                        value = formatCurrencyPrice(asset.entryPrice, asset.currencySymbol),
                        sub = "R:R 1:${String.format(Locale.US, "%.1f", asset.riskReward)}",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    PlanBox(
                        title = "Stop-Loss",
                        value = formatCurrencyPrice(asset.stopLoss, asset.currencySymbol),
                        sub = "ATR ${String.format(Locale.US, "%.1f", asset.atr14)}",
                        accent = financeColors.loss,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlanBox(
                        title = "Intraday Target 1",
                        value = formatCurrencyPrice(asset.target1, asset.currencySymbol),
                        sub = "Book 50% qty",
                        accent = financeColors.gain,
                        modifier = Modifier.weight(1f)
                    )
                    PlanBox(
                        title = "Intraday Target 2",
                        value = formatCurrencyPrice(asset.target2, asset.currencySymbol),
                        sub = "Trail to VWAP/ST",
                        accent = financeColors.gain,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 6-Indicator Live Intraday Matrix
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, financeColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Live 6-Indicator Confluence Matrix",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                IntradayIndicatorMatrixGrid(votes = asset.indicatorVotes)
            }
        }

        // Interactive Intraday Position Sizer
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, financeColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Intraday Risk & Quantity Sizer",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Trading Capital",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(50_000.0 to "50K", 100_000.0 to "1L", 250_000.0 to "2.5L", 500_000.0 to "5L")) { (cap, lbl) ->
                        FilterChip(
                            selected = tradingCapital == cap,
                            onClick = { tradingCapital = cap },
                            label = { Text("${asset.currencySymbol}$lbl") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
                Text(
                    text = "Risk per Trade",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0.5, 1.0, 1.5, 2.0)) { r ->
                        FilterChip(
                            selected = riskPercent == r,
                            onClick = { riskPercent = r },
                            label = { Text("${r}% Risk") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlanBox(
                        title = "Safe Quantity",
                        value = "$safeQty shares",
                        sub = "Risk ${formatCurrencyPrice(maxRiskRupees, asset.currencySymbol)}",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    PlanBox(
                        title = "T1 / T2 Profit",
                        value = "+${formatCurrencyPrice(t1Profit, asset.currencySymbol)}",
                        sub = "T2: +${formatCurrencyPrice(t2Profit, asset.currencySymbol)}",
                        accent = financeColors.gain,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Rationale bullets
        if (asset.reasons.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, financeColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Intraday Technical Rationale",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    asset.reasons.forEach { reason ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 2.dp).size(14.dp)
                            )
                            Text(
                                text = reason,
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

@Composable
private fun PlanBox(
    title: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MonoStyles.SmallFigure,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
