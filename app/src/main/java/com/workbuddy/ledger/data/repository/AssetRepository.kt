package com.workbuddy.ledger.data.repository

import androidx.room.withTransaction
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.core.database.AssetUsageEntity
import com.workbuddy.ledger.core.database.LedgerDatabase
import com.workbuddy.ledger.core.database.PhysicalAssetDao
import com.workbuddy.ledger.core.database.PhysicalAssetEntity
import com.workbuddy.ledger.core.database.StoredValueEntryEntity
import com.workbuddy.ledger.core.database.VirtualAssetDao
import com.workbuddy.ledger.core.database.VirtualAssetEntity
import com.workbuddy.ledger.core.database.WishlistDao
import com.workbuddy.ledger.core.database.WishlistItemEntity
import com.workbuddy.ledger.domain.model.AssetCostMode
import com.workbuddy.ledger.domain.model.AssetUsage
import com.workbuddy.ledger.domain.model.PhysicalAsset
import com.workbuddy.ledger.domain.model.PhysicalAssetInput
import com.workbuddy.ledger.domain.model.PhysicalAssetStatus
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import com.workbuddy.ledger.domain.model.RuleKind
import com.workbuddy.ledger.domain.model.StoredValueEntry
import com.workbuddy.ledger.domain.model.StoredValueEntryType
import com.workbuddy.ledger.domain.model.TransactionDraft
import com.workbuddy.ledger.domain.model.TransactionSource
import com.workbuddy.ledger.domain.model.TransactionType
import com.workbuddy.ledger.domain.model.VirtualAsset
import com.workbuddy.ledger.domain.model.VirtualAssetType
import com.workbuddy.ledger.domain.model.WishlistItem
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class AssetRepository @Inject constructor(
    private val database: LedgerDatabase,
    private val physicalAssetDao: PhysicalAssetDao,
    private val virtualAssetDao: VirtualAssetDao,
    private val wishlistDao: WishlistDao,
    private val ledgerRepository: LedgerRepository,
    private val planningRepository: PlanningRepository,
) {
    val physicalAssets: Flow<List<PhysicalAsset>> = physicalAssetDao.observeAll()
        .map { rows -> rows.map(PhysicalAssetEntity::toModel) }
    val virtualAssets: Flow<List<VirtualAsset>> = virtualAssetDao.observeAll()
        .map { rows -> rows.map(VirtualAssetEntity::toModel) }
    val wishlist: Flow<List<WishlistItem>> = wishlistDao.observeAll()
        .map { rows -> rows.map(WishlistItemEntity::toModel) }

    fun observeUsages(assetId: String): Flow<List<AssetUsage>> = physicalAssetDao.observeUsages(assetId)
        .map { rows -> rows.map { AssetUsage(it.id, it.assetId, it.quantity, LocalDate.ofEpochDay(it.usedDay), it.note) } }

    fun observeStoredValueEntries(assetId: String): Flow<List<StoredValueEntry>> =
        virtualAssetDao.observeEntries(assetId).map { rows -> rows.map(StoredValueEntryEntity::toModel) }

    suspend fun createPhysicalAsset(input: PhysicalAssetInput): PhysicalAsset = database.withTransaction {
        val id = UUID.randomUUID().toString()
        val transactionId = ledgerRepository.createTransaction(
            input.purchaseDraft(),
            TransactionSource.PHYSICAL_ASSET,
            id,
            "asset-purchase:$id",
        )
        val entity = input.toEntity(id, transactionId)
        physicalAssetDao.insert(entity)
        entity.toModel()
    }

    suspend fun updatePhysicalAsset(id: String, input: PhysicalAssetInput) = database.withTransaction {
        val current = physicalAssetDao.get(id) ?: error("资产不存在")
        current.purchaseTransactionId?.let { ledgerRepository.updateTransaction(it, input.purchaseDraft()) }
        val updated = input.toEntity(id, current.purchaseTransactionId).copy(
            usedQuantity = current.usedQuantity,
            status = current.status,
            soldPriceCents = current.soldPriceCents,
            soldDay = current.soldDay,
            wishlistId = current.wishlistId,
        )
        physicalAssetDao.update(updated)
    }

    suspend fun addUsage(assetId: String, quantity: Double, usedOn: LocalDate, note: String) = database.withTransaction {
        require(quantity > 0) { "使用量必须大于零" }
        val asset = physicalAssetDao.get(assetId) ?: error("资产不存在")
        val newQuantity = asset.usedQuantity + quantity
        require(asset.totalQuantity == null || newQuantity <= asset.totalQuantity) { "使用量不能超过总量" }
        physicalAssetDao.insertUsage(
            AssetUsageEntity(UUID.randomUUID().toString(), assetId, quantity, usedOn.toEpochDay(), note.trim()),
        )
        physicalAssetDao.update(asset.copy(usedQuantity = newQuantity))
    }

    suspend fun markSold(assetId: String, soldOn: LocalDate, soldPrice: String) = database.withTransaction {
        val asset = physicalAssetDao.get(assetId) ?: error("资产不存在")
        val price = soldPrice.takeIf { it.isNotBlank() }?.let { Money.parse(it) }
        physicalAssetDao.update(
            asset.copy(status = PhysicalAssetStatus.SOLD, soldDay = soldOn.toEpochDay(), soldPriceCents = price),
        )
    }

    suspend fun markRetired(assetId: String) = database.withTransaction {
        val asset = physicalAssetDao.get(assetId) ?: error("资产不存在")
        physicalAssetDao.update(asset.copy(status = PhysicalAssetStatus.RETIRED))
    }

    suspend fun deletePhysicalAsset(assetId: String) = database.withTransaction {
        val asset = physicalAssetDao.get(assetId) ?: return@withTransaction
        if (asset.wishlistId == null) {
            asset.purchaseTransactionId?.let { ledgerRepository.deleteTransaction(it) }
        }
        physicalAssetDao.deleteUsages(assetId)
        physicalAssetDao.delete(assetId)
    }

    suspend fun createStoredValue(name: String, category: String, note: String): VirtualAsset {
        require(name.isNotBlank()) { "请输入名称" }
        val entity = VirtualAssetEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            type = VirtualAssetType.STORED_VALUE,
            category = category.trim(),
            amountCents = 0,
            balanceCents = 0,
            frequency = null,
            nextRenewalDay = null,
            renewalRuleId = null,
            note = note.trim(),
            createdDay = LocalDate.now().toEpochDay(),
        )
        virtualAssetDao.insert(entity)
        return entity.toModel()
    }

    suspend fun createSubscription(
        name: String,
        amount: String,
        category: String,
        firstPaymentOn: LocalDate,
        frequency: RecurrenceFrequency,
        accountId: String,
        ledgerCategoryId: String,
        note: String,
    ): VirtualAsset = database.withTransaction {
        require(name.isNotBlank()) { "请输入订阅名称" }
        require(frequency != RecurrenceFrequency.DAILY) { "订阅支持每周、每月或每年" }
        val id = UUID.randomUUID().toString()
        val amountCents = Money.parsePositive(amount)
        val transactionId = ledgerRepository.createTransaction(
            TransactionDraft(
                type = TransactionType.EXPENSE,
                amount = amount,
                accountId = accountId,
                categoryId = ledgerCategoryId,
                occurredOn = firstPaymentOn,
                note = note.ifBlank { "订阅首期：${name.trim()}" },
            ),
            TransactionSource.SUBSCRIPTION,
            id,
            "subscription-start:$id",
        )
        val nextRenewal = advanceSubscription(firstPaymentOn, frequency)
        val rule = planningRepository.createRule(
            title = name.trim(),
            kind = RuleKind.SUBSCRIPTION,
            type = TransactionType.EXPENSE,
            amount = amount,
            accountId = accountId,
            categoryId = ledgerCategoryId,
            frequency = frequency,
            interval = 1,
            startOn = nextRenewal,
            endOn = null,
            notify = true,
            note = note.ifBlank { "订阅续费：${name.trim()}" },
            sourceType = TransactionSource.SUBSCRIPTION.name,
            sourceId = id,
            anchorOn = firstPaymentOn,
        )
        val entity = VirtualAssetEntity(
            id = id,
            name = name.trim(),
            type = VirtualAssetType.SUBSCRIPTION,
            category = category.trim(),
            amountCents = amountCents,
            balanceCents = 0,
            frequency = frequency,
            nextRenewalDay = nextRenewal.toEpochDay(),
            renewalRuleId = rule.id,
            note = note.trim(),
            createdDay = firstPaymentOn.toEpochDay(),
        )
        virtualAssetDao.insert(entity)
        entity.toModel()
    }

    suspend fun setSubscriptionActive(assetId: String, active: Boolean) = database.withTransaction {
        val asset = virtualAssetDao.get(assetId) ?: error("订阅不存在")
        require(asset.type == VirtualAssetType.SUBSCRIPTION) { "该操作仅适用于订阅" }
        asset.renewalRuleId?.let { planningRepository.setRuleEnabled(it, active) }
        virtualAssetDao.update(asset.copy(active = active))
    }

    suspend fun topUpStoredValue(
        assetId: String,
        amount: String,
        accountId: String,
        categoryId: String,
        occurredOn: LocalDate,
        note: String,
    ) = database.withTransaction {
        val asset = virtualAssetDao.get(assetId) ?: error("储值账户不存在")
        require(asset.type == VirtualAssetType.STORED_VALUE) { "该操作仅适用于储值" }
        val amountCents = Money.parsePositive(amount)
        val entryId = UUID.randomUUID().toString()
        val transactionId = ledgerRepository.createTransaction(
            TransactionDraft(TransactionType.EXPENSE, amount, accountId, categoryId = categoryId, occurredOn = occurredOn, note = note.ifBlank { "充值：${asset.name}" }),
            TransactionSource.STORED_VALUE,
            entryId,
            "stored-value-topup:$entryId",
        )
        virtualAssetDao.insertEntry(
            StoredValueEntryEntity(entryId, assetId, StoredValueEntryType.TOPUP, amountCents, occurredOn.toEpochDay(), note.trim(), transactionId),
        )
        virtualAssetDao.update(asset.copy(balanceCents = Math.addExact(asset.balanceCents, amountCents)))
    }

    suspend fun consumeStoredValue(assetId: String, amount: String, occurredOn: LocalDate, note: String) =
        database.withTransaction {
            val asset = virtualAssetDao.get(assetId) ?: error("储值账户不存在")
            require(asset.type == VirtualAssetType.STORED_VALUE) { "该操作仅适用于储值" }
            val amountCents = Money.parsePositive(amount)
            require(amountCents <= asset.balanceCents) { "消费金额不能超过储值余额" }
            virtualAssetDao.insertEntry(
                StoredValueEntryEntity(
                    UUID.randomUUID().toString(), assetId, StoredValueEntryType.CONSUMPTION,
                    amountCents, occurredOn.toEpochDay(), note.trim(), null,
                ),
            )
            virtualAssetDao.update(asset.copy(balanceCents = asset.balanceCents - amountCents))
        }

    suspend fun deleteVirtualAsset(assetId: String) = database.withTransaction {
        val asset = virtualAssetDao.get(assetId) ?: return@withTransaction
        asset.renewalRuleId?.let { planningRepository.deleteRule(it) }
        virtualAssetDao.deleteEntries(assetId)
        virtualAssetDao.delete(assetId)
    }

    suspend fun createWishlist(name: String, targetPrice: String, category: String, note: String): WishlistItem {
        require(name.isNotBlank()) { "请输入愿望名称" }
        val entity = WishlistItemEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            targetPriceCents = Money.parsePositive(targetPrice),
            category = category.trim(),
            note = note.trim(),
            createdDay = LocalDate.now().toEpochDay(),
        )
        wishlistDao.insert(entity)
        return entity.toModel()
    }

    suspend fun updateWishlist(id: String, name: String, targetPrice: String, category: String, note: String) {
        val current = wishlistDao.get(id) ?: error("愿望不存在")
        require(!current.purchased) { "已购买的愿望不能修改目标信息" }
        wishlistDao.update(
            current.copy(
                name = name.trim(), targetPriceCents = Money.parsePositive(targetPrice),
                category = category.trim(), note = note.trim(),
            ),
        )
    }

    suspend fun purchaseWishlist(
        id: String,
        accountId: String,
        categoryId: String,
        purchasedOn: LocalDate,
        convertToAsset: Boolean,
    ) = database.withTransaction {
        val item = wishlistDao.get(id) ?: error("愿望不存在")
        require(!item.purchased) { "该愿望已经购买" }
        val transactionId = ledgerRepository.createTransaction(
            TransactionDraft(
                TransactionType.EXPENSE,
                Money.toInput(item.targetPriceCents),
                accountId,
                categoryId = categoryId,
                occurredOn = purchasedOn,
                note = "实现愿望：${item.name}",
            ),
            TransactionSource.WISHLIST,
            id,
            "wishlist-purchase:$id",
        )
        var assetId: String? = null
        if (convertToAsset) {
            assetId = UUID.randomUUID().toString()
            physicalAssetDao.insert(
                PhysicalAssetEntity(
                    id = assetId,
                    name = item.name,
                    priceCents = item.targetPriceCents,
                    category = item.category,
                    purchasedDay = purchasedOn.toEpochDay(),
                    warrantyDay = null,
                    costMode = AssetCostMode.BY_DAY,
                    usageUnit = "次",
                    usedQuantity = 0.0,
                    totalQuantity = null,
                    targetCostCents = null,
                    targetDay = null,
                    note = item.note,
                    purchaseTransactionId = transactionId,
                    wishlistId = id,
                ),
            )
        }
        wishlistDao.update(
            item.copy(
                purchased = true,
                purchasedDay = purchasedOn.toEpochDay(),
                purchaseTransactionId = transactionId,
                physicalAssetId = assetId,
            ),
        )
    }

    suspend fun deleteWishlist(id: String) {
        val item = wishlistDao.get(id) ?: return
        require(item.physicalAssetId == null) { "已转为实物资产的愿望不能删除，可保留作购买记录" }
        wishlistDao.delete(id)
    }
}

