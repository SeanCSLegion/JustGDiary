# C3：Search 筛选 chip shape morph 试点与截图差异报告

- 记录时间：2026-12-27（Asia/Shanghai）
- 开工基线：`7cd91a0 chore: update refactor state`；`git log -3` / `git status` 已确认 HEAD 与工作区干净（`main`，ahead 29）。
- 范围：**只做 C3 Search 搜索页试点**。Search 时间范围 `FilterChip` 与 `DateRangeSheet` 快选 chip 接入 shape morph；新增 3 张 Search 预览；未改 Home、Footprint、Diary/Editor；**未开始 C4**。
- 完整方案见 [c-design-direction.md](c-design-direction.md)（§2.4、§4.4、§5.3 Search、§6.2）；本轮结果记入 §10。证据在 [c3-search-diff/](c3-search-diff/)（`before/` 34 张、`after/` 34 张、`diff/` 6 张、`diff-stats.json`、`preview-hashes.txt`、`SHA256SUMS.txt`）。
- 结论：**C3 完成**。最终 **101 suites / 807 tests / 0 failures / 0 errors / 0 skipped**、**34/34 screenshot**、**29 条既有 warning**、`verify_docs` PASS、`git diff --check` 0。截图总参考 **31 → 34**；本轮实际差异 **6 张**（4 张旧 Search + 2 张新 Search 变体），全部是选中 chip 外轮廓 `small(8dp) → full`；**没有其它差异**。

## 1. 形状规则与实现

### 1.1 唯一形状规则（可测 helper）

新增 [FilterChipShapes.kt](../app/src/main/java/com/cov/justdiary/ui/components/FilterChipShapes.kt)：

- `filterChipShapesFor(shapes, reduceMotion, selectedShape = CircleShape)` —— 纯函数，唯一的形状规则：
  - 正常：`shape = shapes.small`（8dp）、`selectedShape = full`（`CircleShape`，胶囊）、`pressedShape = shapes.small`（8dp）；
  - reduce motion：三个状态全部 `shapes.small`（不 morph）。
- `rememberFilterChipShapes()` —— 从当前 `MaterialTheme.shapes` + 统一 `rememberReduceMotion()` 取值并 `remember`。所有 C3 试点 chip 都经它。
- 每个使用了 `shapes =` 重载的 `FilterChip` 都**显式**传：
  - `colors = FilterChipDefaults.filterChipColors()`；
  - `horizontalArrangement = FilterChipDefaults.horizontalArrangement()`。
  这是因为 1.5.0 的 `shapes` 重载默认 `tonalFilterChipColors()`，且带图标时默认 `horizontalArrangement(hasLeadingIcon, hasTrailingIcon)`（compact）与普通重载的无参默认不同。不回传的话，未选中 chip 颜色与勾选图标/文字间距就会变。
  - 其余 `border` / `elevation` / `contentPadding` 默认值在 1.5.0 两个重载中一致，未额外改。

### 1.2 调用点

