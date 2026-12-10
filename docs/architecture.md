# 一日一卦 · 架构

本次运行的是根目录的 [index.html](../index.html)：一个自带样式、脚本与卦文的文件。下面同时标清原型的实现和未来 Android 的对应位置。没有 APK 或需要启动的后端。

| 职责 | HTML 原型 | Android 方案与现状 |
| --- | --- | --- |
| 界面与导航 | 今日、卦库、日历共用一套卦详情；浏览的卦与记录的本卦分开 | **已实现（P2–P5）**：单 Activity（`MainActivity`）+ Kotlin / Jetpack Compose，三个顶层目的地（`TODAY` / `LIBRARY` / `CALENDAR`）与 `XuanPaperTheme`（含宣纸浅色 / 夜墨深色及 `SettingsSheet`），共用 `HexagramDetailScreen` 与 `CalendarScreen`。`DailyHexagramApp` 绑定系统 `BackHandler` 与 `SourcePathBanner` 逐层回退一致，支持桌面微件/通知 `open_destination` 深度跳转，`DailyHexagramViewModel` 与 `CalendarViewModel` 通过 `SavedStateHandle` 恢复状态。 |
| 卦形与变换 | `src/engine.js`：文王序、上下卦、翻爻、互综错、查名 | **已实现（P1）**：`:core-yi`（`io.github.mossener.dailyhexagram.core`）无 Android 依赖纯 Kotlin JVM 实现 `HexagramEngine`、`HexagramSearch`、`Trigram` 与领域模型，由同一组卦序、变换与检索样例做 JUnit 5 对等测试。 |
| 内容与检索 | `src/readings.js`：静态卦文、爻辞、白话和卦评；64 条索引在内存检索 | **已实现（P1）**：随包 UTF-8 JSON 资源 `hexagrams_v1.json` 经 `ContentBundleParser` 解析，`:app` 的 `ReadingRepository`（`io.github.mossener.dailyhexagram.data.content`）线程安全缓存并提供 O(1) 按卦号/爻形检索。 |
| 一天一卦 | 明确点起卦才写入本地日期、本卦及当日卦评；回看只读 | **已实现（P3）**：`DailyRepository`（`data.repository`）通过 `Mutex` + Room `withTransaction` 按 `localDate` 读取或首次写入，使用 `SecureHexagramRandomizer` 等概率抽取 1..64；并发点击返回同一已有结果，且保留当日更早写入的感受与自评。 |
| 感受与日历 | 浏览器 `localStorage`；按日期取当月记录 | **已实现（P3）**：Room `DayEntryEntity`（`day_entries`，`localDate` 为主键，v1 schema 导出至 `android/app/schemas/`）；550ms 防抖与同步 `flushDraft()` 驱动月历和日详情，编辑感受不改本卦，支持 `DateRolloverMonitor` 跨午夜/时区切换。 |

## 卦形是唯一的计算依据

六爻用六个二值表示，**从初至上**，阳为 1、阴为 0。文王序号只是展示和内容引用的编号，不可直接拿它翻位。先从卦号取得爻形，变换后再从爻形反查目标卦号。

| 操作 | 对爻形 `[b1,b2,b3,b4,b5,b6]` 的处理 |
| --- | --- |
| 单爻翻转 | 仅把用户点中的 `bi` 替换为 `1-bi`。 |
| 互卦 | 新爻形为 `[b2,b3,b4,b3,b4,b5]`。 |
| 综卦 | 新爻形为 `[b6,b5,b4,b3,b2,b1]`。 |
| 错卦 | 每一位替换为 `1-bi`。 |

以同人为例，六位是 `101111`，故互卦为 `011111`（姤），综卦为 `111101`（大有），错卦为 `010000`（师）。计算结果可以与原卦相同，例如乾的综卦还是乾；界面应该照实显示。

## 原型结构与构建

```text
index.html                              已生成的单文件；直接打开
src/page.html                           页面结构、交互及样式
src/engine.js                           64 个唯一爻形，检索和变换
src/readings.js                         64 份原典、384 条爻辞及编辑导读
scripts/build.mjs                       将两个 JS 模块内嵌进页面
tools/export_android_assets.mjs         从 engine.js / readings.js 导出 Android 典籍 JSON 并做校验
tests/                                  卦序、变换和内容结构检查
docs/                                   设计、架构、功能清单及出处
android/                                Multi-module Gradle 工程（Gradle 8.13，AGP 8.13.1，Kotlin 2.2.10）
  ├── gradle/libs.versions.toml         统一版本目录（Compose BOM、Room + KSP、Navigation、Glance、WorkManager、JUnit 5）
  ├── core-yi/                          纯 JVM Kotlin 模块（:core-yi，无 Android 依赖，JUnit 5）
  └── app/                              Android Compose 应用模块（:app，包名 io.github.mossener.dailyhexagram，无联网权限）
      └── src/main/assets/hexagrams_v1.json
```

