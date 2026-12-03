package com.workbuddy.ledger.domain.usecase

import com.workbuddy.ledger.core.database.RecurringRuleEntity
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import com.workbuddy.ledger.domain.model.RuleKind
import com.workbuddy.ledger.domain.model.TransactionType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RecurringRuleTest {
    @Test fun monthlyRuleKeepsOriginalMonthEndAnchorAcrossShortMonth() {
        val rule = rule(RecurrenceFrequency.MONTHLY, LocalDate.of(2024, 1, 31))
        val february = nextOccurrence(rule, LocalDate.of(2024, 1, 31))
        assertEquals(LocalDate.of(2024, 2, 29), february)
        assertEquals(LocalDate.of(2024, 3, 31), nextOccurrence(rule, february))
    }

    @Test fun yearlyRuleClampsLeapDay() {
        val rule = rule(RecurrenceFrequency.YEARLY, LocalDate.of(2024, 2, 29))
        assertEquals(LocalDate.of(2025, 2, 28), nextOccurrence(rule, LocalDate.of(2024, 2, 29)))
    }

    @Test fun intervalIsRespected() {
        val rule = rule(RecurrenceFrequency.WEEKLY, LocalDate.of(2026, 12, 3)).copy(interval = 2)
        assertEquals(LocalDate.of(2026, 12, 17), nextOccurrence(rule, LocalDate.of(2026, 12, 3)))
    }

    private fun rule(frequency: RecurrenceFrequency, start: LocalDate) = RecurringRuleEntity(
        id = "rule", title = "测试", kind = RuleKind.FIXED, type = TransactionType.EXPENSE,
        amountCents = 100, accountId = "account", categoryId = "category", frequency = frequency,
        interval = 1, startDay = start.toEpochDay(), nextDueDay = start.toEpochDay(), endDay = null,
    )
}
