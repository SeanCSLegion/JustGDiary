# 3.0.0 后待发布修复：QuickWriteFab 真正悬浮（compact and floating）

> 后续变更（2026-12-27）：首页/日记 Expressive 实现将 QuickWriteFab 重命名为仅首页的 [HomeWriteFab.kt](../app/src/main/java/com/cov/justdiary/ui/components/HomeWriteFab.kt) 并移除日记路由调用；原 `QuickWriteFabTest` 由 [HomeWriteFabTest.kt](../app/src/test/java/com/cov/justdiary/ui/components/HomeWriteFabTest.kt) 接替。本报告中的旧名称保留为当时记录，下列路径已指向当前对应文件。

- 记录时间：2026-12-27（Asia/Shanghai）
- 开工基线：`git log -3` → HEAD `dab3483 chore: update refactor state`（其下 `35ac9f7 docs: record successful 3.0.0 automated publish`、`772895b chore(release): 3.0.0`）；`git status --short --branch` → `## main...origin/main`，工作区干净。最新发布仍为 **3.0.0 / v3.0.0**。
- 范围：只修复 QuickWriteFab 的悬浮布局与对应回归测试、reference、文档。不改版本号、不打 tag、不打包、不上传或发布；这是 3.0.0 之后的待发布修复。
- 不改：QuickWriteFab 的图标 / 短标签 / 主题色 / `JustDiaryShapes.large` / `JustDiaryElevation.floating` / ≥48dp / reduce-motion / 无障碍语义；月/周/分栏/阅读、年/历史/未来/morph/编辑/多选/搜索/IME 的显示状态规则；目标日期、one-shot `startInWrite`、QuickWrite 直达编辑、普通入口仍进阅读；Home 日历几何、morph 数学、DiaryPageViewModel 行为。

## 1. 复现与根因

### 1.1 三个入口与变体

- 复现入口：首页月视图（`home_month_light`）、首页周视图（`home_week_light`）、日记页阅读模式（`diary_read_light`）；并核对宽屏阅读（`diary_read_wide`）、首页宽屏分栏（`home_split_wide`）、`fontScale=2.0`（`home_month_font_scale_2` / `diary_read_font_scale_2`）、高对比（`home_month_high_contrast` / `diary_read_high_contrast`）、深色（`home_month_dark` / `diary_read_dark`）与 reduce-motion（`home_month_reduce_motion`）。
- 修复前这 12 张含 FAB 的图都出现同一个视觉问题：底部有一整条横贯内容区的空白带，内容在该带子的上沿被硬裁切，FAB 坐在空白带里，看起来像“按钮占了整整一行”。因此旧的 52 张截图 validate 通过并不能证明视觉效果正确——旧 reference 本身记录了这个错误外观。
- 原有测试只断言 FAB 存在、可点击、≥48dp、label 与显示策略，没有约束按钮的真实边界、内容视口高度或“整行 band”是否被占用。

### 1.2 修复前按钮实际边界

在 360×800dp、2.75× 渲染的 reference 上直接量取：

| 场景 | 按钮实际宽×高 | 右边缘距内容区 | 底边距内容区 | 结论 |
|---|---:|---:|---:|---|
| 首页月/周、阅读页（1.0×） | 约 **176×56dp**（`x=463..945`, `y=2002..2155` px） | **16dp** | **16dp** | 仅图标 + “Continue writing” 内容宽度，位于右下角 |
| 首页月/阅读页（2.0×） | 约 **244×56dp**（标签变宽） | **16dp** | **16dp** | 仍显著小于 360dp 屏宽（约 67.8%），label 完整 |
| 首页分栏 / 阅读宽屏（840×420dp） | 约 **176×56dp** | **16dp** | **16dp** | 位于内容区右下角 |

- 结论：**按钮本身不是全宽**（360dp 屏宽下 1.0× 约占 48.9%，2.0× 约占 67.8%），确实是“图标 + 文字”的自有宽度；它不在普通 Row/Column 布局流里占位，按钮和父容器也没有对按钮使用 `fillMaxWidth`、`weight` 或 `matchParentSize`。调用点用 `Box` 的 `align(Alignment.BottomEnd)` 放置，再加 `end=16dp, bottom=16dp`。
- 修复前真正占满一整行的是**调用点为 FAB 预留的滚动视口 band**：在 360×800dp 下为 `clearance = 56 + 16 + 16 = 88dp`。内容视口底边因此从 800dp 被抬到 **712dp**，从 712dp 到 800dp 的整条屏幕宽度都变成空白占位；阅读、周/分栏的列表在 712dp 处被裁切，月历在 712dp 处停止绘制。

