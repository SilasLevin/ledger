package com.workbuddy.ledger.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.workbuddy.ledger.core.database.LedgerDatabase
import com.workbuddy.ledger.domain.model.AccountType
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import com.workbuddy.ledger.domain.model.RuleKind
import com.workbuddy.ledger.domain.model.TransactionType
import com.workbuddy.ledger.domain.model.VirtualAssetType
import com.workbuddy.ledger.domain.usecase.RecurringProcessor
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LedgerIntegrationTest {
    private lateinit var database: LedgerDatabase
    private lateinit var ledger: LedgerRepository
    private lateinit var planning: PlanningRepository
    private lateinit var assets: AssetRepository
    private lateinit var processor: RecurringProcessor
    private var accountId = ""
    private var categoryId = ""

    @Before fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).allowMainThreadQueries().build()
        ledger = LedgerRepository(database, database.accountDao(), database.categoryDao(), database.transactionDao())
        planning = PlanningRepository(database.budgetDao(), database.recurringDao())
        assets = AssetRepository(database, database.physicalAssetDao(), database.virtualAssetDao(), database.wishlistDao(), ledger, planning)
        processor = RecurringProcessor(database, database.recurringDao(), ledger, database.virtualAssetDao())
        accountId = ledger.createAccount("测试账户", AccountType.BANK, "1000").id
        categoryId = ledger.createCategory("测试支出", CategoryKind.EXPENSE).id
    }

    @After fun tearDown() { database.close() }

    @Test fun recurringProcessingIsIdempotentAndPreservesDeletionMarker() = runTest {
        val today = LocalDate.of(2026, 12, 3)
        val rule = planning.createRule(
            "月租", RuleKind.BILL, TransactionType.EXPENSE, "100", accountId, categoryId,
            RecurrenceFrequency.MONTHLY, 1, today, null, true, "",
        )
        processor.processDue(today)
        processor.processDue(today)
        assertEquals(90000L, database.accountDao().get(accountId)!!.balanceCents)
        val transactions = database.backupDao().transactions()
        assertEquals(1, transactions.size)
        ledger.deleteTransaction(transactions.single().id)
        processor.processDue(today)
        assertEquals(0, database.backupDao().transactions().size)
        assertEquals(1, database.backupDao().recurringExecutions().size)
        assertNotNull(database.recurringDao().getRule(rule.id))
    }

    @Test fun wishlistConversionReusesPurchaseTransaction() = runTest {
        val wish = assets.createWishlist("相机", "250", "数码", "")
        assets.purchaseWishlist(wish.id, accountId, categoryId, LocalDate.of(2026, 12, 3), true)
        val updatedWish = database.wishlistDao().get(wish.id)!!
        val physical = database.physicalAssetDao().get(updatedWish.physicalAssetId!!)!!
        assertEquals(updatedWish.purchaseTransactionId, physical.purchaseTransactionId)
        assertEquals(1, database.backupDao().transactions().size)
        assertEquals(75000L, database.accountDao().get(accountId)!!.balanceCents)
        assets.deletePhysicalAsset(physical.id)
        assertEquals(1, database.backupDao().transactions().size)
    }

    @Test fun storedValueConsumptionDoesNotCreateSecondExpense() = runTest {
        val stored = assets.createStoredValue("交通卡", "出行", "")
        assets.topUpStoredValue(stored.id, "20", accountId, categoryId, LocalDate.of(2026, 12, 3), "")
        assets.consumeStoredValue(stored.id, "5", LocalDate.of(2026, 12, 3), "地铁")
        val current = database.virtualAssetDao().get(stored.id)!!
        assertEquals(VirtualAssetType.STORED_VALUE, current.type)
        assertEquals(1500L, current.balanceCents)
        assertEquals(2, database.backupDao().storedValueEntries().size)
        assertEquals(1, database.backupDao().transactions().size)
        assertEquals(98000L, database.accountDao().get(accountId)!!.balanceCents)
    }
}
