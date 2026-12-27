# C7：全量验收与 3.0 设计阶段收尾

- 记录时间：2026-12-27（Asia/Shanghai）
- 开工确认：`git log -3` 为 `bb89c5e chore: update refactor state`（HEAD）、`3aa1d26 fix(ui): reserve month viewport band for quick write fab`、`7aa3874 feat(navigation): open quick write directly in edit mode`；`git status` 干净，`main...origin/main [ahead 48]`。开工/收尾均为 **HEAD `bb89c5e`、工作区干净**。
- 范围：**只做 C7 验收与收尾**。不改业务代码、资源、依赖、截图 reference；不改版本号（仍 2.0.10 / 24）；不打包、不上传、不发布；**C8 发布未开始**。新增文件仅 [c7-final-validation.md](c7-final-validation.md)、[c7-final-validation-evidence.json](c7-final-validation-evidence.json)，并更新 c-design、ROADMAP、STATE。
- 结论：**C7 通过；C1–C7 的 C 阶段（3.0 设计实施）完成；C8 发布未开始。** 全量门禁 108 suites / 832 tests、52/52 screenshot、29 warning、`verify_docs`、`git diff --check` 全部通过；E1 / B1 / morph /（reboot 后）月历滚动均过门槛；C4 重组收益保持（4 次/循环）；C6.6 FAB 状态矩阵/路由/无障碍回归通过。滚动 pre-reboot 有一小组边缘值（45.45% vs 历史 44.44%），已按用户指示做同 session C6.5 对照（更差 48.15%）与 reboot 后复测（41.07%，全轮过），判定为长时间运行 AVD 的环境漂移、不是 C6.6 代码回归——全部原始数字保留在 §3.6 与证据 JSON，未隐藏。

## 1. 最终门禁

| 项目 | 命令 / 检查 | 结果 |
|---|---|---|
| 单测 | `./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` | **BUILD SUCCESSFUL in 31s；108 suites / 832 tests / 0 failures / 0 errors / 0 skipped** |
| 截图 | `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` | **BUILD SUCCESSFUL in 22s；9 suites / 52 tests / 0 failures / 0 errors / 0 skipped（52/52）** |
| 文档 | `python3 tools/verify_docs.py` | **PASS** |
| 空白 | `git diff --check` | **exit 0** |
| warning | `grep -c '^w: '` | **29**，与 C6.6 最终日志的 29 条 warning 集合逐条相同（无新增、无消失） |
| 变更面 | `git status` / reference 检查 | 只有文档 + 证据 JSON + STATE；**未改代码/资源/依赖/reference**；未运行 update |

证据：`/tmp/jdperf/c7/c7-unit-final.log`、`/tmp/jdperf/c7/c7-screenshot-final.log`；汇总入 [c7-final-validation-evidence.json](c7-final-validation-evidence.json)。`c6_6_static_and_accessibility` 中记录 C6.6 针对性结果（全过）。

## 2. 性能复测：B6 同一协议

**环境**：Pixel 10 Pro AVD（API 37 / arm64 / 1280×2856 / 480dpi / 60Hz / SwiftShader；`-avd Pixel_10_Pro -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot-save`）；**debug 2.0.10 / versionCode 24**；D2 **3,088 diaries / 3,642 edit_block**；E1 编辑文本 56,424 字符；备份 `JustDiary_test.jdiary` 44,087B（88 days / 143 blocks / 6 images）；`window_animation_scale=transition_animation_scale=animator_duration_scale=1`；screen timeout 2,147,483,647；host Apple M4 / macOS 27.3.1。
**Host load**：本轮 2.80–6.15（B6 观察 4.6–8.8）；分阶段时间线见 JSON。E1 期间 2.80–2.85；morph primary 4.38；scroll 3.76–5.35；cold start 4.3–6.15。
**注意**：scroll 调查期间于 10:26 做过一次 `adb reboot`（同一 AVD 与 userdata，同一 D2；重启后仍为 3088/3642），因此 §3.6 同时记录 pre-reboot 与 post-reboot 两段环境；E1/B1/cold start/morph 的数值与 host load 均逐项记录。

