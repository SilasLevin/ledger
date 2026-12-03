package com.workbuddy.ledger.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        RecurringRuleEntity::class,
        RecurringExecutionEntity::class,
        PhysicalAssetEntity::class,
        AssetUsageEntity::class,
        VirtualAssetEntity::class,
        StoredValueEntryEntity::class,
        WishlistItemEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class LedgerDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun recurringDao(): RecurringDao
    abstract fun physicalAssetDao(): PhysicalAssetDao
    abstract fun virtualAssetDao(): VirtualAssetDao
    abstract fun wishlistDao(): WishlistDao
    abstract fun backupDao(): BackupDao
}
