package com.workbuddy.ledger.feature.ledger

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.core.ui.theme.ExpenseRed
import com.workbuddy.ledger.core.ui.theme.IncomeGreen
import com.workbuddy.ledger.domain.model.Account
import com.workbuddy.ledger.domain.model.AccountType
import com.workbuddy.ledger.domain.model.TransactionDraft
import com.workbuddy.ledger.domain.model.TransactionRecord
import com.workbuddy.ledger.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun LedgerScreen(viewModel: LedgerViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editorVisible by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<TransactionRecord?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editingRecord = null
                editorVisible = true
            }) {
                Icon(Icons.Rounded.Add, contentDescription = "记一笔")
            }
        },
    ) { contentPadding ->
        LedgerContent(
            state = state,
            modifier = Modifier.padding(contentPadding),
            onPreviousMonth = viewModel::previousMonth,
            onNextMonth = viewModel::nextMonth,
            onQueryChange = viewModel::setQuery,
            onAccountSelect = viewModel::selectAccount,
            onCategorySelect = viewModel::selectCategory,
            onTypeSelect = viewModel::selectType,
            onRecordClick = {
                editingRecord = it
                editorVisible = true
            },
        )
    }

    if (editorVisible) {
        TransactionEditorSheet(
            record = editingRecord,
            allRecords = state.transactions,
            accounts = state.accounts,
            categories = state.categories,
            onDismiss = { editorVisible = false },
            onSave = { draft ->
                viewModel.saveTransaction(editingRecord?.id, draft) { editorVisible = false }
            },
            onDelete = {
                editingRecord?.let { record ->
                    viewModel.deleteTransaction(record) { editorVisible = false }
                }
            },
        )
    }
}

