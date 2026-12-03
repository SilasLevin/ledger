package com.workbuddy.ledger.data.repository

import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.core.database.BudgetDao
import com.workbuddy.ledger.core.database.BudgetEntity
import com.workbuddy.ledger.core.database.RecurringDao
import com.workbuddy.ledger.core.database.RecurringRuleEntity
import com.workbuddy.ledger.domain.model.Budget
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import com.workbuddy.ledger.domain.model.RecurringRule
import com.workbuddy.ledger.domain.model.RuleKind
import com.workbuddy.ledger.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class PlanningRepository @Inject constructor(
    private val budgetDao: BudgetDao,
    private val recurringDao: RecurringDao,
) {
    val rules: Flow<List<RecurringRule>> = recurringDao.observeRules().map { rows -> rows.map(RecurringRuleEntity::toModel) }

    fun observeBudgets(month: YearMonth): Flow<List<Budget>> = budgetDao.observeMonth(month.toString())
        .map { rows -> rows.map(BudgetEntity::toModel) }

    suspend fun saveBudget(id: String?, month: YearMonth, categoryId: String?, amount: String) {
        val categoryKey = categoryId.orEmpty()
        val existingId = id ?: UUID.randomUUID().toString()
        budgetDao.upsert(
            BudgetEntity(
                id = existingId,
                monthKey = month.toString(),
                categoryKey = categoryKey,
                amountCents = Money.parsePositive(amount),
            ),
        )
    }

    suspend fun deleteBudget(budget: Budget) {
        budgetDao.get(budget.id)?.let { budgetDao.delete(it) }
    }

    suspend fun createRule(
        title: String,
        kind: RuleKind,
        type: TransactionType,
        amount: String,
        accountId: String,
        categoryId: String,
        frequency: RecurrenceFrequency,
        interval: Int,
        startOn: LocalDate,
        endOn: LocalDate?,
        notify: Boolean,
        note: String,
        sourceType: String? = null,
        sourceId: String? = null,
        anchorOn: LocalDate? = null,
    ): RecurringRule {
        require(title.isNotBlank()) { "请输入名称" }
        require(type == TransactionType.INCOME || type == TransactionType.EXPENSE) { "周期规则仅支持收入或支出" }
        require(interval > 0) { "周期间隔必须大于零" }
        require(endOn == null || endOn >= startOn) { "结束日期不能早于开始日期" }
        val rule = RecurringRuleEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            kind = kind,
            type = type,
            amountCents = Money.parsePositive(amount),
            accountId = accountId,
            categoryId = categoryId,
            frequency = frequency,
            interval = interval,
            startDay = (anchorOn ?: startOn).toEpochDay(),
            nextDueDay = startOn.toEpochDay(),
            endDay = endOn?.toEpochDay(),
            notify = notify,
            note = note.trim(),
            sourceType = sourceType,
            sourceId = sourceId,
        )
        recurringDao.insertRule(rule)
        return rule.toModel()
    }

    suspend fun setRuleEnabled(id: String, enabled: Boolean) {
        val rule = recurringDao.getRule(id) ?: error("周期规则不存在")
        recurringDao.updateRule(rule.copy(enabled = enabled))
    }

    suspend fun deleteRule(id: String) {
        recurringDao.deleteRule(id)
        recurringDao.deleteExecutions(id)
    }
}

fun RecurringRuleEntity.toModel() = RecurringRule(
    id = id,
    title = title,
    kind = kind,
    type = type,
    amountCents = amountCents,
    accountId = accountId,
    categoryId = categoryId,
    frequency = frequency,
    interval = interval,
    startOn = LocalDate.ofEpochDay(startDay),
    nextDueOn = LocalDate.ofEpochDay(nextDueDay),
    endOn = endDay?.let(LocalDate::ofEpochDay),
    enabled = enabled,
    notify = notify,
    note = note,
    sourceType = sourceType,
    sourceId = sourceId,
)

fun BudgetEntity.toModel() = Budget(
    id = id,
    month = YearMonth.parse(monthKey),
    categoryId = categoryKey.ifEmpty { null },
    amountCents = amountCents,
)
