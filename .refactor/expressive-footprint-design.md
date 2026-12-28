# 足迹页 Expressive 设计（Footprint）

- 状态：**已实现（3.3.0，2026-12-27；3.3.2 间距对齐设置页；3.3.3 完成少描边修订）。** 用户确认取消卡片的全部自定义：排序、大小、隐藏/显示和布局入口都已移除；`FootprintLayoutStore` / 本机布局状态与旧资源也已清理。六张卡片始终按本稿的固定顺序、宽度和基准大小显示；固定版式、时段粒度、可访问性增高/单列、数据字号、图标、文案和空数据态均已落地（§12、§16）。3.3.2 起六卡横纵间距改为 16dp，与设置页分区间距一致；3.3.3 起三张白色安静卡去掉普通描边，使用 `quietCard` 填充 + 1dp 轻环境阴影，彩色/焦点卡无普通描边与阴影，高对比保留 1.5dp 强描边；“最近 28 天”空心日格数据线保留。设计源与 PNG 已于 2026-12-28 按 3.3.2/3.3.3 实现同步；图稿仍是概念样张，真实像素基线以截图参考为准。
- 顶层母本：[expressive-design-system.md](expressive-design-system.md)。搜索页的设计：[expressive-search-design.md](expressive-search-design.md)。设置页的设计：[expressive-settings-design.md](expressive-settings-design.md)。
- 设计图总索引：[design-proposal/README.md](design-proposal/README.md)。现有实现说明：[docs/screens/footprint.md](../docs/screens/footprint.md)（仍描述当前带自定义功能的应用，不是本设计已经落地的证明）。
- 当前实现：[FootprintScreen.kt](../app/src/main/java/com/cov/justdiary/ui/footprint/FootprintScreen.kt)、[FootprintCards.kt](../app/src/main/java/com/cov/justdiary/ui/footprint/FootprintCards.kt)、[FootprintViewModel.kt](../app/src/main/java/com/cov/justdiary/ui/footprint/FootprintViewModel.kt)、[WritingStatsAggregator.kt](../app/src/main/java/com/cov/justdiary/data/WritingStatsAggregator.kt)。`FootprintLayout.kt` / `FootprintLayoutStore.kt` 已随自定义功能一起删除。

![足迹页浅色首屏（设计稿）](design-proposal/footprint-expressive-viewport.png)

## 1. 设计命题

**把足迹页从“可编辑的小组件面板”，变成一页由设计编好的“写作旅程”数据页。**

用户以前可以拖动、缩放、隐藏卡片；现在这些操作全部移除。留下的六张卡片不再“可配置”，而应像一本设计好的数据年鉴：

- **Hero 是品牌入口。** 沿用设置页/搜索页的三容器渐变、`JUSTDIARY` 品牌 pill、64sp 标题、支持句和 PageSun；静态、不可点、不放数据。
- **累计卡是唯一焦点。** 一张深紫 `focusContainer` 卡先回答“我写了多少”。其余卡片用青绿、莓粉两种容器色和安静白卡分成三个数据域。
- **每张卡都是一种读法。** 累计是总量；连续记录是节奏；月度之最是亮点；写作时段、星期分布、最近 12 个月是三个时间切面。六张卡在固定 bento 中各占一个最合适的位置。
- **没有可编辑的痕迹。** 没有“自定义”、编辑态、拖拽手柄、缩放手柄、隐藏按钮、恢复默认或底部编辑区；卡片也没有点击动作或 chevron。
- **数据可以外放，但阅读要安静。** 大数字、色块、圆角轨道和柱形是表达；正文、标签、坐标与无障碍摘要保持清晰可读。

## 2. 与当前实现的关系

### 2.1 用户已确认的变更

2026-12-27 用户要求取消自定义排列和自定义大小，并在确认问题中选择**连隐藏/显示也取消**。因此本稿移除全部卡片自定义：

| 现有能力 | 设计决定 |
|---|---|
| 右上角「自定义」入口与编辑态 | **移除**；页面不再有编辑模式 |
| 长按拖动排序、上移/下移动作 | **移除**；顺序由设计固定 |
| 右下角缩放手柄、合法尺寸档位 | **移除**；大小由设计固定 |
| 隐藏/显示卡片、已隐藏卡片区 | **移除**；六张卡始终全部显示 |
| 「恢复默认」确认框 | **移除**；没有可恢复的用户布局 |
| 本机 `FootprintLayoutStore` 布局保存 | **已移除读取/保存**；旧的本机布局键不再影响页面，不涉及 `.jdiary` 或数据迁移 |

这是一次**产品行为变更**，不只是换皮肤；设计已确认并在 3.3.0 实施。

### 2.2 保持不变

- `WritingStats` / `WritingStatsAggregator` 的统计口径：按日记日期、片段时刻、内容、图片、地点等计算；不改计数、连续、年度、月度之最算法。
- 数据来源与刷新：仍只读统计行，在后台聚合；重建时保留旧值；周起始、语言、日期格式、数字格式继续来自设置和现有 `DateFormats`。
- 页面位置与导航：仍是底部四入口中的「足迹」，底部导航、根 insets 和其他页面不改。
- 不新增：新的统计指标、地点筛选/地图、点击卡片进入详情、编辑/排序的替代入口、导出、CTA、通知或权限。

### 2.3 页面外形变化

| 方面 | 当前 | 本稿 |
|---|---|---|
| 顶部 | `PageHeader`：标题 + 自定义按钮 | 全宽 FootprintHero；无页面动作 |
| 布局 | 4 列网格，卡片可改尺寸/顺序/显隐 | 固定 4 列 bento；六张卡固定顺序与基准高度 |
| 卡片 | 统一的 `titleSmall` 标题 + 图表/文本 | 图标头 + 标题；焦点/彩色/安静三种角色 |
| 数字 | 现有 title 级数字 | 新增数据主数字角色（见 §5.2） |
| 图表 | 细柱、统一 primary、半透明非峰值 | 圆角轨道 + 角色色峰值/非峰值；峰值有可见说明 |
| 空数据 | 卡片内的零值与少量空提示 | 统一空数据卡片表现，仍保留六张卡（无新增 CTA） |
| 文本 | 5 项累计统计；其余随高度变化 | 固定把原本“大尺寸才有”的信息纳入卡内；见 §4 |