@Composable
private fun LedgerContent(
    state: LedgerUiState,
    modifier: Modifier,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onQueryChange: (String) -> Unit,
    onAccountSelect: (String?) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onTypeSelect: (TransactionType?) -> Unit,
    onRecordClick: (TransactionRecord) -> Unit,
) {
    var filtersExpanded by remember { mutableStateOf(false) }
    val visibleRecords = state.transactions.filter { it.type != TransactionType.TRANSFER_IN }
    val grouped = visibleRecords.groupBy(TransactionRecord::occurredOn)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("账本", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("清清楚楚，每一笔都有去处", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onPreviousMonth) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "上个月")
                }
                Text(
                    state.month.format(DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA)),
                    style = MaterialTheme.typography.labelLarge,
                )
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "下个月")
                }
            }
        }
        item { SummaryCard(state) }
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("我的账户", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    if (state.selectedAccountId != null) {
                        Text("清除筛选", modifier = Modifier.clickable { onAccountSelect(null) }, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.accounts.filter { !it.archived }, key = Account::id) { account ->
                        AccountCard(
                            account = account,
                            selected = state.selectedAccountId == account.id,
                            onClick = { onAccountSelect(if (state.selectedAccountId == account.id) null else account.id) },
                        )
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("搜索备注") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { filtersExpanded = !filtersExpanded }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "更多筛选")
                    }
                },
                singleLine = true,
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = state.selectedType == null, onClick = { onTypeSelect(null) }, label = { Text("全部") })
                }
                item {
                    FilterChip(
                        selected = state.selectedType == TransactionType.EXPENSE,
                        onClick = { onTypeSelect(TransactionType.EXPENSE) },
                        label = { Text("支出") },
                    )
                }
                item {
                    FilterChip(
                        selected = state.selectedType == TransactionType.INCOME,
                        onClick = { onTypeSelect(TransactionType.INCOME) },
                        label = { Text("收入") },
                    )
                }
                item {
                    FilterChip(
                        selected = state.selectedType == TransactionType.TRANSFER_OUT,
                        onClick = { onTypeSelect(TransactionType.TRANSFER_OUT) },
                        label = { Text("转账") },
                    )
                }
            }
        }
        if (filtersExpanded) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = state.selectedCategoryId == null,
                            onClick = { onCategorySelect(null) },
                            label = { Text("全部分类") },
                        )
                    }
                    items(state.categories.filter { !it.archived }, key = { it.id }) { category ->
                        FilterChip(
                            selected = state.selectedCategoryId == category.id,
                            onClick = { onCategorySelect(if (state.selectedCategoryId == category.id) null else category.id) },
                            label = { Text(category.name) },
                        )
                    }
                }
            }
        }
        if (grouped.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(52.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = .6f),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("这个月还没有匹配的流水", style = MaterialTheme.typography.titleLarge)
                    Text("点击右下角，记下第一笔吧", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            grouped.forEach { (date, records) ->
                item(key = "date-$date") {
                    Text(
                        date.format(DateTimeFormatter.ofPattern("M月d日 E", Locale.CHINA)),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(records, key = TransactionRecord::id) { record ->
                    TransactionRow(
                        record = record,
                        allRecords = state.transactions,
                        accounts = state.accounts,
                        categories = state.categories.map { it.id to it.name }.toMap(),
                        onClick = { onRecordClick(record) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(state: LedgerUiState) {
    Card(shape = MaterialTheme.shapes.extraLarge) {
        Box(
            modifier = Modifier.fillMaxWidth().background(
                Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
                ),
            ).padding(22.dp),
        ) {
            Column {
                Text("本月结余", color = Color.White.copy(alpha = .82f))
                Text(
                    Money.format(state.summary.balanceCents, withSymbol = true),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    SummaryAmount("收入", state.summary.incomeCents, true, Modifier.weight(1f))
                    SummaryAmount("支出", state.summary.expenseCents, false, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SummaryAmount(label: String, cents: Long, income: Boolean, modifier: Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (income) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
            contentDescription = null,
            tint = Color.White.copy(alpha = .85f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.size(6.dp))
        Column {
            Text(label, color = Color.White.copy(alpha = .75f), style = MaterialTheme.typography.bodyMedium)
            Text(Money.format(cents, true), color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun AccountCard(account: Account, selected: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.size(width = 172.dp, height = 106.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
        border = if (selected) CardDefaults.outlinedCardBorder() else null,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(account.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Column {
                Text(Money.format(account.balanceCents, true), style = MaterialTheme.typography.titleLarge)
                Text(account.type.label(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TransactionRow(
    record: TransactionRecord,
    allRecords: List<TransactionRecord>,
    accounts: List<Account>,
    categories: Map<String, String>,
    onClick: () -> Unit,
) {
    val isTransfer = record.type == TransactionType.TRANSFER_OUT
    val destination = record.transferGroupId?.let { group ->
        allRecords.firstOrNull { it.transferGroupId == group && it.id != record.id }?.accountId
    }
    val title = when {
        isTransfer -> "${accounts.nameOf(record.accountId)} → ${accounts.nameOf(destination)}"
        else -> categories[record.categoryId] ?: "未分类"
    }
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                when (record.type) {
                    TransactionType.EXPENSE -> Icons.Rounded.ArrowUpward
                    TransactionType.INCOME -> Icons.Rounded.ArrowDownward
                    else -> Icons.Rounded.SwapHoriz
                },
                contentDescription = null,
                tint = when (record.type) {
                    TransactionType.EXPENSE -> ExpenseRed
                    TransactionType.INCOME -> IncomeGreen
                    else -> MaterialTheme.colorScheme.primary
                },
            )
            Spacer(Modifier.size(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                if (record.note.isNotBlank()) {
                    Text(record.note, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (record.sourceType != null && record.sourceType != "MANUAL") {
                    Text("关联业务自动记账", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                when (record.type) {
                    TransactionType.EXPENSE -> "-${Money.format(record.amountCents)}"
                    TransactionType.INCOME -> "+${Money.format(record.amountCents)}"
                    else -> Money.format(record.amountCents)
                },
                color = when (record.type) {
                    TransactionType.EXPENSE -> ExpenseRed
                    TransactionType.INCOME -> IncomeGreen
                    else -> MaterialTheme.colorScheme.onSurface
                },
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

private fun List<Account>.nameOf(id: String?): String = firstOrNull { it.id == id }?.name ?: "未知账户"

internal fun AccountType.label(): String = when (this) {
    AccountType.CASH -> "现金"
    AccountType.BANK -> "银行卡"
    AccountType.WECHAT -> "微信"
    AccountType.ALIPAY -> "支付宝"
    AccountType.OTHER -> "其他账户"
}
