# 3.0.1：组件合并、无障碍与大字号修复（2026-12-27）

起点 HEAD `c8b1da5`（3.0.0 后的 QuickWriteFab / 设置页修复已提交），本批改动完成后统一打 3.0.1 补丁。范围：3.0 路线图遗留的 D1、D3–D8 组件共享；B6 延后的无障碍 / 大字号项；零引用清理。D9 / D10 仍不合并。**真机 TalkBack / 真实高对比 / 动态色 / 2.0× 抽检保持 pending，不写成已通过。**

## 1. 组件共享

- **D1 卡片外壳**：`Components.kt` 新增 `DiaryCardShell`（`surfaceContainerLow`、形状参数、高对比描边、点击 / combinedClickable、内容 padding、拖动 elevation）。`DiaryCard`、`HomeDayPanel.DayBlockCard`、`FootprintScreen.FootprintCardSlot`、`LocationCard` 接入。`DayBlockCard` 的 `contentPadding = 0`，保留内部 12dp padding，避免双重内边距。`LocationCard` 高对比仍保留旧宽度 / 旧 `contentBorder` 颜色，普通外观不变。
- **D3 对话框外壳**：新增 `JustDiaryAlertDialog`，统一 `extraLarge` 形状与 `surfaceContainerHigh`；13 个调用点迁移。标题、正文、动作槽与危险色仍由调用点决定。高对比时补 1.5dp 强描边（普通对比度不变）。
- **D4 空态**：`EmptyState` 增加 `iconSize`、`iconContainerColor`、`contentPadding`、`textMaxWidth`、`buttonShapes`；删除 `DayEmptyState`，首页日面板改用共享空态并保持原有 24 / 12 / 40 / 28dp 布局。圆底使用 `Box + background`，不增加额外语义容器。
- **D5 图标按钮语义**：新增 `Modifier.iconActionSemantics(label, selected?, stateDescription?)`；格式栏段落样式菜单与 `FormatButton` 接入，保留原 role / description / selected / stateDescription，不改点击或禁用行为。
- **D6 筛选 chip**：新增 `FilterChipOption` 统一 shape / colors / 排布 / 可选 check；Search 的时间筛选与最近搜索、DateRangeSheet 快选接入，删除重复 FilterChip 调用样板。
- **D7 Snackbar 宿主 / 提示通道**：三处宿主改用 `AppSnackbarHost`（位置、insets、避让仍由调用点决定）；首页未来日、编辑器定位失败四处动作提示改用 `showActionSnackbar`（默认 Indefinite，匹配带 action 的 M3 默认行为）。
- **D8 日期格式**：`DateFormats` 增加 `weekdayNarrowNames` 与 `monthShortName`，`FootprintCards` 的星期 / 月份标签委托它，输出不变；新增两条单测。

## 2. 无障碍与大字号

- **格式栏 48dp**：`FormatBarMetrics.ButtonWidth` 40→48dp，新增 `VisualDiameter = 40dp`；9 个控件均为 48×48dp，`TotalWidth = 450dp`，窄屏继续单行横向滚动；测试改为逐控件断言宽高 ≥48 并覆盖滚动后的点击。
- **日历行高**：`MonthFlowLabel` 显式 `lineHeight = flowLabelBandHeight + LABEL_TIGHT_GAP`（1× 仍为 24dp，大字号不膨胀），修复 2.0× 下月份小标题向上月 / 标题层溢出；`CalendarWeekdayHeader` 行盒固定为条带高度，2.0× 不再顶出固定条带。`MIN_CELL_H` 44→48dp，矮分栏由月流滚动承载；`CalendarLayoutTest` / `MonthFlowLayoutTest` 同步更新几何断言。
- **年历语义**：`CalendarCanvas` 增加无绘制的年标题（`heading()`）+ 生肖语义节点，独立于 12 张月卡；月流钉住标题在周 / 年态下 `clearAndSetSemantics {}`。新增 `YearCanvasA11yTest`。
- **长按多选读屏动作**：阅读页条目卡的非多选态自定义动作补“选择”（`read_select_action`），调用长按同一入口；编辑 / 删除动作保留，测试覆盖回调。
- **图片预览读屏动作**：新增“放大 / 缩小 / 重置缩放”和百分比 `stateDescription`，按 1.5× 步进并钳制到 `[1, maxScale]`；`ZoomableImage` / `clampPreviewOffset` 放宽为 internal，新增 `ImageZoomA11yTest` 与步进测试。单图最小高度 `ReadLayout.IMAGE_MIN_HEIGHT` 40→48dp。
- **Material Dialog / Snackbar**：
  - 两处对话框的双按钮 `Row` 改 `FlowRow`，大字号 / 长译文可换行；
  - M3 Snackbar 的紧凑单行布局在 2.0× 下会让动作 / 关闭按钮占满宽度、压住正文；改为复用 `SnackbarData` 语义的自定义绘制，在 `fontScale ≥ 1.5` 且有 action 时 `actionOnNewLine = true`，并保留 M3 的 12dp 外留白与动作 / 关闭按钮；
  - 高对比时 Snackbar（描边位于留白内，贴住实际表面）与对话框加 1.5dp 强描边。
  - 新增 6 张防线预览：2.0× 的导入模式 / 导出备份口令 / 导入凭证口令 / Snackbar，高对比的导出备份口令 / Snackbar；均经 before/after 审查。
