# B3 material3 1.5.0 升级：截图差异报告（已人工接受）

- 记录时间：2026-12-26（Asia/Shanghai）
- 起点：HEAD `01db4c6 test: add material3 upgrade regression previews`，工作区干净（18 张 reference PNG 已在 1.4.0 上通过 update + validate×2）。
- 升级范围：仅 `gradle/libs.versions.toml:9` 的 `material3 = "1.5.0"`（1.4.0→1.5.0）；Compose BOM `2026.09.00`、Compose 1.12.1、Kotlin 2.4.20、AGP 9.5.3、compileSdk 37 **均未变**。未改任何业务代码。
- **人工审查决定（2026-12-26）：接受这两个截图差异。** 原因：`UpgradeReminderTimeDialogPreview` 的 TimePicker AM/PM 改成两个胶囊按钮、`UpgradePassphraseDialogPreview` 的 AlertDialog 高度和动作区间距收紧，均属于 **Material3 1.5.0 默认样式变化**；内容没有裁切或重叠。其余 16 张 reference PNG 必须保持不变。
- 初次校验（升级后、更新参考图前）为 18 tests / 2 failed；收到人工接受后按顺序执行 update → validate（含 `--rerun-tasks`）→ 单测 → 提交；实际结果见 §6。

## 1. 结果摘要

| 项 | 结果 |
|---|---|
| `debugRuntimeClasspath` | `androidx.compose.material3:material3:1.5.0`；`androidx.compose:compose-bom:2026.09.00`；ui 1.12.1 未变 |
| `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain`（升级后首次） | **BUILD SUCCESSFUL in 47s**；49 tasks: 18 executed, 31 up-to-date；**88 suites / 762 tests / 0 failures / 0 errors / 0 skipped** |
| 初次 validate（更新参考图前，1.4.0 reference） | **BUILD FAILED in 19s**；**18 tests completed, 2 failed**（16 passed） |
| `update…TestSuite`（初次，接受前） | **未执行**（按原指示停下）；reference PNG 未变（18 张 SHA 不变） |
| `update…TestSuite`（人工接受后） | **BUILD SUCCESSFUL in 8s**；32 tasks: 1 executed, 31 up-to-date；仅上述 2 张 PNG 变化，其余 16 张 SHA-256 不变 |
| 重录后 validate | **BUILD SUCCESSFUL in 7s**；18 tests / 0 failures / 0 errors / 0 skipped |
| 重录后 validate `--rerun-tasks` | **BUILD SUCCESSFUL in 14s**（32 tasks executed）；18 tests 全过；18 张 reference SHA 与 update 后一致 |
| 接受后 `:app:assembleDebug :app:testDebugUnitTest` | 直接运行 737ms（49 up-to-date）；`--rerun-tasks`：**BUILD SUCCESSFUL in 28s**（49 executed），**88 suites / 762 tests / 0 failures / 0 errors / 0 skipped** |
| 编译 warning | 通过；出现 2 条 `rememberModalBottomSheetState` deprecation warning（见 §4） |

**两个变化的 preview（全部集中在 SettingsDialogs 的两个 AlertDialog 预览）：**

| Preview | 差异 | 变化区域 | 观察到的变化 |
|---|---:|---|---|
| `UpgradeReminderTimeDialogPreview` | **1.68%**（29,243 px） | 时间输入行：x 409–426 与 726–869，y 302–521 | `TimePicker` 的 AM/PM 选择器由 **1.4.0 的单条描边分段控件** 变为 **1.5.0 的两个独立胶囊/药丸按钮**；冒号两个点也有轻微位移；小时/分钟数字、钟面、标题、按钮、对话框边界未变 |
| `UpgradePassphraseDialogPreview` | **7.91%**（137,738 px） | 整个 AlertDialog 内容区：x 55–934，y 286–1473 | 对话框高度 1.4.0 的 286→1473（1188 px）变为 1.5.0 的 302→1456（1155 px，**−33 px**）；顶部内容（标题/说明/输入框/Restore credentials）整体**下移 16 px**，底部动作行（Cancel / Skip credentials）**上移 17 px**（1327–1363 → 1310–1346）；顶部文字与输入框内部排版不变；`Restore credentials` 与动作行之间的垂直间距缩短约 33 px |

