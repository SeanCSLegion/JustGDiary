# JustGDiary 3.0 设计系统审计（B1）

- 审计时间：2026-12-26（Asia/Shanghai）
- 仓库 / 分支：JustGDiary / `main`
- 审计开始基线：`9fd1c9a chore: update refactor state`。开工时已运行 `git log -3` / `git status` 确认：HEAD 为 `9fd1c9a`、工作区干净。
- 审计期间外部新增提交：`75ecc9f fix(ci): make performance baseline links repo-relative`、`c996492 chore: update refactor state`、`b1f56c0 docs: document repo-relative Markdown link rule`。三者只改 `.refactor/performance-baseline.md`、`.refactor/STATE.md`、`AGENTS.md`、`docs/README.md`、`tools/verify_docs.py`，**没有改 `app/src`**；写本文时 HEAD 为 `b1f56c0`，`git diff 9fd1c9a..b1f56c0 -- app/src` 为空，下文全部源码行号/计数对两个 HEAD 相同。
- 审计方式：**只读**。静态源码/资源/构建脚本检索、读取本机已有测试缓存与 Gradle 缓存、Google Maven 的 POM/AAR/sources、官方文档与发布说明。**本轮未运行 Gradle、未启动模拟器、未跑测试**；测试数字来自源码 `@Test` 计数 + `app/build` 已有缓存（见 §8，不称“本轮实测”）。外部资料访问日期均为 2026-12-26。
- 本轮只新增/更新以下文件：新增本文件；更新 [ROADMAP-3.0.md](ROADMAP-3.0.md)（B 阶段拆为 B1–B6，标记 B1 完成）与 [STATE.md](STATE.md)。**未修改业务代码、依赖、资源或测试。** 两个提交：`docs: add design system audit`、`chore: update refactor state`。
- 阅读约定：`ui/...` 是 `app/src/main/java/com/cov/justdiary/ui/...` 的缩写；`:行号` 均用 `nl -ba` / `grep -n` 核对过。原始子调查笔记在 `/tmp/jd-ds-audit/`（临时，不入库）。统计的“代码行口径”会剔除 `import` 与纯注释行，计数默认是**出现次数**；涉及口径处会注明。

---

> **B2–B6 增补（2026-12-27）**：§13 B2 试点、§14 B2 扩展、§15 B3 material3 1.5.0 升级结果、§16 B4 第一批主题 token 基础层、§17 B4 第二批共享组件 / Settings / Search 等值采用（B4 完成）、§18 B5 第一批 D2 共享组件归位、§19 B5 第二批统一 reduce-motion / motion token / bottom sheet API（B5 完成）、§20 B6 第一批无障碍语义与触控目标修复、§21 B6 第二批大字号与高对比修复、§22 B6 第三批性能复测与 B 阶段最终验收（B6 完成并勾选，B 阶段完成，C 未开始）；§1–§12 保持 B1 时点（只读审计）的文字。B2/B3 未改生产业务代码；B4 做 token 与等值采用，未改数值/外观；B5 第一批只移动文件 / 改包声明 / import，第二批只改 reduce 分支、token 和 bottom sheet API；B6 第一批只改触控目标 / 读屏语义 / 测试与文档，第二批只改大字号 / 高对比边界、预览与测试，第三批只做性能复测 / 验收文档，不做视觉改版、不做性能优化。**B1–B6 全部完成，B 阶段完成；B2 CI 接入暂缓、真机验证 pending（按长期约定不阻塞）；C 未开始。**

## 0. 结论摘要

1. **主题入口已经存在，但 MaterialTheme 只接了半边槽位。** `JustDiaryTheme`（`ui/theme/Theme.kt:62-90`）把 动态取色/品牌回落色板、15 角色 M3 排版 + 逐档封顶字体缩放接进 `MaterialTheme`；`MaterialTheme(...)` 只传 `colorScheme` 与 `typography`，**没有传 `shapes`、没有传 `motionScheme`**（`Theme.kt:84-88`）。`MaterialTheme.shapes` 只有 2 个代码引用（`ui/settings/SettingsDialogs.kt:59,109` 的 `extraLarge`）；`MotionScheme` / `motionScheme` / `MaterialExpressiveTheme` 全仓 **0**。当前 pin 的 material3 **1.4.0 里这些 Expressive API 是 `internal`**，要使用 `MaterialTheme.motionScheme` 必须先升 **1.5.0**（§10）。
2. **设计 token 已有雏形，不是从零建设。** `Radius`（8 值）+ `Spacing`（4 值）+ `TypeSize`（18 值）+ `DynamicTypeMetrics` + `EditorTypography` + `LocalIncreasedContrast` + `LocalReduceMotion` 都已存在且有单测。颜色主路径采用度高（`MaterialTheme.colorScheme.*` 246 次 / 28 文件），排版次之（`MaterialTheme.typography.*` 80 次 / 20 文件）；弱的是 间距（`Spacing` 34 次 / 9 文件，而 padding/spacedBy 里还有 137 个 `.dp` 字面量）、形状来源、elevation 和动效。**重点是补全、接线并统一采用，而不是再造一套 token。**
3. **硬编码高度集中：** 代码行口径共 **547 个命中 / 41 个文件（157 个生产 Kotlin 文件）**：`Color` 34、`RoundedCornerShape` 24、`.dp` 415（其中 325 个数字字面量）、Text 26、Motion 25、Easing 14、Elevation 9。**Top 20 文件占 446 / 547（81.5%）**；最高是 `Components.kt` 35、`DiaryReadScreen.kt` 34、`DesignTokens.kt` 34、`FootprintScreen.kt` 33、`DiaryImagePreview.kt` 30（§2）。`.dp` 中包含 token 定义与日历/morph 几何，**不能全部算债**。
4. **动效全部是 call-site 的 tween/spring，没有 M3 motion token。** 24 个 `tween`（22 行 / 7 文件）+ 1 个 `spring`（`MonthFlowPhysics.kt:150-154`，damping 1.14 / stiffness 130），另有 1 个平台 `ValueAnimator`（`DiaryEditText.kt:190-210`，180ms）。首页 morph 为 **600ms + CubicBezier(0.2, 0.75, 0.3, 1.0)**（`CalendarLayout.kt:39,54`，`HomeScreen.kt:225-252`；reduce 时 180ms Linear）；tab 180/120 fade；日记全屏覆盖 260+220 进 / 240 出；图片预览 200/220/180/180；足迹 220/350；翻页 300/220/180。**180ms（9 次）与 220ms（6 次）是事实标准**，无统一 token；`LocalReduceMotion` 只有 5 个读取点、4 类动画受保护，tab 切换、搜索摘要、翻页 settle、spring 等未 gate（§3）。
5. **组件共享面比 `Components.kt` 看起来小。** `ui/components/` 4 文件 / 1131 行 / 15 个 `@Composable`。15 个公共件里只有 **2 个**被 ≥2 个页面包使用：`DiaryCard`（3 页）、`PageHeader`（3 页）；其余 13 个都是单页组件。另有 **3 个跨页组件藏在 `ui/diary/`**：`DiaryImageCard`、`LocationCard`、`MarkerRow`（都被阅读页与首页日面板共用）。全 UI 跨页 Composable 共 **5** 个。高频：`SectionTitle` 7、`DiaryCard` 5、`PageHeader` 4、`locPrecisionLabel` 4、`AnchoredMenuItem` 4；页内最高是 `RowDivider` 9、`FormatButton` 8、`ValueRow` 8、`SettingsCard` 7（§4）。
6. **自适应断点基本集中，但仍有明显旁路与死属性。** `ui/adaptive/AdaptiveLayout.kt` 是页面级分栏/列宽的唯一来源（548.5dp 且 `width > height`；`masterWidth` 260–440；`contentColumn` 660/620/240）。`LocalAdaptiveLayout` 被 8 处读取，`RootScreen.kt:133-150` 与 `AdaptiveLayoutHost` 负责下发。但 **11 处 `BoxWithConstraints`** 仍在页面内自读几何：首页日历自成一套；`FootprintScreen` 完全没接；搜索左栏硬编码 340dp；`EDITING_MAX_WIDTH=620`、`trendHeight`、`footprintListWidth`、`footprintBlockHeight`、`filtersSideBySide` 仅测试引用；`safeTop/safeBottom` 无人读；`docs/landscape-and-foldables.md:8` 的“保留滚动状态”与首页布局变化重置月流有出入（§5）。
7. **页面骨架：** 4 个底栏 tab（Home / Footprint / Search / Settings）+ 叠在上面的全屏日记覆盖路由（阅读 ↔ 编辑瞬切；图片预览、分享面板、A11y/日期等浮层）+ 启动错误页；无 `NavHost`，`RootScreen` 手写状态机。最大 UI 文件：`EditorSpans.kt` 1106、`HomeScreen.kt` 1097、`EditorScreen.kt` 1016、`DiaryReadScreen.kt` 895、`CalendarLayout.kt` 832。最大单个 Composable：`HomeScreen`（约 996 行）。最大改版触碰面：首页日历栈、编辑器栈、`Components.kt`/theme、`RootScreen`、Footprint、Search、Settings（§6）。
8. **无障碍有真实覆盖，但缺口具体且不少。** `contentDescription` 92 token / 88 行 / 24 文件；41 个 `Icon(...)` 全部传了 description（21 个 null 多为装饰）；`semantics` 17 处、`clearAndSetSemantics` 9 处、`stateDescription` 5、`customActions` 3、`role` 8；`MonthA11yTest` 3 个测试 + 47 个 contentDescription 选择器 + 10 个 `hasClickAction` 等语义断言。缺口：待办整行 `toggleable` 无 48dp 下限；格式栏按钮 40/46dp、月格下限 44dp、单图卡 40dp；`LocalIncreasedContrast` 只有 `DiaryCard` 一个消费者；`LocalReduceMotion` 覆盖不全；头部标题无 `heading`；AnchoredMenu 无 paneTitle/焦点语义；`InputPill` 移除无 onClickLabel；足迹固定卡高与大字号有裁切风险（§7）。
9. **测试与预览：`@Preview` 全仓 0；现有 88 suites / 762 个 JVM @Test（缓存全绿）+ 4 类 / 7 个 androidTest；12 个 JVM Compose UI 测试文件 / 54 个 @Test；无任何截图基线。** 唯一像素比较是 `EditReadPixelParityTest`（编辑 vs 阅读同段正文，阈值 8%，不是 golden）。`app/src/test/resources/golden` 只有 3 个数据 JSON。**B2 推荐方案：官方 Compose Preview Screenshot Testing 的 AGP 9.5 test suites 路径 + engine 0.0.1-alpha18**（AGP 9.5.3 满足官方条件；旧的独立 `com.android.compose.screenshot` 插件已退役）；备选 Roborazzi 1.84.0（可交互，但兼容未验证，且必须避开 SDK 37 的 Robolectric PixelCopy 缺陷）。详见 §8。
10. **Material 3 1.4.0 → 1.5.0：** 1.5.0 于 2026-11-18 发布并 stable；当前 BOM 2026.09.00 → material3 1.4.0（与 pin 相同），BOM 2026.11.01 / 2026.12.00 → 1.5.0。**最小升级范围是 `gradle/libs.versions.toml:9` 一行 1.4.0→1.5.0**（BOM 不动；1.5.0 的 `minCompileSdk=37`、`minAGP=9.1.0`、依赖上限均满足当前 37 / 9.5.3 / Compose 1.12.1；**该组合未实际编译**）。1.5.0 把 `MaterialExpressiveTheme` / `MotionScheme` / `Typography.*Emphasized` / 3 个新 shape 角色公开；同时有 Slider 源破坏（未用）、ModalBottomSheet 锚点、NavigationBar 高对比标签、DatePicker/TimePicker 无障碍、chips/ripple 等行为/视觉变化，静态未发现必须改的调用点；风险中。BOM 同步 2026.12.00（Compose 1.13.1）建议另做一步（§10）。
11. **B2 与后续顺序：** 先 B2 视觉/行为基线（material3 1.4.0 上）→ B3 升 material3 1.5.0 → B4 主题 token（此时可直接用 `MaterialTheme(motionScheme=...)` / `MaterialExpressiveTheme`）→ B5 动效与共享组件 → B6 无障碍与性能测量。B1 时点：本轮只完成 B1 审计，不实施 B2–B6（§11）；B2 试点与扩展结果见 §13–§14。
12. **本轮没有修改任何业务代码/依赖/资源/测试，也没有修复任何发现**；所有缺口、死代码、注释漂移都只是记录。

### 0.1 关键数字速览

| 指标 | 值 | 口径 / 位置 |
|---|---:|---|
| 生产 Kotlin 文件 / UI 文件 | 157 / 81（UI 25,450 行） | `app/src/main/java/com/cov/justdiary/**/*.kt`、`ui/**/*.kt` |
| `@Preview` / `PreviewParameter` | 0 / 0 | `app/src` 全量 grep（§8） |
| `@Test`（JVM / androidTest） | 762 / 7 | 源码计数；缓存 88 suites / 762 tests / 0 fail（§8） |
| Compose UI 测试 | 13 文件 / 55 @Test（JVM 12/54 + androidTest 1/1） | §8 |
| 硬编码口径命中 | 547（41 文件）；Top20 446（81.5%） | §2.2 |
| `.dp`（代码） | 415（325 数字字面量 + 90 表达式） | 见 §2.1；含 token 定义与几何 |
| `RoundedCornerShape(` / `MaterialTheme.shapes` | 24 / 2 | §1.4 |
| `tween` / `spring` / `MotionScheme` | 24 / 1 / 0 | §3 |
| `LocalReduceMotion` 真读取点 | 5（4 文件 / 4 类动画） | §1.2、§3.4 |
| `contentDescription` | 92 token / 88 行 / 24 文件 | §7.1 |
| 跨页 Composable（≥2 页） | 5（2 in components + 3 in diary） | §4.2 |
| 自适应断点 | 548.5dp 且宽>高；`contentColumn` 660/240 | §5 |

---

## 1. 主题现状

### 1.1 主题入口与参数

- **唯一生产入口**：`app/src/main/java/com/cov/justdiary/app/MainActivity.kt:107-110` 调用 `JustDiaryTheme(themeMode = state.settings.themeMode, dynamicColor = state.settings.dynamicColor)`；`MainActivity.kt:106` 另用 `isDarkTheme(themeMode)` 算系统栏明暗。
- **唯一定义**：`JustDiaryTheme(themeMode: String = AppSettings.THEME_SYSTEM, dynamicColor: Boolean = true, content: @Composable () -> Unit)`（`ui/theme/Theme.kt:63-67`）。**没有 `shapes`、没有 `motionScheme` 入参**。
- 主题体：`LocalContext` / `LocalDensity.current.fontScale`（`Theme.kt:68-69`）→ `colorScheme` 决策（`:72-78`）→ `CompositionLocalProvider(LocalIncreasedContrast, LocalReduceMotion)`（`:80-83`）→
  ```kotlin
  MaterialTheme(
      colorScheme = colorScheme,
      typography = justDiaryTypography(fontScale),
      content = content,
  )
  ```
  （`Theme.kt:84-88`）。`shapes` 与 `motionScheme` 槽位均未传。
- 唯一测试调用：`app/src/test/java/com/cov/justdiary/ui/diary/EditReadPixelParityTest.kt:92` 的 `JustDiaryTheme(themeMode = "light", dynamicColor = false)`。
- 主题切换不重建 Activity：设置页改完直接由 `state.settings` 驱动重组（`MainActivity.kt:106-113`）；`MainActivity.kt:193-199` 的 `applyWindowAppearance(surface, darkTheme)` 用 `surface.toArgb()` 设窗口底，并按 `darkTheme` 反色状态栏/导航栏图标。`SettingsEffectExecutor.kt:19-20` 的 `ApplyNightMode -> Unit` 是显式 no-op。
- XML 只兜底首帧：`res/values/themes.xml:5-7` 的 `Theme.JustDiary` 只设 `android:windowBackground=@color/window_background`；`res/values/colors.xml:6` `#FDFBFF`、`res/values-night/colors.xml:3` `#101318`。**values-night 只跟系统 night，不跟应用内强制 `themeMode`**；进入 Compose 后由 `applyWindowAppearance` 覆盖（首帧可能不匹配，属静态推断、未实机验证）。
- 设置来源：`themeMode` 默认 `THEME_SYSTEM`（`model/AppSettings.kt:61`）、`dynamicColor` 默认 `true`（`AppSettings.kt:76`）。`themeMode` 可在设置页三选一（`ui/settings/SettingsScreen.kt:428-438`），`dynamicColor` 有真实开关（`SettingsScreen.kt:440-446` → `SettingsViewModel.kt:203`）；`dynamic_color` 不进业务备份（`model/AppSettingsJson.kt:10-11`，`AppSettings.kt:29-33`）。

### 1.2 Color scheme、动态取色、深浅色回退

- 取色链（`Theme.kt:72-78`）：
  - `dynamicColor && SDK_INT >= Build.VERSION_CODES.S` → `dynamicDarkColorScheme(context)` / `dynamicLightColorScheme(context)`；
  - 否则 `darkTheme ? FallbackDarkScheme : FallbackLightScheme`。
- **minSdk=33**（`app/build.gradle.kts:59`）> S(31)，所以 `SDK_INT >= S` 在受支持设备恒真；**fallback 实际只由用户关闭 `dynamicColor` 触发**，不承担 API 兜底。默认 `dynamicColor=true`，多数用户看到的是壁纸色。
- 回落色板：`Theme.kt:38-43` 浅色、`:45-50` 深色，各自只覆写 **4 个角色**：`primary`、`onPrimary`、`primaryContainer`、`onPrimaryContainer`。`ui/theme/Color.kt:18-26` 的 8 个品牌常量（另 `BrandSeed` `Color.kt:10` 目前 0 引用）。**其余 44 个角色是 M3 基线**（material3 1.4.0 `ColorScheme` 共 48 角色，依赖源码）。关闭动态色后，品牌身份只有这 4 个角色承载；`secondaryContainer` 等仍为 M3 基线。
- 代码实际用到的角色约 **18 个**（按 `MaterialTheme.colorScheme.<role>` 243 次访问）：`onSurfaceVariant` 84、`onSurface` 41、`primary` 32、`outlineVariant` 19、`surfaceContainerHigh` 9、`onPrimary` 9、`surfaceContainerLow` 9、`error` 6、`surface` 6、`surfaceContainerHighest` 5、`primaryContainer` 5、`background` 5、`onSecondaryContainer` 4、`onPrimaryContainer` 3、`secondaryContainer` 3、`scrim` 1、`surfaceContainer` 1、`surfaceVariant` 1；`tertiary*` 0 次。没有 `ColorScheme.copy`/自定义扩展。
- `darkThemeFor(themeMode, systemInDark)`：`light → false`、`dark → true`、其余一律 `systemInDark`（`Theme.kt:124-128`）；`isDarkTheme` 是 `isSystemInDarkTheme()` 包装（`:130-132`）。
- **高对比度**：`LocalIncreasedContrast` 定义 `Theme.kt:26`、注入 `:81`（`isHighContrastEnabled`，`:107-113`，`AccessibilityManager.isHighContrastTextEnabled` 优先，退 `Settings.Secure` 的 `high_text_contrast_enabled`）。全 main **只有 1 个消费者**：`ui/components/Components.kt:87` 的 `DiaryCard`，用于描边 1dp `outlineVariant` ↔ 1.5dp `onSurfaceVariant`（`Components.kt:90-95`）。其它卡片、分割线、图表、Canvas 不响应。注：`Theme.kt:23-24` 的 KDoc 写「0.5dp/45% → 1.5dp/90% 并加一圈外描边」，代码只有 1.5dp 描边、无外圈（以代码为准）。
- **减弱动态效果**：`LocalReduceMotion` 定义 `Theme.kt:35`、注入 `:82`（`isReduceMotionEnabled`，读 `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`，`Theme.kt:93-95`）。12 行 grep = 定义 1 + 注入 1 + import 4 + 注释 1 + **真读取 5**（`HomeScreen.kt:209`、`FootprintScreen.kt:141`、`RootScreen.kt:74`、`DiaryImagePreview.kt:98,220`）；实际覆盖 4 类动画（morph、足迹卡片、日记覆盖进出、图片预览）。tab 切换、搜索摘要行、翻页 settle、spring、滚动定位等未 gate（§3.4）。

### 1.3 Typography

- `justDiaryTypography(fontScale)`（`ui/theme/Type.kt:34-75`）：以 `Typography()` 的 **15 个 M3 角色**为基线，逐角色 `scaledRole()`（`:45-56`）用 `DynamicTypeMetrics.effectiveMultiplier(fontSize.value, fontScale)` 重算字号与行高（同一倍率，保持比例；fontScale 非法按 1）。fontScale=1 时与 M3 官方字号一致。
- `DynamicTypeMetrics`（`ui/theme/DesignTokens.kt:184-257`）：设计字号 → Apple 文本样式（`:190-201`）→ 每档封顶 1.35–1.75（`:204-214`）→ `min(ceiling, max(1, fontScale))`（`:224-227`）→ `effectiveSp` 先除掉 Compose 的自动 fontScale（`:235-239`）；日历半速 `calendarMultiplier`/`calendarSp`（`:246-255`）。这是从 iOS 逐字移植的既有约定。
- 内容层 `TypeSize`（`DesignTokens.kt:91-157`）：14 个展示字号 + 4 个编辑器段落字号 + `ladder`。**M3 组件不用它**是明确设计（`DesignTokens.kt:70-90` 的注释回退了首轮把 TypeSize 挂到 M3 角色的做法）。实际 `TypeSize.` 只有 12 次 / 4 文件（`DiaryReadScreen`、`Type`、`CalendarCanvas`、`MonthFlowCanvas`），其中约 9 个值被引用；`pageTitle` 等仅剩 KDoc/测试引用。
- `EditorTypography.textStyleFor`（`Type.kt:103-114`）：`title → headlineMedium`、`heading → titleLarge + FontWeight.Medium`、`quote → bodyMedium`、其余 `bodyLarge`；`designSizeForStyle`（`:117-122`）目前只测试调用。`EditorTypography` 共 13 次 / 5 文件引用。
- 采用度：`MaterialTheme.typography.*` **80 次 / 20 文件**（`bodyMedium` 21、`labelSmall` 17、`bodyLarge` 13 最多）；`fontFamily`/`FontFamily` **0**（全用系统默认）；`LocalDensity.current.fontScale` **21 次 / 12 文件**。
- 绕过 M3 排版的地方：`fontSize =` **22 行代码**（`CalendarCanvas.kt` 7、`DiaryReadScreen.kt` 6、`CalendarDayGrid.kt` 3、`YearMonthMorph.kt` 2 等），**没有裸字号字面量**：大部分直接调 `DynamicTypeMetrics.effectiveSp/calendarSp` 或使用其派生值；`Type.kt:49` 是 M3 缩放器。`.sp` 代码 5 次：`Type.kt:49,53`、`DesignTokens.kt:238,254` 是换算实现；**唯一业务直写**是 `EditorScreen.kt:966` 的 `11.sp.toPx()`（图集角标，绕过逐档上限）。另 `EditorScreen.kt:768,801-802`（16f/14f/11f）、`LocationCard.kt:50`（14f）、`DesignTokens.kt:247`（15f）有与 `TypeSize` 平行的裸设计字号。

### 1.4 Shapes

- **主题未传 `shapes`**：`JustDiaryTheme` 无该参数、`MaterialTheme(...)` 无 `shapes =` 实参（`Theme.kt:63-67,84-88`）；全仓无自定义 `Shapes(` 构造。因此 `MaterialTheme.shapes` 就是 M3 默认：`extraSmall 4 / small 8 / medium 12 / large 16 / extraLarge 28`（material3 1.4.0 `ShapeTokens` 源码）。
- `MaterialTheme.shapes` 代码使用 **仅 2 次 / 1 文件**：`ui/settings/SettingsDialogs.kt:59,109` 的 `shape = MaterialTheme.shapes.extraLarge`（两个 AlertDialog）。
- `RoundedCornerShape` raw 41 行 = **24 个调用点** + 16 import + 1 KDoc（`CalendarDayGrid.kt:517`）。24 个调用点：
  - **14 个用 `Radius.*`**：`Components.kt:88,297`、`DateRangeSheet.kt:175`、`DiaryFormatBar.kt:118`、`DiaryImageCard.kt:115,174`、`DiaryReadScreen.kt:719`、`LocationCard.kt:74`、`FootprintScreen.kt:464,578,591`、`CalendarCanvas.kt:288`、`CalendarDayGrid.kt:518`、`SearchScreen.kt:142`；
  - **2 个具名常量**：`AnchoredMenu.kt:99` → `MenuDefaults.CornerRadius`（4dp）、`BlockMarkers.kt:84` → `BlockGeometry.CheckboxRadius`（2dp）；
  - **8 个数字字面量**：`Components.kt:271`（7dp）、`MonthFlowCanvas.kt:613`（2dp）、`FootprintCards.kt:238`（4dp）、`:291`（5dp）、`:505`（顶部 4dp）、`ShareSheet.kt:252,256`（12dp）、`DiaryImageCard.kt:190`（`RoundedCornerShape(50)` → 胶囊）。
  - 另有 `CircleShape` 13 个调用点（20 raw − 7 import）：头像/圆点/图标容器，属正常用法。
- 与 M3 梯级的对应：`Radius.card 16 ↔ large`、`panel 28 ↔ extraLarge`、`field/image/badge 12 ↔ medium`、`bar 4 ↔ extraSmall`、`hairline 1` 无 M3 对应；**缺 `small=8` 的 Radius 值**。`DesignTokens.kt:13-17` 的注释与 `DesignTokensTest.kt:19-28` 锁定了对齐值。
- **结论**：数值是对的，但「M3 组件走 `MaterialTheme.shapes`」尚未落地（2/24）；`DesignTokens.kt:9` 的注释与代码现状有出入。主题 shapes 接入在 1.4.0 即可做，且默认值完全相同 → 可零视觉变化。

### 1.5 Elevation

| 写法 | 次数 | 位置（值 / 用途） |
|---|---:|---|
| `shadowElevation =` | 5 | `FootprintScreen.kt:594`（拖动时 8.dp）、`Components.kt:299`（`BusyOverlay` 6.dp）、`AnchoredMenu.kt:101`（`MenuDefaults.Elevation` 2.dp）、`DiaryReadScreen.kt:810`（阅读搜索条 2.dp）、`DiaryFormatBar.kt:120`（2.dp） |
| `tonalElevation =` | 2 | `FootprintScreen.kt:593`（拖动 4.dp）、`AnchoredMenu.kt:102`（2.dp） |
| `elevation =` | 2 | `Components.kt:181-182`：`AssistChipDefaults.assistChipElevation(elevation = 1.dp)`（`PillVariant.Elevated`；目前无调用点） |
| `drawShadow` | 0 | — |
| **合计** | **9 次 / 9 行 / 5 文件** | `Components.kt`、`FootprintScreen.kt`、`AnchoredMenu.kt`、`DiaryReadScreen.kt`、`DiaryFormatBar.kt` |

- `Surface(` 16 个调用点中 5 个显式传 elevation，其余 11 个为默认 0；`AlertDialog`/`ModalBottomSheet`/`SnackbarHost`/`TopAppBar` 走各组件 M3 默认。
- **没有全局 elevation token**；只有局部 `MenuDefaults.Elevation: Dp = 2.dp`（`AnchoredMenu.kt:181`）。`Color.kt`/`DesignTokens.kt` 都没有 elevation 定义。显式值是 1/2/4/6/8.dp 的散落字面量。

### 1.6 MotionScheme / Material 3 Expressive 使用

- 全仓（main/test/androidTest）`motionScheme|MotionScheme|MaterialExpressiveTheme|ExpressiveTheme` **0**；`MaterialTheme.motionScheme` 0。
- `gradle/libs.versions.toml:9` `material3 = "1.4.0"`、`:4` `composeBom = "2026.09.00"`；`:39` 单独 pin material3（`:30` 注释“锁定稳定版”）。BOM 2026.09.00 实际也映射 material3 1.4.0。
- **依赖源码核实（1.4.0 sources jar）**：`MotionScheme` 为 `internal interface`（`MotionScheme.kt:42`）、`MaterialExpressiveTheme` 为 `internal fun`（`MaterialTheme.kt:185`）、`MaterialTheme.motionScheme` 为 `internal val`（`MaterialTheme.kt:141`）、公开 `MaterialTheme` 只有 4 参（无 `motionScheme`）。**当前 pin 下 app 代码不可能使用这些 API；不是“尚未采用”而是“不可用”。** 1.5.0 sources 中它们全部变 public（见 §10）。
- 所以「主题已接 motionScheme 吗？」= **没有**；目前全部动效是 call-site 的 `tween`/`spring` 和 M3 组件默认。详见 §3。

### 1.7 主题维度小结

| 维度 | 现状 | 采用度 / 缺口 |
|---|---|---|
| 颜色 | dynamic / fallback / M3 colorScheme；高对比 Local | `colorScheme` 246 引用 / 28 文件；只用 18 角色；fallback 仅 4 角色；高对比仅 1 消费者；无自定义 ColorScheme |
| 排版 | 15 M3 角色 + DynamicTypeMetrics；内容层 TypeSize/EditorTypography | typography 80 引用 / 20 文件；fontFamily 0；22 个 fontSize（多为派生）；1 个裸 sp；TypeSize 仅 4 文件、约 9 值被引用 |
| 形状 | 主题 shapes 未传；Radius 对齐 M3 | `MaterialTheme.shapes` 2 次；Radius 14/24 调用点；8 个数字字面量；无 small=8 |
| 间距 | Spacing 4 值（12/12/48/16） | 34 引用 / 9 文件；padding/spacedBy 还有 137 个 `.dp` 字面量；4 份 16dp 页边距 |
| 高程 | 无 token；9 个显式值 | 1/2/4/6/8dp 散落；M3 默认负责弹层/底表 |
| 动效 | 24 tween + 1 spring；无 MotionScheme | `LocalReduceMotion` 5 读点；180/220 事实标准；morph 600ms 单列；1.4.0 motion API internal |

---

## 2. 硬编码风格

### 2.1 口径与总量

范围：`app/src/main/java/com/cov/justdiary/**/*.kt`（157 文件）。剔除 `import ...` 与纯注释行；**出现次数**，不是去重行数；行内注释不剥离。Top 20 的“总”= Color + Shape + .dp + Text + Motion + Easing + Elev（跨列可重复，如 `RoundedCornerShape(2.dp)` 同时计 Shape 与 .dp；Text 列同线去重，仅 `Type.kt:49` 一处触发）。`Color` 含 Compose 字面量/命名常量与 `android.graphics.Color` 常量/`argb`；`.dp` 含数字字面量与表达式（不含 import）；`fontFamily` 0；`tween` 用 `\btween\s*[<(]`（能覆盖 `tween<Float>`），`spring` 同法；`easing` 单列；elevation 单列。

| 维度 | 代码命中 | 文件 | 说明 / 主要位置 |
|---|---:|---:|---|
| `Color(0x....)` 字面量 | **9** | 1 | 全在 `ui/theme/Color.kt:10,18-21,23-26` = 8 个 fallback + 当前无人引用的 `BrandSeed` |
| 命名 Color 常量（Compose + android） | **25** | — | Compose 17：`Transparent` 10、`Black` 3、`White` 3、`Unspecified` 1；android 8：`WHITE` 4、`TRANSPARENT` 2、`LTGRAY` 1、`argb` 1。多为图片 chrome/透明遮罩/像素断言，见 §2.4 |
| 硬编码颜色常量定义 | 9 | 1 | 全在 `Color.kt`（8 fallback + `BrandSeed`）；另 `data/ShareLayout.kt:309-345,798` 有 **25 个 ARGB long 分享图调色板**（单独合法但独立，未并入主表） |
| `RoundedCornerShape(` | **24** | — | 14 `Radius.*` + 2 命名常量 + 8 数字（§1.4）；raw 41 行 = 24 + 16 import + 1 KDoc |
| `CircleShape` 调用点 | 13 | — | 20 raw − 7 import；头像/圆点/图标容器 |
| `.dp` | **415** | 35 | 325 数字字面量 + 90 表达式；raw 454 次 / 426 行（含 36 import 行 + 3 注释）；其中 token 定义 33、`BlockGeometry` 等几何常量不少（§2.3） |
| `fontSize =` | **22** | 8 | 全为动态/派生值（`CalendarCanvas` 7、`DiaryReadScreen` 6、`CalendarDayGrid` 3、`YearMonthMorph` 2、`MorphTextLayouts` 1、`MonthFlow` 1、`MonthFlowCanvas` 1、`Type` 1） |
| `.sp` | **5**（Text 桶 26） | 3 | `Type.kt:49,53`、`DesignTokens.kt:238,254` 为换算实现；唯一业务直写 `EditorScreen.kt:966` 的 `11.sp` |
| `fontFamily` / `FontFamily` | **0** | — | 全 `app/src` 0 |
| `tween(...)`（含 `tween<Float>`） | **24** | 7 | 22 行；另有 `spring(` 1；合计 Motion 25；详见 §3 |
| `spring(...)` | **1** | 1 | `ui/home/MonthFlowPhysics.kt:150-154` |
| 显式 easing 标识符 | **14** | — | FastOutSlowInEasing 9、FastOutLinearInEasing 2、LinearEasing 2、CubicBezierEasing 1；effective FOSI 19/24（含 tween 默认） |
| Elevation 桶 | **9** | 5 | 见 §1.5 |
| **Top20 总命中** | **446 / 547（81.5%）** | 41 中有命中 | 全量 547 命中分布在 41/157 文件 |

