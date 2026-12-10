# 一日一卦 · 功能清单与验收

以下是本次 HTML 原型的体验范围。最后一节单列 Android 实施项，避免把浏览器演示误作真机交付。

| 功能 | 原型体验 | 验收示例 |
| --- | --- | --- |
| 每日一卦 | 设备本地日期，每天等概率抽取 64 卦中的一卦 | 首次只显示「同人示例」。主动起卦后才显示「今日本卦」，重新打开仍是同一卦。 |
| 卦图与概览 | 显示卦序、全称、上下卦，实线为阳、断线为阴 | 同人为上乾下离；从屏幕上方向下看为上九、九五、九四、九三、六二、初九。 |
| 卦辞 | 原文与白话分栏 | 同人卦辞以「同人于野，亨」开篇。 |
| 彖曰 | 切换到本卦彖传 | 同人能读到「柔得位得中，而应乎乾」。 |
| 象曰 | 展示本卦大象及白话 | 同人能读到「天与火，同人；君子以类族辨物」。 |
| 河洛理数 | 独立第四栏；区分需求提供的原句与编辑转述 | 同人显示「吉」和所给判语；其他卦标明其实际依据。 |
| 中文总结 | 每卦一段独立的日用提示 | 由同人进入大有，能看到大有自己的总结。 |
| 六爻爻辞 | 每卦六条，按初爻至上爻阅读 | 同人依次为初九、六二、九三、九四、九五、上九。乾「用九」、坤「用六」另列。 |
| 点爻画翻转 | 选择任一爻，只翻这一位，立即展示所得卦的图文 | 从同人点九五得到第 30 卦离，点初九得到第 33 卦遁。 |
| 互卦、综卦、错卦 | 各入口显示目标，进入后能看推导、读目标卦、退回 | 同人的三个目的地依次是姤、大有、师，卦文与六爻同步切换。 |
| 按卦名查找 · 六十四卦 | 按文王序浏览，支持卦名、全称、简繁常用写法及卦序 | 「同人」「天火同人」「第十三卦」「13」均可定位同人；无结果有提示。 |
| 月历与本卦历史 | 可跨月选日，浏览当天本卦及详情 | 有卦的日期自动显示「吉／小吉／凶」之一，空日期不捏造记录。 |
| 切身感受 | 按日期写、改感受；可选个人自评 | 起卦后写手记、换日期、刷新再回来，文本仍在；自评不会替换当天卦评。过去可补记，不能补抽。 |
| 离线与移动端 | 单文件，无外部字体、接口或构建要求 | 在本机打开即有完整卦库；窄屏通过底部三个入口切换，四类解读也可用键盘操作。 |

## Android 首版实施顺序

1. **内容与算法（P1 已完成）**：已通过 `tools/export_android_assets.mjs` 单源导出 `hexagrams_v1.json`，并在 `:core-yi`（`HexagramEngine`、`HexagramSearch`、`ContentBundleParser`）与 `:app`（`ReadingRepository`）完成纯 Kotlin 引擎与离线典籍加载层。JVM 对等测试覆盖：
   - `HexagramEngineTest`（JUnit 5）：8×8 八卦矩阵、384 次单爻翻转与可逆性、64 组互综错对称性、同人/屯/既济/乾示例、17 组简繁/序数/Unicode/上下卦检索、越界与无效输入、爻位标签与去前缀；
   - `ReadingsParityTest`（JUnit 5）：校验 `hexagrams_v1.json` 64 卦、384 条爻辞、乾坤用辞、无网页标记残留、64 条唯一总结、河洛四档（15/20/11/18）与日历三档（15/20/29）、`heluoSource` 区分；
   - `ReadingRepositoryTest`（Robolectric + JUnit 4）：校验从 Android `AssetManager` 懒加载并缓存 `hexagrams_v1.json`。
