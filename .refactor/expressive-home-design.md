# 首页 Expressive 设计（小调整）

- 状态：**已实现（2026-12-27）；2026-12-28 无描边修订与 issue #39 年视图遮挡修复已在 3.3.3 落地，设计源与 PNG 已按实现同步。** 用户已确认：首页 DayPanel 底部写作 CTA 移除（A），首页只保留唯一的 `HomeWriteFab`；顶栏 tonal 胶囊、secondary 墨条、纸卡、时间胶囊、字重与 FAB 外观均已落地。实现与验证记录见 §6.1。3.3.3 起普通对比度不画静息描边（顶栏胶囊、DayPanel 纸卡、HomeWriteFab 与共享底栏），以填充/间距/0–1dp 轻阴影区分；年历使用底栏上方的统一有效高度（§8）。设计图仍是概念样张，非 app 资源或像素基线；规则见 [描边规则与审计](expressive-outline-free-design.md)。
- 母本：[expressive-design-system.md](expressive-design-system.md)。
- 设计图与源文件索引：[design-proposal/README.md](design-proposal/README.md)。
- 设计源：[home-expressive.html](design-proposal/home-expressive.html) / [home-expressive.css](design-proposal/home-expressive.css)。场景参数：`scene=month|week|year|wide`，可加 `dark=1`、`lang=en`。

![首页浅色月态](design-proposal/home-expressive-month.png)

## 1. 命题与范围

方向是 **安静日历，清晰落笔**。首页已经有一个被用户认可的核心：连续月历、周态当天内容和年历三态，以及它们之间已经调好的 morph。本轮不把它改成另一个页面，只做三件事：

1. 把顶栏两枚胶囊收成同一套视觉语言。
2. 把“写今天”这一个动作做得更明确，并让它成为首页唯一的悬浮写作入口。
3. 让“有日记”的标记、当天面板的时间信息和写作按钮在首页内部说同一种话。

**只属于首页的写作入口**已经由用户确认：悬浮的“写日记 / 继续写日记”只在首页保留。日记阅读页的对应悬浮按钮移除（见 [expressive-diary-design.md](expressive-diary-design.md)）。FAB 的动作仍是直接进入编辑，卡片仍进入阅读；不改变这两个既有动作的分工。

### 1.1 明确的硬边界

以下内容不在本轮改动内，验收时按“没有变化”处理：

- `HomeViewMode { MONTH, WEEK, YEAR }`、三态状态机、切换触发条件、页面选择与返回逻辑。
- `HomeMotion.kt` / `homeMorphSpec` 的 600ms morph、慢速调试分支、reduce-motion 分支、周/年分页落定、月流惯性与跳月时序。
- `CalendarLayout` 的格位、行高公式、迷你月矩形、分栏阈值、月/周/年几何和 `MonthFlow` 的滚动几何。
- `CalendarCanvas.kt` / `MonthFlowCanvas.kt` 的绘制几何、点击命中与无障碍区域。
- 首页顶栏的 **64dp 正常字号布局** 与日历起点；`HomeTopBar` 仍使用现有的 48dp 触控下限与 `heightIn(min = ...)` 结构。
- 日历白底与前景关系：**不在 Calendar 背后加页面渐变，不加整页 Hero，不加 PageSun，不重做 Calendar 卡片底**（年历迷你月继续没有卡片底）。
- 首页底部导航的结构、选中态、指示器、路由与 48dp 触控。
- 现有文案与动作标签：`index_today`、`index_yesterday`、`index_tomorrow`、`index_days_ago/later`、`index_write`、`index_continue_write`、月份/年份/日期格式、a11y 标签；不新增可见文案。
- 数据读取、当天片段、跨日设置、周起始、农历显示条件、是否允许编辑历史等逻辑。

## 2. 视觉改动

### 2.1 顶栏：两枚同款 tonal 胶囊

