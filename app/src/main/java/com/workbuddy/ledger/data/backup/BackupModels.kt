package com.workbuddy.ledger.data.backup

import com.workbuddy.ledger.core.database.AccountEntity
import com.workbuddy.ledger.core.database.AssetUsageEntity
import com.workbuddy.ledger.core.database.BudgetEntity
import com.workbuddy.ledger.core.database.CategoryEntity
import com.workbuddy.ledger.core.database.PhysicalAssetEntity
import com.workbuddy.ledger.core.database.RecurringExecutionEntity
import com.workbuddy.ledger.core.database.RecurringRuleEntity
import com.workbuddy.ledger.core.database.StoredValueEntryEntity
import com.workbuddy.ledger.core.database.TransactionEntity
import com.workbuddy.ledger.core.database.VirtualAssetEntity
import com.workbuddy.ledger.core.database.WishlistItemEntity
import kotlinx.serialization.Serializable

const val BACKUP_FORMAT_VERSION = 1

@Serializable
data class BackupManifest(
    val formatVersion: Int = BACKUP_FORMAT_VERSION,
    val databaseVersion: Int = 1,
    val appVersion: String,
    val createdAt: Long,
    val dataSha256: String = "",
)

@Serializable
data class BackupData(
    val onboarded: Boolean,
    val themeMode: String,
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val recurringRules: List<RecurringRuleEntity> = emptyList(),
    val recurringExecutions: List<RecurringExecutionEntity> = emptyList(),
    val physicalAssets: List<PhysicalAssetEntity> = emptyList(),
    val assetUsages: List<AssetUsageEntity> = emptyList(),
    val virtualAssets: List<VirtualAssetEntity> = emptyList(),
    val storedValueEntries: List<StoredValueEntryEntity> = emptyList(),
    val wishlistItems: List<WishlistItemEntity> = emptyList(),
) {
    val totalRecords: Int get() = accounts.size + categories.size + transactions.size + budgets.size +
        recurringRules.size + recurringExecutions.size + physicalAssets.size + assetUsages.size +
        virtualAssets.size + storedValueEntries.size + wishlistItems.size
}

data class BackupPreview(val manifest: BackupManifest, val data: BackupData) {
    val totalRecords: Int get() = data.totalRecords
}
