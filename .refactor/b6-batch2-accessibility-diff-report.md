# B6 第二批大字号 / 高对比：截图与差异报告（已人工审查）

- 记录时间：2026-12-27（Asia/Shanghai）；起点：HEAD `092b5ce chore: update refactor state`，工作区干净（18 张 reference 全部通过 validate）。
- 范围：只做无障碍相关改进（大字号防线 / 高对比边界）与证据预览；不做视觉改版，不做性能测量。B6 仍不勾选，第三批性能测量与最终验收待做。
- 截图基线从 **18 张扩到 27 张**：新增 9 张（7 张 `fontScale=2.0` 预览 + 2 张高对比预览）。**原有 18 张 reference 的 SHA-256 全部保持不变**；没有修改任何原有 reference。新预览的初始渲染暴露了下方问题，修复后重新生成并在本节保存 before / after / diff 证据。
- 最终 27 张 reference 全部通过 validate（含 `--rerun-tasks`）。完整最终哈希见 `b6-batch2-diff/preview-hashes.txt`，所有 before/after/diff 副本与哈希见 `b6-batch2-diff/`。

## 1. 新增预览（共 9 张）

| 新预览 | 类型 | 结果 |
|---|---|---|
| `diary_read_font_scale_2`（360×800） | 大字号 2.0×，阅读页长文 + Hero + 待办/列表 | 首次渲染即无裁切 / 重叠，与 initial 基线逐字节相同；保留作防线。 |
| `home_day_panel_font_scale_2`（360×720） | 大字号 2.0×，当日面板长文 + 引用 + 列表 + 顶栏胶囊 | 首次渲染即无裁切 / 重叠（DayPanel header / Today 胶囊 fit）；保留作防线。 |
| `footprint_font_scale_2`（360×2000，2000dp 高） | 大字号 2.0×，真实 `FootprintScreen` 默认 6 卡布局 | 初始 800dp 基线暴露多处裁切（见 §2）；修复后把视口加高到 2000dp，覆盖全部 4 单位高卡；全量人工检查无裁切 / 重叠。 |
| `date_range_sheet_font_scale_2`（360×720） | 大字号 2.0×，真实 `DateRangeSheet` | 初始版第三枚 chip 消失、日期被折行；修复后 3 枚 chip 全见、From/To 上下排列、日期单行。 |
| `home_top_bar_font_scale_2`（360×140） | 2.0×，真实 `HomeTopBar` + 两枚 `AssistPill` | 两枚胶囊都完整显示、未超高 / 未裁切，无需改代码。 |
| `diary_top_bar_font_scale_2`（360×110） | 2.0×，真实 `DiaryTopBar` 多选态（Selected 3） | 标题 / 关闭 / 删除完整，无裁切，无需改代码。 |
| `compact_month_title_font_scale_2`（360×110） | 2.0×，真实 `MonthPinnedHeader`（分栏紧凑标题） | 初始静态风险：34dp 槽装 32sp→44.8dp 大标题会裁；修复后槽高 57dp，标题 / 星期栏完整。 |
| `search_screen_high_contrast`（360×720） | 高对比，真实 `SearchScreen` | 初始只做 DiaryCard；扩展后输入框边框、分隔线、卡片边框加深加粗；无布局类变化（见 §3）。 |
| `footprint_high_contrast`（360×800） | 高对比，真实 `FootprintScreen` | 初始卡片无边界；扩展后全部 Footprint 卡片 + 分隔线有强边界；展示数据用 `totalChars=8,420`（原因见 §4）。 |

## 2. 大字号修复的 before / after 证据

### 2.1 `footprint_font_scale_2`：固定卡高 → 大字号自适应布局

初始 800dp 预览（`b6-batch2-diff/before/FootprintFontScale2Preview_..._0a4f2d60_0.png`）在 fontScale=2 下：

