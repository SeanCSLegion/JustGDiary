# 设置页 Expressive 完整设计（D1）

- 状态：**设计完成，3.1.0 已落地**（2026-12-27）；后续全页 Hero 品牌 pill 统一为「页面图标 + JUSTDIARY」、不带版本，已于 3.3.0 在设置/搜索/足迹三个 Hero 落地。方向已由用户确认；实现与测试索引见母本 §16。3.3.3 已完成 [描边规则](expressive-outline-free-design.md) 的本页收敛：分区卡片保持参照样式（安静卡 1dp 轻阴影、彩色卡纯色面、普通对比度无描边）；选择面板未选中选项去掉 1dp 静息描边并保持填充；表单字段静息无边框、聚焦 2dp 主色、高对比 1.5dp 强描边；新增设置选项面板浅/深/高对比截图。设计源与全部相关 PNG 已于 2026-12-28 按 3.3.3 实现同步；提醒时间面板是 Material 3 TimePicker vibrant 的静态示意，高对比 1.5dp 强描边由实现与截图基线覆盖。
- 顶层母本：[expressive-design-system.md](expressive-design-system.md)。本文只定义设置页的结构、状态、弹层与验收；颜色/字号/形状/间距/动效不在这里重复造一套。
- 3.1.0 后修补见母本 §17：设置页状态栏沉浸与提醒卡展开/收起过渡。3.1.0 后曾加入的 `ShapedPressFeedback` 已于 3.3.1 整体移除；当前所有可点控件不绘制 ripple / 状态层（母本 §6.1）。
- 参考图：浅色 [首屏](design-proposal/settings-expressive-viewport.png) / [完整长图](design-proposal/settings-expressive-full.png)；深色 [首屏](design-proposal/settings-expressive-dark-viewport.png) / [完整长图](design-proposal/settings-expressive-dark-full.png)；全部图见 [design-proposal/README.md](design-proposal/README.md)。
- 范围：设置页的视觉与弹层设计；不改数据、备份、权限、提醒、更新、设置保存与导入语义。主导航在 3.1.0 作为独立里程碑接入，见母本 §10.12；设置页本身不依赖导航结构变化。

![设置页深色首屏](design-proposal/settings-expressive-dark-viewport.png)

## 1. 与 3.0 设置页的关系

3.0.1 的设置页已经是“全部设置项直接显示、没有折叠/二级入口”的结构。本设计**保留**：

- 全部设置项在一级列表；首次进入不需要展开任何区域。
- 动态取色、主题、语言、周起始日、自动时间、位置权限、分享时间、历史编辑、提醒、时间、通知权限、存储、导出、导入、检查更新、镜像凭证。
- 设置写入自动保存；选项选择后立即生效/关闭；导入导出的安全提示与确认步骤。
- 不显示更新源诊断、不显示存储分类明细；不把不需要用户看的内容“藏起来”。

本设计**改变**的是：设置项的外衣、分区色卡、Hero 图形、弹层容器与操作方式（选项/表单/结果从居中 AlertDialog 换成 Expressive 底部面板为主）。

## 2. 页面结构

| 顺序 | 分区 | 卡片底色（浅色 → 深色） | 内容 |
|---|---|---|---|
| 0 | Hero | 三容器渐变 + 固定品牌插画 | overline 设置页面图标 + `JUSTDIARY`（不带版本）、`设置`、支持句、页光图形 |
| 1 | 通用 | `quietCard` | 语言、主题、动态取色 tile |
| 2 | 时间 | `tertiaryContainer` | 一周从哪天开始、自动记录时间 |
| 3 | 隐私 | `quietCard` | 位置权限、分享图显示时间 |
| 4 | 日记 | `secondaryContainer` | 允许编辑或删除历史片段 |
| 5 | 提醒 | 开启时 `focusContainer`；关闭时 `quietCard` | 写日记提醒、提醒时间、通知权限 |
| 6 | 数据 | `primaryContainer` | 存储占用、导出备份、导入备份 |
| 7 | 关于 | `quietCard` | 检查更新、更新镜像凭证 |

