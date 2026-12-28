# JustDiary Expressive 设计系统（顶层母本）

- 状态：**设计方向已确认并已落地**（2026-12-27）。**设置页（D1）与主导航已在 3.1.0 落地**；3.1.0 后的按压反馈、状态栏与条件行修补已进入 `main`（§17）。**搜索页（§18）与足迹页（§19）已在 3.3.0 实现**（2026-12-27；搜索紧凑顶栏已按用户复核收紧，足迹页取消全部卡片自定义并删除本机布局存储）。**首页（§20）与日记页（§21）已在 3.2.0 实现**。**全页 Hero 品牌 pill 统一为「页面图标 + JUSTDIARY」、不带版本，已在设置/搜索/足迹三个 Hero 落地；完整版本只在设置关于卡。** 3.3.1 起主导航与日记顶栏改为不占位的覆盖层、恢复原按钮位置，并全局移除点击 ripple / 状态层（§6.1、§10.12、§10.14）。3.3.2 起三页 Hero 高度同源、搜索框不与 Hero 叠压、三段顶部间距与足迹卡片间距统一 16dp，日记页也接入状态栏沉浸。**“尽可能少用描边”规则（§22）已在 3.3.3 落地**，详见 §22 与 [描边审计及实现记录](expressive-outline-free-design.md)；同版本修复了首页年视图底栏遮挡（issue #39）。2026-12-28 已将 3.3.1/3.3.2/3.3.3 的导航、Hero、间距、去描边与年视图几何回写到 `design-proposal` 的 HTML/CSS 并重新渲染全部相关 PNG。其余界面按 §12 的顺序逐步复用。
- 适用范围：Compose UI 的页面 Hero、卡片、按钮、选择器、底部面板、对话框、忙碌遮罩等“界面外衣”。
- 不变范围：阅读正文、编辑器段落、分享长图、日历几何、首页 morph、数据库 / 备份 / 权限 / 更新 / 设置行为。它们继续以当前代码与 `docs/screens/` 为准。
- 与 3.0 的关系：本文件是下一轮 Expressive 改版的**视觉母本**。它有意放宽 3.0“纸面 90%，表达 10%”对页面 chrome 的限制，把更鲜明的颜色、形状与动效放到导航、标题和设置类控件上；**3.0 对阅读/编辑内容的保护、DynamicTypeMetrics、动态色、深色、reduce-motion、无障碍和数据契约继续有效**。
- 完整设置页设计见 [expressive-settings-design.md](expressive-settings-design.md)；搜索页设计见 [expressive-search-design.md](expressive-search-design.md)；足迹页设计见 [expressive-footprint-design.md](expressive-footprint-design.md)；首页设计见 [expressive-home-design.md](expressive-home-design.md)；日记页设计见 [expressive-diary-design.md](expressive-diary-design.md)；本轮新增规则与代码审计见 [expressive-outline-free-design.md](expressive-outline-free-design.md)；主导航设计图见 [settings-expressive-navbar.png](design-proposal/settings-expressive-navbar.png)；全部设计图见 [design-proposal/README.md](design-proposal/README.md)。

![设置页首屏](design-proposal/settings-expressive-viewport.png)

> 图里的模糊背景只是设计稿的表现手法，不代表实现要截屏模糊；实现必须使用真实页面 + scrim。图中的状态栏是示意。底部导航已作为 3.1.0 的独立里程碑落地，规范见 §10.12。

---

## 1. 设计命题

**“纸面留给内容，颜色和形状留给操作。”**

3.0 把 Expressive 限制为字重和两个小范围的 shape morph；这一版把它扩展到**页面级外衣**：更大的标题、更明确的分区色彩、更圆润的形状、更明显的控件、更快的弹簧反馈。但阅读和写作仍然是安静的。用户打开日历时不应该被装饰打扰，打开设置、搜索或弹层时应该立刻感到“这是一套新的设计语言”。

四个原则：

1. **内容优先，chrome 表达。** 正文、编辑器、分享图像不套用本系统的粗体/大圆角/彩色卡片规则。
2. **颜色有角色，不是彩虹。** 所有卡片、图标、按钮只使用 M3 语义角色；一个视口内最多一个 `primary` 焦点卡，避免所有卡片都抢注意力。
3. **形状与动效是反馈。** 选中、按下、打开、完成时才发生形状变化；不做与操作无关的循环装饰。
4. **每个人都能读、能点、能关掉动效。** 大字号、深色、高对比、reduce motion、读屏与 48dp 触控是设计输入，不是实现后的补救。

## 2. 表达分配：哪些界面更“Expressive”

| 界面 | 表达强度 | 主要表达点 | 明确不做 |
|---|---|---|---|
| **设置** | 高（首个试点，3.1.0 已落地） | Hero、分区色卡、动态色 tile、提醒时间块、备份大按钮、整套 Expressive 弹层 | 不折叠设置项；不改权限、备份、更新语义 |
| **主导航** | 高（3.1.0 已落地） | 悬浮胶囊、4 个固定入口、primaryContainer 选中胶囊、指示器弹簧滑动 | 不改路由/入口数量；覆盖层不占位，内容可从下方经过；不隐藏入口或新增手势 |
| **首页** | 中（已实现，2026-12-27） | 两枚同款 tonal 胶囊、secondary 墨条标记、DayPanel 纸卡与时间胶囊、唯一 HomeWriteFab（见 §20） | 不改日历几何、三态 morph 的 600ms 曲线/阈值与状态机；不加 Hero/PageSun/背景渐变；DayPanel 底部 CTA 已按用户确认移除 |
| **搜索** | 中（3.3.0 已实现） | SearchHero 入口→紧凑搜索模式；搜索框、筛选卡与条件胶囊、结果卡、结果区计数与独立状态卡；宽屏顶部 bar；日期面板外衣（见 §18） | 不改“提交才查询”、AND、范围、历史与分页语义；不加联想、排序、位置筛选或逐条历史删除 |
| **足迹** | 高（3.3.0 已实现；已取消全部自定义） | FootprintHero；固定六卡 bento；焦点累计、青绿连续、莓粉月度之最、三张角色图表；数据字号（见 §19） | 不改统计口径；六张卡固定显示；无排序/尺寸/显隐/布局保存，卡片不可点、不新增动作 |
| **日记阅读** | 中（已实现，2026-12-27） | DayCover 日期封面、页面/白纸条目换位、圆形顶栏按钮与写日记胶囊；**移除 FAB**（见 §21） | 不改正文排版、行高、阅读宽度、条目几何或滚动/选中行为；无品牌 Hero/PageSun |
| **编辑器** | 低（已实现，2026-12-27） | 顶栏图标、纸张表面、日期上下文、中性格式栏；无 FAB | 不动输入、选区、段落、IME、草稿或格式动作 |
| **全 App 弹层** | 高 | 设置先定义一套底部面板/居中结果对话框，再复用到其它页 | 不为“用上新组件”重排业务页面 |

这套系统不是“每页都放大标题”。每个页面仍然只允许**一个首屏焦点**。设置页的焦点是 Hero + 提醒卡；其它页面的焦点应落在该页最重要的对象上。

## 3. 品牌图形：页光 / Page Sun

![页光图形](design-proposal/brand-page-sun.png)

矢量资产：[brand-page-sun.svg](design-proposal/brand-page-sun.svg)。它是 3.0 花形图案的替代：

- **来自产品本身**：一叠像日记页一样展开的纸页，中间是一本写着太阳的“当日页”；背后是一轮金色日晕。对应“一页时光”和“每一天”。
- **固定插画色，不占语义色**：纸 `#FFF7EC`、太阳 `#FFC857`、背后的页分别是 primary / secondary / tertiary / primaryContainer 的插画版本（`#5446D8`、`#C34B87`、`#00A59D`、`#E5DEFF`）。这是一组**品牌插画色**，不随动态色重算；页面 UI 仍只走动态色/fallback 角色。
- **用途**：顶部 Hero、空态、更新/引导等大型说明面。不要放进正文、编辑器、日历格子或分享图。
- **降级**：窄屏、英文长标题、大字号下图形可以让位给文字（缩到 160dp 以下或隐藏），但标题和支持文案必须完整。它是装饰，不需要读屏朗读。
- **动效**：首次进入页面时页扇可从 `-10°` 展开到 `0°`、轻微缩放并回弹，只用一次；颜色变化时可轻推一次。不要持续旋转/漂浮。
- **动效 off**：reduce-motion 下直接呈现最终状态。 

## 4. 颜色

### 4.1 取色链

- 默认：Android 系统动态色（`dynamicLightColorScheme` / `dynamicDarkColorScheme`），保留壁纸取色。
- 用户关闭动态色：落入完整品牌 fallback，而不是只用 4 个品牌角的 M3 基线。**禁止**使用 `expressiveLightColorScheme()`（没有 dark 版本）。
- 设计稿展示的是一个**紫色动态色示例**，不是固定主题；真正实现时紫色可能来自壁纸，品牌 fallback 则是品牌蓝。
- 不新增数据字段；`dynamicColor` 的存储与备份契约不变。

### 4.2 品牌 fallback 色板（建议值）

| 角色 | Light fallback | Dark fallback |
|---|---|---|
| primary / onPrimary | `#2563EB` / `#FFFFFF` | `#AAC7FF` / `#002E69` |
| primaryContainer / onPrimaryContainer | `#DBEAFE` / `#001A41` | `#00458F` / `#D6E3FF` |
| secondary / onSecondary | `#9A3D66` / `#FFFFFF` | `#FFB1C8` / `#5E1137` |
| secondaryContainer / onSecondaryContainer | `#FFD8E6` / `#3C0024` | `#7A2949` / `#FFD9E2` |
| tertiary / onTertiary | `#006A67` / `#FFFFFF` | `#6FD7D0` / `#003735` |
| tertiaryContainer / onTertiaryContainer | `#9AF2EA` / `#00201F` | `#00504D` / `#9AF2EA` |
| error / onError | `#BA1A1A` / `#FFFFFF` | `#FFB4AB` / `#690005` |
| errorContainer / onErrorContainer | `#FFDAD6` / `#410002` | `#93000A` / `#FFDAD6` |

