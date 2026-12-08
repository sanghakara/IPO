package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbAlt
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ProStrategyEngine
import com.example.domain.StockPredictionEngine
import com.example.model.InvestDecision
import com.example.model.LongTermStockAnalysis
import com.example.model.MySavedStockAnalysis
import com.example.model.SavedStockEntry
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters
import java.util.Locale

val popularQuickAddStocks = listOf(
    SavedStockEntry("TATASTEEL.NS", "TATASTEEL", "Tata Steel", "Metals & Steel"),
    SavedStockEntry("ETERNAL.NS", "ETERNAL", "Eternal (Zomato)", "Consumer Tech"),
    SavedStockEntry("SUZLON.NS", "SUZLON", "Suzlon Energy", "Renewable Power"),
    SavedStockEntry("IRFC.NS", "IRFC", "Indian Railway Finance", "PSU Finance"),
    SavedStockEntry("RELIANCE.NS", "RELIANCE", "Reliance Industries", "Energy & Telecom"),
    SavedStockEntry("TATAPOWER.NS", "TATAPOWER", "Tata Power", "Power & EV"),
    SavedStockEntry("HDFCBANK.NS", "HDFCBANK", "HDFC Bank", "Private Bank"),
    SavedStockEntry("YESBANK.NS", "YESBANK", "Yes Bank", "Private Bank")
)

