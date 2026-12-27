# C4：Home weekProgress 重组修复 + 主 CTA 按压形态试点 + 截图基线报告

- 记录时间：2026-12-27（Asia/Shanghai）
- 开工基线：`b10dc74 chore: update refactor state`；`git log -3` / `git status` 确认 HEAD=b10dc74、工作区干净（`main`，ahead 32）。
- 范围：**只做 C4 Home**。`weekProgress.value` 三处组合期读取改 `derivedStateOf`；Home「写日记 / 继续写日记」主 CTA 的 Button 按压 shape 试点；新增 6 张 Home 月态预览。**未开始 C5**；未改 Footprint、Diary/Editor、Search；未改 Home 业务状态机、600ms/iOS morph 几何、阈值、手势或其它延迟读取点。
- 结论：**C4 完成**。重组 **43 → 4 次/循环（−90.70%）**，5/5 循环均 ≤8 且不随帧数增长；四方向中位 fps 均 ≥ B6−10%，最长帧不劣化，总墙钟合计中位 −8ms（单方向最大 +1.2%，在噪声带内）；slow-morph 端点无空帧/重叠、顶栏恰在 0.5 单次切换；**102 suites / 811 tests / 0-0-0**、**40/40 screenshot**、**29 条既有 warning**。
- 证据：[c4-home-recomposition-evidence.json](c4-home-recomposition-evidence.json)（全部原始 rows、host load、补充复核）；[c4-home-slow-morph/](c4-home-slow-morph/)（接触表 + `analysis.json`）；[c4-home-diff/](c4-home-diff/)（40 张哈希、6 张新基线副本、live 2.0 证据）。

## 1. 测量装置、数据与协议

- **AVD / 构建**：`Pixel_10_Pro` AVD，API 37，arm64，1280×2856 / 480dpi / 60Hz，SwiftShader；`emulator -avd Pixel_10_Pro -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot-save`。debug **2.0.10 / versionCode 24**（C3 HEAD 构建，未改 version）。`screen_refresh_reported = 60.0 Hz`。
- **数据**：D2 快照，设备内 `diary = 3,088`、`edit_block = 3,642`（E1 2023-06-15 的 56,424 字符 / 251 行仍可作为 D2 的既有目标，本轮未改数据）。动画比例 `animator_duration_scale = 1.0`；屏幕常亮（`screen_off_timeout = 2147483647`，`svc power stayon true`）。
- **host load**（`uptime` 1-min load average；主对照）：
  - baseline：start **4.08** / end **5.43**；
  - after：start **4.12** / end **4.41**。
  - 其余补充运行见 JSON（host load 有高到 7.20 的时段）。
- **启动**：`adb shell am start -W -n com.cov.justdiary/.app.MainActivity --ez morph-log true`。
- **循环**（先 1 个完整 warmup cycle 丢弃，再 5 个完整循环）：
  1. 点当前选中日（月态）→ 月→周；
  2. `BACK` → 周→月；
  3. 点左上角 `2026` → 月→年；
  4. `BACK` → 年→月。
  每步后等 2.8s。每个完整循环包含四方向；`month→week→month` 的两次重组求和作为本循环 **HomeScreen 重组次数**。
- **临时重组计数器（不提交）**：在 `HomeScreen` 的 `BoxWithConstraints` content 作用域（拥有三处 `weekProgress.value` 读取的 restart scope）放一个 `remember { IntArray(1) }` + `SideEffect { counter++ }`；`LaunchedEffect(morphing)` 的 `morph 开始` 处清零，`morph 结束` 处记录。测量完成后计数器已全部删除；最终 `HomeScreen` 只保留 `derivedStateOf` 修改。
  - **作用域说明（重要）**：先按直觉在 `HomeScreen` 函数体最外层放了同样计数器，baseline 与 after 都是 **0**；原因是 Compose 将三处读取划进 `BoxWithConstraints` 的 content restart scope，外层函数体没有失效。因此报告中的「HomeScreen 重组」指**承载三处读取的主内容作用域**（该作用域覆盖顶栏、月流、周层、年层与 day content）；外层函数体 0 次仅作记录，不作为门槛。原始数字两者都存于 JSON。
  - `home_recomp` = 最外层函数体；`content_recomp` = 承载读取的主内容作用域。
- **morph-log**：既有 `DebugFlags.morphLog`（`withFrameNanos` 帧数 / 平均帧时长 / 最长帧 / 触发→首帧 / 总墙钟）；未改生产 logging。检查 `morph 结束` / `morph 关键点` / `逐帧间隔`。

