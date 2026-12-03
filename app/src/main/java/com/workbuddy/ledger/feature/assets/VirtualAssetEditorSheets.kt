package com.workbuddy.ledger.feature.assets

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.workbuddy.ledger.core.ui.components.FormDateField
import com.workbuddy.ledger.core.ui.components.FormSelectionField
import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import java.time.LocalDate

@Composable
fun StoredValueEditorDialog(onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建储值账户") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("名称，如交通卡") }, singleLine = true)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("分类（可选）") }, singleLine = true)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("备注（可选）") })
            }
        },
        confirmButton = { Button(onClick = { onSave(name, category, note) }, enabled = name.isNotBlank()) { Text("创建") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionEditorSheet(
    accounts: List<Account>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, LocalDate, RecurrenceFrequency, String, String, String) -> Unit,
) {
    val activeAccounts = accounts.filter { !it.archived }
    val expenseCategories = categories.filter { !it.archived && it.kind != CategoryKind.INCOME }
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var firstPayment by remember { mutableStateOf(LocalDate.now()) }
    var frequency by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    var accountId by remember { mutableStateOf(activeAccounts.firstOrNull()?.id.orEmpty()) }
    var categoryId by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                .navigationBarsPadding().padding(horizontal = 22.dp),
        ) {
            Text("新建订阅", style = MaterialTheme.typography.headlineSmall)
            Text("首期立即入账，之后到期自动续费并通知", color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("订阅名称") }, singleLine = true)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = amount, onValueChange = { amount = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("每期费用") }, prefix = { Text("¥ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = category, onValueChange = { category = it }, modifier = Modifier.fillMaxWidth(), label = { Text("资产分类，如影音、软件") })
            Spacer(Modifier.height(12.dp))
            Text("续费周期", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(RecurrenceFrequency.WEEKLY, RecurrenceFrequency.MONTHLY, RecurrenceFrequency.YEARLY).forEach { item ->
                    FilterChip(selected = frequency == item, onClick = { frequency = item }, label = { Text(item.label) })
                }
            }
            Spacer(Modifier.height(12.dp))
            FormDateField("首次支付日期", firstPayment, { firstPayment = it })
            Spacer(Modifier.height(12.dp))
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
            OutlinedTextField(value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text("备注（可选）") })
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = { onSave(name, amount, category, firstPayment, frequency, accountId, categoryId, note) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = name.isNotBlank() && amount.isNotBlank() && accountId.isNotEmpty() && categoryId.isNotEmpty(),
            ) { Text("支付首期并开启续费") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun StoredValueActionDialog(
    topUp: Boolean,
    accounts: List<Account>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, LocalDate, String) -> Unit,
) {
    val activeAccounts = accounts.filter { !it.archived }
    val expenseCategories = categories.filter { !it.archived && it.kind != CategoryKind.INCOME }
    var amount by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf(activeAccounts.firstOrNull()?.id.orEmpty()) }
    var categoryId by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (topUp) "储值充值" else "记录储值消费") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("金额") }, prefix = { Text("¥ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
                )
                Spacer(Modifier.height(12.dp))
                if (topUp) {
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
                }
                FormDateField("日期", date, { date = it })
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("备注（可选）") })
                if (!topUp) Text("储值消费只扣余额，不再次计入支出。", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(amount, accountId, categoryId, date, note) },
                enabled = amount.isNotBlank() && (!topUp || (accountId.isNotEmpty() && categoryId.isNotEmpty())),
            ) { Text(if (topUp) "充值并入账" else "确认消费") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
