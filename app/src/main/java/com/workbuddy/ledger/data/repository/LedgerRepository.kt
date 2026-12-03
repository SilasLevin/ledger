package com.workbuddy.ledger.data.repository

import androidx.room.withTransaction
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.core.database.AccountDao
import com.workbuddy.ledger.core.database.AccountEntity
import com.workbuddy.ledger.core.database.CategoryDao
import com.workbuddy.ledger.core.database.CategoryEntity
import com.workbuddy.ledger.core.database.LedgerDatabase
import com.workbuddy.ledger.core.database.TransactionDao
import com.workbuddy.ledger.core.database.TransactionEntity
import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.AccountType
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.LedgerSummary
import com.workbuddy.ledger.domain.model.TransactionDraft
import com.workbuddy.ledger.domain.model.TransactionRecord
import com.workbuddy.ledger.domain.model.TransactionSource
import com.workbuddy.ledger.domain.model.TransactionType
import com.workbuddy.ledger.feature.onboarding.OnboardingDraft
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class LedgerRepository @Inject constructor(
    private val database: LedgerDatabase,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
) {
    val accounts: Flow<List<Account>> = accountDao.observeAll().map { rows -> rows.map(AccountEntity::toModel) }
    val categories: Flow<List<Category>> = categoryDao.observeAll().map { rows -> rows.map(CategoryEntity::toModel) }

    fun observeMonth(month: YearMonth): Flow<List<TransactionRecord>> =
        observeTransactions(month, "", null, null, null)

    fun observeTransactions(
        month: YearMonth,
        query: String,
        accountId: String?,
        categoryId: String?,
        type: TransactionType?,
    ): Flow<List<TransactionRecord>> = transactionDao.observeForPeriod(
        startDay = month.atDay(1).toEpochDay(),
        endDay = month.plusMonths(1).atDay(1).toEpochDay(),
        query = query.trim(),
        accountId = accountId,
        categoryId = categoryId,
        type = type,
    ).map { rows -> rows.map(TransactionEntity::toModel) }

    fun observeSummary(month: YearMonth): Flow<LedgerSummary> = transactionDao.observeSummary(
        month.atDay(1).toEpochDay(),
        month.plusMonths(1).atDay(1).toEpochDay(),
    )

    suspend fun getTransaction(id: String): TransactionRecord? = transactionDao.get(id)?.toModel()

    suspend fun initializeLedger(draft: OnboardingDraft) = database.withTransaction {
        check(accountDao.count() == 0) { "账本已经初始化" }
        val openingBalance = Money.parse(draft.openingBalance, allowNegative = true)
        val now = System.currentTimeMillis()
        accountDao.insert(
            AccountEntity(
                id = UUID.randomUUID().toString(),
                name = draft.accountName.trim(),
                type = AccountType.BANK,
                openingBalanceCents = openingBalance,
                balanceCents = openingBalance,
                color = 0xFF527A6C.toInt(),
                createdAt = now,
            ),
        )
        draft.categoryNames.map(String::trim).filter(String::isNotEmpty).distinct().forEach { name ->
            categoryDao.insert(
                CategoryEntity(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    kind = CategoryKind.BOTH,
                ),
            )
        }
    }

    suspend fun createAccount(name: String, type: AccountType, openingBalance: String): Account {
        val balance = Money.parse(openingBalance, allowNegative = true)
        val account = AccountEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            type = type,
            openingBalanceCents = balance,
            balanceCents = balance,
            color = accountColor(type),
            createdAt = System.currentTimeMillis(),
        )
        require(account.name.isNotEmpty()) { "请输入账户名称" }
        accountDao.insert(account)
        return account.toModel()
    }

    suspend fun updateAccount(id: String, name: String, type: AccountType, openingBalance: String) {
        val opening = Money.parse(openingBalance, allowNegative = true)
        require(name.isNotBlank()) { "请输入账户名称" }
        database.withTransaction {
            val current = accountDao.get(id) ?: error("账户不存在")
            val balance = Math.addExact(current.balanceCents, Math.subtractExact(opening, current.openingBalanceCents))
            accountDao.update(current.copy(name = name.trim(), type = type, openingBalanceCents = opening, balanceCents = balance))
        }
    }

    suspend fun archiveAccount(id: String) {
        accountDao.archive(id)
    }

    suspend fun createCategory(name: String, kind: CategoryKind): Category {
        require(name.isNotBlank()) { "请输入分类名称" }
        val category = CategoryEntity(id = UUID.randomUUID().toString(), name = name.trim(), kind = kind)
        categoryDao.insert(category)
        return category.toModel()
    }

    suspend fun updateCategory(id: String, name: String, kind: CategoryKind) {
        require(name.isNotBlank()) { "请输入分类名称" }
        val current = categoryDao.get(id) ?: error("分类不存在")
        categoryDao.update(current.copy(name = name.trim(), kind = kind))
    }

    suspend fun archiveCategory(id: String) {
        check(categoryDao.usageCount(id) == 0) { "该分类已被流水使用，请重新指定流水分类后再删除" }
        categoryDao.archive(id)
    }

    suspend fun createTransaction(
        draft: TransactionDraft,
        source: TransactionSource = TransactionSource.MANUAL,
        sourceId: String? = null,
        sourceKey: String? = null,
    ): String = database.withTransaction {
        val amount = Money.parsePositive(draft.amount)
        val now = System.currentTimeMillis()
        if (sourceKey != null) {
            transactionDao.getBySourceKey(sourceKey)?.let { return@withTransaction it.id }
        }
        if (draft.type == TransactionType.TRANSFER_OUT) {
            val destinationId = requireNotNull(draft.destinationAccountId) { "请选择转入账户" }
            require(destinationId != draft.accountId) { "转入与转出账户不能相同" }
            requireAccount(draft.accountId)
            requireAccount(destinationId)
            val groupId = UUID.randomUUID().toString()
            val outgoingId = UUID.randomUUID().toString()
            val incomingId = UUID.randomUUID().toString()
            val common = TransactionEntity(
                id = outgoingId,
                type = TransactionType.TRANSFER_OUT,
                amountCents = amount,
                accountId = draft.accountId,
                categoryId = null,
                occurredDay = draft.occurredOn.toEpochDay(),
                note = draft.note.trim(),
                transferGroupId = groupId,
                createdAt = now,
                updatedAt = now,
            )
            transactionDao.insertAll(
                listOf(
                    common,
                    common.copy(
                        id = incomingId,
                        type = TransactionType.TRANSFER_IN,
                        accountId = destinationId,
                    ),
                ),
            )
            changeBalance(draft.accountId, -amount)
            changeBalance(destinationId, amount)
            return@withTransaction outgoingId
        }

        require(draft.type == TransactionType.INCOME || draft.type == TransactionType.EXPENSE) {
            "请选择收入或支出类型"
        }
        requireAccount(draft.accountId)
        validateCategory(draft.categoryId, draft.type)
        val id = UUID.randomUUID().toString()
        transactionDao.insert(
            TransactionEntity(
                id = id,
                type = draft.type,
                amountCents = amount,
                accountId = draft.accountId,
                categoryId = draft.categoryId,
                occurredDay = draft.occurredOn.toEpochDay(),
                note = draft.note.trim(),
                sourceType = source.takeUnless { it == TransactionSource.MANUAL }?.name,
                sourceId = sourceId,
                sourceKey = sourceKey,
                createdAt = now,
                updatedAt = now,
            ),
        )
        changeBalance(draft.accountId, if (draft.type == TransactionType.INCOME) amount else -amount)
        id
    }

    suspend fun updateTransaction(id: String, draft: TransactionDraft) = database.withTransaction {
        val original = transactionDao.get(id) ?: error("流水不存在")
        val amount = Money.parsePositive(draft.amount)
        val now = System.currentTimeMillis()
        val groupId = original.transferGroupId
        if (groupId != null) {
            val pair = transactionDao.getTransferPair(groupId)
            pair.forEach { changeBalance(it.accountId, -balanceDelta(it.type, amount = it.amountCents)) }
            val destinationId = requireNotNull(draft.destinationAccountId) { "请选择转入账户" }
            require(destinationId != draft.accountId) { "转入与转出账户不能相同" }
            requireAccount(draft.accountId)
            requireAccount(destinationId)
            val outgoing = pair.firstOrNull { it.type == TransactionType.TRANSFER_OUT }
                ?: error("转账流水不完整")
            val incoming = pair.firstOrNull { it.type == TransactionType.TRANSFER_IN }
                ?: error("转账流水不完整")
            transactionDao.update(
                outgoing.copy(
                    amountCents = amount,
                    accountId = draft.accountId,
                    occurredDay = draft.occurredOn.toEpochDay(),
                    note = draft.note.trim(),
                    updatedAt = now,
                ),
            )
            transactionDao.update(
                incoming.copy(
                    amountCents = amount,
                    accountId = destinationId,
                    occurredDay = draft.occurredOn.toEpochDay(),
                    note = draft.note.trim(),
                    updatedAt = now,
                ),
            )
            changeBalance(draft.accountId, -amount)
            changeBalance(destinationId, amount)
            return@withTransaction
        }

        changeBalance(original.accountId, -balanceDelta(original.type, original.amountCents))
        requireAccount(draft.accountId)
        validateCategory(draft.categoryId, original.type)
        transactionDao.update(
            original.copy(
                amountCents = amount,
                accountId = draft.accountId,
                categoryId = draft.categoryId,
                occurredDay = draft.occurredOn.toEpochDay(),
                note = draft.note.trim(),
                updatedAt = now,
            ),
        )
        changeBalance(draft.accountId, balanceDelta(original.type, amount))
    }

    suspend fun deleteTransaction(id: String) = database.withTransaction {
        val original = transactionDao.get(id) ?: return@withTransaction
        val records = original.transferGroupId?.let { transactionDao.getTransferPair(it) } ?: listOf(original)
        records.forEach { record ->
            changeBalance(record.accountId, -balanceDelta(record.type, record.amountCents))
            transactionDao.delete(record)
        }
    }

    private suspend fun requireAccount(id: String) {
        val account = accountDao.get(id) ?: error("账户不存在")
        require(!account.archived) { "不能使用已归档账户" }
    }

    private suspend fun validateCategory(categoryId: String?, transactionType: TransactionType) {
        val id = requireNotNull(categoryId) { "请选择分类" }
        val category = categoryDao.get(id) ?: error("分类不存在")
        require(!category.archived) { "不能使用已删除分类" }
        val matches = category.kind == CategoryKind.BOTH ||
            (transactionType == TransactionType.INCOME && category.kind == CategoryKind.INCOME) ||
            (transactionType == TransactionType.EXPENSE && category.kind == CategoryKind.EXPENSE)
        require(matches) { "分类类型与流水类型不匹配" }
    }

    private suspend fun changeBalance(accountId: String, delta: Long) {
        val account = accountDao.get(accountId) ?: error("账户不存在")
        accountDao.update(account.copy(balanceCents = Math.addExact(account.balanceCents, delta)))
    }
}