**容易数错的几处（口径修正）**：`grep 'tween('` 会命中 6 行 `between(` / `removedImageSrcsBetween(`，且会漏 3 处 `tween<Float>(`；正确动画调用是 **24**（不是 25——25 = tween 24 + spring 1）。`RoundedCornerShape` 的 41 是 raw 行（含 import/KDoc），代码调用 24。`Color(0x` 是 9 不是 8（含 `BrandSeed`）。`.dp` 的 426 是 raw 行（含 36 import 行 + 3 注释），代码出现 415。`AlertDialog` 曾出现“67 行”的旧数，在 HEAD 无法复现：raw 24 行 / 5 文件，`AlertDialog(` 形态 18 行（14 个直接调用 + 2 个包装调用 + 2 个声明）；`ui/` 内直接调用 13 个，`MainActivity.kt:133` 另有 1 个。

### 2.2 最集中的前 20 个文件

Top 20 按“总命中=Color+Shape+.dp+Text+Motion+Easing+Elev”排序；路径前缀 `app/src/main/java/com/cov/justdiary/` 省略；同分按路径升序。口径与可复现脚本见 §2.6。

| # | 文件 | 总 | Color | Shape | .dp | Text | Motion | Easing | Elev |
|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | `ui/components/Components.kt` | 35 | 1 | 3 | 28 | 0 | 0 | 0 | 3 |
| 2 | `ui/diary/DiaryReadScreen.kt` | 34 | 1 | 1 | 25 | 6 | 0 | 0 | 1 |
| 3 | `ui/theme/DesignTokens.kt` | 34 | 0 | 0 | 32 | 2 | 0 | 0 | 0 |
| 4 | `ui/footprint/FootprintScreen.kt` | 33 | 0 | 3 | 26 | 0 | 2 | 0 | 2 |
| 5 | `ui/diary/DiaryImagePreview.kt` | 30 | 9 | 0 | 5 | 0 | 8 | 8 | 0 |
| 6 | `ui/home/CalendarCanvas.kt` | 27 | 1 | 1 | 18 | 7 | 0 | 0 | 0 |
| 7 | `ui/search/SearchScreen.kt` | 27 | 0 | 1 | 26 | 0 | 0 | 0 | 0 |
| 8 | `ui/diary/EditorScreen.kt` | 26 | 0 | 0 | 25 | 1 | 0 | 0 | 0 |
| 9 | `ui/footprint/FootprintCards.kt` | 24 | 0 | 3 | 21 | 0 | 0 | 0 | 0 |
| 10 | `ui/home/MonthFlowCanvas.kt` | 22 | 0 | 1 | 19 | 1 | 1 | 0 | 0 |
| 11 | `ui/settings/SettingsRows.kt` | 20 | 0 | 0 | 20 | 0 | 0 | 0 | 0 |
| 12 | `ui/home/CalendarDayGrid.kt` | 19 | 0 | 1 | 15 | 3 | 0 | 0 | 0 |
| 13 | `ui/diary/BlockGeometry.kt` | 18 | 0 | 0 | 18 | 0 | 0 | 0 | 0 |
| 14 | `ui/diary/DiaryFormatBar.kt` | 18 | 2 | 1 | 14 | 0 | 0 | 0 | 1 |
| 15 | `ui/components/AnchoredMenu.kt` | 14 | 1 | 1 | 10 | 0 | 0 | 0 | 2 |
| 16 | `ui/components/DateRangeSheet.kt` | 14 | 0 | 1 | 13 | 0 | 0 | 0 | 0 |
| 17 | `ui/home/HomeDayPanel.kt` | 14 | 0 | 0 | 14 | 0 | 0 | 0 | 0 |
| 18 | `ui/home/HomeCalendarLayers.kt` | 13 | 0 | 0 | 11 | 0 | 1 | 1 | 0 |
| 19 | `ui/home/HomeScreen.kt` | 13 | 0 | 0 | 5 | 0 | 4 | 4 | 0 |
| 20 | `ui/diary/DiaryImageCard.kt` | 11 | 0 | 3 | 8 | 0 | 0 | 0 | 0 |

> **并列**：第 20 名 11 分共 3 个文件（`DiaryImageCard.kt`、`YearMonthMorph.kt`、`SettingsScreen.kt`）；表按路径只列第 1 个，另两个同为 11（`YearMonthMorph.kt`：dp 9 + text 2；`SettingsScreen.kt`：dp 11）。Top20 合计 446 / 547。**注意高分 ≠ 全是债**：`DesignTokens.kt` 是 token 源，`CalendarCanvas/CalendarDayGrid/MonthFlowCanvas` 多数是日历几何，`DiaryImagePreview.kt` 的 30 分多是图片预览暗色 chrome（9 个 Color + 8 个 Motion + 8 个 Easing）。

**不含 `.dp` 的排名（前 10）**：`DiaryImagePreview.kt` 25、`DiaryReadScreen.kt` 9、`CalendarCanvas.kt` 9、`Color.kt` 9、`HomeScreen.kt` 8、`Components.kt` 7、`FootprintScreen.kt` 7、`RootScreen.kt` 7、`AnchoredMenu.kt` 4、`DiaryFormatBar.kt` 4（完整 20 名见子调查记录）。不含 dp 的 Top20 合计 117 / 132。

**真正偏“样式面”的高分候选（供 B4 排序参考）**：`Components.kt`、`DiaryReadScreen.kt`、`FootprintScreen.kt`、`SearchScreen.kt`、`SettingsRows.kt`、`FootprintCards.kt`、`EditorScreen.kt`、`DiaryFormatBar.kt`、`AnchoredMenu.kt`、`DateRangeSheet.kt`、`HomeDayPanel.kt`。

### 2.3 `.dp` 分布：哪些是硬编码、哪些是几何/数据驱动

`ui/` 的 415 个 `.dp`（代码）：

| 目录 | .dp 出现 | 其中数字字面量 | 非数字表达式（几何/计算） |
|---|---:|---:|---:|
| `ui/diary` | 114 | 99 | 15 |
| `ui/home` | 104 | 29 | 75 |
| `ui/components` | 53 | 53 | 0 |
| `ui/footprint` | 47 | 47 | 0 |
| `ui/settings` | 36 | 36 | 0 |
| `ui/theme` | 33 | 33 | 0（`Radius`/`Spacing`/`TypeSize` 定义，不是债） |
| `ui/search` | 26 | 26 | 0 |
| `ui/root` | 2 | 2 | 0 |
| **合计** | **415** | **325** | **90** |

- `padding(...)` / `spacedBy(...)` / `PaddingValues(...)` 参数中的 `.dp` 字面量另有 **137 个**（`8dp` 33、`16dp` 16、`12dp` 15、`4dp` 13、`6dp` 11、`10dp` 10、`2dp` 8、`24dp` 7 …）——这是间距 token 的主要落点；`8/12/16` 与 `Spacing` 重合，`6/10/14` 半档广泛存在。
- **不是 spacing token 的东西**：`CalendarLayout.kt` 的几何（`HEADER_H`、`CELL 56/44`、`MIN_CELL_H 44` 等）、`BlockGeometry.kt`、`ReadLayout.kt`、`MonthFlowPhysics.kt`、`AdaptiveLayout.kt:107-120`、`CalendarLayout.kt:746-782`、`ShareLayout.kt` 的 720 固定画布（用 Double，无 `.dp`，另有 25 个 ARGB long 调色板）；组件级度量对象（`MenuDefaults`、`FormatBarMetrics`、`SearchBarMetrics`、`LocationCardMetrics`）保留本地。
- 相同语义值的重复：`16dp` 页边距有 4 份独立定义（`Spacing.page`、`AdaptiveLayout.kt:113 PAGE_PADDING=16f`、`ReadLayout.kt:53 PAGE_PADDING=16.0`、`DiaryReadScreen.kt:884 SearchBarMetrics.PagePadding=16.dp`）。
- 资源：`res` 8 个实际颜色值（`values/colors.xml:6` `#FDFBFF`、`values-night/colors.xml:3` `#101318`、`values/colors.xml:10` `#44B8FF`、`ic_shortcut_*` 的 `#FF2563EB` 重复、通知图标白）；无 `res/anim` / `res/animator`；`themes.xml` 只设 windowBackground。
- `ShareLayout.kt` 的 25 个 ARGB long 调色板是**有意固定的分享图色值**（`ShareLayout.kt:285-289` 注释，`ShareLayoutTest.kt:100-121` 有断言），不跟 dynamic color；3.0 是否把它纳入同一 token 体系需单独拍板（见 §9）。

### 2.4 原始颜色 / 颜色常量位置

- `Color.kt` 9 个字面量：`BrandSeed` `:10`（未用）、`BrandLightPrimary` `:18`、`BrandLightOnPrimary` `:19`、`BrandLightPrimaryContainer` `:20`、`BrandLightOnPrimaryContainer` `:21`、`BrandDarkPrimary` `:23`、`BrandDarkOnPrimary` `:24`、`BrandDarkPrimaryContainer` `:25`、`BrandDarkOnPrimaryContainer` `:26`。
- 命名常量 25 处：Compose 17（`Transparent` 10、`Black` 3、`White` 3、`Unspecified` 1）多为图片预览暗色 chrome/透明遮罩；android 8 多为 `SpannableEncoder`/`EditorSpans`/`ImageShareRenderer` 的绘制色。具体主要位置：`DiaryImagePreview.kt:188,325,359,368,550-552,613`（`Color.Black/White/Transparent`），`DiaryFormatBar.kt:225,303`，`AnchoredMenu.kt:87`，`BlockMarkers.kt:90`，`SpannableEncoder.kt:106-108`（white/transparent/ltgray/argb），`ImageShareRenderer.kt:278`、`EditorSpans.kt:478,855`。多为合理用法，但 `onImage` 固定白/黑是**不随主题**的少数例外。
- alpha 混色 7 处：`Components.kt:292`（scrim 0.32）、`FootprintCards.kt:239`（`primary.copy(alpha=alpha*progress)`）、`:510`（primary 0.55）、`DiaryImageCard.kt:189`（surface 0.82）、`EditorScreen.kt:952`（surface 0.82）、`DiaryTopBar.kt:221`（onSurface 0.38）等——这些是 `LocalJustDiaryColors` 的候选（§9）。
- 测试里：`app/src/test` 有 `android.graphics.Color` 像素断言 60 次 / 7 文件、13 个 `ShareLayout` palette 断言；不是主题硬编码。`androidTest` 无任何上述模式。

### 2.5 token 采用度（有体系，但不均）

| 记号 | 引用次数 | 文件数 | 说明 |
|---|---:|---:|---|
| `MaterialTheme.colorScheme.*` | 246 | 28 | 243 次 `.role` 访问 + 3 次别名；18 个角色 |
| `MaterialTheme.typography.*` | 80 | 20 | 主路径；`bodyMedium` 21、`labelSmall` 17、`bodyLarge` 13 |
| `MaterialTheme.shapes.*` | 2 | 1 | 仅两个 AlertDialog 的 `extraLarge` |
| `Radius.*` | 17 | 11 | 14 个 RoundedCornerShape + 3 个 Canvas 绘制路径 |
| `Spacing.*` | 34 | 9 | 仅 4 值；`SearchScreen` 6、`ShareSheet` 7、`Components` 5、`FootprintScreen` 5 |
| `TypeSize.*` | 12 | 4 | 多数值（18 个中的 9 个）未被代码引用 |
| `DynamicTypeMetrics.*` | 22 | 9 | 缩放主路径采用 |
| `EditorTypography.*` | 13 | 5 | 内容段落→M3 的唯一映射 |
| LocalIncreasedContrast / LocalReduceMotion 读取 | 1 / 5 | 1 / 4 | 覆盖见 §1.2 |

任一内容 token 的文件并集 **24 / 81 UI 文件（约 30%）**、98 次引用；对比 `.dp` 415 次。结论：**颜色与排版主路径采用度高；间距、圆角来源、elevation、动效仍大量 raw 值 + 局部 token 并存，尚未达到“单一来源”**。局部 token 体系（`CalendarLayout`、`BlockGeometry`、`ReadLayout`、`MenuDefaults`、`FormatBarMetrics`、`SearchBarMetrics`、`LocationCardMetrics`、`EditorLayout`、`FootprintLayoutDefaults`、`ShareLayout`）不是坏事，但需在规范中划清“token vs 本地几何”的边界。

### 2.6 复核方法（可复跑）

Top 20 与 547 总命中用以下口径的 Python 脚本（在仓库根执行；逻辑与子报告一致）：

```python
import re, glob, collections
files = sorted(glob.glob('app/src/main/java/com/cov/justdiary/**/*.kt', recursive=True))
RX = {
  'color':  r'Color\(0x[0-9A-Fa-f]{6,8}\)|(?<![\w])(?:android\.graphics\.)?Color\.(?:Transparent|White|Black|Unspecified|WHITE|TRANSPARENT|LTGRAY)\b|android\.graphics\.Color\.argb\b',
  'shape':  r'RoundedCornerShape\(',
  'dp':     r'\.dp\b',
  'motion': r'\btween\s*[<(]|\bspring\s*[<(]',
  'easing': r'\b(?:FastOutSlowInEasing|FastOutLinearInEasing|LinearEasing|CubicBezierEasing)\b',
  'elev':   r'\b(?:shadowElevation|tonalElevation)\s*=|(?<![\w])elevation\s*=',
}
rows = {}
for f in files:
    v = collections.Counter()
    for line in open(f, encoding='utf-8'):
        s = line.strip()
        if s.startswith('import ') or s.startswith('//') or s.startswith('*') or s.startswith('/*'):
            continue
        for c in RX: v[c] += len(re.findall(RX[c], line))
        nf, ns = len(re.findall(r'fontSize\s*=', line)), len(re.findall(r'\.sp\b', line))
        v['text'] += nf + ns - (1 if nf and ns else 0)
    if any(v.values()): rows[f] = v
print(len(files), sum(sum(v.values()) for v in rows.values()))
for f, v in sorted(rows.items(), key=lambda kv: (-sum(kv[1].values()), kv[0]))[:20]:
    print(sum(v.values()), f, dict(v))
```

其它关键复核命令：`grep -rn '@Preview' app/src --include='*.kt' | wc -l` → 0；`grep -rn '@Test' app/src/test --include='*.kt' | wc -l` → 762；`grep -rEo 'RoundedCornerShape\(' ... | wc -l` → 24；`grep -rEo '\btween\s*[<(]' ... | wc -l` → 24；`grep -rEn 'motionScheme|MotionScheme|MaterialExpressiveTheme' app/src --include='*.kt' | wc -l` → 0。完整行级清单见各子报告与下文对应表。

---

## 3. 动效

### 3.1 API 使用总览

范围 `ui/**/*.kt`（代码级计数，已剔除 import/注释）：

| API / 模式 | 调用数 | 位置要点 |
|---|---:|---|
| `tween(...)`（含 `tween<Float>`） | **24 次 / 22 行 / 7 文件** | 明细 §3.3 |
| `spring(...)` | **1** | `ui/home/MonthFlowPhysics.kt:150-154`（damping 1.14 / stiffness 130 / visibilityThreshold 0.5） |
| `Animatable(...)` 构造 | 11 次 / 5 文件 | `HomeScreen.kt:165,166,178`；`HomeCalendarLayers.kt:338`；`MonthFlowPhysics.kt:171`；`DiaryImagePreview.kt:100,164,176,222,301,313` |
| `animateTo(...)` / `snapTo(...)` | 13 行 / 9 | 上列各 Animatable；无 Transition 包装 |
| `animateFloatAsState` | 2 | `MonthFlowCanvas.kt:598`；`FootprintScreen.kt:522` |
| `animateContentSize` | 1 | `FootprintScreen.kt:376-378` |
| `AnimatedVisibility` / `AnimatedContent` | 2 / 1 | `RootScreen.kt:173,151`；`SearchScreen.kt:198` |
| `Crossfade` / `updateTransition` / 无限动画 API | 0 | 无限动画只有 M3 自带 ProgressIndicator |
| `animateColorAsState` / `animateDpAsState` / `animateIntAsState` | 0 | 颜色切换全部瞬切 |
| 平台 `ValueAnimator` | 1 | `DiaryEditText.kt:190-210`：越界回弹 180ms、`DecelerateInterpolator`，受 `ValueAnimator.areAnimatorsEnabled()` 控制 |
| 滚动动画 | 1 | `DiaryReadScreen.kt:182` `animateScrollToItem`（页内搜索命中定位，无显式 spec） |
| 显式 easing | 14 | FastOutSlowInEasing 9、FastOutLinearInEasing 2、LinearEasing 2、CubicBezierEasing 1；其余 tween 用默认 FastOutSlowInEasing → effective FOSI 19/24 |

没有 `androidx.navigation` / `NavHost`（依赖与代码均 0）：导航是 `RootScreen` 的手写状态机。

### 3.2 主要动画（按类别）

#### 首页 morph（`ui/home/`）

- **驱动机制**：`yearProgress` / `weekProgress` 两个 `Animatable<Float>` + `mode` 状态 + `weekMorphing`/`yearMorphing` 布尔（`HomeScreen.kt:156-190`）；可见性由 `mode` 决定、动画只负责过渡（`:89-93`）。没有 `Transition`/physics 框架。
- **规格**：统一 `morphSpec`（`HomeScreen.kt:225-252`）→ **600ms** + `CubicBezierEasing(0.2f,0.75f,0.3f,1f)`（`CalendarLayout.IOS_MORPH_CURVE`，`CalendarLayout.kt:54`；`MORPH_DURATION_MS=600`，`:39`）。「减弱动态效果」→ **180ms `LinearEasing`**（`CalendarLayout.kt:42` 的 `REDUCED_MORPH_DURATION_MS=180`，`HomeScreen.kt:228-231`）；`-slow-morph` → 3000ms Linear（`DebugFlags.kt:30`，`HomeScreen.kt:233-236`）。**注释有漂移**：`CalendarLayout.kt:33-39` 仍写 medium4=400ms，实际 600；`HomeScreen.kt:218-224` 写「M3 long4=600」但实际用的是 iOS cubic，不是 M3 easing。
- **入口**：`setWeekMode(expand)`（`HomeScreen.kt:422-442`）、`openYear()`（`:459-470`）、`backToMonth()`（`:473-492`）、`openMonthFromYear()`（`:502-522`）、`goToday()`（`:530-542`）；`PredictiveBackHandler` 在周/年态回月态（`:553-556`，只 collect 不跟手）。morph 期间禁输入（`:190,658,746,872`）。
- **关键阈值**：年层 alpha `clamp01((p-0.25)/0.75)`（`CalendarLayout.kt:677` ← `HomeCalendarLayers.kt:108-117`）；`monthFlow` 可见 `weekProgress <= 0`（`HomeCalendarNavigation.kt:69-74`）；真实周层接手 `weekProgress >= 1`（`:76-78`）；顶栏文案在 `weekProgress >= 0.5` 切换（`:59-67` → `HomeScreen.kt:1066-1070`，无 AnimatedContent，是瞬切）；月格/标题/日期 alpha 阈值散见 `YearMonthMorph.kt:176,208-211,351-354,415-420` 与 `MonthFlowMorph.kt:206-218,325,353,370-372`。
- **其它首页动画**：年态上下翻年 `settleAnim` = 220ms 落定 / 180ms 取消，FOSI（`HomeScreen.kt:690-697`，常量 `CalendarLayout.kt:758,761`）；周条横向翻周同值（`HomeCalendarLayers.kt:387-394`）；跳月 300ms FOSI（`MonthFlow.kt:262`，`PAGE_SETTLE_DURATION_MS=300`，`CalendarLayout.kt:61`）；月流惯性唯一 `spring`（`MonthFlowPhysics.kt:150-154,197-200`，stiffness 130 / damping 1.14）；右缘滚动条 alpha `tween(180)`（`MonthFlowCanvas.kt:598`），松手 700ms 后隐藏（`:589-596`）。
- **性能观察（静态推断，未 profile）**：`weekProgress.value` 在组合期被读 3 次（`HomeScreen.kt:891,926,1069`），周 morph 期间 `HomeScreen` 主作用域可能每帧重组；年向进度用读取器规避（`:629-630`）。与文件自述 `:183-187` 的“不要在组合期读进度”相矛盾，B4/B6 值得测。

#### 页面转场（导航）

| 切换 | 机制 | 时长 / 缓动 | reduceMotion |
|---|---|---|---|
| 底栏 4 tab | `AnimatedContent(targetState = selected)`（`RootScreen.kt:151-168`） | `fadeIn(tween(180)) togetherWith fadeOut(tween(120))`（`:154`） | **未处理** |
| 进入日记全屏层 | `AnimatedVisibility(visibleState = diaryVisibility)`（`RootScreen.kt:173-196`） | 正常：`slideInHorizontally(tween(260)) + fadeIn(tween(220))`；退出 `slideOutHorizontally(tween(240))`（`:176-182`） | 部分：enter 用 `fadeIn(120)`，exit 仍 `slideOut(120)`（`:175,180`） |
| 阅读 ↔ 编辑 | `DiaryPageScreen.kt:301` / `:376` 条件分支 | **瞬切**（无 AnimatedContent/Crossfade） | — |
| 首页 / 搜索 → 日记 | `openDayKey` → 覆盖路由 | 同上 enter | 同上 |
| 日记页预测性返回 | `PredictiveBackHandler` → `backProgress` → `graphicsLayer` 右移（`DiaryPageScreen.kt:188-203,243-249`） | 跟手，无独立缓动；完成后外层 240ms 退场 | 未处理（外层） |
| 首页年/周态返回 | `PredictiveBackHandler` 只 collect（`HomeScreen.kt:553-556`），走 morph | 交还 morph | 是（morph） |
| 启动错误 ↔ 主界面 | `MainActivity.kt:119-129` 条件 | 瞬切 | — |
| Activity 级 | 单 Activity；无 `overridePendingTransition`、无 `res/anim`；`enableEdgeToEdge()`（`MainActivity.kt:78`） | 无自定义 | — |

#### 对话框 / 浮层

| 浮层 | 入口 | 自定义动效 |
|---|---|---|
| M3 `AlertDialog` | **14 个直接调用**（`ui/` 13 + `MainActivity.kt:133`）：`SettingsDialogs.kt:57,107,127,186,247,334`、`SettingsScreen.kt:244,263,289,332`、`FootprintScreen.kt:437`、`DiaryPageScreen.kt:487,556`、`MainActivity.kt:133` | 无；全为 M3 默认 dialog 动效 |
| M3 `ModalBottomSheet` ×2 | `ShareSheet.kt:89-103`（`sharePanelVisible`）、`DateRangeSheet.kt:65-76`（`showCustomRange`） | 无；两处 `rememberModalBottomSheetState(skipPartiallyExpanded = true)`，M3 默认 |
| M3 `DatePickerDialog` ×1 | `DateRangeSheet.kt:218-231` | 无；M3 默认 |
| 全屏 `Dialog` ×2 | `DiaryImagePreview.kt:127`（单图，**无调用点**）与 `:249`（多图） | **有**：progress 驱动 scale/translation/背景 alpha：打开 220ms FOSI、关闭 200ms FOSI、拖出 180ms FOLI、回弹 180ms FOSI（`:100-125,156-181,222-247,293-318`）；`FullscreenDialogEffect`（`:539-567`）改窗口透明/全屏/系统栏 |
| `AnchoredMenu`（自绘窗口内菜单） | `EditorScreen.kt:584-597`、`:604-657` | **无**：`if (!expanded) return` 瞬现；无淡入/缩放；无 `paneTitle` |
| `BusyOverlay` | `SettingsScreen.kt:210` → `Components.kt:287-315` | 无，条件组合瞬切 |
| `SnackbarHost` ×3 | `HomeScreen.kt:1090`、`DiaryPageScreen.kt:426`、`EditorScreen.kt:660` | M3 默认；`EditorScreen` 有 `SnackbarDuration.Long`（`:287,297,308,319`） |
| `DropdownMenu` / `Popup` | **0** | 有意用 `AnchoredMenu` 代替（`AnchoredMenu.kt:38-66`） |

#### 状态变化

| 位置 | 状态 → 动画 | spec | reduceMotion |
|---|---|---|---|
| `SearchScreen.kt:198-203` | 条件摘要行出现/消失（`AnimatedVisibility`） | 默认 `fadeIn()`/`fadeOut()` | 否 |
| `FootprintScreen.kt:376-378` | 卡片改尺寸/增删（`animateContentSize`） | `tween(if (reduceMotion) 0 else 220)` | 是 |
| `FootprintScreen.kt:522-526` | 卡片首次出现 progress 0→1 | `tween(if (reduceMotion) 0 else 350)` | 是 |
| `MonthFlowCanvas.kt:598` | 拖动/滚动条 alpha | `tween(180)` | 否 |
| `DiaryImagePreview.kt` | 预览展开/关闭/拖拽 | 见 §3.3 | 是 |
| 阅读列表 | 搜索命中 `animateScrollToItem`（`DiaryReadScreen.kt:182`） | 默认 | 否 |
| 编辑区越界回弹 | `ValueAnimator` 180ms Decelerate（`DiaryEditText.kt:190-210`） | 平台 | 只认 `areAnimatorsEnabled`（`:195`） |

**没有显式动画的切换**：阅读↔编辑（瞬切）、`SkeletonRows`（静态骨架，无 shimmer）、`BusyOverlay`（瞬切）、`DiarySearchBarOverlay`（瞬切）、`AnchoredMenu`（瞬切）、Snackbar（M3 默认）、loading/空态（条件切换）；没有 `animateColorAsState`/`animateDpAsState`/`animateIntAsState`。

### 3.3 全部 `tween` / `spring` 调用点（25 个 spec）

`tween` 24 次 + `spring` 1 次；所有 tween 未传 `delayMillis`（0）；默认缓动 = FastOutSlowInEasing。表中“×2”表示单图/多图两份同值调用。

| 位置 | durationMillis | easing | 用途 |
|---|---:|---|---|
| `HomeScreen.kt:228-231` | 180 (`REDUCED_MORPH_DURATION_MS`) | LinearEasing | 减弱动效下的 morph 退化 |
| `HomeScreen.kt:233-236` | 3000 (`DebugFlags.SLOW_MORPH_DURATION_MS`) | LinearEasing | 仅 `-slow-morph` 调试 |
| `HomeScreen.kt:237-250` | 600 (`MORPH_DURATION_MS`) | CubicBezier(0.2,0.75,0.3,1) | 月↔周、年↔月 morph 共用 |
| `HomeScreen.kt:690-697` | 220 / 180 (settle / cancel) | FastOutSlowInEasing | 年态翻年落定 / 取消 |
| `MonthFlow.kt:262` | 300 (`PAGE_SETTLE_DURATION_MS`) | FastOutSlowInEasing | 跳月（今天 / 年历点月 / 无障碍翻月） |
| `MonthFlowCanvas.kt:598` | 180 | default | 滚动条 alpha（0↔0.35） |
| `HomeCalendarLayers.kt:387-394` | 220 / 180 | FastOutSlowInEasing | 周条翻周落定 / 取消 |
| `FootprintScreen.kt:376-378` | 220（reduce 0） | default | `animateContentSize` |
| `FootprintScreen.kt:522-526` | 350（reduce 0） | default | 卡片首次出现 progress |
| `RootScreen.kt:154` | 180 fadeIn + 120 fadeOut | default | tab 交叉淡入淡出（2 个 tween） |
| `RootScreen.kt:175` | 120 | default | 日记层进场（reduce 分支 fade） |
| `RootScreen.kt:176` | 260 slide + 220 fade | default | 日记层进场（正常） |
| `RootScreen.kt:180` | 120 | default | 日记层退场（reduce 分支，仍是 slide） |
| `RootScreen.kt:181` | 240 | default | 日记层退场（正常） |
| `DiaryImagePreview.kt:114` / `:236` | 200 | FastOutSlowInEasing | 单图 / 多图预览关闭 ×2 |
| `DiaryImagePreview.kt:123` / `:245` | 220 | FastOutSlowInEasing | 单图 / 多图预览展开 ×2 |
| `DiaryImagePreview.kt:165` / `:302` | 180 | FastOutLinearInEasing | 下拉过阈值 fly-out ×2 |
| `DiaryImagePreview.kt:177` / `:314` | 180 | FastOutSlowInEasing | 下拉未过阈值回弹 ×2 |
| `MonthFlowPhysics.kt:150-154` | **spring** damping 1.14 / stiffness 130 / visibility 0.5 | — | 月流松手后的惯性滑行 |

另有 1 个非 Compose 动效：`DiaryEditText.kt:190-210`（`ValueAnimator.ofInt`、180ms、`DecelerateInterpolator`、`areAnimatorsEnabled()`）。

### 3.4 时长/缓动重复模式

按“取值分支”聚合（24 个 call-site 中有分支的记两次）：

| 分组 | 次数 | 代表位置 |
|---|---:|---|
| **180ms**（FOSI / default / Linear 混合） | **9** | HomeScreen:228,690；MonthFlowCanvas:598；HomeCalendarLayers:387；RootScreen:154；DiaryImagePreview:165,177,302,314 |
| **220ms**（FOSI / default） | **6** | HomeScreen:690；HomeCalendarLayers:387；FootprintScreen:377；RootScreen:176；DiaryImagePreview:123,245 |
| 200ms FOSI | 2 | DiaryImagePreview:114,236 |
| 120ms default | 3 | RootScreen:154(fadeOut),175,180 |
| 260 / 240 / 300 / 350 / 600 / 3000ms | 各 1 | RootScreen slide、MonthFlow、Footprint、morph、debug |

- **180ms 是全仓最常用时长**，来源有 4 种：`REDUCED_MORPH_DURATION_MS`、`PAGE_CANCEL_MS`、字面量 180、平台 ValueAnimator；无命名 token 可查。
- **220ms + FOSI 是事实上的「页面级小过渡」标准**（6 次 / 5 文件），但 `PAGE_SETTLE_MS=220` 与 `PAGE_SETTLE_DURATION_MS=300` 两个“翻页落定”并存；`tween` 默认与显式 FOSI 混用（19/24 有效 FOSI 中 10 个靠默认）。
- **页面级转场有 4 套数值**：tab 180/120、日记层 260+220→240、图片 220/200、列表翻页 300/220/180；没有统一 motion token（`DesignTokens.kt` 只有 Radius/Spacing/TypeSize）。
- **图片预览单图/多图两份几乎相同的 200/220/180/180 代码**（`DiaryImagePreview.kt:100-125` vs `:222-247`、`:156-181` vs `:293-318`）未抽 helper。
- Reduce Motion 的写法有 3 种：`if (reduceMotion)` 内联、`tween(if (reduceMotion) 0 else …)`、额外叠加 `ValueAnimator.areAnimatorsEnabled()`。
- `LocalReduceMotion` 5 个读取点覆盖 4 类动画（Home morph、Footprint、Root diary、DiaryImagePreview）；**未覆盖**：tab `AnimatedContent`（`RootScreen.kt:151-155`）、Search 摘要行（`SearchScreen.kt:198-203`）、滚动条 alpha（`MonthFlowCanvas.kt:598`）、年态翻年 settle（`HomeScreen.kt:690-697`）、周条 settle（`HomeCalendarLayers.kt:387-394`）、跳月（`MonthFlow.kt:262`）、预测性返回右移（`DiaryPageScreen.kt:243-249`）、列表滚动（`DiaryReadScreen.kt:182`）、`ValueAnimator`（仅认 `areAnimatorsEnabled`）以及所有 M3 默认组件动效。
- **一个依赖层风险（静态推断，待真机）**：Compose UI 1.12.1 的 `WindowRecomposer` 读取 `ANIMATOR_DURATION_SCALE` 生成 `MotionDurationScale`；animation-core 在 scale=0 时把 `playTimeNanos` 直接设到 `durationNanos`。这意味着系统“移除动画”开启时，所有有限动画（包括 `HomeScreen.kt:228-231` 的“180ms 线性”降级）都可能一帧到终点，180ms 降级不一定真能看到。另 `LocalReduceMotion` 只读 `animator_duration_scale`，不看 `transition_animation_scale`/`window_animation_scale`（与现状一致）。
- M3 组件默认动效（NavigationBar 指示器、FilterChip、Switch、AlertDialog、ModalBottomSheet、Snackbar、ProgressIndicator、ripple）由 material3 1.4.0 提供，**时长/缓动不在本仓代码里**；本轮未反查/实测。
- **`MotionScheme` = 0**；`MaterialTheme` 未传 motion；所有动效都是 call-site 字面量。1.4.0 的 motion API 是 internal（§10）。