## 单源典籍导出管线

为保证 HTML 原型与 Android 原生端始终使用同一份经传与导读底本，[`tools/export_android_assets.mjs`](../tools/export_android_assets.mjs) 直接加载 `src/engine.js` 与 `src/readings.js`，按文王序 1..64 合并输出确定性 UTF-8（LF 换行）资源文件 `android/app/src/main/assets/hexagrams_v1.json`：

- 顶层包含 `contentVersion`（`v1-2026-12-10`）、`license`（CC BY-SA 4.0 与维基文库出处）和 64 条 `hexagrams`。
- 每条保留完整原典与现代转述字段，乾（#1）坤（#2）另附 `yong`，其余 62 卦不附 `yong`。
- 运行 `node tools/export_android_assets.mjs --check` 时，会在内存中重新生成 JSON 并与磁盘文件逐字节比对，同时断言 64 卦、384 条爻辞、2 条用辞、河洛四档（吉=15、小吉=20、小凶=11、凶=18）与日历三档（吉=15、小吉=20、凶=29）。

## 多模块 Gradle 结构（P0–P5）

- **`:core-yi`**（`io.github.mossener.dailyhexagram.core`，**已实现 P1**）：纯 JVM Kotlin 库（`org.jetbrains.kotlin.jvm` + `kotlinx.serialization`，Java/Kotlin 17），禁止任何 `android.*` 依赖。包含：
  - `Trigram`、`Hexagram`、`RelationKind`、`RelatedHexagrams`、`HeluoGrade`（4 档）、`CalendarGrade`（3 档，折叠 `小凶 -> 凶`）、`PersonalGrade`（5 档自评）、`LineText`、`Reading`、`ContentLicense`、`ContentBundle`；
  - `HexagramEngine`（文王 64 卦、O(1) 查卦、`bits[0]=初爻..bits[5]=上爻` 翻爻、`hu/zong/cuo`、`lineLabel`/`linePositionName`/`polarityName`/`stripLinePrefix`）；
  - `HexagramSearch`（1:1 移植 `src/engine.js` 的 NFKC + 38 字繁简映射、数字与中文序数 `一..六十四`、Unicode `U+4DC0..U+4DFF`、纯卦别名、`习坎`、`乾上离下`/`上乾下离`）；
  - `ContentBundleParser`（解析并校验 `hexagrams_v1.json`，构建 O(1) 索引）。
