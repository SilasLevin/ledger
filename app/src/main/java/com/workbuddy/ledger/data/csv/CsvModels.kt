package com.workbuddy.ledger.data.csv

import com.workbuddy.ledger.core.database.AccountEntity
import com.workbuddy.ledger.core.database.PhysicalAssetEntity
import com.workbuddy.ledger.core.database.TransactionEntity
import com.workbuddy.ledger.core.database.VirtualAssetEntity
import com.workbuddy.ledger.core.database.WishlistItemEntity

enum class CsvModule(val label: String, val fileName: String) {
    TRANSACTIONS("收支流水", "transactions.csv"),
    ACCOUNTS("账户", "accounts.csv"),
    PHYSICAL_ASSETS("实物资产", "physical-assets.csv"),
    VIRTUAL_ASSETS("虚拟资产与订阅", "virtual-assets.csv"),
    WISHLIST("愿望清单", "wishlists.csv"),
}

data class CsvPreview(
    val module: CsvModule,
    val accounts: List<AccountEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val physicalAssets: List<PhysicalAssetEntity> = emptyList(),
    val virtualAssets: List<VirtualAssetEntity> = emptyList(),
    val wishlistItems: List<WishlistItemEntity> = emptyList(),
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
) {
    val rowCount: Int get() = accounts.size + transactions.size + physicalAssets.size + virtualAssets.size + wishlistItems.size
}
