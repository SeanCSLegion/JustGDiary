# C6.6：QuickWriteFab + 首页 one-shot 直接写

- 记录时间：2026-12-27（Asia/Shanghai）
- 开工确认：HEAD `a7cf012 chore: update refactor state`、`git status` 干净（`main...origin/main [ahead 44]`）；基线 **104 suites / 817 tests、51 张 reference、29 warning**。
- 范围：在 `ui/components` 新增共享 **QuickWriteFab**；首页月/周（含宽屏月份分栏）与日记阅读态显示；首页新增 **one-shot `startInWrite`** 直接编辑入口；阅读 FAB 复用 `viewModel.enterWrite()`；新增 week 视图基线。**不开始 C7**；不改版本号/打包/发布。
- 不改：Home 月/周/年状态机、选中日期、morph、阈值、日历几何（`rowH`/cell/`restOffset`/morph 数学）；Editor 内部、EditorTextArea/EditorTextState/格式栏/IME；DiaryPageViewModel 的保存/草稿/多选/跨日行为。顶部铅笔与底部「写日记 / 继续写日记」CTA 原样保留。
- 结果：**108 suites / 832 tests / 0-0-0**（+4 suites / +15 tests）；**52/52 screenshot**（before 51 → 52：**11 张更新 + 1 张新增**，40 张旧图逐字节不变，无范围外差异）；**29 条既有 warning**；`verify_docs` PASS；`git diff --check` 0。

## 1. 共享 QuickWriteFab

新文件 `app/src/main/java/com/cov/justdiary/ui/components/QuickWriteFab.kt`：

- `ExtendedFloatingActionButton` 风格；`AppIcons.Edit` 图标（`contentDescription = null`，装饰性不过朗读）+ 现有短标签 `index_write` / `index_continue_write`（空日 / 有内容；调用方判定内容）。
- `containerColor = primaryContainer`、`contentColor = onPrimaryContainer`、`shape = MaterialTheme.shapes.large`（JustDiaryShapes）、`elevation = FloatingActionButtonDefaults.elevation(default/pressed/focused/hovered = JustDiaryElevation.floating = 2dp)`；**不新增颜色族/动效**。
- M3 最小高度保证 **≥48dp**（实测 56dp@1.0×；2.0× 随字号增高且单行 label 完整、无裁切）；`Modifier.testTag("quick_write_fab")` 仅测试用，不进入朗读；整行是 Button 语义、label 只读一次（组件测试验证 Text = [label]、无 ContentDescription 重复）。
- `QuickWriteFabDefaults` 统一定义 `HorizontalMargin=16dp`、`BottomMargin=16dp`、`ContentGap=16dp`，以及 `clearance(fabHeight)` / `snackbarBottomPadding(fabHeight)`，供首页、阅读页和 Snackbar 共用。

## 2. 显示规则（纯策略 + 宿主接线）

| 场景 | 显示？ | 实现 / 验证 |
|---|---|---|
| 首页月视图 | 是（选中今天、非 morph） | `homeQuickWriteFabVisible(...)`；`HomeQuickWriteFabTest` |
| 首页周视图 | 是（选中今天、非 morph） | 同上；新增 `home_week_light` 真截图 |
| 首页宽屏月份分栏 | 是（选中今天） | `split=true` 策略；`home_split_wide` 截图 |
| 首页年视图 | 否 | `mode == YEAR` → 隐藏；测试 |
| 首页未来 / 历史只读日 | 否 | `selectedKey != todayKey` → 隐藏；测试（history + future） |
| 首页 morph 进行中 | 否（隐藏） | `morphing=true` → 隐藏；策略测试 |
| 日记阅读态（`isRead`、当天可写） | 是 | `showQuickWriteFab = state.isRead && !selectMode && !showSearch && state.canEditToday`（宿主）；`isToday` 再兜底 |
| 日记多选态 | 否 | `selectMode` → 隐藏；`DiaryReadScreenTest` |
| 日记页内搜索 | 否 | `showSearch` → 隐藏；`DiaryReadScreenTest` |
| 日记 IME 打开 | 否 | `WindowInsets.ime` 高度 > 0 → 隐藏；`diaryQuickWriteFabVisible(imeVisible=true)` 测试 |
| 日记编辑模式 | 否 | `DiaryPageScreen` 编辑分支不渲染 `DiaryReadScreen`；`DiaryQuickWriteFabTest` 断言点进编辑器后 FAB 不存在 |
| 日记历史 / 不可写日 | 否 | `state.canEditToday`（`actualDayKey == todayKey`）→ 宿主不显示；`isToday=false` 策略测试 |
| 日记页覆盖首页时 | 首页 FAB 隐藏 | `quickWriteFabEnabled = openDayKey == null`（避免 TalkBack 在后面读到重复 FAB；阅读只有日记页 FAB） |