所有绑定关系与现有 `SettingsBody` / `SettingsViewModel` 一致；只替换渲染组件、颜色角色与弹层容器。

### 2.1 Hero

- 左侧：品牌 pill `settings` 页面图标 + `JUSTDIARY`，**不带版本**（完整版本只在关于卡显示；2026-12-27 全页统一决定）；64sp/900 `设置`；15sp/600 支持句。
- 中文支持句：**“把每一天，调成你的样子。”**
- 英文建议：**“Make every day your own.”**（标题 `Settings`；英文标题可能触及 64sp 的宽度，必须走自动缩字/图形让位，不压住文字）。
- 右侧：页光图形（`brand-page-sun.svg`），216dp 左右，底部允许被 Hero 圆角自然裁切。
- 背景：`primaryContainer → secondaryContainer → tertiaryContainer` 的柔和渐变；浅色为柔和粉紫/薄荷，深色为深靛/莓/墨绿。
- 支持句不是营销数据，不含可点控件；不要加“马上开始”之类假按钮。
- 大字号下支持句可折行；页光让位（缩到 160dp 以下或隐藏）；标题/支持句绝不裁切。

### 2.2 通用卡

1. **语言**：44dp 图标（translate）、标题、右侧值胶囊（跟随系统/中文/English）、chevron；整行点开语言选择面板。
2. **主题**：图标（palette，secondary container）、标题、右侧值胶囊、chevron；整行点开主题选择面板。
3. **动态取色 tile**：嵌套 20dp 圆角渐变 tile；图标 wallpaper、标题/说明、switch、6 个角色色点 + “取自壁纸”。详细 on/off 规范见母本 §10.4。
   - 开：tile 显示渐变与 6 个动态色点。
   - 关：tile 改为中性 `surfaceContainerHigh`，显示品牌 primary/secondary/tertiary 三点 + “使用品牌色”；页面使用完整 fallback 色板。
   - 色点不是独立点击目标；整行/开关才是操作。

### 2.3 时间卡

- 一周从哪天开始：值胶囊显示“周一/周日”，点开周起始选择面板。
- 自动记录时间：标题 + “显示每条日记的时间”，右侧 switch；整行可点。
- 背景 `tertiaryContainer`，图标与文字使用 `onTertiaryContainer`；浅色为薄荷，深色为深墨绿。

### 2.4 隐私卡

- 位置权限：标题 + “仅用于添加地点”，右侧状态胶囊 + chevron；整行点击申请/打开系统设置。
- 分享图显示时间：switch。
- 状态胶囊颜色：
  - `NONE` → 未授权：中性胶囊；
  - `EXACT` → 精确：primaryContainer/onPrimaryContainer；
  - `FUZZY` → 模糊：tertiaryContainer/onTertiaryContainer；
  - `DENIED` → 已拒绝，去系统设置：errorContainer/onErrorContainer，允许换行；
  - `SERVICES_OFF` → 定位服务已关闭：errorContainer/onErrorContainer。
- 仍然整行可点；不把“去系统设置”做成另一个隐藏按钮。

### 2.5 日记卡

- 单行：允许编辑或删除历史片段 + 说明“不能新增日记” + switch。
- 卡片 `secondaryContainer`；图标和文字走 on-secondary-container。

### 2.6 提醒卡（全页唯一焦点）

