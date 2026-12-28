# JustDiary Expressive 设计图索引

本目录是 Material 3 Expressive 改版设计稿，并已于 **2026-12-28 按 3.3.3 实际实现同步**（设置页试点 D1 及后续页面复用）。规范母本：

- [expressive-design-system.md](../expressive-design-system.md)
- [expressive-settings-design.md](../expressive-settings-design.md)
- [expressive-search-design.md](../expressive-search-design.md)（搜索页设计）
- [expressive-footprint-design.md](../expressive-footprint-design.md)（足迹页设计）
- [expressive-home-design.md](../expressive-home-design.md)（首页设计）
- [expressive-diary-design.md](../expressive-diary-design.md)（日记页设计）
- [expressive-outline-free-design.md](../expressive-outline-free-design.md)（少描边规则、3.3.2 审计与 3.3.3 实现记录）

设置页与主导航的布局从 3.1.0 起步，首页与日记页对应 3.2.0，搜索页与足迹页对应 3.3.0；**3.3.1 的悬浮导航 / 日记顶栏、3.3.2 的 Hero 与 16dp 间距、3.3.3 的少描边规则和首页年视图底栏让位均已回写到本目录的设计源与 PNG**。品牌 pill 全页统一为“页面图标 + JUSTDIARY、不带版本”。设计图用来评审视觉和交互状态，不是 app 截图或资源；真实像素基线以 `app/src/screenshotTestDefaultDebug/reference/` 为准。竖屏设计图默认以 393dp 逻辑宽度、2.75× 渲染生成（1081px 宽）；宽屏图以 840dp 逻辑宽度渲染：搜索 840×420（2310×1155）、足迹 840×1400（2310×3850）、首页 840×420（2310×1155）、日记阅读 840×420（2310×1155）、日记编辑 840×600（2310×1650）。完整足迹页为 393×1400（1081×3850），其余竖屏页为 393×852（1081×2343）。

> **2026-12-28 状态同步说明**：本目录的 HTML/CSS 与 PNG 已按 3.3.3 实现同步。普通对比度下卡片、按钮、胶囊、chip、圆形图标按钮、FAB、悬浮导航与输入字段静息态不再画装饰性描边；安静卡保留 1dp 轻环境阴影，彩色/焦点卡不叠阴影，未选中 chip 使用 `surfaceContainerHigh` 填充，搜索/设置字段聚焦为 2dp 主色，选中状态/今日环/28 天日格等语义线保留。高对比变体（1.5dp 强描边）由实现与截图基线覆盖。图稿中的动态色、日期、数据与统计仍是示例，不是 app 资源或测试截图；若源文件与实现出现新的差异，以实现、设计规范和测试基线为准。

## 搜索页（3.3.0 已实现）

方向是“SearchHero 入口 → 紧凑搜索模式”，规范见 [expressive-search-design.md](../expressive-search-design.md)。紧凑态搜索框完整收进渐变顶栏，与宽屏顶部 bar 同构；宽屏左栏 320dp 且只做筛选，计数移到结果标题行，日期面板使用共享外衣。3.3.2 起取消展开态 30dp 叠压、Hero 使用共享高度，搜索框 / 筛选卡 / 搜索区域 / 结果列表统一 16dp；3.3.3 起搜索框静息无描边、聚焦 2dp 主色，未选中 chip 用 `surfaceContainerHigh` 填充，结果 / 历史 / 状态 / 筛选卡普通无描边，高对比保留 1.5dp 强描边。源文件与 PNG 已按此同步；图不是 app 截图或截图基线。

说明：

- 图里的紫色是**动态取色示例**；实现只使用主题角色和品牌 fallback 色板，不抄 CSS/设计图里的十六进制值。PageSun 保持固定品牌插画色。
- 图里的版本、日期、关键词、结果数、错误句和“九月”等均为示例；真实日期与错误正文来自现有数据/本地化。
- 按设置页设计图的做法，图只画页面主体和状态栏，**不画底部 dock**；实际底部导航是 3.3.1 起位于根页面覆盖层、接近满宽按钮位置的悬浮胶囊导航（普通态无外圈描边）。
- 设计图使用白色/深色 quiet 卡片叠在页面底色上；背后没有模糊截图，模糊只出现在日期面板图的遮罩背景中，是展示手法。

