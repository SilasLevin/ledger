package com.workbuddy.ledger.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.AccountType
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.feature.ledger.label

@Composable
fun DataManagementSection(viewModel: ManagementViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var accountDialog by remember { mutableStateOf<Account?>(null) }
    var newAccountVisible by remember { mutableStateOf(false) }
    var categoryDialog by remember { mutableStateOf<Category?>(null) }
    var newCategoryVisible by remember { mutableStateOf(false) }

    Text("数据管理", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(12.dp))
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            ManagementTitle("账户", "共 ${state.accounts.count { !it.archived }} 个") {
                newAccountVisible = true
            }
            state.accounts.filter { !it.archived }.forEach { account ->
                ManagementRow(account.name, Money.format(account.balanceCents, true)) { accountDialog = account }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            ManagementTitle("分类", "共 ${state.categories.count { !it.archived }} 个") {
                newCategoryVisible = true
            }
            state.categories.filter { !it.archived }.forEach { category ->
                ManagementRow(category.name, category.kind.label()) { categoryDialog = category }
            }
        }
    }
    state.message?.let {
        Text(
            it,
            modifier = Modifier.padding(top = 12.dp),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    if (newAccountVisible || accountDialog != null) {
        AccountEditorDialog(
            account = accountDialog,
            onDismiss = {
                newAccountVisible = false
                accountDialog = null
            },
            onSave = { name, type, balance ->
                viewModel.saveAccount(accountDialog, name, type, balance) {
                    newAccountVisible = false
                    accountDialog = null
                }
            },
            onArchive = {
                accountDialog?.let { account ->
                    viewModel.archiveAccount(account.id) { accountDialog = null }
                }
            },
        )
    }
    if (newCategoryVisible || categoryDialog != null) {
        CategoryEditorDialog(
            category = categoryDialog,
            onDismiss = {
                newCategoryVisible = false
                categoryDialog = null
            },
            onSave = { name, kind ->
                viewModel.saveCategory(categoryDialog, name, kind) {
                    newCategoryVisible = false
                    categoryDialog = null
                }
            },
            onArchive = {
                categoryDialog?.let { category ->
                    viewModel.archiveCategory(category.id) { categoryDialog = null }
                }
            },
        )
    }
}

@Composable
private fun ManagementTitle(title: String, subtitle: String, onAdd: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onAdd) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Text("添加")
        }
    }
}

@Composable
private fun ManagementRow(title: String, subtitle: String, onClick: () -> Unit) {
    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(title)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onClick) {
            Text("编辑")
            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountEditorDialog(
    account: Account?,
    onDismiss: () -> Unit,
    onSave: (String, AccountType, String) -> Unit,
    onArchive: () -> Unit,
) {
    var name by remember(account?.id) { mutableStateOf(account?.name.orEmpty()) }
    var type by remember(account?.id) { mutableStateOf(account?.type ?: AccountType.BANK) }
    var balance by remember(account?.id) {
        mutableStateOf(account?.openingBalanceCents?.let(Money::toInput) ?: "0")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (account == null) "添加账户" else "编辑账户") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("账户名称") }, singleLine = true)
                Spacer(Modifier.height(12.dp))
                TypeSelector(
                    label = "账户类型",
                    value = type.label(),
                    options = AccountType.entries.map { it to it.label() },
                    onSelect = { type = it },
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = balance,
                    onValueChange = { balance = it },
                    label = { Text("期初余额") },
                    prefix = { Text("¥ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, type, balance) }, enabled = name.isNotBlank()) { Text("保存") } },
        dismissButton = {
            Row {
                if (account != null) TextButton(onClick = onArchive) { Text("归档", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        },
    )
}

@Composable
private fun CategoryEditorDialog(
    category: Category?,
    onDismiss: () -> Unit,
    onSave: (String, CategoryKind) -> Unit,
    onArchive: () -> Unit,
) {
    var name by remember(category?.id) { mutableStateOf(category?.name.orEmpty()) }
    var kind by remember(category?.id) { mutableStateOf(category?.kind ?: CategoryKind.EXPENSE) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (category == null) "添加分类" else "编辑分类") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("分类名称") }, singleLine = true)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryKind.entries.forEach { item ->
                        FilterChip(selected = kind == item, onClick = { kind = item }, label = { Text(item.label()) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, kind) }, enabled = name.isNotBlank()) { Text("保存") } },
        dismissButton = {
            Row {
                if (category != null) TextButton(onClick = onArchive) { Text("删除", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> TypeSelector(label: String, value: String, options: List<Pair<T, String>>, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (key, text) ->
                DropdownMenuItem(text = { Text(text) }, onClick = {
                    onSelect(key)
                    expanded = false
                })
            }
        }
    }
}

private fun CategoryKind.label(): String = when (this) {
    CategoryKind.INCOME -> "收入"
    CategoryKind.EXPENSE -> "支出"
    CategoryKind.BOTH -> "通用"
}