## 2. 基线（未改代码 + 临时计数器）

- **`month→week→month` 每循环 HomeScreen 内容重组**：**43, 42, 44, 43, 43** → 中位 **43**。
  - 月→周：`[22, 21, 22, 21, 22]`；周→月：`[21, 21, 22, 22, 21]`；年方向：`[0, 0, 0, 0, 0]`。
  - 基线里重组次数与 morph 帧数基本 1:1（如月→周帧数 `[22, 21, 22, 21, 22]` = 重组 `[22, 21, 22, 21, 22]`），即每帧在组合期读 `weekProgress.value` 而失效。
  - `home_recomp` 外层函数体：全 0（见 §1 作用域说明）。
- **基线 morph-log 四方向中位**（5 cycle 各 5 次）：

| 方向 | 帧数 | fps | 最长帧 | 触发→首帧 | 总墙钟 |
|---|---:|---:|---:|---:|---:|
| 月→周 | 22 | 34.3 | 66ms | 24ms | 661ms |
| 周→月 | 21 | 34.8 | 66ms | 24ms | 652ms |
| 月→年 | 22 | 35.0 | 49ms | 19ms | 657ms |
| 年→月 | 21 | 33.5 | 66ms | 24ms | 660ms |

- 参考 B6 中位（对照）：fps `35.7 / 36.2 / 34.9 / 34.0`；最长帧 `66 / 66 / 49 / 66`；墙钟 `670 / 662 / 639 / 657`。B6 的 5 轮与本次会话不同，只作门槛/趋势参照。

## 3. 修复：三处组合期读取 → `derivedStateOf`

[HomeScreen.kt](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt)：

- 在 `weekMorphing` / `yearMorphing` 定义之后新增三个 `remember { derivedStateOf { ... } }`，直接调用既有纯函数与阈值：
  - `showMonthFlow` → `HomeCalendarNavigation.showMonthFlow(mode, yearMorphing, weekProgress.value)`（`mode == MONTH && !yearMorphing && weekProgress <= 0f`）；
  - `showWeekLayer` → `showWeekLayer(mode, weekProgress.value)`（`mode == WEEK && weekProgress >= 1f`）；
  - `topBarMode` → `topBarMode(mode, weekMorphing, weekProgress.value)`（`!weekMorphing → mode`；否则 `>= 0.5f → WEEK`，否则 `MONTH`）。
- 原来三处组合期调用（`visible = ...`、`val weekSettled = ...`、`val topBarMode = ...`）改为读取上述派生值；**三处之外没有改任何 `weekProgress` 读取点**（`weekProgressReader` 延迟 lambda、`Animatable` 本身、其它层读取保持原样）。纯函数与阈值均未改，600ms/iOS cubic、reduce 180ms、`-slow-morph` 3000ms 未改。
- 边界测试：[HomeCalendarNavigationTest.kt](../app/src/test/java/com/cov/justdiary/ui/home/HomeCalendarNavigationTest.kt) 新增 `week progress boundary matrix keeps handoff complementary`：`0 / 0.499 / 0.5 / 0.999 / 1 × MONTH/WEEK × weekMorphing(false/true) × yearMorphing(false/true)`（40 组）逐一断言：
  - 真实月层只在 `mode=MONTH && !yearMorphing && p<=0`；真实周层只在 `mode=WEEK && p>=1`；两者**永不同时**；
  - 周 morph 内部（0.499/0.5/0.999）两层真实层都关，由既有 morph overlay 覆盖；端点立即交给目标真实层（morph overlay 继续盖住收尾帧的既有行为，未改）；
  - `topBarMode`：非 morph 时 = mode；morph 时 p<0.5→MONTH、p>=0.5→WEEK（恰在 0.5 翻转，与方向无关）；year morph 期间月流始终关。
  - 原 `HomeCalendarNavigationTest` 其余 case 保持通过。

## 4. 修复后对照与门槛

### 4.1 重组次数（主对照，5 完整循环）

| 指标 | baseline | after | 结论 |
|---|---:|---:|---|
| 每循环内容重组 | 43, 42, 44, 43, 43（中位 **43**） | **4, 4, 4, 4, 4**（中位 **4**） | **−39 次 / −90.70%**；≥75% ✅ |
| 每循环最大 | 44 | **4** | ≤8 ✅ |
| 月→周重组 | 22 / 21 / 22 / 21 / 22 | **2** / 2 / 2 / 2 / 2 | 不随帧数增长 |
| 周→月重组 | 21 / 21 / 22 / 22 / 21 | **2** / 2 / 2 / 2 / 2 | 不随帧数增长 |
| 月→年 / 年→月重组 | 0 | 0 | 未涉及 |

