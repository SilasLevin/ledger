package com.workbuddy.ledger.domain.model

import java.time.LocalDate

enum class AssetCostMode { BY_DAY, BY_USAGE }
enum class PhysicalAssetStatus { ACTIVE, SOLD, RETIRED }
enum class VirtualAssetType { SUBSCRIPTION, STORED_VALUE }
enum class StoredValueEntryType { TOPUP, CONSUMPTION }

data class PhysicalAssetInput(
    val name: String,
    val price: String,
    val category: String,
    val purchasedOn: LocalDate,
    val warrantyOn: LocalDate?,
    val costMode: AssetCostMode,
    val usageUnit: String,
    val totalQuantity: String,
    val targetCost: String,
    val targetOn: LocalDate?,
    val accountId: String,
    val ledgerCategoryId: String,
    val note: String,
)

data class PhysicalAsset(
    val id: String,
    val name: String,
    val priceCents: Long,
    val category: String,
    val purchasedOn: LocalDate,
    val warrantyOn: LocalDate?,
    val costMode: AssetCostMode,
    val usageUnit: String,
    val usedQuantity: Double,
    val totalQuantity: Double?,
    val targetCostCents: Long?,
    val targetOn: LocalDate?,
    val status: PhysicalAssetStatus,
    val soldPriceCents: Long?,
    val soldOn: LocalDate?,
    val note: String,
    val purchaseTransactionId: String?,
    val wishlistId: String?,
)

data class AssetUsage(
    val id: String,
    val assetId: String,
    val quantity: Double,
    val usedOn: LocalDate,
    val note: String,
)

data class VirtualAsset(
    val id: String,
    val name: String,
    val type: VirtualAssetType,
    val category: String,
    val amountCents: Long,
    val balanceCents: Long,
    val frequency: RecurrenceFrequency?,
    val nextRenewalOn: LocalDate?,
    val renewalRuleId: String?,
    val active: Boolean,
    val note: String,
    val createdOn: LocalDate,
)

data class StoredValueEntry(
    val id: String,
    val assetId: String,
    val type: StoredValueEntryType,
    val amountCents: Long,
    val occurredOn: LocalDate,
    val note: String,
    val transactionId: String?,
)

data class WishlistItem(
    val id: String,
    val name: String,
    val targetPriceCents: Long,
    val category: String,
    val note: String,
    val createdOn: LocalDate,
    val purchased: Boolean,
    val purchasedOn: LocalDate?,
    val purchaseTransactionId: String?,
    val physicalAssetId: String?,
)
