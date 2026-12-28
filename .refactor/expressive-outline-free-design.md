# Expressive 少描边设计规则与描边审计（设计修订）

- 状态：**已实现并随 3.3.3 / versionCode 32 发布（2026-12-28）。** §3 保留实现前的 3.3.2 审计作为历史清单，§7 记录实际落地、例外保留与验证；本文件与各页规范是实现依据。
- 触发：2026-12-28 用户要求“尽可能少用描边”，并把设置页分区卡片作为参照。当前重点：足迹、搜索、首页，以及各类按钮；同一规则也适用于日记、设置选项和共享导航。
- 母本：[expressive-design-system.md](expressive-design-system.md)。相关页面：[expressive-home-design.md](expressive-home-design.md)、[expressive-search-design.md](expressive-search-design.md)、[expressive-footprint-design.md](expressive-footprint-design.md)、[expressive-diary-design.md](expressive-diary-design.md)、[expressive-settings-design.md](expressive-settings-design.md)。

## 1. 规则

**能用填充、容器色、留白和层级说明关系，就不要画一圈线。**

1. **普通对比度下，卡片、按钮、胶囊、chip、圆形图标按钮、FAB、悬浮底栏、输入框静息态不使用装饰性描边。** 先换成语义填充容器，再用间距/表面层级区分；需要时最多加现有 0–1dp 轻环境阴影。
2. **设置页分区卡片是参照**：`quietCard` 或对应的 `primaryContainer` / `secondaryContainer` / `tertiaryContainer` 色面 + 16dp 间距，普通对比度无描边；安静卡只带 1dp 轻阴影，彩色卡不带阴影。不要反过来把去描边做成更厚的灰边或更重的投影。
3. **描边只表达状态或无障碍必要性**，不表达“这是一个容器”：
   - 高对比模式继续使用 1.5dp 强描边（保留现有 `LocalIncreasedContrast` 约定）。
   - 输入框聚焦：静息无描边；聚焦时允许 2dp `primary` 作为输入焦点线索（搜索框与设置文字字段统一）；错误态用 `error`。
   - 选择状态：复选框/单选框的空心环、选中卡片的状态轮廓、多选圈、今天的圆环、足迹“最近 28 天”的空心日格继续保留；它们有数据或操作含义，不做“去描边”处理。
   - 分隔线、引用左侧竖条、图表基线、列表行间线不是“元件描边”，不在本次清除范围。
4. **不要只删线。** 去掉静息描边后必须检查：
   - 原本靠描边可见的按钮/chip 要补上填充色（例如未选中筛选 chip 用 `surfaceContainerHigh`，不能变成透明无边界）。
   - 原本白纸卡片在彩色页面上的轮廓，改由 `quietCard` 填充 + 1dp 环境阴影/相邻间距承担。
   - 不能缩小触控面积、不能改字号/行高/内边距、不能改变选中/未选中、启用/禁用、错误或高对比语义。
5. **不再引入 Outlined 风格做主要操作。** 主要操作使用 filled / tonal / text 按钮；图标操作使用实心 tonal 圆钮；现有 `PillVariant.Outlined` 不再用于新界面。
6. **不新增点击反馈。** 3.3.1 已全局移除 ripple / 状态层，本次只改静息描边，不改变这一点（母本 §6.1）。

## 2. 设置页参照与目标样式

