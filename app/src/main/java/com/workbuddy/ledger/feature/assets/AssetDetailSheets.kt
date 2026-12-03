package com.workbuddy.ledger.feature.assets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.core.ui.components.FormDateField
import com.workbuddy.ledger.domain.model.AssetCostMode
import com.workbuddy.ledger.domain.model.AssetUsage
import com.workbuddy.ledger.domain.model.PhysicalAsset
import com.workbuddy.ledger.domain.model.PhysicalAssetStatus
import com.workbuddy.ledger.domain.model.StoredValueEntry
import com.workbuddy.ledger.domain.model.StoredValueEntryType
import com.workbuddy.ledger.domain.model.VirtualAsset
import com.workbuddy.ledger.domain.model.VirtualAssetType
import com.workbuddy.ledger.domain.usecase.AssetCostCalculator
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhysicalAssetDetailSheet(
    asset: PhysicalAsset,
    usages: List<AssetUsage>,
    onDismiss: () -> Unit,
    onAddUsage: (Double, LocalDate, String) -> Unit,
    onSold: (LocalDate, String) -> Unit,
    onRetire: () -> Unit,
    onDelete: () -> Unit,
) {
    var usageDialog by remember { mutableStateOf(false) }
    var soldDialog by remember { mutableStateOf(false) }
    var deleteDialog by remember { mutableStateOf(false) }
    val currentCost = AssetCostCalculator.currentCostCents(asset)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(
            Modifier.fillMaxWidth().navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(asset.name, style = MaterialTheme.typography.headlineSmall)
                Text("${asset.category.ifBlank { "未分类" }} · ${asset.status.label()}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Card {
                    Column(Modifier.padding(18.dp)) {
                        Text("购入价格", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Money.format(asset.priceCents, true), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Text("持有 ${AssetCostCalculator.holdingDays(asset)} 天 · 购入于 ${asset.purchasedOn}")
                        Text(
                            when (asset.costMode) {
                                AssetCostMode.BY_DAY -> "当前日均 ${currentCost?.let { Money.format(it, true) } ?: "—"}"
                                AssetCostMode.BY_USAGE -> "当前单次 ${currentCost?.let { Money.format(it, true) } ?: "记录使用后计算"}"
                            },
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            item {
                DetailLine("保修到期", asset.warrantyOn?.toString() ?: "未设置")
                DetailLine("使用进度", "${trimQuantity(asset.usedQuantity)} / ${asset.totalQuantity?.let(::trimQuantity) ?: "不限"} ${asset.usageUnit}")
                DetailLine("剩余数量", AssetCostCalculator.remainingQuantity(asset)?.let(::trimQuantity)?.plus(" ${asset.usageUnit}") ?: "未设置总量")
                DetailLine("目标成本", asset.targetCostCents?.let { Money.format(it, true) } ?: "未设置")
                DetailLine("目标日期", asset.targetOn?.toString() ?: AssetCostCalculator.estimatedTargetDate(asset)?.toString() ?: "未设置")
                if (asset.targetCostCents != null) {
                    Text(if (AssetCostCalculator.targetReached(asset)) "目标已达成" else "继续使用，成本会逐步降低", color = MaterialTheme.colorScheme.primary)
                }
                if (asset.status == PhysicalAssetStatus.SOLD) {
                    DetailLine("售出", "${asset.soldOn} · ${asset.soldPriceCents?.let { Money.format(it, true) } ?: "未记录价格"}")
                }
                if (asset.note.isNotBlank()) DetailLine("备注", asset.note)
            }
            if (asset.status == PhysicalAssetStatus.ACTIVE) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { usageDialog = true }, modifier = Modifier.weight(1f)) { Text("记录使用") }
                        OutlinedButton(onClick = { soldDialog = true }, modifier = Modifier.weight(1f)) { Text("售出") }
                        OutlinedButton(onClick = onRetire, modifier = Modifier.weight(1f)) { Text("退役") }
                    }
                }
            }
            item { Text("使用记录 · ${usages.size}", style = MaterialTheme.typography.titleLarge) }
            items(usages, key = AssetUsage::id) { usage ->
                Row {
                    Column(Modifier.weight(1f)) {
                        Text("${trimQuantity(usage.quantity)} ${asset.usageUnit} · ${usage.usedOn}")
                        if (usage.note.isNotBlank()) Text(usage.note, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider()
            }
            item { TextButton(onClick = { deleteDialog = true }) { Text("删除资产", color = MaterialTheme.colorScheme.error) } }
        }
    }
    if (usageDialog) {
        UsageDialog(onDismiss = { usageDialog = false }, onConfirm = { quantity, date, note ->
            onAddUsage(quantity, date, note)
            usageDialog = false
        })
    }
    if (soldDialog) {
        SoldDialog(onDismiss = { soldDialog = false }, onConfirm = { date, price ->
            onSold(date, price)
            soldDialog = false
        })
    }
    if (deleteDialog) {
        AlertDialog(
            onDismissRequest = { deleteDialog = false },
            title = { Text("删除这个资产？") },
            text = { Text(if (asset.wishlistId == null) "关联购买支出也会删除并恢复账户余额。" else "愿望购买支出会保留，仅删除资产档案。") },
            confirmButton = { TextButton(onClick = onDelete) { Text("删除", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleteDialog = false }) { Text("取消") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VirtualAssetDetailSheet(
    asset: VirtualAsset,
    entries: List<StoredValueEntry>,
    onDismiss: () -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onTopUp: () -> Unit,
    onConsume: () -> Unit,
    onDelete: () -> Unit,
) {
    var deleteDialog by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(
            Modifier.fillMaxWidth().navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(asset.name, style = MaterialTheme.typography.headlineSmall)
                Text(if (asset.type == VirtualAssetType.SUBSCRIPTION) "订阅服务" else "储值账户", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Card {
                    Column(Modifier.padding(18.dp)) {
                        if (asset.type == VirtualAssetType.SUBSCRIPTION) {
                            Text("每期费用")
                            Text(Money.format(asset.amountCents, true), style = MaterialTheme.typography.headlineLarge)
                            Text("周期：${asset.frequency?.label ?: "—"}")
                            Text("下次续费：${asset.nextRenewalOn ?: "—"}", color = MaterialTheme.colorScheme.primary)
                        } else {
                            Text("当前储值余额")
                            Text(Money.format(asset.balanceCents, true), style = MaterialTheme.typography.headlineLarge)
                            Text("充值计入支出，消费只扣减这里", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            if (asset.note.isNotBlank()) item { Text(asset.note) }
            if (asset.type == VirtualAssetType.SUBSCRIPTION) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("自动续费入账")
                            Text("暂停后不生成后续流水", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = asset.active, onCheckedChange = onActiveChange)
                    }
                }
            } else {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = onTopUp, modifier = Modifier.weight(1f)) { Text("充值") }
                        OutlinedButton(onClick = onConsume, modifier = Modifier.weight(1f)) { Text("记录消费") }
                    }
                }
                item { Text("储值明细 · ${entries.size}", style = MaterialTheme.typography.titleLarge) }
                items(entries, key = StoredValueEntry::id) { entry ->
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text(if (entry.type == StoredValueEntryType.TOPUP) "充值" else "消费")
                            Text("${entry.occurredOn} ${entry.note}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            "${if (entry.type == StoredValueEntryType.TOPUP) "+" else "-"}${Money.format(entry.amountCents)}",
                            color = if (entry.type == StoredValueEntryType.TOPUP) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    HorizontalDivider()
                }
            }
            item { TextButton(onClick = { deleteDialog = true }) { Text("删除记录", color = MaterialTheme.colorScheme.error) } }
        }
    }
    if (deleteDialog) {
        AlertDialog(
            onDismissRequest = { deleteDialog = false },
            title = { Text("删除这条记录？") },
            text = { Text("历史收支流水会保留；订阅删除后不再自动续费。") },
            confirmButton = { TextButton(onClick = onDelete) { Text("删除", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleteDialog = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value)
    }
}

@Composable
private fun UsageDialog(onDismiss: () -> Unit, onConfirm: (Double, LocalDate, String) -> Unit) {
    var quantity by remember { mutableStateOf("1") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("记录使用") },
        text = {
            Column {
                OutlinedTextField(value = quantity, onValueChange = { quantity = it }, label = { Text("本次使用量") }, singleLine = true)
                Spacer(Modifier.height(12.dp))
                FormDateField("使用日期", date, { date = it })
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("备注（可选）") })
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(quantity.toDoubleOrNull() ?: 0.0, date, note) }, enabled = (quantity.toDoubleOrNull() ?: 0.0) > 0) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun SoldDialog(onDismiss: () -> Unit, onConfirm: (LocalDate, String) -> Unit) {
    var date by remember { mutableStateOf(LocalDate.now()) }
    var price by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("标记为已售出") },
        text = {
            Column {
                FormDateField("售出日期", date, { date = it })
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("售出价格（可选）") }, prefix = { Text("¥ ") })
            }
        },
        confirmButton = { Button(onClick = { onConfirm(date, price) }) { Text("确认售出") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

private fun PhysicalAssetStatus.label(): String = when (this) {
    PhysicalAssetStatus.ACTIVE -> "持有中"
    PhysicalAssetStatus.SOLD -> "已售出"
    PhysicalAssetStatus.RETIRED -> "已退役"
}

private fun trimQuantity(value: Double): String = if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