主要角色对的对比度（fallback）：primary 5.17:1、primaryContainer 14.06:1、secondary 6.49:1、secondaryContainer 13.32:1、tertiary 6.45:1、tertiaryContainer 13.26:1；dark 各对均 ≥ 7.2:1。动态色路径由系统色板提供，本系统要求使用正确 on-role、不得把 on-container 当普通正文。

配套中性表面：

| 角色 | Light fallback | Dark fallback |
|---|---|---|
| surface / background | `#FBFAFF` | `#111318` |
| surfaceContainerLowest | `#FFFFFF` | `#0C0E12` |
| surfaceContainerLow | `#F5F4FC` | `#171A1F` |
| surfaceContainer | `#EFEEF7` | `#1B1E23` |
| surfaceContainerHigh | `#E9E8F1` | `#26292E` |
| surfaceContainerHighest | `#E3E2EB` | `#31343A` |
| onSurface | `#1A1B21` | `#E3E2E6` |
| onSurfaceVariant | `#46464F` | `#C7C5D0` |
| outline | `#777680` | `#918F9A` |
| outlineVariant | `#C7C6D0` | `#46464F` |

### 4.3 语义表面映射

M3 的 role 在深色下“更高容器 = 更亮”，但在浅色下“更低容器 = 更亮”。为了让白卡片始终像纸、深色卡片始终比底色亮，采用下面这组**语义表面**：

| 语义 | Light | Dark |
|---|---|---|
| 页面底 `page` | `surfaceContainerLow` | `surface` |
| 安静卡片 `quietCard` | `surfaceContainerLowest` | `surfaceContainerLow` |
| 面板/底部 sheet `sheet` | `surfaceContainerLowest`（可叠一层容器色晕） | `surfaceContainerLow` |
| 居中对话框 `dialog` | `surfaceContainerLowest` | `surfaceContainerHigh` |
| 输入/字段 `field` | `surfaceContainerHigh` | `surfaceContainerHigh` |
| 焦点卡 `focusContainer` | `primary` | `primaryContainer` |
| 焦点卡文字 `onFocusContainer` | `onPrimary` | `onPrimaryContainer` |
| 数据/次要彩卡 | `primaryContainer` / `secondaryContainer` / `tertiaryContainer` | 同角色 |
| 破坏性确认 | `errorContainer` / `onErrorContainer` | 同角色 |
| 提醒/未完成状态 | `secondaryContainer` / `onSecondaryContainer`，配合文案 | 同角色 |

`quietCard` 和页面底不要都用 `surfaceContainerLowest`：浅色下卡片是白纸，深色下卡片要比页面亮；这是有意做的模式映射，不改 M3 角色本身。

### 4.4 色彩节奏

1. **一个视口最多一个 `focusContainer` 大色块。** 设置页是「提醒」卡；其它页不要把多个 primary 卡叠在一起。
2. **彩卡数量 ≤ 3 个角色容器 + 1 个 focus。** 设置页：时间（tertiaryContainer）、日记（secondaryContainer）、数据（primaryContainer）+ 提醒（focus）。其余用安静卡片。
3. **图标角色轮换，不要每行同色。** 白卡上的 44dp 图标容器轮流使用 primary / secondary / tertiary container；彩卡内使用 `on*` 色 + 半透明白/容器层。
4. **Hero 是唯一允许的大面积渐变。** 用三个 container 角色做柔和渐变 + 插画；普通卡片只用纯色容器。
5. **不用颜色单独承载状态。** 选中同时有 check + 形状；错误同时有图标/文字；未开通知有「未开启」文字。
6. **错误用 error 角色，警告用 secondary/error 容器，并配准确文案。** 不把破坏性操作画成 primary 主按钮。

## 5. 字体

### 5.1 两层字体系统

| 层 | 来源 | 用途 |
|---|---|---|
| **内容层** | 现有 M3 15 角色 + `EditorTypography` + `TypeSize` 内容字号 | 正文、编辑段落、引用、日历日号、图表轴、Share 渲染；**不改** |
| **Expressive UI 层** | 本表 | Hero、Page/Sheet 标题、section label、设置行、按钮、胶囊、统计 |

继续使用平台默认字体，**不引入新字体族**（3.0 的无自定义字体和安装包体积优先仍然有效）。粗体通过 `FontWeight` 实现；中文系统字体没有 900 时使用最接近的可用字重，但字号/行高/层级不变。

### 5.2 Expressive UI 字号

| Token | 字号 / 行高 | 字重 | 用法 |
|---|---|---|---|
| `heroDisplay` | 64 / 60 sp | 900 | 顶栏 Hero 标题，仅每屏一个 |
| `heroSupporting` | 15 / 22 sp | 600 | Hero 标题下的一句支持文案 |
| `pageDisplay` | 40 / 44 sp | 800 | 没有 Hero 的二级大标题（预留） |
| `sheetTitle` | 30 / 32 sp | 900 | 底部面板/居中对话框标题 |
| `sectionLabel` | 12 / 16 sp | 800 | 卡片分区胶囊 |
| `listTitle` | 16 / 22 sp | 600 | 设置/列表行标题 |
| `listSupporting` | 12 / 16 sp | 500 | 行说明、副标题 |
| `valueLabel` | 12 / 16 sp | 700 | 行右侧值、胶囊值 |
| `displayNumber` | 36 / 40 sp | 800 | 提醒时间、统计主数字 |
| `metricDisplay` | 58 / 52 sp | 900 | 数据页唯一主数字（3.3.0 已实现） |
| `metricFocus` | 48 / 44 sp | 900 | 数据页第二焦点数字（3.3.0 已实现） |
| `statNumber` | 25 / 30 sp | 800 | 结果对话框三列统计数字 |
| `actionTitle` | 14 / 18 sp | 700 | 大按钮、动作卡标题 |
| `actionSupporting` | 11 / 14 sp | 500 | 动作卡副标题 |
| `overline` | 10 / 14 sp | 700 | 品牌 pill、极少量 overline |
| `sheetBody` | 13 / 20 sp | 500 | 表单说明、结果正文 |

Hero、sheet title 使用较紧的负字距（约 -4%～-6%）；行标题约 -1%；其它保持 0。不要给正文加 800/900 字重。

`metricDisplay` / `metricFocus` 是 2026-12-27 足迹页设计新增、并已获用户确认的角色：它们只属于数据页，不是正文或通用标题；3.3.0 已加到共享 `JustDiaryExpressiveType` 并经过 DynamicTypeMetrics 封顶，页面不再各自写死字号。其它页面仍只使用上表现有角色。

日记阅读页的 **DayCover** 复用 `heroDisplay`（64/60/900）呈现日号，不新增字号角色；这是每屏唯一的日期标题，日历/编辑器/条目正文不复用该角色。DayCover 的其余文字使用 `overline`、`listSupporting`、`valueLabel` 等现有角色。本轮首页/日记设计均未引入新文案字号。

### 5.3 大字号

- 所有 UI 文本必须经过现有 `DynamicTypeMetrics` 的逐档封顶；Hero 64 → 上限约 1.35×，列表 16 → 约 1.55×，12 → 约 1.70×。 
- `fontScale ≥ 1.3` 或有效宽度不足：行右侧值移到标题/说明下方，chevron 保持右侧；`fontScale ≥ 1.5`：允许标题和值多行，switch 仍可整行操作。
- Hero 文字优先：英文 `Settings` 等长标题需要自动缩到安全宽度（约 40–52sp）或让图形缩小/隐藏；不能让标题压住页光图形，也不能裁切。
- Sheet/dialog 高度自适应并可滚动；动作按钮可改为上下堆叠；不要固定高度装文字。
- 所有截断必须可证明（不裁掉值），尤其是“已拒绝，去系统设置”和长英文标签。

## 6. 形状

采用 M3 1.5 的完整形状梯级，**不新建 36/40 这类孤立圆角**：

| Token | 值 | 用途 |
|---|---:|---|
| `extraSmall` | 4dp | 进度条、细标记 |
| `small` | 8dp | 小徽标、既有内容组件 |
| `medium` | 12dp | 输入内小面、既有内容组件 |
| `large` | 16dp | 图标容器、芯片/小控件 |
| `largeIncreased` | 20dp | 动态色 tile、时间块、表单字段、动作卡片、未选中选项 |
| `extraLarge` | 28dp | 页面卡片、选中选项、内容容器 |
| `extraLargeIncreased` | 32dp | 底部面板、Hero 底边、结果对话框 |
| `extraExtraLarge` | 48dp | 更宽的面板/浏览器窗口，预留 |
| `full` / CircleShape | pill | 按钮、switch、section label、check、close |

**内容面例外**：日记阅读/编辑器里的正文卡、图片、地点卡、格式栏和日历几何继续使用既有 `Radius` / M3 形状，不套 28dp、不换色；这保护阅读的“纸面”和已有测试像素。

形变规则：

- 选项未选中 20dp → 选中 28dp；check 出现/放大；这是形变，不是另一套卡片。
- 主按钮静息 pill，按下用 `ButtonDefaults.shapes()`（M3E 默认）收缩并回弹；只在按钮内，不影响布局。
- 筛选 chip：未选中 8dp、选中 pill、按下 8dp；reduce-motion 三态同形。
- 允许的 2dp 级视觉微调由组件内部完成；不要在业务页面散落新的 `RoundedCornerShape(数字)`。