| 元件 | 普通对比度目标 | 高对比 |
|---|---|---|
| 页面分区卡 / 安静卡 | 无描边；`quietCard` 或语义容器填充；安静卡 1dp 环境阴影、彩色卡 0dp | 1.5dp 强描边 |
| 彩色焦点卡 / 数据卡 | 无描边；使用 `*Container` 角色与 16dp 间距 | 1.5dp 强描边 |
| 内容条目卡（Home / Search / Diary） | 无描边；保留原圆角、内边距和正文排版；安静卡 1dp 轻阴影 | 1.5dp 强描边 |
| 搜索框 | 静息无描边；填色 quiet 容器，保留其内部 primaryContainer 图标块 | 静息 1.5dp 强描边；聚焦仍用主色状态描边 |
| 筛选 / 时间 chips | 选中：现有 `tertiaryContainer` / `primaryContainer` 色面 + check；未选中：`surfaceContainerHigh` 色面；均无描边 | 1.5dp 强描边 |
| 顶栏 / Today / Assist 胶囊 | 使用实心 tonal 填充；无描边；保留 1dp 轻层高 | 1.5dp 强描边 |
| 48dp 圆形图标按钮 | `surfaceContainerHigh` / 激活 `primaryContainer` / 保存 `primary` / 删除 `errorContainer` 填充；无静息描边；保留静态 2dp 阴影 | 1.5dp 强描边 |
| HomeWriteFab | `primaryContainer` 外底 + 48dp 编辑圆章；无描边；保留 2dp 阴影 | 1.5dp 强描边 |
| 悬浮主导航 | `surfaceContainerHigh` 填充 + 现有阴影；无静息外圈描边 | 1.5dp 强描边 |
| DayCover | 渐变/容器填充；无描边 | 纯色容器 + 1.5dp 强描边 |
| 地点卡、编辑纸张、空态卡 | 与内容条目卡同一规则：无描边，保持既有填充/圆角 | 1.5dp 强描边 |
| 选项卡片（设置面板等） | 未选中去掉 1dp 描边，用 `surfaceContainerLow/High` 填充；选中继续保持 `primaryContainer` 和 check，选中状态轮廓可保留 | 1.5dp 强描边 |

## 3. 实现前审计（3.3.2，已于 3.3.3 修复）

以下为普通对比度下实际绘制描边的路径。高对比分支不列出，但实现时必须保留。

### 3.1 卡片与容器

| 位置 | 当前行为 / 代码 | 影响 |
|---|---|---|
| 共享 `DiaryCardShell` / `DiaryCard` / `QuietCard` | `showBorder = true` 默认，普通时画 1dp `contentBorder`（[Components.kt](../app/src/main/java/com/cov/justdiary/ui/components/Components.kt)） | Home DayPanel 条目、Search 结果/历史/开始/状态卡、Diary 阅读条目、编辑器纸张、空日卡、LocationCard 等 |
| 足迹安静的图表卡 | `showBorder = quiet`，三张白色卡享受 1dp 描边（[FootprintCards.kt](../app/src/main/java/com/cov/justdiary/ui/footprint/FootprintCards.kt)）；彩色卡普通无描边 | 足迹页三张图表白卡 |
| 地点卡 | `LocationCard` 显式传普通 1dp `contentBorder`；编辑器内自绘地点卡也有普通 1dp 描边（[LocationCard.kt](../app/src/main/java/com/cov/justdiary/ui/components/LocationCard.kt)、[EditorScreen.kt](../app/src/main/java/com/cov/justdiary/ui/diary/EditorScreen.kt)） | 阅读、编辑、首页预览中的地点卡 |
| DayCover | 普通对比度 1dp 描边（[DayCover.kt](../app/src/main/java/com/cov/justdiary/ui/diary/DayCover.kt)） | 日记日期封面 |
| 搜索字段 | 静息 1dp、聚焦 2dp `primary`（[SearchScreen.kt](../app/src/main/java/com/cov/justdiary/ui/search/SearchScreen.kt)） | 搜索页的输入框 |
| 搜索筛选卡/结果卡 | 通过 `QuietCard` / `DiaryCard` 继承 1dp 描边 | 时间筛选、最近搜索、开始引导、结果、空/错/加载/准备状态 |
| 日期范围面板字段 | `OutlinedCard` 的默认描边（[DateRangeSheet.kt](../app/src/main/java/com/cov/justdiary/ui/components/DateRangeSheet.kt)） | 搜索自定义日期字段（作为可点击字段） |
| 设置选项卡 | 未选中 1dp、选中 2dp 主色淡描边（[SettingsDialogs.kt](../app/src/main/java/com/cov/justdiary/ui/settings/SettingsDialogs.kt)） | 主题/语言/周起始等选择面板；与“设置页卡片参照”不一致 |

### 3.2 按钮、胶囊与导航

