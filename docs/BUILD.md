# 构建、签名与安装

## 环境要求

- Windows PowerShell（其他支持 Android Gradle Plugin 的系统也可）。
- JDK 17。
- Android SDK Platform 35、Build Tools 35.0.0。
- 工程使用 Gradle Wrapper 8.9、AGP 8.7.3、Kotlin 2.0.21。
- `minSdk 26`，`compileSdk/targetSdk 35`。

本次构建使用：

- JDK：`D:/Dev/apps/jdk/jdk-17.0.20.1+1`
- SDK：`D:/Dev/apps/android-sdk`

## SDK 配置

在工程根目录创建或修改 `local.properties`：

```properties
sdk.dir=D:\\Dev\\apps\\android-sdk
```

将路径替换为自己的 SDK 位置。`local.properties` 是本机文件，不应提交到版本控制。

## 构建

```powershell
cd Ledger
./gradlew.bat :app:assembleDebug
```

输出：`app/build/outputs/apk/debug/app-debug.apk`。

构建 Release：

```powershell
./gradlew.bat :app:assembleRelease
```

输出：`app/build/outputs/apk/release/app-release.apk`。Release 开启 R8 和资源压缩。

## 本地签名

当工程根目录存在 `release.jks` 和 `keystore.properties` 时，Release 自动签名。属性格式如下：

```properties
storeFile=release.jks
storePassword=你的密码
keyAlias=你的别名
keyPassword=你的密码
```

密码不会写入 Gradle 脚本；这两个敏感文件均被 `.gitignore` 排除。若要在另一台机器构建可覆盖升级的 APK，必须同时迁移它们。若没有签名配置，Gradle 会生成未签名 Release，需要自行签名后才能安装。

校验签名：

```powershell
D:/Dev/apps/android-sdk/build-tools/35.0.0/apksigner.bat verify --verbose --print-certs dist/Ledger-v1.0.0.apk
```

## 安装

连接开启 USB 调试的 Android 设备：

```powershell
adb devices
adb install -r "E:/WorkBuddy/账本/Ledger/dist/Ledger-v1.0.0.apk"
```

也可以把 APK 复制到手机，在文件管理器中安装，并按系统提示允许该来源安装应用。首次安装后，后续版本必须使用相同包名和签名才能覆盖升级。

## 测试与检查

```powershell
./gradlew.bat :app:testDebugUnitTest
./gradlew.bat :app:lintDebug
./gradlew.bat :app:compileDebugAndroidTestKotlin
```

连接真机或模拟器后，可实际执行设备端 Room 集成测试：

```powershell
./gradlew.bat :app:connectedDebugAndroidTest
```

### 中文路径注意事项

Android 构建已通过 `android.overridePathCheck=true` 支持当前中文工作区。但本机 Gradle 8.9 的测试工作进程在中文路径下会出现 `ClassNotFoundException`。这不是测试被跳过的理由：本次验证通过临时纯英文目录联接实际运行了测试。

日常开发最简单的办法是把工程复制到纯英文路径后执行完整测试。也可创建临时目录联接：

```powershell
New-Item -ItemType Junction -Path E:/WorkBuddy/LedgerBuild -Target E:/WorkBuddy/账本/Ledger
cd E:/WorkBuddy/LedgerBuild
./gradlew.bat :app:testDebugUnitTest :app:lintDebug
cd E:/WorkBuddy/账本/Ledger
[System.IO.Directory]::Delete('E:/WorkBuddy/LedgerBuild')
```

最后一步只删除目录联接，不要使用递归删除。

## 完全离线检查

应用源码未声明 `android.permission.INTERNET`。WorkManager 会合并唤醒、前台服务和网络状态读取权限，用于自身后台调度；应用没有任何网络接口、在线服务、统计上报或远程配置。
