# 搜索页 Expressive 设计（Search）

- 状态：**已实现（3.3.0，2026-12-27；3.3.2 按验收反馈调整；3.3.3 完成少描边修订）。** 方向是“SearchHero 入口 → 紧凑搜索模式”。3.3.2 起：展开态 Hero 高度与设置 / 足迹同源，搜索框完整位于 Hero 下方 16dp、不再叠压；搜索框 / 筛选卡 / 搜索区域三段统一 16dp；Hero 内容与背景同步收放，PageSun 首次露出时入场一次。3.3.3 起搜索框静息无描边、聚焦 2dp `primary`；筛选卡/结果卡/历史/状态卡普通无描边；未选中时间 chip 与日期字段使用填充、高对比保留 1.5dp 强描边。设计选择见 §12.1 与 §16，当前行为见 [docs/screens/search.md](../docs/screens/search.md) 与 §15 实现记录。设计源与 PNG 已于 2026-12-28 按 3.3.2/3.3.3 实现同步；图稿仍是概念样张，真实像素基线以截图参考为准。
- 顶层母本：[expressive-design-system.md](expressive-design-system.md)。颜色、字号、形状、间距、动效和按压反馈不在这里另造一套；本文只定义搜索页的结构、状态与验收。
- 方法参考：[expressive-settings-design.md](expressive-settings-design.md)。只沿用“页面外衣与共享组件”的方法，不把设置页的行/卡结构照搬到搜索页。
- 设计图索引：[design-proposal/README.md](design-proposal/README.md)。本文图片均为设计图，**不是 app 截图或截图基线**。
- 现有实现：[docs/screens/search.md](../docs/screens/search.md)、[SearchScreen.kt](../app/src/main/java/com/cov/justdiary/ui/search/SearchScreen.kt)、[SearchViewModel.kt](../app/src/main/java/com/cov/justdiary/ui/search/SearchViewModel.kt)、[SearchFilters.kt](../app/src/main/java/com/cov/justdiary/data/SearchFilters.kt)、[SearchHistoryStore.kt](../app/src/main/java/com/cov/justdiary/data/SearchHistoryStore.kt)。

![搜索页浅色首屏（设计稿）](design-proposal/search-expressive-viewport.png)

## 1. 设计命题

**SearchHero 是入口，进入搜索后收敛为紧凑搜索模式。**

搜索页不是设置页的翻版，也不是多一张彩色卡片的旧搜索页。它是一张可以让用户专心“找回某一天”的查找页：

- 还没开始搜时，SearchHero 给页面一个明确的入口和一个表达性的开场：**用一整块页光渐变和一句“从写下的字里，找回那一天。”把用户带进“找日记”的语境**。
- 用户开始输入或已有筛选条件后，入口完成任务，Hero 立即收敛；屏幕让给搜索框、条件、结果和状态。搜索时不应该被 64sp 的标题挤在下面。
- 结果本身保持安静。搜索页只允许 Hero 这一处高表达的渐变；结果卡、状态卡、历史卡都是安静的 28dp 卡片，阅读内容不被装饰抢走。
- 页面唯一的持续焦点是**搜索框**。Hero 可以收起，但搜索框节点不重建、焦点和键盘不丢。

四个不能越过的原则：

1. **搜索语义优先于视觉。** 提交才查询、多词 AND、时间即时生效、结果按天聚合，全部不变。
2. **Hero 不放动态数据。** 结果数、加载、错误、索引准备、生效条件都不进入 Hero。
3. **状态可分辨。** 开始引导、初始加载、加载更多、无结果、错误、索引准备是不同画面；错误不能冒充“没有结果”。
4. **可读、可点、可关闭动效。** 深色、高对比、2× 字号、reduce motion 与读屏是设计输入；不让高亮只靠颜色，不让放大后的 chip 藏在滚动区外。

## 2. 不变的行为与范围

### 2.1 必须保持的现有行为

以下以当前 Kotlin 实现和 [docs/screens/search.md](../docs/screens/search.md) 为准，本次设计不改变它们：

| 行为 | 现状与设计约束 |
|---|---|
| 提交才查询 | 输入框只更新 `keyword`；**没有防抖自动查询**。键盘的搜索/完成动作触发提交。 |
| 提交后的现场 | 关键词变成条件胶囊，**输入框清空并回到 placeholder**。设计图按此真实状态绘制：`morning` 只在关键词胶囊里，不再同时出现在输入框。 |
| 多关键词 | 多个已提交关键词是 AND；未提交的文字不算条件。 |
| 时间筛选 | 全部时间 / 本周 / 本月 / 今年 / 自定义；选择时间立即查询，自定义在面板里 `Apply` 或快捷范围后生效。 |
| 条件移除与清空 | 删除关键词、删除时间、清除全部条件继续走原有更改与查询流程。 |
| 最近搜索 | 只保存**已提交**关键词；去重、最新在前、最多 10 条；点击历史立即执行查询；只能全部清除，没有逐条删除。 |
| 结果语义 | 正文文本进入 FTS，地点卡不进入；结果按日记日期聚合；点击整卡打开当天。 |
| 状态 | `indexing`、初始加载、加载更多、错误、无结果、无条件引导/历史是独立状态；不能用一个 spinner 或一张空态替代错误。 |
| 竞态 | 新查询取消上一次查询任务、旧结果不覆盖新条件的逻辑不变；分页的 offset/append 语义不变。 |
| 宽屏 | 继续由 `AdaptiveLayout.splitsMasterDetail` 决定，阈值条件是现有窗口几何（内容宽度足够且宽 > 高）；不新增设备型号分支、不另设断点。 |
| 自定义时间面板 | `DateRangeSheet` 当前实际只有 `SearchScreen` 调用（足迹页不使用日期范围面板；组件注释里的“与足迹共用”是历史说法，代码改动前以实际调用点为准）；快捷范围、起止校验、归一化、`onClear`/`onApply`/`onDismiss` 的回调语义不变。 |
| 自定义时间面板的视觉改动 | 如果后续实现采用本稿的 Expressive 外衣，**两个页面一起变**；不要为搜索页复制一份或分叉行为。 |

### 2.2 明确不加入

- 不做输入联想/自动补全，不做防抖自动搜索。
- 不加独立提交按钮（搜索键提交是唯一路径；聚焦时现有的“取消”仍只是清空输入并失焦）。
- 不加按位置筛选、结果排序、结果类型分组、逐条历史删除或“清空单项历史”。
- 不把日期输入改成手打文本；仍是通过字段打开日期选择器。
- 不改变底部导航的入口、路由、高度或文档结构；设计图为了聚焦页面主体，没有画底部 dock，实际底部导航是 3.3.1 起位于根页面覆盖层的悬浮胶囊导航。
- 不在搜索页加第二个整块 `focusContainer` 彩色焦点卡。