| 位置 | 当前行为 / 代码 | 影响 |
|---|---|---|
| `AssistPill` tonal | 代码仍为 Tonal 传 1dp `contentBorder`（[Components.kt](../app/src/main/java/com/cov/justdiary/ui/components/Components.kt)） | 首页年份/今天胶囊、宽屏 DayPanel Today |
| HomeWriteFab | 普通 1dp `contentBorder`（[HomeWriteFab.kt](../app/src/main/java/com/cov/justdiary/ui/components/HomeWriteFab.kt)） | 首页悬浮写作入口 |
| Diary 顶栏按钮 | 除保存外，圆形动作按钮与写日记胶囊有普通 1dp 描边（[DiaryTopBar.kt](../app/src/main/java/com/cov/justdiary/ui/diary/DiaryTopBar.kt)） | 日记阅读/多选/编辑顶栏 |
| 筛选 chip | `FilterChipOption` 使用 Material 默认静息轮廓（[Components.kt](../app/src/main/java/com/cov/justdiary/ui/components/Components.kt)） | 搜索时间筛选、日期范围快捷 chip |
| 悬浮主导航 | 普通 1dp `outlineVariant.copy(alpha = .28f)` 外圈（[ExpressiveNavigationBar.kt](../app/src/main/java/com/cov/justdiary/ui/root/ExpressiveNavigationBar.kt)） | 所有主 Tab 的底栏 |

### 3.3 保留不动的功能线

- 多选态卡片 2dp `primary` 轮廓、选择圆、未选中复选框/单选框、日历“今天”圆环、足迹最近 28 天空心日格、文字光标/下划线、引用竖条、各处分隔线与错误/焦点状态。
- 高对比下所有现有的 1.5dp 强描边。
- 底部导航和 FAB 的阴影是层高，不是描边；保留。

## 4. 逐页修订要点

- **首页**：DayPanel 条目与其内地点卡去普通描边；年份/今天胶囊和宽屏 Today 去描边；HomeWriteFab 去描边；底栏组件统一去普通外圈。卡片以填充色 + 16dp 间距 + 0–1dp 环境阴影区分。年视图遮挡问题另见 issue，不在本规则内偷偷改年历几何。
- **搜索**：搜索框静息无描边（聚焦 2dp primary 保留），结果卡/状态卡/筛选卡去描边；未选中的时间/日期 chips 由透明+轮廓改为 `surfaceContainerHigh` 填充，选中继续使用既有容器与 check；结果卡用 `quietCard` + 1dp 轻阴影，不靠描边。
- **足迹**：三张安静图表卡去普通描边，保持白卡 1dp 阴影；焦点/彩色卡保持已有容器色；保留 28 天空心日格和“今天”等有语义的线。
- **日记**：阅读条目、编辑纸张、DayCover、地点卡与顶栏圆钮/写日记胶囊去普通描边；保留文本选中态与高对比描边。编辑正文布局、输入几何、IME、格式栏动作不变。
- **设置**：分区卡片和安静卡已经是本标准参照，不加描边；只清理主题/语言等选择面板中未选中选项的 1dp 描边，以及同步顶栏/底栏的普通描边。表单输入静息无描边、聚焦沿用现有主色状态描边，与搜索框统一。
- **共享组件**：`DiaryCardShell`、`QuietCard`、`FootprintCardSlot`、`LocationCard`、`AssistPill`、`FilterChipOption`、`SearchField`、`DayCover`、`DiaryTopBar`、`ExpressiveNavigationBar` 的普通分支默认无描边；高对比分支保持。不要改写各页面自己的圆角、padding 或文本排版。

## 5. 实现边界与验收

- 先改共享外壳的普通分支，再改各处显式传入的 `BorderStroke` 与 `OutlinedCard`/默认 FilterChip 边框；逐个确认没有把高对比分支一起删掉。
- 去描边后如果元素“消失”，补语义填充或 0–1dp 环境阴影，不要把透明按钮直接裸露在背景上；不要把 1dp 描边简单换成 2dp 阴影。
- 不加新文案、图标、token、数据字段或字体；不改尺寸/间距/点击范围；不恢复 ripple / 状态层；不改首页三态 morph 或日记编辑器内部行为。
- 截图/测试需覆盖浅色、深色、高对比、2×、宽屏、搜索紧凑/宽、足迹空态等；高对比截图仍能看到强描边。视觉验收时重点看：无描边后卡片层次是否仍够清楚，搜索 chip 未选中态是否可辨，焦点/选中是否仍有非颜色线索。
- 设计定稿后已落代码；3.3.3 完成并发布，各页 `docs/screens/*.md`、`.refactor` 状态、截图基线与 `STATE` 均已同步。HTML/CSS 设计源与 PNG 已于 2026-12-28 按 3.3.3 实现重新同步，不再是旧描边样张；图稿仍是概念样张，不是 app 资源或像素基线。

