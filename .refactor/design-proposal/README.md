# JustDiary Expressive 设计图索引

本目录是 2026-12-27 的 Material 3 Expressive 改版设计稿，服务设置页试点（D1）以及后续页面复用。规范母本：

- [expressive-design-system.md](../expressive-design-system.md)
- [expressive-settings-design.md](../expressive-settings-design.md)
- [expressive-search-design.md](../expressive-search-design.md)（搜索页设计提案）
- [expressive-footprint-design.md](../expressive-footprint-design.md)（足迹页设计提案）

设置页/主导航图对应已落地的 3.1.0；**搜索页与足迹页图是待确认的设计提案，应用尚未实现**。设计图用来评审视觉和交互状态，不是 app 截图或资源。竖屏设计图均以 393dp 逻辑宽度、2.75× 渲染生成（1081px 宽）；宽屏图以 840dp 逻辑宽度渲染：搜索 840×420（2310×1155）、足迹 840×1360（2310×3740）。

## 搜索页（设计提案，未实现）

方向是“SearchHero 入口 → 紧凑搜索模式”，规范见 [expressive-search-design.md](../expressive-search-design.md)。2026-12-27 复核确认：**只有展开态 Hero 保留搜索框叠压；紧凑态搜索框完整收进渐变顶栏**，与宽屏顶部 bar 同构。截至本提案，应用仍运行现有搜索界面；这些图不是现有实现的截图，也不是待替换的截图基线。

说明：

- 图里的紫色是**动态取色示例**；实现只使用主题角色和品牌 fallback 色板，不抄 CSS/设计图里的十六进制值。PageSun 保持固定品牌插画色。
- 图里的版本、日期、关键词、结果数、错误句和“九月”等均为示例；真实日期与错误正文来自现有数据/本地化。
- 按设置页设计图的做法，图只画页面主体和状态栏，**不画底部 dock**；实际底部导航仍是 3.1.0 已落地的悬浮胶囊导航，不表示要删除或改高度。
- 设计图使用白色/深色 quiet 卡片叠在页面底色上；背后没有模糊截图，模糊只出现在日期面板图的遮罩背景中，是展示手法。

| 文件 | 用途 |
|---|---|
| [search-expressive-viewport.png](search-expressive-viewport.png) | 浅色展开态 SearchHero 首屏；无生效条件，最近搜索 + 开始引导；搜索框显示 placeholder |
| [search-expressive-dark-viewport.png](search-expressive-dark-viewport.png) | 深色展开态首屏 |
| [search-expressive-focus.png](search-expressive-focus.png) | 聚焦态：输入了 `morning` 但未提交，Hero 收起，搜索框完整收进渐变顶栏；仍显示历史/开始引导，**尚未查询** |
| [search-expressive-results.png](search-expressive-results.png) | 结果态：输入框已清空，关键词/时间在条件胶囊里；结果标题行计数、高亮片段 |
| [search-expressive-dark-results.png](search-expressive-dark-results.png) | 深色结果态 |
| [search-expressive-empty.png](search-expressive-empty.png) | 无结果：中性 medallion、新提示、清除全部条件（不显示计数） |
| [search-expressive-loading.png](search-expressive-loading.png) | 初始加载：细进度条 + 搜索骨架卡 |
| [search-expressive-error.png](search-expressive-error.png) | 错误：errorContainer medallion、现有错误信息、重试（与无结果分开） |
| [search-expressive-preparing.png](search-expressive-preparing.png) | 索引准备：primaryContainer medallion、进度条、不显示计数 |
| [search-expressive-wide.png](search-expressive-wide.png) | 宽屏 split（840×420，英文示例）：顶部标题 + 搜索框，左侧筛选卡，右侧结果区；第二张结果卡在滚动视口底边截断，表示可滚动，不是裁切缺陷 |
| [search-expressive-date-sheet.png](search-expressive-date-sheet.png) | 自定义时间范围面板：tertiary medallion、快捷范围、只读日期字段、清除/确定；背景为模糊的结果页设计稿 |

宽屏图以 320dp 左栏展示筛选卡自动换行；这是设计提案的视觉重排，现有实现的左栏宽度与分栏阈值不变。日期面板仍是搜索/足迹共享组件，外衣若采用两页同时生效。

## 足迹页（设计提案，未实现）

方向是“固定编排的写作旅程数据页”：FootprintHero + 六张固定卡片，规范见 [expressive-footprint-design.md](../expressive-footprint-design.md)。用户已确认取消自定义排列、自定义大小，并连隐藏/显示也取消；当前应用仍保留这些能力，图稿是待实现的设计提案。

说明：

- 同搜索页：图里的紫色是**动态取色示例**，实现只走主题角色和 fallback；PageSun 保持固定品牌插画色；版本号、日期、统计数值、月份与覆盖年数都是示意，实际来自 `WritingStats` 与现有格式/设置。
- 设计图只画页面主体与状态栏，**不画底部 dock**；实际底部导航仍是 3.1.0 的悬浮胶囊导航。Hero 顶部渐变的沉浸背景也属于设计说明，应用尚未接入。
- 六张卡按固定顺序全部显示：累计、连续记录、月度之最、写作时段、星期分布、最近 12 个月。没有编辑态、拖拽/缩放手柄、隐藏按钮或恢复默认；卡片不可点击。
- 设计图使用深紫 `focusContainer` 累计卡、青绿连续卡、莓粉月度之最卡和三张安静白卡；配色只代表语义角色，不是新增固定色值。

| 文件 | 用途 |
|---|---|
| [footprint-expressive-viewport.png](footprint-expressive-viewport.png) | 浅色首屏（393×852）：FootprintHero + 累计焦点卡 + 连续/月度之最卡的开始部分 |
| [footprint-expressive-full.png](footprint-expressive-full.png) | 浅色完整页面（393×1360）：六张固定卡全部展示 |
| [footprint-expressive-dark-viewport.png](footprint-expressive-dark-viewport.png) | 深色首屏 |
| [footprint-expressive-dark-full.png](footprint-expressive-dark-full.png) | 深色完整页面 |
| [footprint-expressive-wide.png](footprint-expressive-wide.png) | 英文宽屏（840×1360）：内容列最大 720dp 居中、仍是四列 bento 不分栏；用于验证长标签与纵向节奏 |
| [footprint-expressive-empty.png](footprint-expressive-empty.png) | 中文无数据态完整页面：六张卡保留，累计/连续为零，图表与月度之最显示现有“还没有足够数据”文案；不新增 CTA |

设计图（尤其是 393×852 首屏）沿用设置/搜索设计图的展示方式：只渲染页面主体与状态栏，底部 dock 省略；当前 app 的真实界面仍带底部导航与旧的自定义入口，不能用这些设计图判断代码已经修改。

## 设置页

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

图中的 3.1.0、更新说明、统计数字等是设计占位；实现使用真实版本、发布说明和 `BackupStats`。

## 主导航

3.1.0 接入的 Expressive 底部导航（4 个固定入口，悬浮胶囊容器，选中项 `primaryContainer` 胶囊）：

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
- 品牌图形：[brand-page-sun.html](brand-page-sun.html)

源文件使用 Noto Sans SC 和 Material Symbols Rounded 渲染。字体文件体积较大，**不作为设计规范或 app 资源**；重新渲染时需从 Google Fonts 获取并放到 `fonts/`。设计图本身已经固化最终效果。