### 2.1 E1：9 轮单键 W1（debug，1ms sampling）

- 协议：B6 同序：恢复/确认 D2 → deep link `justdiary://editor?dayKey=2023-06-15` → 点 640 1200 进编辑；等 0.5s → `am profile start --sampling 1000` → 等 0.5s → `input keyevent 29` → 等 2.5s → profile stop；每次输入前长度 56,424→…→56,433（+1 字符/轮）。9/9 轮完整 trace。
- **结果**：W1（commitText start → 第二次 hasChanges end）**中位 394.1 ms**，范围 366.3–482.2 ms；**fromSpannable = 1 次/键（9/9）**；`onUserText` 中位 18.3ms、`hasChanges` 4.0ms（n=2）、`serializeContent` 25.4ms、`save` 5.0ms、`linesToParts` 5.5ms。
- 门槛：B6 中位 468.2ms ×1.10 = **515.0ms** → **394.1 ≤ 515.0，通过（−15.8%）**；全部 9 轮最大值 482.2 也在门槛下。`fromSpannable` 1/键保持。
- 未跑同 session 旧版对照（本轮 W1 已低于门槛 120.9ms，且 fromSpannable 不变；B6 已有旧版 458.8ms 对照）。E1 结束后已清掉编辑草稿（`files/drafts` 无残留；DB 仍 3088/3642）。

### 2.2 B1：3 轮全 SKIP 导入

- 协议：复用 B6 `/tmp/jdperf/b1/run_b1_import.py` 逻辑：force-stop app + DocumentsUI → `--ez open_settings true` → 滚动到 Import backup → 选 `JustDiary_test.jdiary` → Skip existing → 从 click 前 device `date +%s%3N` 到 `JustDiary.backup 导入完成` log。3 轮。
- **结果**：**49 / 40 / 46 ms，中位 46ms**（B6 41ms，历史 rebuild 377ms；均为个位/十位毫秒量级，**无 rebuild 日志**）。3/3：`导入完成：+0 天 / ~88 跳过 / 0 覆盖 / 0 片段 / 0 图`；对话框：`Import complete`、`Added 0 days, skipped 88, overwritten 0 (0 blocks, 0 images).`；均 **0 新增 / ~88 跳过**，无 rebuild 行。
- 结论：全 SKIP 路径保持，**通过**。中位较 B6 +5ms（+12.2%）属于个位数毫秒波动，远低于历史 rebuild 377ms，不构成回归；无硬门槛。

### 2.3 D2 冷启动（5 次中位；warmup 丢弃）

`am force-stop → sleep 2s → am start -W MainActivity`；1 次 warmup 丢弃，5 次正式；`TotalTime` 与 logcat `Displayed` 100% 一致；全部 `LaunchState: COLD`。

| 组 | 5 次 TotalTime (ms) | 中位 |
|---|---|---:|
| pre-reboot 主测 | 1134, 1284, 1258, 1097, 1222 | **1222** |
| pre-reboot 复核 | 1135, 1214, 1262, 1168, 1250 | **1214** |
| post-reboot | 1108, 1253, 1122, 1262, 1228 | **1228** |

- **B6 中位 1150ms，历史 1192ms**；C7 三组 15 次中位 **1222ms**，post-reboot **1228ms**（vs B6 **+6.8%**，vs 历史 **+3.0%**）。无硬门槛；记录为轻微上漂（在单次 1097–1284ms 的波动内，中位略高于 B6）。未发现可归因于 C6.6 的冷启动回归信号（D2 数据一致、冷启动无 QuickWrite 交互）；作为非阻塞观察保留。

### 2.4 Home morph：四方向各 5 次

`am start --ez morph-log true`；5 个完整循环：点今日日期（月→周）→ BACK（周→月）→ 点 `2026`（月→年）→ BACK（年→月）；每步后等 2.8s；解析 `morph 结束` / `morph 关键点`。primary 20/20 捕获，另做一次同 build 同 session 复核 20/20。