internal fun balanceDelta(type: TransactionType, amount: Long): Long = when (type) {
    TransactionType.INCOME, TransactionType.TRANSFER_IN -> amount
    TransactionType.EXPENSE, TransactionType.TRANSFER_OUT -> -amount
}

internal fun accountColor(type: AccountType): Int = when (type) {
    AccountType.CASH -> 0xFFD9A441.toInt()
    AccountType.BANK -> 0xFF527A6C.toInt()
    AccountType.WECHAT -> 0xFF2E8B70.toInt()
    AccountType.ALIPAY -> 0xFF477FA8.toInt()
    AccountType.OTHER -> 0xFF876C9B.toInt()
}

fun AccountEntity.toModel() = Account(id, name, type, openingBalanceCents, balanceCents, color, archived, createdAt)
fun CategoryEntity.toModel() = Category(id, name, kind, icon, color, archived)
fun TransactionEntity.toModel() = TransactionRecord(
    id = id,
    type = type,
    amountCents = amountCents,
    accountId = accountId,
    categoryId = categoryId,
    occurredOn = LocalDate.ofEpochDay(occurredDay),
    note = note,
    transferGroupId = transferGroupId,
    sourceType = sourceType,
    sourceId = sourceId,
    sourceKey = sourceKey,
    createdAt = createdAt,
)