- **不随帧数线性增长**：after 的月→周帧数为 `[21,22,21,21,22]`、周→月 `[22,21,22,22,22]`，但重组恒为 2+2=4；基线则等于帧数（每帧失效）。每方向 2 次来自 0.5 顶栏阈值与 1.0 周层交班阈值各一次；年方向 0 次（周进度不变）。
- 计数器已移除，最终提交中无临时 instrumentation（`grep C4-TEMP/c4Recompositions` 为空）。

### 4.2 morph-log：fps / 最长帧 / 总墙钟

| 方向 | 基线 fps | after fps | B6 fps | B6−10% 门槛 | 基线最长帧→after | 基线墙钟→after | B6 墙钟 |
|---|---:|---:|---:|---:|---|---|---|
| 月→周 | 34.3 | **33.9** | 35.7 | 32.13 ✅ | 66 → **49ms** | 661 → **648ms**（−13） | 670 |
| 周→月 | 34.8 | **35.0** | 36.2 | 32.58 ✅ | 66 → **66ms** | 652 → **660ms**（+8） | 662 |
| 月→年 | 35.0 | **35.0** | 34.9 | 31.41 ✅ | 49 → **49ms** | 657 → **652ms**（−5） | 639 |
| 年→月 | 33.5 | **33.8** | 34.0 | 30.60 ✅ | 66 → **66ms** | 660 → **649ms**（−11） | 657 |

- **fps**：四方向中位均 ≥ B6 中位 −10%，也均在本轮基线 ±1.2% 内（−1.2/+0.6/0/+0.9%）。✅
- **最长帧**：四方向中位均 ≤ 本轮基线、≤ B6 中位（三项相等，一项 −17ms）。✅
- **总墙钟**：四方向合计中位 **658.5 → 650.5ms（−8ms）**；3/4 方向改善（−13/−5/−11ms），周→月 +8ms（基线 652ms 的 **+1.2%**）；月→年 652ms 比 B6 的 639ms 高 13ms（+2.0%），但低于本轮同条件基线 657ms。无方向超出约 ±2% 的 run-to-run/host 噪声带 → 判定**无实质劣化**。✅
- **补充复核/噪声（不用于主门槛）**：在 slow-morph 录屏与 live 2.0 测试之后，host load 上升期间另跑过 4 组 after 复核：内容重组始终 **4/cycle**；其中 3 组四方向 fps 中位全部过阈值（`[33.9,33.0,34.3,32.3]`、`[33.8,35.4,34.9,33.8]`、`[32.3,34.1,34.5,32.7]`），1 组紧接 2.0 live 测试后的低值（`[29.9,31.5,31.9,30.5]`）随后同 build 再测恢复；未回滚，因主对照与复测过线，且该改动每方向减少约 18–20 次组合与对应子树工作。全部原始 rows / host load 在 [c4-home-recomposition-evidence.json](c4-home-recomposition-evidence.json) 的 `supplemental_runs_not_used_for_primary_gate`。**未把任何失败值隐藏**。
- **未改** morph spec、阈值、几何、手势、scroll、其它延迟读取点；`weekProgress.value` 仅剩延迟 lambda `weekProgressReader` 与 `derivedStateOf` 内的受控读取。

## 5. slow-morph 端点与顶栏验证

- 启动：`--ez morph-log true --ez slow-morph true`；`screenrecord --time-limit 14 --bit-rate 12000000` 录 `/sdcard/c4_slow_week.mp4`。`screenrecord` 在 1280×2856 配置 codec 失败（-22），自动重试为 **720×1280**；170 帧 VFR（有画面变化才出帧），9.365s；覆盖完整 enter-week（frames 2–86，PTS 1.451–4.507s）与 exit-week（frames 87–170，PTS 6.300–9.333s）。
- 日志：enter-week **83 帧 / 3037ms**（27.3fps，最长 83ms，总墙钟 3088ms）；exit-week **82 帧 / 3003ms**（27.3fps，最长 100ms，总墙钟 3045ms）；每方向 content 重组仍为 **2**。slow 清晰放慢真实 600ms 规格（`-slow-morph` 不影响 600ms；正常规格见 §4）。
- **顶栏 0.5**：对顶栏左标签区域做稳定模板分类（month 参考 vs week 参考）。enter：`month frames 1–44 → week frames 45–86`，唯一一次切换在 **50.8%** 历时；exit：`week frames 88–126 → month frames 127–170`，唯一切换在 **49.9%** 历时。序列中无来回跳变/空白帧 → **无闪烁**。
- **端点无空帧 / 无重叠**：
  - 覆盖度（720×1280，x=40..680,y=230..1000 的暗像素 ink）：最小 **60,588**（frame 135）、最大 69,004；enter 末帧 62,988、exit 首帧 62,985、exit 末帧 62,421——无任何空白帧。
  - 端点帧差（全帧平均绝对差）：enter 起始 f1→f2 **0.017**（稳定）；f85→f86 **0.046**；enter 末帧→exit 首帧 f86→f87 **0.0006**（逐字节近同）；exit 末 f169→f170 **0.287**（稳定）。
  - 逐帧接触表（overview / topbar 中部放大）人工检查：enter 中段由 morph 层覆盖，端点真实周层接手、无重复日号；exit 同理月流交班；无空帧、无重叠、无顶栏闪烁。既有「morph overlay 在端点继续覆盖真层几帧」的设计未改。
