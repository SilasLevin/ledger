package com.workbuddy.ledger.core.database

import androidx.room.Entity
import kotlinx.serialization.Serializable
import androidx.room.Index
import androidx.room.PrimaryKey
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import com.workbuddy.ledger.domain.model.RuleKind
import com.workbuddy.ledger.domain.model.TransactionType

@Serializable
@Entity(
    tableName = "budgets",
    indices = [Index(value = ["monthKey", "categoryKey"], unique = true)],
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    val monthKey: String,
    val categoryKey: String,
    val amountCents: Long,
)

@Serializable
@Entity(
    tableName = "recurring_rules",
    indices = [Index(value = ["enabled", "nextDueDay"]), Index(value = ["sourceType", "sourceId"])],
)
data class RecurringRuleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val kind: RuleKind,
    val type: TransactionType,
    val amountCents: Long,
    val accountId: String,
    val categoryId: String,
    val frequency: RecurrenceFrequency,
    val interval: Int,
    val startDay: Long,
    val nextDueDay: Long,
    val endDay: Long?,
    val enabled: Boolean = true,
    val notify: Boolean = true,
    val note: String = "",
    val sourceType: String? = null,
    val sourceId: String? = null,
)

@Serializable
@Entity(
    tableName = "recurring_executions",
    primaryKeys = ["ruleId", "scheduledDay"],
    indices = [Index(value = ["transactionId"], unique = true)],
)
data class RecurringExecutionEntity(
    val ruleId: String,
    val scheduledDay: Long,
    val transactionId: String,
    val executedAt: Long,
)