其余 **16 个预览像素完全一致**：B2 的 12 张（`DesignSystemSmoke` ×2、`DiaryRead` light/dark、`DiaryFormatBar` light/dark、`HomeDayPanel` light/dark/largeFont、`SearchScreen` light/dark/wide）+ 本轮新增的 4 张未变化预览（`UpgradeNavigationBarPreview`、`UpgradeDatePickerPreview`、`UpgradeDateRangeSheetPreview`、`UpgradeChipsPreview`）。`ModalBottomSheet`、`DatePicker`、`FilterChip/AssistPill/InputPill`、`NavigationBar` 在 1.5.0 下均无像素差异。

## 2. 差异图像（副本，随构建提交入库；均来自 build 的 rendered/diffs 与 1.4.0 reference）

保存目录：`.refactor/b3-upgrade-diff/`（`b3-upgrade-diff-report.md` 所在目录下）。

| 预览 | 1.4.0 基线 | 1.5.0 实际 | Diff 图 |
|---|---|---|---|
| ReminderTimeDialog | [reminder_time_dialog_1.4.0.png](b3-upgrade-diff/reminder_time_dialog_1.4.0.png) | [reminder_time_dialog_1.5.0.png](b3-upgrade-diff/reminder_time_dialog_1.5.0.png) | [reminder_time_dialog_diff.png](b3-upgrade-diff/reminder_time_dialog_diff.png) |
| PassphraseDialog | [passphrase_dialog_1.4.0.png](b3-upgrade-diff/passphrase_dialog_1.4.0.png) | [passphrase_dialog_1.5.0.png](b3-upgrade-diff/passphrase_dialog_1.5.0.png) | [passphrase_dialog_diff.png](b3-upgrade-diff/passphrase_dialog_diff.png) |

原始 build 结果（临时）：
- rendered：`app/build/intermediates/debug/testDebugScreenshotTestDefaultTestSuite/results/rendered/com/cov/justdiary/ui/screenshot/Material3UpgradePreviewsKt/`
- diffs：`app/build/intermediates/debug/testDebugScreenshotTestDefaultTestSuite/results/diffs/com/cov/justdiary/ui/screenshot/Material3UpgradePreviewsKt/`
- 报告：`app/build/reports/tests/testDebugScreenshotTestDefaultTestSuite/index.html`

## 3. 像素分析证据

- 对比使用 `expected = app/src/screenshotTestDefaultDebug/reference/.../Material3UpgradePreviewsKt/*.png` 与 `actual = app/build/.../results/rendered/.../*.png` 的 RGBA 差值（`max(alpha/r/g/b diff) > 0`），并据此计算 bounding box 与行/列带。
- `UpgradeReminderTimeDialogPreview`：changed 29,243 px = 1.68%；bbox x 409–426 与 726–869、y 302–521（行带仅 302–521）；小时/分钟显示框、钟面、标题、底部按钮与对话框外框均未变化。对应 1.5.0 `TimePicker` 的时间输入行；AM/PM 从单条描边容器式分段控件改为两个独立填充胶囊（AM 为主色 `primaryContainer` 风格，PM 为浅色按钮），冒号点略有位移。
- `UpgradePassphraseDialogPreview`：changed 137,738 px = 7.91%；bbox x 55–934、y 286–1473。1.4.0 vs 1.5.0 亮色对话框行范围 286–1473 vs 302–1456（1188→1155 px，−33 px）。文字行带在整体 +16 px 对齐后完全一致（行轮廓相关系数 1.0）：标题 371–431→387–447、说明 584–840→600–856、输入框 891–1044→907–1060（高度同为 153 px）、Retore 1162–1191→1178–1207。蓝色动作文字 1327–1363→1310–1346（−17 px）。**推断**：1.5.0 的 `AlertDialog` 动作区上下间距/高度发生变化，导致对话框变矮、顶部内容下移、动作行上移；文字/输入框内部样式本身未见变化。该结论来自像素与行带分析，未做上游源码级归因；相关 1.5.0 组件是 `AlertDialog`（两个预览共用）。
- 校验本身打印的失败信息原文：
  - `Image does not match. (1.68% difference)` — `UpgradeReminderTimeDialogPreview_m3_upgrade_reminder_time_dialog`
  - `Image does not match. (7.91% difference)` — `UpgradePassphraseDialogPreview_m3_upgrade_passphrase_dialog`
