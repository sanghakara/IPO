package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.model.FivePillarIntelligenceReport
import com.example.model.FivePillarScoreItem
import com.example.model.GeopoliticalRiskLevel
import com.example.model.MacroGeopoliticalSnapshot
import com.example.model.MarketRegime
import com.example.model.StrategyCheckStatus
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import java.util.Locale

/**
 * Compact, single-row live Market / VIX / Geopolitical Pulse strip.
 * Collapsed by default to keep screens calm and scannable; expands on tap for full live telemetry.
 */
@Composable
fun LiveMacroGeoStrip(
    macro: MacroGeopoliticalSnapshot?,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    var expanded by remember { mutableStateOf(false) }

    if (macro == null) {
        if (!isLoading) return
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("live_macro_geo_strip_loading"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, financeColors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = "Live macro pulse",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Syncing live Market Regime, India VIX & Geopolitical feeds…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        return
    }

    val regimeColor = when (macro.marketRegime) {
        MarketRegime.STRONG_BULL, MarketRegime.HEALTHY_UPTREND -> financeColors.gain
        MarketRegime.SIDEWAYS_CAUTIOUS -> financeColors.amber
        MarketRegime.CORRECTION, MarketRegime.BEAR_RISK_OFF -> financeColors.loss
    }
    val geoColor = when (macro.geoRiskLevel) {
        GeopoliticalRiskLevel.LOW -> financeColors.gain
        GeopoliticalRiskLevel.MODERATE -> MaterialTheme.colorScheme.primary
        GeopoliticalRiskLevel.ELEVATED -> financeColors.amber
        GeopoliticalRiskLevel.HIGH_SHOCK -> financeColors.loss
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_macro_geo_strip"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, financeColors.cardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact 1-row summary bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("toggle_macro_geo_strip"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(regimeColor)
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "%s · VIX %.1f (%s) · Crude $%.0f · Geo %s",
                            macro.marketRegime.shortLabel,
                            macro.indiaVix,
                            macro.crowdState.shortLabel,
                            macro.brentCrudePrice,
                            macro.geoRiskLevel.shortLabel
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse macro details" else "Expand macro details",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = financeColors.cardBorder)

                    // Row 1: Market Regime + Crowd Psychology
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MacroMetricTile(
                            title = "Market Regime",
                            value = macro.marketRegime.shortLabel,
                            sub = String.format(Locale.US, "Nifty %+.1f%% vs 200D", macro.niftyVs200DmaPct),
                            accent = regimeColor,
                            modifier = Modifier.weight(1f)
                        )
                        MacroMetricTile(
                            title = "Human Nature",
                            value = "${macro.crowdState.shortLabel} (${macro.fearGreedScore}/100)",
                            sub = String.format(Locale.US, "India VIX %.1f · US %.1f", macro.indiaVix, macro.usVix),
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Fear-Greed Meter bar
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Panic (Fear)",
                                style = MaterialTheme.typography.labelSmall,
                                color = financeColors.loss
                            )
                            Text(
                                text = "Crowd Mood ${macro.fearGreedScore}/100",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Euphoria (FOMO)",
                                style = MaterialTheme.typography.labelSmall,
                                color = financeColors.gain
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (macro.fearGreedScore / 100f).coerceIn(0.02f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = when {
                                macro.fearGreedScore <= 30 -> financeColors.loss
                                macro.fearGreedScore >= 75 -> financeColors.amber
                                else -> financeColors.gain
                            },
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }

                    // Row 2: Geopolitical Commodities + FX/Yields
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MacroMetricTile(
                            title = "Geopolitics · ${macro.geoRiskLevel.shortLabel}",
                            value = String.format(Locale.US, "Brent $%.1f", macro.brentCrudePrice),
                            sub = String.format(
                                Locale.US,
                                "5D %+.1f%% · Gold %+.1f%%",
                                macro.brentCrude5DayChangePct,
                                macro.gold5DayChangePct
                            ),
                            accent = geoColor,
                            modifier = Modifier.weight(1f)
                        )
                        MacroMetricTile(
                            title = "Global Liquidity",
                            value = String.format(Locale.US, "₹%.2f / $", macro.usdInrPrice),
                            sub = String.format(Locale.US, "US 10Y %.2f%% · S&P %+.1f%%", macro.us10yYield, macro.sp500DayChangePct),
                            accent = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (macro.geoHeadlines.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "LIVE GEOPOLITICAL & MACRO WATCH",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            macro.geoHeadlines.take(3).forEach { headline ->
                                Text(
                                    text = "• $headline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val multPct = (macro.combinedMultiplier - 1.0) * 100.0
                        Text(
                            text = String.format(
                                Locale.US,
                                "Active Target Calibration: %+.1f%% applied live",
                                multPct
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_macro_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh live macro data",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean collapsible 5-Pillar Target Calibration card shown inside Stock Deep Dive and IPO Detail Sheet.
 */
@Composable
fun FivePillarBreakdownCard(
    report: FivePillarIntelligenceReport,
    title: String = "5-Pillar Live Target Intelligence",
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    var expanded by remember(report.adjustmentHeadline) { mutableStateOf(initiallyExpanded) }

    val (badgeBg, badgeFg) = when {
        report.adjustmentPercent >= 2.5 -> financeColors.gainContainer to financeColors.onGainContainer
        report.adjustmentPercent <= -3.0 -> financeColors.lossContainer to financeColors.onLossContainer
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("five_pillar_breakdown_card"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, financeColors.cardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("toggle_five_pillar_card"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = report.adjustmentHeadline,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Hide 5 pillars" else "Show 5 pillars",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = financeColors.cardBorder)

                    report.companyBackData?.let { backData ->
                        CompanyBackDataStrip(backData = backData)
                    }

                    report.pillars.forEachIndexed { idx, pillar ->
                        FivePillarRow(item = pillar)
                        if (idx < report.pillars.lastIndex) {
                            HorizontalDivider(color = financeColors.cardBorder)
                        }
                    }

                    Text(
                        text = "Calibrated live from Yahoo Finance 5Y history, Screener financials, India/US VIX, Nifty regime, Brent Crude, Gold & geopolitical news — quantitative model, not guaranteed returns.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanyBackDataStrip(backData: CompanyBackData) {
    val stats = buildList {
        backData.peRatio?.let { add("P/E" to String.format(Locale.US, "%.1fx", it)) }
        backData.roePercent?.let { add("ROE" to String.format(Locale.US, "%.1f%%", it)) }
        backData.rocePercent?.let { add("ROCE" to String.format(Locale.US, "%.1f%%", it)) }
        backData.fiveYearCagrPercent?.let { add("5Y CAGR" to String.format(Locale.US, "%+.0f%%", it)) }
        if (size < 4 && backData.profitGrowth3YPercent != null) {
            add("3Y Profit" to String.format(Locale.US, "%+.0f%%", backData.profitGrowth3YPercent))
        }
    }.take(4)

    if (stats.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            stats.forEach { (label, value) ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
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
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun FivePillarRow(item: FivePillarScoreItem) {
    val financeColors = LocalFinanceColors.current
    val (fg, icon) = when (item.status) {
        StrategyCheckStatus.PASS -> financeColors.gain to Icons.Rounded.CheckCircle
        StrategyCheckStatus.WATCH -> financeColors.amber to Icons.Rounded.RemoveCircleOutline
        StrategyCheckStatus.FAIL -> financeColors.loss to Icons.Rounded.Cancel
    }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = item.status.label,
                    tint = fg,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = item.pillarName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = item.liveMetric,
                style = MonoStyles.SmallFigure,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = item.impactNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MacroMetricTile(
    title: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