- **Overview**：五列并排时数值 `86,420` 被硬裁成 `86,42(`，`entries / images / places` 被省略号截断；
- **Streak**：两列并排时 `Current / Longest` 被纵向裁切；
- **MonthlyBest**：`Highest average` 后的内容被固定 140dp 切掉，`Feb · avg 5 days` 的 `days` 丢行；
- **Monthly**：12 根柱的数值连成 `1013`，月份标签过密；卡片高度固定 292dp 放不下放大后的行。

修复（仅 ≥1.5× 时启用；1.0× 原布局不动）：

- `footprintCardHeightFor(units, fontScale)`：短卡 140→**380dp**、高卡 292→**540dp**（`FOOTPRINT_LARGE_TEXT_SCALE=1.5f`）；`FootprintCardSlot` 用它替换固定 `heightFor`。
- `OverviewCard` / `OverviewStatGroup`：大字号改 **2 列**（`chunked(2)`，缺位补 `Spacer(weight)`），标签允许 2 行；不再硬挤五列。
- `StreakCard`：大字号把 `Current` / `Longest` 改成上下排列（整行宽度给标签）；`StreakStat` 抽成共用小 composable，数值样式不变。
- `MonthlyCard`：大字号隐藏逐柱数值，改用半速 `calendarSp(11dp)` 的 **数字月轴 10/11/12/1…9**（12 个轴标签全部可见，不再挤成 `1013` 或被截成 `Fe`）；柱仍是 12 个月。4×4 Weekday 的大字号 `showValues` 也关闭（默认 2×4 本就不显示）。
- 正常字号保持原五列概览 / 并列 streak / 完整月份名与逐柱数值；`FootprintCardHeightFor(1f)` 返回原 140 / 292dp，另有单测。

修复后（2000dp 高）完整人工检查：Overview 全部 5 数值 + 标签、Streak 两值 + Current/Longest、Best months 两条、HourAxis 0/6/12/18/24、Weekday 首字母 + `Most: F (18 days)`、Monthly 12 柱 + 数字月轴 + `This month: 7 days` 全部完整，无裁切 / 重叠。`FootprintFontScale2_top800_diff.png` 是与初始 800dp 预览（同取顶部 2200px）的像素差。

### 2.2 `date_range_sheet_font_scale_2`：横向 chip 行 / 并排日期字段

初始预览：

- 3 枚 `FilterChip` 的 Row 超出一行，**`This year` 完全消失**（第三枚被右边界裁掉）；
- 两个日期字段并排，`2026-09-01` 被折成 `2026-0` / `9-01`。

修复：

- chip 行改 `FlowRow`（`Arrangement.spacedBy(Spacing.sm)` 横纵）；正常字号三枚仍一行；大字号第二行显示 `This year`。
- `fontScale >= 1.5` 时 From / To 改上下 `Column`（字段 `fillMaxWidth`），日期保持单行；普通字号仍并排。

修复后预览：3 枚 chip 全部可见，两个日期分别在单行显示，Clear / Apply 完整；无裁切 / 重叠。普通 `m3_upgrade_date_range_sheet` 截图未变。

### 2.3 `compact_month_title`：34dp 槽 → 动态高度

静态证据：`TypeSize.display = 32dp`，2.0× 时 `DynamicTypeMetrics.effectiveMultiplier(32, 2)=1.40` → 44.8dp 字面 + 默认行高 > 34dp 槽。

- 新增 `CalendarLayout.compactMonthTitleHeight(fontScale)`：`≤1×` 仍返回 **34dp**；`>1×` 时 `max(34, ceil(32×multiplier + 12))`（≥1.5× → **57dp**）。
- `HomeScreen` 的分栏 `titleH` 改用该函数（竖屏 `BIG_TITLE_H` 未改）；其余日历行高仍由既有 `flowCellHeightFor` 重算，没有改 `cellH` / `MONTH_ROWS` / morph 常量。
- 新增 `compact_month_title_font_scale_2` 预览：`MonthPinnedHeader` 标题 `September` 与星期栏完整；正常字号仍 34dp（`CalendarLayoutTest` 断言）。

## 3. 高对比度的 before / after