| 文件 | 用途 |
|---|---|
| [search-expressive-viewport.png](search-expressive-viewport.png) | 浅色展开态 SearchHero 首屏；无生效条件，最近搜索 + 开始引导；搜索框显示 placeholder |
| [search-expressive-dark-viewport.png](search-expressive-dark-viewport.png) | 深色展开态首屏 |
| [search-expressive-focus.png](search-expressive-focus.png) | 聚焦态：输入了 `morning` 但未提交，Hero 收起，搜索框完整收进渐变顶栏并保留 2dp 聚焦描边；仍显示历史/开始引导，**尚未查询** |
| [search-expressive-results.png](search-expressive-results.png) | 结果态：输入框已清空，关键词/时间在条件胶囊里；结果标题行计数、高亮片段 |
| [search-expressive-dark-results.png](search-expressive-dark-results.png) | 深色结果态 |
| [search-expressive-empty.png](search-expressive-empty.png) | 无结果：中性 medallion、新提示、清除全部条件（不显示计数） |
| [search-expressive-loading.png](search-expressive-loading.png) | 初始加载：细进度条 + 搜索骨架卡 |
| [search-expressive-error.png](search-expressive-error.png) | 错误：errorContainer medallion、现有错误信息、重试（与无结果分开） |
| [search-expressive-preparing.png](search-expressive-preparing.png) | 索引准备：primaryContainer medallion、进度条、不显示计数 |
| [search-expressive-wide.png](search-expressive-wide.png) | 宽屏 split（840×420，英文示例）：顶部标题 + 搜索框，左侧筛选卡，右侧结果区；第二张结果卡在滚动视口底边截断，表示可滚动，不是裁切缺陷 |
| [search-expressive-date-sheet.png](search-expressive-date-sheet.png) | 自定义时间范围面板：tertiary medallion、快捷范围、填充日期字段、清除/确定；背景为模糊的结果页设计稿 |

宽屏图以 320dp 左栏展示筛选卡自动换行；实现左栏宽度为 320dp，分栏阈值不改。`DateRangeSheet` 当前实际只由 `SearchScreen` 调用，保留共享组件边界与全部回调语义。

## 足迹页（3.3.0 已实现）

方向是“固定编排的写作旅程数据页”：FootprintHero + 六张固定卡片，规范见 [expressive-footprint-design.md](../expressive-footprint-design.md)。已取消自定义排列、自定义大小以及隐藏/显示；3.3.0 已移除本机布局存储并实现固定页。3.3.2 起卡片横纵间距统一 16dp；3.3.3 起三张白色安静卡无普通描边、使用填充 + 1dp 轻阴影，焦点/彩色卡不叠阴影，高对比保留 1.5dp 强描边；设计源已同步。

说明：

- 同搜索页：图里的紫色是**动态取色示例**，实现只走主题角色和 fallback；PageSun 保持固定品牌插画色；版本号、日期、统计数值、月份与覆盖年数都是示意，实际来自 `WritingStats` 与现有格式/设置。
- 设计图只画页面主体与状态栏，**不画底部 dock**；实际底部导航是 3.3.1 起的根页面覆盖层悬浮胶囊导航（普通态无外圈描边）。Hero 顶部沉浸已在 3.3.0 接入。
- 六张卡按固定顺序全部显示：累计、连续记录、月度之最、写作时段、星期分布、最近 12 个月。没有编辑态、拖拽/缩放手柄、隐藏按钮或恢复默认；卡片不可点击。
- 设计图使用深紫 `focusContainer` 累计卡、青绿连续卡、莓粉月度之最卡和三张安静白卡；配色只代表语义角色，不是新增固定色值。