- 开启时：整卡 `focusContainer`（浅色 primary / 深色 primaryContainer），白色/浅色文字、白色半透明时间块，成为全页唯一大色块。
- 顶部：写日记提醒 + “当天没写时提醒” + switch。
- 中部：20dp 圆角时间块，alarm 图标 + “提醒时间” + **36sp 大时间** + chevron。时间由 `DateFormats` 按设备格式输出。
- 下部：仅在未授权通知时显示“通知权限 / 提醒需要此权限 / 未开启”行，值胶囊用 `secondaryContainer` 警告色；点击申请权限。
- 关闭时：整个提醒卡降为 `quietCard`（不再占用全页焦点）；时间与通知权限行隐藏（保持现有行为），只保留关闭的 switch。这样关闭状态不会留下“全页最大但无用”的色块。
- **开关过渡**：开启/关闭时不要直接替换 tone 或 `if` 增删行。整卡的容器/文字/图标/switch/
  装饰颜色用同一 duration 插值（当前 220ms）；提醒时间行与通知权限行放在开关下方，用
  从顶部展开/收起 + 淡入淡出；通知权限单独变化也走同一过渡。reduce-motion 全部直接落终态。

### 2.7 数据卡

- 背景 `primaryContainer`；存储占用行（title + “共 X” 说明，不显示分类明细）。
- 动作对：两个并排 20dp 圆角大按钮：
  - 导出备份 [日记与设置]：primary 实底；
  - 导入备份 [从其他设备恢复]：半透明白/on-primary-container 文字；
  - 图标在当前上/下；整个卡片可点。
- 高度、图标、文字随大字号增长；不要用固定 72dp 裁切。

### 2.8 关于卡

- 检查更新：值胶囊显示当前版本；说明行显示检查状态（检查中/已是最新/下载中/有新版本/失败）。有新版本、更新就绪、更新失败分别进入内容面板或结果对话框（见 §4）。
- 更新镜像凭证：说明“可选 · 仅保存在本机”；值胶囊显示“已配置/未配置”；点开凭证表单面板（字段与清除动作见 §4.5）。
- 关于卡保持安静；版本和状态不额外占一块彩色背景。

## 3. 弹层/对话框设计

图片索引（每张都是独立场景；模糊背景只是展示）：

| 场景 | 设计图 | 版式 |
|---|---|---|
| 主题选择 | [settings-expressive-theme-sheet.png](design-proposal/settings-expressive-theme-sheet.png) | 视觉选项面板；系统/浅色/深色预览 |
| 语言选择 | [settings-expressive-language-sheet.png](design-proposal/settings-expressive-language-sheet.png) | 视觉选项面板；图标/文字预览 |
| 周起始日 | [settings-expressive-week-sheet.png](design-proposal/settings-expressive-week-sheet.png) | 选项面板；周字符预览 |
| 提醒时间 | [settings-expressive-time-sheet.png](design-proposal/settings-expressive-time-sheet.png) | 时间面板；12/24 小时按系统显示 |
| 导入方式 | [settings-expressive-import-mode-sheet.png](design-proposal/settings-expressive-import-mode-sheet.png) | 破坏性确认面板；安全/破坏两个大卡 |
| 备份口令 | [settings-expressive-passphrase-sheet.png](design-proposal/settings-expressive-passphrase-sheet.png) | 表单面板；密码字段 |
| 导入口令 | [settings-expressive-import-passphrase-sheet.png](design-proposal/settings-expressive-import-passphrase-sheet.png) | 单字段；恢复凭证 / 不恢复 / 取消 |
| 更新镜像凭证 | [settings-expressive-mirror-auth-sheet.png](design-proposal/settings-expressive-mirror-auth-sheet.png) | 两字段；未配置时保存禁用示例 |
| 导入结果 | [settings-expressive-result-dialog.png](design-proposal/settings-expressive-result-dialog.png) | 居中结果对话框；统计 tile |
| 结果错误 | [settings-expressive-result-error-dialog.png](design-proposal/settings-expressive-result-error-dialog.png) | 导出失败/导入失败/更新失败共用 |
| 更新就绪 | [settings-expressive-update-ready-dialog.png](design-proposal/settings-expressive-update-ready-dialog.png) | 安装更新 / 取消 |
| 更新可用 | [settings-expressive-update-sheet.png](design-proposal/settings-expressive-update-sheet.png) | 内容面板；可滚动更新说明 |
| 忙碌遮罩 | [settings-expressive-busy-overlay.png](design-proposal/settings-expressive-busy-overlay.png) | 居中卡片；不可取消 |

