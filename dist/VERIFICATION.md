# 实际验证记录

验证日期：2026-12-03。

## 已通过

- `:app:testDebugUnitTest`：12 项测试，0 失败。
  - 精确金额、负数、两位小数、溢出与格式化。
  - 月末、短月、闰年和周期间隔。
  - 转账排除、分类统计、上一期与趋势。
  - 日均/单次成本、余量和目标。
  - 备份 JSON 实体及枚举往返。
- `:app:assembleDebug`：成功。
- `:app:compileDebugAndroidTestKotlin`：成功，设备端测试源码可编译。
- `:app:lintDebug`：成功，无 Lint 阻断。
- `:app:assembleRelease`：成功，包含 R8 和资源压缩。
- APK v2 签名验证：成功，1 个 RSA 2048 位签名者。
- AAPT 包信息：`com.workbuddy.ledger`，versionCode 1，versionName 1.0.0，minSdk 26，targetSdk 35。
- AAPT 权限检查：没有 `android.permission.INTERNET`。
- IDE 源码诊断：0 个错误或警告。
- 最终源码未发现残留占位标记。

最终合并权限：`POST_NOTIFICATIONS`、`RECEIVE_BOOT_COMPLETED`、`WAKE_LOCK`、`ACCESS_NETWORK_STATE`、`FOREGROUND_SERVICE`。后三项来自 WorkManager 的本地后台调度；应用不提供网络功能。

## 最终交付文件

- 文件：`dist/Ledger-v1.0.0.apk`
- 大小：1,991,922 字节
- SHA-256：`3CCFFCBABE376C13AA57FD8F9078E72CBD446D2A3F1DF521E397B5495A24A3C0`
- 签名证书 SHA-256：`555ae89c9e39bc09847b6cc43aa659d1de3bc96b2d785efa6912feaf6213fbeb`

## 未执行的项目

- 本次 `adb devices -l` 没有发现已连接设备，也没有可用模拟器。
- 因此未执行 `connectedDebugAndroidTest`，未进行真机安装、触摸操作或深浅色截图检查。
- `LedgerIntegrationTest` 与 `BackupCsvRoundTripTest` 已完成并通过编译，但仍需在有设备时实际运行。
- 通知、开机补执行和不同厂商节电策略下的延迟尚未做真机验证。

以上未执行项目不应视为已通过。

## 中文路径说明

Gradle 测试工作进程在原始中文路径下出现类加载失败。通过临时纯英文目录联接实际执行了上述测试和检查，并在每次完成后删除联接；没有跳过失败测试或伪造结果。普通 APK 构建也可直接在中文工作区完成。
