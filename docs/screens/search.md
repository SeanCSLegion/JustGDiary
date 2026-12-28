# 搜索

界面和状态位于 `ui/search/`；筛选模型、查询构造和 SQL 位于 `data/`，索引由 `service/` 与仓库维护。

输入关键词后需提交才查询：输入只更新输入框，键盘搜索/完成键才提交关键词并立即查询。多个已提交关键词是 AND；时间筛选选择后立即查询，自定义范围在面板中确定或快捷选择后生效。最近搜索只保存已提交关键词，去重、最新在前、最多 10 条，点击立即查询，只能全部清除。结果按日记日期聚合，正文文本参与 FTS、地点卡不参与；新查询先取消上一次查询任务，旧结果不会覆盖新条件，分页沿用 offset/append 语义。

## Expressive 外衣

- **SearchHero → 紧凑搜索模式**：紧凑单列下，只有没有生效条件、搜索框为空、搜索框未聚焦且字体倍率低于 1.5 时显示全宽渐变 Hero（搜索图标品牌 pill + `JUSTDIARY`、64sp 标题、`search_tagline`、PageSun）。展开态 Hero 直接使用共享 `PageHeroContent` 的自然高度（与设置 / 足迹同源，3.3.2 起不再单独写死 228dp / 额外叠 inset）；搜索框完整位于 Hero 下方并与 Hero 底边保持 16dp，不再压住渐变底边。聚焦、输入未提交文字、有生效条件、字体倍率 ≥ 1.5 或宽屏时收紧为渐变顶栏：搜索框完整位于栏内（上下留白 4dp / 14dp），隐藏标题、品牌 pill、支持句与 PageSun，但页面标题保留 heading 语义。输入框非空时即使失焦也保持紧凑；搜索框始终是同一个字段节点，输入与焦点在收放时保留。
- **Hero 动效**：展开 / 紧凑切换时，渐变高度、搜索框位置与 Hero 内容（品牌 pill、标题、支持句、PageSun）同步在约 220ms 内收放 / 淡入淡出；Hero 内容由渐变容器裁剪，设置 / 足迹 / 搜索首次真正露出 Hero 时播放一次 PageSun 入场，同一页面内反复聚焦 / 清空 / 切换紧凑态不重播。reduce-motion 下直接落位。
- **顶部间距**：搜索框、时间筛选卡、搜索区域（开始 / 历史引导、结果标题行与结果列表）是三个顶层块，相邻块之间统一 **16dp**（设置页分区间距）。展开态为 Hero底 → 16dp → 搜索框 → 16dp → 筛选卡 → 16dp → 搜索区域；紧凑态为顶栏底 → 搜索框(栏内) → 16dp → 筛选卡 → 16dp → 搜索区域。结果 / 历史 / 状态卡列表内部同样使用 16dp 间距；列表自身不再叠加 8dp 顶部 padding。
- **宽屏**：仍由 `AdaptiveLayout.splitsMasterDetail` 决定；顶部全宽渐变 bar（28sp/900 标题 + 同一个搜索框），下方左栏固定 **320dp** 且只放筛选卡，结果标题行、计数、结果卡与状态卡都在右栏。无条件时历史与开始引导仍在右栏。
- **筛选卡与条件**：28dp quiet 卡（普通对比度无描边 + 1dp 轻环境阴影，高对比 1.5dp 强描边）内是全部时间 / 本周 / 本月 / 今年 / 自定义时间 chip（3.3.3 起选中为 tertiaryContainer / primaryContainer 色面 + check，未选中为 `surfaceContainerHigh` 填充；普通态均无描边，高对比均为 1.5dp 强描边；保持既有形变规则）。有条件时在细分隔线下显示可单独移除的关键词（primaryContainer）与时间（tertiaryContainer）胶囊，以及始终可见的“清除全部条件”。窄屏胶囊横向滚动；宽屏左栏与 2.0× 自动换行。最近搜索的快捷词胶囊同样使用填充、普通态无描边、高对比 1.5dp。
- **结果区**：有生效条件时显示“搜索结果 / Results”标题行与计数；`total > 0` 且非初始加载、错误、索引准备时才显示计数胶囊（polite live region）。结果卡为 28dp quiet 卡（普通无描边 + 1dp 轻阴影）：tertiary 日期徽章 + 时间、摘要、两行正文片段、装饰 chevron；整卡合并语义包含日期、摘要、无标记片段与时间。命中词使用 secondaryContainer 背景 + 加粗，高对比下再加下划线；原片段不被改写。历史 / 开始 / 加载 / 错误 / 准备 / 空结果等状态卡与筛选卡采用相同的无描边填充层级。
- **独立状态**：开始引导与最近搜索；初始加载（细进度条 + 2 张骨架卡，无计数）；加载更多（保留已有结果与计数，末尾 tonal“加载更多”按钮）；无结果（`search_off`、`search_no_result` + `search_no_result_hint` + 清除全部条件）；错误（error 图标/容器、`search_error` + 真实错误信息 + 重试）；索引准备（primary 图标容器、`search_preparing` + 细进度条，无计数、无新动作）。状态卡标题保留 heading 语义。
- **搜索框**：3.3.3 起静息态为 `quietCard` / 填充表面 + 1dp 轻阴影，无描边；聚焦时保留 2dp `primary` 状态描边，高对比静息态为 1.5dp 强描边（聚焦仍优先 2dp 主色）。输入、提交、键盘动作和焦点保留不变。
- **日期面板**：`DateRangeSheet` 仍是共享组件，当前只由搜索页调用；保留 `onQuickPick` / `onApply` / `onClear` / `onDismiss` 回调与日期校验、归一化语义。外衣为 tertiary 日历 medallion、30sp 标题、`search_time_hint` 副标题、统一 close，以及相同的时间字段、快捷范围、清除/确定动作。3.3.3 起日期字段使用 `field` 填充 Surface、普通无描边，快捷 chip 未选中为 `surfaceContainerHigh` 填充；高对比字段与 chip 为 1.5dp 强描边。
- **顶部沉浸**：`AppTab.Search.drawsBehindStatusBar = true`；渐变 Hero/顶栏背景从屏幕最上沿铺满，内容在页面内部消费 `WindowInsets.safeDrawing` 顶部，左右/底部安全区仍由根导航下发。日记作为独立全屏路由自行处理顶部沉浸，见[日记页说明](diary.md)。
- **悬浮底栏与按压**：底部主导航是覆盖层，搜索页内容可延伸到导航下方；历史 / 结果列表底部内容留白为 `LocalBottomDockClearance + 24dp`。所有按钮与整张结果卡点击时不绘制 ripple / 状态层，静态阴影不随按压变化。
- **文案与资源**：`search_tagline`、`search_results_title`、`search_no_result_hint`、`search_time_hint`；其余复用既有资源。所有颜色走主题语义角色 / fallback，PageSun 使用固定品牌插画色；不写死设计源十六进制，不打包设计字体。

