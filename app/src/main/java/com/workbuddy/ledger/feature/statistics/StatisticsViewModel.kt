package com.workbuddy.ledger.feature.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workbuddy.ledger.data.repository.LedgerRepository
import com.workbuddy.ledger.data.repository.StatisticsRepository
import com.workbuddy.ledger.data.repository.toModel
import com.workbuddy.ledger.domain.model.StatisticsData
import com.workbuddy.ledger.domain.model.StatisticsPeriod
import com.workbuddy.ledger.domain.model.TransactionType
import com.workbuddy.ledger.domain.usecase.StatisticsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

private data class StatsFilter(
    val period: StatisticsPeriod = StatisticsPeriod.MONTH,
    val anchor: YearMonth = YearMonth.now(),
    val categoryType: TransactionType = TransactionType.EXPENSE,
)

private data class StatsRange(
    val currentStart: LocalDate,
    val currentEnd: LocalDate,
    val previousStart: LocalDate,
    val previousEnd: LocalDate,
)

private data class RawStatistics(
    val filter: StatsFilter,
    val current: List<com.workbuddy.ledger.domain.model.TransactionRecord>,
    val previous: List<com.workbuddy.ledger.domain.model.TransactionRecord>,
)

data class StatisticsUiState(
    val period: StatisticsPeriod = StatisticsPeriod.MONTH,
    val anchor: YearMonth = YearMonth.now(),
    val categoryType: TransactionType = TransactionType.EXPENSE,
    val data: StatisticsData = StatisticsData(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val statisticsRepository: StatisticsRepository,
    private val ledgerRepository: LedgerRepository,
) : ViewModel() {
    private val filter = MutableStateFlow(StatsFilter())
    private val raw = filter.flatMapLatest { currentFilter ->
        val range = currentFilter.range()
        combine(
            statisticsRepository.observeRange(range.currentStart, range.currentEnd),
            statisticsRepository.observeRange(range.previousStart, range.previousEnd),
        ) { current, previous -> RawStatistics(currentFilter, current, previous) }
    }

    val state: StateFlow<StatisticsUiState> = combine(
        raw,
        ledgerRepository.accounts,
        ledgerRepository.categories,
    ) { rawStats, accounts, categories ->
        StatisticsUiState(
            period = rawStats.filter.period,
            anchor = rawStats.filter.anchor,
            categoryType = rawStats.filter.categoryType,
            data = StatisticsCalculator.calculate(
                period = rawStats.filter.period,
                anchor = rawStats.filter.anchor,
                current = rawStats.current,
                previous = rawStats.previous,
                categoryType = rawStats.filter.categoryType,
                categories = categories,
                accounts = accounts,
            ),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatisticsUiState())

    fun setPeriod(period: StatisticsPeriod) { filter.value = filter.value.copy(period = period) }
    fun setCategoryType(type: TransactionType) { filter.value = filter.value.copy(categoryType = type) }
    fun previous() {
        filter.value = filter.value.copy(
            anchor = if (filter.value.period == StatisticsPeriod.MONTH) filter.value.anchor.minusMonths(1)
            else filter.value.anchor.minusYears(1),
        )
    }
    fun next() {
        filter.value = filter.value.copy(
            anchor = if (filter.value.period == StatisticsPeriod.MONTH) filter.value.anchor.plusMonths(1)
            else filter.value.anchor.plusYears(1),
        )
    }

    private fun StatsFilter.range(): StatsRange = when (period) {
        StatisticsPeriod.MONTH -> StatsRange(
            anchor.atDay(1), anchor.plusMonths(1).atDay(1),
            anchor.minusMonths(1).atDay(1), anchor.atDay(1),
        )
        StatisticsPeriod.YEAR -> StatsRange(
            anchor.atDay(1), anchor.plusYears(1).atDay(1),
            anchor.minusYears(1).atDay(1), anchor.atDay(1),
        )
    }
}
