package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BreakoutStage
import com.example.model.Under50StockOpportunity
import com.example.model.VolatilityRiskLevel
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters
import java.util.Locale

@Composable
fun BreakoutStageBadge(
    stage: BreakoutStage,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val (bg, fg, icon) = when (stage) {
        BreakoutStage.COILED_BREAKOUT -> Triple(
            financeColors.gainContainer,
            financeColors.onGainContainer,
            Icons.Rounded.LocalFireDepartment
        )
        BreakoutStage.EARLY_MOMENTUM, BreakoutStage.VALUE_ACCUMULATION -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.AutoMirrored.Rounded.TrendingUp
        )
        BreakoutStage.EXTENDED_WAIT -> Triple(
            financeColors.amberContainer,
            financeColors.onAmberContainer,
            Icons.Rounded.Remove
        )
        BreakoutStage.AVOID_WEAK -> Triple(
            financeColors.lossContainer,
            financeColors.onLossContainer,
            Icons.AutoMirrored.Rounded.TrendingDown
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stage.label,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stage.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun Under50SummaryStrip(
    strictUnder50Count: Int,
    breakoutReadyCount: Int,
    totalScanned: Int
) {
    val financeColors = LocalFinanceColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, financeColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Under ₹50 Breakout & Long-Term Picks",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$strictUnder50Count live NSE ≤ ₹50 · $breakoutReadyCount breakout setups ($totalScanned scanned)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "3-4M + 2Y",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun Under50StockCard(
    stock: Under50StockOpportunity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val dayPositive = stock.dayChangePercent >= 0.0
    val dayColor = if (dayPositive) financeColors.gain else financeColors.loss

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("under50_card_${stock.symbol.lowercase(Locale.US)}"),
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
            // Broker-Style Scrip Header: Left = Symbol + NSE + Company, Right = Live LTP + Day %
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
                                text = "NSE",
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

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatInrDecimal(stock.lastPrice),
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
            }

            // Breakout Stage + Returns + Mini 2Y DMA Chart
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BreakoutStageBadge(stage = stock.stage)
                    Text(
                        text = "3M ${Formatters.formatPercent(stock.threeMonthReturnPercent)} · 2Y ${Formatters.formatPercent(stock.twoYearCagrPercent)} · Vol ${String.format(Locale.US, "%.1fx", stock.volumeSurgeRatio)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LongTermPriceDmaChart(
                    closes = stock.longTermAnalysis.chartCloses,
                    sma50 = stock.longTermAnalysis.chartSma50,
                    sma200 = stock.longTermAnalysis.chartSma200,
                    isBullish = stock.stage.isBullish,
                    modifier = Modifier.size(width = 104.dp, height = 38.dp)
                )
            }

            // Dual-Horizon Score Gauges: 3-4M Boom Score & Long-Term Hold Score
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScoreMeterColumn(
                    label = "3-4M Boom",
                    score = stock.boomScore3To4M,
                    barColor = when {
                        stock.boomScore3To4M >= 70 -> financeColors.gain
                        stock.boomScore3To4M >= 55 -> MaterialTheme.colorScheme.primary
                        else -> financeColors.amber
                    },
                    modifier = Modifier.weight(1f)
                )
                ScoreMeterColumn(
                    label = "Long-Term Hold",
                    score = stock.longTermHoldScore,
                    barColor = when {
                        stock.longTermHoldScore >= 65 -> MaterialTheme.colorScheme.primary
                        stock.longTermHoldScore >= 50 -> financeColors.amber
                        else -> financeColors.loss
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // 4-Column Actionable Dual-Horizon Grid: Buy Zone, 3-4M Target, Long-Term Target, Stop-Loss
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Under50LevelCell(
                        label = "Buy Zone",
                        value = "₹${fmtDec(stock.buyZoneLow)}-${fmtDec(stock.buyZoneHigh)}",
                        sub = "Staggered",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1.2f)
                    )
                    Under50LevelCell(
                        label = "3-4M Boom",
                        value = "₹${fmtDec(stock.target3To4Month)}",
                        sub = "+${String.format(Locale.US, "%.0f%%", stock.upside3To4MonthPercent)}",
                        color = financeColors.gain,
                        modifier = Modifier.weight(0.95f)
                    )
                    Under50LevelCell(
                        label = "1-2Y Hold",
                        value = "₹${fmtDec(stock.targetLongTerm)}",
                        sub = "+${String.format(Locale.US, "%.0f%%", stock.upsideLongTermPercent)}",
                        color = financeColors.gain,
                        modifier = Modifier.weight(0.95f)
                    )
                    Under50LevelCell(
                        label = "Stop-Loss",
                        value = "₹${fmtDec(stock.stopLoss)}",
                        sub = "-${String.format(Locale.US, "%.0f%%", stock.downsideRiskPercent)}",
                        color = financeColors.loss,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }

            // Top Catalyst Note
            stock.catalystNotes.firstOrNull()?.let { note ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 2.dp).size(14.dp)
                    )
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = financeColors.cardBorder)

            // Footer: Volatility Risk Disclosure + Deep Dive CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (riskBg, riskFg) = when (stock.riskLevel) {
                    VolatilityRiskLevel.MODERATE -> financeColors.gainContainer to financeColors.onGainContainer
                    VolatilityRiskLevel.ELEVATED -> financeColors.amberContainer to financeColors.onAmberContainer
                    VolatilityRiskLevel.HIGH -> financeColors.lossContainer to financeColors.onLossContainer
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = riskBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = riskFg,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stock.riskLevel.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = riskFg
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Full Chart & Simulator",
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
private fun ScoreMeterColumn(
    label: String,
    score: Int,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$score/100",
                style = MonoStyles.SmallFigure,
                fontWeight = FontWeight.Bold,
                color = barColor
            )
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun Under50LevelCell(
    label: String,
    value: String,
    sub: String,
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
            text = value,
            style = MonoStyles.SmallFigure,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

private fun fmtDec(v: Double): String = String.format(Locale.US, "%.1f", v)