## 不变边界

不改 `SearchViewModel`、`SearchFilters`、`SearchHistoryStore`、FTS/Repository 查询、结果分页与取消逻辑、历史保存规则、DateRangeSheet 回调签名；不新增联想、防抖自动搜索、独立提交按钮、位置筛选、结果排序/分组、逐条历史删除或结果内操作。变更时核对已提交/未提交输入边界、AND 与时间过滤、旧结果丢弃、分页、历史、宽屏分栏切换与无障碍语义。

## 验证索引

- 测试：`SearchFiltersTest`、`SearchSqlTest`（过滤/FTS/分页语义）、`SearchScreenTest`、`SearchExpressiveTest`（Hero/compact 失焦与空输入、状态卡、计数条件、高亮、历史动作）、`SearchLayoutTest`（共享 Hero 高度、16dp 间距、收放动画中段）、`SearchInsetTest`（模拟状态栏 inset 下的 Hero 高度与间距）、`SearchWideTest`（320dp 左栏与顶部 bar/计数位置）、`DateRangeSheetTest`（回调与归一化）、`DateRangeFieldA11yTest`、`OutlineFreeTest`（静息无描边 / 聚焦主色 / 高对比强描边 / 未选中 chip 填充）、`RootTabInsetsTest` / `RootTabNavigationTest`（顶部沉浸只作用于目标页）。
- 截图：`B2ExpandedPreviews.kt`、`C3SearchPreviews.kt` 与 `C33SearchExpressivePreviews.kt`，覆盖浅/深、Hero、紧凑聚焦、结果、空态、加载、错误、准备、宽屏、2.0×、高对比、reduce-motion 与日期面板（含 2.0×）；`AccessibilityDialogsPreviews.kt` 额外覆盖设置选项面板。