### 2.3 当前实现与设计的关系

- 当前搜索是 `PageHeader + OutlinedTextField + 横向 FilterChip 行 + 条件摘要行`，窄屏和宽屏共用同一批控件，宽屏左栏约 340dp，结果计数在 PageHeader 尾部。
- 本稿改变的是**外衣、布局层级和状态呈现**：Hero/紧凑顶栏；展开态搜索框成为“叠在 Hero 底边的白色字段”，进入紧凑态后完整收进渐变顶栏；筛选控制收进 quiet 卡片，计数移到结果区标题行，结果/状态换用 Expressive 卡片与明确图标角色，宽屏把搜索框移到顶部 bar、筛选独立成左栏。
- 代码边界：后续实现只改 UI 组件、资源和必要的主题取用；不改 `SearchViewModel`、`SearchFilters`、`SearchHistoryStore`、FTS/查询、历史保存和回调签名。具体禁用项见 §12。

## 3. 信息架构与头部状态

### 3.1 画面顺序（紧凑单列）

从上到下：

1. 顶部区域：展开态 SearchHero（3.3.2 起搜索框完整位于 Hero 下方 16dp），或紧凑态渐变顶栏（搜索框完整收进栏内）。
2. 筛选卡：时间 chip 行；有生效条件时，其下是条件胶囊行（关键词 + 时间 + 清除全部条件）。没有条件时不显示条件行。
3. 内容区：结果标题行 + 结果卡/骨架/状态卡；或者无条件下“最近搜索 + 开始引导”。最近搜索为空时只显示开始引导。

头部状态只有三种，由状态和窗口决定，不做滚动驱动的额外折叠：

| 状态 | 触发条件 | 可见内容 | 页标题 |
|---|---|---|---|
| **expanded** | 紧凑单列布局、**没有生效条件**、搜索框未聚焦、**搜索框为空**、字体倍率 < 1.5 | 渐变 Hero 全高；品牌 pill（`JUSTDIARY` + 搜索图标，不带版本）；64sp 页面标题；支持句；PageSun；搜索框叠在 Hero 底边上 | 可见标题即 heading |
| **compact** | 搜索框聚焦/IME 可见、搜索框已有未提交文字、存在任何生效条件、字体倍率 ≥ 1.5，或当前在宽屏布局 | 保留顶部渐变顶栏（含状态栏背景），把同一个搜索框完整收进栏内；隐藏品牌 pill、文字标题、支持句、PageSun | 标题不可见但保留 heading 语义；结果区另有自己的标题 |
| **wide top bar** | `splitsMasterDetail` 成立 | 全宽渐变顶部条：左侧 28sp/900 标题，右侧搜索框；其下左筛选栏、右结果区；不出现 Hero 插画、支持句、品牌 pill | 顶部标题即 heading |

补充规则：

- **输入中的半成品不算生效条件。** 只聚焦、尚未提交时不显示关键词胶囊。设计图中的 focus 场景就是“输入了 `morning` 但还没有查询”，筛选卡没有条件行，结果区仍是历史/开始引导。
- **宽屏时搜索模式是持续的。** 宽屏不显示 expanded Hero，即使用户还没聚焦、没有条件；顶部 bar 始终是紧凑形态。若窗口回到竖屏且条件清空、失焦，Hero 才按 expanded 条件重新出现。
- **紧凑态的 heading 不消失于语义树。** 可用视觉隐藏但可被读屏定位的页面标题（或同一个 heading 节点），不要把标题语义随可视内容一起删掉。wide top bar 的标题就是可见 heading。
- **Hero 上不放任何动态内容。** 结果数、错误、加载、索引准备、当前关键词、时间范围都不进入 Hero。计数只在结果区标题行出现（§6）。
- **不做滚动驱动的折叠。** 展开/收起只由上述输入、条件、字号和窗口条件触发；不新加“滚动到某处 Hero 消失”的规则。页面顶部区域与结果列表的滚动职责沿用现有结构（后续实现不得因为头部过渡而重建搜索框或丢焦点）。

**顶栏与搜索框的层次（3.3.2 起更新）**：展开态 Hero 高度直接使用共享 `PageHeroContent` 的自然高度（与设置 / 足迹同源），搜索框完整位于 Hero 下方，与 Hero 底边保持 16dp；**不再保留此前的 30dp 叠压**。紧凑态仍为一整块渐变顶栏（状态栏 + 4dp 顶留白 + 64dp 搜索框 + 14dp 底留白），搜索框完整收在栏内。宽屏顶部 bar 用同一渐变、同一底角、同一垂直节奏，只是左侧多一个标题；单列与宽屏的顶栏结构保持一致。搜索框、时间筛选卡、搜索区域之间的顶层间距统一 16dp（展开态与紧凑态均按“搜索框底 → 筛选卡 → 搜索区域”的 16dp 节奏；紧凑态筛选卡紧接顶栏下方 2dp，因为栏底含 14dp 留白）。

### 3.2 头部切换的边界

- 搜索框在两个状态里都是**同一个字段节点**（不是“Hero 里一个搜索框、compact 里另一个搜索框”）。切换可以动画高度和透明度，但不可替换/重置 `TextField` 的焦点与输入。
- expanded → compact 应在聚焦时尽快发生（约 220ms）；搜索框从“叠在 Hero 底边”过渡为“完整收进顶栏”，**不能让焦点再次被抢走或把软键盘收起**；IME 打开过程中的尺寸变化以输入框可见、光标/键盘不闪断为准。实现后需在真机和 2× 字号下专门验证。
- compact → expanded 只在条件已清空、字段失焦、**字段为空**且字号允许时发生。用户按现有“取消”动作时，先清空输入、清焦点，随后回到展开态；设计不改变“取消”的现有行为。
- **半成品输入失焦（2026-12-27 已确认）**：输入框里有未提交文字时，即使失去焦点/收起键盘，也保持 compact；不会突然展开 Hero。未提交文字保留，重新聚焦仍可继续输入。只有清空输入并失焦、且没有生效条件时，才恢复 expanded；提交后则按条件进入结果态，不在此边界内。

## 4. 展开态 SearchHero

设计图：[浅色](design-proposal/search-expressive-viewport.png) / [深色](design-proposal/search-expressive-dark-viewport.png)。

