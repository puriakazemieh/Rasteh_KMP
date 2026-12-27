package com.kazemieh.domain

import com.kazemieh.domain.basket.BasketDemandItem
import com.kazemieh.domain.basket.BasketOptimizationResult
import com.kazemieh.domain.basket.BasketPlanOption
import com.kazemieh.domain.indoor.OfflineBuildingPack
import com.kazemieh.domain.insights.PriceCompetitivenessReport
import com.kazemieh.domain.logistics.DeliveryQuote
import com.kazemieh.domain.safety.SafeDealIntent
import com.kazemieh.domain.scorecard.PublicTrustCard
import com.kazemieh.domain.substitution.SubstitutionProposal
import com.kazemieh.domain.surplus.SurplusLocalBag
import com.kazemieh.domain.wholesale.ProformaInvoice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BenchmarkModelsContractTest {
    @Test
    fun moneyModelsDefaultToExactLongIrrAndSafeDefaults() {
        val safeDeal = SafeDealIntent()
        assertEquals("IRR", safeDeal.currency)
        assertEquals(0L, safeDeal.amountMinorUnits)
        assertEquals("UNCONFIGURED", safeDeal.partnerCode)

        val quote = DeliveryQuote()
        assertEquals("SHOP_PICKUP", quote.mode)
        assertEquals(0L, quote.deliveryFeeMinorUnits)
        assertEquals("IRR", quote.currency)

        val opt = BasketOptimizationResult(
            bestSingleShop = BasketPlanOption(listOf(1L), 1_600_000L, "IRR", true),
        )
        assertEquals(1_600_000L, opt.bestSingleShop?.totalMinorUnits)
        assertTrue(opt.bestSingleShop?.coveredAllItems == true)

        val subst = SubstitutionProposal(originalPriceMinorUnits = 1_000_000L, proposedPriceMinorUnits = 1_200_000L, priceDeltaMinorUnits = 200_000L)
        assertEquals("PENDING", subst.status)
        assertEquals(200_000L, subst.priceDeltaMinorUnits)

        val bag = SurplusLocalBag(originalValueMinorUnits = 1_000_000L, bagPriceMinorUnits = 600_000L)
        assertEquals(0, bag.quantityRemaining)

        val pf = ProformaInvoice(subtotalMinorUnits = 9_000_000L, taxMinorUnits = 900_000L, totalMinorUnits = 9_900_000L)
        assertEquals("ISSUED", pf.status)
        assertEquals(9_900_000L, pf.totalMinorUnits)

        val card = PublicTrustCard()
        assertEquals("STANDARD", card.tier)
        assertTrue(card.activeBadges.isEmpty())

        val pack = OfflineBuildingPack()
        assertEquals(1, pack.packVersion)
        assertEquals("[]", pack.entrancesJson)

        val rep = PriceCompetitivenessReport()
        assertEquals("AT_MEDIAN", rep.position)
        assertFalse(BasketDemandItem("sku-1", 1).productKey.isBlank())
    }
}
