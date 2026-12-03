package com.workbuddy.ledger.feature.assets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workbuddy.ledger.data.repository.AssetRepository
import com.workbuddy.ledger.data.repository.LedgerRepository
import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.PhysicalAsset
import com.workbuddy.ledger.domain.model.PhysicalAssetInput
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import com.workbuddy.ledger.domain.model.VirtualAsset
import com.workbuddy.ledger.domain.model.WishlistItem
import com.workbuddy.ledger.feature.ledger.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AssetsUiState(
    val physicalAssets: List<PhysicalAsset> = emptyList(),
    val virtualAssets: List<VirtualAsset> = emptyList(),
    val wishlist: List<WishlistItem> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
)

@HiltViewModel
class AssetsViewModel @Inject constructor(
    private val repository: AssetRepository,
    private val ledgerRepository: LedgerRepository,
) : ViewModel() {
    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    val state: StateFlow<AssetsUiState> = combine(
        repository.physicalAssets,
        repository.virtualAssets,
        repository.wishlist,
        ledgerRepository.accounts,
        ledgerRepository.categories,
    ) { physical, virtual, wishes, accounts, categories ->
        AssetsUiState(physical, virtual, wishes, accounts, categories)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AssetsUiState())

    fun observeUsages(id: String) = repository.observeUsages(id)
    fun observeStoredValueEntries(id: String) = repository.observeStoredValueEntries(id)

    fun savePhysical(existing: PhysicalAsset?, input: PhysicalAssetInput, onSuccess: () -> Unit) =
        perform("资产已保存，并同步生成关联支出", onSuccess) {
            if (existing == null) repository.createPhysicalAsset(input) else repository.updatePhysicalAsset(existing.id, input)
        }

    fun addUsage(id: String, quantity: Double, date: LocalDate, note: String, onSuccess: () -> Unit) =
        perform("使用记录已添加", onSuccess) { repository.addUsage(id, quantity, date, note) }

    fun markSold(id: String, date: LocalDate, price: String, onSuccess: () -> Unit) =
        perform("资产已标记为售出", onSuccess) { repository.markSold(id, date, price) }

    fun markRetired(id: String, onSuccess: () -> Unit) = perform("资产已退役", onSuccess) {
        repository.markRetired(id)
    }

    fun deletePhysical(id: String, onSuccess: () -> Unit) = perform("资产已删除", onSuccess) {
        repository.deletePhysicalAsset(id)
    }

    fun createStoredValue(name: String, category: String, note: String, onSuccess: () -> Unit) =
        perform("储值账户已创建", onSuccess) { repository.createStoredValue(name, category, note) }

    fun createSubscription(
        name: String, amount: String, category: String, firstPayment: LocalDate,
        frequency: RecurrenceFrequency, accountId: String, categoryId: String, note: String,
        onSuccess: () -> Unit,
    ) = perform("订阅已创建，首期支出已入账", onSuccess) {
        repository.createSubscription(name, amount, category, firstPayment, frequency, accountId, categoryId, note)
    }

    fun setSubscriptionActive(id: String, active: Boolean) = perform(if (active) "订阅已恢复" else "订阅已暂停") {
        repository.setSubscriptionActive(id, active)
    }

    fun topUp(
        id: String, amount: String, accountId: String, categoryId: String, date: LocalDate,
        note: String, onSuccess: () -> Unit,
    ) = perform("充值成功，支出已同步入账", onSuccess) {
        repository.topUpStoredValue(id, amount, accountId, categoryId, date, note)
    }

    fun consume(id: String, amount: String, date: LocalDate, note: String, onSuccess: () -> Unit) =
        perform("消费已记录，仅扣减储值余额", onSuccess) { repository.consumeStoredValue(id, amount, date, note) }

    fun deleteVirtual(id: String, onSuccess: () -> Unit) = perform("记录已删除，历史流水保留", onSuccess) {
        repository.deleteVirtualAsset(id)
    }

    fun createWishlist(name: String, price: String, category: String, note: String, onSuccess: () -> Unit) =
        perform("愿望已加入清单", onSuccess) { repository.createWishlist(name, price, category, note) }

    fun updateWishlist(id: String, name: String, price: String, category: String, note: String, onSuccess: () -> Unit) =
        perform("愿望已更新", onSuccess) { repository.updateWishlist(id, name, price, category, note) }

    fun purchaseWishlist(
        id: String, accountId: String, categoryId: String, date: LocalDate,
        convertToAsset: Boolean, onSuccess: () -> Unit,
    ) = perform("愿望已实现，购买支出已入账", onSuccess) {
        repository.purchaseWishlist(id, accountId, categoryId, date, convertToAsset)
    }

    fun deleteWishlist(id: String, onSuccess: () -> Unit) = perform("愿望已删除", onSuccess) {
        repository.deleteWishlist(id)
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