| 方向 | B6 中位 fps | B6−10% 门槛 | **C7 primary 中位 fps** | C7 复核中位 fps | 判定 |
|---|---:|---:|---:|---:|---|
| 月→周 | 35.7 | **32.13** | **32.6** | 33.9 | 通过 |
| 周→月 | 36.2 | **32.58** | **34.3** | 34.0 | 通过 |
| 月→年 | 34.9 | **31.41** | **33.6** | 34.4 | 通过 |
| 年→月 | 34.0 | **30.60** | **32.8** | 32.3 | 通过 |

- primary 中位：帧数 21/21/21/20；最长帧 66/49/66/50ms；总墙钟 679/636/654/652ms；触发→首帧 22/21/28/23ms。C4 after 中位为 33.9/35.0/35.0/33.8；本轮 primary 略低（尤其月→周 32.6，距门槛 0.47fps），但仍在门槛上，且同 build 复核 33.9 恢复。host load 4.38→4.65。**全部通过**；无显著回归信号。

### 2.5 月历滚动：5 次（janky / p95 / 帧数）

协议：点右上 Today/所在日期胶囊（goToday）→ sleep 4s → `dumpsys gfxinfo … reset` → `input swipe 640 2000 640 900 250` → sleep 3s → `dumpsys gfxinfo` 解析。历史门槛：**janky ≤44.44%、p95 ≤69ms、帧数 ≥50**（历史基线 55 帧 / 44.44% / p95 69ms；B6 中位 56 / 39.66% / p95 61ms）。

| 组（各 5 次） | 帧数中位 | janky 中位 | p95 中位 | 对门槛的观察 |
|---|---:|---:|---:|---|
| pre-reboot 主测 | 55 | **45.45%** | 69 | janky 超 1.01pp；p95 过；framed 过（54–55） |
| pre-reboot 复核 | 55 | **45.45%** | 69 | 同上；一轮帧 48、janky 53.85%（含 p95 73） |
| **同 session C6.5 旧版对照** | 54 | **48.15%** | 69 | 更差；一轮 47 帧 / p95 89 / 133 p99；2 轮 missed vsync |
| post-reboot 组 A | 56 | 42.86% | 65 | 中位全过；有一轮 49 帧（<50） |
| **post-reboot 组 B（门禁集）** | **56** | **41.07%** | **65** | **全部 5 轮均过：帧 54–57、janky 40.35–44.44%、p95 65ms** |

- **判定**：长时间运行 AVD 上当前 build 两组中位 45.45% 略超历史 44.44%（+1.01pp），但同 session C6.5 旧版对照更差（48.15%，且帧 47 / p95 89），host load 3.51–5.35 也不高；说明是 pre-reboot 的 AVD 累积状态，不是 C6.6 引入的回归。`adb reboot`（同一 AVD/userdata，D2 不变）后当前 build 两组转好，组 B **5/5 全过且中位 41.07% / p95 65ms / 56 帧**，门禁以此 clean post-reboot 组判定通过。组 A 的单轮 49 帧、pre-reboot 数字、旧版对照全部保留在 JSON，未挑选隐藏。
- 其他 post-reboot 组 B 中位：p50 46 / p90 61 / p99 73；slow UI 17 / slow draw 22 / deadline 23；missed vsync 0（5/5）。仍为 debug + SwiftShader 条件，不外推真机。

## 3. C4 重组回归：保持 4 次/循环

复用 [c4-home-recomposition-evidence.json](c4-home-recomposition-evidence.json)（C4 baseline 43 → after 4；−90.70%），并按 C4 方法在 C7 做一次**临时** HomeScreen 内容作用域 `SideEffect` 计数（不进提交）：morph 开始清零、结束记录，`--ez morph-log true`，5 个完整循环（月→周→月→年→月），每步 2.8s。