- 容器：保留设置页的**三容器渐变**语气（母本 §4/§10.1），顶部铺到状态栏下；底部 32dp 圆角。背景始终满宽出血。
- 安全区：状态栏区域只有渐变背景；品牌 pill/标题/支持句在安全区内下移。状态栏图标外观沿用主题。后续实现需要让 Search 也进入顶部沉浸的 opt-in 范围（见 §9），不要给整页外层加 status bar padding 或负 padding。
- 品牌 pill：`JUSTDIARY` + 搜索图标，**不带版本号**（版本留在设置/关于）。
- 标题：`搜索` / `Search`，64sp/900、紧行高、紧字距；作为页面唯一大标题。英文标题需要安全宽度，不压住 PageSun。
- 支持句（新）：中文 **“从写下的字里，找回那一天。”** / 英文 **“Find that day in your own words.”**；15sp/600。建议资源名 `search_tagline`。
- 图形：复用既有品牌插画 **PageSun**（不新建插画），固定品牌插画色，不随动态色重算；设计稿约 184dp、右侧略微出界，随宽度缩到安全范围或让位。装饰图形不朗读、不加按钮。
- 搜索框：视觉 64dp、28dp 圆角；详见 §5。3.3.2 起展开态位于 Hero 下方，与 Hero 底边保持 16dp，不再叠压；紧凑态字段完整位于顶栏内（§3.1）。
- Hero 内不放计数、加载、错误、搜索按钮或价值数据；不要为“更满”加没有语义的小标签。

Hero 的收放动效与 reduce-motion 见 §8。

## 5. 搜索框

设计图：[展开态](design-proposal/search-expressive-viewport.png)、[聚焦态](design-proposal/search-expressive-focus.png)、[结果态](design-proposal/search-expressive-results.png)。

| 元素 | 设计 |
|---|---|
| 容器 | 64dp 高、28dp 圆角（`extraLarge`），quiet 表面（浅色白纸/深色深表面）；**静息不描边**，用填充与轻阴影分层；在渐变上必须保持不透明与可读 |
| 焦点 | 聚焦时允许 2dp `primary` 作为状态提示；光标用 primary；不在焦点时依赖占位符表达“可输入”；高对比保留强描边 |
| 图标块 | 40dp、16dp 圆角、`primaryContainer` 底、onPrimaryContainer 搜索图标；图标是装饰，字段本身要有可读名称 |
| 文字 | 16sp/500 `fieldText`；placeholder 用 `search_placeholder`，足够对比度；单行，不裁切文本 |
| 清除输入 | 有输入时显示现有清除动作用于清空 `keyword`；40dp 视觉圆、48dp 触控、圆形按压层。它**不执行查询，也不关闭键盘** |
| 取消 | 聚焦时保留现有 `取消` 动作（清空输入并清焦点）。设计为表面色胶囊；48dp 触控；文案不截断。2×/窄宽度下优先保证输入可读，取消动作可降到下一行，但不能改行为或只剩一个难懂的图标 |
| 提交 | 只用 IME 搜索动作；无独立提交按钮。设计图不画假按钮 |
| 提交后 | 输入框清空、显示 placeholder、焦点行为沿用现有实现；关键词以 primaryContainer 胶囊出现在条件行。不能出现“输入框和胶囊同时有同一个词”的旧原型矛盾状态 |

- 搜索框在展开/紧凑/宽屏顶部条中是同一套组件与语义；不要把“Hero 里一个框、紧凑里一个框”做成两份。展开态字段完整位于 Hero 下方并留 16dp；紧凑态和宽屏是字段完整位于渐变顶栏内的工具栏层次，不能混用。
- 键盘动作与输入法状态不变；设计不引入自动查询、防抖或输入时刷新结果。
- IME 可见时，紧凑头部、条件行和结果列表仍需能看到和操作；字段不被键盘/底部导航遮挡。
- **2026-12-28 无描边修订**：搜索框静息 1dp 描边移除（聚焦的 2dp `primary` 仍保留）；筛选卡、历史/开始引导/结果/状态卡使用 `QuietCard` 的填充 + 1dp 轻环境阴影，不加普通描边；未选中时间 chip 用 `surfaceContainerHigh` 填充而非透明 + 线框，选中态继续用 `tertiaryContainer` + check；日期面板的日期字段从 `OutlinedCard` 改为填充字段，快捷 chips 同规则。高对比描边与输入焦点描边保留。

## 6. 筛选卡与结果区

### 6.1 筛选卡

- 28dp quiet 卡片；作为**控制托盘**内边距 12dp（比内容卡的 16dp 更紧）；3.3.2 起与搜索区域之间留 16dp，与搜索框到筛选卡的节奏一致。普通对比度无描边，用 `quietCard` 填充 + 1dp 轻环境阴影。
- 时间 chip 行：全部时间 / 本周 / 本月 / 今年 / 自定义；顺序与文案不变。
  - 未选中：约 36dp 高、8dp 圆角、surfaceContainerHigh 底、onSurface 文案；**无描边**；按下仍是 8dp。
  - 选中：`tertiaryContainer` 底、onTertiaryContainer、胶囊形，出现 check；形状从 8dp 到 pill 的形变沿用现有 `rememberFilterChipShapes()` 和 `FilterChipOption` 规则（母本 §6）。
  - 窄屏单列：维持横向滚动；宽屏左栏：自动换行，不把“今年/自定义”藏在横向滚动外。
  - 2× 字号：允许 chip 组换行；至少保证当前选中项不会被滚出可视区（具体实现见 §9 大字号约束）。
- 条件行（仅当有生效条件时渲染；与上一行之间有细分隔线）：
  - 关键词胶囊：`primaryContainer` 底、onPrimaryContainer，带删除动作；
  - 时间胶囊：`tertiaryContainer` 底、onTertiaryContainer，带删除动作；
  - 右侧可见文字动作“清除全部条件 / Clear all filters”（复用现有 `search_clear_all`，不是新文案）；至少 48dp 触控，颜色走 primary onSurface 上的主操作色。
  - 关键词/时间胶囊在窄屏横向滚动，在宽屏左栏及 2× 时可换行；每个胶囊删除区域的触控不重叠。
  - 条件行的出现/消失用展开/收起 + 淡入淡出（§8），不能直接 `if` 增删导致内容跳变或残留焦点。
- 没有生效条件时条件行不渲染；筛选卡只剩时间 chips。不要把“全部时间”当成一条已生效条件胶囊。

### 6.2 结果区标题与计数

- 有生效条件时显示结果标题行：左侧 `搜索结果` / `Results`（新资源 `search_results_title`，sectionLabel 角色，可作为 heading 语义），右侧计数 pill。
- 计数文案继续用现有 `search_result_days`（`找到 2 天` / `2 days found`），`total > 0` 才显示；没有结果、错误、索引准备和初始加载时不显示计数，也不把 `total=0` 显示成“找到 0 天”。
- 计数 pill 用 `primaryContainer`/onPrimaryContainer，礼貌 live region（`LiveRegionMode.Polite`）；不能因为整个页面或结果列表重组而重复朗读无关内容。状态切换是否合并朗读在实现时按现有结果页无障碍策略核对。
- 计数从 PageHeader 移到结果区标题行（所有布局）。宽屏也不再占顶部标题的 trailing；顶部 bar 只保留标题与搜索框。
- 无条件开始态不显示结果标题行；加载更多时标题和计数留在原位，保留已有结果。