---

## 4. 组件清单

### 4.1 `ui/components/` 全量（4 文件 / 1131 行 / 15 个 `@Composable`）

文件：`Components.kt` 486、`AnchoredMenu.kt` 185、`AppIcons.kt` 220、`DateRangeSheet.kt` 240。

| 名称 | 定义 | 用途 | main 调用 | 跨页 |
|---|---|---|---:|---|
| `DiaryCard` | `Components.kt:64` | 标准卡：`surfaceContainerLow` + 16dp 圆角 + 1dp 描边（高对比 1.5dp）；支持点击/长按/`contentModifier` | **5**（settings 1、search 1、diary 3） | **是（3 页）** |
| `PageHeader` | `Components.kt:324` | 页头：`headlineMedium` 标题 + 可选 subtitle/trailing；`heightIn(min=hitTarget+16)` | **4**（search 2、footprint 1、settings 1） | **是（3 页）** |
| `SectionTitle` | `Components.kt:365` | 卡片内小节标题（labelLarge，上 12/下 6 padding） | 7（仅 settings） | 否 |
| `AssistPill` | `Components.kt:148` | 顶栏胶囊（M3 AssistChip，`heightIn(min=40)`，触控由 M3 48 撑起） | 3（home） | 否 |
| `InputPill` | `Components.kt:196` | 可移除条件胶囊（M3 InputChip；点 chip 即移除） | 1（search） | 否 |
| `CountBadge` | `Components.kt:224` | 计数徽标（primaryContainer 胶囊） | 3（search） | 否 |
| `SkeletonRows` | `Components.kt:255` | 首屏骨架（14dp 条，静态） | 1（search） | 否 |
| `BusyOverlay` | `Components.kt:287` | 全屏不可取消遮罩（scrim 0.32 + paneTitle） | 1 直接（settings，经 `SettingsDialogs.kt:286` 同名包装） | 否 |
| `IconBadge` | `Components.kt:387` | 40dp 圆底 + 20dp 图标 | 3（settings） | 否 |
| `EmptyState` | `Components.kt:419` | 空态：图标 40 + 文案 + hint + 可选 Button | 3（search） | 否 |
| `locPrecisionLabel` | `Components.kt:471` | 位置精度档位 → 本地化文案（唯一映射） | 4（diary） | 否 |
| `locPrecisionLabelFor` | `Components.kt:475` | 非 Composable 的同一映射（`Context.getString`） | 2（diary） | 否 |
| `AnchoredMenu` | `AnchoredMenu.kt:69` | 同窗口内浮层菜单（无 Popup/Dialog，保 IME/焦点） | 2（diary） | 否 |
| `AnchoredMenuItem` | `AnchoredMenu.kt:114` | 48dp 菜单行；`clickable(onClickLabel=label, role=Button)` + selected | 4（diary） | 否 |
| `DateRangeSheet` | `DateRangeSheet.kt:57` | M3 ModalBottomSheet 自定义日期范围：3 个快选 FilterChip + 起止字段 + 日期选择 | 1（search） | 否 |
| `RangeDayField` | `DateRangeSheet.kt:153`（private） | 只读日期字段 + DatePickerDialog；`heightIn(min=48)` | 2（文件内） | 否 |
| `AppIcons` | `AppIcons.kt:18` | 26 个内联 Material Symbols `ImageVector` 图标表 | 35 引用 / 9 文件 | — |

- `PillVariant.Elevated` 无调用点（所有 `AssistPill` 用 Outlined）；`DiaryImagePreview` 单图 Composable 全仓 0 调用（`DiaryImagePreview.kt:92`）；`DateRangeSheet` 注释写“搜索页与足迹页共用”但实际只有 Search 调用（`DateRangeSheet.kt:45`）；`InputPill`/`SkeletonRows` 的注释也有类似漂移。
- **跨页面包使用的 `ui/components` 公共件只有 2 个**：`DiaryCard`、`PageHeader`；其余 13 个都是单页组件。

### 4.2 跨页复用与高频

**跨页但不在 `ui/components/` 的 3 个（最明确的共享候选）**：

| 组件 | 定义 | diary 调用 | home 调用 | 跨页 |
|---|---|---|---|---:|
| `DiaryImageCard` | `ui/diary/DiaryImageCard.kt:56` | `DiaryReadScreen.kt:669` | `HomeDayPanel.kt:316,338` | 是 |
| `LocationCard` | `ui/diary/LocationCard.kt:60` | `DiaryReadScreen.kt:519` | `HomeDayPanel.kt:334` | 是 |
| `MarkerRow` | `ui/diary/BlockMarkers.kt:41` | `DiaryReadScreen.kt:608,628` | `HomeDayPanel.kt:351` | 是 |

全 UI 跨页 Composable 合计 **5 个**（2 个在 components + 3 个在 diary）。后三者被 `home` 反向 import，注释也写明“阅读态与首页日面板共用”。

**页内高频 Top**：`RowDivider` 9、`FormatButton` 8、`ValueRow` 8、`SettingsCard` 7、`SectionTitle` 7、`DiaryCard` 5、`SwitchRow` 5、`PageHeader` 4、`locPrecisionLabel` 4、`AnchoredMenuItem` 4、`MonthFlowLabel` 4、`VerticalBars` 4、`MarkerRow` 3、`DiaryImageCard` 3、`DiaryColumn` 3、`MonthPinnedHeader` 3、`MenuRow` 3。`ui/` 共约 150 个 `@Composable` 声明；页面包内 130 个（diary 49、home 31、settings 21、footprint 16、search 10、root 3），components 15、theme 3、adaptive 2。

**页面内部可复用 Composable 候选（代表，只建议不抽离）**：

| 组件 | 定义 | 职责 / 现状 | 建议 |
|---|---|---|---|
| `DiaryImageCard` / `LocationCard` / `MarkerRow` | 上表 | 已跨页，但物理位置在 diary | **高**：移到 `ui/components`（仅挪位置，不改行为） |
| `DayEmptyState` | `ui/home/HomeDayPanel.kt:236` | 首页空态（40dp 图标圆 + 文案 + Button）；与共享 `EmptyState` 结构重复 | 中：评估并入 `EmptyState` 的紧凑/带图标变体 |
| `DayBlockCard` | `ui/home/HomeDayPanel.kt:274` | 首页日记片段卡（M3 Card + clickable，非 `DiaryCard`） | 中：卡片外壳重复（D1），替换需核对语义/高度 |
| `FootprintCardSlot` | `ui/footprint/FootprintScreen.kt:505` | 足迹卡片壳（拖拽/尺寸专用） | 低：强耦合，保留 |
| `FormatButton` | `ui/diary/DiaryFormatBar.kt:277` | 40×48 图标按钮 + role/description/selected；`BlockStyleMenuButton` 46×48 | 中：可抽 `A11yIconButton` 模板，但只覆盖纯图标按钮 |
| `SearchResultRow` | `ui/search/SearchScreen.kt:381` | 搜索结果行（DiaryCard + 整行描述） | 中低：如未来复用再上提 |
| `DiaryBlockCard` / `DiaryHeroCard` | `DiaryReadScreen.kt:369` / `:291` | 阅读页页面专用（多选、删除 customActions） | 低：保留 |
| `MonthPinnedHeader` / `DayPanel` | `MonthFlowCanvas.kt:533` / `HomeDayPanel.kt:95` | home 内共享（月标题槽、选中日三态） | 低：与日历几何强耦合，保留 |
| `SettingsCard` / `RowDivider` / `ValueRow` / `SwitchRow` | `SettingsRows.kt:55,70,186,253` | settings 专用 | 低：是 `DiaryCard` 复用正例，保留 |

### 4.3 潜在共享包装候选（按潜在收益排序；**本轮不抽离**）

| # | 模式 | 不同页面的证据 | 潜在收益 | 风险 / 备注 |
|---:|---|---|---|---|
| D2 | 跨页组件散落 diary 包 | `DiaryImageCard.kt:56`、`LocationCard.kt:60`、`BlockMarkers.kt:41`（diary + home） | 高：归属清晰、消除 home→diary 反向依赖、不改行为 | 低：只挪位置/改 import；注意 private 常量（`MarkerCheckbox` 等）一起搬 |
| D1 | 卡片外壳（`surfaceContainerLow` + 16dp 圆角 + 1dp 描边） | `DiaryCard`（`Components.kt:88-95,99-127`）vs `FootprintCardSlot`（`FootprintScreen.kt:563-595`）vs `DayBlockCard`（`HomeDayPanel.kt:287-294`）vs `LocationCard`（`LocationCard.kt:69-77`，12dp） | 高：统一后高对比描边可一起覆盖 | 中：不能直接全换 `DiaryCard`（Footprint 需 height/graphicsLayer，LocationCard 需 12dp + 整卡 clear，DayBlockCard 是 M3 Card）；先抽纯视觉 token/Modifier |
| D3 | 对话框外壳/结果提示 | AlertDialog 调用：`SettingsDialogs.kt:57,107,127,186,247,334`、`SettingsScreen.kt:244,263,289,332`、`DiaryPageScreen.kt:487,556`、`FootprintScreen.kt:437`；`DiaryAlertDialog`（`DiaryPageScreen.kt:478`）、`SettingsAlertDialog`（`SettingsDialogs.kt:300`）两个分发器；重复 `extraLarge` + `surfaceContainerHigh` | 中：减少容器/按钮槽重复 | 中：各站点的按钮与动作顺序有差异，只建议先抽容器 |
| D4 | 空态 | 共享 `EmptyState`（`Components.kt:419`，search 3 处）vs `DayEmptyState`（`HomeDayPanel.kt:236`） | 中：一套“图标+文案+行动” | 低-中：首页空态有“今天才给写入口”和图标圆背景 |
| D5 | 图标按钮的语义模板（role + 文本 + selected + onClickLabel） | `DiaryFormatBar.kt:227-234,291-296`、`DiaryTopBar.kt:145-158`、`CalendarDayGrid.kt:375-393`、`CalendarCanvas.kt:289-300`、`AnchoredMenu.kt:127-128` | 中：减少漏 selected/onClickLabel | 中：日历格语义特殊，不适宜套通用按钮；先覆盖格式栏/顶栏 |
| D6 | 筛选 chip 行 / 条件 pill | `SearchScreen.kt:172-194`、`:531-544`、`DateRangeSheet.kt:83-102` 手写 FilterChip 行；`InputPill`（`Components.kt:196-220`） | 中：可顺手给 DateRangeSheet 加快选滚动 | 低：DateRangeSheet 3 个快选固定不滚动可能是有意设计 |
| D7 | Snackbar 宿主/提示通道 | 3 页各自 `SnackbarHostState` + 3 个 host（`HomeScreen.kt:1090`、`DiaryPageScreen.kt:426`、`EditorScreen.kt:660`）；Editor 4 个 showSnackbar 重复 action | 中：统一动作文案/位置约定 | 低-中：3 处位置有差异理由（分享面板独立窗口） |
| D8 | 星期/月份文案格式化 | `FootprintCards.kt:542-561` 自写 `weekdayLabels/monthLabel` vs home 用 `DateFormats`（`CalendarDayGrid.kt:487-489`、`HomeTopBar.kt:168-180`） | 低-中：locale 统一 | 低：需核对格式差异 |
| D9 | 三套标题栏（PageHeader / HomeTopBar / DiaryTopBar） | 三处职责/视觉明显不同 | 低 | **高：不建议合并**；只统一标题字号 token |
| D10 | 主 CTA「写日记 / 继续写日记」 | `HomeDayPanel.kt:217-220,266-268`、`DiaryReadScreen.kt:247-257` | 低 | 低：资源已共享，布局已一致，不必抽 |

### 4.4 M3 / 基础组件使用格局（`ui/` 调用点数）

`Text` 175、`Icon` 41（全部传 contentDescription，21 null）、`TextButton` 39、`IconButton` 18、`Surface` 15、`AlertDialog` 14（含 MainActivity）/ 13（ui）、`Button` 7、`HorizontalDivider` 7、`OutlinedTextField` 6、`CircularProgressIndicator` 6、`FilterChip` 5、`LinearProgressIndicator` 4、`LazyColumn` 3、`SnackbarHost` 3、`ModalBottomSheet` 2、`Dialog` 2、`Scaffold` 2、`LazyVerticalGrid` 2；`Card` 1、`OutlinedCard` 1、`Switch` 1、`AssistChip` 1、`InputChip` 1、`RadioButton` 1、`TopAppBar` 1、`NavigationBarItem` 1、`DatePicker`/`DatePickerDialog`/`TimePicker` 各 1；`DropdownMenu` 0、`FloatingActionButton` 0、`TabRow` 0、`ListItem` 0。

**格局**：排版/按钮/对话框/输入框已是 M3；**卡片与容器大量是自定义 `Surface`/`Box`**（`Card` 全 UI 只有 1 处）；chip 体系只经两个 components 包装；`DropdownMenu` 被自研窗口内菜单替代（理由见 `AnchoredMenu.kt:38-66`）。自定义容器多，意味着 `MaterialTheme` 的 shape/color token 改造要同时覆盖这些 `Surface`/`Box`，不能只靠换 M3 默认组件。

---

## 5. 自适应布局

### 5.1 集中化的断点 / 公式与消费者

`ui/adaptive/AdaptiveLayout.kt`（172 行）是唯一边界模型：`AdaptiveLayout(width, height, safeLeading/Trailing/Top/Bottom)` + `LocalAdaptiveLayout` + `rememberAdaptiveLayout(width,height)` + `AdaptiveLayoutHost`。

| 成员 | 值 / 公式 | 消费者（main） |
|---|---|---|
| `contentWidth` | `max(0, width - max(0,safeLeading) - max(0,safeTrailing))`（`:52-56`） | 仅类内（`splitsMasterDetail`、`masterWidth`、`footprintListWidth`） |
| `splitsMasterDetail` | `contentWidth >= 548.5f && width > height`（`:64`；常量 `:107`） | `HomeScreen.kt:570`、`SearchScreen.kt:112`、`ShareSheet.kt:332` |
| `masterWidth` | `min(440, max(260, round(contentWidth * 0.46)))`（`:73-74`） | `HomeScreen.kt:574,774` |
| `contentColumn(maxWidth)` | `min(maxWidth, max(240, width - 2*16))`（`:102-103`） | `DiaryReadScreen.kt:171,805`（660）；`EditorScreen.kt:457`（**实际 660**）；`ShareSheet.kt:331`（720） |
| `settingsColumns` | 恒 `1`（`:77`） | `SettingsScreen.kt:388` → `GridCells.Fixed(columns)` |
| `filtersSideBySide` | `= splitsMasterDetail`（`:80`） | **仅测试**（`AdaptiveLayoutTest.kt:117-119`）；Search 直接用 `split` |
| `trendHeight` | 分栏 200 / 单栏 168（`:83,118-119`） | **仅测试** |
| `footprintListWidth` | `min(320, max(240, contentWidth*0.4))`（`:90-91`） | **仅测试** |
| `footprintBlockHeight` | `max(140, min(190, height - 262))`（`:98-99`） | **仅测试** |
| `safeTop` / `safeBottom` | 从 `WindowInsets.safeDrawing` 求（`:140-155`） | 算出但**无人读取** |
| `AdaptiveLayout.Default` | 390 × 844（`:123`） | `LocalAdaptiveLayout` 默认 |
| `AdaptiveLayoutHost` | `BoxWithConstraints` + `rememberAdaptiveLayout` + provide（`:163-172`） | 只 `RootScreen.kt:185`（包 `DiaryPageScreen`）；tabs 不走 Host |

- **集中度好的部分**：页面级“分不分栏”统一走 `splitsMasterDetail`（Home/Search/Share）；正文列宽统一 `contentColumn`（Read/Editor/Share）；设置恒 1 列；`LocalAdaptiveLayout` 8 处读取位点（Home/Search/Settings/Share/Read/Editor）；没有 `LocalConfiguration`/`WindowSizeClass`/`LocalWindowInfo`/`isLandscape` 等第二套断点（全 0 命中）；`RootScreen.kt:133-150` 明确“几何只读一次下发”。
- `ReadLayout.CONTENT_MAX_WIDTH=660`、`AdaptiveLayout.READING_MAX_WIDTH=660` 一致；**`EDITING_MAX_WIDTH=620` 未被 UI 使用**：`EditorScreen.kt:457-458` 传的是 `EditorLayout.CONTENT_MAX_WIDTH = 660f`（`EditorScreen.kt:763`），而 `EditorScreen.kt:456` 注释说“阅读=编辑”实际都 660；`AdaptiveLayout.kt:101,115` 的 620 与注释“编辑 620”是死值。
- `AdaptiveLayoutTest` 13 个 `@Test`：覆盖 548.5 临界（548.4/548.5）、竖屏宽也不分栏、`contentWidth` 扣 insets、masterWidth 260/345/440、详情栏 240、`settingsColumns=1`、`contentColumn` 660/370/240/620、`filtersSideBySide`、足迹 320/280/140/190/168/200；**未覆盖**真实 Compose 布局/方向变化、safeTop/Bottom、Default、Share 720 路径。

### 5.2 旁路 / 页面内自读

- **11 处 `BoxWithConstraints`**：`RootScreen.kt:133`、`HomeScreen.kt:566`、`CalendarCanvas.kt:105`、`ShareSheet.kt:132`、`DiaryImagePreview.kt:149,277,402`、`DiaryImageCard.kt:130`、`DiaryFormatBar.kt:122`、`EditorTextArea.kt:141`、`AdaptiveLayout.kt:168`。
- **首页日历自成一套**：`HomeScreen.kt:566-622` 自读 `maxWidth/maxHeight`，算 `calendarW`（非分栏 `min(availableW, CalendarLayout.CALENDAR_MAX_WIDTH=640)`）、`bandH`、`rowH`、`viewportH`；同时 `LocalAdaptiveLayout.current` 用于 `split`。两者坐标系不同（Scaffold 内容区 vs 根窗口）。
- **Footprint 未接 `AdaptiveLayout`**：`FootprintScreen.kt:285,326-328` 用 `widthIn(max=720.dp)`、`GridCells.Fixed(4)`；全文件 0 个 `LocalAdaptiveLayout`。为它准备的 `trendHeight`/`footprintListWidth`/`footprintBlockHeight` 均只测试引用。文档 `docs/landscape-and-foldables.md:7` 的“足迹居中四列”与实际相符，但与 `AdaptiveLayout` 的属性无关。
- **搜索**：判定用共享 `split`，但左栏硬编码 `.width(340.dp)`（`SearchScreen.kt:334`）；`filtersSideBySide` 未用。
- **矮窗口密度**：`CalendarLayout.kt:589-601` 的 `resolveDensity(availableHeight, rows, wantsLunar)` 有 `>=60 → Month+农历`、`>=38 → Month 无农历`、否则 `WeekStrip` 三档；但只有 `.showLunar` 被消费（`HomeScreen.kt:595-599`），`DensityKind.WeekStrip` 无任何生产调用（测试注释 `CalendarLayoutTest.kt:235-251` 也点名）→ 矮到放不下月格时不会真的回退周条。
- **合理的局部测量**：ShareSheet 的高度、DiaryImagePreview 的拖拽/Zoom 视口、DiaryImageCard 图卡宽、DiaryFormatBar 横向滚动宽度、EditorTextArea 的宽度等（依赖父容器尺寸，不是断点）；不建议一律收进 `AdaptiveLayout`。
- **Insets 第二套**：`DiaryPageScreen.kt:253`、`StartupErrorScreen.kt:46` 直接 `WindowInsets.safeDrawing`；`DiaryTopBar.kt:81` 置零；`safeTop/safeBottom` 在 AdaptiveLayout 中未用。

### 5.3 Manifest、文档与测试

- `AndroidManifest.xml`：**未锁方向**（`screenOrientation` 0 命中）；`<activity>`（`:41-48`）`android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden"`（`:47`），`windowSoftInputMode="adjustResize"`（`:48`），`enableOnBackInvokedCallback="true"`（`:21`）；单 Activity、`enableEdgeToEdge()`（`MainActivity.kt:78`）。旋转不重建 Activity，靠 Compose 重组。
- `docs/landscape-and-foldables.md`（10 行）：`:3` 不按机型、`:5` 首页仅横向且够宽才分栏、`:6` 搜索同条件、`:7` 足迹居中四列/阅读设置单列、`:8` **窗口变化保留选中日期、搜索条件、编辑内容和滚动状态**、`:10` 指向 `AdaptiveLayout.kt`。
- **与代码的差**：`HomeScreen.kt:646-655` 进入分栏时强制回月态（有意的产品行为，注释说明）；`MonthFlow.kt:246-250` 在布局/行高变化时把月流重置回当月静止位（`resetKey = flowLayout`）→ `:8` 的“滚动状态保留”过宽。`SearchScreen.kt:302` 的 LazyColumn 无显式 `rememberLazyListState`，split 分支切换（`:330-377`）是否保留滚动未实测。`filtersSideBySide`、`EDITING_MAX_WIDTH` 等死值见 §5.1。

**结论**：**断点（分不分栏/列宽）已集中**，但“所有窗口几何都经 `AdaptiveLayout`”尚未成立：首页日历几何、Footprint、Search 左栏、`BoxWithConstraints` 局部测量都是旁路；且 `AdaptiveLayout` 有 5 个仅测试引用的属性（`filtersSideBySide`、`trendHeight`、`footprintListWidth`、`footprintBlockHeight`、`EDITING_MAX_WIDTH`）与 2 个未用 safe 边。B4 设计规范需要先清理/接线这些，否则每屏改版都会再分叉。

---

## 6. 页面地图

### 6.1 导航骨架

```
MainActivity:119-129   startupError != null ? StartupErrorScreen : RootScreen
RootScreen:136-148     Scaffold + NavigationBar + AppTab.entries (Home/Footprint/Search/Settings)
  └─ AnimatedContent(selected, fade 180/120) (151-168) → TabContent (209-312)
       Home     → HomeScreen (RootScreen:230)       HomeViewModel
       Footprint→ FootprintScreen (:264)            FootprintViewModel
       Search   → SearchScreen (:290)               SearchViewModel
       Settings → SettingsScreen (:310)             SettingsViewModel
RootScreen:173-196     AnimatedVisibility 覆盖路由 → DiaryPageScreen (:186)
  ├─ 阅读/多选 → DiaryReadScreen (DiaryPageScreen:301-375)
  ├─ 编辑     → EditorScreen (DiaryPageScreen:376-415)
  ├─ 图片     → DiaryImageGalleryPreview (DiaryReadScreen:674-686 / EditorScreen:691-704)
  ├─ 分享     → ShareSheet (DiaryPageScreen:438-452)
  ├─ 弹窗     → DiaryAlertDialog (DiaryPageScreen:454-465,478-573)
  └─ 页内搜索 → DiarySearchBarOverlay (DiaryPageScreen:365-374,797)
```

无 `NavHost`；`AppTab.kt:21-29` 枚举 4 个 tab；`selectedName` 是 `rememberSaveable`（`RootScreen.kt:67-68`）；日记页用 `openDayKey` / `lastOpenDayKey`（`:82-84`）+ `diaryVisibility: MutableTransitionState`（`:88-91`）；tabs 留在组合树内（`:171-172`）。阅读 ↔ 编辑是 `DiaryPageScreen.kt:301,376` 的 `if` 分支，**瞬切**。

### 6.2 页面清单与主文件

| 页面/层 | 入口 | 状态来源 | 主要文件（行数） |
|---|---|---|---|
| 启动错误页 | `MainActivity.kt:121-126` → `ui/root/StartupErrorScreen.kt:34-91` | `SettingsViewModel.state.startupError` | `StartupErrorScreen.kt` 91 |
| 首页 | `RootScreen.kt:230` → `ui/home/HomeScreen.kt:102-1097` | `HomeViewModel.State`；本地 `monthKey/selectedKey/mode`（`HomeScreen.kt:141-143`） | `HomeScreen.kt` 1097、`YearMonthMorph.kt` 757、`CalendarLayout.kt` 832、`MonthFlowCanvas.kt` 615、`CalendarDayGrid.kt` 518、`MonthFlow.kt` 482、`HomeCalendarLayers.kt` 463、`HomeDayPanel.kt` 419、`MonthFlowMorph.kt` 378、`MonthFlowGeometry.kt` 368、`CalendarCanvas.kt` 308、`MonthFlowPhysics.kt` 234、`HomeViewModel.kt` 194、`HomeTopBar.kt` 180、`HomeMorphLayers.kt` 109 |
| 足迹 | `RootScreen.kt:264` → `ui/footprint/FootprintScreen.kt:123-451` | `FootprintViewModel.State` | `FootprintScreen.kt` 703、`FootprintCards.kt` 568、`FootprintViewModel.kt` 140 |
| 搜索 | `RootScreen.kt:290` → `ui/search/SearchScreen.kt:89-378` | `SearchViewModel.State` | `SearchScreen.kt` 546、`SearchViewModel.kt` 231、`DateRangeSheet.kt` 240 |
| 设置 | `RootScreen.kt:310` → `ui/settings/SettingsScreen.kt:69-313` + `SettingsBody`（`:373-646`） | `SettingsViewModel.state`（与 MainActivity 同实例） | `SettingsScreen.kt` 646、`SettingsDialogs.kt` 344、`SettingsViewModel.kt` 327、`SettingsRows.kt` 306、`SettingsUpdateController.kt` 129 |
| 日记宿主 | `RootScreen.kt:186` → `DiaryPageScreen.kt:66-467` | `DiaryPageViewModel.state`（`DiaryPageState.kt`）；每页独立 ViewModelStore | `DiaryPageScreen.kt` 619、`DiaryPageViewModel.kt` 586、`DiaryPageState.kt` 136 |
| 日记阅读态 | `DiaryPageScreen.kt:301,303` → `DiaryReadScreen.kt:136-262` | 同上（`isRead` 或 `selectMode`） | `DiaryReadScreen.kt` 895、`ReadLayout.kt` 386、`DiaryTopBar.kt` 246 |
| 日记编辑态 | `DiaryPageScreen.kt:376-377` → `EditorScreen.kt:134-706` | `EditorTextState`（556）、`EditorActions`（`EditorScreen.kt:724-760`） | `EditorSpans.kt` 1106、`EditorScreen.kt` 1016、`DiaryEditText.kt` 567、`EditorTextState.kt` 556、`EditorModel.kt` 388、`EditorTextArea.kt` 371、`DiaryFormatBar.kt` 373 |
| 图片预览 | `DiaryReadScreen.kt:661-686` / `EditorScreen.kt:691-704` → `DiaryImagePreview.kt:212-379` | 本地 `previewOrigin`/`imagePreview` | `DiaryImagePreview.kt` 616、`DiaryImageCard.kt` 222 |
| 分享 | `DiaryPageScreen.kt:438-452` → `ShareSheet.kt:77-104` | `DiaryPageState.sharePanelVisible` 等 | `ShareSheet.kt` 351、`data/ShareLayout.kt` 895、`service/ImageShareRenderer.kt` 384 |
| 搜索时间范围 | `SearchScreen.kt:114-123` → `DateRangeSheet.kt:57-140` | 本地 `showCustomRange` | `DateRangeSheet.kt` 240 |

### 6.3 体积最大的 UI 文件 / 区块

**全 UI Kotlin 文件行数 Top 20（81 文件 / 25,450 行）**：

| # | 文件 | 行 | # | 文件 | 行 |
|---:|---|---:|---:|---|---:|
| 1 | `ui/diary/EditorSpans.kt` | 1106 | 11 | `ui/home/MonthFlowCanvas.kt` | 615 |
| 2 | `ui/home/HomeScreen.kt` | 1097 | 12 | `ui/diary/DiaryPageViewModel.kt` | 586 |
| 3 | `ui/diary/EditorScreen.kt` | 1016 | 13 | `ui/footprint/FootprintCards.kt` | 568 |
| 4 | `ui/diary/DiaryReadScreen.kt` | 895 | 14 | `ui/diary/DiaryEditText.kt` | 567 |
| 5 | `ui/home/CalendarLayout.kt` | 832 | 15 | `ui/diary/EditorTextState.kt` | 556 |
| 6 | `ui/home/YearMonthMorph.kt` | 757 | 16 | `ui/search/SearchScreen.kt` | 546 |
| 7 | `ui/footprint/FootprintScreen.kt` | 703 | 17 | `ui/home/CalendarDayGrid.kt` | 518 |
| 8 | `ui/settings/SettingsScreen.kt` | 646 | 18 | `ui/components/Components.kt` | 486 |
| 9 | `ui/diary/DiaryPageScreen.kt` | 619 | 19 | `ui/home/MonthFlow.kt` | 482 |
| 10 | `ui/diary/DiaryImagePreview.kt` | 616 | 20 | `ui/home/HomeCalendarLayers.kt` | 463 |

分包：diary 37 文件 11,600 行；home 18 文件 7,267；settings 9 文件 2,105；footprint 3 文件 1,411；components 4 文件 1,131；search 2 文件 777；theme 4 文件 555；root 3 文件 432；adaptive 1 文件 172。

**最大的单个 Composable（按函数范围粗算，含注释）**：`HomeScreen`（`HomeScreen.kt:102-1097`，约 996 行）、`YearMonthMorph`（`:69-437`，约 369）、`MonthFlow`（`:192-477`，约 286）、`SettingsBody`（`SettingsScreen.kt:373-646`，约 274）、`MonthWeekMorph`（`MonthFlowMorph.kt:120-378`，约 260）、`YearCanvas`（`CalendarCanvas.kt:53-305`，约 253）、`SettingsScreen`（`:69-313`，约 245）、`DiaryImageGalleryPreview`（`DiaryImagePreview.kt:212-379`，168）、`CalendarDayCell`（`CalendarDayGrid.kt:305-455`，150）、`WeekStrip`（`HomeCalendarLayers.kt:306-453`，147）、`RootScreen`（138）、`DayPanel`（133）、`FootprintCardSlot`（128）。`EditorSpans.kt` 不是 composable，而是 1106 行的 Span/Drawable 家族。

**自绘/自定义绘制区域**：年历整屏 Canvas（`CalendarCanvas.kt:53-305`，`drawText` :129/148/187/249）；月流 BlockCanvas（`MonthFlowCanvas.kt:271,329`）与 A11y 层、标题槽、滚动条；`CalendarDayGrid` / `YearMonthMorph` / `MonthFlowMorph` 的逐帧 `drawText`；编辑器 `EditorSpans`（`canvas.drawText` :880/1068）+ `DiaryEditText`（AppCompatEditText）+ `EditorTextArea`（AndroidView）；分享长图（`ImageShareRenderer.kt` + `ShareLayout.kt`）；足迹 resize handle Canvas（`FootprintScreen.kt:691`）。图表不是 Canvas：`FootprintCards.VerticalBars` 是 Compose Box。**B4 的 token/主题不能只覆盖 M3 组件，还必须覆盖这些自绘颜色/几何/字号。**

### 6.4 3.0 改版最可能触碰的文件（建议排序）

排序依据：视觉面积、硬编码密度、跨页复用、动效/布局复杂度。

