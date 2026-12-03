package com.workbuddy.ledger.feature.ledger

import android.app.DatePickerDialog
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.TransactionDraft
import com.workbuddy.ledger.domain.model.TransactionRecord
import com.workbuddy.ledger.domain.model.TransactionType
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorSheet(
    record: TransactionRecord?,
    allRecords: List<TransactionRecord>,
    accounts: List<Account>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (TransactionDraft) -> Unit,
    onDelete: () -> Unit,
) {
    val isTransfer = record?.transferGroupId != null
    var type by remember(record?.id) {
        mutableStateOf(if (isTransfer) TransactionType.TRANSFER_OUT else record?.type ?: TransactionType.EXPENSE)
    }
    var amount by remember(record?.id) { mutableStateOf(record?.amountCents?.let(Money::toInput) ?: "") }
    val transferDestination = remember(record?.id) {
        record?.transferGroupId?.let { group ->
            allRecords.firstOrNull { it.transferGroupId == group && it.id != record.id }?.accountId
        }
    }
    var accountId by remember(record?.id) { mutableStateOf(record?.accountId ?: accounts.firstOrNull { !it.archived }?.id.orEmpty()) }
    var destinationId by remember(record?.id) {
        mutableStateOf(transferDestination ?: accounts.firstOrNull { !it.archived && it.id != accountId }?.id.orEmpty())
    }
    var categoryId by remember(record?.id) { mutableStateOf(record?.categoryId.orEmpty()) }
    var occurredOn by remember(record?.id) { mutableStateOf(record?.occurredOn ?: LocalDate.now()) }
    var note by remember(record?.id) { mutableStateOf(record?.note.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val activeAccounts = accounts.filter { !it.archived || it.id == record?.accountId }
    val availableCategories = categories.filter {
        !it.archived && (it.kind == CategoryKind.BOTH ||
            (type == TransactionType.EXPENSE && it.kind == CategoryKind.EXPENSE) ||
            (type == TransactionType.INCOME && it.kind == CategoryKind.INCOME))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (record == null) "记一笔" else "编辑流水",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (record != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Text("删除")
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    TransactionType.EXPENSE to "支出",
                    TransactionType.INCOME to "收入",
                    TransactionType.TRANSFER_OUT to "转账",
                ).forEach { (itemType, label) ->
                    FilterChip(
                        selected = type == itemType,
                        onClick = {
                            type = itemType
                            categoryId = ""
                        },
                        label = { Text(label) },
                        enabled = record == null,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = amount,
                onValueChange = { if (it.length <= 16) amount = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("金额") },
                prefix = { Text("¥ ") },
                textStyle = MaterialTheme.typography.headlineSmall,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )
            Spacer(Modifier.height(14.dp))
            SelectionField(
                label = if (type == TransactionType.TRANSFER_OUT) "转出账户" else "账户",
                value = activeAccounts.firstOrNull { it.id == accountId }?.name ?: "请选择账户",
                options = activeAccounts.map { it.id to it.name },
                onSelect = { accountId = it },
            )
            if (type == TransactionType.TRANSFER_OUT) {
                Spacer(Modifier.height(14.dp))
                SelectionField(
                    label = "转入账户",
                    value = activeAccounts.firstOrNull { it.id == destinationId }?.name ?: "请选择转入账户",
                    options = activeAccounts.filter { it.id != accountId }.map { it.id to it.name },
                    onSelect = { destinationId = it },
                )
            } else {
                Spacer(Modifier.height(14.dp))
                SelectionField(
                    label = "分类",
                    value = availableCategories.firstOrNull { it.id == categoryId }?.name ?: "请选择分类",
                    options = availableCategories.map { it.id to it.name },
                    onSelect = { categoryId = it },
                )
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = occurredOn.format(DateTimeFormatter.ISO_LOCAL_DATE),
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
                readOnly = true,
                label = { Text("日期") },
                trailingIcon = {
                    TextButton(onClick = {
                        DatePickerDialog(
                            context,
                            { _, year, month, day -> occurredOn = LocalDate.of(year, month + 1, day) },
                            occurredOn.year,
                            occurredOn.monthValue - 1,
                            occurredOn.dayOfMonth,
                        ).show()
                    }) { Icon(Icons.Rounded.CalendarMonth, contentDescription = "选择日期") }
                },
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 300) note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("备注（可选）") },
                minLines = 2,
                maxLines = 4,
            )
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    onSave(
                        TransactionDraft(
                            type = type,
                            amount = amount,
                            accountId = accountId,
                            destinationAccountId = destinationId.ifEmpty { null },
                            categoryId = categoryId.ifEmpty { null },
                            occurredOn = occurredOn,
                            note = note,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = accountId.isNotEmpty() && amount.isNotBlank() &&
                    (type == TransactionType.TRANSFER_OUT || categoryId.isNotEmpty()),
            ) { Text(if (record == null) "保存这一笔" else "保存修改") }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除这笔流水？") },
            text = { Text(if (isTransfer) "转账双方流水会一起删除，账户余额将同步恢复。" else "删除后账户余额会同步恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("确认删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionField(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    },
                )
            }
        }
    }
}