月态与周态仍是左“年份 / 月份”、右“今天”两枚胶囊，位置、文本和动作不变。它们的**结构、内边距、字重和高度**保持一致，补上此前缺失的“同款”感：

- 视觉高度 44dp、圆角 22dp，触控/布局下限仍为 48dp；正常字号下整条顶栏仍是 64dp。
- 两枚都使用 `primaryContainer` 底与 `onPrimaryContainer` 文字；普通对比度**不再画描边**，由实心 tonal 填充与 1dp 轻层高区分（高对比保留 1.5dp 强描边）。
- 左枚保留 `chevron_left`，表示进年历或回月历；右枚继续**不加日历图标**（遵循此前“今天按钮不要日历图标”的迭代决定）。
- 文字 14sp/700、单行、不省略；日期格式、`contentDescription` 与 `stateDescription` 语义不变。
- 宽屏分栏的“今天”胶囊使用同一结构的紧凑版（38dp 视觉高度，仍不小于 48dp 触控）；顶部栏本来就在分栏时隐藏。
- 新胶囊不改变 `HomeTopBar` 的 a11y 文案：左枚仍按动作读“回到年历 / 回到月历”，右枚仍读固定的“回到今天”，当前日期放在 state description。

效果：顶栏只比原来更整、更有分量，不引入新的入口或层级。

### 2.2 日历：保持白纸，增强识别

日历的尺寸、行列、点击与无障碍坐标不变，也不添加背景图形；只在现有绘制参数内做轻量显示优化：

- 月/年大标题继续使用现有 32sp 槽位，字重收到更明确的 800 标题层；字号/行高/槽位高度不增。
- 日期数字、农历字号、选中圆、今天圆环的**尺寸与位置不变**。
- “有日记”标记从主线色的细线改为 **secondary 墨条**（短、圆角、居中在日号与农历之间）；它只表示“这天有内容”，不与主色选中圆抢夺注意力。选中日上的标记用 `onPrimary`。
- 选中日、今天与其他日期的现有优先级保持：选中是实心圆，今天未选中是圆环，其他日期是普通文本；不新增第三种状态。
- 顶栏下方仍直接进入白色日历。Calendar Canvas 继续画不透明的 `surface`，不尝试透出页面渐变。

### 2.3 当天面板与条目

竖向周态与宽屏右栏的 DayPanel 保持原有信息顺序：日期标题 + 农历 + 今天胶囊（分栏时），随后是条目和（提案移除的）底部写作入口。

条目卡统一成轻量的“纸卡”：

- 容器圆角 16dp、内边距 12dp；内容区域几何、字号与动作都不因本轮改动而改变。Home 的条目保持 `surfaceContainerLow` 的浅底，叠在白色日历上；在日记阅读页同样的组件改用白纸叠在浅紫页面底上。
- 普通对比度下无描边；使用 `surfaceContainerLow` 填充与 1dp 轻环境阴影（参照设置页安静卡），不依赖外框；高对比沿用 1.5dp 强描边。
- 片段开始时间改成 24dp 高的 `time chip`：`surfaceContainerHigh` 底、`onSurfaceVariant` 文本、14dp `schedule` 图标；没有开始时间时不渲染，保持既有“自动记录时间关闭”语义。
- 内容段落、引用、列表、图片的绘制和点击行为继续复用现有 `ReadLayout` / 阅读组件，不重写文本排版。首页 DayPanel 的现有“图片只显示第一张 + 角标”等规则不变。

### 2.4 唯一写作入口：HomeWriteFab（本稿核心）

用新的 **Expressive writing capsule** 替换现有 Extended FAB 外衣，而不是再加一个按钮：

