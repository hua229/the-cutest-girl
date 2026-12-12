# the cutest girl — 技术交接

当前版本：**5.0.6**，`versionCode=52`。界面规范见 [设计系统](docs/design-system.md)，版本摘要见 [变更历史](docs/changelog.md)。

## 当前界面

- 三个主页共用白色磨砂标题栏和底栏。页头标题为 24sp，右侧依次是新增和设置，各保留 48dp 热区。穿搭的 `MonthNavRow` 和饮食的 `DateNavRow` 共用日期栏布局，与标题栏间隔 6dp。点滴只保留标题栏。
- 穿搭按月查询、按归属日分组，组内两列 4:5 照片。饮食仍按日查询。切换范围时重置列表位置，同月或同日刷新保留位置。
- 穿搭选月浮窗按年读取有记录的月份，饮食日历按月读取有记录的日期。新增和编辑保留 `AppDatePickerDialog`。通知定位到指定月份的日期标题。
- 餐卡按照片、正文、上传人排列，回复单独显示 `replyName`。照片缺失重试同步，解码失败重试本地读取。
- 列表按实测页头高度预留空间。滚动时胶囊保持固定，点击标题可回到顶部。
- 纪念日「第 / 还有」为 20sp。数字与「天」共用文字基线，单位字号为数字的 75%；使用实际系统字宽，在最高 52sp 内适配整行。
- 字体使用 `FontFamily.Default`，保留系统字号缩放。页面保持浅深主题与克制的玫粉点缀，内容卡实色，底部导航保留 Haze、滑块、长按拖动和触觉反馈。
- 设置首页连接我的信息、外观、云同步、数据备份与后台设置五个独立页面。主题偏好仅保存在本机，不进入记录同步或身份备份。
- 业务图标通过 `ArtworkIcon` 共用图片资源，顶部栏的设置和新增使用独立描边矢量。原图和提示词在 `output/imagegen/ios-icons/`。原生 image 工具未返回模型编号，不能声明已经核验为 Image2。

## 关键代码

- `MainActivity.kt`：主题、系统栏和通知入口。
- `ui/AppRoot.kt`：三个主栏、统一设置与导航状态。
- `ui/components/Common.kt` 提供日期栏和共用输入组件。`HomeCalendar.kt` 渲染主页日历，`PeriodContent.kt` 管理按月或按日订阅和切换过渡。
- `ui/components/Glass.kt` 和 `GlassBottomBar.kt` 负责上下栏材质、底栏滑块和切页手势。可见底栏高 60dp，触控区基准高度 80dp。
- `ui/components/ArtworkIcon.kt` 使用未着色的衣架、餐盘、爱心原图。
- `ui/event/EventScreen.kt`：纪念日天数排版和宽度适配。
- `ui/theme/`：浅深颜色、排版、形状及本机主题偏好。
- `data/`、`sync/`：Room v6、照片草稿、备份恢复、WebDAV 和结构化同步状态。

`FloatingTopBar` 接收标题、设置与新增回调，以及可选的返回顶部动作和日期内容。

## 构建与检查

使用 JDK 17；签名配置沿用项目既有设置，不创建替代密钥。密钥、账号、本地配置、安装包和个人备份不提交到仓库。

```powershell
./gradlew.bat :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --offline
```

正常安装包由版本号动态命名。隔离 UI 验证使用：

```powershell
./gradlew.bat :app:assembleDebug -PverificationApp -I tools/ios_ui_verification.init.gradle --offline
python tools/ios_ui_refinement_qa.py --checks entrypoints navigation dates
```

日期回归脚本只允许 emulator-5556 或 emulator-5558 与隔离包，使用合成记录，不保存或删除测试内容、不访问真实云端；结束时还原显示设置和外观并校验记录摘要。首次运行前按脚本说明准备合成夹具。

当前 5.0.6 按月版使用 `_monthly.apk` 和 GHCR 标签 `5.0.6-monthly`。原 `v5.0.6` Git 标签和同名 Release 的标准包保留按日版。详见[按月版验收](deliverables/release-v5.0.6/monthly.md)。

历史版本 5.0.1 已通过 Kotlin / AndroidTest 编译、19 项 JVM 单测与 11 项定向 UI 检查；lint 为 0 错误、6 警告、2 信息。正常包及签名核验通过。详细范围和分阶段截图见 `deliverables/release-v5.0.1.json` 与 `deliverables/release-v5.0.1/validation.md`。

5.0.1 的数据、同步、备份和作者权限代码未改动，未重复此前的 33 项设备后台回归。5.0.0 与更早 UI 验收继续保留原版本归属，不改写历史报告。

## 修改约束

1. 修改 UI 时保留记录归属、评论权限、照片草稿、未保存确认和通知定位。
2. 主题切换使用同一 Compose 根树，保留导航、草稿及滚动位置。
3. 不重新引入装饰标语、重复提示或输入示例；保留字段名称、实际状态和必要确认。
4. 数据、同步或备份逻辑变动需要相应设备回归；仅布局变化按影响范围验证。
5. 发布版本号由用户决定；当前为 5.0.6 / 52。Git 提交和远端同步结果单独核验。