### 3.1 选择面板（语言 / 主题 / 周起始日）

- 底部 32dp 圆角、handle、30sp 标题、“选择后立即生效”说明、40dp close。
- 选项卡：58dp 预览（16dp 圆角）、16sp 标题、12sp 说明、29dp 检查圈。
- 未选中 20dp 圆角、surfaceContainerLow/High 填充、**普通对比度无描边**；选中 28dp 圆角 + primaryContainer + check + 轻微阴影，可保留主色状态轮廓。**形变是选中反馈**，不只是换色；高对比模式下未选中/选中都保留 1.5dp 强描边。
- **按压反馈**：选项卡、设置卡内的整行点击都不绘制 ripple / 状态层（母本 §6.1）；选中形变、颜色与 check 仍表示状态。点击节点仍保持正确形状裁剪、`selected` / `Role` 语义和 48dp 触控目标；不要为了形状裁掉 44dp 图标内容。
- 选中后立即回调现有 setter，关闭面板；不新增“确定”按钮。主题切换后整页立即变为新 scheme，面板关闭时即可看到。
- 语言和主题的取消/关闭不写回；无持久化副作用。
- 周起始日仅两项；文案/值必须沿用已有周一/周日语义。

### 3.2 提醒时间面板

- 顶部：alarm medallion（tertiaryContainer）、“提醒时间” + “写日记提醒”、close。
- 时间输入：M3 的 12/24 小时控制。图中展示 12 小时示例（`09:00 PM` = 21:00）；设备为 24 小时制时显示 24 小时形式。仍调用现有 `DateFormats` 的时制判断与 `rememberTimePickerState`；不写死。
- 小时/分钟框、AM/PM 或 24 小时指示、时钟盘；数字/选中盘使用 primary。
- 底部主按钮“保存”、文本按钮“取消”。保存调用原 `applyRemindTime`；取消/返回不改设置。
- 不是自由文本输入；保持 M3 TimePicker 的可访问性与键盘/读屏行为。

### 3.3 导入方式（破坏性确认）

- medallion 用 errorContainer + swap icon；标题“导入方式”，说明“有冲突时如何处理”。
- 保留现有正文：备份日记会合并到本机；同一天两边都有时。
- warning box 明确“覆盖会替换本机当天的内容 / 覆盖后无法撤销；想保留本机内容，请选择「跳过」”。
- 两个大选择卡：安全（primaryContainer + skip icon）与破坏（errorContainer + restore icon）；不把破坏动作做成普通主按钮。
- 取消在底部文本按钮。选“跳过”走 `ImportMode.SKIP`，选“覆盖”走 `ImportMode.OVERWRITE`；不改业务顺序。

### 3.4 口令与凭证表单

- 统一 FormSheet：handle、medallion、30sp 标题、说明、标签在上方的 56dp 20dp 圆角字段、主按钮 pill、文本取消。
- 导出备份口令：两字段（备份口令 / 再次确认），至少 8 位与不一致错误沿用现有校验；主按钮“选择保存位置”；留空仍只导出日记与设置。
- 导入口令：单字段；主按钮“恢复凭证”，文本动作“不恢复凭证”“取消”；口令错误提示保持原文案与“不会导入任何内容”的语义。
- 更新镜像凭证：AccessKey ID / AccessKey Secret 两字段；已配置时显示“清除凭证”文本按钮；保存/取消沿用原行为。字段不展示明文，不记录到日志。
- 表单进入时聚焦第一字段（除非大字号/读屏模式需要不同顺序），显示软键盘时不遮挡主按钮；内容可滚动。

