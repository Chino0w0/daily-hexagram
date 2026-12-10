# 一日一卦

一款拟在 Android 上离线使用的每日卜卦与手记应用。早上起一卦，晚上回到日历，把自己的经历写在当天本卦旁边。

这一版交付**设计方案、架构、功能清单和可操作的单文件 HTML 原型**。无需安装依赖：下载或克隆仓库后，用浏览器打开根目录的 **[index.html](index.html)**。GitHub 的文件页面展示源码，下载到本地才能直接体验交互。

## 文档索引

以下路径均相对于仓库根目录（本 README 所在目录），点击即可打开。

| 文档 | 相对路径 | 内容 |
| --- | --- | --- |
| 设计方案 | [docs/design.md](docs/design.md) | 产品定位、三个入口、同人示例、阅读与记录规则 |
| 架构 | [docs/architecture.md](docs/architecture.md) | HTML 原型实现，以及 Kotlin、Compose、Room 的 Android 架构方案 |
| 功能清单与验收 | [docs/features.md](docs/features.md) | 功能范围、验收示例、Android 实施顺序 |
| 内容与出处 | [docs/sources.md](docs/sources.md) | 原典底本、现代转述、日历等级的依据与区别 |

## 原型预览

| 今日一卦 | 六爻爻辞 | 日历手记 |
| :---: | :---: | :---: |
| ![手机上的同人示例与卦画](docs/preview-today.png) | ![初九至上九的完整爻辞](docs/preview-lines.png) | ![日历中的日期和卦评](docs/preview-calendar.png) |

| 入口 | 可以体验什么 |
| --- | --- |
| **今日一卦** | 从同人示例开始，主动起卦后记下当日本卦。读中文总结、卦辞、彖曰、象曰、河洛理数栏，以及当前卦的六条爻辞。 |
| **六十四卦** | 按卦名、全称或卦序查找。点爻画即可翻转阴阳，也可跳到互卦、综卦、错卦，查看推导与目标卦的解释。 |
| **日历手记** | 看每日卦评「吉／小吉／凶」，回看本卦，另写自己的感受和可选自评。查阅其他卦不改写记录。 |

**三步体验**：先在同人卦展开六爻，读初九「同人于门，无咎」；再点卦画最下方的初九，进入天山遁；最后回到今日起卦，去日历写下第一条手记。前两步都是查阅，不消耗当日的起卦机会。

64 卦共 **384 条爻辞**；乾「用九」、坤「用六」另列。古籍原文与现代解读分开显示。原型手记仅保存在当前浏览器，清除浏览器数据会删除手记；本仓库中不含使用者的卜卦记录。

## 修改与验证

直接体验无需工具；修改源码后可用 Node.js 运行以下命令，无需安装 npm 包：

```sh
node scripts/build.mjs
node tests/engine.cjs
node tests/readings.cjs
node scripts/build.mjs --check
```

可选的[浏览器验收脚本](tests/browser_smoke.py)会在独立浏览器配置中逐卦检查四栏与爻辞，并验证查卦、翻爻、跨日期记录和手记刷新。已安装 Python Playwright 与 Chrome 时，运行 `python tests/browser_smoke.py index.html --channel chrome`。

## Android 工程构建、测试与离线安装（v1.1.0 · P0–P5）

Android 工程位于 [`android/`](android/)，与 HTML 原型共享同一份 `src/engine.js` 与 `src/readings.js` 典籍数据，支持**宣纸浅色 / 夜墨深色主题**、**SAF 本地 JSON 备份导入导出与 Markdown 手记归档**、**Jetpack Glance 桌面微件**与**默认关闭的低打扰本地定时提醒**：

| 路径 | 职责 |
| --- | --- |
| `tools/export_android_assets.mjs` | 零依赖 Node 导出脚本，从 `src/engine.js` 与 `src/readings.js` 生成确定性 UTF-8 JSON，并支持 `--check` 字节比对与数量校验 |
| `android/app/src/main/assets/hexagrams_v1.json` | 单源导出的 64 卦、384 条爻辞、乾坤用辞与四档/三档标签资源（版本 `v1-2026-12-10`） |
| `android/core-yi/` | 纯 JVM Kotlin 模块（`:core-yi`，无 Android 依赖），承载卦序、位运算与变换核心 |
| `android/app/` | Android Compose 应用模块（`:app`，包名 `io.github.mossener.dailyhexagram`，`minSdk = 26`、`compileSdk = 35`、`targetSdk = 35`，`versionCode = 2`、`versionName = "1.1.0"`，零网络权限） |

生成与校验单源典籍资源、运行原型校验、JVM 与 Android 单元测试、Lint 检查及 Release R8 构建：

```sh
node tests/engine.cjs && node tests/readings.cjs && node scripts/build.mjs --check && node tools/export_android_assets.mjs --check
cd android && .\gradlew.bat :core-yi:test :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

在已连接的 Android 8+ 设备或 API 35 模拟器上运行 Room 迁移测试与全量端到端测试（`DailyHexagramMigrationTest` + `DailyHexagramE2ETest`）：

```sh
cd android && .\gradlew.bat :app:connectedDebugAndroidTest
```

离线安装 Debug APK（或先自行签名 `android/app/build/outputs/apk/release/app-release-unsigned.apk` 后安装 Release 包）：

```sh
cd android && .\gradlew.bat :app:assembleDebug
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```
