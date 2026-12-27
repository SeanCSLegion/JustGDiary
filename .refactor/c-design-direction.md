# JustDiary 3.0 设计方向与页面迁移计划（C1–C7）

> **后续方向提示（2026-12-27）**：本文件记录 3.0 的克制 Expressive 方案，保留为历史。用户已确认新的 Material 3 Expressive 顶层方向，并从设置页开始试点；见 [expressive-design-system.md](expressive-design-system.md) 与 [expressive-settings-design.md](expressive-settings-design.md)。新方向扩大了顶层 chrome 的表达，但本文件对内容/编辑、数据、备份、权限与行为的边界仍然有效。

- **状态：C1 已确认；C2 已完成；C3 已完成；C4 已完成；C5 已完成；C6 已完成；C6.5 已完成；C6.6 已完成；C7 已完成（2026-12-27）；C 阶段（C1–C7）完成；C8 3.0.0 已发布（2026-12-27，待真机验证）**。本文件同时记录 C1 的确认结果、C2–C7 的实施/验证（§9–§16）与 C8 发布（§17）。
- 记录时间：2026-12-27（Asia/Shanghai）；C1 开工基线 `0f1adfb`，C2 开工基线 `c60af9f`，C3 开工基线 `7cd91a0`（每轮均先核对 `git log` / `git status`，工作区干净）。
- C1 范围（历史）：只新增/更新设计文档（本文件、[ROADMAP-3.0.md](ROADMAP-3.0.md)、[STATE.md](STATE.md)）；**未修改业务代码、资源、依赖、测试或 screenshot reference**，未运行 screenshot update，未开始 C2。
- C2 范围（**已完成 2026-12-27**）：按用户确认执行主题入口、fallback secondary 角色、PageHeader Emphasized、Settings 四张静态预览与验证。结果见 §9、[c2-theme-settings-diff-report.md](c2-theme-settings-diff-report.md) 与 [c2-theme-settings-diff/](c2-theme-settings-diff/)。
- C3 范围（**已完成 2026-12-27**）：Search 时间范围 `FilterChip` 与 DateRangeSheet 快选 chip 的 shape morph 试点、reduce-motion 门控、3 张 Search 新预览、`MotionScheme.expressive()` 局部评估（已回退）。结果见 §10、[c3-search-diff-report.md](c3-search-diff-report.md) 与 [c3-search-diff/](c3-search-diff/)。
- C4 范围（**已完成 2026-12-27**）：`weekProgress.value` 三处组合期读取改 `derivedStateOf`（先测基线再改）、Home 主 CTA 按压 shape 试点、6 张 Home 月态预览。结果见 §11、[c4-home-report.md](c4-home-report.md) 与 [c4-home-diff/](c4-home-diff/)。
- C5 范围（**已完成 2026-12-27**）：Footprint 主连续记录数字 `displaySmallEmphasized`、1.0× Overview 五列长数字 fit、`footprint_light`/`footprint_dark` 两张新预览。结果见 §12、[c5-footprint-diff-report.md](c5-footprint-diff-report.md) 与 [c5-footprint-diff/](c5-footprint-diff/)。
- C6 范围（**已完成 2026-12-27**）：DiaryRead 底端 CTA 复用 `PrimaryCtaButtonShapes`；新增 7 张 Editor/DiaryRead 基线；E1 单键 trace 回归；**未开始** C7。结果见 §13、[c6-diary-report.md](c6-diary-report.md) 与 [c6-diary-diff/](c6-diary-diff/)。
- C6.5 范围（**已完成 2026-12-27**）：Settings 文案审计与精简（去重副标题、缩短更新/导出/导入措辞）；更新源诊断与“更新镜像凭证”收进默认收起的 **高级** 区域，检查更新仍在默认 About，旧入口可达；4 张 Settings 基线 + 口令对话框更新，新增 2 张高级展开基线。结果见 §14、[c6-5-settings-copy-report.md](c6-5-settings-copy-report.md) 与 [c6-5-settings-copy-diff/](c6-5-settings-copy-diff/)。
- C6.6 范围（**已完成 2026-12-27**）：共享 `QuickWriteFab`（ExtendedFAB 风格、主题 primaryContainer/onPrimaryContainer + JustDiaryShapes + 2dp 浮层阴影）；首页月/周/分栏与日记阅读态显示；首页新增 one-shot `startInWrite` 直接编辑入口；新增 week 视图基线。结果见 §15、[c6-6-quick-write-fab-report.md](c6-6-quick-write-fab-report.md) 与 [c6-6-quick-write-fab-diff/](c6-6-quick-write-fab-diff/)。
- C7 范围（**已完成 2026-12-27**）：只做全量验收与收尾（不改代码/资源/依赖/reference、不改版本号、不打包发布）；最终门禁、B6 协议性能复测、C4 重组回归、C6.6 状态矩阵/路由/a11y 回归、52 张截图摘要与延期项汇总。结果见 §16、[c7-final-validation.md](c7-final-validation.md) 与 [c7-final-validation-evidence.json](c7-final-validation-evidence.json)。**C8 发布未开始。**
- 输入与依据：[README.md](../README.md)、[docs/app-current-state.md](../docs/app-current-state.md)、[docs/screens/](../docs/screens/)、[design-system-audit.md](design-system-audit.md) §1–§11（及 §13–§22 的 B 阶段结果）、[b-stage-final-report.md](b-stage-final-report.md)、[performance-baseline.md](performance-baseline.md)、[ROADMAP-3.0.md](ROADMAP-3.0.md)。
- API 事实：2026-12-27 重新读取 `androidx.compose.material3:material3-android:1.5.0` 的 sources jar（与 B3 的 pin 一致；`gradle/libs.versions.toml:9`）。本文的稳定性判断以 1.5.0 源码上的 `@Experimental*` 注解为准，而不是以 KDoc 的 `@material3expressive` 标签为准。
- 记号：`ui/...` 是 `app/src/main/java/com/cov/justdiary/ui/...` 的缩写；`§` 默认指本文，资料文档会写明文件名。

---

## 0. 结论摘要

**推荐方向：把 JustDiary 3.0 做成「一本安静的 M3 日记」——纸面占九成，表达占一成。**

1. **方向**：采用「平静的表达型日记」这一工作假设，但把它约束为可执行的范围：保留日记的安静、纸感、内容优先、阅读舒适和既有手感；只把 Material 3 Expressive（下称 **M3E**）用在三个明确的表达点——**层级**（PageHeader 标题、Footprint 主统计数字的 Emphasized 字重）、**选择**（Search 筛选 chip 的 shape morph，试点）、**出发**（写日记主 CTA 的按压 shape morph，试点）。首页既有的 600ms + iOS 曲线 morph 原样保留。
2. **三个支柱**：① 纸面底盘，内容优先；② 表达有边，只在三个点；③ 每个人都能安静地读（dark / 动态色 / 高对比 / 2.0× / reduce motion / 宽屏与无障碍是底线）。
3. **三个明确不做**：不做全局高饱和（不换主题色、不全局 expressive color）；不做全局弹簧（不全局开 `MotionScheme.expressive()`，不改 600ms morph）；不做「M3E 组件大赏」或借机重排页面（不引入 ButtonGroup / SplitButton / ToggleButton / FloatingToolbar / wavy progress / LoadingIndicator / SegmentedListItem / MaterialShapes 等）。
4. **主题入口**：C2 把 `JustDiaryTheme` 的入口改成 **显式四参** 的 `MaterialExpressiveTheme(colorScheme = …, motionScheme = MotionScheme.standard(), shapes = JustDiaryShapes, typography = justDiaryTypography(fontScale))`。**不得零参、不得省 colorScheme/shapes/typography**；否则会回到 `expressiveLightColorScheme()` + `MotionScheme.expressive()` + `Shapes()` + `Typography()`，丢掉 dynamic color、深色与既有字体/形状。显式四参后与当前 `MaterialTheme` 等价、无视觉变化（1.5.0 的 `LocalUsingExpressiveTheme` 只在 `MaterialTheme.kt` 内部使用）。
5. **普通字号外观**：**不是全局换肤，但有可枚举的局部变化**。会变的是：PageHeader 标题字重（`headlineMedium` → `headlineMediumEmphasized`，字级/行高不变）；Footprint 主连续记录数字字重（`displaySmall` → `displaySmallEmphasized`；C5 已完成）；fallback 的 `secondaryContainer` / `onSecondaryContainer`（M3 基线紫 → 品牌蓝 tonal，C2 已确认修；只影响关闭动态色时的选中 chip、IconBadge、格式栏 active 等）；Search 被选中的筛选 chip 形状（8dp → full，未选中仍是 8dp；C3 已完成）；主 CTA 被按下时的形状（静息仍是 pill；C4 已完成 Home 试点，C6 已完成阅读页复用）。正文、编辑器、字号、行高、间距、版式、其余颜色、卡片外壳、日历几何、600ms morph 均不变（§4.10 有逐项表）。
6. **迁移顺序**：**Settings → Search → Home → Footprint → Diary/Editor**；用户建议的 Settings → Search → Home → Diary/Editor 主序不变，Footprint 作为低风险数据页插在 Home 之后、最高风险的 Diary/Editor 之前，Diary/Editor 仍为最后。理由见 §5.1。
7. **Home 专项**：C4 必须修 `weekProgress.value` 的三处组合期读取（[HomeScreen.kt:850](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L850)、[HomeScreen.kt:885](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L885)、[HomeScreen.kt:1028](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L1028)），用 `derivedStateOf` 把每帧重组降为只在阈值/交班点变化；测量方法、验收门槛与交班回归见 §5.4。
8. **验证**：现有 27 张 static screenshot 是底线；建议按 C2–C6 扩到约 49 张（+22：Settings 4、Search 3、Home 6、Footprint 2、Diary/Editor 7），补 light/dark、fontScale 2.0、高对比、reduce motion、宽屏与空态。性能门槛采用 B6 的同一 AVD/数据/协议：不劣化 E1 / B1 / D2 / morph / 滚动；C4 另要求 HomeScreen 作用域重组次数显著下降且不随帧数增长。回滚靠每屏独立 commit 的 revert，不改数据库/备份/依赖，也不做运行时设计开关。详见 §6。
9. **C1 已确认（2026-12-27）**：接受两处 Emphasized 白名单（PageHeader 标题、Footprint 主数字）；接受 Search chip 选中 morph 与主 CTA 按压 morph 的试点，Search 局部 `MotionScheme.expressive()` 作为 C3 的非默认评估；接受显式四参 `MaterialExpressiveTheme`；**不接受 fallback 现状** —— C2 用现有品牌蓝 tonal 值修 `FallbackLightScheme` / `FallbackDarkScheme` 的 `secondaryContainer` / `onSecondaryContainer`，不改 dynamic、不引入 `expressiveLightColorScheme`、不新造色系；接受迁移顺序与「D1/D3–D8 不合并、C5 修 1.0× Footprint 裁切」。确认记录见 §7。

---

## 1. 产品气质与不可牺牲的原则

### 1.1 从文档读到的 JustDiary