### 6.3 结果卡

- 28dp quiet 卡片、16dp 内边距、整卡可点（规则见母本 §6.1），最小触控 48dp；普通对比度无描边，用 quiet 填充 + 1dp 轻环境阴影。
- 内部层次：
  1. 日期徽章：`tertiaryContainer`/onTertiaryContainer，日历图标 + 格式化日期；旁边是 12sp 级的时间小字（onSurfaceVariant）。
  2. 摘要/标题：16sp/600（`listTitle`），最多 2 行；沿用现有摘要语义（优先摘要，来自 `state` 的真实展示值）。
  3. 正文片段：14sp/500（M3 bodyMedium 语气），最多 2 行；如果模型没有片段，保持现状只显示摘要。
  4. 尾部 chevron：装饰、不朗读。
- 高亮（本稿建议）：
  - 命中词用 **`secondaryContainer` 背景 + 加粗**，不用大面积颜色或下划线默认态；
  - 高对比模式下同时加下划线/更强文本区别，保证不单靠背景色；
  - 高亮样式仅作用于正文片段，不改写原始片段内容；读屏仍能读到干净文本（去掉标记）。
- 整卡语义：一个可点击结果，合并描述为“日期 · 摘要 · 片段（无标记） · 时间”；日期徽章/时间文字/chevron 不重复焦点。点击只打开该天，不新增结果内操作。
- 当前实现的高亮是 primaryContainer 仅背景；本稿改成 secondaryContainer + 字重，以把“时间 = tertiary、关键词 = primary、命中 = secondary”的语义分开。结果卡仍是安静卡，不整卡上色。

### 6.4 加载、加载更多与骨架

- **初始加载**（`loading && items.isEmpty()`）：结果标题行在，无计数；标题下放 3dp 细进度条；下面是 2 张左右、与真实结果同圆角/内边距的骨架卡（日期胶囊 + 标题 + 两行片段占位），不显示假数据/假高亮。
- **加载更多**：保留现有结果与计数，不在列表顶部插入另一组空态。结果标题下/列表顶部用同一条细进度显示正在加载，现有卡片保持可读；按钮沿用 `search_load_more`，使用 Expressive 的 tonal pill（surfaceContainerHigh / primary 文字，至少 48dp 高，按压形状跟随按钮；具体映射到现有 Button/M3E shape），放在列表末尾。加载中不遮挡结果、不把整页替换成 spinner；请求进行中的防重复触发沿用现有行为。
- 空态/错误/准备卡各自独立，不与加载骨架混用。加载更多不改变 offset/append 逻辑。

### 6.5 无条件开始态与最近搜索

- 没有生效条件时：先显示最近搜索卡（历史非空），再显示开始引导卡；历史为空时只显示开始引导卡。开始态不显示结果标题、不显示计数。
- 最近搜索卡：28dp quiet 卡片，内边距 16dp；标题行是“最近搜索”section pill + 右侧可见“清除”文本动作（复用 `search_history_clear`），只清除全部历史。
- 历史 chip：**动作型芯片**（AssistChip 语义/按钮语义），不是带 selected 状态的 FilterChip；表面色胶囊、历史图标 + 关键词，整颗至少 48dp 触控，点击立即提交并执行查询。没有逐条删除、没有长按菜单、没有“选中/未选中”状态；不出现勾。
- 开始引导卡：28dp quiet 卡片，`primaryContainer` 图标 medallion（搜索图标）+ 现有 `search_start_title` / `search_start_hint`。没有主按钮（它不是“无结果”，不引导清空）。图标装饰不朗读。
- 出现/消失：从最近搜索到结果、清空条件回到开始态时，卡片用 expand/shrink + fade，reduce-motion 直接落位；不要让旧历史的焦点残留在新卡片上。
- 历史为空时仍显示引导卡，且不残留“最近搜索”空卡头。

### 6.6 无结果、错误、索引准备

三张状态卡都是 28dp quiet 卡片、内边距约 24dp/20dp、居中纵向排布；图标 medallion 是语义色角色，图标本身装饰不朗读；标题用状态级 28sp/900 语气，正文 13sp/500；动作至少 48dp。

| 状态 | 触发 | 图标/角色 | 标题与正文 | 动作 |
|---|---|---|---|---|
| **无结果** | 有生效条件、查询完成、`items` 为空且无错误/非准备中 | 中性 medallion（surfaceContainerHigh/onSurfaceVariant），`search_off` | 现有 `search_no_result`；下方新提示 `search_no_result_hint`（“试试更少的关键词，或放宽时间范围。” / “Try fewer keywords or a wider time range.”） | 主按钮 `清除全部条件`（现有 `onClearAll`），不使用“重试”冒充无结果 |
| **错误** | `hasError` | `errorContainer`/onErrorContainer，error 图标 | 现有 `search_error`；正文来自现有 `state.error`（设计图里的“数据库暂时不可用…”只是示意，不是新资源） | 主按钮 `重试`（现有 `onRetry`） |
| **索引准备** | `indexing`（`indexNotReady`） | `primaryContainer` 图标 medallion，`manage_search` | 现有 `search_preparing`；不显示结果计数 | 无新动作；底部细进度条（不是整屏 spinner），准备完成后按现有流程进入结果/错误/无结果 |

约定：

- 三张卡都不放进 Hero；根因不同，文案与动作必须不同。避免出现“查询失败却显示没有找到”或“索引未就绪显示重试无结果”的混淆。
- 无结果/错误卡的正文中心宽度约 300dp，长英文换行；卡片随字号增高，不固定高度。
- 准备中不放“取消/重试”等新行为；错误不把异常堆栈暴露给用户（沿用现有 `error` 展示口径）。
- 加载骨架、空态、错误、准备卡都沿用结果标题行；无结果/错误/准备时标题行不显示计数；初始加载也无计数。

## 7. 宽屏布局

设计图：[宽屏 840×420（英文示例）](design-proposal/search-expressive-wide.png)；该图按滚动视口绘制，第二张结果卡在底边被截断表示可滚动，不是卡片裁切缺陷。

- 触发仍是 `splitsMasterDetail`（见 §2.1）；宽屏布局不依赖品牌插画。
- 顶部 bar：全宽渐变（底角 32dp），状态栏沉浸；左侧 `Search`/`搜索` 28sp/900，右侧搜索框（与单列同一组件，高 64dp、28dp 圆角）。没有 PageSun、支持句、品牌 pill；标题是 heading。
- 主体：左栏 320dp（本稿建议，现有约 340dp；这是视觉重排，不改变分栏阈值）放筛选卡；右栏结果区，左右/上下间距按 4dp 网格与母本节奏。
  - 筛选 chip 在 320dp 左栏内**自动换行**；条件胶囊也换行，清除全部条件始终可见。
  - 左侧只放筛选；搜索框已经在顶部 bar，不再重复放在左栏。
  - 结果标题行、计数、结果卡、状态卡都在右栏。无条件的开始/历史内容也在右栏，左栏仍有筛选卡。
