package com.workbuddy.ledger.core.database

import androidx.room.Entity
import kotlinx.serialization.Serializable
import androidx.room.Index
import androidx.room.PrimaryKey
import com.workbuddy.ledger.domain.model.AssetCostMode
import com.workbuddy.ledger.domain.model.PhysicalAssetStatus
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import com.workbuddy.ledger.domain.model.StoredValueEntryType
import com.workbuddy.ledger.domain.model.VirtualAssetType

@Serializable
@Entity(
    tableName = "physical_assets",
    indices = [Index(value = ["purchaseTransactionId"], unique = true), Index(value = ["status"]), Index(value = ["wishlistId"])],
)
data class PhysicalAssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val priceCents: Long,
    val category: String,
    val purchasedDay: Long,
    val warrantyDay: Long?,
    val costMode: AssetCostMode,
    val usageUnit: String,
    val usedQuantity: Double,
    val totalQuantity: Double?,
    val targetCostCents: Long?,
    val targetDay: Long?,
    val status: PhysicalAssetStatus = PhysicalAssetStatus.ACTIVE,
    val soldPriceCents: Long? = null,
    val soldDay: Long? = null,
    val note: String,
    val purchaseTransactionId: String?,
    val wishlistId: String? = null,
)

@Serializable
@Entity(tableName = "asset_usages", indices = [Index(value = ["assetId", "usedDay"])])
data class AssetUsageEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val quantity: Double,
    val usedDay: Long,
    val note: String,
)

@Serializable
@Entity(tableName = "virtual_assets", indices = [Index(value = ["type", "active"])])
data class VirtualAssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: VirtualAssetType,
    val category: String,
    val amountCents: Long,
    val balanceCents: Long,
    val frequency: RecurrenceFrequency?,
    val nextRenewalDay: Long?,
    val renewalRuleId: String?,
    val active: Boolean = true,
    val note: String,
    val createdDay: Long,
)

@Serializable
@Entity(
    tableName = "stored_value_entries",
    indices = [Index(value = ["assetId", "occurredDay"]), Index(value = ["transactionId"], unique = true)],
)
data class StoredValueEntryEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val type: StoredValueEntryType,
    val amountCents: Long,
    val occurredDay: Long,
    val note: String,
    val transactionId: String?,
)

@Serializable
@Entity(tableName = "wishlist_items")
data class WishlistItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetPriceCents: Long,
    val category: String,
    val note: String,
    val createdDay: Long,
    val purchased: Boolean = false,
    val purchasedDay: Long? = null,
    val purchaseTransactionId: String? = null,
    val physicalAssetId: String? = null,
)
