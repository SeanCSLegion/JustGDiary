# 03 · 足迹：时间维度写作 dashboard

> 对应需求三。前置决策：D5、D6、D8。  
> 目标：删掉“地点树/年份/地点统计”，把足迹页改成以**时间与写作习惯**为中心的卡片 dashboard；卡片可显隐、改尺寸、调顺序。

---

## 1. 现状（1.5.8）

- 数据源：`DiaryRepository.allFootprintRows()` → `FootprintRow`（片段 + 日期 + 地点列）。
- 聚合：`FootprintAggregator` 建国家→省→市树，统计省/市/国家/片段/天数，按年出柱状图。
- 页面：年份胶囊 + 时间筛选 + 5 格统计 + 年度趋势 + 地点清单。
- 所有卡片固定布局，不能自定义。
- 页面顶部摘要“已标注 N 处 · 未记录 M 篇”。

需求改为时间统计后，这套**地点聚合与树全部退场**；`FootprintAggregator`、`FootprintViewState`、`FootprintRow` 的地点字段、`allFootprintRows()` 的地点查询都不再需要（可保留旧模型一版，但不要让 UI 依赖）。

---

## 2. 目标页面

```
足迹                               [自定义]
你的写作节奏

┌──────────────────────────────────────────┐
│ 累计                                      │  4×2
│ 128 天   342 段   86,420 字   57 张图   23 个地点 │
└──────────────────────────────────────────┘

┌───────────────────┐  ┌───────────────────┐
│ 连续记录           │  │ 写作时段           │  2×2 / 2×4
│ 当前 6 天          │  │ 上午 ██████        │
│ 最长 21 天         │  │ 下午 ███           │
└───────────────────┘  └───────────────────┘

┌──────────────────────────────────────────┐
│ 最近 12 个月                              │  4×4
│  ▁ ▃ ▅ ▂ ▇ ▄ ▆ ▃ ▅ █ ▄ ▆                  │
└──────────────────────────────────────────┘

┌───────────────────┐  ┌───────────────────┐
│ 星期分布           │  │ 月度之最           │  2×4 / 2×2
│ 一 ████            │  │ 十月平均 8.3 天     │
│ 二 ██████          │  │ 二月平均 2.1 天     │
└───────────────────┘  └───────────────────┘
```

- 竖屏 4 列网格，页面左右 16dp；宽屏内容最大 720dp 居中。
- 卡片间距 12dp；卡片圆角 16dp；`surfaceContainerLow`。
- 页头右侧一颗「自定义」图标按钮（`tune`），进入布局编辑。
- 没有数据时，仍显示卡片骨架与 0 值；不要整页空态（可给一条“写下第一篇日记…”引导，但卡片保留）。

---

## 3. 统计口径（必须先统一）

所有统计基于 `edit_block.start_time_utc` 与 `diary.day_key`，时区用设备当前时区，周起始用设置 `week_start`。

| 指标 | 口径 | 说明 |
| --- | --- | --- |
| **天 / 记录天数** | `distinct day_key`，且当天至少有一个片段 | 页面上的“共写了 N 天” |
| **段 / 片段数** | `edit_block` 行数 | 一次写作会话；同一片段可含多张地点卡 |
| **字 / 字数** | 正文纯文本的**非空白 Unicode 码点**数 | 不含地点卡、图片、列表标记、空白、零宽字符；中英文都按字符计 |
| **图片** | `style=image` 的内容段数量 | 同一片段多图按张数 |
| **地点** | `style=location` 的内容段数量 | 副文案可显示“去重地点 N 处” |
| **当前连续** | 从今天（或昨天）向前连续有记录的天数 | 今天没写但昨天写了 → 从昨天算；最后记录早于昨天 → 0 |
| **最长连续** | 历史最长连续有记录天数 | 并列时取最早一段 |
| **时段** | 按片段 `start_time_utc` 转本地小时分桶 | 4 档：00–06 / 06–12 / 12–18 / 18–24；8 档：3 小时；24 档：逐小时 |
| **星期** | 按本地日期的星期分桶 | 用 `week_start` 决定显示顺序；按**天数**计 |
| **月度** | 按本地年月分桶 | 最近 12 个月（含本月），柱高=当月记录天数 |
| **本月** | 当前自然月记录天数 / 片段数 | 月度卡的角标或副文案 |
| **月均之最** | 对 1–12 月分别求“有记录天数”的跨年平均 | 只统计数据覆盖到的年份；样本不足 2 年时显示总量并标注“样本不足” |

