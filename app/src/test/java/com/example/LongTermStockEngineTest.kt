package com.example

import com.example.domain.IntradayTechnicalEngine
import com.example.domain.LongTermStockEngine
import com.example.model.DailyCandle
import com.example.model.IntradayCandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LongTermStockEngineTest {

    @Test
    fun strongTwoYearUptrendProducesBullishVerdictWithValidTargetsAndStopLoss() {
        // 420 trading sessions steadily climbing from ₹500 to ₹860 with slight healthy pullback at the end
        val candles = (0 until 420).map { i ->
            val trend = 500.0 + i * 0.90
            val pullback = if (i > 400) (i - 400) * 1.4 else 0.0
            val close = trend - pullback
            val isUpDay = i % 3 != 0
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close - 2.0,
                high = close + 5.0,
                low = close - 5.0,
                close = close,
                volume = if (isUpDay) 900_000L else 420_000L
            )
        }

        val analysis = LongTermStockEngine.analyzeStock(
            yahooSymbol = "INFY.NS",
            symbol = "INFY",
            displayName = "Infosys Ltd",
            sectorOrTag = "IT Services",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )

        assertTrue("Expected bullish 1-2Y verdict, got ${analysis.verdict}", analysis.verdict.isBullish)
        assertTrue("Expected Golden Cross", analysis.isGoldenCross)
        assertTrue("Expected positive 2Y CAGR", analysis.twoYearCagrPercent > 15.0)
        assertTrue("1Y Target must exceed current price", analysis.target1Year > analysis.lastPrice)
        assertTrue("2Y Target must exceed 1Y Target", analysis.target2Year > analysis.target1Year)
        assertTrue("Exit SL must be below current price", analysis.exitStopLoss < analysis.lastPrice)
        assertTrue("Buy zone low <= high", analysis.buyZoneLow <= analysis.buyZoneHigh)
        assertEquals(6, analysis.indicatorChecks.size)
        assertEquals(48, analysis.chartCloses.size)
    }

    @Test
    fun structuralTwoYearDowntrendProducesSellVerdictAndRiskWarnings() {
        val candles = (0 until 360).map { i ->
            val close = (1200.0 - i * 1.65).coerceAtLeast(300.0)
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close + 4.0,
                high = close + 8.0,
                low = close - 6.0,
                close = close,
                volume = if (i % 2 == 0) 1_100_000L else 350_000L
            )
        }

        val analysis = LongTermStockEngine.analyzeStock(
            yahooSymbol = "WEAK.NS",
            symbol = "WEAK",
            displayName = "Weak Corp",
            sectorOrTag = "Industrial",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )

        assertTrue("Expected bearish 1-2Y verdict, got ${analysis.verdict}", analysis.verdict.isBearish)
        assertFalse("Expected Death Cross", analysis.isGoldenCross)
        assertTrue("Expected negative 2Y CAGR", analysis.twoYearCagrPercent < 0.0)
        assertTrue("Expected risk warnings populated", analysis.riskWarnings.isNotEmpty())
    }

    @Test
    fun intradaySixIndicatorMatrixComputesSupertrendMacdAndBollingerConfluence() {
        val candles = (0 until 30).map { i ->
            val base = 1000.0 + i * 4.5
            IntradayCandle(
                timestampEpochSec = 1_700_000_000L + i * 300L,
                open = base - 1.5,
                high = base + 3.0,
                low = base - 2.5,
                close = base + 2.0,
                volume = if (i >= 27) 600_000L else 220_000L
            )
        }

        val result = IntradayTechnicalEngine.analyzeAsset(
            symbol = "RELIANCE",
            displayName = "Reliance Ind.",
            sectorOrTag = "Energy",
            isIndex = false,
            lastPrice = candles.last().close,
            previousClose = 995.0,
            candles = candles,
            yahooSymbol = "RELIANCE.NS"
        )

        assertEquals(6, result.indicatorVotes.size)
        assertTrue("Supertrend should be bullish in steady uptrend", result.supertrendBullish)
        assertTrue("Expected majority bullish indicators", result.bullishIndicatorCount >= 4)
        assertEquals("RELIANCE.NS", result.yahooSymbol)
    }

    @Test
    fun sidewaysStockNear200DmaComputesBalancedHoldAndValidRiskReward() {
        val candles = (0 until 260).map { i ->
            val wave = if (i % 10 < 5) 6.0 else -6.0
            val close = 400.0 + wave
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close - 1.0,
                high = close + 4.0,
                low = close - 4.0,
                close = close,
                volume = 300_000L
            )
        }

        val analysis = LongTermStockEngine.analyzeStock(
            yahooSymbol = "ITC.NS",
            symbol = "ITC",
            displayName = "ITC Limited",
            sectorOrTag = "FMCG",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )

        assertTrue("Expected distance from 200 DMA within ±5%", kotlin.math.abs(analysis.distanceFrom200DmaPercent) <= 5.0)
        assertTrue("Expected valid risk-reward ratio", analysis.riskReward2Y >= 0.4)
        assertEquals(6, analysis.indicatorChecks.size)
        assertTrue("Expected non-empty thesis points", analysis.thesisPoints.isNotEmpty())
    }

    @Test
    fun under50CoiledBaseWithVolumeSurgeProducesBullishBreakoutAndLongTermTargets() {
        // 340 days climbing steadily from ₹14 to ₹36, then tightening into a coiled base with volume surge
        val candles = (0 until 340).map { i ->
            val close = if (i < 320) {
                14.0 + i * 0.068
            } else {
                35.8 + (i - 320) * 0.05
            }
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close - 0.15,
                high = close + 0.35,
                low = close - 0.30,
                close = close,
                volume = if (i >= 325) 2_800_000L else 1_100_000L
            )
        }

        val opp = com.example.domain.Under50BreakoutEngine.analyzeOpportunity(
            yahooSymbol = "UCOBANK.NS",
            symbol = "UCOBANK",
            displayName = "UCO Bank",
            sectorOrTag = "PSU Bank",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )

        assertTrue("Expected sub-50 price", opp.lastPrice <= 50.0)
        assertTrue("Expected bullish breakout stage, got ${opp.stage}", opp.stage.isBullish)
        assertTrue("Expected strong 3-4M boom score >= 65, got ${opp.boomScore3To4M}", opp.boomScore3To4M >= 65)
        assertTrue("Expected 3-4M target > CMP", opp.target3To4Month > opp.lastPrice)
        assertTrue("Expected long-term target > 3-4M target", opp.targetLongTerm > opp.target3To4Month)
        assertTrue("Expected stop-loss < CMP", opp.stopLoss < opp.lastPrice)
        assertTrue("Expected volume surge > 1.3x", opp.volumeSurgeRatio >= 1.3)
        assertTrue("Expected catalyst notes", opp.catalystNotes.isNotEmpty())
    }

    @Test
    fun under50FallingKnifeIsFlaggedAsAvoidHighRisk() {
        val candles = (0 until 300).map { i ->
            val close = (48.0 - i * 0.10).coerceAtLeast(12.0)
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close + 0.25,
                high = close + 0.45,
                low = close - 0.35,
                close = close,
                volume = 900_000L
            )
        }

        val opp = com.example.domain.Under50BreakoutEngine.analyzeOpportunity(
            yahooSymbol = "FALL.NS",
            symbol = "FALL",
            displayName = "Falling Stock",
            sectorOrTag = "Telecom",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )

        assertTrue("Expected bearish stage, got ${opp.stage}", opp.stage.isBearish)
        assertTrue("Expected low combined score", opp.combinedScore < 50)
    }

    @Test
    fun pennyStockVolumeBlastBreakoutProducesBullishSignalAndValidTargets() {
        // 260 sessions: gradual base around ₹9.50 -> ₹13.20 with normal pullbacks, then tight coil + 2.6x 3-day volume blast
        val candles = (0 until 260).map { i ->
            val wave = if (i % 3 == 0) -0.18 else 0.12
            val close = when {
                i < 245 -> 9.50 + i * 0.015 + wave
                i < 257 -> 13.10 + (if (i % 2 == 0) -0.14 else 0.14)
                else -> 13.25 + (i - 257) * 0.22
            }
            val vol = if (i >= 257) 18_000_000L else 6_500_000L
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close - 0.06,
                high = close + 0.14,
                low = close - 0.12,
                close = close,
                volume = vol
            )
        }

        val penny = com.example.domain.PennyStockBoomEngine.analyzePennyStock(
            yahooSymbol = "JPOWER.NS",
            symbol = "JPOWER",
            displayName = "Jaiprakash Power",
            sectorOrTag = "Power",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )

        assertTrue("Expected penny price <= ₹30", penny.lastPrice <= 30.0)
        assertTrue("Expected bullish penny signal, got ${penny.signal}", penny.signal.isBullish)
        assertTrue("Expected strong 5-15D spike score >= 70, got ${penny.daysBoomScore}", penny.daysBoomScore >= 70)
        assertTrue("Expected 3-day volume blast >= 2.0x, got ${penny.volumeBlastRatio3D}", penny.volumeBlastRatio3D >= 2.0)
        assertTrue("Expected 5-15D target > CMP", penny.targetDays > penny.lastPrice)
        assertTrue("Expected 1-3M target > 5-15D target", penny.targetMonths > penny.targetDays)
        assertTrue("Expected strict SL < CMP", penny.strictStopLoss < penny.lastPrice)
        assertTrue("Expected trigger notes", penny.triggerNotes.isNotEmpty())
    }

    @Test
    fun pennyStockSustainedDowntrendIsFlaggedHighRiskAvoid() {
        val candles = (0 until 240).map { i ->
            val close = (24.0 - i * 0.065).coerceAtLeast(4.0)
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close + 0.12,
                high = close + 0.18,
                low = close - 0.15,
                close = close,
                volume = 400_000L
            )
        }

        val penny = com.example.domain.PennyStockBoomEngine.analyzePennyStock(
            yahooSymbol = "WEAKPENNY.NS",
            symbol = "WEAKPENNY",
            displayName = "Weak Penny Ltd",
            sectorOrTag = "Textiles",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )

        assertEquals(com.example.model.PennyBoomSignal.HIGH_RISK_AVOID, penny.signal)
        assertTrue("Expected low overall score, got ${penny.overallScore}", penny.overallScore < 45)
    }

    @Test
    fun stockPredictionEngineProducesInvestVerdictAndOrderedMultiHorizonForecasts() {
        val candles = (0 until 400).map { i ->
            val trend = 200.0 + i * 0.42
            val pullback = if (i > 382) (i - 382) * 0.65 else 0.0
            val close = trend - pullback
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close - 1.0,
                high = close + 2.5,
                low = close - 2.2,
                close = close,
                volume = if (i % 3 != 0) 1_200_000L else 500_000L
            )
        }

        val lt = LongTermStockEngine.analyzeStock(
            yahooSymbol = "TATASTEEL.NS",
            symbol = "TATASTEEL",
            displayName = "Tata Steel",
            sectorOrTag = "Metals",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )
        val pred = com.example.domain.StockPredictionEngine.buildPrediction(lt)

        assertTrue("Expected positive invest decision, got ${pred.decision}", pred.decision.isPositive)
        assertTrue("Expected 3M target > CMP", pred.target3Month > lt.lastPrice)
        assertTrue("Expected 6M target >= 3M target", pred.target6Month >= pred.target3Month)
        assertTrue("Expected 1Y target >= 6M target", pred.target1Year >= pred.target6Month)
        assertTrue("Expected 2Y target >= 1Y target", pred.target2Year >= pred.target1Year)
        assertTrue("Expected non-empty plain verdict", pred.plainVerdict.isNotBlank())
    }

    @Test
    fun stockPredictionEngineFlagsDowntrendAsDoNotInvest() {
        val candles = (0 until 320).map { i ->
            val close = (500.0 - i * 0.85).coerceAtLeast(120.0)
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close + 2.0,
                high = close + 4.0,
                low = close - 3.0,
                close = close,
                volume = 900_000L
            )
        }

        val lt = LongTermStockEngine.analyzeStock(
            yahooSymbol = "BEAR.NS",
            symbol = "BEAR",
            displayName = "Bearish Ltd",
            sectorOrTag = "Industrial",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )
        val pred = com.example.domain.StockPredictionEngine.buildPrediction(lt)

        assertEquals(com.example.model.InvestDecision.DO_NOT_INVEST, pred.decision)
        assertTrue("Expected high avoid confidence", pred.confidencePercent >= 60)
    }

    @Test
    fun proStrategyEngineProducesStage2BuyAndSellLaddersForInstitutionalLeader() {
        val candles = (0 until 420).map { i ->
            val trend = 500.0 + i * 0.90
            val pullback = if (i > 402) (i - 402) * 1.2 else 0.0
            val close = trend - pullback
            val isUpDay = i % 3 != 0
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close - 2.0,
                high = close + 5.0,
                low = close - 5.0,
                close = close,
                volume = if (isUpDay) 1_000_000L else 420_000L
            )
        }

        val lt = LongTermStockEngine.analyzeStock(
            yahooSymbol = "INFY.NS",
            symbol = "INFY",
            displayName = "Infosys Ltd",
            sectorOrTag = "IT Services",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )

        val playbook = com.example.domain.ProStrategyEngine.buildPlaybook(lt)

        assertEquals(com.example.model.MarketStage.STAGE_2_ADVANCING, playbook.stage)
        assertFalse("Stage 2 leader should not avoid fresh buys", playbook.shouldAvoidFreshBuy)
        assertTrue("Expected >= 4/5 strategies passed, got ${playbook.strategyPassCount}", playbook.strategyPassCount >= 4)
        assertEquals(5, playbook.strategyChecks.size)
        assertEquals(3, playbook.buyLadder.size)
        assertEquals(100, playbook.buyLadder.sumOf { it.allocationPercent })
        assertEquals(3, playbook.sellLadder.size)
        assertEquals(100, playbook.sellLadder.sumOf { it.bookPercent })
        assertTrue("Sell 1 must exceed CMP", playbook.sellLadder[0].targetPrice > lt.lastPrice)
        assertTrue("Sell 2 must exceed Sell 1", playbook.sellLadder[1].targetPrice > playbook.sellLadder[0].targetPrice)
        assertTrue("Sell 3 must exceed Sell 2", playbook.sellLadder[2].targetPrice > playbook.sellLadder[1].targetPrice)
        assertTrue("Hard stop must be below CMP", playbook.hardStopLossPrice < lt.lastPrice)
    }

    @Test
    fun proStrategyEngineFlagsStage4DowntrendAndAdvisesWaitingForReversal() {
        val candles = (0 until 360).map { i ->
            val close = (1000.0 - i * 1.45).coerceAtLeast(240.0)
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close + 3.0,
                high = close + 6.0,
                low = close - 5.0,
                close = close,
                volume = if (i % 2 == 0) 1_150_000L else 400_000L
            )
        }

        val lt = LongTermStockEngine.analyzeStock(
            yahooSymbol = "DOWN.NS",
            symbol = "DOWN",
            displayName = "Downtrend Corp",
            sectorOrTag = "Metals",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )

        val playbook = com.example.domain.ProStrategyEngine.buildPlaybook(lt)

        assertEquals(com.example.model.MarketStage.STAGE_4_DECLINING, playbook.stage)
        assertTrue("Stage 4 downtrend must advise avoiding fresh buys", playbook.shouldAvoidFreshBuy)
        assertTrue("Expected <= 2 strategies passed, got ${playbook.strategyPassCount}", playbook.strategyPassCount <= 2)
        assertTrue("Reversal trigger must be above CMP", playbook.reversalTriggerPrice > lt.lastPrice)
    }

    @Test
    fun overnightFourPercentDipDoesNotFlipLongTermBuyToSell() {
        val lastNightCandles = (0 until 320).map { i ->
            val close = 400.0 + i * 0.45
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close - 1.5,
                high = close + 3.5,
                low = close - 3.0,
                close = close,
                volume = if (i % 3 != 0) 900_000L else 500_000L
            )
        }
        val lastNight = LongTermStockEngine.analyzeStock(
            yahooSymbol = "STABLE.NS",
            symbol = "STABLE",
            displayName = "Stable Corp",
            sectorOrTag = "Banking",
            lastPrice = lastNightCandles.last().close,
            previousClose = lastNightCandles[lastNightCandles.lastIndex - 1].close,
            candles = lastNightCandles
        )
        assertTrue("Last night should be bullish, got ${lastNight.verdict}", lastNight.verdict.isBullish)

        // Next morning: sudden -4.5% red candle on heavy volume
        val dipClose = lastNightCandles.last().close * 0.955
        val nextMorningCandles = lastNightCandles + DailyCandle(
            timestampEpochSec = lastNightCandles.last().timestampEpochSec + 86_400L,
            open = lastNightCandles.last().close,
            high = lastNightCandles.last().close,
            low = dipClose - 2.0,
            close = dipClose,
            volume = 1_800_000L
        )
        val nextMorning = LongTermStockEngine.analyzeStock(
            yahooSymbol = "STABLE.NS",
            symbol = "STABLE",
            displayName = "Stable Corp",
            sectorOrTag = "Banking",
            lastPrice = dipClose,
            previousClose = lastNightCandles.last().close,
            candles = nextMorningCandles
        )
        val nextPlaybook = com.example.domain.ProStrategyEngine.buildPlaybook(nextMorning)

        assertFalse(
            "A 1-day -4.5% dip must NEVER flip a long-term Buy into Sell/BookProfit (got ${nextMorning.verdict})",
            nextMorning.verdict.isBearish
        )
        assertFalse(
            "ProStrategyEngine must stay aligned and not flip to avoid on a 1-day dip",
            nextPlaybook.shouldAvoidFreshBuy
        )
    }

    @Test
    fun geopoliticalShockAndBearRegimeReduceStockTargetsAndTightenRisk() {
        val candles = (0 until 420).map { i ->
            val close = 500.0 + i * 0.85
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close - 2.0,
                high = close + 4.5,
                low = close - 4.0,
                close = close,
                volume = if (i % 3 != 0) 950_000L else 450_000L
            )
        }
        val stock = LongTermStockEngine.analyzeStock(
            yahooSymbol = "ASIANPAINT.NS",
            symbol = "ASIANPAINT",
            displayName = "Asian Paints",
            sectorOrTag = "Paints & Chemicals",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )

        val ds = com.example.data.MacroAndCompanyDataSource()
        val bullMacro = ds.computeMacroSnapshot(
            niftyPrice = 25_000.0,
            niftyDayChangePct = 0.8,
            niftyVs50DmaPct = 2.8,
            niftyVs200DmaPct = 7.5,
            sp500DayChangePct = 0.6,
            indiaVix = 13.8,
            usVix = 14.0,
            brentCrudePrice = 72.0,
            brentCrude5DayChangePct = -1.2,
            goldPriceUsd = 2600.0,
            gold5DayChangePct = 0.2,
            usdInrPrice = 83.8,
            usdInr5DayChangePct = -0.1,
            us10yYield = 4.0,
            geoHeadlines = listOf("Global trade truce boosts FII inflows into Indian equities"),
            nowMillis = 1_750_000_000_000L
        )
        val shockMacro = ds.computeMacroSnapshot(
            niftyPrice = 21_200.0,
            niftyDayChangePct = -2.4,
            niftyVs50DmaPct = -6.5,
            niftyVs200DmaPct = -10.5,
            sp500DayChangePct = -2.1,
            indiaVix = 27.5,
            usVix = 28.0,
            brentCrudePrice = 98.0,
            brentCrude5DayChangePct = 8.4,
            goldPriceUsd = 2950.0,
            gold5DayChangePct = 5.2,
            usdInrPrice = 86.4,
            usdInr5DayChangePct = 1.6,
            us10yYield = 4.9,
            geoHeadlines = listOf(
                "Middle East war escalation spikes Brent crude near $100",
                "Global tariff shock triggers heavy FII selloff in emerging markets",
                "Missile strike tensions push gold to record high",
                "Sanctions crisis deepens energy supply fears"
            ),
            nowMillis = 1_750_000_000_000L
        )

        val bullPlaybook = com.example.domain.ProStrategyEngine.buildPlaybook(stock, macro = bullMacro)
        val shockPlaybook = com.example.domain.ProStrategyEngine.buildPlaybook(stock, macro = shockMacro)

        assertEquals(com.example.model.MarketRegime.STRONG_BULL, bullMacro.marketRegime)
        assertEquals(com.example.model.GeopoliticalRiskLevel.HIGH_SHOCK, shockMacro.geoRiskLevel)
        assertTrue(
            "Shock target multiplier (${shockPlaybook.fivePillarReport!!.targetMultiplier}) must be < 0.90",
            shockPlaybook.fivePillarReport!!.targetMultiplier < 0.90
        )
        assertTrue(
            "Shock 1Y target (${shockPlaybook.sellLadder[1].targetPrice}) must be lower than bull 1Y target (${bullPlaybook.sellLadder[1].targetPrice})",
            shockPlaybook.sellLadder[1].targetPrice < bullPlaybook.sellLadder[1].targetPrice
        )
        assertTrue(
            "Shock 2Y target (${shockPlaybook.sellLadder[2].targetPrice}) must be lower than bull 2Y target (${bullPlaybook.sellLadder[2].targetPrice})",
            shockPlaybook.sellLadder[2].targetPrice < bullPlaybook.sellLadder[2].targetPrice
        )
        assertTrue(
            "Hard stop-loss should tighten upward during geopolitical shock",
            shockPlaybook.hardStopLossPrice >= bullPlaybook.hardStopLossPrice
        )
        assertEquals(5, shockPlaybook.fivePillarReport!!.pillars.size)
    }

    @Test
    fun strongVsWeakCompanyBackDataAdjustsQualityScoreAndTargets() {
        val candles = (0 until 400).map { i ->
            val close = 300.0 + i * 0.55
            DailyCandle(
                timestampEpochSec = 1_700_000_000L + i * 86_400L,
                open = close - 1.0,
                high = close + 3.0,
                low = close - 2.5,
                close = close,
                volume = 800_000L
            )
        }
        val stock = LongTermStockEngine.analyzeStock(
            yahooSymbol = "QUALITY.NS",
            symbol = "QUALITY",
            displayName = "Quality Corp",
            sectorOrTag = "IT Services",
            lastPrice = candles.last().close,
            previousClose = candles[candles.lastIndex - 1].close,
            candles = candles
        )

        val ds = com.example.data.MacroAndCompanyDataSource()
        val strongBack = ds.evaluateCompanyBackData(
            symbol = "QUALITY",
            marketCapCr = 85_000.0,
            peRatio = 24.0,
            roePercent = 26.0,
            rocePercent = 31.0,
            bookValue = 180.0,
            dividendYieldPercent = 1.8,
            salesGrowth3YPercent = 19.0,
            profitGrowth3YPercent = 24.0,
            fiveYearCagrPercent = 22.0,
            positiveYearsCount = 5,
            totalYearsAnalyzed = 5,
            worst5YearDrawdownPercent = 18.0,
            hasScreenerData = true
        )
        val weakBack = ds.evaluateCompanyBackData(
            symbol = "WEAKCO",
            marketCapCr = 1_200.0,
            peRatio = 112.0,
            roePercent = -4.0,
            rocePercent = 1.5,
            bookValue = 12.0,
            dividendYieldPercent = 0.0,
            salesGrowth3YPercent = -6.0,
            profitGrowth3YPercent = -18.0,
            fiveYearCagrPercent = -10.0,
            positiveYearsCount = 1,
            totalYearsAnalyzed = 5,
            worst5YearDrawdownPercent = 68.0,
            hasScreenerData = true
        )

        assertTrue("Strong company score should be >= 75, got ${strongBack.fundamentalScore}", strongBack.fundamentalScore >= 75)
        assertTrue("Weak company score should be <= 35, got ${weakBack.fundamentalScore}", weakBack.fundamentalScore <= 35)

        val strongPlaybook = com.example.domain.ProStrategyEngine.buildPlaybook(stock, backData = strongBack)
        val weakPlaybook = com.example.domain.ProStrategyEngine.buildPlaybook(stock, backData = weakBack)

        assertTrue(
            "Strong back-data 2Y target must exceed weak back-data 2Y target",
            strongPlaybook.sellLadder[2].targetPrice > weakPlaybook.sellLadder[2].targetPrice
        )
    }

    @Test
    fun screenerHtmlParserExtractsRealFundamentalRatiosAndGrowth() {
        val sampleHtml = """
            <html><body>
            <ul id="top-ratios">
              <li><span class="name">Market Cap</span><span class="nowrap value">₹ <span class="number">1,42,500</span> Cr.</span></li>
              <li><span class="name">Stock P/E</span><span class="nowrap value"><span class="number">26.4</span></span></li>
              <li><span class="name">Book Value</span><span class="nowrap value">₹ <span class="number">312</span></span></li>
              <li><span class="name">Dividend Yield</span><span class="nowrap value"><span class="number">1.45</span> %</span></li>
              <li><span class="name">ROCE</span><span class="nowrap value"><span class="number">29.8</span> %</span></li>
              <li><span class="name">ROE</span><span class="nowrap value"><span class="number">23.5</span> %</span></li>
            </ul>
            <table><tr><th>Compounded Sales Growth</th></tr><tr><td>3 Years:</td><td>17%</td></tr></table>
            <table><tr><th>Compounded Profit Growth</th></tr><tr><td>3 Years:</td><td>21%</td></tr></table>
            </body></html>
        """.trimIndent()

        val ds = com.example.data.MacroAndCompanyDataSource()
        val parsed = ds.parseScreenerHtml(sampleHtml)!!

        assertEquals(142500.0, parsed.marketCapCr!!, 0.1)
        assertEquals(26.4, parsed.peRatio!!, 0.01)
        assertEquals(23.5, parsed.roePercent!!, 0.01)
        assertEquals(29.8, parsed.rocePercent!!, 0.01)
        assertEquals(312.0, parsed.bookValue!!, 0.01)
        assertEquals(1.45, parsed.dividendYieldPercent!!, 0.01)
        assertEquals(17.0, parsed.salesGrowth3YPercent!!, 0.01)
        assertEquals(21.0, parsed.profitGrowth3YPercent!!, 0.01)
    }
}