### 6.1 点击不产生阴影 / 状态层

**规则**：2026-12-27 用户复核 3.3.0 后明确：导航栏、设置项以及所有可点击控件在按下时
不应出现阴影、明暗状态层或水波纹特效。3.3.1 起全局关闭按压视觉反馈；点击后的选中、
切页、弹层和业务结果仍照常发生。

实现约定：

1. `JustDiaryTheme` 在 `MaterialExpressiveTheme` 内同时提供 `LocalIndication = NoPressIndication`
   与 `LocalRippleConfiguration = null`。前者覆盖 foundation 的 `clickable` / `selectable` /
   `toggleable` 默认指示，后者覆盖 Material 组件内部显式使用的 `ripple()`；实现见
   [NoPressIndication.kt](../app/src/main/java/com/cov/justdiary/ui/theme/NoPressIndication.kt)
   与 [Theme.kt](../app/src/main/java/com/cov/justdiary/ui/theme/Theme.kt)。
2. 不要重新引入 `ShapedPressFeedback`、`.indication(..., ripple())` 或逐个按钮手写的 pressed /
   focused 状态层。自定义交互节点可继续显式传 `indication = null`（Compose 要求同时传
   `interactionSource`）；不要靠外层 `clip(shape)` 裁内容来隐藏状态层。
3. 状态反馈依靠选中态、内容变化、弹层与无障碍语义；控件的 `role`、点击语义、48dp 触控区、
   启用 / 禁用逻辑不因移除 ripple 而改变。圆角容器仍保持正确的形状裁剪与点击范围。
4. 静态阴影用于表达层级（底部导航、悬浮顶栏按钮、FAB、卡片），不属于点击特效；所有
   `default` / `pressed` / `focused` / `hovered` / `dragged` / `disabled` elevation 必须相同。
   `HomeWriteFab`、`AssistPill`、`FilterChip` 等已显式固定交互态 elevation；主 `Button` 默认
   按下 elevation 为 0。
5. 验证：`ThemePressFeedbackTest` 锁定主题 locals，并在按下 Material `Surface` 时逐像素比较
   保持完全一致（无 ripple / 状态层）；`RootTabNavigationTest`、`ExpressiveNavigationBarTest`、
   `DiaryChromeTest`、`DiaryWriteEntriesTest` 锁定覆盖层不占位与按钮原位置；截图基线锁定
   静态外观。不能只看 modifier 顺序，必须实际按下或做像素回归。

## 7. 间距、布局与响应式

### 7.1 间距

以 4dp 为基：`0, 2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64`。既有 token `xxs 2 / xs 4 / sm 8 / md 12 / lg 16 / xl 24 / xxl 32 / xxxl 48` 保留，新增 20 / 40 / 64 用于 Expressive 呼吸。

组件内部允许光学微调（例如行上下 10dp、胶囊 label padding 5/11/6、sheet 侧 18dp），但它们是组件规格，不得扩散成新的系统 token。

标准值：

- 页面左右 16dp；卡片之间 16dp；卡片内 16dp；卡片圆角 28dp。
- 列表行：图标 44dp，图标—文字 12dp，行上下各 10dp；最小触控 48dp。
- Hero：左右 24dp；底部 32dp 圆角；页光 216dp；标题/图形间距保证不重叠。
- Sheet：顶部 32dp 圆角；左右约 18–20dp；底部接系统安全区。
- 第一档内容宽 393dp（设计图按此）；设计图不依赖某个设备型号。

### 7.2 页面宽度

- 阅读 660dp、编辑 620dp 不变；设置页在 **Expanded** 宽度下仍是单列，内容列上限 **720dp** 居中，Hero 背景可全宽但文字/图形服从 720dp 列。这样不改变设置顺序，也不引入折叠/二级入口。
- 搜索、首页、足迹继续用现有 `AdaptiveLayout` 规则；窄高窗口优先保留既有交互模式。
- 一律以可用窗口几何判定，不按设备/机型；尊重左右安全区（横屏可能不等）和 IME/系统栏。

### 7.3 英文与本地化

- 所有行标题/说明/值不写死宽度或 `maxLines=1`；英文长标签允许换行或把值下移。
- 每个新文案都需要中英文资源；品牌名、版本、系统 UI 名称除外。
- 页光图形、标题与副标题都不得裁切文字。长标题优先，图形让位。

### 7.4 顶部状态栏沉浸（edge-to-edge）

- 根 `Scaffold` 默认把状态栏/刘海 inset 放进 `innerPadding`；没有全宽顶部背景的页面继续
  沿用这套统一避让，不要各自再读一次状态栏。
- 顶部有全宽 Hero / 渐变的页面，在 `AppTab` 显式声明 `drawsBehindStatusBar = true`
  （当前为设置、搜索、足迹）。`RootScreen.tabContentPadding` 只去掉该页的**顶部** inset，左右和底部
  仍由 Scaffold 下发；`AppTab.drawsBehindStatusBar = false` 的页面保持原 padding。
- 选择沉浸的页面必须自己消费顶部安全区：背景层铺满到状态栏下，文字/按钮/装饰图形放在
  背景内部的容器里，用 `WindowInsets.safeDrawing.only(WindowInsetsSides.Top)` 下移。
  不要把 `statusBarsPadding()` 加在页面最外层——那会把背景一起推下去；也不要用负 padding
  抵消 Scaffold。
- 设置页实现：`SettingsHero(topInset = ...)` 只给内容加 padding，外层渐变 Box 不缩；
  `SettingsScreen` 从 `safeDrawing` 取 top 并传入。截图预览 `settings_hero_safe_top_inset`
  用固定 24dp 模拟这个安全区；根 padding 分配由 `RootTabInsetsTest` 锁住。
- 搜索与足迹共用 `ExpressivePageHero` / `PageHeroContent` 的自然高度，三页 Hero 在相同宽度 /
  字号 / inset 下等高；搜索页展开态渐变高度由同一 `PageHeroContent` 实测值驱动（3.3.2）。
- 日记是覆盖标签页的全屏路由，不经过 `AppTab`：3.3.2 起外层只消费左右 / 底部安全区，
  阅读 / 多选列表视口从 y=0 开始，`contentPadding` 顶部为 `topInset + 64dp`；顶栏、页内搜索浮条、
  编辑内容顶部与 Snackbar 各自把 `topInset` 加回。`DiaryImmersiveInsetTest` 用模拟 72dp inset 锁住。
- 状态栏图标明暗仍由 `MainActivity.applyWindowAppearance` 跟随主题。若未来页面顶部是反相
  的深色/浅色背景，需要单独处理系统图标外观，不能默认继承。
- 向下滚动时卡片/内容会从透明状态栏下经过；需要顶栏 scrim 的页面另行设计，必须保持
  可读、可点并避免挡住读屏焦点。

## 8. 高度与阴影

| 语义 | 建议 |
|---|---|
| 内容卡/安静卡 | 0–1dp；优先靠 tonal surface 区分，浅色下最多一层极轻的环境阴影 |
| 焦点卡/彩色卡 | 0dp；靠色块、形状和容器边线区分 |
| FAB / 独立快捷按钮 | 2dp |
| Bottom sheet / 对话框 | 6dp 或组件默认 |
| 拖拽中的卡片 | 既有规则（8dp 阴影 + 4dp tonal） |

不要给阅读正文卡加阴影或大圆角。深色下不要只靠阴影做层级；普通对比度优先靠颜色容器、表面亮度、间距与 0–1dp 轻阴影承担层级，**不要用静息描边补边界**；只有高对比、焦点、选择等必要状态才保留描边（§22）。

首页/日记设计补充：日记顶栏的 48dp 独立按钮与写作胶囊使用静态 2dp `floating` 层次；底部主导航使用 72dp 高容器与 `modal` 阴影；条目纸卡与编辑器纸张保持 16dp 圆角，普通对比度用静息无描边的填充面（安静卡可带 1dp 轻阴影）；DayCover 用颜色块/28dp 圆角而不是阴影；`HomeWriteFab` 使用 2dp `floating`。所有阴影都不随点击变化。详情见 §20/§21 与 §22。

## 9. 动效

### 9.1 全局

- 下一版 `JustDiaryTheme` 的主题入口使用 `MaterialExpressiveTheme`，继续显式传 `colorScheme` / shapes / typography；动效从 3.0 的 `MotionScheme.standard()` 升级为 **`MotionScheme.expressive()`**，让 M3 组件的选择、开关、弹层获得 expressive 弹簧。
- 保留既有产品手感：首页月/周/年 morph 的 **600ms + `CubicBezier(0.2, 0.75, 0.3, 1)`** 不替换；既有 tab/page 过渡、编辑/阅读内部行为、日历滚动不在本轮重写。
- 新增组件的动效仅允许短而可中断的弹簧/形变；禁止无限循环装饰（进度/加载除外）。
- 所有动效必须经过 `rememberReduceMotion()`（或 `LocalReduceMotion || !ValueAnimator.areAnimatorsEnabled()`）；reduce 时直接落终态。

### 9.2 交互表

