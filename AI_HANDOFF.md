# the cutest girl — 技术交接

当前版本：**5.0.3**，`versionCode=49`。界面规范见 [设计系统](docs/design-system.md)，版本摘要见 [变更历史](docs/changelog.md)。

## 当前界面

- 三个主页使用固定 32sp 标题，设置与新增按钮始终可见；穿搭月份/日期条和饮食日期导航常显。滚动不再改变页头尺寸或字号，点击标题仍可回到顶部。
- 顶部栏无独立框体、边框或圆角底板。全宽页面同色背景遮住滚动内容，列表按实测页头高度预留空间。
- 纪念日「第 / 还有」为 20sp。数字与「天」共用文字基线，单位字号为数字的 75%；使用实际系统字宽，在最高 52sp 内适配整行。
- 字体使用 `FontFamily.Default`，保留系统字号缩放。页面保持浅深主题与克制的玫粉点缀，内容卡实色，底部导航保留 Haze、滑块、长按拖动和触觉反馈。
- 设置首页连接我的信息、外观、云同步、数据备份与后台设置五个独立页面。主题偏好仅保存在本机，不进入记录同步或身份备份。
- 13 套业务图标及加号通过 `ArtworkIcon` 共用图片资源；原图和提示词在 `output/imagegen/ios-icons/`。原生 image 工具未返回模型编号，不能声明已经核验为 Image2。

## 关键代码

- `MainActivity.kt`：主题、系统栏和通知入口。
- `ui/AppRoot.kt`：三个主栏、统一设置与导航状态。
- `ui/components/Common.kt`：页头、日期导航及共用输入组件。
- `ui/components/Glass.kt`：固定页头与卡片表面；底栏独立保留玻璃材质。
- `ui/event/EventScreen.kt`：纪念日天数排版和宽度适配。
- `ui/theme/`：浅深颜色、排版、形状及本机主题偏好。
- `data/`、`sync/`：Room v6、照片草稿、备份恢复、WebDAV 和结构化同步状态。

`PageHeader` 保留标题、回顶部、设置与新增回调；`FloatingTopBar` 仅接收布局修饰与内容，两者均不再接收 `collapsed`。

## 构建与检查

使用 JDK 17；签名配置沿用项目既有设置，不创建替代密钥。密钥、账号、本地配置、安装包和个人备份不提交到仓库。

```powershell
./gradlew.bat :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --offline
```

正常安装包由版本号动态命名。隔离 UI 验证使用：

```powershell
./gradlew.bat :app:assembleDebug -PverificationApp -I tools/ios_ui_verification.init.gradle --offline
python tools/ios_ui_patch_qa.py
```

UI 脚本只允许固定模拟器与隔离包，使用合成记录，不保存或删除测试内容、不访问真实云端；结束时还原显示设置和外观并校验记录摘要。首次运行前按脚本说明准备合成夹具。

5.0.1 已通过 Kotlin / AndroidTest 编译、19 项 JVM 单测与 11 项定向 UI 检查；lint 为 0 错误、6 警告、2 信息。正常包及签名核验通过。详细范围和分阶段截图见 `deliverables/release-v5.0.1.json` 与 `deliverables/release-v5.0.1/validation.md`。

5.0.1 的数据、同步、备份和作者权限代码未改动，未重复此前的 33 项设备后台回归。5.0.0 与更早 UI 验收继续保留原版本归属，不改写历史报告。

## 修改约束

1. 修改 UI 时保留记录归属、评论权限、照片草稿、未保存确认和通知定位。
2. 主题切换使用同一 Compose 根树，保留导航、草稿及滚动位置。
3. 不重新引入装饰标语、重复提示或输入示例；保留字段名称、实际状态和必要确认。
4. 数据、同步或备份逻辑变动需要相应设备回归；仅布局变化按影响范围验证。
5. 发布版本号由用户决定；当前为 5.0.3 / 49。Git 提交和远端同步结果单独核验。