- **未改 / pending**：`AnchoredMenu` 的初始焦点 / 背景隔离不强制改动（同窗口浮层是为保住 IME；强抢焦点会改变键盘与 TalkBack 行为），仍留真机评估；TalkBack、真实高对比与真实设备大字号未测。

## 3. 清理（无用户可见变化）

- 删除零引用常量与别名：`BrandSeed`、`ShareLayout.headerFooterOnlyHeight`、`CalendarLayout.circleCenterY`、`DateUtil.dayOfWeekAt / referenceTime / ISO_DATE`、`DiaryCards.fromPart`、`DateFormats.blockStartLine / dateOnlyFor / dayStartLabel`（含 6 个 KEY、12 条中英资源与对应旧测试）、`JustDiarySchema.SELECT_DAY_KEY_OF_DIARY`、`ImageShareRenderer.BRAND_NAME`、`BackupService` 的备份扩展名 / MIME / 图片扩展名别名、`ReleaseDownloadWorker` 的通知与旧输入键别名、`ReminderScheduler.CHANNEL_ID / buildReminderNotification`、`CalendarDayGrid.LUNAR_PROBE_TEXT`、`YearMonthMorph.FLOW_LUNAR_FONT_REF`、`UpdateManifest` 的四个转发 wrapper、旧 `fullMonthGridRect(width, height)` 重载。
- 移除测试专用 hook / 默认预览字体：`EditorTextState.setComposingForTest`（测试改用真实 `updateComposition(Spanned)` + composing span）、`TypeSize.editorLadder`、顶层 `JustDiaryTypography`（测试改用 `justDiaryTypography(1f)`）、`SettingsViewModel.runImport`（测试走 `onImportModeChosen`）、顶层 `buildReminderNotification`（测试用 `ReminderNotifier.buildReminderNotification`）、`UpdateUrlPolicy` 转发测试改直调、`ReminderScheduler.CHANNEL_ID` 测试改用 `ReminderNotifier.CHANNEL_ID`。
- 保留 TH-01 故障注入、TH-03 day loader、TH-06 文本宽度 seam、两个 typealias、兼容入口与 `Lunar.clearCache`（时区状态问题，非纯死代码）；`EditorLine.imageSrc` 与 Home 回调默认值未处理（低优先）。

## 4. 验证

- `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain`：**111 suites / 842 tests / 0 failures / 0 errors / 0 skipped**；相对上次提交的 108 / 839 新增 `YearCanvasA11yTest`、`ImageZoomA11yTest`、`SnackbarSupportTest`，并清理了若干旧测试。
- 截图 validate：**9 suites / 56 tests / 0-0-0（56/56）**。
- 截图总量 50 → 56：40 张逐字节不变；10 张更新；6 张新增。更新原因：`DiaryFormatBar` light/dark（48dp 控件）、`CompactMonthTitle…2.0×`（星期栏行盒）、`HomeMonth…2.0×`（月流小标题行盒）、`HomeSplitWide`（紧凑星期栏）、5 张 Editor（格式栏 48dp；wide 另受影响）。新增为 `AccessibilityDialogsPreviewsKt` 的 6 张。
- 证据：[a11y-refactor-3.0.1-diff/](a11y-refactor-3.0.1-diff/)（before 50、after 56、diff 10、新图 6、`diff-stats.json`、三份 SHA-256 清单）。
- `python3 tools/verify_docs.py` PASS；`git diff --check` exit 0。warning 数与最终发布门禁见 `docs/ui-audit/3.0.1/release-verification.txt`。

## 5. 发布

3.0.1 补丁已把本批改动与已提交的 QuickWriteFab 悬浮修复、设置页精简合并发布。发布提交 `f0964ed`，tag `v3.0.1`；APK 4,712,948 bytes / SHA-256 `e0c6175d…bb8b22`，AAB 6,944,624 bytes / SHA-256 `9babcc54…3a771d`；OSS APK、GitHub Release v3.0.1、`update.json`（3.0.1 / 26，manifest SHA-256 `196263f1…f913d`，`Cache-Control: no-cache`）均经发布器验证。首次 `publishRelease` preflight 因短暂构建文件报“Working tree is not clean”（无上传），工作区恢复后按文档允许的 `--skip-tests --skip-build` 重试成功。完整验证与 Manual pending 见 [release-verification.txt](../docs/ui-audit/3.0.1/release-verification.txt)。
