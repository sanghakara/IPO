package com.example.model

enum class MarketStage(
    val stageCode: String,
    val shortTitle: String,
    val title: String,
    val stanceNote: String,
    val isFavorable: Boolean
) {
    STAGE_2_ADVANCING(
        stageCode = "STAGE 2",
        shortTitle = "Uptrend",
        title = "Institutional Uptrend (Prime Zone)",
        stanceNote = "Price leads rising 50 & 200 DMA. Institutions are accumulating; pullbacks to moving averages offer the highest probability entries.",
        isFavorable = true
    ),
    STAGE_1_ACCUMULATION(
        stageCode = "STAGE 1",
        shortTitle = "Base Building",
        title = "Base Building / Quiet Accumulation",
        stanceNote = "Stock is consolidating near long-term support. Build gradually in tranches and confirm strength once price sustains above the 50 DMA.",
        isFavorable = true
    ),
    STAGE_3_DISTRIBUTION(
        stageCode = "STAGE 3",
        shortTitle = "Topping",
        title = "Topping / Smart-Money Distribution",
        stanceNote = "Momentum is tiring after a strong run or overhead supply is emerging. Tighten trailing stop-losses and avoid chasing spikes.",
        isFavorable = false
    ),
    STAGE_4_DECLINING(
        stageCode = "STAGE 4",
        shortTitle = "Downtrend",
        title = "Declining Downtrend (Capital Protection)",
        stanceNote = "Price is trapped below key moving averages with weak demand. Protect capital—wait for a confirmed base and 50 DMA reclaim before buying.",
        isFavorable = false
    )
}

enum class StrategyCheckStatus(val label: String) {
    PASS("PASS"),
    WATCH("WATCH"),
    FAIL("FAIL")
}

data class StrategyChecklistItem(
    val strategyName: String,
    val status: StrategyCheckStatus,
    val metricLabel: String,
    val explanation: String
)

data class BuyTranchePoint(
    val trancheLabel: String,
    val allocationPercent: Int,
    val triggerPrice: Double,
    val ruleNote: String
)

data class SellTargetPoint(
    val stepLabel: String,
    val bookPercent: Int,
    val targetPrice: Double,
    val upsidePercent: Double,
    val trailingNote: String
)

data class ProStrategyPlaybook(
    val stage: MarketStage,
    val strategyPassCount: Int,
    val totalStrategies: Int,
    val proGradeLabel: String,
    val bestActionHeadline: String,
    val exactBuySummary: String,
    val exactSellSummary: String,
    val shouldAvoidFreshBuy: Boolean,
    val reversalTriggerPrice: Double,
    val buyLadder: List<BuyTranchePoint>,
    val sellLadder: List<SellTargetPoint>,
    val hardStopLossPrice: Double,
    val stopLossRiskPercent: Double,
    val trailingStopRule: String,
    val fibSupport382: Double,
    val fibSupport500: Double,
    val fibSupport618: Double,
    val strategyChecks: List<StrategyChecklistItem>,
    val riskManagementRule: String,
    val fivePillarReport: FivePillarIntelligenceReport? = null
)
