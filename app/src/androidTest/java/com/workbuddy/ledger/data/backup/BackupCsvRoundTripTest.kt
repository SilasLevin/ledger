package com.workbuddy.ledger.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.workbuddy.ledger.core.datastore.SettingsRepository
import com.workbuddy.ledger.core.database.LedgerDatabase
import com.workbuddy.ledger.core.database.TransactionEntity
import com.workbuddy.ledger.data.csv.CsvManager
import com.workbuddy.ledger.data.csv.CsvModule
import com.workbuddy.ledger.data.repository.LedgerRepository
import com.workbuddy.ledger.domain.model.AccountType
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.TransactionDraft
import com.workbuddy.ledger.domain.model.TransactionType
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupCsvRoundTripTest {
    @Test fun fullBackupRestoresTransactionsAndBalances() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).allowMainThreadQueries().build()
        val ledger = LedgerRepository(database, database.accountDao(), database.categoryDao(), database.transactionDao())
        val file = File(context.cacheDir, "backup-${UUID.randomUUID()}.zip")
        try {
            val account = ledger.createAccount("账户", AccountType.BANK, "100")
            val category = ledger.createCategory("餐饮", CategoryKind.EXPENSE)
            val transactionId = ledger.createTransaction(
                TransactionDraft(TransactionType.EXPENSE, "12.34", account.id, categoryId = category.id, occurredOn = LocalDate.of(2026, 12, 3)),
            )
            val settings = SettingsRepository(context)
            settings.setOnboarded(true)
            val manager = BackupManager(context, database, database.backupDao(), settings)
            assertTrue(manager.export(Uri.fromFile(file)) > 0)
            ledger.deleteTransaction(transactionId)
            assertEquals(0, database.backupDao().transactions().size)
            val preview = manager.preview(Uri.fromFile(file))
            manager.restore(preview)
            assertEquals(1, database.backupDao().transactions().size)
            assertEquals(8766L, database.accountDao().get(account.id)!!.balanceCents)
        } finally {
            file.delete()
            database.close()
        }
    }

    @Test fun transactionCsvRoundTripReappliesBalanceOnce() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).allowMainThreadQueries().build()
        val target = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).allowMainThreadQueries().build()
        val file = File(context.cacheDir, "transactions-${UUID.randomUUID()}.csv")
        try {
            val sourceLedger = LedgerRepository(source, source.accountDao(), source.categoryDao(), source.transactionDao())
            val account = sourceLedger.createAccount("账户", AccountType.BANK, "100")
            val category = sourceLedger.createCategory("餐饮", CategoryKind.EXPENSE)
            sourceLedger.createTransaction(
                TransactionDraft(TransactionType.EXPENSE, "12.34", account.id, categoryId = category.id, occurredOn = LocalDate.of(2026, 12, 3)),
            )
            CsvManager(context, source, source.backupDao(), source.accountDao()).export(CsvModule.TRANSACTIONS, Uri.fromFile(file))

            target.accountDao().insert(source.accountDao().get(account.id)!!.copy(balanceCents = 10000))
            target.categoryDao().insert(source.categoryDao().get(category.id)!!)
            val targetManager = CsvManager(context, target, target.backupDao(), target.accountDao())
            val preview = targetManager.preview(CsvModule.TRANSACTIONS, Uri.fromFile(file))
            assertTrue(preview.errors.isEmpty())
            assertEquals(1, targetManager.commit(preview))
            assertEquals(1, target.backupDao().transactions().size)
            assertEquals(8766L, target.accountDao().get(account.id)!!.balanceCents)
        } finally {
            file.delete()
            source.close()
            target.close()
        }
    }
}