初版高对比预览（`LocalIncreasedContrast=true` + `JustDiaryColors.from(colorScheme,true)`）只有 `DiaryCard` 响应；扩展后新增：

- **分隔线**：新增 `DiaryHorizontalDivider` / `DiaryVerticalDivider`（`DiaryContrast.kt`）。普通 = `outlineVariant` + DividerDefaults.Thickness（1dp），逐项等于旧值；高对比 = `contentBorder`（`onSurfaceVariant`）+ 1.5dp。替换 Settings `RowDivider`、Search 2 处、HomeDayPanel、HomeCalendarLayers、Footprint Overview、Editor 卡片菜单、HomeScreen split 竖分隔线。
- **卡片边界**：`LocationCard` 普通 1dp `outlineVariant` → 高对比 1.5dp `contentBorder`；`DayBlockCard`、`FootprintCardSlot` 普通无描边（保持原外观），高对比时才加 1.5dp `contentBorderStrong` 描边；`DateRangeSheet` 的 `OutlinedCard` 高对比用 1.5dp strong 描边（普通仍 `CardDefaults.outlinedCardBorder()`）；`DiaryCard` 原有逻辑不变。
- **输入 / 胶囊**：新增 `diaryOutlinedTextFieldColors()`，普通直接返回 `OutlinedTextFieldDefaults.colors()`，高对比仅把 focused/unfocused/disabled border 换成 `contentBorder` 系列（error 保持 `error`）；应用到 Search 1 + SettingsScreen 2 + SettingsDialogs 3 个 `OutlinedTextField`。`AssistPill` 的边框普通仍 `outlineVariant` 1dp；高对比 `contentBorder` 1.5dp。`EditorScreen.rememberLocationCardStyle` 的 Canvas 地点卡边框同样跟随。
- **未改**：文字 / 容器 / 光标颜色、图表填充与 track、FilterChip/InputPill 的填充形态、ShareSheet 预览边框等；不盲改所有颜色。

高对比预览差异：

- `search_screen_high_contrast`：46,917 px（**2.39%**），bbox x 0–989 / y 176–1400。变化集中在搜索框边框、分隔线、结果卡边界（`DiaryCard` 既有高对比边界）；文本布局未动。`search_screen_light/dark` 完全不变。
- `footprint_high_contrast`：65,223 px（**2.99%**），bbox x 44–945 / y 187–2199。变化集中在所有 Footprint 卡片的 1.5dp 描边与 Overview 分隔线。**注意**：初始高对比预览用 `totalChars=86,420`，修复后 `totalChars` 改为 `8,420`——因为 1.0× 的旧五列 Overview 在 360dp 预览里会把 `86,420` 硬裁成 `86,42(`（与本批高对比无关的既有问题，见 §4）；因此该 diff 同时包含示例数字变化，不能把它当纯边界 diff。边界变化的视觉审查见 after 图；`SearchScreenHighContrast` 的 diff 是纯高对比边界证据。
- 普通 18 张 reference、所有非高对比新预览**逐字节未变**；说明高对比只改高对比状态、普通状态外观零变化。

## 4. 发现但未在本批修的既有 / 延后风险

1. **普通字号（1.0×）Footprint Overview 五列**：真实大数值（如 `86,420`，共 6 位）在 360dp 的 5 列里本来就会被硬裁（`86,42(`；`entries/images/places` 省略号）。这是新预览发现的既有问题，不是本批引入；修它需要动正常字号布局 / 自动字号，按“不做视觉改版”留到 C。大字号路径已改两列，能完整容纳 86,420；高对比预览为不引入无关裁切使用 8,420。
2. **`CalendarDayGrid` 日号 / 固定行高**：没有改，也没有新增可静态渲染的日格预览。日号走 `calendarSp`（半速），行高由 `flowCellHeightFor` 随 fontScale 重算；但完整月格 / morph / 分栏下仍需 C 阶段在大字号矩阵里验证，不硬改日历几何。
3. **`CalendarWeekdayHeader` 的 26/30dp 固定槽**：`compact_month_title` 预览中半速星期栏在 2.0× 下完整；未改动其常量。
4. **`Dialog` / Snackbar / M3 自带组件** 的大字号 / 高对比未逐项验证；高对比也没有测量对比度数值或真机 TalkBack。
5. 其他已知项：AnchoredMenu 焦点约束、长按多选 / 图片缩放读屏动作、年历 Canvas 标题、TalkBack / 对比度真机测量仍留后续；**B6 第三批（性能测量、最终验收）待做**。