- 首页 `onQuickWrite` 是**新回调**（默认退回 `onOpenDay` 兼容旧调用点）；现有 `onOpenDay` / `onWrite` 不变：日期、日记卡、周/分栏底部 CTA、搜索、深链仍走阅读（读前 `openDayForReading` 会清 one-shot）。
- 阅读 FAB 的 `onQuickWrite = viewModel::enterWrite`：和顶部铅笔同一路径，不重新走阅读/加载页。

## 3. 首页 one-shot `startInWrite` 导航

- `RootScreen` 新增可保存的 `quickWriteDayKey: String?`（one-shot）；`openDayForQuickWrite(dayKey)` 同时设 `openDayKey` 与 `quickWriteDayKey`；`openDayForReading(dayKey)` 清 one-shot 后设 `openDayKey`。
- `DiaryPageScreen(startInWrite = quickWriteDayKey == dayKey, onStartInWriteConsumed = { if (quickWriteDayKey == dayKey) quickWriteDayKey = null })`；`DiaryPageScreen` 在 `viewModel.open(dayKey, startInWrite)` 之后回调消费；进入正常编辑态后 `startInWrite` 已是 false。
- `onClose` 同时清 `openDayKey` 与 `quickWriteDayKey`；深链/通知「今天」/搜索/设置跳转都用 `openDayForReading`（清 one-shot）。下一次普通 `onOpenDay` 仍是阅读。
- `DiaryPageScreen` 原有 `LaunchedEffect(dayKey)` / `keepEditing` 逻辑未改；仅在其 `open(... startInWrite)` 后新增消费回调。
- 验证：`RootQuickWriteNavigationTest` 真 `RootScreen` + Home/DiaryPage/ViewModel/DB：点首页 FAB → 直接出现编辑器（不是阅读）→ 空的新片段返回阅读 → 再返回关闭 → 普通深链同一天 → 阅读（不是编辑）。同时验证关闭后 one-shot 不残留。

## 4. 底部安全位置 / Snackbar / 视口让位

- **日记阅读**：FAB 所在底部视口带（`QuickWriteFabDefaults.clearance(fabHeight)` = FAB 高 + 16 + 16）从 `LazyColumn` 视口底部扣除，不是只在列表尾加 padding；滚到任意位置内容都不进入 FAB 区域，最后一条/底部 CTA 能完整滚到 FAB 上方。FAB 自身 `end=16dp, bottom=16dp`；系统栏由 `safeDrawing` 让位。
- **首页周/分栏**：`DayPanel` 滚动视口底部让出同一 clearance（`bottomContentPadding`，默认 0 不改旧调用）；视口缩短后 FAB 落在空白底带，不压最后卡片/CTA。新增 WeekLayer/DayContentBlock 参数默认 0。
- **首页月视图**：只把竖屏月流的**可见视口**底部让出 FAB band：`monthViewportH = viewportH - quickWriteContentClearance`（`quickWriteVisible` 才非 0；`heightDp` 仍是 `bandH`，**不改 rowH / cell / restOffset / morph 数学**）。FAB 落在视口下方的空白带，**不再悬浮盖住日期格**；日历仍按原 rowH 连续滚动（band 上沿处是正常滚动视口边界）。宽屏分栏左栏不缩（FAB 在右栏，由 DayPanel 视口让位）。`MonthFlow.bottomInset` 可选参数保留默认 0（本轮未启用）。
- **首页 Snackbar**：`SnackbarHost` 在 FAB 可见时底部额外上移 `snackbarBottomPadding(fabHeight)`，FAB 与 Snackbar 不同时相压（未来日期 toast 场景）；无 FAB 时保持原 `.padding(16.dp)`。
- **2.0× / 横屏 / 高对比**：FAB 用 `onSizeChanged` 实测高度，clearance 随字号增长；`home_month_font_scale_2`、`diary_read_font_scale_2` 单行 label 完整、无裁切；`home_split_wide`、`diary_read_wide` FAB 位于右/下方空白带；HC/dark 用主题 primaryContainer/onPrimaryContainer，无颜色缺失。
- 顶部铅笔/底部 CTA 保留；首页空态"写日记"CTA、周/分栏"继续写日记"CTA、搜索/日期/深链阅读路径未改。