| 交互 | 动效方向 |
|---|---|
| 页光首次进入 | 页扇 -10°→0°、0.94→1 的一次性 spring；不循环 |
| 主题/语言/周起始选项 | 选中卡 20→28dp 形变，check scale/opacity 进入；约 280ms expressive spring；面板关闭后生效 |
| 底部面板打开/关闭 | M3 `ModalBottomSheet` 的 expressive 进入/退出；scrim 淡入淡出；不额外叠自定义满屏弹簧 |
| 主按钮按下 | `ButtonDefaults.shapes()` 的 pill→small 形变，松手回弹；内容 padding 保持 |
| Switch | M3E Switch 的轨道/滑块扩张与 check；整行操作，不重复语义 |
| 动态色开关 | 6 个角色色点交错出现/收起；页面颜色切换本身不逐个 surface 做长过渡 |
| 导入/导出忙碌 | 固定/旋转进度（按 reduce 门控）；过场不超过 200ms 的淡入；无取消按钮 |
| 结果对话框 | 0.92→1 + alpha 的 spring 进入；图标一次 pop；不堆叠多个环形动画 |
| 主导航切换 | 选中胶囊指示器在入口之间用弹簧滑动；reduce-motion 直接落位；内容淡入淡出保留 180ms |
| 设置卡内条件行 | 开关改变卡片色调时，背景/文字/图标/switch 用同一 duration 插值；提醒时间与通知权限行从开关下方展开、向顶部收起（expand/shrink + fade），reduce-motion 直接落终态 |
| 页面切换 | 保留现有 120/220/350ms 的已测得节奏；不把每个转场改成弹窗式弹簧 |
| 首页/日记新控件 | 只使用同形容器按压反馈；首页三态 morph/翻页/滚动完全不改；不新增 FAB、DayCover 或条目的入场/循环/视差动画；reduce-motion 直接落态 |

> 3.1.0 已落地：全局 expressive motion、页切换淡入淡出、主导航指示器弹簧、按钮按压 shape、Busy/Result 基础版式。3.1.0 后修补又补上了设置提醒卡的条件行展开/收起与色调过渡；设计稿中的一次性页光展开、色点交错等仍属于后续微动效打磨，不改变组件结构、状态和上面的无障碍要求。

**条件行规则（3.1.0 后）**：不要用 `if (visible)` 直接增删整行。开关在同一卡片内决定
内容显隐时，用 `AnimatedVisibility(expandVertically/shrinkVertically + fadeIn/fadeOut)`，
起始方向与内容所在位置一致（开关下方 → 从顶部展开、向顶部收起）；如果同时改变整张卡片的
色调，需要让所有子行都使用动画中的 `SettingsCardStyle`，避免「背景先跳、文字后跳」。两个
独立开关的分支（卡片色调 + 通知权限行）分别过渡；`reduce-motion` 使用
`EnterTransition.None` / `ExitTransition.None` 和 `snap()`。以后任何页面出现「展开更多」
或条件行时都沿用这个模式。

### 9.3 性能

- 避免每帧读取 state 触发大范围重组；现有 `derivedStateOf` 与 perf 基线继续适用。
- 色彩切换不重建整个 Activity；只重组主题消费者。
- 动画只影响需要的层；Hero 图形、选卡、弹层不与正文滚动耦合。

## 10. 组件库

### 10.1 ExpressivePageHero

结构：安全区 → overline 品牌 pill → 64sp 标题 → 15sp/600 支持句 → 右侧页光图形 → 三容器渐变底 → 底部 32dp 圆角。**品牌 pill 统一为「页面图标 + `JUSTDIARY`」，不带版本**（设置页用齿轮、搜索用放大镜、足迹用行走图标；3.3.0 已实现）。完整版本只留在关于卡，不要在代码里写死未来版本。3.3.0 已移除旧的 `settingsVersionBadge` 版本后缀；共享实现为 `PageBrandPill` / `ExpressivePageHero`。

约束：一个页面一个；图形可隐藏；标题可自动缩小；不显示价值/状态数据；不加按钮（避免假控件）。

### 10.2 ExpressiveCard

28dp 圆角、surface role、16dp 卡片内边距、可选 12dp section pill。安静卡 0–1dp 阴影；彩卡 0；大圆形容器只是低透明度装饰。卡片内的每一行仍是真控件。

### 10.3 行组件（SettingRow）

统一三种行：有值菜单行、开关行、只读值行。44dp 图标容器（16dp 圆角）、16sp 标题、12sp 说明、右侧 12sp 值胶囊 + 20dp chevron；整行可点。Switch row 用 `toggleable` 语义，Switch 本身不重复可聚焦；整行 `toggleable` 是既有无障碍约定。

### 10.4 DynamicColorTile

渐变（primaryContainer → secondaryContainer → tertiaryContainer）+ 44dp 图标 + 标题/说明 + switch + 6 个角色色点。

- 开：显示 primary / primaryContainer / secondary / secondaryContainer / tertiary / tertiaryContainer；说明“取自壁纸”。
- 关：取消渐变，使用 `surfaceContainerHigh`，显示 brand primary/secondary/tertiary 三点，说明“使用品牌色”；页面同时走 fallback 色板。
- 色点只是状态预览，不可单独点击；整个 tile 的 switch 是唯一操作。

### 10.5 ReminderTimeTile

焦点卡中 20dp 圆角、半透明 `on*` 底、44dp 图标、12sp 标签、**36sp 大时间**和 chevron；时间格式沿用 `DateFormats`，不写死 24 小时。

### 10.6 动作对 / ExpressiveActionTile

数据卡内两个并排 20dp 圆角动作卡片（导出 primary / 导入 on-primary-container 半透明白），标题 14sp、说明 11sp；不改变点击区域和回调；小屏保持左右同高。

### 10.7 ExpressiveButton / ExpressiveField

- 主按钮：56dp 高、pill、16sp/700、主色实底；次动作是 capsule 文本按钮或 tonal 按钮；危险动作使用 error 角色。
- 字段：标签在输入框上方（12sp/700），56dp 高 `surfaceContainerHigh` 底，20dp 圆角，焦点/错误有 1.5–2dp 边线；错误说明在下方；密码字段继续用安全输入，不新增明文回显。

### 10.8 选择面板（SelectionSheet）

底部 32dp 圆形面板 + 34×4 handle + 30sp 标题 + 可选说明 + 选项卡。选项卡包含 58dp 预览、16sp 标题、12sp 说明、选择检查圈；未选中 20dp 圆角，选中 28dp。支持主题、语言、周起始等。

### 10.9 表单面板（FormSheet）与确认面板（ChoiceSheet）

- FormSheet：handle/标题/说明/字段/主按钮/次动作。用于导出/导入口令、镜像凭证。
- ChoiceSheet：安全/破坏性两个 20dp 选择卡，上置 warning box；用于导入冲突方式，不把破坏性操作藏在主按钮颜色里。
- 两者都可滚动；不因内容增加而覆盖系统导航。

### 10.10 结果与内容

- ResultDialog：居中、345dp 宽、32dp 圆角、64dp 图标徽章、28sp 标题、13sp 正文；可展示 3 个统计 tile 和恢复徽标；主按钮 pill。
- ContentSheet：更新说明等长内容；30sp 标题 + 版本 pill + 可滚动 release notes + 主/次动作。
- BusyOverlay：32dp 圆角卡、64dp 进度环、19sp 标题、12sp 说明；不可点击外部取消；完成后再出现 ResultDialog。

### 10.11 其它界面的后续工作

主导航已在 3.1.0 落地（见 §10.12）。Home 的写作 FAB、DayPanel 纸卡，以及日记阅读/编辑器的 Expressive 外衣已按独立设计落地（§20/§21，2026-12-27）；Calendar 几何、Share 长图模板和 FAB 菜单仍不在本次设计范围。后续实现继续复用本文件 token，不改首页三态 morph、日历几何、日记正文或编辑输入。

### 10.12 主导航（ExpressiveNavigationBar）

设计图：[settings-expressive-navbar.png](design-proposal/settings-expressive-navbar.png)

- **结构与位置**：根页面 `Box` 中 `Alignment.BottomCenter` 的**覆盖层**，不再放进 `Scaffold.bottomBar`；`RootScreen` 的 Scaffold 只负责系统栏安全区，并通过 `LocalBottomDockClearance` 向标签页下发 86dp 的覆盖高度（72dp 容器 + 上 4dp + 下 10dp）。导航先消费 `WindowInsets.navigationBars`，左右各留 12dp；容器 72dp 高、32dp 圆角（`extraLargeIncreased`）、`surfaceContainerHigh`、1dp tonal elevation + 6dp modal shadow。**2026-12-28 新规则：普通对比度不再画外圈描边；高对比下保留 1.5dp 强描边（§22）。** 3.3.1 起恢复原先接近满宽的按钮位置（可用宽 − 24dp），不再收窄居中到 300dp / 336dp；横屏按窗口几何布局，不按设备分支。点击不抬升阴影、不绘制 ripple。
- **入口**：4 个固定 `AppTab`（Journal / Footprint / Search / Settings），等宽；未选中图标与标签用 `onSurfaceVariant`，选中项落到 `primaryContainer` 胶囊并使用 `onPrimaryContainer`，标签加粗；整项仍保留 ≥48dp 触控尺寸。
- **指示器**：宽度等于单个入口，位置随 `selected` 用 `spring(dampingRatio = 0.76, stiffness = 300)` 滑动；`rememberReduceMotion()` 为真时用 `snap()` 直接落位。
- **标签与字号**：`labelSmall`；大字号下用 `BasicText` 的 `TextAutoSize.StepBased(min = 7sp)` 自动缩小，2.0× 时完整显示 “Footprint / Settings”，不裁字。选中项与未选中项使用同一文字语义，不靠图标单独表达选中。
- **语义与边界**：整项 `selectable(role = Role.Tab)`，图标 `contentDescription = null`，标签作为可见文字；选中变化只切换内容，导航不参与页面布局，不再改 `Scaffold.innerPadding`。内容视口延伸到导航下方，可滚动内容只在末端按 `LocalBottomDockClearance` 留白；首页 FAB / Snackbar 同样按该 clearance 停在导航上方。指示器在入口下层，不拦截点击。
- **实现**：`ui/root/ExpressiveNavigationBar.kt` + `ui/components/FloatingDock.kt`（几何与 `LocalBottomDockClearance`），由 `ui/root/RootScreen.kt` 接入；预览见 `C31ExpressivePreviews.kt`（light / dark / high-contrast / 2.0×）。测试：`ExpressiveNavigationBarTest`、`RootTabNavigationTest`、`RootTabInsetsTest`。

