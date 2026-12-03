package com.workbuddy.ledger.data.csv

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.core.database.AccountDao
import com.workbuddy.ledger.core.database.AccountEntity
import com.workbuddy.ledger.core.database.BackupDao
import com.workbuddy.ledger.core.database.CategoryEntity
import com.workbuddy.ledger.core.database.LedgerDatabase
import com.workbuddy.ledger.core.database.PhysicalAssetEntity
import com.workbuddy.ledger.core.database.TransactionEntity
import com.workbuddy.ledger.core.database.VirtualAssetEntity
import com.workbuddy.ledger.core.database.WishlistItemEntity
import com.workbuddy.ledger.domain.model.AccountType
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import com.workbuddy.ledger.domain.model.TransactionType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.StringReader
import java.io.OutputStreamWriter
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord

@Singleton
class CsvManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: LedgerDatabase,
    private val dao: BackupDao,
    private val accountDao: AccountDao,
) {
    suspend fun export(module: CsvModule, uri: Uri): Int = withContext(Dispatchers.IO) {
        val snapshot = database.withTransaction {
            CsvSnapshot(
                accounts = dao.accounts(), categories = dao.categories(), transactions = dao.transactions(),
                physicalAssets = dao.physicalAssets(), virtualAssets = dao.virtualAssets(), wishlist = dao.wishlistItems(),
            )
        }
        val output = requireNotNull(context.contentResolver.openOutputStream(uri, "w")) { "无法打开 CSV 文件" }
        output.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
        OutputStreamWriter(output, Charsets.UTF_8).buffered().use { writer ->
            CSVPrinter(writer, CSVFormat.DEFAULT.builder().setHeader(*headers(module)).build()).use { printer ->
                when (module) {
                    CsvModule.ACCOUNTS -> snapshot.accounts.forEach { row ->
                        printer.printRecord(row.id, row.name, row.type, Money.toInput(row.openingBalanceCents), Money.toInput(row.balanceCents), row.color, row.archived, row.createdAt)
                    }
                    CsvModule.TRANSACTIONS -> snapshot.transactions.forEach { row ->
                        printer.printRecord(
                            row.id, row.type, Money.toInput(row.amountCents), row.accountId,
                            snapshot.accounts.firstOrNull { it.id == row.accountId }?.name.orEmpty(), row.categoryId.orEmpty(),
                            snapshot.categories.firstOrNull { it.id == row.categoryId }?.name.orEmpty(), day(row.occurredDay),
                            row.note, row.transferGroupId.orEmpty(), row.sourceType.orEmpty(), row.sourceId.orEmpty(),
                            row.sourceKey.orEmpty(), row.createdAt, row.updatedAt,
                        )
                    }
                    CsvModule.PHYSICAL_ASSETS -> snapshot.physicalAssets.forEach { row ->
                        printer.printRecord(
                            row.id, row.name, Money.toInput(row.priceCents), row.category, day(row.purchasedDay),
                            row.warrantyDay?.let(::day).orEmpty(), row.costMode, row.usageUnit, row.usedQuantity,
                            row.totalQuantity?.toString().orEmpty(), row.targetCostCents?.let(Money::toInput).orEmpty(),
                            row.targetDay?.let(::day).orEmpty(), row.status, row.soldPriceCents?.let(Money::toInput).orEmpty(),
                            row.soldDay?.let(::day).orEmpty(), row.note, row.purchaseTransactionId.orEmpty(), row.wishlistId.orEmpty(),
                        )
                    }
                    CsvModule.VIRTUAL_ASSETS -> snapshot.virtualAssets.forEach { row ->
                        printer.printRecord(
                            row.id, row.name, row.type, row.category, Money.toInput(row.amountCents), Money.toInput(row.balanceCents),
                            row.frequency?.name.orEmpty(), row.nextRenewalDay?.let(::day).orEmpty(), row.renewalRuleId.orEmpty(),
                            row.active, row.note, day(row.createdDay),
                        )
                    }
                    CsvModule.WISHLIST -> snapshot.wishlist.forEach { row ->
                        printer.printRecord(
                            row.id, row.name, Money.toInput(row.targetPriceCents), row.category, row.note, day(row.createdDay),
                            row.purchased, row.purchasedDay?.let(::day).orEmpty(), row.purchaseTransactionId.orEmpty(), row.physicalAssetId.orEmpty(),
                        )
                    }
                }
            }
        }
        when (module) {
            CsvModule.ACCOUNTS -> snapshot.accounts.size
            CsvModule.TRANSACTIONS -> snapshot.transactions.size
            CsvModule.PHYSICAL_ASSETS -> snapshot.physicalAssets.size
            CsvModule.VIRTUAL_ASSETS -> snapshot.virtualAssets.size
            CsvModule.WISHLIST -> snapshot.wishlist.size
        }
    }

    suspend fun preview(module: CsvModule, uri: Uri): CsvPreview = withContext(Dispatchers.IO) {
        val text = readText(uri)
        val existing = database.withTransaction {
            CsvReferences(dao.accounts(), dao.categories(), dao.transactions(), dao.recurringRules().map { it.id }.toSet(),
                dao.physicalAssets().map { it.id }.toSet(), dao.wishlistItems().map { it.id }.toSet())
        }
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val accounts = mutableListOf<AccountEntity>()
        val transactions = mutableListOf<TransactionEntity>()
        val physical = mutableListOf<PhysicalAssetEntity>()
        val virtual = mutableListOf<VirtualAssetEntity>()
        val wishes = mutableListOf<WishlistItemEntity>()
        CSVParser(StringReader(text), CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setIgnoreEmptyLines(true).build()).use { parser ->
            val missing = headers(module).filterNot { it in parser.headerNames }
            require(missing.isEmpty()) { "CSV 缺少表头：${missing.joinToString()}" }
            parser.forEach { record ->
                try {
                    when (module) {
                        CsvModule.ACCOUNTS -> accounts += record.toAccount()
                        CsvModule.TRANSACTIONS -> transactions += record.toTransaction(existing.accounts, existing.categories)
                        CsvModule.PHYSICAL_ASSETS -> physical += record.toPhysical()
                        CsvModule.VIRTUAL_ASSETS -> virtual += record.toVirtual()
                        CsvModule.WISHLIST -> wishes += record.toWishlist()
                    }
                } catch (error: Exception) {
                    errors += "第 ${record.recordNumber + 1} 行：${error.message ?: "格式错误"}"
                }
            }
        }
        when (module) {
            CsvModule.ACCOUNTS -> validateNewIds(accounts.map { it.id }, existing.accounts.map { it.id }.toSet(), "账户", errors)
            CsvModule.TRANSACTIONS -> {
                validateNewIds(transactions.map { it.id }, existing.transactions.map { it.id }.toSet(), "流水", errors)
                validateTransfers(transactions, errors)
            }
            CsvModule.PHYSICAL_ASSETS -> {
                validateNewIds(physical.map { it.id }, emptySet(), "资产", errors)
                val transactionIds = existing.transactions.map { it.id }.toSet()
                val adjusted = physical.map {
                    if (it.purchaseTransactionId != null && it.purchaseTransactionId !in transactionIds) {
                        warnings += "资产 ${it.name} 的购买流水在当前账本不存在，已作为独立档案导入"
                        it.copy(purchaseTransactionId = null)
                    } else it
                }
                physical.clear(); physical += adjusted
            }
            CsvModule.VIRTUAL_ASSETS -> {
                validateNewIds(virtual.map { it.id }, emptySet(), "虚拟资产", errors)
                val adjusted = virtual.map {
                    if (it.renewalRuleId != null && it.renewalRuleId !in existing.ruleIds) {
                        warnings += "订阅 ${it.name} 未导入周期规则，已设为暂停；完整迁移请使用备份"
                        it.copy(renewalRuleId = null, active = false)
                    } else it
                }
                virtual.clear(); virtual += adjusted
            }
            CsvModule.WISHLIST -> {
                validateNewIds(wishes.map { it.id }, emptySet(), "愿望", errors)
                val transactionIds = existing.transactions.map { it.id }.toSet()
                val adjusted = wishes.map {
                    var row = it
                    if (row.purchaseTransactionId != null && row.purchaseTransactionId !in transactionIds) row = row.copy(purchaseTransactionId = null)
                    if (row.physicalAssetId != null && row.physicalAssetId !in existing.physicalIds) row = row.copy(physicalAssetId = null)
                    row
                }
                wishes.clear(); wishes += adjusted
            }
        }
        CsvPreview(module, accounts, transactions, physical, virtual, wishes, errors, warnings.distinct())
    }

    suspend fun commit(preview: CsvPreview): Int = withContext(Dispatchers.IO) {
        require(preview.errors.isEmpty()) { "请先修正 CSV 错误" }
        require(preview.rowCount > 0) { "CSV 没有可导入的数据" }
        database.withTransaction {
            when (preview.module) {
                CsvModule.ACCOUNTS -> dao.insertAccounts(preview.accounts)
                CsvModule.TRANSACTIONS -> {
                    dao.insertTransactions(preview.transactions)
                    val allTransactions = dao.transactions()
                    preview.transactions.map { it.accountId }.toSet().forEach { accountId ->
                        val account = accountDao.get(accountId) ?: error("账户不存在")
                        val recalculated = allTransactions.filter { it.accountId == accountId }
                            .fold(account.openingBalanceCents) { balance, transaction ->
                                val delta = when (transaction.type) {
                                    TransactionType.INCOME, TransactionType.TRANSFER_IN -> transaction.amountCents
                                    TransactionType.EXPENSE, TransactionType.TRANSFER_OUT -> -transaction.amountCents
                                }
                                Math.addExact(balance, delta)
                            }
                        accountDao.update(account.copy(balanceCents = recalculated))
                    }
                }
                CsvModule.PHYSICAL_ASSETS -> dao.insertPhysicalAssets(preview.physicalAssets)
                CsvModule.VIRTUAL_ASSETS -> dao.insertVirtualAssets(preview.virtualAssets)
                CsvModule.WISHLIST -> dao.insertWishlistItems(preview.wishlistItems)
            }
        }
        preview.rowCount
    }

    private fun CSVRecord.toAccount(): AccountEntity {
        val id = text("id").ifBlank { UUID.randomUUID().toString() }
        return AccountEntity(
            id, required("name"), enumValue("type"), Money.parse(text("opening_balance").ifBlank { "0" }, true),
            Money.parse(text("balance").ifBlank { "0" }, true), text("color").ifBlank { null }?.toInt() ?: 0xFF527A6C.toInt(),
            boolean("archived"), text("created_at").ifBlank { System.currentTimeMillis().toString() }.toLong(),
        )
    }

    private fun CSVRecord.toTransaction(accounts: List<AccountEntity>, categories: List<CategoryEntity>): TransactionEntity {
        val type = enumValue<TransactionType>("type")
        val accountIdText = text("account_id")
        val account = accounts.firstOrNull { it.id == accountIdText }
            ?: accounts.firstOrNull { it.name == text("account_name") }
            ?: throw IllegalArgumentException("找不到账户")
        val categoryIdText = text("category_id")
        val category = if (type == TransactionType.TRANSFER_IN || type == TransactionType.TRANSFER_OUT) null else {
            val found = categories.firstOrNull { it.id == categoryIdText }
                ?: categories.firstOrNull { it.name == text("category_name") }
                ?: throw IllegalArgumentException("找不到分类")
            require(found.kind == CategoryKind.BOTH || (type == TransactionType.EXPENSE && found.kind == CategoryKind.EXPENSE) ||
                (type == TransactionType.INCOME && found.kind == CategoryKind.INCOME)) { "分类类型不匹配" }
            found
        }
        val now = System.currentTimeMillis()
        return TransactionEntity(
            text("id").ifBlank { UUID.randomUUID().toString() }, type, Money.parsePositive(required("amount")), account.id,
            category?.id, dateEpoch("date"), text("note"), text("transfer_group_id").ifBlank { null },
            text("source_type").ifBlank { null }, text("source_id").ifBlank { null }, text("source_key").ifBlank { null },
            text("created_at").ifBlank { now.toString() }.toLong(), text("updated_at").ifBlank { now.toString() }.toLong(),
        )
    }

    private fun CSVRecord.toPhysical(): PhysicalAssetEntity = PhysicalAssetEntity(
        text("id").ifBlank { UUID.randomUUID().toString() }, required("name"), Money.parsePositive(required("price")), text("category"),
        dateEpoch("purchased_date"), optionalDate("warranty_date"), enumValue("cost_mode"), text("usage_unit").ifBlank { "次" },
        text("used_quantity").ifBlank { "0" }.toDouble(), text("total_quantity").ifBlank { null }?.toDouble(),
        text("target_cost").ifBlank { null }?.let(Money::parsePositive), optionalDate("target_date"), enumValue("status"),
        text("sold_price").ifBlank { null }?.let { Money.parse(it) }, optionalDate("sold_date"), text("note"),
        text("purchase_transaction_id").ifBlank { null }, text("wishlist_id").ifBlank { null },
    )

    private fun CSVRecord.toVirtual(): VirtualAssetEntity = VirtualAssetEntity(
        text("id").ifBlank { UUID.randomUUID().toString() }, required("name"), enumValue("type"), text("category"),
        Money.parse(text("amount").ifBlank { "0" }), Money.parse(text("balance").ifBlank { "0" }),
        text("frequency").ifBlank { null }?.let { runCatching { RecurrenceFrequency.valueOf(it) }.getOrElse { throw IllegalArgumentException("无效周期") } },
        optionalDate("next_renewal_date"), text("renewal_rule_id").ifBlank { null }, boolean("active"), text("note"), dateEpoch("created_date"),
    )

    private fun CSVRecord.toWishlist(): WishlistItemEntity = WishlistItemEntity(
        text("id").ifBlank { UUID.randomUUID().toString() }, required("name"), Money.parsePositive(required("target_price")),
        text("category"), text("note"), dateEpoch("created_date"), boolean("purchased"), optionalDate("purchased_date"),
        text("purchase_transaction_id").ifBlank { null }, text("physical_asset_id").ifBlank { null },
    )

    private fun readText(uri: Uri): String {
        val input = requireNotNull(context.contentResolver.openInputStream(uri)) { "无法打开 CSV 文件" }
        val bytes = input.buffered().use { source ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0
            while (true) {
                val count = source.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_CSV_BYTES) { "CSV 文件不能超过 16 MB" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        return bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
    }

    companion object { private const val MAX_CSV_BYTES = 16 * 1024 * 1024 }
}

private data class CsvSnapshot(
    val accounts: List<AccountEntity>, val categories: List<CategoryEntity>, val transactions: List<TransactionEntity>,
    val physicalAssets: List<PhysicalAssetEntity>, val virtualAssets: List<VirtualAssetEntity>, val wishlist: List<WishlistItemEntity>,
)

private data class CsvReferences(
    val accounts: List<AccountEntity>, val categories: List<CategoryEntity>, val transactions: List<TransactionEntity>,
    val ruleIds: Set<String>, val physicalIds: Set<String>, val wishlistIds: Set<String>,
)

private fun CSVRecord.text(name: String): String = get(name) ?: ""
private fun CSVRecord.required(name: String): String = text(name).trim().also { require(it.isNotEmpty()) { "$name 不能为空" } }
private inline fun <reified T : Enum<T>> CSVRecord.enumValue(name: String): T =
    runCatching { enumValueOf<T>(required(name)) }.getOrElse { throw IllegalArgumentException("$name 值无效") }
private fun CSVRecord.boolean(name: String): Boolean = when (text(name).trim().lowercase()) {
    "", "0", "false", "否" -> false
    "1", "true", "是" -> true
    else -> throw IllegalArgumentException("$name 布尔值无效")
}
private fun CSVRecord.dateEpoch(name: String): Long = LocalDate.parse(required(name)).toEpochDay()
private fun CSVRecord.optionalDate(name: String): Long? = text(name).ifBlank { null }?.let { LocalDate.parse(it).toEpochDay() }
private fun day(value: Long): String = LocalDate.ofEpochDay(value).toString()

private fun validateNewIds(ids: List<String>, existing: Set<String>, label: String, errors: MutableList<String>) {
    val duplicates = ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
    if (duplicates.isNotEmpty()) errors += "$label ID 在文件内重复：${duplicates.take(3).joinToString()}"
    val conflicts = ids.filter { it in existing }
    if (conflicts.isNotEmpty()) errors += "$label ID 已存在，追加导入不会覆盖：${conflicts.take(3).joinToString()}"
}

private fun validateTransfers(rows: List<TransactionEntity>, errors: MutableList<String>) {
    rows.filter { it.type == TransactionType.TRANSFER_IN || it.type == TransactionType.TRANSFER_OUT }
        .groupBy { it.transferGroupId }.forEach { (group, pair) ->
            if (group == null || pair.size != 2 || pair.map { it.type }.toSet() != setOf(TransactionType.TRANSFER_IN, TransactionType.TRANSFER_OUT) ||
                pair.map { it.amountCents }.distinct().size != 1 || pair.map { it.accountId }.distinct().size != 2
            ) errors += "转账组 ${group ?: "空"} 必须包含同金额、不同账户的转入转出两条流水"
        }
}

private fun headers(module: CsvModule): Array<String> = when (module) {
    CsvModule.ACCOUNTS -> arrayOf("id", "name", "type", "opening_balance", "balance", "color", "archived", "created_at")
    CsvModule.TRANSACTIONS -> arrayOf("id", "type", "amount", "account_id", "account_name", "category_id", "category_name", "date", "note", "transfer_group_id", "source_type", "source_id", "source_key", "created_at", "updated_at")
    CsvModule.PHYSICAL_ASSETS -> arrayOf("id", "name", "price", "category", "purchased_date", "warranty_date", "cost_mode", "usage_unit", "used_quantity", "total_quantity", "target_cost", "target_date", "status", "sold_price", "sold_date", "note", "purchase_transaction_id", "wishlist_id")
    CsvModule.VIRTUAL_ASSETS -> arrayOf("id", "name", "type", "category", "amount", "balance", "frequency", "next_renewal_date", "renewal_rule_id", "active", "note", "created_date")
    CsvModule.WISHLIST -> arrayOf("id", "name", "target_price", "category", "note", "created_date", "purchased", "purchased_date", "purchase_transaction_id", "physical_asset_id")
}