- 窗口变窄/竖屏切回单列时：保留搜索关键词、已提交关键词、时间范围、结果和滚动位置；优先保留搜索框焦点/输入内容。布局分支不能改变查询条件，也不能触发额外查询。
- 宽阔的竖屏（不满足宽>高，故不 split）：单列内容最大 720dp 居中，Hero 背景保持全宽出血；文字/搜索框/卡片落在同一内容列。不要把宽屏顶部 bar 的样式套到未 split 的竖屏。
- 宽屏的初始加载、无结果、错误、准备卡在右栏遵循同样的状态卡规则。

## 8. 颜色、字体、形状、间距与动效

### 8.1 颜色角色（设计图只作动态色示例）

| 用途 | 角色 | 说明 |
|---|---|---|
| 页面/Hero 背景 | primaryContainer → secondaryContainer → tertiaryContainer 渐变（沿用母本的三容器渐变）；页面底 quiet 背景 | 浅色/深色都由主题生成 |
| Hero 文本/图标 | onPrimaryContainer 等相应容器上的 on 角色 | 深色模式使用深色容器和浅色 on 角色 |
| 品牌 PageSun | 固定品牌插画色 | 不随动态色重算（母本 §3） |
| 搜索框 | quiet 表面；静息无描边（填充 + 轻阴影分层）；focus 2dp primary | 搜索图标块 primaryContainer/onPrimaryContainer |
| 关键词胶囊 | primaryContainer/onPrimaryContainer | 关键词 = primary |
| 时间 chip/时间胶囊 | 选中与时间胶囊 tertiaryContainer/onTertiaryContainer；未选中 surfaceContainerHigh/onSurface | 时间 = tertiary |
| 结果高亮 | secondaryContainer 背景 + 粗体；高对比再加下划线/更强区别 | 命中 = secondary，不能只靠颜色 |
| 结果日期徽章 | tertiaryContainer/onTertiaryContainer | 与时间筛选同系，但只作日期标识 |
| 结果卡/卡片 | quietCard（浅色 surfaceContainerLowest，深色 surfaceContainerLow） | 无普通描边；用卡片填充 + 1dp 轻环境阴影与 16dp 间距分层，不堆厚阴影 |
| 状态图标 | 无结果中性；错误 errorContainer；准备 primaryContainer | 与状态语义绑定 |
| 主按钮/动作 | primary/onPrimary（主）；tonal 次级按钮用 surfaceContainerHigh/primary 文字 | 加载更多是次级动作 |
| 文字 | onSurface / onSurfaceVariant | 次要文字与时间用 onSurfaceVariant，保证 4.5:1 左右（按母本验证规则） |

**重要**：设计稿中的紫色（`#5446D8` 系）是动态取色示例，不是实现色值。后续实现只能走 `MaterialTheme.colorScheme` 的语义角色和既有 fallback 品牌色板/`LocalJustDiaryColors`；不得从 HTML/CSS 里抄十六进制。高对比模式使用现有 `LocalIncreasedContrast` / `contentBorderStrong` 规则。设计图深色为深容器版本，不是简单把浅色调暗。

### 8.2 字体与形状

- 字体角色优先复用既有 `JustDiaryExpressiveType` 和内容层已有样式：
  - Hero 标题 `heroTitle`（64/60/900）；支持句 `heroSupporting`（15/22/600）；品牌 pill `overline`（10/14/700）。
  - 结果区 section label 用 `sectionLabel`（12/16/800）；结果摘要用 `listTitle`（16/22/600）；正文片段用现有 bodyMedium（14sp/500 语气）；时间小字用 `listSupporting`/`labelMedium` 中现有最接近角色；计数/日期徽章继续复用现有 `CountBadge`/`valueLabel` 的自适应规则。
  - 状态标题用 `dialogTitle`（28/32/900）语气；状态说明用 sheetBody/bodyMedium 语气；动作按钮用 `buttonLabel`（16/20/700），大小随 DynamicTypeMetrics 封顶。
  - Sheet 标题和说明沿用共享 `sheets` 的 `sheetTitle`/`sheetBody` 角色。
  - 不引入新字体族或为新页面单独造字号阶梯；设计图约 13sp 的 chip 标签按实现时现有 `FilterChipOption` 的 label 角色对齐，不因为 mock 的 13px 另造一个 chip token。
- 形状：
  - Hero 底部圆角 32dp；卡片 28dp（`extraLarge`）；搜索框 28dp；图标块 16dp；chip 未选中/按下 8dp（`small`），选中 pill；地点/日记正文的内容形状不变。
  - 主按钮为 pill，按下使用现有 M3E buttons shapes；整卡点击与所有按钮、圆形容器（清除、关闭）**不绘制 ripple / 状态层**（母本 §6.1），静态阴影不随按压变化。
  - 2dp 级微调留在共享组件内，不在搜索页散落新 `RoundedCornerShape(数字)`。

### 8.3 间距

- 页面左右 16dp；内容卡间距 16dp；结果卡内边距 16dp；状态卡约 24/20dp；筛选控制托盘 12dp；图标块/胶囊内部间距按现有组件。搜索框 / 时间筛选卡 / 搜索区域三段之间均为 16dp。
- 展开态搜索框与 Hero 底边保留 16dp 页面底色间隔（3.3.2 起不再叠压）；紧凑顶栏内搜索框上下留白为 4dp/14dp，字段不压栏底；紧凑态筛选卡位于顶栏下方 2dp，使搜索框底到筛选卡顶保持 16dp。
- 间距沿用母本 §7，不把设计图的视觉微调直接变成新 token。

### 8.4 动效

| 交互 | 动效 | reduce-motion |
|---|---|---|
| expanded ↔ compact 头部 | 约 220ms（现有 `JustDiaryMotion` 的默认节奏）做高度/透明度过渡；标题、品牌 pill、支持句、PageSun 依次淡出/收起；搜索框节点保留，并从展开态 Hero 下方的位置过渡到完整位于紧凑顶栏内 | 直接落位，不重建字段、不丢焦点/键盘；紧凑顶栏仍完整包含字段 |
| 条件行出现/消失 | `AnimatedVisibility` 展开/收起（方向从 chip 行下方开始）+ fade；关键词/时间胶囊的变化同理，不直接 `if` 增删 | 终态直接切换 |
| 最近搜索卡/开始引导的显隐 | 同上；卡片增高可动画，但字段和内容语义先稳定 | 直接落位 |
| 时间 chip 选中 | 8dp → pill + check，沿用 `rememberFilterChipShapes()`；按下回 8dp | 形状保持既定 reduce-motion 分支（现有 helper 的全 small 规则） |
| 搜索框焦点 | 静息无描边；聚焦出现 2dp primary 状态描边（光标随焦点）；不做弹跳/循环 | 直接换状态；高对比保留强描边 |
| 结果/加载状态切换 | 内容直接替换为终态，可保留系统/现有页面切换；不新增卡片交错入场或整屏 spinner | 同上，不丢内容 |
| PageSun | 第一次真正露出 Hero 时播放一次母本页扇入场；**任何状态切换不重复播放** | 静止终态 |

