package com.workbuddy.ledger.feature.planning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.workbuddy.ledger.core.ui.components.FormDateField
import com.workbuddy.ledger.core.ui.components.FormSelectionField
import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.RecurrenceFrequency
import com.workbuddy.ledger.domain.model.RuleKind
import com.workbuddy.ledger.domain.model.TransactionType
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringRuleEditorSheet(
    accounts: List<Account>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onCreate: (
        String, RuleKind, TransactionType, String, String, String,
        RecurrenceFrequency, Int, LocalDate, LocalDate?, Boolean, String,
    ) -> Unit,
) {
    val activeAccounts = accounts.filter { !it.archived }
    var title by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(RuleKind.BILL) }
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var amount by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf(activeAccounts.firstOrNull()?.id.orEmpty()) }
    var categoryId by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    var interval by remember { mutableStateOf("1") }
    var startOn by remember { mutableStateOf(LocalDate.now()) }
    var hasEnd by remember { mutableStateOf(false) }
    var endOn by remember { mutableStateOf(LocalDate.now().plusYears(1)) }
    var notify by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    val availableCategories = categories.filter {
        !it.archived && (it.kind == CategoryKind.BOTH ||
            (type == TransactionType.EXPENSE && it.kind == CategoryKind.EXPENSE) ||
            (type == TransactionType.INCOME && it.kind == CategoryKind.INCOME))
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                .navigationBarsPadding().padding(horizontal = 22.dp),
        ) {
            Text("新建周期规则", style = MaterialTheme.typography.headlineSmall)
            Text("到期自动入账，无需联网；通知可单独关闭。", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("名称") },
                placeholder = { Text("例如：房租、工资、信用卡还款") },
                singleLine = true,
            )
            Spacer(Modifier.height(14.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RuleKind.entries.filter { it != RuleKind.SUBSCRIPTION }) { item ->
                    FilterChip(selected = kind == item, onClick = { kind = item }, label = { Text(item.label) })
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = type == TransactionType.EXPENSE, onClick = {
                    type = TransactionType.EXPENSE
                    categoryId = ""
                }, label = { Text("支出") })
                FilterChip(selected = type == TransactionType.INCOME, onClick = {
                    type = TransactionType.INCOME
                    categoryId = ""
                }, label = { Text("收入") })
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("每期金额") },
                prefix = { Text("¥ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )
            Spacer(Modifier.height(14.dp))
            FormSelectionField(
                label = "入账账户",
                value = activeAccounts.firstOrNull { it.id == accountId }?.name ?: "请选择账户",
                options = activeAccounts.map { it.id to it.name },
                onSelect = { accountId = it },
            )
            Spacer(Modifier.height(14.dp))
            FormSelectionField(
                label = "收支分类",
                value = availableCategories.firstOrNull { it.id == categoryId }?.name ?: "请选择分类",
                options = availableCategories.map { it.id to it.name },
                onSelect = { categoryId = it },
            )
            Spacer(Modifier.height(14.dp))
            Text("重复频率", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RecurrenceFrequency.entries) { item ->
                    FilterChip(selected = frequency == item, onClick = { frequency = item }, label = { Text(item.label) })
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = interval,
                onValueChange = { interval = it.filter(Char::isDigit).take(3) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("周期间隔") },
                supportingText = { Text("例如每 2 个月一次，就填写 2") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            Spacer(Modifier.height(14.dp))
            FormDateField("首次到期日", startOn, { startOn = it })
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("设置结束日期")
                    Text("不开启则持续自动入账", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = hasEnd, onCheckedChange = { hasEnd = it })
            }
            if (hasEnd) {
                Spacer(Modifier.height(12.dp))
                FormDateField("结束日期", endOn, { endOn = it })
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("入账后发送本地通知", modifier = Modifier.weight(1f))
                Switch(checked = notify, onCheckedChange = { notify = it })
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("流水备注（可选）") },
            )
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    onCreate(
                        title, kind, type, amount, accountId, categoryId, frequency,
                        interval.toIntOrNull() ?: 0, startOn, endOn.takeIf { hasEnd }, notify, note,
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = title.isNotBlank() && amount.isNotBlank() && accountId.isNotEmpty() && categoryId.isNotEmpty(),
            ) { Text("创建并开启自动入账") }
            Spacer(Modifier.height(24.dp))
        }
    }
}