- 18 张 reference PNG 的 SHA-256 清单（升级前）存于 `/tmp/b3-refs-1.4.sha`；validate 后重新计算的清单与之一致——**没有参考图被改写**。

## 4. 构建、测试与 warning

- `material3` 从 1.4.0 改为 1.5.0；`libs.versions.toml` 只改了 `:9` 一行。`composeBom` 仍为 2026.09.00；`./gradlew :app:dependencies --configuration debugRuntimeClasspath` 解析到 `androidx.compose.material3:material3:1.5.0`、`material3-android:1.5.0`，`compose-bom:2026.09.00` 和 `androidx.compose.ui:ui:1.12.1` 不变。
- `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain`：**BUILD SUCCESSFUL in 47s**；49 tasks: 18 executed, 31 up-to-date；测试 XML 汇总 **88 suites / 762 tests / 0 failures / 0 errors / 0 skipped**。没有为升级改任何业务代码（无 import/@OptIn 修复需要）。
- 当前编译 warning（9 条）：
  - **新出现（1.5.0 deprecation）**：`DateRangeSheet.kt:65` 与 `ShareSheet.kt:89` 的 `rememberModalBottomSheetState(...)` — “deprecated. Use rememberBottomSheetState with Hidden initial value.” 共 2 条。未修改（保留 1.4.0 代码，不属于本轮允许的无行为 import/@OptIn 修改）。
  - 既有：`EditorScreen.kt:655` when 恒真警告 1 条；`createComposeRule` deprecation 6 条（测试）；无新增 error。
- 无 `@OptIn` / import 编译修复；`assembleDebug` 成功。

## 5. 升级前已提交的预防性预览（`01db4c6`）

`app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/Material3UpgradePreviews.kt` 新增 **6 个 `@PreviewTest`**；在 **material3 1.4.0** 上更新并验证通过后提交为 `01db4c6 test: add material3 upgrade regression previews`（包含 6 张 reference + ROADMAP 的 B2 “不再阻塞 B3” 标注）：

| Preview | 覆盖的 1.5.0 影响面 | 固定条件 |
|---|---|---|
| `UpgradeNavigationBarPreview` | `RootScreen` 的 NavigationBar/NavigationBarItem（4 tab，默认对比度） | 360×120, en-rUS, 1×, light |
| `UpgradeDatePickerPreview` | `DateRangeSheet` 的 DatePicker | 360×640, en-rUS, 1×, light；初始选中/显示 2026-09-28 |
| `UpgradeDateRangeSheetPreview` | 真实 `DateRangeSheet`（含 ModalBottomSheet、FilterChip、日期字段） | 360×720, en-rUS, 1×, light；固定 2026-09-01~30 |
| `UpgradeReminderTimeDialogPreview` | `SettingsDialogs.ReminderTimeDialog` 的 TimePicker + AlertDialog | 360×640, en-rUS, 1×, light；09:41 |
| `UpgradePassphraseDialogPreview` | `SettingsDialogs.ImportCredentialPassphraseDialog` 的 OutlinedTextField + AlertDialog | 360×640, en-rUS, 1×, light |
| `UpgradeChipsPreview` | FilterChip + InputPill（InputChip）+ AssistPill（AssistChip） | 360×240, en-rUS, 1×, light |