### 1.3 根因（修复前基线文件、行号、现象）

1. [DiaryReadScreen.kt](../app/src/main/java/com/cov/justdiary/ui/diary/DiaryReadScreen.kt) 基线约 247–263 行：`quickWriteBand = QuickWriteFabDefaults.clearance(fabHeight)`，随后把 `quickWriteBand` 直接作为 `LazyColumn` 的 `Modifier.padding(bottom = ...)`。`padding` 在 `LazyColumn` 的 **viewport 外**，所以整条列表视口被缩短 88dp，内容被裁在带子上沿；不是只增加尾部滚动留白。
2. [HomeScreen.kt](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt) 基线约 657–659、896 行：竖屏月流计算 `monthViewportH = viewportH - quickWriteContentClearance` 并传给 `MonthFlow(viewportH = monthViewportH)`。月历内容层高度被减 88dp，底部 88dp 成为空白带。
3. [HomeDayPanel.kt](../app/src/main/java/com/cov/justdiary/ui/home/HomeDayPanel.kt) 基线约 185–193 行：滚动 `Box` 采用 `fillMaxSize().padding(bottom = bottomContentPadding).verticalScroll(...)`。这个 `padding` 在滚动容器外，缩短周视图当日面板与宽屏分栏右栏的视口；首页周/分栏 FAB 坐在形成的全宽底带中。
4. [HomeWriteFab.kt](../app/src/main/java/com/cov/justdiary/ui/components/HomeWriteFab.kt)（当时名 `QuickWriteFab.kt`）本身没有全宽约束；实际样式与尺寸正常。根因是调用点把“安全区让位”做成了**视口占位 band**，不是按钮/父 Row 的 `fillMaxWidth` 或 `weight`。

## 2. 修复

### 2.1 实现

