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
}