- **本地优先、无账号、无云同步**：数据在设备里，换机靠用户主动导出的 `.jdiary`；设置页的导入/导出、加密镜像凭证、备份回滚都是产品对用户的承诺（[README.md](../README.md)、[app-current-state.md](../docs/app-current-state.md)、[settings.md](../docs/screens/settings.md)）。这不是一个靠推荐、增长或高频反馈驱动的应用。
- **日记是唯一主角**：月/周/年日历选日期，阅读与编辑共用同一条日记路由；正文有标题、正文、列表、待办、引用、图片、地点卡；还有页内搜索、分享、草稿、多选与删除确认（[diary.md](../docs/screens/diary.md)）。阅读、首页、编辑与分享图共用同一套地点卡基线；编辑态与阅读态的字号、行高、段后距同源。
- **纸感来自克制，而不是贴图**：内容卡是 `surfaceContainerLow` + 16dp 圆角 + 1dp 描边、常态无阴影（`DiaryCard`，[Components.kt](../app/src/main/java/com/cov/justdiary/ui/components/Components.kt#L69)）；页面底色跟随 `colorScheme.surface`；颜色多数是 `onSurface` / `onSurfaceVariant` 的黑白灰层级，`primary` 只做点缀（审计 §1.7、§2.5）；系统字体、无自定义字体族（审计 §1.3：`fontFamily` 0）。留白、对齐和阅读宽度承担「纸」的观感，不需要纹理、插画或渐变。
- **时间与回顾是情感层，不是数据大屏**：Calendar 月/周/年 morph、连续记录、写作时段、月份分布是这一产品的「表达」；它们已经用了克制而精心调过的动效——首页 morph 是 **600ms + `CubicBezierEasing(0.2, 0.75, 0.3, 1)`**（[HomeMotion.kt](../app/src/main/java/com/cov/justdiary/ui/home/HomeMotion.kt)、审计 §3.2），不是 Material 的默认 spring。用户曾明确退回 400ms / 更快的方案。
- **熟悉的 M3 + 个人化**：Material 3 控件、动态取色默认开启（`AppSettings.dynamicColor = true`）、系统/浅色/深色三选一、中文与英文（[Theme.kt](../app/src/main/java/com/cov/justdiary/ui/theme/Theme.kt#L63-L95)）。fallback 只在用户关闭动态色时使用。
- **无障碍已有系统化积累**：`DynamicTypeMetrics` 逐档封顶（1.35–1.75）、`calendarSp` 半速、高对比边界、`rememberReduceMotion()`、48dp 触控目标与语义补强都是 B4–B6 已经落地的（审计 §20–§22）。3.0 不能把它们当成「以后再补」。
- **页面各自有不能挪的行为**（[docs/screens/](../docs/screens/)）：Settings 的数据导入/备份口令/权限副作用；Search 的「提交才查询、AND、范围、按日聚合、旧结果丢弃」；Home 的选中日期、窗口变化、日历语义、分页边界；Footprint 的布局持久化、拖拽/改尺寸、图表摘要；Diary 的草稿、跨日保存、待办整行、搜索命中、图片预览、分享与地点捕获。**视觉迁移不触碰这些行为契约。**

### 1.2 不能牺牲的原则（按优先级）

1. **内容与读写舒适优先**。正文/编辑的字号、行高、段距、阅读宽度（660dp 内容列）、编辑-阅读 parity、IME 与草稿行为不被视觉改版重排；首页 morph 与日历几何不做「顺手升级」。
2. **本地、离线、可信**。3.0 不新增联网、账号、权限或埋点；不改数据库、schema、备份格式、导入导出/凭证/提醒语义；视觉迁移失败可回滚且不伤数据。
3. **安静纸面，不过度装饰**。不全局高饱和、不在正文/阅读区加装饰形状、不铺纹理/插画、不给普通卡片加阴影；`primary` 仍是点缀；卡片的「纸」感来自细描边与留白。
4. **手感可预期**。600ms + iOS cubic 的首页 morph、180ms reduce 分支、既有 180/220/350ms 的页面小过渡不动；不把动效改成处处弹簧；不引入无限循环的装饰动画。
5. **每个人都能读、都能点**。dynamic color、暗色、高对比、2.0× 字号、reduce motion、宽屏/折叠屏、48dp 触控、读屏语义和标题层级，都是「平静」的一部分；不能为了表达性牺牲。
6. **视觉变更可回滚、不改变行为**。每一屏一个独立提交、截图 reference 与设计改动同提交；不改数据/依赖；任何性能或行为回退都先 revert 本屏，不带病前进。

### 1.3 长期设计规则：设置页不折叠、不藏项（2026-12-27 用户确认）

- **设置页的设置项不使用折叠、展开或二级菜单。** 所有设置项直接显示在一级列表里，用户不需要先展开“高级”或进入下一层才能看到。
- **不需要给用户看的内容应当实际删除，而不是藏起来。** 不再使用的更新源诊断、分类明细、内部状态等不进入界面、`contentDescription` 或语义树；机制和内部逻辑只在确有必要时保留。
- C6.5 在设置页加入的 `Advanced` 折叠区是方向错误，已在 3.0.0 后的设置页纠正中移除；之后设置页的新增或调整必须遵守本规则，不得重新引入折叠、二级入口或“先藏起来再说”的结构。

---

## 2. 3.0 设计方向：平静的表达型日记

### 2.1 方向陈述

> **"纸面占九成，表达占一成。"** 保留日记的安静与纸感，把 Material 3 Expressive 的形状与动效只放到少数「值得被看见」的时刻。

这意味着：

- **纸面（九成）** 不是单调，而是让内容、日期、图片和文字成为视觉主体：现有的层次、留白、圆角梯级、细描边、无阴影卡片与系统字体继续工作。
- **表达（一成）** 不是把 M3E 全量搬进来，而是三处有边界的「重音」：**层级**、**选择**、**出发**。它们都有共同特征：**只在用户已经明确关注的地方发生，只改变形状/字重，不改变信息结构、密度与布局。**
- **安静不等于无反馈**：按钮按下、筛选选中仍然有颜色/图标/形状确认；只是这些反馈克制、短、可预期，不在正文里乱跳。

### 2.2 三个设计支柱

| 支柱 | 一句话 | 在 JustDiary 里意味着什么 |
|---|---|---|
| **P1 纸面底盘，内容优先** | 先让日记好读，再谈风格 | 正文、日期、图片、地点卡仍是第一层；内容卡维持 `surfaceContainerLow` + 细描边、无阴影；阅读/编辑排版、660dp 内容列、日历几何、首页 600ms morph 原样保留；不新增装饰形状、纹理、插画、渐变或更重的色块。 |
| **P2 表达有边，只在三个点** | M3E 是重音，不是底色 | 仅 **层级**（两处 Emphasized 字重）、**选择**（Search 筛选 chip 的 shape morph，试点）、**出发**（写日记主 CTA 按压 morph，试点）使用 M3E。三处之外都维持现状；不采用 M3E 默认主题的弹性动效，不全局换色。 |
| **P3 每个人都能安静地读** | 无障碍是底线，不是增强项 | 动态色、暗色、高对比、2.0× 字号、reduce motion、宽屏与折叠屏、读屏语义/触控目标全部保持；reduce motion 下形状直接落定、不 morph；每个表达点都要有不依赖动效的静态状态（选中颜色、勾选图标、按钮文字）。 |

### 2.3 三个明确不做的事

1. **不做「处处高饱和」。** 不把 `expressiveLightColorScheme()` 换进来，不重做 dynamic 色板或整体换掉 fallback 色系（只按用户确认修 fallback 的 `secondaryContainer` / `onSecondaryContainer` 两个角色），不在正文或卡片里加高饱和色块；`primary` 仍只做少量强调。动态取色继续默认开启，暗色继续跟随系统/用户设置。
2. **不做「处处弹簧」。** 不全局启用 `MotionScheme.expressive()`；不把 600ms + iOS cubic 的首页 morph 换成 spring；不给正文、编辑器、滚动、翻页、每次点击加弹跳/回弹/无限动效；`MotionScheme.standard()` 是全局默认，`expressive()` 仅在明确的局部验证里被评估。
3. **不做「M3E 组件大赏」或借机重排。** 不为「用上」新组件而引入 ButtonGroup、SplitButton、ToggleButton、FloatingToolbar、wavy progress、LoadingIndicator、SegmentedListItem、MaterialShapes；不改导航、信息架构、卡片布局、字号阶梯、间距、日历几何或正文排版。**没有真实使用场景的组件就不做。**

### 2.4 表达点白名单（3.0 全部 M3E 使用面）

| 表达点 | 页 / 范围 | 3.0 做法 | 不做 | 回退 |
|---|---|---|---|---|
| **层级** | PageHeader 标题（Settings / Search / Footprint）；Footprint 主连续记录数字 | `headlineMediumEmphasized`（28/36，medium 字重）；`displaySmallEmphasized`（36/44，medium 字重） | 不动正文、编辑器正文、列表行文、对话框标题、SectionTitle；不改字号/行高/字体族 | 若 2.0× / 中英文出现意外换行，改回普通角色 |
| **选择** | Search 时间范围筛选、DateRangeSheet 快选 chip（C3 已完成） | `FilterChip(shapes = ChipShapes(...))`：未选中 `small`（8dp，保持现状）、选中 `full`（pill）、按下 `small`；reduce 用同形 | 不换 ToggleButton；不做全局 chip morph；不改历史搜索词 chip 的选中（它本就无选中态）；不改 chip 尺寸/图标规则 | 回到当前 8dp 单形状，保留颜色 + 勾选图标 |
| **出发** | 首页「写日记 / 继续写日记」主 CTA（C4 试点）；若通过，C6 阅读页「写日记」复用同一 helper | `Button(shapes = ButtonDefaults.shapes())`：静息仍为 pill，按下 morph 为 8dp；动画用 `DefaultEffects`（源码注释明确避免 bounce） | 不改按钮位置/文案/大小/颜色；不做 ButtonGroup/SplitButton/FAB menu；不改保存/返回等次要动作 | 回退为普通 `Button`，无按压 morph |
| **既有主轴** | Home 月↔周 / 年↔月 morph | **原样保留** 600ms + iOS cubic；reduce 180ms Linear；`-slow-morph` 3000ms 仅 debug | 不用 `MotionScheme` 替换；不改阈值 0.0 / 0.5 / 1.0；不改几何或物理 | 不适用（不动） |

**明确不是表达点的部分**：底部导航、tab 切换、页面进出、返回手势、列表滚动与惯性、卡片按压/长按、Switch、RadioButton、弹窗、BottomSheet、Snackbar、骨架屏、加载指示、图片预览、编辑器文字输入与选区、段落格式栏、分享长图。它们在 3.0 里**保持现状**；不因为它们「可以换 M3E」就换。

### 2.5 与 M3E 的关系（一句话）

**M3E 在 JustDiary 3.0 里是一组形状/字重/动效的重音工具，不是换肤模板。** 我们采用它的主题入口（显式四参）、标准动效基线、Emphasized 字重，并小范围试点它的 shape morph；不采用它的默认色、默认 expressive 动效，也不采用为「表达」而表达的新组件。

---

## 3. material3 1.5.0 真实 API 与采用矩阵

### 3.1 核对方法与稳定性口径

- 依赖：material3 固定 **1.5.0**（`gradle/libs.versions.toml:9`；B3 已升级，BOM 2026.09.00 / Compose 1.12.1 未变）。
- 本轮重新下载并读取 `androidx.compose.material3:material3-android:1.5.0` 的 sources jar（`commonMain/androidx/compose/material3/…`），下文行号均指该 sources；只作为 API 事实，不改依赖。
- **「稳定」**：1.5.0 源码中该公开声明不带调用方需要处理的 `@ExperimentalMaterial3ExpressiveApi` / `@ExperimentalMaterial3Api` 注解。**「实验」**：需要 `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`。KDoc 里的 `@material3expressive` 只是文档标签，不是 opt-in 标记。即使稳定，也应视为 1.5.0 时点的 API，不承诺跨版本不变。
- **与常见误读不同的关键事实**（均按 1.5.0 sources）：
  1. `MaterialExpressiveTheme`、`MotionScheme`、`MotionScheme.standard()/expressive()`、`Typography.*Emphasized`、`Shapes.largeIncreased/extraLargeIncreased/extraExtraLarge`、`ButtonGroup`、`SplitButtonLayout`、`ToggleButton`、`FloatingToolbar`、wavy progress、`SegmentedListItem`、`FilterChip` 的 `shapes: ChipShapes` 重载、`Button` 的 `shapes: ButtonShapes` 重载都**没有**调用方 opt-in 注解；本轮把 **`MaterialShapes`（含 `toShape()` / `toPath()` / `Morph.toPath()`）** 和 **`LoadingIndicator` / `ContainedLoadingIndicator`** 判为实验（源码标了 `@ExperimentalMaterial3ExpressiveApi`）。本轮不使用这两类实验 API，因此不新增 `@OptIn`。
  2. **1.5.0 没有公开的通用 `animateShape` / `ShapeAnimationSpec`**；可用的 shape morph 是组件自带的 `*Shapes` 参数（`ToggleButtonShapes`、`ChipShapes`、`ButtonShapes`、`ListItemShapes` 等）。自定义形状 morph 只能走实验的 `MaterialShapes` / `Morph` 路径，`MaterialShapes` 是 35 个 `RoundedPolygon`（`Circle`、`Square`、`Slanted`、`Arch`、`Fan`、`Arrow`、`Pill` 等）。
  3. **`MaterialExpressiveTheme` 在顶层调用时的缺省值不是当前主题**：缺 `colorScheme` → `expressiveLightColorScheme()`（只有浅色、无 `expressiveDarkColorScheme`）；缺 `motionScheme` → `MotionScheme.expressive()`；缺 `shapes` → `Shapes()`；缺 `typography` → `Typography()`（默认 15 参构造；其 15 个 `*Emphasized` 字段只是标准角色的别名，拿到的是普通字重，并不会自动得到 expressive 字重——不能指望主题默认提供 Emphasized）。**只有在另一个 `MaterialExpressiveTheme` 内层时**它才继承当前值（内部标记 `LocalUsingExpressiveTheme`）；放在普通 `MaterialTheme` 内或顶层时，缺少的参数仍走上述 expressive 默认，普通 `MaterialTheme` 不会兜底。我们当前是顶层替换，不能依赖继承分支。**结论：必须在顶层显式传 `colorScheme`、`shapes`、`typography`（以及 `motionScheme`），否则会丢掉 dynamic color、深色、`JustDiaryShapes` 与 `justDiaryTypography(fontScale)`。**
  4. `MaterialTheme` 在 1.5.0 有公开五参重载（`colorScheme`, `motionScheme`, `shapes`, `typography`, `content`），`MaterialTheme.motionScheme` 公开；`MaterialTheme.Values.motionScheme` 的默认是 `standard()`。因此显式传 `MotionScheme.standard()` 与当前隐式默认等价。
  5. 1.5.0 的 `LocalUsingExpressiveTheme` 只在 `MaterialTheme.kt` 内部出现（没有其他组件读取）；**当四项全部显式传入时，`MaterialExpressiveTheme` 与 `MaterialTheme` 的行为等价**。这也是 C2 可以用「显式四参的 MaterialExpressiveTheme」作为入口而不改变观感的原因。

关键源码索引（1.5.0 sources，供复核）：`MaterialTheme.kt:91-105`（五参 `MaterialTheme`）、`:238-267`（`MaterialExpressiveTheme` 与默认值）、`:171`（默认 `standard()`）；`MotionScheme.kt:45-135`；`Typography.kt:127-141`；`Shapes.kt`（新角色）；`MaterialShapes.kt:55-140`；`ToggleButton.kt:157,1505`；`Chip.kt:730,2589,4217`；`Button.kt:236,1169,1884`；`ButtonGroup.kt:129`；`SplitButton.kt:120,204`；`FloatingToolbar.kt:175,351,632`；`WavyProgressIndicator.kt:98,281,387`；`LoadingIndicator.kt:96-98,500`；`ListItem.kt:584`、`ListItemDefaults.kt:449`；`SegmentedButton.kt:130,328,364`；`ColorScheme.kt:1172`（`expressiveLightColorScheme`）。

### 3.2 采用矩阵

**判定定义**：**现在采用** = 纳入 3.0 默认方案并在 C2–C6 落地；**试点中评估** = 只在一个页面/一个状态试用，经过 before/after 截图、reduce-motion、语义与性能检查后再决定是否保留，未通过即回退；**不做** = 3.0 范围内不引入（不是永久否定）。

| 项目 | 1.5.0 真实 API / 稳定性 | 决定 | 理由与边界 |
|---|---|---|---|
| `MaterialExpressiveTheme` | `colorScheme? / motionScheme? / shapes? / typography? / content`；无实验 opt-in。顶层缺省 = `expressiveLightColorScheme()` + `expressive()` + `Shapes()` + `Typography()` | **现在采用**（仅显式四参入口） | C2 把 `JustDiaryTheme` 内的 `MaterialTheme` 换成显式四参 `MaterialExpressiveTheme`：`colorScheme` 原样（dynamic/fallback + dark）、`shapes = JustDiaryShapes`、`typography = justDiaryTypography(fontScale)`、`motionScheme = MotionScheme.standard()`。**零参 / 缺 colorScheme 会丢 dynamic 与深色，禁止**。显式后无视觉变化，且把 3.0 的入口意图写死。 |
| `MotionScheme.standard()` | 稳定；6 个 spec（fast/default/slow × spatial/effects）；`MaterialTheme` 五参重载；默认即 standard | **现在采用** | 全局显式传 `MotionScheme.standard()`（与当前默认等价，无行为变化）；作为所有 M3 组件的动效基线，也是 `expressive` 试点的对照。 |
| `MotionScheme.expressive()` | 稳定；更弹的 spring 集合 | **试点中评估 → C3 局部评估后不采用** | **不全局开启**。C3 只在 Search 筛选行临时包一层局部作用域试用：静态无收益，FastSpatial 数值更弹更慢（overshoot 0.15%→9.48%，2% 稳定 0.13s→0.21s），已回退，默认保持 standard。C4 若要再评估须另证收益。绝不用于 600ms 首页 morph、编辑器、滚动与页面转场。 |
| `Typography.*Emphasized`（15 个） | 稳定；与普通角色同字号、同行高，只改字重（如 `headlineMedium` regular → `headlineMediumEmphasized` medium）；`justDiaryTypography` 已在 B4 对 15 个角色套 `scaledRole()` | **现在采用**（白名单 2 处） | 只用于 PageHeader 标题 → `headlineMediumEmphasized`，以及 Footprint 主连续记录数字 → `displaySmallEmphasized`。正文/编辑/列表/对话框/SectionTitle 不用；不改字号、行高、字体族。 |
| `JustDiaryShapes` | 项目自定义 5 角色 4 / 8 / 12 / 16 / 28，B4 起已传给主题；自绘用 `Radius` | **现在采用（保持）** | 3.0 的 shape 梯级不变；M3 shape 与自绘同源；不新增角色、不改圆角。 |
| 新 shape 角色 `largeIncreased` / `extraLargeIncreased` / `extraExtraLarge` | 稳定；1.5.0 公开，默认 20 / 32 / 48dp；`Shapes` 构造函数有默认值，原 5 参构造仍可用 | **不做** | 没有要用到 20/32/48 的场景；继续只走 4 / 8 / 12 / 16 / 28；不为「更 expressive」扩大圆角。 |
| `MaterialShapes`（35 个 `RoundedPolygon`、`toShape()`、`toPath()`、`Morph.toPath()`） | **实验**（`@ExperimentalMaterial3ExpressiveApi`） | **不做** | 装饰性多边形与日记纸面冲突；没有自定义 morph 需求；1.5.0 也没有稳定的通用 shape morph API。 |
| `ButtonGroup`（`ButtonGroupScope`、`ButtonGroupDefaults`） | 稳定；按下时子按钮按 `expandedRatio` 伸展，使用 `FastSpatial` 动效 | **不做** | 没有「一组可扩展主操作」的真实任务；会让表单/工具按钮在按压时伸缩，违反安静与可预期；不为 demo 而用。 |
| `SplitButtonLayout` + `SplitButtonDefaults.LeadingButton/TrailingButton` | 稳定；没有单函数 `SplitButton`，公开入口是 `SplitButtonLayout` 与 `SplitButtonDefaults.*` | **不做** | 产品没有「主动作 + 溢出次要动作」的场景；硬造会引入层级与可发现性问题。 |
| `ToggleButton`（及 `ToggleButtonDefaults` / `ToggleButtonShapes`） | 稳定；默认形状 full → pressed small → checked medium（方形化）；最小高度 40dp 级别 | **不做** | 与现有 Switch / FilterChip 角色重叠；40dp 高与 32dp chip 密度不一致，「选中变方」对日记偏吵；可用的筛选场景交给 Chip 的保守 morph。 |
| **Chip 的 shape morph**：`FilterChip(..., shapes: ChipShapes)`（`ElevatedFilterChip`/`InputChip` 同样有重载） | 稳定，opt-in 重载；默认普通 `FilterChip` 仍是单形状 `shape`（小=8dp）；`FilterChipDefaults.shapes()` = 未选中 medium(12) / 选中 full / 按下 small(8)；`ChipShapes(shape, selectedShape, pressedShape)`；**shapes 重载默认 `colors = tonalFilterChipColors()`（与现有 `filterChipColors()` 不同），且带图标时的默认 `horizontalArrangement` 与现有无参默认不同；必须显式传回原值** | **试点中评估 → C3 试点保留（仅 Search 时间筛选）** | 只在 C3 的 Search 时间范围筛选与 DateRangeSheet 快选 chip 试用。**首选保守 shapes：未选中 `small`(8，保持现状) / 选中 `full` / 按下 `small`**；不改未选中外观；`reduce` 时三态同 shape，不 morph。若 trial 太跳或影响布局，回退现状（8dp 单形状，颜色 + 勾选已足够）。 |
| **Button 按压 shape morph**：`Button(..., shapes: ButtonShapes)` | 稳定，opt-in 重载；`ButtonDefaults.shapes()` = 静息 full(pill) / 按下 small(8)；源码用 `DefaultEffects` 且注释明确「避免 bounce」；`ButtonDefaults.shape` 当前也是 full | **试点中评估 → C4 试点保留（仅 Home 主 CTA）** | C4 在 Home「写日记 / 继续写日记」主 CTA 使用 `PrimaryCtaButtonShapes`，C6 在同一 helper 上复用给 DiaryRead「写日记 / 继续写日记」底端 CTA：静息 pill / 按下 8dp / reduce 同 pill；显式 `contentPadding=ButtonDefaults.ContentPadding` 保尺寸。旧 34 张（C4）与旧 42 张（C6）均逐字节未变。 |
| `FloatingToolbar`（`HorizontalFloatingToolbar` / `VerticalFloatingToolbar`、`FloatingToolbarDefaults`、`FloatingToolbarScrollBehavior`） | 稳定；带展开/收起、滚动行为与 FAB 位置 | **不做** | 编辑器已有 `DiaryFormatBar`（9 个 48dp 控件、横向滚动、语义完整，B6 刚修过）；换成浮动工具栏会改输入区高度、滚动与 IME/可达性，风险远大于收益。 |
| wavy progress（`LinearWavyProgressIndicator` / `CircularWavyProgressIndicator`） | 稳定；波浪 + 循环动画 | **不做** | 波浪是注意力装饰，且 3.0 没有需要它的进度场景；现有 `LinearProgressIndicator` / `CircularProgressIndicator` 保持。 |
| `LoadingIndicator` / `ContainedLoadingIndicator` | **实验** | **不做** | 实验 API；形变循环更抢眼；`BusyOverlay`、`SkeletonRows` 与现有进度指示已满足。 |
| `SegmentedListItem`（`ListItemShapes`、`ListItemDefaults.segmentedShapes`）与 `SegmentedButton` 家族 | 稳定；`SegmentedListItem` 按 index/count 计算首尾形状并做按压/选中形状 morph；`SegmentedButton` 只有静态 `itemShape`、无 shape morph | **不做** | Settings 是自研的整行 `toggleable` SwitchRow / ValueRow（含 48dp、2.0× 堆叠与读屏语义）；换成 segmented list 会改密度、语义与高对比结构。Search 的筛选是 chip 语义，不是分段按钮。 |
| `expressiveLightColorScheme()` | 稳定；只改 4 个 `on*Container` 角色；**没有 dark 版本** | **不做** | 会丢当前 dynamic / fallback / dark 的选择；3.0 不使用任何 expressive color scheme。 |
| `MaterialShapes` 之外的自定义 shape morph API | 1.5.0 没有公开的 `animateShape`/`ShapeAnimationSpec` | **不做** | 3.0 的 morph 只经上述组件 `*Shapes` 重载；不造自绘 morph。 |

> 「试点中评估」的三项（`MotionScheme.expressive()`、Chip morph、Button 按压 morph）都不是既定事实：C2 先验证主题与 Emphasized，C3 再试 Chip，C4 再试 Button；一项不通过，不影响其它已确认部分。

### 3.3 组合规则（防止「主题一换就全丢」）

- 唯一主题入口是 `JustDiaryTheme`。C2 之后它的 `MaterialExpressiveTheme` 调用**必须**显式传四项：`colorScheme`（dynamic / fallback 与 dark 计算后的结果）、`shapes = JustDiaryShapes`、`typography = justDiaryTypography(fontScale)`、`motionScheme = MotionScheme.standard()`；`content` 保持原样。**任何情况下不允许零参 `MaterialExpressiveTheme()` 或省略 colorScheme。**

  ```kotlin
  MaterialExpressiveTheme(
      colorScheme = colorScheme,                 // dynamic / fallback + dark；不得省略
      motionScheme = MotionScheme.standard(),   // 不全局开 expressive
      shapes = JustDiaryShapes,
      typography = justDiaryTypography(fontScale),
      content = content,
  )
  ```

- 颜色选择逻辑（`dynamicLight/DarkColorScheme`、`FallbackLight/DarkScheme`、`darkThemeFor`）**不改**；高对比/减少动效 local provider 不改；`JustDiaryColors` 派生不改。
- 如果未来要在局部子树评估 `MotionScheme.expressive()`：只允许包在具体组件（如 Search 筛选行）外，使用 `MaterialTheme(motionScheme = MotionScheme.expressive())` 这类显式覆盖，并单独记录；不做全局默认。评估范围之外不要 chain 多层主题。
- 不使用实验 API。若未来确实需要 `MaterialShapes` 或 `LoadingIndicator`，单独开题、单独 `@OptIn`，不夹带进 3.0。

---

## 4. 具体设计决策

### 4.1 动态取色与 fallback 色板

- **动态取色继续是默认路径**：`dynamicColor` 默认 `true`（`AppSettings` 默认，未改）；`dynamicLightColorScheme` / `dynamicDarkColorScheme` 仍由当前 themeMode 决定（[Theme.kt:72-78](../app/src/main/java/com/cov/justdiary/ui/theme/Theme.kt#L72-L78)）。3.0 不关闭、不替换、不新增强制品牌色方案。
- **不引入 `expressiveLightColorScheme()`**，不把 dynamic 改成固定色；`MaterialExpressiveTheme` 的 `colorScheme` 仍由我们计算后显式传入，保证 dynamic 与深色不丢。
- **fallback 色板（C2 已确认修）**：保留原 `primary` / `onPrimary` / `primaryContainer` / `onPrimaryContainer` 4 个品牌角色（[Theme.kt:37-50](../app/src/main/java/com/cov/justdiary/ui/theme/Theme.kt#L37-L50)），并**只新增覆写 `secondaryContainer` / `onSecondaryContainer`**；其余角色仍为 M3 基线。不改 `dynamicLightColorScheme` / `dynamicDarkColorScheme`，不引入 `expressiveLightColorScheme()`，不新增 hex、不改 8 个 Brand 常量、不新造色系。
  - 取值：直接复用现有品牌蓝 tonal 家族中已有的「容器对」，避免新造颜色 ——
    - light：`secondaryContainer = BrandLightPrimaryContainer`（`#DBEAFE`）、`onSecondaryContainer = BrandLightOnPrimaryContainer`（`#001A41`）；
    - dark：`secondaryContainer = BrandDarkPrimaryContainer`（`#00458F`）、`onSecondaryContainer = BrandDarkOnPrimaryContainer`（`#D6E3FF`）。
  - 对比度：两组前景/容器对为 **14.06:1（light）/ 7.25:1（dark）**，均高于 WCAG AA 正文 4.5:1；由新增测试锁住（阈值 ≥4.5，且值必须等于上述品牌 tonal 角色）。`secondary` / `onSecondary` 等其他角色不在本次修改内。
  - 影响面（预期）：关闭动态色时，使用 `secondaryContainer` / `onSecondaryContainer` 的地方从 M3 基线紫变成品牌蓝 tonal —— `FilterChip` 选中态（material3 内部用 secondaryContainer）、`IconBadge` 图标徽标、`DiaryFormatBar` 的 active 胶囊底/前景，以及引用它们的 preview。动态色开启时仍跟随系统壁纸，不受本次 fallback 修改影响。
- **C2 已落地（2026-12-27）**：两处覆写已写入 [Theme.kt:45-60](../app/src/main/java/com/cov/justdiary/ui/theme/Theme.kt#L45-L60)；`FallbackColorSchemeTest` 锁住两组 tonal 与 14.06:1 / 7.25:1，`ThemeTokenWiringTest` 验证 dynamic / fallback / dark 三条路径；实际截图变化见 [c2-theme-settings-diff-report.md](c2-theme-settings-diff-report.md) §4。
- **验收**：`ThemeModeTest`、`ThemeTokenWiringTest`、`JustDiaryColorsTest`、`DynamicTypeMetricsTest` 保持通过；新增的 theme wiring 断言确认显式四参后 `colorScheme` / `shapes` / `typography` / `motionScheme` 都来自 `JustDiaryTheme`（而非 M3E 缺省值）；screenshot 继续固定 `dynamicColor = false`（与 B2 相同，不假装覆盖 dynamic；dynamic / 真机仍按长期约定 pending 非阻塞）。

### 4.2 暗色

- 保持既有 `darkThemeFor` / `isDarkTheme` 与 `dynamicDarkColorScheme` / `FallbackDarkScheme`；不新增暗色色板、不改成纯黑、不新增「暗色下的表达形状」。
- **`MaterialExpressiveTheme` 没有默认深色**：因为 `colorScheme` 必须显式传入，深色才不会掉；这是 §3.1 的重点。`expressiveLightColorScheme()` 明确不用。
- 3.0 新增的每个 preview / 状态都要有 dark 版本；新组件（chip morph 选中态、CTA 按压后的形状）在 dark 下必须仍是同一语义、不靠光晕或阴影辨认。现有 `darkColorScheme` 的层级不动。
- 验收：新增 Settings 与 Editor 的 dark baseline；现有 Search dark / Footprint（补 dark） / Home month dark 等；无 light-only 颜色字面量加入。

### 4.3 字体层级

- **保留两套 15 角色**：`justDiaryTypography(fontScale)` 的普通 15 角色与 B4 已补齐的 15 个 `*Emphasized` 角色继续是 UI 层唯一入口（[Type.kt](../app/src/main/java/com/cov/justdiary/ui/theme/Type.kt)）。所有角色继续走 `scaledRole()` 与 `DynamicTypeMetrics` 的逐档封顶；**不改字号、行高、字体族、字重阶梯**。内容层 `TypeSize` / `EditorTypography` / `calendarSp` 原样保留。
- **Emphasized 只用于白名单两处**：
  1. `PageHeader` 标题：`headlineMedium` → `headlineMediumEmphasized`（28sp / 36sp，regular → medium；[Components.kt:349](../app/src/main/java/com/cov/justdiary/ui/components/Components.kt#L349) 附近的 PageHeader）。影响 Settings、Search、Footprint 与 DesignSystemSmoke preview；三页共用，随 C2 一起审 diff。
  2. Footprint 的主连续记录数字（`StreakStat` 的 `primary = true`）：`displaySmall` → `displaySmallEmphasized`（36sp / 44sp，regular → medium；[FootprintCards.kt](../app/src/main/java/com/cov/justdiary/ui/footprint/FootprintCards.kt) 的 `StreakStat`）；C5 落地。
- **以下不用 Emphasized**：正文/编辑器正文、列表行、卡片标题（`SectionTitle`）、对话框标题、Snackbar、底栏、Home 的 Canvas 月份标题与顶栏、Diary Hero/日期标题。理由：正文和编辑器的舒适性不能被「加重」，标题层级已够；只有 PageHeader 与主统计数字能从重音中获益而几乎不改布局。
- **C2 发现并修复的 API 细节**：无参 `Typography()` 在 1.5.0 会命中 15 角色重载，把 15 个 `*Emphasized` 字段全部别名成普通角色（weight 400）——只换 PageHeader 的 style 不会产生任何字重变化。`justDiaryTypography` 已改用 `Typography(fontFamily = FontFamily.Default)` 的 30 角色构造（[Type.kt:36-39](../app/src/main/java/com/cov/justdiary/ui/theme/Type.kt#L36-L39)），取得官方 emphasized 字重（medium/bold）后再做原有 `scaledRole()`；字号/行高不变、封顶仍生效。`DynamicTypeMetricsTest` 新增字重断言，`PageHeaderTest` 以真实 `TextLayoutResult` 断言标题 Medium 28/36、副标题 Normal 14。
- 语义不变：`PageHeader` 与 Hero 的 `heading()`（B6 已加）保留；页标题仍是 heading。Emphasized 只是字重，字号/行高不变，因此 2.0× 与高对比的风险主要是字宽造成的换行——由 2.0× 截图验证。
- 若用户不希望任何静态字重变化，去掉该白名单即可恢复现状；其余设计不受影响。

### 4.4 形状梯级

- **只保留一条 M3 形状梯级**：`JustDiaryShapes = extraSmall 4 / small 8 / medium 12 / large 16 / extraLarge 28`，继续由 `MaterialTheme`/`MaterialExpressiveTheme` 的 `shapes` 下发（B4 起）。自绘继续用 `Radius`；`CircleShape`（full）用于胶囊类，不进入 `Shapes`。
- 不引入 `largeIncreased` / `extraLargeIncreased` / `extraExtraLarge`；不改卡片 16dp、面板 28dp、输入 12dp、徽标 12dp、条 4dp；不用 `MaterialShapes` 的 35 个多边形。
- 3.0 唯一的形状变化来自 §2.4 的两个试点，且都复用现有梯级：
  - Chip：`shape = MaterialTheme.shapes.small`（8，未选中保持）、`selectedShape = CircleShape`（full）、`pressedShape = MaterialTheme.shapes.small`。M3E 默认的 `FilterChipDefaults.shapes()` 会把未选中也改为 12dp；我们优先用**保守自定义**，把未选中留给现状，只让选中态 full 化。若视觉审查认为默认的 12/full/8 更合适，再考虑；默认建议保守。**注意 `FilterChip(shapes = …)` 是另一重载：它的默认 colors 是 `tonalFilterChipColors()`（不是当前的 `filterChipColors()`），带图标时默认 `horizontalArrangement` 也是 compact 版；C3 必须显式传回 `colors = FilterChipDefaults.filterChipColors()`、`horizontalArrangement = FilterChipDefaults.horizontalArrangement()`（并保持现有 border/elevation/contentPadding），否则未选中也会变色、勾选图标与文字间距会变。**
  - Button：`ButtonDefaults.shapes()` 的静息 `full` 与当前一致，按下 `small`(8)；不改变未按下的 pill。
- 空态图标、checkbox、徽章、卡片外壳、Dialog、BottomSheet 形状全部不变。
- 验收：`DesignTokensTest` 的 shape 值不动；无新增 `RoundedCornerShape` 字面量；Chip 未选中态在截图里保持原形状；高对比下形状不承担对比度语义（颜色/勾选图标仍在）。

### 4.5 间距

- `Spacing`（xxs 2 / xs 4 / sm 8 / md 12 / lg 16 / xl 24 / xxl 32 / xxxl 48）与旧别名（card、rowIcon、hitTarget、page）保持；**3.0 不新增 spacing token、不全局重排、不改任何数值**。B4 已做完等值采用；3.0 只用现有 token。
- 日历/月流/morph 的几何常量、组件级度量（MenuDefaults、FormatBarMetrics、SearchBarMetrics、LocationCardMetrics、ReadLayout、BlockGeometry）继续留在本地，不并入 `Spacing`；不动 16dp 页边距的几何实现。
- Emphasized 与普通角色同字号、同行高，不改变行高/卡片高度（字宽导致的换行由 2.0× preview 验证）；shape morph 只改形状，不改布局尺寸。
- 唯一的「例外修复」在 C5：1.0× Footprint Overview 的五列长数字裁切（`86,420` → `86,42(`）属于既有溢出 bug，不是间距改版。优先只在长数字上做最小 fit（例如按列宽降一档字号/压缩字宽策略），**不改列数、行高、卡高或 2.0× 两列回退**；修复前后须有 1.0× 与 2.0× 截图对比。

### 4.6 动效

- **保留**：首页 morph 的 600ms + `CubicBezierEasing(0.2, 0.75, 0.3, 1)`（`JustDiaryMotion.MorphMs` / `JustDiaryEasing.Morph`，[HomeMotion.kt](../app/src/main/java/com/cov/justdiary/ui/home/HomeMotion.kt)）；reduce 的 180ms Linear；`-slow-morph` 的 3000ms Linear（仅 debug）；既有 120 / 220 / 350ms、Standard / Exit / Linear、月流 spring（1.14 / 130）与全部既有转场；`JustDiaryMotion` / `JustDiaryEasing` 的既有采用。**3.0 不改任何既有动画的时长/缓动/物理或阈值。**
- **全局默认用 `MotionScheme.standard()`**（显式传入，与当前默认等价）；`MotionScheme.expressive()` 只作局部试点评估（§3.2），未通过前不启用；**不全局开 expressive**。**C3 局部评估结论**：临时包在 `timeFilter` 行外试用后回退（静态无差异；FastSpatial standard 0.9/1400 vs expressive 0.6/800；阶跃响应 overshoot 0.15% → 9.48%，2% 稳定 0.13s → 0.21s，更弹更慢且无明确收益）；默认仍 standard。
- **新增的形状动效只有两个受控试点**（§2.4）：
  - Chip shape morph：由 `ChipShapes` 重载驱动，内部使用 `FastSpatial` 的当前 motion scheme（全局 standard）。
  - Button 按压 morph：由 `ButtonShapes` 重载驱动，内部用 `DefaultEffects`，源码注释明确「避免 bounce」；采用它是为了有确认感而不是弹一下。
- 不新增 `spring`、`animateShape`、无限循环、共享元素转场或 FAB menu；不在滚动、翻页、输入、选区、图片预览里加新动效。既有 M3 组件自带动效（NavigationBar、Switch、Dialog、BottomSheet 等）保持 1.5.0 默认，不重写。
- 验收：`HomeMotionTest` 不变（600/180/3000 分支）；新 shape helper 的 reduce 分支由纯函数/Compose 断言覆盖；`morph-log` 帧率/最长帧不劣化（§6.4）；无新增无限动画。

### 4.7 reduce-motion

- `rememberReduceMotion()`（`LocalReduceMotion || !ValueAnimator.areAnimatorsEnabled()`）语义**不变**；不新增 `LocalReduceMotion` 读取点；新表达点必须通过它（或由纯 helper 接收其布尔值）决定形状/动画。
- **reduce 行为**：Chip 三态使用同一个 `small` 形状（不 morph，选中仍由 `secondaryContainer` + 勾选图标表达）；Button 的按下与静息使用同一个 `full` 形状（不 morph）；`MotionScheme.expressive()` 试点在 reduce 下不参与。**不依赖「系统 animation scale=0 会替我快进」**——`LocalReduceMotion=true` 时我们也走同形分支。
- 既有 reduce 分支（morph 180ms 等）不改；不新增无限动画；不把 `LoadingIndicator` 的循环带入。
- 验证：`PreviewFrame` 增加仅用于截图测试的 `reduceMotion` 参数，在 theme 内提供 `LocalReduceMotion = true`；C3/C4 各加 1 张 reduce preview（静态终态应与常规一致）；新增纯断言（reduce 时 chips/button shapes 全等）；必要时用 Compose 时钟测试 0 时长；真机「移除动画」仍按长期约定 pending，不写成已通过。

### 4.8 高对比

- 保持 B6 已扩展的 `contentBorder` / `contentBorderStrong` / `DiaryContrast` 边界与 `diaryOutlinedTextFieldColors`；不新增颜色，不重画高对比；Emphasized 字重不降低对比；shape morph 不承担对比度信息（选中仍有颜色 + 勾选图标）。
- 新增的 Settings / Home / Editor / DiaryRead 高对比 preview 用于确认新状态；现有 `search_screen_high_contrast`、`footprint_high_contrast` 保持。Chip 选中态在高对比下的容器色仍由当前 colorScheme 决定，若它不够清晰，C3 试点必须用现有 `contentBorder`/文字对比规则修正，不能靠新色。
- 不做「深色 + 高对比」的全组合矩阵（成本高），若 C3/C4 发现关键交互在深色高对比下不可读再补；真机对比度实际测量仍 pending、非阻塞。

### 4.9 大字号

- `DynamicTypeMetrics` 的逐档封顶（1.35–1.75）、`calendarSp` 半速、`TypeSize.ladder`、`EditorTypography` 与 `justDiaryTypography(fontScale)` 的 `scaledRole()` 全保留；`Emphasized` 角色在 B4 已全部走 `scaledRole()`，3.0 不改。**不新增裸 `sp` / `fontSize`**，不把新组件改成固定高。
- 2.0× 验证面从既有 7 张扩到 Settings、Search、Home、Editor（+ 原有 DiaryRead/HomeDayPanel/Footprint/DateRangeSheet/HomeTopBar/DiaryTopBar/CompactMonthTitle）；新白名单（PageHeader、Footprint 主数字）与 chip/CTA 形状在 2.0× 下必须不裁切、不重叠。
- 不动 B6 的既有大字号成果：Footprint 380/540 自适应、DateRangeSheet FlowRow/上下字段、compact 月标题 57dp、Editor 角标 `DynamicTypeMetrics`。
- **明确延后（3.0.0 时）**：`CalendarDayGrid` 大字号日号/固定行高、CalendarWeekdayHeader 常量、FormatButton 40→48dp 宽、单图卡 40dp min、M3 Dialog/Snackbar 大字号逐项——不在 3.0.0 迁移承诺内（§5.5）；其中多数已在 3.0.1 补丁处理，见 §19。

### 4.10 本次是否改变普通字号下已有外观？

**结论：会变，但不是换皮；变化被限制在下表列出的项目，其余一律不变。**

| 位置 | 普通字号 1.0× 下是否变化 | 变化内容 | 首次落地 |
|---|---|---|---|
| 阅读正文 / 编辑正文 / 段落排版 / 输入与选区 | **不变** | 字号、行高、段距、字重、660dp 内容列、编辑-阅读 parity 全部保持 | — |
| 首页日历 / 月流 / 年历 / morph 几何与物理 | **不变** | 600ms + iOS cubic、180 reduce、阈值、图层交班、手势、日历字号/几何都保持 | — |
| 卡片外壳 / 其余颜色 / 动态取色 / 暗色 / 间距 / 圆角 / 导航 / 弹层 | **不变** | dynamic 与 fallback 的其它角色、卡片 16dp、无阴影、Spacing、JustDiaryShapes、M3 默认控件与动效全部保持 | — |
| fallback 的 `secondaryContainer` / `onSecondaryContainer`（关闭动态色时的选中 chip、IconBadge、格式栏 active 等） | **变（颜色）** | 从 M3 基线紫 → 品牌蓝 tonal：light 用 `PrimaryContainer` / `OnPrimaryContainer`（#DBEAFE / #001A41），dark 用对应 dark 角色（#00458F / #D6E3FF）；dynamic 开启时不受影响（仍跟壁纸） | C2 |
| PageHeader 标题（Settings / Search / Footprint） | **变（字重）** | `headlineMedium` regular → `headlineMediumEmphasized` medium；28/36 与行高不变；视觉上标题更「实」一点 | C2 |
| Footprint 主连续记录数字 | **变（字重）** | `displaySmall` regular → `displaySmallEmphasized` medium；36/44 不变 | C5 已完成 |
| Search 被选中的筛选 chip | **变（仅选中态）** | 选中形状 8dp → full（pill）；未选中仍 8dp；颜色/勾选不变；只在选中时可见 | C3 已完成 |
| Home/阅读页「写日记」主 CTA 按下时 | **变（仅按压态）** | 静息 pill 不变；按下 morph 到 8dp；`DefaultEffects` 无回弹 | C4 已完成（Home）/ C6 已完成（DiaryRead） |
| 1.0× Footprint 五列长数字 | **修 bug，不是改版** | 仅长数值（如 `86,420`）完整显示；列数/行高/默认布局不变 | C5 已完成 |

- **确认记录**：2026-12-27 用户接受两处 Emphasized 白名单与 fallback 的 secondary 修补（§7）。若之后想撤回字重，回退 PageHeader/Footprint 对应的少量改动即可；fallback 修补同样可单独回退。Chip/Button shape morph 都是交互态、静息不变；C3 已完成 Search，C4 已完成 Home（阅读页 C6）。
- 任何未在上表列出的普通字号视觉差异，都视为回归，必须解释或回退（包括未计划截图 diff）。

---

## 5. 页面迁移顺序与范围

### 5.1 为什么是这个顺序

**主序（用户建议，保留）：Settings → Search → Home → Diary/Editor；Footprint 插在 Home 之后、Diary/Editor 之前作为低风险数据页。Diary/Editor 仍是最后，也是最高风险的一步。**

| 顺序 | 页 / C 项 | 为什么排这里 | 风险与回滚面 |
|---|---|---|---|
| 1 | **Settings**（C2） | 没有 Canvas、没有手势/morph、没有编辑 IME；覆盖卡片、行、Switch、Radio 对话框、OutlinedTextField、TimePicker、BusyOverlay；B4 已把 Settings 等值迁到 token；且**目前一张 Settings preview 都没有**——先补基线、先验证主题入口与 Emphasized 白名单，任何问题都最小。 | 低：静态布局 + 设置写入/备份流程测试；一个 commit 可 revert。 |
| 2 | **Search**（C3） | 第一个真正的「选择」界面：`FilterChip`（时间范围）、DateRangeSheet 快选、条件 InputPill、结果卡、空/载/错状态、宽屏分栏；适合试 Chip shape morph，也是首次验证选择状态在 dark/HC/2.0 下的表现。没有 Canvas 动画。 | 中低：状态机/查询/Debounce 不动；只改 chip 形状与新增截图；回退即恢复 8dp 单形状。 |
| 3 | **Home**（C4） | 视觉面积最大、自绘 Canvas + 600ms morph + 物理 + 分栏，任何细微几何变化都最贵；因此先把设计基线在 Settings/Search 验证完，再进入首页。C4 的主要工作是**性能修正**（`weekProgress.value` 组合期读取）与 CTA 按压形态试点；日历视觉不做改版。 | 中高：交班/阈值/帧率/morph 几何；必须先测再改，任何回退都整屏 revert；600ms morph 不动。 |
| 4 | **Footprint**（C5） | 数据页，无 morph；可以承接 B6 留下的 1.0× 五列裁切、补正常 light/dark 预览，并把 Emphasized 主数字与跨屏收口一并结掉。它风险低于 Home，排在 Home 之后能让 Home 的测量更早开始；同时不抢 Diary/Editor 的最后位置。 | 中低：拖拽/改尺寸、布局持久化、统计聚合不动；只改主数字字重 + 长数字 fit + 预览。 |
| 5 | **Diary / Editor**（C6） | 产品的核心体验：阅读、编辑、平台 EditText 桥、Span/Canvas 排版、IME、草稿、图片预览、地点捕获、分享。这里**默认零视觉变化**；只在 C4 的 CTA 试点通过后复用同一按压 helper（阅读页写日记按钮）；编辑器不做任何形状/动效改动。前面四步都通过后再做，最安全。 | 最高：以「不改」为验收；全量 diary 测试、`EditReadPixelParityTest`、E1 重测、2.0/HC/宽屏截图；任何异常回退 C6 改动。 |

**共享改动规则**：`PageHeader` 的 Emphasized 是共享的，随 C2 一起改，并一起审 Search / Footprint / Smoke 中受影响的 preview（不让同一个字重变化跨多个 C 项重复出现）。Chip/Button 的 shape helper 随首个使用页面落地（C3/C4），C6 只复用，不另造样式。**不借迁移做 D1 / D3–D8 的大规模组件合并**（§5.5）。

### 5.2 C 阶段子项（C1–C7，与 ROADMAP 同步；C8 3.0.0 已发布）

| 子项 | 名称 | 内容 / 出口 | 状态 |
|---|---|---|---|
| **C1** | 3.0 设计方向与页面迁移计划 | 本文件；产品原则、方向、采用矩阵、设计决策、顺序/范围、验证与回滚；ROADMAP 拆出 C1–C7。只改文档，无代码/资源/依赖/测试/reference 改动。出口：用户确认。 | **已确认（2026-12-27）** |
| **C2** | 主题入口 + Settings 试点 | `JustDiaryTheme` 显式四参 `MaterialExpressiveTheme`（standard motion）；fallback 的 `secondaryContainer` / `onSecondaryContainer` 用品牌蓝 tonal 修正；PageHeader 标题 Emphasized（并修正 `Typography` emphasized 基线构造）；补 Settings light/dark/2.0/HC 预览；验证主题 wiring、dynamic/dark 不丢、Settings 全流程与视觉无意外 diff。**结果：100 suites / 803 tests、31/31 screenshot、29 warning；16 张截图差异（12 旧 + 4 新）全部为预期。** | **已完成（2026-12-27）** |
| **C3** | Search 迁移 | Search 时间范围 `FilterChip` shape morph（未选中/按下 8dp，选中 full；reduce 三态同 small，`colors` / `horizontalArrangement` 显式回传原值）；`DateRangeSheet` 快选 chip 共用 helper（实际是 `selected=false` 的动作 chip，无选中态/无视觉变化）；新增 `search_screen_font_scale_2` / `search_screen_empty` / `search_screen_reduce_motion`；`MotionScheme.expressive()` 局部评估后回退。**结果：101 suites / 807 tests、34/34 screenshot、29 warning；6 张 diff（4 旧 Search + 2 新变体）全部是选中 chip 四角轮廓，reduce 预览逐字节不变。** | **已完成（2026-12-27；`11d24ff`）** |
| **C4** | Home 迁移（含 `weekProgress.value` 修复） | 三处组合期读取改 `derivedStateOf`；临时重组计数 + `morph-log` 5 轮前后对照；补 Home 月态 light/dark/2.0/HC/宽屏/reduce 预览；Home 主 CTA 按压 shape morph 试点；600ms + iOS morph 与几何不变。**结果：重组 43→4/循环（−90.70%）；四方向 fps 均 ≥ B6−10%，最长帧/合计墙钟无实质劣化；slow-morph 端点/0.5 顶栏通过；旧 34 张像素一致，新增 6 张 → 40；102 suites / 811 tests、29 warning。** | **已完成（2026-12-27；`bf6a651` / `1e4e425`）** |
| **C5** | Footprint 迁移与跨屏收口 | PageHeader 已随 C2；Footprint 主数字 Emphasized；修 1.0× Overview 五列长数字裁切；补 Footprint light/dark 预览；B6/D1–D8 延后项给出最终去留；跨屏收口（只做低成本一致性，不合并外壳）。**结果：86,420 从 lineRight 64dp/59dp（可见 86,42(）→ 19.5sp 时 160≤163px 完整；主 6 转 Medium；旧 40 张仅 2 张 Footprint 变化（仅主 6），新增 2 → 42/42；103 suites / 813 tests；29 warning。** | **已完成（2026-12-27；`cdd75a9`）** |
| **C6** | Diary / Editor 迁移（最后） | 阅读页「写日记」按压 morph（复用 C4 helper）；补 Editor（light/dark/2.0/HC/宽屏）与 DiaryRead 宽屏/HC 预览；编辑器、正文排版、格式栏、IME、草稿、图片预览、分享、地点**不改**；E1 与全量 diary 测试回归。**结果：旧 42 张不变，新增 7 张 → 49/49；103 suites / 814 tests；E1 fromSpannable 1/键（9/9），W1 中位 388.3ms（B6 468.2 / 门槛 515.0）；29 warning。** | **已完成（2026-12-27；`c67ae92`）** |
| **C6.5** | Settings 文案精简与高级内容收起 | 默认列表去重副标题/缩短更新与导出导入文案；更新源诊断与“更新镜像凭证”收进默认收起的 Advanced；保留覆盖导入、口令不保存/错误无法恢复等安全提示；中英同步。**结果：旧 42→42（4 张 Settings + 口令对话框更新）；新增 2 张展开基线 → 51；104 suites / 817 tests；29 warning。** | **已完成（2026-12-27；`d402760`）** |
| **C6.6** | 首页 / 阅读态 QuickWriteFab + one-shot 直接写 | 共享 `QuickWriteFab`（ExtendedFAB 风格、编辑图标+现有短标签、主题色/形状/2dp 阴影、≥48dp、装饰图标无语义重复）；首页仅月/周/分栏+今天+非 morph 显示；阅读态仅可写+非多选/搜索/键盘显示；点击首页走新 one-shot `startInWrite` 直接编辑，阅读 FAB 走既有 `enterWrite`；旧 onOpenDay 仍进阅读。**结果：旧 51 → 52（11 旧图 + 1 新 week 图）；108 suites / 832 tests；29 warning。** | **已完成（2026-12-27）** |
| **C7** | 全量验证与 3.0 收尾 | **52 张**截图全量 validate；**108 suites / 832 tests** 全绿；B6 性能协议复测（E1/B1/D2/morph/滚动）与 C4 重组结论；a11y 语义/触控回归；`verify_docs`；最终报告与 ROADMAP/STATE 收口。**结果：108/832、52/52、29 warning；E1 中位 394.1ms（1/键）；B1 全 SKIP 中位 46ms；D2 冷启动 1228ms；morph 四方向中位 32.6/34.3/33.6/32.8；reboot 后滚动 56 帧 / 41.07% / p95 65ms；C4 重组保持 4 次/循环；滚动 pre-reboot 边缘值与旧版对照已记录。** | **已完成（2026-12-27）** |

> **C8（3.0 发布）已完成（2026-12-27）**：3.0.0 / 25 已发布到 OSS 镜像与 GitHub，tag `v3.0.0` → `772895b`；Manual pass 仍 pending。见 §17 与 [release-verification.txt](../docs/ui-audit/3.0.0/release-verification.txt)。

### 5.3 逐屏：要改什么、不改什么、验收标准

#### Settings（C2 试点，已完成 2026-12-27）

- **要改（已落地）**
  - 主题入口切到显式四参 `MaterialExpressiveTheme`（`colorScheme` / `shapes` / `typography` / `motionScheme = standard`）；不改 `colorScheme` 计算；显式入口后与旧 `MaterialTheme` 等价。
  - fallback 的 `secondaryContainer` / `onSecondaryContainer` 改建品牌蓝 tonal（light 用 `PrimaryContainer`/`OnPrimaryContainer`、dark 用对应 dark 对；不改 dynamic）。Settings 的 `IconBadge` 圆底随 fallback 从紫变蓝。
  - `PageHeader` 标题用 `headlineMediumEmphasized`（共享，Settings / Search / Footprint 同时受影响）；同时修正 `justDiaryTypography` 的 `Typography` 基线构造，使 emphasized 真正拿到 medium 字重（见 §4.3）。
  - 新增 Settings preview：light、dark、fontScale 2.0、high contrast（360×1520 / 2.0× 360×3000）；作为第一次 Settings 视觉基线。`SettingsBody` 通过新增 `SettingsBodyActions` 回调化以支持 preview；生产仍逐项委托 ViewModel，行为不变。
  - 新增/扩展主题 wiring 断言：`ThemeTokenWiringTest` +3、`FallbackColorSchemeTest` 4、`PageHeaderTest` +1、`DynamicTypeMetricsTest` +1；覆盖 standard motion、dynamic/fallback/dark、`shapes`/`typography`、emphasized 字重与对比度。
- **不改**
  - 7 张卡片的顺序/分组/文案；`SettingsCard` / `RowDivider` / `MenuRow` / `ValueRow` / `SwitchRow` 的结构与行为；整行 `toggleable`、`Switch(onCheckedChange = null)` 语义、48dp、1.5× 堆叠；对话框、TimePicker、OutlinedTextField、密码字段、导入模式/口令流程、权限入口、存储统计、更新与镜像凭证；单列网格；`Spacing` / 圆角 / 字体大小。未改 Settings 行布局（原样保留 2.0× 既有 `maxLines=2` 省略与 1.0× 英文折词，见报告 §1.4）。
  - 不引入 ButtonGroup / SegmentedListItem / ToggleButton / 新的图标按钮；不把 Switch 换成 ToggleButton。
- **验收（实际）**
  - Settings 4 张新预览（light/dark/2.0/HC）均以真实 `SettingsBody` 渲染；before → after 仅出现标题字重与 IconBadge/相关 secondary 颜色变化；标题/内容无新增裁切、无重叠；2.0× 内容底约 2786.5dp 在 3000dp 视口内。
  - 旧 27 张实际变化 **12 张**（PageHeader：Search 4、Footprint 2、Smoke 2；fallback：Search 的选中 chip、DiaryFormatBar 2、UpgradeChips、UpgradeNavigationBar；其中 Search 4 同时含两类）；其余 **15 张逐字节不变**。`DesignSystemSmoke*` 的 diff 仅在标题，未触及 else。无未解释 diff（详见 §9 / 报告 §4）。
  - `SettingsImportRobolectricTest`、`SettingsRowsA11yTest`、`SettingsEffectsTest`、`ThemeModeTest`、`ThemeTokenWiringTest`、`PageHeaderTest`、`DynamicTypeMetricsTest` 等全绿；**100 suites / 803 tests / 0 fail**；31/31 screenshot；29 条既有 warning 不增。
  - 主题 wiring 证明 dynamic/fallback/dark 未丢；无页面行为/语义改动。

#### Search（C3，已完成 2026-12-27）

- **要改**
  - 时间范围 `FilterChip` 与 `DateRangeSheet` 快选 chip 的 shape morph 试点：首选 `ChipShapes(shape = small(8), selectedShape = full, pressedShape = small(8))`；`reduceMotion` 时三态同 `small`。未选中 shape 与现状一致。改用 shapes 重载时必须**显式回传** `colors = FilterChipDefaults.filterChipColors()` 与 `horizontalArrangement = FilterChipDefaults.horizontalArrangement()`（shapes 重载的默认是 tonal colors / compact 排列；不回传会让未选中变色、图标间距改变）。
  - 评估（非默认）是否需要在 Search 筛选行局部使用 `MotionScheme.expressive()` 的（若试用；默认 standard）。
  - 新增 preview：`search_screen_font_scale_2`、`search_screen_empty`（无结果/最近搜索状态）、`search_screen_reduce_motion`（选中态）；现有 light/dark/wide/HC 按预期 diff 重审。
  - 补 1–2 条测试：reduce 下 shape 集合相等；选中态仍 `selected` 且勾选图标/颜色存在；点击行为不变。
- **不改**
  - 提交才查询、150ms 防抖、上一查询取消/旧结果丢弃、AND 组合、时间范围逻辑、按日聚合、分页、摘要高亮、`InputPill` 移除、清空全部、`PageHeader` 的 CountBadge、340dp 左栏与分栏条件、搜索框的键盘行为、空/载/错状态顺序。不换 ToggleButton、不用 wavy progress/LoadingIndicator、不重排结果卡。
- **验收**
  - 选中 chip 形状 morph 只发生在选中/按下；未选中 shape 与之前一致；reduce 下无 morph（静态选中仍可辨）；dark/HC/2.0 下选中可辨、无裁切；`SearchScreenTest`、`DateRangeFieldA11yTest`、`ComponentsA11yTest` 等全绿。
  - C3 开始时 Search 的 4 张基线已是 C2 更新后的状态（PageHeader 字重 + fallback 选中 chip 颜色）；C3 自己的预期 diff 只来自 chip 形状 morph / 新增状态，结果卡、输入框、摘要、空态、分栏零 diff；`search_screen_empty` 与 2.0 新基线经审查。C2 **没有**开始 chip morph 或局部 `MotionScheme.expressive()`。
  - 搜索流程/查询次数/竞态行为不变（无逻辑改动）；无新 warning。
- **C3 结果（已完成）**
  - 新增 [FilterChipShapes.kt](../app/src/main/java/com/cov/justdiary/ui/components/FilterChipShapes.kt)：`filterChipShapesFor(shapes, reduceMotion)` 统一规则（正常 small/full/small；reduce 三态 small）+ `rememberFilterChipShapes()` 经 `rememberReduceMotion()` 门控；`SearchScreen.timeFilter` 接入，`DateRangeSheet` 三个 `selected=false` 快选 chip 也共用同一 helper 与显式 colors / horizontalArrangement（因无选中态，三态皆 small，实际未产生视觉 diff；未改选择语义）。
  - 新增 [FilterChipShapesTest.kt](../app/src/test/java/com/cov/justdiary/ui/components/FilterChipShapesTest.kt)（3）与 `SearchScreenTest` +1（`assertIsSelected` / `assertIsNotSelected` / 点击 `ThisWeek` 回调）；`SearchScreenTest`、`DateRangeFieldA11yTest` 等全部通过。
  - 新增 3 张 Search 预览：`search_screen_font_scale_2`（360×720，2.0×，选中 `ThisWeek`）、`search_screen_empty`（360×720，`quiet` 无结果 + 选中 `ThisMonth`）、`search_screen_reduce_motion`（360×720，同一 populated 状态，`LocalReduceMotion=true`）。`PreviewFrame` 新增 test-only `reduceMotion` 注入。
  - **实际 diff：6 张**（Search light/dark/HC/wide 4 张旧图 + 新 2.0 / empty 2 张；bbox 全在选中 chip；四角轮廓变化，中心 60% 区 0 diff，图标/文字/颜色不变）；`search_screen_reduce_motion` 与 before 逐字节相同（仍 8dp）；`DateRangeSheet` 2 张、`m3_upgrade_chips` 与其它所有预览逐字节不变；无未解释 diff、无新裁切/重叠。
  - `MotionScheme.expressive()` 局部试用（仅 `timeFilter` chip 行）后回退：静态无差异；FastSpatial 数值更弹且更慢（overshoot 0.15%→9.48%、2% 稳定 0.13s→0.21s），无明确收益；默认仍 standard。**最终：101 suites / 807 tests、34/34 screenshot、29 warning。**
  - 详见 [c3-search-diff-report.md](c3-search-diff-report.md) 与 [c3-search-diff/](c3-search-diff/)。

#### Home（C4，已完成 2026-12-27）

- **要改**
  - **`weekProgress.value` 三处组合期读取 → `derivedStateOf`**（详见 §5.4）；修复必须先用同一 AVD/数据/协议测基线，再测修复后。
  - Home「写日记 / 继续写日记」主 CTA 按压用 `ButtonDefaults.shapes()` 做 shape morph 试点（静息 pill 不变；`reduce` 同 shape；`DefaultEffects` 无回弹）；若 C4 测试通过，C6 阅读页同类按钮复用 helper。
  - 新增 Home preview：月态 light/dark、2.0、高对比、宽屏（840×420 分栏）、reduce（静态）；若整屏 week/year 预览成本高，可用既有 `WeekLayer`/`YearLayer`/`HomeDayPanel` 区块补充，不为了预览改业务状态机。
  - （非目标）不为 Home 改任何字重/颜色/圆角/几何。
- **不改**
  - 600ms + iOS cubic 的 morph、180ms reduce、-slow-morph 3000ms；`monthKey`/`selectedKey`/mode 状态机、阈值 0.0 / 0.5 / 1.0 与严格互补的图层交班、顶栏 `topBarMode` 的 0.5 切换；MonthFlow 物理（1.14 / 130）、滑动手势、翻年/翻周 settle、滚动条、日历文本/几何/语义、HomeDayPanel 内容与图片布局、`HomeTopBar`；`DynamicTypeMetrics` / `calendarSp`。
  - 不引入 MaterialShapes / FloatingToolbar / 新 morph 规格；不把首页 morph 映射到 `MotionScheme`。
- **验收**
  - 重组：同条件 5 个完整「月→周→月」循环，HomeScreen 作用域重组次数相对基线下降低 **≥ 75%**，且不随 morph 帧数线性增长；设计目标每循环 ≤ 8 次（基线先测，见 §5.4）。
  - morph：`morph-log` 四方向中位 fps 不低于 B6 中位 −10%（≈32.1 / 32.6 / 31.4 / 30.6）；最长帧与总墙钟不劣化；交班端点无空帧/重叠，顶栏 0.5 切换无闪烁（slow-morph + 录屏核对）。
  - 静态视觉：现有 27 张中 Home 相关参考不变（PageHeader 不涉及 Home）；新增 Home 预览无溢出/裁切；`HomeCalendarNavigationTest`、`HomeMotionTest`、`MonthA11yTest`、`HomeDayPanelTest`、`MonthFlowLayoutTest`、`CalendarLayoutTest` 等全绿；新 derived 边界测试覆盖 0 / 0.499 / 0.5 / 0.999 / 1 与 mode 组合。
  - 主 CTA：按下 morph 在普通/高对比/2.0 下不裁切，reduce 不变形；点击行为与现有测试不变。

- **C4 结果（已完成）**
  - `derivedStateOf`：`showMonthFlow` / `showWeekLayer` / `topBarMode` 三个派生值取代组合期 `.value` 读取；纯函数/阈值未改。边界矩阵 40 组（0/0.499/0.5/0.999/1 × MONTH/WEEK × 两个 morph 标志）覆盖交班、0.5 顶栏与真实层互斥。
  - **实测**（Pixel 10 Pro AVD/API37/60Hz/SwiftShader，debug 2.0.10/24，D2 3,088/3,642，动画 1.0，host load 记录）：baseline 每 `月→周→月` 循环重组合计 **43,42,44,43,43**（中位 43；月→周 22/21/22/21/22、周→月 21/21/22/22/21）→ after **4,4,4,4,4**（每方向 2，年方向 0）；**−90.70%**，每循环 ≤8，不随帧数增长。测量计数器仅在临时代码，提交前已删除；承载读取的是 `BoxWithConstraints` content scope（外层 HomeScreen 函数体 before/after 均 0，已记录）。
  - **fps**（B6 中位→after 中位）：月→周 35.7→33.9（门槛 32.13）、周→月 36.2→35.0（32.58）、月→年 34.9→35.0（31.41）、年→月 34.0→33.8（30.60），全部 ≥ −10% 门槛；最长帧中位 `49/66/49/66` ≤ 基线/B6；墙钟合计中位 658.5→650.5ms（−8ms；3/4 改善，周→月 +8ms=+1.2%）。补充噪声运行记录在证据 JSON。
  - **slow-morph 录屏**（`--ez slow-morph true`，screenrecord 720×1280 回退）：enter 83 帧/3037ms、exit 82 帧/3003ms；顶栏唯一一次切换在历时 **50.8% / 49.9%**；170 帧无空白（最小 ink 60,588），enter 末帧→exit 首帧 MAE 0.0006，端点无重叠/空帧；接触表见 evidence 目录。
  - **CTA**：[PrimaryCtaButtonShapes.kt](../app/src/main/java/com/cov/justdiary/ui/components/PrimaryCtaButtonShapes.kt)（静息 `CircleShape`，按下 `shapes.small`，reduce 同 `CircleShape`；`DefaultEffects` 默认不 bounce）；仅 Home `DayPanel` 的「继续写日记 / 写日记」两个 CTA，显式回传 `contentPadding=ButtonDefaults.ContentPadding`；未改阅读页。
  - **预览**：新增 `home_month_light`、`home_month_dark`、`home_month_font_scale_2`、`home_month_high_contrast`、`home_split_wide`（840×420）、`home_month_reduce_motion` 共 6 张（真实 `HomeScreen` + 静态假状态；reduce 与 light 逐字节相同）。旧 34 张逐字节不变 → 总 **40/40 screenshot**。**既有问题**：`home_month_font_scale_2` 顶部有既有 2.0× 裁切（live 模拟器 font_scale=2.0 复现），本轮未修，记录于 C4 报告 §7。
  - 证据：[c4-home-recomposition-evidence.json](c4-home-recomposition-evidence.json)、[c4-home-report.md](c4-home-report.md)、[c4-home-slow-morph/](c4-home-slow-morph/)、[c4-home-diff/](c4-home-diff/)。

#### Footprint（C5，已完成 2026-12-27）

- **要改**
  - 主连续记录数字（`StreakStat` primary）使用 `displaySmallEmphasized`；PageHeader 已随 C2 变字重。
  - 修 1.0× Overview 五列长数字裁切（`86,420`）：C5 先复现与量化，再做最小 fit（优先只动长数字字号/字宽策略）；不改列数/整体布局/卡高；2.0× 的 380/540 两列路径与高对比路径保持。
  - 新增 `footprint_light`、`footprint_dark`（含 `86,420`）；现有 2.0/HC 保持；视情况补 `footprint_wide`（非必须）。
- **不改**
  - 布局默认值/卡片顺序/尺寸/拖拽与改尺寸、隐藏卡/恢复默认、布局持久化、统计聚合/时区边界、图表几何与配色、圆角/卡高（除长数字 fit 外）、既有大字号路径、读屏摘要/自定义动作。不做 D1 的 `FootprintCardSlot` 合一。
- **验收**
  - `footprint_light` / `footprint_dark` 中 `86,420` 完整可见且不与他人重叠；其他数值、标签、卡高无意外变化；2.0× 与高对比原有基线保持或仅出现已审的字重 diff。
  - `FootprintScreenTest` + 既有大字号/高对比测试全绿；无新 warning；布局存储/拖拽行为不变。

- **C5 结果（已完成）**
  - **主数字字重**：[FootprintCards.kt](../app/src/main/java/com/cov/justdiary/ui/footprint/FootprintCards.kt) `StreakStat` 的 `primary=true` 从 `displaySmall`（regular 400）改为 `displaySmallEmphasized`（Medium 500，36/44）；`primary=false` 的 longest streak 仍 `headlineSmall`，标签/颜色/字号/行高不变。
  - **1.0× 长数字 fit**：新增 `fitFootprintStatValueStyle(text, baseStyle, maxWidthPx, measurer)`；`StatCell` 用 `BoxWithConstraints` 取真实 cell 宽，先以 `TextMeasurer` 量 `titleLarge`（22/28），溢出才仅对该数字按 0.5sp 步进缩小（下限 12sp 兜底），**lineHeight 仍 28sp**，五列等宽 weight 不改。短数字原样返回 baseStyle；不改列数、卡高、布局、图表几何、2.0× 两列、高对比路径。实测：改前 `86,420` 需 64dp、cell 59dp（溢出 5dp/8.5%，显示 `86,42(`）；改后 screenshot 环境 19.5sp / 160≤163px 完整，mdpi NATIVE 20.5sp / lineRight 59≤59，短数字仍 22sp/28sp。证据 [overflow-measurement.json](c5-footprint-diff/overflow-measurement.json)。
  - **新增 2 张预览**：`footprint_light`、`footprint_dark`（360×800，真实 `FootprintScreen` + 静态 `previewFootprintStats`，含 `totalChars=86420`）。旧 40 张中仅 `footprint_font_scale_2`（0.01%，仅主 6）、`footprint_high_contrast`（0.03%，仅主 6）变化；其余 38 张逐字节不变 → **42/42 screenshot**（6 类）。`footprint_light`/`dark` 的变化 = `86,420` fit（4,026/4,029px）＋主 6 字重；无裁切/重叠。详见 [c5-footprint-diff-report.md](c5-footprint-diff-report.md)。
  - **测试**：新增 [FootprintTypographyFitTest.kt](../app/src/test/java/com/cov/justdiary/ui/footprint/FootprintTypographyFitTest.kt) 2 tests（NATIVE 图形下 360dp：长数字不溢出、短数字保持 titleLarge、五个 value 互不重叠；主 6 Medium、secondary 不变）。全量 **103 suites / 813 tests**（+1 suite / +2 tests）、29 warning、validate 42/42。
  - **范围收口**：D1/D3–D8 仍不合并；CalendarDayGrid 大字号等 B6 延后项继续延后；本轮只做 Footprint 主数字 Emphasized + 长数字 fit + light/dark 预览，无其它改版。

#### Diary / Editor（C6，已完成 2026-12-27）

- **要改（尽量少）**
  - 阅读页「写日记」按钮在 C4 试点通过后复用同一个 `ButtonShapes` helper（静息不变；reduce 同 shape）。若不通过或影响布局，保持零改动。
  - 新增 preview：Editor light/dark/fontScale 2.0/high contrast/wide；DiaryRead high contrast、wide（现有 light/dark/2.0 保留）；必要时加阅读选中态/搜索栏/空日，但以不改行为为限。
  - 仅补必要的测试断言；不改业务逻辑。
- **不改**
  - 阅读正文、段落排版、编辑正文、行高/段距、660dp 内容列、`EditorTypography`、`DynamicTypeMetrics`、`DiaryFormatBar`（9 个控件/48dp/386dp 预算）、`DiaryTopBar`、编辑器的 AndroidView/EditText 桥、Span/Canvas、输入/选区/越界回弹、IME 与键盘、草稿/跨日/返回、多选/删除、页内搜索、图片预览、分享、地点捕获、底部格式栏/AnchoredMenu。
  - **不引入 FloatingToolbar**、不换 ToggleButton、不改编辑区卡片的形状/阴影/颜色、不换字体、不加任何新动效。
- **验收**
  - 既有 diary 测试全绿：`DiaryReadScreenTest`、`DiaryFormatBarTest`、`DiarySearchBarKeyboardTest`、`DiaryDraftLifecycleTest`、`ShareSheetTest`、`EditReadPixelParityTest` 等；`EditReadPixelParityTest` 的 ≤8% parity 阈值不变（diff 不应因此上升）。
  - 新增 Editor 预览（light/dark/2.0/HC/wide）与 DiaryRead HC/wide 无裁切、无重叠；文本与格式栏几何与当前一致；现有 4 张 DiaryRead/FormatBar 参考保持不变（除非 C6 CTA 试点影响静态图；按下态不进静态基线）。
  - E1：`fromSpannable` 仍 1 次/键；W1 中位不劣于 B6 的 468.2ms + 10%（按同 session 对照判定）；无新增 warning；a11y 语义/触控不回退。

- **C6 结果（已完成）**
  - **CTA**：[DiaryReadScreen.kt](../app/src/main/java/com/cov/justdiary/ui/diary/DiaryReadScreen.kt) 底端 `showWriteButton` 按钮复用 [PrimaryCtaButtonShapes](../app/src/main/java/com/cov/justdiary/ui/components/PrimaryCtaButtonShapes.kt)：静息 pill / 按下 8dp / reduce pill；显式 `contentPadding=ButtonDefaults.ContentPadding` 保尺寸；只此一个阅读页 CTA，编辑器内按钮未动。`DiaryReadScreenTest` +1（48dp tap target、可点击、onWrite 回调）；旧 42 张逐字节不变（CTA 不在旧静态首屏内；静息外观不变）。
  - **新增 7 张**：`editor_light` / `editor_dark` / `editor_font_scale_2` / `editor_high_contrast` / `editor_wide`（360×800 或 840×600，真实 `DiaryTopBar`(Edit)+`EditorScreen`+真实 EditText，静态 `previewReadBlocks`）、`diary_read_high_contrast` / `diary_read_wide`（真实 `DiaryReadScreen`）。`editor_dark` 的 AndroidView 默认文字色需宿主 DayNight 主题：仅 preview wrapper 提供 night 配置 + `Theme.JustDiary` Context；未改生产主题/Context/EditorTextArea。360dp 格式栏沿用既有 `horizontalScroll`（最右 U 需横滑），非本轮裁切。**旧 42 张全部逐字节不变 → 49/49 screenshot**（7 classes）。证据 [c6-diary-diff/](c6-diary-diff/)、[c6-diary-report.md](c6-diary-report.md)。
  - **E1**：同 AVD / D2 / 协议 9 轮；W1 `496.0/392.0/388.3/400.0/383.1/381.5/377.8/382.0/397.1` → 中位 **388.3ms**（B6 468.2，门槛 515.0）；**fromSpannable 9/9 轮 = 1 次/键**。证据 [c6-diary-e1-evidence.json](c6-diary-e1-evidence.json)。E1 后清掉草稿，DB 3,088 / 3,642。`DiaryReadScreenTest` / `DiaryFormatBarTest` / `DiarySearchBarKeyboardTest` / `DiaryDraftLifecycleTest` / `ShareSheetTest` / `EditReadPixelParityTest`（8% 阈值不变）全过。
  - **验证**：**103 suites / 814 tests / 0-0-0**（+1 test）、**49/49 screenshot**、**29 warning**、`verify_docs` PASS、`git diff --check` 0。
  - **范围**：未改 EditorTextArea/EditorTextState/格式栏/ParagraphOps/IME/键盘/草稿/跨日/返回/多选/删除/页内搜索/图片预览/分享/地点捕获；未引入 FloatingToolbar/ToggleButton/新字体/阴影/卡片形状/动效。**未开始 C7**。

### 5.4 Home 专项：`weekProgress.value` 组合期读取（修复 + 测量）

**现状（B6 已确认，未修）**

- `weekProgress` 是 `Animatable<Float>`（[HomeScreen.kt:162](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L162)）。三处在 `HomeScreen` 组合体里直接读 `weekProgress.value`：
  - [HomeScreen.kt:850](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L850) → `HomeCalendarNavigation.showMonthFlow(mode, yearMorphing, weekProgress.value)`
  - [HomeScreen.kt:885](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L885) → `HomeCalendarNavigation.showWeekLayer(mode, weekProgress.value)`
  - [HomeScreen.kt:1028](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L1028) → `HomeCalendarNavigation.topBarMode(mode, weekMorphing, weekProgress.value)`
- 这三个 `.value` 读取会让 `HomeScreen` 主作用域在周 morph 的每一动画帧失效并重组（~18–23 帧/方向）；它会重跑当日面板、图片、顶栏等子层。文件自身 `:183–187` 的注释与已有 `weekProgressReader`（[:597](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L597) → `HomeMorphLayers`）都说明这里有规避模式，只是三处尚未改。`showMonthFlow` / `showWeekLayer` / `topBarMode` 的纯逻辑在 [HomeCalendarNavigation.kt:59-78](../app/src/main/java/com/cov/justdiary/ui/home/HomeCalendarNavigation.kt#L59-L78)。

**修复方案（C4）**

1. 在 `HomeScreen` 作用域用 `remember { derivedStateOf { … } }` 构造三个派生值，调用现有纯函数，**不改阈值、不改函数语义**：
   - `showMonthFlow` ← `showMonthFlow(mode, yearMorphing, weekProgress.value)`
   - `showWeekLayer` ← `showWeekLayer(mode, weekProgress.value)`
   - `topBarMode` ← `topBarMode(mode, weekMorphing, weekProgress.value)`

     ```kotlin
     val showMonthFlow by remember {
         derivedStateOf { HomeCalendarNavigation.showMonthFlow(mode, yearMorphing, weekProgress.value) }
     }
     val showWeekLayer by remember {
         derivedStateOf { HomeCalendarNavigation.showWeekLayer(mode, weekProgress.value) }
     }
     val topBarMode by remember {
         derivedStateOf { HomeCalendarNavigation.topBarMode(mode, weekMorphing, weekProgress.value) }
     }
     ```

     组合期只读派生值；`derivedStateOf` 的结果只在布尔/枚举真正翻转时使读取作用域失效（预期每方向 0–2 次阈值翻转：0→1 交班、0.5 顶栏切换等），把「每帧重组」变成「只在边界重组」。不要用普通 `remember { weekProgress.value }`（它只是快照，不解决订阅）；不要给 `Animatable` 加 `remember`。
2. 保留三个纯函数与现有阈值（`<= 0f` / `>= 1f` / `>= 0.5f`）；补充端点/交班测试：`0f`、`0.499f`、`0.5f`、`0.999f`、`1f` × `MONTH/WEEK` × morph 标志组合，确认真实月流只在 `<= 0f` 出现、真实周层只在 `>= 1f` 出现，中间段由 morph 层负责，端点没有两层同现窗口（相关既有测试在 `HomeCalendarNavigationTest`）。
3. 任何其它 `weekProgress.value` 读取点保持不动（`weekProgressReader` 已经延迟到绘制/布局；协程/`snapTo` 中的读不是组合期读取）。若仍有遗漏，仅按测量定位，不批量改。

**测量方案（C4 开工即做，先量后改）**

- **条件**沿用 B6：`Pixel_10_Pro` AVD（API 37 / 1280×2856 / 480dpi / 60Hz / SwiftShader），debug 2.0.10/24，恢复 D2 快照（3,088 天 / 3,642 block），动画比例 1.0；`am start -W ... --ez morph-log true`；记录 host load、同一 session 的前后对照，避免宿主噪声。
- **重组计数**：在 `HomeScreen` 作用域放临时 `SideEffect { counter++ }`（或等价的 debug-only 计数钩子），在 morph 开始时清零、`morph 结束` 日志时写入当次/每完整循环的计数；只用于测量，**不随 C4 提交**。按 B6 的 5 个完整循环（月态点今天 → 周态；BACK → 月态）各录 5 次；同机先后测未修基线 N 与修复后 N′。证据放 `.refactor/c4-home-recomposition-evidence.json`（或同目录报告）并复述到 C4 报告。
- **目标**：N′ 相比 N 下降 **≥ 75%**；每完整循环 ≤ 8 次（基线先测；若基线本来 ≤ 8，则目标是不劣化）；N′ 不随 morph 帧数（~18–23 帧/方向）线性增长，即证明组合期不再订阅动画每帧。
- **同测的性能回归**（不达标即回滚）：`morph-log` 的帧数 / fps / 最长帧 / 触发→首帧 / 总墙钟；四方向中位 fps 不得低于 B6 中位 −10%；morph 期间不得新增掉帧；月历滚动可顺带复测（B6 中位 56 帧 / 39.66% jank / p95 61ms）。
- **交班回归**：用 `--ez slow-morph true`（3000ms，仅 debug）+ 录屏逐帧核对：真实月流、真实周层与 morph 层交班严格互补（任意时刻恰好一层在画，不允许真实层与 morph 层同现或缺帧空白；中间段由 morph 层负责）；`topBarMode` 过 0.5 的文案切换不闪烁；`-slow-morph` 不影响真实 600ms 规格。再跑 `HomeCalendarNavigationTest` / `HomeMotionTest` / `MonthA11yTest` / `HomeDayPanelTest` / `MonthFlowLayoutTest`。
- **回滚判据**：重组未降 ≥75%（或 ≤8 次目标未达）、fps 下降超过阈值、端点出现空帧/重叠或顶栏闪烁 → revert C4 的 Home 改动（可先单独回退 `derivedStateOf` 补丁，CTA 试点不带入）。

### 5.5 B 阶段延后项与 D 项在 3.0 的去留

| 延后项 | 3.0 处置 | 理由 |
|---|---|---|
| **D1** 卡片外壳统一（DiaryCard / FootprintCardSlot / DayBlockCard / LocationCard） | **不合并**；只保证 token/高对比边界一致 | 4 种壳的几何/拖拽/语义不同；合并会改布局与交互，不属于「平静表达」。 |
| **D3** 对话框外壳/结果提示合并 | **不合并** | 各站点按钮/动作顺序不同，统一外壳收益低、行为风险高。 |
| **D4** 空态合并（EmptyState vs DayEmptyState） | **不合并** | Home 空态有「仅今天可写」与图标圆；保持现有。 |
| **D5** 图标按钮语义模板 | **不做新模板** | B6 已修关键语义；3.0 不新增图标按钮；不为了模板改现有。 |
| **D6** 筛选 chip 行/条件 pill | 仅在 C3 Search 内沿用现有 `FilterChip`/`InputPill`，加 shape helper | 不抽共享大组件；不改变条件 pill 交互。 |
| **D7** Snackbar 宿主/提示通道 | **不合并** | 三处位置/语境有差异；不动。 |
| **D8** 星期/月份文案格式化 | **不做** | 属于 i18n/格式一致性，不是视觉方向；另立任务。 |
| D9 / D10 标题栏合并 / 主 CTA 合并 | **不合并**（保持 B1 结论） | 职责/视觉不同；只共享字重与按钮 shape helper。 |
| **1.0× Footprint Overview 五列长数字裁切** | **C5 修复**（唯一纳入的数据页 bug 修复） | 真实数据会被截成 `86,42(`；只影响长数字呈现，不动列数/布局。 |
| `CalendarDayGrid` 大字号日号/固定行高、44dp 日格 | **3.0 不承诺**，继续延后 | 会改 cellH/月流/morph 几何；需要单独的完整矩阵验证，不能靠局部常量硬改。 |
| `CalendarWeekdayHeader` 固定 26/30dp | **3.0 不改** | 2.0× 既有预览完整，继续记录。 |
| FormatButton 40×48 宽、单图卡 40dp min、AnchoredMenu 焦点约束、长按多选/图片缩放读屏动作、年历 Canvas 标题/生肖/星期栏独立语义、M3 Dialog/Snackbar 大字号/高对比逐项 | **3.0 不改**，保留在 B6 延后清单 | 都涉及编辑器/日历/无障碍深层行为；与视觉方向无直接关系，另立批次评估。 |
| Baseline Profile / Macrobenchmark | **不做**（仍无 benchmark 模块/baseline-prof） | 3.0 性能门槛沿用 B6 的 debug + SwiftShader 装置，不把它们当 release/真机指标。 |
| 真机验证（TalkBack / 对比度 / 系统大字号 / dynamic color / reduce motion） | **pending，按长期约定非阻塞、不写成已通过** | 用户真机反馈未到；自动流程不等真机。 |
| B2 screenshot CI 接入 | **仍暂缓** | 不在 C1 恢复；本地 validate/update 与 review 流程照旧。 |

> **3.0.1 更新（2026-12-27 用户指示）**：上表中 D1、D3–D8 与多项 B6 延后项（FormatButton 48dp、单图卡 48dp、月格 48dp、日历固定行高、年历语义、读屏动作、M3 Dialog / Snackbar 大字号与高对比）已在本轮补丁中完成，执行记录见 §19。上表保留为 3.0.0 发布时的决定；D9 / D10 仍不合并。

---

## 6. 验证计划

### 6.1 起点与每步硬门禁

- 起点（B 阶段最终验收，2026-12-27，HEAD `59e4859` 之后只改 docs）：**99 suites / 794 tests / 0 failures / 0 errors / 0 skipped；27/27 screenshot；29 条既有 warning；`verify_docs` PASS；`git diff --check` 0**（[b-stage-final-report.md](b-stage-final-report.md) §1）。
- **C1 本轮**只改文档，**不运行 screenshot update，不改 reference**；不重跑 Gradle 单测（未改代码）——起点数字沿用 B 阶段最终门禁，不称为本轮重测。
- **C2–C6 每一步**：
  1. `./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → 全部通过；新增测试计入；无新 warning（总计 ≤29，若新增须逐条解释）。
  2. `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` → 全部通过；差异逐张 before/after/diff 审查；reference 与设计改动同一个 commit；不相关 ref 必须 byte-identical。
  3. `python3 tools/verify_docs.py` PASS；`git diff --check` exit 0；`git status` 干净；提交只含本 C 项范围。
  4. 不新增依赖（material3 1.5.0 已 pin）、不改 DB/schema/备份/权限/导出格式；不改 CI。
- **C7**：全量上述门禁 + B6 性能协议 + 汇总报告。

### 6.2 截图基线：C6.6 后 52 张（C1 建议的 22 张新增之外再补 C6.6 week）

**C7 后现状（C6.6 后未变）**：**52 张 reference**（旧 27 + C2 Settings 4 + C3 Search 3 + C4 Home 6 + C5 Footprint 2 + C6 Diary 7 + C6.5 Settings 2 + C6.6 Week 1）在 `app/src/screenshotTestDefaultDebug/reference/`；9 个 preview 源文件、52 个 `@PreviewTest`。C6 补上 Editor light/dark/2.0/HC/wide 与 DiaryRead HC/wide；C6.5 补 Settings 高级展开；C6.6 补 Home 周视图。**C7 只 validate 52/52，未 update、无 diff、reference 未变**；C7 摘要分布（B2Expanded 21 / C2 4 / C3 3 / C4 6 / C65 2 / C66 1 / C6Diary 7 / Smoke 2 / M3Upgrade 6）与 manifest SHA 见 [c7-final-validation.md](c7-final-validation.md)。仍缺（非本阶段新增项）：Home 年整屏、Editor 更多交互态等。

**C1 建议的 22 张新增已全部补齐：C2 4 + C3 3 + C4 6 + C5 2 + C6 7 = 22**：

| 波次 | 新 preview（建议名） | 状态 / 目的 |
|---|---|---|
| C2（已完成） | `settings_light`、`settings_dark` | 首次 Settings 全页基线；实际 **360×1520**（内容底约 1412dp），真实 `SettingsBody` + 假状态 |
| C2（已完成） | `settings_font_scale_2` | 2.0× 全页；实际 **360×3000**（内容底约 2786.5dp；engine `heightDp` 上限 3000） |
| C2（已完成） | `settings_high_contrast` | 360×1520；高对比边界在 Settings 的覆盖 |
| C3（已完成） | `search_screen_font_scale_2` | 实际 360×720，fontScale 2.0，选中 `ThisWeek`（在首屏）；无裁切/重叠 |
| C3（已完成） | `search_screen_empty` | 360×720；`quiet` + `ThisMonth` 无结果 EmptyState（No matching entries + Clear all filters） |
| C3（已完成） | `search_screen_reduce_motion` | 360×720；`LocalReduceMotion=true`，选中 chip 仍 8dp（before→after 逐字节同） |
| C4（已完成） | `home_month_light`、`home_month_dark` | 360×800；真实 HomeScreen 月态（顶栏 + 连续月流；DayPanel 仅周态/分栏） |
| C4（已完成） | `home_month_font_scale_2` | 360×800，2.0×；既有顶部 2.0× 裁切已在 live 复现并记录（未修） |
| C4（已完成） | `home_month_high_contrast` | 360×800；高对比 Home（HC 边框/对比） |
| C4（已完成） | `home_split_wide` | 840×420；真实分栏（左连续月流 + 右 DayPanel 内容） |
| C4（已完成） | `home_month_reduce_motion` | 360×800；reduce 静态，与 light 逐字节相同 |
| C5（已完成） | `footprint_light`、`footprint_dark` | 360×800；1.0× 普通字号，真实 FootprintScreen + 假状态，含 `86,420`；验证 fit / 首次 dark |
| C6（已完成） | `editor_light`、`editor_dark` | 360×800；真实 DiaryTopBar(Edit)+EditorScreen+真实 EditText；dark 预览用 preview-only night Context |
| C6（已完成） | `editor_font_scale_2` | 360×800；2.0× 时间胶囊/顶栏/格式栏完整；长正文由 EditText 滚动（同 DiaryRead 2.0） |
| C6（已完成） | `editor_high_contrast` | 360×800；高对比编辑器（卡片/格式栏边界） |
| C6（已完成） | `editor_wide` | 840×600（设计允许 Editor 因 420 放不下而用 600）；660dp 正文列居中，9 键格式栏完整 |
| C6（已完成） | `diary_read_wide` | 840×420；真实 DiaryReadScreen，660dp 正文列居中 |
| C6（已完成） | `diary_read_high_contrast` | 360×800；阅读页高对比（补现有 light/dark/2.0） |

- **说明**：
  - 宽屏统一采用现有 `SearchScreenWide` 的 840×420 几何（`PreviewFrame` + `LocalAdaptiveLayout` 同步 pin）；Editor 若 420 高放不下，用 840×600 并在 C6 报告注明。
  - Home 的周/年整屏若因 `HomeScreen` 状态机/`LocalDate.now()`/异步阅读难以稳定预览，不强加业务钩子：用 `WeekLayer` / `YearLayer` / `HomeDayPanel` 的静态区块补充，morph 中间帧不进入 screenshot（由 `morph-log` + 录屏 + 逻辑测试负责）。
  - 高对比/大字号只补「本方案新覆盖的页」与「关键新状态」，不追求所有组合；dark+2.0、dark+HC 的组合如发现风险再补。
  - `PreviewFrame` 仅增加 `reduceMotion` 参数（在 `JustDiaryTheme` 内提供 `LocalReduceMotion`），不改生产代码。
  - 可选项（不计数）：`settings_wide`、`footprint_wide`、对话框 dark、Search loading/index-not-ready 等其他状态——按 C 实际发现补。
- **C2 实际 diff（已完成）**：旧 27 张中 **12 张变化**（PageHeader：Smoke 2、Footprint 2、Search 4；fallback：Search 4、DiaryFormatBar 2、UpgradeChips、UpgradeNavigationBar；Search 4 同时含两类）+ **4 张新 Settings 基线**（before→after）；其余 **15 张逐字节不变**。无未解释 diff。清单/百分比/bbox 与审查见 [c2-theme-settings-diff-report.md](c2-theme-settings-diff-report.md) §4；证据 [c2-theme-settings-diff/](c2-theme-settings-diff/)。**C2 没有** chip shape morph（C3）、没有主 CTA 按压 morph（C4）、没有 `MotionScheme.expressive()`。
- **C3 实际 diff（已完成）**：总参考 **34 张**；变化 **6 张**（旧 Search light/dark/HC/wide 4 张 + 新 `search_screen_font_scale_2` / `search_screen_empty` 2 张），全部是选中 chip 四角轮廓 `8dp → full`（0.04–0.08%）；`search_screen_reduce_motion` 与 before 逐字节相同；`DateRangeSheet` 2 张、`m3_upgrade_chips` 与其它 25 张旧图逐字节不变。无未解释 diff。详见 [c3-search-diff-report.md](c3-search-diff-report.md) §4 与 [c3-search-diff/](c3-search-diff/)。
- **C4 实际 diff（已完成）**：**旧 34 张全部逐字节不变**（含 `home_day_panel_*` CTA 静息态）；**新增 6 张 Home 基线** → 40 张。CTA 按压态不进 static，故无旧图差异。`home_month_reduce_motion` 与 `home_month_light` 相同。`home_month_font_scale_2` 既有 2.0× 裁切见 C4 报告 §7（live 复现，未修）。详见 [c4-home-report.md](c4-home-report.md) §7 与 [c4-home-diff/](c4-home-diff/)。
- **C5 实际 diff（已完成）**：before 42（C4 的 40 + 2 新 Footprint 旧外观基线）→ after 42；**4 张变化** = `footprint_light`（4,026 px / 0.18%）、`footprint_dark`（4,029 / 0.18%，两段：`86,420` + 主 `6`）、`footprint_font_scale_2`（679 / 0.01%，仅主 `6` 字重）、`footprint_high_contrast`（676 / 0.03%，仅主 `6` 字重）；**38 张逐字节不变**。无未解释 diff、无裁切/重叠。详见 [c5-footprint-diff-report.md](c5-footprint-diff-report.md)。
- **C6 实际 diff（已完成）**：**旧 42 张全部逐字节不变**（CTA 静息未变；按下态不进 static）；新增 7 张 → **49 张**。无未解释 diff、无新裁切/重叠；360dp 格式栏的既有横向滚动（最右 U）记录在 C6 报告。详见 [c6-diary-report.md](c6-diary-report.md) 与 [c6-diary-diff/](c6-diary-diff/)。
- **C6.5 实际 diff**：旧 49 → 51（4 张 Settings + 口令对话框 5 张更新；新增 settings_advanced 2 张；44 张不变）。详见 [c6-5-settings-copy-report.md](c6-5-settings-copy-report.md)。
- **C6.6 实际 diff**：旧 51 → 52（**11 张更新** = home_month light/dark/2.0/HC/reduce 5 + home_split_wide 1 + diary_read light/dark/2.0/HC/wide 5；**1 张新增** = home_week_light；**40 张旧图逐字节不变**）。均因 QuickWriteFab + 底部视口让位；无无关旧图变化。详见 [c6-6-quick-write-fab-report.md](c6-6-quick-write-fab-report.md)。
- **C7 实际**：未改运行时视觉，未运行 update；validate **52/52**（9 suites）；reference 与 `bb89c5e` 完全一致。
- **diff 流程**（沿用 B6）：保存 before/after/diff 与 SHA → 人工审查（裁切/重叠/对比/层级/图注）→ 记录报告与接受的 diff → 才运行 `:app:updateDebugScreenshotTestDefaultTestSuite` 并提交 reference；随后 validate（含 `--rerun-tasks`）确认稳定。C2 已按此执行（16 张逐类审查后 update；validate 31/31）；C3 先以旧外观生成 3 张新基线再叠加 feature（6 张 diff 审查，validate 34/34）；C4 在 derived+CTA 后先 validate 旧 34/34 逐字节不变，再加入 6 张 Home 新基线并 validate 40/40；C5 先以旧外观生成 2 张新 Footprint 基线（42），再审查 4 张预期 diff 并 validate 42/42；C6 验证旧 42 逐字节不变后加入 7 张新基线并 validate 49/49。**C1 未执行任何 update，也未改 reference。**

### 6.3 非截图的验证

- **单测基线**：C1 起点 99 suites / 794 tests；C2 后 100/803；C3 后 101/807；C4 后 102/811；C5 后 103/813；C6 后 103/814；C6.5 后 104 suites / 817 tests；C6.6 后 108 suites / 832 tests（+4 suites / +15 tests）；**C7 全量回归 108 suites / 832 tests / 0-0-0，warning 29 条与 C6.6 逐条相同**。C8 发布前如需改动，应重新跑全量门禁；本轮未改代码。
- **既有行为测试**：`SettingsImportRobolectricTest` / `SettingsRowsA11yTest` / `SettingsEffectsTest`、`SearchScreenTest`、`HomeCalendarNavigationTest` / `HomeMotionTest` / `MonthA11yTest` / `HomeDayPanelTest` / `MonthFlowLayoutTest`、`FootprintScreenTest`、`DiaryReadScreenTest` / `DiaryFormatBarTest` / `DiarySearchBarKeyboardTest` / `DiaryDraftLifecycleTest` / `ShareSheetTest` / `EditReadPixelParityTest` 全部保持通过。
- **无障碍**：现有 48dp/heading/paneTitle/onClickLabel/liveRegion/`clearAndSetSemantics` 等语义不回退；新控件（chip、CTA）保留 `selected`/`Role.Button`/可点击文本与点击标签；无新 icon 无描述。真机 TalkBack 仍 pending；高对比/大字号用预览与既有单测验证；不新增未验证的「已通过」断言。
- **文档**：`python3 tools/verify_docs.py` PASS（所有链接仓库相对、目标存在）；本节与 ROADMAP/STATE 同步；C2–C6 各写结果与证据（diff 报告/哈希/测量 JSON）。维护文档（README / app-current-state / docs/screens）除非行为或架构真的变化，否则不改；纯视觉变化可在 `docs/screens` 相关句子必要时补一句，但不在 C1。

### 6.4 性能门槛

**测量条件**（沿用 B6，不发明新装置）：`Pixel_10_Pro` AVD，API 37 / 1280×2856 / 480dpi / 60Hz / SwiftShader；`emulator -avd Pixel_10_Pro -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot-save`；debug 2.0.10/24（不因 C 改变 versionName）；恢复 D2 快照（3,088 天 / 3,642 block）；E1 文本 56,424 字符 / 251 行；B1 用同一 `JustDiary_test.jdiary`（44,087B / 88 天 / 143 block / 6 图）；动画比例 1.0；每项先 warmup；记录 host load 与时间；同 session 旧/新对照优先于历史绝对值。**这些是 debug/SwiftShader 装置，不是 release/真机承诺。**

| 指标 | B6 基线（2026-12-27） | C 阶段门槛 / 处置 |
|---|---|---|
| 单测 | 99 suites / 794 tests / 0 fail | 不减少；新增测试全过；C7 全量 `--rerun-tasks` 通过。 |
| 截图 | 27/27，29 warning | 约 49/49（以最终清单为准）；0 未解释 diff；warning 不增加。 |
| E1 单键 W1 | 9 轮中位 **468.2ms**（461.3–502.1）；`fromSpannable` 1/键；同机旧代码对照 458.8ms | `fromSpannable` 必须仍 1/键；W1 中位不高于 468.2ms × 1.10（≈515ms），或同 session 对照不劣于 +10%；不得新增整篇解码。E1 代码不改；C6/C7 复测。 |
| B1 全 SKIP 导入 | 3 轮 44 / 41 / 37ms，中位 **41ms** | 中位 ≤ 60ms，仍 `+0 天 / ~88 跳过 / 0 覆盖 / 0 片段 / 0 图`；不改 B1 逻辑。 |
| D2 冷启动 | 5 次 1150 / 1255 / 1078 / 1164 / 1041ms，中位 **1150ms** | 中位 ≤ 1300ms（+13% 以内）；同一 AVD/数据；D0 仍未复测。 |
| Home morph 四方向 fps | 中位 35.7 / 36.2 / 34.9 / 34.0 | 各方向不低于 B6 中位 −10%（≈32.1 / 32.6 / 31.4 / 30.6）；帧数/最长帧/总墙钟不劣化；20/20 次捕获。 |
| HomeScreen 作用域重组 | C4 先测基线 N（每完整月→周→月循环） | 修复后 N′ ≤ 0.25N，每循环 ≤ 8 次（基线先测）；不随 morph 帧数线性增长；详见 §5.4。 |
| 月历流滚动 | 56 帧 / janky 39.66% / p95 61ms | p95 ≤ 69ms（历史基线），janky 不高于 44.44%，帧数 ≥ 50；若只做 C4 顺带检查，不达即回退。 |
| 编译 warning | 29 条既有 | 不新增；如新增必须逐条解释并修复。 |

- **C4** 执行 Home 专项测量与 morph/滚动复测；**C7** 按 B6 协议完整复测一次（E1 9 轮、B1 3 轮、D2 5 次、morph 5 循环、滚动 5 次），并把同 session 对照/宿主 load/原始 JSON 写入 `.refactor/` 证据文件。
- 不是门槛：Baseline Profile / Macrobenchmark / release 性能 / Perfetto / 真机 GPU——均未做，3.0 不新增承诺；没有这些测量时，门禁结论只能表述为「debug + SwiftShader 下无回归」。

### 6.5 回滚方式与停止条件

- **回滚单元 = 一个 C 子项的 commit**：C2 / C3 / C4 / C5 / C6 各自独立，reference 与测试与代码同 commit；`git revert <hash>` 即可完整回到上一屏状态。C7 只做验证/文档，不引入运行时逻辑。
- **不改数据、依赖与持久化**：3.0 不涉及 schema、备份格式、数据库迁移、设置存储或导出结构；回滚无数据风险。**不新增运行时设计开关**（不做 feature flag）；如某个试点需要快速关闭，回退其对应 helper / 调用点的少量改动即可（例如 chip 回到 8dp 单形状、CTA 回到普通 Button、Emphasized 回普通角色）。
- **回滚触发条件（任一）**：
  1. 任一硬门禁失败（单测/截图未解释 diff/行为/语义回归/编译 warning 增加）；
  2. 内容阅读或编辑舒适性下降（字体/行高/段距/滚动/IME/草稿出现回归），或 `EditReadPixelParityTest` 超阈值；
  3. C4 重组未达目标，或 morph fps 低于门槛、出现端点空帧/重叠/顶栏闪烁；
  4. 2.0× / 高对比 / reduce motion / 宽屏下出现裁切、重叠或不可辨认；
  5. 用户不接受某项待确认取舍（例如 Emphasized、chip morph）→ 仅回退对应项，不阻塞其他项。
- 回滚后记录到 C 报告（失败项、证据、为何回退、是否重新评估），不静默删除失败记录。

---

## 7. C1 确认结果（2026-12-27）

用户于 2026-12-27 确认 C1 方案并授权 C2：

1. **Emphasized 白名单**：接受 PageHeader 标题（`headlineMediumEmphasized`）与 Footprint 主数字（`displaySmallEmphasized`），字号、行高不变。C2 先落 PageHeader；Footprint 在 C5。
2. **shape morph 试点**：接受 C3 Search `FilterChip` 选中态与 C4 主 CTA 按压 morph 的试点；Search 局部 `MotionScheme.expressive()` 作为 C3 的非默认评估（默认 standard）。C2 不开始这两项。
3. **主题入口**：接受显式四参 `MaterialExpressiveTheme`（`colorScheme`、`shapes`、`typography`、`motionScheme = standard`）替换当前 `MaterialTheme`；保留 dynamic/fallback/dark，禁止零参或省略 `colorScheme`。
4. **fallback 色板（推翻 C1 草案的「保持现状」推荐）**：接受 C2 修 `FallbackLightScheme` / `FallbackDarkScheme` 的 `secondaryContainer` / `onSecondaryContainer` —— 用现有品牌蓝 tonal 值（复用 `PrimaryContainer` / `OnPrimaryContainer` 及其 dark 对应）派生，不改 dynamic 配色、不新造色系、不引入 `expressiveLightColorScheme`，并加对比度测试。详见 §4.1。
5. **范围与顺序**：接受 Settings → Search → Home → Footprint → Diary/Editor；D1/D3–D8 不在 3.0 合并；C5 修 1.0× Footprint 裁切；CalendarDayGrid 大字号等 B6 延后项继续延后。
6. **首个试点**：Settings（C2）；C2 完成后停下，不自动进入 C3。

---

## 8. 本轮记录（C1）

- 本轮读取并核对：`.refactor/STATE.md`、`.refactor/ROADMAP-3.0.md`、`.refactor/b-stage-final-report.md`、`.refactor/design-system-audit.md` §1–§11（及 §13–§22）、README、`docs/app-current-state.md`、`docs/screens/*`；`git log -5` 与 `git status`：HEAD `0f1adfb`、工作区干净。
- 本轮产出：新增本文件；更新 [ROADMAP-3.0.md](ROADMAP-3.0.md)（C 拆为 C1–C7，C1 **方案待确认**，C 阶段未完成；C2–C7 未开始）；随后单独提交 [STATE.md](STATE.md)。
- 本轮**未**修改：`app/src/**`（含 `screenshotTest` 与 reference PNG）、`gradle/**`、`tools/**`、测试、资源；**未**运行 screenshot update；**未**开始 C2。
- 提交：`docs: add 3.0 design direction`（本文件 + ROADMAP）；随后 `chore: update refactor state`（STATE）。
- 状态（C1 记录时）：C1 方案待确认；C 阶段未完成；C2 未开始。**2026-12-27 已确认并完成 C2，结果见 §9。**

---

## 9. C2 实施与验证记录（已完成 2026-12-27）

- 开工头部 `c60af9f`、工作区干净；C1 方案已确认（§7）。范围仅 C2：主题入口、fallback secondary 角色、PageHeader Emphasized、Settings 4 张预览与验证；**未开始 C3**。
- 改动：
  - `JustDiaryTheme` 使用显式四参 `MaterialExpressiveTheme(colorScheme, motionScheme = MotionScheme.standard(), shapes = JustDiaryShapes, typography = justDiaryTypography(fontScale))`（[Theme.kt:103-111](../app/src/main/java/com/cov/justdiary/ui/theme/Theme.kt#L103-L111)）；dynamic / fallback / dark 计算未改，无零参/省参。
  - `FallbackLightScheme` / `FallbackDarkScheme` 的 `secondaryContainer` / `onSecondaryContainer` 改为品牌蓝 tonal（light `#DBEAFE`/`#001A41`，dark `#00458F`/`#D6E3FF`；14.06:1 / 7.25:1）；只改这两角色，dynamic 不动。
  - `PageHeader` 标题用 `headlineMediumEmphasized`（28/36 Medium；副标题与 SectionTitle 不动）；修正 `justDiaryTypography` 的基础 `Typography`：无参 15 参重载会把 emphasized 别名成普通角色，改用 `Typography(fontFamily = FontFamily.Default)` 后所有 emphasized 拿到官方字重且仍经 `scaledRole()`；**这是让 PageHeader 真正变重的前置修正**。
  - `SettingsBody` 回调化（`SettingsBodyActions`）以便 **preview-only** 使用真实 `SettingsBody`；生产 `SettingsScreen` 逐项委托 ViewModel，行为不变。新增 `C2SettingsPreviews.kt` 四张：`settings_light`、`settings_dark`、`settings_font_scale_2`、`settings_high_contrast`（360×1520；2.0× 360×3000）；先以旧外观生成基线再叠加改动 diff。
- 验证：**100 suites / 803 tests / 0-0-0**（+1 suite / +9 tests）；**31/31 screenshot**；**29 条既有 warning**；`verify_docs` PASS；`git diff --check` 0。
- 截图：旧 27 张中 12 张变化（PageHeader：Smoke 2、Footprint 2、Search 4；fallback：Search 4 的选中 chip、DiaryFormatBar 2、UpgradeChips、UpgradeNavigationBar；Search 4 同时含两类），15 张逐字节不变；新 Settings 4 张按预期 before→after（标题字重 + `IconBadge` secondary 颜色）。全部为预期类别；无未解释 diff；无新增裁切/重叠（既有 Settings 2.0 省略号与 1.0 英文折词见报告 §1.4，未扩大范围）。证据：[c2-theme-settings-diff-report.md](c2-theme-settings-diff-report.md)、[c2-theme-settings-diff/](c2-theme-settings-diff/)。
- 提交：`b7c036e feat(theme): use explicit MaterialExpressiveTheme entry`（theme / typography / PageHeader / tests / 12 张旧 refs）；`feat(settings): add settings pilot baseline and report`（Settings preview 支撑、4 张新 refs、证据/报告、本文与 ROADMAP）；随后 `chore: update refactor state`（STATE）。
- 状态（C2 记录时）：C1 已确认；C2 已完成；当时 C3–C7 未开始。**C3 已于 2026-12-27 完成，见 §10。**

---

## 10. C3 实施与验证记录（已完成 2026-12-27）

- 开工头部 `7cd91a0`、工作区干净；只做 C3 Search 试点。**未开始 C4**；不改 Home、Footprint、Diary/Editor。
- **形状 helper**：[FilterChipShapes.kt](../app/src/main/java/com/cov/justdiary/ui/components/FilterChipShapes.kt) —— `filterChipShapesFor(shapes, reduceMotion, selectedShape = CircleShape)`：正常未选中/按下 = `MaterialTheme.shapes.small`（8dp）、选中 = full（`CircleShape`）；reduce 三态全 `small`。`rememberFilterChipShapes()` 从当前主题 shapes + 统一 `rememberReduceMotion()` 取值。
- **调用点**：[SearchScreen.kt:192-223](../app/src/main/java/com/cov/justdiary/ui/search/SearchScreen.kt#L192-L223) 时间范围 `FilterChip` 使用 `shapes = chipShapes`，并显式 `colors = FilterChipDefaults.filterChipColors()`、`horizontalArrangement = FilterChipDefaults.horizontalArrangement()`（shapes 重载的默认 tonal colors / compact 排列不能要）；未选中外观、selected 语义、勾选图标、点击路由、查询/防抖/结果丢弃、时间范围、分栏、无障碍语义未改。`DateRangeSheet` 三个快捷 chip 也共用 helper 与显式 colors / arrangement；它们实际是 `selected=false` 的动作 chip，没有选中态（未改语义），三态皆 small → 无可见 morph，两个 DateRangeSheet 预览逐字节未变。
- **reduce-motion**：`rememberFilterChipShapes()` 经统一 `rememberReduceMotion()`；`PreviewFrame` 新增 screenshot-test-only `reduceMotion` 参数，在 `JustDiaryTheme` 内提供 `LocalReduceMotion=true`。`search_screen_reduce_motion` 的 `rememberReduceMotion()` 为真，选中 chip 保持 8dp（before→after 逐字节同），普通 light 同状态为 full；选中颜色 + 勾选图标保留（diff 仅四角）。`FilterChipShapesTest` 3 tests 覆盖 normal / reduce / 主题内 LocalReduceMotion 门控；`SearchScreenTest` +1 覆盖 selected / not selected / 点击回调。
- **新增 3 张 Search 预览**：`search_screen_font_scale_2`（360×720，2.0×，选中 `ThisWeek`，避免选中 chip 落在横向滚动视口外）、`search_screen_empty`（360×720，`quiet` + `ThisMonth`，`total=0` 无结果态）、`search_screen_reduce_motion`（360×720，同一 populated 状态，reduce）。均真实 `SearchScreen` + 内存假状态，`locale=en-rUS`、`dynamicColor=false`；先以旧外观生成 3 张基线再叠加 feature diff。
- **`MotionScheme.expressive()` 局部评估（已回退）**：仅临时包裹 `timeFilter` 行；screenshot validate 输出与 standard 完全相同（仍 6 个预期 diff），无视觉收益；FastSpatial token standard 0.9/1400 vs expressive 0.6/800，spring 阶跃响应 overshoot 0.15% → 9.48%、2% 稳定 0.13s → 0.21s（更弹、更慢），与「安静」冲突，因此回退。最终代码中 **没有** `MotionScheme.expressive()`；默认仍 standard。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL**；**101 suites / 807 tests / 0-0-0**（+1 suite / +4 tests：`FilterChipShapesTest` 3 + `SearchScreenTest` 1）；截图 validate（`--rerun-tasks`）→ **34 tests / 0-0-0**（5 suites）；**29 条既有 warning**；`verify_docs` PASS；`git diff --check` 0。
- **截图差异**：参考 **31 → 34**；**6 张变化** —— 旧 `SearchScreenLight/Dark/HighContrast/Wide`（0.07/0.08/0.07/0.04%）+ 新 `search_screen_font_scale_2`（0.08%）+ 新 `search_screen_empty`（0.07%）；bbox 全在被选中 `FilterChip` 的轮廓范围，diff 只在四角圆角（bbox 内 60% 中心区 0 diff；勾选图标/文字/颜色不变）。**28 张逐字节不变**（27 旧 + 新 `search_screen_reduce_motion`，含 DateRangeSheet 2 张与 UpgradeChips）。无未解释 diff、无新增裁切/重叠。证据：[c3-search-diff-report.md](c3-search-diff-report.md)、[c3-search-diff/](c3-search-diff/)。
- 提交：`11d24ff feat(search): adopt shape-morphing filter chips`（helper、SearchScreen/DateRangeSheet、tests、4 张旧 Search refs）；`test(search): add search baseline variants`（3 张 Search 预览 + PreviewFrame reduce 注入 + 3 新 refs + 证据/报告 + 本文/ROADMAP）；随后 `chore: update refactor state`（STATE）。
- 状态（C3 记录时）：C1 已确认；C2 已完成；C3 已完成；当时 C4–C7 未开始。**C4 已于 2026-12-27 完成，见 §11。**

---

## 11. C4 实施与验证记录（已完成 2026-12-27）

- 开工头 `b10dc74`、工作区干净；只做 C4 Home。**未开始 C5**；未改 Footprint/Diary/Editor/Search；未改 Home 业务状态机、morph 规格/阈值/几何/手势。
- **先测后改**（Pixel 10 Pro AVD / API37 / 1280×2856 / 60Hz / SwiftShader；debug 2.0.10/24；D2 3,088 diary / 3,642 edit_block；动画 1.0；`--ez morph-log true`；1 warmup + 5 个完整 月→周→月 循环，2.8s/步）：临时 `SideEffect` 计数器放在承载三处 `weekProgress.value` 读取的 `BoxWithConstraints` content scope（外层 HomeScreen 函数体 before/after 都 0，单独记录）；`morph 开始` 清零、`morph 结束` 读取。baseline 每循环 **43,42,44,43,43**（中位 43；月→周 22/21/22/21/22、周→月 21/21/22/22/21）→ after **4,4,4,4,4**（每方向 2；年方向 0）：**−90.70%**、每循环 ≤8、不随帧数增长。临时计数器已在提交前删除。原始数据/host load：[c4-home-recomposition-evidence.json](c4-home-recomposition-evidence.json)。
- **derivedStateOf**：[HomeScreen.kt](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt) 新增 `showMonthFlow` / `showWeekLayer` / `topBarMode` 三个 `remember { derivedStateOf { ... } }`，替换三处组合期调用；纯函数与阈值（<=0、>=1、>=0.5）原样；其它延迟读取点未动。`HomeCalendarNavigationTest` +1 边界矩阵（0/0.499/0.5/0.999/1 × MONTH/WEEK × weekMorphing × yearMorphing）确认 real layers 互斥、interior 由 morph 层覆盖、0.5 顶栏唯一翻转。
- **fps / 墙钟**：after 四方向中位 fps **33.9 / 35.0 / 35.0 / 33.8**（B6 35.7/36.2/34.9/34.0 的 −10% 门槛 32.13/32.58/31.41/30.60，全过；基线 34.3/34.8/35.0/33.5）；最长帧中位 49/66/49/66（≤基线/B6）；墙钟合计中位 658.5→650.5ms（−8ms；3/4 改善，周→月 +8ms=+1.2%）。host-load 噪声下曾做补充复核，全部记录在证据 JSON；主门槛使用紧邻 baseline/after 对照。无实质劣化。
- **slow-morph**：`--ez slow-morph true` + `screenrecord`（1280×2856 codec 配置失败自动回退 720×1280），170 帧 VFR；enter 83 帧/3037ms、exit 82 帧/3003ms；顶栏唯一一次切换在历时 **50.8% / 49.9%**（month↔week 标签），无来回闪烁；content 重组每方向 2；覆盖度最小 ink 60,588（无空帧）；enter 末帧→exit 首帧 MAE 0.0006、端点帧稳定（无重叠）；接触表见 [c4-home-slow-morph/](c4-home-slow-morph/) 与 `analysis.json`。
- **主 CTA**：[PrimaryCtaButtonShapes.kt](../app/src/main/java/com/cov/justdiary/ui/components/PrimaryCtaButtonShapes.kt)：正常静息 `CircleShape`（pill）/按下 `shapes.small`（8dp）；reduce 两态均 pill；`rememberReduceMotion()` 门控；Material 3 1.5.0 shapes 重载默认 `DefaultEffects`（不 bounce）；仅 [HomeDayPanel.kt](../app/src/main/java/com/cov/justdiary/ui/home/HomeDayPanel.kt) 的「继续写日记 / 写日记」两个 CTA，显式 `contentPadding=ButtonDefaults.ContentPadding` 保尺寸/颜色；未改阅读页（C6 再复用）。新增 `PrimaryCtaButtonShapesTest` 3 tests；旧 34 张截图（含 `home_day_panel_*`）逐字节不变。
- **Home 预览**：新增 `C4HomePreviews.kt` 6 张（真实 `HomeScreen` + 静态假状态，today=2026-09-28，`previewDayBlocks()`，flags 4 天，`LANGUAGE_EN`，locale en-rUS，dynamicColor=false）：`home_month_light` / `home_month_dark` / `home_month_font_scale_2` / `home_month_high_contrast`（360×800）、`home_split_wide`（840×420 真实分栏）、`home_month_reduce_motion`（360×800，`LocalReduceMotion=true`，与 light 逐字节同）。**旧 34 张逐字节不变 → 40/40 screenshot**（6 classes）。**既有 2.0× 裁切**：`home_month_font_scale_2` 顶部星期栏下有既有裁切片段；live 模拟器 font_scale=2.0 独立复现（`c4-home-diff/live-font2-home.png`），非 C4 引入，未改（超范围），已在报告 §7 记录。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 27s**；**102 suites / 811 tests / 0-0-0**（+1 suite / +4 tests：PrimaryCtaButtonShapesTest 3 + HomeCalendarNavigationTest 1）；截图 validate **40 tests / 0-0-0**；**29 条既有 warning**；`verify_docs` PASS；`git diff --check` 0。
- 提交：`bf6a651 perf(home): derive week-morph layer state from thresholds`（HomeScreen + boundary test）；`1e4e425 feat(home): add primary CTA press shape pilot`（helper、2 CTA、tests）；`test(home): add home screenshot baselines`（6 预览/refs、证据、报告、本文与 ROADMAP）；随后 `chore: update refactor state`（STATE）。
- 状态（C4 记录时）：C1 已确认；C2 已完成；C3 已完成；C4 已完成；当时 C5–C7 未开始。**C5 已于 2026-12-27 完成，见 §12。**

---

## 12. C5 实施与验证记录（已完成 2026-12-27）

- 开工头 `36ed885`、工作区干净；只做 C5 Footprint。**未开始 C6**；未改 Home、Search、Settings、Diary/Editor、数据结构、布局持久化、拖拽/改尺寸、统计聚合、图表几何。
- **先复现量化**：360dp、1.0× 下 Overview 内容宽 296dp（360−2×16 page−2×16 card padding），五列等宽 cell 59–60dp。Robolectric `@GraphicsMode(NATIVE)` + 真实 `FootprintCardBody` 的 `TextLayoutResult`：`86,420` `getLineRight=64dp` > `maxWidth=59dp`，`hasVisualOverflow=true`（溢出 5dp ≈8.5%，截图显示 `86,42(`）；`128/342/57/23` 的 lineRight 36/36/24/24 ≤ 各自 cell，22sp/28sp，fit。screenshot 渲染环境同样 `width=163/maxWidth=163, overflow=true`；2.0×（396px 两列）与 HC 的 8,420 本就 fit。证据 [c5-footprint-diff/overflow-measurement.json](c5-footprint-diff/overflow-measurement.json)。
- **实现**：[FootprintCards.kt](../app/src/main/java/com/cov/justdiary/ui/footprint/FootprintCards.kt)
  - `StreakStat` `primary=true` → `MaterialTheme.typography.displaySmallEmphasized`（36/44 Medium 500）；`primary=false` 仍 `headlineSmall`；标签/颜色/字号/行高不变。
  - `fitFootprintStatValueStyle(text, baseStyle, maxWidthPx, measurer)`：先量 `titleLarge`，fit → 原样返回（短数字 0 变化）；溢出 → 仅该数字 0.5sp 步进缩小（下限 12sp），**lineHeight 保持 28sp**；`StatCell` 用 `BoxWithConstraints` 取真实 cell 宽并 `remember` style。列数、等宽 weight、卡高、布局、图表、2.0× 两列、高对比均未改。实测 after：screenshot env `86,420` 19.5sp/160≤163px，短数字仍 22sp；mdpi NATIVE 20.5sp/lineRight59≤59。
- **预览/截图**：新增 `footprint_light`、`footprint_dark`（360×800，真实 `FootprintScreen` + 静态 `previewFootprintStats` 含 `totalChars=86420`）。before 42（C4 40 + 2 张旧外观新基线）→ after 42；**4 张变化**：light 4,026/0.18%、dark 4,029/0.18%（两段：`86,420` fit + 主 `6` 字重）、`footprint_font_scale_2` 679/0.01%（仅主 `6`）、`footprint_high_contrast` 676/0.03%（仅主 `6`）；**38 张逐字节不变**。2.0×/HC 仅字重、无布局变化。修正前后无裁切/重叠。证据 [c5-footprint-diff-report.md](c5-footprint-diff-report.md) 与 [c5-footprint-diff/](c5-footprint-diff/)。
- **测试**：新增 [FootprintTypographyFitTest.kt](../app/src/test/java/com/cov/justdiary/ui/footprint/FootprintTypographyFitTest.kt)（NATIVE，w360dp-h800dp-mdpi，2 tests）：五值单行 `getLineRight<=maxWidth`、`86,420` 缩字号但 lineHeight 28、短值保持 titleLarge 22/28/regular、五个 bounds 不重叠；主 `6` Medium 36/44，secondary `21` 仍 headlineSmall regular。`FootprintScreenTest` 等既有全绿。**103 suites / 813 tests / 0-0-0**（+1 suite / +2 tests）；**29 条既有 warning**；截图 validate **42/42**；`verify_docs` PASS；`git diff --check` 0。
- **范围收口**：D1/D3–D8 不合并、CalendarDayGrid 大字号等 B6 延后项继续延后；本轮只修 1.0× Footprint 长数字、主数字 Emphasized、补 light/dark 基线，未做其它改版。
- 提交：`cdd75a9 feat(footprint): emphasize streak and fit long numbers`（FootprintCards、FootprintTypographyFitTest、2 张旧 Footprint refs）；`test(footprint): add footprint light dark baselines`（2 预览/refs、证据/报告、本文/ROADMAP）；随后 `chore: update refactor state`（STATE）。
- 状态（C5 记录时）：C1 已确认；C2 已完成；C3 已完成；C4 已完成；C5 已完成；当时 C6–C7 未开始。**C6 已于 2026-12-27 完成，见 §13。**

---

## 13. C6 实施与验证记录（已完成 2026-12-27）

- 开工头 `0056dcb`、工作区干净；只做 C6 Diary / Editor。**未开始 C7**；未改 Home、Search、Settings、Footprint；未改 EditorTextArea/EditorTextState/格式栏/ParagraphOps/IME/键盘/草稿/跨日/返回/多选/删除/页内搜索/图片预览/分享/地点捕获；未引入 FloatingToolbar、ToggleButton、新字体/阴影/卡片形状/新动效。
- **阅读页 CTA**：`DiaryReadScreen` 底端 `showWriteButton` 按钮复用 `PrimaryCtaButtonShapes`（静息 pill / 按下 8dp / reduce pill）；`shapes = ctaShapes` 并显式 `contentPadding = ButtonDefaults.ContentPadding`；仅此一个 CTA，编辑器内按钮未动。`DiaryReadScreenTest` +1（48dp tap target、clickable、onWrite）；旧 42 张逐字节不变。
- **7 张新预览**：`C6DiaryPreviews.kt`（真实 `DiaryTopBar`(Edit) + `EditorScreen` + 真实 `EditorTextArea`/EditText，静态 `previewReadBlocks`；`DiaryReadScreen` 复用同一静态数据）：
  - `editor_light`、`editor_dark`（360×800）——`editor_dark` 的 AndroidView 默认文字色需要宿主 DayNight Context：仅 preview wrapper 用 `createConfigurationContext(UI_MODE_NIGHT_YES)` + `ContextThemeWrapper(Theme.JustDiary)`；未改生产主题/Context/EditorTextArea；
  - `editor_font_scale_2`（360×800；正文长于视口由 EditText 自身滚动，同既有 DiaryRead 2.0，非布局裁切）、`editor_high_contrast`（360×800）、`editor_wide`（840×600；按设计「420 放不下用 600」，9 键格式栏完整）；
  - `diary_read_high_contrast`（360×800）、`diary_read_wide`（840×420）。
  - 旧 42 张全部逐字节不变 → **49/49 screenshot**（7 classes）；360dp 格式栏沿用既有 `horizontalScroll`（最右 U 需横滑，非本轮 bug）。未发现本轮代码引入的新裁切/溢出。证据 [c6-diary-diff/](c6-diary-diff/)、[c6-diary-report.md](c6-diary-report.md)。
- **E1 回归**（同 Pixel 10 Pro AVD / API37 / 60Hz / SwiftShader，debug 2.0.10/24，D2 3,088/3,642，`2023-06-15` 56,424 字符）：9 轮单键 trace（–sampling 1000）→ W1 `496.0/392.0/388.3/400.0/383.1/381.5/377.8/382.0/397.1`，中位 **388.3ms**（B6 468.2，门槛 515.0）；**fromSpannable 9/9 轮 = 1 次/键**；`onUserText` 中位 21.3ms、`serializeContent` 25.1ms。C6 未改 Editor 代码；W1 已低于 B6 17.1%，无同 session 旧版对照必要。E1 后清草稿，DB 3,088 / 3,642。证据 [c6-diary-e1-evidence.json](c6-diary-e1-evidence.json)。
- **测试**：全量 `./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **103 suites / 814 tests / 0-0-0**（+1 test）；截图 validate **49/49**；**29 条既有 warning**；`verify_docs` PASS；`git diff --check` 0。`DiaryReadScreenTest` / `DiaryFormatBarTest` / `DiarySearchBarKeyboardTest` / `DiaryDraftLifecycleTest` / `ShareSheetTest` / `EditReadPixelParityTest`（8% parity 阈值未改）全过。
- 提交：`c67ae92 feat(diary): reuse primary CTA press shape`（DiaryReadScreen CTA + DiaryReadScreenTest）；`test(diary): add editor and reader baselines`（7 预览/refs、C6 证据/报告、本文/ROADMAP）；随后 `chore: update refactor state`（STATE）。
- 状态（C6 记录时）：C1 已确认；C2 已完成；C3 已完成；C4 已完成；C5 已完成；C6 已完成；当时 C7 未开始。**C6.5 见 §14；C6.6 已于 2026-12-27 完成，见 §15。**

---

## 14. C6.5 实施与验证记录：Settings 文案精简与高级内容收起（已完成 2026-12-27）

> 注：本节加入的 Advanced 折叠区已在 3.0.0 后被撤销，见 §18；本节保留为历史记录。

- 开工头 `8f7bd19`、工作区干净；只做 C6.5。未改业务逻辑、设置行为、存储、权限、备份/导入流程；不开始 C6.6/C7。
- **默认信息层级**：Settings 默认列表去掉重复副标题（Language、Theme、Week start、Share time、Reminder time），保留有解释价值的短句（Dynamic color、Auto-record time、Location permission、History edit、Journal reminder、Notification permission、Storage、Import、Export 等）。About 的默认入口改为“检查更新 · 2.0.10”；更新状态不再在行尾拼“Update source: …”，更新对话框也不再显示来源。About 末尾为 **Advanced** 行（默认收起）。
- **高级区域**：`SettingsBody` 新增 `ExpandableRow`（`AppIcons.Tune` + `AppIcons.ExpandMore` 旋转；`Role.Button` + `stateDescription` = Expanded/Collapsed，`rememberSaveable`），默认收起。展开后依次显示：`Update source`（诊断；来源未知时“Not checked yet/Checking…/Unavailable”，已知时“GitHub”/“Update mirror”）和 `Update mirror credentials`（副标题“Optional · stored locally”；右侧 Configured/Not configured；点击仍打开原 `MirrorAuthDialog`）。`SettingsScreen` 的 `updaterState -> 更新状态/来源` 映射只改展示，`onCheckUpdate` / `onEditMirrorAuth` 回调语义不变；旧入口仍可达。
- **文案**：`对象存储镜像` → `更新镜像` / “更新镜像凭证”；默认列表不出现 RAM、AccessKey、justdiary/ 路径、签名、回退 GitHub 等技术细节；这些只在展开后的凭据对话框 hint 中解释（去掉 RAM/路径/签名，保留只读 AccessKey、私有存储、可用备份口令加密、未配置/失败回退 GitHub）。完全同步 `values` 与 `values-zh-rCN`，无画面代码硬编码新文案。
- **保留的安全/后果提示**（均变短但未删）：覆盖导入（`Import mode` 正文 + `Overwrite — replace this device's day with the backup` + error 色按钮）、备份口令不保存/忘记无法恢复（导出与导入口令框）、口令错误无法恢复且不会导入任何内容（导入口令框正文；`BackupService` 的 wrong-passphrase 提示也改走中英资源）、改变通知权限的后果、历史编辑不能新增、导入/导出口令至少 8 位等。更新检查/下载错误兜底和口令错误消息都改走资源（不再硬编码英文/中文）。
- **截图**：before 49 → after **51**：**5 张既有图更新** = `settings_light` / `settings_dark` / `settings_font_scale_2` / `settings_high_contrast` + `m3_upgrade_passphrase_dialog`（设置文案相关）；**2 张新增** = `settings_advanced`、`settings_advanced_font_scale_2`（真实 `SettingsBody`，初态展开；覆盖 Not configured/GitHub 与 Configured/Update mirror）。其余 44 张逐字节不变；无无关旧图变化。2.0× 审查：无新裁切/重叠；**既有** 2.0× 的 storage 明细省略号被 `subMaxLines=3` 修掉（现在三行“Journal / Images / Backups”完整）；advanced 2.0× 的 source、credentials 均完整显示。详见 [c6-5-settings-copy-report.md](c6-5-settings-copy-report.md) 与 [c6-5-settings-copy-diff/](c6-5-settings-copy-diff/)。
- **测试**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **104 suites / 817 tests / 0-0-0**（+1 suite / +3 tests：`SettingsAdvancedCopyTest`：默认收起隐藏高级内容、检查更新旧入口可达、展开后更新源/镜像凭证可达及 stateDescription、中文文案与本地化状态）。截图 validate **51/51**；**29 条既有 warning**；`verify_docs` PASS。
- 文档：`docs/screens/settings.md`、`docs/update-source-mirror.md`、`docs/release.md` 同步新入口与更新源展示；ROADMAP 新增并勾选 C6.5；STATE 更新（随后单独提交）。
- 状态（C6.5 记录时）：C1 已确认；C2 已完成；C3 已完成；C4 已完成；C5 已完成；C6 已完成；C6.5 已完成；当时 C6.6/C7 未开始。**C6.6 已于 2026-12-27 完成，见 §15。**

---

## 15. C6.6 实施与验证记录：QuickWriteFab + 首页 one-shot 直接写（已完成 2026-12-27）

- 开工头 `a7cf012`、工作区干净；基线 104 suites / 817 tests、51 张 reference。只做 C6.6；**不开始 C7**，不改版本号/打包。未改 Home 月/周/年状态机、选中日期、morph、阈值与日历几何；未改 Editor 内部与 DiaryPageViewModel 的保存/草稿/多选/跨日。
- **共享 QuickWriteFab**（`ui/components/QuickWriteFab.kt`）：`ExtendedFloatingActionButton`，`AppIcons.Edit`（`contentDescription = null`，装饰性）+ 现有 `index_write` / `index_continue_write`；`containerColor = primaryContainer`、`contentColor = onPrimaryContainer`、`shape = MaterialTheme.shapes.large`、`elevation = FloatingActionButtonDefaults.elevation(2dp × 4 state = JustDiaryElevation.floating)`；`testTag` 仅测试；触控高 ≥48dp；不新增颜色族/动效。空日 label 是“写日记 / Write”，有内容是“继续写日记 / Continue writing”。
- **首页**：仅在月/周（含 `splitsMasterDetail` 宽屏分栏月份）且选中日 = today 且非 morph 时显示（`homeQuickWriteFabVisible` 纯策略；`quickWriteFabEnabled = openDayKey == null` 避免覆盖的首页 FAB 被 TalkBack 重复读到）；年态/历史/未来/morph 中隐藏。点击走**新** `onQuickWrite(selectedDate)`；现有 `onOpenDay` / `onWrite` / 日期卡 / 搜索 / 底部 CTA / 深链全部继续阅读路线。
- **阅读态**：`DiaryReadScreen` 在 `showQuickWriteFab && isToday && !selectMode && !showSearch && !imeVisible` 时显示（`diaryQuickWriteFabVisible` 纯策略）；`DiaryPageScreen` 只在 `state.isRead && !selectMode && !showSearch && state.canEditToday` 传入；点击 `viewModel::enterWrite`（与顶部铅笔同一路径，不重走阅读）。编辑态不渲染 `DiaryReadScreen` → FAB 自然隐藏；顶部铅笔/底部 CTA 原样保留。
- **one-shot 导航**：`RootScreen` 新增 `quickWriteDayKey`（rememberSaveable，one-shot）；`openDayForQuickWrite` 同时设置 `openDayKey` 与 `quickWriteDayKey`；`DiaryPageScreen(startInWrite = quickWriteDayKey == dayKey)`；`onStartInWriteConsumed` 消费后清空；`onClose` / 任何普通入口（`openDayForReading`、深链、通知、搜索/设置跳转）清除。普通 `onOpenDay` 仍打开阅读；关闭后的普通深链同一天是阅读（RootScreen 真 UI 测试覆盖）。
- **底部安全位置**：阅读列表与 `DayPanel` 滚动**视口**底部让出 FAB band（`QuickWriteFabDefaults.clearance(fabHeight)`=FAB 实测高+16+16；2.0× 随字号增高），不是只在列表尾加空白——滚到任意位置内容都不会被 FAB 压住，最后一条/底部 CTA 可完整滚到 FAB 上方；FAB 距容器底/end 16dp；底部导航与系统栏让位沿用 Root Scaffold innerPadding / Diary `safeDrawing`；首页 Snackbar 在 FAB 可见时上移（`snackbarBottomPadding`），不与 FAB 相压。**首页月视图**：竖屏 `MonthFlow` 的**可见视口**底部让出同一 FAB band（`monthViewportH`，`quickWriteVisible` 才非 0）；`heightDp` 仍是 `bandH`，**不改 rowH / cell / restOffset / morph 数学**；FAB 落在视口下方空白带，不再盖住日期格；分栏左栏不缩（FAB 在右栏，由 DayPanel 视口让位）；`MonthFlow.bottomInset` 可选参数保留默认 0（未启用）。阅读/周/分栏/月流的视口带内无内容与 FAB 重叠。
- **截图**：before 51 → after **52**：**11 张更新** = `home_month_light/dark/font_scale_2/high_contrast/reduce_motion` + `home_split_wide` + `diary_read_light/dark/font_scale_2/high_contrast/wide`（FAB + 底部 band）；**1 张新增** = `home_week_light`（真实 HomeScreen，`initialMode=WEEK`、今天、内容 → Continue writing）；其余 40 张逐字节不变、无无关变化；`home_month_reduce_motion` 与 `home_month_light` 逐字节相同。逐张看过 HC/dark/2.0/wide 无 FAB 裁切；2.0× label 单行完整，无重叠。证据 [c6-6-quick-write-fab-diff/](c6-6-quick-write-fab-diff/)、[c6-6-quick-write-fab-report.md](c6-6-quick-write-fab-report.md)。
- **测试**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **108 suites / 832 tests / 0-0-0**（+4 suites / +15 tests）；**29 条既有 warning**；截图 validate **52/52**（9 suites）；`verify_docs` PASS；`git diff --check` 0。新增：`HomeQuickWriteFabTest` 7、`DiaryReadScreenTest` +5、`DiaryQuickWriteFabTest` 1、`RootQuickWriteNavigationTest` 1、`QuickWriteFabTest` 1。
- 文档：`docs/screens/home.md`、`docs/screens/diary.md`、本文件 §15、ROADMAP 新增并勾选 C6.6、STATE 单独提交。
- 状态（C6.6 记录时）：C1 已确认；C2 已完成；C3 已完成；C4 已完成；C5 已完成；C6 已完成；C6.5 已完成；C6.6 已完成；当时 C7 未开始。**C7 已于 2026-12-27 完成，见 §16。**

---

## 16. C7 全量验收与 3.0 设计阶段收尾（已完成 2026-12-27）

- 开工/收尾均 HEAD `bb89c5e`、工作区干净。**只做验收与收尾**：不改业务代码/资源/依赖/reference，不改版本号（2.0.10 / 24），不打包、不上传、不发布；**C8 发布未开始**。新增 [c7-final-validation.md](c7-final-validation.md) 与 [c7-final-validation-evidence.json](c7-final-validation-evidence.json)。
- **最终门禁**：`assembleDebug + testDebugUnitTest --rerun-tasks` → **108 suites / 832 tests / 0-0-0**（31s）；screenshot validate `--rerun-tasks` → **9 suites / 52 tests / 0-0-0**（22s）；**29 warning 与 C6.6 逐条相同**；`verify_docs` PASS；`git diff --check` exit 0。未运行 screenshot update。C7 无新增/修改代码或 reference。
- **性能复测（B6 同协议；Pixel 10 Pro AVD API37 / 60Hz / SwiftShader / debug 2.0.10 / D2 3,088 diaries / 3,642 blocks / animator 1.0）**：
  - **E1**：9 轮 W1 **中位 394.1ms**（366.3–482.2；B6 468.2，门槛 515.0），`fromSpannable=1/键`（9/9）。通过。
  - **B1**：3/3 全 SKIP（`+0 天 / ~88 跳过 / 0 覆盖 / 0 片段 / 0 图`），中位 **46ms**（49/40/46；B6 41，旧 rebuild 377），无 rebuild 日志。通过。
  - **D2 冷启动**：5 次中位 pre-reboot 1222 / 1214，post-reboot **1228ms**（B6 1150，历史 1192）；无硬门槛，轻微上漂，记录为非阻塞。全部 LaunchState COLD，TotalTime=Displayed。
  - **morph**：primary 四方向中位 **32.6 / 34.3 / 33.6 / 32.8 fps**（门槛 32.13 / 32.58 / 31.41 / 30.60），同 build 复核 33.9 / 34.0 / 34.4 / 32.3；20/20 + 20/20 捕获。通过（primary 月→周距门槛较近，复核恢复）。
  - **月历滚动**：pre-reboot 两组中位 55 帧 / 45.45% / p95 69ms，janky 超历史 44.44% 约 1pp；同 session C6.5 旧版对照更差（54 帧 / 48.15% / p95 69，单轮 p95 89）；host load 3.51–5.35。`adb reboot` 后（同 AVD/D2）当前 build 组 B **56 帧 / 41.07% / p95 65ms**，5/5 全过（帧 54–57、janky 40.35–44.44、p95 65）。门禁以 clean post-reboot 组判定通过；pre-reboot 边缘值、组 A 单轮 49 帧、旧版对照全部保留，判断为长时间运行 AVD 的环境漂移、非 C6.6 回归。
- **C4 重组回归**：C4 后为 4 次/循环；C7 临时 `SideEffect` 计数（不提交，测后删除并重建干净 APK）5 循环均为 **4**（月→周 2、周→月 2、年方向 0）；三处 `derivedStateOf` 仍在，C6.6 未引入组合期 `weekProgress.value` 读取；**无退化**。`git grep C7REC/C7-TEMP` 为空。
- **C6.6 静态矩阵/路由/a11y**：`HomeQuickWriteFabTest` 7、`DiaryReadScreenTest` 18（+5）、`DiaryQuickWriteFabTest` 1、`RootQuickWriteNavigationTest` 1、`QuickWriteFabTest` 1 全过；首页/阅读显示隐藏矩阵与“普通入口仍阅读、QuickWrite 进编辑、one-shot 不残留”均保持；warning 集合无新增，FAB 单 label/无重复 ContentDescription 断言通过。
- **52 张截图摘要**：9 个 reference 目录 / 9 个 preview 源文件；分布 B2Expanded 21、C2 4、C3 3、C4 6、C65 2、C66 1、C6Diary 7、Smoke 2、M3Upgrade 6；manifest SHA `7066161a08ed12c113e65122ea4f593f4c828e1d9915baff2a3bd3e2d5232f80`。C7 未改 reference。
- **剩余延期/非阻塞**：C8 发布未开始；Baseline Profile / Macrobenchmark 未做；真机验证长期 pending（TalkBack/真实高对比/动态色/GPU 等不写成已通过）；B2 screenshot CI 仍暂缓；D1/D3–D8、D9/D10 不合并；CalendarDayGrid 大字号等 B6 延后项继续延后；E1 为 1ms sampling 上界，无 Perfetto；D0 冷启动未复测；debug + SwiftShader 数字不外推 release/真机。
- 提交：`docs: record C7 final validation and close 3.0 design stage`（报告/证据 JSON/c-design/ROADMAP）→ 单独 `chore: update refactor state`（STATE）。**状态：C1 已确认；C2–C7 全部完成；C 阶段（C1–C7）完成；C8 发布未开始。到此停下。**

---

## 17. C8 发布（已完成 2026-12-27）

- 按用户指示执行 C8：`version.properties` → **3.0.0 / 25**；新增 [docs/release-notes/3.0.0.md](../docs/release-notes/3.0.0.md)；README 与 docs/release.md 当前版本改为 3.0.0 / 25。提交 `772895b chore(release): 3.0.0`，tag **v3.0.0 → `772895b`**，推送 main 与 tag。发布前版本 bump 后复跑门禁：108 suites / 832 tests、52/52 screenshot、29 warning、`verify_docs` PASS。未改业务代码/资源/依赖/reference（除版本号与文档）；无新设计改动。
- 首次 `./gradlew publishRelease -PnotesFile=docs/release-notes/3.0.0.md` 完成 test / assembleRelease / bundleRelease 后在 preflight 报 “Working tree is not clean”（构建后临时脏文件，同 2.0.10 类；**未发生上传**：update.json 仍 2.0.10/24，GitHub v3.0.0 不存在）。`git status` 干净后按文档允许路径 `python3 tools/publish_release.py --notes-file docs/release-notes/3.0.0.md --skip-tests --skip-build` 重试成功。
- 发布结果：APK **4,698,044 bytes** / SHA-256 `d77ab209c051845a8d1ff859372091cc158daf252e408f525b05fa71750d9c0c`；AAB 6,942,243 bytes；证书与 2.0.10 相同。OSS APK、GitHub Release v3.0.0（asset size/digest 匹配）、update.json（3.0.0/25，manifest SHA-256 `b91263d3a70b588a330f05cae3ef6eb1733000317bfa10fba5bdaa7045e66abb`，Cache-Control no-cache）均经发布器验证。URLs 与手动验证项见 [release-verification.txt](../docs/ui-audit/3.0.0/release-verification.txt)、[ROADMAP-3.0.md](ROADMAP-3.0.md)。**Manual pass 仍 pending，未写成通过。**

---

## 18. 3.0.0 后设置页纠正：移除 Advanced 折叠并精简存储（已完成 2026-12-27）

- 开工 `a70660e`、工作区干净。本轮只改设置页展示/文案、必要测试与文档；不改设置业务、存储测量、备份、更新检查/镜像回退/下载或权限逻辑，不改版本号、不打 tag、不打包上传。
- **长期规则**：设置页的设置项不使用折叠、展开或二级菜单；所有设置项直接显示在一级列表里；不需要给用户看的内容应当实际删除，而不是藏起来。规则已写入 §1.3、[docs/screens/settings.md](../docs/screens/settings.md) 与 [STATE.md](STATE.md) 长期约定，后续设置页改动必须遵守。
- **移除**：C6.5 的 `Advanced` 行、`ExpandableRow`、展开状态、`SettingsIcons.advanced`、四个 `settings_advanced_*` 资源；Settings 的更新源参数/映射/诊断行与七个 `update_source_*` 资源；下载进度通知中的来源文案与 `sourceLabel`（Worker 内部仍保留候选回退和进度数据）；存储分类明细 `settings_storage_sub` 与仅服务该明细的 `subMaxLines`。删除 `C65SettingsPreviews.kt` 与 `settings_advanced` / `settings_advanced_font_scale_2` 两张 reference，旧 `SettingsAdvancedCopyTest.kt` 替换为 `SettingsSimplifiedCopyTest.kt`。
- **保留**：更新镜像凭证改为普通直接可见行，放在“检查更新”下方，点击仍进入原 `MirrorAuthDialog`；`update_mirror_auth_*`、备份口令加密/恢复与配置状态不变。检查更新仍显示状态/版本，但状态与对话框不再显示来源；`UpdateSource` / `UpdaterUiState` 内部来源仍用于镜像/GitHub 回退与诊断。存储行只显示一次 `Total X` / `共 X`，`StorageUsage` 三类统计、孤儿图清理与数据库统计不变。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **108 suites / 839 tests / 0-0-0**（移除旧 3 tests、新增 5 tests）；`--rerun-tasks` 复验 **29 条既有 warning**（不新增）；截图 validate **8 suites / 50 tests / 0-0-0（50/50）**；`verify_docs` PASS；`git diff --check` 0。新增测试覆盖中英文无折叠入口/无更新源可见文本与语义、镜像凭证直接可见可进入、存储仅总大小、下载通知无来源。
- **截图**：before 52 → after **50**；4 张 Settings 基线更新（light/dark/2.0/HC，变化只在 Data/About 区域），2 张 advanced 删除，其余 46 张逐字节不变；详见 [settings-simplify-fix-report.md](settings-simplify-fix-report.md) 与 [settings-simplify-fix-diff/](settings-simplify-fix-diff/)。
- 文档：`docs/screens/settings.md`、`docs/update-source-mirror.md`、`docs/release.md`、ROADMAP、本文件 §1.3/§14 注/§18、STATE；README 无旧描述，未改。提交：`fix(settings): remove advanced fold and simplify storage`，随后 `chore: update refactor state`（仅 STATE）。
- 状态：**3.0.0 仍为已发布版本；QuickWriteFab、设置页纠正与后续待发布修复一起进入后续 3.0.1 补丁。** `Manual pass` 仍 pending。


---

## 19. 3.0.1 补丁：组件共享、无障碍收尾与清理（已完成 2026-12-27）

- 起点 `c8b1da5`；本轮按用户指示完成 D1 卡片外壳、D3 对话框外壳、D4 空态、D5 图标按钮语义模板、D6 筛选 chip、D7 Snackbar 宿主 / 动作通道、D8 星期 / 月份格式化；D9 / D10 不合并。图标按钮与 Snackbar 只做最小安全共享，不强行合并三处宿主位置。
- **无障碍 / 大字号**：FormatButton 全部 48×48dp（视觉圆 40dp，窄屏横向滚动）；单图最小高 48dp；月格最小行高 44→48dp；月流小标题与星期栏行盒固定为设计物理高度，修复 2.0× 溢出；年历标题 + 生肖独立语义、隐藏月标题不进入语义树；阅读条目卡补“选择”读屏动作；图片预览补放大 / 缩小 / 重置动作与状态描述；对话框按钮行可换行；Snackbar 在 ≥1.5× 且有 action 时动作换行；对话框与 Snackbar 高对比 1.5dp 强描边。**AnchoredMenu 焦点 / 背景隔离保留原样**（同窗口为保 IME，需真机评估）；TalkBack、真实高对比、动态色与大字号真机项仍 pending。
- **清理**：零引用常量 / 别名、旧重载、测试专用 hook 与旧资源删除；测试改直调生产 API。`Lunar.clearCache`、故障注入 seam 等按审计保留。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **111 suites / 842 tests / 0-0-0**；截图 validate **9 suites / 56 tests（56/56）**；`verify_docs` PASS、`git diff --check` 0。截图 50→56：40 张不变、10 张更新（2 张格式栏 + 5 张 Editor + 2 张日历行盒 + 1 张分栏）、6 张新增（对话框 / Snackbar 大字号与高对比）。证据 [a11y-refactor-3.0.1-diff/](a11y-refactor-3.0.1-diff/)、报告 [a11y-refactor-3.0.1-report.md](a11y-refactor-3.0.1-report.md)。
- 与已提交的 QuickWriteFab 真正悬浮、设置页移除折叠 / 精简存储一起以 **3.0.1 / 26** 补丁发布；发布验证见 [release-verification.txt](../docs/ui-audit/3.0.1/release-verification.txt)。