@Composable
fun InvestDecisionBadge(
    decision: InvestDecision,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val (bg, fg, icon) = when (decision) {
        InvestDecision.INVEST_NOW -> Triple(
            financeColors.gainContainer,
            financeColors.onGainContainer,
            Icons.Rounded.CheckCircle
        )
        InvestDecision.ACCUMULATE_ON_DIPS -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.AutoMirrored.Rounded.TrendingUp
        )
        InvestDecision.WAIT_AND_WATCH -> Triple(
            financeColors.amberContainer,
            financeColors.onAmberContainer,
            Icons.Rounded.HourglassEmpty
        )
        InvestDecision.DO_NOT_INVEST -> Triple(
            financeColors.lossContainer,
            financeColors.onLossContainer,
            Icons.Rounded.DoNotDisturbAlt
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = decision.actionTitle,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = decision.badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyStocksEmptyCard(
    onQuickAddStock: (SavedStockEntry) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("my_stocks_empty_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp).size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Your Stocks for Predictions",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Use the search bar above to add any NSE, BSE, or US stock — we'll tell you whether to invest or avoid, with 3M, 6M, 1Y & 2Y targets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = financeColors.cardBorder)

            Text(
                text = "Quick-Add Popular NSE Stocks",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                popularQuickAddStocks.forEach { stock ->
                    AssistChip(
                        onClick = { onQuickAddStock(stock) },
                        label = {
                            Text(
                                text = stock.shortSymbol,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add ${stock.shortSymbol}",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            leadingIconContentColor = MaterialTheme.colorScheme.primary
                        ),
                        border = BorderStroke(1.dp, financeColors.cardBorder),
                        modifier = Modifier.testTag("quick_add_${stock.shortSymbol.lowercase(Locale.US)}")
                    )
                }
            }
        }
    }
}

@Composable
fun MySavedStockCard(
    item: MySavedStockAnalysis,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val stock = item.longTerm
    val pred = item.prediction
    val playbook = remember(stock) { ProStrategyEngine.buildPlaybook(stock) }
    val dayPositive = stock.dayChangePercent >= 0.0
    val dayColor = if (dayPositive) financeColors.gain else financeColors.loss

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("my_stock_card_${stock.symbol.lowercase(Locale.US)}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Broker-Style Scrip Header + Live LTP + Remove Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stock.symbol,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = stock.yahooSymbol.substringAfter(".", "EQ"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = "${stock.displayName} · ${stock.sectorOrTag}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatCurrencyPrice(stock.lastPrice, stock.currencySymbol),
                            style = MonoStyles.LargeFigure,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = Formatters.formatPercent(stock.dayChangePercent),
                            style = MonoStyles.SmallFigure,
                            fontWeight = FontWeight.SemiBold,
                            color = dayColor
                        )
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .testTag("remove_my_stock_${stock.symbol.lowercase(Locale.US)}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove ${stock.symbol} from My Stocks",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Decision Badge + Confidence + Mini Chart
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InvestDecisionBadge(decision = pred.decision)
                        MarketStageBadge(stage = playbook.stage)
                    }
                    Text(
                        text = "${pred.decision.actionTitle} · ${playbook.strategyPassCount}/${playbook.totalStrategies} Pro Rules",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LongTermPriceDmaChart(
                    closes = stock.chartCloses,
                    sma50 = stock.chartSma50,
                    sma200 = stock.chartSma200,
                    isBullish = pred.decision.isPositive,
                    modifier = Modifier.size(width = 100.dp, height = 38.dp)
                )
            }

            // Plain-English Invest / Avoid Explanation
            Text(
                text = pred.plainVerdict,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // 4-Horizon Price Predictions Strip: 3M, 6M, 1Y, 2Y
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PredictionCell(
                        label = "3M Est.",
                        price = "${stock.currencySymbol}${formatShortPrice(pred.target3Month)}",
                        pct = Formatters.formatPercent(pred.upside3MonthPercent),
                        color = if (pred.upside3MonthPercent >= 0) financeColors.gain else financeColors.loss,
                        modifier = Modifier.weight(1f)
                    )
                    PredictionCell(
                        label = "6M Est.",
                        price = "${stock.currencySymbol}${formatShortPrice(pred.target6Month)}",
                        pct = Formatters.formatPercent(pred.upside6MonthPercent),
                        color = if (pred.upside6MonthPercent >= 0) financeColors.gain else financeColors.loss,
                        modifier = Modifier.weight(1f)
                    )
                    PredictionCell(
                        label = "1Y Target",
                        price = "${stock.currencySymbol}${formatShortPrice(pred.target1Year)}",
                        pct = Formatters.formatPercent(pred.upside1YearPercent),
                        color = financeColors.gain,
                        modifier = Modifier.weight(1f)
                    )
                    PredictionCell(
                        label = "2Y Target",
                        price = "${stock.currencySymbol}${formatShortPrice(pred.target2Year)}",
                        pct = Formatters.formatPercent(pred.upside2YearPercent),
                        color = financeColors.gain,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(color = financeColors.cardBorder)

            // Footer: Exact Pro Buy / Sell Point + Full Playbook CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = playbook.exactBuySummary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (playbook.shouldAvoidFreshBuy) financeColors.loss else financeColors.gain,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${playbook.exactSellSummary} · SL ${stock.currencySymbol}${formatShortPrice(playbook.hardStopLossPrice)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Full Analysis",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open full analysis",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StockPredictionVerdictCard(
    stock: LongTermStockAnalysis,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val pred = remember(stock) { StockPredictionEngine.buildPrediction(stock) }
    val borderColor = when (pred.decision) {
        InvestDecision.INVEST_NOW -> financeColors.gain.copy(alpha = 0.45f)
        InvestDecision.ACCUMULATE_ON_DIPS -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        InvestDecision.WAIT_AND_WATCH -> financeColors.amber.copy(alpha = 0.45f)
        InvestDecision.DO_NOT_INVEST -> financeColors.loss.copy(alpha = 0.45f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stock_prediction_verdict_card"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, borderColor)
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "SHOULD YOU INVEST?",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = pred.decision.actionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                InvestDecisionBadge(decision = pred.decision)
            }

            Text(
                text = pred.plainVerdict,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PredictionCell(
                        label = "3M Est.",
                        price = "${stock.currencySymbol}${formatShortPrice(pred.target3Month)}",
                        pct = Formatters.formatPercent(pred.upside3MonthPercent),
                        color = if (pred.upside3MonthPercent >= 0) financeColors.gain else financeColors.loss,
                        modifier = Modifier.weight(1f)
                    )
                    PredictionCell(
                        label = "6M Est.",
                        price = "${stock.currencySymbol}${formatShortPrice(pred.target6Month)}",
                        pct = Formatters.formatPercent(pred.upside6MonthPercent),
                        color = if (pred.upside6MonthPercent >= 0) financeColors.gain else financeColors.loss,
                        modifier = Modifier.weight(1f)
                    )
                    PredictionCell(
                        label = "1Y Est.",
                        price = "${stock.currencySymbol}${formatShortPrice(pred.target1Year)}",
                        pct = Formatters.formatPercent(pred.upside1YearPercent),
                        color = financeColors.gain,
                        modifier = Modifier.weight(1f)
                    )
                    PredictionCell(
                        label = "2Y Est.",
                        price = "${stock.currencySymbol}${formatShortPrice(pred.target2Year)}",
                        pct = Formatters.formatPercent(pred.upside2YearPercent),
                        color = financeColors.gain,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PredictionCell(
    label: String,
    price: String,
    pct: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = price,
            style = MonoStyles.SmallFigure,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = pct,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1
        )
    }
}
