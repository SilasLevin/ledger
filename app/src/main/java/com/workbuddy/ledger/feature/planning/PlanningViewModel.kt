package com.workbuddy.ledger.feature.planning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workbuddy.ledger.data.repository.LedgerRepository
import com.workbuddy.ledger.data.repository.PlanningRepository
import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.Budget
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import com.workbuddy.ledger.domain.model.RecurringRule
import com.workbuddy.ledger.domain.model.RuleKind
import com.workbuddy.ledger.domain.model.TransactionRecord
import com.workbuddy.ledger.domain.model.TransactionType
import com.workbuddy.ledger.feature.ledger.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlanningUiState(
    val month: YearMonth = YearMonth.now(),
    val budgets: List<Budget> = emptyList(),
    val rules: List<RecurringRule> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val records: List<TransactionRecord> = emptyList(),
) {
    val expenses: List<TransactionRecord> get() = records.filter { it.type == TransactionType.EXPENSE }
    val totalSpent: Long get() = expenses.sumOf(TransactionRecord::amountCents)
    fun spentForCategory(categoryId: String): Long = expenses.filter { it.categoryId == categoryId }
        .sumOf(TransactionRecord::amountCents)
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlanningViewModel @Inject constructor(
    private val planningRepository: PlanningRepository,
    private val ledgerRepository: LedgerRepository,
) : ViewModel() {
    private val month = MutableStateFlow(YearMonth.now())
    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    val state: StateFlow<PlanningUiState> = combine(
        month.flatMapLatest(planningRepository::observeBudgets),
        planningRepository.rules,
        ledgerRepository.accounts,
        ledgerRepository.categories,
        month.flatMapLatest(ledgerRepository::observeMonth),
    ) { budgets, rules, accounts, categories, records ->
        PlanningUiState(month.value, budgets, rules, accounts, categories, records)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanningUiState())

    fun previousMonth() { month.value = month.value.minusMonths(1) }
    fun nextMonth() { month.value = month.value.plusMonths(1) }

    fun saveBudget(id: String?, categoryId: String?, amount: String, onSuccess: () -> Unit) =
        perform("预算已保存", onSuccess) { planningRepository.saveBudget(id, month.value, categoryId, amount) }

    fun deleteBudget(budget: Budget) = perform("预算已删除") { planningRepository.deleteBudget(budget) }

    fun createRule(
        title: String,
        kind: RuleKind,
        type: TransactionType,
        amount: String,
        accountId: String,
        categoryId: String,
        frequency: RecurrenceFrequency,
        interval: Int,
        startOn: LocalDate,
        endOn: LocalDate?,
        notify: Boolean,
        note: String,
        onSuccess: () -> Unit,
    ) = perform("周期规则已创建，到期将自动入账", onSuccess) {
        planningRepository.createRule(
            title, kind, type, amount, accountId, categoryId, frequency, interval,
            startOn, endOn, notify, note,
        )
    }

    fun setRuleEnabled(id: String, enabled: Boolean) = perform(if (enabled) "已启用自动入账" else "已暂停") {
        planningRepository.setRuleEnabled(id, enabled)
    }

    fun deleteRule(id: String) = perform("规则已删除，历史流水保持不变") {
        planningRepository.deleteRule(id)
    }

    private fun perform(success: String, onSuccess: () -> Unit = {}, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess {
                    _events.emit(success)
                    onSuccess()
                }
                .onFailure { _events.emit(it.userMessage()) }
        }
    }
}
