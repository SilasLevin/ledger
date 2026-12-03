package com.workbuddy.ledger.domain.model

import java.time.LocalDate
import java.time.YearMonth

enum class RecurrenceFrequency(val label: String) {
    DAILY("每天"), WEEKLY("每周"), MONTHLY("每月"), YEARLY("每年"),
}

enum class RuleKind(val label: String) {
    FIXED("固定收支"), BILL("周期账单"), REPAYMENT("还款"), SUBSCRIPTION("订阅"),
}

data class Budget(
    val id: String,
    val month: YearMonth,
    val categoryId: String?,
    val amountCents: Long,
)

data class RecurringRule(
    val id: String,
    val title: String,
    val kind: RuleKind,
    val type: TransactionType,
    val amountCents: Long,
    val accountId: String,
    val categoryId: String,
    val frequency: RecurrenceFrequency,
    val interval: Int,
    val startOn: LocalDate,
    val nextDueOn: LocalDate,
    val endOn: LocalDate?,
    val enabled: Boolean,
    val notify: Boolean,
    val note: String,
    val sourceType: String?,
    val sourceId: String?,
)

data class PostedOccurrence(
    val ruleId: String,
    val title: String,
    val amountCents: Long,
    val occurredOn: LocalDate,
    val notify: Boolean,
)