| 指标 | C4 after（参考） | **C7 临时计数** |
|---|---:|---:|
| 月→周 | 2 / 2 / 2 / 2 / 2 | **2 / 2 / 2 / 2 / 2** |
| 周→月 | 2 / 2 / 2 / 2 / 2 | **2 / 2 / 2 / 2 / 2** |
| 月→年、年→月 | 0 / 0 | **0 / 0**（各 5 轮） |
| 每循环内容重组合计 | 4 / 4 / 4 / 4 / 4（中位 4，最大 4） | **4 / 4 / 4 / 4 / 4（中位 4，最大 4）** |

- 结构确认：`HomeScreen` 的三处 `derivedStateOf`（`showMonthFlow` / `showWeekLayer` / `topBarMode`，读 `weekProgress.value`）仍在，C6.6 新增的 `quickWriteVisible` / FAB 实测高度 / 月流视口 band 都没有在组合期读 `weekProgress.value`，也不随 morph 帧改变。C6.6 没有让 HomeScreen 重组退化（与 C4 after 相同，且不随帧数增长）。
- 临时计数仅存在于本地测量构建（`C7-TEMP` / `C7REC`）；测后已删除并重建/安装干净 APK；`git grep 'C7REC\|C7-TEMP\|c7Recomposition'` 为空，工作区干净。原始日志在 `/tmp/jdperf/c7/recomp_morph/`；临时 instrumented 的 morph fps 不用于 §2.4 门槛。

## 4. C6.6 静态矩阵、路由、无障碍回归

- 全量测试通过中，C6.6 直接相关：`HomeQuickWriteFabTest` **7**、`DiaryReadScreenTest` **18**（含 +5 FAB 用例）、`DiaryQuickWriteFabTest` **1**、`RootQuickWriteNavigationTest` **1**、`QuickWriteFabTest` **1**，均 **0 failure/0 error/0 skip**。
- **状态矩阵**保持：首页月/周/宽屏月份分栏 + 选中今天 + 非 morph 显示；年态、历史/未来只读、morph 隐藏；日记阅读仅在 `isRead && canEditToday && !selectMode && !showSearch && 无 IME` 显示；编辑态不渲染 FAB。`QuickWriteFabTest` 语义断言通过：≥48dp、label 仅一次、装饰图标无 ContentDescription 重复。
- **路由**：`RootQuickWriteNavigationTest` 真 UI 通过：首页 FAB → 直接编辑（不先阅读）；返回 → 阅读；关闭 → 首页；普通 deep link 同一天 → **阅读**（不是编辑）；one-shot 不残留。`DiaryQuickWriteFabTest`：阅读 FAB → 既有 `enterWrite` 编辑器，编辑态无 FAB。`RootScreen` 现有 `onOpenDay` / 深链 / 搜索 / 底部 CTA 仍走 `openDayForReading`。
- **无障碍**：编译 warning 集合与 C6.6 最终基线 **逐条相同（29 条，无新增）**；C6.6 未新增 a11y warning 或相关 lint 报告；`QuickWriteFabTest` 的空 ContentDescription / 单 label 断言通过。C6.6 的 `quickWriteFabEnabled` 在日记页覆盖时避免首页 FAB 在 Semantics 中重复暴露。

## 5. 52 张截图清单摘要

- **52 张 PNG / 9 个 reference 目录 / 9 个 preview 源文件**；validate **52/52（9 suites）**；C7 **未**运行 update，reference 与 `bb89c5e` 完全一致。
- 分布：`B2ExpandedPreviewsKt` 21、`C2SettingsPreviewsKt` 4、`C3SearchPreviewsKt` 3、`C4HomePreviewsKt` 6、`C65SettingsPreviewsKt` 2、`C66QuickWritePreviewsKt` 1、`C6DiaryPreviewsKt` 7、`DesignSystemSmokePreviewKt` 2、`Material3UpgradePreviewsKt` 6。
- 与 C6.6 的关系（已在前一轮记录）：C6.6 完成 51 → 52：**11 张更新**（`home_month_light/dark/font_scale_2/high_contrast/reduce_motion`、`home_split_wide`、`diary_read_light/dark/font_scale_2/high_contrast/wide`）+ **1 张新增** `home_week_light` + 40 张旧图逐字节不变；before/after/diff 与哈希见 [c6-6-quick-write-fab-diff/](c6-6-quick-write-fab-diff/) 与 [c6-6-quick-write-fab-report.md](c6-6-quick-write-fab-report.md)。C7 无新增视觉变化。
- 52 张 reference 的排序 manifest SHA-256：`7066161a08ed12c113e65122ea4f593f4c828e1d9915baff2a3bd3e2d5232f80`（hash 行格式见证据 JSON 的 `screenshots`）。

