# JustGDiary 性能基线报告（只读）

- 测量日期：2026-12-26（Asia/Shanghai）
- 仓库起点：`HEAD = bb84398b9cf923ef51baf3e2c634690e6d144a6d`（`chore: update refactor state`），`git status --porcelain` 为空
- 本轮范围：只读性能基线测量 + 候选瓶颈识别。**未修改任何代码、配置、依赖或测试。**除本文件外没有写仓库文件。
- 原始日志与临时测量装置：`/tmp/jdperf/`（不入库、不是项目测试）；其中 UIAutomator 测量源码在 `/tmp/jdperf/uiauto/src/com/cov/perf/`。
- 所有设备数字均来自 **debug APK + 无窗口 Pixel 10 Pro 模拟器（软件 GPU）**，不代表 release / 真机。不要把它们当作真机性能承诺。
- 下文的 P95 一律用 nearest-rank；n=3 或 5 时 P95 就是最大值。所有“收益”都是定性范围，不是本轮实测收益。
- **2026-12-27 追加**：B6 第三批在 debug 2.0.10/24 上复测 E1、B1、D2 冷启动、morph 与月历滚动（§12）。§1–§11 保留 2026-12-26 的原始测量时点与数值，不互相覆盖。

## 1. 起始确认

- `.refactor/STATE.md` 已读：解耦阶段（U1–U4、U8、S1–S6、S8 等）完成；下一步无自动候选。
- `git log -5`：`bb84398 chore: update refactor state` → `d9f0ca6 refactor: extract diary backup snapshot` → `a0d6b5b chore: update refactor state` → `3cb087c refactor: extract diary backup merger` → `dfcb17e chore: update refactor state`。
- `git rev-parse HEAD` = `bb84398b9cf923ef51baf3e2c634690e6d144a6d`；`git status --porcelain=v1` 为空。
- 全轮只执行构建、测试、adb/模拟器、只读 SQL 查询和 `/tmp` 下脚本；没有编辑源码、gradle、Manifest、资源、测试。结束时（写本报告前）HEAD 仍为 `bb84398`、`git diff --stat` 为空；写报告后 `git status` 仅多出 `.refactor/performance-baseline.md` 一个未跟踪文档。

## 2. 项目里已有的性能测量入口