| 序 | 文件（行数） | 理由 |
|---:|---|---|
| 1 | `ui/home/HomeScreen.kt`（1097） | 视觉面积最大；三态状态机 + 手势 + 分栏 + 全部图层；周 morph 组合期读 progress 有性能风险（§3.2） |
| 2 | `ui/home/YearMonthMorph.kt`（757）+ `MonthFlowMorph.kt`（378） | 两套自绘 morph（逐帧 drawText/Canvas）；进度曲线散在函数里 |
| 3 | `ui/home/CalendarLayout.kt`（832） | 所有月历几何/阈值/时长常量的单一计算文件（`MORPH_DURATION_MS:39`、`IOS_MORPH_CURVE:54`、`DragPagerMath:743-806`、`resolveDensity:589-601`） |
| 4 | 首页渲染栈：`MonthFlowCanvas`（615）、`MonthFlow`（482）、`MonthFlowPhysics`（234）、`MonthFlowGeometry`（368）、`CalendarCanvas`（308）、`CalendarDayGrid`（518）、`HomeCalendarLayers`（463）、`HomeDayPanel`（419）、`HomeTopBar`（180） | 自绘/硬编码 dp/手势物理最密；morph 依赖逐像素一致 |
| 5 | 编辑器栈：`EditorSpans`（1106）+ `EditorScreen`（1016）+ `EditorTextState`（556）+ `DiaryEditText`（567）+ `EditorTextArea`（371）+ `EditorModel`（388）+ `DiaryFormatBar`（373） | 最大最硬的子系统：Span/自定义 Drawable + AppCompatEditText + 180ms 平台回弹；改字号/间距/主题风险最高 |
| 6 | `ui/diary/DiaryReadScreen.kt`（895）+ `ReadLayout.kt`（386） | 阅读态 895 行、`fontSize=` 6 处最多；`drawBehind` 高亮；列宽经 `contentColumn`（660 与文档的 620 冲突需先对齐） |
| 7 | `ui/footprint/FootprintScreen.kt`（703）+ `FootprintCards.kt`（568） | 26dp 硬编码 + 拖拽/改尺寸 + 自绘手柄；AdaptiveLayout 未接入；固定卡高与字号 |
| 8 | `ui/components/Components.kt`（486）+ `ui/theme/DesignTokens.kt`（271）+ `Theme.kt`（132）+ `Type.kt`（126） | 跨页复用面最大、token 入口；motion token 应落这里；无预览、无 motionScheme |
| 9 | `ui/root/RootScreen.kt`（312）+ `AppTab.kt`（29） | 导航壳/转场/自适应 provider；tab fade 与日记层 enter/exit 只在此 |
| 10 | `ui/search/SearchScreen.kt`（546）+ `DateRangeSheet.kt`（240） | 唯一用 `splitsMasterDetail` 自绘左栏（340dp）+ 唯一 `AnimatedVisibility` 摘要行 + 时间范围底表 |
| 11 | `ui/settings/SettingsScreen.kt`（646）+ `SettingsRows.kt`（306）+ `SettingsDialogs.kt`（344） | 6 个 AlertDialog builder + 行组件；共享 Components 的消费者；无自绘/无动效，低风险 |
| 12 | `ui/diary/DiaryImagePreview.kt`（616）+ `ShareSheet.kt`（351） | 自绘 Dialog 动效最完整（200/220/180）+ 两个入口；单图函数是死代码 |
| 13 | `ui/adaptive/AdaptiveLayout.kt`（172） | 断点单一来源；先清死属性/620 不一致，否则每处改版都会再造分叉 |

**B3/B4 试点建议（仅建议，不实施）**：**设置页**（`SettingsScreen` + `SettingsRows` + `SettingsDialogs` + components）→ **搜索页**（`SearchScreen` + `DateRangeSheet`）。两者无 Canvas/大动效，能覆盖 token/字色/圆角/组件/列表/卡片/对话框/空态/分栏/底表/日期弹层；**不要拿首页或编辑器做首个试点**（自绘/动效/布局复杂度最高，回归面最大）。

---

## 7. 无障碍现状（只记录，不修复）

### 7.1 `contentDescription`

- **总量**：`contentDescription` **92 个 token / 88 行 / 24 文件**（4 行各 2 token：`Components.kt:404,439`、`DiaryImagePreview.kt:192,427`）。88 行拆分：`= null` **22**、`= stringResource(...)` **3**、字符串字面量 **3**、变量/表达式 **38**、import 13、注释/KDoc 5、参数声明 4。
- **41 个 `Icon(...)` 调用全部传了 `contentDescription`**：null 21、表达式 18、stringResource 2。**没有“Icon 漏传”**；`contentDescription` 计数不是缺失数。21 个 null 多为装饰（箭头/选中圈/父级已描述）。
- 主要分布：`DiaryTopBar.kt` 11、`SearchScreen.kt` 7、`Components.kt` 7、`FootprintScreen.kt` 6、`DiaryImagePreview.kt` 6、`EditorCardAccessibilityHelper.kt` 6、`DiaryFormatBar.kt` 6、`SettingsRows.kt` 5、`DiaryReadScreen.kt` 5、`CalendarDayGrid.kt` 4、`HomeTopBar.kt` 4、`ShareSheet.kt` 3、`LocationCard.kt` 3、其余 11 文件 15。
- **可疑缺口（静态）**：
  1. `InputPill`：`Close` 图标 `contentDescription=null`（`Components.kt:209`），chip 点击回调是 `onRemove` 但**没有 `onClickLabel`**（`:201-203`）→ TalkBack 只读条件文本，不知道点它会移除；对照 `AnchoredMenuItem` 有 `onClickLabel=label`（`AnchoredMenu.kt:127`）。
  2. `AnchoredMenu` 的透明全屏 scrim 可点但无 `onClickLabel`，菜单无 `paneTitle`/模态语义（`AnchoredMenu.kt:84-93`）；对照 `BusyOverlay` 有 `paneTitle`（`Components.kt:293`）。
  3. `DateRangeSheet` 的 `OutlinedCard(onClick)` 日期字段无 contentDescription/onClickLabel（`DateRangeSheet.kt:165-181`）；上方 label 是独立 Text → 可能只读日期不读“开始/结束日期”。
  4. `DiaryCard` 的 `onLongClick` 分支没有 `onLongClickLabel`（`Components.kt:99`），“长按进入多选”无动作提示（有编辑/删除 customActions 兜底）。
  5. `DiaryImagePreview` 的缩放/双击/拖动为 pointer-only（`:430-449` 起），无缩放/重置 customAction；关闭按钮有 description。
  6. `HomeDayPanel.DayBlockCard` 的 `.clickable` 无 `onClickLabel`（`HomeDayPanel.kt:290`）。
  7. `ValueRow` 仅在 `actionLabel != null` 时设置组合 contentDescription（`SettingsRows.kt:216-218`）；其中中文全角逗号 `"，"` 写死（i18n 瑕疵）。
  8. 年历标题/干支生肖/星期栏是 Canvas 文本（`CalendarCanvas.kt:117-166`），**无独立语义节点**；只有 12 张月卡有语义 Box（`:278-301`）。

### 7.2 语义标记

| API / 字段 | 计数（main） | 关键位置 |
|---|---:|---|
| `.semantics(...)` | 17（10 尾随 lambda + 7 带参） | `AnchoredMenu.kt:128`、`Components.kt:293`、`DiaryFormatBar.kt:228,292`、`DiaryReadScreen.kt:299,398`、`DiaryTopBar.kt:147,203`、`ShareSheet.kt:258`、`FootprintScreen.kt:489`、`CalendarCanvas.kt:296`、`HomeCalendarLayers.kt:443`、`HomeScreen.kt:722`、`HomeTopBar.kt:80,95`、`MonthFlow.kt:385`、`SettingsRows.kt:216` |
| `clearAndSetSemantics` | 9 | `LocationCard.kt:73`、`FootprintScreen.kt:415,584,688`、`CalendarDayGrid.kt:389`、`HomeCalendarLayers.kt:445`、`MonthFlowMorph.kt:190`、`YearMonthMorph.kt:160`、`SearchScreen.kt:408` |
| `paneTitle` | 1 | `Components.kt:293`（仅 `BusyOverlay`） |
| `stateDescription` | 5 | `DiaryFormatBar.kt:232`、`FootprintScreen.kt:587`、`CalendarCanvas.kt:298`、`CalendarDayGrid.kt:391`、`HomeTopBar.kt:97` |
| `customActions` | 3 | `HomeScreen.kt:723`（6 个方向动作）、`FootprintScreen.kt:588`、`DiaryReadScreen.kt:401`（编辑/删除） |
| `role =` | 8 | `AnchoredMenu.kt:127`、`DiaryFormatBar.kt:229,293`、`DiaryReadScreen.kt:631`、`CalendarCanvas.kt:292`、`CalendarDayGrid.kt:379`、`SettingsDialogs.kt:69`、`SettingsRows.kt:269` |
| `selected =`（语义块） | 6 | `AnchoredMenu.kt:128`、`CalendarDayGrid.kt:392`、`DiaryReadScreen.kt:399`、`DiaryFormatBar.kt:233,295`、`DiaryTopBar.kt:147` |
| `onClickLabel` | 5 | `AnchoredMenu.kt:127`、`DiaryFormatBar.kt:227,291`、`DiaryImageCard.kt:103,164` |
| `mergeDescendants` | 3 | `CalendarCanvas.kt:296`、`DiaryReadScreen.kt:299,398` |
| `heading` / `liveRegion` / `testTag`(main) | 0 / 0 / 0 | Snackbar 的 liveRegion 依赖 M3 默认（未实测） |
| `toggleable` / `selectable` | 2 / 1 | `DiaryReadScreen.kt:631`（Checkbox）、`SettingsRows.kt:265`（Switch）、`SettingsDialogs.kt:69`（RadioButton） |

**已有覆盖亮点**：
- **日历**：`CalendarDayCell` 用 `clickable(role=Button)` + `clearAndSetSemantics { contentDescription = "$dateLabel · $stateLabel"; stateDescription; selected }`（`CalendarDayGrid.kt:375-393`）；月流仅在无障碍开启时叠 `CalendarDayA11yLayer`（`MonthFlowCanvas.kt:293,303-306,396-406`），开 30 节点 / 关 0 / 仅可见行 7，有 `MonthA11yTest.kt:80-121` 断言；周条有周标签（`HomeCalendarLayers.kt:443,460-463`）；年历 12 张月卡各有整卡语义（`CalendarCanvas.kt:278-301`）；`HomeScreen.kt:722-731` 有 6 个 customActions。
- **编辑器**：`EditorCardAccessibilityHelper : ExploreByTouchHelper`（`EditorCardAccessibilityHelper.kt:17-21`）给 `DiaryEditText` 生成虚拟子节点（地点卡、图片卡、点击/长按/切精度/卡片动作）；`EditorTextArea.kt:205-209` 用 `ViewCompat.setAccessibilityDelegate` 挂上；`EditorSpans.kt` 自身无 semantics（依赖 helper）。
- **阅读页**：Hero 卡 `mergeDescendants`（`DiaryReadScreen.kt:299`）；条目卡 selected + customActions（`:398-407`）；待办 `toggleable(role=Checkbox)`（`:631`）；图片卡/全屏图 description + onClickLabel（`DiaryImageCard.kt:92-116,153-175`；`DiaryImagePreview.kt:603`）；`LocationCard` 整卡 `clearAndSetSemantics`（`LocationCard.kt:67-73`）。
- **搜索/足迹/设置**：搜索整行一条描述（`SearchScreen.kt:391-408`）；足迹 6 种卡整体摘要 + 编辑态 customActions（`FootprintScreen.kt:531-561,584-590`）且图表的语义由父卡接管；设置整行 toggleable/value 语义 + `Switch(onCheckedChange=null)` 防双焦点（`SettingsRows.kt:265-296`）。
- **过渡层**：`MonthWeekMorph`/`YearMonthMorph` 整体 `clearAndSetSemantics {}`（`MonthFlowMorph.kt:190`、`YearMonthMorph.kt:160`），月流隐藏时 `hideFromAccessibility()`（`MonthFlow.kt:385`）——过渡期无节点，交班后恢复。

### 7.3 触控目标

- **自定义手势点 16 处**：`clickable` 12、`combinedClickable` 1、`toggleable` 2、`selectable` 1（另有 `pointerInput` 手势，不计）。**业务代码从未调用 `minimumInteractiveComponentSize` / `LocalMinimumInteractiveComponentSize`**（只有 3 处注释），依赖 M3 组件默认（IconButton/TextButton/Button/chips 等会给 48dp）与自写尺寸。
- 显式 ≥48dp：`heightIn(min=48)` 4 处（`SettingsDialogs.kt:68`、`FootprintScreen.kt:475`、`SearchScreen.kt:406`、`DateRangeSheet.kt:180`）；`size(48)` 1 处（`FootprintScreen.kt:660`）；`Spacing.hitTarget` 2 处（`HomeDayPanel.kt:128`、`Components.kt:337`）。自定义 16 个点里源码可见保护约 7 处 + 2 处自然 ≥48。
- **可能 <48dp 的点击目标**：
  - **高**：阅读页待办整行 `toggleable`——`MarkerRow` 只是 `Row(fillMaxWidth)`，无 `heightIn(min=48)`/垂直 padding（`DiaryReadScreen.kt:628-632`、`BlockMarkers.kt:50-53`）；单行正文约 24sp 行高。
  - **中**：`FormatButton` 40×48、`BlockStyleMenuButton` 46×48（`DiaryFormatBar.kt:220-224,286-296,330-336`；注释已说明是“一行放得下 vs 48dp”的有意取舍）；月历日格最小行高 44dp（`CalendarLayout.kt:168`，`:454-469`）；单图卡最小高 40dp（`ReadLayout.kt:32`、`DiaryImageCard.kt:110-116`）。
  - 低/未定：年历月卡、`DayBlockCard`、`DiaryCard(onLongClick)` 由内容撑高，无显式下限。
- 未实测：所有尺寸来自 dp 常量/布局推导，未用设备/`getUnclippedBoundsInRoot` 量；无触控尺寸断言。

### 7.4 字体缩放

- 机制：`DynamicTypeMetrics`（`DesignTokens.kt:184-257`）+ `justDiaryTypography(fontScale)`（`Type.kt:46-74`）+ `Theme.kt:69,86` 注入；日历半速 `calendarSp`（上限 1.35–1.75）。`DynamicTypeMetrics.*` 在 theme 外 21 个调用点；`LocalDensity.current.fontScale` 14 处；`TypeSize` 经 `effectiveSp` 读取的只有 `display`、`cardTitle`、`meta`、`caption`、`rowTitle` 等少数值。**自绘文本大多确实随 fontScale 缩放**（日历/月流/年历/morph 都走 `calendarSp` 或 `effectiveSp`）。
- 显式 `maxLines` 20 行、`overflow = TextOverflow` 13、`softWrap` 2；`basicMarquee` 0、`autoSize` 0。分享长图（`ShareLayout.kt:126-133`）字号固定，是导出位图，**有意不缩放**。
- **明显风险点（静态，未渲染验证）**：
  1. **足迹固定卡高**：`SHORT_CARD_HEIGHT=140.dp` / `TALL_CARD_HEIGHT=292.dp`（`FootprintScreen.kt:100-103,566`），整个 `ui/footprint` 包 0 处 `fontScale`；`OverviewCard` 5 个 `StatCell` 同排 + `maxLines=1` 省略（`FootprintCards.kt:162-178,529-531`）；注释 `:324-326` 已承认大字号会挤压。
  2. **紧凑月标题槽固定 34dp**（`HomeScreen.kt:587` → `COMPACT_MONTH_TITLE_H`，`CalendarLayout.kt:78`）装 32sp→44.8sp 的 `display` 标题（`MonthFlowCanvas.kt:557-571`）；分栏 34dp 高风险裁切；`CalendarWeekdayHeader` 固定 30/26dp（`CalendarDayGrid.kt:490-511`）。
  3. **顶栏胶囊**：`AssistPill` `heightIn(min=40)` 无 maxLines（`Components.kt:169-186`）；`HomeTopBar` 几何按 64dp 预算（`HomeScreen.kt:583-584`），长高后与日历可能重叠（未验证）。
  4. `DateRangeSheet` 3 个 `FilterChip` 固定 Row 无滚动（`:83-102`）；`DiaryTopBar` 64dp 固定；`EditorScreen.kt:966` 11sp 角标绕过上限。
  5. `CalendarDayGrid` 日号 `maxLines=1, TextOverflow.Clip` + 固定行高；`MonthFlowLayoutTest.kt:182-184` 只断言 fontScale=2 时行高变大，没有渲染裁切断言。
- **现有测试**：`DynamicTypeMetricsTest` 15 个算术断言；`MonthFlowLayoutTest` fontScale=2 行高；**没有** 在 fontScale≠1 下渲染 Compose 的测试/截图。

### 7.5 其他与测试覆盖

- `LocalReduceMotion`、`LocalIncreasedContrast` 覆盖见 §1.2/§3.4：reduce 只有 5 读点、高对比只 1 个消费者。
- **测试中的无障碍断言**：`onNodeWithContentDescription` 40 + `onAllNodesWithContentDescription` 7 = 47 选择器；`hasClickAction` 10；`assertIsSelected` 8；`SemanticsActions.CustomActions` 2（`DiaryReadScreenTest.kt:102`、`FootprintScreenTest.kt:141`）；`testTag` 3（仅 PageHeaderTest 布局）；`stateDescription`/`Role.` 语义断言 0。专门测试 `MonthA11yTest.kt` 3 个（开 30 节点 / 关 0 / 可见行 7）；`DiaryFormatBarTest`、`DiaryReadScreenTest`、`FootprintScreenTest`、`ShareSheetTest` 也有大量语义断言。
- **测试空白**：无触控尺寸断言、无大字号渲染/裁切断言、无 TalkBack 真机朗读/焦点顺序、无对比度测量；`heading` 语义 0。

### 7.6 已有覆盖 / 明显缺口

**已有覆盖**：日历逐日可访问节点 + 月流 A11y 层 + MonthA11yTest；年历月卡语义 + 首页 6 个 customActions；编辑器虚拟节点 helper；阅读页合并语义/selected/customActions/待办 toggleable/图片描述；搜索整行描述；足迹整卡摘要 + 编辑动作；设置整行语义 + 防双焦点；`clearAndSetSemantics` 9 处防重复；`stateDescription` 5、`selected` 6、`onClickLabel` 5；字号统一入口与逐档封顶及测试；`LocalReduceMotion` 4 类覆盖；语义断言网络较密。

**明显缺口 / 待真机确认**：① 待办整行触控高度（高）；格式栏 40/46、月格 44、单图 40；② `AnchoredMenu` 浮层缺 paneTitle/焦点约束，scrim 无标签；③ `InputPill` 移除无 onClickLabel、`DateRangeSheet` 日期字段无标签关联；④ 长按多选 / 图片缩放手势无等价读屏动作；⑤ `heading` 0、`liveRegion` 0（依赖 M3 默认）；⑥ 高对比只覆盖 `DiaryCard`；⑦ reduce-motion 空间未覆盖；⑧ 大字号风险（足迹固定卡高、34dp 月标题、顶栏、DateRangeSheet chip 行、64dp 顶栏）；⑨ 年历标题/生肖/星期栏无独立语义；⑩ 无触控尺寸/大字号渲染断言；⑪ `SettingsRows.kt:217` 固定中文逗号；⑫ 可能重复朗读（HomeTopBar 父 description + chip label；需 TalkBack 验证）。

**限制**：全部静态；未运行 app/TalkBack/UIAutomator/触控测量/大字号渲染；M3 默认 48dp 与 Snackbar liveRegion 来自 1.4.0 依赖源码、未实测。数字为源码字面量，不含 M3/Android View 内建语义。

---

## 8. 测试与预览现状、B2 截图基线方案

### 8.1 预览与测试工具现状

- **`@Preview` 全仓 0**：`app/src`（main/test/androidTest）与整仓 `grep -rn '@Preview'` 均 0；`PreviewParameter` 0；`androidx.compose.ui.tooling` import 0；没有 `app/src/screenshotTest` 源集。
- 依赖存在但空转：`app/build.gradle.kts:158` 有 `implementation(libs.androidx.compose.ui.tooling.preview)`；`:162` `debugImplementation(ui-tooling)`；`:163` 与 `:181` `ui-test-manifest`；`:175-177`、`:179-185` 是 JVM / androidTest 的 Compose 测试依赖。`ui-tooling-preview` 当前没有任何被它注解的 composable。
- `gradle.properties`、`libs.versions.toml`、`app/build.gradle.kts`、`.github/workflows/android.yml` 均无 screenshot 配置/task/flag；`gradle/libs.versions.toml:31-40` 是 Compose 依赖定义，`:39` 是 material3 pin。
- 不存在 Roborazzi/Paparazzi/PixelCopy 痕迹（全仓 grep 0）；`app/src/test/resources/golden/` 只有 **3 个数据 JSON**（`editor.json`、`location.json`、`stored.json`，ContentFormat 的数据契约 golden，`ContentFormatTest.kt:11-19`），**不是 UI 截图**；无 PNG/JPG 测试图（10 张 png 全是 mipmap 启动图标）。

### 8.2 现有测试数量与 UI 覆盖

- 源码 `@Test`：`app/src/test` **88 文件 / 762**；`app/src/androidTest` **4 文件 / 7**；合计 92 / 769。
- 本机缓存（只读解析，**不是本轮重跑**）：`app/build/test-results/testDebugUnitTest/` 有 **88 个 XML = 88 suites / 762 tests / 0 failures / 0 errors / 0 skipped**（mtime 2026-12-26 20:59）；`app/build/outputs/androidTest-results/connected/debug/` 缓存 **4 suites / 7 tests / 0 failures**（mtime 20:05，AVD Pixel_10_Pro / API 37）。与 STATE 的 A1 记录（88/762）一致；缓存 XML 无 HEAD 字段，不能证明恰由 9fd1c9a 产生。
- **Compose UI 测试 13 文件 / 55 @Test** = JVM Robolectric 12 文件 / 54 个（全部 `@RunWith(RobolectricTestRunner::class)`）+ androidTest 1 文件 / 1 个（`MainActivityInstrumentedTest`，`createAndroidComposeRule`）。JVM 12 个类：

| 测试类 | @Test | 覆盖 |
|---|---:|---|
| `ui/diary/DiaryReadScreenTest.kt` | 12 | 点卡进编辑/长按多选；块语义节点 + 编辑/删除 customActions；todo 切换；hero/地点合并描述；搜索命中；选择态 |
| `ui/diary/DiaryFormatBarTest.kt` | 10 | 9 个按钮顺序/禁用/居中/菜单/active/整栏禁用 |
| `ui/footprint/FootprintScreenTest.kt` | 8 | 默认卡、整卡摘要、编辑态、拖拽 customActions、长按重排、尺寸手柄、隐藏卡恢复 |
| `ui/diary/ShareSheetTest.kt` | 7 | share 面板/预览边界/动作/文件名/纯文本 |
| `ui/home/HomeDayPanelTest.kt` | 5 | 继续写→阅读、按钮位置、空日/往日/加载态 |
| `ui/diary/DiarySearchBarKeyboardTest.kt` | 3 | IME 搜索收键盘、next/prev、搜索后仍可聚焦 |
| `ui/home/MonthA11yTest.kt` | 3 | 无障碍开 30 节点/关 0/可见行 7 |
| `ui/diary/DiaryDraftLifecycleTest.kt` | 2 | ON_STOP 同步草稿、返回先 flush |
| `ui/components/PageHeaderTest.kt` | 1 | 尾部 48dp 动作不改变标题位置 |
| `ui/home/MonthBlockWindowTest.kt` | 1 | 挂载窗口移动时只有新块重组 |
| `ui/search/SearchScreenTest.kt` | 1 | 关键词/时间条件/日计数 |
| `ui/diary/EditReadPixelParityTest.kt` | 1 | 编辑 vs 阅读同段正文逐像素一致性 |

- **androidTest 4 类 / 7**：`LaunchIntentInstrumentedTest` 3（深链/快捷方式）、`MainActivityInstrumentedTest` 1（启动到首页 tab）、`DiaryRepositoryInstrumentedTest` 2（SQLite 往返/删除）、`EditorDraftStoreInstrumentedTest` 1（草稿存取）。只有 1 个设备端 Compose UI 测试；无视觉/尺寸/字号/无障碍断言。
- 断言主要是语义节点：`onNodeWithText` 56、`onNodeWithContentDescription` 40、`assertIsDisplayed` 22、`performClick` 38、`fetchSemanticsNode` 9、`performSemanticsAction` 2 等。
- **唯一像素比较**：`EditReadPixelParityTest.kt`（`@Config(sdk=[35], qualifiers="w411dp-h891dp-mdpi")` + `@GraphicsMode(NATIVE)`，`:43-44`）用 `captureToImage().asAndroidBitmap()`（`:126`）取阅读态，再用真实 Canvas 画编辑态，±1px 找最小差异后断言不同像素比例 **≤ 8%**（`:171`，每通道容差 ≤8）。这是“两种渲染器的 parity 断言”，**没有 golden 图片、没有落盘基线、不比较历史版本**。
- 其它非 Compose 像素探针（`EditorQuoteRenderTest`、`EditorMarkerRenderTest`、`EditorImageRenderTest` 等）用 Robolectric NATIVE 真绘制断言；布局/几何单测有 `AdaptiveLayoutTest` 13、`ReadLayoutTest` 18、`CalendarLayoutTest` 15、`MonthFlowLayoutTest` 19 等；字体数学有 `DynamicTypeMetricsTest` 15。**全部 46 个 Robolectric 类均为 `@Config(sdk=[35])`；仅 2 类设 `w411dp-h891dp-mdpi` 限定符，其余吃默认屏。** 没有 fontScale≠1 的 Compose 渲染测试，也没有横屏/分栏渲染测试。

### 8.3 现有覆盖缺口（用数据说话）

| 缺口 | 证据 |
|---|---|
| 无 preview / 无 screenshot 源集 | `@Preview` 0、`PreviewParameter` 0、`androidx.compose.ui.tooling` import 0；`ui-tooling-preview` 声明但未用 |
| 无截图基线 | 0 张 golden PNG；`golden/` 只有 3 个数据 JSON；Roborazzi/Paparazzi/screenshot 痕迹 0；无 screenshot task |
| 只有 1 个像素断言 | `EditReadPixelParityTest` 1/762；仅正文单段、无样式、编辑 vs 阅读；不是版本间回归 |
| 无多尺寸 UI 回归 | 46 个 Robolectric 类全部 sdk 35；仅 2 类设限定符；横屏/分栏/折叠屏未渲染 |
| 无 fontScale 视觉回归 | fontScale 仅算术测试（DynamicTypeMetrics 15、MonthFlowLayout 1）；无 Compose 渲染/裁切断言 |
| 设备端 UI 很薄 | androidTest 7 个里只有 1 个 Compose UI；CI 是 API 35 Pixel 6 单机 |
| 无真实无障碍断言 | 语义树断言有（47 contentDescription 选择器等），无 TalkBack/对比度/触控尺寸/稿读 |
| 无动画/转场/交互后截图 | 无帧/录屏基线；无弹层/IME 截图；`DiaryDraftLifecycleTest` 等是语义/生命周期断言 |
| 无主题/对比度视觉覆盖 | `ThemeModeTest` 3、`DesignTokensTest` 4 是数值；dark / 高对比 / dynamic color 未渲染断言 |

### 8.4 官方 Compose 截图测试在 AGP 9.5.3 下是否可用

**结论：可用，但要用 AGP 9.5 的 test suites 集成，不是旧的独立插件；仍为 Experimental alpha，且本项目需从 0 个 preview 开始。**