## 5. 截图 before → after

- before = C6.5 后 **51 张**（`c6-6-quick-write-fab-diff/before/`）；after = **52 张**（`after/`）；diff 11 张（`diff/`）。
- **11 张更新**（预期全部为 QuickWriteFab + 底部视口带/上移）：

| 旧图 | 变化像素 / 占比 |
|---|---:|
| `HomeMonthLightPreview_home_month_light_7541dab1_0.png` | 96,849 / 4.45% |
| `HomeMonthDarkPreview_home_month_dark_633fb0fb_0.png` | 96,848 / 4.45% |
| `HomeMonthHighContrastPreview_home_month_high_contrast_5cf4bb68_0.png` | 96,849 / 4.45% |
| `HomeMonthFontScale2Preview_home_month_font_scale_2_0e0246de_0.png` | 120,971 / 5.55% |
| `HomeMonthReduceMotionPreview_home_month_reduce_motion_868c17db_0.png` | 96,849 / 4.45%（与 after light 逐字节一致） |
| `HomeSplitWidePreview_home_split_wide_0481b315_0.png` | 266,303 / 9.98% |
| `DiaryReadLightPreview_diary_read_light_edebe35a_0.png` | 219,774 / 10.09% |
| `DiaryReadDarkPreview_diary_read_dark_36939001_0.png` | 219,774 / 10.09% |
| `DiaryReadHighContrastPreview_diary_read_high_contrast_d6b28032_0.png` | 219,774 / 10.09% |
| `DiaryReadFontScale2Preview_diary_read_font_scale_2_73c5ec9a_0.png` | 219,774 / 10.09% |
| `DiaryReadWidePreview_diary_read_wide_5fde7f46_0.png` | 474,998 / 17.80% |

- **1 张新增**：`HomeWeekLightPreview_home_week_light_6cb5812f_0.png`（360×800，`home_week_light`，group `c66_quick_write`；真实 HomeScreen，`initialMode=WEEK`、selected=today=2026-09-28、`previewDayBlocks()` → “Continue writing”；week strip 28–4、DayPanel、FAB 完整）。
- **40 张旧图逐字节不变**；`diff-stats.json` 的 `changed` 仅 11 项；无范围外 diff（未改 `home_day_panel_*` / `diary_format_bar_*` / 其它页）。
- 逐张审查：light/dark/HC/2.0/split/wide/week；FAB 自身无裁切、不被系统栏/底部导航遮挡；月/周/分栏/阅读内容不被 FAB 压住（月流与 DayPanel/阅读均为视口带预留，视口边缘的滚动裁剪属正常滚动视口）；snackbar 由 padding 让位。未发现需中止的范围外变化。
- 证据与哈希：`c6-6-quick-write-fab-diff/`
  - `before/` 51、`after/` 52、`diff/` 11；`diff-stats.json`、`preview-hashes.txt`、`before-sha256.txt`、`after-sha256.txt`、`SHA256SUMS.txt`。
  - 新增图 SHA-256：`e856f0565ab3f1e5339d39c24cb7add60a7d0333c5d41c49580dcb8d1d7732e6`（`home_week_light`）。
  - `after-sha256.txt` 与工作区 52 张 reference 逐一相同；before/after 交集 40 张 hash 相同；`home_month_reduce_motion` 与 `home_month_light` after hash 相同。
- `home_week_light` 的 preview/test 初态参数：`HomeScreen(initialMode, initialSelectedDate)` 仅 preview/test 使用，默认 `MONTH`/`today`，生产不传、原状态机不变；`startsSettledFromParameter` 只让传参的 WEEK/YEAR 以 settled 初态进入（不经过 morph）。`QuickWriteFab` 的 `quickWriteFabEnabled` 默认 true，根导航覆盖时传 false（防 TalkBack 重复 FAB）。

## 6. 测试

