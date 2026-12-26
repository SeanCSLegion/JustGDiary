# B 阶段最终报告：B6 第三批性能复测与 B 阶段验收

- 记录时间：2026-12-27（Asia/Shanghai）；开工 HEAD `59e4859 chore: update refactor state`，工作区干净（`git log -3` / `git status` 已核对）。
- 本轮范围：最终回归、性能复测、`HomeScreen` 组合期 `weekProgress.value` 问题确认、B 阶段收尾文档。**不改业务代码、不进入 C、不做设计改版**；没有进行任何性能优化。
- 原始复测数据与脚本在 `/tmp/jdperf/b6c/`（不入库）；汇总证据见 [b6-third-perf-evidence.json](b6-third-perf-evidence.json)。原有性能基线见 [performance-baseline.md](performance-baseline.md) §12；审计增补见 [design-system-audit.md](design-system-audit.md) §22。
- 结论：**B 阶段就绪，可进入 C**（理由与延后清单见 §7、§8）。B6 已勾选；B 阶段标为完成；C 保持未开始。

## 1. 最终回归门禁

测试在开工后的干净 HEAD `59e4859` 上执行（本轮只新增/更新 `.refactor` 文档与证据，没有改业务代码）：

| 门禁 | 命令 | 结果 |
|---|---|---|
| 单元测试 | `./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` | **BUILD SUCCESSFUL in 28s**（49 executed）；**99 suites / 794 tests / 0 failures / 0 errors / 0 skipped** |
| 截图 validate | `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` | **BUILD SUCCESSFUL in 15s**（32 executed）；**27 tests / 0 failures / 0 errors / 0 skipped**；27 张 reference 与已接受清单一致（18 张原有 + 9 张 B6 新增） |
| 文档检查 | `python3 tools/verify_docs.py` | PASS |
| 空白错误 | `git diff --check` | exit 0 |
| Warning | `grep -c '^w: '`（本次 rerun 日志） | **29 条**，与 B5 相同的既有 warning，无新增 |

- 99 suites / 794 tests、27 张截图与 B6 第二批收尾时一致；没有需要更新的 reference（`--rerun-tasks` 后 27 张全部 match）。
- **未发现回归**，无需按“发现失败即停止”的分支处理。

## 2. 性能复测条件

- 模拟器：`Pixel_10_Pro` AVD，API 37 / arm64 / 1280×2856 / 480dpi / **60Hz** / SwiftShader。启动参数与上轮一致：
  `emulator -avd Pixel_10_Pro -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot-save`。
- 当前 APK：本轮 `:app:assembleDebug` 产物，**debug 2.0.10 / versionCode 24**；原性能基线是 **debug 2.0.9 / 23**（两者共享同一 AVD、数据与测量装置；本轮所有项目当前值都是 2.0.10/24）。
- 数据：把 `/tmp/jdperf/app-state-snapshot/just_diary.db` + 设置快照恢复到当前安装（**3,088 天 / 3,642 block**；E1 目标 `2023-06-15` 的编辑器文本 **56,424 字符 / 251 行**）；B1 使用模拟器原 `/sdcard/Download/JustDiary_test.jdiary`（**44,087B / 88 天 / 143 block / 6 图**）。动画比例 1.0，屏幕保持唤醒。
- 宿主：`uptime` 显示 load average 约 **4.6–8.8**（复测期间）；历史记录没有保存当时 host load，无法严格归一。该噪声在 E1 的对照实验中被单独验证（§3.1）。
- E1 / B1 的测量脚本沿用 `/tmp/jdperf/` 旧装置；冷启动 / morph / 月历滚动的命令、等待时间与口径逐项按 [performance-baseline.md](performance-baseline.md) §3.1–3.2 复刻。E1 原始 trace 文件名、三组 JSON 与旧 `e1_post_*` 等均保留在 `/tmp/jdperf/b6c/`。

## 3. 性能复测结果与对比

### 3.1 E1：编辑器大文本单键输入