## 3. 页面结构与固定版式

### 3.1 顺序与尺寸

页面从上到下是：Hero → 16dp → 卡片 bento。卡片 bento 为 4 列等宽网格，横纵间距均为 16dp（3.3.2 起），内容最大宽 720dp 居中；正常字号下不再 split、不再切换成其他卡片组合。

| 顺序 | 卡片 | 列宽 | 基准高度 | 角色 | 在叙事中的位置 |
|---|---|---|---|---|---|
| 1 | 累计 Totals | 4/4 整行 | 260dp | 焦点卡 | 总量与成果 |
| 2 | 连续记录 Streak | 2/4 | 252dp | 青绿容器卡 | 当前节奏与坚持 |
| 3 | 月度之最 Best months | 2/4 | 252dp | 莓粉容器卡 | 高峰与低谷 |
| 4 | 写作时段 Time of day | 2/4 | 286dp | 白卡 | 一天里的写作节律 |
| 5 | 星期分布 Weekday | 2/4 | 286dp | 白卡 | 一周里的写作节律 |
| 6 | 最近 12 个月 Last 12 months | 4/4 整行 | 280dp | 白卡 | 一年的走势 |

- 393dp 逻辑宽度下：左右 16dp，内容 361dp；半宽卡 174.5dp，整行卡 361dp。半宽卡内边距 16dp，内部可用约 142.5dp。
- 高度是**基准高度**，不是可裁剪的固定 `height`：遇到英文/中文以外的本地化文案或字体放大时，卡片只能向下增长，同一行的两张卡保持等高；不为维持高度而裁掉文字。基准高度由设计固定，用户仍不能改大小。
- bento 在 360dp、393dp 宽度和 840dp 宽屏使用同一顺序与列宽；在 360dp 英文下已经验证标题/说明会正常换行、卡片会等高增长，不溢出。
- 在 **fontScale ≥ 1.5** 或内容宽度不足 320dp 时，成对卡按同一顺序改为整行单列；这是系统可访问性适配，不是用户自定义。其余条件下不再出现 2/2 / 2/4 / 4/4 的用户可选变体。
- 宽屏保持当前「居中四列网格」而不做左右分栏：内容列最大 720dp，Hero 背景全宽，卡片仍是 4 列网格中的固定位置；不新增窗口断点、不增加设备型号分支。
- 页面底部保留约 28dp 的滚动留白；实际底部 dock 与手势/导航栏安全区继续由根导航处理。设计图为了聚焦主体没有画 dock，**不代表删除或移动底部导航**。

### 3.2 FootprintHero

- 结构：状态栏 → 品牌 pill（`JUSTDIARY` + `directions_walk` 图标，不带版本）→ 64sp/900 标题「足迹 / Footprint」→ 15sp/600 支持句 → 右侧 PageSun 图形。三容器渐变、底部 32dp 圆角和顶部状态栏背景沿用设置/搜索 Hero 的同一配方。
- 新支持句：中文 **「把写下的日子，连成你的足迹。」** / 英文 **“The days you wrote become your path.”**；建议资源名 `footprint_tagline`。
- 复用既有 **PageSun**（不新画插画），固定品牌插画色，装饰不朗读；`fontScale ≥ 1.5` 或窄宽时 PageSun 可以让位/缩小，标题和支持句不裁切。
- **Hero 不显示数据，也没有按钮。** 没有结果数、总天数、版本号、更新状态、自定义按钮或“查看全部”等假控件。Hero 下方不叠压卡片（16dp 间距）；搜索页展开态自 3.3.2 起也改为搜索框位于 Hero 下方 16dp，那条叠压规则不再存在。
- 视觉焦点顺序：Hero → 累计焦点卡 → 其余卡片。Hero 与累计卡之间不再插入 page header 或动作条。
- 顶部渐变背景必须沉浸到状态栏下，内容避让安全区。后续实现需要像设置页一样处理 `WindowInsets.safeDrawing`，并把 Footprint 纳入根导航的顶部 opt-in；当前只有 Settings 开启，不能直接给整页加 status bar padding 或用负 padding 抵消。左右、底部安全区继续交给根导航。

### 3.3 卡片头

每张卡共用同一种数据卡头：

- 左侧 36dp 图标容器（12dp 圆角）、20dp 图标；右侧 16sp/700 标题；间距 10dp；整行最小高 36dp。图标是装饰不朗读，标题作为卡片标题语义。
- 安静白卡：图标容器用对应数据域的 `*Container` 角色，图标用 `on*Container`；标题用 onSurface。
- 彩色/焦点卡：图标容器用卡片前景色的低透明度底，标题、图标、内容保持卡片 on 角色；不引入额外的白色或黑色硬编码。
- 头部可选 trailing pill（本稿只用于「最近 12 个月」的「本月：N 天」），用现有胶囊样式；不做折叠、菜单或更多按钮。

## 4. 六张卡片

### 4.1 累计 Totals——全页唯一焦点卡

