# TheCutestGirl 5.0.5 验收记录

2026-12-12 · versionCode 51 · Android 8.0 及以上

## 构建和安装

| 项目 | 实测结果 |
| --- | --- |
| 编译 | JDK 17、Gradle 8.9 离线构建。应用 Kotlin 和 AndroidTest Kotlin 均编译通过，独立验证包和普通 debug APK 均构建成功 |
| JVM 单测 | 19 项通过，0 失败，0 跳过 |
| lintDebug | 0 错误，7 警告。涉及 ExifInterface、已有同步状态栏的参数顺序、两处 SDK 版本冗余、设置图标路径长度和两个启动图标的单色资源 |
| 普通包 | `com.thecutestgirl.app`，5.0.5（51），minSdk 26，targetSdk 35。Android 11 全新安装、冷启动成功，穿搭空状态、日期栏和三个标签可见 |
| 签名 | apksigner v2 通过，唯一签名证书 SHA-256 与项目固定证书相符 |
| 资源 | 比较 APK 内与源码中的三张 384 × 384 PNG，解码后的 RGBA 像素逐一相同。未改动 `AppRoot`、`ArtworkIcon`、主题文件或图案资源 |

发布文件 `the_cutest_girl_v5.0.5.apk` 由普通 debug 产物直接复制，大小为 20,961,288 字节。

- APK SHA-256 为 `15753c38c9def6ba9040d2ce6c77362e4900db429803d64c665b59e3bba35d7c`。
- 证书 SHA-256 为 `b57546d5a5d3b7e4f395bded269c37ecb34cd7bc22cd9676d573588446221547`。

## 模拟器实测

使用独立包 `com.thecutestgirl.app.verification.iosui` 和 18 条合成记录，包含 8 条穿搭、6 条饮食和 4 条点滴。主要交互使用 Android 15（API 35），另在 Android 11（API 30）检查旧系统显示和照片交互。常规画面为 1080 × 2268、420 dpi。完成检查后还原显示设置并核对合成记录摘要。

| 范围 | 结果 |
| --- | --- |
| 页面与日期栏 | 穿搭、饮食均采样到页面底色 `#F5F5F7`，饮食卡面为 `#FFFFFF`。两页的日期行均位于 y=237–363px，左右操作区各 48dp。点击标题回顶后位置恢复 |
| 切日与选日 | 两页分别切后一天、前一天，打开日历选择 12 月 1 日，点「回到今天」返回 12 月 12 日。再次打开并取消后选日保持不变。穿搭跨月切至 11 月空列表再切回 12 月，饮食在空白三餐与有记录的三餐间切换 |
| 独立状态 | 穿搭选前一天时，新增默认日期随之改变，切至饮食仍为今天。饮食切日并返回今天，穿搭继续保留原选日。穿搭仍按月查询、按天分组，饮食仍按天查询 |
| 通知定位 | 通过模拟 Activity 通知参数验证穿搭跨月落点和点滴记录定位，均通过 |
| 窄屏和大字号 | 320dp、字号 200% 下实际操作两页箭头、日期和快捷返回。两页控件边界一致，日期及快捷文字完整，热区独立且至少 48dp。穿搭列表内的原有分组长标题仍按单行规则省略 |
| 顶栏与底栏 | 穿搭、饮食、点滴均实测设置、新增、返回、点标题回顶，点按标签与长按拖动切页成功。保留原色衣架、餐盘、爱心，淡粉选中块仅在图案后。常规字号时可见底栏高 60dp，触控区高 80dp |
| 末项可见性 | 三页滚至末项时，末项下沿 y=1848px，底栏触控区始于 y=1911px，间隔 63px（24dp）。一次固定次数滑动未到穿搭末项，改为核对末项内容和实际边界后复测通过 |
| 磨砂和回退 | 使用本地模拟器自带的室内样图，分别把照片滚到上下栏背后。Android 15 只透出模糊色块，文字与图案清晰。Android 11 使用高遮盖度的半透明白色。样图只临时用于隔离数据，测试后已恢复原测试图片并校验哈希 |
| 餐卡 | 照片保持原有 3:2 裁切。按节点纵坐标核对照片、正文、上传人、回复者、回复顺序。本人可编辑正文且有删除入口，对方记录仅可评论。未保存或删除数据 |
| 照片交互 | 两个系统均实测点开大图、缺图时展示同步占位及重试入口、损坏的本地文件显示加载失败、恢复文件后点重试重新显示图片 |

原始模拟器截图保存在本机本目录的 `screens/`，按仓库规则忽略。主图为 `outfit.png`、`meal.png`、`event.png`，另存窄屏、日历、列表末尾、上下栏背景与重试场景。

## 复核命令

独立测试需要空白测试模拟器。仓库脚本在 `emulator-5556` 上校验隔离包和合成数据。先完成隔离测试，再生成普通包。

```powershell
./gradlew.bat :app:assembleDebug -PverificationApp -I tools/ios_ui_verification.init.gradle --offline
adb -s emulator-5556 install -t app/build/outputs/apk/debug/the_cutest_girl_v5.0.5_debug.apk
python -B tools/ios_ui_fixture.py --serial emulator-5556 --seed
python -B tools/ios_ui_refinement_qa.py --output .verification/release-v5.0.5/dates-final --checks dates
python -B tools/ios_ui_refinement_qa.py --output .verification/release-v5.0.5/permissions-final --checks permissions navigation
./gradlew.bat :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --offline
```

额外的滚动、截图、像素比较和临时文件故障场景在本机单独检查。以上命令只覆盖仓库内已有脚本支持的部分。

## 文件范围

- `app/build.gradle.kts` 更新版本。
- `ui/components/Common.kt`、`Glass.kt`、`GlassBottomBar.kt` 调整共享日期、照片错误回调与浮动导航。UI 路径均相对于 `app/src/main/java/com/thecutestgirl/app/`。
- `ui/outfit/OutfitScreen.kt`、`ui/meal/MealScreen.kt` 接入同一日期栏，饮食单独调整餐卡。
- `tools/ios_ui_refinement_qa.py` 更新日期、点击范围和上传人定位检查。
- `.gitignore`、`README.md`、`AI_HANDOFF.md`、`docs/architecture.md`、`docs/design-system.md`、`docs/changelog.md` 及本验收记录更新项目说明与本地文件管理。
- `ACCEPTANCE_FIXES_v4.2.0.md`、`OPTIMIZATION_PROMPT.md`、`docs/perf-ui-spec-v2.6.1.md`、`docs/prompt-glass-bottom-bar.md` 和 `docs/ui-optimization-spec-v2.6.md` 原文移入 `docs/archive/`。

## 未验证范围

未在真机验证触觉效果和不同厂商的系统栏。没有连接真实 WebDAV，未验证实际云端照片回传、双机同步或备份恢复。没有重跑完整的 33 项后台设备回归，也未在所有受支持的系统版本或深色模式下重复本次全部交互。
