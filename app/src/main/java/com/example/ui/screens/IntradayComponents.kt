package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.IntradayAssetAnalysis
import com.example.model.IntradaySignal
import com.example.model.MarketNewsItem
import com.example.model.NewsSentiment
import com.example.model.PivotLevels
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters
import java.util.Locale

@Composable
fun IntradaySignalBadge(
    signal: IntradaySignal,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val (bg, fg, icon) = when (signal) {
        IntradaySignal.STRONG_BUY, IntradaySignal.BUY -> Triple(
            financeColors.gainContainer,
            financeColors.onGainContainer,
            Icons.AutoMirrored.Rounded.TrendingUp
        )
        IntradaySignal.STRONG_SELL, IntradaySignal.SELL -> Triple(
            financeColors.lossContainer,
            financeColors.onLossContainer,
            Icons.AutoMirrored.Rounded.TrendingDown
        )
        IntradaySignal.NEUTRAL -> Triple(
            financeColors.amberContainer,
            financeColors.onAmberContainer,
            Icons.Rounded.Remove
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
fun IntradaySparklineChart(
    prices: List<Double>,
    vwap: Double,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val lineColor = if (isPositive) financeColors.gain else financeColors.loss
    val vwapColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.75f)
    val guideColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        if (prices.size < 2) return@Canvas
        val minVal = minOf(prices.min(), vwap)
        val maxVal = maxOf(prices.max(), vwap)
        val range = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0

        val padY = 6.dp.toPx()
        val usableH = (size.height - padY * 2).coerceAtLeast(1f)
        val stepX = size.width / (prices.size - 1).coerceAtLeast(1)

        fun yFor(value: Double): Float {
            val norm = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
            return padY + (1f - norm) * usableH
        }

        // Subtle baseline
        drawLine(
            color = guideColor,
            start = Offset(0f, size.height - 1f),
            end = Offset(size.width, size.height - 1f),
            strokeWidth = 1.dp.toPx()
        )

        // Dashed VWAP line
        val vwapY = yFor(vwap)
        drawLine(
            color = vwapColor,
            start = Offset(0f, vwapY),
            end = Offset(size.width, vwapY),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        )

        val linePath = Path()
        val fillPath = Path()
        prices.forEachIndexed { idx, price ->
            val x = idx * stepX
            val y = yFor(price)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent)
            )
        )

        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(
                width = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        val lastY = yFor(prices.last())
        drawCircle(
            color = lineColor,
            radius = 3.5.dp.toPx(),
            center = Offset(size.width, lastY)
        )
    }
}

