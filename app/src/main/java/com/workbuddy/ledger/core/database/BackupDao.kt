package com.workbuddy.ledger.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface BackupDao {
    @Query("SELECT * FROM accounts") suspend fun accounts(): List<AccountEntity>
    @Query("SELECT * FROM categories") suspend fun categories(): List<CategoryEntity>
    @Query("SELECT * FROM transactions") suspend fun transactions(): List<TransactionEntity>
    @Query("SELECT * FROM budgets") suspend fun budgets(): List<BudgetEntity>
    @Query("SELECT * FROM recurring_rules") suspend fun recurringRules(): List<RecurringRuleEntity>
    @Query("SELECT * FROM recurring_executions") suspend fun recurringExecutions(): List<RecurringExecutionEntity>
    @Query("SELECT * FROM physical_assets") suspend fun physicalAssets(): List<PhysicalAssetEntity>
    @Query("SELECT * FROM asset_usages") suspend fun assetUsages(): List<AssetUsageEntity>
    @Query("SELECT * FROM virtual_assets") suspend fun virtualAssets(): List<VirtualAssetEntity>
    @Query("SELECT * FROM stored_value_entries") suspend fun storedValueEntries(): List<StoredValueEntryEntity>
    @Query("SELECT * FROM wishlist_items") suspend fun wishlistItems(): List<WishlistItemEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertAccounts(rows: List<AccountEntity>)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertCategories(rows: List<CategoryEntity>)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertTransactions(rows: List<TransactionEntity>)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertBudgets(rows: List<BudgetEntity>)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertRecurringRules(rows: List<RecurringRuleEntity>)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertRecurringExecutions(rows: List<RecurringExecutionEntity>)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertPhysicalAssets(rows: List<PhysicalAssetEntity>)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertAssetUsages(rows: List<AssetUsageEntity>)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertVirtualAssets(rows: List<VirtualAssetEntity>)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertStoredValueEntries(rows: List<StoredValueEntryEntity>)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertWishlistItems(rows: List<WishlistItemEntity>)

    @Query("DELETE FROM recurring_executions") suspend fun clearRecurringExecutions()
    @Query("DELETE FROM stored_value_entries") suspend fun clearStoredValueEntries()
    @Query("DELETE FROM asset_usages") suspend fun clearAssetUsages()
    @Query("DELETE FROM transactions") suspend fun clearTransactions()
    @Query("DELETE FROM budgets") suspend fun clearBudgets()
    @Query("DELETE FROM recurring_rules") suspend fun clearRecurringRules()
    @Query("DELETE FROM physical_assets") suspend fun clearPhysicalAssets()
    @Query("DELETE FROM virtual_assets") suspend fun clearVirtualAssets()
    @Query("DELETE FROM wishlist_items") suspend fun clearWishlistItems()
    @Query("DELETE FROM categories") suspend fun clearCategories()
    @Query("DELETE FROM accounts") suspend fun clearAccounts()
}