### 3.1 为什么“字”按字符而不是词

- 中文没有空格分词；按词计会让中文用户觉得数字偏小。
- 英文按字符计虽然不等于“words”，但跨语言一致、可解释；文案写“字”而不是“words”。
- 不计空白、换行、列表符号、图片/地点占位；不计地点卡地址。

### 3.2 为什么“星期”按天数

- 用户问的是“哪些天写得最多”，是习惯问题；一天写 3 段不应让星期三变成 3 倍。
- 卡片副文案可补“共 N 段”，但柱高用天数。

### 3.3 连续天数的边界

- 以 `day_key` 为准，不重新按 `start_time_utc` 折算（`day_key` 已是归属日）。
- 跨年、跨月连续正常计算。
- 今天没写：当前连续从昨天开始算；如果昨天也没写 → 0。
- 未来日期不参与（正常数据不应有）。
- 最长连续按排序后的 distinct day_key 扫描；闰年/时区变化由 `LocalDate` 处理。

### 3.4 月度之最的样本规则

- 数据覆盖年份 = 有记录日记的年份。
- 对每个日历月，分母 = 覆盖年份中“该月至少有 1 天记录”的年份数？还是所有覆盖年份？
  - **建议**：分母 = 数据覆盖的年份数；没有记录的月按 0 天计入。这样“二月平均 2.1 天”不会因为只统计有记录的年份而虚高。
  - 若覆盖年份 < 2：显示“样本不足”，并显示总天数最高/最低的月份，不显示“平均”。
- 结果为空：卡片显示“还没有足够数据”。

---

## 4. 卡片目录

| ID | 名称 | 默认尺寸 | 可选尺寸 | 内容 | 空态 |
| --- | --- | --- | --- | --- | --- |
| `overview` | 累计 | 4×2 | 4×2 / 4×4 | 天数、片段、字数、图片、地点；4×4 追加“去重地点/本月” | 全部 0 |
| `streak` | 连续记录 | 2×2 | 2×2 / 2×4 | 当前连续、最长连续；2×4 追加最近 28 天小方块 | 0 / 0 |
| `time_of_day` | 写作时段 | 2×4 | 2×2 / 2×4 / 4×4 | 4 / 8 / 24 档柱状或条带 | 0 |
| `weekday` | 星期分布 | 2×4 | 2×2 / 2×4 / 4×4 | 7 根柱；最高日高亮 | 0 |
| `monthly` | 最近 12 个月 | 4×4 | 2×4 / 4×4 | 12 根柱 + 本月角标 | 0 |
| `monthly_best` | 月度之最 | 2×2 | 2×2 / 2×4 | 平均最高/最低月；样本说明 | “样本不足” |

- “4×2”指宽 4 列、高 2 个高度单位；用户需求里的 2×2、2×4、4×4 都覆盖，另加 4×2 作为全宽短卡。
- **“竖屏默认宽度为 4”按“网格宽度 = 4 个单位”理解**：新卡/未配置卡默认 `width=4`；默认布局中为了让 dashboard 有并排节奏，`streak`/`weekday`/`monthly_best` 初始为 2 宽，用户可在自定义里改回 4。若产品要求“所有卡默认 4 宽”，只改默认配置，不改网格实现。
- 高度单位建议 64dp：2 单位 ≈ 140dp，4 单位 ≈ 292dp；实际用 `heightIn(min=...)`，字号放大时卡片可长高，但网格仍按 span 计算行高。
- 默认显示：`overview`、`streak`、`time_of_day`、`weekday`、`monthly`、`monthly_best` 全部显示；用户可隐藏。
- 默认顺序：overview → streak → time_of_day → weekday → monthly → monthly_best。
- 尺寸能力按卡片声明，不允许 2×2 的 `monthly`（12 根柱放不下）等非法组合；布局存储要做 `sanitize`。