- [SearchScreen.kt:192-223](../app/src/main/java/com/cov/justdiary/ui/search/SearchScreen.kt#L192-L223)：时间范围 `timeFilter` 的 `FilterChip`。未选中仍是 `MaterialTheme.shapes.small`（8dp），选中变为 full，按下回 8dp；`selected`、点击路由（Custom 打开 sheet，其它回调 `onTimeKindChange`）、勾选 `Icons.Filled.Check` 图标、selected 颜色均未改。
- [DateRangeSheet.kt:89-140](../app/src/main/java/com/cov/justdiary/ui/components/DateRangeSheet.kt#L89-L140)：三个快捷 chip（This week / This month / This year）使用同一 helper，同样显式回传 colors / horizontalArrangement。
  - **实际语义记录**：这三个快选 chip 原本就是 `selected = false` 的**动作 chip**（点击立即 `onQuickPick`，没有持久选中态）。按「不改选中语义」的要求未改这一点；helper 对它们只可能是 shape/pressed = small（都是 same），因此**静态与按下都不产生视觉变化**；两个 DateRangeSheet preview 逐字节未变。**没有**假的 selected 状态，也没有为了看 morph 而改语义。
- Search 的「最近搜索」`FilterChip`（`RecentSearches`，同样 `selected=false`）与 `Material3UpgradePreviews` 里直接构造的 `FilterChip` 未改（不属于本轮的 Search 时间范围/DateRangeSheet 试点）。

### 1.3 reduce-motion 门控

- `rememberFilterChipShapes()` 调 `rememberReduceMotion()`（B5 统一入口：`LocalReduceMotion || !ValueAnimator.areAnimatorsEnabled()`）。reduce 时 `filterChipShapesFor(..., true)` 返回三态全 `small`，**不依赖内部动画是否被系统快进**。
- `PreviewFrame`（screenshotTest 源）新增 `reduceMotion: Boolean = false`，在 `JustDiaryTheme` 内部通过 `LocalReduceMotion provides (reduceMotion || LocalReduceMotion.current)` 注入；`search_screen_reduce_motion` 传 `true` 后 `rememberReduceMotion()` 在运行时为 **true**。
- 结果：`search_screen_reduce_motion` 的选中 chip 仍为 8dp（与自身 before 基线逐字节相同），而普通 `search_screen_light` 的选中 chip 变为 full；两者只在该 chip 轮廓上有差异。选中态的颜色、勾选图标仍在（未改）。
- 测试：`FilterChipShapesTest.remember filter chip shapes honors local reduce motion` 在 `JustDiaryTheme` 内提供 `LocalReduceMotion=true`，断言 `rememberReduceMotion()` 为 true 且三个 shape 都是 `JustDiaryShapes.small`。

### 1.4 `MotionScheme.expressive()` 局部评估（已回退，默认仍 standard）

- **试用**：仅在 `SearchScreen.timeFilter` 的 chip 行外临时包一层局部 `MaterialTheme(motionScheme = MotionScheme.expressive())`；不动全局 `JustDiaryTheme` 的 `MotionScheme.standard()`。重跑完整 screenshot validate：静态结果与 standard 相同，仍是 6 个预期 shape 差异（0.04–0.08%），无任何额外视觉变化；没有拿到可测量的「视觉/手感收益」证据。
- **数值对照**（Chip 的 `FastSpatial` 来自 `MotionSchemeKeyTokens.FastSpatial`；1.5.0 源码 token：standard `damping=0.9, stiffness=1400`，expressive `damping=0.6, stiffness=800`；按 unit-mass spring 阶跃响应估算）：
  - standard：overshoot ≈ **0.15%**，2% 稳定 ≈ **0.13s**；
  - expressive：overshoot ≈ **9.48%**，2% 稳定 ≈ **0.21s**；
  - expressive 更弹、更慢，和「安静、可预期」的方向冲突，且没有明确 UX 收益。
- **结论：已回退局部作用域，未提交任何 expressive 代码；默认仍为 `MotionScheme.standard()`**。若之后要重新评估，需用真机录屏/帧数据证明收益，再另行提出。

## 2. 新增/更新的测试

- 新 [FilterChipShapesTest.kt](../app/src/test/java/com/cov/justdiary/ui/components/FilterChipShapesTest.kt)（3 tests）：
  1. `normal filter chip shapes are small, full and small`：正常三态分别等于 `JustDiaryShapes.small` / `CircleShape` / `JustDiaryShapes.small`，且 selected 与未选中不同；
  2. `reduce motion filter chip shapes are all small`：reduce 三态全等 `small`；
  3. `remember filter chip shapes honors local reduce motion`：主题内 `LocalReduceMotion=true` → `rememberReduceMotion()` true、`rememberFilterChipShapes()` 全 small。
- [SearchScreenTest.kt](../app/src/test/java/com/cov/justdiary/ui/search/SearchScreenTest.kt) +1：
  `selected time filter remains selected and clicking another chip reports the range` —— `This month` 仍 `assertIsSelected()`，`This week` 仍 `assertIsNotSelected()`；点击 `This week` 只回调 `onTimeKindChange(ThisWeek)`，不改其它语义。
- 现有 `SearchScreenTest`、`DateRangeFieldA11yTest`、`SearchScreen` 相关测试全部保持通过。
- 勾选图标/颜色：代码上未改 `leadingIcon` 与 `FilterChipDefaults.filterChipColors()`；截图证据中选中 chip 的 diff 只出现在四角轮廓（见 §4 的 `inner changed = 0`），勾选图标、文字、容器颜色/内部区域像素不变。
- 结果：**101 suites / 807 tests / 0 failures / 0 errors / 0 skipped**（C2 → C3：+1 suite / +4 tests；`FilterChipShapesTest` 3 + `SearchScreenTest` 1）。全量命令：
  `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain`
  → **BUILD SUCCESSFUL in 25s**（49 executed）；warning 仍 **29**（无新增）。

## 3. 新增 3 张 Search 预览

| preview | 尺寸 / 状态 | 目的 |
|---|---|---|
| `search_screen_font_scale_2` | 360×720，fontScale **2.0**，light，`timeKind=ThisWeek`（选中 `This week`）；真实 `SearchScreen` + 静态结果状态 | 2.0× 标题/搜索框/筛选 chip/摘要/结果卡；给 2.0× 的选中 chip 留足首屏空间（`ThisWeek` 选中；`ThisWeek` 之后的 chip 仍按既有横向滚动被视口边缘截到） |
| `search_screen_empty` | 360×720，1.0×，light，关键词 `quiet` + `timeKind=ThisMonth` 且 `total=0`、`items=[]` | 无结果 EmptyState（`No matching entries` + Clear all filters）；选中 chip 仍在 |
| `search_screen_reduce_motion` | 360×720，1.0×，light，同一 populated state，`PreviewFrame(reduceMotion = true)`；真正 `rememberReduceMotion() == true` | 选中 chip 三态同 8dp 的 reduce 分支（与 `search_screen_light` 的同状态对比：仅该 chip 轮廓不同） |

- 三张均 `locale="en-rUS"`、`dynamicColor=false`、真实 `SearchScreen` + 内存假状态；使用 [C3SearchPreviews.kt](../app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/C3SearchPreviews.kt) 与共享的 `SearchPreviewContent` / `previewSearchState`（`B2ExpandedPreviews.kt` 的 preview helper 仅改可见性与参数；无生产代码影响）。
- `PreviewFrame` 的 reduce 注入只在 screenshotTest 源集，生产 `rememberReduceMotion()` 未变。
- 初始基线在 C3 feature 改动前生成（`c3-search-diff/before/` 的 3 张新图来自旧外观：选中 chip 仍 8dp）；叠加 feature 后再算 before→after。
- 既有 `search_screen_light/dark/wide/high_contrast` 的 PageHeader 字重差异是 C2 已接受项，本轮未再改 PageHeader。

## 4. 截图差异（before → after）

- 参考总数：**31 → 34**（+3 张 C3 Search 预览）；共 5 个 preview 测试类。最终 validate：**34 tests / 0 failures / 0 errors / 0 skipped**（`--rerun-tasks`，BUILD SUCCESSFUL in 17s）。
- 实际差异 **6 张**（4 张旧 Search + 2 张新 Search 变体）；**28 张逐字节未变**（27 张旧图 + 新 `search_screen_reduce_motion`）。无未解释 diff。
- 方法：`ImageChops.difference`（任一通道 ≠0 即计入），pct = changed / (w×h)，bbox `[x0,y0,x1,y1)`。数字见 [diff-stats.json](c3-search-diff/diff-stats.json)；全部哈希见 [preview-hashes.txt](c3-search-diff/preview-hashes.txt)。

| changed preview | 类型 | changed px / % | bbox |
|---|---|---:|---|
| `SearchScreenLightPreview_search_screen_light_e85ce041_0.png` | 旧 Search，选中 `This month` | 1,459 / 0.07% | [572, 380, 907, 468] |
| `SearchScreenDarkPreview_search_screen_dark_a47c197b_0.png` | 旧 Search，选中 `This month` | 1,485 / 0.08% | [572, 380, 907, 468] |
| `SearchScreenHighContrastPreview_search_screen_high_contrast_448a48f7_0.png` | 旧 Search，选中 `This month` | 1,459 / 0.07% | [572, 380, 907, 468] |
| `SearchScreenWidePreview_search_screen_wide_e895f6b0_0.png` | 旧 Search wide，选中 `This month`（840×420） | 942 / 0.04% | [572, 440, 891, 528] |
| `SearchScreenFontScale2Preview_search_screen_font_scale_2_b083d6eb_0.png` | 新 2.0× 基线，选中 `This week` | 1,569 / 0.08% | [374, 414, 804, 505] |
| `SearchScreenEmptyPreview_search_screen_empty_62cb55b4_0.png` | 新 Empty 基线，选中 `This month` | 1,459 / 0.07% | [572, 380, 907, 468] |

- **差异归因**：6 张的 bbox 全部落在唯一被选中的 `FilterChip` 轮廓范围，且**四角轮廓变化**（8dp 圆角 → full 胶囊）；逐张核对 diff 图。选中 chip 的 bbox 内 60% 中心区域（勾选图标、label、容器填充）**changed = 0**；选中颜色（`secondaryContainer` / `onSecondaryContainer`）与勾选图标没有变化。未选中 chip 区域无任何 diff。
- **未变**：`search_screen_reduce_motion`（选中态仍 8dp，before→after SHA 相同）；`date_range_sheet_font_scale_2`、`m3_upgrade_date_range_sheet`（DateRangeSheet 快选 chip 是 selected=false，三态皆 small，按上述无视觉变化）；`m3_upgrade_chips`（不经过 Search helper）；其它所有非 Search 预览（Footprint/Diary/Home/Settings/其它 Upgrade 等）逐字节不变。即：**没有** PageHeader 之外的额外文字/布局/颜色差异，也没有其它页改动。
- **裁切/重叠审查**：逐张查看 before/after/diff 与完整 after；选中 chip 由 8dp 圆角变胶囊后没有越界或与摘要/其它 chip 重叠；搜索框、InputPill、结果卡、EmptyState、2.0× 文案、wide 分栏均无新裁切/重叠；无字体/行高/颜色变化。`search_screen_font_scale_2` 中 `ThisWeek` 之后的 chip 被既有横向滚动视口截在右缘（同 1.0× 的既有滚动行为），不是本轮形变造成的裁切。`search_screen_empty` 的 `No matching entries` 与 `Clear all filters` 完整显示。

## 5. 提交与回滚

- 提交（自 `7cd91a0` 起）：
  - `11d24ff feat(search): adopt shape-morphing filter chips` —— `FilterChipShapes.kt`、SearchScreen/DateRangeSheet 调用点、`FilterChipShapesTest`、`SearchScreenTest` +1、4 张旧 Search reference 更新；
  - `test(search): add search baseline variants` —— `C3SearchPreviews.kt`、`PreviewFrame` reduce 参数、3 张新 reference、C3 证据/本报告、`c-design-direction.md`/`ROADMAP-3.0.md`；
  - 随后 `chore: update refactor state` —— `STATE.md`。
- 回滚：`git revert` 上述两个 C3 commit 即回到 C2 的 31 张基线；C3 不改 DB/备份/权限/依赖/持久化。若只撤回 shape morph：移除 helper 与两个调用点的 `shapes`（及显式 colors/arrangement）并回退 4 张 Search refs 即可；三个新增预览和 reduce 注入是 test-only，可单独回退。
- **未开始 C4**：没有 Home `weekProgress.value` 修复、没有 CTA shape morph、没有 Footprint/Diary/Editor 改动。
