package com.workbuddy.ledger.domain.model

enum class StatisticsPeriod { MONTH, YEAR }

data class TrendPoint(val label: String, val incomeCents: Long, val expenseCents: Long)
data class CategoryStat(val categoryId: String?, val name: String, val amountCents: Long, val ratio: Float)
data class AccountStat(val accountId: String, val name: String, val incomeCents: Long, val expenseCents: Long)

data class StatisticsData(
    val incomeCents: Long = 0,
    val expenseCents: Long = 0,
    val previousIncomeCents: Long = 0,
    val previousExpenseCents: Long = 0,
    val trend: List<TrendPoint> = emptyList(),
    val categories: List<CategoryStat> = emptyList(),
    val accounts: List<AccountStat> = emptyList(),
    val records: List<TransactionRecord> = emptyList(),
)