- 64dp 高、28dp 圆角、2dp 现有 `floating` 阴影；外层 `primaryContainer` / `onPrimaryContainer`，左侧 48dp 实心 `primary` 圆章、`onPrimary` 编辑图标，右侧 15sp/700 标签。普通对比度不画描边；高对比才加 1.5dp 强描边。
- 标签继续按当前可写内容使用现有 `index_write` / `index_continue_write`；动作仍是直接进入编辑。
- 只存在于首页的月/周/分栏、选中日为当天且非 morph 的时机，沿用现有 QuickWrite 可见性函数；年态、非当天、morph 中继续隐藏。
- 按下时不改变形状，也不增加阴影（静息与按下都是同一个 28dp 形状、同一档静态 2dp `floating`）；避免阴影轮廓随按压变化。FAB 的显示/隐藏时机不新增额外动画或延迟，避免和 600ms morph 抢画。
- 大字号或可用宽度不足时切换为 64dp 圆形图标按钮（内部仍是 48dp 圆章 + 编辑图标），`contentDescription` 使用同一个写日记/继续写日记标签，触控不小于 48dp；不把标签裁成省略号。
- 内容末尾的让位继续使用现有 `QuickWriteFabDefaults` 的实测高度与 clearance；不把整个底部视口让成空白带。

### 2.5 首页不再重复显示 DayPanel 底部写作 CTA（已确认：移除）

当前周态/宽屏下方还有一个全宽的“继续写日记”按钮，和悬浮 FAB 同时出现；在 800dp 高的测试画面里两者直接相叠。用户确认采用 A：

- 删除首页 DayPanel 的底部写作 CTA（有内容时的“继续写日记”、空日里的“写日记”）。首页只保留 FAB 作为写入口。
- 卡片点击进入阅读的行为不变；`onOpenDay` 的阅读路径不受影响。FAB 仍直接进编辑，和现有分工一致。
- 日记阅读页的底部 CTA 保留，不跟着删除；阅读页没有 FAB，因此不存在双入口问题。
- 用户已拍板接受：首页不再显示底部 CTA，把 FAB 作为唯一的写作入口。

技术边界：实现时只应复用现有 `homeQuickWriteFabVisible` / layout clearance 规则，不复制一套 mode 判断，不改三态状态机或 morph。

![首页浅色周态：条目与唯一写作入口](design-proposal/home-expressive-week.png)

### 2.6 年态与宽屏

- 年态继续隐藏左胶囊与 FAB；右上仍只有“今天”。年历 12 张迷你月继续没有卡片底，不用本轮设计重新加回。
- 分栏继续不显示顶栏，右栏标题行使用同款紧凑“今天”；左栏月历、右栏 DayPanel 的宽度与分栏阈值不变。
- 宽屏设计图只展示主内容，省略当前悬浮底部 dock 以把 386dp 左栏 + 约 454dp 右栏的细节完整呈现；实际应用仍保留现有底部导航，FAB 位于导航上方。
- **年视图底栏遮挡（issue #39，3.3.3 修复）**：3.3.2 的悬浮底栏会遮挡年视图最下一排 10–12 月。3.3.3 让年历使用 `CalendarLayout.yearAreaHeight(bandH, dockClearance)` 作为统一有效高度，`YearLayer` / `YearCanvas` 的 `yearHeight`、`yearCardRect`、`yearMiniGrid`、`YearMonthMorph.targetGrid`、缩放锚点与 `PagerViewport` 年页位移/拖动比例全部同源；极矮窗口保底到可读高度并用年视图自身垂直滚动，正常窗口保留上下滑翻年。morph 时长/曲线不变，月/周滚动物理与分栏阈值不变；`LocalBottomDockClearance = 0` 预览保持原几何。

### 2.7 与全 App 的关系

首页不会为了“统一”硬套整页 Hero：日历就是首页的内容，白纸日历必须让位给日期本身。统一发生在可复用的控件层：