private fun PhysicalAssetInput.purchaseDraft() = TransactionDraft(
    type = TransactionType.EXPENSE,
    amount = price,
    accountId = accountId,
    categoryId = ledgerCategoryId,
    occurredOn = purchasedOn,
    note = note.ifBlank { "购买资产：${name.trim()}" },
)

private fun PhysicalAssetInput.toEntity(id: String, transactionId: String?): PhysicalAssetEntity {
    require(name.isNotBlank()) { "请输入资产名称" }
    require(targetOn == null || targetOn >= purchasedOn) { "目标日期不能早于购入日期" }
    val total = totalQuantity.takeIf { it.isNotBlank() }?.toDoubleOrNull()
    require(totalQuantity.isBlank() || (total != null && total > 0)) { "总量必须是大于零的数字" }
    return PhysicalAssetEntity(
        id = id,
        name = name.trim(),
        priceCents = Money.parsePositive(price),
        category = category.trim(),
        purchasedDay = purchasedOn.toEpochDay(),
        warrantyDay = warrantyOn?.toEpochDay(),
        costMode = costMode,
        usageUnit = usageUnit.ifBlank { "次" },
        usedQuantity = 0.0,
        totalQuantity = total,
        targetCostCents = targetCost.takeIf { it.isNotBlank() }?.let { Money.parsePositive(it) },
        targetDay = targetOn?.toEpochDay(),
        note = note.trim(),
        purchaseTransactionId = transactionId,
    )
}

