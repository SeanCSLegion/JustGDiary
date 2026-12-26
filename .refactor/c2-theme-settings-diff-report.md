# C2：主题入口 + Settings 试点实施与截图差异报告

- 记录时间：2026-12-27（Asia/Shanghai）
- 开工基线：`c60af9f chore: update refactor state`；`git log -3` / `git status` 已确认 HEAD 与工作区干净。C1 方案已于 2026-12-27 由用户确认（见 [c-design-direction.md](c-design-direction.md) §7）。
- 范围：C2 主题入口、fallback secondary 角色、PageHeader Emphasized、Settings 四张静态预览与验证。**未开始 C3**：没有 Search chip shape morph、没有主 CTA 按压 morph、没有 Home 性能修复、没有 Footer/其它屏幕的迁移。
- 完整方案与决策见 [c-design-direction.md](c-design-direction.md)；证据在 [c2-theme-settings-diff/](c2-theme-settings-diff/)（`before/`、`after/`、`diff/`、`diff-stats.json`、`preview-hashes.txt`、`SHA256SUMS.txt`）。
- 结论：**C2 完成**。最终 **100 suites / 803 tests / 0 failures / 0 errors / 0 skipped**、**31/31 screenshot**、**29 条既有 warning**、`verify_docs` PASS、`git diff --check` 0。截图实际变化 16 张（12 张旧 preview 为预期的 PageHeader / fallback 变化 + 4 张新 Settings 基线）；其余 15 张旧 preview 逐字节未变。**没有未解释的 diff**。

## 1. 本轮改了什么

### 1.1 主题入口：显式四参 `MaterialExpressiveTheme`