按压反馈统一遵循母本 §6.1：3.3.1 起搜索框清除/取消、chip、整张结果卡、主/次按钮都不绘制 ripple / 状态层；不要为了形状裁掉内容。静态阴影不随按压变化。

## 9. 响应式、窗口与系统区域

- **紧凑单列**：`fontScale` 正常、宽度不足分栏条件；Hero expanded 条件见 §3。屏幕底部由根导航留出空间；搜索框/结果列表不被底部 dock 遮挡。键盘可见时结果区可滚动。
- **大字号（fontScale ≥ 1.5）**：
  - 头部固定 compact；标题保留 heading 语义，视觉隐藏；不放大 64sp Hero。
  - 搜索框字段保持单行可编辑、光标与焦点状态（静息不描边）；取消/清除仍可点；空间不足时允许动作换行，优先保留字段可读和现有行为，不裁切。
  - 时间 chips 与条件胶囊在单列下可换行（或至少保证选中项/已选条件可在首屏内到达）；不要把选中 chip 永久藏在横向滚动外。宽屏左栏始终换行。
  - 卡片高度随文本增长；日期徽章、时间、标题、片段不固定高度；正文片段仍遵守最多两行，但字放大后可见字符减少是可接受的，不要用固定高度裁切。
  - 状态标题/说明/按钮随 DynamicTypeMetrics 和现有 `Text` 适配规则缩放；空态图标不遮挡文字。
- **2× 字号的搜索框行**：设计图不另画一个只在 2× 出现的控件；实现时允许取消动作降到下一行或按现有可访问性策略收起文案，但必须保留“清空输入并失焦”行为与 48dp 触控，并在 2× 英文截图中验证。
- **宽屏 split**：见 §7。分栏切换保留条件、输入、结果与滚动位置。
- **宽竖屏单列**：内容列上限 720dp 居中，Hero 背景仍全宽；不启用顶部 bar 方案。
- **状态栏**：搜索页 Hero/顶部 bar 应像设置页一样从状态栏下开始铺渐变；内容消费 `WindowInsets.safeDrawing` 顶部。实现时需为 Search 显式接入顶部沉浸（现有 `AppTab.drawsBehindStatusBar` 仅 Settings opt-in；后续可扩展或抽象，但**本次不改**）。左右/底部安全区继续由根导航下发；不要给整页外层加状态栏 padding，也不要用负 padding 抵消 Scaffold。
- **系统导航/IME**：沿用现有 `Scaffold`/`WindowInsets` 行为；展开态和紧凑态的搜索框都不被 IME 或底部导航遮挡。设计图的状态栏时间/信号是示意，不是要实现的数据。
- **横竖屏/折叠屏切换**：保持 `keyword`、已提交关键词、时间范围、结果、滚动位置；避免布局分支导致字段状态重建。字段焦点优先保留，无法保留时至少不丢输入、不改变查询条件。

## 10. 可访问性与高对比

- **标题层级**：页面标题（展开可见、compact 视觉隐藏但语义保留）、结果区标题（有结果时）、开始/状态卡标题使用正确的 heading 语义；品牌 pill、section 装饰、图标不做 heading。
- **搜索框**：有可读名称（placeholder 只是提示）；清除/取消有本地化 contentDescription；读屏能识别可编辑、输入动作是搜索；提交后字段清空不会把读屏丢回页面开头（实现时验证焦点顺序）。
- **条件胶囊**：每个胶囊的删除动作与名称合并可读（例如“散步，移除”）；时间胶囊同理；可见的“清除全部条件”是按钮，有标签；不要只靠颜色表示选中/时间类型。
- **选中状态**：时间 chip 选中同时有 check + tertiaryContainer + pill 形变，不只靠颜色。
- **结果**：整卡一次点击打开当天，合并语义包含日期、摘要、片段（去掉高亮标记）、时间；chevron/装饰图标不朗读；计数 polite live region；错误/无结果/准备状态切换要让读屏获得结果（按现有结果页策略避免重复播报）。
- **历史**：历史项是动作按钮语义，读作“散步，搜索”，不是“已选中/未选中”的 FilterChip；只读最近搜索的清除全部动作。
- **触控**：所有可交互元素至少 48dp（视觉 chip 可以 36dp，但触控区 48dp）；搜索框清除、sheet close 等按现有 48dp 触控约定；卡片点击区不因内边距缩小。去描边不得缩小触控或删掉未选中态填充。
- **高对比**：
  - 卡片/字段/chip 用现有 `LocalIncreasedContrast` 规则加 1.5dp 强描边或更强 on 色；这是无描边规则的明确例外，不要因为普通态去描边把高对比描边一起删掉；不要因高对比把布局撑破。
  - 结果高亮必须同时改变字重（并在高对比加强下划线/区别），不能只靠 secondaryContainer 颜色或颜色深浅。
  - 搜索框 focus、时间 chip 选中、错误图标都有非颜色线索（边框厚度/图标/文字）。
- **深色**：卡片、字段、状态床使用深色角色；不要硬编码白底/黑字；PageSun 的固定品牌色在深色里保留，但投影/层次按设计图用深色容器处理。
- **减少动效**：Hero 收放、条件行、历史卡、时间 chip 形变按 §8 直接终态；不做循环或交错。系统 reduce motion 下搜索功能本身不受影响。
- **英文/本地化**：所有新增文案中英同步；英文标签可能更长，结果摘要/状态说明允许换行，搜索框/条件/按钮不得裁切；设计稿 wide 图专门用英文检查长标签换行。中文日期示例中的“九月”等为示意，真实日期文案来自现有 DateFormats。
- 设计图的文字、数字、日期均为示例；实现使用真实查询、真实日期与现有文案资源。

## 11. 文案资源提案

### 11.1 新增（已确认，已实现）

| 资源名（建议） | 中文 | English | 用途 |
|---|---|---|---|
| `search_tagline` | 从写下的字里，找回那一天。 | Find that day in your own words. | 展开态 Hero 支持句 |
| `search_results_title` | 搜索结果 | Results | 结果区标题行 |
| `search_no_result_hint` | 试试更少的关键词，或放宽时间范围。 | Try fewer keywords or a wider time range. | 无结果卡说明（与已有的 `search_no_result` 分开） |
| `search_time_hint` | 选择起止日期，或用快捷范围快速开始。 | Choose start and end dates, or start with a shortcut. | 日期范围面板的副标题（已确认） |

