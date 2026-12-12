# TheCutestGirl 5.0.6 验收记录

2026-12-12 · versionCode 52 · Android 11（API 30）及 Android 15（API 35）模拟器

## 构建与安装

| 项目 | 结果 |
| --- | --- |
| Kotlin、AndroidTest 编译、Debug APK | JDK 17，离线构建通过。正常安装包为 `com.thecutestgirl.app`，最低 API 26，目标 API 35 |
| JVM 单元测试 | 22 项全部通过。其中 3 项新增用例覆盖周一开始的四周月份、闰年二月以及跨六周的十一月 |
| Lint | 0 错误、7 警告，涉及 ExifInterface、Modifier 参数位置、最低系统版本判断及资源目录、矢量路径和启动图标 |
| 设备回归 | Android 11 隔离包通过 36/36 项，覆盖 Room、WebDAV 本地服务、编辑权限、删除、草稿、同步重试及备份恢复 |
| 安装与升级 | Android 15 使用正常包从 5.0.5（51）覆盖升级到发布的 5.0.6（52），升级后启动、日历及切日通过。Android 11 已验证覆盖升级并复测最终包启动和饮食日历 |
| 固定签名 | Gradle 升级签名检查和 `apksigner verify --verbose --print-certs` 通过，单签名人，APK Signature Scheme v2 |

- 发布文件为 `the_cutest_girl_v5.0.6.apk`，共 20,977,672 字节。按项目惯例使用固定签名的正常 Debug 变体。
- APK SHA-256 为 `e608f8ae70439996a8274700784c971a1e2ac6a40c0577951b7366aa9334a5bb`。
- 证书 SHA-256 为 `b57546d5a5d3b7e4f395bded269c37ecb34cd7bc22cd9676d573588446221547`。

## 主页验收

两台模拟器均使用隔离包 `com.thecutestgirl.app.verification.iosui`，加载 8 条穿搭、6 条饮食及 4 条点滴合成记录。每台均通过 4 项日期检查和 7 项入口、权限及导航检查。另在两台模拟器共完成 5 项补充检查，合计 27 项通过。测试结束后校验了合成记录摘要。

| 场景 | 实际观察 |
| --- | --- |
| 主页按钮 | 穿搭、饮食、点滴依次点击新增和设置，均打开对应入口。420dpi 下两按钮各占 126 × 126px，等于 48 × 48dp。加号在左，设置在右 |
| 穿搭切日 | 12 月 12 日显示 6 张照片，11 日仅 1 张，点开确认了该张的独有备注。13 日无照片，显示衣架、「当天暂无穿搭」和新增入口。11 月 29 日显示该记录的缺图占位 |
| 饮食切日 | 12 月 12 日有餐食，前后一天和 11 月 29 日显示空餐次入口。两页都验证了前一天、后一天、日历选日和回到今天。切换标签后各自保留日期 |
| 日历 | 浮窗在日期行下方，星期一为首列。核对当月全部日期、控件范围和两张表各自的去重记录日期。翻月跨年、快速选年、点选收起、点外部和按返回取消均通过 |
| 滚动 | 两台模拟器在滚动后展开并取消，照片坐标不变。换日从首行开始，点标题回到顶部。最后一行照片底边为 1848px，完全露在底栏上方 |
| 新增与管理 | 空白日点「＋ 记穿搭」默认归到该日。打开照片管理，日期对应的数量为 6 张和 1 张。在 Android 11 的新增抽屉内用原日期对话框换日，数量从 6 变为 1，主页日期不变 |
| 权限与定位 | 检查了自己的正文编辑和删除入口、对方记录仅能写评论。用 Activity 参数模拟通知进入跨月穿搭和指定点滴。Android 15 另测长按拖动底栏切到点滴 |
| 窄屏和短屏 | 两台均以 320dp 宽、200% 字号检查两页日期行及日历，无文字或箭头重叠。Android 11 另测 320 × 440dp、深色、200% 字号、动画时长缩放为 0，滚动时星期仍可见，可点到 31 日 |
| 动画 | 检查 Android 15 的 13 秒模拟器录屏，观察了两页浮窗展开和收起、月份横向过渡、选日后内容切换及取消。设计时长见[设计规范](../../docs/design-system.md)，录屏未用于测量每一帧的耗时 |

### 测试中发现的问题

- 首轮两台设备翻至 11 月均漏掉 29 日的穿搭圆点。将记录日期订阅放到对应月份的网格中后重新构建，复测圆点和实际打开的占位记录均正确。
- 设备回归首轮通过 35/36 项。模拟器处于部分联网状态，WorkManager 的「失败后立即同步」超时。在临时模拟器上调整联网检测并重连测试网络，确认网络已被系统标记为可用后，原套件全部通过。随后恢复了模拟器设置。应用同步代码及测试时限均未改动。

## 复现与证据

正常包构建命令如下。

```powershell
./gradlew.bat :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --offline
```

隔离包的构建、安装与本地 WebDAV 服务准备见 [README](../../README.md#测试)。在已安装隔离 UI 包的专用模拟器上执行以下命令。Android 11 使用 `emulator-5558`，Android 15 使用 `emulator-5556`。

```powershell
python tools/ios_ui_fixture.py --seed --serial emulator-5556
python tools/ios_ui_refinement_qa.py --serial emulator-5556 --checks dates entrypoints permissions navigation
```

原始截图和录屏保留在本地交付目录 `deliverables/release-v5.0.6/screens/`，测试日志及界面树保留在 `.verification/release-v5.0.6/`。按项目约定不把这些文件、模拟器数据或签名材料提交到 Git。主要截图为 `outfit.png`、`outfit-empty.png`、`outfit-single.png`、`meal.png`、`outfit-calendar.png`、`meal-calendar.png`、`narrow-outfit-calendar.png`、`narrow-meal-calendar.png`，录屏为 `calendar506.mp4`。

## 未验证范围

没有使用实体手机、个人照片、真实坚果云账号或线上通知投递。UI 用例验证新增、编辑、管理和权限入口，不向个人资料写入记录。保存、删除和同步行为使用独立设备测试包与本地服务验证。未重跑与本次改动无关的全部历史 UI 用例。