| 文件 | 用途 |
|---|---|
| [footprint-expressive-viewport.png](footprint-expressive-viewport.png) | 浅色首屏（393×852）：FootprintHero + 累计焦点卡 + 连续/月度之最卡的开始部分 |
| [footprint-expressive-full.png](footprint-expressive-full.png) | 浅色完整页面（393×1400）：六张固定卡全部展示 |
| [footprint-expressive-dark-viewport.png](footprint-expressive-dark-viewport.png) | 深色首屏 |
| [footprint-expressive-dark-full.png](footprint-expressive-dark-full.png) | 深色完整页面 |
| [footprint-expressive-wide.png](footprint-expressive-wide.png) | 英文宽屏（840×1400）：内容列最大 720dp 居中、仍是四列 bento 不分栏；用于验证长标签与纵向节奏 |
| [footprint-expressive-empty.png](footprint-expressive-empty.png) | 中文无数据态完整页面：六张卡保留，累计/连续为零，图表与月度之最显示现有“还没有足够数据”文案；不新增 CTA |

设计图（尤其是 393×852 首屏）沿用设置/搜索设计图的展示方式：只渲染页面主体与状态栏，底部 dock 省略；这些图不能替代 app 截图，实际实现与测试基线才是行为依据。

## 首页（3.2.0 已实现）

方向是“安静日历，清晰落笔”，规范见 [expressive-home-design.md](../expressive-home-design.md)。月/周/年的逻辑、切换动画与日历几何全部保持；设计只改顶栏胶囊、日记标记、DayPanel 纸卡和写作 FAB。**悬浮写作按钮只在首页保留**；用户已确认移除 DayPanel 底部“继续写日记”CTA（A），首页只保留 `HomeWriteFab`。3.3.3 起普通态顶栏胶囊 / DayPanel 条目 / FAB / 底栏无静息描边，年历使用悬浮底栏上方的有效高度（12 张卡片按 4 行铺满且末行不进入 dock）；设计源与 PNG 已同步。

说明：

- 手机图包含当前悬浮底部 dock，以展示 FAB 与导航的相对位置、整体比例；宽屏分栏图只画内容区，省略 dock。
- 图中紫色是动态取色示例，FAB 标签、日期、农历、条目内容都是示意；真实使用现有本地化文案与数据。
- 首页图是概念样张，日历格位与切换到动画没有重画为新的规范，实现时仍以现有 `CalendarLayout` / `HomeMotion` 为准。

| 文件 | 用途 |
|---|---|
| [home-expressive-month.png](home-expressive-month.png) | 浅色月态：两枚同款 tonal 胶囊、日历墨条标记、FAB“继续写日记” |
| [home-expressive-week.png](home-expressive-week.png) | 浅色周态：DayPanel 条目、无底部 CTA、悬浮写作入口 |
| [home-expressive-year.png](home-expressive-year.png) | 浅色年态：无 FAB，12 张迷你月无卡片底，全部停在悬浮底栏上方 |
| [home-expressive-dark-month.png](home-expressive-dark-month.png) | 深色月态 |
| [home-expressive-wide.png](home-expressive-wide.png) | 英文宽屏分栏（840×420）：左月历 + 右 DayPanel + Today/FAB；省略 dock |

设计源：[home-expressive.html](home-expressive.html)、[home-expressive.css](home-expressive.css)。场景参数：`scene=month|week|year|wide`，可加 `dark=1`、`lang=en`。

## 日记页（3.2.0 已实现）

方向是“阅读像翻开一天，编辑像一张安静的纸”，规范见 [expressive-diary-design.md](../expressive-diary-design.md)。阅读增加唯一的 DayCover 日期封面、白纸条目和圆形顶栏按钮；编辑只改 chrome，不引入封面、渐变或新的写作步骤。**日记页移除 FAB**，顶部“写日记”与底部 CTA 保留；3.3.3 起普通态顶栏按钮/写作胶囊、DayCover、条目、编辑纸张与地点卡无静息描边，选择圆/选中卡轮廓与高对比强描边保留；设计源与 PNG 已同步。

说明：

- 图中 DayCover 使用动态色角色派生的渐变，不用 PageSun、品牌 pill 或新增品牌图形；大日号复用现有 `heroDisplay`，没有新增字号角色或文案资源。
- 阅读条目仍保持 16dp 圆角、12dp 内边距与原 660dp 内容列宽；3.3.3 起普通态无描边、使用填充 + 1dp 轻阴影；正文、行高、引用、列表、待办、图片、地点与搜索高亮均沿用现有实现。
- 编辑态的纸张仍是 16dp 圆角、12dp 内边距、无普通描边 + 1dp 轻阴影；格式栏保持 28dp 圆角、56dp 高、8dp 横向边距、原有顺序与水平滚动；图中只去掉默认粉色样式块并换成白纸，正文与输入几何不变。
- 宽屏 660dp 内容列居中；设计图中的状态栏颜色只是页面示意，不改变安全区或沉浸实现。