- 证据：[analysis.json](c4-home-slow-morph/analysis.json)、接触表 [enter overview](c4-home-slow-morph/sheet_enter_overview.png) / [exit overview](c4-home-slow-morph/sheet_exit_overview.png) / [enter topbar](c4-home-slow-morph/sheet_enter_topbar.png) / [exit topbar](c4-home-slow-morph/sheet_exit_topbar.png)。

## 6. 主 CTA 按压形态试点

- 新 helper：[PrimaryCtaButtonShapes.kt](../app/src/main/java/com/cov/justdiary/ui/components/PrimaryCtaButtonShapes.kt)：
  - `primaryCtaButtonShapesFor(shapes, reduceMotion)`：正常 `ButtonShapes(shape = CircleShape, pressedShape = shapes.small)`（静息 full/pill，按下 8dp）；reduce 时 `shape = pressedShape = CircleShape`（静息 pill 保持，不 morph）。
  - `rememberPrimaryCtaButtonShapes()` 用统一 `rememberReduceMotion()` 与 `MaterialTheme.shapes`。
- 只有 Home [HomeDayPanel.kt](../app/src/main/java/com/cov/justdiary/ui/home/HomeDayPanel.kt) 的两个主 CTA 使用 `Button(shapes = ctaShapes)`：有内容时的「继续写日记」与空态「写日记」；未动阅读页按钮、其它 Button（保存/返回/清空等）。
- **保留大小/颜色**：`Button(shapes = ...)` 重载的默认 `contentPadding` 是 `ButtonDefaults.contentPaddingFor(MinHeight)`（small 尺寸），与普通 `Button` 的 `ButtonDefaults.ContentPadding` 不同；调用点**显式传回** `contentPadding = ButtonDefaults.ContentPadding`，颜色/elevation/border 用相同默认值。未改位置、文案、大小、颜色。
- **effects**：使用 Material 3 1.5.0 shapes 重载默认的 `MotionSchemeKeyTokens.DefaultEffects`（源码注释明确「prevent any bounce」），不自定义按压动画；`interactionSource` 保持默认。
- **验证**：新增 [PrimaryCtaButtonShapesTest.kt](../app/src/test/java/com/cov/justdiary/ui/components/PrimaryCtaButtonShapesTest.kt)（3 tests：正常三态、reduce 同 pill、主题内 LocalReduceMotion=true 门控）；现有 `HomeDayPanelTest` 等全绿。应用 CTA 后先对旧 34 张截图 validate：**全部逐字节一致**（含 `home_day_panel_*` 的 CTA 静息外观，证明 padding/尺寸/颜色未变）；按压态为交互态不进入 static 图（无旧图 diff）。
- 仍为**试点**；阅读页复用留 C6。是否接受该按压 morph 的交互手感需要真机/用户确认（当前只验证静态与 shape 规则）。

## 7. Home 截图基线与截图差异

- 新 [C4HomePreviews.kt](../app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/C4HomePreviews.kt)；使用**真实 `HomeScreen`** + 内存静态假状态（`today = previewDay = 2026-09-28`、`previewDayBlocks()`、`flags = 2026-09-03/11/25/28`、`dateFormats = DateFormats.forContext(..., LANGUAGE_EN)`、`imageLoader = { null }`），不作业务状态机钩子。
- 6 张（group `c4_home_pilot`，`locale=en-rUS`、`dynamicColor=false`）：
  - `home_month_light`（360×800，light）
  - `home_month_dark`（360×800，dark）
  - `home_month_font_scale_2`（360×800，fontScale 2.0）
  - `home_month_high_contrast`（360×800，highContrast）
  - `home_split_wide`（840×420，`LocalAdaptiveLayout` → 左右分栏；真实 DayPanel 右栏含两块内容）
  - `home_month_reduce_motion`（360×800，`PreviewFrame(reduceMotion=true)` → `LocalReduceMotion=true`）
