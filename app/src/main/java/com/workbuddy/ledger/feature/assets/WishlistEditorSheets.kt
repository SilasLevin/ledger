package com.workbuddy.ledger.feature.assets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.core.ui.components.FormDateField
import com.workbuddy.ledger.core.ui.components.FormSelectionField
import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.WishlistItem
import java.time.LocalDate

@Composable
fun WishlistEditorDialog(
    existing: WishlistItem?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var price by remember(existing?.id) { mutableStateOf(existing?.targetPriceCents?.let(Money::toInput) ?: "") }
    var category by remember(existing?.id) { mutableStateOf(existing?.category.orEmpty()) }
    var note by remember(existing?.id) { mutableStateOf(existing?.note.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "添加愿望" else "编辑愿望") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("想要什么") }, singleLine = true)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = price, onValueChange = { price = it }, label = { Text("目标价格") }, prefix = { Text("¥ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("分类（可选）") }, singleLine = true)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("备注（可选）") })
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, price, category, note) }, enabled = name.isNotBlank() && price.isNotBlank()) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseWishlistSheet(
    item: WishlistItem,
    accounts: List<Account>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onPurchase: (String, String, LocalDate, Boolean) -> Unit,
) {
    val activeAccounts = accounts.filter { !it.archived }
    val expenseCategories = categories.filter { !it.archived && it.kind != CategoryKind.INCOME }
    var accountId by remember { mutableStateOf(activeAccounts.firstOrNull()?.id.orEmpty()) }
    var categoryId by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var convert by remember { mutableStateOf(true) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                .navigationBarsPadding().padding(horizontal = 22.dp),
        ) {
            Text("实现愿望", style = MaterialTheme.typography.headlineSmall)
            Text("${item.name} · ${Money.format(item.targetPriceCents, true)}", color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(18.dp))
            FormSelectionField(
                "付款账户", activeAccounts.firstOrNull { it.id == accountId }?.name ?: "请选择账户",
                activeAccounts.map { it.id to it.name }, { accountId = it },
            )
            Spacer(Modifier.height(12.dp))
            FormSelectionField(
                "支出分类", expenseCategories.firstOrNull { it.id == categoryId }?.name ?: "请选择分类",
                expenseCategories.map { it.id to it.name }, { categoryId = it },
            )
            Spacer(Modifier.height(12.dp))
            FormDateField("购买日期", date, { date = it })
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("同时加入实物资产")
                    Text("复用这笔购买支出，不会重复记账", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Checkbox(checked = convert, onCheckedChange = { convert = it })
            }
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = { onPurchase(accountId, categoryId, date, convert) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = accountId.isNotEmpty() && categoryId.isNotEmpty(),
            ) { Text("确认购买并记支出") }
            Spacer(Modifier.height(24.dp))
        }
    }
}
