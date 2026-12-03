package com.workbuddy.ledger.feature.assets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.domain.model.PhysicalAsset
import com.workbuddy.ledger.domain.model.PhysicalAssetStatus
import com.workbuddy.ledger.domain.model.VirtualAsset
import com.workbuddy.ledger.domain.model.VirtualAssetType
import com.workbuddy.ledger.domain.model.WishlistItem
import com.workbuddy.ledger.domain.usecase.AssetCostCalculator

private enum class AssetTab(val label: String) { PHYSICAL("实物"), VIRTUAL("虚拟"), WISHLIST("愿望") }

@Composable
fun AssetsScreen(viewModel: AssetsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tab by remember { mutableStateOf(AssetTab.PHYSICAL) }
    var physicalEditor by remember { mutableStateOf(false) }
    var virtualChoice by remember { mutableStateOf(false) }
    var subscriptionEditor by remember { mutableStateOf(false) }
    var storedEditor by remember { mutableStateOf(false) }
    var selectedPhysicalId by remember { mutableStateOf<String?>(null) }
    var selectedVirtualId by remember { mutableStateOf<String?>(null) }
    var storedAction by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var newWishlist by remember { mutableStateOf(false) }
    var editWishlist by remember { mutableStateOf<WishlistItem?>(null) }
    var purchaseWishlist by remember { mutableStateOf<WishlistItem?>(null) }
    var deleteWishlist by remember { mutableStateOf<WishlistItem?>(null) }

    LaunchedEffect(viewModel) { viewModel.events.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                when (tab) {
                    AssetTab.PHYSICAL -> physicalEditor = true
                    AssetTab.VIRTUAL -> virtualChoice = true
                    AssetTab.WISHLIST -> newWishlist = true
                }
            }) { Icon(Icons.Rounded.Add, contentDescription = "添加${tab.label}") }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text("资产", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("记录拥有，也记录每一份心愿", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssetTab.entries.forEach { item ->
                        FilterChip(selected = tab == item, onClick = { tab = item }, label = { Text(item.label) })
                    }
                }
            }
            item { OverviewCard(tab, state) }
            when (tab) {
                AssetTab.PHYSICAL -> {
                    if (state.physicalAssets.isEmpty()) item { EmptyAssets("还没有实物资产", "点击右下角记录一次购买") }
                    items(state.physicalAssets, key = PhysicalAsset::id) { asset ->
                        PhysicalAssetCard(asset) { selectedPhysicalId = asset.id }
                    }
                }
                AssetTab.VIRTUAL -> {
                    if (state.virtualAssets.isEmpty()) item { EmptyAssets("还没有虚拟资产", "订阅与储值余额都可以在这里管理") }
                    items(state.virtualAssets, key = VirtualAsset::id) { asset ->
                        VirtualAssetCard(asset) { selectedVirtualId = asset.id }
                    }
                }
                AssetTab.WISHLIST -> {
                    if (state.wishlist.isEmpty()) item { EmptyAssets("愿望清单是空的", "写下目标，慢慢把它变成现实") }
                    items(state.wishlist, key = WishlistItem::id) { item ->
                        WishlistCard(
                            item = item,
                            onEdit = { editWishlist = item },
                            onPurchase = { purchaseWishlist = item },
                            onDelete = { deleteWishlist = item },
                        )
                    }
                }
            }
        }
    }

    if (physicalEditor) {
        PhysicalAssetEditorSheet(
            accounts = state.accounts,
            categories = state.categories,
            onDismiss = { physicalEditor = false },
            onSave = { input -> viewModel.savePhysical(null, input) { physicalEditor = false } },
        )
    }
    state.physicalAssets.firstOrNull { it.id == selectedPhysicalId }?.let { asset ->
        val usages by remember(asset.id) { viewModel.observeUsages(asset.id) }.collectAsStateWithLifecycle(emptyList())
        PhysicalAssetDetailSheet(
            asset = asset,
            usages = usages,
            onDismiss = { selectedPhysicalId = null },
            onAddUsage = { quantity, date, note -> viewModel.addUsage(asset.id, quantity, date, note) {} },
            onSold = { date, price -> viewModel.markSold(asset.id, date, price) {} },
            onRetire = { viewModel.markRetired(asset.id) {} },
            onDelete = { viewModel.deletePhysical(asset.id) { selectedPhysicalId = null } },
        )
    }
    if (virtualChoice) {
        AlertDialog(
            onDismissRequest = { virtualChoice = false },
            title = { Text("添加虚拟资产") },
            text = { Text("订阅支持自动续费；储值支持充值、余额和消费记录。") },
            confirmButton = {
                TextButton(onClick = { virtualChoice = false; subscriptionEditor = true }) { Text("订阅服务") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { virtualChoice = false; storedEditor = true }) { Text("储值账户") }
                    TextButton(onClick = { virtualChoice = false }) { Text("取消") }
                }
            },
        )
    }
    if (subscriptionEditor) {
        SubscriptionEditorSheet(
            accounts = state.accounts,
            categories = state.categories,
            onDismiss = { subscriptionEditor = false },
            onSave = { name, amount, category, firstPayment, frequency, account, categoryId, note ->
                viewModel.createSubscription(name, amount, category, firstPayment, frequency, account, categoryId, note) {
                    subscriptionEditor = false
                }
            },
        )
    }
    if (storedEditor) {
        StoredValueEditorDialog(
            onDismiss = { storedEditor = false },
            onSave = { name, category, note -> viewModel.createStoredValue(name, category, note) { storedEditor = false } },
        )
    }
    state.virtualAssets.firstOrNull { it.id == selectedVirtualId }?.let { asset ->
        val entries by remember(asset.id) { viewModel.observeStoredValueEntries(asset.id) }.collectAsStateWithLifecycle(emptyList())
        VirtualAssetDetailSheet(
            asset = asset,
            entries = entries,
            onDismiss = { selectedVirtualId = null },
            onActiveChange = { viewModel.setSubscriptionActive(asset.id, it) },
            onTopUp = { storedAction = asset.id to true },
            onConsume = { storedAction = asset.id to false },
            onDelete = { viewModel.deleteVirtual(asset.id) { selectedVirtualId = null } },
        )
    }
    storedAction?.let { (assetId, topUp) ->
        StoredValueActionDialog(
            topUp = topUp,
            accounts = state.accounts,
            categories = state.categories,
            onDismiss = { storedAction = null },
            onConfirm = { amount, account, category, date, note ->
                if (topUp) viewModel.topUp(assetId, amount, account, category, date, note) { storedAction = null }
                else viewModel.consume(assetId, amount, date, note) { storedAction = null }
            },
        )
    }
    if (newWishlist || editWishlist != null) {
        WishlistEditorDialog(
            existing = editWishlist,
            onDismiss = { newWishlist = false; editWishlist = null },
            onSave = { name, price, category, note ->
                val existing = editWishlist
                if (existing == null) viewModel.createWishlist(name, price, category, note) { newWishlist = false }
                else viewModel.updateWishlist(existing.id, name, price, category, note) { editWishlist = null }
            },
        )
    }
    purchaseWishlist?.let { item ->
        PurchaseWishlistSheet(
            item = item,
            accounts = state.accounts,
            categories = state.categories,
            onDismiss = { purchaseWishlist = null },
            onPurchase = { account, category, date, convert ->
                viewModel.purchaseWishlist(item.id, account, category, date, convert) { purchaseWishlist = null }
            },
        )
    }
    deleteWishlist?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteWishlist = null },
            title = { Text("删除这个愿望？") },
            text = { Text("已生成的历史流水不会删除。") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteWishlist(item.id) { deleteWishlist = null } }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { deleteWishlist = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun OverviewCard(tab: AssetTab, state: AssetsUiState) {
    val title: String
    val value: String
    val subtitle: String
    when (tab) {
        AssetTab.PHYSICAL -> {
            title = "实物资产"
            value = Money.format(state.physicalAssets.filter { it.status == PhysicalAssetStatus.ACTIVE }.sumOf { it.priceCents }, true)
            subtitle = "${state.physicalAssets.size} 件物品 · 按购入价汇总"
        }
        AssetTab.VIRTUAL -> {
            title = "虚拟资产"
            value = Money.format(state.virtualAssets.filter { it.type == VirtualAssetType.STORED_VALUE }.sumOf { it.balanceCents }, true)
            subtitle = "${state.virtualAssets.count { it.type == VirtualAssetType.SUBSCRIPTION }} 个订阅 · 储值总余额"
        }
        AssetTab.WISHLIST -> {
            title = "愿望清单"
            value = Money.format(state.wishlist.filter { !it.purchased }.sumOf { it.targetPriceCents }, true)
            subtitle = "${state.wishlist.count { !it.purchased }} 个待实现愿望 · 目标总额"
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .75f))
        }
    }
}

