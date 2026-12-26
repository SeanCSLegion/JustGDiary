# B6 第一批触控目标修改：截图差异报告（已人工审查）

- 记录时间：2026-12-27（Asia/Shanghai）
- 起点：HEAD `566fa53 chore: update refactor state`，工作区干净；18 张 reference PNG 全部通过 validate。
- 触发变化的修复只有两处，均为**触控目标**要求，无视觉改版：
  1. `DiaryReadScreen` 待办整行 `toggleable` 加 `heightIn(min = Spacing.hitTarget)`（48dp）；文字样式、颜色、勾选框尺寸与对齐方式不变。
  2. `DiaryFormatBar` 的段落样式菜单 `BlockStyleMenuButton` 从 46dp 宽补到 48dp（`FormatBarMetrics.MenuWidth` 46 → 48dp）；`FormatBarMetrics.TotalWidth` 384 → 386dp，仍在 412dp 预算内；8 个普通 `FormatButton` 保持 40×48dp（见下方"未改"）。
- 初次 validate：**BUILD FAILED in 8s；18 tests completed, 4 failed**。失败的正好是受上述两处影响的 4 张预览（`DiaryRead` light/dark、`DiaryFormatBar` light/dark）；其余 14 张通过且 SHA-256 未变。
- 人工审查后接受 4 张差异：差异只落在受影响的预览、只落在受影响的区域；无文字裁切、无文字/图标重叠、无布局溢出（详见 §1、§2）。随后按流程 update → validate → validate `--rerun-tasks`；未越权更新其它参考图。

## 1. 差异摘要与受影响预览

| Preview | 修改前 → 修改后 SHA-256 | 变化像素 | 变化区域（bbox） | 观察 |
|---|---|---:|---|---|
| `DiaryReadLightPreview` | `ab57f6306af2515b6125f57eeebf5bbd3cbc5ccaa9cca6850d17ce42152132d1` → `492d0903976307e7ad4cb2d65e8c85d4b9db0e7c3f72dafb8360d490d8c72ef0` | 41,863 px（1.92%） | x 44–945，y 2018–2199 | 只有底部待办区（"Buy tea" / "Call mum"）变高：每行最小高度 48dp；上方正文、卡片、文字全部像素不变。`Call mum` 完整可见，卡片底边及下一张卡随内容下移到视口下方（列表可滚动），**无文字裁切/重叠**。 |
| `DiaryReadDarkPreview` | `705384a6b52fcc8ff300c1e01d139c2cc6eae13c639f56f6577c59d9ee1d5629` → `459926d8123dc8b390017f29d59ed864b956ba51e0615879054bdb2371a1e418` | 41,850 px（1.92%） | x 44–945，y 2018–2199 | 同上（深色），差异区域与像素量一致。 |
| `DiaryFormatBarLightPreview` | `5f206d6fa54ae2c36e6bd530b503a855c52f09f3c6fb01c82c81e9bc455ae2a4` → `3a18e8ead5017ba1b9a6c4c645e04e626f6b588317d27edf0f415b5666087e95` | 6,982 px（1.40%） | x 73–1049，y 165–274 | 只有格式栏控件带：段落样式按钮加宽 2dp 后，9 个控件在 412dp 内重新居中（约 1dp 的横移）；所有图标、间距、胶囊底与栏高仍完整，无裁切/重叠。 |
| `DiaryFormatBarDarkPreview` | `ff724df64284a8f09f859b84c3ea31451f02ca445ee63cc1d3934379a435f2d7` → `732b413273bf85cea97a6ef150d522f45f33184625a6a412bd8ee58171e12121` | 7,203 px（1.44%） | x 73–1049，y 165–274 | 同上（深色）。 |

其余 **14 张预览全部逐字节不变**（SHA-256 一致）：`design_system_smoke_light/dark`、`home_day_panel_light/dark/large_font`、`search_screen_light/dark/wide`、`m3_upgrade_chips`、`m3_upgrade_date_picker`、`m3_upgrade_date_range_sheet`、`m3_upgrade_navigation_bar`、`m3_upgrade_passphrase_dialog`、`m3_upgrade_reminder_time_dialog`。没有范围外差异。

## 2. 差异图像（before / after / diff 副本随仓库提交）

目录：`.refactor/b6-batch1-diff/`（本报告同目录下）。`_before` 为改动前 reference，`_after` 为初次 validate 的 rendered 实际结果，`_diff` 为官方审计任务生成的 diff 图。

| 预览 | before | after | diff |
|---|---|---|---|
| DiaryRead light | [diary_read_light_before.png](b6-batch1-diff/diary_read_light_before.png) | [diary_read_light_after.png](b6-batch1-diff/diary_read_light_after.png) | [diary_read_light_diff.png](b6-batch1-diff/diary_read_light_diff.png) |
| DiaryRead dark | [diary_read_dark_before.png](b6-batch1-diff/diary_read_dark_before.png) | [diary_read_dark_after.png](b6-batch1-diff/diary_read_dark_after.png) | [diary_read_dark_diff.png](b6-batch1-diff/diary_read_dark_diff.png) |
| DiaryFormatBar light | [diary_format_bar_light_before.png](b6-batch1-diff/diary_format_bar_light_before.png) | [diary_format_bar_light_after.png](b6-batch1-diff/diary_format_bar_light_after.png) | [diary_format_bar_light_diff.png](b6-batch1-diff/diary_format_bar_light_diff.png) |
| DiaryFormatBar dark | [diary_format_bar_dark_before.png](b6-batch1-diff/diary_format_bar_dark_before.png) | [diary_format_bar_dark_after.png](b6-batch1-diff/diary_format_bar_dark_after.png) | [diary_format_bar_dark_diff.png](b6-batch1-diff/diary_format_bar_dark_diff.png) |