### 10.13 数据卡与图表（足迹页，3.3.0 已实现）

设计规范和完整样张见 [expressive-footprint-design.md](expressive-footprint-design.md)。这是给数据页复用的组件设计，3.3.0 已在 `ui/footprint/` 与共享 `JustDiaryExpressiveType` 落地：

- **数据卡**：28dp 圆角、16dp 内边距；卡片头为 36dp 图标容器（12dp 圆角、20dp 图标）+ 16/20sp/700 标题，间距 10dp。安静卡用 quiet 表面 + 对应数据域 `*Container` 图标底；彩色卡用 `tertiaryContainer` / `secondaryContainer`；全页最多一个 `focusContainer` 主卡。卡片不点击、不放菜单或 chevron。
- **数据字号**：§5.2 的 `metricDisplay`（58/52/900）与 `metricFocus`（48/44/900）已加入共享 ExpressiveType；只用于数据页的主数字与第二焦点数字，不散落为页面私有字号。
- **固定 bento**：4 列等宽、16dp 间距（3.3.2 起与设置页分区间距一致）、内容最大 720dp 居中；列宽、基准高度与卡片顺序由设计固定（足迹：4/4×260、2/4×252×2、2/4×286×2、4/4×280）。**不提供用户排序、尺寸、显隐或本地布局保存**；基准高度只在本地化/字体放大需要时增长，成对卡等高。大字号的单列回退属于系统适配。
- **图表**：图在安静卡内，柱/轨道全圆角；轨道为 surfaceContainerHigh，非峰值柱用对应强角色与卡面混合（浅色 70% / 深色 50%，约 ≥3:1 非文本对比），峰值用强角色。柱高表达数值，峰值另有可见胶囊说明；12 个月图保留柱顶值；空图显示 `footprint_empty_chart`。不增加网格线、图例、点击点或 hover。
- **28 天日格**：有记录为实心、无记录为空心描边（同一 on 容器前景），不以单纯颜色深浅区分；日格不可点，也不新增独立读屏焦点；摘要应补足最近 28 天的活跃情况。
- **动效**：保留现有柱形首次生长的动效，reduce-motion 直接落终态；没有重排、拖动、缩放或计数递增动画。
- **无障碍**：图卡用一个合并摘要（当前 `footprint_a11y_*` 为基础）+ 可见峰值/月度胶囊；图标、装饰圆和图柱不重复朗读。所有可读文字用对应 on 角色，高对比加 1.5dp 描边与更强柱色。

### 10.14 共享纸卡、时间胶囊与 HomeWriteFab（已实现，2026-12-27）

设计详情见 [expressive-home-design.md](expressive-home-design.md) 与 [expressive-diary-design.md](expressive-diary-design.md)。这些共享外观约定已落地：

- **条目卡 + 时间胶囊**：条目卡保持 16dp 圆角、12dp 内边距，**普通对比度无描边**；Home 使用 `surfaceContainerLow`，日记阅读使用 `quietCard`，安静卡以 1dp 轻环境阴影/填充区分（对照设置页分区卡）。高对比下保留 1.5dp 强描边。首页与日记阅读的时间从纯文本改为 24dp 高的 `time chip`（`surfaceContainerHigh` 底、现有 `schedule` 图标、`onSurfaceVariant` 文字）；没有开始时间时不显示。正文、行高、图片、地点、引用和待办几何均由原组件负责，**不在本组件内重写**。
- **首页写作胶囊（HomeWriteFab）**：仅首页月/周/分栏且选中今天、非 morph 时可见。64dp 高、28dp 圆角、2dp floating 阴影；`primaryContainer` 外底，左侧 48dp `primary` 圆章 + 现有编辑图标，标签沿用 `index_write` / `index_continue_write`。大字号或宽度不足时退为 64dp 图标按钮，动作与标签不变。日记阅读页不调用。按下不改变形状与阴影。
- **悬浮顶栏 + 圆形按钮**：3.3.1 起日记阅读 / 编辑顶栏是安全区顶部的透明**覆盖层**（64dp 高），不再放入 `Scaffold.topBar`，也不使用居中胶囊；按钮恢复原先位置：左侧返回 / 关闭（多选时计数紧随其后），右侧搜索 / 分享 / 写日记或编辑动作。每个 48dp 按钮独立带 `surfaceContainerHigh` 中性圆底，激活用 `primaryContainer`，保存用 `primary` 实心 + `onPrimary`，删除用 `errorContainer`，各带静态 2dp floating 阴影；**普通对比度不画描边，高对比下保留 1.5dp 强描边（§22）**。3.3.2 起阅读 / 多选列表视口从屏幕顶部（y=0）开始，`contentPadding` 顶部为 `topInset + 64dp`，滚动内容可穿过状态栏与按钮下方；编辑页以 `topInset + 64dp` 顶部 padding 从顶栏下开始，页面背景延伸到状态栏与覆盖层下。按钮点击不绘制 ripple / 状态层、不改变形状或阴影；不新增图标。

## 11. 无障碍与状态

- 标题和 sheet 标题使用 heading 语义；section pill 不是 heading；页面/弹层进入时有正确焦点。
- 行整行可点，Switch 不重复可聚焦；chevron/装饰性图形不朗读；选择器带 selected 语义与说明。
- 48dp 最小触控；字段标签绑定；错误有文本而不是只变色。
- 颜色对比以 4.5:1 为下限；大字号/高对比下边框加大到 1.5dp 或按现有 `LocalIncreasedContrast` 规则。
- 深色只看 role，不硬编码白底/黑字；浅色白卡在深色变 dark surface；焦点卡 light primary → dark primaryContainer。
- 大字号下不见文字、不裁切、不把 status 传给颜色；布局可滚动。
- 所有新文案中英同步；英文允许标题折行/自动缩字，不强行单行。
- reduce-motion 下：页扇形变静止、选项直接落形、按钮无按压形变、弹层直接出现、动态色点不交错；内容不丢失。
- 弹层的背景模糊只是设计稿展示；实现用 scrim，如要真模糊需评估性能与对比度，不作为必需项。

## 12. 其它界面的采用方式

| 界面 | 采用什么 | 不采用什么 |
|---|---|---|
| 设置 | 本文件全部组件与 D1 规范 | 不改设置行为、不折叠 |
| 首页 | 同款 tonal 顶栏胶囊、secondary 墨条、DayPanel 纸卡/时间胶囊、Home-only WriteFab、移除重复底部写作 CTA（§20，已实现） | 日历几何、三态 morph/状态机、白纸日历不加渐变和 PageSun；DayPanel CTA 已移除 |
| 搜索 | SearchHero + 紧凑搜索条、筛选/条件卡、结果卡与状态卡、计数移到结果区、宽屏顶部 bar（3.3.0 已实现；见 §18） | 查询语义、旧结果丢弃、分页；`DateRangeSheet` 当前实际只由搜索页调用，保留共享回调语义 |
| 足迹 | FootprintHero、固定六卡 bento、主数字/图表 color roles、空态（3.3.0 已实现；见 §19） | 排序/尺寸/显隐/布局保存已取消；统计口径不变；卡片无点击或新增动作 |
| 日记（读） | DayCover 日期封面、圆形顶栏按钮 + 写日记胶囊、页面/白纸条目换位、移除 FAB（§21，已实现） | 正文字号/行高/阅读宽度/条目内边距与动作；无 FAB、无品牌 Hero |
| 编辑器 | 顶栏圆形按钮、保存主色、日期上下文、白纸表面、中性格式栏外衣（§21，已实现） | 输入、选区、段落、IME、草稿、格式栏顺序/宽高与滚动 |

排期现状（2026-12-27）：设置（D1）、主导航、首页、日记/编辑器、搜索与足迹均已落地；3.3.0 覆盖搜索、足迹与全页品牌 pill。每屏复用本文件的 token 与验收方式，不重新发明颜色/圆角/字号。

## 13. 实现约束与验收

- 主题入口：`MaterialExpressiveTheme(colorScheme, motionScheme = MotionScheme.expressive(), shapes = new JustDiaryShapes, typography = ...)`；四项显式传入，保留 dynamic / fallback / dark。禁止零参或省 `colorScheme`。
- 把 `JustDiaryShapes` 扩到 M3 1.5 的 8 个角色（4/8/12/16/20/28/32/48），`full` 走 `CircleShape`；内容面仍按既有 `Radius`。
- 扩展 fallback 色板到完整 role 集；动态色路径不改。`LocalJustDiaryColors` 与高对比继续生效。
- 字体：平台字体，不打包字体文件；3.1.0 在 `ui/theme/ExpressiveType.kt` 落为 `JustDiaryExpressiveType` 承载 5.2 的样式，不修改内容层 `EditorTypography`/`TypeSize` 的契约。
- 弹层：`ModalBottomSheet` + 共享 sheet 组件；短结果/安装提示用居中的 ResultDialog。所有弹层保留 back/焦点/读屏/大字号/reduce 行为，并沿用现有状态恢复和业务回调。
- 文案：新增中文/英文资源，旧安全文案（口令不保存、忘记无法恢复、口令错误不导入、覆盖不可逆等）不得弱化或删除；成功统计可以拆成 3 个 tile，但数字必须来自同一 `BackupStats`。
- 不改变：数据库/schema、备份格式与合并规则、权限请求、提醒调度、更新下载/安装、设置自动保存、导入回调、导航路由。
- 测试：新增/更新截图至少覆盖浅色/深色、fontScale 2.0、高对比、reduce motion、英文、各弹层与关键状态；单元/UI 测试覆盖选择即时生效、危险动作文案、导入统计、Busy 不可取消、整行点击与语义。
- 验收：先用共享组件做设置页，再做其它页；每屏必须能通过“换回旧主题后行为/数据不变、切回新主题后视觉稳定”的回退验证。