### 3.5 结果与更新

- 导入成功：居中 ResultDialog（345dp 宽、32dp 圆角）：
  - 64dp 成功徽章；
  - 28sp“导入完成”、说明“备份已经合并到本机。”；
  - 三个统计 tile：新增/跳过/覆盖的天数（数字 25sp，单位“天”小字），数据来自 `BackupStats`；
  - 说明“共 N 个编辑块 · M 张图片”；
  - 如有 `settingsRestored` / `mirrorCredentialsRestored`，用结果徽标显示“已同时恢复设置” / “已恢复镜像凭证”；
  - 单个主按钮“好”。
- 导出失败 / 导入失败 / 更新失败：同版式 ResultDialog，但 errorContainer 徽章、错误标题、原错误/兜底文案；单按钮“好”。参考 [settings-expressive-result-error-dialog.png](design-proposal/settings-expressive-result-error-dialog.png)。
- 更新可用：ContentSheet；
  - medallion system_update + “发现版本 x.y.z” + “当前版本 a.b.c”；
  - 版本 pill、更新说明卡片（可滚动，长文本不撑破 sheet）；
  - 主按钮“下载”，文本“取消”。点击走现有 `download()`；
  - 更新说明为空时显示现有空文案。
- 更新就绪：ResultDialog 成功徽章，“安装更新”主按钮 + “取消”；保留“未知来源安装权限”的现有跳转逻辑。参考 [settings-expressive-update-ready-dialog.png](design-proposal/settings-expressive-update-ready-dialog.png)。
- 检查更新“已是最新”不弹窗，只更新行的说明；更新失败/可用等状态不重复显示来源。

### 3.6 忙碌遮罩

- scrim + 32dp 圆角居中卡片，64dp 进度环，标题“正在导入备份…”或“正在导出备份…”，说明“请保持应用在前台，完成后会显示结果。”
- 不可取消，不可点外部关闭；对应 `BusyKind` 文案保持不变；导入/导出完成后才显示结果对话框。
- 减少动态效果时不做旋转循环，使用静态进度/文本。

## 4. 状态矩阵

| 状态 | 页面表现 | 弹层/动作 |
|---|---|---|
| 提醒关闭 | 提醒卡变 quietCard；时间与通知权限行隐藏；switch 关闭 | 无 |
| 通知未授权且提醒开启 | 通知权限行显示“未开启”警告胶囊 | 点击走现有权限请求 |
| 定位 `NONE/EXACT/FUZZY` | 值胶囊分别显示未授权/精确/模糊 | 点击申请/系统设置 |
| 定位 `DENIED` | 值胶囊 error 文案“已拒绝，去系统设置” | 点击打开应用设置 |
| 定位服务关闭 | 值胶囊“定位服务已关闭” | 点击打开系统定位设置 |
| 动态色开 | 渐变 tile + 6 个角色色点 + 取自壁纸 | switch 关闭后整页走 fallback |
| 动态色关 | 中性 tile + 品牌三色点 + 使用品牌色 | switch 打开后使用动态色 |
| 更新检查中 | 行的说明“正在检查更新…” | 无 |
| 已是最新 | 行说明“已是最新版本” | 无 |
| 更新下载中 | 行说明“正在下载并校验安装包…”/进度文案 | 无取消 UI，不显示来源 |
| 更新可用 | 行说明“发现新版本” | ContentSheet |
| 更新就绪 | 行说明“更新已就绪” | ResultDialog（安装/取消） |
| 更新失败 | 行说明“更新失败” | ResultDialog（错误） |
| 导入方式待选 | 设置页被 scrim 覆盖 | 导入方式 ChoiceSheet |
| 导入凭证口令待填 | blocked | FormSheet（恢复/不恢复/取消） |
| 导出/导入忙碌 | blocked | BusyOverlay，不可取消 |
| 导入完成/失败、导出失败 | blocked | ResultDialog |