- [Theme.kt](../app/src/main/java/com/cov/justdiary/ui/theme/Theme.kt#L103-L111) 把 `JustDiaryTheme` 内的 `MaterialTheme(...)` 换成 `MaterialExpressiveTheme(...)`，并显式传四项：
  - `colorScheme = colorScheme`（原来的 dynamic / fallback + dark 计算逻辑未改）；
  - `motionScheme = MotionScheme.standard()`；
  - `shapes = JustDiaryShapes`；
  - `typography = justDiaryTypography(fontScale)`。
- 没有零参、没有省略 `colorScheme`；未引入 `expressiveLightColorScheme()`；未使用 `MotionScheme.expressive()`；未触碰 dynamic / fallback / dark 的选择逻辑。
- 依据 1.5.0 sources：`MaterialExpressiveTheme` 顶层缺省为 `expressiveLightColorScheme()` + `MotionScheme.expressive()` + `Shapes()` + `Typography()`；只有嵌套在另一个 `MaterialExpressiveTheme` 内才会继承。显式四参后与当前 `MaterialTheme` 等价、无额外视觉变化（`LocalUsingExpressiveTheme` 在 1.5.0 仅 `MaterialTheme.kt` 内部出现）。

### 1.2 fallback：只修 `secondaryContainer` / `onSecondaryContainer`

只改 `FallbackLightScheme` / `FallbackDarkScheme`（[Theme.kt:45-60](../app/src/main/java/com/cov/justdiary/ui/theme/Theme.kt#L45-L60)），复用现有品牌蓝 tonal 家族中的「容器对」，**不新增 hex、不新造色系、不改 dynamic**：

| fallback | `secondaryContainer` | `onSecondaryContainer` | 对比度 |
|---|---|---|---:|
| light | `BrandLightPrimaryContainer` `#DBEAFE` | `BrandLightOnPrimaryContainer` `#001A41` | **14.06:1** |
| dark | `BrandDarkPrimaryContainer` `#00458F` | `BrandDarkOnPrimaryContainer` `#D6E3FF` | **7.25:1** |

- 只是把已有的 `PrimaryContainer` / `OnPrimaryContainer`（及其 dark 对应）复用给 secondary 容器角色；原来的 primary 四角色与其它 40+ M3 基线角色都不变；`secondary` / `onSecondary` 也未改。
- 对比度由 `FallbackColorSchemeTest` 用 WCAG 2.x 相对亮度公式断言 ≥4.5:1（并锁住 14.06 / 7.25 的 tonal 值）。
- 影响面正是使用 `secondaryContainer` / `onSecondaryContainer` 的地方：`FilterChip` 选中态（material3 内部）、`IconBadge`、`DiaryFormatBar` active 胶囊、`NavigationBar` 选中指示器等（C2 的截图差异验证了这些位置，见 §5）。
- dynamic 路径未改：`dynamicLightColorScheme` / `dynamicDarkColorScheme` 的结果仍由系统壁纸决定。

### 1.3 PageHeader Emphasized 与排版基线的必要修正

- [Components.kt:375](../app/src/main/java/com/cov/justdiary/ui/components/Components.kt#L375)：`PageHeader` 仅把标题的 `headlineMedium` 改为 `headlineMediumEmphasized`；副标题、`SectionTitle`、字号、行高、布局、`heading()` 语义不变。影响 Settings / Search / Footprint / DesignSystemSmoke 预览。
- **修正 C1 未发现的 1.5.0 细节**：无参 `Typography()` 会命中 15 角色构造，把 15 个 `*Emphasized` 字段全部别名成普通角色（weight 400）——只改 PageHeader 会看不到任何字重变化。`justDiaryTypography` 现在改用 `Typography(fontFamily = FontFamily.Default)` 的 30 角色构造（[Type.kt:36-39](../app/src/main/java/com/cov/justdiary/ui/theme/Type.kt#L36-L39)），再对所有角色做原有 `scaledRole()`；得到官方 Emphasized 字重（medium/bold），字号/行高与普通角色相同。所有 15 个 emphasized 角色均受益，但实际使用仍只有 PageHeader（其余等 C5/C6 白名单）。
- 结果：`headlineMedium` 仍 28/36 regular；`headlineMediumEmphasized` 为 28/36 **Medium**。`displaySmallEmphasized` 同样拿到 Medium，留给 C5。

### 1.4 Settings 四张静态预览

- 新增 [C2SettingsPreviews.kt](../app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/C2SettingsPreviews.kt)：`settings_light`、`settings_dark`、`settings_font_scale_2`、`settings_high_contrast`（group `c2_settings_pilot`）。
- 预览走**真实 `SettingsBody`**（7 张卡、`SettingsCard` / `SettingsRows` / `PageHeader` / 真实对话框代码路径为未触发状态），仅用纯内存假状态；不创建 ViewModel / 数据库 / 权限 / 网络 / Activity / 导航。
- 为静态渲染，[SettingsScreen.kt:394-418](../app/src/main/java/com/cov/justdiary/ui/settings/SettingsScreen.kt#L394-L418) 把 `SettingsBody` 的 `viewModel` 参数改为 `SettingsBodyActions` 回调集合；生产 `SettingsScreen` 逐项委托到 ViewModel（`setLanguage` / `setTheme` / `setWeekStart` / `setDynamicColor` / `setAutoTime` / 权限行 / 分享时间 / 历史编辑 / 提醒 / 提醒时间），行为不变；preview 用默认 no-op 回调。
- 预览状态（四张共用，dark 时 themeMode 为 dark）：`appLanguage=en`、`themeMode=light/dark`、`dynamicColor=false`（与全部 screenshot 一样固定走 fallback）、`weekStart=monday`、`autoTime=true`、`allowHistoryEdit=true`、`shareShowTime=true`、`remindEnabled=true`、`remindHour=21`、`locationPermission=EXACT`、`notificationsGranted=true`、`appVersion=2.0.10`、数据库/图片/备份占用 2,621,440 / 18,874,368 / 1,258,291 B。
- 尺寸：light / dark / high contrast **360×1520**（内容底约 1412 / 1416 dp）；fontScale 2.0 **360×3000**（内容底约 2786.5 dp；3000 是 screenshot engine 的 `heightDp` 上限，完整页面装入）。内容底均未被视口裁掉。
- **先基线后改动**：先用 c60af9f 的旧主题/旧 fallback/旧 PageHeader 生成 4 张初始基线（before 副本在 `c2-theme-settings-diff/before/`），再叠加 C2 改动跑 validate。4 张新基线本轮都经历 before→after；不是先改完再补拍。
- `B2ExpandedPreviews.kt` 的 `PreviewFrame` 从 `private` 改为 `internal`，仅供同 screenshotTest 源集的 Settings preview 复用；不改生产代码。
- **既有问题（本轮未改，记录）**：2.0× 的设置行 `sub` 仍使用既有 `maxLines = 2`，4 处副标题省略（`Existing entries only; no new on…`、`Journal 2.6 MB · Images 19 MB · Backu…`、`Entries, settings, and optional encry…`、`Read-only RAM key for signing APK do…`）；1.0× 英文 `Object-storage mirror credentials` 在旧布局下本就折成 `Object-storag / e mirror credentials`。二者在当前外观的基线里已经存在，不是 C2 引入；本轮不扩大范围改 Settings 行布局，留给后续大字号/英文可读性批次评估。C2 改动区域（标题、颜色）本身没有新增裁切或重叠。

## 2. Theme wiring 证据

相关测试（Robolectric 35，实际执行）：

| 测试 | 断言 |
|---|---|
| `ThemeTokenWiringTest.just diary theme provides shapes, typography and derived colors`（既有，追加） | `MaterialTheme.shapes == JustDiaryShapes`；`typography == justDiaryTypography(fontScale)`；**`MaterialTheme.motionScheme === MotionScheme.standard()`**；`LocalJustDiaryColors == JustDiaryColors.from(scheme, contrast)` |
| `ThemeTokenWiringTest.just diary theme uses the standard motion scheme by default`（新增） | 显式四参后 `MaterialTheme.motionScheme` 是 `MotionScheme.standard()`，非 `expressive()` |
| `ThemeTokenWiringTest.explicit light and dark fallback schemes survive the expressive theme entry`（新增） | `THEME_LIGHT/dynamicColor=false → FallbackLightScheme`，`THEME_DARK/dynamicColor=false → FallbackDarkScheme`；两者不等，且 secondary 对等于品牌 tonal |
| `ThemeTokenWiringTest.dynamic light and dark color schemes are kept when dynamic color is on`（新增） | `dynamicColor=true`（light/dark）仍分别等于 `dynamicLightColorScheme(context)` / `dynamicDarkColorScheme(context)`（按全部角色 `toString` 比较；`ColorScheme` 无数据类 equals），且不等于 fallback |
| `FallbackColorSchemeTest`（新 suite，4 tests） | secondary 复用品牌 tonal、替代 M3 基线紫、两组对比度 ≥4.5 且为 14.06/7.25、primary/其它角色不回退 |
| `DynamicTypeMetricsTest.emphasized roles keep their official weight instead of aliasing the base roles`（新增） | `headlineMediumEmphasized` / `displaySmallEmphasized` 为 `FontWeight.Medium`，对应普通角色为 Normal；28/36 等字号行高与普通角色相同、仍走封顶 |
| `PageHeaderTest.page header title uses emphasized headline and subtitle stays regular`（新增） | 经 `JustDiaryTheme` 的真实布局结果：标题 Medium、28sp/36sp；副标题 Normal、14sp；heading 语义测试仍保留 |

- 主题 wiring 结论：dynamic color 未丢（light/dark dynamic 与系统取色结果一致）；fallback 未丢（light/dark 都落到修后的品牌 scheme）；dark 未丢（两个 scheme 不等）；shapes/typography 仍来自 `JustDiaryTheme`；motion 显式 standard。
- 没有新依赖：仍为 material3 1.5.0（`gradle/libs.versions.toml:9` 未改）。
- 没有新 warning：全量重编译 warning 计数仍 **29**。

## 3. 测试与门禁结果

- 单元测试（开工后最终命令）：
  `JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain`
  → **BUILD SUCCESSFUL in 27s**（49 executed）；**100 suites / 803 tests / 0 failures / 0 errors / 0 skipped**。
  起点 99 suites / 794 tests → **+1 suite / +9 tests**（新增 `FallbackColorSchemeTest` 4；`ThemeTokenWiringTest` +3；`PageHeaderTest` +1；`DynamicTypeMetricsTest` +1）。
- 截图 validate：
  `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --rerun-tasks --console=plain`
  → **BUILD SUCCESSFUL in 17s**（32 executed）；**31 tests / 0 failures / 0 errors / 0 skipped**（4 个 preview 测试类：旧 27 + 新 4）。
- 文档 / 空白：`python3 tools/verify_docs.py` PASS；`git diff --check` exit 0。
- Warning：**29 条既有**（与 B6 相同；新增的 `PageHeaderTest` 断言复用既有 `createComposeRule`，没有新增 warning 数）。
- 未改：数据库 schema / 备份 / 权限 / 依赖 / 资源 / 导出格式；未开始 C3；未改 screenshot CI（B2 暂缓仍成立）。

## 4. 截图差异（before → after，实际变化清单）

方法：`before` 为 c60af9f 的旧 reference（4 张 Settings 为 c60af9f 外观下的本轮初始基线），`after` 为本轮最终 reference（等于 validate 的 rendered）；逐像素 `ImageChops.difference`（任一通道 ≠0 即计入），pct = changed / (w×h)，bbox 为 `[x0,y0,x1,y1)`。原始数字见 [diff-stats.json](c2-theme-settings-diff/diff-stats.json)，完整哈希见 [preview-hashes.txt](c2-theme-settings-diff/preview-hashes.txt)。

**旧 27 张：12 张变化、15 张逐字节不变；新 4 张 Settings 基线均按预期更新。共 16 张。**

| changed preview | 归因 | changed px / % | bbox |
|---|---|---:|---|
| `DesignSystemSmokeDarkPreview_design_system_smoke_dark_92470e5d_0.png` | PageHeader | 9,924 / 0.57% | [93, 83, 767, 158] |
| `DesignSystemSmokeLightPreview_design_system_smoke_light_a1028d05_0.png` | PageHeader | 9,923 / 0.57% | [93, 83, 767, 158] |
| `DiaryFormatBarDarkPreview_diary_format_bar_dark_66c2d7fc_0.png` | fallback secondary | 29,046 / 5.83% | [303, 165, 868, 275] |
| `DiaryFormatBarLightPreview_diary_format_bar_light_a5cfbbcd_0.png` | fallback secondary | 28,992 / 5.82% | [303, 165, 868, 275] |
| `FootprintFontScale2Preview_footprint_font_scale_2_fc621a5c_0.png` | PageHeader | 4,369 / 0.08% | [50, 52, 413, 138] |
| `FootprintHighContrastPreview_footprint_high_contrast_e77f13e2_0.png` | PageHeader | 3,444 / 0.16% | [49, 57, 356, 130] |
| `SearchScreenDarkPreview_search_screen_dark_a47c197b_0.png` | PageHeader + fallback secondary | 31,778 / 1.62% | [46, 56, 907, 468] |
| `SearchScreenHighContrastPreview_search_screen_high_contrast_448a48f7_0.png` | PageHeader + fallback secondary | 31,773 / 1.62% | [46, 56, 907, 468] |
| `SearchScreenLightPreview_search_screen_light_e85ce041_0.png` | PageHeader + fallback secondary | 31,773 / 1.62% | [46, 56, 907, 468] |
| `SearchScreenWidePreview_search_screen_wide_e895f6b0_0.png` | PageHeader + fallback secondary | 30,550 / 1.15% | [90, 78, 891, 528] |
| `SettingsDarkPreview_settings_dark_e61bea44_0.png` | 新 Settings 基线：PageHeader + fallback secondary | 150,103 / 3.63% | [46, 57, 328, 3780] |
| `SettingsFontScale2Preview_settings_font_scale_2_5bb5c444_0.png` | 新 Settings 基线：PageHeader + fallback secondary | 150,638 / 1.84% | [47, 52, 378, 7447] |
| `SettingsHighContrastPreview_settings_high_contrast_b8ca897e_0.png` | 新 Settings 基线：PageHeader + fallback secondary | 149,834 / 3.62% | [46, 57, 328, 3788] |
| `SettingsLightPreview_settings_light_593b6c5e_0.png` | 新 Settings 基线：PageHeader + fallback secondary | 149,834 / 3.62% | [46, 57, 328, 3780] |
| `UpgradeChipsPreview_m3_upgrade_chips_f19c317e_0.png` | fallback secondary | 30,520 / 4.67% | [44, 66, 395, 154] |
| `UpgradeNavigationBarPreview_m3_upgrade_navigation_bar_1fea8fc9_0.png` | fallback secondary | 11,993 / 3.67% | [38, 143, 192, 231] |

**逐类审查**：

- **PageHeader 字重**（8 张旧图：Search 4、Footprint 2、DesignSystemSmoke 2 + Settings 4 也含）：diff 仅在标题文字栅格（bbox 顶部）；字重由 regular→medium，字形稍宽但无裁切、无换行、无重叠；副标题、SectionTitle 及其它文字区域不在 diff 内。`SearchScreenWide` 的标题同样只变字重。
- **fallback secondaryContainer**（5 张旧图：DiaryFormatBar 2、UpgradeChips、UpgradeNavigationBar、Search 4 的选中 chip；Settings 4 的 IconBadge）：diff 只在 `secondaryContainer` / `onSecondaryContainer` 的填充/前景区域——格式栏 active 胶囊底、Nav 选中指示器、选中 FilterChip 容器、`IconBadge` 圆底。UI 文字/图标层级与对比没有变差；选中态原有勾选图标仍可辨。`Search` 在 C2 的 diff **只来自 fallback 配色与 PageHeader 字重**，**没有** chip shape morph / `MotionScheme.expressive()`（C3 未开始）。
- **未解释 diff：0。** 15 张旧图逐字节未变：`DiaryRead*`（3）、`HomeDayPanel*`（4）、`HomeTopBarFontScale2`、`DiaryTopBarFontScale2`、`CompactMonthTitleFontScale2`、`DateRangeSheetFontScale2`、`UpgradeDatePicker`、`UpgradeDateRangeSheet`、`UpgradePassphraseDialog`、`UpgradeReminderTimeDialog`。
- **画面审查**：已查看关键 before/after/diff（Settings light/dark/2.0/高对比、Search light、DiaryFormatBar light、Footprint HC、Nav/Chips 等）和对应完整图；新字体与配色下无新增文字裁切、无重叠、无越界；Settings 2.0 的内容底在 3000dp 视口内。既有省略号/英文折词见 §1.4 说明。

## 5. 提交与回滚

- 提交（自 `c60af9f` 起）：
  - `feat(theme): use explicit MaterialExpressiveTheme entry` —— Theme.kt、Type.kt、PageHeader、theme / pageheader / typography tests、12 张旧 preview reference 的 PageHeader / fallback 更新；
  - `feat(settings): add settings pilot baseline and report` —— SettingsBody callbacks、C2SettingsPreviews、4 张新 Settings reference、diff 证据/报告、c-design-direction、ROADMAP；
  - 随后 `chore: update refactor state` —— STATE.md（单独提交，仅状态）。
- 回滚：`git revert` 上述 theme / settings commit 即可回到 c60af9f 的 27 张基线；本 C2 不改数据库、备份、权限、依赖或持久化状态，回滚无数据风险。若只想撤回某一项：PageHeader 回 `headlineMedium`；fallback 只回退 `secondaryContainer` / `onSecondaryContainer` 两行；Settings preview 与 `SettingsBodyActions` 是 preview-only 支撑，可单独回退，不影响生产行为。