- 角色：浅色使用 `focusContainer`（`primary`），深色使用 `primaryContainer`；文字/数值用相应 on 角色。卡内顶部右侧与左下角有两枚低透明度装饰圆，限制在卡片圆角内，不承载信息。
- 头部：`insights` 图标 + 「累计 / Totals」。
- 主数字：`totalDays`，用新的 `metricDisplay`（约 58sp/900，见 §5.2），单位「天 / days」。设计图以 128 天呈现。
- 第二层（一行四列）：`totalBlocks`、`totalChars`、`totalImages`、`totalLocations`，用现有标签「段/entries、字/chars、图/images、地点/places」；放不下时沿用现有数值自动缩放，不裁切、不换行。
- 第三层（分隔线下的三列）：`distinctPlaces`、`thisMonthBlocks`、`avgChars`（`totalChars / totalDays`，无数据为 0）。`thisMonthDays`（本月天数）不在累计卡重复，放到「最近 12 个月」的头部 pill。
- 设计图把当前默认版上不放的次要指标也纳入固定卡（原实现只有把卡片调成大尺寸才显示）；统计口径和数据字段完全未变。
- 空数据：大数字 0、四列与三列全部 0，不隐藏卡片；不增加引导按钮。
- 大字号：四列统计改为 2×2，底部三列可换行；卡片高度增长；`metricDisplay` 按 DynamicTypeMetrics 封顶缩放，不裁切。
- 无障碍：整卡一个合并描述，需覆盖可见的 9 个数值，或为附加的 3 个小指标提供可读文本；装饰圆/图标不朗读。

### 4.2 连续记录 Streak——青绿容器卡

- 背景：`tertiaryContainer`，内容用 onTertiaryContainer；顶部右侧一枚低透明度装饰圆。
- 头部：`local_fire_department` 图标 + 「连续记录 / Streak」。
- 数值：`currentStreak` 为主数字（约 48sp/900，`metricFocus`），下方「当前连续 / Current」；右侧 `longestStreak` 为较小数字（约 24sp，现有 headline 语气）+「最长连续 / Longest」。当前与最长均直接来自现有统计。
- 「最近 28 天」：`recent28` 的 7×4 网格，从旧到新；有记录日用实心填充（onTertiaryContainer），未记录日用空心描边（同一前景色，1px 内描边，**属于必要的数据编码线，不随本轮去描边移除**），不单靠颜色深浅区分。网格只作节奏图示，不逐格加点击或焦点。
- 空数据：两个数字为 0、网格全部空心；保持卡片。
- 该卡原先只在加高时显示最近 28 天网格；固定版始终显示，避免这件有价值的图变成隐藏变体。
- 无障碍：现有 Current/Longest 摘要保留；建议补上“最近 28 天中 N 天有记录”的摘要（或把网格定义为装饰并在摘要中说明），不让网格成为纯视觉信息。网格本身不成为独立可操作元素。

### 4.3 月度之最 Best months——莓粉容器卡

- 背景：`secondaryContainer`，内容用 onSecondaryContainer；顶部右侧装饰圆。
- 头部：`emoji_events` 图标 + 「月度之最 / Best months」。
- 两个内嵌的浅色 tile（约 16dp 圆角，用 on 角色低透明度底）：
  - 「平均最高 / Highest average」：`monthlyBest.bestMonth` + `bestValue`；使用现有 `footprint_month_avg_format` 或 `footprint_month_total_format`，取决于 `insufficientSample`。
  - 「平均最低 / Lowest average」：`worstMonth` + `worstValue`；格式规则同上。
- 底部：覆盖年份 `yearsCovered`（≥2 年）/「不足 2 年数据」（insufficientSample），以及 `averageDaysPerMonth`「平均每月 N 天 / N days per month on average」。数据为空（`monthlyBest == null`）时，中间显示现有 `footprint_empty_chart`（居中），不显示虚假的 0 月。
- 设计图以 9 月平均 14 天、2 月平均 5 天、覆盖 3 年为例；数字由真实聚合给出。
- 英文/窄宽时 month 值与 footer 会换行，卡片按 §3.1 增高；不截断“平均最高/最低”或年份说明。

### 4.4 写作时段 Time of day——白卡

- 角色：安静卡；图标容器为 `tertiaryContainer`；`schedule` 图标 +「写作时段 / Time of day」。
- 图表：按 `byHour` 每 3 小时聚合的 8 根柱（00–03、03–06……21–24）；圆角轨道 + 圆角填充。最高桶用 `tertiary` 实色，其他用 tertiary 与卡面混合后的中深色（浅色 70%、深色 50%；均保证非文本对比约 ≥3:1），轨道只作背景。
- 轴：0 / 6 / 12 / 18 / 24；不显示逐柱数值。峰值用底部 `insight-note` 胶囊说明，如「最多：18–21」/“Most: 18–21”。这取代当前只有无障碍描述、视觉上不显示高峰时段的情况。
- 数据：分组与现有 `WritingStats.byHour` 相同，峰值是该 3 小时桶；不新增统计字段。无数据时在图表区居中显示 `footprint_empty_chart`。
- 视觉层级：大数字不在本卡；卡片由标题、图表、轴和峰值说明组成。3 小时桶比旧的 24 小时全宽视图粗，但它是固定半宽卡下的稳定选择；不再提供 24 根柱的隐藏变体。
- 无障碍：合并摘要沿用当前“写作时段：HH–HH 最多，共 N 段”的口径并与可见峰值一致；8 根柱不是独立焦点；轴和峰值文字可读。

### 4.5 星期分布 Weekday——白卡

- 角色：安静卡；图标容器为 `secondaryContainer`；`calendar_view_week` 图标 +「星期分布 / Weekday」。
- 图表：`byWeekday` 7 根柱，底部是现有窄星期标签；星期顺序按设置里的周起始日旋转（与当前 `WritingStatsAggregator` 一致）。峰值用 `secondary` 实色，其他柱用 secondary 与卡面混合的中深色（浅色 70%、深色 50%）。
- 峰值说明沿用现有 `footprint_weekday_most`，如「最多：五（28 天）」/“Most: F (28 days)”；不新增星期计算口径。
- 空数据：在图表区居中显示 `footprint_empty_chart`；7 个星期标签可以保留或随空态隐藏，以视觉统一为准，但不改变摘要。
- 无障碍：摘要保留“最多星期 + 天数”；柱形不单独朗读；高对比模式下所有柱用更强 role 色和更粗边界，标签始终可见。

