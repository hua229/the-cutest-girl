# the cutest girl 🩷

记录女朋友的穿搭、三餐和日常小事的 Android App，给两个人用。

**[下载 5.0.6 穿搭按月版 APK](https://github.com/hua229/the-cutest-girl/releases/download/v5.0.6/the_cutest_girl_v5.0.6_monthly.apk)** · [SHA-256 校验文件](https://github.com/hua229/the-cutest-girl/releases/download/v5.0.6/the_cutest_girl_v5.0.6_monthly.apk.sha256)

请选择文件名带 `_monthly` 的安装包。打开穿搭页后，顶部显示年月，下方按日排列照片。同一 Release 中的 `the_cutest_girl_v5.0.6.apk` 是早先的按日版。两版均为 5.0.6（52），使用同一签名。

- 界面：Jetpack Compose（Material 3，克制的 iOS 风格、低饱和玫粉点缀、浅深主题与悬浮玻璃导航）
- 数据：Room 数据库；数据默认只在本机，开启同步后两台手机通过私有坚果云 WebDAV 目录互相同步
- 最低支持 Android 8.0（minSdk 26）
- 当前版本：`5.0.6`（versionCode 52）

## 功能

| 底部导航 | 功能 |
| --- | --- |
| 穿搭 | 按月浏览，照片按日期从新到旧分组，显示月日和星期 |
| 饮食 | 按天记录三餐，照片下依次显示正文和上传人，回复单独署名 |
| 点滴 | 纪念日自动算「第 N 天 / 还有 N 天」，日常点滴可配图文 |

三个主页的右上角从左到右依次为**新增**和**设置**。设置进入同一个分组首页，再进入五个独立模块；返回后回到原主页。底部保留「穿搭 / 饮食 / 点滴」三栏，图标下增加中文标签，悬浮胶囊支持点按及长按拖动切换。

| 设置模块（独立页面） | 内容 |
| --- | --- |
| 我的信息 | 昵称（会同步给对方） |
| 外观 | 跟随系统（默认）、浅色、深色；只保存在本机 |
| 云同步 | 坚果云 WebDAV 服务器、账号、应用密码、立即同步 |
| 数据备份 | 导出记录、照片和设备身份为 ZIP；新机可从备份恢复 |
| 后台不被冻结 | 加入电池优化白名单，避免后台同步被系统掐断 |

### 5.0.6 界面

- 三个主页共用白色磨砂标题栏和底栏。浅色模式沿用冷白页面与白色内容卡，深色模式保留原有页面和卡片配色。
- 穿搭按月浏览。左右箭头切换月份，点年月展开选月浮窗，有穿搭的月份带小圆点。点「回到本月」返回当前月。
- 照片按「归到」日期分组，每天单独起行。点顶栏的加号可继续添加或管理照片。本月默认今天，其他月份默认 1 日，均可改日期。
- 饮食按天浏览。点日期打开日历，有餐食的日期带小圆点。点「回到今天」返回当天。两页的选择互不影响。
- 浮窗内点标题可快速换年，点月份或日期立即切换。点浮窗外或按返回键取消。
- 滚动后点标题回到顶部。底栏的衣架、餐盘和爱心沿用原图，淡粉选中块只在图案背后。点按或长按拖动都能切换页面。
- 餐卡照片外边距为 3dp，点照片可放大。缺图时可重试同步，本地文件加载失败时可重试读取。
- 主题切换保留当前页面和未保存内容。新增、编辑共用常驻字段名，跟随系统字号。

[设计规范](docs/design-system.md) · [架构说明](docs/architecture.md) · [变更历史](docs/changelog.md) · [按月版验收](deliverables/release-v5.0.6/monthly.md)

## 同步与权限

ZIP 备份恢复、部分同步状态（`Partial`）及相关回归支持沿用 5.0.0 的实现，字段归属、删除墓碑和照片草稿规则不变。

两台手机都填**同一个坚果云账号**并开启同步：

- 记录：`/thecutestgirl/records/<id>.json`
- 删除墓碑：`/thecutestgirl/records/T_<id>.json`
- 照片：`/thecutestgirl/photos/<name>.jpg`

需要这些系统权限：

- `INTERNET`：访问坚果云 WebDAV
- `POST_NOTIFICATIONS`：对方有新内容时提醒（Android 13+）
- `RECEIVE_BOOT_COMPLETED`：开机后恢复后台同步任务
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`：设置页「后台不被冻结」入口

应用密码使用 Android Keystore 加密后保存在本机，不写入备份、不打印日志。换手机或卸载重装后需要重新填一次应用密码。

## 构建

要求 **JDK 17**（Gradle 8.9 不支持过新的 JDK）。

`gradle.properties` 里的 `org.gradle.java.home=E:/appdate/jdk-17.0.20.1+1` 是**本机专用路径**；换电脑时改成自己的 JDK 17 路径，或删掉该行并在命令行设置 `JAVA_HOME`：

```bash
# Windows PowerShell
$env:JAVA_HOME = "C:\path\to\jdk-17"
$env:GRADLE_USER_HOME = "C:\path\to\gradle-home"   # 可选
$env:TCG_SIGNING_STORE_FILE = "C:\private\the-cutest-girl-debug.keystore"
./gradlew.bat :app:assembleDebug --offline
```

当前普通 debug 产物命名为 `app/build/outputs/apk/debug/the_cutest_girl_v5.0.6_debug.apk`，文件名由 `versionName` 与构建变体动态生成。构建优先读取本机 `.signing/the-cutest-girl-debug.keystore`，也可通过上面的环境变量指定；密钥不提交到 Git。5.0.6 沿用 4.3.1 的固定证书 SHA-256：`b57546d5a5d3b7e4f395bded269c37ecb34cd7bc22cd9676d573588446221547`，不匹配时停止打包。

5.0.0 历史交付副本：`deliverables/the_cutest_girl_v5.0.0.apk`，包名 `com.thecutestgirl.app`，版本 `5.0.0` / `46`；已通过 APK Signature Scheme v2 校验。文件 SHA-256：`b4d9e6ce46adbff0efa24152357679674ad59d275f37fedc740664a3ab01da9d`。5.0.1 安装包：`deliverables/the_cutest_girl_v5.0.1.apk`；版本 `5.0.1` / `47`，沿用固定证书，详情见 `deliverables/release-v5.0.1.json`。

4.3.1 使用新固定签名：旧版原签名密钥已无法找到，因此旧签名用户首次升级前需要完整备份并迁移数据；不能仅靠提高版本号实现覆盖安装。已迁移到该固定证书的安装可继续覆盖升级至 5.0.6。需要独立安装的开发验证包时使用 `-PverificationApp`，它不替换日常应用。

## 测试

```bash
# 纯函数单元测试（照片列表、日期解析、穿搭分组、日历排布、同步状态、主题档位）
./gradlew.bat :app:testDebugUnitTest --offline

# 编译 + 静态检查
./gradlew.bat :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin :app:lintDebug --offline
```

UI 回归使用独立包名 `com.thecutestgirl.app.verification.iosui` 与合成记录：

```powershell
./gradlew.bat :app:assembleDebug -PverificationApp -I tools/ios_ui_verification.init.gradle --offline
# 安装到测试模拟器 emulator-5556 后：
python tools/ios_ui_fixture.py --seed
# 按需运行定向检查，去掉 --checks 参数可运行完整套件
python tools/ios_ui_refinement_qa.py --checks entrypoints navigation dates
python tools/ios_ui_qa.py --groups settings themes navigation responsive --output .verification/ui-refinement/qa-system
python tools/ios_ui_state_qa.py --checks state gallery
```

验证报告和截图写入 `.verification/ui-refinement/` 的对应目录；脚本结束时恢复模拟器显示设置及外观，含合成记录的测试会核对内容哈希。`syncstate` 仅临时注入隔离包的模拟失败状态并还原，不访问真实云端。历史 UI 验收结果见 `deliverables/ui-refinement/validation.md`。

设备回归（36 项，Room + WebDAV 夹具 + ViewModel + 备份恢复）：

```bash
# 1) 起本地测试服务器
python tools/sync_test_server.py --port 18765 --root .verification/dav

# 2) 构建验证变体（applicationId 会加 .verification，绝不碰正式包数据）
./gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest -PverificationApp --offline

# 3) 安装并运行
adb install -r -t app/build/outputs/apk/debug/the_cutest_girl_v5.0.6_debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r com.thecutestgirl.app.verification.test/com.thecutestgirl.app.sync.SyncRegressionRunner
```

模拟器需要能访问本机测试服务，且 Android 已确认网络连接可用，WorkManager 才会调度即时同步。回归后重新运行不带 `-PverificationApp` 的 `:app:assembleDebug`，以生成正常安装包。

## 项目结构

```
TheCutestGirl/
├── app/src/main/java/com/thecutestgirl/app/
│   ├── MainActivity.kt            # 入口：主题、通知落点、启动维护
│   ├── data/                      # Room 实体/DAO/迁移、照片、设置、备份导出与恢复
│   ├── sync/                      # WebDAV 客户端、同步引擎、WorkManager、状态/错误模型
│   └── ui/                        # AppRoot + 页面（穿搭/饮食/点滴/设置/编辑页）+ 组件 + 主题
├── app/src/test/                  # JVM 纯函数测试
├── app/src/androidTest/           # 设备回归（SyncRegressionRunner）
├── app/schemas/                   # Room schema（迁移对照）
├── docs/                          # 设计、架构、版本记录及 archive/ 历史规范
├── deliverables/                  # 各版本验收报告
├── tools/                         # 隔离模拟器测试与 WebDAV 夹具
└── .verification/                 # 测试证据（截图、回归输出）
```

## 注意

- 不开启同步时，数据只在这台手机上；卸载 App 会一起删除。
- 需要备份时在任一主页右上角「设置」→「数据备份」→「导出备份」导出 zip（数据库 + 照片，不含密码）。
- 换机时，在空安装的「数据备份」页选择「从备份恢复」，核对记录和照片数量后确认。恢复完成后可重新配置云同步。
- 详细设计、历史版本与不可违反的约束见 `AI_HANDOFF.md`。