## 5. 新增测试与验证

- **测试：+2 suites / +4 tests → 99 suites / 794 tests / 0 failures / 0 errors / 0 skipped**（从 97 / 790）。
  - 新 `DiaryContrastTest`（1）：`diaryOutlinedTextFieldColors()` 普通 = Material 默认；高对比 focused/unfocused/disabled border 为 `contentBorder` 系列、error 保持 `error`；文字 / 容器 / 光标 / label 保持默认。
  - 新 `GalleryIndicatorFontScaleTest`（1）：`rememberGalleryStyle()` 的 indicator 字号在 1.0× 为 11px、2.0× 按 `DynamicTypeMetrics.effectiveSp(11dp, 2)` 封顶到 19.25px（不是直接 22px）。`rememberGalleryStyle` 从 private 放宽为 internal 供同模块测试。
  - `FootprintScreenTest` +1：`footprintCardHeightFor(units,fontScale)` 正常 140/292dp、1.5×/2× 为 380/540dp。
  - `CalendarLayoutTest` +1：`compactMonthTitleHeight(1f)=34dp`、2.0×/1.5× ≥44.8dp（实际 57dp）。
- 高对比预览验证与 `DiaryContrastTest` 同时存在；普通截图 18 张逐字节不变。
- 全量 `./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 25s**（49 executed）；**99 suites / 794 tests / 0 failures / 0 errors / 0 skipped**。
- 截图 `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 15s**（32 executed）；**27 tests / 0 failures / 0 errors / 0 skipped**；27 张 reference SHA-256 与接受后的清单一致。
- Warning：修正 `CalendarLayout` 的冗余 `.toFloat()` 后回落为与 B5 相同的 **29 条既有 warning**（无新增）；`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0。

## 6. 最终 9 张新 reference 的 SHA-256

| 预览 | SHA-256 |
|---|---|
| `compact_month_title_font_scale_2` | `594a05a53bb0f1f59c8ca82d9b8b5904fdcf459519c05211398763127cb9a4c0` |
| `date_range_sheet_font_scale_2` | `ecf4705416d3538093aab23570eb9ed71ea0220423619458300301b63d4c88c3` |
| `diary_read_font_scale_2` | `c34de0893dc559f3b1a3df25de0539086eb05aa72dfd4ca8c235c72a2609acc9` |
| `diary_top_bar_font_scale_2` | `e23ced5b6f147918afc4a44f7dd814592f286aefc2f5b26ec46f9affaacb4d27` |
| `footprint_font_scale_2` | `5a380b8b54268b7576ed39da14d0c1b0ed66a7e43397782008a6cb83762c5a17` |
| `footprint_high_contrast` | `1a4f399985229ca2bfba757c04f0afa81166813a3249400466521ed841a90e24` |
| `home_day_panel_font_scale_2` | `ef51cce776168b34863220f6e15cbcdbc1feeec477ad148ca1dd9115651adca6` |
| `home_top_bar_font_scale_2` | `19b6c4bccf01412f0776b4a008fc3bbc092fc0eb937f174345cbd9073668eeee` |
| `search_screen_high_contrast` | `469e3b5a90142c352b21e95ee198e11b70b50758ccc7c5ecef135e241be7b239` |

原始 18 张 reference 的 SHA-256 未变（见 `b6-batch2-diff/preview-hashes.txt` 的 `unchanged` 行与基线的对照）。before / after / diff 副本与统计见 `b6-batch2-diff/{before,after,diff}/`、`b6-batch2-diff/diff-stats.json`。**本轮未修改任何原有 reference**；仅新增并迭代了 9 张新预览。