## 6. 剩余延期 / 非阻塞项（C7 不改）

1. **C8 发布：未开始**。本轮不改版本号（仍 2.0.10 / 24）、不打包、不上传、不发布。
2. **Baseline Profile / Macrobenchmark 未做**：无 `baseline-prof.txt`、无 `:benchmark` 模块/依赖/CI；本报告所有数字是 **debug APK + 无窗口 Pixel 10 Pro AVD + SwiftShader**，不代表 release 或真机，不能作为性能承诺。
3. **真机验证保持 pending（长期约定，不阻塞）**：TalkBack / 焦点顺序、真实高对比观感、系统大字号、dynamic color、reduce motion、真实 GPU/触控/动画帧率等尚无用户真机反馈，不写成已通过。
4. **B2 screenshot CI 接入**仍暂缓（静态基线 52 张已完成）。
5. **D1 / D3–D8 仍按既定决定不合并**（D9 / D10 不合并）：卡片外壳、对话框外壳、空态、图标按钮语义模板、筛选行、Snackbar 宿主、星期/月份格式化。CalendarDayGrid 大字号、CalendarWeekdayHeader 固定高、FormatButton 40dp、月历日格 44dp、单图卡 40dp、AnchoredMenu 焦点、长按多选/图片缩放读屏动作、年历 Canvas 独立语义等 B6 延后项继续延后；本轮无行为改动。
6. **性能方法边界**：E1 是 1ms sampling 的上界近似，无 Perfetto/方法级归因；D0 空库冷启动未复测；morph 只有 debug `morph-log`（无 FrameTimingMetric）。C7 观察到 scroll pre-reboot 边缘值与 cold start 轻微上漂，均已记录并做了同 session 旧版对照 / reboot 复测；不构成 C6.6 回归，但这也提醒后续真机 / release 需另测。
7. **验证范围边界**：不重新做 B6 的逐项 a11y talkback 真机验收；不重跑 C4 slow-morph 录屏；不重跑 C3 视觉 diff（52 张 validate 保持即可）；C6.6 的 FAB 语义只做单测 + 编译 warning 回归。

## 7. 证据、提交与收口

- 报告与证据：[c7-final-validation.md](c7-final-validation.md)、[c7-final-validation-evidence.json](c7-final-validation-evidence.json)；原始数据 `/tmp/jdperf/c7/`（E1 trace、B1 3 轮、coldstart 三组、morph primary/recheck、scroll 五组、recomp_morph、reboot 前 DB 备份）。C4 对照 [c4-home-recomposition-evidence.json](c4-home-recomposition-evidence.json)；B6 基线 [b6-third-perf-evidence.json](b6-third-perf-evidence.json)。
- 文档：本文件、[c-design-direction.md](c-design-direction.md) §16（C7 记录）、[ROADMAP-3.0.md](ROADMAP-3.0.md)（C7 勾选、C 阶段完成、C8 发布未开始）、[STATE.md](STATE.md)（单独 `chore: update refactor state` 提交）。
- 提交：`docs: record C7 final validation and close 3.0 design stage`（本报告 + JSON 证据 + c-design/ROADMAP）；随后单独 `chore: update refactor state`（仅 STATE）。**C8 未开始；到此停下。**
- 回滚：C7 仅文档/证据，revert 这两个提交即回到 `bb89c5e` 的 C6.6 终态；无代码/数据/依赖/版本变化。