### 11.2 复用现有，不改语义与文案

- 页面/字段：`search_title`、`search_placeholder`、`cancel`、`search_time_clear`、`a11y_close`。
- 时间与条件：`search_all_time`、`search_time_week`、`search_time_month`、`search_time_year`、`search_time_custom`、`search_clear_all`（设计稿使用现有“清除全部条件”/“Clear all filters”）。
- 状态：`search_error`、`search_retry`、`search_preparing`、`search_load_more`、`search_start_title`、`search_start_hint`、`search_no_result`、`search_history_title`、`search_history_clear`。
- 结果：`search_result_days`；count pill 只复用，不新建“找到 N 天”的变体。
- 日期面板：`search_time_title`、`search_time_from`、`search_time_to`、`search_time_apply`、`search_time_pick`、`a11y_date_field`。
- 错误正文继续来自 `state.error`；设计图中的具体错误句子仅为示意。历史词的显示来自已保存数据，不新增占位词资源。
- 不把设计稿的品牌 `JUSTDIARY` 或版本号变成搜索页 Hero 的动态内容。**2026-12-27 已确认：所有页面的 Hero 品牌 pill 统一为「页面图标 + JUSTDIARY」，不带版本；完整版本只留在关于卡。** 设置页的旧版本 pill 与三个 Hero 的版本后缀均已移除，设计源、图稿与实现一致。

## 12. 已确认的设计决策与后续实现边界

2026-12-27 用户已逐项确认：紧凑态搜索框完整收进渐变顶栏，不再与 Hero/顶栏底边叠压；紧凑单列与宽屏使用同构的顶部栏；搜索模式隐藏可视标题；宽屏改顶部标题+搜索框并保留 320dp 左栏；计数移到结果区；采用全部新文案与日期面板新外衣；未提交输入在失焦后保持 compact；品牌 pill 全球统一为页面图标 + JUSTDIARY、不带版本。**2026-12-28 验收反馈进一步取消展开态 Hero 的 30dp 叠压，搜索框与 Hero 底边改为 16dp 间隔（见 §16）；设计源与 PNG 已按此同步。**

### 12.1 已确认的设计决策

1. **compact 隐藏可视标题**：进入搜索模式后隐藏品牌 pill、64sp 标题、支持句与 PageSun，只保留渐变顶栏（搜索框完整收进栏内）；标题只保留语义。
2. **宽屏重排**：搜索框移到顶部渐变 bar；左栏仅保留筛选，采用 320dp；结果计数从 PageHeader/顶部移到结果标题行。窗口阈值本身不改。
3. **计数位置与显隐**：所有布局下计数都移到结果标题行，`total > 0` 才显示；错误/无结果/准备/初始加载不显示计数。
4. **新文案**：`search_tagline`、`search_results_title`、`search_no_result_hint`、`search_time_hint` 四条全部采用，中英文与资源名按 §11.1。
5. **日期面板外衣**：tertiary 日历 medallion、30sp 标题、统一 close、副标题 `search_time_hint`；保留开始/结束字段、快捷范围、清除/确定和全部现有回调。**该面板当前只由 `SearchScreen` 调用**，不把足迹页当作现有调用方；若未来足迹页复用，再共同遵守同一组件规则。
6. **失焦边界**：输入框非空时，即使失焦/收起键盘也保持 compact；只有清空输入并失焦且没有生效条件时才恢复 expanded（§3.2）。
7. **入口动效（3.3.2 更新）**：Hero 收放约 220ms，内容与背景同步淡出 / 收起；首次露出 Hero 时播放一次 PageSun 一次性入场动画；reduce-motion 直接落位。
8. **品牌 pill**：所有页面统一为页面图标 + `JUSTDIARY`、不带版本；设置页也跟随，完整版本只在关于卡显示。该决定会改到设置页的 Hero 设计源与后续代码；本轮只改设计记录与图稿。

### 12.2 未来实现边界

- 只做 UI：新的/调整的 Composable（头部、搜索字段、筛选控制卡片、条件行、结果/状态卡、历史动作 chip、宽屏顶部 bar），必要的资源与主题角色取用；不重写页面状态。
- **不改** `SearchViewModel`、`SearchFilters`、`SearchHistoryStore`、FTS/Repository 查询、结果分页与取消逻辑、历史保存规则、`DateRangeSheet` 回调签名与日期校验语义。`DateRangeSheet` 的视觉修改只影响当前实际调用方 `SearchScreen`，保留共享组件边界，不改 `onQuickPick`/`onApply`/`onClear`/`onDismiss` 语义。
- 不把 Hero/结果计数/加载/错误放进新的数据层；不新增查询触发点；不改变输入法动作。
- 顶部沉浸需要后续把 Search 纳入安全区 opt-in（或抽象 `AppTab` 现有 `drawsBehindStatusBar` 机制，仅限必要页面），并验证状态栏图标与主题。**设计阶段不改 `AppTab`、`RootScreen` 或任何代码。**
- 大字号/高对比/reduce motion 需要的分支优先复用共享 helper 与现有组件；如果出现新的通用规则，先写回母本，不要在搜索页内生成一套私有 token。
- 可选择的筛选细节（例如 2× 时换行）要在实现时经真机/截图验证；本稿已将其列为设计要求，但没有实现或测试变更。

## 13. 验收清单（实现后对照）

### 行为

- [ ] 输入只改输入框；无防抖自动查询；键盘搜索动作仍提交。
- [ ] 提交后关键词进入条件胶囊、输入框清空；图片不出现“输入框和胶囊同时有词”。
- [ ] 多关键词 AND、时间即时筛选、自定义范围 Apply/快捷/清除/关闭的语义不变。
- [ ] 删除关键词/时间、清除全部条件、点击历史都走原流程。
- [ ] 历史只存已提交关键词，最多 10 条、最新在前、点击即查、只能全部清除。
- [ ] 结果仍按天聚合、点击整卡打开当天；FTS/地点卡范围与旧查询取消逻辑不变。
- [ ] 初始加载、加载更多、重试、索引准备、错误、无结果、开始引导/历史为独立状态，加载更多保留已有结果。
- [ ] 宽屏 split 阈值不变；分栏切换保留条件、结果、滚动状态。
- [ ] 不新增联想、排序、位置筛选、逐条历史删除、提交按钮或结果分组。

### 视觉/状态