@Composable
fun IndexBuySellCard(
    asset: IntradayAssetAnalysis,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val isUp = asset.changePoints >= 0.0
    val changeColor = if (isUp) financeColors.gain else financeColors.loss

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("index_card_${asset.symbol.lowercase(Locale.US).replace(" ", "_")}"),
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
            // Header: Name + Live Price + Signal Badge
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
                            text = asset.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = asset.marketStateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatIndexOrStockPrice(asset.lastPrice, asset.isIndex),
                            style = MonoStyles.LargeFigure,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${formatSignedNumber(asset.changePoints)} (${Formatters.formatPercent(asset.changePercent)})",
                            style = MonoStyles.SmallFigure,
                            color = changeColor,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
                IntradaySignalBadge(signal = asset.signal)
            }

            // 5-min Sparkline + VWAP Legend
            if (asset.sparklinePrices.size >= 2) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    IntradaySparklineChart(
                        prices = asset.sparklinePrices,
                        vwap = asset.vwap,
                        isPositive = isUp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Day Low ${formatIndexOrStockPrice(asset.dayLow, asset.isIndex)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "--- VWAP ${formatIndexOrStockPrice(asset.vwap, asset.isIndex)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "High ${formatIndexOrStockPrice(asset.dayHigh, asset.isIndex)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Actionable Buy/Sell Trade Setup Strip
            TradeLevelsGrid(asset = asset)

            // Key Technical Indicators Row
            IndicatorStrip(asset = asset)

            // 6-Indicator Confluence Matrix (Supertrend, VWAP, EMA, MACD, RSI, Bollinger)
            if (asset.indicatorVotes.isNotEmpty()) {
                IntradayIndicatorMatrixGrid(votes = asset.indicatorVotes)
            }

            // Classic Floor Pivots Ladder
            PivotLadderRow(pivots = asset.pivots, isIndex = asset.isIndex)

            // Technical Rationale Bullets
            if (asset.reasons.isNotEmpty()) {
                HorizontalDivider(color = financeColors.cardBorder)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    asset.reasons.forEach { reason ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(14.dp)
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
fun HotStockCard(
    stock: IntradayAssetAnalysis,
    onOpenDeepDive: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    var expanded by rememberSaveable(stock.symbol) { mutableStateOf(false) }
    val isUp = stock.changePoints >= 0.0
    val changeColor = if (isUp) financeColors.gain else financeColors.loss

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("hot_stock_card_${stock.symbol.lowercase(Locale.US)}"),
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
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Hot score",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "${stock.hotScore}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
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
                        text = "${formatSignedNumber(stock.changePoints)} (${Formatters.formatPercent(stock.changePercent)})",
                        style = MonoStyles.SmallFigure,
                        fontWeight = FontWeight.SemiBold,
                        color = changeColor
                    )
                }
            }

            // Signal Badge + Intraday Mini Sparkline
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IntradaySignalBadge(signal = stock.signal)

                if (stock.sparklinePrices.size >= 2) {
                    IntradaySparklineChart(
                        prices = stock.sparklinePrices,
                        vwap = stock.vwap,
                        isPositive = isUp,
                        modifier = Modifier
                            .width(116.dp)
                            .height(36.dp)
                    )
                }
            }

            // Buy / Sell Entry, Target 1, Target 2, Stop-Loss Strip
            TradeLevelsGrid(asset = stock)

            // Compact Indicator Footer + Expand Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val stTag = if (stock.supertrendBullish) "ST Buy" else "ST Sell"
                Text(
                    text = "$stTag · ${stock.bullishIndicatorCount}/6 Bull · RSI ${String.format(Locale.US, "%.0f", stock.rsi14)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (expanded) "Hide indicators" else "Indicators & pivots",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse details" else "Expand details",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = financeColors.cardBorder)
                    if (stock.indicatorVotes.isNotEmpty()) {
                        IntradayIndicatorMatrixGrid(votes = stock.indicatorVotes)
                    }
                    PivotLadderRow(pivots = stock.pivots, isIndex = false)
                    stock.reasons.forEach { reason ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(14.dp)
                            )
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (onOpenDeepDive != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenDeepDive)
                                .testTag("hot_stock_deep_dive_${stock.symbol.lowercase(Locale.US)}"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Open Full 1-2Y & Intraday Risk Analyzer",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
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
private fun TradeLevelsGrid(asset: IntradayAssetAnalysis) {
    val financeColors = LocalFinanceColors.current
    val entryLabel = when {
        asset.signal.isBullish -> "Buy Above"
        asset.signal.isBearish -> "Sell Below"
        else -> "Breakout"
    }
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
            LevelCell(
                label = entryLabel,
                value = formatIndexOrStockPrice(asset.entryPrice, asset.isIndex),
                valueColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            LevelCell(
                label = "Target 1",
                value = formatIndexOrStockPrice(asset.target1, asset.isIndex),
                valueColor = financeColors.gain,
                modifier = Modifier.weight(1f)
            )
            LevelCell(
                label = "Target 2",
                value = formatIndexOrStockPrice(asset.target2, asset.isIndex),
                valueColor = financeColors.gain,
                modifier = Modifier.weight(1f)
            )
            LevelCell(
                label = "Stop-Loss",
                value = formatIndexOrStockPrice(asset.stopLoss, asset.isIndex),
                valueColor = financeColors.loss,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LevelCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoStyles.SmallFigure,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IndicatorStrip(asset: IntradayAssetAnalysis) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IndicatorPill(
            label = "RSI(14)",
            value = String.format(Locale.US, "%.1f", asset.rsi14),
            modifier = Modifier.weight(1f)
        )
        IndicatorPill(
            label = "EMA 9 / 21",
            value = if (asset.ema9 >= asset.ema21) "Bullish" else "Bearish",
            modifier = Modifier.weight(1f)
        )
        IndicatorPill(
            label = "R : R",
            value = "1 : ${String.format(Locale.US, "%.1f", asset.riskReward)}",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun IndicatorPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalFinanceColors.current.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MonoStyles.SmallFigure,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PivotLadderRow(
    pivots: PivotLevels,
    isIndex: Boolean
) {
    val financeColors = LocalFinanceColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Intraday Support & Resistance Pivots",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PivotChip("S2", pivots.s2, isIndex, financeColors.loss)
            PivotChip("S1", pivots.s1, isIndex, financeColors.loss)
            PivotChip("PP", pivots.pivot, isIndex, MaterialTheme.colorScheme.primary)
            PivotChip("R1", pivots.r1, isIndex, financeColors.gain)
            PivotChip("R2", pivots.r2, isIndex, financeColors.gain)
        }
    }
}

@Composable
private fun PivotChip(
    label: String,
    value: Double,
    isIndex: Boolean,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = formatCompactNum(value, decimals = if (isIndex) 0 else 1),
            style = MonoStyles.SmallFigure,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun NewsArticleCard(
    item: MarketNewsItem,
    onOpenArticle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val (sentBg, sentFg) = when (item.sentiment) {
        NewsSentiment.BULLISH -> financeColors.gainContainer to financeColors.onGainContainer
        NewsSentiment.BEARISH -> financeColors.lossContainer to financeColors.onLossContainer
        NewsSentiment.NEUTRAL -> financeColors.neutralContainer to financeColors.neutral
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = item.link.isNotBlank()) { onOpenArticle(item.link) }
            .testTag("news_card_${item.id.hashCode()}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = item.source,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = item.timeAgoLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = sentBg
                ) {
                    Text(
                        text = item.sentiment.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = sentFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (item.summary.isNotBlank()) {
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.tags.take(3).forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (item.link.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Read",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Read full article",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatIndexOrStockPrice(value: Double, isIndex: Boolean): String {
    return if (isIndex) {
        String.format(Locale.US, "%,.1f", value)
    } else {
        Formatters.formatInrDecimal(value)
    }
}

private fun formatSignedNumber(value: Double): String {
    val prefix = if (value > 0.0) "+" else ""
    return String.format(Locale.US, "%s%.1f", prefix, value)
}

private fun formatCompactNum(value: Double, decimals: Int = 1): String {
    return if (decimals == 0) {
        String.format(Locale.US, "%,.0f", value)
    } else {
        String.format(Locale.US, "%,.1f", value)
    }
}