### 4.6 最近 12 个月 Last 12 months——白卡

- 角色：安静卡；图标容器为 `primaryContainer`；`calendar_month` 图标 +「最近 12 个月 / Last 12 months」。头部右侧 pill 显示现有 `footprint_this_month_days_value`，如「本月：9 天」。
- 图表：`byMonth` 的 12 根柱（含当前月），柱顶显示当月天数，底部显示现有短月份名；当前月用 `primary` 实色和 `primary` 数字，其他月用 primary 与卡面的混合中深色。轴与标签不新增刻度体系。
- 数据：`byMonth` 12 个月升序；当前月是最后一项。`thisMonthDays` 用于头部 pill，`byMonth.last().days` 用于最后一根柱；两者口径保持现有实现，不在这里改写公式。空数据时在图表区居中显示 `footprint_empty_chart`，头部 pill 显示 0，不显示空的 0 柱假数据。
- 窄宽/英文时头部标题与 pill 可能换行；卡片高度增长，12 列仍不裁切。2× 字号下沿用现有紧凑数字月份轴或等价的可读处理，不把 12 个月硬挤成重叠文字。
- 无障碍：摘要覆盖当前月与年度趋势（现有摘要至少包含本月天数和近半年最大值；若保留全部 12 个柱顶值作为可见信息，应按“可见即等价可读”补全摘要或暴露可读数值）。柱不单读。

## 5. 颜色、字体、形状、间距与阴影

### 5.1 颜色角色

| 用途 | 角色 | 说明 |
|---|---|---|
| 页面底 | quiet 背景（浅色 `#F8F3FD` 示例 / 深色深底） | 设计图紫色为动态取色示例；实现只走主题角色/fallback |
| Hero | primaryContainer → secondaryContainer → tertiaryContainer 渐变 | 与设置/搜索 Hero 同一配方；PageSun 固定品牌色 |
| 累计卡 | `focusContainer`（浅色 primary / 深色 primaryContainer）+ on 角色 | 全页唯一焦点大色块 |
| 连续记录 | `tertiaryContainer` + onTertiaryContainer | 时间/节奏语义 |
| 月度之最 | `secondaryContainer` + onSecondaryContainer | 亮点/高光语义 |
| 白卡（时段/星期/12 个月） | quietCard（浅色 `surfaceContainerLowest` / 深色 `surfaceContainerLow`） | 图表、坐标和标签安静阅读 |
| 卡片图标 | 对应 `*Container` 底 + on 角色；焦点/彩色卡用前景低透明底 | 图标装饰不朗读 |
| 图表峰值柱 | 对应强 role：tertiary / secondary / primary | 形状高度 + 说明胶囊 + 颜色三重强调 |
| 图表非峰值柱 | 强 role 与卡面按 70%（浅）/50%（深）混合 | 约 ≥3:1 非文本对比；不是低对比“装饰” |
| 图表轨道 | surfaceContainerHigh | 只帮看范围，不承担数据 |
| 28 天网格有/无记录 | onTertiaryContainer 实心 / 空心 1px 内描边 | 以填充形态区别，不只靠深浅 |
| 焦点卡上的主色/文字 | onPrimary 或 onPrimaryContainer | 浅/深色分别由主题角色决定 |

- 焦点、彩色卡的文字一律使用对应 on 角色；标题、数值不靠透明度降低对比。设计图用色值只是动态取色示例，实现**不可**把 CSS 十六进制写进 Compose。高对比继续使用现有 `LocalIncreasedContrast` / `contentBorderStrong`。
- PageSun 固定品牌插画色不随动态色重算。
- 设计稿示例配色的主要文字对：浅色焦点卡 6.47:1、深色焦点卡 7.51:1、青绿/莓粉卡 13:1/7:1 以上、白卡 8:1 以上；图表非文本对比浅/深色均约 ≥3:1；峰值柱约 ≥5:1。真实 fallback/动态色须以现有对比测试和真机验证复核。

### 5.2 字体

- Hero：`heroDisplay` 64/60sp/900（现有）；支持句 `heroSupporting` 15/22sp/600；品牌 pill `overline` 10/14sp/700。
- 卡片标题：现有 16/20sp/700 的卡片标题角色（与 `optionTitle` 同级）；正文使用现有 `labelSmall`/`labelMedium`/body 角色。
- **新增数据字号（已确认，待实现）**（写入共享 `JustDiaryExpressiveType`，不是足迹页私有样式）：
  - `metricDisplay`：58/52sp、900、约 -4% 字距；只用于一张数据页的主数字（本稿「累计」）。
  - `metricFocus`：48/44sp、900；用于同一页的第二焦点数字（本稿「连续记录」当前值）。
  - 这两个角色已获确认、记入母本 §5.2，并已在共享 `JustDiaryExpressiveType` 中实现（`metricDisplay` / `metricFocus`）。不要再退回现有 `displayLargeEmphasized`/`displayMediumEmphasized` 或 `displayNumber`，也不要各页面手写新的 sp 值。
- 次级数字（累计的四项、最长连续、图表值）按现有 M3 `titleLarge`/`headlineSmall`/`titleMedium` 语气；用户见到的是现有字号的局部组合，不是另一套字体族。数字统一用等宽数字（tabular）和本地化千分位。
- 所有字号仍走 `DynamicTypeMetrics` 的逐档封顶；2× 内容不得裁切。
- 设计图用 Noto Sans SC / Material Symbols Rounded 渲染；实现继续用平台字体，不把字体打包进 APK。

### 5.3 形状与间距