- **`:app`**：Android 应用模块（`minSdk = 26`、`compileSdk = 35`、`targetSdk = 35`、`versionCode = 2`、`versionName = "1.1.0"`），启用 Jetpack Compose 与 Room Gradle 插件（`schemaDirectory("$projectDir/schemas")`），`AndroidManifest.xml` 仅声明 `POST_NOTIFICATIONS` 与 `RECEIVE_BOOT_COMPLETED`（外加 WorkManager 标准内部权限 `WAKE_LOCK`、`ACCESS_NETWORK_STATE`、`FOREGROUND_SERVICE`），**零 `INTERNET` 或存储权限**。
  - `data.content.ReadingRepository`（**已实现 P1**）：通过 `AssetManager` 线程安全懒加载并缓存 `hexagrams_v1.json`。
  - `data.preferences` 与 `ui.theme`（**已实现 P2、P5**）：`ThemePreferencesRepository`（DataStore Preferences 持久化 `ThemeMode`: `SYSTEM` / `LIGHT` / `DARK`）；`XuanPaperTheme`、`DarkPalette`（`NightInkPalette` / `NightInkXuanColors`）、`XuanColors`、`applyXuanEdgeToEdge` 与 `XuanSystemBarsEffect` 统一驱动宣纸浅色与夜墨深色色板及动态系统栏对比度。
  - `data.backup` 与 `ui.settings`（**已实现 P5**）：`BackupModels`、`BackupSerializer`（schema v1 JSON、规范化载荷 SHA-256 校验和、日期/卦号/等级/2000 字严格校验）、`MarkdownJournalExporter`（按 `## YYYY年M月` 分组导出离线档案）与 `BackupRepository`（`inspectBackup()` 预览统计与 `@Transaction` 原子 `importBackup()`，支持 `MERGE_KEEP_EXISTING` 与 `OVERWRITE_CONFLICTS`）；`SettingsSheet` 通过系统 SAF `CreateDocument` / `OpenDocument` 零权限完成导入导出，并嵌入主题切换与提醒设置槽位。
  - `ui.components`（**已实现 P2、P5**）：`HexagramDiagram`（自上而下 `5 downTo 0` 渲染、`>=48dp` 触控行、`翻转初爻，初九，阳爻` 语义标签）、`MiniHexagram`（`5 downTo 0` 缩略图）、`BrandSealIcon`、`ContourBackdrop`、`GradeTag` 与 `YiIcons`（含顶栏设置图标），全部响应 `XuanColors`。
  - `ui.navigation`、`ui.detail`、`ui.library`（**已实现 P2–P5**）：3 标签底部导航栏（从卦库 `Catalog` 或日历 `Record` 进入共用详情时保持原导航高亮）、顶栏设置入口（`设置与备份`）、`TrailNode`（`Sample`/`Daily`/`Catalog`/`Record`/`Flip`/`Relation`）推演路径栈与 `SourcePathBanner`、共享 `HexagramDetailScreen` 及 `LibraryScreen`。`MainActivity`（`launchMode = "singleTop"`）处理 `open_destination`（`"today"` / `"calendar"`）冷启动与 `onNewIntent` 深度跳转，并在 `drawToday()`、`saveJournal()`、`importBackup()` 及 `dateRollover()` 后异步刷新桌面微件。
  - `data.local` 与 `data.repository`（**已实现 P3、P5**）：`DayEntryEntity`（`tableName = "day_entries"`，主键 `localDate`）、`DayEntryDao`（含批量 `upsertAll`）、`DailyHexagramDatabase`（v1，`exportSchema = true`）、`SecureHexagramRandomizer` 与实现 `DailyRecordPort` 的 `DailyRepository`。
  - `ui.calendar` 与 `lifecycle`（**已实现 P3**）：`CalendarScreen`、`CalendarGrid`、`JournalEditorCard`、`CalendarViewModel` 与 `DateRolloverMonitor` + `RolloverStateReducer`。
  - `widget`（**已实现 P5**）：Jetpack Glance `DailyHexagramWidget`（2×2 / 4×2 响应式 `SizeMode` 与日夜 `ColorProvider`）、`WidgetStateMapper`（`Uncast` vs `Cast` 及 `5 downTo 0` 爻序映射）、`DailyHexagramWidgetReceiver` 与 `DailyHexagramWidgetUpdater`（`refreshAll` / `refreshAsync`）。
  - `reminder`（**已实现 P5**）：`ReminderPreferencesRepository`（DataStore 默认全关、`08:00` / `21:00`）、`ReminderTimeCalculator`（`ZonedDateTime` 跨 DST/时区确定性延时计算）、`NotificationHelper`（低打扰通道 `daily_hexagram_reminders`）、`MorningCastReminderWorker`（仅 `originalHexId == null` 时提醒）、`EveningJournalReminderWorker`（仅 `feeling.isBlank() && selfRating.isNullOrBlank()` 时提醒）、`ReminderScheduler`（`morning_cast_reminder` / `evening_journal_reminder` 唯一任务）、`BootCompletedReceiver`（监听 `BOOT_COMPLETED` / `TIME_SET` / `TIMEZONE_CHANGED` 重调度）与 `ReminderSettingsSection`（仅打开开关时在 API 33+ 请求 `POST_NOTIFICATIONS`，被拒展示说明卡片）。

三个动作使用不同的状态：**起卦**写入当天的本卦；**查卦、翻爻、互综错**只改变正在看哪一卦；**保存感受**仅更新选中日期的手记。返回来源卦或者重新打开首页时，不需要从浏览路径推算原有记录。

## 单源典籍 JSON 契约（`hexagrams_v1.json`）

| 字段 / 层级 | 类型与结构 | 约束与不变量 |
| --- | --- | --- |
| 顶层 | `contentVersion`, `license`, `hexagrams` | `contentVersion = "v1-2026-12-10"`，`license` 标明 CC BY-SA 4.0 与中文维基文库出处，`hexagrams` 按文王序 1..64 排列。 |
| `Hexagram` 元数据 | `id`, `name`, `title`, `upper`, `lower`, `bits` | 64 个卦序与 64 个 6-bit 爻形各自唯一；`bits[0]` 为初爻、`bits[5]` 为上爻。 |
| `Reading` 文本 | `gua`, `tuan`, `xiang`, `guaNote`, `xiangNote`, `heluoTag`, `heluoText`, `heluoSource`, `calendarTag`, `summary`, `sourceUrl`, `heluoUrl`, `heluoGradeUrl` | 四类内容、`HeluoGrade`（4 档）、`CalendarGrade`（3 档）与原创导读严格分离；`#13` 为 `需求示例`，其余 63 卦为 `邵雍解 · 编辑转述`。 |
| `yaoci` 与 `yong` | `yaoci: List<String>`（6 项）, `yong: String?` | 每卦 6 条（共 384 条）对应 `position 1..6`；`yong` 仅存在于 `#1`（用九）与 `#2`（用六），不当第七爻。 |
| `DayEntry`（P3 已实现） | `localDate`, `originalHexId?`, `gradeAtCast?`, `castAt?`, `contentVersion?`, `feeling`, `selfRating?`, `updatedAt` | `localDate` 为主键，Room v1 schema 导出于 `android/app/schemas/`。本卦一经写入不可被手记、查卦或内容更新覆盖；`gradeAtCast` 按起卦时版本留 3 档快照；`feeling` 上限 2000 字。 |