- [ ] expanded Hero 只在允许条件出现；compact/wide 不显示品牌 pill/标题/支持句/PageSun；标题语义保留。
- [ ] 展开态 Hero 与设置 / 足迹同高，搜索框完整位于 Hero 下方 16dp、不叠压；紧凑态搜索框完整收进渐变顶栏、不压栏底；宽屏使用同构顶栏。
- [ ] 搜索框、筛选卡、搜索区域三段之间统一 16dp；足迹卡片间距同步向设置页 16dp 看齐。
- [ ] 搜索框在 Hero 收放/聚焦切换/宽屏重排时节点不重建，输入、焦点与 IME 不丢。
- [ ] 搜索框、筛选卡、条件行、结果标题/计数、结果卡、历史卡、开始卡、无结果/错误/准备/骨架卡按本稿 roles/层次呈现。
- [ ] 计数只在结果标题行且 `total > 0` 时显示；无结果/错误/准备显示正确标题、正文、图标和动作，不互相冒充。
- [ ] 结果高亮使用 secondaryContainer + 加粗，高对比下不只靠颜色。
- [ ] 宽屏顶部 bar 无插画/支持句；筛选左栏 chip 换行；无条件时开始/历史在右栏。
- [ ] 日期面板视觉为统一 sheet 风格，保留字段、快捷 chips、清除/确定；close 只映射 dismiss。
- [ ] 设计图给出的数量/日期/错误句子只作为示例，实际显示真实数据与文案。

### 无障碍/系统

- [ ] light/dark、fontScale 2.0、高对比、reduce motion、英文（至少宽屏）截图验证无裁切/重叠；不把选中项滚出可视区。
- [ ] 计数 polite live region；结果整卡合并语义；历史为动作芯片语义；图标装饰不朗读；标题层级正确。
- [ ] 所有可点元素 ≥48dp；3.3.1 起所有控件不绘制 ripple / 状态层；去除静息描边后未选中 chip 仍有可见填充，高对比仍有 1.5dp 强描边。
- [x] 状态栏沉浸背景铺到状态栏下，内容避让 safeDrawing；键盘/底部导航不遮挡字段与结果。
- [ ] Hero/条件行/历史卡动效在 reduce motion 下直接落位，不重建输入框、不丢内容。
- [ ] 不修改 `docs/screens/search.md` 之外未约定的行为；实现时更新文档、测试和截图基线。当前设计阶段不改代码/测试/截图基线。

## 14. 设计资产与验证记录（2026-12-27）

- 新增设计资产：`search-expressive.html`、`search-expressive.css`、`search-expressive-date-sheet.html`，以及本文 §3/§4/§7 引用的 11 张 PNG（浅色/深色 Hero、焦点、结果、深色结果、空态、加载、错误、索引准备、宽屏、日期面板）。
- 源文件：场景在 `search-expressive.html?scene=landing|focus|results|empty|loading|error|preparing|wide`；`dark=1` 为深色；`lang=en` 为英文；`wide` 为 840×420。日期面板源文件：`search-expressive-date-sheet.html`，背景引用结果页设计图（改结果图需重渲染面板）。
- 图片在本地 Chrome headless 下按 2.75× 渲染（393dp → 1081px 宽；宽屏 840×420 → 2310×1155）。字体目录 `design-proposal/fonts/` 只供本地渲染，不提交。
- 设计图索引：[design-proposal/README.md](design-proposal/README.md)；母本采用说明：[expressive-design-system.md](expressive-design-system.md) §2/§12/§18。
- 本轮**未修改应用代码、资源、版本号、release notes、测试或截图基线**；未打包、未上传。`python3 tools/verify_docs.py` 与 `git diff --check` 的最终结果见提交前验证记录。

## 15. 实现记录（3.3.0，2026-12-27）

- 搜索页按本规范实现 `SearchHero` 展开态、紧凑渐变顶栏、宽屏顶部 bar + 320dp 仅筛选左栏、筛选卡/条件行、结果标题行与计数条件、结果卡与高亮、开始/历史/加载/加载更多/无结果/错误/准备状态、日期面板新外衣；保留 `SearchViewModel`、`SearchFilters`、`SearchHistoryStore`、FTS/分页/取消与历史语义，`DateRangeSheet` 回调签名不变且仍只由搜索页调用。
- 共享层新增/复用 `ExpressivePageHero`、`PageBrandPill`、`QuietCard`、`HiddenPageHeading`；搜索 Hero 使用搜索图标，品牌 pill 不带版本。搜索框在 Hero/紧凑/宽屏间保持同一个 `BasicTextField` 节点，非空输入失焦保持 compact；页面标题在 compact 单列视觉隐藏但保留 heading 语义。`AppTab.Search.drawsBehindStatusBar = true`，页面内部消费 `safeDrawing` 顶部。
- 文案 `search_tagline`、`search_results_title`、`search_no_result_hint`、`search_time_hint` 已加入中英文；新增搜索页使用的 `search_off`、`manage_search`、`history` 图标与既有主题 token 一起接入。进度条 / 卡片 / 状态图标全部走主题语义角色，高对比与 reduce-motion 分支沿用共享规则。
- 验证：`SearchScreenTest`、新增 `SearchExpressiveTest` / `SearchWideTest` / `DateRangeSheetTest`、既有 `SearchFiltersTest` / `SearchSqlTest` 与截图 `C33SearchExpressivePreviews` 等覆盖 Hero、失焦/空输入、宽屏 320dp、计数条件、状态、高亮、日期面板与 2.0×/高对比/reduce-motion。具体数量与截图清单见 `.refactor/STATE.md` 与 `docs/ui-audit/3.3.0/`。真机 TalkBack / 动态色 / 高对比 / reduce-motion 抽检仍待人工。

## 16. 3.3.2 验收反馈调整（2026-12-28）

- 展开态 Hero 改用共享 `PageHeroContent` 自然高度，删除独立的 `heroHeight = topInset + 228dp`、`fieldTop = heroHeight - 30dp` 与 header `+34dp`；渐变背景与 Hero 内容统一由同一实测高度驱动，和设置 / 足迹一致。
- 搜索框移到 Hero 下方 16dp，不再叠压；展开态 header 高度自然包含“16dp Hero 间距 + 64dp 字段 + 16dp 字段到筛选卡间距”，紧凑态字段仍完整在顶栏内。
- 搜索框 / 时间筛选卡 / 搜索区域统一 16dp；筛选列与结果标题行移除额外 12dp 顶部 padding，结果 / 历史 / 状态列表顶部 padding 归零、卡片间距改为 16dp。
- Hero 内容通过同一个收放进度驱动透明度与裁剪，背景高度、字段位置共享同一个 220ms 进度；首次展开（或页面首次组合即可展开）启用 PageSun 一次性入场，之后收放不重建 Hero 内容、不重播。
- 足迹 bento 的纵向与横向卡片间距在同期由 12dp 改为设置页使用的 16dp。
- 新增 `SearchLayoutTest`（共享高度、三段 16dp、收放中段、卡片间距）与 `SearchInsetTest`（模拟 52dp 状态栏 inset）；同步搜索预览基线。
