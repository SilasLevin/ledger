package com.workbuddy.ledger.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workbuddy.ledger.data.repository.LedgerRepository
import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.AccountType
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.feature.ledger.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ManagementUiState(
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val message: String? = null,
)

@HiltViewModel
class ManagementViewModel @Inject constructor(
    private val repository: LedgerRepository,
) : ViewModel() {
    private val message = MutableStateFlow<String?>(null)

    val state: StateFlow<ManagementUiState> = combine(
        repository.accounts,
        repository.categories,
        message,
    ) { accounts, categories, text -> ManagementUiState(accounts, categories, text) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ManagementUiState())

    fun saveAccount(
        existing: Account?,
        name: String,
        type: AccountType,
        openingBalance: String,
        onSuccess: () -> Unit,
    ) = perform("账户已保存", onSuccess) {
        if (existing == null) repository.createAccount(name, type, openingBalance)
        else repository.updateAccount(existing.id, name, type, openingBalance)
    }

    fun archiveAccount(id: String, onSuccess: () -> Unit) = perform("账户已归档", onSuccess) {
        repository.archiveAccount(id)
    }

    fun saveCategory(
        existing: Category?,
        name: String,
        kind: CategoryKind,
        onSuccess: () -> Unit,
    ) = perform("分类已保存", onSuccess) {
        if (existing == null) repository.createCategory(name, kind)
        else repository.updateCategory(existing.id, name, kind)
    }

    fun archiveCategory(id: String, onSuccess: () -> Unit) = perform("分类已删除", onSuccess) {
        repository.archiveCategory(id)
    }

    private fun perform(success: String, onSuccess: () -> Unit, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess {
                    message.value = success
                    onSuccess()
                }
                .onFailure { message.value = it.userMessage() }
        }
    }
}