## 14. 已确认的决策

以下决策已在 3.1.0 确认并落地，保留为后续界面的约定：

1. 底部导航已做 Expressive 版本：悬浮胶囊 + 4 个固定入口 + 滑动选中胶囊（§10.12）。
2. 设置页在平板/折叠屏保持单列、内容列上限 720dp 居中；暂不做两列 bento。
3. 旧的居中 AlertDialog 已按内容迁移：选择/表单/多动作/长内容用底部 sheet，短结果/安装/错误用居中 ResultDialog；系统权限弹窗、文件选择器、未知来源安装页保持系统实现。
4. ~~Hero 品牌标签跟随 `major.minor`（当前 `JUSTDIARY 3.1`）~~ —— 此项已被 2026-12-27 的复核决定取代：**所有页面统一为「页面图标 + JUSTDIARY」、不带版本**；完整版本只在关于卡显示。设置、搜索、足迹三个 Hero 已在 3.3.0 统一实现。
5. 页光的固定金色与品牌插画色已接受为品牌资产；页面 UI 继续只走动态色/fallback 语义角色。
6. 悬浮的“写日记 / 继续写日记”FAB **只在首页保留**；日记页不显示 FAB（用户 2026-12-27 确认，已实现）。首页 DayPanel 里与 FAB 重复的底部写作 CTA 已按用户确认移除（A）；日记阅读的顶部写入口与底部 CTA 数量不变。
7. **尽可能少用描边（2026-12-28 确认，3.3.3 已实现）**：普通对比度下，卡片、按钮、胶囊、chip、圆形图标按钮、FAB、悬浮主导航和输入框静息态不再使用装饰性描边，改用语义填充容器、留白、圆角与 0–1dp 轻阴影；设置页分区卡片是参照。高对比、输入焦点、选择状态和必要的数据编码描边保留（§22）。

## 15. 资料索引

- 设置页完整设计：[expressive-settings-design.md](expressive-settings-design.md)
- 搜索页设计（3.3.0 已实现）：[expressive-search-design.md](expressive-search-design.md)
- 足迹页设计（3.3.0 已实现）：[expressive-footprint-design.md](expressive-footprint-design.md)
- 首页设计（已实现，2026-12-27）：[expressive-home-design.md](expressive-home-design.md)
- 日记页设计（已实现，2026-12-27）：[expressive-diary-design.md](expressive-diary-design.md)
- 少描边规则、3.3.2 审计与 3.3.3 实现记录：[expressive-outline-free-design.md](expressive-outline-free-design.md)
- 设计图与源文件：[design-proposal/README.md](design-proposal/README.md)
- 页光矢量：[brand-page-sun.svg](design-proposal/brand-page-sun.svg)
- 主导航设计图：[settings-expressive-navbar.png](design-proposal/settings-expressive-navbar.png)
- 3.0 的原始设计记录（历史）：[c-design-direction.md](c-design-direction.md)

## 16. 3.1.0 落地索引

- 主题与 token：`ui/theme/DesignTokens.kt`（形状）、`ui/theme/Theme.kt`（fallback / MotionScheme.expressive）、`ui/theme/ExpressiveTokens.kt`（语义表面）、`ui/theme/ExpressiveType.kt`（Expressive UI 字号）。
- 品牌图形：`ui/components/PageSunMark.kt`（页光矢量）与 `ui/components/AppIcons.kt`（新增图标）。
- 主导航：`ui/root/ExpressiveNavigationBar.kt`、`ui/root/RootScreen.kt`。
- 设置页：`ui/settings/SettingsScreen.kt`（LazyColumn + 分区）、`SettingsHero.kt`、`SettingsTiles.kt`、`SettingsRows.kt`、`SettingsDesign.kt`、`SettingsDialogs.kt`、`SettingsFormat.kt`。
- 共享组件：`ui/components/Components.kt`（`BusyOverlay` 的 hint 与 reduce-motion 静态环）。
- 预览基线：`app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/C2SettingsPreviews.kt`（设置页 light / dark / zh / 高对比 / 2.0×）、`C31ExpressivePreviews.kt`（主导航）、`AccessibilityDialogsPreviews.kt`（弹层、结果、忙碌遮罩）。
- 测试：`DesignTokensTest`、`FallbackColorSchemeTest`、`ThemeTokenWiringTest`、`SettingsCardContrastTest`、`SettingsHeroTest`、`SettingsBodyInteractionTest`、`ExpressiveNavigationBarTest`，以及既有的设置文案/无障碍/导入行为测试。
- 发布记录：[3.1.0 发布说明](../docs/release-notes/3.1.0.md)。

## 17. 3.1.0 后交互修补（已提交 main，未重新打包）

2026-12-27 用户复核 3.1.0 后指出三个问题：圆角容器的按压反馈是矩形、设置页顶部没有
状态栏沉浸、提醒开关直接切换而没有展开/收起过渡。代码已在 main 修复；**没有改
versionCode/versionName、没有打新 tag、没有重新打包或上传**。因此 3.1.0 的已上传
APK 仍是修补前的构建，下面的规则和代码以当前 `main` 为准。3.1.0 发布记录保持
850 tests / 67 screenshots；首页/日记实现前的 main 为 **855 tests / 68 screenshots**。首页/日记实现后（2026-12-27）为 **860 tests / 71 screenshots**，见 §20/§21。

- **按压反馈形状（通病；3.3.1 已整体移除，见 §6.1）**：当时新增共享 `ui/components/PressFeedback.kt` 的
  `ShapedPressFeedback`，用同一 `MutableInteractionSource` 把 ripple 画在带形状的覆盖层上，
  不裁内容。设置行（MenuRow/ValueRow/SwitchRow）、主导航、待办行、Editor 菜单行接入；
  设置选项卡（OptionCard）改用 Material `Surface(selected, onClick)`；日记阅读长按卡
  保留 combinedClickable 在语义节点上、改用共享 interactionSource 的覆盖层；首页日片段卡
  移入 `Surface(onClick)`。原有 `FormatButton` 拆成 48dp 手势/语义节点 + 40dp 圆形 indication。
  详见 §6.1。
- **状态栏沉浸**：新增 `AppTab.drawsBehindStatusBar`（仅 Settings 为 true）与
  `RootScreen.tabContentPadding`；Settings 页不再收到 Scaffold 的顶部 inset，但左右/底部
  inset 保留。`SettingsHero(topInset = ...)` 让渐变背景继续铺到状态栏下，品牌 pill/标题/
  页光内容使用 `WindowInsets.safeDrawing` 的顶部 inset。新增
  `SettingsHeroSafeTopInsetPreview`（模拟 24dp 安全区）与 `RootTabInsetsTest`。详见 §7.4。
- **条件内容过渡**：`ExpressiveSettingsCard(animateTone = true)` 对提醒卡的所有语义色做
  220ms 插值；提醒时间、通知权限行用 `AnimatedVisibility` 展开/收起并淡入淡出；
  reduce-motion 直接落终态。`SettingsBodyInteractionTest` 覆盖提醒开关与通知权限行的
  最终显隐和选项角色语义。详见 §9.2 与设置页设计 §2.6/§5。
- **验证**：`./gradlew :app:testDebugUnitTest` → **116 suites / 855 tests / 0-0-0**；
  `:app:testDebugScreenshotTestDefaultTestSuite` → **10 suites / 68 tests（68/68）**；
  `verify_docs.py` PASS；`git diff --check` 0。设置页和 DiaryRead/主导航的既有静态基线
  未被这次“只改交互/inset”的修补改变（主导航/阅读卡的 double-clip 试改曾产生圆角抗锯齿
  diff，已改成非裁剪的共享 interaction 方案并复验）。

## 18. 搜索页设计（设计已确认，3.3.0 已实现）

2026-12-27 用户要求“接下来进行搜索页的设计，但不要改代码。还是设置页类似的思路”。已完成
[搜索页设计规范](expressive-search-design.md)与 [design-proposal 图稿](design-proposal/README.md)
中的 11 张搜索设计图、HTML/CSS 场景源。**只提交设计记录与图稿；未修改应用代码、资源、
测试、截图基线、版本号、release notes，未打包或上传。** 设计阶段保持记录；3.3.0 已按本节的
逐项确认实现搜索页，当前行为见 [docs/screens/search.md](../docs/screens/search.md)。

- **3.3.2 验收反馈调整**：展开态 Hero 改用共享 `PageHeroContent` 自然高度（与设置 / 足迹同源），
  搜索框完整位于 Hero 下方 16dp，不再保留此前的 30dp 叠压；紧凑态搜索框仍完整收进渐变顶栏，
  紧凑单列与宽屏顶部 bar 同构。搜索框 / 筛选卡 / 搜索区域三段统一 16dp，结果与历史卡也改为 16dp；
  Hero 内容与渐变同步收放，PageSun 首次露出 Hero 时入场一次，之后收放不重播。详见 §18 / 搜索页设计 §16。
