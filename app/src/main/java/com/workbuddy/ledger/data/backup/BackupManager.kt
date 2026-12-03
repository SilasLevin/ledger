package com.workbuddy.ledger.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.workbuddy.ledger.core.datastore.SettingsRepository
import com.workbuddy.ledger.core.datastore.ThemeMode
import com.workbuddy.ledger.core.database.BackupDao
import com.workbuddy.ledger.core.database.LedgerDatabase
import com.workbuddy.ledger.domain.model.TransactionType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: LedgerDatabase,
    private val dao: BackupDao,
    private val settingsRepository: SettingsRepository,
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun export(uri: Uri): Int = withContext(Dispatchers.IO) {
        val preferences = settingsRepository.preferences.first()
        val data = database.withTransaction {
            BackupData(
                onboarded = preferences.onboarded,
                themeMode = preferences.themeMode.name,
                accounts = dao.accounts(),
                categories = dao.categories(),
                transactions = dao.transactions(),
                budgets = dao.budgets(),
                recurringRules = dao.recurringRules(),
                recurringExecutions = dao.recurringExecutions(),
                physicalAssets = dao.physicalAssets(),
                assetUsages = dao.assetUsages(),
                virtualAssets = dao.virtualAssets(),
                storedValueEntries = dao.storedValueEntries(),
                wishlistItems = dao.wishlistItems(),
            )
        }
        val dataBytes = json.encodeToString(data).toByteArray(Charsets.UTF_8)
        val manifest = BackupManifest(
            appVersion = "1.0.0",
            createdAt = System.currentTimeMillis(),
            dataSha256 = dataBytes.sha256(),
        )
        val temp = File.createTempFile("ledger-backup-", ".zip", context.cacheDir)
        try {
            ZipOutputStream(temp.outputStream().buffered()).use { zip ->
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("data.json"))
                zip.write(dataBytes)
                zip.closeEntry()
            }
            val output = requireNotNull(context.contentResolver.openOutputStream(uri, "w")) { "无法打开备份文件" }
            output.buffered().use { target -> temp.inputStream().buffered().use { it.copyTo(target) } }
        } finally {
            temp.delete()
        }
        data.totalRecords
    }

    suspend fun preview(uri: Uri): BackupPreview = withContext(Dispatchers.IO) {
        val input = requireNotNull(context.contentResolver.openInputStream(uri)) { "无法打开备份文件" }
        var manifestBytes: ByteArray? = null
        var dataBytes: ByteArray? = null
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    when (entry.name) {
                        "manifest.json" -> manifestBytes = zip.readLimited(MAX_ENTRY_BYTES)
                        "data.json" -> dataBytes = zip.readLimited(MAX_ENTRY_BYTES)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val manifest = json.decodeFromString<BackupManifest>(
            requireNotNull(manifestBytes) { "备份缺少 manifest.json" }.toString(Charsets.UTF_8),
        )
        val bytes = requireNotNull(dataBytes) { "备份缺少 data.json" }
        require(manifest.formatVersion == BACKUP_FORMAT_VERSION) { "不支持的备份格式版本 ${manifest.formatVersion}" }
        require(manifest.databaseVersion <= 1) { "备份来自更新版本的数据库" }
        require(manifest.dataSha256.equals(bytes.sha256(), ignoreCase = true)) { "备份校验失败，文件可能已损坏" }
        val data = json.decodeFromString<BackupData>(bytes.toString(Charsets.UTF_8))
        validate(data)
        BackupPreview(manifest, data)
    }

    suspend fun restore(preview: BackupPreview) = withContext(Dispatchers.IO) {
        validate(preview.data)
        val data = preview.data
        database.withTransaction {
            dao.clearRecurringExecutions()
            dao.clearStoredValueEntries()
            dao.clearAssetUsages()
            dao.clearTransactions()
            dao.clearBudgets()
            dao.clearRecurringRules()
            dao.clearPhysicalAssets()
            dao.clearVirtualAssets()
            dao.clearWishlistItems()
            dao.clearCategories()
            dao.clearAccounts()

            dao.insertAccounts(data.accounts)
            dao.insertCategories(data.categories)
            dao.insertTransactions(data.transactions)
            dao.insertBudgets(data.budgets)
            dao.insertRecurringRules(data.recurringRules)
            dao.insertRecurringExecutions(data.recurringExecutions)
            dao.insertPhysicalAssets(data.physicalAssets)
            dao.insertAssetUsages(data.assetUsages)
            dao.insertVirtualAssets(data.virtualAssets)
            dao.insertStoredValueEntries(data.storedValueEntries)
            dao.insertWishlistItems(data.wishlistItems)
        }
        settingsRepository.setOnboarded(data.onboarded)
        settingsRepository.setThemeMode(runCatching { ThemeMode.valueOf(data.themeMode) }.getOrDefault(ThemeMode.SYSTEM))
    }

    private fun validate(data: BackupData) {
        require(data.accounts.map { it.id }.unique("账户 ID"))
        require(data.categories.map { it.id }.unique("分类 ID"))
        require(data.transactions.map { it.id }.unique("流水 ID"))
        require(data.transactions.all { it.amountCents > 0 }) { "备份含无效流水金额" }
        val accountIds = data.accounts.map { it.id }.toSet()
        val categoryIds = data.categories.map { it.id }.toSet()
        val transactionIds = data.transactions.map { it.id }.toSet()
        val ruleIds = data.recurringRules.map { it.id }.toSet()
        val physicalIds = data.physicalAssets.map { it.id }.toSet()
        val virtualIds = data.virtualAssets.map { it.id }.toSet()
        require(data.transactions.all { it.accountId in accountIds && (it.categoryId == null || it.categoryId in categoryIds) }) {
            "备份中的流水引用了不存在的账户或分类"
        }
        require(data.recurringRules.all { it.accountId in accountIds && it.categoryId in categoryIds }) { "周期规则引用无效" }
        require(data.recurringExecutions.all { it.ruleId in ruleIds && it.transactionId in transactionIds }) { "周期执行记录引用无效" }
        require(data.physicalAssets.all { it.purchaseTransactionId == null || it.purchaseTransactionId in transactionIds }) { "资产购买流水引用无效" }
        require(data.assetUsages.all { it.assetId in physicalIds && it.quantity > 0 }) { "资产使用记录引用无效" }
        require(data.virtualAssets.all { it.renewalRuleId == null || it.renewalRuleId in ruleIds }) { "订阅周期规则引用无效" }
        require(data.storedValueEntries.all {
            it.assetId in virtualIds && it.amountCents > 0 && (it.transactionId == null || it.transactionId in transactionIds)
        }) { "储值记录引用无效" }
        require(data.wishlistItems.all {
            (it.purchaseTransactionId == null || it.purchaseTransactionId in transactionIds) &&
                (it.physicalAssetId == null || it.physicalAssetId in physicalIds)
        }) { "愿望清单引用无效" }

        val balances = data.accounts.associate { it.id to it.openingBalanceCents }.toMutableMap()
        data.transactions.forEach { transaction ->
            val delta = when (transaction.type) {
                TransactionType.INCOME, TransactionType.TRANSFER_IN -> transaction.amountCents
                TransactionType.EXPENSE, TransactionType.TRANSFER_OUT -> -transaction.amountCents
            }
            balances[transaction.accountId] = Math.addExact(balances.getValue(transaction.accountId), delta)
        }
        require(data.accounts.all { balances[it.id] == it.balanceCents }) { "账户余额与流水不一致，备份未通过校验" }
    }

    private fun List<String>.unique(label: String): Boolean {
        require(size == toSet().size) { "$label 重复" }
        return true
    }

    companion object { private const val MAX_ENTRY_BYTES = 64 * 1024 * 1024 }
}

private fun InputStream.readLimited(maxBytes: Int): ByteArray {
    val output = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        total += count
        require(total <= maxBytes) { "备份文件过大" }
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

private fun ByteArray.sha256(): String = MessageDigest.getInstance("SHA-256").digest(this)
    .joinToString("") { "%02x".format(it) }