- 卡片 28dp（`extraLarge`）；Hero 底部 32dp；卡片内 16dp 内边距；卡片间距 16dp（3.3.2 起）；页面左右 16dp；内容列最大 720dp。
- 卡片头图标容器 36dp、12dp 圆角（`medium`）；图标 20dp。月度之最内嵌 tile 16dp（`large`）；28 天格 4dp（`extraSmall`）；图表柱、轨道、pill 全圆角。
- 三张白色安静卡普通对比度**无描边**，只用 quietCard 填充和轻量 `card-shadow`（参考设置页安静卡）；焦点与彩色卡靠色块层次，不叠描边或厚阴影；高对比才加 1.5dp 强描边。装饰圆限制在卡片圆角内。
- 不再出现用户拖拽/缩放的尺寸档位、角标、编辑按钮或恢复默认的半径/尺寸。
- 所有尺寸来自母本 §6/§7 映射；不新增一套只有足迹页拥有的圆角/间距。

## 6. 图表语言

- 三张时间图共用一个“柱形语言”：柔和但可辨的圆角轨道、粗圆角柱、高对比峰值柱、可见的峰值/月度说明。颜色按数据域分配：时段=tertiary、星期=secondary、12 个月=primary。
- 图不加入网格线、图例、hover、点击数据点、缩放或排序。Time/Weekday 的每根柱不标数值；用可见峰值说明和既有合并语义摘要表达关键结论。12 个月在柱顶保留当月天数（与现有）并用当前月强调。
- 数据计算继续复用现有 `WritingStats` / `WritingStatsAggregator` 字段与分组；不新增“平均写作时间”等指标。
- 空数据图表显示 `footprint_empty_chart`，而不是全 0 的柱或无意义坐标模型。空数据的整页效果见 [空态设计图](design-proposal/footprint-expressive-empty.png)。
- 不把图表做成“卡片内的卡片”；轨道、柱和标签都属于同一张卡，不另加可点击区域。

## 7. 状态

| 状态 | 表现 |
|---|---|
| 正常有数据 | 六张卡全部显示；示例数据见设计图（128 天、342 段、86,420 字等）；统计口径来自真实聚合 |
| 无数据（`WritingStats.isEmpty`） | 六张卡仍然存在；累计为 0，连续为 0 + 全空心 28 天格，月度之最显示 `footprint_empty_chart`，时段/星期/12 个月在图表区显示同一个空提示，12 个月头部 pill 为 0 天。不新增写作 CTA 或提示按钮 |
| 初始加载 | 维持当前 `EMPTY_STATS` 的首帧行为；不新增骨架屏或全屏 spinner（避免引入新的状态语义） |
| 重新聚合 | 保留旧值并继续显示现有内容；页面顶部可用 3dp 线性进度条/等价细线提示（沿用现有重建语义），不替换卡片、不阻塞滚动、不改变布局 |
| 读取失败 | 维持当前回退语义：记录日志并显示空统计，不新增自定义错误卡或重试按钮 |

- 设计图所有数字、月份、年份覆盖数是按当前样例数据生成的示意；例如最佳月份、平均每月天数、18 个去重地点等只用于展示层级，不应当当作写死的 UI 文案。
- 重新聚合的进度条在设计图中不出现；后续实现沿用当前 `rebuilding` 行为即可，若保留进度条必须不引起卡片位移。
- 无数据态的页面仍可能显得“空”；若以后想要“首次使用引导”，那是新的产品行为（需要 CTA/导航语义），不在本次设计里偷偷加入。

## 8. 动效

- **移除**：长按开始排序、拖动浮层、目标卡高亮、自动滚动、拖动结束落盘动画；缩放手柄的跟手变化；隐藏/显示与恢复默认的布局重排动画；编辑态的 `animateContentSize` 与 haptic 反馈。这些随功能一起移除，不留“看不见的拖拽”。
- **保留**：现有图表首次出现时柱形从基线生长（`JustDiaryMotion.SlowMs`，受 `rememberReduceMotion` 控制）。新的图表语言不增加逐柱 stagger、计数递增、循环闪光或滚动视差。
- **Hero**：不要求动效；如沿用母本的 PageSun 一次性入场，最多一次，reduce-motion 直接到终态；键盘、页面切换由根导航维持。
- **数据更新**：旧值保留到新统计到达；没有新布局动画。高度只在本地化/字体放大时变化，不做 animateContentSize 的“弹一下”。
- 所有卡片都不可点击，因此没有 ripple/按压形状需要设计；以后若增加交互，按母本 §6.1 同形反馈执行。
- reduce-motion 下柱形直接显示最终高度；图表、说明和空态内容不丢失。

## 9. 响应式、窗口与系统区域

- **正常手机（约 393dp）**：按 §3 bento；Hero 全宽，内容列 393dp。
- **360dp 窄屏与英文**：保持同样顺序与 bento；标题/说明换行，卡片按内容增高，同一行等高；已在英文 360dp 下检查没有文字被裁掉。`width=360` 是设计源里的本地检查参数，不是产品开关。
- **宽屏（如 840dp）**：仍是居中四列网格，最大 720dp，不 split；Hero 背景满宽，文字与卡片在同一 720dp 内容列。设计图以英文验证长标签。现有 `AdaptiveLayout` 的分栏阈值不用于足迹页，本次也不新增分栏。
- **底部 dock**：仍是现有悬浮 ExpressiveNavigationBar；设计图不画 dock 只是沿用设置/搜索设计图的展示惯例。内容滚动到底部时不被 dock 或导航条遮住。
- **大字号**：`fontScale ≥ 1.5` 时（以及内容宽不足 320dp 时）成对卡改为整行单列，卡片高度按内容增长；Hero 允许缩小页面标题/隐藏 PageSun，支持句可换行；不裁切标题、支持句或卡片数值。图表继续显示，月份标签使用现有紧凑数字轴或等价处理，避免 12 个长月份名重叠。
- **窗口变化**：布局只有“标准 bento”和“可访问性单列”两种设计状态；切换时保留滚动位置、数据、设置与选中 tab。没有本地布局状态需要恢复。
- **状态栏**：Hero 全宽渐变必须铺到状态栏下，状态栏内容避让 `safeDrawing` 顶部；状态栏图标明暗继续由主题处理。实现时 Footprint 需显式顶栏 opt-in（`AppTab.drawsBehindStatusBar` 或后续泛化），不改动其他页面；当前 Settings 的 opt-in 不代表 Footprint 已具备。
- **IME/横屏**：本页没有输入框；横屏/大幅窗口沿用同一内容列与固定 bento；不因旋转丢失数据或设置。
- 导航栏、系统栏和页面 insets 的通用规则沿用母本 §7.4；不要把 status bar padding 直接加到页面外层或使用负 padding。