2. **宣纸水墨主题、共享卦详情与卦库检索（P2 已完成）**：已完成 `XuanPaperTheme`、`HexagramDiagram`（`5 downTo 0`、`>=48dp` 可点爻行与 TalkBack 语义）、共享 `HexagramDetailScreen`（Lead 区、`SourcePathBanner`、松烟深绿 Hero 卡片、四栏解读与 `https://` 出处链接、`0..5` 可折叠爻辞与用九/用六、互综错关联卦）、`LibraryScreen`（64 卦双列网格、实时多写法检索、返回保留查询与滚动位置）与三标签导航壳层（`Catalog`/`Record` 保持原标签高亮）。P2 验证用例：
   - `TrailStackAndViewModelTest`：同人示例 → `drawToday()` → 展开六爻 → 翻初九得 33 遁 / 翻九五得 30 离 → 互 44 姤 / 综 14 大有 / 错 7 师 → `popBack()` 回退 → 在卦库翻阅不覆盖当日本卦；
   - `DetailAndLibraryUiTest`（Robolectric Compose UI）：验证卦图自上而下、爻辞自下而上（及乾坤用九/用六）、四栏切换、同人三步体验、以及检索 `13`、`第十三卦`、`䷘`、`错误名字`（空态提示）。
3. **每日记录、日历手记与午夜切换（P3 已完成）**：已接入 Room `DailyHexagramDatabase`（v1 schema 导出至 `android/app/schemas/`）、`DailyRepository`（`Mutex` + `withTransaction` + `SecureHexagramRandomizer`）、`CalendarScreen`/`CalendarGrid`/`JournalEditorCard`/`CalendarViewModel`、`DateRolloverMonitor` + `RolloverStateReducer`，以及 `SavedStateHandle` 进程重建恢复。P3 验证用例：
   - `DayEntryDaoTest`（Robolectric + 内存 Room）：主键增删改查、跨月范围查询与排序；
   - `DailyRepositoryConcurrencyTest`：10 协程并发调用 `drawToday()` 仅抽取一次且返回同一本卦；同日先写感受/自评再起卦保留原有手记内容并将四档 `小凶` 折叠为日历三档 `凶`；
   - `JournalValidationAndCleanupTest`：过去日期可补写感受不补抽、未来日期拒绝写入、2000 字截断、修改手记不覆写本卦、空白未起卦行自动清理；
   - `DateRolloverTest`（含 `2026-12-31 -> 2027-01-01`）：同日幂等、根 `Sample`/`Daily` 重置、衍生阅读 `Daily->Record` / `Sample->Catalog` 转换、历史选日保持、`ACTION_DATE_CHANGED` 广播触发；
   - `CalendarViewModelTest` & `CalendarScreenUiTest`：跨月日期夹逼（1/31 → 2/28）、550ms 防抖与切日即时 `flushDraft()`、月历四种日格状态与未来日期隐藏编辑器；
   - `SavedStateRecoveryTest`：进程重建后通过 `SavedStateHandle` 恢复 `activeTab`、`trail`、`searchQuery`、`selectedDate`、`displayedMonth`、`selectedMethod`、`yaoExpanded` 与未落盘草稿。
4. **无障碍适配、系统返回栈、迁移测试与模拟器全量验收（P4 已完成）**：
   - **系统返回栈与无障碍**：`DailyHexagramApp` 绑定 `BackHandler` 与 `SourcePathBanner` 一致回退；完成 `HexagramDiagram`、`CalendarGrid`、`FourReadingsCard`、`YaociCard` 与 `JournalEditorCard` 的 `>=48dp` 触控目标、`heading()`、`LiveRegionMode.Polite` 状态播报（起卦/翻爻/保存）、精确 TalkBack 标签及 `320dp`/`360dp` + `fontScale = 2.0f` 窄屏大字体布局适配（由 `BackHandlerAndA11yTest` 锁定）。
   - **Room 迁移与零权限安全审计**：配置 `room-testing` 与 `androidTest` schema 资源目录，`DailyHexagramMigrationTest`（`androidTest`）校验 `1.json` 创建、读写与重开完整性；`ManifestPermissionAuditTest` 校验 Debug/Release 合并清单零 `INTERNET` 权限；加固 `proguard-rules.pro` 并启用 Release R8 构建（`:app:assembleRelease`）。
   - **API 35 AVD 真机运行态全量 E2E**：`DailyHexagramE2ETest`（`:app:connectedDebugAndroidTest`）在 API 35 模拟器完整复现 `tests/browser_smoke.py` 流程（同人示例 → 四栏与六爻 → 翻初九得遁 / 翻九五得离 → 互姤 / 综大有 / 错师 → 检索 `13` / `第十三卦` / `䷘` 与乾卦用九 → 起今日卦 → 写手记与自评 → `ActivityScenario.recreate()` 持久化 → 同月日历三档标签 `吉`/`小吉`/`凶`），并附加飞行模式冷启动与 `adb shell am kill` 进程杀灭恢复验收。
   - **累积门禁命令**：`node tests/engine.cjs && node tests/readings.cjs && node scripts/build.mjs --check && node tools/export_android_assets.mjs --check`，以及 `cd android && .\gradlew.bat :core-yi:test :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest :app:assembleRelease`。