- 非分栏月态按现有 Home 实现只显示顶栏 + 连续月流（DayPanel 仅在周态/分栏显示）；`home_split_wide` 的右栏为 DayPanel。`home_month_reduce_motion` 与 `home_month_light` **逐字节相同**（静态静息确实不因 reduce 改变，符合设计）；HC 只加强边框/对比；dark 仅换色。
- **旧 34 张**（C3 后全量）保持 **逐字节一致**；新增 6 张 → **40 张 / 6 个 screenshot 测试类**。`git diff` 对旧 reference 0 修改；`testDebugScreenshotTestDefaultTestSuite` validate **40 tests / 0 failures / 0 errors / 0 skipped**（`BUILD SUCCESSFUL in 13s`；随后 `--rerun-tasks` 复验同样 40/40）。`diff-stats.json`：`existing_refs_checked=34`, `existing_changed=[]`, `new_baselines=6`, `total_refs=40`。
- 哈希与 6 张新基线副本见 [c4-home-diff/](c4-home-diff/)；全 40 行见 [preview-hashes.txt](c4-home-diff/preview-hashes.txt)。
- **既有问题（C4 新基线发现，未在本轮修）**：`home_month_font_scale_2` 顶部星期栏分隔线下可见一小段相邻行/蓝色标记被裁（2.0× 时月流视口起始 y 与标题/星期栏尺寸仍按 1.0× 固定高度）。该现象在 **live 模拟器 font_scale=2.0**（`home_month_font_scale_2` 之外的独立复现，截图 [live-font2-home.png](c4-home-diff/live-font2-home.png)）同样出现，故为 **既有 2.0× 裁切问题**，不是 C4 的 derivedStateOf/CTA 引入；本轮按范围未改 Home 2.0 布局，仅记录，留给后续（C5/后续专项或用户确认）。`home_month_font_scale_2` 下部按滚动继续到 10 月是连续月历流既有滚动延伸，不是裁切 bug。
- 既有 `home_split_wide` 右栏在 420dp 高度下显示内容，CTA 在下方滚动区域内；`home_day_panel_light` 旧基线的 CTA 静息像素未被改变。

## 8. 测试与验证

- `./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 27s**（49 executed）；**102 suites / 811 tests / 0 failures / 0 errors / 0 skipped**（C3 → C4：+1 suite / +4 tests：`PrimaryCtaButtonShapesTest` 3 + `HomeCalendarNavigationTest` +1；`SearchScreenTest` 等既有全绿）。
- 截图 validate：**40 tests / 0 failures**（6 classes；含 `--rerun-tasks`）。
- **29 条既有 warning**，无新增（`grep -c '^w: '`）；`git diff --check` 0；`python3 tools/verify_docs.py` PASS。
- 回归：`HomeCalendarNavigationTest`、`HomeMotionTest`、`MonthA11yTest`、`HomeDayPanelTest`、`MonthFlowLayoutTest` 等随全量测试通过；未运行真机 TalkBack（长期 pending）、无 release 构建改动。

## 9. 提交与回滚

- 本轮提交（自 `b10dc74` 起）：
  - `bf6a651 perf(home): derive week-morph layer state from thresholds` —— HomeScreen 三处派生状态 + 边界矩阵测试；
  - `1e4e425 feat(home): add primary CTA press shape pilot` —— `PrimaryCtaButtonShapes`、HomeDayPanel 两个 CTA、3 tests；
  - `test(home): add home screenshot baselines` —— 6 张 C4 预览/参考、证据（重组 JSON / slow-morph / diff hashes）、本报告、`c-design-direction.md` / `ROADMAP-3.0.md`；
  - 随后 `chore: update refactor state` —— `STATE.md`。
- 回滚：`git revert` 三个 C4 提交即可回 C3 的 34 张基线；C4 不改 DB/schema/备份/权限/依赖/版本号/CI/业务状态机。若只回滚 CTA，恢复 `HomeDayPanel` 两个 Button + 删除 helper/test 即可（不影响 derived 修复）；若只回滚 derived，则恢复三处组合期读取；两者相互独立。
- **未开始 C5**：Footprint/Diary/Editor 未改；没有 `displaySmallEmphasized`、没有 1.0× Footprint 裁切修复、没有 Editor 预览。