- 顶栏“年份 / 月份 / 今天”的 tonal 胶囊与导航选中项、搜索/足迹 Hero 的品牌 pill 使用同一容器色语言；圆角、文字和按压反馈来自母本，不另造一套。
- 写作 FAB 的编辑图标、`primaryContainer` 写作文案胶囊与日记阅读的“写日记”、底部“继续写日记”是同一套视觉语义：写是一个动作，不是多套按钮。
- DayPanel 的 EntryCard / time chip 与日记阅读共用；首页白纸用 `surfaceContainerLow`，日记浅紫页面用 `quietCard`，表面亮度随页面层级变化，形状和排版纪律不变。
- 不改当前悬浮底部导航，也不把设置页的彩色卡片、搜索页的 Hero 或 PageSun 复制进日历页。

## 3. 状态与入口

| 视图 | 顶栏 | 当天内容 | 写作入口 | 底部 dock |
|---|---|---|---|---|
| 月态 | 左年份胶囊 + 右今天胶囊 | 竖屏不显示 DayPanel | FAB（选中今天时） | 当前悬浮导航 |
| 周态 | 左月份/回月胶囊 + 右今天胶囊 | DayPanel 与条目 | FAB（选中今天时）；无底部 CTA | 当前悬浮导航 |
| 年态 | 只显示今天胶囊 | 无 | 隐藏 | 当前悬浮导航 |
| 宽屏分栏 | 隐藏顶栏 | 右栏标题 + 条目 | 右栏右下 FAB（选中今天时） | 实际仍有；设计图省略 |

保留的入口语义：

- 点日期：选中/翻页/进入原逻辑，不因视觉变化改动。
- 点条目卡：进入阅读。
- 点 FAB：进入编辑；空日标签是“写日记”，有内容标签是“继续写日记”。
- 点顶部左胶囊：月态进年历、周态回月历、年态无左胶囊。
- 点顶部“今天”：保留现有“回到今天”语义与 `todayPillLabel` 的诚实日期文案。

## 4. 动效与反馈

- **不改三态切换**：不修改月↔周、周↔月、月↔年 morph 的 `AnimationSpec`、进度读取、触发、取消、层级交班或约 600ms 的节奏；也不改年/周翻页落定和月流滚动。
- 新胶囊与 FAB 的按压不绘制任何 ripple / 状态层，也不增加阴影（母本 §6.1）；`reduce-motion` 时不形变，直接改变 state。写入入口的动作结果与时长不新增延迟。底部主导航自 3.3.1 起是覆盖层，FAB / Snackbar 与列表末端按 `LocalBottomDockClearance` 停在导航上方，内容仍可从导航下方经过。
- 不新增页面入场、悬浮循环、闪烁、背景视差或 PageSun 动画。首页的视觉重点已经由日期选中、FAB 和字体层级建立，不需要额外动效。
- FAB 的出现/消失仍由既有可见性驱动；morph 中继续隐藏，避免在过渡半途可点。

## 5. 无障碍、字号与主题

- 顶栏两枚胶囊继续保留 48dp 触控下限、固定 a11y contentDescription 与当前日期 stateDescription；视觉高度变小不缩触控。
- FAB 至少 64dp，图标/标签合并为可读的按钮语义；仅图标时标签不丢失。删除 DayPanel CTA 后，首页不再同时向 TalkBack 暴露两个同名写作入口。
- 2.0× 字号下：胶囊按现有 `AssistPill` 的可增长行为保留完整标签，不裁切；不为了维持视觉 44dp 而缩小正文类文字。FAB 在 `fontScale ≥ 1.5` 或宽度不足时切换为图标形态。实现要覆盖既有 `home_top_bar_font_scale_2`、`home_month_font_scale_2` 与新的 FAB 截图场景。
- 高对比：描边改为 1.5dp 强描边，阴影让位给颜色/边界；选中、今天、有内容三种状态仍可区分，不依赖颜色单独传达。
- 深色：顶部胶囊、FAB、dock 与条目卡全部使用语义角色/`LocalJustDiaryExpressiveColors`；设计图紫色是动态取色示例，不把十六进制写进实现。
- 图标不新增：胶囊复用现有 chevron，FAB 复用编辑图标，时间 chip 使用现有 `schedule`；不新增品牌图或文字资源。