- [DiaryReadScreen.kt:248-273](../app/src/main/java/com/cov/justdiary/ui/diary/DiaryReadScreen.kt#L248-L273)：移除 `LazyColumn` 的 `.padding(bottom = quickWriteBand)`，恢复列表视口铺满内容区；把 FAB 让位改为 `contentPadding.bottom = 32.dp + clearance`（保留原有 32dp 列表底部留白，再追加 FAB 高度 + 16dp 底距 + 16dp 内容间距）。列表可滚到 FAB 背后，滚到底时最后一条内容 / 写日记 CTA 会完整停在 FAB 上方。
- [HomeScreen.kt:656,891-896](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L656-L896)：删除 `monthViewportH`；`MonthFlow(viewportH = viewportH)` 恢复完整日历内容视口。`MonthFlow` 的 `bottomInset = quickWriteContentClearance.value` 只放宽滚动末端，不改 `rowH` / cell / `restOffset` / morph 数学。分栏左栏仍用完整视口，右栏 `DayPanel` 处理尾部留白。
- [HomeDayPanel.kt:187-194](../app/src/main/java/com/cov/justdiary/ui/home/HomeDayPanel.kt#L187-L194)：移除 `verticalScroll` 之前的视口 padding，改为滚动内容内部的 `.padding(bottom = bottomContentPadding)`。周视图与分栏右栏因此保持完整高度视口，同时末尾留白保留，最后内容 / CTA 可滚到 FAB 上方。[HomeCalendarLayers.kt](../app/src/main/java/com/cov/justdiary/ui/home/HomeCalendarLayers.kt) 的 `WeekLayer` / `DayContentBlock` 参数传递未改。
- [MonthFlow.kt:44-45,376-382](../app/src/main/java/com/cov/justdiary/ui/home/MonthFlow.kt#L44-L45)：只增加 `HomeMonthContentViewportTestTag` 测试定位标签，供布局测试核对视口；没有改几何、滚动或 morph 代码。
- 当时的 `QuickWriteFab.kt`（现 [HomeWriteFab.kt](../app/src/main/java/com/cov/justdiary/ui/components/HomeWriteFab.kt)）**未改**：编辑图标（`contentDescription=null`）、短标签、`primaryContainer / onPrimaryContainer`、`JustDiaryShapes.large`、`JustDiaryElevation.floating`、M3 ≥48dp、reduce-motion、语义与测试标签全部保持；后续首页 Expressive 实现才更新其外观并改为 HomeWriteFab。
- [HomeScreen.kt:1116-1147](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L1116-L1147)：FAB 仍用 `BoxWithConstraints` 内 `align(Alignment.BottomEnd)` + `end/bottom` 16dp；没有 `fillMaxWidth` / `weight`。首页 Snackbar 仍通过 `snackbarBottomPadding(fabHeight)` 上移到 FAB 上方；父层 `Scaffold` 的底部导航 / 系统栏 innerPadding 未改。日记页外层 `WindowInsets.safeDrawing` 与 `.imePadding()` 保留，IME 可见时 FAB 继续隐藏。

### 2.2 安全距离保留

- 按钮自身：右/下各 16dp；位于内容区（RootScreen 的 Scaffold innerPadding / DiaryPageScreen 的 safeDrawing）内，不被底部导航或系统栏覆盖。
- 阅读列表：原有底部 `contentPadding = 32dp` 保留，再追加 `clearance`；`Page` 底部留白、IME padding 与 Snackbar 顶部规则未改。
- 首页周 / 分栏当日面板：原有 `horizontal=16dp, vertical=8dp` 与末尾 `Spacer(8dp)` 保留，追加 `clearance` 作为可滚动尾部内边距。
- 首页月流：视口恢复完整；`bottomInset` 只在滚动末端增加可滚动量；没有削减原有的行高 / 几何。
- 首页 Snackbar：`snackbarBottomPadding` 保留，仍在 FAB 上方；无 FAB 时仍保持原 `.padding(16.dp)`。
- 显示规则、目标日期、one-shot、QuickWrite / 普通入口语义均未改；`QuickWriteFab.kt` 无改动。

## 3. 回归防线与验证

### 3.1 新增布局测试（5 个）

| 套件 | 测试 | 断言 |
|---|---|---|
| [HomeWriteFabTest.kt](../app/src/test/java/com/cov/justdiary/ui/components/HomeWriteFabTest.kt)（当时为 `QuickWriteFabTest.kt`） | `fab stays content-sized and anchored to the bottom end with safe margins` | 在 360×800 容器中以 BottomEnd + 16dp 放 FAB；按钮宽度 < 屏宽 70%，右/底边距 16dp（容差 1dp），高度 ≥48dp |
| [HomeQuickWriteFabTest.kt](../app/src/test/java/com/cov/justdiary/ui/home/HomeQuickWriteFabTest.kt) | `month fab floats over the full calendar content without a reserved band` | 月视图 FAB 紧凑 / 右底距 16dp / ≥48dp；月流内容视口底边 ≥ 根容器底边 − 1dp |
| 同上 | `week fab floats over the full day panel viewport without a reserved band` | 周视图 FAB 同边界；`DayPanel` 滚动视口铺到内容区底部 |
| 同上 | `wide split fab floats over the full day panel without a reserved band` | 840×420 宽屏分栏 FAB 同边界；右栏滚动视口铺到底部 |
| [DiaryReadScreenTest.kt](../app/src/test/java/com/cov/justdiary/ui/diary/DiaryReadScreenTest.kt) | `quick write fab floats compactly over the full-height reading list` | 阅读列表 FAB 紧凑 / 右底距 16dp / ≥48dp；`LazyColumn` 视口铺到底部 |

旧实现反向验证（临时改动后已全部还原，未进入提交）：

- 临时给 `QuickWriteFab` 加 `fillMaxWidth()`：三个套件共 **5 个**新布局用例失败（宽度 / 边界断言拦截全宽）。
- 仅恢复旧的视口 band（保持按钮紧凑）：月、周、分栏、阅读共 **4 个**视口断言失败；例如月视图视口底为 **712dp**、内容区底为 **800dp**，正好是 88dp 的旧 band。探针确认这些测试确实能抓住本次视觉 bug。

### 3.2 命令结果

- `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL**；**108 suites / 837 tests / 0 failures / 0 errors / 0 skipped**（原 832 + 新增 5；suite 数仍为 108）。
- `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` → **BUILD SUCCESSFUL**；**9 suites / 52 tests / 0 failures / 0 errors / 0 skipped（52/52）**。
- `python3 tools/verify_docs.py` → PASS；`git diff --check` → 0。

## 4. 截图 before / after / diff 与哈希

### 4.1 范围

- 更新前：工作区 52 张 reference（逐一复制到 `.refactor/quick-write-fab-fix-diff/before/`）。
- 更新后：52 张 reference（与 `.refactor/quick-write-fab-fix-diff/after/` 逐字节一致），**12 张更新、40 张逐字节不变，无新增、无缺失**。
- 12 张变化全部是含 FAB 的图：`home_month_*` 5 张、`home_split_wide`、`home_week_light`、`diary_read_*` 5 张。变化区域只在原底部 band（约 `y=712..800dp` 的图像范围）；按钮像素位置、尺寸、颜色、圆角、阴影和 label 不变。其它 40 张（Settings / Search / Footprint / Editor / HomeDayPanel / 顶栏 / 格式栏 / Sheet / Smoke / M3 Upgrade 等）逐字节不变。
- 逐张检查：light / dark / high-contrast / fontScale 2.0 / reduce-motion / week / split-wide / read-wide。FAB 均完整可见，无按钮裁切、无底部导航或系统栏遮挡、label 无截断；滚动内容按“真正悬浮”的预期从按钮下方经过，月历 / 周视图 / 阅读列表不再有整条空白带。底部安全留白仍然保留，滚到底时最后内容可避开 FAB。

### 4.2 变化像素

| 图片（preview） | 变化像素 | 占比 | bbox (px) |
|---|---:|---:|---|
| `HomeMonthLightPreview_home_month_light` | 11,325 | 0.52% | `[0,1959,990,2179]` |
| `HomeMonthDarkPreview_home_month_dark` | 11,326 | 0.52% | `[0,1959,990,2179]` |
| `HomeMonthHighContrastPreview_home_month_high_contrast` | 11,325 | 0.52% | `[0,1959,990,2179]` |
| `HomeMonthFontScale2Preview_home_month_font_scale_2` | 344 | 0.02% | `[922,2120,955,2154]` |
| `HomeMonthReduceMotionPreview_home_month_reduce_motion` | 11,325 | 0.52% | `[0,1959,990,2179]` |
| `HomeSplitWidePreview_home_split_wide` | 191,994 | 7.20% | `[1109,911,2266,1155]` |
| `HomeWeekLightPreview_home_week_light` | 83,416 | 3.83% | `[44,1958,946,2144]` |
| `DiaryReadLightPreview_diary_read_light` | 145,706 | 6.69% | `[44,1958,946,2200]` |
| `DiaryReadDarkPreview_diary_read_dark` | 145,719 | 6.69% | `[44,1958,946,2200]` |
| `DiaryReadHighContrastPreview_diary_read_high_contrast` | 145,708 | 6.69% | `[44,1958,946,2200]` |
| `DiaryReadFontScale2Preview_diary_read_font_scale_2` | 116,909 | 5.37% | `[44,1958,946,2200]` |
| `DiaryReadWidePreview_diary_read_wide` | 397,014 | 14.88% | `[248,913,2063,1155]` |

### 4.3 12 张变化的 SHA-256

| 文件 | before SHA-256 | after SHA-256 |
|---|---|---|
| `DiaryReadDarkPreview_diary_read_dark_36939001_0.png` | `059b6a40c8d52fb1376a5da0f3608ba372e6a0cbe3eb907db2a580d5827c2e0b` | `fb3603fcd5044594213268ee8f06cbcafae21e1c8e34e03af18569e811a9eef0` |
| `DiaryReadFontScale2Preview_diary_read_font_scale_2_73c5ec9a_0.png` | `fd333af5aea4a124988242d162bac4e3fefbcaa21c7d101931ce5c38ecf666b2` | `97ea9192b0f8b74a034f1c55a90ed58fbb9ca4bc111d4e335d38db436b0fe796` |
| `DiaryReadHighContrastPreview_diary_read_high_contrast_d6b28032_0.png` | `e1f6e0dba00595a7030a59267af97fe0cb501767cc14bcce432b1b7ba72e59c4` | `fdf1abf686950f98c5f49f2331e540f3de42d65fecda771cfd959064482cf50c` |
| `DiaryReadLightPreview_diary_read_light_edebe35a_0.png` | `2d8efeede8d6b4ae0fedc6416c8d9ed2294907b54ffe1b09e3910fee00e9ab5f` | `db206601d7f01670c5f2ace85e9464d2dad6f5d083b8b5390a2bcf15b4367a24` |
| `DiaryReadWidePreview_diary_read_wide_5fde7f46_0.png` | `6421f1ca2532e54a90473005bca4a32822c192d27b3715bb3b7309c5e9580047` | `5ca10dc3808a0f85105f0b92cf014ff11b0d56274ab45d30e53a87bcc2dab9fa` |
| `HomeMonthDarkPreview_home_month_dark_633fb0fb_0.png` | `a6f8ee8893554c553d0ce905d51976332f02dca78cb5a200631d9101188e27d9` | `333ae9f87adb8ee1fd6d331adab9875956ab2106cb7e88d2f8fedf05e230d22b` |
| `HomeMonthFontScale2Preview_home_month_font_scale_2_0e0246de_0.png` | `5f8eceb84bd19500c2c70bb072121d26b006e7766407258922f39dfd070a24f7` | `ad2d613a3f0de6ecd4a6a8e0ecb3aab04b2bfe3597e7cc88d1fb94c87fce1dbf` |
| `HomeMonthHighContrastPreview_home_month_high_contrast_5cf4bb68_0.png` | `4f5192767ee73f09f9eaac1f8f4d8dbf938ed66b342464f40a9adaed4da07c54` | `332d423c17b1f73243c9defbf20a11a51dee0d9c974f659efeaad8bf1bc88ddb` |
| `HomeMonthLightPreview_home_month_light_7541dab1_0.png` | `e958b8edd9afbd7a2265db7895127d48426af83485a44030df1cc2903d863517` | `97d26a488e83aca9d5520c9a0f79007ab40ae2351e8bb8fe60733fb6e5161d94` |
| `HomeMonthReduceMotionPreview_home_month_reduce_motion_868c17db_0.png` | `e958b8edd9afbd7a2265db7895127d48426af83485a44030df1cc2903d863517` | `97d26a488e83aca9d5520c9a0f79007ab40ae2351e8bb8fe60733fb6e5161d94` |
| `HomeSplitWidePreview_home_split_wide_0481b315_0.png` | `bc610ecf4f0d8a49cd5f046f6c047be10e7939f9d0c6a1e9da11973bd577920d` | `194585eac54bf9489b6aa353dc32359927eeda3f0e7b0b6297c407cbd1c95e58` |
| `HomeWeekLightPreview_home_week_light_6cb5812f_0.png` | `e856f0565ab3f1e5339d39c24cb7add60a7d0333c5d41c49580dcb8d1d7732e6` | `ed3760f83404fc236bea745bb071aee9401a27691f9f6e4c7fc0fe2977849b49` |

### 4.4 证据目录

- [quick-write-fab-fix-diff/before/](quick-write-fab-fix-diff/before/)（52）、[after/](quick-write-fab-fix-diff/after/)（52，与工作区 reference 逐字节一致）、[diff/](quick-write-fab-fix-diff/diff/)（12 张差异可视化）。
- [diff-stats.json](quick-write-fab-fix-diff/diff-stats.json)：before/after 计数、changed 清单、逐图 changed/pct/bbox。
- [preview-hashes.txt](quick-write-fab-fix-diff/preview-hashes.txt)：52 行 `status / before SHA-256 / after SHA-256 / filename`。
- [before-sha256.txt](quick-write-fab-fix-diff/before-sha256.txt)、[after-sha256.txt](quick-write-fab-fix-diff/after-sha256.txt)、[diff-sha256.txt](quick-write-fab-fix-diff/diff-sha256.txt)、[reference-after-sha256.txt](quick-write-fab-fix-diff/reference-after-sha256.txt)、[SHA256SUMS.txt](quick-write-fab-fix-diff/SHA256SUMS.txt)。
- reference manifest SHA-256（`reference-after-sha256.txt`）：`14f99cb613165b805107be4e06feecda2d890b1c6e80fced2d218fbd66f22189`；证据总 manifest SHA-256（`SHA256SUMS.txt`）：`74d796dc8298fcbb0e8fd8db498f6ce8458b8b0ba7556948f481df57eb486f48`。

## 5. 文档、提交与回滚

- 更新：`docs/screens/home.md`、`docs/screens/diary.md`；[c6-6-quick-write-fab-report.md](c6-6-quick-write-fab-report.md) 增补修正说明；[ROADMAP-3.0.md](ROADMAP-3.0.md) 记录本次 3.0.0 后待发布修复；本报告与证据；`STATE.md` 按仓库惯例单独提交。
- 提交：`fix(quick-write): make quick write button compact and floating`（实现、测试、12 张 reference、报告/证据、相关文档与 ROADMAP）；随后 `chore: update refactor state`（仅 STATE，写实际 fix commit 哈希）。
- 回滚：revert 本次 fix 提交（及后续 state 文档提交）即回到 `dab3483`；无 schema、依赖、数据或版本变更。未修改 `version.properties`、未打 tag、未打包或上传。
