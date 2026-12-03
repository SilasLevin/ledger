package com.workbuddy.ledger.data.repository

import com.workbuddy.ledger.core.database.TransactionDao
import com.workbuddy.ledger.domain.model.TransactionRecord
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class StatisticsRepository @Inject constructor(
    private val transactionDao: TransactionDao,
) {
    fun observeRange(start: LocalDate, endExclusive: LocalDate): Flow<List<TransactionRecord>> =
        transactionDao.observeRange(start.toEpochDay(), endExclusive.toEpochDay())
            .map { rows -> rows.map { it.toModel() } }
}