- **逐项确认（2026-12-27）**：搜索模式隐藏可视标题与 Hero 装饰；宽屏改为顶部标题+搜索框、
  左栏只筛选且 320dp；结果计数放在结果标题行、`total > 0` 才显示；Hero 支持句、结果标题、
  无结果提示和日期面板副标题全部采用；日期面板用新外衣、关闭按钮和副标题；输入框非空时
  即使失焦也保持 compact；品牌 pill 纳入全页统一（页面图标 + JUSTDIARY，无版本）。
  入口动效采用设计默认：约 220ms 的 Hero 收放，3.3.2 起补上 Hero 内容同步淡出 / 收起与
  PageSun 首次入场动画（仅一次）。详见搜索页设计 §12.1 与 §16。

- **命题**：“SearchHero 入口 → 紧凑搜索模式”。展开态 Hero 只在紧凑单列、没有生效条件、
  搜索框为空、搜索框未聚焦且字体倍率 < 1.5 时出现；它只承载品牌 pill（`JUSTDIARY` + 搜索图标，不带版本）、
  64sp 标题、支持句与 PageSun。用户聚焦输入或出现生效条件后，头部收起为渐变顶栏，同一个
  搜索框完整收进栏内；品牌 pill、标题、支持句、PageSun 隐藏，标题仅保留 heading 语义；搜索框节点
  不重建，焦点、输入与 IME 不丢；输入框有未提交文字时即使失焦也保持 compact。宽屏始终
  使用顶部紧凑 bar（标题 + 搜索框），不显示 Hero。
- **Hero 不承载动态数据**：结果计数、加载、错误、索引准备、当前条件都不进 Hero。计数移到
  结果区标题行，`total > 0` 才显示；无结果/错误/准备/初始加载不显示计数。
- **角色分工**：关键词胶囊 = primaryContainer；选中的时间 chip 与时间胶囊 = tertiaryContainer；
  结果命中 = secondaryContainer 背景 + 加粗（高对比下再加下划线/更强区别，不能只靠颜色）；
  卡片 = quietCard。搜索页没有第二个整块 `focusContainer`。设计图紫色是动态取色示例，实现
  只走主题角色与 fallback 品牌色，不抄十六进制；PageSun 继续使用固定品牌插画色。
- **搜索结构**：28dp 筛选卡（时间 chips + 条件行；无条件不渲染条件行）；开始态为最近
  搜索（动作型历史 chip，只能清除全部）+ 开始引导卡；初始加载为细进度条 + 搜索骨架卡；
  加载更多保留结果；无结果/错误/索引准备为三张独立状态卡，各有图标角色、标题、正文与
  动作（准备中无新动作）。同时按现有行为保留提交才查询、AND、时间即时、历史与结果语义。
- **按压/动效/状态栏**：沿用 §6.1 的同形容器反馈、§7.4 的顶部沉积分工和 §9.2 的
  expand/shrink + fade 规则；Hero 收放约 220ms，reduce-motion 直接落位，不重建输入框。
  实现时 Search 需要显式接入顶部沉浸（本设计不改 `AppTab`/`RootScreen`），内容消费
  safeDrawing。`DateRangeSheet` 当前实际只由搜索页调用；保留共享组件和现有回调语义，
  外衣改动不依赖“足迹页也在用”的旧假设。
- **实现状态**：3.3.0 已实现；共享 Hero/品牌 pill、紧凑搜索栏、宽屏 320dp 左栏、结果标题/计数、状态卡、高亮与日期面板外衣均已落地，`SearchViewModel` / `SearchFilters` / FTS / 分页 / 历史语义未改。完整清单与新资源名见搜索页设计 §11/§12 与 §15 实现记录。

## 19. 足迹页设计（设计已确认，3.3.0 已实现；全部卡片自定义取消）

2026-12-27 用户要求“开始设计足迹页，涉及多个卡片都需要重新设计；取消自定义排列和自定义
大小，由设计固定最合适的大小和位置，要有设计感、凸显 Expressive”；并进一步确认**连隐藏/
显示也取消**。已完成 [足迹页设计规范](expressive-footprint-design.md)、2026-12-27 的
[design-proposal 图稿](design-proposal/README.md)（6 张足迹设计图）与 HTML/CSS 场景源。
**只改设计记录与图稿；未改应用代码、资源、测试、截图基线、版本号、release notes，未打包
或上传。** 设计阶段保持记录；3.3.0 已移除全部卡片自定义与本机布局保存并实现固定页，
当前行为见 [docs/screens/footprint.md](../docs/screens/footprint.md)。

- **固定六卡 bento**：顺序固定为累计（4/4×260，唯一 focusContainer）→ 连续记录（2/4×252）
  + 月度之最（2/4×252）→ 写作时段（2/4×286）+ 星期分布（2/4×286）→ 最近 12 个月
  （4/4×280）。没有自定义入口、编辑态、拖拽/缩放手柄、隐藏/显示或恢复默认；六张卡始终
  全部显示。紧凑单列时字号/本地化可让卡片按内容增高、成对卡等高；`fontScale ≥ 1.5` 或
  内容宽不足 320dp 时按同序改为整行单列（系统适配，不是用户布局）。
- **逐项确认（2026-12-27）**：固定版式与上述基准高度、8 个 3 小时桶的写作时段（保留半宽卡）、
  高度按内容等高增长与大字号单列、`metricDisplay`/`metricFocus` 数据字号、四个新图标、
  `footprint_tagline`/`footprint_time_most` 文案、六张卡保留的空数据态均获逐项确认；品牌
  pill 也采用全页统一规则（页面图标 + JUSTDIARY，无版本）。确认结果详见足迹页设计 §12。
- **FootprintHero**：与设置/搜索同源的三容器渐变、64sp 标题、PageSun 和品牌 pill
  （`JUSTDIARY` + 行走图标，不带版本），支持句“把写下的日子，连成你的足迹。” /
  “The days you wrote become your path.”。Hero 不放数据、不加按钮；卡片不压 Hero 底边。
- **卡片**：累计卡用大数字（`metricDisplay` 已确认 58/52/900）+ 四项主要统计 + 三项
  footer（去重地点、本月片段、日均字）；连续卡用 `tertiaryContainer`、当前/最长 +
  28 天实心/空心日格；月度之最用 `secondaryContainer`、最高/最低 + 覆盖年份/月均；
  时段/星期/12 个月三张白卡用圆角轨道、峰值色和峰值说明。统计数据字段与算法不变；固定版
  纳入原“大尺寸才有”的次要指标，同时不再提供 24 根柱的旧大尺寸时段图。
- **新增/清理**：已确认新增文案 `footprint_tagline` 与 `footprint_time_most`；图标
  `insights`、`local_fire_department`、`emoji_events`、`calendar_view_week`；数据字号
  `metricDisplay`/`metricFocus` 已确认记入 §5.2。后续实现移除
  `FootprintLayoutStore`/布局状态、排序缩放显隐 UI 与相应资源（本机布局不随备份，无迁移）。
  具体清理清单、确认结果与验收见足迹页设计 §11–§14。
- **状态栏/实现边界**：3.3.0 已让 Footprint（与 Search）显式 opt-in 顶部沉浸并消费
  safeDrawing；`docs/screens/footprint.md` 已更新为固定页面行为。
- **设计图与验证**：`footprint-expressive-{viewport,full,dark-viewport,dark-full,wide,empty}.png`；
  浅/深色逐张查看，英文 360dp 与英文宽屏检查了标签换行；设计图样例为 `WritingStats` 字段
  驱动的示意数据，空态用零值/`monthlyBest=null`；字体目录不提交。

## 20. 首页设计（已实现，2026-12-27）

2026-12-27 用户要求首页只做小调整、保留月/周/年三态的基本逻辑与切换动画，并把悬浮的
“继续写日记”限定在首页；日记页不再保留。已完成 [首页设计规范](expressive-home-design.md)、
[design-proposal 图稿](design-proposal/README.md) 中的 5 张首页图，以及
[home-expressive.html](design-proposal/home-expressive.html) /
[home-expressive.css](design-proposal/home-expressive.css)。**实现（2026-12-27）**：用户确认
DayPanel 底部写作 CTA 移除（A），首页只保留唯一的 `HomeWriteFab`；顶栏 tonal 胶囊、secondary
墨条、纸卡、时间胶囊、字重与 FAB 外观已落地，代码、测试与受影响截图已进入 `main`。未改数据、
版本号或 release notes，未打包或发布；验证与真机待办见首页设计 §6.1。

- **命题**：“安静日历，清晰落笔”。日历白纸、格位与三态切换保持现状；只在顶栏、日记标记、
  DayPanel 条目和写作入口上提高识别度。**不加整页 Hero、PageSun 或日历背后的渐变**；年历
  迷你月继续没有卡片底。
- **顶栏**：左右两枚仍是“年份/月份”和“今天”，但统一为同一款 44dp 视觉高度（48dp 触控
  下限）、22dp 圆角的 tonal 胶囊（`primaryContainer` / `onPrimaryContainer`）。左枚保留
  `chevron_left`，右枚继续保持不加日历图标；宽屏 DayPanel 的紧凑“今天”同款。正常字号下
  顶栏仍为 64dp，文案与动作不变。
- **日历显示**：月/年标题沿用 32sp 槽位、只明确字重；选中日、今天圆环、日期/农历的尺寸和
  位置不变；“有日记”从主色细线变成次级色短墨条，仅作识别，不引入新状态。未改
  `HomeViewMode`、`HomeMotion`、morph 触发/时长/曲线、`CalendarLayout`、月流/滚动物理、
  翻页/取消逻辑或 `CalendarCanvas` 几何。
- **DayPanel 与条目**：Today 胶囊同款；条目采用 16dp 圆角、12dp 内边距、0dp 阴影的纸卡和
  24dp 时间胶囊（现有 `schedule` 图标）；正文、图片、引用、待办与点击动作不改。正文几何与
  阅读宽度保护同样适用于首页预览。
