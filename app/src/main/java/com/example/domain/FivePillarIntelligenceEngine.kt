package com.example.domain

import com.example.model.CompanyBackData
import com.example.model.CrowdPsychologyState
import com.example.model.FivePillarIntelligenceReport
import com.example.model.FivePillarScoreItem
import com.example.model.GeopoliticalRiskLevel
import com.example.model.IpoBoard
import com.example.model.IpoItem
import com.example.model.LongTermStockAnalysis
import com.example.model.MacroGeopoliticalSnapshot
import com.example.model.MarketRegime
import com.example.model.StrategyCheckStatus
import java.util.Locale

/**
 * 5-Pillar Target & Risk Intelligence Engine.
 * Dynamically synthesizes:
 *   1. Live Market Price & Weekly Trend
 *   2. Company Back Data (5-Year Track Record + Audited Financials)
 *   3. Human Nature (India VIX, US VIX & Crowd FOMO / Panic Psychology)
 *   4. Market Conditions (Nifty 50 vs 50/200 DMA, S&P 500, USD/INR, US 10Y)
 *   5. Geopolitical Risk (Brent Crude, Gold Safe-Haven, Live Global Headlines & Sector Sensitivity)
 */
object FivePillarIntelligenceEngine {

    fun evaluateStock(
        stock: LongTermStockAnalysis,
        macro: MacroGeopoliticalSnapshot?,
        backData: CompanyBackData?
    ): FivePillarIntelligenceReport {
        val pillars = mutableListOf<FivePillarScoreItem>()

        // 1. Live Price & Weekly Trend
        val liveTrendStatus = when {
            stock.verdict.isBullish && stock.isGoldenCross -> StrategyCheckStatus.PASS
            stock.verdict.isBearish -> StrategyCheckStatus.FAIL
            else -> StrategyCheckStatus.WATCH
        }
        val liveMetric = String.format(
            Locale.US,
            "%s · 2Y %+.0f%%/yr · Vol %.2fx",
            stock.verdict.shortLabel,
            stock.twoYearCagrPercent,
            stock.accumulationRatio
        )
        val liveNote = when (liveTrendStatus) {
            StrategyCheckStatus.PASS ->
                "Weekly trend and Golden Cross support higher targets with ${String.format(Locale.US, "%.2fx", stock.accumulationRatio)} up/down volume."
            StrategyCheckStatus.WATCH ->
                "Consolidating near key averages; avoid chasing spikes until momentum confirms."
            StrategyCheckStatus.FAIL ->
                "Downtrend structure below key support — prioritize capital protection over aggressive upside targets."
        }
        pillars += FivePillarScoreItem(
            pillarName = "1. Live Price & Weekly Trend",
            liveMetric = liveMetric,
            status = liveTrendStatus,
            impactNote = liveNote
        )

        // 2. Company Back Data (5Y History + Screener Financials)
        val companyMult: Double
        if (backData != null) {
            companyMult = backData.fundamentalMultiplier.coerceIn(0.84, 1.12)
            val companyStatus = when {
                backData.fundamentalScore >= 68 -> StrategyCheckStatus.PASS
                backData.fundamentalScore <= 42 -> StrategyCheckStatus.FAIL
                else -> StrategyCheckStatus.WATCH
            }
            val metricParts = buildList {
                backData.roePercent?.let { add(String.format(Locale.US, "ROE %.0f%%", it)) }
                backData.peRatio?.let { add(String.format(Locale.US, "P/E %.1fx", it)) }
                backData.fiveYearCagrPercent?.let { add(String.format(Locale.US, "5Y %+.0f%%/yr", it)) }
                if (isEmpty() && backData.totalYearsAnalyzed > 0) {
                    add("${backData.positiveYearsCount}/${backData.totalYearsAnalyzed} green yrs")
                }
            }
            pillars += FivePillarScoreItem(
                pillarName = "2. Company Back Data",
                liveMetric = metricParts.take(3).joinToString(" · ").ifBlank { backData.qualityLabel },
                status = companyStatus,
                impactNote = backData.summaryNote.ifBlank {
                    "${backData.qualityLabel} (Score ${backData.fundamentalScore}/100 · ${backData.sourceLabel})."
                }
            )
        } else {
            companyMult = 1.0
            pillars += FivePillarScoreItem(
                pillarName = "2. Company Back Data",
                liveMetric = "2Y CAGR ${String.format(Locale.US, "%+.0f%%", stock.twoYearCagrPercent)}",
                status = if (stock.twoYearCagrPercent >= 12.0) StrategyCheckStatus.PASS else StrategyCheckStatus.WATCH,
                impactNote = "Using live multi-year price history (extended 5Y/financial ratios load on demand)."
            )
        }

        // 3. Human Nature (Crowd Psychology: India VIX + Stock RSI FOMO Check)
        val isStockOverboughtFomo = stock.rsi14Daily >= 72.0 || stock.distanceFrom200DmaPercent >= 38.0
        val isQualityCompany = (backData?.fundamentalScore ?: 55) >= 66 || stock.verdict.isBullish
        val behaviorMult: Double
        val behaviorMetric: String
        val behaviorStatus: StrategyCheckStatus
        val behaviorNote: String

        if (macro != null) {
            behaviorMetric = String.format(
                Locale.US,
                "VIX %.1f · %s (%d/100)",
                macro.indiaVix,
                macro.crowdState.shortLabel,
                macro.fearGreedScore
            )
            when {
                isStockOverboughtFomo && (macro.crowdState == CrowdPsychologyState.EXTREME_EUPHORIA || macro.crowdState == CrowdPsychologyState.GREED_OPTIMISM) -> {
                    behaviorMult = 0.94
                    behaviorStatus = StrategyCheckStatus.FAIL
                    behaviorNote = "Retail FOMO alert: overbought RSI (${stock.rsi14Daily.toInt()}) during crowd greed raises sharp mean-reversion risk — wait for dips."
                }
                macro.crowdState == CrowdPsychologyState.EXTREME_FEAR -> {
                    behaviorMult = if (isQualityCompany) 0.97 else 0.91
                    behaviorStatus = if (isQualityCompany) StrategyCheckStatus.WATCH else StrategyCheckStatus.FAIL
                    behaviorNote = if (isQualityCompany) {
                        "Market panic (VIX ${String.format(Locale.US, "%.1f", macro.indiaVix)}): emotional selling creates staged long-term accumulation opportunity on quality names."
                    } else {
                        "Market panic (VIX ${String.format(Locale.US, "%.1f", macro.indiaVix)}): weak stocks get punished hardest during capitulation — stay defensive."
                    }
                }
                macro.crowdState == CrowdPsychologyState.FEAR_CAUTIOUS -> {
                    behaviorMult = 0.96
                    behaviorStatus = StrategyCheckStatus.WATCH
                    behaviorNote = macro.crowdState.note
                }
                macro.crowdState == CrowdPsychologyState.EXTREME_EUPHORIA -> {
                    behaviorMult = 0.96
                    behaviorStatus = StrategyCheckStatus.WATCH
                    behaviorNote = macro.crowdState.note
                }
                else -> {
                    behaviorMult = if (isStockOverboughtFomo) 0.97 else 1.02
                    behaviorStatus = if (isStockOverboughtFomo) StrategyCheckStatus.WATCH else StrategyCheckStatus.PASS
                    behaviorNote = if (isStockOverboughtFomo) {
                        "Broader mood is calm, but this stock's RSI (${stock.rsi14Daily.toInt()}) is heated — add only on pullbacks."
                    } else {
                        macro.crowdState.note
                    }
                }
            }
        } else {
            behaviorMult = if (isStockOverboughtFomo) 0.96 else 1.0
            behaviorMetric = "Stock RSI ${stock.rsi14Daily.toInt()}"
            behaviorStatus = if (isStockOverboughtFomo) StrategyCheckStatus.WATCH else StrategyCheckStatus.PASS
            behaviorNote = if (isStockOverboughtFomo) {
                "Elevated RSI (${stock.rsi14Daily.toInt()}) warns against emotional chasing; let price cool off."
            } else {
                "No extreme crowd overextension detected on this stock's momentum."
            }
        }
        pillars += FivePillarScoreItem(
            pillarName = "3. Human Nature (Crowd Mood)",
            liveMetric = behaviorMetric,
            status = behaviorStatus,
            impactNote = behaviorNote
        )

        // 4. Market Conditions (Nifty 50 Regime + Global Macro)
        val regimeMult: Double
        val regimeMetric: String
        val regimeStatus: StrategyCheckStatus
        val regimeNote: String
        if (macro != null) {
            regimeMult = macro.marketRegime.multiplier
            regimeMetric = String.format(
                Locale.US,
                "%s · Nifty %+.1f%% vs 200D",
                macro.marketRegime.shortLabel,
                macro.niftyVs200DmaPct
            )
            regimeStatus = when (macro.marketRegime) {
                MarketRegime.STRONG_BULL, MarketRegime.HEALTHY_UPTREND -> StrategyCheckStatus.PASS
                MarketRegime.SIDEWAYS_CAUTIOUS -> StrategyCheckStatus.WATCH
                MarketRegime.CORRECTION, MarketRegime.BEAR_RISK_OFF -> StrategyCheckStatus.FAIL
            }
            regimeNote = "${macro.marketRegime.summary} USD/INR ${String.format(Locale.US, "%.2f", macro.usdInrPrice)} · US 10Y ${String.format(Locale.US, "%.2f%%", macro.us10yYield)}."
        } else {
            regimeMult = 1.0
            regimeMetric = "Live Macro Syncing"
            regimeStatus = StrategyCheckStatus.WATCH
            regimeNote = "Broader Nifty 50 and global liquidity regime syncs automatically when connected."
        }
        pillars += FivePillarScoreItem(
            pillarName = "4. Market Conditions",
            liveMetric = regimeMetric,
            status = regimeStatus,
            impactNote = regimeNote
        )

        // 5. Geopolitical Risk & Sector Sensitivity
        val geoMult: Double
        val sectorAdj: Double
        val geoMetric: String
        val geoStatus: StrategyCheckStatus
        val geoNote: String
        if (macro != null) {
            geoMult = macro.geoRiskLevel.multiplier
            val sectorLower = "${stock.sectorOrTag} ${stock.displayName}".lowercase(Locale.US)
            val isOilSensitive = listOf(
                "auto", "paint", "aviation", "airline", "chemical", "tyre",
                "cement", "logistics", "oil", "energy", "infra", "fmcg"
            ).any { sectorLower.contains(it) }
            val isExportEarner = listOf(
                "it", "tech", "software", "pharma", "health", "export", "services"
            ).any { sectorLower.contains(it) }
            val isDefenseOrCommodity = listOf(
                "defence", "defense", "metal", "mining", "gold", "steel"
            ).any { sectorLower.contains(it) }

            val oilSpike = macro.brentCrudePrice >= 86.0 || macro.brentCrude5DayChangePct >= 3.5
            val rupeeWeakening = macro.usdInr5DayChangePct >= 0.6

            val sectorExtraNote: String
            when {
                isOilSensitive && oilSpike -> {
                    sectorAdj = 0.96
                    sectorExtraNote = " Sector headwind: elevated Brent Crude ($${String.format(Locale.US, "%.1f", macro.brentCrudePrice)}) pressures input margins."
                }
                isExportEarner && rupeeWeakening -> {
                    sectorAdj = 1.025
                    sectorExtraNote = " Sector cushion: weaker INR (${String.format(Locale.US, "%+.1f%%", macro.usdInr5DayChangePct)} 5D) supports export realizations."
                }
                isDefenseOrCommodity && (macro.geoRiskLevel == GeopoliticalRiskLevel.ELEVATED || macro.geoRiskLevel == GeopoliticalRiskLevel.HIGH_SHOCK) -> {
                    sectorAdj = 1.015
                    sectorExtraNote = " Sector resilience: strategic/commodity theme holds firmer during global stress."
                }
                else -> {
                    sectorAdj = 1.0
                    sectorExtraNote = ""
                }
            }

            geoMetric = String.format(
                Locale.US,
                "Brent $%.0f (%+.1f%%) · %s",
                macro.brentCrudePrice,
                macro.brentCrude5DayChangePct,
                macro.geoRiskLevel.shortLabel
            )
            geoStatus = when (macro.geoRiskLevel) {
                GeopoliticalRiskLevel.LOW -> StrategyCheckStatus.PASS
                GeopoliticalRiskLevel.MODERATE -> StrategyCheckStatus.WATCH
                GeopoliticalRiskLevel.ELEVATED, GeopoliticalRiskLevel.HIGH_SHOCK -> StrategyCheckStatus.FAIL
            }
            val topHeadlineSuffix = macro.geoHeadlines.firstOrNull()?.let { " Latest: $it" } ?: ""
            geoNote = "${macro.geoRiskLevel.note}$sectorExtraNote$topHeadlineSuffix"
        } else {
            geoMult = 1.0
            sectorAdj = 1.0
            geoMetric = "Global Feeds Syncing"
            geoStatus = StrategyCheckStatus.WATCH
            geoNote = "Monitors Brent Crude, Gold safe-haven flows, USD/INR, and live geopolitical headlines."
        }
        pillars += FivePillarScoreItem(
            pillarName = "5. Geopolitical & Commodity Impact",
            liveMetric = geoMetric,
            status = geoStatus,
            impactNote = geoNote
        )

        val combined = (companyMult * behaviorMult * regimeMult * geoMult * sectorAdj).coerceIn(0.76, 1.16)
        val adjPct = (combined - 1.0) * 100.0
        val headline = buildAdjustmentHeadline(adjPct, macro, backData)

        return FivePillarIntelligenceReport(
            targetMultiplier = combined,
            adjustmentPercent = adjPct,
            adjustmentHeadline = headline,
            pillars = pillars,
            macroUsed = macro,
            companyBackData = backData
        )
    }

