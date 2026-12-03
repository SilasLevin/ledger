# 全量备份与 CSV 说明

## 数据边界

- 应用数据只保存在本机，不包含 `INTERNET` 权限，系统自动云备份已关闭。
- 全量备份用于完整迁移；CSV 用于查看、交换和追加数据。
- 两种格式都不加密。任何获得文件的人都能读取金额、备注等账目内容。
- 卸载应用不会保留本机数据库，请提前导出。

## 全量备份

### 文件结构

备份是 ZIP 文件，包含：

- `manifest.json`：格式版本、数据库版本、应用版本、创建时间和数据 SHA-256。
- `data.json`：所有模块及设置的版本化 JSON 数据。

当前备份格式为 `v1`，数据库版本为 `1`，不兼容 iThings 的备份格式。

覆盖数据包括：账户、分类、流水、预算、周期规则、周期执行记录、实物资产、使用记录、虚拟资产、储值明细、愿望清单、首启状态和主题。

### 恢复规则

1. 在“我的 → 备份与迁移 → 全量备份”点击“恢复”并选择 ZIP。
2. 应用先读取并校验，不会立刻修改数据库。
3. 预检通过后显示记录数，确认“替换并恢复”。
4. 当前全部业务数据被替换；该操作不能撤销。

校验包括格式版本、数据摘要、ID 唯一性、必填引用、账户/分类/周期/资产关联，以及“期初余额 + 全部流水 = 当前余额”。数据库写入在一个 Room 事务中完成，失败会完整回滚。

## CSV 通用规则

- 模板位于 `csv-templates`，应用内也可先导出一份实际文件作为参考。
- 编码为 UTF-8，导出带 Excel 中文兼容 BOM；导入也接受无 BOM 文件。
- 日期：`yyyy-MM-dd`，例如 `2026-12-03`。
- 金额：人民币元的十进制文本，例如 `12.34`，不要填货币符号或千分位。
- 布尔值：`true/false`、`1/0` 或 `是/否`。
- 时间戳：Unix 毫秒；留空时部分字段会使用当前时间。
- 空的可选关联字段留空，不要填写 `null`。
- 解析器支持双引号包裹的逗号、换行和空值。单个 CSV 最大 16 MB。
- 导入是追加模式，不覆盖同 ID 记录；任何行有错误时整批不导入。

## 五类模板

### 1. `accounts.csv`

字段：`id,name,type,opening_balance,balance,color,archived,created_at`。

- `type`：`CASH`、`BANK`、`WECHAT`、`ALIPAY`、`OTHER`。
- `opening_balance` 是期初余额；`balance` 是导出时余额。
- 导入流水后，受影响账户会依据“期初余额 + 数据库内全部流水”重算，避免账户与流水连续导入时重复计算。

### 2. `transactions.csv`

字段：`id,type,amount,account_id,account_name,category_id,category_name,date,note,transfer_group_id,source_type,source_id,source_key,created_at,updated_at`。

- `type`：`INCOME`、`EXPENSE`、`TRANSFER_OUT`、`TRANSFER_IN`。
- 账户按 ID 或精确名称匹配当前账本；收支分类同样必须已经存在。
- 分类类型必须与流水匹配；通用分类 `BOTH` 可用于收入或支出。
- 转账必须以相同 `transfer_group_id` 提供两条记录：同金额、同日期、不同账户，一条转入、一条转出。
- `source_*` 是资产、愿望、订阅或周期规则的稳定关联字段，手工新账通常留空。

### 3. `physical-assets.csv`

字段：`id,name,price,category,purchased_date,warranty_date,cost_mode,usage_unit,used_quantity,total_quantity,target_cost,target_date,status,sold_price,sold_date,note,purchase_transaction_id,wishlist_id`。

- `cost_mode`：`BY_DAY` 或 `BY_USAGE`。
- `status`：`ACTIVE`、`SOLD`、`RETIRED`。
- 导入不会自动产生购买支出。若购买流水 ID 不存在，记录作为独立资产档案导入并显示警告。
- CSV 不包含逐项使用日志；完整使用记录请通过全量备份迁移。

### 4. `virtual-assets.csv`

字段：`id,name,type,category,amount,balance,frequency,next_renewal_date,renewal_rule_id,active,note,created_date`。

- `type`：`SUBSCRIPTION` 或 `STORED_VALUE`。
- `frequency`：`DAILY`、`WEEKLY`、`MONTHLY`、`YEARLY`；储值账户通常留空。
- CSV 不包含周期规则本身。规则 ID 无法解析时，订阅会设为暂停，避免产生看似有效但不会执行的自动续费。
- CSV 不包含逐笔储值明细；完整迁移请使用全量备份。

### 5. `wishlists.csv`

字段：`id,name,target_price,category,note,created_date,purchased,purchased_date,purchase_transaction_id,physical_asset_id`。

导入不会触发购买扣款。关联流水或实物资产不存在时，对应关联字段会被清空，不自动补建业务记录。

## 推荐迁移方式

1. 旧设备导出全量 ZIP，并另行保存到可信位置。
2. 新设备安装同签名应用，打开后可直接恢复；恢复会替换首启产生的数据。
3. 校验账户、流水、周期和资产数量。
4. 只有在需要表格查看、部分交换或手动整理时才使用 CSV。