- **唯一写作入口**：`HomeWriteFab` 64dp 高、28dp 圆角、2dp 阴影、`primaryContainer` 外底 +
  48dp `primary` 编辑圆章，标签沿用现有 `index_write` / `index_continue_write`，动作仍直接
  进编辑；只在月/周/分栏、选中今天且非 morph 时显示。大字号/宽度不足时退为 64dp 图标按钮。
  **日记页不调用此组件，且日记路由移除 FAB。**
- **已确认的产品取舍（A）**：首页 DayPanel 的全宽“继续写日记”与“写日记”CTA 和 FAB
  重复且在周态画面直接相叠。按用户确认移除首页这两个底部 CTA，让 FAB 成为唯一写作入口；
  卡片仍点进阅读，日记阅读页的底部 CTA 保留。详见首页设计 §2.5。
- **动效/无障碍**：不改首页三态切换、翻页落定和滚动物理；新控件只使用同形容器按压反馈，
  不新增 FAB/DayCover 的入场或循环动画。2.0× 下顶栏标签不裁切，FAB 退为图标形态；触控、
  TalkBack 标签、stateDescription 与动态色/高对比语义沿用现有约定。
- **图稿**：`home-expressive-{month,week,year,dark-month,wide}.png`。手机图为 393×852@2.75×，
  包含 3.1.0 dock 作为 FAB 定位与整体性上下文；宽屏 840×420@2.75× 只画内容区，省略 dock。
  紫色是动态取色示例，日期/内容均为示意。

## 21. 日记页设计（已实现，2026-12-27）

2026-12-27 用户要求日记页大调整，但以写日记为本、不能过于花哨；所有界面要相对统一。
已完成 [日记页设计规范](expressive-diary-design.md)、[design-proposal 图稿](design-proposal/README.md)
中的 8 张日记图，以及 [diary-expressive.html](design-proposal/diary-expressive.html) /
[diary-expressive.css](design-proposal/diary-expressive.css)。**实现（2026-12-27）**：用户确认
DayCover 保持 64sp 日号（复用现有 `heroDisplay`）与完整封面（A）；DayCover、paper / white
条目、圆形顶栏、编辑器 chrome 与日记路由 FAB 移除已落地，代码、测试与受影响截图已进入
`main`。未改数据、版本号或 release notes，未打包或发布；验证与真机待办见日记页设计 §8.1。

- **命题**：“阅读像翻开一天，编辑像一张安静的纸”。阅读态增加唯一的 DayCover 日期封面，
  编辑器不引入封面、渐变或装饰。
- **DayCover**：28dp 圆角、无 PageSun/品牌 pill，以主题角色派生的柔和渐变承托 64sp 日号
  （复用 `heroDisplay`，不新增字号角色）；右上仅当天显示“今天”，下方显示现有第一条时间 +
  片段数，不加“首条”等新文案。整卡是合并的日期标题语义、不可点击；非当天/空日照常映射。
- **阅读结构**：将页面底换成与搜索/足迹一致的语义 `page`，条目改为 `quietCard` 白纸；
  条目保持 16dp 圆角、12dp 内边距、0dp 阴影，正文/行高/阅读宽度/引用/待办/图片/地点和
  全部动作不变。时间改为全 App 统一的 24dp 时间胶囊。底部“写日记 / 继续写日记”CTA 保留
  在列表末尾；顶部“写日记”胶囊和底部 CTA 是既有两个入口，本轮不新增第三个。
- **顶栏**：阅读态为 48dp 圆形 tonal 按钮（返回/搜索/分享，`primaryContainer` 激活）+
  “写日记”胶囊（`index_write`，现有编辑图标）；多选为关闭/计数/删除；编辑器为返回/图片/
  地点/保存（保存使用 `primary` 实心圆）。`fontScale ≥ 1.5` 或宽度不足时阅读写作胶囊转
  48dp 图标；触控目标、模式切换与既有标签不变。
- **编辑器**：不出现 DayCover、全页渐变或装饰。顶栏下只加一行现有 dayTitle 的安静日期
  上下文（2.0× 允许换行）；纸张换成白纸并保持 16dp 圆角、12dp 内边距、0dp 阴影和原列宽；
  格式栏保持 28dp 圆角/56dp 高、8dp 横向边距、相同顺序、宽度预算与水平滚动，只把默认
  常驻的粉色样式块改为中性 `Tt + chevron`（展开时 `primaryContainer`）。输入、光标、选区、
  IME、草稿、跨日、只读历史、保存/定位/图片失败与所有格式动作均不改；格式栏仍位于纸张
  下方，不覆盖输入区或光标。
- **FAB 移除（已确认）**：从 `DiaryPageScreen` / `DiaryReadScreen` 的调用、渲染与列表
  clearance 中移除日记 FAB；共享组件保留给首页。删除只描述“日记页有 FAB”的测试/截图假设。
- **动效/无障碍**：DayCover 为静态，不加计数/视差/入场动画；新控件只用同形容器按压反馈。
  DayCover 合并日期读屏语义，装饰日号不重复朗读；条目卡、格式栏、对话框与高对比/深色/
  reduce-motion 的既有约定继续有效。
- **图稿**：`diary-expressive-{read-light,read-dark,read-empty,read-select,editor-light,editor-dark,read-wide,editor-wide}.png`。
  手机图 393×852@2.75×；宽屏阅读 840×420、宽屏编辑 840×600@2.75×。宽屏保持 660dp 内容列，
  不改变正文/输入字号；3.3.2 起日记路由已按 §7.4 接入状态栏沉浸（阅读 / 编辑视口从屏幕顶部开始，
  顶栏与初始内容避让顶部 inset）。
- **备选方向（未采用）**：若评审认为 64sp 日号过强，DayCover 可取现有 `pageDisplay` / 40sp
  并减小封面；用户已确认采用 A（64sp 日期封面 + 完整封面），因为它是阅读态“大调整”的
  单一焦点，且不影响正文。

## 22. 尽可能少用描边（2026-12-28 设计修订，3.3.3 已实现）

用户新规则：**普通对比度下，能用填充、色面、留白和层级说明关系，就不要画一圈描边**。设置页分区卡片是参照：白色安静卡直接使用 `quietCard` 加 1dp 轻环境阴影，彩色卡使用 `*Container` 色面且不叠描边，整体靠 16dp 间距组织。3.3.3 已按 [描边审计](expressive-outline-free-design.md) 的组件与代码路径清单完成收敛；实现前 3.3.2 的静息描边仅保留为历史审计记录。

- **默认无描边**：卡片、按钮、胶囊、筛选 chip、圆形图标按钮、FAB、悬浮主导航、输入框静息态和页面卡片都不再画装饰性外框。需要视觉分隔时先用容器色/表面层级/间距，必要时才用 0–1dp 的环境阴影；**不要用更厚的阴影或更亮的描边替代描边**。现有 FAB 2dp、底栏/对话框 6dp 等层级阴影保留。
- **状态描边例外**：高对比仍用 1.5dp 强描边；输入字段静息无描边、聚焦允许 2dp `primary`（搜索框与设置文字字段同法）；复选框/单选框、多选圈、选中卡片轮廓、日历“今天”环、足迹 28 天空心日格等必须表达状态或数据的轮廓保留。分隔线、引用竖条、图表基线不属于元件描边。
- **交互控件**：筛选 chip 未选中态若不再用轮廓，必须补 `surfaceContainerHigh` 等填充，不能变成透明；顶栏胶囊优先使用 `Tonal` / `Elevated`，不再用 `Outlined`；圆形顶栏按钮用 tonal 填充 + 静态 2dp 阴影；HomeWriteFab 去普通描边、保留 `primaryContainer` 与 2dp 阴影；导航胶囊去普通外圈描边。设置选择面板中未选中选项的 1dp 静息描边也清理，选中态仍可用容器色 + check。
- **范围**：首页 DayPanel 卡片、Today/年份胶囊、HomeWriteFab；搜索框静息态、筛选卡、结果/状态卡、FilterChip 与日期面板字段；足迹白色图表卡与共享卡片；日记顶栏圆钮/写作胶囊、DayCover、条目与编辑纸张、地点卡；共享底栏；设置页选择选项与同一批共享组件。高对比分支、正文排版、几何、触控尺寸、圆角、内边距与无 ripple 规则全部不变。
- **不添加新的视觉噪声**：本次只移除装饰性静息描边，不新增文案、图标、数据字段、字体、token、点击反馈或动效；不改变首页三态逻辑/morph，也不改变日记阅读与编辑器的内部行为。输入/选中的现有非颜色线索必须保留；不允许为了“无描边”降低可访问性。
- **验收**：浅/深色、高对比、2×、宽屏、搜索紧凑/宽、足迹空态都要复核；高对比仍可见强描边；去描边后不能出现“消失的按钮/透明 chip”或卡片层次丢失。截图基线在实现时更新并逐张审查。详细组件清单、替换方式和代码定位见 [expressive-outline-free-design.md](expressive-outline-free-design.md)。
- **不在本规则内**：首页年视图最下一排被悬浮底栏遮挡（布局/几何）单独记录在 [issue #39](https://github.com/SeanCSLegion/JustGDiary/issues/39)，不要与去描边一起顺手改年历高度或 morph 端点。
- **3.3.3 实现结果**：所有普通静息描边已清理，未选中 chip 使用 `surfaceContainerHigh` 填充；搜索框/设置字段聚焦保留 2dp `primary`，高对比保留 1.5dp 强描边；安静纸卡改用填充 + 1dp 轻阴影，彩色/焦点卡 0dp。设计源与 PNG 已于 2026-12-28 按该实现重新同步，图稿仍只是概念样张，像素基线以截图参考为准。issue #39 同版本通过 `CalendarLayout.yearAreaHeight` 有效高度与共享年历几何修复。