### 4.1 各尺寸的内容策略

**overview**

- 4×2：一行 5 个数字（天数/片段/字数/图片/地点），标签在数字下。
- 4×4：两行；第一行累计，第二行“去重地点 / 本月天数 / 本月片段 / 平均每天字数”。

**streak**

- 2×2：当前连续（大数字）+ 最长连续（小字）。
- 2×4：上方两个数字，下方最近 28 天的小方块（有/无记录）；不显示具体日期。

**time_of_day**

- 2×2：4 个时段横条。
- 2×4：8 个 3 小时时段柱。
- 4×4：24 根细柱 + 轴标签（0/6/12/18/24），或 24 格热力条；空间够时优先柱状。

**weekday**

- 2×2：7 根柱，不显示全部标签，只标最高/最低。
- 2×4：7 根柱 + 星期标签 + 数值。
- 4×4：7 组柱 + 平均线 + “最多：周三（32 天）”。

**monthly**

- 2×4：最近 6 个月（空间不足时自动降级），柱 + 月份简写。
- 4×4：12 个月 + 数值 + 本月高亮；不显示年份切换。

**monthly_best**

- 2×2：最高/最低两行，例“十月 · 平均 8.3 天”“二月 · 平均 2.1 天”。
- 2×4：再补一句样本年份与“平均每月 N 天”。

### 4.2 图表与视觉

- 柱色 `primary`；弱化网格 `outlineVariant` @70%；数值 `labelSmall`。
- 不使用第三种强调色；最高值可用 `primary` 实心 + 其它 60% 透明度，但必须同时有文字说明。
- 数字用 `tabular` 等宽数字，避免跳动。
- 动画：
  - 首次进入/数据变化：柱从 0 长到目标，350ms `FastOutSlowIn`；
  - 卡片尺寸变化：`animateContentSize` 220ms；
  - 重排：`animateItem` 220ms；
  - `LocalReduceMotion` 开启时全部 0ms/淡入。
- 不要做无限循环动画、粒子、渐变扫光。

---

## 5. 布局自定义

### 5.1 数据模型

```kotlin
enum class FootprintCardId { Overview, Streak, TimeOfDay, Weekday, Monthly, MonthlyBest }

data class FootprintCardConfig(
    val id: FootprintCardId,
    val visible: Boolean = true,
    val width: Int = 4,   // 2 or 4
    val height: Int = 2,  // 2 or 4
)

data class FootprintLayout(val cards: List<FootprintCardConfig>)
```

- 存储：`SharedPreferences("footprint_layout")` + JSON，带 `version = 1`。
- 不放进 `settingsJson`：这是**设备布局**，不是跨端偏好；导出备份不携带（或携带也不应覆盖另一台设备的布局）。
- 默认值由 `FootprintLayoutDefaults` 提供。
- 读取时：
  - 未知 id 丢弃；
  - 重复 id 只保留第一次；
  - 缺失的卡片补到末尾（默认可见）；
  - 非法尺寸回退到该卡默认尺寸；
  - 至少保留一张可见卡片；若用户全部隐藏，自动恢复 `overview`。
- 写入串行化（与设置写入同样的 `Mutex` 思路）。

### 5.2 编辑入口

**P0（必须）**：页头右侧「自定义」→ `ModalBottomSheet`：

```
自定义足迹卡片
[恢复默认]
☰ 累计            显示 ●   尺寸 [4×2 ▾]
☰ 连续记录        显示 ●   尺寸 [2×2 ▾]   ↑ ↓
☰ 写作时段        显示 ●   尺寸 [2×4 ▾]   ↑ ↓
...
[完成]
```

- 每行：拖拽把手（视觉）、名称、显隐开关、尺寸下拉、上移/下移按钮。
- 上移/下移按钮是**无障碍主路径**；拖拽是 P1 增强。
- 尺寸下拉只列出该卡允许的尺寸；选择后立即预览（sheet 后面的页面同步变化）。
- 恢复默认需要二次确认（避免误触）。
- 关闭 sheet = 保存；没有“取消”概念（或提供“取消”恢复打开前快照——二选一，建议即时保存 + 恢复默认）。