## 6. 与首页年视图 issue 的关系

年视图底部三个迷你月被悬浮底栏遮挡，是**布局/几何问题**，不是描边问题；见 [issue #39](https://github.com/SeanCSLegion/JustGDiary/issues/39)。3.3.3 以独立实现修复：`yearAreaHeight` 扣除 `LocalBottomDockClearance`，`YearLayer` / `YearCanvas`、morph 目标、缩放锚点与年页位移共用同一有效高度；极矮窗口使用可读高度 + 年视图滚动回退。该 issue 不要求把年历整体改成无描边。

## 7. 实现记录（3.3.3，2026-12-28）

- **共享组件**：`DiaryCardShell` 普通分支默认无静息描边，仅保留显式状态描边与高对比 1.5dp 强描边；`DiaryCard` / `QuietCard` 以语义填充 + 1dp 轻环境阴影表达安静纸卡（彩色/焦点卡传 0dp）。`AssistPill` 各变体普通无描边、保留静态 1dp 层高，`PillVariant.Outlined` 改为 `surfaceContainerHigh` 填充；`FilterChipOption` 未选中用 `surfaceContainerHigh` 填充、普通/选中均无描边；`InputPill` 与 `HomeWriteFab` 普通无描边。高对比分支全部保留 1.5dp 强描边。
- **各页**：首页 DayPanel 条目/地点卡、搜索筛选卡/结果/历史/状态卡与最近搜索胶囊、日期面板字段、足迹三张白色图表卡、日记阅读条目/空日/编辑纸张/地点卡/顶栏圆钮与写作胶囊、DayCover、设置选择面板未选中选项与设置文字字段均按规则收敛。搜索框静息无描边、聚焦 2dp `primary`；设置文字字段静息无描边、聚焦 2dp `primary`、高对比（含禁用）1.5dp 强描边；`ExpressiveNavigationBar` 去掉普通外圈。选中卡 2dp 轮廓、多选/复选/单选圈、日历今天圆环、足迹 28 天空心日格、分隔线/引用竖线等有语义的线全部保留。
- **未改范围**：圆角、内边距、字号、正文排版、触控区、首页三态状态机、morph 时长（600ms）与曲线、数据模型、权限、备份、搜索语义、FTS/分页；未新增 ripple / 按压状态层。
- **测试与截图**：新增 `OutlineFreeTest`（安静卡无描边/高对比强描边、未选中 chip 填充、搜索框静息/聚焦像素断言）、`HomeYearDockLayoutTest`（真实覆盖层底栏下的 12 月矩形、320dp / 500×600 小窗口 / 2× / 极矮窗口滚动回退）、`CalendarLayoutTest` 与 `CalendarMorphTest` 有效高度/目标矩形/锚点断言；截图新增 `home_year_dock_{light,dark,font_scale_2,320}`、`dialog_settings_option_{light,dark,high_contrast}`、`location_card_{light,high_contrast}`，并更新所有受影响的浅/深/高对比/2×/宽屏/搜索/足迹/日记/设置/导航基线后逐张审查。
- **图稿边界**：`design-proposal` 的 HTML/CSS 与全部 PNG 已于 2026-12-28 按 3.3.3 实现重新渲染同步：普通静息描边移除、未选中 chip/选项改用填充、安静卡保留 1dp 轻阴影、焦点/选择/高对比/数据线保留，首页年历按底栏上方有效高度重写。图稿仍是概念样张，不是 app 资源或像素基线；真实像素基线以 `app/src/screenshotTestDefaultDebug/reference/` 为准，行为以 `docs/screens/*.md`、本文件与当前实现为准。