| 文件 | 用途 |
|---|---|
| [diary-expressive-read-light.png](diary-expressive-read-light.png) | 浅色阅读：DayCover + 白纸条目 + 底部继续写 CTA；无 FAB |
| [diary-expressive-read-dark.png](diary-expressive-read-dark.png) | 深色阅读 |
| [diary-expressive-read-empty.png](diary-expressive-read-empty.png) | 空日：DayCover(0) + 白纸空态；无 FAB |
| [diary-expressive-read-select.png](diary-expressive-read-select.png) | 多选：关闭/计数/删除、选择圆与 2dp 选中边框 |
| [diary-expressive-editor-light.png](diary-expressive-editor-light.png) | 浅色编辑：日期上下文、白纸、中性格式栏、主色保存按钮 |
| [diary-expressive-editor-dark.png](diary-expressive-editor-dark.png) | 深色编辑 |
| [diary-expressive-read-wide.png](diary-expressive-read-wide.png) | 英文宽屏阅读（840×420） |
| [diary-expressive-editor-wide.png](diary-expressive-editor-wide.png) | 英文宽屏编辑（840×600） |

设计源：[diary-expressive.html](diary-expressive.html)、[diary-expressive.css](diary-expressive.css)。场景参数：`scene=read|empty|select|editor|wide|editor-wide`，可加 `dark=1`、`lang=en`。

## 设置页

设置页主图与各弹层源文件已同步 3.3.3：安静/焦点卡保持既有轻阴影层级、彩色卡无阴影，普通分区卡无描边；选择面板未选中选项无描边并以表面填充区分，选中项保留容器色、check 与状态轮廓；表单字段静息无边框、聚焦 2dp 主色、错误用 `error`；按钮去掉静默投影；高对比强描边由实现与截图基线覆盖。时间面板使用 Material 3 TimePicker vibrant 的静态示意。

| 文件 | 用途 |
|---|---|
| [settings-expressive-full.png](settings-expressive-full.png) | 浅色完整设置页（可滚动长图） |
| [settings-expressive-viewport.png](settings-expressive-viewport.png) | 浅色首屏 |
| [settings-expressive-dark-full.png](settings-expressive-dark-full.png) | 深色完整设置页 |
| [settings-expressive-dark-viewport.png](settings-expressive-dark-viewport.png) | 深色首屏 |

## 设置页弹层

| 文件 | 用途 |
|---|---|
| [settings-expressive-theme-sheet.png](settings-expressive-theme-sheet.png) | 主题选择（视觉选项面板） |
| [settings-expressive-language-sheet.png](settings-expressive-language-sheet.png) | 语言选择 |
| [settings-expressive-week-sheet.png](settings-expressive-week-sheet.png) | 一周起始日选择 |
| [settings-expressive-time-sheet.png](settings-expressive-time-sheet.png) | 提醒时间（12 小时示例；真实时制跟随系统） |
| [settings-expressive-import-mode-sheet.png](settings-expressive-import-mode-sheet.png) | 导入方式（破坏性确认） |
| [settings-expressive-passphrase-sheet.png](settings-expressive-passphrase-sheet.png) | 导出 / 导入口令表单样板 |
| [settings-expressive-import-passphrase-sheet.png](settings-expressive-import-passphrase-sheet.png) | 导入口令与“不恢复凭证” |
| [settings-expressive-mirror-auth-sheet.png](settings-expressive-mirror-auth-sheet.png) | 更新镜像凭证表单（未配置/保存禁用示例） |
| [settings-expressive-result-dialog.png](settings-expressive-result-dialog.png) | 导入结果 / 结果类对话框 |
| [settings-expressive-result-error-dialog.png](settings-expressive-result-error-dialog.png) | 结果错误（导出失败/导入失败/更新失败共用） |
| [settings-expressive-update-ready-dialog.png](settings-expressive-update-ready-dialog.png) | 更新已就绪（安装/取消） |
| [settings-expressive-update-sheet.png](settings-expressive-update-sheet.png) | 发现新版本（内容面板） |
| [settings-expressive-busy-overlay.png](settings-expressive-busy-overlay.png) | 导出/导入忙碌遮罩 |

