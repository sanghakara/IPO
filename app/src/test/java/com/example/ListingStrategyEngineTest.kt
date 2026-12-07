package com.example

import com.example.domain.ListingStrategyEngine
import com.example.model.CustomIpoStrategyPlan
import com.example.model.IpoBoard
import com.example.model.IpoItem
import com.example.model.IpoStatus
import com.example.model.ListingStance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListingStrategyEngineTest {

    private fun sampleIpo(
        gmp: Double,
        priceMax: Double = 200.0,
        lotSize: Int = 75,
        board: IpoBoard = IpoBoard.MAINBOARD,
        sub: Double? = 35.0
    ) = IpoItem(
        id = "test_ipo",
        name = "Test FinTech Ltd",
        board = board,
        status = IpoStatus.OPEN,
        priceMin = priceMax - 10.0,
        priceMax = priceMax,
        lotSize = lotSize,
        gmp = gmp,
        gmpPercent = (gmp / priceMax) * 100.0,
        estimatedListingPrice = priceMax + gmp,
        subscriptionTotal = sub,
        issueSizeLabel = "₹850 Cr",
        openDate = "10 Dec",
        closeDate = "12 Dec",
        allotmentDate = "13 Dec",
        listingDate = "16 Dec",
        gmpRangeLabel = null,
        confidenceLabel = null,
        ratingScore = 4,
        lastUpdatedLabel = "Live",
        sourceName = "Test"
    )

    @Test
    fun `bumper gmp generates book listing gains stance with profit-locking stop loss`() {
        val ipo = sampleIpo(gmp = 120.0, priceMax = 200.0) // +60% GMP -> Est listing ₹320
        val resolved = ListingStrategyEngine.resolveForLiveIpo(ipo, savedPlan = null)

        assertFalse(resolved.isUserCustomized)
        assertEquals(ListingStance.BOOK_LISTING_GAINS, resolved.plan.stance)
        assertTrue(resolved.plan.target1Price >= 320.0)
        assertTrue(resolved.plan.target2Price > resolved.plan.target1Price)
        assertTrue(resolved.plan.stopLossPrice > ipo.priceMax)
        assertEquals(4, resolved.executionSteps.size)
    }

    @Test
    fun `negative gmp generates protective tight stop loss stance`() {
        val ipo = sampleIpo(gmp = -15.0, priceMax = 200.0, sub = 1.2)
        val resolved = ListingStrategyEngine.resolveForLiveIpo(ipo, savedPlan = null)

        assertEquals(ListingStance.PROTECT_CAPITAL_SL, resolved.plan.stance)
        assertTrue(resolved.plan.stopLossPrice < ipo.priceMax)
    }

    @Test
    fun `custom user targets override auto strategy and calculate exact share splits and pnl`() {
        val ipo = sampleIpo(gmp = 50.0, priceMax = 200.0, lotSize = 75)
        val customPlan = CustomIpoStrategyPlan(
            ipoId = ipo.id,
            ipoName = ipo.name,
            board = IpoBoard.MAINBOARD,
            stance = ListingStance.PARTIAL_BOOK_AND_TRAIL,
            entryPrice = 200.0,
            lotSize = 75,
            allottedLots = 2, // 150 shares
            target1Price = 260.0, // +₹60/sh => +₹9,000
            target2Price = 300.0, // +₹100/sh => +₹15,000
            stopLossPrice = 190.0, // -₹10/sh => -₹1,500
            bookAtOpenPercent = 40, // 60 shares book, 90 trail
            trailingStopPercent = 5.0,
            notes = "Sell 60 shares at 10 AM open"
        )

        val resolved = ListingStrategyEngine.resolveForLiveIpo(ipo, savedPlan = customPlan)

        assertTrue(resolved.isUserCustomized)
        assertEquals(150, resolved.totalShares)
        assertEquals(60, resolved.sharesToBookAtOpen)
        assertEquals(90, resolved.sharesToTrail)
        assertEquals(9000.0, resolved.profitAtTarget1, 0.01)
        assertEquals(15000.0, resolved.profitAtTarget2, 0.01)
        assertEquals(-1500.0, resolved.pnlAtStopLoss, 0.01)
        assertEquals(30.0, resolved.target1GainPercent, 0.01)
        assertEquals(50.0, resolved.target2GainPercent, 0.01)
    }

    @Test
    fun `sme ipo defaults to 100 percent full lot exit rule`() {
        val smeIpo = sampleIpo(gmp = 60.0, priceMax = 120.0, lotSize = 1000, board = IpoBoard.SME)
        val resolved = ListingStrategyEngine.resolveForLiveIpo(smeIpo, savedPlan = null)

        assertEquals(100, resolved.plan.bookAtOpenPercent)
        assertEquals(1000, resolved.sharesToBookAtOpen)
        assertEquals(0, resolved.sharesToTrail)
    }
}