| 入口 | 位置 / 用法 | 说明 |
|---|---|---|
| 唯一时间型性能测试 | [`WritingStatsPerformanceTest.kt`](../app/src/test/java/com/cov/justdiary/data/WritingStatsPerformanceTest.kt#L18) | 纯 JVM；10,000 个 block 的 `WritingStatsAggregator.aggregate`；用 `System.nanoTime()` 打印 `WritingStatsAggregator 10k blocks: Nms`，断言 <2000ms。运行：`JAVA_HOME=... ./gradlew :app:testDebugUnitTest --tests com.cov.justdiary.data.WritingStatsPerformanceTest` |
| 首页 morph 逐帧日志（仅 debug） | [`DebugFlags.kt`](../app/src/main/java/com/cov/justdiary/app/DebugFlags.kt#L17) / [`HomeScreen.kt`](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L320) | `adb shell am start -n com.cov.justdiary/.app.MainActivity --ez morph-log true`；`-e slow-morph true` / `SLOW_MORPH=1` 可 3s 慢放。`logcat -s JustDiary.app` 输出帧数、平均帧时长、最长帧、逐帧间隔、触发→首帧。只覆盖首页 morph（月/周/年），不是通用 FrameMetrics。release 会强制关闭。 |
| Compose 编译报告 | [`app/build.gradle.kts`](../app/build.gradle.kts#L142) | `composeCompiler` 已配置 `reportsDestination=.../compose-reports`、`metricsDestination=.../compose-metrics`；`./gradlew :app:assembleDebug` 可生成 skippability/重组报告。本轮没有依赖它做结论。 |
| Instrumented 测试 | [`app/src/androidTest`](../app/src/androidTest/java/com/cov/justdiary) | 4 个文件、7 个测试（LaunchIntent / MainActivity / DiaryRepository / EditorDraftStore）。运行：`JAVA_HOME=... ./gradlew :app:connectedDebugAndroidTest`。**不是 benchmark**。 |
| Robolectric 单测 | [`app/src/test`](../app/src/test/java/com/cov/justdiary) | 85 个 suite（STATE.md 记录 739 tests）；可按 test XML 的 `time` 计时，但包含 Robolectric 初始化/执行顺序噪声（见 §5.8）。运行：`./gradlew :app:testDebugUnitTest --tests ...` |
| Baseline Profile | 无源文件；`app/build/intermediates/merged_art_profile/release/mergeReleaseArtProfile/baseline-prof.txt` | 4,131 行，`com/cov/justdiary` 规则 **0 行**（纯库聚合）；release APK 有 `assets/dexopt/baseline.prof` 9,379B 与 `.profm` 1,179B；debug APK 没有 profile。仓库里**没有** `baseline-prof.txt` 源文件、没有 BaselineProfileGenerator。 |
| Macrobenchmark / benchmark 模块 | **不存在** | `settings.gradle.kts` 只 `include(":app")`；依赖里无 `androidx.benchmark`；仓库仅有 `.gitignore:57` 的 `/benchmark/build/` 残留。 |
| CI 性能任务 | [`.github/workflows/android.yml`](../.github/workflows/android.yml) | 只有 unit（`assembleDebug + testDebugUnitTest`）和 instrumented（API 35 emulator）任务；无 benchmark/perf 任务。 |
| 其它 | — | `tools/verify_*`、`publish_release.py` 是正确性/发版工具；未发现其他性能入口。 |

### 2.1 现有唯一性能测试的基线（JVM，5 次）

命令：`JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew :app:testDebugUnitTest --tests 'com.cov.justdiary.data.WritingStatsPerformanceTest' --rerun --console=plain`，读 `app/build/test-results/testDebugUnitTest/TEST-...xml` 的 `system-out`。

| run | 打印值（10k blocks aggregation） | test XML time |
|---|---|---|
| 1 | 89 ms | 0.172 s |
| 2 | 89 ms | 0.169 s |
| 3 | 87 ms | 0.166 s |
| 4 | 87 ms | 0.166 s |
| 5 | 85 ms | 0.164 s |

- 中位数 **87 ms**；P95 **89 ms**；范围 85–89 ms。断言上限 2000 ms，当前余量充足。
- 环境：macOS arm64（Apple M4，16GB），模拟器已关闭；Gradle 9.7.1，Android Studio JBR（JDK 25），纯 JVM 测试。
- 说明：该测试的计时只包 `System.nanoTime()` 包围的聚合函数，不含 JUnit/setup；同一 Gradle daemon 下每次测试 worker 独立。

### 2.2 环境可行性结论

| 能力 | 结果 |
|---|---|
| Android SDK | 可用：`$HOME/Library/Android/sdk`（platform `android-37.0`、build-tools `36.0.0`、platform-tools adb `37.0.3`、emulator `37.3.10`）；`ANDROID_HOME`/`ANDROID_SDK_ROOT` 未设，但 `local.properties` 的 `sdk.dir` 生效。 |
| JAVA_HOME | 环境变量未设，`/usr/bin/java` 报 “Unable to locate a Java Runtime”。设置 `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'` 后 Gradle 正常（JBR，openjdk 25.0.4.1）。所有 gradle 命令都带此值。 |
| adb | 不在 PATH；用 `/Users/cov/Library/Android/sdk/platform-tools/adb`。 |
| 设备/模拟器 | 无真机；AVD `Pixel_10_Pro` 可冷启动（日志 `Boot completed in 10888 ms`）。API 37（`ro.build.version.release=17`），ABI arm64-v8a，1280×2856 @480dpi，60.0Hz，4 核/4GB，**GPU = SwiftShader/ANGLE 软件渲染（lavapipe）**。模拟器第一次启动快照 `default_boot` 加载失败，实际是 cold boot。 |
| 动画设置 | `window_animation_scale=1.0`、`transition_animation_scale=1.0`、`animator_duration_scale=null`（默认 1.0）；屏幕常亮、无 keyguard。 |
| 安装包 | `./gradlew :app:assembleDebug` 成功（up-to-date，678ms）；安装 debug APK，`versionName=2.0.9` / `versionCode=23` / `com.cov.justdiary`；minSdk 33 / target 36。 |
| FTS5 | **不可用**：启动日志 `SQLiteLog ... no such module: fts5`、`FTS5 不可用，搜索将退化为 LIKE`。本机所有搜索基线都是 LIKE 路径。 |
| Instrumented 测试 | 可运行：`connectedDebugAndroidTest` **BUILD SUCCESSFUL in 9s**，7 tests / 0 failures（`TEST-Pixel_10_Pro(AVD) - 17.xml`）。其中 MainActivity 启动测试 2.371s，其余 0.002–0.041s。 |
| Robolectric 计时 | 可运行；4 个选定 suite / 38 tests ×3 次全部通过；单测时间可读但不稳定（§5.8）。 |
| Instrumented benchmark / Macrobenchmark | **不可运行**：项目没有 benchmark/macrobenchmark 模块或依赖；本轮不能加依赖/改构建配置，因此无法用 `StartupTimingMetric`/`FrameTimingMetric`。 |
| UIAutomator 临时测量 | 可用：SDK 自带 legacy `uiautomator.jar` 在 API 37 缺 `android.test.base` 类；把 `platforms/android-37.0/optional/android.test.base.jar` 一并打进 `/tmp` 的临时 jar 后可 `adb shell uiautomator runtest`。本轮 Search/Editor/Share/Update 端到端计时用它；**不属于项目测试**。 |
| 应用内更新下载 | **无法触发**：当前 `update.json` 为 2.0.9 / versionCode 23，与已装版本相同 → 检查返回 “You have the latest version”，没有 Download 按钮。 |
| 物理设备 / 硬件 GPU | 无。 |

### 2.3 本轮使用的数据集（模拟器内，可重建但未入库）

| 代号 | 规模 | 来源 |
|---|---|---|
| D0 | 0 篇 / 0 block | 清应用数据后的空库 |
| D1 | 88 天 / 143 block / 6 唯一图（70 个 image 引用） | 仓库 `app/src/test/resources/testdata/JustDiary_test.jdiary` 经 UI 导入 |
| D2 | 3,088 天 / 3,642 block / DB 4.8MB / 6 图 | D1 + 通过 sqlite3 导入的合成数据（2,998 个日常条目、1 个大文本日 2023-06-15、1 个小文本日 2023-06-14）。大文本日：55,830 字符 / 224 parts / content_json 62,410 字符。合成脚本与 SQL 在 `/tmp/jdperf/make_seed.py`、`/tmp/jdperf/seed.sql`。 |

说明：D1/D2 不是用户真实数据；随机文本、中文/英文混排均受控。用 D2 的多数测量是“可控大样本”，不是自然使用分布。大文本日的 55,830 字符和 224 parts 是刻意压力规模。

## 3. 已测基线

所有设备测量环境：Pixel 10 Pro AVD（API 37，arm64，1280×2856，60Hz，SwiftShader；debug APK 2.0.9/23）。命令中的 `ADB=$HOME/Library/Android/sdk/platform-tools/adb`，`JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'`。

### 3.1 冷启动（D0 / D2）

**方法**：每次先 `adb shell am force-stop com.cov.justdiary`，sleep 2s，然后 `adb shell am start -W -n com.cov.justdiary/.app.MainActivity`；取 `am start -W` 的 `TotalTime`（其 `LaunchState: COLD`），并用 `logcat` 的 `ActivityTaskManager: Displayed ...` 交叉核对（逐次与 TotalTime 差 0–1ms）。一次 warmup 丢弃。屏幕保持唤醒；动画比例默认 1.0。

| 场景 | 全部 5/3 次 TotalTime (ms) | 中位数 | P95 |
|---|---|---|---|
| D0 空库、稳态（5 次） | 1130 / 1189 / 1105 / 1131 / 1207 | **1131** | 1207 |
| D2 3,088 天（5 次） | 1159 / 1251 / 1178 / 1192 / 1272 | **1192** | 1272 |
| `pm clear` 后首次启动（3 次，D0，含首次建库与提醒提示） | 1205 / 1419 / 1183 | **1205** | 1419 |

- D0 WaitTime 中位 1132ms；D2 1196ms；首次 1213ms（与 TotalTime 相差 ≤7ms）。
- D0→D2 只差 +61ms 中位（两组 5 次分布重叠）；**不能据此归因**于数据规模/索引导入。冷启动只到“首帧 displayed”，不含首页数据全部落位/可滚动。
- 该值是 debug + 软件 GPU + 模拟器冷启，不覆盖 release/R8、真机；无 Macrobenchmark `StartupTimingMetric`。

### 3.2 首页 / 日历动画

**3.2.1 月↔周 / 月↔年 morph（D2，`--ez morph-log true`，5 个完整循环）**

方法：`am start -W ... --ez morph-log true` → 等待首页；每个方向 5 次：月态点日期进周态、BACK 回月态、点左上角 `2026` 进年态、BACK 回月态；每次后从 `adb logcat -d` 的 `JustDiary.app` 取 `morph 结束` / `morph 关键点`。屏幕报告 60.0Hz；`morphLog` 自身有逐帧数组/日志开销，且 debug。数据来自 D2（含日历标记）；空库 D0 结果相近。

| 方向 | 帧数（5 次） | fps（5 次） | fps 中位 | 触发→首帧 中位 | 总墙钟（5 次） | 中位 / P95 | 最长帧 中位 |
|---|---|---|---|---|---|---|---|
| 月→周 | 18, 18, 20, 20, 19（中位 19） | 26.7, 29.2, 30.9, 30.3, 29.8 | **29.8** | 41 ms | 728, 682, 698, 697, 671 | **697** / 728 | 66 ms（最大 99） |
| 周→月 | 19, 21, 21, 20, 21（中位 21） | 32.8, 34.1, 34.0, 33.9, 34.4 | **34.0** | 49 ms | 658, 684, 668, 642, 661 | **661** / 684 | 66 ms |
| 月→年 | 20, 22, 22, 21, 22（中位 22） | 33.4, 34.3, 34.3, 34.8, 34.8 | **34.3** | 22 ms | 650, 671, 668, 636, 654 | **654** / 671 | 66 ms |
| 年→月 | 20, 21, 21, 21, 21（中位 21） | 32.4, 33.6, 32.5, 33.4, 33.0 | **33.0** | 27 ms | 658, 653, 680, 664, 662 | **662** / 680 | 66 ms |

- “总墙钟”= `morph 关键点` 的触发→动画结束；包括点击/注入到动画启动的重组延迟。“帧数”= `morph 结束` 的 `withFrameNanos` 计数；平均帧间隔 = 32.4–37.5ms（中位 29–34ms）。目标动画 600ms，实际墙钟 654–697ms。
- 这是 60Hz 屏幕上的软件渲染结果，远低于 60fps；**不能**外推真机。首个完整循环的月→周 26.7fps 未明显区别于后续；月→年首轮 33.4fps 与后续 34.3–34.8 接近（历史注释里的“首次年历排版 230–390ms”本轮没有独立复现，见候选 H2）。
- 只测 `morph-log` 帧数/墙钟，无 `FrameTimingMetric` 或 jank 分类。

**3.2.2 连续月历流滚动（D2，`dumpsys gfxinfo`，5 次）**

方法（每次）：点 “Today” 复位 → sleep 4s → `adb shell dumpsys gfxinfo com.cov.justdiary reset` → `adb shell input swipe 640 2000 640 900 250` → sleep 3s → `adb shell dumpsys gfxinfo com.cov.justdiary`。下面是一次滑动的全部帧统计（modern janky）。

| run | 总帧 | Janky % | p50 | p90 | p95 | p99 | Slow UI | Slow draw | deadline missed |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 55 | 43.64% | 46 | 61 | 69 | 77 | 11 | 22 | 24 |
| 2 | 40 | 47.50% | 36 | 48 | 65 | 73 | 7 | 17 | 19 |
| 3 | 54 | 44.44% | 48 | 61 | 69 | 69 | 12 | 23 | 24 |
| 4 | 56 | 44.64% | 44 | 65 | 69 | 69 | 15 | 24 | 25 |
| 5 | 57 | 40.35% | 46 | 61 | 65 | 69 | 16 | 22 | 23 |

- 中位：总帧 55；Janky 44.44%；p50 46ms / p90 61ms / p95 69ms / p99 69ms；Slow UI 12；Slow draw 22；deadline missed 24。5 次均 `Number Missed Vsync: 0`。
- 解读（只限本环境）：60Hz 下 p50 46ms、p95 69ms，说明每次滑动约 55 帧里有 44% 超过 deadline；`Slow issue draw commands`（22）约为 `Slow UI thread`（12）的 2 倍——**软件 GPU 的绘制/提交更像主要成本**，UI 线程也并非零。需要硬件 GPU + Perfetto 才能区分 app 绘制 vs SwiftShader。
- 空库 D0 同样 5 次也测过（中位：54 帧、44.44% janky、p50 46、p95 69），与 D2 基本相同。

### 3.3 编辑器大文本输入（D2，UIAutomator 临时 harness，3 次/组）

**方法**：临时 jar 进程 force-stop → `am start -a android.intent.action.VIEW -d 'justdiary://editor?dayKey=<day>' -n com.cov.justdiary/.app.MainActivity` → 等阅读页 marker 出现 → 500ms → 点 block 进入编辑器 → 等 `android.widget.EditText` 出现 → 1.5s 稳定 → 记 `getText()` 长度 → `dumpsys gfxinfo reset` → 单次 `input text` 注入 120 个小写 ASCII 字母（`abcdefghij`×12）→ 1.5s 后读回长度/`dumpsys gfxinfo`。测试关闭前已允许 “Edit or delete past entries”；只读内容区可编辑。命令示例：`adb shell uiautomator runtest perf.jar -c com.cov.perf.EditorPerfTest -e dayKey 2023-06-15 -e marker longer -e label big -e runs 3`（harness 源码 `/tmp/jdperf/uiauto/src/com/cov/perf/EditorPerfTest.java`）。

| 指标 | 大文本（55,830 字符 / 224 parts，2023-06-15） | 小文本（约 90 字符，2023-06-14） |
|---|---|---|
| 阅读页就绪（深链→marker，3 次，中位） | 2213 / 2474 / 2750 → **2474 ms** | 2152 / 2551 / 2494 → **2494 ms** |
| 点 block → EditText 出现（3 次，中位） | 1735 / 1699 / 1716 → **1716 ms** | 1715 / 1683 / 1665 → **1683 ms** |
| `input text` 120 字符（3 次，中位） | 10039 / 10070 / 10096 → **10070 ms** | 3155 / 1930 / 2410 → **2410 ms** |
| 注入后 1.5s 读回已落地字符数（应 120） | 91 / 105 / 102 | 120 / 120 / 120 |
| 打字窗口 gfxinfo 总帧 | 92 / 105 / 100（中位 100） | 67 / 60 / 74（中位 67） |
| 打字窗口 Janky % | 100 / 100 / 100 | 100 / 98.33 / 94.59 |
| 打字窗口 p50 / p95 | 117 / 101 / 101（中位 **101 ms**）；150 / 113 / 150（中位 **150 ms**） | 81 / 61 / 65（中位 **65 ms**）；121 / 93 / 89（中位 **93 ms**） |
| Slow UI thread / Slow draw / deadline missed（中位） | 75 / 95 / 100 | 43 / 67 / 67 |

- 进入编辑器本身（点击→EditText）大/小文本几乎一样（约 1.7s）；大小文本的差距主要出现在**输入期间**：120 字符命令中位 10.07s vs 2.41s（约 4.2 倍），尽管输入命令包含 `input text` 进程/注入固定开销（小文本 120 字也要 2.4s，说明 adb 注入与软件渲染本身就很重）。
- 大文本组 `getText` 长度 56,424→56,620，随后每次 run 的 beforeLen 正好接上次 afterLen（draft 自动保存恢复）；所以后两轮初始长度略有增加。**1.5s 后仍只落地 91–105/120 字符**：可能是仍在排队、也可能丢键，本轮无法区分；下一轮 force-stop 前没有继续等待。这是复测时必须先消除的测量歧义（真实 IME / 等待更长 / 统计实际输入事件）。
- 没有测中文 IME 组合输入（`input text` 中文会抛 NPE `InputShellCommand.sendText`）；没有方法级 trace，不能把 4.2× 差异完全归因给 `fromSpannable`，但与该候选一致。
- 阅读页 ~2.47s 中大部分是冷启动 + 深链路由；单看 openMs 不能说明大文本排版成本（EditText 出现时内容可能还没全部 layout）。

### 3.4 搜索查询（D2，LIKE 路径；3,088 天 / 3,642 block / DB 4.8MB）

**背景**：本模拟器 SQLite 没有 FTS5，`SearchSql.build(ftsEnabled=false)` 退化为 `1=0 OR d.search_text LIKE '%term%' ESCAPE '\'`。搜索默认 All time（`0000-01-01..9999-12-31`），`SEARCH_LIMIT=200`（查询 201 条判断 hasMore）。关键词 `benchmark` 命中 299 篇、`needle` 29 篇、`quota` 149 篇、`zzznomatch` 0 篇。

**3.4.1 SQLite 核心 SQL 计时（设备 `sqlite3`，`.timer on`，每关键词 5 次）**

命令：`adb shell "run-as com.cov.justdiary sqlite3 databases/just_diary.db" < /tmp/jdperf/search_timing.sql`；SQL 逐字采用 `SearchSql` 的 LIKE 分支（COUNT 一次 + LIST 一次，带 OFF/BY 排序与 LIMIT 201）。这是 sqlite3 CLI 的 Run Time，不含 Kotlin cursor→对象映射、fallback snippet 正则、Compose。

| 关键词 | 命中 | COUNT 中位 | LIST 中位 | COUNT+LIST 中位（5 次全值） |
|---|---|---|---|---|
| benchmark | 299 | 7 ms | 5 ms | **12 ms**（14, 12, 12, 12, 12） |
| needle | 29 | 8 ms | 8 ms | **16 ms**（16, 16, 16, 15, 16） |
| quota | 149 | 7 ms | 8 ms | **15 ms**（15, 15, 15, 15, 14） |
| zzznomatch | 0 | 7 ms | 7 ms | **14 ms**（16, 14, 15, 14, 14） |

**3.4.2 搜索页端到端（UIAutomator，3 次或 8 次/关键词）**

方法：每条 run force-stop → 冷启动 → 点搜索 tab → 点输入框 → `input text <keyword>` → 在按 Enter 前记 `t0` → `pressEnter` → 用 `UiObject.exists()` 轮询 `days found` / `No matching entries` → `tFound`。`exists()` 空轮询开销实测 0–2ms（`PollOverheadTest`），`pressEnter` 自身 41–75ms。harness 源码 `/tmp/jdperf/uiauto/src/com/cov/perf/SearchPerfTest.java`。

| 关键词 | 命中 | 各次 `searchUptimeMs` (ms) | 中位 | P95 |
|---|---|---|---|---|
| benchmark（8 次 = 3+5 两批） | 299 | 545, 212, 548, 429, 656, 619, 171, 174 | **487** | 656 |
| needle（5 次） | 29 | 520, 163, 247, 268, 597 | **268** | 597 |
| zzznomatch（3 次） | 0 | 500, 474, 545 | **500** | 545 |

- 结果文案校验：benchmark 8/8 显示 “299 days found”，needle 5/5 “29 days found”，zzznomatch 3/3 “No matching entries”。
- 输入阶段 `typeMs`（`input text` 命令）也波动很大：benchmark 392–671ms；因此输入与查询的端到端等待不能只归给 SQL。
- **观察**：SQL 只有 12–16ms；端到端 163–656ms，且 0 命中（500ms）与 299 命中（487ms）几乎相同。这个环境里查询结果条数对总时间的影响不显著，UI 流程/Compose 渲染/模拟器调度占主导。要确认需 CPU/Perfetto trace 或更细的 App 内打点（本轮未加）。

### 3.5 备份导出与导入（D1 / D2）

测量方法：设备端 `date +%s%3N` 在 `input tap` 前记录 T0；终点取 `logcat -v epoch` 的 `JustDiary.backup: 导出完成/导入完成` 或宿主机 `stat -c "%y"` 的文件 mtime（设备时间 +0800）。T0 包含按键注入延迟，EOF 日志包含协程调度；导出 mtime 更接近“文件真正写完、用户可离开”。均为 UI 走通 export/import 全流程，不是直接调用服务。

**3.5.1 导出**

流程：Settings 的 Data → Export all entries（未配置镜像凭证，无 passphrase 弹窗）→ DocumentsUI Save → 点 SAVE 为 T0。输出文件大小、zip 条目与 manifest 用宿主机 `unzip` 读取（导出文件已拉回 `/tmp/jdperf/backup/exported/`）。

| 数据集 | 各次 T0→`导出完成` 日志 (ms) | 中位 | P95 | T0→文件 mtime (ms) | 中位 | P95 | 包大小 |
|---|---|---|---|---|---|---|---|
| D1：88 天 / 143 block / 6 唯一图 | 279, 225, 181 | **225** | 279 | 334, 279, 220 | **279** | 334 | 353,472 / 353,472 / 353,473 B |
| D2：3,088 天 / 3,642 block / 4.8MB DB | 559, 426, 450 | **450** | 559 | 749, 452, 500 | **500** | 749 | 734,425 B（3 次相同） |

- D1 的 `log→mtime`（写成 zip 后复制到 SAF 目标）三次 55 / 54 / 39ms（中位 54ms）。D2 的 749ms 那次含更大的写入/调度抖动。
- **D1 导出包结构实测**：72 个 entry = manifest + db + **70 个 images entry**；manifest `diaryCount=88, blockCount=143, imageCount=70`；但 70 个 image entry 只来自 **6 个唯一源图**（如 `imp_..._1.jpg` → `..._1_1.jpg` → `..._1_1_2.jpg` …）。这是候选 B3 的直接证据；包 353KB 中图片数据被 deflate 压得很小（测试 JPEG 本身高度可压，32KB→4.6KB；真实照片不会如此），所以包体/时间代价在真实照片上会更大。
- D1 zip 内 `db/just_diary.db` 原始 167,936B / 压缩后 16,013B；D2 导出三次均为 734,425B。D2 的 DB 4.8MB（WAL checkpoint 后）；导出包大小受文本/DB 可压缩性影响，不等于 DB 大小。

**3.5.2 导入**

流程：Settings → Import backup → DocumentsUI 选 `JustDiary_test.jdiary`（位于 Downloads）→ “Import mode” 对话框 → T0 = 点 “Overwrite existing” / “Skip existing” 前设备时间 → 轮询 `导入完成` 日志；随后读回 “Import complete” 对话框确认统计。

| 数据集 / 模式 | 各次 T0→`导入完成` (ms) | 中位 | P95 | 结果统计 |
|---|---|---|---|---|
| D1，Overwrite 88 天（3 次） | 262, 274, 166 | **262** | 274 | +0 / ~0 skip / 88 overwritten / 143 block / 6 图 |
| D2，Overwrite 88 天（3 次） | 792, 609, 541 | **609** | 792 | +0 / 0 / 88 overwritten / 143 block / 6 图 |
| D2，Skip 88 天（3 次，**0 天导入**） | 349, 396, 377 | **377** | 396 | +0 / ~88 skip / 0 / 0 block / 0 图 |
| D1 空库，Skip（1 次，仅作参考，不作 3 次基线） | 417 | — | — | +88 / 0 / 0 / 143 block / 6 图 |

- D2 Skip 的 0 天导入仍要 377ms 中位：与 `DiaryBackupMerger` 在 merge 末尾**无条件** `rebuildSearchIndex`（遍历全库 3,642 block、normalize/flatten、RECOMPUTE、FTS 分支）一致。D1 导入日志里能直接看到 `搜索索引重建完成：143 个片段，fts=false` 在 `导入完成` 前 2–52ms 出现；D2 的本轮日志只保存了 `导入完成` 一行，未单独留存重建行。D1 Overwrite 262ms→D2 Overwrite 609ms 的差也与全库重建规模扩大一致（未能单独拆分 merge vs rebuild 的精确占比）。
- 所有 D2 Overwrite 的第三次 run 起点是已打开的 Import mode dialog（T0 仍是点按钮前）；与其它两次定义一致。
- 测量不清楚的地方：T0 含点击注入；`导入完成` 日志早于 `Import complete` 对话框绘制/统计字符串生成。因此这是“到完成日志”的下界，不是屏幕可见完成。

### 3.6 图片分享渲染（D2，UIAutomator 临时 harness，3 次/组）

方法：深链到指定日 → 阅读页 “Share”按钮（content-desc）→ `t0` → 轮询到预览元信息文本出现（`JustDiary-<day>.png · 720 × <h>`）。`shareMs` = 点击 Share → 分享面板预览元信息可见（**含**面板弹出/动画、IO 上的 `ImageShareRenderer.renderToFile`、预览 Bitmap 解码、Compose 组合），不是纯 renderer 时间。测两组：`2026-12-15`（4 block、3 个 image 引用 / 2 个唯一图、约 1.8k 中文字符）和 `2023-06-14`（约 90 字符、无图）作对照。harness 源码 `/tmp/jdperf/uiauto/src/com/cov/perf/SharePerfTest.java`。

| 指标 | 2026-12-15（3 图引用 / 2 唯一图） | 2023-06-14（短文本，无图） |
|---|---|---|
| shareMs 各次 (ms) | 1218 / 1266 / 1224 | 1167 / 1274 / 1203 |
| 中位 / P95 | **1224** / 1266 | **1203** / 1274 |
| 预览元信息 | `JustDiary-2026-12-15.png · 720 × 4101` | `JustDiary-2023-06-14.png · 720 × 729` |
| gfxinfo 总帧 | 41 / 41 / 40（中位 41） | 41 / 42 / 46（中位 42） |
| Janky % | 95.12 / 95.12 / 95.00 | 87.80 / 85.71 / 84.78 |
| p50 / p95 (ms) | 57 / 150（中位） | 46 / 150（中位） |
| Slow UI / Slow draw / missed deadline（中位） | 28 / 36 / 39 | 21 / 35 / 36 |

- 页高 4101 vs 729（5.6 倍）时 shareMs 几乎相同（1224 vs 1203ms）。**本轮环境无法把“固定面板动画/预览解码”与“高度相关渲染”分开**；这个数据不能证明 PNG 编码是主瓶颈，也不能证明不是。需要 method trace/Perfetto/内存分析；当前项目也**没有 ImageShareRenderer 测试**。
- 读取到预览说明生成成功；未测 “Save to Photos”、系统分享 chooser 以及很长的文本日（大文本 2023-06-15）分享。

### 3.7 更新检查（3 次）

方法（UIAutomator，`/tmp/jdperf/uiauto/src/com/cov/perf/UpdateCheckPerfTest.java`）：force-stop → `am start -n com.cov.justdiary/.app.MainActivity --ez open_settings true` → 等 Settings → 下滚 3 次 → 点 content-desc 含 “Check for updates” 的 Version 行 → 轮询结果文本。`resultMs` = 点版本行前 → 结果文案出现。

| 次数 | resultMs (ms) | 结果 |
|---|---|---|
| 1 | 1084 | `Version · You have the latest version · Update source: Object-storage mirror` |
| 2 | 850 | 同上 |
| 3 | 863 | 同上 |

- 中位 **863 ms**；P95 **1084 ms**。当前本机 `update.json`（1 次 host GET 0.136s，2,287B）为 versionName 2.0.9 / versionCode 23，与安装的 2.0.9/23 相同；检查 3/3 成功。Settings 页冷启动到可滚动约 1.99s（非结果时间）。这主要包含网络 + UI；没有 app 内耗时日志，不能用它归因代码。
- **更新下载：无法建立基线，需要设备或工具。**当前 UI 不会出现 `Download`（版本已最新）；无法触发 `GitHubReleaseUpdater.download`/`ReleaseDownloadWorker`。没有改 `update.json`、安装降级包或注入更新源。主机 `curl` 仅作旁证，不是 app 内基线：同一 GitHub APK URL（4,472,914 B）`curl -L` 三次 15.14 / 5.92 / 4.56s（中位 5.92s）；镜像 APK URL 匿名 GET 返回 400（需要应用凭据/签名）。该旁证说明网络时间可能占主导，但不能验证“每 8KiB 进度回调/WorkManager 写”的 app 开销。

### 3.8 Robolectric 单测计时（仅作能力证明，不作绝对基线）

`./gradlew :app:testDebugUnitTest --tests com.cov.justdiary.data.BackupServiceRobolectricTest --tests ...DiarySearchIndexContractTest --tests ...DiaryBackupMergeContractTest --tests ...DiaryRepositoryRobolectricTest --rerun` ×3：38 tests 全过；Gradle 时间约 6s / 4s / 4s；test XML 总时间 5.92 / 3.93 / 3.93s。

- 单 test 时间极不稳定：`BackupServiceRobolectricTest.images referenced by a block are packed and restored` 三次 **2.785 / 2.792 / 4.758s**，同文件其它 test 0.02–0.11s；而 12-26 17:37 的全量单测中同一 test 只有 0.030s。原因看起来是 Robolectric 首次类初始化/执行顺序被记到第一个 test 上，**不是**图片备份真的慢。因此这些数不能作为性能基线；仅说明“可以跑 Robolectric 计时”，需要时应对同一用例先 warm 或测多次取低分位。
- 参考中位数（仅供相对比较）：`imports the generated showcase package with every style intact` ≈0.100s；`export writes the format 2 layout...` ≈0.022s；`search falls back to LIKE when FTS is unavailable` ≈0.012s；`search stops at the page limit and reports hasMore...` ≈0.024s。

## 4. 未测项 / 无法建立基线的区域

| 未测项 | 状态与原因 | 需要的设备或工具 |
|---|---|---|
| FTS5 搜索路径（FTS MATCH/snippet/索引重建 FTS 分支） | **无法建立基线，需要设备或工具。**模拟器 SQLite 不支持 FTS5（`no such module: fts5`），本轮所有搜索基线是 LIKE 降级路径。 | 支持 FTS5 的 Android 设备/系统镜像，或可启用 FTS 的测试环境 |
| App 内更新下载（下载、校验、WorkManager 进度、通知） | **无法建立基线，需要设备或工具。**当前更新清单 2.0.9/23 与安装版本相同，无 Download 入口；无法在不改更新源/不安装降级包的前提下触发下载。 | 受控更新源（更高 versionCode 的 update.json + 同签名 APK）与网络拦截/测试环境；或 WorkManager 测试基础设施 |
| 真机 / 硬件 GPU 的启动、帧率、动画 | **无法建立基线，需要设备或工具。**所有帧率来自 60Hz AVD + SwiftShader 软件渲染，不能代表真机，也不能与代码注释里的历史真机数字对比。 | 真机/硬件 GPU 模拟器 + Macrobenchmark + FrameTimingMetric/Perfetto |
| Macrobenchmark 冷启动/暖启动、Baseline Profile 效果 | **无法建立基线，需要工具。**无 benchmark/macrobenchmark 模块，无 app baseline profile 源；release 仅库 profile（0 条 app 规则）。 | 新增 macrobenchmark/baselineprofile 模块（本轮禁止加依赖） |
| ImageShareRenderer 分段耗时（makePage / draw / PNG compress / preview decode）与峰值内存 | **无法建立基线，需要工具。**只有端到端 shareMs；无 renderer 单测，未隔离各阶段，未测内存。 | Perfetto / method trace / 内存分析或专用 instrumentation；未授权改代码 |
| 编辑器中文真实 IME 组合输入 | **无法建立基线，需要设备或工具。**`adb shell input text` 中文直接抛 NPE；本轮输入是 ASCII 注入，`input text` 自身开销大。 | 真机/模拟器真实中文 IME + 输入延迟测法/Perfetto |
| 真实照片/大图、PBKDF2 镜像凭证导出导入、FTS 可用时的导入重建 | 未测。fixture 是 6 张 32–42KB 的合成 JPEG（高压缩）；未配置镜像凭证，未走 passphrase；FTS=false。 | 真实照片 fixture、已配置凭据的隔离环境、FTS5 设备 |
| Release / R8 构建的启动与动画 | 未测。本轮仅 debug APK；release 未重新安装/测量。 | release 构建 + 真机 + Macrobenchmark |
| 首次进入年历（冷进程、`MorphTextLayouts.shared` 未命中）的单帧耗时 | 未单独隔离。本轮 5 循环中 cycle1 月→年 33.4fps 与后续 34.3–34.8fps 相近，未复现历史注释的 230–390ms。 | 冷进程逐帧 trace / FrameTimingMetric；区分点击首帧与动画段 |
| 真实数据分布 / 更大规模（1 万天、多个长日记） | 未测；D2 是 3,088 天合成数据（4.8MB）。 | 可复现的数据生成器 + 真机/模拟器 measurement harness |

## 5. 候选瓶颈清单

> 说明：下表的收益是**代码路径/结构判断**，不是本轮实测收益；“本轮线索”才是测得的事实。没有基线证据的候选不能直接当作已验证瓶颈。所有候选的最终确认都需要 §4 的测量；本轮不改代码。

### 5.1 优先复核（有本轮实测线索，或收益/风险较高）

| ID | 候选机制与位置 | 本轮线索 | 预期收益 | 风险 | 行为等价验证（现有 + 建议补） | 确认所需测量 |
|---|---|---|---|---|---|---|
| **E1** | 编辑器每键：`afterTextChanged` 全篇 `fromSpannable` + `currentSelection` 再全篇解析，随后全列表修补/全行扫描。见 [`EditorTextArea.kt:251`](../app/src/main/java/com/cov/justdiary/ui/diary/EditorTextArea.kt#L251)、[`:343`](../app/src/main/java/com/cov/justdiary/ui/diary/EditorTextArea.kt#L343)、[`EditorTextState.kt:87`](../app/src/main/java/com/cov/justdiary/ui/diary/EditorTextState.kt#L87)、[`SpannableDecoder.kt`](../app/src/main/java/com/cov/justdiary/ui/diary/SpannableDecoder.kt) | 120 字符输入：大文本 10.07s vs 小文本 2.41s（约 4.2×）；打字窗口 p50 101/65ms、p95 150/93ms，Slow UI 75/43；大文本仅 91–105/120 字符在 1.5s 内落地 | 高 | 规则 3/4/5、列表续项、引用/标题续行、纯文本/span 泄漏修复、IME 组合/revision 回写都很敏感；会改“每键”语义 | `EditorStateTest`（spannable round-trip、整行重写、rule 4 两条输入路径）、`EditorSelectionTest`、`EditorModelTest`、`DiaryRepositoryRobolectricTest` 编辑器往返；补大文档（多行/多 run/列表/引用）golden 文本+模型+revision 等价 | 大文本逐键 Perfetto/method trace、分配计数（`fromSpannable`/`currentSelection` 次数）；真实 IME |
| **B1** | 导入后**无条件全库 rebuildSearchIndex**（`DiaryBackupMerger` 末尾），包括全 SKIP；FTS 循环不受事务包裹。见 [`DiaryBackupMerger.kt:117`](../app/src/main/java/com/cov/justdiary/data/DiaryBackupMerger.kt#L117)、[`DiarySearchIndex.kt:32`](../app/src/main/java/com/cov/justdiary/data/DiarySearchIndex.kt#L32)、[`DiarySearchIndex.kt:53`](../app/src/main/java/com/cov/justdiary/data/DiarySearchIndex.kt#L53) | D2（3,642 block）**0 天导入、88 天全 skip 仍 377ms 中位**；D2 overwrite 609ms vs D1 overwrite 262ms；`搜索索引重建完成` 日志在完成前出现 | 高（导入 1 次性，库越大越明显） | rebuild 兼做 `normalizeContent` 与 `search_index_version` 写入；merge 内嵌事务/回滚/version 时点；FTS 路径在本环境无法测 | `DiarySearchIndexContractTest`（merge path rebuilds index…、ensure…、rebuild…）、`DiaryBackupMergeContractTest`、`BackupServiceRobolectricTest.generated package days are searchable after import`；补“全 SKIP/空导入不重建/仅增量”的逐行等价与 FTS 分支用例 | 分段 nanoTime/Perfetto（validate→merge→rebuild）；D2 全 SKIP 与不同规模；FTS5 设备 |
| **U1** | 下载循环**每 8KiB** 调 `onProgress` → Worker 每次 `setProgress` + `setForeground`（WorkManager DB 写+通知重建）。见 [`GitHubReleaseUpdater.kt:179`](../app/src/main/java/com/cov/justdiary/service/GitHubReleaseUpdater.kt#L179)、[`ReleaseDownloadWorker.kt:19`](../app/src/main/java/com/cov/justdiary/service/ReleaseDownloadWorker.kt#L19)、[`ReleaseDownloadNotification.kt:25`](../app/src/main/java/com/cov/justdiary/service/ReleaseDownloadNotification.kt#L25) | **无法测**（见 §4）。按 `update.json` 的 4,472,914B / 8,192B ≈ 546 次回调（代码推算，未实测） | 高（若能下载） | 首次前台通知、最终 100%、切源时 progress 归零、终态 progress/successData、取消语义；WorkManager/KEEP 契约 | `ReleaseDownloadWorkerDataTest`、`UpdateManifestTest`、`UpdateSourceFallbackTest`；需补 onProgress 次数/进度单调/终态/切源/失败清理（可能需 WorkManager 测试设施） | 受控更新源 + onProgress 计数 + Perfetto/DB 观察；对照 4MB 流 |
| **H1** | 周↔月 morph 在组合期读 `weekProgress.value`（3 处），使整棵 HomeScreen 子树每帧重组；同文件注释已描述 `yearProgress` 的同类问题。见 [`HomeScreen.kt:891`](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L891)、[`:926`](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L926)、[`:1069`](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L1069)、注释 [`:183-190`](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L183-L190) | 月→周 29.8fps 是四个方向最低，但仍无法与年 morph 33–34fps 分开；本轮未测重组次数 | 中–高（仅周 morph） | 图层交班/顶栏判据（每帧恰一层、无空白帧）、端点像素一致、预测性返回 | `HomeCalendarNavigationTest.top bar follows…`/`layer handoff predicates`、`CalendarMorphTest`、`MonthBlockWindowTest`、`CalendarLayoutTest`；补 Robolectric 重组计数（仿 `MonthBlockWindowTest`）、端点像素 parity | 重组计数（Layout Inspector / 测试钩子）+ Perfetto；必要时临时重测 morph-log |
| **SH1** | 分享长图：整页 ARGB_8888 位图 + `Bitmap.compress(PNG,100)` + 预览再整张 decode。见 [`ImageShareRenderer.kt:108`](../app/src/main/java/com/cov/justdiary/service/ImageShareRenderer.kt#L108)、[`:131`](../app/src/main/java/com/cov/justdiary/service/ImageShareRenderer.kt#L131)、[`ShareSheet.kt:124`](../app/src/main/java/com/cov/justdiary/ui/diary/ShareSheet.kt#L124)、[`DiaryPageShareController.kt:99`](../app/src/main/java/com/cov/justdiary/ui/diary/DiaryPageShareController.kt#L99) | 端到端 shareMs 中位 1224ms（720×4101）与 1203ms（720×729）几乎相同，Janky 95%/86%，Slow UI 28/21、Slow draw 36/35；没有纯渲染耗时 | 高（大图/长文时；**但本轮未证明**） | PNG 文件名/MIME/相册格式是契约；预览降采样影响清晰度；改绘制/编码必须像素等价，当前无 renderer 测试 | `ShareLayoutTest`（canvas constants/换行等）、`ShareSheetTest`（预览/分享/保存）、`MediaStoreRobolectricTest`；需新增 device 像素快照（720×4101/729 等）、文件名/MIME、内存断言 | method trace/Perfetto 拆 makePage/draw/compress/preview decode；`dumpsys meminfo`/Memory Profiler；大文本长图 |
| **B3** | 导出按引用次数复制图片、不按 src 去重；所有 >512B entry 一律 deflate（JPEG 也压）。见 [`BackupPackageWriter.kt:77`](../app/src/main/java/com/cov/justdiary/service/BackupPackageWriter.kt#L77)、[`:100`](../app/src/main/java/com/cov/justdiary/service/BackupPackageWriter.kt#L100)、[`ZipArchive.kt:79`](../app/src/main/java/com/cov/justdiary/service/ZipArchive.kt#L79) | D1 导出包 72 entry：**70 个 image entry 只对应 6 个唯一源图**；D1 353,472B、D2 734,425B；导出 225/450ms 中位 | 中（图多/真实照片时线性放大） | manifest.images 条数/顺序、导入首次映射语义；去重后 manifest 兼容 iOS；压缩方式影响包体/CRC；现有测试可能依赖 imageCount | `ZipArchiveTest`（store/deflate/CRC）、`BackupServiceRobolectricTest.images referenced by a block…`、`BackupSecurityRobolectricTest`；需补“两个 block 共享同一 src”的导出/导入等价（当前 70 引用会产出 70 entry） | 导出分段计时 + zip entry/大小；真实照片 fixture；导入结果逐字节对照 |
| **E2** | 主线程全篇 `linesToParts`/JSON：组合期 `dirty=hasChanges`、250ms draft `snapshotFlow`、返回/ON_STOP `onFlushDraft`，另有 `appendItem` 的 `last.items + item`。见 [`EditorScreen.kt:222`](../app/src/main/java/com/cov/justdiary/ui/diary/EditorScreen.kt#L222)、[`:982`](../app/src/main/java/com/cov/justdiary/ui/diary/EditorScreen.kt#L982)、[`EditorPartsCodec.kt:26`](../app/src/main/java/com/cov/justdiary/ui/diary/EditorPartsCodec.kt#L26)、[`DiaryDraftController.kt:62`](../app/src/main/java/com/cov/justdiary/ui/diary/DiaryDraftController.kt#L62) | 未隔离；输入期间 p50 101ms 与 E1 重叠，不能区分 | 中 | 脏标记/草稿/保存语义、runs/align/空行/临时定位卡过滤、退出恢复、双去抖时点 | `DiaryPageStateTest` draft 恢复/清除、`EditorDraftStoreTest`、`DiaryRepositoryRobolectricTest` 往返；补 virtual-time 去抖/取消/落盘次数与 `hasChanges` 等价 | CPU/allocation trace；`linesToParts`/serialize 分段；大文本 dirty 检查次数 |
| **Q1** | LIKE 兜底 + `EXISTS(FTS) OR LIKE`；COUNT 与 LIST 各全扫一次；无 FTS 时 fallback snippet 正则。见 [`SearchSql.kt:43`](../app/src/main/java/com/cov/justdiary/data/SearchSql.kt#L43)、[`:96`](../app/src/main/java/com/cov/justdiary/data/SearchSql.kt#L96)、[`DiaryRepository.kt:233`](../app/src/main/java/com/cov/justdiary/data/DiaryRepository.kt#L233)、[`SearchUtil.kt:118`](../app/src/main/java/com/cov/justdiary/service/SearchUtil.kt#L118) | D2：SQL COUNT+LIST 12–16ms；端到端 268–500ms；0 命中与 299 命中时间相近 → SQL 不是当前主要耗时 | 中–高（大库/LIKE 设备；当前 3,088 天不显著） | total/hasMore/排序/snippet/高亮/LIKE 转义/大小写、FTS 与 LIKE 双路径必须完全一致 | `SearchSqlTest`、`DiarySearchIndexContractTest`（LIKE/search totals/page limit）、`DiaryRepositoryRobolectricTest.search finds…`；补中/英/引号/通配符黄金查询集（id/total/snippet 全等） | 更大数据 + FTS5 设备；`EXPLAIN QUERY PLAN`；App 内分段计时（SQL vs mapping vs Compose） |
| **Q2** | 页内搜索：每次输入立即重组并对已组合块逐块 `findMatches`，150ms 后又对全部 blocks 重算；高亮每次 `matches.filter`。见 [`DiarySearchController.kt:36`](../app/src/main/java/com/cov/justdiary/ui/diary/DiarySearchController.kt#L36)、[`:62`](../app/src/main/java/com/cov/justdiary/ui/diary/DiarySearchController.kt#L62)、[`DiarySearch.kt:54`](../app/src/main/java/com/cov/justdiary/ui/diary/DiarySearch.kt#L54)、[`DiaryPageScreen.kt:301`](../app/src/main/java/com/cov/justdiary/ui/diary/DiaryPageScreen.kt#L301) | 本轮的搜索是搜索 tab（非日记页内搜索），未测此路径 | 中（长日记 + 高频词） | 次数/高亮必须同源（`DiaryPageStateTest.search hits come from same function…`）、currentHit/跨项合并、大小写 | `ReadLayoutTest`（matches 排序/多词合并/高亮同源）、`DiarySearchBarKeyboardTest`、`DiaryPageStateTest`；补 controller characterization + 大文档逐键调用/耗时 | 逐键 trace、`findMatches`/`highlights` 调用计数；大日记 fixture |
| **S1** | 启动 IO 链：`bootstrap` 里 `prepare`→`ensureSearchIndex`（可能与 prepare 重复）→`cleanupOrphanImages`（`SELECT_ALL_BLOCKS` + 每块 parse）→`rearm`，全部排在首页查询前；`repository` 单线程 IO。见 [`AppBootstrap.kt:23`](../app/src/main/java/com/cov/justdiary/app/AppBootstrap.kt#L23)、[`DiaryRepository.kt:60`](../app/src/main/java/com/cov/justdiary/data/DiaryRepository.kt#L60)、[`DiaryImageFiles.kt:22`](../app/src/main/java/com/cov/justdiary/data/DiaryImageFiles.kt#L22) | D0 1131→D2 1192ms（+61ms，噪声内）；未做 startup trace | 中–高（数据大/索引过期时） | 草稿图保护、旧图清理语义、索引版本写入、启动错误态；不能漏删 | `DiaryRepositoryRobolectricTest.orphan cleanup protects referenced and draft images`、`DiarySearchIndexContractTest.ensure…`、`StartupErrorRobolectricTest`；补启动调用序/查询次数与首页最终数据等价 | Perfetto/StrictMode 启动 trace；大库、索引过期库、多图库；对比首帧与数据可用时间 |
| **S2** | 首页冷启动三次 `reload`：VM init + 首帧 `LaunchedEffect(dataVersion=0)` + `refreshSettings`；前两次 flags 查询白做。见 [`HomeViewModel.kt:63`](../app/src/main/java/com/cov/justdiary/ui/home/HomeViewModel.kt#L63)、[`:78`](../app/src/main/java/com/cov/justdiary/ui/home/HomeViewModel.kt#L78)、[`:87`](../app/src/main/java/com/cov/justdiary/ui/home/HomeViewModel.kt#L87)、[`RootScreen.kt:225`](../app/src/main/java/com/cov/justdiary/ui/root/RootScreen.kt#L225) | 未隔离；冷启动 baseline 无调用计数 | 中 | 从日记页返回 dataVersion 刷新、设置变更刷新、旧 generation 丢弃 | `HomeViewModelTest.a late load cannot overwrite…`、`a day without a diary…`；补首帧仓库调用计数/最终 state 等价 | 启动 trace/仓库调用计数 + 首页数据可用时间 |
| **S3** | 主线程启动工作/预初始化：`EditorDraftStore.clearStale()` 主线程 listFiles；WorkManager 自动初始化（AndroidX Startup）；`MainActivity` 与 bootstrap 各 `rearm` 一次，并各做一次 storage 扫描。见 [`JustDiaryApplication.kt:22`](../app/src/main/java/com/cov/justdiary/JustDiaryApplication.kt#L22)、[`EditorDraftStore.kt:111`](../app/src/main/java/com/cov/justdiary/service/EditorDraftStore.kt#L111)、[`MainActivity.kt:171`](../app/src/main/java/com/cov/justdiary/app/MainActivity.kt#L171)、[`SettingsStatusProbe.kt:35`](../app/src/main/java/com/cov/justdiary/ui/settings/SettingsStatusProbe.kt#L35) | 未测主线程耗时；冷启动基线无法归因 | 中 | 提醒排期/渠道、storage 统计、草稿清理、WorkManager 初始化时机；删掉或延后会改变可见行为时间 | `EditorDraftStoreTest.stale drafts are removed`、`ReminderScheduleTest`、`SettingsEffectsTest`、`StartupErrorRobolectricTest`；补冷启动调用序/主线程 I/O 断言 | Perfetto/StrictMode 主线程 trace；冷启动 spans；WorkManager 初始化耗时 |
| **H2** | 年历首次挂载：12 张迷你月全量文本测量，`MorphTextLayouts.shared` 冷表；首帧 Canvas 全部 miss。见 [`HomeCalendarLayers.kt:78`](../app/src/main/java/com/cov/justdiary/ui/home/HomeCalendarLayers.kt#L78)、[`CalendarCanvas.kt:84`](../app/src/main/java/com/cov/justdiary/ui/home/CalendarCanvas.kt#L84)、[`MorphTextLayouts.kt:43`](../app/src/main/java/com/cov/justdiary/ui/home/MorphTextLayouts.kt#L43) | 本轮 cycle1 月→年 33.4fps，与后续 34.3–34.8 接近；未复现代码注释的历史 230–390ms | 高（若复现；一次性） | 预热不能改变命中/语义；morph 端点像素一致；透明层冲突 | `CalendarYearGeometryTest`、`CalendarMorphTest.year month grid…`、`CalendarLayoutTest`；补 cache miss/hit 像素+布局等价、测量次数断言 | 冷进程首次进年视图 per-frame trace / `morph-log` + `MorphTextLayouts` 计数；真机 |
| **SH2** | 分享文字两遍换行：`makePage` 一遍 `textHeight`，`drawText` 再 `wrappedLines`；真机 `paintMetrics.width` 每次 `Typeface.create+measureText`。见 [`ShareLayout.kt:150`](../app/src/main/java/com/cov/justdiary/data/ShareLayout.kt#L150)、[`:833`](../app/src/main/java/com/cov/justdiary/data/ShareLayout.kt#L833)、[`ImageShareRenderer.kt:216`](../app/src/main/java/com/cov/justdiary/service/ImageShareRenderer.kt#L216) | 未隔离；shareMs 不随页高变化，文字测量不一定主导 | 中（长文分享） | 换行必须逐字一致（贪心/禁则/宽度）；`Paint` 与测试 `InkRatioFontMetrics` 不等价；bold 选型不要顺手改 | `ShareLayoutTest`（wrapping greedy、text height、all styles、image height）；补 counting FontMetrics 的 width 次数/lines golden + 真机像素 | JVM microbench 长文本 makePage/wrappedLines 次数与时间；Perfetto 看 measureText |
| **SH3** | 分享图片以 1600px 解码而绘制宽仅 548px；HARDWARE bitmap 还要 `softwareCopy()`，且不复用/recycle。见 [`ImageShareRenderer.kt:105`](../app/src/main/java/com/cov/justdiary/service/ImageShareRenderer.kt#L105)、[`:235`](../app/src/main/java/com/cov/justdiary/service/ImageShareRenderer.kt#L235)、[`:368`](../app/src/main/java/com/cov/justdiary/service/ImageShareRenderer.kt#L368)、[`MediaStore.kt:91`](../app/src/main/java/com/cov/justdiary/service/MediaStore.kt#L91) | 未单独测；只有端到端 shareMs 与包结构 | 中（多图/大图日，潜在内存峰值） | 视觉锐度/方向/allocator 影响缓存；改 targetSize 可能画面不同；不能污染预览缓存语义 | `MediaStoreRobolectricTest`（方向/失败清理）、`ShareLayoutTest.image height…`；补分享时 Bitmap 宽高/config、同图 548px 渲染像素对比、多图日峰值内存 | 分享前后 `dumpsys meminfo`、Perfetto ImageDecoder/Bitmap.copy、不同 targetSize 对照 |
| **E3** | `DiaryEditText.onDraw` 每帧 `quoteRanges()` 全量 `getSpans/filter/map/sortedBy`。见 [`DiaryEditText.kt:371`](../app/src/main/java/com/cov/justdiary/ui/diary/DiaryEditText.kt#L371)、[`SpannableBridge.kt:81`](../app/src/main/java/com/cov/justdiary/ui/diary/SpannableBridge.kt#L81) | 未隔离；大文本逐键 p50 101ms 可能有贡献 | 中（长文多引用段） | 引用底覆盖/滚动/折行/尾行、绘制顺序、光标 | `EditorQuoteRenderTest`、`EditReadPixelParityTest`、`EditorMarkerRenderTest`；补多引用段大文本每帧调用/耗时 + 像素对照 | 逐帧 trace / onDraw 采样；多引用段 fixture |
| **B2** | 导入每块 content_json 多次 parse/normalize/flatten（约 6 次）。见 [`DiaryBackupReads.kt:29`](../app/src/main/java/com/cov/justdiary/data/DiaryBackupReads.kt#L29)、[`DiaryBackupMerger.kt:78`](../app/src/main/java/com/cov/justdiary/data/DiaryBackupMerger.kt#L78)、[`DiarySearchIndex.kt:40`](../app/src/main/java/com/cov/justdiary/data/DiarySearchIndex.kt#L40) | 未拆分；D2 overwrite 609ms 中与 B1 混在一起 | 中 | 逐字节等价（ContentFormat golden）、坏 JSON 容错、未知字段、多图/共享图 | `ContentFormatTest`、`BackupServiceRobolectricTest`、`DiaryBackupMergeContractTest`、`BackupSecurityRobolectricTest`；补解析次数计数 + 导入后 DB 逐行等价 | Perfetto / 解析计数；单 block parse 微基准 |
| **B4** | 导入成功后无条件 `cleanupOrphanImages`（全表 parse）；旧图清理每张一次 `content_json LIKE` 全表扫。见 [`SettingsBackupCoordinator.kt:134`](../app/src/main/java/com/cov/justdiary/ui/settings/SettingsBackupCoordinator.kt#L134)、[`DiaryImageFiles.kt:22`](../app/src/main/java/com/cov/justdiary/data/DiaryImageFiles.kt#L22)、[`:64`](../app/src/main/java/com/cov/justdiary/data/DiaryImageFiles.kt#L64) | 未测；D2 导入 609ms 含此部分 | 中（多图/大库） | 草稿图保护、旧图删除条件、不能误删仍引用图 | `DiaryRepositoryRobolectricTest.orphan cleanup…`、`DiaryBackupMergeContractTest`（旧图提交后删除）；补全表扫描次数/多图等价 | 分段 trace；多图/大库 fixture |
| **U2** | 下载进度 Flow 每次发射都读 SharedPreferences 并触发 SettingsScreen 重组。见 [`SettingsUpdateController.kt:46`](../app/src/main/java/com/cov/justdiary/ui/settings/SettingsUpdateController.kt#L46)、[`SettingsScreen.kt:79`](../app/src/main/java/com/cov/justdiary/ui/settings/SettingsScreen.kt#L79) | **无法测**（同 U1） | 中（与 U1 叠加） | 进度看起来卡住、Ready/Failed 及时、来源标签、dismissed 语义 | 无 controller 测试；需补 WorkInfo 序列下终态/来源等价 | WorkManager 测试设施 + Compose 重组计数 + Perfetto UI 帧 |
| **H3** | 年↔月 morph 每帧分配：`displayedWeeks` 复制列表、每行 `inMonthColumns` 新 List、每格 `dayKeyOf`/`copy`/`MorphTextLayouts.layout` 拼 String key。见 [`YearMonthMorph.kt:268`](../app/src/main/java/com/cov/justdiary/ui/home/YearMonthMorph.kt#L268)、[`:309`](../app/src/main/java/com/cov/justdiary/ui/home/YearMonthMorph.kt#L309)、[`:593`](../app/src/main/java/com/cov/justdiary/ui/home/YearMonthMorph.kt#L593) | 未单独测；年 morph 33–34fps | 低–中 | 像素逐格等价（裁尾行、插值、量化） | `CalendarGridTest.displayed weeks trim…`、`CalendarLayoutTest.day drawing geometry…`、`CalendarMorphTest`；补像素 parity + 分配量 | 分配采样/Perfetto；先确认它是主因 |
| **H4** | 月历流滚动 jank 归因：p50 46ms / p95 69ms，44% janky；Slow draw 22 > Slow UI 12 | 本轮直接测到；60Hz + SwiftShader，无法归因 app 绘制 vs 软件 GPU | **待归因**，不预设收益 | 不能基于模拟器结果贸然改 Canvas/绘制契约（`MonthFlowCanvas`/`MonthFlow` 注释有性能契约） | `MonthBlockWindowTest`、`MonthFlowLayoutTest`、`CalendarLayoutTest`、`HomeCalendarNavigationTest` | 真机/硬件 GPU 上 gfxinfo/FrameTimingMetric + Perfetto；`FrameTimingMetric` 区分 UI/GPU |
| **S4** | 没有 app 自有 baseline profile / Macrobenchmark：release 4,131 行库规则中 app 规则 0；无 generator | 本轮检查；无 measured effect | 中（长期启动优化机会） | 需要新增构建模块/依赖（本轮禁）；baseline 生成与 CI 维护成本；不能靠 profile 掩盖代码问题 | 现有全部单测/connected 回归 + Macrobenchmark `StartupTimingMetric`（冷/暖、多次取中位/P95） | 先建立 release 真机 Macrobenchmark 基线，再评估 profile |
| **U3** | 下载后 `requireValidApk` 的 ZipFile + PackageManager + 已装签名查询，每次候选源一次 | 未测（同 U1） | 低（相对网络/回调） | 安全边界：包名/版本/签名校验不可删；失败文案/异常 | 无 GitHubReleaseUpdater 网络/校验单测；需真实签名/改包名/版本/签名/旧版本用例 | 真机分段 trace；先确认占比 |
| **H5** | 其它首页/年历细项（次要）：`YearMonthMorph` 的每帧 `copy`/String key；`CalendarGrid` List 复制；`HomeScreen` 的 `dayContent` lambda 重建 | 未单独测 | 低–中 | 同 H3/H1 像素/交班 | 同上 | 先有 trace 再考虑 |

**已排除 / 不应误判为瓶颈（来自只读审查）**：`MonthBlockWindow` 的循环形状、`blockModifier` 的 remember、`Modifier.offset{}`/`graphicsLayer` 延迟读取、`visibleRows`/`topIndex` 的 `derivedStateOf`、`MorphTextLayouts.shared` 量化、`HIDDEN_ALPHA=0.004`、`MonthFlowPhysics` 日志门控，均是既有性能契约；`VACUUM INTO`、CRC/长度校验、64KB 流式 buffer、PBKDF2 210,000 次、`GitHubReleaseUpdater` 的 SHA-256 增量校验与签名校验是正确性/安全成本，不宜为性能删除；更新检查耗时由网络主导（manifest 15s/20s timeout 是故意设置）；`app` 全量 lazy 初始化、`SettingsStore` 缓存、`prepare()` 在线程外调度，属于正确设计。

## 6. 建议的下一轮测量顺序（只列测量，不改代码）

1. 真机/硬件 GPU + Macrobenchmark 模块作为正式验收基线（启动、首页 morph/滚动、编辑器输入、分享渲染）。
2. 先用 Perfetto/method trace 确认 **E1（编辑每键）**、**B1（全 SKIP 导入仍重建索引）**、**H1（周 morph 重组）**、**SH1（分享固定开销 vs 渲染）** 的占比；这些已有本轮线索，但仍缺少归因。
3. 在受控更新源上验证 **U1**（onProgress 次数/下载墙钟/通知更新），否则该候选只能停留在静态判断。
4. 在 FTS5 可用设备上单独复测 **Q1/Q2/B1** 的 FTS 分支；本报告的搜索基线只覆盖 LIKE。
5. 建立报告/日志对比口径：所有设备测量需注明 debug/release、GPU、刷新率、数据集，不能把本轮 emulator 数字与历史注释中的真机数字混用。

## 7. 原始证据位置

- 冷启动：`/tmp/jdperf/coldstart-empty/`、`/tmp/jdperf/coldstart-first/`、`/tmp/jdperf/coldstart-populated/`
- morph：`/tmp/jdperf/morph-cycles-populated/`（另有 `/tmp/jdperf/morph-cycles/` 为空库）
- 滚动：`/tmp/jdperf/scroll-populated/`（另有 `/tmp/jdperf/scroll/` 为空库）
- 搜索：`/tmp/jdperf/search/`（`search_timing.sql/.out`、`uiauto-*.log`、`poll-overhead.log`）
- 编辑器：`/tmp/jdperf/editor/uiauto-editor-big.log`、`uiauto-editor-small.log`
- 分享：`/tmp/jdperf/share/uiauto-share-1.log`、`uiauto-share-small.log`
- 更新：`/tmp/jdperf/update/uiauto-update-1.log`、`/tmp/jdperf/update-manifest.json`
- 备份：`/tmp/jdperf/backup/`（import/export 日志、导出的 `.jdiary` 在 `/tmp/jdperf/backup/exported/`）
- JVM / Robolectric：`/tmp/jdperf/writingstats/`、`/tmp/jdperf/robolectric/`
- Connected test：`/tmp/jdperf/connected-test.log`、`app/build/outputs/androidTest-results/connected/debug/TEST-Pixel_10_Pro(AVD) - 17.xml`
- 临时 UIAutomator 源码与 jar：`/tmp/jdperf/uiauto/src/com/cov/perf/`、`/tmp/jdperf/uiauto/perf.jar`；应用的 DB 快照：`/tmp/jdperf/app-state-snapshot/`

## 8. E1 确认性 profiling：编辑器大文本输入（2026-12-26 追加）

> 本节只确认上一轮候选 E1（编辑器每键整篇 Spannable 解码 + 全量修补）。**未改生产代码、测试、依赖或配置**；临时测量装置与原始日志都在 `/tmp/jdperf/`。设备/包仍是 debug 2.0.9 + Pixel 10 Pro AVD（API 37，60Hz，SwiftShader）；文本为 D2 的 `2023-06-15`（种子 55,830 字符 / 224 parts；列表项拆行后编辑器文本 56,424 字符 / 251 行；随后带 3 个已输入字符的草稿为 56,427–56,429，行数不变）。

### 8.1 测量装置与口径

- **调用次数（exact）**：`am profile start --streaming com.cov.justdiary /data/local/tmp/e1_stream.trace` → 一个 `input keyevent 29` → 等约 3s → `am profile stop`。生成 262MB 的 ART streaming method trace：19,569,993 条 record、2,633 个方法，streaming 无 buffer 溢出。自写 `/tmp/jdperf/parse_stream.py` 按 ART streaming v3 解析（`SLOW` + `0xf3`；u16 tid=0 为 opcode 1=method/2=thread/3=summary，否则 u16 tid + u32 method|action + u32 cpu + u32 wall）。这份 trace 的 wall 时间被方法跟踪放大约 12×（`onUserText` 669.3ms vs 1ms sampling 53.8ms），**只用于路径与调用次数，不用于时间**。
- **时间（1ms sampling）**：`am profile start --sampling 1000 com.cov.justdiary ...` → 等 0.5s → `input keyevent 29` → 2.5s → stop → 拉回。大文本 3 次（`e1_sampling.trace`、`e1_sampling_b2.trace`、`e1_sampling_b3.trace`）；20,024 / 41,081 字符各 3 次；6,353 与 90 字符额外用 `--sampling 100` 捕获。采样分辨率 1ms（100µs 仅小样本），短于采样间隔/未被采到的函数会缺失（例如 90 字符的 `fromSpannable` 没被采到，不能记成 0）。所有时间是 sampling 结果，含 1ms 量化与明显 run-to-run 波动。
- **单键场景**：Editor 初始光标落在文本开头（插入后文本前缀由 `A long walk...` 变为 `aaaA long walk...`），即插在第一行（title 行）**行首**。此场景 `needsWholeLineRewrite=false`、`needsBlockMetricsRewrite=false`、`hasLeakedParagraphSpan=false`，`revision` 未增加，**没有触发 `SpannableBridge.toSpannable` 整篇回写**，也没有 `applyPendingFlags`。因此本节的 3 次解码 / 修补计数是“普通无回写插入”的路径；在带样式行尾输入（会 `revision++` 并整篇 `toSpannable`）与中文 IME 组合输入未包含，见 8.6 限制。
- **两个窗口**：W1 = `RemoteInputConnectionImpl.commitText` 起点 → 第二次 `EditorScreenKt.hasChanges` 结束；W2 = commitText → `EditorDraftStore.save` 完成（草稿真正落盘）。W1 的中位/区间是 [531.3, 501.2, 407.4]ms → 中位 **501.2ms**；主线程 busy（不含 `nativePollOnce` 空闲）[295.3, 265.0, 167.7]ms → 中位 **265.0ms**；`nativePollOnce` idle [234.4, 236.2, 239.7]ms → 中位 **236.2ms**。下面 §8.3 的明细百分比以第一次完整 trace（W1=531.3ms）为截面。

### 8.2 问题 1：一次输入实际经过哪些函数、各多少次？

**结论：是，而且不止两次。每键触发 3 次整篇 `SpannableBridge.fromSpannable`；在 55,830 字符文本上每次 251 行，所以每键 753 次 `parseLine` / 753 次 `extractRuns`。**

exact streaming method trace（单键，主线程）的关键计数：

| 函数 / 调用点（源码） | 次数 | 说明 |
|---|---:|---|
| `EditorTextArea.afterTextChanged`（`EditorTextArea.kt:251`） | 1 | 前有 `onTextReplaced` 1 |
| `EditorTextState.onUserText`（`EditorTextState.kt:68`） | 1 | 内部在 `:87` 调 **`SpannableBridge.fromSpannable` #1** |
| `SpannableBridge.fromSpannable` / `SpannableDecoder.fromSpannable`（`SpannableDecoder.kt:33`） | **3** | ① `onUserText:87`；② `afterTextChanged:255` → `currentSelection:343`（`:344` 再调用 `fromSpannable`）；③ `onSelectionChangedListener`（`EditorTextArea.kt:214-218`）因 span 变化触发 `DiaryEditText.onSelectionChanged`（`DiaryEditText.kt:553`）→ 同一个 `currentSelection` |
| `SpannableDecoder.parseLine`（`SpannableDecoder.kt:138`） | **753** | 3 × 251 行 |
| `SpannableDecoder.extractRuns`（`SpannableDecoder.kt:201`） | **753** | 每行一次 |
| `SpannableDecoder.freeStartSpans` / `EditorModel.mergeRuns` / `TextRun.<init>` | 753 each | 每行一次 |
| `EditorSelectionMap.locate`（`EditorSelection.kt:63`） | **6** | `currentSelection` 每调用 2 次 locate = 4；`onUserText` 内 2 次（`coerceTo` / `needsBlockMetricsRewrite`） |
| `EditorSelectionMap.displayLength`（`EditorSelection.kt:47`） | 1,521 | 全篇行长度多次扫描（`onUserText` 子树内 509） |
| `EditorLine.isCard` / `getDisplayText` / `getText` | 1,780 / 1,772 / 490 | 多次全表/全行读取；说明不只一遍 full-list pass |
| `EditorTextState.onSelectionChanged`（`EditorTextState.kt:509`） | 2 | afterTextChanged 显式 1 + span 变化 listener 路径 1 |
| `DiaryEditText.onSelectionChanged`（`DiaryEditText.kt:553`） | 1 | 第 2 次 `currentSelection` 的入口 |
| `needsWholeLineRewrite`（`EditorTextState.kt:130`，251 行循环） | 1 | `:109` 调用 |
| `needsBlockMetricsRewrite`（`:156`） | 1 | `:115` 调用 |
| `hasLeakedParagraphSpan`（`SpannableDecoder.kt:115`，251 行循环） | 1 | `:117` 起；采样中 5.3ms（其中 self 4.1ms） |
| `isBlockedNewlineInsertion`（`EditorTextState.kt:72` 分支） | 1 | 普通字符插入为 false |
| `repairAfterEnter` / `keepStylesForBlankLines` / `carryOverStylesWhenTyping`（`EditorParagraphOps.kt:194/314/283`） | 1 each | 后两者 `lines.mapIndexed` 全 251 行；`repairAfterEnter` 因 `lines.size <= previous.size` 开头 early-return |
| `updateComposition` / `consumeInsertedRange` / `keepCaretVisible` | 1 each | afterTextChanged 尾部 |
| `SpannableBridge.toSpannable` / `applyPendingFlags` | **0** | 本场景 `revision` 未增加、没有待输入 flags（见 8.1 场景） |

输入后、Compose/草稿阶段（1ms sampling 直接观察到，或由代码调用点确定）：

| 函数 | 次数 | 证据 |
|---|---:|---|
| `EditorScreenKt.hasChanges`（`EditorScreen.kt:982`） | **2** | 采样发生在 770.7ms 与 1079.1ms；每次内部 `linesToParts` 2 次（state / initial） |
| `EditorPartsCodec.linesToParts`（`EditorPartsCodec.kt:26`） | **5** | `hasChanges` 2×2 + `currentDraft` 1；采样捕到 3 个区间合计 6.3ms（两次 hasChanges 各 2.5ms、currentDraft 1.3ms；即 5 次都落在这些区间里） |
| `EditorScreenKt.EditorScreen$currentDraft`（`EditorScreen.kt:225`） | 1 | 1022.3 → 1074.9ms |
| `ContentFlatten.serializeContent`（`ContentPart.kt:249`） | 1 | 1023.6 → 1074.9ms，51.4ms |
| `DiaryPageViewModel.onEditorDraftChanged` / `DiaryDraftController.onEditorDraftChanged`（`DiaryDraftController.kt:68`） | 1 / 1 | 1074.9 → 1076.2ms |
| `EditorDraftStore.save`（`EditorDraftStore.kt:62`） | 1 | 后台线程 1327.8 → 1355.1ms（27.3ms；另一次 250ms `delay`） |
| `EditorScreen` recomposition | 2 | 采样两次（770.7、1079.1ms） |
| `DiaryEditText.onDraw` | 5 | 首次 778.2ms（本次更新）；之后 1278.1 / 1779.1 / 2279.8 / 2777.2ms 是 500ms 光标闪烁，不是输入处理 |

### 8.3 问题 2：时间主要花在哪里？

以第一次完整 1ms 采样（W1=531.3ms）为截面，阶段时间（主线程）：

| 阶段 | 墙钟 | 占 W1 |
|---|---:|---:|
| commitText → onUserText（TextView / SpannableStringBuilder 替换、初始 layout） | 38.9ms | 7.3% |
| `onUserText`（其中 `fromSpannable` 47.3ms + 修补/检查 6.5ms） | 53.8ms | 10.1% |
| `currentSelection` #1（其中 fromSpannable 20.4ms；locate 等 1.3ms） | 21.7ms | 4.1% |
| `onSelectionChanged` | 5.0ms | 0.9% |
| span 变化 listener → `currentSelection` #2（其中 fromSpannable 28.9ms） | 28.9ms | 5.4% |
| listener 后 → `hasChanges` #1（layout/reflow） | 70.6ms | 13.3% |
| `hasChanges` #1 + 首次 `onDraw` | 8.6ms | 1.6% |
| 等帧/去抖 → `currentDraft`（其中 main idle 234.4ms） | 243.0ms | 45.7% |
| `currentDraft`（`linesToParts` 1.3ms + `serializeContent` 51.4ms） | 52.6ms | 9.9% |
| `onEditorDraftChanged` → `hasChanges` #2 | 6.7ms | 1.3% |
| 未归因/采样误差 | 1.5ms | 0.3% |

逐项回答：

- **Spannable 解码**：**96.6ms**（3 次 fromSpannable；单次完整 trace 的 18.2%；3 次中位 82.1ms；三次分别为 47.3 / 20.4 / 28.9ms）。`com.cov.justdiary` 全部方法 self time 只有 17.1ms（3.2% W1），因为大量工作在 `SpannableStringBuilder.getSpans/charAt/countSpans`、`androidx.emoji2.text.SpannableBuilder.isWatcher` 等框架/SDK 内。后者单方法 self **45.5ms（8.6% W1）**，是最大的单项 busy 方法（EmojiCompat 的 Spannable 包装）；解码不是“纯 Kotlin 循环”那么便宜。
- **EditorTextState 重建 / 全量修补**：`onUserText` 除 fromSpannable 外的 6.5ms（其中 `hasLeakedParagraphSpan` 5.3ms、`needsWholeLineRewrite` 1.2ms；3 个 repair 函数各 1 次，合计落在这一预算内，没有成为采样级热点）+ `onSelectionChanged` 4.9ms ≈ **11.4ms（2.1% W1）**。全量修补发生在：`keepStylesForBlankLines`、`carryOverStylesWhenTyping` 都是 251 行 `mapIndexed`；`needsWholeLineRewrite` 251 行；`hasLeakedParagraphSpan` 251 行。它们不是主要成本。
- **选区映射**：`currentSelection` 两次共 **50.6ms（9.5% W1）**，但其中 **49.3ms 是两次重复 fromSpannable**；`EditorSelectionMap.locate` 六次合计约 1.3ms。**贵的是为选区重新解码整篇，不是 locate 算法本身。**
- **linesToParts**：5 次 ≈ **6.3ms（1.2% W1）**（hasChanges ×2 各 2.5ms + currentDraft 1.3ms）；不是主要成本。
- **JSON 序列化**：`ContentFlatten.serializeContent` 1 次 **51.4ms（9.7% W1；3 次中位 47.9ms）**，在主线程 `currentDraft` 内；`EditorDraftStore.save` 在 IO 上还会把 `EditorDraft`（含 contentJson 字符串）再序列化一次，27.3ms。
- **250ms 草稿落盘**：`onEditorDraftChanged`（1074.9ms）→ `save` 开始（1327.8ms）= 252.9ms 等待；`save` 本身 27.3ms 在后台线程。**commitText 到草稿落盘完成 = 804.8ms**（W1 只到 1081.6ms 的 UI 状态更新）。250ms 期间主线程 idle，不阻塞输入；但它是端到端等待的大头之一。
- **输入的等待/空闲**：W1 内 main idle（`nativePollOnce`）**234.4ms（44.3%）**，主要是 700→770ms 等下一帧、779→1022ms 等帧/去抖；加上 W2 的 250ms 去抖等待，从 commitText 到草稿完成共约 497ms idle（804.8ms 的 62%）。另外 120 字符对照（见 8.4）显示 adb 输入/IME/Compose 字段基线在这台 emulator 上本身就要 2.4–3.4s。
- **Android 文本替换/布局（问题列表外的实测大项）**：commitText→onUserText 37.4ms + listener 后 69.2ms = **106.6ms（20.1% W1）**；`android.text/graphics/layout` 相关类 self 合计 88.7ms（16.7% W1；MeasuredText、Paint、LineBreaker、TextUtils 等）。所以即使完全去掉 3 次解码，仍有约 20% 的帧内时间在平台文本布局上；这也是不能把 4.2× 只归给 H1 式“多解析一遍”的原因。

补充的 self-time 分布（第一次 trace）：`kotlinx.serialization` 40.1ms（7.6%）、`SpannableStringBuilder`/android.text 36.2ms（6.8%）、`android.graphics`/util 等(含 MeasuredText 20.2、Paint 19.2) 也占显著比例；`com.cov.justdiary` 17.1ms（3.2%）。

### 8.4 问题 3：是否随文本长度增长，4.2× 是否主要是编辑器处理？

**单键采样，按文本规模（每组 3 次，中位，括号为 min–max）**：

| 文本 | 行 / 字符 | `onUserText` | `fromSpannable` ×3 合计 | `currentSelection` ×2 | `serializeContent` | `currentDraft` |
|---|---:|---:|---:|---:|---:|---:|
| 90 字 | 2 / 90 | 未采到 | 未采到 | 未采到 | 0.2ms（100µs） | 0.5ms（100µs） |
| s1 | 20 / 6,353 | 未采到 | 未采到 | 未采到 | 6.3ms（100µs 一次） | 6.5ms |
| s2 | 60 / 20,024 | **14.8**（13.5–16.2） | **30.2**（27.5–31.8） | 18.3（15.7–23.4） | 20.1（19.5–23.6） | 20.1（19.5–23.6） |
| s3 | 120 / 41,081 | **33.0**（29.5–42.8） | **56.8**（47.9–60.3）* | 21.6（19.6–37.5） | 35.9（19.6–37.9） | 37.2（21.4–40.9） |
| big | 251 / 55,830 | **53.8**（20.9–56.1） | **82.1**（34.5–96.6） | 36.5（21.5–50.6） | 47.9（25.8–51.4） | 50.5（28.9–52.7） |

\* s3 第 3 次只捕到 2 个 `fromSpannable` 区间（47.9ms）；其余两次为 56.8/60.3ms。s1/small 的解码低于采样分辨率/未被捕到，不能当 0，也不用于单位成本。

- 随 60→120→251 行，`fromSpannable` 三次合计中位 30.2 → 56.8 → 82.1ms（约 **0.11–0.17ms/行**）；`onUserText` 14.8 → 33.0 → 53.8ms；`serializeContent` 20.1 → 35.9 → 47.9ms（约 0.9–1.0ms/kchar，另有 6.3k 的 6.3ms、90 字的 0.2ms）。**成本随文本长度明显增长。**
- **120 字符输入对照（3 次 `input text`，同一 UIAutomator harness）**：big 编辑器 10,039/10,070/10,096ms（中位 **10.07s**）；small 编辑器（约 90 字符）3,155/1,930/2,410ms（中位 **2.41s**）→ 4.2×；**search 输入框（非编辑器、90 字文本）** 2,784/3,422/3,945ms（中位 **3.42s**）。同一台 emulator 上，120 字符的注入+轻量 Compose 字段本身已经是 2.4–3.4s；所以 big 的 10.07s 不是“设备比 small 慢”——设备、注入方式、动画比例相同，唯一变量是文本规模。
- **量级对账**：big 的 `input text` 1.5s 后只有 91–105 个字符落地（前一轮基线）；单键 `fromSpannable` 中位 82.1ms × 91–105 ≈ **7.5–8.6s**，已与 10.07s 同量级（还没有算 layout/linesToParts/JSON）。small 2.41s 与 search 对照 3.42s 同量级，说明与文本规模无关的基线约 2.4–3.4s；big 相对 small 多出的 7.66s（相对 search 对照组多 6.65s）可归于长度相关的编辑器处理。
- **结论**：“4.2× 主要由编辑器处理造成，而不是输入注入/设备性能差异”成立：同一设备、同一注入、同一 120 字符；4.2× 的差来自文本变长后每键 3 次整篇解码 + 平台文本布局等。**但绝对 10.07s 被 emulator/SwiftShader/`input text` 注入放大，不能外推到真机**；单键 W1=501ms 含 236ms idle/250ms 去抖，不能乘 120 直接推算连续输入。

### 8.5 问题 4：最多两个最小改动候选

#### 方案 A（推荐先做）：选区换算复用刚解码好的 `state.lines`，消除 2 次重复全篇解码

- **改哪里**：`EditorTextArea.kt:255` 的 `state.onSelectionChanged(currentSelection(spanned, ...))` 与 `:214-218` 的 `onSelectionChangedListener` → `currentSelection`（`:343-353`）这两条路径。`onUserText` 已在 `EditorTextState.kt:87-95` 把当前 `spanned` 解析成 `state.lines`；选区只需要行边界/标记长度，不需要再次构建 `EditorLine`/spans/runs。可让这两处用 `state.lines` 的行映射（或给 `currentSelection` 传入已解码 lines / 轻量行边界表）。
- **预期收益**：`fromSpannable` 3 → 1 次；单次完整 trace 的 96.6 → 约 47.3ms（W1 531 → 约 482ms，约 −9%）；3 次中位 82.1ms 同比例约 −48ms/键；同时少掉 2×753 次 parseLine/extractRuns 和 2 次每行 getSpans 扫描。`locate` 本身只有约 1.3ms，所以收益几乎全部来自去掉重复解码；文本越长，绝对收益越大。
- **风险 / 会碰到的输入规则**：`state.lines` 与当前平台 `spanned` 在 IME 组合中、`afterTextChanged` 早退（空引用行/居中空行的回车被吃）、`hasLeakedParagraphSpan` 回写、卡片/phantom/列表 marker 等边缘路径上可能暂时不同；`onSelectionChanged` 两次触发的顺序（afterTextChanged 显式 + span 变化 listener）与选区最终值必须保持；跨行选区要保留 `endLineIndex`。方案涉及规则 3/4/5 的行/选区语义。
- **行为等价验证**：现有 `EditorStateTest`（spannable round trip、rule 4 两路径）、`EditorSelectionTest`（locate / flatOffset 互逆）、`EditorModelTest`、`DiaryPageStateTest`（草稿恢复等）、`DiaryRepositoryRobolectricTest`（编辑器往返）；**新增 characterization**：带 marker/卡片/phantom/多行选区/组合区/被吃掉回车的文本，对全部 flat offset 比较“旧 `currentSelection(spanned)`”与“新 `currentSelection(state.lines)`”，并覆盖 afterTextChanged 早退路径；之后再跑同款单键 trace 确认 fromSpannable 3→1、120 字符对照。
- **第一步**：不改生产代码，先在 `/tmp`/characterization 里记录每个事件时 `state.lines` 与 `SpannableBridge.fromSpannable(spanned)` 是否逐行等价、所有 offset 的选区是否相等，特别是 IME 组合、span-only 选择变化、被吃回车三类；确认后先替换 `afterTextChanged` 那一处，再替换 listener 那一处，每一步重跑相关 suite。

#### 方案 B（次选）：把 `currentDraft()` 的 `linesToParts` + `serializeContent` 移出主线程 / 降频

- **改哪里**：`EditorScreen.kt:225-239` 的 `snapshotFlow { state.lines to state.selection }.drop(1).debounce(250).collect { ... currentDraft() }` 在 main 上同步做 `linesToParts` + `serializeContent`；`EditorScreen.kt:436` 的 `onFlushDraft = { ... currentDraft() }` 也是。可把 `EditorDraft.contentJson` 的纯 CPU 构造放到 IO/Default（或仅在真正落盘前构建），保留 `onFlushDraft` 的“当前最新内容”语义。`EditorDraftStore.save` 已在 IO。
- **预期收益**：单键采样 `currentDraft` 52.7ms（其中 serialize 51.4ms、linesToParts 1.3ms）→ 约 51.4ms 主线程工作移走（W1 的 9.7%；3 次中位 serialize 47.9ms、currentDraft 50.5ms）。它改善输入停顿时主线程与草稿延迟，但**不解决 120 字符连续输入的主成本**（连续输入时 debounce 只在末尾触发一次，单键 trace 的等待/序列化不能直接摊到每个字符）；因此次于方案 A。
- **风险**：`onFlushDraft` 在 ON_STOP/返回时必须已有最新草稿；Compose `debounce(250)` 与 `DiaryDraftController` 的 `delay(250)` 的取消/最后一次赢顺序不变；不能出现旧快照覆盖新草稿；`EditorDraft.contentJson` 必须与旧路径逐字节一致；UI state 更新要在 main。
- **行为等价验证**：`DiaryPageStateTest`（草稿恢复/清除）、`EditorDraftStoreTest`（draft 序列化/恢复）、`ContentFormatTest`（content_json golden）；新增 characterization：快速编辑→debounce→flush 的最终 draft 内容、选择、顺序与旧路径完全相等，覆盖 ON_STOP/返回/取消/跨日；两次 debounce 的时间线。
- **第一步**：先用 characterization 固定当前 `currentDraft` / `onFlushDraft` 的调用顺序与最新内容保证（ON_STOP/返回/取消），并从 1ms sampling 确认 51.4ms 是否在关键路径；确认后再决定是否拆移构建函数。

**推荐**：先做 **A**（每键 3→1 次全篇解码，直接命中主成本、可测且随长度增长）；B 作为第二顺位。不建议把“增量解析/只重建受影响行”当第一个改动：潜在收益更大，但要重做 spans→model 的等价边界，风险和验证量明显更高。`androidx.emoji2.text.SpannableBuilder.isWatcher` 45.5ms 是重要观察，但改它会影响 emoji 显示，且不属于 E1 的重复调用，本轮不列为候选。

### 8.6 证据位置、复现与限制

- 大文本 3 次 1ms sampling：`/tmp/jdperf/e1_sampling.trace`、`e1_sampling_b2.trace`、`e1_sampling_b3.trace`；中间规模：`e1_sampling_s2*.trace`（3 次，20,024 字）、`e1_sampling_s3*.trace`（3 次，41,081 字）、`e1_sampling_s1_100.trace`（6,353 字，100µs）；90 字：`e1_sampling_small*.trace`。
- exact streaming method trace：`/tmp/jdperf/e1_stream.trace`（262MB，19,569,993 records）；解析结果 `e1_stream_parsed.pkl`；解析脚本 `/tmp/jdperf/parse_stream.py`；聚合脚本 `/tmp/jdperf/summarize_e1_all.py`、`analyze_e1_sampling.py`。
- 120 字符对照：`/tmp/jdperf/editor/uiauto-editor-big.log`、`uiauto-editor-small.log`（前一轮，各 3 次）；`/tmp/jdperf/search/uiauto-type120-control.log`（本次 search 字段 3 次）。
- 命令骨架：`am profile start --sampling 1000 com.cov.justdiary /data/local/tmp/e1_sampling.trace` → `input keyevent 29` → `am profile stop com.cov.justdiary` → `adb pull`；exact 计数把 `--sampling 1000` 换成 `--streaming`。完整单键来源、设备、包同 §2–§3。
- **限制**：(a) sampling 1ms（100µs 只 small/s1），单次/3 次波动大，且短方法可能完全不被采到；(b) streaming method trace 的 wall 时间放大约 12×，只用它拿 counts；(c) 只测了“在文本第一行行首插入”的无回写路径，没有测带样式行尾插入（revision++ → toSpannable 整篇回写）、跨行选区的 currentSelection 价格，以及真实中文 IME 组合；(d) 所有绝对时间是 debug + emulator + SwiftShader，不外推到真机；(e) `hasChanges`/`linesToParts`/`currentDraft` 等后段计数来自 1ms sampling + 代码调用点，streaming trace 在 Compose 前结束，没有它们的 exact 计数。

## 9. E1 方案 A 实施结果（2026-12-26 追加）

> 接 §8 的方案 A。先完成等价性验证（收窄 gate），通过后才改代码；本轮只做方案 A，未做方案 B 或其它优化。

### 9.1 收窄后的等价性 gate（通过）

- **消费者搜索**：生产代码里 `currentSelection` 只有两个调用点——`EditorTextArea.kt:218` 的 `onSelectionChangedListener` 与 `:257` 的 `afterTextChanged`（`EditorTextArea.kt:350` 定义）；两处都直接作为 `state.onSelectionChanged(...)` 的参数，没有其它消费者。测试文件中的同名注释/harness 不是生产消费者。
- **gate 的变化**：首轮严格 gate 在 blocked-newline（输入法在居中空行直接 `commitText("\n")`、被规则 4 吃掉）上失败并停止（见 `ec69bd6 test: add E1 selection equivalence characterization` 的 `blocked newline keeps a transient row divergence`）：`onUserText` 早退后 `state.lines` 还是 2 行，而 `spanned` 已多出第 3 行；实际选区 flat 4 上，旧换算得 `EditorSelection(lineIndex=2,0,0)`、候选得 `EditorSelection(lineIndex=1,0,0)`。收窄后**允许 blocked-newline 的 raw 值不同**，但要求两条调用点在调用 `state.onSelectionChanged` 之后，最终写入的 `state.selection`、`pendingFlags`、`currentLine` 等派生状态完全一致。
- **characterization test**：`app/src/test/java/com/cov/justdiary/ui/diary/EditorSelectionStateLinesEquivalenceTest.kt`（4 个测试，全部通过）：
  - `all reachable call sites outside the blocked newline match`：16 个实际路径（普通插入、跨行选区、只移动光标、回车续项/空列表回车/行首标题引用/中间拆行、带样式行尾、卡片、phantom、marker、跨行删改、span-only 等）的 call-site (start,end) 都满足 `fromRaw == fromState`；
  - `IME composing call sites are included and match`：`state.composing == true` 时的 `afterTextChanged` 与 listener 调用点均覆盖且一致；
  - `every caret and cross-line range in a mixed document matches`：含 marker + quote + card + title + phantom 的文档，遍历全部 `0 ≤ start ≤ end ≤ length` 选区对，raw 一致；
  - `blocked newline raw rows differ but post-coerce state is identical`：记录并断言 raw 差异仍然存在（`fromSpannable` 3 行 vs `state.lines` 2 行；只有 flat offset 4 有分歧；`afterTextChanged` 与 `onSelectionChangedListener` 都看到），并用旧/候选两套 `Harness` 跑同一脚本，**逐调用点**比较 `state.onSelectionChanged` 之后的完整派生状态：`selection`、`pendingFlags`、`currentLine`、`activeFlags`、`selectionFlags`、`currentFormat`、`lineRange`、`centerEnabled`、`composing`、`revision`、`lines` 全部相等；之后平台文本与光标也相等。
- gate 通过后，生产改动与收窄后的测试一起提交：`8626b25 perf: reuse decoded lines for editor selection`。

### 9.2 代码改动

- `EditorTextArea.kt:218`（`onSelectionChangedListener`）与 `:257`（`afterTextChanged`）两处 `currentSelection(spanned, selectionStart, selectionEnd)` 改为 `currentSelection(state.lines, selectionStart, selectionEnd)`，复用同一时刻已经由 `onUserText` 解码好的行模型；不再为选区换算调用 `SpannableBridge.fromSpannable`。
- `EditorTextArea.kt:350` 的 `private fun currentSelection` 参数由 `Spanned` 改为 `List<EditorLine>`，函数体删除原来的 `val lines = SpannableBridge.fromSpannable(text)`；`locate`、单行/跨行的 `EditorSelection` 构造与 `onSelectionChanged` 的 `coerceTo` 逻辑完全未动。
- 未改 `EditorTextState.onUserText`（内部解码、修补、blocked-newline 早退均原样）；未增加状态字段；未改回调顺序与次数（`onUserText` 1 → `onSelectionChanged` 1 → `updateComposition` → `consumeInsertedRange`；listener 仍 1 次/回调）；跨行选区语义未变。

### 9.3 构建与测试

- `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain`：**BUILD SUCCESSFUL**；86 个测试 suite、**743 个用例**，0 失败、0 错误、0 跳过；新增的 `EditorSelectionStateLinesEquivalenceTest` 4/4 通过。
- 改动文件：`app/src/main/java/com/cov/justdiary/ui/diary/EditorTextArea.kt`、`app/src/test/java/com/cov/justdiary/ui/diary/EditorSelectionStateLinesEquivalenceTest.kt`（提交 `8626b25`）。

### 9.4 前后测量（同一套单键临时装置）

**条件**：同一台 Pixel 10 Pro AVD（API 37，60Hz，SwiftShader）、debug 2.0.9(23)、`2023-06-15` 大文本、251 行、光标在第一行（title）行首、`input keyevent 29` 单键；`am profile start --sampling 1000`（1ms）每轮 3 次；exact 调用数用一次 `am profile start --streaming`。基线采于 §8（按键前文本 56,424 / 56,427 / 56,428 字符）；post 的主 3 轮（重新 `am force-stop` 并打开大文本后采集，与基线 b2/b3 的采法一致）为 56,429 / 56,430 / 56,431 字符，行数仍 251；单键场景与无回写路径相同。另有一次 stream 前、56,424 字符的 post 采样 W1=373.5ms（基线同阶段 531.3ms）。

**exact 调用次数（streaming method trace，单键）**：

| 函数 | 基线 | 方案 A |
|---|---:|---:|
| `SpannableBridge.fromSpannable` / `SpannableDecoder.fromSpannable` | **3** | **1** |
| `SpannableDecoder.parseLine` | **753** | **251** |
| `SpannableDecoder.extractRuns` / `freeStartSpans` | 753 / 753 | 251 / 251 |
| `EditorModel.mergeRuns` | 753 | 251 |
| `EditorTextAreaKt.currentSelection` | 2 | 2 |
| `EditorSelectionMap.locate` | 6 | 6 |
| `EditorSelectionMap.displayLength` | 1,521 | 1,521 |
| `EditorTextState.onUserText` | 1 | 1 |
| `EditorTextState.onSelectionChanged` / `DiaryEditText.onSelectionChanged` | 2 / 1 | 2 / 1 |
| `needsWholeLineRewrite` / `hasLeakedParagraphSpan` | 1 / 1 | 1 / 1 |
| `repairAfterEnter` / `keepStylesForBlankLines` / `carryOverStylesWhenTyping` | 1 each | 1 each |

**1ms sampling（每组 3 次，中位；括号为三次原始值）**：

| 指标 | 基线 | 方案 A | 变化 |
|---|---:|---:|---:|
| **W1**（commitText 起点→第二次 hasChanges 结束） | **501.2ms**（531.3 / 501.2 / 407.4） | **395.9ms**（468.3 / 395.9 / 377.9） | **−105.3ms（−21.0%）** |
| 主线程 busy | 265.0ms（295.3 / 265.0 / 167.7） | 156.3ms（233.5 / 156.3 / 136.1） | −108.7ms（−41.0%） |
| `nativePollOnce` idle | 236.2ms（234.4 / 236.2 / 239.7） | 239.6ms（234.7 / 239.6 / 241.8） | 基本不变 |
| `SpannableBridge.fromSpannable` 总耗时 | **82.1ms**（96.6 / 82.1 / 34.5）；3 次调用 | **19.0ms**（51.3 / 19.0 / 12.0）；1 次调用 | **−63.1ms（−76.9%）** |
| `EditorTextState.onUserText` | 53.8ms（53.8 / 56.1 / 20.9） | 26.0ms（56.9 / 26.0 / 13.4） | −27.8ms（−51.7%） |
| `EditorTextAreaKt.currentSelection` ×2 | 36.5ms（50.6 / 36.5 / 21.5） | ≤2.5ms（1.4 / 未采到 / 2.5；exact 调用仍为 2） | 约 −35ms |
| `hasChanges` | 3.4ms | 4.0ms | 在噪声内 |
| `linesToParts` | 6.2ms | 5.3ms | 在噪声内 |

- **结论**：`fromSpannable` 由 **3 次/键 → 1 次/键** 已由 exact trace 与 sampling 双重确认；`parseLine`/`extractRuns` 从 3×251 行降到 1×251 行；选区换算本身仍有 2 次 `currentSelection`/`locate` 6 次，但不再附带解码。W1 中位从 501.2ms 降到 395.9ms（−21.0%），busy 降、idle 持平；直接可归因的是解码链路（`fromSpannable`/`onUserText`/`currentSelection`），W1 其余变化里含有 sampling 噪声（非目标阶段也波动，如 `serializeContent` 中位 47.9→25.5ms）。
- **噪声/限制**：1ms sampling 的 run-to-run 波动仍大（基线 W1 407.4–531.3ms，post 377.9–468.3ms；post 三次都低于基线中位）；post 与基线的文本长度差 ≤5 字符，仍为 251 行；这里沿用 §8 的 debug + emulator + SwiftShader 条件，绝对秒数不外推真机，也未重测 120 字符端到端。**另一种 post 采集方式（256MB streaming trace 结束后不重启进程、直接采的 `e1_post_sampling_b2/b3`） W1 为 649.4/594.5ms，各阶段整体放大**（commitText 段和 `hasChanges`/`serialize` 都变慢，且未按基线 b2/b3 的“重开进程”协议采集）；这两条不纳入主对比，但说明 W1 高度依赖进程/系统状态，判断应以 exact 调用数 + 同条件 3 轮 + 解码耗时为主。

### 9.5 证据位置

- post exact streaming trace：`/tmp/jdperf/e1_post_stream.trace`（268,493,029 字节，19,124,513 records）；计数脚本 `/tmp/jdperf/count_stream_calls.py`。
- post 1ms sampling（主对比，重开进程后）：`/tmp/jdperf/e1_post_sampling_c1.trace`、`_c2.trace`、`_c3.trace`；stream 前 56,424 字的一次：`/tmp/jdperf/e1_post_sampling.trace`；stream 后未重开进程的噪声样本：`/tmp/jdperf/e1_post_sampling_b2.trace`、`_b3.trace`；分析脚本 `/tmp/jdperf/analyze_e1_post.py`。
- 文本长度/前缀核对：`/tmp/jdperf/e1_post_after1_ui.xml`、`e1_post_after_stream_ui.xml`、`e1_post_after_extra_ui.xml`、`e1_post_after_b2_ui.xml`、`e1_post_after_b3_ui.xml`、`e1_post_reopen_ui.xml`、`e1_post_after_c3_ui.xml`（按键前 56,424；依次 56,425→56,426→56,427→56,428→56,429；重开 56,429→c1 56,430→c2 56,431→c3 56,432，均 251 行）。
- 基线证据与脚本（`e1_sampling*.trace`、`e1_stream.trace` 等）见 §8.6；性能基线原值见 §8.3/§8.4。
- 等价性 gate：测试文件与 `ec69bd6` / `8626b25` 两个提交；消费者搜索命令：`grep -RIn --exclude-dir=build --exclude-dir=.git --exclude='*.md' 'currentSelection(' app/src/main`（生产代码只命中定义与两个 `state.onSelectionChanged(...)` 调用点）。

## 10. B1 准备：全 SKIP 导入与搜索索引重建（2026-12-26）

> 本轮只做 B1 准备：确认判断、补 characterization 测试、给跳过条件与成功标准。**未修改生产代码、未实施条件跳过**。新增测试 `DiaryImportSearchIndexContractTest`（6 个用例），提交 `daf0ae6 test: characterize B1 import search index rebuild`。

### 10.1 判断确认：全 SKIP 时 merge 到底写了什么

**结论：全 SKIP 时，`DiaryBackupMerger.merge` 在重建之前确实没有其它主库写操作；它的唯一 SQLite 写是末尾无条件的 `searchIndex.rebuildSearchIndex(mainDb)`。** 但“整个导入流程”并非无副作用——设置/镜像凭证的 SharedPreferences 写、成功后的孤儿图片文件清理在后面的层发生，且与 SQLite 无关。

**merge 路径（`DiaryRepository.mergeBackupDatabase` → `DiaryBackupMerger.merge`）**：

- `requireBackupSchema`（`DiaryBackupReads.kt:46`）与 `validateBackupImageSources`（`:29`）：只读备份库；备份库以 `OPEN_READONLY` 打开（`DiaryRepository.kt:303`）。无主库写。
- 外层事务从 `mainDb.beginTransactionNonExclusive()` 开始（`DiaryBackupMerger.kt:38`）。对备份里每一天：`SELECT id FROM diary WHERE day_key = ?`（`:43-46`）；全 SKIP 时 `mode == ImportMode.SKIP && existingId != null` 分支只做 `skippedDays += 1; continue`（`:48-51`）——**不读 blocks、不调 `copyImage`、不 delete/insert/update、不做 FTS upsert**。`removedImageSrcs` 为空。
- 循环后 `searchIndex.rebuildSearchIndex(mainDb)`（`:117`）**无条件执行**；这是全 SKIP 时 merge 的唯一主库写。它在当前 merge 外层事务内完成：
  1. 每个 `edit_block`（500 行一个 chunk）执行 `UPDATE edit_block SET content_json=?, search_text=? WHERE id=?`（`DiarySearchIndex.kt:37-49`）——**同时做 `normalizeContent` 与 `flattenContent`**；
  2. `UPDATE diary SET summary=..., search_text=...` 全表重算（`DiarySearchIndex.kt:51`、`JustDiarySchema.kt:150-154`）；
  3. 若 `ftsSupported`：`DELETE FROM diary_fts` 后按 `diary.search_text` 逐条 `DELETE+INSERT`（`DiarySearchIndex.kt:53-58`）；
  4. `settings.searchIndexVersion = JustDiarySchema.SEARCH_INDEX_VERSION`（`DiarySearchIndex.kt:60`；SharedPreferences `just_diary_settings` 的 `search_index_version` key，**不是 SQLite，也不随 DB 事务回滚**）；
  5. 打印 `搜索索引重建完成：N 个片段，fts=...`。
- 之后 `setTransactionSuccessful()` / `endTransaction()`（`DiaryBackupMerger.kt:118-120`）。
- `DiaryRepository.mergeBackupDatabase` 返回前的 `deleteImagesIfUnreferenced(..., merged.removedImageSrcs)`（`DiaryRepository.kt:312`）：`srcs.isEmpty()` 时在 `DiaryImageFiles.kt:63` 直接 return——全 SKIP 时没有查询、没有删文件。

**非全 SKIP 时 merge 内的额外 DB 写**（对照，便于确认全 SKIP 的写面）：新增日只做 `INSERT diary`、每个 block 的 `INSERT edit_block`、`UPDATE diary` 文本列、可选 FTS upsert；覆盖日在此基础上先 `DELETE edit_block`、`DELETE diary`、可选 `DELETE diary_fts` 再重插（`DiaryBackupMerger.kt:57-113`）。图片文件只在写入非 SKIP 的天时由 `copyImage` 落盘；覆盖日的旧图在事务提交后由 `deleteImagesIfUnreferenced` 删除。

**merge 之后的导入调用链（SQLite 写：无）**：

- `BackupService.importBackup`（`BackupService.kt:86-164`）：merge 之后只做统计 copy、解析 `manifest.settingsJson` 并把它放进 `stats.restoredSettings`（**不在服务层写设置**）、必要时 `mirrorCredentials.save(...)`。后者写的是 SharedPreferences `update_mirror_auth`（`OssCredentialStore.kt:23-31`），不是 SQLite；它在全 SKIP 且备份带加密镜像凭证时仍会发生。`workDir` 解压/删除是缓存文件操作。**merge 之后没有其它主库 SQL 写。**
- `SettingsBackupCoordinator.runImport`（`SettingsBackupCoordinator.kt:112-165`）：成功后先 `cleanupOrphanImages(protected)`（`:131-135`；`DiaryImageFiles.kt:17-44` 只 `SELECT_ALL_BLOCKS` 读库、删除孤儿图片文件，**无 SQLite 写**）；若 `stats.restoredSettings != null`，`appSettingsApplier.applyImported(...)`（`:147`）→ `SettingsEffectExecutor.applyImported` 调用 `settings.save(new)`（`SettingsEffectExecutor.kt:34-49`，SharedPreferences 写 11 个业务项，**不写 `search_index_version`**），可能重排提醒/应用语言/主题；否则也 rearm 一次提醒。这些都不是主库 DB 写，但全 SKIP 仍可能发生（设置、凭证、孤儿图片文件、提醒）。
- 全 SKIP 时 `importedImages` 为 0：`BackupImageImporter.copyImage` 从未被调用（只在 `:78-82` 的非 SKIP block 写入时调用）。

因此，**若把 B1 的“只跳过 rebuild”成立**，全 SKIP 的 merge 事务将退化为只读查询 + 空事务；导入链仍可能写设置 prefs / 镜像凭证 prefs / 清理孤儿图片文件——这些不属于 B1 要消除的 SQLite 全库重建，也不是本次判断把它误当作“全 SKIP 无写”的理由。

### 10.2 最小安全跳过条件（方案，未实施）

把“没有导入数据变化 + 索引本来可用”作为跳过条件，且必须把 merge 事务的版本写入时序一并修好：

```text
hasDataChange = importedDays > 0 || overwrittenDays > 0
indexUsable   = searchIndexReady() &&
                (!ftsSupported || isFtsTablePresent(mainDb))

可以跳过 rebuild  ⇔  !hasDataChange && indexUsable && 已修复 10.2.1 的原子性缺口
```

（实现时可在 `DiarySearchIndex` 内复用 `ensureSearchIndex` 同一套 `searchIndexReady + FTS 表存在` 判定；`importedBlocks == 0` 可作防御性附加条件。）

**必须保留 rebuild 的情形**：

- **有新增或覆盖**：`importedDays > 0 || overwrittenDays > 0`。merge 本身就改了行；全量 rebuild 还负责全库 `normalizeContent`、`RECOMPUTE_ALL_DIARY_TEXTS`、FTS 重建，以及修复本次未涉及但已陈旧的索引行。测试 3/4 用“未受本次导入影响、被故意改坏的日期”证明当前/未来都应全量重建并立即可搜。
- **`searchIndexReady() == false` / `searchIndexVersion < SEARCH_INDEX_VERSION`（版本过期）**：即使全 SKIP / 空备份也必须重建（测试 2/6）。`searchIndexReady()` 只比较 `searchIndexVersion >= 4`（`AppSettings.kt:139-140`、`DiarySearchIndex.kt:22`）。
- **FTS 支持但 FTS 表缺失**：必须与 `ensureSearchIndex` 一样重建；否则搜索会走 FTS 分支却查不到（`SearchSql.kt:53-68`）。本环境 Robolectric `ftsSupported=false`，此分支要 FTS5 设备验证。
- **空备份**：`importedDays = overwrittenDays = skippedDays = 0`，没有数据变化。索引可用时可以跳过（无写入，天然安全）；索引版本过期/字段陈旧时必须重建（测试 5/6）。
- **已知原子性缺口未修复时**：不能只凭 `searchIndexReady()` 跳过（见 10.2.1）。

#### 10.2.1 必须先处理的原子性缺口

> **2026-12-26 后续：此缺口已修复（`5b900f2 fix: commit search index version after merge transaction`），见 §10.6；以下保留原始分析。**

- 当前 `rebuildSearchIndex` 在 `DiarySearchIndex.kt:60` 写 `settings.searchIndexVersion`，它在 `DiaryBackupMerger.merge` 的数据库事务内（`:38` 开始）、在 `setTransactionSuccessful`/`endTransaction` 之前（`:118-120`）。SharedPreferences 写不会随 SQLite 回滚。若事务在提交阶段失败（或进程在 prefs 写入后、提交前被杀），DB/FTS 的 rebuild 内容会回滚，但 disk prefs 里的 `search_index_version` 可能已经变成 4 → `searchIndexReady()` 为 true，而索引仍是旧内容。此后任何基于 ready 的跳过（包括本就存在的 `ensureSearchIndex` 早退）都会信任这个 false-ready。
- 只有“merge 前索引本就不 ready”时该缺口才致命：rollback 会退回一个旧索引而版本已升；merge 前索引本来 current 且有效时，rollback 退回的旧索引仍有效。但代码不能假定这一点。
- 独立（非 merge）rebuild 的失败方向是安全的：block chunks 各自事务提交、`RECOMPUTE`/FTS 循环未包在一个事务里，但 `searchIndexVersion` 最后才写；中途失败时版本保持旧 → 下次 `ensureSearchIndex` 可重建。例外是“版本已 current、只是 FTS 表缺失”触发的 repair：失败中途时版本仍 current，可能留下部分 FTS。
- **建议（下一轮实施前置）**：把版本写入从 merge 事务中移出——例如 `rebuildSearchIndex` 返回/暴露“已重建”信号，等 `endTransaction` 成功后再写 `settings.searchIndexVersion`；并考虑在重建开始前把 readiness 置为不可信（或对 FTS-missing repair 同样处理）。这些是本轮不改生产的方案内容。
- 现有测试无法注入“rebuild 后 commit 失败”的钩子，因此这个缺口只有代码路径证据，本轮不假装有 overlay 测试；B1 实施前应先补一个可注入的失败测试或采用上述顺序修复。

#### 10.2.2 为什么没有选择更激进的跳过

- 不能用 `importedDays + skippedDays` 或“有备份天就重建”做条件：D2 全 SKIP 恰恰是 88 天都存在；空备份则需要另一种分支。
- 不能只判断 `stats` 后就直接跳过：`searchIndexReady()` 的版本过期/FTS 缺失仍必须重建。
- 不建议在 skip 中顺便省略 `normalizeContent` 而只做“没增删就不重建”：`rebuildSearchIndex` 的 normalize/recompute 是索引格式契约的一部分；只有 `searchIndexVersion` 当前时才能假定它们已经完成。

### 10.3 现有测试覆盖与缺口

现有相关测试（都通过）：

- `DiarySearchIndexContractTest`：`searchIndexReady reads the persisted index version synchronously`（版本→ready）；`ensureSearchIndex rebuilds stale index fields and writes the index version`、`ensureSearchIndex does not rebuild while the index version is current`（`ensureSearchIndex` 的 stale/current 语义）；`rebuildSearchIndex rewrites block and diary fields...`；`merge path rebuilds the index...`（**overwrite** + version 0 时经 import 重建）；分页、取消、LIKE 降级。
- `DiaryBackupMergeContractTest`：`skip mode leaves existing diary rows untouched and imports only missing days`（**1 新增 + 1 跳过**的混合 SKIP，断言搜索）；`overwrite deletes old blocks...`（覆盖后旧内容搜不到/新内容可搜）；`merge keeps its transaction open...`（覆盖+version0→ready/current/search）；回滚/图片/事务边界等。
- `BackupServiceRobolectricTest`：`skip mode keeps existing day and overwrite replaces it`（跳过 1 天+覆盖；直接看 block.searchText，不做索引状态断言）；`imports the generated showcase package...`（**第二次 SKIP 仅断言 stats**：0 新增、skipped>=80）；`generated package days are searchable after import`（首次新增导入可搜）。
- 没有测试覆盖的：全 SKIP（0 新增/0 覆盖）后搜索结果/row 不变与 `searchIndexReady`/`searchIndexVersion`；全 SKIP 且索引已过期；空备份（0 天）；新增/覆盖导入要修复“未受影响的陈旧索引行”；上述原子性缺口。D2 全 SKIP 的旧日志也未保存 `搜索索引重建完成` 行，所以“重建占比”此前只有代码判断和 377ms 总量。

新增 `app/src/test/java/com/cov/justdiary/data/DiaryImportSearchIndexContractTest.kt`（6 个用例，Robolectric，全部通过；不改生产代码）：

| 新测试 | 固定下来的行为 |
|---|---|
| `all skipped import keeps existing search results and index state` | 2 天备份全 SKIP：stats（imported0/overwritten0/skipped2/blocks0/images0）；`search("全跳过检索词")` 结果（含 snippet/updatedUtc/ids）前后完全相等；`diary`/`edit_block` 行完全不变；`searchIndexReady=true`；`searchIndexVersion=4` |
| `all skipped import rebuilds a stale index so search works immediately` | 先破坏 `search_text` 并把 version 降到 3：ready=false；全 SKIP 后 ready=true、version=4、搜索命中 2 天（没有额外 ensure 调用） |
| `skip import adding one day rebuilds the whole index and is immediately searchable` | 1 跳过 + 1 新增：新增日立即可搜，且未被导入、被故意改坏的已有日被全量重建修复 |
| `overwrite import still rebuilds the whole index and is immediately searchable` | 覆盖 1 天：新内容可搜、旧内容消失；未受影响的另一日陈旧索引被全量重建修复 |
| `empty backup with a ready index changes nothing and keeps search intact` | 空备份（0 天）：stats 全 0；数据与搜索结果不变；ready/version 保持当前 |
| `empty backup with a stale index still rebuilds so search works` | 空备份 + version 3/字段坏：仍重建，ready=true、version=4、搜索恢复 |

全量 `./gradlew :app:testDebugUnitTest`：**87 suites / 749 tests，0 失败/0 跳过**（新增 6 个；基线 743）。

### 10.4 成功标准（下一轮 B1 实施验收）

**测量口径与复测命令**（沿用 §3.5.2 同一 UIAutomator / T0 / logcat 口径，不用 harness 的 `importMs`——基线里该列是 `-1`）：

- D2 fixture（3,088 天 / 3,642 block）在模拟器上；`/sdcard/Download/JustDiary_test.jdiary` 为同一备份包；把 `perf.jar` push 到 `/data/local/tmp/perf.jar`。
- 命令骨架：

  ```sh
  adb logcat -c
  adb logcat -v epoch JustDiary.backup:I JustDiary.db:I '*:S' > /tmp/jdperf/b1-import-skip.log &
  adb shell uiautomator runtest /data/local/tmp/perf.jar -c com.cov.perf.ImportPerfTest -e runs 3 -e mode skip
  grep -E '搜索索引重建完成|导入完成' /tmp/jdperf/b1-import-skip.log
  ```

  每次 run 的 **T0 = 点击 `Skip existing` 前的设备 epoch**，**END = logcat `JustDiary.backup: 导入完成` 的 epoch**（与基线 §3.5.2 完全一致；T0 包含按键注入延迟、END 是完成日志，不是对话框首帧）。首轮建议先用未改代码重采一次带完整 logcat 的 baseline（基线 D2 没保存 rebuild 行），再与改动后按 3 次中位比较。
- **基线**：D2 Skip 0 天导入 3 次 `T0→导入完成` = 349 / 396 / 377ms，**中位 377ms、P95 396ms**；`导入完成` 前应有 `搜索索引重建完成：...`。
- **耗时成功标准**：改动后同一 fixture、同一设备、同 3 次中位，**最低通过线 ≤ 283ms（−94ms，−25%）且 3 次都 < 377ms**；**目标 ≤ 200ms（−47%）**。若中位仍 ≥ 340ms（<10% 改善）或分布与基线重叠，则视为 B1 收益未被证实，不提交跳过条件。预期量级：省掉 3,642 block 的全库 normalize/flatten + 3,088 diary 重算 + 全量 FTS（本环境无 FTS）的 rebuild，估计约 150–250ms；准确拆分待下一轮分段计时/Perfetto。
- **跳过必须真的发生**：`index` 当前且全 SKIP 的 run 中，logcat **不得出现** `搜索索引重建完成`（或方法计数里 `DiarySearchIndex.rebuildSearchIndex` 为 0）；如果时间降了但 rebuild 日志仍在，不能算 B1 生效。

**必须保持的正确性断言**（任何一条失败就不提交/不宣称成功）：

1. 全 SKIP（无设置/凭证变化）后：`importedDays=0`、`overwrittenDays=0`、`skippedDays` 等于备份天数 / 覆盖天数为 0、`importedBlocks=0`、`importedImages=0`；`search()` 的 `SearchPageResult` 前后完全相等；`diary` 与 `edit_block` 行（id/时间戳/content_json/search_text）不变；`searchIndexReady()==true`、`searchIndexVersion==4`。
2. `searchIndexReady()==false`（版本过期 3 或字段陈旧）时全 SKIP / 空备份仍重建；之后 ready=true、version=4、无需额外 `ensureSearchIndex` 即可搜。
3. 有新增日或覆盖日时仍全量重建：新/覆盖内容立即可搜；覆盖后旧内容消失；**未受本次导入影响但索引字段被改坏的已有日也必须被修复**（证明“全量”而不仅是逐日 upsert）。
4. 空备份：stats 全 0、数据/搜索不变；索引过期时仍恢复。
5. FTS 分支（FTS5 可用设备）：`ftsSupported=true` 且 FTS 表缺失时必须重建；全 SKIP 正常跳过时 FTS 搜索与 LIKE 路径结果一致。当前 Robolectric 环境 `ftsSupported=false`，需要设备验证；不得因为跳过损坏 FTS。
6. 原子性：merge 事务失败/回滚后不得留下 `searchIndexReady()==true` 而索引未重建的 false-ready 状态（已于 `5b900f2` 修复并由失败注入测试覆盖，见 §10.6）。
7. 全量现有测试 + 新增 6 个 characterization 测试必须继续通过；全 SKIP 之外（新增、覆盖、空备份、未就绪、FTS）均不得回归。

### 10.5 证据与限制

- 新测试：`app/src/test/java/com/cov/justdiary/data/DiaryImportSearchIndexContractTest.kt`（6 cases；提交 `daf0ae6 test: characterize B1 import search index rebuild`）。
- 命令：`./gradlew :app:testDebugUnitTest --console=plain` → 87 suites / 749 tests / 0 failures / 0 skipped。
- 现有测试中可复用的基准值：§3.5.2 的 D2 Skip 377ms、§5.1 B1 行；本次没有重新运行 D2 导入或做新的耗时测量（因为未实施跳过；本轮不改生产代码）。
- 限制：FTS5 分支未测（Robolectric `ftsSupported=false`）；`rebuild` 在 377ms 中的精确占比未测；D2 旧日志缺 `搜索索引重建完成` 行，需下一轮按上面命令重采基线日志。原子性缺口已由 `5b900f2` 的失败注入测试覆盖（见 §10.6）。

### 10.6 原子性缺口修复（2026-12-26）

> 本轮只修复 §10.2.1 的原子性缺口；**未实施 B1 条件跳过**（全 SKIP 仍按原逻辑重建）。提交 `5b900f2 fix: commit search index version after merge transaction`。

**改动（最小拆分）：**

- `DiarySearchIndex`：把原 `rebuildSearchIndex(db)` 拆成两步（不变量：只有数据成功后才会调 mark）：
  - `internal fun rebuildSearchIndexData(db): Int`：保留原全部 rebuild 查询与写入（block `content_json` 归一化 + `search_text`、diary `summary/search_text`、FTS 清空/重建）；**不再写 `settings.searchIndexVersion`，也不打印完成日志**；返回片段数；
  - `internal fun markSearchIndexReady(blockCount)`：写 `settings.searchIndexVersion = SEARCH_INDEX_VERSION` 并打印原 `搜索索引重建完成` 日志；
  - `fun rebuildSearchIndex(db)` 保持原签名与可观察结果：`rebuildSearchIndexData(db)` 后立刻 `markSearchIndexReady(...)`。所以 `ensureSearchIndex`、`DiaryRepository.rebuildSearchIndex` 成功时仍最终 version=4、搜索立即可用；失败方向仍保持版本落后。
- `DiaryBackupMerger.merge`：事务内只调 `rebuildSearchIndexData(mainDb)`（记录 `rebuiltBlockCount`），不再在事务内写 version；等 `try/finally` 中的 `mainDb.endTransaction()` **正常返回** 后，才调用 `markSearchIndexReady(checkNotNull(rebuiltBlockCount))`。如果 rebuild 抛错、测试钩子抛错、`setTransactionSuccessful` 抛错或 `endTransaction` 提交抛错，控制流都走不到 mark，version 不前进、ready 不会变 true。
- `DiaryRepository`：只新增内部测试钩子 `internal var afterRebuildBeforeCommitForTest: (() -> Unit)?`，并传给 `merge` 的可选内部参数 `afterRebuildBeforeCommitForTest`；钩子只位于 `rebuildSearchIndexData` 之后、`setTransactionSuccessful` 之前。默认 null，生产路径无变化。未改公开方法签名、版本常量、schema、FTS 行为、rebuild 查询/合并逻辑，也未开始 B1 跳过。

**失败注入测试（先红后绿）：**

- 新测试（`DiaryBackupMergeContractTest.kt`）：
  - `merge marks the index ready only after the transaction commits`：在 version=3 时 merge 新日；`afterRebuildBeforeCommitForTest` 里读 `repository.searchIndexReady()`，断言 **false**（提交前不能 ready）；merge 正常结束后断言 true、version=4、新日可搜。
  - `a rollback after rebuilding the index does not advance its version and retry recovers`：同一钩子在 rebuild 之后抛 `IllegalStateException("injected failure after index rebuild")`，`endTransaction()` 回滚；断言钩子确实跑过、钩子内 ready=false、回滚后 `searchIndexReady()==false`、`searchIndexVersion` 仍为 3、新日未落库；清掉钩子重试一次，断言 merge 成功、ready=true、version=4、搜索命中 1。
- **实现前**（旧代码，只加 seam/test）用上述测试跑全量：751 个用例中恰好这 2 个失败，均报 `expected:<false> but was:<true>`（旧代码在 rebuild 末尾提前写了 version），证明注入命中了目标顺序；随后实施上述拆分，全量通过，证明修复有效。
- 现有 characterization 测试没有依赖“版本在 commit 前写入”的错误顺序，无需改预期；`DiaryImportSearchIndexContractTest` 6 个、`DiarySearchIndexContractTest` 等全部保持通过。

**验证：**

- `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain`：**BUILD SUCCESSFUL**；87 suites / **751 tests**，0 失败/0 错误/0 跳过（修复前 749 + 2 个失败注入测试）。
- 改动文件：`DiarySearchIndex.kt`、`DiaryBackupMerger.kt`、`DiaryRepository.kt`、`DiaryBackupMergeContractTest.kt`（提交 `5b900f2`）。未改任何公开方法签名/版本常量/schema/FTS 语义；未实施 B1 跳过。

> B1 条件跳过的实施与 D2 实测见 §11。

## 11. B1 实施结果：全 SKIP 且索引可用时跳过 rebuild（2026-12-26）

> 接 §10（准备）与 §10.6（原子性修复）。本轮只实施 B1 条件跳过；commit `0f9a672 perf: skip search index rebuild when import changes nothing`。未改其它优化、未扩大公开 API。

### 11.1 实现

- `DiarySearchIndex` 新增 internal 判定：
  `isIndexUsable(db) = searchIndexReady() && (!ftsSupported() || isFtsTablePresent(db))`。
  `ensureSearchIndex` 改为使用同一判定（原早退条件逐项等价：ready && (FTS 不可用 || FTS 表存在) 则直接返回；否则重建），未改公开签名/FTS 行为。
- `DiaryBackupMerger.merge` 在逐日循环结束、事务提交前计算：

  ```kotlin
  val hasDataChange = importedDays > 0 || overwrittenDays > 0
  val indexUsable = searchIndex.isIndexUsable(mainDb)
  if (!hasDataChange && indexUsable) {
      // 全 SKIP / 空备份且索引可用：不调 rebuildSearchIndexData、不写 version、不打印完成日志
  } else {
      rebuiltBlockCount = searchIndex.rebuildSearchIndexData(mainDb) // 仍在 merge 事务内
      afterRebuildBeforeCommitForTest?.invoke()
  }
  mainDb.setTransactionSuccessful()
  ```

  只有跳过条件不成立时才重建；跳过时不置 `rebuiltBlockCount`，`endTransaction()` 成功后也不会调用 `markSearchIndexReady`（无 version 写入/无 `搜索索引重建完成` 日志）。需要重建时沿用 `5b900f2` 的顺序：事务内 `rebuildSearchIndexData`，`endTransaction()` 正常返回后才 `markSearchIndexReady`。事务回滚/提交抛异常仍不会 mark。
- 未改 `stats`、逐日数据写入、`copyImage`、SKIP/OVERWRITE 语义、FTS 重建路径、版本常量或 schema；空备份走同一条件（`importedDays=overwrittenDays=0`）。测试继续用既有 internal `afterRebuildBeforeCommitForTest` 作为重建探针，**没有新增生产 seam 或 public API**。

### 11.2 测试

- 更新 [DiaryImportSearchIndexContractTest.kt](../app/src/test/java/com/cov/justdiary/data/DiaryImportSearchIndexContractTest.kt)（原 6 个 B1 characterization，按新行为更新预期）：
  - 全 SKIP + 索引可用：`afterRebuildBeforeCommitForTest` 设为 `fail(...)`，确认**没进 rebuild**；另断言无 `搜索索引重建完成` log、搜索结果/`diary`/`edit_block` 行/version/ready 不变；
  - 全 SKIP + 索引未就绪（version=3）：rebuild 探针计数=1、有完成 log、ready/version/搜索恢复；
  - 新增 1 天、覆盖 1 天：即使索引此前 current，仍 rebuild 计数=1 且有 log；未受影响的陈旧索引日被修复、新增/覆盖内容立即可搜、旧内容消失；
  - 空备份 + 索引可用：跳过 rebuild、无 log、stats 全 0/搜索不变；空备份 + 未就绪：rebuild 计数=1、恢复 ready/搜索；
  - 新测试 `index usability requires a current version and the FTS table when FTS is supported`：用 fake FTS 参数验证 `isIndexUsable` 在 FTS 支持但表缺失时为 false、版本过期时为 false。
- [DiaryBackupMergeContractTest.kt](../app/src/test/java/com/cov/justdiary/data/DiaryBackupMergeContractTest.kt) 新增 2 个边界测试：
  - `an imported day without blocks still triggers a rebuild when the index is usable`：`importedDays=1, importedBlocks=0` 仍算数据变更，必须 rebuild；
  - `overwriting a day with an empty backup day still triggers a rebuild when the index is usable`：`overwrittenDays=1, importedBlocks=0` 仍必须 rebuild。
- `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain`：**BUILD SUCCESSFUL**；87 suites / **754 tests**（751 + 3），0 失败/0 错误/0 跳过。原原子性失败注入测试、`DiarySearchIndexContractTest` 等全部保持通过。

### 11.3 D2 全 SKIP 实测（同一套 §10 命令/口径）

**条件**：同一 Pixel 10 Pro AVD（API 37、60Hz、SwiftShader）、debug APK 2.0.9(23)、D2 数据（测量前删除 E1 临时加的 `2015-06-20/21/22` 三天后恢复为基线的 **3,088 天 / 3,642 block**；测量后再次确认仍为 3,088 / 3,642）。备份包用 `/sdcard/Download/JustDiary_test.jdiary`（44,087B；manifest：88 天 / 143 block / 6 图、无 settings）。每次 `am force-stop` 应用与 DocumentsUI → Settings → 3 次上滑 → `Import backup` → 选 `JustDiary_test.jdiary` → 点击 `Skip existing`；**T0 = 点前设备 `date +%s%3N`**，**END = logcat `JustDiary.backup: 导入完成` epoch**（与 §3.5.2 相同）。每轮 logcat 在 T0 前清空。

| 指标 | 基线（§3.5.2，3 次） | B1 后（3 次） |
|---|---:|---:|
| 各次 T0→`导入完成` | 349 / 396 / 377ms | **41 / 46 / 41ms** |
| 中位 | **377ms** | **41ms** |
| P95 | 396ms | 46ms |
| 变化 | — | **−336ms（−89.1%）** |

- 三次结果均为 `+0 天 / ~88 跳过 / 0 覆盖 / 0 片段 / 0 图`（UI 对话框：`Added 0 days, skipped 88, overwritten 0 (0 blocks, 0 images).`）；stats/数据逐项保持。
- 三次 logcat **均只有 `导入完成` 行，没有 `搜索索引重建完成`**（`JustDiary.db` tag 无 rebuild 行）；测试里的 rebuild 探针也确认全 SKIP 路径没有调用 `rebuildSearchIndexData`。
- 验收：中位 41ms ≤283ms 且 ≤200ms 目标、3 次均 <377ms、rebuild 日志消失——**全部通过**。测量条件与 §3.5.2 相同（T0/END 口径、同 AVD/包/备份包/数据规模 3,088 天·3,642 block）；本轮未重测 D1 或 overwrite（沿用已有测试的搜索/重建断言）。
- 证据：每轮 T0/END/logcat/UI 在 `/tmp/jdperf/b1/run1.json`、`run2.json`、`run3.json` 及对应 `*_after_ui.xml`；测量脚本 `/tmp/jdperf/b1/run_b1_import.py`；DB/设置核对 `/tmp/jdperf/b1/db_after/`、`settings_after.xml`（`search_index_version=4`）。

**限制**：本环境与基线 `fts=false`，FTS 表缺失分支只有 `isIndexUsable` 单元测试（fake）覆盖、未在 FTS5 设备做端到端；41ms 是 T0→完成日志的模拟器数值（含 tap 注入延迟，不是屏幕首帧/真机值），不外推真机。未开始其它优化。

## 12. B6 第三批复测（2026-12-27，debug 2.0.10/24）

> 本节为 B 阶段最终验收的性能复测；未改业务代码 / 测试 / 资源 / reference，不做优化。旧 §1–§11 的测量日期、包版本与原始数字保持原样。完整复测条件、逐次值、判定与 B 阶段结论见 [b-stage-final-report.md](b-stage-final-report.md)；汇总 JSON（E1 逐轮 W1 / fromSpannable、B1、冷启动、morph、滚动）见 [b6-third-perf-evidence.json](b6-third-perf-evidence.json)。原始日志 / trace 在 `/tmp/jdperf/b6c/`（不入库）。

### 12.1 条件

- 同一 `Pixel_10_Pro` AVD：API 37 / arm64 / 1280×2856 / 480dpi / 60Hz / SwiftShader；启动参数沿用
  `-avd Pixel_10_Pro -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot-save`。
- 当前 APK：**debug 2.0.10 / versionCode 24**；历史 §3–§11 多为 **debug 2.0.9 / 23**（E1 post 的原测量 commit 为 `b7b4927`）。当前 APK 的 `:app:assembleDebug :app:testDebugUnitTest` 为 99/794，截图 27/27。
- 恢复 `/tmp/jdperf/app-state-snapshot/just_diary.db` 快照：**3,088 天 / 3,642 block**；E1 `2023-06-15` 编辑器文本 **56,424 字符 / 251 行**；备用包 `/sdcard/Download/JustDiary_test.jdiary` 44,087B（88 天 / 143 block / 6 图）。
- 动画比例 1.0；屏幕保持唤醒。宿主 load average 约 **4.6–8.8**（历史性能基线未记录当时 load，无法严格归一）。全部为 debug + 模拟器 + 软件 GPU，不代表 release / 真机。
- 复测时第一轮/最后状态为：1 次 warmup 不计数（冷启动）；E1 9 轮、B1 3 轮、冷启动 5 轮、morph 5 个完整循环、滚动 5 轮。

### 12.2 E1 单键输入：机制保持，绝对 W1 受当前宿主影响

**口径**与 §8/§9.4 相同：恢复 D2 → force-stop → deep link `justdiary://editor?dayKey=2023-06-15` → tap 读页区块进编辑器 → `am profile start --sampling 1000` → 0.5s 后 `input keyevent 29` → 2.5s → stop；**W1 = commitText 起点 → 第二次 `EditorScreenKt.hasChanges` 结束**。每次文本从 56,424 递增 1 字符（9 轮直到 56,433）。采样 trace 显示每轮 **`fromSpannable` 1 次**；当前代码只有 [EditorTextState.kt:87](../app/src/main/java/com/cov/justdiary/ui/diary/EditorTextState.kt#L87) 一处调用，`currentSelection` 已复用 `state.lines`。

| 组 | 3 次 / 9 次 W1 (ms) | 中位 | `fromSpannable` / 键 |
|---|---:|---:|---:|
| E1 修复前历史基线（2.0.9；§8） | 531.3 / 501.2 / 407.4 | **501.2** | **3** |
| E1 实施后历史值（2.0.9；§9.4） | 468.3 / 395.9 / 377.9 | **395.9** | **1** |
| **B6 复测（2.0.10/24，9 轮）** | 499.1 / 502.1 / 467.6 / 467.2 / 468.4 / 463.2 / 468.2 / 483.3 / 461.3 | **468.2**（461.3–502.1） | **1** |
| 诊断对照：同机重装 `b7b4927`（2.0.9/23）后测 3 轮 | 458.8 / 456.7 / 465.7 | **458.8** | **1** |

- **判定：未发现代码性能回归。** `fromSpannable` 3→1 的修复保持（9/9 轮采样均 1 次；代码仅 1 处）。W1 中位 468.2ms 未复现历史 post 的 395.9ms，但接近修复前 501.2ms；在相同当前宿主 / AVD / 数据 / 协议下重装 E1 实施后的旧提交 `b7b4927` 复测为 **458.8ms** 中位，当前值 +9.4ms（+2.0%），在噪声内；旧版对照的 `serializeContent` 49.9ms、当前 49.2ms。旧址的 395.9ms 在当前负载（4.6–8.8）下无法复现，不能归因于 B6/B 阶段改动。
- 限制：1ms sampling 的 W1 是上边界近似；没有 release / 真机 / Perfetto 归因。

### 12.3 B1 全 SKIP 导入：41ms 保持

沿用 `/tmp/jdperf/b1/run_b1_import.py` 与同一 backup / 口径（T0 点前设备 epoch → `JustDiary.backup: 导入完成` epoch）：

| 组 | 各次 (ms) | 中位 | P95 |
|---|---:|---:|---:|
| 历史基线（§3.5.2） | 349 / 396 / 377 | 377 | 396 |
| B1 实施后（§11.3） | 41 / 46 / 41 | 41 | 46 |
| **B6 复测** | **44 / 41 / 37** | **41** | **44** |

三次结果均为 `+0 天 / ~88 跳过 / 0 覆盖 / 0 片段 / 0 图`，每次 logcat 仅有 `导入完成` 行，**无 `搜索索引重建完成`**；B1 的跳过条件与事务顺序保持。

### 12.4 D2 冷启动：1150ms 中位（历史 1192ms）

force-stop → sleep 2s → `am start -W -n com.cov.justdiary/.app.MainActivity`；warmup 1 次丢弃，正式 5 次；`TotalTime` 与 logcat `Displayed` 逐次一致（1150 / 1255 / 1078 / 1164 / 1041ms → **中位 1150ms、最大 1255ms**，历史 1192 / 1272）。5 次均 COLD。**D0 空库冷启动本轮未复测**。

### 12.5 首页 morph：四方向持平或略好

`--ez morph-log true`，5 个完整循环；月态点今天 → 周态 → BACK → 月态；点 `2026` → 年态 → BACK → 月态。20/20 次 morph 均捕获。中位（括号内为历史 §3.2.1）：

| 方向 | 帧数 | fps | 触发→首帧 | 总墙钟 |
|---|---:|---:|---:|---:|
| 月→周 | 23（19） | 35.7（29.8） | 29ms（41） | 670ms（697） |
| 周→月 | 23（21） | 36.2（34.0） | 20ms（49） | 662ms（661） |
| 月→年 | 21（22） | 34.9（34.3） | 23ms（22） | 639ms（654） |
| 年→月 | 21（21） | 34.0（33.0） | 25ms（27） | 657ms（662） |

月→周首轮 28.5fps 较后续 34.1–36.3fps 低，也略低于历史中位 29.8fps；但后续 4 轮更高，中位 35.7fps 高于历史 29.8fps；所有方向无回归。仍为 debug + SwiftShader + `morph-log` 开销，不外推真机。

### 12.6 连续月历流滚动：56 帧 / janky 39.66% 中位

同 §3.2.2：Today / Back to today 复位 → 4s → gfxinfo reset → swipe 640 2000→640 900 250ms → 3s → gfxinfo，5 次。中位（历史中位）：

| 指标 | B6 复测（历史） |
|---|---:|
| 总帧 | **56**（55） |
| Janky | **39.66%**（44.44%） |
| p50 / p90 / p95 / p99 | **44 / 57 / 61 / 69ms**（46 / 61 / 69 / 69） |
| Slow UI / Slow draw / deadline missed | **15 / 20 / 21**（12 / 22 / 24） |
| Missed Vsync | 0（4 次）、**1（run1）**（历史 5 次均 0） |

帧数 / jank / 高百分位 / deadline 与历史持平略好；`Slow UI` 中位 +3（12→15）但历史 5 次波动 7–16，run1 1 次 missed vsync 其余 4 次 0——不构成回归；仍受 SwiftShader 影响。

### 12.7 证据与边界

- 原始复测文件：`/tmp/jdperf/b6c/`（`e1_r1..r9.trace`、`old_e1_r1..r3.trace`、`e1_*.json`、`coldstart/`、`morph/`、`scroll/`、`b1_retest.log`）；B1 逐轮 JSON 在 `/tmp/jdperf/b1/b6c_run{1,2,3}.json`。汇总数据已入库 [b6-third-perf-evidence.json](b6-third-perf-evidence.json)。
- 未做 Baseline Profile / Macrobenchmark / release 性能 / 真机 / Perfetto；E1 历史 395.9ms 为环境敏感值，不能直接与本次 468.2ms 做“代码回归”归因（有同机旧版对照 458.8ms 佐证）。**B6 第三批无代码改动；B 阶段就绪可进入 C**，见 [b-stage-final-report.md](b-stage-final-report.md) §8。
