package com.workbuddy.ledger.domain.usecase

import androidx.room.withTransaction
import com.workbuddy.ledger.core.database.LedgerDatabase
import com.workbuddy.ledger.core.database.RecurringDao
import com.workbuddy.ledger.core.database.RecurringExecutionEntity
import com.workbuddy.ledger.core.database.RecurringRuleEntity
import com.workbuddy.ledger.core.database.VirtualAssetDao
import com.workbuddy.ledger.data.repository.LedgerRepository
import com.workbuddy.ledger.domain.model.PostedOccurrence
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import com.workbuddy.ledger.domain.model.RuleKind
import com.workbuddy.ledger.domain.model.TransactionDraft
import com.workbuddy.ledger.domain.model.TransactionSource
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecurringProcessor @Inject constructor(
    private val database: LedgerDatabase,
    private val recurringDao: RecurringDao,
    private val ledgerRepository: LedgerRepository,
    private val virtualAssetDao: VirtualAssetDao,
) {
    suspend fun processDue(today: LocalDate = LocalDate.now()): List<PostedOccurrence> = database.withTransaction {
        val posted = mutableListOf<PostedOccurrence>()
        val dueRules = recurringDao.dueRules(today.toEpochDay())
        dueRules.forEach { original ->
            var rule = original
            var dueOn = LocalDate.ofEpochDay(rule.nextDueDay)
            var processed = 0
            while (rule.enabled && !dueOn.isAfter(today) && processed < 500) {
                if (rule.endDay != null && dueOn.toEpochDay() > rule.endDay) break
                if (recurringDao.getExecution(rule.id, dueOn.toEpochDay()) == null) {
                    val transactionId = ledgerRepository.createTransaction(
                        draft = TransactionDraft(
                            type = rule.type,
                            amount = com.workbuddy.ledger.core.common.Money.toInput(rule.amountCents),
                            accountId = rule.accountId,
                            categoryId = rule.categoryId,
                            occurredOn = dueOn,
                            note = rule.note.ifBlank { rule.title },
                        ),
                        source = if (rule.kind == RuleKind.SUBSCRIPTION) TransactionSource.SUBSCRIPTION else TransactionSource.RECURRING,
                        sourceId = rule.sourceId ?: rule.id,
                        sourceKey = "recurring:${rule.id}:${dueOn.toEpochDay()}",
                    )
                    recurringDao.insertExecution(
                        RecurringExecutionEntity(
                            ruleId = rule.id,
                            scheduledDay = dueOn.toEpochDay(),
                            transactionId = transactionId,
                            executedAt = System.currentTimeMillis(),
                        ),
                    )
                    posted += PostedOccurrence(rule.id, rule.title, rule.amountCents, dueOn, rule.notify)
                }
                dueOn = nextOccurrence(rule, dueOn)
                processed += 1
            }
            val reachedEnd = rule.endDay != null && dueOn.toEpochDay() > rule.endDay
            rule = rule.copy(nextDueDay = dueOn.toEpochDay(), enabled = rule.enabled && !reachedEnd)
            recurringDao.updateRule(rule)
            virtualAssetDao.getByRenewalRuleId(rule.id)?.let { asset ->
                virtualAssetDao.update(asset.copy(nextRenewalDay = rule.nextDueDay, active = rule.enabled))
            }
        }
        posted
    }
}

fun nextOccurrence(rule: RecurringRuleEntity, dueOn: LocalDate): LocalDate {
    val start = LocalDate.ofEpochDay(rule.startDay)
    return when (rule.frequency) {
        RecurrenceFrequency.DAILY -> dueOn.plusDays(rule.interval.toLong())
        RecurrenceFrequency.WEEKLY -> dueOn.plusWeeks(rule.interval.toLong())
        RecurrenceFrequency.MONTHLY -> {
            val target = YearMonth.from(dueOn).plusMonths(rule.interval.toLong())
            target.atDay(minOf(start.dayOfMonth, target.lengthOfMonth()))
        }
        RecurrenceFrequency.YEARLY -> {
            val year = dueOn.year + rule.interval
            val month = start.monthValue
            val target = YearMonth.of(year, month)
            target.atDay(minOf(start.dayOfMonth, target.lengthOfMonth()))
        }
    }
}
