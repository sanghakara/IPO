package com.example

import com.example.domain.IpoProfitCalculator
import com.example.model.IpoBoard
import com.example.model.ProfitCalculationInput
import com.example.model.SubscriptionTier
import com.example.ui.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IpoProfitCalculatorTest {

    @Test
    fun `retail oversubscribed lottery allots 1 lot per winning PAN`() {
        val input = ProfitCalculationInput(
            board = IpoBoard.MAINBOARD,
            tier = SubscriptionTier.RETAIL,
            issuePrice = 250.0,
            gmp = 50.0,
            lotSize = 60, // 1 lot = ₹15,000
            lotsApplied = 3, // ₹45,000 applied
            panApplications = 2,
            categorySubscription = 10.0,
            applyStcgTax = false
        )
        val result = IpoProfitCalculator.calculate(input)

        assertEquals(300.0, result.estimatedListingPrice, 0.01)
        assertEquals(20.0, result.listingGainPercent, 0.01)
        assertEquals(1, result.allottedLotsPerWinningPan)
        assertEquals(60, result.allottedSharesPerWinningPan)
        assertEquals(3000.0, result.netProfitPerWinningPan, 0.01)
        assertEquals(0.10, result.singlePanAllotmentProbability, 0.0001)
        // 1 - (1 - 0.1)^2 = 0.19
        assertEquals(0.19, result.atLeastOneLotProbability, 0.0001)
        // EV across 2 PANs = 2 * 0.10 * 3000 = 600
        assertEquals(600.0, result.expectedNetProfitAllPans, 0.01)
        assertNull(result.tierConstraintWarning)
    }

    @Test
    fun `sHNI and bHNI compute SEBI minimum lot thresholds accurately`() {
        // 1 lot = 250 * 60 = ₹15,000
        // sHNI > ₹2,00,000 => ceil(200001 / 15000) = 14 lots (₹2,10,000)
        val sHniMin = IpoProfitCalculator.computeMinLotsForTier(SubscriptionTier.SHNI, 250.0, 60)
        assertEquals(14, sHniMin)

        // bHNI > ₹10,00,000 => ceil(1000001 / 15000) = 67 lots (₹10,05,000)
        val bHniMin = IpoProfitCalculator.computeMinLotsForTier(SubscriptionTier.BHNI, 250.0, 60)
        assertEquals(67, bHniMin)

        // Retail cap = ₹2,00,000 => floor(200000 / 15000) = 13 lots
        val retailMax = IpoProfitCalculator.computeMaxLotsForTier(SubscriptionTier.RETAIL, 250.0, 60)
        assertEquals(13, retailMax)
    }

    @Test
    fun `employee discount lowers effective issue price and boosts net profit after STCG tax`() {
        val input = ProfitCalculationInput(
            board = IpoBoard.MAINBOARD,
            tier = SubscriptionTier.EMPLOYEE,
            issuePrice = 500.0,
            gmp = 100.0,
            lotSize = 30,
            lotsApplied = 1,
            panApplications = 1,
            categorySubscription = 0.8, // undersubscribed -> 100% allotment
            employeeDiscountPerShare = 20.0,
            applyStcgTax = true,
            stcgTaxRatePercent = 20.0,
            brokerageCharges = 40.0
        )
        val result = IpoProfitCalculator.calculate(input)

        assertEquals(480.0, result.effectiveIssuePrice, 0.01)
        assertEquals(600.0, result.estimatedListingPrice, 0.01)
        // Gross = (600 - 480) * 30 = 3600
        assertEquals(3600.0, result.grossProfitPerWinningPan, 0.01)
        // Tax = 20% of 3600 = 720
        assertEquals(720.0, result.taxAmountPerWinningPan, 0.01)
        // Net = 3600 - 720 - 40 = 2840
        assertEquals(2840.0, result.netProfitPerWinningPan, 0.01)
        assertEquals(1.0, result.singlePanAllotmentProbability, 0.0001)
    }

    @Test
    fun `retail exceeding 2L cap triggers tier constraint warning`() {
        val input = ProfitCalculationInput(
            board = IpoBoard.MAINBOARD,
            tier = SubscriptionTier.RETAIL,
            issuePrice = 250.0,
            gmp = 40.0,
            lotSize = 60,
            lotsApplied = 15 // ₹2,25,000 > ₹2,00,000
        )
        val result = IpoProfitCalculator.calculate(input)
        assertNotNull(result.tierConstraintWarning)
        assertTrue(result.tierConstraintWarning!!.contains("Retail"))
    }

    @Test
    fun `indian currency formatter formats lakhs and crores cleanly`() {
        assertEquals("₹2,10,000", Formatters.formatInr(210_000.0))
        assertEquals("+₹15,600", Formatters.formatInr(15_600.0, showSign = true))
        assertEquals("-₹4,200", Formatters.formatInr(-4_200.0, showSign = true))
        assertEquals("₹2.10L", Formatters.formatInrCompact(210_000.0))
    }
}
