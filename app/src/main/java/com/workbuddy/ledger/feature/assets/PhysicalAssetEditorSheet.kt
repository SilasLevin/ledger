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
import com.workbuddy.ledger.domain.model.AssetCostMode
import com.workbuddy.ledger.domain.model.Category
import com.workbuddy.ledger.domain.model.CategoryKind
import com.workbuddy.ledger.domain.model.PhysicalAssetInput
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhysicalAssetEditorSheet(
    accounts: List<Account>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (PhysicalAssetInput) -> Unit,
) {
    val activeAccounts = accounts.filter { !it.archived }
    val expenseCategories = categories.filter { !it.archived && it.kind != CategoryKind.INCOME }
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var purchasedOn by remember { mutableStateOf(LocalDate.now()) }
    var hasWarranty by remember { mutableStateOf(false) }
    var warrantyOn by remember { mutableStateOf(LocalDate.now().plusYears(1)) }
    var costMode by remember { mutableStateOf(AssetCostMode.BY_DAY) }
    var usageUnit by remember { mutableStateOf("次") }
    var totalQuantity by remember { mutableStateOf("") }
    var targetCost by remember { mutableStateOf("") }
    var hasTargetDate by remember { mutableStateOf(false) }
    var targetOn by remember { mutableStateOf(LocalDate.now().plusMonths(6)) }
    var accountId by remember { mutableStateOf(activeAccounts.firstOrNull()?.id.orEmpty()) }
    var categoryId by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                .navigationBarsPadding().padding(horizontal = 22.dp),
        ) {
            Text("购买实物资产", style = MaterialTheme.typography.headlineSmall)
            Text("保存后将自动生成一笔关联支出", color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("资产名称") }, singleLine = true)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = price, onValueChange = { price = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("购入价格") }, prefix = { Text("¥ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = category, onValueChange = { category = it }, modifier = Modifier.fillMaxWidth(), label = { Text("资产分类（如数码、家居）") }, singleLine = true)
            Spacer(Modifier.height(12.dp))
            FormDateField("购入日期", purchasedOn, { purchasedOn = it })
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("记录保修到期日", modifier = Modifier.weight(1f))
                Switch(checked = hasWarranty, onCheckedChange = { hasWarranty = it })
            }
            if (hasWarranty) {
                Spacer(Modifier.height(12.dp))
                FormDateField("保修到期日", warrantyOn, { warrantyOn = it })
            }
            Spacer(Modifier.height(16.dp))
            Text("成本计算方式", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = costMode == AssetCostMode.BY_DAY, onClick = { costMode = AssetCostMode.BY_DAY }, label = { Text("按日成本") })
                FilterChip(selected = costMode == AssetCostMode.BY_USAGE, onClick = { costMode = AssetCostMode.BY_USAGE }, label = { Text("按用量成本") })
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = usageUnit, onValueChange = { usageUnit = it }, modifier = Modifier.weight(1f),
                    label = { Text("使用单位") }, singleLine = true,
                )
                OutlinedTextField(
                    value = totalQuantity, onValueChange = { totalQuantity = it }, modifier = Modifier.weight(1f),
                    label = { Text("总量（可选）") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
                )
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = targetCost, onValueChange = { targetCost = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("目标日均/单次成本（可选）") }, prefix = { Text("¥ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("设置目标日期", modifier = Modifier.weight(1f))
                Switch(checked = hasTargetDate, onCheckedChange = { hasTargetDate = it })
            }
            if (hasTargetDate) {
                Spacer(Modifier.height(12.dp))
                FormDateField("目标日期", targetOn, { targetOn = it })
            }
            Spacer(Modifier.height(16.dp))
            FormSelectionField(
                label = "付款账户",
                value = activeAccounts.firstOrNull { it.id == accountId }?.name ?: "请选择付款账户",
                options = activeAccounts.map { it.id to it.name }, onSelect = { accountId = it },
            )
            Spacer(Modifier.height(12.dp))
            FormSelectionField(
                label = "支出分类",
                value = expenseCategories.firstOrNull { it.id == categoryId }?.name ?: "请选择支出分类",
                options = expenseCategories.map { it.id to it.name }, onSelect = { categoryId = it },
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text("备注（可选）") })
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    onSave(
                        PhysicalAssetInput(
                            name, price, category, purchasedOn, warrantyOn.takeIf { hasWarranty }, costMode,
                            usageUnit, totalQuantity, targetCost, targetOn.takeIf { hasTargetDate }, accountId, categoryId, note,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = name.isNotBlank() && price.isNotBlank() && accountId.isNotEmpty() && categoryId.isNotEmpty(),
            ) { Text("保存并购入") }
            Spacer(Modifier.height(24.dp))
        }
    }
}