**P1（增强）**：直接在主网格长按卡片进入编辑态，拖拽排序；保留上移/下移的无障碍动作。若工期紧，2.0 可以只做 P0。

### 5.3 网格实现

- `LazyVerticalGrid(columns = GridCells.Fixed(4))`；每个卡片 `item(span = { GridItemSpan(config.width) })`。
- 高度：`Modifier.height(cardHeight(config.height, fontScale))`，或 `heightIn(min=...)`；同一行的 2 宽卡片要等高，避免参差。
- 卡片顺序 = `layout.cards` 顺序；`LazyVerticalGrid` 自动把 2 宽卡片并排。
- 重排：修改 list 顺序即可；用 key = card id 保持状态。
- 编辑态可以给卡片加 2dp `primary` 描边和拖拽把手，但不改变内容布局。
- 横屏/宽屏：仍 4 列，内容最大 720dp 居中；不做左右分栏（统计 dashboard 不需要）。

### 5.4 与页面滚动

- 页头固定，网格滚动；自定义按钮固定在页头。
- 编辑 sheet 打开时，网格仍可见（`ModalBottomSheet` 默认遮罩）；尺寸变化要即时反映。
- 不要嵌套滚动：图表内部不滚动；`monthly` 12 根柱固定宽度。

---

## 6. 数据管线与性能

### 6.1 数据源

新增轻量查询（`DiaryRepository` 或独立 `WritingStatsRepository`）：

```sql
SELECT d.day_key AS day_key,
       b.start_time_utc AS start_time_utc,
       b.content_json AS content_json
FROM edit_block b JOIN diary d ON d.id = b.diary_id
ORDER BY d.day_key ASC, b.start_time_utc ASC;
```

- 只取三列，不取地点/搜索文本；避免 `SELECT *`。
- 在 `Dispatchers.IO` 读，`Dispatchers.Default` 聚合。
- 大数据量可分块读取 + 增量聚合，避免一次性持有全部 JSON；2.0 先做全量，基准超过预算再优化。

### 6.2 聚合器

`WritingStatsAggregator`（纯函数，JVM 可测）：

```kotlin
data class StatsBlockRow(val dayKey: String, val startTimeUtc: Long, val contentJson: String)

data class WritingStats(
    val totalDays: Int,
    val totalBlocks: Int,
    val totalChars: Int,
    val totalImages: Int,
    val totalLocations: Int,
    val distinctPlaces: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val byHour: IntArray,          // 24
    val byWeekday: IntArray,       // 7, 按 weekStart 顺序
    val byMonth: List<MonthBucket>,// 最近 12 个月，含 0
    val monthlyBest: MonthlyBest?,
    val thisMonthDays: Int,
    val thisMonthBlocks: Int,
)
```

- 输入 `today: LocalDate`、`weekStart`、`zoneId`，便于测试。
- 解析 `content_json` 一次，复用 `ContentFlatten.parseContent`；不要在每个卡片里重复解析。
- 字数统计：`ContentFlatten.flattenPart` 后 `codePoints().filter { !Character.isWhitespace(it) && it != 0x200B }`。
- 地点去重：优先 `country|region1|region2|region3`，缺失时用 `placeName|thoroughfare`；全部为空用 `lat/lng` 四舍五入到 4 位。不要用显示文本（精度变化会变）。
- 时区：`Instant.ofEpochMilli(startTimeUtc).atZone(zoneId)`；`day_key` 用于天数/连续，不重新折算。
- 排序：`dayKey` 字符串升序即可（`YYYY-MM-DD`）。

### 6.3 ViewModel 与缓存

- `FootprintViewModel` 改成：
  - `load()` / `reload()` 读统计行；
  - `rebuildAsync` 在 Default 聚合；
  - 保留旧 `WritingStats`，`rebuilding` 时顶部 2dp 进度条；
  - 代际号防止旧结果覆盖；
  - 只在新 `dataVersion` / 语言/周起始变化时重算；布局变化**不重算**，只重组。
- 数据量小（<2000 段）可以同步读后聚合；超过阈值再显示进度。
- 聚合结果缓存到 VM；切 Tab 回来不重算，除非 `dataVersion` 变了。