5. **本地备份导出导入、夜墨深色模式、桌面微件与定时提醒（P5 已完成）**：
   - **SAF 本地备份与 Markdown 导出**：`BackupSerializer`（schema v1 JSON + SHA-256 校验和与严格字段边界校验）、`MarkdownJournalExporter`（按 `## YYYY年M月` 分组导出）、`BackupRepository`（预检 `inspectBackup()` 与原子事务 `importBackup()` 支持「保留现有并补缺」与「覆盖冲突记录」），配合 `SettingsSheet` 的零权限系统 SAF 选择器。
   - **夜墨深色模式**：`ThemeMode`（`SYSTEM` / `LIGHT` / `DARK`）持久化于 DataStore，切换后实时刷新全界面 `XuanColors` 与系统栏明暗样式。
   - **Jetpack Glance 桌面微件**：`DailyHexagramWidget`（2×2 / 4×2 响应式尺寸与日夜适配）区分未起卦（「点击起今日卦」直达今日页）与已起卦（卦名、`5 downTo 0` 六爻画、三档日签、1 行提醒及「手记」快捷跳转），并在起卦、保存手记、导入备份与跨午夜时自动刷新。
   - **低打扰本地定时提醒**：默认关闭，仅用户开启开关时在 API 33+ 请求 `POST_NOTIFICATIONS`（拒绝提供说明卡片）；`MorningCastReminderWorker` 在已起卦时静默跳过，`EveningJournalReminderWorker` 在已有感受或自评时静默跳过，`BootCompletedReceiver` 在重启与改时区后自动重调度。
   - **P5 验证用例**：`BackupSerializerTest`、`BackupRepositoryConflictTest`、`MarkdownExporterTest`、`ThemePreferencesTest`、`SettingsSheetAndThemeTest`、`WidgetStateMapperTest`、`ReminderTimeCalculatorTest`、`ReminderWorkerSkipTest`、`ReminderPreferencesAndNotificationTest`，以及 `DailyHexagramE2ETest` 中的设置与夜墨深色切换持久化用例。

## Android v1.1 扩展功能表

| 功能 | 交互与规则 | 验收标准 |
| --- | --- | --- |
| 外观主题切换 | 顶栏齿轮打开设置面板，选择「跟随系统 / 宣纸浅色 / 夜墨深色」 | 立即切换全局色彩与系统栏，杀进程重建后保持所选主题，全界面对比度 `>=4.5:1`。 |
| JSON 备份导出/导入 | 通过系统文件选择器保存完整 JSON。导入和导出都以 UTF-8 文件大小 10 MiB 为上限；导入前可预览条数和冲突策略。 | 导出超限时先提示，不打开文件选择器；已有内容的目标文件不会被覆盖。导入拒绝校验和错误、非法日期、越界卦号或超 2000 字的感受；默认合并保留本地已有本卦与非空手记。 |
| Markdown 手记归档 | 零权限 SAF 导出按月分组的离线 Markdown 文本 | 仅输出本地记录，包含日期、卦名、三档日签、自评与手记正文。 |
| 桌面微件 | 添加「今日一卦」微件（2×2 或 4×2） | 未起卦提示起卦并跳转 `today`；起卦后刷新显示六爻画（上爻至初爻）与三档日签，点「手记」跳转 `calendar`。 |
| 本地定时提醒 | 在设置面板开启晨起（默认 `08:00`）或晚间（默认 `21:00`）提醒并调时段 | 默认关闭；今日已起卦不发晨起提醒，已记手记或自评不发晚间提醒，重开机与改时区后自动重排。 |

当前已交付 HTML 原型与 P0–P5 Android v1.1.0 完整离线应用：核心引擎、典籍数据、Compose 详情/卦库、Room 日历持久化、午夜切换恢复、无障碍与大字体适配、SAF 本地备份与 Markdown 导出、夜墨深色模式、Glance 桌面微件、低打扰本地定时提醒、迁移测试及 API 35 模拟器全量 E2E 验收；仍保持零网络权限、零账号体系，无云端同步。
