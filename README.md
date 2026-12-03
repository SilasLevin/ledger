# 账本

一款完全离线的原生 Android 记账与资产管理应用。界面参考 iThings 的卡片化、图标化和详情驱动体验，围绕日常账本重新设计。应用不包含网络权限，不需要账号，也不会上传账目。

## 可直接安装

- GitHub 下载：[Ledger-v1.0.0.apk](https://github.com/SilasLevin/ledger/releases/download/v1.0.0/Ledger-v1.0.0.apk)
- 本地 APK：`dist/Ledger-v1.0.0.apk`
- 包名：`com.workbuddy.ledger`
- 版本：1.0.0（versionCode 1）
- 系统要求：Android 8.0（API 26）及以上
- 目标平台：API 35
- APK 大小：1,991,922 字节
- SHA-256：`3CCFFCBABE376C13AA57FD8F9078E72CBD446D2A3F1DF521E397B5495A24A3C0`

APK 已使用项目专用 RSA 密钥进行 v2 签名。用于后续升级的 `release.jks` 与 `keystore.properties` 保存在本机工程根目录并被 `.gitignore` 排除；请务必私下备份这两个文件，丢失后无法以同一签名覆盖升级。

## 功能

- 收入、支出、转账的新增、编辑、删除、月份切换、备注搜索和账户/分类/类型筛选。
- 多账户期初余额与实时余额；转账双方原子更新，不计入收支统计。
- 月度总预算、分类预算、超支进度；月/年趋势、分类环图、账户统计和环比。
- 固定收支、周期账单、还款与订阅到期自动入账；启动、开机和时间变化后补执行，执行键防重。
- 实物资产购买、保修、售出/退役、按日/按用量成本、使用记录、总量余量和目标成本/日期。
- 订阅首期与续费、储值充值和消费；储值消费不重复记支出。
- 愿望清单购买及转为实物资产，复用同一购买流水。
- 全量 ZIP 备份恢复；账户、流水、实物、虚拟资产和愿望五类 CSV 导入导出。
- 简体中文、浅色、深色、跟随系统；首启空白引导，不预置演示业务数据。

首版不包含投资资产、多币种、多账本、云同步、图片附件、桌面小组件、应用锁或备份加密。

## 文档

- [构建与安装](docs/BUILD.md)
- [使用指南](docs/USER_GUIDE.md)
- [备份与 CSV 字段说明](docs/BACKUP_AND_CSV.md)
- [实际验证记录](dist/VERIFICATION.md)

## 快速构建

在 Windows PowerShell 中进入本目录：

```powershell
./gradlew.bat :app:assembleDebug
./gradlew.bat :app:assembleRelease
```

Debug APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。本机签名配置存在时，Release APK 位于 `app/build/outputs/apk/release/app-release.apk`。

## 源码结构

- `core/database`：Room 实体、DAO、索引和全量快照。
- `core/work`：WorkManager、启动与系统事件补执行。
- `core/ui`：玉石绿主题、导航、通用表单。
- `domain`：金额、周期、统计和资产成本业务逻辑。
- `data/repository`：账户余额与跨模块事务。
- `data/backup`、`data/csv`：备份校验恢复及 CSV 编解码。
- `feature`：首启、账本、统计、计划、资产和设置页面。
- `csv-templates`：五类标准 CSV 表头模板。
- `app/src/test`：12 项 JVM 单元测试。
- `app/src/androidTest`：周期幂等、关联交易、储值、备份和 CSV 往返设备端测试。

## 数据与隐私

数据仅保存在应用私有 Room 数据库和 DataStore 中，系统自动云备份已关闭。卸载应用会删除本机数据，请先手动导出全量备份。备份文件未加密，应像账目原件一样妥善保管。
