package com.workbuddy.ledger.domain.usecase

import com.workbuddy.ledger.domain.model.AssetCostMode
import com.workbuddy.ledger.domain.model.PhysicalAsset
import com.workbuddy.ledger.domain.model.PhysicalAssetStatus
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetCostCalculatorTest {
    @Test fun calculatesDailyAndUsageCosts() {
        val asset = asset(costMode = AssetCostMode.BY_DAY)
        assertEquals(10, AssetCostCalculator.holdingDays(asset, LocalDate.of(2026, 1, 10)))
        assertEquals(10000, AssetCostCalculator.dailyCostCents(asset, LocalDate.of(2026, 1, 10)))
        val usageAsset = asset(costMode = AssetCostMode.BY_USAGE).copy(usedQuantity = 4.0, totalQuantity = 10.0)
        assertEquals(25000L, AssetCostCalculator.usageCostCents(usageAsset))
        assertEquals(6.0, AssetCostCalculator.remainingQuantity(usageAsset)!!, 0.0)
    }

    @Test fun evaluatesCostTargetAndEstimatedDate() {
        val asset = asset(costMode = AssetCostMode.BY_DAY).copy(targetCostCents = 10000)
        assertTrue(AssetCostCalculator.targetReached(asset.copy(priceCents = 10000)))
        assertFalse(AssetCostCalculator.targetReached(asset.copy(targetCostCents = 1)))
        assertEquals(LocalDate.of(2026, 1, 10), AssetCostCalculator.estimatedTargetDate(asset))
    }

    private fun asset(costMode: AssetCostMode) = PhysicalAsset(
        id = "asset", name = "相机", priceCents = 100000, category = "数码",
        purchasedOn = LocalDate.of(2026, 1, 1), warrantyOn = null, costMode = costMode,
        usageUnit = "次", usedQuantity = 0.0, totalQuantity = null, targetCostCents = null,
        targetOn = null, status = PhysicalAssetStatus.ACTIVE, soldPriceCents = null, soldOn = null,
        note = "", purchaseTransactionId = "transaction", wishlistId = null,
    )
}
