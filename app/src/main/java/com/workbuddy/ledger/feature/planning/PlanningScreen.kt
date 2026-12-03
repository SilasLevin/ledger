package com.workbuddy.ledger.feature.planning

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.domain.model.Budget
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.RecurringRule
import com.workbuddy.ledger.domain.model.TransactionType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PlanningScreen(viewModel: PlanningViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var ruleEditorVisible by remember { mutableStateOf(false) }
    var budgetDialog by remember { mutableStateOf<Budget?>(null) }
    var newBudgetVisible by remember { mutableStateOf(false) }
    var deleteRuleId by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    var notificationGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { notificationGranted = it }

    LaunchedEffect(viewModel) { viewModel.events.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(onClick = { ruleEditorVisible = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "新建周期规则")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("计划", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Text("给未来留一点从容", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = viewModel::previousMonth) { Icon(Icons.Rounded.ChevronLeft, "上个月") }
                    Text(state.month.format(DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA)))
                    IconButton(onClick = viewModel::nextMonth) { Icon(Icons.Rounded.ChevronRight, "下个月") }
                }
            }
            if (!notificationGranted) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = .14f))) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.tertiary)
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text("开启入账通知")
                                Text("拒绝权限不会影响自动入账", style = MaterialTheme.typography.bodyMedium)
                            }
                            TextButton(onClick = {
                                if (Build.VERSION.SDK_INT >= 33) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }) { Text("开启") }
                        }
                    }
                }
            }
            item {
                SectionHeading("月度预算", "按 ${state.month.monthValue} 月支出计算") {
                    newBudgetVisible = true
                }
            }
            val totalBudget = state.budgets.firstOrNull { it.categoryId == null }
            item {
                BudgetCard(
                    title = "总预算",
                    budget = totalBudget,
                    spent = state.totalSpent,
                    onClick = {
                        if (totalBudget == null) newBudgetVisible = true else budgetDialog = totalBudget
                    },
                )
            }
            items(state.budgets.filter { it.categoryId != null }, key = Budget::id) { budget ->
                val name = state.categories.firstOrNull { it.id == budget.categoryId }?.name ?: "已删除分类"
                BudgetCard(
                    title = name,
                    budget = budget,
                    spent = state.spentForCategory(budget.categoryId!!),
                    onClick = { budgetDialog = budget },
                )
            }
            item {
                SectionHeading("固定收支与周期账", "${state.rules.count { it.enabled }} 条规则运行中") {
                    ruleEditorVisible = true
                }
            }
            if (state.rules.isEmpty()) {
                item {
                    EmptyPlanningCard("还没有周期规则", "房租、工资、还款和订阅可以在这里自动入账")
                }
            } else {
                items(state.rules, key = RecurringRule::id) { rule ->
                    RuleCard(
                        rule = rule,
                        accountName = state.accounts.firstOrNull { it.id == rule.accountId }?.name ?: "未知账户",
                        categoryName = state.categories.firstOrNull { it.id == rule.categoryId }?.name ?: "未知分类",
                        onEnabledChange = { viewModel.setRuleEnabled(rule.id, it) },
                        onDelete = { deleteRuleId = rule.id },
                    )
                }
            }
        }
    }

    if (ruleEditorVisible) {
        RecurringRuleEditorSheet(
            accounts = state.accounts,
            categories = state.categories,
            onDismiss = { ruleEditorVisible = false },
            onCreate = { title, kind, type, amount, account, category, frequency, interval, start, end, notify, note ->
                viewModel.createRule(
                    title, kind, type, amount, account, category, frequency, interval,
                    start, end, notify, note,
                ) { ruleEditorVisible = false }
            },
        )
    }
    if (newBudgetVisible || budgetDialog != null) {
        BudgetDialog(
            existing = budgetDialog,
            categories = state.categories.filter { !it.archived && it.kind != CategoryKind.INCOME }.map { it.id to it.name },
            onDismiss = {
                newBudgetVisible = false
                budgetDialog = null
            },
            onSave = { id, categoryId, amount ->
                viewModel.saveBudget(id, categoryId, amount) {
                    newBudgetVisible = false
                    budgetDialog = null
                }
            },
            onDelete = {
                budgetDialog?.let(viewModel::deleteBudget)
                budgetDialog = null
            },
        )
    }
    deleteRuleId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteRuleId = null },
            title = { Text("删除周期规则？") },
            text = { Text("已经生成的流水会保留，之后不再自动入账。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteRule(id)
                    deleteRuleId = null
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteRuleId = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String, onAdd: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onAdd) { Icon(Icons.Rounded.Add, null); Text("添加") }
    }
}

@Composable
private fun BudgetCard(title: String, budget: Budget?, spent: Long, onClick: () -> Unit) {
    val target = budget?.amountCents ?: 0L
    val rawProgress = if (target > 0) spent.toDouble() / target else 0.0
    val progress by animateFloatAsState(targetValue = rawProgress.coerceIn(0.0, 1.0).toFloat(), label = "budget")
    val over = target > 0 && spent > target
    Card(onClick = onClick) {
        Column(Modifier.padding(18.dp)) {
            Row {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(if (budget == null) "点击设置" else Money.format(target, true), color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(10.dp))
            Row {
                Text("已用 ${Money.format(spent, true)}", modifier = Modifier.weight(1f))
                Text(
                    if (budget == null) "未设置" else if (over) "超出 ${Money.format(spent - target, true)}" else "剩余 ${Money.format(target - spent, true)}",
                    color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RuleCard(
    rule: RecurringRule,
    accountName: String,
    categoryName: String,
    onEnabledChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    Card {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(rule.title, style = MaterialTheme.typography.titleLarge)
                    Text("${rule.kind.label} · ${rule.frequency.label}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = rule.enabled, onCheckedChange = onEnabledChange)
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, "删除规则") }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "${if (rule.type == TransactionType.INCOME) "+" else "-"}${Money.format(rule.amountCents, true)}",
                style = MaterialTheme.typography.headlineSmall,
                color = if (rule.type == TransactionType.INCOME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Text("$accountName · $categoryName")
            Text(
                if (!rule.enabled) "已暂停" else "下次到期：${rule.nextDueOn.format(DateTimeFormatter.ISO_LOCAL_DATE)}",
                color = if (rule.nextDueOn <= LocalDate.now() && rule.enabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyPlanningCard(title: String, subtitle: String) {
    Card {
        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BudgetDialog(
    existing: Budget?,
    categories: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onSave: (String?, String?, String) -> Unit,
    onDelete: () -> Unit,
) {
    var amount by remember(existing?.id) { mutableStateOf(existing?.amountCents?.let(Money::toInput) ?: "") }
    var categoryId by remember(existing?.id) { mutableStateOf(existing?.categoryId) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "添加预算" else "编辑预算") },
        text = {
            Column {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected = categoryId == null, onClick = { categoryId = null }, label = { Text("总预算") }) }
                    items(categories) { (id, name) ->
                        FilterChip(selected = categoryId == id, onClick = { categoryId = id }, label = { Text(name) })
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("预算金额") },
                    prefix = { Text("¥ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(existing?.id, categoryId, amount) }, enabled = amount.isNotBlank()) { Text("保存") }
        },
        dismissButton = {
            Row {
                if (existing != null) TextButton(onClick = onDelete) { Text("删除", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        },
    )
}