## 6. 实现范围与验收

设计阶段（基线 `962a04f`）没有改应用代码、资源、版本、测试或截图基线；实现阶段已按本节范围落地代码、测试与受影响基线。

实现触碰：

- `ui/home/HomeTopBar.kt`：胶囊视觉与同款样式，保持状态文案和动作。
- `ui/components/QuickWriteFab.kt`：新的 Home-only 外观；从 Diary 调用点移除（见日记设计）。
- `ui/home/HomeDayPanel.kt`：Today 胶囊、条目外衣、时间 chip；按 A 移除底部 CTA。
- `ui/home/HomeScreen.kt`：仅传参/布局 clearance 与 CTA 条件，不碰三态状态机和 morph。
- 自绘日历的 marker 颜色/形状、标题字重；不改 `CalendarLayout`、几何或 morph。

验收至少覆盖：

- [x] 月、周、年三态逐项对比：状态逻辑、morph 时长/曲线、取消与预测性返回不变。
- [x] 新增 / 更新首页月、周、年、分栏、2.0×、高对比与 reduce-motion 截图并逐张审查；标题字重的 morph 端点 / 自绘层同步调整。
- [x] 首页 FAB 只在指定状态出现，仍直达编辑；条目标签仍打开阅读。
- [x] 周/分栏不再出现 FAB 与底部写作 CTA 重叠；底部 CTA 已按用户选择 A 移除。
- [x] 分栏、横屏、2.0× 字号、高对比与 reduce-motion 截图无裁切 / 重叠；320dp 窄屏与真机体验仍待补。
- [x] 已同步 `docs/screens/home.md`；数据库、备份、设置与日记语义未改。

### 6.1 实现记录（2026-12-27）

- 收紧共享组件：`AssistPill` 新增 `Tonal` 与紧凑形态；`DiaryCard` 支持纸面语义色；新增共享 `DiaryTimeChip`；主 CTA shape helper 支持首页胶囊的 28dp 静息形状。
- 首页：顶栏与 DayPanel 的 Today 改为同款 tonal 胶囊；DayPanel 条目改用共享纸卡 / 时间胶囊并移除底部 CTA；日历“有日记”使用 `secondary` 墨条（选中日 `onPrimary`），月/年大标题字重 800；`HomeWriteFab` 64dp 外观、图标回落与按真实标签宽度判断可用宽度。`CalendarLayout`、`HomeViewMode`、`HomeMotion` / 600ms 曲线、分栏阈值与 Canvas 几何未改。
- 验证：静态截图新增 `home_year_light` 并更新月/周/分栏/2.0×/高对比/reduce 基线；真机仍需补 320dp 窄屏、滚动末端 clearance、TalkBack 与系统动态色 / 高对比抽检。

## 7. 图稿

- 浅色月态：[home-expressive-month.png](design-proposal/home-expressive-month.png)（393×852@2.75×，含 3.3.1 起的悬浮 dock 作为位置上下文）
- 浅色周态：[home-expressive-week.png](design-proposal/home-expressive-week.png)（同上；含条目与唯一写作入口）
- 浅色年态：[home-expressive-year.png](design-proposal/home-expressive-year.png)（无 FAB；年历无卡片底）
- 深色月态：[home-expressive-dark-month.png](design-proposal/home-expressive-dark-month.png)
- 英文宽屏分栏：[home-expressive-wide.png](design-proposal/home-expressive-wide.png)（840×420@2.75×；省略底部 dock）

设计源是 HTML/CSS 样张，不是 Compose 截图或资源；日期、农历、内容、数字均为示例。状态栏与底部 dock 是设计图上下文；设计源与 PNG 已于 2026-12-28 按 3.3.3 实现同步（含年历底栏上方的有效高度与普通态无描边）。带 dock 的图只展示相对位置，不表示新增功能。
