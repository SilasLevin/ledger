package com.workbuddy.ledger.domain.usecase

import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.AccountStat
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.CategoryStat
import com.workbuddy.ledger.domain.model.StatisticsData
import com.workbuddy.ledger.domain.model.StatisticsPeriod
import com.workbuddy.ledger.domain.model.TransactionRecord
import com.workbuddy.ledger.domain.model.TransactionType
import com.workbuddy.ledger.domain.model.TrendPoint
import java.time.YearMonth

object StatisticsCalculator {
    fun calculate(
        period: StatisticsPeriod,
        anchor: YearMonth,
        current: List<TransactionRecord>,
        previous: List<TransactionRecord>,
        categoryType: TransactionType,
        categories: List<Category>,
        accounts: List<Account>,
    ): StatisticsData {
        val income = current.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
        val expense = current.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
        val previousIncome = previous.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
        val previousExpense = previous.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
        val categoryRows = current.filter { it.type == categoryType }.groupBy { it.categoryId }
        val categoryTotal = categoryRows.values.sumOf { rows -> rows.sumOf { it.amountCents } }
        val categoryStats = categoryRows.map { (id, rows) ->
            val amount = rows.sumOf { it.amountCents }
            CategoryStat(
                categoryId = id,
                name = id?.let { categoryId -> categories.firstOrNull { it.id == categoryId }?.name } ?: "未分类",
                amountCents = amount,
                ratio = if (categoryTotal == 0L) 0f else amount.toFloat() / categoryTotal,
            )
        }.sortedByDescending { it.amountCents }
        val trend = when (period) {
            StatisticsPeriod.MONTH -> monthTrend(anchor, current)
            StatisticsPeriod.YEAR -> yearTrend(anchor.year, current)
        }
        val accountStats = accounts.map { account ->
            val rows = current.filter { it.accountId == account.id }
            AccountStat(
                accountId = account.id,
                name = account.name,
                incomeCents = rows.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                expenseCents = rows.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents },
            )
        }.filter { it.incomeCents != 0L || it.expenseCents != 0L }.sortedByDescending { it.expenseCents }
        return StatisticsData(
            incomeCents = income,
            expenseCents = expense,
            previousIncomeCents = previousIncome,
            previousExpenseCents = previousExpense,
            trend = trend,
            categories = categoryStats,
            accounts = accountStats,
            records = current,
        )
    }

    private fun monthTrend(month: YearMonth, records: List<TransactionRecord>): List<TrendPoint> {
        val ranges = listOf(1..7, 8..14, 15..21, 22..month.lengthOfMonth())
        return ranges.map { days ->
            val rows = records.filter { it.occurredOn.dayOfMonth in days }
            TrendPoint(
                label = "${days.first}–${days.last}日",
                incomeCents = rows.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                expenseCents = rows.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents },
            )
        }
    }

    private fun yearTrend(year: Int, records: List<TransactionRecord>): List<TrendPoint> =
        (1..12).map { month ->
            val rows = records.filter { it.occurredOn.year == year && it.occurredOn.monthValue == month }
            TrendPoint(
                label = "${month}月",
                incomeCents = rows.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                expenseCents = rows.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents },
            )
        }
}
