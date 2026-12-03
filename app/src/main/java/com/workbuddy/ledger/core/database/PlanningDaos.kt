package com.workbuddy.ledger.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE monthKey = :monthKey")
    fun observeMonth(monthKey: String): Flow<List<BudgetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity)

    @Delete
    suspend fun delete(budget: BudgetEntity)

    @Query("SELECT * FROM budgets WHERE id = :id")
    suspend fun get(id: String): BudgetEntity?
}

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring_rules ORDER BY enabled DESC, nextDueDay")
    fun observeRules(): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM recurring_rules WHERE enabled = 1 AND nextDueDay <= :today ORDER BY nextDueDay")
    suspend fun dueRules(today: Long): List<RecurringRuleEntity>

    @Query("SELECT * FROM recurring_rules WHERE id = :id")
    suspend fun getRule(id: String): RecurringRuleEntity?

    @Query("SELECT * FROM recurring_rules WHERE sourceType = :sourceType AND sourceId = :sourceId")
    suspend fun getBySource(sourceType: String, sourceId: String): List<RecurringRuleEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRule(rule: RecurringRuleEntity)

    @Update
    suspend fun updateRule(rule: RecurringRuleEntity)

    @Query("DELETE FROM recurring_rules WHERE id = :id")
    suspend fun deleteRule(id: String)

    @Query("SELECT * FROM recurring_executions WHERE ruleId = :ruleId AND scheduledDay = :scheduledDay")
    suspend fun getExecution(ruleId: String, scheduledDay: Long): RecurringExecutionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExecution(execution: RecurringExecutionEntity): Long

    @Query("DELETE FROM recurring_executions WHERE ruleId = :ruleId")
    suspend fun deleteExecutions(ruleId: String)
}