## 10. 无障碍与高对比

- **标题层级**：Hero 的「足迹 / Footprint」为页面 heading；每张卡标题为 heading 或至少作为卡片合并语义的名称；装饰图标、圆、轨道不朗读。
- **卡片语义**：六张卡都不可点击，不设置 button/clickable 角色。每卡提供一个合并摘要（当前实现已有 `footprint_a11y_*`）；摘要要与新设计中**可见的数值**对应，至少覆盖：累计 9 个可见值、连续当前/最长与最近 28 天活跃情况、月度之最最高/最低/覆盖/平均、写作时段峰值、星期峰值、12 个月当前值和趋势。图表柱、坐标、装饰不重复朗读。
- **纯视觉信息的替代**：28 天网格、峰值柱的颜色高亮、12 个月的逐柱数值不能只靠视觉/颜色传达；用数值/说明胶囊 + 可读摘要补齐。若实现选择扩充现有摘要字符串，需中英同步。
- **对比**：文字与图表非文本对比按 §5.1 的数据；真实动态色/fallback 需用现有对比测试复核。高对比模式下卡片加 1.5dp 强描边，柱形使用更强角色，空/实心日格以形态而非仅靠颜色区分。
- **字数放大**：所有字号经 `DynamicTypeMetrics` 封顶；卡片以内容增高、成对卡等高；2× 时单列。不得使用 `maxLines=1`/固定高度裁掉“当前连续”等关键标签。
- **触控**：页面内没有新可点控件；底部导航保持 ≥48dp。移除编辑模式也移除了隐藏/拖拽/尺寸等无等价键盘操作的自定义动作；不再保留会误导读屏的 `customActions`。
- **减少动态效果**：柱形生长直接终态；页面没有其他循环/交错动效。
- **本地化**：中文/英文使用同一套数据格式与标签；月份、星期、数字按现有 `DateFormats`/`NumberFormat` 输出。**设计图用英文宽屏检查长标签**；360dp 英文检查了卡片标题、月度之最和说明胶囊的换行。
- 设计图中的品牌 `JUSTDIARY`、时间 9:41、数据数值与状态为示意；实现使用真实数据。

## 11. 文案与资源

### 11.1 新增（建议名）

| 资源名（建议） | 中文 | English | 用途 |
|---|---|---|---|
| `footprint_tagline` | 把写下的日子，连成你的足迹。 | The days you wrote become your path. | FootprintHero 支持句 |
| `footprint_time_most` | 最多：%1$s | Most: %1$s | 写作时段的峰值胶囊（与现有 `footprint_weekday_most` 分开） |

- 需要与现有 `footprint_a11y_streak`、`footprint_a11y_overview`、`footprint_a11y_monthly` 等保持一致：如果可见内容增加，后续实现需扩展合并摘要/补足可读文本；新名字在实现时定，本文不冻结未确认的字符串。
- 图标（已确认新增）：Hero 品牌 pill 复用现有 `directions_walk`；时段复用现有 `schedule`；12 个月复用现有 `calendar_month`；新增 `insights`（累计）、`local_fire_department`（连续）、`emoji_events`（月度之最）、`calendar_view_week`（星期分布）。

### 11.2 复用现有

- 页面与卡片标题：`footprint_title`、`footprint_card_overview`、`footprint_card_streak`、`footprint_card_time_of_day`、`footprint_card_weekday`、`footprint_card_monthly`、`footprint_card_monthly_best`。
- 数值标签：`footprint_days`、`footprint_blocks`、`footprint_chars`、`footprint_images`、`footprint_locations`、`footprint_stat_places`、`footprint_this_month_days`、`footprint_this_month_blocks`、`footprint_avg_chars`、`footprint_current_streak`、`footprint_longest_streak`、`footprint_recent_28`。
- 图表说明：`footprint_weekday_most`、`footprint_this_month_days_value`、`footprint_empty_chart`。
- 月度之最：`footprint_month_best`、`footprint_month_worst`、`footprint_month_avg_format`、`footprint_month_total_format`、`footprint_sample_insufficient`、`footprint_sample_years`、`footprint_avg_month_days`。
- 无障碍：现有 `footprint_a11y_*` 继续作为基础；新增可见值需同步语义，不在设计稿里伪称已有。
- 配置：周起始、语言、时区与暗色/浅色、动态色/fallback 仍由现有设置与主题提供。

### 11.3 已移除（3.3.0）

仅用于自定义/布局的资源与入口已删除：`footprint_customize`、`footprint_reset`、`footprint_reset_title`、`footprint_reset_msg`、`footprint_reset_confirm`、`footprint_done`、`footprint_edit_title`、`footprint_edit_hint`、`footprint_hidden_cards`、`footprint_show`、`footprint_show_card`、`footprint_move_up`、`footprint_move_down`、`footprint_size_value`、`footprint_size_action`、`footprint_hide_card`。`FootprintLayout` / `FootprintLayoutStore` 与根容器中的 `footprintLayout` 注入同样已删除；旧的设备本地布局键保留也不会影响固定页面，无 `.jdiary` 迁移问题。

