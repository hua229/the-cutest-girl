# 5.0.6 穿搭按月版

2026-12-12 · versionCode 52 · `com.thecutestgirl.app`

**[按月版 APK](https://github.com/hua229/the-cutest-girl/releases/download/v5.0.6/the_cutest_girl_v5.0.6_monthly.apk)** · [SHA-256 校验文件](https://github.com/hua229/the-cutest-girl/releases/download/v5.0.6/the_cutest_girl_v5.0.6_monthly.apk.sha256)

同一 GitHub Release 保留两个版本。按月版使用 `the_cutest_girl_v5.0.6_monthly.apk`，对应 `ghcr.io/hua229/the-cutest-girl:5.0.6-monthly`。原始 Git 标签 `v5.0.6`、标准 APK 及 GHCR 标签 `5.0.6` 继续对应[按日版](validation.md)。

## 本次改动

- 主页用月首、月末限制穿搭查询，照片按「归到」日期从新到旧分组。每组显示月日和星期，单数张照片不会与下一天混排。通知可跳转到目标月内的日期标题。
- 左右箭头按月切换。点年月可查看全年十二个月、切换年份或选择月份。圆点标出有记录的月份。饮食仍按天选择。
- 新增穿搭时，本月默认今天，其他月份默认 1 日，归属日可改。管理照片按具体日期计数。数据库结构、同步协议和安装版本号均保留。

## 构建与签名

| 项目 | 结果 |
| --- | --- |
| Kotlin、AndroidTest 编译及正常 Debug APK | 离线构建通过 |
| JVM 单元测试 | 25 项通过，0 失败，0 跳过。覆盖奇数行分组、通知定位、无效记录、闰日和跨年新增默认日期 |
| Lint | 0 错误、7 个已有警告 |
| 签名 | Gradle 固定签名检查与 apksigner v2 验证通过 |
| APK | 21,010,440 字节，SHA-256 为 `dc9cc057689672741b79292c1efa5956f2576ffd1125503b11b1d7fb3e82b798` |
| 证书 SHA-256 | `b57546d5a5d3b7e4f395bded269c37ecb34cd7bc22cd9676d573588446221547` |

## Android 15 模拟器

隔离包载入 8 条穿搭、6 条饮食和 4 条点滴合成记录。运行 `python tools/ios_ui_refinement_qa.py --checks navigation dates`，6 项检查全部通过。测试前后记录摘要一致，显示和主题设置已恢复。

| 场景 | 检查结果 |
| --- | --- |
| 月内分组 | 12 月 12、11、10 日依次分组。11 日单张照片单独成行，点开后核对了该照片的独有备注 |
| 跨月切换 | 2027 年 1 月显示空状态和新增入口，默认 1 月 1 日。切回 12 月恢复照片。选 11 月可见 29 日缺图占位 |
| 月份浮窗 | 十二个月和记录标记与测试数据一致。翻年、快速选年、点击外部、返回键取消和「回到本月」均通过 |
| 回顶与通知 | 滚动时月份栏固定，点击标题回顶。使用 Activity 参数检查跨月穿搭、月内指定日期和点滴定位 |
| 饮食和管理 | 饮食按日浏览、日历选日和回到今天均通过。穿搭管理只计入当天 2 张照片。切换标签后保留各自选中的月份或日期 |
| 窄屏 | 320dp 宽、200% 字号下验证两页日期栏、选月浮窗及饮食日历，控件无重叠 |

本次未复测实体手机、Android 11 或真实云端同步。测试使用专用模拟器及合成照片。截图和界面树在本地 `.verification/outfit-month-v506/`，精选截图在 `deliverables/release-v5.0.6/screens/monthly/`。
