package com.workbuddy.ledger.domain.usecase

import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.StatisticsPeriod
import com.workbuddy.ledger.domain.model.TransactionRecord
import com.workbuddy.ledger.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class StatisticsCalculatorTest {
    @Test fun transfersAreExcludedFromIncomeExpenseAndCategoryTotals() {
        val current = listOf(
            record("income", TransactionType.INCOME, 1000, "income"),
            record("expense", TransactionType.EXPENSE, 400, "expense"),
            record("out", TransactionType.TRANSFER_OUT, 9000, null, "g"),
            record("in", TransactionType.TRANSFER_IN, 9000, null, "g"),
        )
        val result = StatisticsCalculator.calculate(
            StatisticsPeriod.MONTH, YearMonth.of(2026, 12), current, emptyList(), TransactionType.EXPENSE,
            listOf(Category("expense", "餐饮", CategoryKind.EXPENSE, "", 0, false)), emptyList(),
        )
        assertEquals(1000, result.incomeCents)
        assertEquals(400, result.expenseCents)
        assertEquals(1, result.categories.size)
        assertEquals(400, result.categories.single().amountCents)
    }

    @Test fun previousPeriodAndTrendAreCalculated() {
        val current = listOf(record("expense", TransactionType.EXPENSE, 500, "category", occurredDay = 9))
        val previous = listOf(record("old", TransactionType.EXPENSE, 250, "category"))
        val result = StatisticsCalculator.calculate(
            StatisticsPeriod.MONTH, YearMonth.of(2026, 12), current, previous, TransactionType.EXPENSE,
            listOf(Category("category", "分类", CategoryKind.BOTH, "", 0, false)), emptyList(),
        )
        assertEquals(250, result.previousExpenseCents)
        assertEquals(4, result.trend.size)
        assertEquals(500, result.trend[1].expenseCents)
    }

    private fun record(
        id: String, type: TransactionType, amount: Long, category: String?, group: String? = null, occurredDay: Int = 3,
    ) = TransactionRecord(id, type, amount, "account", category, LocalDate.of(2026, 12, occurredDay), transferGroupId = group)
}