- 旧独立插件 `com.android.compose.screenshot` 已退役：最高 0.0.1-alpha16（Google Maven `lastUpdated=2026-07-27`）；官方旧文档页首说明不再维护，推荐改用 AGP test suites；alpha17 起停止发布独立插件。**不要按旧文档加 `com.android.compose.screenshot`。**
- 官方路径要求（[Screenshot testing with test suites](https://developer.android.com/studio/preview/compose-screenshot-testing-with-testsuites)）：AGP **≥9.5.0-alpha03**；Compose Screenshot Engine **≥0.0.1-alpha16**（最新 **0.0.1-alpha18**，Google Maven 2026-12-14）；JDK 17+；Compose 已启用（项目用 Kotlin Compose 插件，`app/build.gradle.kts:6`）；Android Studio Rabbit 1 Canary 4+ 仅影响 IDE 集成（CLI 任务不需要）。文档明说 Experimental，DSL/API 可变。
- **本项目适配**：AGP **9.5.3**（`libs.versions.toml:2`）、Gradle 9.7.1、JDK 17、compileSdk 37、Kotlin 2.4.20 —— 全满足官方要求；本机 `gradle-api-9.5.3.jar` 里确有 `com.android.build.api.dsl.ScreenshotTestSuite` 与 `TestOptions.getScreenshotTests()`。
- **两个 flag 都要开**（已读 AGP 9.5.3 源码确认默认 false；缺 `testSuiteSupport` 会直接报错）：
  ```properties
  # gradle.properties
  android.experimental.enableScreenshotTest=true
  android.experimental.testSuiteSupport=true
  ```
- **DSL / 源集 / 任务**（官方文档；文档示例 engine 仍写 alpha16，可以 pin 到最新 alpha18）：
  ```kotlin
  android {
      testOptions {
          screenshotTests.create("screenshotTest") {
              engineVersion = "0.0.1-alpha18"
              targetVariants.add("debug")
              dependencies {
                  implementation(libs.androidx.compose.ui.tooling)   // 已有
                  implementation("com.android.tools.screenshot:screenshot-validation-api:0.0.1-alpha18")
              }
          }
      }
  }
  ```
  源集 `app/src/screenshotTest/kotlin/`；composable 标 `@PreviewTest`（`com.android.tools.screenshot.PreviewTest`）+ `@Preview`。更新基线任务 `update{Variant}{SuiteName}{Target}TestSuite`，校验任务 `test{Variant}{SuiteName}{Target}TestSuite`；参考图目录按文档公式 `{module}/src/{suiteName}{Target}{Variant}/reference/`；报告 `build/reports/tests/{taskName}/index.html`（含 Missing / Size Mismatch / Pixel Mismatch 分类）。
- **未验证 / 需试点**：本机无 screenshot 产物缓存、未跑过该组合（AGP 9.5.3 + engine 0.0.1-alpha18 + Compose 1.12.1 + Kotlin 2.4.20）；精确任务名/参考目录拼写需以 `./gradlew tasks` 实际为准；CI 时长、PNG 体积未测；第三方资料称 alpha17+ 要 AGP 9.5.1+（官方 with-testsuites 页写 9.5.0-alpha03+，9.5.3 两者都满足）。alpha17+ 在截图前会执行 Layoutlib callbacks（`LaunchedEffect`、focus、animations、popups），基线可能随 engine 版本变。

### 8.5 B2 的两个可选方案

#### 方案 A（推荐）：官方 Compose Preview Screenshot Testing（AGP 9.5 test suites + screenshot engine 0.0.1-alpha18）

- **机制**：AGP host-side test suite 用 Layoutlib 渲染 `@PreviewTest` 的 composable 成 PNG，与 `reference/` 逐像素比较；不跑模拟器；HTML diff 报告。
- **要改（本轮不做）**：`gradle.properties` 加 2 个 flag；`libs.versions.toml` 加 screenshot version + `screenshot-validation-api`（不需要新 Gradle plugin id）；`app/build.gradle.kts` 加 `testOptions.screenshotTests` 块（约 10 行）；新增 `app/src/screenshotTest/kotlin/...` 的 preview 测试文件；首次 `update…TestSuite` 生成 baseline PNG 并提交；CI 加 step。新增/改文件约 4–5 个 + N 张 PNG。
- **成本**：preview 从 0 → 6–10 个屏/状态（建议先 1–2 个试点再扩；light/dark + 1–2 个 fontScale/宽度；需要给每个屏构造假状态，避开 ViewModel/真实 IO/Context 依赖的纯渲染 composable）；CI 时间未实测（host-side，无模拟器，估计比 instrumentation 便宜）；基线维护用 `update…` 重录，engine 升级可能批量改基线。
- **风险**：alpha 耦合（engine 0.0.1-alpha18 + AGP 9.5.3，DSL 可变；升 AGP 可能要重录）；Layoutlib 与真机渲染有差异（字体/阴影/insets/dynamic color）；**不支持交互驱动**（只能改 `@Preview` 参数/状态；不能点按/动画/IME/TalkBack）；dynamic color 必须固定（用 `dynamicColor=false`）；`@PreviewTest` 对 CompositionLocal/ViewModel 有约束，需要试点。
- **AGP 9.5.3 结论**：按官方条件**支持**（AGP≥9.5.0-alpha03、engine≥alpha16、JDK17、Compose 开启、本机 API jar 有 DSL）；唯一硬缺口是未实跑。

#### 方案 B（备选）：Roborazzi 1.84.0（JVM Robolectric 截图，可交互）

- **机制**：Gradle 插件 `io.github.takahirom.roborazzi` + 既有 Robolectric/Compose TestRule；在 `@GraphicsMode(NATIVE)` 的 JVM 测试里 `captureRoboImage(...)`；`recordRoborazziDebug` / `verifyRoborazziDebug` 三态；支持 `performClick` 后截图、多窗口/弹窗、GIF/视频（实验）、a11y legend（实验）。
- **版本/兼容**：Maven Central 最新 **1.84.0**（2026-12-25，`lastUpdated=20261225035323`）；1.56.0 release note 有 “Added AGP 9.0 compatibility”；**没有** 找到 AGP 9.5.3 / Kotlin 2.4.20 / Compose 1.12.1 的明确兼容声明 → **未验证**。Robolectric **4.17 + SDK 37 有 PixelCopy 陈旧帧/后续截图空白**（robolectric#11392、Roborazzi#912 仍 open）；项目 46 个 Robolectric 类全用 **sdk 35**，现有 `EditReadPixelParityTest` 的 sdk35 + NATIVE + `captureToImage` 是现成路径，截图测试也必须固定在 sdk35、不要用 37。
- **要改（本轮不做）**：root `build.gradle.kts` + catalog 加插件（1.84.0）；`app/build.gradle.kts` 加 plugin 与 3 个 test 依赖（roborazzi / roborazzi-compose / roborazzi-junit-rule）；新 `app/src/test/.../screenshot/` 测试（`@Config(sdk=[35], qualifiers="w411dp-h891dp-mdpi")` + `@GraphicsMode(NATIVE)` + `createComposeRule` + `captureRoboImage`）；决定 golden 入库目录（`roborazzi { outputDir.set(...) }` 或逐调用路径）；CI 用 verify；首次 record 入库 golden。
- **成本**：新 Gradle 插件 + 3 个 test 依赖 + 2–3 处构建文件 + N 个测试/golden；可复用现有 12 个 Compose 类/54 个用例的交互前置；初始 N 可能 ≥ 官方方案（能覆盖 light/dark/fontScale/交互后状态）；CI 时间未实测，随截图数增长；升级/选项变化可能需要重录（历史 1.78 PNG 重写等）。
- **风险**：**兼容未验证**（只有 AGP 9.0 声明）；Robolectric SDK37 已知缺陷（必须 sdk35）；Robolectric native Skia 与真机渲染也有差异；动画需控 mainClock、弹窗/多窗口需专门处理；Gradle 9 并发有已知注意事项；第三方维护跟随社区；PNG 入库体积。
- **AGP 9.5.3 结论**：**未验证**，无公开反证；需 1 个 capture 冒烟。

#### 未占 A/B 名额

- **设备端 `captureToImage` / instrumentation 截图**：现有 `EditReadPixelParityTest` 已验证 Robolectric 的 API 可用；设备端需模拟器（CI 有 API35 Pixel 6 job）、无 golden 机制、慢、不稳定；适合作为真机抽查，不宜做主方案。
- **Paparazzi**：Maven Central 最新 2.0.0-alpha06（2026-12-18），仍 alpha、不支持交互；不推荐再引入第三套。

### 8.6 B2 推荐与落地条件

> **推荐方案 A：官方 Compose Preview Screenshot Testing（AGP 9.5 test suites + engine 0.0.1-alpha18）。**

理由：AGP 9.5.3 在官方支持窗口，本机 API 已有 `screenshotTests` DSL，不引入第三方插件；项目 `@Preview` 为 0，任何方案都要先写 preview，官方直接把 `@PreviewTest` 当测试，初始成本最低；host-side Layoutlib 无需模拟器，diff 报告成熟；`ui 1.12.1`、compileSdk 37、JDK 17、Gradle 9.7.1 全部满足，唯一 alpha 风险可先小试点+pin 控制。

**落地条件（缺一即改选 B 或先试点）**：
1. B2 的验收目标是**静态视觉基线**（light/dark + 1–2 个 fontScale/宽度），不含交互后状态/动画/TalkBack。
2. 先在 1.4.0 上用 **1–2 个 `@PreviewTest`** 试点：`update…TestSuite` → 提交 → `test…TestSuite` 稳定复现；再扩到 6–10 个，建议覆盖 DiaryRead / HomeDayPanel / DiaryFormatBar / Footprint / Search / Settings / ShareSheet 内容。
3. 固定 `engineVersion=0.0.1-alpha18`；升级 engine 按“重录基线”处理；CI 先作为**非阻断** step 观察时长，再决定是否阻断。
4. 若试点发现渲染与真机/预期差异过大、alpha 故障阻塞，或需要**交互后截图 / 动画帧 / 无障碍图例** → 切方案 B（Roborazzi 1.84.0，先做 sdk35 capture 冒烟），并接受兼容未验证与更多维护成本。
5. high contrast / reduce motion / dynamic color / 交互态：预览无法穷尽；由 B6 真机抽检或 Roborazzi 后补（不在 B2 的静态基线里假称覆盖）。

**执行顺序**：B2 先把基线建在 material3 1.4.0 上（当前 88 suites / 762 tests + 7 androidTest 也作为行为基线记录）→ 再做 B3 升级 → 用 B2 基线看升级 diff。不要在没有基线时直接升 1.5.0 或换 token。

> **B2 结果（2026-12-26）**：方案 A 已在本项目跑通，并在原有 2 张 smoke 基础上扩展为 12 张静态基线（4 类真实区块 + fontScale 1.5 + 840×420 宽屏）；详见 §13–§14。**B2 状态：静态基线完成，CI 接入暂缓。**

---

## 9. Token 建议（建议命名，非 M3 API）

> 权威来源：**material3 1.4.0 与 1.5.0 的 sources/API 已核实（§10）**。下文中 `JustDiary*` / `LocalJustDiaryColors` 等是我对**本项目**的建议命名，不是 material3 的符号；material3 的 API 名（`MaterialTheme.motionScheme`、`MotionScheme.expressive()`、`MaterialExpressiveTheme` 等）才来自库。
> 设计原则：**M3 角色是第一层、单一真源**；不为 48 个 color role / 15 个 type role 逐一包别名；内容层（Canvas/日历/编辑器）与 UI 层分家；全局 scale 只收“布局节奏”，几何留在本地；1.4.0 能做的零视觉加层先做，`MotionScheme`/Expressive 需要的等 1.5.0。

### 9.1 语义颜色

**直接沿用 M3 角色（不新建 token）**：

| 语义 | M3 角色 | 现状使用 |
|---|---|---|
| 页面/窗口底 | `surface` | `MainActivity.kt:111-118`、`EditorScreen.kt:672` |
| 内容卡底 | `surfaceContainerLow` | `Components.kt:101,112,122`、`FootprintScreen.kt:465,592`、`EditorScreen.kt:794` |
| 次级面（格式栏/浮层/底表） | `surfaceContainerHigh` | `Components.kt:298`、`DiaryReadScreen.kt:533`、`DiaryFormatBar.kt:117`、`SettingsDialogs.kt:60,110` |
| 占位/轨道/骨架 | `surfaceContainerHighest` | `Components.kt:272`、`EditorScreen.kt:932,951`、`FootprintCards.kt:292` |
| 主文本 / 次文本 | `onSurface` / `onSurfaceVariant` | 41 / 84 次 |
| 细描边 / 强描边 | `outlineVariant` / `onSurfaceVariant` | `Components.kt:91-95` 等 |
| 主强调 | `primary` / `onPrimary` / `primaryContainer` / `onPrimaryContainer` | 32 / 9 / 5 / 3 次 |
| 图标徽章 | `secondaryContainer` / `onSecondaryContainer` | `Components.kt:391-392` |
| 错误 / 遮罩 | `error` / `errorContainer` / `onError` / `scrim` | `Components.kt:292` 等 |
| 反色表面（Snackbar 等） | `inverseSurface` / `inverseOnSurface` | M3 自带组件 |

**建议扩展 `LocalJustDiaryColors`（仅放 M3 无法表达/需组合的语义；字段全部从已选 `colorScheme` 推导，不新增 hex）**：

| 建议字段 | 取值 / 推导 | 现状证据 | 迁移动作 |
|---|---|---|---|
| `imageScrim` | `colorScheme.scrim` | `DiaryImagePreview.kt:188,325` `Color.Black` | 替换 2 处；alpha 仍由拖拽进度算，不塞 token |
| `onImage` | 固定白（唯一不随主题的例外） | `DiaryImagePreview.kt:359,368,613` | 替换 3 处 `Color.White` |
| `imageSurface` | `colorScheme.surface.copy(alpha=0.82f)` | `DiaryImageCard.kt:189`、`EditorScreen.kt:952` | 收编 2 处 alpha |
| `scrimBusy` | `colorScheme.scrim.copy(alpha=0.32f)` | `Components.kt:292` | 收进 token |
| `chartFill` | `colorScheme.primary` | `FootprintCards.kt:298,368`、`FootprintScreen.kt:577` | 别名，不改色 |
| `chartFillMuted` | 建议 `primaryContainer`（替代 `primary.copy(alpha=.55)`） | `FootprintCards.kt:510,239` | B2/B5 对比度确认后替换；动态柱 alpha 留绘制侧 |
| `chartTrack` | `surfaceContainerHighest` | `FootprintCards.kt:292` | 别名 |
| `contentBorder` / `contentBorderStrong` | `outlineVariant` / `onSurfaceVariant`（高对比 1.5dp） | `Components.kt:91-95` | 把现有 if/else 从组件提升到 theme；可顺带 `borderWidth 1dp/1.5dp` |
| `overlayContentDisabled` | 建议 `onSurface.copy(alpha=.38)` 或 `onSurfaceVariant` | `DiaryTopBar.kt:221` | B5 先验 3:1 |

- 构造位置：`JustDiaryTheme` 内（已有 colorScheme 与 LocalIncreasedContrast）计算后 `CompositionLocalProvider` 下发；不要用全局 `isSystemInDarkTheme()`。**M3 的 dynamic color 没有 contrast 参数**，高对比必须在 app 层做。
- **fallback 缺口**：`Theme.kt:38-50` 只覆写 4 个 primary 角色，`secondaryContainer`（IconBadge、选中 chip）和 `onSecondaryContainer` 会落到 M3 基线紫。建议 B4 至少把 `secondaryContainer/onSecondaryContainer` 换成品牌蓝 tonal（具体色值由 B2 验证，本文不编造）；其余留 M3 基线，dynamic 下信系统。
- **不要**用 `expressiveLightColorScheme()` 替掉现有 fallback：1.5.0 才有、只改 4 个 `on*Container`，而且默认会丢 dynamic/dark；`MaterialExpressiveTheme` 必须显式传入 `colorScheme`。
- **分享图调色板**：`data/ShareLayout.kt:309-345,798` 的 25 个 ARGB long 是对齐 iOS 的固定调色板（有测试锁），**不属于 M3 颜色**；建议单列为 `SharePalette` token/明确“有意不进主题”，不要偷塞进 `LocalJustDiaryColors`。

### 9.2 字体

- **保留 15 个 M3 角色 + `justDiaryTypography(fontScale)` 唯一 UI 入口**，不复制 15 个字号，也不为一个页面改一套 type scale。
- **内容层继续用 `TypeSize` + `DynamicTypeMetrics` + `EditorTypography`**；`EditorTypography.textStyleFor` 已是内容段落→M3 角色的唯一映射（title→headlineMedium、heading→titleLarge+Medium、body→bodyLarge、quote→bodyMedium）。保留 `DynamicTypeMetrics` 的逐档封顶（1.35–1.75）、`calendarSp` 半速与 `TypeSize.ladder`，不要改成裸 sp。
- **建议的语义别名（可选，建议名 `JustDiaryType`，只读引用 `MaterialTheme.typography`）**：`pageTitle → headlineMedium`、`dialogTitle → headlineSmall`、`sectionTitle → titleLarge`、`statValue → displaySmall`、`rowTitle → bodyLarge`、`body → bodyMedium`、`meta → bodySmall`、`caption → labelSmall`、`badge → labelMedium`、`buttonLabel/sectionLabel → labelLarge`。**不要与 `TypeSize.pageTitle/cardTitle/meta/caption` 同名并存**：要么不建对象、把上表写进规范，要么建对象同时把 `TypeSize` 的 UI 层同名项标废弃并改测试；`TypeSize.cardTitle` 仍被 `DiaryReadScreen.kt:309` 内容层使用，不能动。
- **1.5.0 的 `*Emphasized`（15 个）**：1.5.0 新增 public 字段，`MaterialExpressiveTheme` 默认 typography 仍是 `Typography()`（源码有 TODO），不会自动变 expressive。升级 1.5.0 时**必须把 `scaledRole()` 也套到这 15 个 emphasized 字段**（显式传入 `justDiaryTypography`），否则它们会是未缩放官方值、绕开封顶。`defaultFontFamily` 重载不用（无自定义字体）。加一条 fontScale 断言。
- `TypeSize` 18 个值中约 9 个没有代码引用（`pageTitle` 仅 KDoc）；B4 先“标记/文档说明”，不批量删（测试钉着 `DynamicTypeMetricsTest.kt:157-180`）。

### 9.3 形状

- 新增建议 `JustDiaryShapes = Shapes(extraSmall=4.dp, small=8.dp, medium=12.dp, large=16.dp, extraLarge=28.dp)`，在 `JustDiaryTheme` 的 `MaterialTheme(shapes = JustDiaryShapes)` 传入（**1.4.0 可编译**，值完全同 M3 默认 → 零视觉变化）。
- 映射：`Radius.card 16 ↔ large`、`panel 28 ↔ extraLarge`、`field/image/badge 12 ↔ medium`、`bar 4 ↔ extraSmall`；**补 `Radius.small = 8.dp`**（仅自绘用）；`hairline 1`、`concentric()` 保留（M3 无等价）。
- 迁移：先接 `MaterialTheme.shapes` → 把 M3 `Surface`/`DiaryCard` 的 shape 切到 `MaterialTheme.shapes.*` → 再清理 8 个数字字面量（`Components.kt:271` 7dp、`MonthFlowCanvas.kt:613` 2dp、`FootprintCards.kt:238,291,505`、`ShareSheet.kt:252,256`、`DiaryImageCard.kt:190` 50% 保留为胶囊）。自绘继续 `Radius`，并加断言保证与 `JustDiaryShapes` 数值一致。
- 1.5.0 新公开的 `largeIncreased 20` / `extraLargeIncreased 32` / `extraExtraLarge 48` 不在 B4 首批引入；`MaterialShapes`（1.5.0 实验 API，35 个 RoundedPolygon）本 App 目前没有形状 morph 需求，**不引入**。`ShapeKeyTokens` 两版都 internal，不能写进实现。

### 9.4 间距

- 扩展现有 `Spacing`（不新建 `JustDiarySpacing`），保留旧名别名：`card/rowIcon = 12`、`hitTarget = 48`、`page = 16`；新增 scale：`xxs=2`、`xs=4`、`sm=8`、`md=12`、`lg=16`、`xl=24`、`xxl=32`、`xxxl=48`。
- 替换范围：只收“跨页面一致留白”（页面边距、卡内 padding、区块间隔）；**不动**几何常量（日历格、morph 插值、分栏阈值、列宽、物品尺寸、手势阈值）与组件级度量对象（`MenuDefaults`、`FormatBarMetrics`、`SearchBarMetrics`、`LocationCardMetrics`、`ReadLayout`、`BlockGeometry`，保留本地）。
- 数据：`padding/spacedBy/PaddingValues` 里 137 个 `.dp` 字面量（`8dp` 33、`16dp` 16、`12dp` 15、`4dp` 13 最多）；半档 6/10/14 不硬造新档，B2 逐类拍板（6→4/8、10→8/12、14→12/16，或保留局部）。`16dp` 页边距的 4 份定义（`Spacing.page` / `AdaptiveLayout.kt:113` / `ReadLayout.kt:53` / `DiaryReadScreen.kt:884`）要收敛到单一含义。
- 验收：B4 只加常量和别名、不批量替换；先在共享组件以及 Settings/Search 试点换 8/12/16，逐屏看 B2 diff。

### 9.5 动效

- 先建自有 duration/easing token（建议名 `JustDiaryMotion` / `JustDiaryEasing`），**数值来自现状，不凭空新增**：

| 建议 token | 值 | 近邻 | 用途 | reduceMotion |
|---|---:|---|---|---|
| `FastMs` | 120 | RootScreen 120 退场、tab 120 | 微交互/短 fade | snap/0 |
| `DefaultMs` | 220 | 180–260 多数、`PAGE_SETTLE_MS=220` | 页面/浮层/预览默认 | snap/0 |
| `SlowMs` | 350 | Footprint 350 | 大块首次出现 | snap/0 |
| `MorphMs` | **600（明示例外）** | `CalendarLayout.kt:39`、`HomeScreen.kt:237-250` | 首页 morph，**不要改** | 见下 |
| `ReducedMorphMs` | 180（现状） | `CalendarLayout.kt:42`、`HomeScreen.kt:228-231` | morph 降级（可能被系统 scale 快进，见 §3.4） | — |
| `Standard` | `FastOutSlowInEasing`（默认） | effective 19/24 | 大多数进入/定位 | — |
| `Exit` | `FastOutLinearInEasing` | `DiaryImagePreview.kt:165,302` | 下拉飞出/快速离开 | — |
| `Morph` | `CubicBezierEasing(0.2,0.75,0.3,1)` | `CalendarLayout.kt:54` | 仅 morph（用户已认可） | — |
| `Linear` | `LinearEasing` | reduce/debug | 仅明确要求线性 | — |

- **不要为凑 400–500ms 新增档**（无调用）；`morph=600` 是 hero 例外。180 的归属（Fast 120 vs Default 220）逐处判断，别机械替换。`DebugFlags.SLOW_MORPH_DURATION_MS=3000` 不是 token。
- **映射到 1.5.0 的 `MotionScheme`（6 个公开 spec，全是 spring，不是毫秒）**：空间·快 → `fastSpatialSpec()`；空间·默认 → `defaultSpatialSpec()`；空间·慢 → `slowSpatialSpec()`；效果·快 → `fastEffectsSpec()`；效果·默认 → `defaultEffectsSpec()`；效果·慢 → `slowEffectsSpec()`。
  - **1.4.0 不能调用**（internal → 编译不过）；要先 B3 升 1.5.0。**不要全局切 `MotionScheme.expressive()`**；先让 `MaterialTheme` 默认 `standard()` 不动，新/重构动画按语义用 spec 试点。
  - **保留 morph 的 600ms + iOS 曲线**：`MotionScheme` 6 个 spec 没有 duration/easing，无法等值换算；用户曾实测 400ms/emphasized 太快而退回 600ms。手调 spring `MonthFlowPhysics.kt:150-154`（1.14/130）也不要拿去换 standard（0.9/700）或 expressive（0.8/380）。
  - 1.5.0 的 expressive 6 组 spring 参数见 §10 表。
- **Reduce motion**：B5 引入统一入口（建议 `rememberReduceMotion()` / `justDiarySpatialSpec()`，用 `LocalReduceMotion` + `ValueAnimator.areAnimatorsEnabled`），覆盖 tab/搜索摘要/翻页 settle/滚动等未 gate 点；**默认语义用 `snap()`（0ms）而不是 120/180ms 伪降级**；morph 的 180ms 分支去留由真机确认（因 `MotionDurationScale` 可能已快进）；`snap` 下 `Animatable` 返回与后续状态机是否等价需 B5 测试。

### 9.6 Elevation

建议名 `JustDiaryElevation`（沿用“内容面不用阴影”的现状，`Components.kt:56-60`）；只 token 化现有 5–6 个值，不新建 AlertDialog/BottomSheet 的 elevation：

| 建议 token | 值 | 现状 |
|---|---:|---|
| `flat` | 0 shadow / 0 tonal | 内容卡仅描边（`Components.kt:87-128`） |
| `raised` | 1dp shadow | Elevated AssistPill（`Components.kt:181-183`，目前无调用） |
| `floating` | 2dp shadow | `DiaryReadScreen.kt:810`、`DiaryFormatBar.kt:120`、`AnchoredMenu.kt:101-102,181` |
| `modal` | 6dp shadow | `BusyOverlay`（`Components.kt:299`） |
| `draggingShadow` / `draggingTonal` | 8dp / 4dp | `FootprintScreen.kt:593-594` 的拖动状态（状态值，不进常规层级） |
| 边界宽度 | 1dp / 1.5dp | 与 `contentBorder`/高对比配对 |

- 不要为 M3 默认（AlertDialog/ModalBottomSheet 的 1.4.0 默认 tonal 0）新建 elevation；`shadowElevation` 与 `tonalElevation` 分两个值，不合成一个数。
- 与 M3 对齐：M3 elevation levels 0/1/3/6/8/12，只作命名参考；不强行把现有 2dp 改成 3dp（会改视觉）。

### 9.7 如何映射到 Material 3 Expressive（1.5.0）

| 层 | 本项目建议 / 现状 | M3 Expressive 对应（已核实） |
|---|---|---|
| 主题 API | 1.4.0：`MaterialTheme(colorScheme, shapes, typography)`；1.5.0：`MaterialTheme(colorScheme, motionScheme, shapes, typography)` | `MaterialExpressiveTheme(...)` 是 1.5.0 public；它只是转发 `MaterialTheme`，不在其中时默认 `expressiveLightColorScheme()` + `MotionScheme.expressive()` + `Shapes()` + `Typography()`。**必须显式传 colorScheme/shapes/typography**，否则丢 dynamic/dark + `justDiaryTypography` + `JustDiaryShapes` |
| 颜色 | dynamic / fallback 自建 `ColorScheme`（48 角色不变） | `ColorScheme` 1.4/1.5 都是 48 角色，无新 expressive role；`expressiveLightColorScheme()` 只改 4 个 `on*Container`，无 expressiveDark；无 contrast 参数。**默认不用它**；dynamic 仍用 `dynamic*ColorScheme` |
| 字体 | `justDiaryTypography(fontScale)` 15 角色 + `EditorTypography`/`TypeSize` | 1.5.0 新增 15 个 `*Emphasized`（public）；`MaterialExpressiveTheme` 默认 `Typography()`，不会自动 expressive；若用 emphasized 必须同样 `scaledRole()` 缩放 |
| 形状 | `JustDiaryShapes` 5 角色 → `MaterialTheme.shapes` | 1.4/1.5 相同 4/8/12/16/28；1.5.0 另 20/32/48 公开，`MaterialShapes`（35 个 RoundedPolygon）仍 experimental。B4 不用 `MaterialShapes` |
| 动效 | `JustDiaryMotion/Easing` 值（120/220/350/600） | 1.5.0 `MotionScheme.standard()/expressive()`，6 个 spring spec；1.4.0 全 internal；morph 保留自有 tween；新动画按语义用 spec |
| 间距 | `Spacing` | M3 无对应（项目自有）；与 expressive 无冲突 |
| 高度 | `JustDiaryElevation` | M3 默认控件 elevation；只用现有值 |

**建议的分阶段**：B3 升级到 1.5.0 但**不改主题入口**（继续 `MaterialTheme`，可先传 `motionScheme = MotionScheme.standard()`）；B4 接入 `JustDiaryShapes`、颜色映射、`Spacing`、`JustDiaryElevation`、`JustDiaryMotion`，再用 `MaterialTheme(motionScheme = standard())`；只有在 B2 截图/录屏通过后才评估 `MaterialExpressiveTheme` 或 `MotionScheme.expressive()`。零参 `MaterialExpressiveTheme` **禁止**（会丢当前 dynamic/dark/字体/形状）。

### 9.8 迁移顺序与风险

1. **B2 基线先行**（1.4.0）：静态截图 + 关键动画录屏 + 现有 88/762 行为门槛；没有基线不改视觉。
2. **B3 升级**：一行 material3 1.5.0（详见 §10）；跑测试/截图；不启 expressive / 不换主题入口。
3. **B4 最小零视觉批次（1.4.0 也能做）**：① `JustDiaryShapes` + 传入 `shapes`（同值）；② `LocalJustDiaryColors` 先映射 `DiaryCard` 边框/高对比与 image/scrim；③ 扩 `Spacing` 别名 + 新增 `JustDiaryElevation`、`JustDiaryMotion`/`Easing` 常量（不动调用点）；④ 可选 `JustDiaryType` 别名/规范（解决与 `TypeSize` 同名）。每批单独 commit/可 revert；验收“default 下无视觉变化”。
4. **B5 动效与共享组件**：统一 reduce-motion 入口；把 `DiaryImageCard`/`LocationCard`/`MarkerRow` 挪到 `ui/components`；共享外壳候选按 D1→D5 逐个评审；逐屏替换逐屏看 diff（Settings/Search 先试点，最后 Home/Editor）。
5. **B6 无障碍/性能**：高对比全量、reduce-motion 全覆盖、触控 48dp、字号缩放风险、heading/liveRegion、TalkBack；对比度测量；性能（周 morph 重组、滚动）与最终验收。
6. **风险最大项**：① 600ms morph + iOS 曲线是用户反馈定下的产品选择，不能作为“技术债”一键换 spring；② Typography 双轨 + 1.5.0 emphasized 漏缩放；③ dynamic/fallback 对比度与 alpha/图片遮罩；④ 1.5.0 行为/视觉变更与 `MaterialExpressiveTheme` 默认值；⑤ `LocalReduceMotion` 覆盖不足且系统动画 scale=0 可能直接跳帧（未真机验证）。
7. 每改 token 值要同步 `DesignTokensTest` / `DynamicTypeMetricsTest`（`DesignTokensTest.kt:22-49`、`DynamicTypeMetricsTest.kt:96-107,157-180,206-239` 钉死现值和官方字号）；**不能当“只改常量”**。

---

## 10. material3 1.4.0 → 1.5.0 升级评估（B1 时点；执行结果见 §15）

### 10.1 版本现状与依赖关系

| 项 | 当前 | 依据 |
|---|---|---|
| AGP / Kotlin | 9.5.3 / 2.4.20 | `gradle/libs.versions.toml:2-3` |
| compare BOM | 2026.09.00 | `libs.versions.toml:4` |
| material3 | 1.4.0（单独 pin） | `libs.versions.toml:9,39`；`app/build.gradle.kts:160` |
| compileSdk / minSdk / targetSdk | 37 / 33 / 36 | `app/build.gradle.kts:54,59,60` |
| Gradle / JDK | 9.7.1 / 17 | `gradle/wrapper/gradle-wrapper.properties:9`；`app/build.gradle.kts:104-107` |

- **BOM → material3 映射（Google Maven POM 实读）**：2026.09.00 → material3 **1.4.0**（与 pin 相同）、ui/foundation/runtime **1.12.1**；2026.11.01 → 1.5.0 / 1.13.0；2026.12.00 → 1.5.0 / 1.13.1。当前 pin 与 BOM 一致，是“冗余保险”。
- **1.5.0 存在且 stable**：官方 release notes `Version 1.5.0`（Nov 18 2026）与 M3 博客（2026-11-18）“Compose Material 3 1.5.0 is stable”；Google Maven metadata 有 1.5.0（其后 1.6.0-alpha01..03）。1.4.0 是 2025-09-24 发布（官方 notes）。
- **1.5.0 的静态门槛**（POM/AAR metadata 实读）：`minCompileSdk=37`、`minAndroidGradlePluginVersion=9.1.0`；依赖 Compose 1.12.0（foundation/ui/ui-text/runtime/animation 等）、kotlin-stdlib 2.2.20、lifecycle 2.10.0、activity-compose 1.8.2、graphics-shapes 1.0.1、新 `material3-ripple`。当前 compileSdk 37 / AGP 9.5.3 / Kotlin 2.4.20 / BOM ui 1.12.1 / lifecycle 2.11.0 / activity 1.13.0 **静态全部 ≥ 要求** → 最小升级在依赖层面可行（**未编译验证**）。

### 10.2 1.4.0 → 1.5.0 的关键 API / 行为变化

**1.4.0 中不可用、1.5.0 才公开（已用两版 sources 核实）**：

| API | 1.4.0 | 1.5.0 |
|---|---|---|
| `MaterialExpressiveTheme(...)` | `internal` | **public**（Added in 1.5.0） |
| `MaterialTheme(..., motionScheme, ...)` 五参重载 + `MaterialTheme.motionScheme` | internal | **public**（5 参 Added 1.5.0） |
| `MotionScheme` / `standard()` / `expressive()` / 6 个 `*Spec()` | internal | **public** |
| `expressiveLightColorScheme()` | internal | **public**（无 `expressiveDarkColorScheme`） |
| `Typography` 15 个 `*Emphasized` 字段、`defaultFontFamily` 构造 | internal / 无 | **public** |
| `Shapes.largeIncreased` / `extraLargeIncreased` / `extraExtraLarge` | internal | **public**（20 / 32 / 48） |
| `LocalMotionScheme` | internal | deprecated/移除（改用 `MaterialTheme.motionScheme`；项目未用） |
| `MaterialShapes` / `toShape()` / `toPath()` | 不存在 | 存在，但 **`@ExperimentalMaterial3ExpressiveApi`** |

**1.5.0 的 Important changes 与本仓命中**：

| 变化 | 本仓使用 | 影响 |
|---|---|---|
| Slider/RangeSlider 源破坏（stateful migration、`onValueChange` 位置变化） | 0 次使用 | 不受影响 |
| ModalBottomSheet 锚点不再按高度自动移除 PartiallyExpanded；sheet 尊重 `MaterialTheme.motionScheme` | `DateRangeSheet.kt:65`、`ShareSheet.kt:89` 都 `skipPartiallyExpanded=true` | 锚点影响小；动效行为可能变（无断言） |
| NavigationItem 高对比标签色改 `selectedTextColorStartIconPosition` | `RootScreen.kt:138-146` 默认 NavigationBarItem | **可能改变高对比视觉**（无高对比截图） |
| TopAppBar ScrollBehavior 改 `ScrollableState`、`isAtTop→isAtStart` | 无 scrollBehavior；`DiaryTopBar.kt:69` 固定 TopAppBar | 不受影响；TopAppBar 系列转 stable 可减 OptIn |
| 单 Theme CompositionLocal；`LocalMotionScheme` deprecated | 未用 | 内部重构，预期无感 |
| Checkbox 尺寸/对齐；SecureTextField 默认混淆 | 未用 Checkbox/SecureTextField | 不受影响 |
| 新 Expressive Buttons/Chips/TextFields/Menus/TimePicker/Wavy/Loading/MaterialShapes/FloatingToolbar/Search 等 | 用 FilterChip、AssistChip/InputChip、OutlinedTextField、TimePicker；未用新组件 | 新 API 可选，不强制改代码；chips/TextField 默认形态与动效是否变需看截图 |
| DatePicker/TimePicker/Slider/Scaffold/NavigationDrawer 键盘导航与无障碍大改 | DatePicker+Dialog、TimePicker、Scaffold | **语义/焦点可能变**，升级后重跑现有语义测试 |
| ripple / inset focus ring、`material3-ripple` 新 artifact | `SettingsRows.kt:16,268` 用 `ripple()`（1.5.0 仍有 public 重载） | 兼容；焦点态视觉可能变（中/低关注） |
| Typography defaultFontFamily / Text ColorProducer / Carousel / Tooltip | 未用 | 可选，不影响 |
| `LocalMotionScheme` deprecated/removed | 未用 | 直接影响 0，但 `MaterialTheme.motionScheme` 2026 新 API 可用 |

### 10.3 波及面量化

- `app/src/main`：**34 文件 / 178 条** `import androidx.compose.material3.*`，**48 个不同符号**；全仓含 4 测试文件 = 38 / 183。前 10 文件占 93/178：`DateRangeSheet` 15、`SettingsDialogs` 11、`Components` 10、`SearchScreen` 9、`HomeDayPanel` 8、`FootprintScreen` 8、`ShareSheet` 8、`EditorScreen` 8、`DiaryTopBar` 8、`DiaryPageScreen` 8。
- `@OptIn(ExperimentalMaterial3Api::class)` **5 处 / 4 文件**：`SettingsDialogs.kt:93`、`DateRangeSheet.kt:55,151`、`ShareSheet.kt:75`、`DiaryTopBar.kt:49`；无 `ExperimentalMaterial3ExpressiveApi`。
- 静态对照 1.5.0 的破坏/弃用清单：**未发现本仓调用了被破坏的 API**（Slider/RangeSlider、SwipeToDismissBox、SearchBar、DateRangePicker、TopAppBar scrollBehavior 都 0 使用）；deprecated 名字的命中是其他重载（HIDDEN/旧签名），不是实际调用。**仍需实编译看警告/错误。**
- **预计必需代码改动**：无强制 API 改写。**建议的配套改动**：`justDiaryTypography` 补 15 个 `*Emphasized` 的 `scaledRole()`（否则以后用新组件/emphasized 时不统一）；可能可删部分 `@OptIn`；`ModalBottomSheet`/`NavigationBar`/chips/DatePicker/TimePicker 要过 B2 截图/语义测试。
- 风险不是来自编译而是**视觉/行为**：NavigationBar 高对比标签、DatePicker/TimePicker a11y/焦点、chips 形态、BottomSheet motion、ripple/focus ring，以及“1.5.0 + BOM 2026.09.00（Compose 1.12.1，非官方配套）”这个组合未验证。

### 10.4 升级范围结论与建议

- **最小范围（推荐先做）**：**一行** `gradle/libs.versions.toml:9` `material3 = "1.4.0"` → `"1.5.0"`；BOM 保持 2026.09.00。依赖解析得到 Compose 1.12.1（≥1.5.0 依赖的 1.12.0），静态满足；**不**改 Kotlin/AGP/BOM。
- **可选第二步（另行评估）**：BOM → `2026.12.00`（ui/foundation/runtime 1.13.1；或 2026.11.01 → 1.13.0）；material3 pin 同步 1.5.0 或删 pin 交给 BOM。这会扩大波及面到整个 Compose 1.13.x，需更多回归，**不建议与单行升级同一次做**。
- **顺序**：B2 基线（1.4.0）→ 单行改 1.5.0 → `:app:assembleDebug :app:testDebugUnitTest` + B2 截图校验 → 重点回归 `RootScreen` NavigationBar、`DateRangeSheet`（DatePicker/ModalBottomSheet）、`SettingsDialogs`（TimePicker/OutlinedTextField）、三处 chips、`SettingsRows` ripple、`MonthA11yTest`/`DiaryReadScreenTest`/`FootprintScreenTest` → 再评估 BOM 2026.12.00。回滚成本一行。
- **风险等级**：**中**（单行 pin）；若同时抬 BOM 则中高。**未确认**：1.5.0 + 当前 BOM 是否可编译（仅静态）；1.5.0 的视觉差异；`justDiaryTypography` 是否需要为 emphasized 立刻改；1.6.0-alpha 不采用。
- **日期/资料**：1.5.0 release notes 2026-11-18（页面的 Latest Update 12-16 可能含后续 alpha 记录）；1.4.0 2025-09-24；官方博客 2026-11-18；BOM 2026.12.00 POM 实读。release notes 中出现的 `MaterialTheme.materialExpressTheme` 名称在 1.5.0 sources 中不存在——实际符号是 `MaterialExpressiveTheme(...)`、`MaterialTheme.motionScheme`，不要引用转写名。

**外部依据（访问 2026-12-26）**：[Screenshot testing with test suites](https://developer.android.com/studio/preview/compose-screenshot-testing-with-testsuites)、[Compose Preview Screenshot Testing release notes](https://developer.android.com/studio/preview/compose-screenshot-testing-release-notes)、[Compose Material 3 release notes](https://developer.android.com/jetpack/androidx/releases/compose-material3)、[Compose Material 3 1.5.0 is stable](https://m3.material.io/blog/compose-material-3-is-stable)、[AGP 9.5 release notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes)、[Google Maven](https://dl.google.com/dl/android/maven2/androidx/compose/compose-material3/material3/maven-metadata.xml)（BOM / material3 POM、AAR metadata、sources jar 均从 `dl.google.com/dl/android/maven2/...` 读取）。

---

## 11. B2 推荐与 B 阶段拆分

### 11.1 B2 推荐（结论）

**B2 采用方案 A：官方 Compose Preview Screenshot Testing（AGP 9.5 test suites + screenshot engine 0.0.1-alpha18；旧的 `com.android.compose.screenshot` 插件已退役，不用）。**

- **B2 第一批**：在 material3 1.4.0 上，先 1–2 个 `@PreviewTest` 做冒烟（`update…TestSuite` → commit baseline → `test…TestSuite` 稳定），再扩到 6–10 个静态预览（light/dark + 1–2 个 fontScale/宽度），覆盖 `DiaryReadScreen`、`HomeDayPanel`、`DiaryFormatBar`、`FootprintScreen`、`SearchScreen`、`SettingsScreen`、`ShareSheetContent` 等纯渲染/假状态状态；固定 engine 版本、基线 PNG 入库并评审；CI 先非阻断。
- **行为基线**：记录当前 `:app:assembleDebug :app:testDebugUnitTest`（缓存 88 suites / 762 tests / 0 fail）与 connected（7 tests）为门槛；B2 后每步回归。动态色（固定 `dynamicColor=false`）、深色、大字号、高对比、reduce motion 不能都由 `@Preview` 覆盖，留 B6 真机/录屏。
- **切换条件**：如果试点失败/渲染差异不可接受，或 B2 需要“交互后截图/动画帧/无障碍图例”，改走方案 B（Roborazzi 1.84.0，`sdk=[35]` + NATIVE，先冒烟）；不把设备端 `captureToImage` / Paparazzi 作为 B2 主方案。
- B1 时点未实施 B2；B2 试点已随后执行并成功（见 §13），扩展待做。

### 11.2 B 阶段 B1–B6（与 ROADMAP 同步）

| 子项 | 主题 | 状态 | 边界 / 依赖 |
|---|---|---|---|
| **B1** | 3.0 设计系统审计 | **已完成（本轮）** | 只读；本文件 + ROADMAP + STATE；未改代码/依赖/资源/测试 |
| **B2** | 视觉与行为验证基线 | **静态基线完成，CI 接入暂缓** | 方案 A 在 material3 1.4.0 上跑通；§13 试点 2 个 `@PreviewTest`，§14 扩展 10 个（4 类区块、light/dark、fontScale 1.5、840×420 宽屏），共 12 张 reference PNG；update/validate×2 与 88/762 单测通过；**CI 接入未做（暂缓）**；B3 未开始 |
| **B3** | Material3 升级（1.4.0 → 1.5.0） | **已完成（2026-12-26）** | 仅 `libs.versions.toml:9` 1.4.0→1.5.0；BOM 2026.09.00 / Compose 1.12.1 不动；18 张 screenshot baseline 通过（2 张差异已人工接受，属 1.5.0 默认样式）；88/762 单测通过；2 条 `rememberModalBottomSheetState` 弃用 warning 留 B4/B5；结果见 §15 |
| **B4** | 主题 token | **已完成（2026-12-26）** | 第一批（§16）token 层；第二批（§17）共享组件 + Settings/Search 等值采用 70 处 token 引用、18 张截图零差异、90 suites / 773 tests；未迁移的其它调用点交给 B5；`MotionScheme` / `MaterialExpressiveTheme` / `rememberModalBottomSheetState` 未做 |
| **B5** | 动效与共享组件 | **已完成（2026-12-26）** | 第一批（§18）D2 共享组件归位；第二批（§19）统一 `rememberReduceMotion()`、9 个审计缺口补 reduce 分支、等值采用 motion tokens、两个 bottom sheet 迁移到 `rememberBottomSheetState`；18 张截图零差异、93 suites / 781 tests；D1、D3–D8 延后至 3.0 设计实施阶段评估；直接跟手手势与 M3 默认动效未覆盖 |
| **B6** | 无障碍与性能测量 | **已完成（2026-12-27；B6 勾选，B 阶段完成）** | 第一批（§20）：触控 / heading / paneTitle / onClickLabel / date field / liveRegion / locale 逗号；第二批（§21）：9 张新预览（fontScale=2.0 × 7 + 高对比 × 2）→ 27 张 baseline、Footprint 卡高大字号自适应、DateRangeSheet FlowRow / 上下字段、compact 月标题槽 34→57dp、Editor 角标走 DynamicTypeMetrics、高对比边界扩展；第三批（§22）：最终 99 suites / 794 tests、27/27 screenshot、29 warnings；E1 9 轮 W1 中位 468.2ms（fromSpannable 1/键；同机旧版对照 458.8ms）、B1 41ms、D2 冷启动 1150ms、morph 与滚动无回归；weekProgress.value 组合期读取确认仍在（未修，交 C）。延后：D1/D3–D8、CalendarDayGrid 大字号、1.0× Footprint 五列既有大数值裁切、Baseline Profile/Macrobenchmark、真机验证 pending。C 未开始 |

> 顺序说明：原 ROADMAP 的 B 主题顺序是「视觉与行为验证基线 → Material3 升级 → 主题 token → 动效与共享组件 → 无障碍与性能测量」，本表按 B1=审计、B2–B6 沿用该顺序编号。**B4 的 token 定义部分在 1.4.0 也能做**（shapes/color/spacing/elevation/motion 常量）；把它排在 B3 之后，是为了 B4 可以直接接 `MaterialTheme(motionScheme=...)` / `MaterialExpressiveTheme`。若评审希望先做零视觉 token 层，可将 B4 的“只加层”批次作为 B3 前置单独拉出（不改变 B2→B3 的依赖关系与 B2 必须先行的原则）。
>
> **B1 时点边界**：B1 轮只做审计与路线图/状态记录（当时未启动 B2–B6，也未改业务代码/依赖/资源/测试）。随后 B2 试点（§13）/扩展（§14）、B3 升级（§15）与 B4 token 基础层（§16）及共享组件 / Settings / Search 等值采用（§17）已完成（B4 完成）；B5 第一批 D2 共享组件归位（§18）与第二批统一 reduce-motion / motion token / bottom sheet API（§19）已完成（B5 完成）；B6 第一批无障碍语义与触控目标修复（§20）、第二批大字号 / 高对比修复（§21）与第三批性能复测 / 最终验收（§22）已完成；B6 已完成并勾选，B 阶段完成（B2 CI 接入暂缓、真机验证 pending），C 尚未开始。所有“建议/推荐”都不是已实施的事实。

---

## 12. 限制、未验证项与证据

- **只读静态审计**：未运行 Gradle / 单测 / connected / 模拟器 / TalkBack；没有实际渲染、帧率、触控命中、对比度或大字号截图。**所有运行时判断（“M3 默认动效时长”“reduce motion 是否真被快进”“字体裁切”“talkback 重复朗读”）均为静态推断或依赖源码，未实测。**
- **测试数字**：88 suites / 762 tests / 0 fail 与 7 个 connected 来自本机 `app/build` 缓存（20:59 / 20:05），不是本轮重跑；缓存 XML 无 HEAD 字段。源码 `@Test` 计数与之一致。
- **外部资料**：访问日期 2026-12-26；文档/版本会变。1.5.0 的 AAR metadata、POM、sources 与 1.4.0 sources 来自本机 Gradle 缓存 / Google Maven；`minCompileSdk`、`minAGP` 系 AAR metadata 实读。官方文档示例的 engine 仍写 alpha16，本文推荐最新 alpha18（需试点确认）；第三方“alpha17 起需 AGP 9.5.1+”未获官方页面确认，但 9.5.3 两种情况都满足。
- **未验证清单**：AGP 9.5.3 + engine 0.0.1-alpha18 + Compose 1.12.1 + Kotlin 2.4.20 的 screenshot 实跑；精确 task 名/参考图目录；CI 时长/PNG 体积；Roborazzi 1.84.0 与 AGP 9.5.3 / Kotlin 2.4.20 的兼容；material3 1.5.0 在当前 BOM 下是否一次编译通过及视觉差异；1.4.0 internal 的编译失败复现（来自源码声明 + API ref）；`MaterialExpressiveTheme` 在 1.5.0 是否需 opt-in（源码无实验注解，以编译器为准）；`MotionDurationScale` 交互/对比度/触控/大字号的实际表现。
- **计数口径**：`§2.2` 的 547/446 是脚本口径；`.dp` 含 token 定义与几何，Top20 不是“债务判决书”；`Color` 桶不含 `ShareLayout` 的 25 个 ARGB long（单列），`onImage` 固定白等合理例外也已说明。原始子报告在 `/tmp/jd-ds-audit/`（临时，不入库）；最终以本文件为准。
- **文档/注释漂移（只记录，不修）**：`CalendarLayout.kt:33-39`（medium4=400 vs 600）；`HomeScreen.kt:218-224`（“M3 long4”但用 iOS 曲线）；`AdaptiveLayout.kt:101`（编辑 620 vs 实际 660）；`DesignTokens.kt:9`（M3 组件用主题形状 vs 实际仅 2 次）；`Theme.kt:23-24`（高对比外圈描述 vs 实际 1.5dp）；`DateRangeSheet.kt:45`/`Components.kt:192,249` 的跨页共用注释与实际调用不符；`DiaryImagePreview` 单图（`:92`）无调用；`PillVariant.Elevated` 无调用；`Surface` 16 个中 5 个带 elevation。这些是否清理待 B4/B5 决定，不在 B1 修改。
- **本轮变更**：新增本文件；更新 [ROADMAP-3.0.md](ROADMAP-3.0.md)（B1–B6）与 [STATE.md](STATE.md)。提交顺序：先 `docs: add design system audit`（本文件 + ROADMAP），再 `chore: update refactor state`（STATE）。未 push、未改其它文件。
- **可复核命令速查**：
  ```bash
  git rev-parse --short HEAD                     # 写本文时 b1f56c0（app/src 与 9fd1c9a 相同）
  grep -rn '@Preview' app/src --include='*.kt' | wc -l                    # 0
  grep -rn '^ *@Test' app/src/test --include='*.kt' | wc -l               # 762
  grep -rn '^ *@Test' app/src/androidTest --include='*.kt' | wc -l        # 7
  grep -rEn 'tween|spring' app/src/main/java/com/cov/justdiary/ui --include='*.kt' | wc -l  # 含 between 噪声；用 §2.6/§3.3 口径
  grep -rnE 'motionScheme|MotionScheme|MaterialExpressiveTheme' app/src --include='*.kt' | wc -l  # 0
  python3 tools/verify_docs.py                                           # PASS（文档/链接校验）
  ```
- **子报告索引（临时）**：`/tmp/jd-ds-audit/theme.md`（主题+硬编码）、`motion-layout.md`（动效+自适应+页面地图）、`components-a11y.md`（组件+无障碍）、`tests-upgrade.md`（测试+截图+升级）、`expressive-tokens.md`（API+token 草案）。

## 13. B2 试点结果：官方 Compose Preview Screenshot Testing（试点阶段记录）

- 记录时间：2026-12-26（Asia/Shanghai）
- 起点：B1 完成后的 HEAD `1252e67`（开工时已确认工作区干净）。本轮只做 B2 试点；**material3 = 1.4.0、Compose BOM = 2026.09.00 未变**，**B3 未开始**。
- 依据：§8 方案 A / §11.1。**结果：官方 Compose Preview Screenshot Testing（AGP 9.5 test suites + engine 0.0.1-alpha18）在 AGP 9.5.3 下试点成功**：2 个 `@PreviewTest`（浅色 + 深色）生成 2 张 reference PNG；`update` → `validate` → `validate --rerun-tasks` 全通过且参考图字节未变；`:app:assembleDebug :app:testDebugUnitTest` 仍为 **88 suites / 762 tests / 0 failures / 0 errors / 0 skipped**。
- **B2 状态（试点阶段）：试点完成，扩展待做**（当时未标 B2 全部完成；未开始 B3；CI 未改）；后续扩展见 §14。

### 13.1 启用的构建配置

| 文件:行 | 内容 |
|---|---|
| `gradle.properties:11-13` | `android.experimental.enableScreenshotTest=true`、`android.experimental.testSuiteSupport=true` |
| `gradle/libs.versions.toml:20` | `screenshotValidation = "0.0.1-alpha18"` |
| `gradle/libs.versions.toml:59` | `androidx-screenshot-validation-api = { module = "com.android.tools.screenshot:screenshot-validation-api", version.ref = "screenshotValidation" }` |
| `app/build.gradle.kts:115-125` | `testOptions.screenshotTests.create("screenshotTest") { engineVersion = "0.0.1-alpha18"; targetVariants.add("debug"); dependencies { implementation(libs.androidx.compose.ui.tooling); implementation(libs.androidx.screenshot.validation.api) } }` |
| `gradle/libs.versions.toml:4,9` | `composeBom = "2026.09.00"`、`material3 = "1.4.0"` **未变**；依赖报告解析为 `material3:1.4.0` / `compose-bom:2026.09.00` |

- 未添加 Gradle plugin id（用 AGP 9.5 test suites 内置 DSL）、未添加任何第三方截图库、未改 CI（`.github/workflows/**` 无 diff）、未改 Kotlin/AGP/Compose/compileSdk。`ui-tooling` 是已有库，只作为 screenshot suite 的依赖复用（`app/build.gradle.kts:122`）。

### 13.2 预览覆盖

- 新增源集 `app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/DesignSystemSmokePreview.kt`（113 行）：
  - 2 个 `@PreviewTest`：`DesignSystemSmokeLightPreview`（:95）、`DesignSystemSmokeDarkPreview`（:111）；共享私有 `DesignSystemSmokeSection(dark)`（:37）。
  - 每个 `@Preview` 固定：`widthDp=360`、`heightDp=640`、`locale="en-rUS"`、`fontScale=1f`、`showBackground=true`、`uiMode = UI_MODE_NIGHT_NO/YES`（:84-93、:100-109）；`JustDiaryTheme(themeMode = THEME_LIGHT/THEME_DARK, dynamicColor = false)`（:38-41）——应用真实主题。渲染 PNG 为 **990×1760 RGBA**（360×640 @ 2.75 密度）。
  - 内容（真实组件 + 静态假状态）：`PageHeader`（title + subtitle + `CountBadge("3")` trailing，:52-56）→ `DiaryCard` + `SectionTitle` + 两段 `Text`（`MaterialTheme.typography.bodyLarge/bodyMedium`，:57-70）→ `EmptyState`（`Icons.Filled.Search`、text、hint、`Button` action，:71-77）；`Surface(color = surface)` 铺底（:42-45）。
  - 无 ViewModel、数据库、网络、权限、导航、时间或随机数；未改生产 composable，未做测试性重构。
- 限制：只覆盖 1 个静态屏段 × 2 个主题状态；未覆盖 `DiaryFormatBar` 等其它组件、fontScale≠1、宽度/横竖屏矩阵、高对比、reduce motion、交互后状态、动画、IME/TalkBack。

### 13.3 实际任务名、执行与结果

`./gradlew tasks --all --console=plain`（BUILD SUCCESSFUL in 6s）查得并实际使用的任务名：

- **update**：`:app:updateDebugScreenshotTestDefaultTestSuite`
- **validate**：`:app:testDebugScreenshotTestDefaultTestSuite`

（另有 AGP 生成的相关任务 `:app:assembleDebugScreenshotTest`、`:app:compileDebugScreenshotTestKotlin` 等。任务名与参考图路径均来自实际运行，不是猜测。）

| # | 命令（均带 `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'`） | 结果 |
|---|---|---|
| 1 | `./gradlew :app:updateDebugScreenshotTestDefaultTestSuite --console=plain` | **BUILD SUCCESSFUL in 6m 9s**；32 tasks: 30 executed, 2 from cache；首次生成 2 张 reference PNG |
| 2 | `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain` | **BUILD SUCCESSFUL in 4s**；32 tasks: 1 executed, 31 up-to-date；XML：2 tests / 0 failures / 0 errors / 0 skipped |
| 3 | `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` | **BUILD SUCCESSFUL in 10s**；32 tasks: 32 executed；XML：2 tests / 0 failures / 0 errors / 0 skipped；reference PNG SHA-256 与运行前完全一致 |
| 4 | `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` | **BUILD SUCCESSFUL in 45s**；49 tasks: 28 executed, 1 from cache, 20 up-to-date；XML 汇总 **88 suites / 762 tests / 0 failures / 0 errors / 0 skipped** |
| 5 | `./gradlew :app:dependencies --configuration debugRuntimeClasspath --console=plain` | **BUILD SUCCESSFUL**；解析出 `androidx.compose.material3:material3:1.4.0`、`androidx.compose:compose-bom:2026.09.00` |

- 截图测试结果 XML（`app/build/intermediates/debug/testDebugScreenshotTestDefaultTestSuite/results/TEST-com.cov.justdiary.ui.screenshot.DesignSystemSmokePreviewKt.xml`）：`tests=2 skipped=0 failures=0 errors=0`；testcase 为 `DesignSystemSmokeDarkPreview_design_system_smoke_dark`、`DesignSystemSmokeLightPreview_design_system_smoke_light`；HTML 报告 `app/build/reports/tests/testDebugScreenshotTestDefaultTestSuite/index.html`。
- **观察到的 warning（未阻断）**：
  - 每次构建打印 `The option setting 'android.experimental.enableScreenshotTest=true' is experimental.`（预期，两个 flag 已开）。
  - update / validate 时 `DesignSystemSmokeDarkPreview` 的 STANDARD_ERROR 有 `LayoutlibCallbackQueuesKt ... NoSuchFieldException: mCallbacksByType` 警告（layoutlib 交互回调队列探测失败）；连续三次截图运行都出现，均未影响通过与参考图稳定；扩展/升级 engine 时留意。
  - 既有编译 warning（`EditorCardAccessibilityHelper` deprecated `setBoundsInParent`、`EditorScreen.kt:655` when 恒真、测试 `createComposeRule` deprecated 等）仍在；无新增 error，本轮未改这些 warning。
  - 日志在 `/tmp/b2-tasks.log`、`/tmp/b2-update.log`、`/tmp/b2-validate-1.log`、`/tmp/b2-validate-2.log`、`/tmp/b2-unit.log`（临时，不入库）。

### 13.4 Reference PNG（已入库）

实际路径由 update 任务输出（目录为 `app/src/screenshotTestDefaultDebug/reference/...`）：

| 预览 | 文件（相对仓库根） | 大小 | SHA-256 |
|---|---|---:|---|
| light | `app/src/screenshotTestDefaultDebug/reference/com/cov/justdiary/ui/screenshot/DesignSystemSmokePreviewKt/DesignSystemSmokeLightPreview_design_system_smoke_light_a1028d05_0.png` | 116,506 B | `8eb8f3127b5597cd72f14a67d29fdf7a22c7b5e6057cae41e72355adbd90ec28` |
| dark | `app/src/screenshotTestDefaultDebug/reference/com/cov/justdiary/ui/screenshot/DesignSystemSmokePreviewKt/DesignSystemSmokeDarkPreview_design_system_smoke_dark_92470e5d_0.png` | 116,995 B | `8cb026c1a115906491be12b50f49ef0cebf3db93ae4279d013147fb87c7ffdd1` |

- 两张均为 990×1760 RGBA PNG；已目视确认浅/深色下 `PageHeader`、`CountBadge`、`DiaryCard`、`EmptyState` 与按钮正确渲染。
- 稳定性：update 后 validate 一次，再 `--rerun-tasks` validate 一次；前后 `shasum -a 256` 完全一致（light `8eb8f3…`、dark `8cb026…`），截图测试 2/2 通过。
- build 中间产物与 HTML 报告不入库；仅上述 2 张 reference PNG 入库。

### 13.5 B2 剩余（扩展待做）

- 扩到 6–10 个静态预览与更多真实屏/状态（审计建议：`DiaryReadScreen`、`HomeDayPanel`、`DiaryFormatBar`、`FootprintScreen`、`SearchScreen`、`SettingsScreen`、`ShareSheetContent`）；加 fontScale 1.3/2、宽度/分栏、高对比与 reduce-motion 的可预览状态。`@PreviewTest` 对 ViewModel/CompositionLocal 的约束可能需评估纯渲染入口（不改业务行为）。
- 把 screenshot 校验接入 CI——**本轮未改 CI**，`.github/workflows/**` 无 diff；先非阻断观察时长，再考虑阻断。
- 真机/对比度/reduce motion 等由 B6 抽检；按 STATE 长期约定，真机结果由用户主动提供，未收到反馈前不阻塞、不写成已通过，`release-verification.txt` 的 `Manual pass` 保持 pending。
- **B2 试点阶段状态**：试点完成、扩展当时待做；随后扩展已完成，最终 **静态基线完成，CI 接入暂缓**（§14）；B3 未开始（未升级 material3 / BOM / Compose）。

### 13.6 本轮变更文件与提交

- 修改：`gradle.properties`、`gradle/libs.versions.toml`、`app/build.gradle.kts`、`.refactor/design-system-audit.md`（本节 + §8.6/§11 指针）、`.refactor/ROADMAP-3.0.md`（B2 状态）、`.refactor/STATE.md`（单独 chore）。
- 新增：`app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/DesignSystemSmokePreview.kt`、2 张 reference PNG。
- 提交：`test: add Compose screenshot testing pilot`（构建配置 + 预览 + 参考图 + 报告/路线图更新）；随后单独 `chore: update refactor state`（STATE）。
- 未改任何生产业务代码/资源/测试断言；未改 CI。
- **未验证/后续**：CI 时长与并发；engine/AGP 升级后的基线兼容；更多 preview 的确定性；clean 构建；布局与真机差异。首次 update 的 6m 9s 含依赖下载与编译；validate 4–10s 为本机热构建。B2 扩展前不声称全部达标。


## 14. B2 扩展：静态截图基线（静态基线完成，CI 接入暂缓）

- 记录时间：2026-12-26（Asia/Shanghai）；起点：`3dac531 chore: update refactor state`（确认工作区干净、HEAD 正确）。
- 本轮只做 **B2 扩展**；**未开始 B3**，未升级 material3（仍 1.4.0）/ Compose BOM（仍 2026.09.00）/ Compose；未改 CI；未改任何生产业务代码、资源或测试断言。
- **B2 状态：静态基线完成，CI 接入暂缓。** 原有 2 张 `DesignSystemSmokePreview` 不变；新增 10 个 `@PreviewTest` / 10 张 reference PNG，共 **12 张 PNG**，覆盖 4 类真实界面区块，并含 1 个 `fontScale=1.5` 和 1 个 840×420 宽屏/横屏变体。`update`、`validate`、`validate --rerun-tasks` 与 `:app:assembleDebug :app:testDebugUnitTest`（rerun）均通过；762 单测保持全绿。
- 本轮未改构建配置（沿用 §13 的 `gradle.properties:11-13`、`gradle/libs.versions.toml:20,59`、`app/build.gradle.kts:115-125`）；新增文件仅 `B2ExpandedPreviews.kt` 与 10 张 reference PNG。

### 14.1 新增预览与覆盖（10 个 `@PreviewTest`，10 张新 PNG）

新文件 `app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/B2ExpandedPreviews.kt`（454 行）。所有预览经统一 `PreviewFrame(dark, widthDp, heightDp)`：`JustDiaryTheme(themeMode = LIGHT/DARK, dynamicColor = false)` + `LocalAdaptiveLayout = AdaptiveLayout(width=widthDp, height=heightDp)` + `Surface(surface)`；`@Preview` 固定 `locale="en-rUS"`、`widthDp`/`heightDp`、`fontScale`、`uiMode=NO/YES`、`showBackground=true`。**没有 ViewModel、数据库、网络、权限、Activity 生命周期或导航**；不改生产 composable（`DayPanel` 是 internal，但 screenshotTest 与 main 同模块可访问，编译已验证，未改可见性）。

| 区域 | `@PreviewTest` 函数 | 真实组件 / 假状态 | 固定条件（宽×高, fontScale） |
|---|---|---|---|
| 日记阅读内容 | `DiaryReadLightPreview` / `DiaryReadDarkPreview` | `DiaryReadScreen`：2 个 `ReadBlock`，`title`/`heading`/`body`/`quote`/`list`/`todo`（含 done）；`dayTitle="September 28"`、`isToday=true`、`showWriteButton=true`；无图片/地点 | 360×800, 1.0（light + dark） |
| 编辑器格式栏 | `DiaryFormatBarLightPreview` / `DiaryFormatBarDarkPreview` | `DiaryFormatBar`：`activeBlock=Body`、`InlineFlags(bold=true, italic=true)`、`isList=true`（列表激活、居中被互斥禁用）；外层 8dp padding | 412×160, 1.0（light + dark） |
| 首页日面板 | `HomeDayPanelLightPreview` / `HomeDayPanelDarkPreview` | `DayPanel`：2 个 `EditBlock`（长正文 + quote + list）；日期 2026-09-28、`showHeader=true`、`onToday` 非空、`showTime=true`、`imageLoader={null}`、`showLunar=false`；`DateFormats.forContext(context, "en")`；`onOpenDay/onWrite` 空回调 | 360×720, 1.0（light + dark） |
| 首页日面板（大字号/长文本） | `HomeDayPanelLargeFontPreview` | 同一长文本 `DayPanel` 状态，字级 1.5× | 360×720, **1.5**（light） |
| 搜索页 | `SearchScreenLightPreview` / `SearchScreenDarkPreview` | `SearchScreen`：`SearchUiState(keyword="morning", keywords=["morning"], timeKind=ThisMonth, total=2, 2 个 SearchResultItem)` + 2 个 `SearchFilterItem`（Keyword/Time）；`appLanguage="en"`；无历史/loading/error | 360×720, 1.0（light + dark） |
| 搜索页（宽屏/横屏） | `SearchScreenWidePreview` | 同一搜索状态；`AdaptiveLayout(840×420)` → `splitsMasterDetail=true`，真实走左筛选/右结果分栏 | **840×420**, 1.0（light） |

- **总覆盖**：原有 2 张 smoke（`DesignSystemSmokeLightPreview` / `DarkPreview`，页面区块/共享组件）+ 本轮 10 张 = **12 张**（7 张 light、5 张 dark）。4 类真实界面区块（日记阅读内容、编辑器格式栏、首页日面板、搜索页）**每类均有 light + dark**；另有 1 个 `fontScale=1.5` 的 `HomeDayPanelLargeFontPreview` 与 1 个 840×420 的 `SearchScreenWidePreview`。
- **长文本 / 大字号场景**：阅读页与首页日面板均带长段落；`HomeDayPanelLargeFontPreview` 使用 1.5× 字号。**固定 locale / dynamicColor=false / 严格尺寸**已在所有 `@Preview` 与 `PreviewFrame` 中固定。
- 未覆盖（按范围）：图片/地点卡、`SettingsRows`、`FootprintScreen`、`ShareSheetContent`、高对比、reduce motion、交互后/动画状态、IME/TalkBack。优先选择了可可靠渲染、无需 IO 的真实组件；`ShareSheetContent` 在无图片时会显示无限进度动画（不确定截图），未纳入。

### 14.2 实际任务、验证与测试

任务名（沿用 §13 已由 `./gradlew tasks --all` 确认的）：update = `:app:updateDebugScreenshotTestDefaultTestSuite`，validate = `:app:testDebugScreenshotTestDefaultTestSuite`。

| # | 命令（`JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'`） | 结果 |
|---|---|---|
| 1 | `./gradlew :app:updateDebugScreenshotTestDefaultTestSuite --console=plain` | **BUILD SUCCESSFUL in 8s**；32 tasks: 2 executed, 30 up-to-date；生成最终 10 张新 PNG（加原有 2 张共 12） |
| 2 | `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain` | **BUILD SUCCESSFUL in 6s**；32 tasks: 1 executed, 31 up-to-date；XML：**12 tests / 0 failures / 0 errors / 0 skipped** |
| 3 | `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` | **BUILD SUCCESSFUL in 13s**；32 tasks: 32 executed；XML：12 tests 全过；全部 reference PNG SHA-256 与运行前一致 |
| 4 | `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` | BUILD SUCCESSFUL（843ms；49 tasks 全部 up-to-date，未重新执行测试） |
| 5 | 同一命令追加 `--rerun-tasks` | **BUILD SUCCESSFUL in 30s**；49 tasks: 49 executed；XML 汇总 **88 suites / 762 tests / 0 failures / 0 errors / 0 skipped** |
| 6 | `./gradlew :app:dependencies --configuration debugRuntimeClasspath --console=plain` | 解析 `androidx.compose.material3:material3:1.4.0`、`androidx.compose:compose-bom:2026.09.00`（未变） |

- 截图测试结果 XML：`app/build/intermediates/debug/testDebugScreenshotTestDefaultTestSuite/results/` 下 `B2ExpandedPreviewsKt.xml` 10 tests（0 fail）、`DesignSystemSmokePreviewKt.xml` 2 tests（0 fail）；合计 12。HTML 报告 `app/build/reports/tests/testDebugScreenshotTestDefaultTestSuite/index.html`。
- 原有 2 张 smoke reference 在 update/validate/rerun 后 SHA-256 完全不变（light `8eb8f3…`、dark `8cb026…`）；未修改 `DesignSystemSmokePreview.kt`。
- **稳定性**：validate 一次通过；`--rerun-tasks` 后 12 项仍全部通过，前后 `shasum -a 256` 清单无 diff（无任何 PNG 被重写）。
- **观察到的 warning（未阻断）**：AGP experimental flag 提示仍在；update/validate 每次出现 1 次 `LayoutlibCallbackQueuesKt ... NoSuchFieldException: mCallbacksByType` 警告（本次在 `DiaryReadLightPreview` 的 STANDARD_ERROR 下），与 §13 的同一已知 warning 一致；没有新增 error。既有编译 warning 未变。日志 `/tmp/b2-expand-*.log`（临时）。
- 构建期间曾临时生成 `DiaryReadWidePreview`（第 13 张）；为使总数落在“约 8–12”范围，已删除该函数及其 PNG 后重新 update/validate，最终 12 张。最终源文件/参考图不含此项。

### 14.3 新增 reference PNG（10 张）

目录：`app/src/screenshotTestDefaultDebug/reference/com/cov/justdiary/ui/screenshot/B2ExpandedPreviewsKt/`

| 文件名 | 像素 | 字节 | SHA-256 |
|---|---:|---:|---|
| `DiaryReadLightPreview_diary_read_light_edebe35a_0.png` | 990×2200 | 223,979 | `ab57f6306af2515b6125f57eeebf5bbd3cbc5ccaa9cca6850d17ce42152132d1` |
| `DiaryReadDarkPreview_diary_read_dark_36939001_0.png` | 990×2200 | 223,898 | `705384a6b52fcc8ff300c1e01d139c2cc6eae13c639f56f6577c59d9ee1d5629` |
| `DiaryFormatBarLightPreview_diary_format_bar_light_a5cfbbcd_0.png` | 1133×440 | 30,574 | `5f206d6fa54ae2c36e6bd530b503a855c52f09f3c6fb01c82c81e9bc455ae2a4` |
| `DiaryFormatBarDarkPreview_diary_format_bar_dark_66c2d7fc_0.png` | 1133×440 | 26,921 | `ff724df64284a8f09f859b84c3ea31451f02ca445ee63cc1d3934379a435f2d7` |
| `HomeDayPanelLightPreview_home_day_panel_light_45aaf2a9_0.png` | 990×1980 | 178,489 | `6db09d638089d5d69f0ab2ab1e4fa32d7cf7671f2d480db87d84aa65d043c829` |
| `HomeDayPanelDarkPreview_home_day_panel_dark_e3e3af14_0.png` | 990×1980 | 181,171 | `44eeded325fad26add4f855c5299dfcd5c7368964c1b3f3c97970548dd8aa878` |
| `HomeDayPanelLargeFontPreview_home_day_panel_large_font_32af7d48_0.png` | 990×1980 | 206,239 | `9b90758c79a270b7653b697a9cf17ab9a47de86ad2df0e5e78ad019cdd5a23c9` |
| `SearchScreenLightPreview_search_screen_light_e85ce041_0.png` | 990×1980 | 147,268 | `baf1a085fb762d8cc23071121781c055125a534118d535a0b4862a9ffb93dd5c` |
| `SearchScreenDarkPreview_search_screen_dark_a47c197b_0.png` | 990×1980 | 148,637 | `6d7c386144e695bfbc4cc352261ee3bec4e51dd1f8ef85adfcbd970c60a5fb60` |
| `SearchScreenWidePreview_search_screen_wide_e895f6b0_0.png` | 2310×1155 | 172,486 | `d3cdd6429a679fd893d678db76c0ed67e24d5275c5855f88efc5f71cb20b6702` |

原有 2 张 smoke reference 不变：`DesignSystemSmokePreviewKt/DesignSystemSmokeLightPreview_design_system_smoke_light_a1028d05_0.png`（990×1760，116,506 B，`8eb8f3…`）、`DesignSystemSmokeDarkPreview_design_system_smoke_dark_92470e5d_0.png`（990×1760，116,995 B，`8cb026…`）。

### 14.4 预览观察（记录，不修）

- **未发现可确认的新增 UI 缺陷**（无横向溢出/文字裁切/明显对比度问题）；深色与浅色均可读。静态 Layoutlib 不等于真机；对比度未做数值测量。
- 预期内滚动/裁切：`DiaryRead` 360×800 以下内容由 `LazyColumn` 继续滚动；`HomeDayPanelLargeFontPreview` 1.5× 下长正文/列表自然换行、在 720 高度下继续向下滚动（可见区域无横向裁切，`Today` 胶囊与日期不重叠）；`SearchScreen` 360dp 的时间筛选行右缘露出下一枚 chip 的一半，是 `horizontalScroll` 的预期行为，840dp 宽屏可见全部；搜索结果摘要按设计省略号截断。
- 宽屏 `SearchScreenWidePreview` 确认 `splitsMasterDetail=true` 时真实走左右分栏（左筛选栏 340dp + 右结果），未见布局异常。
- `DiaryFormatBar` 在 412dp 宽度下 9 个按钮全部可见（384dp 预算成立）；没有在 360dp 下重复验证横向滚动（审计 §3 已有记录）。

### 14.5 本轮变更与提交

- 新增：`app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/B2ExpandedPreviews.kt`、10 张 `B2ExpandedPreviewsKt/*.png`。
- 修改：`.refactor/design-system-audit.md`（§14、§8.6/§11 状态指针）、`.refactor/ROADMAP-3.0.md`（B2 →“静态基线完成，CI 接入暂缓”）、`.refactor/STATE.md`（单独 chore）。
- 未修改：`DesignSystemSmokePreview.kt` 与原有 2 张 reference；`gradle.properties`、`gradle/libs.versions.toml`、`app/build.gradle.kts`、`.github/**`、任何生产业务代码/资源/测试断言。
- 提交：`test: expand Compose screenshot baseline`（预览 + 10 张 PNG + 报告/路线图状态）；随后单独 `chore: update refactor state`（STATE）。
- 下一项：**CI 接入暂缓**（本轮按要求未改）；B3（material3 1.5.0 升级）未开始。B2 静态基线已完成；`B2` 在 ROADMAP 仍保留未勾选（CI 尚未接入），状态文字为“静态基线完成，CI 接入暂缓”。


## 15. B3 结果：material3 1.5.0 升级（已完成）

- 记录时间：2026-12-26（Asia/Shanghai）；起点：`01db4c6 test: add material3 upgrade regression previews`；开工时确认 HEAD 与工作区状态。**升级范围仅一行**：`gradle/libs.versions.toml:9` `material3 = "1.4.0"` → `"1.5.0"`；Compose BOM `2026.09.00`、Compose 1.12.1、Kotlin 2.4.20、AGP 9.5.3、compileSdk 37 **均未变**；未改任何生产业务代码、资源、测试断言或 CI。
- `debugRuntimeClasspath` 解析确认：`androidx.compose.material3:material3:1.5.0`、`material3-android:1.5.0`；`androidx.compose:compose-bom:2026.09.00`；`androidx.compose.ui:ui:1.12.1`。无 import / `@OptIn` 等编译兼容修改需要。**未引入 `MotionScheme` / `MaterialExpressiveTheme`，未补 Typography 的 Emphasized 字段**（留 B4）。

### 15.1 升级前预防性预览（`01db4c6`）

`app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/Material3UpgradePreviews.kt` 新增 6 个 `@PreviewTest`（在 1.4.0 上生成并验证 18 张 reference）：`UpgradeNavigationBarPreview`、`UpgradeDatePickerPreview`、`UpgradeDateRangeSheetPreview`（真实 ModalBottomSheet）、`UpgradeReminderTimeDialogPreview`（TimePicker）、`UpgradePassphraseDialogPreview`（OutlinedTextField）、`UpgradeChipsPreview`（FilterChip/InputChip/AssistChip）。全部使用真实组件与 `JustDiaryTheme`，固定 `dynamicColor=false`、`en-rUS`、尺寸与 fontScale；无 ViewModel/DB/网络/权限。
- 无法可靠静态验证、已记录原因：**NavigationBar 高对比**（M3 无可用高对比 Local，应用 `LocalIncreasedContrast` 不被 M3 消费；且 1.5.0 说明针对 `NavigationItem`，本应用用 `NavigationBarItem`；仅新增默认对比度预览）、**SettingsRows ripple**（按压瞬时态；静态 @PreviewTest 无法可靠捕获，未纳入，也未加测试钩子）。详见 `.refactor/b3-upgrade-diff-report.md` §5。

### 15.2 1.5.0 截图结果与人工接受

- 初次 1.5.0 validate（未 update）：18 tests / **2 failed** / 16 passed：
  - `UpgradeReminderTimeDialogPreview`：**1.68%**；仅 TimePicker 时间输入行的冒号点与 AM/PM 选择器；1.5.0 的 AM/PM 由单条描边分段控件变成两个独立胶囊按钮。
  - `UpgradePassphraseDialogPreview`：**7.91%**；AlertDialog 整个内容区；对话框高度 1188→1155 px（−33），顶部内容下移 16 px、底部动作行上移 17 px；文字/输入框内部排版不变（对齐后行轮廓完全一致）。Observed：1.5.0 默认定向的 `AlertDialog` 高度/动作区间距收紧，无裁切或重叠。
- **人工审查决定（2026-12-26）：接受上述两个截图差异**，原因是 Material3 1.5.0 默认样式变化（TimePicker AM/PM 胶囊按钮；AlertDialog 高度与动作区间距收紧）；**其余 16 张必须保持不变**。完整像素分析、1.4/1.5 对照图与 diff 图见 `.refactor/b3-upgrade-diff-report.md` 和 `.refactor/b3-upgrade-diff/`。
- 接受后实际执行并核对：
  - `:app:updateDebugScreenshotTestDefaultTestSuite` → **BUILD SUCCESSFUL in 8s**；18 张 reference 中**只有**上述 2 张的 SHA-256 变化（`UpgradeReminderTimeDialogPreview_..._d7ff7b5b_0.png` `c07f8192…`→`b97acc4e…`；`UpgradePassphraseDialogPreview_..._6bc72526_0.png` `4e9a4ce6…`→`95db0676…`），**其余 16 张与 1.4.0 完全一致**。
  - `:app:testDebugScreenshotTestDefaultTestSuite` → **BUILD SUCCESSFUL in 7s**，**18 tests / 0 failures / 0 errors / 0 skipped**；`--rerun-tasks` → **BUILD SUCCESSFUL in 14s**，18 tests 全过；18 张 reference SHA 与 update 后一致。
  - `:app:assembleDebug :app:testDebugUnitTest --console=plain` → 直接运行 up-to-date（737ms）；`--rerun-tasks` → **BUILD SUCCESSFUL in 28s**，49 tasks executed，**88 suites / 762 tests / 0 failures / 0 errors / 0 skipped**。（升级后首次完整构建为 47s，结果相同。）
- 其余 16 张未变：B2 的 12 张（smoke/DiaryRead/DiaryFormatBar/HomeDayPanel/SearchScreen）+ `UpgradeNavigationBarPreview`、`UpgradeDatePickerPreview`、`UpgradeDateRangeSheetPreview`、`UpgradeChipsPreview`。`DatePicker`、`ModalBottomSheet`、chips、默认 `NavigationBar` 在 1.5.0 下无像素差异。

### 15.3 警告与后续项

- 新增 **2 条 deprecation warning**（仅 warning，无 error）：
  - `DateRangeSheet.kt:65` — `rememberModalBottomSheetState(skipPartiallyExpanded: Boolean = ..., confirmValueChange: ...): SheetState` is deprecated. Use `rememberBottomSheetState` with Hidden initial value.
  - `ShareSheet.kt:89` — 同一方法同一提示。
  - 本轮**未迁移**（不属于本轮升级范围）；列为 **B4 或 B5 的后续项**：迁移到 `rememberBottomSheetState`（Hidden 初始值）并重新评估两处 `skipPartiallyExpanded = true` / ModalBottomSheet 锚点与语义/视觉；迁移前保留当前 1.5.0 可用行为。
- 其余 warning：既有的 `EditorScreen.kt:655` when 恒真 1 条、测试 `createComposeRule` deprecation 6 条；总 9 条；没有新增 error。无 `@OptIn`/import 兼容修复。
- 范围限制：未验证真机/对比度高对比导航与 ripple 交互；已在 `.refactor/b3-upgrade-diff-report.md` §5 记录。

### 15.4 提交与状态

- `01db4c6 test: add material3 upgrade regression previews`（6 个预防性预览 + 6 张 1.4.0 reference + ROADMAP B2 不再阻塞 B3）。
- `83e6f39 build: upgrade Compose Material3 to 1.5.0`（版本行 + 更新后的 2 张 reference PNG + `b3-upgrade-diff-report.md` + 6 张差异图）。
- 文档/状态提交：`docs: record Material3 1.5 upgrade result`（本文 §15、ROADMAP B2/B3 状态）与 `chore: update refactor state`（STATE）。
- **B3 已完成**；B4 当时未开始（后续第一批结果见 §16）。B2 静态基线完成（CI 接入暂缓）并在 ROADMAP 勾选；`MotionScheme`/`MaterialExpressiveTheme`/Emphasized 当时仍在 B4 待做。CI 未改。


## 16. B4 第一批：主题 token 基础层（零视觉变化；第一批完成，第二批迁移待做）

- 记录时间：2026-12-26（Asia/Shanghai）；起点 HEAD `e0ab580`（B3 后）；本轮仅做 **B4 第一批**，**未做调用点迁移**，未改共享组件样式、首页、编辑器、业务屏幕或 CI，未处理 `rememberModalBottomSheetState` 弃用。改动仅 `ui/theme` 的 token 定义与主题接线。
- 只定义 / 接线的 token：
  - `JustDiaryShapes`（`DesignTokens.kt`）：`extraSmall=4` / `small=8` / `medium=12` / `large=16` / `extraLarge=28`（由 `Radius.bar/small/field/card/panel` 构成）；补 `Radius.small = 8.dp`。在 `JustDiaryTheme` 的 `MaterialTheme(shapes = JustDiaryShapes)` 显式传入；未引入 `MaterialShapes`、`largeIncreased` / `extraLargeIncreased` / `extraExtraLarge`，未改其他 shape 值。
  - `Spacing`：新增 `xxs=2` / `xs=4` / `sm=8` / `md=12` / `lg=16` / `xl=24` / `xxl=32` / `xxxl=48`；旧名 `card=12` / `rowIcon=12` / `hitTarget=48` / `page=16` 原值保留，未替换任何使用点。
  - `JustDiaryElevation`：`flat=0` / `raised=1` / `floating=2` / `modal=6` / `draggingShadow=8` / `draggingTonal=4`；边界宽度 `borderWidth=1.dp` / `borderWidthStrong=1.5.dp`。只定义，未改组件。
  - `JustDiaryMotion`：`FastMs=120` / `DefaultMs=220` / `SlowMs=350` / `MorphMs=600` / `ReducedMorphMs=180`（Int 毫秒）；`JustDiaryEasing`：`Standard=FastOutSlowInEasing`、`Exit=FastOutLinearInEasing`、`Morph=CubicBezierEasing(0.2f,0.75f,0.3f,1f)`、`Linear=LinearEasing`。只定义，未改动画 / 调用点，未用 `MotionScheme.expressive()` 或 `MaterialExpressiveTheme`。
  - `JustDiaryColors` + `LocalJustDiaryColors`（新增 `ui/theme/JustDiaryColors.kt`）：10 个字段均由当前 `ColorScheme` 派生，`contentBorder` 还由 `LocalIncreasedContrast` 决定；`JustDiaryTheme` 用 `CompositionLocalProvider` 提供，未改任何组件颜色引用、fallback 颜色或 dynamic 方案。映射：
    - `imageScrim = scrim`；`onImage = Color.White`（§9.1 唯一的固定白例外，沿用现有三处 `Color.White`，不新增 hex）；`imageSurface = surface.copy(alpha=.82f)`；`scrimBusy = scrim.copy(alpha=.32f)`。
    - `chartFill = primary`；`chartFillTrack = surfaceContainerHighest`；`chartFillMuted = primaryContainer`（按 §9.1 建议；旧调用点 `primary.copy(alpha=.55f)` 本轮未替换）。
    - `contentBorder = if (increasedContrast) onSurfaceVariant else outlineVariant`；`contentBorderStrong = onSurfaceVariant`；`overlayContentDisabled = onSurface.copy(alpha=.38f)`。
  - `justDiaryTypography(fontScale)`：补齐 1.5.0 新增的 15 个 `*Emphasized` 角色，全部与普通角色一样经 `scaledRole()` 缩放到相同逐档封顶；未改现有 15 个普通角色的字号/字重。`Typography()` 的默认 emphasized 值不会绕过 `DynamicTypeMetrics`。
- 新增/更新单测（**+9 tests**，2 个新 suite；合计 **90 suites / 771 tests**）：
  - `DesignTokensTest` +5：`JustDiaryShapes` ↔ `Radius` 对应及 5 个值、`Radius.small=8`；`Spacing` 8 档与旧别名；`JustDiaryElevation` 值；`JustDiaryMotion` 数值；`JustDiaryEasing` 曲线采样。
  - `DynamicTypeMetricsTest` +1：15 个 emphasized 角色在 fontScale=1 / 1.3 / 2 / 3 均走 `scaledRole()` 且不超过 `DynamicTypeMetrics.ceilingForSize`。
  - 新 `JustDiaryColorsTest`（2）：light/dark 派生、contrast 切换；新 `ThemeTokenWiringTest`（1，Robolectric）：`JustDiaryTheme` 实际提供 `MaterialTheme.shapes`、`LocalJustDiaryColors` 与 typography。新测试使用 `androidx.compose.ui.test.junit4.v2.createComposeRule`，未新增旧 API 弃用 warning。
- 验证结果：
  - 截图（**未运行 update**）：`./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain` → **BUILD SUCCESSFUL in 8s**（2 executed, 30 up-to-date），**18 tests / 0 failures / 0 errors / 0 skipped**；`--rerun-tasks` → **BUILD SUCCESSFUL in 13s**（32 executed），18 tests 全过；18 张 reference PNG 的 SHA-256 与改动前逐一一致，**没有任何视觉变化**。
  - `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL in 17s**（4 executed, 45 up-to-date），**90 suites / 771 tests / 0 failures / 0 errors / 0 skipped**；`--rerun-tasks` → **BUILD SUCCESSFUL in 26s**（49 executed），同样 **90 / 771 / 0 / 0 / 0**（原 88/762 全部保留通过）。
  - 警告：全量重编译共 31 条既有 warning（含 2 条 `rememberModalBottomSheetState`、`EditorScreen.kt:655`、既有 `createComposeRule` 旧 API 等）；**B4 新改/新增文件 0 warning**，无新 error；2 条弃用仍按 B3 决定不修（B4/B5 后续项）。
- 明确未做 / 后续：B4 第二批调用点迁移（`MaterialTheme.shapes` 替换、`LocalJustDiaryColors` 接 `DiaryCard` / 图片 / 图表 / 遮罩、`Spacing` 使用点、emphasized 采用）；共享组件样式；`MotionScheme` / `MaterialExpressiveTheme`；`rememberModalBottomSheetState` 弃用迁移。**ROADMAP 的 B4 保持未勾选：「第一批完成，第二批迁移待做」**；B5–B6 未开始。
- 提交：本批 `feat(theme): add design token foundation`（代码 + 单测 + 本文 §16 + ROADMAP B4 状态）；随后 `chore: update refactor state`（STATE）。


## 17. B4 第二批：共享组件 / Settings / Search 等值采用 token（B4 已完成）

- 记录时间：2026-12-26（Asia/Shanghai）；起点 HEAD `f4b6000`；范围：`ui/components`（AnchoredMenu / Components / DateRangeSheet）、`SettingsScreen` / `SettingsRows` / `SettingsDialogs`、`SearchScreen`。**只做等值替换**，不改数值/外观；未改 HomeScreen、编辑器或其它页面，未处理 `rememberModalBottomSheetState` 弃用，未接入 `MotionScheme` / `MaterialExpressiveTheme`。未运行 screenshot `update`。
- 共净增 **70 处 token 引用**，覆盖 **7 个生产文件**（按生产代码 token 引用计；注释、导入语句不计）：
  | 文件 | token 引用 | 主要采用 |
  |---|---:|---|
  | `AnchoredMenu.kt` | 3 | `MaterialTheme.shapes.extraSmall`、`JustDiaryElevation.floating` ×2 |
  | `Components.kt` | 15 | DiaryCard/BusyOverlay shape、边框颜色与宽度、AssistPill elevation/border、5 处 spacing、scrimBusy |
  | `DateRangeSheet.kt` | 10 | OutlinedCard `medium`、9 处 spacing（含 `hitTarget`） |
  | `SearchScreen.kt` | 20 | 搜索框 `medium`、19 处 spacing（含 `hitTarget`） |
  | `SettingsScreen.kt` | 10 | 7 处 `Spacing.lg`、2 处 `md`、1 处 `xl` |
  | `SettingsRows.kt` | 9 | 3 处 `md`、3 处 `rowIcon`、3 处 `xxs` |
  | `SettingsDialogs.kt` | 3 | 2 处 `sm`、1 处 `hitTarget` |
  | **合计** | **70** | **Spacing 55 + shapes 5 + `JustDiaryElevation` 7 + `LocalJustDiaryColors` 3** |

- 等值映射（无视觉变化）：
  - **形状（5 处）**：`DiaryCard` → `MaterialTheme.shapes.large`（16）；`BusyOverlay` → `extraLarge`（28）；DateRangeSheet 的 `OutlinedCard` 与 SearchScreen 的 `OutlinedTextField` → `medium`（12）；`AnchoredMenu` 的 Surface → `extraSmall`（4）。原先的 `RoundedCornerShape(Radius.card/panel/field)` 与 `MenuDefaults.CornerRadius` 均为同值。自绘 `CircleShape`、`SkeletonRows` 的 7dp clip 等保持原样（无对应 M3 shape token）。
  - **间距（55 处）**：`Spacing.sm/md/lg/xl/xs/xxs` 分别替换等值的 8/12/16/24/4/2dp `padding`、`PaddingValues`、`Arrangement.spacedBy`、`PageHeader.verticalPadding`；`SettingsRows` 的 IconBadge↔文字 12dp 用语义旧名 `Spacing.rowIcon`；`DateRangeSheet` / `SearchResultRow` / `SettingsOptionDialog` 的 48dp 最小触控高度用旧名 `Spacing.hitTarget`。`Spacing.page/card` 原已使用，未改。未替换 6/10/14/20/36dp 等半档/局部值，也未动 SearchScreen 的 340/160dp 宽度、`rowMinHeight()` 的 56/48dp 与 `MenuDefaults` 的几何。
  - **高度 / 边界（7 处 token 引用）**：`DiaryCard` 边框宽度 → `borderWidth` / `borderWidthStrong`（原 1 / 1.5dp）；AssistPill 的 `borderWidth = 1.dp` → `borderWidth`，`elevation = 1.dp` → `raised`；BusyOverlay `shadowElevation = 6.dp` → `modal`；AnchoredMenu `shadowElevation` / `tonalElevation = MenuDefaults.Elevation`（2dp）→ `floating`。`MenuDefaults` 对象未改；`CornerRadius` / `Elevation` 字段保留，其与 `JustDiaryShapes.extraSmall` / `JustDiaryElevation.floating` 的等值关系由 `DesignTokensTest` 锁定。
  - **颜色（3 处 token 引用）**：`DiaryCard` 的增强对比 if/else 改用 `LocalJustDiaryColors.current.contentBorder` / `contentBorderStrong`（普通 `outlineVariant` / 高对比 `onSurfaceVariant`，宽度同上）；`BusyOverlay` 的 `scrim.copy(alpha = .32f)` 改用 `scrimBusy`。值逐项相同。
- 明确跳过 / 未用（记录，未改）：
  - **`chartFillMuted`**：现有调用点仍是 `primary.copy(alpha = .55f)`，而 token 按 §9.1 是 `primaryContainer`，会改变颜色，**本轮不替换**。
  - **`imageScrim` / `onImage` / `imageSurface` / `chartFill` / `chartFillTrack` / `overlayContentDisabled`**：范围内没有等值调用点（目标在 DiaryImagePreview / DiaryImageCard / EditorScreen / Footprint* / DiaryTopBar，均不在本轮范围）；本轮未使用。
  - **`outlineVariant` 细线/边框**：SearchScreen 的 2 处 `HorizontalDivider`、SettingsRows 的 `RowDivider`、AssistPill 的 `borderColor` 未换成 `contentBorder`——`contentBorder` 在高对比下会变 `onSurfaceVariant`，不是所有状态都等值。
  - **未用 token**：`JustDiaryShapes.small`（范围内无 8dp 形状）；`Spacing.xxl`（无 32dp 间距）/`Spacing.xxxl`（48 已按触控用 `hitTarget`）；`JustDiaryElevation.flat`（无显式 0 elevation）、`draggingShadow` / `draggingTonal`（FootprintScreen 在范围外）；`JustDiaryMotion.*` 与 `JustDiaryEasing.*`（范围内无显式等值 duration/easing；SearchScreen `fadeIn()/fadeOut()` 用 Compose 默认，未替换）。
  - 半档与几何保持原样：`SettingsRows` 10dp（大字号行内边距）与 `rowMinHeight` 的 56/48dp、`SettingsDialogs` 6dp/480dp、`DateRangeSheet` 14/6/20dp、`Components` 3/5/10/20/36dp、`SearchScreen` 10/44/56dp 与宽度等。`MenuDefaults` 其它几何未动。
- **必要的测试支撑**：`DiaryCard` / `SearchScreen` 等被既有单测直接渲染时不一定包 `JustDiaryTheme`；首次单测出现 14 个 `LocalJustDiaryColors is not provided` 失败。给 `LocalJustDiaryColors` 加了与 `MaterialTheme` 默认 light scheme 一致的**默认派生 fallback**（生产路径仍由 `JustDiaryTheme` 提供当前 colorScheme + 对比度；无包装只用于测试/预览），并加一条回归断言。不是在替换处加颜色字面量。
- 单测（**90 suites / 773 tests / 0 failures / 0 errors / 0 skipped**）：在上一批 90/771 的基础上 +2：`DesignTokensTest` 增 `anchored menu local metrics match the adopted theme tokens`（等值）；`ThemeTokenWiringTest` 增无 `JustDiaryTheme` 包装时的 light fallback。原 90/771 全部保留通过。
- 验证：
  - 截图：`./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain` → **BUILD SUCCESSFUL in 8s**（3 executed, 29 up-to-date），**18 tests / 0 fail / 0 error / 0 skip**；`--rerun-tasks` → **BUILD SUCCESSFUL in 12s**（32 executed），18 tests 全过；18 张 reference PNG 的 SHA-256 与改动前逐一一致（**零视觉变化**，未 update）。
  - `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL in 15s**（2 executed, 47 up-to-date）；`--rerun-tasks` → **BUILD SUCCESSFUL in 25s**（49 executed），**90 / 773 / 0 / 0 / 0**。
  - 警告：全量重编译 31 条既有 warning（2 条 `rememberModalBottomSheetState`、`EditorScreen.kt:655`、既有 `createComposeRule` 等）；B4 新改文件无新增 warning（`DateRangeSheet.kt` 的既有弃用因删 import 从 :65 变为 :64）；无新 error；弃用仍未修。
- 提交：`feat(theme): adopt design tokens in shared and pilot controls`（本批代码 + 等值单测 + 本文 §17 + ROADMAP B4 完成）；随后 `chore: update refactor state`。
- **B4 已完成**：token 层已建立，共享组件与 Settings / Search 已试点；仍未迁移的其它调用点交给 B5（ROADMAP B5 已注明接手）。**B5 未开始**；`MotionScheme` / `MaterialExpressiveTheme` 与 `rememberModalBottomSheetState` 迁移未做；CI 未改。


## 18. B5 第一批：D2 共享组件归位（B5 进行中，仍未勾选）

- 记录时间：2026-12-26（Asia/Shanghai）；起点 HEAD `4140a27`。只做 **D2**；不改组件逻辑、样式、文案或注释语义；未做 D1、D3–D8、动效 / reduce-motion、`rememberModalBottomSheetState` 迁移；未运行 screenshot `update`。
- 迁移（`ui/diary` → `ui/components`）：
  | 原文件 | 现在 | 随组件搬的 helper / 类型 |
  |---|---|---|
  | `DiaryImageCard.kt` | `ui/components/DiaryImageCard.kt` | private `SingleImageFrame` / `MultiImagePager` / `ImageFrameContent` 留同文件；`ImagePreviewOrigin` 另抽（见下） |
  | `LocationCard.kt` | `ui/components/LocationCard.kt` | `LocationCardMetrics`（EditorScreen 共用）随文件 |
  | `BlockMarkers.kt` | `ui/components/BlockMarkers.kt` | private `MarkerCheckbox` / `markerTopPadding` 随文件 |
  | `BlockGeometry.kt` | `ui/components/BlockGeometry.kt` | 整个对象（已被 home 的 `HomeDayPanel` 使用，MarkerRow 依赖；阅读 / 编辑 / 首页三面共用） |
  | `ReadLayout.kt` | `ui/components/ReadLayout.kt` | 仅共享的 `ReadLayout` object 迁走；**diary-only `DiarySearch` + `DiaryScroll` 拆到新 `ui/diary/DiarySearch.kt`**（仍属 `ui.diary`，同包调用方无需改 import） |
  | `DiaryImagePreview.kt` 内 `ImagePreviewOrigin` | 新 `ui/components/ImagePreviewOrigin.kt` | 共享 `DiaryImageCard` 的 public 签名需要它；数据类与 KDoc 原样 |
- 为什么迁这些 helper：`BlockGeometry` 与 `ReadLayout` 已实际被阅读页、首页日面板/编辑态共用（迁前 `HomeDayPanel` 反向 import `ui.diary`），`ImagePreviewOrigin` 是共享 `DiaryImageCard` 的 public 参数类型；`DiarySearch` / `DiaryScroll` 只被 diary 阅读/搜索使用，**留在 diary**。因此没有为了 D2 把 diary-only 搜索逻辑塞进 components。
- import / 调用点更新：
  - `DiaryReadScreen.kt` +6：`BlockGeometry`、`DiaryImageCard`、`ImagePreviewOrigin`、`LocationCard`、`MarkerRow`、`ReadLayout`（原有 `AppIcons` / `DiaryCard` 保留）。
  - `EditorScreen.kt` +4：`BlockGeometry`、`ImagePreviewOrigin`、`LocationCardMetrics`、`ReadLayout`。
  - `EditorSpans.kt` +2：`BlockGeometry`、`ReadLayout`；`EditorTextArea.kt` +2：`BlockGeometry`、`ImagePreviewOrigin`；`DiaryEditText.kt` +1：`ImagePreviewOrigin`。
  - `DiaryImagePreview.kt` +1 import `ImagePreviewOrigin`，删除同文件内 data class（代码原样移到 components）。
  - `HomeDayPanel.kt`：`BlockGeometry` / `DiaryImageCard` / `LocationCard` / `MarkerRow` / `ReadLayout` 5 条 import 从 `ui.diary` 改为 `ui.components`。
  - 测试：`ReadLayoutTest.kt` + `ReadLayout` import；`EditorMarkerRenderTest.kt` + `BlockGeometry` import（原本靠同包可见）；其他测试无需改。
  - 搬走的文件里删掉已同包的旧 import：`DiaryImageCard` 的 `AppIcons`；`LocationCard` 的 `AppIcons` / `locPrecisionLabel`；新 `DiarySearch.kt` 加 `ReadLayout` + 所需 model/service/Locale import。
- 包依赖检查：
  - `ui/components` 中 `ui.diary` import / 引用：**0**；`ui/home` 中 `ui.diary` import：**0**（迁前 `HomeDayPanel` 有 5 条）；`ui/diary` 可正常 import `ui.components`；无循环依赖。`RootScreen` 的 `DiaryPageScreen` 导航 import 未动（不属于 components）。
  - 逐行校验：`BlockGeometry` / `BlockMarkers` / `DiaryImageCard` / `LocationCard` 去掉 `package` 与 `import` 行后的正文与旧文件逐行相同；`ReadLayout` 的共享前缀与 `DiarySearch` 后缀也与旧文件一致；`ImagePreviewOrigin` 与旧定义一致。`git` 识别 5 个 rename（`BlockGeometry` / `BlockMarkers` / `DiaryImageCard` / `LocationCard` / `ReadLayout`），另有 2 个新文件（`ImagePreviewOrigin.kt` / `DiarySearch.kt`）。**未改任何逻辑、样式、文案或注释语义。**
- 验证：
  - `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL in 20s**（9 executed, 40 up-to-date），**90 suites / 773 tests / 0 failures / 0 errors / 0 skipped**；`--rerun-tasks` → **BUILD SUCCESSFUL in 26s**（49 executed），同样 **90 / 773 / 0 / 0 / 0**。
  - `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain` → **BUILD SUCCESSFUL in 7s**（2 executed, 30 up-to-date），**18 tests / 0 fail / 0 error / 0 skip**；`--rerun-tasks` → **BUILD SUCCESSFUL in 13s**（32 executed），18 tests 全过；18 张 reference SHA-256 与改动前逐一一致（**零视觉变化**，未 update）。
  - 警告：31 条既有 warning 未新增；`EditorScreen.kt` 既有 `when` 警告因新增 import 从 :655 移至 :659；`DateRangeSheet.kt` 既有弃用仍在 :64；无新 error。
- 文档链接：`performance-baseline.md` Q2 的 `ReadLayout.kt:285`（`findMatches`）改链到 `DiarySearch.kt:54`（该函数随 diary-only 搜索留在 diary）；`verify_docs.py` 通过。
- 未做 / 后续：**D1、D3–D8 本轮不实施，转入 3.0 设计实施阶段评估**（D9/D10 仍不建议合并）；B5 第二批（统一 reduce-motion 入口、补 tab / 搜索摘要 / 翻页 settle / 滚动等动效）与 B4 尚未迁移的其它调用点仍待做；`rememberModalBottomSheetState` 弃用未修。**B5 仍未勾选**；B6 未开始。
- 提交：`refactor(ui): move shared cards to components`（文件移动 + import + 单测 import + 本文 §18 + ROADMAP B5 第一批状态）；随后 `chore: update refactor state`。


## 19. B5 第二批：统一 reduce-motion、motion token 与 bottom sheet API（B5 已完成）

- 记录时间：2026-12-26（Asia/Shanghai）；起点 HEAD `635c043`。只做 reduce-motion 统一、等值 motion token 采用、两处 `rememberModalBottomSheetState` 迁移与稳定单测；未做 D1、D3–D8（延后），未做 B6 / 真机验证，未改任何 UI 数值或布局。
- **统一入口**：新增 `ui/theme/ReduceMotion.kt` 的 `@Composable fun rememberReduceMotion()`；判据 = `LocalReduceMotion.current || !ValueAnimator.areAnimatorsEnabled()`（与原 HomeScreen 的合并方式一致）。`LocalReduceMotion` 的 provider / `isReduceMotionEnabled` 语义未变；原有 5 个 `LocalReduceMotion.current` 读取点（HomeScreen、RootScreen、FootprintScreen、DiaryImagePreview ×2）全部改走 helper，新 reduce 点也只用 helper；生产代码中 `LocalReduceMotion.current` 只剩 helper 内部。
- **补上的 reduce 分支（正常路径逐项保持）**：
  | 位置 | 原正常 spec | reduce 行为 |
  |---|---|---|
  | `RootScreen` tab `AnimatedContent` | `tween(180)` fadeIn + `tween(120→FastMs)` fadeOut，default FOSI | `fadeIn(snap()) togetherWith fadeOut(snap())` + `.using(null)`（无 size transform） |
  | `RootScreen` 日记层 `AnimatedVisibility` | enter 260 slide + 220→`DefaultMs` fade；exit 240 slide | enter `visibilityFadeIn(snap())`；exit `slideOutHorizontally(snap())`（保留原有 enter 无 slide / exit 有 slide 的形态） |
  | `SearchScreen` 摘要行 `AnimatedVisibility` | 默认 `fadeIn()` / `fadeOut()` | `fadeIn(snap())` / `fadeOut(snap())` |
  | `MonthFlowCanvas` 滚动条 alpha | `tween(180, Standard)` | `snap()`；700ms 隐藏等待逻辑不变 |
  | `HomeScreen` 翻年 settle | 220→`DefaultMs` / 180 cancel + `Standard` | `snap()`（`dragPagerSettleSpec`） |
  | `HomeCalendarLayers` 翻周 settle | 220→`DefaultMs` / 180 cancel + `Standard` | `snap()`（同一 `dragPagerSettleSpec`） |
  | `MonthFlow` 外部跳月 | 300 + `Standard` | `snap()`（`monthFlowJumpSpec`） |
  | `MonthFlowPhysics` 松手惯性 | spring(damping 1.14 / stiffness 130 / visibilityThreshold 0.5) + initialVelocity | `snap()`（`monthFlowFlingSpec`）；**目标仍是同一个 `projectedTarget`**，仍走同一 `animateOffset → onSettle → animJob 清理` 路径；仅 reduce 时把 `initialVelocity` 设为 0。无额外状态机、最终 offset 与 onSettle 的 dominant index 一致。 |
  | `DiaryReadScreen` 命中定位 | `animateScrollToItem(index, -viewport/3)` | `scrollToItem(index, -viewport/3)`，索引与偏移相同 |
  - 既有 reduce 点保持：Home morph 的 180ms 降级、FootprintScreen 的 `tween(0)`、DiaryImagePreview 的 snap 分支；这些现在也走 `rememberReduceMotion()`。
  - **morph 保留**：600ms + iOS cubic 现在由 `JustDiaryMotion.MorphMs` / `JustDiaryEasing.Morph` 表达（值不变）；180ms reduce 分支用 `ReducedMorphMs` + `Linear`；`-slow-morph` 3000ms 仍用 `DebugFlags.SLOW_MORPH_DURATION_MS` + `Linear`。其它 180ms（翻页取消 / 滚动条 / 图片预览 fly-out 与回弹）没有误用 `ReducedMorphMs`，保持原字面量 / 本地常量。300ms（跳月）、200ms（图片预览关闭）、260 / 240ms（日记层 slide）无同值 token，继续保留本地常量/字面量。
- **motion token 采用**：生产代码新增 `JustDiaryMotion` 9 处引用（5 个值各用到：FastMs / DefaultMs / SlowMs / MorphMs / ReducedMorphMs）与 `JustDiaryEasing` 21 处引用（Standard 16 / Exit 2 / Linear 2 / Morph 1，四个 token 都用到）；全部按对应原值替换，无新数值。新增 `ui/home/HomeMotion.kt` 集中 5 个规格选择函数（`homeMorphSpec`、`dragPagerSettleSpec`、`monthFlowJumpSpec`、`flowScrollIndicatorSpec`、`monthFlowFlingSpec`），以便不依赖时间/帧率地断言 reduce 分支。`FootprintScreen` 的 220 / 350 也改为 `DefaultMs` / `SlowMs` 并显式 `Standard`。
- **bottom sheet API 迁移**：`DateRangeSheet.kt:65` 与 `ShareSheet.kt:90` 从 `rememberModalBottomSheetState(skipPartiallyExpanded = true)` 改为
  `rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))`。
  1.5.0 中 `SheetState.skipPartiallyExpanded` 由 `enabledValues` 推导；没有 PartiallyExpanded 时 `isPartiallyExpandedAnchorAvailable` 必为 false，`calculatePartiallyExpandedOffset` / `shouldPromoteToExpanded` 与该锚点无关；初始值 Hidden 与原 API 一致，`confirmValueChange` 仍为默认 `{ true }`。新 flag 的 deterministic 行为只影响 PartiallyExpanded 锚点，故两处锚点等价。`BottomSheetStateMigrationTest` 断言：初始 Hidden、`hasPartiallyExpandedState == false`、`partialExpand()` 抛 `IllegalStateException`。仓库内 生产代码中的 `rememberModalBottomSheetState` 调用归零（仅测试 KDoc 提到旧 API），两条弃用 warning 随之消失（31 → 29 条既有 warning）；`ModalBottomSheet` 调用与视觉无改。
- **新增测试**（**+3 suites / +8 tests → 93 suites / 781 tests**）：
  - `ReduceMotionTest`（1）：`reduceMotionFor` 真值表（local / animator 任一为真）。
  - `HomeMotionTest`（4）：morph 的 600ms + Morph / 180 Linear / 3000 Linear 与 reduce 优先；翻页 settle 的 reduce Snap / 正常 220 与 180 + Standard；跳月 300 与滚动条 180 的 reduce Snap；松手惯性的 Spring 参数与 reduce Snap。
  - `BottomSheetStateMigrationTest`（1，Robolectric）：新 `rememberBottomSheetState` 的 Hidden 初始值、不含 PartiallyExpanded、partialExpand 被拒。
  - `ThemeTokenWiringTest` +2：`rememberReduceMotion()` 在 `LocalReduceMotion=true` 时返回 true；local=false 时跟随 `ValueAnimator.areAnimatorsEnabled()`。
  - 上述测试都是纯函数 / `AnimationSpec` 类型与参数断言 / Robolectric 组合断言，不依赖真实时间、延迟或设备帧率。
- **验证**：
  - `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL in 17s**（4 executed, 45 up-to-date），**93 suites / 781 tests / 0 failures / 0 errors / 0 skipped**；`--rerun-tasks` → **BUILD SUCCESSFUL in 29s**（49 executed），同样 **93 / 781 / 0 / 0 / 0**。
  - `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain` → **BUILD SUCCESSFUL in 7s**（2 executed, 30 up-to-date），**18 tests / 0 failures / 0 errors / 0 skipped**；`--rerun-tasks` → **BUILD SUCCESSFUL in 15s**（32 executed），18 tests 全过；18 张 reference SHA-256 与改动前逐一一致（**零视觉变化**，未 update）。
  - 警告：31→**29 条既有 warning**（两条 `rememberModalBottomSheetState` 弃用消失）；无新增 error；既有 `EditorScreen` / `createComposeRule` / `EditorCardAccessibilityHelper` 等 warning 仍在。`rememberReduceMotion` / `HomeMotion` / 新测试未产生 warning。