口径：恢复 D2 → force-stop → 点日期读页 → 点区块进编辑器 → `am profile start --sampling 1000` → 0.5s 后 `input keyevent 29` → 2.5s → stop；**W1 = `RemoteInputConnectionImpl.commitText` 起点 → 第二次 `EditorScreenKt.hasChanges` 结束**（与 §8/§9 相同）。每次开始时文本长度递进：`56,424 → 56,425 → … → 56,433`。采样 trace 显示每轮 `fromSpannable` 调用 **1 次**；当前代码中也只有 [EditorTextState.kt:87](../app/src/main/java/com/cov/justdiary/ui/diary/EditorTextState.kt#L87) 的这一处调用，[EditorTextArea.kt:258](../app/src/main/java/com/cov/justdiary/ui/diary/EditorTextArea.kt#L258) 已复用 `state.lines` 做选区换算。

| E1 | 3 次 W1 (ms) | 中位 | fromSpannable / 键 |
|---|---:|---:|---:|
| 历史基线（E1 修复前，2.0.9；§8） | 531.3 / 501.2 / 407.4 | **501.2ms** | **3** |
| 历史实施后（2.0.9；§9.4） | 468.3 / 395.9 / 377.9 | **395.9ms** | **1** |
| **B6 复测（当前 2.0.10/24，9 轮）** | 499.1 / 502.1 / 467.6 / 467.2 / 468.4 / 463.2 / 468.2 / 483.3 / 461.3 | **468.2ms**（range 461.3–502.1） | **1**（9/9 轮采样均为 1；代码亦仅 1 处） |
| 诊断对照：当前宿主下重装 E1 后旧提交 `b7b4927`（2.0.9/23），同 AVD / 数据 / 协议，3 轮 | 458.8 / 456.7 / 465.7 | **458.8ms** | **1** |

**判定：E1 优化机制仍然有效，未发现可归因于当前代码的显著回归。**

- `fromSpannable` 仍为 **每键 1 次**（3 → 1 保持不变），且动态 `currentSelection` 不再重新解码整篇；9 轮结果均一致。
- 绝对 W1 中位 **468.2ms** 没有复现历史 post 的 **395.9ms**（高约 18%）；但它接近历史修复前基线 501.2ms。为排除代码回归，本轮在独立的临时 worktree 构建 E1 实施后的旧提交 `b7b4927`（2.0.9/23），在**同一 AVD、同一数据、同一协议、同一时段**复测 3 轮，中位 **458.8ms**（456.7–465.7）；当前 2.0.10 为 468.2ms，差 **+9.4ms（+2.0%）**，落在采样/宿主噪声内。旧版对照的 `serializeContent` 中位约 49.9ms，当前约 49.2ms；旧版 post 的 395.9ms 在当前宿主负载下不再复现。
- 当前与旧版对照的 busy / idle 中位分别为 232.8 / 234.4ms 与 220.1 / 237.7ms；差异来自当前宿主环境（load 4.6–8.8 等），不是 B6/B 阶段新增代码。**本轮没有修改任何 E1 代码。**
- 限制：1ms sampling 的 W1 是上边界近似，不是精确 wall-clock；宿主 load 历史未记录；没有真机/Perfetto 方法级验证。

### 3.2 B1：全 SKIP 导入

沿用 `/tmp/jdperf/b1/run_b1_import.py`：force-stop → Settings → 3 次上滑 → Import backup → `JustDiary_test.jdiary` → `Skip existing`；**T0 = 点前设备 epoch，END = logcat `JustDiary.backup: 导入完成` epoch**。

| B1 全 SKIP | 3 次（ms） | 中位 | P95 |
|---|---:|---:|---:|
| 历史基线（§3.5.2，3 次） | 349 / 396 / 377 | **377ms** | 396ms |
| 历史实施后（§11.3，3 次） | 41 / 46 / 41 | **41ms** | 46ms |
| **B6 复测（3 次）** | **44 / 41 / 37** | **41ms** | **44ms** |

- 3 次 UI 结果均为：`Added 0 days, skipped 88, overwritten 0 (0 blocks, 0 images).`；每轮 logcat 只有 `JustDiary.backup: 导入完成：+0 天 / ~88 跳过 / 0 覆盖 / 0 片段 / 0 图`，**没有 `搜索索引重建完成` 行**。
- 中位 41ms 与上轮 post 完全一致（较历史基线 −336ms / −89.1%），B1 条件跳过路径保持，无回归。

### 3.3 冷启动（D2）

口径同 §3.1：force-stop → sleep 2s → `am start -W -n com.cov.justdiary/.app.MainActivity`；先 1 次 warmup 丢弃，正式 5 次；`TotalTime` 与 logcat `Displayed` 逐次一致。

| 冷启动 D2 | 5 次 TotalTime（ms） | 中位 | 最大/P95 |
|---|---:|---:|---:|
| 历史基线（§3.1） | 1159 / 1251 / 1178 / 1192 / 1272 | **1192ms** | 1272ms |
| **B6 复测** | **1150 / 1255 / 1078 / 1164 / 1041** | **1150ms** | **1255ms** |

- 5 次均 `LaunchState: COLD`；`Displayed` 分别为 `+1s150ms / +1s255ms / +1s78ms / +1s164ms / +1s41ms`，与 `TotalTime` 一致。中位较历史低 42ms（−3.5%），无回归。
- **未复测 D0 空库冷启动**（本轮聚焦 D2，未清空快照；D0 历史值 1131ms 保留作参考，不能写作本次实测）。

### 3.4 首页 morph（D2，5 个完整循环）

`am start -W ... --ez morph-log true`；每方向 5 次：月态点今天日期 → 周态、BACK → 月态、点 `2026` → 年态、BACK → 月态；从 `JustDiary.app` 的 `morph 结束` / `morph 关键点` 解析。20/20 次 morph 均捕获。

| 方向 | 帧数（基线→B6 中位） | fps（基线→B6 中位） | 触发→首帧（基线→B6 中位） | 总墙钟（基线→B6 中位） |
|---|---:|---:|---:|---:|
| 月→周 | 19 → **23** | 29.8 → **35.7** | 41 → **29ms** | 697 → **670ms** |
| 周→月 | 21 → **23** | 34.0 → **36.2** | 49 → **20ms** | 661 → **662ms** |
| 月→年 | 22 → **21** | 34.3 → **34.9** | 22 → **23ms** | 654 → **639ms** |
| 年→月 | 21 → **21** | 33.0 → **34.0** | 27 → **25ms** | 662 → **657ms** |

- 各方向 `最长帧` 中位仍为 49–66ms（与基线同量级）；月→周首轮 28.5fps 比后续低（后续 34.1–36.3fps），也略低于历史中位 29.8fps 约 1.3fps；但后续 4 轮均高于历史，中位 35.7fps 高于历史 29.8fps；整体无回归。
- 仍为 debug + SwiftShader + `morph-log` 自身开销，不能当 release/真机帧率；没有 FrameTimingMetric。

### 3.5 连续月历流滚动（D2，5 次）

口径同 §3.2.2：点 Today（滚动后为 `Back to today`）复位 → 4s → `dumpsys gfxinfo reset` → `input swipe 640 2000 640 900 250` → 3s → `dumpsys gfxinfo`。

| 指标 | 历史基线中位（5 次） | **B6 复测中位（5 次）** | B6 5 次原始值 |
|---|---:|---:|---|
| 总帧 | 55 | **56** | 56 / 51 / 56 / 58 / 58 |
| Janky | 44.44% | **39.66%** | 41.07 / 41.18 / 37.50 / 39.66 / 36.21 |
| p50 | 46ms | **44ms** | 48 / 44 / 42 / 44 / 42 |
| p90 | 61ms | **57ms** | 61 / 53 / 57 / 57 / 61 |
| p95 | 69ms | **61ms** | 69 / 61 / 65 / 61 / 61 |
| p99 | 69ms | **69ms** | 73 / 65 / 77 / 65 / 69 |
| Slow UI thread | 12 | **15** | 20 / 13 / 15 / 15 / 11 |
| Slow issue draw commands | 22 | **20** | 23 / 20 / 20 / 22 / 20 |
| Deadline missed | 24 | **21** | 23 / 21 / 21 / 23 / 21 |
| Missed Vsync | 0（5 次均） | **0（4 次）/ 1（run1）** | 1 / 0 / 0 / 0 / 0 |

- 帧数 / janky / p50–p95 / deadline missed 与历史持平或略好；`Slow UI` 中位由 12→15（范围 11–20），但基线本身也有 7–16 的波动。run1 有 1 次 missed vsync，其余 4 次为 0；不构成回归信号。
- 仍受 SwiftShader 主导（Slow draw 20 vs Slow UI 15 量级），不能外推真机。

### 3.6 复测结论

| 项目 | 结果 | 判定 |
|---|---|---|
| 单元 / 截图 / 文档门禁 | 99/794、27/27、verify_docs PASS、diff-check 0、29 warnings | 通过 |
| E1 W1 / fromSpannable | 9 轮中位 468.2ms；fromSpannable 1/键；同机旧代码对照 458.8ms（+2.0%） | 机制保持；历史 395.9 未在当前宿主复现，**无显著回归** |
| B1 全 SKIP | 44 / 41 / 37ms，中位 41ms；88 跳过、0 新增/覆盖/片段/图；无 rebuild 日志 | 保持，与历史 post 41ms 相同 |
| D2 冷启动 | 中位 1150ms（历史 1192ms） | 持平略好 |
| morph 四方向 | 中位 35.7 / 36.2 / 34.9 / 34.0 fps（历史 29.8 / 34.0 / 34.3 / 33.0） | 持平或略好 |
| 月历滚动 | 中位 56 帧 / 39.66% jank / p95 61ms（历史 55 / 44.44% / 69ms） | 持平略好；run1 有 1 missed vsync |

**没有发现需要停止的显著性能回归。** 原 E1 的“395.9ms”与“fromSpannable 3→1”中，后者（机制）被本轮确认保持；前者在当前宿主/模拟器负载下无法原样复现，但同机旧代码对照与当前值相近，因此记录为环境敏感的绝对数字差异，不判定为 B 阶段回归。原始对照数据见 [b6-third-perf-evidence.json](b6-third-perf-evidence.json) 的 `e1` 段。

## 4. HomeScreen 组合期读取 `weekProgress.value`：确认仍在

代码检查确认：**问题仍在**，本轮未修改。审计 §3.2 当时记的 `HomeScreen.kt:891,926,1069` 在 B6 第二批行号变化后，当前对应：

| 当前行 | 读取 | 用途 |
|---|---|---|
| [HomeScreen.kt:850](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L850) | `weekProgress.value` | `showMonthFlow(...)` 判断月流是否可见 |
| [HomeScreen.kt:885](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L885) | `weekProgress.value` | `showWeekLayer(...)` 判断真实周层是否挂上 |
| [HomeScreen.kt:1028](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L1028) | `weekProgress.value` | `topBarMode(...)` 判断顶栏文案占主导的形态 |

- `weekProgress` 是 `Animatable<Float>`（:161）；在 `HomeScreen` 主作用域直接读 `.value` 会注册 snapshot 读取。**周 morph 的每一动画帧**（约 18–23 帧）都会使整个 `HomeScreen` 作用域失效并重组，包含当日面板、图片、顶栏等子层；该文件自己的注释（:183–187）也明确写着“不要在组合期读进度”。
- 已经存在规避模式：`weekProgressReader` 在 :597 创建（`{ weekProgress.value }`），:966 传给 `HomeMorphLayers`；`yearProgress` 在 morph 层也使用读取器。**但三个交班/顶栏判断仍直接读 `.value`，没有走 `derivedStateOf` 或 lambda。**
- **本轮仅确认、未修**；没有做重组计数或生产代码改动。建议交给 C 阶段：
  1. 把三个“只在阈值变化”的派生值改为 `derivedStateOf { ... }`（或把 `() -> Float` / `State<Float>` 传给相关层，在绘制/布局延迟读取），使快照订阅边界只在 `showMonthFlow` / `showWeekLayer` / `topBarMode` 实际变化时触发；不要给 `Animatable` 加普通 `remember`（对象本身稳定，不解决 `.value` 读取）。
  2. 测试：在 HomeScreen 作用域临时放一个重组计数器（或 Compose Layout Inspector / recomposition highlight），录 5 个完整月↔周循环，对比修改前后每循环的 HomeScreen 重组次数；并同时跑 `morph-log` 帧数 / fps 与 Perfetto，确认“重组减少”不以动画交班掉帧为代价。
  3. 特别回归 `showMonthFlow` / `showWeekLayer` 端点那一帧的严格互补，以及顶栏 `topBarMode` 过 0.5 切换时的不闪烁。

## 5. B1–B6 完成情况

| 子项 | 状态 | 最终结果 / 证据 |
|---|---|---|
| B1 设计系统审计 | 已完成（2026-12-26） | [design-system-audit.md](design-system-audit.md) 与后续 §13–§22；30 项建议 / token / M3 升级评估；只读审计。 |
| B2 视觉与行为验证基线 | 静态基线完成；**CI 接入暂缓** | Compose screenshot 测试落地并扩展；B2 试点 2 → 12 张，B3 加 6 张，B6 加 9 张，**最终 27 张**；覆盖 light/dark、fontScale=2.0、高对比。 |
| B3 Material3 升级 | 已完成 | material3 **1.4.0 → 1.5.0**（BOM / Compose 版本未变）；6 张升级预览 + 18 张 reference 通过；差异已人工接受。 |
| B4 主题 token | 已完成（两批） | token 基础层 + 共享组件 / Settings / Search 等值采用；普通截图零视觉变化。 |
| B5 动效与共享组件 | 已完成（两批） | D2 共享组件归位；统一 `rememberReduceMotion()`、motion token、bottom sheet API；D1、D3–D8 延后。 |
| B6 无障碍与性能测量 | **已完成，已勾选** | 第一批（§20）触控 / 读屏语义；第二批（§21）大字号 / 高对比；第三批（本报告 / §22）性能复测与最终验收。 |

- 最终门禁：**99 suites / 794 tests**（`+2 suites / +4 tests` 自 B6 第二批；比 B2 起点 88 / 762 共 +11 suites / +32 tests）；**27 张 screenshot reference**；**29 条既有 warning**；`verify_docs` PASS、`git diff --check` exit 0。
- B6 第一、二批的 4 张（B6-1）与 9 张（B6-2）截图改动/新增均有 before/after 审查；B6 第三批没有再改 reference。

## 6. B6 第三批的边界

- 本轮**没有修改业务代码、测试、资源或 reference**；性能复测只读使用 `/tmp` 装置与 adb。
- 未新增 Baseline Profile / Macrobenchmark / 性能 CI；未做 release 性能、真机、Perfetto 归因或性能优化。
- 唯一的仓库写入是本报告、[performance-baseline.md](performance-baseline.md) §12、[design-system-audit.md](design-system-audit.md) §22、[ROADMAP-3.0.md](ROADMAP-3.0.md)、[STATE.md](STATE.md) 与 [b6-third-perf-evidence.json](b6-third-perf-evidence.json)。

## 7. 仍未做 / 延后 / 长期 pending

### 7.1 明确延后到 C 阶段

- **D1、D3–D8**（按 B5 的既定结论延后，不在 B 阶段强行合并）：D1 卡片外壳统一（`DiaryCard` / `FootprintCardSlot` / `DayBlockCard` / `LocationCard`）；D3 对话框外壳 / 结果提示；D4 空态；D5 图标按钮语义模板；D6 筛选 chip 行 / 条件 pill；D7 Snackbar 宿主 / 提示通道；D8 星期 / 月份文案格式化。D9 / D10 仍不建议合并。
- **CalendarDayGrid 大字号日号 / 固定行高**：未改；日号走半速 `calendarSp`，行高由 `flowCellHeightFor` 重算，但完整月格 / morph / 分栏下的矩阵验证需要 C 阶段处理，不能靠局部常量硬改。
- **1.0× Footprint Overview 五列既有裁切**：真实大数值如 `86,420` 在 360dp 的普通字号五列布局里本来就会被硬裁成 `86,42(`；不是 B6 引入。大字号路径已改两列、`86,420` 完整；高对比预览用 `8,420` 避免引入无关裁切。普通字号布局不在本批改版范围，留 C 评估正常字体下的自动字号 / 列宽策略。
- **`CalendarWeekdayHeader` 固定 26/30dp 常量**、M3 自带 Dialog / Snackbar 的大字号 & 高对比逐项覆盖、`FormatButton` 40→48dp、月历日格 44dp、单图卡 40dp、`AnchoredMenu` 焦点约束、长按多选 / 图片缩放读屏动作、年历 Canvas 标题 / 生肖 / 星期栏独立语义：B6 第一/二批已记录为延后，继续留待 C / 真机抽检。
- **HomeScreen 组合期 `weekProgress.value`**：本轮确认仍在，按用户要求**不修**，建议交给 C 阶段按 §4 的测量/改法处理。
- B2 的 **screenshot CI 接入**仍暂缓（静态基线本身已完成）。

### 7.2 性能 / 验证能力缺口（本轮仍不做）

- **Baseline Profile / Macrobenchmark 未做**：仓库没有 `baseline-prof.txt` 源文件、没有 `:benchmark` 模块、没有 Macrobenchmark 依赖或 CI 性能任务；当前所有数字都是 **debug APK + 无窗口 Pixel 10 Pro AVD + SwiftShader** 的静态/帧日志测量，不代表 release 或真机，不能当性能承诺。
- **真机验证保持 pending，且按长期约定不阻塞**：TalkBack 朗读 / 焦点顺序、高对比真实观感与对比度数值、系统大字号、dynamic color、reduce motion、真实 GPU / 触控 / 动画帧率等尚未收到用户真机反馈；在用户明确报告通过前不写成已通过。
- **D0 空库冷启动本轮未复测**（保留历史 1131ms 参考；不当作本次结果）。
- E1 的 1ms sampling 是上边界近似；历史 395.9ms 在当前宿主无法复现，已由旧版代码对照澄清为环境敏感，但没有重新做方法级 trace / Perfetto 归因；没有在真机或 release 上复测。
- 未测量 recomposition 次数（§4 仅代码确认）；没有 `FrameTimingMetric` / jank 分类，morph 只有 debug `morph-log`。

## 8. B 阶段是否就绪可进入 C

**是——B 阶段就绪，可进入 C。**

依据：

1. B1–B6 全部完成，B6 已勾选、B 阶段整体标为完成；C 保持未开始。
2. 最终门禁全绿：99 suites / 794 tests、27/27 screenshot、0 failures / 0 errors / 0 skipped、29 条既有 warning、`verify_docs` PASS、`git diff --check` 0。
3. B6 第三批复测未发现显著性能回归：B1 中位 41ms 完全保持；冷启动、首页 morph 四方向、月历滚动持平或略好；E1 `fromSpannable` 保持 1 次/键，绝对 W1 与同机旧代码对照相差 +2.0%（无代码回归证据）。
4. 未完成项都有明确归属：D1/D3–D8、CalendarDayGrid 大字号、1.0× Footprint 五列、weekProgress 组合期读取等进入 C；Baseline Profile / Macrobenchmark 未做、真机验证 pending（长期约定，不阻塞）。

**C 阶段建议优先项**：先把 §4 的 `weekProgress.value` 重组测量与派生状态改法列为 C 的首页性能项；D1、D3–D8 按设计实施任务评估；并补 Baseline Profile / Macrobenchmark 与真机抽检。上述都不是 B 阶段的未完成阻塞项。

## 9. 提交

- 本报告、[performance-baseline.md](performance-baseline.md) §12、[design-system-audit.md](design-system-audit.md) §22、[ROADMAP-3.0.md](ROADMAP-3.0.md) 与 [b6-third-perf-evidence.json](b6-third-perf-evidence.json) 随 `docs: record B6 performance validation and close design foundation` 提交。
- 随后单独提交 `chore: update refactor state`（[STATE.md](STATE.md)）。
