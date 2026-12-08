package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.model.IndicatorBias
import com.example.model.IntradayIndicatorVote
import com.example.model.LongTermStockAnalysis
import com.example.model.LongTermVerdict
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters
import java.util.Locale

@Composable
fun LongTermVerdictBadge(
    verdict: LongTermVerdict,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val (bg, fg, icon) = when (verdict) {
        LongTermVerdict.STRONG_BUY, LongTermVerdict.BUY_ON_DIPS -> Triple(
            financeColors.gainContainer,
            financeColors.onGainContainer,
            Icons.AutoMirrored.Rounded.TrendingUp
        )
        LongTermVerdict.BOOK_PROFIT, LongTermVerdict.SELL_EXIT -> Triple(
            financeColors.lossContainer,
            financeColors.onLossContainer,
            Icons.AutoMirrored.Rounded.TrendingDown
        )
        LongTermVerdict.HOLD_WATCH -> Triple(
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
                contentDescription = verdict.label,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = verdict.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun LongTermPriceDmaChart(
    closes: List<Double>,
    sma50: List<Double>,
    sma200: List<Double>,
    isBullish: Boolean,
    modifier: Modifier = Modifier,
    buyZoneLow: Double? = null,
    buyZoneHigh: Double? = null,
    targetPrice: Double? = null,
    stopLossPrice: Double? = null
) {
    val financeColors = LocalFinanceColors.current
    val priceColor = if (isBullish) financeColors.gain else financeColors.loss
    val sma50Color = financeColors.amber
    val sma200Color = MaterialTheme.colorScheme.tertiary
    val guideColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        if (closes.size < 2) return@Canvas

        val allValues = buildList {
            addAll(closes)
            addAll(sma50)
            addAll(sma200)
            if (buyZoneLow != null) add(buyZoneLow)
            if (buyZoneHigh != null) add(buyZoneHigh)
            if (targetPrice != null) add(targetPrice)
            if (stopLossPrice != null) add(stopLossPrice)
        }
        val minVal = allValues.min()
        val maxVal = allValues.max()
        val range = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0

        val padY = 8.dp.toPx()
        val usableH = (size.height - padY * 2).coerceAtLeast(1f)
        val stepX = size.width / (closes.size - 1).coerceAtLeast(1)

        fun yFor(v: Double): Float {
            val norm = ((v - minVal) / range).toFloat().coerceIn(0f, 1f)
            return padY + (1f - norm) * usableH
        }

        // Subtle baseline
        drawLine(
            color = guideColor,
            start = Offset(0f, size.height - 1f),
            end = Offset(size.width, size.height - 1f),
            strokeWidth = 1.dp.toPx()
        )

        // Optional Buy Accumulation Zone shaded band
        if (buyZoneLow != null && buyZoneHigh != null) {
            val topY = yFor(buyZoneHigh)
            val botY = yFor(buyZoneLow)
            drawRect(
                color = financeColors.gain.copy(alpha = 0.11f),
                topLeft = Offset(0f, topY),
                size = Size(size.width, (botY - topY).coerceAtLeast(2f))
            )
        }

        // Optional Target & Exit Stop-Loss guide lines
        if (targetPrice != null) {
            val ty = yFor(targetPrice)
            drawLine(
                color = financeColors.gain.copy(alpha = 0.7f),
                start = Offset(0f, ty),
                end = Offset(size.width, ty),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            )
        }
        if (stopLossPrice != null) {
            val sy = yFor(stopLossPrice)
            drawLine(
                color = financeColors.loss.copy(alpha = 0.7f),
                start = Offset(0f, sy),
                end = Offset(size.width, sy),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        }

        // Helper to draw a series
        fun drawLineSeries(series: List<Double>, color: Color, strokeWidthDp: Float, fillUnder: Boolean = false) {
            if (series.size < 2) return
            val sStep = size.width / (series.size - 1).coerceAtLeast(1)
            val linePath = Path()
            val fillPath = Path()
            series.forEachIndexed { idx, value ->
                val x = idx * sStep
                val y = yFor(value)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    if (fillUnder) {
                        fillPath.moveTo(x, size.height)
                        fillPath.lineTo(x, y)
                    }
                } else {
                    linePath.lineTo(x, y)
                    if (fillUnder) fillPath.lineTo(x, y)
                }
            }
            if (fillUnder) {
                fillPath.lineTo(size.width, size.height)
                fillPath.close()
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(color.copy(alpha = 0.18f), Color.Transparent)
                    )
                )
            }
            drawPath(
                path = linePath,
                color = color,
                style = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // 200 DMA, then 50 DMA, then Price on top
        drawLineSeries(sma200, sma200Color.copy(alpha = 0.85f), 1.4f)
        drawLineSeries(sma50, sma50Color.copy(alpha = 0.9f), 1.4f)
        drawLineSeries(closes, priceColor, 2.2f, fillUnder = true)

        val lastY = yFor(closes.last())
        drawCircle(
            color = priceColor,
            radius = 3.5.dp.toPx(),
            center = Offset(size.width, lastY)
        )
    }
}

@Composable
fun LongTermStockCard(
    stock: LongTermStockAnalysis,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val cagrPositive = stock.twoYearCagrPercent >= 0.0
    val cagrColor = if (cagrPositive) financeColors.gain else financeColors.loss

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("long_term_card_${stock.symbol.lowercase(Locale.US)}"),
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
            // Broker-Style Scrip Header: Left = Symbol + Score + Name, Right = Live LTP + 2Y CAGR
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
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoGraph,
                                    contentDescription = "Conviction score",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "${stock.convictionScore}/100",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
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
                        text = formatCurrencyPrice(stock.lastPrice, stock.currencySymbol),
                        style = MonoStyles.LargeFigure,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "2Y ${Formatters.formatPercent(stock.twoYearCagrPercent)}",
                        style = MonoStyles.SmallFigure,
                        fontWeight = FontWeight.SemiBold,
                        color = cagrColor
                    )
                }
            }

            // Verdict Badge + 1Y Return + 2-Year DMA Mini Chart
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LongTermVerdictBadge(verdict = stock.verdict)
                    Text(
                        text = "1Y Return ${Formatters.formatPercent(stock.oneYearReturnPercent)} · Today ${Formatters.formatPercent(stock.dayChangePercent)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                LongTermPriceDmaChart(
                    closes = stock.chartCloses,
                    sma50 = stock.chartSma50,
                    sma200 = stock.chartSma200,
                    isBullish = stock.verdict.isBullish || stock.twoYearCagrPercent >= 0.0,
                    modifier = Modifier.size(width = 104.dp, height = 38.dp)
                )
            }

            // 1-2Y Buy Zone, 1Y Target, 2Y Target, Exit SL Strip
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
                    LongTermMetricCell(
                        label = "Buy Zone",
                        value = "${stock.currencySymbol}${formatShortPrice(stock.buyZoneLow)}-${formatShortPrice(stock.buyZoneHigh)}",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1.25f)
                    )
                    LongTermMetricCell(
                        label = "1Y Target",
                        value = "${stock.currencySymbol}${formatShortPrice(stock.target1Year)}",
                        color = financeColors.gain,
                        modifier = Modifier.weight(0.95f)
                    )
                    LongTermMetricCell(
                        label = "2Y Target",
                        value = "${stock.currencySymbol}${formatShortPrice(stock.target2Year)}",
                        color = financeColors.gain,
                        modifier = Modifier.weight(0.95f)
                    )
                    LongTermMetricCell(
                        label = "Exit SL",
                        value = "${stock.currencySymbol}${formatShortPrice(stock.exitStopLoss)}",
                        color = financeColors.loss,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }

            // Footer: 200 DMA tag + Golden/Death Cross + Tap prompt
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val crossTag = if (stock.isGoldenCross) "Golden Cross" else "Death Cross"
                Text(
                    text = "$crossTag · 200 DMA ${Formatters.formatPercent(stock.distanceFrom200DmaPercent)} · R:R 1:${String.format(Locale.US, "%.1f", stock.riskReward2Y)}",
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
                        text = "Deep Dive",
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
private fun LongTermMetricCell(
    label: String,
    value: String,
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
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoStyles.SmallFigure,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun IntradayIndicatorMatrixGrid(
    votes: List<IntradayIndicatorVote>,
    modifier: Modifier = Modifier
) {
    if (votes.isEmpty()) return
    val financeColors = LocalFinanceColors.current
    val rows = votes.chunked(3)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowItems.forEach { vote ->
                    val dotColor = when (vote.bias) {
                        IndicatorBias.BULLISH -> financeColors.gain
                        IndicatorBias.BEARISH -> financeColors.loss
                        IndicatorBias.NEUTRAL -> financeColors.amber
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, financeColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = vote.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = vote.valueLabel,
                                style = MonoStyles.SmallFigure,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

internal fun formatCurrencyPrice(value: Double, currencySymbol: String): String {
    return if (currencySymbol == "₹") {
        Formatters.formatInrDecimal(value)
    } else {
        String.format(Locale.US, "%s%,.2f", currencySymbol, value)
    }
}

internal fun formatShortPrice(value: Double): String {
    return if (value >= 1000.0) {
        String.format(Locale.US, "%,.0f", value)
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