## 12. 已确认的设计决策（2026-12-27）

1. **固定版式**：六张卡的顺序、列宽与基准高度按 §3.1（累计 4/4×260、连续与月度之最 2/4×252、时段与星期 2/4×286、12 个月 4/4×280）；在 `fontScale ≥ 1.5` 或内容宽度不足 320dp 时，成对卡按同序改整行单列。基准高度只在本地化/字号需要时等高增长，用户不能调整大小。
2. **数据呈现**：写作时段固定为 8 个 3 小时桶，保留半宽卡；不再提供 24 根小时柱的旧大尺寸视图。累计卡纳入原本只有放大后才出现的次要指标（共 9 项），连续卡固定显示最近 28 天，月度之最固定显示覆盖率与月均。
3. **新增数据字号**：`metricDisplay`（58/52sp/900）与 `metricFocus`（48/44sp/900）确认加入共享 `JustDiaryExpressiveType`，仅用于数据页并经 DynamicTypeMetrics 封顶。
4. **图标**：确认新增 `insights`、`local_fire_department`、`emoji_events`、`calendar_view_week`；其余 `directions_walk`、`schedule`、`calendar_month` 复用现有。
5. **新文案**：确认采用 `footprint_tagline` 与 `footprint_time_most` 的中英文及资源名。
6. **无数据体验**：确认保留六张卡片（零值、空心日格与 `footprint_empty_chart`），不新增写作 CTA；如以后要改成首次使用空页，属于新的产品行为，需另行确认。
7. **品牌 pill**：所有页面统一为「页面图标 + JUSTDIARY」、**不带版本**；设置页也跟随这一规则，完整版本只在关于卡显示。设置页旧版本 pill 与三个 Hero 的版本后缀已随 3.3.0 移除，设计源、图稿与实现一致。
8. **Hero 和文字**：保留 64sp Hero、PageSun 与静态支持句；卡片不叠压 Hero；Home 和 Diary 设计沿用同一套品牌 pill、Hero 渐变和卡片规则（见后续设计记录）。

## 13. 后续实现边界

- 设计阶段只提交设计规范、设计源和图片；3.3.0 实现已移除 `FootprintScreen` 的 `layout/customizing/onCustomize/onToggleCard/onSetCardSize/onMoveCardTo/onResetLayout/onRequestReset/onDismissReset/resetPrompt` 等入口；手势、`BackHandler`、`ResizeHandle`、`FootprintEditFooter`、布局边框高亮和拖拽浮层；`FootprintViewModel` 的 layout/customizing/reset 状态与相关方法和 `FootprintLayoutStore` 注入。`WritingStats*` 未改。
- 然后接入 UI：`FootprintHero`（或复用共享 Hero 配方）和六张固定 `Footprint` 数据卡；卡片顺序/span/基准高度来自固定常量，而不是用户配置；保留现有统计读取、重建和格式化实现。
- 顶部沉浸：需要在根导航显式让 Footprint（以及已确认设计中的 Search）处理安全区；设计阶段没有改 `AppTab` 或 `RootScreen`。
- 进一步共享：Hero 大字号/窄宽适配、数据字号、数据卡头与图表语言应回写母本；不要把这些规则复制到其他页面。
- 迁移/数据：布局仅是设备本机偏好，不在 `.jdiary` 中；固定页面不再读取它，用户数据/日记/统计不受影响。旧键可以在实现时清理，不需要数据迁移。
- 文档与测试：3.3.0 已更新 [docs/screens/footprint.md](../docs/screens/footprint.md)，删除布局/编辑态存储测试并重写为固定版式、无自定义入口、空数据、8 个 3 小时桶、大字号单列、旧布局键无效与存储清理测试；截图基线新增/更新首屏浅深、完整页浅深、宽屏、空数据、320dp、2.0×、高对比与 reduce-motion。

## 14. 验收清单（实现后对照）

### 行为与结构

- [ ] 六张卡始终按固定顺序全部显示；页面没有“自定义”、编辑态、排序/缩放/隐藏/恢复默认入口，也没有隐藏卡区域。
- [ ] 累计、连续、月度之最、时段、星期、12 个月仍使用现有统计口径；星期按周起始旋转，月度之最的 average/total 分支保持，空数据、少量数据与重新聚合行为正确。
- [ ] 卡片布局顺序、列宽、基准高度如 §3；卡片不点击、不拖拽、不缩放；没有新按钮、CTA、点击详情或额外统计。
- [ ] 移除自定义后没有残留的无障碍 custom actions、旧布局读取、本机布局状态或“恢复默认”对话框；旧布局键不影响页面。
- [ ] 页面在 360dp 英文、393dp 中文、840dp 宽屏和 2× 字号下无裁切、无重叠、无横向溢出；滚动位置/数据在窗口变化后保持。
- [ ] `WritingStats` 为空时六张卡仍正确展现零值/空提示，不出现数字错配或“找到/最多”误导；无数据不显示虚构月份值。

### 视觉与状态

- [ ] Hero 是设置/搜索同源的三容器渐变 + PageSun + 品牌 pill；无版本、无数据、无动作、无卡片叠压；顶部铺到状态栏下且内容避让安全区。
- [ ] 累计是唯一焦点卡；连续/月度之最/三张图表卡的色彩角色、图标头、圆角、间距按本文和母本执行；无数据态与空提示统一。
- [ ] 累计的 9 个值、连续的当前/最长/28 天、月度之最的最高/最低/覆盖/月均、时段峰值、星期峰值、12 个月的 12 个值和本月 pill 都与真实统计一致。
- [ ] 图表轨道/柱形、峰值色、说明胶囊、空态居中、月度柱顶值和当前月强调符合 §4/§6；没有旧的自定义尺寸/高度变体残留。
- [ ] 设计图中的样例值、月份、覆盖年数、前缀/占位只是示意，实际文案来自资源与真实数据。