    fun evaluateIpoMacroContext(
        ipo: IpoItem,
        macro: MacroGeopoliticalSnapshot?
    ): FivePillarIntelligenceReport {
        val gmpPct = ipo.gmpPercent
        val sub = ipo.subscriptionTotal ?: 0.0
        val pillars = mutableListOf<FivePillarScoreItem>()

        // 1. Live IPO Demand
        val demandStatus = when {
            gmpPct >= 20.0 && (sub >= 10.0 || sub == 0.0) -> StrategyCheckStatus.PASS
            gmpPct >= 5.0 -> StrategyCheckStatus.WATCH
            else -> StrategyCheckStatus.FAIL
        }
        pillars += FivePillarScoreItem(
            pillarName = "1. Live GMP & Subscription",
            liveMetric = String.format(Locale.US, "GMP %+.1f%% · Sub %s", gmpPct, if (sub > 0.0) "${String.format(Locale.US, "%.1f", sub)}x" else "Updating"),
            status = demandStatus,
            impactNote = if (demandStatus == StrategyCheckStatus.PASS) {
                "Active grey-market demand and subscription depth support listing-day liquidity."
            } else if (demandStatus == StrategyCheckStatus.WATCH) {
                "Moderate demand; wait for final Day-3 QIB institutional subscription before committing size."
            } else {
                "Weak grey-market pricing raises flat or discount listing risk — prioritize strict stop-loss."
            }
        )

        // 2. Issue & Liquidity Structure (Company / Issue Back Data)
        val isSme = ipo.board == IpoBoard.SME
        val issueStatus = if (isSme) StrategyCheckStatus.WATCH else StrategyCheckStatus.PASS
        pillars += FivePillarScoreItem(
            pillarName = "2. Issue & Liquidity Profile",
            liveMetric = "${ipo.board.label} · ${ipo.issueSizeLabel ?: "Lot ${ipo.lotSize}"}",
            status = issueStatus,
            impactNote = if (isSme) {
                "SME issues trade only in full lots with 5% circuit limits — liquidity can freeze quickly if sentiment turns."
            } else {
                "Mainboard issue allows flexible partial profit booking and deeper institutional post-listing liquidity."
            }
        )

        // 3. Human Nature (IPO Flipper Psychology)
        val crowdStatus: StrategyCheckStatus
        val crowdMetric: String
        val crowdNote: String
        val crowdMult: Double
        if (macro != null) {
            crowdMetric = String.format(Locale.US, "VIX %.1f · %s", macro.indiaVix, macro.crowdState.shortLabel)
            when {
                gmpPct >= 40.0 && (macro.crowdState == CrowdPsychologyState.EXTREME_EUPHORIA || macro.crowdState == CrowdPsychologyState.FEAR_CAUTIOUS || macro.crowdState == CrowdPsychologyState.EXTREME_FEAR) -> {
                    crowdStatus = StrategyCheckStatus.FAIL
                    crowdMult = 0.94
                    crowdNote = "High flipper-dump risk: crowded ${String.format(Locale.US, "%.0f%%", gmpPct)} GMP in ${macro.crowdState.label} triggers sharp 10:00–10:45 AM profit-booking."
                }
                macro.crowdState == CrowdPsychologyState.EXTREME_FEAR -> {
                    crowdStatus = StrategyCheckStatus.FAIL
                    crowdMult = 0.92
                    crowdNote = "Elevated fear (VIX ${String.format(Locale.US, "%.1f", macro.indiaVix)}) shrinks listing pops; book early rather than hoping for Day 2–3 spikes."
                }
                macro.crowdState == CrowdPsychologyState.CALM_BALANCED -> {
                    crowdStatus = StrategyCheckStatus.PASS
                    crowdMult = 1.02
                    crowdNote = "Calm volatility supports smoother price discovery on listing day."
                }
                else -> {
                    crowdStatus = StrategyCheckStatus.WATCH
                    crowdMult = 0.98
                    crowdNote = macro.crowdState.note
                }
            }
        } else {
            crowdStatus = if (gmpPct >= 45.0) StrategyCheckStatus.WATCH else StrategyCheckStatus.PASS
            crowdMetric = if (gmpPct >= 45.0) "High Flipper Risk" else "Standard Demand"
            crowdMult = 1.0
            crowdNote = "Watch 10:00–10:45 AM opening-hour retail flipper supply on listing morning."
        }
        pillars += FivePillarScoreItem(
            pillarName = "3. Human Nature (Flipper Mood)",
            liveMetric = crowdMetric,
            status = crowdStatus,
            impactNote = crowdNote
        )

        // 4. Market Conditions
        val regimeMult = macro?.marketRegime?.multiplier ?: 1.0
        pillars += FivePillarScoreItem(
            pillarName = "4. Market Conditions",
            liveMetric = macro?.let {
                String.format(Locale.US, "%s · Nifty %+.1f%% vs 200D", it.marketRegime.shortLabel, it.niftyVs200DmaPct)
            } ?: "Live Macro Syncing",
            status = when (macro?.marketRegime) {
                MarketRegime.STRONG_BULL, MarketRegime.HEALTHY_UPTREND -> StrategyCheckStatus.PASS
                MarketRegime.CORRECTION, MarketRegime.BEAR_RISK_OFF -> StrategyCheckStatus.FAIL
                else -> StrategyCheckStatus.WATCH
            },
            impactNote = macro?.marketRegime?.summary ?: "Nifty 50 trend adjusts listing follow-through targets automatically."
        )

        // 5. Geopolitical Risk
        val geoMult = macro?.geoRiskLevel?.multiplier ?: 1.0
        pillars += FivePillarScoreItem(
            pillarName = "5. Geopolitical Impact",
            liveMetric = macro?.let {
                String.format(Locale.US, "Brent $%.0f · Gold %+.1f%% · %s", it.brentCrudePrice, it.gold5DayChangePct, it.geoRiskLevel.shortLabel)
            } ?: "Live Geo Syncing",
            status = when (macro?.geoRiskLevel) {
                GeopoliticalRiskLevel.LOW -> StrategyCheckStatus.PASS
                GeopoliticalRiskLevel.ELEVATED, GeopoliticalRiskLevel.HIGH_SHOCK -> StrategyCheckStatus.FAIL
                else -> StrategyCheckStatus.WATCH
            },
            impactNote = macro?.geoRiskLevel?.note ?: "Tracks Brent Crude, Gold safe-haven spikes, and live geopolitical news."
        )

        val combined = (crowdMult * regimeMult * geoMult).coerceIn(0.78, 1.10)
        val adjPct = (combined - 1.0) * 100.0
        val headline = buildAdjustmentHeadline(adjPct, macro, backData = null)

        return FivePillarIntelligenceReport(
            targetMultiplier = combined,
            adjustmentPercent = adjPct,
            adjustmentHeadline = headline,
            pillars = pillars,
            macroUsed = macro,
            companyBackData = null
        )
    }