拟以 Android 8（API 26）为最低版本，直接用 `LocalDate` 与设备时区取当天日期。跨午夜重新读取当天记录；旧记录保留创建时的日期，不因旅行或切换时区搬到别的日格。应用只需打包文字、系统字体和简单的爻线图形，核心流程无联网权限需求。

## 验收边界

HTML 原型可验证内容覆盖、爻位方向、页面跳转、日期归属与浏览器存储（`node tests/engine.cjs`、`node tests/readings.cjs`、`node scripts/build.mjs --check` 及 `tests/browser_smoke.py`）；直接打开本地文件时，不同浏览器的存储策略可能不同，清除浏览器数据或换设备后，原型手记不会自动迁移。

Android 首版（P1–P4）已完成离线真机/模拟器与本地构建全链路验收证据：
- **系统返回栈**：`DailyHexagramApp` 内 `BackHandler` 与 `SourcePathBanner` 统一逐层回退（`Relation`/`Flip` → `Catalog` 返回 `LIBRARY` / `Record` 返回 `CALENDAR` 并保留 `selectedDate` → 根视图交还系统退出），由 `BackHandlerAndA11yTest` 与 `DailyHexagramE2ETest` 实机验证。
- **无障碍、大字体与窄屏适配**：`HexagramDiagram`、`CalendarGrid`、`FourReadingsCard`、`YaociCard` 与 `JournalEditorCard` 均满足 `>=48dp` 触控目标、`heading()` 标题语义与 `LiveRegionMode.Polite` 状态播报（起卦/翻爻/保存），并锁定爻按钮（`翻转初爻，初九，阳爻`）与日格（`2026-12-10，天火同人，日签吉，有手记，今天`）TalkBack 读序；在 `320dp`/`360dp` 窄屏与 `fontScale = 2.0f`（200% 字体）下通过 `BackHandlerAndA11yTest` 无裁剪、无重叠校验。
- **Room 迁移与并发写入**：`DailyHexagramMigrationTest`（`MigrationTestHelper` + `schemas/.../1.json`）验证 v1 表结构创建、可空与非空行写入及重开完整性；`DailyRepositoryConcurrencyTest` 验证 10 协程并发 `drawToday()` 仅抽一次且保留预写手记。
- **跨午夜切换与进程重建**：`DateRolloverTest` 与 `SavedStateRecoveryTest` 覆盖跨年/跨日重置与草稿恢复；`DailyHexagramE2ETest`（`ActivityScenario.recreate()`）及 API 35 模拟器 `adb shell am kill` 验证进程重建后当日卦、自评与手记完整保留。
- **离线零网络权限与 Release 混淆构建**：`ManifestPermissionAuditTest` 解析 Debug 与 Release 合并后的 `AndroidManifest.xml`，断言零 `android.permission.INTERNET`，仅允许 `POST_NOTIFICATIONS`、`RECEIVE_BOOT_COMPLETED` 与 AndroidX/WorkManager 内部权限（`WAKE_LOCK`、`ACCESS_NETWORK_STATE`、`FOREGROUND_SERVICE`、`DYNAMIC_RECEIVER_NOTEXPORTED_PERMISSION`）；`proguard-rules.pro` 加固 `kotlinx.serialization`、Room、Glance、WorkManager、`BootCompletedReceiver` 与 `data.backup` 规则，配合飞行模式冷启动与 `:app:assembleRelease`（R8 混淆压缩）通过验证。
- **P5 增强能力单测与真机验证**：`BackupSerializerTest`、`BackupRepositoryConflictTest`、`MarkdownExporterTest`、`ThemePreferencesTest`、`SettingsSheetAndThemeTest`、`WidgetStateMapperTest`、`ReminderTimeCalculatorTest`、`ReminderWorkerSkipTest` 与 `ReminderPreferencesAndNotificationTest` 覆盖备份校验与冲突策略、夜间色板对比度、微件 `5 downTo 0` 映射、DST/跨午夜定时、Worker 静默跳过与通道深链；`DailyHexagramE2ETest` 在 API 35 模拟器验证完整端到端流程与设置/夜墨深色切换持久化。
