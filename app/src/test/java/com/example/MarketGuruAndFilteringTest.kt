package com.example

import com.example.data.IpoGmpRemoteDataSource
import com.example.domain.MarketGuruAdvisor
import com.example.model.GuruVerdict
import com.example.model.IpoBoard
import com.example.model.IpoStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketGuruAndFilteringTest {

    private val dataSource = IpoGmpRemoteDataSource()

    @Test
    fun `already listed and stale historical ipos are classified as LISTED`() {
        val today = 20261207 // 7 Dec 2026

        // 1. InvestorGain "L@..." listing tag (e.g. Monochrome old listed IPO)
        assertEquals(
            IpoStatus.LISTED,
            dataSource.inferStatus(
                rawStatus = "Monochrome Ltd L@148.50 (12.5%)",
                openDate = "2026-10-10",
                closeDate = "2026-10-14",
                listingDate = "2026-10-18",
                todayDayCode = today
            )
        )

        // 2. Listing date strictly before today even without "Listed" text
        assertEquals(
            IpoStatus.LISTED,
            dataSource.inferStatus(
                rawStatus = "Old IPO Close",
                openDate = "2026-11-25",
                closeDate = "2026-11-27",
                listingDate = "2026-12-03",
                todayDayCode = today
            )
        )

        // 3. Closed more than 10 days ago with missing listing date -> stale/listed
        assertEquals(
            IpoStatus.LISTED,
            dataSource.inferStatus(
                rawStatus = "Old SME Close",
                openDate = "10-Nov",
                closeDate = "14-Nov",
                listingDate = null,
                todayDayCode = today
            )
        )
    }

    @Test
    fun `unlisted open upcoming and pending listing ipos remain active`() {
        val today = 20261207 // 7 Dec 2026

        assertEquals(
            IpoStatus.OPEN,
            dataSource.inferStatus(
                rawStatus = "Active Open IPO",
                openDate = "06-Dec",
                closeDate = "09-Dec",
                listingDate = "14-Dec",
                todayDayCode = today
            )
        )

        assertEquals(
            IpoStatus.UPCOMING,
            dataSource.inferStatus(
                rawStatus = "Future IPO",
                openDate = "12-Dec",
                closeDate = "15-Dec",
                listingDate = "19-Dec",
                todayDayCode = today
            )
        )

        assertEquals(
            IpoStatus.CLOSED,
            dataSource.inferStatus(
                rawStatus = "Pending Listing IPO",
                openDate = "02-Dec",
                closeDate = "04-Dec",
                listingDate = "09-Dec",
                todayDayCode = today
            )
        )
    }

    @Test
    fun `guru advisor generates sell partial hold verdicts and valid 3 day forecasts`() {
        val highGmpSme = MarketGuruAdvisor.analyze(
            ipoName = "Rocket SME",
            board = IpoBoard.SME,
            issuePrice = 100.0,
            liveGmp = 60.0,
            subscriptionTotal = 45.0
        )
        assertEquals(GuruVerdict.SELL_ON_LISTING, highGmpSme.verdict)
        assertEquals(3, highGmpSme.threeDayForecast.size)
        highGmpSme.threeDayForecast.forEach { day ->
            assertTrue(day.rangeLow <= day.expectedPrice)
            assertTrue(day.expectedPrice <= day.rangeHigh)
        }

        val moderateHold = MarketGuruAdvisor.analyze(
            ipoName = "Steady Mainboard",
            board = IpoBoard.MAINBOARD,
            issuePrice = 300.0,
            liveGmp = 42.0, // +14%
            subscriptionTotal = 28.0
        )
        assertEquals(GuruVerdict.HOLD_FOR_MOMENTUM, moderateHold.verdict)
        assertTrue(moderateHold.holdTargetPrice > moderateHold.sellAtPrice)
        assertEquals(3, moderateHold.guruReasons.size)

        val negativeGmp = MarketGuruAdvisor.analyze(
            ipoName = "Weak Issue",
            board = IpoBoard.MAINBOARD,
            issuePrice = 200.0,
            liveGmp = -10.0,
            subscriptionTotal = 1.5
        )
        assertEquals(GuruVerdict.STRICT_SL_EXIT, negativeGmp.verdict)
        assertTrue(negativeGmp.strictStopLoss < 200.0)
    }

    @Test
    fun `multi source ipo merge combines missing fields and keeps all active and listed ipos`() {
        val src1 = listOf(
            com.example.model.IpoItem(
                id = "alpha_tech",
                name = "Alpha Tech",
                board = IpoBoard.MAINBOARD,
                status = IpoStatus.OPEN,
                priceMin = 100.0,
                priceMax = 110.0,
                lotSize = 135,
                gmp = 25.0,
                gmpPercent = 22.7,
                estimatedListingPrice = 135.0,
                subscriptionTotal = null,
                issueSizeLabel = "₹500 Cr",
                openDate = "09-Dec",
                closeDate = "11-Dec",
                allotmentDate = null,
                listingDate = "16-Dec",
                gmpRangeLabel = null,
                confidenceLabel = null,
                ratingScore = 4,
                lastUpdatedLabel = "Live",
                sourceName = "InvestorGain Live"
            ),
            com.example.model.IpoItem(
                id = "recent_listed",
                name = "Recent Listed Co",
                board = IpoBoard.SME,
                status = IpoStatus.LISTED,
                priceMin = 90.0,
                priceMax = 95.0,
                lotSize = 1200,
                gmp = 18.0,
                gmpPercent = 18.9,
                estimatedListingPrice = 113.0,
                subscriptionTotal = 42.0,
                issueSizeLabel = "₹45 Cr",
                openDate = "28-Nov",
                closeDate = "01-Dec",
                allotmentDate = "02-Dec",
                listingDate = "05-Dec",
                gmpRangeLabel = null,
                confidenceLabel = null,
                ratingScore = 3,
                lastUpdatedLabel = "Live",
                sourceName = "InvestorGain Live"
            )
        )
        val src2 = listOf(
            com.example.model.IpoItem(
                id = "alpha_tech_ltd",
                name = "Alpha Tech Limited IPO",
                board = IpoBoard.MAINBOARD,
                status = IpoStatus.OPEN,
                priceMin = 100.0,
                priceMax = 110.0,
                lotSize = 135,
                gmp = 25.0,
                gmpPercent = 22.7,
                estimatedListingPrice = 135.0,
                subscriptionTotal = 8.4,
                issueSizeLabel = null,
                openDate = "09-Dec",
                closeDate = "11-Dec",
                allotmentDate = "12-Dec",
                listingDate = "16-Dec",
                gmpRangeLabel = "₹20–₹30",
                confidenceLabel = "High",
                ratingScore = 4,
                lastUpdatedLabel = "Live",
                sourceName = "GMPToday Live"
            ),
            com.example.model.IpoItem(
                id = "upcoming_next_month",
                name = "SolarGrid Energy",
                board = IpoBoard.MAINBOARD,
                status = IpoStatus.UPCOMING,
                priceMin = 210.0,
                priceMax = 225.0,
                lotSize = 65,
                gmp = 40.0,
                gmpPercent = 17.8,
                estimatedListingPrice = 265.0,
                subscriptionTotal = null,
                issueSizeLabel = "₹900 Cr",
                openDate = "18-Dec",
                closeDate = "20-Dec",
                allotmentDate = null,
                listingDate = "25-Dec",
                gmpRangeLabel = null,
                confidenceLabel = null,
                ratingScore = 3,
                lastUpdatedLabel = "Live",
                sourceName = "IPOWatch Live"
            )
        )

        val merged = dataSource.mergeAndDeduplicateIpos(listOf(src1, src2))
        assertEquals(3, merged.size)
        val alpha = merged.first { it.name.contains("Alpha Tech") }
        assertEquals(8.4, alpha.subscriptionTotal!!, 0.01)
        assertEquals("₹500 Cr", alpha.issueSizeLabel)
        assertTrue(merged.any { it.status == IpoStatus.UPCOMING && it.name.contains("SolarGrid") })
        assertTrue(merged.any { it.status == IpoStatus.LISTED && it.name.contains("Recent Listed") })
    }

    @Test
    fun `ipo targets adjust downward and lock listing gains earlier during geopolitical shock and high vix`() {
        val ds = com.example.data.MacroAndCompanyDataSource()
        val bullMacro = ds.computeMacroSnapshot(
            niftyPrice = 25_000.0,
            niftyDayChangePct = 0.6,
            niftyVs50DmaPct = 2.5,
            niftyVs200DmaPct = 6.8,
            sp500DayChangePct = 0.5,
            indiaVix = 13.5,
            usVix = 13.8,
            brentCrudePrice = 73.0,
            brentCrude5DayChangePct = -0.8,
            goldPriceUsd = 2600.0,
            gold5DayChangePct = 0.1,
            usdInrPrice = 83.9,
            usdInr5DayChangePct = 0.0,
            us10yYield = 4.1,
            geoHeadlines = emptyList(),
            nowMillis = 1_750_000_000_000L
        )
        val shockMacro = ds.computeMacroSnapshot(
            niftyPrice = 21_500.0,
            niftyDayChangePct = -2.1,
            niftyVs50DmaPct = -5.8,
            niftyVs200DmaPct = -9.4,
            sp500DayChangePct = -1.9,
            indiaVix = 26.5,
            usVix = 27.0,
            brentCrudePrice = 96.0,
            brentCrude5DayChangePct = 7.5,
            goldPriceUsd = 2940.0,
            gold5DayChangePct = 4.8,
            usdInrPrice = 86.2,
            usdInr5DayChangePct = 1.4,
            us10yYield = 4.8,
            geoHeadlines = listOf(
                "War escalation pushes Brent crude sharply higher",
                "Tariff conflict sparks heavy FII outflows",
                "Sanctions shock hits global risk assets",
                "Geopolitical crisis drives safe-haven gold surge"
            ),
            nowMillis = 1_750_000_000_000L
        )

        val bullInsight = MarketGuruAdvisor.analyze(
            ipoName = "Nova Tech Mainboard",
            board = IpoBoard.MAINBOARD,
            issuePrice = 200.0,
            liveGmp = 70.0, // +35%
            subscriptionTotal = 35.0,
            macro = bullMacro
        )
        val shockInsight = MarketGuruAdvisor.analyze(
            ipoName = "Nova Tech Mainboard",
            board = IpoBoard.MAINBOARD,
            issuePrice = 200.0,
            liveGmp = 70.0, // +35%
            subscriptionTotal = 35.0,
            macro = shockMacro
        )

        assertEquals(GuruVerdict.BOOK_PARTIAL_HOLD_REST, bullInsight.verdict)
        assertEquals(GuruVerdict.SELL_ON_LISTING, shockInsight.verdict)
        assertTrue(
            "Shock hold target (${shockInsight.holdTargetPrice}) must be lower than bull hold target (${bullInsight.holdTargetPrice})",
            shockInsight.holdTargetPrice < bullInsight.holdTargetPrice
        )
        assertTrue(
            "Shock Day-3 expected (${shockInsight.threeDayForecast.last().expectedPrice}) must be lower than bull Day-3 (${bullInsight.threeDayForecast.last().expectedPrice})",
            shockInsight.threeDayForecast.last().expectedPrice < bullInsight.threeDayForecast.last().expectedPrice
        )
        assertTrue(
            "Guru reasons should include Live Macro & Geo Calibration details",
            shockInsight.guruReasons.any { it.contains("Live Macro & Geo Calibration") }
        )
    }
}
