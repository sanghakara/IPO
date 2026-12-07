package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.GmpScenario
import com.example.model.IpoBoard
import com.example.model.IpoItem
import com.example.model.ProfitCalculationInput
import com.example.model.ProfitCalculationResult
import com.example.model.SubscriptionTier
import com.example.model.TierComparisonRow
import com.example.ui.IpoPulseUiState
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoStyles
import com.example.ui.util.Formatters
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ProfitCalculatorScreen(
    uiState: IpoPulseUiState,
    onSelectLiveIpo: (IpoItem) -> Unit,
    onSwitchCustom: () -> Unit,
    onBoardChange: (IpoBoard) -> Unit,
    onTierChange: (SubscriptionTier) -> Unit,
    onIssuePriceChange: (Double) -> Unit,
    onGmpChange: (Double) -> Unit,
    onLotSizeChange: (Int) -> Unit,
    onLotsAppliedChange: (Int) -> Unit,
    onPanApplicationsChange: (Int) -> Unit,
    onSubscriptionChange: (Double) -> Unit,
    onEmployeeDiscountChange: (Double) -> Unit,
    onBrokerageChange: (Double) -> Unit,
    onToggleStcgTax: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val input = uiState.calculatorInput
    val result = uiState.calculatorResult
    val financeColors = LocalFinanceColors.current
    var showIpoPicker by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("calculator_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top source selector (Pick Live IPO or Custom)
            item(key = "calc_header") {
                CalculatorHeaderBar(
                    input = input,
                    liveCount = uiState.activeUnlistedIpos.size,
                    onPickLiveClick = { showIpoPicker = true },
                    onCustomClick = onSwitchCustom
                )
            }

            // Hero Profit & Expected Value card
            item(key = "hero_profit_card") {
                ProfitHeroSummaryCard(
                    input = input,
                    result = result
                )
            }

            // Board & SEBI Subscription Tier selector
            item(key = "tier_selector_card") {
                TierSelectionSection(
                    input = input,
                    result = result,
                    onBoardChange = onBoardChange,
                    onTierChange = onTierChange
                )
            }

            // User Input Parameters Card
            item(key = "inputs_card") {
                CalculatorInputsCard(
                    input = input,
                    result = result,
                    onIssuePriceChange = onIssuePriceChange,
                    onGmpChange = onGmpChange,
                    onLotSizeChange = onLotSizeChange,
                    onLotsAppliedChange = onLotsAppliedChange,
                    onPanApplicationsChange = onPanApplicationsChange,
                    onSubscriptionChange = onSubscriptionChange,
                    onEmployeeDiscountChange = onEmployeeDiscountChange,
                    onBrokerageChange = onBrokerageChange,
                    onToggleStcgTax = onToggleStcgTax
                )
            }

            // Allotment & Tax Breakdown Details
            item(key = "breakdown_card") {
                DetailedBreakdownCard(
                    input = input,
                    result = result
                )
            }

            // GMP Sensitivity Scenarios
            item(key = "scenarios_card") {
                GmpScenariosSection(
                    scenarios = result.scenarios,
                    onScenarioSelect = { scenario -> onGmpChange(scenario.gmpValue) }
                )
            }

            // Side-by-side Tier Comparison (Retail vs sHNI vs bHNI)
            item(key = "tier_comparison_card") {
                TierComparisonCard(
                    selectedTier = input.tier,
                    rows = result.tierComparison,
                    onSelectTier = onTierChange
                )
            }

            item(key = "calc_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showIpoPicker) {
        LiveIpoPickerSheet(
            ipos = uiState.activeUnlistedIpos,
            selectedId = input.selectedIpoId,
            onDismiss = { showIpoPicker = false },
            onSelect = { ipo ->
                showIpoPicker = false
                onSelectLiveIpo(ipo)
            }
        )
    }
}

@Composable
private fun CalculatorHeaderBar(
    input: ProfitCalculationInput,
    liveCount: Int,
    onPickLiveClick: () -> Unit,
    onCustomClick: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, financeColors.cardBorder),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = liveCount > 0, onClick = onPickLiveClick)
                .testTag("pick_live_ipo_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (input.selectedIpoId != null) "LIVE IPO SELECTED" else "CUSTOM MODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = input.ipoName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (liveCount > 0) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Choose live IPO",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (input.selectedIpoId == null) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                1.dp,
                if (input.selectedIpoId == null) MaterialTheme.colorScheme.primary else financeColors.cardBorder
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onCustomClick)
                .testTag("custom_mode_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Custom inputs",
                    tint = if (input.selectedIpoId == null) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Custom",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (input.selectedIpoId == null) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun ProfitHeroSummaryCard(
    input: ProfitCalculationInput,
    result: ProfitCalculationResult
) {
    val financeColors = LocalFinanceColors.current
    val isProfit = result.netProfitPerWinningPan >= 0.0
    val heroStart = if (isProfit) financeColors.calcProfitHeroStart else financeColors.calcLossHeroStart
    val heroEnd = if (isProfit) financeColors.calcProfitHeroEnd else financeColors.calcLossHeroEnd

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profit_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(heroStart, heroEnd)
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (input.applyStcgTax) {
                                "EST. NET PROFIT / ALLOTTED PAN (POST-TAX)"
                            } else {
                                "EST. LISTING PROFIT / ALLOTTED PAN"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = financeColors.heroSubtext,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = Formatters.formatInr(result.netProfitPerWinningPan, showSign = true),
                            style = MonoStyles.HeroFigure,
                            color = financeColors.heroText,
                            modifier = Modifier.testTag("hero_net_profit_text")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = Formatters.formatPercent(result.roiOnAllottedPercent),
                                style = MonoStyles.MediumFigure,
                                color = financeColors.heroText,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ROI",
                                style = MaterialTheme.typography.labelSmall,
                                color = financeColors.heroSubtext
                            )
                        }
                    }
                }

                // 3-column metrics strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroSummaryTile(
                        label = "Est. Listing",
                        value = Formatters.formatInr(result.estimatedListingPrice),
                        sub = Formatters.formatPercent(result.listingGainPercent),
                        modifier = Modifier.weight(1f)
                    )
                    HeroSummaryTile(
                        label = "Allotment Odds",
                        value = Formatters.formatPercent(result.atLeastOneLotProbability * 100.0, showSign = false),
                        sub = if (input.panApplications > 1) "${input.panApplications} PANs ≥1 lot" else "1 PAN chance",
                        modifier = Modifier.weight(1f)
                    )
                    HeroSummaryTile(
                        label = "Expected EV",
                        value = Formatters.formatInrCompact(result.expectedNetProfitAllPans, showSign = true),
                        sub = "Prob-weighted",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Capital blocked + best-case multi-PAN note
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Blocked Capital: ${Formatters.formatInr(result.totalCapitalBlocked)}",
                        style = MonoStyles.SmallFigure,
                        color = financeColors.heroText
                    )
                    Text(
                        text = "${result.allottedSharesPerWinningPan} sh/win",
                        style = MonoStyles.SmallFigure,
                        color = financeColors.heroSubtext
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSummaryTile(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = financeColors.heroSubtext,
                maxLines = 1
            )
            Text(
                text = value,
                style = MonoStyles.MediumFigure,
                color = financeColors.heroText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = financeColors.heroSubtext.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TierSelectionSection(
    input: ProfitCalculationInput,
    result: ProfitCalculationResult,
    onBoardChange: (IpoBoard) -> Unit,
    onTierChange: (SubscriptionTier) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val availableTiers = remember(input.board) { SubscriptionTier.tiersForBoard(input.board) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Subscription Tier",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                SingleChoiceSegmentedButtonRow {
                    IpoBoard.entries.forEachIndexed { index, board ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = IpoBoard.entries.size
                            ),
                            onClick = { onBoardChange(board) },
                            selected = input.board == board,
                            modifier = Modifier.testTag("board_segment_${board.name.lowercase()}")
                        ) {
                            Text(
                                text = board.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(availableTiers, key = { it.name }) { tier ->
                    val selected = input.tier == tier
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                        ),
                        modifier = Modifier
                            .widthIn(min = 122.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onTierChange(tier) }
                            .testTag("tier_card_${tier.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = tier.shortName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = tier.capitalRangeLabel,
                                style = MonoStyles.SmallFigure,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // Tier rule explanation
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = input.tier.allotmentRuleSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = result.tierConstraintWarning != null) {
                result.tierConstraintWarning?.let { warning ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = financeColors.amberContainer,
                        border = BorderStroke(1.dp, financeColors.amber.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Tier constraint warning",
                                tint = financeColors.amber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = warning,
                                style = MaterialTheme.typography.bodySmall,
                                color = financeColors.onAmberContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorInputsCard(
    input: ProfitCalculationInput,
    result: ProfitCalculationResult,
    onIssuePriceChange: (Double) -> Unit,
    onGmpChange: (Double) -> Unit,
    onLotSizeChange: (Int) -> Unit,
    onLotsAppliedChange: (Int) -> Unit,
    onPanApplicationsChange: (Int) -> Unit,
    onSubscriptionChange: (Double) -> Unit,
    onEmployeeDiscountChange: (Double) -> Unit,
    onBrokerageChange: (Double) -> Unit,
    onToggleStcgTax: (Boolean) -> Unit
) {
    val financeColors = LocalFinanceColors.current

    var priceText by remember { mutableStateOf(formatInputNumber(input.issuePrice)) }
    var lotSizeText by remember { mutableStateOf(input.lotSize.toString()) }
    var gmpText by remember { mutableStateOf(formatInputNumber(input.gmp)) }
    var subText by remember { mutableStateOf(formatInputNumber(input.categorySubscription)) }
    var discountText by remember { mutableStateOf(formatInputNumber(input.employeeDiscountPerShare)) }
    var brokerageText by remember { mutableStateOf(formatInputNumber(input.brokerageCharges)) }

    // Synchronize local text state when an IPO or preset updates external values
    LaunchedEffect(input.selectedIpoId, input.issuePrice) {
        if (priceText.toDoubleOrNull() != input.issuePrice) {
            priceText = formatInputNumber(input.issuePrice)
        }
    }
    LaunchedEffect(input.selectedIpoId, input.lotSize) {
        if (lotSizeText.toIntOrNull() != input.lotSize) {
            lotSizeText = input.lotSize.toString()
        }
    }
    LaunchedEffect(input.selectedIpoId, input.gmp) {
        if (gmpText.toDoubleOrNull() != input.gmp) {
            gmpText = formatInputNumber(input.gmp)
        }
    }
    LaunchedEffect(input.selectedIpoId, input.categorySubscription) {
        if (subText.toDoubleOrNull() != input.categorySubscription) {
            subText = formatInputNumber(input.categorySubscription)
        }
    }

    val sliderMin = -(max(50.0, input.issuePrice * 0.35)).toFloat()
    val sliderMax = max(150.0, input.issuePrice * 1.5).toFloat()
    val sliderValue = input.gmp.toFloat().coerceIn(sliderMin, sliderMax)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Your Application Inputs",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Issue Price & Lot Size
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { raw ->
                        priceText = raw
                        raw.toDoubleOrNull()?.let { onIssuePriceChange(it) }
                    },
                    label = { Text("Issue Price (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MonoStyles.MediumFigure,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("issue_price_input")
                )

                OutlinedTextField(
                    value = lotSizeText,
                    onValueChange = { raw ->
                        lotSizeText = raw
                        raw.toIntOrNull()?.takeIf { it > 0 }?.let { onLotSizeChange(it) }
                    },
                    label = { Text("Shares / Lot") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MonoStyles.MediumFigure,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lot_size_input")
                )
            }

            // GMP numeric input + live interactive What-If Slider
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = gmpText,
                        onValueChange = { raw ->
                            gmpText = raw
                            raw.toDoubleOrNull()?.let { onGmpChange(it) }
                        },
                        label = { Text("Expected / Live GMP (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        textStyle = MonoStyles.MediumFigure,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gmp_input")
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (input.gmp >= 0) financeColors.gainContainer else financeColors.lossContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "GMP %",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatPercent(result.listingGainPercent),
                                style = MonoStyles.MediumFigure,
                                color = if (input.gmp >= 0) financeColors.gain else financeColors.loss
                            )
                        }
                    }
                }

                Slider(
                    value = sliderValue,
                    onValueChange = { newVal ->
                        val rounded = newVal.roundToInt().toDouble()
                        gmpText = formatInputNumber(rounded)
                        onGmpChange(rounded)
                    },
                    valueRange = sliderMin..sliderMax,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("gmp_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "What-if GMP Simulator",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${Formatters.formatInr(sliderMin.toDouble())} to ${Formatters.formatInr(sliderMax.toDouble())}",
                        style = MonoStyles.SmallFigure,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Lots Applied per PAN stepper + quick tier presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepperRow(
                    title = "Lots Applied (per PAN)",
                    subtitle = "${result.sharesAppliedPerPan} shares · ${Formatters.formatInr(result.capitalPerPan)}",
                    value = input.lotsApplied,
                    minValue = 1,
                    maxValue = 500,
                    onValueChange = onLotsAppliedChange,
                    testTagPrefix = "lots_applied"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { onLotsAppliedChange(result.minLotsForTier) },
                        label = {
                            Text(
                                text = "Min ${input.tier.shortName} (${result.minLotsForTier})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.testTag("preset_min_tier_lots")
                    )
                    result.maxLotsForTier?.takeIf { it > result.minLotsForTier }?.let { maxLots ->
                        AssistChip(
                            onClick = { onLotsAppliedChange(maxLots) },
                            label = {
                                Text(
                                    text = "Max ${input.tier.shortName} ($maxLots)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.testTag("preset_max_tier_lots")
                        )
                    }
                }
            }

            // Multiple PAN / Family Applications stepper
            StepperRow(
                title = "Applications / Family PANs",
                subtitle = "Unique PANs improve lottery odds independently",
                value = input.panApplications,
                minValue = 1,
                maxValue = 15,
                onValueChange = onPanApplicationsChange,
                testTagPrefix = "pan_count"
            )

            // Category Subscription (x times)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = subText,
                    onValueChange = { raw ->
                        subText = raw
                        raw.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { onSubscriptionChange(it) }
                    },
                    label = { Text("${input.tier.shortName} Category Subscription (x times)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MonoStyles.MediumFigure,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subscription_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val presets = listOf(1.0, 3.0, 10.0, 25.0, 50.0, 100.0)
                    items(presets) { subPreset ->
                        AssistChip(
                            onClick = {
                                subText = formatInputNumber(subPreset)
                                onSubscriptionChange(subPreset)
                            },
                            label = {
                                Text(
                                    text = "${formatInputNumber(subPreset)}x",
                                    style = MonoStyles.SmallFigure
                                )
                            }
                        )
                    }
                }
            }

            // Employee Discount field (only when Employee tier is active)
            AnimatedVisibility(visible = input.tier.supportsEmployeeDiscount) {
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { raw ->
                        discountText = raw
                        raw.toDoubleOrNull()?.let { onEmployeeDiscountChange(it) }
                    },
                    label = { Text("Employee Discount (₹ / share)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MonoStyles.MediumFigure,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employee_discount_input")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // STCG Tax toggle & optional listing charges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Deduct 20% STCG Tax",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Short-term capital gains tax on listing-day profits",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = input.applyStcgTax,
                    onCheckedChange = onToggleStcgTax,
                    modifier = Modifier.testTag("stcg_tax_switch")
                )
            }

            OutlinedTextField(
                value = brokerageText,
                onValueChange = { raw ->
                    brokerageText = raw
                    raw.toDoubleOrNull()?.let { onBrokerageChange(it) }
                },
                label = { Text("Brokerage & DP Charges / Order (₹, optional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                textStyle = MonoStyles.MediumFigure,
                colors = OutlinedTextFieldDefaults.colors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("brokerage_input")
            )
        }
    }
}

@Composable
private fun StepperRow(
    title: String,
    subtitle: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit,
    testTagPrefix: String
) {
    val financeColors = LocalFinanceColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, financeColors.cardBorder)
            ) {
                IconButton(
                    onClick = { if (value > minValue) onValueChange(value - 1) },
                    enabled = value > minValue,
                    modifier = Modifier.testTag("${testTagPrefix}_minus")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease $title"
                    )
                }
            }
            Text(
                text = value.toString(),
                style = MonoStyles.LargeFigure,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .widthIn(min = 32.dp)
                    .padding(horizontal = 4.dp)
                    .testTag("${testTagPrefix}_value")
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                IconButton(
                    onClick = { if (value < maxValue) onValueChange(value + 1) },
                    enabled = value < maxValue,
                    modifier = Modifier.testTag("${testTagPrefix}_plus")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase $title",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailedBreakdownCard(
    input: ProfitCalculationInput,
    result: ProfitCalculationResult
) {
    val financeColors = LocalFinanceColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Allotment & Profit Breakdown",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            BreakdownRow("Effective Cost / Share", Formatters.formatInrDecimal(result.effectiveIssuePrice))
            BreakdownRow("Allotted on Win (per PAN)", "${result.allottedLotsPerWinningPan} lot(s) · ${result.allottedSharesPerWinningPan} sh")
            BreakdownRow("Allotted Capital / Win", Formatters.formatInr(result.allottedCapitalPerWinningPan))
            BreakdownRow(
                "Gross Listing Profit / Win",
                Formatters.formatInr(result.grossProfitPerWinningPan, showSign = true),
                valueColor = if (result.grossProfitPerWinningPan >= 0) financeColors.gain else financeColors.loss
            )
            if (input.applyStcgTax) {
                BreakdownRow(
                    "STCG Tax (20%)",
                    "-${Formatters.formatInr(result.taxAmountPerWinningPan)}",
                    valueColor = financeColors.loss
                )
            }
            if (input.brokerageCharges > 0.0) {
                BreakdownRow(
                    "Brokerage & DP Charges",
                    "-${Formatters.formatInr(input.brokerageCharges)}",
                    valueColor = financeColors.loss
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BreakdownRow(
                "Net Profit / Winning PAN",
                Formatters.formatInr(result.netProfitPerWinningPan, showSign = true),
                valueColor = if (result.netProfitPerWinningPan >= 0) financeColors.gain else financeColors.loss,
                bold = true
            )
            if (input.panApplications > 1 || result.allottedLotsPerWinningPan < input.lotsApplied) {
                BreakdownRow(
                    "Full Applied Profit (${input.panApplications} PANs)",
                    Formatters.formatInr(result.fullAppliedNetProfitAllPans, showSign = true)
                )
            }
            BreakdownRow(
                "Single-PAN Allotment Chance",
                Formatters.formatPercent(result.singlePanAllotmentProbability * 100.0, showSign = false)
            )
            BreakdownRow(
                "Expected Value (${input.panApplications} PAN${if (input.panApplications > 1) "s" else ""})",
                Formatters.formatInr(result.expectedNetProfitAllPans, showSign = true),
                valueColor = if (result.expectedNetProfitAllPans >= 0) financeColors.gain else financeColors.loss
            )
            BreakdownRow("Breakeven Listing Price", Formatters.formatInrDecimal(result.breakevenListingPrice))
        }
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = if (bold) MonoStyles.MediumFigure else MonoStyles.SmallFigure,
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@Composable
private fun GmpScenariosSection(
    scenarios: List<GmpScenario>,
    onScenarioSelect: (GmpScenario) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "GMP Sensitivity Scenarios",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Tap any scenario to test its GMP in the calculator.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                scenarios.forEach { scenario ->
                    val isCurrent = scenario.label == "Current"
                    val tint = when {
                        scenario.netProfitPerWinningPan > 0 -> financeColors.gain
                        scenario.netProfitPerWinningPan < 0 -> financeColors.loss
                        else -> financeColors.neutral
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onScenarioSelect(scenario) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = scenario.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = Formatters.formatInr(scenario.gmpValue, showSign = true),
                                style = MonoStyles.SmallFigure,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = Formatters.formatInrCompact(scenario.netProfitPerWinningPan, showSign = true),
                                style = MonoStyles.SmallFigure,
                                color = tint,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TierComparisonCard(
    selectedTier: SubscriptionTier,
    rows: List<TierComparisonRow>,
    onSelectTier: (SubscriptionTier) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, financeColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier_comparison_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Subscription Tier Comparison",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Compare minimum capital, listing profit, and allotment odds across brackets. Tap a tier to apply it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            rows.forEach { row ->
                val isSelected = row.tier == selectedTier
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    },
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTier(row.tier) }
                        .testTag("comparison_row_${row.tier.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${row.tier.displayName} · ${row.recommendedLots} lot${if (row.recommendedLots > 1) "s" else ""}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = Formatters.formatInr(row.netProfitIfWon, showSign = true),
                                style = MonoStyles.LargeFigure,
                                color = if (row.netProfitIfWon >= 0) financeColors.gain else financeColors.loss
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Capital: ${Formatters.formatInrCompact(row.capitalRequired)}",
                                style = MonoStyles.SmallFigure,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Odds: ${Formatters.formatPercent(row.allotmentChancePercent, showSign = false)}",
                                style = MonoStyles.SmallFigure,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "EV: ${Formatters.formatInrCompact(row.expectedProfit, showSign = true)}",
                                style = MonoStyles.SmallFigure,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiveIpoPickerSheet(
    ipos: List<IpoItem>,
    selectedId: String?,
    onDismiss: () -> Unit,
    onSelect: (IpoItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val financeColors = LocalFinanceColors.current

    val filtered = remember(ipos, query) {
        val q = query.trim()
        ipos.filter { q.isBlank() || it.name.contains(q, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Select Live IPO",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter live IPOs…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { ipo ->
                    val isSelected = ipo.id == selectedId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(ipo) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ipo.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ipo.board.label} · ${ipo.priceBandLabel} · ${ipo.lotSize} sh",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = Formatters.formatInr(ipo.gmp, showSign = true),
                                    style = MonoStyles.MediumFigure,
                                    color = if (ipo.gmp >= 0) financeColors.gain else financeColors.loss
                                )
                                Text(
                                    text = Formatters.formatPercent(ipo.gmpPercent),
                                    style = MonoStyles.SmallFigure,
                                    color = if (ipo.gmp >= 0) financeColors.gain else financeColors.loss
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatInputNumber(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", value)
    }
}