- **未覆盖（记录，不假装已做）**：
  - **直接跟手手势**：DiaryPageScreen 的 `PredictiveBackHandler` 跟手右移、MonthFlow / WeekStrip / HomeScreen 的拖动本身仍跟手（reduce 只影响松手后的 settle / fling）；本轮按要求不改手势模型。
  - **Material 3 自带组件默认动效**（NavigationBar 指示器、FilterChip、Switch、AlertDialog、ModalBottomSheet、Snackbar、ProgressIndicator、ripple 等）仍由 material3 1.5.0 控制，未逐项覆盖；系统 `MotionDurationScale` / `ValueAnimator` 只能整体影响。
  - `DiaryEditText` 的 Android `ValueAnimator` 越界回弹直接读 `areAnimatorsEnabled()`（非 Composable；不在 `rememberReduceMotion` 路径内），保持原样；`MonthFlowCanvas` 的 700ms 隐藏等待不是动画，保持原样。
  - **D1、D3–D8 延后**，转入 3.0 设计实施阶段评估；D9/D10 仍不建议合并。B6 未开始。
- 提交：`refactor(motion): unify reduce-motion handling`（同一提交也包含 motion token 采用、两处 bottom-sheet API 迁移、新测试、本文 §19 与 ROADMAP B5 完成状态）；随后 `chore: update refactor state`。