长英文/大字号下：行值胶囊可下移；错误值可折行；sheet 内字段和按钮可滚动；不允许省略安全文案或统计数字。

## 5. 动效（设置页专项）

1. Hero：首次进入页光页扇做一次性展开（约 -10°→0°、0.94→1）；不循环。切换主题/动态色时页光不回弹重播。
2. 动态色 tile：色点交错 40ms 出现/收起；背景渐变只做一次约 220ms 交叉淡入；不要逐个 surface 做长过渡。
3. 选择面板：选项 20→28dp 形变，check 缩放/淡入；关闭面板时已选状态立即生效。
4. 提醒时间：时间盘数字选择用 M3 TimePicker 自身反馈；保存按钮按 M3E 按压 shape。
5. 数据动作对：导出主按钮按压 shape morph；导入按钮轻抬/按压缩放；不改变布局。
6. 结果对话框：0.92→1 + alpha 弹簧；成功徽章一次 pop；不连续闪烁。
7. Busy：进度环旋转；reduce-motion 使用静态环或纯文本。
8. 所有新动效经 `rememberReduceMotion()`；reduce 时直接落终态；首页 600ms morph 不受设置页改动影响。
9. 提醒开关（3.1.0 后修补已实现）：整卡色调过渡 + 条件行 expand/shrink + fade；通知权限行
   单独显隐同样过渡。不要先换卡色再插入行，也不要给被隐藏的行留下可聚焦语义。

## 6. 大字号 / 英文 / 高对比 / 宽屏

- **2.0×**：Hero 页光让位，标题和副标题完整；每行右侧值与 switch 不挤压标题；长标题/说明可 2–3 行；卡片高度自适应；sheet 可滚动。
- **英文**：`Settings` 标题自动缩字或缩小页光；`Edit or delete past entries`、`Update mirror credentials` 等长行允许换行；值胶囊不截断；表单/结果按钮可换行或堆叠。所有新增文案提供英文资源。
- **高对比**：使用现有 `LocalIncreasedContrast`；卡片边界（特别是彩卡）在需要时加 1.5dp 描边；不可只靠色彩的选中/错误/警告状态仍需 check/图标/文案。
- **宽屏**：设置页保持单列，内容列最大 720dp 居中；Hero 图形和文字沿用同一列宽；不做两列/侧栏（至少 D1 不做）。横屏安全区/折叠屏以可用尺寸判断。
- **深色**：见设计图；彩卡使用深色容器，提醒卡从 primary 切换为 primaryContainer；白卡变暗卡；页光保持品牌插画色。
- **状态栏**：设置页顶部 Hero 可铺到状态栏下；背景层保持全宽出血，品牌 pill/标题/页光内容
  在背景内部用 `WindowInsets.safeDrawing` 顶部 inset 下移。根导航只对本页去掉顶部
  Scaffold padding（`AppTab.drawsBehindStatusBar`），左右/底部 inset 不变；不要把状态栏
  padding 加在整页外层。

## 7. 无障碍与语义

- Hero 标题和 sheet 标题是 heading；section pill 不作 heading；页光与装饰图形不朗读。
- 行整行可点；Switch 使用整行 toggleable，避免读屏重复聚焦（沿用 3.0.1 语义修复）。
- 值胶囊、错误徽标、更新状态都提供文本，不只靠颜色。
- 表单标签与输入框绑定；密码字段保持安全输入，不新增可复制明文；错误在字段下方说明。
- 选择面板的选项有 selected/role；关闭按钮有 label；back 关闭时不改变选择。
- 48dp 触控目标；按钮、开关、行在小屏和 2.0× 字号下仍可点。
- 按压不绘制 ripple / 状态层（母本 §6.1）；视觉圆小于触控区时仍保持 48dp 手势 / 语义节点；不裁内容，也不靠外层二次 clip 修补形状。
- reduce-motion、字体缩放、深色与高对比是必测状态；不要只交付默认浅色截图。