private fun advanceSubscription(date: LocalDate, frequency: RecurrenceFrequency): LocalDate = when (frequency) {
    RecurrenceFrequency.WEEKLY -> date.plusWeeks(1)
    RecurrenceFrequency.MONTHLY -> YearMonth.from(date).plusMonths(1)
        .atDay(minOf(date.dayOfMonth, YearMonth.from(date).plusMonths(1).lengthOfMonth()))
    RecurrenceFrequency.YEARLY -> YearMonth.of(date.year + 1, date.monthValue)
        .atDay(minOf(date.dayOfMonth, YearMonth.of(date.year + 1, date.monthValue).lengthOfMonth()))
    RecurrenceFrequency.DAILY -> date.plusDays(1)
}

fun PhysicalAssetEntity.toModel() = PhysicalAsset(
    id, name, priceCents, category, LocalDate.ofEpochDay(purchasedDay), warrantyDay?.let(LocalDate::ofEpochDay),
    costMode, usageUnit, usedQuantity, totalQuantity, targetCostCents, targetDay?.let(LocalDate::ofEpochDay),
    status, soldPriceCents, soldDay?.let(LocalDate::ofEpochDay), note, purchaseTransactionId, wishlistId,
)

fun VirtualAssetEntity.toModel() = VirtualAsset(
    id, name, type, category, amountCents, balanceCents, frequency, nextRenewalDay?.let(LocalDate::ofEpochDay),
    renewalRuleId, active, note, LocalDate.ofEpochDay(createdDay),
)

fun StoredValueEntryEntity.toModel() = StoredValueEntry(
    id, assetId, type, amountCents, LocalDate.ofEpochDay(occurredDay), note, transactionId,
)

fun WishlistItemEntity.toModel() = WishlistItem(
    id, name, targetPriceCents, category, note, LocalDate.ofEpochDay(createdDay), purchased,
    purchasedDay?.let(LocalDate::ofEpochDay), purchaseTransactionId, physicalAssetId,
)
