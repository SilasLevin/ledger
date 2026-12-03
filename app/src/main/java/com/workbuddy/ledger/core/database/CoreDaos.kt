package com.workbuddy.ledger.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.workbuddy.ledger.domain.model.LedgerSummary
import com.workbuddy.ledger.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY archived, createdAt")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE archived = 0 ORDER BY createdAt")
    fun observeActive(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun get(id: String): AccountEntity?

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(account: AccountEntity)

    @Update
    suspend fun update(account: AccountEntity)

    @Query("UPDATE accounts SET balanceCents = balanceCents + :deltaCents WHERE id = :id")
    suspend fun adjustBalance(id: String, deltaCents: Long): Int

    @Query("UPDATE accounts SET archived = 1 WHERE id = :id")
    suspend fun archive(id: String)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY archived, name")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun get(id: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: CategoryEntity)

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("UPDATE categories SET archived = 1 WHERE id = :id")
    suspend fun archive(id: String)

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :id")
    suspend fun usageCount(id: String): Int
}

@Dao
interface TransactionDao {
    @Query(
        """SELECT * FROM transactions
        WHERE occurredDay >= :startDay AND occurredDay < :endDay
        AND (:query = '' OR note LIKE '%' || :query || '%')
        AND (:accountId IS NULL OR accountId = :accountId)
        AND (:categoryId IS NULL OR categoryId = :categoryId)
        AND (:type IS NULL OR type = :type)
        ORDER BY occurredDay DESC, createdAt DESC LIMIT 500""",
    )
    fun observeForPeriod(
        startDay: Long,
        endDay: Long,
        query: String,
        accountId: String?,
        categoryId: String?,
        type: TransactionType?,
    ): Flow<List<TransactionEntity>>

    @Query(
        """SELECT * FROM transactions
        WHERE occurredDay >= :startDay AND occurredDay < :endDay
        ORDER BY occurredDay, createdAt""",
    )
    fun observeRange(startDay: Long, endDay: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun get(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE transferGroupId = :groupId")
    suspend fun getTransferPair(groupId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE sourceKey = :sourceKey")
    suspend fun getBySourceKey(sourceKey: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query(
        """SELECT
        COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountCents ELSE 0 END), 0) AS incomeCents,
        COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountCents ELSE 0 END), 0) AS expenseCents
        FROM transactions WHERE occurredDay >= :startDay AND occurredDay < :endDay""",
    )
    fun observeSummary(startDay: Long, endDay: Long): Flow<LedgerSummary>
}
