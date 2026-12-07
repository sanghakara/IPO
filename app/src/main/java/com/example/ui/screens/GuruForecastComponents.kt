package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DayForecast
import com.example.model.GuruVerdict
import com.example.model.MarketGuruInsight
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters
import kotlin.math.max

@Composable
fun GuruCompactCallStrip(
    insight: MarketGuruInsight,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val (bg, fg) = guruVerdictColors(insight.verdict)

    val callText = when (insight.verdict) {
        GuruVerdict.SELL_ON_LISTING ->
            "Guru Call: Sell @ ${Formatters.formatInr(insight.sellAtPrice)}"
        GuruVerdict.BOOK_PARTIAL_HOLD_REST ->
            "Guru Call: Sell ${insight.bookPercentSuggestion}% @ ${Formatters.formatInr(insight.sellAtPrice)} · Hold → ${Formatters.formatInr(insight.holdTargetPrice)}"
        GuruVerdict.HOLD_FOR_MOMENTUM ->
            "Guru Call: Hold 2–3D → ${Formatters.formatInr(insight.holdTargetPrice)}"
        GuruVerdict.STRICT_SL_EXIT ->
            "Guru Call: Tight SL ${Formatters.formatInr(insight.strictStopLoss)} · Exit @ ${Formatters.formatInr(insight.sellAtPrice)}"
    }

    val day3 = insight.threeDayForecast.lastOrNull()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = bg.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Market Guru call",
                    tint = fg,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = callText,
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (day3 != null) {
                Text(
                    text = "3D: ${Formatters.formatInr(day3.expectedPrice)}",
                    style = MonoStyles.SmallFigure,
                    color = if (day3.gainVsIssuePercent >= 0) financeColors.gain else financeColors.loss,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun MarketGuruAdvisoryPanel(
    insight: MarketGuruInsight,
    issuePrice: Double,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val (badgeBg, badgeFg) = guruVerdictColors(insight.verdict)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, financeColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with Verdict + Confidence
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Share Market Guru Call",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = insight.verdict.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = insight.headlineSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )

            // 3 Action Price Tiles: Sell At / Hold Target / Strict SL
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GuruPricePill(
                    label = "Sell Price",
                    price = Formatters.formatInr(insight.sellAtPrice),
                    sub = "${insight.bookPercentSuggestion}% tranche",
                    accent = MaterialTheme.colorScheme.primary,
                    bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f)
                )
                GuruPricePill(
                    label = "Hold Target",
                    price = Formatters.formatInr(insight.holdTargetPrice),
                    sub = "Day 2–3 zone",
                    accent = financeColors.gain,
                    bg = financeColors.gainContainer.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f)
                )
                GuruPricePill(
                    label = "Strict SL",
                    price = Formatters.formatInr(insight.strictStopLoss),
                    sub = insight.confidence.label,
                    accent = financeColors.loss,
                    bg = financeColors.lossContainer.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f)
                )
            }

            // Bullet reasons
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                insight.guruReasons.forEach { reason ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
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

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 3-Day Post-Listing Prediction Trajectory
            ThreeDayForecastSection(
                issuePrice = issuePrice,
                forecasts = insight.threeDayForecast
            )
        }
    }
}

@Composable
fun ThreeDayForecastSection(
    issuePrice: Double,
    forecasts: List<DayForecast>,
    modifier: Modifier = Modifier
) {
    if (forecasts.isEmpty()) return
    val financeColors = LocalFinanceColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                Icon(
                    imageVector = Icons.Rounded.Timeline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "First 3 Days Listing Forecast",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Model Estimate",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Visual Trajectory Canvas Chart
        ThreeDayTrajectoryChart(
            issuePrice = issuePrice,
            forecasts = forecasts
        )

        // Day 1 / Day 2 / Day 3 Detailed Cards
        forecasts.forEach { day ->
            val gainColor = if (day.gainVsIssuePercent >= 0.0) financeColors.gain else financeColors.loss
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, financeColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = day.dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = day.trendTag,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "${Formatters.formatInr(day.expectedPrice)} (${Formatters.formatPercent(day.gainVsIssuePercent)})",
                            style = MonoStyles.SmallFigure,
                            color = gainColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Expected Range: ${Formatters.formatInr(day.rangeLow)} – ${Formatters.formatInr(day.rangeHigh)}",
                        style = MonoStyles.SmallFigure,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = day.guruAction,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ThreeDayTrajectoryChart(
    issuePrice: Double,
    forecasts: List<DayForecast>
) {
    val financeColors = LocalFinanceColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val points = listOf(issuePrice) + forecasts.map { it.expectedPrice }
    val lows = listOf(issuePrice) + forecasts.map { it.rangeLow }
    val highs = listOf(issuePrice) + forecasts.map { it.rangeHigh }

    val minVal = lows.min() * 0.96
    val maxVal = highs.max() * 1.04
    val span = max(1.0, maxVal - minVal)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val stepX = size.width / (points.size - 1).coerceAtLeast(1)
            fun yFor(v: Double): Float {
                val frac = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
                return size.height * (1f - frac)
            }

            // Subtle horizontal reference grid
            val issueY = yFor(issuePrice)
            drawLine(
                color = gridColor,
                start = Offset(0f, issueY),
                end = Offset(size.width, issueY),
                strokeWidth = 1.dp.toPx()
            )

            // Shaded confidence band (high -> low)
            val bandPath = Path().apply {
                highs.forEachIndexed { idx, h ->
                    val x = idx * stepX
                    val y = yFor(h)
                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                }
                for (idx in lows.indices.reversed()) {
                    lineTo(idx * stepX, yFor(lows[idx]))
                }
                close()
            }
            drawPath(
                path = bandPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.22f),
                        tertiaryColor.copy(alpha = 0.06f)
                    )
                )
            )

            // Expected trajectory line
            val linePath = Path().apply {
                points.forEachIndexed { idx, p ->
                    val x = idx * stepX
                    val y = yFor(p)
                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(
                path = linePath,
                color = primaryColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Data point dots
            points.forEachIndexed { idx, p ->
                val center = Offset(idx * stepX, yFor(p))
                val dotColor = when {
                    idx == 0 -> financeColors.neutral
                    p >= issuePrice -> financeColors.gain
                    else -> financeColors.loss
                }
                drawCircle(color = Color.White, radius = 5.5.dp.toPx(), center = center)
                drawCircle(color = dotColor, radius = 4.dp.toPx(), center = center)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Issue\n${Formatters.formatInr(issuePrice)}",
                style = MonoStyles.SmallFigure,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            forecasts.forEach { day ->
                Text(
                    text = "${day.dayLabel}\n${Formatters.formatInr(day.expectedPrice)}",
                    style = MonoStyles.SmallFigure,
                    color = if (day.expectedPrice >= issuePrice) financeColors.gain else financeColors.loss,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun GuruPricePill(
    label: String,
    price: String,
    sub: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = price,
                style = MonoStyles.MediumFigure,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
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
private fun guruVerdictColors(verdict: GuruVerdict): Pair<Color, Color> {
    val financeColors = LocalFinanceColors.current
    return when (verdict) {
        GuruVerdict.SELL_ON_LISTING -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        GuruVerdict.BOOK_PARTIAL_HOLD_REST -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        GuruVerdict.HOLD_FOR_MOMENTUM -> financeColors.gainContainer to financeColors.onGainContainer
        GuruVerdict.STRICT_SL_EXIT -> financeColors.lossContainer to financeColors.onLossContainer
    }
}