## 8. 必须保留的行为

- 设置写入仍走 `AppSettingsApplier.commit` + `SettingsEffects.effectsOf`；不绕过串行写锁。
- 选项即时生效/关闭；导入/导出仍按原流程与回调；导入模式、口令、镜像凭证、提醒时间、提醒通知权限与更新流程不变。
- 通知权限未授予时提醒时间仍可改；提醒开启但没有通知权限时显示警告行；关闭提醒时隐藏时间/通知行。
- `MirrorAuthDialog` 的凭证清除/保存与配置状态刷新不变；更新镜像凭证仍在关于卡一级显示。
- 不把更新源/存储分类/内部诊断加回设置页；不重新引入 Advanced 折叠或二级设置入口。
- 不修改启动错误页、权限系统弹窗、文件选择器、未知来源安装系统页。

## 9. 实现提示（供后续提示词使用）

- 共享组件先落在 `ui/components` 或 `ui/settings` 的可复用层，再由 `SettingsBody` 使用；保持 ViewModel/回调边界，不把状态搬进 Composable。
- 先实现 `JustDiaryExpressiveTheme`（或等价主题层）：显式 `MaterialExpressiveTheme`、`MotionScheme.expressive()`、8 角色 `JustDiaryShapes`、完整 fallback、Expressive UI 字体样式。
- 选择器/表单/结果面板用 `ModalBottomSheet` / `AlertDialog` 的 M3 稳定 API；复用到设置页；注意 insets、软键盘、焦点、返回键与 `rememberSaveable` 状态。
- 页光用矢量资源（SVG 转 VectorDrawable/Compose ImageVector 或 Canvas）；固定品牌插画色，不要挪作 UI 语义色。
- 不打包字体；不为了设计新增权限/依赖。
- 先做设置页的截图与交互测试，其它界面再按母本 §12 的顺序推进。

## 10. 验收清单与 3.1.0 验证记录

- [x] 浅色 / 深色 / 中文 / 高对比 / 2.0× 的完整设置页均有截图基线；提醒开启、动态色关闭、定位精确等默认状态在基线中可见。提醒关闭、通知未授权、定位 DENIED/SERVICES_OFF、更新状态等分支由现有 ViewModel / 业务测试与代码路径保持；未为每个分支单独新增截图。
- [x] Hero 在中文/英文、1.0×/2.0× 下不重叠、不裁切；标题 autoSize、页光让位规则成立。
- [x] 全部设置项一级可见（通知权限按既有条件在提醒开启且未授权时显示）；无折叠/二级入口；没有新增诊断行。
- [x] 选项面板选择后上报原 setter；`SettingsBodyInteractionTest` 覆盖语言选择与开关行整行回调。提醒时间、导入方式、口令校验与设置保存继续走原有 ViewModel/协调器。
- [x] 导出/导入忙碌遮罩不可取消；结果统计来自 `BackupStats`，设置/凭证恢复徽标分别对应 `settingsRestored` / `mirrorCredentialsRestored`。
- [x] 更新可用走底部内容面板，就绪/失败走居中结果对话框；来源仍不进入 UI/语义，安装权限流程未改。
- [x] 2.0×、高对比、深色、中文、弹层可滚动与导航标签 autoSize 均有截图基线；`SettingsCardContrastTest` 校验彩色卡片 supporting 文本对 fallback 浅/深色均 ≥ 4.5:1；既有开关/整行语义与 TalkBack 相关测试继续通过。真实设备 TalkBack 与动态色观感仍需人工抽检。
- [x] 非设置页只出现 fallback 色板与 MotionScheme 带来的预期截图更新；新增 C31 导航与设置 baseline 均经人工检查，无文字裁切。
- [x] 设置页保持单列 720dp 上限；手机与宽屏/折叠屏沿用同一窗口几何，未新增设备分支。

