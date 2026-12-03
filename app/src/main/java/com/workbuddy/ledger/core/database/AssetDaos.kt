package com.workbuddy.ledger.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PhysicalAssetDao {
    @Query("SELECT * FROM physical_assets ORDER BY purchasedDay DESC")
    fun observeAll(): Flow<List<PhysicalAssetEntity>>

    @Query("SELECT * FROM physical_assets WHERE id = :id")
    suspend fun get(id: String): PhysicalAssetEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(asset: PhysicalAssetEntity)

    @Update
    suspend fun update(asset: PhysicalAssetEntity)

    @Query("DELETE FROM physical_assets WHERE id = :id")
    suspend fun delete(id: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUsage(usage: AssetUsageEntity)

    @Query("SELECT * FROM asset_usages WHERE assetId = :assetId ORDER BY usedDay DESC")
    fun observeUsages(assetId: String): Flow<List<AssetUsageEntity>>

    @Query("DELETE FROM asset_usages WHERE assetId = :assetId")
    suspend fun deleteUsages(assetId: String)
}

@Dao
interface VirtualAssetDao {
    @Query("SELECT * FROM virtual_assets ORDER BY createdDay DESC")
    fun observeAll(): Flow<List<VirtualAssetEntity>>

    @Query("SELECT * FROM virtual_assets WHERE id = :id")
    suspend fun get(id: String): VirtualAssetEntity?

    @Query("SELECT * FROM virtual_assets WHERE renewalRuleId = :ruleId LIMIT 1")
    suspend fun getByRenewalRuleId(ruleId: String): VirtualAssetEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(asset: VirtualAssetEntity)

    @Update
    suspend fun update(asset: VirtualAssetEntity)

    @Query("DELETE FROM virtual_assets WHERE id = :id")
    suspend fun delete(id: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEntry(entry: StoredValueEntryEntity)

    @Query("SELECT * FROM stored_value_entries WHERE assetId = :assetId ORDER BY occurredDay DESC")
    fun observeEntries(assetId: String): Flow<List<StoredValueEntryEntity>>

    @Query("DELETE FROM stored_value_entries WHERE assetId = :assetId")
    suspend fun deleteEntries(assetId: String)
}

@Dao
interface WishlistDao {
    @Query("SELECT * FROM wishlist_items ORDER BY purchased, createdDay DESC")
    fun observeAll(): Flow<List<WishlistItemEntity>>

    @Query("SELECT * FROM wishlist_items WHERE id = :id")
    suspend fun get(id: String): WishlistItemEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: WishlistItemEntity)

    @Update
    suspend fun update(item: WishlistItemEntity)

    @Query("DELETE FROM wishlist_items WHERE id = :id")
    suspend fun delete(id: String)
}
