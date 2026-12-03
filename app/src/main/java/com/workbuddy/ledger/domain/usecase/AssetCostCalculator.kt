package com.workbuddy.ledger.domain.usecase

import com.workbuddy.ledger.domain.model.AssetCostMode
import com.workbuddy.ledger.domain.model.PhysicalAsset
import com.workbuddy.ledger.domain.model.PhysicalAssetStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object AssetCostCalculator {
    fun holdingDays(asset: PhysicalAsset, today: LocalDate = LocalDate.now()): Long {
        val end = when (asset.status) {
            PhysicalAssetStatus.SOLD -> asset.soldOn ?: today
            else -> today
        }
        return (ChronoUnit.DAYS.between(asset.purchasedOn, end) + 1).coerceAtLeast(1)
    }

    fun dailyCostCents(asset: PhysicalAsset, today: LocalDate = LocalDate.now()): Long =
        asset.priceCents / holdingDays(asset, today)

    fun usageCostCents(asset: PhysicalAsset): Long? {
        if (asset.usedQuantity <= 0.0) return null
        return BigDecimal.valueOf(asset.priceCents)
            .divide(BigDecimal.valueOf(asset.usedQuantity), 0, RoundingMode.HALF_UP)
            .toLong()
    }

    fun currentCostCents(asset: PhysicalAsset): Long? = when (asset.costMode) {
        AssetCostMode.BY_DAY -> dailyCostCents(asset)
        AssetCostMode.BY_USAGE -> usageCostCents(asset)
    }

    fun remainingQuantity(asset: PhysicalAsset): Double? = asset.totalQuantity?.let {
        (it - asset.usedQuantity).coerceAtLeast(0.0)
    }

    fun targetReached(asset: PhysicalAsset): Boolean {
        val target = asset.targetCostCents ?: return false
        val current = currentCostCents(asset) ?: return false
        return current <= target
    }

    fun estimatedTargetDate(asset: PhysicalAsset): LocalDate? {
        val target = asset.targetCostCents ?: return null
        if (target <= 0 || asset.costMode != AssetCostMode.BY_DAY) return null
        val days = (asset.priceCents + target - 1) / target
        return asset.purchasedOn.plusDays((days - 1).coerceAtLeast(0))
    }
}
