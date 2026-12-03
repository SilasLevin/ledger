package com.workbuddy.ledger.data.backup

import com.workbuddy.ledger.core.database.AccountEntity
import com.workbuddy.ledger.core.database.TransactionEntity
import com.workbuddy.ledger.domain.model.AccountType
import com.workbuddy.ledger.domain.model.TransactionType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupSerializationTest {
    @Test fun entitiesAndEnumsRoundTripThroughVersionedJson() {
        val account = AccountEntity("a", "账户", AccountType.BANK, 100, 100, 1, false, 1)
        val transaction = TransactionEntity("t", TransactionType.INCOME, 100, "a", null, 1, "备注", createdAt = 1, updatedAt = 1)
        val original = BackupData(true, "SYSTEM", accounts = listOf(account), transactions = listOf(transaction))
        val json = Json { ignoreUnknownKeys = true }
        val restored = json.decodeFromString<BackupData>(json.encodeToString(original))
        assertEquals(original, restored)
        assertEquals(2, restored.totalRecords)
    }
}