`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **108 suites / 832 tests / 0 failures / 0 errors / 0 skipped**；**29 条 warning**（与 C6.5 一致；新 Android rule 用 junit4.v2 避免新增 deprecation）；截图 validate `--rerun-tasks` → **52/52**（9 suites）；`verify_docs` PASS；`git diff --check` 0。

新增 15 tests（+4 suites）：

| 套件 | 数量 | 覆盖 |
|---|---:|---|
| `HomeQuickWriteFabTest`（新） | 7 | 月显示 + 点击回调（onQuickWrite=today、不触发 onOpenDay/onWrite）；有内容 label；周显示 + 点击；年隐藏；历史隐藏；未来隐藏；morph/年/月/周/分栏策略 |
| `DiaryReadScreenTest`（+5） | 5 | 阅读 FAB 可见、≥48dp、点击 onQuickWrite；空日 Write label；多选隐藏；页内搜索隐藏；非今天/IME/策略隐藏 |
| `DiaryQuickWriteFabTest`（新） | 1 | 真 DiaryPageScreen：阅读 FAB → 既有 enterWrite 编辑器；编辑态 FAB 不存在 |
| `RootQuickWriteNavigationTest`（新） | 1 | 真 RootScreen：首页 FAB → 直接编辑；返回阅读；关闭；普通深链仍阅读；one-shot 不残留 |
| `QuickWriteFabTest`（新） | 1 | 组件：label 一次、图标无重复 ContentDescription、≥48dp、clickable/点击 |

既有 104 suites / 817 tests 全过；未改测试现有断言（仅在 `DiaryReadScreenTest` 追加）。未重跑 E1（未改 Editor/输入路径；C6 的 E1 仍有效）。

## 7. 文档 / 提交 / 回滚

- 更新：`docs/screens/home.md`、`docs/screens/diary.md`、[c-design-direction.md](c-design-direction.md) §15、[ROADMAP-3.0.md](ROADMAP-3.0.md)（新增并勾选 C6.6）、[STATE.md](STATE.md)（单独提交）。
- 提交拆分（最终 hash 见交付回复 / STATE）：
  1. `feat(ui): add quick write floating button` —— QuickWriteFab、HomeScreen、DiaryReadScreen、DiaryPageScreen FAB 接线、预览 + refs、4 个 UI 测试（HomeQuickWriteFabTest / DiaryReadScreenTest + / DiaryQuickWriteFabTest / QuickWriteFabTest）；
  2. `feat(navigation): open quick write directly in edit mode` —— RootScreen one-shot、RootQuickWriteNavigationTest、文档/证据/报告；
  3. `fix(ui): reserve month viewport band for quick write fab` —— 月流视口让出 band（不改 rowH/cell/restOffset/morph），更新 home_month 5 张 refs/证据，修订报告/设计/Roadmap；
  4. `chore: update refactor state` —— 仅 STATE。
- 回滚：revert C6.6 的 feat/fix commits 即回 C6.5（51 refs / 104 suites 817 tests）；无数据/schema/依赖/版本变更，无迁移成本。
- 不开始 C7；不发布。

## 8. 3.0.0 后修正：视口 band 改为真正悬浮

- 2026-12-27（3.0.0 发布后）：用户反馈 QuickWriteFab 没有悬浮效果、看起来占据一整条横向空间。复核本报告的“为 FAB 留底部视口带”实现：按钮自身仍是紧凑按钮（360×800dp 下 1.0× 约 176×56dp，右/下各 16dp），但阅读页、DayPanel 与竖屏月流都把滚动视口底部整体缩短 88dp，形成横贯屏幕的空白带；旧 52 张 reference 记录了这个错误外观，因此 validate 通过不代表视觉正确。
- 修正：移除三处视口占位，保留完整内容视口；仅在滚动内容末尾追加 FAB 安全留白（阅读列表保留原有 32dp 后再追加，DayPanel 保留原有 8dp 后再追加），月流用 `bottomInset` 只放宽滚动末端。FAB 样式、显示规则、日期与 one-shot 路由、Home 日历几何 / morph 数学、DiaryPageViewModel 均未改；`QuickWriteFab.kt` 无改动。
- 结果：新增 5 个布局回归测试并验证旧全宽 / 旧视口 band 实现会失败；全量 **108 suites / 837 tests** 通过；**52 张 reference**（12 张含 FAB 图更新、40 张逐字节不变）；截图 validate **52/52**。
- 详情、前后边界、diff 与哈希见 [quick-write-fab-fix-report.md](quick-write-fab-fix-report.md) 与 [quick-write-fab-fix-diff/](quick-write-fab-fix-diff/)。这是 3.0.0 之后的待发布修复，未改版本号、未打 tag、未打包或上传。
