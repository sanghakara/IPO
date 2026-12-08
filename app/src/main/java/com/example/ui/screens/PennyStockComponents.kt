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
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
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
import com.example.model.PennyBoomSignal
import com.example.model.PennyLiquidityTier
import com.example.model.PennyStockOpportunity
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters
import java.util.Locale

@Composable
fun PennySignalBadge(
    signal: PennyBoomSignal,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val (bg, fg, icon) = when (signal) {
        PennyBoomSignal.IMMINENT_BREAKOUT -> Triple(
            financeColors.gainContainer,
            financeColors.onGainContainer,
            Icons.Rounded.RocketLaunch
        )
        PennyBoomSignal.SWING_ACCUMULATE -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.AutoMirrored.Rounded.TrendingUp
        )
        PennyBoomSignal.VOLUME_WATCH -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.Bolt
        )
        PennyBoomSignal.OVERHEATED_WAIT -> Triple(
            financeColors.amberContainer,
            financeColors.onAmberContainer,
            Icons.Rounded.Remove
        )
        PennyBoomSignal.HIGH_RISK_AVOID -> Triple(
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
                contentDescription = signal.label,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = signal.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun PennySummaryStrip(
    under20Count: Int,
    boomReadyCount: Int,
    totalScanned: Int
) {
    val financeColors = LocalFinanceColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, financeColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Penny Boom Picks (≤ ₹30)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$under20Count under ₹20 · $boomReadyCount active setups ($totalScanned live NSE)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = financeColors.gainContainer
                ) {
                    Text(
                        text = "5D - 3M",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = financeColors.onGainContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "High volatility warning",
                    tint = financeColors.amber,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "High volatility & circuit-limit risk — keep position sizes small with strict stop-loss.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PennyStockCard(
    stock: PennyStockOpportunity,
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
            .testTag("penny_card_${stock.symbol.lowercase(Locale.US)}"),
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
            // Broker-Style Scrip Header: Left = Symbol + NSE + Name, Right = Live LTP + Day %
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

            // Signal Badge + Short-Term Returns + Mini Sparkline
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PennySignalBadge(signal = stock.signal)
                    Text(
                        text = "5D ${Formatters.formatPercent(stock.fiveDayReturnPercent)} · 1M ${Formatters.formatPercent(stock.oneMonthReturnPercent)} · Vol ${String.format(Locale.US, "%.1fx", stock.volumeBlastRatio3D)}",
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
                    isBullish = stock.signal.isBullish,
                    modifier = Modifier.size(width = 104.dp, height = 38.dp)
                )
            }

            // Dual Boom Score Progress Bars: 5-15D Spike & 1-3M Boom
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PennyScoreMeterColumn(
                    label = "5-15D Spike",
                    score = stock.daysBoomScore,
                    barColor = when {
                        stock.daysBoomScore >= 72 -> financeColors.gain
                        stock.daysBoomScore >= 55 -> MaterialTheme.colorScheme.primary
                        else -> financeColors.amber
                    },
                    modifier = Modifier.weight(1f)
                )
                PennyScoreMeterColumn(
                    label = "1-3M Boom",
                    score = stock.monthsBoomScore,
                    barColor = when {
                        stock.monthsBoomScore >= 65 -> MaterialTheme.colorScheme.primary
                        stock.monthsBoomScore >= 50 -> financeColors.amber
                        else -> financeColors.loss
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // 4-Column Actionable Grid: Buy Zone, 5-15D Target, 1-3M Boom, Strict SL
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
                    PennyLevelCell(
                        label = "Buy Zone",
                        value = "₹${fmtPenny(stock.buyZoneLow)}-${fmtPenny(stock.buyZoneHigh)}",
                        sub = "Small lots",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1.25f)
                    )
                    PennyLevelCell(
                        label = "5-15D Target",
                        value = "₹${fmtPenny(stock.targetDays)}",
                        sub = "+${String.format(Locale.US, "%.0f%%", stock.upsideDaysPercent)}",
                        color = financeColors.gain,
                        modifier = Modifier.weight(0.95f)
                    )
                    PennyLevelCell(
                        label = "1-3M Boom",
                        value = "₹${fmtPenny(stock.targetMonths)}",
                        sub = "+${String.format(Locale.US, "%.0f%%", stock.upsideMonthsPercent)}",
                        color = financeColors.gain,
                        modifier = Modifier.weight(0.95f)
                    )
                    PennyLevelCell(
                        label = "Strict SL",
                        value = "₹${fmtPenny(stock.strictStopLoss)}",
                        sub = "-${String.format(Locale.US, "%.0f%%", stock.downsideRiskPercent)}",
                        color = financeColors.loss,
                        modifier = Modifier.weight(0.85f)
                    )
                }
            }

            // Top Breakout Trigger Note
            stock.triggerNotes.firstOrNull()?.let { note ->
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

            // Footer: Liquidity Tier Pill (with Daily ₹ Cr Turnover) + Deep Dive CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (liqBg, liqFg) = when (stock.liquidityTier) {
                    PennyLiquidityTier.HIGH -> financeColors.gainContainer to financeColors.onGainContainer
                    PennyLiquidityTier.MODERATE -> financeColors.amberContainer to financeColors.onAmberContainer
                    PennyLiquidityTier.THIN -> financeColors.lossContainer to financeColors.onLossContainer
                }
                val turnoverText = if (stock.avgDailyTurnoverCr >= 1.0) {
                    String.format(Locale.US, "₹%.1fCr/d", stock.avgDailyTurnoverCr)
                } else {
                    String.format(Locale.US, "₹%.2fCr/d", stock.avgDailyTurnoverCr)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = liqBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = liqFg,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${stock.liquidityTier.label} · $turnoverText",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = liqFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
private fun PennyScoreMeterColumn(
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
private fun PennyLevelCell(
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

private fun fmtPenny(v: Double): String = if (v < 10.0) {
    String.format(Locale.US, "%.2f", v)
} else {
    String.format(Locale.US, "%.1f", v)
}