- 6 个新预览在 1.4.0 上 `update` 后 validate（18 tests）通过；升级后 4 个无差异（上述），2 个差异（§1）。
- **未纳入的项与原因（按用户“无法可靠渲染则记录原因”的要求）**：
  - **NavigationBar 高对比**：`material3` 1.4/1.5 源码没有暴露可供 @Preview 切换的高对比 Local（应用自己的 `LocalIncreasedContrast` 只被 `DiaryCard` 消费，M3 组件不读它）；应用也不使用独立的 `NavigationItem` 高对比 API（`RootScreen.kt:138-146` 用 `NavigationBarItem`）。因此新增的是**默认对比度** NavigationBar 预览；高对比标签色无法在静态预览中可靠验证（仍未验证）。
  - **SettingsRows 的 ripple**：ripple 是按压/焦点交互的瞬时指示层，静态 `@PreviewTest` 没有按压事件；无法可靠生成稳定截图，因此未纳入（未改 production 来加测试钩子）。1.5.0 的 ripple/inset focus ring 变化仍待交互测试/真机。
  - 其余 DatePicker、ModalBottomSheet（DateRangeSheet）、TimePicker、OutlinedTextField、chips 均已覆盖（见上表）；`ModalBottomSheet` 在 Layoutlib 下确实渲染出了 sheet 与 scrim。
- 当前总参考图：**18 张**（12 张 B2 + 6 张 B3 预防性）；本次升级没有新增/修改参考图。

## 6. 人工接受后的处理结果（2026-12-26）

- 人工审查决定：**接受上述两个差异**，属于 Material3 1.5.0 默认样式变化；其余 16 张必须保持不变（见开头）。
- `./gradlew :app:updateDebugScreenshotTestDefaultTestSuite --console=plain`：**BUILD SUCCESSFUL in 8s**；32 tasks: 1 executed, 31 up-to-date。
  - update 前后 18 张 reference 的 SHA-256 对比：**只有 2 张变化**，正是：
    - `UpgradeReminderTimeDialogPreview_..._d7ff7b5b_0.png`：`c07f8192…` → `b97acc4e…`
    - `UpgradePassphraseDialogPreview_..._6bc72526_0.png`：`4e9a4ce6…` → `95db0676…`
  - 其余 **16 张全部与之前一致**，没有别的图发生变化。两张新 reference 的 SHA-256 与先前 1.5.0 validate 的 actual 渲染图相同。
- `./gradlew :app:testDebugScreenshotTestDefaultTestSuite --console=plain`：**BUILD SUCCESSFUL in 7s**；18 tests / 0 failures / 0 errors / 0 skipped。
- 同 validate 追加 `--rerun-tasks`：**BUILD SUCCESSFUL in 14s**（32 tasks executed）；18 tests 全过；18 张 reference SHA 与 update 后一致。
- `./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain`：直接运行 BUILD SUCCESSFUL（737ms，49 up-to-date）；追加 `--rerun-tasks`：**BUILD SUCCESSFUL in 28s**，49 executed，**88 suites / 762 tests / 0 failures / 0 errors / 0 skipped**。
- 本次 `build: upgrade Compose Material3 to 1.5.0` 提交内容：`gradle/libs.versions.toml` 的 1.5.0 版本行、上述更新后的 2 张 reference PNG、本差异报告与 `.refactor/b3-upgrade-diff/` 差异图。升级实际结果与 2 条弃用 warning 的正式记录见 `.refactor/design-system-audit.md` §15。
- 未做：未迁移 `rememberModalBottomSheetState` 弃用（留作 B4/B5 后续项）；未引入 `MotionScheme` / `MaterialExpressiveTheme`；未补 Typography 的 Emphasized 字段；未改 CI；未开始 B4。
- 初始 diff 分析记录（§1–§5）保留为审查依据；`gallery` 中 `1.4.0` 图仍为旧基线，`1.5.0` 图与更新后的 reference 完全一致，diff 图为接受前的差异热图。