### 6.4 性能预算

| 场景 | 预算 |
| --- | --- |
| 10k 片段聚合（含 JSON 解析） | <150ms（基准机，Default 线程） |
| 首帧 | 不阻塞主线程；先显示旧数据/骨架 |
| 滚动 | 60fps；图表 Canvas 不每帧重建 |
| 布局变化 | 只重组，不重新聚合 |
| 内存 | 不持有全部 `ContentPart`；聚合后释放中间对象 |

---

## 7. 无障碍

- 每张卡片合并为一个语义节点，朗读摘要，不逐柱/逐数字刷屏。
  - 例：`累计：128 天，342 段，86420 字，57 张图片，23 个地点`。
  - `连续记录：当前 6 天，最长 21 天`。
  - `写作时段：上午最多，共 120 段`。
- Canvas 图表必须挂 `contentDescription`；不能只靠颜色/高度。
- 自定义 sheet：
  - 每行有“上移/下移”自定义动作或按钮；
  - 尺寸下拉有完整语义；
  - 显隐开关读“已显示/已隐藏”；
  - 恢复默认二次确认。
- 触控目标 ≥48dp；2×2 卡片内的“自定义”不能太小。
- 字号 2.0× 时，数字/标签不裁切；必要时卡片长高，不用缩小字号。

---

## 8. 测试清单

### 纯函数

- `dayKey` 跨年/跨月连续；今天未写/昨天未写/最后记录很久以前。
- 时段分桶边界：05:59/06:00/11:59/12:00/17:59/18:00/23:59。
- 周起始周一/周日；7 个桶顺序。
- 月度最近 12 个月：跨年、当前月、0 值月。
- 月均之最：1 年样本、2 年样本、某月 0 记录、除零。
- 字数：中英混合、emoji、空白、零宽、列表/待办/引用、地点/图片不计。
- 地点计数：多张卡、重复地点、缺地区、坐标去重。
- 布局 `sanitize`：未知 id、重复 id、非法尺寸、全部隐藏、缺卡片。
- `move` / `setSize` / `toggle` 纯函数。

### Compose / Robolectric

- 默认布局渲染 6 张卡；尺寸/顺序正确。
- 自定义 sheet：改尺寸、显隐、上移/下移、恢复默认；重启后保留。
- 2×2/2×4/4×2/4×4 混排不重叠、不裁切。
- 空数据/单条数据/大数据；加载中保留旧值。
- 深色/英文/2.0× 字号/横屏/折叠屏。
- TalkBack 摘要与自定义动作。

### 性能

- 10k 片段 fixture 聚合 <150ms；主线程无 `parseContent`。
- 滚动 dashboard 60fps；尺寸变化无长帧。
- 切 Tab 回来不重复聚合。

---

## 9. 任务拆解

| ID | 任务 | 优先级 | 依赖 | 产出/验收 |
| --- | --- | --- | --- | --- |
| F-01 | 冻结统计口径与卡片目录 | P0 | D5 | 本文档 §3/§4 定稿 |
| F-02 | `WritingStats` 模型 + 聚合器 | P0 | F-01 | 纯函数测试全绿 |
| F-03 | 轻量统计查询 + VM 改造 | P0 | F-02 | 后台聚合、旧值保留 |
| F-04 | 布局模型 + 存储 + sanitize | P0 | F-01 | 重启保留、非法值回退 |
| F-05 | 4 列网格 + 6 张卡（含尺寸策略） | P0 | F-02/F-04 | 混排不裁切 |
| F-06 | 自定义 sheet（显隐/尺寸/上下移/恢复） | P0 | F-04/F-05 | 交互测试 |
| F-07 | 图表绘制/动画/空态 | P0 | F-05 | 深色/减弱动态 |
| F-08 | 无障碍语义与动作 | P0 | F-05/F-06 | TalkBack 走查 |
| F-09 | 性能基准与优化 | P1 | F-03/F-05 | 10k <150ms |
| F-10 | 删除旧地点树/年份筛选/摘要 | P0 | F-05 | 无地点入口 |
| F-11 | 真机截图与走查 | P1 | F-05–F-09 | 证据入 `docs/ui-audit/2.0/` |
