package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.model.BuyTranchePoint
import com.example.model.LongTermStockAnalysis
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

@Composable
fun ProStrategyPlaybookSection(
    stock: LongTermStockAnalysis,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val playbook = remember(stock) { ProStrategyEngine.buildPlaybook(stock) }
    val currency = stock.currencySymbol

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pro_strategy_playbook"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Pro Strategy Header & Weinstein Stage Card
        Surface(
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = "Pro strategy playbook",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "PRO STRATEGY PLAYBOOK",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    MarketStageBadge(stage = playbook.stage)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playbook.proGradeLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = playbook.stage.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val scoreBg = when {
                        playbook.strategyPassCount >= 4 -> financeColors.gainContainer
                        playbook.strategyPassCount >= 2 -> financeColors.amberContainer
                        else -> financeColors.lossContainer
                    }
                    val scoreFg = when {
                        playbook.strategyPassCount >= 4 -> financeColors.onGainContainer
                        playbook.strategyPassCount >= 2 -> financeColors.onAmberContainer
                        else -> financeColors.onLossContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = scoreBg
                    ) {
                        Text(
                            text = "${playbook.strategyPassCount}/${playbook.totalStrategies} PASSED",
                            style = MonoStyles.SmallFigure,
                            fontWeight = FontWeight.Bold,
                            color = scoreFg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (playbook.shouldAvoidFreshBuy) {
                        financeColors.lossContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    }
                ) {
                    Text(
                        text = playbook.bestActionHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (playbook.shouldAvoidFreshBuy) {
                            financeColors.onLossContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(11.dp)
                    )
                }
            }
        }

        // 2. Exact Buy Ladder ("Where to Invest — 3-Tranche Entry Plan")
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
                            imageVector = if (playbook.shouldAvoidFreshBuy) {
                                Icons.Rounded.WarningAmber
                            } else {
                                Icons.AutoMirrored.Rounded.TrendingUp
                            },
                            contentDescription = "Buy entry ladder",
                            tint = if (playbook.shouldAvoidFreshBuy) financeColors.loss else financeColors.gain,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (playbook.shouldAvoidFreshBuy) {
                                "REVERSAL BUY TRIGGERS (WAIT NOW)"
                            } else {
                                "WHERE TO INVEST · 3-TRANCHE PLAN"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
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

                // Key Institutional Support Levels (50 DMA / 200 DMA / Fib 38.2% / Fib 50%)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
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
            }
        }

        // 3. Exact Sell & Profit-Booking Ladder ("Where to Sell & Protect Capital")
        Surface(
            modifier = Modifier.testTag("pro_sell_ladder_card"),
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = "Sell targets and exit plan",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "WHERE TO SELL · PROFIT & EXIT PLAN",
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

                // Trailing Stop Discipline
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timeline,
                            contentDescription = "Trailing stop rule",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = playbook.trailingStopRule,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Hard Stop-Loss / Exit Box
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = financeColors.lossContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, financeColors.loss.copy(alpha = 0.45f))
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
                                contentDescription = "Hard stop loss",
                                tint = financeColors.loss,
                                modifier = Modifier.size(19.dp)
                            )
                            Column {
                                Text(
                                    text = "HARD EXIT / STOP-LOSS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = financeColors.onLossContainer
                                )
                                Text(
                                    text = "Exit 100% if daily close breaks below",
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

        // 4. 5 Proven Institutional Strategies Scorecard
        Surface(
            modifier = Modifier.testTag("pro_strategies_scorecard"),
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
                Text(
                    text = "5 PROVEN STRATEGIES SCORECARD",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                playbook.strategyChecks.forEachIndexed { idx, check ->
                    StrategyChecklistRow(item = check)
                    if (idx < playbook.strategyChecks.lastIndex) {
                        HorizontalDivider(color = financeColors.cardBorder)
                    }
                }

                HorizontalDivider(color = financeColors.cardBorder)

                // Position Sizing & Compliance Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Risk management info",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = playbook.riskManagementRule,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Quantitative strategy model derived from live 2-year OHLCV market data for educational research only — not guaranteed returns or SEBI-registered investment advice.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = item.strategyName,
                    style = MaterialTheme.typography.labelLarge,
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