3.1.0 后修补（未重新打包）另增：`RootTabInsetsTest`（设置页只去掉顶部 root inset）、
`SettingsBodyInteractionTest` 的条件行显隐与选项 RadioButton 语义、以及
`settings_hero_safe_top_inset` 预览（模拟 24dp 安全区）。完整清单和 main 验证计数见母本 §17；
3.1.0 已发布 APK 仍是修补前构建。

## 11. 新文案与占位

以下文案在图中出现；3.1.0 已落到中英文资源（安全/既有文案保留原文）：

- Hero：中文“把每一天，调成你的样子。”；英文“Make every day your own.”；品牌 pill 显示设置页面图标 + `JUSTDIARY`，不带版本。
- 选择面板说明：“选择后立即生效”；主题底部“外观会立即更新，设置会自动保存”。
- 导出镜像凭证/备份口令副标题：沿用既有安全文案，并补充“每次都需要重新输入口令”“口令错误时不会导入任何内容”等不弱化提示。
- 导入方式副标题：“有冲突时如何处理”；warning 标题/正文见 §3.3。
- 结果对话框：“备份已经合并到本机。”；统计标签“新增/跳过/覆盖”；恢复徽标。
- 忙碌：“请保持应用在前台，完成后会显示结果。”
- 更新内容中的 3.3.3/说明是示意，必须替换为真实更新数据/发布说明；不要写死到生产。
- 语言选项的英文说明“English”、主题选项的“自动切换浅色与深色”等；如实现时觉得重复，可在不改变层级的前提下精简。

## 12. 设计图与来源

- 浅色完整：[settings-expressive-full.png](design-proposal/settings-expressive-full.png)
- 浅色首屏：[settings-expressive-viewport.png](design-proposal/settings-expressive-viewport.png)
- 深色完整：[settings-expressive-dark-full.png](design-proposal/settings-expressive-dark-full.png)
- 深色首屏：[settings-expressive-dark-viewport.png](design-proposal/settings-expressive-dark-viewport.png)
- 主题面板：[settings-expressive-theme-sheet.png](design-proposal/settings-expressive-theme-sheet.png)
- 语言面板：[settings-expressive-language-sheet.png](design-proposal/settings-expressive-language-sheet.png)
- 周起始日面板：[settings-expressive-week-sheet.png](design-proposal/settings-expressive-week-sheet.png)
- 提醒时间面板：[settings-expressive-time-sheet.png](design-proposal/settings-expressive-time-sheet.png)
- 导入方式面板：[settings-expressive-import-mode-sheet.png](design-proposal/settings-expressive-import-mode-sheet.png)
- 备份口令面板：[settings-expressive-passphrase-sheet.png](design-proposal/settings-expressive-passphrase-sheet.png)
- 导入口令面板：[settings-expressive-import-passphrase-sheet.png](design-proposal/settings-expressive-import-passphrase-sheet.png)
- 更新镜像凭证面板：[settings-expressive-mirror-auth-sheet.png](design-proposal/settings-expressive-mirror-auth-sheet.png)
- 导入结果对话框：[settings-expressive-result-dialog.png](design-proposal/settings-expressive-result-dialog.png)
- 结果错误对话框：[settings-expressive-result-error-dialog.png](design-proposal/settings-expressive-result-error-dialog.png)
- 更新就绪对话框：[settings-expressive-update-ready-dialog.png](design-proposal/settings-expressive-update-ready-dialog.png)
- 更新可用面板：[settings-expressive-update-sheet.png](design-proposal/settings-expressive-update-sheet.png)
- 忙碌遮罩：[settings-expressive-busy-overlay.png](design-proposal/settings-expressive-busy-overlay.png)
- 页光矢量：[brand-page-sun.svg](design-proposal/brand-page-sun.svg)

源文件（HTML/CSS，仅设计渲染用，不是 app 资源）：见 [design-proposal/README.md](design-proposal/README.md)。
