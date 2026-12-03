package com.workbuddy.ledger.feature.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workbuddy.ledger.data.repository.LedgerRepository
import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.LedgerSummary
import com.workbuddy.ledger.domain.model.TransactionDraft
import com.workbuddy.ledger.domain.model.TransactionRecord
import com.workbuddy.ledger.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class LedgerFilter(
    val month: YearMonth = YearMonth.now(),
    val query: String = "",
    val accountId: String? = null,
    val categoryId: String? = null,
    val type: TransactionType? = null,
)

data class LedgerUiState(
    val month: YearMonth = YearMonth.now(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val transactions: List<TransactionRecord> = emptyList(),
    val summary: LedgerSummary = LedgerSummary(),
    val query: String = "",
    val selectedAccountId: String? = null,
    val selectedCategoryId: String? = null,
    val selectedType: TransactionType? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LedgerViewModel @Inject constructor(
    private val repository: LedgerRepository,
) : ViewModel() {
    private val filter = MutableStateFlow(LedgerFilter())
    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    private val transactions = filter.flatMapLatest { value ->
        repository.observeTransactions(
            month = value.month,
            query = value.query,
            accountId = value.accountId,
            categoryId = value.categoryId,
            type = value.type,
        )
    }
    private val summaries = filter.map { it.month }.distinctUntilChanged().flatMapLatest(repository::observeSummary)

    val uiState: StateFlow<LedgerUiState> = combine(
        repository.accounts,
        repository.categories,
        transactions,
        summaries,
        filter,
    ) { accounts, categories, records, summary, currentFilter ->
        LedgerUiState(
            month = currentFilter.month,
            accounts = accounts,
            categories = categories,
            transactions = records,
            summary = summary,
            query = currentFilter.query,
            selectedAccountId = currentFilter.accountId,
            selectedCategoryId = currentFilter.categoryId,
            selectedType = currentFilter.type,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LedgerUiState())

    fun previousMonth() = filter.updateValue { copy(month = month.minusMonths(1)) }
    fun nextMonth() = filter.updateValue { copy(month = month.plusMonths(1)) }
    fun setQuery(value: String) = filter.updateValue { copy(query = value) }
    fun selectAccount(id: String?) = filter.updateValue { copy(accountId = id) }
    fun selectCategory(id: String?) = filter.updateValue { copy(categoryId = id) }
    fun selectType(type: TransactionType?) = filter.updateValue { copy(type = type) }

    fun saveTransaction(id: String?, draft: TransactionDraft, onSuccess: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                if (id == null) repository.createTransaction(draft) else repository.updateTransaction(id, draft)
            }.onSuccess {
                _events.emit(if (id == null) "记账成功" else "流水已更新")
                onSuccess()
            }.onFailure { _events.emit(it.userMessage()) }
        }
    }

    fun deleteTransaction(record: TransactionRecord, onSuccess: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.deleteTransaction(record.id) }
                .onSuccess {
                    _events.emit("流水已删除")
                    onSuccess()
                }
                .onFailure { _events.emit(it.userMessage()) }
        }
    }
}

internal fun Throwable.userMessage(): String = message?.takeIf { it.isNotBlank() } ?: "操作失败，请稍后重试"

private inline fun <T> MutableStateFlow<T>.updateValue(transform: T.() -> T) {
    value = value.transform()
}