### 无障碍与系统

- [ ] 页面与卡片标题 heading 语义；卡片合并摘要覆盖可见数值；峰值和空提示不只靠颜色；28 天网格有等价说明。
- [ ] light/dark/高对比/2×/英文/宽屏/空态/重建检查；文字对比 ≥4.5:1，图表非文本对比约 ≥3:1，卡片高对比强描边；字号经 DynamicTypeMetrics 封顶。
- [ ] reduce-motion 下柱形直接落终态；没有循环/交错动效；移除自定义后没有误导读屏的编辑动作。
- [ ] 底部导航、状态栏和导航条 insets 正常；页面可滚动到底且不被 dock 遮挡；顶部沉浸 opt-in 只作用于需要的页面。
- [ ] 实现后更新截图基线（已有 light/dark/2×/高对比参考；规划新增 360dp 英文、宽屏、空态）、相关测试和 `docs/screens/footprint.md`。本轮没有代码/测试/截图基线变更。

## 15. 设计资产与验证记录（2026-12-27 初版；2026-12-28 按 3.3.3 同步）

- 设计图：
  - [footprint-expressive-viewport.png](design-proposal/footprint-expressive-viewport.png)（浅色首屏，393×852@2.75×，1081×2343）
  - [footprint-expressive-full.png](design-proposal/footprint-expressive-full.png)（浅色完整页面，393×1400@2.75×，1081×3850）
  - [footprint-expressive-dark-viewport.png](design-proposal/footprint-expressive-dark-viewport.png)（深色首屏）
  - [footprint-expressive-dark-full.png](design-proposal/footprint-expressive-dark-full.png)（深色完整页面）
  - [footprint-expressive-wide.png](design-proposal/footprint-expressive-wide.png)（英文宽屏，840×1400@2.75×，2310×3850；内容列最大 720）
  - [footprint-expressive-empty.png](design-proposal/footprint-expressive-empty.png)（中文无数据态完整页面，1081×3850）
- 设计源：[footprint-expressive.html](design-proposal/footprint-expressive.html)、[footprint-expressive.css](design-proposal/footprint-expressive.css)。场景参数：`scene=viewport|full|empty|wide`，`dark=1`、`lang=en`；`width=360` 是本地窄屏检查参数（用于验证英文换行和卡片等高增长，不是产品开关）。
- 关键视觉检查：浅/深色、宽屏、空态逐张查看；360dp 英文用设计源本地检查，没有文字裁切（页面高度因文本换行由标准宽度的 1400dp 增至 1459dp）。3.3.2 的 16dp 横纵间距 / 28dp 底部留白与 3.3.3 的安静卡轻阴影已回写并重新渲染。`fontScale ≥ 1.5` 的大字号单列/增高规则是设计规范，本设计阶段未单独出 2× 设计图。示例数字以真实 `WritingStats` 字段生成，空态用零值/空数组/`monthlyBest=null`。
- 颜色对比：用设计源示例色计算了主文字与图表柱对比；真实动态色/fallback 需由实现阶段的对比测试和真机复核。
- 设计阶段与 2026-12-28 图稿同步均未修改应用代码、资源、版本号、release notes、测试或截图基线；未打包、未上传。图稿用 Chrome headless 按原视口 2.75× 重新渲染；文档验证为 `python3 tools/verify_docs.py` 与 `git diff --check`（提交前执行）。字体目录不提交。

## 16. 实现记录（3.3.0，2026-12-27）

- `FootprintScreen` 改为 Hero + 固定六卡 bento 的 `LazyColumn`；`FootprintCards` 使用固定顺序与基准高度，成对卡在标准字号下等高，`fontScale ≥ 1.5` 或内容宽 `< 320dp` 时按同序单列；卡片不设置点击或自定义动作，整卡合并摘要覆盖可见值。`Footer` 不再有自定义、缩放、隐藏/显示或恢复默认。
- `FootprintViewModel` 只保留统计读取、重建与旧值保留；`FootprintLayout` / `FootprintLayoutStore`、AppContainer 注入、相关字符串、布局/存储测试全部删除。旧的 `footprint_layout` 设备键保留但不被读取。
- Hero 复用共享 `ExpressivePageHero`（行走图标品牌 pill、`footprint_tagline`、PageSun）；大字号下 PageSun 让位、文字获得整行宽度。`AppTab.Footprint.drawsBehindStatusBar = true`，页面内部消费 `safeDrawing` 顶部。
- 共享 `JustDiaryExpressiveType` 新增 `metricDisplay`（58/52/900）与 `metricFocus`（48/44/900）；累计、连续、月度之最、8 桶时段、星期与 12 个月均使用既有 `WritingStats*` 字段。320dp 与大字号的 12 个月轴使用数字月份，360dp 正常字号保留短月份名并避免裁切；图表保留首次生长动画并对 reduce-motion 直接落终态。
- 文案 `footprint_tagline` 与 `footprint_time_most`、图标 `insights` / `local_fire_department` / `emoji_events` / `calendar_view_week` 已加入；卡片摘要扩充了可见值、最近 28 天、逐月天数、月度最低/覆盖/月均等无障碍文本。
- 验证：`FootprintScreenTest`、`FootprintTypographyFitTest`、既有 `WritingStatsAggregatorTest` / `WritingStatsPerformanceTest` 与原截图预览更新；新增 `C53FootprintExpressivePreviews` 覆盖完整页浅/深、宽屏、空数据、320dp、reduce-motion。具体测试/截图数量与逐张审查记录见 `.refactor/STATE.md` 与 `docs/ui-audit/3.3.0/`。真机 TalkBack / 动态色 / 高对比 / reduce-motion 抽检仍待人工。