原始输出（临时）：`app/build/intermediates/debug/testDebugScreenshotTestDefaultTestSuite/results/{rendered,diffs}/com/cov/justdiary/ui/screenshot/B2ExpandedPreviewsKt/`；报告：`app/build/reports/tests/testDebugScreenshotTestDefaultTestSuite/index.html`。

## 3. 像素分析证据

- 对比：before = `app/src/screenshotTestDefaultDebug/reference/.../B2ExpandedPreviewsKt/*.png`，after = `app/build/intermediates/debug/testDebugScreenshotTestDefaultTestSuite/results/rendered/.../B2ExpandedPreviewsKt/*.png`；按 RGBA 逐通道最大差 > 0 判为 changed，并计算百分比与 bbox。
- **DiaryRead（light / dark）**：changed 41,863 / 41,850 px（均 1.92%）；最短行 y=2018 起，到 2199 结束；该区域之前（正文、小节标题、引用、列表）逐像素一致。待办行是正文末尾、紧接第一张卡片的底部；两行分别加高到 48dp 后，`Call mum` 仍在视口内且完整，仅卡片底边与下一张卡被移到视口下方（LazyColumn 可滚动）。没有文字被截断或相互压盖。
- **DiaryFormatBar（light / dark）**：changed 6,982 / 7,203 px（1.40% / 1.44%）；只在 y 165–274 的控件带；栏胶囊/背景外轮廓未变。`MenuWidth` 从 46→48dp 后，内容组在 412dp 行内居中重排，其余 8 个 40dp 按钮只发生约 1dp 的整体横移，图标与胶囊底保持完整。
- 补充守卫：`DiaryFormatBarTest` 断言全部 9 个控件未裁剪高度 ≥48dp、样式菜单宽 ≥48dp、`FormatBarMetrics.TotalWidth <= 412.dp`（当前 386dp）。
- SHA-256 清单：`.refactor/b6-batch1-diff/SHA256SUMS.txt`（before / after / diff 副本）、`.refactor/b6-batch1-diff/preview-hashes.txt`（18 张 reference 的 before → after 对照）。

## 4. update / validate 顺序与结果

| 步骤 | 结果 |
|---|---|
| 初次 validate（更新前） | **BUILD FAILED in 8s**；18 tests completed，**4 failed**（正好为上述 4 张；14 通过）。reference 未变。 |
| `:app:updateDebugScreenshotTestDefaultTestSuite` | **BUILD SUCCESSFUL in 6s**；32 actionable tasks: 1 executed, 31 up-to-date；对比 before 清单：**仅 4 张 reference 变化**，其余 14 张 SHA-256 不变。 |
| update 后 validate | **BUILD SUCCESSFUL in 6s**；**18 tests / 0 failures / 0 errors / 0 skipped**；18 张 reference SHA 与 update 后清单一致。 |
| update 后 validate `--rerun-tasks` | **BUILD SUCCESSFUL in 12s**（32 tasks executed）；18 tests 全过；SHA 再次一致。 |

## 5. 本轮未改的触控目标（评估后延后，不硬塞）

| 目标 | 现状 | 为什么本轮不改 |
|---|---|---|
| `FormatButton` 40×48dp（8 个） | 高已是 48dp；宽 40dp | 8 个各补到 48dp 后格式栏总宽 **450dp**（48 + 48×8 + 2×5 + 8），超过 412dp 的可用宽度；行本身用 `horizontalScroll`，会变成要横滑才能看到末尾按钮，且改变所有按钮的视觉节奏。保留，下一批再设计（例如调整间距/拆组/收紧菜单宽度预算）。 |
| 月历日格最小行高 44dp | `CalendarLayout.MIN_CELL_H = 44f`、`DAY_CELL_NO_LUNAR_H = 44f` | 改成 48 会改变日历几何：竖屏行高、6 行总高、morph/月流的 `cellH` 度量、月格行数/布局和 reference 全链路都要重算；会影响大量 `CalendarLayoutTest`/`CalendarMorphTest`/`MonthFlowLayoutTest` 的钉值并可能挤压农历行。按指示留到下一批，不硬塞。 |
| 单图卡最小高 40dp | `ReadLayout.IMAGE_MIN_HEIGHT = 40.0` → `DiaryImageCard.heightIn(min=40).aspectRatio(ratio)` | 直接改 48 会改变宽图（ratio × 列宽 < 40 时）的卡片高度与 `ReadLayout.imageDisplayHeight` 的几何契约；需要同时改布局/预览/测试并确认不裁切图片。本轮不改，记录延后。 |

## 6. 结论

**接受 4 张触控目标导致的预期视觉变化并更新这 4 张 reference；没有范围外差异、没有文字裁切或重叠。** 更新后的 18 张 reference 已通过 validate（含 `--rerun-tasks`）；其余 14 张保持原字节不变。
