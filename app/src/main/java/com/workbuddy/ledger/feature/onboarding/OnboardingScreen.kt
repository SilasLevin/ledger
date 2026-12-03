package com.workbuddy.ledger.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

data class OnboardingDraft(
    val accountName: String,
    val openingBalance: String,
    val categoryNames: List<String>,
)

@Composable
fun OnboardingScreen(onComplete: (OnboardingDraft) -> Unit) {
    var step by remember { mutableStateOf(0) }
    var accountName by remember { mutableStateOf("") }
    var openingBalance by remember { mutableStateOf("0") }
    var categoryInput by remember { mutableStateOf("") }
    var categories by remember { mutableStateOf(listOf<String>()) }
    var attempted by remember { mutableStateOf(false) }

    val accountValid = accountName.isNotBlank() && openingBalance.toBigDecimalOrNull() != null
    val canContinue = when (step) {
        1 -> accountValid
        2 -> categories.isNotEmpty()
        else -> true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        if (step > 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { step -= 1 }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
                LinearProgressIndicator(
                    progress = { step / 2f },
                    modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                )
                Text("$step/2", style = MaterialTheme.typography.labelLarge)
            }
        }
        AnimatedContent(
            targetState = step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "onboarding_step",
        ) { currentStep ->
            when (currentStep) {
                0 -> WelcomeStep(onStart = { step = 1 })
                1 -> AccountStep(
                    accountName = accountName,
                    onAccountNameChange = { accountName = it },
                    openingBalance = openingBalance,
                    onBalanceChange = { openingBalance = it },
                    showError = attempted && !accountValid,
                )
                else -> CategoryStep(
                    categories = categories,
                    input = categoryInput,
                    onInputChange = { categoryInput = it },
                    onAdd = {
                        val name = categoryInput.trim()
                        if (name.isNotEmpty() && name !in categories) categories = categories + name
                        categoryInput = ""
                    },
                    onRemove = { categories = categories - it },
                )
            }
        }
        if (step > 0) {
            Column(modifier = Modifier.padding(20.dp)) {
                if (attempted && !canContinue) {
                    Text(
                        if (step == 1) "请填写账户名称和有效余额" else "请至少添加一个收支分类",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Button(
                    onClick = {
                        attempted = true
                        if (!canContinue) return@Button
                        attempted = false
                        if (step == 1) step = 2
                        else onComplete(OnboardingDraft(accountName.trim(), openingBalance, categories))
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    Icon(if (step == 2) Icons.Rounded.Check else Icons.Rounded.Add, null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (step == 2) "完成，开始记账" else "下一步：创建分类")
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(onStart: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(Modifier.height(20.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(280.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(250.dp)) {
                drawCircle(Brush.radialGradient(listOf(primary.copy(alpha = .25f), primary.copy(alpha = 0f))))
                drawCircle(primary, radius = size.minDimension * .30f, center = center)
                drawCircle(tertiary, radius = 18.dp.toPx(), center = Offset(size.width * .78f, size.height * .22f))
                drawCircle(primary.copy(alpha = .35f), radius = 10.dp.toPx(), center = Offset(size.width * .16f, size.height * .72f))
            }
            Icon(
                Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                modifier = Modifier.size(84.dp),
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Column {
            Text("账本", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text(
                "把每一笔，\n过成清晰的生活",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "收支、计划与资产，都安心保存在你的手机里。无需注册，也不会上传任何账目。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(30.dp))
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("创建我的账本")
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "完全离线 · 本地备份 · 由你掌控",
                modifier = Modifier.align(Alignment.CenterHorizontally),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccountStep(
    accountName: String,
    onAccountNameChange: (String) -> Unit,
    openingBalance: String,
    onBalanceChange: (String) -> Unit,
    showError: Boolean,
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        StepTitle("先创建一个账户", "例如现金、银行卡或支付宝。之后可以随时添加更多账户。")
        Spacer(Modifier.height(28.dp))
        OutlinedTextField(
            value = accountName,
            onValueChange = onAccountNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("账户名称") },
            placeholder = { Text("例如：日常银行卡") },
            singleLine = true,
            isError = showError && accountName.isBlank(),
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = openingBalance,
            onValueChange = { if (it.length <= 16) onBalanceChange(it) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("当前余额") },
            prefix = { Text("¥ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = showError && openingBalance.toBigDecimalOrNull() == null,
        )
        Spacer(Modifier.height(16.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Text(
                "余额只作为账户的起点，不会生成一笔收入或支出。",
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun CategoryStep(
    categories: List<String>,
    input: String,
    onInputChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        StepTitle("添加常用分类", "分类由你定义。餐饮、交通、工资都可以，稍后可分别设置为收入或支出分类。")
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                modifier = Modifier.weight(1f),
                label = { Text("分类名称") },
                singleLine = true,
            )
            Spacer(Modifier.size(10.dp))
            FilledTonalButton(onClick = onAdd, enabled = input.isNotBlank()) {
                Icon(Icons.Rounded.Add, contentDescription = "添加分类")
            }
        }
        Spacer(Modifier.height(24.dp))
        if (categories.isEmpty()) {
            Text(
                "还没有分类\n在上方输入名称，点击添加。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            categories.forEach { category ->
                InputChip(
                    selected = true,
                    onClick = { onRemove(category) },
                    label = { Text(category) },
                    trailingIcon = { Text("×") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun StepTitle(title: String, description: String) {
    Text(title, style = MaterialTheme.typography.headlineLarge)
    Spacer(Modifier.height(12.dp))
    Text(description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