## 20. B6 第一批：无障碍语义与触控目标修复（B6 进行中，第一批完成）

- 记录时间：2026-12-27（Asia/Shanghai）；起点 HEAD `566fa53 chore: update refactor state`。本轮只做无障碍语义与触控目标，优先高影响 / 小改动；不做视觉改版、不做大字号 / 高对比全量、不做性能测量。B6 仍未勾选；第二批（大字号 / 高对比）与第三批（性能测量）待做。
- **触控目标（已修）**：
  - **阅读页待办整行**（高优先）：`DiaryReadScreen.TodoRow` 的 `MarkerRow` modifier 在 `toggleable` 之前加 `.heightIn(min = Spacing.hitTarget)`（48dp）。`MarkerRow` 的 `verticalAlignment=Top`、文字样式、颜色、勾选框尺寸不变；整行的未裁剪高度由 ~24dp 变为 48dp。检查调用点：`MarkerRow` 只有 `DiaryReadScreen` 的待办（可点）与 `HomeDayPanel` 的只读预览（不可点，未改）；没有其它 `toggleable` 待办。
  - **段落样式菜单** `BlockStyleMenuButton`：`FormatBarMetrics.MenuWidth` 46 → 48dp；`TotalWidth` 384 → 386dp（公式 48 + 40×8 + 5×2 + 8），仍在 412dp 预算内。`DiaryFormatBarTest` 断言 9 个控件未裁剪高度 ≥48dp、样式菜单宽 ≥48dp、`TotalWidth <= 412.dp`。
  - **未修（逐项记录、延后，不硬塞）**：
    - `FormatButton` 40×48dp（×8）：高度已 48dp；8 个各补到 48dp 宽后总宽 **450dp**（48 + 48×8 + 10 + 8），超过 412dp 可用宽；该 Row 是 `horizontalScroll`，会变成需横滑才能看到末尾按钮并改变整栏视觉节奏。保持 40×48，留到下一批重新设计间距 / 分组。
    - 月历日格最小行高 44dp（`CalendarLayout.MIN_CELL_H = 44f`、`DAY_CELL_NO_LUNAR_H=44f`）：改成 48 会改 `cellH`、6 行总高、月流/morph 度量、农历行和大量几何钉值，按指示留到下一批。
    - 单图卡最小高 40dp（`ReadLayout.IMAGE_MIN_HEIGHT = 40.0`，`DiaryImageCard.heightIn(min=40).aspectRatio(ratio)`）：改 48 会改宽图高度与 `imageDisplayHeight` 几何契约 / 裁切风险；本轮不改，留到下一批。
