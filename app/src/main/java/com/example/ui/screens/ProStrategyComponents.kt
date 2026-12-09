package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ProStrategyEngine
import com.example.model.BuyTranchePoint
import com.example.model.CompanyBackData
import com.example.model.LongTermStockAnalysis
import com.example.model.MacroGeopoliticalSnapshot
import com.example.model.MarketStage
import com.example.model.SellTargetPoint
import com.example.model.StrategyCheckStatus
import com.example.model.StrategyChecklistItem
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters

@Composable
fun MarketStageBadge(
    stage: MarketStage,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val (bg, fg) = when (stage) {
        MarketStage.STAGE_2_ADVANCING -> financeColors.gainContainer to financeColors.onGainContainer
        MarketStage.STAGE_1_ACCUMULATION -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        MarketStage.STAGE_3_DISTRIBUTION -> financeColors.amberContainer to financeColors.onAmberContainer
        MarketStage.STAGE_4_DECLINING -> financeColors.lossContainer to financeColors.onLossContainer
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = "${stage.stageCode} · ${stage.shortTitle.uppercase()}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

/**
 * Clean, calm, single-source-of-truth Buy / Sell / Stop-Loss playbook with an optional
 * expandable 5-Rule Strategy Breakdown so the main view stays effortless to read.
 */
@Composable
fun ProStrategyPlaybookSection(
    stock: LongTermStockAnalysis,
    macro: MacroGeopoliticalSnapshot? = null,
    backData: CompanyBackData? = null,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val playbook = remember(stock, macro, backData) {
        ProStrategyEngine.buildPlaybook(stock = stock, macro = macro, backData = backData)
    }
    val currency = stock.currencySymbol
    var showChecklist by remember(stock.yahooSymbol) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pro_strategy_playbook"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Card A: Exact Buy & Sell Action Plan (Unified — zero conflicting prices)
        Surface(
            modifier = Modifier.testTag("pro_buy_ladder_card"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, financeColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Buy Section Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (playbook.shouldAvoidFreshBuy) {
                            Icons.Rounded.WarningAmber
                        } else {
                            Icons.AutoMirrored.Rounded.TrendingUp
                        },
                        contentDescription = "Where to buy",
                        tint = if (playbook.shouldAvoidFreshBuy) financeColors.loss else financeColors.gain,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (playbook.shouldAvoidFreshBuy) {
                            "WAIT TO BUY · REVERSAL LEVELS"
                        } else {
                            "WHERE TO BUY (3 STEPS)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                playbook.buyLadder.forEachIndexed { idx, tranche ->
                    BuyTrancheRow(
                        tranche = tranche,
                        currency = currency,
                        isCaution = playbook.shouldAvoidFreshBuy
                    )
                    if (idx < playbook.buyLadder.lastIndex) {
                        HorizontalDivider(color = financeColors.cardBorder)
                    }
                }

                // Compact Key Support Reference Strip
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SupportLevelPill(
                            label = "50 DMA",
                            value = "$currency${formatShortPrice(stock.sma50)}",
                            modifier = Modifier.weight(1f)
                        )
                        SupportLevelPill(
                            label = "200 DMA",
                            value = "$currency${formatShortPrice(stock.sma200)}",
                            modifier = Modifier.weight(1f)
                        )
                        SupportLevelPill(
                            label = "Fib 38.2%",
                            value = "$currency${formatShortPrice(playbook.fibSupport382)}",
                            modifier = Modifier.weight(1f)
                        )
                        SupportLevelPill(
                            label = "Fib 50%",
                            value = "$currency${formatShortPrice(playbook.fibSupport500)}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = financeColors.cardBorder)

                // Sell & Exit Section Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = "Where to sell",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "WHERE TO SELL & BOOK PROFIT",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                playbook.sellLadder.forEachIndexed { idx, target ->
                    SellTargetRow(
                        target = target,
                        currency = currency
                    )
                    if (idx < playbook.sellLadder.lastIndex) {
                        HorizontalDivider(color = financeColors.cardBorder)
                    }
                }

                // Hard Stop-Loss Box
                Surface(
                    modifier = Modifier.testTag("pro_sell_ladder_card"),
                    shape = RoundedCornerShape(10.dp),
                    color = financeColors.lossContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, financeColors.loss.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Stop loss",
                                tint = financeColors.loss,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "STOP-LOSS (EXIT RULE)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = financeColors.onLossContainer
                                )
                                Text(
                                    text = "Exit only on confirmed close below",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = financeColors.onLossContainer
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatCurrencyPrice(playbook.hardStopLossPrice, currency),
                                style = MonoStyles.LargeFigure,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.loss
                            )
                            Text(
                                text = String.format("-%.1f%% risk", playbook.stopLossRiskPercent),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = financeColors.onLossContainer
                            )
                        }
                    }
                }
            }
        }

        // Card B: 5-Pillar Live Target Calibration (Live Trend + Company Back Data + VIX + Macro + Geopolitics)
        playbook.fivePillarReport?.let { fivePillar ->
            FivePillarBreakdownCard(
                report = fivePillar,
                title = "5-Pillar Live Target Intelligence",
                initiallyExpanded = false
            )
        }

        // Card C: Collapsible 5-Strategy Checklist (clean by default, 1 tap to inspect proof)
        Surface(
            modifier = Modifier.testTag("pro_strategies_scorecard"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, financeColors.cardBorder)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showChecklist = !showChecklist }
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                        .testTag("toggle_strategy_checklist"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Why This Verdict? (${playbook.strategyPassCount}/${playbook.totalStrategies} Rules Passed)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap to inspect Weinstein, Minervini, Volume & Risk checks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (showChecklist) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showChecklist) "Hide details" else "Show details",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                AnimatedVisibility(visible = showChecklist) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(color = financeColors.cardBorder)

                        playbook.strategyChecks.forEachIndexed { idx, check ->
                            StrategyChecklistRow(item = check)
                            if (idx < playbook.strategyChecks.lastIndex) {
                                HorizontalDivider(color = financeColors.cardBorder)
                            }
                        }

                        HorizontalDivider(color = financeColors.cardBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Risk note",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = playbook.trailingStopRule,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Quantitative technical framework from live 2Y market history for educational research only — not guaranteed returns or SEBI-registered advice.",
                                    style = MaterialTheme.typography.labelSmall,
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

@Composable
private fun BuyTrancheRow(
    tranche: BuyTranchePoint,
    currency: String,
    isCaution: Boolean
) {
    val financeColors = LocalFinanceColors.current
    val accentBg = if (isCaution) financeColors.amberContainer else financeColors.gainContainer
    val accentFg = if (isCaution) financeColors.onAmberContainer else financeColors.onGainContainer

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentBg
                ) {
                    Text(
                        text = "${tranche.allocationPercent}%",
                        style = MonoStyles.SmallFigure,
                        fontWeight = FontWeight.Bold,
                        color = accentFg,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = tranche.trancheLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = formatCurrencyPrice(tranche.triggerPrice, currency),
                style = MonoStyles.MediumFigure,
                fontWeight = FontWeight.Bold,
                color = if (isCaution) financeColors.amber else financeColors.gain
            )
        }
        Text(
            text = tranche.ruleNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SellTargetRow(
    target: SellTargetPoint,
    currency: String
) {
    val financeColors = LocalFinanceColors.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Book ${target.bookPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = target.stepLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatCurrencyPrice(target.targetPrice, currency),
                    style = MonoStyles.MediumFigure,
                    fontWeight = FontWeight.Bold,
                    color = financeColors.gain
                )
                Text(
                    text = Formatters.formatPercent(target.upsidePercent),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = financeColors.gain
                )
            }
        }
        Text(
            text = target.trailingNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SupportLevelPill(
    label: String,
    value: String,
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
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StrategyChecklistRow(
    item: StrategyChecklistItem
) {
    val financeColors = LocalFinanceColors.current
    val (bg, fg, icon) = when (item.status) {
        StrategyCheckStatus.PASS -> Triple(
            financeColors.gainContainer,
            financeColors.onGainContainer,
            Icons.Rounded.CheckCircle
        )
        StrategyCheckStatus.WATCH -> Triple(
            financeColors.amberContainer,
            financeColors.onAmberContainer,
            Icons.Rounded.RemoveCircleOutline
        )
        StrategyCheckStatus.FAIL -> Triple(
            financeColors.lossContainer,
            financeColors.onLossContainer,
            Icons.Rounded.Cancel
        )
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
                    text = item.strategyName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.metricLabel,
                    style = MonoStyles.SmallFigure,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = bg
                ) {
                    Text(
                        text = item.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Text(
            text = item.explanation,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