图中的 3.3.3、更新说明、统计数字等是设计占位；实现使用真实版本、发布说明和 `BackupStats`。

## 主导航

3.1.0 接入、3.3.1 调整为根页面覆盖层并恢复接近满宽按钮位置的 Expressive 底部导航（4 个固定入口，悬浮胶囊容器，选中项 `primaryContainer` 胶囊；普通对比度无外圈描边，保留静态阴影）：

| 文件 | 用途 |
|---|---|
| [settings-expressive-navbar.png](settings-expressive-navbar.png) | 主导航设计稿；设置页选中状态示例 |
| [settings-navbar.html](settings-navbar.html) | 主导航的 HTML/CSS 源文件 |

导航规范见 [expressive-design-system.md](../expressive-design-system.md) §10.12。实际实现中的 2.0× 字号标签使用 autoSize 保持完整；设计稿仍按默认字号展示。

## 品牌图形

| 文件 | 用途 |
|---|---|
| [brand-page-sun.svg](brand-page-sun.svg) | “页光”矢量资产（页扇 + 太阳 + 日晕） |
| [brand-page-sun.png](brand-page-sun.png) | 透明底 PNG 预览 |

## 设计源文件

设计稿由本地 HTML/CSS 渲染，源文件保留用于后续改稿：

- 主页面：[settings-full.html](settings-full.html)
- 弹层基础样式：[sheets.css](sheets.css)
- 各场景：[settings-theme-sheet.html](settings-theme-sheet.html)、[settings-language-sheet.html](settings-language-sheet.html)、[settings-week-sheet.html](settings-week-sheet.html)、[settings-time-sheet.html](settings-time-sheet.html)、[settings-import-mode-sheet.html](settings-import-mode-sheet.html)、[settings-passphrase-sheet.html](settings-passphrase-sheet.html)、[settings-import-passphrase-sheet.html](settings-import-passphrase-sheet.html)、[settings-mirror-auth-sheet.html](settings-mirror-auth-sheet.html)、[settings-result-dialog.html](settings-result-dialog.html)、[settings-result-error-dialog.html](settings-result-error-dialog.html)、[settings-update-ready-dialog.html](settings-update-ready-dialog.html)、[settings-update-sheet.html](settings-update-sheet.html)、[settings-busy-overlay.html](settings-busy-overlay.html)
- 搜索页：[search-expressive.html](search-expressive.html)（`?scene=landing|focus|results|empty|loading|error|preparing|wide`，可加 `dark=1`、`lang=en`）、[search-expressive.css](search-expressive.css)
- 搜索页日期面板：[search-expressive-date-sheet.html](search-expressive-date-sheet.html)（复用 `sheets.css`，内联覆盖只属于该面板；背景引用结果页设计图，改结果图后需重渲染）
- 足迹页：[footprint-expressive.html](footprint-expressive.html)（`?scene=viewport|full|empty|wide`，可加 `dark=1`、`lang=en`；`width=360` 是本地窄屏检查参数）、[footprint-expressive.css](footprint-expressive.css)
- 首页：[home-expressive.html](home-expressive.html)（`?scene=month|week|year|wide`，可加 `dark=1`、`lang=en`）、[home-expressive.css](home-expressive.css)
- 日记页：[diary-expressive.html](diary-expressive.html)（`?scene=read|empty|select|editor|wide|editor-wide`，可加 `dark=1`、`lang=en`）、[diary-expressive.css](diary-expressive.css)
- 品牌图形：[brand-page-sun.html](brand-page-sun.html)

源文件使用 Noto Sans SC 和 Material Symbols Rounded 渲染。字体文件体积较大，**不作为设计规范或 app 资源**；重新渲染时需从 Google Fonts 获取并放到 `fonts/`。设计图本身已经固化最终效果。
