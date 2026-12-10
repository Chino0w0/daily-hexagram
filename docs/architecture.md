# 一日一卦 · 架构

本次运行的是根目录的 [index.html](../index.html)：一个自带样式、脚本与卦文的文件。下面同时标清原型的实现和未来 Android 的对应位置。没有 APK 或需要启动的后端。

| 职责 | HTML 原型 | Android 方案（待开发） |
| --- | --- | --- |
| 界面与导航 | 今日、卦库、日历共用一套卦详情；浏览的卦与记录的本卦分开 | 单 Activity + Kotlin / Jetpack Compose，三个顶层目的地，共用卦详情。ViewModel 维护当前日期、所读卦及进入路径。 |
| 卦形与变换 | `src/engine.js`：文王序、上下卦、翻爻、互综错、查名 | 无 Android 依赖的 Kotlin 纯函数。由同一组卦序与变换样例做单元测试。 |
| 内容与检索 | `src/readings.js`：静态卦文、爻辞、白话和卦评；64 条索引在内存检索 | 随包 UTF-8 JSON 资源，启动后按卦号和爻形建索引。64 项直接匹配足够，无须搜索服务。 |
| 一天一卦 | 明确点起卦才写入本地日期、本卦及当日卦评；回看只读 | `DailyRepository` 在 Room 事务中按日期读取或首次写入。并发点击返回同一已有结果。 |
| 感受与日历 | 浏览器 `localStorage`；按日期取当月记录 | Room 以日期为主键；以观察查询驱动月历和日详情。编辑感受不修改本卦。 |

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

## 多模块 Gradle 结构（P0）

- **`:core-yi`**：纯 JVM Kotlin 库（`org.jetbrains.kotlin.jvm`，Java/Kotlin 17），禁止任何 `android.*` 依赖，使用 JUnit 5 运行核心卦理测试。
- **`:app`**：Android 应用模块（`minSdk = 26`、`compileSdk = 35`、`targetSdk = 35`），启用 Jetpack Compose 与 Room Gradle 插件（`schemaDirectory("$projectDir/schemas")`），`AndroidManifest.xml` 不声明 `INTERNET` 或其他敏感权限。

三个动作使用不同的状态：**起卦**写入当天的本卦；**查卦、翻爻、互综错**只改变正在看哪一卦；**保存感受**仅更新选中日期的手记。返回来源卦或者重新打开首页时，不需要从浏览路径推算原有记录。

## Android 数据契约建议

| 对象 | 关键字段 | 约束 |
| --- | --- | --- |
| Hexagram | id、name、aliases、upper、lower、bits | 64 个卦序与 64 个爻形各自唯一。 |
| Reading | hexId、gua、tuan、xiang、白话、heluoTag/Text、calendarTag、summary、来源/版本 | 四类内容、日历三档、原创导读分别存放，不能相互冒充。 |
| LineText | hexId、position、text | position 为 1–6；显示时结合爻形生成「九三」「六四」等。乾坤用辞另存，不当第七爻。 |
| DayEntry | localDate、originalHexId?、gradeAtCast?、castAt?、contentVersion?、feeling、selfRating? | localDate 为主键。本卦一经写入不可被手记、查卦或内容更新覆盖。卦评按起卦时版本留快照。 |

拟以 Android 8（API 26）为最低版本，直接用 `LocalDate` 与设备时区取当天日期。跨午夜重新读取当天记录；旧记录保留创建时的日期，不因旅行或切换时区搬到别的日格。应用只需打包文字、系统字体和简单的爻线图形，核心流程无联网权限需求。

## 验收边界

原型可以验证内容覆盖、爻位方向、页面跳转、日期归属和浏览器存储。后续真机另验：系统返回键、进程重建、午夜恢复、Room 并发首次写入、系统字体放大和 TalkBack 读序。直接打开本地文件时，不同浏览器的存储策略可能不同；清除浏览器数据或换设备后，原型手记不会自动迁移。