- **语义（已补）**：
  - **heading**：`PageHeader` 标题、`SectionTitle`，以及阅读页 Hero 卡（整张合并节点，承载日期标题）。`PageHeaderTest` 断言 PageHeader/SectionTitle `isHeading()`、副标题不是 heading；`DiaryReadScreenTest` 断言 Hero 卡的日期标题是 heading。
  - **AnchoredMenu**：新增可选 `paneTitle: String? = null`，Surface 面板设置 `paneTitle`；`EditorScreen` 两处分别传 `editor_tool_style`（段落样式）与 `card_actions`（卡片操作）。透明遮罩的 `clickable` 补 `onClickLabel = a11y_close`（「Close / 关闭」）。不改焦点、不新增 focus 约束、不换窗口；`AnchoredMenuA11yTest` 断言 paneTitle、遮罩 onClickLabel、点遮罩仍关闭菜单。**焦点约束（初始焦点 / 焦点锁在菜单内）未做，记录为后续（风险较高）。**
  - **InputPill**：`InputChip` 的 modifier 加 `Modifier.semantics { onClick(label = a11y_remove_item(text), action = null) }`（Material3 Surface 文档推荐的 onClickLabel 合并方式；action 留空，实际点击仍由 InputChip 的 clickable 执行）。新增 `a11y_remove_item`（`Remove %1$s` / `移除 %1$s`）；`ComponentsA11yTest` 断言标签与「带标签的点击仍执行 onRemove」。
  - **DateRangeSheet 日期字段**：`RangeDayField` 对 `OutlinedCard` 设置 `contentDescription = a11y_date_field(label, 当前日期 / search_time_pick)` 与 `onClick(label = search_time_pick, action=null)`；内部 Row 用 `clearAndSetSemantics {}` 防止读屏再念一遍图标 / 日期文本，可见标签 Text 仍是独立节点。新增 `a11y_date_field`（`%1$s: %2$s` / `%1$s：%2$s`）；`RangeDayField` 从 private 放宽为 internal 供测试（无行为变化）；`DateRangeFieldA11yTest` 断言字段名 + 值、空值时的「Pick a date」描述与 onClickLabel。
  - **liveRegion**：`BusyOverlay` 的文本节点加 `LiveRegionMode.Polite`（保留原有 `paneTitle`）；搜索页 `CountBadge` 计数节点改为 `semantics(mergeDescendants=true) { liveRegion = LiveRegionMode.Polite }`（两处 PageHeader 共用 `countBadge()`）。**M3 1.5.0 `SnackbarHost` 已自带 `liveRegion = LiveRegionMode.Polite`（`SnackbarHost.kt:366`），未再给 Snackbar/宿主重复添加。** 测试：`ComponentsA11yTest`（busy）、`SearchScreenTest`（计数）。
  - **SettingsRows 逗号**：`ValueRow` 的 action 描述从写死 `"$title ${value}，${actionLabel}"` 改为 `stringResource(R.string.settings_value_action_description, title, value, actionLabel)`；英文 `,`、中文 `，` 随资源 locale 切换。新增 `settings_value_action_description`（`%1$s %2$s, %3$s` / `%1$s %2$s，%3$s`）。`SettingsRowsA11yTest` 在默认英文与 `@Config(qualifiers="zh-rCN")` 中文两种 locale 下断言完整 contentDescription。
  - **新增字符串资源（3 个 × 2 语言）**：`a11y_remove_item`、`a11y_date_field`、`settings_value_action_description`，写入 `res/values/strings.xml` 与 `res/values-zh-rCN/strings.xml`。
- **测试**：**+4 suites / +9 tests → 97 suites / 790 tests / 0 failures / 0 errors / 0 skipped**：
  - 新 `ComponentsA11yTest`（2：InputPill remove onClickLabel + 点击仍生效；BusyOverlay polite liveRegion + paneTitle）。
  - 新 `AnchoredMenuA11yTest`（1：paneTitle + 遮罩关闭 onClickLabel + 点遮罩关闭）。
  - 新 `DateRangeFieldA11yTest`（2：字段描述含标签与值 + pick onClickLabel；空值描述）。
  - 新 `SettingsRowsA11yTest`（2：英文逗号 / 中文逗号随 locale）。
  - `PageHeaderTest` +1（PageHeader/SectionTitle heading、副标题不 heading）；`DiaryFormatBarTest` +1（9 控件高度 ≥48、样式菜单宽 ≥48、TotalWidth≤412）；`DiaryReadScreenTest` 现有待办用例 + 未裁剪高度断言与 Hero heading 断言；`SearchScreenTest` 现有用例 + 计数 liveRegion 断言。
  - 测试全部是语义配置 / `getUnclippedBoundsInRoot`（`assertHeightIsAtLeast` / `assertWidthIsAtLeast`）/ Robolectric 断言，不依赖真实时间或帧率。新测试使用 `junit4.v2.createComposeRule`，不新增弃用 warning。
  - **测试夹具稳定性（非业务代码）**：首次全量跑在 00:10 左右遇到既有 `DiaryPageStateTest` 14 个 NPE（`seedToday` 用 `now - 1h` 写入，跨过 00:00 后落到前一天，`getDiaryByDay(todayKey())` 为 null）。已在干净基线 `566fa53` 的临时 worktree 复现同一 14 failed，确认与 B6 业务改动无关；将 `seedToday` 的种子时间改为「今日正午」`todayNoonMillis()`（新增 helper，与既有 `yesterdayNoonMillis` 同型）后该测试全过。**只改测试夹具，不改生产逻辑。**
- **截图（仅触控目标导致，已审查接受）**：
  - 初次 validate：**18 tests completed, 4 failed**（正好是 `DiaryRead` light/dark + `DiaryFormatBar` light/dark）；其余 14 张 SHA-256 不变。详细像素证据与 before/after/diff 副本见 [b6-batch1-touch-target-diff-report.md](b6-batch1-touch-target-diff-report.md) 与 `b6-batch1-diff/`。
  - `DiaryRead`（light 41,863 px / 1.92%，dark 41,850 px / 1.92%，bbox x 44–945 / y 2018–2199）：只有底部待办区变高，`Call mum` 完整可见，下一张卡移到可滚动视口下方；无文字裁切 / 重叠。`DiaryFormatBar`（light 6,982 px / 1.40%，dark 7,203 / 1.44%，bbox x 73–1049 / y 165–274）：仅控件带整体重排约 1dp；无裁切 / 重叠。
  - 审查后 update → 仅这 4 张 reference 变化，其余 14 张不变；再 validate（6s）与 validate `--rerun-tasks`（12s）**18 tests 全过**；最终 `--rerun-tasks` validate（13s）18 张 SHA 与 update 后一致。4 张新 reference 哈希：`DiaryReadLight` `492d0903…`、`DiaryReadDark` `459926d8…`、`DiaryFormatBarLight` `3a18e8ea…`、`DiaryFormatBarDark` `732b4132…`（完整哈希见报告 §1 / `b6-batch1-diff/preview-hashes.txt`）。
- **验证**：
  - `./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 24s**（49 executable / 49 executed）；**97 suites / 790 tests / 0 failures / 0 errors / 0 skipped**。
  - `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 13s**（32 executed）；**18 tests 全过**，18 张 reference SHA 与接受后的清单一致。
  - 编译 warning 仍为 **29 条**（与 B5 完成时相同；没有新增；3 条既有 `EditorCardAccessibilityHelper` + 既有测试 `createComposeRule` 等仍在）；`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0。
- **未做 / 延后**：`FormatButton` 宽度、月历 44dp、单图卡 40dp；`AnchoredMenu` 焦点约束 / 长按多选 / 图片缩放手势的等价读屏动作；年历 Canvas 标题 / 生肖 / 星期栏独立语义；TalkBack 真机与对比度实测；大字号渲染 / 高对比全量（B6 第二批）；性能测量与最终验收（B6 第三批）。**B6 仍未勾选。**
- 提交：`fix(a11y): improve touch targets and semantics`（代码、资源、测试、4 张 reference、本 §20、ROADMAP B6 进度与差异报告）；随后 `chore: update refactor state`。


## 21. B6 第二批：大字号与高对比（B6 进行中，第二批完成）

- 记录时间：2026-12-27（Asia/Shanghai）；起点 HEAD `092b5ce chore: update refactor state`。本轮只做无障碍相关的大字号 / 高对比改进与证据预览；不做视觉改版、不做性能测量。**B6 仍未勾选**；第三批（性能测量、最终验收）待做。
- **截图防线（18 → 27 张）**：新增 9 张 preview，全部为真实组件 + 现有静态状态：7 张 `fontScale=2.0`（`diary_read_font_scale_2`、`home_day_panel_font_scale_2`、`footprint_font_scale_2`、`date_range_sheet_font_scale_2`、`home_top_bar_font_scale_2`、`diary_top_bar_font_scale_2`、`compact_month_title_font_scale_2`）与 2 张高对比（`search_screen_high_contrast`、`footprint_high_contrast`）。**原有 18 张 reference 全部零字节变化**；没有修改任何原有 reference；新增 9 张经 before / after / diff 审查，详见 [b6-batch2-accessibility-diff-report.md](b6-batch2-accessibility-diff-report.md) 与 `b6-batch2-diff/`。`PreviewFrame` 增加 `highContrast` 参数：`LocalIncreasedContrast provides true` + `LocalJustDiaryColors provides JustDiaryColors.from(colorScheme, true)`。
- **大字号修复**：
  - **Footprint 固定卡高**（最重要）：新增 `FOOTPRINT_LARGE_TEXT_SCALE=1.5f` 与 `footprintCardHeightFor(units,fontScale)`：普通仍 140 / 292dp；≥1.5× 时短卡 **380dp**、高卡 **540dp**。`FootprintCardBody` 读 `LocalDensity.fontScale`，大字号下：`OverviewCard` 从五列改 **2 列**（`OverviewStatGroup`，标签最多 2 行）、`StreakCard` 从并排改**上下排列**（`StreakStat` 共用）、`MonthlyCard` 用半速 `calendarSp(11dp)` 的**数字月轴**替代 12 个完整月份名并隐藏逐柱数值（柱仍 12 个月）、4×4 Weekday 也隐藏大字号数值。初始 800dp 预览在 2.0× 下暴露 `86,42(` 硬裁、`Curre/Longe`、`Highest`/`days` 丢行、`1013` 挤成连读；修复后 360×2000dp 完整预览（覆盖全部高卡）无裁切 / 重叠。普通字号布局逐项保持。
  - **DateRangeSheet**：chip 行由 `Row` 改 `FlowRow`（普通三枚仍一行；2.0× 下 `This year` 换行出现，不再消失）；`fontScale≥1.5` 时 From / To 从并排改上下 `Column`，`2026-09-01` 恢复单行（原 2.0× 折成 `2026-0 / 9-01`）。普通 `m3_upgrade_date_range_sheet` reference 未变。
  - **紧凑月标题槽**：新增 `CalendarLayout.compactMonthTitleHeight(fontScale)`：≤1× 仍 34dp；>1× 时 `max(34, ceil(32×effectiveMultiplier(32,fs)+12))` → ≥1.5× **57dp**（32dp display 在 2× 的实际字面 44.8dp）。`HomeScreen` 仅分栏 `titleH` 改用它；竖屏 `BIG_TITLE_H` 与日历格几何常量未改（`flowCellHeightFor` 仍自行重算）。新增 `compact_month_title_font_scale_2` 预览；`CalendarLayoutTest` 断言 1×=34dp、2×=57dp。
  - **EditorScreen 11sp 角标**：`rememberGalleryStyle` 的 `indicatorTextSizePx` 从 `11.sp.toPx()` 改为 `DynamicTypeMetrics.effectiveSp(11.dp, density.fontScale).toPx()`（封顶 1.75×；2.0× 为 19.25px 而非 22px）；`rememberGalleryStyle` 放宽为 internal 供测试；`GalleryIndicatorFontScaleTest` 断言。
  - **顶栏 / AssistPill 检查**：`home_top_bar_font_scale_2`（真实 `HomeTopBar` + 两枚 AssistPill）与 `diary_top_bar_font_scale_2`（真实 `DiaryTopBar` 多选态）均完整无裁切，无需改代码；`AssistPill` 仅新增高对比边框（见下）。
  - **未改 / 延后**：`CalendarDayGrid` 日号 / 固定行高（需 C 阶段在完整月格 / morph / 分栏上验证，不硬改日历几何）；`CalendarWeekdayHeader` 固定 26/30dp 常量（compact 预览中 2× 下完整）；**新发现既有普通字号（1×）Footprint Overview 五列在 360dp 下会把 `86,420` 裁成 `86,42(`** —— 与本批无关的既有问题，修它需改正常字号布局；大字号已用两列处理（`86,420` 完整），高对比预览用 `totalChars=8,420` 以避免引入无关裁切，风险留 C。
- **高对比扩展**（只改边界 / 不盲改所有颜色；普通状态逐项同值）：
  - 新增 `ui/components/DiaryContrast.kt`：`DiaryHorizontalDivider` / `DiaryVerticalDivider`（普通 1dp `outlineVariant`；高对比 1.5dp `contentBorder` = `onSurfaceVariant`）替换 Settings RowDivider、Search 2 处、HomeDayPanel、HomeCalendarLayers、Footprint Overview、Editor 菜单、HomeScreen split 竖分隔线。
  - 卡片边界：`LocationCard` 1dp `outlineVariant` → 高对比 1.5dp `contentBorder`；`DayBlockCard` / `FootprintCardSlot` 普通无描边不变、**仅高对比**加 1.5dp `contentBorderStrong` 描边；`DateRangeSheet` 的 `OutlinedCard` 高对比用 1.5dp strong（普通仍 `CardDefaults.outlinedCardBorder()`）；`DiaryCard` 既有不变；`EditorScreen.rememberLocationCardStyle` 的 Canvas 地点卡边框跟随。
  - 输入 / 胶囊：`diaryOutlinedTextFieldColors()` 普通直接 `OutlinedTextFieldDefaults.colors()`；高对比只加深 focused/unfocused/disabled 边框（`contentBorderStrong`/`contentBorder`），error 保持 `error`，文本 / 容器 / 光标 / label 保持默认；接到 Search 1 + SettingsScreen 2 + SettingsDialogs 3 个 `OutlinedTextField`。`AssistPill` Outlined 边框普通 `outlineVariant` 1dp、高对比 `contentBorder` 1.5dp；`InputPill` / FilterChip 填充形态、ShareSheet 预览边框、图表填充 / track 等未改。
  - 验证：`search_screen_high_contrast` diff 46,917 px（2.39%）仅搜索框边框 / 分隔线 / 结果卡边界；`footprint_high_contrast` diff 65,223 px（2.99%，含 totalChars 86,420→8,420 的示例数据变化，不能当纯边界 diff）；普通 18 张与所有非高对比新预览逐字节未变。新增 `DiaryContrastTest` 断言输入框边框颜色在高对比下的取值及普通 = Material 默认，其余文字 / 容器 / 光标 / label 默认不变。
- **测试**：**+2 suites / +4 tests → 99 suites / 794 tests / 0 failures / 0 errors / 0 skipped**（起点 97 / 790）：新 `DiaryContrastTest`（1）、`GalleryIndicatorFontScaleTest`（1）；`FootprintScreenTest` +1（`footprintCardHeightFor` 1× 140/292、1.5×/2× 380/540）；`CalendarLayoutTest` +1（compact 标题槽 1×=34、2×=57）。全部不依赖真实时间 / 帧率。
- **验证**：`./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 25s**（49 executed）；**99 suites / 794 tests / 0-0-0**。`./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain` → **BUILD SUCCESSFUL in 15s**（32 executed）；**27 tests / 0 failures / 0 errors / 0 skipped**，27 张 reference SHA 与接受后清单一致（原 18 不变 + 新 9）。修正 `CalendarLayout` 冗余 `.toFloat()` 后 warning **29 条**（与 B5 相同，无新增）；`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0。
- **未做 / 延后**：见 §4 与报告 §4——CalendarDayGrid 日号 / 固定行高、既有普通字号 Footprint 五列大数值硬裁、CalendarWeekdayHeader 常量、Dialog / Snackbar / M3 组件层大字号与高对比逐项、TalkBack / 对比度实测；B6 第三批（性能测量、最终验收）待做。**B6 仍未勾选。**
- 提交：`fix(a11y): improve large-text and high-contrast support`（代码、资源、9 张新 preview、测试、本 §21、ROADMAP B6 进度、差异报告与 before/after/diff 证据）；随后 `chore: update refactor state`。


## 22. B6 第三批：性能复测与 B 阶段最终验收（B6 完成，B 阶段完成）

- 记录时间：2026-12-27（Asia/Shanghai）；起点 HEAD `59e4859 chore: update refactor state`，工作区干净。**本轮不改业务代码、测试、资源或 reference，不进入 C，不做性能优化**；只做最终回归、性能复测与验收文档。**B6 已勾选，B 阶段完成；C 未开始。**完整验收与延后清单见 [b-stage-final-report.md](b-stage-final-report.md)，逐轮数据见 [b6-third-perf-evidence.json](b6-third-perf-evidence.json)，性能时点见 [performance-baseline.md](performance-baseline.md) §12。
- **最终回归（2026-12-27，HEAD 59e4859）**：`:app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` → **99 suites / 794 tests / 0 failures / 0 errors / 0 skipped**（28s，49 executed）；截图 validate `--rerun-tasks` → **27 tests / 0 failures / 0 errors / 0 skipped**（15s，32 executed）；**29 条既有 warning**；`verify_docs.py` PASS、`git diff --check` exit 0。27 张 reference 全部 match，没有需要接受的截图变化。
- **性能复测条件**：同一 Pixel 10 Pro AVD（API37 / 1280×2856 / 480dpi / 60Hz / SwiftShader，原启动参数）；**debug 2.0.10/24**（旧基线为 2.0.9/23）；恢复 D2 快照 3,088 天 / 3,642 block；E1 文本 56,424 字符 / 251 行；B1 备份 `JustDiary_test.jdiary` 44,087B（88 天 / 143 block / 6 图）；动画比例 1.0；host load 约 4.6–8.8（历史未记录 load）。原始证据 `/tmp/jdperf/b6c/`。
- **E1（单键，9 轮）**：W1（commitText→第二次 hasChanges）= 499.1 / 502.1 / 467.6 / 467.2 / 468.4 / 463.2 / 468.2 / 483.3 / 461.3ms，**中位 468.2ms（461.3–502.1）**；**`fromSpannable` 每键 1 次**（9/9 采样；当前代码只在 `EditorTextState.kt:87` 一处调用，`currentSelection` 复用 lines）。历史：基线 501.2ms / 3 次 → post 395.9ms / 1 次。绝对 W1 未复现 395.9，但在同机/同数据/同协议下重装 E1 实施后的旧提交 `b7b4927`（2.0.9/23）测 3 轮为 456.7 / 458.8 / 465.7ms，**中位 458.8ms**；当前 +9.4ms（+2.0%），在噪声内。**未发现代码回归**，历史 395.9ms 为当前宿主环境不可复现值；本轮未改 E1 代码。限制：1ms sampling W1 为上边界近似，无 release/真机/Perfetto。
- **B1（全 SKIP，3 轮）**：**44 / 41 / 37ms，中位 41ms / P95 44ms**（历史基线 377ms → post 41ms），3 次均 `+0 天 / ~88 跳过 / 0 覆盖 / 0 片段 / 0 图`，logcat 无 `搜索索引重建完成`；B1 条件跳过保持。
- **冷启动 / morph / 滚动**：D2 冷启动 5 次 = 1150 / 1255 / 1078 / 1164 / 1041ms，**中位 1150ms**（历史 1192ms），5 次均 COLD，`Displayed` 与 `TotalTime` 一致；D0 未复测。morph 5 循环 20/20 次：中位 fps 月→周 35.7（历史 29.8）/ 周→月 36.2（34.0）/ 月→年 34.9（34.3）/ 年→月 34.0（33.0）；月历滚动中位 56 帧 / janky 39.66% / p95 61ms（历史 55 / 44.44% / 69ms），run1 有 1 missed vsync（其余 4 次 0）。均无回归。
- **`HomeScreen` 组合期 `weekProgress.value`：确认仍在（未修，交 C）**。当前读取在 [HomeScreen.kt:850](../app/src/main/java/com/cov/justdiary/ui/home/HomeScreen.kt#L850)（`showMonthFlow`）、:885（`showWeekLayer`）、:1028（`topBarMode`）；`weekProgress` 是 `Animatable<Float>`，`.value` 在组合期读取会让整个 HomeScreen 作用域在周 morph 每帧重组（文件 :183–187 自己的注释也警告这一点）。已有 `weekProgressReader`（:597，传到 :966）与 `yearProgress` 的延迟读取模式，但这三处尚未采用。C 建议：把三个只在阈值变化的判断改为 `derivedStateOf` / 传 `() -> Float` 或 State 在延迟阶段读取；用临时重组计数 / Layout Inspector 录 5 个完整月↔周循环，对比修改前后 HomeScreen 重组次数，并同时看 `morph-log` 帧率与端点交班不闪烁。本轮只记录，不改首页动画。
- **最终状态**：B1–B6 全部完成（B6 勾选）；B 阶段完成；C 未开始。延后清单（明确归属 C / 非阻塞）：**D1、D3–D8**；**CalendarDayGrid 大字号日号 / 固定行高**；**1.0× Footprint Overview 五列既有大数值裁切（如 `86,420` → `86,42(`）**；**Baseline Profile / Macrobenchmark 未做**；**真机验证保持 pending（长期约定，不阻塞；TalkBack / 对比度 / 系统大字号 / dynamic color / reduce motion 等）**；B2 CI 接入暂缓、D0 本轮未复测、`CalendarWeekdayHeader` 常量 / M3 组件层大字号与高对比 / B6-1 其它延后项仍开。**B 阶段就绪，可进入 C。**
- 提交：`docs: record B6 performance validation and close design foundation`（本 §22、performance-baseline §12、ROADMAP、最终报告、证据 JSON）；随后 `chore: update refactor state`。
