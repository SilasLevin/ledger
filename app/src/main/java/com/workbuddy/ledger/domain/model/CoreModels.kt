package com.workbuddy.ledger.domain.model

import java.time.LocalDate

enum class AccountType { CASH, BANK, WECHAT, ALIPAY, OTHER }
enum class CategoryKind { INCOME, EXPENSE, BOTH }
enum class TransactionType { INCOME, EXPENSE, TRANSFER_OUT, TRANSFER_IN }

data class Account(
    val id: String,
    val name: String,
    val type: AccountType,
    val openingBalanceCents: Long,
    val balanceCents: Long,
    val color: Int,
    val archived: Boolean,
    val createdAt: Long,
)

data class Category(
    val id: String,
    val name: String,
    val kind: CategoryKind,
    val icon: String,
    val color: Int,
    val archived: Boolean,
)

data class TransactionRecord(
    val id: String,
    val type: TransactionType,
    val amountCents: Long,
    val accountId: String,
    val categoryId: String? = null,
    val occurredOn: LocalDate,
    val note: String = "",
    val transferGroupId: String? = null,
    val sourceType: String? = null,
    val sourceId: String? = null,
    val sourceKey: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

data class TransactionDraft(
    val type: TransactionType,
    val amount: String,
    val accountId: String,
    val destinationAccountId: String? = null,
    val categoryId: String? = null,
    val occurredOn: LocalDate,
    val note: String = "",
)

data class LedgerSummary(val incomeCents: Long = 0, val expenseCents: Long = 0) {
    val balanceCents: Long get() = incomeCents - expenseCents
}

enum class TransactionSource(val label: String) {
    MANUAL("手动记账"),
    PHYSICAL_ASSET("实物资产"),
    WISHLIST("愿望清单"),
    SUBSCRIPTION("订阅"),
    RECURRING("周期账"),
    STORED_VALUE("储值"),
}