    private fun buildAdjustmentHeadline(
        adjPct: Double,
        macro: MacroGeopoliticalSnapshot?,
        backData: CompanyBackData?
    ): String {
        val signStr = String.format(Locale.US, "%+.1f%%", adjPct)
        return when {
            adjPct >= 3.0 -> {
                val driver = when {
                    (backData?.fundamentalScore ?: 0) >= 72 && macro?.marketRegime == MarketRegime.STRONG_BULL ->
                        "Strong Company + Bull Market"
                    (backData?.fundamentalScore ?: 0) >= 72 ->
                        "Strong 5Y Fundamentals"
                    else ->
                        "Bull Macro & Calm VIX"
                }
                "$signStr Target Boost · $driver"
            }
            adjPct <= -3.5 -> {
                val driver = when {
                    macro?.geoRiskLevel == GeopoliticalRiskLevel.HIGH_SHOCK || macro?.geoRiskLevel == GeopoliticalRiskLevel.ELEVATED ->
                        "Geopolitical & Macro Risk Trim"
                    macro?.marketRegime == MarketRegime.BEAR_RISK_OFF || macro?.marketRegime == MarketRegime.CORRECTION ->
                        "Market Correction Caution"
                    (backData?.fundamentalScore ?: 55) <= 42 ->
                        "Weak Back-Data Trim"
                    else ->
                        "High Volatility Caution"
                }
                "$signStr Conservative Trim · $driver"
            }
            else -> "Balanced 5-Pillar Calibration ($signStr)"
        }
    }
}