@Composable
private fun PhysicalAssetCard(asset: PhysicalAsset, onClick: () -> Unit) {
    Card(onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.DevicesOther, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(asset.name, style = MaterialTheme.typography.titleLarge)
                Text("${asset.category.ifBlank { "未分类" }} · ${AssetCostCalculator.holdingDays(asset)} 天", color = MaterialTheme.colorScheme.onSurfaceVariant)
                AssetCostCalculator.currentCostCents(asset)?.let {
                    Text("${if (asset.costMode.name == "BY_DAY") "日均" else "单次"} ${Money.format(it, true)}", color = MaterialTheme.colorScheme.primary)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Money.format(asset.priceCents, true), fontWeight = FontWeight.SemiBold)
                Text(asset.status.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun VirtualAssetCard(asset: VirtualAsset, onClick: () -> Unit) {
    Card(onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (asset.type == VirtualAssetType.SUBSCRIPTION) Icons.Rounded.Subscriptions else Icons.Rounded.Savings,
                null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(asset.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    if (asset.type == VirtualAssetType.SUBSCRIPTION) "${asset.frequency?.label} · 下次 ${asset.nextRenewalOn}"
                    else "储值余额",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Money.format(if (asset.type == VirtualAssetType.SUBSCRIPTION) asset.amountCents else asset.balanceCents, true), fontWeight = FontWeight.SemiBold)
                if (asset.type == VirtualAssetType.SUBSCRIPTION) Text(if (asset.active) "自动续费" else "已暂停", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun WishlistCard(item: WishlistItem, onEdit: () -> Unit, onPurchase: () -> Unit, onDelete: () -> Unit) {
    Card {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (item.purchased) Icons.Rounded.CheckCircle else Icons.Rounded.FavoriteBorder,
                    null, tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleLarge)
                    Text(item.category.ifBlank { "未分类" }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(Money.format(item.targetPriceCents, true), style = MaterialTheme.typography.titleLarge)
            }
            if (item.note.isNotBlank()) Text(item.note, modifier = Modifier.padding(top = 10.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                if (!item.purchased) {
                    TextButton(onClick = onEdit) { Text("编辑") }
                    TextButton(onClick = onPurchase) { Icon(Icons.Rounded.CardGiftcard, null); Text("已实现") }
                    TextButton(onClick = onDelete) { Text("删除") }
                } else {
                    Text("已于 ${item.purchasedOn} 实现", color = MaterialTheme.colorScheme.primary)
                    if (item.physicalAssetId == null) TextButton(onClick = onDelete) { Text("删除") }
                }
            }
        }
    }
}

@Composable
private fun EmptyAssets(title: String, subtitle: String) {
    Card {
        Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
